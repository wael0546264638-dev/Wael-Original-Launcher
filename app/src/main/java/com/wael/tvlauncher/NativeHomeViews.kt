package com.wael.tvlauncher

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.GlassBarDrawable
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Native rendering of Home UI overlays (Weather Capsule, Adhkar Pill, Compact Info Bar, Ticker Bar)
 * with 100% visual parity to index.html + src/styles.css + src/colorEngine.js.
 */
class NativeHomeViews(
    private val activity: MainActivity,
    private val onChromeLayoutChanged: () -> Unit = {}
) {

    data class CompactSlot(
        val type: String,
        val label: String,
        val value: String,
        val sub: String,
        val fallbackText: String = ""
    )

    data class TickerCell(
        val kind: String,
        val label: String = "",
        val value: String = "",
        val delta: String = "",
        val trend: String = "up",
        val badge: String = "",
        val text: String = ""
    )

    private val ctx: Context = activity
    private val sp: SharedPreferences get() = SettingsStore.prefs(ctx)

    // Resolved wallpaper adaptive accent color
    private var accentColor: Int = SettingsStore.resolveAccentColor(ctx)

    // Root views
    val weatherView: LinearLayout
    val adhkarView: LinearLayout
    val compactBar: LinearLayout
    val tickerBar: FrameLayout

    // Ticker marquee track (unbounded width so it NEVER truncates to screen width)
    private val tickerTrack: UnboundedMarqueeTrack
    private var tickerAnimator: ObjectAnimator? = null
    private var tickerSpeedPx: Float = 45f
    private var currentTickerScale: Float = 1.0f
    private var currentTickerCells: List<TickerCell> = emptyList()
    private var lastTickerSig: String = ""
    private var lastTickerGroupWidth: Int = 0

    // Weather state & animation
    private var weatherAnimator: Animator? = null
    private var currentCondText: String = ""
    private var currentIconHint: String = ""
    private var weatherFocused: Boolean = false
    private val weatherIcon: ImageView
    private val weatherTemp: TextView
    private val weatherCond: TextView
    private val weatherSub: TextView
    private val weatherDivider: View

    // Adhkar state
    private var adhkarFocused: Boolean = false
    private val adhkarIcon: ImageView
    private val adhkarTitle: TextView
    private val adhkarMeta: TextView

    // Compact info bar state
    private var lastCompactSig: String = ""
    private var currentCompactSlots: List<CompactSlot> = emptyList()
    private var lastCompactDividers: Boolean = true

    // Cached layout metrics for exact stacking (0dp ticker, 4dp gap, info bar, 12dp gap, dock)
    private var lastShowTicker: Boolean = true
    private var lastShowCompact: Boolean = true
    // Native overlays stay hidden until live web data arrives, so no empty/ghost bars flash.
    private var dataReady: Boolean = false

    init {
        // ---- 1. Weather Capsule (matches .weather-badge.weather-capsule) ----
        weatherView = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.START
            isFocusable = false
            isFocusableInTouchMode = false
            isClickable = false
            minimumWidth = dp(158)
            clipChildren = false
            clipToPadding = false
            setPadding(dp(18), dp(9), dp(18), dp(8))
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(2))
        }

        val mainRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.BOTTOM or Gravity.START
        }

        weatherTemp = TextView(ctx).apply {
            text = "—"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setTextColor(Color.WHITE)
            setShadowLayer(dpF(6f), 0f, dpF(1.5f), Color.argb(145, 0, 0, 0))
            maxLines = 1
        }
        weatherCond = TextView(ctx).apply {
            text = ""
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            includeFontPadding = false
            setTextColor(Color.argb(240, 248, 250, 252))
            setShadowLayer(dpF(5f), 0f, dpF(1f), Color.argb(135, 0, 0, 0))
            setPadding(0, 0, dp(6), dp(1))
            maxLines = 1
        }
        mainRow.addView(weatherTemp)
        mainRow.addView(weatherCond)

        weatherIcon = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(R.drawable.ic_weather_cloudy)
            setColorFilter(Color.parseColor("#E2E8F0"))
        }

        val spacer = View(ctx)
        topRow.addView(
            mainRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        topRow.addView(
            spacer,
            LinearLayout.LayoutParams(dp(10), 1, 1f)
        )
        topRow.addView(
            weatherIcon,
            LinearLayout.LayoutParams(dp(26), dp(26))
        )

        weatherSub = TextView(ctx).apply {
            text = ""
            textSize = 11.5f
            includeFontPadding = false
            setTextColor(Color.argb(204, 241, 245, 249))
            setShadowLayer(dpF(4f), 0f, dpF(1f), Color.argb(130, 0, 0, 0))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(1), dp(2), 0, 0)
        }

        weatherDivider = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)).apply {
                topMargin = dp(4)
            }
        }

        weatherView.addView(topRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        weatherView.addView(weatherSub, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        weatherView.addView(weatherDivider)

        // ---- 2. Adhkar Pill (matches .adhkar-pill) ----
        adhkarView = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = false
            isFocusableInTouchMode = false
            isClickable = false
            setPadding(dp(16), dp(9), dp(16), dp(9))
        }
        adhkarIcon = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply {
                marginEnd = dp(10)
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageDrawable(SvgSlotIconDrawable("islamicEvents", accentColor))
        }
        val adhkarCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }
        adhkarTitle = TextView(ctx).apply {
            text = "أذكار الصباح والمساء"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setTextColor(Color.parseColor("#F8FAFC"))
            setShadowLayer(dpF(5f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
            maxLines = 1
        }
        adhkarMeta = TextView(ctx).apply {
            text = "اضغط موافق"
            textSize = 12f
            includeFontPadding = false
            setTextColor(Color.argb(200, 241, 245, 249))
            setShadowLayer(dpF(4f), 0f, dpF(1f), Color.argb(130, 0, 0, 0))
            setPadding(0, dp(2), 0, 0)
            maxLines = 1
        }
        adhkarCol.addView(adhkarTitle)
        adhkarCol.addView(adhkarMeta)
        adhkarView.addView(adhkarIcon)
        adhkarView.addView(adhkarCol)

        // ---- 3. Compact Info Bar (matches glass 3-slot adaptive design) ----
        compactBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = false
            isFocusableInTouchMode = false
            isClickable = false
            visibility = View.INVISIBLE
            setPadding(dp(28), dp(4), dp(28), dp(4))
        }

        // ---- 4. Ticker Bar (flush bottom, full-bleed, infinite seamless RTL marquee) ----
        tickerBar = FrameLayout(ctx).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            clipChildren = true
            clipToPadding = true
            isFocusable = false
            isFocusableInTouchMode = false
            isClickable = false
            visibility = View.INVISIBLE
        }
        weatherView.visibility = View.INVISIBLE
        adhkarView.visibility = View.INVISIBLE
        tickerTrack = UnboundedMarqueeTrack(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
        }
        tickerBar.addView(
            tickerTrack,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.LEFT
            }
        )
    }

    /** Custom LinearLayout that ALWAYS measures its full content width (never clamped to screen width). */
    private class UnboundedMarqueeTrack(context: Context) : LinearLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val unboundedW = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            super.onMeasure(unboundedW, heightMeasureSpec)
        }
    }

    fun setAccentColor(color: Int) {
        activity.runOnUiThread {
            if (accentColor != color) {
                accentColor = color
                applySettingsImpl()
                if (currentCompactSlots.isNotEmpty()) renderCompactSlots(currentCompactSlots)
                if (currentTickerCells.isNotEmpty()) {
                    lastTickerSig = ""
                    rebuildTickerTrack(currentTickerCells)
                }
            }
        }
    }

    fun setWeatherFocused(focused: Boolean) {
        activity.runOnUiThread {
            weatherFocused = focused
            weatherView.animate()
                .scaleX(if (focused) 1.03f else 1f)
                .scaleY(if (focused) 1.03f else 1f)
                .setDuration(140L)
                .start()
            applyWeatherStyle()
        }
    }

    fun setAdhkarFocused(focused: Boolean) {
        activity.runOnUiThread {
            adhkarFocused = focused
            adhkarView.animate()
                .translationY(if (focused) -dpF(1.5f) else 0f)
                .setDuration(140L)
                .start()
            applyAdhkarStyle()
        }
    }

    fun applySettings() {
        activity.runOnUiThread { applySettingsImpl() }
    }

    private fun markDataReady() {
        if (dataReady) return
        dataReady = true
        applySettingsImpl()
    }

    fun getTickerBarHeightPx(): Int {
        val showTicker = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTICKERBAR, true)
        if (!showTicker) return 0
        val tScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
        return dp((40f * tScale).roundToInt().coerceAtLeast(32))
    }

    fun getCompactBarHeightPx(): Int {
        val showCompact = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWCOMPACTBAR, true)
        if (!showCompact) return 0
        return dp(46)
    }

    private fun applySettingsImpl() {
        val s = sp
        // Refresh accent from store in case mode/custom hex changed before callback
        accentColor = SettingsStore.resolveAccentColor(ctx)

        val prevShowTicker = lastShowTicker
        val prevShowCompact = lastShowCompact
        val prevScale = currentTickerScale

        applyWeatherStyle()
        applyWeatherAnimation()
        applyAdhkarStyle()
        applyCompactStyle()
        applyTickerStyle()

        if (prevShowTicker != lastShowTicker || prevShowCompact != lastShowCompact || kotlin.math.abs(prevScale - currentTickerScale) > 0.01f) {
            onChromeLayoutChanged.invoke()
        }
    }

    private fun applyWeatherStyle() {
        val s = sp
        val wAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_WEATHERBGALPHA, 0.62f).coerceIn(0f, 1f)
        val wBorderDp = SettingsStore.getFloatSafely(s, SettingsStore.KEY_WEATHERBORDERTHICKNESS, 1.5f).coerceIn(0f, 3f)
        val adaptiveBorder = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_WEATHERADAPTIVEBORDER, true)
        val showWeather = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWTOPWEATHER, true)

        weatherView.visibility = if (showWeather && dataReady) View.VISIBLE else if (showWeather) View.INVISIBLE else View.GONE

        val isTransparent = wAlpha <= 0.005f
        val showBorder = adaptiveBorder && wBorderDp > 0.01f && !isTransparent
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        weatherView.background = if (isTransparent) {
            null
        } else {
            val effAlpha = if (weatherFocused) (wAlpha + 0.06f).coerceAtMost(1f) else wAlpha
            val topAlpha = if (weatherFocused) (wAlpha * 0.18f) else (wAlpha * 0.14f)
            GradientDrawable().apply {
                cornerRadius = dpF(16f)
                gradientType = GradientDrawable.LINEAR_GRADIENT
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(
                    Color.argb((topAlpha * 255f).roundToInt().coerceIn(0, 255), 255, 255, 255),
                    Color.argb((effAlpha * 255f).roundToInt().coerceIn(0, 255), 16, 22, 36)
                )
                when {
                    weatherFocused && adaptiveBorder ->
                        setStroke(dp(2).coerceAtLeast(2), Color.argb(235, ar, ag, ab))
                    showBorder ->
                        setStroke(
                            dpF(wBorderDp).roundToInt().coerceAtLeast(1),
                            Color.argb(((wAlpha * 0.72f) * 255f).roundToInt().coerceIn(0, 255), ar, ag, ab)
                        )
                }
            }
        }

        weatherDivider.background = GradientDrawable().apply {
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.RIGHT_LEFT
            colors = intArrayOf(
                Color.argb(235, ar, ag, ab),
                Color.argb(87, ar, ag, ab),
                Color.TRANSPARENT
            )
            cornerRadius = dpF(2f)
        }
    }

    private fun applyAdhkarStyle() {
        val s = sp
        val aAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_ADHKARALPHA, 0.78f).coerceIn(0f, 1f)
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        adhkarIcon.setImageDrawable(SvgSlotIconDrawable("islamicEvents", accentColor))

        val isTransparent = aAlpha <= 0.01f
        adhkarView.visibility = if (dataReady) View.VISIBLE else View.INVISIBLE
        adhkarView.background = when {
            adhkarFocused -> GradientDrawable().apply {
                cornerRadius = dpF(14f)
                setColor(Color.argb(56, ar, ag, ab))
                setStroke(dpF(1.5f).roundToInt().coerceAtLeast(1), Color.argb(190, ar, ag, ab))
            }
            isTransparent -> null
            else -> GradientDrawable().apply {
                cornerRadius = dpF(14f)
                setColor(Color.argb((aAlpha * 255f).roundToInt().coerceIn(0, 255), 0, 0, 0))
                setStroke(dp(1), Color.argb(((aAlpha * 0.24f) * 255f).roundToInt().coerceIn(0, 255), 255, 255, 255))
            }
        }
    }

    private fun applyCompactStyle() {
        val s = sp
        val showCompact = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWCOMPACTBAR, true)
        lastShowCompact = showCompact
        compactBar.visibility = if (showCompact && dataReady) View.VISIBLE else if (showCompact) View.INVISIBLE else View.GONE

        val dividersOn = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_COMPACTBARDIVIDERS, true)
        if (dividersOn != lastCompactDividers) {
            lastCompactDividers = dividersOn
            if (currentCompactSlots.isNotEmpty()) {
                lastCompactSig = ""
                renderCompactSlots(currentCompactSlots)
            }
        }

        val cAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_COMPACTBARALPHA, 0.78f).coerceIn(0f, 1f)
        // Home default is the elegant dark bar; glass is opt-in.
        val isGlass = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_COMPACTBARGLASS, false)
        val isNoBlur = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_COMPACTBARNOBLUR, false)
        // Dedicated color-pull slider for the info bar (0 = pure black, 1 = full accent).
        val pull = SettingsStore.getFloatSafely(s, SettingsStore.KEY_COMPACTBARCOLORPULL, 1.0f).coerceIn(0f, 1f)
        val fullyTransparent = isNoBlur || cAlpha <= 0.004f
        // Hide dividers when fully transparent or NoBlur (no color at all).
        val effectiveDividers = dividersOn && !fullyTransparent
        val dividerColor = if (effectiveDividers) Color.argb(56, 255, 255, 255) else Color.TRANSPARENT

        if (fullyTransparent) {
            // True 100% transparency: no fill, no hairline, no color.
            compactBar.background = GlassBarDrawable(
                orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                fillColors = intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT),
                positions = floatArrayOf(0f, 0.70f, 1f),
                topBorderColor = Color.TRANSPARENT,
                topBorderPx = dp(1),
                dividerColor = dividerColor,
                dividerWidthPx = dp(1),
                showDividers = effectiveDividers
            )
        } else if (isGlass) {
            val aInt = (cAlpha * 255f).roundToInt().coerceIn(0, 255)
            // Glass: 3-stop translucent gradient with white sheen and adaptive accent pull.
            val midRatio = 0.28f * pull
            val topRatio = 0.48f * pull
            val midRgb = mixRgb(Color.BLACK, accentColor, midRatio)
            var topRgb = mixRgb(Color.BLACK, accentColor, topRatio)
            topRgb = mixRgb(topRgb, Color.WHITE, 0.24f)
            val bottomColor = Color.argb(aInt, 0, 0, 0)
            val midColor = Color.argb((cAlpha * 0.76f * 255f).roundToInt().coerceIn(0, 255), Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb))
            val topColor = Color.argb((cAlpha * 0.52f * 255f).roundToInt().coerceIn(0, 255), Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
            val borderColor = Color.argb(61, 255, 255, 255)
            compactBar.background = GlassBarDrawable(
                orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                fillColors = intArrayOf(bottomColor, midColor, topColor),
                positions = floatArrayOf(0f, 0.70f, 1f),
                topBorderColor = borderColor,
                topBorderPx = dp(1),
                dividerColor = dividerColor,
                dividerWidthPx = dp(1),
                showDividers = effectiveDividers
            )
        } else {
            val aInt = (cAlpha * 255f).roundToInt().coerceIn(0, 255)
            // Default dark bar: pure dark black at 0% pull, visibly tinted with wallpaper accent at 1-100%.
            val botRgb = mixRgb(Color.rgb(4, 6, 10), accentColor, 0.14f * pull)
            val midRgb = mixRgb(Color.rgb(8, 11, 16), accentColor, 0.30f * pull)
            val topRgb = mixRgb(Color.rgb(12, 16, 24), accentColor, 0.44f * pull)
            val bottomColor = Color.argb(aInt, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb))
            val midColor = Color.argb(aInt, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb))
            val topColor = Color.argb(aInt, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
            val borderRgb = mixRgb(Color.WHITE, accentColor, 0.55f * pull)
            val borderColor = Color.argb((42f + 56f * pull).roundToInt().coerceIn(36, 120), Color.red(borderRgb), Color.green(borderRgb), Color.blue(borderRgb))
            compactBar.background = GlassBarDrawable(
                orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                fillColors = intArrayOf(bottomColor, midColor, topColor),
                positions = floatArrayOf(0f, 0.68f, 1f),
                topBorderColor = borderColor,
                topBorderPx = dp(1),
                dividerColor = dividerColor,
                dividerWidthPx = dp(1),
                showDividers = effectiveDividers
            )
        }
        compactBar.visibility = if (showCompact && dataReady) View.VISIBLE else if (showCompact) View.INVISIBLE else View.GONE
    }

    private fun applyTickerStyle() {
        val s = sp
        val showTicker = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWTICKERBAR, true)
        lastShowTicker = showTicker
        tickerBar.visibility = if (showTicker && dataReady) View.VISIBLE else if (showTicker) View.INVISIBLE else View.GONE

        val tAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERALPHA, 0.80f).coerceIn(0f, 1f)
        val tScale = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
        val tSpeed = SettingsStore.getIntSafely(s, SettingsStore.KEY_TICKERSPEED, 45).coerceIn(10, 180)
        val isNoBlur = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_TICKERNOBLUR, false)
        val adaptive = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_TICKERADAPTIVECOLOR, true)
        // Dedicated Home ticker color-pull slider (0% = pure dark black, 100% = adaptive accent tint on dark base).
        val pull = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERCOLORPULL, 0.35f).coerceIn(0f, 1f)

        val scaleChanged = kotlin.math.abs(tScale - currentTickerScale) > 0.01f
        val speedChanged = kotlin.math.abs(tSpeed.toFloat() - tickerSpeedPx) > 0.5f
        currentTickerScale = tScale
        tickerSpeedPx = tSpeed.toFloat()

        // Ensure bar height scales cleanly while width stays 100% MATCH_PARENT (never use scaleX/scaleY!)
        val lp = tickerBar.layoutParams
        val desiredH = dp((40f * tScale).roundToInt().coerceAtLeast(32))
        if (lp != null && lp.height != desiredH) {
            lp.height = desiredH
            tickerBar.layoutParams = lp
            tickerBar.requestLayout()
        }

        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)
        val fullyTransparent = isNoBlur || tAlpha <= 0.004f

        tickerBar.background = if (fullyTransparent) {
            GlassBarDrawable(
                orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                fillColors = intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT),
                positions = floatArrayOf(0f, 0.70f, 1f),
                topBorderColor = Color.TRANSPARENT,
                topBorderPx = dp(1)
            )
        } else {
            // Rich dark black default base with controlled adaptive tint & strong opacity so text stays crisp.
            val aBot = (tAlpha * 255f).roundToInt().coerceIn(0, 255)
            val aMid = (tAlpha * 0.94f * 255f).roundToInt().coerceIn(0, 255)
            val aTop = (tAlpha * 0.88f * 255f).roundToInt().coerceIn(0, 255)
            val tintMix = if (adaptive) pull else 0f
            val botRgb = mixRgb(Color.rgb(4, 6, 10), accentColor, 0.08f * tintMix)
            val midRgb = mixRgb(Color.rgb(7, 9, 14), accentColor, 0.16f * tintMix)
            val topRgb = mixRgb(Color.rgb(11, 14, 20), accentColor, 0.28f * tintMix)
            val bottomColor = Color.argb(aBot, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb))
            val midColor = Color.argb(aMid, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb))
            val topColor = Color.argb(aTop, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
            val borderCol = if (adaptive) Color.argb((42f + 68f * pull).roundToInt().coerceIn(36, 130), ar, ag, ab) else Color.argb(40, 255, 255, 255)
            GlassBarDrawable(
                orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                fillColors = intArrayOf(bottomColor, midColor, topColor),
                positions = floatArrayOf(0f, 0.65f, 1f),
                topBorderColor = borderCol,
                topBorderPx = dp(1)
            )
        }

        if (currentTickerCells.isNotEmpty() && scaleChanged) {
            lastTickerSig = ""
            rebuildTickerTrack(currentTickerCells)
        } else if (speedChanged && tickerTrack.childCount > 0 && lastTickerGroupWidth > 0) {
            startTickerAnimation(lastTickerGroupWidth)
        }
    }

    fun updateWeather(temp: String, cond: String, sub: String, icon: String) {
        activity.runOnUiThread {
            markDataReady()
            if (temp.isNotBlank()) weatherTemp.text = temp
            weatherCond.text = cond
            weatherSub.text = sub
            val iconRes = resolveWeatherIcon(cond, icon, sub)
            weatherIcon.setImageResource(iconRes)
            weatherIcon.setColorFilter(resolveWeatherIconTint(iconRes))
            val condChanged = cond != currentCondText || icon != currentIconHint
            currentCondText = cond
            currentIconHint = icon
            if (condChanged) applyWeatherAnimation()
        }
    }

    fun updateAdhkar(title: String, meta: String) {
        activity.runOnUiThread {
            markDataReady()
            if (title.isNotBlank()) adhkarTitle.text = title
            if (meta.isNotBlank()) adhkarMeta.text = meta
        }
    }

    fun updateCompactRich(jsonArrayString: String?) {
        val parsed = mutableListOf<CompactSlot>()
        try {
            val arr = JSONArray(jsonArrayString ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                parsed.add(
                    CompactSlot(
                        type = o.optString("t", "prayer"),
                        label = o.optString("l", "").trim(),
                        value = o.optString("v", "").trim(),
                        sub = o.optString("s", "").trim(),
                        fallbackText = o.optString("text", "").trim()
                    )
                )
            }
        } catch (_: Throwable) { }
        if (parsed.isEmpty()) return
        activity.runOnUiThread {
            markDataReady()
            val sig = buildString {
                append(accentColor).append('|')
                for (s in parsed) {
                    append(s.type).append(':').append(s.label).append(':').append(s.value).append(':').append(s.sub).append(':').append(s.fallbackText).append(';')
                }
            }
            if (sig == lastCompactSig) return@runOnUiThread
            lastCompactSig = sig
            currentCompactSlots = parsed
            renderCompactSlots(parsed)
        }
    }

    fun updateCompact(items: List<String>) {
        if (items.isEmpty()) return
        val converted = items.mapIndexed { idx, raw ->
            val guessType = when (idx) {
                0 -> "prayer"
                1 -> "islamicEvents"
                else -> "match"
            }
            val parts = raw.split("·").map { it.trim() }.filter { it.isNotEmpty() }
            CompactSlot(
                type = guessType,
                label = when (guessType) {
                    "prayer" -> "الصلاة القادمة"
                    "islamicEvents" -> "المناسبات"
                    else -> "المباريات"
                },
                value = parts.getOrNull(0) ?: raw,
                sub = parts.drop(1).joinToString(" · "),
                fallbackText = raw
            )
        }
        activity.runOnUiThread {
            markDataReady()
            val sig = "legacy|$accentColor|" + converted.joinToString("|") { "${it.value}:${it.sub}" }
            if (sig == lastCompactSig) return@runOnUiThread
            lastCompactSig = sig
            currentCompactSlots = converted
            renderCompactSlots(converted)
        }
    }

    private fun renderCompactSlots(slots: List<CompactSlot>) {
        compactBar.removeAllViews()
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        val count = slots.size.coerceAtMost(3)
        for (i in 0 until count) {
            val slot = slots[i]
            // First slot pinned to the far right edge, second exact center, third far left edge.
            val itemGravity = when {
                i == 0 -> Gravity.START
                i == count - 1 -> Gravity.END
                else -> Gravity.CENTER_HORIZONTAL
            }

            val cell = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL or itemGravity
                setPadding(dp(6), dp(1), dp(6), dp(1))
            }

            // 1. Small colored top label
            val labelText = slot.label.ifBlank { defaultLabelForType(slot.type) }
            val labelTv = TextView(ctx).apply {
                text = labelText
                textSize = 9.5f
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setTextColor(Color.argb(235, ar, ag, ab))
                setShadowLayer(dpF(3f), 0f, dpF(1f), Color.argb(145, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = itemGravity
            }

            // 2. Prominent icon + bold value row
            val midRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL or itemGravity
            }
            val iconIv = ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageDrawable(SvgSlotIconDrawable(slot.type, accentColor))
            }
            val valueText = slot.value.ifBlank { slot.fallbackText }
            val valueTv = TextView(ctx).apply {
                text = valueText
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setTextColor(Color.WHITE)
                setShadowLayer(dpF(4f), 0f, dpF(1f), Color.argb(165, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            midRow.addView(iconIv, LinearLayout.LayoutParams(dp(14), dp(14)).apply { marginEnd = dp(5) })
            midRow.addView(valueTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            // 3. Small subtle time/countdown subtitle
            val subTv = TextView(ctx).apply {
                text = slot.sub
                textSize = 9.5f
                includeFontPadding = false
                setTextColor(Color.argb(190, 241, 245, 249))
                setShadowLayer(dpF(3f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = itemGravity
                visibility = if (slot.sub.isNotBlank()) View.VISIBLE else View.GONE
            }

            cell.addView(labelTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            cell.addView(midRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })
            cell.addView(subTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })

            compactBar.addView(
                cell,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
    }

    private fun defaultLabelForType(type: String): String = when (type) {
        "prayer" -> "الصلاة القادمة"
        "islamicEvents" -> "المناسبات الدينية"
        "match" -> "المباريات"
        "notes" -> "المهام"
        "birthdays" -> "أعياد الميلاد"
        "nationalEvents" -> "مناسبات وطنية"
        "globalEvents" -> "مناسبات عالمية"
        "weather" -> "الطقس"
        else -> "معلومات"
    }

    fun updateTickerRich(jsonArrayString: String?) {
        val parsed = mutableListOf<TickerCell>()
        try {
            val arr = JSONArray(jsonArrayString ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                parsed.add(
                    TickerCell(
                        kind = o.optString("k", "text"),
                        label = o.optString("l", "").trim(),
                        value = o.optString("v", "").trim(),
                        delta = o.optString("d", "").trim(),
                        trend = o.optString("tr", "up"),
                        badge = o.optString("b", "").trim(),
                        text = o.optString("text", "").trim()
                    )
                )
            }
        } catch (_: Throwable) { }
        if (parsed.isEmpty()) return
        activity.runOnUiThread {
            rebuildTickerTrackIfChanged(parsed)
        }
    }

    fun updateTicker(items: List<String>) {
        if (items.isEmpty()) return
        val converted = items.map { TickerCell(kind = "text", text = it.trim()) }.filter { it.text.isNotEmpty() }
        if (converted.isEmpty()) return
        activity.runOnUiThread {
            rebuildTickerTrackIfChanged(converted)
        }
    }

    private fun rebuildTickerTrackIfChanged(cells: List<TickerCell>) {
        val sig = buildString {
            append(accentColor).append('|').append(currentTickerScale).append('|')
            for (c in cells) {
                append(c.kind).append(':').append(c.label).append(':').append(c.value).append(':').append(c.delta).append(':').append(c.badge).append(':').append(c.text).append(';')
            }
        }
        if (sig == lastTickerSig) return
        markDataReady()
        lastTickerSig = sig
        currentTickerCells = cells
        rebuildTickerTrack(cells)
    }

    private fun buildTickerGroup(cells: List<TickerCell>): LinearLayout {
        val group = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
        }
        val textSizeSp = 13.5f * currentTickerScale
        val dotSize = dp((4.5f * currentTickerScale).roundToInt().coerceAtLeast(3))
        val dotMargin = dp((16f * currentTickerScale).roundToInt().coerceAtLeast(10))
        val itemGap = dp((6f * currentTickerScale).roundToInt().coerceAtLeast(4))

        for (cell in cells) {
            val itemView = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL
            }
            when (cell.kind) {
                "market" -> {
                    itemView.addView(tickerText(cell.label, textSizeSp, Color.parseColor("#E2E8F0"), bold = false))
                    if (cell.value.isNotEmpty()) {
                        itemView.addView(
                            tickerText(cell.value, textSizeSp, Color.WHITE, bold = true),
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                marginStart = itemGap
                            }
                        )
                    }
                    if (cell.delta.isNotEmpty()) {
                        val isDown = cell.trend == "down" || cell.delta.contains("▼")
                        val deltaColor = if (isDown) Color.parseColor("#F87171") else Color.parseColor("#4ADE80")
                        itemView.addView(
                            tickerText(cell.delta, textSizeSp * 0.92f, deltaColor, bold = true),
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                marginStart = itemGap
                            }
                        )
                    }
                }
                "news" -> {
                    if (cell.badge.isNotEmpty()) {
                        val badgeLabel = if (cell.badge.startsWith("[")) cell.badge else "[${cell.badge}]"
                        itemView.addView(tickerText(badgeLabel, textSizeSp, accentColor, bold = true))
                    }
                    itemView.addView(
                        tickerText(cell.text, textSizeSp, Color.parseColor("#F8FAFC"), bold = false),
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginStart = if (cell.badge.isNotEmpty()) itemGap else 0
                        }
                    )
                }
                else -> {
                    itemView.addView(tickerText(cell.text, textSizeSp, Color.parseColor("#F8FAFC"), bold = false))
                }
            }

            group.addView(
                itemView,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                    gravity = Gravity.CENTER_VERTICAL
                }
            )

            // Colored adaptive dot separator
            val dot = View(ctx).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(accentColor)
                }
            }
            group.addView(
                dot,
                LinearLayout.LayoutParams(dotSize, dotSize).apply {
                    leftMargin = dotMargin
                    rightMargin = dotMargin
                    gravity = Gravity.CENTER_VERTICAL
                }
            )
        }
        return group
    }

    private fun tickerText(str: String, sizeSp: Float, color: Int, bold: Boolean): TextView =
        TextView(ctx).apply {
            text = str
            textSize = sizeSp
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            includeFontPadding = false
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 0)
            setTextColor(color)
            setShadowLayer(dpF(3f), 0f, 0f, Color.argb(150, 0, 0, 0))
            maxLines = 1
            isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
        }

    private fun rebuildTickerTrack(cells: List<TickerCell>) {
        if (cells.isEmpty()) return
        val screenW = ctx.resources.displayMetrics.widthPixels.coerceAtLeast(dp(640))

        // Build base group and measure its true unbounded width
        var groupCells = cells
        val testGroup = buildTickerGroup(groupCells)
        val unspec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        val hSpec = View.MeasureSpec.makeMeasureSpec(dp((40f * currentTickerScale).roundToInt().coerceAtLeast(32)), View.MeasureSpec.AT_MOST)
        testGroup.measure(unspec, hSpec)
        val singleW = testGroup.measuredWidth.coerceAtLeast(1)

        // Ensure one group ALWAYS exceeds screen width so there is zero blank space during loop
        val repeats = ((screenW * 1.15f) / singleW).toInt().coerceAtLeast(0) + 1
        if (repeats > 1) {
            val expanded = ArrayList<TickerCell>(cells.size * repeats)
            repeat(repeats) { expanded.addAll(cells) }
            groupCells = expanded
        }

        // Dual identical groups (groupA + groupB) for seamless -groupW -> 0 loop matching CSS tickerScroll
        val groupA = buildTickerGroup(groupCells)
        val groupB = buildTickerGroup(groupCells)
        groupA.measure(unspec, hSpec)
        val groupW = groupA.measuredWidth.coerceAtLeast(screenW)

        tickerTrack.removeAllViews()
        tickerTrack.addView(groupA, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        tickerTrack.addView(groupB, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        tickerTrack.requestLayout()

        lastTickerGroupWidth = groupW
        tickerTrack.post {
            val measuredGroupW = groupA.measuredWidth.takeIf { it > 40 } ?: groupW
            lastTickerGroupWidth = measuredGroupW
            startTickerAnimation(measuredGroupW)
        }
    }

    private fun startTickerAnimation(groupWidthPx: Int) {
        if (groupWidthPx <= 40) return
        try { tickerAnimator?.cancel() } catch (_: Throwable) { }

        val speed = tickerSpeedPx.coerceAtLeast(10f)
        // Smooth constant px/sec RTL scroll across FULL unbounded group width
        val durationMs = ((groupWidthPx.toFloat() / speed) * 1000f * 1.65f).toLong().coerceAtLeast(8000L)

        tickerTrack.translationX = -groupWidthPx.toFloat()
        val anim = ObjectAnimator.ofFloat(tickerTrack, View.TRANSLATION_X, -groupWidthPx.toFloat(), 0f).apply {
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            duration = durationMs
        }
        tickerAnimator = anim
        anim.start()
    }

    private fun applyWeatherAnimation() {
        weatherAnimator?.cancel()
        weatherAnimator = null
        weatherIcon.scaleX = 1f
        weatherIcon.scaleY = 1f
        weatherIcon.rotation = 0f
        weatherIcon.translationY = 0f
        weatherIcon.alpha = 1f

        val motionEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONHOME, true)
        val mode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
        if (!motionEnabled || mode == "static") return

        val animator: Animator? = when (mode) {
            "pulse" -> {
                val sx = ObjectAnimator.ofFloat(weatherIcon, "scaleX", 1f, 1.1f).apply {
                    duration = 950L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                val sy = ObjectAnimator.ofFloat(weatherIcon, "scaleY", 1f, 1.1f).apply {
                    duration = 950L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                AnimatorSet().apply { playTogether(sx, sy) }
            }
            "float" -> ObjectAnimator.ofFloat(weatherIcon, "translationY", 0f, -dpF(3.5f)).apply {
                duration = 1800L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }
            else -> {
                val c = currentCondText.lowercase()
                val i = currentIconHint.lowercase()
                when {
                    (c.contains("صافي") || c.contains("صاف") || i.contains("sun")) && !i.contains("moon") ->
                        ObjectAnimator.ofFloat(weatherIcon, "rotation", 0f, 360f).apply {
                            duration = 9000L
                            repeatCount = ValueAnimator.INFINITE
                            repeatMode = ValueAnimator.RESTART
                            interpolator = LinearInterpolator()
                        }
                    c.contains("ممطر") || c.contains("مطر") || i.contains("rain") ||
                        c.contains("عاصف") || c.contains("رعد") || i.contains("storm") ->
                        ObjectAnimator.ofFloat(weatherIcon, "translationY", -dpF(1.5f), dpF(2.5f)).apply {
                            duration = 950L
                            repeatCount = ValueAnimator.INFINITE
                            repeatMode = ValueAnimator.REVERSE
                            interpolator = AccelerateDecelerateInterpolator()
                        }
                    else -> ObjectAnimator.ofFloat(weatherIcon, "translationY", 0f, -dpF(2.5f)).apply {
                        duration = 2200L
                        repeatCount = ValueAnimator.INFINITE
                        repeatMode = ValueAnimator.REVERSE
                        interpolator = AccelerateDecelerateInterpolator()
                    }
                }
            }
        }
        animator?.start()
        weatherAnimator = animator
    }

    private fun resolveWeatherIcon(cond: String, icon: String, sub: String): Int {
        val c = cond.lowercase()
        val i = icon.lowercase()
        val s = sub.lowercase()
        val isNight = s.contains("ليل") || i.contains("moon") || i.contains("night") || c.contains("ليل")
        return when {
            c.contains("عاصف") || c.contains("رعد") || i.contains("storm") || i.contains("thunder") || i.contains("lightning") -> R.drawable.ic_weather_storm
            c.contains("ممطر") || c.contains("مطر") || i.contains("rain") -> R.drawable.ic_weather_rain
            c.contains("ضباب") || c.contains("ضبابي") || i.contains("fog") || i.contains("mist") || i.contains("haze") -> R.drawable.ic_weather_fog
            c.contains("صافي") || c.contains("صاف") || i.contains("sun-rays") || i.contains("sun") -> if (isNight) R.drawable.ic_weather_night else R.drawable.ic_weather_sun
            c.contains("جزئ") || i.contains("partly") -> R.drawable.ic_weather_partly
            i.contains("moon") -> R.drawable.ic_weather_night
            else -> R.drawable.ic_weather_cloudy
        }
    }

    private fun resolveWeatherIconTint(resId: Int): Int = when (resId) {
        R.drawable.ic_weather_sun, R.drawable.ic_weather_partly -> Color.parseColor("#FBBF24")
        R.drawable.ic_weather_rain, R.drawable.ic_weather_storm -> Color.parseColor("#60A5FA")
        R.drawable.ic_weather_night -> Color.parseColor("#C4B5FD")
        else -> Color.parseColor("#E2E8F0")
    }

    private fun mixRgb(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1f - t) + Color.red(b) * t).roundToInt().coerceIn(0, 255)
        val g = (Color.green(a) * (1f - t) + Color.green(b) * t).roundToInt().coerceIn(0, 255)
        val bl = (Color.blue(a) * (1f - t) + Color.blue(b) * t).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
    }

    fun destroy() {
        try { weatherAnimator?.cancel() } catch (_: Throwable) { }
        try { tickerAnimator?.cancel() } catch (_: Throwable) { }
        weatherAnimator = null
        tickerAnimator = null
    }

    private fun dp(v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * ctx.resources.displayMetrics.density

    /** Crisp 24x24 vector icon drawable matching the exact SVGs in src/main.js. */
    private class SvgSlotIconDrawable(
        private val type: String,
        color: Int
    ) : Drawable() {
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        private val path = Path()
        private val rect = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            if (w <= 0f || h <= 0f) return
            val s = minOf(w, h) / 24f
            canvas.save()
            canvas.translate(b.left.toFloat(), b.top.toFloat())
            canvas.scale(s, s)
            strokePaint.strokeWidth = 2f
            path.reset()

            when (type) {
                "prayer" -> {
                    canvas.drawLine(12f, 2f, 12f, 4f, strokePaint)
                    canvas.drawCircle(12f, 14f, 8f, strokePaint)
                    canvas.drawLine(12f, 14f, 16f, 10f, strokePaint)
                }
                "islamicEvents" -> {
                    path.moveTo(12f, 3f)
                    path.arcTo(RectF(6f, 3f, 21f, 18f), -90f, -270f, true)
                    path.arcTo(RectF(3f, 3f, 21f, 21f), 0f, 270f, false)
                    path.close()
                    // Clean crescent approximation
                    path.reset()
                    path.moveTo(20.3f, 13.8f)
                    path.cubicTo(19.1f, 17.9f, 15.3f, 21f, 10.8f, 21f)
                    path.cubicTo(5.9f, 21f, 2f, 17.1f, 2f, 12.2f)
                    path.cubicTo(2f, 7.6f, 5.1f, 3.8f, 9.2f, 2.7f)
                    path.cubicTo(8.3f, 4.1f, 7.8f, 5.8f, 7.8f, 7.6f)
                    path.cubicTo(7.8f, 12.4f, 11.7f, 16.3f, 16.5f, 16.3f)
                    path.cubicTo(17.9f, 16.3f, 19.2f, 15.9f, 20.3f, 15.2f)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                }
                "match" -> {
                    canvas.drawCircle(12f, 12f, 9.5f, strokePaint)
                    path.moveTo(12f, 7f)
                    path.lineTo(16f, 10f)
                    path.lineTo(14.5f, 15f)
                    path.lineTo(9.5f, 15f)
                    path.lineTo(8f, 10f)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                }
                "notes" -> {
                    canvas.drawLine(9f, 6f, 20f, 6f, strokePaint)
                    canvas.drawLine(9f, 12f, 20f, 12f, strokePaint)
                    canvas.drawLine(9f, 18f, 20f, 18f, strokePaint)
                    canvas.drawCircle(5f, 6f, 1.1f, fillPaint)
                    canvas.drawCircle(5f, 12f, 1.1f, fillPaint)
                    canvas.drawCircle(5f, 18f, 1.1f, fillPaint)
                }
                "birthdays" -> {
                    rect.set(3f, 8f, 21f, 21f)
                    canvas.drawRoundRect(rect, 2f, 2f, strokePaint)
                    canvas.drawLine(12f, 8f, 12f, 21f, strokePaint)
                    canvas.drawLine(3f, 12f, 21f, 12f, strokePaint)
                }
                "nationalEvents" -> {
                    canvas.drawLine(4f, 3f, 4f, 22f, strokePaint)
                    path.moveTo(4f, 15f)
                    path.cubicTo(8f, 13f, 10f, 17f, 14f, 15f)
                    path.cubicTo(17f, 13.5f, 19f, 15f, 20f, 14.5f)
                    path.lineTo(20f, 3.5f)
                    path.cubicTo(16f, 5f, 14f, 2f, 10f, 3.5f)
                    path.cubicTo(7f, 4.5f, 5f, 3.5f, 4f, 3f)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                }
                "globalEvents" -> {
                    canvas.drawCircle(12f, 12f, 9.5f, strokePaint)
                    canvas.drawLine(2.5f, 12f, 21.5f, 12f, strokePaint)
                    rect.set(7.5f, 2.5f, 16.5f, 21.5f)
                    canvas.drawOval(rect, strokePaint)
                }
                else -> {
                    // weather / sun
                    canvas.drawCircle(12f, 12f, 4f, strokePaint)
                    canvas.drawLine(12f, 2f, 12f, 4.5f, strokePaint)
                    canvas.drawLine(12f, 19.5f, 12f, 22f, strokePaint)
                    canvas.drawLine(2f, 12f, 4.5f, 12f, strokePaint)
                    canvas.drawLine(19.5f, 12f, 22f, 12f, strokePaint)
                    canvas.drawLine(4.9f, 4.9f, 6.6f, 6.6f, strokePaint)
                    canvas.drawLine(17.4f, 17.4f, 19.1f, 19.1f, strokePaint)
                    canvas.drawLine(4.9f, 19.1f, 6.6f, 17.4f, strokePaint)
                    canvas.drawLine(17.4f, 6.6f, 19.1f, 4.9f, strokePaint)
                }
            }
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) {
            strokePaint.alpha = alpha
            fillPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            strokePaint.colorFilter = colorFilter
            fillPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
