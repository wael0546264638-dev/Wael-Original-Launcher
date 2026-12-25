package com.wael.tvlauncher.livewallpapers

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

/**
 * Real HD Cinematography Live Wallpapers Add-on for Android TV
 * (100% Native Kotlin VideoView/MediaPlayer — ZERO WebView, ZERO primitive Canvas shapes).
 *
 * Streams genuine camera-filmed looping HD nature videos from:
 * - Archive.org direct MP4 archives
 * - Wikimedia Commons Featured Video Search API (with real thumbnail gallery)
 * - NASA HD Earth & Space Video API
 */
class LiveWallpapersActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newFixedThreadPool(4)

    private lateinit var playerView: PlayerView
    private lateinit var player: ExoPlayer
    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("WaelTVLauncher/1.0 (Android TV)")
        .setAllowCrossProtocolRedirects(true)
    private var candidateToken = 0
    private lateinit var loadingWrap: LinearLayout
    private lateinit var loadingText: TextView
    private lateinit var scrimView: View
    private lateinit var hudContainer: LinearLayout
    private lateinit var statusTv: TextView
    private lateinit var exitBtn: TextView
    private lateinit var fetchBtn: TextView
    private lateinit var prevBtn: TextView
    private lateinit var nextBtn: TextView
    private lateinit var soundBtn: TextView
    private lateinit var timerBtn: TextView
    private lateinit var hideBtn: TextView
    private lateinit var sceneRow: LinearLayout
    private lateinit var screenOffOverlay: View

    private var hudVisible = true
    private var isScreenOff = false
    private var ambientPlayer: MediaPlayer? = null
    private var sleepDeadlineMs = 0L
    private var currentResolveToken = 0

    private val timerChoicesMin = listOf(0, 15, 30, 60, 90)
    private var timerIdx = 0

    private val thumbCache = object : LruCache<String, Bitmap>(28 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val officialUserAgent =
        "WaelTVLauncherLiveWallpapers/1.0 (https://github.com/wael0546264638-dev/Wael-Original-Launcher)"

    private data class SceneItem(
        val id: String,
        val title: String,
        val candidateUrls: MutableList<String>,
        val audioIdx: Int,
        val archiveQueries: List<String>,
        val wikiQueries: List<String>,
        val nasaQuery: String? = null,
        val thumbUrl: String? = null
    )

    private data class OnlineVideoItem(
        val title: String,
        val videoUrl: String,
        val thumbUrl: String?,
        val source: String,
        val sizeMb: Double
    )

    private val curatedScenes = mutableListOf(
        SceneItem(
            id = "fireplace",
            title = "🔥 مدفأة حطب حقيقية",
            candidateUrls = mutableListOf("https://upload.wikimedia.org/wikipedia/commons/transcoded/6/65/Fire_burning_in_a_fireplace_in_Bosnia_and_Herzegovina_%282026%29-bs.webm/Fire_burning_in_a_fireplace_in_Bosnia_and_Herzegovina_%282026%29-bs.webm.480p.vp9.webm"),
            audioIdx = 1,
            archiveQueries = listOf(
                "title:(Cozy Fireplace) AND mediatype:movies",
                "title:(Fireplace) AND mediatype:movies AND (crackling OR yule OR 4k OR hd OR burning)",
                "fireplace wood fire burning mediatype:movies"
            ),
            wikiQueries = listOf("fireplace fire burning flames", "campfire burning logs night")
        ),
        SceneItem(
            id = "ocean",
            title = "🌊 أمواج البحر على الشاطئ",
            candidateUrls = mutableListOf("https://upload.wikimedia.org/wikipedia/commons/transcoded/9/9b/Ocean_waves_at_L%C3%A6kjavik_beach%2C_Iceland.webm/Ocean_waves_at_L%C3%A6kjavik_beach%2C_Iceland.webm.480p.vp9.webm"),
            audioIdx = 2,
            archiveQueries = listOf(
                "title:(Ocean Waves) AND mediatype:movies AND (relaxation OR beach OR hd OR 4k)",
                "ocean beach waves nature relaxation mediatype:movies"
            ),
            wikiQueries = listOf("ocean waves beach shore", "sea waves sunset coast")
        ),
        SceneItem(
            id = "rain",
            title = "🌧️ مطر حقيقي على الطبيعة",
            candidateUrls = mutableListOf("https://upload.wikimedia.org/wikipedia/commons/transcoded/f/ff/From_the_mountain_high%2C_the_forest_stretches_like_a_green_ocean%2C_kissed_by_mist_and_rain_%E2%80%94_a_silent_breath_of_nature%2C_and_continue_with_move_on.webm/From_the_mountain_high%2C_the_forest_stretches_like_a_green_ocean%2C_kissed_by_mist_and_rain_%E2%80%94_a_silent_breath_of_nature%2C_and_continue_with_move_on.webm.480p.vp9.webm"),
            audioIdx = 3,
            archiveQueries = listOf(
                "title:(Rain) AND mediatype:movies AND (forest OR window OR nature OR relaxing)",
                "rain drops nature forest relaxing mediatype:movies"
            ),
            wikiQueries = listOf("rain forest falling drops", "rain window nature")
        ),
        SceneItem(
            id = "waterfall",
            title = "🌿 شلال مياه حقيقي",
            candidateUrls = mutableListOf("https://upload.wikimedia.org/wikipedia/commons/transcoded/7/74/Waterfall_at_Asenema.webm/Waterfall_at_Asenema.webm.480p.vp9.webm"),
            audioIdx = 4,
            archiveQueries = listOf(
                "title:(Waterfall) AND mediatype:movies AND (nature OR hd OR 4k OR relaxing)",
                "waterfall river forest nature mediatype:movies"
            ),
            wikiQueries = listOf("waterfall flowing forest", "niagara waterfall river")
        ),
        SceneItem(
            id = "stars",
            title = "🌌 سماء الليل والنجوم",
            candidateUrls = mutableListOf("https://upload.wikimedia.org/wikipedia/commons/transcoded/1/18/Night_sky_time_lapse.webm/Night_sky_time_lapse.webm.480p.vp9.webm"),
            audioIdx = 0,
            archiveQueries = listOf(
                "milky way night sky timelapse mediatype:movies",
                "aurora borealis night sky stars mediatype:movies"
            ),
            wikiQueries = listOf("aurora borealis night sky", "milky way stars timelapse"),
            nasaQuery = "earth from space aurora night"
        ),
        SceneItem(
            id = "forest",
            title = "🌲 غابة خضراء وأشعة شمس",
            candidateUrls = mutableListOf("https://upload.wikimedia.org/wikipedia/commons/transcoded/0/08/A_drive_through_the_hilly_green_scenery_of_Hills_and_Forests_on_The_Kasese_To_Bushenyi_Road_on_a_sunny_day.webm/A_drive_through_the_hilly_green_scenery_of_Hills_and_Forests_on_The_Kasese_To_Bushenyi_Road_on_a_sunny_day.webm.480p.vp9.webm"),
            audioIdx = 4,
            archiveQueries = listOf(
                "title:(Hoh Rain Forest) AND mediatype:movies",
                "green forest sunlight nature relaxation mediatype:movies"
            ),
            wikiQueries = listOf("forest sunlight trees nature", "green woods sunlight stream")
        )
    )

    private var sceneIdx = 0
    private var activeCandidateIdx = 0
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
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        restoreCachedSceneUrls()
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
            .build()
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.playWhenReady = true
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    handler.post {
                        if (isFinishing) return@post
                        loadingWrap.visibility = View.GONE
                        playerView.visibility = View.VISIBLE
                        statusTv.text = "🎬 ${curatedScenes.getOrNull(sceneIdx)?.title.orEmpty()}"
                    }
                } else if (playbackState == Player.STATE_BUFFERING) {
                    handler.post {
                        if (!isFinishing) loadingWrap.visibility = View.VISIBLE
                    }
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                handler.post { tryNextCandidateForCurrentScene() }
            }
            override fun onRenderedFirstFrame() {
                handler.post {
                    if (isFinishing) return@post
                    loadingWrap.visibility = View.GONE
                    playerView.visibility = View.VISIBLE
                    statusTv.text = "🎬 ${curatedScenes.getOrNull(sceneIdx)?.title.orEmpty()}"
                }
            }
        })
        buildUi()
        playScene(0)
        scheduleAutoHideHud()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopAmbientAudio()
        try { player.stop() } catch (_: Throwable) { }
        try { player.release() } catch (_: Throwable) { }
        io.shutdownNow()
        thumbCache.evictAll()
        super.onDestroy()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun pillBg(active: Boolean, focused: Boolean): GradientDrawable {
        val fill = when {
            focused -> Color.parseColor("#0EA5E9")
            active -> Color.argb(225, 2, 132, 199)
            else -> Color.argb(180, 10, 18, 30)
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
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(13), dp(8), dp(13), dp(8))
            isFocusable = true
            isFocusableInTouchMode = true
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

    private fun restoreCachedSceneUrls() {
        val prefs = getSharedPreferences("live_wp_url_cache", Context.MODE_PRIVATE)
        curatedScenes.forEach { scene ->
            val raw = prefs.getString("scene_${scene.id}", null) ?: return@forEach
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val u = arr.optString(i, "")
                    if (u.startsWith("https://") && !scene.candidateUrls.contains(u)) {
                        scene.candidateUrls.add(u)
                    }
                }
            } catch (_: Throwable) { }
        }
    }

    private fun saveCachedSceneUrls(scene: SceneItem) {
        if (scene.candidateUrls.isEmpty()) return
        val prefs = getSharedPreferences("live_wp_url_cache", Context.MODE_PRIVATE)
        val arr = JSONArray()
        scene.candidateUrls.take(8).forEach { arr.put(it) }
        prefs.edit().putString("scene_${scene.id}", arr.toString()).apply()
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#050811"))
        }

        playerView = PlayerView(this).apply {
            this.player = this@LiveWallpapersActivity.player
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            visibility = View.INVISIBLE
        }
        root.addView(
            playerView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        )

        // Minimal sleek buffering overlay (no cartoon drawings)
        loadingWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(210, 5, 8, 17))
            addView(ProgressBar(this@LiveWallpapersActivity).apply {
                isIndeterminate = true
            }, LinearLayout.LayoutParams(dp(50), dp(50)))
            loadingText = TextView(this@LiveWallpapersActivity).apply {
                text = "جارٍ تجهيز المشهد الحقيقي عالي الدقة..."
                setTextColor(Color.rgb(226, 232, 240))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(14), dp(24), 0)
            }
            addView(loadingText)
        }
        root.addView(
            loadingWrap,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        scrimView = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.argb(200, 3, 10, 18), Color.argb(12, 3, 10, 18), Color.argb(145, 3, 10, 18))
            )
        }
        root.addView(scrimView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        hudContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(18), dp(24), dp(20))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        exitBtn = makeChip("↩ خروج") { finish() }
        topRow.addView(exitBtn)
        statusTv = TextView(this).apply {
            text = "🌅 الخلفيات الحية السينمائية (HD)"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), 0, dp(16), 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        topRow.addView(statusTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        fetchBtn = makeChip("🌐 جلب خلفيات حية من الإنترنت") { openOnlineVideoGalleryDialog() }
        topRow.addView(fetchBtn)
        hudContainer.addView(topRow)

        hudContainer.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        sceneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        rebuildSceneChips()
        hudContainer.addView(sceneRow)

        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        prevBtn = makeChip("◀ السابق") { playScene((sceneIdx - 1 + curatedScenes.size) % curatedScenes.size) }
        nextBtn = makeChip("التالي ▶") { playScene((sceneIdx + 1) % curatedScenes.size) }
        soundBtn = makeChip(audioOptions[activeAudioIdx].label) { cycleAudio() }
        timerBtn = makeChip("⏱ المؤقت: بدون") { cycleTimer() }
        hideBtn = makeChip("👁 إخفاء الأزرار") { setHudVisible(false) }

        listOf(prevBtn, nextBtn, soundBtn, timerBtn, hideBtn).forEach { b ->
            ctrlRow.addView(
                b,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(dp(6), dp(4), dp(6), dp(4))
                }
            )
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

    private fun rebuildSceneChips() {
        sceneRow.removeAllViews()
        sceneBtns.clear()
        curatedScenes.take(6).forEachIndexed { idx, s ->
            val b = makeChip(s.title, idx == sceneIdx) { playScene(idx) }
            sceneBtns.add(b)
            sceneRow.addView(
                b,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(8))
                }
            )
        }
    }

    private fun scheduleAutoHideHud() {
        handler.removeCallbacks(autoHideHudRunnable)
        handler.postDelayed(autoHideHudRunnable, 4000L)
    }

    private fun setHudVisible(show: Boolean) {
        hudVisible = show
        val vis = if (show) View.VISIBLE else View.GONE
        hudContainer.visibility = vis
        scrimView.visibility = vis
        if (show) {
            scheduleAutoHideHud()
            if (currentFocus == null || currentFocus == exitBtn) {
                nextBtn.post { nextBtn.requestFocus() }
            }
        }
    }

    private fun playScene(idx: Int) {
        if (curatedScenes.isEmpty()) return
        sceneIdx = ((idx % curatedScenes.size) + curatedScenes.size) % curatedScenes.size
        activeCandidateIdx = 0
        val scene = curatedScenes[sceneIdx]
        val token = ++currentResolveToken

        try { player.stop() } catch (_: Throwable) { }
        playerView.visibility = View.INVISIBLE
        loadingWrap.visibility = View.VISIBLE
        loadingText.text = "جارٍ تشغيل مشهد حقيقي: ${scene.title}"
        statusTv.text = "⏳ ${scene.title}"

        sceneBtns.forEachIndexed { i, b ->
            val act = i == sceneIdx
            b.tag = act
            b.background = pillBg(act, b.hasFocus())
        }

        if (activeAudioIdx > 0 && scene.audioIdx != activeAudioIdx) {
            setAmbientAudio(scene.audioIdx)
        }

        if (scene.candidateUrls.isNotEmpty()) {
            startCandidateVideo(scene.candidateUrls[0])
        }

        // Always resolve fresh verified HD URLs in background if cache is empty or small
        if (scene.candidateUrls.size < 2) {
            io.execute {
                val found = resolveRealVideosForScene(scene)
                handler.post {
                    if (isFinishing || token != currentResolveToken) return@post
                    val addedNew = found.filter { !scene.candidateUrls.contains(it) }
                    if (addedNew.isNotEmpty()) {
                        val wasEmpty = scene.candidateUrls.isEmpty()
                        scene.candidateUrls.addAll(addedNew)
                        saveCachedSceneUrls(scene)
                        if (wasEmpty) {
                            activeCandidateIdx = 0
                            startCandidateVideo(scene.candidateUrls[0])
                        }
                    } else if (scene.candidateUrls.isEmpty()) {
                        loadingText.text = "تعذّر العثور على فيديو متاح حالياً — جرّب «جلب خلفيات حية من الإنترنت»"
                        statusTv.text = "⚠ ${scene.title} (تحقّق من الاتصال)"
                    }
                }
            }
        }
    }

    private fun startCandidateVideo(url: String) {
        if (!url.startsWith("https://")) {
            tryNextCandidateForCurrentScene()
            return
        }
        val tok = ++candidateToken
        try {
            loadingWrap.visibility = View.VISIBLE
            playerView.visibility = View.INVISIBLE
            player.stop()
            player.clearMediaItems()
            player.setMediaItem(MediaItem.fromUri(url))
            player.repeatMode = Player.REPEAT_MODE_ONE
            player.playWhenReady = true
            player.prepare()
            // Smart failover: if not ready within 4 seconds, try next candidate
            handler.postDelayed({
                if (candidateToken == tok && player.playbackState != Player.STATE_READY) {
                    tryNextCandidateForCurrentScene()
                }
            }, 4000L)
        } catch (_: Throwable) {
            tryNextCandidateForCurrentScene()
        }
    }

    private fun tryNextCandidateForCurrentScene() {
        val scene = curatedScenes.getOrNull(sceneIdx) ?: return
        activeCandidateIdx++
        if (activeCandidateIdx < scene.candidateUrls.size) {
            loadingText.text = "جارٍ التحويل إلى جودة بديلة: ${scene.title}"
            startCandidateVideo(scene.candidateUrls[activeCandidateIdx])
        } else {
            // Try resolving fresh videos once before reporting error
            val token = currentResolveToken
            loadingText.text = "جارٍ البحث عن بث فيديو بديل لـ ${scene.title}..."
            io.execute {
                val fresh = resolveRealVideosForScene(scene).filter { !scene.candidateUrls.contains(it) }
                handler.post {
                    if (isFinishing || token != currentResolveToken) return@post
                    if (fresh.isNotEmpty()) {
                        scene.candidateUrls.addAll(fresh)
                        saveCachedSceneUrls(scene)
                        startCandidateVideo(scene.candidateUrls[activeCandidateIdx])
                    } else {
                        loadingText.text = "تعذّر تشغيل هذا المصدر الآن — اضغط «التالي ▶» أو «جلب خلفيات حية من الإنترنت»"
                        statusTv.text = "⚠ ${scene.title}"
                    }
                }
            }
        }
    }

    private fun resolveRealVideosForScene(scene: SceneItem): List<String> {
        val urls = LinkedHashSet<String>()
        scene.nasaQuery?.let { q ->
            fetchNasaVideos(q, limit = 3).forEach { urls.add(it.videoUrl) }
        }
        for (aq in scene.archiveQueries) {
            if (urls.size >= 5) break
            fetchArchiveVideos(aq, limit = 4).forEach { urls.add(it) }
        }
        for (wq in scene.wikiQueries) {
            if (urls.size >= 8) break
            fetchWikimediaVideos(wq, limit = 6).forEach { urls.add(it.videoUrl) }
        }
        return urls.toList()
    }

    private fun fetchArchiveVideos(query: String, limit: Int): List<String> {
        val out = mutableListOf<String>()
        var conn: HttpURLConnection? = null
        try {
            val encQ = URLEncoder.encode(query, "UTF-8")
            val api = "https://archive.org/advancedsearch.php?q=$encQ&fl[]=identifier&fl[]=downloads&sort[]=downloads+desc&rows=$limit&output=json"
            conn = (URL(api).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 9000; setRequestProperty("User-Agent", officialUserAgent)
            }
            if (conn.responseCode !in 200..299) return out
            val docs = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONObject("response")?.optJSONArray("docs") ?: return out
            for (i in 0 until docs.length()) {
                val id = docs.optJSONObject(i)?.optString("identifier", "").orEmpty().trim()
                if (id.isBlank()) continue
                val mp4 = resolveBestArchiveMp4(id)
                if (mp4 != null) out.add(mp4)
                if (out.size >= limit) break
            }
        } catch (_: Throwable) { } finally { conn?.disconnect() }
        return out
    }

    private fun resolveBestArchiveMp4(identifier: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val encId = URLEncoder.encode(identifier, "UTF-8")
            conn = (URL("https://archive.org/metadata/$encId").openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000; readTimeout = 8000; setRequestProperty("User-Agent", officialUserAgent)
            }
            if (conn.responseCode !in 200..299) return null
            val files = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONArray("files") ?: return null
            val candidates = mutableListOf<Pair<String, Long>>()
            for (i in 0 until files.length()) {
                val f = files.optJSONObject(i) ?: continue
                val name = f.optString("name", "")
                if (!name.lowercase().endsWith(".mp4")) continue
                val low = name.lowercase()
                if (low.contains("ia.mp4") || low.contains("_thumb")) continue
                val size = f.optString("size", "0").toLongOrNull() ?: 0L
                if (size in 800_000L..650_000_000L) {
                    candidates.add(name to size)
                }
            }
            if (candidates.isEmpty()) return null
            // Prefer balanced HD size (~15–150 MB) for crisp TV playback & fast start
            val best = candidates.sortedBy { (_, sz) ->
                when {
                    sz in 5_000_000L..120_000_000L -> sz
                    sz < 5_000_000L -> sz + 200_000_000L
                    else -> sz + 400_000_000L
                }
            }.first().first
            val encodedPath = best.split("/").joinToString("/") { seg ->
                URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
            }
            "https://archive.org/download/$encId/$encodedPath"
        } catch (_: Throwable) { null } finally { conn?.disconnect() }
    }

    private fun fetchNasaVideos(query: String, limit: Int): List<OnlineVideoItem> {
        val out = mutableListOf<OnlineVideoItem>()
        var conn: HttpURLConnection? = null
        try {
            val q = URLEncoder.encode(query, "UTF-8")
            conn = (URL("https://images-api.nasa.gov/search?q=$q&media_type=video&page_size=$limit").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 9000; setRequestProperty("User-Agent", officialUserAgent)
            }
            if (conn.responseCode !in 200..299) return out
            val items = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONObject("collection")?.optJSONArray("items") ?: return out
            for (i in 0 until items.length()) {
                val it = items.optJSONObject(i) ?: continue
                val href = it.optString("href", "")
                val title = it.optJSONArray("data")?.optJSONObject(0)?.optString("title", "فيديو NASA HD").orEmpty()
                val links = it.optJSONArray("links")
                var thumb: String? = null
                if (links != null) {
                    for (j in 0 until links.length()) {
                        val lk = links.optJSONObject(j) ?: continue
                        val rel = lk.optString("rel", "")
                        val lu = lk.optString("href", "")
                        if (rel == "preview" && lu.startsWith("https://")) { thumb = lu; break }
                    }
                }
                if (!href.startsWith("https://")) continue
                val c2 = (URL(href).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000; readTimeout = 7000; setRequestProperty("User-Agent", officialUserAgent)
                }
                try {
                    val arr = JSONArray(c2.inputStream.bufferedReader().use { it.readText() })
                    var chosen: String? = null
                    for (k in 0 until arr.length()) {
                        val u = arr.optString(k, "")
                        if (u.startsWith("https://") && u.lowercase().endsWith(".mp4") &&
                            (u.contains("medium") || u.contains("mobile") || u.contains("small") || u.contains("orig"))
                        ) {
                            chosen = u
                            if (u.contains("medium")) break
                        }
                    }
                    if (chosen != null) {
                        out.add(OnlineVideoItem(title, chosen, thumb, "NASA HD", 0.0))
                    }
                } catch (_: Throwable) { } finally { c2.disconnect() }
            }
        } catch (_: Throwable) { } finally { conn?.disconnect() }
        return out
    }

    private fun bestDerivativeUrl(derivs: org.json.JSONArray?): String? {
        if (derivs == null) return null
        val preferred = mutableListOf<Pair<Int, String>>()
        for (i in 0 until derivs.length()) {
            val d = derivs.optJSONObject(i) ?: continue
            val src = d.optString("src", "")
            if (!src.startsWith("https://")) continue
            val low = src.lowercase()
            val rank = when {
                low.contains("720p.vp9.webm") -> 0
                low.contains("480p.vp9.webm") -> 1
                low.endsWith(".mp4") -> 2
                low.contains("vp9.webm") -> 3
                low.endsWith(".webm") -> 4
                else -> 5
            }
            preferred.add(rank to src)
        }
        if (preferred.isEmpty()) return null
        preferred.sortBy { it.first }
        return preferred.first().second
    }

    private fun fetchWikimediaVideos(query: String, limit: Int): List<OnlineVideoItem> {
        val out = mutableListOf<OnlineVideoItem>()
        var conn: HttpURLConnection? = null
        try {
            val enc = URLEncoder.encode("filetype:video $query", "UTF-8")
            val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$enc&gsrnamespace=6&gsrlimit=$limit&prop=videoinfo|imageinfo&viprop=url|derivatives&iiprop=url&iiurlwidth=400&format=json"
            conn = (URL(api).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000; readTimeout = 10000; setRequestProperty("User-Agent", officialUserAgent)
            }
            if (conn.responseCode !in 200..299) return out
            val pages = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONObject("query")?.optJSONObject("pages") ?: return out
            val keys = pages.keys()
            while (keys.hasNext()) {
                val p = pages.optJSONObject(keys.next()) ?: continue
                val rawTitle = p.optString("title", "").removePrefix("File:")
                    .substringBeforeLast(".")
                    .replace("_", " ")
                    .trim()
                val vi = p.optJSONArray("videoinfo")?.optJSONObject(0)
                val ii = p.optJSONArray("imageinfo")?.optJSONObject(0)
                val derivs = vi?.optJSONArray("derivatives")
                val u = bestDerivativeUrl(derivs) ?: vi?.optString("url", "").orEmpty()
                val thumb = ii?.optString("thumburl", "")?.takeIf { it.startsWith("https://") }
                val sizeBytes = vi?.optLong("size", 0L) ?: ii?.optLong("size", 0L) ?: 0L
                val sizeMb = if (sizeBytes > 0) sizeBytes / (1024.0 * 1024.0) else 0.0
                val mime = (vi?.optString("mime", "") ?: "").lowercase()
                if (u.startsWith("https://") && (mime.contains("mp4") || mime.contains("webm") || u.lowercase().endsWith(".webm") || u.lowercase().endsWith(".mp4"))) {
                    val niceTitle = if (rawTitle.isNotBlank()) rawTitle.take(46) else "مشهد طبيعي حي"
                    out.add(OnlineVideoItem(niceTitle, u, thumb, "Wikimedia", sizeMb))
                }
            }
        } catch (_: Throwable) { } finally { conn?.disconnect() }
        return out
    }

    /**
     * Online Real-Video Gallery Dialog with REAL Wikimedia Commons & NASA thumbnails.
     * Preserves previous D-Pad focus on dismiss (never jumps to exitBtn).
     */
    private fun openOnlineVideoGalleryDialog() {
        val previousFocus = currentFocus
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(12, 22, 38), Color.rgb(6, 11, 22))
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(2), Color.parseColor("#38BDF8"))
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val titleTv = TextView(this).apply {
            text = "🌐 معرض الخلفيات الحية الحقيقية (صور مصغرة مباشرة)"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = makeChip("إغلاق") { dialog.dismiss() }
        header.addView(titleTv)
        header.addView(closeBtn)
        shell.addView(header)

        val infoTv = TextView(this).apply {
            text = "⏳ جارٍ جلب عشرات مقاطع الطبيعة الحقيقية من Wikimedia Commons و NASA..."
            textSize = 13.5f
            setTextColor(Color.rgb(148, 210, 255))
            setPadding(0, dp(8), 0, dp(10))
        }
        shell.addView(infoTv)

        val scroll = ScrollView(this).apply { isFillViewport = false }
        val gridContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(gridContainer)
        shell.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        dialog.setContentView(shell)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.84f)
            val dm = resources.displayMetrics
            setLayout((dm.widthPixels * 0.90f).toInt(), (dm.heightPixels * 0.86f).toInt())
        }
        dialog.setOnDismissListener {
            val restoreTarget = previousFocus?.takeIf { it.isAttachedToWindow && it != exitBtn } ?: fetchBtn
            restoreTarget.post { try { restoreTarget.requestFocus() } catch (_: Throwable) { } }
            scheduleAutoHideHud()
        }
        dialog.show()
        closeBtn.requestFocus()

        io.execute {
            val collected = LinkedHashMap<String, OnlineVideoItem>()
            fetchWikimediaVideos("nature waterfall ocean fireplace clouds aurora", limit = 24).forEach {
                collected[it.videoUrl] = it
            }
            fetchWikimediaVideos("forest rain sunset waves stars", limit = 16).forEach {
                collected.putIfAbsent(it.videoUrl, it)
            }
            fetchNasaVideos("earth aurora space sunset", limit = 6).forEach {
                collected.putIfAbsent(it.videoUrl, it)
            }
            val list = collected.values.sortedByDescending { !it.thumbUrl.isNullOrBlank() }

            handler.post {
                if (!dialog.isShowing || isFinishing) return@post
                if (list.isEmpty()) {
                    infoTv.text = "⚠ لم تصل نتائج حالياً — تحقّق من الاتصال بالإنترنت وأعد المحاولة."
                    return@post
                }
                infoTv.text = "✔ تم جلب ${list.size} فيديو حقيقي — اختر أي مشهد بالريموت لتشغيله فوراً كخلفية حية"
                gridContainer.removeAllViews()
                var row: LinearLayout? = null
                var firstCard: View? = null

                list.forEachIndexed { idx, item ->
                    if (idx % 3 == 0) {
                        row = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            layoutDirection = View.LAYOUT_DIRECTION_RTL
                        }
                        gridContainer.addView(
                            row,
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                topMargin = if (idx == 0) 0 else dp(10)
                            }
                        )
                    }
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                        isFocusable = true
                        isFocusableInTouchMode = true
                        background = GradientDrawable().apply {
                            cornerRadius = dp(14).toFloat()
                            setColor(Color.rgb(18, 29, 49))
                            setStroke(dp(1), Color.argb(90, 148, 163, 184))
                        }
                        setOnFocusChangeListener { v, has ->
                            v.animate().scaleX(if (has) 1.04f else 1f).scaleY(if (has) 1.04f else 1f).setDuration(120).start()
                            (v.background as? GradientDrawable)?.setStroke(
                                dp(if (has) 3 else 1),
                                if (has) Color.parseColor("#FFD54F") else Color.argb(90, 148, 163, 184)
                            )
                        }
                        setOnClickListener {
                            val newScene = SceneItem(
                                id = "online_${item.videoUrl.hashCode()}",
                                title = "🎬 ${item.title.take(28)}",
                                candidateUrls = mutableListOf(item.videoUrl),
                                audioIdx = activeAudioIdx,
                                archiveQueries = emptyList(),
                                wikiQueries = emptyList(),
                                thumbUrl = item.thumbUrl
                            )
                            curatedScenes.add(newScene)
                            dialog.dismiss()
                            playScene(curatedScenes.lastIndex)
                        }
                    }

                    val thumbHost = FrameLayout(this).apply {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(Color.rgb(9, 15, 28))
                        }
                    }
                    val thumbIv = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setBackgroundColor(Color.rgb(9, 15, 28))
                    }
                    thumbHost.addView(thumbIv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(112)))
                    thumbHost.addView(TextView(this).apply {
                        text = item.source
                        textSize = 10f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        setPadding(dp(7), dp(2), dp(7), dp(2))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(8).toFloat()
                            setColor(Color.argb(190, 2, 132, 199))
                        }
                    }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
                        setMargins(dp(6), dp(6), dp(6), dp(6))
                    })
                    card.addView(thumbHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(112)))

                    card.addView(TextView(this).apply {
                        text = item.title
                        textSize = 12.5f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(dp(2), dp(6), dp(2), dp(2))
                    })

                    val sizeLabel = if (item.sizeMb > 0.1) String.format("%.1f MB", item.sizeMb) else "HD"
                    card.addView(TextView(this).apply {
                        text = "تشغيل الآن • $sizeLabel"
                        textSize = 11f
                        setTextColor(Color.rgb(125, 211, 252))
                        setPadding(dp(2), 0, dp(2), dp(2))
                    })

                    row?.addView(
                        card,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginEnd = if (idx % 3 == 2) 0 else dp(10)
                        }
                    )
                    if (firstCard == null) firstCard = card

                    if (!item.thumbUrl.isNullOrBlank()) {
                        loadThumbnailAsync(item.thumbUrl, thumbIv)
                    }
                }
                firstCard?.post { firstCard?.requestFocus() }
            }
        }
    }

    private fun loadThumbnailAsync(url: String, target: ImageView) {
        target.tag = url
        thumbCache.get(url)?.let {
            target.setImageBitmap(it)
            return
        }
        io.execute {
            var conn: HttpURLConnection? = null
            val bmp = try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000; readTimeout = 8000; setRequestProperty("User-Agent", officialUserAgent)
                }
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }
                } else null
            } catch (_: Throwable) { null } finally { conn?.disconnect() }
            if (bmp != null) {
                thumbCache.put(url, bmp)
                handler.post {
                    if (target.tag == url && !isFinishing) {
                        target.setImageBitmap(bmp)
                    }
                }
            }
        }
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
        try { player.pause() } catch (_: Throwable) { }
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
        try { if (playerView.visibility == View.VISIBLE) player.play() } catch (_: Throwable) { }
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
