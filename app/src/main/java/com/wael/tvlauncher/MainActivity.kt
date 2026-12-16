package com.wael.tvlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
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
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.athan.AthanScheduler
import com.wael.tvlauncher.bridge.AdhanBridge
import com.wael.tvlauncher.bridge.SettingsBridge
import com.wael.tvlauncher.bridge.SystemBridge
import com.wael.tvlauncher.home.HomeModule
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject

class MainActivity : Activity() {
    companion object {
        private var onboardingLaunchedThisRun = false
        private const val DOCK_TILE_W_DP = 132f
        private const val DOCK_TILE_H_DP = 76f
        private const val DOCK_TILE_RADIUS_DP = 14f
        private const val DOCK_RING_DP = 2.5f
    }

    private lateinit var webView: WebView
    private lateinit var root: FrameLayout
    private lateinit var topBar: LinearLayout
    private lateinit var toolsInline: LinearLayout
    private lateinit var dock: LinearLayout

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var currentPanel: String = "prayer"
    private var movingDockPkg: String? = null

    private var btnApps: Button? = null
    private var btnSettings: Button? = null
    private var btnDeviceSettings: Button? = null
    private var toolsBtn: Button? = null

    private var arrowLeft: Button? = null
    private var arrowRight: Button? = null
    private var cardGhost: View? = null
    private var adhkarGhost: View? = null

    private val dockApps = mutableListOf<ResolveInfo>()
    private val dominantColorCache = HashMap<String, Int>()
    private var cardRectReady = false

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            runOnUiThread {
                try { SystemBridge.invalidateAppCache() } catch (_: Throwable) { }
                try { webView.reload() } catch (_: Throwable) { }
                try { applyTopBarPrefs() } catch (_: Throwable) { }
                try { buildDock() } catch (_: Throwable) { }
                try { ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this@MainActivity), accentColor) } catch (_: Throwable) { }
                try { AthanScheduler.scheduleAll(this@MainActivity) } catch (_: Throwable) { }
                try { LiveDataSyncService.schedule(this@MainActivity) } catch (_: Throwable) { }
                Thread {
                    try { LiveDataSyncService.syncWeather(this@MainActivity) } catch (_: Throwable) { }
                }.start()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)

        try { AthanScheduler.scheduleAll(this) } catch (_: Throwable) { }
        try { LiveDataSyncService.schedule(this) } catch (_: Throwable) { }
        Thread {
            try { LiveDataSyncService.syncWeather(this) } catch (_: Throwable) { }
        }.start()

        window.decorView.setBackgroundColor(Color.BLACK)

        root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
        }

        // Passive home WebView + full unified JS bridges.
        webView = HomeModule.createWebView(
            context = this,
            onCardRect = { json -> runOnUiThread { applyRect(json, isCard = true) } },
            onAdhkarRect = { json -> runOnUiThread { applyRect(json, isCard = false) } },
            onAccentColor = { rgb -> runOnUiThread { applyAccentColor(rgb) } },
            onOpenDetail = { panel -> runOnUiThread { openDetail(panel) } },
            onPanelChanged = { panel -> if (panel.isNotBlank()) currentPanel = panel },
            extraInterfaces = mapOf(
                "AndroidSettings" to SettingsBridge(this),
                "AndroidTV" to SystemBridge(this),
                "AdhanTV" to AdhanBridge(this)
            )
        )
        root.addView(
            webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // Top Bar: preserved 4 primary buttons + inline expanding Tools strip.
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            setPadding(dp(36), dp(14), dp(36), dp(8))
        }
        btnApps = glassPill("التطبيقات", "\uD83D\uDCF1") {
            startActivity(Intent(this@MainActivity, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
        }
        btnSettings = glassPill("الإعدادات", "\u2699\uFE0F") {
            startActivity(Intent(this@MainActivity, SettingsActivity::class.java).putExtra("accentColor", accentColor))
        }
        btnDeviceSettings = glassPill("إعدادات الجهاز", "\uD83D\uDCFA") {
            openDeviceSettingsSafe()
        }
        toolsBtn = glassPill("الأدوات", "\uD83E\uDDF0") { toggleTools() }

        topBar.addView(btnApps)
        topBar.addView(btnSettings)
        topBar.addView(btnDeviceSettings)
        topBar.addView(toolsBtn)

        // Inline horizontal tools row (opens next to الأدوات in the same top row).
        toolsInline = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            visibility = if (SettingsStore.getBooleanSafely(SettingsStore.prefs(this@MainActivity), SettingsStore.KEY_TOOLSPINNEDOPEN, false)) View.VISIBLE else View.GONE
            setPadding(dp(4), 0, dp(4), 0)
        }
        toolsInline.addView(glassPill("المصحف", "\uD83D\uDCD6") {
            startActivity(Intent(this@MainActivity, QuranActivity::class.java))
        })
        toolsInline.addView(glassPill("الحديث", "\uD83D\uDCDC") {
            startActivity(Intent(this@MainActivity, HadithActivity::class.java))
        })
        toolsInline.addView(glassPill("الإذاعة", "\uD83D\uDCFB") { toggleRadioQuick() })
        toolsInline.addView(glassPill("الواي فاي", "\uD83D\uDCF6") { openWifiSettingsSafe() })
        topBar.addView(toolsInline)

        root.addView(
            topBar,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START
            }
        )

        // Native Dock sitting neatly above compact info bar & ticker (SaudiTV DockRow geometry).
        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            setPadding(dp(24), dp(4), dp(24), dp(4))
            background = null
        }
        root.addView(
            dock,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(76)
            }
        )

        // Subtle Classic Card step arrows (RTL: left arrow advances to next tab, right arrow goes back).
        arrowLeft = cardStepArrow("\u25C4") { flipCard("next") }
        arrowRight = cardStepArrow("\u25BA") { flipCard("prev") }
        root.addView(arrowLeft, FrameLayout.LayoutParams(dp(38), dp(38)))
        root.addView(arrowRight, FrameLayout.LayoutParams(dp(38), dp(38)))

        // Ghost overlay aligned over WebView Classic #main-info-card.
        cardGhost = View(this).apply {
            id = View.generateViewId()
            setBackgroundColor(Color.TRANSPARENT)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { openCurrentCardDetail() }
            setOnFocusChangeListener { _, hasFocus ->
                evalHomeJs("window.sauditvSetFocused && window.sauditvSetFocused($hasFocus); window.sauditvHold && window.sauditvHold($hasFocus);")
            }
            setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        flipCard("next")
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        flipCard("prev")
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        openCurrentCardDetail()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        val target = adhkarGhost?.takeIf { it.visibility == View.VISIBLE } ?: firstDockChild()
                        target?.requestFocus()
                        target != null
                    }
                    else -> false
                }
            }
        }
        val fallbackCardLp = FrameLayout.LayoutParams(dp(420), dp(220)).apply {
            leftMargin = resources.displayMetrics.widthPixels / 2
            topMargin = dp(84)
        }
        root.addView(cardGhost, fallbackCardLp)

        // Ghost overlay aligned over WebView #btn-adhkar pill.
        adhkarGhost = View(this).apply {
            id = View.generateViewId()
            setBackgroundColor(Color.TRANSPARENT)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener {
                startActivity(Intent(this@MainActivity, AdhkarActivity::class.java))
            }
            setOnFocusChangeListener { _, hasFocus ->
                evalHomeJs("window.sauditvAdFocused && window.sauditvAdFocused($hasFocus);")
            }
            setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN &&
                    (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)
                ) {
                    startActivity(Intent(this@MainActivity, AdhkarActivity::class.java))
                    return@setOnKeyListener true
                }
                false
            }
        }
        val fallbackAdhkarLp = FrameLayout.LayoutParams(dp(200), dp(54)).apply {
            leftMargin = dp(100)
            topMargin = resources.displayMetrics.heightPixels / 2
        }
        root.addView(adhkarGhost, fallbackAdhkarLp)

        setContentView(root)

        val filter = IntentFilter("com.wael.tvlauncher.SETTINGS_CHANGED")
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(settingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(settingsReceiver, filter)
            }
        } catch (_: Throwable) {
        }

        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")

        applyTopBarPrefs()
        buildDock()
        ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)
        updateFocusChains()

        // Initial focus on first visible top-bar pill.
        topBar.post { firstTopPill()?.requestFocus() }

        // Interactive first-run onboarding in its own focusable modal activity (not inside passive WebView).
        val prefs = SettingsStore.prefs(this)
        if (!SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_ONBOARDINGDONE, false) && !onboardingLaunchedThisRun) {
            onboardingLaunchedThisRun = true
            topBar.postDelayed({
                if (!isFinishing) {
                    startActivity(Intent(this, OnboardingActivity::class.java).putExtra("accentColor", accentColor))
                }
            }, 350L)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density

    private fun isRtlLayout(): Boolean =
        root.layoutDirection == View.LAYOUT_DIRECTION_RTL ||
            resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL

    private fun firstDockChild(): View? = if (dock.childCount > 0) dock.getChildAt(0) else null

    private fun firstTopPill(): View? {
        for (i in 0 until topBar.childCount) {
            val v = topBar.getChildAt(i)
            if (v.visibility == View.VISIBLE && v !== toolsInline && v.isFocusable) return v
        }
        return null
    }

    private fun glassPill(label: String, icon: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.id = View.generateViewId()
        b.text = "$icon  $label"
        b.isAllCaps = false
        b.setOnClickListener { onClick() }
        b.gravity = Gravity.CENTER
        b.setPadding(dp(14), 0, dp(14), 0)
        b.textSize = 13f
        b.setTextColor(Color.WHITE)
        val alpha = SettingsStore.getFloatSafely(SettingsStore.prefs(this), SettingsStore.KEY_TOPBARALPHA, 0.78f)
        b.background = ColorEngine.pillBackground(resources.displayMetrics.density, alpha, accentColor, focused = false)
        b.elevation = dp(3).toFloat()
        b.setOnFocusChangeListener { v, hasFocus ->
            val sp = SettingsStore.prefs(this)
            val curAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARALPHA, 0.78f)
            v.background = ColorEngine.pillBackground(resources.displayMetrics.density, curAlpha, accentColor, hasFocus)
            v.elevation = dp(if (hasFocus) 7 else 3).toFloat()
            v.animate().scaleX(if (hasFocus) 1.06f else 1f).scaleY(if (hasFocus) 1.06f else 1f).setDuration(130L).start()
        }
        b.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(36)
        ).apply { setMargins(dp(3), dp(2), dp(3), dp(2)) }
        return b
    }

    private fun cardStepArrow(symbol: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = symbol
            isAllCaps = false
            isFocusable = false
            isFocusableInTouchMode = false
            textSize = 13f
            setTextColor(Color.argb(215, 255, 255, 255))
            setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(120, 16, 22, 34))
                setStroke(dp(1), Color.argb(70, 255, 255, 255))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun applyTopBarPrefs() {
        val prefs = SettingsStore.prefs(this)
        val pinned = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_TOOLSPINNEDOPEN, false)
        if (pinned && toolsInline.visibility != View.VISIBLE) {
            toolsInline.visibility = View.VISIBLE
        }
    }

    private fun toggleTools() {
        if (toolsInline.visibility == View.VISIBLE) {
            toolsInline.visibility = View.GONE
            toolsBtn?.requestFocus()
        } else {
            toolsInline.visibility = View.VISIBLE
            toolsInline.getChildAt(0)?.requestFocus()
        }
        ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)
        updateFocusChains()
    }

    private fun openDeviceSettingsSafe() {
        val candidates = listOf(
            Intent(Settings.ACTION_SETTINGS),
            Intent("android.settings.SETTINGS"),
            Intent(Settings.ACTION_WIFI_SETTINGS)
        )
        for (i in candidates) {
            try {
                startActivity(i)
                return
            } catch (_: Throwable) {
            }
        }
    }

    private fun openWifiSettingsSafe() {
        val candidates = listOf(
            Intent(Settings.ACTION_WIFI_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (i in candidates) {
            try {
                startActivity(i)
                return
            } catch (_: Throwable) {
            }
        }
    }

    private fun toggleRadioQuick() {
        val prefs = SettingsStore.prefs(this)
        val playing = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_RADIOPLAYING, false)
        if (playing) {
            try {
                startService(Intent(this, RadioService::class.java).setAction("STOP"))
                Toast.makeText(this, "تم إيقاف الإذاعة", Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
            }
        } else {
            val i = Intent(this, RadioService::class.java).setAction("PLAY")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i)
                else startService(i)
                Toast.makeText(this, "جاري تشغيل الإذاعة...", Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
            }
        }
    }

    private fun openCurrentCardDetail() {
        try {
            webView.evaluateJavascript(
                "(function(){return JSON.stringify({p:(window.sauditvCurrentPanel?window.sauditvCurrentPanel():''),l:(window.sauditvDetailList?window.sauditvDetailList():'')});})();"
            ) { raw ->
                var panel = currentPanel
                var list = "prayer,weather,news,standings,matches,sacred,notes"
                try {
                    val unquoted = if (raw != null && raw.startsWith("\"") && raw.endsWith("\"")) {
                        JSONObject("{\"s\":$raw}").getString("s")
                    } else raw ?: "{}"
                    val o = JSONObject(unquoted)
                    val p = o.optString("p", "")
                    val l = o.optString("l", "")
                    if (p.isNotBlank()) panel = p
                    if (l.isNotBlank()) list = l
                } catch (_: Throwable) {
                }
                openDetail(panel, list)
            }
        } catch (_: Throwable) {
            openDetail(currentPanel)
        }
    }

    private fun openDetail(type: String, panelList: String = "prayer,weather,news,standings,matches,sacred,notes") {
        when (type) {
            "quran" -> {
                startActivity(Intent(this, QuranActivity::class.java))
                return
            }
            "hadith" -> {
                startActivity(Intent(this, HadithActivity::class.java))
                return
            }
            "adhkar" -> {
                startActivity(Intent(this, AdhkarActivity::class.java))
                return
            }
            "radio" -> {
                toggleRadioQuick()
                return
            }
        }
        val i = Intent(this, DetailActivity::class.java).apply {
            putExtra("type", type)
            putExtra("panel", type)
            putExtra("panelList", panelList)
            putExtra("accentColor", accentColor)
        }
        startActivity(i)
    }

    private fun buildDock() {
        dock.removeAllViews()
        dockApps.clear()

        val prefs = SettingsStore.prefs(this)
        val showDock = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWAPPDOCK, true)
        dock.visibility = if (showDock) View.VISIBLE else View.GONE
        if (!showDock) {
            updateFocusChains()
            return
        }

        val pm = packageManager
        val list = queryLaunchableApps(pm)
        val self = packageName
        val filteredList = list.filter { it.activityInfo?.packageName != self }

        val orderStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKORDER, "")
        val order = orderStr.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val chosen = mutableListOf<ResolveInfo>()
        if (order.isNotEmpty()) {
            for (raw in order) {
                val pkg = raw.removePrefix("device:")
                val ri = filteredList.firstOrNull { it.activityInfo.packageName == pkg }
                if (ri != null && chosen.none { it.activityInfo.packageName == pkg }) chosen.add(ri)
            }
        }
        for (ri in filteredList) {
            if (chosen.size >= 8) break
            val pkg = ri.activityInfo.packageName
            if (chosen.none { it.activityInfo.packageName == pkg }) chosen.add(ri)
        }
        dockApps.addAll(chosen.take(8))

        val dockScale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_DOCKSCALE, 1.0f).coerceIn(0.8f, 1.25f)
        val dockGlow = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_DOCKGLOW, true)
        val tileW = dp((DOCK_TILE_W_DP * dockScale).toInt())
        val tileH = dp((DOCK_TILE_H_DP * dockScale).toInt())
        val gap = dp(10)

        for (ri in dockApps) {
            val pkg = ri.activityInfo.packageName
            val banner = try { ri.activityInfo.loadBanner(pm) } catch (_: Throwable) { null }
            val icon = try { ri.loadIcon(pm) } catch (_: Throwable) { null }
            val hasBanner = banner != null && banner !== icon
            val displayDrawable = if (hasBanner) banner else icon
            val customName = prefs.getString("dockName_$pkg", null)
            val label = customName ?: try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }

            val tileRoot = LinearLayout(this).apply {
                id = View.generateViewId()
                tag = pkg
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                clipChildren = false
                clipToPadding = false
                contentDescription = label
                layoutParams = LinearLayout.LayoutParams(tileW, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = gap
                }
            }

            val cardBox = FrameLayout(this).apply {
                clipToOutline = true
                layoutParams = LinearLayout.LayoutParams(tileW, tileH)
            }

            val img = ImageView(this).apply {
                scaleType = if (hasBanner) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                if (!hasBanner) {
                    val pad = dp(14)
                    setPadding(pad, pad, pad, pad)
                }
                setImageDrawable(displayDrawable)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            cardBox.addView(img)
            tileRoot.addView(cardBox)

            val nameView = TextView(this).apply {
                text = label
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(4), dp(5), dp(4), 0)
                setShadowLayer(4f, 0f, 1f, Color.argb(185, 0, 0, 0))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            tileRoot.addView(nameView)

            val domColor = dominantColorCached(pkg, displayDrawable)
            styleDockTile(cardBox, nameView, domColor, focused = false, isMoving = (movingDockPkg == pkg), dockGlow = dockGlow)

            tileRoot.setOnFocusChangeListener { v, hasFocus ->
                styleDockTile(cardBox, nameView, domColor, hasFocus, isMoving = (movingDockPkg == pkg), dockGlow = dockGlow)
                v.animate()
                    .scaleX(if (hasFocus) 1.06f else 1f)
                    .scaleY(if (hasFocus) 1.06f else 1f)
                    .translationY(if (hasFocus) -dp(3).toFloat() else 0f)
                    .setDuration(140L)
                    .start()
            }

            tileRoot.setOnClickListener {
                if (movingDockPkg == pkg) {
                    movingDockPkg = null
                    styleDockTile(cardBox, nameView, domColor, tileRoot.hasFocus(), isMoving = false, dockGlow = dockGlow)
                    return@setOnClickListener
                }
                movingDockPkg = null
                try {
                    val launch = pm.getLaunchIntentForPackage(pkg) ?: pm.getLeanbackLaunchIntentForPackage(pkg)
                    if (launch != null) startActivity(launch)
                } catch (_: Throwable) {
                }
            }

            tileRoot.setOnLongClickListener {
                showDockMenu(ri)
                true
            }

            tileRoot.setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                if (movingDockPkg == pkg) {
                    val rtl = isRtlLayout()
                    when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            moveDockItem(pkg, if (rtl) 1 else -1)
                            return@setOnKeyListener true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            moveDockItem(pkg, if (rtl) -1 else 1)
                            return@setOnKeyListener true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BACK -> {
                            movingDockPkg = null
                            styleDockTile(cardBox, nameView, domColor, tileRoot.hasFocus(), isMoving = false, dockGlow = dockGlow)
                            return@setOnKeyListener true
                        }
                    }
                }
                if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    val openGrid = SettingsStore.getBooleanSafely(
                        SettingsStore.prefs(this@MainActivity),
                        SettingsStore.KEY_OPENAPPSGRIDONDOCKDOWN,
                        true
                    )
                    if (openGrid) {
                        startActivity(Intent(this@MainActivity, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
                        return@setOnKeyListener true
                    }
                }
                false
            }

            dock.addView(tileRoot)
        }
        updateFocusChains()
    }

    private fun styleDockTile(
        cardBox: FrameLayout,
        nameView: TextView,
        domColor: Int,
        focused: Boolean,
        isMoving: Boolean,
        dockGlow: Boolean
    ) {
        val d = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpF(DOCK_TILE_RADIUS_DP)
            if (focused && dockGlow) {
                setColor(Color.argb(185, Color.red(domColor), Color.green(domColor), Color.blue(domColor)))
            } else {
                setColor(Color.argb(205, 28, 34, 48))
            }
            val strokeW = dpF(if (focused || isMoving) DOCK_RING_DP else 1f).toInt().coerceAtLeast(1)
            val strokeColor = when {
                isMoving -> accentColor
                focused -> Color.rgb(220, 229, 245)
                else -> Color.argb(90, 255, 255, 255)
            }
            setStroke(strokeW, strokeColor)
        }
        cardBox.background = d
        cardBox.elevation = if (focused) dp(8).toFloat() else dp(2).toFloat()
        nameView.setTextColor(if (focused) Color.rgb(220, 229, 245) else Color.WHITE)
    }

    private fun queryLaunchableApps(pm: PackageManager): List<ResolveInfo> {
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
                if (!map.containsKey(pkg)) map[pkg] = ri
            }
        }
        return map.values.toList()
    }

    private fun showDockMenu(ri: ResolveInfo) {
        val pm = packageManager
        val pkg = ri.activityInfo.packageName
        val prefs = SettingsStore.prefs(this)
        val label = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }
        val favorites = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKFAVORITES, "")
            .split(",").filter { it.isNotBlank() }.toMutableSet()
        val isFav = pkg in favorites
        val items = arrayOf(
            "تحريك بالريموت",
            "تقديم",
            "تأخير",
            "تعديل الاسم",
            if (isFav) "إزالة من المفضلة" else "إضافة إلى المفضلة",
            "معلومات التطبيق",
            "إلغاء التثبيت",
            "إزالة من الشريط"
        )
        AlertDialog.Builder(this)
            .setTitle(label)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        movingDockPkg = pkg
                        buildDock()
                        dock.findViewWithTag<View>(pkg)?.requestFocus()
                        Toast.makeText(this, "استخدم ◄ ► لنقل التطبيق ثم اضغط موافق", Toast.LENGTH_SHORT).show()
                    }
                    1 -> moveDockItem(pkg, -1)
                    2 -> moveDockItem(pkg, 1)
                    3 -> renameDockItem(pkg, label)
                    4 -> {
                        if (isFav) favorites.remove(pkg) else favorites.add(pkg)
                        prefs.edit().putString(SettingsStore.KEY_DOCKFAVORITES, favorites.joinToString(",")).apply()
                        Toast.makeText(this, if (isFav) "أُزيل من المفضلة" else "أُضيف للمفضلة", Toast.LENGTH_SHORT).show()
                    }
                    5 -> {
                        try {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                        } catch (_: Throwable) {
                        }
                    }
                    6 -> {
                        try {
                            startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
                        } catch (_: Throwable) {
                        }
                    }
                    7 -> {
                        for (i in 0 until dock.childCount) {
                            val v = dock.getChildAt(i)
                            if (v.tag == pkg) {
                                dock.removeViewAt(i)
                                break
                            }
                        }
                        dockApps.removeAll { it.activityInfo.packageName == pkg }
                        saveDockOrder()
                        updateFocusChains()
                    }
                }
            }
            .show()
    }

    private fun moveDockItem(pkg: String, delta: Int) {
        val idx = dockApps.indexOfFirst { it.activityInfo.packageName == pkg }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, dockApps.lastIndex)
        if (target == idx) return
        val item = dockApps.removeAt(idx)
        dockApps.add(target, item)
        saveDockOrder()
        buildDock()
        dock.findViewWithTag<View>(pkg)?.requestFocus()
    }

    private fun saveDockOrder() {
        val prefs = SettingsStore.prefs(this)
        prefs.edit().putString(SettingsStore.KEY_DOCKORDER, dockApps.joinToString(",") { it.activityInfo.packageName }).apply()
    }

    private fun renameDockItem(pkg: String, defaultLabel: String) {
        val prefs = SettingsStore.prefs(this)
        val input = EditText(this)
        input.setText(prefs.getString("dockName_$pkg", defaultLabel) ?: defaultLabel)
        AlertDialog.Builder(this)
            .setTitle("تعديل الاسم")
            .setView(input)
            .setPositiveButton("حفظ") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isBlank() || name == defaultLabel) prefs.edit().remove("dockName_$pkg").apply()
                else prefs.edit().putString("dockName_$pkg", name).apply()
                buildDock()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun applyRect(json: String, isCard: Boolean) {
        try {
            val o = JSONObject(json)
            val rootW = if (root.width > 0) root.width.toDouble() else resources.displayMetrics.widthPixels.toDouble()
            val rootH = if (root.height > 0) root.height.toDouble() else resources.displayMetrics.heightPixels.toDouble()
            val viewW = o.optDouble("viewW", 0.0)
            val viewH = o.optDouble("viewH", 0.0)
            val density = resources.displayMetrics.density.toDouble()
            val sx = if (viewW > 1.0) rootW / viewW else density
            val sy = if (viewH > 1.0) rootH / viewH else density

            val x = (o.optDouble("x", 0.0) * sx).toInt()
            val y = (o.optDouble("y", 0.0) * sy).toInt()
            val rawW = if (o.has("width")) o.optDouble("width", 1.0) else o.optDouble("w", 1.0)
            val rawH = if (o.has("height")) o.optDouble("height", 1.0) else o.optDouble("h", 1.0)
            val w = (rawW * sx).coerceAtLeast(dp(40).toDouble()).toInt()
            val h = (rawH * sy).coerceAtLeast(dp(40).toDouble()).toInt()

            val target = if (isCard) cardGhost else adhkarGhost
            var clampedY = y
            if (isCard) {
                val topBound = (if (topBar.height > 0) topBar.height else dp(60)) + dp(6)
                val dockTop = if (dock.height > 0) (rootH.toInt() - dock.height - dp(84)) else (rootH.toInt() - dp(190))
                val bottomBound = (dockTop - h).coerceAtLeast(topBound)
                clampedY = y.coerceIn(topBound, bottomBound)
            }

            val lp = FrameLayout.LayoutParams(w, h).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = x.coerceIn(0, (rootW.toInt() - w).coerceAtLeast(0))
                topMargin = clampedY
            }
            target?.layoutParams = lp
            target?.requestLayout()

            if (isCard) {
                if (!cardRectReady && w > dp(40) && h > dp(40)) {
                    cardRectReady = true
                    updateFocusChains()
                }
                val arrowSize = dp(38)
                val midY = clampedY + (h / 2) - (arrowSize / 2)
                arrowLeft?.layoutParams = FrameLayout.LayoutParams(arrowSize, arrowSize).apply {
                    gravity = Gravity.TOP or Gravity.LEFT
                    leftMargin = (lp.leftMargin - arrowSize - dp(6)).coerceAtLeast(dp(8))
                    topMargin = midY
                }
                arrowLeft?.requestLayout()

                arrowRight?.layoutParams = FrameLayout.LayoutParams(arrowSize, arrowSize).apply {
                    gravity = Gravity.TOP or Gravity.LEFT
                    leftMargin = (lp.leftMargin + w + dp(6)).coerceAtMost(rootW.toInt() - arrowSize - dp(8))
                    topMargin = midY
                }
                arrowRight?.requestLayout()
            }
        } catch (_: Throwable) {
        }
    }

    private fun updateFocusChains() {
        val cardId = cardGhost?.id ?: View.NO_ID
        val dockId = firstDockChild()?.id ?: View.NO_ID
        val downTarget = if (cardRectReady && cardId != View.NO_ID) cardId else dockId
        val rtl = isRtlLayout()

        val topList = mutableListOf<View>()
        for (i in 0 until topBar.childCount) {
            val c = topBar.getChildAt(i)
            if (c.visibility != View.VISIBLE) continue
            if (c === toolsInline) {
                for (j in 0 until toolsInline.childCount) {
                    val tool = toolsInline.getChildAt(j)
                    if (tool.visibility == View.VISIBLE) topList.add(tool)
                }
            } else if (c.isFocusable) {
                topList.add(c)
            }
        }
        FocusEngine.wireRow(topList, isRtl = rtl, upId = View.NO_ID, downId = downTarget, wrap = false)

        val anchorTop = firstTopPill()?.id ?: View.NO_ID
        cardGhost?.let { cg ->
            cg.nextFocusUpId = anchorTop
            cg.nextFocusDownId = dockId
            cg.nextFocusLeftId = View.NO_ID
            cg.nextFocusRightId = View.NO_ID
        }
        adhkarGhost?.let { ag ->
            ag.nextFocusUpId = cardId
            ag.nextFocusDownId = dockId
            ag.nextFocusLeftId = cardId
            ag.nextFocusRightId = cardId
        }
        cardGhost?.let { cg ->
            adhkarGhost?.id?.takeIf { it != View.NO_ID }?.let { adId ->
                if (rtl) cg.nextFocusLeftId = adId else cg.nextFocusRightId = adId
            }
        }

        val dockList = (0 until dock.childCount).map { dock.getChildAt(it) }
        val upFromDock = if (cardRectReady && cardId != View.NO_ID) cardId else anchorTop
        FocusEngine.wireRow(dockList, isRtl = rtl, upId = upFromDock, downId = View.NO_ID, wrap = false)
    }

    private fun applyAccentColor(rgb: String) {
        try {
            val parts = rgb.split(",")
            if (parts.size == 3) {
                accentColor = Color.rgb(
                    parts[0].trim().toInt().coerceIn(0, 255),
                    parts[1].trim().toInt().coerceIn(0, 255),
                    parts[2].trim().toInt().coerceIn(0, 255)
                )
            }
        } catch (_: Throwable) {
        }
        ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)
    }

    private fun flipCard(dir: String) {
        evalHomeJs("if(window.__onHomeFlip){window.__onHomeFlip('$dir');}")
    }

    private fun evalHomeJs(js: String) {
        try {
            webView.evaluateJavascript("(function(){try{$js}catch(e){}})();", null)
        } catch (_: Throwable) {
        }
    }

    private fun dominantColorCached(pkg: String, d: Drawable?): Int {
        dominantColorCache[pkg]?.let { return it }
        val c = dominantColor(d)
        dominantColorCache[pkg] = c
        return c
    }

    private fun dominantColor(d: Drawable?): Int {
        if (d == null) return Color.GRAY
        var bmp: Bitmap? = null
        var small: Bitmap? = null
        return try {
            val size = dp(32).coerceAtLeast(8)
            bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            small = Bitmap.createScaledBitmap(bmp, 16, 16, true)
            var best = Color.GRAY
            var bestScore = -1f
            for (y in 0 until small.height) {
                for (x in 0 until small.width) {
                    val c = small.getPixel(x, y)
                    if (Color.alpha(c) < 128) continue
                    val hsv = FloatArray(3)
                    Color.colorToHSV(c, hsv)
                    val score = hsv[1] * hsv[2]
                    if (score > bestScore) {
                        bestScore = score
                        best = c
                    }
                }
            }
            best
        } catch (_: Throwable) {
            Color.GRAY
        } finally {
            try { if (small != null && small !== bmp) small.recycle() } catch (_: Throwable) { }
            try { bmp?.recycle() } catch (_: Throwable) { }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_DOWN) {
            if (movingDockPkg != null) {
                movingDockPkg = null
                buildDock()
                return true
            }
            val pinned = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_TOOLSPINNEDOPEN, false)
            if (toolsInline.visibility == View.VISIBLE && !pinned) {
                toolsInline.visibility = View.GONE
                updateFocusChains()
                toolsBtn?.requestFocus()
                return true
            }
            firstTopPill()?.requestFocus()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Launcher never exits on Back")
    override fun onBackPressed() {
        // Keep user inside the TV launcher.
    }

    override fun onDestroy() {
        try { unregisterReceiver(settingsReceiver) } catch (_: Throwable) { }
        try {
            webView.removeJavascriptInterface("AndroidHome")
            webView.removeJavascriptInterface("AndroidSettings")
            webView.removeJavascriptInterface("AndroidTV")
            webView.removeJavascriptInterface("AdhanTV")
            webView.destroy()
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }
}