package com.wael.tvlauncher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject

class RadioService : Service() {
    private var player: MediaPlayer? = null
    private var stationUrl: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "STOP" -> { stopPlayback(); stopSelf(); return START_NOT_STICKY }
            "PLAY" -> {
                val id = intent.getStringExtra("stationId") ?: SettingsStore.prefs(this).getString(SettingsStore.KEY_RADIOSTATIONID, "") ?: ""
                stationUrl = resolveUrl(this, id)
                play()
            }
            else -> {
                if (intent?.getStringExtra("url") != null) {
                    stationUrl = intent.getStringExtra("url") ?: stationUrl
                    play()
                } else {
                    // default toggle
                    if (player?.isPlaying == true) stopPlayback() else play()
                }
            }
        }
        return START_STICKY
    }

    private fun play() {
        if (stationUrl.isBlank()) return
        try {
            player?.release()
            player = MediaPlayer().apply {
                setAudioStreamType(AudioManager.STREAM_MUSIC)
                setDataSource(stationUrl)
                setOnPreparedListener { mp -> mp.start() }
                setOnErrorListener { _, _, _ -> true }
                prepareAsync()
            }
            startForeground(3, buildNotification())
            SettingsStore.prefs(this).edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, true).apply()
        } catch (t: Throwable) { }
    }

    private fun stopPlayback() {
        try { player?.stop() } catch (t: Throwable) { }
        try { player?.release() } catch (t: Throwable) { }
        player = null
        SettingsStore.prefs(this).edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, false).apply()
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(NotificationChannel("radio", "إذاعة", NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun buildNotification(): Notification {
        val stop = Intent(this, RadioService::class.java).apply { action = "STOP" }
        val pi = PendingIntent.getService(this, 2, stop, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, "radio") else Notification.Builder(this)
        return b.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("الإذاعة")
            .setContentText("قيد التشغيل")
            .addAction(android.R.drawable.ic_media_pause, "إيقاف", pi)
            .build()
    }

    companion object {
        fun resolveUrl(context: Context, id: String): String {
            if (id.isBlank()) return ""
            return try {
                val json = context.assets.open("data/main/radio_main.json").bufferedReader().use { it.readText() }
                val root = org.json.JSONObject(json)
                val arr = root.optJSONArray("RADIO_STATIONS") ?: root.optJSONArray("stations")
                if (arr == null) return ""
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optString("id") == id) return o.optString("streamUrl", "")
                }
                ""
            } catch (t: Throwable) { "" }
        }
    }
}