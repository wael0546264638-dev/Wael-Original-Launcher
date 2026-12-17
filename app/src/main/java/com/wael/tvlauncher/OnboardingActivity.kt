package com.wael.tvlauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.bridge.SettingsBridge
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% native Kotlin onboarding wizard (no WebView).
 * Six TV-remote friendly steps: welcome, country/city, favorite team, news sources,
 * card tabs, and summary. All data is read from shared/assets/data and saved directly
 * to SettingsStore (commit) + launcher_state.json.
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

    private data class ChipItem(val text: String, val selected: Boolean, val tag: String)

    companion object {
        private val SOURCE_GROUPS = listOf("worldNews", "localNews", "techNews")
        private val ALL_TABS = listOf(
            "prayer" to "مواقيت اليوم",
            "weather" to "الطقس",
            "news" to "الأخبار",
            "standings" to "ترتيب الدوري",
            "matches" to "مباريات فرقك",
            "sacred" to "آية اليوم / حديث اليوم",
            "notes" to "المذكرة والمهام",
            "birthdays" to "أعياد الميلاد",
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
            "اختر التبويبات الظاهرة",
            "جاهز للانطلاق"
        )
        private val STEP_SUBTITLES = listOf(
            "ست خطوات سريعة فقط لتجهيز واجهتك: موقعك، فريقك، مصادر أخبارك، والتبويبات التي تهمّك. كل خطوة اختيارية ويمكن تعديلها لاحقاً من الإعدادات.",
            "الموقع يضبط مواقيت الصلاة والوقت والتاريخ والطقس والأخبار المحلية والمناسبات الوطنية تلقائياً.",
            "يُستخدم فريقك المفضل لترتيب تبويبي الدوري والمباريات وإبراز مبارياته أولاً.",
            "اختر مصادر الأخبار التي تريد متابعتها في تبويبات الأخبار العالمية والمحلية والتقنية.",
            "حدّد التبويبات التي تظهر في بطاقة المعلومات الرئيسية — ويمكنك إعادة ترتيبها لاحقاً.",
            "راجع ملخّص إعداداتك، ثم ابدأ الاستخدام أو عدّل أي خطوة من الإعدادات في أي وقت."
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

    // Initial snapshot (used by "البدء بالإعدادات الافتراضية")
    private lateinit var initialLoc: LocData
    private var initialTeam: String = "ريال مدريد"
    private var initialTabs: List<String> = emptyList()
    private var initialSources: Map<String, List<String>> = emptyMap()

    // Catalog data loaded from shared/assets/data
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
            method = lo.optInt("method", 3),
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

    /** Persist every onboarding choice to SettingsStore (commit) and launcher_state.json. */
    private fun persistAll(markDone: Boolean) {
        try {
            val raw = SettingsStore.getStringSafely(prefs, "__web_prefs_json", "")
            val rootObj = try { if (raw.isNotBlank()) JSONObject(raw) else JSONObject() } catch (_: Throwable) { JSONObject() }
            rootObj.put(SettingsStore.KEY_CITYID, loc.cityId)
            rootObj.put(SettingsStore.KEY_LOCATION, locJson())
            rootObj.put(SettingsStore.KEY_FAVORITETEAM, favoriteTeam)
            rootObj.put(SettingsStore.KEY_SELECTEDNEWSSOURCES, sourcesJson())
            rootObj.put(SettingsStore.KEY_TABORDER, JSONArray(normalizedTabOrder()))
            rootObj.put(SettingsStore.KEY_ENABLEDTABS, JSONArray(enabledTabs.toList()))
            rootObj.put(SettingsStore.KEY_ONBOARDINGDONE, markDone)
            rootObj.put(SettingsStore.KEY_ONBOARDINGSTEP, 0)
            // SettingsBridge.setPrefs commits every key, updates __web_prefs_json, saves
            // launcher_state.json and broadcasts SETTINGS_CHANGED to the launcher.
            SettingsBridge(this).setPrefs(rootObj.toString())
        } catch (_: Throwable) {
            try {
                prefs.edit()
                    .putString(SettingsStore.KEY_CITYID, loc.cityId)
                    .putString(SettingsStore.KEY_LOCATION, locJson().toString())
                    .putString(SettingsStore.KEY_FAVORITETEAM, favoriteTeam)
                    .putString(SettingsStore.KEY_SELECTEDNEWSSOURCES, sourcesJson().toString())
                    .putString(SettingsStore.KEY_TABORDER, JSONArray(normalizedTabOrder()).toString())
                    .putString(SettingsStore.KEY_ENABLEDTABS, JSONArray(enabledTabs.toList()).toString())
                    .putBoolean(SettingsStore.KEY_ONBOARDINGDONE, markDone)
                    .commit()
            } catch (_: Throwable) {
            }
        }
        SettingsStore.savePersistentState(this)
    }

    private fun resetToDefaults() {
        loc = initialLoc
        favoriteTeam = initialTeam
        enabledTabs = initialTabs.toMutableList()
        selectedSources.clear()
        for ((k, v) in initialSources) selectedSources[k] = v.toMutableList()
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
                if (step == 1 || step == 2 || step == 3) renderStep()
            }
        }.start()
    }

    private fun readAsset(path: String): String =
        assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun loadDataSync() {
        // Countries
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
                            timeZone = o.optString("timeZone", "Asia/Hebron"),
                            method = o.optInt("method", 3),
                            gl = o.optString("gl", code),
                            ceid = o.optString("ceid", "$code:ar")
                        )
                    )
                }
            }
        } catch (_: Throwable) {
        }

        // Cities (grouped by country code, preserving file order)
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
                        timeZone = o.optString("timezone", "").ifBlank { "Asia/Hebron" }
                    )
                    citiesByCountry.getOrPut(cc) { mutableListOf() }.add(city)
                }
            }
        } catch (_: Throwable) {
        }

        // News sources catalog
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
        } catch (_: Throwable) {
        }
        ensureSourcesInitialized()

        // Sports teams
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
        } catch (_: Throwable) {
        }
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
    // Shell / styling helpers
    // ---------------------------------------------------------------------------------------------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun panelBackground(): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(22).toFloat()
        setColor(Color.argb(205, 15, 23, 42))
        setStroke(dp(1), Color.argb(85, 148, 163, 184))
    }

    private fun pillBackground(selected: Boolean, focused: Boolean, primary: Boolean = false): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            when {
                primary -> {
                    setColor(Color.argb(if (focused) 255 else 235, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                    setStroke(dp(if (focused) 2 else 1), if (focused) Color.WHITE else Color.argb(120, 255, 255, 255))
                }
                focused -> {
                    setColor(Color.argb(210, 30, 58, 95))
                    setStroke(dp(2), accentColor)
                }
                selected -> {
                    setColor(Color.argb(165, 22, 78, 99))
                    setStroke(dp(1), Color.argb(200, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                }
                else -> {
                    setColor(Color.argb(120, 30, 41, 59))
                    setStroke(dp(1), Color.argb(70, 148, 163, 184))
                }
            }
        }
    }

    private fun textColorFor(primary: Boolean, selected: Boolean, focused: Boolean): Int {
        return when {
            primary -> if (focused) Color.WHITE else Color.rgb(8, 15, 28)
            selected || focused -> Color.WHITE
            else -> Color.rgb(203, 213, 225)
        }
    }

    private fun makeChip(text: String, selected: Boolean, pill: Boolean = false): TextView {
        val tv = TextView(this)
        tv.text = (if (selected) "✓  " else "   ") + text
        tv.textSize = 13f
        tv.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        tv.gravity = Gravity.CENTER
        tv.maxLines = 1
        tv.ellipsize = TextUtils.TruncateAt.END
        tv.setPadding(dp(10), dp(8), dp(10), dp(8))
        tv.minHeight = dp(38)
        tv.isFocusable = true
        tv.isFocusableInTouchMode = true
        tv.isClickable = true
        tv.isSoundEffectsEnabled = false
        tv.setTextColor(textColorFor(false, selected, false))
        tv.background = pillBackground(selected, false)
        tv.setOnFocusChangeListener { v, hasFocus ->
            v.background = pillBackground(selected, hasFocus)
            (v as? TextView)?.setTextColor(textColorFor(false, selected, hasFocus))
            val sc = if (hasFocus) 1.04f else 1f
            v.animate().scaleX(sc).scaleY(sc).setDuration(70L).start()
        }
        return tv
    }

    private fun makeActionButton(text: String, primary: Boolean, onClick: () -> Unit): TextView {
        val tv = TextView(this).apply {
            id = View.generateViewId()
            this.text = text
            textSize = 14f
            typeface = if (primary) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(10), dp(20), dp(10))
            minHeight = dp(44)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setTextColor(textColorFor(primary, false, false))
            background = pillBackground(false, false, primary)
            setOnFocusChangeListener { v, hasFocus ->
                v.background = pillBackground(false, hasFocus, primary)
                (v as? TextView)?.setTextColor(textColorFor(primary, false, hasFocus))
                val sc = if (hasFocus) 1.05f else 1f
                v.animate().scaleX(sc).scaleY(sc).setDuration(70L).start()
            }
            setOnClickListener { onClick() }
        }
        return tv
    }

    private fun buildShell(): View {
        root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 13, 24), Color.rgb(17, 29, 52), Color.rgb(8, 15, 28))
            )
            isSoundEffectsEnabled = false
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(40), dp(24), dp(40), dp(20))
        }
        root.addView(column, FrameLayout.LayoutParams(MATCH, MATCH))

        // Header: progress dots + step label + hero title/subtitle
        val progressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        for (i in 0 until 6) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.argb(90, 148, 163, 184))
                }
                layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply { marginEnd = dp(7) }
            }
            progressDots.add(dot)
            progressRow.addView(dot)
        }
        stepTitleView = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(125, 211, 252))
            setPadding(dp(12), 0, 0, 0)
        }
        progressRow.addView(stepTitleView)
        column.addView(progressRow)

        heroTitleView = TextView(this).apply {
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, dp(8), 0, dp(2))
        }
        column.addView(heroTitleView)

        heroSubtitleView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(175, 190, 212))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        column.addView(heroSubtitleView)

        val bodyHost = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, 0, 1f).apply { topMargin = dp(14) }
        }
        bodyPanel = FrameLayout(this).apply {
            background = panelBackground()
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        bodyHost.addView(bodyPanel, FrameLayout.LayoutParams(MATCH, MATCH))
        column.addView(bodyHost)

        footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) }
        }
        column.addView(footer)
        return root
    }

    private fun updateProgress() {
        for (i in progressDots.indices) {
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(
                    when {
                        i == step -> accentColor
                        i < step -> Color.argb(190, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                        else -> Color.argb(80, 148, 163, 184)
                    }
                )
            }
            progressDots[i].background = bg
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

        if (step > 0) {
            primaryGroup.addView(makeActionButton("◀  السابق", false) { goStep(step - 1) }.withMarginEnd(dp(8)))
        }
        if (step in 1..4) {
            primaryGroup.addView(makeActionButton("تخطي هذه الخطوة", false) {
                persistAll(false)
                goStep(step + 1)
            }.withMarginEnd(dp(8)))
        }
        val primary = makeActionButton(
            if (step < 5) "التالي  ▶" else "ابدأ الآن  ✓",
            true
        ) {
            if (step < 5) {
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
        secondaryGroup.addView(makeActionButton("البدء بالإعدادات الافتراضية", false) {
            resetToDefaults()
            persistAll(true)
            launchMain(markDone = true, toast = "تم البدء بالإعدادات الافتراضية")
        })

        footer.addView(primaryGroup)
        footer.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        footer.addView(secondaryGroup)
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
        try {
            startActivity(i)
        } catch (_: Throwable) {
        }
        finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }

    // ---------------------------------------------------------------------------------------------
    // Step rendering
    // ---------------------------------------------------------------------------------------------

    private fun goStep(next: Int) {
        step = next.coerceIn(0, 5)
        renderStep()
    }

    private fun renderStep() {
        stepTitleView?.text = "الإعداد الترحيبي · الخطوة ${step + 1} من 6"
        heroTitleView?.text = STEP_TITLES[step]
        heroSubtitleView?.text = STEP_SUBTITLES[step]
        updateProgress()
        bodyPanel.removeAllViews()
        firstFocusTarget = null
        when (step) {
            0 -> buildWelcomeStep()
            1 -> buildLocationStep()
            2 -> buildTeamStep()
            3 -> buildSourcesStep()
            4 -> buildTabsStep()
            else -> buildSummaryStep()
        }
        buildFooter()
        val pbId = primaryButton?.id ?: View.NO_ID
        countryListRef?.nextFocusDownId = pbId
        countryListRef?.nextFocusLeftId = pbId
        cityListRef?.nextFocusDownId = pbId
        cityListRef?.nextFocusLeftId = pbId
        primaryButton?.let { pb ->
            fun setDown(v: View) {
                if (v.isFocusable && v !== pb) v.nextFocusDownId = pb.id
                if (v is ViewGroup) for (i in 0 until v.childCount) setDown(v.getChildAt(i))
            }
            setDown(bodyPanel)
        }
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

    private fun addInfoRow(container: LinearLayout, label: String, value: String, marginTop: Int = 10) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(110, 30, 41, 59))
                setStroke(dp(1), Color.argb(55, 148, 163, 184))
            }
            setPadding(dp(14), dp(11), dp(14), dp(11))
        }
        val l = TextView(this).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(226, 232, 240))
        }
        val v = TextView(this).apply {
            text = value
            textSize = 13f
            setTextColor(Color.rgb(148, 226, 250))
            gravity = Gravity.END
        }
        row.addView(l, LinearLayout.LayoutParams(WRAP, WRAP))
        row.addView(v, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(12) })
        container.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(marginTop) })
    }

    private fun buildWelcomeStep() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val infoGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val items = listOf(
            "📍  موقعك ومدينتك",
            "⚽  فريقك المفضل",
            "📰  مصادر الأخبار",
            "🗂️  التبويبات الظاهرة"
        )
        var row: LinearLayout? = null
        for ((idx, title) in items.withIndex()) {
            if (idx % 2 == 0) {
                val newRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                row = newRow
                infoGrid.addView(newRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = if (idx == 0) 0 else dp(8) })
            }
            val card = TextView(this).apply {
                text = title
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(226, 232, 240))
                setPadding(dp(12), dp(16), dp(12), dp(16))
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(Color.argb(120, 30, 41, 59))
                    setStroke(dp(1), Color.argb(60, 148, 163, 184))
                }
                isFocusable = false
            }
            row?.addView(card, LinearLayout.LayoutParams(0, WRAP, 1f).apply {
                marginEnd = dp(4)
                marginStart = dp(4)
            })
        }
        content.addView(infoGrid, LinearLayout.LayoutParams(MATCH, WRAP))

        val hint = TextView(this).apply {
            text = "يمكنك الضغط على «لاحقاً» لإكمال الإعداد من قائمة الإعدادات لاحقاً، أو «البدء بالإعدادات الافتراضية» للانتقال مباشرة إلى الشاشة الرئيسية."
            textSize = 13f
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(0, dp(16), 0, 0)
        }
        content.addView(hint, LinearLayout.LayoutParams(MATCH, WRAP))
        bodyPanel.addView(content, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.CENTER_VERTICAL))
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
                layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46))
                setTextColor(Color.rgb(226, 232, 240))
                isSoundEffectsEnabled = false
            }
            val c = getItem(position)
            if (c == null) {
                tv.text = ""
                return tv
            }
            val selected = c.code == loc.countryCode
            tv.text = (if (selected) "✓  " else "     ") + c.name
            tv.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tv.setTextColor(if (selected) Color.rgb(125, 211, 252) else Color.rgb(226, 232, 240))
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
                layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46))
                setTextColor(Color.rgb(226, 232, 240))
                isSoundEffectsEnabled = false
            }
            val c = getItem(position)
            if (c == null) {
                tv.text = ""
                return tv
            }
            val selected = c.id == loc.cityId
            tv.text = (if (selected) "✓  " else "     ") + c.name
            tv.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tv.setTextColor(if (selected) Color.rgb(125, 211, 252) else Color.rgb(226, 232, 240))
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

    private fun buildLocationStep() {
        if (!dataReady || countries.isEmpty()) {
            showLoading()
            return
        }
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        wrap.addView(row, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val countryCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, MATCH, 0.9f).apply { marginEnd = dp(14) }
        }
        val cityCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, MATCH, 1.1f)
        }

        val countryLabel = TextView(this).apply {
            text = "الدولة"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(dp(4), 0, dp(4), dp(6))
        }
        val cityTitle = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(dp(4), 0, dp(4), dp(6))
        }
        val countryList = styledListView()
        val cityList = styledListView()
        countryListRef = countryList
        cityListRef = cityList
        countryList.nextFocusLeftId = cityList.id
        countryList.nextFocusRightId = cityList.id
        cityList.nextFocusLeftId = countryList.id
        cityList.nextFocusRightId = countryList.id
        countryCol.addView(countryLabel)
        countryCol.addView(countryList, LinearLayout.LayoutParams(MATCH, 0, 1f))
        cityCol.addView(cityTitle)
        cityCol.addView(cityList, LinearLayout.LayoutParams(MATCH, 0, 1f))
        row.addView(countryCol)
        row.addView(cityCol)

        val status = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(125, 211, 252))
            setPadding(dp(4), dp(8), dp(4), 0)
        }
        wrap.addView(status, LinearLayout.LayoutParams(MATCH, WRAP))
        bodyPanel.addView(wrap, FrameLayout.LayoutParams(MATCH, MATCH))

        fun updateStatus() {
            status.text = "الموقع الحالي: ${loc.cityName} · ${loc.countryName}"
        }
        fun citiesFor(code: String): List<City> = (citiesByCountry[code] ?: emptyList()).toList()

        var displayedCities: List<City> = citiesFor(loc.countryCode)
        val countryAdapter = CountryAdapter(countries)
        val cityAdapter = CityAdapter(displayedCities)
        countryList.adapter = countryAdapter
        cityList.adapter = cityAdapter
        cityTitle.text = "المدينة (${displayedCities.size} مدينة)"

        val cIdx = countries.indexOfFirst { it.code == loc.countryCode }.coerceAtLeast(0)
        countryList.setSelection(cIdx)
        val ciIdx = displayedCities.indexOfFirst { it.id == loc.cityId }
        if (ciIdx >= 0) cityList.setSelection(ciIdx)
        updateStatus()
        firstFocusTarget = countryList

        countryList.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val country = countries.getOrNull(position) ?: return@OnItemClickListener
            val list = citiesFor(country.code)
            displayedCities = list
            val keep = list.firstOrNull { it.id == loc.cityId && country.code == loc.countryCode }
                ?: list.firstOrNull()
            if (keep != null) {
                val cityTz = if (keep.timeZone.isNotBlank()) keep.timeZone else country.timeZone
                loc = LocData(
                    countryCode = country.code,
                    countryName = country.name,
                    cityId = keep.id,
                    cityName = keep.name,
                    lat = keep.lat,
                    lon = keep.lon,
                    timeZone = cityTz,
                    method = country.method,
                    gl = country.gl,
                    ceid = country.ceid
                )
            } else {
                loc = loc.copy(countryCode = country.code, countryName = country.name)
            }
            cityAdapter.clear()
            cityAdapter.addAll(displayedCities)
            cityAdapter.notifyDataSetChanged()
            cityTitle.text = "المدينة (${displayedCities.size} مدينة)"
            cityList.setSelection(0)
            countryAdapter.notifyDataSetChanged()
            updateStatus()
            persistAll(false)
            root.post { primaryButton?.requestFocus() }
        }

        cityList.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val city = displayedCities.getOrNull(position) ?: return@OnItemClickListener
            val country = countries.firstOrNull { it.code == loc.countryCode }
            val cityTz = if (city.timeZone.isNotBlank()) city.timeZone else (country?.timeZone ?: loc.timeZone)
            loc = loc.copy(
                cityId = city.id,
                cityName = city.name,
                lat = city.lat,
                lon = city.lon,
                timeZone = cityTz,
                countryName = country?.name ?: loc.countryName,
                method = country?.method ?: loc.method,
                gl = country?.gl ?: loc.gl,
                ceid = country?.ceid ?: loc.ceid
            )
            cityAdapter.notifyDataSetChanged()
            updateStatus()
            persistAll(false)
            root.post { primaryButton?.requestFocus() }
        }
    }

    private fun addChipRows(container: LinearLayout, items: List<ChipItem>, columns: Int, onPick: (Int) -> Unit) {
        var row: LinearLayout? = null
        for (i in items.indices) {
            if (i % columns == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                container.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                    topMargin = if (i == 0) 0 else dp(6)
                })
            }
            val item = items[i]
            val chip = makeChip(item.text, item.selected)
            chip.tag = item.tag
            if (pendingFocusTag != null && pendingFocusTag == item.tag) {
                firstFocusTarget = chip
            } else if (firstFocusTarget == null) {
                firstFocusTarget = chip
            }
            chip.setOnClickListener { onPick(i) }
            row?.addView(chip, LinearLayout.LayoutParams(0, WRAP, 1f).apply {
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

    private fun buildTeamStep() {
        if (!dataReady || (localTeamsByCountry.isEmpty() && internationalClubs.isEmpty())) {
            showLoading()
            return
        }
        val teams = teamsForCurrentCountry()
        val (sv, content) = scrollBody()
        val title = TextView(this).apply {
            text = "اختر فريقك المفضل"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(226, 232, 240))
        }
        content.addView(title, LinearLayout.LayoutParams(MATCH, WRAP))
        val items = teams.map { ChipItem(it, it == favoriteTeam, "team:$it") }
        addChipRows(content, items, 2) { idx ->
            val picked = teams.getOrNull(idx) ?: return@addChipRows
            favoriteTeam = picked
            pendingFocusTag = null
            persistAll(false)
            renderStep()
            root.post { primaryButton?.requestFocus() }
        }
        val hint = TextView(this).apply {
            text = "المختار حالياً: $favoriteTeam"
            textSize = 13f
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(0, dp(12), 0, 0)
        }
        content.addView(hint, LinearLayout.LayoutParams(MATCH, WRAP))
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun sourceLabel(group: String, id: String, name: String): String {
        return if (id == "city_local") "أخبار ${loc.cityName}" else name
    }

    private fun buildSourcesStep() {
        if (!dataReady || newsCatalog.isEmpty()) {
            showLoading()
            return
        }
        val (sv, content) = scrollBody()
        val groupTitles = mapOf(
            "worldNews" to "مصادر الأخبار العالمية",
            "localNews" to "مصادر الأخبار المحلية (${loc.cityName})",
            "techNews" to "مصادر الأخبار التقنية"
        )
        for (g in SOURCE_GROUPS) {
            val cat = newsCatalog[g] ?: continue
            val active = selectedSources[g] ?: mutableListOf()
            val title = TextView(this).apply {
                text = groupTitles[g] ?: g
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(226, 232, 240))
                setPadding(0, if (g == SOURCE_GROUPS.first()) 0 else dp(12), 0, dp(6))
            }
            content.addView(title, LinearLayout.LayoutParams(MATCH, WRAP))
            val items = cat.map { (id, name) ->
                ChipItem(sourceLabel(g, id, name), active.contains(id), "src:$g:$id")
            }
            addChipRows(content, items, 2) { idx ->
                val (id, _) = cat.getOrNull(idx) ?: return@addChipRows
                val cur = selectedSources.getOrPut(g) { mutableListOf() }
                if (cur.contains(id)) {
                    if (cur.size <= 1) {
                        Toast.makeText(this, "يجب إبقاء مصدر واحد على الأقل لكل تبويب", Toast.LENGTH_SHORT).show()
                        return@addChipRows
                    }
                    cur.remove(id)
                } else {
                    cur.add(id)
                }
                pendingFocusTag = null
                persistAll(false)
                renderStep()
                root.post { primaryButton?.requestFocus() }
            }
        }
        val hint = TextView(this).apply {
            text = "المختار: ${totalSelectedSources()} مصدر · يجب إبقاء مصدر واحد على الأقل لكل تبويب."
            textSize = 13f
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(0, dp(12), 0, 0)
        }
        content.addView(hint, LinearLayout.LayoutParams(MATCH, WRAP))
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun tabLabel(key: String): String =
        ALL_TABS.firstOrNull { it.first == key }?.second ?: key

    private fun buildTabsStep() {
        val (sv, content) = scrollBody()
        val title = TextView(this).apply {
            text = "التبويبات التي تظهر في البطاقة (${enabledTabs.size} من ${ALL_TABS.size})"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(226, 232, 240))
        }
        content.addView(title, LinearLayout.LayoutParams(MATCH, WRAP))
        val items = ALL_TABS.map { (key, label) ->
            ChipItem(label, enabledTabs.contains(key), "tab:$key")
        }
        addChipRows(content, items, 2) { idx ->
            val (key, _) = ALL_TABS.getOrNull(idx) ?: return@addChipRows
            if (enabledTabs.contains(key)) {
                if (enabledTabs.size <= 1) {
                    Toast.makeText(this, "يجب إبقاء تبويب واحد على الأقل مفعّلاً", Toast.LENGTH_SHORT).show()
                    return@addChipRows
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
        val hint = TextView(this).apply {
            text = "يمكنك إعادة ترتيب التبويبات لاحقاً من قسم «البطاقة والتبويبات»."
            textSize = 13f
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(0, dp(12), 0, 0)
        }
        content.addView(hint, LinearLayout.LayoutParams(MATCH, WRAP))
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun buildSummaryStep() {
        val (sv, content) = scrollBody()
        val notifEnabled = SettingsStore.getBooleanSafely(prefs, "notificationsEnabled", true)
        val leadDays = SettingsStore.getIntSafely(prefs, "notifLeadDays", 1)
        val leadHours = SettingsStore.getIntSafely(prefs, "notifLeadHours", 0)
        addInfoRow(content, "📍 الموقع", "${loc.cityName} · ${loc.countryName}", marginTop = 0)
        addInfoRow(content, "⚽ الفريق المفضل", favoriteTeam)
        addInfoRow(content, "📰 مصادر الأخبار", "${totalSelectedSources()} مصدر مختار")
        addInfoRow(content, "🗂️ التبويبات الظاهرة", "${enabledTabs.size} تبويب")
        addInfoRow(
            content,
            "🔔 الإشعارات",
            if (!notifEnabled) "ملغاة — يمكن تفعيلها من الإعدادات"
            else "مفعّلة · قبل $leadDays يوم و $leadHours ساعة"
        )
        val hint = TextView(this).apply {
            text = "كل هذه الإعدادات قابلة للتعديل من قائمة الإعدادات، ويمكنك إعادة هذا المعالج من زر «✨ معالج الترحيب» أسفل قائمة الإعدادات."
            textSize = 13f
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(0, dp(14), 0, 0)
        }
        content.addView(hint, LinearLayout.LayoutParams(MATCH, WRAP))
        bodyPanel.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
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
