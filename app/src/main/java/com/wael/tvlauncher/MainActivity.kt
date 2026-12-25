package com.wael.tvlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.wifi.WifiManager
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
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.view.TextureView
import android.media.MediaPlayer
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.athan.AthanScheduler
import com.wael.tvlauncher.setup.FullSetupState
import com.wael.tvlauncher.setup.SetupActivity
import com.wael.tvlauncher.shared.NativeCenterCardView
import com.wael.tvlauncher.shared.NativeClockWidget
import com.wael.tvlauncher.shared.NativeDataEngine
import com.wael.tvlauncher.shared.NativeEventsHelper
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.SettingsStore
import com.wael.tvlauncher.updater.AppUpdater
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class MainActivity : Activity(), NativeDataEngine.DataListener {
    companion object {
        const val EXTRA_SKIP_ONBOARDING_ONCE = "skip_onboarding_once"
        @Volatile
        var onboardingDoneInMemory: Boolean = false
        private const val DOCK_TILE_W_DP = 138f
        private const val DOCK_TILE_H_DP = 78f
        private const val DOCK_TILE_RADIUS_DP = 14f
        private const val DOCK_GLOW_PAD_DP = 16f
        private const val DOCK_RING_DP = 2.2f

        private const val DOCK_ICON_META_PREFS = "dock_icon_meta"
        private const val DOCK_ICON_CACHE_DIR = "dock_icons"
        private val crashLoggerInstalled = java.util.concurrent.atomic.AtomicBoolean(false)

        /** Writes the last uncaught crash to filesDir/crash_last.txt so the next launch can show/report it. */
        fun installCrashLogger(context: Context) {
            if (!crashLoggerInstalled.compareAndSet(false, true)) return
            try {
                val appCtx = context.applicationContext ?: context
                val prev = Thread.getDefaultUncaughtExceptionHandler()
                Thread.setDefaultUncaughtExceptionHandler { t, e ->
                    try {
                        val text = buildString {
                            append("time=").append(System.currentTimeMillis()).append('\n')
                            append("thread=").append(t?.name).append('\n')
                            append(android.util.Log.getStackTraceString(e)).append('\n')
                        }
                        java.io.File(appCtx.filesDir, "crash_last.txt").writeText(text)
                    } catch (_: Throwable) { }
                    if (prev != null) {
                        prev.uncaughtException(t, e)
                    } else {
                        android.os.Process.killProcess(android.os.Process.myPid())
                    }
                }
            } catch (_: Throwable) { }
        }
        private val dominantColorCache = LruCache<String, Int>(64)
        private val dockDrawableCache = LruCache<String, Pair<Drawable?, Drawable?>>(64)
        private val dockBannerFlagCache = LruCache<String, Boolean>(64)
        private val dockIconSafeNameRegex = Regex("[^a-zA-Z0-9._-]")
    }

    private enum class RectTarget { CARD, ADHKAR, WEATHER }

    private var root: FrameLayout? = null
    private var wallpaperUnderlay: ImageView? = null
    private var liveWpTexture: TextureView? = null
    private var liveWpPlayer: MediaPlayer? = null
    private var dimOverlay: View? = null
    private var centerStage: LinearLayout? = null
    private var clockColumn: LinearLayout? = null
    private var clockTopDivider: View? = null
    private var clockWidget: NativeClockWidget? = null
    private var centerCard: NativeCenterCardView? = null
    private var adhkarIdx = 0
    private lateinit var topBar: LinearLayout
    private lateinit var toolsInline: LinearLayout
    private lateinit var dock: LinearLayout
    private var homeInitialized = false
    private var fallbackShown = false
    private var fallbackRestarting = false
    private var lastInitErrorSummary = ""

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

    private data class DockTileHolder(
        val pkg: String,
        val tileRoot: LinearLayout,
        val boxWrap: FrameLayout,
        val haloView: View,
        val outerFrameView: View,
        val cardBox: FrameLayout,
        val imgView: ImageView,
        val shineView: View,
        val nameView: TextView,
        var domColor: Int,
        var hasBanner: Boolean,
        var resolveInfo: ResolveInfo,
        var lastW: Int,
        var lastH: Int,
        var lastGlowPad: Int,
        var lastGap: Int,
        var labelText: String,
        var artBound: Boolean = false
    )

    private val dockTileHolders = HashMap<String, DockTileHolder>()
    private val dockArtExecutor = java.util.concurrent.Executors.newFixedThreadPool(2)
    private val pendingDockIconLoads = java.util.Collections.synchronizedSet(HashSet<String>())

    private var btnApps: Button? = null
    private var btnSettings: Button? = null
    private var btnDeviceSettings: Button? = null
    private var toolsBtn: Button? = null
    private var btnHomeSetup: Button? = null
    private var btnUpdate: Button? = null
    private var kahfPill: Button? = null
    private var wifiPill: Button? = null
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null
    private var wifiCallbackRegistered = false
    private var wifiLocationPermissionRequested = false
    private var lastConnectedWifiSsid: String? = null
    private var screenOffOverlay: View? = null
    private var sleepDimOverlay: View? = null
    private val sleepModeListener = object : SleepModeManager.Listener {
        override fun onSleepDimChanged(alpha: Float, active: Boolean) {
            runOnUiThread {
                sleepDimOverlay?.let { dim ->
                    dim.visibility = if (active) View.VISIBLE else View.GONE
                    dim.alpha = alpha.coerceIn(0f, 0.95f)
                }
            }
        }
        override fun onSleepFinished() {
            runOnUiThread {
                if (!isFinishing && !isDestroyed) enterScreenOff()
            }
        }
    }

    private var cardGhost: View? = null
    private var adhkarGhost: View? = null
    private var weatherGhost: View? = null
    private var nativeHome: NativeHomeViews? = null
    private var dockScroll: HorizontalScrollView? = null
    private var radioPill: Button? = null
    private var cardTabsEntered = false

    private val dockApps = mutableListOf<ResolveInfo>()
    private var cardRectReady = false
    private var adhkarRectReady = false
    private var weatherRectReady = true
    private var receiverRegistered = false
    private var updateReceiverRegistered = false
    private var isActivityResumed = false
    private var prefsDirtyForResume = false
    private var pendingWebSyncOnResume = false
    private var lastPrefsStamp = 0L
    private var lastWeatherSyncMs = 0L
    private var lastCardRectKey = ""
    private var lastAdhkarRectKey = ""
    private var lastWeatherRectKey = ""
    private var dockBottomMarginPx = 0
    private var lastChromeHeightPx = 0
    private var lastViewHeightCss = 0
    private val ioExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val reusablePulseAnimator = android.animation.ObjectAnimator().apply {
        setPropertyName("alpha")
        repeatMode = android.animation.ValueAnimator.REVERSE
        repeatCount = android.animation.ValueAnimator.INFINITE
    }
    private val reusableShineAnimator = android.animation.ObjectAnimator().apply {
        setPropertyName("translationX")
        repeatMode = android.animation.ValueAnimator.RESTART
        repeatCount = android.animation.ValueAnimator.INFINITE
        interpolator = android.view.animation.AccelerateDecelerateInterpolator()
    }
    private var activePulseView: View? = null
    private var activeShineView: View? = null
    private var lastPrewarmedAtMs = 0L
    private var lastDockSignature = ""
    private val pendingResumeChangedKeys = LinkedHashSet<String>()
    private val pendingLightCssVarsKeys = LinkedHashSet<String>()
    private var pendingBatchFullSync = false
    private val rescueHandler = Handler(Looper.getMainLooper())
    private val dpadGuard = FocusEngine.DpadGuard()
    private var isReorderingDock = false
    private var lastAppliedWallpaperKey: String = ""
    private var wallpaperRotateIntervalMs: Long = 0L
    private var wallpaperNextRotateAtMs: Long = 0L
    private var smartNotifEngine: SmartNotificationEngine? = null
    private val screensaverIdleRunnable = Runnable {
        if (isFinishing || isDestroyed || !isActivityResumed) return@Runnable
        val sp = SettingsStore.prefs(this@MainActivity)
        val liveWpSs = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_LIVEWP_SCREENSAVER_ENABLED, false)
        if (!liveWpSs && !SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERENABLED, true)) return@Runnable
        val timeoutMin = if (liveWpSs) SettingsStore.getIntSafely(sp, SettingsStore.KEY_LIVEWP_SCREENSAVER_MIN, 10) else SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERTIMEOUT, 5)
        if (timeoutMin <= 0) return@Runnable
        try {
            val sp = SettingsStore.prefs(this@MainActivity)
            if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_LIVEWP_SCREENSAVER_ENABLED, false)) {
                val launch = packageManager.getLaunchIntentForPackage("com.wael.tvlauncher.livewallpapers")
                    ?: packageManager.getLeanbackLaunchIntentForPackage("com.wael.tvlauncher.livewallpapers")
                if (launch != null) { startActivity(launch); return@Runnable }
            }
            startActivity(Intent(this@MainActivity, ScreensaverPreviewActivity::class.java))
        } catch (_: Throwable) { }
    }
    private var lastInfoBarMinute = -1
    private val adhkarRotateRunnable = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed || !isActivityResumed) return
            val snap = NativeDataEngine.getSnapshot(this@MainActivity)
            if (snap.adhkar.isNotEmpty()) {
                val item = snap.adhkar[adhkarIdx % snap.adhkar.size]
                adhkarIdx += 1
                nativeHome?.updateAdhkar(item.title, item.meta)
            }
            val nowMinKey = (System.currentTimeMillis() / 60_000L).toInt()
            if (nowMinKey != lastInfoBarMinute) {
                lastInfoBarMinute = nowMinKey
                try {
                    nativeHome?.updateCompactRich(NativeDataEngine.buildInfoBarSlotsJson(this@MainActivity, snap, isScreensaver = false))
                } catch (_: Throwable) { }
            }
            rescueHandler.postDelayed(this, 22_000L)
        }
    }
    private val wallpaperRotateRunnable = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed || !isActivityResumed) return
            val sp = SettingsStore.prefs(this@MainActivity)
            val mins = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERROTATEMINUTES, 5).coerceIn(0, 60)
            val autoOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_AUTOROTATEWALLPAPERS, mins > 0)
            val intervalMs = if (autoOn && mins > 0) mins * 60_000L else 0L
            if (intervalMs <= 0L) return

            ioExecutor.execute {
                if (SettingsStore.getWallpaperCount(applicationContext) > 1) {
                    SettingsStore.advanceWallpaperIndex(applicationContext)
                }
                val newKey = SettingsStore.getActiveWallpaperCacheKey(applicationContext)
                val bmp = try { SettingsStore.loadWallpaperUnderlayBitmap(applicationContext) } catch (_: Throwable) { null }
                val freshAccent = SettingsStore.resolveAccentColor(applicationContext)
                val mode = SettingsStore.getStringSafely(SettingsStore.prefs(applicationContext), SettingsStore.KEY_WALLPAPERTRANSITION, "fade")
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    val iv = wallpaperUnderlay
                    if (iv != null && bmp != null) {
                        lastAppliedWallpaperKey = newKey
                        NativeResourcePool.applyWallpaperTransition(iv, bmp, mode)
                    }
                    if (freshAccent != accentColor) {
                        accentColor = freshAccent
                        if (::topBar.isInitialized) {
                            try { ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this@MainActivity), freshAccent) } catch (_: Throwable) { }
                        }
                        try { clockWidget?.setAccentColor(freshAccent) } catch (_: Throwable) { }
                        try { ColorEngine.applyClockTopDivider(clockTopDivider, freshAccent) } catch (_: Throwable) { }
                        try { centerCard?.setAccentColor(freshAccent) } catch (_: Throwable) { }
                        try { nativeHome?.setAccentColor(freshAccent) } catch (_: Throwable) { }
                        try { nativeHome?.applySettings() } catch (_: Throwable) { }
                        try { refreshDockLiveStyles() } catch (_: Throwable) { }
                    }
                }
            }

            wallpaperRotateIntervalMs = intervalMs
            wallpaperNextRotateAtMs = System.currentTimeMillis() + intervalMs
            rescueHandler.postDelayed(this, intervalMs)
        }
    }

    private fun syncWallpaperRotateTimer(forceReset: Boolean = false) {
        rescueHandler.removeCallbacks(wallpaperRotateRunnable)
        if (!isActivityResumed || isFinishing || isDestroyed) return
        val sp = SettingsStore.prefs(this)
        val mins = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERROTATEMINUTES, 5).coerceIn(0, 60)
        val autoOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_AUTOROTATEWALLPAPERS, mins > 0)
        val intervalMs = if (autoOn && mins > 0) mins * 60_000L else 0L
        if (intervalMs <= 0L) {
            wallpaperRotateIntervalMs = 0L
            wallpaperNextRotateAtMs = 0L
            return
        }
        val now = System.currentTimeMillis()
        if (forceReset || intervalMs != wallpaperRotateIntervalMs || wallpaperNextRotateAtMs <= 0L) {
            wallpaperRotateIntervalMs = intervalMs
            wallpaperNextRotateAtMs = now + intervalMs
        }
        val delay = (wallpaperNextRotateAtMs - now).coerceAtLeast(350L).coerceAtMost(intervalMs)
        rescueHandler.postDelayed(wallpaperRotateRunnable, delay)
    }

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!homeInitialized || isFinishing || isDestroyed) return
            runOnUiThread {
                try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
            }
        }
    }

    private val LIGHT_CSS_ONLY_KEYS = setOf(
        SettingsStore.KEY_WEATHERBGALPHA,
        SettingsStore.KEY_WEATHERBORDERTHICKNESS,
        SettingsStore.KEY_SSWEATHERBGALPHA,
        SettingsStore.KEY_SSWEATHERBORDERWIDTH,
        SettingsStore.KEY_ADHKARALPHA,
        SettingsStore.KEY_SCREENSAVERADHKARALPHA,
        SettingsStore.KEY_SCREENDIM,
        SettingsStore.KEY_CARDALPHA,
        SettingsStore.KEY_CARDSCALE,
        SettingsStore.KEY_PHOTOCARDSIZE,
        SettingsStore.KEY_CARDGLOW,
        SettingsStore.KEY_CARDLIGHT,
        SettingsStore.KEY_CARDFRAME,
        SettingsStore.KEY_CARDNOBLUR,
        SettingsStore.KEY_CARDFOCUSGLOW,
        SettingsStore.KEY_CARDFEATUREDMODE,
        SettingsStore.KEY_CARDGLASSMODE,
        SettingsStore.KEY_SSCARDGLASSMODE,
        SettingsStore.KEY_WEATHERICONMOTION,
        SettingsStore.KEY_ICONMOTIONCARD,
        SettingsStore.KEY_FONTWEIGHTMODE,
        SettingsStore.KEY_TOPBARALPHA,
        SettingsStore.KEY_TOPBARSCALE,
        SettingsStore.KEY_COMPACTBARALPHA,
        SettingsStore.KEY_COMPACTBARGLASS,
        SettingsStore.KEY_COMPACTBARSTYLE,
        SettingsStore.KEY_COMPACTBARNOBLUR,
        SettingsStore.KEY_COMPACTBARCOLORPULL,
        SettingsStore.KEY_COMPACTBARDIVIDERS,
        SettingsStore.KEY_SHOWTICKERBAR,
        SettingsStore.KEY_TICKERSPEED,
        SettingsStore.KEY_TICKERADAPTIVECOLOR,
        SettingsStore.KEY_TICKERALPHA,
        SettingsStore.KEY_TICKERSCALE,
        SettingsStore.KEY_TICKERNOBLUR,
        SettingsStore.KEY_TICKERCOLORPULL
    )

    private fun buildLightCssVarsJson(sp: SharedPreferences, keys: Set<String>): String {
        val obj = org.json.JSONObject()
        for (k in keys) {
            when (k) {
                SettingsStore.KEY_CARDNOBLUR -> obj.put(k, SettingsStore.getBooleanSafely(sp, k, false))
                SettingsStore.KEY_WEATHERBGALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.62f).toDouble())
                SettingsStore.KEY_WEATHERBORDERTHICKNESS -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.5f).toDouble())
                SettingsStore.KEY_SSWEATHERBGALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.62f).toDouble())
                SettingsStore.KEY_SSWEATHERBORDERWIDTH -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.5f).toDouble())
                SettingsStore.KEY_ADHKARALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.78f).toDouble())
                SettingsStore.KEY_SCREENSAVERADHKARALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.78f).toDouble())
                SettingsStore.KEY_SCREENDIM -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.0f).toDouble())
                SettingsStore.KEY_CARDALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.50f).toDouble())
                SettingsStore.KEY_CARDSCALE -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.0f).toDouble())
                SettingsStore.KEY_PHOTOCARDSIZE -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.0f).toDouble())
                SettingsStore.KEY_CARDGLOW -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.25f).toDouble())
                SettingsStore.KEY_CARDLIGHT -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.35f).toDouble())
                SettingsStore.KEY_CARDFRAME -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.3f).toDouble())
                SettingsStore.KEY_TOPBARALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.78f).toDouble())
                SettingsStore.KEY_TOPBARSCALE -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.0f).toDouble())
                SettingsStore.KEY_COMPACTBARALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.85f).toDouble())
                SettingsStore.KEY_COMPACTBARGLASS -> obj.put(k, SettingsStore.getBooleanSafely(sp, k, false))
                SettingsStore.KEY_COMPACTBARSTYLE -> obj.put(k, SettingsStore.resolveCompactBarStyle(sp))
                SettingsStore.KEY_COMPACTBARNOBLUR -> obj.put(k, SettingsStore.getBooleanSafely(sp, k, false))
                SettingsStore.KEY_COMPACTBARCOLORPULL -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.0f).toDouble())
                SettingsStore.KEY_COMPACTBARDIVIDERS -> obj.put(k, SettingsStore.getBooleanSafely(sp, k, true))
                SettingsStore.KEY_SHOWTICKERBAR -> obj.put(k, SettingsStore.getBooleanSafely(sp, k, true))
                SettingsStore.KEY_TICKERSPEED -> obj.put(k, SettingsStore.getIntSafely(sp, k, 45))
                SettingsStore.KEY_TICKERADAPTIVECOLOR -> obj.put(k, SettingsStore.getBooleanSafely(sp, k, true))
                SettingsStore.KEY_TICKERALPHA -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.0f).toDouble())
                SettingsStore.KEY_TICKERSCALE -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 1.0f).toDouble())
                SettingsStore.KEY_TICKERNOBLUR -> obj.put(k, SettingsStore.getBooleanSafely(sp, k, false))
                SettingsStore.KEY_TICKERCOLORPULL -> obj.put(k, SettingsStore.getFloatSafely(sp, k, 0.0f).toDouble())
            }
        }
        return obj.toString()
    }

    private fun applyLightCssVarsNow(keys: Set<String>) {
        if (keys.isEmpty()) return
        val sp = SettingsStore.prefs(this)
        try {
            val dimAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENDIM, 0.0f).coerceIn(0f, 0.78f)
            dimOverlay?.setBackgroundColor(Color.argb((dimAlpha * 255f).toInt(), 0, 0, 0))
            clockWidget?.applySettings()
            centerCard?.applySettings()
            nativeHome?.applySettings()
            updateNativeBottomLayout()
            layoutNativeStageAndGhosts()
        } catch (_: Throwable) { }
    }

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!homeInitialized) return
            if (intent?.action == com.wael.tvlauncher.athan.AdhanGuard.ACTION_TIME_SYNCED) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        try { clockWidget?.forceRefreshNow() } catch (_: Throwable) { }
                        try { centerCard?.applySettings() } catch (_: Throwable) { }
                        try { nativeHome?.applySettings() } catch (_: Throwable) { }
                        try {
                            val snap = NativeDataEngine.getCachedSnapshotOrNull()
                            if (snap != null) {
                                nativeHome?.updateCompactRich(NativeDataEngine.buildInfoBarSlotsJson(this@MainActivity, snap, isScreensaver = false))
                            }
                        } catch (_: Throwable) { }
                    }
                }
                return
            }
            if (intent?.action == "com.wael.tvlauncher.ACCENT_CHANGED") {
                val rgb = intent.getStringExtra("rgb").orEmpty().trim()
                val col = intent.getIntExtra("accentColor", 0)
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        if (rgb.isNotBlank()) {
                            applyAccentColor(rgb)
                        } else if (col != 0) {
                            applyAccentColorInt(col)
                        }
                    }
                }
                return
            }
            if (intent?.hasExtra("radioPlaying") == true) {
                if (isActivityResumed) {
                    runOnUiThread { try { updateRadioButton() } catch (_: Throwable) { } }
                }
                return
            }
            if (intent?.getBooleanExtra("homeSetupChanged", false) == true) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        try { updateHomeSetupButtonVisibility() } catch (_: Throwable) { }
                    }
                }
                return
            }
            val rawChangedKeys = intent?.getStringArrayListExtra("changedKeys")
            val isSessionBatch = intent?.getBooleanExtra("isSessionBatch", false) == true
            val homeKeys = rawChangedKeys?.filter { !SettingsStore.isNonHomeKey(it) }?.toSet()
            if (rawChangedKeys != null && rawChangedKeys.isNotEmpty() && homeKeys.isNullOrEmpty()) {
                // Only non-Home keys (Quran/Hadith/Adhkar/Screensaver/Updater) changed: ignore completely!
                lastPrefsStamp = SettingsStore.getLongSafely(SettingsStore.prefs(this@MainActivity), "__last_updated_ms", lastPrefsStamp)
                return
            }
            if (!isActivityResumed) {
                if (homeKeys != null && homeKeys.isNotEmpty()) {
                    val lightKeys = homeKeys.filter { it in LIGHT_CSS_ONLY_KEYS }.toSet()
                    val heavyKeys = homeKeys.filter { it !in LIGHT_CSS_ONLY_KEYS }.toSet()
                    if (lightKeys.isNotEmpty()) {
                        synchronized(pendingLightCssVarsKeys) {
                            pendingLightCssVarsKeys.addAll(lightKeys)
                        }
                        // Applied on resume when native views wake up.
                    }
                    if (heavyKeys.isNotEmpty()) {
                        synchronized(pendingResumeChangedKeys) {
                            pendingResumeChangedKeys.addAll(heavyKeys)
                        }
                        prefsDirtyForResume = true
                    } else if (!pendingBatchFullSync && pendingResumeChangedKeys.isEmpty()) {
                        // Everything in this batch is lightweight CSS/native — zero heavy work left for onResume()!
                        lastPrefsStamp = SettingsStore.getLongSafely(SettingsStore.prefs(this@MainActivity), "__last_updated_ms", lastPrefsStamp)
                        prefsDirtyForResume = false
                    }
                } else {
                    synchronized(pendingResumeChangedKeys) {
                        pendingBatchFullSync = true
                    }
                    prefsDirtyForResume = true
                }
                return
            }
            if (isSessionBatch || (homeKeys != null && homeKeys.isNotEmpty())) {
                prefsDirtyForResume = false
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        applyBatchedPrefsToHome(homeKeys ?: emptySet(), isFullSync = (homeKeys == null || homeKeys.isEmpty()))
                    }
                }
                return
            }
            prefsDirtyForResume = true
            runOnUiThread {
                if (isActivityResumed && !isFinishing) {
                    applyBatchedPrefsToHome(emptySet(), isFullSync = true)
                    prefsDirtyForResume = false
                }
            }
        }
    }

    private fun keysToJsonArrayString(keys: Set<String>): String {
        val arr = JSONArray()
        for (k in keys) arr.put(k)
        return arr.toString()
    }

    private fun computeDockSignature(sp: SharedPreferences): String {
        return buildString {
            append(SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWAPPDOCK, true)).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKORDER, "")).append('|')
            append(SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_DOCK_CONFIGURED, false)).append('|')
            append(SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_DOCKSORTBYUSAGE, true)).append('|')
            append(SettingsStore.resolveDockTileHeightDp(sp, DOCK_TILE_H_DP)).append('|')
            append(SettingsStore.resolveDockSpacingDp(sp, 10f)).append('|')
            append(SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f).coerceIn(1.0f, 1.35f)).append('|')
            append(readDockGlowDp(sp)).append('|')
            append(SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKGLOWINTENSITY, 0.72f)).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORMODE, "white")).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORHEX, "#38bdf8")).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWSTYLE, "shine")).append('|')
            append(SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBORDERWIDTH, 2.2f)).append('|')
            append(SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBGALPHA, 0.0f)).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")).append('|')
            append(SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25)).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_ENABLEDAPPIDS, "")).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_CUSTOMAPPS, "")).append('|')
            append(SettingsStore.getStringSafely(sp, SettingsStore.KEY_EXPAPPHIDDEN, "")).append('|')
            append(accentColor)
        }
    }

    private fun applyBatchedPrefsToHome(keys: Set<String>, isFullSync: Boolean) {
        val sp = SettingsStore.prefs(this)
        lastPrefsStamp = SettingsStore.getLongSafely(sp, "__last_updated_ms", 0L)
        val filteredKeys = keys.filter { !SettingsStore.isNonHomeKey(it) }.toSet()
        val effectiveFull = isFullSync || (keys.isEmpty() && filteredKeys.isEmpty())
        if (!effectiveFull && filteredKeys.isEmpty()) {
            prefsDirtyForResume = false
            return
        }
        val wpChanged = effectiveFull || filteredKeys.contains(SettingsStore.KEY_WALLPAPERIDX) ||
            filteredKeys.contains(SettingsStore.KEY_CUSTOMWALLPAPERS) ||
            filteredKeys.contains(SettingsStore.KEY_WALLPAPERTRANSITION)
        if (wpChanged) {
            refreshWallpaperUnderlay()
        }
        accentColor = SettingsStore.resolveAccentColor(this)

        val lightOnlyKeys = if (effectiveFull) emptySet() else filteredKeys.filter { it in LIGHT_CSS_ONLY_KEYS }.toSet()
        if (lightOnlyKeys.isNotEmpty()) {
            try { applyLightCssVarsNow(lightOnlyKeys) } catch (_: Throwable) { }
        }
        val heavyKeys = if (effectiveFull) emptySet() else filteredKeys.filter { it !in LIGHT_CSS_ONLY_KEYS }.toSet()

        val needsDock = effectiveFull || heavyKeys.any {
            it.startsWith("dock") || it == SettingsStore.KEY_ENABLEDAPPIDS ||
                it == SettingsStore.KEY_CUSTOMAPPS || it == SettingsStore.KEY_SHOWAPPDOCK ||
                it == SettingsStore.KEY_SMARTFAVORITESENABLED || it == SettingsStore.KEY_EXPAPPHIDDEN ||
                it == SettingsStore.KEY_DOCK_CONFIGURED || it == SettingsStore.KEY_THEMECOLORMODE ||
                it == SettingsStore.KEY_CUSTOMCOLORHEX || it == SettingsStore.KEY_WALLPAPERIDX ||
                it == SettingsStore.KEY_COLORPULLDEGREE
        }
        val needsTopBar = effectiveFull || filteredKeys.any {
            it.startsWith("topBar") || it.startsWith("topbar") || it == SettingsStore.KEY_TOOLSPINNEDOPEN ||
                it == SettingsStore.KEY_HIDDENTOPIDS || it == SettingsStore.KEY_SHOWTOPWEATHER ||
                it == SettingsStore.KEY_SHOWWIFIBADGE ||
                it == SettingsStore.KEY_ACTIVE_PROFILE_ID || it == SettingsStore.KEY_FAMILY_PROFILES ||
                it == SettingsStore.KEY_KAHF_DONE_DATE ||
                it == SettingsStore.KEY_THEMECOLORMODE ||
                it == SettingsStore.KEY_CUSTOMCOLORHEX || it == SettingsStore.KEY_WALLPAPERIDX ||
                it == SettingsStore.KEY_COLORPULLDEGREE || it == SettingsStore.KEY_AUTO_UPDATE_CHECK
        }
        val needsCardVis = effectiveFull || heavyKeys.contains(SettingsStore.KEY_SHOWMAINCARD) ||
            heavyKeys.contains(SettingsStore.KEY_ACTIVE_PROFILE_ID) ||
            heavyKeys.contains(SettingsStore.KEY_PHOTOCARDMODEHOME)
        val needsAthan = effectiveFull || heavyKeys.any {
            it.startsWith("adhan") || it.startsWith("prayer") || it == SettingsStore.KEY_CITYID ||
                it == SettingsStore.KEY_LOCATION || it == SettingsStore.KEY_IMSAKIYYAHMODE ||
                it == SettingsStore.KEY_SUHOORREMINDERENABLED || it == SettingsStore.KEY_IMSAKALERTENABLED
        }
        val needsWeather = effectiveFull || heavyKeys.contains(SettingsStore.KEY_CITYID) || heavyKeys.contains(SettingsStore.KEY_LOCATION)

        if (needsTopBar) {
            try { applyTopBarPrefs() } catch (_: Throwable) { }
            try { ColorEngine.applyTopBar(topBar, sp, accentColor) } catch (_: Throwable) { }
            try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
            try { updateHomeSetupButtonVisibility() } catch (_: Throwable) { }
            try { updateProfileButtonLabel() } catch (_: Throwable) { }
            try { updateKahfButtonVisibility() } catch (_: Throwable) { }
        }
        if (needsCardVis) {
            try { applyCenterCardVisibilityFromPrefs() } catch (_: Throwable) { }
        }
        if (needsDock) {
            val nextSig = computeDockSignature(sp)
            if (nextSig != lastDockSignature || dock.childCount == 0) {
                try { buildDock(force = true) } catch (_: Throwable) { }
            }
            try { refreshDockLiveStyles() } catch (_: Throwable) { }
        }
        try {
            val dimAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENDIM, 0.0f).coerceIn(0f, 0.78f)
            dimOverlay?.setBackgroundColor(Color.argb((dimAlpha * 255f).toInt(), 0, 0, 0))
            clockWidget?.setAccentColor(accentColor)
            clockWidget?.applySettings()
            ColorEngine.applyClockTopDivider(clockTopDivider, accentColor)
            centerCard?.setAccentColor(accentColor)
            centerCard?.applySettings()
            rebuildNativeStageOrder()
            nativeHome?.setAccentColor(accentColor)
            nativeHome?.applySettings()
            val needsSlotsData = effectiveFull || filteredKeys.any {
                it == SettingsStore.KEY_COMPACTBARSLOTS ||
                    it == SettingsStore.KEY_SHOWCOMPACTPRAYER ||
                    it == SettingsStore.KEY_SHOWCOMPACTOCCASION ||
                    it == SettingsStore.KEY_SHOWCOMPACTMATCH ||
                    it == SettingsStore.KEY_BIRTHDAYS ||
                    it == SettingsStore.KEY_NOTESTASKS ||
                    it == SettingsStore.KEY_HIJRIOFFSETDAYS ||
                    it.startsWith("ticker") ||
                    it == SettingsStore.KEY_SHOWTICKERBAR ||
                    it == SettingsStore.KEY_FOREXITEMS
            }
            if (needsSlotsData) {
                val snap = NativeDataEngine.getSnapshot(this)
                nativeHome?.updateCompactRich(NativeDataEngine.buildInfoBarSlotsJson(this, snap, isScreensaver = false))
                nativeHome?.updateTickerRich(NativeDataEngine.buildTickerItemsJson(this, snap))
            }
            if (effectiveFull || filteredKeys.any { it.startsWith("notif") || it == SettingsStore.KEY_NOTIFICATIONSENABLED || it == SettingsStore.KEY_NOTESTASKS || it == SettingsStore.KEY_BIRTHDAYS }) {
                smartNotifEngine?.onPrefsChanged()
            }
            if (effectiveFull || filteredKeys.any { it == SettingsStore.KEY_SCREENSAVERENABLED || it == SettingsStore.KEY_SCREENSAVERTIMEOUT }) {
                resetScreensaverIdleTimer()
            }
            updateNativeBottomLayout()
            layoutNativeStageAndGhosts()
        } catch (_: Throwable) { }
        try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
        try { updateHomeSetupButtonVisibility() } catch (_: Throwable) { }
        try { updateRadioButton() } catch (_: Throwable) { }
        if (effectiveFull || filteredKeys.contains(SettingsStore.KEY_WALLPAPERROTATEMINUTES) ||
            filteredKeys.contains(SettingsStore.KEY_AUTOROTATEWALLPAPERS) || filteredKeys.contains(SettingsStore.KEY_WALLPAPERIDX)
        ) {
            syncWallpaperRotateTimer(forceReset = true)
        }
        if (needsAthan || needsWeather) {
            ioExecutor.execute {
                if (needsAthan) {
                    try { AthanScheduler.scheduleAll(this) } catch (_: Throwable) { }
                }
                if (needsWeather) {
                    val now = System.currentTimeMillis()
                    if (now - lastWeatherSyncMs > 15_000L) {
                        lastWeatherSyncMs = now
                        try { NativeDataEngine.syncAllAsync(this, force = true) } catch (_: Throwable) { }
                    }
                }
            }
        }
        prefsDirtyForResume = false
    }

    private fun applyIncrementalPrefsToHome(keys: Set<String>) =
        applyBatchedPrefsToHome(keys, isFullSync = false)

    private fun applyFreshPrefsToHome() =
        applyBatchedPrefsToHome(emptySet(), isFullSync = true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger(this)
        try { SettingsStore.restorePersistentStateIfNeeded(this) } catch (_: Throwable) { }
        try { SettingsStore.ensureAutoRefillBatchAsync(this) } catch (_: Throwable) { }
        val skipOnce = intent?.getBooleanExtra(EXTRA_SKIP_ONBOARDING_ONCE, false) == true
        if (skipOnce) { try { intent?.removeExtra(EXTRA_SKIP_ONBOARDING_ONCE) } catch (_: Throwable) { } }
        val onboardingDonePersisted = onboardingDoneInMemory ||
            try { SettingsStore.hasCompletedSetupBefore(this) } catch (_: Throwable) { false }
        if (!skipOnce && !onboardingDonePersisted) {
            // Never close the HOME activity silently: keep the launcher alive behind the wizard and
            // remember that the user was already greeted so a cold boot can never loop on onboarding.
            try {
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_ONBOARDING_SKIPPED to true), broadcast = false, persist = false)
            } catch (_: Throwable) { }
            onboardingDoneInMemory = true
            try { startActivity(Intent(this, OnboardingActivity::class.java)) } catch (_: Throwable) { }
        }
        startHomeUiSafely()
    }

    /** Builds the home UI safely: a failing widget or prefs layer must never kill the HOME activity. */
    private fun startHomeUiSafely() {
        if (homeInitialized) return
        fallbackShown = false
        fallbackRestarting = false
        try { SettingsStore.ensureDefaults(this) } catch (_: Throwable) { }
        onboardingDoneInMemory = true
        try {
            if (!SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_ONBOARDINGDONE, false)) {
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_ONBOARDINGDONE to true), broadcast = false, useApply = false, persist = false)
            }
        } catch (_: Throwable) { }
        try { applyImmersiveFullscreen() } catch (_: Throwable) { }
        // Keep the launcher screen awake so the TV does not blank it (black flash on idle).
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.decorView.setBackgroundColor(Color.rgb(14, 20, 34))
            window.decorView.isSoundEffectsEnabled = false
        } catch (_: Throwable) { }
        try {
            initHomeUi()
            fallbackShown = false
        } catch (t: Throwable) {
            lastInitErrorSummary = summarizeThrowable(t)
            try {
                java.io.File(filesDir, "crash_last.txt").writeText("initHomeUi\n" + android.util.Log.getStackTraceString(t))
            } catch (_: Throwable) { }
            try { showHomeFallbackView() } catch (_: Throwable) { }
        }
    }

    private fun summarizeThrowable(t: Throwable): String {
        val name = t.javaClass.simpleName ?: "Error"
        val msg = (t.message ?: "").trim().lineSequence().firstOrNull().orEmpty().take(150)
        return if (msg.isEmpty()) name else "$name: $msg"
    }

    /** Minimal usable screen shown only if initHomeUi() failed. OK/BACK always restart the launcher cleanly. */
    private fun showHomeFallbackView() {
        homeInitialized = false
        fallbackShown = true
        try { CompactAppMenu.dismiss(this, invokeDismissCallback = false) } catch (_: Throwable) { }
        val fallback = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.rgb(10, 14, 24), Color.rgb(22, 32, 54))
            )
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { restartLauncherCleanly() }
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(28), dp(28), dp(28), dp(28))
        }
        col.addView(TextView(this).apply {
            text = "واحة التطبيقات"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        col.addView(TextView(this).apply {
            text = "تعذّر تحميل الشاشة الرئيسية — اضغط OK لإعادة المحاولة"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
        })
        col.addView(TextView(this).apply {
            text = lastInitErrorSummary.ifBlank { "خطأ غير معروف" }
            textSize = 12.5f
            setTextColor(Color.rgb(252, 165, 165))
            gravity = Gravity.CENTER
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(12), dp(6), dp(12), dp(6))
        })
        val retry = TextView(this).apply {
            text = "إعادة المحاولة (OK)"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(31, 22, 0))
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(251, 191, 36), Color.rgb(217, 119, 6))
            ).apply {
                cornerRadius = dpF(18f)
                setStroke(dp(2), Color.WHITE)
            }
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { restartLauncherCleanly() }
        }
        col.addView(retry, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
        col.addView(TextView(this).apply {
            text = "OK أو BACK لإعادة تشغيل الرئيسية"
            textSize = 12.5f
            setTextColor(Color.rgb(186, 230, 253))
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        fallback.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        try { setContentView(fallback) } catch (_: Throwable) { }
        try { retry.requestFocus() } catch (_: Throwable) { }
        fallback.post { try { retry.requestFocus() } catch (_: Throwable) { } }
    }

    /** Restarts MainActivity cleanly with a fresh UI build. Safe to call repeatedly. */
    private fun restartLauncherCleanly() {
        if (fallbackRestarting) return
        fallbackRestarting = true
        try { CompactAppMenu.dismiss(this, invokeDismissCallback = false) } catch (_: Throwable) { }
        fallbackShown = false
        homeInitialized = false
        var started = false
        try {
            val i = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_SKIP_ONBOARDING_ONCE, true)
            }
            startActivity(i)
            started = true
        } catch (_: Throwable) { }
        fallbackRestarting = false
        if (!started) {
            try { startHomeUiSafely() } catch (_: Throwable) { }
        }
    }

    /** While the fallback screen is shown, every key is handled here so OK/BACK can never be swallowed. */
    private fun handleFallbackKey(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER,
                KeyEvent.KEYCODE_BACK,
                KeyEvent.KEYCODE_ESCAPE -> restartLauncherCleanly()
            }
        }
        return true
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
        try { com.wael.tvlauncher.athan.TimeSyncMonitor.start(this) } catch (_: Throwable) { }

        // Keep radio state consistent with real running service.
        val prefs = SettingsStore.prefs(this)
        lastPrefsStamp = SettingsStore.getLongSafely(prefs, "__last_updated_ms", 0L)
        accentColor = SettingsStore.resolveAccentColor(this)
        if (!RadioService.isPlaying && SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_RADIOPLAYING, false)) {
            prefs.edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, false).apply()
        }

        // Defer background scheduling & weather network sync off frame 0 for instant startup.
        rescueHandler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            ioExecutor.execute {
                try { AthanScheduler.scheduleAll(this) } catch (_: Throwable) { }
                try { LiveDataSyncService.schedule(this) } catch (_: Throwable) { }
                lastWeatherSyncMs = System.currentTimeMillis()
                try { LiveDataSyncService.syncWeather(this) } catch (_: Throwable) { }
            }
        }, 1800L)

        val rootLayout = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            isSoundEffectsEnabled = false
            // Soft dark gradient behind the transparent WebView until its first frame paints.
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.rgb(10, 14, 24), Color.rgb(22, 32, 54))
            )
        }
        root = rootLayout

        // Native wallpaper underlay sits immediately behind content; paint cached/default at 0ms then verify active wallpaper off Main Thread!
        lastAppliedWallpaperKey = SettingsStore.getActiveWallpaperCacheKey(this)
        val wpView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.VISIBLE
            alpha = 1.0f
            isFocusable = false
            isClickable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            val instantBmp = try { SettingsStore.getCachedWallpaperBitmapOrNull() } catch (_: Throwable) { null }
            if (instantBmp != null) {
                setImageBitmap(instantBmp)
            }
        }
        wallpaperUnderlay = wpView
        rootLayout.addView(
            wpView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        // Optional home-screen live wallpaper (off by default). TextureView behind content capsules.
        try {
            val sp = SettingsStore.prefs(this)
            if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_LIVEWP_HOME_ENABLED, false)) {
                val src = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LIVEWP_SOURCE, "fireplace")
                val url = liveWpUrlForSource(src)
                val tv = TextureView(this).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                            startLiveHomeWallpaper(url, st)
                        }
                        override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) { }
                        override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                            stopLiveHomeWallpaper()
                            return true
                        }
                        override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) { }
                    }
                }
                liveWpTexture = tv
                rootLayout.addView(tv, 0, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                wpView.alpha = 0f
            }
        } catch (_: Throwable) { }
        ioExecutor.execute {
            try {
                val bmp = SettingsStore.loadWallpaperUnderlayBitmap(this@MainActivity)
                val freshAccent = SettingsStore.resolveAccentColor(this@MainActivity)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (bmp != null) {
                        wpView.setImageBitmap(bmp)
                        wpView.visibility = View.VISIBLE
                        wpView.alpha = 1.0f
                    }
                    if (freshAccent != accentColor) {
                        accentColor = freshAccent
                        clockWidget?.setAccentColor(freshAccent)
                        ColorEngine.applyClockTopDivider(clockTopDivider, freshAccent)
                        centerCard?.setAccentColor(freshAccent)
                        nativeHome?.setAccentColor(freshAccent)
                        nativeHome?.applySettings()
                        try { ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this@MainActivity), freshAccent) } catch (_: Throwable) { }
                    }
                }
            } catch (_: Throwable) { }
        }

        // Subtle 5% cinematic veil gradient above wallpaper (protects typography on bright skies/snow while staying vivid)
        val veilOverlay = View(this).apply {
            isFocusable = false
            isClickable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(28, 0, 0, 0),
                    Color.argb(13, 0, 0, 0),
                    Color.argb(44, 0, 0, 0)
                )
            )
        }
        rootLayout.addView(veilOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Native dimming overlay honoring KEY_SCREENDIM
        val dim = View(this).apply {
            isFocusable = false
            isClickable = false
            val dAlpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENDIM, 0.0f).coerceIn(0f, 0.78f)
            setBackgroundColor(Color.argb((dAlpha * 255f).toInt(), 0, 0, 0))
        }
        dimOverlay = dim
        rootLayout.addView(dim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Native rendering of weather/adhkar/compact-bar/ticker with exact web parity.
        nativeHome = try {
            NativeHomeViews(this) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        try { updateNativeBottomLayout() } catch (_: Throwable) { }
                    }
                }
            }
        } catch (_: Throwable) { null }
        try { nativeHome?.applySettings() } catch (_: Throwable) { }

        // 100% Native Center Stage: Clock (10 styles) + Adhkar on one side, Center Card (15 tabs) on the other.
        val cw = try { NativeClockWidget(this, isScreensaver = false).apply { setAccentColor(accentColor) } } catch (_: Throwable) { null }
        clockWidget = cw
        val cc = try { NativeCenterCardView(this, isScreensaver = false).apply { setAccentColor(accentColor) } } catch (_: Throwable) { null }
        centerCard = cc
        val clockDivider = View(this).apply {
            isFocusable = false
            isClickable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        clockTopDivider = clockDivider
        ColorEngine.applyClockTopDivider(clockDivider, accentColor)
        val cCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            addView(clockDivider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1).coerceAtLeast(1)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                marginStart = dp(28)
                marginEnd = dp(28)
                bottomMargin = dp(10)
            })
            if (cw != null) addView(cw, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            })
        }
        clockColumn = cCol
        val stage = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            // Match exact web CSS .center-stage padding (anchored cleanly below TopBar & above bottom bars+dock)
            setPadding(dp(30), dp(62), dp(30), dp(176))
        }
        centerStage = stage
        rootLayout.addView(stage, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        rebuildNativeStageOrder()
        stage.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, oldR, ob ->
            if (!isReorderingDock && (l != ol || t != ot || r != oldR || b != ob)) {
                layoutNativeStageAndGhosts()
            }
        }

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
        btnApps = glassPill("التطبيقات", R.drawable.ic_pill_apps) {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
        }
        btnSettings = glassPill("الإعدادات", R.drawable.ic_pill_settings) {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, SettingsActivity::class.java).putExtra("accentColor", accentColor))
        }
        btnDeviceSettings = glassPill("إعدادات الجهاز", R.drawable.ic_pill_device) {
            collapseToolsIfUnpinned()
            openDeviceSettingsSafe()
        }
        toolsBtn = glassPill("الأدوات", R.drawable.ic_pill_tools) { toggleTools() }
        btnHomeSetup = glassPill("الشاشة الرئيسية", R.drawable.ic_pill_home) {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, SetupActivity::class.java).putExtra("undo", false))
        }
        btnUpdate = glassPill("تحديث جديد", R.drawable.ic_pill_update) {
            collapseToolsIfUnpinned()
            val info = AppUpdater.getAvailableUpdate(this@MainActivity)
            if (info != null) {
                AppUpdater.showUpdateDialog(this@MainActivity, info, accentColor)
            } else {
                updateUpdateButtonVisibility()
            }
        }.apply { visibility = View.GONE }

        btnApps?.tag = "apps"
        btnSettings?.tag = "settings"
        btnDeviceSettings?.tag = "device"
        toolsBtn?.tag = "tools"
        btnHomeSetup?.tag = "home_setup"
        btnUpdate?.tag = "update_app"

        kahfPill = glassPill("📖 سورة الكهف", 0) {
            collapseToolsIfUnpinned()
            startActivity(
                Intent(this@MainActivity, QuranActivity::class.java)
                    .putExtra("accentColor", accentColor)
                    .putExtra("surahNumber", 18)
                    .putExtra("sura", 18)
            )
        }.apply {
            tag = "kahf_friday"
            visibility = View.GONE
        }

        topBar.addView(btnSettings)
        topBar.addView(btnApps)
        topBar.addView(btnDeviceSettings)
        topBar.addView(toolsBtn)
        topBar.addView(kahfPill)
        topBar.addView(btnHomeSetup)
        topBar.addView(btnUpdate)
        try { updateHomeSetupButtonVisibility() } catch (_: Throwable) { }
        try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
        try { updateKahfButtonVisibility() } catch (_: Throwable) { }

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
        toolsInline.addView(glassPill("المصحف", R.drawable.ic_pill_quran) {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, QuranActivity::class.java).putExtra("accentColor", accentColor))
        }.apply { tag = "mushaf" })
        toolsInline.addView(glassPill("الحديث", R.drawable.ic_pill_hadith) {
            collapseToolsIfUnpinned()
            startActivity(Intent(this@MainActivity, HadithActivity::class.java).putExtra("accentColor", accentColor))
        }.apply { tag = "hadith" })
        val rp = glassPill("الإذاعة", R.drawable.ic_pill_radio) { toggleRadioQuick() }.apply { tag = "radio" }
        radioPill = rp
        toolsInline.addView(rp)
        val wp = glassPill("غير متصل", R.drawable.ic_pill_wifi) {
            collapseToolsIfUnpinned()
            openWifiSettingsSafe()
        }.apply { tag = "wifi" }
        wifiPill = wp
        toolsInline.addView(wp)
        topBar.addView(toolsInline)

        // Gradual sleep dimming layer & pure-black Screen Off overlay (any key wakes).
        val sDim = View(this).apply {
            isFocusable = false
            isClickable = false
            setBackgroundColor(Color.BLACK)
            alpha = 0f
            visibility = View.GONE
        }
        sleepDimOverlay = sDim
        val sOff = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { wakeScreenOff() }
            addView(
                TextView(this@MainActivity).apply {
                    text = "اضغط أي زر بالريموت لإعادة تشغيل الشاشة"
                    textSize = 12f
                    setTextColor(Color.argb(55, 255, 255, 255))
                    gravity = Gravity.CENTER
                },
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    bottomMargin = dp(24)
                }
            )
        }
        screenOffOverlay = sOff

        rootLayout.addView(
            topBar,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START
            }
        )
        rootLayout.addView(sDim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        rootLayout.addView(sOff, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Native Dock inside a horizontal scroller so every tile is reachable at both edges.
        // Custom drawing order guarantees the focused/scaled tile always renders ABOVE BOTH left and right neighbors.
        dock = object : LinearLayout(this) {
            init {
                try {
                    val m = android.view.View::class.java.getDeclaredMethod("setChildrenDrawingOrderEnabled", Boolean::class.javaPrimitiveType)
                    m.isAccessible = true
                    m.invoke(this, true)
                } catch (_: Throwable) { }
            }
            override fun getChildDrawingOrder(childCount: Int, i: Int): Int {
                val fIdx = indexOfChild(focusedChild)
                if (fIdx < 0 || fIdx >= childCount) return i
                return when {
                    i == childCount - 1 -> fIdx
                    i >= fIdx -> i + 1
                    else -> i
                }
            }
        }.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
            isSoundEffectsEnabled = false
            setPadding(dp(24), dp(14), dp(24), dp(0))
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
        dockScroller.id = View.generateViewId()
        dockScroll = dockScroller
        dockBottomMarginPx = dp(116)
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
                centerCard?.setFocusedVisual(hasFocus)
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
                nativeHome?.setAdhkarFocused(hasFocus)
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
                v.background = null
                nativeHome?.setWeatherFocused(hasFocus)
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

        // Native views (visual layer) rendered ABOVE the WebView (elevation 24dp).
        // Transparent focus ghosts sit strictly above at 26dp so remote focus & clicks stay intact.
        val nh = nativeHome
        if (nh != null) {
            val initTickerH = nh.getTickerBarHeightPx()
            val initCompactH = nh.getCompactBarHeightPx()
            val initCompactBottom = if (initTickerH > 0) initTickerH else 0
            // Reserve full cold-start height BEFORE first frame so Dock app names never slide under info bar!
            dockBottomMarginPx = initTickerH + initCompactH + dp(4)
            (dockScroll?.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                lp.bottomMargin = dockBottomMarginPx
                dockScroll?.layoutParams = lp
            }

            rootLayout.addView(nh.weatherView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = dp(14)
                topMargin = dp(10)
            })
            // Adhkar capsule mounts cleanly right inside clockColumn below the native clock with a protected minimum height.
            (nh.adhkarView.parent as? ViewGroup)?.removeView(nh.adhkarView)
            nh.adhkarView.minimumHeight = dp(52)
            clockColumn?.addView(nh.adhkarView, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(14)
            })
            nh.compactBar.id = View.generateViewId()
            nh.tickerBar.id = View.generateViewId()
            rootLayout.addView(nh.compactBar, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = initCompactBottom
            })
            rootLayout.addView(nh.tickerBar, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                if (initTickerH > 0) initTickerH else dp(42)
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = 0
            })
            // Live layout listeners re-anchor Dock immediately whenever compactBar/tickerBar finish measuring
            val reanchorListener = View.OnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
                if (isReorderingDock) return@OnLayoutChangeListener
                if (kotlin.math.abs((bottom - top) - (oldBottom - oldTop)) > 1) {
                    rootLayout.post {
                        if (!isFinishing && !isDestroyed && !isReorderingDock) {
                            updateNativeBottomLayout()
                        }
                    }
                }
            }
            nh.compactBar.addOnLayoutChangeListener(reanchorListener)
            nh.tickerBar.addOnLayoutChangeListener(reanchorListener)
            dockScroll?.addOnLayoutChangeListener(reanchorListener)
            val stageCeilingListener = View.OnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
                if (isReorderingDock) return@OnLayoutChangeListener
                if (kotlin.math.abs((bottom - top) - (oldBottom - oldTop)) > 1 ||
                    kotlin.math.abs(top - oldTop) > 1 ||
                    kotlin.math.abs(bottom - oldBottom) > 1
                ) {
                    rootLayout.post {
                        if (!isFinishing && !isDestroyed && !isReorderingDock) {
                            layoutNativeStageAndGhosts()
                        }
                    }
                }
            }
            nh.weatherView.addOnLayoutChangeListener(stageCeilingListener)
            cCol.addOnLayoutChangeListener(stageCeilingListener)

            val nativeZ = dpF(24f)
            val ghostZ = dpF(26f)
            // Keep weather/adhkar crisp above WebView; keep bottom bars at 0dp elevation so
            // Info Bar and Ticker sit flush (0dp gap) with ZERO GPU shadow band cost.
            listOf(nh.weatherView, nh.adhkarView).forEach { v ->
                v.elevation = nativeZ
                v.translationZ = nativeZ
                v.bringToFront()
            }
            listOf(nh.compactBar, nh.tickerBar).forEach { v ->
                v.elevation = 0f
                v.translationZ = 0f
                v.bringToFront()
            }
            listOfNotNull(cardGhost, adhkarGhost, weatherGhost).forEach { g ->
                g.elevation = ghostZ
                g.translationZ = ghostZ
                g.bringToFront()
            }
            updateNativeBottomLayout()
        }

        smartNotifEngine = try { SmartNotificationEngine(this, rootLayout) { accentColor } } catch (_: Throwable) { null }
        setContentView(rootLayout)

        if (!receiverRegistered) {
            val filter = IntentFilter("com.wael.tvlauncher.SETTINGS_CHANGED").apply {
                addAction("com.wael.tvlauncher.ACCENT_CHANGED")
                addAction(com.wael.tvlauncher.athan.AdhanGuard.ACTION_TIME_SYNCED)
            }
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

        if (!updateReceiverRegistered) {
            val uFilter = IntentFilter(AppUpdater.ACTION_UPDATE_STATE_CHANGED)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(updateReceiver, uFilter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(updateReceiver, uFilter)
                }
                updateReceiverRegistered = true
            } catch (_: Throwable) {
            }
        }

        // Frame 0 non-blocking startup: paint cached overlay immediately, hydrate full JSON snapshot OFF Main Thread!
        try { NativeDataEngine.getCachedSnapshotOrNull()?.let { applyLiveSnapshot(it) } } catch (_: Throwable) { }
        try { NativeDataEngine.addListener(this) } catch (_: Throwable) { }
        ioExecutor.execute {
            try {
                val snap = NativeDataEngine.getSnapshot(this@MainActivity)
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) applyLiveSnapshot(snap)
                }
            } catch (_: Throwable) { }
        }
        rescueHandler.removeCallbacks(adhkarRotateRunnable)
        rescueHandler.postDelayed(adhkarRotateRunnable, 22_000L)
        cardRectReady = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWMAINCARD, true)
        adhkarRectReady = true
        weatherRectReady = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWTOPWEATHER, true)

        try { applyTopBarPrefs() } catch (_: Throwable) { }
        try { buildDock() } catch (_: Throwable) { }
        try { ColorEngine.applyTopBar(topBar, prefs, accentColor) } catch (_: Throwable) { }
        try { updateRadioButton() } catch (_: Throwable) { }
        try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
        try { registerWifiStatusMonitor() } catch (_: Throwable) { }
        try { updateWifiStatusIndicator() } catch (_: Throwable) { }
        try { updateFocusChains() } catch (_: Throwable) { }
        rootLayout.post { layoutNativeStageAndGhosts() }
        // Check for updates politely in background after startup settles (never contend with frame 0).
        rescueHandler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            AppUpdater.checkIfDue(this, force = false) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
                    }
                }
            }
        }, 3500L)

        // Initial focus on first visible top-bar pill.
        topBar.post { firstTopPill()?.requestFocus() }
    }

    private fun rebuildNativeStageOrder() {
        val stage = centerStage ?: return
        val cw = clockColumn ?: return
        val cc = centerCard ?: return
        val swapped = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_SWAPCENTERSTAGE, false)
        stage.removeAllViews()
        (cc.parent as? ViewGroup)?.removeView(cc)
        (cw.parent as? ViewGroup)?.removeView(cw)
        // Match exact web CSS .center-stage grid ratio: 1.15fr (card) : 0.85fr (clock + adhkar).
        // Home Adhkar capsule stays completely untouched inside clockColumn!
        val clockLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f).apply {
            gravity = Gravity.CENTER_VERTICAL
            marginStart = dp(10)
            marginEnd = dp(10)
        }
        val cardLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f).apply {
            gravity = Gravity.CENTER_VERTICAL
            marginStart = dp(10)
            marginEnd = dp(10)
        }
        if (swapped) {
            stage.addView(cw, clockLp)
            stage.addView(cc, cardLp)
        } else {
            stage.addView(cc, cardLp)
            stage.addView(cw, clockLp)
        }
        stage.post { layoutNativeStageAndGhosts() }
    }

    private fun layoutNativeStageAndGhosts() {
        if (isReorderingDock) return
        val rootLayout = root ?: return
        val locRoot = IntArray(2)
        rootLayout.getLocationInWindow(locRoot)

        // Enforce strict ceiling below BOTH TopBar & Weather Capsule + dynamic bottom reserve above Dock/Bars
        val rootH = rootLayout.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val topBarBottom = if (::topBar.isInitialized && topBar.height > 0) topBar.bottom else dp(56)
        val wv = nativeHome?.weatherView
        val weatherBottom = if (wv != null && wv.visibility == View.VISIBLE && wv.height > 0) wv.bottom else 0
        val topCeiling = maxOf(topBarBottom, weatherBottom)
        val topPad = (topCeiling + dp(14)).coerceAtLeast(dp(76))
        val dockH = dockScroll?.height?.takeIf { it > 0 } ?: dp(96)
        val bottomPad = (lastChromeHeightPx + dockH + dp(12)).coerceAtLeast(dp(168))
        centerStage?.let { stage ->
            if (stage.paddingTop != topPad || stage.paddingBottom != bottomPad) {
                stage.setPadding(dp(30), topPad, dp(30), bottomPad)
            }
        }
        val maxCardH = (rootH - topPad - bottomPad).coerceAtLeast(dp(180))
        centerCard?.setMaxHeightPx(maxCardH)

        // Keep Adhkar capsule at comfortable natural height and physically auto-fit clockWidget inside remaining vertical budget.
        clockColumn?.let { col ->
            if (col.scaleX != 1f || col.scaleY != 1f) {
                col.scaleX = 1f
                col.scaleY = 1f
            }
            val adhkarView = nativeHome?.adhkarView
            val adhkarH = if (adhkarView != null && adhkarView.visibility == View.VISIBLE) {
                val maxW = if (adhkarView.width > 0) adhkarView.width else dp(300)
                adhkarView.measure(
                    View.MeasureSpec.makeMeasureSpec(maxW, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                )
                adhkarView.measuredHeight.coerceAtLeast(dp(54))
            } else {
                0
            }
            val dividerH = if (clockTopDivider?.visibility == View.VISIBLE) dp(12) else 0
            val adhkarGap = if (adhkarH > 0) dp(14) else 0
            val clockBudget = (maxCardH - dividerH - adhkarGap - adhkarH).coerceAtLeast(dp(110))
            clockWidget?.setMaxAvailableHeightPx(clockBudget)
            val minClockTop = topCeiling + dp(12)
            val pushDown = (minClockTop - col.top).coerceAtLeast(0).toFloat()
            if (kotlin.math.abs(col.translationY - pushDown) > 0.5f) {
                col.translationY = pushDown
            }
        }

        fun alignGhostTo(ghost: View?, target: View?) {
            if (ghost == null || target == null || target.visibility != View.VISIBLE || target.width <= 2 || target.height <= 2) return
            val loc = IntArray(2)
            target.getLocationInWindow(loc)
            val l = (loc[0] - locRoot[0]).coerceAtLeast(0)
            val t = (loc[1] - locRoot[1]).coerceAtLeast(0)
            val w = target.width
            val h = target.height
            val lp = ghost.layoutParams as? FrameLayout.LayoutParams
            if (lp == null || lp.leftMargin != l || lp.topMargin != t || lp.width != w || lp.height != h) {
                ghost.layoutParams = FrameLayout.LayoutParams(w, h).apply {
                    gravity = Gravity.TOP or Gravity.LEFT
                    leftMargin = l
                    topMargin = t
                }
                ghost.requestLayout()
            }
        }

        val showCard = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_SHOWMAINCARD, true)
        cardGhost?.visibility = if (showCard) View.VISIBLE else View.GONE
        cardRectReady = showCard
        alignGhostTo(cardGhost, centerCard)

        val showWeather = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_SHOWTOPWEATHER, true)
        nativeHome?.weatherView?.visibility = if (showWeather) View.VISIBLE else View.GONE
        weatherGhost?.visibility = if (showWeather) View.VISIBLE else View.GONE
        weatherRectReady = showWeather
        alignGhostTo(weatherGhost, nativeHome?.weatherView)

        adhkarGhost?.visibility = View.VISIBLE
        adhkarRectReady = true
        alignGhostTo(adhkarGhost, nativeHome?.adhkarView)
        updateFocusChains()
    }

    override fun onDataUpdated(snapshot: NativeDataEngine.LiveSnapshot) {
        runOnUiThread {
            if (!isFinishing && !isDestroyed) applyLiveSnapshot(snapshot)
        }
    }

    private fun applyLiveSnapshot(snap: NativeDataEngine.LiveSnapshot) {
        try {
            centerCard?.updateData(snap)
            nativeHome?.updateWeather(snap.weather.tempText, snap.weather.condition, snap.weather.highLowText, snap.weather.iconKey)
            if (snap.adhkar.isNotEmpty()) {
                val item = snap.adhkar[adhkarIdx % snap.adhkar.size]
                nativeHome?.updateAdhkar(item.title, item.meta)
            }
            nativeHome?.updateCompactRich(NativeDataEngine.buildInfoBarSlotsJson(this, snap, isScreensaver = false))
            nativeHome?.updateTickerRich(NativeDataEngine.buildTickerItemsJson(this, snap))
        } catch (_: Throwable) { }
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
        } else {
            try { startHomeUiSafely() } catch (_: Throwable) { }
        }
    }

    private fun liveWpUrlForSource(source: String): String {
        return when (source) {
            "fireplace" -> "https://videos.pexels.com/video-files/2699388/2699388-hd_1920_1080_30fps.mp4"
            "rain" -> "https://videos.pexels.com/video-files/13446069/13446069-hd_1920_1080_30fps.mp4"
            "waterfall" -> "https://videos.pexels.com/video-files/17039777/17039777-hd_1920_1080_24fps.mp4"
            "ocean" -> "https://videos.pexels.com/video-files/4188836/4188836-uhd_2732_1440_24fps.mp4"
            "forest" -> "https://videos.pexels.com/video-files/13761353/13761353-uhd_2560_1440_30fps.mp4"
            "space" -> "https://images-assets.nasa.gov/video/jsc2015m000270/jsc2015m000270~small.mp4"
            else -> "https://videos.pexels.com/video-files/2699388/2699388-hd_1920_1080_30fps.mp4"
        }
    }

    private fun startLiveHomeWallpaper(url: String, st: android.graphics.SurfaceTexture) {
        try {
            stopLiveHomeWallpaper()
            val surface = android.view.Surface(st)
            val mp = MediaPlayer()
            mp.setSurface(surface)
            mp.setDataSource(url)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.prepareAsync()
            mp.setOnPreparedListener { it.start() }
            liveWpPlayer = mp
        } catch (_: Throwable) { }
    }

    private fun stopLiveHomeWallpaper() {
        try { liveWpPlayer?.stop() } catch (_: Throwable) { }
        try { liveWpPlayer?.release() } catch (_: Throwable) { }
        liveWpPlayer = null
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        com.wael.tvlauncher.setup.HomeButtonService.isMainForeground = true
        try { applyImmersiveFullscreen() } catch (_: Throwable) { }
        try { clockWidget?.startTicking() } catch (_: Throwable) { }
        try { centerCard?.setHostPaused(false) } catch (_: Throwable) { }
        rescueHandler.removeCallbacks(adhkarRotateRunnable)
        rescueHandler.postDelayed(adhkarRotateRunnable, 22_000L)
        try { syncWallpaperRotateTimer() } catch (_: Throwable) { }
        try { nativeHome?.resumeAnimations() } catch (_: Throwable) { }
        try { smartNotifEngine?.start() } catch (_: Throwable) { }
        try { SleepModeManager.attachListener(sleepModeListener) } catch (_: Throwable) { }
        try { resetScreensaverIdleTimer() } catch (_: Throwable) { }
        if (homeInitialized) {
            val replayLightKeys: Set<String>
            synchronized(pendingLightCssVarsKeys) {
                replayLightKeys = LinkedHashSet(pendingLightCssVarsKeys)
                pendingLightCssVarsKeys.clear()
            }
            if (replayLightKeys.isNotEmpty()) {
                // Zero-cost CSS custom property replay right after WebView resumes (covers Chromium paused-paint skipping).
                try { applyLightCssVarsNow(replayLightKeys) } catch (_: Throwable) { }
                // Replay deferred native top-bar updates too (these were intentionally skipped while paused).
                if (replayLightKeys.contains(SettingsStore.KEY_TOPBARALPHA) || replayLightKeys.contains(SettingsStore.KEY_TOPBARSCALE)) {
                    try { applyTopBarPrefs() } catch (_: Throwable) { }
                    try { ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor) } catch (_: Throwable) { }
                    try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
                    try { updateHomeSetupButtonVisibility() } catch (_: Throwable) { }
                }
            }
            val stamp = SettingsStore.getLongSafely(SettingsStore.prefs(this), "__last_updated_ms", 0L)
            val queuedKeys: Set<String>
            val queuedFull: Boolean
            synchronized(pendingResumeChangedKeys) {
                queuedKeys = pendingResumeChangedKeys.filter { !SettingsStore.isNonHomeKey(it) }.toSet()
                queuedFull = pendingBatchFullSync
                pendingResumeChangedKeys.clear()
                pendingBatchFullSync = false
            }
            if (queuedKeys.isNotEmpty() || queuedFull || prefsDirtyForResume || stamp != lastPrefsStamp) {
                prefsDirtyForResume = false
                pendingWebSyncOnResume = false
                applyBatchedPrefsToHome(queuedKeys, isFullSync = queuedFull || (queuedKeys.isEmpty() && stamp != lastPrefsStamp))
            } else if (pendingWebSyncOnResume) {
                pendingWebSyncOnResume = false
                try { clockWidget?.applySettings() } catch (_: Throwable) { }
                try { centerCard?.applySettings() } catch (_: Throwable) { }
            }
            try { AppUpdater.clearIfUpToDate(this) } catch (_: Throwable) { }
            try { updateHomeSetupButtonVisibility() } catch (_: Throwable) { }
            try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
            try { updateProfileButtonLabel() } catch (_: Throwable) { }
            try { updateKahfButtonVisibility() } catch (_: Throwable) { }
            try { updateRadioButton() } catch (_: Throwable) { }
            try { updateWifiStatusIndicator() } catch (_: Throwable) { }
            try {
                AppUpdater.checkIfDue(this) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            try { updateUpdateButtonVisibility() } catch (_: Throwable) { }
                        }
                    }
                }
            } catch (_: Throwable) { }
            try { ensureNativeFocus() } catch (_: Throwable) { }
            rescueHandler.postDelayed({
                if (!isFinishing && !isDestroyed && isActivityResumed) {
                    try { maybeRequestFirstRunPermissions() } catch (_: Throwable) { }
                }
            }, 900L)
        }
    }

    override fun onPause() {
        isActivityResumed = false
        rescueHandler.removeCallbacks(adhkarRotateRunnable)
        rescueHandler.removeCallbacks(wallpaperRotateRunnable)
        com.wael.tvlauncher.setup.HomeButtonService.isMainForeground = false
        CompactAppMenu.dismiss(this, invokeDismissCallback = false)
        stopReusableDockAnimators()
        try { clockWidget?.stopTicking() } catch (_: Throwable) { }
        try { centerCard?.setHostPaused(true) } catch (_: Throwable) { }
        try { nativeHome?.pauseAnimations() } catch (_: Throwable) { }
        try { smartNotifEngine?.pause() } catch (_: Throwable) { }
        rescueHandler.removeCallbacks(screensaverIdleRunnable)
        stopLiveHomeWallpaper()
        super.onPause()
    }

    override fun onStop() {
        com.wael.tvlauncher.setup.HomeButtonService.isMainForeground = false
        try {
            val sp = SettingsStore.prefs(this)
            val bgMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHAN_BACKGROUND_MODE, "launcher_only")
            if (bgMode == "launcher_only" && com.wael.tvlauncher.athan.AdhanAudioService.isPlaying) {
                com.wael.tvlauncher.athan.AdhanAudioService.stop(this)
            }
        } catch (_: Throwable) { }
        super.onStop()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        resetScreensaverIdleTimer()
    }

    private fun resetScreensaverIdleTimer() {
        rescueHandler.removeCallbacks(screensaverIdleRunnable)
        if (!isActivityResumed || isFinishing || isDestroyed) return
        val sp = SettingsStore.prefs(this)
        if (!SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERENABLED, true)) return
        val timeoutMin = if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_LIVEWP_SCREENSAVER_ENABLED, false)) {
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_LIVEWP_SCREENSAVER_MIN, 10).coerceIn(5, 15)
        } else {
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERTIMEOUT, 5).coerceIn(0, 120)
        }
        if (timeoutMin <= 0) return
        rescueHandler.postDelayed(screensaverIdleRunnable, timeoutMin * 60_000L)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            try { centerCard?.setHostPaused(true) } catch (_: Throwable) { }
            NativeResourcePool.trimMemory()
        }
        // Keep dock icon & color caches warm during normal app switches (UI_HIDDEN)
        // so pressing HOME never stalls re-decoding icons; evict only under real pressure.
        if (level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE
        ) {
            try { dominantColorCache.evictAll() } catch (_: Throwable) { }
            try { dockDrawableCache.evictAll() } catch (_: Throwable) { }
            try { dockBannerFlagCache.evictAll() } catch (_: Throwable) { }
            DockIconCache.evictMemory()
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
        if (cur == null || !cur.isAttachedToWindow || cur.visibility != View.VISIBLE || cur === root) {
            val pendingTarget = resolvePendingDockView()
            if (pendingTarget != null) {
                dock.post {
                    val f = currentFocus
                    if (!CompactAppMenu.isShowing(this) && (f == null || f === root || !f.isAttachedToWindow)) {
                        pendingTarget.requestFocus()
                    }
                }
            } else {
                topBar.post {
                    val f = currentFocus
                    if (!CompactAppMenu.isShowing(this) && (f == null || f === root || !f.isAttachedToWindow)) {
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

    private fun glassPill(label: String, iconRes: Int, onClick: () -> Unit): Button {
        val b = Button(this)
        b.id = View.generateViewId()
        ColorEngine.registerPill(b, iconRes, label)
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
            dp(26)
        ).apply { setMargins(dp(2), dp(1), dp(2), dp(1)) }
        ColorEngine.applyPillState(b, resources.displayMetrics.density, alpha, scale, accentColor, circular, focused = false)
        b.setOnFocusChangeListener { v, hasFocus ->
            val curSp = SettingsStore.prefs(this)
            val curAlpha = SettingsStore.getFloatSafely(curSp, SettingsStore.KEY_TOPBARALPHA, 0.78f)
            val curScale = SettingsStore.getFloatSafely(curSp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
            val curCircular = SettingsStore.getBooleanSafely(curSp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
            if (v is Button) {
                ColorEngine.applyPillState(
                    v,
                    resources.displayMetrics.density,
                    curAlpha,
                    curScale,
                    accentColor,
                    curCircular,
                    focused = hasFocus,
                    palette = SettingsStore.resolveAdaptivePalette(this)
                )
                if (v === btnHomeSetup && !hasFocus) {
                    updateHomeSetupButtonVisibility()
                }
            }
            if (hasFocus && ::toolsInline.isInitialized && toolsInline.visibility == View.VISIBLE && v.parent !== toolsInline) {
                val pinned = SettingsStore.getBooleanSafely(curSp, SettingsStore.KEY_TOOLSPINNEDOPEN, false)
                if (!pinned) {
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
        val iconRes = if (playing) R.drawable.ic_pill_radio_stop else R.drawable.ic_pill_radio
        val label = if (playing) "إيقاف الإذاعة" else "الإذاعة"
        ColorEngine.registerPill(b, iconRes, label)
        val sp = SettingsStore.prefs(this)
        val curAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARALPHA, 0.78f)
        val curScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
        val curCircular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
        ColorEngine.applyPillState(b, resources.displayMetrics.density, curAlpha, curScale, accentColor, curCircular, focused = b.hasFocus())
    }

    private fun enterCardTabs() {
        if (cardTabsEntered) return
        cardTabsEntered = true
        centerCard?.setPausedForBrowse(true)
    }

    private fun exitCardTabs() {
        if (!cardTabsEntered) return
        cardTabsEntered = false
        centerCard?.setPausedForBrowse(false)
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
        updateProfileButtonLabel()
        updateKahfButtonVisibility()
        updateWifiStatusIndicator()
        // Apply KEY_TOOLSORDER natively to toolsInline children (mushaf, hadith, radio, sleep, boost, wifi/device).
        val orderRaw = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_TOOLSORDER, "[\"mushaf\",\"hadith\",\"radio\",\"sleep\",\"device\"]")
        val orderIds = try {
            val arr = JSONArray(orderRaw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } catch (_: Throwable) { listOf("mushaf", "hadith", "radio", "sleep", "device") }
        val toolChildren = (0 until toolsInline.childCount).map { toolsInline.getChildAt(it) }
        val orderedChildren = ArrayList<View>(toolChildren.size)
        for (rawId in orderIds) {
            val targetTag = if (rawId == "device") "wifi" else rawId
            val match = toolChildren.firstOrNull { (it.tag as? String) == targetTag }
            if (match != null && match !in orderedChildren) orderedChildren.add(match)
        }
        for (v in toolChildren) {
            if (v !in orderedChildren) orderedChildren.add(v)
        }
        var orderChanged = false
        for (idx in orderedChildren.indices) {
            if (toolsInline.getChildAt(idx) !== orderedChildren[idx]) {
                orderChanged = true
                break
            }
        }
        if (orderChanged) {
            toolsInline.removeAllViews()
            orderedChildren.forEach { toolsInline.addView(it) }
        }
        for (i in 0 until toolsInline.childCount) {
            val child = toolsInline.getChildAt(i)
            val id = child.tag as? String ?: continue
            val isHidden = id in hidden || (id == "wifi" && "device" in hidden)
            child.visibility = if (isHidden) View.GONE else View.VISIBLE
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
        updateUpdateButtonVisibility()
        updateFocusChains()
    }

    /** Shows the «الشاشة الرئيسية» button until this launcher is default HOME or safely configured via Accessibility. */
    private fun updateHomeSetupButtonVisibility() {
        val btn = btnHomeSetup ?: return
        val isDefault = FullSetupState.isDefaultHome(this)
        val undoFlag = try { File(filesDir, "home-intercept-disabled.flag").exists() } catch (_: Throwable) { false }
        val isAcc = FullSetupState.isAccessibilityServiceEnabled(this)
        val switchFile = try { File(filesDir, "home-switch.json") } catch (_: Throwable) { null }
        val switchMode = try {
            if (switchFile != null && switchFile.exists()) {
                JSONObject(switchFile.readText(Charsets.UTF_8)).optString("mode", "")
            } else ""
        } catch (_: Throwable) { "" }

        val isHomeInstalled = when {
            isDefault -> {
                if (!SettingsStore.isHomeSetupCompleted(this)) {
                    SettingsStore.setHomeSetupCompleted(this, true)
                }
                true
            }
            undoFlag -> {
                if (SettingsStore.isHomeSetupCompleted(this)) {
                    SettingsStore.setHomeSetupCompleted(this, false)
                }
                false
            }
            switchMode == "safe-home" -> {
                // Default home was revoked externally after setup; show button again.
                if (SettingsStore.isHomeSetupCompleted(this)) {
                    SettingsStore.setHomeSetupCompleted(this, false)
                }
                false
            }
            switchMode == "safe-accessibility" -> {
                isAcc
            }
            else -> isAcc || SettingsStore.isHomeSetupCompleted(this)
        }

        val want = if (isHomeInstalled) View.GONE else View.VISIBLE
        val changed = btn.visibility != want
        val hadFocus = btn.hasFocus()
        btn.visibility = want
        if (!isHomeInstalled && !hadFocus) {
            val sp = SettingsStore.prefs(this)
            val circular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
            if (!circular) {
                val pal = SettingsStore.resolveAdaptivePalette(this)
                btn.background = GradientDrawable().apply {
                    cornerRadius = dpF(13f)
                    setColor(com.wael.tvlauncher.shared.NativeResourcePool.withAlpha(pal.panel, 0.85f))
                    setStroke(dp(1), com.wael.tvlauncher.shared.NativeResourcePool.withAlpha(pal.accent, 0.72f))
                }
                btn.setTextColor(pal.text)
            }
        }
        if (changed) {
            if (want == View.GONE && hadFocus) {
                topBar.post { firstTopPill()?.requestFocus() }
            }
            if (::topBar.isInitialized) {
                updateFocusChains()
            }
        }
    }

    private fun registerWifiStatusMonitor() {
        if (wifiCallbackRegistered || Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val cb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                object : ConnectivityManager.NetworkCallback(ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO) {
                    override fun onAvailable(network: Network) {
                        runOnUiThread { if (!isFinishing && !isDestroyed) updateWifiStatusIndicator() }
                    }
                    override fun onLost(network: Network) {
                        lastConnectedWifiSsid = null
                        runOnUiThread { if (!isFinishing && !isDestroyed) updateWifiStatusIndicator() }
                    }
                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        try {
                            val info = networkCapabilities.transportInfo as? android.net.wifi.WifiInfo
                            decodeWifiSsid(info?.ssid)?.let { lastConnectedWifiSsid = it }
                        } catch (_: Throwable) { }
                        runOnUiThread { if (!isFinishing && !isDestroyed) updateWifiStatusIndicator() }
                    }
                }
            } else {
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        runOnUiThread { if (!isFinishing && !isDestroyed) updateWifiStatusIndicator() }
                    }
                    override fun onLost(network: Network) {
                        lastConnectedWifiSsid = null
                        runOnUiThread { if (!isFinishing && !isDestroyed) updateWifiStatusIndicator() }
                    }
                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            try {
                                val info = networkCapabilities.transportInfo as? android.net.wifi.WifiInfo
                                decodeWifiSsid(info?.ssid)?.let { lastConnectedWifiSsid = it }
                            } catch (_: Throwable) { }
                        }
                        runOnUiThread { if (!isFinishing && !isDestroyed) updateWifiStatusIndicator() }
                    }
                }
            }
            wifiCallback = cb
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                cm.registerDefaultNetworkCallback(cb)
            } else {
                cm.registerNetworkCallback(NetworkRequest.Builder().build(), cb)
            }
            wifiCallbackRegistered = true
        } catch (_: Throwable) { }
    }

    private fun decodeWifiSsid(raw: String?): String? {
        var s = raw?.trim() ?: return null
        if (s.startsWith("\"") && s.endsWith("\"") && s.length >= 2) s = s.substring(1, s.length - 1).trim()
        if (s.isBlank() || s.equals("<unknown ssid>", true) || s == "0x") return null
        // Android may report non-ASCII SSIDs as hex (e.g. 0x...). Decode UTF-8 when possible.
        val hexCandidate = if (s.startsWith("0x", true)) s.substring(2) else s
        if (hexCandidate.length >= 2 && hexCandidate.length % 2 == 0 &&
            hexCandidate.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } &&
            (s.startsWith("0x", true) || s.length >= 8)
        ) {
            try {
                val bytes = hexCandidate.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                val decoded = String(bytes, Charsets.UTF_8)
                if (decoded.isNotBlank() && !decoded.contains('\u0000')) return decoded
            } catch (_: Throwable) { }
        }
        return s
    }

    private fun resolveConnectedSsid(): String? {
        return try {
            if (!lastConnectedWifiSsid.isNullOrBlank()) return lastConnectedWifiSsid
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val net = cm?.activeNetwork
                val caps = if (net != null) cm?.getNetworkCapabilities(net) else null
                val wifiInfo = caps?.transportInfo as? android.net.wifi.WifiInfo
                val ssid = decodeWifiSsid(wifiInfo?.ssid)
                if (!ssid.isNullOrBlank()) {
                    lastConnectedWifiSsid = ssid
                    return ssid
                }
            }
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return null
            @Suppress("DEPRECATION")
            val wmSsid = decodeWifiSsid(wm.connectionInfo?.ssid)
            if (!wmSsid.isNullOrBlank()) lastConnectedWifiSsid = wmSsid
            wmSsid
        } catch (_: Throwable) {
            null
        }
    }

    private fun updateWifiStatusIndicator() {
        val wp = wifiPill ?: return
        val prefs = SettingsStore.prefs(this)
        var label: String = ""
        var iconRes: Int = 0
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val net = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) cm?.activeNetwork else null
            val caps = if (net != null) cm?.getNetworkCapabilities(net) else null
            val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
            if (hasInternet) {
                iconRes = R.drawable.ic_wifi_strong
                label = when {
                    isEthernet -> "إيثرنت"
                    isWifi -> {
                        val ssid = resolveConnectedSsid()
                        if (!ssid.isNullOrBlank()) "متصل (${ssid.take(16)})" else "متصل"
                    }
                    else -> "متصل بالشبكة"
                }
            } else {
                iconRes = R.drawable.ic_wifi_off
                label = "غير متصل"
            }
        } catch (_: Throwable) {
            iconRes = R.drawable.ic_wifi_off
            label = "غير متصل"
        }
        ColorEngine.registerPill(wp, iconRes, label)
        wp.contentDescription = label
        val alpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_TOPBARALPHA, 0.78f)
        val scale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
        val circular = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
        ColorEngine.applyPillState(wp, resources.displayMetrics.density, alpha, scale, accentColor, circular, focused = wp.hasFocus())
    }

    private fun maybeRequestFirstRunPermissions() {
        val prefs = SettingsStore.prefs(this)
        val onboardingComplete = SettingsStore.hasCompletedSetupBefore(this) ||
            intent?.getBooleanExtra(EXTRA_SKIP_ONBOARDING_ONCE, false) == true
        if (!onboardingComplete) return
        if (wifiLocationPermissionRequested) return
        if (SettingsStore.getBooleanSafely(prefs, "first_run_permissions_requested", false)) return
        val toRequest = mutableListOf<String>()
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            toRequest.add(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            toRequest.add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            toRequest.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        wifiLocationPermissionRequested = true
        try {
            prefs.edit().putBoolean("first_run_permissions_requested", true).apply()
        } catch (_: Throwable) { }
        if (toRequest.isNotEmpty()) {
            try { requestPermissions(toRequest.toTypedArray(), 9101) } catch (_: Throwable) { }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 9101) {
            lastConnectedWifiSsid = null
            try { updateWifiStatusIndicator() } catch (_: Throwable) { }
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                ioExecutor.execute {
                    try { NativeDataEngine.syncAllAsync(this, force = true) } catch (_: Throwable) { }
                }
            }
        }
    }

    private fun updateProfileButtonLabel() {
        // Profile management moved to SettingsActivity to keep the home top bar clean.
        try { clockWidget?.forceRefreshNow() } catch (_: Throwable) { }
    }

    private fun updateKahfButtonVisibility() {
        val btn = kahfPill ?: return
        val show = try { SettingsStore.isFridayKahfWindow(this) } catch (_: Throwable) { false }
        val want = if (show) View.VISIBLE else View.GONE
        val changed = btn.visibility != want
        val hadFocus = btn.hasFocus()
        btn.visibility = want
        if (show) {
            ColorEngine.registerPill(btn, 0, "📖 سورة الكهف")
            if (!hadFocus) {
                btn.background = GradientDrawable().apply {
                    cornerRadius = dpF(13f)
                    setColor(Color.argb(215, 20, 83, 45))
                    setStroke(dp(1), Color.argb(225, 134, 239, 172))
                }
                btn.setTextColor(Color.WHITE)
            }
        }
        if (changed) {
            if (want == View.GONE && hadFocus) topBar.post { firstTopPill()?.requestFocus() }
            if (::topBar.isInitialized) updateFocusChains()
        }
    }

    private fun showFamilyProfilesDialog() {
        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(244, 16, 23, 38))
                setStroke(dp(1), Color.argb(150, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
        }
        fun rebuild() {
            container.removeAllViews()
            val profiles = SettingsStore.getFamilyProfiles(this)
            val activeId = SettingsStore.getActiveProfile(this).id
            container.addView(TextView(this).apply {
                text = "👤 الملفات الشخصية للعائلة"
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(12))
            })
            profiles.forEach { prof ->
                val isAct = prof.id == activeId
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, 0, 0, dp(6))
                }
                val btn = Button(this).apply {
                    text = (if (isAct) "✓  " else "") + "${prof.icon}  ${prof.name}  —  التحية: ${prof.greetingName}"
                    isAllCaps = false
                    isFocusable = true
                    isFocusableInTouchMode = true
                    setTextColor(if (isAct) accentColor else Color.WHITE)
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    val idle = GradientDrawable().apply {
                        cornerRadius = dp(12).toFloat()
                        setColor(if (isAct) Color.argb(110, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)) else Color.argb(145, 30, 41, 59))
                        setStroke(dp(1), if (isAct) accentColor else Color.argb(70, 255, 255, 255))
                    }
                    val foc = GradientDrawable().apply {
                        cornerRadius = dp(12).toFloat()
                        setColor(accentColor)
                        setStroke(dp(2), Color.WHITE)
                    }
                    background = idle
                    setOnFocusChangeListener { v, f ->
                        v.background = if (f) foc else idle
                        setTextColor(if (f) Color.rgb(15, 23, 42) else if (isAct) accentColor else Color.WHITE)
                    }
                    setOnClickListener {
                        SettingsStore.setActiveProfile(this@MainActivity, prof.id)
                        updateProfileButtonLabel()
                        clockWidget?.forceRefreshNow()
                        applyCenterCardVisibilityFromPrefs()
                        buildDock(force = true)
                        dlg.dismiss()
                        Toast.makeText(this@MainActivity, "تم التبديل إلى ${prof.name}", Toast.LENGTH_SHORT).show()
                    }
                }
                row.addView(btn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                if (prof.id != "main") {
                    val del = Button(this).apply {
                        text = "حذف"
                        isAllCaps = false
                        isFocusable = true
                        setTextColor(Color.rgb(252, 165, 165))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(Color.argb(90, 127, 29, 29))
                        }
                        setOnClickListener {
                            SettingsStore.deleteFamilyProfile(this@MainActivity, prof.id)
                            rebuild()
                        }
                    }
                    row.addView(del, LinearLayout.LayoutParams(dp(64), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) })
                }
                container.addView(row)
            }
            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(10), 0, 0)
            }
            val addBtn = Button(this).apply {
                text = "+ إنشاء ملف عائلي جديد"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.9f, accentColor, false)
                setOnClickListener { showCreateProfileDialog { rebuild() } }
            }
            val closeBtn = Button(this).apply {
                text = "إغلاق"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.7f, accentColor, false)
                setOnClickListener { dlg.dismiss() }
            }
            actions.addView(addBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply { marginEnd = dp(8) })
            actions.addView(closeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)))
            container.addView(actions)
        }
        rebuild()
        dlg.setContentView(container)
        dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.56f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    private fun showCreateProfileDialog(onCreated: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(14), dp(20), dp(10))
        }
        val nameInput = android.widget.EditText(this).apply {
            hint = "اسم الملف (مثال: غرفة المعيشة / وائل)"
            setSingleLine(true)
        }
        val greetInput = android.widget.EditText(this).apply {
            hint = "الاسم في التحية الذكية (اختياري)"
            setSingleLine(true)
        }
        box.addView(nameInput)
        box.addView(greetInput)
        android.app.AlertDialog.Builder(this)
            .setTitle("إنشاء ملف شخصي جديد")
            .setView(box)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("حفظ") { _, _ ->
                val name = nameInput.text?.toString()?.trim().orEmpty()
                if (name.isEmpty()) return@setPositiveButton
                val greet = greetInput.text?.toString()?.trim().orEmpty().ifBlank { name }
                val id = "prof_${System.currentTimeMillis()}"
                SettingsStore.saveFamilyProfile(
                    this,
                    SettingsStore.FamilyProfile(
                        id = id,
                        name = name,
                        greetingName = greet,
                        icon = "🏠",
                        dockFavorites = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_DOCKFAVORITES, ""),
                        showMainCard = true
                    )
                )
                onCreated()
            }
            .show()
    }

    private fun showSleepModeDialog() {
        // Delegates to unified SleepModeManager (also controlled from SettingsActivity).
        startActivity(Intent(this, SettingsActivity::class.java).putExtra("section", "appearance").putExtra("accentColor", accentColor))
    }

    private fun stopSleepMode() {
        SleepModeManager.stop(this)
    }

    private fun enterScreenOff() {
        try {
            if (RadioService.isPlaying) {
                startService(Intent(this, RadioService::class.java).setAction("STOP"))
            }
        } catch (_: Throwable) { }
        sleepDimOverlay?.visibility = View.GONE
        screenOffOverlay?.apply {
            visibility = View.VISIBLE
            bringToFront()
            requestFocus()
        }
    }

    private fun wakeScreenOff() {
        val ov = screenOffOverlay ?: return
        if (ov.visibility != View.VISIBLE) return
        ov.visibility = View.GONE
        sleepDimOverlay?.apply {
            alpha = 0f
            visibility = View.GONE
        }
        SleepModeManager.restoreVolumeIfSaved()
        topBar.post { firstTopPill()?.requestFocus() }
    }

    private fun showQuickBoostDialog() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val mi = android.app.ActivityManager.MemoryInfo()
        try { am?.getMemoryInfo(mi) } catch (_: Throwable) { }
        val totalMb = (mi.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availMb = (mi.availMem / (1024L * 1024L)).coerceAtLeast(0L)
        val usedPct = (((totalMb - availMb) * 100L) / totalMb).toInt().coerceIn(0, 100)
        val stat = try { android.os.StatFs(filesDir.absolutePath) } catch (_: Throwable) { null }
        val freeStorageGb = if (stat != null) String.format(Locale.US, "%.1f GB", (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)) else "—"

        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(244, 14, 21, 36))
                setStroke(dp(1), Color.argb(150, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
        }
        root.addView(TextView(this).apply {
            text = "⚡ التحكم السريع وتسريع الجهاز"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        val infoTv = TextView(this).apply {
            text = "استخدام الذاكرة (RAM): $usedPct%   •   المتاح: $availMb MB من $totalMb MB\nالمساحة الحرة للتخزين: $freeStorageGb"
            textSize = 13.5f
            setTextColor(Color.rgb(203, 213, 225))
            setPadding(0, dp(10), 0, dp(14))
        }
        root.addView(infoTv)

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val boostBtn = Button(this).apply {
            text = "تنظيف وتسريع الجهاز الآن"
            isAllCaps = false
            setTextColor(Color.rgb(15, 23, 42))
            background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(accentColor) }
            setOnClickListener {
                try { System.gc() } catch (_: Throwable) { }
                try {
                    val afterMi = android.app.ActivityManager.MemoryInfo()
                    am?.getMemoryInfo(afterMi)
                    val afterAvail = (afterMi.availMem / (1024L * 1024L)).coerceAtLeast(availMb)
                    val freed = (afterAvail - availMb).coerceAtLeast(0L)
                    val afterPct = (((totalMb - afterAvail) * 100L) / totalMb).toInt().coerceIn(0, 100)
                    infoTv.text = "استخدام الذاكرة (RAM): $afterPct%   •   المتاح: $afterAvail MB من $totalMb MB\nالمساحة الحرة للتخزين: $freeStorageGb"
                    Toast.makeText(this@MainActivity, if (freed > 0) "✓ تم تحرير $freed MB وتسريع الأداء" else "✓ الذاكرة محسّنة وتعمل بأفضل سرعة", Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) { }
            }
        }
        val screenOffBtn = Button(this).apply {
            text = "إغلاق الشاشة (Screen Off)"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.85f, accentColor, false)
            setOnClickListener {
                dlg.dismiss()
                enterScreenOff()
            }
        }
        val closeBtn = Button(this).apply {
            text = "إغلاق"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.7f, accentColor, false)
            setOnClickListener { dlg.dismiss() }
        }
        btnRow.addView(boostBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply { marginEnd = dp(8) })
        btnRow.addView(screenOffBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply { marginEnd = dp(8) })
        btnRow.addView(closeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)))
        root.addView(btnRow)
        dlg.setContentView(root)
        dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.56f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    /** Shows the prominent «تحديث جديد» pill automatically when a newer GitHub Release APK exists. */
    private fun updateUpdateButtonVisibility() {
        val btn = btnUpdate ?: return
        val info = AppUpdater.getAvailableUpdate(this)
        val want = if (info != null) View.VISIBLE else View.GONE
        val changed = btn.visibility != want
        val hadFocus = btn.hasFocus()
        btn.visibility = want
        if (info != null) {
            ColorEngine.registerPill(btn, R.drawable.ic_pill_update, "تحديث جديد")
            btn.contentDescription = "تحديث جديد ${info.versionName}"
            val sp = SettingsStore.prefs(this)
            val curScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
            val curCircular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
            ColorEngine.applyPillState(btn, resources.displayMetrics.density, 0.92f, curScale, accentColor, curCircular, focused = hadFocus)
            if (!hadFocus && !curCircular) {
                btn.background = GradientDrawable().apply {
                    cornerRadius = dpF(13f)
                    setColor(Color.argb(215, 16, 185, 129))
                    setStroke(dp(1), Color.argb(235, 167, 243, 208))
                }
                btn.setTextColor(Color.WHITE)
                btn.compoundDrawablesRelative.firstOrNull()?.setTint(Color.WHITE)
            }
        }
        if (changed) {
            if (want == View.GONE && hadFocus) {
                topBar.post { firstTopPill()?.requestFocus() }
            }
            if (::topBar.isInitialized) {
                updateFocusChains()
            }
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
        centerCard?.applySettings()
        if (!showCard) {
            exitCardTabs()
            cardRectReady = false
            cardGhost?.visibility = View.GONE
            if (currentFocus === cardGhost) {
                (adhkarGhost?.takeIf { it.visibility == View.VISIBLE && adhkarRectReady } ?: firstTopPill())?.requestFocus()
            }
        } else {
            cardRectReady = true
            cardGhost?.visibility = View.VISIBLE
            layoutNativeStageAndGhosts()
        }
        updateFocusChains()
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
        val panel = centerCard?.getCurrentTabKey() ?: currentPanel
        val list = centerCard?.getActiveTabListCsv() ?: "prayer,weather,news,standings,matches,sacred,notes"
        openDetail(panel, list)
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
            dock.setPadding(dp(24), dp(14), dp(24), dp(0))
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
            dock.setPadding(dp(20), dp(14), dp(20), dp(0))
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

    private fun applyDockArtworkToView(holder: DockTileHolder, drawable: Drawable?, hasBanner: Boolean) {
        val img = holder.imgView
        img.scaleType = if (hasBanner) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
        val pad = if (hasBanner) 0 else dp(10)
        if (img.paddingLeft != pad || img.paddingTop != pad) {
            img.setPadding(pad, pad, pad, pad)
        }
        img.setImageDrawable(drawable)
        holder.artBound = drawable != null
    }

    private fun updateHolderMetaTags(holder: DockTileHolder) {
        val meta = DockTileStyleMeta(
            holder.cardBox,
            holder.haloView,
            holder.outerFrameView,
            holder.shineView,
            holder.nameView,
            holder.domColor,
            holder.pkg,
            holder.hasBanner
        )
        holder.cardBox.tag = meta
        holder.boxWrap.tag = meta
    }

    private fun dockIconCacheFile(pkg: String): File {
        val dir = File(applicationContext.cacheDir, DOCK_ICON_CACHE_DIR)
        if (!dir.exists()) {
            try { dir.mkdirs() } catch (_: Throwable) { }
        }
        val safe = pkg.replace(dockIconSafeNameRegex, "_")
        return File(dir, "$safe.webp")
    }

    private fun drawableToBoundedBitmap(d: Drawable, maxW: Int, maxH: Int): Bitmap? {
        return try {
            val iw = d.intrinsicWidth
            val ih = d.intrinsicHeight
            val targetW: Int
            val targetH: Int
            if (iw > 0 && ih > 0) {
                val scale = minOf(maxW.toFloat() / iw.toFloat(), maxH.toFloat() / ih.toFloat(), 1f)
                targetW = (iw * scale).toInt().coerceAtLeast(16)
                targetH = (ih * scale).toInt().coerceAtLeast(16)
            } else {
                targetW = maxW
                targetH = maxH
            }
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    private fun saveWebpAtomic(file: File, bmp: Bitmap) {
        try {
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(tmp).use { out ->
                bmp.compress(fmt, 82, out)
                out.flush()
            }
            if (!tmp.renameTo(file)) {
                try {
                    if (file.exists()) file.delete()
                    tmp.renameTo(file)
                } catch (_: Throwable) { }
            }
        } catch (_: Throwable) {
        }
    }

    private fun loadDockTileArtworkAsync(holder: DockTileHolder, pm: PackageManager, ri: ResolveInfo) {
        val pkg = holder.pkg
        DockIconCache.loadAsync(this, pm, ri, accentColor) { entry ->
            val finalDrawable = entry.drawable
            val finalBanner = entry.hasBanner
            val finalColor = entry.domColor
            if (finalDrawable != null) {
                val pair = if (finalBanner) Pair(null, finalDrawable) else Pair(finalDrawable, null)
                dockDrawableCache.put(pkg, pair)
                dockBannerFlagCache.put(pkg, finalBanner)
            }
            dominantColorCache.put(pkg, finalColor)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                val current = dockTileHolders[pkg]
                if (current !== holder) return@runOnUiThread
                current.domColor = finalColor
                current.hasBanner = finalBanner
                updateHolderMetaTags(current)
                applyDockArtworkToView(current, finalDrawable, finalBanner)
                val sp = SettingsStore.prefs(this@MainActivity)
                styleDockTile(
                    current.cardBox,
                    current.haloView,
                    current.outerFrameView,
                    current.shineView,
                    current.nameView,
                    current.domColor,
                    focused = current.tileRoot.hasFocus(),
                    isMoving = (movingDockPkg == pkg),
                    glowDp = readDockGlowDp(sp),
                    dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"),
                    dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100),
                    hasBanner = current.hasBanner
                )
            }
        }
    }

    private fun updateHolderLayoutSize(holder: DockTileHolder, tileW: Int, tileH: Int, glowPad: Int, gap: Int) {
        if (holder.lastW == tileW && holder.lastH == tileH && holder.lastGlowPad == glowPad && holder.lastGap == gap) {
            return
        }
        holder.lastW = tileW
        holder.lastH = tileH
        holder.lastGlowPad = glowPad
        holder.lastGap = gap
        holder.tileRoot.setPadding(glowPad, 0, glowPad, 0)
        holder.tileRoot.layoutParams = LinearLayout.LayoutParams(
            tileW + glowPad * 2,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = gap - glowPad * 2
        }
        holder.boxWrap.layoutParams = LinearLayout.LayoutParams(tileW, tileH)
        holder.haloView.layoutParams = FrameLayout.LayoutParams(tileW + glowPad * 2, tileH + glowPad * 2, Gravity.CENTER)
        holder.outerFrameView.layoutParams = FrameLayout.LayoutParams(tileW + dp(4), tileH + dp(4), Gravity.CENTER)
        holder.cardBox.layoutParams = FrameLayout.LayoutParams(tileW, tileH, Gravity.CENTER)
        holder.shineView.layoutParams = FrameLayout.LayoutParams(
            (tileW * 0.48f).toInt().coerceAtLeast(dp(36)),
            (tileH * 2.1f).toInt(),
            Gravity.CENTER_VERTICAL or Gravity.LEFT
        )
    }

    private fun createDockTileHolder(
        ri: ResolveInfo,
        pkg: String,
        label: String,
        pm: PackageManager,
        tileW: Int,
        tileH: Int,
        glowPad: Int,
        gap: Int
    ): DockTileHolder {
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
                marginEnd = gap - glowPad * 2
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

        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            val pad = dp(10)
            setPadding(pad, pad, pad, pad)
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
            layoutParams = FrameLayout.LayoutParams(
                (tileW * 0.48f).toInt().coerceAtLeast(dp(36)),
                (tileH * 2.1f).toInt(),
                Gravity.CENTER_VERTICAL or Gravity.LEFT
            )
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

        val holder = DockTileHolder(
            pkg = pkg,
            tileRoot = tileRoot,
            boxWrap = boxWrap,
            haloView = haloView,
            outerFrameView = outerFrameView,
            cardBox = cardBox,
            imgView = img,
            shineView = shineView,
            nameView = nameView,
            domColor = accentColor,
            hasBanner = false,
            resolveInfo = ri,
            lastW = tileW,
            lastH = tileH,
            lastGlowPad = glowPad,
            lastGap = gap,
            labelText = label,
            artBound = false
        )
        updateHolderMetaTags(holder)

        tileRoot.setOnFocusChangeListener { v, hasFocus ->
            val sp = SettingsStore.prefs(this@MainActivity)
            val liveGlowDp = readDockGlowDp(sp)
            val liveFocusScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f).coerceIn(1.0f, 1.35f)
            val liveShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
            val liveRound = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
            if (hasFocus) {
                collapseToolsIfUnpinned()
                scrollDockToTile(v)
            }
            v.translationZ = if (hasFocus) dpF(18f) else 0f
            v.elevation = if (hasFocus) dpF(6f) else 0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                v.outlineSpotShadowColor = Color.TRANSPARENT
                v.outlineAmbientShadowColor = Color.TRANSPARENT
            }
            dock.invalidate()
            styleDockTile(holder.cardBox, holder.haloView, holder.outerFrameView, holder.shineView, holder.nameView, holder.domColor, hasFocus, isMoving = (movingDockPkg == pkg), glowDp = liveGlowDp, dockShape = liveShape, dockRoundness = liveRound, hasBanner = holder.hasBanner)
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
                styleDockTile(holder.cardBox, holder.haloView, holder.outerFrameView, holder.shineView, holder.nameView, holder.domColor, tileRoot.hasFocus(), isMoving = false, glowDp = readDockGlowDp(sp), dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"), dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25), hasBanner = holder.hasBanner)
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
            showDockMenu(holder.resolveInfo, tileRoot)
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
                        styleDockTile(holder.cardBox, holder.haloView, holder.outerFrameView, holder.shineView, holder.nameView, holder.domColor, tileRoot.hasFocus(), isMoving = false, glowDp = readDockGlowDp(sp), dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"), dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25), hasBanner = holder.hasBanner)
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

        return holder
    }

    private fun buildDock(force: Boolean = false) {
        val prefs = SettingsStore.prefs(this)
        val dockSig = computeDockSignature(prefs)
        val showDock = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWAPPDOCK, true)
        if (!force && dockSig == lastDockSignature && pendingDockFocusPkg == null && movingDockPkg == null) {
            if (!showDock || dock.childCount > 0) {
                return
            }
        }
        lastDockSignature = dockSig

        val currentDockTag = (currentFocus?.tag as? String)
        val desiredFocusPkg = pendingDockFocusPkg ?: currentDockTag
        val desiredFocusIdx = pendingDockFocusIdx

        dockApps.clear()

        dock.visibility = if (showDock) View.VISIBLE else View.GONE
        if (!showDock) {
            stopReusableDockAnimators()
            pendingDockFocusPkg = null
            pendingDockFocusIdx = -1
            updateFocusChains()
            return
        }

        val pm = packageManager
        val list = queryLaunchableApps(pm)
        val self = packageName
        val filteredList = list.filter { it.activityInfo?.packageName != self }

        val dockConfigured = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_DOCK_CONFIGURED, false)
        val orderStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKORDER, "")
        val order = orderStr.split(",").map { it.trim().removePrefix("device:") }.filter { it.isNotBlank() }
        val chosen = mutableListOf<ResolveInfo>()
        if (order.isNotEmpty()) {
            for (pkg in order) {
                val ri = filteredList.firstOrNull { it.activityInfo.packageName == pkg }
                if (ri != null && chosen.none { it.activityInfo.packageName == pkg }) chosen.add(ri)
            }
        }
        // Only auto-fill up to 8 installed apps before the user has customized the dock;
        // once customized (add/remove/reorder), strictly respect the user's explicit list.
        if (!dockConfigured && order.isEmpty()) {
            for (ri in filteredList) {
                if (chosen.size >= 8) break
                val pkg = ri.activityInfo.packageName
                if (chosen.none { it.activityInfo.packageName == pkg }) chosen.add(ri)
            }
        }

        val sortByUsage = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_DOCKSORTBYUSAGE, true)
        if (sortByUsage && !dockConfigured && movingDockPkg == null) {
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

        val tileHDp = SettingsStore.resolveDockTileHeightDp(prefs, DOCK_TILE_H_DP)
        val dockGlowDp = readDockGlowDp(prefs)
        val dockShape = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DOCKSHAPE, "rounded")
        val dockRoundness = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
        val tileH = dp(tileHDp.toInt())
        val tileW = if (dockShape == "circle") tileH else dp((tileHDp * (DOCK_TILE_W_DP / DOCK_TILE_H_DP)).toInt())
        val glowPad = dp(DOCK_GLOW_PAD_DP.toInt())
        val gap = dp(SettingsStore.resolveDockSpacingDp(prefs, 10f).toInt())

        // Trick 1: Diff against existing holders — only remove tiles no longer in the dock.
        val desiredPkgs = dockApps.map { it.activityInfo.packageName }.toSet()
        val removedPkgs = dockTileHolders.keys.filter { it !in desiredPkgs }
        for (stalePkg in removedPkgs) {
            val staleHolder = dockTileHolders.remove(stalePkg) ?: continue
            cancelDockPulse(staleHolder.tileRoot)
            (staleHolder.tileRoot.parent as? ViewGroup)?.removeView(staleHolder.tileRoot)
        }

        for ((index, ri) in dockApps.withIndex()) {
            val pkg = ri.activityInfo.packageName
            val customName = prefs.getString("dockName_$pkg", null)
            val existing = dockTileHolders[pkg]
            val label = customName
                ?: (existing?.takeIf { !it.labelText.isNullOrBlank() }?.labelText)
                ?: try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }

            val holder = if (existing != null) {
                existing.resolveInfo = ri
                if (existing.labelText != label) {
                    existing.labelText = label
                    existing.nameView.text = label
                    existing.tileRoot.contentDescription = label
                }
                updateHolderLayoutSize(existing, tileW, tileH, glowPad, gap)
                existing
            } else {
                val created = createDockTileHolder(ri, pkg, label, pm, tileW, tileH, glowPad, gap)
                dockTileHolders[pkg] = created
                created
            }

            // Reorder child in place only when its index actually changed.
            val currentAtIdx = if (index < dock.childCount) dock.getChildAt(index) else null
            if (currentAtIdx !== holder.tileRoot) {
                (holder.tileRoot.parent as? ViewGroup)?.removeView(holder.tileRoot)
                dock.addView(holder.tileRoot, index.coerceAtMost(dock.childCount))
            }

            // Tier 1: Fast memory cache hit (0ms UI thread).
            val cachedDraw = dockDrawableCache.get(pkg)
            val cachedColor = dominantColorCache.get(pkg)
            if (cachedDraw != null && cachedColor != null) {
                val iconDrawable = cachedDraw.first
                val bannerDrawable = cachedDraw.second
                val hasBanner = dockBannerFlagCache.get(pkg) ?: (bannerDrawable != null && bannerDrawable !== iconDrawable)
                val displayDrawable = if (hasBanner) bannerDrawable else iconDrawable
                holder.domColor = cachedColor
                holder.hasBanner = hasBanner
                updateHolderMetaTags(holder)
                if (!holder.artBound || holder.imgView.drawable !== displayDrawable) {
                    applyDockArtworkToView(holder, displayDrawable, hasBanner)
                }
            } else if (!holder.artBound) {
                // Tier 2/3: Offload disk WebP / PackageManager decode + dominant color off UI thread.
                loadDockTileArtworkAsync(holder, pm, ri)
            }

            styleDockTile(
                holder.cardBox,
                holder.haloView,
                holder.outerFrameView,
                holder.shineView,
                holder.nameView,
                holder.domColor,
                focused = holder.tileRoot.hasFocus(),
                isMoving = (movingDockPkg == pkg),
                glowDp = dockGlowDp,
                dockShape = dockShape,
                dockRoundness = dockRoundness,
                hasBanner = holder.hasBanner
            )
        }

        updateFocusChains()
        dockScroll?.post { pushHomeBottomReserve() }
        // Silently pre-warm WebP cache for all other installed apps so AppsGridActivity opens instantly.
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastPrewarmedAtMs > 5L * 60L * 1000L) {
            lastPrewarmedAtMs = nowMs
            DockIconCache.prewarmAsync(this, pm, list, accentColor)
        }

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
            if (!tv.hasFocus()) tv.requestFocus()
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
        val focusScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f).coerceIn(1.0f, 1.35f)
        val shape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
        val round = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
        val tileHDp = SettingsStore.resolveDockTileHeightDp(sp, DOCK_TILE_H_DP)
        val tileH = dp(tileHDp.toInt())
        val tileW = if (shape == "circle") tileH else dp((tileHDp * (DOCK_TILE_W_DP / DOCK_TILE_H_DP)).toInt())
        val glowPad = dp(DOCK_GLOW_PAD_DP.toInt())
        val gap = dp(SettingsStore.resolveDockSpacingDp(sp, 10f).toInt())
        dock.clipChildren = false
        dock.clipToPadding = false
        dockScroll?.let {
            it.clipChildren = false
            it.clipToPadding = false
        }
        for (i in 0 until dock.childCount) {
            val tile = dock.getChildAt(i) as? ViewGroup ?: continue
            val wrap = tile.getChildAt(0) as? ViewGroup ?: continue
            val meta = wrap.tag as? DockTileStyleMeta ?: continue
            val holder = dockTileHolders[meta.pkg]
            if (holder != null) {
                updateHolderLayoutSize(holder, tileW, tileH, glowPad, if (i < dock.childCount - 1) gap else glowPad * 2)
            }
            val focused = tile.hasFocus()
            styleDockTile(meta.cardBox, meta.haloView, meta.outerFrameView, meta.shineView, meta.nameView, meta.domColor, focused, isMoving = (movingDockPkg == meta.pkg), glowDp = glowDp, dockShape = shape, dockRoundness = round, hasBanner = meta.hasBanner)
            val targetScale = if (focused) focusScale else 1f
            val targetTy = if (focused) -dp(4).toFloat() else 0f
            val targetTz = if (focused) dpF(18f) else 0f
            val targetEl = if (focused) dpF(6f) else 0f
            if (tile.scaleX != targetScale) tile.scaleX = targetScale
            if (tile.scaleY != targetScale) tile.scaleY = targetScale
            if (tile.translationY != targetTy) tile.translationY = targetTy
            if (tile.translationZ != targetTz) tile.translationZ = targetTz
            if (tile.elevation != targetEl) tile.elevation = targetEl
        }
        dock.invalidate()
    }

    private fun stopReusableDockAnimators() {
        try { reusablePulseAnimator.cancel() } catch (_: Throwable) { }
        try { reusableShineAnimator.cancel() } catch (_: Throwable) { }
        activePulseView?.let { v ->
            try { v.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
        }
        activeShineView?.let { v ->
            try { v.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
        }
        activePulseView = null
        activeShineView = null
    }

    private fun cancelDockPulse(view: View) {
        if (activePulseView === view) {
            try { reusablePulseAnimator.cancel() } catch (_: Throwable) { }
            try { view.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
            activePulseView = null
        }
        if (activeShineView === view) {
            try { reusableShineAnimator.cancel() } catch (_: Throwable) { }
            try { view.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
            activeShineView = null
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
                // Fully opaque deep dark backing so glow/outer frame NEVER bleed through transparent or rounded banners.
                intArrayOf(Color.rgb(16, 23, 38), Color.rgb(10, 15, 26))
            } else {
                // Fully opaque rich app-tinted backing so every non-banner card carries its app color cleanly without glow bleed.
                intArrayOf(
                    Color.rgb(
                        (dr * 0.42f + 14).toInt().coerceIn(0, 255),
                        (dg * 0.42f + 18).toInt().coerceIn(0, 255),
                        (db * 0.42f + 28).toInt().coerceIn(0, 255)
                    ),
                    Color.rgb(
                        (dr * 0.16f + 10).toInt().coerceIn(0, 255),
                        (dg * 0.16f + 14).toInt().coerceIn(0, 255),
                        (db * 0.16f + 22).toInt().coerceIn(0, 255)
                    )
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
            val frameAlpha = (210 + effectiveIntensity * 45f).toInt().coerceIn(185, 255)
            // Stroke-only frame strictly outside cardBox (transparent fill eliminates neon flooding behind cards).
            val strokeFrame = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                applyCorners(this, insetDp = -borderWidthDp)
                setColor(Color.TRANSPARENT)
                setStroke(
                    framePx + dp(1),
                    Color.argb(frameAlpha, Color.red(softWhite), Color.green(softWhite), Color.blue(softWhite))
                )
            }
            baseOuterDrawable = strokeFrame
            outerFrameView.background = strokeFrame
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
            // Uniform 4-layer concentric soft rounded-rect glow so wide TV tiles shine evenly on ALL 4 sides
            // (eliminates Android TV HWUI RADIAL_GRADIENT aspect-ratio fadeout on wide cards like Fiber TV).
            val haloAlpha = (0.48f + effectiveIntensity * 0.50f).coerceIn(0.32f, 0.98f)
            val layers = arrayOf(
                0.00f to 0.14f,
                0.28f to 0.24f,
                0.55f to 0.38f,
                0.78f to 0.54f
            ).map { (insetFrac, weight) ->
                val insDp = -clampedGlowDp * (1f - insetFrac)
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    applyCorners(this, insetDp = insDp)
                    setColor(
                        Color.argb(
                            (255f * haloAlpha * weight).toInt().coerceIn(0, 255),
                            gr,
                            gg,
                            gb
                        )
                    )
                }
            }.toTypedArray<Drawable>()
            haloView.background = android.graphics.drawable.LayerDrawable(layers).apply {
                val steps = floatArrayOf(0.00f, 0.28f, 0.55f, 0.78f)
                for (i in steps.indices) {
                    val insPx = (haloSpreadPx * steps[i]).toInt()
                    setLayerInset(i, insPx, insPx, insPx, insPx)
                }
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
            // Projectivy-speed reusable ObjectAnimator + hardware layer (100% enabled on ALL devices).
            cancelDockPulse(haloView)
            if (activePulseView !== haloView) {
                activePulseView?.let { prev ->
                    try { prev.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
                }
            }
            haloView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
            reusablePulseAnimator.target = haloView
            reusablePulseAnimator.setFloatValues(0.38f, 1.0f)
            reusablePulseAnimator.duration = 920L
            reusablePulseAnimator.start()
            activePulseView = haloView
        } else if (hasGlow && glowStyle == "shine") {
            // Keep both breathing Pulse halo AND diagonal specular Shine sweep 100% active on ALL devices
            // using hardware layers + single reusable animators (zero GC churn on remote navigation).
            if (activePulseView !== haloView) {
                activePulseView?.let { prev ->
                    try { prev.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
                }
            }
            haloView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
            reusablePulseAnimator.target = haloView
            reusablePulseAnimator.setFloatValues(0.62f, 1.0f)
            reusablePulseAnimator.duration = 1150L
            reusablePulseAnimator.start()
            activePulseView = haloView

            if (activeShineView !== shineView) {
                activeShineView?.let { prev ->
                    try { prev.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
                }
            }
            val sweepW = (cardW * 0.48f).coerceAtLeast(dpF(36f))
            shineView.alpha = (0.35f + effectiveIntensity * 0.45f).coerceIn(0.25f, 0.85f)
            shineView.translationX = -sweepW * 1.4f
            shineView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
            reusableShineAnimator.target = shineView
            reusableShineAnimator.setFloatValues(-sweepW * 1.4f, cardW.toFloat() + sweepW * 0.8f)
            reusableShineAnimator.duration = 1550L
            reusableShineAnimator.start()
            activeShineView = shineView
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
                    val holder = dockTileHolders[pkg]
                    if (holder != null) {
                        val sp = SettingsStore.prefs(this)
                        styleDockTile(
                            holder.cardBox,
                            holder.haloView,
                            holder.outerFrameView,
                            holder.shineView,
                            holder.nameView,
                            holder.domColor,
                            focused = true,
                            isMoving = true,
                            glowDp = readDockGlowDp(sp),
                            dockShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded"),
                            dockRoundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25),
                            hasBanner = holder.hasBanner
                        )
                        holder.tileRoot.requestFocus()
                    }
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
                    SettingsStore.updatePrefs(
                        this,
                        mapOf(SettingsStore.KEY_DOCKFAVORITES to favorites.joinToString(",")),
                        broadcast = false,
                        persist = true,
                        commitSync = true
                    )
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
                        startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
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
                            cancelDockPulse(v)
                            dock.removeViewAt(i)
                            break
                        }
                    }
                    dockTileHolders.remove(pkg)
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

        val ds = dockScroll
        val prevMinH = ds?.minimumHeight ?: 0
        val lockedH = ds?.height ?: 0
        isReorderingDock = true
        try {
            if (ds != null && lockedH > 0) ds.minimumHeight = lockedH
            saveDockOrder()
            lastDockSignature = computeDockSignature(SettingsStore.prefs(this))

            val holder = dockTileHolders[pkg]
            val tileView = holder?.tileRoot ?: dock.findViewWithTag<View>(pkg)
            if (tileView != null && dock.childCount == dockApps.size) {
                // In-place child swap keeps dockScroll height constant and NEVER triggers upper-stage layout jumps.
                dock.removeView(tileView)
                dock.addView(tileView, target.coerceIn(0, dock.childCount))

                val dockList = (0 until dock.childCount).map { dock.getChildAt(it) }
                val cardVisible = cardGhost?.visibility == View.VISIBLE && cardRectReady
                val adhkarVisible = adhkarGhost?.visibility == View.VISIBLE && adhkarRectReady
                val upFromDock = when {
                    cardVisible -> cardGhost?.id ?: View.NO_ID
                    adhkarVisible -> adhkarGhost?.id ?: View.NO_ID
                    else -> firstTopPill()?.id ?: View.NO_ID
                }
                FocusEngine.wireRow(dockList, isRtl = isRtlLayout(), upId = upFromDock, downId = View.NO_ID, wrap = false)
                tileView.requestFocus()
                ds?.post {
                    if (ds.isAttachedToWindow) {
                        val scrollX = (tileView.left - (ds.width - tileView.width) / 2).coerceAtLeast(0)
                        ds.smoothScrollTo(scrollX, 0)
                        ds.minimumHeight = prevMinH
                    }
                    isReorderingDock = false
                }
            } else {
                buildDock()
                ds?.post {
                    ds.minimumHeight = prevMinH
                    isReorderingDock = false
                } ?: run { isReorderingDock = false }
            }
        } catch (_: Throwable) {
            if (ds != null) ds.minimumHeight = prevMinH
            isReorderingDock = false
        }
    }

    private fun saveDockOrder() {
        SettingsStore.updatePrefs(
            this,
            mapOf(
                SettingsStore.KEY_DOCKORDER to dockApps.joinToString(",") { it.activityInfo.packageName },
                SettingsStore.KEY_DOCK_CONFIGURED to true
            ),
            broadcast = false,
            persist = true,
            commitSync = true
        )
        lastPrefsStamp = SettingsStore.getLongSafely(SettingsStore.prefs(this), "__last_updated_ms", 0L)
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
                val nextVal: Any? = if (name.isBlank() || name == defaultLabel) null else name
                SettingsStore.updatePrefs(
                    this,
                    mapOf("dockName_$pkg" to nextVal),
                    broadcast = false,
                    persist = true,
                    commitSync = true
                )
                lastPrefsStamp = SettingsStore.getLongSafely(SettingsStore.prefs(this), "__last_updated_ms", 0L)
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
                if (targetType == RectTarget.CARD) {
                    if (target != null && target.visibility != View.GONE) {
                        target.visibility = View.GONE
                        changed = true
                    }
                    if (cardRectReady) { cardRectReady = false; changed = true }
                    exitCardTabs()
                    lastCardRectKey = ""
                } else if (targetType == RectTarget.WEATHER) {
                    // Never hide native Weather capsule on a transient 0x0 WebView rect; obey user toggle!
                    val showW = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_SHOWTOPWEATHER, true)
                    nativeHome?.weatherView?.visibility = if (showW) View.VISIBLE else View.GONE
                    weatherGhost?.visibility = if (showW) View.VISIBLE else View.GONE
                    if (showW && !weatherRectReady) { weatherRectReady = true; changed = true }
                }
                if (changed) updateFocusChains()
                return
            }

            if (target != null && target.visibility != View.VISIBLE) {
                target.visibility = View.VISIBLE
            }
            when (targetType) {
                RectTarget.WEATHER -> {
                    val showW = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_SHOWTOPWEATHER, true)
                    nativeHome?.weatherView?.visibility = if (showW) View.VISIBLE else View.GONE
                    target?.visibility = if (showW) View.VISIBLE else View.GONE
                }
                RectTarget.ADHKAR -> { nativeHome?.adhkarView?.visibility = View.VISIBLE }
                else -> { }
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
                val ghostLp = FrameLayout.LayoutParams(w, clampedH).apply {
                    gravity = Gravity.TOP or Gravity.LEFT
                    leftMargin = leftPx
                    topMargin = clampedY
                }
                target?.layoutParams = ghostLp
                target?.requestLayout()
                when (targetType) {
                    RectTarget.WEATHER -> {
                        // Separate LayoutParams instance; exact web CSS anchor (top:10dp, left:14dp) with WRAP_CONTENT
                        nativeHome?.weatherView?.let { wv ->
                            val wLp = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            ).apply {
                                gravity = Gravity.TOP or Gravity.LEFT
                                leftMargin = dp(14)
                                topMargin = dp(10)
                            }
                            wv.layoutParams = wLp
                            wv.elevation = dpF(24f)
                            wv.translationZ = dpF(24f)
                            wv.requestLayout()
                        }
                    }
                    RectTarget.ADHKAR -> {
                        nativeHome?.adhkarView?.let { av ->
                            val aLp = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            ).apply {
                                gravity = Gravity.TOP or Gravity.LEFT
                                leftMargin = leftPx
                                topMargin = clampedY
                            }
                            av.layoutParams = aLp
                            av.elevation = dpF(24f)
                            av.translationZ = dpF(24f)
                            av.requestLayout()
                        }
                    }
                    else -> { }
                }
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

    private fun applyAccentColorInt(color: Int) {
        val resolved = SettingsStore.resolveAccentColor(this)
        val finalColor = if (resolved != 0) resolved else color
        accentColor = finalColor
        if (::topBar.isInitialized) {
            try { ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor) } catch (_: Throwable) { }
        }
        try { clockWidget?.setAccentColor(accentColor) } catch (_: Throwable) { }
        try { ColorEngine.applyClockTopDivider(clockTopDivider, accentColor) } catch (_: Throwable) { }
        try { centerCard?.setAccentColor(accentColor) } catch (_: Throwable) { }
        try { nativeHome?.setAccentColor(accentColor) } catch (_: Throwable) { }
        try { refreshDockLiveStyles() } catch (_: Throwable) { }
        try { updateHomeSetupButtonVisibility() } catch (_: Throwable) { }
    }

    private fun applyAccentColor(rgb: String) {
        try {
            val parts = rgb.split(",")
            if (parts.size == 3) {
                val parsed = Color.rgb(
                    parts[0].trim().toInt().coerceIn(0, 255),
                    parts[1].trim().toInt().coerceIn(0, 255),
                    parts[2].trim().toInt().coerceIn(0, 255)
                )
                SettingsStore.persistResolvedAccentRgb(this, rgb, parsed)
                applyAccentColorInt(parsed)
                return
            }
        } catch (_: Throwable) {
        }
        applyAccentColorInt(accentColor)
    }

    private fun refreshWallpaperUnderlay() {
        val iv = wallpaperUnderlay ?: return
        val targetKey = SettingsStore.getActiveWallpaperCacheKey(applicationContext)
        if (targetKey == lastAppliedWallpaperKey && iv.drawable != null) return
        ioExecutor.execute {
            val bmp = try { SettingsStore.loadWallpaperUnderlayBitmap(applicationContext) } catch (_: Throwable) { null }
            val freshAccent = SettingsStore.resolveAccentColor(applicationContext)
            val mode = SettingsStore.getStringSafely(SettingsStore.prefs(applicationContext), SettingsStore.KEY_WALLPAPERTRANSITION, "fade")
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    if (bmp != null) {
                        try {
                            lastAppliedWallpaperKey = targetKey
                            NativeResourcePool.applyWallpaperTransition(iv, bmp, mode)
                        } catch (_: Throwable) { }
                    }
                    if (freshAccent != accentColor) {
                        applyAccentColorInt(freshAccent)
                    }
                }
            }
        }
    }

    private fun flipCard(dir: String) {
        val delta = if (dir == "prev") -1 else 1
        centerCard?.stepTab(delta)
        currentPanel = centerCard?.getCurrentTabKey() ?: currentPanel
    }

    private fun dominantColorCached(pkg: String, d: Drawable?): Int {
        dominantColorCache.get(pkg)?.let { return it }
        val c = dominantColor(d)
        dominantColorCache.put(pkg, c)
        return c
    }

    private fun dominantColorFromBitmap(bmp: Bitmap): Int {
        var small: Bitmap? = null
        return try {
            small = Bitmap.createScaledBitmap(bmp, 16, 16, true)
            var best = 0
            var bestScore = -1f
            var fallbackBright = 0
            var bestBrightScore = -1f
            val hsv = FloatArray(3)
            for (y in 0 until small.height) {
                for (x in 0 until small.width) {
                    val c = small.getPixel(x, y)
                    if (Color.alpha(c) < 128) continue
                    Color.colorToHSV(c, hsv)
                    val sat = hsv[1]
                    val bri = hsv[2]
                    if (sat >= 0.22f && bri >= 0.22f) {
                        val score = sat * bri
                        if (score > bestScore) {
                            bestScore = score
                            best = c
                        }
                    } else if (bri > bestBrightScore) {
                        bestBrightScore = bri
                        fallbackBright = c
                    }
                }
            }
            if (best != 0) {
                Color.colorToHSV(best, hsv)
                // Gently lift overly dark saturated brand blues/purples so their halo stands out on dark wallpapers.
                if (hsv[2] < 0.72f) hsv[2] = (hsv[2] + 0.24f).coerceAtMost(0.95f)
                Color.HSVToColor(255, hsv)
            } else if (fallbackBright != 0) {
                Color.rgb(220, 232, 248)
            } else {
                accentColor
            }
        } catch (_: Throwable) {
            accentColor
        } finally {
            try { if (small != null && small !== bmp) small.recycle() } catch (_: Throwable) { }
        }
    }

    private fun dominantColor(d: Drawable?): Int {
        if (d == null) return accentColor
        var bmp: Bitmap? = null
        return try {
            val size = dp(32).coerceAtLeast(16)
            bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val saved = d.copyBounds()
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            d.bounds = saved
            dominantColorFromBitmap(bmp)
        } catch (_: Throwable) {
            accentColor
        } finally {
            try { bmp?.recycle() } catch (_: Throwable) { }
        }
    }

    private fun isInsideTopBarView(v: View?): Boolean {
        if (!::topBar.isInitialized || v == null) return false
        var cur: View? = v
        while (cur != null) {
            if (cur === topBar) return true
            cur = cur.parent as? View
        }
        return false
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (screenOffOverlay?.visibility == View.VISIBLE) {
            if (event.action == KeyEvent.ACTION_DOWN) wakeScreenOff()
            return true
        }
        if (fallbackShown) return handleFallbackKey(event)
        val curFocusForGuard = currentFocus
        val isHorizOnTopBar = (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) &&
            isInsideTopBarView(curFocusForGuard)
        if (!isHorizOnTopBar && dpadGuard.shouldConsume(event, curFocusForGuard)) return true
        if (CompactAppMenu.handleKeyEvent(this, event)) return true
        if (!homeInitialized) return super.dispatchKeyEvent(event)

        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BACK -> {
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
                    if (cur == null || !cur.isAttachedToWindow || cur === root) {
                        val fallback = resolvePendingDockView() ?: firstTopPill()
                        fallback?.requestFocus()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun View.maximumHeightGuard(maxPx: Int) {
        addOnLayoutChangeListener { v, _, top, _, bottom, _, _, _, _ ->
            if (bottom - top > maxPx && v.layoutParams != null && v.layoutParams.height != maxPx) {
                v.layoutParams.height = maxPx
                v.requestLayout()
            }
        }
    }

    private fun updateNativeBottomLayout() {
        val nh = nativeHome ?: return
        val tickerH = nh.getTickerBarHeightPx()
        val showCompact = SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_SHOWCOMPACTBAR, true)
        val measuredCompactH = if (showCompact) {
            nh.compactBar.height.takeIf { it > dp(32) } ?: nh.compactBar.measuredHeight.takeIf { it > dp(32) }
        } else 0
        val compactH = if (!showCompact) 0 else (measuredCompactH ?: nh.getCompactBarHeightPx())
        // Info bar sits flush (0dp gap) directly above the ticker.
        val barsTotalH = tickerH + compactH
        // Strict safety gap (4dp) keeps Dock app labels completely clear above Info Bar from frame 0.
        val dockGap = if (barsTotalH > 0) dp(4) else dp(4)

        (nh.tickerBar.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            val desiredH = if (tickerH > 0) tickerH else dp(42)
            if (lp.width != ViewGroup.LayoutParams.MATCH_PARENT || lp.height != desiredH || lp.bottomMargin != 0) {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                lp.height = desiredH
                lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                lp.bottomMargin = 0
                nh.tickerBar.layoutParams = lp
                nh.tickerBar.requestLayout()
            }
        }
        (nh.compactBar.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            val desiredBottom = if (tickerH > 0) tickerH else 0
            if (lp.width != ViewGroup.LayoutParams.MATCH_PARENT || lp.height != ViewGroup.LayoutParams.WRAP_CONTENT || lp.bottomMargin != desiredBottom) {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                lp.bottomMargin = desiredBottom
                nh.compactBar.layoutParams = lp
                nh.compactBar.requestLayout()
            }
        }

        lastChromeHeightPx = barsTotalH
        val nextMargin = barsTotalH + dockGap
        val ds = dockScroll
        if (ds != null && kotlin.math.abs(nextMargin - dockBottomMarginPx) >= 1) {
            dockBottomMarginPx = nextMargin
            val lp = ds.layoutParams as? FrameLayout.LayoutParams
            if (lp != null) {
                lp.bottomMargin = nextMargin
                ds.layoutParams = lp
                ds.requestLayout()
            }
        }
        ds?.post { pushHomeBottomReserve() }
    }

    private fun updateDockBottomMargin(chromeHeightCss: Int, viewHeightCss: Int) {
        if (viewHeightCss > 1) lastViewHeightCss = viewHeightCss
        if (nativeHome != null) {
            // Native Ticker (0dp) + 4dp gap + Info Bar + 12dp gap drives Dock bottom margin authoritatively.
            updateNativeBottomLayout()
            return
        }
        val ds = dockScroll ?: return
        val rootH = root?.height?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val sy = if (viewHeightCss > 1) rootH.toFloat() / viewHeightCss.toFloat() else resources.displayMetrics.density
        lastChromeHeightPx = if (chromeHeightCss > 0) (chromeHeightCss * sy).toInt() else dp(112)
        val nextMargin = (lastChromeHeightPx + dp(12)).coerceAtLeast(dp(12))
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
            val tileHDp = SettingsStore.resolveDockTileHeightDp(sp, DOCK_TILE_H_DP)
            val estDockH = dp((tileHDp + 38f).toInt())
            val measuredDockH = ds.height.takeIf { it > dp(40) } ?: estDockH
            measuredDockH + dockBottomMarginPx + dp(10)
        } else {
            (lastChromeHeightPx + dp(14)).coerceAtLeast(dp(56))
        }
        centerStage?.let { stage ->
            val topPad = (if (::topBar.isInitialized && topBar.height > 0) topBar.height else dp(52)) + dp(8)
            if (stage.paddingTop != topPad || stage.paddingBottom != reservePx) {
                stage.setPadding(dp(42), topPad, dp(42), reservePx)
                stage.post { layoutNativeStageAndGhosts() }
            }
        }
    }

    private fun handleHomeBackAction() {
        if (com.wael.tvlauncher.athan.AdhanAudioService.isPlaying) {
            try { com.wael.tvlauncher.athan.AdhanAudioService.stop(this) } catch (_: Throwable) { }
            try { stopService(Intent(this, com.wael.tvlauncher.athan.AthanService::class.java)) } catch (_: Throwable) { }
            return
        }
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
        if (fallbackShown) { restartLauncherCleanly(); return }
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
        stopLiveHomeWallpaper()
        com.wael.tvlauncher.setup.HomeButtonService.isMainForeground = false
        if (receiverRegistered) {
            try { unregisterReceiver(settingsReceiver) } catch (_: Throwable) { }
            receiverRegistered = false
        }
        if (updateReceiverRegistered) {
            try { unregisterReceiver(updateReceiver) } catch (_: Throwable) { }
            updateReceiverRegistered = false
        }
        if (wifiCallbackRegistered) {
            try {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                wifiCallback?.let { cm?.unregisterNetworkCallback(it) }
            } catch (_: Throwable) { }
            wifiCallback = null
            wifiCallbackRegistered = false
        }
        stopReusableDockAnimators()
        dockTileHolders.clear()
        pendingDockIconLoads.clear()
        NativeDataEngine.removeListener(this)
        SleepModeManager.detachListener(sleepModeListener)
        rescueHandler.removeCallbacks(adhkarRotateRunnable)
        rescueHandler.removeCallbacks(wallpaperRotateRunnable)
        rescueHandler.removeCallbacks(screensaverIdleRunnable)
        rescueHandler.removeCallbacksAndMessages(null)
        try { smartNotifEngine?.destroy() } catch (_: Throwable) { }
        smartNotifEngine = null
        try { dockArtExecutor.shutdownNow() } catch (_: Throwable) { }
        try { ioExecutor.shutdownNow() } catch (_: Throwable) { }
        try { cardGhost?.animate()?.cancel() } catch (_: Throwable) { }
        try { adhkarGhost?.animate()?.cancel() } catch (_: Throwable) { }
        try { weatherGhost?.animate()?.cancel() } catch (_: Throwable) { }
        try { clockWidget?.stopTicking() } catch (_: Throwable) { }
        try { centerCard?.destroy() } catch (_: Throwable) { }
        try { nativeHome?.destroy() } catch (_: Throwable) { }
        clockWidget = null
        centerCard = null
        nativeHome = null
        super.onDestroy()
    }
}