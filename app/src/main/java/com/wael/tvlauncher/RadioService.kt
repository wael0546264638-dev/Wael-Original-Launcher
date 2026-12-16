package com.wael.tvlauncher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject

class RadioService : Service() {
    private var player: MediaPlayer? = null
    private var stationUrl: String = ""
    private var stationName: String = "الإذاعة"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = SettingsStore.prefs(this)
        when (intent?.action) {
            "STOP" -> {
                stopPlayback()
                stopSelf()
                return START_NOT_STICKY
            }
            "PLAY" -> {
                val id = intent.getStringExtra("stationId")
                    ?: SettingsStore.getStringSafely(prefs, SettingsStore.KEY_RADIOSTATIONID, "quran-cairo")
                        .ifBlank { "quran-cairo" }
                val explicitUrl = intent.getStringExtra("url") ?: ""
                if (explicitUrl.isNotBlank()) {
                    stationUrl = explicitUrl
                    stationName = intent.getStringExtra("name") ?: "الإذاعة"
                } else {
                    val found = resolveStation(this, id)
                    stationUrl = found.first
                    stationName = found.second
                }
                play()
            }
            else -> {
                val explicitUrl = intent?.getStringExtra("url") ?: ""
                if (explicitUrl.isNotBlank()) {
                    stationUrl = explicitUrl
                    stationName = intent?.getStringExtra("name") ?: "الإذاعة"
                    play()
                } else if (player?.isPlaying == true) {
                    stopPlayback()
                } else {
                    val id = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_RADIOSTATIONID, "quran-cairo")
                        .ifBlank { "quran-cairo" }
                    val found = resolveStation(this, id)
                    stationUrl = found.first
                    stationName = found.second
                    play()
                }
            }
        }
        return START_STICKY
    }

    private fun play() {
        if (stationUrl.isBlank()) return
        val prefs = SettingsStore.prefs(this)
        val vol = (SettingsStore.getIntSafely(prefs, SettingsStore.KEY_RADIOVOLUME, 70).coerceIn(0, 100) / 100f)
        try {
            player?.release()
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setVolume(vol, vol)
                setDataSource(stationUrl)
                setOnPreparedListener { mp -> mp.start() }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                prepareAsync()
            }
            startForeground(3, buildNotification())
            prefs.edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, true).apply()
        } catch (_: Throwable) {
            stopPlayback()
        }
    }

    private fun stopPlayback() {
        try { player?.stop() } catch (_: Throwable) { }
        try { player?.release() } catch (_: Throwable) { }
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
            .setContentTitle(stationName)
            .setContentText("بث مباشر قيد التشغيل")
            .addAction(android.R.drawable.ic_media_pause, "إيقاف", pi)
            .build()
    }

    companion object {
        fun resolveUrl(context: Context, id: String): String = resolveStation(context, id).first

        fun resolveStation(context: Context, id: String): Pair<String, String> {
            val targetId = id.ifBlank { "quran-cairo" }
            // 1. Custom stations saved in prefs.
            try {
                val prefs = SettingsStore.prefs(context)
                val customJson = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_CUSTOMRADIOSTATIONS, "[]")
                val arr = JSONArray(customJson)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optString("id") == targetId) {
                        val url = o.optString("streamUrl", "")
                        if (url.isNotBlank()) return url to o.optString("name", "إذاعة")
                    }
                }
            } catch (_: Throwable) {
            }
            // 2. Full bundled catalog (data/radio/radios.json - 1,286 stations).
            try {
                val json = context.assets.open("data/radio/radios.json").bufferedReader().use { it.readText() }
                val arr = JSONObject(json).optJSONArray("stations")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        if (o.optString("id") == targetId) {
                            val url = o.optString("streamUrl", "")
                            if (url.isNotBlank()) return url to o.optString("name", "إذاعة")
                        }
                    }
                }
            } catch (_: Throwable) {
            }
            // 3. Main stations fallback.
            try {
                val json = context.assets.open("data/main/radio_main.json").bufferedReader().use { it.readText() }
                val root = JSONObject(json)
                val arr = root.optJSONArray("RADIO_STATIONS") ?: root.optJSONArray("stations")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        if (o.optString("id") == targetId) {
                            val url = o.optString("streamUrl", "")
                            if (url.isNotBlank()) return url to o.optString("name", "إذاعة")
                        }
                    }
                }
            } catch (_: Throwable) {
            }
            return "https://stream.radiojar.com/8s5u5tpdtwzuv" to "إذاعة القرآن الكريم (القاهرة)"
        }
    }
}