package com.wael.tvlauncher.livewallpapers

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Real Android TV DreamService for the add-on's Aerial live wallpapers.
 * Select it in system Screen saver settings. Handles playback lifecycle, rotation,
 * failover, ambient nature/Quran audio with focus handling, clock and OLED shift.
 */
class LiveWallpaperDreamService : DreamService() {

    private val handler = Handler(Looper.getMainLooper())
    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("WaelTVLauncher/1.0 (Android TV)")
        .setAllowCrossProtocolRedirects(true)

    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private var root: FrameLayout? = null
    private var clockTv: TextView? = null
    private var scenes: List<WallpaperScene> = emptyList()
    private var sceneIdx: Int = 0
    private var token: Int = 0
    private var candidateIdx: Int = 0
    private var rotateMinutes: Int = 0
    private var soundMode: String = "none"
    private var clockEnabled: Boolean = false
    private var ambientPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var oledStep: Int = 0

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                try { ambientPlayer?.pause() } catch (_: Throwable) { }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try { ambientPlayer?.setVolume(0.12f, 0.12f) } catch (_: Throwable) { }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    ambientPlayer?.setVolume(0.35f, 0.35f)
                    if (ambientPlayer?.isPlaying == false) ambientPlayer?.start()
                } catch (_: Throwable) { }
            }
        }
    }

    private val rotateRunnable = Runnable {
        if (scenes.size > 1) {
            sceneIdx = (sceneIdx + 1) % scenes.size
            playCurrent()
        }
    }

    private val clockRunnable = object : Runnable {
        override fun run() {
            val tv = clockTv ?: return
            tv.text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            if (clockEnabled) handler.postDelayed(this, 30_000L)
        }
    }

    private val shiftRunnable = object : Runnable {
        override fun run() {
            val r = root ?: return
            oledStep = (oledStep + 1) % 4
            val off = arrayOf(intArrayOf(0, 0), intArrayOf(5, 3), intArrayOf(-4, -5), intArrayOf(3, -2))[oledStep]
            r.animate().translationX(dp(off[0]).toFloat()).translationY(dp(off[1]).toFloat()).setDuration(1800L).start()
            handler.postDelayed(this, 45_000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        try { setScreenBright(true) } catch (_: Throwable) { }

        val prefs = LiveWallpaperSettings.prefs(this)
        val category = LiveWallpaperSettings.normalizeCategory(
            prefs.getString(LiveWallpaperSettings.KEY_CATEGORY, null)
                ?: prefs.getString("liveWpSource", null)
        )
        soundMode = LiveWallpaperSettings.normalizeSound(prefs.getString(LiveWallpaperSettings.KEY_SOUND, "none"))
        rotateMinutes = LiveWallpaperSettings.normalizeRotate(prefs.getInt(LiveWallpaperSettings.KEY_ROTATE, 0))
        clockEnabled = prefs.getBoolean(LiveWallpaperSettings.KEY_CLOCK, false)
        val lastSceneId = prefs.getString(LiveWallpaperSettings.KEY_LAST_SCENE, null)

        val aerial = LiveWallpaperCatalog.loadAerialScenes(this, LiveWallpaperCatalog.supportsHevc())
        scenes = when (category) {
            "quick" -> LiveWallpaperCatalog.quickScenes()
            else -> aerial.filter { it.category == category }.ifEmpty { LiveWallpaperCatalog.quickScenes() }
        }
        val restored = if (lastSceneId != null) scenes.indexOfFirst { it.id == lastSceneId } else -1
        sceneIdx = if (restored >= 0) restored else 0

        val frame = FrameLayout(this).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        root = frame
        val pv = PlayerView(this).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        playerView = pv
        frame.addView(pv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val tv = TextView(this).apply {
            setTextColor(android.graphics.Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
            visibility = if (clockEnabled) View.VISIBLE else View.GONE
        }
        clockTv = tv
        frame.addView(tv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
            topMargin = dp(24)
            marginEnd = dp(34)
        })
        setContentView(frame)

        val exo = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
            .build()
        exo.repeatMode = Player.REPEAT_MODE_ONE
        exo.volume = 0f
        exo.playWhenReady = true
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    handler.removeCallbacks(failoverRunnable)
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                handler.post { failover() }
            }
        })
        player = exo
        pv.player = exo

        if (clockEnabled) handler.post(clockRunnable)
        handler.postDelayed(shiftRunnable, 45_000L)
        startAmbientAudio()
        playCurrent()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private val failoverRunnable = Runnable {
        val exo = player ?: return@Runnable
        if (exo.playbackState != Player.STATE_READY) failover()
    }

    private fun playCurrent() {
        val exo = player ?: return
        val scene = scenes.getOrNull(sceneIdx) ?: return
        token += 1
        candidateIdx = 0
        attempt(scene, token)
        handler.removeCallbacks(rotateRunnable)
        if (rotateMinutes > 0) handler.postDelayed(rotateRunnable, rotateMinutes * 60_000L)
    }

    private fun attempt(scene: WallpaperScene, tok: Int) {
        val exo = player ?: return
        if (tok != token) return
        val url = scene.candidateUrls.getOrNull(candidateIdx)
        if (url == null) {
            if (scenes.size > 1) {
                sceneIdx = (sceneIdx + 1) % scenes.size
                playCurrent()
            }
            return
        }
        try {
            exo.stop()
            exo.clearMediaItems()
            exo.setMediaItem(MediaItem.fromUri(url))
            exo.repeatMode = Player.REPEAT_MODE_ONE
            exo.volume = 0f
            exo.playWhenReady = true
            exo.prepare()
            handler.removeCallbacks(failoverRunnable)
            handler.postDelayed(failoverRunnable, 14_000L)
        } catch (_: Throwable) {
            failover()
        }
    }

    private fun failover() {
        val scene = scenes.getOrNull(sceneIdx) ?: return
        candidateIdx += 1
        if (candidateIdx < scene.candidateUrls.size) {
            attempt(scene, token)
        } else if (scenes.size > 1) {
            sceneIdx = (sceneIdx + 1) % scenes.size
            playCurrent()
        }
    }

    private fun requestAudioFocus(): Boolean {
        return try {
            val am = getSystemService(AudioManager::class.java) ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Throwable) { false }
    }

    private fun abandonAudioFocus() {
        try {
            val am = getSystemService(AudioManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Throwable) { }
        audioFocusRequest = null
    }

    private fun startAmbientAudio() {
        if (soundMode == "none") return
        stopAmbientAudio()
        val mode = soundMode
        val url = if (mode == "quran") "https://backup.qurango.net/radio/mix"
        else "https://actions.google.com/sounds/v1/ambiences/jungle_atmosphere_afternoon.ogg"
        try { requestAudioFocus() } catch (_: Throwable) { }
        try {
            val mp = MediaPlayer()
            ambientPlayer = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.isLooping = (mode == "nature")
            mp.setDataSource(url)
            mp.setVolume(0.35f, 0.35f)
            mp.setOnPreparedListener { p -> if (ambientPlayer === p && soundMode == mode) { try { p.start() } catch (_: Throwable) { } } }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
        } catch (_: Throwable) {
            stopAmbientAudio()
        }
    }

    private fun stopAmbientAudio() {
        try { ambientPlayer?.stop() } catch (_: Throwable) { }
        try { ambientPlayer?.release() } catch (_: Throwable) { }
        ambientPlayer = null
        abandonAudioFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        stopAmbientAudio()
        try { player?.release() } catch (_: Throwable) { }
        player = null
        super.onDetachedFromWindow()
    }
}
