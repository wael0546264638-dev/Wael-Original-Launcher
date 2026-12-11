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
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class AdhanAudioService : Service() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var fadeRunnable: Runnable? = null
    private var stopRunnable: Runnable? = null
    private var triedFallback = false
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var mediaSession: MediaSession? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        mediaSession = MediaSession(this, "AdhanAudio").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onStop() { stopSelf() }
                override fun onPause() { player?.pause() }
                override fun onPlay() { player?.start() }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        val url = intent?.getStringExtra("url") ?: return START_NOT_STICKY
        if (url.isBlank()) return START_NOT_STICKY
        triedFallback = false

        createChannel()
        startForeground(2, buildNotification())

        requestAudioFocus()
        mediaSession?.isActive = true

        try {
            player?.release()
            player = MediaPlayer().apply {
                setAudioStreamType(AudioManager.STREAM_MUSIC)
                setDataSource(url)
                setOnPreparedListener { mp -> mp.start() }
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { mp, _, _ ->
                    val fb = intent?.getStringExtra("fallbackUrl")
                    if (!triedFallback && !fb.isNullOrBlank()) {
                        triedFallback = true
                        try {
                            mp.reset()
                            mp.setDataSource(fb)
                            mp.prepareAsync()
                            true
                        } catch (t: Throwable) { stopSelf(); true }
                    } else {
                        stopSelf(); true
                    }
                }
                prepareAsync()
            }
        } catch (t: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }

        stopRunnable = Runnable { stopSelf() }
        handler.postDelayed(stopRunnable!!, 540000L)
        fadeRunnable = object : Runnable {
            override fun run() {
                val p = player ?: return
                try {
                    val dur = p.duration
                    val pos = p.currentPosition
                    if (dur > 0 && dur - pos <= 5000) {
                        val vol = ((dur - pos).toFloat() / 5000f).coerceIn(0f, 1f)
                        p.setVolume(vol, vol)
                    }
                } catch (t: Throwable) { }
                handler.postDelayed(this, 250L)
            }
        }
        handler.postDelayed(fadeRunnable!!, 500L)

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try { fadeRunnable?.let { handler.removeCallbacks(it) } } catch (t: Throwable) { }
        try { stopRunnable?.let { handler.removeCallbacks(it) } } catch (t: Throwable) { }
        try { player?.stop() } catch (t: Throwable) { }
        try { player?.release() } catch (t: Throwable) { }
        player = null
        mediaSession?.isActive = false
        try { mediaSession?.release() } catch (t: Throwable) { }
        abandonAudioFocus()
        super.onDestroy()
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                    .setOnAudioFocusChangeListener { }
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (t: Throwable) { }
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
        } catch (t: Throwable) { }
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