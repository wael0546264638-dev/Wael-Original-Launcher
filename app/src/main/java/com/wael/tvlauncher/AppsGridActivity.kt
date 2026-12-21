package com.wael.tvlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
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
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.shared.SettingsStore
import java.util.concurrent.Executors

class AppsGridActivity : Activity() {

    companion object {
        private const val COLS = 6
        private val bgExecutor = Executors.newSingleThreadExecutor()
        private val drawableCache = LruCache<String, Pair<Drawable?, Boolean>>(96)
    }

    private val allApps = mutableListOf<ResolveInfo>()
    private val shownApps = mutableListOf<ResolveInfo>()
    private val tileViews = mutableListOf<LinearLayout>()

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var favoritesOnly = false
    private var lastFocusedPkg: String? = null
    private var lastFocusedIndex: Int = 0
    private var pendingRestorePkg: String? = null
    private var pendingRestoreIndex: Int = -1
    private var pendingRestoreScrollY: Int = -1
    private lateinit var countBadge: TextView
    private lateinit var filterBtn: TextView
    private lateinit var gridScroll: ScrollView
    private lateinit var rowsHost: LinearLayout
    private lateinit var emptyLabel: TextView

    private lateinit var tileIdleBg: GradientDrawable
    private lateinit var tileFocusedBg: GradientDrawable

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
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, false)
            setOnFocusChangeListener { v, f ->
                v.background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, f)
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

        gridScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isSmoothScrollingEnabled = false
            isFocusable = false
            clipToPadding = false
            clipChildren = false
        }
        rowsHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(dp(6), dp(8), dp(6), dp(22))
        }
        gridScroll.addView(rowsHost, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(gridScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
        loadAppsAsync()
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
        val favs = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKFAVORITES, "")
            .split(",").filter { it.isNotBlank() }.toSet()
        shownApps.clear()
        if (favoritesOnly) {
            shownApps.addAll(allApps.filter { it.activityInfo.packageName in favs })
        } else {
            shownApps.addAll(allApps)
        }
        countBadge.text = "  (${shownApps.size})"
        rebuildGrid()
    }

    private fun rebuildGrid() {
        val restorePkg = pendingRestorePkg
        val restoreIdx = pendingRestoreIndex
        val restoreScrollY = pendingRestoreScrollY
        pendingRestorePkg = null
        pendingRestoreIndex = -1
        pendingRestoreScrollY = -1

        rowsHost.removeAllViews()
        tileViews.clear()
        if (shownApps.isEmpty()) {
            emptyLabel.text = if (favoritesOnly) "لا توجد تطبيقات في المفضلة بعد" else "لا توجد تطبيقات مثبتة"
            emptyLabel.visibility = View.VISIBLE
            filterBtn.requestFocus()
            return
        }
        emptyLabel.visibility = View.GONE

        val tileW = dp(138)
        val tileH = dp(80)
        val pm = packageManager

        // Pass 1: build rows & tiles with stable generated IDs.
        var rowLayout: LinearLayout? = null
        for ((index, ri) in shownApps.withIndex()) {
            if (index % COLS == 0) {
                rowLayout = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.START
                    clipChildren = false
                    clipToPadding = false
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(14) }
                }
                rowsHost.addView(rowLayout)
            }

            val pkg = ri.activityInfo.packageName
            val memEntry = DockIconCache.getMemoryEntry(pkg)
            val cached = drawableCache.get(pkg) ?: memEntry?.let {
                val p = Pair(it.drawable, it.hasBanner)
                drawableCache.put(pkg, p)
                p
            }

            val tile = LinearLayout(this).apply {
                id = View.generateViewId()
                tag = pkg
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isLongClickable = true
                isSoundEffectsEnabled = false
                clipChildren = false
                clipToPadding = false
                layoutParams = LinearLayout.LayoutParams(0, dp(114), 1f).apply {
                    marginStart = dp(6)
                    marginEnd = dp(6)
                }
            }

            val box = FrameLayout(this).apply {
                clipToOutline = true
                background = tileIdleBg.constantState?.newDrawable()?.mutate() ?: tileIdleBg
                elevation = dp(2).toFloat()
                layoutParams = LinearLayout.LayoutParams(tileW, tileH)
            }
            val iv = ImageView(this).apply {
                if (cached != null) {
                    setImageDrawable(cached.first)
                    if (cached.second) {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setPadding(0, 0, 0, 0)
                    } else {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        val p = dp(14)
                        setPadding(p, p, p, p)
                    }
                } else {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    val p = dp(14)
                    setPadding(p, p, p, p)
                }
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            if (cached == null) {
                DockIconCache.loadAsync(this, pm, ri, accentColor) { entry ->
                    drawableCache.put(pkg, Pair(entry.drawable, entry.hasBanner))
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        iv.setImageDrawable(entry.drawable)
                        if (entry.hasBanner) {
                            iv.scaleType = ImageView.ScaleType.CENTER_CROP
                            iv.setPadding(0, 0, 0, 0)
                        } else {
                            iv.scaleType = ImageView.ScaleType.FIT_CENTER
                            val p = dp(14)
                            iv.setPadding(p, p, p, p)
                        }
                    }
                }
            }
            box.addView(iv)

            val label = TextView(this).apply {
                text = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }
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

            tile.setOnFocusChangeListener { v, focused ->
                box.background = (if (focused) tileFocusedBg else tileIdleBg)
                    .constantState?.newDrawable()?.mutate()
                box.elevation = dp(if (focused) 10 else 2).toFloat()
                label.setTextColor(if (focused) accentColor else Color.WHITE)
                v.animate()
                    .scaleX(if (focused) 1.07f else 1f)
                    .scaleY(if (focused) 1.07f else 1f)
                    .setDuration(90L)
                    .start()
                if (focused) {
                    lastFocusedPkg = pkg
                    lastFocusedIndex = index
                    ensureTileVisible(v)
                }
            }
            tile.setOnClickListener { launchApp(ri) }
            tile.setOnLongClickListener {
                showAppMenu(ri, tile)
                true
            }
            tile.setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_INFO -> {
                        showAppMenu(ri, tile)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        // In RTL horizontal grid: visual LEFT advances +1 column.
                        val next = tileViews.getOrNull(index + 1)
                        if (next != null && (index + 1) / COLS == index / COLS) {
                            next.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        // In RTL horizontal grid: visual RIGHT goes -1 column.
                        if (index % COLS > 0) {
                            tileViews.getOrNull(index - 1)?.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        val upIdx = index - COLS
                        if (upIdx >= 0) {
                            tileViews.getOrNull(upIdx)?.requestFocus()
                        } else {
                            filterBtn.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        val downIdx = index + COLS
                        if (downIdx < tileViews.size) {
                            tileViews[downIdx].requestFocus()
                        } else if (index / COLS < (tileViews.size - 1) / COLS) {
                            tileViews.lastOrNull()?.requestFocus()
                        }
                        true
                    }
                    else -> false
                }
            }

            rowLayout?.addView(tile)
            tileViews.add(tile)
        }

        // Fill trailing spacer slots in the last row so column widths match 6 columns evenly.
        val rem = shownApps.size % COLS
        if (rem != 0 && rowLayout != null) {
            for (s in 0 until (COLS - rem)) {
                val spacer = View(this).apply {
                    isFocusable = false
                    layoutParams = LinearLayout.LayoutParams(0, dp(114), 1f).apply {
                        marginStart = dp(6)
                        marginEnd = dp(6)
                    }
                }
                rowLayout.addView(spacer)
            }
        }

        // Pass 2: explicit nextFocus links + filterBtn DOWN -> tile 0.
        for (idx in tileViews.indices) {
            val t = tileViews[idx]
            t.nextFocusLeftId = if ((idx + 1) % COLS != 0 && idx + 1 < tileViews.size) tileViews[idx + 1].id else t.id
            t.nextFocusRightId = if (idx % COLS > 0) tileViews[idx - 1].id else t.id
            t.nextFocusUpId = if (idx >= COLS) tileViews[idx - COLS].id else filterBtn.id
            val downTarget = when {
                idx + COLS < tileViews.size -> tileViews[idx + COLS].id
                idx / COLS < (tileViews.size - 1) / COLS -> tileViews.last().id
                else -> t.id
            }
            t.nextFocusDownId = downTarget
        }
        filterBtn.nextFocusDownId = tileViews.first().id
        filterBtn.nextFocusLeftId = filterBtn.id
        filterBtn.nextFocusRightId = filterBtn.id

        val targetIdx = if (!restorePkg.isNullOrBlank()) {
            val found = shownApps.indexOfFirst { it.activityInfo.packageName == restorePkg }
            if (found >= 0) found else if (restoreIdx >= 0) restoreIdx.coerceIn(0, tileViews.lastIndex) else 0
        } else if (restoreIdx >= 0) {
            restoreIdx.coerceIn(0, tileViews.lastIndex)
        } else {
            0
        }
        val targetTile = tileViews.getOrNull(targetIdx)

        // Request synchronously first when preserving focus to eliminate any header focus flash.
        if (restoreScrollY >= 0 && targetTile != null) {
            targetTile.requestFocus()
        }
        gridScroll.post {
            if (restoreScrollY >= 0) {
                gridScroll.scrollTo(0, restoreScrollY.coerceAtLeast(0))
            } else {
                gridScroll.scrollTo(0, 0)
            }
            targetTile?.let { t ->
                if (t.isAttachedToWindow) {
                    t.requestFocus()
                    if (restoreScrollY >= 0) ensureTileVisible(t)
                }
            }
        }
    }

    private fun ensureTileVisible(v: View) {
        gridScroll.post {
            val parentRow = v.parent as? View ?: return@post
            val top = parentRow.top
            val bottom = parentRow.bottom
            val curY = gridScroll.scrollY
            val visH = gridScroll.height
            if (visH <= 0) return@post
            val pad = dp(18)
            if (top - pad < curY) {
                gridScroll.scrollTo(0, (top - pad).coerceAtLeast(0))
            } else if (bottom + pad > curY + visH) {
                gridScroll.scrollTo(0, (bottom + pad - visH).coerceAtLeast(0))
            }
        }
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

    private fun restoreFocusToTile(pkg: String, fallbackIdx: Int, anchor: View?) {
        val target = (anchor?.takeIf { it.isAttachedToWindow && it.visibility == View.VISIBLE })
            ?: tileViews.firstOrNull { it.tag == pkg }
            ?: tileViews.getOrNull(fallbackIdx.coerceIn(0, (tileViews.size - 1).coerceAtLeast(0)))
        if (target != null) {
            try { target.requestFocus() } catch (_: Throwable) { }
            try {
                target.post {
                    if (target.isAttachedToWindow && target.visibility == View.VISIBLE && currentFocus !== target) {
                        target.requestFocus()
                    }
                }
            } catch (_: Throwable) { }
        } else if (shownApps.isEmpty()) {
            try { filterBtn.requestFocus() } catch (_: Throwable) { }
        }
    }

    private fun showAppMenu(ri: ResolveInfo, anchor: View) {
        val pm = packageManager
        val pkg = ri.activityInfo.packageName
        val tileIdx = shownApps.indexOfFirst { it.activityInfo.packageName == pkg }.let {
            if (it >= 0) it else lastFocusedIndex
        }
        val savedScrollY = gridScroll.scrollY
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
                    restoreFocusToTile(pkg, tileIdx, anchor)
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
                    pendingRestoreScrollY = savedScrollY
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
                        startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
                    } catch (_: Throwable) {
                    }
                }
            }
        }, {
            restoreFocusToTile(pkg, tileIdx, anchor)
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