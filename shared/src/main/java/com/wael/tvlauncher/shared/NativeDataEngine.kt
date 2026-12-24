package com.wael.tvlauncher.shared

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors

/**
 * Pure JDK + Android SDK live data engine replacing WebView/liveApi.js polling.
 * Uses HttpURLConnection, ExecutorService, org.json, and XmlPullParser (zero extra Gradle deps).
 * Persists data locally and emits Push Events ONLY when data changes.
 */
object NativeDataEngine {
    private const val LIVE_PREFS_NAME = "native_live_data"
    private val executor = Executors.newFixedThreadPool(2)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArraySet<DataListener>()

    @Volatile private var hydratedFromAssets = false
    @Volatile private var lastSyncMs: Long = 0L
    @Volatile private var syncInFlight = false

    interface DataListener {
        fun onDataUpdated(snapshot: LiveSnapshot)
    }

    data class WeatherForecastDay(
        val dayLabel: String,
        val condition: String,
        val iconKey: String,
        val highC: Int,
        val lowC: Int
    )

    data class WeatherData(
        val tempC: Int,
        val tempText: String,
        val condition: String,
        val iconKey: String,
        val highLowText: String,
        val humidity: Int,
        val windKmh: Int,
        val cityName: String,
        val forecastDays: List<WeatherForecastDay> = emptyList()
    )

    data class NewsItem(
        val category: String, // "sports", "worldNews", "localNews", "techNews"
        val badge: String,
        val headline: String,
        val source: String,
        val timeLabel: String
    )

    data class MarketItem(
        val label: String,
        val value: String,
        val delta: String,
        val isDown: Boolean
    )

    data class StandingRow(
        val rank: Int,
        val team: String,
        val played: Int,
        val gd: String,
        val points: Int
    )

    data class MatchRow(
        val home: String,
        val away: String,
        val timeOrScore: String,
        val league: String,
        val status: String
    )

    data class SacredItem(
        val kind: String, // "quran" or "hadith"
        val text: String,
        val reference: String,
        val explanation: String = ""
    )

    data class AdhkarItem(
        val title: String,
        val meta: String
    )

    data class LiveSnapshot(
        val weather: WeatherData,
        val newsByCategory: Map<String, List<NewsItem>>,
        val markets: List<MarketItem>,
        val standings: Map<String, List<StandingRow>>,
        val matches: List<MatchRow>,
        val sacred: List<SacredItem>,
        val adhkar: List<AdhkarItem>,
        val timestampMs: Long
    )

    @Volatile private var cachedSnapshot: LiveSnapshot? = null

    /** Non-blocking read of already-loaded snapshot for 0ms frame-0 UI startup. */
    fun getCachedSnapshotOrNull(): LiveSnapshot? = cachedSnapshot

    fun addListener(listener: DataListener) {
        listeners.add(listener)
    }

    fun removeListener(listener: DataListener) {
        listeners.remove(listener)
    }

    private fun livePrefs(context: Context) =
        context.applicationContext.getSharedPreferences(LIVE_PREFS_NAME, Context.MODE_PRIVATE)

    /** Synchronously return best available snapshot (memory -> disk cache -> bundled JSON assets). */
    fun getSnapshot(context: Context): LiveSnapshot {
        cachedSnapshot?.let { return it }
        synchronized(this) {
            cachedSnapshot?.let { return it }
            val appCtx = context.applicationContext
            val snap = buildSnapshotFromLocal(appCtx)
            cachedSnapshot = snap
            hydratedFromAssets = true
            return snap
        }
    }

    /** Push an async live sync; listeners are notified ONLY if remote data succeeds/changes. */
    fun syncAllAsync(context: Context, force: Boolean = false) {
        val appCtx = context.applicationContext
        val now = System.currentTimeMillis()
        if (syncInFlight) return
        if (!force && lastSyncMs > 0L && (now - lastSyncMs) < 120_000L) return
        syncInFlight = true
        executor.execute {
            try {
                var changed = false
                if (fetchWeather(appCtx)) changed = true
                if (fetchMarkets(appCtx)) changed = true
                if (fetchNewsRss(appCtx)) changed = true
                lastSyncMs = System.currentTimeMillis()
                if (changed || cachedSnapshot == null) {
                    val fresh = buildSnapshotFromLocal(appCtx)
                    cachedSnapshot = fresh
                    persistOverlayCache(appCtx, fresh)
                    notifyListeners(fresh)
                }
            } catch (_: Throwable) {
            } finally {
                syncInFlight = false
            }
        }
    }

    /** Force-notify listeners immediately after city/location/settings change. */
    fun refreshLocalAndNotify(context: Context) {
        val appCtx = context.applicationContext
        executor.execute {
            try {
                val fresh = buildSnapshotFromLocal(appCtx)
                cachedSnapshot = fresh
                persistOverlayCache(appCtx, fresh)
                notifyListeners(fresh)
            } catch (_: Throwable) { }
        }
    }

    private fun notifyListeners(snapshot: LiveSnapshot) {
        mainHandler.post {
            for (l in listeners) {
                try { l.onDataUpdated(snapshot) } catch (_: Throwable) { }
            }
        }
    }

    private fun readAssetText(context: Context, path: String): String {
        return try {
            context.assets.open(path).bufferedReader().use { it.readText() }
        } catch (_: Throwable) {
            ""
        }
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 8000): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "WaelTVLauncher/1.0 (Android)")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) { }
        }
    }

    private fun fetchWeather(context: Context): Boolean {
        val sp = SettingsStore.prefs(context)
        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val loc = try { if (locRaw.trim().startsWith("{")) JSONObject(locRaw) else null } catch (_: Throwable) { null }
        val lat = loc?.optDouble("lat", 31.8667) ?: 31.8667
        val lon = loc?.optDouble("lon", 35.45) ?: 35.45
        val tz = loc?.optString("timeZone", "auto") ?: "auto"
        val tzParam = if (tz.isNotBlank() && tz != "auto") URLEncoder.encode(tz, "UTF-8") else "auto"
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=$tzParam&forecast_days=6"
        val body = httpGet(url, 9000) ?: return false
        val lp = livePrefs(context)
        val prev = lp.getString("weather_json", "")
        if (body == prev) return false
        lp.edit()
            .putString("weather_json", body)
            .putLong("weather_ts", System.currentTimeMillis())
            .apply()
        // Keep compatibility with legacy LiveDataSyncService key.
        sp.edit()
            .putString("live_weather_cache", body)
            .putLong("live_weather_ts", System.currentTimeMillis())
            .apply()
        return true
    }

    private fun fetchMarkets(context: Context): Boolean {
        val lp = livePrefs(context)
        var fxChanged = false
        var cgChanged = false

        val fxBody = httpGet("https://open.er-api.com/v6/latest/USD", 8000)
        if (fxBody != null) {
            val obj = try { JSONObject(fxBody) } catch (_: Throwable) { null }
            if (obj?.optString("result", "") == "success") {
                val rates = obj.optJSONObject("rates")
                if (rates != null) {
                    val prev = lp.getString("rates_json", "").orEmpty()
                    val compact = rates.toString()
                    if (compact != prev) {
                        val ed = lp.edit()
                        if (prev.isNotBlank()) {
                            ed.putString("prev_rates_json", prev)
                            ed.putLong("prev_rates_ts", System.currentTimeMillis())
                        }
                        ed.putString("rates_json", compact)
                        ed.putLong("rates_ts", System.currentTimeMillis())
                        ed.apply()
                        fxChanged = true
                    }
                }
            }
        }

        // Seed previous-day USD cross rates from currency-api CDN when prev_rates_json is missing or identical to current rates
        val curRatesRaw = lp.getString("rates_json", "").orEmpty()
        val prevRatesRaw = lp.getString("prev_rates_json", "").orEmpty()
        val prevRatesTs = lp.getLong("prev_rates_ts", 0L)
        val needHistoricalPrev = prevRatesRaw.isBlank() || prevRatesRaw == curRatesRaw ||
            (System.currentTimeMillis() - prevRatesTs > 20 * 3600_000L && !fxChanged)
        if (needHistoricalPrev) {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            for (daysAgo in listOf(1, 2, 3)) {
                val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                    add(java.util.Calendar.DAY_OF_YEAR, -daysAgo)
                }
                val dateStr = sdf.format(cal.time)
                val histBody = httpGet("https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@$dateStr/v1/currencies/usd.json", 6500)
                if (!histBody.isNullOrBlank()) {
                    val histUsd = try { JSONObject(histBody).optJSONObject("usd") } catch (_: Throwable) { null }
                    if (histUsd != null && histUsd.optDouble("ils", 0.0) > 0.0) {
                        val upper = JSONObject()
                        val keys = histUsd.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            upper.put(k.uppercase(Locale.US), histUsd.optDouble(k, 0.0))
                        }
                        val histCompact = upper.toString()
                        if (histCompact != curRatesRaw && histCompact != prevRatesRaw) {
                            lp.edit()
                                .putString("prev_rates_json", histCompact)
                                .putLong("prev_rates_ts", System.currentTimeMillis())
                                .apply()
                            fxChanged = true
                        }
                        break
                    }
                }
            }
        }

        val cgUrl = "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,tether-gold,pax-gold,kinesis-silver&vs_currencies=usd&include_24hr_change=true"
        val cgBody = httpGet(cgUrl, 7000)
        if (!cgBody.isNullOrBlank()) {
            val cgObj = try { JSONObject(cgBody) } catch (_: Throwable) { null }
            if (cgObj != null && cgObj.length() > 0) {
                val normalized = cgObj.toString()
                if (normalized != lp.getString("cg_json", "").orEmpty()) {
                    lp.edit()
                        .putString("cg_json", normalized)
                        .putLong("cg_ts", System.currentTimeMillis())
                        .apply()
                    cgChanged = true
                }
            }
        }
        return fxChanged || cgChanged
    }

    private fun fetchNewsRss(context: Context): Boolean {
        val selectedRaw = SettingsStore.getStringSafely(SettingsStore.prefs(context), SettingsStore.KEY_SELECTEDNEWSSOURCES, "")
        val selectedObj = try { if (selectedRaw.isNotBlank()) JSONObject(selectedRaw) else null } catch (_: Throwable) { null }
        fun isCategoryAllowed(cat: String): Boolean {
            if (selectedObj == null || cat == "sports") return true
            if (!selectedObj.has(cat)) return true
            val arr = selectedObj.optJSONArray(cat) ?: return true
            return arr.length() > 0
        }
        val feeds = listOf(
            Triple("worldNews", "عالمي", "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9"),
            Triple("techNews", "تقنية", "https://aitnews.com/feed/"),
            Triple("sports", "رياضة", "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/0e2a8301-86c5-42d1-a6e7-7f8db1be7d88")
        ).filter { (cat, _, _) -> isCategoryAllowed(cat) }
        val out = JSONObject()
        var anyOk = false
        for ((cat, badge, url) in feeds) {
            val xml = httpGet(url, 7000) ?: continue
            val items = parseRssTitles(xml, cat, badge, 8)
            if (items.isNotEmpty()) {
                val arr = JSONArray()
                for (n in items) {
                    arr.put(JSONObject().apply {
                        put("badge", n.badge)
                        put("headline", n.headline)
                        put("source", n.source)
                        put("time", n.timeLabel)
                    })
                }
                out.put(cat, arr)
                anyOk = true
            }
        }
        if (!anyOk) return false
        val serialized = out.toString()
        val lp = livePrefs(context)
        if (serialized == lp.getString("news_rss_json", "")) return false
        lp.edit()
            .putString("news_rss_json", serialized)
            .putLong("news_rss_ts", System.currentTimeMillis())
            .apply()
        return true
    }

    private fun parseRssTitles(xmlText: String, cat: String, badge: String, maxItems: Int): List<NewsItem> {
        val list = ArrayList<NewsItem>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xmlText))
            var insideItem = false
            var tag = ""
            var title = ""
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && list.size < maxItems) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        tag = parser.name.orEmpty().lowercase(Locale.US)
                        if (tag == "item" || tag == "entry") {
                            insideItem = true
                            title = ""
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideItem && tag == "title") {
                            title += parser.text.orEmpty()
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val endTag = parser.name.orEmpty().lowercase(Locale.US)
                        if (endTag == "item" || endTag == "entry") {
                            val clean = title.replace(Regex("<[^>]+>"), "").trim()
                            if (clean.length >= 8) {
                                list.add(NewsItem(cat, badge, clean, badge, "الآن"))
                            }
                            insideItem = false
                            title = ""
                        }
                        tag = ""
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Throwable) { }
        return list
    }

    private fun buildSnapshotFromLocal(context: Context): LiveSnapshot {
        val lp = livePrefs(context)
        val sp = SettingsStore.prefs(context)
        val weather = parseWeather(sp, lp)
        val newsMap = parseNews(context, lp)
        val markets = parseMarkets(context, sp, lp)
        val (standings, matches) = parseSports(context)
        val (sacred, adhkar) = parseSacredAndAdhkar(context)
        return LiveSnapshot(
            weather = weather,
            newsByCategory = newsMap,
            markets = markets,
            standings = standings,
            matches = matches,
            sacred = sacred,
            adhkar = adhkar,
            timestampMs = System.currentTimeMillis()
        )
    }

    private fun parseWeather(sp: android.content.SharedPreferences, lp: android.content.SharedPreferences): WeatherData {
        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val city = try {
            val o = JSONObject(locRaw)
            o.optString("name", o.optString("city", "أريحا"))
        } catch (_: Throwable) { "أريحا" }

        val raw = lp.getString("weather_json", null)
            ?: sp.getString("live_weather_cache", null)
        if (!raw.isNullOrBlank()) {
            try {
                val root = JSONObject(raw)
                val cur = root.optJSONObject("current")
                val daily = root.optJSONObject("daily")
                if (cur != null) {
                    val temp = Math.round(cur.optDouble("temperature_2m", 22.0)).toInt()
                    val code = cur.optInt("weather_code", 0)
                    val hum = cur.optInt("relative_humidity_2m", 45)
                    val wind = Math.round(cur.optDouble("wind_speed_10m", 10.0)).toInt()
                    val maxArr = daily?.optJSONArray("temperature_2m_max")
                    val minArr = daily?.optJSONArray("temperature_2m_min")
                    val codeArr = daily?.optJSONArray("weather_code")
                    val timeArr = daily?.optJSONArray("time")
                    val hl = if (maxArr != null && minArr != null && maxArr.length() > 0 && minArr.length() > 0) {
                        val hi = Math.round(maxArr.optDouble(0, temp + 3.0)).toInt()
                        val lo = Math.round(minArr.optDouble(0, temp - 4.0)).toInt()
                        "العظمى $hi° · الصغرى $lo°"
                    } else {
                        "رطوبة $hum% · رياح $wind كم/س"
                    }
                    val forecast = ArrayList<WeatherForecastDay>()
                    if (maxArr != null && minArr != null) {
                        val dayNames = arrayOf("", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
                        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val cal = java.util.Calendar.getInstance()
                        val count = minOf(maxArr.length(), minArr.length(), 6)
                        for (i in 1 until count) {
                            val dHi = Math.round(maxArr.optDouble(i, temp + 1.0)).toInt()
                            val dLo = Math.round(minArr.optDouble(i, temp - 4.0)).toInt()
                            val dCode = codeArr?.optInt(i, code) ?: code
                            val (dCond, dIcon) = mapWmoCode(dCode)
                            val label = if (i == 1) {
                                "غداً"
                            } else {
                                val rawDate = timeArr?.optString(i, "") ?: ""
                                try {
                                    val dt = sdf.parse(rawDate)
                                    if (dt != null) {
                                        cal.time = dt
                                        dayNames.getOrElse(cal.get(java.util.Calendar.DAY_OF_WEEK)) { rawDate }
                                    } else "بعد $i أيام"
                                } catch (_: Throwable) { "بعد $i أيام" }
                            }
                            forecast.add(WeatherForecastDay(label, dCond, dIcon, dHi, dLo))
                        }
                    }
                    val (cond, icon) = mapWmoCode(code)
                    return WeatherData(temp, "$temp°", cond, icon, hl, hum, wind, city, forecast)
                }
            } catch (_: Throwable) { }
        }
        return WeatherData(22, "22°", "صافي ومعتدل", "sun", city, 42, 10, city, emptyList())
    }

    private fun mapWmoCode(code: Int): Pair<String, String> = when (code) {
        0 -> "صحو وصافٍ" to "sun"
        1, 2 -> "غائم جزئياً" to "partly"
        3 -> "غائم" to "cloud"
        45, 48 -> "ضباب" to "fog"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "ماطر" to "rain"
        71, 73, 75, 77, 85, 86 -> "مثلج" to "snow"
        95, 96, 99 -> "عاصف رعدي" to "storm"
        else -> "معتدل" to "sun"
    }

    private fun parseNews(context: Context, lp: android.content.SharedPreferences): Map<String, List<NewsItem>> {
        val map = LinkedHashMap<String, List<NewsItem>>()
        // 1) Bundled JSON fallback first
        try {
            val raw = readAssetText(context, "data/main/news.json")
            if (raw.isNotBlank()) {
                val root = JSONObject(raw)
                val cats = root.optJSONArray("NEWS_CATEGORIES")
                if (cats != null) {
                    for (i in 0 until cats.length()) {
                        val c = cats.optJSONObject(i) ?: continue
                        val id = c.optString("id", "")
                        val label = c.optString("label", "أخبار")
                        val key = when (id) {
                            "palestine", "local" -> "localNews"
                            "tech" -> "techNews"
                            "world" -> "worldNews"
                            else -> id.ifBlank { "sports" }
                        }
                        val items = c.optJSONArray("items") ?: continue
                        val list = ArrayList<NewsItem>()
                        for (j in 0 until items.length()) {
                            val it = items.optJSONObject(j) ?: continue
                            val h = it.optString("headline", "").trim()
                            if (h.isNotBlank()) {
                                list.add(NewsItem(key, label, h, it.optString("source", label), it.optString("time", "")))
                            }
                        }
                        if (list.isNotEmpty()) map[key] = list
                    }
                }
                val fallback = root.optJSONObject("NEWS_SOURCE_FALLBACK_ITEMS")
                if (fallback != null) {
                    for (k in listOf("worldNews", "localNews", "techNews")) {
                        if (map.containsKey(k)) continue
                        val obj = fallback.optJSONObject(k) ?: continue
                        val list = ArrayList<NewsItem>()
                        val keys = obj.keys()
                        while (keys.hasNext()) {
                            val srcId = keys.next()
                            val arr = obj.optJSONArray(srcId) ?: continue
                            for (j in 0 until arr.length()) {
                                val it = arr.optJSONObject(j) ?: continue
                                val h = it.optString("headline", "").trim()
                                if (h.isNotBlank()) {
                                    list.add(NewsItem(k, badgeForNewsKey(k), h, it.optString("source", srcId), it.optString("time", "")))
                                }
                            }
                        }
                        if (list.isNotEmpty()) map[k] = list
                    }
                }
            }
        } catch (_: Throwable) { }

        // 2) Overlay live RSS items when cached
        val rssRaw = lp.getString("news_rss_json", null)
        if (!rssRaw.isNullOrBlank()) {
            try {
                val root = JSONObject(rssRaw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = root.optJSONArray(k) ?: continue
                    val list = ArrayList<NewsItem>()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val h = o.optString("headline", "").trim()
                        if (h.isNotBlank()) {
                            list.add(NewsItem(k, o.optString("badge", badgeForNewsKey(k)), h, o.optString("source", ""), o.optString("time", "الآن")))
                        }
                    }
                    if (list.isNotEmpty()) map[k] = list
                }
            } catch (_: Throwable) { }
        }
        return map
    }

    private fun badgeForNewsKey(key: String): String = when (key) {
        "worldNews" -> "عالمي"
        "localNews" -> "محلي"
        "techNews" -> "تقنية"
        "sports" -> "رياضة"
        else -> "أخبار"
    }

    private fun formatForexRateValue(valNum: Double): String {
        if (valNum.isNaN() || valNum.isInfinite() || valNum <= 0.0) return "—"
        return when {
            valNum >= 1000.0 -> String.format(Locale.US, "%,d", Math.round(valNum))
            valNum >= 100.0 -> String.format(Locale.US, "%.1f", valNum)
            else -> String.format(Locale.US, "%.2f", valNum)
        }
    }

    private fun sanitizeNumericMarketDelta(rawDelta: String?, trendHint: String?): Pair<String, Boolean> {
        val clean = (rawDelta ?: "").trim()
        if (clean.isBlank() || clean == "مباشر" || clean == "تحديث..." || !clean.any { it in '0'..'9' }) {
            return "" to (trendHint.equals("down", ignoreCase = true))
        }
        val isDown = trendHint.equals("down", ignoreCase = true) ||
            clean.startsWith("-") ||
            clean.contains("▼") ||
            clean.contains("↓")
        val stripped = clean
            .replace("▲", "")
            .replace("▼", "")
            .replace("↑", "")
            .replace("↓", "")
            .trim()
        if (stripped.isBlank()) return "" to isDown
        val arrow = if (isDown) "▼" else "▲"
        return "$arrow $stripped" to isDown
    }

    private fun parseMarkets(
        context: Context,
        sp: android.content.SharedPreferences,
        lp: android.content.SharedPreferences
    ): List<MarketItem> {
        val out = ArrayList<MarketItem>()
        val ratesRaw = lp.getString("rates_json", null)
        val ratesObj = try { if (!ratesRaw.isNullOrBlank()) JSONObject(ratesRaw) else null } catch (_: Throwable) { null }
        val prevRatesRaw = lp.getString("prev_rates_json", null)
        val prevRatesObj = try { if (!prevRatesRaw.isNullOrBlank()) JSONObject(prevRatesRaw) else null } catch (_: Throwable) { null }
        val cgRaw = lp.getString("cg_json", null)
        val cgObj = try { if (!cgRaw.isNullOrBlank()) JSONObject(cgRaw) else null } catch (_: Throwable) { null }

        data class CurrencyMeta(val name: String, val shortName: String, val symbol: String)
        val currencyMeta = HashMap<String, CurrencyMeta>()
        val commodityById = HashMap<String, JSONObject>()
        val commodityBySym = HashMap<String, JSONObject>()
        var miscTickers: JSONArray? = null
        val fxPresetById = HashMap<String, JSONObject>()
        try {
            val rawMisc = readAssetText(context, "data/main/misc.json")
            if (rawMisc.isNotBlank()) {
                val misc = JSONObject(rawMisc)
                miscTickers = misc.optJSONArray("TICKER_MARKETS")
                if (miscTickers != null) {
                    for (i in 0 until miscTickers.length()) {
                        val mt = miscTickers.optJSONObject(i) ?: continue
                        val mid = mt.optString("id", "").trim()
                        if (mid.isNotBlank()) fxPresetById[mid] = mt
                    }
                }
                val fxMetaArr = misc.optJSONArray("FOREX_CURRENCIES_AR")
                if (fxMetaArr != null) {
                    for (i in 0 until fxMetaArr.length()) {
                        val c = fxMetaArr.optJSONObject(i) ?: continue
                        val code = c.optString("code", "").uppercase(Locale.US)
                        if (code.isNotBlank()) {
                            currencyMeta[code] = CurrencyMeta(
                                name = c.optString("name", code),
                                shortName = c.optString("shortName", code).ifBlank { code },
                                symbol = c.optString("symbol", code).ifBlank { code }
                            )
                        }
                    }
                }
                val cmdArr = misc.optJSONArray("FOREX_COMMODITIES_CATALOG")
                if (cmdArr != null) {
                    for (i in 0 until cmdArr.length()) {
                        val c = cmdArr.optJSONObject(i) ?: continue
                        val cid = c.optString("id", "")
                        val sk = c.optString("symbolKey", "").lowercase(Locale.US)
                        if (cid.isNotBlank()) commodityById[cid] = c
                        if (sk.isNotBlank()) commodityBySym[sk] = c
                    }
                }
            }
        } catch (_: Throwable) { }

        val userForexRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FOREXITEMS, "")
        val configuredArr: JSONArray = try {
            val parsed = if (userForexRaw.trim().startsWith("[")) JSONArray(userForexRaw) else JSONArray()
            if (parsed.length() > 0) {
                parsed
            } else {
                val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
                val cc = try { JSONObject(locRaw).optString("countryCode", "PS").ifBlank { "PS" } } catch (_: Throwable) { "PS" }
                val seeded = SettingsStore.buildLocalCurrencyForexArray(context, cc)
                for (c in SettingsStore.buildDefaultCommodities(context)) seeded.put(c)
                seeded
            }
        } catch (_: Throwable) {
            JSONArray()
        }

        for (i in 0 until configuredArr.length()) {
            val o = configuredArr.optJSONObject(i) ?: continue
            val kind = o.optString("kind", "").lowercase(Locale.US)
            val id = o.optString("id", "")
            val symKey = o.optString("symbolKey", "").lowercase(Locale.US)
            val rawBase = o.optString("base", "").trim()
            val rawQuote = o.optString("quote", "").trim()
            val isCommodity = (kind == "commodity") || symKey.isNotBlank() || id.startsWith("cmd-") ||
                (rawBase.isBlank() && rawQuote.isBlank())

            if (isCommodity) {
                val preset = commodityById[id] ?: commodityBySym[symKey]
                val label = o.optString("label", "").trim()
                    .ifBlank { preset?.optString("label", "")?.trim().orEmpty() }
                if (label.isBlank()) continue

                var valStr = ""
                var rawDelta = ""
                var trendHint = o.optString("trend", preset?.optString("trend", "up") ?: "up")

                val cgEntry: JSONObject? = when (symKey) {
                    "silver" -> cgObj?.optJSONObject("kinesis-silver")
                    "gold" -> cgObj?.optJSONObject("tether-gold") ?: cgObj?.optJSONObject("pax-gold")
                    "bitcoin" -> cgObj?.optJSONObject("bitcoin")
                    "ethereum" -> cgObj?.optJSONObject("ethereum")
                    else -> null
                }
                val liveUsd = cgEntry?.optDouble("usd", Double.NaN) ?: Double.NaN
                if (!liveUsd.isNaN() && liveUsd > 0.0) {
                    valStr = if (symKey == "silver") {
                        String.format(Locale.US, "$%.2f", liveUsd)
                    } else {
                        String.format(Locale.US, "$%,d", Math.round(liveUsd))
                    }
                    val chg = cgEntry?.optDouble("usd_24h_change", Double.NaN) ?: Double.NaN
                    if (!chg.isNaN() && kotlin.math.abs(chg) >= 0.005) {
                        rawDelta = String.format(Locale.US, "%+.2f%%", chg)
                        trendHint = if (chg < 0.0) "down" else "up"
                    }
                }
                if (valStr.isBlank()) {
                    val cand = o.optString("value", "").trim()
                    valStr = if (cand.isNotBlank() && cand != "تحديث...") cand else preset?.optString("value", "").orEmpty().trim()
                }
                if (rawDelta.isBlank()) {
                    val candD = o.optString("delta", "").trim()
                    rawDelta = if (candD.isNotBlank() && candD != "مباشر" && candD.any { it in '0'..'9' }) {
                        candD
                    } else {
                        preset?.optString("delta", "").orEmpty().trim()
                    }
                }
                if (valStr.isBlank()) continue
                val (deltaFormatted, isDown) = sanitizeNumericMarketDelta(rawDelta, trendHint)
                out.add(MarketItem(label, valStr, deltaFormatted, isDown))
                continue
            }

            // Forex pair
            val base = rawBase.ifBlank { "USD" }.uppercase(Locale.US)
            val quote = rawQuote.ifBlank { "ILS" }.uppercase(Locale.US)
            val bMeta = currencyMeta[base]
            val qMeta = currencyMeta[quote]
            val arabicLabel = o.optString("label", "").trim()
                .ifBlank { "${bMeta?.shortName ?: base} / ${qMeta?.shortName ?: quote}" }
            val sym = o.optString("symbol", "").trim().ifBlank { qMeta?.symbol ?: quote }

            val rBase = if (base == "USD") 1.0 else (ratesObj?.optDouble(base, 0.0) ?: 0.0)
            val rQuote = if (quote == "USD") 1.0 else (ratesObj?.optDouble(quote, 0.0) ?: 0.0)
            if (rBase > 0.0 && rQuote > 0.0) {
                val cross = rQuote / rBase
                val valStr = "${formatForexRateValue(cross)} $sym".trim()
                val fxPreset = fxPresetById[id] ?: fxPresetById["fx-$base-$quote"]
                var rawDelta = ""
                var trendHint = o.optString("trend", fxPreset?.optString("trend", "") ?: "").trim()
                    .ifBlank { if (cross >= 1.0) "up" else "down" }
                val prBase = if (base == "USD") 1.0 else (prevRatesObj?.optDouble(base, 0.0) ?: 0.0)
                val prQuote = if (quote == "USD") 1.0 else (prevRatesObj?.optDouble(quote, 0.0) ?: 0.0)
                if (prBase > 0.0 && prQuote > 0.0) {
                    val prevCross = prQuote / prBase
                    if (prevCross > 0.0) {
                        val pct = ((cross - prevCross) / prevCross) * 100.0
                        if (kotlin.math.abs(pct) >= 0.005) {
                            rawDelta = String.format(Locale.US, "%+.2f%%", pct)
                            trendHint = if (pct < 0.0) "down" else "up"
                        } else if (kotlin.math.abs(pct) >= 0.0001) {
                            rawDelta = String.format(Locale.US, "%+.3f%%", pct)
                            trendHint = if (pct < 0.0) "down" else "up"
                        }
                    }
                }
                if (rawDelta.isBlank()) {
                    val itemDelta = o.optString("delta", "").trim()
                    if (itemDelta.any { it in '0'..'9' }) {
                        rawDelta = itemDelta
                        trendHint = o.optString("trend", trendHint)
                    }
                }
                val (deltaFormatted, isDown) = sanitizeNumericMarketDelta(rawDelta, trendHint)
                out.add(MarketItem(arabicLabel, valStr, deltaFormatted, isDown))
            } else {
                val fallbackVal = o.optString("value", "").trim()
                if (fallbackVal.isNotBlank() && fallbackVal != "تحديث..." && fallbackVal != "—") {
                    val fxPreset = fxPresetById[id] ?: fxPresetById["fx-$base-$quote"]
                    val tr = o.optString("trend", fxPreset?.optString("trend", "up") ?: "up")
                    val (deltaFormatted, isDown) = sanitizeNumericMarketDelta(o.optString("delta", ""), tr)
                    out.add(MarketItem(arabicLabel, fallbackVal, deltaFormatted, isDown))
                }
            }
        }

        if (out.isEmpty() && ratesObj != null) {
            fun buildQuickFx(label: String, sym: String, baseCode: String, quoteCode: String, fallbackDown: Boolean) {
                val rb = if (baseCode == "USD") 1.0 else ratesObj.optDouble(baseCode, 0.0)
                val rq = if (quoteCode == "USD") 1.0 else ratesObj.optDouble(quoteCode, 0.0)
                if (rb <= 0.0 || rq <= 0.0) return
                val cross = rq / rb
                val prb = if (baseCode == "USD") 1.0 else (prevRatesObj?.optDouble(baseCode, 0.0) ?: 0.0)
                val prq = if (quoteCode == "USD") 1.0 else (prevRatesObj?.optDouble(quoteCode, 0.0) ?: 0.0)
                var rawD = ""
                var tr = if (fallbackDown) "down" else "up"
                if (prb > 0.0 && prq > 0.0) {
                    val prevCross = prq / prb
                    if (prevCross > 0.0) {
                        val pct = ((cross - prevCross) / prevCross) * 100.0
                        if (kotlin.math.abs(pct) >= 0.005) {
                            rawD = String.format(Locale.US, "%+.2f%%", pct)
                            tr = if (pct < 0.0) "down" else "up"
                        } else if (kotlin.math.abs(pct) >= 0.0001) {
                            rawD = String.format(Locale.US, "%+.3f%%", pct)
                            tr = if (pct < 0.0) "down" else "up"
                        }
                    }
                }
                val (df, dn) = sanitizeNumericMarketDelta(rawD, tr)
                out.add(MarketItem(label, "${formatForexRateValue(cross)} $sym", df, dn))
            }
            buildQuickFx("دولار / شيكل", "₪", "USD", "ILS", false)
            buildQuickFx("يورو / شيكل", "₪", "EUR", "ILS", true)
            buildQuickFx("دينار أردني / شيكل", "₪", "JOD", "ILS", false)
            buildQuickFx("دولار / ريال سعودي", "ر.س", "USD", "SAR", false)
            buildQuickFx("دولار / جنيه مصري", "ج.م", "USD", "EGP", false)
        }
        // Fallback to bundled TICKER_MARKETS
        if (out.isEmpty() && miscTickers != null) {
            for (i in 0 until miscTickers.length()) {
                val o = miscTickers.optJSONObject(i) ?: continue
                val label = o.optString("label", o.optString("name", "")).trim()
                val value = o.optString("value", o.optString("price", "")).trim()
                val (deltaFormatted, isDown) = sanitizeNumericMarketDelta(
                    o.optString("delta", o.optString("change", "")),
                    o.optString("trend", "up")
                )
                if (label.isNotBlank() && value.isNotBlank()) {
                    out.add(MarketItem(label, value, deltaFormatted, isDown))
                }
            }
        }
        return out
    }

    private fun parseSports(context: Context): Pair<Map<String, List<StandingRow>>, List<MatchRow>> {
        val standingsMap = LinkedHashMap<String, List<StandingRow>>()
        val matches = ArrayList<MatchRow>()
        try {
            val raw = readAssetText(context, "data/main/sports.json")
            if (raw.isBlank()) return standingsMap to matches
            val root = JSONObject(raw)
            val leagues = root.optJSONObject("LEAGUES")
            if (leagues != null) {
                val keys = leagues.keys()
                while (keys.hasNext()) {
                    val lid = keys.next()
                    val lo = leagues.optJSONObject(lid) ?: continue
                    val arr = lo.optJSONArray("standings") ?: continue
                    val rows = ArrayList<StandingRow>()
                    for (i in 0 until arr.length()) {
                        val r = arr.optJSONObject(i) ?: continue
                        rows.add(
                            StandingRow(
                                rank = r.optInt("rank", i + 1),
                                team = r.optString("team", ""),
                                played = r.optInt("played", 0),
                                gd = r.optString("gd", "0"),
                                points = r.optInt("points", 0)
                            )
                        )
                    }
                    standingsMap[lid] = rows
                }
            }
            val mArr = root.optJSONArray("MATCHES")
            if (mArr != null) {
                for (i in 0 until mArr.length()) {
                    val m = mArr.optJSONObject(i) ?: continue
                    matches.add(
                        MatchRow(
                            home = m.optString("home", m.optString("teamA", "")),
                            away = m.optString("away", m.optString("teamB", "")),
                            timeOrScore = m.optString("scoreOrTime", m.optString("displayTime", m.optString("score", m.optString("time", "")))),
                            league = m.optString("league", ""),
                            status = m.optString("status", "")
                        )
                    )
                }
            }
        } catch (_: Throwable) { }
        return standingsMap to matches
    }

    private fun parseSacredAndAdhkar(context: Context): Pair<List<SacredItem>, List<AdhkarItem>> {
        val sacred = ArrayList<SacredItem>()
        val adhkar = ArrayList<AdhkarItem>()
        val verses = ArrayList<SacredItem>()
        val hadiths = ArrayList<SacredItem>()
        val seenVerses = HashSet<String>()
        val seenHadiths = HashSet<String>()
        try {
            val raw = readAssetText(context, "data/main/quran_hadith_main.json")
            if (raw.isNotBlank()) {
                val root = JSONObject(raw)

                // 1) Paired daily Verses & Hadiths (highest curation priority)
                val vh = root.optJSONArray("VERSES_AND_HADITHS")
                if (vh != null) {
                    for (i in 0 until vh.length()) {
                        val o = vh.optJSONObject(i) ?: continue
                        val verseTxt = o.optString("verse", o.optString("text", "")).trim()
                        val verseRef = o.optString("surah", o.optString("source", o.optString("ref", ""))).trim()
                        val tafsir = o.optString("tafsir", o.optString("explanation", "")).trim()
                        if (verseTxt.isNotBlank() && seenVerses.add(verseTxt)) {
                            verses.add(
                                SacredItem(
                                    kind = "quran",
                                    text = verseTxt,
                                    reference = verseRef,
                                    explanation = tafsir
                                )
                            )
                        }
                        val hadithTxt = o.optString("hadith", "").trim()
                        val hadithRef = o.optString("hadithSource", "").trim()
                        val hadithSharh = o.optString("hadithSharh", o.optString("sharh", "")).trim()
                        if (hadithTxt.isNotBlank() && seenHadiths.add(hadithTxt)) {
                            hadiths.add(
                                SacredItem(
                                    kind = "hadith",
                                    text = hadithTxt,
                                    reference = hadithRef,
                                    explanation = hadithSharh
                                )
                            )
                        }
                    }
                }

                // 2) Mushaf Surahs (Ayahs with concise Tafsir)
                val surahs = root.optJSONArray("MUSHAF_SURAHS")
                if (surahs != null) {
                    for (sIdx in 0 until surahs.length()) {
                        val sObj = surahs.optJSONObject(sIdx) ?: continue
                        val surahName = sObj.optString("name", "").trim()
                        val ayahs = sObj.optJSONArray("ayahs") ?: continue
                        for (aIdx in 0 until ayahs.length()) {
                            val aObj = ayahs.optJSONObject(aIdx) ?: continue
                            val aNum = aObj.optInt("n", 0)
                            val aText = aObj.optString("text", "").trim()
                            val aTafsir = aObj.optString("tafsir", "").trim()
                            // Skip standalone opening basmalah so every rotated verse has distinct reflection value
                            if (aNum == 1 && surahName.contains("الفاتحة") && verses.isNotEmpty()) continue
                            if (aText.isNotBlank() && seenVerses.add(aText)) {
                                val ref = when {
                                    surahName.isNotBlank() && aNum > 0 -> "$surahName · الآية $aNum"
                                    surahName.isNotBlank() -> surahName
                                    else -> ""
                                }
                                verses.add(
                                    SacredItem(
                                        kind = "quran",
                                        text = aText,
                                        reference = ref,
                                        explanation = aTafsir
                                    )
                                )
                            }
                        }
                    }
                }

                // 3) Hadith Collection (Narrated Hadiths with concise Sharh)
                val hc = root.optJSONArray("HADITH_COLLECTION")
                if (hc != null) {
                    for (i in 0 until hc.length()) {
                        val o = hc.optJSONObject(i) ?: continue
                        val hTxt = o.optString("hadith", "").trim()
                        val src = o.optString("source", "").trim()
                        val narrator = o.optString("narrator", "").substringBefore(" · ").trim()
                        val ref = when {
                            src.isNotBlank() && narrator.isNotBlank() -> "$src · $narrator"
                            src.isNotBlank() -> src
                            else -> narrator
                        }
                        val sharh = o.optString("sharh", "").trim()
                        if (hTxt.isNotBlank() && seenHadiths.add(hTxt)) {
                            hadiths.add(
                                SacredItem(
                                    kind = "hadith",
                                    text = hTxt,
                                    reference = ref,
                                    explanation = sharh
                                )
                            )
                        }
                    }
                }

                val ad = root.optJSONArray("ADHKAR_LIST")
                if (ad != null) {
                    for (i in 0 until ad.length()) {
                        val o = ad.optJSONObject(i) ?: continue
                        val t = o.optString("text", o.optString("title", "")).trim()
                        if (t.isNotBlank()) {
                            val note = o.optString("note", o.optString("meta", o.optString("category", "ذكر")))
                            val cnt = o.optInt("count", 0)
                            val metaStr = if (cnt > 1 && !note.contains("×")) "$note · $cnt مرات" else note
                            adhkar.add(AdhkarItem(t, metaStr))
                        }
                    }
                }
            }
        } catch (_: Throwable) { }

        // Strictly interleave Quran Ayah -> Hadith -> Quran Ayah -> Hadith across all cycles
        val maxLen = maxOf(verses.size, hadiths.size)
        for (i in 0 until maxLen) {
            if (verses.isNotEmpty()) sacred.add(verses[i % verses.size])
            if (hadiths.isNotEmpty()) sacred.add(hadiths[i % hadiths.size])
        }

        if (adhkar.isEmpty()) {
            adhkar.add(AdhkarItem("سبحان الله وبحمده، سبحان الله العظيم", "ذكر اليوم"))
            adhkar.add(AdhkarItem("الحمد لله رب العالمين", "ذكر اليوم"))
        }
        return sacred to adhkar
    }

    /** Shared InfoBar builder honoring slot ordering, visibility flags, and screensaverInfoSource. */
    fun buildInfoBarSlotsJson(
        context: Context,
        snap: LiveSnapshot,
        isScreensaver: Boolean
    ): String {
        val sp = SettingsStore.prefs(context)
        val use24 = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)
        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val locObj = try { JSONObject(locRaw) } catch (_: Throwable) { JSONObject() }
        val lat = locObj.optDouble("lat", 31.8667)
        val lon = locObj.optDouble("lon", 35.45)
        val tz = locObj.optString("timeZone", "auto")
        val method = SettingsStore.getIntSafely(sp, SettingsStore.KEY_PRAYERMETHOD, 4)
        val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val hijriOff = SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0)

        val useCustomSs = isScreensaver &&
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERINFOSOURCE, "main") == "custom"
        val slotsKey = if (useCustomSs) SettingsStore.KEY_SCREENSAVERSLOTS else SettingsStore.KEY_COMPACTBARSLOTS
        val rawSlots = SettingsStore.getStringSafely(sp, slotsKey, "")
        val defaults = listOf("prayer", "islamicEvents", "match")
        val parsedSlots = ArrayList<Pair<String, Boolean>>()
        try {
            if (rawSlots.trim().startsWith("[")) {
                val arr = JSONArray(rawSlots)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val t = o.optString("type", "").trim()
                    if (t.isNotBlank()) parsedSlots.add(t to o.optBoolean("visible", true))
                }
            }
        } catch (_: Throwable) { }
        val slots = if (parsedSlots.isNotEmpty()) parsedSlots else defaults.map { it to true }
        val hasExplicitSlots = parsedSlots.isNotEmpty()

        val allowPrayer = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWCOMPACTPRAYER, true)
        val allowOcc = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWCOMPACTOCCASION, true)
        val allowMatch = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWCOMPACTMATCH, true)

        val out = JSONArray()
        for ((rawType, visible) in slots) {
            if (!visible) continue
            val slotType = when (rawType) {
                "occasion", "countdown" -> "islamicEvents"
                "note" -> "notes"
                else -> rawType
            }
            // Only apply legacy positional flags when NO explicit slot array exists
            if (!useCustomSs && !hasExplicitSlots) {
                if (slotType == "prayer" && !allowPrayer) continue
                if (slotType == "islamicEvents" && !allowOcc) continue
                if (slotType == "match" && !allowMatch) continue
            }
            when (slotType) {
                "prayer" -> {
                    val prayers = PrayerTimeCalculator.calculate(lat, lon, tz, method, System.currentTimeMillis(), offsets)
                    val cal = java.util.Calendar.getInstance(PrayerTimeCalculator.resolveTimeZone(tz))
                    val nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
                    val validYear = cal.get(java.util.Calendar.YEAR) >= 2025
                    val nextP = if (!validYear) null else prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMin }
                        ?: prayers.firstOrNull { it.id == "fajr" }
                    if (!validYear) {
                        out.put(JSONObject().apply {
                            put("t", "prayer")
                            put("l", "الصلاة القادمة")
                            put("v", "—")
                            put("s", "جاري مزامنة الوقت...")
                        })
                    } else if (nextP != null) {
                        val remMin = if (nextP.minutes > nowMin) {
                            nextP.minutes - nowMin
                        } else {
                            (24 * 60 - nowMin) + nextP.minutes
                        }
                        val remSub = formatRemainingCountdownAr(remMin)
                        out.put(JSONObject().apply {
                            put("t", "prayer")
                            put("l", "الصلاة القادمة")
                            put("v", "${nextP.name} ${PrayerTimeCalculator.formatTime(nextP.minutes, use24)}")
                            put("s", remSub)
                        })
                    }
                }
                "islamicEvents" -> {
                    NativeEventsHelper.getIslamicEvents(context, tz, hijriOff).firstOrNull()?.let { ev ->
                        out.put(JSONObject().apply {
                            put("t", "islamicEvents")
                            put("l", "المناسبة القادمة")
                            put("v", ev.title)
                            put("s", ev.subtitle)
                        })
                    }
                }
                "nationalEvents" -> {
                    NativeEventsHelper.getNationalEvents(context, tz).firstOrNull()?.let { ev ->
                        out.put(JSONObject().apply {
                            put("t", "nationalEvents")
                            put("l", "مناسبة وطنية")
                            put("v", ev.title)
                            put("s", ev.subtitle)
                        })
                    }
                }
                "globalEvents" -> {
                    NativeEventsHelper.getGlobalEvents(context, tz).firstOrNull()?.let { ev ->
                        out.put(JSONObject().apply {
                            put("t", "globalEvents")
                            put("l", "مناسبة عالمية")
                            put("v", ev.title)
                            put("s", ev.subtitle)
                        })
                    }
                }
                "notes" -> {
                    val rawNotes = SettingsStore.getStringSafely(sp, SettingsStore.KEY_NOTESTASKS, "[]")
                    val arr = try { JSONArray(rawNotes) } catch (_: Throwable) { JSONArray() }
                    var picked: JSONObject? = null
                    var pendingCount = 0
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val txt = o.optString("text", o.optString("title", "")).trim()
                        if (txt.isEmpty()) continue
                        val done = o.optBoolean("done", false)
                        if (!done) {
                            if (picked == null) picked = o
                            pendingCount++
                        }
                    }
                    if (picked == null && arr.length() > 0) picked = arr.optJSONObject(0)
                    val title = picked?.optString("text", picked.optString("title", ""))?.trim().orEmpty()
                    out.put(JSONObject().apply {
                        put("t", "notes")
                        put("l", "المذكرة والمهام")
                        put("v", if (title.isNotBlank()) title else "لا توجد مهام حالياً")
                        put("s", if (pendingCount > 1) "$pendingCount مهام متبقية" else if (pendingCount == 1) "مهمة واحدة" else "لا توجد مهام معلقة")
                    })
                }
                "birthdays" -> {
                    val ev = NativeEventsHelper.getBirthdaysAndMemorials(context, tz).firstOrNull()
                    if (ev != null) {
                        out.put(JSONObject().apply {
                            put("t", if (ev.isMemorial) "memorial" else "birthdays")
                            put("l", "أعياد الميلاد والوفاة")
                            put("v", ev.title)
                            put("s", ev.subtitle.ifBlank { ev.dateLabel.ifBlank { "اليوم" } })
                        })
                    } else {
                        out.put(JSONObject().apply {
                            put("t", "birthdays")
                            put("l", "أعياد الميلاد والوفاة")
                            put("v", "لا توجد تواريخ مسجلة")
                            put("s", "أضف من الإعدادات")
                        })
                    }
                }
                "weather" -> {
                    out.put(JSONObject().apply {
                        put("t", "weather")
                        put("l", snap.weather.cityName)
                        put("v", snap.weather.tempText)
                        put("s", snap.weather.condition.ifBlank { snap.weather.highLowText.ifBlank { "محدّث الآن" } })
                    })
                }
                "match" -> {
                    snap.matches.firstOrNull()?.let { m ->
                        out.put(JSONObject().apply {
                            put("t", "match")
                            put("l", "المباراة القادمة")
                            put("v", "${m.home} × ${m.away}")
                            put("s", m.timeOrScore.ifBlank { "قريباً" })
                        })
                    }
                }
            }
        }
        return out.toString()
    }

    private fun formatRemainingCountdownAr(totalMinutes: Int): String {
        if (totalMinutes <= 0) return "حان الآن"
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "بعد $h س و $m د"
            h == 1 -> "بعد ساعة واحدة"
            h == 2 -> "بعد ساعتين"
            h in 3..10 -> "بعد $h ساعات"
            h > 10 -> "بعد $h ساعة"
            m == 1 -> "بعد دقيقة واحدة"
            m == 2 -> "بعد دقيقتين"
            m in 3..10 -> "بعد $m دقائق"
            else -> "بعد $m دقيقة"
        }
    }

    /** Shared Ticker builder honoring KEY_TICKERSECTIONS toggle map. */
    fun buildTickerItemsJson(context: Context, snap: LiveSnapshot): String {
        val sp = SettingsStore.prefs(context)
        val rawSec = SettingsStore.getStringSafely(sp, SettingsStore.KEY_TICKERSECTIONS, "")
        val secObj = try { if (rawSec.trim().startsWith("{")) JSONObject(rawSec) else null } catch (_: Throwable) { null }
        fun enabled(key: String): Boolean = secObj?.optBoolean(key, true) ?: true

        val arr = JSONArray()
        if (enabled("markets")) {
            for (m in snap.markets.take(24)) {
                val (cleanDelta, down) = sanitizeNumericMarketDelta(m.delta, if (m.isDown) "down" else "up")
                arr.put(JSONObject().apply {
                    put("k", "market")
                    put("l", m.label)
                    put("v", m.value)
                    put("d", cleanDelta)
                    put("tr", if (down) "down" else "up")
                })
            }
        }
        val pairs = listOf(
            "localNews" to "localNews",
            "worldNews" to "worldNews",
            "techNews" to "techNews",
            "sportsNews" to "sports"
        )
        for ((prefKey, mapKey) in pairs) {
            if (!enabled(prefKey)) continue
            val list = snap.newsByCategory[mapKey] ?: continue
            for (n in list.take(8)) {
                arr.put(JSONObject().apply {
                    put("k", "news")
                    put("b", n.badge)
                    put("text", n.headline)
                })
            }
        }
        return arr.toString()
    }

    /** Persist lightweight native snapshot JSONs for instant frame-0 hydration everywhere. */
    private fun persistOverlayCache(context: Context, snap: LiveSnapshot) {
        try {
            val compactJson = buildInfoBarSlotsJson(context, snap, isScreensaver = false)
            val ssInfoJson = buildInfoBarSlotsJson(context, snap, isScreensaver = true)
            val tickerJson = buildTickerItemsJson(context, snap)
            val adhkar = snap.adhkar.firstOrNull()
            val cache = context.getSharedPreferences("native_overlay_cache", Context.MODE_PRIVATE)
            cache.edit()
                .putString("w_temp", snap.weather.tempText)
                .putString("w_cond", snap.weather.condition)
                .putString("w_sub", snap.weather.highLowText)
                .putString("w_icon", snap.weather.iconKey)
                .putString("ad_title", adhkar?.title ?: "سبحان الله وبحمده")
                .putString("ad_meta", adhkar?.meta ?: "أذكار")
                .putString("compact_json", compactJson)
                .putString("ss_info_json", ssInfoJson)
                .putString("ticker_json", tickerJson)
                .apply()
        } catch (_: Throwable) { }
    }
}
