package com.wael.tvlauncher

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wael.tvlauncher.shared.NativeDataEngine
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors

class DetailActivity : Activity() {

    private data class TabDef(val id: String, val label: String)

    companion object {
        private val TABS = listOf(
            TabDef("prayer", "مواقيت الصلاة"),
            TabDef("imsakiyyah", "إمساكية رمضان"),
            TabDef("weather", "الطقس التفصيلي"),
            TabDef("news", "الأخبار"),
            TabDef("worldNews", "العالمية"),
            TabDef("localNews", "المحلية"),
            TabDef("techNews", "التقنية"),
            TabDef("standings", "الترتيب"),
            TabDef("matches", "المباريات"),
            TabDef("sacred", "قرآن وحديث"),
            TabDef("notes", "ملاحظات ومهام"),
            TabDef("birthdays", "أعياد ميلاد ووفاة"),
            TabDef("islamicEvents", "مناسبات إسلامية"),
            TabDef("nationalEvents", "مناسبات وطنية"),
            TabDef("globalEvents", "مناسبات عالمية")
        )
        private val ioExecutor = Executors.newSingleThreadExecutor()
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var pageBgColor: Int = Color.rgb(12, 17, 27)
    private var activeTabId: String = "prayer"

    private var visibleTabs: List<TabDef> = TABS
    private lateinit var tabScroll: HorizontalScrollView
    private lateinit var tabRow: LinearLayout
    private lateinit var tabDotsRow: LinearLayout
    private lateinit var detailProgressTrack: FrameLayout
    private lateinit var detailProgressFill: View
    private lateinit var contentScroll: ScrollView
    private lateinit var contentContainer: LinearLayout
    private val tabButtons = HashMap<String, TextView>()

    private var autoSwitchEnabled: Boolean = false
    private var autoSwitchMs: Long = 10_000L
    private var autoSwitchPausedByUser: Boolean = false
    private var autoSwitchAnim: ValueAnimator? = null
    private var autoSwitchFraction: Float = 0f
    private var resumeAutoRunnable: Runnable? = null

    private lateinit var chipIdleBg: GradientDrawable
    private lateinit var chipSelectedBg: GradientDrawable
    private lateinit var chipFocusedBg: GradientDrawable

    private val handler = Handler(Looper.getMainLooper())
    private var prayerTickRunnable: Runnable? = null
    private var focusScrollListener: android.view.ViewTreeObserver.OnGlobalFocusChangeListener? = null

    private var cachedNewsRoot: JSONObject? = null
    private var cachedSportsRoot: JSONObject? = null
    private var cachedMiscRoot: JSONObject? = null

    private var selectedLeagueId: String = "laliga"
    private var selectedMatchFilter: Int = 0 // 0=الكل, 1=مباشر/اليوم, 2=فريقي
    private var selectedNewsIdx: Int = 0
    private var sacredPairIdx: Int = 0
    private var draftBdDay: Int = 15
    private var draftBdMonth: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        val rawParam = intent.getStringExtra("panel")
            ?: intent.getStringExtra("type")
            ?: intent.getStringExtra("modal")
            ?: "prayer"

        when (rawParam) {
            "quran", "mushaf" -> {
                startActivity(Intent(this, QuranActivity::class.java).putExtra("accentColor", accentColor))
                finish()
                return
            }
            "hadith" -> {
                startActivity(Intent(this, HadithActivity::class.java).putExtra("accentColor", accentColor))
                finish()
                return
            }
            "adhkar" -> {
                startActivity(Intent(this, AdhkarActivity::class.java).putExtra("accentColor", accentColor))
                finish()
                return
            }
            "apps" -> {
                startActivity(Intent(this, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
                finish()
                return
            }
            "radio" -> {
                startActivity(
                    Intent(this, SettingsActivity::class.java)
                        .putExtra("accentColor", accentColor)
                        .putExtra("section", "radioWorship")
                )
                finish()
                return
            }
        }

        activeTabId = when (rawParam) {
            "prayers" -> "prayer"
            else -> if (TABS.any { it.id == rawParam }) rawParam else "prayer"
        }

        SettingsStore.ensureDefaults(this)
        pageBgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(pageBgColor)
        window.decorView.isSoundEffectsEnabled = false
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }

        val sp = SettingsStore.prefs(this)
        selectedLeagueId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LEAGUEID, "laliga").ifBlank { "laliga" }
        visibleTabs = resolveVisibleTabs(sp, rawParam)
        if (visibleTabs.none { it.id == activeTabId }) {
            activeTabId = visibleTabs.firstOrNull()?.id ?: "prayer"
        }
        autoSwitchEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_DETAILAUTOSWITCH, false)
        autoSwitchMs = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DETAILROTATESECONDS, 10).coerceIn(4, 120) * 1000L

        chipIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(170, 22, 29, 44))
            setStroke(dp(1), Color.rgb(48, 58, 79))
        }
        chipSelectedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(235, 33, 44, 65))
            setStroke(dp(1), accentColor)
        }
        chipFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
            setStroke(dp(1), Color.WHITE)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(pageBgColor)
            setPadding(dp(34), dp(20), dp(34), dp(20))
            isSoundEffectsEnabled = false
        }

        // Top header bar
        val headerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        val titleView = TextView(this).apply {
            text = "التفاصيل والمعلومات المباشرة"
            setTextColor(accentColor)
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
        }
        val closeBtn = makeActionBtn("✕ إغلاق") { finish() }
        headerBar.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerBar.addView(closeBtn)
        root.addView(headerBar)

        // Horizontal tab strip
        tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isSmoothScrollingEnabled = true
        }
        tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(8))
        }
        for (tab in visibleTabs) {
            val btn = TextView(this).apply {
                text = tab.label
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(14), dp(8), dp(14), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
                setOnFocusChangeListener { _, f ->
                    styleChip(this, f, tab.id == activeTabId)
                    if (f) tabScroll.smoothScrollTo((left - dp(120)).coerceAtLeast(0), 0)
                }
                setOnClickListener {
                    pauseAutoSwitchForInteraction()
                    switchTab(tab.id)
                }
            }
            tabButtons[tab.id] = btn
            tabRow.addView(btn)
        }
        tabScroll.addView(tabRow)
        root.addView(tabScroll)

        // Navigation dots + thin RTL progress bar underneath the tab strip
        val navMetaRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(8))
        }
        tabDotsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(5))
        }
        detailProgressTrack = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable().apply {
                setColor(Color.argb(38, 255, 255, 255))
                cornerRadius = dp(999).toFloat()
            }
            clipToOutline = true
        }
        detailProgressFill = View(this).apply {
            scaleX = 0f
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(
                    Color.argb(140, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                    accentColor
                )
                cornerRadius = dp(999).toFloat()
            }
            addOnLayoutChangeListener { v, left, _, right, _, _, _, _, _ ->
                val w = (right - left).toFloat()
                if (w > 0f) v.pivotX = w
            }
        }
        detailProgressTrack.addView(detailProgressFill, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        navMetaRow.addView(tabDotsRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        navMetaRow.addView(detailProgressTrack, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
        navMetaRow.visibility = if (visibleTabs.size > 1) View.VISIBLE else View.GONE
        detailProgressTrack.visibility = if (autoSwitchEnabled && visibleTabs.size > 1) View.VISIBLE else View.GONE
        root.addView(navMetaRow)

        // Scrollable detail content surface
        contentScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isSmoothScrollingEnabled = true
            isFocusable = false
            clipToPadding = false
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(230, 18, 24, 38))
                setStroke(dp(1), Color.argb(95, 255, 255, 255))
            }
            setPadding(dp(24), dp(18), dp(24), dp(42))
        }
        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipToPadding = false
            setPadding(0, 0, 0, dp(14))
        }
        contentScroll.addView(contentContainer)
        root.addView(contentScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val listener = android.view.ViewTreeObserver.OnGlobalFocusChangeListener { _, newFocus ->
            if (newFocus is EditText) {
                pauseAutoSwitchForInteraction(keepPaused = true)
            }
            if (newFocus != null && isInsideContent(newFocus)) {
                ensureContentChildVisible(newFocus)
            }
        }
        focusScrollListener = listener
        root.viewTreeObserver.addOnGlobalFocusChangeListener(listener)

        setContentView(root)
        switchTab(activeTabId, focusTab = true)
    }

    private fun resolveVisibleTabs(sp: android.content.SharedPreferences, requestedId: String): List<TabDef> {
        val byId = TABS.associateBy { it.id }
        val orderRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DETAILTABSORDER, "")
        val enabledRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DETAILTABSENABLED, "")
        val orderIds = parseStringListPref(orderRaw).filter { byId.containsKey(it) }
        val enabledIds = parseStringListPref(enabledRaw).filter { byId.containsKey(it) }.toSet()
        val ordered = ArrayList<TabDef>()
        for (id in orderIds) byId[id]?.let { if (!ordered.contains(it)) ordered.add(it) }
        for (t in TABS) if (!ordered.contains(t)) ordered.add(t)
        val filtered = if (enabledIds.isNotEmpty()) {
            ordered.filter { it.id in enabledIds }.ifEmpty { ordered }
        } else {
            ordered
        }
        return if (requestedId.isNotBlank() && byId.containsKey(requestedId) && filtered.none { it.id == requestedId }) {
            listOfNotNull(byId[requestedId]) + filtered
        } else {
            filtered
        }
    }

    private fun parseStringListPref(raw: String): List<String> {
        val t = raw.trim()
        if (!t.startsWith("[")) return emptyList()
        return try {
            val arr = JSONArray(t)
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun renderTabDots() {
        if (!::tabDotsRow.isInitialized) return
        tabDotsRow.removeAllViews()
        if (visibleTabs.size <= 1) return
        for (tab in visibleTabs) {
            val active = tab.id == activeTabId
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (active) accentColor else Color.argb(95, 255, 255, 255))
                }
            }
            tabDotsRow.addView(dot, LinearLayout.LayoutParams(dp(if (active) 7 else 5), dp(if (active) 7 else 5)).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            })
        }
    }

    private fun restartAutoSwitchProgress() {
        autoSwitchAnim?.cancel()
        autoSwitchFraction = 0f
        if (::detailProgressFill.isInitialized) detailProgressFill.scaleX = 0f
        if (!autoSwitchEnabled || visibleTabs.size <= 1 || autoSwitchPausedByUser) return
        val anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = autoSwitchMs
            interpolator = LinearInterpolator()
            addUpdateListener { va ->
                val f = va.animatedValue as Float
                autoSwitchFraction = f
                if (::detailProgressFill.isInitialized) {
                    if (detailProgressFill.width > 0) detailProgressFill.pivotX = detailProgressFill.width.toFloat()
                    detailProgressFill.scaleX = f
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationStart(animation: Animator) { cancelled = false }
                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled && autoSwitchEnabled && !autoSwitchPausedByUser && !isFinishing) {
                        val idx = visibleTabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
                        val next = (idx + 1) % visibleTabs.size
                        switchTab(visibleTabs[next].id, focusTab = false)
                    }
                }
            })
        }
        autoSwitchAnim = anim
        anim.start()
    }

    private fun pauseAutoSwitchForInteraction(keepPaused: Boolean = false) {
        if (!autoSwitchEnabled) return
        autoSwitchPausedByUser = true
        autoSwitchAnim?.cancel()
        resumeAutoRunnable?.let { handler.removeCallbacks(it) }
        resumeAutoRunnable = null
        if (!keepPaused && currentFocus !is EditText) {
            val r = Runnable {
                if (!isFinishing && currentFocus !is EditText && autoSwitchEnabled) {
                    autoSwitchPausedByUser = false
                    restartAutoSwitchProgress()
                }
            }
            resumeAutoRunnable = r
            handler.postDelayed(r, 15_000L)
        }
    }

    private fun switchTab(tabId: String, focusTab: Boolean = false) {
        activeTabId = tabId
        stopPrayerTicker()
        for (tab in visibleTabs) {
            tabButtons[tab.id]?.let { btn ->
                styleChip(btn, btn.hasFocus(), tab.id == activeTabId)
                if (focusTab && tab.id == activeTabId) {
                    btn.post {
                        btn.requestFocus()
                        tabScroll.smoothScrollTo((btn.left - dp(120)).coerceAtLeast(0), 0)
                    }
                }
            }
        }
        renderTabDots()
        contentContainer.removeAllViews()
        contentScroll.scrollTo(0, 0)
        restartAutoSwitchProgress()
        when (tabId) {
            "prayer" -> renderPrayerPanel()
            "imsakiyyah" -> renderImsakiyyahPanel()
            "weather" -> renderWeatherPanel()
            "news", "worldNews", "localNews", "techNews" -> renderNewsPanel(tabId)
            "standings" -> renderStandingsPanel()
            "matches" -> renderMatchesPanel()
            "sacred" -> renderSacredPanel()
            "notes" -> renderNotesPanel()
            "birthdays" -> renderBirthdaysPanel()
            "islamicEvents" -> renderEventsPanel("islamic")
            "nationalEvents" -> renderEventsPanel("national")
            "globalEvents" -> renderEventsPanel("global")
        }
    }

    private fun renderPrayerPanel() {
        val sp = SettingsStore.prefs(this)
        val locObj = readLocationJson()
        val cityName = locObj.optString("cityName", "أريحا")
        val countryName = locObj.optString("countryName", "فلسطين")
        val lat = locObj.optDouble("lat", 31.8667)
        val lon = locObj.optDouble("lon", 35.45)
        val tzId = locObj.optString("timeZone", "Asia/Hebron")
        val method = resolvePrayerMethod(locObj.optInt("method", 4))
        val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val use24h = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)

        val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, method, System.currentTimeMillis(), offsets)
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val cal = Calendar.getInstance(tz)
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val validYear = cal.get(Calendar.YEAR) >= 2025
        val nextPrayer = if (!validYear) null else prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMin } ?: prayers.firstOrNull { it.id == "fajr" }

        val heroCard = makeGlassCard()
        val locTitle = TextView(this).apply {
            text = "📍 $cityName — $countryName   •   ${PrayerTimeCalculator.hijriArabicToday(tzId)}"
            setTextColor(accentColor)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        }
        val countdownView = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(4))
        }
        val updateCountdown = {
            val cNow = Calendar.getInstance(tz)
            val curSec = cNow.get(Calendar.HOUR_OF_DAY) * 3600 + cNow.get(Calendar.MINUTE) * 60 + cNow.get(Calendar.SECOND)
            if (nextPrayer != null) {
                var diff = nextPrayer.minutes * 60 - curSec
                if (diff < 0) diff += 86400
                val h = diff / 3600
                val m = (diff % 3600) / 60
                val s = diff % 60
                countdownView.text = "متبقي على أذان ${nextPrayer.name}: ${String.format(Locale.US, "%02d:%02d:%02d", h, m, s)}"
            } else if (!validYear) {
                countdownView.text = "جاري مزامنة الوقت..."
            }
        }
        updateCountdown()
        heroCard.addView(locTitle)
        heroCard.addView(countdownView)
        makeCardFocusable(heroCard, titleViews = listOf(countdownView), subViews = listOf(locTitle))
        contentContainer.addView(heroCard)

        // Schedule prayer countdown tick
        val r = object : Runnable {
            override fun run() {
                if (activeTabId == "prayer" && !isFinishing) {
                    updateCountdown()
                    handler.postDelayed(this, 1000L)
                }
            }
        }
        prayerTickRunnable = r
        handler.postDelayed(r, 1000L)

        // 6-prayer rows
        for (p in prayers) {
            val isNext = p.id == nextPrayer?.id
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isFocusable = true
                isFocusableInTouchMode = true
                isSoundEffectsEnabled = false
                setPadding(dp(18), dp(14), dp(18), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }
            val nameTv = TextView(this).apply {
                text = if (isNext) "🕌 ${p.name} (القادمة)" else p.name
                textSize = 18f
                typeface = if (isNext) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val timeStr = if (use24h) {
                PrayerTimeCalculator.formatArabic24h(p.minutes / 60, p.minutes % 60)
            } else {
                PrayerTimeCalculator.formatArabic12h(p.minutes / 60, p.minutes % 60)
            }
            val timeTv = TextView(this).apply {
                text = timeStr
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.END
            }
            row.addView(nameTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(timeTv)
            styleListRow(row, nameTv, timeTv, focused = false, highlight = isNext)
            row.setOnFocusChangeListener { _, f -> styleListRow(row, nameTv, timeTv, f, isNext) }
            contentContainer.addView(row)
        }

        // Quick launch strip
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(16), 0, 0)
        }
        actions.addView(makeActionBtn("🔔 إعدادات الأذان والمواقيت") {
            startActivity(
                Intent(this, SettingsActivity::class.java)
                    .putExtra("accentColor", accentColor)
                    .putExtra("section", "radioWorship")
            )
        })
        actions.addView(makeActionBtn("📖 المصحف الشريف") {
            startActivity(Intent(this, QuranActivity::class.java).putExtra("accentColor", accentColor))
        })
        actions.addView(makeActionBtn("📿 الأذكار اليومية") {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra("accentColor", accentColor))
        })
        contentContainer.addView(actions)
    }


    private fun formatWeatherDayLabel(index: Int, isoDate: String): String {
        val cal = java.util.Calendar.getInstance()
        try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val d = sdf.parse(isoDate)
            if (d != null) cal.time = d
        } catch (_: Throwable) { }
        val dayName = java.text.SimpleDateFormat("EEEE", java.util.Locale("ar")).format(cal.time)
        return when (index) {
            0 -> "اليوم ($dayName)"
            1 -> "غداً ($dayName)"
            else -> dayName
        }
    }

    private fun renderWeatherPanel() {
        val locObj = readLocationJson()
        val cityName = locObj.optString("cityName", "أريحا")
        val lat = locObj.optDouble("lat", 31.8667)
        val lon = locObj.optDouble("lon", 35.45)

        val spLive = getSharedPreferences("live_weather_cache", MODE_PRIVATE)
        val cachedJson = spLive.getString("weather_json", "") ?: ""
        val cached = try { if (cachedJson.startsWith("{")) JSONObject(cachedJson) else null } catch (_: Throwable) { null }

        if (cached != null) {
            bindWeatherJson(cityName, cached)
        } else {
            val loading = TextView(this).apply {
                text = "جاري جلب بيانات الطقس لمدينة $cityName..."
                setTextColor(Color.WHITE)
                textSize = 18f
                setPadding(dp(10), dp(20), dp(10), dp(20))
            }
            contentContainer.addView(loading)
        }

        ioExecutor.execute {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,weather_code" +
                    "&hourly=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=auto"
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 6000
                conn.readTimeout = 6000
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val obj = JSONObject(body)
                    spLive.edit().putString("weather_json", body).putLong("ts", System.currentTimeMillis()).apply()
                    if (!isFinishing && activeTabId == "weather") {
                        runOnUiThread {
                            contentContainer.removeAllViews()
                            bindWeatherJson(cityName, obj)
                        }
                    }
                }
                conn.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun weatherEmoji(code: Int, isDay: Int = 1): String = when (code) {
        0 -> if (isDay == 1) "☀️" else "🌙"
        1, 2 -> if (isDay == 1) "⛅" else "🌙"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
        71, 73, 75, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "⛅"
    }

    private fun formatHourLabel(isoTime: String): String {
        val tIdx = isoTime.indexOf('T')
        if (tIdx < 0) return isoTime
        val hh = isoTime.substring(tIdx + 1).take(2).toIntOrNull() ?: return isoTime
        return when {
            hh == 0 -> "12 ص"
            hh < 12 -> "$hh ص"
            hh == 12 -> "12 م"
            else -> "${hh - 12} م"
        }
    }

    private fun bindWeatherJson(cityName: String, root: JSONObject) {
        val current = root.optJSONObject("current")
        val temp = current?.optDouble("temperature_2m", 24.0) ?: 24.0
        val feels = current?.optDouble("apparent_temperature", temp) ?: temp
        val hum = current?.optInt("relative_humidity_2m", 45) ?: 45
        val wind = current?.optDouble("wind_speed_10m", 12.0) ?: 12.0
        val code = current?.optInt("weather_code", 1) ?: 1
        val currentTimePrefix = current?.optString("time", "")?.take(13) ?: ""

        val hero = makeGlassCard()
        hero.addView(TextView(this).apply {
            text = "${weatherEmoji(code, 1)} الطقس في $cityName — ${weatherLabel(code)}"
            setTextColor(accentColor)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        })
        hero.addView(TextView(this).apply {
            text = "${temp.toInt()}°C   (المحسوسة ${feels.toInt()}°)"
            setTextColor(Color.WHITE)
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(6))
        })
        hero.addView(TextView(this).apply {
            text = "الرطوبة: $hum%   •   سرعة الرياح: ${wind.toInt()} كم/س"
            setTextColor(Color.rgb(184, 198, 220))
            textSize = 15f
        })

        // Hourly forecast strip inside the first card
        val hourly = root.optJSONObject("hourly")
        val hTimes = hourly?.optJSONArray("time")
        val hTemps = hourly?.optJSONArray("temperature_2m")
        val hCodes = hourly?.optJSONArray("weather_code")
        val hDays = hourly?.optJSONArray("is_day")
        if (hTimes != null && hTemps != null && hTimes.length() > 0) {
            var startIdx = 0
            if (currentTimePrefix.isNotBlank()) {
                for (i in 0 until hTimes.length()) {
                    if (hTimes.optString(i, "").startsWith(currentTimePrefix)) {
                        startIdx = i
                        break
                    }
                }
            }
            val divider = View(this).apply {
                setBackgroundColor(Color.argb(48, 255, 255, 255))
            }
            hero.addView(divider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply {
                topMargin = dp(10)
                bottomMargin = dp(8)
            })
            hero.addView(TextView(this).apply {
                text = "توقعات الساعات القادمة"
                setTextColor(accentColor)
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 0, dp(6))
            })
            val hScroll = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                isFocusable = false
                isFocusableInTouchMode = false
            }
            val hRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val endIdx = (startIdx + 12).coerceAtMost(hTimes.length())
            for (i in startIdx until endIdx) {
                val hIso = hTimes.optString(i, "")
                val hTemp = hTemps.optDouble(i, temp).toInt()
                val hCode = hCodes?.optInt(i, code) ?: code
                val hIsDay = hDays?.optInt(i, 1) ?: 1
                val slot = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(11), dp(7), dp(11), dp(7))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(11).toFloat()
                        setColor(Color.argb(if (i == startIdx) 110 else 75, 18, 27, 46))
                        setStroke(
                            dp(1),
                            if (i == startIdx) accentColor else Color.argb(45, 255, 255, 255)
                        )
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(74), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = dp(8)
                    }
                }
                slot.addView(TextView(this).apply {
                    text = if (i == startIdx) "الآن" else formatHourLabel(hIso)
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(if (i == startIdx) accentColor else Color.rgb(192, 208, 228))
                    gravity = Gravity.CENTER
                })
                slot.addView(TextView(this).apply {
                    text = weatherEmoji(hCode, hIsDay)
                    textSize = 18f
                    gravity = Gravity.CENTER
                    setPadding(0, dp(3), 0, dp(2))
                })
                slot.addView(TextView(this).apply {
                    text = "${hTemp}°"
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                })
                hRow.addView(slot)
            }
            hScroll.addView(hRow)
            hero.addView(hScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        makeCardFocusable(hero)
        contentContainer.addView(hero)

        val daily = root.optJSONObject("daily")
        val times = daily?.optJSONArray("time")
        val maxArr = daily?.optJSONArray("temperature_2m_max")
        val minArr = daily?.optJSONArray("temperature_2m_min")
        val codeArr = daily?.optJSONArray("weather_code")

        if (times != null && maxArr != null && minArr != null) {
            contentContainer.addView(sectionHeader("توقعات الأيام القادمة"))
            for (i in 0 until times.length().coerceAtMost(7)) {
                val row = makeGlassCard(marginTopDp = 8)
                row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL
                val isoDate = times.optString(i)
                val dayLabel = formatWeatherDayLabel(i, isoDate)
                val dayTv = TextView(this).apply {
                    text = dayLabel
                    setTextColor(Color.WHITE)
                    textSize = 16f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val dateTv = TextView(this).apply {
                    text = isoDate
                    setTextColor(Color.rgb(150, 165, 190))
                    textSize = 11f
                }
                val descTv = TextView(this).apply {
                    text = weatherLabel(codeArr?.optInt(i, 1) ?: 1)
                    setTextColor(Color.rgb(184, 198, 220))
                    textSize = 15f
                    gravity = Gravity.CENTER
                }
                val rangeTv = TextView(this).apply {
                    text = "العظمى ${maxArr.optDouble(i).toInt()}° / الصغرى ${minArr.optDouble(i).toInt()}°"
                    setTextColor(accentColor)
                    textSize = 16f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.END
                }
                row.addView(dayTv, LinearLayout.LayoutParams(dp(150), ViewGroup.LayoutParams.WRAP_CONTENT))
                row.addView(dateTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
                row.addView(descTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(rangeTv)
                makeCardFocusable(row, titleViews = listOf(dayTv), accentViews = listOf(rangeTv), subViews = listOf(descTv))
                contentContainer.addView(row)
            }
        }
    }

    private fun renderNewsPanel(tabId: String) {
        val root = loadMiscAsset("data/main/news.json") { cachedNewsRoot } ?: run {
            cachedNewsRoot = readAssetJson("data/main/news.json")
            cachedNewsRoot
        }
        val categories = root?.optJSONArray("NEWS_CATEGORIES") ?: JSONArray()
        val matchedItems = ArrayList<JSONObject>()

        val targetId = when (tabId) {
            "worldNews" -> "world"
            "localNews" -> "palestine"
            "techNews" -> "tech"
            else -> ""
        }

        for (i in 0 until categories.length()) {
            val cat = categories.optJSONObject(i) ?: continue
            val id = cat.optString("id", "")
            val label = cat.optString("label", "")
            val match = targetId.isBlank() || id == targetId ||
                (tabId == "localNews" && (id == "local" || id == "palestine")) ||
                (tabId == "worldNews" && (id.contains("world") || id.contains("arab"))) ||
                (tabId == "techNews" && id.contains("tech"))
            if (match) {
                val arr = cat.optJSONArray("items") ?: continue
                for (j in 0 until arr.length()) {
                    val item = arr.optJSONObject(j) ?: continue
                    val copy = JSONObject(item.toString())
                    copy.put("_category", label)
                    matchedItems.add(copy)
                }
            }
        }
        if (matchedItems.isEmpty()) {
            for (i in 0 until categories.length()) {
                val cat = categories.optJSONObject(i) ?: continue
                val arr = cat.optJSONArray("items") ?: continue
                for (j in 0 until arr.length()) {
                    matchedItems.add(arr.optJSONObject(j) ?: continue)
                }
            }
        }

        if (matchedItems.isEmpty()) {
            contentContainer.addView(emptyCard("لا توجد أخبار محملة حالياً."))
            return
        }

        selectedNewsIdx = selectedNewsIdx.coerceIn(0, matchedItems.lastIndex)
        val split = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val readerCard = makeGlassCard(marginTopDp = 0)
        val readerCat = TextView(this).apply {
            setTextColor(accentColor)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        val readerTitle = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(6))
        }
        val readerMeta = TextView(this).apply {
            setTextColor(Color.rgb(160, 174, 198))
            textSize = 13.5f
            setPadding(0, 0, 0, dp(12))
        }
        val readerBody = TextView(this).apply {
            setTextColor(Color.rgb(228, 236, 248))
            textSize = 16.5f
            setLineSpacing(0f, 1.45f)
        }
        readerCard.addView(readerCat)
        readerCard.addView(readerTitle)
        readerCard.addView(readerMeta)
        readerCard.addView(readerBody)
        makeCardFocusable(readerCard, titleViews = listOf(readerTitle, readerBody), accentViews = listOf(readerCat), subViews = listOf(readerMeta))

        fun bindArticle(idx: Int) {
            selectedNewsIdx = idx
            val obj = matchedItems[idx]
            readerCat.text = obj.optString("_category", "أخبار").ifBlank { "أخبار" }
            readerTitle.text = obj.optString("headline", "")
            readerMeta.text = "${obj.optString("source", "")}  •  ${obj.optString("time", "")}  •  ${obj.optString("readTime", "")}"
            val sb = StringBuilder(obj.optString("summary", ""))
            val bullets = obj.optJSONArray("bullets")
            if (bullets != null && bullets.length() > 0) {
                sb.append("\n\n")
                for (b in 0 until bullets.length()) {
                    sb.append("• ").append(bullets.optString(b)).append("\n")
                }
            }
            readerBody.text = sb.toString().trim()
        }

        for ((idx, item) in matchedItems.withIndex()) {
            val row = TextView(this).apply {
                text = item.optString("headline", "")
                textSize = 14.5f
                maxLines = 2
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(14), dp(11), dp(14), dp(11))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
                styleChip(this, focused = false, selected = (idx == selectedNewsIdx))
                setOnFocusChangeListener { _, f ->
                    styleChip(this, f, idx == selectedNewsIdx)
                    if (f) bindArticle(idx)
                }
                setOnClickListener { bindArticle(idx) }
            }
            listCol.addView(row)
        }
        bindArticle(selectedNewsIdx)

        split.addView(listCol, LinearLayout.LayoutParams(dp(370), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(18) })
        split.addView(readerCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        contentContainer.addView(split)
    }

    private fun renderStandingsPanel() {
        val sportsRoot = cachedSportsRoot ?: readAssetJson("data/main/sports.json").also { cachedSportsRoot = it }
        if (sportsRoot == null) {
            contentContainer.addView(emptyCard("تعذّر تحميل بيانات الدوريات."))
            return
        }
        val favTeam = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_FAVORITETEAM, "برشلونة")
        val leaguesObj = sportsRoot.optJSONObject("LEAGUES") ?: JSONObject()
        val keys = leaguesObj.keys().asSequence().toList()
        if (keys.isEmpty()) {
            contentContainer.addView(emptyCard("لا تتوفر جداول ترتيب حالياً."))
            return
        }
        if (!leaguesObj.has(selectedLeagueId)) selectedLeagueId = keys.first()

        val leagueBar = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val barInner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(14))
        }
        for (lid in keys) {
            val lObj = leaguesObj.optJSONObject(lid) ?: continue
            val chip = makeSelectableChip(lObj.optString("name", lid), lid == selectedLeagueId) {
                selectedLeagueId = lid
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_LEAGUEID to lid), broadcast = true)
                switchTab("standings")
            }
            barInner.addView(chip)
        }
        leagueBar.addView(barInner)
        contentContainer.addView(leagueBar)

        val standings = leaguesObj.optJSONObject(selectedLeagueId)?.optJSONArray("standings") ?: JSONArray()
        for (i in 0 until standings.length()) {
            val st = standings.optJSONObject(i) ?: continue
            val team = st.optString("team", "")
            val isFav = favTeam.isNotBlank() && team.contains(favTeam)
            val row = makeGlassCard(marginTopDp = 6)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.isFocusable = true
            row.isFocusableInTouchMode = true
            row.isSoundEffectsEnabled = false

            val leftTv = TextView(this).apply {
                text = "${st.optInt("rank", i + 1)}.  ${if (isFav) "★ " else ""}$team"
                textSize = 16f
                typeface = if (isFav) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val rightTv = TextView(this).apply {
                text = "لعب ${st.optInt("played")}  |  ف ${st.optInt("won")}  ت ${st.optInt("draw")}  خ ${st.optInt("lost")}  |  فارق ${st.optString("gd", "0")}  |  ${st.optInt("points")} نقطة"
                textSize = 14.5f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.END
            }
            row.addView(leftTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(rightTv)
            styleListRow(row, leftTv, rightTv, focused = false, highlight = isFav)
            row.setOnFocusChangeListener { _, f -> styleListRow(row, leftTv, rightTv, f, isFav) }
            contentContainer.addView(row)
        }
    }

    private fun renderMatchesPanel() {
        val sportsRoot = cachedSportsRoot ?: readAssetJson("data/main/sports.json").also { cachedSportsRoot = it }
        val matches = sportsRoot?.optJSONArray("UPCOMING_MATCHES") ?: JSONArray()
        val favTeam = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_FAVORITETEAM, "")

        val filterBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(14))
        }
        val filters = listOf("جميع المباريات", "مباشر واليوم", "مباريات فريقي")
        for ((idx, label) in filters.withIndex()) {
            filterBar.addView(makeSelectableChip(label, selectedMatchFilter == idx) {
                selectedMatchFilter = idx
                switchTab("matches")
            })
        }
        contentContainer.addView(filterBar)

        var rendered = 0
        for (i in 0 until matches.length()) {
            val m = matches.optJSONObject(i) ?: continue
            val home = m.optString("home", "")
            val away = m.optString("away", "")
            val status = m.optString("status", "")
            val keep = when (selectedMatchFilter) {
                1 -> status.contains("مباشر") || status.contains("اليوم") || m.optString("displayTime").contains("اليوم")
                2 -> favTeam.isNotBlank() && (home.contains(favTeam) || away.contains(favTeam))
                else -> true
            }
            if (!keep) continue
            rendered++

            val card = makeGlassCard(marginTopDp = 8)
            card.isFocusable = true
            card.isFocusableInTouchMode = true
            card.isSoundEffectsEnabled = false

            val titleTv = TextView(this).apply {
                text = "⚽  $home  ×  $away"
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            }
            val metaTv = TextView(this).apply {
                text = "${m.optString("league")}  •  ${m.optString("scoreOrTime", m.optString("displayTime"))}  •  ${m.optString("status")}"
                textSize = 14.5f
                setTextColor(accentColor)
                setPadding(0, dp(4), 0, dp(2))
            }
            val extraTv = TextView(this).apply {
                text = "📺 ${m.optString("channel")}  |  🎙 ${m.optString("commentator")}  |  🏟 ${m.optString("stadium")}"
                textSize = 13.5f
                setTextColor(Color.rgb(184, 198, 220))
            }
            card.addView(titleTv)
            card.addView(metaTv)
            card.addView(extraTv)
            card.setOnFocusChangeListener { _, f ->
                card.background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(if (f) accentColor else Color.argb(205, 25, 34, 52))
                    setStroke(dp(1), if (f) Color.WHITE else Color.rgb(48, 58, 79))
                }
                val fg = if (f) Color.rgb(18, 24, 38) else Color.WHITE
                titleTv.setTextColor(fg)
                metaTv.setTextColor(if (f) Color.rgb(18, 24, 38) else accentColor)
                extraTv.setTextColor(if (f) Color.rgb(24, 32, 48) else Color.rgb(184, 198, 220))
            }
            contentContainer.addView(card)
        }
        if (rendered == 0) {
            contentContainer.addView(emptyCard("لا توجد مباريات مطابقة لهذا التصفية."))
        }
    }

    private fun renderSacredPanel() {
        val allSacred = NativeDataEngine.getSnapshot(this).sacred
        val verses = allSacred.filter { it.kind.equals("quran", ignoreCase = true) }
        val hadiths = allSacred.filter { !it.kind.equals("quran", ignoreCase = true) }
        val activeVerse = if (verses.isNotEmpty()) verses[sacredPairIdx % verses.size] else null
        val activeHadith = if (hadiths.isNotEmpty()) hadiths[sacredPairIdx % hadiths.size] else null

        val card = makeGlassCard()
        val verseTextRaw = activeVerse?.text?.trim()?.takeIf { it.isNotBlank() }
            ?: "وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ"
        val verseDisplay = if (verseTextRaw.contains("﴿")) verseTextRaw else "﴿ $verseTextRaw ﴾"
        val verseTv = TextView(this).apply {
            text = verseDisplay
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.SERIF
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(8))
        }
        val tafsirBody = activeVerse?.explanation?.trim()?.takeIf { it.isNotBlank() }
            ?: "من يتق الله فيأخذ بأوامره ويجتنب نواهيه يجعل له مخرجاً من كل ضيق ويرزقه من حيث لا يحتسب."
        val verseRef = activeVerse?.reference?.trim()?.takeIf { it.isNotBlank() } ?: "سورة الطلاق · الآية ٢-٣"
        val tafsirTv = TextView(this).apply {
            text = "التفسير الميسّر: $tafsirBody  [$verseRef]"
            setTextColor(Color.rgb(184, 198, 220))
            textSize = 15f
            setLineSpacing(0f, 1.38f)
            gravity = Gravity.CENTER
        }
        card.addView(verseTv)
        card.addView(tafsirTv)
        makeCardFocusable(card, titleViews = listOf(verseTv), subViews = listOf(tafsirTv))
        contentContainer.addView(card)

        val hadithCard = makeGlassCard(marginTopDp = 12)
        val hadithTitle = TextView(this).apply {
            text = "الحديث المختار" + (activeHadith?.reference?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
            setTextColor(accentColor)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
        }
        val hadithTextRaw = activeHadith?.text?.trim()?.takeIf { it.isNotBlank() }
            ?: "«كَلِمَتانِ خَفِيفَتانِ على اللِّسانِ، ثَقِيلَتانِ في المِيزانِ، حَبِيبَتانِ إلى الرَّحْمَنِ: سُبْحانَ اللَّهِ وبِحَمْدِهِ، سُبْحانَ اللَّهِ العَظِيمِ»."
        val hadithDisplay = if (hadithTextRaw.contains("«")) hadithTextRaw else "«$hadithTextRaw»"
        val hadithBody = TextView(this).apply {
            text = hadithDisplay
            setTextColor(Color.WHITE)
            textSize = 17.5f
            setLineSpacing(0f, 1.42f)
            setPadding(0, dp(6), 0, dp(6))
        }
        val sharhText = activeHadith?.explanation?.trim().orEmpty()
        val sharhTv = if (sharhText.isNotBlank()) {
            TextView(this).apply {
                text = "الشرح: $sharhText"
                setTextColor(Color.rgb(184, 198, 220))
                textSize = 14.5f
                setLineSpacing(0f, 1.35f)
            }
        } else null
        hadithCard.addView(hadithTitle)
        hadithCard.addView(hadithBody)
        if (sharhTv != null) hadithCard.addView(sharhTv)
        makeCardFocusable(
            hadithCard,
            titleViews = listOf(hadithBody),
            subViews = if (sharhTv != null) listOf(sharhTv) else emptyList(),
            accentViews = listOf(hadithTitle)
        )
        contentContainer.addView(hadithCard)

        val quick = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(16), 0, 0)
        }
        quick.addView(makeActionBtn("🔄 آية وحديث آخر") {
            sacredPairIdx++
            contentContainer.removeAllViews()
            renderSacredPanel()
        })
        quick.addView(makeActionBtn("📖 فتح المصحف الشريف") {
            startActivity(Intent(this, QuranActivity::class.java).putExtra("accentColor", accentColor))
        })
        quick.addView(makeActionBtn("📜 موسوعة الحديث النبوي") {
            startActivity(Intent(this, HadithActivity::class.java).putExtra("accentColor", accentColor))
        })
        quick.addView(makeActionBtn("📿 أذكار الصباح والمساء") {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra("accentColor", accentColor))
        })
        contentContainer.addView(quick)
    }

    private fun renderNotesPanel() {
        val sp = SettingsStore.prefs(this)
        val raw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_NOTESTASKS, "[]")
        val arr = try { JSONArray(raw) } catch (_: Throwable) { JSONArray() }

        val addCard = makeGlassCard()
        addCard.addView(TextView(this).apply {
            text = "إضافة ملاحظة أو مهمة سريعة"
            setTextColor(accentColor)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        })
        val formRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val input = EditText(this).apply {
            hint = "اكتب المهمة أو الملاحظة هنا..."
            setHintTextColor(Color.rgb(138, 152, 176))
            setTextColor(Color.WHITE)
            textSize = 15f
            isSoundEffectsEnabled = false
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(220, 14, 20, 32))
                setStroke(dp(1), Color.rgb(52, 63, 84))
            }
        }
        val saveBtn = makeActionBtn("＋ إضافة") {
            val txt = input.text.toString().trim()
            if (txt.isNotEmpty()) {
                val item = JSONObject().apply {
                    put("id", "n-" + System.currentTimeMillis())
                    put("text", txt)
                    put("kind", "task")
                    put("done", false)
                }
                val updated = JSONArray()
                updated.put(item)
                for (i in 0 until arr.length()) updated.put(arr.opt(i))
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_NOTESTASKS to updated.toString()), broadcast = true)
                switchTab("notes")
            }
        }
        formRow.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) })
        formRow.addView(saveBtn)
        addCard.addView(formRow)
        contentContainer.addView(addCard)

        if (arr.length() == 0) {
            contentContainer.addView(emptyCard("لا توجد ملاحظات أو مهام مسجلة بعد.", marginTopDp = 12))
            return
        }

        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val done = o.optBoolean("done", false)
            val row = makeGlassCard(marginTopDp = 8)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val txtTv = TextView(this).apply {
                text = (if (done) "☑  " else "☐  ") + o.optString("text", "")
                setTextColor(if (done) Color.rgb(142, 160, 184) else Color.WHITE)
                textSize = 16f
            }
            val toggleBtn = makeActionBtn(if (done) "تراجع" else "✓ إنجاز") {
                o.put("done", !done)
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_NOTESTASKS to arr.toString()), broadcast = true)
                switchTab("notes")
            }
            val delBtn = makeActionBtn("حذف") {
                val updated = JSONArray()
                for (j in 0 until arr.length()) if (j != i) updated.put(arr.opt(j))
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_NOTESTASKS to updated.toString()), broadcast = true)
                switchTab("notes")
            }
            row.addView(txtTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) })
            row.addView(toggleBtn)
            row.addView(delBtn)
            contentContainer.addView(row)
        }
    }

    private fun renderBirthdaysPanel() {
        val sp = SettingsStore.prefs(this)
        val raw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_BIRTHDAYS, "[]")
        val arr = try { JSONArray(raw) } catch (_: Throwable) { JSONArray() }

        val addCard = makeGlassCard()
        addCard.addView(TextView(this).apply {
            text = "إضافة ذكرى أو عيد ميلاد عائلي"
            setTextColor(accentColor)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        })
        var draftType = "birthday"
        val typeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(8))
        }
        val yearInput = EditText(this).apply {
            hint = "السنة (اختياري)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setHintTextColor(Color.rgb(138, 152, 176))
            setTextColor(Color.WHITE)
            textSize = 14f
            isSoundEffectsEnabled = false
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(220, 14, 20, 32))
                setStroke(dp(1), Color.rgb(52, 63, 84))
            }
        }
        lateinit var btnBdType: TextView
        lateinit var btnMemType: TextView
        fun syncTypeStyle() {
            btnBdType.setTextColor(if (draftType == "birthday") accentColor else Color.rgb(190, 200, 218))
            btnMemType.setTextColor(if (draftType == "memorial") Color.rgb(203, 213, 225) else Color.rgb(148, 163, 184))
            yearInput.visibility = if (draftType == "memorial") View.VISIBLE else View.GONE
        }
        btnBdType = makeActionBtn("🎂 عيد ميلاد") {
            draftType = "birthday"
            syncTypeStyle()
        }
        btnMemType = makeActionBtn("🕯 تاريخ وفاة / ذكرى رحيل") {
            draftType = "memorial"
            syncTypeStyle()
        }
        typeRow.addView(btnBdType, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        typeRow.addView(btnMemType)
        addCard.addView(typeRow)

        val formRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val nameInput = EditText(this).apply {
            hint = "اسم الشخص أو المناسبة..."
            setHintTextColor(Color.rgb(138, 152, 176))
            setTextColor(Color.WHITE)
            textSize = 15f
            isSoundEffectsEnabled = false
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(220, 14, 20, 32))
                setStroke(dp(1), Color.rgb(52, 63, 84))
            }
        }
        val dayTv = makeActionBtn("اليوم: $draftBdDay") {
            draftBdDay = (draftBdDay % 31) + 1
            switchTab("birthdays")
        }
        val monthTv = makeActionBtn("الشهر: $draftBdMonth") {
            draftBdMonth = (draftBdMonth % 12) + 1
            switchTab("birthdays")
        }
        val saveBtn = makeActionBtn("＋ حفظ") {
            val nm = nameInput.text.toString().trim()
            if (nm.isNotEmpty()) {
                val yr = yearInput.text.toString().trim().toIntOrNull()
                val obj = JSONObject().apply {
                    put("id", (if (draftType == "memorial") "mem-" else "bd-") + System.currentTimeMillis())
                    put("name", nm)
                    put("day", draftBdDay)
                    put("month", draftBdMonth)
                    put("type", draftType)
                    if (yr != null && yr in 1800..2100) put("year", yr)
                }
                arr.put(obj)
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_BIRTHDAYS to arr.toString()), broadcast = true)
                switchTab("birthdays")
            }
        }
        formRow.addView(nameInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        formRow.addView(dayTv)
        formRow.addView(monthTv)
        formRow.addView(yearInput, LinearLayout.LayoutParams(dp(120), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) })
        formRow.addView(saveBtn)
        syncTypeStyle()
        addCard.addView(formRow)
        contentContainer.addView(addCard)

        if (arr.length() == 0) {
            contentContainer.addView(emptyCard("لا توجد مناسبات شخصية مضافة.", marginTopDp = 12))
            return
        }
        val curYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val row = makeGlassCard(marginTopDp = 8)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val isMem = o.optString("type", "birthday").lowercase(java.util.Locale.US).let { it == "memorial" || it == "death" }
            val nm = o.optString("name", "")
            val dd = o.optInt("day", 1)
            val mm = o.optInt("month", 1)
            val yr = o.optInt("year", 0)
            val displayLine = if (isMem) {
                val yrs = if (yr > 1800 && yr <= curYear) " — " + com.wael.tvlauncher.shared.NativeEventsHelper.formatYearsPassed(yr, curYear) else ""
                "🕯  ذكرى وفاة $nm  —  $dd / $mm$yrs"
            } else {
                "🎂  $nm  —  $dd / $mm"
            }
            val txt = TextView(this).apply {
                text = displayLine
                setTextColor(if (isMem) Color.rgb(203, 213, 225) else Color.WHITE)
                textSize = 16.5f
            }
            val delBtn = makeActionBtn("حذف") {
                val updated = JSONArray()
                for (j in 0 until arr.length()) if (j != i) updated.put(arr.opt(j))
                SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_BIRTHDAYS to updated.toString()), broadcast = true)
                switchTab("birthdays")
            }
            row.addView(txt, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(delBtn)
            contentContainer.addView(row)
        }
    }

    private fun renderEventsPanel(kind: String) {
        val misc = cachedMiscRoot ?: readAssetJson("data/main/misc.json").also { cachedMiscRoot = it }
        when (kind) {
            "islamic" -> {
                val arr = misc?.optJSONArray("ISLAMIC_OCCASIONS") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val card = makeGlassCard(marginTopDp = if (i == 0) 0 else 8)
                    card.orientation = LinearLayout.HORIZONTAL
                    card.gravity = Gravity.CENTER_VERTICAL
                    val tTv = TextView(this).apply {
                        text = "🌙  ${o.optString("name")}"
                        setTextColor(Color.WHITE)
                        textSize = 17f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    val dTv = TextView(this).apply {
                        text = "${o.optInt("hDay")} / شهر ${o.optInt("hMonth")} هـ"
                        setTextColor(accentColor)
                        textSize = 15.5f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    card.addView(tTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    card.addView(dTv)
                    makeCardFocusable(card, titleViews = listOf(tTv), accentViews = listOf(dTv))
                    contentContainer.addView(card)
                }
            }
            "national" -> {
                val loc = readLocationJson()
                val country = loc.optString("countryName", "فلسطين")
                val cc = loc.optString("countryCode", "PS")
                val items = when (cc) {
                    "SA" -> listOf("اليوم الوطني السعودي" to "23 سبتمبر", "يوم التأسيس" to "22 فبراير", "يوم العلم" to "11 مارس")
                    "JO" -> listOf("عيد الاستقلال الأردني" to "25 مايو", "يوم الكرامة" to "21 مارس", "يوم الجيش" to "10 يونيو")
                    "EG" -> listOf("عيد تحرير سيناء" to "25 أبريل", "ثورة 23 يوليو" to "23 يوليو", "نصر أكتوبر" to "6 أكتوبر")
                    else -> listOf("يوم الأرض" to "30 مارس", "يوم الطفل الفلسطيني" to "5 أبريل", "ذكرى إعلان الاستقلال" to "15 نوفمبر")
                }
                contentContainer.addView(sectionHeader("المناسبات الوطنية — $country"))
                for ((name, dt) in items) {
                    val card = makeGlassCard(marginTopDp = 8)
                    card.orientation = LinearLayout.HORIZONTAL
                    card.gravity = Gravity.CENTER_VERTICAL
                    val tTv = TextView(this).apply {
                        text = "🏛️  $name"
                        setTextColor(Color.WHITE)
                        textSize = 17f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    val dTv = TextView(this).apply {
                        text = dt
                        setTextColor(accentColor)
                        textSize = 15.5f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    card.addView(tTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    card.addView(dTv)
                    makeCardFocusable(card, titleViews = listOf(tTv), accentViews = listOf(dTv))
                    contentContainer.addView(card)
                }
            }
            else -> {
                val arr = misc?.optJSONArray("GLOBAL_OCCASIONS") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val card = makeGlassCard(marginTopDp = if (i == 0) 0 else 8)
                    card.orientation = LinearLayout.HORIZONTAL
                    card.gravity = Gravity.CENTER_VERTICAL
                    val tTv = TextView(this).apply {
                        text = "🌍  ${o.optString("name")}"
                        setTextColor(Color.WHITE)
                        textSize = 17f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    val dTv = TextView(this).apply {
                        text = "${o.optInt("gDay")} / ${o.optInt("gMonth")} م"
                        setTextColor(accentColor)
                        textSize = 15.5f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    card.addView(tTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    card.addView(dTv)
                    makeCardFocusable(card, titleViews = listOf(tTv), accentViews = listOf(dTv))
                    contentContainer.addView(card)
                }
            }
        }
    }

    private fun readLocationJson(): JSONObject {
        val raw = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_LOCATION, "")
        return try { JSONObject(raw) } catch (_: Throwable) { JSONObject() }
    }

    private fun resolvePrayerMethod(cityDefault: Int): Int {
        val methodStr = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_PRAYERMETHOD, "auto")
        return if (methodStr == "auto") cityDefault else methodStr.toIntOrNull() ?: cityDefault
    }

    private fun readAssetJson(path: String): JSONObject? {
        return try {
            val raw = assets.open(path).bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            JSONObject(raw)
        } catch (_: Throwable) {
            null
        }
    }

    private inline fun loadMiscAsset(path: String, cached: () -> JSONObject?): JSONObject? = cached() ?: readAssetJson(path)

    private fun weatherLabel(code: Int): String = when (code) {
        0 -> "سماء صافية"
        1, 2 -> "غائم جزئياً"
        3 -> "غائم"
        45, 48 -> "ضباب"
        51, 53, 55, 61, 63, 65 -> "أمطار"
        71, 73, 75 -> "ثلوج"
        80, 81, 82 -> "زخات مطرية"
        95, 96, 99 -> "عواصف رعدية"
        else -> "أجواء معتدلة"
    }

    private fun sectionHeader(label: String): TextView = TextView(this).apply {
        text = label
        setTextColor(accentColor)
        textSize = 16.5f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(12), 0, dp(4))
    }

    private fun emptyCard(label: String, marginTopDp: Int = 0): LinearLayout = makeGlassCard(marginTopDp).apply {
        addView(TextView(this@DetailActivity).apply {
            text = label
            setTextColor(Color.rgb(176, 189, 209))
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(22), dp(12), dp(22))
        })
    }

    private fun makeGlassCard(marginTopDp: Int = 0): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(Color.argb(205, 25, 34, 52))
            setStroke(dp(1), Color.rgb(48, 58, 79))
        }
        setPadding(dp(18), dp(14), dp(18), dp(14))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(marginTopDp) }
    }

    private fun makeActionBtn(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(15), dp(9), dp(15), dp(9))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleChip(this, f, false) }
            setOnClickListener { onClick() }
        }
    }

    private fun makeSelectableChip(label: String, selected: Boolean, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
            styleChip(this, focused = false, selected = selected)
            setOnFocusChangeListener { _, f -> styleChip(this, f, selected) }
            setOnClickListener { onClick() }
        }
    }

    private fun styleChip(tv: TextView, focused: Boolean, selected: Boolean) {
        val src = when {
            focused -> chipFocusedBg
            selected -> chipSelectedBg
            else -> chipIdleBg
        }
        tv.background = src.constantState?.newDrawable()?.mutate() ?: src
        tv.setTextColor(if (focused) Color.rgb(18, 24, 38) else if (selected) accentColor else Color.WHITE)
    }

    private fun styleListRow(
        row: LinearLayout,
        leftTv: TextView,
        rightTv: TextView,
        focused: Boolean,
        highlight: Boolean
    ) {
        row.background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(
                when {
                    focused -> accentColor
                    highlight -> Color.argb(230, 32, 46, 72)
                    else -> Color.argb(205, 25, 34, 52)
                }
            )
            setStroke(dp(1), if (focused) Color.WHITE else if (highlight) accentColor else Color.rgb(48, 58, 79))
        }
        leftTv.setTextColor(if (focused) Color.rgb(18, 24, 38) else if (highlight) accentColor else Color.WHITE)
        rightTv.setTextColor(if (focused) Color.rgb(22, 30, 46) else if (highlight) accentColor else Color.rgb(184, 198, 220))
    }

    private fun renderImsakiyyahPanel() {
        val sp = SettingsStore.prefs(this)
        val locObj = readLocationJson()
        val cityName = locObj.optString("cityName", "أريحا")
        val countryName = locObj.optString("countryName", "فلسطين")
        val lat = locObj.optDouble("lat", 31.8667)
        val lon = locObj.optDouble("lon", 35.45)
        val tzId = locObj.optString("timeZone", "Asia/Hebron")
        val methodStr = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYERMETHOD, "auto")
        val method = if (methodStr == "auto") locObj.optInt("method", 4) else methodStr.toIntOrNull() ?: 4
        val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val imsakOffset = SettingsStore.getIntSafely(sp, SettingsStore.KEY_IMSAKOFFSETMINUTES, 10)
        val hijriOffset = SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0)
        val use24h = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)

        val days = PrayerTimeCalculator.calculateImsakiyyah30Days(lat, lon, tzId, method, offsets, imsakOffset, hijriOffset, use24h)

        val titleTv = TextView(this).apply {
            text = "إمساكية شهر رمضان المبارك · $cityName ($countryName)"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            setPadding(0, 0, 0, dp(12))
        }
        contentContainer.addView(titleTv)

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.argb(120, 28, 39, 60))
            }
        }
        val cols = listOf("اليوم", "التاريخ", "الإمساك", "الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
        val colWeights = listOf(0.6f, 1.2f, 1f, 1f, 1f, 1f, 1f, 1f, 1f)
        for ((i, colTitle) in cols.withIndex()) {
            val tv = TextView(this).apply {
                text = colTitle
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(226, 232, 240))
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, colWeights[i])
            }
            headerRow.addView(tv)
        }
        contentContainer.addView(headerRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })

        var focusTargetRow: View? = null
        for (day in days) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(if (day.isToday) Color.argb(220, 33, 52, 85) else Color.argb(180, 20, 28, 44))
                    setStroke(dp(1), if (day.isToday) accentColor else Color.rgb(42, 54, 76))
                }
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                if (day.isToday) focusTargetRow = this
            }

            val values = listOf(
                "رمضان ${day.ramadanDay}",
                "${day.hijriDate} (${day.gregDate})",
                day.imsak,
                day.fajr,
                day.sunrise,
                day.dhuhr,
                day.asr,
                day.maghrib,
                day.isha
            )

            val textViews = mutableListOf<TextView>()
            for ((i, v) in values.withIndex()) {
                val tv = TextView(this).apply {
                    text = v
                    textSize = 12.5f
                    setTextColor(if (day.isToday && i <= 1) accentColor else Color.rgb(235, 242, 250))
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, colWeights[i])
                }
                textViews.add(tv)
                row.addView(tv)
            }

            row.setOnFocusChangeListener { _, hasFocus ->
                row.background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(if (hasFocus) accentColor else if (day.isToday) Color.argb(220, 33, 52, 85) else Color.argb(180, 20, 28, 44))
                    setStroke(dp(2), if (hasFocus) Color.WHITE else if (day.isToday) accentColor else Color.rgb(42, 54, 76))
                }
                val tc = if (hasFocus) Color.rgb(12, 17, 28) else if (day.isToday) accentColor else Color.rgb(235, 242, 250)
                for (tv in textViews) tv.setTextColor(tc)
                if (hasFocus) {
                    contentScroll.smoothScrollTo(0, (row.top - dp(80)).coerceAtLeast(0))
                }
            }
            contentContainer.addView(row)
        }

        if (focusTargetRow != null) {
            focusTargetRow?.post { (focusTargetRow as? View)?.requestFocus() }
        }
    }

    private fun isInsideContent(v: View?): Boolean {
        var p: Any? = v
        while (p is View) {
            if (p === contentContainer) return true
            p = p.parent
        }
        return false
    }

    private fun ensureContentChildVisible(child: View) {
        contentScroll.post {
            if (isFinishing || !child.isAttachedToWindow) return@post
            val r = android.graphics.Rect(0, 0, child.width, child.height)
            try { contentContainer.offsetDescendantRectToMyCoords(child, r) } catch (_: Throwable) { return@post }
            val padTop = dp(24)
            val padBot = dp(36)
            val viewH = contentScroll.height
            if (viewH <= 0) return@post
            val curY = contentScroll.scrollY
            if (r.top - padTop < curY) {
                contentScroll.smoothScrollTo(0, (r.top - padTop).coerceAtLeast(0))
            } else if (r.bottom + padBot > curY + viewH) {
                val targetY = if (child.height > viewH - padTop - padBot) {
                    (r.top - padTop).coerceAtLeast(0)
                } else {
                    (r.bottom + padBot - viewH).coerceAtLeast(0)
                }
                contentScroll.smoothScrollTo(0, targetY)
            }
        }
    }

    private fun makeCardFocusable(
        card: LinearLayout,
        titleViews: List<TextView> = emptyList(),
        accentViews: List<TextView> = emptyList(),
        subViews: List<TextView> = emptyList()
    ) {
        card.isFocusable = true
        card.isFocusableInTouchMode = true
        card.isSoundEffectsEnabled = false
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        fun style(f: Boolean) {
            card.background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(if (f) Color.argb(228, (ar * 0.24f + 22).toInt(), (ag * 0.24f + 34).toInt(), (ab * 0.24f + 56).toInt()) else Color.argb(205, 25, 34, 52))
                setStroke(dp(if (f) 2 else 1), if (f) accentColor else Color.rgb(48, 58, 79))
            }
            for (tv in titleViews) tv.setTextColor(Color.WHITE)
            for (tv in accentViews) tv.setTextColor(accentColor)
            for (tv in subViews) tv.setTextColor(if (f) Color.rgb(220, 232, 246) else Color.rgb(184, 198, 220))
        }
        style(false)
        card.setOnFocusChangeListener { _, f -> style(f) }
    }

    private fun stopPrayerTicker() {
        prayerTickRunnable?.let { handler.removeCallbacks(it) }
        prayerTickRunnable = null
    }

    private val dpadGuard = FocusEngine.DpadGuard()

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.action == MotionEvent.ACTION_DOWN || ev?.action == MotionEvent.ACTION_MOVE) {
            pauseAutoSwitchForInteraction()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (dpadGuard.shouldConsume(event, currentFocus)) return true
        if (event.action == KeyEvent.ACTION_DOWN) {
            pauseAutoSwitchForInteraction(keepPaused = currentFocus is EditText)
            if (event.keyCode == KeyEvent.KEYCODE_PAGE_DOWN || event.keyCode == KeyEvent.KEYCODE_CHANNEL_UP) {
                val idx = visibleTabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
                val next = (idx + 1) % visibleTabs.size
                switchTab(visibleTabs[next].id, focusTab = true)
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_PAGE_UP || event.keyCode == KeyEvent.KEYCODE_CHANNEL_DOWN) {
                val idx = visibleTabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
                val prev = (idx - 1 + visibleTabs.size) % visibleTabs.size
                switchTab(visibleTabs[prev].id, focusTab = true)
                return true
            }
            val cur = currentFocus
            if (cur != null && isInsideContent(cur)) {
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    val r = android.graphics.Rect(0, 0, cur.width, cur.height)
                    try { contentContainer.offsetDescendantRectToMyCoords(cur, r) } catch (_: Throwable) { }
                    val viewH = contentScroll.height
                    if (viewH > 0 && r.bottom + dp(24) > contentScroll.scrollY + viewH && contentScroll.canScrollVertically(1)) {
                        contentScroll.smoothScrollBy(0, dp(180))
                        return true
                    }
                    val next = android.view.FocusFinder.getInstance().findNextFocus(contentContainer, cur, View.FOCUS_DOWN)
                    if (next == null && contentScroll.canScrollVertically(1)) {
                        contentScroll.smoothScrollBy(0, dp(180))
                        return true
                    }
                } else if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    val r = android.graphics.Rect(0, 0, cur.width, cur.height)
                    try { contentContainer.offsetDescendantRectToMyCoords(cur, r) } catch (_: Throwable) { }
                    if (r.top - dp(16) < contentScroll.scrollY && contentScroll.canScrollVertically(-1)) {
                        contentScroll.smoothScrollBy(0, -dp(180))
                        return true
                    }
                    val next = android.view.FocusFinder.getInstance().findNextFocus(contentContainer, cur, View.FOCUS_UP)
                    if (next == null) {
                        if (contentScroll.canScrollVertically(-1)) {
                            contentScroll.smoothScrollBy(0, -dp(180))
                            return true
                        }
                        tabButtons[activeTabId]?.requestFocus()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        autoSwitchAnim?.cancel()
        resumeAutoRunnable?.let { handler.removeCallbacks(it) }
        resumeAutoRunnable = null
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        val sp = SettingsStore.prefs(this)
        autoSwitchEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_DETAILAUTOSWITCH, false)
        autoSwitchMs = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DETAILROTATESECONDS, 10).coerceIn(4, 120) * 1000L
        if (::detailProgressTrack.isInitialized) {
            detailProgressTrack.visibility = if (autoSwitchEnabled && visibleTabs.size > 1) View.VISIBLE else View.GONE
        }
        if (autoSwitchEnabled && !autoSwitchPausedByUser && currentFocus !is EditText) {
            restartAutoSwitchProgress()
        }
    }

    override fun onDestroy() {
        stopPrayerTicker()
        autoSwitchAnim?.cancel()
        autoSwitchAnim = null
        resumeAutoRunnable?.let { handler.removeCallbacks(it) }
        resumeAutoRunnable = null
        focusScrollListener?.let { l ->
            try { contentScroll.viewTreeObserver.removeOnGlobalFocusChangeListener(l) } catch (_: Throwable) { }
        }
        focusScrollListener = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun finish() {
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}