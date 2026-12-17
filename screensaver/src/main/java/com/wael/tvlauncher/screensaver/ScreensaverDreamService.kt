package com.wael.tvlauncher.screensaver

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.service.dreams.DreamService
import android.view.KeyEvent
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

class ScreensaverDreamService : DreamService() {
    private var host: ScreensaverViewHost? = null
    private var hostView: View? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true

        val viewHost = ScreensaverViewHost(
            context = this,
            onRequestExit = { finish() },
            onSetScreenBright = { bright ->
                try { setScreenBright(bright) } catch (_: Throwable) { }
            }
        )
        host = viewHost
        val v = viewHost.createView()
        hostView = v
        setContentView(v)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        hostView?.requestFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDetachedFromWindow() {
        host?.destroy()
        hostView = null
        host = null
        super.onDetachedFromWindow()
    }
}

/** Animated, colored weather symbol for the screensaver capsule (matches icons.js states). */
class AnimatedWeatherIconView(context: android.content.Context) : View(context) {
    private var weatherCode: Int = 1
    private var isNight: Boolean = false
    private var phase: Float = 0f
    private var animator: ValueAnimator? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val cutPath = Path()
    private val rect = RectF()

    fun setWeather(code: Int, night: Boolean) {
        if (weatherCode == code && isNight == night) return
        weatherCode = code
        isNight = night
        invalidate()
    }

    fun startAnim() {
        if (animator != null) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 4200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = (it.animatedValue as Float)
                invalidate()
            }
            start()
        }
    }

    fun stopAnim() {
        try { animator?.cancel() } catch (_: Throwable) { }
        animator = null
    }

    override fun onDetachedFromWindow() {
        stopAnim()
        super.onDetachedFromWindow()
    }

    private fun drawSun(c: Canvas, cx: Float, cy: Float, r: Float, s: Float, rot: Float) {
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(251, 191, 36)
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.4f * s
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.rgb(253, 224, 71)
        val base = rot * 360f
        for (i in 0 until 8) {
            val a = Math.toRadians((i * 45 + base).toDouble())
            c.drawLine(
                (cx + cos(a) * (r + 3.2f * s)).toFloat(),
                (cy + sin(a) * (r + 3.2f * s)).toFloat(),
                (cx + cos(a) * (r + 7.0f * s)).toFloat(),
                (cy + sin(a) * (r + 7.0f * s)).toFloat(),
                paint
            )
        }
    }

    private fun drawMoon(c: Canvas, cx: Float, cy: Float, r: Float, pulse: Float) {
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(196, 181, 253)
        path.reset()
        path.addCircle(cx, cy, r, Path.Direction.CW)
        cutPath.reset()
        cutPath.addCircle(cx + r * 0.45f, cy - r * 0.25f, r * 0.85f, Path.Direction.CW)
        path.op(cutPath, Path.Op.DIFFERENCE)
        paint.alpha = (205 + (pulse * 50).toInt()).coerceAtMost(255)
        c.drawPath(path, paint)
        paint.alpha = 255
    }

    private fun drawCloud(c: Canvas, cx: Float, cy: Float, s: Float, color: Int, bloom: Float) {
        paint.style = Paint.Style.FILL
        paint.color = color
        rect.set(cx - 13 * s, cy - 2 * s, cx + 14 * s, cy + 9 * s)
        c.drawRoundRect(rect, 6 * s, 6 * s, paint)
        c.drawCircle(cx - 5 * s + bloom, cy - 3 * s, 7.5f * s, paint)
        c.drawCircle(cx + 4 * s + bloom, cy - 6 * s, 8.5f * s, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sz = minOf(width, height).toFloat()
        if (sz <= 0f) return
        val s = sz / 48f
        val cx = width / 2f
        val cy = height / 2f
        val t = phase * 2f * Math.PI.toFloat()
        val drift = kotlin.math.sin(t) * 1.3f * s
        val bob = kotlin.math.sin(t * 2f) * 0.9f * s
        val pulse = (kotlin.math.sin(t * 1.5f) + 1f) / 2f

        when (weatherCode) {
            0 -> {
                if (isNight) drawMoon(canvas, cx, cy + bob, 11f * s, pulse)
                else drawSun(canvas, cx, cy, 8.5f * s, s, phase)
            }
            1, 2 -> {
                if (isNight) drawMoon(canvas, cx + 6f * s, cy - 7f * s + bob, 8f * s, pulse)
                else drawSun(canvas, cx + 7f * s, cy - 8f * s, 6.2f * s, s, phase)
                drawCloud(canvas, cx - 2f * s + drift, cy + 4f * s, s, Color.rgb(235, 241, 250), drift * 0.4f)
            }
            45, 48 -> {
                drawCloud(canvas, cx + drift * 0.6f, cy - 4f * s, s, Color.rgb(203, 213, 225), drift * 0.4f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.4f * s
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.rgb(148, 163, 184)
                canvas.drawLine(cx - 14 * s, cy + 10 * s, cx + 14 * s, cy + 10 * s, paint)
                canvas.drawLine(cx - 10 * s, cy + 16 * s, cx + 10 * s, cy + 16 * s, paint)
            }
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> {
                drawCloud(canvas, cx + drift * 0.6f, cy - 5f * s, s, Color.rgb(203, 213, 225), drift * 0.4f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.6f * s
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.rgb(96, 165, 250)
                for (i in 0 until 3) {
                    val fall = ((phase * 2f + i * 0.33f) % 1f)
                    val x = cx + (-8f + i * 8f) * s
                    val y = cy + (3f + fall * 13f) * s
                    canvas.drawLine(x, y, x - 3f * s, y + 7f * s, paint)
                }
            }
            71, 73, 75, 77, 85, 86 -> {
                drawCloud(canvas, cx + drift * 0.6f, cy - 5f * s, s, Color.rgb(226, 232, 240), drift * 0.4f)
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                for (i in 0 until 3) {
                    val fall = ((phase * 1.4f + i * 0.33f) % 1f)
                    canvas.drawCircle(cx + (-8f + i * 8f) * s, cy + (5f + fall * 10f) * s, 2.2f * s, paint)
                }
            }
            95, 96, 99 -> {
                drawCloud(canvas, cx + drift * 0.4f, cy - 6f * s, s, Color.rgb(148, 163, 184), drift * 0.4f)
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(250, 204, 21)
                paint.alpha = (170 + (pulse * 85).toInt()).coerceAtMost(255)
                path.reset()
                path.moveTo(cx + 2f * s, cy + 2f * s)
                path.lineTo(cx - 5f * s, cy + 11f * s)
                path.lineTo(cx + 1f * s, cy + 11f * s)
                path.lineTo(cx - 3f * s, cy + 20f * s)
                path.lineTo(cx + 7f * s, cy + 8f * s)
                path.lineTo(cx + 1f * s, cy + 8f * s)
                path.close()
                canvas.drawPath(path, paint)
                paint.alpha = 255
            }
            else -> drawCloud(canvas, cx + drift, cy, s, Color.rgb(226, 232, 240), drift * 0.4f)
        }
    }
}
