package com.wael.tvlauncher.livewallpapers

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

/**
 * Cinematic Looping Live Wallpapers Add-on for Android TV
 * (100% Native Kotlin, ZERO WebView).
 *
 * - Plays real looping nature MP4/WebM videos using native VideoView.
 * - Includes automatic fallback to Wikimedia Commons live video search + Ken Burns photo fallback.
 * - Auto-hides controls after 5s for pure full-screen relaxation mode.
 * - Streams real ambient nature audio via Google Actions Sound Library & Quran Radio.
 */
class LiveWallpapersActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()

    private lateinit var videoView: VideoView
    private lateinit var fallbackImage: ImageView
    private lateinit var scrimView: View
    private lateinit var hudContainer: LinearLayout
    private lateinit var statusTv: TextView
    private lateinit var soundBtn: TextView
    private lateinit var timerBtn: TextView
    private lateinit var screenOffOverlay: View

    private var currentBitmap: Bitmap? = null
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
        val videoUrls: List<String>,
        val audioIdx: Int,
        val wikiQuery: String
    )

    private val curatedScenes = mutableListOf(
        SceneItem(
            "🔥 مدفأة شتوية دافئة",
            listOf(
                "https://assets.mixkit.co/videos/preview/mixkit-fireplace-burning-in-a-dark-room-40834-large.mp4",
                "https://archive.org/download/CozyFireplace1Hour/Cozy%20Fireplace.mp4"
            ),
            audioIdx = 1,
            wikiQuery = "fireplace flames fire burning"
        ),
        SceneItem(
            "🌊 أمواج المحيط الهادئة",
            listOf(
                "https://assets.mixkit.co/videos/preview/mixkit-waves-in-the-water-1164-large.mp4",
                "https://assets.mixkit.co/videos/preview/mixkit-sea-waves-coming-to-the-shore-1160-large.mp4"
            ),
            audioIdx = 2,
            wikiQuery = "ocean waves beach sunset"
        ),
        SceneItem(
            "🌧️ مطر هادئ على النافذة",
            listOf(
                "https://assets.mixkit.co/videos/preview/mixkit-rain-falling-on-the-window-of-a-car-4361-large.mp4",
                "https://assets.mixkit.co/videos/preview/mixkit-drops-of-rain-on-a-window-4323-large.mp4"
            ),
            audioIdx = 3,
            wikiQuery = "rain drops water window"
        ),
        SceneItem(
            "🌿 شلالات الغابة الخضراء",
            listOf(
                "https://assets.mixkit.co/videos/preview/mixkit-waterfall-in-forest-2213-large.mp4",
                "https://assets.mixkit.co/videos/preview/mixkit-forest-stream-in-the-sunlight-529-large.mp4"
            ),
            audioIdx = 4,
            wikiQuery = "waterfall forest river nature"
        ),
        SceneItem(
            "🌌 سماء الليل والنجوم",
            listOf(
                "https://assets.mixkit.co/videos/preview/mixkit-stars-in-space-1610-large.mp4",
                "https://assets.mixkit.co/videos/preview/mixkit-night-sky-with-stars-at-a-calm-lake-time-lapse-1704-large.mp4"
            ),
            audioIdx = 0,
            wikiQuery = "milky way night sky aurora stars"
        )
    )
    private var sceneIdx = 0
    private var urlAttemptIdx = 0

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

    private val autoHideHudRunnable = Runnable {
        if (!isFinishing && !isScreenOff && hudVisible) {
            setHudVisible(false)
        }
    }

    private val sleepTickRunnable = object : Runnable {
        override fun run() {
            if (sleepDeadlineMs > 0L) {
                val left = sleepDeadlineMs - System.currentTimeMillis()
                if (left <= 0L) {
                    enterScreenOff()
                } else {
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
        currentBitmap?.let { if (!it.isRecycled) it.recycle() }
        currentBitmap = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun pillBg(active: Boolean, focused: Boolean): GradientDrawable {
        val fill = when {
            focused -> Color.parseColor("#0EA5E9")
            active -> Color.argb(215, 2, 132, 199)
            else -> Color.argb(175, 10, 18, 30)
        }
        val stroke = if (focused) Color.parseColor("#FFD54F") else Color.argb(90, 255, 255, 255)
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
            setPadding(dp(16), dp(9), dp(16), dp(9))
            isFocusable = true
            tag = active
            background = pillBg(active, false)
            setOnFocusChangeListener { v, hasFocus ->
                val act = (v.tag as? Boolean) == true
                v.background = pillBg(act, hasFocus)
                v.animate().scaleX(if (hasFocus) 1.06f else 1f).scaleY(if (hasFocus) 1.06f else 1f).setDuration(110).start()
                if (hasFocus) scheduleAutoHideHud()
            }
            setOnClickListener {
                onClick()
                scheduleAutoHideHud()
            }
        }
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#071525"), Color.parseColor("#0F2A3F"), Color.parseColor("#06101B"))
            )
        }

        // Photo fallback underneath VideoView so even on ultra-slow networks screen is stunning
        fallbackImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
        }
        root.addView(fallbackImage, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        videoView = VideoView(this).apply {
            setOnPreparedListener { mp ->
                mp.isLooping = true
                mp.setVolume(0f, 0f) // Audio handled cleanly by companion ambientPlayer
                fallbackImage.visibility = View.GONE
                videoView.visibility = View.VISIBLE
                start()
                statusTv.text = "🎬 ${curatedScenes[sceneIdx].title}"
            }
            setOnErrorListener { _, _, _ ->
                tryNextVideoOrFallback()
                true
            }
        }
        val vvParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER)
        root.addView(videoView, vvParams)

        scrimView = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.argb(200, 3, 10, 18), Color.argb(25, 3, 10, 18), Color.argb(145, 3, 10, 18))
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
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), 0, dp(16), 0)
        }
        topRow.addView(statusTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topRow.addView(makeChip("🔄 جلب خلفيات حية جديدة") { fetchMoreOnlineVideos() })
        hudContainer.addView(topRow)

        hudContainer.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        // Scene selector bar
        val sceneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        curatedScenes.take(5).forEachIndexed { idx, s ->
            sceneRow.addView(makeChip(s.title, idx == sceneIdx) {
                playScene(idx)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(5), dp(4), dp(5), dp(8))
            })
        }
        hudContainer.addView(sceneRow)

        // Controls row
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
        urlAttemptIdx = 0
        val scene = curatedScenes[sceneIdx]
        statusTv.text = "⏳ جارٍ تشغيل: ${scene.title}..."
        loadFallbackPhotoAsync(scene.wikiQuery)
        startVideoAttempt(scene)
        // Auto-sync companion nature sound if currently enabled
        if (activeAudioIdx > 0 && scene.audioIdx != activeAudioIdx) {
            setAmbientAudio(scene.audioIdx)
        }
    }

    private fun startVideoAttempt(scene: SceneItem) {
        val url = scene.videoUrls.getOrNull(urlAttemptIdx)
        if (url == null) {
            statusTv.text = "🌅 ${scene.title} (وضع المنظر المتحرك)"
            return
        }
        try {
            videoView.stopPlayback()
            videoView.setVideoURI(Uri.parse(url))
            videoView.start()
        } catch (_: Throwable) {
            tryNextVideoOrFallback()
        }
    }

    private fun tryNextVideoOrFallback() {
        val scene = curatedScenes.getOrNull(sceneIdx) ?: return
        urlAttemptIdx++
        if (urlAttemptIdx < scene.videoUrls.size) {
            startVideoAttempt(scene)
        } else {
            // Try live Wikimedia Commons video lookup once, otherwise smoothly animate fallback photo
            videoView.visibility = View.GONE
            fallbackImage.visibility = View.VISIBLE
            statusTv.text = "🌅 ${scene.title} (وضع العرض السينمائي)"
            io.execute {
                val found = fetchWikimediaVideoUrl(scene.wikiQuery)
                if (found != null) {
                    handler.post {
                        if (!isFinishing && curatedScenes.getOrNull(sceneIdx) === scene) {
                            try {
                                videoView.setVideoURI(Uri.parse(found))
                                videoView.start()
                            } catch (_: Throwable) { }
                        }
                    }
                }
            }
        }
    }

    private fun fetchMoreOnlineVideos() {
        statusTv.text = "⏳ جارٍ جلب خلفيات حية جديدة من الإنترنت..."
        io.execute {
            val queries = listOf("nature waterfall", "ocean waves", "sunset clouds", "northern lights aurora")
            val added = mutableListOf<SceneItem>()
            for (q in queries) {
                val vUrl = fetchWikimediaVideoUrl(q)
                if (vUrl != null) {
                    val label = when {
                        q.contains("waterfall") -> "💧 شلال طبيعي حي"
                        q.contains("ocean") -> "🌊 موج بحر مباشر"
                        q.contains("sunset") -> "🌇 غروب هادئ حي"
                        else -> "🌌 شفق قطبي حي"
                    }
                    added.add(SceneItem(label, listOf(vUrl), audioIdx = 2, wikiQuery = q))
                }
            }
            handler.post {
                if (isFinishing) return@post
                if (added.isNotEmpty()) {
                    curatedScenes.addAll(added)
                    playScene(curatedScenes.size - added.size)
                    statusTv.text = "✔ تمت إضافة ${added.size} خلفيات حية جديدة!"
                } else {
                    statusTv.text = "تعذّر جلب مشاهد إضافية الآن — تم الاحتفاظ بالمشاهد المتاحة."
                }
            }
        }
    }

    private fun fetchWikimediaVideoUrl(query: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val enc = URLEncoder.encode("$query filetype:video", "UTF-8")
            val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrlimit=6&gsrsearch=$enc&prop=imageinfo&iiprop=url|mime|size&format=json"
            conn = (URL(api).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 10_000
                setRequestProperty("User-Agent", officialUserAgent)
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
                if (u.startsWith("https://") && (mime.contains("webm") || mime.contains("mp4"))) {
                    return u
                }
            }
            null
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun loadFallbackPhotoAsync(query: String) {
        io.execute {
            var conn: HttpURLConnection? = null
            var photoUrl: String? = null
            try {
                val enc = URLEncoder.encode(query, "UTF-8")
                val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrlimit=5&gsrsearch=$enc&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=1280&format=json"
                conn = (URL(api).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", officialUserAgent)
                }
                if (conn.responseCode in 200..299) {
                    val pages = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                        .optJSONObject("query")?.optJSONObject("pages")
                    val keys = pages?.keys()
                    while (keys != null && keys.hasNext()) {
                        val p = pages.optJSONObject(keys.next()) ?: continue
                        val info = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                        val mime = info.optString("mime", "")
                        if (mime.contains("jpeg") || mime.contains("jpg") || mime.contains("png")) {
                            val u = info.optString("thumburl", "").ifBlank { info.optString("url", "") }
                            if (u.startsWith("https://")) {
                                photoUrl = u
                                break
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            } finally {
                conn?.disconnect()
            }
            val url = photoUrl ?: return@execute
            var c2: HttpURLConnection? = null
            try {
                c2 = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 12_000
                    setRequestProperty("User-Agent", officialUserAgent)
                }
                if (c2.responseCode !in 200..299) return@execute
                val bytes = ByteArrayOutputStream().use { out ->
                    c2.inputStream.use { inp ->
                        val b = ByteArray(8192)
                        var tot = 0
                        while (true) {
                            val n = inp.read(b)
                            if (n <= 0) break
                            tot += n
                            if (tot > 5 * 1024 * 1024) return@execute
                            out.write(b, 0, n)
                        }
                    }
                    out.toByteArray()
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = 2; inPreferredConfig = Bitmap.Config.RGB_565 }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@execute
                handler.post {
                    if (isFinishing) { bmp.recycle(); return@post }
                    val old = currentBitmap
                    currentBitmap = bmp
                    fallbackImage.setImageBitmap(bmp)
                    if (videoView.visibility != View.VISIBLE) {
                        fallbackImage.visibility = View.VISIBLE
                    }
                    fallbackImage.scaleX = 1.02f
                    fallbackImage.scaleY = 1.02f
                    fallbackImage.animate().scaleX(1.12f).scaleY(1.12f).setDuration(22_000L).start()
                    if (old != null && old != bmp && !old.isRecycled) old.recycle()
                }
            } catch (_: Throwable) {
            } finally {
                c2?.disconnect()
            }
        }
    }

    private fun cycleAudio() {
        setAmbientAudio((activeAudioIdx + 1) % audioOptions.size)
    }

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
        try { videoView.start() } catch (_: Throwable) { }
        setHudVisible(true)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (isScreenOff) {
                wakeScreen()
                return true
            }
            if (!hudVisible) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { playScene(sceneIdx + 1); return true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { playScene(sceneIdx - 1); return true }
                    else -> { setHudVisible(true); return true }
                }
            } else {
                scheduleAutoHideHud()
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    finish()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
