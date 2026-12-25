package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.app.AlertDialog
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.view.Window
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% native Kotlin interactive TV onboarding wizard (dynamic steps bound to STEP_TITLES.size):
 * 1. Welcome, 2. Location, 3. Favorite Team, 4. News Sources,
 * 5. Home Elements Visibility, 6. Home Clock & Date Format,
 * 7. Main Card Tabs, 8. Standalone Screensaver Customization,
 * 9. Smart Optional Add-ons, 10. Summary.
 */
class OnboardingActivity : Activity() {

    private data class Country(
        val code: String,
        val name: String,
        val timeZone: String,
        val method: Int,
        val gl: String,
        val ceid: String
    )

    private data class City(
        val id: String,
        val name: String,
        val lat: Double,
        val lon: Double,
        val timeZone: String
    )

    private data class LocData(
        val countryCode: String,
        val countryName: String,
        val cityId: String,
        val cityName: String,
        val lat: Double,
        val lon: Double,
        val timeZone: String,
        val method: Int,
        val gl: String,
        val ceid: String
    )

    private data class IconOption(
        val icon: String = "",
        val title: String,
        val subtitle: String,
        val selected: Boolean,
        val tag: String,
        val iconRes: Int = 0
    )

    companion object {
        private val TOTAL_STEPS get() = STEP_TITLES.size
        private val SOURCE_GROUPS = listOf("worldNews", "localNews", "techNews")
        private val ALL_TABS = listOf(
            "prayer" to "مواقيت اليوم",
            "imsakiyyah" to "إمساكية رمضان",
            "weather" to "الطقس",
            "news" to "الأخبار",
            "standings" to "ترتيب الدوري",
            "matches" to "مباريات فرقك",
            "sacred" to "آية اليوم / حديث اليوم",
            "notes" to "المذكرة والمهام",
            "birthdays" to "أعياد الميلاد والوفاة",
            "islamicEvents" to "المناسبات الدينية",
            "nationalEvents" to "المناسبات الوطنية",
            "globalEvents" to "المناسبات العالمية",
            "worldNews" to "الأخبار العالمية",
            "localNews" to "الأخبار المحلية",
            "techNews" to "الأخبار التقنية"
        )
        private val DEFAULT_TABS = listOf(
            "prayer", "weather", "news", "standings", "matches", "sacred", "notes"
        )
        private val STEP_TITLES = listOf(
            "مرحباً بك في مِحور TV",
            "حدّد موقعك",
            "اختر فريقك المفضل",
            "اختر مصادر الأخبار",
            "عناصر الشاشة الرئيسية",
            "ساعة وتاريخ الشاشة الرئيسية",
            "اختر التبويبات الظاهرة",
            "تخصيص شاشة التوقف",
            "نظام الإضافات الاختيارية الذكية (Add-ons)",
            "جاهز للانطلاق"
        )
        private val STEP_SUBTITLES = listOf(
            "خطوات سريعة لتخصيص اللانشر وشاشة التوقف بالكامل. كل الإعدادات تحفظ فورياً ويمكنك تعديلها من الإعدادات.",
            "الموقع يضبط مواقيت الصلاة والوقت والتاريخ والطقس والأخبار المحلية والمناسبات الوطنية تلقائياً.",
            "يُستخدم فريقك المفضل لترتيب تبويبي الدوري والمباريات وإبراز مبارياته أولاً.",
            "اختر مصادر الأخبار التي تريد متابعتها في تبويبات الأخبار العالمية والمحلية والتقنية.",
            "أظهر أو أخفِ العناصر الرئيسية للشاشة الرئيسية حسب ذوقك بضغطة زر بالريموت.",
            "اختر تصميم الساعة وتنسيق التاريخ الهجري والميلادي المتزامن مع الإعدادات.",
            "حدّد التبويبات التي تتبدّل داخل بطاقة المعلومات الرئيسية.",
            "خصّص شاشة التوقف المستقلة: الساعة، تنسيق التاريخ، العناصر، والتبويبات الدوّارة.",
            "ثبّت أو أزل الإضافات المتخصصة بضغطة واحدة من شبكة التطبيقات دون تضخيم حجم اللانشر الأساسي.",
            "راجع ملخّص اختياراتك بالكامل، ثم اضغط ابدأ الآن لتشغيل الشاشة الرئيسية."
        )
    }

    private lateinit var prefs: android.content.SharedPreferences
    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var step = 0

    private lateinit var root: FrameLayout
    private lateinit var stepTitleView: TextView
    private lateinit var heroTitleView: TextView
    private lateinit var heroSubtitleView: TextView
    private lateinit var bodyPanel: FrameLayout
    private lateinit var footer: LinearLayout
    private val progressDots = mutableListOf<View>()

    private var primaryButton: TextView? = null
    private var firstFocusTarget: View? = null
    private var countryListRef: ListView? = null
    private var cityListRef: ListView? = null
    private var pendingFocusTag: String? = null

    // Live onboarding state
    private lateinit var loc: LocData
    private var favoriteTeam: String = "ريال مدريد"
    private var enabledTabs: MutableList<String> = DEFAULT_TABS.toMutableList()
    private var tabOrder: MutableList<String> = ALL_TABS.map { it.first }.toMutableList()
    private val selectedSources = mutableMapOf<String, MutableList<String>>()

    // Step 5 (Home elements)
    private var showMainCard = true
    private var showAppDock = true
    private var showCompactBar = true
    private var showTickerBar = true
    private var showTopWeather = true
    private var showWifiBadge = true

    // Step 6 (Home Clock & Date)
    private var clockStyle = "classic"
    private var clockAdaptiveColor = false
    private var dateFormat = "both"

    // Step 8 (Screensaver customization)
    private var ssEnabled = true
    private var ssClockStyle = "analog-simple"
    private var ssDateFormat = "both"
    private var ssShowInfobar = true
    private var ssShowPrayerLine = true
    private var ssTickerMode = "all"
    private var ssTabs: MutableList<String> = DEFAULT_TABS.toMutableList()

    // Initial snapshot for Reset Defaults
    private lateinit var initialLoc: LocData
    private var initialTeam: String = "ريال مدريد"
    private var initialTabs: List<String> = emptyList()
    private var initialSources: Map<String, List<String>> = emptyMap()

    // Catalog data
    @Volatile private var dataReady = false
    private val countries = mutableListOf<Country>()
    private val citiesByCountry = mutableMapOf<String, MutableList<City>>()
    private val newsCatalog = linkedMapOf<String, MutableList<Pair<String, String>>>()
    private val localTeamsByCountry = mutableMapOf<String, List<String>>()
    private val internationalClubs = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)
        accentColor = try {
            if (intent?.hasExtra("accentColor") == true) intent.getIntExtra("accentColor", accentColor) else accentColor
        } catch (_: Throwable) {
            accentColor
        }
        prefs = SettingsStore.prefs(this)
        readInitialState()
        window.decorView.setBackgroundColor(Color.rgb(8, 13, 24))
        window.decorView.isSoundEffectsEnabled = false
        applyImmersive()
        setContentView(buildShell())
        startDataLoad()
        goStep(0)
    }

    private fun applyImmersive() {
        try {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )
        } catch (_: Throwable) {
        }
    }

    // ---------------------------------------------------------------------------------------------
    // State loading / persistence
    // ---------------------------------------------------------------------------------------------

    private fun readInitialState() {
        val locRaw = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "")
        val lo = try { if (locRaw.isNotBlank()) JSONObject(locRaw) else JSONObject() } catch (_: Throwable) { JSONObject() }
        val fallbackCity = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_CITYID, "jericho").ifBlank { "jericho" }
        loc = LocData(
            countryCode = lo.optString("countryCode", "PS").ifBlank { "PS" },
            countryName = lo.optString("countryName", "فلسطين").ifBlank { "فلسطين" },
            cityId = lo.optString("cityId", fallbackCity).ifBlank { fallbackCity },
            cityName = lo.optString("cityName", "أريحا").ifBlank { "أريحا" },
            lat = lo.optDouble("lat", 31.8611),
            lon = lo.optDouble("lon", 35.4618),
            timeZone = lo.optString("timeZone", "Asia/Hebron").ifBlank { "Asia/Hebron" },
            method = lo.optInt("method", 4),
            gl = lo.optString("gl", "PS").ifBlank { "PS" },
            ceid = lo.optString("ceid", "PS:ar").ifBlank { "PS:ar" }
        )
        favoriteTeam = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FAVORITETEAM, "ريال مدريد")
            .ifBlank { "ريال مدريد" }

        enabledTabs = parseStringList(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ENABLEDTABS, ""))
            .filter { k -> ALL_TABS.any { it.first == k } }
            .distinct()
            .toMutableList()
        if (enabledTabs.isEmpty()) enabledTabs = DEFAULT_TABS.toMutableList()

        tabOrder = parseStringList(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_TABORDER, ""))
            .filter { k -> ALL_TABS.any { it.first == k } }
            .distinct()
            .toMutableList()
        if (tabOrder.isEmpty()) tabOrder = ALL_TABS.map { it.first }.toMutableList()

        showMainCard = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWMAINCARD, true)
        showAppDock = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWAPPDOCK, true)
        showCompactBar = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWCOMPACTBAR, true)
        showTickerBar = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWTICKERBAR, true)
        showTopWeather = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWTOPWEATHER, true)
        showWifiBadge = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SHOWWIFIBADGE, true)

        val rawClockStyle = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_CLOCKSTYLE, "classic").ifBlank { "classic" }
        clockStyle = when (rawClockStyle) {
            "accent", "amiri-royal", "kufi-arch", "gradient" -> "classic"
            else -> rawClockStyle
        }
        clockAdaptiveColor = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_CLOCKADAPTIVECOLOR, rawClockStyle == "accent")
        dateFormat = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_DATEFORMAT, "both").ifBlank { "both" }

        ssEnabled = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERENABLED, true)
        val rawSsClock = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, "analog-simple").ifBlank { "analog-simple" }
        ssClockStyle = if (rawSsClock == "digital-gradient") "digital-modern" else rawSsClock
        ssDateFormat = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERDATEFORMAT, "both").ifBlank { "both" }
        ssShowInfobar = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        ssShowPrayerLine = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE, true)
        ssTickerMode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all").ifBlank { "all" }
        ssTabs = parseStringList(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERTABS, ""))
            .filter { k -> ALL_TABS.any { it.first == k } }
            .distinct()
            .toMutableList()
        if (ssTabs.isEmpty()) ssTabs = DEFAULT_TABS.toMutableList()

        val srcRaw = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SELECTEDNEWSSOURCES, "")
        if (srcRaw.isNotBlank()) {
            try {
                val o = JSONObject(srcRaw)
                for (g in SOURCE_GROUPS) {
                    val arr = o.optJSONArray(g) ?: continue
                    val list = mutableListOf<String>()
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "")
                        if (s.isNotBlank()) list.add(s)
                    }
                    if (list.isNotEmpty()) selectedSources[g] = list
                }
            } catch (_: Throwable) {
            }
        }

        initialLoc = loc
        initialTeam = favoriteTeam
        initialTabs = enabledTabs.toList()
        initialSources = selectedSources.mapValues { it.value.toList() }
    }

    private fun parseStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val out = mutableListOf<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotBlank()) out.add(s.trim())
            }
        } catch (_: Throwable) {
        }
        return out
    }

    private fun locJson(): JSONObject = JSONObject().apply {
        put("cityId", loc.cityId)
        put("cityName", loc.cityName)
        put("countryCode", loc.countryCode)
        put("countryName", loc.countryName)
        put("lat", loc.lat)
        put("lon", loc.lon)
        put("timeZone", loc.timeZone)
        put("method", loc.method)
        put("gl", loc.gl)
        put("ceid", loc.ceid)
        put("source", "catalog")
    }

    private fun sourcesJson(): JSONObject = JSONObject().apply {
        for (g in SOURCE_GROUPS) {
            put(g, JSONArray(selectedSources[g] ?: emptyList<String>()))
        }
    }

    private fun normalizedTabOrder(): List<String> {
        val out = mutableListOf<String>()
        for (k in tabOrder) {
            if (ALL_TABS.any { it.first == k } && k !in out) out.add(k)
        }
        for ((k, _) in ALL_TABS) {
            if (k !in out) out.add(k)
        }
        tabOrder = out.toMutableList()
        return out
    }

    private fun persistAll(markDone: Boolean) {
        val updates = linkedMapOf<String, Any?>(
            SettingsStore.KEY_CITYID to loc.cityId,
            SettingsStore.KEY_LOCATION to locJson(),
            SettingsStore.KEY_FAVORITETEAM to favoriteTeam,
            SettingsStore.KEY_SELECTEDNEWSSOURCES to sourcesJson(),
            SettingsStore.KEY_TABORDER to JSONArray(normalizedTabOrder()),
            SettingsStore.KEY_ENABLEDTABS to JSONArray(enabledTabs.toList()),
            SettingsStore.KEY_SHOWMAINCARD to showMainCard,
            SettingsStore.KEY_SHOWAPPDOCK to showAppDock,
            SettingsStore.KEY_SHOWCOMPACTBAR to showCompactBar,
            SettingsStore.KEY_SHOWTICKERBAR to showTickerBar,
            SettingsStore.KEY_SHOWTOPWEATHER to showTopWeather,
            SettingsStore.KEY_SHOWWIFIBADGE to showWifiBadge,
            SettingsStore.KEY_CLOCKSTYLE to clockStyle,
            SettingsStore.KEY_CLOCKADAPTIVECOLOR to clockAdaptiveColor,
            SettingsStore.KEY_DATEFORMAT to dateFormat,
            SettingsStore.KEY_SCREENSAVERENABLED to ssEnabled,
            SettingsStore.KEY_SCREENSAVERCLOCKSTYLE to ssClockStyle,
            SettingsStore.KEY_SCREENSAVERDATEFORMAT to ssDateFormat,
            SettingsStore.KEY_SCREENSAVERSHOWINFOBAR to ssShowInfobar,
            SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE to ssShowPrayerLine,
            SettingsStore.KEY_SCREENSAVERTICKERMODE to ssTickerMode,
            SettingsStore.KEY_SCREENSAVERTABS to JSONArray(ssTabs.toList()),
            SettingsStore.KEY_ONBOARDING_SKIPPED to true,
            SettingsStore.KEY_ONBOARDINGDONE to markDone,
            SettingsStore.KEY_ONBOARDINGSTEP to 0
        )
        SettingsStore.updatePrefs(this, updates, broadcast = true)
    }

    private fun resetToDefaults() {
        loc = initialLoc
        favoriteTeam = initialTeam
        enabledTabs = initialTabs.toMutableList()
        selectedSources.clear()
        for ((k, v) in initialSources) selectedSources[k] = v.toMutableList()
        showMainCard = true; showAppDock = true; showCompactBar = true
        showTickerBar = true; showTopWeather = true; showWifiBadge = true
        clockStyle = "classic"; clockAdaptiveColor = false; dateFormat = "both"
        ssEnabled = true; ssClockStyle = "analog-simple"; ssDateFormat = "both"
        ssShowInfobar = true; ssShowPrayerLine = true; ssTickerMode = "all"
        ssTabs = DEFAULT_TABS.toMutableList()
    }

    // ---------------------------------------------------------------------------------------------
    // Data loading from shared/assets/data
    // ---------------------------------------------------------------------------------------------

    private fun startDataLoad() {
        Thread {
            loadDataSync()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                dataReady = true
                if (step in 1..3) renderStep()
            }
        }.start()
    }

    private fun readAsset(path: String): String =
        assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun loadDataSync() {
        try {
            val arr = JSONObject(readAsset("data/cities/countries.json")).optJSONArray("countries")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val code = o.optString("code", "").trim()
                    if (code.isBlank()) continue
                    countries.add(
                        Country(
                            code = code,
                            name = o.optString("name", code),
                            timeZone = o.optString("timeZone", o.optString("timezone", "Asia/Hebron")).ifBlank { "Asia/Hebron" },
                            method = o.optInt("method", 4),
                            gl = o.optString("gl", code),
                            ceid = o.optString("ceid", "$code:ar")
                        )
                    )
                }
            }
        } catch (_: Throwable) { }

        try {
            val arr = JSONObject(readAsset("data/cities/cities.json")).optJSONArray("cities")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val cc = o.optString("countryCode", "").trim()
                    if (cc.isBlank()) continue
                    val name = o.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val id = o.optString("cityId", "").ifBlank { o.optString("id", "$cc-$i") }
                    val city = City(
                        id = id,
                        name = name,
                        lat = o.optDouble("lat", 0.0),
                        lon = o.optDouble("lon", 0.0),
                        timeZone = o.optString("timezone", o.optString("timeZone", "")).ifBlank { "Asia/Hebron" }
                    )
                    citiesByCountry.getOrPut(cc) { mutableListOf() }.add(city)
                }
            }
        } catch (_: Throwable) { }

        try {
            val cat = JSONObject(readAsset("data/main/news.json")).optJSONObject("NEWS_SOURCES_CATALOG")
            if (cat != null) {
                for (g in SOURCE_GROUPS) {
                    val arr = cat.optJSONArray(g) ?: continue
                    val list = mutableListOf<Pair<String, String>>()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id", "").trim()
                        if (id.isBlank()) continue
                        list.add(id to o.optString("name", id))
                    }
                    newsCatalog[g] = list
                }
            }
        } catch (_: Throwable) { }
        ensureSourcesInitialized()

        try {
            val sports = JSONObject(readAsset("data/main/sports.json"))
            val localObj = sports.optJSONObject("LOCAL_SPORTS_TEAMS_BY_COUNTRY")
            if (localObj != null) {
                val it = localObj.keys()
                while (it.hasNext()) {
                    val code = it.next()
                    val o = localObj.optJSONObject(code) ?: continue
                    val teams = mutableListOf<String>()
                    val national = o.optJSONObject("national")?.optString("name", "")?.trim().orEmpty()
                    if (national.isNotBlank()) teams.add(national)
                    val clubs = o.optJSONArray("clubs")
                    if (clubs != null) {
                        for (i in 0 until clubs.length()) {
                            val c = clubs.optString(i, "").trim()
                            if (c.isNotBlank()) teams.add(c)
                        }
                    }
                    localTeamsByCountry[code] = teams
                }
            }
            val intl = sports.optJSONArray("INTERNATIONAL_CLUBS")
            if (intl != null) {
                for (i in 0 until intl.length()) {
                    val c = intl.optString(i, "").trim()
                    if (c.isNotBlank()) internationalClubs.add(c)
                }
            }
        } catch (_: Throwable) { }
    }

    private fun ensureSourcesInitialized() {
        for (g in SOURCE_GROUPS) {
            val catalogIds = newsCatalog[g]?.map { it.first } ?: emptyList()
            if (catalogIds.isEmpty()) continue
            val cur = selectedSources[g]?.filter { catalogIds.contains(it) }?.toMutableList() ?: mutableListOf()
            if (cur.isEmpty()) cur.addAll(catalogIds)
            selectedSources[g] = cur
        }
    }

    private fun teamsForCurrentCountry(): List<String> {
        val local = localTeamsByCountry[loc.countryCode] ?: localTeamsByCountry["PS"] ?: emptyList()
        return (local + internationalClubs).distinct().take(18)
    }

    private fun totalSelectedSources(): Int =
        SOURCE_GROUPS.sumOf { (selectedSources[it] ?: emptyList()).size }

    // ---------------------------------------------------------------------------------------------
    // Glassy Shell & Choice Card UI helpers
    // ---------------------------------------------------------------------------------------------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Int = (v * resources.displayMetrics.density).toInt()

    private fun panelBackground(): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(24).toFloat()
        setColor(Color.argb(218, 13, 20, 36))
        setStroke(dp(1), Color.argb(102, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
    }

    private val pillBgCache = HashMap<Long, GradientDrawable>()

    private fun pillBackground(selected: Boolean, focused: Boolean, primary: Boolean = false): GradientDrawable {
        val key = (accentColor.toLong() shl 4) or
            (if (selected) 4L else 0L) or
            (if (focused) 2L else 0L) or
            (if (primary) 1L else 0L)
        pillBgCache[key]?.let { return it }
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        val created = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            when {
                primary -> {
                    if (focused) {
                        setColor(Color.argb(255, ar, ag, ab))
                        setStroke(dp(2), Color.WHITE)
                    } else {
                        setColor(Color.argb(135, 22, 31, 50))
                        setStroke(dp(1), Color.argb(72, 148, 163, 184))
                    }
                }
                focused -> {
                    setColor(Color.argb(if (selected) 220 else 195, (ar * 0.35f + 22).toInt(), (ag * 0.35f + 36).toInt(), (ab * 0.35f + 62).toInt()))
                    setStroke(dp(2), accentColor)
                }
                selected -> {
                    setColor(Color.argb(148, (ar * 0.25f + 16).toInt(), (ag * 0.25f + 38).toInt(), (ab * 0.25f + 64).toInt()))
                    setStroke(dp(1), Color.argb(190, ar, ag, ab))
                }
                else -> {
                    setColor(Color.argb(125, 22, 31, 50))
                    setStroke(dp(1), Color.argb(62, 148, 163, 184))
                }
            }
        }
        pillBgCache[key] = created
        return created
    }

    private fun textColorFor(primary: Boolean, selected: Boolean, focused: Boolean): Int {
        return when {
            primary -> if (focused) Color.WHITE else Color.rgb(218, 226, 238)
            selected || focused -> Color.WHITE
            else -> Color.rgb(210, 222, 238)
        }
    }

    /** Icon choice card with emoji badge, bold title, optional subtitle, zoom + adaptive accent glow on focus. */
    private fun makeChoiceCard(item: IconOption, onClick: () -> Unit): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(12), dp(9), dp(12), dp(9))
            minimumHeight = dp(48)
            tag = item.tag
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            background = pillBackground(item.selected, false)
        }

        val iconView: View = if (item.iconRes != 0) {
            ImageView(this).apply {
                setImageResource(item.iconRes)
                setColorFilter(textColorFor(false, item.selected, false))
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply {
                    marginEnd = dp(8)
                    marginStart = dp(4)
                }
            }
        } else {
            TextView(this).apply {
                text = item.icon
                textSize = 18f
                gravity = Gravity.CENTER
                setPadding(dp(4), 0, dp(8), 0)
            }
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }
        val titleTv = TextView(this).apply {
            text = item.title
            textSize = 13.5f
            typeface = if (item.selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(textColorFor(false, item.selected, false))
        }
        textCol.addView(titleTv)

        if (item.subtitle.isNotBlank()) {
            val subTv = TextView(this).apply {
                text = item.subtitle
                textSize = 11f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(if (item.selected) Color.rgb(190, 225, 250) else Color.rgb(148, 163, 184))
            }
            textCol.addView(subTv)
        }

        val badgeTv = TextView(this).apply {
            text = if (item.selected) "✓" else "○"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (item.selected) accentColor else Color.rgb(110, 128, 152))
            setPadding(dp(8), 0, dp(4), 0)
        }

        card.addView(iconView)
        card.addView(textCol)
        card.addView(badgeTv)

        card.setOnFocusChangeListener { v, hasFocus ->
            v.background = pillBackground(item.selected, hasFocus)
            titleTv.setTextColor(textColorFor(false, item.selected, hasFocus))
            if (iconView is ImageView) {
                iconView.setColorFilter(textColorFor(false, item.selected, hasFocus))
            }
            val sc = if (hasFocus) 1.04f else 1f
            v.animate().scaleX(sc).scaleY(sc).setDuration(80L).start()
        }
        card.setOnClickListener { onClick() }
        return card
    }

    private fun makeActionButton(text: String, primary: Boolean, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            id = View.generateViewId()
            this.text = text
            textSize = 14f
            typeface = if (primary) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(10), dp(20), dp(10))
            minHeight = dp(42)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setTextColor(textColorFor(primary, false, false))
            background = pillBackground(false, false, primary)
            setOnFocusChangeListener { v, hasFocus ->
                v.background = pillBackground(false, hasFocus, primary)
                (v as? TextView)?.setTextColor(textColorFor(primary, false, hasFocus))
                v.elevation = if (hasFocus) dp(10).toFloat() else 0f
                val sc = if (hasFocus) 1.05f else 1f
                v.animate().scaleX(sc).scaleY(sc).setDuration(80L).start()
            }
            setOnClickListener { onClick() }
        }
    }

    /** Focus selector for dropdown fields: glowing accent border + soft elevation glow + slight zoom. */
    private fun attachDropdownFocus(btn: TextView) {
        fun applyFocused(v: TextView, focused: Boolean) {
            val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
            v.background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(
                    if (focused) Color.argb(230, (ar * 0.30f + 20).toInt(), (ag * 0.30f + 34).toInt(), (ab * 0.30f + 58).toInt())
                    else Color.argb(175, 28, 39, 60)
                )
                setStroke(
                    dp(if (focused) 2 else 1),
                    if (focused) accentColor else Color.argb(90, ar, ag, ab)
                )
            }
            v.elevation = if (focused) dp(10).toFloat() else dp(1).toFloat()
            val sc = if (focused) 1.025f else 1f
            v.animate().scaleX(sc).scaleY(sc).setDuration(80L).start()
        }
        applyFocused(btn, false)
        btn.setOnFocusChangeListener { v, focused -> applyFocused(v as TextView, focused) }
    }

    private fun buildShell(): View {
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(8, 13, 24),
                    Color.rgb((ar * 0.14f + 12).toInt(), (ag * 0.14f + 22).toInt(), (ab * 0.18f + 42).toInt()),
                    Color.rgb(8, 14, 26)
                )
            )
            isSoundEffectsEnabled = false
        }

        // Centered glassy floating card container
        val cardFrame = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(36), dp(22), dp(36), dp(18))
        }
        root.addView(cardFrame, FrameLayout.LayoutParams(MATCH, MATCH))

        val progressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        for (i in 0 until TOTAL_STEPS) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(6).toFloat()
                    setColor(Color.argb(90, 148, 163, 184))
                }
                layoutParams = LinearLayout.LayoutParams(dp(12), dp(8)).apply { marginEnd = dp(6) }
            }
            progressDots.add(dot)
            progressRow.addView(dot)
        }
        stepTitleView = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            setPadding(dp(12), 0, 0, 0)
        }
        progressRow.addView(stepTitleView)
        cardFrame.addView(progressRow)

        heroTitleView = TextView(this).apply {
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, dp(6), 0, dp(2))
        }
        cardFrame.addView(heroTitleView)

        heroSubtitleView = TextView(this).apply {
            textSize = 13.5f
            setTextColor(Color.rgb(175, 190, 212))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        cardFrame.addView(heroSubtitleView)

        val bodyHost = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, 0, 1f).apply { topMargin = dp(12) }
        }
        bodyPanel = FrameLayout(this).apply {
            background = panelBackground()
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        bodyHost.addView(bodyPanel, FrameLayout.LayoutParams(MATCH, MATCH))
        cardFrame.addView(bodyHost)

        footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) }
        }
        cardFrame.addView(footer)
        cardFrame.addView(TextView(this).apply {
            text = "© جميع الحقوق محفوظة للمطور وائل — يُحظر النسخ أو إعادة التوزيع بدون إذن"
            textSize = 10.5f
            gravity = Gravity.CENTER
            setTextColor(Color.argb(155, 203, 213, 225))
            setPadding(0, dp(6), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(MATCH, WRAP))
        return root
    }

    private fun updateProgress() {
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        for (i in progressDots.indices) {
            val active = i == step
            val done = i < step
            val lp = progressDots[i].layoutParams as LinearLayout.LayoutParams
            lp.width = dp(if (active) 28 else 12)
            lp.height = dp(8)
            progressDots[i].layoutParams = lp
            val dotBg = (progressDots[i].background as? GradientDrawable) ?: GradientDrawable().also {
                it.cornerRadius = dp(6).toFloat()
                progressDots[i].background = it
            }
            dotBg.setColor(
                when {
                    active -> accentColor
                    done -> Color.argb(185, ar, ag, ab)
                    else -> Color.argb(72, 148, 163, 184)
                }
            )
        }
    }

    private fun buildFooter() {
        footer.removeAllViews()
        primaryButton = null
        val primaryGroup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val secondaryGroup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val lastIdx = TOTAL_STEPS - 1
        if (step > 0) {
            primaryGroup.addView(makeActionButton("◀  السابق", false) { goStep(step - 1) }.withMarginEnd(dp(8)))
        }
        if (step in 1 until lastIdx) {
            primaryGroup.addView(makeActionButton("تخطي هذه الخطوة", false) {
                persistAll(false)
                goStep(step + 1)
            }.withMarginEnd(dp(8)))
        }
        val primary = makeActionButton(
            if (step < lastIdx) "التالي  ▶" else "ابدأ الآن  ✓",
            true
        ) {
            if (step < lastIdx) {
                persistAll(false)
                goStep(step + 1)
            } else {
                persistAll(true)
                launchMain(markDone = true, toast = "تم حفظ إعدادات الترحيب بنجاح")
            }
        }
        primaryButton = primary
        primaryGroup.addView(primary)

        secondaryGroup.addView(makeActionButton("لاحقاً", false) {
            persistAll(false)
            launchMain(markDone = false, toast = "يمكنك إكمال معالج الترحيب لاحقاً من الإعدادات")
        }.withMarginEnd(dp(8)))
        secondaryGroup.addView(makeActionButton("الإعدادات الافتراضية", false) {
            resetToDefaults()
            persistAll(true)
            launchMain(markDone = true, toast = "تم البدء بالإعدادات الافتراضية")
        })

        footer.addView(primaryGroup)
        footer.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        footer.addView(secondaryGroup)

        // RTL horizontal chains: child 0 is the rightmost. LEFT = next index, RIGHT = previous index.
        fun wireRow(group: LinearLayout) {
            val n = group.childCount
            for (i in 0 until n) {
                val v = group.getChildAt(i)
                if (i + 1 < n) v.nextFocusLeftId = group.getChildAt(i + 1).id
                if (i - 1 >= 0) v.nextFocusRightId = group.getChildAt(i - 1).id
            }
        }
        wireRow(primaryGroup)
        wireRow(secondaryGroup)
        if (primaryGroup.childCount > 0 && secondaryGroup.childCount > 0) {
            val lastPrimary = primaryGroup.getChildAt(primaryGroup.childCount - 1)
            val firstSecondary = secondaryGroup.getChildAt(0)
            lastPrimary.nextFocusLeftId = firstSecondary.id
            firstSecondary.nextFocusRightId = lastPrimary.id
            for (i in 0 until primaryGroup.childCount) {
                primaryGroup.getChildAt(i).nextFocusDownId = firstSecondary.id
            }
            for (i in 0 until secondaryGroup.childCount) {
                secondaryGroup.getChildAt(i).nextFocusUpId = primary.id
            }
        }
    }

    private fun TextView.withMarginEnd(margin: Int): TextView {
        layoutParams = LinearLayout.LayoutParams(WRAP, WRAP).apply { marginEnd = margin }
        return this
    }

    private fun launchMain(markDone: Boolean, toast: String) {
        // Either way the user has passed the wizard: MainActivity must never send them back to it on cold boot.
        MainActivity.onboardingDoneInMemory = true
        try { Toast.makeText(this, toast, Toast.LENGTH_SHORT).show() } catch (_: Throwable) { }
        val i = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (!markDone) putExtra(MainActivity.EXTRA_SKIP_ONBOARDING_ONCE, true)
        }
        try { startActivity(i) } catch (_: Throwable) { }
        finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }

    // ---------------------------------------------------------------------------------------------
    // Step rendering
    // ---------------------------------------------------------------------------------------------

    private fun goStep(next: Int) {
        step = next.coerceIn(0, TOTAL_STEPS - 1)
        renderStep()
    }

    private fun renderStep() {
        stepTitleView.text = "الإعداد الترحيبي · الخطوة ${step + 1} من ${STEP_TITLES.size}"
        heroTitleView.text = STEP_TITLES[step]
        heroSubtitleView.text = if (step == 0) {
            "${STEP_TITLES.size} خطوات سريعة لتخصيص اللانشر وشاشة التوقف بالكامل. كل الإعدادات تحفظ فورياً ويمكنك تعديلها من الإعدادات."
        } else {
            STEP_SUBTITLES.getOrElse(step) { "" }
        }
        updateProgress()
        bodyPanel.removeAllViews()
        firstFocusTarget = null
        countryListRef = null
        cityListRef = null
        when (step) {
            0 -> buildWelcomeStep()
            1 -> buildLocationStep()
            2 -> buildTeamStep()
            3 -> buildSourcesStep()
            4 -> buildHomeElementsStep()
            5 -> buildHomeClockStep()
            6 -> buildTabsStep()
            7 -> buildScreensaverStep()
            8 -> buildAddonsStep()
            else -> buildSummaryStep()
        }
        buildFooter()
        val pbId = primaryButton?.id ?: View.NO_ID
        countryListRef?.nextFocusDownId = pbId
        cityListRef?.nextFocusDownId = pbId
        pendingFocusTag = null
        root.post {
            val target = firstFocusTarget?.takeIf { it.isAttachedToWindow } ?: primaryButton
            try { target?.requestFocus() } catch (_: Throwable) { }
        }
    }

    private fun showLoading() {
        val tv = TextView(this).apply {
            text = "جارٍ تحميل البيانات..."
            textSize = 16f
            setTextColor(Color.rgb(175, 190, 212))
            gravity = Gravity.CENTER
        }
        bodyPanel.addView(tv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun addInfoRow(container: LinearLayout, label: String, value: String, marginTop: Int = 8) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(115, 28, 39, 60))
                setStroke(dp(1), Color.argb(55, 148, 163, 184))
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val l = TextView(this).apply {
            text = label
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(226, 232, 240))
        }
        val v = TextView(this).apply {
            text = value
            textSize = 13f
            setTextColor(accentColor)
            gravity = Gravity.END
        }
        row.addView(l, LinearLayout.LayoutParams(WRAP, WRAP))
        row.addView(v, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(12) })
        container.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(marginTop) })
    }

    private fun addChoiceGrid(
        container: LinearLayout,
        items: List<IconOption>,
        columns: Int,
        onPick: (Int) -> Unit
    ) {
        var row: LinearLayout? = null
        for (i in items.indices) {
            if (i % columns == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                container.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                    topMargin = if (i == 0) 0 else dp(7)
                })
            }
            val item = items[i]
            val card = makeChoiceCard(item) { onPick(i) }
            if (pendingFocusTag != null && pendingFocusTag == item.tag) {
                firstFocusTarget = card
            } else if (firstFocusTarget == null) {
                firstFocusTarget = card
            }
            row?.addView(card, LinearLayout.LayoutParams(0, WRAP, 1f).apply {
                marginEnd = dp(4)
                marginStart = dp(4)
            })
        }
        val rem = if (items.isEmpty()) 0 else (columns - items.size % columns) % columns
        for (r in 0 until rem) {
            row?.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply {
                marginEnd = dp(4)
                marginStart = dp(4)
            })
        }
    }

    private fun scrollBody(): Pair<ScrollView, LinearLayout> {
        val sv = ScrollView(this).apply {
            isFillViewport = true
            isSoundEffectsEnabled = false
            isFocusable = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        sv.addView(content, FrameLayout.LayoutParams(MATCH, WRAP))
        return sv to content
    }

    private fun buildSectionTitle(text: String, topDp: Int = 10): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            setPadding(0, dp(topDp), 0, dp(6))
        }
    }

    // Step 0: Welcome
    private fun buildWelcomeStep() {
        val (sv, content) = scrollBody()

        // Hero prominent button for Launcher Features Tour (v1.0.0 Launch)
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)
        val tourBtn = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(18), dp(14), dp(18), dp(14))
            fun applyState(f: Boolean) {
                background = GradientDrawable(
                    GradientDrawable.Orientation.RIGHT_LEFT,
                    if (f) intArrayOf(accentColor, Color.argb(230, ar, ag, ab))
                    else intArrayOf(Color.argb(165, ar, ag, ab), Color.argb(125, 22, 32, 54))
                ).apply {
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(if (f) 2 else 1), if (f) Color.WHITE else Color.argb(160, ar, ag, ab))
                }
            }
            applyState(false)
            setOnFocusChangeListener { _, f -> applyState(f) }
            setOnClickListener { showLauncherFeaturesTourDialog() }
            val star = ImageView(this@OnboardingActivity).apply {
                setImageResource(R.drawable.ic_sec_appearance)
                setColorFilter(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                    marginStart = dp(4)
                    marginEnd = dp(12)
                }
            }
            val titleCol = LinearLayout(this@OnboardingActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
            }
            val mainTitle = TextView(this@OnboardingActivity).apply {
                text = "الجولة التعريفية الشاملة بميزات اللانشر (v1.0.0)"
                textSize = 15.5f
                typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
                setTextColor(Color.WHITE)
            }
            val subTitle = TextView(this@OnboardingActivity).apply {
                text = "9 صفحات تفاعلية تستعرض 18 ميزة كاملة بمعاينات حية نيتف: الأداء، الألوان التكيفية، البطاقات، الساعة، الأشرطة، شاشة التوقف، المكتبة الإسلامية، ونظام الإضافات"
                textSize = 12.2f
                setTextColor(Color.rgb(226, 232, 240))
                setPadding(0, dp(3), 0, 0)
            }
            titleCol.addView(mainTitle)
            titleCol.addView(subTitle)
            val actionBadge = TextView(this@OnboardingActivity).apply {
                text = "ابدأ الجولة (9 صفحات) ◀"
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(Color.argb(95, 0, 0, 0))
                }
                setPadding(dp(12), dp(6), dp(12), dp(6))
            }
            addView(star)
            addView(titleCol)
            addView(actionBadge)
        }
        content.addView(tourBtn, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(14) })
        firstFocusTarget = tourBtn

        val cards = listOf(
            R.drawable.ic_sec_location to "الموقع والمواقيت: ضبط الدولة والمدينة والطقس وأوقات الأذان",
            R.drawable.ic_sec_topbar to "عناصر الشاشة: إظهار/إخفاء البطاقة وشريط التطبيقات والمعلومات",
            R.drawable.ic_sec_fonts to "الساعة والتاريخ: تنسيق الساعة والهجري والميلادي",
            R.drawable.ic_sec_screensaver to "شاشة التوقف المستقلة: ساعة عقارب/رقمية وتبويبات دوّارة"
        )
        var row: LinearLayout? = null
        for ((idx, pair) in cards.withIndex()) {
            if (idx % 2 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                content.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = if (idx == 0) 0 else dp(8) })
            }
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(14))
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(Color.argb(128, 22, 32, 54))
                    setStroke(dp(1), Color.argb(65, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                }
            }
            box.addView(ImageView(this).apply {
                setImageResource(pair.first)
                setColorFilter(Color.rgb(226, 232, 240))
                layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                    marginEnd = dp(10)
                }
            })
            box.addView(TextView(this).apply {
                text = pair.second; textSize = 13.5f; setTextColor(Color.rgb(226, 232, 240))
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
            })
            row?.addView(box, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginEnd = dp(4); marginStart = dp(4) })
        }
        val hint = TextView(this).apply {
            text = "اضغط «التالي ▶» للبدء في الإعداد أو «الإعدادات الافتراضية» للانتقال فوراً."
            textSize = 13f
            setTextColor(Color.rgb(160, 178, 204))
            setPadding(0, dp(16), 0, 0)
        }
        content.addView(hint)
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private data class TourFeature(
        val id: Int,
        val iconRes: Int,
        val badge: String,
        val title: String,
        val description: String,
        val accentHex: String
    )

    private data class TourPage(
        val pageTitle: String,
        val first: TourFeature,
        val second: TourFeature
    )

    private fun showLauncherFeaturesTourDialog() {
        val pages = listOf(
            TourPage(
                pageTitle = "الأساس الهندسي والهوية البصرية",
                first = TourFeature(
                    id = 0,
                    iconRes = R.drawable.ic_sec_setup,
                    badge = "100% Native",
                    title = "الواجهة النيتف السريعة",
                    description = "مبنية بالكامل بمكونات أندرويد أصلية بدون WebView في الشاشات النشطة، ما يمنحك إقلاعاً فورياً واستجابة لحظية للريموت ومعدل 60fps ثابت حتى على أجهزة التلفاز المتوسطة والضعيفة.",
                    accentHex = "#38BDF8"
                ),
                second = TourFeature(
                    id = 1,
                    iconRes = R.drawable.ic_sec_appearance,
                    badge = "Adaptive Engine",
                    title = "نظام الألوان التكيفي الذكي",
                    description = "يستخرج تلقائياً لوحة لونية متناسقة من صورة الخلفية المختارة ويوزّعها على البطاقات والأيقونات والساعة والأشرطة مع ضمان تباين واضح للقراءة وتحكم كامل بالشفافية والتوهج.",
                    accentHex = "#A78BFA"
                )
            ),
            TourPage(
                pageTitle = "البطاقة التفاعلية وبطاقة الصور",
                first = TourFeature(
                    id = 2,
                    iconRes = R.drawable.ic_sec_card,
                    badge = "15 تبويباً حياً",
                    title = "البطاقة التفاعلية بـ 15 تبويباً",
                    description = "تجمع مواقيت الصلاة وإمساكية رمضان وطقس 5 أيام والأخبار والترتيب والمباريات وآية اليوم والملاحظات والمناسبات، مع تمدد وتقلص ديناميكي ناعم يتكيّف تلقائياً مع حجم كل تبويب.",
                    accentHex = "#34D399"
                ),
                second = TourFeature(
                    id = 3,
                    iconRes = R.drawable.ic_pill_device,
                    badge = "Disk Cache دائم",
                    title = "بطاقة الصور بكاش القرص",
                    description = "تعرض صورك المفضلة أو الخلفيات العائلية بتبديل هادئ وإطار زجاجي أنيق، وتحفظ الصور محلياً على القرص لتعمل فوراً حتى عند انقطاع الإنترنت وبأقل استهلاك للذاكرة.",
                    accentHex = "#FBBF24"
                )
            ),
            TourPage(
                pageTitle = "الساعة الفنية والمناسبات",
                first = TourFeature(
                    id = 4,
                    iconRes = R.drawable.ic_sec_fonts,
                    badge = "10 أنماط عربية",
                    title = "الساعة الفنية بـ 10 أنماط",
                    description = "اختَر بين خطوط الأميري والرقعة والكوفي والديواني والعربي الرفيع والساعة الرقمية وساعات العقارب الفاخرة، مع تاريخ هجري وميلادي مزدوج وتدرج لوني تكيفي.",
                    accentHex = "#60A5FA"
                ),
                second = TourFeature(
                    id = 5,
                    iconRes = R.drawable.ic_sec_location,
                    badge = "العدّ التنازلي",
                    title = "عداد رمضان والمناسبات",
                    description = "يبرز الوقت المتبقي على الصلاة القادمة وعداد أيام شهر رمضان المبارك والأعياد والمناسبات الدينية والوطنية والعالمية وتذكيرات أعياد الميلاد في موضع واضح ومرتّب.",
                    accentHex = "#F59E0B"
                )
            ),
            TourPage(
                pageTitle = "الأشرطة السفلية الحية",
                first = TourFeature(
                    id = 6,
                    iconRes = R.drawable.ic_sec_infobar,
                    badge = "3 خانات ذكية",
                    title = "شريط المعلومات بالخانات الثلاث",
                    description = "يعرض افتراضياً بالتدرج الزجاجي الأسود الداكن الأنيق ثلاثة عناصر متوازنة قابلة للتخصيص الكامل (الطقس، الصلاة، المباريات أو الأخبار) مع فواصل زجاجية وتحكم كامل بالشفافية.",
                    accentHex = "#22D3EE"
                ),
                second = TourFeature(
                    id = 7,
                    iconRes = R.drawable.ic_sec_ticker,
                    badge = "معتَم 100% افتراضياً",
                    title = "الشريط المتحرك للأخبار والعملات",
                    description = "شريط إخباري واقتصادي سلس من اليمين إلى اليسار يبدأ بدون شفافية لوضوح فائق، مع شارات ملونة للأقسام وأسعار العملات والسلع والمعادن وأسهم الصعود والهبوط.",
                    accentHex = "#4ADE80"
                )
            ),
            TourPage(
                pageTitle = "الروحانية والتحكم بالريموت",
                first = TourFeature(
                    id = 8,
                    iconRes = R.drawable.ic_sec_radio_worship,
                    badge = "كبسولة مستقلة",
                    title = "كبسولة الأذكار اليومية",
                    description = "منفصلة تماماً عن الساعة لمنع التداخل عند تغيير أنماط الخط، وتعرض أذكار الصباح والمساء والأدعية داخل كبسولة زجاجية قابلة للتخصيص في الشفافية والموقع والتكبير.",
                    accentHex = "#C084FC"
                ),
                second = TourFeature(
                    id = 9,
                    iconRes = R.drawable.ic_sec_topbar,
                    badge = "D-Pad مثالي",
                    title = "الشريط العلوي والتحكم الكامل بالريموت",
                    description = "أيقونات وصول سريع للبحث والتطبيقات والراديو والقرآن والإعدادات والشبكة والطقس مع ترتيب وإخفاء مرن وتنقل سلس بأسهم الريموت وهالة تركيز واضحة.",
                    accentHex = "#38BDF8"
                )
            ),
            TourPage(
                pageTitle = "الحماية الذكية والتوسعة",
                first = TourFeature(
                    id = 10,
                    iconRes = R.drawable.ic_sec_screensaver,
                    badge = "حماية OLED",
                    title = "شاشة التوقف الذكية بحماية OLED",
                    description = "خدمة DreamService أصلية مستقلة بإعدادات خاصة وساعة وتبويبات دوّارة، تحمي شاشات OLED من الاحتراق عبر إزاحة بصرية دقيقة وغير محسوسة (Drift).",
                    accentHex = "#4ADE80"
                ),
                second = TourFeature(
                    id = 11,
                    iconRes = R.drawable.ic_sec_detail,
                    badge = "عرض مُوسّع",
                    title = "نوافذ التفاصيل والتوسعة",
                    description = "افتح أي تبويب بضغطة واحدة داخل نافذة تفاصيل فسيحة ومريحة للقراءة من مسافة التلفاز مع تبديل تلقائي اختياري وترتيب وتخصيص كامل للتبويبات المعروضة.",
                    accentHex = "#F472B6"
                )
            ),
            TourPage(
                pageTitle = "المكتبة الإسلامية والصوتيات",
                first = TourFeature(
                    id = 12,
                    iconRes = R.drawable.ic_pill_quran,
                    badge = "محتوى متكامل",
                    title = "المكتبة الإسلامية الشاملة",
                    description = "القرآن الكريم كاملاً بخط واضح مع تفسيري الميسر والجلالين، وحصن المسلم والأذكار والأدعية، وكتب الحديث (صحيح البخاري وصحيح مسلم والأربعون النووية) داخل شاشات أصلية سريعة.",
                    accentHex = "#FBBF24"
                ),
                second = TourFeature(
                    id = 13,
                    iconRes = R.drawable.ic_pill_radio,
                    badge = "1286 محطة",
                    title = "الراديو المباشر وإذاعات القرآن",
                    description = "مكتبة ضخمة تضم 1286 محطة إذاعية عربية وإسلامية وعالمية مع تشغيل مستقر في الخلفية، مفضلة سريعة، وإضافة محطات مخصصة، وإمكانية خفض الصوت أثناء الأذان.",
                    accentHex = "#34D399"
                )
            ),
            TourPage(
                pageTitle = "واحة الأطفال والعائلة",
                first = TourFeature(
                    id = 14,
                    iconRes = R.drawable.ic_sec_kids,
                    badge = "قسم آمن 100%",
                    title = "واحة الأطفال: القصص، الفيديو، وتعليم القرآن",
                    description = "موسوعة قصص مصوّرة ومسموعة بنصفين متقابلين (نص مشكّل مع قارئ صوتي ومشهد مصوّر يتبدل تلقائياً)، مكتبة فيديوهات آمنة بدون إعلانات، وتعليم القرآن الكريم (جزء عمّ وتبارك) بصوت الشيخ المنشاوي المعلم مع اختبار الحفظ.",
                    accentHex = "#FBBF24"
                ),
                second = TourFeature(
                    id = 15,
                    iconRes = R.drawable.ic_pill_kids,
                    badge = "تعلم وألعاب وحماية",
                    title = "التعليم التفاعلي، الألعاب، النجوم والحماية الأبوية",
                    description = "صفحات تفاعلية للحروف والأرقام والألوان بنطق عربي فوري، 3 ألعاب ذكاء بالريموت (الذاكرة، بنك +200 سؤال ولغز، أين الحرف)، عدّاد نجوم ذهبية واحتفالات، مع قفل حماية أبوي ومؤقت راحة.",
                    accentHex = "#EC4899"
                )
            ),
            TourPage(
                pageTitle = "نظام الإضافات الاختيارية (Add-ons)",
                first = TourFeature(
                    id = 16,
                    iconRes = R.drawable.ic_sec_kids,
                    badge = "Add-ons",
                    title = "الإضافات الاختيارية الذكية",
                    description = "واحة الأطفال، المكتبة الإسلامية الشاملة، الخلفيات الحية السينمائية، وأدوات صيانة التلفاز تُثبّت فقط عند الحاجة، ليبقى اللانشر خفيفاً وسريعاً دون إثقال بالميزات غير المستخدمة.",
                    accentHex = "#38BDF8"
                ),
                second = TourFeature(
                    id = 17,
                    iconRes = R.drawable.ic_sec_detail,
                    badge = "تثبيت/حذف",
                    title = "تثبيت أو حذف بضغطة زر",
                    description = "من شبكة التطبيقات (Apps Grid) أو قسم الإضافات في الإعدادات، ثبّت أو أزل أي إضافة بضغطة واحدة عبر نافذة الحذف الرسمية، مع تحديث فوري لحالة التبويب دون إعادة تشغيل اللانشر.",
                    accentHex = "#34D399"
                )
            )
        )

        var curIdx = 0
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val tourHandler = android.os.Handler(android.os.Looper.getMainLooper())
        val activeRunnables = mutableListOf<Runnable>()
        val activeAnimators = mutableListOf<android.animation.Animator>()

        fun clearLiveEffects() {
            activeRunnables.forEach { tourHandler.removeCallbacks(it) }
            activeRunnables.clear()
            activeAnimators.forEach {
                try { it.cancel() } catch (_: Throwable) { }
            }
            activeAnimators.clear()
        }

        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(14), dp(22), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(252, (ar * 0.12f + 16).toInt().coerceAtMost(255), (ag * 0.12f + 24).toInt().coerceAtMost(255), (ab * 0.16f + 40).toInt().coerceAtMost(255)),
                    Color.argb(254, 7, 11, 20)
                )
            ).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(2), Color.argb(185, ar, ag, ab))
            }
        }

        // Top Header
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val titleStack = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }
        val dialogTitle = TextView(this).apply {
            text = "جولة مزايا Wael Launcher · الإصدار الافتتاحي v1.0.0"
            textSize = 17.5f
            typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
            setTextColor(accentColor)
        }
        val pageTitleTv = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(186, 202, 226))
        }
        titleStack.addView(dialogTitle)
        titleStack.addView(pageTitleTv)

        val pageCounterTv = TextView(this).apply {
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.argb(95, ar, ag, ab))
                setStroke(dp(1), Color.argb(140, ar, ag, ab))
            }
            setPadding(dp(12), dp(5), dp(12), dp(5))
        }
        headerRow.addView(titleStack)
        headerRow.addView(pageCounterTv)
        shell.addView(headerRow)

        // Glowing Divider
        shell.addView(View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.RIGHT_LEFT,
                intArrayOf(accentColor, Color.argb(70, 255, 255, 255), Color.TRANSPARENT)
            )
        }, LinearLayout.LayoutParams(MATCH, dp(1).coerceAtLeast(1)).apply { topMargin = dp(8); bottomMargin = dp(10) })

        // Main 2-Feature Container (2 spacious stacked rows per page)
        val featuresHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(MATCH, 0, 1f)
        }
        shell.addView(featuresHost)

        // Footer Navigation
        val footerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, dp(10), 0, 0)
        }

        fun styleBtn(btn: TextView, isAccent: Boolean) {
            btn.id = View.generateViewId()
            btn.isFocusable = true
            btn.isFocusableInTouchMode = true
            btn.isClickable = true
            btn.isSoundEffectsEnabled = false
            btn.gravity = Gravity.CENTER
            btn.textSize = 13.5f
            btn.typeface = Typeface.DEFAULT_BOLD
            btn.setPadding(dp(18), dp(8), dp(18), dp(8))
            fun applyBtn(f: Boolean) {
                btn.background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(
                        when {
                            f -> accentColor
                            isAccent -> Color.argb(145, ar, ag, ab)
                            else -> Color.argb(90, 30, 41, 59)
                        }
                    )
                    setStroke(dpF(1.2f), if (f) Color.WHITE else if (isAccent) accentColor else Color.argb(95, 255, 255, 255))
                }
                btn.setTextColor(if (f) Color.rgb(10, 14, 24) else Color.WHITE)
                val sc = if (f) 1.04f else 1f
                btn.animate().scaleX(sc).scaleY(sc).setDuration(80L).start()
            }
            applyBtn(false)
            btn.setOnFocusChangeListener { _, f -> applyBtn(f) }
        }

        val prevBtn = TextView(this).apply { text = "◀ السابق" }
        styleBtn(prevBtn, isAccent = false)

        val dotsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }

        val nextBtn = TextView(this).apply { text = "التالي ▶" }
        styleBtn(nextBtn, isAccent = true)

        val closeBtn = TextView(this).apply { text = "إغلاق ✕"; setOnClickListener { dialog.dismiss() } }
        styleBtn(closeBtn, isAccent = false)

        footerRow.addView(prevBtn, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginEnd = dp(8) })
        footerRow.addView(dotsRow)
        footerRow.addView(nextBtn, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8); marginEnd = dp(8) })
        footerRow.addView(closeBtn)
        shell.addView(footerRow)
        shell.addView(TextView(this).apply {
            text = "© جميع الحقوق محفوظة للمطور وائل — يُحظر النسخ أو إعادة التوزيع بدون إذن"
            textSize = 10.5f
            gravity = Gravity.CENTER
            setTextColor(Color.argb(155, 203, 213, 225))
            setPadding(0, dp(5), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(MATCH, WRAP))

        fun buildMiniPreview(featureId: Int, fColor: Int): View {
            val fr = Color.red(fColor); val fg = Color.green(fColor); val fb = Color.blue(fColor)
            val host = FrameLayout(this).apply {
                clipChildren = true
                clipToPadding = true
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(
                        Color.argb(180, (fr * 0.16f + 12).toInt(), (fg * 0.16f + 18).toInt(), (fb * 0.16f + 32).toInt()),
                        Color.argb(230, 6, 10, 18)
                    )
                ).apply {
                    cornerRadius = dp(14).toFloat()
                    setStroke(dpF(1.1f), Color.argb(125, fr, fg, fb))
                }
            }

            // Live badge at top-start
            val badgeRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(Color.parseColor("#4ADE80"))
                }
            }
            val dotPulse = android.animation.ObjectAnimator.ofFloat(dot, "alpha", 1f, 0.3f, 1f).apply {
                duration = 1600L
                repeatCount = android.animation.ValueAnimator.INFINITE
                start()
            }
            activeAnimators.add(dotPulse)
            badgeRow.addView(dot, LinearLayout.LayoutParams(dp(6), dp(6)))
            badgeRow.addView(TextView(this).apply {
                text = "معاينة حية"
                textSize = 9.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(186, 202, 226))
                setPadding(dp(5), 0, 0, 0)
            })
            host.addView(badgeRow, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.START))

            val body = FrameLayout(this)
            host.addView(body, FrameLayout.LayoutParams(MATCH, MATCH).apply { topMargin = dp(18) })

            fun chip(txt: String, active: Boolean, col: Int = fColor): TextView = TextView(this).apply {
                text = txt
                textSize = 8.8f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (active) Color.rgb(10, 14, 24) else Color.rgb(226, 232, 240))
                setPadding(dp(7), dp(3), dp(7), dp(3))
                background = GradientDrawable().apply {
                    cornerRadius = dp(7).toFloat()
                    setColor(if (active) col else Color.argb(95, 28, 38, 58))
                    setStroke(dp(1), if (active) Color.WHITE else Color.argb(65, 255, 255, 255))
                }
            }

            fun iconChip(resId: Int, active: Boolean, col: Int = fColor): ImageView = ImageView(this).apply {
                setImageResource(resId)
                setColorFilter(if (active) Color.rgb(10, 14, 24) else Color.rgb(226, 232, 240))
                setPadding(dp(7), dp(4), dp(7), dp(4))
                background = GradientDrawable().apply {
                    cornerRadius = dp(7).toFloat()
                    setColor(if (active) col else Color.argb(95, 28, 38, 58))
                    setStroke(dp(1), if (active) Color.WHITE else Color.argb(65, 255, 255, 255))
                }
            }

            when (featureId) {
                0 -> {
                    // 100% Native Speed metrics
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val grid = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                    listOf(
                        Triple("60 FPS", "سلاسة ثابتة", "#4ADE80"),
                        Triple("0 ms", "إقلاع فوري", "#FBBF24"),
                        Triple("< 65 MB", "ذاكرة خفيفة", "#38BDF8")
                    ).forEach { (big, sub, hx) ->
                        val c = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                            setPadding(dp(6), dp(6), dp(6), dp(6))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(10).toFloat()
                                setColor(Color.argb(120, 16, 26, 44))
                                setStroke(dp(1), Color.argb(100, Color.red(Color.parseColor(hx)), Color.green(Color.parseColor(hx)), Color.blue(Color.parseColor(hx))))
                            }
                        }
                        c.addView(TextView(this).apply { text = big; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor(hx)); gravity = Gravity.CENTER })
                        c.addView(TextView(this).apply { text = sub; textSize = 8.5f; setTextColor(Color.rgb(203, 213, 225)); gravity = Gravity.CENTER })
                        grid.addView(c, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(3); marginEnd = dp(3) })
                    }
                    col.addView(grid, LinearLayout.LayoutParams(MATCH, WRAP))
                    val barTrack = FrameLayout(this).apply {
                        background = GradientDrawable().apply { cornerRadius = dp(99).toFloat(); setColor(Color.argb(65, 255, 255, 255)) }
                    }
                    val barFill = View(this).apply {
                        background = GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, intArrayOf(Color.parseColor("#4ADE80"), fColor)).apply { cornerRadius = dp(99).toFloat() }
                    }
                    barTrack.addView(barFill, FrameLayout.LayoutParams(MATCH, MATCH))
                    col.addView(TextView(this).apply { text = "استجابة فورية بدون WebView • Native 100%"; textSize = 9.2f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor("#4ADE80")); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(3)) })
                    col.addView(barTrack, LinearLayout.LayoutParams(MATCH, dp(6)))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                1 -> {
                    // Adaptive Color Engine swatches (live cycling)
                    val swatches = listOf("#38BDF8", "#34D399", "#F59E0B", "#A78BFA", "#F472B6")
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
                    val swatchViews = swatches.map { hx ->
                        val v = View(this).apply {
                            background = GradientDrawable().apply {
                                cornerRadius = dp(99).toFloat()
                                setColor(Color.parseColor(hx))
                                setStroke(dp(1), Color.argb(120, 255, 255, 255))
                            }
                        }
                        row.addView(v, LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(4); marginEnd = dp(4) })
                        v
                    }
                    val cardMock = TextView(this).apply {
                        text = "معاينة التلوين التكيفي التلقائي للواجهة"
                        textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                        setTextColor(Color.WHITE)
                        setPadding(dp(10), dp(10), dp(10), dp(10))
                    }
                    var sIdx = 0
                    fun applySwatch(i: Int) {
                        val c = Color.parseColor(swatches[i])
                        swatchViews.forEachIndexed { idx, v ->
                            val sc = if (idx == i) 1.25f else 0.92f
                            v.animate().scaleX(sc).scaleY(sc).setDuration(220L).start()
                        }
                        cardMock.background = GradientDrawable(
                            GradientDrawable.Orientation.RIGHT_LEFT,
                            intArrayOf(Color.argb(150, Color.red(c), Color.green(c), Color.blue(c)), Color.argb(210, 14, 20, 34))
                        ).apply { cornerRadius = dp(10).toFloat(); setStroke(dpF(1.3f), c) }
                    }
                    applySwatch(0)
                    val r = object : Runnable {
                        override fun run() {
                            if (!dialog.isShowing) return
                            sIdx = (sIdx + 1) % swatches.size
                            applySwatch(sIdx)
                            tourHandler.postDelayed(this, 1300L)
                        }
                    }
                    activeRunnables.add(r)
                    tourHandler.postDelayed(r, 1300L)
                    col.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
                    col.addView(cardMock, LinearLayout.LayoutParams(MATCH, WRAP))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                2 -> {
                    // 15-tab smart card with live rotating tab highlight
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val tabsData = listOf(
                        "المواقيت" to "الفجر 04:32  •  الظهر 12:05  •  العصر 15:45",
                        "الطقس" to "أريحا 22°C مشمس  •  غداً 24°C صافي",
                        "المباريات" to "ريال مدريد 2 - 1  •  الترتيب: المركز 1",
                        "الأخبار" to "عاجل: أحدث العناوين المحلية والعالمية"
                    )
                    val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                    val pillViews = tabsData.mapIndexed { idx, pair ->
                        val pv = chip(pair.first, idx == 0, fColor)
                        tabRow.addView(pv, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(2); marginEnd = dp(2) })
                        pv
                    }
                    val cardLine = TextView(this).apply {
                        text = tabsData[0].second
                        textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                        setPadding(dp(10), dp(12), dp(10), dp(12))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(Color.argb(175, 16, 26, 44))
                            setStroke(dp(1), Color.argb(135, fr, fg, fb))
                        }
                    }
                    var tIdx = 0
                    val rot = object : Runnable {
                        override fun run() {
                            if (!dialog.isShowing) return
                            tIdx = (tIdx + 1) % tabsData.size
                            pillViews.forEachIndexed { idx, tv ->
                                val act = idx == tIdx
                                tv.setTextColor(if (act) Color.rgb(10, 14, 24) else Color.rgb(226, 232, 240))
                                tv.background = GradientDrawable().apply {
                                    cornerRadius = dp(7).toFloat()
                                    setColor(if (act) fColor else Color.argb(95, 28, 38, 58))
                                    setStroke(dp(1), if (act) Color.WHITE else Color.argb(65, 255, 255, 255))
                                }
                            }
                            cardLine.text = tabsData[tIdx].second
                            tourHandler.postDelayed(this, 1600L)
                        }
                    }
                    activeRunnables.add(rot)
                    tourHandler.postDelayed(rot, 1600L)
                    col.addView(tabRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6) })
                    col.addView(cardLine, LinearLayout.LayoutParams(MATCH, WRAP))
                    col.addView(TextView(this).apply { text = "+ 11 تبويباً إضافياً • تمدد وتقلص ناعم تلقائي"; textSize = 8.6f; setTextColor(Color.rgb(186, 202, 226)); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                3 -> {
                    // Photo Card with Disk Cache mockup
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val frameRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                    listOf(Triple(R.drawable.ic_sec_appearance, "#F59E0B", "صورة 1"), Triple(R.drawable.ic_sec_card, "#38BDF8", "صورة 2"), Triple(R.drawable.ic_sec_location, "#34D399", "صورة 3")).forEachIndexed { i, (resId, hx, lbl) ->
                        val c = Color.parseColor(hx)
                        val card = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                            setPadding(dp(8), dp(8), dp(8), dp(8))
                            background = GradientDrawable(
                                GradientDrawable.Orientation.TOP_BOTTOM,
                                intArrayOf(Color.argb(145, Color.red(c), Color.green(c), Color.blue(c)), Color.argb(215, 16, 22, 34))
                            ).apply { cornerRadius = dp(10).toFloat(); setStroke(dp(if (i == 1) 2 else 1), if (i == 1) Color.WHITE else c) }
                        }
                        card.addView(ImageView(this).apply {
                            setImageResource(resId)
                            setColorFilter(c)
                            layoutParams = LinearLayout.LayoutParams(dp(if (i == 1) 20 else 16), dp(if (i == 1) 20 else 16))
                        })
                        card.addView(TextView(this).apply { text = lbl; textSize = 8.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, dp(2), 0, 0) })
                        frameRow.addView(card, LinearLayout.LayoutParams(0, WRAP, if (i == 1) 1.2f else 0.9f).apply { marginStart = dp(3); marginEnd = dp(3) })
                    }
                    col.addView(frameRow, LinearLayout.LayoutParams(MATCH, WRAP))
                    col.addView(TextView(this).apply {
                        text = "Disk Cache دائم • تعمل بدون إنترنت"
                        textSize = 9.2f; typeface = Typeface.DEFAULT_BOLD; setTextColor(fColor); gravity = Gravity.CENTER
                        setPadding(dp(8), dp(4), dp(8), dp(4))
                        background = GradientDrawable().apply { cornerRadius = dp(99).toFloat(); setColor(Color.argb(85, fr, fg, fb)) }
                    }, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(6) })
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                4 -> {
                    // Live Artistic Clock (10 styles)
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val cal = java.util.Calendar.getInstance()
                    val tStr = String.format(java.util.Locale.US, "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                    val clk = TextView(this).apply {
                        text = tStr; textSize = 32f; includeFontPadding = false; gravity = Gravity.CENTER
                        typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
                        setTextColor(Color.WHITE)
                    }
                    val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                    listOf("أميري", "رقعة", "كوفي", "ديواني", "عقارب").forEachIndexed { idx, s ->
                        styleRow.addView(chip(s, idx == 0, fColor), LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(2); marginEnd = dp(2) })
                    }
                    col.addView(clk)
                    col.addView(styleRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4) })
                    col.addView(TextView(this).apply { text = "10 أنماط خطية وعقارب + تدرج رباعي الاتجاه"; textSize = 8.6f; setTextColor(Color.rgb(186, 202, 226)); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                5 -> {
                    // Ramadan & Events Countdown
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val ram = TextView(this).apply {
                        text = "باقٍ على رمضان المبارك · عدّاد يومي تلقائي"
                        textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor("#FBBF24")); gravity = Gravity.CENTER
                        setPadding(dp(10), dp(7), dp(10), dp(7))
                        background = GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, intArrayOf(Color.argb(150, 62, 42, 12), Color.argb(190, 16, 22, 34))).apply {
                            cornerRadius = dp(10).toFloat(); setStroke(dp(1), Color.parseColor("#FBBF24"))
                        }
                    }
                    val prayer = TextView(this).apply {
                        text = "الصلاة القادمة: العصر • تبقّى وقت محسوب تلقائياً"
                        textSize = 9.3f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                        setPadding(dp(8), dp(6), dp(8), dp(6))
                        background = GradientDrawable().apply { cornerRadius = dp(8).toFloat(); setColor(Color.argb(120, 22, 32, 52)); setStroke(dp(1), Color.argb(85, 255, 255, 255)) }
                    }
                    col.addView(ram, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(5) })
                    col.addView(prayer, LinearLayout.LayoutParams(MATCH, WRAP))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                6 -> {
                    // Dark Glass 3-slot Info Bar
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val bar = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(dp(8), dp(10), dp(8), dp(10))
                        background = GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            intArrayOf(Color.argb(230, 8, 12, 20), Color.argb(210, 20, 28, 42))
                        ).apply { cornerRadius = dp(12).toFloat(); setStroke(dp(1), Color.argb(110, 255, 255, 255)) }
                    }
                    listOf("أريحا 22°C", "الفجر 04:35", "مدريد 2 - 1").forEachIndexed { idx, txt ->
                        bar.addView(TextView(this).apply {
                            text = txt; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                        }, LinearLayout.LayoutParams(0, WRAP, 1f))
                        if (idx < 2) bar.addView(View(this).apply { background = ColorDrawable(Color.argb(95, 255, 255, 255)) }, LinearLayout.LayoutParams(dp(1), dp(18)))
                    }
                    col.addView(bar, LinearLayout.LayoutParams(MATCH, WRAP))
                    col.addView(TextView(this).apply { text = "افتراضياً: تدرج زجاجي أسود داكن (85% / 82%)"; textSize = 8.6f; setTextColor(fColor); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                7 -> {
                    // Opaque Live Marquee Ticker
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val ticker = TextView(this).apply {
                        val raw = "[محلي] مشاريع جديدة  •  [رياضة] ريال مدريد يتصدر  •  USD ▲ 3.65  EUR ▼ 3.92  •  [عاجل] أسعار الذهب والعملات لحظة بلحظة"
                        val ssb = android.text.SpannableStringBuilder(raw)
                        var b = raw.indexOf("[")
                        while (b >= 0) {
                            val e = raw.indexOf("]", b)
                            if (e > b) ssb.setSpan(android.text.style.ForegroundColorSpan(fColor), b, e + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            b = raw.indexOf("[", b + 1)
                        }
                        val u = raw.indexOf("▲")
                        if (u >= 0) ssb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#4ADE80")), u, (u + 6).coerceAtMost(raw.length), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        val d = raw.indexOf("▼")
                        if (d >= 0) ssb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#FF5252")), d, (d + 6).coerceAtMost(raw.length), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        text = ssb; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                        isSingleLine = true; ellipsize = TextUtils.TruncateAt.MARQUEE; marqueeRepeatLimit = -1; isSelected = true
                        setPadding(dp(10), dp(10), dp(10), dp(10))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(Color.rgb(6, 10, 16))
                            setStroke(dp(1), Color.argb(120, fr, fg, fb))
                        }
                    }
                    col.addView(ticker, LinearLayout.LayoutParams(MATCH, WRAP))
                    col.addView(TextView(this).apply { text = "افتراضياً: معتَم 100% بدون شفافية لقراءة مريحة"; textSize = 8.6f; setTextColor(Color.parseColor("#4ADE80")); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                8 -> {
                    // Adhkar Capsule
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val capsule = TextView(this).apply {
                        text = "﴿ سُبْحَانَ اللَّهِ وَبِحَمْدِهِ · سُبْحَانَ اللَّهِ الْعَظِيمِ ﴾"
                        textSize = 12f; typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
                        setTextColor(Color.WHITE); gravity = Gravity.CENTER
                        setPadding(dp(14), dp(9), dp(14), dp(9))
                        background = GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, intArrayOf(Color.argb(150, fr, fg, fb), Color.argb(190, 16, 24, 40))).apply {
                            cornerRadius = dp(999).toFloat(); setStroke(dpF(1.3f), fColor)
                        }
                    }
                    val pulse = android.animation.ObjectAnimator.ofFloat(capsule, "alpha", 1f, 0.82f, 1f).apply {
                        duration = 2600L; repeatCount = android.animation.ValueAnimator.INFINITE; start()
                    }
                    activeAnimators.add(pulse)
                    col.addView(capsule, LinearLayout.LayoutParams(WRAP, WRAP))
                    col.addView(TextView(this).apply { text = "منفصلة كلياً عن الساعة • لا تنضغط أبداً"; textSize = 8.6f; setTextColor(Color.rgb(186, 202, 226)); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                9 -> {
                    // Top Bar & Full Remote Control
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val pills = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                    listOf(
                        R.drawable.ic_sec_location to false,
                        R.drawable.ic_sec_dock to true,
                        R.drawable.ic_pill_radio to false,
                        R.drawable.ic_pill_quran to false,
                        R.drawable.ic_sec_setup to false,
                        R.drawable.ic_pill_device to false
                    ).forEach { (icRes, act) ->
                        pills.addView(iconChip(icRes, act, fColor), LinearLayout.LayoutParams(dp(26), dp(22)).apply { marginStart = dp(3); marginEnd = dp(3) })
                    }
                    val dpad = TextView(this).apply {
                        text = "▲  ▼  ◄  ►  [OK]  •  تحكم فوري بالريموت"
                        textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(fColor); gravity = Gravity.CENTER
                        setPadding(dp(10), dp(5), dp(10), dp(5))
                        background = GradientDrawable().apply { cornerRadius = dp(99).toFloat(); setColor(Color.argb(90, 22, 32, 52)); setStroke(dp(1), Color.argb(120, fr, fg, fb)) }
                    }
                    col.addView(pills, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
                    col.addView(dpad, LinearLayout.LayoutParams(WRAP, WRAP))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                10 -> {
                    // OLED Screensaver with real live gentle drift animation
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val oledCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                        setPadding(dp(14), dp(8), dp(14), dp(8))
                        background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(Color.rgb(3, 5, 9)); setStroke(dp(1), Color.argb(140, 74, 222, 128)) }
                    }
                    oledCard.addView(TextView(this).apply { text = "03:45"; textSize = 18f; typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true); setTextColor(Color.rgb(220, 252, 231)); gravity = Gravity.CENTER })
                    oledCard.addView(TextView(this).apply { text = "Anti-Burn-In Drift نشط"; textSize = 8.6f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor("#4ADE80")); gravity = Gravity.CENTER })
                    val drift = android.animation.ObjectAnimator.ofFloat(oledCard, "translationX", -dp(12).toFloat(), dp(12).toFloat()).apply {
                        duration = 3200L; repeatMode = android.animation.ValueAnimator.REVERSE; repeatCount = android.animation.ValueAnimator.INFINITE; start()
                    }
                    activeAnimators.add(drift)
                    col.addView(oledCard, LinearLayout.LayoutParams(WRAP, WRAP))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                11 -> {
                    // Detail Windows & Expandable Modals
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val win = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(10), dp(7), dp(10), dp(7))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(11).toFloat()
                            setColor(Color.argb(225, 16, 22, 36))
                            setStroke(dpF(1.3f), fColor)
                        }
                    }
                    val hdr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                    hdr.addView(TextView(this).apply { text = "نافذة التفاصيل الموسّعة"; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(fColor) }, LinearLayout.LayoutParams(0, WRAP, 1f))
                    hdr.addView(TextView(this).apply { text = "✕"; textSize = 9.5f; setTextColor(Color.rgb(203, 213, 225)) })
                    win.addView(hdr)
                    win.addView(TextView(this).apply { text = "عرض موسّع للتبويبات • تقليب تلقائي • خط واضح للتلفاز"; textSize = 8.8f; setTextColor(Color.rgb(226, 232, 240)); setPadding(0, dp(4), 0, dp(2)) })
                    win.addView(TextView(this).apply { text = "إمساكية  •  الطقس  •  الأخبار  •  المباريات  •  الملاحظات"; textSize = 8.4f; setTextColor(Color.rgb(148, 163, 184)) })
                    col.addView(win, LinearLayout.LayoutParams(MATCH, WRAP))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                12 -> {
                    // Comprehensive Islamic Library
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                    listOf(
                        Triple(R.drawable.ic_pill_quran, "القرآن الكريم", "الميسر + الجلالين"),
                        Triple(R.drawable.ic_sec_radio_worship, "الأذكار", "الصباح والمساء"),
                        Triple(R.drawable.ic_sec_detail, "الحديث", "البخاري ومسلم")
                    ).forEach { (resId, t, s) ->
                        val c = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                            setPadding(dp(6), dp(8), dp(6), dp(8))
                            background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(Color.argb(145, 22, 32, 50)); setStroke(dp(1), Color.argb(120, fr, fg, fb)) }
                        }
                        c.addView(ImageView(this).apply {
                            setImageResource(resId)
                            setColorFilter(fColor)
                            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
                        })
                        c.addView(TextView(this).apply { text = t; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, dp(2), 0, 0) })
                        c.addView(TextView(this).apply { text = s; textSize = 7.8f; setTextColor(fColor); gravity = Gravity.CENTER })
                        row.addView(c, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(2); marginEnd = dp(2) })
                    }
                    col.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                14 -> {
                    // Kids Corner Live Mini Preview: Split Story Scene + Safe Videos + Quran Teacher
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val split = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
                        gravity = Gravity.CENTER
                    }
                    val txtCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                        setPadding(dp(7), dp(8), dp(7), dp(8))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(Color.argb(185, 24, 34, 62))
                            setStroke(dp(1), fColor)
                        }
                        addView(TextView(context).apply {
                            text = "📖 قصة مصوّرة\nوَكَانَ القَمَرُ\nمُنِيرًا فِي السَّمَاءِ"
                            textSize = 8.4f; typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.WHITE); gravity = Gravity.CENTER
                        })
                    }
                    val sceneCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                        setPadding(dp(7), dp(8), dp(7), dp(8))
                        background = GradientDrawable(
                            GradientDrawable.Orientation.TL_BR,
                            intArrayOf(Color.parseColor("#3B1D5A"), Color.parseColor("#0F3D5E"))
                        ).apply {
                            cornerRadius = dp(10).toFloat()
                            setStroke(dp(1), Color.parseColor("#38BDF8"))
                        }
                        addView(TextView(context).apply {
                            text = "🌙✨\nمشهد القصة"
                            textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.parseColor("#FDE047")); gravity = Gravity.CENTER
                        })
                    }
                    split.addView(txtCard, LinearLayout.LayoutParams(0, dp(68), 1f).apply { marginEnd = dp(4) })
                    split.addView(sceneCard, LinearLayout.LayoutParams(0, dp(68), 1f))
                    col.addView(split, LinearLayout.LayoutParams(MATCH, WRAP))

                    val chips = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(0, dp(6), 0, 0)
                    }
                    listOf("🎬 فيديو آمن", "🕌 جزء عمّ وتبارك", "🔊 TTS").forEach { lbl ->
                        chips.addView(TextView(this).apply {
                            text = lbl; textSize = 7.6f; typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.WHITE)
                            setPadding(dp(6), dp(3), dp(6), dp(3))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(999).toFloat()
                                setColor(Color.argb(130, fr, fg, fb))
                            }
                        }, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(2); marginEnd = dp(2) })
                    }
                    col.addView(chips)
                    val pulse = android.animation.ObjectAnimator.ofFloat(sceneCard, "alpha", 0.72f, 1.0f).apply {
                        duration = 950L
                        repeatMode = android.animation.ValueAnimator.REVERSE
                        repeatCount = android.animation.ValueAnimator.INFINITE
                        start()
                    }
                    activeAnimators.add(pulse)
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                15 -> {
                    // Kids Learning + Mini-Games + Stars + Parental Gate Live Mini Preview
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val tiles = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL
                    }
                    listOf(
                        Triple("أ • ب • ت", "الحروف", "#0891B2"),
                        Triple("١ • ٢ • ٣", "الأرقام", "#059669"),
                        Triple("🧠 +200", "الألعاب", "#7C3AED")
                    ).forEachIndexed { idx, (big, sub, hex) ->
                        val t = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                            setPadding(dp(5), dp(7), dp(5), dp(7))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(10).toFloat()
                                setColor(Color.parseColor(hex))
                                setStroke(dp(1), Color.WHITE)
                            }
                            addView(TextView(context).apply { text = big; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
                            addView(TextView(context).apply { text = sub; textSize = 7.6f; setTextColor(Color.parseColor("#FEF08A")); gravity = Gravity.CENTER })
                        }
                        tiles.addView(t, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(2); marginEnd = dp(2) })
                        if (idx == 0) {
                            val bAnim = android.animation.ObjectAnimator.ofFloat(t, "scaleX", 1f, 1.07f).apply {
                                duration = 700L; repeatMode = android.animation.ValueAnimator.REVERSE; repeatCount = android.animation.ValueAnimator.INFINITE; start()
                            }
                            activeAnimators.add(bAnim)
                        }
                    }
                    col.addView(tiles, LinearLayout.LayoutParams(MATCH, WRAP))
                    col.addView(TextView(this).apply {
                        text = "⭐ نجوم ومكافآت  •  🔒 قفل أبوي  •  ⏳ مؤقت راحة"
                        textSize = 7.9f; typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#FDE047"))
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(5), dp(8), dp(5))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(Color.argb(180, 15, 23, 42))
                            setStroke(dp(1), fColor)
                        }
                    }, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(8) })
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }

                else -> {
                    // Live Radio (1286 stations) with animated equalizer bars
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                    val radio = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, intArrayOf(Color.argb(140, fr, fg, fb), Color.argb(200, 14, 22, 36))).apply {
                            cornerRadius = dp(11).toFloat(); setStroke(dp(1), fColor)
                        }
                    }
                    radio.addView(TextView(this).apply {
                        text = "إذاعة القرآن الكريم • بث حي\n1286 محطة عربية وعالمية"
                        textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                    }, LinearLayout.LayoutParams(0, WRAP, 1f))
                    val eqRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM }
                    val heights = listOf(10, 20, 14, 24, 12)
                    heights.forEachIndexed { idx, h ->
                        val bar = View(this).apply {
                            background = GradientDrawable().apply { cornerRadius = dp(2).toFloat(); setColor(Color.parseColor("#4ADE80")) }
                        }
                        val anim = android.animation.ObjectAnimator.ofFloat(bar, "scaleY", 0.35f, 1.0f, 0.5f).apply {
                            duration = (550L + idx * 110L)
                            repeatMode = android.animation.ValueAnimator.REVERSE
                            repeatCount = android.animation.ValueAnimator.INFINITE
                            start()
                        }
                        activeAnimators.add(anim)
                        bar.pivotY = dp(h).toFloat()
                        eqRow.addView(bar, LinearLayout.LayoutParams(dp(4), dp(h)).apply { marginStart = dp(3) })
                    }
                    radio.addView(eqRow)
                    col.addView(radio, LinearLayout.LayoutParams(MATCH, WRAP))
                    body.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
                }
            }
            return host
        }

        fun buildFeatureCard(feat: TourFeature): LinearLayout {
            val fColor = Color.parseColor(feat.accentHex)
            val fr = Color.red(fColor); val fg = Color.green(fColor); val fb = Color.blue(fColor)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable(
                    GradientDrawable.Orientation.RIGHT_LEFT,
                    intArrayOf(
                        Color.argb(155, (fr * 0.14f + 18).toInt(), (fg * 0.14f + 26).toInt(), (fb * 0.14f + 44).toInt()),
                        Color.argb(195, 10, 16, 28)
                    )
                ).apply {
                    cornerRadius = dp(18).toFloat()
                    setStroke(dpF(1.2f), Color.argb(130, fr, fg, fb))
                }
            }

            // Right Side (54%): Icon + Badge + Title + Description
            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(0, 0, dp(4), 0)
            }
            val topMeta = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            topMeta.addView(ImageView(this).apply {
                setImageResource(feat.iconRes)
                setColorFilter(fColor)
                layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                    marginEnd = dp(8)
                }
            })
            topMeta.addView(TextView(this).apply {
                text = feat.badge
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(fColor)
                setPadding(dp(9), dp(3), dp(9), dp(3))
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(Color.argb(48, fr, fg, fb))
                    setStroke(dp(1), Color.argb(120, fr, fg, fb))
                }
            })
            textCol.addView(topMeta)

            textCol.addView(TextView(this).apply {
                text = feat.title
                textSize = 19.5f
                typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
                setTextColor(Color.WHITE)
                setPadding(0, dp(4), 0, dp(3))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            textCol.addView(TextView(this).apply {
                text = feat.description
                textSize = 12.6f
                setTextColor(Color.rgb(218, 228, 242))
                setLineSpacing(dp(2).toFloat(), 1.12f)
                maxLines = 4
                ellipsize = TextUtils.TruncateAt.END
            })

            card.addView(textCol, LinearLayout.LayoutParams(0, MATCH, 0.54f).apply { marginEnd = dp(14) })
            card.addView(buildMiniPreview(feat.id, fColor), LinearLayout.LayoutParams(0, MATCH, 0.46f))
            return card
        }

        fun renderPage(idx: Int) {
            clearLiveEffects()
            curIdx = idx.coerceIn(0, pages.size - 1)
            val p = pages[curIdx]
            pageCounterTv.text = "الصفحة ${curIdx + 1} من ${pages.size}"
            pageTitleTv.text = "${p.pageTitle}  •  ميزتان في كل صفحة (18 ميزة كاملة)"

            featuresHost.removeAllViews()
            featuresHost.addView(buildFeatureCard(p.first), LinearLayout.LayoutParams(MATCH, 0, 1f).apply { bottomMargin = dp(10) })
            featuresHost.addView(buildFeatureCard(p.second), LinearLayout.LayoutParams(MATCH, 0, 1f))

            dotsRow.removeAllViews()
            for (i in pages.indices) {
                val active = i == curIdx
                val dot = View(this).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(6).toFloat()
                        setColor(if (active) accentColor else Color.argb(85, 255, 255, 255))
                    }
                    setOnClickListener { renderPage(i) }
                }
                val dotW = if (active) dp(24) else dp(8)
                dotsRow.addView(dot, LinearLayout.LayoutParams(dotW, dp(7)).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                })
            }

            prevBtn.visibility = if (curIdx > 0) View.VISIBLE else View.INVISIBLE
            nextBtn.text = if (curIdx == pages.size - 1) "✓ إنهاء الجولة" else "التالي ▶"
        }

        prevBtn.setOnClickListener { if (curIdx > 0) renderPage(curIdx - 1) }
        nextBtn.setOnClickListener {
            if (curIdx < pages.size - 1) renderPage(curIdx + 1) else dialog.dismiss()
        }
        // RTL footer focus chain
        prevBtn.nextFocusLeftId = nextBtn.id
        nextBtn.nextFocusRightId = prevBtn.id
        nextBtn.nextFocusLeftId = closeBtn.id
        closeBtn.nextFocusRightId = nextBtn.id

        dialog.setOnDismissListener { clearLiveEffects() }
        dialog.setContentView(shell)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.80f)
            val dm = resources.displayMetrics
            val w = (dm.widthPixels * 0.92f).toInt().coerceAtLeast(dp(760))
            val h = (dm.heightPixels * 0.88f).toInt().coerceAtLeast(dp(460))
            setLayout(w, h)
        }
        renderPage(0)
        dialog.show()
        nextBtn.post { nextBtn.requestFocus() }
    }

    private inner class CountryAdapter(initial: List<Country>) :
        ArrayAdapter<Country>(this@OnboardingActivity, 0, initial) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val tv = convertView as? TextView ?: TextView(this@OnboardingActivity).apply {
                textSize = 14f
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setPadding(dp(14), 0, dp(14), 0)
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44))
                isSoundEffectsEnabled = false
            }
            val c = getItem(position) ?: return tv.apply { text = "" }
            val selected = c.code == loc.countryCode
            tv.text = (if (selected) "✓  " else "     ") + c.name
            tv.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tv.setTextColor(if (selected) accentColor else Color.rgb(226, 232, 240))
            return tv
        }
    }

    private inner class CityAdapter(initial: List<City>) :
        ArrayAdapter<City>(this@OnboardingActivity, 0, initial) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val tv = convertView as? TextView ?: TextView(this@OnboardingActivity).apply {
                textSize = 14f
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setPadding(dp(14), 0, dp(14), 0)
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44))
                isSoundEffectsEnabled = false
            }
            val c = getItem(position) ?: return tv.apply { text = "" }
            val selected = c.id == loc.cityId
            tv.text = (if (selected) "✓  " else "     ") + c.name
            tv.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tv.setTextColor(if (selected) accentColor else Color.rgb(226, 232, 240))
            return tv
        }
    }

    private fun styledListView(): ListView = ListView(this).apply {
        id = View.generateViewId()
        divider = null
        dividerHeight = 2
        setBackgroundColor(Color.TRANSPARENT)
        cacheColorHint = Color.TRANSPARENT
        isSoundEffectsEnabled = false
        isFocusable = true
        isFocusableInTouchMode = true
        setSelector(GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(175, 30, 70, 112))
            setStroke(dp(2), accentColor)
        })
        setDrawSelectorOnTop(true)
        setPadding(0, dp(4), 0, dp(4))
        clipToPadding = false
    }

    // Step 1: Location (dropdowns instead of long lists)
    private fun buildLocationStep() {
        if (!dataReady || countries.isEmpty()) { showLoading(); return }
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        val countryLabel = TextView(this).apply { text = "الدولة"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(148, 163, 184)); setPadding(dp(4), 0, dp(4), dp(6)) }
        val cityLabel = TextView(this).apply { text = "المدينة"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(148, 163, 184)); setPadding(dp(4), dp(8), dp(4), dp(6)) }

        fun dropdownButton(initialText: String): TextView = TextView(this).apply {
            text = initialText
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(226, 232, 240))
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(175, 28, 39, 60))
                setStroke(dp(1), Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            attachDropdownFocus(this)
        }

        val countryBtn = dropdownButton(countries.firstOrNull { it.code == loc.countryCode }?.name ?: "اختر الدولة")
        val cityBtn = dropdownButton(loc.cityName.ifBlank { "اختر المدينة" })

        wrap.addView(countryLabel, LinearLayout.LayoutParams(MATCH, WRAP))
        wrap.addView(countryBtn, LinearLayout.LayoutParams(MATCH, WRAP))
        wrap.addView(cityLabel, LinearLayout.LayoutParams(MATCH, WRAP))
        wrap.addView(cityBtn, LinearLayout.LayoutParams(MATCH, WRAP))

        val status = TextView(this).apply { textSize = 13f; setTextColor(accentColor); setPadding(dp(4), dp(8), dp(4), 0) }
        wrap.addView(status, LinearLayout.LayoutParams(MATCH, WRAP))
        bodyPanel.addView(wrap, FrameLayout.LayoutParams(MATCH, MATCH))

        fun updateStatus() { status.text = "الموقع الحالي: ${loc.cityName} · ${loc.countryName}" }
        fun citiesFor(code: String): List<City> = (citiesByCountry[code] ?: emptyList()).toList()

        var displayedCities = citiesFor(loc.countryCode)
        updateStatus()
        firstFocusTarget = countryBtn

        countryBtn.setOnClickListener {
            val names = countries.map { (if (it.code == loc.countryCode) "✓  " else "     ") + it.name }
            AlertDialog.Builder(this)
                .setTitle("اختر الدولة")
                .setSingleChoiceItems(names.toTypedArray(), countries.indexOfFirst { it.code == loc.countryCode }.coerceAtLeast(0)) { dialog, which ->
                    val country = countries.getOrNull(which) ?: return@setSingleChoiceItems
                    val list = citiesFor(country.code)
                    displayedCities = list
                    val keep = list.firstOrNull { it.id == loc.cityId && country.code == loc.countryCode } ?: list.firstOrNull()
                    val prevCc = loc.countryCode
                    loc = if (keep != null) {
                        val cityTz = if (keep.timeZone.isNotBlank()) keep.timeZone else country.timeZone
                        LocData(country.code, country.name, keep.id, keep.name, keep.lat, keep.lon, cityTz, country.method, country.gl, country.ceid)
                    } else loc.copy(countryCode = country.code, countryName = country.name)
                    countryBtn.text = country.name
                    cityBtn.text = loc.cityName.ifBlank { "اختر المدينة" }
                    updateStatus(); persistAll(false)
                    if (!prevCc.equals(country.code, ignoreCase = true)) {
                        SettingsStore.syncLocalCurrenciesForCountry(this, country.code, seedCommoditiesIfReset = false, broadcast = true)
                    }
                    dialog.dismiss()
                    cityBtn.requestFocus()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        cityBtn.setOnClickListener {
            val names = displayedCities.map { (if (it.id == loc.cityId) "✓  " else "     ") + it.name }
            val sel = displayedCities.indexOfFirst { it.id == loc.cityId }.coerceAtLeast(0)
            AlertDialog.Builder(this)
                .setTitle("اختر المدينة (${displayedCities.size})")
                .setSingleChoiceItems(names.toTypedArray(), sel) { dialog, which ->
                    val city = displayedCities.getOrNull(which) ?: return@setSingleChoiceItems
                    val country = countries.firstOrNull { it.code == loc.countryCode }
                    val cityTz = if (city.timeZone.isNotBlank()) city.timeZone else (country?.timeZone ?: loc.timeZone)
                    loc = loc.copy(
                        cityId = city.id, cityName = city.name, lat = city.lat, lon = city.lon, timeZone = cityTz,
                        countryName = country?.name ?: loc.countryName, method = country?.method ?: loc.method,
                        gl = country?.gl ?: loc.gl, ceid = country?.ceid ?: loc.ceid
                    )
                    cityBtn.text = city.name
                    updateStatus(); persistAll(false)
                    dialog.dismiss()
                    root.post { primaryButton?.requestFocus() }
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }
    }

    // Step 2: Team (single selection -> auto-advance focus to primaryButton)
    private fun buildTeamStep() {
        if (!dataReady || (localTeamsByCountry.isEmpty() && internationalClubs.isEmpty())) { showLoading(); return }
        val teams = teamsForCurrentCountry()
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        wrap.addView(buildSectionTitle("اختر فريقك المفضل", 0), LinearLayout.LayoutParams(MATCH, WRAP))
        val teamBtn = TextView(this).apply {
            text = favoriteTeam.ifBlank { "اختر فريقاً" }
            textSize = 14f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(226, 232, 240))
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(175, 28, 39, 60))
                setStroke(dp(1), Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            attachDropdownFocus(this)
        }
        wrap.addView(teamBtn, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6) })
        bodyPanel.addView(wrap, FrameLayout.LayoutParams(MATCH, MATCH))
        firstFocusTarget = teamBtn
        teamBtn.setOnClickListener {
            val names = teams.map { (if (it == favoriteTeam) "✓  " else "     ") + it }
            AlertDialog.Builder(this)
                .setTitle("اختر فريقك المفضل")
                .setSingleChoiceItems(names.toTypedArray(), teams.indexOf(favoriteTeam).coerceAtLeast(0)) { dialog, which ->
                    favoriteTeam = teams.getOrNull(which) ?: favoriteTeam
                    teamBtn.text = favoriteTeam
                    pendingFocusTag = null
                    persistAll(false)
                    dialog.dismiss()
                    root.post { primaryButton?.requestFocus() }
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }
    }

    private fun sourceLabel(id: String, name: String): String =
        if (id == "city_local") "أخبار ${loc.cityName}" else name

    // Step 3: News sources (multi-select via dropdown dialog)
    private fun buildSourcesStep() {
        if (!dataReady || newsCatalog.isEmpty()) { showLoading(); return }
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val groupTitles = mapOf(
            "worldNews" to "مصادر الأخبار العالمية",
            "localNews" to "مصادر الأخبار المحلية (${loc.cityName})",
            "techNews" to "مصادر الأخبار التقنية"
        )
        for (g in SOURCE_GROUPS) {
            val cat = newsCatalog[g] ?: continue
            val active = selectedSources.getOrPut(g) { cat.map { it.first }.toMutableList() }
            val title = TextView(this).apply { text = groupTitles[g] ?: g; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(accentColor); setPadding(dp(4), dp(8), dp(4), dp(6)) }
            wrap.addView(title, LinearLayout.LayoutParams(MATCH, WRAP))
            val btn = TextView(this).apply {
                text = "${active.size} من ${cat.size} مصادر محددة"
                textSize = 14f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(226, 232, 240))
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(Color.argb(175, 28, 39, 60))
                    setStroke(dp(1), Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                }
                setPadding(dp(14), dp(12), dp(14), dp(12))
                isFocusable = true; isFocusableInTouchMode = true; isClickable = true
                attachDropdownFocus(this)
            }
            wrap.addView(btn, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6) })
            btn.setOnClickListener {
                val ids = cat.map { it.first }
                val names = cat.map { it.second }
                val checked = BooleanArray(ids.size) { i -> active.contains(ids[i]) }
                AlertDialog.Builder(this)
                    .setTitle(groupTitles[g] ?: g)
                    .setMultiChoiceItems(names.toTypedArray(), checked) { _, idx, isChecked ->
                        val id = ids[idx]
                        if (isChecked) {
                            if (!active.contains(id)) active.add(id)
                        } else {
                            if (active.size <= 1) {
                                Toast.makeText(this, "يجب إبقاء مصدر واحد على الأقل", Toast.LENGTH_SHORT).show()
                                checked[idx] = true
                            } else active.remove(id)
                        }
                    }
                    .setPositiveButton("تم") { dialog, _ ->
                        selectedSources[g] = active
                        btn.text = "${active.size} من ${cat.size} مصادر محددة"
                        persistAll(false)
                        dialog.dismiss()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }
        bodyPanel.addView(wrap, FrameLayout.LayoutParams(MATCH, MATCH))
        firstFocusTarget = wrap.getChildAt(1) as? View
    }

    // Step 4: Home Screen Elements Visibility (NEW)
    private fun buildHomeElementsStep() {
        val (sv, content) = scrollBody()
        content.addView(buildSectionTitle("التحكم في عناصر الشاشة الرئيسية", 0))
        val items = listOf(
            IconOption("", "بطاقة المعلومات الرئيسية", "المواقيت والطقس والأخبار والرياضة", showMainCard, "he:card", iconRes = R.drawable.ic_sec_card),
            IconOption("", "شريط التطبيقات المفضلة (Dock)", "الوصول السريع لتطبيقات التلفاز", showAppDock, "he:dock", iconRes = R.drawable.ic_sec_dock),
            IconOption("", "شريط المعلومات السفلي المختصر", "الصلاة القادمة والمباراة والمناسبة", showCompactBar, "he:compact", iconRes = R.drawable.ic_sec_infobar),
            IconOption("", "الشريط الإخباري والاقتصادي المتحرك", "الأسعار وأبرز العناوين أسفل الشاشة", showTickerBar, "he:ticker", iconRes = R.drawable.ic_sec_ticker),
            IconOption("", "كبسولة الطقس العلوية", "درجة الحرارة والمدينة في الزاوية", showTopWeather, "he:weather", iconRes = R.drawable.ic_sec_location),
            IconOption("", "شارة حالة الشبكة", "أيقونة الواي فاي في الشريط العلوي", showWifiBadge, "he:wifi", iconRes = R.drawable.ic_pill_device)
        )
        addChoiceGrid(content, items, 2) { idx ->
            when (idx) {
                0 -> showMainCard = !showMainCard
                1 -> showAppDock = !showAppDock
                2 -> showCompactBar = !showCompactBar
                3 -> showTickerBar = !showTickerBar
                4 -> showTopWeather = !showTopWeather
                5 -> showWifiBadge = !showWifiBadge
            }
            pendingFocusTag = items[idx].tag
            persistAll(false)
            renderStep()
        }
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    // Step 5: Home Clock Design & Date Format (NEW, synced with Settings)
    private fun buildHomeClockStep() {
        val (sv, content) = scrollBody()
        content.addView(buildSectionTitle("شكل الساعة في الشاشة الرئيسية", 0))
        val clockOptions = listOf(
            Triple("classic", R.drawable.ic_sec_fonts, "كلاسيكية أنيقة") to "خط واضح وأنيق يناسب التلفاز",
            Triple("digital", R.drawable.ic_sec_fonts, "رقمية LED") to "إطار رقمي بوضوح عالٍ",
            Triple("glass", R.drawable.ic_sec_fonts, "زجاجية شفافة") to "خلفية زجاجية متناغمة",
            Triple("ruqaa", R.drawable.ic_sec_fonts, "خط الرقعة المزخرف") to "أرقام عربية بخط الرقعة الأصيل",
            Triple("kufi", R.drawable.ic_sec_fonts, "كوفي ريم الحديث") to "أرقام عربية بخط كوفي عصري",
            Triple("amiri", R.drawable.ic_sec_fonts, "أميري نسخي فاخر") to "أرقام عربية بخط الأميري الأنيق",
            Triple("diwani", R.drawable.ic_sec_fonts, "ثلث / ديواني مزخرف") to "أرقام عربية بخط ديواني فخم"
        )
        addChoiceGrid(content, clockOptions.map { (k, sub) ->
            IconOption("", k.third, sub, clockStyle == k.first, "hc:${k.first}", iconRes = k.second)
        }, 2) { idx ->
            clockStyle = clockOptions[idx].first.first
            pendingFocusTag = "hc:${clockStyle}"
            persistAll(false)
            renderStep()
        }
        addChoiceGrid(content, listOf(
            IconOption("", "تلوين الساعة باللون التكيفي للخلفية", "يعمل مع جميع أشكال الساعة", clockAdaptiveColor, "hc:adaptive", iconRes = R.drawable.ic_sec_appearance)
        ), 1) {
            clockAdaptiveColor = !clockAdaptiveColor
            pendingFocusTag = "hc:adaptive"
            persistAll(false)
            renderStep()
        }

        content.addView(buildSectionTitle("عرض التاريخ الهجري والميلادي", 12))
        val dateOptions = listOf(
            Triple("both", R.drawable.ic_sec_fonts, "الهجري والميلادي معاً") to "الوضع الافتراضي الكامل",
            Triple("hijri", R.drawable.ic_sec_fonts, "التاريخ الهجري فقط") to "مظهر بسيط ومركّز",
            Triple("gregorian", R.drawable.ic_sec_fonts, "التاريخ الميلادي فقط") to "عرض التاريخ الميلادي وحده"
        )
        addChoiceGrid(content, dateOptions.map { (k, sub) ->
            IconOption("", k.third, sub, dateFormat == k.first, "hf:${k.first}", iconRes = k.second)
        }, 3) { idx ->
            dateFormat = dateOptions[idx].first.first
            pendingFocusTag = null
            persistAll(false)
            renderStep()
            root.post { primaryButton?.requestFocus() }
        }
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    // Step 6: Card Tabs
    private fun buildTabsStep() {
        val (sv, content) = scrollBody()
        content.addView(buildSectionTitle("التبويبات الظاهرة في البطاقة (${enabledTabs.size} من ${ALL_TABS.size})", 0))
        val items = ALL_TABS.map { (key, label) ->
            IconOption("", label, "", enabledTabs.contains(key), "tab:$key", iconRes = R.drawable.ic_sec_card)
        }
        addChoiceGrid(content, items, 2) { idx ->
            val (key, _) = ALL_TABS.getOrNull(idx) ?: return@addChoiceGrid
            if (enabledTabs.contains(key)) {
                if (enabledTabs.size <= 1) {
                    Toast.makeText(this, "يجب إبقاء تبويب واحد على الأقل مفعّلاً", Toast.LENGTH_SHORT).show()
                    return@addChoiceGrid
                }
                enabledTabs.remove(key)
            } else {
                enabledTabs.add(key)
                if (!tabOrder.contains(key)) tabOrder.add(key)
            }
            pendingFocusTag = "tab:$key"
            persistAll(false)
            renderStep()
        }
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    // Step 7: Standalone Screensaver Customization (NEW)
    private fun buildScreensaverStep() {
        val (sv, content) = scrollBody()
        content.addView(buildSectionTitle("شكل الساعة في شاشة التوقف", 0))
        val ssClockOpts = listOf(
            "analog-simple" to "ساعة عقارب بسيطة",
            "analog-classic" to "عقارب كلاسيكية (١٢-٣-٦-٩)",
            "digital-modern" to "رقمية حديثة",
            "digital-wide" to "رقمية عريضة",
            "digital-arabic" to "رقمية بأرقام عربية",
            "ruqaa" to "خط الرقعة المزخرف",
            "kufi" to "كوفي ريم الحديث",
            "amiri" to "أميري نسخي فاخر",
            "diwani" to "ثلث / ديواني مزخرف",
            "arabic-thin" to "عربي رفيع أنيق",
            "digital-bold" to "رقمي عريض عصري",
            "classic-balanced" to "كلاسيكي متوازن"
        )
        addChoiceGrid(content, ssClockOpts.map { (id, lbl) ->
            IconOption("", lbl, "", ssClockStyle == id, "ssc:$id", iconRes = R.drawable.ic_sec_screensaver)
        }, 2) { idx ->
            ssClockStyle = ssClockOpts[idx].first
            pendingFocusTag = "ssc:${ssClockStyle}"
            persistAll(false)
            renderStep()
        }

        content.addView(buildSectionTitle("تنسيق التاريخ وعناصر شاشة التوقف", 10))
        val ssDateAndElemOpts = listOf(
            IconOption("", "التاريخ: " + when (ssDateFormat) { "hijri" -> "هجري فقط"; "gregorian" -> "ميلادي فقط"; else -> "هجري وميلادي" }, "اضغط للتبديل", true, "ss:date", iconRes = R.drawable.ic_sec_fonts),
            IconOption("", "الشريط المعلوماتي الثلاثي", if (ssShowInfobar) "ظاهر" else "مخفي", ssShowInfobar, "ss:infobar", iconRes = R.drawable.ic_sec_infobar),
            IconOption("", "سطر الصلاة القادمة", if (ssShowPrayerLine) "ظاهر" else "مخفي", ssShowPrayerLine, "ss:prayerline", iconRes = R.drawable.ic_sec_radio_worship),
            IconOption("", "شريط الأخبار والذكر السفلي", if (ssTickerMode != "hidden") "ظاهر" else "مخفي", ssTickerMode != "hidden", "ss:ticker", iconRes = R.drawable.ic_sec_ticker)
        )
        addChoiceGrid(content, ssDateAndElemOpts, 2) { idx ->
            when (idx) {
                0 -> ssDateFormat = when (ssDateFormat) { "both" -> "hijri"; "hijri" -> "gregorian"; else -> "both" }
                1 -> ssShowInfobar = !ssShowInfobar
                2 -> ssShowPrayerLine = !ssShowPrayerLine
                3 -> ssTickerMode = if (ssTickerMode == "hidden") "all" else "hidden"
            }
            pendingFocusTag = ssDateAndElemOpts[idx].tag
            persistAll(false)
            renderStep()
        }

        content.addView(buildSectionTitle("تبويبات البطاقة الدوّارة في شاشة التوقف (${ssTabs.size})", 10))
        val ssTabOpts = ALL_TABS.take(7).map { (k, lbl) ->
            IconOption("", lbl, "", ssTabs.contains(k), "sstab:$k", iconRes = R.drawable.ic_sec_card)
        }
        addChoiceGrid(content, ssTabOpts, 2) { idx ->
            val (k, _) = ALL_TABS[idx]
            if (ssTabs.contains(k)) {
                if (ssTabs.size <= 1) {
                    Toast.makeText(this, "يجب إبقاء تبويب واحد على الأقل لشاشة التوقف", Toast.LENGTH_SHORT).show()
                    return@addChoiceGrid
                }
                ssTabs.remove(k)
            } else {
                ssTabs.add(k)
            }
            pendingFocusTag = "sstab:$k"
            persistAll(false)
            renderStep()
        }
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    // Step 8: Smart Optional Add-ons showcase
    private fun buildAddonsStep() {
        val (sv, content) = scrollBody()
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        content.addView(TextView(this).apply {
            text = "جميع الإضافات اختيارية، أصلية 100% ومصممة للريموت — يمكنك تثبيت أو إزالة أي إضافة بضغطة واحدة من شبكة التطبيقات أو الإعدادات:"
            textSize = 13f
            setTextColor(Color.rgb(203, 213, 225))
            setPadding(dp(4), 0, dp(4), dp(12))
            setLineSpacing(dp(2).toFloat(), 1.15f)
        })

        data class AddonCardSpec(val title: String, val badge: String, val desc: String, val colorHex: String)
        val specs = listOf(
            AddonCardSpec(
                "واحة الأطفال التفاعلية",
                "تربوي وتعليمي",
                "قصص مصورة مقروءة بالصوت، فيديوهات آمنة، 220+ بطاقة تعلم بأصوات حقيقية، تحفيظ جزء عمّ، وأكثر من 20 لعبة تعليمية بالريموت.",
                "#F59E0B"
            ),
            AddonCardSpec(
                "المكتبة الإسلامية الشاملة",
                "موسوعة روحانية",
                "القرآن الكريم كاملاً (114 سورة) مع التفاسير المتعددة، كتب الحديث النبوي، حصن المسلم والأذكار، الرقية الشرعية، وأسماء الله الحسنى.",
                "#10B981"
            ),
            AddonCardSpec(
                "الخلفيات الحية السينمائية",
                "مشاهد حقيقية HD",
                "مشاهد طبيعية حقيقية عالية الدقة متكررة بسلاسة (مدفأة، أمواج بحر، مطر، شلال، نجوم، غابة) مع أصوات طبيعة وإذاعة قرآن ومؤقت نوم.",
                "#38BDF8"
            ),
            AddonCardSpec(
                "أدوات صيانة وتسريع التلفاز",
                "أداء فائق",
                "مراقبة فورية للذاكرة والمعالج، تحرير RAM بضغطة واحدة، فحص وتنظيف الكاش والتطبيقات الثقيلة، وتسريع استجابة التلفاز.",
                "#A855F7"
            )
        )

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        var row: LinearLayout? = null
        specs.forEachIndexed { idx, s ->
            if (idx % 2 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                grid.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                    if (idx > 0) topMargin = dp(10)
                })
            }
            val c = Color.parseColor(s.colorHex)
            val cr = Color.red(c); val cg = Color.green(c); val cb = Color.blue(c)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        Color.argb(170, (cr * 0.16f + 16).toInt(), (cg * 0.16f + 24).toInt(), (cb * 0.16f + 42).toInt()),
                        Color.argb(205, 11, 17, 30)
                    )
                ).apply {
                    cornerRadius = dp(16).toFloat()
                    setStroke(dpF(1.4f), Color.argb(135, cr, cg, cb))
                }
                isFocusable = true
                isFocusableInTouchMode = true
                setOnFocusChangeListener { v, has ->
                    v.animate().scaleX(if (has) 1.03f else 1f).scaleY(if (has) 1.03f else 1f).setDuration(140).start()
                    (v.background as? GradientDrawable)?.setStroke(
                        dpF(if (has) 2.2f else 1.4f),
                        if (has) c else Color.argb(135, cr, cg, cb)
                    )
                }
            }
            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            top.addView(TextView(this).apply {
                text = s.title
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
            })
            top.addView(TextView(this).apply {
                text = s.badge
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(c)
                setPadding(dp(8), dp(3), dp(8), dp(3))
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(Color.argb(46, cr, cg, cb))
                    setStroke(dp(1), Color.argb(120, cr, cg, cb))
                }
            })
            card.addView(top)
            card.addView(TextView(this).apply {
                text = s.desc
                textSize = 12.2f
                setTextColor(Color.rgb(218, 228, 242))
                setLineSpacing(dp(2).toFloat(), 1.18f)
                setPadding(0, dp(8), 0, 0)
            })
            row?.addView(card, LinearLayout.LayoutParams(0, MATCH, 1f).apply {
                if (idx % 2 == 0) marginEnd = dp(10)
            })
            if (idx == 0) firstFocusTarget = card
        }
        content.addView(grid, LinearLayout.LayoutParams(MATCH, WRAP))

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(85, ar, ag, ab))
                setStroke(dp(1), Color.argb(145, ar, ag, ab))
            }
            addView(TextView(this@OnboardingActivity).apply {
                text = "تُحافظ الإضافات الاختيارية على خفة اللانشر الأساسي وسرعته، ويمكنك إدارتها من قسم «الإضافات» داخل شبكة التطبيقات."
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) })

        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    // Step 9: Summary
    private fun buildSummaryStep() {
        val (sv, content) = scrollBody()
        addInfoRow(content, "الموقع", "${loc.cityName} · ${loc.countryName}", marginTop = 0)
        addInfoRow(content, "الفريق المفضل", favoriteTeam)
        addInfoRow(content, "مصادر الأخبار", "${totalSelectedSources()} مصدر")
        addInfoRow(content, "عناصر الشاشة الرئيسية", listOfNotNull(
            if (showMainCard) "البطاقة" else null,
            if (showAppDock) "التطبيقات" else null,
            if (showCompactBar) "الشريط المختصر" else null,
            if (showTickerBar) "المتحرك" else null
        ).joinToString(" · ").ifBlank { "وضع مبسط" })
        addInfoRow(content, "ساعة وتاريخ الرئيسية", "$clockStyle · ${dateLabel(dateFormat)}")
        addInfoRow(content, "التبويبات الظاهرة", "${enabledTabs.size} تبويب")
        addInfoRow(content, "شاشة التوقف", "$ssClockStyle · ${dateLabel(ssDateFormat)} · ${ssTabs.size} تبويبات دوارة")
        addInfoRow(content, "الإضافات الاختيارية", "4 إضافات ذكية متاحة من شبكة التطبيقات (أطفال · إسلاميات · خلفيات حية · صيانة)")
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun dateLabel(fmt: String): String = when (fmt) {
        "hijri" -> "هجري فقط"
        "gregorian" -> "ميلادي فقط"
        else -> "هجري وميلادي"
    }

    private val dpadGuard = FocusEngine.DpadGuard()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (dpadGuard.shouldConsume(event, currentFocus)) return true
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (step > 0) {
                persistAll(false)
                goStep(step - 1)
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
}
