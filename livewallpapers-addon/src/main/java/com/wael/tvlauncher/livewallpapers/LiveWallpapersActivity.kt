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
import android.widget.HorizontalScrollView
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
    private lateinit var prevBtn: TextView
    private lateinit var nextBtn: TextView
    private lateinit var soundBtn: TextView
    private lateinit var rotateBtn: TextView
    private lateinit var timerBtn: TextView
    private lateinit var aerialAppBtn: TextView
    private lateinit var hideBtn: TextView
    private lateinit var sceneRow: LinearLayout
    private lateinit var screenOffOverlay: View

    private var hudVisible = true
    private var isScreenOff = false
    private var ambientPlayer: MediaPlayer? = null
    private var sleepDeadlineMs = 0L
    private var currentResolveToken = 0
    private var currentSceneTitle: String = "🌅 الخلفيات الحية السينمائية (HD)"
    private val aerialScenes = mutableListOf<OnlineVideoItem>()
    private var aerialLoading = false
    private val aerialCallbacks = mutableListOf<() -> Unit>()

    private val timerChoicesMin = listOf(0, 15, 30, 60, 90)
    private var timerIdx = 0

    private val rotateChoicesMin = listOf(0, 5, 15, 30)
    private var rotateIdx = 0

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
        SceneItem(id = "fireplace1", title = "🔥 مدفأة حطب مشتعلة دافئة 1", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/2699388/2699388-hd_1920_1080_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "fireplace2", title = "🔥 مدفأة حطب مشتعلة دافئة 2", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/41437522/17766594_1920_1080_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "fireplace3", title = "🔥 مدفأة حطب مشتعلة دافئة 3", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/27878156/12253088_1920_1080_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "fireplace4", title = "🔥 مدفأة حطب مشتعلة دافئة 4", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/13270910/13270910-uhd_2560_1440_60fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "rain1", title = "🌧️ مطر هادئ في الغابة 1", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/13446069/13446069-hd_1920_1080_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "rain2", title = "🌧️ مطر هادئ في الغابة 2", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/39621813/16888950_1920_1080_60fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "rain3", title = "🌧️ مطر هادئ في الغابة 3", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/933704/933704-uhd_2560_1440_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "rain4", title = "🌧️ مطر هادئ في الغابة 4", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/16271810/16271810-uhd_2560_1440_25fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "waterfall1", title = "🌊 شلال وأنهار جارية 1", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/17039777/17039777-hd_1920_1080_24fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "waterfall2", title = "🌊 شلال وأنهار جارية 2", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/17259121/17259121-uhd_2560_1440_60fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "waterfall3", title = "🌊 شلال وأنهار جارية 3", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/18483699/18483699-uhd_2560_1440_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "waterfall4", title = "🌊 شلال وأنهار جارية 4", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/26855460/12022109_1920_1080_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "ocean1", title = "🌅 أمواج المحيط وغروب 1", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/4188836/4188836-uhd_2732_1440_24fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "ocean2", title = "🌅 أمواج المحيط وغروب 2", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/1093650/1093650-uhd_2560_1440_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "ocean3", title = "🌅 أمواج المحيط وغروب 3", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/855633/855633-hd_1920_1080_25fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "ocean4", title = "🌅 أمواج المحيط وغروب 4", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/31980455/13627111_1920_1080_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "forest1", title = "🌲 غابات خضراء وجبال وغيوم 1", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/13761353/13761353-uhd_2560_1440_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "forest2", title = "🌲 غابات خضراء وجبال وغيوم 2", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/32964226/14049382_2560_1440_60fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "forest3", title = "🌲 غابات خضراء وجبال وغيوم 3", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/19197655/19197655-hd_1920_1080_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "forest4", title = "🌲 غابات خضراء وجبال وغيوم 4", candidateUrls = mutableListOf("https://videos.pexels.com/video-files/33669689/14305094_2560_1440_30fps.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "space1", title = "🚀 NASA: الأرض والفضاء والشفق 1", candidateUrls = mutableListOf("https://images-assets.nasa.gov/video/jsc2015m000270/jsc2015m000270~small.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "space2", title = "🚀 NASA: الأرض والفضاء والشفق 2", candidateUrls = mutableListOf("https://images-assets.nasa.gov/video/art001m1013321641_1/art001m1013321641_1~small.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "space3", title = "🚀 NASA: الأرض والفضاء والشفق 3", candidateUrls = mutableListOf("https://svs.gsfc.nasa.gov/vis/a010000/a014800/a014835/BillDunford_May2024Aurora2_H264.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList()),
        SceneItem(id = "space4", title = "🚀 NASA: الأرض والفضاء والشفق 4", candidateUrls = mutableListOf("https://svs.gsfc.nasa.gov/vis/a010000/a011400/a011474/Earth_Illuminated-540-MASTER_high.mp4"), audioIdx = 0, archiveQueries = emptyList(), wikiQueries = emptyList())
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
        AmbientAudio("🌿 نسيم الغابة", "https://actions.google.com/sounds/v1/ambiences/jungle_atmosphere_afternoon.ogg"),
        AmbientAudio("📻 إذاعة القرآن", "https://backup.qurango.net/radio/mix")
    )
    private var activeAudioIdx = 0

    private val autoRotateRunnable = Runnable {
        if (!isFinishing && !isScreenOff && rotateChoicesMin[rotateIdx] > 0) {
            playScene((sceneIdx + 1) % curatedScenes.size)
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
        player.volume = 0f
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    handler.post {
                        if (isFinishing) return@post
                        loadingWrap.visibility = View.GONE
                        playerView.visibility = View.VISIBLE
                        statusTv.text = "🎬 $currentSceneTitle"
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
        val lp = getSharedPreferences("live_wp_prefs", Context.MODE_PRIVATE)
        val savedRotMin = lp.getInt("rotate_min", 0)
        rotateIdx = rotateChoicesMin.indexOf(savedRotMin).coerceAtLeast(0)
        buildUi()
        playScene(0)
        scheduleAutoHideHud()
    }

    override fun onResume() {
        super.onResume()
        refreshAerialBtnLabel()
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
        hudContainer.addView(topRow)

        hudContainer.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        val quickHeader = TextView(this).apply {
            text = "⚡ مشاهد سريعة فورية (Instant Quick Scenes)"
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(2))
        }
        hudContainer.addView(quickHeader)

        sceneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        rebuildSceneChips()
        val sceneScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(sceneRow)
        }
        hudContainer.addView(sceneScroll)

        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        prevBtn = makeChip("◀ السابق") { playScene((sceneIdx - 1 + curatedScenes.size) % curatedScenes.size) }
        nextBtn = makeChip("التالي ▶") { playScene((sceneIdx + 1) % curatedScenes.size) }
        soundBtn = makeChip(audioOptions[activeAudioIdx].label) { cycleAudio() }
        rotateBtn = makeChip(rotateLabel()) { cycleRotate() }
        timerBtn = makeChip("⏱ المؤقت: بدون") { cycleTimer() }
        aerialAppBtn = makeChip(aerialLabel()) { AerialViewsInstaller.openOrInstall(this) }
        hideBtn = makeChip("👁 إخفاء الأزرار") { setHudVisible(false) }

        listOf(prevBtn, nextBtn, soundBtn, rotateBtn, timerBtn, aerialAppBtn, hideBtn).forEach { b ->
            ctrlRow.addView(
                b,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(dp(5), dp(4), dp(5), dp(4))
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
        curatedScenes.forEachIndexed { idx, s ->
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
        currentSceneTitle = scene.title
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

        scheduleAutoRotate()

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
            player.volume = 0f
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
        // Wikimedia Commons open/random video search removed (inappropriate content). Only seeded NASA/Pexels URLs are used.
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

    private fun rotateLabel(): String {
        val m = rotateChoicesMin[rotateIdx]
        return if (m <= 0) "🔄 التبديل: إيقاف" else "🔄 تبديل: كل $m د"
    }

    private fun cycleRotate() {
        rotateIdx = (rotateIdx + 1) % rotateChoicesMin.size
        val m = rotateChoicesMin[rotateIdx]
        getSharedPreferences("live_wp_prefs", Context.MODE_PRIVATE).edit().putInt("rotate_min", m).apply()
        rotateBtn.text = rotateLabel()
        scheduleAutoRotate()
    }

    private fun scheduleAutoRotate() {
        handler.removeCallbacks(autoRotateRunnable)
        val m = rotateChoicesMin[rotateIdx]
        if (m > 0 && !isScreenOff) {
            handler.postDelayed(autoRotateRunnable, m * 60_000L)
        }
    }

    private fun aerialLabel(): String =
        if (AerialViewsInstaller.isInstalled(this)) "🚀 فتح Aerial Views 4K" else "⬇️ تثبيت Aerial Views 4K"

    private fun refreshAerialBtnLabel() {
        if (::aerialAppBtn.isInitialized) aerialAppBtn.text = aerialLabel()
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
        handler.removeCallbacks(autoRotateRunnable)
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
        scheduleAutoRotate()
        setHudVisible(true)
    }

    private fun ensureAerialScenes(onReady: () -> Unit) {
        if (aerialScenes.isNotEmpty()) { onReady(); return }
        aerialCallbacks.add(onReady)
        if (aerialLoading) return
        aerialLoading = true
        io.execute {
            val collected = LinkedHashSet<OnlineVideoItem>()
            val manifestUrls = listOf(
                "https://raw.githubusercontent.com/theothernt/AerialViews/master/app/src/main/res/raw/tvos27.json",
                "https://raw.githubusercontent.com/theothernt/AerialViews/master/app/src/main/res/raw/comm1.json",
                "https://raw.githubusercontent.com/theothernt/AerialViews/master/app/src/main/res/raw/comm2.json",
                "https://raw.githubusercontent.com/theothernt/AerialViews/master/app/src/main/res/raw/fireos8.json",
                "https://raw.githubusercontent.com/OrangeJedi/Aerial/master/videos.json"
            )
            for (murl in manifestUrls) {
                try {
                    val conn = (URL(murl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10000; readTimeout = 15000; setRequestProperty("User-Agent", officialUserAgent)
                    }
                    if (conn.responseCode !in 200..299) { conn.disconnect(); continue }
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    parseAerialManifest(text, collected)
                } catch (_: Throwable) { }
            }
            handler.post {
                aerialScenes.clear()
                aerialScenes.addAll(collected)
                aerialLoading = false
                val cbs = ArrayList(aerialCallbacks)
                aerialCallbacks.clear()
                cbs.forEach { it() }
            }
        }
    }

    private fun parseAerialManifest(text: String, out: MutableSet<OnlineVideoItem>) {
        val allowedScenes = setOf("nature", "landscape", "space", "sea", "beach", "countryside", "waterfall", "underwater")
        try {
            val root = org.json.JSONTokener(text).nextValue()
            if (root is org.json.JSONObject && root.has("assets")) {
                val arr = root.getJSONArray("assets")
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    val scene = a.optString("scene", "").lowercase()
                    if (scene !in allowedScenes) continue
                    val pick = pickAerialUrlAerial(a) ?: continue
                    val label = a.optString("accessibilityLabel").ifBlank { a.optString("title").ifBlank { a.optString("id") } }
                    val title = "$label ($scene)"
                    out.add(OnlineVideoItem(title, pick, null, "Aerial", 0.0))
                }
            } else if (root is org.json.JSONArray) {
                val allowedTypes = setOf("landscape", "space", "underwater")
                for (i in 0 until root.length()) {
                    val a = root.optJSONObject(i) ?: continue
                    val type = a.optString("type", "").lowercase()
                    if (type !in allowedTypes) continue
                    val src = a.optJSONObject("src") ?: continue
                    val pick = src.optString("H2641080p").takeIf { it.startsWith("https://") }
                        ?: src.optString("H2651080p").takeIf { it.startsWith("https://") }
                        ?: continue
                    val label = a.optString("name").ifBlank { a.optString("accessibilityLabel").ifBlank { a.optString("id") } }
                    val title = "$label ($type)"
                    out.add(OnlineVideoItem(title, pick, null, "Aerial", 0.0))
                }
            }
        } catch (_: Throwable) { }
    }

    private fun pickAerialUrlAerial(a: org.json.JSONObject): String? {
        for (k in listOf("url-1080-H264", "url-1080-SDR", "url-1080-HDR", "url-4K-SDR")) {
            val v = a.optString(k, "")
            if (v.startsWith("https://")) return v
        }
        return null
    }

    private fun showAerialDialog() {
        ensureAerialScenes {
            if (isFinishing) return@ensureAerialScenes
            val dialog = Dialog(this)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                setBackgroundColor(Color.parseColor("#0B1220"))
            }
            val header = TextView(this).apply {
                text = "🌐 مشاهد Aerial لايف (GitHub) — ${aerialScenes.size} مشهد"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 0, dp(8))
            }
            container.addView(header)
            val scroll = ScrollView(this)
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            aerialScenes.forEach { item ->
                val btn = makeChip(item.title) {
                    currentSceneTitle = item.title
                    startCandidateVideo(item.videoUrl)
                    dialog.dismiss()
                }
                list.addView(btn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(4), 0, dp(4)) })
            }
            if (aerialScenes.isEmpty()) {
                val empty = TextView(this).apply { text = "تعذّر جلب المشاهد — تحقق من الاتصال"; setTextColor(Color.WHITE) }
                list.addView(empty)
            }
            scroll.addView(list)
            container.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420)))
            val close = makeChip("إغلاق") { dialog.dismiss() }
            container.addView(close)
            dialog.setContentView(container)
            dialog.show()
        }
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
