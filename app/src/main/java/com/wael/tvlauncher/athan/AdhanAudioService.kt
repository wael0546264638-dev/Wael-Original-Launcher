package com.wael.tvlauncher.athan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.wael.tvlauncher.shared.SettingsStore

class AdhanAudioService : Service() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var fadeRunnable: Runnable? = null
    private var stopRunnable: Runnable? = null
    private var sourceQueue: List<String> = emptyList()
    private var sourceIndex: Int = 0
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var mediaSession: MediaSession? = null
    private var targetVolume = 0.85f
    private var maxDurationMs = 540_000L
    private var duaPlayed = false
    private var isTestPlayback = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        mediaSession = MediaSession(this, "AdhanAudio").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onStop() { stopSelf() }
                override fun onPause() { try { player?.pause() } catch (_: Throwable) {} }
                override fun onPlay() { try { player?.start() } catch (_: Throwable) {} }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopSelf()
            return START_NOT_STICKY
        }

        val prefs = SettingsStore.prefs(this)
        val requestedUrl = intent?.getStringExtra("url")?.trim().orEmpty()
        val fallbackUrl = intent?.getStringExtra("fallbackUrl")?.trim().orEmpty()
        val remoteUrl = intent?.getStringExtra("remoteUrl")?.trim().orEmpty()
        val remoteFallbackUrl = intent?.getStringExtra("remoteFallbackUrl")?.trim().orEmpty()
        val shortMode = intent?.getBooleanExtra("shortMode", false) == true
        isTestPlayback = intent?.getBooleanExtra("isTest", false) == true
        val playMode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANPLAYMODE, "full")
        val snippetSec = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_ADHANSNIPPETSECONDS, 25).coerceIn(8, 120)
        val rawVol = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_ADHANVOLUME, 0.85f)
        targetVolume = (if (rawVol > 1f) rawVol / 100f else rawVol).coerceIn(0.25f, 1.0f)
        maxDurationMs = when {
            shortMode -> snippetSec.coerceAtLeast(25) * 1000L
            !isTestPlayback && playMode == "snippet" -> snippetSec * 1000L
            else -> 540_000L
        }

        val makkahResId = resources.getIdentifier("athan_makkah", "raw", packageName)
        val makkahResUri = if (makkahResId != 0) "android.resource://$packageName/$makkahResId" else ""
        val queue = LinkedHashSet<String>()
        if (requestedUrl.isNotBlank()) queue.add(requestedUrl)
        if (fallbackUrl.isNotBlank()) queue.add(fallbackUrl)
        if (makkahResUri.isNotBlank()) queue.add(makkahResUri)
        queue.add("asset://athan/athan-wikimedia.ogg")
        if (remoteUrl.isNotBlank()) queue.add(remoteUrl)
        if (remoteFallbackUrl.isNotBlank()) queue.add(remoteFallbackUrl)
        queue.add(GUARANTEED_FALLBACK_URL_1)
        queue.add(GUARANTEED_FALLBACK_URL_2)
        sourceQueue = queue.toList()
        sourceIndex = 0
        duaPlayed = false

        createChannel()
        try {
            startForeground(2, buildNotification())
        } catch (_: Throwable) { }
        ensureAudibleVolume(isTestPlayback)
        requestAudioFocus()
        mediaSession?.isActive = true

        if (!tryPlayNextSource()) {
            stopSelf()
            return START_NOT_STICKY
        }

        stopRunnable?.let { handler.removeCallbacks(it) }
        val sr = Runnable { stopSelf() }
        stopRunnable = sr
        handler.postDelayed(sr, maxDurationMs)

        fadeRunnable?.let { handler.removeCallbacks(it) }
        val startMs = System.currentTimeMillis()
        val fr = object : Runnable {
            override fun run() {
                val p = player ?: return
                try {
                    val elapsed = System.currentTimeMillis() - startMs
                    val dur = p.duration
                    val pos = p.currentPosition
                    val remByMax = maxDurationMs - elapsed
                    val remByDur = if (dur > 0) (dur - pos).toLong() else Long.MAX_VALUE
                    val rem = minOf(remByMax, remByDur)
                    if (rem in 0..4000) {
                        val vol = (targetVolume * (rem.toFloat() / 4000f)).coerceIn(0f, targetVolume)
                        p.setVolume(vol, vol)
                    } else {
                        p.setVolume(targetVolume, targetVolume)
                    }
                } catch (_: Throwable) { }
                handler.postDelayed(this, 250L)
            }
        }
        fadeRunnable = fr
        handler.postDelayed(fr, 400L)

        return START_NOT_STICKY
    }

    private fun ensureAudibleVolume(isTest: Boolean) {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && am.isStreamMute(AudioManager.STREAM_MUSIC)) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
            val maxMusic = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val curMusic = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val minMusicRatio = if (isTest) 0.65f else 0.50f
            val minMusic = (maxMusic * minMusicRatio).toInt().coerceAtLeast(1)
            if (maxMusic > 0 && curMusic < minMusic) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, minMusic, 0)
            }
        } catch (_: Throwable) { }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && am.isStreamMute(AudioManager.STREAM_ALARM)) {
                am.adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_UNMUTE, 0)
            }
            val maxAlarm = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val curAlarm = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val minAlarm = (maxAlarm * 0.60f).toInt().coerceAtLeast(1)
            if (maxAlarm > 0 && curAlarm < minAlarm) {
                am.setStreamVolume(AudioManager.STREAM_ALARM, minAlarm, 0)
            }
        } catch (_: Throwable) { }
    }

    private fun tryPlayNextSource(): Boolean {
        while (sourceIndex < sourceQueue.size) {
            val candidate = sourceQueue[sourceIndex++]
            if (startPlayer(candidate)) {
                return true
            }
        }
        return false
    }

    private fun startPlayer(url: String): Boolean {
        return try {
            try { player?.stop() } catch (_: Throwable) { }
            try { player?.release() } catch (_: Throwable) { }
            player = null

            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setSource(mp, url)
            mp.setVolume(targetVolume, targetVolume)
            mp.setOnPreparedListener { ready ->
                try {
                    ready.setVolume(targetVolume, targetVolume)
                    ready.start()
                } catch (_: Throwable) {
                    if (!tryPlayNextSource()) stopSelf()
                }
            }
            mp.setOnCompletionListener { onAdhanFinished() }
            mp.setOnErrorListener { _, _, _ ->
                if (!tryPlayNextSource()) {
                    stopSelf()
                }
                true
            }
            mp.prepareAsync()
            player = mp
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun setSource(mp: MediaPlayer, url: String) {
        when {
            url.startsWith("android.resource://") || url.startsWith("content://") || url.startsWith("file://") -> {
                mp.setDataSource(this, Uri.parse(url))
            }
            url.startsWith("asset://") -> {
                val assetPath = url.removePrefix("asset://")
                try {
                    val afd = assets.openFd(assetPath)
                    try {
                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    } finally {
                        try { afd.close() } catch (_: Throwable) { }
                    }
                } catch (_: Throwable) {
                    // Fallback if asset was compressed inside APK: copy to cache file first.
                    val tmpFile = java.io.File(cacheDir, "athan_asset_fallback.ogg")
                    if (!tmpFile.exists() || tmpFile.length() < 1024L) {
                        assets.open(assetPath).use { input ->
                            tmpFile.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                    mp.setDataSource(tmpFile.absolutePath)
                }
            }
            else -> {
                mp.setDataSource(url)
            }
        }
    }

    private fun onAdhanFinished() {
        val duaEnabled = try {
            SettingsStore.getBooleanSafely(SettingsStore.prefs(this), SettingsStore.KEY_ADHANDUAENABLED, false)
        } catch (_: Throwable) {
            false
        }
        if (duaEnabled && !duaPlayed && !isTestPlayback) {
            duaPlayed = true
            stopRunnable?.let { handler.removeCallbacks(it) }
            fadeRunnable?.let { handler.removeCallbacks(it) }
            if (playDuaAudio()) {
                val sr = Runnable { stopSelf() }
                stopRunnable = sr
                handler.postDelayed(sr, 120_000L)
                return
            }
        }
        stopSelf()
    }

    private fun playDuaAudio(): Boolean {
        return try {
            try { player?.release() } catch (_: Throwable) { }
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setSource(mp, DUA_AFTER_ADHAN_URL)
            mp.setVolume(targetVolume, targetVolume)
            mp.setOnPreparedListener { ready ->
                ready.setVolume(targetVolume, targetVolume)
                ready.start()
            }
            mp.setOnCompletionListener { stopSelf() }
            mp.setOnErrorListener { _, _, _ ->
                stopSelf()
                true
            }
            mp.prepareAsync()
            player = mp
            true
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        private const val DUA_AFTER_ADHAN_URL = "https://archive.org/download/adhan.notifications/Dua_after_Adhan.mp3"
        private const val GUARANTEED_FALLBACK_URL_1 = "https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg"
        private const val GUARANTEED_FALLBACK_URL_2 = "https://archive.org/download/azaan-of-world-mosques-english/1st%20Haram%20Makkah%20best.mp3"
    }

    override fun onDestroy() {
        try { fadeRunnable?.let { handler.removeCallbacks(it) } } catch (_: Throwable) { }
        try { stopRunnable?.let { handler.removeCallbacks(it) } } catch (_: Throwable) { }
        try { player?.stop() } catch (_: Throwable) { }
        try { player?.release() } catch (_: Throwable) { }
        player = null
        mediaSession?.isActive = false
        try { mediaSession?.release() } catch (_: Throwable) { }
        abandonAudioFocus()
        super.onDestroy()
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { }
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Throwable) { }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Throwable) { }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val ch = NotificationChannel("adhan_audio", "أذان", NotificationManager.IMPORTANCE_LOW)
            nm?.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, AdhanAudioService::class.java).apply { action = "STOP" }
        val pi = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, "adhan_audio")
        } else {
            Notification.Builder(this)
        }
        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("الأذان")
            .setContentText("قيد التشغيل")
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", pi)
        return builder.build()
    }
}