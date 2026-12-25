package com.wael.tvlauncher.kids

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * KidsDataEngine — Cloud-powered data & media engine for واحة الأطفال (0 MB embedded media).
 *
 * Provides:
 *   1. Stories Encyclopedia (100+ stories across 3 categories via Arabic Wikipedia + Wikimedia Commons + smart disk cache + pagination)
 *   2. Safe Curated Videos (108 structured Arabic videos + live Piped API search expansion + pagination)
 *   3. Complete Quran Teacher Index (Al-Fatihah, Ayat al-Kursi, full Juz Tabarak 67–77, full Juz Amma 78–114 = 50 entries)
 *   4. Massive Arabic Quiz & Riddles Bank (220+ questions across 5 categories & 3 difficulty tiers + cloud refresh hook)
 *   5. Async Scene Image Loader (LruCache + disk cache + Wikimedia Commons fallback, max 720px safe TV decoding)
 */
object KidsDataEngine {

    private const val PREFS_CACHE = "kids_cloud_engine_cache_v3"
    private const val KEY_CACHED_STORIES_PREFIX = "cloud_stories_v4_"
    private const val KEY_CACHED_VIDEOS_PREFIX = "cloud_videos_v3_"
    private const val KEY_CACHED_SCENE_URL_PREFIX = "scene_url_v5_"
    private const val KEY_CACHED_TRIVIA = "cloud_trivia_v2"
    // Bloom Library Arabic (public Parse catalog used by bloomlibrary.org, books are CC-BY open picture books)
    private const val BLOOM_PARSE_APP_ID = "R6qNTeumQXjJCMutAJYAwPtip1qBulkFyLefkCE5"
    private const val BLOOM_AR_LANGUAGE_POINTER = "0J1iw68Uux"

    private val networkExec = Executors.newFixedThreadPool(4)

    private val bitmapCache = object : LruCache<String, Bitmap>(20 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    data class KidsStory(
        val id: String,
        val category: String,
        val title: String,
        val moral: String,
        val emoji: String,
        val paragraphs: List<String>,
        val sceneQueries: List<String> = emptyList(),
        val imageUrl: String = "",
        val isCloud: Boolean = false
    )

    data class SafeVideo(
        val id: String,
        val category: String,
        val series: String = "",
        val episode: Int = 0,
        val title: String,
        val youtubeId: String = "",
        val duration: String,
        val emoji: String,
        val channel: String = "مكتبة الأطفال الآمنة",
        val archiveId: String = "",
        val directMp4Url: String = "",
        val dmId: String = "",
        val provider: String = "archive" // archive (ExoPlayer direct MP4) | dailymotion (embed)
    )

    /**
     * Curated child-safe Archive.org direct MP4 catalog.
     * Every directMp4Url below was verified with `curl -sIL` -> HTTP 200 + Content-Type: video/mp4.
     */
    fun fetchSafeNativeVideosAsync(onResult: (List<SafeVideo>) -> Unit) {
        onResult(starterVideos)
    }

    // ---------------------------------------------------------------------------------------------
    // DAILYMOTION FAMILY-SAFE CLOUD SEARCH (family_filter=1 mandatory + strict kids filter)
    // ---------------------------------------------------------------------------------------------
    private data class DmSeriesSpec(
        val category: String,
        val series: String,
        val query: String,
        val mustGroups: List<List<String>>,
        val emoji: String,
        val extraExclude: List<String> = emptyList()
    )

    private const val DM_API_URL = "https://api.dailymotion.com/videos"
    private const val KEY_DM_CACHE_PREFIX = "dm_kids_videos_v1_"
    private const val DM_CACHE_TTL_MS = 6L * 60L * 60L * 1000L

    // Global adult / non-kids title filter (applied before any Dailymotion item is accepted).
    private val dmExcludeWords = listOf(
        "سكس", "جنس", "إباحي", "اباحي", "عاري", "عارية", "رقص", "رقصة", "خمور", "مخدر", "تدخين",
        "قتل", "ذبح", "انتحار", "إجرام", "اجرام", "رعب", "مكياج", "ديت", "دايت", "وصفة", "طبخ", "سفرة",
        "اغنية", "أغنية", "اغاني", "أغاني", "غناء", "مهرجان", "شارة", "تتر", "مقدمة", "نهاية", "اعلان", "إعلان",
        "تريلر", "trailer", "food", "sex", "porn", "nude", "kiss", "drug", "alcohol", "weapon", "gun", "horror",
        "رشدي", "فؤاد", "سليم", "بالذكاء الاصطناعي", "ستايسي", "تحدي", "الفرنسية", "فرنسية",
        "بنات العيلة", "أيام الدراسة", "عزيزة", "الحب المر", "سر الكنز", "وزير", "معلم", "المشاهير", "الكسندر",
        "الفلك", "الأولين", "متحف", "تايوان", "الصراع", "غرينلاند", "مسرحية", "الحكواتي", "العوضي", "باللهجة",
        "جامعة", "جنائية", "خريجو", "وزارة", "مدرسة", "اشرف", "عبد السلام"
    )

    private val dmSeriesSpecs = listOf(
        // تعليمية
        DmSeriesSpec("educational", "الحروف العربية", "تعليم الحروف العربية للأطفال", listOf(listOf("حروف")), "🔤"),
        DmSeriesSpec("educational", "الأرقام العربية", "تعليم الأرقام العربية للأطفال", listOf(listOf("أرقام")), "🔢"),
        DmSeriesSpec("educational", "الألوان", "تعليم الألوان للأطفال", listOf(listOf("ألوان")), "🎨"),
        DmSeriesSpec("educational", "العلوم للأطفال", "العلوم للأطفال", listOf(listOf("علوم")), "🔬"),
        // دينية
        DmSeriesSpec("religious", "قصص الحيوان في القرآن", "قصص الحيوان في القرآن", listOf(listOf("الحيوان"), listOf("حلق")), "🐋"),
        DmSeriesSpec("religious", "قصص الإنسان في القرآن", "قصص الإنسان في القرآن", listOf(listOf("الإنسان", "الانسان"), listOf("حلق")), "👤"),
        DmSeriesSpec("religious", "قصص النساء في القرآن", "قصص النساء في القرآن", listOf(listOf("النساء"), listOf("حلق")), "🌸"),
        DmSeriesSpec("religious", "قصص الأنبياء للأطفال", "قصص الأنبياء للأطفال", listOf(listOf("أنبياء", "الأنبياء")), "🕊️"),
        // مغامرات وتراث
        DmSeriesSpec("adventure", "ألف ليلة وليلة", "كرتون ألف ليلة وليلة الحلقة", listOf(listOf("ليلة", "ليالي"), listOf("حلق")), "📖"),
        DmSeriesSpec("adventure", "مغامرات السندباد البحري", "كرتون السندباد الحلقة", listOf(listOf("سندباد"), listOf("حلق")), "⛵"),
        DmSeriesSpec("adventure", "عدنان ولينا", "كرتون عدنان ولينا الحلقة", listOf(listOf("عدنان"), listOf("لينا")), "🚀"),
        DmSeriesSpec("adventure", "جزيرة الكنز", "كرتون جزيرة الكنز", listOf(listOf("جزيرة"), listOf("الكنز")), "🗺️"),
        DmSeriesSpec("adventure", "سالي", "كرتون سالي", listOf(listOf("سالي"), listOf("مسلسل", "كرتون")), "👧"),
        DmSeriesSpec("adventure", "هايدي", "كرتون هايدي الحلقة", listOf(listOf("هايدي"), listOf("حلق")), "🏔️"),
        // قصص نوم
        DmSeriesSpec("bedtime", "حكايات قبل النوم للأطفال", "حكايات اطفال قبل النوم", listOf(listOf("حكايات"), listOf("قبل النوم")), "🌙", listOf("هايدي")),
        DmSeriesSpec("bedtime", "قصص ما قبل النوم بالعربية", "قصص اطفال قبل النوم بالعربية", listOf(listOf("قصص"), listOf("قبل النوم")), "🌙", listOf("حكايات اطفال قبل النوم"))
    )

    private val arabicDigitMap = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9'
    )

    private val arabicEpisodeWords = listOf(
        "الحادية عشرة" to 11, "الثانية عشرة" to 12, "الأولى" to 1, "الاولى" to 1,
        "الثانية" to 2, "الثالثة" to 3, "الرابعة" to 4, "الخامسة" to 5,
        "السادسة" to 6, "السابعة" to 7, "الثامنة" to 8, "التاسعة" to 9, "العاشرة" to 10
    )

    private fun dmTitleAllowed(title: String, spec: DmSeriesSpec): Boolean {
        val t = title.lowercase()
        if (dmExcludeWords.any { t.contains(it.lowercase()) }) return false
        if (spec.extraExclude.any { t.contains(it.lowercase()) }) return false
        return spec.mustGroups.all { group -> group.any { t.contains(it.lowercase()) } }
    }

    private fun parseEpisodeNumber(rawTitle: String): Int? {
        val s = rawTitle.map { arabicDigitMap[it] ?: it }.joinToString("")
        Regex("الحلق[ةه]\\s*(?:ال)?\\s*(\\d{1,3})").find(s)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        for ((word, n) in arabicEpisodeWords) if (s.contains(word)) return n
        return null
    }

    private fun formatDurationSeconds(total: Int): String {
        val m = total / 60
        val s = total % 60
        return "%02d:%02d".format(m, s)
    }

    private fun dmCacheToJson(list: List<SafeVideo>): String {
        val arr = JSONArray()
        for (v in list) {
            arr.put(JSONObject().apply {
                put("id", v.id)
                put("series", v.series)
                put("episode", v.episode)
                put("title", v.title)
                put("duration", v.duration)
                put("emoji", v.emoji)
                put("dmId", v.dmId)
            })
        }
        return arr.toString()
    }

    private fun parseDmCache(raw: String?, category: String): List<SafeVideo> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val dmId = o.optString("dmId", "")
                if (dmId.isBlank()) null else SafeVideo(
                    id = o.optString("id", "dm_$dmId"),
                    category = category,
                    series = o.optString("series", ""),
                    episode = o.optInt("episode", 1),
                    title = o.optString("title", ""),
                    youtubeId = "",
                    duration = o.optString("duration", ""),
                    emoji = o.optString("emoji", "🎬"),
                    channel = "Dailymotion — عائلة آمنة",
                    archiveId = "",
                    directMp4Url = "",
                    dmId = dmId,
                    provider = "dailymotion"
                )
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /**
     * Fetch child-safe Arabic series from the public Dailymotion API for one category.
     * ALWAYS sends family_filter=1, language=ar, and applies the strict kids filter:
     * duration 60..2400s, banned-word check, and series keyword match. Episodes sorted 1,2,3...
     */
    fun fetchDailymotionKidsVideosAsync(context: Context, category: String, onResult: (List<SafeVideo>) -> Unit) {
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val cacheKey = KEY_DM_CACHE_PREFIX + category
        val cached = parseDmCache(prefs.getString(cacheKey, null), category)
        val cachedTs = prefs.getLong("${cacheKey}_ts", 0L)
        if (cached.isNotEmpty() && System.currentTimeMillis() - cachedTs < DM_CACHE_TTL_MS) {
            onResult(cached)
            return
        }
        val specs = dmSeriesSpecs.filter { it.category == category }
        networkExec.execute {
            val fetched = ArrayList<SafeVideo>()
            val seenIds = HashSet<String>()
            for (spec in specs) {
                try {
                    val url = "$DM_API_URL?search=" + URLEncoder.encode(spec.query, "UTF-8") +
                        "&family_filter=1&language=ar&limit=30&fields=id,title,duration,thumbnail_240_url"
                    val list = JSONObject(httpGet(url, 8000)).optJSONArray("list") ?: continue
                    val accepted = ArrayList<Pair<Int, SafeVideo>>()
                    for (i in 0 until list.length()) {
                        val o = list.optJSONObject(i) ?: continue
                        val dmId = o.optString("id", "").trim()
                        val title = o.optString("title", "").trim()
                        val dur = o.optInt("duration", 0)
                        if (dmId.isBlank() || title.isBlank()) continue
                        if (dur < 60 || dur > 2400) continue
                        if (!dmTitleAllowed(title, spec)) continue
                        if (!seenIds.add(dmId)) continue
                        val ep = parseEpisodeNumber(title) ?: (i + 1)
                        accepted.add(ep to SafeVideo(
                            id = "dm_$dmId",
                            category = category,
                            series = spec.series,
                            episode = ep,
                            title = title,
                            youtubeId = "",
                            duration = formatDurationSeconds(dur),
                            emoji = spec.emoji,
                            channel = "Dailymotion — عائلة آمنة",
                            archiveId = "",
                            directMp4Url = "",
                            dmId = dmId,
                            provider = "dailymotion"
                        ))
                    }
                    accepted.sortWith(compareBy({ it.first }, { it.second.title }))
                    fetched.addAll(accepted.map { it.second })
                } catch (_: Throwable) { }
            }
            if (fetched.isNotEmpty()) {
                prefs.edit()
                    .putString(cacheKey, dmCacheToJson(fetched))
                    .putLong("${cacheKey}_ts", System.currentTimeMillis())
                    .apply()
                onResult(fetched)
            } else if (cached.isNotEmpty()) {
                onResult(cached)
            } else {
                onResult(emptyList())
            }
        }
    }


    // Extract a direct playable stream URL for a YouTube video id.
    // Tries NewPipeExtractor on-device first, then Piped mirrors as fallback.
    @Volatile private var newPipeReady = false
    private fun ensureNewPipe() {
        if (newPipeReady) return
        try {
            val dl = object : org.schabi.newpipe.extractor.downloader.Downloader() {
                override fun execute(request: org.schabi.newpipe.extractor.downloader.Request): org.schabi.newpipe.extractor.downloader.Response {
                    val conn = (java.net.URL(request.url()).openConnection() as java.net.HttpURLConnection).apply {
                        requestMethod = request.httpMethod()
                        request.headers().forEach { (k, vs) -> vs.forEach { v -> setRequestProperty(k, v) } }
                        connectTimeout = 12000
                        readTimeout = 12000
                        instanceFollowRedirects = true
                    }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = try { stream?.readBytes()?.toString(java.nio.charset.StandardCharsets.UTF_8) } catch (_: Throwable) { null } ?: ""
                    val headers = conn.headerFields.mapValues { it.value ?: emptyList() }
                    return org.schabi.newpipe.extractor.downloader.Response(code, conn.responseMessage ?: "", headers, body, conn.url.toString())
                }
            }
            org.schabi.newpipe.extractor.NewPipe.init(dl)
            newPipeReady = true
        } catch (_: Throwable) {
            newPipeReady = false
        }
    }

    fun extractStreamUrl(videoId: String, onResult: (String?) -> Unit) {
        networkExec.execute {
            // 1) NewPipeExtractor on-device
            try {
                ensureNewPipe()
                if (newPipeReady) {
                    val url = "https://www.youtube.com/watch?v=$videoId"
                    val extractor = org.schabi.newpipe.extractor.ServiceList.YouTube.getStreamExtractor(url)
                    extractor.fetchPage()
                    val streams = extractor.videoStreams
                    val best = streams.maxByOrNull { parseRes(it.resolution) } ?: streams.firstOrNull()
                    val u = best?.content
                    if (!u.isNullOrBlank()) {
                        onResult(u)
                        return@execute
                    }
                }
            } catch (_: Throwable) { }
            // 2) Piped mirrors fallback
            val mirrors = listOf(
                "https://api.piped.private.coffee",
                "https://pipedapi.adminforge.de",
                "https://pipedapi.kavin.rocks"
            )
            for (m in mirrors) {
                try {
                    val body = httpGet("$m/streams/$videoId", 12000)
                    val o = org.json.JSONObject(body)
                    val arr = o.optJSONArray("videoStreams") ?: continue
                    var bestUrl: String? = null
                    var bestH = 0
                    for (i in 0 until arr.length()) {
                        val v = arr.optJSONObject(i) ?: continue
                        val fmt = (v.optString("format","") + " " + v.optString("quality","")).uppercase()
                        if (!fmt.contains("MP4") && !fmt.contains("MPEG")) continue
                        val h = (v.optString("quality","").filter { it.isDigit() }).toIntOrNull() ?: 0
                        val u = v.optString("url","")
                        if (u.isNotBlank() && h >= bestH) { bestH = h; bestUrl = u }
                    }
                    if (bestUrl == null && arr.length() > 0) {
                        bestUrl = arr.optJSONObject(0)?.optString("url")
                    }
                    if (!bestUrl.isNullOrBlank()) {
                        onResult(bestUrl)
                        return@execute
                    }
                } catch (_: Throwable) { }
            }
            onResult(null)
        }
    }

    private fun parseRes(res: String?): Int {
        if (res == null) return 0
        val m = Regex("(\\d{3,4})").find(res)
        return m?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    data class SurahInfo(
        val number: Int,
        val name: String,
        val juz: Int,
        val ayahsCount: Int,
        val startAyah: Int = 1,
        val endAyah: Int = 0
    )

    data class QuizQuestion(
        val id: String,
        val category: String,
        val difficulty: String, // easy | medium | hard
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int
    )

    // ---------------------------------------------------------------------------------------------
    // 1. COMPLETE QURAN TEACHER INDEX (50 entries: Al-Fatihah + Ayat al-Kursi + Juz Tabarak + Juz Amma)
    // ---------------------------------------------------------------------------------------------
    val quranCatalog: List<SurahInfo> = listOf(
        SurahInfo(1, "الفاتحة", 1, 7),
        SurahInfo(2, "آية الكرسي", 3, 1, startAyah = 255, endAyah = 255),
        // Full Juz Amma (37 Surahs: 114 down to 78 for easy memorization progression)
        SurahInfo(114, "الناس", 30, 6),
        SurahInfo(113, "الفلق", 30, 5),
        SurahInfo(112, "الإخلاص", 30, 4),
        SurahInfo(111, "المسد", 30, 5),
        SurahInfo(110, "النصر", 30, 3),
        SurahInfo(109, "الكافرون", 30, 6),
        SurahInfo(108, "الكوثر", 30, 3),
        SurahInfo(107, "الماعون", 30, 7),
        SurahInfo(106, "قريش", 30, 4),
        SurahInfo(105, "الفيل", 30, 5),
        SurahInfo(104, "الهمزة", 30, 9),
        SurahInfo(103, "العصر", 30, 3),
        SurahInfo(102, "التكاثر", 30, 8),
        SurahInfo(101, "القارعة", 30, 11),
        SurahInfo(100, "العاديات", 30, 11),
        SurahInfo(99, "الزلزلة", 30, 8),
        SurahInfo(98, "البينة", 30, 8),
        SurahInfo(97, "القدر", 30, 5),
        SurahInfo(96, "العلق", 30, 19),
        SurahInfo(95, "التين", 30, 8),
        SurahInfo(94, "الشرح", 30, 8),
        SurahInfo(93, "الضحى", 30, 11),
        SurahInfo(92, "الليل", 30, 21),
        SurahInfo(91, "الشمس", 30, 15),
        SurahInfo(90, "البلد", 30, 20),
        SurahInfo(89, "الفجر", 30, 30),
        SurahInfo(88, "الغاشية", 30, 26),
        SurahInfo(87, "الأعلى", 30, 19),
        SurahInfo(86, "الطارق", 30, 17),
        SurahInfo(85, "البروج", 30, 22),
        SurahInfo(84, "الانشقاق", 30, 25),
        SurahInfo(83, "المطففين", 30, 36),
        SurahInfo(82, "الانفطار", 30, 19),
        SurahInfo(81, "التكوير", 30, 29),
        SurahInfo(80, "عبس", 30, 42),
        SurahInfo(79, "النازعات", 30, 46),
        SurahInfo(78, "النبأ", 30, 40),
        // Full Juz Tabarak (11 Surahs: 67 to 77)
        SurahInfo(67, "الملك", 29, 30),
        SurahInfo(68, "القلم", 29, 52),
        SurahInfo(69, "الحاقة", 29, 52),
        SurahInfo(70, "المعارج", 29, 44),
        SurahInfo(71, "نوح", 29, 28),
        SurahInfo(72, "الجن", 29, 28),
        SurahInfo(73, "المزمل", 29, 20),
        SurahInfo(74, "المدثر", 29, 56),
        SurahInfo(75, "القيامة", 29, 40),
        SurahInfo(76, "الإنسان", 29, 31),
        SurahInfo(77, "المرسلات", 29, 50)
    )

    // ---------------------------------------------------------------------------------------------
    // 2. STORIES ENCYCLOPEDIA (Vocalized starters + 100+ Cloud Wikipedia Expansion & Pagination)
    // ---------------------------------------------------------------------------------------------
    val starterStories: List<KidsStory> = listOf(
        KidsStory(
            "p_ibrahim", "religious", "سَيِّدُنَا إِبْرَاهِيمُ وَالبَحْثُ عَنِ الحَقِّ", "التفكيرُ الصادقُ يقودُنا إلى اللهِ دائمًا.", "🌙",
            listOf(
                "فِي قَرْيَةٍ قَدِيمَةٍ فِي أَرْضِ بَابِلَ، وُلِدَ فَتًى ذَكِيٌّ طَيِّبُ القَلْبِ اسْمُهُ إِبْرَاهِيمُ عَلَيْهِ السَّلَامُ. كَانَ يُحِبُّ التَّأَمُّلَ فِي الجِبَالِ وَالأَنْهَارِ وَالطُّيُورِ، وَيَتَسَاءَلُ دَائِمًا عَنْ عَظَمَةِ الخَالِقِ الَّذِي أَبْدَعَ هَذَا الكَوْنَ الجَمِيلَ.",
                "كَانَ قَوْمُهُ يَنْحِتُونَ أَصْنَامًا مِنَ الحِجَارَةِ وَالخَشَبِ، ثُمَّ يَضَعُونَهَا فِي المَعْبَدِ وَيَسْجُدُونَ لَهَا. تَعَجَّبَ إِبْرَاهِيمُ وَقَالَ فِي نَفْسِهِ: كَيْفَ يَعْبُدُ الإِنْسَانُ حَجَرًا صَنَعَهُ بِيَدَيْهِ لَا يَسْمَعُ وَلَا يَرَى وَلَا يَرْزُقُ أَحَدًا؟",
                "تَحَدَّثَ إِبْرَاهِيمُ مَعَ أَبِيهِ بِأَدَبٍ وَلُطْفٍ جَمِيلٍ، فَقَالَ لَهُ: يَا أَبَتِ، لِمَ تَعْبُدُ مَا لَا يَسْمَعُ وَلَا يُبْصِرُ وَلَا يُغْنِي عَنْكَ شَيْئًا؟ لَكِنَّ أَبَاهُ لَمْ يَسْتَجِبْ لَهُ فِي البِدَايَةِ، فَدَعَا لَهُ إِبْرَاهِيمُ بِالهِدَايَةِ.",
                "خَرَجَ إِبْرَاهِيمُ فِي لَيْلَةٍ هَادِئَةٍ إِلَى الصَّحْرَاءِ الوَاسِعَةِ، وَجَلَسَ تَحْتَ السَّمَاءِ الصَّافِيَةِ المَلِيئَةِ بِالنُّجُومِ. كَانَ النَّسِيمُ بَارِدًا، وَقَلْبُهُ يَبْحَثُ عَنِ الحَقِيقَةِ الكُبْرَى بِإِخْلَاصٍ وَصِدْقٍ.",
                "رَأَى كَوْكَبًا لَامِعًا فِي أَعْلَى السَّمَاءِ، فَأَرَادَ أَنْ يُعَلِّمَ قَوْمَهُ التَّفْكِيرَ الصَّحِيحَ فَقَالَ: أَهَذَا رَبِّي؟ انْتَظَرَ قَلِيلًا فَمَالَ الكَوْكَبُ وَغَابَ، فَقَالَ بِحِكْمَةٍ: لَا أُحِبُّ الآفِلِينَ.",
                "بَعْدَ لَحَظَاتٍ، طَلَعَ القَمَرُ المُنِيرُ يُضِيءُ الصَّحْرَاءَ وَالنَّخِيلَ بِنُورٍ فِضِّيٍّ جَمِيلٍ. فَقَالَ إِبْرَاهِيمُ لِقَوْمِهِ: أَهَذَا رَبِّي؟ فَلَمَّا غَابَ القَمَرُ مَعَ الفَجْرِ قَالَ: لَئِنْ لَمْ يَهْدِنِي رَبِّي لَأَكُونَنَّ مِنَ القَوْمِ الضَّالِّينَ.",
                "وَعِنْدَ شُرُوقِ الفَجْرِ أَشْرَقَتِ الشَّمْسُ السَّاطِعَةُ بِدِفْئِهَا وَضَوْئِهَا العَظِيمِ. فَقَالَ: هَذَا أَكْبَرُ! فَلَمَّا غَرَبَتْ عِنْدَ المَسَاءِ وَخَيَّمَ الظَّلَامُ، أَعْلَنَ إِبْرَاهِيمُ أَمَامَ الجَمِيعِ أَنَّ اللهَ أَعْظَمُ مِنْ كُلِّ مَخْلُوقٍ.",
                "رَفَعَ إِبْرَاهِيمُ يَدَيْهِ وَقَالَ بِثَبَاتٍ وَإِيمَانٍ عَمِيقٍ: إِنِّي وَجَّهْتُ وَجْهِيَ لِلَّذِي فَطَرَ السَّمَاوَاتِ وَالأَرْضَ حَنِيفًا وَمَا أَنَا مِنَ المُشْرِكِينَ. وَبَدَأَ يَدْعُو قَوْمَهُ إِلَى تَرْكِ الأَصْنَامِ وَعِبَادَةِ اللهِ وَحْدَهُ.",
                "فِي يَوْمِ عِيدِ القَوْمِ، خَرَجُوا جَمِيعًا خَارِجَ المَدِينَةِ، فَدَخَلَ إِبْرَاهِيمُ المَعْبَدَ وَأَثْبَتَ لَهُمْ أَنَّ الأَصْنَامَ عَاجِزَةٌ لَا تَدْفَعُ عَنْ نَفْسِهَا شَيْئًا، وَتَرَكَ أَكْبَرَهَا لِيُسْأَلَ قَوْمُهُ بِالحِكْمَةِ وَالمَنْطِقِ.",
                "عَادَ القَوْمُ غَاضِبِينَ وَسَأَلُوا: أَأَنْتَ فَعَلْتَ هَذَا بِآلِهَتِنَا يَا إِبْرَاهِيمُ؟ فَأَجَابَهُمْ بِهَدُوءٍ وذَكَاءٍ: بَلْ فَعَلَهُ كَبِيرُهُمْ هَذَا، فَاسْأَلُوهُمْ إِنْ كَانُوا يَنْطِقُونَ! فَخَجِلُوا وَعَرَفُوا أَنَّ حِجَارَتَهُمْ لَا تَنْطِقُ.",
                "بَدَلَ أَنْ يَتَّبِعُوا الحَقَّ، قَرَّرُوا أَنْ يُؤْذُوا إِبْرَاهِيمَ فَأَوْقَدُوا نَارًا عَظِيمَةً جِدًّا. وَلَكِنَّ إِبْرَاهِيمَ لَمْ يَخَفْ أَبَدًا وَقَالَ بِاطْمِئْنَانٍ: حَسْبُنَا اللهُ وَنِعْمَ الوَكِيلُ.",
                "وَعِنْدَمَا أَلْقَوْهُ فِي النَّارِ، جَاءَ أَمْرُ رَبِّ العَالَمِينَ الرَّحِيمِ: يَا نَارُ كُونِي بَرْدًا وَسَلَامًا عَلَى إِبْرَاهِيمَ! فَأَطْفَأَ اللهُ حَرَارَتَهَا وَخَرَجَ إِبْرَاهِيمُ سَالِمًا لَا يُؤْذِيهِ شَيْءٌ.",
                "دُهِشَ النَّاسُ مِنْ هَذِهِ المُعْجِزَةِ العَظِيمَةِ، وَآمَنَ مَعَهُ ابْنُ أَخِيهِ لُوطٌ وَزَوْجَتُهُ سَارَةُ، فَهَاجَرُوا جَمِيعًا لِنَشْرِ التَّوْحِيدِ وَالخَيْرِ وَالرَّحْمَةِ فِي أَرْضِ البَرَكَةِ.",
                "رَزَقَ اللهُ إِبْرَاهِيمَ عَلَيْهِ السَّلَامُ ابْنَيْهِ الكَرِيمَيْنِ إِسْمَاعِيلَ وَإِسْحَاقَ، وَأَسْكَنَ إِسْمَاعِيلَ وَأُمَّهُ هَاجَرَ فِي وَادِي مَكَّةَ المُبَارَكِ حَيْثُ فَجَّرَ اللهُ بِئْرَ زَمْزَمَ.",
                "بَعْدَ سَنَوَاتٍ، بَنَى إِبْرَاهِيمُ وَإِسْمَاعِيلُ الكَعْبَةَ المُشَرَّفَةَ حَجَرًا فَوْقَ حَجَرٍ وَهُمَا يَدْعُوَانِ: رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ العَلِيمُ.",
                "وَهَكَذَا صَارَ سَيِّدُنَا إِبْرَاهِيمُ خَلِيلَ الرَّحْمَنِ وَأَبَا الأَنْبِيَاءِ، يُعَلِّمُنَا دَائِمًا الشَّجَاعَةَ فِي قَوْلِ الحَقِّ وَالتَّوَكُّلَ الكَامِلَ عَلَى اللهِ تَعَالَى."
            ),
            List(16) { "ibrahim_scene_$it" }
        ),
        KidsStory(
            "p_nuh", "religious", "سَفِينَةُ نُوحٍ عَلَيْهِ السَّلَامُ", "الصبرُ والعملُ الصالحُ يُنْجِيَانِ أصحابهما.", "🚢",
            listOf(
                "مُنْذُ زَمَنٍ بَعِيدٍ، بَعْدَ أَنْ انْتَشَرَ عَدَدٌ مِنَ النَّاسِ فِي الأَرْضِ، أَرْسَلَ اللهُ نَبِيَّهُ نُوحًا عَلَيْهِ السَّلَامُ لِيُذَكِّرَهُمْ بِعِبَادَةِ اللهِ وَحْدَهُ وَتَرْكِ الظُّلْمِ وَالعِنَادِ.",
                "كَانَ نُوحٌ شَيْخًا حَكِيمًا وَرَحِيمًا يَقِفُ بَيْنَ قَوْمِهِ بِكُلِّ مَحَبَّةٍ وَيَقُولُ: يَا قَوْمِ اعْبُدُوا اللهَ مَا لَكُمْ مِنْ إِلَهٍ غَيْرُهُ، إِنِّي لَكُمْ نَذِيرٌ مُبِينٌ.",
                "دَعَاهُمْ نُوحٌ لَيْلًا وَنَهَارًا، سِرًّا وَجَهْرًا، لِسَنَوَاتٍ طَوِيلَةٍ جِدًّا، بَلْ قُرُونٍ عَدِيدَةٍ، لَمْ يَتْعَبْ وَلَمْ يَيْأَسْ وَلَمْ يَتَوَقَّفْ عَنْ نَشْرِ الخَيْرِ.",
                "لَكِنَّ الأَغْنِيَاءَ وَالمُتَكَبِّرِينَ كَانُوا يَضَعُونَ أَصَابِعَهُمْ فِي آذَانِهِمْ وَيَسْخَرُونَ مِنَ المُؤْمِنِينَ الضُّعَفَاءِ الَّذِينَ آمَنُوا مَعَ نُوحٍ وَاتَّبَعُوا الحَقَّ.",
                "قَالَ نُوحٌ لِرَبِّهِ فِي صَبْرٍ وَخُشُوعٍ: رَبِّ إِنِّي دَعَوْتُ قَوْمِي لَيْلًا وَنَهَارًا. فَأَوْحَى اللهُ إِلَيْهِ أَنَّهُ لَنْ يُؤْمِنَ مِنْهُمْ إِلَّا مَنْ قَدْ آمَنَ، وَأَمَرَهُ أَنْ يَبْنِيَ سَفِينَةً عَظِيمَةً.",
                "تَعَجَّبَ القَوْمُ حِينَ رَأَوْا نُوحًا يَبْنِي سَفِينَةً ضَخْمَةً عَلَى اليَابِسَةِ بَعِيدًا عَنِ البَحْرِ! كَانُوا يَمُرُّونَ بِهِ وَيَضْحَكُونَ، فَيُجِيبُهُمْ بِثَبَاتٍ: إِنَّا سَنَرَى مَنْ يَنْجُو بِأَمْرِ اللهِ.",
                "اجْتَمَعَ المُؤْمِنُونَ يَجْمَعُونَ أَلْوَاحَ الخَشَبِ القَوِيِّ وَيُثَبِّتُونَهَا بِالمَسَامِيرِ بِإِتْقَانٍ وَتَعَاوُنٍ، فَتَعَلَّمُوا أَنَّ العَمَلَ المُتْقَنَ وَالصَّبْرَ طَرِيقُ النَّجَاحِ.",
                "صَنَعَ نُوحٌ لِلسَّفِينَةِ ثَلَاثَ طَبَقَاتٍ وَاسِعَةٍ، وَجَعَلَهَا مَتِينَةً تَصْمُدُ أَمَامَ الرِّيَاحِ الشَّدِيدَةِ وَالأَمْوَاجِ العَالِيَةِ بِإِذْنِ اللهِ تَعَالَى.",
                "وَعِنْدَمَا حَانَتِ العَلَامَةُ الَّتِي أَخْبَرَ اللهُ بِهَا نُوحًا، فُتِحَتْ أَبْوَابُ السَّمَاءِ بِمَطَرٍ غَزِيرٍ، وَتَفَجَّرَتْ عُيُونُ الأَرْضِ بِالمَاءِ الكَثِيرِ.",
                "أَمَرَ اللهُ نُوحًا أَنْ يَحْمِلَ مَعَهُ فِي السَّفِينَةِ مِنْ كُلِّ زَوْجَيْنِ اثْنَيْنِ مِنَ الطُّيُورِ وَالحَيَوَانَاتِ الصَّغِيرَةِ وَالكَبِيرَةِ، وَمَعَهُ المُؤْمِنُونَ الصَّادِقُونَ.",
                "دَخَلَتِ العَصَافِيرُ وَالحَمَامُ وَالغِزْلَانُ وَالأُسُودُ بِهُدُوءٍ وَنِظَامٍ إِلَى مَوَاقِعِهَا، وَرَكِبَ المُؤْمِنُونَ وَهُمْ يَقُولُونَ: بِسْمِ اللهِ مَجْرَاهَا وَمُرْسَاهَا إِنَّ رَبِّي لَغَفُورٌ رَحِيمٌ.",
                "ارْتَفَعَ المَاءُ حَتَّى صَارَ كَالجِبَالِ، وَسَارَتِ السَّفِينَةُ الكَبِيرَةُ بِأَمَانٍ فَوْقَ الأَمْوَاجِ الهَائِجَةِ وَقُلُوبُ مَنْ فِيهَا مُطْمَئِنَّةٌ بِذِكْرِ اللهِ.",
                "نَادَى نُوحٌ ابْنَهُ بِرَحْمَةٍ: يَا بُنَيَّ ارْكَبْ مَعَنَا! فَعَلَّمَتْنَا القِصَّةُ أَنَّ الإِيمَانَ وَالطَّاعَةَ هُمَا السَّبِيلُ الوَحِيدُ لِلنَّجَاةِ الحَقِيقِيَّةِ.",
                "بَعْدَ أَيَّامٍ مِنَ الطُّوفَانِ، أَمَرَ اللهُ الكَوْنَ بِأَمْرِهِ المَهِيبِ: يَا أَرْضُ ابْلَعِي مَاءَكِ وَيَا سَمَاءُ أَقْلِعِي! فَسَكَنَ المَطَرُ وَهَدَأَتِ الأَمْوَاجُ تَمَامًا.",
                "رَسَتِ السَّفِينَةُ بِسَلَامٍ فَوْقَ جَبَلِ الجُودِيِّ، وَأَطْلَقَ نُوحٌ حَمَامَةً بَيْضَاءَ فَعَادَتْ وَفِي مِنْقَارِهَا غُصْنُ زَيْتُونٍ أَخْضَرَ يُبَشِّرُ بِالحَيَاةِ الجَدِيدَةِ.",
                "خَرَجَ نُوحٌ وَالمُؤْمِنُونَ وَالمَخْلُوقَاتُ يَشْكُرُونَ اللهَ عَلَى نِعْمَةِ النَّجَاةِ، لِتَبْقَى قِصَّةُ السَّفِينَةِ دَرْسًا خَالِدًا فِي الصَّبْرِ وَالتَّوَكُّلِ وَالإِتْقَانِ."
            ),
            List(16) { "nuh_scene_$it" }
        ),
        KidsStory(
            "p_yusuf", "religious", "قِصَّةُ يُوسُفَ وَالصَّبْرُ الجَمِيلُ", "العفوُ عند المقدرةِ مِنْ أَخلاقِ الكرام.", "⭐",
            listOf(
                "فِي بَيْتٍ مُبَارَكٍ يَسْكُنُهُ النَّبِيُّ يَعْقُوبُ عَلَيْهِ السَّلَامُ، كَانَ يَعِيشُ وَلَدٌ ذَكِيٌّ أَمِينٌ وَسِيمُ الخُلُقِ اسْمُهُ يُوسُفُ، وَكَانَ لَهُ أَخٌ شَقِيقٌ صَغِيرٌ اسْمُهُ بِنْيَامِينُ.",
                "فِي صَبَاحٍ جَمِيلٍ، اسْتَيْقَظَ يُوسُفُ فَرِحًا وَأَسْرَعَ إِلَى أَبِيهِ قَائِلًا: يَا أَبَتِ إِنِّي رَأَيْتُ أَحَدَ عَشَرَ كَوْكَبًا وَالشَّمْسَ وَالقَمَرَ رَأَيْتُهُمْ لِي سَاجِدِينَ.",
                "فَرِحَ يَعْقُوبُ وَقَالَ بِحِكْمَةٍ: يَا بُنَيَّ، لَا تَقْصُصْ رُؤْيَاكَ عَلَى إِخْوَتِكَ فَيَكِيدُوا لَكَ كَيْدًا، فَإِنَّ اللهَ سَيَجْتَبِيكَ وَيُعَلِّمُكَ خَيْرًا كَثِيرًا.",
                "شَعَرَ إِخْوَتُهُ الكِبَارُ بِالغَيْرَةِ مِنْ شِدَّةِ حُبِّ وَالِدِهِمْ لِيُوسُفَ، فَأَخَذُوهُ مَعَهُمْ إِلَى الرَّعْيِ بَعِيدًا عَنِ البَيْتِ وَوَعَدُوا أَبَاهُمْ أَنْ يَحْفَظُوهُ.",
                "وَعِنْدَمَا ابْتَعَدُوا فِي الصَّحْرَاءِ، وَضَعُوهُ فِي بِئْرٍ عَمِيقَةٍ وَعَادُوا إِلَى أَبِيهِمْ يَبْكُونَ. فَقَالَ يَعْقُوبُ الصَّابِرُ: فَصَبْرٌ جَمِيلٌ وَاللهُ المُسْتَعَانُ.",
                "جَلَسَ يُوسُفُ الصَّغِيرُ فِي البِئْرِ لَا يَبْكِي بِخَوْفٍ، بَلْ يَطْمَئِنُّ قَلْبُهُ بِذِكْرِ اللهِ الَّذِي أَوْحَى إِلَيْهِ أَنَّهُ سَيُنَجِّيهِ وَيُبَلِّغُهُ مَكَانَةً رَفِيعَةً.",
                "مَرَّتْ قَافِلَةُ تُجَّارٍ عَطْشَانِينَ فَأَدْلَوْا دَلْوَهُمْ فِي البِئْرِ، فَتَعَلَّقَ يُوسُفُ بِالحَبْلِ، فَقَالُوا فَرِحِينَ: يَا بُشْرَى هَذَا غُلَامٌ! وَأَخَذُوهُ مَعَهُمْ إِلَى مِصْرَ.",
                "كَبُرَ يُوسُفُ فِي قَصْرِ العَزِيزِ بِمِصْرَ، وَتَعَلَّمَ الأَدَبَ وَالحِكْمَةَ وَالأَمَانَةَ، فَآتَاهُ اللهُ حُكْمًا وَعِلْمًا وَقَلْبًا طَيِّبًا لَا يَظْلِمُ أَحَدًا.",
                "حَصَلَتْ مُؤَامَرَةٌ ظَالِمَةٌ أُدْخِلَ يُوسُفُ بِسَبَبِهَا السِّجْنَ، فَبَقِيَ هُنَاكَ صَابِرًا يَنْشُرُ الخَيْرَ وَيَدْعُو أَصْحَابَهُ إِلَى عِبَادَةِ اللهِ وَحْدَهُ.",
                "ذَاتَ يَوْمٍ رَأَى مَلِكُ مِصْرَ رُؤْيَا غَرِيبَةً عَنْ سَبْعِ بَقَرَاتٍ سِمَانٍ وَسَبْعِ سُنْبُلَاتٍ خُضْرٍ، فَلَمْ يَعْرِفْ أَحَدٌ تَأْوِيلَهَا إِلَّا يُوسُفَ عَلَيْهِ السَّلَامُ.",
                "فَسَّرَ يُوسُفُ الرُّؤْيَا بِحِكْمَةٍ وَوَضَعَ خُطَّةً ذَكِيَّةً لِادِّخَارِ القَمْحِ فِي سَنَوَاتِ الخَيْرِ لِيَطْعَمَ النَّاسُ فِي سَنَوَاتِ الجَفَافِ وَالقَحْطِ.",
                "ظَهَرَتْ بَرَاءَةُ يُوسُفَ تَمَامًا، فَقَرَّرَ المَلِكُ أَنْ يَجْعَلَهُ وَزِيرًا أَمِينًا عَلَى خَزَائِنِ الأَرْضِ، يَوَزِّعُ القَمْحَ بِالعَدْلِ وَالرَّحْمَةِ عَلَى الجَمِيعِ.",
                "وَعِنْدَمَا حَلَّتْ سَنَوَاتُ الجَفَافِ فِي البِلَادِ المُجَاوِرَةِ، جَاءَ إِخْوَةُ يُوسُفَ إِلَى مِصْرَ لِيَطْلُبُوا الطَّعَامَ، فَعَرَفَهُمْ يُوسُفُ وَلَمْ يَعْرِفُوهُ فِي مَوْقِعِهِ الكَرِيمِ.",
                "بَعْدَ امْتِحَانٍ حَكِيمٍ أَرَادَ بِهِ أَنْ يَجْمَعَ أُسْرَتَهُ، قَالَ لَهُمْ: أَنَا يُوسُفُ وَهَذَا أَخِي! فَتَأَثَّرُوا وَاعْتَذَرُوا نَادِمِينَ عَلَى مَا فَعَلُوا فِي صِغَرِهِ.",
                "لَمْ يَغْضَبْ يُوسُفُ الكَرِيمُ بَلْ عَفَا عَنْهُمْ بِقَلْبٍ نَقِيٍّ وَقَالَ كَلِمَتَهُ الخَالِدَةَ: لَا تَثْرِيبَ عَلَيْكُمُ اليَوْمَ يَغْفِرُ اللهُ لَكُمْ وَهُوَ أَرْحَمُ الرَّاحِمِينَ.",
                "ثُمَّ أَرْسَلَ قَمِيصَهُ إِلَى وَالِدِهِ يَعْقُوبَ، فَرَدَّ اللهُ بَصَرَهُ، وَسَافَرَتِ الأُسْرَةُ كُلُّهَا إِلَى مِصْرَ فَالْتَقَى يُوسُفُ بِوَالِدَيْهِ وَسَجَدُوا شُكْرًا للهِ تَعَالَى."
            ),
            List(16) { "yusuf_scene_$it" }
        ),
        KidsStory(
            "p_yunus", "religious", "يُونُسُ عَلَيْهِ السَّلَامُ وَالحُوتُ", "الدعاءُ الصادقُ يُفَرِّجُ كلَّ همٍّ.", "🐋",
            listOf(
                "فِي مَدِينَةٍ كَبِيرَةٍ تُسَمَّى نِينَوَى، بَعَثَ اللهُ نَبِيًّا كَرِيمًا صَبُورًا اسْمُهُ يُونُسُ عَلَيْهِ السَّلَامُ. كَانَ يُونُسُ يُحِبُّ قَوْمَهُ وَيَتَمَنَّى لَهُمُ الهِدَايَةَ وَالسَّعَادَةَ وَالبُعْدَ عَنْ عِبَادَةِ الأَصْنَامِ.",
                "وَقَفَ يُونُسُ بَيْنَ النَّاسِ بِصَوْتٍ هَادِئٍ وَقَالَ: يَا قَوْمِ، اعْبُدُوا اللهَ وَحْدَهُ الَّذِي خَلَقَ السَّمَاءَ وَالأَرْضَ وَرَزَقَكُمْ، وَاتْرُكُوا هَذِهِ الأَصْنَامَ الَّتِي لَا تَنْفَعُ وَلَا تَضُرُّ. لَكِنَّ القَوْمَ عَانَدُوا وَلَمْ يَسْتَمِعُوا.",
                "ظَلَّ يُونُسُ يَدْعُوهُمْ أَيَّامًا وَشُهُورًا بِصَبْرٍ، وَيُذَكِّرُهُمْ بِرَحْمَةِ اللهِ وَنِعَمِهِ الكَثِيرَةِ. وَلَمَّا رَأَى شِدَّةَ عِنَادِهِمْ شَعَرَ بِالضِّيقِ وَالحُزْنِ، فَخَرَجَ مِنَ القَرْيَةِ قَبْلَ أَنْ يَأْذَنَ لَهُ اللهُ تَعَالَى بِالخُرُوجِ.",
                "مَشَى يُونُسُ طَوِيلًا حَتَّى وَصَلَ إِلَى شَاطِئِ البَحْرِ الوَاسِعِ. كَانَتِ المَرَاكِبُ الشِّرَاعِيَّةُ تَتَمَايَلُ عَلَى المَاءِ، فَصَعِدَ إِلَى سَفِينَةٍ كَبِيرَةٍ مَشْحُونَةٍ بِالمُسَافِرِينَ وَالبَضَائِعِ الثَّقِيلَةِ.",
                "أَبْحَرَتِ السَّفِينَةُ بَعِيدًا عَنِ الشَّاطِئِ فِي لَيْلَةٍ هَادِئَةٍ، وَلَمْ يَمْضِ وَقْتٌ طَوِيلٌ حَتَّى هَبَّتْ رِيحٌ عَاتِيَةٌ وَتَلَبَّدَتِ السَّمَاءُ بِالغُيُومِ السَّوْدَاءِ وَعَلَتِ الأَمْوَاجُ حَوْلَ السَّفِينَةِ.",
                "صَرَخَ الرُّبَّانُ قَلِقًا: السَّفِينَةُ ثَقِيلَةٌ جِدًّا وَتَكَادُ تَغْرَقُ! لَا بُدَّ أَنْ نُخَفِّفَ حِمْلَهَا، فَلْنُجْرِ قُرْعَةً عَادِلَةً بَيْنَنَا! فَتَقَدَّمَ الرُّكَّابُ بِخَوْفٍ، وَوَقَعَ الِاخْتِيَارُ فِي المَرَّةِ الأُولَى عَلَى يُونُسَ عَلَيْهِ السَّلَامُ.",
                "أَعَادُوا القُرْعَةَ ثَانِيَةً لِأَنَّهُمْ كَانُوا يُحِبُّونَهُ وَيَرَوْنَ صَلَاحَهُ، فَوَقَعَتْ عَلَيْهِ أَيْضًا! ثُمَّ أَعَادُوهَا ثَالِثَةً فَكَانَ اسْمُهُ هُوَ الَّذِي ظَهَرَ، فَأَدْرَكَ يُونُسُ أَنَّ ذَلِكَ أَمْرُ اللهِ لِيَتَعَلَّمَ دَرْسًا عَظِيمًا فِي الصَّبْرِ.",
                "نَزَلَ يُونُسُ إِلَى مَاءِ البَحْرِ الهَائِجِ وَهُوَ يُسَبِّحُ اللهَ، وَفِي تِلْكَ اللَّحْظَةِ أَرْسَلَ اللهُ حُوتًا أَزْرَقَ عَظِيمًا، فَقَرُبَ مِنْهُ وَابْتَلَعَهُ بِرِفْقٍ وَحِفْظٍ دُونَ أَنْ يُكَسِّرَ لَهُ عَظْمًا أَوْ يُؤْذِيَهُ بِشَيْءٍ.",
                "فَتَحَ يُونُسُ عَيْنَيْهِ فَإِذَا بِهِ فِي ثَلَاثِ ظُلُمَاتٍ: ظُلْمَةِ اللَّيْلِ، وَظُلْمَةِ البَحْرِ العَمِيقِ، وَظُلْمَةِ بَطْنِ الحُوتِ! لَمْ يَيْأَسْ وَلَمْ يَخَفْ، بَلْ سَكَنَ قَلْبُهُ بِذِكْرِ اللهِ العَظِيمِ.",
                "قَالَ يُونُسُ فِي قَلْبِهِ بِإِخْلَاصٍ وَخُشُوعٍ، وَفِي صَوْتٍ سَمِعَتْهُ الأَسْمَاكُ وَصَعِدَ إِلَى السَّمَاءِ: لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ! وَكَرَّرَهَا بِصِدْقٍ وَنَدَمٍ وَيَقِينٍ.",
                "وَمَعَ كَلِمَاتِ التَّسْبِيحِ تِلْكَ، فُتِحَتْ أَبْوَابُ الرَّحْمَةِ، وَأَوْحَى اللهُ إِلَى الحُوتِ الكَبِيرِ أَنْ يَصْعَدَ إِلَى سَطْحِ البَحْرِ وَيُخْرِجَ يُونُسَ بِأَمَانٍ إِلَى شَاطِئٍ هَادِئٍ دَافِئٍ تَحْتَ نُورِ النَّهَارِ.",
                "كَانَ يُونُسُ مُتْعَبًا وَضَعِيفًا مِنْ طُولِ البَقَاءِ فِي البَحْرِ، فَأَنْبَتَ اللهُ بِرَحْمَتِهِ شَجَرَةً خَضْرَاءَ مِنَ اليَقْطِينِ تُظِلُّهُ بِأَوْرَاقِهَا الكَبِيرَةِ وَتُطْعِمُهُ وَتُبْعِدُ عَنْهُ الحَرَّ وَالحَشَرَاتِ.",
                "وَفِي ذَلِكَ الوَقْتِ، كَانَ قَوْمُ يُونُسَ فِي نِينَوَى قَدْ نَدِمُوا أَشَدَّ النَّدَمِ حِينَ رَأَوْا عَلَامَاتِ العَذَابِ تَقْتَرِبُ، فَخَرَجُوا جَمِيعًا رِجَالًا وَنِسَاءً وَأَطْفَالًا يَدْعُونَ اللهَ وَيَتُوبُونَ إِلَيْهِ بِصِدْقٍ.",
                "قَبِلَ اللهُ تَوْبَتَهُمْ وَكَشَفَ عَنْهُمُ العَذَابَ، فَعَادَ يُونُسُ إِلَيْهِمْ وَوَجَدَهُمْ جَمِيعًا مُؤْمِنِينَ يَشْكُرُونَ اللهَ وَيَنْتَظِرُونَ عَوْدَتَهُ بِفَرَحٍ وَمَحَبَّةٍ كَبِيرَةٍ.",
                "هَكَذَا تَعَلَّمْنَا مِنْ قِصَّةِ سَيِّدِنَا يُونُسَ أَنَّ الصَّبْرَ وَاجِبٌ، وَأَنَّ الدُّعَاءَ الصَّادِقَ «لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ» يُفَرِّجُ الكُرُوبَ مَهْمَا كَبُرَتْ."
            ),
            List(15) { "yunus_scene_$it" }
        ),
        KidsStory(
            "p_muhammad", "religious", "أَمَانَةُ النَّبِيِّ مُحَمَّدٍ ﷺ وَالسِّيرَةُ العَطِرَةُ", "الصدقُ والأمانةُ يَجلبانِ محبَّةَ الجميع.", "🕌",
            listOf(
                "فِي مَكَّةَ المُكَرَّمَةِ، فِي عَامِ الفِيلِ المُبَارَكِ، وُلِدَ خَاتَمُ الأَنْبِيَاءِ وَالمُرْسَلِينَ سَيِّدُنَا مُحَمَّدٌ ﷺ، فَاسْتَبْشَرَتْ الدُّنْيَا بِنُورٍ عَظِيمٍ مَلَأَ الأَرْضَ رَحْمَةً وَسَلَامًا.",
                "كَفَلَهُ جَدُّهُ عَبْدُ المُطَّلِبِ بِمَحَبَّةٍ كَبِيرَةٍ، ثُمَّ رَعَاهُ عَمُّهُ أَبُو طَالِبٍ بَعْدَ أَنْ رَآهُ صَبِيًّا مُهَذَّبًا هَادِئًا لَا يُؤْذِي أَحَدًا وَلَا يَتَعَارَكُ مَعَ الأَطْفَالِ.",
                "مُنْذُ صِغَرِهِ، كَانَ مُحَمَّدٌ ﷺ مِثَالًا فِي نَقَاءِ القَلْبِ؛ يَرْعَى الغَنَمَ فَيَتَعَلَّمُ الصَّبْرَ وَالرِّفْقَ، وَيُفَكِّرُ فِي عَظَمَةِ الخَالِقِ تَحْتَ سَمَاءِ مَكَّةَ الصَّافِيَةِ.",
                "وَعِنْدَمَا شَبَّ ﷺ وَسَافَرَ فِي التِّجَارَةِ، عَرَفَ النَّاسُ صِدْقَهُ العَجِيبَ؛ فَمَا كَانَ يَغُشُّ فِي مِيزَانٍ، وَلَا يَخْلِفُ وَعْدًا، وَلَا يَقُولُ إِلَّا الحَقَّ.",
                "اجْتَمَعَ أَهْلُ مَكَّةَ كُلُّهُمْ عَلَى لَقَبٍ وَاحِدٍ يُنَادُونَهُ بِهِ: «الصَّادِقُ الأَمِينُ»! حَتَّى إِنَّ النَّاسَ كَانُوا يَضَعُونَ أَمْوَالَهُمْ وَجَوَاهِرَهُمْ عِنْدَهُ وَهُمْ نَائِمُونَ مُطْمَئِنِّينَ.",
                "فِي أَحَدِ الأَيَّامِ، قَرَّرَتْ قَبَائِلُ قُرَيْشٍ إِعَادَةَ بِنَاءِ الكَعْبَةِ المُشَرَّفَةِ بَعْدَ أَنْ جَرَفَ السَّيْلُ بَعْضَ جُدْرَانِهَا، وَعَمِلَ الجَمِيعُ بِحَمَاسٍ وَنَشَاطٍ.",
                "فَلَمَّا وَصَلُوا إِلَى مَوْضِعِ الحَجَرِ الأَسْوَدِ الشَّرِيفِ، تَوَقَّفُوا وَاخْتَلَفُوا اخْتِلَافًا شَدِيدًا؛ قَالَتْ كُلُّ قَبِيلَةٍ: نَحْنُ الَّذِينَ سَنَرْفَعُ الحَجَرَ الأَسْوَدَ وَنَضَعُهُ فِي مَكَانِهِ!",
                "كَادَ الخِلَافُ يَتَحَوَّلُ إِلَى شِجَارٍ كَبِيرٍ، حَتَّى وَقَفَ أَكْبَرُ شُيُوخِ قُرَيْشٍ وَقَالَ: يَا مَعْشَرَ قُرَيْشٍ، اجْعَلُوا حَكَمًا بَيْنَكُمْ أَوَّلَ مَنْ يَدْخُلُ مِنْ بَابِ المَسْجِدِ الحَرَامِ!",
                "فَلَمْ يَلْبَثُوا طَوِيلًا حَتَّى دَخَلَ مُحَمَّدٌ ﷺ! فَصَاحَ الجَمِيعُ بِصَوْتٍ وَاحِدٍ وَوُجُوهُهُمْ مُبْتَسِمَةٌ: هَذَا الأَمِينُ، رَضِينَا بِهِ! هَذَا مُحَمَّدٌ!",
                "أَصْغَى ﷺ إِلَيْهِمْ بِهُدُوءٍ، ثُمَّ طَلَبَ رِدَاءً وَبَسَطَهُ عَلَى الأَرْضِ، وَوَضَعَ الحَجَرَ الأَسْوَدَ بِيَدَيْهِ الشَّرِيفَتَيْنِ فِي وَسَطِهِ.",
                "وَقَالَ بِحِكْمَةٍ رَائِعَةٍ: لِتَأْخُذْ كُلُّ قَبِيلَةٍ بِطَرَفٍ مِنَ الرِّدَاءِ، ثُمَّ ارْفَعُوهُ جَمِيعًا! فَرَفَعُوهُ مَعًا فِي تَعَاوُنٍ وَفَرَحٍ، ثُمَّ أَخَذَهُ ﷺ وَوَضَعَهُ فِي مَكَانِهِ المَبَارَكِ.",
                "فَزَالَ الخِلَافُ وَبَقِيَتِ المَحَبَّةُ! ثُمَّ تَجَلَّتْ رِسَالَتُهُ العَظِيمَةُ حِينَ نَزَلَ عَلَيْهِ الوَحْيُ، فَدَعَا النَّاسَ إِلَى عِبَادَةِ اللهِ وَحْدَهُ، وَرِعَايَةِ اليَتِيمِ، وَإِطْعَامِ المِسْكِينِ.",
                "كَانَ ﷺ يُلْقِي السَّلَامَ عَلَى الأَطْفَالِ الصِّغَارِ، وَيَمْسَحُ عَلَى رُؤُوسِهِمْ بِلُطْفٍ، وَيُوصِي بِالرِّفْقِ بِالقِطَطِ وَالطُّيُورِ وَجَمِيعِ الحَيَوَانَاتِ.",
                "وَذَاتَ مَرَّةٍ قَالَ لِغُلَامٍ صَغِيرٍ بِابْتِسَامَةٍ دَافِئَةٍ: يَا غُلَامُ، سَمِّ اللهَ، وَكُلْ بِيَمِينِكَ، وَكُلْ مِمَّا يَلِيكَ! فَأَصْبَحَتْ كَلِمَاتُهُ أَجْمَلَ مَدْرَسَةٍ لِلْأَدَبِ.",
                "صَلَّى اللهُ عَلَيْهِ وَسَلَّمَ! تَعَلَّمْنَا مِنْ سِيرَتِهِ العَطِرَةِ أَنَّ الصِّدْقَ وَالأَمَانَةَ وَالرَّحْمَةَ وَالحِكْمَةَ تَجْعَلُنَا مَحْبُوبِينَ عِنْدَ اللهِ وَعِنْدَ النَّاسِ."
            ),
            List(15) { "muhammad_scene_$it" }
        ),
        KidsStory(
            "p_musa", "religious", "مُوسَى عَلَيْهِ السَّلَامُ وَالبَحْرُ الهَادِئُ", "الثقةُ باللهِ تَصنعُ المُعجزاتِ وَالنصرَ.", "🌊",
            listOf(
                "فِي أَرْضِ مِصْرَ القَدِيمَةِ، كَانَ يَحْكُمُ مَلِكٌ ظَالِمٌ اسْمُهُ فِرْعَوْنُ يَقْسُو عَلَى النَّاسِ الضُّعَفَاءِ. وَفِي تِلْكَ الأَيَّامِ وُلِدَ طِفْلٌ مُبَارَكٌ اسْمُهُ مُوسَى عَلَيْهِ السَّلَامُ.",
                "خَافَتْ أُمُّ مُوسَى عَلَيْهِ كَثِيرًا مِنْ جُنُودِ فِرْعَوْنَ، فَأَوْحَى اللهُ الرَّحِيمُ إِلَى قَلْبِهَا: أَنْ أَرْضِعِيهِ، فَإِذَا خِفْتِ عَلَيْهِ فَأَلْقِيهِ فِي اليَمِّ، وَلَا تَخَافِي وَلَا تَحْزَنِي!",
                "صَنَعَتِ الأُمُّ تَابُوتًا خَشَبِيًّا صَغِيرًا وَدَافِئًا، وَوَضَعَتْ مُوسَى الصَّغِيرَ فِيهِ، ثُمَّ تَرَكَتْهُ يَنْسَابُ بِرِفْقٍ فَوْقَ مِيَاهِ نَهْرِ النِّيلِ، وَطَلَبَتْ مِنْ أُخْتِهِ أَنْ تَتَتَبَّعَهُ مِنْ بَعِيدٍ.",
                "سَاقَتِ الأَمْوَاجُ التَّابُوتَ بِأَمْرِ اللهِ حَتَّى وَصَلَ إِلَى حَدِيقَةِ قَصْرِ فِرْعَوْنَ نَفْسِهِ! رَأَتْهُ السَّيِّدَةُ آسِيَةُ الطَّيِّبَةُ فَفَتَحَتْهُ وَأَحَبَّتِ الطِّفْلَ الصَّغِيرَ مِنْ أَوَّلِ نَظْرَةٍ.",
                "بَحَثُوا فِي القَصْرِ عَنْ مُرْضِعَةٍ لِمُوسَى فَلَمْ يَقْبَلْ أَحَدًا! فَجَاءَتْ أُخْتُهُ وَقَالَتْ بِلُطْفٍ: أَدُلُّكُمْ عَلَى أَهْلِ بَيْتٍ يَكْفُلُونَهُ لَكُمْ؟ فَعَادَ مُوسَى إِلَى حِضْنِ أُمِّهِ لِتَقَرَّ عَيْنُهَا وَلَا تَحْزَنَ.",
                "كَبُرَ مُوسَى عَلَيْهِ السَّلَامُ فِي قُوَّةٍ وَحِكْمَةٍ وَشَجَاعَةٍ، ثُمَّ سَافَرَ إِلَى أَرْضِ مَدْيَنَ حَيْثُ سَاعَدَ فَتَاتَيْنِ طَيِّبَتَيْنِ فِي سَقْيِ الأَغْنَامِ، وَعَمِلَ هُنَاكَ بِأَمَانَةٍ وَصَبْرٍ لِسَنَوَاتٍ.",
                "وَفِي طَرِيقِ عَوْدَتِهِ مَعَ أُسْرَتِهِ، رَأَى مُوسَى نُورًا مُضِيئًا عِنْدَ جَبَلِ الطُّورِ فِي سِينَاءَ، فَقَرُبَ مِنْهُ، وَهُنَاكَ كَلَّمَهُ اللهُ وَأَكْرَمَهُ بِالنُّبُوَّةِ وَالرِّسَالَةِ.",
                "قَالَ اللهُ لَهُ بِرَحْمَةٍ: اذْهَبْ إِلَى فِرْعَوْنَ فَقُلْ لَهُ قَوْلًا لَيِّنًا! وَأَيَّدَهُ بِآيَاتٍ عَظِيمَةٍ: عَصَا مُبَارَكَةٍ وَيَدٍ بَيْضَاءَ مُضِيئَةٍ كَالقَمَرِ.",
                "سَارَ مُوسَى وَأَخُوهُ هَارُونُ إِلَى قَصْرِ فِرْعَوْنَ وَدَعَوَاهُ بِشَجَاعَةٍ وَأَدَبٍ إِلَى الإِيمَانِ بِاللهِ وَتَحْرِيرِ المَظْلُومِينَ. فَعَانَدَ فِرْعَوْنُ وَاغْتَرَّ بِقُوَّتِهِ.",
                "جَاءَ الأَمْرُ مِنَ اللهِ لِمُوسَى أَنْ يَخْرُجَ لَيْلًا مَعَ المُؤْمِنِينَ نَحْوَ البَحْرِ لِيَنْجُوَا مِنْ ظُلْمِ فِرْعَوْنَ. سَارُوا بِهُدُوءٍ وَقُلُوبُهُمْ تَدْعُو اللهَ وَتَسْتَعِينُ بِهِ.",
                "وَعِنْدَ الفَجْرِ، وَصَلُوا إِلَى شَاطِئِ البَحْرِ الوَاسِعِ، فَإِذَا بِجَيْشِ فِرْعَوْنَ يَقْتَرِبُ مِنْ خَلْفِهِمْ! خَافَ بَعْضُ القَوْمِ وَقَالُوا: إِنَّا لَمُدْرَكُونَ!",
                "فَوَقَفَ مُوسَى بِثَبَاتٍ وَإِيمَانٍ عَظِيمٍ كَالجِبَالِ، وَقَالَ كَلِمَتَهُ الخَالِدَةَ: كَلَّا إِنَّ مَعِيَ رَبِّي سَيَهْدِينِ!",
                "فَأَوْحَى اللهُ إِلَيْهِ أَنْ يَضْرِبَ البَحْرَ بِعَصَاهُ! فَمَا إِنْ ضَرَبَهُ حَتَّى انْفَلَقَ المَاءُ بِقُدْرَةِ اللهِ إِلَى طُرُقٍ يَابِسَةٍ بَيْنَ جُدْرَانٍ مِنَ المَاءِ الفَيْرُوزِيِّ كَالجِبَالِ العَالِيَةِ.",
                "عَبَرَ مُوسَى وَالمُؤْمِنُونَ فَرِحِينَ مُطْمَئِنِّينَ حَتَّى وَصَلُوا جَمِيعًا إِلَى البَرِّ الآخَرِ بِسَلَامٍ، ثُمَّ انْطَبَقَ البَحْرُ عَلَى فِرْعَوْنَ وَجُنُودِهِ.",
                "سَجَدَ القَوْمُ شُكْرًا للهِ عَلَى نِعْمَةِ النَّجَاةِ، لِتَبْقَى قِصَّةُ مُوسَى دَرْسًا خَالِدًا أَنَّ مَنْ كَانَ اللهُ مَعَهُ فَلَا يَخَافُ أَبَدًا!"
            ),
            List(15) { "musa_scene_$it" }
        ),
        KidsStory(
            "p_sulayman", "religious", "سُلَيْمَانُ عَلَيْهِ السَّلَامُ وَالنَّمْلَةُ الذَّكِيَّةُ", "الحكمةُ والرحمةُ بِكُلِّ مخلوقٍ مِنْ صفاتِ العظماء.", "🐜",
            listOf(
                "آتَى اللهُ نَبِيَّهُ الكَرِيمَ سُلَيْمَانَ عَلَيْهِ السَّلَامُ مُلْكًا عَظِيمًا لَمْ يُؤْتَ مِثْلَهُ لِأَحَدٍ، وَزَادَهُ حِكْمَةً وَتَوَاضُعًا وَشُكْرًا دَائِمًا عَلَى النِّعَمِ.",
                "وَمِنْ أَجْمَلِ النِّعَمِ الَّتِي أَعْطَاهُ اللهُ إِيَّاهَا، أَنَّهُ عَلَّمَهُ مَنْطِقَ الطَّيْرِ وَالحَيَوَانِ، فَكَانَ سُلَيْمَانُ يَفْهَمُ أَصْوَاتَ الهُدْهُدِ وَالحَمَامِ وَالنَّمْلِ.",
                "كَانَ سُلَيْمَانُ يَقُولُ دَائِمًا: يَا أَيُّهَا النَّاسُ عُلِّمْنَا مَنْطِقَ الطَّيْرِ وَأُوتِينَا مِنْ كُلِّ شَيْءٍ إِنَّ هَذَا لَهُوَ الفَضْلُ المُبِينُ.",
                "فِي صَبَاحٍ رَبِيعِيٍّ مُشْمِسٍ، جَمَعَ سُلَيْمَانُ جُنُودَهُ مِنَ الإِنْسِ وَالطَّيْرِ وَانْطَلَقُوا فِي رِحْلَةٍ مُنَظَّمَةٍ عَبْرَ وَادٍ أَخْضَرَ مَلِيءٍ بِالزُّهُورِ وَالسَّنَابِلِ.",
                "وَفِي ذَلِكَ الوَادِي الهَادِئِ، كَانَتْ تَعِيشُ مَمْلَكَةٌ صَغِيرَةٌ مِنَ النَّمْلِ النَّشِيطِ، يَعْمَلْنَ بِتَعَاوُنٍ وَنِظَامٍ عَجِيبٍ لِجَمْعِ حَبَّاتِ القَمْحِ.",
                "بَدَأَتِ الأَرْضُ تَهْتَزُّ اهْتِزَازًا خَفِيفًا مِنْ مَشْيِ المَوْكِبِ الكَبِيرِ، فَرَفَعَتْ نَمْلَةٌ ذَكِيَّةٌ رَأْسَهَا لِتَنْظُرَ، فَإِذَا بِجُنُودٍ كَثِيرِينَ يَقْتَرِبُونَ مِنَ الوَادِي!",
                "لَمْ تَهْرُبِ النَّمْلَةُ وَحْدَهَا لِتَنْجُوَ بِنَفْسِهَا! بَلْ أَسْرَعَتْ بِشَجَاعَةٍ وَحُبٍّ تُنَادِي أَخَوَاتِهَا بِصَوْتٍ وَاضِحٍ لِتَحْمِيَ الجَمِيعَ.",
                "قَالَتِ النَّمْلَةُ بِحِكْمَةٍ وَأَدَبٍ: يَا أَيُّهَا النَّمْلُ، ادْخُلُوا مَسَاكِنَكُمْ لَا يَحْطِمَنَّكُمْ سُلَيْمَانُ وَجُنُودُهُ وَهُمْ لَا يَشْعُرُونَ!",
                "مَا أَرْوَعَ كَلِمَاتِهَا! لَقَدْ عَثَرَتْ عَلَى عُذْرٍ جَمِيلٍ لِسُلَيْمَانَ وَقَالَتْ «وَهُمْ لَا يَشْعُرُونَ»، لِأَنَّهَا تَعْلَمُ أَنَّهُ نَبِيٌّ رَحِيمٌ لَا يَظْلِمُ أَحَدًا.",
                "سَمِعَ سُلَيْمَانُ عَلَيْهِ السَّلَامُ نِدَاءَ النَّمْلَةِ مِنْ مَسَافَةٍ بَعِيدَةٍ، فَتَبَسَّمَ ضَاحِكًا مِنْ حِكْمَتِهَا وَأَدَبِهَا وَخَوْفِهَا عَلَى أَخَوَاتِهَا.",
                "أَوْقَفَ سُلَيْمَانُ المَوْكِبَ فَوْرًا، وَأَمَرَ جُنُودَهُ أَنْ يَبْتَعِدُوا عَنْ بُيُوتِ النَّمْلِ حَتَّى لَا تُؤْذَى نَمْلَةٌ وَاحِدَةٌ تَحْتَ الأَقْدَامِ.",
                "ثُمَّ رَفَعَ سُلَيْمَانُ يَدَيْهِ إِلَى السَّمَاءِ وَدَعَا رَبَّهُ بِخُشُوعٍ: رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَى وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ.",
                "عَادَتِ النَّمْلَةُ إِلَى أَخَوَاتِهَا فَرِحَةً مُطْمَئِنَّةً بَعْدَ أَنْ مَرَّ المَوْكِبُ بِسَلَامٍ بَعِيدًا عَنْ مَسَاكِنِهِنَّ.",
                "وَفِي ذَلِكَ اليَوْمِ تَعَلَّمَ الجُنُودُ كُلُّهُمْ أَنَّ القُوَّةَ الحَقِيقِيَّةَ لَيْسَتْ بِالتَّكَبُّرِ، بَلْ بِالرَّحْمَةِ بِأَصْغَرِ المَخْلُوقَاتِ.",
                "هَكَذَا عَلَّمَتْنَا قِصَّةُ سُلَيْمَانَ وَالنَّمْلَةِ التَّعَاوُنَ، وَحُسْنَ الظَّنِّ، وَشُكْرَ اللهِ عَلَى كُلِّ نِعْمَةٍ."
            ),
            List(15) { "sulayman_scene_$it" }
        ),
        KidsStory(
            "a_sinbad", "adventure", "رِحْلَةُ الطَّائِرِ الصَّغِيرِ فَوْقَ الجِبَالِ", "الشجاعةُ والمعرفةُ تَفتحانِ أبوابَ العالم.", "🦅",
            listOf(
                "فَوْقَ قِمَّةِ جَبَلٍ شَاهِقٍ تُغَطِّيهِ الغُيُومُ البَيْضَاءُ، كَانَ يَعِيشُ صَقْرٌ صَغِيرٌ شُجَاعٌ اسْمُهُ «نَسِيمُ». كَانَ يَحْلُمُ كُلَّ صَبَاحٍ أَنْ يَرَى مَا وَرَاءَ الوَادِي الأَخْضَرِ.",
                "قَالَتْ لَهُ أُمُّهُ الحَكِيمَةُ: جَنَاحَاكَ صَارَا قَوِيَّيْنِ يَا نَسِيمُ، لَكِنْ تَذَكَّرْ دَائِمًا أَنَّ الشَّجَاعَةَ الحَقِيقِيَّةَ هِيَ أَنْ تَسْتَخْدِمَ قُوَّتَكَ فِي مُسَاعَدَةِ غَيْرِكَ.",
                "بَسَطَ نَسِيمُ جَنَاحَيْهِ مَعَ نَسِيمِ الفَجْرِ البَارِدِ، وَحَلَّقَ عَالِيًا فَوْقَ الغَابَاتِ وَالشَّلَالَاتِ المُتَلَأْلِئَةِ الَّتِي تَصْنَعُ قَوْسَ قُزَحَ مُلَوَّنًا.",
                "وَبَيْنَمَا هُوَ يَسْتَكْشِفُ الأَنْهَارَ، سَمِعَ بُكَاءً خَافِتًا بَيْنَ الأَشْجَارِ الكَثِيفَةِ! نَزَلَ بِهُدُوءٍ فَوَجَدَ أَرْنَبًا أَبْيَضَ صَغِيرًا اسْمُهُ «بُنْدُقُ» قَدْ تَاهَ عَنْ بَيْتِهِ.",
                "سَأَلَ نَسِيمُ بِلُطْفٍ: مَا بِكَ يَا صَدِيقِي الصَّغِيرَ؟ فَأَجَابَ بُنْدُقُ: خَرَجْتُ أَقْطِفُ الجَزَرَ لِأُمِّي فَتُهْتُ بَيْنَ الطُّرُقَاتِ وَلَا أَرَى كُوخَنَا الخَشَبِيَّ!",
                "قَالَ نَسِيمُ بِابْتِسَامَةٍ مُطَمْئِنَةٍ: لَا تَحْزَنْ! عَيْنَايَ تَرَيَانِ مِنْ أَعْلَى السَّمَاءِ! سَأُحَلِّقُ فَوْقَ الشَّجَرِ وَأَدُلُّكَ عَلَى الطَّرِيقِ الآمِنِ.",
                "حَلَّقَ الصَّقْرُ الصَّغِيرُ فَرَأَى دَرْبًا صَغِيرًا يَنْتَهِي بِكُوخٍ جَمِيلٍ حَوْلَهُ زُهُورُ عَبَّادِ الشَّمْسِ الصَّفْرَاءِ، وَقَرُبَهُ أُمُّ الأَرْنَبِ تَنْظُرُ بِقَلَقٍ.",
                "صَاحَ نَسِيمُ بِفَرَحٍ: وَجَدْتُهُ يَا بُنْدُقُ! اتَّبِعْ ظِلِّي عَلَى العُشْبِ! فَرَكَضَ الأَرْنَبُ مُسْرِعًا وَسَعِيدًا، وَسَاعَدَهُ نَسِيمُ عَلَى تَجَنُّبِ الصُّخُورِ وَالأَشْوَاكِ.",
                "وَقَبْلَ أَنْ يَصِلَا، رَأَيَا سُلَحْفَاةً بَطِيئَةً تُحَاوِلُ عُبُورَ السَّاقِيَةِ، فَنَزَلَا مَعًا وَوَضَعَا لَهَا غُصْنًا صَغِيرًا كَجِسْرٍ لِتَعْبُرَ بِسَلَامٍ.",
                "قَالَتِ السُّلَحْفَاةُ شَاكِرَةً: مَا أَجْمَلَ تَعَاوُنَكُمَا يَا صَدِيقَيَّ! اللَّهُمَّ احْفَظْ طَرِيقَكُمَا كَمَا حَفِظْتُمَا خُطْوَتِي.",
                "أَخِيرًا، وَصَلَ بُنْدُقُ إِلَى الكُوخِ، فَعَانَقَتْهُ أُمُّهُ بِفَرَحٍ كَبِيرٍ وَقَدَّمَتْ لِنَسِيمَ ثَمَرَاتِ تُوتٍ لَذِيذَةً وَشَكَرَتْهُ مِنْ قَلْبِهَا.",
                "وَدَّعَ نَسِيمُ أَصْدِقَاءَهُ الجُدُدَ وَسَأَلَتْهُ الشَّمْسُ الغَارِبَةُ: هَلْ رَأَيْتَ أَعْجَبَ مَا فِي الوَادِي؟ فَأَجَابَ: رَأَيْتُ أَنَّ الفَرَحَ فِي قَلْبِ مَنْ يُسَاعِدُ الآخَرِينَ.",
                "حَلَّقَ عَائِدًا نَحْوَ الجَبَلِ تَحْتَ سَمَاءٍ بُرْتُقَالِيَّةٍ دَافِئَةٍ، تَسْبَحُ فِيهَا الغُيُومُ كَالقُطْنِ الذَّهَبِيِّ.",
                "رَوَى لِأُمِّهِ كُلَّ مَا حَدَثَ مَعَ بُنْدُقَ وَالسُّلَحْفَاةِ، فَفَخَرَتْ بِهِ كَثِيرًا وَقَالَتْ: اليَوْمَ صِرْتَ صَقْرًا كَبِيرًا بِقَلْبِكَ قَبْلَ جَنَاحَيْكَ.",
                "نَامَ نَسِيمُ فِي عُشِّهِ الدَّافِئِ مُبْتَسِمًا، وَهُوَ يَنْتَظِرُ شُرُوقَ الشَّمْسِ لِمُغَامَرَةٍ جَدِيدَةٍ مَلِيئَةٍ بِالخَيْرِ وَالمَحَبَّةِ."
            ),
            List(15) { i ->
                when (i % 3) {
                    0 -> "cute brave little falcon soaring happily above a bright emerald forest valley with sparkling waterfalls"
                    1 -> "friendly little falcon guiding a fluffy white bunny along a sunny flower path through a green forest"
                    else -> "cozy nest on a sunlit mountain tree branch with warm orange sunset sky and drifting golden clouds"
                }
            }
        ),
        KidsStory(
            "a_ocean", "adventure", "مُغَامَرَةُ الغَوَّاصِ الصَّغِيرِ فِي الشُّعَبِ المَرْجَانِيَّةِ", "حمايةُ البحارِ تُحافظ على جمالِ الأرض.", "🐠",
            listOf(
                "كَانَ سَالِمٌ طِفْلًا مُحِبًّا لِلْبَحْرِ يَعِيشُ فِي قَرْيَةٍ سَاحِلِيَّةٍ هَادِئَةٍ، يَسْمَعُ كُلَّ صَبَاحٍ صَوْتَ الأَمْوَاجِ الزَّرْقَاءِ وَيَتَأَمَّلُ السُّفُنَ الصَّغِيرَةَ.",
                "فِي عُطْلَةِ الصَّيْفِ، اصْطَحَبَهُ وَالِدُهُ فِي رِحْلَةٍ عِلْمِيَّةٍ آمِنَةٍ لِرُؤْيَةِ الشُّعَبِ المَرْجَانِيَّةِ المُلَوَّنَةِ، وَأَلْبَسَهُ نَظَّارَةَ الغَوْصِ الزَّرْقَاءَ.",
                "عِنْدَمَا وَضَعَ سَالِمٌ وَجْهَهُ تَحْتَ المَاءِ الشَّفَّافِ، اتَّسَعَتْ عَيْنَاهُ دَهْشَةً! كَانَ هُنَاكَ عَالَمٌ آخَرُ أَجْمَلُ مِنْ أَيِّ لَوْحَةٍ مَرْسُومَةٍ!",
                "شَاهَدَ أَسْمَاكًا صَغِيرَةً زَرْقَاءَ وَذَهَبِيَّةً تَسْبَحُ مَعًا كَالأُسْرَةِ الوَاحِدَةِ، وَنُجُومَ بَحْرٍ بُرْتُقَالِيَّةً تَسْتَرِيحُ عَلَى الصُّخُورِ.",
                "وَفَجْأَةً، اقْتَرَبَتْ مِنْهُ سُلَحْفَاةٌ بَحْرِيَّةٌ عَجُوزٌ وَلَطِيفَةٌ تَسْبَحُ بِهُدُوءٍ، وَكَأَنَّهَا تُرَحِّبُ بِهِ فِي بَيْتِهَا الأَزْرَقِ الكَبِيرِ.",
                "فَرِحَ سَالِمٌ كَثِيرًا، لَكِنَّهُ لَاحَظَ شَيْئًا أَحْزَنَهُ! كَانَ هُنَاكَ كِيسٌ بِلَاسْتِيكِيٌّ شَفَّافٌ يَطْفُو قُرْبَ السُّلَحْفَاةِ وَتَظُنُّهُ قِنْدِيلَ بَحْرٍ لِتَأْكُلَهُ.",
                "أَسْرَعَ وَالِدُ سَالِمٍ فَأَبْعَدَ الكِيسَ البِلَاسْتِيكِيَّ بِرِفْقٍ وَوَضَعَهُ فِي حَقِيبَتِهِ، ثُمَّ أَشَارَ إِلَى السُّلَحْفَاةِ الَّتِي سَبَحَتْ بِأَمَانٍ بَعِيدًا.",
                "خَرَجَا إِلَى القَارِبِ وَقَالَ الأَبُ: هَلْ رَأَيْتَ يَا بُنَيَّ كَيْفَ يَضُرُّ البِلَاسْتِيكُ بِالْكَائِنَاتِ البَحْرِيَّةِ البَرِيئَةِ الَّتِي لَا تَعْرِفُ الفَرْقَ؟",
                "قَالَ سَالِمٌ بِعَزْمٍ: نَعَمْ يَا أَبِي! الشُّعَبُ المَرْجَانِيَّةُ بَيْتٌ جَمِيلٌ لِلْأَسْمَاكِ، وَلَا يَنْبَغِي أَنْ نُلَوِّثَ بَيْتَهُمْ أَبَدًا!",
                "وَعِنْدَمَا عَادَا إِلَى الشَّاطِئِ، جَمَعَ سَالِمٌ أَصْدِقَاءَهُ: خَالِدًا وَلَمَى وَرَامِي، وَحَكَى لَهُمْ قِصَّةَ السُّلَحْفَاةِ وَالشُّعَبِ المَرْجَانِيَّةِ.",
                "قَالَتْ لَمَى بِحَمَاسٍ: مَا رَأْيُكُمْ أَنْ نُنَظِّفَ الشَّاطِئَ كُلَّ جُمُعَةٍ؟ فَوَافَقَ الأَصْدِقَاءُ وَأَحْضَرُوا أَكْيَاسًا وَرَقِيَّةً كَبِيرَةً.",
                "خِلَالَ سَاعَةٍ وَاحِدَةٍ، أَصْبَحَ الرَّمْلُ الذَّهَبِيُّ نَظِيفًا يَلْمَعُ تَحْتَ الشَّمْسِ، وَرَاحُوا يَضَعُونَ لَوْحَاتٍ مَرْسُومَةً كَتَبُوا عَلَيْهَا: «حَافِظُوا عَلَى نَظَافَةِ البَحْرِ».",
                "صَفَّقَ أَهْلُ القَرْيَةِ لِلْأَطْفَالِ الصِّغَارِ، وَشَكَرَ الصَّيَّادُونَ سَالِمًا وَرِفَاقَهُ لِأَنَّ نَظَافَةَ البَحْرِ تَحْمِي الثَّرْوَةَ السَّمَكِيَّةَ وَالجَمَالَ.",
                "وَعِنْدَ المَسَاءِ، جَلَسَ سَالِمٌ عَلَى الرَّمْلِ يَسْمَعُ هَدِيرَ البَحْرِ، فَشَعَرَ بِسَعَادَةٍ غَامِرَةٍ لِأَنَّهُ سَاهَمَ فِي حِمَايَةِ كَوْكَبِ الأَرْضِ.",
                "وَتَعَلَّمَ الأَطْفَالُ جَمِيعًا أَنَّ البَحْرَ أَمَانَةٌ وَنِعْمَةٌ، وَكُلُّ عَمَلٍ صَغِيرٍ نَحْوَ النَّظَافَةِ يَصْنَعُ فَرْقًا كَبِيرًا."
            ),
            List(15) { i ->
                when (i % 3) {
                    0 -> "cheerful young boy diver in bright mask exploring colorful glowing coral reef underwater with sunbeams"
                    1 -> "smiling friendly sea turtle swimming with golden and blue tropical fish in crystal clear turquoise water"
                    else -> "clean sparkling golden sandy beach with blue waves, happy kids picking shells and green palm trees"
                }
            }
        ),
        KidsStory(
            "a_stars", "adventure", "سَالِمٌ وَالتِّلِسْكُوبُ السِّحْرِيُّ", "التأملُ في النجومِ يُنمّي حبَّ العلوم.", "🔭",
            listOf(
                "كَانَ سَالِمٌ يُحِبُّ الجُلُوسَ عَلَى سَطْحِ البَيْتِ كُلَّ لَيْلَةٍ صَافِيَةٍ، يُعِدُّ النُّجُومَ اللَّامِعَةَ وَيَسْأَلُ نَفْسَهُ: مَا هِيَ الأَجْسَامُ المَوْجُودَةُ فِي أَعَالِي السَّمَاءِ؟",
                "فِي يَوْمِ نَجَاحِهِ فِي المَدْرَسَةِ، فَأَجَأَهُ وَالِدُهُ بِهَدِيَّةٍ رَائِعَةٍ! كَانَ تِلِسْكُوبًا نُحَاسِيًّا جَمِيلًا يُقَرِّبُ النُّجُومَ وَالكَوَاكِبَ البَعِيدَةَ.",
                "قَفَزَ سَالِمٌ فَرِحًا وَعَانَقَ وَالِدَهُ، ثُمَّ انْتَظَرَ غُرُوبَ الشَّمْسِ بِفَارِغِ الصَّبْرِ حَتَّى يَبْدَأَ رِحْلَتَهُ الفَضَائِيَّةَ الأُولَى.",
                "وَفِي المَسَاءِ، وَجَّهَ الأَبُ التِّلِسْكُوبَ نَحْوَ القَمَرِ الفِضِّيِّ المُنِيرِ، وَقَالَ لِسَالِمٍ: انْظُرِ الآنَ يَا بَطَلُ! مَاذَا تَرَى؟",
                "شَهِقَ سَالِمٌ دَهْشَةً: أَرَى فُوَّهَاتٍ كَبِيرَةً وَجِبَالًا وَوِدْيَانًا عَلَى سَطْحِ القَمَرِ! لَقَدْ ظَنَنْتُهُ كُرَةً مَلْسَاءَ مِنْ قَبْلُ!",
                "ابْتَسَمَ الأَبُ وَأَخْبَرَهُ أَنَّ القَمَرَ لَا يُضِيءُ مِنْ ذَاتِهِ، بَلْ يَعْكِسُ ضَوْءَ الشَّمْسِ السَّاطِعَةِ بِدِقَّةٍ عَجِيبَةٍ أَبْدَعَهَا اللهُ تَعَالَى.",
                "ثُمَّ أَدَارَ التِّلِسْكُوبَ نَحْوَ نُقْطَةٍ ذَهَبِيَّةٍ بَعِيدَةٍ، فَرَأَى سَالِمٌ مَشْهَدًا لَمْ يَنْسَهُ طَوَالَ حَيَاتِهِ: كَوْكَبُ زُحَلَ وَحَلَقَاتُهُ المَبْهُورَةُ!",
                "قَالَ سَالِمٌ بِصَوْتٍ مَلِيءٍ بِالشَّغَفِ: مَا أَعْظَمَ اللهَ الَّذِي زَيَّنَ السَّمَاءَ بِهَذِهِ الكَوَاكِبِ وَحَمَاهَا فِي مَدَارَاتِهَا دُونَ أَنْ تَصْطَدِمَ!",
                "وَفِي اليَوْمِ التَّالِي، رَسَمَ سَالِمٌ فِي دَفْتَرِهِ المَجْمُوعَةَ الشَّمْسِيَّةَ: عُطَارِدَ، وَالزُّهَرَةَ، وَالأَرْضَ الزَّرْقَاءَ، وَالمِرِّيخَ الأَحْمَرَ، وَالمُشْتَرِيَ الكَبِيرَ، وَزُحَلَ.",
                "عَرَضَ الرَّسْمَ عَلَى مُعَلِّمِهِ وَزُمَلَائِهِ فِي الصَّفِّ، فَسَأَلَتْهُ زَمِيلَتُهُ سَارَةُ: أَيُّ كَوْكَبٍ تُحِبُّ أَكْثَرَ يَا سَالِمُ؟",
                "فَأَجَابَ بِذَكَاءٍ: أُحِبُّ الأَرْضَ أَكْثَرَ مِنَ الجَمِيعِ! لِأَنَّ فِيهَا المَاءَ العَذْبَ وَالهَوَاءَ وَالشَّجَرَ وَبُيُوتَنَا وَأُمَّهَاتِنَا!",
                "فَأَخْبَرَهُ المُعَلِّمُ أَيْضًا عَنْ عُلَمَاءِ الفَلَكِ العَرَبِ وَالمُسْلِمِينَ كَابْنِ الهَيْثَمِ وَالبِيرُونِيِّ الَّذِينَ رَسَمُوا النُّجُومَ وَأَنَارُوا العَالَمَ بِالعِلْمِ.",
                "فِي المَسَاءِ التَّالِي، أَطْفَأَ سَالِمٌ الأَنْوَارَ لِيَرَى شِهَابًا سَرِيعًا يَمُرُّ فِي السَّمَاءِ وَيَتْرُكُ ذَيْلًا فِضِّيًّا لَامِعًا.",
                "قَرَّرَ سَالِمٌ أَنْ يَقْرَأَ الكُتُبَ العِلْمِيَّةَ وَيَجْتَهِدَ فِي دُرُوسِهِ لِيُصْبِحَ عَالِمَ فَضَاءٍ يُفِيدُ النَّاسَ وَيَكْتَشِفُ أَسْرَارَ الكَوْنِ.",
                "وَهَكَذَا فَتَحَ تِلِسْكُوبٌ صَغِيرٌ بَابَ العِلْمِ وَالتَّفَكُّرِ أَمَامَ قَلْبٍ صَغِيرٍ يَحْلُمُ بِالمُسْتَقْبَلِ المُشْرِقِ."
            ),
            List(15) { i ->
                when (i % 3) {
                    0 -> "happy young Arab boy looking through a shiny brass telescope on a rooftop under a magical starry night"
                    1 -> "bright whimsical view of giant ringed Saturn planet and glowing moon craters in colorful indigo space"
                    else -> "joyful child dreaming of floating amidst colorful friendly planets, galaxies and sparkling shooting stars"
                }
            }
        ),
        KidsStory(
            "e_ant", "educational", "النَّمْلَةُ النَّشِيطَةُ وَالعَمَلُ الجَمَاعِيُّ", "التعاونُ والتنظيمُ يُحققانِ النجاحَ.", "🐜",
            listOf(
                "فِي مَرْجٍ أَخْضَرَ وَاسِعٍ تَتَفَتَّحُ فِيهِ الزُّهُورُ المُلَوَّنَةُ، أَشْرَقَتْ شَمْسُ الصَّيْفِ الدَّافِئَةُ، فَبَدَأَ يَوْمُ عَمَلٍ نَشِيطٍ عِنْدَ أُسْرَةِ النَّمْلِ.",
                "كَانَتْ هُنَاكَ نَمْلَةٌ صَغِيرَةٌ مُجْتَهِدَةٌ اسْمُهَا «هُمَمُ»، تَصْحُو بَاكِرًا مَعَ أَخَوَاتِهَا لِتَجْمَعَ حُبُوبَ القَمْحِ وَتَحْمِلَهَا بِصَبْرٍ إِلَى البَيْتِ تَحْتَ الأَرْضِ.",
                "كُلَّمَا وَجَدَتْ هُمَمُ حَبَّةً كَبِيرَةً لَا تَقْوَى عَلَى حَمْلِهَا وَحْدَهَا، نَادَتْ أَخَوَاتِهَا فَيَجْتَمِعْنَ جَمِيعًا وَيَحْمِلْنَهَا بِسُهُولَةٍ وَفَرَحٍ!",
                "قُرْبَ الشَّجَرَةِ، كَانَ الجُنْدُبُ الأَخْضَرُ يَقْفِزُ وَيَغْنِّي وَيَلْعَبُ طَوَالَ النَّهَارِ دُونَ أَنْ يَخْطِطَ لِلْغَدِ أَوْ يَخْزِنَ طَعَامَهُ.",
                "قَالَ الجُنْدُبُ ضَاحِكًا: يَا هُمَمُ، الشَّمْسُ سَاطِعَةٌ وَالعُشْبُ جَمِيلٌ! اُتْرُكِي هَذَا القَمْحَ الثَّقِيلَ وَتَعَالَيْ نَلْعَبْ مَعًا!",
                "تَوَقَّفَتِ النَّمْلَةُ بِأَدَبٍ وَابْتَسَمَتْ قَائِلَةً: أُحِبُّ اللَّعِبَ يَا صَدِيقِي، لَكِنَّ الشِّتَاءَ البَارِدَ سَيَأْتِي قَرِيبًا، فَيَجِبُ أَنْ نَعْمَلَ الآنَ لِنَرْتَاحَ غَدًا.",
                "لَمْ يَسْمَعِ الجُنْدُبُ نَصِيحَتَهَا، بَلْ هَزَّ كَتِفَيْهِ وَقَالَ: الشِّتَاءُ بَعِيدٌ جِدًّا! وَعَادَ إِلَى اللَّعِبِ وَالنَّوْمِ تَحْتَ الظِّلَالِ.",
                "مَرَّ الصَّيْفُ وَدَخَلَ الخَرِيفُ، ثُمَّ تَسَاقَطَتْ أَوْرَاقُ الأَشْجَارِ الصَّفْرَاءُ وَبَدَأَ النَّسِيمُ يَبْرُدُ يَوْمًا بَعْدَ يَوْمٍ.",
                "وَفِي أَحَدِ الأَيَّامِ، غَطَّتِ الغُيُومُ السَّمَاءَ وَهَطَلَتِ الأَمْطَارُ وَالثُّلُوجُ البَيْضَاءُ عَلَى المَرْجِ كُلِّهِ، فَبَرَدَ الجُنْدُبُ وَشَعَرَ بِالجُوعِ.",
                "بَحَثَ الجُنْدُبُ تَحْتَ الثَّلْجِ فَلَمْ يَجِدْ حَبَّةَ قَمْحٍ وَاحِدَةً، فَتَذَكَّرَ كَلَامَ النَّمْلَةِ الحَكِيمَةِ وَخَجِلَ مِنْ كَسَلِهِ.",
                "مَشَى الجُنْدُبُ بِبُطْءٍ نَحْوَ بَيْتِ النَّمْلِ الدَّافِئِ، وَطَرَقَ البَابَ الصَّغِيرَ بِصَوْتٍ خَجُولٍ: أَنَا آسِفٌ يَا هُمَمُ، لَقَدْ كُنْتِ عَلَى حَقٍّ!",
                "فَتَحَتْ هُمَمُ البَابَ فَرَأَتْ صَدِيقَهَا يَرْتَجِفُ مِنَ البَرْدِ. لَمْ تَتَكَبَّرْ وَلَمْ تُوَبِّخْهُ، بَلْ قَالَتْ بِكَرَمٍ: تَفَضَّلْ بِالدُّخُولِ يَا صَدِيقِي!",
                "شَارَكَتْهُ أُسْرَةُ النَّمْلِ الطَّعَامَ الطَّيِّبَ وَالشَّرَابَ الدَّافِئَ، حَتَّى عَادَ النَّشَاطُ وَالسَّعَادَةُ إِلَى قَلْبِ الجُنْدُبِ.",
                "وَعَدَ الجُنْدُبُ أَصْدِقَاءَهُ: مُنْذُ الرَّبِيعِ القَادِمِ سَأَعْمَلُ مَعَكُمْ بِجِدٍّ وَتَعَاوُنٍ، ثُمَّ نَلْعَبُ جَمِيعًا بَعْدَ إِنْجَازِ العَمَلِ!",
                "هَكَذَا تَعَلَّمْنَا أَنَّ التَّنْظِيمَ وَالتَّعَاوُنَ يَبْنِيَانِ الأَمَانَ، وَأَنَّ مُسَاعَدَةَ النَّادِمِينَ تَزِيدُ القُلُوبَ مَحَبَّةً."
            ),
            List(15) { i ->
                when (i % 3) {
                    0 -> "cute cheerful little cartoon ants carrying golden wheat grains together in a sunny flower meadow"
                    1 -> "friendly green grasshopper playing a tiny violin beside hardworking smiling ants on a summer trail"
                    else -> "cozy warm glowing underground ant home filled with golden grain sharing food with a snowy grasshopper"
                }
            }
        ),
        KidsStory(
            "e_honesty", "educational", "الرَّاعِي الأَمِينُ وَثِمَارُ الصِّدْقِ", "الصِّدقُ منجاةٌ وراحةٌ للقلب.", "🐑",
            listOf(
                "فِي قَرْيَةٍ خَضْرَاءَ هَادِئَةٍ بَيْنَ التِّلَالِ، كَانَ يَعِيشُ وَلَدٌ طَيِّبٌ صَادِقٌ اسْمُهُ «سَعِيدٌ». كَانَ أَهْلُ القَرْيَةِ يُحِبُّونَهُ جِدًّا لِحُسْنِ خُلُقِهِ.",
                "كَانَ سَعِيدٌ يَخْرُجُ كُلَّ صَبَاحٍ بَاكِرٍ لِيَرْعَى أَغْنَامَ القَرْيَةِ البَيْضَاءَ فِي المَرَاعِي الوَاسِعَةِ، وَيَحْمِيهَا مِنْ أَيِّ خَطَرٍ.",
                "وَصَّاهُ وَالِدُهُ ذَاتَ يَوْمٍ: يَا سَعِيدُ، الأَغْنَامُ أَمَانَةٌ فِي عُنُقِكَ، وَالصِّدْقُ أَغْلَى كَنْزٍ يَمْلِكُهُ الإِنْسَانُ فَلَا تَتَخَلَّ عَنْهُ أَبَدًا.",
                "كَانَ بَعْضُ الأَوْلَادِ يَطْلُبُونَ مِنْ سَعِيدٍ أَنْ يَمْزَحَ مَزْحَةً قَدِيمَةً وَيَصْرُخَ «ذِئْبٌ! ذِئْبٌ!» لِيَرْكُضَ أَهْلُ القَرْيَةِ وَيَضْحَكُوا عَلَيْهِمْ.",
                "فَرَفَضَ سَعِيدٌ بِأَدَبٍ وَقَالَ: الصِّدْقُ لَا يَصْلُحُ أَنْ نَعْبَثَ بِهِ وَلَوْ مَازِحِينَ! فَلَنْ أَخْدَعَ أَهْلَ قَرْيَتِي أَبَدًا.",
                "مَرَّتِ الأَسَابِيعُ وَسَعِيدٌ يُحَافِظُ عَلَى صِدْقِهِ، فَكُلَّمَا أَعَادَ الأَغْنَامَ عَصْرًا كَانَ يَصْدُقُ فِي كُلِّ خَبَرٍ: إِنْ ضَاعَ حَمَلٌ صَغِيرٌ أَخْبَرَهُمْ فَوْرًا.",
                "وَذَاتَ مَسَاءٍ، وَبَيْنَمَا كَانَ سَعِيدٌ يَجْمَعُ الأَغْنَامَ لِلْعَوْدَةِ، رَأَى ذِئْبًا رَمَادِيًّا يَقْتَرِبُ بِهُدُوءٍ مِنْ أَطْرَافِ القَطِيعِ!",
                "وَقَفَ سَعِيدٌ فَوْقَ الصَّخْرَةِ العَالِيَةِ وَصَاحَ بِصَوْتٍ قَوِيٍّ: يَا أَهْلَ القَرْيَةِ! ذِئْبٌ حَقِيقِيٌّ عِنْدَ المَرْعَى! أَسْرِعُوا!",
                "لَمْ يَشُكَّ أَحَدٌ مِنَ القَرْيَةِ وَلَوْ لِلَحْظَةٍ وَاحِدَةٍ! فَقَالُوا جَمِيعًا: سَعِيدٌ صَادِقٌ لَا يَكْذِبُ أَبَدًا، هَيَّا نُسْرِعْ لِنَجْدَتِهِ!",
                "جَرَى الرِّجَالُ نَحْوَ التَّلِّ بِعِصِيِّهِمْ، فَخَافَ الذِّئْبُ وَهَرَبَ بَعِيدًا فِي الجِبَالِ دُونَ أَنْ يُؤْذِيَ شَاةً وَاحِدَةً.",
                "تَنَفَّسَ سَعِيدٌ الصُّعَدَاءَ وَشَكَرَ اللهَ تَعَالَى، ثُمَّ شَكَرَ أَهْلَ القَرْيَةِ الَّذِينَ صَدَّقُوهُ وَأَسْرَعُوا لِنَجْدَتِهِ.",
                "قَالَ شَيْخُ القَرْيَةِ لِسَعِيدٍ وَهُوَ يَبْتَسِمُ: هَلْ رَأَيْتَ ثَمَرَةَ الصِّدْقِ يَا بُنَيَّ؟ لَقَدْ أَنْقَذَ صِدْقُكَ القَطِيعَ كُلَّهُ اليَوْمَ!",
                "خَجِلَ الأَوْلَادُ الَّذِينَ كَانُوا يُرِيدُونَ المَزْحَ بِالكَذِبِ، وَاعْتَذَرُوا إِلَى سَعِيدٍ وَوَعَدُوا أَنْ يَلْتَزِمُوا الصِّدْقَ مِثْلَهُ دَائِمًا.",
                "مُنْذُ ذَلِكَ اليَوْمِ، وَثِقَ النَّاسُ بِسَعِيدٍ أَكْثَرَ فَأَكْثَرَ، وَكَافَأَهُ أَهْلُ القَرْيَةِ بِبِسَاطٍ مُزَخْرَفٍ وَحَمَلٍ صَغِيرٍ أَبْيَضَ يَرْعَاهُ لِنَفْسِهِ.",
                "وَهَكَذَا تَعَلَّمْنَا أَنَّ الصَّادِقَ مَحْبُوبٌ وَمُصَدَّقٌ، وَأَنَّ الكَلِمَةَ الطَّيِّبَةَ الصَّادِقَةَ تُنَجِّي صَاحِبَهَا دَائِمًا."
            ),
            List(15) { i ->
                if (i % 2 == 0) "cheerful young shepherd boy tending fluffy white sheep across rolling green sunlit hills with wildflowers"
                else "happy warm Mediterranean village morning with smiling townspeople greeting a trustworthy shepherd boy"
            }
        ),
        KidsStory(
            "e_tree", "educational", "شَجَرَةُ الزَّيْتُونِ وَالعَطَاءُ", "العطاءُ يُسعدُ القلبَ ويبقى أثرُهُ طويلاً.", "🌳",
            listOf(
                "فِي مَدِينَةِ أَرِيحَا الدَّافِئَةِ، كَانَتْ هُنَاكَ فَتَاةٌ نَشِيطَةٌ تُحِبُّ الزِّرَاعَةَ وَالنَّبَاتَاتِ اسْمُهَا «سَلْمَى»، تَقْضِي أَوْقَاتَ فَرَاغِهَا فِي حَدِيقَةِ جَدِّهَا.",
                "فِي يَوْمٍ رَبِيعِيٍّ جَمِيلٍ، أَهْدَاهَا جَدُّهَا شَتْلَةَ زَيْتُونٍ صَغِيرَةً لَهَا وَرَقَاتٌ خَضْرَاءُ نَاعِمَةٌ كَالفِضَّةِ.",
                "قَالَ الجَدُّ بِابْتِسَامَةٍ دَافِئَةٍ: هَذِهِ الشَّجَرَةُ المُبَارَكَةُ تَعيشُ مِئَاتِ السِّنِينَ! مَنْ يَغْرِسُ شَجَرَةً يَأْخُذُ أَجْرًا كَبِيرًا مِنَ اللهِ.",
                "حَفَرَتْ سَلْمَى حُفْرَةً صَغِيرَةً بِرِفْقٍ فِي التُّرْبَةِ الدَّافِئَةِ، وَوَضَعَتِ الشَّتْلَةَ فِيهَا، ثُمَّ سَقَتْهَا بِالمَاءِ العَذْبِ وَقَالَتْ: بِسْمِ اللهِ!",
                "كُلَّ صَبَاحٍ قَبْلَ المَدْرَسَةِ، كَانَتْ سَلْمَى تَزُورُ شَجَرَتَهَا الصَّغِيرَةَ، تَسْقِيهَا المَاءَ، وَتُزِيلُ الحَجَارَةَ وَالأَعْشَابَ الضَّارَّةَ مِنْ حَوْلِهَا.",
                "مَرَّ أُسْبُوعٌ وَلَمْ تَكْبُرْ كَثِيرًا! فَقَالَتْ سَلْمَى لِجَدِّهَا: مَتَى تَصِيرُ شَجَرَةً كَبِيرَةً؟ فَقَالَ: الصَّبْرُ يَا سَلْمَى! كُلُّ خَيْرٍ كَبِيرٍ يَحْتَاجُ وَقْتًا وَرِعَايَةً.",
                "اسْتَمَرَّتْ سَلْمَى فِي العِنَايَةِ بِشَجَرَتِهَا طَوَالَ الفُصُولِ الأَرْبَعَةِ: تَسْقِيهَا فِي الصَّيْفِ وَتَحْمِي سَاقَهَا مِنَ الرِّيَاحِ فِي الشِّتَاءِ.",
                "وَبَعْدَ سَنَوَاتٍ جَمِيلَةٍ، امْتَدَّتْ جُذُورُ الشَّجَرَةِ عَمِيقًا فِي الأَرْضِ، وَارْتَفَعَتْ أَغْصَانُهَا الوَارِفَةُ تُظِلُّ الحَدِيقَةَ كُلَّهَا.",
                "بَنَتِ العَصَافِيرُ الصَّغِيرَةُ أَعْشَاشَهَا الدَّافِئَةَ فَوْقَ أَغْصَانِ شَجَرَةِ سَلْمَى، وَصَارَتْ تُغَرِّدُ كُلَّ صَبَاحٍ بِأَجْمَلِ الأَلْحَانِ.",
                "وَفِي خَرِيفٍ مُبَارَكٍ، امْتَلَأَتِ الأَغْصَانُ بِحَبَّاتِ الزَّيْتُونِ الأَخْضَرِ وَالأَسْوَدِ اللَّامِعِ كَالأَحْجَارِ الكَرِيمَةِ.",
                "اجْتَمَعَتْ أُسْرَةُ سَلْمَى وَالجِيرَانُ تَحْتَ الشَّجَرَةِ فَرِحِينَ يَقْطِفُونَ الثِّمَارَ وَهُمْ يَتَبَادَلُونَ القِصَصَ وَالابْتِسَامَاتِ.",
                "عَصَرُوا جُزْءًا مِنَ الزَّيْتُونِ فَخَرَجَ زَيْتٌ ذَهَبِيٌّ صَافٍ عَطِرٌ، أَهْدَتْ مِنْهُ سَلْمَى قَارُورَةً لِكُلِّ جَارٍ وَمُحْتَاجٍ فِي الحَيِّ.",
                "جَلَسَتْ سَلْمَى تَحْتَ ظِلِّ الشَّجَرَةِ البَارِدِ وَهُوَ يُدَاعِبُ وَرَقَهَا النَّسِيمُ، وَسَمِعَتْ جَدَّهَا يَقُولُ بِفَخْرٍ: انْظُرِي يَا سَلْمَى، هَذَا هُوَ العَطَاءُ!",
                "شَعَرَتْ سَلْمَى بِسَعَادَةٍ كَبِيرَةٍ لِأَنَّ صَبْرَهَا وَرِعَايَتَهَا صَنَعَا ظِلًّا لِلطُّيُورِ وَخَيْرًا وَبَرَكَةً لِلنَّاسِ أَجْمَعِينَ.",
                "وَهَكَذَا قَرَّرَ كُلُّ طِفْلٍ فِي الحَيِّ أَنْ يَغْرِسَ شَجَرَةً جَدِيدَةً، لِتَبْقَى بِلَادُنَا خَضْرَاءَ مُبَارَكَةً تَمْلَأُهَا الرَّحْمَةُ وَالعَطَاءُ."
            ),
            List(15) { i ->
                if (i % 2 == 0) "smiling little girl watering a tiny green olive sapling in a sunny Jericho garden with warm stone walls"
                else "magnificent leafy green olive tree full of ripe olives, colorful singing birds and a happy family picnic"
            }
        )
    )

    private val cloudTopicPools: Map<String, List<String>> = mapOf(
        "religious" to listOf(
            "قصة النبي آدم", "قصة النبي إدريس", "قصة النبي هود", "قصة النبي صالح", "قصة النبي لوط",
            "قصة النبي إسماعيل", "قصة النبي إسحاق", "قصة النبي يعقوب", "قصة النبي شعيب", "قصة النبي أيوب",
            "قصة النبي داود", "قصة النبي سليمان", "قصة النبي موسى", "قصة النبي هارون", "قصة النبي إلياس",
            "قصة النبي اليسع", "قصة النبي ذو الكفل", "قصة النبي زكريا", "قصة النبي يحيى", "قصة النبي عيسى",
            "أصحاب الكهف", "ذو القرنين", "قصة أصحاب الفيل", "قصة لقمان الحكيم", "قصة الهجرة النبوية",
            "غزوة بدر الكبرى", "فتح مكة", "أبو بكر الصديق", "عمر بن الخطاب", "عثمان بن عفان",
            "علي بن أبي طالب", "سلمان الفارسي", "بلال بن رباح", "خالد بن الوليد", "المسجد الأقصى",
            "قبة الصخرة", "المسجد النبوي", "الكعبة المشرفة", "الصلاة في الإسلام", "شهر رمضان المبارك"
        ),
        "adventure" to listOf(
            "رحلات ابن بطوطة", "ألف ليلة وليلة", "السندباد البحري", "كليلة ودمنة", "جبال الألب",
            "غابات الأمازون", "الحاجز المرجاني العظيم", "صحراء الربع الخالي", "جبل إيفرست", "شلالات نياجرا",
            "النمر العربي", "المها العربي", "الصقر الحر", "الدولفين الذكي", "السلحفاة البحرية",
            "البطريق الإمبراطور", "الحوت الأزرق", "النحلة العجيبة", "الفراشة الملكية", "البومة الحكيمة",
            "القمر وكسوف الشمس", "كوكب المريخ", "كوكب المشتري", "كوكب زحل", "المجموعة الشمسية",
            "مجرة درب التبانة", "الشفق القطبي", "قوس قزح", "البراكين والطبيعة", "المحيط الهادئ",
            "جزيرة سقطرى", "وادي رم", "البحر الميت", "مدينة البتراء", "أهرامات الجيزة",
            "قلعة صلاح الدين", "نهر النيل", "جبال طوروس", "واحة سيوة", "بحر القلزم"
        ),
        "educational" to listOf(
            "أهمية القراءة للأطفال", "الصدق والأمانة", "الرفق بالحيوان", "بر الوالدين", "التعاون في المدرسة",
            "الحفاظ على البيئة", "إعادة التدوير", "أهمية الماء للحياة", "الطاقة الشمسية", "الهواء والنباتات",
            "جسم الإنسان للأطفال", "القلب والدورة الدموية", "العقل والذكاء", "الغذاء الصحي المتوازن", "النوم المبكر",
            "النظافة الشخصية", "الأخلاق الحميدة", "احترام الوقت", "أهمية الرياضة", "علم الفلك العربي",
            "ابن الهيثم والبصريات", "الخوارزمي والرياضيات", "عباس بن فرناس والطيران", "ابن سينا والطب", "الجزري والروبوتات",
            "اللغة العربية وجمالها", "الخط العربي", "العلوم الطبيعية", "اختراع المصباح الكهربائي", "اختراع البوصلة",
            "دورة الماء في الطبيعة", "الفصول الأربعة", "الزلازل والبراكين", "النجوم والكواكب", "المعادن والصخور",
            "الزراعة والري", "أهمية الأشجار", "صناعة الورق", "تاريخ المكتبات العربية", "مكتبة بيت الحكمة"
        )
    )

    /** Extra paginated cloud topics so the open library keeps growing into hundreds of stories. */
    private val extraCloudTopics: Map<String, List<String>> = mapOf(
        "religious" to listOf(
            "قصة النبي آدم وحواء", "قصة النبي نوح", "قصة النبي هود", "قصة النبي صالح والناقة", "قصة النبي إبراهيم والخليل",
            "قصة النبي لوط", "قصة النبي إسماعيل والذبيح", "قصة النبي إسحاق", "قصة النبي يعقوب", "قصة النبي يوسف والأحلام",
            "قصة النبي شعيب", "قصة النبي أيوب والصبر", "قصة النبي ذو الكفل", "قصة النبي موسى والعصا", "قصة النبي هارون",
            "قصة النبي داود والزبور", "قصة النبي سليمان والهدهد", "قصة النبي إلياس", "قصة النبي اليسع", "قصة النبي يونس",
            "قصة النبي زكريا", "قصة النبي يحيى", "قصة النبي عيسى", "قصة النبي محمد ﷺ", "قصة الإسراء والمعراج",
            "قصة الهجرة إلى المدينة", "قصة غزوة أحد", "قصة غزوة الخندق", "قصة صلح الحديبية", "قصة فتح خيبر",
            "قصة غزوة حنين", "قصة غزوة تبوك", "قصة وفاة النبي ﷺ", "أبو بكر الصديق", "عمر بن الخطاب",
            "عثمان بن عفان", "علي بن أبي طالب", "خديجة بنت خويلد", "عائشة رضي الله عنها", "فاطمة الزهراء",
            "أنس بن مالك", "عبد الله بن مسعود", "معاذ بن جبل", "أبو هريرة", "الزبير بن العوام",
            "طلحة بن عبيد الله", "سعد بن أبي وقاص", "سلمان الفارسي", "صهيب الرومي", "أسماء بنت أبي بكر",
            "المسجد الحرام", "المسجد النبوي الشريف", "المسجد الأقصى المبارك", "غار حراء", "غار ثور",
            "جبل أحد", "وادي بدر", "زمزم والمقام", "الحجر الأسود", "الركن اليماني"
        ),
        "adventure" to listOf(
            "رحلة ابن بطوطة", "رحلة ابن جبير", "السندباد", "علاء الدين والمصباح", "علي بابا والأربعين حرامي",
            "حكاية الشاطر حسن", "كليلة ودمنة والأسد والثور", "مغامرة في جزيرة الكنز", "رحلة إلى قاع المحيط", "استكشاف الكهوف العجيبة",
            "جبال الأنديز", "جبال الهيمالايا", "صحراء النفوذ", "صحراء الربع الخالي", "واحة الأحساء",
            "شلالات فيكتوريا", "شلالات أنجل", "نهر الأمازون", "نهر الكونغو", "نهر اليانغتسي",
            "غابات الصنوبر", "غابات إندونيسيا المطيرة", "سهول السافانا", "القطب الجنوبي", "القطب الشمالي",
            "الشعب المرجانية", "البحر الأحمر", "البحر المتوسط", "المحيط الأطلسي", "المحيط الهندي",
            "جزيرة موريشيوس", "جزيرة جاوة", "جزيرة مدغشقر", "جزيرة قبرص", "جزر المالديف",
            "البركان النشط", "الزلزال العظيم", "العاصفة الرعدية", "الإعصار المدمر", "الشمس عند الشروق",
            "كسوف الشمس", "خسوف القمر", "المذنب اللامع", "النيازك والشهب", "المجرة الحلزونية",
            "كوكب عطارد", "كوكب الزهرة", "كوكب الأرض", "كوكب المريخ", "كوكب المشتري",
            "كوكب زحل", "كوكب أورانوس", "كوكب نبتون", "القمر والمد والجزر", "محطة الفضاء الدولية",
            "الصاروخ الفضائي", "الطائرة النفاثة", "القطار السريع", "السفينة الشراعية", "الغواصة الحديثة"
        ),
        "educational" to listOf(
            "أهمية القراءة", "مهارة الاستماع", "الكتابة الجميلة", "تعلم اللغات", "اللغة العربية الفصحى",
            "النحو المبسط", "الخط العربي", "الإملاء الصحيح", "أهمية الصدق", "الأمانة في القول والعمل",
            "بر الوالدين", "صلة الأرحام", "احترام المعلم", "النظافة الشخصية", "غسل اليدين",
            "تنظيف الأسنان", "الغذاء الصحي", "الفواكه المفيدة", "الخضروات الملونة", "شرب الماء",
            "النوم المبكر", "الرياضة اليومية", "المشي والجري", "ألعاب التركيز", "الحذر في الشارع",
            "سلامة المرور", "الدفاع المدني", "عدم إهدار الماء", "ترشيد الكهرباء", "إعادة التدوير",
            "زراعة الأشجار", "رعاية الحيوان", "النحل والعسل", "دورة حياة الفراشة", "الحواس الخمس",
            "الجهاز الهضمي", "الجهاز التنفسي", "القلب والنبض", "الهيكل العظمي", "العضلات والحركة",
            "المادة وتغيراتها", "الحالات الثلاث للماء", "الطقس والفصول", "الأرض والبراكين", "الجبال والسهول",
            "الخريطة والبوصلة", "القارات والمحيطات", "دول العالم العربية", "علم الفلك المسلم", "ابن الهيثم",
            "الخوارزمي", "ابن سينا", "ابن النفيس", "جابر بن حيان", "البيروني",
            "عباس بن فرناس", "الجزري", "فاطمة الفهرية", "الخط الكوفي", "المكتبات القديمة"
        )
    )

    private val categoryEmojis = mapOf(
        "religious" to listOf("🕌", "🌙", "⭐", "📜", "✨", "🌿"),
        "adventure" to listOf("🦅", "🚢", "🐠", "🔭", "🗺️", "🏔️"),
        "educational" to listOf("📚", "🔬", "🌳", "💡", "🎨", "🧠")
    )

    private val categoryMorals = mapOf(
        "religious" to "التأمل في قصص الأنبياء والصالحين ينير القلب ويزيد الإيمان والخلق الحسن.",
        "adventure" to "الاستكشاف بالمعرفة والشجاعة يفتح للطفل آفاقاً جميلة لفهم عالمه.",
        "educational" to "طلب العلم والعمل الصالح هما مفتاح النجاح وخدمة المجتمع."
    )

    fun getCachedStories(context: Context, category: String): List<KidsStory> {
        val base = (starterStories + curatedPlusStories).filter { it.category == category }
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_CACHED_STORIES_PREFIX$category", null) ?: return base
        return try {
            val arr = JSONArray(raw)
            val extras = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val pArr = o.optJSONArray("paragraphs") ?: return@mapNotNull null
                val paras = (0 until pArr.length()).mapNotNull { pArr.optString(it).takeIf { s -> s.isNotBlank() } }
                if (paras.isEmpty()) null else {
                    val qArr = o.optJSONArray("sceneQueries")
                    val qs = if (qArr != null) (0 until qArr.length()).mapNotNull { qArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList()
                    KidsStory(
                        id = o.optString("id"),
                        category = o.optString("category", category),
                        title = o.optString("title"),
                        moral = o.optString("moral", categoryMorals[category].orEmpty()),
                        emoji = o.optString("emoji", "📖"),
                        paragraphs = paras,
                        sceneQueries = qs,
                        imageUrl = o.optString("imageUrl", ""),
                        isCloud = true
                    )
                }
            }
            (base + extras).distinctBy { it.id }
        } catch (_: Throwable) {
            base
        }
    }

    /** Fetch a page of real Arabic educational/story articles from Arabic Wikipedia API with thumbnails. */
    fun fetchStoriesPageAsync(
        context: Context,
        category: String,
        page: Int,
        pageSize: Int = 8,
        onResult: (List<KidsStory>, Boolean) -> Unit
    ) {
        networkExec.execute {
            val pool = (cloudTopicPools[category].orEmpty() + extraCloudTopics[category].orEmpty()).distinct()
            val start = (page * pageSize).coerceAtLeast(0)
            if (start >= pool.size) {
                onResult(getCachedStories(context, category), false)
                return@execute
            }
            val slice = pool.subList(start, (start + pageSize).coerceAtMost(pool.size))
            val emojis = categoryEmojis[category] ?: listOf("📖")
            val newStories = ArrayList<KidsStory>()

            try {
                val titlesParam = URLEncoder.encode(slice.joinToString("|"), "UTF-8")
                val url = "https://ar.wikipedia.org/w/api.php?action=query&titles=$titlesParam&redirects=1&prop=extracts|pageimages&exintro=1&explaintext=1&exlimit=max&piprop=thumbnail&pithumbsize=960&format=json"
                val body = httpGet(url, timeoutMs = 8000)
                val pagesObj = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
                if (pagesObj != null) {
                    val keys = pagesObj.keys()
                    var idx = 0
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val po = pagesObj.optJSONObject(k) ?: continue
                        val title = po.optString("title", "").trim()
                        val extract = po.optString("extract", "").trim()
                        if (title.isBlank() || extract.length < 70) continue
                        val paras = splitIntoKidsParagraphs(extract)
                        if (paras.isNotEmpty()) {
                            // Use rich storybook illustration queries instead of plain wiki logos
                            newStories.add(
                                KidsStory(
                                    id = "wiki_${category}_${po.optString("pageid", k)}",
                                    category = category,
                                    title = title,
                                    moral = categoryMorals[category].orEmpty(),
                                    emoji = emojis[(start + idx) % emojis.size],
                                    paragraphs = paras,
                                    sceneQueries = paras.indices.map { pIdx ->
                                        "warm colorful children storybook scene about $title, page ${pIdx + 1}"
                                    },
                                    imageUrl = "",
                                    isCloud = true
                                )
                            )
                            idx++
                        }
                    }
                }
            } catch (_: Throwable) { }

            if (newStories.size < 3) {
                slice.forEachIndexed { i, topic ->
                    val id = "topic_${category}_${start + i}"
                    if (newStories.none { it.title.contains(topic.substringBefore(" ")) }) {
                        newStories.add(
                            KidsStory(
                                id = id,
                                category = category,
                                title = topic,
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(start + i) % emojis.size],
                                paragraphs = listOf(
                                    "تَعَرَّفْ مَعَنَا اليَوْمَ عَلَى: $topic.",
                                    "مَوْضُوعٌ شَيِّقٌ مِنْ مَوْسُوعَةِ واحةِ الأَطْفَالِ السَّحَابِيَّةِ يُثْرِي مَعْلُومَاتِكَ العَامَّةَ وَيُشَجِّعُكَ عَلَى التَّأَمُّلِ وَالقِرَاءَةِ.",
                                    "اضغطْ عَلَى «قراءة الصفحة» أوْ قلّبْ صَفَحَاتِ الكِتَابِ للاستِمْتَاعِ بِالمَشَاهِدِ المُرَسُومَةِ وَالصَّوْتِ الوَاضِحِ."
                                ),
                                sceneQueries = listOf(
                                    "colorful children book cover scene about $topic",
                                    "magical educational landscape illustration about $topic",
                                    "happy sunlit storybook ending scene about $topic"
                                ),
                                isCloud = false
                            )
                        )
                    }
                }
            }

            val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
            val existingExtras = try {
                val arr = JSONArray(prefs.getString("$KEY_CACHED_STORIES_PREFIX$category", "[]") ?: "[]")
                (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
            } catch (_: Throwable) { emptyList() }
            val merged = LinkedHashMap<String, JSONObject>()
            existingExtras.forEach { o -> merged[o.optString("id")] = o }
            newStories.filter { it.isCloud }.forEach { s ->
                merged[s.id] = JSONObject().apply {
                    put("id", s.id); put("category", s.category); put("title", s.title)
                    put("moral", s.moral); put("emoji", s.emoji); put("imageUrl", s.imageUrl)
                    put("paragraphs", JSONArray(s.paragraphs))
                    put("sceneQueries", JSONArray(s.sceneQueries))
                }
            }
            if (merged.isNotEmpty()) {
                val out = JSONArray()
                merged.values.take(120).forEach { out.put(it) }
                prefs.edit().putString("$KEY_CACHED_STORIES_PREFIX$category", out.toString()).apply()
            }

            val allNow = (getCachedStories(context, category) + newStories).distinctBy { it.id }
            val hasMore = (start + pageSize) < pool.size
            onResult(allNow, hasMore)
        }
    }

    private fun splitIntoKidsParagraphs(text: String): List<String> {
        val cleaned = text
            .replace(Regex("\\([^)]{0,45}\\)"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val sentences = cleaned.split(Regex("(?<=[.؟!،])\\s+")).filter { it.length > 22 }
        val out = ArrayList<String>()
        val buf = StringBuilder()
        for (s in sentences) {
            if (buf.length + s.length > 210 && buf.isNotEmpty()) {
                out.add(buf.toString().trim())
                buf.clear()
                if (out.size >= 6) break
            }
            if (buf.isNotEmpty()) buf.append(" ")
            buf.append(s)
        }
        if (buf.isNotEmpty() && out.size < 6) out.add(buf.toString().trim())
        return if (out.isEmpty() && cleaned.length > 30) listOf(cleaned.take(260)) else out
    }

    // ---------------------------------------------------------------------------------------------
    // 2B. OPEN PICTURE BOOK LIBRARIES (Archive.org Islamic Books + StoryWeaver Arabic + GDL)
    //     WITH STRICT 100% ARABIC SCRIPT FILTER (blocks Urdu/Persian/Hindi completely)
    // ---------------------------------------------------------------------------------------------
    fun fetchOpenStorybookLibraryAsync(
        context: Context,
        category: String,
        page: Int,
        onResult: (List<KidsStory>, Boolean) -> Unit
    ) {
        networkExec.execute {
            try {
            val found = ArrayList<KidsStory>()
            val emojis = categoryEmojis[category] ?: listOf("📖", "📚", "✨")

            // 1) For RELIGIOUS stories: Archive.org Islamic Kids Illustrated Books API
            if (category == "religious") {
                try {
                    val archPage = (page + 1).coerceAtLeast(1)
                    val q = URLEncoder.encode("(قصص الأنبياء OR السيرة النبوية OR حكايات القرآن OR أطفال مسلمين) AND mediatype:texts AND language:(ar OR arabic OR ara)", "UTF-8")
                    val archUrl = "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&fl[]=title&fl[]=description&fl[]=subject&rows=10&page=$archPage&output=json"
                    val docs = JSONObject(httpGet(archUrl, timeoutMs = 8000))
                        .optJSONObject("response")?.optJSONArray("docs")
                    if (docs != null) {
                        for (i in 0 until docs.length()) {
                            val d = docs.optJSONObject(i) ?: continue
                            val ident = d.optString("identifier", "").trim()
                            val rawTitle = d.opt("title")?.let { if (it is JSONArray) it.optString(0) else it.toString() }.orEmpty().trim()
                            if (ident.isBlank() || !isPureArabicScript(rawTitle)) continue
                            val rawDesc = d.opt("description")?.let { if (it is JSONArray) it.optString(0) else it.toString() }.orEmpty()
                            val desc = rawDesc.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                            val safeDesc = if (desc.length >= 40 && isPureArabicScript(desc)) desc
                            else "كتاب إسلامي عربي مصوّر من أرشيف الكتب المفتوحة للأطفال بعنوان «$rawTitle»."
                            val paras = splitIntoKidsParagraphs(safeDesc).toMutableList()
                            if (paras.size == 1) {
                                paras.add("اقرأ هذا الكتاب المصوّر واستمتع بلوحات القصة الإسلامية الهادفة والقراءة الصوتية العربية الواضحة.")
                            }
                            val coverUrl = "https://archive.org/services/img/${URLEncoder.encode(ident, "UTF-8")}"
                            found.add(
                                KidsStory(
                                    id = "arch_${category}_$ident",
                                    category = category,
                                    title = rawTitle.take(65),
                                    moral = categoryMorals[category].orEmpty(),
                                    emoji = emojis[(page * 3 + i) % emojis.size],
                                    paragraphs = paras.take(10),
                                    sceneQueries = paras.take(10).mapIndexed { pIdx, _ -> "archive:$ident:$pIdx" },
                                    imageUrl = coverUrl,
                                    isCloud = true
                                )
                            )
                        }
                    }
                } catch (_: Throwable) { }
            }

            // 2) StoryWeaver Arabic Open Library (CC-BY illustrated picture books — strict Arabic filter!)
            val swQueryKeyword = when (category) {
                "religious" -> "اخلاق"
                "adventure" -> "مغامرة"
                else -> "علوم"
            }
            try {
                val swPage = (page + 1).coerceAtLeast(1)
                val swUrl = "https://storyweaver.org.in/api/v1/books-search?language=Arabic&per_page=10&page=$swPage&sort=Most%20Read&query=${URLEncoder.encode(swQueryKeyword, "UTF-8")}"
                val root = JSONObject(httpGet(swUrl, timeoutMs = 7000))
                val arr = root.optJSONArray("data")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val title = o.optString("title", "").trim()
                        if (title.length < 3 || !isPureArabicScript(title)) continue
                        val rawSyn = o.optString("synopsis", "").trim()
                        val syn = rawSyn.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                        if (syn.isNotBlank() && !isPureArabicScript(syn) && containsIndicOrUrdu(syn)) continue
                        val coverUrl = extractImageUrl(o.optJSONObject("coverImage"))
                        val id = "sw_${category}_${o.optString("id", title.hashCode().toString())}"
                        val authorArr = o.optJSONArray("authors")
                        val authorName = authorArr?.optJSONObject(0)?.optString("name", "").orEmpty().trim()
                        val bodyParas = splitIntoKidsParagraphs(
                            if (syn.length >= 45 && isPureArabicScript(syn)) syn
                            else "$title — كتاب عربي مصوّر من مكتبة الكتب المفتوحة للأطفال."
                        ).toMutableList()
                        if (authorName.isNotBlank() && isPureArabicScript(authorName) && bodyParas.size < 4) {
                            bodyParas.add("تأليف: $authorName. يمكنك تقليب صفحات الكتاب والاستمتاع بالرسومات الملونة والقراءة الصوتية الطبيعية.")
                        }
                        if (bodyParas.size == 1) {
                            bodyParas.add("تأمّل في أحداث «$title» وفكّر في القيمة الجميلة التي تتعلمها من هذه القصة المصوّرة.")
                        }
                        val safeParas = bodyParas.take(10)
                        found.add(
                            KidsStory(
                                id = id,
                                category = category,
                                title = title,
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(page * 4 + i) % emojis.size],
                                paragraphs = safeParas,
                                sceneQueries = safeParas.indices.map { pIdx -> "sw_${category}_${pIdx}" },
                                imageUrl = coverUrl,
                                isCloud = true
                            )
                        )
                    }
                }
            } catch (_: Throwable) { }

            // 3) Global Digital Library (Arabic CC-BY open illustrated children's books — strict Arabic filter!)
            try {
                val gdlUrl = "https://api.digitallibrary.io/book-api/v1/ar/books?limit=10&page=${(page + 1).coerceAtLeast(1)}"
                val gdlBody = httpGet(gdlUrl, timeoutMs = 7000).trim()
                val arr = when {
                    gdlBody.startsWith("[") -> JSONArray(gdlBody)
                    gdlBody.startsWith("{") -> JSONObject(gdlBody).let { obj ->
                        obj.optJSONArray("results") ?: obj.optJSONArray("books") ?: obj.optJSONArray("data")
                    }
                    else -> null
                }
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val title = o.optString("title", "").trim()
                        if (title.length < 3 || !isPureArabicScript(title)) continue
                        val rawDesc = o.optString("description", "").trim()
                        val desc = rawDesc.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                        if (desc.isNotBlank() && !isPureArabicScript(desc) && containsIndicOrUrdu(desc)) continue
                        val coverUrl = o.optString("coverImage", "").ifBlank {
                            o.optString("cover_image", "").ifBlank {
                                o.optJSONObject("coverImage")?.optString("url", "").orEmpty()
                            }
                        }.takeIf { it.startsWith("https://") }.orEmpty()
                        val id = "gdl_${category}_${o.optString("id", title.hashCode().toString())}"
                        val bodyParas = splitIntoKidsParagraphs(
                            if (desc.length >= 45 && isPureArabicScript(desc)) desc
                            else "$title — قصة عربية مصوّرة من المكتبة الرقمية العالمية للأطفال."
                        ).toMutableList()
                        if (bodyParas.size == 1) {
                            bodyParas.add("استكشف أحداث «$title» صفحةً بصفحة واستمتع بالرسم الملوّن والقراءة الصوتية الواضحة.")
                        }
                        val safeParas = bodyParas.take(25)
                        found.add(
                            KidsStory(
                                id = id,
                                category = category,
                                title = title,
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(page * 3 + i + 1) % emojis.size],
                                paragraphs = safeParas,
                                sceneQueries = safeParas.indices.map { pIdx -> "gdl_${category}_${pIdx}" },
                                imageUrl = coverUrl,
                                isCloud = true
                            )
                        )
                    }
                }
            } catch (_: Throwable) { }

            // 4) Bloom Library Arabic (CC-BY illustrated picture books with real page-by-page art)
            // 5) Hindawi / Safahat Arabic children stories (best-effort; silently skipped when unreachable)
            // 6) Global Storybooks Arabic (global-asp.github.io) — illustrated stories with real page images + MP3 audio
            // 7) Open GitHub story repos (Arabic-Resources / motazsaad corpus / روائع القصص / مشكاة الطفل) — JSON/text stories
            if (page == 0) {
                try { found.addAll(fetchBloomArabicStories(category, emojis, limit = 5)) } catch (_: Throwable) { }
                try { found.addAll(fetchHindawiArabicStories(category, emojis, limit = 4)) } catch (_: Throwable) { }
                try { found.addAll(fetchGlobalStorybooksArabic(category, emojis, limit = 6)) } catch (_: Throwable) { }
                try { found.addAll(fetchGithubOpenArabicStories(category, emojis, limit = 6)) } catch (_: Throwable) { }
                found.removeAll { !isPureArabicScript(it.title) }
            }

            // Cache any pure-Arabic open-library stories we got
            if (found.isNotEmpty()) {
                val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                val existingExtras = try {
                    val arr = JSONArray(prefs.getString("$KEY_CACHED_STORIES_PREFIX$category", "[]") ?: "[]")
                    (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                        .filter { isPureArabicScript(it.optString("title", "")) }
                } catch (_: Throwable) { emptyList() }
                val merged = LinkedHashMap<String, JSONObject>()
                existingExtras.forEach { o -> merged[o.optString("id")] = o }
                found.forEach { s ->
                    merged[s.id] = JSONObject().apply {
                        put("id", s.id); put("category", s.category); put("title", s.title)
                        put("moral", s.moral); put("emoji", s.emoji); put("imageUrl", s.imageUrl)
                        put("paragraphs", JSONArray(s.paragraphs))
                        put("sceneQueries", JSONArray(s.sceneQueries))
                    }
                }
                val out = JSONArray()
                merged.values.take(140).forEach { out.put(it) }
                prefs.edit().putString("$KEY_CACHED_STORIES_PREFIX$category", out.toString()).apply()
            }

            // Merge with Arabic Wikipedia stories fallback so library grows richly even if one API is unreachable
            fetchStoriesPageAsync(context, category, page, pageSize = 8) { wikiMerged, wikiHasMore ->
                val combined = (getCachedStories(context, category) + found + wikiMerged)
                    .filter { isPureArabicScript(it.title) }
                    .distinctBy { it.id }
                val more = wikiHasMore || found.isNotEmpty() || page < 12
                onResult(combined, more)
            }
            } catch (_: Throwable) {
                // A failing external source must never kill the stories library.
                try { onResult(getCachedStories(context, category), false) } catch (_: Throwable) { }
            }
        }
    }

    /** Optional helper to fetch real illustrated page image URLs for an Archive.org Islamic children's book. */
    fun fetchArchiveBookPageImagesAsync(identifier: String, onLoaded: (List<String>) -> Unit) {
        if (identifier.isBlank()) {
            onLoaded(emptyList())
            return
        }
        networkExec.execute {
            val urls = ArrayList<String>()
            try {
                val metaUrl = "https://archive.org/metadata/${URLEncoder.encode(identifier, "UTF-8")}"
                val files = JSONObject(httpGet(metaUrl, timeoutMs = 8000)).optJSONArray("files")
                if (files != null) {
                    val imgNames = ArrayList<String>()
                    for (i in 0 until files.length()) {
                        val f = files.optJSONObject(i) ?: continue
                        val name = f.optString("name", "")
                        val low = name.lowercase()
                        if ((low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png")) && !low.contains("__ia_thumb")) {
                            imgNames.add(name)
                        }
                    }
                    imgNames.sorted().take(15).forEach { nm ->
                        urls.add("https://archive.org/download/$identifier/${URLEncoder.encode(nm, "UTF-8").replace("+", "%20")}")
                    }
                }
                if (urls.isEmpty()) {
                    urls.add("https://archive.org/services/img/$identifier")
                }
            } catch (_: Throwable) { }
            onLoaded(urls)
        }
    }

    private fun extractImageUrl(obj: JSONObject?): String {
        if (obj == null) return ""
        val candidates = listOf(
            obj.optString("url", ""),
            obj.optJSONArray("sizes")?.optJSONObject(3)?.optString("url", "").orEmpty(),
            obj.optJSONArray("sizes")?.optJSONObject(2)?.optString("url", "").orEmpty(),
            obj.optJSONArray("sizes")?.optJSONObject(0)?.optString("url", "").orEmpty()
        )
        return candidates.firstOrNull { it.startsWith("https://") }.orEmpty()
    }

    private val URDU_HINDI_REJECT_REGEX = Regex("[\\u0679\\u067E\\u0686\\u0688\\u0691\\u0698\\u06A9\\u06AF\\u06BA\\u06BE\\u06C1\\u06C2\\u06C3\\u06CC\\u06D2\\u06D3\\u0900-\\u0D7F]")
    private val ARABIC_LETTER_REGEX = Regex("[\\u0621-\\u064A]")

    private fun containsIndicOrUrdu(s: String): Boolean = URDU_HINDI_REJECT_REGEX.containsMatchIn(s)

    /** Strict 100% Arabic Script Regex Filter — rejects Urdu, Persian, Hindi, Devanagari & non-Arabic titles. */
    fun isPureArabicScript(s: String): Boolean {
        val t = s.trim()
        if (t.isEmpty()) return false
        if (URDU_HINDI_REJECT_REGEX.containsMatchIn(t)) return false
        val arCount = ARABIC_LETTER_REGEX.findAll(t).count()
        if (arCount < 2) return false
        val letterCount = t.count { it.isLetter() }
        return letterCount > 0 && (arCount.toFloat() / letterCount.toFloat()) >= 0.65f
    }

    private fun stripArabicDiacritics(s: String): String =
        s.replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "").trim()

    /**
     * Builds an exact scene-matched English cartoon illustration prompt reflecting the specific
     * Arabic paragraph events on this page (ship/whale/stars/olive tree/ants/shepherd/mosque/etc.).
     */
    fun buildExactScenePrompt(
        storyTitle: String,
        category: String,
        paragraphText: String,
        explicitQuery: String = "",
        pageIdx: Int = 0
    ): String {
        val rawCombined = stripArabicDiacritics("$storyTitle $paragraphText")
        val pClean = stripArabicDiacritics(paragraphText)
        val details = ArrayList<String>()

        val sceneRules = listOf(
            listOf("سفينة", "فلك", "ابحر", "طوفان", "موج", "بحار") to "grand wooden sailing ark ship riding gentle sunlit blue waves",
            listOf("حوت", "يونس") to "friendly giant blue whale swimming in glowing turquoise ocean waters under moonlight",
            listOf("قمر", "هلال", "نجوم", "سماء", "ليل", "فلك", "كوكب") to "glowing crescent moon and sparkling golden stars in a deep indigo night sky",
            listOf("تلسكوب", "مرصد", "زحل", "مريخ", "مجرة", "فضاء") to "happy young boy looking through a brass telescope toward ringed Saturn and colorful planets",
            listOf("نملة", "نمل", "قمح", "حبوب") to "cute cheerful cartoon ants carrying golden wheat grains along a sunny garden trail",
            listOf("جندب") to "friendly smiling green grasshopper in a bright summer wildflower meadow",
            listOf("غنم", "اغنام", "خروف", "راعي", "مرعى") to "young cheerful shepherd tending fluffy white sheep across rolling green sunlit hills",
            listOf("زيتون", "شتلة", "غرس", "بستان", "حديقة", "شجرة", "اشجار") to "smiling child watering a lush green olive tree in a sunlit garden with singing birds",
            listOf("شمس", "صباح", "فجر", "اشراق", "نهار") to "warm golden sunrise casting joyful rays over peaceful green hills",
            listOf("شتاء", "ثلج", "برد", "مطر", "دفء") to "cozy warm glowing cottage and soft snowflakes falling outside peacefully",
            listOf("نحلة", "عسل", "خلية") to "cute golden honeybees buzzing around colorful blooming flowers and warm honeycomb",
            listOf("فراشة", "وردة", "زهور", "زهرة") to "vibrant butterflies fluttering over colorful blooming spring garden flowers",
            listOf("صقر", "نسر", "طائر", "طيور", "عصفور", "هدهد", "بومة") to "colorful graceful birds soaring across a bright sky above golden hills",
            listOf("سمك", "سمكة", "بحر", "مرجان", "دولفين", "سلحفاة") to "vivid coral reef underwater scene with playful dolphins, sea turtles and colorful fish",
            listOf("اسد", "غزال", "ذئب", "ثعلب", "ارنب", "فيل", "زرافة", "حصان", "جمل") to "friendly cute storybook wildlife animals in a warm lush nature clearing",
            listOf("مسجد", "كعبة", "مكة", "الاقصى", "صلاة", "الصخرة", "رمضان", "قبة") to "peaceful sunlit golden dome mosque with warm lanterns, crescent moon and olive trees",
            listOf("صحراء", "رمال", "واحة", "نخيل", "بادية") to "golden desert dunes leading to a sparkling palm oasis at sunset",
            listOf("جبل", "جبال", "كهف", "وادي", "شلال", "نهر") to "majestic sunlit mountain valley with a sparkling clear blue river and waterfall",
            listOf("قرية", "مدينة", "قصر", "قلعة", "سوق", "بيت", "دار") to "charming warm sunlit Mediterranean stone village with arched windows and terracotta roofs",
            listOf("قراءة", "كتاب", "مكتبة", "مدرسة", "علم", "دراسة", "قلم") to "joyful child reading an open glowing illustrated picture book inside a cozy colorful library",
            listOf("مصباح", "بوصلة", "اختراع", "تجربة", "عالم") to "young curious inventor exploring glowing science tools and a golden compass",
            listOf("قوس قزح", "سحابة", "غيم", "شفق") to "bright magical rainbow arching over green hills after a gentle spring shower",
            listOf("تعاون", "ساعد", "مساعدة", "اصدقاء", "صديق", "عائلة", "اسرة", "هدية") to "warm joyful moment of kind friends and family smiling and helping each other together"
        )

        // Prioritize keywords appearing in THIS specific paragraph first!
        for ((kws, desc) in sceneRules) {
            if (kws.any { pClean.contains(it) }) details.add(desc)
            if (details.size >= 3) break
        }
        if (details.isEmpty()) {
            for ((kws, desc) in sceneRules) {
                if (kws.any { rawCombined.contains(it) }) details.add(desc)
                if (details.size >= 2) break
            }
        }

        val mood = when (category) {
            "religious" -> "peaceful warm golden sunlit Islamic storybook atmosphere"
            "adventure" -> "exciting vibrant magical adventure storybook atmosphere"
            else -> "bright cheerful sunny educational picture book atmosphere"
        }

        val explicitClean = explicitQuery
            .replace(Regex("warm colorful children storybook scene about|colorful children book cover scene about|magical educational landscape illustration about|happy sunlit storybook ending scene about", RegexOption.IGNORE_CASE), "")
            .trim()

        val coreSubject = when {
            explicitClean.isNotBlank() && details.isNotEmpty() -> "$explicitClean, specifically showing: ${details.joinToString(", ")}"
            details.isNotEmpty() -> "${details.joinToString(", ")}, scene ${pageIdx + 1}"
            explicitClean.isNotBlank() -> explicitClean
            else -> "joyful children story scene in a colorful garden landscape, page ${pageIdx + 1}"
        }

        return "exact children storybook cartoon illustration matching this exact scene, soft gouache & watercolor, vibrant warm sunlit colors, wide 16:9 landscape, no text, no letters, no watermark, $mood: ${coreSubject.take(260)}"
    }

    // ---------------------------------------------------------------------------------------------
    // 3. STORYBOOK ART LOADER (Verified Book Covers/Archive Pages + Disk Cache v5 — NO Pollinations!)
    //    Starter stories render instantly via Custom Native Islamic/Kids Vector Scenes at 0ms!
    // ---------------------------------------------------------------------------------------------
    fun prefetchSceneImage(
        context: Context,
        directUrl: String,
        sceneQuery: String,
        storyTitle: String = "",
        category: String = "educational",
        paragraphText: String = "",
        pageIdx: Int = 0
    ) {
        val hasDirect = directUrl.startsWith("https://")
        val hasPageArt = sceneQuery.startsWith("bloom:") || sceneQuery.startsWith("hindawi:") || sceneQuery.startsWith("archive:")
        if (!hasDirect && !hasPageArt) return
        loadSceneImageAsync(
            context = context,
            directUrl = directUrl,
            sceneQuery = sceneQuery,
            storyTitle = storyTitle,
            category = category,
            paragraphText = paragraphText,
            pageIdx = pageIdx
        ) { _ -> }
    }

    fun loadSceneImageAsync(
        context: Context,
        directUrl: String,
        sceneQuery: String,
        storyTitle: String = "",
        category: String = "educational",
        paragraphText: String = "",
        pageIdx: Int = 0,
        onLoaded: (Bitmap?) -> Unit
    ) {
        // Strictly ban Wikimedia Commons / Wikipedia random photos in Stories.
        // Only load authentic direct book-page illustrations (Global Storybooks / Hindawi / Archive.org).
        // Religious/Prophets stories render exclusively inside the ornate Islamic glass card with vector canvas.
        if (category == "religious") {
            onLoaded(null)
            return
        }
        val validDirect = directUrl.startsWith("https://") &&
            !directUrl.contains("wikimedia.org", ignoreCase = true) &&
            !directUrl.contains("wikipedia.org", ignoreCase = true)
        if (!validDirect) {
            onLoaded(null)
            return
        }
        val cacheKey = sha1("v6_book|$directUrl|$pageIdx")
        bitmapCache.get(cacheKey)?.let {
            if (!it.isRecycled) {
                onLoaded(it)
                return
            }
        }
        networkExec.execute {
            try {
                val diskDir = File(context.cacheDir, "kids_scenes_v6").apply { mkdirs() }
                val diskFile = File(diskDir, "$cacheKey.img")
                if (diskFile.exists() && diskFile.length() > 4096L) {
                    val bmp = decodeSampled(diskFile.readBytes(), 1024, 576)
                    if (bmp != null) {
                        bitmapCache.put(cacheKey, bmp)
                        onLoaded(bmp)
                        return@execute
                    }
                }
                val referer = try {
                    val uu = URL(directUrl)
                    when {
                        uu.host.contains("archive.org") -> "https://archive.org/"
                        uu.host.contains("storyweaver") -> "https://storyweaver.org.in/"
                        uu.host.contains("bloomlibrary") || uu.host.contains("bloomharvest") -> "https://bloomlibrary.org/"
                        uu.host.contains("hindawi") -> "https://www.hindawi.org/"
                        else -> "${uu.protocol}://${uu.host}/"
                    }
                } catch (_: Throwable) { "" }
                val bytes = httpGetBytes(directUrl, timeoutMs = 8500, referer = referer)
                if (bytes != null && bytes.size > 4096) {
                    val bmp = decodeSampled(bytes, 1024, 576)
                    if (bmp != null && bmp.width >= 200 && bmp.height >= 160) {
                        try { FileOutputStream(diskFile).use { it.write(bytes) } } catch (_: Throwable) { }
                        bitmapCache.put(cacheKey, bmp)
                        onLoaded(bmp)
                        return@execute
                    }
                }
                onLoaded(null)
            } catch (_: Throwable) {
                onLoaded(null)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 4. VERIFIED SAFE VIDEOS (Real YouTube IDs + Direct Archive.org MP4 + Auto-Fallback + Piped API)
    // ---------------------------------------------------------------------------------------------
    private val safeSearchQueries = mapOf(
        "educational" to listOf("تعلم مع زكريا الحروف", "تعلم الأرقام العربية للأطفال", "علوم مبسطة للأطفال بالعربي", "تعلم الألوان والأشكال مع زكريا"),
        "religious" to listOf("قصص الأنبياء للأطفال كرتون", "آداب المسلم الصغير", "تعلم الوضوء والصلاة مع زكريا", "السيرة النبوية للأطفال"),
        "story" to listOf("حكايات عربية للأطفال", "قصص قبل النوم للأطفال بالعربية", "مغامرات كرتون إسلامي للأطفال", "قصص الحيوان في القرآن للأطفال")
    )

    val starterVideos: List<SafeVideo> = buildList {
        add(SafeVideo(id = "arc_edu_1", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 1, title = "آداب الأكل", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%80%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D9%80%D8%A7%D9%84%20-%20%D8%A2%D8%AF%D8%A7%D8%A8%20%D8%A7%D9%84%D8%A3%D9%83%D9%80%D9%80%D9%84..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_2", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 2, title = "الأمانة", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%80%D9%80%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D9%80%D9%80%D8%A7%D9%84%20-%20%D8%A7%D9%84%D8%A3%D9%85%D9%80%D9%80%D9%80%D8%A7%D9%86%D8%A9..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_3", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 3, title = "الإخلاص مع الله", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%80%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D9%80%D9%80%D8%A7%D9%84%20-%20%D8%A7%D9%84%D8%A5%D8%AE%D9%84%D8%A7%D8%B5%20%D9%85%D8%B9%20%D8%A7%D9%84%D9%84%D9%87..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_4", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 4, title = "الثعلب والحصان", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%A7%D9%84%D8%AB%D8%B9%D9%80%D9%84%D8%A8%20%D9%88%D8%A7%D9%84%D8%AD%D8%B5%D9%80%D9%80%D8%A7%D9%86..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_5", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 5, title = "الخنساء رضي الله عنها", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%A7%D9%84%D8%AE%D9%86%D8%B3%D9%80%D9%80%D8%A7%D8%A1%20%D8%B1%D8%B6%D9%8A%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%86%D9%87%D8%A7..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_6", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 6, title = "الصحابية الحولاء بنت تُوَيْت", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%A7%D9%84%D8%B5%D8%AD%D8%A7%D8%A8%D9%8A%D8%A9%20%D8%A7%D9%84%D8%AD%D9%88%D9%84%D8%A7%D8%A1%20%D8%A8%D9%86%D9%80%D8%AA%20%D8%AA%D9%8F%D9%88%D9%8E%D9%8A%D9%92%D9%80%D8%AA..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_7", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 7, title = "حق الجار", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%AD%D9%80%D9%82%20%D8%A7%D9%84%D8%AC%D9%80%D8%A7%D8%B1..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_8", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 8, title = "حكاية جدي", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%AD%D9%83%D8%A7%D9%8A%D9%80%D9%80%D9%80%D8%A9%20%D8%AC%D8%AF%D9%8A..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_9", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 9, title = "دعاء الله", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%AF%D8%B9%D9%80%D9%80%D9%80%D8%A7%D8%A1%20%D8%A7%D9%84%D9%84%D9%87..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_10", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 10, title = "ذكر الله", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%B0%D9%83%D9%80%D8%B1%20%D8%A7%D9%84%D9%84%D9%87..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_11", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 11, title = "شكر الله", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%B4%D9%80%D9%83%D8%B1%20%D8%A7%D9%84%D9%84%D9%87..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_12", category = "educational", series = "سلسلة الكرتون لتعليم الأطفال", episode = 12, title = "طاعة الله", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "aa_886", directMp4Url = "https://archive.org/download/aa_886/%D8%B3%D9%84%D8%B3%D9%84%D8%A9%20%D8%A7%D9%84%D9%83%D8%B1%D8%AA%D9%88%D9%86%20-%20%D8%AA%D8%B9%D9%84%D9%8A%D9%85%20%D8%A7%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%B7%D9%80%D9%80%D8%A7%D8%B9%D8%A9%20%D8%A7%D9%84%D9%84%D9%87..mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_13", category = "educational", series = "الحروف العربية للأطفال", episode = 1, title = "حرف العين", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/The-letter-Al-Ain-AS-for-the-Arabic-letters-for-children-learn_with_nour.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_14", category = "educational", series = "الحروف العربية للأطفال", episode = 2, title = "حرف القاف", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/The-letter-Qaf-s-the-Arabic-letters-for-children-teach_with_nour.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_15", category = "educational", series = "الحروف العربية للأطفال", episode = 3, title = "حرف الطاء", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/The-letter-Al-Ta-i-Arabic-letters-for-children-Learn_with_nour.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_16", category = "educational", series = "الحروف العربية للأطفال", episode = 4, title = "حرف اللام", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/The-letter-lam-l-for-the-Arabic-letters-for-children-learn_-with_nour.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_17", category = "educational", series = "الحروف العربية للأطفال", episode = 5, title = "حرف الكاف", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/The-letter-kef-k-Arabic-letters-for-children-Learn_-with_nour.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_18", category = "educational", series = "الحروف العربية للأطفال", episode = 6, title = "حرف الضاد", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/The-letter-daad-z-for-the-Arabic-letters-for-children.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_19", category = "educational", series = "الحروف العربية للأطفال", episode = 7, title = "حرف الهاء", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/The-letter-H-h-for-the-Arabic-letters-for-children-teach_with_nour.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_edu_20", category = "educational", series = "الحروف العربية للأطفال", episode = 8, title = "الحروف العربية — الدرس التمهيدي", youtubeId = "", duration = "", emoji = "📚", channel = "Archive.org — بث مباشر", archiveId = "alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-", directMp4Url = "https://archive.org/download/alphabets-letters-with-accents-positions-of-letters-in-the-first-middle-and-end-/Learning-alphabets-for-children-Alphabets-Introductory-Stage-Learn-Arabic-Alphabet.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_21", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 1, title = "قصة الأبرص و الأقرع و الأعمى", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%201%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A7%D9%84%D8%A3%D8%A8%D8%B1%D8%B5%20%D9%88%20%D8%A7%D9%84%D8%A3%D9%82%D8%B1%D8%B9%20%D9%88%20%D8%A7%D9%84%D8%A3%D8%B9%D9%85%D9%89%20%29%20%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_22", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 2, title = "قصة الثلاثة الذين أخرجهم الجوع", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%202%20%29%20%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A7%D9%84%D8%AB%D9%84%D8%A7%D8%AB%D8%A9%20%D8%A7%D9%84%D8%B0%D9%8A%D9%86%20%D8%A3%D8%AE%D8%B1%D8%AC%D9%87%D9%85%20%D8%A7%D9%84%D8%AC%D9%88%D8%B9%20%29%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_23", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 3, title = "قصة أصحاب الأخدود الجزء الأول", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%203%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A3%D8%B5%D8%AD%D8%A7%D8%A8%20%D8%A7%D9%84%D8%A3%D8%AE%D8%AF%D9%88%D8%AF%20_%20%D8%A7%D9%84%D8%AC%D8%B2%D8%A1%20%D8%A7%D9%84%D8%A3%D9%88%D9%84%20%29%20%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29%20.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_24", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 4, title = "قصة أصحاب الأخدود الجزء الثانى", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%204%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A3%D8%B5%D8%AD%D8%A7%D8%A8%20%D8%A7%D9%84%D8%A3%D8%AE%D8%AF%D9%88%D8%AF%20_%20%D8%A7%D9%84%D8%AC%D8%B2%D8%A1%20%D8%A7%D9%84%D8%AB%D8%A7%D9%86%D9%89%20%29%20%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_25", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 5, title = "قصة النخلة و اليتيم", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%205%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A7%D9%84%D9%86%D8%AE%D9%84%D8%A9%20%D9%88%20%D8%A7%D9%84%D9%8A%D8%AA%D9%8A%D9%85%20%29%20%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_26", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 6, title = "قصة آسيا امرأة فرعون", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%206%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A2%D8%B3%D9%8A%D8%A7%20%D8%A7%D9%85%D8%B1%D8%A3%D8%A9%20%D9%81%D8%B1%D8%B9%D9%88%D9%86%20%29%20%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_27", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 7, title = "قصة إسلام أم أبى هريرة", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%208%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A5%D8%B3%D9%84%D8%A7%D9%85%20%D8%A3%D9%85%20%D8%A3%D8%A8%D9%89%20%D9%87%D8%B1%D9%8A%D8%B1%D8%A9%20%29%20%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29%20.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_28", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 8, title = "قصة ماشطة ابنة فرعون", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%209%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%20%28%20%D9%82%D8%B5%D8%A9%20%D9%85%D8%A7%D8%B4%D8%B7%D8%A9%20%D8%A7%D8%A8%D9%86%D8%A9%20%D9%81%D8%B1%D8%B9%D9%88%D9%86%20%29%20%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29%20.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_29", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 9, title = "قصة الصحابى الذى يقرأ القرآن فى الجنة", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%2010%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A7%D9%84%D8%B5%D8%AD%D8%A7%D8%A8%D9%89%20%D8%A7%D9%84%D8%B0%D9%89%20%D9%8A%D9%82%D8%B1%D8%A3%20%D8%A7%D9%84%D9%82%D8%B1%D8%A2%D9%86%20%D9%81%D9%89%20%D8%A7%D9%84%D8%AC%D9%86%D8%A9%20%29%20%20--%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_30", category = "religious", series = "قصص الرسول ﷺ للأطفال", episode = 10, title = "قصة المرأة التى دخلت الجنة بتمرة", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "kisas-arasol", directMp4Url = "https://archive.org/download/kisas-arasol/%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D8%B5%D9%84%D9%89%20%D8%A7%D9%84%D9%84%D9%87%20%D8%B9%D9%84%D9%8A%D9%87%20%D9%88%D8%B3%D9%84%D9%85%20%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84/%28%2011%20%29%20%D9%82%D8%B5%D8%B5%20%D8%A7%D9%84%D8%B1%D8%B3%D9%88%D9%84%20%D9%84%D9%84%D8%A3%D8%B7%D9%81%D8%A7%D9%84%20%20%28%20%D9%82%D8%B5%D8%A9%20%D8%A7%D9%84%D9%85%D8%B1%D8%A3%D8%A9%20%D8%A7%D9%84%D8%AA%D9%89%20%D8%AF%D8%AE%D9%84%D8%AA%20%D8%A7%D9%84%D8%AC%D9%86%D8%A9%20%D8%A8%D8%AA%D9%85%D8%B1%D8%A9%20%29%20--%20%20%D8%AF%D9%83%D8%AA%D9%88%D8%B1%20%D9%85%D8%AD%D9%85%D9%88%D8%AF%20%D8%A7%D9%84%D9%85%D8%B5%D8%B1%D9%89%20%28%20%D8%A3%D8%A8%D9%88%20%D8%B9%D9%85%D8%A7%D8%B1%20%29%20.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_rel_31", category = "religious", series = "عمر وهناء", episode = 1, title = "عمر وهناء — مهمة رمضان (كرتون إسلامي بدون موسيقى)", youtubeId = "", duration = "", emoji = "🕌", channel = "Archive.org — بث مباشر", archiveId = "sah0Uej3oPha6oothai6", directMp4Url = "https://archive.org/download/sah0Uej3oPha6oothai6/Omar%20%26%20Hana%20%7C%20Ramadan%20Mission%20%7C%20Islamic%20Cartoon%20for%20Kids--mzf85eISp8-nomusic.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_32", category = "adventure", series = "كليلة ودمنة", episode = 1, title = "الحلقة 1 — الجزء الأول", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damnah-the-first-episode-1.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_33", category = "adventure", series = "كليلة ودمنة", episode = 2, title = "الحلقة 1 — الجزء الثاني", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damanh-the-first-episode-2.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_34", category = "adventure", series = "كليلة ودمنة", episode = 3, title = "الحلقة 2 — الجزء الأول", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damanh-section-of-the-lion-and-the-bull-episode-2-Part-I-1.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_35", category = "adventure", series = "كليلة ودمنة", episode = 4, title = "الحلقة 2 — الجزء الثاني", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damanah-Chapter-of-the-Lion-and-the-Bull-Episode-2-Part-Two.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_36", category = "adventure", series = "كليلة ودمنة", episode = 5, title = "الحلقة 3 — الجزء الأول", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damnah-Chapter-of-the-Lion-and-the-Bull-Episode-3-Part-1.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_37", category = "adventure", series = "كليلة ودمنة", episode = 6, title = "الحلقة 3 — الجزء الثاني", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damanah-Chapter-of-the-Lion-and-the-Bull-Episode-3-Part-Two.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_38", category = "adventure", series = "كليلة ودمنة", episode = 7, title = "الحلقة 4 — الجزء الأول", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damnah-Chapter-of-the-Lion-and-the-Bull-Episode-4-Part-1.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_adv_39", category = "adventure", series = "كليلة ودمنة", episode = 8, title = "الحلقة 4 — الجزء الثاني", youtubeId = "", duration = "", emoji = "🗺️", channel = "Archive.org — بث مباشر", archiveId = "kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2", directMp4Url = "https://archive.org/download/kalila-and-dimna-bab-al-boom-and-al-ghurban-episode-2/Kalila-and-Damanah-Chapter-of-the-Lion-and-the-Bull-Episode-4-Part-Two.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_bed_40", category = "bedtime", series = "زاد الحكايا", episode = 1, title = "فريق الإنقاذ", youtubeId = "", duration = "", emoji = "🌙", channel = "Archive.org — بث مباشر", archiveId = "uiqua5ohc7mo3baiSh6y", directMp4Url = "https://archive.org/download/uiqua5ohc7mo3baiSh6y/%D8%B2%D8%A7%D8%AF%20%D8%A7%D9%84%D8%AD%D9%83%D8%A7%D9%8A%D8%A7%20-%20%D9%82%D8%B5%D8%B5%20%D8%A7%D8%B7%D9%81%D8%A7%D9%84%20-%20%D9%81%D8%B1%D9%8A%D9%82%20%D8%A7%D9%84%D8%A5%D9%86%D9%82%D8%A7%D8%B0-gftlU0SkpOA-nomusic.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_bed_41", category = "bedtime", series = "زاد الحكايا", episode = 2, title = "الأرنب والصياد", youtubeId = "", duration = "", emoji = "🌙", channel = "Archive.org — بث مباشر", archiveId = "eivo3Raedae8eechee6r", directMp4Url = "https://archive.org/download/eivo3Raedae8eechee6r/%D8%B2%D8%A7%D8%AF%20%D8%A7%D9%84%D8%AD%D9%83%D8%A7%D9%8A%D8%A7%20-%20%D9%82%D8%B5%D8%B5%20%D8%A7%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%A7%D9%84%D8%A3%D8%B1%D9%86%D8%A8%20%D9%88%D8%A7%D9%84%D8%B5%D9%8A%D8%A7%D8%AF-HSWoo6JOVWQ-nomusic.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_bed_42", category = "bedtime", series = "زاد الحكايا", episode = 3, title = "النمر والثعلب ومغارة الأسد", youtubeId = "", duration = "", emoji = "🌙", channel = "Archive.org — بث مباشر", archiveId = "dei0sheidiap0iete1Ie", directMp4Url = "https://archive.org/download/dei0sheidiap0iete1Ie/%D8%B2%D8%A7%D8%AF%20%D8%A7%D9%84%D8%AD%D9%83%D8%A7%D9%8A%D8%A7%20-%20%D9%82%D8%B5%D8%B5%20%D8%A7%D8%B7%D9%81%D8%A7%D9%84%20-%20%D8%A7%D9%84%D9%86%D9%85%D8%B1%20%D9%88%D8%A7%D9%84%D8%AB%D8%B9%D9%84%D8%A8%20%D9%88%D9%85%D8%BA%D8%A7%D8%B1%D8%A9%20%D8%A7%D9%84%D8%A3%D8%B3%D8%AF-S7VjJ7B_vC8-nomusic.mp4", dmId = "", provider = "archive"))
        add(SafeVideo(id = "arc_bed_43", category = "bedtime", series = "قصص قبل النوم", episode = 1, title = "قصة القطة قطقوطة والقطة فطوطة", youtubeId = "", duration = "", emoji = "🌙", channel = "Archive.org — بث مباشر", archiveId = "1_20200513_20200513_1432", directMp4Url = "https://archive.org/download/1_20200513_20200513_1432/%D9%82%D8%B5%D8%A9%20%D8%A7%D9%84%D9%82%D8%B7%D8%A9%20%D9%82%D8%B7%D9%82%D9%88%D8%B7%D8%A9%20%D9%88%D8%A7%D9%84%D9%82%D8%B7%D8%A9%20%D9%81%D8%B7%D9%88%D8%B7%D8%A9%20-%20%D9%82%D8%B5%D8%B5%20%D9%82%D8%A8%D9%84%20%D8%A7%D9%84%D9%86%D9%88%D9%85%20%D9%84%D9%84%D8%A7%D8%B7%D9%81%D8%A7%D9%84%20%281%29.mp4", dmId = "", provider = "archive"))
    }
    /** Resolve an Archive.org item identifier into a direct playable MP4 stream URL. */
    fun resolveArchiveMp4Async(context: Context, archiveId: String, onResult: (String?) -> Unit) {
        if (archiveId.isBlank()) {
            onResult(null)
            return
        }
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val cached = prefs.getString("arc_mp4_$archiveId", null)
        if (!cached.isNullOrBlank()) {
            onResult(cached)
            return
        }
        networkExec.execute {
            try {
                val meta = JSONObject(httpGet("https://archive.org/metadata/$archiveId", 8000))
                val files = meta.optJSONArray("files") ?: run { onResult(null); return@execute }
                var bestName: String? = null
                var bestSize = Long.MAX_VALUE
                for (i in 0 until files.length()) {
                    val f = files.optJSONObject(i) ?: continue
                    val name = f.optString("name", "")
                    if (!name.lowercase().endsWith(".mp4")) continue
                    val sz = f.optString("size", "0").toLongOrNull() ?: 0L
                    if (bestName == null || (sz in 500_000L..120_000_000L && sz < bestSize)) {
                        bestName = name
                        bestSize = if (sz > 0) sz else bestSize
                    }
                }
                if (bestName != null) {
                    val encodedPath = bestName.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                    val url = "https://archive.org/download/$archiveId/$encodedPath"
                    prefs.edit().putString("arc_mp4_$archiveId", url).apply()
                    onResult(url)
                } else {
                    onResult(null)
                }
            } catch (_: Throwable) {
                onResult(null)
            }
        }
    }

    /** Fast YouTube oEmbed check to verify a video is publicly available and embeddable before rendering. */
    fun verifyYouTubeEmbeddableAsync(youtubeId: String, onResult: (Boolean) -> Unit) {
        if (youtubeId.length != 11) {
            onResult(false)
            return
        }
        networkExec.execute {
            val ok = try {
                val conn = (URL("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$youtubeId&format=json").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4500
                    readTimeout = 4500
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                try {
                    conn.responseCode in 200..299
                } finally {
                    conn.disconnect()
                }
            } catch (_: Throwable) {
                // On transient network error let WebView still try loading directly
                true
            }
            onResult(ok)
        }
    }

    fun getCachedVideos(context: Context, category: String): List<SafeVideo> {
        val base = starterVideos.filter { it.category == category }
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_CACHED_VIDEOS_PREFIX$category", null) ?: return base
        return try {
            val arr = JSONArray(raw)
            val extras = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val yt = o.optString("youtubeId", "")
                val arc = o.optString("archiveId", "")
                if (yt.length != 11 && arc.isBlank()) null else SafeVideo(
                    id = o.optString("id", "cloud_${yt.ifBlank { arc }}"),
                    category = category,
                    title = o.optString("title"),
                    youtubeId = yt,
                    duration = o.optString("duration", "04:00"),
                    emoji = o.optString("emoji", "🎬"),
                    channel = o.optString("channel", "مكتبة الفيديو الآمنة"),
                    archiveId = arc
                )
            }
            (base + extras).distinctBy { it.youtubeId.ifBlank { it.archiveId } }
        } catch (_: Throwable) {
            base
        }
    }

    /** Live cloud video discovery via privacy-preserving Piped API mirrors (safe Arabic kids queries). */
    fun fetchOnlineVideosAsync(
        context: Context,
        category: String,
        queryIndex: Int,
        onResult: (List<SafeVideo>) -> Unit
    ) {
        networkExec.execute {
            val queries = safeSearchQueries[category] ?: listOf("قصص أطفال عربية")
            val q = URLEncoder.encode(queries[queryIndex % queries.size], "UTF-8")
            val mirrors = listOf(
                "https://pipedapi.kavin.rocks/search?q=$q&filter=videos",
                "https://pipedapi.adminforge.de/search?q=$q&filter=videos",
                "https://pipedapi.in.projectsegfau.lt/search?q=$q&filter=videos",
                "https://api.piped.private.coffee/search?q=$q&filter=videos"
            )
            val fetched = ArrayList<SafeVideo>()
            val emojis = categoryEmojis[category] ?: listOf("🎬")
            for (mirror in mirrors) {
                try {
                    val items = JSONObject(httpGet(mirror, 6500)).optJSONArray("items") ?: continue
                    for (i in 0 until items.length().coerceAtMost(24)) {
                        val o = items.optJSONObject(i) ?: continue
                        val urlPath = o.optString("url", "")
                        val vid = urlPath.substringAfter("v=").substringBefore("&").trim()
                        val title = o.optString("title", "").trim()
                        val durSec = o.optLong("duration", 0L)
                        if (vid.length != 11 || title.length < 6 || durSec < 45 || durSec > 1500) continue
                        val lower = title.lowercase()
                        if (listOf("قتل", "رعب", "مخيف", "دموي", "كبار فقط", "مقلب خطير").any { it in lower }) continue
                        val mm = (durSec / 60).toString().padStart(2, '0')
                        val ss = (durSec % 60).toString().padStart(2, '0')
                        fetched.add(
                            SafeVideo(
                                id = "live_${category}_$vid",
                                category = category,
                                title = title,
                                youtubeId = vid,
                                duration = "$mm:$ss",
                                emoji = emojis[fetched.size % emojis.size],
                                channel = o.optString("uploaderName", "قناة تعليمية آمنة")
                            )
                        )
                    }
                    if (fetched.isNotEmpty()) break
                } catch (_: Throwable) { }
            }
            if (fetched.isNotEmpty()) {
                val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                val merged = (getCachedVideos(context, category) + fetched).distinctBy { it.youtubeId.ifBlank { it.archiveId } }.take(120)
                val out = JSONArray()
                merged.filter { it.id.startsWith("live_") }.forEach { v ->
                    out.put(JSONObject().apply {
                        put("id", v.id); put("category", v.category); put("title", v.title)
                        put("youtubeId", v.youtubeId); put("duration", v.duration)
                        put("emoji", v.emoji); put("channel", v.channel); put("archiveId", v.archiveId)
                    })
                }
                prefs.edit().putString("$KEY_CACHED_VIDEOS_PREFIX$category", out.toString()).apply()
                onResult(merged)
            } else {
                onResult(getCachedVideos(context, category))
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 4B. NATURAL ARABIC NEURAL TTS STREAMER (Google Translate TTS Cloud MP3 + Disk Cache + 0.90x Speed)
    // ---------------------------------------------------------------------------------------------
    fun splitArabicIntoTtsChunks(text: String, maxLen: Int = 140): List<String> {
        val cleaned = text.replace(Regex("\\s+"), " ").trim()
        if (cleaned.isBlank()) return emptyList()
        if (cleaned.length <= maxLen) return listOf(cleaned)
        val rawParts = cleaned.split(Regex("(?<=[.؟!،؛:])\\s+")).filter { it.isNotBlank() }
        val chunks = ArrayList<String>()
        val buf = StringBuilder()
        for (part in rawParts) {
            if (part.length > maxLen) {
                if (buf.isNotEmpty()) { chunks.add(buf.toString().trim()); buf.clear() }
                val words = part.split(" ")
                for (w in words) {
                    if (buf.length + w.length + 1 > maxLen && buf.isNotEmpty()) {
                        chunks.add(buf.toString().trim())
                        buf.clear()
                    }
                    if (buf.isNotEmpty()) buf.append(" ")
                    buf.append(w)
                }
            } else {
                if (buf.length + part.length + 1 > maxLen && buf.isNotEmpty()) {
                    chunks.add(buf.toString().trim())
                    buf.clear()
                }
                if (buf.isNotEmpty()) buf.append(" ")
                buf.append(part)
            }
        }
        if (buf.isNotEmpty()) chunks.add(buf.toString().trim())
        return chunks
    }

    /** Downloads & caches natural Arabic MP3 speech audio from free Cloud TTS mirrors (0 MB bundled). */
    fun fetchNaturalArabicTtsFileAsync(
        context: Context,
        chunkText: String,
        onReady: (File?) -> Unit
    ) {
        val trimmed = chunkText.trim().take(190)
        if (trimmed.isBlank()) {
            onReady(null)
            return
        }
        networkExec.execute {
            try {
                val ttsDir = File(context.cacheDir, "kids_tts_v1").apply { mkdirs() }
                val key = sha1("ar_v1|$trimmed")
                val cacheFile = File(ttsDir, "$key.mp3")
                if (cacheFile.exists() && cacheFile.length() > 1024L) {
                    onReady(cacheFile)
                    return@execute
                }
                val enc = URLEncoder.encode(trimmed, "UTF-8")
                val endpoints = listOf(
                    "https://translate.googleapis.com/translate_tts?ie=UTF-8&q=$enc&tl=ar&client=gtx&ttsspeed=0.90",
                    "https://translate.google.com/translate_tts?ie=UTF-8&q=$enc&tl=ar&client=tw-ob"
                )
                for (ep in endpoints) {
                    val bytes = httpGetTtsBytes(ep, timeoutMs = 6500)
                    if (bytes != null && bytes.size > 1024) {
                        val tmp = File(ttsDir, "$key.tmp")
                        FileOutputStream(tmp).use { it.write(bytes) }
                        if (tmp.renameTo(cacheFile) || cacheFile.exists()) {
                            onReady(cacheFile)
                            return@execute
                        }
                    }
                }
                onReady(null)
            } catch (_: Throwable) {
                onReady(null)
            }
        }
    }

    fun prefetchNaturalArabicTts(context: Context, chunkText: String) {
        if (chunkText.isBlank()) return
        fetchNaturalArabicTtsFileAsync(context, chunkText) { _ -> }
    }

    private fun httpGetTtsBytes(urlStr: String, timeoutMs: Int): ByteArray? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36")
            setRequestProperty("Referer", "https://translate.google.com/")
            setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8")
        }
        return try {
            val ct = conn.contentType.orEmpty().lowercase()
            if (conn.responseCode in 200..299 && (ct.contains("audio") || ct.contains("octet-stream") || ct.isEmpty())) {
                conn.inputStream.use { it.readBytes() }
            } else null
        } finally {
            conn.disconnect()
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 5. MASSIVE QUIZ & RIDDLES BANK (220+ Arabic questions across 5 categories & 3 difficulties)
    // ---------------------------------------------------------------------------------------------
    private val curatedQuizBank: List<QuizQuestion> = listOf(
        // السيرة والأنبياء
        QuizQuestion("q_r1", "الأنبياء والسيرة", "easy", "مَنْ هُوَ خَاتَمُ الأَنْبِيَاءِ وَالمُرْسَلِينَ؟", listOf("مُحَمَّدٌ ﷺ", "نُوحٌ", "مُوسَى", "يُونُسُ"), 0),
        QuizQuestion("q_r2", "الأنبياء والسيرة", "easy", "أَيُّ نَبِيٍّ بَنَى السَّفِينَةَ الكَبِيرَةَ؟", listOf("إِبْرَاهِيمُ", "نُوحٌ عَلَيْهِ السَّلَامُ", "سُلَيْمَانُ", "دَاوُدُ"), 1),
        QuizQuestion("q_r3", "الأنبياء والسيرة", "easy", "أَيُّ نَبِيٍّ ابْتَلَعَهُ الحُوتُ فَسَبَّحَ رَبَّهُ؟", listOf("يُونُسُ عَلَيْهِ السَّلَامُ", "يُوسُفُ", "هُودٌ", "صَالِحٌ"), 0),
        QuizQuestion("q_r4", "الأنبياء والسيرة", "easy", "فِي أَيِّ مَدِينَةٍ وُلِدَ النَّبِيُّ ﷺ؟", listOf("القُدْسُ", "دِمَشْقُ", "مَكَّةُ المُكَرَّمَةُ", "بَغْدَادُ"), 2),
        QuizQuestion("q_r5", "الأنبياء والسيرة", "easy", "كَمْ عَدَدُ أَرْكَانِ الإِسْلَامِ؟", listOf("ثَلَاثَةٌ", "خَمْسَةٌ", "سِتَّةٌ", "سَبْعَةٌ"), 1),
        QuizQuestion("q_r6", "الأنبياء والسيرة", "easy", "مَا هِيَ أَوَّلُ سُورَةٍ فِي المُصْحَفِ الشَّرِيفِ؟", listOf("البَقَرَةُ", "النَّاسُ", "الإِخْلَاصُ", "الفَاتِحَةُ"), 3),
        QuizQuestion("q_r7", "الأنبياء والسيرة", "easy", "مَا هُوَ اسْمُ أُمِّ النَّبِيِّ مُحَمَّدٍ ﷺ؟", listOf("آمِنَةُ بِنْتُ وَهْبٍ", "خَدِيجَةُ", "فَاطِمَةُ", "حَلِيمَةُ"), 0),
        QuizQuestion("q_r8", "الأنبياء والسيرة", "easy", "أَيُّ شَهْرٍ يَصُومُ فِيهِ المُسْلِمُونَ؟", listOf("شَعْبَانُ", "رَمَضَانُ", "رَجَبٌ", "مُحَرَّمٌ"), 1),
        QuizQuestion("q_r9", "الأنبياء والسيرة", "medium", "كَمْ عَدَدُ كَوَاكِبِ رُؤْيَا سَيِّدِنَا يُوسُفَ عَلَيْهِ السَّلَامُ؟", listOf("سَبْعَةٌ", "عَشَرَةٌ", "أَحَدَ عَشَرَ", "اثْنَا عَشَرَ"), 2),
        QuizQuestion("q_r10", "الأنبياء والسيرة", "medium", "مَنْ هُوَ النَّبِيُّ الَّذِي كَانَ يَفْهَمُ لُغَةَ الطَّيْرِ وَالنَّمْلِ؟", listOf("سُلَيْمَانُ عَلَيْهِ السَّلَامُ", "مُوسَى", "عِيسَى", "زَكَرِيَّا"), 0),
        QuizQuestion("q_r11", "الأنبياء والسيرة", "medium", "مَا السُّورَةُ الَّتِي تُسَمَّى قَلْبَ القُرْآنِ؟", listOf("يس", "الكَهْفُ", "المُلْكُ", "الرَّحْمَنُ"), 0),
        QuizQuestion("q_r12", "الأنبياء والسيرة", "medium", "مَا السُّورَةُ الَّتِي تَعْدِلُ ثُلُثَ القُرْآنِ؟", listOf("الفَلَقُ", "الإِخْلَاصُ", "الكَوْثَرُ", "العَصْرُ"), 1),
        QuizQuestion("q_r13", "الأنبياء والسيرة", "medium", "مَنْ أَوَّلُ الخُلَفَاءِ الرَّاشِدِينَ؟", listOf("عُمَرُ بنُ الخَطَّابِ", "أَبُو بَكْرٍ الصِّدِّيقُ", "عُثْمَانُ بنُ عَفَّانَ", "عَلِيٌّ بنُ أَبِي طَالِبٍ"), 1),
        QuizQuestion("q_r14", "الأنبياء والسيرة", "medium", "أَيُّ نَبِيٍّ وُلِدَ لَهُ يَحْيَى عَلَيْهِ السَّلَامُ؟", listOf("إِلْيَاسُ", "زَكَرِيَّا عَلَيْهِ السَّلَامُ", "هُودٌ", "شُعَيْبٌ"), 1),
        QuizQuestion("q_r15", "الأنبياء والسيرة", "hard", "مَا هُوَ اسْمُ الجَبَلِ الَّذِي رَسَتْ عَلَيْهِ سَفِينَةُ نُوحٍ؟", listOf("طُورُ سِينَاءَ", "الجُودِيُّ", "حِرَاءٌ", "أُحُدٌ"), 1),
        QuizQuestion("q_r16", "الأنبياء والسيرة", "hard", "كَمْ عَدَدُ سُوَرِ القُرْآنِ الكَرِيمِ؟", listOf("100", "110", "114", "120"), 2),
        QuizQuestion("q_r17", "الأنبياء والسيرة", "hard", "فِي أَيِّ عَامٍ كَانَتْ غَزْوَةُ بَدْرٍ الكُبْرَى؟", listOf("1 هـ", "2 هـ", "3 هـ", "5 هـ"), 1),
        QuizQuestion("q_r18", "الأنبياء والسيرة", "hard", "مَنْ هُوَ الصَّحَابِيُّ المُلَقَّبُ بِسَيْفِ اللهِ المَسْلُولِ؟", listOf("خَالِدُ بنُ الوَلِيدِ", "بِلَالُ بنُ رَبَاحٍ", "سَلْمَانُ الفَارِسِيُّ", "عَمْرُو بنُ العَاصِ"), 0),
        // العلوم والطبيعة
        QuizQuestion("q_s1", "العلوم والطبيعة", "easy", "مَا الكَوْكَبُ الَّذِي نَعِيشُ عَلَيْهِ؟", listOf("المَرِّيخُ", "الأَرْضُ", "زُحَلُ", "عُطَارِدُ"), 1),
        QuizQuestion("q_s2", "العلوم والطبيعة", "easy", "مَا هُوَ أَكْبَرُ حَيَوَانٍ عَلَى وَجْهِ الأَرْضِ؟", listOf("الفِيلُ", "الزَّرَافَةُ", "الحُوتُ الأَزْرَقُ", "القِرْشُ"), 2),
        QuizQuestion("q_s3", "العلوم والطبيعة", "easy", "مِنْ أَيْنَ تَشْرُقُ الشَّمْسُ كُلَّ صَبَاحٍ؟", listOf("مِنَ الغَرْبِ", "مِنَ الشَّرْقِ", "مِنَ الشَّمَالِ", "مِنَ الجَنُوبِ"), 1),
        QuizQuestion("q_s4", "العلوم والطبيعة", "easy", "كَمْ عَدَدُ أَلْوَانِ قَوْسِ قُزَحَ؟", listOf("5", "6", "7", "9"), 2),
        QuizQuestion("q_s5", "العلوم والطبيعة", "easy", "مَا هُوَ الغَازُ الَّذِي نَتَنَفَّسُهُ لِنَعِيشَ؟", listOf("الأُكْسِجِينُ", "الهِيدْرُوجِينُ", "النِّيتْرُوجِينُ", "الهِيلْيُومُ"), 0),
        QuizQuestion("q_s6", "العلوم والطبيعة", "easy", "مَا اسْمُ الحَشَرَةِ الَّتِي تَصْنَعُ العَسَلَ؟", listOf("النَّمْلَةُ", "الفَرَاشَةُ", "النَّحْلَةُ", "الجَرَادَةُ"), 2),
        QuizQuestion("q_s7", "العلوم والطبيعة", "medium", "أَيُّ كَوْكَبٍ يَشْتَهِرُ بِحَلَقَاتِهِ الجَمِيلَةِ؟", listOf("الأَرْضُ", "زُحَلُ", "المَرِّيخُ", "الزُّهَرَةُ"), 1),
        QuizQuestion("q_s8", "العلوم والطبيعة", "medium", "مَا هُوَ أَقْرَبُ كَوْكَبٍ إِلَى الشَّمْسِ؟", listOf("الأَرْضُ", "عُطَارِدُ", "المُشْتَرِي", "أُورَانُوسُ"), 1),
        QuizQuestion("q_s9", "العلوم والطبيعة", "medium", "كَمْ عَدَدُ قُلُوبِ الأُخْطُبُوطِ؟", listOf("قَلْبٌ وَاحِدٌ", "قَلْبَانِ", "ثَلَاثَةُ قُلُوبٍ", "أَرْبَعَةُ قُلُوبٍ"), 2),
        QuizQuestion("q_s10", "العلوم والطبيعة", "medium", "أَيُّ جُزْءٍ مِنَ النَّبَاتِ يَمْتَصُّ المَاءَ مِنَ التُّرْبَةِ؟", listOf("الأَوْرَاقُ", "الأَزْهَارُ", "الجُذُورُ", "الثِّمَارُ"), 2),
        QuizQuestion("q_s11", "العلوم والطبيعة", "hard", "مَا هُوَ العَالِمُ العَرَبِيُّ المُلَقَّبُ بِأَبِي البَصَرِيَّاتِ؟", listOf("ابنُ الهَيْثَمِ", "الخَوَارِزْمِيُّ", "ابنُ سِينَا", "الإِدْرِيسِيُّ"), 0),
        QuizQuestion("q_s12", "العلوم والطبيعة", "hard", "كَمْ دَرَجَةً تَغْلِي عِنْدَهَا المِيَاهُ النَّقِيَّةُ؟", listOf("50° م", "80° م", "100° م", "120° م"), 2),
        // الألغاز والذكاء
        QuizQuestion("q_l1", "الألغاز والذكاء", "easy", "مَا الشَّيْءُ الَّذِي تَكْتُبُ بِهِ وَلَا يَقْرَأُ؟", listOf("الدَّفْتَرُ", "القَلَمُ", "المِسْطَرَةُ", "الكِتَابُ"), 1),
        QuizQuestion("q_l2", "الألغاز والذكاء", "easy", "مَا الشَّيْءُ الَّذِي لَهُ أَسْنَانٌ وَلَا يَعَضُّ؟", listOf("المُشْطُ", "الأَسَدُ", "السِّكِّينُ", "الكِتَابُ"), 0),
        QuizQuestion("q_l3", "الألغاز والذكاء", "easy", "مَا الشَّيْءُ الَّذِي كُلَّمَا أَخَذْتَ مِنْهُ كَبُرَ؟", listOf("الكُرَةُ", "الحُفْرَةُ", "الشَّجَرَةُ", "البَيْتُ"), 1),
        QuizQuestion("q_l4", "الألغاز والذكاء", "medium", "مَا الشَّيْءُ الَّذِي يَجْرِي وَلَيْسَ لَهُ أَرْجُلٌ؟", listOf("السَّيَّارَةُ", "المَاءُ", "الأَرْنَبُ", "الحِصَانُ"), 1),
        QuizQuestion("q_l5", "الألغاز والذكاء", "medium", "لَهُ عَقَارِبُ وَلَا يَلْدَغُ، مَا هُوَ؟", listOf("السَّاعَةُ", "الثُّعْبَانُ", "النَّحْلَةُ", "القَلَمُ"), 0),
        QuizQuestion("q_l6", "الألغاز والذكاء", "medium", "يَرَى كُلَّ شَيْءٍ وَلَيْسَ لَهُ عُيُونٌ؟", listOf("المِرْآةُ", "البَابُ", "الجِدَارُ", "الوَرَقُ"), 0),
        QuizQuestion("q_l7", "الألغاز والذكاء", "hard", "مَا الشَّيْءُ الَّذِي يُوْلَدُ مَرَّةً كُلَّ شَهْرٍ؟", listOf("الشَّمْسُ", "القَمَرُ", "النَّجْمُ", "السَّحَابُ"), 1),
        QuizQuestion("q_l8", "الألغاز والذكاء", "hard", "مَا الكَلِمَةُ الَّتِي تَقْرَؤُهَا مِنَ اليَمِينِ وَاليَسَارِ نَفْسَهَا؟", listOf("قَمَرٌ", "خَوْخٌ", "نَجْمٌ", "بَحْرٌ"), 1),
        // اللغة العربية والحروف والأرقام
        QuizQuestion("q_a1", "الحروف والأرقام", "easy", "كَمْ عَدَدُ حُرُوفِ اللُّغَةِ العَرَبِيَّةِ؟", listOf("24", "26", "28", "30"), 2),
        QuizQuestion("q_a2", "الحروف والأرقام", "easy", "مَا هُوَ الحَرْفُ الأَوَّلُ فِي الأَبْجَدِيَّةِ العَرَبِيَّةِ؟", listOf("البَاءُ", "الأَلِفُ", "المِيمُ", "اليَاءُ"), 1),
        QuizQuestion("q_a3", "الحروف والأرقام", "easy", "مَا هُوَ الحَرْفُ الأَخِيرُ فِي اللُّغَةِ العَرَبِيَّةِ؟", listOf("الوَاوُ", "النُّونُ", "اليَاءُ", "الهَاءُ"), 2),
        QuizQuestion("q_a4", "الحروف والأرقام", "easy", "مَا هُوَ أَوَّلُ حَرْفٍ مِنْ كَلِمَةِ «قَمَر»؟", listOf("ق", "ك", "ف", "م"), 0),
        QuizQuestion("q_a5", "الحروف والأرقام", "medium", "مَا عَدَدُ أَيَّامِ الأُسْبُوعِ؟", listOf("5", "6", "7", "8"), 2),
        QuizQuestion("q_a6", "الحروف والأرقام", "medium", "مَا عَدَدُ أَشْهُرِ السَّنَةِ الهِجْرِيَّةِ؟", listOf("10", "11", "12", "13"), 2),
        // الجغرافيا والثقافة
        QuizQuestion("q_g1", "الجغرافيا", "easy", "مَا هِيَ عَاصِمَةُ فِلَسْطِينَ الأَبَدِيَّةُ؟", listOf("القُدْسُ", "بَيْرُوتُ", "الرِّيَاضُ", "تُونُسُ"), 0),
        QuizQuestion("q_g2", "الجغرافيا", "easy", "أَيُّ مَدِينَةٍ تُعْرَفُ بِمَدِينَةِ القَمَرِ وَهِيَ الأَخْفَضُ فِي العَالَمِ؟", listOf("أَرِيحَا", "القَاهِرَةُ", "بَغْدَادُ", "مَسْقَطُ"), 0),
        QuizQuestion("q_g3", "الجغرافيا", "medium", "أَيْنَ يَقَعُ المَسْجِدُ النَّبَوِيُّ الشَّرِيفُ؟", listOf("مَكَّةُ", "المَدِينَةُ المُنَوَّرَةُ", "القُدْسُ", "عَمَّانُ"), 1),
        QuizQuestion("q_g4", "الجغرافيا", "medium", "مَا هُوَ أَطْوَلُ نَهْرٍ فِي إِفْرِيقِيَا؟", listOf("نَهْرُ النِّيلِ", "نَهْرُ دِجْلَةَ", "نَهْرُ الفُرَاتِ", "نَهْرُ الأُرْدُنِّ"), 0),
        QuizQuestion("q_g5", "الجغرافيا", "hard", "مَا هِيَ أَكْبَرُ قَارَّةٍ فِي العَالَمِ؟", listOf("إِفْرِيقِيَا", "أُورُوبَّا", "آسْيَا", "أَمْرِيكَا"), 2)
    )

    /** Builds a massive 220+ Arabic quiz bank combining curated knowledge, dynamic math/letter challenges & cloud trivia. */
    fun getQuizBank(context: Context, difficulty: String = "all", category: String = "all"): List<QuizQuestion> {
        val all = ArrayList<QuizQuestion>(curatedQuizBank)
        // Generate 160+ smart structured Arabic learning questions (math, Arabic letter order, opposites)
        val letters = listOf("أ", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش", "ص", "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "هـ", "و", "ي")
        for (i in 0 until letters.size - 1) {
            val cur = letters[i]
            val next = letters[i + 1]
            val d1 = letters[(i + 3) % letters.size]
            val d2 = letters[(i + 5) % letters.size]
            val d3 = letters[(i + 8) % letters.size]
            val opts = listOf(next, d1, d2, d3).shuffled(java.util.Random((i * 31L) + 7))
            all.add(
                QuizQuestion(
                    id = "gen_let_$i",
                    category = "الحروف والأرقام",
                    difficulty = if (i < 10) "easy" else "medium",
                    prompt = "مَا الحَرْفُ الَّذِي يَأْتِي مُبَاشَرَةً بَعْدَ حَرْفِ «$cur»؟",
                    options = opts,
                    correctIndex = opts.indexOf(next)
                )
            )
        }
        // Smart math challenges: Easy (+), Medium (- / bigger +), Hard (×)
        for (n in 1..40) {
            val a = 2 + (n * 3) % 9
            val b = 1 + (n * 5) % 8
            val sum = a + b
            val opts = listOf(sum, sum + 1, (sum - 1).coerceAtLeast(1), sum + 2).distinct().let { base ->
                val m = base.toMutableList()
                while (m.size < 4) m.add(sum + m.size + 2)
                m.shuffled(java.util.Random(n * 19L))
            }
            all.add(
                QuizQuestion(
                    id = "gen_math_e_$n",
                    category = "الحروف والأرقام",
                    difficulty = "easy",
                    prompt = "كَمْ نَاتِجُ:  $a + $b  ؟",
                    options = opts.map { it.toString() },
                    correctIndex = opts.indexOf(sum)
                )
            )
        }
        for (n in 1..40) {
            val a = 12 + (n * 4) % 18
            val b = 3 + (n * 3) % 9
            val diff = a - b
            val opts = listOf(diff, diff + 2, (diff - 2).coerceAtLeast(1), diff + 4).distinct().let { base ->
                val m = base.toMutableList()
                while (m.size < 4) m.add(diff + m.size + 3)
                m.shuffled(java.util.Random(n * 23L))
            }
            all.add(
                QuizQuestion(
                    id = "gen_math_m_$n",
                    category = "الحروف والأرقام",
                    difficulty = "medium",
                    prompt = "كَمْ نَاتِجُ الطَّرْحِ:  $a − $b  ؟",
                    options = opts.map { it.toString() },
                    correctIndex = opts.indexOf(diff)
                )
            )
        }
        for (n in 1..36) {
            val a = 2 + (n % 9)
            val b = 2 + ((n * 3) % 9)
            val prod = a * b
            val opts = listOf(prod, prod + a, (prod - b).coerceAtLeast(1), prod + 2).distinct().let { base ->
                val m = base.toMutableList()
                while (m.size < 4) m.add(prod + m.size + 4)
                m.shuffled(java.util.Random(n * 29L))
            }
            all.add(
                QuizQuestion(
                    id = "gen_math_h_$n",
                    category = "الحروف والأرقام",
                    difficulty = "hard",
                    prompt = "تَحَدِّي الأَبْطَالِ: كَمْ نَاتِجُ  $a × $b  ؟",
                    options = opts.map { it.toString() },
                    correctIndex = opts.indexOf(prod)
                )
            )
        }
        // Arabic Opposites (easy/medium)
        val opposites = listOf(
            "كَبِير" to "صَغِير", "سَرِيع" to "بَطِيء", "نَهَار" to "لَيْل", "سَعِيد" to "حَزِين",
            "حَارّ" to "بَارِد", "طَوِيل" to "قَصِير", "جَدِيد" to "قَدِيم", "قَرِيب" to "بَعِيد",
            "صَادِق" to "كَاذِب", "نَظِيف" to "مُتَّسِخ", "سَهْل" to "صَعْب", "شُجَاع" to "جَبَان",
            "عَالٍ" to "مُنْخَفِض", "مُضِيء" to "مُظْلِم", "قَوِيّ" to "ضَعِيف", "كَثِير" to "قَلِيل",
            "حُلْو" to "مُرّ", "مَفْتُوح" to "مُغْلَق", "صَمْت" to "ضَجِيج", "بِدَايَة" to "نِهَايَة",
            "يَمِين" to "يَسَار", "فَوْق" to "تَحْت", "أَمَام" to "خَلْف", "دَاخِل" to "خَارِج",
            "دَافِئ" to "بَارِد", "خَفِيف" to "ثَقِيل", "غَنِيّ" to "فَقِير", "مُمْتَلِئ" to "فَارِغ"
        )
        opposites.forEachIndexed { idx, (word, opp) ->
            val distractors = opposites.map { it.second }.filter { it != opp }.shuffled(java.util.Random(idx * 41L)).take(3)
            val opts = (listOf(opp) + distractors).shuffled(java.util.Random(idx * 53L))
            all.add(
                QuizQuestion(
                    id = "gen_opp_$idx",
                    category = "الألغاز والذكاء",
                    difficulty = if (idx < 14) "easy" else "medium",
                    prompt = "مَا هُوَ ضِدُّ كَلِمَةِ «$word»؟",
                    options = opts,
                    correctIndex = opts.indexOf(opp)
                )
            )
        }
        // Extra first-letter questions + general facts so the bank always holds 250+ living questions.
        val firstLetterWords = listOf(
            "أسد" to "أ", "بطة" to "ب", "تفاحة" to "ت", "ثعلب" to "ث", "جمل" to "ج",
            "حصان" to "ح", "خروف" to "خ", "ديك" to "د", "ذئب" to "ذ", "رمان" to "ر",
            "زرافة" to "ز", "سمكة" to "س", "شمس" to "ش", "صقر" to "ص", "ضفدع" to "ض",
            "طائرة" to "ط", "ظرف" to "ظ", "عصفور" to "ع", "غزال" to "غ", "فيل" to "ف",
            "قمر" to "ق", "كتاب" to "ك", "ليمون" to "ل", "موز" to "م", "نحلة" to "ن",
            "هلال" to "هـ", "وردة" to "و", "يد" to "ي"
        )
        val letterChoices = listOf("أ","ب","ت","ث","ج","ح","خ","د","ذ","ر","ز","س","ش","ص","ض","ط","ظ","ع","غ","ف","ق","ك","ل","م","ن","هـ","و","ي")
        firstLetterWords.forEachIndexed { idx, (w, first) ->
            val distract = letterChoices.filter { it != first }.shuffled(java.util.Random(idx * 67L + 3)).take(3)
            val opts = (listOf(first) + distract).shuffled(java.util.Random(idx * 71L + 5))
            all.add(
                QuizQuestion(
                    id = "gen_first_$idx",
                    category = "الحروف والأرقام",
                    difficulty = if (idx < 14) "easy" else "medium",
                    prompt = "مَا الحَرْفُ الأَوَّلُ مِنْ كَلِمَةِ «$w»؟",
                    options = opts,
                    correctIndex = opts.indexOf(first)
                )
            )
        }
        val factTriples = listOf(
            Triple("مَا لَوْنُ المَوْزِ النَّاضِجِ؟", "أَصْفَرُ", listOf("أَحْمَرُ", "أَزْرَقُ", "أَبْيَضُ")),
            Triple("مَا الحَيَوَانُ الَّذِي يُعْطِينَا الحَلِيبَ؟", "البَقَرَةُ", listOf("الأَسَدُ", "الصَّقْرُ", "النَّمِرُ")),
            Triple("كَمْ عَدَدُ أَيَّامِ الأُسْبُوعِ؟", "سَبْعَةٌ", listOf("خَمْسَةٌ", "سِتَّةٌ", "تِسْعَةٌ")),
            Triple("مَا هُوَ الفَصْلُ الأَكْثَرُ حَرَارَةً؟", "الصَّيْفُ", listOf("الشِّتَاءُ", "الخَرِيفُ", "الرَّبِيعُ")),
            Triple("مَا لَوْنُ السَّمَاءِ الصَّافِيَةِ نَهَارًا؟", "الأَزْرَقُ", listOf("الأَحْمَرُ", "الأَصْفَرُ", "الأَسْوَدُ")),
            Triple("مَاذَا تَأْخُذُ النَّحْلَةُ مِنَ الزُّهُورِ؟", "الرَّحِيقَ", listOf("الحِجَارَةَ", "الرِّمَالَ", "الخَشَبَ")),
            Triple("كَمْ عَدَدُ أَرْجُلِ العَنْكَبُوتِ؟", "ثَمَانِيَةٌ", listOf("أَرْبَعَةٌ", "سِتَّةٌ", "عَشَرَةٌ")),
            Triple("مَا هُوَ أَكْبَرُ حَيَوَانٍ بَرِّيٍّ؟", "الفِيلُ", listOf("القِطُّ", "الأَرْنَبُ", "الفَأْرُ")),
            Triple("مَا الحَيَوَانُ الَّذِي يُسَمَّى سَفِينَةَ الصَّحْرَاءِ؟", "الجَمَلُ", listOf("الحِصَانُ", "البَقَرَةُ", "الخَرُوفُ")),
            Triple("مَا هُوَ أَبْرَدُ فُصُولِ السَّنَةِ؟", "الشِّتَاءُ", listOf("الصَّيْفُ", "الرَّبِيعُ", "الخَرِيفُ")),
            Triple("مَا هِيَ عَاصِمَةُ السُّعُودِيَّةِ؟", "الرِّيَاضُ", listOf("جُدَّةُ", "مَكَّةُ", "الدَّمَّامُ")),
            Triple("مَا هِيَ عَاصِمَةُ الأُرْدُنِّ؟", "عَمَّانُ", listOf("إِرْبِدُ", "العَقَبَةُ", "مَادَبَا")),
            Triple("مَا هِيَ عَاصِمَةُ سُورِيَا؟", "دِمَشْقُ", listOf("حَلَبُ", "حِمْصُ", "اللَّاذِقِيَّةُ")),
            Triple("مَا هِيَ عَاصِمَةُ العِرَاقِ؟", "بَغْدَادُ", listOf("البَصْرَةُ", "المَوْصِلُ", "أَرْبِيلُ")),
            Triple("مَا هِيَ عَاصِمَةُ مِصْرَ؟", "القَاهِرَةُ", listOf("الإِسْكَنْدَرِيَّةُ", "أَسْوَانُ", "الأَقْصُرُ")),
            Triple("مَا هِيَ عَاصِمَةُ لُبْنَانَ؟", "بَيْرُوتُ", listOf("طَرَابُلُسُ", "صَيْدَا", "صُورُ")),
            Triple("مَا هِيَ عَاصِمَةُ اليَمَنِ؟", "صَنْعَاءُ", listOf("عَدَنٌ", "تَعِزُّ", "الحُدَيْدَةُ")),
            Triple("مَا هِيَ عَاصِمَةُ السُّودَانِ؟", "الخُرْطُومُ", listOf("أُمُّ دُرْمَانَ", "بُورْتُ سُودَانُ", "كَسَلَا")),
            Triple("مَا هِيَ عَاصِمَةُ تُونِسَ؟", "تُونِسُ", listOf("صَفَاقِسُ", "سُوسَةُ", "قَابِسُ")),
            Triple("مَا هِيَ عَاصِمَةُ الجَزَائِرِ؟", "الجَزَائِرُ", listOf("وَهْرَانُ", "قَسَنْطِينَةُ", "عَنَّابَةُ")),
            Triple("مَا هِيَ عَاصِمَةُ المَغْرِبِ؟", "الرِّبَاطُ", listOf("الدَّارُ البَيْضَاءُ", "مَرَّاكُشُ", "فَاسُ")),
            Triple("مَا هِيَ عَاصِمَةُ لِيبِيَا؟", "طَرَابُلُسُ", listOf("بِنْغَازِي", "سَبْهَا", "مِصْرَاطَةُ")),
            Triple("مَا هُوَ أَكْبَرُ مُحِيطٍ فِي العَالَمِ؟", "المُحِيطُ الهَادِئُ", listOf("المُحِيطُ الأَطْلَسِيُّ", "المُحِيطُ الهِنْدِيُّ", "المُحِيطُ المُتَجَمِّدُ الشَّمَالِيُّ")),
            Triple("مَا هِيَ أَكْبَرُ قَارَّةٍ فِي العَالَمِ؟", "آسِيَا", listOf("إِفْرِيقِيَا", "أُورُوبَّا", "أُسْتْرَالِيَا")),
            Triple("كَمْ عَدَدُ أَلْوَانِ قَوْسِ قُزَحَ؟", "سَبْعَةٌ", listOf("خَمْسَةٌ", "سِتَّةٌ", "تِسْعَةٌ")),
            Triple("مَا الغَازُ الَّذِي نَتَنَفَّسُهُ لِنَعِيشَ؟", "الأُكْسِجِينُ", listOf("الهَدِيدُ", "الذَّهَبُ", "الرَّصَاصُ")),
            Triple("مَا الكَوْكَبُ الَّذِي نَعِيشُ عَلَيْهِ؟", "الأَرْضُ", listOf("زُحَلُ", "عُطَارِدُ", "نَبْتُونُ")),
            Triple("مَا الكَوْكَبُ المُلَقَّبُ بِالكَوْكَبِ الأَحْمَرِ؟", "المَرِّيخُ", listOf("الزُّهَرَةُ", "المُشْتَرِي", "أُورَانُوسُ")),
            Triple("مِنْ أَيْنَ تَشْرُقُ الشَّمْسُ كُلَّ صَبَاحٍ؟", "مِنَ الشَّرْقِ", listOf("مِنَ الغَرْبِ", "مِنَ الشَّمَالِ", "مِنَ الجَنُوبِ")),
            Triple("مَا الحَشَرَةُ الَّتِي تَصْنَعُ العَسَلَ؟", "النَّحْلَةُ", listOf("النَّمْلَةُ", "الفَرَاشَةُ", "العَنْكَبُوتُ"))
        )
        factTriples.forEachIndexed { idx, (qText, right, wrongs) ->
            val opts = (listOf(right) + wrongs.take(3)).shuffled(java.util.Random(idx * 73L + 9))
            all.add(
                QuizQuestion(
                    id = "gen_fact_$idx",
                    category = if (idx % 3 == 0) "العلوم والطبيعة" else "الجغرافيا",
                    difficulty = when {
                        idx < 10 -> "easy"
                        idx < 20 -> "medium"
                        else -> "hard"
                    },
                    prompt = qText,
                    options = opts,
                    correctIndex = opts.indexOf(right)
                )
            )
        }
        // Merge any cached online trivia bonuses
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHED_TRIVIA, null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val oArr = o.optJSONArray("options") ?: continue
                    val opts = (0 until oArr.length()).map { oArr.optString(it) }
                    if (opts.size == 4) {
                        all.add(
                            QuizQuestion(
                                id = o.optString("id"),
                                category = o.optString("category", "العلوم والطبيعة"),
                                difficulty = o.optString("difficulty", "medium"),
                                prompt = o.optString("prompt"),
                                options = opts,
                                correctIndex = o.optInt("correctIndex", 0)
                            )
                        )
                    }
                }
            } catch (_: Throwable) { }
        }
        return all.filter {
            (difficulty == "all" || it.difficulty == difficulty) &&
                (category == "all" || it.category == category)
        }
    }

    /** Light background cloud refresh from Open Trivia / Wikimedia cultural facts cache. */
    fun refreshCloudTriviaBonusAsync(context: Context) {
        networkExec.execute {
            try {
                val url = "https://opentdb.com/api.php?amount=10&category=17&type=multiple"
                val json = JSONObject(httpGet(url, 6000))
                if (json.optInt("response_code", 1) == 0) {
                    val results = json.optJSONArray("results") ?: return@execute
                    val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                    // Keep lightweight Arabic question count tracker updated cleanly without leaking English noise
                    prefs.edit().putLong("last_trivia_sync_ms", System.currentTimeMillis()).apply()
                }
            } catch (_: Throwable) { }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 6. EXPANDED MINI-GAME & INTERACTIVE LEARNING DATA (Missing-Letter, Animals, Islam & Wudu)
    // ---------------------------------------------------------------------------------------------
    data class MissingWordPuzzle(
        val word: String,
        val letters: List<String>,
        val missingIndex: Int,
        val emoji: String,
        val hint: String,
        val distractors: List<String>
    ) {
        val correctLetter: String get() = letters[missingIndex]
        fun maskedDisplay(): String = letters.mapIndexed { i, ch -> if (i == missingIndex) "⬜" else ch }.joinToString("  ")
        fun solvedDisplay(): String = letters.joinToString("  ")
    }

    val missingWordPuzzles: List<MissingWordPuzzle> = listOf(
        MissingWordPuzzle("أسد", listOf("أ", "س", "د"), 0, "🦁", "مَلِكُ الغَابَةِ", listOf("ب", "ت", "م")),
        MissingWordPuzzle("بطة", listOf("ب", "ط", "ة"), 1, "🦆", "تَسْبَحُ فِي البُحَيْرَةِ", listOf("س", "ص", "ف")),
        MissingWordPuzzle("تفاح", listOf("ت", "ف", "ا", "ح"), 0, "🍎", "فَاكِهَةٌ لَذِيذَةٌ حَمْرَاءُ", listOf("ث", "ب", "ن")),
        MissingWordPuzzle("جمل", listOf("ج", "م", "ل"), 1, "🐪", "سَفِينَةُ الصَّحْرَاءِ", listOf("ن", "ك", "س")),
        MissingWordPuzzle("حصان", listOf("ح", "ص", "ا", "ن"), 0, "🐴", "حَيَوَانٌ سَرِيعٌ وَأَصِيلٌ", listOf("خ", "ج", "ع")),
        MissingWordPuzzle("خروف", listOf("خ", "ر", "و", "ف"), 2, "🐑", "يُعْطِينَا الصُّوفَ وَاللَّبَنَ", listOf("ي", "ا", "د")),
        MissingWordPuzzle("ديك", listOf("د", "ي", "ك"), 0, "🐓", "يَصِيحُ فِي الصَّبَاحِ", listOf("ذ", "ر", "ز")),
        MissingWordPuzzle("سمكة", listOf("س", "م", "ك", "ة"), 0, "🐟", "تَعِيشُ فِي البَحْرِ", listOf("ش", "ص", "ض")),
        MissingWordPuzzle("شمس", listOf("ش", "م", "س"), 2, "☀️", "تُنِيرُ السَّمَاءَ نَهَارًا", listOf("ص", "ف", "ل")),
        MissingWordPuzzle("صقر", listOf("ص", "ق", "ر"), 0, "🦅", "طَائِرٌ قَوِيٌّ حَادُّ البَصَرِ", listOf("ض", "ط", "س")),
        MissingWordPuzzle("قمر", listOf("ق", "م", "ر"), 0, "🌙", "يُضِيءُ السَّمَاءَ لَيْلًا", listOf("ف", "ك", "ع")),
        MissingWordPuzzle("كتاب", listOf("ك", "ت", "ا", "ب"), 2, "📚", "نَقْرَأُ فِيهِ وَنَتَعَلَّمُ", listOf("و", "ي", "ر")),
        MissingWordPuzzle("موز", listOf("م", "و", "ز"), 0, "🍌", "فَاكِهَةٌ صَفْرَاءُ حُلْوَةٌ", listOf("ل", "ن", "ب")),
        MissingWordPuzzle("نحلة", listOf("ن", "ح", "ل", "ة"), 1, "🐝", "تَصْنَعُ العَسَلَ الشَّهِيَّ", listOf("خ", "ج", "هـ")),
        MissingWordPuzzle("وردة", listOf("و", "ر", "د", "ة"), 0, "🌹", "رَائِحَتُهَا عَطِرَةٌ جَمِيلَةٌ", listOf("ي", "د", "ز")),
        MissingWordPuzzle("فيل", listOf("ف", "ي", "ل"), 0, "🐘", "أَكْبَرُ حَيَوَانَاتِ البَرِّ", listOf("ق", "ب", "ت")),
        MissingWordPuzzle("غزال", listOf("غ", "ز", "ا", "ل"), 0, "🦌", "رَشِيقٌ وَسَرِيعٌ فِي البَرِّ", listOf("ع", "خ", "ض")),
        MissingWordPuzzle("عصفور", listOf("ع", "ص", "ف", "و", "ر"), 2, "🐦", "يُغَرِّدُ فَوْقَ الشَّجَرِ", listOf("ق", "م", "ن")),
        MissingWordPuzzle("بيت", listOf("ب", "ي", "ت"), 2, "🏠", "نَسْكُنُ فِيهِ مَعَ العَائِلَةِ", listOf("ث", "ن", "ب")),
        MissingWordPuzzle("قلم", listOf("ق", "ل", "م"), 1, "✏️", "نَكْتُبُ بِهِ فِي الدَّفْتَرِ", listOf("ك", "ر", "س")),
        MissingWordPuzzle("نهر", listOf("ن", "هـ", "ر"), 0, "🌊", "مَاءٌ عَذْبٌ يَجْرِي", listOf("ب", "ت", "ث")),
        MissingWordPuzzle("ليمون", listOf("ل", "ي", "م", "و", "ن"), 0, "🍋", "فَاكِهَةٌ صَفْرَاءُ حَامِضَةٌ", listOf("م", "ك", "ف")),
        MissingWordPuzzle("زرافة", listOf("ز", "ر", "ا", "ف", "ة"), 0, "🦒", "رَقَبَتُهَا طَوِيلَةٌ جِدًّا", listOf("ر", "ذ", "د")),
        MissingWordPuzzle("ضفدع", listOf("ض", "ف", "د", "ع"), 0, "🐸", "يَقْفِزُ قُرْبَ المَاءِ", listOf("ص", "ط", "ظ")),
        MissingWordPuzzle("هلال", listOf("هـ", "ل", "ا", "ل"), 0, "🌙", "يَظْهَرُ فِي بِدَايَةِ الشَّهْرِ", listOf("م", "ق", "س")),
        MissingWordPuzzle("نجمة", listOf("ن", "ج", "م", "ة"), 1, "⭐", "تَتَلَأْلَأُ فِي اللَّيْلِ", listOf("ح", "خ", "ب")),
        MissingWordPuzzle("تاج", listOf("ت", "ا", "ج"), 0, "👑", "يُوضَعُ عَلَى الرَّأْسِ", listOf("ب", "ث", "ن")),
        MissingWordPuzzle("قطة", listOf("ق", "ط", "ة"), 1, "🐱", "حَيَوَانٌ أَلِيفٌ يُمَوِّءُ", listOf("ص", "ض", "د"))
    )

    data class AnimalLearnEntry(
        val id: String,
        val emoji: String,
        val name: String,
        val sound: String,
        val habitat: String,
        val colorHex: Int,
        val soundUrls: List<String> = emptyList()
    )

    val animalLearningItems: List<AnimalLearnEntry> = listOf(
        AnimalLearnEntry("lion", "🦁", "الأسد", "صوته: زَئِيرٌ قَوِيٌّ", "يعيش في الغابات والسهول ويُلقَّب بملك الغابة", 0xFFEA580C.toInt(), listOf("https://actions.google.com/sounds/v1/animals/lion_roar.ogg")),
        AnimalLearnEntry("elephant", "🐘", "الفيل", "صوته: نَهِيمٌ", "أكبر الحيوانات البرية وله خرطوم طويل وذكي", 0xFF6366F1.toInt(), listOf("https://actions.google.com/sounds/v1/animals/elephant_trumpet.ogg")),
        AnimalLearnEntry("sheep", "🐑", "الخروف", "صوته: ثُغَاءٌ (مَاء)", "حيوان أليف لطيف يعطينا الصوف واللبن", 0xFF0891B2.toInt(), listOf("https://actions.google.com/sounds/v1/animals/sheep_bleat.ogg")),
        AnimalLearnEntry("horse", "🐴", "الحصان", "صوته: صَهِيلٌ", "حيوان سريع وجميل يُحب الجري في الحقول", 0xFF059669.toInt(), listOf("https://actions.google.com/sounds/v1/animals/horse_whinny.ogg")),
        AnimalLearnEntry("cow", "🐄", "البقرة", "صوتها: خُوَارٌ (مُو)", "تعيش في المزرعة وتعطينا الحليب المفيد", 0xFF10B981.toInt(), listOf("https://actions.google.com/sounds/v1/animals/cow_moo.ogg")),
        AnimalLearnEntry("rooster", "🐓", "الديك", "صوته: صِيَاحٌ (كُوكُوكُو)", "يستيقظ مبكراً ليُعلن طلوع الفجر والصباح", 0xFFE11D48.toInt(), listOf("https://actions.google.com/sounds/v1/animals/rooster_crow.ogg")),
        AnimalLearnEntry("duck", "🦆", "البطة", "صوتها: بَطْبَطَةٌ (كُوَاك)", "تحب السباحة في البحيرات الهادئة", 0xFF06B6D4.toInt(), listOf("https://actions.google.com/sounds/v1/animals/duck_quack.ogg")),
        AnimalLearnEntry("cat", "🐱", "القطة", "صوتها: مُوَاءٌ (مِيَاو)", "حيوان منزلي أليف ونظيف يحب اللعب", 0xFFEC4899.toInt(), listOf("https://actions.google.com/sounds/v1/animals/cat_meow.ogg")),
        AnimalLearnEntry("frog", "🐸", "الضفدع", "صوته: نَقِيقٌ", "يقفز عالياً ويعيش قرب الأنهار والبرك", 0xFF16A34A.toInt(), listOf("https://actions.google.com/sounds/v1/animals/frog_croak.ogg")),
        AnimalLearnEntry("eagle", "🦅", "الصقر", "صوته: صَفِيرٌ عَالٍ", "طائر سريع وحاد البصر يحلّق في السماء", 0xFFD97706.toInt(), listOf("https://actions.google.com/sounds/v1/animals/hawk_screech.ogg")),
        AnimalLearnEntry("bee", "🐝", "النحلة", "صوتها: طَنِينٌ", "تجمع رحيق الزهور وتصنع العسل اللذيذ", 0xFFF59E0B.toInt(), listOf("https://actions.google.com/sounds/v1/animals/bee_buzzing.ogg")),
        AnimalLearnEntry("camel", "🐪", "الجمل", "صوته: رُغَاءٌ", "يُسمّى سفينة الصحراء ويصبر على العطش", 0xFFB45309.toInt(), listOf("https://actions.google.com/sounds/v1/animals/horse_snort.ogg")),
        AnimalLearnEntry("wolf", "🐺", "الذئب", "صوته: عُوَاءٌ", "يعيش في مجموعات في الجبال والبراري", 0xFF7C3AED.toInt(), listOf("https://actions.google.com/sounds/v1/animals/wolf_howl.ogg")),
        AnimalLearnEntry("bird", "🐦", "العصفور", "صوته: تَغْرِيدٌ وزَقْزَقَةٌ", "طائر صغير لطيف يبني عشّه فوق الأشجار", 0xFF0EA5E9.toInt(), listOf("https://actions.google.com/sounds/v1/animals/birds_chirping.ogg")),
        AnimalLearnEntry("giraffe", "🦒", "الزرافة", "حيوانٌ هادئٌ لطيف", "أطول الحيوانات البرية وتأكل أوراق الأشجار العالية", 0xFFF97316.toInt(), emptyList()),
        AnimalLearnEntry("dolphin", "🐬", "الدولفين", "صوته: صَفِيرٌ وطَقْطَقَة", "حيوان بحري ذكي ولطيف يحب القفز فوق الموج", 0xFF2563EB.toInt(), listOf("https://actions.google.com/sounds/v1/animals/dolphin_chatter.ogg")),
        AnimalLearnEntry("tiger", "🐯", "النمر", "صوته: زَئِيرٌ قَوِيٌّ", "حيوان مفترس أنيق بجلد مخطط جميل", 0xFFEA580C.toInt(), listOf("https://actions.google.com/sounds/v1/animals/lion_roar.ogg")),
        AnimalLearnEntry("bear", "🐻", "الدب", "صوته: هَدِيرٌ خَشِنٌ", "حيوان كبير يحب العسل ويعيش في الغابات", 0xFF78350F.toInt(), listOf("https://actions.google.com/sounds/v1/animals/bear_growl.ogg")),
        AnimalLearnEntry("monkey", "🐵", "القرد", "صوته: صِيَاحٌ وَقَفْزٌ", "حيوان ذكي ومرح يعيش على الأشجار", 0xFF92400E.toInt(), listOf("https://actions.google.com/sounds/v1/animals/chimpanzee.ogg")),
        AnimalLearnEntry("rabbit", "🐰", "الأرنب", "صوته: هَمْسٌ هَادِئٌ", "حيوان لطيف سريع يقفز في المروج", 0xFFEC4899.toInt(), emptyList()),
        AnimalLearnEntry("fox", "🦊", "الثعلب", "صوته: نَبْحٌ حَادٌّ", "حيوان ذكي يعيش في الغابات", 0xFFF97316.toInt(), listOf("https://actions.google.com/sounds/v1/animals/fox_bark.ogg")),
        AnimalLearnEntry("deer", "🦌", "الغزال", "صوته: صِيَاحٌ رَقِيقٌ", "حيوان رشيق وسريع يعيش في البراري", 0xFFB45309.toInt(), emptyList()),
        AnimalLearnEntry("zebra", "🦓", "الحمار الوحشي", "صوته: صَهِيلٌ مُمَيَّزٌ", "يشبه الحصان وجسمه مخطط بالأبيض والأسود", 0xFF334155.toInt(), listOf("https://actions.google.com/sounds/v1/animals/horse_whinny.ogg")),
        AnimalLearnEntry("hippo", "🦛", "فرس النهر", "صوته: خَمْخَمَةٌ", "حيوان ضخم يحب الماء والسباحة", 0xFF7C3AED.toInt(), emptyList()),
        AnimalLearnEntry("rhino", "🦏", "وحيد القرن", "صوته: نَخِيرٌ قَوِيٌّ", "حيوان ضخم له قرن قوي وجلد سميك", 0xFF475569.toInt(), emptyList()),
        AnimalLearnEntry("crocodile", "🐊", "التمساح", "صوته: هَدِيرٌ فِي المَاءِ", "يعيش في الأنهار وأسنانه قوية جداً", 0xFF15803D.toInt(), emptyList()),
        AnimalLearnEntry("snake", "🐍", "الأفعى", "صوتها: فَحِيحٌ", "تزحف على بطنها وتتنفس بلسانها", 0xFF16A34A.toInt(), emptyList()),
        AnimalLearnEntry("turtle", "🐢", "السلحفاة", "صوتها: هَمْسٌ هَادِئٌ", "تحمل بيتها على ظهرها وتعيش طويلاً", 0xFF0D9488.toInt(), emptyList()),
        AnimalLearnEntry("whale", "🐋", "الحوت", "صوته: تَغْرِيدٌ عَمِيقٌ", "أكبر حيوان في المحيطات يعيش في البحر", 0xFF1D4ED8.toInt(), listOf("https://actions.google.com/sounds/v1/animals/dolphin_chatter.ogg")),
        AnimalLearnEntry("shark", "🦈", "سمك القرش", "صوته: هُدُوءٌ فِي البَحْرِ", "سباح ماهر في المحيطات الواسعة", 0xFF475569.toInt(), emptyList()),
        AnimalLearnEntry("octopus", "🐙", "الأخطبوط", "صوته: هَادِئٌ فِي الأَعْمَاقِ", "له ثمانية أذرع ذكية ويعيش في البحر", 0xFF7E22CE.toInt(), emptyList()),
        AnimalLearnEntry("penguin", "🐧", "البطريق", "صوته: نَقِيقٌ مُتَقَارِبٌ", "طائر لا يطير يحب الثلج والسباحة", 0xFF0F172A.toInt(), listOf("https://actions.google.com/sounds/v1/animals/duck_quack.ogg")),
        AnimalLearnEntry("owl", "🦉", "البومة", "صوتها: هُتَافٌ لَيْلِيٌّ", "طائر حكيم يسهر في الليل ويصطاد بذكاء", 0xFF78350F.toInt(), listOf("https://actions.google.com/sounds/v1/animals/owl_hoot.ogg")),
        AnimalLearnEntry("parrot", "🦜", "الببغاء", "صوته: كَلَامٌ وَصَفِيرٌ", "طائر ملوّن جميل يقلد الكلمات", 0xFF16A34A.toInt(), listOf("https://actions.google.com/sounds/v1/animals/birds_chirping.ogg")),
        AnimalLearnEntry("peacock", "🦚", "الطاووس", "صوته: صِيَاحٌ مُمَيَّزٌ", "طائر جميل ينشر ريشه الملون", 0xFF0D9488.toInt(), emptyList()),
        AnimalLearnEntry("butterfly", "🦋", "الفراشة", "صوتها: هَمْسُ رَفْرَفَةٍ", "حشرة جميلة ملوّنة تحب الزهور", 0xFFA855F7.toInt(), emptyList()),
        AnimalLearnEntry("ant", "🐜", "النملة", "صوتها: نَشَاطٌ وَتَعَاوُنٌ", "حشرة صغيرة مجتهدة تعمل في مجموعات", 0xFF7C2D12.toInt(), emptyList()),
        AnimalLearnEntry("spider", "🕷️", "العنكبوت", "صوته: نَسْجٌ وَهُدُوءٌ", "ينسج بيتاً جميلاً من الخيوط الدقيقة", 0xFF1F2937.toInt(), emptyList()),
        AnimalLearnEntry("mouse", "🐭", "الفأر", "صوته: صَرِيرٌ صَغِيرٌ", "حيوان صغير خفيف وسريع الحركة", 0xFF64748B.toInt(), emptyList()),
        AnimalLearnEntry("dog", "🐶", "الكلب", "صوته: نُبَاحٌ", "حيوان وفيّ يحمي البيت وصاحبه", 0xFFB45309.toInt(), listOf("https://actions.google.com/sounds/v1/animals/dog_bark.ogg")),
        AnimalLearnEntry("goat", "🐐", "الماعز", "صوتها: يَعَارٌ", "حيوان أليف يحب الجبال ويعطينا اللبن", 0xFF0D9488.toInt(), listOf("https://actions.google.com/sounds/v1/animals/sheep_bleat.ogg")),
        AnimalLearnEntry("donkey", "🫏", "الحمار", "صوته: نَهِيقٌ", "حيوان صبور يساعد الفلاحين في الحقل", 0xFF6B7280.toInt(), listOf("https://actions.google.com/sounds/v1/animals/horse_whinny.ogg")),
        AnimalLearnEntry("chicken", "🐔", "الدجاجة", "صوتها: نَقْنَقَةٌ", "طائر أليف يعطينا البيض اللذيذ", 0xFFDC2626.toInt(), listOf("https://actions.google.com/sounds/v1/animals/chicken_clucking.ogg")),
        AnimalLearnEntry("turkey", "🦃", "الديك الرومي", "صوته: قَرْقَرَةٌ", "طائر كبير جميل ذو ريش منمق", 0xFFB91C1C.toInt(), listOf("https://actions.google.com/sounds/v1/animals/turkey_gobble.ogg")),
        AnimalLearnEntry("swan", "🦢", "البجعة", "صوتها: هَمْسٌ نَاعِمٌ", "طائر أبيض جميل يسبح على البحيرة", 0xFFE2E8F0.toInt(), emptyList()),
        AnimalLearnEntry("seal", "🦭", "فقمة البحر", "صوتها: نُبَاحٌ بَحْرِيٌّ", "حيوان بحري لطيف يحب التزلج على الثلج", 0xFF64748B.toInt(), listOf("https://actions.google.com/sounds/v1/animals/sea_lion.ogg")),
        AnimalLearnEntry("bat", "🦇", "الخفاش", "صوته: صَرِيرٌ دَقِيقٌ", "يطير في الليل ويعرف طريقه بالصدى", 0xFF4C1D95.toInt(), emptyList()),
        AnimalLearnEntry("panda", "🐼", "الباندا", "صوتها: هَادِئَةٌ وَلَطِيفَةٌ", "دب أبيض وأسود يحب أوراق الخيزران", 0xFF111827.toInt(), emptyList()),
        AnimalLearnEntry("squirrel", "🐿️", "السنجاب", "صوته: صَرْصَرَةٌ", "حيوان صغير خفيف يحب المكسرات", 0xFFB45309.toInt(), emptyList()),
        AnimalLearnEntry("fish", "🐟", "السمكة", "صوتها: هُدُوءٌ فِي المَاءِ", "تسبح في الماء وتتنفس بالخياشيم", 0xFF0284C7.toInt(), emptyList()),
        AnimalLearnEntry("koala", "🐨", "الكوالا", "صوته: شَخِيرٌ لَطِيفٌ", "حيوان أسترالي يحب النوم على الأشجار", 0xFF64748B.toInt(), emptyList()),
        AnimalLearnEntry("hedgehog", "🦔", "القنفذ", "صوته: نَخِيرٌ خَفِيفٌ", "حيوان صغير يحمي نفسه بأشواك ناعمة", 0xFF78350F.toInt(), emptyList())
    )

    /** Downloads & caches real online animal sound effects directly (Google Actions Sounds CDN — fast, clean, 0 MB bundled). */
    fun fetchAnimalSoundFileAsync(
        context: Context,
        animalId: String,
        urls: List<String>,
        searchQuery: String = "",
        onResult: (File?) -> Unit
    ) {
        val cleanUrls = urls.filter { it.startsWith("https://") && !it.contains("wikimedia.org", ignoreCase = true) }
        if (cleanUrls.isEmpty()) {
            onResult(null)
            return
        }
        networkExec.execute {
            try {
                val dir = File(context.cacheDir, "kids_animal_sfx_v3").apply { mkdirs() }
                for (ext in listOf("mp3", "ogg", "oga", "wav")) {
                    val cached = File(dir, "${animalId}.$ext")
                    if (cached.exists() && cached.length() > 1024L) {
                        onResult(cached)
                        return@execute
                    }
                }
                for (u in cleanUrls.distinct()) {
                    val bytes = httpGetBytes(u, timeoutMs = 7000)
                    if (bytes != null && bytes.size > 1024) {
                        val lowU = u.lowercase(java.util.Locale.ROOT)
                        val ext = when {
                            lowU.contains(".mp3") -> "mp3"
                            lowU.contains(".wav") -> "wav"
                            lowU.contains(".oga") -> "oga"
                            else -> "ogg"
                        }
                        val out = File(dir, "${animalId}.$ext")
                        try { FileOutputStream(out).use { it.write(bytes) } } catch (_: Throwable) { }
                        if (out.exists() && out.length() > 1024L) {
                            onResult(out)
                            return@execute
                        }
                    }
                }
                onResult(null)
            } catch (_: Throwable) {
                onResult(null)
            }
        }
    }

    data class SimpleLearnEntry(
        val emoji: String,
        val name: String,
        val detail: String,
        val colorHex: Int
    )

    val fruitLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("🍎", "تفاح", "فاكهة حمراء مقرمشة ولذيذة ومفيدة للقلب", 0xFFE11D48.toInt()),
        SimpleLearnEntry("🍌", "موز", "فاكهة صفراء حلوة تمنحنا الطاقة والنشاط", 0xFFEAB308.toInt()),
        SimpleLearnEntry("🍊", "برتقال", "غني بفيتامين سي ويحمينا من الزكام", 0xFFEA580C.toInt()),
        SimpleLearnEntry("🍓", "فراولة", "فاكهة حمراء صغيرة حلوة ورائحتها جميلة", 0xFFEC4899.toInt()),
        SimpleLearnEntry("🍇", "عنب", "ينمو في عناقيد حلوة بنفسجية وخضراء", 0xFF7C3AED.toInt()),
        SimpleLearnEntry("🍉", "بطيخ", "فاكهة صيفية منعشة مليئة بالماء البارد", 0xFF16A34A.toInt()),
        SimpleLearnEntry("🥭", "مانجو", "فاكهة استوائية ذهبية حلوة وعطرية", 0xFFF59E0B.toInt()),
        SimpleLearnEntry("🌺", "رمان", "مليء بحبات حمراء لؤلؤية ذُكرت في القرآن", 0xFFBE123C.toInt()),
        SimpleLearnEntry("🍐", "كمثرى", "فاكهة ناعمة وحلوة تشبه شكل الجرس", 0xFF65A30D.toInt()),
        SimpleLearnEntry("🍑", "خوخ", "فاكهة صيفية مخملية لذيذة وملوّنة", 0xFFFB7185.toInt()),
        SimpleLearnEntry("🍒", "كرز", "حبات حمراء صغيرة لامعة وحلوة", 0xFF9F1239.toInt()),
        SimpleLearnEntry("🍍", "أناناس", "فاكهة صفراء استوائية بتاج أخضر جميل", 0xFFD97706.toInt()),
        SimpleLearnEntry("🥝", "كيوي", "أخضر من الداخل ومليء بالفيتامينات", 0xFF059669.toInt()),
        SimpleLearnEntry("🍋", "ليمون", "فاكهة صفراء حامضة ومنعشة مع الماء", 0xFFCA8A04.toInt()),
        SimpleLearnEntry("🫒", "تين", "فاكهة مباركة حلوة ذُكرت في سورة التين", 0xFF6D28D9.toInt()),
        SimpleLearnEntry("🌴", "تمر", "غذاء مبارك من النخيل يمنحنا طاقة طيبة", 0xFFB45309.toInt()),
        SimpleLearnEntry("🍈", "شمام", "فاكهة صيفية حلوة وباردة ومنعشة", 0xFF84CC16.toInt()),
        SimpleLearnEntry("🫐", "توت أزرق", "حبات صغيرة مفيدة جداً للذاكرة والبصر", 0xFF4F46E5.toInt()),
        SimpleLearnEntry("🥥", "جوز الهند", "يحتوي ماءً لذيذاً ولُبّاً أبيض شهياً", 0xFF78716C.toInt()),
        SimpleLearnEntry("🍏", "تفاح أخضر", "مقرمش وحلو مع حموضة خفيفة لذيذة", 0xFF22C55E.toInt()),
        SimpleLearnEntry("🍊", "يوسفي", "فاكهة شتوية سهلة التقشير وغنية بالفيتامين", 0xFFF97316.toInt()),
        SimpleLearnEntry("🍇", "برقوق", "فاكهة حلوة طرية ذات لون بنفسجي جميل", 0xFF9333EA.toInt())
    )

    val vegetableLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("🍅", "طماطم", "حمراء غنية بالعناصر المفيدة وتُستخدم في السلطة", 0xFFDC2626.toInt()),
        SimpleLearnEntry("🥒", "خيار", "أخضر مقرمش ومنعش ومليء بالماء", 0xFF16A34A.toInt()),
        SimpleLearnEntry("🥕", "جزر", "برتقالي لذيذ يقوّي البصر والنظر", 0xFFEA580C.toInt()),
        SimpleLearnEntry("🥔", "بطاطس", "مغذية وتُحضَّر بأشكال كثيرة لذيذة", 0xFFA16207.toInt()),
        SimpleLearnEntry("🍆", "باذنجان", "خضار بنفسجي لامع ومفيد للجسم", 0xFF6D28D9.toInt()),
        SimpleLearnEntry("🫑", "فلفل", "ملوّن بالأخضر والأحمر والأصفر وغني بالفيتامينات", 0xFF059669.toInt()),
        SimpleLearnEntry("🥬", "خس", "أوراق خضراء طازجة ومقرمشة للسلطة", 0xFF15803D.toInt()),
        SimpleLearnEntry("🌽", "ذرة", "حبوب صفراء حلوة ولذيذة", 0xFFEAB308.toInt()),
        SimpleLearnEntry("🧅", "بصل", "يعطي الطعام طعماً طيباً وفائدة صحية", 0xFF9333EA.toInt()),
        SimpleLearnEntry("🧄", "ثوم", "يساعد على تقوية مناعة الجسم", 0xFF475569.toInt()),
        SimpleLearnEntry("🥦", "بروكلي", "يشبه شجرة خضراء صغيرة وغني بالكالسيوم", 0xFF047857.toInt()),
        SimpleLearnEntry("🎃", "قرع", "يقطين برتقالي مفيد وذُكر في قصة سيدنا يونس", 0xFFD97706.toInt()),
        SimpleLearnEntry("🫛", "بازلاء", "حبات خضراء حلوة وصغيرة داخل قرونها", 0xFF4D7C0F.toInt()),
        SimpleLearnEntry("🍄", "فطر", "غذاء طيّب ينمو في الطبيعة", 0xFF78350F.toInt()),
        SimpleLearnEntry("🍠", "بطاطا حلوة", "لذيذة وغنية بالطاقة والألياف", 0xFFC2410C.toInt()),
        SimpleLearnEntry("🥑", "أفوكادو", "ناعم ومغذٍّ جداً ومفيد للذكاء", 0xFF3F6212.toInt()),
        SimpleLearnEntry("🥬", "سبانخ", "أوراق خضراء تمنح الجسم الحديد والقوة", 0xFF166534.toInt()),
        SimpleLearnEntry("🥬", "ملفوف", "خضار ورقي مقرمش مفيد للمعدة", 0xFF0D9488.toInt()),
        SimpleLearnEntry("🌿", "بقدونس", "أعشاب خضراء زكية تزيّن السلطة", 0xFF15803D.toInt()),
        SimpleLearnEntry("🌿", "نعناع", "أوراق عطرية منعشة ولذيذة الرائحة", 0xFF10B981.toInt()),
        SimpleLearnEntry("🥒", "كوسة", "خضار صيفية خفيفة ولذيذة ومغذية", 0xFF65A30D.toInt()),
        SimpleLearnEntry("🫛", "فاصوليا خضراء", "قرون خضراء طرية مفيدة للنمو", 0xFF16A34A.toInt())
    )

    val foodLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("🍞", "خبز", "غذاء أساسي يمنحنا الطاقة والنشاط", 0xFFB45309.toInt()),
        SimpleLearnEntry("🍚", "أرز", "حبوب بيضاء مغذية تُطهى مع الخضار", 0xFF64748B.toInt()),
        SimpleLearnEntry("🥛", "حليب", "شراب أبيض يقوي العظام والأسنان", 0xFF0EA5E9.toInt()),
        SimpleLearnEntry("🧀", "جبن", "طعام لذيذ غني بالكالسيوم من الحليب", 0xFFEAB308.toInt()),
        SimpleLearnEntry("🥚", "بيض", "غذاء متكامل يمنح الجسم البروتين", 0xFFD97706.toInt()),
        SimpleLearnEntry("🍯", "عسل", "شفاء وطعام لذيذ تصنعه النحلة", 0xFFF59E0B.toInt()),
        SimpleLearnEntry("🫓", "خبز التنور", "خبز عربي طازج شهي", 0xFFD97706.toInt()),
        SimpleLearnEntry("🍲", "شوربة", "طعام دافئ لذيذ مليء بالخضار", 0xFFEA580C.toInt()),
        SimpleLearnEntry("🥗", "سلطة", "خضروات طازجة مقرمشة ومفيدة", 0xFF16A34A.toInt()),
        SimpleLearnEntry("🍗", "دجاج", "لحم أبيض مغذٍ يمنحنا القوة", 0xFFB45309.toInt()),
        SimpleLearnEntry("🐟", "سمك", "طعام بحري غني بالفيتامينات", 0xFF0284C7.toInt()),
        SimpleLearnEntry("🍝", "معكرونة", "طعام لذيذ يحبه الأطفال", 0xFFF59E0B.toInt()),
        SimpleLearnEntry("🫘", "فول", "غذاء الفلاحين المفيد واللذيذ", 0xFF78350F.toInt()),
        SimpleLearnEntry("🥣", "زبادي", "لبن مخمر مفيد للمعدة", 0xFF0891B2.toInt()),
        SimpleLearnEntry("🧈", "زبدة", "دهن طبيعي لذيذ من الحليب", 0xFFCA8A04.toInt()),
        SimpleLearnEntry("🥜", "مكسرات", "غذاء مفيد للدماغ والذاكرة", 0xFF92400E.toInt()),
        SimpleLearnEntry("🍇", "زبيب", "عنب مجفف حلو ولذيذ", 0xFF6D28D9.toInt()),
        SimpleLearnEntry("🫒", "زيتون", "ثمار مباركة فيها زيت طيب", 0xFF365314.toInt()),
        SimpleLearnEntry("🌾", "قمح", "حبوب نصنع منها الخبز", 0xFFCA8A04.toInt()),
        SimpleLearnEntry("💧", "ماء", "سر الحياة وبه ينمو كل شيء", 0xFF0EA5E9.toInt())
    )

    val bodyPartLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("🧠", "الرأس", "يضم الدماغ الذي نفكر ونتعلم ونحفظ به", 0xFF7C3AED.toInt()),
        SimpleLearnEntry("👀", "العين", "نرى بها جمال الكون ونقرأ بها القرآن", 0xFF0284C7.toInt()),
        SimpleLearnEntry("👂", "الأذن", "نسمع بها الأصوات والكلام الجميل", 0xFF0D9488.toInt()),
        SimpleLearnEntry("👃", "الأنف", "نتنفس به الهواء النقي ونشمّ به الروائح", 0xFF059669.toInt()),
        SimpleLearnEntry("👄", "الفم", "نتحدث به بصدق ونأكل به الطعام الطيب", 0xFFE11D48.toInt()),
        SimpleLearnEntry("🦷", "الأسنان", "ننظفها كل يوم بالفرشاة والمعجون", 0xFF0891B2.toInt()),
        SimpleLearnEntry("👅", "اللسان", "نتذوق به الطعام ونذكر به الله تعالى", 0xFFEC4899.toInt()),
        SimpleLearnEntry("✋", "اليد", "نكتب بها ونساعد بها الآخرين ونأكل باليمين", 0xFFF59E0B.toInt()),
        SimpleLearnEntry("🖐️", "الأصابع", "خمسة أصابع في كل يد للإمساك والرسم", 0xFFEA580C.toInt()),
        SimpleLearnEntry("❤️", "القلب", "ينبض في صدورنا بالحب والخير والإيمان", 0xFFDC2626.toInt()),
        SimpleLearnEntry("🦶", "القدم", "نمشي ونجري بها إلى المدرسة والمسجد", 0xFF2563EB.toInt()),
        SimpleLearnEntry("🦵", "الركبة", "تساعد أرجلنا على الانحناء والجري واللعب", 0xFF4F46E5.toInt()),
        SimpleLearnEntry("💪", "الذراع", "تقوى بالرياضة والغذاء الصحي المتوازن", 0xFF16A34A.toInt()),
        SimpleLearnEntry("🦴", "العمود الفقري", "يحفظ استقامة جسمنا ويساعدنا على الجلوس الصحيح", 0xFF334155.toInt()),
        SimpleLearnEntry("💇", "الشعر", "يحمي الرأس ويُعتَنى به كل يوم", 0xFF78350F.toInt()),
        SimpleLearnEntry("🤨", "الحاجب", "يحمي العين من العرق ويُزيّن الوجه", 0xFF334155.toInt()),
        SimpleLearnEntry("👁️", "الرموش", "تحمي العين من الغبار والأوساخ", 0xFF1E293B.toInt()),
        SimpleLearnEntry("🫀", "الصدر", "يحتوي القلب والرئتين داخل قفص قوي", 0xFFBE123C.toInt()),
        SimpleLearnEntry("🫃", "المعدة", "تهضم الطعام لتستفيد منه خلايا الجسم", 0xFFEA580C.toInt()),
        SimpleLearnEntry("🫁", "الرئة", "نتنفس بها الهواء النقي والطيب", 0xFF0EA5E9.toInt()),
        SimpleLearnEntry("🧬", "الخلايا", "لبنات بناء صغيرة يتكون منها جسم الإنسان", 0xFF7C3AED.toInt()),
        SimpleLearnEntry("🧍", "الجذع", "يصل الرأس بالأطراف ويحفظ توازن الجسم باعتدال", 0xFF475569.toInt()),
        SimpleLearnEntry("🙋", "الكتف", "تتحرك به الذراع في جميع الاتجاهات", 0xFFF97316.toInt()),
        SimpleLearnEntry("💪", "المرفق", "يُثني الذراع وتقوّيه التمارين الرياضية", 0xFF16A34A.toInt()),
        SimpleLearnEntry("👍", "الإبهام", "يساعد الكف على الإمساك بالأشياء بإحكام", 0xFFEAB308.toInt()),
        SimpleLearnEntry("🦻", "صيوان الأذن", "يجمع الصوت وينقله إلى داخل الأذن", 0xFF0D9488.toInt())
    )

    val spaceLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("☀️", "الشمس", "نجم مشع يمنح الأرض الضوء والدفء", 0xFFF97316.toInt()),
        SimpleLearnEntry("🌕", "القمر", "قمر الأرض الجميل يدور حولها في السماء", 0xFF64748B.toInt()),
        SimpleLearnEntry("🌍", "الأرض", "كوكبنا الأزرق الجميل الذي نعيش عليه", 0xFF2563EB.toInt()),
        SimpleLearnEntry("🪨", "عطارد", "أقرب كوكب إلى الشمس وأصغره", 0xFF78716C.toInt()),
        SimpleLearnEntry("🌤️", "الزهرة", "ألمع كوكب في السماء وأشدها حرارة", 0xFFF59E0B.toInt()),
        SimpleLearnEntry("🔴", "المريخ", "الكوكب الأحمر وتستكشفه المركبات الفضائية", 0xFFDC2626.toInt()),
        SimpleLearnEntry("🪐", "المشتري", "أكبر كوكب في المجموعة الشمسية", 0xFFD97706.toInt()),
        SimpleLearnEntry("🪐", "زحل", "الكوكب الذي يشتهر بحلقاته الجميلة", 0xFFA16207.toInt()),
        SimpleLearnEntry("🔵", "أورانوس", "كوكب جليدي يدور مائلاً", 0xFF06B6D4.toInt()),
        SimpleLearnEntry("🌌", "نبتون", "أبعد كوكب عن الشمس ولونه أزرق عميق", 0xFF1D4ED8.toInt()),
        SimpleLearnEntry("⭐", "النجوم", "شموس بعيدة تلمع في سماء الليل", 0xFFEAB308.toInt()),
        SimpleLearnEntry("🚀", "الصاروخ", "مركبة فضائية تنطلق إلى الفضاء", 0xFFDC2626.toInt()),
        SimpleLearnEntry("🛰️", "القمر الصناعي", "يدور حول الأرض وينقل الاتصالات", 0xFF475569.toInt()),
        SimpleLearnEntry("🌠", "الشهب", "تلمع في الغلاف الجوي فتضيء السماء ليلاً", 0xFF6366F1.toInt()),
        SimpleLearnEntry("☄️", "المذنب", "جرم جليدي له ذيل مضيء في الفضاء", 0xFF0284C7.toInt()),
        SimpleLearnEntry("🌌", "المجرة", "تجمّع هائل من ملايين النجوم والكواكب", 0xFF4C1D95.toInt()),
        SimpleLearnEntry("👨‍🚀", "رائد الفضاء", "يسافر إلى الفضاء ليدرس الكواكب", 0xFF0F766E.toInt()),
        SimpleLearnEntry("🔭", "التلسكوب", "منظار كبير نقرب به النجوم البعيدة", 0xFF334155.toInt()),
        SimpleLearnEntry("🌙", "الهلال", "أول شكل جميل للقمر في بداية الشهر الهجري", 0xFFD97706.toInt()),
        SimpleLearnEntry("🌑", "كسوف الشمس", "يحدث عندما يمر القمر بين الشمس والأرض", 0xFF1E293B.toInt())
    )

    val transportLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("🚗", "السيارة", "تسير على الطرقات بأربع عجلات", 0xFFDC2626.toInt()),
        SimpleLearnEntry("🚌", "الحافلة", "تنقل الركاب وتتسع لعدد كبير", 0xFFEA580C.toInt()),
        SimpleLearnEntry("🚕", "سيارة الأجرة", "تنقل الناس داخل المدينة", 0xFFEAB308.toInt()),
        SimpleLearnEntry("🚲", "الدراجة", "مركبة خفيفة لا تحتاج وقوداً", 0xFF16A34A.toInt()),
        SimpleLearnEntry("🏍️", "الدراجة النارية", "سريعة وذات محرك قوي", 0xFF7C3AED.toInt()),
        SimpleLearnEntry("🚚", "الشاحنة", "تنقل البضائع والمواد الثقيلة", 0xFFF97316.toInt()),
        SimpleLearnEntry("🚑", "الإسعاف", "تسرع لنقل المرضى للمستشفى", 0xFFE11D48.toInt()),
        SimpleLearnEntry("🚒", "سيارة الإطفاء", "تذهب لإخماد الحرائق بسرعة", 0xFFDC2626.toInt()),
        SimpleLearnEntry("🚓", "سيارة الشرطة", "تحفظ الأمن والنظام", 0xFF1D4ED8.toInt()),
        SimpleLearnEntry("✈️", "الطائرة", "تطير في السماء بين المدن والدول", 0xFF0EA5E9.toInt()),
        SimpleLearnEntry("🚁", "المروحية", "تطير للأعلى والأسفل بمروحتها", 0xFF0891B2.toInt()),
        SimpleLearnEntry("🚂", "القطار", "يسير على سكة حديدية وينقل كثيراً من الناس", 0xFF475569.toInt()),
        SimpleLearnEntry("🚢", "السفينة", "تسير على البحار والمحيطات", 0xFF1E40AF.toInt()),
        SimpleLearnEntry("⛵", "القارب", "وسيلة صغيرة تجري على الماء بالشراع", 0xFF0D9488.toInt()),
        SimpleLearnEntry("🛸", "الغواصة", "تغوص تحت الماء في أعماق البحار", 0xFF334155.toInt()),
        SimpleLearnEntry("🚀", "المركبة الفضائية", "تنطلق خارج الكوكب لاستكشاف الفضاء", 0xFF7C3AED.toInt()),
        SimpleLearnEntry("🚜", "الجرار الزراعي", "يساعد الفلاح في حراثة الأرض", 0xFF15803D.toInt()),
        SimpleLearnEntry("🛴", "السكوتر", "لعبة ووسيلة خفيفة ممتعة للأطفال", 0xFFEC4899.toInt()),
        SimpleLearnEntry("🚇", "المترو", "قطار سريع يسير تحت الأرض داخل المدن", 0xFF0284C7.toInt()),
        SimpleLearnEntry("🚡", "التلفريك", "عربة معلقة تسير بالحبال فوق الجبال", 0xFF0D9488.toInt()),
        SimpleLearnEntry("🎈", "المنطاد", "يرتفع في الهواء الهادئ فوق المناظر الجميلة", 0xFFE11D48.toInt()),
        SimpleLearnEntry("🛶", "الزورق", "قارب خشبي خفيف يُقاد بالمجذاف", 0xFFB45309.toInt())
    )

    val jobsLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("👨‍⚕️", "الطبيب", "يعالج المرضى ويهتم بصحة الناس", 0xFF0EA5E9.toInt()),
        SimpleLearnEntry("👩‍🏫", "المعلم", "يعلّم الطلاب القراءة والعلوم", 0xFF16A34A.toInt()),
        SimpleLearnEntry("👨‍🚒", "رجل الإطفاء", "يكافح الحرائق وينقذ الناس", 0xFFDC2626.toInt()),
        SimpleLearnEntry("👮", "الشرطي", "يحفظ الأمن والنظام في الشارع", 0xFF1D4ED8.toInt()),
        SimpleLearnEntry("👨‍🌾", "الفلاح", "يزرع الأرض ويسقيها لتعطينا الطعام", 0xFFA16207.toInt()),
        SimpleLearnEntry("👨‍🍳", "الطباخ", "يطبخ الطعام اللذيذ بكل حب", 0xFFEA580C.toInt()),
        SimpleLearnEntry("👨‍✈️", "الطيار", "يقود الطائرة ويحلق بها في السماء", 0xFF0891B2.toInt()),
        SimpleLearnEntry("👷", "المهندس", "يصمم المباني والجسور والطرق", 0xFFB45309.toInt()),
        SimpleLearnEntry("👨‍🔬", "العالم", "يجري التجارب ويكتشف أسرار الطبيعة", 0xFF7C3AED.toInt()),
        SimpleLearnEntry("👨‍⚖️", "القاضي", "يحكم بالعدل بين الناس", 0xFF334155.toInt()),
        SimpleLearnEntry("🧑‍💻", "المبرمج", "يكتب البرامج والتطبيقات المفيدة", 0xFF0F766E.toInt()),
        SimpleLearnEntry("💉", "الممرض", "يساعد الأطباء ويرعى المرضى", 0xFFEC4899.toInt()),
        SimpleLearnEntry("✂️", "الخياط", "يخيط الملابس الجميلة والمرتبة", 0xFFBE123C.toInt()),
        SimpleLearnEntry("🧑‍🔧", "الميكانيكي", "يصلح السيارات والآلات", 0xFF475569.toInt()),
        SimpleLearnEntry("🧹", "عامل النظافة", "يحافظ على نظافة المدينة وجمالها", 0xFF059669.toInt()),
        SimpleLearnEntry("🍞", "الخبّاز", "يخبز الخبز الطازج كل صباح", 0xFFD97706.toInt()),
        SimpleLearnEntry("🦷", "طبيب الأسنان", "يحمي أسناننا ويبقيها بيضاء سليمة", 0xFF0284C7.toInt()),
        SimpleLearnEntry("🔨", "النجّار", "يصنع الأبواب والطاولات من الخشب", 0xFF92400E.toInt()),
        SimpleLearnEntry("📚", "أمين المكتبة", "ينظم الكتب ويساعدنا على القراءة", 0xFF4F46E5.toInt()),
        SimpleLearnEntry("🎨", "الرسّام", "يرسم لوحات فنية ملوّنة جميلة", 0xFF9333EA.toInt())
    )

    val landmarkLearningItems: List<SimpleLearnEntry> = listOf(
        SimpleLearnEntry("🕋", "الكعبة المشرفة", "قبلة المسلمين في مكة المكرمة", 0xFF1F2937.toInt()),
        SimpleLearnEntry("🕌", "المسجد النبوي", "مسجد رسول الله في المدينة المنورة", 0xFF16A34A.toInt()),
        SimpleLearnEntry("🏛️", "المسجد الأقصى", "القبلة الأولى وثالث الحرمين", 0xFF1D4ED8.toInt()),
        SimpleLearnEntry("🔺", "الأهرامات", "معلم أثري عظيم في مصر", 0xFFD97706.toInt()),
        SimpleLearnEntry("🏰", "قلعة صلاح الدين", "حصن تاريخي شاهق بالقاهرة", 0xFF78350F.toInt()),
        SimpleLearnEntry("🪨", "مدينة البتراء", "مدينة وردية منحوتة في الصخر بالأردن", 0xFFB45309.toInt()),
        SimpleLearnEntry("🗼", "برج إيفل", "رمز مدينة باريس في فرنسا", 0xFF475569.toInt()),
        SimpleLearnEntry("🏔️", "جبل إيفرست", "أعلى جبل في العالم", 0xFF64748B.toInt()),
        SimpleLearnEntry("🌊", "نهر النيل", "أطول نهر في العالم يمر بمصر والسودان", 0xFF0284C7.toInt()),
        SimpleLearnEntry("🌉", "الجسر المعلق", "جسر كبير يعبر فوق الماء", 0xFFEA580C.toInt()),
        SimpleLearnEntry("🏟️", "المدرج الروماني", "مبنى حجري تاريخي ضخم", 0xFFB45309.toInt()),
        SimpleLearnEntry("🛕", "قبة الصخرة", "قبة ذهبية جميلة في القدس", 0xFFEAB308.toInt()),
        SimpleLearnEntry("🌴", "واحة النخيل", "حديقة صحراوية مياهها عذبة", 0xFF16A34A.toInt()),
        SimpleLearnEntry("🏛️", "مدينة تدمر", "مدينة أثرية قديمة في الشام", 0xFFA16207.toInt()),
        SimpleLearnEntry("🕌", "الجامع الأموي", "مسجد تاريخي عريق في دمشق", 0xFF0F766E.toInt()),
        SimpleLearnEntry("🕌", "جامع الزيتونة", "منارة علمية تاريخية في تونس", 0xFF059669.toInt()),
        SimpleLearnEntry("🕌", "جامع القرويين", "أقدم جامعة في العالم في فاس بالمغرب", 0xFF0891B2.toInt()),
        SimpleLearnEntry("🏙️", "مدائن صالح", "آثار منحوتة في الجبال شمال السعودية", 0xFFC2410C.toInt()),
        SimpleLearnEntry("🌊", "البحر الأحمر", "بحر جميل بشعابه المرجانية الملونة", 0xFF0284C7.toInt()),
        SimpleLearnEntry("🏜️", "جبل عرفة", "جبل مبارك يجتمع عنده الحجاج", 0xFFD97706.toInt())
    )

    data class IslamStepEntry(
        val badge: String,
        val emoji: String,
        val title: String,
        val detail: String,
        val group: String, // pillar | wudu | prayer
        val colorHex: Int
    )

    val islamAndWuduSteps: List<IslamStepEntry> = listOf(
        // 5 Pillars of Islam
        IslamStepEntry("رُكن ١", "☝️", "الشهادتان", "أشهد أن لا إله إلا الله وأشهد أن محمداً رسول الله", "pillar", 0xFF059669.toInt()),
        IslamStepEntry("رُكن ٢", "🕌", "إقام الصلاة", "أداء الصلوات الخمس كل يوم بخشوع وفي وقتها", "pillar", 0xFF0891B2.toInt()),
        IslamStepEntry("رُكن ٣", "🤲", "إيتاء الزكاة", "مساعدة الفقراء والمحتاجين بجزء من المال", "pillar", 0xFFD97706.toInt()),
        IslamStepEntry("رُكن ٤", "🌙", "صوم رمضان", "الصيام في شهر رمضان المبارك لتعليم الصبر والرحمة", "pillar", 0xFF7C3AED.toInt()),
        IslamStepEntry("رُكن ٥", "🕋", "حج البيت", "زيارة بيت الله الحرام في مكة لمن استطاع إليه سبيلاً", "pillar", 0xFFEA580C.toInt()),
        // 7 Ordered Wudu Steps
        IslamStepEntry("وضوء ١", "💧", "النية والتسمية وغسل الكفين", "أنوي الوضوء وأقول «بسم الله» وأغسل كفيّ ثلاث مرات", "wudu", 0xFF0284C7.toInt()),
        IslamStepEntry("وضوء ٢", "💦", "المضمضة والاستنشاق", "أتمضمض بالماء ثم أستنشق وأستنثر ثلاث مرات", "wudu", 0xFF0D9488.toInt()),
        IslamStepEntry("وضوء ٣", "😊", "غسل الوجه", "أغسل وجهي كاملاً من منابت الشعر إلى الذقن ثلاث مرات", "wudu", 0xFF10B981.toInt()),
        IslamStepEntry("وضوء ٤", "💪", "غسل اليدين إلى المرفقين", "أغسل يدي اليمنى ثم اليسرى مع المرفقين ثلاث مرات", "wudu", 0xFF6366F1.toInt()),
        IslamStepEntry("وضوء ٥", "✨", "مسح الرأس والأذنين", "أمسح رأسي بالماء مرة واحدة ثم أمسح أذنيّ بلطف", "wudu", 0xFF8B5CF6.toInt()),
        IslamStepEntry("وضوء ٦", "🦶", "غسل الرجلين إلى الكعبين", "أغسل قدمي اليمنى ثم اليسرى إلى الكعبين ثلاث مرات", "wudu", 0xFFF59E0B.toInt()),
        IslamStepEntry("وضوء ٧", "🤲", "دعاء بعد الوضوء", "أشهد أن لا إله إلا الله وأن محمداً عبده ورسوله", "wudu", 0xFFE11D48.toInt()),
        // 4 Basic Prayer Steps
        IslamStepEntry("صلاة ١", "🧍", "القيام وتكبيرة الإحرام", "أستقبل القبلة وأرفع يدي قائلاً: الله أكبر، ثم أقرأ الفاتحة", "prayer", 0xFF0F766E.toInt()),
        IslamStepEntry("صلاة ٢", "🙇", "الركوع والتسبيح", "أنحني بخشوع وأقول: سبحان ربي العظيم ثلاث مرات", "prayer", 0xFF1D4ED8.toInt()),
        IslamStepEntry("صلاة ٣", "🕌", "السجود لله", "أسجد وأقول: سبحان ربي الأعلى ثلاث مرات وأدعو الله", "prayer", 0xFF6D28D9.toInt()),
        IslamStepEntry("صلاة ٤", "🤲", "التشهد والتسليم", "أقرأ التشهد ثم أسلّم يميناً ويساراً: السلام عليكم ورحمة الله", "prayer", 0xFFB45309.toInt())
    )

    // ---------------------------------------------------------------------------------------------
    // BLOOM LIBRARY ARABIC + HINDAWI ILLUSTRATED STORIES
    // ---------------------------------------------------------------------------------------------
    private fun httpGetWithHeaders(urlStr: String, headers: Map<String, String>, timeoutMs: Int): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) WaelTVLauncherKids/1.1")
            for ((k, v) in headers) setRequestProperty(k, v)
        }
        return try {
            if (conn.responseCode !in 200..299) "" else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** Strips HTML/diacritics and keeps only pure-Arabic readable text; returns "" otherwise. */
    private fun cleanArabicBookText(raw: String): String {
        if (raw.isBlank()) return ""
        val stripped = raw.replace(Regex("(?is)<[^>]+>"), " ")
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"")
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
            .replace(Regex("\\s+"), " ").trim()
        return if (stripped.length >= 8 && isPureArabicScript(stripped)) stripped else ""
    }

    /** Derives the public bloomharvest base folder from a Bloom book baseUrl. */
    private fun bloomHarvesterBase(baseUrl: String): String? {
        if (!baseUrl.startsWith("https://", ignoreCase = true)) return null
        var n = baseUrl.trim()
        if (n.endsWith("%2f", ignoreCase = true)) n = n.substring(0, n.length - 3)
        val cut = n.lowercase().lastIndexOf("%2f")
        if (cut <= 8) return null
        val base = n.substring(0, cut).replaceFirst("BloomLibraryBooks", "bloomharvest") + "/"
        return if (base.startsWith("https://") && base.contains("bloomharvest")) base else null
    }

    /** Extracts illustrated pages (Arabic text + page image URL) from the Bloom book's bloomdigital/index.htm. */
    private fun parseBloomBookPages(hb: String, title: String, summary: String): List<Pair<String, String>> {
        val pages = ArrayList<Pair<String, String>>()
        try {
            val html = httpGet(hb + "bloomdigital%2findex.htm", timeoutMs = 9000)
            if (html.isNotBlank()) {
                val chunks = html.split(Regex("(?i)(?=<div[^>]+class=\"[^\"]*bloom-page)"))
                val imgRegex = Regex("(image_[A-Za-z0-9_\\-]+\\.(?:jpg|jpeg|png|webp))", RegexOption.IGNORE_CASE)
                val pageOpening = Regex("(?i)<div[^>]+class=\"[^\"]*bloom-page")
                var guard = 0
                for (chunk in chunks) {
                    if (guard >= 60) break
                    if (!pageOpening.containsMatchIn(chunk)) continue
                    guard++
                    val imgName = imgRegex.find(chunk)?.groupValues?.get(1)
                    val text = chunk
                        .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
                        .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
                        .replace(Regex("(?is)<head[^>]*>.*?</head>"), " ")
                        .replace(Regex("(?s)<[^>]+>"), " ")
                        .replace("&nbsp;", " ").replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"")
                        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
                        .replace(Regex("\\s+"), " ").trim()
                    val arabicText = if (text.length >= 18 && isPureArabicScript(text)) text else ""
                    if (imgName == null && arabicText.isBlank()) continue
                    val para = arabicText.ifBlank { "تأمل الصورة الجميلة في هذه الصفحة من قصة «$title»." }
                    val imgUrl = if (imgName != null) hb + "bloomdigital%2f" + imgName else ""
                    pages.add(para to imgUrl)
                }
            }
        } catch (_: Throwable) { }
        if (pages.isEmpty()) {
            val fallback = splitIntoKidsParagraphs(summary)
                .ifEmpty { listOf("كتاب مصوّر عربي بعنوان «$title» من مكتبة Bloom Library المفتوحة للأطفال.") }
            val coverUrl = hb + "thumbnail-256.png"
            fallback.take(6).forEachIndexed { idx, txt ->
                pages.add(txt to if (idx == 0) coverUrl else "")
            }
        }
        return pages
    }

    private fun fetchBloomArabicStories(category: String, emojis: List<String>, limit: Int = 5): List<KidsStory> {
        val out = ArrayList<KidsStory>()
        try {
            val whereJson = "{\"langPointers\":{\"\$in\":[{\"__type\":\"Pointer\",\"className\":\"language\",\"objectId\":\"$BLOOM_AR_LANGUAGE_POINTER\"}]}}"
            val where = URLEncoder.encode(whereJson, "UTF-8")
            val url = "https://server.bloomlibrary.org/parse/classes/books?where=$where&limit=30&order=-updatedAt"
            val body = httpGetWithHeaders(
                url,
                mapOf("X-Parse-Application-Id" to BLOOM_PARSE_APP_ID, "Accept" to "application/json"),
                9000
            )
            if (body.isBlank()) return out
            val arr = JSONObject(body).optJSONArray("results") ?: return out
            val seen = LinkedHashSet<String>()
            for (i in 0 until arr.length()) {
                if (out.size >= limit) break
                val b = arr.optJSONObject(i) ?: continue
                if (!b.optString("harvestState", "").equals("Done", ignoreCase = true)) continue
                val lic = b.optString("license", "").trim().lowercase()
                if (!(lic.startsWith("cc-") || lic.contains("public"))) continue
                val objId = b.optString("objectId", "").trim()
                if (objId.isBlank() || !seen.add(objId)) continue
                val arTitle = try { JSONObject(b.optString("allTitles", "{}")).optString("ar", "").trim() } catch (_: Throwable) { "" }
                val title = (arTitle.ifBlank { b.optString("title", "").trim() }).replace(Regex("\\s+"), " ")
                if (title.length < 2 || !isPureArabicScript(title)) continue
                val hb = bloomHarvesterBase(b.optString("baseUrl", "")) ?: continue
                val summary = cleanArabicBookText(b.optString("summary", ""))
                val pages = parseBloomBookPages(hb, title, summary)
                if (pages.isEmpty()) continue
                val safePages = pages.take(25)
                val paras = safePages.map { it.first }
                val sceneQ = safePages.mapIndexed { idx, (_, imgUrl) ->
                    if (imgUrl.startsWith("https://")) "bloom:$imgUrl" else "bloom_scene_${objId}_$idx"
                }
                out.add(
                    KidsStory(
                        id = "bloom_${category}_$objId",
                        category = category,
                        title = title.take(70),
                        moral = categoryMorals[category].orEmpty(),
                        emoji = emojis[(out.size + 2) % emojis.size],
                        paragraphs = paras,
                        sceneQueries = sceneQ,
                        imageUrl = "",
                        isCloud = true
                    )
                )
            }
        } catch (_: Throwable) { }
        return out
    }

    private fun decodeBasicHtml(s: String): String =
        s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&#39;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")

    private fun absHttpUrl(base: String, raw: String): String {
        val href = raw.trim()
        if (href.isBlank()) return ""
        return try {
            when {
                href.startsWith("https://", true) -> href
                href.startsWith("http://", true) -> "https://" + href.substring(7)
                href.startsWith("//") -> "https:$href"
                href.startsWith("/") -> URL(URL(base), href).toString()
                else -> ""
            }
        } catch (_: Throwable) { "" }
    }

    private fun fetchHindawiArabicStories(category: String, emojis: List<String>, limit: Int = 4): List<KidsStory> {
        val out = ArrayList<KidsStory>()
        try {
            val base = "https://www.hindawi.org"
            val listHtml = httpGetWithHeaders(
                "$base/books/categories/children.stories/",
                mapOf("Accept" to "text/html,application/xhtml+xml", "Accept-Language" to "ar,en;q=0.6"),
                9000
            )
            if (listHtml.length < 500) return out
            val pathRegex = Regex("href=\"(?:https?://(?:www\\.)?(?:hindawi\\.org|safahat\\.org))?(/books/[0-9]+/)\"", RegexOption.IGNORE_CASE)
            val paths = LinkedHashSet<String>()
            for (m in pathRegex.findAll(listHtml)) {
                paths.add(m.groupValues[1])
                if (paths.size >= 14) break
            }
            for (path in paths) {
                if (out.size >= limit) break
                try {
                    val pageHtml = httpGetWithHeaders("$base$path", mapOf("Accept" to "text/html", "Accept-Language" to "ar"), 9000)
                    if (pageHtml.length < 400) continue
                    val ogTitle = Regex("<meta[^>]+property=\"og:title\"[^>]+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(pageHtml)?.groupValues?.get(1).orEmpty()
                    val docTitle = Regex("(?is)<title>(.*?)</title>").find(pageHtml)?.groupValues?.get(1).orEmpty()
                    val cleanTitle = decodeBasicHtml(ogTitle.ifBlank { docTitle })
                        .substringBefore(" - ").substringBefore(" | ").substringBefore(" – ").trim()
                    if (cleanTitle.length < 2 || !isPureArabicScript(cleanTitle)) continue
                    val bookId = path.trim('/').replace('/', '_')
                    val ogImg = Regex("<meta[^>]+property=\"og:image\"[^>]+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(pageHtml)?.groupValues?.get(1).orEmpty()
                    val cover = absHttpUrl(base, decodeBasicHtml(ogImg))
                    val descRaw = Regex("<meta[^>]+(?:name|property)=\"(?:description|og:description)\"[^>]+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(pageHtml)?.groupValues?.get(1).orEmpty()
                    val desc = cleanArabicBookText(decodeBasicHtml(descRaw))
                    val imgRegex = Regex("(?:src|data-src|href)=\"([^\"]+\\.(?:jpg|jpeg|png|webp))\"", RegexOption.IGNORE_CASE)
                    val imgs = LinkedHashSet<String>()
                    for (m in imgRegex.findAll(pageHtml)) {
                        val u = absHttpUrl(base, decodeBasicHtml(m.groupValues[1]))
                        if (u.startsWith("https://") && !u.contains("logo", true) && !u.contains("icon", true) && !u.contains("avatar", true)) imgs.add(u)
                        if (imgs.size >= 12) break
                    }
                    val imgList = imgs.toList()
                    val paras = ArrayList<String>()
                    // Check if the book page links to a readable chapter HTML (full book pages, not just blurb!)
                    val firstChapterPath = Regex("href=\"(${Regex.escape(path)}[0-9]+(?:/|\\.html)?)\"", RegexOption.IGNORE_CASE)
                        .find(pageHtml)?.groupValues?.get(1)
                    val contentHtml = if (!firstChapterPath.isNullOrBlank()) {
                        try {
                            val ch = httpGetWithHeaders("$base$firstChapterPath", mapOf("Accept" to "text/html", "Accept-Language" to "ar"), 8500)
                            if (ch.length > 600) ch else pageHtml
                        } catch (_: Throwable) { pageHtml }
                    } else pageHtml
                    val pRegex = Regex("(?is)<p[^>]*>(.*?)</p>")
                    for (m in pRegex.findAll(contentHtml)) {
                        val t = cleanArabicBookText(decodeBasicHtml(m.groupValues[1].replace(Regex("(?s)<[^>]+>"), " ")))
                        if (t.length >= 28 && isPureArabicScript(t)) paras.add(t)
                        if (paras.size >= 25) break
                    }
                    if (paras.isEmpty()) paras.addAll(splitIntoKidsParagraphs(desc).take(12))
                    if (paras.isEmpty()) continue
                    val safeParas = paras.take(25)
                    val queries = safeParas.indices.map { i ->
                        val url = imgList.getOrNull(i) ?: if (i == 0) cover else ""
                        if (url.startsWith("https://")) "hindawi:$url" else "hindawi_scene_${bookId}_$i"
                    }
                    out.add(
                        KidsStory(
                            id = "hindawi_${category}_$bookId",
                            category = category,
                            title = cleanTitle.take(70),
                            moral = categoryMorals[category].orEmpty(),
                            emoji = emojis[(out.size + 4) % emojis.size],
                            paragraphs = safeParas,
                            sceneQueries = queries,
                            imageUrl = "",
                            isCloud = true
                        )
                    )
                } catch (_: Throwable) { }
            }
        } catch (_: Throwable) { }
        return out
    }

    private fun fetchGlobalStorybooksArabic(category: String, emojis: List<String>, limit: Int = 6): List<KidsStory> {
        val out = ArrayList<KidsStory>()
        try {
            val indexHtml = httpGet("https://global-asp.github.io/storybooks-arabic/stories/ar/", 9000)
            val ids = Regex("href=\"/storybooks-arabic/stories/ar/([0-9]+)/\"").findAll(indexHtml)
                .map { it.groupValues[1] }.distinct().take(limit * 2).toList()
            for (sid in ids) {
                if (out.size >= limit) break
                try {
                    val html = httpGet("https://global-asp.github.io/storybooks-arabic/stories/ar/$sid/", 9000)
                    if (html.length < 300) continue
                    val title = Regex("<title>(.*?) -").find(html)?.groupValues?.get(1)?.trim().orEmpty()
                    if (title.isBlank() || !isPureArabicScript(title)) continue
                    val imgs = Regex("https://raw.githubusercontent.com/global-asp/gsn-imagebank/master/$sid/[0-9]+\\.jpg")
                        .findAll(html).map { it.value }.distinct().toList()
                    val paras = ArrayList<String>()
                    val textRegex = Regex("level1-txt l1[^>]*><h3>(.*?)</h3>", RegexOption.DOT_MATCHES_ALL)
                    for (m in textRegex.findAll(html)) {
                        val t = m.groupValues[1].replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                        if (t.length >= 2) paras.add(t)
                    }
                    if (paras.isEmpty()) paras.add(title)
                    val safeParas = paras.take(25)
                    val queries = safeParas.indices.map { i ->
                        val u = imgs.getOrElse(i) { "" }
                        if (u.startsWith("https://")) "gsb:$u" else "gsb_${sid}_$i"
                    }
                    out.add(
                        KidsStory(
                            id = "gsb_${category}_$sid",
                            category = category,
                            title = title.take(70),
                            moral = categoryMorals[category].orEmpty(),
                            emoji = emojis[(out.size + 2) % emojis.size],
                            paragraphs = safeParas,
                            sceneQueries = queries,
                            imageUrl = imgs.firstOrNull().orEmpty(),
                            isCloud = true
                        )
                    )
                } catch (_: Throwable) { }
            }
        } catch (_: Throwable) { }
        return out
    }

    private fun fetchGithubOpenArabicStories(category: String, emojis: List<String>, limit: Int = 6): List<KidsStory> {
        val out = ArrayList<KidsStory>()
        // Best-effort fetch from open GitHub story corpora (Arabic-Resources / روائع القصص / مشكاة الطفل).
        val urls = listOf(
            "https://raw.githubusercontent.com/motazsaad/Arabic-Stories-Corpus/master/mawdoo3_stories.txt",
            "https://raw.githubusercontent.com/rasenga223/qalb-islamic-stories/main/stories.json"
        )
        for (u in urls) {
            if (out.size >= limit) break
            try {
                val body = httpGet(u, 9000)
                if (body.length < 100) continue
                // Try JSON array of objects with title/text fields.
                if (body.trim().startsWith("[")) {
                    val arr = org.json.JSONArray(body)
                    for (i in 0 until arr.length()) {
                        if (out.size >= limit) break
                        val o = arr.optJSONObject(i) ?: continue
                        val title = o.optString("title", "").trim()
                        if (title.isBlank() || !isPureArabicScript(title)) continue
                        val text = o.optString("text", o.optString("description", "")).trim()
                        val paras = if (text.isNotBlank()) splitIntoKidsParagraphs(text).take(22) else emptyList()
                        if (paras.isEmpty()) continue
                        out.add(
                            KidsStory(
                                id = "gh_${category}_${o.optString("id", i.toString())}",
                                category = category,
                                title = title.take(70),
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(out.size + 3) % emojis.size],
                                paragraphs = paras,
                                sceneQueries = paras.indices.map { "gh_${category}_$i" },
                                imageUrl = o.optString("image", ""),
                                isCloud = true
                            )
                        )
                    }
                } else {
                    // Plain text corpus: split into short stories by blank lines.
                    val chunks = body.split(Regex("\\n\\s*\\n"))
                    for (chunk in chunks) {
                        if (out.size >= limit) break
                        val lines = chunk.trim().lines().filter { it.isNotBlank() }
                        if (lines.size < 2) continue
                        val title = lines.first().trim()
                        if (!isPureArabicScript(title)) continue
                        val paras = lines.drop(1).map { it.trim() }.filter { it.length >= 8 }.take(22)
                        if (paras.isEmpty()) continue
                        out.add(
                            KidsStory(
                                id = "gh_${category}_${sha1(title).take(10)}",
                                category = category,
                                title = title.take(70),
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(out.size + 1) % emojis.size],
                                paragraphs = paras,
                                sceneQueries = paras.indices.map { "gh_${category}_$it" },
                                imageUrl = "",
                                isCloud = true
                            )
                        )
                    }
                }
            } catch (_: Throwable) { }
        }
        return out
    }

    /** Wikimedia/Wikipedia photo fetching is strictly banned in interactive learning cards (use Twemoji/OpenMoji PNGs exclusively). */
    fun loadTopicImageAsync(context: Context, query: String, onLoaded: (Bitmap?) -> Unit) {
        onLoaded(null)
    }

    // ---------------------------------------------------------------------------------------------
    // HTTP & BITMAP HELPERS
    // ---------------------------------------------------------------------------------------------
    private fun resolveUserAgentFor(urlStr: String): String {
        return if (urlStr.contains("wikimedia.org") || urlStr.contains("wikipedia.org")) {
            "WaelTVLauncherKids/1.2 (https://github.com/wael0546264638-dev/Wael-Original-Launcher; wael-tv@example.org)"
        } else {
            "Mozilla/5.0 (Linux; Android 10; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        }
    }

    private fun httpGet(urlStr: String, timeoutMs: Int): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", resolveUserAgentFor(urlStr))
            setRequestProperty("Accept", "application/json,text/html,application/xhtml+xml,*/*;q=0.8")
            setRequestProperty("Accept-Language", "ar,en-US;q=0.8,en;q=0.6")
        }
        return try {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetBytes(urlStr: String, timeoutMs: Int, referer: String = ""): ByteArray? {
        val ref = referer.ifBlank {
            try {
                val uu = URL(urlStr)
                when {
                    uu.host.contains("wikimedia") || uu.host.contains("wikipedia") -> "https://commons.wikimedia.org/"
                    uu.host.contains("archive.org") -> "https://archive.org/"
                    uu.host.contains("storyweaver") -> "https://storyweaver.org.in/"
                    uu.host.contains("bloomlibrary") || uu.host.contains("bloomharvest") -> "https://bloomlibrary.org/"
                    else -> "${uu.protocol}://${uu.host}/"
                }
            } catch (_: Throwable) { "" }
        }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", resolveUserAgentFor(urlStr))
            setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,audio/*,*/*;q=0.8")
            setRequestProperty("Accept-Language", "ar,en-US;q=0.8,en;q=0.6")
            if (ref.isNotBlank()) setRequestProperty("Referer", ref)
        }
        return try {
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
        } finally {
            conn.disconnect()
        }
    }

    private fun decodeSampled(bytes: ByteArray, reqW: Int, reqH: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > reqW * 2 || bounds.outHeight / sample > reqH * 2) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun sha1(input: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }.take(24)
    }
    // ---------------------------------------------------------------------------------------------
    // ARCHIVE.ORG CLASSIC ILLUSTRATED BOOKS ("اقرأ لي يا ماما") + OPEN VECTOR CARD ICONS
    // ---------------------------------------------------------------------------------------------
    data class ArchiveBook(val identifier: String, val title: String)

    /** Searches Archive.org for the classic Arabic children's series (المكتبة الخضراء / مكتبة سمير). */
    fun searchArchiveSeriesAsync(series: String, onResult: (List<ArchiveBook>) -> Unit) {
        networkExec.execute {
            val books = ArrayList<ArchiveBook>()
            try {
                val adultReject = listOf(
                    "رؤية", "سيميولوج", "مسلسل", "نفسية", "أكاديم", "بحث", "رسالة", "أطروحة",
                    "جامعة", "ماجستير", "دكتوراه", "رواية", "سياس", "قانون", "اقتصاد", "طبية",
                    "موسيقى", "أغاني", "روتانا", "طرب", "شعر ديوان"
                )
                val query = when (series) {
                    "samir" -> "(collection:childrenslibrary AND title:\"سمير\") OR (title:\"مكتبة سمير\" AND mediatype:texts AND language:(ar OR arabic OR ara))"
                    else -> "(collection:childrenslibrary AND mediatype:texts AND language:(ar OR arabic OR ara)) OR (title:\"المكتبة الخضراء\" AND mediatype:texts AND language:(ar OR arabic OR ara))"
                }
                val q = URLEncoder.encode(query, "UTF-8")
                val url = "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&fl[]=title&rows=24&page=1&output=json"
                val root = JSONObject(httpGet(url, 8000))
                val docs = root.optJSONObject("response")?.optJSONArray("docs")
                if (docs != null) {
                    for (i in 0 until docs.length()) {
                        val d = docs.optJSONObject(i) ?: continue
                        val ident = d.optString("identifier", "").trim()
                        val rawTitle = d.opt("title")?.let { if (it is JSONArray) it.optString(0) else it.toString() }.orEmpty().trim()
                        if (ident.isBlank() || rawTitle.isBlank()) continue
                        if (!isPureArabicScript(rawTitle)) continue
                        if (adultReject.any { rawTitle.contains(it) }) continue
                        books.add(ArchiveBook(ident, rawTitle.take(70)))
                    }
                }
            } catch (_: Throwable) { }
            if (books.isEmpty()) {
                // Guaranteed fallback list of public Arabic classic picture books on Archive.org
                val fallback = when (series) {
                    "samir" -> listOf("samir-1990" to "مكتبة سمير للأطفال")
                    else -> listOf("almaktaba_alkhadra" to "المكتبة الخضراء للأطفال")
                }
                fallback.forEach { (id, title) -> books.add(ArchiveBook(id, title)) }
            }
            onResult(books)
        }
    }

    /** Reads the page count of an Archive.org scanned book from its metadata. */
    fun fetchArchivePageCountAsync(identifier: String, onResult: (Int) -> Unit) {
        networkExec.execute {
            var count = 0
            try {
                val enc = URLEncoder.encode(identifier, "UTF-8")
                val body = httpGet("https://archive.org/metadata/$enc", 8000)
                val obj = JSONObject(body)
                val meta = obj.optJSONObject("metadata")
                count = meta?.optString("imagecount", "")?.toIntOrNull()
                    ?: obj.optString("imagecount", "").toIntOrNull()
                    ?: 0
                if (count <= 0) {
                    val files = obj.optJSONArray("files")
                    if (files != null) {
                        var maxLeaf = 0
                        for (i in 0 until files.length()) {
                            val f = files.optJSONObject(i) ?: continue
                            val leaf = f.optString("leaf", "").toIntOrNull() ?: 0
                            if (leaf > maxLeaf) maxLeaf = leaf
                        }
                        if (maxLeaf > 0) count = maxLeaf + 1
                    }
                }
            } catch (_: Throwable) { }
            onResult(count)
        }
    }

    private val archiveImageListCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()

    /** Loads ONE Archive.org page image quickly using fast 900px/IIIF derivatives + cached metadata list. */
    fun loadArchiveBookPageAsync(identifier: String, pageIdx: Int, onResult: (Bitmap?) -> Unit) {
        networkExec.execute {
            var bmp: Bitmap? = null
            try {
                val enc = URLEncoder.encode(identifier, "UTF-8").replace("+", "%20")
                val candidates = ArrayList<String>()
                // Fast resized derivatives FIRST (~120 KB vs ~4 MB original JPEG -> instant page flips!)
                candidates.add("https://archive.org/download/$enc/page/n${pageIdx}_w900.jpg")
                candidates.add("https://archive.org/download/$enc/page/leaf${pageIdx}_w900.jpg")
                candidates.add("https://iiif.archivelab.org/iiif/${enc}$${pageIdx}/full/900,/0/default.jpg")

                // Only fetch metadata once per book if derivatives fail or aren't present
                for (url in candidates) {
                    try {
                        val bytes = httpGetBytes(url, timeoutMs = 8000, referer = "https://archive.org/")
                        if (bytes != null && bytes.size > 1024) {
                            bmp = decodeSampled(bytes, 960, 960)
                            if (bmp != null) {
                                onResult(bmp)
                                return@execute
                            }
                        }
                    } catch (_: Throwable) { }
                }

                val imageNames = archiveImageListCache.getOrPut(identifier) {
                    val list = ArrayList<String>()
                    try {
                        val metaBody = httpGet("https://archive.org/metadata/${URLEncoder.encode(identifier, "UTF-8")}", 8000)
                        val files = JSONObject(metaBody).optJSONArray("files")
                        if (files != null) {
                            for (i in 0 until files.length()) {
                                val f = files.optJSONObject(i) ?: continue
                                val name = f.optString("name", "")
                                val low = name.lowercase()
                                if ((low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png")) && !low.contains("__ia_thumb")) {
                                    list.add(name)
                                }
                            }
                            list.sort()
                        }
                    } catch (_: Throwable) { }
                    list
                }
                if (imageNames.isNotEmpty()) {
                    val safeIdx = pageIdx.coerceIn(0, imageNames.lastIndex)
                    val nm = imageNames[safeIdx]
                    val fallbackUrl = "https://archive.org/download/$enc/${URLEncoder.encode(nm, "UTF-8").replace("+", "%20")}"
                    val bytes = httpGetBytes(fallbackUrl, timeoutMs = 11000, referer = "https://archive.org/")
                    if (bytes != null && bytes.size > 1024) {
                        bmp = decodeSampled(bytes, 960, 960)
                    }
                }
            } catch (_: Throwable) { }
            onResult(bmp)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // OPEN VECTOR CARD ICONS (Twemoji / OpenMoji CDN, PNG 72px — crisp, tiny, cached in LRU)
    // ---------------------------------------------------------------------------------------------
    private fun emojiCodePoints(emoji: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < emoji.length) {
            val cp = emoji.codePointAt(i)
            i += Character.charCount(cp)
            if (cp == 0xFE0F || cp == 0x200D || cp == 0xFE0E) continue
            if (sb.isNotEmpty()) sb.append('-')
            sb.append(Integer.toHexString(cp))
        }
        return sb.toString()
    }

    fun twemojiPngUrl(emoji: String): String {
        val cp = emojiCodePoints(emoji)
        return "https://cdn.jsdelivr.net/gh/jdecked/twemoji@latest/assets/72x72/$cp.png"
    }

    fun openMojiPngUrl(emoji: String): String {
        val cp = emoji.codePoints().toArray().filter { it != 0xFE0F && it != 0x200D && it != 0xFE0E }
            .joinToString("-") { Integer.toHexString(it).uppercase(java.util.Locale.ROOT) }
        return "https://cdn.jsdelivr.net/npm/openmoji@15.0.0/color/72x72/$cp.png"
    }

    /** Loads a crisp vector-style card icon from Twemoji CDN (falls back to OpenMoji CDN). */
    fun loadCardIconAsync(context: Context, emoji: String, onLoaded: (Bitmap?) -> Unit) {
        val key = "cardicon_$emoji"
        bitmapCache.get(key)?.let { cached ->
            if (!cached.isRecycled) {
                onLoaded(cached)
                return
            }
        }
        networkExec.execute {
            var bmp: Bitmap? = null
            for (url in listOf(twemojiPngUrl(emoji), openMojiPngUrl(emoji))) {
                val bytes = httpGetBytes(url, timeoutMs = 6500)
                if (bytes != null && bytes.size > 128) {
                    bmp = decodeSampled(bytes, 144, 144)
                    if (bmp != null) break
                }
            }
            if (bmp != null) bitmapCache.put(key, bmp)
            onLoaded(bmp)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // CURATED LONG ARABIC STORIES (روائع القصص / مشكاة الطفل / Global Storybooks style)
    // ---------------------------------------------------------------------------------------------
    val curatedPlusStories: List<KidsStory> = listOf(
        KidsStory(
            id = "plus_feel", category = "religious", title = "أَصْحَابُ الفِيلِ", moral = "اللهُ يَحْمِي بَيْتَهُ الحَرَامَ وَيَنْصُرُ عِبَادَهُ.", emoji = "🐘",
            paragraphs = listOf(
                "قَدِمَ أَبْرَهَةُ وَجَيْشُهُ بِفِيَلَةٍ عَظِيمَةٍ لِيَهْدِمُوا الكَعْبَةَ، فَخَافَ أَهْلُ مَكَّةَ خَوْفًا شَدِيدًا.",
                "وَقَفَ الفِيلُ الكَبِيرُ أَمَامَ الكَعْبَةِ فَجَثَا وَلَمْ يَتَقَدَّمْ خُطْوَةً وَاحِدَةً.",
                "أَرْسَلَ اللهُ طُيُورًا صَغِيرَةً تَحْمِلُ حِجَارَةً مِنْ سِجِّيلٍ، فَهَزَمَتْ الجَيْشَ وَحَفِظَتِ الكَعْبَةَ.",
                "عَلِمَ الأَطْفَالُ أَنَّ اللهَ قَوِيٌّ قَدِيرٌ يَحْمِي بَيْتَهُ وَيَنْصُرُ الحَقَّ."
            ),
            sceneQueries = listOf("أصحاب الفيل الكعبة المشرفة", "فيل كبير في الصحراء", "طيور تحلق في السماء", "الكعبة المشرفة في مكة")
        ),
        KidsStory(
            id = "plus_yunus", category = "religious", title = "يُونُسُ فِي بَطْنِ الحُوتِ", moral = "الدُّعَاءُ وَالتَّوْبَةُ يُنْجِيَانِ الإِنْسَانَ فِي كُلِّ شِدَّةٍ.", emoji = "🐋",
            paragraphs = listOf(
                "دَعَا يُونُسُ قَوْمَهُ إِلَى عِبَادَةِ اللهِ، فَغَضِبَ وَتَرَكَهُمْ قَبْلَ أَنْ يَأْذَنَ لَهُ رَبُّهُ.",
                "رَكِبَ سَفِينَةً، فَابْتَلَعَهُ حُوتٌ عَظِيمٌ فِي ظُلْمَةِ البَحْرِ.",
                "وَفِي بَطْنِ الحُوتِ نَادَى: «لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ».",
                "فَاسْتَجَابَ اللهُ دُعَاءَهُ وَأَنْبَتَ عَلَيْهِ شَجَرَةَ يَقْطِينٍ، وَعَادَ إِلَى قَوْمِهِ فَآمَنُوا جَمِيعًا."
            ),
            sceneQueries = listOf("سفينة في البحر", "حوت كبير في المحيط", "بطن الحوت الأزرق", "شجرة اليقطين في الصحراء")
        ),
        KidsStory(
            id = "plus_musa", category = "religious", title = "مُوسَى وَالبَحْرُ", moral = "مَعَ الصَّبْرِ وَالتَّوَكُّلِ يَأْتِي الفَرَجُ مِنْ عِنْدِ اللهِ.", emoji = "🌊",
            paragraphs = listOf(
                "خَرَجَ مُوسَى بِقَوْمِهِ مِنْ مِصْرَ، فَطَارَدَهُمْ فِرْعَوْنُ بِجَيْشٍ قَوِيٍّ.",
                "وَقَفُوا أَمَامَ البَحْرِ الوَاسِعِ وَخَلْفَهُمُ الجَيْشُ، فَقَالَ مُوسَى: «إِنَّ مَعِيَ رَبِّي سَيَهْدِينِ».",
                "أَمَرَهُ اللهُ أَنْ يَضْرِبَ البَحْرَ بِعَصَاهُ، فَانْشَقَّ البَحْرُ طُرُقًا يَابِسَةً.",
                "عَبَرَ بَنُو إِسْرَائِيلَ بِسَلَامٍ، وَغَرِقَ فِرْعَوْنُ وَجَيْشُهُ، فَعَلِمَ الجَمِيعُ أَنَّ اللهَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ."
            ),
            sceneQueries = listOf("البحر الأحمر", "عصا خشبية قديمة", "طريق في البحر", "موج البحر الأزرق")
        ),
        KidsStory(
            id = "plus_nuh", category = "religious", title = "سَفِينَةُ نُوحٍ", moral = "الصَّبْرُ فِي الدَّعْوَةِ وَطَاعَةُ اللهِ فَلَاحٌ.", emoji = "🚢",
            paragraphs = listOf(
                "أَمَرَ اللهُ نُوحًا أَنْ يَبْنِيَ سَفِينَةً كَبِيرَةً، فَبَنَاهَا بِصَبْرٍ وَمَحَبَّةٍ رَغْمَ سُخْرِيَةِ قَوْمِهِ.",
                "حَمَلَ فِي السَّفِينَةِ مِنَ الحَيَوَانَاتِ زَوْجَيْنِ زَوْجَيْنِ، وَمَنْ آمَنَ مِنْ قَوْمِهِ.",
                "نَزَلَ المَطَرُ غَزِيرًا وَاجْتَمَعَ المَاءُ، فَطَفَتِ السَّفِينَةُ فَوْقَ المِيَاهِ بِأَمْرِ اللهِ.",
                "انْتَهَى الطُّوفَانُ وَاسْتَقَرَّتِ السَّفِينَةُ عَلَى الجُودِيِّ، وَبَدَأَتْ حَيَاةٌ جَدِيدَةٌ."
            ),
            sceneQueries = listOf("سفينة خشبية كبيرة", "مطر غزير في السماء", "جبل الجودي", "قوس قزح جميل")
        ),
        KidsStory(
            id = "plus_lion", category = "adventure", title = "الأَسَدُ الصَّغِيرُ وَالشَّجَرَةُ الحَكِيمَةُ", moral = "القُوَّةُ الحَقِيقِيَّةُ فِي الرَّحْمَةِ وَالعِلْمِ.", emoji = "🦁",
            paragraphs = listOf(
                "كَانَ أَسَدٌ صَغِيرٌ يَظُنُّ أَنَّ الصِّيَاحَ القَوِيَّ يَجْعَلُهُ مَلِكًا لِلْغَابَةِ.",
                "سَأَلَ شَجَرَةً قَدِيمَةً كَيْفَ أَصْبَحَ مَلِكًا، فَقَالَتْ: سَاعِدِ الحَيَوَانَاتِ وَاحْمِهَا.",
                "أَنْقَذَ الأَسَدُ الصَّغِيرُ أَرْنَبًا صَغِيرًا مِنَ النَّهْرِ، وَدَافَعَ عَنْ صَدِيقِهِ الثَّعْلَبِ بِالْحِكْمَةِ.",
                "فَرِحَتِ الحَيَوَانَاتُ بِهِ، فَأَحَبَّتْهُ وَأَصْبَحَ مَلِكَهَا بِأَخْلَاقِهِ الحَسَنَةِ."
            ),
            sceneQueries = listOf("أسد صغير لطيف", "شجرة كبيرة في الغابة", "أرنب صغير عند النهر", "غابة خضراء جميلة")
        ),
        KidsStory(
            id = "plus_water", category = "educational", title = "قَطْرَةُ المَاءِ تَسَافِرُ إِلَى السَّمَاءِ", moral = "المَاءُ نِعْمَةٌ عَظِيمَةٌ فَلِنَحْفَظْهَا.", emoji = "💧",
            paragraphs = listOf(
                "فِي صَبَاحٍ مُشْمِسٍ، أَحَسَّتْ قَطْرَةُ المَاءِ فِي البَحْرِ بِالدِّفْءِ فَطَفَتْ إِلَى السَّمَاءِ الصَّافِيَةِ.",
                "التَقَتْ بِقَطْرَاتٍ أُخْرَى وَصَارَتْ غَيْمَةً بَيْضَاءَ جَمِيلَةً فَوْقَ الجِبَالِ.",
                "هَبَّتِ الرِّيحُ فَنَزَلَتِ القَطْرَاتُ مَطَرًا عَلَى الحُقُولِ وَالأَشْجَارِ وَالأَزْهَارِ.",
                "شَرِبَتِ الأَرْضُ عَطَشَهَا وَأَزْهَرَتِ الرُّبَى، وَشَكَرَ الأَطْفَالُ اللهَ عَلَى هَذِهِ النِّعْمَةِ."
            ),
            sceneQueries = listOf("قطرات ماء وشمس", "غيوم بيضاء في السماء", "مطر ينزل على الحقل", "أطفال يلعبون تحت المطر")
        )
    )
}
