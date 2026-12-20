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
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.LruCache
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.athan.AthanScheduler
import com.wael.tvlauncher.bridge.AdhanBridge
import com.wael.tvlauncher.bridge.SettingsBridge
import com.wael.tvlauncher.bridge.SystemBridge
import com.wael.tvlauncher.home.HomeModule
import com.wael.tvlauncher.setup.FullSetupState
import com.wael.tvlauncher.setup.SetupActivity
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject

class MainActivity : Activity() {
    companion object {
        const val EXTRA_SKIP_ONBOARDING_ONCE = "skip_onboarding_once"
        @Volatile
        var onboardingDoneInMemory: Boolean = false
        private const val DOCK_TILE_W_DP = 138f
        private const val DOCK_TILE_H_DP = 78f
        private const val DOCK_TILE_RADIUS_DP = 14f
        private const val DOCK_GLOW_PAD_DP = 16f
        private const val DOCK_RING_DP = 2.2f

        private val dominantColorCache = LruCache<String, Int>(64)
        private val dockDrawableCache = LruCache<String, Pair<Drawable?, Drawable?>>(64)
    }

    private enum class RectTarget { CARD, ADHKAR, WEATHER }

    private var webView: WebView? = null
    private var root: FrameLayout? = null
    private lateinit var topBar: LinearLayout
    private lateinit var toolsInline: LinearLayout
    private lateinit var dock: LinearLayout
    private var homeInitialized = false

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var currentPanel: String = "prayer"
    private var movingDockPkg: String? = null
    private var pendingDockFocusPkg: String? = null
    private var pendingDockFocusIdx: Int = -1
    private var suppressDockDismissRefocus: Boolean = false

    private data class DockTileStyleMeta(
        val cardBox: FrameLayout,
        val haloView: View,
        val outerFrameView: View,
        val shineView: View,
        val nameView: TextView,
        val domColor: Int,
        val pkg: String,
        val hasBanner: Boolean
    )

    private var btnApps: Button? = null
    private var btnSettings: Button? = null
    private var btnDeviceSettings: Button? = null
    private var toolsBtn: Button? = null
    private var btnHomeSetup: Button? = null

    private var cardGhost: View? = null
    private var adhkarGhost: View? = null
    private var weatherGhost: View? = null
    private var dockScroll: HorizontalScrollView? = null
    private var radioPill: Button? = null
    private var cardTabsEntered = false

    private val dockApps = mutableListOf<ResolveInfo>()
    private var cardRectReady = false
    private var adhkarRectReady = false
    private var weatherRectReady = true
    private var receiverRegistered = false
    private var isActivityResumed = false
    private var prefsDirtyForResume = false
    private var lastPrefsStamp = 0L
    private var lastWeatherSyncMs = 0L
    private var lastCardRectKey = ""
    private var lastAdhkarRectKey = ""
    private var lastWeatherRectKey = ""
    private var dockBottomMarginPx = 0
    private var lastChromeHeightPx = 0
    private var lastViewHeightCss = 0
    private val ioExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val dockPulseAnimators = HashMap<View, android.animation.ObjectAnimator>()
    private val dockShineAnimators = HashMap<View, android.animation.ObjectAnimator>()
    private val rescueHandler = Handler(Looper.getMainLooper())
    private var rescueOverlay: View? = null
    private var homeWebLoaded = false
    private val rescueTimeoutRunnable = Runnable {
        if (!homeWebLoaded && !cardRectReady && !isFinishing && !isDestroyed) {
            showRescueOverlay()
        }
    }

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!homeInitialized) return
            if (intent?.hasExtra("radioPlaying") == true) {
                if (isActivityResumed) {
                    runOnUiThread { try { updateRadioButton() } catch (_: Throwable) { } }
                }
                return
            }
            prefsDirtyForResume = true
            // Defer heavy WebView + Dock + Weather sync until Home resumes so sub-screens never stutter.
            if (isActivityResumed) {
                runOnUiThread {
                    if (isActivityResumed && !isFinishing) {
                        applyFreshPrefsToHome()
                        prefsDirtyForResume = false
                    }
                }
            }
        }
    }

    private fun applyFreshPrefsToHome() {
        val sp = SettingsStore.prefs(this)
        lastPrefsStamp = sp.getLong("__last_updated_ms", 0L)
        accentColor = SettingsStore.resolveAccentColor(this)
        try { SystemBridge.invalidateAppCache() } catch (_: Throwable) { }
        // Push updated prefs to passive WebView without a full page reload (eliminates flash/clicks).
        evalHomeJs("window.__onNativePrefsChanged && window.__onNativePrefsChanged();")
        try { applyTopBarPrefs() } catch (_: Throwable) { }
        try { applyCenterCardVisibilityFromPrefs() } catch (_: Throwable) { }
        try { buildDock() } catch (_: Throwable) { }
        try { ColorEngine.applyTopBar(topBar, sp, accentColor) } catch (_: Throwable) { }
        try { updateRadioButton() } catch (_: Throwable) { }
        ioExecutor.execute {
            try { AthanScheduler.scheduleAll(this) } catch (_: Throwable) { }
            try { LiveDataSyncService.schedule(this) } catch (_: Throwable) { }
            val now = System.currentTimeMillis()
            if (now - lastWeatherSyncMs > 15_000L) {
                lastWeatherSyncMs = now
                try { LiveDataSyncService.syncWeather(this) } catch (_: Throwable) { }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // First line: block the home UI until onboarding is complete, so the wizard
        // is the very first screen with no flash of the launcher behind it.
        val onboardingPrefs = SettingsStore.prefs(this)
        val skipOnce = intent?.getBooleanExtra(EXTRA_SKIP_ONBOARDING_ONCE, false) == true
        if (skipOnce) { try { intent?.removeExtra(EXTRA_SKIP_ONBOARDING_ONCE) } catch (_: Throwable) { } }
        val onboardingDonePersisted = onboardingDoneInMemory || SettingsStore.getBooleanSafely(onboardingPrefs, SettingsStore.KEY_ONBOARDINGDONE, false)
        if (!skipOnce && !onboardingDonePersisted) {
            try {
                startActivity(Intent(this, OnboardingActivity::class.java))
            } catch (_: Throwable) {
            }
            finish()
            try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
            return
        }
        SettingsStore.ensureDefaults(this)
        onboardingDoneInMemory = true
        applyImmersiveFullscreen()
        // Keep the launcher screen awake so the TV does not blank it (black flash on idle).
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.setBackgroundColor(Color.rgb(11, 15, 23))
        window.decorView.isSoundEffectsEnabled = false
        initHomeUi()
    }

    @Suppress("DEPRECATION")
    private fun applyImmersiveFullscreen() {
        val flags = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        if (window.decorView.systemUiVisibility != flags) {
            window.decorView.systemUiVisibility = flags
        }
    }

    private fun initHomeUi() {
        if (homeInitialized) return
        homeInitialized = true

        // Keep radio state consistent with real running service.
        val prefs = SettingsStore.prefs(this)
        lastPrefsStamp = prefs.getLong("__last_updated_ms", 0L)
        accentColor = SettingsStore.resolveAccentColor(this)
        if (!RadioService.isPlaying && SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_RADIOPLAYING, false)) {
            prefs.edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, false).apply()
        }

        try { AthanScheduler.scheduleAll(this) } catch (_: Throwable) { }
        try { LiveDataSyncService.schedule(this) } catch (_: Throwable) { }
        lastWeatherSyncMs = System.currentTimeMillis()
        ioExecutor.execute {
            try { LiveDataSyncService.syncWeather(this) } catch (_: Throwable) { }
        }

        val rootLayout = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            isSoundEffectsEnabled = false
        }
        root = rootLayout

        // Passive home WebView + full unified JS bridges (strictly unfocusable).
        val wv = buildHomeWebView()
        webView = wv
        rootLayout.addView(
            wv,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // Top Bar: preserved 4 primary buttons + inline expanding Tools strip.
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            isSoundEffectsEnabled = false
            setPadding(dp(26), dp(6), dp(26), dp(4))
        }
        btnApps = glassPill("التطبيقات", "\uD83D\uDCF1") {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
        }
        btnSettings = glassPill("الإعدادات", "\u2699\uFE0F") {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, SettingsActivity::class.java).putExtra("accentColor", accentColor))
        }
        btnDeviceSettings = glassPill("إعدادات الجهاز", "\uD83D\uDCFA") {
            collapseToolsIfUnpinned()
            openDeviceSettingsSafe()
        }
        toolsBtn = glassPill("الأدوات", "\uD83E\uDDF0") { toggleTools() }
        btnHomeSetup = glassPill("الشاشة الرئيسية", "\uD83C\uDFE0") {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, SetupActivity::class.java).putExtra("undo", false))
        }

        btnApps?.tag = "apps"
        btnSettings?.tag = "settings"
        btnDeviceSettings?.tag = "device"
        toolsBtn?.tag = "tools"
        btnHomeSetup?.tag = "home_setup"

        topBar.addView(btnSettings)
        topBar.addView(btnApps)
        topBar.addView(btnDeviceSettings)
        topBar.addView(toolsBtn)
        topBar.addView(btnHomeSetup)
        updateHomeSetupButtonVisibility()

        // Inline horizontal tools row (opens next to الأدوات in the same top row).
        toolsInline = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            isSoundEffectsEnabled = false
            visibility = if (SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_TOOLSPINNEDOPEN, false)) View.VISIBLE else View.GONE
            setPadding(dp(4), 0, dp(4), 0)
        }
        toolsInline.addView(glassPill("المصحف", "\uD83D\uDCD6") {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, QuranActivity::class.java).putExtra("accentColor", accentColor))
        }.apply { tag = "mushaf" })
        toolsInline.addView(glassPill("الحديث", "\uD83D\uDCDC") {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, HadithActivity::class.java).putExtra("accentColor", accentColor))
        }.apply { tag = "hadith" })
        val rp = glassPill("الإذاعة", "\uD83D\uDCFB") { toggleRadioQuick() }.apply { tag = "radio" }
        radioPill = rp
        toolsInline.addView(rp)
        toolsInline.addView(glassPill("الواي فاي", "\uD83D\uDCF6") {
            collapseToolsIfUnpinned()
            openWifiSettingsSafe()
        }.apply { tag = "wifi" })
        topBar.addView(toolsInline)

        rootLayout.addView(
            topBar,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START
            }
        )

        // Native Dock inside a horizontal scroller so every tile is reachable at both edges.
        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            isSoundEffectsEnabled = false
            setPadding(dp(24), dp(2), dp(24), 0)
            background = null
        }
        val dockScroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = true
            isFocusable = false
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            clipChildren = false
            clipToPadding = false
            isSoundEffectsEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setPadding(dp(10), 0, dp(10), 0)
            addView(dock, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        dockScroll = dockScroller
        dockBottomMarginPx = (resources.displayMetrics.heightPixels * 0.044f).toInt().coerceAtLeast(dp(20))
        rootLayout.addView(
            dockScroller,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = dockBottomMarginPx
            }
        )

        // Ghost overlay aligned over WebView Classic #main-info-card.
        cardGhost = View(this).apply {
            id = View.generateViewId()
            setBackgroundColor(Color.TRANSPARENT)
            isSoundEffectsEnabled = false
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { openCurrentCardDetail() }
            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) collapseToolsIfUnpinned()
                if (!hasFocus) exitCardTabs()
                evalHomeJs("window.sauditvSetFocused && window.sauditvSetFocused($hasFocus);")
                evalHomeJs("window.setCardHovered && window.setCardHovered($hasFocus);")
            }
            setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                val swapped = SettingsStore.getBooleanSafely(
                    SettingsStore.prefs(this@MainActivity), SettingsStore.KEY_SWAPCENTERSTAGE, false
                )
                val adhkarAvail = adhkarGhost?.takeIf { it.visibility == View.VISIBLE && adhkarRectReady }
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (cardTabsEntered) {
                            flipCard("next")
                            true
                        } else {
                            // Normal RTL: card is RIGHT, adhkar is LEFT. Swapped: card is LEFT.
                            if (!swapped && adhkarAvail != null) {
                                adhkarAvail.requestFocus()
                            }
                            true
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (cardTabsEntered) {
                            flipCard("prev")
                            true
                        } else {
                            if (swapped && adhkarAvail != null) {
                                adhkarAvail.requestFocus()
                            }
                            true
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (!cardTabsEntered) enterCardTabs() else openCurrentCardDetail()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        exitCardTabs()
                        firstTopPill()?.requestFocus()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        exitCardTabs()
                        firstDockChild()?.requestFocus()
                        true
                    }
                    else -> false
                }
            }
        }
        val fallbackCardLp = FrameLayout.LayoutParams(dp(420), dp(220)).apply {
            leftMargin = resources.displayMetrics.widthPixels / 2
            topMargin = dp(84)
        }
        rootLayout.addView(cardGhost, fallbackCardLp)

        // Ghost overlay aligned over WebView #btn-adhkar pill.
        adhkarGhost = View(this).apply {
            id = View.generateViewId()
            setBackgroundColor(Color.TRANSPARENT)
            isSoundEffectsEnabled = false
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener {
                startActivity(Intent(this@MainActivity, AdhkarActivity::class.java).putExtra("accentColor", accentColor))
            }
            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) collapseToolsIfUnpinned()
                evalHomeJs("window.sauditvAdFocused && window.sauditvAdFocused($hasFocus);")
            }
            setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                val swapped = SettingsStore.getBooleanSafely(
                    SettingsStore.prefs(this@MainActivity), SettingsStore.KEY_SWAPCENTERSTAGE, false
                )
                val cardAvail = cardGhost?.takeIf { it.visibility == View.VISIBLE && cardRectReady }
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (swapped && cardAvail != null) {
                            cardAvail.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!swapped && cardAvail != null) {
                            cardAvail.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        startActivity(Intent(this@MainActivity, AdhkarActivity::class.java).putExtra("accentColor", accentColor))
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        firstTopPill()?.requestFocus()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        firstDockChild()?.requestFocus()
                        true
                    }
                    else -> false
                }
            }
        }
        val fallbackAdhkarLp = FrameLayout.LayoutParams(dp(200), dp(54)).apply {
            leftMargin = dp(100)
            topMargin = resources.displayMetrics.heightPixels / 2
        }
        rootLayout.addView(adhkarGhost, fallbackAdhkarLp)

        // Ghost overlay aligned over WebView top-left #btn-weather capsule (remote focusable & clickable).
        weatherGhost = View(this).apply {
            id = View.generateViewId()
            setBackgroundColor(Color.TRANSPARENT)
            isSoundEffectsEnabled = false
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            contentDescription = "الطقس"
            setOnClickListener { openDetail("weather") }
            setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) collapseToolsIfUnpinned()
                // Single clean focus frame rendered inside WebView #btn-weather (no duplicate Android stroke).
                v.background = null
                evalHomeJs("window.sauditvWeatherFocused && window.sauditvWeatherFocused($hasFocus);")
            }
            setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        openDetail("weather")
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        (leftmostTopPill() ?: firstTopPill())?.requestFocus()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        val target = adhkarGhost?.takeIf { it.visibility == View.VISIBLE && adhkarRectReady }
                            ?: cardGhost?.takeIf { it.visibility == View.VISIBLE && cardRectReady }
                            ?: firstDockChild()
                        target?.requestFocus()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP -> true
                    else -> false
                }
            }
        }
        val fallbackWeatherLp = FrameLayout.LayoutParams(dp(186), dp(66)).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            leftMargin = dp(14)
            topMargin = dp(10)
        }
        rootLayout.addView(weatherGhost, fallbackWeatherLp)

        setContentView(rootLayout)

        if (!receiverRegistered) {
            val filter = IntentFilter("com.wael.tvlauncher.SETTINGS_CHANGED")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(settingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(settingsReceiver, filter)
                }
                receiverRegistered = true
            } catch (_: Throwable) {
            }
        }

        scheduleRescueWatchdog()
        wv.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")

        applyTopBarPrefs()
        buildDock()
        ColorEngine.applyTopBar(topBar, prefs, accentColor)
        updateRadioButton()
        updateFocusChains()

        // Initial focus on first visible top-bar pill.
        topBar.post { firstTopPill()?.requestFocus() }
    }

    private fun buildHomeWebView(): WebView = HomeModule.createWebView(
        context = this,
        onCardRect = { json -> runOnUiThread { applyRect(json, RectTarget.CARD) } },
        onAdhkarRect = { json -> runOnUiThread { applyRect(json, RectTarget.ADHKAR) } },
        onWeatherRect = { json -> runOnUiThread { applyRect(json, RectTarget.WEATHER) } },
        onAccentColor = { rgb -> runOnUiThread { applyAccentColor(rgb) } },
        onOpenDetail = { panel -> runOnUiThread { openDetail(panel) } },
        onPanelChanged = { panel -> if (panel.isNotBlank()) currentPanel = panel },
        onBottomChromeHeight = { chromeH, viewH -> runOnUiThread { updateDockBottomMargin(chromeH, viewH) } },
        onRenderGone = { dead -> runOnUiThread { if (dead == webView) recreateHomeWebView() } },
        onPageLoaded = { runOnUiThread { markHomeWebReady() } },
        extraInterfaces = mapOf(
            "AndroidSettings" to SettingsBridge(this),
            "AndroidTV" to SystemBridge(this),
            "AdhanTV" to AdhanBridge(this)
        )
    ).apply {
        isSoundEffectsEnabled = false
        isFocusable = false
        isFocusableInTouchMode = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }

    /** Rebuild the passive display WebView after a renderer crash instead of exiting the launcher. */
    private fun recreateHomeWebView() {
        if (isFinishing) return
        val rootLayout = root ?: return
        val old = webView ?: return
        webView = null
        try {
            rootLayout.removeView(old)
        } catch (_: Throwable) {
        }
        try {
            old.removeJavascriptInterface("AndroidHome")
            old.removeJavascriptInterface("AndroidSettings")
            old.removeJavascriptInterface("AndroidTV")
            old.removeJavascriptInterface("AdhanTV")
            old.destroy()
        } catch (_: Throwable) {
        }
        val wv = buildHomeWebView()
        webView = wv
        rootLayout.addView(
            wv,
            0,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        cardRectReady = false
        homeWebLoaded = false
        scheduleRescueWatchdog()
        wv.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
        updateFocusChains()
        evalHomeJs("window.__onNativePrefsChanged && window.__onNativePrefsChanged();")
    }

    private fun scheduleRescueWatchdog() {
        rescueHandler.removeCallbacks(rescueTimeoutRunnable)
        rescueHandler.postDelayed(rescueTimeoutRunnable, 15_000L)
    }

    private fun markHomeWebReady() {
        homeWebLoaded = true
        rescueHandler.removeCallbacks(rescueTimeoutRunnable)
        val ov = rescueOverlay ?: return
        rescueOverlay = null
        try {
            root?.removeView(ov)
        } catch (_: Throwable) {
        }
    }

    private fun showRescueOverlay() {
        if (rescueOverlay != null) return
        val rootLayout = root ?: return
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.argb(246, 10, 14, 22))
            setPadding(dp(48), dp(36), dp(48), dp(36))
            isClickable = true
            isFocusable = false
        }
        overlay.addView(TextView(this).apply {
            text = "شاشة الإنقاذ السريع"
            setTextColor(Color.parseColor("#F59E0B"))
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        overlay.addView(TextView(this).apply {
            text = "استغرق تحميل الواجهة الرئيسية أكثر من 15 ثانية.\nيمكنك استعادة الشاشة الأصلية فوراً أو تحديث WebView أو فتح إعدادات الجهاز."
            setTextColor(Color.parseColor("#DCE7F5"))
            textSize = 15.5f
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(24))
        })

        fun rescueBtn(label: String, accent: Boolean, onClick: () -> Unit): Button {
            return Button(this).apply {
                text = label
                isAllCaps = false
                isFocusable = true
                isFocusableInTouchMode = true
                isSoundEffectsEnabled = false
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(26), dp(12), dp(26), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    dp(340), ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
                fun style(focused: Boolean) {
                    val fill = when {
                        focused -> Color.WHITE
                        accent -> Color.parseColor("#38BDF8")
                        else -> Color.parseColor("#1B2433")
                    }
                    setTextColor(if (focused || accent) Color.parseColor("#0B1220") else Color.WHITE)
                    background = GradientDrawable().apply {
                        cornerRadius = dpF(12f)
                        setColor(fill)
                        setStroke(dp(if (focused) 2 else 1), if (focused) Color.WHITE else Color.parseColor("#334155"))
                    }
                }
                style(false)
                setOnFocusChangeListener { _, f -> style(f) }
                setOnClickListener { onClick() }
            }
        }

        val btnRevert = rescueBtn("1. إرجاع الشاشة الأصلية فوراً", accent = true) {
            try {
                SettingsStore.setHomeSetupCompleted(this, false)
                startActivity(Intent(this, SetupActivity::class.java).putExtra("undo", true))
            } catch (_: Throwable) {
                try { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } catch (_: Throwable) { }
            }
        }
        val btnWebView = rescueBtn("2. تحديث WebView", accent = false) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.webview")))
            } catch (_: Throwable) {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.webview")))
                } catch (_: Throwable) { }
            }
        }
        val btnSettings = rescueBtn("3. فتح إعدادات الجهاز", accent = false) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Throwable) { }
        }
        overlay.addView(btnRevert)
        overlay.addView(btnWebView)
        overlay.addView(btnSettings)
        rescueOverlay = overlay
        rootLayout.addView(
            overlay,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        btnRevert.post { btnRevert.requestFocus() }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
        if (intent?.getBooleanExtra(EXTRA_SKIP_ONBOARDING_ONCE, false) == true) {
            try { intent.removeExtra(EXTRA_SKIP_ONBOARDING_ONCE) } catch (_: Throwable) { }
        }
        // Never reload WebView or force a full dock/prefs rebuild on HOME return (instant 0ms).
        if (homeInitialized) {
            updateHomeSetupButtonVisibility()
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        com.wael.tvlauncher.setup.HomeButtonService.isMainForeground = true
        applyImmersiveFullscreen()
        try { webView?.onResume() } catch (_: Throwable) { }
        evalHomeJs("window.__setHomePaused && window.__setHomePaused(false);")
        if (homeInitialized) {
            val stamp = SettingsStore.prefs(this).getLong("__last_updated_ms", 0L)
            if (prefsDirtyForResume || stamp != lastPrefsStamp) {
                prefsDirtyForResume = false
                applyFreshPrefsToHome()
            }
            updateHomeSetupButtonVisibility()
            updateRadioButton()
            ensureNativeFocus()
        }
    }

    override fun onPause() {
        isActivityResumed = false
        com.wael.tvlauncher.setup.HomeButtonService.isMainForeground = false
        CompactAppMenu.dismiss(this, invokeDismissCallback = false)
        // Pause only this Activity's WebView & dock animators (do NOT call pauseTimers() globally
        // so ScreensaverDreamService stays completely unaffected if sharing the process).
        dockPulseAnimators.values.forEach { try { it.cancel() } catch (_: Throwable) { } }
        dockPulseAnimators.clear()
        dockShineAnimators.values.forEach { try { it.cancel() } catch (_: Throwable) { } }
        dockShineAnimators.clear()
        evalHomeJs("window.__setHomePaused && window.__setHomePaused(true);")
        try { webView?.onPause() } catch (_: Throwable) { }
        super.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            evalHomeJs("window.__setHomePaused && window.__setHomePaused(true);")
        }
        // Keep dock icon & color caches warm during normal app switches (UI_HIDDEN)
        // so pressing HOME never stalls re-decoding icons; evict only under real pressure.
        if (level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE
        ) {
            try { dominantColorCache.evictAll() } catch (_: Throwable) { }
            try { dockDrawableCache.evictAll() } catch (_: Throwable) { }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreen()
            if (homeInitialized) ensureNativeFocus()
        }
    }

    private fun ensureNativeFocus() {
        if (!homeInitialized) return
        if (CompactAppMenu.isShowing(this)) return
        val cur = currentFocus
        if (cur == null || !cur.isAttachedToWindow || cur.visibility != View.VISIBLE || cur === webView || cur === root) {
            val pendingTarget = resolvePendingDockView()
            if (pendingTarget != null) {
                dock.post {
                    if (!CompactAppMenu.isShowing(this) && (currentFocus == null || currentFocus === webView || currentFocus === root || !currentFocus!!.isAttachedToWindow)) {
                        pendingTarget.requestFocus()
                    }
                }
            } else {
                topBar.post {
                    if (!CompactAppMenu.isShowing(this) && (currentFocus == null || currentFocus === webView || currentFocus === root || !currentFocus!!.isAttachedToWindow)) {
                        firstTopPill()?.requestFocus()
                    }
                }
            }
        }
    }

    private fun resolvePendingDockView(): View? {
        if (!::dock.isInitialized || dock.visibility != View.VISIBLE || dock.childCount == 0) return null
        val pkg = pendingDockFocusPkg
        if (!pkg.isNullOrBlank()) {
            val found = dock.findViewWithTag<View>(pkg)
            if (found != null) return found
        }
        val idx = pendingDockFocusIdx
        if (idx >= 0) {
            return dock.getChildAt(idx.coerceIn(0, dock.childCount - 1))
        }
        return null
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density

    private fun isRtlLayout(): Boolean = true // Root layoutDirection is explicitly View.LAYOUT_DIRECTION_RTL.

    private fun firstDockChild(): View? = if (::dock.isInitialized && dock.childCount > 0) dock.getChildAt(0) else null

    private fun firstTopPill(): View? {
        if (!::topBar.isInitialized) return null
        for (i in 0 until topBar.childCount) {
            val v = topBar.getChildAt(i)
            if (v.visibility == View.VISIBLE && v !== toolsInline && v.isFocusable) return v
        }
        return null
    }

    private fun leftmostTopPill(): View? {
        if (!::topBar.isInitialized) return null
        var last: View? = null
        for (i in 0 until topBar.childCount) {
            val v = topBar.getChildAt(i)
            if (v.visibility != View.VISIBLE) continue
            if (v === toolsInline) {
                for (j in 0 until toolsInline.childCount) {
                    val tool = toolsInline.getChildAt(j)
                    if (tool.visibility == View.VISIBLE && tool.isFocusable) last = tool
                }
            } else if (v.isFocusable) {
                last = v
            }
        }
        return last
    }

    private fun glassPill(label: String, icon: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.id = View.generateViewId()
        ColorEngine.registerPill(b, icon, label)
        val sp = SettingsStore.prefs(this)
        val circular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
        val alpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARALPHA, 0.78f)
        val scale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
        b.isAllCaps = false
        b.isFocusable = true
        b.isFocusableInTouchMode = true
        b.isSoundEffectsEnabled = false
        b.setOnClickListener { onClick() }
        b.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(28)
        ).apply { setMargins(dp(2), dp(1), dp(2), dp(1)) }
        ColorEngine.applyPillState(b, resources.displayMetrics.density, alpha, scale, accentColor, circular, focused = false)
        b.setOnFocusChangeListener { v, hasFocus ->
            val curSp = SettingsStore.prefs(this)
            val curAlpha = SettingsStore.getFloatSafely(curSp, SettingsStore.KEY_TOPBARALPHA, 0.78f)
            val curScale = SettingsStore.getFloatSafely(curSp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
            val curCircular = SettingsStore.getBooleanSafely(curSp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
            if (v is Button) {
                ColorEngine.applyPillState(v, resources.displayMetrics.density, curAlpha, curScale, accentColor, curCircular, focused = hasFocus)
                if (v === btnHomeSetup && !hasFocus) {
                    updateHomeSetupButtonVisibility()
                }
            }
            if (hasFocus && ::toolsInline.isInitialized) {
                val pinned = SettingsStore.getBooleanSafely(curSp, SettingsStore.KEY_TOOLSPINNEDOPEN, false)
                if (v.parent !== toolsInline && toolsInline.visibility == View.VISIBLE && !pinned) {
                    toolsInline.visibility = View.GONE
                    updateFocusChains()
                }
            }
        }
        return b
    }

    private fun updateRadioButton() {
        val b = radioPill ?: return
        val playing = RadioService.isPlaying
        val icon = if (playing) "\u23F9" else "\uD83D\uDCFB"
        val label = if (playing) "إيقاف الإذاعة" else "الإذاعة"
        ColorEngine.registerPill(b, icon, label)
        val sp = SettingsStore.prefs(this)
        val curAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARALPHA, 0.78f)
        val curScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
        val curCircular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
        ColorEngine.applyPillState(b, resources.displayMetrics.density, curAlpha, curScale, accentColor, curCircular, focused = b.hasFocus())
    }

    private fun enterCardTabs() {
        if (cardTabsEntered) return
        cardTabsEntered = true
        evalHomeJs("window.sauditvHold && window.sauditvHold(true);")
    }

    private fun exitCardTabs() {
        if (!cardTabsEntered) return
        cardTabsEntered = false
        evalHomeJs("window.sauditvHold && window.sauditvHold(false);")
    }

    private fun applyTopBarPrefs() {
        val prefs = SettingsStore.prefs(this)
        val pinned = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_TOOLSPINNEDOPEN, false)
        if (pinned && toolsInline.visibility != View.VISIBLE) {
            toolsInline.visibility = View.VISIBLE
        } else if (!pinned && toolsInline.visibility == View.VISIBLE && !toolsInline.hasFocus()) {
            toolsInline.visibility = View.GONE
        }
        val hiddenRaw = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_HIDDENTOPIDS, "[]")
        val hidden = try {
            val arr = org.json.JSONArray(hiddenRaw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
        } catch (_: Throwable) { emptySet() }

        btnApps?.visibility = if ("apps" in hidden) View.GONE else View.VISIBLE
        toolsBtn?.visibility = if ("tools" in hidden) View.GONE else View.VISIBLE
        for (i in 0 until toolsInline.childCount) {
            val child = toolsInline.getChildAt(i)
            val id = child.tag as? String ?: continue
            child.visibility = if (id in hidden) View.GONE else View.VISIBLE
        }
        // Weather capsule stays cleanly anchored at far-left; top-bar buttons stay on the right.
        topBar.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        val scale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
        topBar.pivotX = topBar.width.takeIf { it > 0 }?.toFloat() ?: 0f
        topBar.pivotY = 0f
        topBar.scaleX = scale
        topBar.scaleY = scale
        ColorEngine.applyTopBar(topBar, prefs, accentColor)
        updateHomeSetupButtonVisibility()
        updateFocusChains()
    }

    /** Shows the «الشاشة الرئيسية» button until this launcher is default HOME or setup completed. */
    private fun updateHomeSetupButtonVisibility() {
        val btn = btnHomeSetup ?: return
        val isHome = FullSetupState.isDefaultHome(this) || SettingsStore.isHomeSetupCompleted(this)
        val want = if (isHome) View.GONE else View.VISIBLE
        val changed = btn.visibility != want
        btn.visibility = want
        if (!isHome && !btn.hasFocus()) {
            val sp = SettingsStore.prefs(this)
            val circular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
            if (!circular) {
                btn.background = GradientDrawable().apply {
                    cornerRadius = dpF(999f)
                    setColor(Color.argb(66, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                    setStroke(dp(1), Color.argb(190, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                }
                btn.setTextColor(Color.WHITE)
            }
        }
        if (changed && ::topBar.isInitialized) {
            updateFocusChains()
        }
    }

    private fun collapseToolsIfUnpinned() {
        if (!::toolsInline.isInitialized || toolsInline.visibility != View.VISIBLE) return
        val pinned = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_TOOLSPINNEDOPEN, false)
        if (!pinned) {
            toolsInline.visibility = View.GONE
            updateFocusChains()
        }
    }

    private fun firstVisibleToolPill(): View? {
        if (!::toolsInline.isInitialized) return null
        for (i in 0 until toolsInline.childCount) {
            val v = toolsInline.getChildAt(i)
            if (v.visibility == View.VISIBLE && v.isFocusable) return v
        }
        return null
    }

    private fun nearestTopPill(from: View?): View? {
        if (!::topBar.isInitialized) return null
        val visible = mutableListOf<View>()
        for (i in 0 until topBar.childCount) {
            val c = topBar.getChildAt(i)
            if (c.visibility != View.VISIBLE) continue
            if (c === toolsInline) {
                for (j in 0 until toolsInline.childCount) {
                    val tool = toolsInline.getChildAt(j)
                    if (tool.visibility == View.VISIBLE && tool.isFocusable) visible.add(tool)
                }
            } else if (c.isFocusable) {
                visible.add(c)
            }
        }
        if (visible.isEmpty()) return null
        if (from == null || !from.isAttachedToWindow) return visible.first()
        val loc = IntArray(2)
        from.getLocationOnScreen(loc)
        val cx = loc[0] + from.width / 2
        return visible.minByOrNull { v ->
            val p = IntArray(2)
            v.getLocationOnScreen(p)
            kotlin.math.abs((p[0] + v.width / 2) - cx)
        } ?: visible.first()
    }

    private fun nearestCenterStageTarget(from: View?): View? {
        val candidates = mutableListOf<View>()
        cardGhost?.takeIf { it.visibility == View.VISIBLE && cardRectReady }?.let { candidates.add(it) }
        adhkarGhost?.takeIf { it.visibility == View.VISIBLE && adhkarRectReady }?.let { candidates.add(it) }
        if (candidates.isEmpty()) return null
        if (candidates.size == 1 || from == null || !from.isAttachedToWindow) return candidates.first()
        val loc = IntArray(2)
        from.getLocationOnScreen(loc)
        val cx = loc[0] + from.width / 2
        return candidates.minByOrNull { v ->
            val p = IntArray(2)
            v.getLocationOnScreen(p)
            kotlin.math.abs((p[0] + v.width / 2) - cx)
        } ?: candidates.first()
    }

    private fun applyCenterCardVisibilityFromPrefs() {
        val sp = SettingsStore.prefs(this)
        val showCard = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWMAINCARD, true)
        if (!showCard) {
            exitCardTabs()
            cardRectReady = false
            cardGhost?.visibility = View.GONE
            if (currentFocus === cardGhost) {
                (adhkarGhost?.takeIf { it.visibility == View.VISIBLE && adhkarRectReady } ?: firstTopPill())?.requestFocus()
            }
            updateFocusChains()
        }
    }

    private fun toggleTools() {
        if (toolsInline.visibility == View.VISIBLE) {
            toolsInline.visibility = View.GONE
            ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)
            updateFocusChains()
            toolsBtn?.requestFocus()
        } else {
            toolsInline.visibility = View.VISIBLE
            ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)
            updateFocusChains()
            (firstVisibleToolPill() ?: toolsBtn)?.requestFocus()
        }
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
        if (RadioService.isPlaying) {
            try {
                startService(Intent(this, RadioService::class.java).setAction("STOP"))
                Toast.makeText(this, "تم إيقاف الإذاعة", Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
            }
        } else {
            val prefs = SettingsStore.prefs(this)
            val id = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_RADIOSTATIONID, "quran-cairo")
            val i = Intent(this, RadioService::class.java).setAction("PLAY").putExtra("stationId", id)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i)
                else startService(i)
                Toast.makeText(this, "جاري تشغيل الإذاعة...", Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
            }
        }
    }

    private fun openCurrentCardDetail() {
        val wv = webView
        if (wv == null) {
            openDetail(currentPanel)
            return
        }
        try {
            wv.evaluateJavascript(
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
                startActivity(Intent(this, QuranActivity::class.java).putExtra("accentColor", accentColor))
                return
            }
            "hadith" -> {
                startActivity(Intent(this, HadithActivity::class.java).putExtra("accentColor", accentColor))
                return
            }
            "adhkar" -> {
                startActivity(Intent(this, AdhkarActivity::class.java).putExtra("accentColor", accentColor))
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

    private fun readDockGlowDp(prefs: android.content.SharedPreferences): Float {
        return SettingsStore.resolveDockGlowDp(prefs, defaultDp = 8.0f)
    }

    private fun resolveDockGlowColor(prefs: android.content.SharedPreferences, domColor: Int): Int {
        val mode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKGLOWCOLORMODE, "white")
        return when (mode) {
            "white" -> Color.WHITE
            "app" -> domColor
            "custom" -> {
                val hex = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKGLOWCOLORHEX, "#38bdf8").trim()
                try { Color.parseColor(hex) } catch (_: Throwable) { Color.WHITE }
            }
            "adaptive" -> accentColor
            else -> Color.WHITE
        }
    }

    private fun applyDockContainerStyle(prefs: android.content.SharedPreferences) {
        if (!::dock.isInitialized) return
        val bgAlpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_DOCKBGALPHA, 0.0f).coerceIn(0f, 1f)
        if (bgAlpha <= 0.01f) {
            dock.background = null
            dock.setPadding(dp(24), dp(2), dp(24), 0)
        } else {
            val shape = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKSHAPE, "rounded")
            val roundness = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
            val radiusDp = when (shape) {
                "sharp" -> 2f
                "pill", "circle" -> 34f
                "chamfer" -> 6f
                "hexagon" -> 12f
                "leaf" -> 22f
                "custom" -> (roundness / 100f) * 34f
                else -> 18f
            }
            dock.setPadding(dp(20), dp(6), dp(20), dp(4))
            val ar = Color.red(accentColor)
            val ag = Color.green(accentColor)
            val ab = Color.blue(accentColor)
            val a = (bgAlpha * 225f).toInt().coerceIn(0, 235)
            dock.background = GradientDrawable().apply {
                if (shape == "leaf") {
                    val rBig = dpF(26f)
                    val rSmall = dpF(6f)
                    cornerRadii = floatArrayOf(rBig, rBig, rSmall, rSmall, rBig, rBig, rSmall, rSmall)
                } else {
                    cornerRadius = dpF(radiusDp)
                }
                setColor(Color.argb(a, 14, 20, 34))
                setStroke(dp(1), Color.argb((bgAlpha * 95f).toInt().coerceIn(18, 120), ar, ag, ab))
            }
        }
    }

    private fun buildDock() {
        val currentDockTag = (currentFocus?.tag as? String)
        val desiredFocusPkg = pendingDockFocusPkg ?: currentDockTag
        val desiredFocusIdx = pendingDockFocusIdx

        dockPulseAnimators.values.forEach { try { it.cancel() } catch (_: Throwable) { } }
        dockPulseAnimators.clear()
        dockShineAnimators.values.forEach { try { it.cancel() } catch (_: Throwable) { } }
        dockShineAnimators.clear()
        dock.removeAllViews()
        dockApps.clear()

        val prefs = SettingsStore.prefs(this)
        val showDock = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWAPPDOCK, true)
        dock.visibility = if (showDock) View.VISIBLE else View.GONE
        if (!showDock) {
            pendingDockFocusPkg = null
            pendingDockFocusIdx = -1
            updateFocusChains()
            return
        }

        val pm = packageManager
        val list = queryLaunchableApps(pm)
        val self = packageName
        val filteredList = list.filter { it.activityInfo?.packageName != self }

        val orderStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKORDER, "")
        val order = orderStr.split(",").map { it.trim().removePrefix("device:") }.filter { it.isNotBlank() }
        val chosen = mutableListOf<ResolveInfo>()
        if (order.isNotEmpty()) {
            for (pkg in order) {
                val ri = filteredList.firstOrNull { it.activityInfo.packageName == pkg }
                if (ri != null && chosen.none { it.activityInfo.packageName == pkg }) chosen.add(ri)
            }
        }
        for (ri in filteredList) {
            if (chosen.size >= 8) break
            val pkg = ri.activityInfo.packageName
            if (chosen.none { it.activityInfo.packageName == pkg }) chosen.add(ri)
        }

        val sortByUsage = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_DOCKSORTBYUSAGE, true)
        if (sortByUsage && movingDockPkg == null) {
            val countsJson = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_APPLAUNCHCOUNTS, "{}").trim()
            val countsObj = try {
                if (countsJson.startsWith("{")) JSONObject(countsJson) else null
            } catch (_: Throwable) { null }
            if (countsObj != null && countsObj.length() > 0) {
                chosen.sortWith(compareByDescending<ResolveInfo> {
                    countsObj.optInt(it.activityInfo.packageName, 0)
                })
            }
        }

        dockApps.addAll(chosen.take(8))
        applyDockContainerStyle(prefs)

        val dockScale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_DOCKSCALE, 1.0f).coerceIn(0.8f, 1.25f)
        val focusScale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f).coerceIn(1.0f, 1.18f)
        val dockGlowDp = readDockGlowDp(prefs)
        val dockShape = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKSHAPE, "rounded")
        val dockRoundness = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
        val tileW = if (dockShape == "circle") dp((DOCK_TILE_H_DP * dockScale).toInt()) else dp((DOCK_TILE_W_DP * dockScale).toInt())
        val tileH = dp((DOCK_TILE_H_DP * dockScale).toInt())
        val gap = dp(10)

        for (ri in dockApps) {
            val pkg = ri.activityInfo.packageName
            val cachedDraw = dockDrawableCache.get(pkg) ?: run {
                val banner = try { ri.activityInfo.loadBanner(pm) } catch (_: Throwable) { null }
                val icon = try { ri.loadIcon(pm) } catch (_: Throwable) { null }
                val pair = Pair(icon, banner)
                dockDrawableCache.put(pkg, pair)
                pair
            }
            val iconDrawable = cachedDraw.first
            val bannerDrawable = cachedDraw.second
            val hasBanner = bannerDrawable != null && bannerDrawable !== iconDrawable
            val displayDrawable = if (hasBanner) bannerDrawable else iconDrawable
            val customName = prefs.getString("dockName_$pkg", null)
            val label = customName ?: try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }

            val glowPad = dp(DOCK_GLOW_PAD_DP.toInt())
            val tileRoot = LinearLayout(this).apply {
                id = View.generateViewId()
                tag = pkg
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isLongClickable = true
                isSoundEffectsEnabled = false
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                clipChildren = false
                clipToPadding = false
                contentDescription = label
                setPadding(glowPad, 0, glowPad, 0)
                layoutParams = LinearLayout.LayoutParams(tileW + glowPad * 2, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = (gap - glowPad * 2).coerceAtLeast(0)
                }
            }

            val boxWrap = FrameLayout(this).apply {
                clipChildren = false
                clipToPadding = false
                layoutParams = LinearLayout.LayoutParams(tileW, tileH)
            }
            val haloView = View(this).apply {
                isFocusable = false
                isClickable = false
                isSoundEffectsEnabled = false
                layoutParams = FrameLayout.LayoutParams(tileW + glowPad * 2, tileH + glowPad * 2, Gravity.CENTER)
            }
            val outerFrameView = View(this).apply {
                isFocusable = false
                isClickable = false
                isSoundEffectsEnabled = false
                alpha = 0f
                layoutParams = FrameLayout.LayoutParams(tileW + dp(4), tileH + dp(4), Gravity.CENTER)
            }

            val cardBox = FrameLayout(this).apply {
                clipChildren = true
                clipToOutline = true
                elevation = 0f
                layoutParams = FrameLayout.LayoutParams(tileW, tileH, Gravity.CENTER)
            }

            val domColor = dominantColorCached(pkg, displayDrawable)

            val img = ImageView(this).apply {
                scaleType = if (hasBanner) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                if (!hasBanner) {
                    val pad = dp(10)
                    setPadding(pad, pad, pad, pad)
                }
                setImageDrawable(displayDrawable)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            cardBox.addView(img)

            // Diagonal shine sweep layer inside the card for true Projectivy-style focus sheen.
            val shineView = View(this).apply {
                isFocusable = false
                isClickable = false
                isSoundEffectsEnabled = false
                alpha = 0f
                rotation = 22f
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(65, 255, 255, 255),
                        Color.argb(125, 255, 255, 255),
                        Color.argb(65, 255, 255, 255),
                        Color.TRANSPARENT
                    )
                )
                layoutParams = FrameLayout.LayoutParams((tileW * 0.48f).toInt().coerceAtLeast(dp(36)), (tileH * 2.1f).toInt(), Gravity.CENTER_VERTICAL or Gravity.LEFT)
            }
            cardBox.addView(shineView)

            boxWrap.addView(haloView)
            boxWrap.addView(outerFrameView)
            boxWrap.addView(cardBox)
            tileRoot.addView(boxWrap)

            val nameView = TextView(this).apply {
                text = label
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(4), dp(4), dp(4), 0)
                setShadowLayer(4f, 0f, 1f, Color.argb(185, 0, 0, 0))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            tileRoot.addView(nameView)

            val tileMeta = DockTileStyleMeta(cardBox, haloView, outerFrameView, shineView, nameView, domColor, pkg, hasBanner)
            cardBox.tag = tileMeta
            boxWrap.tag = tileMeta
            styleDockTile(cardBox, haloView, outerFrameView, shineView, nameView, domColor, focused = false, isMoving = (movingDockPkg == pkg), glowDp = dockGlowDp, dockShape = dockShape, dockRoundness = dockRoundness, hasBanner = hasBanner)

            tileRoot.setOnFocusChangeListener { v, hasFocus ->
                val sp = SettingsStore.prefs(this@MainActivity)
                val liveGlowDp = readDockGlowDp(sp)
                val liveFocusScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.06f).coerceIn(1.0f, 1.18f)
                val liveShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
                val liveRound = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
                if (hasFocus) {
                    collapseToolsIfUnpinned()
                    scrollDockToTile(v)
                }
                styleDockTile(cardBox, haloView, outerFrameView, shineView, nameView, domColor, hasFocus, isMoving = (movingDockPkg == pkg), glowDp = liveGlowDp, dockShape = liveShape, dockRoundness = liveRound, hasBanner = hasBanner)
                v.animate()
                    .scaleX(if (hasFocus) liveFocusScale else 1f)
                    .scaleY(if (hasFocus) liveFocusScale else 1f)
                    .translationY(if (hasFocus) -dp(4).toFloat() else 0f)
                    .setDuration(110L)
                    .start()
            }

            tileRoot.setOnClickListener {
                if (movingDockPkg == pkg) {
                    movingDockPkg = null
                    val sp = SettingsStore.prefs(this@MainActivity)
                    styleDockTile(cardBox, haloView, outerFrameView, shineView, nameView, domColor, tileRoot.hasFocus(), isMoving = false, glowDp = readDockGlowDp(sp), dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"), dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25), hasBanner = hasBanner)
                    return@setOnClickListener
                }
                movingDockPkg = null
                try {
                    SettingsStore.recordAppLaunch(this@MainActivity, pkg)
                    val launch = pm.getLaunchIntentForPackage(pkg) ?: pm.getLeanbackLaunchIntentForPackage(pkg)
                    if (launch != null) startActivity(launch)
                } catch (_: Throwable) {
                }
            }

            tileRoot.setOnLongClickListener {
                showDockMenu(ri, tileRoot)
                true
            }

            tileRoot.setOnKeyListener { v, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                val rtl = isRtlLayout()
                if (movingDockPkg == pkg) {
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
                            val sp = SettingsStore.prefs(this@MainActivity)
                            styleDockTile(cardBox, haloView, outerFrameView, shineView, nameView, domColor, tileRoot.hasFocus(), isMoving = false, glowDp = readDockGlowDp(sp), dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"), dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25), hasBanner = hasBanner)
                            return@setOnKeyListener true
                        }
                    }
                }
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        val idx = dock.indexOfChild(v)
                        val nextIdx = if (rtl) idx + 1 else idx - 1
                        if (nextIdx in 0 until dock.childCount) {
                            dock.getChildAt(nextIdx)?.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        val idx = dock.indexOfChild(v)
                        val nextIdx = if (rtl) idx - 1 else idx + 1
                        if (nextIdx in 0 until dock.childCount) {
                            dock.getChildAt(nextIdx)?.requestFocus()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        val target = nearestCenterStageTarget(v) ?: firstTopPill()
                        target?.requestFocus()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        val openGrid = SettingsStore.getBooleanSafely(
                            SettingsStore.prefs(this@MainActivity),
                            SettingsStore.KEY_OPENAPPSGRIDONDOCKDOWN,
                            true
                        )
                        if (openGrid) {
                            startActivity(Intent(this@MainActivity, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
                        }
                        true
                    }
                    else -> false
                }
            }

            dock.addView(tileRoot)
        }
        updateFocusChains()
        dockScroll?.post { pushHomeBottomReserve() }

        val targetView = if (!desiredFocusPkg.isNullOrBlank()) {
            dock.findViewWithTag<View>(desiredFocusPkg)
                ?: if (desiredFocusIdx in 0 until dock.childCount) dock.getChildAt(desiredFocusIdx) else null
        } else if (desiredFocusIdx in 0 until dock.childCount) {
            dock.getChildAt(desiredFocusIdx)
        } else {
            null
        }
        pendingDockFocusPkg = null
        pendingDockFocusIdx = -1
        targetView?.let { tv ->
            tv.requestFocus()
            dock.post {
                if (tv.isAttachedToWindow && !CompactAppMenu.isShowing(this@MainActivity)) {
                    tv.requestFocus()
                }
            }
        }
    }

    private fun refreshDockLiveStyles() {
        if (!::dock.isInitialized) return
        val sp = SettingsStore.prefs(this)
        applyDockContainerStyle(sp)
        val glowDp = readDockGlowDp(sp)
        val focusScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.06f).coerceIn(1.0f, 1.18f)
        val shape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
        val round = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
        for (i in 0 until dock.childCount) {
            val tile = dock.getChildAt(i) as? ViewGroup ?: continue
            val wrap = tile.getChildAt(0) as? ViewGroup ?: continue
            val meta = wrap.tag as? DockTileStyleMeta ?: continue
            val focused = tile.hasFocus()
            styleDockTile(meta.cardBox, meta.haloView, meta.outerFrameView, meta.shineView, meta.nameView, meta.domColor, focused, isMoving = (movingDockPkg == meta.pkg), glowDp = glowDp, dockShape = shape, dockRoundness = round, hasBanner = meta.hasBanner)
            val targetScale = if (focused) focusScale else 1f
            val targetTy = if (focused) -dp(4).toFloat() else 0f
            if (tile.scaleX != targetScale) tile.scaleX = targetScale
            if (tile.scaleY != targetScale) tile.scaleY = targetScale
            if (tile.translationY != targetTy) tile.translationY = targetTy
        }
    }

    private fun cancelDockPulse(view: View) {
        dockPulseAnimators.remove(view)?.let {
            try { it.cancel() } catch (_: Throwable) { }
        }
        dockShineAnimators.remove(view)?.let {
            try { it.cancel() } catch (_: Throwable) { }
        }
    }

    private fun styleDockTile(
        cardBox: FrameLayout,
        haloView: View,
        outerFrameView: View,
        shineView: View,
        nameView: TextView,
        domColor: Int,
        focused: Boolean,
        isMoving: Boolean,
        glowDp: Float,
        dockShape: String = "rounded",
        dockRoundness: Int = 25,
        hasBanner: Boolean = false
    ) {
        val sp = SettingsStore.prefs(this)
        val glowColor = resolveDockGlowColor(sp, domColor)
        val glowStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWSTYLE, "shine")
        val clampedGlowDp = if (glowDp <= 0.01f) 0f else glowDp.coerceIn(2f, 14f)
        val borderWidthDp = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBORDERWIDTH, 2.2f).coerceIn(0f, 5f)
        val spreadNorm = (clampedGlowDp / 14f).coerceIn(0f, 1f)
        val glowLevel = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKGLOWINTENSITY, 0.72f).coerceIn(0f, 1f)
        val effectiveIntensity = (0.30f + spreadNorm * 0.70f) * glowLevel
        val active = focused || isMoving
        val hasGlow = active && clampedGlowDp > 0.1f && glowLevel > 0.02f
        val gr = Color.red(glowColor)
        val gg = Color.green(glowColor)
        val gb = Color.blue(glowColor)
        val dr = Color.red(domColor)
        val dg = Color.green(domColor)
        val db = Color.blue(domColor)
        val cornerDp = when (dockShape) {
            "sharp" -> 3f
            "pill" -> 26f
            "circle" -> 999f
            "chamfer" -> 7f
            "hexagon" -> 11f
            "custom" -> (dockRoundness / 100f) * 28f
            else -> DOCK_TILE_RADIUS_DP
        }
        fun applyCorners(gd: GradientDrawable, insetDp: Float = 0f) {
            if (dockShape == "leaf") {
                val r1 = dpF((20f - insetDp).coerceAtLeast(2f))
                val r2 = dpF((5f - insetDp).coerceAtLeast(1f))
                gd.cornerRadii = floatArrayOf(r1, r1, r2, r2, r1, r1, r2, r2)
            } else {
                gd.cornerRadius = dpF((cornerDp - insetDp).coerceAtLeast(1f))
            }
        }
        fun cardBackdropDrawable(): GradientDrawable = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (hasBanner) {
                intArrayOf(Color.argb(120, 14, 20, 32), Color.argb(145, 10, 14, 24))
            } else {
                intArrayOf(
                    Color.argb(232, (dr * 0.34f + 16).toInt().coerceIn(0, 255), (dg * 0.34f + 22).toInt().coerceIn(0, 255), (db * 0.34f + 34).toInt().coerceIn(0, 255)),
                    Color.argb(240, 13, 19, 31)
                )
            }
        ).apply {
            shape = GradientDrawable.RECTANGLE
            applyCorners(this)
        }

        cancelDockPulse(cardBox)
        cancelDockPulse(haloView)
        cancelDockPulse(outerFrameView)
        cancelDockPulse(shineView)
        shineView.alpha = 0f
        shineView.translationX = 0f

        if (!active) {
            haloView.background = null
            haloView.alpha = 0f
            outerFrameView.background = null
            outerFrameView.alpha = 0f
            val baseUnfocused = cardBackdropDrawable().apply {
                setStroke(dpF(1f).toInt().coerceAtLeast(1), Color.argb(38, 255, 255, 255))
            }
            cardBox.background = baseUnfocused
            cardBox.clipToOutline = true
            cardBox.foreground = null
            cardBox.elevation = 0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cardBox.outlineSpotShadowColor = Color.TRANSPARENT
                cardBox.outlineAmbientShadowColor = Color.TRANSPARENT
            }
            nameView.setTextColor(Color.argb(226, 232, 239, 248))
            return
        }

        // Clean card surface with ZERO inner white square (innerRim completely removed).
        cardBox.alpha = 1f
        cardBox.background = cardBackdropDrawable()
        cardBox.clipToOutline = true

        // Adaptive OUTER Glowing Frame wrapping strictly OUTSIDE cardBox, sized by KEY_DOCKBORDERWIDTH (0..5dp).
        val cardW = (cardBox.layoutParams?.width ?: 0).coerceAtLeast(1)
        val cardH = (cardBox.layoutParams?.height ?: 0).coerceAtLeast(1)
        val ringBaseColor = if (isMoving) accentColor else glowColor
        val rr = Color.red(ringBaseColor)
        val rg = Color.green(ringBaseColor)
        val rb = Color.blue(ringBaseColor)
        val softWhite = Color.rgb(
            ((rr * 0.62f) + 96f).toInt().coerceIn(0, 255),
            ((rg * 0.62f) + 96f).toInt().coerceIn(0, 255),
            ((rb * 0.62f) + 96f).toInt().coerceIn(0, 255)
        )
        var baseOuterDrawable: Drawable? = null
        if (borderWidthDp > 0.05f) {
            val framePx = dpF(borderWidthDp).toInt().coerceAtLeast(1)
            val ofLp = outerFrameView.layoutParams as? FrameLayout.LayoutParams
            val targetFw = cardW + framePx * 2
            val targetFh = cardH + framePx * 2
            if (ofLp != null && (ofLp.width != targetFw || ofLp.height != targetFh)) {
                ofLp.width = targetFw
                ofLp.height = targetFh
                outerFrameView.layoutParams = ofLp
            }
            val frameAlpha = (185 + effectiveIntensity * 70f).toInt().coerceIn(160, 255)
            val gradFrame = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.argb(frameAlpha, Color.red(softWhite), Color.green(softWhite), Color.blue(softWhite)),
                    Color.argb(frameAlpha, rr, rg, rb),
                    Color.argb((frameAlpha * 0.85f).toInt().coerceIn(110, 255), Color.red(softWhite), Color.green(softWhite), Color.blue(softWhite))
                )
            ).apply {
                shape = GradientDrawable.RECTANGLE
                applyCorners(this, insetDp = -borderWidthDp)
            }
            baseOuterDrawable = gradFrame
            outerFrameView.background = gradFrame
            outerFrameView.alpha = 1f
        } else {
            outerFrameView.background = null
            outerFrameView.alpha = 0f
        }

        when (glowStyle) {
            "double-ring" -> {
                if (borderWidthDp > 0.05f && baseOuterDrawable != null) {
                    val outerRing = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        applyCorners(this, insetDp = -(borderWidthDp + 2.5f))
                        setColor(Color.TRANSPARENT)
                        setStroke(
                            dpF(1.3f).toInt().coerceAtLeast(1),
                            Color.argb((140 + effectiveIntensity * 100f).toInt().coerceIn(110, 240), gr, gg, gb)
                        )
                    }
                    outerFrameView.background = android.graphics.drawable.LayerDrawable(
                        arrayOf<Drawable>(outerRing, baseOuterDrawable)
                    ).apply {
                        val ins = dp(2)
                        setLayerInset(1, ins, ins, ins, ins)
                    }
                }
                cardBox.foreground = null
            }
            "bottom-ray" -> {
                val bar = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((200 + effectiveIntensity * 55f).toInt().coerceIn(160, 255), gr, gg, gb),
                        Color.WHITE,
                        Color.argb((200 + effectiveIntensity * 55f).toInt().coerceIn(160, 255), gr, gg, gb),
                        Color.TRANSPARENT
                    )
                ).apply { cornerRadius = dpF(3f) }
                cardBox.foreground = android.graphics.drawable.LayerDrawable(arrayOf(bar)).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        setLayerGravity(0, Gravity.BOTTOM or Gravity.FILL_HORIZONTAL)
                        setLayerHeight(0, dp(4))
                        setLayerInset(0, dp(10), 0, dp(10), dp(1))
                    }
                }
            }
            "shadow" -> {
                cardBox.foreground = null
                cardBox.elevation = (4f + clampedGlowDp * 0.9f + borderWidthDp * 1.2f).coerceIn(2f, 22f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    cardBox.outlineSpotShadowColor = ringBaseColor
                    cardBox.outlineAmbientShadowColor = ringBaseColor
                }
            }
            else -> { // "shine", "pulse", "halo"
                cardBox.foreground = null
            }
        }

        // Dynamic outer halo sized directly by the user's realistic glow slider (2dp..14dp).
        val haloSpreadPx = dpF(clampedGlowDp).toInt().coerceAtLeast(dp(2))
        val haloLp = haloView.layoutParams as? FrameLayout.LayoutParams
        val targetHaloW = cardW + haloSpreadPx * 2
        val targetHaloH = cardH + haloSpreadPx * 2
        if (haloLp != null && (haloLp.width != targetHaloW || haloLp.height != targetHaloH)) {
            haloLp.width = targetHaloW
            haloLp.height = targetHaloH
            haloView.layoutParams = haloLp
        }

        if (hasGlow && glowStyle != "shadow") {
            val haloAlpha = (0.30f + effectiveIntensity * 0.56f).coerceIn(0.18f, 0.94f)
            val radius = Math.hypot(
                cardW / 2.0 + haloSpreadPx,
                cardH / 2.0 + haloSpreadPx
            ).toFloat().coerceAtLeast(1f)
            haloView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                applyCorners(this, insetDp = -clampedGlowDp)
                setGradientType(GradientDrawable.RADIAL_GRADIENT)
                gradientRadius = radius
                colors = intArrayOf(
                    Color.argb((255f * haloAlpha).toInt().coerceIn(0, 255), gr, gg, gb),
                    Color.argb((145f * haloAlpha).toInt().coerceIn(0, 255), gr, gg, gb),
                    Color.TRANSPARENT
                )
            }
            haloView.alpha = 1f
        } else {
            haloView.background = null
            haloView.alpha = 0f
        }

        if (glowStyle != "shadow") {
            cardBox.elevation = 0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cardBox.outlineSpotShadowColor = Color.TRANSPARENT
                cardBox.outlineAmbientShadowColor = Color.TRANSPARENT
            }
        }

        if (hasGlow && glowStyle == "pulse") {
            val pulseAnim = android.animation.ObjectAnimator.ofFloat(
                haloView, "alpha", 0.38f, 1.0f
            ).apply {
                duration = 920L
                repeatMode = android.animation.ValueAnimator.REVERSE
                repeatCount = android.animation.ValueAnimator.INFINITE
                start()
            }
            dockPulseAnimators[haloView] = pulseAnim
        } else if (hasGlow && glowStyle == "shine") {
            // Subtle breathing halo + real diagonal specular Shine sweep across the card.
            val pulseAnim = android.animation.ObjectAnimator.ofFloat(
                haloView, "alpha", 0.62f, 1.0f
            ).apply {
                duration = 1150L
                repeatMode = android.animation.ValueAnimator.REVERSE
                repeatCount = android.animation.ValueAnimator.INFINITE
                start()
            }
            dockPulseAnimators[haloView] = pulseAnim

            val sweepW = (cardW * 0.48f).coerceAtLeast(dpF(36f))
            shineView.alpha = (0.35f + effectiveIntensity * 0.45f).coerceIn(0.25f, 0.85f)
            shineView.translationX = -sweepW * 1.4f
            val shineAnim = android.animation.ObjectAnimator.ofFloat(
                shineView, "translationX", -sweepW * 1.4f, cardW.toFloat() + sweepW * 0.8f
            ).apply {
                duration = 1550L
                repeatMode = android.animation.ValueAnimator.RESTART
                repeatCount = android.animation.ValueAnimator.INFINITE
                interpolator = android.view.animation.AccelerateDecelerateInterpolator()
                start()
            }
            dockShineAnimators[shineView] = shineAnim
        }
        nameView.setTextColor(Color.WHITE)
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

    private fun scrollDockToTile(v: View) {
        val sv = dockScroll ?: return
        sv.post {
            if (!v.isAttachedToWindow) return@post
            // Tile bounds already include the glow padding, so only a small margin is needed.
            val pad = dp(6)
            val viewW = sv.width
            if (viewW <= 0) return@post
            val vLeft = v.left
            val vRight = v.right
            val curX = sv.scrollX
            if (vLeft - pad < curX) {
                sv.smoothScrollTo((vLeft - pad).coerceAtLeast(0), 0)
            } else if (vRight + pad > curX + viewW) {
                sv.smoothScrollTo((vRight + pad - viewW).coerceAtLeast(0), 0)
            }
        }
    }

    private fun showDockMenu(ri: ResolveInfo, anchor: View) {
        val pm = packageManager
        val pkg = ri.activityInfo.packageName
        val anchorIdx = dock.indexOfChild(anchor).coerceAtLeast(0)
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
        suppressDockDismissRefocus = false
        pendingDockFocusPkg = pkg
        pendingDockFocusIdx = anchorIdx
        CompactAppMenu.show(this, anchor, label, items, { which ->
            when (which) {
                0 -> {
                    suppressDockDismissRefocus = true
                    movingDockPkg = pkg
                    pendingDockFocusPkg = pkg
                    buildDock()
                    Toast.makeText(this, "استخدم ◄ ► لنقل التطبيق ثم اضغط موافق", Toast.LENGTH_SHORT).show()
                }
                1 -> {
                    suppressDockDismissRefocus = true
                    moveDockItem(pkg, -1)
                }
                2 -> {
                    suppressDockDismissRefocus = true
                    moveDockItem(pkg, 1)
                }
                3 -> {
                    suppressDockDismissRefocus = true
                    renameDockItem(pkg, label, anchorIdx)
                }
                4 -> {
                    suppressDockDismissRefocus = true
                    if (isFav) favorites.remove(pkg) else favorites.add(pkg)
                    prefs.edit().putString(SettingsStore.KEY_DOCKFAVORITES, favorites.joinToString(",")).apply()
                    SettingsStore.savePersistentState(this)
                    Toast.makeText(this, if (isFav) "أُزيل من المفضلة" else "أُضيف للمفضلة", Toast.LENGTH_SHORT).show()
                    dock.post {
                        val target = dock.findViewWithTag<View>(pkg)
                            ?: dock.getChildAt(anchorIdx.coerceIn(0, (dock.childCount - 1).coerceAtLeast(0)))
                        target?.requestFocus()
                    }
                }
                5 -> {
                    suppressDockDismissRefocus = true
                    pendingDockFocusPkg = pkg
                    pendingDockFocusIdx = anchorIdx
                    try {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                    } catch (_: Throwable) {
                    }
                }
                6 -> {
                    suppressDockDismissRefocus = true
                    pendingDockFocusPkg = pkg
                    pendingDockFocusIdx = anchorIdx
                    try {
                        startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
                    } catch (_: Throwable) {
                    }
                }
                7 -> {
                    suppressDockDismissRefocus = true
                    var removedIdx = anchorIdx
                    for (i in 0 until dock.childCount) {
                        val v = dock.getChildAt(i)
                        if (v.tag == pkg) {
                            removedIdx = i
                            dock.removeViewAt(i)
                            break
                        }
                    }
                    dockApps.removeAll { it.activityInfo.packageName == pkg }
                    if (movingDockPkg == pkg) movingDockPkg = null
                    saveDockOrder()
                    updateFocusChains()
                    dock.post {
                        if (dock.childCount > 0) {
                            val nextIdx = removedIdx.coerceIn(0, dock.childCount - 1)
                            pendingDockFocusPkg = null
                            pendingDockFocusIdx = nextIdx
                            dock.getChildAt(nextIdx)?.requestFocus()
                        } else {
                            pendingDockFocusPkg = null
                            pendingDockFocusIdx = -1
                            firstTopPill()?.requestFocus()
                        }
                    }
                }
            }
        }, {
            if (!suppressDockDismissRefocus) {
                dock.post {
                    val target = dock.findViewWithTag<View>(pkg)
                        ?: if (dock.childCount > 0) dock.getChildAt(anchorIdx.coerceIn(0, dock.childCount - 1)) else firstTopPill()
                    target?.requestFocus()
                }
            }
            suppressDockDismissRefocus = false
        })
    }

    private fun moveDockItem(pkg: String, delta: Int) {
        val idx = dockApps.indexOfFirst { it.activityInfo.packageName == pkg }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, dockApps.lastIndex)
        if (target == idx) {
            dock.findViewWithTag<View>(pkg)?.requestFocus()
            return
        }
        val item = dockApps.removeAt(idx)
        dockApps.add(target, item)
        pendingDockFocusPkg = pkg
        pendingDockFocusIdx = target
        saveDockOrder()
        buildDock()
    }

    private fun saveDockOrder() {
        val prefs = SettingsStore.prefs(this)
        prefs.edit().putString(SettingsStore.KEY_DOCKORDER, dockApps.joinToString(",") { it.activityInfo.packageName }).apply()
        SettingsStore.savePersistentState(this)
    }

    private fun renameDockItem(pkg: String, defaultLabel: String, fallbackIdx: Int = 0) {
        val prefs = SettingsStore.prefs(this)
        val input = EditText(this)
        input.setText(prefs.getString("dockName_$pkg", defaultLabel) ?: defaultLabel)
        var saved = false
        AlertDialog.Builder(this)
            .setTitle("تعديل الاسم")
            .setView(input)
            .setPositiveButton("حفظ") { _, _ ->
                saved = true
                val name = input.text.toString().trim()
                if (name.isBlank() || name == defaultLabel) prefs.edit().remove("dockName_$pkg").apply()
                else prefs.edit().putString("dockName_$pkg", name).apply()
                SettingsStore.savePersistentState(this)
                pendingDockFocusPkg = pkg
                pendingDockFocusIdx = fallbackIdx
                buildDock()
            }
            .setNegativeButton("إلغاء", null)
            .setOnDismissListener {
                if (!saved) {
                    dock.post {
                        val target = dock.findViewWithTag<View>(pkg)
                            ?: if (dock.childCount > 0) dock.getChildAt(fallbackIdx.coerceIn(0, dock.childCount - 1)) else firstTopPill()
                        target?.requestFocus()
                    }
                }
            }
            .show()
    }

    private fun applyRect(json: String, targetType: RectTarget) {
        val rootLayout = root ?: return
        try {
            val o = JSONObject(json)
            val rootW = if (rootLayout.width > 0) rootLayout.width.toDouble() else resources.displayMetrics.widthPixels.toDouble()
            val rootH = if (rootLayout.height > 0) rootLayout.height.toDouble() else resources.displayMetrics.heightPixels.toDouble()
            val viewW = o.optDouble("viewW", 0.0)
            val viewH = o.optDouble("viewH", 0.0)
            val density = resources.displayMetrics.density.toDouble()
            val sx = if (viewW > 1.0) rootW / viewW else density
            val sy = if (viewH > 1.0) rootH / viewH else density

            val rawW = if (o.has("width")) o.optDouble("width", 0.0) else o.optDouble("w", 0.0)
            val rawH = if (o.has("height")) o.optDouble("height", 0.0) else o.optDouble("h", 0.0)
            val target = when (targetType) {
                RectTarget.CARD -> cardGhost
                RectTarget.ADHKAR -> adhkarGhost
                RectTarget.WEATHER -> weatherGhost
            }
            if (rawW <= 2.0 || rawH <= 2.0) {
                var changed = false
                if (target != null && target.visibility != View.GONE) {
                    target.visibility = View.GONE
                    changed = true
                }
                when (targetType) {
                    RectTarget.CARD -> {
                        if (cardRectReady) { cardRectReady = false; changed = true }
                        exitCardTabs()
                        lastCardRectKey = ""
                    }
                    RectTarget.ADHKAR -> {
                        if (adhkarRectReady) { adhkarRectReady = false; changed = true }
                        lastAdhkarRectKey = ""
                    }
                    RectTarget.WEATHER -> {
                        if (weatherRectReady) { weatherRectReady = false; changed = true }
                        lastWeatherRectKey = ""
                    }
                }
                if (changed) updateFocusChains()
                return
            }

            if (target != null && target.visibility != View.VISIBLE) {
                target.visibility = View.VISIBLE
            }

            val x = (o.optDouble("x", 0.0) * sx).toInt()
            val y = (o.optDouble("y", 0.0) * sy).toInt()
            val w = (rawW * sx).coerceAtLeast(dp(40).toDouble()).toInt()
            val h = (rawH * sy).coerceAtLeast(dp(36).toDouble()).toInt()

            var clampedY = y
            var clampedH = h
            if (targetType == RectTarget.CARD) {
                val topBound = (if (topBar.height > 0) topBar.height else dp(44)) + dp(4)
                val scrollerH = dockScroll?.height?.takeIf { it > 0 } ?: dp(96)
                val dockVisible = ::dock.isInitialized && dock.visibility == View.VISIBLE
                val dockTop = if (dockVisible) {
                    (rootH.toInt() - scrollerH - dockBottomMarginPx - dp(12))
                } else {
                    (rootH.toInt() - lastChromeHeightPx - dp(12))
                }
                val maxCardH = (dockTop - topBound).coerceAtLeast(dp(80))
                clampedH = h.coerceAtMost(maxCardH)
                val bottomBound = (dockTop - clampedH).coerceAtLeast(topBound)
                clampedY = y.coerceIn(topBound, bottomBound)
            }

            val leftPx = x.coerceIn(0, (rootW.toInt() - w).coerceAtLeast(0))
            val key = "$leftPx,$clampedY,$w,$clampedH"
            val prevKey = when (targetType) {
                RectTarget.CARD -> lastCardRectKey
                RectTarget.ADHKAR -> lastAdhkarRectKey
                RectTarget.WEATHER -> lastWeatherRectKey
            }
            if (key != prevKey) {
                when (targetType) {
                    RectTarget.CARD -> lastCardRectKey = key
                    RectTarget.ADHKAR -> lastAdhkarRectKey = key
                    RectTarget.WEATHER -> lastWeatherRectKey = key
                }
                val lp = FrameLayout.LayoutParams(w, clampedH).apply {
                    gravity = Gravity.TOP or Gravity.LEFT
                    leftMargin = leftPx
                    topMargin = clampedY
                }
                target?.layoutParams = lp
                target?.requestLayout()
            }

            var readyChanged = false
            when (targetType) {
                RectTarget.CARD -> if (!cardRectReady) { cardRectReady = true; readyChanged = true }
                RectTarget.ADHKAR -> if (!adhkarRectReady) { adhkarRectReady = true; readyChanged = true }
                RectTarget.WEATHER -> if (!weatherRectReady) { weatherRectReady = true; readyChanged = true }
            }
            if (readyChanged) updateFocusChains()
        } catch (_: Throwable) {
        }
    }

    private fun updateFocusChains() {
        val sp = SettingsStore.prefs(this)
        val swapped = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SWAPCENTERSTAGE, false)
        val showCard = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWMAINCARD, true)
        val showWeather = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTOPWEATHER, true)
        val cardVisible = showCard && cardRectReady && cardGhost?.visibility == View.VISIBLE
        val adhkarVisible = adhkarRectReady && adhkarGhost?.visibility == View.VISIBLE
        val weatherVisible = showWeather && weatherRectReady && weatherGhost?.visibility == View.VISIBLE
        val cardId = if (cardVisible) (cardGhost?.id ?: View.NO_ID) else View.NO_ID
        val adhkarId = if (adhkarVisible) (adhkarGhost?.id ?: View.NO_ID) else View.NO_ID
        val weatherId = if (weatherVisible) (weatherGhost?.id ?: View.NO_ID) else View.NO_ID
        val dockId = if (::dock.isInitialized && dock.visibility == View.VISIBLE) (firstDockChild()?.id ?: View.NO_ID) else View.NO_ID
        val downTarget = when {
            cardId != View.NO_ID -> cardId
            adhkarId != View.NO_ID -> adhkarId
            else -> dockId
        }
        val rtl = isRtlLayout()

        val topList = mutableListOf<View>()
        for (i in 0 until topBar.childCount) {
            val c = topBar.getChildAt(i)
            if (c.visibility != View.VISIBLE) continue
            if (c === toolsInline) {
                for (j in 0 until toolsInline.childCount) {
                    val tool = toolsInline.getChildAt(j)
                    if (tool.visibility == View.VISIBLE && tool.isFocusable) topList.add(tool)
                }
            } else if (c.isFocusable) {
                topList.add(c)
            }
        }
        FocusEngine.wireRow(topList, isRtl = rtl, upId = View.NO_ID, downId = downTarget, wrap = false)
        if (weatherVisible && topList.isNotEmpty()) {
            topList.last().nextFocusLeftId = weatherId
        }

        val anchorTop = firstTopPill()?.id ?: View.NO_ID
        val leftTopId = (leftmostTopPill()?.id ?: anchorTop)
        weatherGhost?.let { wg ->
            wg.visibility = if (showWeather && weatherRectReady) View.VISIBLE else View.GONE
            wg.nextFocusUpId = wg.id
            wg.nextFocusLeftId = wg.id
            wg.nextFocusRightId = leftTopId
            wg.nextFocusDownId = when {
                adhkarId != View.NO_ID -> adhkarId
                cardId != View.NO_ID -> cardId
                else -> dockId
            }
        }
        cardGhost?.let { cg ->
            cg.nextFocusUpId = anchorTop
            cg.nextFocusDownId = dockId
            cg.nextFocusLeftId = if (!swapped) adhkarId else View.NO_ID
            cg.nextFocusRightId = if (swapped) adhkarId else View.NO_ID
        }
        adhkarGhost?.let { ag ->
            ag.nextFocusUpId = if (weatherId != View.NO_ID) weatherId else anchorTop
            ag.nextFocusDownId = dockId
            ag.nextFocusLeftId = if (swapped) cardId else View.NO_ID
            ag.nextFocusRightId = if (!swapped) cardId else View.NO_ID
        }

        val dockList = if (::dock.isInitialized && dock.visibility == View.VISIBLE) {
            (0 until dock.childCount).map { dock.getChildAt(it) }
        } else {
            emptyList()
        }
        val upFromDock = when {
            cardId != View.NO_ID -> cardId
            adhkarId != View.NO_ID -> adhkarId
            else -> anchorTop
        }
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
                SettingsStore.persistResolvedAccentRgb(this, rgb, accentColor)
            }
        } catch (_: Throwable) {
        }
        if (::topBar.isInitialized) {
            ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)
        }
        refreshDockLiveStyles()
    }

    private fun flipCard(dir: String) {
        evalHomeJs("if(window.__onHomeFlip){window.__onHomeFlip('$dir');}")
    }

    private fun evalHomeJs(js: String) {
        try {
            webView?.evaluateJavascript("(function(){try{$js}catch(e){}})();", null)
        } catch (_: Throwable) {
        }
    }

    private fun dominantColorCached(pkg: String, d: Drawable?): Int {
        dominantColorCache.get(pkg)?.let { return it }
        val c = dominantColor(d)
        dominantColorCache.put(pkg, c)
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
        if (CompactAppMenu.handleKeyEvent(this, event)) return true
        if (!homeInitialized) return super.dispatchKeyEvent(event)

        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BACK -> {
                    val wv = webView
                    if (wv != null) {
                        wv.evaluateJavascript("(function(){return Boolean(window.__tvHasBanner && window.__tvHasBanner());})();") { raw ->
                            if (raw == "true") {
                                evalHomeJs("window.__tvDismissBanner && window.__tvDismissBanner();")
                            } else {
                                handleHomeBackAction()
                            }
                        }
                        return true
                    }
                    handleHomeBackAction()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER -> {
                    val cur = currentFocus
                    if (cur == null || !cur.isAttachedToWindow || cur === webView || cur === root) {
                        val fallback = resolvePendingDockView() ?: firstTopPill()
                        fallback?.requestFocus()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun updateDockBottomMargin(chromeHeightCss: Int, viewHeightCss: Int) {
        val ds = dockScroll ?: return
        val rootH = root?.height?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val sy = if (viewHeightCss > 1) rootH.toFloat() / viewHeightCss.toFloat() else resources.displayMetrics.density
        lastViewHeightCss = viewHeightCss
        lastChromeHeightPx = (chromeHeightCss * sy).toInt()
        val nextMargin = (lastChromeHeightPx + dp(1)).coerceAtLeast(dp(2))
        if (kotlin.math.abs(nextMargin - dockBottomMarginPx) >= 2) {
            dockBottomMarginPx = nextMargin
            val lp = ds.layoutParams as? FrameLayout.LayoutParams
            if (lp != null) {
                lp.bottomMargin = nextMargin
                ds.layoutParams = lp
                ds.requestLayout()
            }
        }
        ds.post { pushHomeBottomReserve() }
    }

    private fun pushHomeBottomReserve() {
        val ds = dockScroll ?: return
        val rootH = root?.height?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val viewH = if (lastViewHeightCss > 1) lastViewHeightCss else (rootH / density).toInt().coerceAtLeast(360)
        val sy = if (viewH > 1) rootH.toFloat() / viewH.toFloat() else density
        val sp = SettingsStore.prefs(this)
        val showDock = ::dock.isInitialized && dock.visibility == View.VISIBLE &&
            SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWAPPDOCK, true)
        val reservePx = if (showDock) {
            val scale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKSCALE, 1.0f).coerceIn(0.8f, 1.25f)
            val estDockH = dp((DOCK_TILE_H_DP * scale + 26f).toInt())
            val measuredDockH = ds.height.takeIf { it > dp(40) } ?: estDockH
            measuredDockH + dockBottomMarginPx + dp(14)
        } else {
            (lastChromeHeightPx + dp(14)).coerceAtLeast(dp(56))
        }
        val reserveCss = kotlin.math.ceil((reservePx / sy).toDouble()).toInt()
            .coerceIn(72, (viewH * 0.45f).toInt().coerceAtLeast(120))
        evalHomeJs("document.documentElement.style.setProperty('--home-bottom-reserve', '${reserveCss}px'); window.__onHomeReserveChanged && window.__onHomeReserveChanged();")
    }

    private fun handleHomeBackAction() {
        if (cardTabsEntered) {
            exitCardTabs()
            cardGhost?.requestFocus()
            return
        }
        if (movingDockPkg != null) {
            movingDockPkg = null
            buildDock()
            return
        }
        val pinned = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_TOOLSPINNEDOPEN, false)
        if (::toolsInline.isInitialized && toolsInline.visibility == View.VISIBLE && !pinned) {
            toolsInline.visibility = View.GONE
            updateFocusChains()
            toolsBtn?.requestFocus()
            return
        }
        firstTopPill()?.requestFocus()
    }

    @Deprecated("Launcher never exits on Back")
    override fun onBackPressed() {
        // Keep user inside the TV launcher.
    }

    override fun startActivity(intent: Intent) {
        super.startActivity(intent)
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }

    override fun startActivityForResult(intent: Intent, requestCode: Int) {
        super.startActivityForResult(intent, requestCode)
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            try { unregisterReceiver(settingsReceiver) } catch (_: Throwable) { }
            receiverRegistered = false
        }
        dockPulseAnimators.values.forEach { try { it.cancel() } catch (_: Throwable) { } }
        dockPulseAnimators.clear()
        dockShineAnimators.values.forEach { try { it.cancel() } catch (_: Throwable) { } }
        dockShineAnimators.clear()
        rescueHandler.removeCallbacks(rescueTimeoutRunnable)
        rescueOverlay = null
        try { ioExecutor.shutdownNow() } catch (_: Throwable) { }
        try { cardGhost?.animate()?.cancel() } catch (_: Throwable) { }
        try { adhkarGhost?.animate()?.cancel() } catch (_: Throwable) { }
        try { weatherGhost?.animate()?.cancel() } catch (_: Throwable) { }
        try {
            webView?.let { wv ->
                wv.stopLoading()
                wv.removeJavascriptInterface("AndroidHome")
                wv.removeJavascriptInterface("AndroidSettings")
                wv.removeJavascriptInterface("AndroidTV")
                wv.removeJavascriptInterface("AdhanTV")
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.destroy()
            }
            webView = null
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }
}