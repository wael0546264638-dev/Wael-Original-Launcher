package com.wael.tvlauncher.livewallpapers

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaCodecList
import org.json.JSONObject

data class WallpaperScene(
    val id: String,
    val title: String,
    val category: String,
    val candidateUrls: List<String>
)

object LiveWallpaperSettings {
    const val PREFS_NAME = "live_wp_prefs"
    const val ACTION_SYNC = "com.wael.tvlauncher.livewallpapers.SYNC_SETTINGS"
    const val EXTRA_SOURCE = "liveWpSource"
    const val EXTRA_CATEGORY = "liveWpCategory"
    const val EXTRA_SOUND = "liveWpSound"
    const val EXTRA_ROTATE = "liveWpRotateMin"
    const val EXTRA_TIMER = "liveWpTimerMin"
    const val EXTRA_SCREENSAVER_MIN = "liveWpScreensaverMin"
    const val EXTRA_CLOCK = "liveWpClock"
    const val KEY_CATEGORY = "liveWpCategory"
    const val KEY_SOUND = "liveWpSound"
    const val KEY_ROTATE = "liveWpRotateMin"
    const val KEY_TIMER = "liveWpTimerMin"
    const val KEY_SCREENSAVER_MIN = "liveWpScreensaverMin"
    const val KEY_CLOCK = "liveWpClock"
    const val KEY_LAST_SCENE = "liveWpLastScene"
    const val KEY_AUDIO_INDEX_LEGACY = "audio_idx"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun normalizeCategory(raw: String?): String {
        val v = raw?.trim()?.lowercase().orEmpty()
        return when (v) {
            "nature", "space", "sea", "beach", "countryside", "quick" -> v
            "waterfall" -> "countryside"
            "ocean" -> "sea"
            "fireplace", "rain", "forest" -> "nature"
            else -> "nature"
        }
    }

    fun normalizeSound(raw: String?): String {
        val v = raw?.trim()?.lowercase().orEmpty()
        return when (v) {
            "nature", "rain", "ocean", "fire" -> "nature"
            "quran" -> "quran"
            else -> "none"
        }
    }

    fun normalizeRotate(raw: Int): Int = if (raw == 5 || raw == 15 || raw == 30) raw else 0

    fun applySyncIntent(context: Context, intent: Intent?) {
        if (intent == null) return
        val sp = prefs(context)
        val ed = sp.edit()
        var changed = false
        if (intent.hasExtra(EXTRA_CATEGORY)) {
            ed.putString(KEY_CATEGORY, normalizeCategory(intent.getStringExtra(EXTRA_CATEGORY)))
            changed = true
        } else if (intent.hasExtra(EXTRA_SOURCE)) {
            ed.putString(KEY_CATEGORY, normalizeCategory(intent.getStringExtra(EXTRA_SOURCE)))
            changed = true
        }
        if (intent.hasExtra(EXTRA_SOUND)) {
            ed.putString(KEY_SOUND, normalizeSound(intent.getStringExtra(EXTRA_SOUND)))
            changed = true
        }
        if (intent.hasExtra(EXTRA_ROTATE)) {
            val v = intent.getIntExtra(EXTRA_ROTATE, 0)
            ed.putInt(KEY_ROTATE, normalizeRotate(v))
            changed = true
        }
        if (intent.hasExtra(EXTRA_TIMER)) {
            ed.putInt(KEY_TIMER, intent.getIntExtra(EXTRA_TIMER, 0).coerceIn(0, 180))
            changed = true
        }
        if (intent.hasExtra(EXTRA_SCREENSAVER_MIN)) {
            ed.putInt(KEY_SCREENSAVER_MIN, intent.getIntExtra(EXTRA_SCREENSAVER_MIN, 10).coerceIn(5, 60))
            changed = true
        }
        if (intent.hasExtra(EXTRA_CLOCK)) {
            ed.putBoolean(KEY_CLOCK, intent.getBooleanExtra(EXTRA_CLOCK, false))
            changed = true
        }
        if (changed) ed.apply()
    }
}

object LiveWallpaperCatalog {
    val ALL_CATEGORIES = listOf(
        "nature" to "🌿 طبيعة",
        "space" to "🚀 فضاء",
        "sea" to "🌊 بحر",
        "beach" to "🏖️ شاطئ",
        "countryside" to "🏞️ ريف وشلال",
        "quick" to "⚡ مشاهد سريعة"
    )

    private var cachedAerial: List<WallpaperScene>? = null

    fun loadAerialScenes(context: Context, allowHevcOnly: Boolean): List<WallpaperScene> {
        val base = cachedAerial ?: try {
            val raw = context.assets.open("aerial_catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("scenes")
            val out = ArrayList<WallpaperScene>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    if (id.isBlank()) continue
                    val urls = ArrayList<String>()
                    val ua = o.optJSONArray("urls")
                    if (ua != null) {
                        for (j in 0 until ua.length()) {
                            val u = ua.optString(j, "").trim()
                            // SDR only: exclude HDR / Dolby Vision to avoid HDMI signal drops (blue screen).
                            if (u.startsWith("https://") && u.contains("SDR", ignoreCase = true) && !u.contains("HDR", ignoreCase = true) && !u.contains("Dolby", ignoreCase = true)) urls.add(u)
                        }
                    }
                    if (urls.isEmpty()) continue
                    val hasH264 = o.optBoolean("hasH264", true)
                    out.add(
                        WallpaperScene(
                            id = id,
                            title = o.optString("title", "Aerial").ifBlank { "Aerial" },
                            category = LiveWallpaperSettings.normalizeCategory(o.optString("category", "nature")),
                            candidateUrls = urls,
                            // internal marker in title? no; hasH264 encoded in id suffix? use separate filter below
                        )
                    )
                }
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
        cachedAerial = base
        if (allowHevcOnly) return base
        // Filter out HEVC-only Apple scenes when the device decoder cannot play HEVC.
        return try {
            val raw = context.assets.open("aerial_catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("scenes")
            val filtered = ArrayList<WallpaperScene>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (!o.optBoolean("hasH264", true)) continue
                    val id = o.optString("id", "").trim()
                    val match = base.firstOrNull { it.id == id } ?: continue
                    filtered.add(match)
                }
            }
            filtered
        } catch (_: Throwable) {
            base
        }
    }

    fun supportsHevc(): Boolean {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            for (info in list.codecInfos) {
                if (info.isEncoder) continue
                for (type in info.supportedTypes) {
                    if (type.equals("video/hevc", ignoreCase = true) || type.equals("video/h265", ignoreCase = true)) {
                        return true
                    }
                }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun quickScenes(): List<WallpaperScene> = listOf(
        WallpaperScene("fireplace1", "🔥 مدفأة حطب مشتعلة دافئة 1", "quick", listOf("https://videos.pexels.com/video-files/2699388/2699388-hd_1920_1080_30fps.mp4")),
        WallpaperScene("fireplace2", "🔥 مدفأة حطب مشتعلة دافئة 2", "quick", listOf("https://videos.pexels.com/video-files/41437522/17766594_1920_1080_30fps.mp4")),
        WallpaperScene("fireplace3", "🔥 مدفأة حطب مشتعلة دافئة 3", "quick", listOf("https://videos.pexels.com/video-files/27878156/12253088_1920_1080_30fps.mp4")),
        WallpaperScene("fireplace4", "🔥 مدفأة حطب مشتعلة دافئة 4", "quick", listOf("https://videos.pexels.com/video-files/13270910/13270910-uhd_2560_1440_60fps.mp4")),
        WallpaperScene("rain1", "🌧️ مطر هادئ في الغابة 1", "quick", listOf("https://videos.pexels.com/video-files/13446069/13446069-hd_1920_1080_30fps.mp4")),
        WallpaperScene("rain2", "🌧️ مطر هادئ في الغابة 2", "quick", listOf("https://videos.pexels.com/video-files/39621813/16888950_1920_1080_60fps.mp4")),
        WallpaperScene("rain3", "🌧️ مطر هادئ في الغابة 3", "quick", listOf("https://videos.pexels.com/video-files/933704/933704-uhd_2560_1440_30fps.mp4")),
        WallpaperScene("rain4", "🌧️ مطر هادئ في الغابة 4", "quick", listOf("https://videos.pexels.com/video-files/16271810/16271810-uhd_2560_1440_25fps.mp4")),
        WallpaperScene("waterfall1", "🌊 شلال وأنهار جارية 1", "quick", listOf("https://videos.pexels.com/video-files/17039777/17039777-hd_1920_1080_24fps.mp4")),
        WallpaperScene("waterfall2", "🌊 شلال وأنهار جارية 2", "quick", listOf("https://videos.pexels.com/video-files/17259121/17259121-uhd_2560_1440_60fps.mp4")),
        WallpaperScene("waterfall3", "🌊 شلال وأنهار جارية 3", "quick", listOf("https://videos.pexels.com/video-files/18483699/18483699-uhd_2560_1440_30fps.mp4")),
        WallpaperScene("waterfall4", "🌊 شلال وأنهار جارية 4", "quick", listOf("https://videos.pexels.com/video-files/26855460/12022109_1920_1080_30fps.mp4")),
        WallpaperScene("ocean1", "🌅 أمواج المحيط وغروب 1", "quick", listOf("https://videos.pexels.com/video-files/4188836/4188836-uhd_2732_1440_24fps.mp4")),
        WallpaperScene("ocean2", "🌅 أمواج المحيط وغروب 2", "quick", listOf("https://videos.pexels.com/video-files/1093650/1093650-uhd_2560_1440_30fps.mp4")),
        WallpaperScene("ocean3", "🌅 أمواج المحيط وغروب 3", "quick", listOf("https://videos.pexels.com/video-files/855633/855633-hd_1920_1080_25fps.mp4")),
        WallpaperScene("ocean4", "🌅 أمواج المحيط وغروب 4", "quick", listOf("https://videos.pexels.com/video-files/31980455/13627111_1920_1080_30fps.mp4")),
        WallpaperScene("forest1", "🌲 غابات خضراء وجبال وغيوم 1", "quick", listOf("https://videos.pexels.com/video-files/13761353/13761353-uhd_2560_1440_30fps.mp4")),
        WallpaperScene("forest2", "🌲 غابات خضراء وجبال وغيوم 2", "quick", listOf("https://videos.pexels.com/video-files/32964226/14049382_2560_1440_60fps.mp4")),
        WallpaperScene("forest3", "🌲 غابات خضراء وجبال وغيوم 3", "quick", listOf("https://videos.pexels.com/video-files/19197655/19197655-hd_1920_1080_30fps.mp4")),
        WallpaperScene("forest4", "🌲 غابات خضراء وجبال وغيوم 4", "quick", listOf("https://videos.pexels.com/video-files/33669689/14305094_2560_1440_30fps.mp4")),
        WallpaperScene("space1", "🚀 NASA: الأرض والفضاء والشفق 1", "quick", listOf("https://images-assets.nasa.gov/video/jsc2015m000270/jsc2015m000270~small.mp4")),
        WallpaperScene("space2", "🚀 NASA: الأرض والفضاء والشفق 2", "quick", listOf("https://images-assets.nasa.gov/video/art001m1013321641_1/art001m1013321641_1~small.mp4")),
        WallpaperScene("space3", "🚀 NASA: الأرض والفضاء والشفق 3", "quick", listOf("https://svs.gsfc.nasa.gov/vis/a010000/a014800/a014835/BillDunford_May2024Aurora2_H264.mp4")),
        WallpaperScene("space4", "🚀 NASA: الأرض والفضاء والشفق 4", "quick", listOf("https://svs.gsfc.nasa.gov/vis/a010000/a011400/a011474/Earth_Illuminated-540-MASTER_high.mp4"))
    )
}
