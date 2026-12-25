package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.util.LruCache
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.wael.tvlauncher.shared.SettingsStore
import java.util.concurrent.Executors

class AppsGridActivity : Activity() {

    companion object {
        private const val COLS = 6
        const val KIDS_PKG = "com.wael.tvlauncher.kids"
        private val bgExecutor = Executors.newSingleThreadExecutor()
        private val drawableCache = LruCache<String, Pair<Drawable?, Boolean>>(96)
    }

    private data class AppItem(
        val pkg: String,
        val label: String,
        val resolveInfo: ResolveInfo,
        val isFav: Boolean,
        val addonSpec: com.wael.tvlauncher.updater.AppUpdater.AddonSpec? = null
    )

    private val addonBannerCache = HashMap<String, Drawable>()
    private val addonProgressListener: (String, Int) -> Unit = { apkName, _ ->
        val idx = shownApps.indexOfFirst { it.addonSpec?.apkFileName == apkName }
        if (idx >= 0) {
            appsAdapter.notifyItemChanged(idx)
        }
    }

    private val allApps = mutableListOf<ResolveInfo>()
    private val shownApps = mutableListOf<AppItem>()

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var favoritesOnly = false
    private var lastFocusedPkg: String? = null
    private var lastFocusedIndex: Int = 0
    private var pendingRestorePkg: String? = null
    private var pendingRestoreIndex: Int = -1
    private var pendingRestoreScrollOffset: Int = -1
    private lateinit var countBadge: TextView
    private lateinit var filterBtn: TextView
    private lateinit var gridRecycler: RecyclerView
    private lateinit var gridLayoutManager: GridLayoutManager
    private lateinit var appsAdapter: AppsAdapter
    private lateinit var emptyLabel: TextView

    private lateinit var tileIdleBg: GradientDrawable
    private lateinit var tileFocusedBg: GradientDrawable
    private lateinit var filterIdleBg: GradientDrawable
    private lateinit var filterFocusedBg: GradientDrawable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        val bgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(bgColor)
        window.decorView.isSoundEffectsEnabled = false
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }

        tileIdleBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(Color.rgb(28, 36, 52))
            setStroke(dp(1), Color.argb(65, 255, 255, 255))
        }
        tileFocusedBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            setStroke(dp(3), accentColor)
        }
        filterIdleBg = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, false)
        filterFocusedBg = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, true)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(bgColor)
            setPadding(dp(36), dp(22), dp(36), dp(20))
            isSoundEffectsEnabled = false
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(14))
        }
        val title = TextView(this).apply {
            text = "جميع التطبيقات"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        header.addView(title)

        countBadge = TextView(this).apply {
            text = "  (...)"
            textSize = 15f
            setTextColor(accentColor)
            setPadding(dp(8), 0, dp(12), 0)
        }
        header.addView(countBadge)

        filterBtn = TextView(this).apply {
            id = View.generateViewId()
            text = "المفضلة فقط"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setTextColor(Color.WHITE)
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = filterIdleBg
            setOnFocusChangeListener { v, f ->
                v.background = if (f) filterFocusedBg else filterIdleBg
                v.animate().scaleX(if (f) 1.06f else 1f).scaleY(if (f) 1.06f else 1f).setDuration(90L).start()
            }
            setOnClickListener {
                favoritesOnly = !favoritesOnly
                text = if (favoritesOnly) "عرض الكل" else "المفضلة فقط"
                applyFilter()
            }
        }
        header.addView(filterBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)))

        val hint = TextView(this).apply {
            text = "   •   اضغط مطولاً على موافق (OK) لخيارات التطبيق"
            textSize = 12f
            setTextColor(Color.argb(165, 226, 232, 240))
            setPadding(dp(14), 0, 0, 0)
        }
        header.addView(hint)
        root.addView(header)

        emptyLabel = TextView(this).apply {
            text = "جاري تحميل التطبيقات..."
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(180, 195, 215))
            setPadding(0, dp(48), 0, dp(48))
        }
        root.addView(emptyLabel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        gridLayoutManager = GridLayoutManager(this, COLS)
        appsAdapter = AppsAdapter()
        gridRecycler = RecyclerView(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutManager = gridLayoutManager
            adapter = appsAdapter
            setHasFixedSize(true)
            setItemViewCacheSize(18)
            itemAnimator = null
            clipToPadding = false
            clipChildren = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isFocusable = false
            setPadding(dp(6), dp(8), dp(6), dp(22))
        }
        root.addView(gridRecycler, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        filterBtn.nextFocusLeftId = filterBtn.id
        filterBtn.nextFocusRightId = filterBtn.id
        filterBtn.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_DOWN && shownApps.isNotEmpty()) {
                focusPosition(0)
                return@setOnKeyListener true
            }
            false
        }

        setContentView(root)
        com.wael.tvlauncher.updater.AppUpdater.addAddonProgressListener(addonProgressListener)
        loadAppsAsync()
    }

    override fun onDestroy() {
        com.wael.tvlauncher.updater.AppUpdater.removeAddonProgressListener(addonProgressListener)
        super.onDestroy()
    }

    private fun loadAppsAsync() {
        bgExecutor.execute {
            val pm = packageManager
            val self = packageName
            val map = LinkedHashMap<String, ResolveInfo>()
            val intents = listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            )
            for (i in intents) {
                val res = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        pm.queryIntentActivities(i, PackageManager.MATCH_ALL)
                    } else {
                        pm.queryIntentActivities(i, 0)
                    }
                } catch (_: Throwable) {
                    emptyList()
                }
                for (ri in res) {
                    val pkg = ri.activityInfo?.packageName ?: continue
                    if (pkg == self || map.containsKey(pkg)) continue
                    map[pkg] = ri
                }
            }
            val sorted = map.values.sortedBy {
                try { it.loadLabel(pm).toString() } catch (_: Throwable) { it.activityInfo.packageName }
            }
            // Preload icons via shared 3-tier WebP cache (DockIconCache) off the UI thread.
            for (ri in sorted.take(24)) {
                val pkg = ri.activityInfo.packageName
                if (drawableCache.get(pkg) == null) {
                    val entry = DockIconCache.loadSync(this@AppsGridActivity, pm, ri, accentColor)
                    drawableCache.put(pkg, Pair(entry.drawable, entry.hasBanner))
                }
            }
            DockIconCache.prewarmAsync(this@AppsGridActivity, pm, sorted.drop(24), accentColor)
            if (!isFinishing && !isDestroyed) {
                runOnUiThread {
                    allApps.clear()
                    allApps.addAll(sorted)
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val prefs = SettingsStore.prefs(this)
        val pm = packageManager
        val favs = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKFAVORITES, "")
            .split(",").filter { it.isNotBlank() }.toSet()
        val addonPkgs = com.wael.tvlauncher.updater.AppUpdater.ADDONS.map { it.pkg }.toSet()
        val baseApps = allApps.filter { it.activityInfo.packageName !in addonPkgs }
        val filtered = if (favoritesOnly) {
            baseApps.filter { it.activityInfo.packageName in favs }
        } else {
            baseApps
        }
        val newList = ArrayList<AppItem>()
        com.wael.tvlauncher.updater.AppUpdater.ADDONS.forEach { spec ->
            val showInGrid = SettingsStore.getBooleanSafely(prefs, spec.showKey, true)
            if (showInGrid && (!favoritesOnly || spec.pkg in favs)) {
                newList.add(
                    AppItem(
                        pkg = spec.pkg,
                        label = spec.title,
                        resolveInfo = ResolveInfo(),
                        isFav = spec.pkg in favs,
                        addonSpec = spec
                    )
                )
            }
        }
        filtered.forEach { ri ->
            val pkg = ri.activityInfo.packageName
            val lbl = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }
            newList.add(AppItem(pkg = pkg, label = lbl, resolveInfo = ri, isFav = pkg in favs))
        }
        countBadge.text = "  (${newList.size})"
        submitItems(newList)
    }

    private fun submitItems(newList: List<AppItem>) {
        val restorePkg = pendingRestorePkg
        val restoreIdx = pendingRestoreIndex
        val restoreScroll = pendingRestoreScrollOffset
        pendingRestorePkg = null
        pendingRestoreIndex = -1
        pendingRestoreScrollOffset = -1

        val oldList = shownApps.toList()
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldList.size
            override fun getNewListSize(): Int = newList.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldList[oldItemPosition].pkg == newList[newItemPosition].pkg
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val o = oldList[oldItemPosition]
                val n = newList[newItemPosition]
                return o.label == n.label && o.isFav == n.isFav
            }
        })
        shownApps.clear()
        shownApps.addAll(newList)
        diff.dispatchUpdatesTo(appsAdapter)

        if (shownApps.isEmpty()) {
            emptyLabel.text = if (favoritesOnly) "لا توجد تطبيقات في المفضلة بعد" else "لا توجد تطبيقات مثبتة"
            emptyLabel.visibility = View.VISIBLE
            gridRecycler.visibility = View.GONE
            filterBtn.requestFocus()
            return
        }
        emptyLabel.visibility = View.GONE
        gridRecycler.visibility = View.VISIBLE

        val targetIdx = if (!restorePkg.isNullOrBlank()) {
            val found = shownApps.indexOfFirst { it.pkg == restorePkg }
            if (found >= 0) found else if (restoreIdx >= 0) restoreIdx.coerceIn(0, shownApps.lastIndex) else 0
        } else if (restoreIdx >= 0) {
            restoreIdx.coerceIn(0, shownApps.lastIndex)
        } else {
            0
        }

        gridRecycler.post {
            if (restoreScroll >= 0) {
                gridRecycler.scrollToPosition(targetIdx)
            }
            focusPosition(targetIdx)
        }
    }

    private fun focusPosition(pos: Int) {
        if (pos !in shownApps.indices) return
        val vh = gridRecycler.findViewHolderForAdapterPosition(pos)
        if (vh != null) {
            vh.itemView.requestFocus()
        } else {
            gridRecycler.scrollToPosition(pos)
            gridRecycler.post {
                gridRecycler.findViewHolderForAdapterPosition(pos)?.itemView?.requestFocus()
            }
        }
    }

    private inner class AppsAdapter : RecyclerView.Adapter<AppViewHolder>() {
        init {
            setHasStableIds(true)
        }

        override fun getItemCount(): Int = shownApps.size

        override fun getItemId(position: Int): Long = shownApps[position].pkg.hashCode().toLong()

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
            val tileW = dp(138)
            val tileH = dp(80)

            val tile = LinearLayout(this@AppsGridActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isLongClickable = true
                isSoundEffectsEnabled = false
                clipChildren = false
                clipToPadding = false
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(128)
                ).apply {
                    marginStart = dp(6)
                    marginEnd = dp(6)
                }
            }
            val box = FrameLayout(this@AppsGridActivity).apply {
                clipToOutline = true
                background = tileIdleBg
                elevation = dp(2).toFloat()
                layoutParams = LinearLayout.LayoutParams(tileW, tileH)
            }
            val iv = ImageView(this@AppsGridActivity).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val p = dp(14)
                setPadding(p, p, p, p)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            box.addView(iv)

            val label = TextView(this@AppsGridActivity).apply {
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.WHITE)
                setPadding(dp(4), dp(6), dp(4), 0)
                layoutParams = LinearLayout.LayoutParams(tileW, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            tile.addView(box)
            tile.addView(label)
            return AppViewHolder(tile, box, iv, label)
        }

        override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
            val item = shownApps[position]
            val pkg = item.pkg
            val pm = packageManager
            holder.boundPkg = pkg
            holder.itemView.tag = pkg
            holder.label.text = item.label
            val hasFocus = holder.itemView.hasFocus()
            holder.box.background = if (hasFocus) tileFocusedBg else tileIdleBg
            holder.box.elevation = dp(if (hasFocus) 10 else 2).toFloat()
            holder.label.setTextColor(if (hasFocus) accentColor else Color.WHITE)

            val addon = item.addonSpec
            if (addon != null) {
                val installed = isAddonInstalled(addon.pkg)
                val pct = com.wael.tvlauncher.updater.AppUpdater.getAddonProgress(addon.apkFileName)
                holder.iv.setImageDrawable(getAddonBanner(addon))
                applyIconScale(holder.iv, true)
                val sat = when {
                    installed -> 1.0f
                    pct >= 0 -> (0.20f + 0.80f * (pct / 100f)).coerceIn(0.20f, 1.0f)
                    else -> 0.22f
                }
                val alphaVal = when {
                    installed -> 1.0f
                    pct >= 0 -> (0.62f + 0.38f * (pct / 100f)).coerceIn(0.62f, 1.0f)
                    else -> 0.58f
                }
                if (installed) {
                    holder.iv.clearColorFilter()
                    holder.iv.alpha = 1.0f
                } else {
                    val cm = android.graphics.ColorMatrix().apply { setSaturation(sat) }
                    holder.iv.colorFilter = android.graphics.ColorMatrixColorFilter(cm)
                    holder.iv.alpha = alphaVal
                }
                holder.label.text = when {
                    installed -> item.label
                    pct >= 0 -> "${item.label} ($pct%)"
                    else -> "${item.label} ⬇"
                }
            } else {
                holder.iv.clearColorFilter()
                holder.iv.alpha = 1.0f
            val memEntry = DockIconCache.getMemoryEntry(pkg)
            val cached = drawableCache.get(pkg) ?: memEntry?.let {
                val p = Pair(it.drawable, it.hasBanner)
                drawableCache.put(pkg, p)
                p
            }
            if (cached != null) {
                holder.iv.setImageDrawable(cached.first)
                applyIconScale(holder.iv, cached.second)
            } else {
                holder.iv.setImageDrawable(null)
                applyIconScale(holder.iv, false)
                DockIconCache.loadAsync(this@AppsGridActivity, pm, item.resolveInfo, accentColor) { entry ->
                    drawableCache.put(pkg, Pair(entry.drawable, entry.hasBanner))
                    runOnUiThread {
                        if (isFinishing || isDestroyed || holder.boundPkg != pkg) return@runOnUiThread
                        holder.iv.setImageDrawable(entry.drawable)
                        applyIconScale(holder.iv, entry.hasBanner)
                    }
                }
            }
            }

            holder.itemView.setOnFocusChangeListener { v, focused ->
                val curPos = holder.bindingAdapterPosition
                holder.box.background = if (focused) tileFocusedBg else tileIdleBg
                holder.box.elevation = dp(if (focused) 10 else 2).toFloat()
                holder.label.setTextColor(if (focused) accentColor else Color.WHITE)
                v.animate()
                    .scaleX(if (focused) 1.07f else 1f)
                    .scaleY(if (focused) 1.07f else 1f)
                    .setDuration(90L)
                    .start()
                if (focused && curPos != RecyclerView.NO_POSITION) {
                    lastFocusedPkg = pkg
                    lastFocusedIndex = curPos
                }
            }
            holder.itemView.setOnClickListener {
                if (addon != null) openAddon(addon) else launchApp(item.resolveInfo)
            }
            holder.itemView.setOnLongClickListener {
                if (addon != null) showAddonMenu(addon, holder.itemView) else showAppMenu(item.resolveInfo, holder.itemView)
                true
            }
            holder.itemView.setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                val curPos = holder.bindingAdapterPosition
                if (curPos == RecyclerView.NO_POSITION) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_INFO -> {
                        if (addon != null) showAddonMenu(addon, holder.itemView) else showAppMenu(item.resolveInfo, holder.itemView)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        // In RTL horizontal grid: visual LEFT advances +1 column.
                        val nextPos = curPos + 1
                        if (nextPos < shownApps.size && nextPos / COLS == curPos / COLS) {
                            focusPosition(nextPos)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        // In RTL horizontal grid: visual RIGHT goes -1 column.
                        if (curPos % COLS > 0) {
                            focusPosition(curPos - 1)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        val upIdx = curPos - COLS
                        if (upIdx >= 0) {
                            focusPosition(upIdx)
                        } else {
                            filterBtn.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        val downIdx = curPos + COLS
                        if (downIdx < shownApps.size) {
                            focusPosition(downIdx)
                        } else if (curPos / COLS < (shownApps.size - 1) / COLS) {
                            focusPosition(shownApps.lastIndex)
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        private fun applyIconScale(iv: ImageView, hasBanner: Boolean) {
            if (hasBanner) {
                iv.scaleType = ImageView.ScaleType.CENTER_CROP
                iv.setPadding(0, 0, 0, 0)
            } else {
                iv.scaleType = ImageView.ScaleType.FIT_CENTER
                val p = dp(14)
                iv.setPadding(p, p, p, p)
            }
        }
    }

    private class AppViewHolder(
        itemView: View,
        val box: FrameLayout,
        val iv: ImageView,
        val label: TextView
    ) : RecyclerView.ViewHolder(itemView) {
        var boundPkg: String = ""
    }

    private fun isAddonInstalled(pkg: String): Boolean = try {
        packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: Throwable) { false }

    /** 100% Full-Bleed rich native TV banner artwork filling the entire card with zero padding. */
    private fun getAddonBanner(spec: com.wael.tvlauncher.updater.AppUpdater.AddonSpec): Drawable {
        addonBannerCache[spec.id]?.let { return it }
        val w = (280 * resources.displayMetrics.density).toInt().coerceAtLeast(320)
        val h = (162 * resources.displayMetrics.density).toInt().coerceAtLeast(180)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val (colors, emojiChar, badgeText) = when (spec.id) {
            "kids" -> Triple(intArrayOf(0xFFFF7A00.toInt(), 0xFFEC4899.toInt(), 0xFF7C3AED.toInt()), "🧸", "قصص • تعلّم • ألعاب")
            "islamic" -> Triple(intArrayOf(0xFF047857.toInt(), 0xFF065F46.toInt(), 0xFF115E59.toInt()), "🕌", "تفسير • حديث • رقية")
            "cleaner" -> Triple(intArrayOf(0xFF0EA5E9.toInt(), 0xFF0284C7.toInt(), 0xFF1D4ED8.toInt()), "⚡", "سرعة • RAM • صيانة")
            else -> Triple(intArrayOf(0xFF1E3A8A.toInt(), 0xFF0E7490.toInt(), 0xFF0F766E.toInt()), "🌌", "خلفيات فيديو حية")
        }
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), colors, null, android.graphics.Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        // Decorative glowing circles across banner
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
        c.drawCircle(w * 0.16f, h * 0.22f, h * 0.36f, glow)
        c.drawCircle(w * 0.88f, h * 0.78f, h * 0.44f, glow)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = h * 0.02f
            color = 0x45FFFFFF
        }
        c.drawCircle(w * 0.5f, h * 0.42f, h * 0.31f, ring)
        val emoji = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = h * 0.42f
            textAlign = Paint.Align.CENTER
        }
        val ey = h * 0.42f - (emoji.descent() + emoji.ascent()) / 2f
        try { c.drawText(emojiChar, w * 0.5f, ey, emoji) } catch (_: Throwable) { }
        // Crisp dark bottom gradient scrim for readable badge
        val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, h * 0.62f, 0f, h.toFloat(), 0x00000000, 0xA8000000.toInt(), android.graphics.Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, h * 0.62f, w.toFloat(), h.toFloat(), scrim)
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = h * 0.135f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        try { c.drawText(badgeText, w * 0.5f, h * 0.88f, titleP) } catch (_: Throwable) { }
        // Installed indicator dot
        if (isAddonInstalled(spec.pkg)) {
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 222, 128) }
            c.drawCircle(w * 0.91f, h * 0.14f, h * 0.05f, dot)
        }
        val d = BitmapDrawable(resources, bmp)
        addonBannerCache[spec.id] = d
        return d
    }

    private fun openAddon(spec: com.wael.tvlauncher.updater.AppUpdater.AddonSpec) {
        try {
            SettingsStore.recordAppLaunch(this, spec.pkg)
            val launch = packageManager.getLaunchIntentForPackage(spec.pkg)
                ?: packageManager.getLeanbackLaunchIntentForPackage(spec.pkg)
            if (launch != null) {
                startActivity(launch)
            } else {
                showAddonInstallDialog(spec)
            }
        } catch (_: Throwable) {
            showAddonInstallDialog(spec)
        }
    }

    private fun showAddonInstallDialog(spec: com.wael.tvlauncher.updater.AppUpdater.AddonSpec) {
        val msg = "${spec.description}\n\nسيتم تحميل ${spec.apkFileName} مباشرة من إصدارات GitHub الرسمية وتثبيته بأمان."
        val dlg = android.app.AlertDialog.Builder(this)
            .setTitle(spec.title)
            .setMessage(msg)
            .setNegativeButton("لاحقاً", null)
            .setPositiveButton("تثبيت الإضافة الآن من GitHub") { _, _ ->
                com.wael.tvlauncher.updater.AppUpdater.installAddon(this, spec.apkFileName, spec.title, accentColor)
            }
            .create()
        dlg.setOnShowListener {
            try {
                dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE)?.apply {
                    isFocusable = true
                    requestFocus()
                }
            } catch (_: Throwable) { }
        }
        dlg.setOnDismissListener {
            restoreFocusToTile(spec.pkg, shownApps.indexOfFirst { it.pkg == spec.pkg }.coerceAtLeast(0))
        }
        dlg.show()
    }

    private fun showAddonMenu(spec: com.wael.tvlauncher.updater.AppUpdater.AddonSpec, anchor: View) {
        val tileIdx = shownApps.indexOfFirst { it.pkg == spec.pkg }.coerceAtLeast(0)
        val installed = isAddonInstalled(spec.pkg)
        val labels = if (installed) {
            arrayOf("فتح ${spec.title}", "معلومات الإضافة", "إلغاء تثبيت الإضافة")
        } else {
            arrayOf("تثبيت الإضافة الآن من GitHub", "إخفاء من الشبكة")
        }
        CompactAppMenu.show(this, anchor, spec.title, labels, { which ->
            if (installed) {
                when (which) {
                    0 -> openAddon(spec)
                    1 -> try { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${spec.pkg}"))) } catch (_: Throwable) { }
                    2 -> try { startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${spec.pkg}")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) } catch (_: Throwable) { }
                }
            } else {
                when (which) {
                    0 -> com.wael.tvlauncher.updater.AppUpdater.installAddon(this, spec.apkFileName, spec.title, accentColor)
                    1 -> {
                        SettingsStore.updatePrefs(this, mapOf(spec.showKey to false), broadcast = false)
                        applyFilter()
                    }
                }
            }
        }, {
            restoreFocusToTile(spec.pkg, tileIdx)
        })
    }

    private fun launchApp(ri: ResolveInfo) {
        val pkg = ri.activityInfo.packageName
        try {
            SettingsStore.recordAppLaunch(this, pkg)
            val launch = packageManager.getLaunchIntentForPackage(pkg)
                ?: packageManager.getLeanbackLaunchIntentForPackage(pkg)
            if (launch != null) startActivity(launch)
        } catch (_: Throwable) {
        }
    }

    private fun restoreFocusToTile(pkg: String, fallbackIdx: Int) {
        val idx = shownApps.indexOfFirst { it.pkg == pkg }.let {
            if (it >= 0) it else fallbackIdx.coerceIn(0, (shownApps.size - 1).coerceAtLeast(0))
        }
        if (shownApps.isNotEmpty()) {
            focusPosition(idx)
        } else {
            try { filterBtn.requestFocus() } catch (_: Throwable) { }
        }
    }

    private fun showAppMenu(ri: ResolveInfo, anchor: View) {
        val pm = packageManager
        val pkg = ri.activityInfo.packageName
        val tileIdx = shownApps.indexOfFirst { it.pkg == pkg }.let {
            if (it >= 0) it else lastFocusedIndex
        }
        val savedOffset = gridRecycler.computeVerticalScrollOffset()
        lastFocusedPkg = pkg
        lastFocusedIndex = tileIdx

        val prefs = SettingsStore.prefs(this)
        val favs = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKFAVORITES, "")
            .split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
        val dockOrder = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKORDER, "")
            .split(",").map { it.trim().removePrefix("device:") }.filter { it.isNotBlank() }.toMutableList()

        val inDock = dockOrder.contains(pkg)
        val isFav = favs.contains(pkg)
        val labels = arrayOf(
            "تشغيل",
            if (inDock) "إزالة من الشريط السريع" else "تثبيت في الشريط السريع",
            if (isFav) "إزالة من المفضلة" else "إضافة إلى المفضلة",
            "معلومات التطبيق",
            "إلغاء التثبيت"
        )
        val title = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }
        CompactAppMenu.show(this, anchor, title, labels, { which ->
            when (which) {
                0 -> launchApp(ri)
                1 -> {
                    if (inDock) {
                        dockOrder.removeAll { it == pkg }
                    } else {
                        dockOrder.removeAll { it == pkg }
                        dockOrder.add(0, pkg)
                    }
                    SettingsStore.updatePrefs(
                        this,
                        mapOf(
                            SettingsStore.KEY_DOCKORDER to dockOrder.joinToString(","),
                            SettingsStore.KEY_DOCK_CONFIGURED to true
                        ),
                        broadcast = true,
                        persist = true,
                        commitSync = true
                    )
                    Toast.makeText(this, if (inDock) "أُزيل من الشريط" else "ثُبّت في الشريط", Toast.LENGTH_SHORT).show()
                    restoreFocusToTile(pkg, tileIdx)
                }
                2 -> {
                    if (isFav) favs.remove(pkg) else favs.add(pkg)
                    SettingsStore.updatePrefs(
                        this,
                        mapOf(SettingsStore.KEY_DOCKFAVORITES to favs.joinToString(",")),
                        broadcast = true,
                        persist = true,
                        commitSync = true
                    )
                    pendingRestorePkg = pkg
                    pendingRestoreIndex = tileIdx
                    pendingRestoreScrollOffset = savedOffset
                    applyFilter()
                }
                3 -> {
                    try {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                    } catch (_: Throwable) {
                    }
                }
                4 -> {
                    try {
                        startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                    } catch (_: Throwable) {
                    }
                }
            }
        }, {
            restoreFocusToTile(pkg, tileIdx)
        })
    }

    private val dpadGuard = FocusEngine.DpadGuard()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (dpadGuard.shouldConsume(event, currentFocus)) return true
        if (CompactAppMenu.handleKeyEvent(this, event)) return true
        if (event.action == KeyEvent.ACTION_DOWN && (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE)) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        if (::appsAdapter.isInitialized) {
            try { appsAdapter.notifyDataSetChanged() } catch (_: Throwable) { }
        }
    }

    override fun onPause() {
        CompactAppMenu.dismiss(this, invokeDismissCallback = false)
        super.onPause()
    }

    override fun finish() {
        CompactAppMenu.dismiss(this, invokeDismissCallback = false)
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}