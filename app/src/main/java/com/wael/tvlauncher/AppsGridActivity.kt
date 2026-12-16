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
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.shared.SettingsStore

class AppsGridActivity : Activity() {
    private val allApps = mutableListOf<ResolveInfo>()
    private val shownApps = mutableListOf<ResolveInfo>()
    private val iconCache = HashMap<String, Pair<Drawable?, Boolean>>()

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var favoritesOnly = false
    private lateinit var countBadge: TextView
    private lateinit var filterBtn: Button
    private lateinit var gridAdapter: AppsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        window.decorView.setBackgroundColor(Color.rgb(12, 17, 27))

        loadInstalledApps()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.rgb(12, 17, 27))
            setPadding(dp(36), dp(22), dp(36), dp(20))
        }

        // Top header bar.
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(16))
        }
        val title = TextView(this).apply {
            text = "جميع التطبيقات"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        header.addView(title)

        countBadge = TextView(this).apply {
            text = "  (${shownApps.size})"
            textSize = 15f
            setTextColor(accentColor)
            setPadding(dp(8), 0, dp(12), 0)
        }
        header.addView(countBadge)

        filterBtn = Button(this).apply {
            text = "المفضلة فقط"
            isAllCaps = false
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(dp(16), 0, dp(16), 0)
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, focused = false)
            setOnFocusChangeListener { v, f ->
                v.background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, f)
            }
            setOnClickListener {
                favoritesOnly = !favoritesOnly
                text = if (favoritesOnly) "عرض الكل" else "المفضلة فقط"
                applyFilter()
            }
        }
        header.addView(filterBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)))

        root.addView(header)

        // 6-column TV Grid matching SaudiTV DockRow 132x76 card ratio.
        gridAdapter = AppsAdapter()
        val grid = GridView(this).apply {
            numColumns = 6
            verticalSpacing = dp(16)
            horizontalSpacing = dp(14)
            clipToPadding = false
            setPadding(dp(4), dp(8), dp(4), dp(16))
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            adapter = gridAdapter
            setOnItemClickListener { _, _, pos, _ ->
                launchApp(shownApps[pos])
            }
            setOnItemLongClickListener { _, _, pos, _ ->
                showAppMenu(shownApps[pos])
                true
            }
        }
        root.addView(grid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        grid.requestFocus()
    }

    private fun loadInstalledApps() {
        val pm = packageManager
        val self = packageName
        val map = LinkedHashMap<String, ResolveInfo>()
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        for (i in intents) {
            val res = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) pm.queryIntentActivities(i, PackageManager.MATCH_ALL)
                else pm.queryIntentActivities(i, 0)
            } catch (_: Throwable) {
                emptyList()
            }
            for (ri in res) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == self || map.containsKey(pkg)) continue
                map[pkg] = ri
            }
        }
        allApps.clear()
        allApps.addAll(map.values.sortedBy {
            try { it.loadLabel(pm).toString() } catch (_: Throwable) { it.activityInfo.packageName }
        })
        shownApps.clear()
        shownApps.addAll(allApps)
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
        gridAdapter.notifyDataSetChanged()
    }

    private fun launchApp(ri: ResolveInfo) {
        val pkg = ri.activityInfo.packageName
        try {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
                ?: packageManager.getLeanbackLaunchIntentForPackage(pkg)
            if (launch != null) startActivity(launch)
        } catch (_: Throwable) {
        }
    }

    private fun showAppMenu(ri: ResolveInfo) {
        val pm = packageManager
        val pkg = ri.activityInfo.packageName
        val prefs = SettingsStore.prefs(this)
        val favs = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKFAVORITES, "")
            .split(",").filter { it.isNotBlank() }.toMutableSet()
        val dockOrder = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKORDER, "")
            .split(",").filter { it.isNotBlank() }.toMutableList()

        val inDock = dockOrder.contains(pkg)
        val isFav = favs.contains(pkg)
        val labels = arrayOf(
            "تشغيل",
            if (inDock) "إزالة من الشريط السريع" else "تثبيت في الشريط السريع",
            if (isFav) "إزالة من المفضلة" else "إضافة إلى المفضلة",
            "معلومات التطبيق",
            "إلغاء التثبيت"
        )
        AlertDialog.Builder(this)
            .setTitle(ri.loadLabel(pm))
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> launchApp(ri)
                    1 -> {
                        if (inDock) dockOrder.remove(pkg) else dockOrder.add(0, pkg)
                        prefs.edit().putString(SettingsStore.KEY_DOCKORDER, dockOrder.joinToString(",")).apply()
                        sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(packageName))
                        Toast.makeText(this, if (inDock) "أُزيل من الشريط" else "ثُبّت في الشريط", Toast.LENGTH_SHORT).show()
                    }
                    2 -> {
                        if (isFav) favs.remove(pkg) else favs.add(pkg)
                        prefs.edit().putString(SettingsStore.KEY_DOCKFAVORITES, favs.joinToString(",")).apply()
                        applyFilter()
                        sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(packageName))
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
            }
            .show()
    }

    private inner class AppsAdapter : BaseAdapter() {
        override fun getCount() = shownApps.size
        override fun getItem(pos: Int) = shownApps[pos]
        override fun getItemId(pos: Int) = pos.toLong()

        override fun getView(pos: Int, convertView: View?, parent: ViewGroup?): View {
            val holder: Holder
            val rowView: LinearLayout
            if (convertView is LinearLayout && convertView.tag is Holder) {
                rowView = convertView
                holder = convertView.tag as Holder
            } else {
                val tileW = dp(132)
                val tileH = dp(76)
                rowView = LinearLayout(this@AppsGridActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    isFocusable = true
                    isFocusableInTouchMode = true
                    clipChildren = false
                    clipToPadding = false
                    layoutParams = AbsListView.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(112)
                    )
                }
                val box = FrameLayout(this@AppsGridActivity).apply {
                    clipToOutline = true
                    layoutParams = LinearLayout.LayoutParams(tileW, tileH)
                }
                val iv = ImageView(this@AppsGridActivity).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
                box.addView(iv)
                val tv = TextView(this@AppsGridActivity).apply {
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(Color.WHITE)
                    setPadding(dp(4), dp(6), dp(4), 0)
                    layoutParams = LinearLayout.LayoutParams(tileW, LinearLayout.LayoutParams.WRAP_CONTENT)
                }
                rowView.addView(box)
                rowView.addView(tv)
                holder = Holder(box, iv, tv)
                rowView.tag = holder
                rowView.setOnFocusChangeListener { v, f ->
                    styleBox(holder.box, holder.label, f)
                    v.animate().scaleX(if (f) 1.06f else 1f).scaleY(if (f) 1.06f else 1f).setDuration(130L).start()
                }
            }

            val ri = shownApps[pos]
            val pkg = ri.activityInfo.packageName
            val pm = packageManager
            val cached = iconCache[pkg] ?: run {
                val banner = try { ri.activityInfo.loadBanner(pm) } catch (_: Throwable) { null }
                val icon = try { ri.loadIcon(pm) } catch (_: Throwable) { null }
                val isBanner = banner != null && banner !== icon
                val pair = Pair(if (isBanner) banner else icon, isBanner)
                iconCache[pkg] = pair
                pair
            }
            holder.image.setImageDrawable(cached.first)
            if (cached.second) {
                holder.image.scaleType = ImageView.ScaleType.CENTER_CROP
                holder.image.setPadding(0, 0, 0, 0)
            } else {
                holder.image.scaleType = ImageView.ScaleType.FIT_CENTER
                val p = dp(14)
                holder.image.setPadding(p, p, p, p)
            }
            holder.label.text = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }
            styleBox(holder.box, holder.label, rowView.hasFocus())
            return rowView
        }

        private fun styleBox(box: FrameLayout, label: TextView, focused: Boolean) {
            box.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(if (focused) Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)) else Color.rgb(30, 38, 56))
                setStroke(
                    dp(if (focused) 2 else 1),
                    if (focused) accentColor else Color.argb(70, 255, 255, 255)
                )
            }
            box.elevation = dp(if (focused) 8 else 2).toFloat()
            label.setTextColor(if (focused) accentColor else Color.WHITE)
        }
    }

    private data class Holder(val box: FrameLayout, val image: ImageView, val label: TextView)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}