package com.wael.tvlauncher.livewallpapers

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Random
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 60fps Live Physics Wallpapers Add-on for Android TV
 * (100% Native Kotlin Canvas + Optional Online Video Overlay, ZERO WebView).
 *
 * Renders 5 rich animated ambient scenes instantaneously at 0ms:
 * 0) Fireplace — multi-layer Bezier flames, glowing logs, rising embers
 * 1) Ocean Waves — sunset sky, shimmering sun reflection, 5 parallax foam waves
 * 2) Rain on Glass — nocturnal bokeh lights, streaks, sliding beaded drops
 * 3) Forest Waterfall — emerald canyon, animated cascades, rising mist clouds
 * 4) Starry Sky & Meteors — aurora ribbons, twinkling stars, moon halo, shooting stars
 */
class LiveWallpapersActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()

    private lateinit var liveCanvas: LiveSceneView
    private lateinit var videoView: VideoView
    private lateinit var scrimView: View
    private lateinit var hudContainer: LinearLayout
    private lateinit var statusTv: TextView
    private lateinit var soundBtn: TextView
    private lateinit var timerBtn: TextView
    private lateinit var screenOffOverlay: View

    private var hudVisible = true
    private var isScreenOff = false
    private var ambientPlayer: MediaPlayer? = null
    private var sleepDeadlineMs = 0L

    private val timerChoicesMin = listOf(0, 15, 30, 60, 90)
    private var timerIdx = 0

    private val officialUserAgent =
        "WaelTVLauncherLiveWallpapers/1.0 (https://github.com/wael0546264638-dev/Wael-Original-Launcher)"

    private data class SceneItem(
        val title: String,
        val canvasMode: Int, // 0=fireplace, 1=ocean, 2=rain, 3=waterfall, 4=stars
        val videoUrls: List<String>,
        val audioIdx: Int,
        val wikiQuery: String
    )

    private val curatedScenes = mutableListOf(
        SceneItem(
            "🔥 مدفأة شتوية دافئة",
            canvasMode = 0,
            videoUrls = listOf("https://archive.org/download/CozyFireplace1Hour/Cozy%20Fireplace.mp4"),
            audioIdx = 1,
            wikiQuery = "fireplace fire burning"
        ),
        SceneItem(
            "🌊 أمواج المحيط الهادئة",
            canvasMode = 1,
            videoUrls = emptyList(),
            audioIdx = 2,
            wikiQuery = "ocean waves sunset"
        ),
        SceneItem(
            "🌧️ مطر هادئ على النافذة",
            canvasMode = 2,
            videoUrls = emptyList(),
            audioIdx = 3,
            wikiQuery = "rain drops window"
        ),
        SceneItem(
            "🌿 شلالات الغابة الخضراء",
            canvasMode = 3,
            videoUrls = emptyList(),
            audioIdx = 4,
            wikiQuery = "waterfall forest river"
        ),
        SceneItem(
            "🌌 سماء الليل والنجوم والشهب",
            canvasMode = 4,
            videoUrls = emptyList(),
            audioIdx = 0,
            wikiQuery = "aurora milky way stars"
        )
    )
    private var sceneIdx = 0
    private var sceneBtns = mutableListOf<TextView>()

    private data class AmbientAudio(val label: String, val url: String?)
    private val audioOptions = listOf(
        AmbientAudio("🔇 بدون صوت", null),
        AmbientAudio("🔥 صوت المدفأة", "https://actions.google.com/sounds/v1/ambiences/fire.ogg"),
        AmbientAudio("🌊 أمواج البحر", "https://actions.google.com/sounds/v1/water/waves_crashing_on_rock_beach.ogg"),
        AmbientAudio("🌧️ صوت المطر", "https://actions.google.com/sounds/v1/weather/rain_heavy_loud.ogg"),
        AmbientAudio("🌿 نسيم الغابة", "https://actions.google.com/sounds/v1/ambiences/forest_morning.ogg"),
        AmbientAudio("📻 إذاعة القرآن", "https://stream.radiojar.com/8s5u5tpdtwzuv")
    )
    private var activeAudioIdx = 0

    // ------------------------------------------------------------------
    // 60FPS NATIVE CANVAS PHYSICS ENGINE (0ms Instant Start, ZERO Blue Screen)
    // ------------------------------------------------------------------
    private class LiveSceneView(context: Context) : View(context) {
        private val rng = Random()
        private var mode = 0
        private var paused = false
        private var lastMs = System.nanoTime() / 1_000_000L
        private var t = 0f

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()

        // Particles
        private class Spark(var x: Float, var y: Float, var vy: Float, var vx: Float, var life: Float, var size: Float)
        private class RainDrop(var x: Float, var y: Float, var speed: Float, var r: Float, var tail: Float)
        private class Mist(var x: Float, var y: Float, var r: Float, var speed: Float, var alpha: Int)
        private class Star(val x: Float, val y: Float, val r: Float, val phase: Float)
        private class Meteor(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float)
        private class Bokeh(val x: Float, val y: Float, val r: Float, val color: Int)

        private val sparks = Array(65) { Spark(rng.nextFloat(), rng.nextFloat(), 0.14f + rng.nextFloat() * 0.25f, (rng.nextFloat() - 0.5f) * 0.06f, rng.nextFloat(), 2f + rng.nextFloat() * 5f) }
        private val drops = Array(70) { RainDrop(rng.nextFloat(), rng.nextFloat(), 0.06f + rng.nextFloat() * 0.18f, 3f + rng.nextFloat() * 7f, 25f + rng.nextFloat() * 70f) }
        private val rainStreaks = Array(90) { floatArrayOf(rng.nextFloat(), rng.nextFloat(), 0.6f + rng.nextFloat() * 0.9f) }
        private val mists = Array(18) { Mist(rng.nextFloat(), 0.72f + rng.nextFloat() * 0.25f, 90f + rng.nextFloat() * 140f, 0.015f + rng.nextFloat() * 0.025f, 35 + rng.nextInt(55)) }
        private val stars = Array(170) { Star(rng.nextFloat(), rng.nextFloat() * 0.85f, 1f + rng.nextFloat() * 2.8f, rng.nextFloat() * 6.28f) }
        private val meteors = ArrayList<Meteor>()
        private val bokehs = Array(16) {
            Bokeh(rng.nextFloat(), 0.15f + rng.nextFloat() * 0.75f, 45f + rng.nextFloat() * 90f,
                intArrayOf(0x33FBBF24, 0x2A38BDF8, 0x28FB7185, 0x26A78BFA)[rng.nextInt(4)])
        }

        fun setSceneMode(newMode: Int) {
            mode = newMode.coerceIn(0, 4)
            invalidate()
        }

        fun setPaused(p: Boolean) {
            paused = p
            if (!p) {
                lastMs = System.nanoTime() / 1_000_000L
                postInvalidateOnAnimation()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 1f || h <= 1f) return

            val nowMs = System.nanoTime() / 1_000_000L
            val dt = ((nowMs - lastMs).coerceIn(1L, 60L)) / 1000f
            lastMs = nowMs
            if (!paused) t += dt

            when (mode) {
                0 -> drawFireplace(canvas, w, h, dt)
                1 -> drawOcean(canvas, w, h)
                2 -> drawRain(canvas, w, h, dt)
                3 -> drawWaterfall(canvas, w, h, dt)
                else -> drawStarrySky(canvas, w, h, dt)
            }

            if (!paused) postInvalidateOnAnimation()
        }

        private fun drawFireplace(canvas: Canvas, w: Float, h: Float, dt: Float) {
            // Warm cozy room glow
            val pulse = 0.88f + 0.12f * sin(t * 5.2f)
            paint.shader = RadialGradient(
                w * 0.5f, h * 0.76f, w * 0.65f * pulse,
                intArrayOf(0xFF5A1D06.toInt(), 0xFF280D04.toInt(), 0xFF0A0403.toInt()),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            // Hearth floor reflection
            paint.shader = LinearGradient(0f, h * 0.78f, 0f, h, 0xCC7C2D12.toInt(), 0xFF140704.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, h * 0.78f, w, h, paint)
            paint.shader = null

            // Dancing layered Bezier flames
            val cx = w * 0.5f
            val baseY = h * 0.84f
            for (layer in 0..2) {
                val spread = when (layer) { 0 -> w * 0.24f; 1 -> w * 0.17f; else -> w * 0.10f }
                val fh = when (layer) { 0 -> h * 0.54f; 1 -> h * 0.42f; else -> h * 0.30f }
                val col = when (layer) { 0 -> 0xD9DC2626.toInt(); 1 -> 0xE6F97316.toInt(); else -> 0xF5FEF08A.toInt() }
                paint.color = col
                for (i in -3..3) {
                    val ox = cx + i * (spread * 0.28f)
                    val sway = sin(t * (3.5f + layer) + i * 1.4f) * (24f - layer * 5f)
                    val heightNow = fh * (0.76f + 0.24f * sin(t * (4.2f + i * 0.5f) + layer))
                    path.reset()
                    path.moveTo(ox - spread * 0.22f, baseY)
                    path.cubicTo(ox - spread * 0.30f, baseY - heightNow * 0.45f, ox + sway * 0.5f, baseY - heightNow * 0.85f, ox + sway, baseY - heightNow)
                    path.cubicTo(ox + sway * 0.4f + spread * 0.18f, baseY - heightNow * 0.65f, ox + spread * 0.26f, baseY - heightNow * 0.35f, ox + spread * 0.22f, baseY)
                    path.close()
                    canvas.drawPath(path, paint)
                }
            }

            // Charred glowing logs
            paint.color = 0xFF1C0F0A.toInt()
            canvas.save()
            canvas.rotate(-9f, cx, baseY + 8f)
            canvas.drawRoundRect(cx - w * 0.22f, baseY - 14f, cx + w * 0.22f, baseY + 26f, 18f, 18f, paint)
            canvas.restore()
            canvas.save()
            canvas.rotate(10f, cx, baseY + 12f)
            canvas.drawRoundRect(cx - w * 0.20f, baseY - 10f, cx + w * 0.20f, baseY + 28f, 18f, 18f, paint)
            canvas.restore()

            // Rising drifting sparks
            for (s in sparks) {
                s.y -= s.vy * dt
                s.x += (s.vx + sin(t * 2.5f + s.life * 10f) * 0.02f) * dt
                s.life -= dt * 0.35f
                if (s.y < 0.05f || s.life <= 0f) {
                    s.x = 0.28f + rng.nextFloat() * 0.44f
                    s.y = 0.78f + rng.nextFloat() * 0.08f
                    s.vy = 0.15f + rng.nextFloat() * 0.28f
                    s.life = 0.7f + rng.nextFloat() * 0.5f
                }
                val alpha = (s.life.coerceIn(0f, 1f) * 235).toInt()
                paint.color = Color.argb(alpha, 255, 200 + rng.nextInt(45), 90)
                canvas.drawCircle(s.x * w, s.y * h, s.size, paint)
            }
        }

        private fun drawOcean(canvas: Canvas, w: Float, h: Float) {
            val horizon = h * 0.48f
            // Sunset sky
            paint.shader = LinearGradient(
                0f, 0f, 0f, horizon,
                intArrayOf(0xFF0B1E3D.toInt(), 0xFF3B3561.toInt(), 0xFFD96B43.toInt(), 0xFFFDBA74.toInt()),
                floatArrayOf(0f, 0.42f, 0.78f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, horizon, paint)

            // Glowing low sun
            val sunY = horizon - h * 0.05f
            paint.shader = RadialGradient(w * 0.5f, sunY, w * 0.20f, 0xFFFFF7D6.toInt(), 0x00FDBA74, Shader.TileMode.CLAMP)
            canvas.drawCircle(w * 0.5f, sunY, w * 0.20f, paint)
            paint.shader = null
            paint.color = 0xFFFFFBEB.toInt()
            canvas.drawCircle(w * 0.5f, sunY, h * 0.068f, paint)

            // Deep ocean base
            paint.shader = LinearGradient(0f, horizon, 0f, h, 0xFF0E4D75.toInt(), 0xFF041C32.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, horizon, w, h, paint)
            paint.shader = null

            // Shimmering sun reflection bars
            paint.color = 0x88FDE68A.toInt()
            for (i in 0..22) {
                val ry = horizon + 6f + i * ((h - horizon) / 24f)
                val barW = (36f + i * 9f) * (0.7f + 0.3f * sin(t * 2.2f + i))
                canvas.drawRoundRect(w * 0.5f - barW, ry, w * 0.5f + barW, ry + 4f + i * 0.2f, 4f, 4f, paint)
            }

            // 5 Parallax sine waves with foam crests
            val waveColors = intArrayOf(0xCC0D5A82.toInt(), 0xDD0A4B70.toInt(), 0xE6083E61.toInt(), 0xF006304D.toInt(), 0xFF042238.toInt())
            val foamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = 0x66E0F2FE }
            for (l in 0..4) {
                val baseY = horizon + (h - horizon) * (0.14f + l * 0.19f)
                val amp = 10f + l * 6f
                val freq = (1.6f + l * 0.35f) * PI.toFloat() / w
                val speed = 0.7f + l * 0.42f
                path.reset()
                path.moveTo(0f, h)
                var x = 0f
                while (x <= w + 20f) {
                    val y = baseY + sin(x * freq + t * speed + l) * amp + sin(x * freq * 1.9f - t * speed * 0.6f) * (amp * 0.35f)
                    path.lineTo(x, y)
                    x += 24f
                }
                path.lineTo(w, h)
                path.close()
                paint.color = waveColors[l]
                canvas.drawPath(path, paint)

                // White crest shimmer
                foamPaint.alpha = 45 + l * 18
                canvas.drawPath(path, foamPaint)
            }
        }

        private fun drawRain(canvas: Canvas, w: Float, h: Float, dt: Float) {
            // Nocturnal rainy backdrop
            paint.shader = LinearGradient(0f, 0f, 0f, h, 0xFF0B1324.toInt(), 0xFF16243D.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            // Warm city bokeh lights behind glass
            for (b in bokehs) {
                paint.color = b.color
                val drift = sin(t * 0.35f + b.x * 10f) * 14f
                canvas.drawCircle(b.x * w + drift, b.y * h, b.r, paint)
            }

            // Diagonal falling rain streaks outside glass
            paint.color = 0x55BAE6FD.toInt()
            paint.strokeWidth = 2f
            for (r in rainStreaks) {
                r[1] += r[2] * dt
                r[0] -= r[2] * 0.14f * dt
                if (r[1] > 1.05f) { r[1] = -0.05f; r[0] = rng.nextFloat() * 1.2f }
                val x = r[0] * w; val y = r[1] * h
                canvas.drawLine(x, y, x - 10f, y + 36f, paint)
            }

            // Realistic sliding beaded drops on window pane
            for (d in drops) {
                d.y += d.speed * dt
                if (d.y > 1.08f) {
                    d.y = -0.04f
                    d.x = rng.nextFloat()
                    d.speed = 0.05f + rng.nextFloat() * 0.18f
                }
                val dx = d.x * w
                val dy = d.y * h
                // Trail
                paint.color = 0x26E0F2FE
                paint.strokeWidth = d.r * 0.7f
                canvas.drawLine(dx, dy - d.tail, dx, dy, paint)
                // Glossy bead
                paint.color = 0x88E0F2FE.toInt()
                canvas.drawCircle(dx, dy, d.r, paint)
                paint.color = 0xCCFFFFFF.toInt()
                canvas.drawCircle(dx - d.r * 0.28f, dy - d.r * 0.28f, d.r * 0.3f, paint)
            }
        }

        private fun drawWaterfall(canvas: Canvas, w: Float, h: Float, dt: Float) {
            // Emerald misty sky & forest canopy
            paint.shader = LinearGradient(0f, 0f, 0f, h, 0xFF062C22.toInt(), 0xFF0F4C3A.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            // Left & right canyon cliffs
            paint.color = 0xFF0A241B.toInt()
            canvas.drawRect(0f, 0f, w * 0.28f, h, paint)
            canvas.drawRect(w * 0.72f, 0f, w, h, paint)
            paint.color = 0xFF11382A.toInt()
            canvas.drawCircle(w * 0.18f, h * 0.18f, w * 0.18f, paint)
            canvas.drawCircle(w * 0.82f, h * 0.22f, w * 0.20f, paint)

            // Animated cascading water streams
            val fx = w * 0.28f
            val fw = w * 0.44f
            paint.shader = LinearGradient(fx, 0f, fx + fw, 0f, 0xFF0EA5E9.toInt(), 0xFF38BDF8.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(fx, 0f, fx + fw, h * 0.84f, paint)
            paint.shader = null

            paint.color = 0x99E0F2FE.toInt()
            for (i in 0..24) {
                val sx = fx + (i + 0.5f) * (fw / 25f)
                val offset = ((t * (380f + (i % 5) * 90f) + i * 73f) % h)
                val segH = 90f + (i % 4) * 55f
                canvas.drawRoundRect(sx - 6f, offset - segH, sx + 6f, offset, 6f, 6f, paint)
                canvas.drawRoundRect(sx - 6f, offset - segH - h, sx + 6f, offset - h, 6f, 6f, paint)
            }

            // Pool at bottom
            paint.shader = LinearGradient(0f, h * 0.82f, 0f, h, 0xFF0284C7.toInt(), 0xFF062C3A.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, h * 0.82f, w, h, paint)
            paint.shader = null

            // Rising mist clouds
            for (m in mists) {
                m.y -= m.speed * dt
                if (m.y < 0.62f) { m.y = 0.90f; m.x = 0.20f + rng.nextFloat() * 0.60f }
                paint.color = Color.argb(m.alpha, 224, 242, 254)
                canvas.drawCircle(m.x * w + sin(t + m.r) * 18f, m.y * h, m.r, paint)
            }
        }

        private fun drawStarrySky(canvas: Canvas, w: Float, h: Float, dt: Float) {
            // Deep indigo cosmos
            paint.shader = LinearGradient(0f, 0f, 0f, h, 0xFF020617.toInt(), 0xFF0F172A.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            // Subtle shimmering aurora ribbons
            for (a in 0..1) {
                path.reset()
                val baseY = h * (0.28f + a * 0.14f)
                path.moveTo(0f, baseY + 60f)
                var x = 0f
                while (x <= w + 20f) {
                    val y = baseY + sin(x * 0.0045f + t * (0.35f + a * 0.18f) + a) * 45f
                    path.lineTo(x, y)
                    x += 28f
                }
                path.lineTo(w, baseY + 130f)
                path.lineTo(0f, baseY + 130f)
                path.close()
                paint.color = if (a == 0) 0x262DD4BF else 0x1F818CF8
                canvas.drawPath(path, paint)
            }

            // Twinkling multi-layer starfield
            for (s in stars) {
                val tw = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 2.1f + s.phase))
                paint.color = Color.argb((tw * 255).toInt(), 248, 250, 252)
                canvas.drawCircle(s.x * w, s.y * h, s.r * tw, paint)
            }

            // Luminous crescent moon with soft halo
            val mx = w * 0.78f; val my = h * 0.22f
            paint.shader = RadialGradient(mx, my, h * 0.17f, 0x55FEF08A, 0x00FEF08A, Shader.TileMode.CLAMP)
            canvas.drawCircle(mx, my, h * 0.17f, paint)
            paint.shader = null
            paint.color = 0xFFFEF9C3.toInt()
            canvas.drawCircle(mx, my, h * 0.075f, paint)
            paint.color = 0xFF04091A.toInt()
            canvas.drawCircle(mx - h * 0.028f, my - h * 0.012f, h * 0.068f, paint)

            // Periodic shooting meteors
            if (rng.nextFloat() < dt * 0.42f && meteors.size < 3) {
                meteors.add(Meteor(0.15f + rng.nextFloat() * 0.75f, 0.04f + rng.nextFloat() * 0.25f, -0.45f, 0.28f, 1.0f))
            }
            val it = meteors.iterator()
            paint.strokeWidth = 3f
            while (it.hasNext()) {
                val m = it.next()
                m.x += m.vx * dt; m.y += m.vy * dt; m.life -= dt * 1.15f
                if (m.life <= 0f) { it.remove(); continue }
                val a = (m.life.coerceIn(0f, 1f) * 240).toInt()
                paint.color = Color.argb(a, 255, 255, 255)
                val x1 = m.x * w; val y1 = m.y * h
                canvas.drawLine(x1, y1, x1 + 110f, y1 - 66f, paint)
                canvas.drawCircle(x1, y1, 4f, paint)
            }

            // Silhouette horizon hills
            paint.color = 0xFF020617.toInt()
            path.reset()
            path.moveTo(0f, h)
            path.lineTo(0f, h * 0.86f)
            path.quadTo(w * 0.25f, h * 0.76f, w * 0.52f, h * 0.87f)
            path.quadTo(w * 0.80f, h * 0.74f, w, h * 0.86f)
            path.lineTo(w, h)
            path.close()
            canvas.drawPath(path, paint)
        }
    }

    private val autoHideHudRunnable = Runnable {
        if (!isFinishing && !isScreenOff && hudVisible) setHudVisible(false)
    }

    private val sleepTickRunnable = object : Runnable {
        override fun run() {
            if (sleepDeadlineMs > 0L) {
                val left = sleepDeadlineMs - System.currentTimeMillis()
                if (left <= 0L) enterScreenOff()
                else {
                    val mins = ((left + 59_999L) / 60_000L).toInt()
                    timerBtn.text = "⏱ المؤقت: $mins د"
                    handler.postDelayed(this, 15_000L)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        buildUi()
        playScene(0)
        scheduleAutoHideHud()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopAmbientAudio()
        try { videoView.stopPlayback() } catch (_: Throwable) { }
        io.shutdownNow()
        super.onDestroy()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun pillBg(active: Boolean, focused: Boolean): GradientDrawable {
        val fill = when {
            focused -> Color.parseColor("#0EA5E9")
            active -> Color.argb(220, 2, 132, 199)
            else -> Color.argb(175, 10, 18, 30)
        }
        val stroke = if (focused) Color.parseColor("#FFD54F") else Color.argb(95, 255, 255, 255)
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(18).toFloat()
            setStroke(dp(if (focused) 3 else 1), stroke)
        }
    }

    private fun makeChip(label: String, active: Boolean = false, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(15), dp(9), dp(15), dp(9))
            isFocusable = true
            tag = active
            background = pillBg(active, false)
            setOnFocusChangeListener { v, hasFocus ->
                val act = (v.tag as? Boolean) == true
                v.background = pillBg(act, hasFocus)
                v.animate().scaleX(if (hasFocus) 1.05f else 1f).scaleY(if (hasFocus) 1.05f else 1f).setDuration(110).start()
                if (hasFocus) scheduleAutoHideHud()
            }
            setOnClickListener {
                onClick()
                scheduleAutoHideHud()
            }
        }
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }

        // 0ms Instant 60fps Live Physics Canvas underneath optional online video overlay
        liveCanvas = LiveSceneView(this)
        root.addView(liveCanvas, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        videoView = VideoView(this).apply {
            visibility = View.GONE
            setOnPreparedListener { mp ->
                mp.isLooping = true
                mp.setVolume(0f, 0f)
                visibility = View.VISIBLE
                start()
                statusTv.text = "🎬 ${curatedScenes[sceneIdx].title}"
            }
            setOnErrorListener { _, _, _ ->
                visibility = View.GONE
                statusTv.text = "✨ ${curatedScenes[sceneIdx].title} (مشهد حي 60fps)"
                true
            }
        }
        root.addView(videoView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))

        scrimView = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.argb(180, 3, 10, 18), Color.argb(10, 3, 10, 18), Color.argb(120, 3, 10, 18))
            )
        }
        root.addView(scrimView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        hudContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(20), dp(26), dp(22))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        topRow.addView(makeChip("↩ خروج") { finish() })
        statusTv = TextView(this).apply {
            text = "🌅 الخلفيات الحية السينمائية"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), 0, dp(16), 0)
        }
        topRow.addView(statusTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topRow.addView(makeChip("🔄 جلب خلفيات حية من الإنترنت") { fetchMoreOnlineVideos() })
        hudContainer.addView(topRow)

        hudContainer.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        val sceneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        sceneBtns.clear()
        curatedScenes.take(5).forEachIndexed { idx, s ->
            val b = makeChip(s.title, idx == sceneIdx) { playScene(idx) }
            sceneBtns.add(b)
            sceneRow.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(5), dp(4), dp(5), dp(8))
            })
        }
        hudContainer.addView(sceneRow)

        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val prevBtn = makeChip("◀ السابق") { playScene((sceneIdx - 1 + curatedScenes.size) % curatedScenes.size) }
        val nextBtn = makeChip("التالي ▶") { playScene((sceneIdx + 1) % curatedScenes.size) }
        soundBtn = makeChip(audioOptions[activeAudioIdx].label) { cycleAudio() }
        timerBtn = makeChip("⏱ المؤقت: بدون") { cycleTimer() }
        val hideBtn = makeChip("👁 إخفاء الأزرار") { setHudVisible(false) }

        listOf(prevBtn, nextBtn, soundBtn, timerBtn, hideBtn).forEach { b ->
            ctrlRow.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(6), dp(4), dp(6), dp(4))
            })
        }
        hudContainer.addView(ctrlRow)

        root.addView(hudContainer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        screenOffOverlay = View(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
            isClickable = true
            setOnClickListener { wakeScreen() }
        }
        root.addView(screenOffOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        setContentView(root)
        nextBtn.post { nextBtn.requestFocus() }
    }

    private fun scheduleAutoHideHud() {
        handler.removeCallbacks(autoHideHudRunnable)
        handler.postDelayed(autoHideHudRunnable, 6000L)
    }

    private fun setHudVisible(show: Boolean) {
        hudVisible = show
        val vis = if (show) View.VISIBLE else View.GONE
        hudContainer.visibility = vis
        scrimView.visibility = vis
        if (show) scheduleAutoHideHud()
    }

    private fun playScene(idx: Int) {
        if (curatedScenes.isEmpty()) return
        sceneIdx = ((idx % curatedScenes.size) + curatedScenes.size) % curatedScenes.size
        val scene = curatedScenes[sceneIdx]

        // Switch instant 60fps canvas immediately (0ms!)
        try { videoView.stopPlayback() } catch (_: Throwable) { }
        videoView.visibility = View.GONE
        liveCanvas.setSceneMode(scene.canvasMode)
        statusTv.text = "✨ ${scene.title}"

        sceneBtns.forEachIndexed { i, b ->
            val act = i == sceneIdx
            b.tag = act
            b.background = pillBg(act, b.hasFocus())
        }

        // Layer online video seamlessly ONLY if URL is present and loads cleanly
        val firstUrl = scene.videoUrls.firstOrNull()
        if (firstUrl != null && firstUrl.startsWith("https://")) {
            try {
                videoView.setVideoURI(Uri.parse(firstUrl))
                videoView.start()
            } catch (_: Throwable) { videoView.visibility = View.GONE }
        }

        // Auto-sync companion nature audio if user turned sound on
        if (activeAudioIdx > 0 && scene.audioIdx != activeAudioIdx) {
            setAmbientAudio(scene.audioIdx)
        }
    }

    private fun fetchMoreOnlineVideos() {
        statusTv.text = "⏳ جارٍ جلب خلفيات حية جديدة من الإنترنت..."
        io.execute {
            val added = mutableListOf<SceneItem>()
            // 1) Try NASA API HD space/earth video clips (reliable & public domain)
            fetchNasaVideoUrl("earth from space aurora")?.let { u ->
                added.add(SceneItem("🌍 الأرض من الفضاء (فيديو حي)", 4, listOf(u), audioIdx = 0, wikiQuery = "earth space"))
            }
            // 2) Try Wikimedia Commons MP4/WebM nature clips
            listOf("ocean waves" to ("🌊 موج بحر مباشر" to 1), "waterfall" to ("💧 شلال طبيعي حي" to 3)).forEach { (q, meta) ->
                fetchWikimediaVideoUrl(q)?.let { u ->
                    added.add(SceneItem(meta.first, meta.second, listOf(u), audioIdx = 2, wikiQuery = q))
                }
            }
            handler.post {
                if (isFinishing) return@post
                if (added.isNotEmpty()) {
                    curatedScenes.addAll(added)
                    playScene(curatedScenes.size - added.size)
                    statusTv.text = "✔ تمت إضافة ${added.size} مشاهد حية جديدة!"
                } else {
                    statusTv.text = "✨ تعمل الآن الخلفيات الحية المدمجة (60fps) بسلاسة تامة"
                }
            }
        }
    }

    private fun fetchNasaVideoUrl(query: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val q = URLEncoder.encode(query, "UTF-8")
            conn = (URL("https://images-api.nasa.gov/search?q=$q&media_type=video&page_size=3").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000; setRequestProperty("User-Agent", officialUserAgent)
            }
            if (conn.responseCode !in 200..299) return null
            val items = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONObject("collection")?.optJSONArray("items") ?: return null
            val href = items.optJSONObject(0)?.optString("href", "").orEmpty()
            if (!href.startsWith("https://")) return null
            val c2 = (URL(href).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000; readTimeout = 6000
            }
            val arr = org.json.JSONArray(c2.inputStream.bufferedReader().use { it.readText() })
            c2.disconnect()
            for (i in 0 until arr.length()) {
                val u = arr.optString(i, "")
                if (u.startsWith("https://") && u.lowercase().endsWith(".mp4") && (u.contains("mobile") || u.contains("small") || u.contains("medium"))) return u
            }
            null
        } catch (_: Throwable) { null } finally { conn?.disconnect() }
    }

    private fun fetchWikimediaVideoUrl(query: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val enc = URLEncoder.encode("$query filetype:video", "UTF-8")
            val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrlimit=6&gsrsearch=$enc&prop=imageinfo&iiprop=url|mime|size&format=json"
            conn = (URL(api).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 9000; setRequestProperty("User-Agent", officialUserAgent)
            }
            if (conn.responseCode !in 200..299) return null
            val pages = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val p = pages.optJSONObject(keys.next()) ?: continue
                val info = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val mime = info.optString("mime", "")
                val u = info.optString("url", "")
                if (u.startsWith("https://") && (mime.contains("webm") || mime.contains("mp4"))) return u
            }
            null
        } catch (_: Throwable) { null } finally { conn?.disconnect() }
    }

    private fun cycleAudio() = setAmbientAudio((activeAudioIdx + 1) % audioOptions.size)

    private fun setAmbientAudio(idx: Int) {
        activeAudioIdx = idx.coerceIn(0, audioOptions.lastIndex)
        val opt = audioOptions[activeAudioIdx]
        soundBtn.text = opt.label
        stopAmbientAudio()
        val url = opt.url ?: return
        io.execute {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    isLooping = true
                    setDataSource(url)
                    setOnPreparedListener { it.start() }
                    setOnErrorListener { _, _, _ -> true }
                    prepareAsync()
                }
                ambientPlayer = mp
            } catch (_: Throwable) { }
        }
    }

    private fun stopAmbientAudio() {
        try { ambientPlayer?.stop() } catch (_: Throwable) { }
        try { ambientPlayer?.release() } catch (_: Throwable) { }
        ambientPlayer = null
    }

    private fun cycleTimer() {
        timerIdx = (timerIdx + 1) % timerChoicesMin.size
        val m = timerChoicesMin[timerIdx]
        handler.removeCallbacks(sleepTickRunnable)
        if (m == 0) {
            sleepDeadlineMs = 0L
            timerBtn.text = "⏱ المؤقت: بدون"
        } else {
            sleepDeadlineMs = System.currentTimeMillis() + m * 60_000L
            timerBtn.text = "⏱ المؤقت: $m د"
            handler.postDelayed(sleepTickRunnable, 15_000L)
        }
    }

    private fun enterScreenOff() {
        isScreenOff = true
        stopAmbientAudio()
        liveCanvas.setPaused(true)
        try { videoView.pause() } catch (_: Throwable) { }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenOffOverlay.visibility = View.VISIBLE
    }

    private fun wakeScreen() {
        isScreenOff = false
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenOffOverlay.visibility = View.GONE
        sleepDeadlineMs = 0L
        timerIdx = 0
        timerBtn.text = "⏱ المؤقت: بدون"
        liveCanvas.setPaused(false)
        try { if (videoView.visibility == View.VISIBLE) videoView.start() } catch (_: Throwable) { }
        setHudVisible(true)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (isScreenOff) { wakeScreen(); return true }
            if (!hudVisible) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { playScene(sceneIdx + 1); return true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { playScene(sceneIdx - 1); return true }
                    else -> { setHudVisible(true); return true }
                }
            } else {
                scheduleAutoHideHud()
                if (event.keyCode == KeyEvent.KEYCODE_BACK) { finish(); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
