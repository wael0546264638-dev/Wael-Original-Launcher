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
 * 100% native Kotlin interactive TV onboarding wizard (9 steps):
 * 1. Welcome, 2. Location, 3. Favorite Team, 4. News Sources,
 * 5. Home Elements Visibility, 6. Home Clock & Date Format,
 * 7. Main Card Tabs, 8. Standalone Screensaver Customization, 9. Summary.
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
        val icon: String,
        val title: String,
        val subtitle: String,
        val selected: Boolean,
        val tag: String
    )

    companion object {
        private const val TOTAL_STEPS = 9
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
            "جاهز للانطلاق"
        )
        private val STEP_SUBTITLES = listOf(
            "تسع خطوات سريعة لتخصيص اللانشر وشاشة التوقف بالكامل. كل الإعدادات تحفظ فورياً ويمكنك تعديلها من الإعدادات.",
            "الموقع يضبط مواقيت الصلاة والوقت والتاريخ والطقس والأخبار المحلية والمناسبات الوطنية تلقائياً.",
            "يُستخدم فريقك المفضل لترتيب تبويبي الدوري والمباريات وإبراز مبارياته أولاً.",
            "اختر مصادر الأخبار التي تريد متابعتها في تبويبات الأخبار العالمية والمحلية والتقنية.",
            "أظهر أو أخفِ العناصر الرئيسية للشاشة الرئيسية حسب ذوقك بضغطة زر بالريموت.",
            "اختر تصميم الساعة وتنسيق التاريخ الهجري والميلادي المتزامن مع الإعدادات.",
            "حدّد التبويبات التي تتبدّل داخل بطاقة المعلومات الرئيسية.",
            "خصّص شاشة التوقف المستقلة: الساعة، تنسيق التاريخ، العناصر، والتبويبات الدوّارة.",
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

    private fun pillBackground(selected: Boolean, focused: Boolean, primary: Boolean = false): GradientDrawable {
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        return GradientDrawable().apply {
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

        val iconView = TextView(this).apply {
            text = item.icon
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(dp(4), 0, dp(8), 0)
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
            progressDots[i].background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(
                    when {
                        active -> accentColor
                        done -> Color.argb(185, ar, ag, ab)
                        else -> Color.argb(72, 148, 163, 184)
                    }
                )
            }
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
        if (markDone) MainActivity.onboardingDoneInMemory = true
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
        stepTitleView.text = "الإعداد الترحيبي · الخطوة ${step + 1} من $TOTAL_STEPS"
        heroTitleView.text = STEP_TITLES[step]
        heroSubtitleView.text = STEP_SUBTITLES[step]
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
            val star = TextView(this@OnboardingActivity).apply {
                text = "✨"
                textSize = 24f
                setPadding(0, 0, dp(12), 0)
            }
            val titleCol = LinearLayout(this@OnboardingActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
            }
            val mainTitle = TextView(this@OnboardingActivity).apply {
                text = "تعرّف على مزايا ومواصفات اللانشر (v1.0.0)"
                textSize = 15.5f
                typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
                setTextColor(Color.WHITE)
            }
            val subTitle = TextView(this@OnboardingActivity).apply {
                text = "جولة تفاعلية تستعرض الأداء النيتف 100%، والبطاقات الذكية، واللمسات الزجاجية، والمكتبة الإسلامية"
                textSize = 12.5f
                setTextColor(Color.rgb(226, 232, 240))
                setPadding(0, dp(3), 0, 0)
            }
            titleCol.addView(mainTitle)
            titleCol.addView(subTitle)
            val actionBadge = TextView(this@OnboardingActivity).apply {
                text = "استكشف المزايا ◀"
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
            "📍" to "الموقع والمواقيت: ضبط الدولة والمدينة والطقس وأوقات الأذان",
            "🎛️" to "عناصر الشاشة: إظهار/إخفاء البطاقة وشريط التطبيقات والمعلومات",
            "🕒" to "الساعة والتاريخ: تنسيق الساعة والهجري والميلادي",
            "🌙" to "شاشة التوقف المستقلة: ساعة عقارب/رقمية وتبويبات دوّارة"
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
            box.addView(TextView(this).apply { text = pair.first; textSize = 22f; setPadding(0, 0, dp(10), 0) })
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

    private data class TourSlide(
        val icon: String,
        val tag: String,
        val title: String,
        val subtitle: String,
        val points: List<String>
    )

    private fun showLauncherFeaturesTourDialog() {
        val slides = listOf(
            TourSlide(
                icon = "⚡",
                tag = "الأداء والسرعة النيتف",
                title = "واجهة أندرويد نيتف 100% (100% Native)",
                subtitle = "سرعة صاروخية واستجابة فورية لأوامر الريموت بدون أي ثقل أو تجمّد",
                points = listOf(
                    "استغناء تام عن WebView في الشاشة الرئيسية وشاشة التوقف لتصبح كل الواجهات مكونات أندرويد أصلية سريعة.",
                    "معدل تحديث سلس وثابت 60fps مع استهلاك ذاكرة ومعالج منخفض جداً لتناسب جميع أجهزة التلفاز الضعيفة والمتوسطة.",
                    "بدء تشغيل فوري بدون أي شاشة سوداء مع تحميل الخلفية في الخيط الخلفي بنعومة مطلقة."
                )
            ),
            TourSlide(
                icon = "🗂️",
                tag = "البطاقة التفاعلية",
                title = "البطاقة الذكية المتعددة التبويبات وبطاقة الصور",
                subtitle = "15 تبويباً حياً وتمدد انسيابي فائق النعومة مع كاش قرص دائم للصور",
                points = listOf(
                    "15 تبويباً حياً: مواقيت الصلاة، إمساكية رمضان، طقس 5 أيام مع أيقونات متحركة، النتائج، الترتيب، الأسواق، والملاحظات.",
                    "تبويب خاص ومحترم لـ «أعياد الميلاد والوفاة»، وتمدد وتقلص ناعم للبطاقة (380ms) بدون أي قفز فجائي.",
                    "بطاقة صور عائلية مدمجة تدعم روابط الصور المتعددة مع ذاكرة قرص دائمة (Disk Cache) تعمل حتى بدون إنترنت."
                )
            ),
            TourSlide(
                icon = "🕒",
                tag = "الساعة والمناسبات",
                title = "الساعة الفنية وعداد رمضان والمناسبات",
                subtitle = "10 أنماط خطية عربية فاخرة وتدرجات لونية رباعية الاتجاه",
                points = listOf(
                    "10 أنماط خطية عربية: الأميري، الرقعة، الكوفي، الديواني، العربي الرفيع، وساعة عقارب كلاسيكية فاخرة.",
                    "تدرجات لونية رباعية الاتجاه تتناغم تكيفياً مع ألوان صورة الخلفية المختارة.",
                    "سطر الصلاة القادمة برمز إسلامي مميز (🕌)، وعداد تنازلي لأيام شهر رمضان المبارك والمناسبات الوطنية والإسلامية."
                )
            ),
            TourSlide(
                icon = "🎨",
                tag = "الزجاج والألوان",
                title = "الألوان الزجاجية المتكيفة والأشرطة السفلية",
                subtitle = "سحب تلقائي لألوان الخلفية مع لمعان زجاجي وتوهج تكيفي للتمرير",
                points = listOf(
                    "محرك لوني ذكي يستخلص ألوان التمييز تلقائياً من صورة الخلفية فور تعيينها مع تحكم كامل بالشفافية من 0% إلى 100%.",
                    "طبقة لمعان زجاجية داخلية (Specular Sheen) وتوهج تكيفي بإطار البطاقة عند التمرير والتركيز بالريموت.",
                    "شريط معلومات سفلي مختصر ملتصق فوق شريط متحرك إخباري واقتصادي فائق النعومة بدون تداخل مع التطبيقات."
                )
            ),
            TourSlide(
                icon = "🌙",
                tag = "شاشة التوقف والإسلاميات",
                title = "شاشة التوقف الذكية والمكتبة الإسلامية الكبرى",
                subtitle = "حماية OLED من الاحتراق، قرآن كريم كامل، أذكار، حديث، وراديو مباشر",
                points = listOf(
                    "شاشة توقف نيتف ذكية تدعم حماية شاشات OLED من الاحتراق عبر الإزاحة البطيئة غير المحسوسة (Drift).",
                    "مكتبة إسلامية شاملة: القرآن الكريم كاملاً مع تفسيري الميسر والجلالين، وصحيح البخاري، وصحيح مسلم، والأربعين النووية.",
                    "إذاعات قرآن كريم وراديو مباشر يضم أكثر من 1200 محطة إذاعية عربية وعالمية تعمل في الخلفية بنقاوة تامة."
                )
            )
        )

        var curIdx = 0
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(18), dp(24), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(250, (ar * 0.12f + 18).toInt().coerceAtMost(255), (ag * 0.12f + 26).toInt().coerceAtMost(255), (ab * 0.15f + 42).toInt().coerceAtMost(255)),
                    Color.argb(252, 8, 12, 22)
                )
            ).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(2), Color.argb(190, ar, ag, ab))
            }
        }

        // Top Header
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val dialogTitle = TextView(this).apply {
            text = "مزايا ومواصفات Wael Launcher · الإصدار الافتتاحي v1.0.0"
            textSize = 17f
            typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
            setTextColor(accentColor)
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }
        val pageCounterTv = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(203, 213, 225))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.argb(80, 255, 255, 255))
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }
        headerRow.addView(dialogTitle)
        headerRow.addView(pageCounterTv)
        shell.addView(headerRow)

        // Divider
        shell.addView(View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.RIGHT_LEFT,
                intArrayOf(accentColor, Color.argb(60, 255, 255, 255), Color.TRANSPARENT)
            )
        }, LinearLayout.LayoutParams(MATCH, dp(1).coerceAtLeast(1)).apply { topMargin = dp(8); bottomMargin = dp(10) })

        // 2-Column Content Row: Right = 55% (Text & Points), Left = 45% (Live Mini Preview)
        val contentRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(MATCH, 0, 1f).apply { topMargin = dp(4); bottomMargin = dp(6) }
        }

        // Right Column (55%): Slide Header & Bullet Points in ScrollView
        val rightScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutParams = LinearLayout.LayoutParams(0, MATCH, 0.55f).apply { marginEnd = dp(14) }
        }
        val rightCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(4), dp(8), dp(4))
        }

        val slideHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val slideIconTv = TextView(this).apply {
            textSize = 34f
            setPadding(0, 0, dp(12), 0)
        }
        val slideTitleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }
        val slideTagTv = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
        }
        val slideTitleTv = TextView(this).apply {
            textSize = 27f
            typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
            setTextColor(Color.WHITE)
            setLineSpacing(dp(2).toFloat(), 1.05f)
            setPadding(0, dp(2), 0, 0)
        }
        slideTitleCol.addView(slideTagTv)
        slideTitleCol.addView(slideTitleTv)
        slideHeaderRow.addView(slideIconTv)
        slideHeaderRow.addView(slideTitleCol)
        rightCol.addView(slideHeaderRow)

        val slideSubtitleTv = TextView(this).apply {
            textSize = 15.5f
            setTextColor(Color.rgb(203, 213, 225))
            setPadding(0, dp(8), 0, dp(8))
            setLineSpacing(dp(2).toFloat(), 1.05f)
        }
        rightCol.addView(slideSubtitleTv)

        val pointsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        rightCol.addView(pointsContainer)
        rightScroll.addView(rightCol)
        contentRow.addView(rightScroll)

        // Left Column (45%): Live Mini Preview Frame
        val previewHost = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, MATCH, 0.45f)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.argb(175, (ar * 0.18f + 16).toInt().coerceAtMost(255), (ag * 0.18f + 24).toInt().coerceAtMost(255), (ab * 0.18f + 44).toInt().coerceAtMost(255)),
                    Color.argb(220, 8, 12, 22)
                )
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dpF(1.5f), Color.argb(140, ar, ag, ab))
            }
            setPadding(dp(14), dp(10), dp(14), dp(12))
        }

        // Preview Frame Header Badge
        val previewTopBadge = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = FrameLayout.LayoutParams(WRAP, WRAP).apply { gravity = Gravity.TOP or Gravity.START }
        }
        val liveDot = View(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor("#4ADE80"))
            }
        }
        val previewLabel = TextView(this).apply {
            text = "معاينة حية • LIVE PREVIEW"
            textSize = 10.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(186, 202, 226))
            setPadding(dp(6), 0, 0, 0)
        }
        previewTopBadge.addView(liveDot, LinearLayout.LayoutParams(dp(7), dp(7)))
        previewTopBadge.addView(previewLabel)
        previewHost.addView(previewTopBadge)

        val previewContentHost = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(MATCH, MATCH).apply { topMargin = dp(24) }
        }
        previewHost.addView(previewContentHost)
        contentRow.addView(previewHost)
        shell.addView(contentRow)

        // Navigation Footer: [Prev] [Dots] [Next] [Close]
        val footerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, dp(10), 0, 0)
        }

        fun styleBtn(btn: TextView, isAccent: Boolean) {
            btn.isFocusable = true
            btn.isFocusableInTouchMode = true
            btn.isClickable = true
            btn.isSoundEffectsEnabled = false
            btn.gravity = Gravity.CENTER
            btn.textSize = 14f
            btn.typeface = Typeface.DEFAULT_BOLD
            btn.setPadding(dp(18), dp(8), dp(18), dp(8))
            fun applyBtn(f: Boolean) {
                btn.background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(
                        when {
                            f -> accentColor
                            isAccent -> Color.argb(140, ar, ag, ab)
                            else -> Color.argb(85, 30, 41, 59)
                        }
                    )
                    setStroke(dpF(1.2f), if (f) Color.WHITE else if (isAccent) accentColor else Color.argb(90, 255, 255, 255))
                }
                btn.setTextColor(if (f) Color.rgb(10, 14, 24) else Color.WHITE)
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

        // Live Mini Preview Renderer for each of the 5 slides
        fun renderLiveMiniPreview(idx: Int) {
            previewContentHost.removeAllViews()
            when (idx) {
                0 -> {
                    // Slide 1: 100% Native & 60fps metrics + animated progress bar
                    val col = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
                    }
                    val metrics = listOf(
                        Triple("⚡ 100% Native", "مكونات أندرويد أصلية بدون WebView", "#38BDF8"),
                        Triple("🚀 60 FPS ناعم", "تسريع عتادي مباشر لشاشات التلفاز", "#4ADE80"),
                        Triple("⏱️ 0 ms إقلاع", "بدء فوري بدون أي شاشة سوداء", "#FBBF24"),
                        Triple("💾 < 65 MB RAM", "استهلاك ذاكرة ومعالج منخفض جداً", "#A78BFA")
                    )
                    metrics.forEach { (mTitle, mSub, colHex) ->
                        val tile = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(10), dp(5), dp(10), dp(5))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(9).toFloat()
                                setColor(Color.argb(85, 20, 28, 44))
                                setStroke(dp(1), Color.argb(90, 255, 255, 255))
                            }
                        }
                        val titleRow = TextView(this).apply {
                            text = mTitle
                            textSize = 12.5f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.parseColor(colHex))
                        }
                        val subRow = TextView(this).apply {
                            text = mSub
                            textSize = 9.8f
                            setTextColor(Color.rgb(203, 213, 225))
                        }
                        tile.addView(titleRow)
                        tile.addView(subRow)
                        col.addView(tile, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(5) })
                    }
                    // Glowing progress bar
                    val progLabel = TextView(this).apply {
                        text = "كفاءة واستجابة المعالج: 99.8%"
                        textSize = 9.8f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#4ADE80"))
                        gravity = Gravity.START
                    }
                    val progTrack = FrameLayout(this).apply {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(Color.argb(90, 255, 255, 255))
                        }
                        val fill = View(this@OnboardingActivity).apply {
                            background = GradientDrawable().apply {
                                cornerRadius = dp(999).toFloat()
                                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                                colors = intArrayOf(Color.parseColor("#4ADE80"), accentColor)
                            }
                        }
                        addView(fill, FrameLayout.LayoutParams(dp(185), dp(6)))
                    }
                    col.addView(progLabel, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })
                    col.addView(progTrack, LinearLayout.LayoutParams(MATCH, dp(6)).apply { topMargin = dp(3) })
                    previewContentHost.addView(col)
                }

                1 -> {
                    // Slide 2: Smart Card & Photo Card with tabs and progress
                    val col = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
                    }
                    // Mini tab pills
                    val tabRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                    }
                    val tabs = listOf("مواقيت الصلاة" to true, "الطقس" to false, "الأخبار" to false, "مباريات" to false)
                    tabs.forEach { (tName, active) ->
                        val pill = TextView(this).apply {
                            text = tName
                            textSize = 8.5f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(if (active) Color.rgb(10, 14, 24) else Color.WHITE)
                            setPadding(dp(7), dp(3), dp(7), dp(3))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(7).toFloat()
                                setColor(if (active) accentColor else Color.argb(90, 30, 42, 64))
                                setStroke(dp(1), if (active) Color.WHITE else Color.argb(70, 255, 255, 255))
                            }
                        }
                        tabRow.addView(pill, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(2); marginEnd = dp(2) })
                    }
                    col.addView(tabRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6) })

                    // Mini Card Surface
                    val miniCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(10), dp(8), dp(10), dp(8))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(12).toFloat()
                            orientation = GradientDrawable.Orientation.TOP_BOTTOM
                            colors = intArrayOf(Color.argb(200, (ar * 0.2f + 25).toInt(), (ag * 0.2f + 35).toInt(), (ab * 0.2f + 55).toInt()), Color.argb(220, 12, 18, 30))
                            setStroke(dpF(1.2f), Color.argb(160, ar, ag, ab))
                        }
                    }
                    // Specular shimmer
                    miniCard.addView(View(this).apply {
                        background = GradientDrawable().apply {
                            orientation = GradientDrawable.Orientation.RIGHT_LEFT
                            colors = intArrayOf(Color.TRANSPARENT, Color.argb(140, 255, 255, 255), Color.TRANSPARENT)
                        }
                    }, LinearLayout.LayoutParams(MATCH, dp(1)).apply { bottomMargin = dp(5) })

                    miniCard.addView(TextView(this).apply {
                        text = "🕌 مواقيت الصلاة • أريحا"
                        textSize = 12f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(accentColor)
                        gravity = Gravity.START
                    })
                    miniCard.addView(TextView(this).apply {
                        text = "الفجر 04:32  •  الظهر 12:05  •  العصر 15:45"
                        textSize = 9.8f
                        setTextColor(Color.WHITE)
                        setPadding(0, dp(3), 0, dp(1))
                    })
                    miniCard.addView(TextView(this).apply {
                        text = "المغرب 18:14  •  العشاء 19:35"
                        textSize = 9.8f
                        setTextColor(Color.rgb(203, 213, 225))
                    })
                    // Progress bar
                    val cardProg = FrameLayout(this).apply {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(Color.argb(60, 255, 255, 255))
                        }
                        val bar = View(this@OnboardingActivity).apply {
                            background = GradientDrawable().apply {
                                cornerRadius = dp(999).toFloat()
                                setColor(accentColor)
                            }
                        }
                        addView(bar, FrameLayout.LayoutParams(dp(130), dp(4)))
                    }
                    miniCard.addView(cardProg, LinearLayout.LayoutParams(MATCH, dp(4)).apply { topMargin = dp(8) })
                    col.addView(miniCard, LinearLayout.LayoutParams(MATCH, WRAP))

                    // Photo card badge
                    val photoBadge = TextView(this).apply {
                        text = "🖼️ بطاقة الصور العائلية (Disk Cache دائم)"
                        textSize = 9.5f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#FBBF24"))
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(4), dp(8), dp(4))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(8).toFloat()
                            setColor(Color.argb(85, 45, 35, 15))
                            setStroke(dp(1), Color.argb(120, 251, 191, 36))
                        }
                    }
                    col.addView(photoBadge, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(6) })
                    previewContentHost.addView(col)
                }

                2 -> {
                    // Slide 3: Artistic Clock & Ramadan/Events Countdown
                    val col = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
                    }
                    val cal = java.util.Calendar.getInstance()
                    val timeStr = String.format(java.util.Locale.US, "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                    val clockTv = TextView(this).apply {
                        text = timeStr
                        textSize = 42f
                        typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
                        setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER
                        includeFontPadding = false
                    }
                    val dateTv = TextView(this).apply {
                        text = "الخميس • 14 رمضان 1446 هـ | 13 مارس 2025 م"
                        textSize = 10f
                        setTextColor(Color.rgb(186, 202, 226))
                        gravity = Gravity.CENTER
                        setPadding(0, dp(2), 0, dp(6))
                    }
                    col.addView(clockTv)
                    col.addView(dateTv)

                    // Next prayer chip
                    val prayerChip = TextView(this).apply {
                        text = "🕌 العصر بعد ساعتين و15 دقيقة"
                        textSize = 10.5f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(accentColor)
                        gravity = Gravity.CENTER
                        setPadding(dp(10), dp(4), dp(10), dp(4))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(Color.argb(90, 18, 30, 52))
                            setStroke(dp(1), accentColor)
                        }
                    }
                    col.addView(prayerChip, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(6) })

                    // Ramadan countdown card
                    val ramadanCard = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(dp(10), dp(5), dp(10), dp(5))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            orientation = GradientDrawable.Orientation.RIGHT_LEFT
                            colors = intArrayOf(Color.argb(160, 40, 28, 12), Color.argb(180, 20, 25, 40))
                            setStroke(dpF(1.2f), Color.argb(180, 251, 191, 36))
                        }
                    }
                    val crescentTv = TextView(this).apply {
                        text = "🌙"
                        textSize = 16f
                        setPadding(0, 0, dp(6), 0)
                    }
                    val ramadanText = TextView(this).apply {
                        text = "باقٍ على شهر رمضان المبارك: 8 أيام"
                        textSize = 10.2f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#FBBF24"))
                    }
                    ramadanCard.addView(crescentTv)
                    ramadanCard.addView(ramadanText)
                    col.addView(ramadanCard, LinearLayout.LayoutParams(WRAP, WRAP))
                    previewContentHost.addView(col)
                }

                3 -> {
                    // Slide 4: Adaptive Glass Colors & Bottom Bars (InfoBar + Ticker)
                    val col = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
                    }
                    val colorBadge = TextView(this).apply {
                        text = "🎨 استخلاص ذكي لدرجات التمييز من صورة الخلفية"
                        textSize = 9.5f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(accentColor)
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(4), dp(8), dp(4))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(8).toFloat()
                            setColor(Color.argb(90, 15, 25, 45))
                            setStroke(dp(1), Color.argb(130, ar, ag, ab))
                        }
                    }
                    col.addView(colorBadge, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10) })

                    // Compact Info Bar (3 slots)
                    val infoBar = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(dp(6), dp(6), dp(6), dp(6))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            colors = intArrayOf(Color.argb(200, 20, 30, 48), Color.argb(215, 10, 15, 26))
                            setStroke(dp(1), Color.argb(110, 255, 255, 255))
                        }
                    }
                    fun makeSlot(sText: String): TextView {
                        return TextView(this).apply {
                            text = sText
                            textSize = 8.5f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
                        }
                    }
                    infoBar.addView(makeSlot("🌤️ أريحا 22°C"))
                    infoBar.addView(View(this).apply { background = ColorDrawable(Color.argb(90, 255, 255, 255)) }, LinearLayout.LayoutParams(dp(1), dp(16)))
                    infoBar.addView(makeSlot("🕌 الفجر 04:35"))
                    infoBar.addView(View(this).apply { background = ColorDrawable(Color.argb(90, 255, 255, 255)) }, LinearLayout.LayoutParams(dp(1), dp(16)))
                    infoBar.addView(makeSlot("⚽ مدريد 2 - 1"))
                    col.addView(infoBar, LinearLayout.LayoutParams(MATCH, WRAP))

                    // Scrolling RTL Ticker
                    val tickerTv = TextView(this).apply {
                        val marqueeText = "[محلي] مشاريع جديدة في المدينة  •  [رياضة] ريال مدريد يتصدر الدوري  •  USD ▲ 3.65  EUR ▼ 3.92  •  ﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾"
                        val ssb = android.text.SpannableStringBuilder(marqueeText)
                        val badgeCol = accentColor
                        var bIdx = marqueeText.indexOf("[")
                        while (bIdx >= 0) {
                            val eIdx = marqueeText.indexOf("]", bIdx)
                            if (eIdx > bIdx) {
                                ssb.setSpan(android.text.style.ForegroundColorSpan(badgeCol), bIdx, eIdx + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            bIdx = marqueeText.indexOf("[", bIdx + 1)
                        }
                        val upIdx = marqueeText.indexOf("▲")
                        if (upIdx >= 0) {
                            ssb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#4ADE80")), upIdx, (upIdx + 6).coerceAtMost(marqueeText.length), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        val dnIdx = marqueeText.indexOf("▼")
                        if (dnIdx >= 0) {
                            ssb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#FF3B30")), dnIdx, (dnIdx + 6).coerceAtMost(marqueeText.length), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        text = ssb
                        textSize = 9.2f
                        setTextColor(Color.WHITE)
                        isSingleLine = true
                        ellipsize = TextUtils.TruncateAt.MARQUEE
                        marqueeRepeatLimit = -1
                        isSelected = true
                        setPadding(dp(8), dp(5), dp(8), dp(5))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(8).toFloat()
                            setColor(Color.argb(220, 8, 12, 20))
                            setStroke(dp(1), Color.argb(80, 255, 255, 255))
                        }
                    }
                    col.addView(tickerTv, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })
                    previewContentHost.addView(col)
                }

                4 -> {
                    // Slide 5: Screensaver & Islamic Library & Radio
                    val col = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
                    }
                    // Quran Verse Card
                    val quranCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(10), dp(8), dp(10), dp(8))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(12).toFloat()
                            orientation = GradientDrawable.Orientation.TOP_BOTTOM
                            colors = intArrayOf(Color.argb(190, 22, 34, 56), Color.argb(220, 10, 16, 28))
                            setStroke(dpF(1.2f), Color.argb(160, ar, ag, ab))
                        }
                    }
                    val ayaTv = TextView(this).apply {
                        text = "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾"
                        textSize = 14f
                        typeface = NativeResourcePool.getFont(this@OnboardingActivity, "amiri", bold = true)
                        setTextColor(accentColor)
                        gravity = Gravity.CENTER
                    }
                    val surahTv = TextView(this).apply {
                        text = "سورة الرعد • الآية 28"
                        textSize = 9f
                        setTextColor(Color.rgb(186, 202, 226))
                        gravity = Gravity.CENTER
                    }
                    quranCard.addView(ayaTv)
                    quranCard.addView(surahTv)
                    col.addView(quranCard, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(5) })

                    // Radio indicator with equalizer bars
                    val radioRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(dp(8), dp(4), dp(8), dp(4))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(8).toFloat()
                            setColor(Color.argb(80, 15, 25, 45))
                            setStroke(dp(1), Color.argb(80, 255, 255, 255))
                        }
                    }
                    val radioTitle = TextView(this).apply {
                        text = "📻 إذاعة القرآن الكريم • بث حي"
                        textSize = 9.8f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
                    }
                    radioRow.addView(radioTitle)
                    // 4 mini equalizer bars
                    val eqHeights = listOf(14, 18, 9, 15)
                    eqHeights.forEach { hDp ->
                        val bar = View(this).apply {
                            background = GradientDrawable().apply {
                                cornerRadius = dp(2).toFloat()
                                setColor(Color.parseColor("#4ADE80"))
                            }
                        }
                        radioRow.addView(bar, LinearLayout.LayoutParams(dp(3), dp(hDp)).apply { marginStart = dp(2) })
                    }
                    col.addView(radioRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(5) })

                    // OLED Protection Badge
                    val oledBadge = TextView(this).apply {
                        text = "🛡️ وضع حماية OLED نشط (Anti-Burn-In Drift 0.2px/s)"
                        textSize = 8.8f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#4ADE80"))
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(3), dp(8), dp(3))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(Color.argb(80, 20, 45, 30))
                            setStroke(dp(1), Color.argb(120, 74, 222, 128))
                        }
                    }
                    col.addView(oledBadge, LinearLayout.LayoutParams(WRAP, WRAP))
                    previewContentHost.addView(col)
                }
            }
        }

        fun renderSlide(idx: Int) {
            curIdx = idx.coerceIn(0, slides.size - 1)
            val s = slides[curIdx]
            pageCounterTv.text = "الصفحة ${curIdx + 1} من ${slides.size}"
            slideIconTv.text = s.icon
            slideTagTv.text = s.tag
            slideTitleTv.text = s.title
            slideSubtitleTv.text = s.subtitle

            pointsContainer.removeAllViews()
            for (p in s.points) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(0, dp(4), 0, dp(4))
                }
                val bullet = TextView(this).apply {
                    text = "✦"
                    textSize = 14f
                    setTextColor(accentColor)
                    setPadding(0, dp(1), dp(8), 0)
                }
                val pointTv = TextView(this).apply {
                    text = p
                    textSize = 17.5f
                    setTextColor(Color.rgb(241, 245, 249))
                    setLineSpacing(dp(3).toFloat(), 1.08f)
                    layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
                }
                row.addView(bullet)
                row.addView(pointTv)
                pointsContainer.addView(row)
            }

            // Update dots
            dotsRow.removeAllViews()
            for (i in slides.indices) {
                val active = i == curIdx
                val dot = View(this).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(6).toFloat()
                        setColor(if (active) accentColor else Color.argb(85, 255, 255, 255))
                    }
                }
                val dotW = if (active) dp(22) else dp(7)
                dotsRow.addView(dot, LinearLayout.LayoutParams(dotW, dp(7)).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                })
            }

            // Render live mini preview on the left column
            renderLiveMiniPreview(curIdx)

            prevBtn.visibility = if (curIdx > 0) View.VISIBLE else View.INVISIBLE
            nextBtn.text = if (curIdx == slides.size - 1) "✓ إنهاء الجولة" else "التالي ▶"
            rightScroll.scrollY = 0
        }

        prevBtn.setOnClickListener {
            if (curIdx > 0) renderSlide(curIdx - 1)
        }
        nextBtn.setOnClickListener {
            if (curIdx < slides.size - 1) {
                renderSlide(curIdx + 1)
            } else {
                dialog.dismiss()
            }
        }

        dialog.setContentView(shell)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.76f)
            val dm = resources.displayMetrics
            val w = (dm.widthPixels * 0.88f).toInt().coerceAtLeast(dp(720))
            val h = (dm.heightPixels * 0.84f).toInt().coerceAtLeast(dp(440))
            setLayout(w, h)
        }
        renderSlide(0)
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
            "worldNews" to "🌍  مصادر الأخبار العالمية",
            "localNews" to "📍  مصادر الأخبار المحلية (${loc.cityName})",
            "techNews" to "💻  مصادر الأخبار التقنية"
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
            IconOption("🗂️", "بطاقة المعلومات الرئيسية", "المواقيت والطقس والأخبار والرياضة", showMainCard, "he:card"),
            IconOption("📱", "شريط التطبيقات المفضلة (Dock)", "الوصول السريع لتطبيقات التلفاز", showAppDock, "he:dock"),
            IconOption("🧭", "شريط المعلومات السفلي المختصر", "الصلاة القادمة والمباراة والمناسبة", showCompactBar, "he:compact"),
            IconOption("📰", "الشريط الإخباري والاقتصادي المتحرك", "الأسعار وأبرز العناوين أسفل الشاشة", showTickerBar, "he:ticker"),
            IconOption("⛅", "كبسولة الطقس العلوية", "درجة الحرارة والمدينة في الزاوية", showTopWeather, "he:weather"),
            IconOption("📶", "شارة حالة الشبكة", "أيقونة الواي فاي في الشريط العلوي", showWifiBadge, "he:wifi")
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
        content.addView(buildSectionTitle("🕒  شكل الساعة في الشاشة الرئيسية", 0))
        val clockOptions = listOf(
            Triple("classic", "✨", "كلاسيكية أنيقة") to "خط واضح وأنيق يناسب التلفاز",
            Triple("digital", "🔢", "رقمية LED") to "إطار رقمي بوضوح عالٍ",
            Triple("glass", "🪟", "زجاجية شفافة") to "خلفية زجاجية متناغمة",
            Triple("ruqaa", "🖋️", "خط الرقعة المزخرف") to "أرقام عربية بخط الرقعة الأصيل",
            Triple("kufi", "🕌", "كوفي ريم الحديث") to "أرقام عربية بخط كوفي عصري",
            Triple("amiri", "📜", "أميري نسخي فاخر") to "أرقام عربية بخط الأميري الأنيق",
            Triple("diwani", "✒️", "ثلث / ديواني مزخرف") to "أرقام عربية بخط ديواني فخم"
        )
        addChoiceGrid(content, clockOptions.map { (k, sub) ->
            IconOption(k.second, k.third, sub, clockStyle == k.first, "hc:${k.first}")
        }, 2) { idx ->
            clockStyle = clockOptions[idx].first.first
            pendingFocusTag = "hc:${clockStyle}"
            persistAll(false)
            renderStep()
        }
        addChoiceGrid(content, listOf(
            IconOption("🎨", "تلوين الساعة باللون التكيفي للخلفية", "يعمل مع جميع أشكال الساعة", clockAdaptiveColor, "hc:adaptive")
        ), 1) {
            clockAdaptiveColor = !clockAdaptiveColor
            pendingFocusTag = "hc:adaptive"
            persistAll(false)
            renderStep()
        }

        content.addView(buildSectionTitle("📅  عرض التاريخ الهجري والميلادي", 12))
        val dateOptions = listOf(
            Triple("both", "📅", "الهجري والميلادي معاً") to "الوضع الافتراضي الكامل",
            Triple("hijri", "🌙", "التاريخ الهجري فقط") to "مظهر بسيط ومركّز",
            Triple("gregorian", "🗓️", "التاريخ الميلادي فقط") to "عرض التاريخ الميلادي وحده"
        )
        addChoiceGrid(content, dateOptions.map { (k, sub) ->
            IconOption(k.second, k.third, sub, dateFormat == k.first, "hf:${k.first}")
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
            IconOption("📑", label, "", enabledTabs.contains(key), "tab:$key")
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
        content.addView(buildSectionTitle("🕰️  شكل الساعة في شاشة التوقف", 0))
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
            IconOption("⏱️", lbl, "", ssClockStyle == id, "ssc:$id")
        }, 2) { idx ->
            ssClockStyle = ssClockOpts[idx].first
            pendingFocusTag = "ssc:${ssClockStyle}"
            persistAll(false)
            renderStep()
        }

        content.addView(buildSectionTitle("📅  تنسيق التاريخ وعناصر شاشة التوقف", 10))
        val ssDateAndElemOpts = listOf(
            IconOption("🌙", "التاريخ: " + when (ssDateFormat) { "hijri" -> "هجري فقط"; "gregorian" -> "ميلادي فقط"; else -> "هجري وميلادي" }, "اضغط للتبديل", true, "ss:date"),
            IconOption("🧭", "الشريط المعلوماتي الثلاثي", if (ssShowInfobar) "ظاهر" else "مخفي", ssShowInfobar, "ss:infobar"),
            IconOption("🕌", "سطر الصلاة القادمة", if (ssShowPrayerLine) "ظاهر" else "مخفي", ssShowPrayerLine, "ss:prayerline"),
            IconOption("📰", "شريط الأخبار والذكر السفلي", if (ssTickerMode != "hidden") "ظاهر" else "مخفي", ssTickerMode != "hidden", "ss:ticker")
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

        content.addView(buildSectionTitle("🔄  تبويبات البطاقة الدوّارة في شاشة التوقف (${ssTabs.size})", 10))
        val ssTabOpts = ALL_TABS.take(7).map { (k, lbl) ->
            IconOption("🗂️", lbl, "", ssTabs.contains(k), "sstab:$k")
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

    // Step 8: Summary
    private fun buildSummaryStep() {
        val (sv, content) = scrollBody()
        addInfoRow(content, "📍 الموقع", "${loc.cityName} · ${loc.countryName}", marginTop = 0)
        addInfoRow(content, "⚽ الفريق المفضل", favoriteTeam)
        addInfoRow(content, "📰 مصادر الأخبار", "${totalSelectedSources()} مصدر")
        addInfoRow(content, "🎛️ عناصر الشاشة الرئيسية", listOfNotNull(
            if (showMainCard) "البطاقة" else null,
            if (showAppDock) "التطبيقات" else null,
            if (showCompactBar) "الشريط المختصر" else null,
            if (showTickerBar) "المتحرك" else null
        ).joinToString(" · ").ifBlank { "وضع مبسط" })
        addInfoRow(content, "🕒 ساعة وتاريخ الرئيسية", "$clockStyle · ${dateLabel(dateFormat)}")
        addInfoRow(content, "🗂️ التبويبات الظاهرة", "${enabledTabs.size} تبويب")
        addInfoRow(content, "🌙 شاشة التوقف", "$ssClockStyle · ${dateLabel(ssDateFormat)} · ${ssTabs.size} تبويبات دوارة")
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
