package com.wael.tvlauncher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.widget.Toast
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class RadioService : Service() {
    private var player: MediaPlayer? = null
    private var stationUrl: String = ""
    private var stationName: String = "الإذاعة"
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var playbackGen = 0
    private var triedFallback = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var prefsReceiver: BroadcastReceiver? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val focusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> stopPlaybackAndSelf()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val duck = try {
                    SettingsStore.getFloatSafely(SettingsStore.prefs(this), SettingsStore.KEY_ADHANDUCKLEVEL, 0.1f)
                        .coerceIn(0f, 0.5f)
                } catch (_: Throwable) { 0.1f }
                try { player?.setVolume(duck, duck) } catch (_: Throwable) { }
            }
            AudioManager.AUDIOFOCUS_GAIN -> restoreVolume()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        createChannel()
        // Keep the live volume in sync while the user changes it from settings.
        try {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.hasExtra("radioPlaying") == true) return
                    if (player != null) {
                        if (!isScopeAllowed()) {
                            stopPlaybackAndSelf()
                        } else {
                            restoreVolume()
                        }
                    }
                }
            }
            prefsReceiver = receiver
            val filter = IntentFilter("com.wael.tvlauncher.SETTINGS_CHANGED")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(receiver, filter)
            }
        } catch (_: Throwable) {
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            // System restarted the service: never start audio on our own.
            if (!isPlaying) {
                stopSelf()
                return START_NOT_STICKY
            }
            return START_STICKY
        }
        val prefs = SettingsStore.prefs(this)
        when (intent.action) {
            "STOP" -> {
                stopPlaybackAndSelf()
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
                triedFallback = false
                play()
            }
            else -> {
                val explicitUrl = intent?.getStringExtra("url") ?: ""
                if (explicitUrl.isNotBlank()) {
                    stationUrl = explicitUrl
                    stationName = intent?.getStringExtra("name") ?: "الإذاعة"
                    triedFallback = false
                    play()
                } else if (isPlaying || player?.isPlaying == true) {
                    stopPlaybackAndSelf()
                    return START_NOT_STICKY
                } else {
                    val id = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_RADIOSTATIONID, "quran-cairo")
                        .ifBlank { "quran-cairo" }
                    val found = resolveStation(this, id)
                    stationUrl = found.first
                    stationName = found.second
                    triedFallback = false
                    play()
                }
            }
        }
        return START_STICKY
    }

    private fun readRadioVolume(): Float {
        // Web stores radioVolume as 0.0..1.0; native defaults use 0..100 percent.
        val prefs = SettingsStore.prefs(this)
        val raw = try { prefs.all[SettingsStore.KEY_RADIOVOLUME] } catch (_: Throwable) { null }
        val numeric = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull()
            else -> null
        } ?: 70.0
        val percent = if (numeric <= 1.0) numeric * 100.0 else numeric
        return (percent.coerceIn(0.0, 100.0) / 100.0).toFloat()
    }

    private fun restoreVolume() {
        val vol = readRadioVolume()
        try { player?.setVolume(vol, vol) } catch (_: Throwable) { }
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return true
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) ==
                    AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Throwable) {
            true
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusListener)
            }
        } catch (_: Throwable) {
        }
    }

    private fun isScopeAllowed(): Boolean {
        val scope = try {
            SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_RADIOPLAYBACKSCOPE, "both")
        } catch (_: Throwable) {
            "both"
        }
        val isSsFg = com.wael.tvlauncher.screensaver.ScreensaverDreamService.isActive
        val isHomeFg = com.wael.tvlauncher.setup.HomeButtonService.isMainForeground
        return when (scope) {
            "home" -> !isSsFg || isHomeFg
            "screensaver" -> isSsFg
            else -> true
        }
    }

    private fun play() {
        if (stationUrl.isBlank()) return
        if (!isScopeAllowed()) {
            val scope = try {
                SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_RADIOPLAYBACKSCOPE, "both")
            } catch (_: Throwable) { "both" }
            if (scope == "screensaver") {
                Toast.makeText(this, "تشغيل الإذاعة مضبوط لشاشة التوقف فقط", Toast.LENGTH_SHORT).show()
            } else if (scope == "home") {
                Toast.makeText(this, "تشغيل الإذاعة مضبوط للشاشة الرئيسية فقط", Toast.LENGTH_SHORT).show()
            }
            stopPlaybackAndSelf()
            return
        }
        val gen = ++playbackGen
        startForeground(3, buildNotification())
        isPlaying = true
        SettingsStore.prefs(this).edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, true).commit()
        sendRadioStateBroadcast(true)

        acquireWakeLock()
        mainHandler.post {
            if (gen != playbackGen) return@post
            startPlayerWithUrl(stationUrl, gen)
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                wakeLock = (getSystemService(Context.POWER_SERVICE) as? PowerManager)
                    ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SaudiTV:Radio")
                    ?.apply { setReferenceCounted(false) }
            }
            wakeLock?.let { if (!it.isHeld) it.acquire() }
        } catch (_: Throwable) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Throwable) {
        }
    }

    private fun startPlayerWithUrl(resolvedUrl: String, gen: Int) {
        requestAudioFocus()
        val vol = readRadioVolume()
        try {
            try { player?.stop() } catch (_: Throwable) { }
            try { player?.release() } catch (_: Throwable) { }
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setVolume(vol, vol)
                val headers = hashMapOf(
                    "User-Agent" to "Mozilla/5.0 (Linux; Android TV) SaudiTVLauncher/1.0",
                    "Icy-MetaData" to "0"
                )
                setDataSource(this@RadioService, Uri.parse(resolvedUrl), headers)
                setOnPreparedListener { mp ->
                    if (gen != playbackGen) {
                        try { mp.release() } catch (_: Throwable) { }
                        return@setOnPreparedListener
                    }
                    val volNow = readRadioVolume()
                    try { mp.setVolume(volNow, volNow) } catch (_: Throwable) { }
                    mp.start()
                    RadioService.isPlaying = true
                    SettingsStore.prefs(this@RadioService).edit()
                        .putBoolean(SettingsStore.KEY_RADIOPLAYING, true)
                        .commit()
                    sendRadioStateBroadcast(true)
                }
                setOnErrorListener { _, _, _ ->
                    if (gen != playbackGen) return@setOnErrorListener true
                    if (!triedFallback) {
                        triedFallback = true
                        stationUrl = FALLBACK_STREAM_URL
                        play()
                    } else {
                        Toast.makeText(this@RadioService, "تعذّر تشغيل البث حالياً", Toast.LENGTH_SHORT).show()
                        stopPlaybackAndSelf()
                    }
                    true
                }
                prepareAsync()
            }
        } catch (_: Throwable) {
            if (!triedFallback) {
                triedFallback = true
                stationUrl = FALLBACK_STREAM_URL
                play()
            } else {
                stopPlaybackAndSelf()
            }
        }
    }

    private fun stopPlaybackAndSelf() {
        stopPlayback()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {
        }
        stopSelf()
    }

    private fun stopPlayback() {
        playbackGen++
        isPlaying = false
        try { player?.stop() } catch (_: Throwable) { }
        try { player?.release() } catch (_: Throwable) { }
        player = null
        abandonAudioFocus()
        releaseWakeLock()
        SettingsStore.prefs(this).edit().putBoolean(SettingsStore.KEY_RADIOPLAYING, false).commit()
        sendRadioStateBroadcast(false)
    }

    private fun sendRadioStateBroadcast(playing: Boolean) {
        try {
            sendBroadcast(
                Intent("com.wael.tvlauncher.SETTINGS_CHANGED")
                    .setPackage(packageName)
                    .putExtra("radioPlaying", playing)
            )
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        try {
            prefsReceiver?.let { unregisterReceiver(it) }
        } catch (_: Throwable) {
        }
        prefsReceiver = null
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
        private const val FALLBACK_STREAM_URL = "https://n0a.radiojar.com/8s5u5tpdtwzuv"
        private val ioExecutor = Executors.newSingleThreadExecutor()

        @Volatile
        var isPlaying: Boolean = false
            private set

        private fun followRedirects(rawUrl: String): String {
            var current = rawUrl.trim()
            for (hop in 0 until 4) {
                var conn: HttpURLConnection? = null
                try {
                    conn = URL(current).openConnection() as HttpURLConnection
                    conn.instanceFollowRedirects = false
                    conn.connectTimeout = 5000
                    conn.readTimeout = 5000
                    conn.requestMethod = "GET"
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV) SaudiTVLauncher/1.0")
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val loc = conn.getHeaderField("Location")?.trim()
                        if (!loc.isNullOrBlank()) {
                            current = URL(URL(current), loc).toString()
                            continue
                        }
                    }
                    return current
                } catch (_: Throwable) {
                    return current
                } finally {
                    try { conn?.disconnect() } catch (_: Throwable) { }
                }
            }
            return current
        }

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