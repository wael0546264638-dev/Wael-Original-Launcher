package com.wael.tvlauncher.screensaver

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom Canvas analog clock view supporting both:
 * - analog-simple (minimalist dial + glowing hands)
 * - analog-classic (Arabic Eastern numerals ١٢ / ٣ / ٦ / ٩ + detailed ticks)
 */
class AnalogClockView(context: Context) : View(context) {
    var isClassic: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var accentColor: Int = Color.rgb(56, 189, 248)
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var clockTypeface: Typeface = Typeface.DEFAULT_BOLD
        set(value) {
            field = value
            numPaint.typeface = value
            invalidate()
        }

    private var hours: Int = 12
    private var minutes: Int = 0
    private var seconds: Int = 0

    private val dialBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val dialStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        color = Color.argb(225, 245, 248, 255)
    }

    fun setTime(hour24: Int, minute: Int, second: Int) {
        hours = hour24
        minutes = minute
        seconds = second
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 0f) return
        val cx = width / 2f
        val cy = height / 2f
        val r = size * 0.45f
        val s = size / 200f

        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        // Subtle dark glass dial
        dialBgPaint.color = Color.argb(120, 12, 18, 30)
        canvas.drawCircle(cx, cy, r, dialBgPaint)

        dialStrokePaint.strokeWidth = 2.5f * s
        dialStrokePaint.color = Color.argb(150, ar, ag, ab)
        canvas.drawCircle(cx, cy, r, dialStrokePaint)

        // Ticks: 12 hour ticks, 48 minute ticks
        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            if (!isClassic && !isHour) continue
            val rad = Math.toRadians((i * 6).toDouble())
            val inner = if (isHour) r * 0.80f else r * 0.87f
            val outer = r * 0.93f
            tickPaint.strokeWidth = if (isHour) 2.6f * s else 1.2f * s
            tickPaint.color = if (isHour) Color.argb(215, 240, 246, 255) else Color.argb(110, 200, 215, 235)
            canvas.drawLine(
                cx + (inner * sin(rad)).toFloat(),
                cy - (inner * cos(rad)).toFloat(),
                cx + (outer * sin(rad)).toFloat(),
                cy - (outer * cos(rad)).toFloat(),
                tickPaint
            )
        }

        // Arabic numerals on classic face
        if (isClassic) {
            numPaint.textSize = 15f * s
            val labels = arrayOf("١٢", "٣", "٦", "٩")
            val posRadius = r * 0.65f
            val fm = numPaint.fontMetrics
            val baselineOffset = -(fm.ascent + fm.descent) / 2f
            for (idx in 0 until 4) {
                val rad = Math.toRadians((idx * 90).toDouble())
                val nx = cx + (posRadius * sin(rad)).toFloat()
                val ny = cy - (posRadius * cos(rad)).toFloat() + baselineOffset
                canvas.drawText(labels[idx], nx, ny, numPaint)
            }
        }

        // Angles
        val hDeg = ((hours % 12) + minutes / 60f) * 30f
        val mDeg = (minutes + seconds / 60f) * 6f
        val sDeg = seconds * 6f

        // Hour hand
        val hRad = Math.toRadians(hDeg.toDouble())
        handPaint.strokeWidth = 5.2f * s
        handPaint.color = Color.WHITE
        canvas.drawLine(
            cx,
            cy,
            cx + (r * 0.50f * sin(hRad)).toFloat(),
            cy - (r * 0.50f * cos(hRad)).toFloat(),
            handPaint
        )

        // Minute hand
        val mRad = Math.toRadians(mDeg.toDouble())
        handPaint.strokeWidth = 3.4f * s
        handPaint.color = Color.rgb(232, 240, 252)
        canvas.drawLine(
            cx,
            cy,
            cx + (r * 0.72f * sin(mRad)).toFloat(),
            cy - (r * 0.72f * cos(mRad)).toFloat(),
            handPaint
        )

        // Second hand (accent)
        val sRad = Math.toRadians(sDeg.toDouble())
        handPaint.strokeWidth = 1.8f * s
        handPaint.color = accentColor
        canvas.drawLine(
            cx - (r * 0.16f * sin(sRad)).toFloat(),
            cy + (r * 0.16f * cos(sRad)).toFloat(),
            cx + (r * 0.80f * sin(sRad)).toFloat(),
            cy - (r * 0.80f * cos(sRad)).toFloat(),
            handPaint
        )

        // Center cap
        capPaint.color = accentColor
        canvas.drawCircle(cx, cy, 4.8f * s, capPaint)
    }
}
