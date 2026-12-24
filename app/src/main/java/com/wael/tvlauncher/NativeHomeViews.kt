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
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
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
import com.wael.tvlauncher.shared.NativeResourcePool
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

    // Resolved wallpaper adaptive accent color & full AdaptivePalette
    private var accentColor: Int = SettingsStore.resolveAccentColor(ctx)
    private var palette: SettingsStore.AdaptivePalette = SettingsStore.resolveAdaptivePalette(ctx)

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
    private var savedTickerFraction: Float = 0f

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

    // Cached layout metrics for exact stacking (0dp ticker, 0dp gap, info bar, dock)
    private var lastShowTicker: Boolean = true
    private var lastShowCompact: Boolean = true
    // Always ready at frame 0 using local cached snapshot (no staggered pop-in).
    private var dataReady: Boolean = true
    private var lastCompactStyleSig: String = ""
    private var lastTickerStyleSig: String = ""
    private var lastWeatherStyleSig: String = ""
    private var lastAdhkarStyleSig: String = ""
    private var animationsPaused: Boolean = false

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
            typeface = NativeResourcePool.getThmanyahFont(ctx, "bold")
            includeFontPadding = false
            setTextColor(Color.WHITE)
            setShadowLayer(dpF(6f), 0f, dpF(1.5f), Color.argb(145, 0, 0, 0))
            maxLines = 1
        }
        weatherCond = TextView(ctx).apply {
            text = ""
            textSize = 13f
            typeface = NativeResourcePool.getThmanyahFont(ctx, "medium")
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
            typeface = NativeResourcePool.getThmanyahFont(ctx, "regular")
            includeFontPadding = false
            setTextColor(Color.argb(235, 241, 245, 249))
            setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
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
            minimumHeight = dp(52)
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
            typeface = NativeResourcePool.getThmanyahFont(ctx, "bold")
            includeFontPadding = true
            setTextColor(Color.parseColor("#F8FAFC"))
            setShadowLayer(dpF(5f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dp(260)
        }
        adhkarMeta = TextView(ctx).apply {
            text = "اضغط موافق"
            textSize = 12f
            typeface = NativeResourcePool.getThmanyahFont(ctx, "regular")
            includeFontPadding = true
            setTextColor(Color.argb(200, 241, 245, 249))
            setShadowLayer(dpF(4f), 0f, dpF(1f), Color.argb(130, 0, 0, 0))
            setPadding(0, dp(2), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dp(260)
        }
        adhkarCol.addView(adhkarTitle)
        adhkarCol.addView(adhkarMeta)
        adhkarView.addView(adhkarIcon)
        adhkarView.addView(adhkarCol)

        // ---- 3. Compact Info Bar (explicit dark black default, flush above ticker with unclipped height) ----
        compactBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = false
            isFocusableInTouchMode = false
            isClickable = false
            clipChildren = false
            clipToPadding = false
            minimumHeight = dp(52)
            visibility = View.VISIBLE
            setPadding(dp(24), dp(4), dp(24), dp(4))
        }

        // ---- 4. Ticker Bar (flush bottom, full-bleed, infinite seamless RTL marquee) ----
        tickerBar = FrameLayout(ctx).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            clipChildren = true
            clipToPadding = true
            isFocusable = false
            isFocusableInTouchMode = false
            isClickable = false
            visibility = View.VISIBLE
        }
        weatherView.visibility = View.VISIBLE
        adhkarView.visibility = View.VISIBLE
        tickerTrack = UnboundedMarqueeTrack(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        tickerBar.addView(
            tickerTrack,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.LEFT
            }
        )
        // Hydrate all 4 native overlays synchronously from local cache (0ms simultaneous frame-0 display).
        hydrateFromLocalCache()
        applySettingsImpl()
    }

    /** Custom LinearLayout that ALWAYS measures its full content width (never clamped to screen width). */
    private class UnboundedMarqueeTrack(context: Context) : LinearLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val unboundedW = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            super.onMeasure(unboundedW, heightMeasureSpec)
        }
    }

    private fun hydrateFromLocalCache() {
        try {
            val snap = SettingsStore.loadNativeOverlaySnapshot(ctx)
            if (snap.accentRgb != 0 && SettingsStore.getStringSafely(sp, SettingsStore.KEY_THEMECOLORMODE, "adaptive") == "adaptive") {
                accentColor = snap.accentRgb
            }
            if (snap.weatherTemp.isNotBlank()) {
                weatherTemp.text = snap.weatherTemp
                weatherCond.text = snap.weatherCond
                weatherSub.text = snap.weatherSub
                val iconRes = resolveWeatherIcon(snap.weatherCond, snap.weatherIcon, snap.weatherSub)
                weatherIcon.setImageResource(iconRes)
                weatherIcon.setColorFilter(resolveWeatherIconTint(iconRes))
                currentCondText = snap.weatherCond
                currentIconHint = snap.weatherIcon
            }
            if (snap.adhkarTitle.isNotBlank()) {
                adhkarTitle.text = snap.adhkarTitle
            }
            if (snap.adhkarMeta.isNotBlank()) {
                adhkarMeta.text = snap.adhkarMeta
            }
            val compactParsed = parseCompactRichJson(snap.compactJson)
            if (compactParsed.isNotEmpty()) {
                currentCompactSlots = compactParsed
                lastCompactSig = buildCompactSig(compactParsed)
                renderCompactSlots(compactParsed)
            } else {
                val fallbackSlots = listOf(
                    CompactSlot("prayer", "الصلاة القادمة", "—", ""),
                    CompactSlot("islamicEvents", "المناسبات الدينية", "—", ""),
                    CompactSlot("match", "المباريات", "—", "")
                )
                currentCompactSlots = fallbackSlots
                lastCompactSig = buildCompactSig(fallbackSlots)
                renderCompactSlots(fallbackSlots)
            }
            val tickerParsed = parseTickerRichJson(snap.tickerJson)
            if (tickerParsed.isNotEmpty()) {
                currentTickerScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
                currentTickerCells = tickerParsed
                lastTickerSig = buildTickerSig(tickerParsed)
                rebuildTickerTrack(tickerParsed)
            }
        } catch (_: Throwable) { }
    }

    private fun parseCompactRichJson(jsonArrayString: String?): List<CompactSlot> {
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
        return parsed
    }

    private fun parseTickerRichJson(jsonArrayString: String?): List<TickerCell> {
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
        return parsed
    }

    private fun buildCompactSig(slots: List<CompactSlot>): String = buildString {
        append(accentColor).append('|')
        for (s in slots) {
            append(s.type).append(':').append(s.label).append(':').append(s.value).append(':').append(s.sub).append(':').append(s.fallbackText).append(';')
        }
    }

    private fun buildTickerSig(cells: List<TickerCell>): String = buildString {
        append(accentColor).append('|').append(currentTickerScale).append('|')
        for (c in cells) {
            append(c.kind).append(':').append(c.label).append(':').append(c.value).append(':').append(c.delta).append(':').append(c.badge).append(':').append(c.text).append(';')
        }
    }

    private fun currentTickerFraction(): Float {
        val anim = tickerAnimator ?: return savedTickerFraction
        val dur = anim.duration
        if (dur <= 0L) return savedTickerFraction
        return (anim.currentPlayTime.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
    }

    private fun resolveAdaptiveLabelColor(accent: Int): Int =
        if (palette.accent == accent) palette.accent else accent

    private fun resolveAdaptiveBadgeColor(accent: Int): Int =
        if (palette.accent == accent) palette.accent else accent

    private fun formatTickerValueSpannable(rawValue: String, currencyColor: Int): CharSequence {
        val sb = SpannableStringBuilder(rawValue)
        var i = 0
        while (i < rawValue.length) {
            val ch = rawValue[i]
            val isNumChar = (ch in '0'..'9') || (ch in '٠'..'٩') ||
                ch == '.' || ch == ',' || ch == '/' || ch == '-' || ch == '+' || ch == '%' || ch.isWhitespace()
            if (!isNumChar) {
                val start = i
                while (i < rawValue.length) {
                    val c2 = rawValue[i]
                    val num2 = (c2 in '0'..'9') || (c2 in '٠'..'٩') ||
                        c2 == '.' || c2 == ',' || c2 == '/' || c2 == '-' || c2 == '+' || c2 == '%' || c2.isWhitespace()
                    if (num2) break
                    i++
                }
                sb.setSpan(ForegroundColorSpan(currencyColor), start, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                i++
            }
        }
        return sb
    }

    private fun tintExistingTickerTrack(color: Int) {
        val badgeCol = resolveAdaptiveBadgeColor(color)
        val labelCol = resolveAdaptiveLabelColor(color)
        val dotCol = if (palette.accent == color) palette.accent else color
        fun walk(v: View) {
            val tagStr = v.tag as? String
            when {
                tagStr == "adapt_badge" -> (v as? TextView)?.setTextColor(badgeCol)
                tagStr == "adapt_label" -> (v as? TextView)?.setTextColor(labelCol)
                tagStr == "adapt_dot" -> (v.background as? GradientDrawable)?.setColor(dotCol)
                tagStr != null && tagStr.startsWith("adapt_value:") -> {
                    val rawVal = tagStr.removePrefix("adapt_value:")
                    (v as? TextView)?.text = formatTickerValueSpannable(rawVal, labelCol)
                }
            }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(tickerTrack)
    }

    fun setAccentColor(color: Int) {
        activity.runOnUiThread {
            val nextPal = SettingsStore.resolveAdaptivePalette(ctx)
            if (accentColor != color || palette != nextPal) {
                accentColor = color
                palette = nextPal
                SettingsStore.saveNativeAccent(ctx, color)
                lastCompactStyleSig = ""
                lastTickerStyleSig = ""
                lastWeatherStyleSig = ""
                lastAdhkarStyleSig = ""
                applySettingsImpl()
                if (currentCompactSlots.isNotEmpty()) renderCompactSlots(currentCompactSlots)
                if (currentTickerCells.isNotEmpty()) {
                    lastTickerSig = buildTickerSig(currentTickerCells)
                    if (tickerTrack.childCount > 0) {
                        tintExistingTickerTrack(palette.accent)
                    } else {
                        rebuildTickerTrack(currentTickerCells, preservePhase = true)
                    }
                }
            }
        }
    }

    fun setWeatherFocused(focused: Boolean) {
        activity.runOnUiThread {
            if (weatherFocused == focused) return@runOnUiThread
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
            if (adhkarFocused == focused) return@runOnUiThread
            adhkarFocused = focused
            adhkarView.animate()
                .translationY(if (focused) -dpF(1.5f) else 0f)
                .setDuration(140L)
                .start()
            applyAdhkarStyle()
        }
    }

    fun pauseAnimations() {
        animationsPaused = true
        try { tickerAnimator?.pause() } catch (_: Throwable) { try { tickerAnimator?.cancel() } catch (_: Throwable) { } }
        try { weatherAnimator?.pause() } catch (_: Throwable) { try { weatherAnimator?.cancel() } catch (_: Throwable) { } }
    }

    fun resumeAnimations() {
        animationsPaused = false
        val ta = tickerAnimator
        if (ta != null && ta.isPaused) {
            try { ta.resume() } catch (_: Throwable) { }
        } else if (lastTickerGroupWidth > 40 && tickerTrack.childCount > 0 && lastShowTicker) {
            startTickerAnimation(lastTickerGroupWidth, preservePhase = true, startFraction = savedTickerFraction)
        }
        val wa = weatherAnimator
        if (wa != null && wa.isPaused) {
            try { wa.resume() } catch (_: Throwable) { }
        } else if (wa == null) {
            applyWeatherAnimation()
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
        return dp((42f * tScale).roundToInt().coerceAtLeast(36))
    }

    fun getCompactBarHeightPx(): Int {
        val showCompact = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWCOMPACTBAR, true)
        if (!showCompact) return 0
        val measured = compactBar.height.takeIf { it > dp(32) } ?: compactBar.measuredHeight.takeIf { it > dp(32) }
        return (measured ?: dp(64)).coerceAtLeast(dp(56))
    }

    private fun applySettingsImpl() {
        val s = sp
        // Refresh accent & adaptive palette in case mode/custom hex/wallpaper changed
        accentColor = SettingsStore.resolveAccentColor(ctx)
        palette = SettingsStore.resolveAdaptivePalette(ctx)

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

        val wantVis = if (showWeather && dataReady) View.VISIBLE else if (showWeather) View.INVISIBLE else View.GONE
        if (weatherView.visibility != wantVis) weatherView.visibility = wantVis

        val styleSig = "$wAlpha|$wBorderDp|$adaptiveBorder|$weatherFocused|$accentColor|${palette.panel}|${palette.accent}"
        if (styleSig == lastWeatherStyleSig && weatherView.background != null) return
        lastWeatherStyleSig = styleSig

        val isTransparent = wAlpha <= 0.005f
        val showBorder = adaptiveBorder && wBorderDp > 0.01f && !isTransparent
        val ar = Color.red(palette.accent)
        val ag = Color.green(palette.accent)
        val ab = Color.blue(palette.accent)

        weatherTemp.setTextColor(palette.text)
        weatherCond.setTextColor(palette.text)
        weatherSub.setTextColor(palette.sub)
        val shadowAlpha = if (isTransparent) 220 else 0
        weatherTemp.setShadowLayer(if (isTransparent) dpF(3.5f) else 0f, 0f, if (isTransparent) dpF(1.2f) else 0f, Color.argb(shadowAlpha, 0, 0, 0))
        weatherCond.setShadowLayer(if (isTransparent) dpF(3.5f) else 0f, 0f, if (isTransparent) dpF(1.2f) else 0f, Color.argb(shadowAlpha, 0, 0, 0))
        weatherSub.setShadowLayer(if (isTransparent) dpF(3.5f) else 0f, 0f, if (isTransparent) dpF(1.2f) else 0f, Color.argb(shadowAlpha, 0, 0, 0))

        weatherView.background = if (isTransparent) {
            null
        } else {
            val effAlpha = if (weatherFocused) (wAlpha + 0.10f).coerceAtMost(1f) else wAlpha
            val topTint = NativeResourcePool.mixColor(palette.panel, palette.accent, if (weatherFocused) 0.22f else 0.10f)
            GradientDrawable().apply {
                cornerRadius = dpF(16f)
                gradientType = GradientDrawable.LINEAR_GRADIENT
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(
                    NativeResourcePool.withAlpha(topTint, (effAlpha * 0.88f).coerceIn(0f, 1f)),
                    NativeResourcePool.withAlpha(palette.panel, effAlpha)
                )
                when {
                    weatherFocused && adaptiveBorder ->
                        setStroke(dp(2).coerceAtLeast(2), Color.argb(235, ar, ag, ab))
                    showBorder ->
                        setStroke(
                            dpF(wBorderDp).roundToInt().coerceAtLeast(1),
                            NativeResourcePool.withAlpha(palette.accent, (wAlpha * 0.62f).coerceIn(0.15f, 0.85f))
                        )
                }
            }
        }

        weatherDivider.alpha = 1.0f
        weatherDivider.visibility = View.VISIBLE
        weatherDivider.background = GradientDrawable().apply {
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.RIGHT_LEFT
            colors = intArrayOf(
                Color.argb(255, ar, ag, ab),
                Color.argb(180, ar, ag, ab),
                Color.TRANSPARENT
            )
            cornerRadius = dpF(2f)
        }
    }

    private fun applyAdhkarStyle() {
        val s = sp
        val aAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_ADHKARALPHA, 0.78f).coerceIn(0f, 1f)
        val wantVis = if (dataReady) View.VISIBLE else View.INVISIBLE
        if (adhkarView.visibility != wantVis) adhkarView.visibility = wantVis

        val styleSig = "$aAlpha|$adhkarFocused|$accentColor|${palette.panel}|${palette.pill}|${palette.accent}"
        if (styleSig == lastAdhkarStyleSig && adhkarView.background != null) return
        lastAdhkarStyleSig = styleSig

        val isTransparent = aAlpha <= 0.01f
        if (adhkarFocused) {
            // SaudiTV Pill Focus Flip: pal.pill + pal.onPill text & crescent icon
            adhkarIcon.setImageDrawable(SvgSlotIconDrawable("islamicEvents", palette.onPill))
            adhkarTitle.setTextColor(palette.onPill)
            adhkarTitle.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            adhkarMeta.setTextColor(palette.onPillSub)
            adhkarMeta.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            adhkarView.background = GradientDrawable().apply {
                cornerRadius = dpF(14f)
                setColor(NativeResourcePool.withAlpha(palette.pill, 0.95f))
                setStroke(dpF(1.5f).roundToInt().coerceAtLeast(1), palette.pill)
            }
        } else {
            adhkarIcon.setImageDrawable(SvgSlotIconDrawable("islamicEvents", palette.accent))
            adhkarTitle.setTextColor(palette.text)
            adhkarTitle.setShadowLayer(dpF(5f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
            adhkarMeta.setTextColor(palette.sub)
            adhkarMeta.setShadowLayer(dpF(4f), 0f, dpF(1f), Color.argb(130, 0, 0, 0))
            adhkarView.background = if (isTransparent) {
                null
            } else {
                GradientDrawable().apply {
                    cornerRadius = dpF(14f)
                    setColor(NativeResourcePool.withAlpha(palette.panel, aAlpha))
                    setStroke(dp(1), NativeResourcePool.withAlpha(palette.accent, (aAlpha * 0.34f).coerceIn(0.10f, 0.42f)))
                }
            }
        }
    }

    private fun applyCompactStyle() {
        val s = sp
        val showCompact = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWCOMPACTBAR, true)
        lastShowCompact = showCompact
        val wantVis = if (showCompact && dataReady) View.VISIBLE else if (showCompact) View.INVISIBLE else View.GONE
        if (compactBar.visibility != wantVis) compactBar.visibility = wantVis

        val dividersOn = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_COMPACTBARDIVIDERS, true)
        if (dividersOn != lastCompactDividers) {
            lastCompactDividers = dividersOn
            if (currentCompactSlots.isNotEmpty()) {
                lastCompactSig = ""
                renderCompactSlots(currentCompactSlots)
            }
        }

        val cAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_COMPACTBARALPHA, 0.85f).coerceIn(0f, 1f)
        val barStyle = SettingsStore.resolveCompactBarStyle(s)
        val isNoBlur = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_COMPACTBARNOBLUR, false)
        val pull = SettingsStore.getFloatSafely(s, SettingsStore.KEY_COMPACTBARCOLORPULL, 0.0f).coerceIn(0f, 1f)
        val styleSig = "$cAlpha|$barStyle|$isNoBlur|$pull|$dividersOn|$accentColor|${palette.panel}|${palette.accent}"
        if (styleSig == lastCompactStyleSig && compactBar.background != null) return
        lastCompactStyleSig = styleSig

        val fullyTransparent = isNoBlur || cAlpha <= 0.004f
        val effectiveDividers = dividersOn && !fullyTransparent
        val dividerColor = if (effectiveDividers) NativeResourcePool.withAlpha(palette.accent, 0.22f) else Color.TRANSPARENT

        compactBar.background = when {
            fullyTransparent -> GlassBarDrawable(
                orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                fillColors = intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT),
                positions = floatArrayOf(0f, 0.70f, 1f),
                topBorderColor = Color.TRANSPARENT,
                topBorderPx = dp(1),
                dividerColor = dividerColor,
                dividerWidthPx = dp(1),
                showDividers = effectiveDividers
            )
            barStyle == "dark-glass" -> {
                // التدرج الزجاجي الأسود الداكن (الافتراضي): أسود زجاجي كثيف في الأسفل خلف النصوص، أخف في الوسط، وأكثر شفافية في الأعلى
                val aBot = (cAlpha * 255f).roundToInt().coerceIn(0, 255)
                val aMid = (cAlpha * 0.58f * 255f).roundToInt().coerceIn(0, 255)
                val aTop = (cAlpha * 0.14f * 255f).roundToInt().coerceIn(0, 255)
                val botRgb = mixRgb(Color.rgb(3, 5, 9), palette.panel, 0.22f * pull)
                val midRgb = mixRgb(Color.rgb(6, 9, 15), palette.accent, 0.14f * pull)
                val topRgb = mixRgb(Color.rgb(12, 16, 26), palette.accent, 0.22f * pull)
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aBot, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb(aMid, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb(aTop, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.56f, 1f),
                    topBorderColor = NativeResourcePool.withAlpha(palette.accent, (0.12f + 0.16f * pull).coerceIn(0.08f, 0.30f)),
                    topBorderPx = dp(1),
                    dividerColor = dividerColor,
                    dividerWidthPx = dp(1),
                    showDividers = effectiveDividers
                )
            }
            barStyle == "glass" -> {
                val aInt = (cAlpha * 255f).roundToInt().coerceIn(0, 255)
                val botRgb = mixRgb(palette.panel, palette.accent, 0.08f * pull)
                val midRgb = mixRgb(palette.panel, palette.accent, 0.22f * pull)
                val topRgb = mixRgb(mixRgb(palette.panel, palette.accent, 0.36f * pull), Color.WHITE, 0.14f)
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aInt, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb((cAlpha * 0.80f * 255f).roundToInt().coerceIn(0, 255), Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb((cAlpha * 0.56f * 255f).roundToInt().coerceIn(0, 255), Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.70f, 1f),
                    topBorderColor = NativeResourcePool.withAlpha(palette.accent, 0.24f),
                    topBorderPx = dp(1),
                    dividerColor = dividerColor,
                    dividerWidthPx = dp(1),
                    showDividers = effectiveDividers
                )
            }
            else -> {
                val aInt = (cAlpha * 255f).roundToInt().coerceIn(0, 255)
                val botRgb = mixRgb(palette.panel, palette.accent, 0.14f * pull)
                val midRgb = mixRgb(palette.panel, palette.accent, 0.26f * pull)
                val topRgb = mixRgb(palette.tile, palette.accent, 0.34f * pull)
                val borderCol = NativeResourcePool.withAlpha(palette.accent, (0.18f + 0.24f * pull).coerceIn(0.16f, 0.45f))
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aInt, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb(aInt, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb(aInt, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.68f, 1f),
                    topBorderColor = borderCol,
                    topBorderPx = dp(1),
                    dividerColor = dividerColor,
                    dividerWidthPx = dp(1),
                    showDividers = effectiveDividers
                )
            }
        }
    }

    private fun applyTickerStyle() {
        val s = sp
        val showTicker = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWTICKERBAR, true)
        lastShowTicker = showTicker
        val prevVis = tickerBar.visibility
        val wantVis = if (showTicker && dataReady) View.VISIBLE else if (showTicker) View.INVISIBLE else View.GONE
        if (prevVis != wantVis) tickerBar.visibility = wantVis

        val tAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERALPHA, 1.0f).coerceIn(0f, 1f)
        val tScale = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
        val tSpeed = SettingsStore.getIntSafely(s, SettingsStore.KEY_TICKERSPEED, 45).coerceIn(10, 180)
        val isNoBlur = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_TICKERNOBLUR, false)
        val adaptive = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_TICKERADAPTIVECOLOR, true)
        val pull = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERCOLORPULL, 0.0f).coerceIn(0f, 1f)

        val scaleChanged = kotlin.math.abs(tScale - currentTickerScale) > 0.01f
        val speedChanged = kotlin.math.abs(tSpeed.toFloat() - tickerSpeedPx) > 0.5f
        currentTickerScale = tScale
        tickerSpeedPx = tSpeed.toFloat()

        var layoutChanged = (prevVis != wantVis)
        val desiredH = dp((42f * tScale).roundToInt().coerceAtLeast(36))
        val lp = tickerBar.layoutParams
        if (lp != null && lp.height != desiredH) {
            lp.height = desiredH
            tickerBar.layoutParams = lp
            tickerBar.requestLayout()
            layoutChanged = true
        }
        if (layoutChanged) {
            onChromeLayoutChanged.invoke()
        }

        val styleSig = "$tAlpha|$isNoBlur|$adaptive|$pull|$accentColor|${palette.panel}|${palette.tile}|${palette.accent}"
        if (styleSig != lastTickerStyleSig || tickerBar.background == null) {
            lastTickerStyleSig = styleSig
            val fullyTransparent = isNoBlur || tAlpha <= 0.004f

            tickerBar.background = if (fullyTransparent) {
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT),
                    positions = floatArrayOf(0f, 0.70f, 1f),
                    topBorderColor = Color.TRANSPARENT,
                    topBorderPx = dp(1)
                )
            } else if (!adaptive) {
                val aBot = (tAlpha * 255f).roundToInt().coerceIn(0, 255)
                val aMid = if (tAlpha >= 0.995f) 255 else (tAlpha * 0.96f * 255f).roundToInt().coerceIn(0, 255)
                val aTop = if (tAlpha >= 0.995f) 255 else (tAlpha * 0.92f * 255f).roundToInt().coerceIn(0, 255)
                val botRgb = Color.rgb(4, 6, 10)
                val midRgb = Color.rgb(8, 10, 15)
                val topRgb = Color.rgb(14, 17, 24)
                val borderCol = Color.argb((tAlpha * 46f).roundToInt().coerceIn(0, 56), 255, 255, 255)
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aBot, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb(aMid, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb(aTop, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.65f, 1f),
                    topBorderColor = borderCol,
                    topBorderPx = dp(1)
                )
            } else {
                val aBot = (tAlpha * 255f).roundToInt().coerceIn(0, 255)
                val aMid = if (tAlpha >= 0.995f) 255 else (tAlpha * 0.96f * 255f).roundToInt().coerceIn(0, 255)
                val aTop = if (tAlpha >= 0.995f) 255 else (tAlpha * 0.92f * 255f).roundToInt().coerceIn(0, 255)
                val effMix = (0.32f + 0.68f * pull).coerceIn(0.32f, 1.0f)
                val darkBase = Color.rgb(6, 9, 15)
                val botRgb = mixRgb(darkBase, mixRgb(palette.panel, palette.accent, 0.22f), effMix)
                val midRgb = mixRgb(darkBase, mixRgb(palette.panel, palette.accent, 0.34f), effMix)
                val topRgb = mixRgb(Color.rgb(12, 16, 26), mixRgb(palette.tile, palette.accent, 0.46f), effMix)
                val borderCol = NativeResourcePool.withAlpha(palette.accent, (0.24f + 0.32f * pull).coerceIn(0.22f, 0.58f))
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aBot, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb(aMid, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb(aTop, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.65f, 1f),
                    topBorderColor = borderCol,
                    topBorderPx = dp(1)
                )
            }
            tickerBar.invalidate()
        }

        if (currentTickerCells.isNotEmpty() && scaleChanged) {
            lastTickerSig = buildTickerSig(currentTickerCells)
            rebuildTickerTrack(currentTickerCells, preservePhase = true)
        } else if (speedChanged && tickerTrack.childCount > 0 && lastTickerGroupWidth > 0) {
            startTickerAnimation(lastTickerGroupWidth, preservePhase = true, startFraction = currentTickerFraction())
        }
    }

    fun updateWeather(temp: String, cond: String, sub: String, icon: String) {
        if (temp.isNotBlank()) SettingsStore.saveNativeWeather(ctx, temp, cond, sub, icon)
        activity.runOnUiThread {
            markDataReady()
            if (temp.isNotBlank() && weatherTemp.text.toString() != temp) weatherTemp.text = temp
            if (weatherCond.text.toString() != cond) weatherCond.text = cond
            if (weatherSub.text.toString() != sub) weatherSub.text = sub
            val condChanged = cond != currentCondText || icon != currentIconHint
            if (condChanged) {
                val iconRes = resolveWeatherIcon(cond, icon, sub)
                weatherIcon.setImageResource(iconRes)
                weatherIcon.setColorFilter(resolveWeatherIconTint(iconRes))
                currentCondText = cond
                currentIconHint = icon
                applyWeatherAnimation()
            }
        }
    }

    fun updateAdhkar(title: String, meta: String) {
        if (title.isNotBlank()) SettingsStore.saveNativeAdhkar(ctx, title, meta)
        activity.runOnUiThread {
            markDataReady()
            if (title.isNotBlank() && adhkarTitle.text.toString() != title) adhkarTitle.text = title
            if (meta.isNotBlank() && adhkarMeta.text.toString() != meta) adhkarMeta.text = meta
        }
    }

    private var lastCompactLayoutSig: String = ""

    fun updateCompactRich(jsonArrayString: String?) {
        val parsed = parseCompactRichJson(jsonArrayString)
        if (parsed.isEmpty()) return
        if (!jsonArrayString.isNullOrBlank()) SettingsStore.saveNativeCompactJson(ctx, jsonArrayString)
        activity.runOnUiThread {
            markDataReady()
            val sig = buildCompactSig(parsed)
            if (sig == lastCompactSig) return@runOnUiThread
            lastCompactSig = sig
            currentCompactSlots = parsed
            val rebuilt = renderCompactSlots(parsed)
            if (rebuilt) onChromeLayoutChanged.invoke()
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

    private fun renderCompactSlots(slots: List<CompactSlot>): Boolean {
        val count = slots.size.coerceAtMost(3)
        val layoutSig = "$count|$accentColor|${palette.accent}|${palette.text}|${palette.sub}|" +
            (0 until count).joinToString(",") { slots[it].type }

        // Fast in-place text update prevents removeAllViews() & full-screen relayout flicker every minute.
        if (layoutSig == lastCompactLayoutSig && compactBar.childCount == count) {
            for (i in 0 until count) {
                val slot = slots[i]
                val cell = compactBar.getChildAt(i) as? LinearLayout ?: continue
                val labelTv = cell.getChildAt(0) as? TextView
                val midRow = cell.getChildAt(1) as? LinearLayout
                val valueTv = midRow?.getChildAt(1) as? TextView
                val subTv = cell.getChildAt(2) as? TextView

                val nextLabel = slot.label.ifBlank { defaultLabelForType(slot.type) }
                if (labelTv != null && labelTv.text.toString() != nextLabel) labelTv.text = nextLabel
                val nextValue = slot.value.ifBlank { slot.fallbackText }
                if (valueTv != null && valueTv.text.toString() != nextValue) valueTv.text = nextValue
                if (subTv != null) {
                    if (subTv.text.toString() != slot.sub) subTv.text = slot.sub
                    val wantSubVis = if (slot.sub.isNotBlank()) View.VISIBLE else View.INVISIBLE
                    if (subTv.visibility != wantSubVis) subTv.visibility = wantSubVis
                }
            }
            return false
        }

        lastCompactLayoutSig = layoutSig
        compactBar.removeAllViews()
        val sp = SettingsStore.prefs(ctx)
        val labelTf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getThmanyahFont(ctx, "medium"))
        val valueTf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getThmanyahFont(ctx, "bold"))
        val subTf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getThmanyahFont(ctx, "regular"))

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
                typeface = labelTf
                includeFontPadding = true
                setTextColor(palette.accent)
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
                setImageDrawable(SvgSlotIconDrawable(slot.type, palette.accent))
            }
            val valueText = slot.value.ifBlank { slot.fallbackText }
            val valueTv = TextView(ctx).apply {
                text = valueText
                textSize = 13f
                typeface = valueTf
                includeFontPadding = true
                setTextColor(palette.text)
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
                typeface = subTf
                includeFontPadding = true
                setTextColor(palette.sub)
                setShadowLayer(dpF(3f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = itemGravity
                visibility = if (slot.sub.isNotBlank()) View.VISIBLE else View.INVISIBLE
            }

            cell.addView(labelTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            cell.addView(midRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })
            cell.addView(subTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })

            compactBar.addView(
                cell,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
        return true
    }

    private fun defaultLabelForType(type: String): String = when (type) {
        "prayer" -> "الصلاة القادمة"
        "islamicEvents" -> "المناسبات الدينية"
        "match" -> "المباريات"
        "notes" -> "المهام"
        "birthdays" -> "أعياد الميلاد والوفاة"
        "memorial" -> "ذكرى رحيل"
        "nationalEvents" -> "مناسبات وطنية"
        "globalEvents" -> "مناسبات عالمية"
        "weather" -> "الطقس"
        else -> "معلومات"
    }

    fun updateTickerRich(jsonArrayString: String?) {
        val parsed = parseTickerRichJson(jsonArrayString)
        if (parsed.isEmpty()) return
        if (!jsonArrayString.isNullOrBlank()) SettingsStore.saveNativeTickerJson(ctx, jsonArrayString)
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
        val sig = buildTickerSig(cells)
        if (sig == lastTickerSig) return
        markDataReady()
        val hadRunning = tickerTrack.childCount > 0 && (tickerAnimator?.isRunning == true || savedTickerFraction > 0f)
        lastTickerSig = sig
        currentTickerCells = cells
        rebuildTickerTrack(cells, preservePhase = hadRunning)
    }

    private fun buildTickerGroup(cells: List<TickerCell>): LinearLayout {
        val group = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        val textSizeSp = 13.5f * currentTickerScale
        val dotSize = dp((4.5f * currentTickerScale).roundToInt().coerceAtLeast(3))
        val dotMargin = dp((16f * currentTickerScale).roundToInt().coerceAtLeast(10))
        val itemGap = dp((6f * currentTickerScale).roundToInt().coerceAtLeast(4))
        val labelColor = palette.accent
        val badgeColor = palette.accent
        val dotCol = palette.accent

        for (cell in cells) {
            val itemView = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL
                clipChildren = false
                clipToPadding = false
            }
            when (cell.kind) {
                "market" -> {
                    itemView.addView(tickerText(cell.label, textSizeSp, labelColor, bold = true).apply { tag = "adapt_label" })
                    if (cell.value.isNotEmpty()) {
                        val valTv = tickerText("", textSizeSp, Color.WHITE, bold = true).apply {
                            tag = "adapt_value:${cell.value}"
                            text = formatTickerValueSpannable(cell.value, labelColor)
                        }
                        itemView.addView(
                            valTv,
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                marginStart = itemGap
                                gravity = Gravity.CENTER_VERTICAL
                            }
                        )
                    }
                    val isDown = cell.trend.equals("down", ignoreCase = true) ||
                        cell.delta.contains("▼") ||
                        cell.delta.contains("↓") ||
                        cell.delta.trimStart().startsWith("-")
                    val deltaColor = if (isDown) Color.parseColor("#FF3B30") else Color.parseColor("#4ADE80")
                    val arrow = if (isDown) "▼" else "▲"
                    val deltaText = when {
                        cell.delta.isBlank() -> arrow
                        cell.delta.contains("▲") || cell.delta.contains("▼") -> cell.delta
                        else -> "$arrow ${cell.delta}"
                    }
                    itemView.addView(
                        tickerText(deltaText, textSizeSp * 0.92f, deltaColor, bold = true),
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginStart = itemGap
                            gravity = Gravity.CENTER_VERTICAL
                        }
                    )
                }
                "news" -> {
                    if (cell.badge.isNotEmpty()) {
                        val badgeLabel = if (cell.badge.startsWith("[")) cell.badge else "[${cell.badge}]"
                        itemView.addView(tickerText(badgeLabel, textSizeSp, badgeColor, bold = true).apply { tag = "adapt_badge" })
                    }
                    itemView.addView(
                        tickerText(cell.text, textSizeSp, palette.text, bold = false),
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginStart = if (cell.badge.isNotEmpty()) itemGap else 0
                            gravity = Gravity.CENTER_VERTICAL
                        }
                    )
                }
                else -> {
                    itemView.addView(tickerText(cell.text, textSizeSp, palette.text, bold = false))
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
                tag = "adapt_dot"
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(dotCol)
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
            typeface = SettingsStore.resolveFontWeightTypeface(
                SettingsStore.prefs(ctx),
                NativeResourcePool.getThmanyahFont(ctx, if (bold) "bold" else "regular")
            )
            includeFontPadding = true
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 0)
            setTextColor(color)
            setShadowLayer(dpF(3f), 0f, 0f, Color.argb(150, 0, 0, 0))
            maxLines = 1
            isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
        }

    private fun rebuildTickerTrack(cells: List<TickerCell>, preservePhase: Boolean = false) {
        if (cells.isEmpty()) return
        if (preservePhase) {
            val f = currentTickerFraction()
            if (f > 0f) savedTickerFraction = f
        } else {
            savedTickerFraction = 0f
        }
        try { tickerAnimator?.cancel() } catch (_: Throwable) { }

        val screenW = ctx.resources.displayMetrics.widthPixels.coerceAtLeast(dp(640))
        val barH = dp((42f * currentTickerScale).roundToInt().coerceAtLeast(36))

        // Build base group and measure its true unbounded width at EXACT bar height
        var groupCells = cells
        val testGroup = buildTickerGroup(groupCells)
        val unspec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        val hSpec = View.MeasureSpec.makeMeasureSpec(barH, View.MeasureSpec.EXACTLY)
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
            val measuredGroupW = (groupB.left - groupA.left).takeIf { it > 40 }
                ?: groupA.measuredWidth.takeIf { it > 40 }
                ?: groupW
            lastTickerGroupWidth = measuredGroupW
            val frac = savedTickerFraction
            savedTickerFraction = 0f
            startTickerAnimation(measuredGroupW, preservePhase = (frac > 0f), startFraction = frac)
        }
    }

    private fun startTickerAnimation(groupWidthPx: Int, preservePhase: Boolean = false, startFraction: Float = 0f) {
        if (groupWidthPx <= 40 || animationsPaused) return
        val effectiveFrac = if (preservePhase) startFraction.coerceIn(0f, 1f) else 0f
        try { tickerAnimator?.cancel() } catch (_: Throwable) { }

        val speed = tickerSpeedPx.coerceAtLeast(10f)
        val durationMs = ((groupWidthPx.toFloat() / speed) * 1000f * 2.0f).toLong().coerceAtLeast(8000L)

        // RenderNode GPU translation keeps RTL marquee smooth at 60fps with zero oversized texture overhead.
        val startX = -groupWidthPx.toFloat() + groupWidthPx.toFloat() * effectiveFrac
        tickerTrack.translationX = startX
        val anim = ObjectAnimator.ofFloat(tickerTrack, View.TRANSLATION_X, -groupWidthPx.toFloat(), 0f).apply {
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            duration = durationMs
        }
        tickerAnimator = anim
        anim.start()
        if (preservePhase && effectiveFrac > 0f) {
            try { anim.currentPlayTime = (durationMs * effectiveFrac).toLong() } catch (_: Throwable) { }
        }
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
                "memorial" -> {
                    // Calm minimal candle silhouette for death anniversary / memorial reminder.
                    path.moveTo(12f, 2.5f)
                    path.cubicTo(14.5f, 5.5f, 14.5f, 8.2f, 12f, 9.2f)
                    path.cubicTo(9.5f, 8.2f, 9.5f, 5.5f, 12f, 2.5f)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                    rect.set(8.5f, 10.5f, 15.5f, 20.5f)
                    canvas.drawRoundRect(rect, 1.5f, 1.5f, strokePaint)
                    canvas.drawLine(6f, 21f, 18f, 21f, strokePaint)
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
