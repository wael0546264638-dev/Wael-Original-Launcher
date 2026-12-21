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
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Native rendering of the screensaver bottom info bar (.compact-info-bar.is-glass / .ss-info-card)
 * with exact top-only border, adaptive glass tint, SVG-matching slot icons, and zero excess gap above ticker.
 */
class NativeScreensaverInfoBar(private val context: Context) {

    val view: LinearLayout

    private val sp: SharedPreferences get() = SettingsStore.prefs(context)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var accentColor: Int = SettingsStore.resolveAccentColor(context)
    private var lastItemsJson: String = ""

    init {
        view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(7), dp(24), dp(6))
            clipChildren = false
            clipToPadding = false
        }
        applySettingsImpl()
    }

    fun setAccentColor(color: Int) {
        mainHandler.post {
            if (accentColor != color) {
                accentColor = color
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
        val show = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        view.visibility = if (show) View.VISIBLE else View.GONE

        val alpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_COMPACTBARALPHA, 0.78f).coerceIn(0f, 1f)
        val isGlass = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_COMPACTBARGLASS, true)
        val isNoBlur = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_COMPACTBARNOBLUR, false)
        val pull = SettingsStore.getFloatSafely(s, SettingsStore.KEY_COLORPULLDEGREE, 1.0f).coerceIn(0f, 2f)

        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)
        val midRgb = tintDarkGlass(accentColor, 0.14f * pull)
        val botRgb = mixRgb(Color.rgb(8, 12, 24), accentColor, (0.08f * pull).coerceIn(0f, 0.25f))

        view.background = when {
            isNoBlur -> topBorderOnlyDrawable(
                fill = GradientDrawable().apply { setColor(Color.TRANSPARENT) },
                borderColor = Color.argb(133, ar, ag, ab),
                borderPx = dp(1)
            )
            isGlass -> {
                val borderRgb = mixRgb(Color.WHITE, accentColor, 0.35f)
                topBorderOnlyDrawable(
                    fill = GradientDrawable().apply {
                        orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        gradientType = GradientDrawable.LINEAR_GRADIENT
                        colors = intArrayOf(
                            Color.argb((alpha.coerceAtLeast(0.25f) * 0.17f * 255f).roundToInt().coerceIn(0, 255), 255, 255, 255),
                            Color.argb((alpha * 0.78f * 255f).roundToInt().coerceIn(0, 255), Color.red(midRgb), Color.green(midRgb), Color.blue(midRgb)),
                            Color.argb((alpha * 255f).roundToInt().coerceIn(0, 255), Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb))
                        )
                    },
                    borderColor = Color.argb(((0.24f + 0.12f * alpha) * 255f).roundToInt().coerceIn(0, 255), Color.red(borderRgb), Color.green(borderRgb), Color.blue(borderRgb)),
                    borderPx = dp(1)
                )
            }
            else -> {
                val darkGlass = tintDarkGlass(accentColor, 0.12f * pull)
                topBorderOnlyDrawable(
                    fill = GradientDrawable().apply {
                        orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        gradientType = GradientDrawable.LINEAR_GRADIENT
                        colors = intArrayOf(
                            Color.argb((alpha * 0.42f * 255f).roundToInt().coerceIn(0, 255), Color.red(darkGlass), Color.green(darkGlass), Color.blue(darkGlass)),
                            Color.argb((alpha * 255f).roundToInt().coerceIn(0, 255), Color.red(botRgb), Color.green(botRgb), Color.blue(botRgb))
                        )
                    },
                    borderColor = Color.argb(90, ar, ag, ab),
                    borderPx = dp(1)
                )
            }
        }
    }

    fun updateItems(jsonArrayString: String?) {
        val raw = jsonArrayString ?: "[]"
        mainHandler.post { updateItemsImpl(raw) }
    }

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
        if (items.isEmpty()) return
        lastItemsJson = jsonArrayString

        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        view.removeAllViews()
        items.forEachIndexed { idx, o ->
            if (idx > 0) {
                val divider = View(context).apply {
                    setBackgroundColor(Color.argb(46, 255, 255, 255))
                }
                view.addView(
                    divider,
                    LinearLayout.LayoutParams(dp(1), dp(34)).apply {
                        leftMargin = dp(10)
                        rightMargin = dp(10)
                        gravity = Gravity.CENTER_VERTICAL
                    }
                )
            }

            val slotType = o.optString("t", when (idx) { 0 -> "prayer"; 1 -> "islamicEvents"; else -> "match" })
            val label = o.optString("l", "")
            val value = o.optString("v", "")
            val sub = o.optString("s", "")

            val item = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(8), 0)
            }

            val icon = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(19), dp(19)).apply { marginEnd = dp(9) }
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageDrawable(SvgSlotIconDrawable(slotType, accentColor))
            }

            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.START
            }
            val labelTv = TextView(context).apply {
                text = label
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setTextColor(Color.argb(235, ar, ag, ab))
                setShadowLayer(dpF(3f), 0f, dpF(1f), Color.argb(145, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val valueTv = TextView(context).apply {
                text = value
                textSize = 15.5f
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setTextColor(Color.WHITE)
                setShadowLayer(dpF(4f), 0f, dpF(1f), Color.argb(160, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val subTv = TextView(context).apply {
                text = sub
                textSize = 10.5f
                includeFontPadding = false
                setTextColor(Color.argb(185, 241, 245, 249))
                setShadowLayer(dpF(3f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                visibility = if (sub.isNotBlank()) View.VISIBLE else View.GONE
            }
            col.addView(labelTv)
            col.addView(valueTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })
            col.addView(subTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(1) })

            item.addView(icon)
            item.addView(col)
            view.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun topBorderOnlyDrawable(fill: Drawable, borderColor: Int, borderPx: Int): LayerDrawable {
        val borderLayer = GradientDrawable().apply { setColor(borderColor) }
        return LayerDrawable(arrayOf(borderLayer, fill)).apply {
            setLayerInset(1, 0, borderPx, 0, 0)
        }
    }

    private fun tintDarkGlass(color: Int, rawRatio: Float): Int {
        val ratio = rawRatio.coerceIn(0f, 0.45f)
        val r = (22 * (1f - ratio) + Color.red(color) * ratio).roundToInt().coerceIn(0, 255)
        val g = (28 * (1f - ratio) + Color.green(color) * ratio).roundToInt().coerceIn(0, 255)
        val b = (42 * (1f - ratio) + Color.blue(color) * ratio).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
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
