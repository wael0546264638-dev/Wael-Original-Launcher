package com.wael.tvlauncher.screensaver

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import com.wael.tvlauncher.shared.NativeCenterCardView
import com.wael.tvlauncher.shared.NativeClockWidget
import com.wael.tvlauncher.shared.NativeDataEngine
import com.wael.tvlauncher.shared.NativeEventsHelper
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * 100% Native Kotlin controller for the Screensaver (DreamService + PreviewActivity).
 * ZERO WebView, ZERO POLL_JS, ZERO setInterval!
 * Renders Wallpaper + Dim + Weather + Clock (10 styles) + Adhkar + Center Card (15 tabs)
 * + InfoBar + Ticker entirely via Android Native Views driven by NativeDataEngine Push Events.
 */
class ScreensaverNativeController(private val context: Context) : NativeDataEngine.DataListener {

    val root: FrameLayout = FrameLayout(context).apply {
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        background = GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(Color.rgb(10, 14, 24), Color.rgb(22, 32, 54))
        )
        clipChildren = false
        clipToPadding = false
    }

    private var wallpaperUnderlay: ImageView? = null
    private var dimOverlay: View? = null
    private var lastWallpaperKey: String = ""
    private var isControllerDestroyed: Boolean = false
    private var wallpaperRotateIntervalMs: Long = 0L
    private var wallpaperNextRotateAtMs: Long = 0L

    private val centerStage = LinearLayout(context)
    private val clockColumn = LinearLayout(context)
    val clockWidget = NativeClockWidget(context, isScreensaver = true)
    val centerCard = NativeCenterCardView(context, isScreensaver = true)

    val weather = NativeScreensaverWeather(context)
    val adhkar = NativeScreensaverAdhkar(context)
    val infoBar = NativeScreensaverInfoBar(context)
    val ticker = NativeScreensaverTicker(context)

    private val handler = Handler(Looper.getMainLooper())
    private val prefs get() = SettingsStore.prefs(context)

    private var adhkarIdx = 0
    private var lastInfoBarMinute = -1
    private val adhkarRotateRunnable = object : Runnable {
        override fun run() {
            if (isControllerDestroyed) return
            val snap = NativeDataEngine.getSnapshot(context)
            if (snap.adhkar.isNotEmpty()) {
                val item = snap.adhkar[adhkarIdx % snap.adhkar.size]
                adhkarIdx += 1
                adhkar.hydrateNow(item.title, item.meta)
            }
            val nowMinKey = (System.currentTimeMillis() / 60_000L).toInt()
            if (nowMinKey != lastInfoBarMinute) {
                lastInfoBarMinute = nowMinKey
                try {
                    infoBar.hydrateItemsNow(buildInfoBarJson(snap))
                } catch (_: Throwable) { }
            }
            handler.postDelayed(this, 22_000L)
        }
    }

    private val wallpaperRotateRunnable = object : Runnable {
        override fun run() {
            if (isControllerDestroyed) return
            val mins = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_WALLPAPERROTATEMINUTES, 5).coerceIn(0, 60)
            val autoOn = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_AUTOROTATEWALLPAPERS, mins > 0)
            val intervalMs = if (autoOn && mins > 0) mins * 60_000L else 0L
            if (intervalMs <= 0L) return

            Thread {
                try {
                    if (SettingsStore.getWallpaperCount(context) > 1) {
                        SettingsStore.advanceWallpaperIndex(context)
                    }
                    val wpKey = SettingsStore.getActiveWallpaperCacheKey(context)
                    val bmp = SettingsStore.loadWallpaperUnderlayBitmap(context)
                    val freshAccent = SettingsStore.resolveAccentColor(context)
                    val mode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_WALLPAPERTRANSITION, "fade")
                    handler.post {
                        if (isControllerDestroyed) return@post
                        lastWallpaperKey = wpKey
                        val iv = wallpaperUnderlay
                        if (iv != null && bmp != null) {
                            NativeResourcePool.applyWallpaperTransition(iv, bmp, mode)
                        }
                        weather.setAccentColor(freshAccent)
                        adhkar.setAccentColor(freshAccent)
                        infoBar.setAccentColor(freshAccent)
                        ticker.setAccentColor(freshAccent)
                        clockWidget.setAccentColor(freshAccent)
                        centerCard.setAccentColor(freshAccent)
                    }
                } catch (_: Throwable) { }
            }.start()

            wallpaperRotateIntervalMs = intervalMs
            wallpaperNextRotateAtMs = System.currentTimeMillis() + intervalMs
            handler.postDelayed(this, intervalMs)
        }
    }

    private fun syncWallpaperRotateTimer(forceReset: Boolean = false) {
        handler.removeCallbacks(wallpaperRotateRunnable)
        if (isControllerDestroyed) return
        val mins = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_WALLPAPERROTATEMINUTES, 5).coerceIn(0, 60)
        val autoOn = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_AUTOROTATEWALLPAPERS, mins > 0)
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
        handler.postDelayed(wallpaperRotateRunnable, delay)
    }

    private var oledStep = 0
    private var driftX = 0f
    private var driftY = 0f
    private val oledSteps = arrayOf(2 to 0, 2 to 2, 0 to 2, -2 to 2, -2 to 0, -2 to -2, 0 to -2, 2 to -2)

    private val driftRunnable = object : Runnable {
        override fun run() {
            val enabled = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)
            if (enabled) {
                val st = oledSteps[oledStep % oledSteps.size]
                oledStep += 1
                driftX = dpF(st.first.toFloat())
                driftY = dpF(st.second.toFloat())
            } else {
                driftX = 0f
                driftY = 0f
            }
            applyDrift()
            handler.postDelayed(this, 180_000L)
        }
    }

    fun createNativeRoot(): FrameLayout {
        root.removeAllViews()

        isControllerDestroyed = false
        // 1) Native Wallpaper Underlay (display-sized RGB_565 decoded in SettingsStore)
        lastWallpaperKey = SettingsStore.getActiveWallpaperCacheKey(context)
        val wpView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.VISIBLE
            alpha = 1.0f
            isFocusable = false
            isClickable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            try {
                val bmp = SettingsStore.getCachedWallpaperBitmapOrNull()
                    ?: SettingsStore.loadWallpaperUnderlayBitmap(context)
                if (bmp != null) setImageBitmap(bmp)
            } catch (_: Throwable) { }
        }
        wallpaperUnderlay = wpView
        root.addView(wpView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        Thread {
            try {
                val bmp = SettingsStore.loadWallpaperUnderlayBitmap(context)
                val freshAccent = SettingsStore.resolveAccentColor(context)
                handler.post {
                    if (isControllerDestroyed) return@post
                    if (bmp != null && wpView.drawable == null) {
                        wpView.setImageBitmap(bmp)
                    }
                    weather.setAccentColor(freshAccent)
                    adhkar.setAccentColor(freshAccent)
                    infoBar.setAccentColor(freshAccent)
                    ticker.setAccentColor(freshAccent)
                    clockWidget.setAccentColor(freshAccent)
                    centerCard.setAccentColor(freshAccent)
                }
            } catch (_: Throwable) { }
        }.start()

        // 2a) Subtle 5% cinematic veil gradient above wallpaper (preserves vivid wallpaper while guarding typography)
        val veilView = View(context).apply {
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
        root.addView(veilView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // 2b) Subtle Screen Dim Overlay (honors KEY_SCREENDIM)
        val dim = View(context).apply {
            isFocusable = false
            isClickable = false
        }
        dimOverlay = dim
        root.addView(dim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // 3) Center Stage (Clock + Adhkar on one side, 15-tab NativeCenterCardView on the other)
        centerStage.removeAllViews()
        centerStage.orientation = LinearLayout.HORIZONTAL
        centerStage.gravity = Gravity.CENTER_VERTICAL
        centerStage.layoutDirection = View.LAYOUT_DIRECTION_RTL
        centerStage.clipChildren = false
        centerStage.clipToPadding = false
        centerStage.setPadding(dp(42), dp(54), dp(42), dp(104))

        clockColumn.removeAllViews()
        clockColumn.orientation = LinearLayout.VERTICAL
        clockColumn.gravity = Gravity.CENTER
        clockColumn.layoutDirection = View.LAYOUT_DIRECTION_RTL
        clockColumn.clipChildren = false
        clockColumn.clipToPadding = false
        clockColumn.addView(clockWidget, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })
        (adhkar.view.parent as? ViewGroup)?.removeView(adhkar.view)
        clockColumn.addView(adhkar.view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(18)
        })

        rebuildStageOrder()
        root.addView(centerStage, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // 4) Weather capsule top-left (exact parity top:10dp, left:14dp)
        (weather.view.parent as? ViewGroup)?.removeView(weather.view)
        root.addView(
            weather.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = dp(14)
                topMargin = dp(10)
            }
        )

        // 5) Info bar flush above ticker (0dp gap)
        val tickerH = ticker.visibleHeightPx()
        (infoBar.view.parent as? ViewGroup)?.removeView(infoBar.view)
        root.addView(
            infoBar.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = tickerH
            }
        )

        // 6) Ticker bar flush at bottom (0dp gap)
        (ticker.view.parent as? ViewGroup)?.removeView(ticker.view)
        root.addView(
            ticker.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, if (tickerH > 0) tickerH else dp(1)).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = 0
            }
        )

        weather.view.elevation = 0f
        infoBar.view.elevation = 0f
        ticker.view.elevation = 0f
        weather.view.bringToFront()
        infoBar.view.bringToFront()
        ticker.view.bringToFront()

        // Hydrate instantaneously from local NativeDataEngine snapshot (0ms frame-0)
        applySnapshot(NativeDataEngine.getSnapshot(context))
        applySettings()

        // Subscribe to Push Events (NO polling timer!) and kick one polite background refresh
        NativeDataEngine.addListener(this)
        NativeDataEngine.syncAllAsync(context, force = false)

        handler.removeCallbacks(adhkarRotateRunnable)
        handler.postDelayed(adhkarRotateRunnable, 22_000L)
        startDrift()
        return root
    }

    private fun rebuildStageOrder() {
        val swapped = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
        centerStage.removeAllViews()
        (centerCard.parent as? ViewGroup)?.removeView(centerCard)
        (clockColumn.parent as? ViewGroup)?.removeView(clockColumn)

        // Exact web CSS ratio: 1.15fr (card) : 0.85fr (clock + untouched Screensaver Adhkar capsule)
        val clockLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f).apply {
            gravity = Gravity.CENTER_VERTICAL
            marginStart = dp(12)
            marginEnd = dp(12)
        }
        val cardLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f).apply {
            gravity = Gravity.CENTER_VERTICAL
            marginStart = dp(12)
            marginEnd = dp(12)
        }
        if (swapped) {
            centerStage.addView(clockColumn, clockLp)
            centerStage.addView(centerCard, cardLp)
        } else {
            centerStage.addView(centerCard, cardLp)
            centerStage.addView(clockColumn, clockLp)
        }
        centerStage.post {
            val h = root.height.takeIf { it > 0 } ?: context.resources.displayMetrics.heightPixels
            val bottomReserve = ticker.visibleHeightPx() + (if (infoBar.view.visibility == View.VISIBLE) dp(78) else 0) + dp(24)
            centerCard.setMaxHeightPx((h - dp(68) - bottomReserve).coerceAtLeast(dp(200)))
            updateClockAndAdhkarBudget()
        }
    }

    private fun updateClockAndAdhkarBudget() {
        val h = root.height.takeIf { it > 0 } ?: context.resources.displayMetrics.heightPixels
        val padTop = centerStage.paddingTop.takeIf { it > 0 } ?: dp(54)
        val bottomReserve = ticker.visibleHeightPx() + (if (infoBar.view.visibility == View.VISIBLE) dp(78) else 0) + dp(24)
        val stageInnerH = (h - padTop - bottomReserve).coerceAtLeast(dp(200))
        val adhkarW = if (adhkar.view.width > 0) adhkar.view.width else dp(320)
        adhkar.view.measure(
            View.MeasureSpec.makeMeasureSpec(adhkarW, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val adhkarH = adhkar.view.measuredHeight.coerceAtLeast(dp(54))
        val clockBudget = (stageInnerH - dp(18) - adhkarH).coerceAtLeast(dp(110))
        clockColumn.scaleX = 1f
        clockColumn.scaleY = 1f
        clockWidget.setMaxAvailableHeightPx(clockBudget)
    }

    override fun onDataUpdated(snapshot: NativeDataEngine.LiveSnapshot) {
        handler.post { applySnapshot(snapshot) }
    }

    private fun applySnapshot(snap: NativeDataEngine.LiveSnapshot) {
        try {
            weather.hydrateNow(snap.weather.tempText, snap.weather.condition, snap.weather.highLowText, snap.weather.iconKey)
            centerCard.updateData(snap)
            if (snap.adhkar.isNotEmpty()) {
                val item = snap.adhkar[adhkarIdx % snap.adhkar.size]
                adhkar.hydrateNow(item.title, item.meta)
            }
            infoBar.hydrateItemsNow(buildInfoBarJson(snap))
            ticker.hydrateTickerNow(buildTickerJson(snap))
        } catch (_: Throwable) { }
    }

    private fun buildInfoBarJson(snap: NativeDataEngine.LiveSnapshot): String =
        NativeDataEngine.buildInfoBarSlotsJson(context, snap, isScreensaver = true)

    private fun buildTickerJson(snap: NativeDataEngine.LiveSnapshot): String =
        NativeDataEngine.buildTickerItemsJson(context, snap)

    fun applyAccentNow(color: Int = 0) {
        val resolved = SettingsStore.resolveAccentColor(context)
        val accent = if (resolved != 0) resolved else color
        if (accent == 0) return
        weather.setAccentColor(accent)
        adhkar.setAccentColor(accent)
        infoBar.setAccentColor(accent)
        ticker.setAccentColor(accent)
        clockWidget.setAccentColor(accent)
        centerCard.setAccentColor(accent)
    }

    fun applySettings() {
        val wpKey = SettingsStore.getActiveWallpaperCacheKey(context)
        if (wpKey != lastWallpaperKey) {
            lastWallpaperKey = wpKey
            Thread {
                try {
                    val bmp = SettingsStore.loadWallpaperUnderlayBitmap(context)
                    val freshAccent = SettingsStore.resolveAccentColor(context)
                    val mode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_WALLPAPERTRANSITION, "fade")
                    handler.post {
                        if (isControllerDestroyed) return@post
                        val iv = wallpaperUnderlay
                        if (iv != null && bmp != null) {
                            NativeResourcePool.applyWallpaperTransition(iv, bmp, mode)
                        }
                        weather.setAccentColor(freshAccent)
                        adhkar.setAccentColor(freshAccent)
                        infoBar.setAccentColor(freshAccent)
                        ticker.setAccentColor(freshAccent)
                        clockWidget.setAccentColor(freshAccent)
                        centerCard.setAccentColor(freshAccent)
                    }
                } catch (_: Throwable) { }
            }.start()
        }
        syncWallpaperRotateTimer()

        val accent = SettingsStore.resolveAccentColor(context)
        val dimAlpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENDIM, 0.0f).coerceIn(0f, 0.78f)
        dimOverlay?.setBackgroundColor(Color.argb((dimAlpha * 255f).toInt(), 0, 0, 0))

        weather.setAccentColor(accent)
        adhkar.setAccentColor(accent)
        infoBar.setAccentColor(accent)
        ticker.setAccentColor(accent)
        clockWidget.setAccentColor(accent)
        centerCard.setAccentColor(accent)

        weather.applySettings()
        adhkar.applySettings()
        infoBar.applySettings()
        ticker.applySettings()
        clockWidget.applySettings()
        centerCard.applySettings()
        val snap = NativeDataEngine.getSnapshot(context)
        infoBar.hydrateItemsNow(buildInfoBarJson(snap))
        ticker.hydrateTickerNow(buildTickerJson(snap))
        rebuildStageOrder()

        refreshLayout()
        updateDriftState()
    }

    private fun refreshLayout() {
        val tickerH = ticker.visibleHeightPx()
        (ticker.view.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            val desiredH = if (tickerH > 0) tickerH else dp(1)
            if (lp.height != desiredH || lp.bottomMargin != 0) {
                lp.height = desiredH
                lp.bottomMargin = 0
                lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ticker.view.layoutParams = lp
                ticker.view.requestLayout()
            }
        }
        (infoBar.view.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            if (lp.bottomMargin != tickerH) {
                lp.bottomMargin = tickerH
                lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                infoBar.view.layoutParams = lp
                infoBar.view.requestLayout()
            }
        }
        val showInfo = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        infoBar.view.visibility = if (showInfo) View.VISIBLE else View.GONE
        ticker.view.visibility = if (tickerH > 0) View.VISIBLE else View.GONE
        weather.view.visibility = View.VISIBLE
        adhkar.view.visibility = View.VISIBLE
        updateClockAndAdhkarBudget()
    }

    private fun updateDriftState() {
        val enabled = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)
        if (!enabled) {
            driftX = 0f
            driftY = 0f
            applyDrift()
        }
    }

    private fun applyDrift() {
        NativeResourcePool.runWithTemporaryLayer(weather.view) {
            translationX(driftX).translationY(driftY).setDuration(1200L)
        }
        NativeResourcePool.runWithTemporaryLayer(centerStage) {
            translationX(driftX * 0.7f).translationY(driftY * 0.7f).setDuration(1200L)
        }
    }

    private fun startDrift() {
        handler.removeCallbacks(driftRunnable)
        handler.postDelayed(driftRunnable, 180_000L)
    }

    fun destroy() {
        isControllerDestroyed = true
        NativeDataEngine.removeListener(this)
        handler.removeCallbacks(driftRunnable)
        handler.removeCallbacks(adhkarRotateRunnable)
        handler.removeCallbacks(wallpaperRotateRunnable)
        handler.removeCallbacksAndMessages(null)
        try { clockWidget.stopTicking() } catch (_: Throwable) { }
        try { centerCard.destroy() } catch (_: Throwable) { }
        try { weather.destroy() } catch (_: Throwable) { }
        try { adhkar.destroy() } catch (_: Throwable) { }
        try { ticker.destroy() } catch (_: Throwable) { }
        root.removeAllViews()
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density
}
