package com.wael.tvlauncher

import android.app.Activity
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.wael.tvlauncher.athan.AdhanAudioService
import com.wael.tvlauncher.athan.AthanScheduler
import com.wael.tvlauncher.athan.AthanService
import com.wael.tvlauncher.setup.SetupActivity
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class SettingsActivity : Activity() {

    private data class SectionDef(val id: String, val icon: String, val title: String, val subtitle: String)

    companion object {
        private val SECTIONS = listOf(
            SectionDef("appearance", "🎨", "المظهر والخلفيات", "الخلفيات، السمة، نمط الساعة والتاريخ، الأذكار"),
            SectionDef("location", "📍", "الموقع والمدينة", "اختيار الدولة والمدينة لحساب المواقيت والطقس"),
            SectionDef("radioWorship", "🕌", "الإذاعة والأذان", "المحطات المباشرة، المؤذن، طريقة الحساب والاختبار"),
            SectionDef("screensaver", "📺", "شاشة التوقف", "المعاينة، ساعة التوقف، الحماية والتبويبات"),
            SectionDef("card", "🃏", "البطاقة والرياضة", "الحجم، التبويبات، الدوري والفريق المفضل"),
            SectionDef("dock", "📱", "شريط التطبيقات", "التكبير، التوهج، الشكل والمفضلة الذكية"),
            SectionDef("topbar", "🧭", "الشريط العلوي", "الشفافية، الحجم، الطقس والشبكة"),
            SectionDef("infobar", "📊", "شريط المعلومات", "العناصر السفلية والشفافية والتصميم الزجاجي"),
            SectionDef("ticker", "📰", "شريط الأخبار والعملات", "السرعة، الشفافية وأقسام الشريط المتحرك"),
            SectionDef("fonts", "🔤", "الخطوط والأحجام", "خط الواجهة، القرآن، الساعة ومقياس الخط"),
            SectionDef("modes", "⚡", "الأداء والحركة", "وضع السلاسة، حركة الأيقونات وأصوات الواجهة"),
            SectionDef("modals", "🪟", "النوافذ المنبثقة", "التدوير التلقائي، تلميحات التنقل والنوافذ المخفية"),
            SectionDef("notifications", "🔔", "الإشعارات", "المهام، الأعياد، المناسبات وساعات الهدوء"),
            SectionDef("device", "⚙️", "إعدادات الجهاز", "النظام، الواي فاي، العرض، التطبيقات وعنوان الشبكة"),
            SectionDef("setup", "🛠️", "الإعداد المتقدم", "معالج التثبيت، اللانشر الافتراضي وإذن الظهور"),
            SectionDef("backup", "💾", "النسخ والتهيئة", "حفظ الحالة، الفحص الذاتي وإعادة الضبط")
        )

        private val WALLPAPERS = listOf(
            "0" to "شروق وادي أريحا",
            "1" to "وادي الزيتون الضبابي",
            "2" to "شفق الساحل الأزرق",
            "3" to "غسق البحيرة الجبلية"
        )

        private val ACCENT_SWATCHES = listOf(
            "#38bdf8" to "أزرق سماوي",
            "#10b981" to "أخضر زمردي",
            "#f59e0b" to "عنبر دافئ",
            "#a78bfa" to "بنفسجي هادئ",
            "#f43f5e" to "وردي قرمزي",
            "#e2e8f0" to "فضي لامع"
        )

        private val PAGE_BG_PRESETS = listOf(
            "#0e1524" to "كحلي ليلي",
            "#0b0f17" to "داكن عميق",
            "#162032" to "أزرق رمادي",
            "#1f162e" to "ليلكي معتم",
            "#0c2320" to "زمردي غامق"
        )

        private val FONTS = listOf(
            "tajawal" to "تجوال (Tajawal)",
            "cairo" to "القاهرة (Cairo)",
            "amiri" to "أميري (Amiri)",
            "almarai" to "المراعي (Almarai)",
            "rubik" to "روبيك (Rubik)",
            "readex" to "ريدكس (Readex Pro)",
            "ibm" to "آي بي إم (IBM Plex)",
            "kufi" to "نوتو كوفي",
            "scheherazade" to "شهرزاد"
        )

        private val HOME_TABS = listOf(
            "prayer" to "مواقيت الصلاة",
            "weather" to "الطقس",
            "news" to "الأخبار",
            "standings" to "جدول الترتيب",
            "matches" to "المباريات",
            "sacred" to "قرآن وحديث",
            "notes" to "ملاحظات ومهام"
        )

        private val ioExecutor = Executors.newSingleThreadExecutor()

        fun launchSettings(context: Context, accentColor: Int, section: String? = null) {
            val intent = Intent(context, SettingsActivity::class.java).putExtra("accentColor", accentColor)
            if (!section.isNullOrBlank()) intent.putExtra("section", section)
            context.startActivity(intent)
        }
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var pageBgColor: Int = Color.rgb(12, 17, 27)
    private var activeSectionId: String = "appearance"

    private lateinit var rootLayout: LinearLayout
    private lateinit var navScroll: ScrollView
    private lateinit var navList: LinearLayout
    private lateinit var detailTitleView: TextView
    private lateinit var detailSubView: TextView
    private lateinit var detailScroll: ScrollView
    private lateinit var detailContainer: LinearLayout
    private val navButtons = HashMap<String, TextView>()

    // Live Ambient Preview Widgets (Left Pane)
    private lateinit var previewCard: LinearLayout
    private lateinit var previewClockView: TextView
    private lateinit var previewDateView: TextView
    private lateinit var previewLocationView: TextView
    private lateinit var previewWeatherCapsule: TextView
    private lateinit var previewAdhkarPill: TextView
    private lateinit var previewBgSwatchLabel: TextView
    private lateinit var previewBgSwatchBox: LinearLayout

    private lateinit var chipIdleBg: GradientDrawable
    private lateinit var chipSelectedBg: GradientDrawable
    private lateinit var chipFocusedBg: GradientDrawable

    private val handler = Handler(Looper.getMainLooper())
    private var clockRunnable: Runnable? = null

    private var selectedCountryCode: String = "PS"
    private var citySearchQuery: String = ""
    private var radioSearchQuery: String = ""
    private var resetArmed: Boolean = false
    private var selfCheckSummary: String = ""

    private var countriesCache: JSONArray? = null
    private var citiesCache: JSONArray? = null
    private var sportsCache: JSONObject? = null
    private var radioCache: JSONObject? = null
    private var adhansCache: JSONObject? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        activeSectionId = intent.getStringExtra("section")?.takeIf { sid -> SECTIONS.any { it.id == sid } } ?: "appearance"

        refreshAccentFromPrefs()
        pageBgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(pageBgColor)
        window.decorView.isSoundEffectsEnabled = false
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }

        val locJson = readLocationJson()
        selectedCountryCode = locJson.optString("countryCode", "PS").ifBlank { "PS" }

        rebuildChipDrawables()

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(pageBgColor)
            setPadding(dp(26), dp(20), dp(26), dp(20))
            isSoundEffectsEnabled = false
        }

        // Right in RTL (First child): Drawer Shell (Nav + Section Controls)
        val drawerShell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.argb(236, 17, 23, 36))
                setStroke(dp(1), Color.argb(105, 255, 255, 255))
            }
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val drawerHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        detailTitleView = TextView(this).apply {
            text = "الإعدادات"
            setTextColor(accentColor)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }
        detailSubView = TextView(this).apply {
            text = ""
            setTextColor(Color.rgb(168, 184, 208))
            textSize = 13f
        }
        titleCol.addView(detailTitleView)
        titleCol.addView(detailSubView)

        val closeBtn = makeActionBtn("✕ إغلاق") { finish() }
        drawerHeader.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        drawerHeader.addView(closeBtn)
        drawerShell.addView(drawerHeader)

        val splitDrawer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        navScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isSmoothScrollingEnabled = false
        }
        navList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (sec in SECTIONS) {
            val navBtn = TextView(this).apply {
                text = "${sec.icon}  ${sec.title}"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
                setOnFocusChangeListener { _, f ->
                    styleNavBtn(this, f, sec.id == activeSectionId)
                    if (f && activeSectionId != sec.id) {
                        selectSection(sec.id, focusControl = false)
                    }
                }
                setOnClickListener { selectSection(sec.id, focusControl = true) }
            }
            navButtons[sec.id] = navBtn
            navList.addView(navBtn)
        }
        navScroll.addView(navList)
        splitDrawer.addView(
            navScroll,
            LinearLayout.LayoutParams(dp(205), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(14) }
        )

        detailScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isSmoothScrollingEnabled = false
            isFocusable = false
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(215, 13, 18, 30))
                setStroke(dp(1), Color.rgb(44, 54, 75))
            }
            setPadding(dp(18), dp(14), dp(18), dp(18))
        }
        detailContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        detailScroll.addView(detailContainer)
        splitDrawer.addView(detailScroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        drawerShell.addView(splitDrawer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Left in RTL (Second child): Live Ambient Preview Pane
        previewCard = buildLivePreviewPane()

        rootLayout.addView(
            drawerShell,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.55f).apply { marginEnd = dp(18) }
        )
        rootLayout.addView(
            previewCard,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.85f)
        )

        setContentView(rootLayout)
        updateLivePreview()
        selectSection(activeSectionId, focusControl = false)
        navButtons[activeSectionId]?.post { navButtons[activeSectionId]?.requestFocus() }
        startClockTicker()
    }

    private fun refreshAccentFromPrefs() {
        val sp = SettingsStore.prefs(this)
        val mode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_THEMECOLORMODE, "adaptive")
        if (mode == "custom") {
            val hex = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CUSTOMCOLORHEX, "#38bdf8")
            try { accentColor = Color.parseColor(hex) } catch (_: Throwable) { }
        } else {
            val wIdx = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERIDX, 0)
            accentColor = when (wIdx.mod(4)) {
                0 -> Color.rgb(224, 158, 72)
                1 -> Color.rgb(110, 186, 134)
                2 -> Color.rgb(88, 168, 228)
                else -> Color.rgb(212, 128, 146)
            }
        }
    }

    private fun rebuildChipDrawables() {
        chipIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(175, 24, 31, 47))
            setStroke(dp(1), Color.rgb(48, 59, 82))
        }
        chipSelectedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(235, 33, 45, 68))
            setStroke(dp(1), accentColor)
        }
        chipFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
            setStroke(dp(1), Color.WHITE)
        }
    }

    private fun buildLivePreviewPane(): LinearLayout {
        val pane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.argb(228, 14, 20, 32))
                setStroke(dp(1), Color.argb(95, 255, 255, 255))
            }
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        pane.addView(TextView(this).apply {
            text = "المعاينة الحية للواجهة"
            setTextColor(accentColor)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(14))
        })

        previewWeatherCapsule = TextView(this).apply {
            text = "☀️  24°  أريحا"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.argb(180, 26, 35, 52))
                setStroke(dp(1), accentColor)
            }
        }
        pane.addView(previewWeatherCapsule)

        previewClockView = TextView(this).apply {
            text = "12:00"
            setTextColor(Color.WHITE)
            textSize = 46f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(4))
        }
        pane.addView(previewClockView)

        previewDateView = TextView(this).apply {
            text = ""
            setTextColor(Color.rgb(196, 210, 232))
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        pane.addView(previewDateView)

        previewLocationView = TextView(this).apply {
            text = ""
            setTextColor(accentColor)
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(16))
        }
        pane.addView(previewLocationView)

        previewAdhkarPill = TextView(this).apply {
            text = "سبحان الله وبحمده، سبحان الله العظيم"
            setTextColor(Color.WHITE)
            textSize = 14.5f
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(10), dp(18), dp(10))
        }
        pane.addView(previewAdhkarPill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(16)
        })

        previewBgSwatchBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        previewBgSwatchLabel = TextView(this).apply {
            text = "معاينة خلفية الشاشات الفرعية"
            setTextColor(Color.WHITE)
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        previewBgSwatchBox.addView(previewBgSwatchLabel)
        pane.addView(previewBgSwatchBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        return pane
    }

    private fun updateLivePreview() {
        val sp = SettingsStore.prefs(this)
        refreshAccentFromPrefs()
        pageBgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(pageBgColor)
        rootLayout.setBackgroundColor(pageBgColor)
        rebuildChipDrawables()

        val locObj = readLocationJson()
        val city = locObj.optString("cityName", "أريحا")
        val tzId = locObj.optString("timeZone", "Asia/Hebron")
        val lat = locObj.optDouble("lat", 31.8667)
        val lon = locObj.optDouble("lon", 35.45)
        val method = locObj.optInt("method", 4)
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)

        val use24 = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)
        val clockStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKSTYLE, "classic")
        val dateFmtMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DATEFORMAT, "both")
        val adhkarAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHKARALPHA, 0.78f).coerceIn(0f, 1f)

        val sdf = SimpleDateFormat(if (use24) "HH:mm" else "h:mm a", Locale.US).apply { timeZone = tz }
        previewClockView.text = sdf.format(Date())
        previewClockView.setTextColor(if (clockStyle == "accent") accentColor else Color.WHITE)

        val gregSdf = SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar")).apply { timeZone = tz }
        val hijriStr = PrayerTimeCalculator.hijriArabicToday(tzId)
        val gregStr = gregSdf.format(Date())
        previewDateView.text = when (dateFmtMode) {
            "hijri" -> hijriStr
            "gregorian" -> gregStr
            else -> "$hijriStr\n$gregStr"
        }

        val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, method)
        val cal = Calendar.getInstance(tz)
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val nextP = prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMin } ?: prayers.firstOrNull { it.id == "fajr" }
        previewLocationView.text = if (nextP != null) {
            "📍 $city  •  القادمة: ${nextP.name} (${PrayerTimeCalculator.formatArabic12h(nextP.minutes / 60, nextP.minutes % 60)})"
        } else {
            "📍 $city"
        }
        previewLocationView.setTextColor(accentColor)

        previewWeatherCapsule.text = "☀️  $city"
        previewWeatherCapsule.background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(Color.argb(180, 26, 35, 52))
            setStroke(dp(1), accentColor)
        }

        val bgAlphaInt = (adhkarAlpha * 235).roundToInt().coerceIn(0, 235)
        val borderAlphaInt = ((adhkarAlpha * 0.65f + 0.15f) * 255).roundToInt().coerceIn(30, 255)
        previewAdhkarPill.background = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            setColor(Color.argb(bgAlphaInt, 20, 28, 44))
            setStroke(dp(1), Color.argb(borderAlphaInt, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
        }

        previewBgSwatchBox.background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(pageBgColor)
            setStroke(dp(1), accentColor)
        }
        val bgThemeName = when (SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGTHEME, "adaptive")) {
            "dark" -> "داكن ثابت"
            "custom" -> "لون مخصص (${SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGCUSTOMHEX, "#0e1524")})"
            else -> "تلقائي متكيف مع الخلفية"
        }
        previewBgSwatchLabel.text = "خلفية الصفحات: $bgThemeName"
        detailTitleView.setTextColor(accentColor)
    }

    private fun selectSection(secId: String, focusControl: Boolean) {
        activeSectionId = secId
        val def = SECTIONS.firstOrNull { it.id == secId } ?: SECTIONS.first()
        detailTitleView.text = "${def.icon}  ${def.title}"
        detailSubView.text = def.subtitle

        for (sec in SECTIONS) {
            navButtons[sec.id]?.let { btn -> styleNavBtn(btn, btn.hasFocus(), sec.id == activeSectionId) }
        }

        renderSectionContent(secId)
        if (focusControl && detailContainer.childCount > 0) {
            detailContainer.post { detailContainer.requestFocus() }
        }
    }

    private fun renderSectionContent(secId: String) {
        detailContainer.removeAllViews()
        detailScroll.scrollTo(0, 0)
        val sp = SettingsStore.prefs(this)

        when (secId) {
            "appearance" -> renderAppearanceSection(sp)
            "location" -> renderLocationSection(sp)
            "radioWorship" -> renderRadioWorshipSection(sp)
            "screensaver" -> renderScreensaverSection(sp)
            "card" -> renderCardSection(sp)
            "dock" -> renderDockSection(sp)
            "topbar" -> renderTopbarSection(sp)
            "infobar" -> renderInfobarSection(sp)
            "ticker" -> renderTickerSection(sp)
            "fonts" -> renderFontsSection(sp)
            "modes" -> renderModesSection(sp)
            "modals" -> renderModalsSection(sp)
            "notifications" -> renderNotificationsSection(sp)
            "device" -> renderDeviceSection()
            "setup" -> renderSetupSection(sp)
            "backup" -> renderBackupSection(sp)
        }
    }

    private fun renderAppearanceSection(sp: android.content.SharedPreferences) {
        addSectionTitle("الخلفية واللون التكيفي")
        val curWp = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERIDX, 0).toString()
        addChoiceChips(
            "الخلفية الحالية",
            WALLPAPERS,
            curWp
        ) { picked ->
            savePref(SettingsStore.KEY_WALLPAPERIDX, picked.toIntOrNull() ?: 0)
            renderSectionContent("appearance")
        }

        addToggleRow("تبديل تلقائي للخلفيات", SettingsStore.KEY_AUTOROTATEWALLPAPERS, false)
        addStepperRow(
            "مدة تبديل الخلفية (دقائق)",
            SettingsStore.KEY_WALLPAPERROTATEMINUTES,
            30, 5, 180, 5
        )

        val colorMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_THEMECOLORMODE, "adaptive")
        addChoiceChips(
            "وضع لون السمة",
            listOf("adaptive" to "تلقائي من الخلفية", "custom" to "لون مخصص"),
            colorMode
        ) {
            savePref(SettingsStore.KEY_THEMECOLORMODE, it)
            renderSectionContent("appearance")
        }
        if (colorMode == "custom") {
            val hex = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CUSTOMCOLORHEX, "#38bdf8")
            addChoiceChips("اختيار اللون المخصص", ACCENT_SWATCHES, hex) {
                savePref(SettingsStore.KEY_CUSTOMCOLORHEX, it)
                renderSectionContent("appearance")
            }
        }

        addSectionTitle("ساعة وتاريخ الشاشة الرئيسية")
        addChoiceChips(
            "نمط ساعة الرئيسية",
            listOf(
                "classic" to "كلاسيكية",
                "digital" to "رقمية",
                "glass" to "زجاجية",
                "accent" to "بلون السمة"
            ),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKSTYLE, "classic")
        ) {
            savePref(SettingsStore.KEY_CLOCKSTYLE, it)
            renderSectionContent("appearance")
        }
        addChoiceChips(
            "تنسيق التاريخ في الرئيسية",
            listOf("both" to "هجري + ميلادي", "hijri" to "هجري فقط", "gregorian" to "ميلادي فقط"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_DATEFORMAT, "both")
        ) {
            savePref(SettingsStore.KEY_DATEFORMAT, it)
            renderSectionContent("appearance")
        }
        addToggleRow("نظام 24 ساعة", SettingsStore.KEY_USE24HOURCLOCK, false)

        addSectionTitle("شفافية الأذكار وخلفية الصفحات")
        addFloatSliderRow("شفافية كبسولة الأذكار", SettingsStore.KEY_ADHKARALPHA, 0.78f, 0.0f, 1.0f)

        val pageBgTheme = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGTHEME, "adaptive")
        addChoiceChips(
            "سمة خلفية الشاشات الفرعية (القرآن، الحديث، التفاصيل)",
            listOf("adaptive" to "تلقائي متكيف", "dark" to "داكن ثابت", "custom" to "لون مخصص"),
            pageBgTheme
        ) {
            savePref(SettingsStore.KEY_PAGEBGTHEME, it)
            renderSectionContent("appearance")
        }
        if (pageBgTheme == "custom") {
            val bgHex = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGCUSTOMHEX, "#0e1524")
            addChoiceChips("درجة خلفية الصفحات المخصصة", PAGE_BG_PRESETS, bgHex) {
                savePref(SettingsStore.KEY_PAGEBGCUSTOMHEX, it)
                renderSectionContent("appearance")
            }
        }
    }

    private fun renderLocationSection(sp: android.content.SharedPreferences) {
        val loc = readLocationJson()
        addInfoCard("المدينة الحالية", "${loc.optString("cityName", "أريحا")} — ${loc.optString("countryName", "فلسطين")}")

        if (countriesCache == null) {
            val raw = readAssetText("data/cities/countries.json")
            countriesCache = try { JSONObject(raw).optJSONArray("countries") } catch (_: Throwable) { JSONArray() }
        }
        if (citiesCache == null) {
            detailContainer.addView(TextView(this).apply {
                text = "جاري تحميل قائمة المدن..."
                setTextColor(Color.WHITE)
                setPadding(dp(8), dp(12), dp(8), dp(12))
            })
            ioExecutor.execute {
                val raw = readAssetText("data/cities/cities.json")
                citiesCache = try { JSONObject(raw).optJSONArray("cities") } catch (_: Throwable) { JSONArray() }
                if (!isFinishing && activeSectionId == "location") {
                    runOnUiThread { renderSectionContent("location") }
                }
            }
            return
        }

        val countries = countriesCache ?: JSONArray()
        val countryPairs = ArrayList<Pair<String, String>>()
        for (i in 0 until countries.length()) {
            val o = countries.optJSONObject(i) ?: continue
            countryPairs.add(o.optString("code") to o.optString("name"))
        }
        addChoiceChips("اختيار الدولة", countryPairs.take(18), selectedCountryCode) { cc ->
            selectedCountryCode = cc
            renderSectionContent("location")
        }

        val searchBox = EditText(this).apply {
            hint = "ابحث عن اسم المدينة..."
            setText(citySearchQuery)
            setHintTextColor(Color.rgb(138, 152, 176))
            setTextColor(Color.WHITE)
            textSize = 14.5f
            isSingleLine = true
            isSoundEffectsEnabled = false
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.argb(220, 22, 29, 44))
                setStroke(dp(1), Color.rgb(52, 63, 84))
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val q = s?.toString()?.trim() ?: ""
                    if (q != citySearchQuery) {
                        citySearchQuery = q
                        renderSectionContent("location")
                    }
                }
            })
        }
        detailContainer.addView(searchBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(10)
        })

        val cities = citiesCache ?: JSONArray()
        val countryNameMap = countryPairs.toMap()
        var shown = 0
        for (i in 0 until cities.length()) {
            val c = cities.optJSONObject(i) ?: continue
            val cc = c.optString("countryCode")
            val name = c.optString("name")
            val nameEn = c.optString("nameEn")
            val match = if (citySearchQuery.isNotBlank()) {
                name.contains(citySearchQuery, true) || nameEn.contains(citySearchQuery, true)
            } else {
                cc == selectedCountryCode
            }
            if (!match) continue
            shown++
            val cid = c.optString("cityId")
            val isCur = cid == SettingsStore.getStringSafely(sp, SettingsStore.KEY_CITYID, "")
            val btn = makeRowAction("$name (${countryNameMap[cc] ?: cc})", if (isCur) "✓ محددة" else "اختيار") {
                val obj = JSONObject().apply {
                    put("cityId", cid)
                    put("cityName", name)
                    put("countryCode", cc)
                    put("countryName", countryNameMap[cc] ?: cc)
                    put("lat", c.optDouble("lat", 31.8667))
                    put("lon", c.optDouble("lon", 35.45))
                    put("timeZone", c.optString("timezone", "Asia/Hebron"))
                    put("method", 4)
                }
                SettingsStore.updatePrefs(
                    this,
                    mapOf(SettingsStore.KEY_CITYID to cid, SettingsStore.KEY_LOCATION to obj.toString()),
                    broadcast = true
                )
                AthanScheduler.scheduleAll(this)
                updateLivePreview()
                renderSectionContent("location")
            }
            detailContainer.addView(btn)
            if (shown >= 35) break
        }
    }

    private fun renderRadioWorshipSection(sp: android.content.SharedPreferences) {
        addSectionTitle("الإذاعة المباشرة")
        val isRadioPlaying = RadioService.isPlaying
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
        }
        row.addView(makeActionBtn(if (isRadioPlaying) "⏹ إيقاف الإذاعة" else "▶ تشغيل الإذاعة الآن") {
            val intent = Intent(this, RadioService::class.java).apply {
                action = if (RadioService.isPlaying) "STOP" else "PLAY"
            }
            if (!RadioService.isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            handler.postDelayed({ if (!isFinishing) renderSectionContent("radioWorship") }, 250L)
        })
        detailContainer.addView(row)

        val volInt = SettingsStore.getIntSafely(sp, SettingsStore.KEY_RADIOVOLUME, 70)
        addIntSliderRow("مستوى صوت الإذاعة (%)", SettingsStore.KEY_RADIOVOLUME, volInt, 10, 100)

        val radioRoot = radioCache ?: try { JSONObject(readAssetText("data/main/radio_main.json")).also { radioCache = it } } catch (_: Throwable) { null }
        val stations = radioRoot?.optJSONArray("RADIO_STATIONS") ?: JSONArray()
        val curStation = SettingsStore.getStringSafely(sp, SettingsStore.KEY_RADIOSTATIONID, "quran-cairo")
        val stPairs = ArrayList<Pair<String, String>>()
        for (i in 0 until stations.length()) {
            val s = stations.optJSONObject(i) ?: continue
            stPairs.add(s.optString("id") to s.optString("name"))
        }
        if (stPairs.isNotEmpty()) {
            addChoiceChips("اختيار محطة الإذاعة", stPairs, curStation) { id ->
                savePref(SettingsStore.KEY_RADIOSTATIONID, id)
                val i = Intent(this, RadioService::class.java).apply {
                    action = "PLAY"
                    putExtra("stationId", id)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i) else startService(i)
                renderSectionContent("radioWorship")
            }
        }

        addSectionTitle("الأذان ومواقيت الصلاة")
        addToggleRow("تفعيل تنبيه الأذان", SettingsStore.KEY_ADHANENABLED, true)
        addChoiceChips(
            "نطاق تشغيل الأذان",
            listOf("both" to "الرئيسية + التوقف", "launcher" to "اللانشر فقط", "system" to "على مستوى النظام"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHANSCOPE, "both")
        ) { savePref(SettingsStore.KEY_ADHANSCOPE, it); renderSectionContent("radioWorship") }
        addToggleRow("تشغيل صوت الأذان تلقائياً", SettingsStore.KEY_ADHANAUTOPLAY, true)
        addChoiceChips(
            "نمط مدة الأذان",
            listOf("snippet" to "مقطع مختصر", "full" to "أذان كامل"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHANPLAYMODE, "snippet")
        ) { savePref(SettingsStore.KEY_ADHANPLAYMODE, it); renderSectionContent("radioWorship") }
        addStepperRow("مدة المقطع المختصر (ثانية)", SettingsStore.KEY_ADHANSNIPPETSECONDS, 35, 10, 180, 5)
        addToggleRow("تنبيه قبل الأذان", SettingsStore.KEY_ADHANREMINDERENABLED, false)
        addStepperRow("التنبيه قبل الصلاة بـ (دقائق)", SettingsStore.KEY_ADHANREMINDERMINUTES, 10, 5, 45, 5)

        val adhanRoot = adhansCache ?: try { JSONObject(readAssetText("data/adhan/adhans.json")).also { adhansCache = it } } catch (_: Throwable) { null }
        val famous = adhanRoot?.optJSONArray("famous") ?: JSONArray()
        val adhanPairs = ArrayList<Pair<String, String>>()
        for (i in 0 until famous.length()) {
            val a = famous.optJSONObject(i) ?: continue
            adhanPairs.add(a.optString("id") to a.optString("name"))
        }
        if (adhanPairs.isNotEmpty()) {
            addChoiceChips(
                "صوت المؤذن",
                adhanPairs,
                SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDADHANID, "adhan-makkah-haram")
            ) {
                savePref(SettingsStore.KEY_SELECTEDADHANID, it)
                AthanScheduler.scheduleAll(this)
                renderSectionContent("radioWorship")
            }
        }

        addChoiceChips(
            "طريقة حساب المواقيت",
            listOf(
                "auto" to "تلقائي حسب الدولة",
                "4" to "أم القرى",
                "3" to "رابطة العالم الإسلامي",
                "5" to "الهيئة المصرية",
                "2" to "أمريكا الشمالية (ISNA)"
            ),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYERMETHOD, "auto")
        ) {
            savePref(SettingsStore.KEY_PRAYERMETHOD, it)
            AthanScheduler.scheduleAll(this)
            updateLivePreview()
            renderSectionContent("radioWorship")
        }

        val testRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, dp(8))
        }
        testRow.addView(makeActionBtn("🔔 اختبار الأذان الآن") {
            val svc = Intent(this, AthanService::class.java).apply {
                action = AthanService.ACTION_START
                putExtra(AthanService.EXTRA_PRAYER, "dhuhr")
                putExtra(AthanService.EXTRA_TIME, "تجربة الأذان")
                putExtra(AthanService.EXTRA_CITY, readLocationJson().optString("cityName", ""))
                putExtra(AthanService.EXTRA_SHORT, true)
                putExtra(AthanService.EXTRA_TEST, true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
            startActivity(Intent(this, AthanActivity::class.java).apply {
                putExtra(AthanService.EXTRA_PRAYER, "dhuhr")
                putExtra(AthanService.EXTRA_TIME, "تجربة الأذان")
                putExtra(AthanService.EXTRA_CITY, readLocationJson().optString("cityName", ""))
                putExtra("accentColor", accentColor)
            })
        })
        testRow.addView(makeActionBtn("⏹ إيقاف الأذان") {
            startService(Intent(this, AthanService::class.java).setAction(AthanService.ACTION_STOP))
            startService(Intent(this, AdhanAudioService::class.java).setAction("STOP"))
        })
        testRow.addView(makeActionBtn("↻ تحديث الجدولة") {
            AthanScheduler.scheduleAll(this)
        })
        detailContainer.addView(testRow)
    }

    private fun renderScreensaverSection(sp: android.content.SharedPreferences) {
        val previewRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        previewRow.addView(makeActionBtn("👁️ معاينة شاشة التوقف الآن") {
            startActivity(Intent(this, ScreensaverPreviewActivity::class.java).putExtra("accentColor", accentColor))
        })
        detailContainer.addView(previewRow)

        addToggleRow("تفعيل شاشة التوقف", SettingsStore.KEY_SCREENSAVERENABLED, true)
        addStepperRow("بدء التوقف بعد الخمول (ثانية)", SettingsStore.KEY_SCREENSAVERTIMEOUT, 120, 30, 900, 30)
        addStepperRow("تعتيم السكون الليلي (ثانية)", SettingsStore.KEY_SCREENSAVERSLEEPTIMEOUT, 600, 60, 1800, 60)
        addToggleRow("حماية OLED بتحريك العناصر", SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)
        addStepperRow("سرعة تبديل بطاقة شاشة التوقف (ثانية)", SettingsStore.KEY_SCREENSAVERROTATESECONDS, 14, 5, 60, 2)

        addChoiceChips(
            "نمط ساعة شاشة التوقف",
            listOf(
                "digital" to "رقمية حديثة",
                "digital-gradient" to "رقمية متدرجة",
                "analog-simple" to "عقارب بسيطة",
                "analog-classic" to "عقارب بأرقام عربية"
            ),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, "digital")
        ) { savePref(SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, it); renderSectionContent("screensaver") }

        addChoiceChips(
            "تاريخ شاشة التوقف",
            listOf("both" to "هجري + ميلادي", "hijri" to "هجري فقط", "gregorian" to "ميلادي فقط"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERDATEFORMAT, "both")
        ) { savePref(SettingsStore.KEY_SCREENSAVERDATEFORMAT, it); renderSectionContent("screensaver") }

        addFloatSliderRow("شفافية أذكار شاشة التوقف", SettingsStore.KEY_SCREENSAVERADHKARALPHA, 0.78f, 0.0f, 1.0f)
        addFloatSliderRow("شفافية بطاقة شاشة التوقف", SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.72f, 0.25f, 1.0f)

        addChoiceChips(
            "شريط التوقف المتحرك",
            listOf("all" to "أخبار + أسواق", "news" to "أخبار فقط", "markets" to "أسواق فقط", "hidden" to "مخفي"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all")
        ) { savePref(SettingsStore.KEY_SCREENSAVERTICKERMODE, it); renderSectionContent("screensaver") }

        addToggleRow("عكس موضع الساعة والبطاقة", SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
        addToggleRow("إظهار سطر الصلاة القادمة", SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE, true)
        addToggleRow("إظهار شريط المعلومات السفلي", SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)

        addSectionTitle("تبويبات شاشة التوقف الدوارة")
        renderTabToggleChips(sp, SettingsStore.KEY_SCREENSAVERTABS, "screensaver")
    }

    private fun renderCardSection(sp: android.content.SharedPreferences) {
        addToggleRow("إظهار البطاقة الرئيسية", SettingsStore.KEY_SHOWMAINCARD, true)
        addToggleRow("عكس موضع البطاقة والساعة", SettingsStore.KEY_SWAPCENTERSTAGE, false)
        addFloatSliderRow("حجم البطاقة", SettingsStore.KEY_CARDSCALE, 1.0f, 0.75f, 1.25f)
        addFloatSliderRow("شفافية البطاقة", SettingsStore.KEY_CARDALPHA, 0.66f, 0.20f, 1.0f)
        addStepperRow("سرعة التبديل التلقائي للتبويبات (ثانية)", SettingsStore.KEY_CARDROTATESECONDS, 12, 4, 60, 2)
        addToggleRow("توهج البطاقة", SettingsStore.KEY_CARDGLOW, true)
        addToggleRow("إضاءة البطاقة العلوية", SettingsStore.KEY_CARDLIGHT, true)
        addToggleRow("إطار البطاقة", SettingsStore.KEY_CARDFRAME, true)
        addToggleRow("إلغاء الضبابية للبطاقة (NoBlur)", SettingsStore.KEY_CARDNOBLUR, false)
        addToggleRow("وضع بطاقة الصور", SettingsStore.KEY_PHOTOCARDMODEHOME, false)

        addSectionTitle("التبويبات المفعّلة في البطاقة")
        renderTabToggleChips(sp, SettingsStore.KEY_ENABLEDTABS, "card")

        addSectionTitle("الدوري والفريق المفضل")
        val sports = sportsCache ?: try { JSONObject(readAssetText("data/main/sports.json")).also { sportsCache = it } } catch (_: Throwable) { null }
        val leaguesArr = sports?.optJSONArray("FAMOUS_LEAGUES_CATALOG") ?: JSONArray()
        val lPairs = ArrayList<Pair<String, String>>()
        for (i in 0 until leaguesArr.length()) {
            val l = leaguesArr.optJSONObject(i) ?: continue
            lPairs.add(l.optString("id") to l.optString("name"))
        }
        if (lPairs.isNotEmpty()) {
            addChoiceChips("الدوري المعروض", lPairs, SettingsStore.getStringSafely(sp, SettingsStore.KEY_LEAGUEID, "laliga")) {
                savePref(SettingsStore.KEY_LEAGUEID, it)
                renderSectionContent("card")
            }
        }
        val clubsArr = sports?.optJSONArray("INTERNATIONAL_CLUBS") ?: JSONArray()
        val tPairs = ArrayList<Pair<String, String>>()
        for (i in 0 until clubsArr.length()) {
            val t = clubsArr.optString(i)
            if (t.isNotBlank()) tPairs.add(t to t)
        }
        if (tPairs.isNotEmpty()) {
            addChoiceChips("الفريق المفضل", tPairs, SettingsStore.getStringSafely(sp, SettingsStore.KEY_FAVORITETEAM, "برشلونة")) {
                savePref(SettingsStore.KEY_FAVORITETEAM, it)
                renderSectionContent("card")
            }
        }
    }

    private fun renderDockSection(sp: android.content.SharedPreferences) {
        addToggleRow("إظهار شريط التطبيقات (Dock)", SettingsStore.KEY_SHOWAPPDOCK, true)
        addToggleRow("فتح شبكة التطبيقات بالسهم لأسفل من Dock", SettingsStore.KEY_OPENAPPSGRIDONDOCKDOWN, true)
        addFloatSliderRow("مقياس شريط التطبيقات", SettingsStore.KEY_DOCKSCALE, 1.0f, 0.75f, 1.35f)
        addFloatSliderRow("شفافية خلفية Dock", SettingsStore.KEY_DOCKBGALPHA, 0.65f, 0.0f, 1.0f)

        // Safe handling because DOCKGLOW can be Boolean or Float
        val curGlow = try {
            val raw = sp.all[SettingsStore.KEY_DOCKGLOW]
            when (raw) {
                is Boolean -> if (raw) 0.45f else 0.0f
                is Number -> raw.toFloat()
                else -> 0.45f
            }
        } catch (_: Throwable) { 0.45f }
        addFloatSliderRow("توهج أيقونة التركيز في Dock", SettingsStore.KEY_DOCKGLOW, curGlow, 0.0f, 1.0f)

        addChoiceChips(
            "شكل حاوية شريط التطبيقات",
            listOf("pill" to "كبسولة ناعمة", "rounded" to "مستطيل بحواف مستديرة"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "pill")
        ) { savePref(SettingsStore.KEY_DOCKSHAPE, it); renderSectionContent("dock") }

        addToggleRow("فرز حسب الاستخدام (مفضلة ذكية)", SettingsStore.KEY_SMARTFAVORITESENABLED, true)

        detailContainer.addView(makeActionBtn("📱 فتح شبكة التطبيقات وإدارة المفضلة") {
            startActivity(Intent(this, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
        }.apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(10)
        })
    }

    private fun renderTopbarSection(sp: android.content.SharedPreferences) {
        addFloatSliderRow("شفافية الشريط العلوي", SettingsStore.KEY_TOPBARALPHA, 0.78f, 0.20f, 1.0f)
        addFloatSliderRow("حجم الشريط العلوي", SettingsStore.KEY_TOPBARSCALE, 1.0f, 0.75f, 1.30f)
        addToggleRow("النمط الدائري للأزرار", SettingsStore.KEY_TOPBARCIRCULARMODE, false)
        addToggleRow("عكس اتجاه الطقس والأزرار", SettingsStore.KEY_TOPBARSWAPPEDSIDES, false)
        addToggleRow("إظهار كبسولة الطقس", SettingsStore.KEY_SHOWTOPWEATHER, true)
        addToggleRow("إظهار أيقونة الواي فاي", SettingsStore.KEY_SHOWWIFIBADGE, true)
        addToggleRow("إبقاء شريط الأدوات مفتوحاً", SettingsStore.KEY_TOOLSPINNEDOPEN, false)
    }

    private fun renderInfobarSection(sp: android.content.SharedPreferences) {
        addToggleRow("إظهار شريط المعلومات السفلي", SettingsStore.KEY_SHOWCOMPACTBAR, true)
        addFloatSliderRow("شفافية شريط المعلومات", SettingsStore.KEY_COMPACTBARALPHA, 0.72f, 0.20f, 1.0f)
        addToggleRow("النمط الزجاجي لشريط المعلومات", SettingsStore.KEY_COMPACTBARGLASS, true)
        addToggleRow("إيقاف الضبابية (NoBlur)", SettingsStore.KEY_COMPACTBARNOBLUR, false)
        addToggleRow("عرض الصلاة القادمة", SettingsStore.KEY_SHOWCOMPACTPRAYER, true)
        addToggleRow("عرض المناسبة أو الملاحظة", SettingsStore.KEY_SHOWCOMPACTOCCASION, true)
        addToggleRow("عرض المباراة القادمة", SettingsStore.KEY_SHOWCOMPACTMATCH, true)
    }

    private fun renderTickerSection(sp: android.content.SharedPreferences) {
        addToggleRow("إظهار شريط الأخبار والعملات المتحرك", SettingsStore.KEY_SHOWTICKERBAR, true)
        addChoiceChips(
            "سرعة حركة الشريط",
            listOf("30" to "سريع", "45" to "متوسط", "65" to "هادئ"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_TICKERSPEED, "45")
        ) { savePref(SettingsStore.KEY_TICKERSPEED, it.toIntOrNull() ?: 45); renderSectionContent("ticker") }
        addFloatSliderRow("شفافية شريط الأخبار", SettingsStore.KEY_TICKERALPHA, 0.80f, 0.20f, 1.0f)
        addFloatSliderRow("حجم نص شريط الأخبار", SettingsStore.KEY_TICKERSCALE, 1.0f, 0.80f, 1.30f)
        addToggleRow("تلوين الشريط بلون السمة التكيفي", SettingsStore.KEY_TICKERADAPTIVECOLOR, true)

        addSectionTitle("الأقسام المعروضة في الشريط")
        val curSections = parseStringSet(SettingsStore.getStringSafely(sp, SettingsStore.KEY_TICKERSECTIONS, "[\"markets\",\"localNews\",\"worldNews\",\"techNews\",\"sportsNews\"]"))
        val secDefs = listOf(
            "markets" to "العملات والمعادن",
            "localNews" to "أخبار محلية",
            "worldNews" to "أخبار عالمية",
            "techNews" to "التقنية",
            "sportsNews" to "الرياضة"
        )
        addMultiToggleChips(secDefs, curSections) { nextSet ->
            val arr = JSONArray()
            nextSet.forEach { arr.put(it) }
            savePref(SettingsStore.KEY_TICKERSECTIONS, arr.toString())
            renderSectionContent("ticker")
        }
    }

    private fun renderFontsSection(sp: android.content.SharedPreferences) {
        addChoiceChips("خط الواجهة العام", FONTS, SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal")) {
            savePref(SettingsStore.KEY_FONTUI, it); renderSectionContent("fonts")
        }
        addChoiceChips("خط الساعة الرقمية", FONTS, SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTCLOCK, "cairo")) {
            savePref(SettingsStore.KEY_FONTCLOCK, it); renderSectionContent("fonts")
        }
        addChoiceChips("خط القرآن والحديث والأذكار", FONTS, SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri")) {
            savePref(SettingsStore.KEY_FONTSACRED, it); renderSectionContent("fonts")
        }
        addFloatSliderRow("مقياس حجم الخط العام", SettingsStore.KEY_FONTSCALE, 1.0f, 0.85f, 1.25f)
        addChoiceChips(
            "سُمك الخط",
            listOf("400" to "عادي", "500" to "متوسط", "700" to "عريض"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTWEIGHTMODE, "500")
        ) { savePref(SettingsStore.KEY_FONTWEIGHTMODE, it); renderSectionContent("fonts") }
    }

    private fun renderModesSection(sp: android.content.SharedPreferences) {
        addSectionTitle("أوضاع الأداء والواجهة")
        addToggleRow("الوضع فائق السلاسة (Ultra Smooth)", SettingsStore.KEY_ULTRASMOOTHMODE, false)
        addToggleRow("وضع السلاسة المتوازنة", SettingsStore.KEY_BALANCEDSMOOTHMODE, false)
        addToggleRow("وضع التلفاز السلس", SettingsStore.KEY_TVSMOOTHMODE, false)
        addToggleRow("الوضع الاحترافي (Pro)", SettingsStore.KEY_PROMODE, false)
        addToggleRow("القائمة المبسطة (Simple List)", SettingsStore.KEY_SIMPLELISTMODE, false)
        addToggleRow("شبكة التطبيقات المباشرة", SettingsStore.KEY_GRIDLISTMODE, false)

        addSectionTitle("الحركة والأصوات")
        addToggleRow("حركة الأيقونات في الرئيسية", SettingsStore.KEY_ICONMOTIONHOME, true)
        addToggleRow("حركة الأيقونات في البطاقة", SettingsStore.KEY_ICONMOTIONCARD, true)
        addToggleRow("حركة الأيقونات في شاشة التوقف", SettingsStore.KEY_ICONMOTIONSS, true)
        addToggleRow("أصوات التفاعل داخل الواجهة", SettingsStore.KEY_UISOUNDSENABLED, false)
    }

    private fun renderModalsSection(sp: android.content.SharedPreferences) {
        addToggleRow("تبديل النوافذ الفرعية تلقائياً", SettingsStore.KEY_MODALAUTOROTATE, false)
        addStepperRow("مدة التبديل التلقائي (ثانية)", SettingsStore.KEY_MODALROTATESECONDS, 15, 5, 60, 5)
        addToggleRow("إظهار تلميحات أزرار الريموت", SettingsStore.KEY_SHOWNAVHINTS, true)
        addToggleRow("تمويه الخلفية (Modal Veil)", SettingsStore.KEY_MODALVEILMODE, false)
    }

    private fun renderNotificationsSection(sp: android.content.SharedPreferences) {
        addToggleRow("تفعيل الإشعارات الذكية", SettingsStore.KEY_NOTIFICATIONSENABLED, true)
        addToggleRow("تذكير الملاحظات والمهام", SettingsStore.KEY_NOTIFTASKS, true)
        addToggleRow("تنبيه أعياد الميلاد والذكريات", SettingsStore.KEY_NOTIFBIRTHDAYS, true)
        addToggleRow("تنبيه المناسبات الإسلامية", SettingsStore.KEY_NOTIFISLAMIC, true)
        addToggleRow("تنبيه المناسبات الوطنية", SettingsStore.KEY_NOTIFNATIONAL, true)
        addToggleRow("تنبيه المناسبات العالمية", SettingsStore.KEY_NOTIFGLOBAL, false)
        addStepperRow("التذكير المسبق بالأيام", SettingsStore.KEY_NOTIFLEADDAYS, 1, 0, 7, 1)
        addStepperRow("التذكير المسبق بالساعات", SettingsStore.KEY_NOTIFLEADHOURS, 2, 0, 24, 1)
        addToggleRow("ساعات الهدوء الليلية", SettingsStore.KEY_NOTIFQUIETENABLED, false)
        addToggleRow("صوت تنبيه الإشعارات", SettingsStore.KEY_NOTIFSOUND, false)
    }

    private fun renderDeviceSection() {
        val ip = resolveDeviceIp().ifBlank { "غير متصل" }
        addInfoCard("عنوان الشبكة المحلي (IP)", ip)

        detailContainer.addView(makeRowAction("إعدادات النظام الكاملة", "فتح") {
            launchFirst(
                Intent(Settings.ACTION_SETTINGS),
                Intent("android.settings.SETTINGS"),
                Intent(Settings.ACTION_SETTINGS).setComponent(ComponentName("com.android.tv.settings", "com.android.tv.settings.MainSettings"))
            )
        })
        detailContainer.addView(makeRowAction("إعدادات الواي فاي والشبكة", "فتح") {
            launchFirst(Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS))
        })
        detailContainer.addView(makeRowAction("إعدادات الشاشة والعرض", "فتح") {
            launchFirst(Intent(Settings.ACTION_DISPLAY_SETTINGS), Intent(Settings.ACTION_DREAM_SETTINGS))
        })
        detailContainer.addView(makeRowAction("إدارة التطبيقات المثبتة", "فتح") {
            launchFirst(Intent(Settings.ACTION_APPLICATION_SETTINGS))
        })
        detailContainer.addView(makeRowAction("معلومات تطبيق اللانشر في النظام", "فتح") {
            launchFirst(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })
    }

    private fun renderSetupSection(sp: android.content.SharedPreferences) {
        val canOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(this) else true
        addInfoCard("إذن الظهور فوق التطبيقات", if (canOverlay) "مفعّل ✓" else "غير مفعّل — يُنصح بتفعيله للأذان والإشعارات")

        detailContainer.addView(makeRowAction("تعيين كتطبيق شاشة رئيسية (Home Launcher)", "طلب التعيين") {
            requestDefaultHomeRole()
        })
        detailContainer.addView(makeRowAction("معالج الإعداد اللاسلكي (ADB Wireless)", "تشغيل المعالج") {
            startActivity(Intent(this, SetupActivity::class.java).putExtra("undo", false))
        })
        detailContainer.addView(makeRowAction("إذن الظهور فوق التطبيقات (Overlay)", "فتح الإذن") {
            launchFirst(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            )
        })
        detailContainer.addView(makeRowAction("إعادة تشغيل جولة الترحيب (Onboarding)", "تشغيل") {
            startActivity(Intent(this, OnboardingActivity::class.java).putExtra("accentColor", accentColor))
            finish()
        })
    }

    private fun renderBackupSection(sp: android.content.SharedPreferences) {
        val file = File(filesDir, "launcher_state.json")
        val sizeKb = if (file.exists()) (file.length() / 1024.0).let { String.format(Locale.US, "%.1f KB", it) } else "غير منشأ"
        addInfoCard("ملف الذاكرة الدائمة (launcher_state.json)", "الحجم: $sizeKb   •   عدد الإعدادات: ${sp.all.size}")

        if (selfCheckSummary.isNotBlank()) {
            addInfoCard("نتيجة الفحص الذاتي", selfCheckSummary)
        }

        detailContainer.addView(makeRowAction("حفظ نسخة احتياطية فورية للذاكرة", "حفظ الآن") {
            SettingsStore.savePersistentState(this)
            renderSectionContent("backup")
        })
        detailContainer.addView(makeRowAction("تشغيل الفحص الذاتي للنظام والأصول", "فحص") {
            selfCheckSummary = runQuickSelfCheck()
            renderSectionContent("backup")
        })
        detailContainer.addView(
            makeRowAction(
                if (resetArmed) "اضغط مجدداً لتأكيد إعادة ضبط جميع الإعدادات!" else "إعادة ضبط الإعدادات الافتراضية",
                if (resetArmed) "تأكيد نهائي ⚠️" else "إعادة ضبط"
            ) {
                if (!resetArmed) {
                    resetArmed = true
                    renderSectionContent("backup")
                } else {
                    resetArmed = false
                    sp.edit().clear().commit()
                    File(filesDir, "launcher_state.json").delete()
                    SettingsStore.ensureDefaults(this)
                    sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(packageName))
                    updateLivePreview()
                    renderSectionContent("backup")
                }
            }
        )
    }

    private fun renderTabToggleChips(sp: android.content.SharedPreferences, prefKey: String, sectionToRefresh: String) {
        val curTabs = parseStringSet(SettingsStore.getStringSafely(sp, prefKey, "[\"prayer\",\"weather\",\"news\",\"standings\",\"matches\",\"sacred\",\"notes\"]"))
        addMultiToggleChips(HOME_TABS, curTabs) { nextSet ->
            if (nextSet.isNotEmpty()) {
                val arr = JSONArray()
                nextSet.forEach { arr.put(it) }
                savePref(prefKey, arr.toString())
                renderSectionContent(sectionToRefresh)
            }
        }
    }

    // ---- Reusable TV UI Controls ----

    private fun addSectionTitle(label: String) {
        detailContainer.addView(TextView(this).apply {
            text = label
            setTextColor(accentColor)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(12), 0, dp(6))
        })
    }

    private fun addInfoCard(title: String, body: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(190, 22, 31, 48))
                setStroke(dp(1), Color.rgb(48, 60, 84))
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        card.addView(TextView(this).apply {
            text = title
            setTextColor(accentColor)
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        card.addView(TextView(this).apply {
            text = body
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(0, dp(2), 0, 0)
        })
        detailContainer.addView(card)
    }

    private fun addToggleRow(label: String, key: String, defVal: Boolean) {
        val sp = SettingsStore.prefs(this)
        val cur = SettingsStore.getBooleanSafely(sp, key, defVal)
        val row = makeRowAction(label, if (cur) "مفعّل ✓" else "معطّل") {
            val next = !SettingsStore.getBooleanSafely(SettingsStore.prefs(this), key, defVal)
            savePref(key, next)
            renderSectionContent(activeSectionId)
        }
        detailContainer.addView(row)
    }

    private fun addStepperRow(label: String, key: String, defVal: Int, minVal: Int, maxVal: Int, step: Int) {
        val sp = SettingsStore.prefs(this)
        val cur = SettingsStore.getIntSafely(sp, key, defVal).coerceIn(minVal, maxVal)
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val titleTv = TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 14.5f
        }
        val minusBtn = makeActionBtn("−") {
            val nxt = (cur - step).coerceAtLeast(minVal)
            savePref(key, nxt)
            renderSectionContent(activeSectionId)
        }
        val valTv = TextView(this).apply {
            text = "  $cur  "
            setTextColor(accentColor)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val plusBtn = makeActionBtn("＋") {
            val nxt = (cur + step).coerceAtMost(maxVal)
            savePref(key, nxt)
            renderSectionContent(activeSectionId)
        }
        wrap.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        wrap.addView(minusBtn)
        wrap.addView(valTv)
        wrap.addView(plusBtn)
        detailContainer.addView(wrap)
    }

    private fun addFloatSliderRow(label: String, key: String, defVal: Float, minVal: Float, maxVal: Float) {
        val sp = SettingsStore.prefs(this)
        val cur = SettingsStore.getFloatSafely(sp, key, defVal).coerceIn(minVal, maxVal)
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 14.5f
        }
        val pctTv = TextView(this).apply {
            text = "${(cur * 100).roundToInt()}%"
            setTextColor(accentColor)
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(pctTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            max = 100
            progress = (((cur - minVal) / (maxVal - minVal).coerceAtLeast(0.01f)) * 100f).roundToInt().coerceIn(0, 100)
            isSoundEffectsEnabled = false
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val v = minVal + (p / 100f) * (maxVal - minVal)
                    pctTv.text = "${(v * 100).roundToInt()}%"
                    savePref(key, v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })
        detailContainer.addView(wrap)
    }

    private fun addIntSliderRow(label: String, key: String, curVal: Int, minVal: Int, maxVal: Int) {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 14.5f
        }
        val valTv = TextView(this).apply {
            text = "$curVal%"
            setTextColor(accentColor)
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(valTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            max = (maxVal - minVal).coerceAtLeast(1)
            progress = (curVal - minVal).coerceIn(0, max)
            isSoundEffectsEnabled = false
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val v = minVal + p
                    valTv.text = "$v%"
                    savePref(key, v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })
        detailContainer.addView(wrap)
    }

    private fun addChoiceChips(
        label: String,
        options: List<Pair<String, String>>,
        selectedId: String,
        onSelect: (String) -> Unit
    ) {
        detailContainer.addView(TextView(this).apply {
            text = label
            setTextColor(Color.rgb(206, 218, 236))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(6), 0, dp(6))
        })

        var currentRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(8))
        }
        var countInRow = 0
        for ((id, textLabel) in options) {
            val isSel = id == selectedId
            val chip = TextView(this).apply {
                text = textLabel
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
                styleChip(this, focused = false, selected = isSel)
                setOnFocusChangeListener { _, f -> styleChip(this, f, isSel) }
                setOnClickListener { onSelect(id) }
            }
            currentRow.addView(chip)
            countInRow++
            if (countInRow >= 3) {
                detailContainer.addView(currentRow)
                currentRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 0, 0, dp(8))
                }
                countInRow = 0
            }
        }
        if (countInRow > 0) detailContainer.addView(currentRow)
    }

    private fun addMultiToggleChips(
        options: List<Pair<String, String>>,
        activeSet: Set<String>,
        onChange: (LinkedHashSet<String>) -> Unit
    ) {
        var currentRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(8))
        }
        var countInRow = 0
        for ((id, textLabel) in options) {
            val isSel = activeSet.contains(id)
            val chip = TextView(this).apply {
                text = (if (isSel) "✓ " else "") + textLabel
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
                styleChip(this, focused = false, selected = isSel)
                setOnFocusChangeListener { _, f -> styleChip(this, f, isSel) }
                setOnClickListener {
                    val next = LinkedHashSet(activeSet)
                    if (next.contains(id)) next.remove(id) else next.add(id)
                    onChange(next)
                }
            }
            currentRow.addView(chip)
            countInRow++
            if (countInRow >= 3) {
                detailContainer.addView(currentRow)
                currentRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 0, 0, dp(8))
                }
                countInRow = 0
            }
        }
        if (countInRow > 0) detailContainer.addView(currentRow)
    }

    private fun makeRowAction(label: String, badgeText: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val left = TextView(this).apply {
            text = label
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        val right = TextView(this).apply {
            text = badgeText
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) })
        row.addView(right)

        fun applyStyle(f: Boolean) {
            row.background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(if (f) accentColor else Color.argb(185, 23, 31, 48))
                setStroke(dp(1), if (f) Color.WHITE else Color.rgb(48, 59, 82))
            }
            left.setTextColor(if (f) Color.rgb(18, 24, 38) else Color.WHITE)
            right.setTextColor(if (f) Color.rgb(18, 24, 38) else accentColor)
        }
        applyStyle(false)
        row.setOnFocusChangeListener { _, f -> applyStyle(f) }
        row.setOnClickListener { onClick() }
        return row
    }

    private fun makeActionBtn(label: String, onClick: () -> Unit): TextView {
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
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleChip(this, f, false) }
            setOnClickListener { onClick() }
        }
    }

    private fun styleNavBtn(tv: TextView, focused: Boolean, selected: Boolean) {
        val bg = when {
            focused -> chipFocusedBg
            selected -> chipSelectedBg
            else -> chipIdleBg
        }
        tv.background = bg.constantState?.newDrawable()?.mutate() ?: bg
        tv.setTextColor(if (focused) Color.rgb(18, 24, 38) else if (selected) accentColor else Color.WHITE)
    }

    private fun styleChip(tv: TextView, focused: Boolean, selected: Boolean) {
        val bg = when {
            focused -> chipFocusedBg
            selected -> chipSelectedBg
            else -> chipIdleBg
        }
        tv.background = bg.constantState?.newDrawable()?.mutate() ?: bg
        tv.setTextColor(if (focused) Color.rgb(18, 24, 38) else if (selected) accentColor else Color.WHITE)
    }

    // ---- Helpers & Persistence ----

    private fun savePref(key: String, value: Any?) {
        SettingsStore.updatePrefs(this, mapOf(key to value), broadcast = true)
        updateLivePreview()
    }

    private fun parseStringSet(raw: String): LinkedHashSet<String> {
        val set = LinkedHashSet<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) set.add(s)
            }
        } catch (_: Throwable) {
        }
        return set
    }

    private fun readLocationJson(): JSONObject {
        val raw = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_LOCATION, "")
        return try { JSONObject(raw) } catch (_: Throwable) { JSONObject() }
    }

    private fun readAssetText(path: String): String {
        return try {
            assets.open(path).bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        } catch (_: Throwable) {
            ""
        }
    }

    private fun launchFirst(vararg intents: Intent) {
        for (i in intents) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(i)
                return
            } catch (_: Throwable) {
            }
        }
    }

    private fun requestDefaultHomeRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val rm = getSystemService(Context.ROLE_SERVICE) as? RoleManager
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    startActivity(rm.createRequestRoleIntent(RoleManager.ROLE_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    return
                }
            } catch (_: Throwable) {
            }
        }
        launchFirst(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    private fun resolveDeviceIp(): String {
        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val ip = wm?.connectionInfo?.ipAddress ?: 0
            if (ip != 0) return "${ip and 0xff}.${(ip shr 8) and 0xff}.${(ip shr 16) and 0xff}.${(ip shr 24) and 0xff}"
        } catch (_: Throwable) {
        }
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        addr.hostAddress?.let { if (it.isNotBlank()) return it }
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return ""
    }

    private fun runQuickSelfCheck(): String {
        val checks = listOf(
            "المدن" to "data/cities/cities.json",
            "المصحف" to "quran/madinah_pages.txt",
            "الحديث" to "hadith/index.txt",
            "الأذكار" to "adhkar/adhkar.txt",
            "الأذان" to "data/adhan/adhans.json",
            "الإذاعات" to "data/radio/radios.json"
        )
        val ok = checks.count { (_, p) ->
            try { assets.open(p).close(); true } catch (_: Throwable) { false }
        }
        return "سليم ($ok / ${checks.size} حزمة أصول نشطة)  •  الوضع الأصلي: 100% Native"
    }

    private fun startClockTicker() {
        val r = object : Runnable {
            override fun run() {
                if (!isFinishing) {
                    updateLivePreview()
                    handler.postDelayed(this, 1000L)
                }
            }
        }
        clockRunnable = r
        handler.postDelayed(r, 1000L)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (detailContainer.hasFocus()) {
                navButtons[activeSectionId]?.requestFocus()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        clockRunnable?.let { handler.removeCallbacks(it) }
        clockRunnable = null
        SettingsStore.savePersistentState(this)
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun finish() {
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}