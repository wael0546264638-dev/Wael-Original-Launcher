package com.wael.tvlauncher

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper

/**
 * Real system-level Calm Sleep Mode controller shared between SettingsActivity and MainActivity.
 *
 * - Runs a real countdown timer (15 / 30 / 45 / 60 / 90 / 120 min).
 * - Streams calm audio (Quran radio / recitation / Google Actions rain, ocean, forest).
 * - During the final fade window, smoothly lowers REAL system music volume via
 *   AudioManager.setStreamVolume() AND drives dim overlay alpha from 0.0f -> 0.95f.
 * - On completion: stops audio + RadioService and triggers Screen Off overlay.
 * - Restores original system volume when stopped or woken.
 */
object SleepModeManager {

    data class SleepAudio(val id: String, val label: String, val url: String)

    val AUDIO_OPTIONS: List<SleepAudio> = listOf(
        SleepAudio("quran_radio", "إذاعة القرآن الكريم", "https://stream.radiojar.com/8s5u5tpdtwzuv"),
        SleepAudio("tilawa", "تلاوة خاشعة هادئة", "https://server8.mp3quran.net/afs/018.mp3"),
        SleepAudio("rain", "مطر هادئ", "https://actions.google.com/sounds/v1/weather/rain_heavy_loud.ogg"),
        SleepAudio("ocean", "أمواج البحر", "https://actions.google.com/sounds/v1/water/waves_crashing_on_rock_beach.ogg"),
        SleepAudio("forest", "غابة ونسيم هادئ", "https://actions.google.com/sounds/v1/ambiences/forest_morning.ogg"),
        SleepAudio("none", "بدون صوت", "")
    )

    interface Listener {
        fun onSleepDimChanged(alpha: Float, active: Boolean)
        fun onSleepFinished()
    }

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var endTimeMs: Long = 0L
    private var totalMs: Long = 0L
    private var savedVolume: Int = -1
    private var appContext: Context? = null
    private var listener: Listener? = null

    private val tickRunnable = object : Runnable {
        override fun run() {
            val ctx = appContext ?: return
            if (endTimeMs <= 0L) return
            val rem = endTimeMs - System.currentTimeMillis()
            if (rem <= 0L) {
                stopAudioAndTimer(restoreVol = false)
                try {
                    if (RadioService.isPlaying) {
                        ctx.startService(Intent(ctx, RadioService::class.java).setAction("STOP"))
                    }
                } catch (_: Throwable) { }
                listener?.onSleepDimChanged(0.95f, true)
                listener?.onSleepFinished()
                return
            }

            // Real gradual fade window: final 3 minutes (or 35% of total duration for short timers)
            val fadeWindow = minOf(180_000L, (totalMs * 0.35f).toLong().coerceAtLeast(15_000L))
            val frac = if (rem < fadeWindow) (1f - (rem.toFloat() / fadeWindow.toFloat())).coerceIn(0f, 1f) else 0f

            // 1) Real system volume fade via AudioManager
            if (savedVolume >= 0) {
                try {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    if (am != null) {
                        val targetVol = (savedVolume * (1f - frac)).toInt().coerceIn(0, savedVolume)
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                    }
                } catch (_: Throwable) { }
            }
            // 2) Smooth MediaPlayer gain fade
            try {
                val g = (0.85f * (1f - frac)).coerceIn(0f, 0.85f)
                player?.setVolume(g, g)
            } catch (_: Throwable) { }
            // 3) Smooth screen dim overlay alpha (0.0f -> 0.95f)
            listener?.onSleepDimChanged((frac * 0.95f).coerceIn(0f, 0.95f), true)

            handler.postDelayed(this, 1000L)
        }
    }

    fun attachListener(l: Listener) {
        listener = l
        if (isActive()) {
            val rem = endTimeMs - System.currentTimeMillis()
            val fadeWindow = minOf(180_000L, (totalMs * 0.35f).toLong().coerceAtLeast(15_000L))
            val frac = if (rem < fadeWindow) (1f - (rem.toFloat() / fadeWindow.toFloat())).coerceIn(0f, 1f) else 0f
            l.onSleepDimChanged((frac * 0.95f).coerceIn(0f, 0.95f), true)
        }
    }

    fun detachListener(l: Listener) {
        if (listener === l) listener = null
    }

    fun isActive(): Boolean = endTimeMs > System.currentTimeMillis()

    fun remainingMinutes(): Int {
        val rem = endTimeMs - System.currentTimeMillis()
        if (rem <= 0L) return 0
        return ((rem + 59_999L) / 60_000L).toInt()
    }

    fun start(context: Context, minutes: Int, audioId: String) {
        stop(context)
        val ctx = context.applicationContext
        appContext = ctx
        totalMs = minutes.coerceAtLeast(1) * 60_000L
        endTimeMs = System.currentTimeMillis() + totalMs

        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null) savedVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        } catch (_: Throwable) { savedVolume = -1 }

        val audio = AUDIO_OPTIONS.firstOrNull { it.id == audioId }
        if (audio != null && audio.url.isNotBlank()) {
            try {
                player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    isLooping = true
                    setDataSource(audio.url)
                    setOnPreparedListener { mp ->
                        mp.setVolume(0.85f, 0.85f)
                        mp.start()
                    }
                    setOnErrorListener { _, _, _ -> true }
                    prepareAsync()
                }
            } catch (_: Throwable) { }
        }
        listener?.onSleepDimChanged(0f, true)
        handler.post(tickRunnable)
    }

    fun stop(context: Context) {
        appContext = context.applicationContext
        stopAudioAndTimer(restoreVol = true)
        listener?.onSleepDimChanged(0f, false)
    }

    private fun stopAudioAndTimer(restoreVol: Boolean) {
        handler.removeCallbacks(tickRunnable)
        endTimeMs = 0L
        try { player?.stop() } catch (_: Throwable) { }
        try { player?.release() } catch (_: Throwable) { }
        player = null
        if (restoreVol) restoreVolumeIfSaved()
    }

    fun restoreVolumeIfSaved() {
        val ctx = appContext ?: return
        val vol = savedVolume
        if (vol >= 0) {
            try {
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0)
            } catch (_: Throwable) { }
        }
        savedVolume = -1
    }
}
