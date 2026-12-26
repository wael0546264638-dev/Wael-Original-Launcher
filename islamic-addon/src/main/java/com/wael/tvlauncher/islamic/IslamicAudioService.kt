package com.wael.tvlauncher.islamic

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.annotation.RequiresApi
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * Unified Pro Audio Controller & Optional Background Foreground Service for :islamic-addon.
 * Supports MP3Quran Reciters, Live Radios, Prophets Stories, and Ruqyah tracks with:
 * - Playlist queue (Next / Prev)
 * - -30s / -10s / Play-Pause / +10s / +30s
 * - Playback speed (0.75x, 1.0x, 1.25x, 1.5x)
 * - Sleep timer
 * - Background playback keep-alive via Foreground Service
 */
object IslamicAudioController {

    interface Listener {
        fun onAudioStateChanged()
    }

    enum class PlayState { IDLE, LOADING, PLAYING, PAUSED, ERROR }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val listeners = CopyOnWriteArrayList<Listener>()

    private var player: MediaPlayer? = null
    private var appContext: Context? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null

    var playlist: List<IslamicDataEngine.AudioTrack> = emptyList()
        private set
    var currentIndex: Int = 0
        private set
    var state: PlayState = PlayState.IDLE
        private set
    var statusMessage: String = ""
        private set
    var speed: Float = 1.0f
        private set
    var backgroundEnabled: Boolean = true
        private set
    var sleepDeadlineMs: Long = 0L
        private set
    var sleepMinutes: Int = 0
        private set

    val currentTrack: IslamicDataEngine.AudioTrack?
        get() = playlist.getOrNull(currentIndex)

    private var playSeq = 0

    private val sleepTickRunnable = object : Runnable {
        override fun run() {
            if (sleepDeadlineMs > 0L) {
                if (System.currentTimeMillis() >= sleepDeadlineMs) {
                    stop()
                    return
                }
                notifyListeners()
                mainHandler.postDelayed(this, 10_000L)
            }
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> pause()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try { player?.setVolume(0.35f, 0.35f) } catch (_: Throwable) { }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                try { player?.setVolume(1.0f, 1.0f) } catch (_: Throwable) { }
            }
        }
    }

    fun addListener(l: Listener) {
        listeners.addIfAbsent(l)
    }

    fun removeListener(l: Listener) {
        listeners.remove(l)
    }

    private fun notifyListeners() {
        mainHandler.post {
            listeners.forEach { l ->
                try { l.onAudioStateChanged() } catch (_: Throwable) { }
            }
        }
    }

    fun playQueue(context: Context, tracks: List<IslamicDataEngine.AudioTrack>, startIdx: Int) {
        if (tracks.isEmpty()) return
        appContext = context.applicationContext
        playlist = tracks
        currentIndex = startIdx.coerceIn(0, tracks.lastIndex)
        playCurrent()
    }

    fun playSingle(context: Context, track: IslamicDataEngine.AudioTrack) {
        playQueue(context, listOf(track), 0)
    }

    fun next() {
        if (playlist.isEmpty()) return
        currentIndex = (currentIndex + 1) % playlist.size
        playCurrent()
    }

    fun prev() {
        if (playlist.isEmpty()) return
        currentIndex = (currentIndex - 1 + playlist.size) % playlist.size
        playCurrent()
    }

    fun togglePlayPause() {
        val mp = player ?: run {
            if (currentTrack != null) playCurrent()
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                state = PlayState.PAUSED
                statusMessage = "متوقف مؤقتاً"
                updateServiceIfNeeded()
                notifyListeners()
            } else {
                requestFocus()
                mp.start()
                applySpeedToPlayer(mp)
                state = PlayState.PLAYING
                statusMessage = ""
                updateServiceIfNeeded()
                notifyListeners()
            }
        } catch (_: Throwable) {
            playCurrent()
        }
    }

    fun pause() {
        val mp = player ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                state = PlayState.PAUSED
                statusMessage = "متوقف مؤقتاً"
                updateServiceIfNeeded()
                notifyListeners()
            }
        } catch (_: Throwable) { }
    }

    fun seekBy(deltaMs: Int) {
        val mp = player ?: return
        if (currentTrack?.isLiveStream == true) return
        try {
            val dur = mp.duration
            val cur = mp.currentPosition
            val target = if (dur > 0) (cur + deltaMs).coerceIn(0, dur) else (cur + deltaMs).coerceAtLeast(0)
            mp.seekTo(target)
            notifyListeners()
        } catch (_: Throwable) { }
    }

    fun cycleSpeed(): Float {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - speed) < 0.05f }
        speed = speeds[(idx + 1) % speeds.size]
        player?.let { applySpeedToPlayer(it) }
        notifyListeners()
        return speed
    }

    fun cycleSleepTimer(): Int {
        val choices = listOf(0, 15, 30, 45, 60, 90)
        val idx = choices.indexOf(sleepMinutes)
        sleepMinutes = choices[(idx + 1) % choices.size]
        mainHandler.removeCallbacks(sleepTickRunnable)
        if (sleepMinutes <= 0) {
            sleepDeadlineMs = 0L
        } else {
            sleepDeadlineMs = System.currentTimeMillis() + sleepMinutes * 60_000L
            mainHandler.postDelayed(sleepTickRunnable, 10_000L)
        }
        notifyListeners()
        return sleepMinutes
    }

    fun toggleBackgroundMode(context: Context): Boolean {
        appContext = context.applicationContext
        backgroundEnabled = !backgroundEnabled
        updateServiceIfNeeded()
        notifyListeners()
        return backgroundEnabled
    }

    fun remainingSleepMinutes(): Int {
        if (sleepDeadlineMs <= 0L) return 0
        val left = sleepDeadlineMs - System.currentTimeMillis()
        return if (left <= 0L) 0 else ((left + 59_999L) / 60_000L).toInt()
    }

    fun getPositionMs(): Int = try { player?.currentPosition ?: 0 } catch (_: Throwable) { 0 }
    fun getDurationMs(): Int = try { player?.duration ?: 0 } catch (_: Throwable) { 0 }

    fun stop() {
        playSeq++
        mainHandler.removeCallbacks(sleepTickRunnable)
        sleepDeadlineMs = 0L
        sleepMinutes = 0
        releasePlayerOnly()
        abandonFocus()
        state = PlayState.IDLE
        statusMessage = ""
        stopForegroundService()
        notifyListeners()
    }

    private fun releasePlayerOnly() {
        try { player?.setOnPreparedListener(null) } catch (_: Throwable) { }
        try { player?.setOnErrorListener(null) } catch (_: Throwable) { }
        try { player?.setOnCompletionListener(null) } catch (_: Throwable) { }
        try { player?.stop() } catch (_: Throwable) { }
        try { player?.release() } catch (_: Throwable) { }
        player = null
    }

    private fun playCurrent() {
        val tr = currentTrack ?: return
        val ctx = appContext ?: return
        val seq = ++playSeq
        state = PlayState.LOADING
        statusMessage = "جارٍ التحميل..."
        releasePlayerOnly()
        notifyListeners()

        io.execute {
            val urls = listOf(tr.url, tr.fallbackUrl).filter { it.startsWith("https://") }
            if (urls.isEmpty()) {
                if (seq == playSeq) {
                    state = PlayState.ERROR
                    statusMessage = "الرابط الصوتي غير صالح"
                    notifyListeners()
                }
                return@execute
            }
            tryUrlChain(ctx, seq, tr, urls, 0)
        }
    }

    private fun tryUrlChain(
        ctx: Context,
        seq: Int,
        tr: IslamicDataEngine.AudioTrack,
        urls: List<String>,
        urlIdx: Int
    ) {
        if (seq != playSeq || urlIdx >= urls.size) {
            if (seq == playSeq) {
                state = PlayState.ERROR
                statusMessage = "تعذّر تشغيل هذا المقطع حالياً"
                notifyListeners()
            }
            return
        }
        val targetUrl = urls[urlIdx]
        try {
            val mp = MediaPlayer().apply {
                setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(targetUrl)
                setOnPreparedListener { readyMp ->
                    if (seq != playSeq) {
                        try { readyMp.release() } catch (_: Throwable) { }
                        return@setOnPreparedListener
                    }
                    requestFocus()
                    readyMp.start()
                    applySpeedToPlayer(readyMp)
                    state = PlayState.PLAYING
                    statusMessage = ""
                    updateServiceIfNeeded()
                    notifyListeners()
                }
                setOnCompletionListener {
                    if (seq != playSeq) return@setOnCompletionListener
                    if (!tr.isLiveStream && playlist.size > 1) {
                        next()
                    } else {
                        state = PlayState.PAUSED
                        statusMessage = "انتهى التشغيل"
                        notifyListeners()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (seq == playSeq) {
                        try { release() } catch (_: Throwable) { }
                        if (player === this) player = null
                        io.execute { tryUrlChain(ctx, seq, tr, urls, urlIdx + 1) }
                    }
                    true
                }
                prepareAsync()
            }
            if (seq == playSeq) {
                player = mp
            } else {
                try { mp.release() } catch (_: Throwable) { }
            }
        } catch (_: Throwable) {
            tryUrlChain(ctx, seq, tr, urls, urlIdx + 1)
        }
    }

    private fun applySpeedToPlayer(mp: MediaPlayer) {
        if (currentTrack?.isLiveStream == true) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val params = mp.playbackParams ?: PlaybackParams()
                params.speed = speed
                mp.playbackParams = params
            } catch (_: Throwable) { }
        }
    }

    private fun requestFocus() {
        val ctx = appContext ?: return
        val am = audioManager ?: (ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.also { audioManager = it } ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
        } catch (_: Throwable) { }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Throwable) { }
    }

    private fun updateServiceIfNeeded() {
        val ctx = appContext ?: return
        if (backgroundEnabled && (state == PlayState.PLAYING || state == PlayState.LOADING || state == PlayState.PAUSED)) {
            val intent = Intent(ctx, IslamicAudioService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ctx.startForegroundService(intent)
                } else {
                    ctx.startService(intent)
                }
            } catch (_: Throwable) {
                try { ctx.startService(intent) } catch (_: Throwable) { }
            }
        } else {
            stopForegroundService()
        }
    }

    private fun stopForegroundService() {
        val ctx = appContext ?: return
        try {
            ctx.stopService(Intent(ctx, IslamicAudioService::class.java))
        } catch (_: Throwable) { }
    }
}

class IslamicAudioService : Service() {

    companion object {
        private const val CHANNEL_ID = "wael_islamic_audio_ch"
        private const val NOTIF_ID = 4102
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val tr = IslamicAudioController.currentTrack
        val title = tr?.title ?: "المكتبة الإسلامية الملكية"
        val sub = tr?.subtitle ?: "تشغيل الصوت في الخلفية"

        val openIntent = Intent(this, IslamicActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, openIntent, piFlags)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notif = builder
            .setSmallIcon(R.drawable.ic_addon_icon)
            .setContentTitle(title)
            .setContentText(sub)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (_: Throwable) { }
        return START_NOT_STICKY
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_ID,
                        "تشغيل المكتبة الإسلامية بالخلفية",
                        NotificationManager.IMPORTANCE_LOW
                    )
                    nm.createNotificationChannel(ch)
                }
            } catch (_: Throwable) { }
        }
    }
}
