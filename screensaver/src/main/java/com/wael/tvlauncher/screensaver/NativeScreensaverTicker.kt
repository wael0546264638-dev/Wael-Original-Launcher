package com.wael.tvlauncher.screensaver

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.GlassBarDrawable
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Native screensaver marquee ticker (1:1 with the screensaver web ticker rules):
 * 50px * scale height, 16.5/17.5/15.5px fonts, white/35% dots, seamless RTL loop,
 * own isolated settings (mode / alpha / scale / speed).
 */
class NativeScreensaverTicker(private val context: Context) {

    data class TickerCell(
        val kind: String,
        val label: String = "",
        val value: String = "",
        val delta: String = "",
        val trend: String = "up",
        val badge: String = "",
        val text: String = ""
    )

    val view: FrameLayout

    private val track: UnboundedMarqueeTrack
    private val sp: SharedPreferences get() = SettingsStore.prefs(context)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var accentColor: Int = SettingsStore.resolveAccentColor(context)
    private var palette: SettingsStore.AdaptivePalette = SettingsStore.resolveAdaptivePalette(context)

    private var animator: ObjectAnimator? = null
    private var speedPx: Float = 45f
    private var currentScale: Float = 1.0f
    private var currentMode: String = "all"
    private var allCells: List<TickerCell> = emptyList()
    private var lastSig: String = ""
    private var lastStyleSig: String = ""
    private var lastGroupWidth: Int = 0
    private var pendingLayoutListener: View.OnLayoutChangeListener? = null
    private var savedPhaseFraction: Float = 0f

    private class UnboundedMarqueeTrack(context: Context) : LinearLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val unboundedW = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            super.onMeasure(unboundedW, heightMeasureSpec)
        }
    }

    init {
        view = FrameLayout(context).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            clipChildren = true
            clipToPadding = true
            visibility = View.GONE
        }
        track = UnboundedMarqueeTrack(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
        }
        view.addView(
            track,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.LEFT
            }
        )
        applySettingsImpl()
    }

    fun visibleHeightPx(): Int {
        val mode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all").ifBlank { "all" }
        if (mode == "hidden") return 0
        val scale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
        return dp((50f * scale).roundToInt().coerceAtLeast(38))
    }

    fun setAccentColor(color: Int) {
        mainHandler.post {
            val nextPal = SettingsStore.resolveAdaptivePalette(context)
            if (accentColor != color || palette != nextPal) {
                accentColor = color
                palette = nextPal
                applySettingsImpl()
                if (allCells.isNotEmpty()) {
                    // Refresh adaptive tint in place without interrupting the smooth marquee loop.
                    tintExistingTrack(palette.accent)
                }
            }
        }
    }

    private fun parseCells(jsonArrayString: String?): List<TickerCell> {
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

    private fun currentPlayFraction(): Float {
        val a = animator ?: return savedPhaseFraction
        val dur = a.duration
        if (dur <= 0L) return savedPhaseFraction
        return (a.currentPlayTime.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
    }

    /** Synchronously populate cached ticker items at frame 0 before WebView loads. */
    fun hydrateTickerNow(jsonArrayString: String?) {
        val parsed = parseCells(jsonArrayString)
        if (parsed.isEmpty()) return
        if (parsed == allCells && track.childCount > 0 && lastGroupWidth > 0) {
            tintExistingTrack(palette.accent)
            return
        }
        val preserve = track.childCount > 0 && (animator?.isRunning == true || savedPhaseFraction > 0f)
        allCells = parsed
        lastSig = ""
        rebuild(preservePhase = preserve)
    }

    fun updateTickerJson(jsonArrayString: String?) {
        val parsed = parseCells(jsonArrayString)
        if (parsed.isEmpty()) return
        if (!jsonArrayString.isNullOrBlank()) SettingsStore.saveNativeTickerJson(context, jsonArrayString)
        mainHandler.post {
            if (parsed == allCells && track.childCount > 0) return@post
            val preserve = track.childCount > 0 && (animator?.isRunning == true || savedPhaseFraction > 0f)
            allCells = parsed
            lastSig = ""
            rebuild(preservePhase = preserve)
        }
    }

    fun applySettings() {
        mainHandler.post { applySettingsImpl() }
    }

    private fun applySettingsImpl() {
        accentColor = SettingsStore.resolveAccentColor(context)
        palette = SettingsStore.resolveAdaptivePalette(context)
        val prevMode = currentMode
        currentMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all").ifBlank { "all" }
        val newScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
        val newSpeed = SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSPEED, 45).coerceIn(10, 180)
        val alpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERALPHA, 1.0f).coerceIn(0f, 1f)
        val noBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERNOBLUR, false)
        val adaptive = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERADAPTIVECOLOR, true)
        val pull = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERCOLORPULL, 0.72f).coerceIn(0f, 1f)

        val scaleChanged = abs(newScale - currentScale) > 0.01f
        val speedChanged = abs(newSpeed.toFloat() - speedPx) > 0.5f
        currentScale = newScale
        speedPx = newSpeed.toFloat()

        val styleSig = "$alpha|$noBlur|$adaptive|$pull|$accentColor|${palette.panel}|${palette.tile}|${palette.accent}"
        if (styleSig != lastStyleSig || view.background == null) {
            lastStyleSig = styleSig
            val fullyTransparent = noBlur || alpha <= 0.004f
            view.background = if (fullyTransparent) {
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT),
                    positions = floatArrayOf(0f, 0.70f, 1f),
                    topBorderColor = Color.TRANSPARENT,
                    topBorderPx = dp(1)
                )
            } else if (!adaptive) {
                val aBot = (alpha * 255f).roundToInt().coerceIn(0, 255)
                val aMid = if (alpha >= 0.995f) 255 else (alpha * 0.98f * 255f).roundToInt().coerceIn(0, 255)
                val aTop = if (alpha >= 0.995f) 255 else (alpha * 0.95f * 255f).roundToInt().coerceIn(0, 255)
                val botRgb = Color.rgb(4, 6, 10)
                val midRgb = Color.rgb(8, 10, 15)
                val topRgb = Color.rgb(14, 17, 24)
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aBot, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb(aMid, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb(aTop, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.65f, 1f),
                    topBorderColor = Color.argb((alpha * 46f).roundToInt().coerceIn(0, 56), 255, 255, 255),
                    topBorderPx = dp(1)
                )
            } else {
                val aBot = (alpha * 255f).roundToInt().coerceIn(0, 255)
                val aMid = if (alpha >= 0.995f) 255 else (alpha * 0.98f * 255f).roundToInt().coerceIn(0, 255)
                val aTop = if (alpha >= 0.995f) 255 else (alpha * 0.95f * 255f).roundToInt().coerceIn(0, 255)
                val effMix = (0.32f + 0.68f * pull).coerceIn(0.32f, 1.0f)
                val darkBase = Color.rgb(6, 9, 15)
                val botRgb = mixRgb(darkBase, mixRgb(palette.panel, palette.accent, 0.24f), effMix)
                val midRgb = mixRgb(darkBase, mixRgb(palette.panel, palette.accent, 0.36f), effMix)
                val topRgb = mixRgb(Color.rgb(12, 16, 26), mixRgb(palette.tile, palette.accent, 0.48f), effMix)
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aBot, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb(aMid, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb(aTop, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.65f, 1f),
                    topBorderColor = NativeResourcePool.withAlpha(palette.accent, (0.24f + 0.32f * pull).coerceIn(0.22f, 0.58f)),
                    topBorderPx = dp(1)
                )
            }
            view.invalidate()
        }

        val h = visibleHeightPx()
        view.visibility = if (h > 0) View.VISIBLE else View.GONE
        (view.layoutParams)?.let { lp ->
            if (lp.height != h && h > 0) {
                lp.height = h
                view.layoutParams = lp
                view.requestLayout()
            }
        }

        if (scaleChanged || prevMode != currentMode) {
            val preserve = track.childCount > 0 && (animator?.isRunning == true || savedPhaseFraction > 0f)
            lastSig = ""
            rebuild(preservePhase = preserve)
        } else if (speedChanged && track.childCount > 0 && lastGroupWidth > 0) {
            rescaleRunningAnimation(lastGroupWidth)
        } else if (track.childCount > 0) {
            tintExistingTrack(palette.accent)
        }
        if (currentMode == "hidden") {
            try { animator?.cancel() } catch (_: Throwable) { }
        }
    }

    private fun filteredCells(): List<TickerCell> = when (currentMode) {
        "hidden" -> emptyList()
        "markets" -> allCells.filter { it.kind != "news" }
        "news" -> allCells.filter { it.kind != "market" }
        else -> allCells
    }

    private fun buildSig(): String = buildString {
        append(currentMode).append('|').append(currentScale).append('|').append(accentColor).append('|')
        for (c in allCells) append(c.kind).append(':').append(c.label).append(':').append(c.value).append(':').append(c.delta).append(':').append(c.badge).append(':').append(c.text).append(';')
    }

    private fun rebuild(preservePhase: Boolean = true) {
        val cells = filteredCells()
        val sig = buildSig()
        if (sig == lastSig && track.childCount > 0) return
        lastSig = sig
        if (preservePhase) {
            val f = currentPlayFraction()
            if (f > 0f) savedPhaseFraction = f
        } else {
            savedPhaseFraction = 0f
        }
        try { animator?.cancel() } catch (_: Throwable) { }
        pendingLayoutListener?.let { old -> try { track.removeOnLayoutChangeListener(old) } catch (_: Throwable) { } }
        pendingLayoutListener = null
        track.removeAllViews()
        if (cells.isEmpty() || currentMode == "hidden" || view.visibility != View.VISIBLE) return

        val screenW = context.resources.displayMetrics.widthPixels.coerceAtLeast(dp(640))
        val hPx = visibleHeightPx().coerceAtLeast(1)
        val unspec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        val hSpec = View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)

        val testGroup = buildGroup(cells)
        testGroup.measure(unspec, hSpec)
        val singleW = testGroup.measuredWidth.coerceAtLeast(1)
        val repeats = ((screenW * 1.15f) / singleW).toInt().coerceAtLeast(0) + 1
        val groupCells = if (repeats > 1) {
            val expanded = ArrayList<TickerCell>(cells.size * repeats)
            repeat(repeats) { expanded.addAll(cells) }
            expanded
        } else cells

        val groupA = buildGroup(groupCells)
        val groupB = buildGroup(groupCells)
        groupA.measure(unspec, hSpec)
        val groupW = groupA.measuredWidth.coerceAtLeast(screenW)
        track.addView(groupA, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        track.addView(groupB, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        lastGroupWidth = groupW

        // Wait for real layout coordinates so groupB.left - groupA.left is exact to the pixel (zero repeat jump).
        val layoutListener = object : View.OnLayoutChangeListener {
            override fun onLayoutChange(v: View?, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) {
                val stride = (groupB.left - groupA.left).takeIf { it > 40 }
                    ?: groupA.width.takeIf { it > 40 }
                    ?: return
                track.removeOnLayoutChangeListener(this)
                if (pendingLayoutListener === this) pendingLayoutListener = null
                lastGroupWidth = stride
                val frac = savedPhaseFraction
                savedPhaseFraction = 0f
                startAnimation(stride, preservePhase = (frac > 0f), startFraction = frac)
            }
        }
        pendingLayoutListener = layoutListener
        track.addOnLayoutChangeListener(layoutListener)
        track.requestLayout()
        track.post {
            if (pendingLayoutListener === layoutListener) {
                val stride = (groupB.left - groupA.left).takeIf { it > 40 }
                    ?: groupA.measuredWidth.takeIf { it > 40 }
                    ?: groupW
                if (stride > 40) {
                    track.removeOnLayoutChangeListener(layoutListener)
                    pendingLayoutListener = null
                    lastGroupWidth = stride
                    val frac = savedPhaseFraction
                    savedPhaseFraction = 0f
                    startAnimation(stride, preservePhase = (frac > 0f), startFraction = frac)
                }
            }
        }
    }

    private fun buildGroup(cells: List<TickerCell>): LinearLayout {
        val group = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        val textSize = 16.5f * currentScale
        val valSize = 17.5f * currentScale
        val deltaSize = 15.5f * currentScale
        val dotSize = dp((5f * currentScale).roundToInt().coerceAtLeast(4))
        val dotMargin = dp((20f * currentScale).roundToInt().coerceAtLeast(12))
        val itemGap = dp((9f * currentScale).roundToInt().coerceAtLeast(5))

        val badgeColor = palette.accent
        val marketLabelColor = palette.accent
        val dotColor = NativeResourcePool.withAlpha(palette.accent, 0.85f)

        for (cell in cells) {
            val item = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL
                clipChildren = false
                clipToPadding = false
            }
            when (cell.kind) {
                "market" -> {
                    item.addView(tickerText(cell.label, textSize, marketLabelColor, bold = true).apply { tag = "adapt_label" })
                    if (cell.value.isNotEmpty()) {
                        val valTv = tickerText("", valSize, Color.WHITE, bold = true).apply {
                            tag = "adapt_value:${cell.value}"
                            text = formatTickerValueSpannable(cell.value, marketLabelColor)
                        }
                        item.addView(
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
                    item.addView(
                        tickerText(deltaText, deltaSize, deltaColor, bold = true),
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginStart = itemGap
                            gravity = Gravity.CENTER_VERTICAL
                        }
                    )
                }
                "news" -> {
                    if (cell.badge.isNotEmpty()) {
                        val badge = if (cell.badge.startsWith("[")) cell.badge else "[${cell.badge}]"
                        item.addView(tickerText(badge, textSize, badgeColor, bold = true).apply { tag = "adapt_badge" })
                    }
                    item.addView(
                        tickerText(cell.text, textSize, palette.text, bold = true),
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginStart = if (cell.badge.isNotEmpty()) itemGap else 0
                            gravity = Gravity.CENTER_VERTICAL
                        }
                    )
                }
                else -> item.addView(tickerText(cell.text, textSize, palette.text, bold = true))
            }
            group.addView(
                item,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                    gravity = Gravity.CENTER_VERTICAL
                }
            )

            // Screensaver dot: 5px luminous adaptive tint from ColorEngine, margin 0 20px * scale.
            val dot = View(context).apply {
                tag = "adapt_dot"
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(dotColor)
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

    private fun tintExistingTrack(color: Int) {
        val badgeColor = resolveAdaptiveBadgeColor(color)
        val labelColor = resolveAdaptiveLabelColor(color)
        val dotColor = resolveAdaptiveDotColor(color)
        fun walk(v: View) {
            val tagStr = v.tag as? String
            when {
                tagStr == "adapt_badge" -> (v as? TextView)?.setTextColor(badgeColor)
                tagStr == "adapt_label" -> (v as? TextView)?.setTextColor(labelColor)
                tagStr == "adapt_dot" -> (v.background as? GradientDrawable)?.setColor(dotColor)
                tagStr != null && tagStr.startsWith("adapt_value:") -> {
                    val rawVal = tagStr.removePrefix("adapt_value:")
                    (v as? TextView)?.text = formatTickerValueSpannable(rawVal, labelColor)
                }
            }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(track)
    }

    private fun resolveAdaptiveBadgeColor(accent: Int): Int =
        if (palette.accent == accent) palette.accent else accent

    private fun resolveAdaptiveLabelColor(accent: Int): Int =
        if (palette.accent == accent) palette.accent else accent

    private fun resolveAdaptiveDotColor(accent: Int): Int =
        NativeResourcePool.withAlpha(if (palette.accent == accent) palette.accent else accent, 0.85f)

    private fun tickerText(str: String, sizeSp: Float, color: Int, bold: Boolean): TextView =
        TextView(context).apply {
            text = str
            textSize = sizeSp
            typeface = NativeResourcePool.getThmanyahFont(context, if (bold) "bold" else "regular")
            includeFontPadding = true
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 0)
            setTextColor(color)
            setShadowLayer(dpF(2.5f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
            maxLines = 1
            isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
        }

    private fun rescaleRunningAnimation(groupWidthPx: Int) {
        val existing = animator
        if (existing != null && existing.isRunning && existing.duration > 0L) {
            val frac = (existing.currentPlayTime.toFloat() / existing.duration.toFloat()).coerceIn(0f, 1f)
            startAnimation(groupWidthPx, preservePhase = true, startFraction = frac)
        } else {
            startAnimation(groupWidthPx, preservePhase = false)
        }
    }

    private fun startAnimation(groupWidthPx: Int, preservePhase: Boolean = false, startFraction: Float = 0f) {
        if (groupWidthPx <= 40 || currentMode == "hidden") return
        try { animator?.cancel() } catch (_: Throwable) { }
        val speed = speedPx.coerceAtLeast(10f)
        val durationMs = ((groupWidthPx.toFloat() / speed) * 1000f * 2.0f).toLong().coerceAtLeast(8000L)
        val startX = -groupWidthPx.toFloat() + if (preservePhase) groupWidthPx.toFloat() * startFraction else 0f
        track.translationX = startX
        val anim = ObjectAnimator.ofFloat(track, View.TRANSLATION_X, -groupWidthPx.toFloat(), 0f).apply {
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            duration = durationMs
        }
        animator = anim
        anim.start()
        if (preservePhase && startFraction > 0f) {
            try { anim.currentPlayTime = (durationMs * startFraction).toLong() } catch (_: Throwable) { }
        }
    }

    private fun mixRgb(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1f - t) + Color.red(b) * t).roundToInt().coerceIn(0, 255)
        val g = (Color.green(a) * (1f - t) + Color.green(b) * t).roundToInt().coerceIn(0, 255)
        val bl = (Color.blue(a) * (1f - t) + Color.blue(b) * t).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
    }

    fun destroy() {
        pendingLayoutListener?.let { old -> try { track.removeOnLayoutChangeListener(old) } catch (_: Throwable) { } }
        pendingLayoutListener = null
        try { animator?.cancel() } catch (_: Throwable) { }
        animator = null
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density
}
