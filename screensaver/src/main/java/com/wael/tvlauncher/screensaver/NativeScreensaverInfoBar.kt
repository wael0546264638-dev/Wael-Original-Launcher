package com.wael.tvlauncher.screensaver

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
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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
 * Native rendering of the screensaver bottom info bar, 1:1 with the web ambient cards:
 * always-on glass gradient (BOTTOM_TOP), true 0-100% transparency, large fonts from CSS
 * clamp() values, right/center/left slot order, and a toggleable vertical divider.
 */
class NativeScreensaverInfoBar(private val context: Context) {

    val view: LinearLayout

    private val sp: SharedPreferences get() = SettingsStore.prefs(context)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var accentColor: Int = SettingsStore.resolveAccentColor(context)
    private var palette: SettingsStore.AdaptivePalette = SettingsStore.resolveAdaptivePalette(context)
    private var lastItemsJson: String = ""
    private var lastDividers: Boolean = true
    private var lastStyleSig: String = ""

    private fun screenH(): Float = context.resources.displayMetrics.heightPixels / context.resources.displayMetrics.density
    private fun screenW(): Float = context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density
    private fun clampPx(min: Float, value: Float, max: Float): Int = value.coerceIn(min, max).roundToInt()

    private fun clampH(min: Float, vh: Float, max: Float): Int = dp(clampPx(min, (screenH() * vh), max))
    private fun clampW(min: Float, vw: Float, max: Float): Int = dp(clampPx(min, (screenW() * vw), max))

    init {
        view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            // Bottom padding is tiny so the bar touches the ticker at 0dp.
            setPadding(clampW(16f, 0.03f, 44f), clampH(8f, 0.014f, 16f), clampW(16f, 0.03f, 44f), dp(2))
        }
        applySettingsImpl()
    }

    fun setAccentColor(color: Int) {
        mainHandler.post {
            val nextPal = SettingsStore.resolveAdaptivePalette(context)
            if (accentColor != color || palette != nextPal) {
                accentColor = color
                palette = nextPal
                applySettingsImpl()
                if (lastItemsJson.isNotEmpty()) {
                    val cached = lastItemsJson
                    lastItemsJson = ""
                    updateItemsImpl(cached)
                }
            }
        }
    }

    fun applySettings() {
        mainHandler.post { applySettingsImpl() }
    }

    private fun applySettingsImpl() {
        val s = sp
        accentColor = SettingsStore.resolveAccentColor(context)
        palette = SettingsStore.resolveAdaptivePalette(context)
        val show = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        view.visibility = if (show) View.VISIBLE else View.GONE

        val alpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_SCREENSAVERINFOBARALPHA, 0.82f).coerceIn(0f, 1f)
        val barStyle = SettingsStore.resolveSsInfoBarStyle(s)
        val dividersOn = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SCREENSAVERINFOBARDIVIDERS, true)
        val noBlur = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SCREENSAVERINFOBARNOBLUR, false)
        val pull = SettingsStore.getFloatSafely(s, SettingsStore.KEY_SCREENSAVERINFOBARCOLORPULL, 0.0f).coerceIn(0f, 1f)
        if (dividersOn != lastDividers) {
            lastDividers = dividersOn
            if (lastItemsJson.isNotEmpty()) {
                val cached = lastItemsJson
                lastItemsJson = ""
                updateItemsImpl(cached)
            }
        }

        val styleSig = "$alpha|$barStyle|$dividersOn|$noBlur|$pull|$accentColor|${palette.panel}|${palette.accent}"
        if (styleSig == lastStyleSig && view.background != null) return
        lastStyleSig = styleSig

        view.setPadding(
            clampW(16f, 0.03f, 44f),
            clampH(8f, 0.014f, 16f),
            clampW(16f, 0.03f, 44f),
            dp(2)
        )

        val fullyTransparent = noBlur || alpha <= 0.004f
        val effectiveDividers = dividersOn && !fullyTransparent
        val dividerColor = if (effectiveDividers) NativeResourcePool.withAlpha(palette.accent, 0.24f) else Color.TRANSPARENT

        view.background = when {
            fullyTransparent -> GlassBarDrawable(
                orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                fillColors = intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT),
                positions = floatArrayOf(0f, 0.70f, 1f),
                topBorderColor = Color.TRANSPARENT,
                topBorderPx = dp(1),
                dividerColor = dividerColor,
                dividerWidthPx = dp(1),
                showDividers = effectiveDividers,
                dividerInsetFraction = 0.20f
            )
            barStyle == "dark-glass" -> {
                // التدرج الزجاجي الأسود الداكن (الافتراضي): أسود زجاجي كثيف في الأسفل خلف النصوص، أخف في الوسط، وأكثر شفافية في الأعلى
                val aBot = (alpha * 255f).roundToInt().coerceIn(0, 255)
                val aMid = (alpha * 0.58f * 255f).roundToInt().coerceIn(0, 255)
                val aTop = (alpha * 0.14f * 255f).roundToInt().coerceIn(0, 255)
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
                    showDividers = effectiveDividers,
                    dividerInsetFraction = 0.20f
                )
            }
            barStyle == "glass" -> {
                val aInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
                val botRgb = mixRgb(palette.panel, palette.accent, 0.10f * pull)
                val midRgb = mixRgb(palette.panel, palette.accent, 0.22f * pull)
                val topRgb = mixRgb(mixRgb(palette.panel, palette.accent, 0.36f * pull), Color.WHITE, 0.14f)
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aInt, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb((alpha * 0.78f * 255f).roundToInt().coerceIn(0, 255), Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb((alpha * 0.52f * 255f).roundToInt().coerceIn(0, 255), Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.68f, 1f),
                    topBorderColor = NativeResourcePool.withAlpha(palette.accent, 0.24f),
                    topBorderPx = dp(1),
                    dividerColor = dividerColor,
                    dividerWidthPx = dp(1),
                    showDividers = effectiveDividers,
                    dividerInsetFraction = 0.20f
                )
            }
            else -> {
                val aInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
                val botRgb = mixRgb(palette.panel, palette.accent, 0.14f * pull)
                val midRgb = mixRgb(palette.panel, palette.accent, 0.26f * pull)
                val topRgb = mixRgb(palette.tile, palette.accent, 0.34f * pull)
                GlassBarDrawable(
                    orientation = GradientDrawable.Orientation.BOTTOM_TOP,
                    fillColors = intArrayOf(
                        Color.argb(aInt, Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb)),
                        Color.argb(aInt, Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                        Color.argb(aInt, Color.red(topRgb), Color.green(topRgb), Color.blue(topRgb))
                    ),
                    positions = floatArrayOf(0f, 0.68f, 1f),
                    topBorderColor = NativeResourcePool.withAlpha(palette.accent, (0.18f + 0.24f * pull).coerceIn(0.16f, 0.45f)),
                    topBorderPx = dp(1),
                    dividerColor = dividerColor,
                    dividerWidthPx = dp(1),
                    showDividers = effectiveDividers,
                    dividerInsetFraction = 0.20f
                )
            }
        }
        try { view.elevation = 0f; view.translationZ = 0f } catch (_: Throwable) { }
    }

    /** Synchronously populate cached items at frame 0 before WebView loads. */
    fun hydrateItemsNow(jsonArrayString: String?) {
        val raw = jsonArrayString ?: return
        if (raw.length <= 2) return
        updateItemsImpl(raw)
    }

    fun updateItems(jsonArrayString: String?) {
        val raw = jsonArrayString ?: "[]"
        if (raw.length > 2) SettingsStore.saveNativeSsInfoJson(context, raw)
        mainHandler.post { updateItemsImpl(raw) }
    }

    private var lastLayoutSig: String = ""

    private fun updateItemsImpl(jsonArrayString: String) {
        if (jsonArrayString == lastItemsJson) return
        val items = mutableListOf<JSONObject>()
        try {
            val arr = JSONArray(jsonArrayString)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i)
                if (o != null) items.add(o)
            }
        } catch (_: Throwable) { }
        lastItemsJson = jsonArrayString

        if (items.isEmpty()) {
            lastLayoutSig = ""
            view.removeAllViews()
            return
        }

        val layoutSig = "${items.size}|$accentColor|${palette.accent}|${palette.text}|${palette.sub}|" +
            items.mapIndexed { idx, o ->
                o.optString("t", when (idx) { 0 -> "prayer"; 1 -> "islamicEvents"; else -> "match" })
            }.joinToString(",")

        if (layoutSig == lastLayoutSig && view.childCount == items.size) {
            for (idx in items.indices) {
                val o = items[idx]
                val item = view.getChildAt(idx) as? LinearLayout ?: continue
                val col = item.getChildAt(1) as? LinearLayout ?: continue
                val labelTv = col.getChildAt(0) as? TextView
                val valueTv = col.getChildAt(1) as? TextView
                val subTv = col.getChildAt(2) as? TextView
                val label = o.optString("l", "")
                val value = o.optString("v", "")
                val sub = o.optString("s", "")
                if (labelTv != null && labelTv.text.toString() != label) labelTv.text = label
                if (valueTv != null && valueTv.text.toString() != value) valueTv.text = value
                if (subTv != null) {
                    if (subTv.text.toString() != sub) subTv.text = sub
                    val wantSubVis = if (sub.isNotBlank()) View.VISIBLE else View.INVISIBLE
                    if (subTv.visibility != wantSubVis) subTv.visibility = wantSubVis
                }
            }
            return
        }

        lastLayoutSig = layoutSig
        view.removeAllViews()

        val labelTf = NativeResourcePool.getThmanyahFont(context, "medium")
        val valueTf = NativeResourcePool.getThmanyahFont(context, "bold")
        val subTf = NativeResourcePool.getThmanyahFont(context, "regular")

        val labelSize = clampPx(10.5f, screenH() * 0.0135f, 13.5f).toFloat()
        val valueSize = clampPx(14f, screenH() * 0.02f, 21f).toFloat()
        val subSize = clampPx(10.5f, screenH() * 0.013f, 13f).toFloat()
        val iconSize = clampH(15f, 0.019f, 21f)
        val itemGap = clampW(8f, 0.01f, 14f)
        val itemPad = clampW(8f, 0.01f, 14f)

        items.forEachIndexed { idx, o ->
            // First slot pinned to far right, second exact center, third far left.
            val itemGravity = when {
                idx == 0 -> Gravity.START
                idx == items.size - 1 -> Gravity.END
                else -> Gravity.CENTER
            }

            val slotType = o.optString("t", when (idx) { 0 -> "prayer"; 1 -> "islamicEvents"; else -> "match" })
            val label = o.optString("l", "")
            val value = o.optString("v", "")
            val sub = o.optString("s", "")

            val item = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL or itemGravity
                setPadding(itemPad, 0, itemPad, 0)
            }

            val icon = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply { marginEnd = itemGap }
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageDrawable(SvgSlotIconDrawable(slotType, palette.accent))
                alpha = 0.92f
            }

            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = itemGravity
            }
            val labelTv = TextView(context).apply {
                text = label
                textSize = labelSize
                typeface = labelTf
                includeFontPadding = true
                setTextColor(palette.accent)
                setShadowLayer(dpF(5f), 0f, dpF(2f), Color.argb(158, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val valueTv = TextView(context).apply {
                text = value
                textSize = valueSize
                typeface = valueTf
                includeFontPadding = true
                setTextColor(palette.text)
                setShadowLayer(dpF(5f), 0f, dpF(2f), Color.argb(158, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val subTv = TextView(context).apply {
                text = sub
                textSize = subSize
                typeface = subTf
                includeFontPadding = true
                setTextColor(palette.sub)
                setShadowLayer(dpF(5f), 0f, dpF(2f), Color.argb(158, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                visibility = if (sub.isNotBlank()) View.VISIBLE else View.INVISIBLE
            }
            col.addView(labelTv)
            col.addView(valueTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })
            col.addView(subTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })

            item.addView(icon)
            item.addView(col)
            // Equal thirds: first at far right, second exact center, third far left (RTL order).
            view.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun mixRgb(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1f - t) + Color.red(b) * t).roundToInt().coerceIn(0, 255)
        val g = (Color.green(a) * (1f - t) + Color.green(b) * t).roundToInt().coerceIn(0, 255)
        val bl = (Color.blue(a) * (1f - t) + Color.blue(b) * t).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density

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
