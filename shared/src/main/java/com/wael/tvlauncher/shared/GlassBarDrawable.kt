package com.wael.tvlauncher.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

/**
 * Bottom bar background: true multi-stop linear gradient (e.g. 0 / 0.70 / 1),
 * a 1dp top hairline only (never a full-size colored layer), and optional
 * hairline vertical dividers at the exact 1/3 and 2/3 boundaries.
 *
 * Uses [LinearGradient] shader directly on [Paint] instead of
 * `GradientDrawable.setColors(int[], float[])` (API 29+) so it works safely on
 * ALL Android TV versions from API 23 (Android 6.0) through API 35 without
 * ever throwing `NoSuchMethodError` on startup.
 */
class GlassBarDrawable(
    private val orientation: GradientDrawable.Orientation,
    fillColors: IntArray,
    positions: FloatArray? = null,
    private val topBorderColor: Int = Color.TRANSPARENT,
    private val topBorderPx: Int = 0,
    private val dividerColor: Int = Color.TRANSPARENT,
    private val dividerWidthPx: Int = 0,
    private val showDividers: Boolean = false,
    private val dividerInsetFraction: Float = 0.14f
) : Drawable() {

    private val colors: IntArray = when {
        fillColors.isEmpty() -> intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT)
        fillColors.size == 1 -> intArrayOf(fillColors[0], fillColors[0])
        else -> fillColors.copyOf()
    }

    private val stops: FloatArray? = if (
        positions != null && positions.size == colors.size
    ) positions.copyOf() else null

    private val hasVisibleFill: Boolean = colors.any { Color.alpha(it) > 0 }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var cachedWidth: Int = -1
    private var cachedHeight: Int = -1
    private var cachedLeft: Int = -1
    private var cachedTop: Int = -1
    private var cachedShader: LinearGradient? = null

    private fun ensureShader(left: Int, top: Int, right: Int, bottom: Int): LinearGradient? {
        if (!hasVisibleFill) return null
        val w = right - left
        val h = bottom - top
        if (w <= 0 || h <= 0) return null
        val existing = cachedShader
        if (existing != null && cachedWidth == w && cachedHeight == h && cachedLeft == left && cachedTop == top) {
            return existing
        }
        val l = left.toFloat()
        val t = top.toFloat()
        val r = right.toFloat()
        val b = bottom.toFloat()
        val (x0, y0, x1, y1) = when (orientation) {
            GradientDrawable.Orientation.TOP_BOTTOM -> floatArrayOf(l, t, l, b)
            GradientDrawable.Orientation.BOTTOM_TOP -> floatArrayOf(l, b, l, t)
            GradientDrawable.Orientation.LEFT_RIGHT -> floatArrayOf(l, t, r, t)
            GradientDrawable.Orientation.RIGHT_LEFT -> floatArrayOf(r, t, l, t)
            GradientDrawable.Orientation.TL_BR -> floatArrayOf(l, t, r, b)
            GradientDrawable.Orientation.TR_BL -> floatArrayOf(r, t, l, b)
            GradientDrawable.Orientation.BL_TR -> floatArrayOf(l, b, r, t)
            GradientDrawable.Orientation.BR_TL -> floatArrayOf(r, b, l, t)
        }
        val lg = LinearGradient(x0, y0, x1, y1, colors, stops, Shader.TileMode.CLAMP)
        cachedShader = lg
        cachedWidth = w
        cachedHeight = h
        cachedLeft = left
        cachedTop = top
        return lg
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return

        val shader = ensureShader(b.left, b.top, b.right, b.bottom)
        if (shader != null) {
            fillPaint.shader = shader
            canvas.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), fillPaint)
        }

        if (topBorderPx > 0 && Color.alpha(topBorderColor) > 0) {
            linePaint.color = topBorderColor
            canvas.drawRect(
                b.left.toFloat(),
                b.top.toFloat(),
                b.right.toFloat(),
                (b.top + topBorderPx).toFloat(),
                linePaint
            )
        }

        if (showDividers && dividerWidthPx > 0 && Color.alpha(dividerColor) > 0) {
            linePaint.color = dividerColor
            val inset = (b.height() * dividerInsetFraction).toInt()
            val top = (b.top + inset).toFloat()
            val bottom = (b.bottom - inset).toFloat()
            val half = dividerWidthPx / 2f
            for (i in 1..2) {
                val cx = b.left + (b.width() * i) / 3f
                canvas.drawRect(cx - half, top, cx + half, bottom, linePaint)
            }
        }
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        linePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        linePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
