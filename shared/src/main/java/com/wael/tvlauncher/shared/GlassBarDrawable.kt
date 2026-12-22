package com.wael.tvlauncher.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

/**
 * Bottom bar background: true BOTTOM_TOP dark glass gradient with gradient stops
 * (0 / 0.70 / 1), a 1dp top hairline only (never a full-size colored layer), and
 * optional hairline vertical dividers at the exact 1/3 and 2/3 boundaries.
 */
class GlassBarDrawable(
    orientation: GradientDrawable.Orientation,
    fillColors: IntArray,
    positions: FloatArray? = null,
    private val topBorderColor: Int = Color.TRANSPARENT,
    private val topBorderPx: Int = 0,
    private val dividerColor: Int = Color.TRANSPARENT,
    private val dividerWidthPx: Int = 0,
    private val showDividers: Boolean = false,
    private val dividerInsetFraction: Float = 0.14f
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill: GradientDrawable = GradientDrawable().apply {
        gradientType = GradientDrawable.LINEAR_GRADIENT
        this.orientation = orientation
        if (positions != null && positions.size == fillColors.size) {
            setColors(fillColors, positions)
        } else {
            setColors(fillColors)
        }
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return

        fill.bounds = b
        fill.draw(canvas)

        paint.style = Paint.Style.FILL
        if (topBorderPx > 0 && Color.alpha(topBorderColor) > 0) {
            paint.color = topBorderColor
            canvas.drawRect(
                b.left.toFloat(),
                b.top.toFloat(),
                b.right.toFloat(),
                (b.top + topBorderPx).toFloat(),
                paint
            )
        }

        if (showDividers && dividerWidthPx > 0 && Color.alpha(dividerColor) > 0) {
            paint.color = dividerColor
            val inset = (b.height() * dividerInsetFraction).toInt()
            val top = (b.top + inset).toFloat()
            val bottom = (b.bottom - inset).toFloat()
            val half = dividerWidthPx / 2f
            for (i in 1..2) {
                val cx = b.left + (b.width() * i) / 3f
                canvas.drawRect(cx - half, top, cx + half, bottom, paint)
            }
        }
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
