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
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject

class MainActivity : Activity() {
    companion object {
        const val EXTRA_SKIP_ONBOARDING_ONCE = "skip_onboarding_once"
        @Volatile
        var onboardingDoneInMemory: Boolean = false
        private const val DOCK_TILE_W_DP = 132f
        private const val DOCK_TILE_H_DP = 76f
        private const val DOCK_TILE_RADIUS_DP = 14f
        private const val DOCK_GLOW_PAD_DP = 16f
        private const val DOCK_RING_DP = 2.5f

        private val dominantColorCache = LruCache<String, Int>(64)
        private val dockDrawableCache = LruCache<String, Pair<Drawable?, Drawable?>>(64)
    }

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
        val nameView: TextView,
        val domColor: Int,
        val pkg: String
    )

    private var btnApps: Button? = null
    private var btnSettings: Button? = null
    private var btnDeviceSettings: Button? = null
    private var toolsBtn: Button? = null

    private var cardGhost: View? = null
    private var adhkarGhost: View? = null
    private var dockScroll: HorizontalScrollView? = null
    private var radioPill: Button? = null
    private var cardTabsEntered = false

    private val dockApps = mutableListOf<ResolveInfo>()
    private var cardRectReady = false
    private var adhkarRectReady = false
    private var receiverRegistered = false
    private var isActivityResumed = false
    private var prefsDirtyForResume = false
    private var lastPrefsStamp = 0L
    private var lastWeatherSyncMs = 0L
    private var lastCardRectKey = ""
    private var lastAdhkarRectKey = ""
    private var dockBottomMarginPx = 0
    private var lastChromeHeightPx = 0
    private var lastViewHeightCss = 0
    private val ioExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val dockPulseAnimators = HashMap<View, android.animation.ObjectAnimator>()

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
        try { AthanScheduler.scheduleAll(this) } catch (_: Throwable) { }
        try { LiveDataSyncService.schedule(this) } catch (_: Throwable) { }
        val now = System.currentTimeMillis()
        if (now - lastWeatherSyncMs > 15_000L) {
            lastWeatherSyncMs = now
            ioExecutor.execute {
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
            prefs.edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, false).commit()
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

        btnApps?.tag = "apps"
        btnSettings?.tag = "settings"
        btnDeviceSettings?.tag = "device"
        toolsBtn?.tag = "tools"

        topBar.addView(btnSettings)
        topBar.addView(btnApps)
        topBar.addView(btnDeviceSettings)
        topBar.addView(toolsBtn)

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
        }.apply { tag = "device" })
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
        onCardRect = { json -> runOnUiThread { applyRect(json, isCard = true) } },
        onAdhkarRect = { json -> runOnUiThread { applyRect(json, isCard = false) } },
        onAccentColor = { rgb -> runOnUiThread { applyAccentColor(rgb) } },
        onOpenDetail = { panel -> runOnUiThread { openDetail(panel) } },
        onPanelChanged = { panel -> if (panel.isNotBlank()) currentPanel = panel },
        onBottomChromeHeight = { chromeH, viewH -> runOnUiThread { updateDockBottomMargin(chromeH, viewH) } },
        onRenderGone = { dead -> runOnUiThread { if (dead == webView) recreateHomeWebView() } },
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
        wv.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
        updateFocusChains()
        evalHomeJs("window.__onNativePrefsChanged && window.__onNativePrefsChanged();")
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.getBooleanExtra(EXTRA_SKIP_ONBOARDING_ONCE, false) == true) {
            try { intent.removeExtra(EXTRA_SKIP_ONBOARDING_ONCE) } catch (_: Throwable) { }
        }
        if (homeInitialized) {
            prefsDirtyForResume = true
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        applyImmersiveFullscreen()
        if (homeInitialized) {
            val stamp = SettingsStore.prefs(this).getLong("__last_updated_ms", 0L)
            if (prefsDirtyForResume || stamp != lastPrefsStamp) {
                prefsDirtyForResume = false
                applyFreshPrefsToHome()
            }
            updateRadioButton()
            ensureNativeFocus()
        }
    }

    override fun onPause() {
        isActivityResumed = false
        CompactAppMenu.dismiss(this, invokeDismissCallback = false)
        super.onPause()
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

    private fun glassPill(label: String, icon: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.id = View.generateViewId()
        val circular = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_TOPBARCIRCULARMODE, false)
        b.text = if (circular) icon else "$icon  $label"
        b.isAllCaps = false
        b.isFocusable = true
        b.isFocusableInTouchMode = true
        b.isSoundEffectsEnabled = false
        b.setOnClickListener { onClick() }
        b.gravity = Gravity.CENTER
        if (circular) {
            b.setPadding(0, 0, 0, 0)
            b.minWidth = dp(30)
        } else {
            b.setPadding(dp(7), 0, dp(7), 0)
        }
        b.textSize = 10.5f
        b.setTextColor(Color.WHITE)
        val alpha = SettingsStore.getFloatSafely(SettingsStore.prefs(this), SettingsStore.KEY_TOPBARALPHA, 0.78f)
        b.background = ColorEngine.pillBackground(resources.displayMetrics.density, alpha, accentColor, focused = false, circular = circular)
        b.elevation = 0f
        b.setOnFocusChangeListener { v, hasFocus ->
            val sp = SettingsStore.prefs(this)
            val curAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARALPHA, 0.78f)
            val curCircular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
            v.background = ColorEngine.pillBackground(resources.displayMetrics.density, curAlpha, accentColor, hasFocus, circular = curCircular)
            if (v is Button) {
                if (curCircular) {
                    v.text = if (hasFocus) "$icon  $label" else icon
                    if (hasFocus) {
                        v.setPadding(dp(13), 0, dp(13), 0)
                        val lp = v.layoutParams as? LinearLayout.LayoutParams
                        if (lp != null) { lp.width = LinearLayout.LayoutParams.WRAP_CONTENT; v.layoutParams = lp }
                    } else {
                        v.setPadding(0, 0, 0, 0)
                        val lp = v.layoutParams as? LinearLayout.LayoutParams
                        if (lp != null) { lp.width = dp(30); v.layoutParams = lp }
                    }
                } else {
                    v.text = "$icon  $label"
                }
            }
            val target = if (hasFocus) 1.03f else 1f
            v.animate().scaleX(target).scaleY(target).setDuration(70L).start()
            if (hasFocus && ::toolsInline.isInitialized) {
                val pinned = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOOLSPINNEDOPEN, false)
                if (v.parent !== toolsInline && toolsInline.visibility == View.VISIBLE && !pinned) {
                    toolsInline.visibility = View.GONE
                    updateFocusChains()
                }
            }
        }
        b.layoutParams = LinearLayout.LayoutParams(
            if (circular) dp(30) else LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(28)
        ).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }
        return b
    }

    private fun updateRadioButton() {
        val b = radioPill ?: return
        val playing = RadioService.isPlaying
        b.text = if (playing) "\u23F9  إيقاف الإذاعة" else "\uD83D\uDCFB  الإذاعة"
        b.contentDescription = if (playing) "إيقاف الإذاعة" else "تشغيل الإذاعة"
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
        updateFocusChains()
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

    private fun readDockGlowIntensity(prefs: android.content.SharedPreferences): Float {
        return try {
            when (val raw = prefs.all[SettingsStore.KEY_DOCKGLOW]) {
                is Float -> raw.coerceIn(0f, 1.5f)
                is Double -> raw.toFloat().coerceIn(0f, 1.5f)
                is Int -> raw.toFloat().coerceIn(0f, 1.5f)
                is Boolean -> if (raw) 0.45f else 0f
                is String -> raw.toFloatOrNull()?.coerceIn(0f, 1.5f) ?: 0.45f
                else -> 0.45f
            }
        } catch (_: Throwable) {
            0.45f
        }
    }

    private fun resolveDockGlowColor(prefs: android.content.SharedPreferences, domColor: Int): Int {
        val mode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKGLOWCOLORMODE, "adaptive")
        return when (mode) {
            "white" -> Color.WHITE
            "app" -> domColor
            "custom" -> {
                val hex = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKGLOWCOLORHEX, "#ffffff").trim()
                try { Color.parseColor(hex) } catch (_: Throwable) { Color.WHITE }
            }
            "adaptive" -> accentColor
            else -> accentColor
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
        val dockGlowIntensity = readDockGlowIntensity(prefs)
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
            val cardStyle = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKCARDSTYLE, "icon")
            val iconDrawable = cachedDraw.first
            val bannerDrawable = cachedDraw.second
            val useBanner = cardStyle == "banner" && bannerDrawable != null && bannerDrawable !== iconDrawable
            val displayDrawable = if (useBanner) bannerDrawable else iconDrawable
            val hasBanner = useBanner
            val customName = prefs.getString("dockName_$pkg", null)
            val label = customName ?: try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }

            // Room around each tile for the outer glow halo layer. The halo is drawn
            // outside the tile bounds, so the tile needs its own horizontal padding
            // and the dock needs no extra vertical space.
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

            val cardBox = FrameLayout(this).apply {
                clipToOutline = true
                elevation = 0f
                layoutParams = FrameLayout.LayoutParams(tileW, tileH, Gravity.CENTER)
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
            boxWrap.addView(haloView)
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
                setPadding(dp(4), dp(3), dp(4), 0)
                setShadowLayer(4f, 0f, 1f, Color.argb(185, 0, 0, 0))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            tileRoot.addView(nameView)

            val domColor = dominantColorCached(pkg, displayDrawable)
            val tileMeta = DockTileStyleMeta(cardBox, haloView, nameView, domColor, pkg)
            cardBox.tag = tileMeta
            boxWrap.tag = tileMeta
            styleDockTile(cardBox, haloView, nameView, domColor, focused = false, isMoving = (movingDockPkg == pkg), glowIntensity = dockGlowIntensity, dockShape = dockShape, dockRoundness = dockRoundness)

            tileRoot.setOnFocusChangeListener { v, hasFocus ->
                val sp = SettingsStore.prefs(this@MainActivity)
                val liveGlow = readDockGlowIntensity(sp)
                val liveFocusScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.05f).coerceIn(1.0f, 1.18f)
                val liveShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
                val liveRound = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
                if (hasFocus) {
                    collapseToolsIfUnpinned()
                    scrollDockToTile(v)
                }
                styleDockTile(cardBox, haloView, nameView, domColor, hasFocus, isMoving = (movingDockPkg == pkg), glowIntensity = liveGlow, dockShape = liveShape, dockRoundness = liveRound)
                v.animate()
                    .scaleX(if (hasFocus) liveFocusScale else 1f)
                    .scaleY(if (hasFocus) liveFocusScale else 1f)
                    .translationY(if (hasFocus) -dp(3).toFloat() else 0f)
                    .setDuration(100L)
                    .start()
            }

            tileRoot.setOnClickListener {
                if (movingDockPkg == pkg) {
                    movingDockPkg = null
                    val sp = SettingsStore.prefs(this@MainActivity)
                    styleDockTile(cardBox, haloView, nameView, domColor, tileRoot.hasFocus(), isMoving = false, glowIntensity = readDockGlowIntensity(sp), dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"), dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25))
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
                            styleDockTile(cardBox, haloView, nameView, domColor, tileRoot.hasFocus(), isMoving = false, glowIntensity = readDockGlowIntensity(sp), dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"), dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25))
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
        val glow = readDockGlowIntensity(sp)
        val focusScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f).coerceIn(1.0f, 1.18f)
        val shape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
        val round = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
        for (i in 0 until dock.childCount) {
            val tile = dock.getChildAt(i) as? ViewGroup ?: continue
            val wrap = tile.getChildAt(0) as? ViewGroup ?: continue
            val meta = wrap.tag as? DockTileStyleMeta ?: continue
            val focused = tile.hasFocus()
            styleDockTile(meta.cardBox, meta.haloView, meta.nameView, meta.domColor, focused, isMoving = (movingDockPkg == meta.pkg), glowIntensity = glow, dockShape = shape, dockRoundness = round)
            val targetScale = if (focused) focusScale else 1f
            val targetTy = if (focused) -dp(3).toFloat() else 0f
            if (tile.scaleX != targetScale) tile.scaleX = targetScale
            if (tile.scaleY != targetScale) tile.scaleY = targetScale
            if (tile.translationY != targetTy) tile.translationY = targetTy
        }
    }

    private fun cancelDockPulse(view: View) {
        dockPulseAnimators.remove(view)?.let {
            try { it.cancel() } catch (_: Throwable) { }
        }
    }

    private fun styleDockTile(
        cardBox: FrameLayout,
        haloView: View,
        nameView: TextView,
        domColor: Int,
        focused: Boolean,
        isMoving: Boolean,
        glowIntensity: Float,
        dockShape: String = "rounded",
        dockRoundness: Int = 25
    ) {
        val sp = SettingsStore.prefs(this)
        val glowColor = resolveDockGlowColor(sp, domColor)
        val glowStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWSTYLE, "halo")
        val intensity = glowIntensity.coerceIn(0f, 1.5f)
        val glowLevel = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKGLOWINTENSITY, 1.0f).coerceIn(0f, 1f)
        val effectiveIntensity = intensity * glowLevel
        val active = focused || isMoving
        val hasGlow = active && intensity > 0.02f
        val gr = Color.red(glowColor)
        val gg = Color.green(glowColor)
        val gb = Color.blue(glowColor)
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

        cancelDockPulse(cardBox)
        cancelDockPulse(haloView)
        // Projectivy-style: icons stay full-color (alpha 1.0); only the focused tile gets a
        // thin bright border plus a soft outer halo in the selected glow color.
        if (!active) {
            haloView.background = null
            haloView.alpha = 0f
            // Keep the chosen dock shape (corner radius) on unfocused tiles too, so the
            // selected geometry is visible permanently — not only while focused.
            val unfocusedShape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                applyCorners(this)
                setColor(Color.TRANSPARENT)
            }
            cardBox.background = unfocusedShape
            cardBox.clipToOutline = true
            cardBox.foreground = null
            cardBox.elevation = 0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cardBox.outlineSpotShadowColor = Color.TRANSPARENT
                cardBox.outlineAmbientShadowColor = Color.TRANSPARENT
            }
            nameView.setTextColor(Color.argb(232, 236, 242, 250))
            return
        }

        val brightStroke = Color.rgb(
            ((gr * 0.45f) + 140f).toInt().coerceIn(0, 255),
            ((gg * 0.45f) + 140f).toInt().coerceIn(0, 255),
            ((gb * 0.45f) + 140f).toInt().coerceIn(0, 255)
        )
        val ringColor = if (isMoving) accentColor else brightStroke
        val borderPx = dpF(1.0f).toInt().coerceAtLeast(1)
        val baseBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            applyCorners(this)
            setColor(Color.TRANSPARENT)
            setStroke(borderPx, ringColor)
        }
        cardBox.alpha = 1f
        cardBox.foreground = null

        when (glowStyle) {
            "double-ring" -> {
                val inner = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    applyCorners(this, 3.5f)
                    setColor(Color.TRANSPARENT)
                    setStroke(
                        dpF(1.2f).toInt().coerceAtLeast(1),
                        Color.argb((120 + effectiveIntensity * 90f).toInt().coerceIn(90, 220), gr, gg, gb)
                    )
                }
                cardBox.background = android.graphics.drawable.LayerDrawable(arrayOf(baseBg, inner)).apply {
                    val ins = dp(4)
                    setLayerInset(1, ins, ins, ins, ins)
                }
            }
            "bottom-ray" -> {
                cardBox.background = baseBg
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val bar = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb((190 + effectiveIntensity * 60f).toInt().coerceIn(150, 255), gr, gg, gb),
                            Color.WHITE,
                            Color.argb((190 + effectiveIntensity * 60f).toInt().coerceIn(150, 255), gr, gg, gb),
                            Color.TRANSPARENT
                        )
                    ).apply { cornerRadius = dpF(3f) }
                    cardBox.foreground = android.graphics.drawable.LayerDrawable(arrayOf(bar)).apply {
                        setLayerGravity(0, Gravity.BOTTOM or Gravity.FILL_HORIZONTAL)
                        setLayerHeight(0, dp(4))
                        setLayerInset(0, dp(10), 0, dp(10), dp(1))
                    }
                }
            }
            "shadow" -> {
                cardBox.background = baseBg
                cardBox.elevation = (4f + effectiveIntensity * 12f).coerceIn(0f, 24f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    cardBox.outlineSpotShadowColor = ringColor
                    cardBox.outlineAmbientShadowColor = ringColor
                }
            }
            else -> { // "halo", "pulse", "shine"
                cardBox.background = baseBg
            }
        }

        // Soft outer halo: a real layer behind the tile (the silhouette was transparent,
        // so elevation shadows never drew anything, and shadow colors need Android 9+).
        // The halo layer is wider than the tile by DOCK_GLOW_PAD_DP on every side.
        val haloPadPx = dp(DOCK_GLOW_PAD_DP.toInt())
        val cardW = (cardBox.layoutParams?.width ?: 0).coerceAtLeast(1)
        val cardH = (cardBox.layoutParams?.height ?: 0).coerceAtLeast(1)
        if (hasGlow && glowStyle != "shadow") {
            val haloAlpha = (0.24f + effectiveIntensity * 0.5f).coerceIn(0f, 0.94f)
            val radius = Math.hypot(
                cardW / 2.0 + haloPadPx,
                cardH / 2.0 + haloPadPx
            ).toFloat().coerceAtLeast(1f)
            haloView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                applyCorners(this, insetDp = -DOCK_GLOW_PAD_DP)
                setGradientType(GradientDrawable.RADIAL_GRADIENT)
                gradientRadius = radius
                colors = intArrayOf(
                    Color.argb((255f * haloAlpha).toInt().coerceIn(0, 255), gr, gg, gb),
                    Color.argb((150f * haloAlpha).toInt().coerceIn(0, 255), gr, gg, gb),
                    Color.TRANSPARENT
                )
            }
            haloView.alpha = 1f
        } else {
            haloView.background = null
            haloView.alpha = 0f
        }
        // Keep elevation at 0: the halo is drawn by haloView, not by a shadow.
        cardBox.elevation = 0f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            cardBox.outlineSpotShadowColor = Color.TRANSPARENT
            cardBox.outlineAmbientShadowColor = Color.TRANSPARENT
        }

        if (hasGlow && (glowStyle == "pulse" || glowStyle == "shine")) {
            // Pulse/Shine animates the glow (outer halo) only; the icon stays fully opaque.
            val fromAlpha = if (glowStyle == "shine") 0.25f else 0.45f
            val toAlpha = 1f
            val durationMs = if (glowStyle == "shine") 560L else 820L
            val pulseAnim = android.animation.ObjectAnimator.ofFloat(
                haloView, "alpha", fromAlpha, toAlpha
            ).apply {
                duration = durationMs
                repeatMode = android.animation.ValueAnimator.REVERSE
                repeatCount = android.animation.ValueAnimator.INFINITE
                start()
            }
            dockPulseAnimators[haloView] = pulseAnim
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
                    prefs.edit().putString(SettingsStore.KEY_DOCKFAVORITES, favorites.joinToString(",")).commit()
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
        prefs.edit().putString(SettingsStore.KEY_DOCKORDER, dockApps.joinToString(",") { it.activityInfo.packageName }).commit()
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
                if (name.isBlank() || name == defaultLabel) prefs.edit().remove("dockName_$pkg").commit()
                else prefs.edit().putString("dockName_$pkg", name).commit()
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

    private fun applyRect(json: String, isCard: Boolean) {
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
            val target = if (isCard) cardGhost else adhkarGhost
            if (rawW <= 2.0 || rawH <= 2.0) {
                var changed = false
                if (target != null && target.visibility != View.GONE) {
                    target.visibility = View.GONE
                    changed = true
                }
                if (isCard) {
                    if (cardRectReady) { cardRectReady = false; changed = true }
                    exitCardTabs()
                    lastCardRectKey = ""
                } else {
                    if (adhkarRectReady) { adhkarRectReady = false; changed = true }
                    lastAdhkarRectKey = ""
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
            if (isCard) {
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
            val prevKey = if (isCard) lastCardRectKey else lastAdhkarRectKey
            if (key != prevKey) {
                if (isCard) lastCardRectKey = key else lastAdhkarRectKey = key
                val lp = FrameLayout.LayoutParams(w, clampedH).apply {
                    gravity = Gravity.TOP or Gravity.LEFT
                    leftMargin = leftPx
                    topMargin = clampedY
                }
                target?.layoutParams = lp
                target?.requestLayout()
            }

            var readyChanged = false
            if (isCard && !cardRectReady) {
                cardRectReady = true
                readyChanged = true
            } else if (!isCard && !adhkarRectReady) {
                adhkarRectReady = true
                readyChanged = true
            }
            if (readyChanged) updateFocusChains()
        } catch (_: Throwable) {
        }
    }

    private fun updateFocusChains() {
        val sp = SettingsStore.prefs(this)
        val swapped = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SWAPCENTERSTAGE, false)
        val showCard = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWMAINCARD, true)
        val cardVisible = showCard && cardRectReady && cardGhost?.visibility == View.VISIBLE
        val adhkarVisible = adhkarRectReady && adhkarGhost?.visibility == View.VISIBLE
        val cardId = if (cardVisible) (cardGhost?.id ?: View.NO_ID) else View.NO_ID
        val adhkarId = if (adhkarVisible) (adhkarGhost?.id ?: View.NO_ID) else View.NO_ID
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

        val anchorTop = firstTopPill()?.id ?: View.NO_ID
        cardGhost?.let { cg ->
            cg.nextFocusUpId = anchorTop
            cg.nextFocusDownId = dockId
            cg.nextFocusLeftId = if (!swapped) adhkarId else View.NO_ID
            cg.nextFocusRightId = if (swapped) adhkarId else View.NO_ID
        }
        adhkarGhost?.let { ag ->
            ag.nextFocusUpId = anchorTop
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
        try { ioExecutor.shutdownNow() } catch (_: Throwable) { }
        try { cardGhost?.animate()?.cancel() } catch (_: Throwable) { }
        try { adhkarGhost?.animate()?.cancel() } catch (_: Throwable) { }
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