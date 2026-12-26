package com.wael.tvlauncher

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.LruCache
import android.view.FocusFinder
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.athan.AdhanAudioService
import com.wael.tvlauncher.athan.AthanScheduler
import com.wael.tvlauncher.athan.AthanService
import com.wael.tvlauncher.athan.OverlayDesignBuilder
import com.wael.tvlauncher.setup.SetupActivity
import com.wael.tvlauncher.shared.NativeCenterCardView
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.R as SharedR
import com.wael.tvlauncher.shared.SettingsStore
import com.wael.tvlauncher.updater.AppUpdater
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class SettingsActivity : Activity() {

    private data class SectionDef(val id: String, val iconRes: Int, val title: String, val subtitle: String)

    companion object {
        private val SECTIONS = listOf(
            SectionDef("appearance", R.drawable.ic_sec_appearance, "المظهر والساعة", "الخلفيات، السمة التكيفية، الأداء، الساعة والتاريخ والأذكار"),
            SectionDef("location", R.drawable.ic_sec_location, "الموقع والمدينة", "الدولة والمدينة، GPS والبحث المباشر وحساب المواقيت"),
            SectionDef("radioWorship", R.drawable.ic_sec_radio_worship, "الإذاعة والأذان", "كتالوج 1286 محطة، المفضلة، المؤذن، التعديلات والاختبار"),
            SectionDef("screensaver", R.drawable.ic_sec_screensaver, "شاشة التوقف", "المعاينة الحية، ساعة التوقف، الحماية، الشريط والتبويبات"),
            SectionDef("card", R.drawable.ic_sec_card, "البطاقة والتبويبات", "الإضاءة، التبويبات، الرياضة، إمساكية رمضان والأخبار"),
            SectionDef("detailWindows", R.drawable.ic_sec_detail, "نوافذ التوسعة والتفاصيل", "تبويبات نافذة التفاصيل، الترتيب، التقليب التلقائي وشريط التقدم"),
            SectionDef("dock", R.drawable.ic_sec_dock, "شريط التطبيقات", "التكبير، الشكل (8 أشكال)، التوهج، المفضلة وترتيب التطبيقات"),
            SectionDef("topbar", R.drawable.ic_sec_topbar, "الشريط العلوي", "الشفافية، الحجم، الإخفاء والترتيب والشريط الدائري"),
            SectionDef("infobar", R.drawable.ic_sec_infobar, "شريط المعلومات", "تخصيص الخانات الثلاث والشفافية والتصميم الزجاجي"),
            SectionDef("ticker", R.drawable.ic_sec_ticker, "شريط الأخبار والعملات", "السرعة، الأقسام، أزواج العملات والسلع والمعادن"),
            SectionDef("fonts", R.drawable.ic_sec_fonts, "الخطوط والأحجام", "خط الواجهة، القرآن، الساعة، الوزن ومقياس الخط"),
            SectionDef("notifications", R.drawable.ic_sec_notifications, "الإشعارات", "المهام، الأعياد، المناسبات، التكرار وساعات الهدوء"),
            SectionDef("kids", R.drawable.ic_sec_kids, "الإضافات", "واحة الأطفال، المكتبة الإسلامية، الخلفيات الحية وأدوات صيانة التلفاز"),
            SectionDef("device", R.drawable.ic_pill_device, "إعدادات الجهاز", "النظام، الواي فاي، العرض، الصوت، الشاشة وعنوان الشبكة"),
            SectionDef("setup", R.drawable.ic_sec_setup, "الإعداد المتقدم", "معالج التثبيت، اللانشر الافتراضي، شاشة التوقف والأذونات"),
            SectionDef("backup", R.drawable.ic_sec_backup, "النسخ والتهيئة", "حفظ، تصدير واستيراد JSON، الفحص الذاتي وإعادة الضبط"),
            SectionDef("copyright", R.drawable.ic_sec_copyright, "الحقوق والملكية الفكرية", "بيان الملكية، الترخيص وبصمة التوقيع الرقمية SHA-256")
        )

        private val DEFAULT_WALLPAPERS = listOf(
            "0" to "شروق وادي أريحا",
            "1" to "وادي الزيتون الضبابي",
            "2" to "شفق الساحل الأزرق",
            "3" to "غسق البحيرة الجبلية"
        )

        private val DEFAULT_WALLPAPER_THUMBS = listOf(
            "images/wallpapers/wallpaper_desert_sunrise_1796509235907.jpg",
            "images/wallpapers/wallpaper_emerald_valley_1796509235868.jpg",
            "images/wallpapers/wallpaper_twilight_coast_1796509236364.jpg",
            "images/wallpapers/wallpaper_alpine_dusk_1796509236632.jpg"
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

        private val ALL_TABS = listOf(
            "prayer" to "مواقيت الصلاة",
            "imsakiyyah" to "إمساكية رمضان",
            "weather" to "الطقس",
            "news" to "الأخبار",
            "standings" to "جدول الترتيب",
            "matches" to "المباريات",
            "sacred" to "قرآن وحديث",
            "notes" to "المذكرة والمهام",
            "birthdays" to "أعياد الميلاد والوفاة",
            "islamicEvents" to "المناسبات الإسلامية",
            "nationalEvents" to "المناسبات الوطنية",
            "globalEvents" to "المناسبات العالمية",
            "worldNews" to "أخبار عالمية",
            "localNews" to "أخبار محلية",
            "techNews" to "أخبار تقنية"
        )

        private val SLOT_TYPE_OPTIONS = listOf(
            "prayer" to "الصلاة القادمة",
            "islamicEvents" to "المناسبات الدينية",
            "match" to "المباراة القادمة",
            "notes" to "المذكرة والمهام",
            "birthdays" to "أعياد الميلاد والوفاة",
            "nationalEvents" to "المناسبات الوطنية",
            "globalEvents" to "المناسبات العالمية",
            "weather" to "الطقس"
        )

        private val PRAYER_KEYS = listOf(
            "fajr" to "الفجر",
            "dhuhr" to "الظهر",
            "asr" to "العصر",
            "maghrib" to "المغرب",
            "isha" to "العشاء"
        )

        private val OFFSET_KEYS = listOf(
            "fajr" to "الفجر",
            "sunrise" to "الشروق",
            "dhuhr" to "الظهر",
            "asr" to "العصر",
            "maghrib" to "المغرب",
            "isha" to "العشاء"
        )

        private const val REQ_PICK_WALLPAPER_IMAGE = 4201
        private const val REQ_PICK_WALLPAPER_FOLDER = 4202
        private const val MAX_FOLDER_WALLPAPERS = 40
        private const val KEY_LIVE_PREVIEW_ENABLED = "settingsLivePreviewEnabled"

        private val ioExecutor = Executors.newSingleThreadExecutor()
        private val thumbExecutor = Executors.newFixedThreadPool(4)
        private val thumbMemCache: LruCache<String, Bitmap> =
            object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
                override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
            }

        fun launchSettings(context: Context, accentColor: Int, section: String? = null) {
            val intent = Intent(context, SettingsActivity::class.java).putExtra("accentColor", accentColor)
            if (!section.isNullOrBlank()) intent.putExtra("section", section)
            context.startActivity(intent)
        }
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var pageBgColor: Int = Color.rgb(12, 17, 27)
    private var activeSectionId: String = "appearance"

    private lateinit var activityRootFrame: FrameLayout
    private lateinit var rootLayout: LinearLayout
    private lateinit var drawerShell: LinearLayout
    private var livePreviewOverlay: FrameLayout? = null
    private var livePreviewIsReminder: Boolean = false
    private val livePreviewAnimators = ArrayList<android.animation.ObjectAnimator>()
    private var livePreviewAutoHide: Runnable? = null
    private lateinit var navRecycler: RecyclerView
    private lateinit var navAdapter: NavSectionAdapter
    private var navItemsSnapshot: List<SectionDef> = emptyList()
    private lateinit var detailTitleView: TextView
    private lateinit var detailSubView: TextView
    private lateinit var detailScroll: ScrollView
    private lateinit var detailContainer: LinearLayout
    private lateinit var closeHeaderBtn: TextView
    private val navButtons = HashMap<String, TextView>()

    // Live Ambient & Smart Section Preview Widgets (Column 3)
    private lateinit var previewCard: LinearLayout
    private lateinit var previewPaneTitle: TextView
    private lateinit var previewToggleBtn: TextView
    private lateinit var previewDisabledHint: TextView
    private lateinit var previewAmbientGroup: LinearLayout
    private lateinit var previewSmartBox: LinearLayout
    private lateinit var previewClockView: TextView
    private lateinit var previewDateView: TextView
    private lateinit var previewLocationView: TextView
    private lateinit var previewWeatherCapsule: LinearLayout
    private lateinit var previewWeatherTitle: TextView
    private lateinit var previewWeatherSub: TextView
    private lateinit var previewWeatherDivider: View
    private lateinit var previewAdhkarPill: TextView
    private lateinit var previewBgSwatchLabel: TextView
    private lateinit var previewBgSwatchBox: LinearLayout
    private var previewUpdateRunnable: Runnable? = null
    private var lastSmartPreviewSig: String = ""
    private var focusedScreensaverGroup: String = "overview"
    private var focusedElementPreview: String = "none" // none | weather | adhkar | ss_weather | ss_adhkar
    private var activeSpotlightWeatherCard: LinearLayout? = null
    private var activeSpotlightWeatherDivider: View? = null
    private var activeSpotlightWeatherMeta: TextView? = null
    private var activeSpotlightAdhkarCard: LinearLayout? = null
    private var activeSpotlightAdhkarMeta: TextView? = null
    private var previewWeatherGlyphContainer: FrameLayout? = null
    private var previewWeatherGlyph: NativeCenterCardView.WeatherGlyphView? = null
    private var previewWeatherGlyphKey: String = ""
    private var previewWeatherMotionAnimator: Animator? = null
    private var spotlightWeatherMotionAnimator: Animator? = null
    private val smartPreviewOverlayAnimators = ArrayList<ObjectAnimator>()
    private var hoveredAdhanStyleId: String? = null
    private var hoveredReminderStyleId: String? = null
    private var hoveredWeatherMotion: String? = null
    private var hoveredThemeModeId: String? = null

    private lateinit var chipIdleBg: GradientDrawable
    private lateinit var chipSelectedBg: GradientDrawable
    private lateinit var chipFocusedBg: GradientDrawable
    private lateinit var navSelectedIdleBg: GradientDrawable
    private lateinit var previewToggleFocusedBg: GradientDrawable
    private lateinit var previewToggleOnBg: GradientDrawable
    private lateinit var previewToggleOffBg: GradientDrawable
    private var globalFocusListener: android.view.ViewTreeObserver.OnGlobalFocusChangeListener? = null

    private val handler = Handler(Looper.getMainLooper())
    private val pendingSliderCommits = ArrayList<Runnable>()
    private val seekStepHandlers = java.util.WeakHashMap<SeekBar, (Int) -> Unit>()
    private var clockRunnable: Runnable? = null
    private var openedSectionId: String? = null
    private var hoveredNavSectionId: String? = null
    private var isNavLocked: Boolean = false
    private var locationShownLimit: Int = 24
    private var radioShownLimit: Int = 24

    private var selectedCountryCode: String = "PS"
    private var citySearchQuery: String = ""
    private var radioSearchQuery: String = ""
    private var radioTab: String = "general"
    private var teamSearchQuery: String = ""
    private var radioSubTab: String = "radio" // "radio" or "adhan"
    private var cardSubTab: String = "card" // "card", "sports", "imsakiyyah", "news"
    private var appearanceSubTab: String = "bg" // "bg" or "clock"
    private var wpFetchStatus: String = ""
    private var photoFetchStatus: String = ""
    private var wpTransitionPreviewToken: Int = 0
    private var lastRenderedWpTransitionToken: Int = 0
    private var lastRenderedWpIdx: Int = -1
    private var appearancePreviewWpView: ImageView? = null
    private var locSearchStatus: String = ""
    private var onlineCities: List<JSONObject> = emptyList()
    private var resetArmed: Boolean = false
    private var selfCheckSummary: String = ""
    private var backupStatusText: String = ""
    private var updateStatusText: String = ""

    private var lastMinuteKey: Long = -1L
    private var cachedNextPrayerLine: String = ""
    private var pendingRestoreTag: String? = null
    private var pendingRestoreScrollY: Int = -1
    private var suppressFocusGuard: Boolean = false
    private var reenableCloseBtnRunnable: Runnable? = null
    private var isRebuildingAccent: Boolean = false
    private var lastDetailFocus: View? = null
    private var accentReceiver: BroadcastReceiver? = null

    @Volatile private var countriesCache: JSONArray? = null
    @Volatile private var citiesCache: JSONArray? = null
    @Volatile private var sportsCache: JSONObject? = null
    @Volatile private var radioMainCache: JSONObject? = null
    @Volatile private var radioAllCache: JSONArray? = null
    @Volatile private var adhansCache: JSONObject? = null
    @Volatile private var newsCache: JSONObject? = null
    @Volatile private var fontsCache: JSONObject? = null
    @Volatile private var miscCache: JSONObject? = null
    @Volatile private var catalogsPreloaded: Boolean = false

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
        radioTab = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_RADIOCATALOGTAB, "general")
        if (radioTab.isBlank()) radioTab = "general"

        rebuildChipDrawables()

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(pageBgColor)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            isSoundEffectsEnabled = false
        }

        // Right in RTL: Drawer Shell (Nav + Section Controls)
        drawerShell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.argb(236, 17, 23, 36))
                setStroke(dp(1), Color.argb(105, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            setPadding(dp(12), dp(7), dp(12), dp(7))
        }

        val drawerHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(3))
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
            textSize = 12.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        titleCol.addView(detailTitleView)
        titleCol.addView(detailSubView)

        closeHeaderBtn = makeActionBtn("إغلاق", focusTag = "hdr:close") { finish() }
        drawerHeader.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        drawerHeader.addView(closeHeaderBtn)
        drawerShell.addView(drawerHeader)

        val splitDrawer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        navAdapter = NavSectionAdapter()
        navRecycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@SettingsActivity, LinearLayoutManager.VERTICAL, false)
            adapter = navAdapter
            setHasFixedSize(true)
            setItemViewCacheSize(SECTIONS.size)
            itemAnimator = null
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isFocusable = false
            isFocusableInTouchMode = false
            clipToPadding = false
            setPadding(0, dp(2), 0, dp(36))
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        }
        submitNavSections(SECTIONS)
        splitDrawer.addView(
            navRecycler,
            LinearLayout.LayoutParams(dp(188), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(10) }
        )

        detailScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isSmoothScrollingEnabled = true
            isFocusable = false
            isFocusableInTouchMode = false
            clipToPadding = false
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(215, 13, 18, 30))
                setStroke(dp(1), Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            setPadding(dp(12), dp(6), dp(12), dp(38))
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        }
        detailContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = false
            isFocusableInTouchMode = false
            isSoundEffectsEnabled = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(16))
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        }
        detailScroll.addView(detailContainer)
        splitDrawer.addView(detailScroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        drawerShell.addView(splitDrawer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        previewCard = buildLivePreviewPane()

        rootLayout.addView(
            drawerShell,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.62f).apply { marginEnd = dp(10) }
        )
        rootLayout.addView(
            previewCard,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.78f)
        )

        val focusListener = android.view.ViewTreeObserver.OnGlobalFocusChangeListener { _, newFocus ->
            if (suppressFocusGuard || newFocus == null) return@OnGlobalFocusChangeListener
            if (isInsideDetail(newFocus)) {
                hoveredNavSectionId = null
                lastDetailFocus = newFocus
                ensureChildVisibleInScroll(detailScroll, detailContainer, newFocus)
                val nextElem = if (isLivePreviewEnabled()) detectFocusedElementPreview(newFocus) else "none"
                var needRefresh = false
                if (nextElem != focusedElementPreview) {
                    focusedElementPreview = nextElem
                    needRefresh = true
                }
                if (openedSectionId == "screensaver" && isLivePreviewEnabled()) {
                    val nextGrp = detectScreensaverFocusGroup(newFocus)
                    if (nextGrp != focusedScreensaverGroup) {
                        focusedScreensaverGroup = nextGrp
                        needRefresh = true
                    }
                }
                val fTag = newFocus.tag as? String ?: ""
                val nextAdhanHover = if (fTag.startsWith("chip:تصميم الإشعار العائم")) {
                    fTag.substringAfterLast(":").takeIf { id -> OverlayDesignBuilder.ADHAN_STYLES.any { it.first == id } }
                } else null
                if (nextAdhanHover != hoveredAdhanStyleId) {
                    hoveredAdhanStyleId = nextAdhanHover
                    needRefresh = true
                }
                val nextReminderHover = if (fTag.startsWith("chip:تصميم إشعارات التذكير")) {
                    fTag.substringAfterLast(":").takeIf { id -> OverlayDesignBuilder.REMINDER_STYLES.any { it.first == id } }
                } else null
                if (nextReminderHover != hoveredReminderStyleId) {
                    hoveredReminderStyleId = nextReminderHover
                    needRefresh = true
                }
                val nextWeatherHover = if (fTag.startsWith("chip:حركة أيقونة الطقس:")) {
                    fTag.substringAfterLast(":").takeIf { it in setOf("default", "static", "pulse", "float") }
                } else null
                if (nextWeatherHover != hoveredWeatherMotion) {
                    hoveredWeatherMotion = nextWeatherHover
                    needRefresh = true
                }
                val nextModeHover = if (fTag.startsWith("chip:الأوضاع التصميمية الجاهزة:") || fTag.startsWith("mode:")) {
                    fTag.substringAfterLast(":").takeIf { it in setOf("default", "oled_royal", "cinematic", "family_bright", "minimal_focus") }
                } else null
                if (nextModeHover != hoveredThemeModeId) {
                    hoveredThemeModeId = nextModeHover
                    needRefresh = true
                }
                if (needRefresh) {
                    scheduleLivePreviewRefresh(0L)
                }
            } else if (!isNavLocked) {
                hoveredAdhanStyleId = null
                hoveredReminderStyleId = null
                hoveredWeatherMotion = null
                hoveredThemeModeId = null
                val focusedNavEntry = navButtons.entries.firstOrNull { it.value === newFocus }
                if (focusedNavEntry != null) {
                    refreshNavStyles(focusedNavId = focusedNavEntry.key, showOpenedIdle = false)
                    val secIdx = SECTIONS.indexOfFirst { it.id == focusedNavEntry.key }
                    if (secIdx >= 0) ensureNavPositionVisible(secIdx)
                    if (hoveredNavSectionId != focusedNavEntry.key) {
                        hoveredNavSectionId = focusedNavEntry.key
                        focusedElementPreview = "none"
                        focusedScreensaverGroup = "overview"
                        if (isLivePreviewEnabled()) scheduleLivePreviewRefresh(0L)
                    }
                }
            }
        }
        globalFocusListener = focusListener
        rootLayout.viewTreeObserver.addOnGlobalFocusChangeListener(focusListener)

        activityRootFrame = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            isSoundEffectsEnabled = false
        }
        activityRootFrame.addView(
            rootLayout,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        setContentView(activityRootFrame)
        updateLivePreview()
        updateSectionHeader(activeSectionId)
        showSectionPlaceholder()
        navRecycler.post {
            val activeIdx = SECTIONS.indexOfFirst { it.id == activeSectionId }.coerceAtLeast(0)
            navRecycler.scrollToPosition(activeIdx)
            (navButtons[activeSectionId] ?: navRecycler.findViewHolderForAdapterPosition(activeIdx)?.itemView)?.requestFocus()
        }
        startClockTicker()
        preloadCatalogsAsync()

        val rx = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (!isFinishing && !isDestroyed) {
                    updateLivePreview()
                }
            }
        }
        accentReceiver = rx
        val filter = IntentFilter().apply {
            addAction("com.wael.tvlauncher.ACCENT_CHANGED")
            addAction("com.wael.tvlauncher.SETTINGS_CHANGED")
            addAction("com.wael.tvlauncher.TIME_SYNCED")
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(rx, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(rx, filter)
            }
        } catch (_: Throwable) { }
    }

    private fun preloadCatalogsAsync() {
        if (catalogsPreloaded) return
        ioExecutor.execute {
            try {
                if (countriesCache == null) {
                    countriesCache = try { JSONObject(readAssetText("data/cities/countries.json")).optJSONArray("countries") } catch (_: Throwable) { JSONArray() }
                }
                if (citiesCache == null) {
                    citiesCache = try { JSONObject(readAssetText("data/cities/cities.json")).optJSONArray("cities") } catch (_: Throwable) { JSONArray() }
                }
                if (sportsCache == null) {
                    sportsCache = try { JSONObject(readAssetText("data/main/sports.json")) } catch (_: Throwable) { JSONObject() }
                }
                if (radioMainCache == null) {
                    radioMainCache = try { JSONObject(readAssetText("data/main/radio_main.json")) } catch (_: Throwable) { JSONObject() }
                }
                if (radioAllCache == null) {
                    radioAllCache = try { JSONObject(readAssetText("data/radio/radios.json")).optJSONArray("stations") } catch (_: Throwable) { JSONArray() }
                }
                if (adhansCache == null) {
                    adhansCache = try { JSONObject(readAssetText("data/adhan/adhans.json")) } catch (_: Throwable) { JSONObject() }
                }
                if (newsCache == null) {
                    newsCache = try { JSONObject(readAssetText("data/main/news.json")) } catch (_: Throwable) { JSONObject() }
                }
                if (fontsCache == null) {
                    fontsCache = try { JSONObject(readAssetText("data/main/fonts_main.json")) } catch (_: Throwable) { JSONObject() }
                }
                if (miscCache == null) {
                    miscCache = try { JSONObject(readAssetText("data/main/misc.json")) } catch (_: Throwable) { JSONObject() }
                }
                catalogsPreloaded = true
                if (!isFinishing && openedSectionId != null && openedSectionId == activeSectionId && activeSectionId in setOf("location", "radioWorship", "card", "ticker", "fonts", "appearance")) {
                    runOnUiThread {
                        if (!isFinishing && openedSectionId == activeSectionId) {
                            if (activeSectionId == "location" || activeSectionId == "radioWorship") {
                                // These lists were waiting for the catalog; rebuild and keep the focused control.
                                rerenderKeepFocus()
                            } else if (!isInsideDetail(currentFocus)) {
                                renderSectionContent(activeSectionId, resetScroll = false)
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun updateSectionHeader(secId: String) {
        val def = SECTIONS.firstOrNull { it.id == secId } ?: SECTIONS.first()
        detailTitleView.text = def.title
        val iconPx = dp(24)
        val drawable = try {
            getDrawable(def.iconRes)?.mutate()?.apply {
                setBounds(0, 0, iconPx, iconPx)
                setTint(accentColor)
            }
        } catch (_: Throwable) { null }
        detailTitleView.compoundDrawablePadding = dp(10)
        detailTitleView.setCompoundDrawablesRelative(drawable, null, null, null)
        detailSubView.text = def.subtitle
    }

    private fun showSectionPlaceholder() {
        detailContainer.removeAllViews()
        detailContainer.addView(TextView(this).apply {
            text = "تنقّل بين الأقسام في القائمة اليمنى، ثم اضغط OK لفتح إعدادات القسم."
            setTextColor(Color.rgb(168, 184, 208))
            textSize = 14.5f
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(18), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        })
    }

    /** Blocks the right-column section list from taking focus or flashing while editing inside a section. */
    private fun lockNavColumn() {
        isNavLocked = true
        if (::navRecycler.isInitialized) {
            navRecycler.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }
    }

    /** Flushes pending section edits immediately (when requested), unlocks navList, and returns focus to the active section. */
    private fun unlockNavColumnAndFocusActive(commitChanges: Boolean): Boolean {
        if (commitChanges) {
            flushPendingSliders()
            flushDirtySettings()
            dispatchSessionBatchIfNeeded(markSessionSent = false)
        }
        focusedElementPreview = "none"
        focusedScreensaverGroup = "overview"
        activeSpotlightWeatherCard = null
        activeSpotlightWeatherDivider = null
        activeSpotlightWeatherMeta = null
        activeSpotlightAdhkarCard = null
        activeSpotlightAdhkarMeta = null
        hoveredAdhanStyleId = null
        hoveredReminderStyleId = null
        hoveredWeatherMotion = null
        hoveredThemeModeId = null
        isNavLocked = false
        if (::navRecycler.isInitialized) {
            navRecycler.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        }
        val activeIdx = SECTIONS.indexOfFirst { it.id == activeSectionId }.coerceAtLeast(0)
        val btn = navButtons[activeSectionId]
            ?: navButtons[SECTIONS.first().id]
            ?: navRecycler.findViewHolderForAdapterPosition(activeIdx)?.itemView
            ?: return false
        suppressFocusGuard = true
        try {
            refreshNavStyles(focusedNavId = activeSectionId, showOpenedIdle = false)
            btn.requestFocus()
        } finally {
            suppressFocusGuard = false
        }
        return true
    }

    /** Keeps strictly ONE highlighted item in the right-column section list (never leaves a sticky previous frame). */
    private fun refreshNavStyles(focusedNavId: String?, showOpenedIdle: Boolean) {
        for (sec in SECTIONS) {
            val btn = navButtons[sec.id] ?: continue
            val isFocused = if (focusedNavId != null) sec.id == focusedNavId else (!isNavLocked && btn.hasFocus())
            val isOpenedIdle = showOpenedIdle && !isFocused && openedSectionId != null && sec.id == openedSectionId
            styleNavBtn(btn, focused = isFocused, selected = isOpenedIdle)
        }
    }

    /** OK on a right-column section: load its content in the left column, lock right column, and move focus there. */
    private fun openSectionFromNav(secId: String) {
        flushPendingSliders()
        flushDirtySettings()
        activeSectionId = secId
        openedSectionId = secId
        hoveredNavSectionId = null
        lastDetailFocus = null
        pendingRestoreTag = null
        pendingRestoreScrollY = -1
        updateSectionHeader(secId)
        lockNavColumn()
        refreshNavStyles(focusedNavId = null, showOpenedIdle = true)
        renderSectionContent(secId, resetScroll = true)
        scheduleLivePreviewRefresh(0L)
        detailScroll.scrollTo(0, 0)
        val first = firstFocusableIn(detailContainer)
        if (first != null) {
            detailContainer.post {
                if (!isFinishing && openedSectionId == secId) {
                    try { first.requestFocus() } catch (_: Throwable) { }
                }
            }
        }
    }

    override fun onPause() {
        flushPendingSliders()
        SettingsStore.flushPendingPrefs(commitSync = false)
        flushDirtySettings()
        dispatchSessionBatchIfNeeded(markSessionSent = false)
        super.onPause()
    }

    @Deprecated("Back from the left column returns to the active section in the right column.")
    override fun onBackPressed() {
        flushPendingSliders()
        SettingsStore.flushPendingPrefs(commitSync = false)
        if (openedSectionId != null && (isNavLocked || isInsideDetail(currentFocus))) {
            if (unlockNavColumnAndFocusActive(commitChanges = true)) {
                return
            }
        }
        flushDirtySettings()
        super.onBackPressed()
    }

    private fun refreshAccentFromPrefs() {
        accentColor = SettingsStore.resolveAccentColor(this)
    }

    private fun rebuildChipDrawables() {
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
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
        navSelectedIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(128, (ar * 0.25f + 22).toInt(), (ag * 0.25f + 30).toInt(), (ab * 0.25f + 48).toInt()))
        }
        previewToggleFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            setColor(accentColor)
            setStroke(dp(1), Color.WHITE)
        }
        previewToggleOnBg = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            setColor(Color.argb(185, (ar * 0.25f + 16).toInt(), (ag * 0.25f + 26).toInt(), (ab * 0.25f + 42).toInt()))
            setStroke(dp(1), Color.argb(190, ar, ag, ab))
        }
        previewToggleOffBg = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            setColor(Color.argb(175, 24, 31, 47))
            setStroke(dp(1), Color.rgb(66, 78, 102))
        }
    }

    private fun isLivePreviewEnabled(): Boolean =
        SettingsStore.getBooleanSafely(SettingsStore.prefs(this), KEY_LIVE_PREVIEW_ENABLED, true)

    private fun updatePreviewToggleVisual() {
        if (!::previewToggleBtn.isInitialized) return
        val enabled = isLivePreviewEnabled()
        val focused = previewToggleBtn.hasFocus()
        previewToggleBtn.text = if (enabled) "🟢 مفعّل" else "⚪ معطّل"
        previewToggleBtn.background = when {
            focused -> previewToggleFocusedBg
            enabled -> previewToggleOnBg
            else -> previewToggleOffBg
        }
        previewToggleBtn.setTextColor(
            when {
                focused -> Color.rgb(16, 22, 34)
                enabled -> Color.WHITE
                else -> Color.rgb(168, 184, 208)
            }
        )
    }

    private fun scheduleLivePreviewRefresh(delayMs: Long = 0L) {
        previewUpdateRunnable?.let { handler.removeCallbacks(it) }
        if (delayMs <= 0L) {
            previewUpdateRunnable = null
            if (!isFinishing && !isDestroyed) {
                updateLivePreview()
            }
            return
        }
        val r = Runnable {
            previewUpdateRunnable = null
            if (!isFinishing && !isDestroyed) {
                updateLivePreview()
            }
        }
        previewUpdateRunnable = r
        handler.postDelayed(r, delayMs)
    }

    private fun activePreviewSectionId(): String = hoveredNavSectionId ?: openedSectionId ?: activeSectionId

    private fun buildLivePreviewPane(): LinearLayout {
        val pane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                orientation = GradientDrawable.Orientation.TOP_BOTTOM
                colors = intArrayOf(
                    Color.argb(238, 17, 25, 42),
                    Color.argb(242, 11, 16, 28)
                )
                setStroke(dp(1), Color.argb(105, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        // ─── TOP FIXED SECTION (Always visible across all sections & even if preview is toggled off) ───
        previewAmbientGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        previewWeatherCapsule = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            minimumWidth = dp(188)
            setPadding(dp(18), dp(8), dp(18), dp(7))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                orientation = GradientDrawable.Orientation.TOP_BOTTOM
                colors = intArrayOf(Color.argb(170, 30, 42, 66), Color.argb(140, 18, 26, 42))
            }
        }
        val weatherTitleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val glyphBox = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }
        previewWeatherGlyphContainer = glyphBox
        val initialGlyph = NativeCenterCardView.WeatherGlyphView(this, "sun", "صافٍ")
        previewWeatherGlyph = initialGlyph
        previewWeatherGlyphKey = "sun|صافٍ"
        glyphBox.addView(initialGlyph, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        previewWeatherTitle = TextView(this).apply {
            text = "24°"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        weatherTitleRow.addView(glyphBox, LinearLayout.LayoutParams(dp(26), dp(26)).apply { marginEnd = dp(6) })
        weatherTitleRow.addView(previewWeatherTitle)
        previewWeatherSub = TextView(this).apply {
            text = "أريحا · صافٍ"
            setTextColor(Color.rgb(203, 213, 225))
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, 0)
        }
        previewWeatherDivider = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)).apply { topMargin = dp(5) }
        }
        previewWeatherCapsule.addView(weatherTitleRow)
        previewWeatherCapsule.addView(previewWeatherSub)
        previewWeatherCapsule.addView(previewWeatherDivider)
        previewAmbientGroup.addView(previewWeatherCapsule, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
            bottomMargin = dp(2)
        })

        previewClockView = TextView(this).apply {
            text = "12:00"
            setTextColor(Color.WHITE)
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(1))
        }
        previewAmbientGroup.addView(previewClockView)

        previewDateView = TextView(this).apply {
            text = ""
            setTextColor(Color.rgb(196, 210, 232))
            textSize = 11.5f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(4))
        }
        previewAmbientGroup.addView(previewDateView)

        previewLocationView = TextView(this).apply {
            text = ""
            setTextColor(accentColor)
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        }
        previewAmbientGroup.addView(previewLocationView)

        previewAdhkarPill = TextView(this).apply {
            text = "سبحان الله وبحمده، سبحان الله العظيم"
            setTextColor(Color.WHITE)
            textSize = 12f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(7), dp(14), dp(7))
        }
        previewAmbientGroup.addView(previewAdhkarPill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        })

        // Keep bgSwatch hidden inside ambient group for safe legacy references
        previewBgSwatchBox = LinearLayout(this).apply { visibility = View.GONE }
        previewBgSwatchLabel = TextView(this).apply { visibility = View.GONE }
        previewBgSwatchBox.addView(previewBgSwatchLabel)
        previewAmbientGroup.addView(previewBgSwatchBox)

        pane.addView(previewAmbientGroup, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // ─── ELEGANT DIVIDER + TOGGLE BAR ───
        val sepLine = View(this).apply {
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(Color.TRANSPARENT, Color.argb(95, 148, 163, 184), Color.TRANSPARENT)
            }
        }
        pane.addView(sepLine, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { bottomMargin = dp(7) })

        val previewBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        previewPaneTitle = TextView(this).apply {
            text = "المعاينة الحية"
            setTextColor(accentColor)
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        previewToggleBtn = TextView(this).apply {
            tag = "hdr:livepreview"
            text = "🟢 مفعّل"
            textSize = 10.5f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnFocusChangeListener { _, _ -> updatePreviewToggleVisual() }
            setOnClickListener {
                val next = !isLivePreviewEnabled()
                savePref(KEY_LIVE_PREVIEW_ENABLED, next)
                lastSmartPreviewSig = ""
                updatePreviewToggleVisual()
                updateLivePreview()
                if (openedSectionId == "appearance" && appearanceSubTab == "perf") {
                    rerenderKeepFocus("tog:$KEY_LIVE_PREVIEW_ENABLED")
                }
            }
        }
        previewBar.addView(previewPaneTitle, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        previewBar.addView(previewToggleBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        pane.addView(previewBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(7) })

        // ─── BOTTOM MODERN GLASSMORPHIC LIVE PREVIEW STAGE (fills remaining height) ───
        previewDisabledHint = TextView(this).apply {
            text = "تم إيقاف المعاينة الحية التفاعلية\n(المعلومات الأساسية أعلاه تبقى ظاهرة دائماً).\nاضغط «معطّل» لتشغيل المعاينة الفورية."
            setTextColor(Color.rgb(168, 184, 208))
            textSize = 11.5f
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(12), dp(16), dp(12), dp(16))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                orientation = GradientDrawable.Orientation.TOP_BOTTOM
                colors = intArrayOf(Color.argb(115, 22, 32, 50), Color.argb(95, 13, 20, 34))
                setStroke(dp(1), Color.argb(70, 148, 163, 184))
            }
        }
        pane.addView(
            previewDisabledHint,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        previewSmartBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(Color.argb(185, 24, 35, 58), Color.argb(205, 12, 18, 32))
                setStroke(dp(1), Color.argb(90, 255, 255, 255))
            }
        }
        pane.addView(
            previewSmartBox,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        updatePreviewToggleVisual()
        return pane
    }

    private fun updateLivePreview() {
        val sp = SettingsStore.prefs(this)
        val prevAccent = accentColor
        refreshAccentFromPrefs()
        pageBgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(pageBgColor)
        rootLayout.setBackgroundColor(pageBgColor)
        rebuildChipDrawables()

        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        detailTitleView.setTextColor(accentColor)
        if (::previewPaneTitle.isInitialized) previewPaneTitle.setTextColor(accentColor)
        if (::drawerShell.isInitialized) {
            drawerShell.background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.argb(236, 17, 23, 36))
                setStroke(dp(1), Color.argb(115, ar, ag, ab))
            }
        }
        if (::detailScroll.isInitialized) {
            detailScroll.background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(215, 13, 18, 30))
                setStroke(dp(1), Color.argb(95, ar, ag, ab))
            }
        }
        if (::previewCard.isInitialized) {
            previewCard.background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                orientation = GradientDrawable.Orientation.TOP_BOTTOM
                colors = intArrayOf(
                    Color.argb(238, (ar * 0.08f + 16).toInt(), (ag * 0.08f + 22).toInt(), (ab * 0.08f + 36).toInt()),
                    Color.argb(244, 10, 15, 26)
                )
                setStroke(dp(1), Color.argb(115, ar, ag, ab))
            }
        }
        updatePreviewToggleVisual()

        // Always keep TOP FIXED SECTION live & crisp (Weather + Clock + Hijri/Gregorian + Next Prayer + Adhkar)
        if (::previewAmbientGroup.isInitialized) previewAmbientGroup.visibility = View.VISIBLE
        val locObj = readLocationJson()
        val city = locObj.optString("cityName", "أريحا")
        val tzId = locObj.optString("timeZone", "Asia/Hebron")
        val lat = locObj.optDouble("lat", 31.8667)
        val lon = locObj.optDouble("lon", 35.45)
        val method = locObj.optInt("method", 4)
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)

        val use24 = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)
        val rawClockStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKSTYLE, "classic")
        val clockStyle = when (rawClockStyle) {
            "accent", "amiri-royal", "kufi-arch", "gradient" -> "classic"
            else -> rawClockStyle
        }
        val clockAdaptive = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CLOCKADAPTIVECOLOR, rawClockStyle == "accent")
        val clockNum = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKNUMERALS, "en")
        val dateFmtMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DATEFORMAT, "both")
        val adhkarAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHKARALPHA, 0.78f).coerceIn(0f, 1f)
        val clockTf = when (clockStyle) {
            "ruqaa" -> loadAssetTypeface("fonts/ArefRuqaa-Bold.ttf", "amiri")
            "kufi" -> loadAssetTypeface("fonts/ReemKufi.ttf", "kufi")
            "diwani" -> loadAssetTypeface("fonts/Rakkas-Regular.ttf", "scheherazade")
            "amiri" -> loadTypefaceSafe("amiri", bold = true)
            "arabic-thin" -> loadTypefaceSafe("cairo", bold = false)
            "digital-bold" -> loadTypefaceSafe("rubik", bold = true)
            "classic-balanced" -> loadTypefaceSafe("tajawal", bold = false)
            else -> loadTypefaceSafe(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTCLOCK, "tajawal"), bold = true)
        }
        val uiTf = loadTypefaceSafe(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal"), bold = false)

        previewClockView.typeface = clockTf
        previewClockView.text = formatNativeClockText(use24, clockNum, clockStyle, tz)
        val gradDir = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKGRADIENTDIRECTION, "to-bottom")
        if (clockAdaptive) {
            applyPreviewClockGradient(previewClockView, accentColor, gradDir)
        } else {
            previewClockView.paint.shader = null
            previewClockView.setTextColor(Color.WHITE)
            previewClockView.invalidate()
        }

        val gregSdf = SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar")).apply { timeZone = tz }
        val hijriStr = PrayerTimeCalculator.hijriArabicToday(tzId)
        val gregStr = gregSdf.format(Date())
        val isEasternPreview = SettingsStore.isEasternNumerals(sp)
        previewDateView.typeface = uiTf
        val rawDatePreview = when (dateFmtMode) {
            "hijri" -> hijriStr
            "gregorian" -> gregStr
            else -> "$hijriStr\n$gregStr"
        }
        previewDateView.text = if (isEasternPreview) toArabicDigits(rawDatePreview) else rawDatePreview

        val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val mStr = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYERMETHOD, "auto")
        val mResolved = mStr.toIntOrNull() ?: method
        val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, mResolved, System.currentTimeMillis(), offsets)
        val cal = Calendar.getInstance(tz)
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        lastMinuteKey = System.currentTimeMillis() / 60_000L
        val yearValid = cal.get(Calendar.YEAR) >= 2025
        val nextP = if (yearValid) {
            prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMin } ?: prayers.firstOrNull { it.id == "fajr" }
        } else null
        val rawPrayerLine = if (nextP != null) {
            "📍 $city  •  القادمة: ${nextP.name} (${PrayerTimeCalculator.formatArabic12h(nextP.minutes / 60, nextP.minutes % 60)})"
        } else if (!yearValid) {
            "📍 $city  •  جاري مزامنة الوقت..."
        } else {
            "📍 $city"
        }
        cachedNextPrayerLine = if (isEasternPreview) toArabicDigits(rawPrayerLine) else rawPrayerLine
        previewLocationView.text = cachedNextPrayerLine
        previewLocationView.setTextColor(accentColor)

        val (wTemp, wCond, wIconKey) = readLiveWeatherDetails(sp)
        val hiddenTopSet = parseStringSet(SettingsStore.getStringSafely(sp, SettingsStore.KEY_HIDDENTOPIDS, "[]"))
        val showTopWeather = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTOPWEATHER, true) && !hiddenTopSet.contains("weather")
        val wMotion = hoveredWeatherMotion ?: SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
        val glyphEnabled = showTopWeather && SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONHOME, true)
        val wGlyphBox = previewWeatherGlyphContainer
        val nextGlyphKey = "$wIconKey|$wCond"
        if (wGlyphBox != null) {
            wGlyphBox.visibility = if (showTopWeather) View.VISIBLE else View.GONE
            if (previewWeatherGlyph == null || previewWeatherGlyphKey != nextGlyphKey) {
                previewWeatherMotionAnimator?.cancel()
                previewWeatherMotionAnimator = null
                wGlyphBox.removeAllViews()
                val g = NativeCenterCardView.WeatherGlyphView(this, wIconKey, wCond)
                previewWeatherGlyph = g
                previewWeatherGlyphKey = nextGlyphKey
                wGlyphBox.addView(g, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            }
        }
        previewWeatherTitle.text = if (showTopWeather) wTemp else "🙈 الطقس مخفي"
        previewWeatherSub.text = if (showTopWeather) "$city · $wCond" else "مخفي من الشريط العلوي"
        previewWeatherCapsule.alpha = if (showTopWeather) 1f else 0.42f
        val topScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
        previewWeatherCapsule.scaleX = topScale
        previewWeatherCapsule.scaleY = topScale
        previewWeatherCapsule.translationY = 0f
        previewWeatherMotionAnimator?.cancel()
        previewWeatherMotionAnimator = previewWeatherGlyph?.let { glyph ->
            applyWeatherGlyphMotion(glyph, wMotion, glyphEnabled, wIconKey, isSpotlight = false)
        }
        val wAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_WEATHERBGALPHA, 0.62f).coerceIn(0f, 1f)
        val wBorder = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_WEATHERBORDERTHICKNESS, 1.5f).coerceIn(0f, 3f)
        applyPreviewWeatherStyle(wAlpha, wBorder, ar, ag, ab)
        val fScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_FONTSCALE, 1.0f).coerceIn(0.85f, 1.25f)
        val sacredTf = loadTypefaceSafe(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri"), bold = false)
        previewAdhkarPill.typeface = sacredTf
        previewAdhkarPill.textSize = (12f * fScale).coerceIn(10f, 14.5f)
        applyPreviewAdhkarAlpha(adhkarAlpha, ar, ag, ab)

        // ─── BOTTOM INTERACTIVE GLASSMORPHIC PREVIEW ───
        val previewOn = isLivePreviewEnabled()
        if (!previewOn) {
            if (::previewPaneTitle.isInitialized) previewPaneTitle.text = "المعاينة الحية: متوقفة"
            if (::previewSmartBox.isInitialized) previewSmartBox.visibility = View.GONE
            if (::previewDisabledHint.isInitialized) previewDisabledHint.visibility = View.VISIBLE
            syncNavAndAccentAfterPreview(prevAccent)
            return
        }

        if (::previewDisabledHint.isInitialized) previewDisabledHint.visibility = View.GONE
        if (::previewSmartBox.isInitialized) {
            previewSmartBox.visibility = View.VISIBLE
            val secId = activePreviewSectionId()
            renderSmartSectionPreview(secId, sp, ar, ag, ab)
        }
        syncNavAndAccentAfterPreview(prevAccent)
    }

    private fun syncNavAndAccentAfterPreview(prevAccent: Int) {
        if (!isNavLocked) {
            val focusedNavKey = navButtons.entries.firstOrNull { it.value.hasFocus() }?.key
            refreshNavStyles(
                focusedNavId = focusedNavKey,
                showOpenedIdle = focusedNavKey == null && isInsideDetail(currentFocus)
            )
        } else if (prevAccent != accentColor) {
            refreshNavStyles(focusedNavId = null, showOpenedIdle = true)
        }
        if (::closeHeaderBtn.isInitialized) {
            styleChip(closeHeaderBtn, closeHeaderBtn.hasFocus(), false)
        }
        if (prevAccent != accentColor && openedSectionId != null && !isRebuildingAccent) {
            isRebuildingAccent = true
            try {
                rerenderKeepFocus()
            } finally {
                isRebuildingAccent = false
            }
        }
    }

    private fun renderSmartSectionPreview(secId: String, sp: SharedPreferences, ar: Int, ag: Int, ab: Int) {
        previewPaneTitle.text = when (focusedElementPreview) {
            "weather" -> "🎯 معاينة مكبّرة: كبسولة الطقس"
            "ss_weather" -> "🎯 معاينة مكبّرة: طقس شاشة التوقف"
            "adhkar" -> "🎯 معاينة مكبّرة: كبسولة الأذكار"
            "ss_adhkar" -> "🎯 معاينة مكبّرة: أذكار شاشة التوقف"
            else -> when (secId) {
                "appearance" -> "معاينة المظهر والخلفية"
                "location" -> "معاينة الموقع والمواقيت"
                "radioWorship" -> "معاينة الإذاعة والأذان"
                "screensaver" -> "معاينة شاشة التوقف"
                "card" -> "معاينة البطاقة والتبويبات"
                "detailWindows" -> "معاينة نافذة التفاصيل"
                "dock" -> "معاينة شريط التطبيقات"
                "topbar" -> "معاينة الشريط العلوي"
                "infobar" -> "معاينة شريط المعلومات"
                "ticker" -> "معاينة شريط الأخبار"
                "fonts" -> "معاينة الخطوط والأحجام"
                "notifications" -> "ملخص الإشعارات"
                "kids" -> "معاينة واحة الأطفال"
                "setup" -> "حالة التكامل والتحديث"
                "copyright" -> "توثيق الأصالة والترخيص"
                else -> "معاينة الواجهة العصرية"
            }
        }

        val wpIdx = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERIDX, 0)
        val wpTransitionMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WALLPAPERTRANSITION, "fade")
        val wpRotateMin = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERROTATEMINUTES, 5)
        val wpAutoRotate = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_AUTOROTATEWALLPAPERS, true)
        val rawDim = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENDIM, 0f)
        val dimPct = if (rawDim > 1f) (rawDim / 100f) else rawDim
        val sig = "$secId|$appearanceSubTab|$focusedElementPreview|$focusedScreensaverGroup|$accentColor|$pageBgColor|$wpIdx|$wpTransitionMode|$wpRotateMin|$wpAutoRotate|$wpTransitionPreviewToken|$dimPct|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_CUSTOMWALLPAPERS, "")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COLORPULLDEGREE, 1.0f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_THEMECOLORMODE, "adaptive")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_CUSTOMCOLORHEX, "#38bdf8")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGTHEME, "adaptive")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGCUSTOMHEX, "#0e1524")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDALPHA, 0.50f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDFEATUREDMODE, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDGLASSMODE, true)}|" +
            "${readCompatFloat(sp, SettingsStore.KEY_CARDFRAME, 1.3f)}|" +
            "${readCompatFloat(sp, SettingsStore.KEY_CARDGLOW, 0.25f)}|" +
            "${readCompatFloat(sp, SettingsStore.KEY_CARDLIGHT, 0.35f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDSCALE, 1.0f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDNOBLUR, false)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWMAINCARD, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SWAPCENTERSTAGE, false)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDFOCUSGLOW, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_AUTOROTATE, true)}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_CARDROTATESECONDS, 10)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_ENABLEDTABS, "")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZE, 1.0f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZESS, 1.0f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_DETAILTABSENABLED, "")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_DETAILTABSORDER, "")}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_DETAILAUTOSWITCH, false)}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_DETAILROTATESECONDS, 10)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_BIRTHDAYS, "")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_NOTESTASKS, "")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBGALPHA, 0.0f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25)}|" +
            "${SettingsStore.resolveDockGlowDp(sp, 8.0f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f)}|" +
            "${SettingsStore.resolveDockSpacingDp(sp, 10f)}|" +
            "${SettingsStore.resolveDockTileHeightDp(sp, 78f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKGLOWINTENSITY, 0.72f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBORDERWIDTH, 2.2f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORMODE, "white")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORHEX, "#38bdf8")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWSTYLE, "shine")}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWAPPDOCK, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARALPHA, 0.78f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOOLSPINNEDOPEN, false)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTOPWEATHER, true)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_HIDDENTOPIDS, "")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_TOOLSORDER, "")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_WEATHERBGALPHA, 0.62f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_WEATHERBORDERTHICKNESS, 1.5f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHKARALPHA, 0.78f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWCOMPACTBAR, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COMPACTBARALPHA, 0.85f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_COMPACTBARGLASS, false)}|" +
            "${SettingsStore.resolveCompactBarStyle(sp)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_COMPACTBARNOBLUR, false)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COMPACTBARCOLORPULL, 0.0f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_COMPACTBARDIVIDERS, true)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_COMPACTBARSLOTS, "")}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTICKERBAR, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERALPHA, 1.0f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERSCALE, 1.0f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERCOLORPULL, 0.0f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TICKERADAPTIVECOLOR, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TICKERNOBLUR, false)}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_TICKERSPEED, 45)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_FOREXITEMS, "")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_FONTSCALE, 1.0f)}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_FONTWEIGHTMODE, 400)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERENABLED, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.50f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SSCARDFEATUREDMODE, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SSCARDGLASSMODE, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.1f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKALPHA, 0.0f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, "analog-simple")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_SSCLOCKGRADIENTDIRECTION, "to-bottom")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERFONTSIZE, 1.0f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERDATEFORMAT, "both")}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERADHKARALPHA, 0.78f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SSWEATHERBORDERWIDTH, 1.5f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SSWEATHERBGALPHA, 0.62f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all")}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARALPHA, 0.82f)}|" +
            "${SettingsStore.resolveSsInfoBarStyle(sp)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARNOBLUR, false)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARCOLORPULL, 0.0f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARDIVIDERS, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERALPHA, 1.0f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERNOBLUR, false)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERADAPTIVECOLOR, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERCOLORPULL, 0.72f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSCALE, 1.0f)}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSPEED, 45)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERINFOSOURCE, "main")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERSLOTS, "")}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 10)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTABS, "")}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHANVOLUME, 0.85f)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHANDUCKLEVEL, 0.1f)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ADHANENABLED, true)}|" +
            "${SettingsStore.getFloatSafely(sp, SettingsStore.KEY_RADIOVOLUME, 0.8f)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFICATIONSENABLED, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFQUIETENABLED, false)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFSOUND, true)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHANOVERLAYSTYLE, "islamic-glass")}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_REMINDEROVERLAYSTYLE, "top-capsule")}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_KIDS_SHOW_IN_APPSGRID, true)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_KIDS_PARENTAL_LOCK, true)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_KIDS_LOCK_MODE, "math")}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_KIDS_TIMER_MINUTES, 30)}|" +
            "${SettingsStore.getIntSafely(sp, SettingsStore.KEY_KIDS_STARS, 0)}|" +
            "${SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOW_SMART_GREETING, true)}|" +
            "${SettingsStore.getStringSafely(sp, SettingsStore.KEY_ACTIVE_THEME_PRESET, "default")}|" +
            "${hoveredAdhanStyleId ?: ""}|${hoveredReminderStyleId ?: ""}|${hoveredWeatherMotion ?: ""}|${hoveredThemeModeId ?: ""}"
        if (sig == lastSmartPreviewSig && previewSmartBox.childCount > 0) return
        lastSmartPreviewSig = sig
        val prevAppearanceWpDrawable = if (secId == "appearance") appearancePreviewWpView?.drawable else null
        val triggerWpTransitionFromChip = secId == "appearance" && wpTransitionPreviewToken != lastRenderedWpTransitionToken
        val triggerWpTransitionFromIdx = secId == "appearance" && lastRenderedWpIdx >= 0 && lastRenderedWpIdx != wpIdx
        lastRenderedWpTransitionToken = wpTransitionPreviewToken
        lastRenderedWpIdx = wpIdx
        if (secId != "appearance") appearancePreviewWpView = null
        smartPreviewOverlayAnimators.forEach { try { it.cancel() } catch (_: Throwable) { } }
        smartPreviewOverlayAnimators.clear()
        spotlightWeatherMotionAnimator?.cancel()
        spotlightWeatherMotionAnimator = null
        previewSmartBox.removeAllViews()
        previewSmartBox.clipChildren = false
        previewSmartBox.clipToPadding = false

        // Modern Glassmorphic stage background with soft rim highlight tinted by active wallpaper accent
        previewSmartBox.background = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            orientation = GradientDrawable.Orientation.TL_BR
            colors = intArrayOf(
                Color.argb(212, (ar * 0.24f + 20).toInt().coerceAtMost(255), (ag * 0.24f + 28).toInt().coerceAtMost(255), (ab * 0.24f + 48).toInt().coerceAtMost(255)),
                Color.argb(232, 10, 15, 28)
            )
            setStroke(dp(1), Color.argb(128, ar, ag, ab))
        }
        // Subtle specular top gloss bar across the preview stage
        previewSmartBox.addView(View(this).apply {
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(Color.TRANSPARENT, Color.argb(120, 255, 255, 255), Color.TRANSPARENT)
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { bottomMargin = dp(8) })

        fun makeGlassPill(lbl: String, active: Boolean = false, circular: Boolean = false, alphaInt: Int = 185, textSp: Float = 9.5f): TextView {
            return TextView(this).apply {
                text = lbl
                textSize = textSp
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setTextColor(if (active) Color.rgb(12, 18, 30) else Color.WHITE)
                setPadding(if (circular) dp(7) else dp(8), dp(4), if (circular) dp(7) else dp(8), dp(4))
                background = GradientDrawable().apply {
                    cornerRadius = dp(if (circular) 999 else 10).toFloat()
                    if (active) {
                        orientation = GradientDrawable.Orientation.LEFT_RIGHT
                        colors = intArrayOf(accentColor, Color.argb(235, minOf(255, ar + 45), minOf(255, ag + 45), minOf(255, ab + 45)))
                        setStroke(dp(1), Color.argb(220, 255, 255, 255))
                    } else {
                        setColor(Color.argb(alphaInt.coerceIn(30, 240), 22, 32, 52))
                        setStroke(dp(1), Color.argb(75, 255, 255, 255))
                    }
                }
            }
        }

        fun addMetricRow(textStr: String) {
            previewSmartBox.addView(TextView(this).apply {
                text = textStr
                textSize = 10f
                setTextColor(Color.rgb(192, 206, 228))
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), 0)
            })
        }

        fun addGlassMeter(label: String, fraction: Float) {
            val f = fraction.coerceIn(0f, 1f)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
            }
            row.addView(TextView(this).apply {
                text = "$label  •  ${(f * 100).roundToInt()}%"
                textSize = 10f
                setTextColor(Color.rgb(214, 224, 240))
                setPadding(dp(2), 0, dp(2), dp(3))
            })
            val track = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(Color.argb(120, 255, 255, 255))
                }
            }
            val fill = View(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    orientation = GradientDrawable.Orientation.RIGHT_LEFT
                    colors = intArrayOf(accentColor, Color.argb(235, 255, 255, 255))
                }
            }
            track.addView(fill, FrameLayout.LayoutParams((dp(180) * f).toInt().coerceAtLeast(dp(8)), dp(5)))
            row.addView(track, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(5)))
            previewSmartBox.addView(row)
        }

        fun addScaledOverlayPreview(card: View, maxHeightDp: Int) {
            val host = FrameLayout(this).apply {
                clipChildren = false
                clipToPadding = false
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            val wSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            card.measure(wSpec, hSpec)
            val naturalW = card.measuredWidth.coerceAtLeast(dp(180))
            val naturalH = card.measuredHeight.coerceAtLeast(dp(44))
            val maxH = dp(maxHeightDp)
            val fallbackAvailW = (resources.displayMetrics.widthPixels * 0.27f).toInt().coerceAtLeast(dp(220))
            fun applyScaleForWidth(availW: Int) {
                val safeW = (availW - dp(8)).coerceAtLeast(dp(160))
                val sx = safeW.toFloat() / naturalW.toFloat()
                val sy = maxH.toFloat() / naturalH.toFloat()
                val s = minOf(sx, sy, 1f).coerceIn(0.28f, 1f)
                card.pivotX = naturalW / 2f
                card.pivotY = 0f
                card.scaleX = s
                card.scaleY = s
                val lp = host.layoutParams as? LinearLayout.LayoutParams
                if (lp != null) {
                    val targetH = (naturalH * s).roundToInt().coerceAtLeast(dp(36))
                    if (lp.height != targetH) {
                        lp.height = targetH
                        host.layoutParams = lp
                    }
                }
            }
            host.addView(card, FrameLayout.LayoutParams(naturalW, naturalH, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
            val initialW = if (previewSmartBox.width > dp(40)) previewSmartBox.width - previewSmartBox.paddingLeft - previewSmartBox.paddingRight else fallbackAvailW
            previewSmartBox.addView(host, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, naturalH).apply {
                topMargin = dp(8)
                bottomMargin = dp(6)
            })
            applyScaleForWidth(initialW)
            host.post {
                val actualW = host.width
                if (actualW > dp(40)) applyScaleForWidth(actualW)
            }
        }

        activeSpotlightWeatherCard = null
        activeSpotlightWeatherDivider = null
        activeSpotlightWeatherMeta = null
        activeSpotlightAdhkarCard = null
        activeSpotlightAdhkarMeta = null

        if (focusedElementPreview == "weather" || focusedElementPreview == "ss_weather") {
            val isSsMode = focusedElementPreview == "ss_weather"
            val wAlphaKey = if (isSsMode) SettingsStore.KEY_SSWEATHERBGALPHA else SettingsStore.KEY_WEATHERBGALPHA
            val wBorderKey = if (isSsMode) SettingsStore.KEY_SSWEATHERBORDERWIDTH else SettingsStore.KEY_WEATHERBORDERTHICKNESS
            val wAlpha = SettingsStore.getFloatSafely(sp, wAlphaKey, 0.62f).coerceIn(0f, 1f)
            val wBorder = SettingsStore.getFloatSafely(sp, wBorderKey, 1.5f).coerceIn(0f, 3f)
            val topScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
            val showTopWeather = isSsMode || SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTOPWEATHER, true)
            val wMotion = hoveredWeatherMotion ?: SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
            val wMotionEnabled = if (isSsMode) {
                SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONSS, true)
            } else {
                SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONHOME, true)
            }
            val wMotionLabel = when (wMotion) { "pulse" -> "نبض هادئ"; "float" -> "طفو عائم"; "static" -> "ثابت"; else -> "افتراضي" }
            val (wTemp, wCond, wIconKey) = readLiveWeatherDetails(sp)
            val locObj = readLocationJson()
            val cityName = locObj.optString("cityName", "أريحا")

            // Ambient sky backdrop so 0% transparency vs 100% solid glass is unmistakable.
            val stage = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                clipChildren = false
                clipToPadding = false
                setPadding(dp(12), dp(18), dp(12), dp(18))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    orientation = GradientDrawable.Orientation.TL_BR
                    colors = intArrayOf(
                        Color.argb(235, 30, 64, 124),
                        Color.argb(235, 18, 42, 86),
                        Color.argb(240, (ar * 0.35f + 16).toInt(), (ag * 0.35f + 24).toInt(), (ab * 0.35f + 44).toInt())
                    )
                    setStroke(dp(1), Color.argb(95, 255, 255, 255))
                }
            }
            val wCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                clipChildren = false
                clipToPadding = false
                minimumWidth = dp(200)
                setPadding(dp(20), dp(14), dp(20), dp(12))
                alpha = if (showTopWeather) 1f else 0.4f
                scaleX = if (isSsMode) 1.04f else (topScale * 1.04f).coerceIn(0.86f, 1.12f)
                scaleY = if (isSsMode) 1.04f else (topScale * 1.04f).coerceIn(0.86f, 1.12f)
            }
            val wTopRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                clipChildren = false
                clipToPadding = false
            }
            if (showTopWeather) {
                val spotGlyph = NativeCenterCardView.WeatherGlyphView(this, wIconKey, wCond)
                wTopRow.addView(spotGlyph, LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(10) })
                spotlightWeatherMotionAnimator = applyWeatherGlyphMotion(spotGlyph, wMotion, wMotionEnabled, wIconKey, isSpotlight = true)
            }
            wTopRow.addView(TextView(this).apply {
                text = if (showTopWeather) wTemp else "🙈 الطقس مخفي"
                textSize = 24f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })
            wCard.addView(wTopRow)
            wCard.addView(TextView(this).apply {
                text = if (showTopWeather) "$cityName  •  $wCond" else "مخفي حالياً من الشريط العلوي"
                textSize = 12f
                setTextColor(Color.rgb(218, 229, 244))
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
            })
            val wDiv = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)).apply { topMargin = dp(8) }
            }
            wCard.addView(wDiv)
            val wMeta = TextView(this).apply {
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(210, 225, 246))
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, 0)
            }
            activeSpotlightWeatherCard = wCard
            activeSpotlightWeatherDivider = wDiv
            activeSpotlightWeatherMeta = wMeta
            applySpotlightWeatherStyle(wAlpha, wBorder, ar, ag, ab)
            stage.addView(wCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            previewSmartBox.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            previewSmartBox.addView(wMeta)
            addMetricRow(if (isSsMode) "شاشة التوقف • حركة الأيقونة: $wMotionLabel" else "الرئيسية • حجم الشريط ${(topScale * 100).roundToInt()}% • حركة: $wMotionLabel")
            return
        }

        if (focusedElementPreview == "adhkar" || focusedElementPreview == "ss_adhkar") {
            val isSsMode = focusedElementPreview == "ss_adhkar"
            val aKey = if (isSsMode) SettingsStore.KEY_SCREENSAVERADHKARALPHA else SettingsStore.KEY_ADHKARALPHA
            val aAlpha = SettingsStore.getFloatSafely(sp, aKey, 0.78f).coerceIn(0f, 1f)
            val fScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_FONTSCALE, 1.0f).coerceIn(0.85f, 1.25f)
            val sacredTf = loadTypefaceSafe(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri"), bold = false)

            val stage = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(22), dp(12), dp(22))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    orientation = GradientDrawable.Orientation.TL_BR
                    colors = intArrayOf(
                        Color.argb(235, 28, 58, 110),
                        Color.argb(235, 18, 36, 72),
                        Color.argb(240, (ar * 0.35f + 16).toInt(), (ag * 0.35f + 22).toInt(), (ab * 0.35f + 42).toInt())
                    )
                    setStroke(dp(1), Color.argb(95, 255, 255, 255))
                }
            }
            val aCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(13), dp(18), dp(13))
            }
            aCard.addView(TextView(this).apply {
                text = "🤲  سبحان الله وبحمده، سبحان الله العظيم"
                typeface = sacredTf
                textSize = (14.5f * fScale).coerceIn(12f, 18f)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })
            aCard.addView(TextView(this).apply {
                text = if (isSsMode) "أذكار شاشة التوقف" else "كبسولة الأذكار الرئيسية"
                textSize = 10.5f
                setTextColor(Color.rgb(208, 224, 245))
                gravity = Gravity.CENTER
                setPadding(0, dp(3), 0, 0)
            })
            val aMeta = TextView(this).apply {
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(210, 225, 246))
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, 0)
            }
            activeSpotlightAdhkarCard = aCard
            activeSpotlightAdhkarMeta = aMeta
            applySpotlightAdhkarStyle(aAlpha, ar, ag, ab)
            stage.addView(aCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            previewSmartBox.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            previewSmartBox.addView(aMeta)
            addMetricRow("اسحب السلايدر من 0% (شفاف تماماً) إلى 100% (زجاج كامل)")
            return
        }

        when (secId) {
            "card" -> {
                val showCard = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWMAINCARD, true)
                val featuredMode = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDFEATUREDMODE, true)
                val glassMode = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDGLASSMODE, true)
                val alpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDALPHA, 0.50f).coerceIn(0.0f, 1f)
                val frame = readCompatFloat(sp, SettingsStore.KEY_CARDFRAME, 1.3f).coerceIn(0.5f, 3.0f)
                val glow = readCompatFloat(sp, SettingsStore.KEY_CARDGLOW, 0.25f).coerceIn(0f, 1.5f)
                val light = readCompatFloat(sp, SettingsStore.KEY_CARDLIGHT, 0.35f).coerceIn(0.0f, 1.5f)
                val scale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDSCALE, 1.0f).coerceIn(0.75f, 1.25f)
                val noBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDNOBLUR, false)
                val tabs = parseStringSet(SettingsStore.getStringSafely(sp, SettingsStore.KEY_ENABLEDTABS, "[\"prayer\",\"weather\",\"news\",\"standings\",\"matches\",\"sacred\"]"))
                val pal = SettingsStore.resolveAdaptivePalette(this)
                val cardAccent = if (featuredMode) pal.accent else accentColor

                // Layered outer glow halo (active in both modes)
                val outerPad = dp((glow * 5f).roundToInt().coerceIn(0, 8))
                val outerHalo = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(outerPad, outerPad, outerPad, outerPad)
                    background = GradientDrawable().apply {
                        cornerRadius = dp(20).toFloat()
                        setColor(Color.argb((glow * 58f).roundToInt().coerceIn(0, 105), Color.red(cardAccent), Color.green(cardAccent), Color.blue(cardAccent)))
                    }
                }
                val glassCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(11), dp(8), dp(11), dp(10))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(15).toFloat()
                        orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        val effA = if (noBlur) 0 else (alpha * 255f).roundToInt().coerceIn(0, 255)
                        val lowF = when {
                            noBlur -> 1f
                            alpha < 0.45f -> ((0.45f - alpha) / 0.45f).coerceIn(0f, 1f)
                            else -> 0f
                        }
                        val veilA = if (lowF > 0.01f) (lowF * 88f).roundToInt().coerceIn(0, 96) else 0
                        val hi = (light * 36f).roundToInt().coerceIn(0, 70)
                        colors = if (veilA > 0 && effA < 60) {
                            intArrayOf(
                                Color.argb(veilA, 6, 10, 18),
                                Color.argb(veilA, 4, 7, 13)
                            )
                        } else if (featuredMode) {
                            val pr = Color.red(pal.panel); val pg = Color.green(pal.panel); val pb = Color.blue(pal.panel)
                            intArrayOf(
                                Color.argb(effA, minOf(255, pr + (hi * 0.45f).toInt()), minOf(255, pg + (hi * 0.45f).toInt()), minOf(255, pb + (hi * 0.45f).toInt())),
                                Color.argb(effA, pr, pg, pb)
                            )
                        } else if (glassMode) {
                            intArrayOf(
                                Color.argb(effA, minOf(255, hi + (ar * 0.22f).toInt()), minOf(255, hi + (ag * 0.22f).toInt()), minOf(255, hi + 16 + (ab * 0.22f).toInt())),
                                Color.argb(effA, 14, 20, 34)
                            )
                        } else {
                            intArrayOf(
                                Color.argb(effA, minOf(255, (hi * 0.45f).toInt() + (ar * 0.10f).toInt() + 18), minOf(255, (hi * 0.45f).toInt() + (ag * 0.10f).toInt() + 22), minOf(255, (hi * 0.45f).toInt() + 28 + (ab * 0.10f).toInt())),
                                Color.argb(effA, 8, 12, 20)
                            )
                        }
                        val stA = if (featuredMode) (90 + glow * 70f).roundToInt().coerceIn(70, 220) else (115 + glow * 85f).roundToInt().coerceIn(90, 255)
                        setStroke(dp(frame.roundToInt().coerceIn(1, 3)), Color.argb(stA, Color.red(cardAccent), Color.green(cardAccent), Color.blue(cardAccent)))
                    }
                }
                // Specular top gloss shimmer line
                glassCard.addView(View(this).apply {
                    background = GradientDrawable().apply {
                        orientation = GradientDrawable.Orientation.RIGHT_LEFT
                        colors = intArrayOf(Color.TRANSPARENT, Color.argb((light * (if (glassMode) 115f else 75f)).roundToInt().coerceIn(30, 210), 255, 255, 255), Color.TRANSPARENT)
                    }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { bottomMargin = dp(7) })

                if (featuredMode && showCard) {
                    val headerLine = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, 0, 0, dp(5))
                    }
                    headerLine.addView(TextView(this).apply {
                        text = "الصلاة"
                        textSize = 10.5f
                        typeface = loadAssetTypeface("fonts/ThmanyahDisplay-Bold.otf", "tajawal")
                        setTextColor(cardAccent)
                        maxLines = 1
                        includeFontPadding = false
                    })
                    headerLine.addView(View(this).apply {
                        background = GradientDrawable().apply {
                            orientation = GradientDrawable.Orientation.RIGHT_LEFT
                            colors = intArrayOf(
                                Color.argb(125, Color.red(cardAccent), Color.green(cardAccent), Color.blue(cardAccent)),
                                Color.argb(45, Color.red(cardAccent), Color.green(cardAccent), Color.blue(cardAccent)),
                                Color.TRANSPARENT
                            )
                        }
                    }, LinearLayout.LayoutParams(0, dp(1), 1f).apply {
                        marginStart = dp(6)
                        marginEnd = dp(6)
                    })
                    headerLine.addView(TextView(this).apply {
                        text = "مواقيت اليوم"
                        textSize = 8.4f
                        setTextColor(if (noBlur || alpha < 0.25f) Color.rgb(228, 236, 246) else pal.sub)
                        maxLines = 1
                        includeFontPadding = false
                    })
                    glassCard.addView(headerLine, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                } else {
                    glassCard.addView(TextView(this).apply {
                        text = if (showCard) "🃏 البطاقة الرئيسية • ${(scale * 100).roundToInt()}%" else "🃏 البطاقة مخفية في الرئيسية"
                        textSize = 11.5f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER
                        setPadding(0, 0, 0, dp(6))
                    })
                }
                // Mini tab pills bar
                val tabFlow = newFlowRow(hGapDp = 3, vGapDp = 3)
                val tabLabels = ALL_TABS.toMap()
                val shownTabs = tabs.ifEmpty { setOf("prayer", "weather", "news") }.take(5)
                shownTabs.forEachIndexed { idx, tid ->
                    tabFlow.addView(makeGlassPill(tabLabels[tid] ?: tid, active = (idx == 0), textSp = 8.8f))
                }
                glassCard.addView(tabFlow)
                // Mini skeleton content bars simulating live TV card interior
                for (wFrac in listOf(0.88f, 0.62f)) {
                    glassCard.addView(View(this).apply {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(if (featuredMode) Color.argb(85, Color.red(pal.text), Color.green(pal.text), Color.blue(pal.text)) else Color.argb(65, 226, 232, 240))
                        }
                    }, LinearLayout.LayoutParams((dp(190) * wFrac).toInt(), dp(4)).apply { topMargin = dp(6) })
                }
                val autoRot = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_AUTOROTATE, true)
                val rotSec = SettingsStore.getIntSafely(sp, SettingsStore.KEY_CARDROTATESECONDS, 10)
                val pcHome = (SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZE, 1.0f) * 100f).roundToInt()
                val pcSs = (SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZESS, 1.0f) * 100f).roundToInt()
                outerHalo.addView(glassCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                previewSmartBox.addView(outerHalo, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow("${if (featuredMode) "الوضع المميز" else "كلاسيكي"} • شفافية ${(alpha * 100).roundToInt()}% • ${if (glassMode) "زجاجي" else "داكن"} • إطار ${String.format(Locale.US, "%.1f", frame)} • ${if (noBlur) "شفاف صريح" else "ضبابي"} • صور ${pcHome}%/${pcSs}% • ${if (autoRot) "${rotSec}ث" else "ثابت"}")
            }

            "detailWindows" -> {
                val allIds = ALL_TABS.map { it.first }
                val labelMap = ALL_TABS.toMap()
                val orderList = parseStringListPref(sp, SettingsStore.KEY_DETAILTABSORDER, allIds)
                val enabledSet = parseStringSet(SettingsStore.getStringSafely(sp, SettingsStore.KEY_DETAILTABSENABLED, ""))
                val ordered = ArrayList<String>()
                for (id in orderList) if (labelMap.containsKey(id) && !ordered.contains(id)) ordered.add(id)
                for (id in allIds) if (!ordered.contains(id)) ordered.add(id)
                val shown = if (enabledSet.isNotEmpty()) ordered.filter { it in enabledSet }.ifEmpty { ordered } else ordered
                val autoOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_DETAILAUTOSWITCH, false)
                val rotSec = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DETAILROTATESECONDS, 10).coerceIn(4, 120)

                val mockWin = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(dp(11), dp(9), dp(11), dp(10))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(15).toFloat()
                        setColor(Color.argb(232, 18, 25, 40))
                        setStroke(dp(1), Color.argb(145, ar, ag, ab))
                    }
                }
                mockWin.addView(TextView(this).apply {
                    text = "🪟 التفاصيل والمعلومات المباشرة"
                    textSize = 11.2f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(accentColor)
                    setPadding(0, 0, 0, dp(6))
                })
                val chipFlow = newFlowRow(hGapDp = 3, vGapDp = 3)
                shown.take(6).forEachIndexed { idx, id ->
                    chipFlow.addView(makeGlassPill(labelMap[id] ?: id, active = (idx == 0), textSp = 8.4f))
                }
                mockWin.addView(chipFlow)

                // Navigation dots preview
                val dotsRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    setPadding(0, dp(7), 0, dp(4))
                }
                val dotCount = shown.size.coerceAtMost(10)
                for (i in 0 until dotCount) {
                    val active = i == 0
                    dotsRow.addView(View(this).apply {
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(if (active) accentColor else Color.argb(95, 255, 255, 255))
                        }
                    }, LinearLayout.LayoutParams(dp(if (active) 7 else 5), dp(if (active) 7 else 5)).apply {
                        marginStart = dp(2)
                        marginEnd = dp(2)
                    })
                }
                mockWin.addView(dotsRow)

                // RTL progress bar preview
                val pTrack = LinearLayout(this).apply {
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    background = GradientDrawable().apply {
                        cornerRadius = dp(999).toFloat()
                        setColor(Color.argb(42, 255, 255, 255))
                    }
                }
                pTrack.addView(View(this).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(999).toFloat()
                        setColor(if (autoOn) accentColor else Color.argb(90, 148, 163, 184))
                    }
                }, LinearLayout.LayoutParams(0, dp(3), if (autoOn) 0.58f else 0.12f))
                pTrack.addView(View(this), LinearLayout.LayoutParams(0, dp(3), if (autoOn) 0.42f else 0.88f))
                mockWin.addView(pTrack, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)).apply { bottomMargin = dp(8) })

                // Mini content lines
                for (wf in listOf(0.9f, 0.7f, 0.5f)) {
                    mockWin.addView(View(this).apply {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(Color.argb(62, 226, 232, 240))
                        }
                    }, LinearLayout.LayoutParams((dp(190) * wf).toInt(), dp(4)).apply { topMargin = dp(5) })
                }
                previewSmartBox.addView(mockWin, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow("التبويبات الظاهرة: ${shown.size} • التقليب التلقائي: ${if (autoOn) "مفعّل (${rotSec}ث)" else "متوقف"} • يتوقف فوراً عند تفاعل المستخدم")
            }

            "dock" -> {
                val showDock = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWAPPDOCK, true)
                val bgAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBGALPHA, 0.0f).coerceIn(0f, 1f)
                val shape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
                val roundness = SettingsStore.getIntSafely(sp, SettingsStore.KEY_DOCKROUNDNESS, 25).coerceIn(0, 100)
                val glowDp = SettingsStore.resolveDockGlowDp(sp, 8.0f).coerceIn(2f, 14f)
                val focusScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f).coerceIn(1.0f, 1.35f)
                val tileHDp = SettingsStore.resolveDockTileHeightDp(sp, 78f)
                val spacingDp = SettingsStore.resolveDockSpacingDp(sp, 10f)
                val glowIntensity = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKGLOWINTENSITY, 0.72f).coerceIn(0f, 1f)
                val borderW = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBORDERWIDTH, 2.2f).coerceIn(0f, 5f)
                val glowMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORMODE, "white")
                val glowHex = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORHEX, "#38bdf8")
                val glowStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWSTYLE, "shine")

                val glowColor = when (glowMode) {
                    "custom" -> try { Color.parseColor(glowHex) } catch (_: Throwable) { accentColor }
                    "white" -> Color.WHITE
                    "app" -> Color.rgb(236, 72, 153)
                    else -> accentColor
                }
                val gr = Color.red(glowColor); val gg = Color.green(glowColor); val gb = Color.blue(glowColor)
                // Map real 36dp..110dp cleanly into Column 3 preview range (20dp..50dp) so changes read clearly.
                val sizeNorm = ((tileHDp - 36f) / (110f - 36f)).coerceIn(0f, 1f)
                val baseH = dp((20f + sizeNorm * 30f).roundToInt())
                val baseW = if (shape == "circle") baseH else dp(((20f + sizeNorm * 30f) * 1.32f).roundToInt())
                // Map real 4dp..36dp spacing into clear visible preview gap (1dp..11dp).
                val previewGap = dp((1f + ((spacingDp - 4f) / 32f) * 10f).roundToInt().coerceIn(1, 12))
                val radii = when (shape) {
                    "circle", "pill" -> FloatArray(8) { dp(999).toFloat() }
                    "sharp" -> FloatArray(8) { 0f }
                    "leaf" -> floatArrayOf(dp(18).toFloat(), dp(18).toFloat(), dp(4).toFloat(), dp(4).toFloat(), dp(18).toFloat(), dp(18).toFloat(), dp(4).toFloat(), dp(4).toFloat())
                    "chamfer" -> FloatArray(8) { dp(6).toFloat() }
                    "hexagon" -> FloatArray(8) { dp(14).toFloat() }
                    "custom" -> FloatArray(8) { dp((2 + (roundness / 100f) * 20f).roundToInt()).toFloat() }
                    else -> FloatArray(8) { dp(11).toFloat() }
                }

                val focusedSampleIdx = 1
                val dockBar = object : LinearLayout(this) {
                    init {
                        try {
                            val m = android.view.View::class.java.getDeclaredMethod("setChildrenDrawingOrderEnabled", Boolean::class.javaPrimitiveType)
                            m.isAccessible = true
                            m.invoke(this, true)
                        } catch (_: Throwable) { }
                    }
                    override fun getChildDrawingOrder(childCount: Int, i: Int): Int {
                        if (focusedSampleIdx !in 0 until childCount) return i
                        return when {
                            i == childCount - 1 -> focusedSampleIdx
                            i >= focusedSampleIdx -> i + 1
                            else -> i
                        }
                    }
                }.apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    clipChildren = false
                    clipToPadding = false
                    setPadding(dp(8), dp(22), dp(8), dp(22))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(16).toFloat()
                        orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        colors = intArrayOf(
                            Color.argb((bgAlpha * 165f + 22f).roundToInt().coerceIn(22, 200), 28, 40, 62),
                            Color.argb((bgAlpha * 190f + 16f).roundToInt().coerceIn(16, 220), 14, 20, 34)
                        )
                        setStroke(dp(1), Color.argb(if (bgAlpha > 0.05f) 85 else 45, 255, 255, 255))
                    }
                }
                val sampleTiles = listOf("📺" to Color.rgb(37, 99, 235), "🎬" to Color.rgb(190, 24, 93), "🎵" to Color.rgb(5, 150, 105), "⚙️" to Color.rgb(71, 85, 105))
                sampleTiles.forEachIndexed { idx, (emoji, bgc) ->
                    val isFocused = idx == focusedSampleIdx
                    val haloPad = if (isFocused) dp(glowDp.roundToInt().coerceIn(2, 14)) else dp(2)
                    val haloWrap = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        clipChildren = false
                        clipToPadding = false
                        setPadding(haloPad, haloPad, haloPad, haloPad)
                        background = if (isFocused && glowIntensity > 0.02f && glowStyle != "bottom-ray") {
                            GradientDrawable().apply {
                                cornerRadii = radii.map { it + dp(glowDp.roundToInt().coerceIn(2, 14)) * 0.55f }.toFloatArray()
                                setColor(Color.argb((glowIntensity * 135f).roundToInt().coerceIn(24, 175), gr, gg, gb))
                                if (glowStyle == "double-ring") {
                                    setStroke(dp(1), Color.argb((glowIntensity * 225f).roundToInt().coerceIn(85, 255), gr, gg, gb))
                                }
                            }
                        } else null
                        if (isFocused) {
                            scaleX = focusScale
                            scaleY = focusScale
                            translationY = -dp(3).toFloat()
                            translationZ = dp(18).toFloat()
                            elevation = dp(6).toFloat()
                        }
                    }
                    val tile = TextView(this).apply {
                        text = emoji
                        textSize = (11f + sizeNorm * 6f).coerceIn(10f, 18f)
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            cornerRadii = radii
                            orientation = GradientDrawable.Orientation.TL_BR
                            colors = intArrayOf(
                                Color.argb(245, minOf(255, Color.red(bgc) + 28), minOf(255, Color.green(bgc) + 28), minOf(255, Color.blue(bgc) + 28)),
                                Color.argb(245, Color.red(bgc), Color.green(bgc), Color.blue(bgc))
                            )
                            val strokeW = if (isFocused) dp(borderW.roundToInt().coerceIn(0, 4)) else dp(1)
                            setStroke(strokeW, if (isFocused) glowColor else Color.argb(70, 255, 255, 255))
                        }
                    }
                    haloWrap.addView(tile, LinearLayout.LayoutParams(baseW, baseH))
                    if (isFocused && glowStyle == "bottom-ray") {
                        haloWrap.addView(View(this).apply {
                            background = GradientDrawable().apply {
                                cornerRadius = dp(999).toFloat()
                                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                                colors = intArrayOf(Color.TRANSPARENT, glowColor, Color.TRANSPARENT)
                            }
                        }, LinearLayout.LayoutParams(baseW, dp(3)).apply { topMargin = dp(3) })
                    }
                    val sideMargin = (previewGap / 2).coerceAtLeast(1)
                    dockBar.addView(haloWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        marginStart = sideMargin
                        marginEnd = sideMargin
                    })
                }
                previewSmartBox.addView(dockBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow(if (showDock) "حجم ${tileHDp.roundToInt()}dp • تباعد ${spacingDp.roundToInt()}dp • تكبير ${(focusScale * 100).roundToInt()}% • وهج ${glowDp.roundToInt()}dp" else "شريط التطبيقات مخفي حالياً")
            }

            "topbar" -> {
                val alpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARALPHA, 0.78f).coerceIn(0.2f, 1f)
                val scale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
                val circular = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TOPBARCIRCULARMODE, false)
                val hidden = parseStringSet(SettingsStore.getStringSafely(sp, SettingsStore.KEY_HIDDENTOPIDS, "[]"))
                val tOrder = parseStringListPref(sp, SettingsStore.KEY_TOOLSORDER, listOf("mushaf", "hadith", "radio", "device"))
                val bar = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(Color.argb((alpha * 220f).roundToInt().coerceIn(28, 232), 18, 26, 42))
                        setStroke(dp(1), Color.argb(95, 255, 255, 255))
                    }
                }
                val flow = newFlowRow(hGapDp = 4, vGapDp = 4)
                val toolLabels = mapOf(
                    "mushaf" to "📖 مصحف",
                    "hadith" to "📜 حديث",
                    "radio" to "📻 إذاعة",
                    "kids_corner" to "🌟 الأطفال",
                    "device" to "📶 واي فاي"
                )
                val visibleList = ArrayList<String>()
                if (!hidden.contains("apps")) visibleList.add("📱 تطبيقات")
                if (!hidden.contains("tools")) visibleList.add("🧰 أدوات")
                tOrder.forEach { tid ->
                    val hiddenMatch = hidden.contains(tid) ||
                        (tid == "device" && hidden.contains("wifi"))
                    if (!hiddenMatch) toolLabels[tid]?.let { visibleList.add(it) }
                }
                visibleList.forEachIndexed { idx, txt ->
                    val display = if (circular) txt.substringBefore(" ") else txt
                    flow.addView(makeGlassPill(display, active = (idx == 0), circular = circular, alphaInt = (alpha * 215f).roundToInt(), textSp = (9.5f * scale).coerceIn(8.5f, 11f)))
                }
                bar.addView(flow)
                previewSmartBox.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                val wAlphaTop = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_WEATHERBGALPHA, 0.62f).coerceIn(0f, 1f)
                val wBorderTop = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_WEATHERBORDERTHICKNESS, 1.5f).coerceIn(0f, 3f)
                val aAlphaTop = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHKARALPHA, 0.78f).coerceIn(0f, 1f)
                val waPreviewRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    setPadding(dp(4), dp(8), dp(4), dp(2))
                }
                waPreviewRow.addView(TextView(this).apply {
                    text = "☀️ الطقس ${(wAlphaTop * 100).roundToInt()}%"
                    textSize = 10f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(12).toFloat()
                        setColor(Color.argb((wAlphaTop * 238f).roundToInt().coerceIn(0, 238), (ar * 0.14f + 22).toInt(), (ag * 0.14f + 32).toInt(), (ab * 0.14f + 54).toInt()))
                        if (wBorderTop > 0.05f && wAlphaTop > 0.01f) {
                            setStroke(dp(wBorderTop.roundToInt().coerceIn(1, 3)), Color.argb((wAlphaTop * 220f).roundToInt().coerceIn(0, 220), ar, ag, ab))
                        }
                    }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
                waPreviewRow.addView(TextView(this).apply {
                    text = "🤲 الأذكار ${(aAlphaTop * 100).roundToInt()}%"
                    textSize = 10f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(999).toFloat()
                        setColor(Color.argb((aAlphaTop * 235f).roundToInt().coerceIn(0, 235), (ar * 0.14f + 20).toInt(), (ag * 0.14f + 30).toInt(), (ab * 0.14f + 48).toInt()))
                        if (aAlphaTop > 0.01f) {
                            setStroke(dp(1), Color.argb((aAlphaTop * 210f).roundToInt().coerceIn(0, 210), ar, ag, ab))
                        }
                    }
                })
                previewSmartBox.addView(waPreviewRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow("شفافية ${(alpha * 100).roundToInt()}% • حجم ${(scale * 100).roundToInt()}% • ${if (circular) "أيقونات دائرية" else "كبسولات زجاجية"}")
            }

            "infobar" -> {
                val show = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWCOMPACTBAR, true)
                val alpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COMPACTBARALPHA, 0.85f).coerceIn(0f, 1f)
                val barStyle = SettingsStore.resolveCompactBarStyle(sp)
                val glass = (barStyle == "glass")
                val noBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_COMPACTBARNOBLUR, false)
                val pull = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COMPACTBARCOLORPULL, 0.0f).coerceIn(0f, 1f)
                val showDividers = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_COMPACTBARDIVIDERS, true)
                val rawSlots = SettingsStore.getStringSafely(sp, SettingsStore.KEY_COMPACTBARSLOTS, "")
                val slotArr = try { if (rawSlots.isNotBlank()) JSONArray(rawSlots) else null } catch (_: Throwable) { null }
                val defaults = listOf("prayer", "islamicEvents", "match")
                val labelMap = SLOT_TYPE_OPTIONS.toMap()
                val pal = SettingsStore.resolveAdaptivePalette(this)
                val fullyTransparent = noBlur || alpha <= 0.004f
                val box = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(8), dp(10), dp(8), dp(8))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        orientation = GradientDrawable.Orientation.BOTTOM_TOP
                        if (fullyTransparent) {
                            setColor(Color.TRANSPARENT)
                            setStroke(dp(1), Color.argb(85, 255, 255, 255))
                        } else if (barStyle == "dark-glass") {
                            val pr = Color.red(pal.panel); val pg = Color.green(pal.panel); val pb = Color.blue(pal.panel)
                            val botMix = 0.22f * pull
                            val midMix = 0.14f * pull
                            val topMix = 0.22f * pull
                            val botR = (3 + (pr - 3) * botMix).roundToInt().coerceIn(0, 255)
                            val botG = (5 + (pg - 5) * botMix).roundToInt().coerceIn(0, 255)
                            val botB = (9 + (pb - 9) * botMix).roundToInt().coerceIn(0, 255)
                            val midR = (6 + (ar - 6) * midMix).roundToInt().coerceIn(0, 255)
                            val midG = (9 + (ag - 9) * midMix).roundToInt().coerceIn(0, 255)
                            val midB = (15 + (ab - 15) * midMix).roundToInt().coerceIn(0, 255)
                            val topR = (12 + (ar - 12) * topMix).roundToInt().coerceIn(0, 255)
                            val topG = (16 + (ag - 16) * topMix).roundToInt().coerceIn(0, 255)
                            val topB = (26 + (ab - 26) * topMix).roundToInt().coerceIn(0, 255)
                            colors = intArrayOf(
                                Color.argb((alpha * 255f).roundToInt().coerceIn(0, 255), botR, botG, botB),
                                Color.argb((alpha * 0.58f * 255f).roundToInt().coerceIn(0, 255), midR, midG, midB),
                                Color.argb((alpha * 0.14f * 255f).roundToInt().coerceIn(0, 255), topR, topG, topB)
                            )
                            val borderA = ((0.12f + 0.16f * pull).coerceIn(0.08f, 0.30f) * 255f).roundToInt()
                            setStroke(dp(1), Color.argb(borderA, ar, ag, ab))
                        } else {
                            val botMix = if (glass) (0.28f * pull) else (0.16f * pull)
                            val topMix = if (glass) (0.48f * pull) else (0.44f * pull)
                            val botR = (0 + ar * botMix).roundToInt().coerceIn(0, 255)
                            val botG = (0 + ag * botMix).roundToInt().coerceIn(0, 255)
                            val botB = (0 + ab * botMix).roundToInt().coerceIn(0, 255)
                            val topR = (8 + (ar - 8) * topMix).roundToInt().coerceIn(0, 255)
                            val topG = (8 + (ag - 8) * topMix).roundToInt().coerceIn(0, 255)
                            val topB = (10 + (ab - 10) * topMix).roundToInt().coerceIn(0, 255)
                            val botA = (alpha * 255f).roundToInt().coerceIn(14, 255)
                            val topA = (alpha * (if (glass) 0.56f else 0.96f) * 255f).roundToInt().coerceIn(14, 255)
                            colors = intArrayOf(Color.argb(botA, botR, botG, botB), Color.argb(topA, topR, topG, topB))
                            val borderA = ((if (glass) 95f else 52f) + pull * 105f).roundToInt().coerceIn(32, 200)
                            setStroke(dp(1), if (pull > 0.01f) Color.argb(borderA, ar, ag, ab) else Color.argb(65, 255, 255, 255))
                        }
                    }
                }
                if (!show) {
                    box.addView(TextView(this).apply {
                        text = "شريط المعلومات مخفي حالياً"
                        textSize = 11f
                        setTextColor(Color.rgb(203, 213, 225))
                        gravity = Gravity.CENTER
                    })
                } else {
                    // Authentic horizontal 3-slot TV bar preview matching Home Info Bar
                    val barRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        gravity = Gravity.CENTER_VERTICAL
                    }
                    val iconMap = mapOf("prayer" to "🕌", "islamicEvents" to "🌙", "match" to "⚽", "notes" to "📝", "birthdays" to "🎂", "nationalEvents" to "🚩", "globalEvents" to "🌍", "weather" to "☀️")
                    for (i in 0 until 3) {
                        val obj = slotArr?.optJSONObject(i)
                        val visible = obj?.optBoolean("visible", true) ?: true
                        val type = obj?.optString("type", defaults[i]) ?: defaults[i]
                        val mappedType = when (type) {
                            "occasion", "countdown" -> "islamicEvents"
                            "note" -> "notes"
                            else -> type
                        }
                        val col = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            gravity = Gravity.CENTER
                            this.alpha = if (visible) 1f else 0.35f
                            setPadding(dp(3), dp(3), dp(3), dp(3))
                        }
                        col.addView(TextView(this).apply {
                            text = "${iconMap[mappedType] ?: "◈"} ${if (visible) "نشط" else "مخفي"}"
                            textSize = 7.8f
                            setTextColor(pal.accent)
                            gravity = Gravity.CENTER
                            maxLines = 1
                        })
                        col.addView(TextView(this).apply {
                            text = (labelMap[mappedType] ?: mappedType).substringBefore(" ")
                            textSize = 9.2f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                        })
                        barRow.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        if (showDividers && i < 2) {
                            barRow.addView(View(this).apply {
                                setBackgroundColor(Color.argb(65, 255, 255, 255))
                            }, LinearLayout.LayoutParams(1, dp(24)))
                        }
                    }
                    box.addView(barRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                }
                previewSmartBox.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                // Status chips row
                val chips = newFlowRow(hGapDp = 4, vGapDp = 4).apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(7) }
                }
                val styleLabel = when (barStyle) {
                    "dark-glass" -> "التدرج الزجاجي الأسود الداكن"
                    "glass" -> "زجاجي تكيفي"
                    else -> "داكن متدرج موحد"
                }
                chips.addView(makeGlassPill(styleLabel, active = true, textSp = 8.8f))
                chips.addView(makeGlassPill("شفافية ${(alpha * 100).roundToInt()}%", textSp = 8.8f))
                chips.addView(makeGlassPill("سحب ${(pull * 100).roundToInt()}%", textSp = 8.8f))
                previewSmartBox.addView(chips)
                addMetricRow("${if (showDividers) "فواصل مفعّلة" else "بلا فواصل"} • ${if (noBlur) "خلفية شفافة" else "تعبئة نشطة"}")
            }

            "ticker" -> {
                val show = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTICKERBAR, true)
                val alpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERALPHA, 1.0f).coerceIn(0f, 1f)
                val scale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
                val adaptive = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TICKERADAPTIVECOLOR, true)
                val pull = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERCOLORPULL, 0.0f).coerceIn(0f, 1f)
                val noBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_TICKERNOBLUR, false)
                val speed = SettingsStore.getIntSafely(sp, SettingsStore.KEY_TICKERSPEED, 45)
                val forexArr = parseJsonArrayPref(sp, SettingsStore.KEY_FOREXITEMS)
                val fullyTransparent = noBlur || alpha <= 0.004f
                val tPalPrev = SettingsStore.resolveAdaptivePalette(this)
                val vPad = (9f * scale).roundToInt().coerceIn(7, 13)
                val strip = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(8), dp(vPad), dp(8), dp(vPad))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(12).toFloat()
                        orientation = GradientDrawable.Orientation.BOTTOM_TOP
                        if (fullyTransparent) {
                            setColor(Color.TRANSPARENT)
                            setStroke(dp(1), Color.argb(80, 255, 255, 255))
                        } else if (!adaptive) {
                            colors = intArrayOf(
                                Color.argb((alpha * 255f).roundToInt().coerceIn(0, 255), 4, 6, 10),
                                Color.argb((alpha * 0.92f * 255f).roundToInt().coerceIn(0, 255), 14, 17, 24)
                            )
                            setStroke(dp(1), Color.argb((alpha * 46f).roundToInt().coerceIn(0, 56), 255, 255, 255))
                        } else {
                            val effMix = (0.32f + 0.68f * pull).coerceIn(0.32f, 1.0f)
                            val botTgtR = (Color.red(tPalPrev.panel) * 0.78f + ar * 0.22f)
                            val botTgtG = (Color.green(tPalPrev.panel) * 0.78f + ag * 0.22f)
                            val botTgtB = (Color.blue(tPalPrev.panel) * 0.78f + ab * 0.22f)
                            val topTgtR = (Color.red(tPalPrev.tile) * 0.54f + ar * 0.46f)
                            val topTgtG = (Color.green(tPalPrev.tile) * 0.54f + ag * 0.46f)
                            val topTgtB = (Color.blue(tPalPrev.tile) * 0.54f + ab * 0.46f)
                            val botR = (6f + (botTgtR - 6f) * effMix).roundToInt().coerceIn(0, 255)
                            val botG = (9f + (botTgtG - 9f) * effMix).roundToInt().coerceIn(0, 255)
                            val botB = (15f + (botTgtB - 15f) * effMix).roundToInt().coerceIn(0, 255)
                            val topR = (12f + (topTgtR - 12f) * effMix).roundToInt().coerceIn(0, 255)
                            val topG = (16f + (topTgtG - 16f) * effMix).roundToInt().coerceIn(0, 255)
                            val topB = (26f + (topTgtB - 26f) * effMix).roundToInt().coerceIn(0, 255)
                            colors = intArrayOf(
                                Color.argb((alpha * 255f).roundToInt().coerceIn(0, 255), botR, botG, botB),
                                Color.argb((alpha * 0.92f * 255f).roundToInt().coerceIn(0, 255), topR, topG, topB)
                            )
                            val borderA = ((0.24f + 0.32f * pull).coerceIn(0.22f, 0.58f) * 255f).roundToInt()
                            setStroke(dp(1), Color.argb(borderA, ar, ag, ab))
                        }
                    }
                }
                if (!show) {
                    strip.addView(TextView(this).apply {
                        text = "شريط الأخبار مخفي حالياً"
                        textSize = 11f
                        setTextColor(Color.rgb(203, 213, 225))
                        gravity = Gravity.CENTER
                    })
                } else {
                    // Realistic sample marquee row showing adaptive badge, market quote, green ▲ rise, explicit red #FF3B30 ▼ drop
                    val tickerRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        gravity = Gravity.CENTER
                    }
                    val txtSz = (9.6f * scale).coerceIn(8.5f, 11.8f)
                    val tPal = SettingsStore.resolveAdaptivePalette(this)
                    val richCol = tPal.accent
                    tickerRow.addView(TextView(this).apply {
                        text = "[محلي]"
                        textSize = txtSz
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(richCol)
                        maxLines = 1
                    })
                    tickerRow.addView(TextView(this).apply {
                        val ssb = android.text.SpannableStringBuilder(" • دولار / شيكل 3.68 ₪ ")
                        val labelEnd = ssb.indexOf("3.68")
                        if (labelEnd > 0) {
                            ssb.setSpan(android.text.style.ForegroundColorSpan(richCol), 3, labelEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        val symIdx = ssb.indexOf("₪")
                        if (symIdx >= 0) {
                            ssb.setSpan(android.text.style.ForegroundColorSpan(richCol), symIdx, symIdx + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        text = ssb
                        textSize = txtSz
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        maxLines = 1
                    })
                    tickerRow.addView(TextView(this).apply {
                        text = "▲0.3%"
                        textSize = (txtSz - 0.5f).coerceAtLeast(7.8f)
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#4ADE80"))
                        maxLines = 1
                    })
                    tickerRow.addView(TextView(this).apply {
                        text = " • ذهب "
                        textSize = txtSz
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(richCol)
                        maxLines = 1
                    })
                    tickerRow.addView(TextView(this).apply {
                        text = "▼0.4%"
                        textSize = (txtSz - 0.5f).coerceAtLeast(7.8f)
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#FF3B30"))
                        maxLines = 1
                    })
                    strip.addView(tickerRow)
                    val flow = newFlowRow(hGapDp = 4, vGapDp = 4).apply {
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(7) }
                    }
                    val shown = minOf(forexArr.length(), 4)
                    if (shown > 0) {
                        for (i in 0 until shown) {
                            val o = forexArr.optJSONObject(i) ?: continue
                            flow.addView(makeGlassPill(o.optString("label", "USD"), active = (i == 0), textSp = 8.6f))
                        }
                    } else {
                        flow.addView(makeGlassPill("USD/ILS", active = true, textSp = 8.6f))
                        flow.addView(makeGlassPill("الذهب", textSp = 8.6f))
                    }
                    strip.addView(flow)
                }
                previewSmartBox.addView(strip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow("شفافية ${(alpha * 100).roundToInt()}% • سحب ${(pull * 100).roundToInt()}% • حجم ${(scale * 100).roundToInt()}% • سرعة $speed")
            }

            "radioWorship" -> {
                val adhanVolRaw = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHANVOLUME, 0.85f)
                val adhanVol = if (adhanVolRaw > 1f) (adhanVolRaw / 100f) else adhanVolRaw
                val radioVolRaw = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_RADIOVOLUME, 0.8f)
                val radioVol = if (radioVolRaw > 1f) (radioVolRaw / 100f) else radioVolRaw
                val duckLevel = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHANDUCKLEVEL, 0.1f).coerceIn(0f, 0.5f)
                val adhanOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ADHANENABLED, true)
                val styleId = hoveredAdhanStyleId ?: OverlayDesignBuilder.getSelectedAdhanStyle(this)
                val styleLabel = OverlayDesignBuilder.ADHAN_STYLES.firstOrNull { it.first == styleId }?.second ?: styleId
                val statusRow = newFlowRow(hGapDp = 4, vGapDp = 4)
                statusRow.addView(makeGlassPill(if (adhanOn) "🕌 الأذان التلقائي مفعّل" else "🔕 الأذان التلقائي متوقف", active = adhanOn, textSp = 9.5f))
                statusRow.addView(makeGlassPill("معاينة: $styleLabel", active = hoveredAdhanStyleId != null, textSp = 8.6f))
                previewSmartBox.addView(statusRow)
                try {
                    val city = readLocationJson().optString("cityName", "أريحا")
                    val adhanCard = OverlayDesignBuilder.buildAdhanCard(
                        context = this,
                        styleId = styleId,
                        prayer = "dhuhr",
                        time = "12:15 م · معاينة",
                        city = city,
                        accentColor = accentColor,
                        animOut = smartPreviewOverlayAnimators
                    )
                    addScaledOverlayPreview(adhanCard, 175)
                } catch (_: Throwable) { }
                addGlassMeter("🔊 مستوى صوت الأذان", adhanVol)
                addGlassMeter("📻 مستوى صوت الإذاعة", radioVol)
                addGlassMeter("🔉 خفض الإذاعة أثناء الأذان", duckLevel)
            }

            "screensaver" -> {
                val ssEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERENABLED, true)
                val ssCardA = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.50f).coerceIn(0f, 1f)
                val ssClockScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.1f).coerceIn(0.7f, 1.4f)
                val ssClockAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKALPHA, 0.0f).coerceIn(0f, 0.85f)
                val ssClockStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, "analog-simple")
                val ssGradDir = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SSCLOCKGRADIENTDIRECTION, "to-bottom")
                val ssFontSize = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERFONTSIZE, 1.0f).coerceIn(0.85f, 1.3f)
                val ssDateFmt = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERDATEFORMAT, "both")
                val ssAdhkarA = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERADHKARALPHA, 0.78f).coerceIn(0f, 1f)
                val ssWBorder = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SSWEATHERBORDERWIDTH, 1.5f).coerceIn(0f, 3f)
                val ssWAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SSWEATHERBGALPHA, 0.62f).coerceIn(0f, 1f)
                val ssTicker = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all")
                val ssSwap = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
                val ssShowPrayer = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE, true)
                val ssShowInfo = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
                val ssRot = SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 10)
                val oled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)
                val activeGrp = focusedScreensaverGroup

                val grpLabel = when (activeGrp) {
                    "clock" -> "🎯 معاينة: الساعة والتاريخ"
                    "weather_adhkar" -> "🎯 معاينة: الطقس والأذكار"
                    "card" -> "🎯 معاينة: البطاقة الدوارة"
                    "infobar" -> "🎯 معاينة: الشريط السفلي"
                    "oled" -> "🎯 معاينة: حماية OLED"
                    else -> if (ssEnabled) "📺 معاينة شاشة التوقف الكاملة" else "⏸️ شاشة التوقف متوقفة"
                }
                previewSmartBox.addView(makeGlassPill(grpLabel, active = activeGrp != "overview", textSp = 9.2f).apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                })

                val miniScreen = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    alpha = if (ssEnabled) 1f else 0.55f
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        colors = intArrayOf(Color.argb(242, 7, 11, 20), Color.argb(250, 3, 5, 10))
                        setStroke(dp(if (activeGrp == "oled") 2 else 1), if (activeGrp == "oled" && oled) accentColor else Color.argb(120, ar, ag, ab))
                    }
                }

                // Weather + Adhkar mini row
                val waRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    setPadding(dp(4), dp(3), dp(4), dp(3))
                    background = if (activeGrp == "weather_adhkar") GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setStroke(dp(1), accentColor)
                    } else null
                }
                val ssWeatherMini = TextView(this).apply {
                    text = "☀️ 24° • ${(ssWAlpha * 100).roundToInt()}%"
                    textSize = 10f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    setPadding(dp(9), dp(5), dp(9), dp(5))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(999).toFloat()
                        orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        colors = intArrayOf(
                            Color.argb((ssWAlpha * 238f).roundToInt().coerceIn(0, 238), (ar * 0.14f + 24).toInt(), (ag * 0.14f + 36).toInt(), (ab * 0.14f + 60).toInt()),
                            Color.argb((ssWAlpha * 210f).roundToInt().coerceIn(0, 210), 14, 22, 38)
                        )
                        if (ssWBorder > 0.05f && ssWAlpha > 0.01f) {
                            setStroke(dp(ssWBorder.roundToInt().coerceIn(1, 3)), Color.argb((ssWAlpha * 225f).roundToInt().coerceIn(0, 225), ar, ag, ab))
                        }
                    }
                }
                val ssAdhkarMini = TextView(this).apply {
                    text = "سبحان الله • ${(ssAdhkarA * 100).roundToInt()}%"
                    textSize = 9.5f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    setPadding(dp(9), dp(5), dp(9), dp(5))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(999).toFloat()
                        orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        colors = intArrayOf(
                            Color.argb((ssAdhkarA * 235f).roundToInt().coerceIn(0, 235), (ar * 0.14f + 22).toInt(), (ag * 0.14f + 32).toInt(), (ab * 0.14f + 50).toInt()),
                            Color.argb((ssAdhkarA * 205f).roundToInt().coerceIn(0, 205), 14, 22, 36)
                        )
                        if (ssAdhkarA > 0.01f) {
                            setStroke(dp(1), Color.argb((ssAdhkarA * 215f).roundToInt().coerceIn(0, 215), ar, ag, ab))
                        }
                    }
                }
                waRow.addView(ssWeatherMini, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(5) })
                waRow.addView(ssAdhkarMini, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                miniScreen.addView(waRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })

                // Clock + Card split honoring screensaverSwapLayout
                val clockBlock = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(5), dp(5), dp(5), dp(5))
                    background = if (activeGrp == "clock") GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setStroke(dp(1), accentColor)
                    } else null
                }
                val clockTv = TextView(this).apply {
                    text = if (ssClockStyle.startsWith("analog")) "🕰️ ${previewClockView.text}" else previewClockView.text
                    textSize = (13f * ssClockScale).coerceIn(10f, 19f)
                    typeface = previewClockView.typeface
                    gravity = Gravity.CENTER
                    alpha = (1f - ssClockAlpha).coerceIn(0.15f, 1f)
                }
                applyPreviewClockGradient(clockTv, accentColor, ssGradDir)
                clockBlock.addView(clockTv)
                clockBlock.addView(TextView(this).apply {
                    text = when (ssDateFmt) { "hijri" -> "هجري"; "gregorian" -> "ميلادي"; else -> "هجري • ميلادي" }
                    textSize = 7.8f
                    setTextColor(Color.rgb(190, 205, 228))
                    gravity = Gravity.CENTER
                })
                if (ssShowPrayer) {
                    clockBlock.addView(TextView(this).apply {
                        text = "🕌 الصلاة القادمة"
                        textSize = 7.5f
                        setTextColor(accentColor)
                        gravity = Gravity.CENTER
                    })
                }

                val ssCardFeatured = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SSCARDFEATUREDMODE, true)
                val ssCardGlass = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SSCARDGLASSMODE, true)
                val ssPal = SettingsStore.resolveAdaptivePalette(this)
                val ssCardAccent = if (ssCardFeatured) ssPal.accent else accentColor
                val cardBlock = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(6), dp(6), dp(6), dp(6))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        val baseA = (ssCardA * 225f).roundToInt().coerceIn(18, 230)
                        if (ssCardFeatured) {
                            setColor(Color.argb(baseA, Color.red(ssPal.panel), Color.green(ssPal.panel), Color.blue(ssPal.panel)))
                        } else if (ssCardGlass) {
                            orientation = GradientDrawable.Orientation.TOP_BOTTOM
                            colors = intArrayOf(
                                Color.argb(baseA, (ar * 0.22f + 26).toInt().coerceAtMost(255), (ag * 0.22f + 36).toInt().coerceAtMost(255), (ab * 0.22f + 58).toInt().coerceAtMost(255)),
                                Color.argb(baseA, 16, 24, 40)
                            )
                        } else {
                            setColor(Color.argb(baseA, 12, 18, 28))
                        }
                        setStroke(dp(if (activeGrp == "card") 2 else 1), if (activeGrp == "card") ssCardAccent else if (ssCardFeatured) Color.argb(95, Color.red(ssCardAccent), Color.green(ssCardAccent), Color.blue(ssCardAccent)) else Color.argb(90, 255, 255, 255))
                    }
                }
                cardBlock.addView(TextView(this).apply {
                    text = if (ssCardFeatured) "بطاقة التوقف ★" else "🃏 بطاقة التوقف"
                    textSize = (9f * ssFontSize).coerceIn(8f, 12f)
                    typeface = if (ssCardFeatured) loadAssetTypeface("fonts/ThmanyahDisplay-Bold.otf", "tajawal") else Typeface.DEFAULT_BOLD
                    setTextColor(if (ssCardFeatured) ssCardAccent else Color.WHITE)
                    gravity = Gravity.CENTER
                })
                cardBlock.addView(TextView(this).apply {
                    text = if (ssCardFeatured) "مميز · ${ssRot}ث" else "تبديل كل ${ssRot}ث"
                    textSize = 7.6f
                    setTextColor(if (ssCardFeatured) ssPal.sub else Color.rgb(186, 202, 226))
                    gravity = Gravity.CENTER
                })

                val midRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val firstCol = if (ssSwap) cardBlock else clockBlock
                val secondCol = if (ssSwap) clockBlock else cardBlock
                midRow.addView(firstCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) })
                midRow.addView(secondCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                miniScreen.addView(midRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })

                // Bottom InfoBar & Ticker (distinct mini strips honoring all isolated Screensaver settings)
                if (ssShowInfo || ssTicker != "hidden") {
                    val ssInfoSrc = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERINFOSOURCE, "main")
                    val ssSlotsStr = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERSLOTS, "")
                    val ssSlotCount = try {
                        if (ssInfoSrc == "custom" && ssSlotsStr.isNotBlank()) {
                            val a = JSONArray(ssSlotsStr)
                            (0 until a.length()).count { a.optJSONObject(it)?.optBoolean("visible", true) != false }
                        } else 3
                    } catch (_: Throwable) { 3 }
                    val ssInfoA = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARALPHA, 0.82f).coerceIn(0f, 1f)
                    val ssInfoStyle = SettingsStore.resolveSsInfoBarStyle(sp)
                    val ssInfoPull = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARCOLORPULL, 0.0f).coerceIn(0f, 1f)
                    val ssInfoNoBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARNOBLUR, false)
                    val ssInfoDiv = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERINFOBARDIVIDERS, true)
                    val ssTickA = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERALPHA, 1.0f).coerceIn(0f, 1f)
                    val ssTickAdaptive = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERADAPTIVECOLOR, true)
                    val ssTickPull = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERCOLORPULL, 0.72f).coerceIn(0f, 1f)
                    val ssTickNoBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERNOBLUR, false)
                    val ssTickScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
                    val ssTickSpeed = SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSPEED, 45)

                    val botWrap = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        if (activeGrp == "infobar") {
                            setPadding(dp(2), dp(2), dp(2), dp(2))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(8).toFloat()
                                setStroke(dp(1), accentColor)
                            }
                        }
                    }
                    if (ssShowInfo) {
                        val infoTransparent = ssInfoNoBlur || ssInfoA <= 0.004f
                        val infoMini = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(dp(5), dp(3), dp(5), dp(3))
                            background = GradientDrawable().apply {
                                cornerRadii = if (ssTicker != "hidden") floatArrayOf(dp(7).toFloat(), dp(7).toFloat(), dp(7).toFloat(), dp(7).toFloat(), 0f, 0f, 0f, 0f) else FloatArray(8) { dp(7).toFloat() }
                                orientation = GradientDrawable.Orientation.BOTTOM_TOP
                                if (infoTransparent) {
                                    setColor(Color.TRANSPARENT)
                                    setStroke(dp(1), Color.argb(65, 255, 255, 255))
                                } else if (ssInfoStyle == "dark-glass") {
                                    val pr = Color.red(ssPal.panel); val pg = Color.green(ssPal.panel); val pb = Color.blue(ssPal.panel)
                                    val bMix = 0.22f * ssInfoPull
                                    val mMix = 0.14f * ssInfoPull
                                    val tMix = 0.22f * ssInfoPull
                                    colors = intArrayOf(
                                        Color.argb((ssInfoA * 255f).roundToInt().coerceIn(0, 255), (3 + (pr - 3) * bMix).roundToInt(), (5 + (pg - 5) * bMix).roundToInt(), (9 + (pb - 9) * bMix).roundToInt()),
                                        Color.argb((ssInfoA * 0.58f * 255f).roundToInt().coerceIn(0, 255), (6 + (ar - 6) * mMix).roundToInt(), (9 + (ag - 9) * mMix).roundToInt(), (15 + (ab - 15) * mMix).roundToInt()),
                                        Color.argb((ssInfoA * 0.14f * 255f).roundToInt().coerceIn(0, 255), (12 + (ar - 12) * tMix).roundToInt(), (16 + (ag - 16) * tMix).roundToInt(), (26 + (ab - 26) * tMix).roundToInt())
                                    )
                                    setStroke(dp(1), Color.argb(((0.12f + 0.16f * ssInfoPull).coerceIn(0.08f, 0.30f) * 255f).roundToInt(), ar, ag, ab))
                                } else if (ssInfoStyle == "glass") {
                                    val bMix = 0.10f * ssInfoPull
                                    val tMix = 0.36f * ssInfoPull
                                    colors = intArrayOf(
                                        Color.argb((ssInfoA * 255f).roundToInt().coerceIn(12, 255), (Color.red(ssPal.panel) * (1f - bMix) + ar * bMix).roundToInt(), (Color.green(ssPal.panel) * (1f - bMix) + ag * bMix).roundToInt(), (Color.blue(ssPal.panel) * (1f - bMix) + ab * bMix).roundToInt()),
                                        Color.argb((ssInfoA * 0.54f * 255f).roundToInt().coerceIn(8, 180), (Color.red(ssPal.panel) * (1f - tMix) + ar * tMix).roundToInt(), (Color.green(ssPal.panel) * (1f - tMix) + ag * tMix).roundToInt(), (Color.blue(ssPal.panel) * (1f - tMix) + ab * tMix).roundToInt())
                                    )
                                    setStroke(dp(1), Color.argb(80, ar, ag, ab))
                                } else {
                                    val tMix = 0.42f * ssInfoPull
                                    val tR = (0 + ar * tMix).roundToInt().coerceIn(0, 255)
                                    val tG = (0 + ag * tMix).roundToInt().coerceIn(0, 255)
                                    val tB = (0 + ab * tMix).roundToInt().coerceIn(0, 255)
                                    colors = intArrayOf(
                                        Color.argb((ssInfoA * 255f).roundToInt().coerceIn(12, 255), 0, 0, 0),
                                        Color.argb((ssInfoA * 0.36f * 255f).roundToInt().coerceIn(8, 160), minOf(255, tR + 48), minOf(255, tG + 48), minOf(255, tB + 48))
                                    )
                                    setStroke(dp(1), Color.argb((58f + ssInfoPull * 95f).roundToInt().coerceIn(36, 180), 255, 255, 255))
                                }
                            }
                        }
                        val infoTxt = if (ssInfoSrc == "custom") "مخصص ($ssSlotCount)" else "معلومات"
                        val styleShort = when (ssInfoStyle) { "dark-glass" -> "زجاجي داكن"; "glass" -> "زجاجي"; else -> "داكن" }
                        val slotLabels = listOf(infoTxt, styleShort, "${(ssInfoA * 100).roundToInt()}%")
                        slotLabels.forEachIndexed { idx, lbl ->
                            infoMini.addView(TextView(this).apply {
                                text = lbl
                                textSize = 7.0f
                                setTextColor(if (idx == 0) ssPal.accent else Color.WHITE)
                                gravity = Gravity.CENTER
                                maxLines = 1
                                includeFontPadding = false
                            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                            if (ssInfoDiv && idx < slotLabels.lastIndex) {
                                infoMini.addView(View(this).apply {
                                    setBackgroundColor(Color.argb(80, 255, 255, 255))
                                }, LinearLayout.LayoutParams(1, dp(10)))
                            }
                        }
                        botWrap.addView(infoMini, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                    }
                    if (ssTicker != "hidden") {
                        val tickTransparent = ssTickNoBlur || ssTickA <= 0.004f
                        val modeLbl = when (ssTicker) { "news" -> "[محلي] أخبار"; "markets" -> "دولار 3.68 ₪ ▲0.3% ▼0.4%"; else -> "[رياضة] • دولار ₪ ▼0.4%" }
                        val tickMini = TextView(this).apply {
                            val badgeCol = ssPal.accent
                            val ssb = android.text.SpannableStringBuilder("$modeLbl • ${(ssTickA * 100).roundToInt()}% • سرعة $ssTickSpeed")
                            val brEnd = modeLbl.indexOf(']') + 1
                            if (brEnd > 0) {
                                ssb.setSpan(android.text.style.ForegroundColorSpan(badgeCol), 0, brEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            val symIdx = ssb.indexOf("₪")
                            if (symIdx >= 0) {
                                ssb.setSpan(android.text.style.ForegroundColorSpan(badgeCol), symIdx, symIdx + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            val curWordIdx = ssb.indexOf("دولار")
                            if (curWordIdx >= 0) {
                                ssb.setSpan(android.text.style.ForegroundColorSpan(badgeCol), curWordIdx, curWordIdx + 5, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            val downIdx = ssb.indexOf("▼")
                            if (downIdx >= 0) {
                                val downEnd = (downIdx + 5).coerceAtMost(ssb.length)
                                ssb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#FF3B30")), downIdx, downEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            val upIdx = ssb.indexOf("▲")
                            if (upIdx >= 0) {
                                val upEnd = (upIdx + 5).coerceAtMost(ssb.length)
                                ssb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#4ADE80")), upIdx, upEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            text = ssb
                            textSize = (7.2f * ssTickScale).coerceIn(6.4f, 9.2f)
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                            includeFontPadding = false
                            maxLines = 1
                            val ssTickVPad = (4f * ssTickScale).roundToInt().coerceIn(3, 6)
                            setPadding(dp(5), dp(ssTickVPad), dp(5), dp(ssTickVPad))
                            background = GradientDrawable().apply {
                                cornerRadii = if (ssShowInfo) floatArrayOf(0f, 0f, 0f, 0f, dp(7).toFloat(), dp(7).toFloat(), dp(7).toFloat(), dp(7).toFloat()) else FloatArray(8) { dp(7).toFloat() }
                                orientation = GradientDrawable.Orientation.BOTTOM_TOP
                                if (tickTransparent) {
                                    setColor(Color.TRANSPARENT)
                                    setStroke(dp(1), Color.argb(65, 255, 255, 255))
                                } else if (!ssTickAdaptive) {
                                    colors = intArrayOf(
                                        Color.argb((ssTickA * 255f).roundToInt().coerceIn(0, 255), 4, 6, 10),
                                        Color.argb((ssTickA * 0.95f * 255f).roundToInt().coerceIn(0, 255), 14, 17, 24)
                                    )
                                    setStroke(dp(1), Color.argb((ssTickA * 46f).roundToInt().coerceIn(0, 56), 255, 255, 255))
                                } else {
                                    val effMix = (0.32f + 0.68f * ssTickPull).coerceIn(0.32f, 1.0f)
                                    val bTgtR = (Color.red(ssPal.panel) * 0.76f + ar * 0.24f)
                                    val bTgtG = (Color.green(ssPal.panel) * 0.76f + ag * 0.24f)
                                    val bTgtB = (Color.blue(ssPal.panel) * 0.76f + ab * 0.24f)
                                    val tTgtR = (Color.red(ssPal.tile) * 0.52f + ar * 0.48f)
                                    val tTgtG = (Color.green(ssPal.tile) * 0.52f + ag * 0.48f)
                                    val tTgtB = (Color.blue(ssPal.tile) * 0.52f + ab * 0.48f)
                                    val bR = (6f + (bTgtR - 6f) * effMix).roundToInt().coerceIn(0, 255)
                                    val bG = (9f + (bTgtG - 9f) * effMix).roundToInt().coerceIn(0, 255)
                                    val bB = (15f + (bTgtB - 15f) * effMix).roundToInt().coerceIn(0, 255)
                                    val tR = (12f + (tTgtR - 12f) * effMix).roundToInt().coerceIn(0, 255)
                                    val tG = (16f + (tTgtG - 16f) * effMix).roundToInt().coerceIn(0, 255)
                                    val tB = (26f + (tTgtB - 26f) * effMix).roundToInt().coerceIn(0, 255)
                                    colors = intArrayOf(
                                        Color.argb((ssTickA * 255f).roundToInt().coerceIn(0, 255), bR, bG, bB),
                                        Color.argb((ssTickA * 0.95f * 255f).roundToInt().coerceIn(0, 255), tR, tG, tB)
                                    )
                                    val borderA = ((0.24f + 0.32f * ssTickPull).coerceIn(0.22f, 0.58f) * 255f).roundToInt()
                                    setStroke(dp(1), Color.argb(borderA, ar, ag, ab))
                                }
                            }
                        }
                        botWrap.addView(tickMini, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                    }
                    miniScreen.addView(botWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                }
                previewSmartBox.addView(miniScreen, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow(if (oled) "OLED محمي ✓ • بطاقة ${(ssCardA * 100).roundToInt()}% • ساعة ${(ssClockScale * 100).roundToInt()}%" else "OLED متوقف • بطاقة ${(ssCardA * 100).roundToInt()}%")
            }

            "fonts" -> {
                val uiTf = loadTypefaceSafe(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal"), bold = false)
                val sacTf = loadTypefaceSafe(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri"), bold = false)
                val fScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_FONTSCALE, 1.0f).coerceIn(0.85f, 1.25f)
                val fWeight = SettingsStore.getIntSafely(sp, SettingsStore.KEY_FONTWEIGHTMODE, 400)
                previewSmartBox.addView(TextView(this).apply {
                    text = "﴿ بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ﴾"
                    typeface = sacTf
                    textSize = (15.5f * fScale).coerceIn(12f, 20f)
                    setTextColor(accentColor)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, dp(8))
                })
                previewSmartBox.addView(TextView(this).apply {
                    text = "مِحور TV · قراءة واضحة ومريحة للتلفاز"
                    typeface = uiTf
                    textSize = (12.5f * fScale).coerceIn(10f, 16f)
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                })
                addMetricRow("مقياس الخط ${(fScale * 100).roundToInt()}% • السُمك $fWeight")
            }

            "notifications" -> {
                val on = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFICATIONSENABLED, true)
                val quiet = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFQUIETENABLED, false)
                val snd = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFSOUND, true)
                val remStyle = hoveredReminderStyleId ?: OverlayDesignBuilder.getSelectedReminderStyle(this)
                val remLabel = OverlayDesignBuilder.REMINDER_STYLES.firstOrNull { it.first == remStyle }?.second ?: remStyle
                val city = readLocationJson().optString("cityName", "أريحا")
                val flow = newFlowRow(hGapDp = 4, vGapDp = 4)
                flow.addView(makeGlassPill(if (on) "🔔 مفعّلة" else "🔕 متوقفة", active = on, textSp = 9.5f))
                flow.addView(makeGlassPill(if (quiet) "🌙 هدوء مفعّل" else "الهدوء متوقف", active = quiet, textSp = 9.5f))
                flow.addView(makeGlassPill(if (snd) "🔊 بصوت" else "🔇 صامت", active = snd, textSp = 9.5f))
                previewSmartBox.addView(flow)
                try {
                    val remCard = OverlayDesignBuilder.buildReminderCard(
                        context = this,
                        styleId = remStyle,
                        title = "تذكير ذكي",
                        body = "تبقى 10 دقائق على صلاة العصر",
                        meta = city,
                        accentColor = accentColor
                    )
                    addScaledOverlayPreview(remCard, 120)
                } catch (_: Throwable) { }
                addMetricRow("نمط التذكير: $remLabel")
            }

            "kids" -> {
                val showTop = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_KIDS_SHOW_IN_APPSGRID, true)
                val lockOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_KIDS_PARENTAL_LOCK, true)
                val lockMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_KIDS_LOCK_MODE, "math")
                val timerMin = SettingsStore.getIntSafely(sp, SettingsStore.KEY_KIDS_TIMER_MINUTES, 30)
                val stars = SettingsStore.getIntSafely(sp, SettingsStore.KEY_KIDS_STARS, 0)
                val hero = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(14), dp(12), dp(14))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(16).toFloat()
                        orientation = GradientDrawable.Orientation.TL_BR
                        colors = intArrayOf(Color.argb(215, 255, 138, 0), Color.argb(215, 236, 72, 153))
                        setStroke(dp(1), Color.argb(130, 255, 255, 255))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                    addView(TextView(context).apply {
                        text = "🌟 واحة الأطفال"
                        textSize = 15f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER
                    })
                    addView(TextView(context).apply {
                        text = "⭐ $stars نجمة ذهبية مكتسبة"
                        textSize = 12f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.parseColor("#FEF08A"))
                        gravity = Gravity.CENTER
                        setPadding(0, dp(4), 0, 0)
                    })
                }
                previewSmartBox.addView(hero)
                val flow = newFlowRow(hGapDp = 4, vGapDp = 4)
                flow.addView(makeGlassPill(if (showTop) "ظاهر في شبكة التطبيقات" else "مخفي من شبكة التطبيقات", active = showTop, textSp = 9.5f))
                flow.addView(makeGlassPill(if (lockOn) (if (lockMode == "pin") "قفل: PIN" else "قفل: حسابي") else "بدون قفل", active = lockOn, textSp = 9.5f))
                flow.addView(makeGlassPill(if (timerMin > 0) "راحة: $timerMin د" else "بدون حد", active = timerMin > 0, textSp = 9.5f))
                previewSmartBox.addView(flow)
                addMetricRow("القصص • الفيديو الآمن • التعلم • القرآن • الألعاب")
            }

            "location" -> {
                val loc = readLocationJson()
                val city = loc.optString("cityName", "أريحا")
                val country = loc.optString("countryName", "فلسطين")
                val tzId = loc.optString("timeZone", "Asia/Hebron")
                val locCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        orientation = GradientDrawable.Orientation.TL_BR
                        colors = intArrayOf(Color.argb(215, (ar * 0.25f + 22).toInt(), (ag * 0.25f + 32).toInt(), (ab * 0.25f + 54).toInt()), Color.argb(230, 12, 18, 32))
                        setStroke(dp(1), Color.argb(120, ar, ag, ab))
                    }
                }
                locCard.addView(TextView(this).apply {
                    text = "📍 $city — $country"
                    textSize = 12.5f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                })
                locCard.addView(TextView(this).apply {
                    text = cachedNextPrayerLine.ifBlank { "جاري حساب المواقيت..." }
                    textSize = 10f
                    setTextColor(accentColor)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(5), 0, dp(4))
                })
                locCard.addView(makeGlassPill("🕒 $tzId", active = false, textSp = 8.6f))
                previewSmartBox.addView(locCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow("يتم تحديث المواقيت والطقس واتجاه القبلة تلقائياً")
            }

            "appearance" -> {
                if (appearanceSubTab == "modes" || hoveredThemeModeId != null) {
                    val previewMode = hoveredThemeModeId
                        ?: SettingsStore.getStringSafely(sp, SettingsStore.KEY_ACTIVE_THEME_PRESET, "default").ifBlank { "default" }
                    val modeBg: IntArray
                    val modeAccent: Int
                    val modeTitle: String
                    val modeDesc: String
                    val showCard: Boolean
                    val cardAlphaInt: Int
                    val showBars: Boolean
                    val showAdhkar: Boolean
                    val clockSample: String
                    val clockSizeSp: Float
                    val borderStroke: Int
                    when (previewMode) {
                        "oled_royal" -> {
                            modeBg = intArrayOf(Color.parseColor("#000000"), Color.parseColor("#0A0803"))
                            modeAccent = Color.parseColor("#D4AF37")
                            modeTitle = "👑 الوضع الليلي الملكي (OLED)"
                            modeDesc = "سواد ملكي نقي + ذهب فاخر + حماية OLED عالية"
                            showCard = true; cardAlphaInt = 155; showBars = true; showAdhkar = true
                            clockSample = "٠٩:٤٢"; clockSizeSp = 24f; borderStroke = 2
                        }
                        "cinematic" -> {
                            modeBg = intArrayOf(Color.parseColor("#1D3557"), Color.parseColor("#457B9D"))
                            modeAccent = Color.parseColor("#7DD3FC")
                            modeTitle = "🎬 الوضع السينمائي الشفاف"
                            modeDesc = "خلفية طبيعية مشرقة + زجاج شفاف + خط أميري"
                            showCard = true; cardAlphaInt = 65; showBars = true; showAdhkar = true
                            clockSample = "09:42"; clockSizeSp = 22f; borderStroke = 1
                        }
                        "family_bright" -> {
                            modeBg = intArrayOf(Color.parseColor("#0C4A6E"), Color.parseColor("#155E75"))
                            modeAccent = Color.parseColor("#FDE047")
                            modeTitle = "☀️ الوضع العائلي المشرق"
                            modeDesc = "خطوط عريضة واضحة + تباين عالٍ + أذكار مشرقة"
                            showCard = true; cardAlphaInt = 225; showBars = true; showAdhkar = true
                            clockSample = "09:42"; clockSizeSp = 26f; borderStroke = 2
                        }
                        "minimal_focus" -> {
                            modeBg = intArrayOf(Color.parseColor("#0F172A"), Color.parseColor("#1E293B"))
                            modeAccent = Color.parseColor("#CBD5E1")
                            modeTitle = "🧘 وضع التركيز والبساطة"
                            modeDesc = "واجهة هادئة: ساعة وطقس وتطبيقات أساسية فقط"
                            showCard = false; cardAlphaInt = 0; showBars = false; showAdhkar = false
                            clockSample = "09:42"; clockSizeSp = 28f; borderStroke = 1
                        }
                        else -> {
                            modeBg = intArrayOf(Color.parseColor("#132238"), Color.parseColor("#0B1324"))
                            modeAccent = Color.parseColor("#38BDF8")
                            modeTitle = "✨ الوضع الافتراضي الأصلي"
                            modeDesc = "تصميم اللانشر المتوازن والألوان التكيفية الأصلية"
                            showCard = true; cardAlphaInt = 135; showBars = true; showAdhkar = true
                            clockSample = "09:42"; clockSizeSp = 23f; borderStroke = 1
                        }
                    }
                    val mAr = Color.red(modeAccent); val mAg = Color.green(modeAccent); val mAb = Color.blue(modeAccent)
                    val mockScreen = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(10), dp(10), dp(10), dp(10))
                        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, modeBg).apply {
                            cornerRadius = dp(16).toFloat()
                            setStroke(dp(borderStroke), modeAccent)
                        }
                    }
                    // Top bar mock
                    val topMock = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }
                    topMock.addView(TextView(this).apply {
                        text = "☀ 26° أريحا"
                        textSize = 8.4f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        setPadding(dp(6), dp(2), dp(6), dp(2))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(8).toFloat()
                            setColor(Color.argb(if (previewMode == "cinematic") 70 else 155, 10, 14, 24))
                            setStroke(dp(1), Color.argb(165, mAr, mAg, mAb))
                        }
                    })
                    topMock.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                    topMock.addView(TextView(this).apply {
                        text = if (previewMode == "minimal_focus") "التطبيقات" else "الإعدادات • الأدوات"
                        textSize = 8f
                        setTextColor(modeAccent)
                        setPadding(dp(6), dp(2), dp(6), dp(2))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(8).toFloat()
                            setColor(Color.argb(if (previewMode == "cinematic") 55 else 135, 12, 16, 26))
                            setStroke(dp(1), Color.argb(110, mAr, mAg, mAb))
                        }
                    })
                    mockScreen.addView(topMock, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                    // Smart Greeting + Clock
                    mockScreen.addView(TextView(this).apply {
                        text = "مساء الخير والبركة"
                        textSize = 8.4f
                        setTextColor(modeAccent)
                        gravity = Gravity.CENTER
                        setPadding(0, dp(8), 0, 0)
                    })
                    mockScreen.addView(TextView(this).apply {
                        text = clockSample
                        textSize = clockSizeSp
                        typeface = if (previewMode == "family_bright" || previewMode == "oled_royal") Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                        setTextColor(if (previewMode == "oled_royal") modeAccent else Color.WHITE)
                        gravity = Gravity.CENTER
                    })
                    // Center card mock
                    if (showCard) {
                        val cardMock = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            gravity = Gravity.CENTER
                            setPadding(dp(8), dp(8), dp(8), dp(8))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(11).toFloat()
                                setColor(Color.argb(cardAlphaInt, if (previewMode == "oled_royal") 12 else 22, if (previewMode == "oled_royal") 10 else 36, if (previewMode == "oled_royal") 4 else 58))
                                setStroke(dp(borderStroke), Color.argb(if (previewMode == "oled_royal") 220 else 135, mAr, mAg, mAb))
                            }
                        }
                        cardMock.addView(TextView(this).apply {
                            text = if (previewMode == "oled_royal") "✦ البطاقة الملكية الذهبية ✦" else "البطاقة التفاعلية • مواقيت الصلاة"
                            textSize = if (previewMode == "family_bright") 9.8f else 8.6f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(if (previewMode == "family_bright") Color.WHITE else modeAccent)
                            gravity = Gravity.CENTER
                        })
                        mockScreen.addView(cardMock, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
                    } else {
                        mockScreen.addView(TextView(this).apply {
                            text = "مساحة صافية هادئة بدون بطاقة"
                            textSize = 8.4f
                            setTextColor(Color.argb(150, 226, 232, 240))
                            gravity = Gravity.CENTER
                            setPadding(0, dp(10), 0, dp(10))
                        })
                    }
                    // Adhkar capsule
                    if (showAdhkar) {
                        mockScreen.addView(TextView(this).apply {
                            text = "سبحان الله وبحمده"
                            textSize = if (previewMode == "family_bright") 9.2f else 8.2f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(if (previewMode == "oled_royal") modeAccent else Color.WHITE)
                            gravity = Gravity.CENTER
                            setPadding(dp(10), dp(3), dp(10), dp(3))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(999).toFloat()
                                setColor(Color.argb(if (previewMode == "family_bright") 220 else 130, mAr, mAg, mAb))
                            }
                        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
                    }
                    // Dock mock
                    val dockRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                    }
                    repeat(4) { i ->
                        dockRow.addView(View(this).apply {
                            background = GradientDrawable().apply {
                                cornerRadius = dp(6).toFloat()
                                setColor(Color.argb(if (i == 0) 210 else 110, mAr, mAg, mAb))
                            }
                        }, LinearLayout.LayoutParams(dp(22), dp(14)).apply { marginStart = dp(3); marginEnd = dp(3) })
                    }
                    mockScreen.addView(dockRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
                    // Ticker/InfoBar mock
                    if (showBars) {
                        mockScreen.addView(View(this).apply {
                            background = GradientDrawable().apply {
                                cornerRadius = dp(4).toFloat()
                                setColor(Color.argb(115, mAr, mAg, mAb))
                            }
                        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(7) })
                    }
                    previewSmartBox.addView(mockScreen, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
                    previewSmartBox.addView(TextView(this).apply {
                        text = modeTitle
                        textSize = 11.8f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(modeAccent)
                        gravity = Gravity.CENTER
                    })
                    addMetricRow(modeDesc)
                } else if (appearanceSubTab == "perf") {
                    val colorMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_THEMECOLORMODE, "adaptive")
                    val pullDeg = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COLORPULLDEGREE, 1.0f).coerceIn(0f, 1f)
                    val wMotion = hoveredWeatherMotion ?: SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
                    val mHome = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONHOME, true)
                    val mCard = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONCARD, true)
                    val mSs = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONSS, true)
                    val aAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHKARALPHA, 0.78f).coerceIn(0f, 1f)

                    val flow = newFlowRow(hGapDp = 4, vGapDp = 4)
                    flow.addView(makeGlassPill("طقس: $wMotion", active = wMotion != "static", textSp = 9.2f))
                    flow.addView(makeGlassPill("أيقونات الرئيسية", active = mHome, textSp = 9.2f))
                    flow.addView(makeGlassPill("أيقونات البطاقة", active = mCard, textSp = 9.2f))
                    flow.addView(makeGlassPill("أيقونات التوقف", active = mSs, textSp = 9.2f))
                    flow.addView(makeGlassPill(if (colorMode == "adaptive") "لون تكيفي" else "لون مخصص", active = true, textSp = 9.2f))
                    previewSmartBox.addView(flow)

                    addGlassMeter("درجة سحب اللون من الخلفية", pullDeg)
                    addGlassMeter("تعتيم الشاشة", dimPct.coerceIn(0f, 0.7f))
                    addGlassMeter("شفافية كبسولة الأذكار", aAlpha)
                    addMetricRow("الواجهة نيتف 100% ومسرّعة بالعتاد تلقائياً (60fps)")
                } else {
                    val colorMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_THEMECOLORMODE, "adaptive")
                    val pullDeg = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COLORPULLDEGREE, 1.0f).coerceIn(0f, 1f)
                    val bgThemeName = when (SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGTHEME, "adaptive")) {
                        "dark" -> "داكن ثابت"
                        "custom" -> "لون مخصص"
                        else -> "تكيفي مع الخلفية"
                    }
                    val transLabel = when (wpTransitionMode) {
                        "zoom" -> "تكبير"
                        "slide" -> "انزلاق"
                        "flash" -> "توهّج ضوئي"
                        "none" -> "فوري"
                        else -> "تلاشي"
                    }
                    val rotLabel = if (!wpAutoRotate || wpRotateMin <= 0) "متوقف" else "كل $wpRotateMin د"

                    // Live rounded wallpaper stage inside Column 3 with live transition playback
                    val wpStage = FrameLayout(this).apply {
                        clipToOutline = true
                        outlineProvider = ViewOutlineProvider.BACKGROUND
                        background = GradientDrawable().apply {
                            cornerRadius = dp(14).toFloat()
                            orientation = GradientDrawable.Orientation.TL_BR
                            colors = intArrayOf(
                                Color.argb(235, (ar * 0.42f + 16).toInt().coerceAtMost(255), (ag * 0.42f + 22).toInt().coerceAtMost(255), (ab * 0.42f + 38).toInt().coerceAtMost(255)),
                                pageBgColor
                            )
                            setStroke(dp(1), Color.argb(170, ar, ag, ab))
                        }
                    }
                    val wpImgView = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        if (prevAppearanceWpDrawable != null) setImageDrawable(prevAppearanceWpDrawable)
                    }
                    appearancePreviewWpView = wpImgView
                    wpStage.addView(wpImgView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

                    val bottomScrim = View(this).apply {
                        background = GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            intArrayOf(Color.TRANSPARENT, Color.argb(195, 8, 12, 22))
                        )
                    }
                    wpStage.addView(bottomScrim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52), Gravity.BOTTOM))

                    val badgeBox = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(4), dp(8), dp(6))
                    }
                    badgeBox.addView(TextView(this).apply {
                        text = "خلفية #${wpIdx + 1} • انتقال: $transLabel"
                        textSize = 10.6f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER
                    })
                    wpStage.addView(badgeBox, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
                    previewSmartBox.addView(wpStage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(104)).apply {
                        bottomMargin = dp(8)
                    })

                    val reqToken = "$wpIdx|$wpTransitionMode|$wpTransitionPreviewToken|${wpStage.hashCode()}"
                    wpStage.tag = reqToken
                    val appCtx = applicationContext
                    ioExecutor.execute {
                        val targetBmp = SettingsStore.loadWallpaperUnderlayBitmap(appCtx)
                        var demoPrevBmp: Bitmap? = null
                        if (triggerWpTransitionFromChip) {
                            try {
                                val totalWp = SettingsStore.getWallpaperCount(appCtx).coerceAtLeast(1)
                                val altAssetIdx = if (totalWp > 1) (wpIdx + 1) % DEFAULT_WALLPAPER_THUMBS.size else 1
                                assets.open(DEFAULT_WALLPAPER_THUMBS[altAssetIdx % DEFAULT_WALLPAPER_THUMBS.size]).use { ins ->
                                    demoPrevBmp = decodeSampledBitmap(ins.readBytes(), 420, 240)
                                }
                            } catch (_: Throwable) { }
                        }
                        runOnUiThread {
                            if (isFinishing || isDestroyed || wpStage.tag != reqToken || wpImgView.parent == null) return@runOnUiThread
                            val bmp = targetBmp ?: return@runOnUiThread
                            wpStage.post {
                                if (isFinishing || isDestroyed || wpStage.tag != reqToken || wpImgView.parent == null) return@post
                                if (triggerWpTransitionFromChip && demoPrevBmp != null) {
                                    wpImgView.setImageBitmap(demoPrevBmp)
                                }
                                if ((triggerWpTransitionFromChip || triggerWpTransitionFromIdx) && wpImgView.drawable != null) {
                                    NativeResourcePool.applyWallpaperTransition(wpImgView, bmp, wpTransitionMode)
                                } else {
                                    NativeResourcePool.applyWallpaperTransition(wpImgView, bmp, "none")
                                }
                            }
                        }
                    }

                    val chipRow = newFlowRow(hGapDp = 4, vGapDp = 4).apply {
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                    }
                    chipRow.addView(makeGlassPill(if (colorMode == "adaptive") "لون تكيفي" else "لون مخصص", active = true, textSp = 8.4f))
                    chipRow.addView(makeGlassPill(bgThemeName, textSp = 8.4f))
                    chipRow.addView(makeGlassPill(rotLabel, textSp = 8.4f))
                    previewSmartBox.addView(chipRow)
                    addGlassMeter("درجة سحب اللون من الخلفية", pullDeg)
                    addGlassMeter("تعتيم الشاشة", dimPct.coerceIn(0f, 0.7f))
                }
            }

            "setup" -> {
                val upd = AppUpdater.getAvailableUpdate(this)
                val statusCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        orientation = GradientDrawable.Orientation.TL_BR
                        colors = intArrayOf(Color.argb(215, 22, 34, 56), Color.argb(232, 11, 17, 30))
                        setStroke(dp(1), Color.argb(120, ar, ag, ab))
                    }
                }
                statusCard.addView(TextView(this).apply {
                    text = "🛠️ جاهزية النظام والتكامل"
                    textSize = 11.5f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                })
                val chipRow = newFlowRow(hGapDp = 4, vGapDp = 4).apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(7) }
                }
                chipRow.addView(makeGlassPill("🛡️ تحديثات موقّعة", active = true, textSp = 8.6f))
                chipRow.addView(makeGlassPill(if (upd != null) "⬆️ ${upd.versionName}" else "✓ محدّث", active = (upd != null), textSp = 8.6f))
                statusCard.addView(chipRow)
                previewSmartBox.addView(statusCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow("النسخ الاحتياطي وتفعيل اللانشر الافتراضي متاحان هنا")
            }

            "copyright" -> {
                val verName = try {
                    packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.0"
                } catch (_: Throwable) { "1.0.0" }
                val ipCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(14), dp(12), dp(14))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        orientation = GradientDrawable.Orientation.TL_BR
                        colors = intArrayOf(Color.argb(225, 20, 30, 50), Color.argb(240, 10, 15, 26))
                        setStroke(dp(1), Color.argb(145, ar, ag, ab))
                    }
                }
                ipCard.addView(TextView(this).apply {
                    text = "©️ Wael Original Launcher"
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(accentColor)
                    gravity = Gravity.CENTER
                })
                ipCard.addView(TextView(this).apply {
                    text = "تطوير وملكية حصرية للمطور وائل (Wael)\nجميع الحقوق محفوظة — All Rights Reserved"
                    textSize = 9.8f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(6), 0, dp(8))
                })
                val chipRow = newFlowRow(hGapDp = 4, vGapDp = 4)
                chipRow.addView(makeGlassPill("الإصدار v$verName", active = true, textSp = 8.4f))
                chipRow.addView(makeGlassPill("موقّع رقمياً SHA-256", active = true, textSp = 8.4f))
                ipCard.addView(chipRow)
                previewSmartBox.addView(ipCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addMetricRow(packageName)
            }

            else -> {
                val swatch = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        orientation = GradientDrawable.Orientation.TL_BR
                        colors = intArrayOf(
                            Color.argb(225, (ar * 0.4f + 20).toInt(), (ag * 0.4f + 28).toInt(), (ab * 0.4f + 46).toInt()),
                            pageBgColor
                        )
                        setStroke(dp(1), accentColor)
                    }
                }
                swatch.addView(TextView(this).apply {
                    text = "✨ معاينة حية فورية"
                    textSize = 11.5f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                })
                swatch.addView(TextView(this).apply {
                    val loc = readLocationJson()
                    text = "📍 ${loc.optString("cityName", "أريحا")}  •  خلفية #${wpIdx + 1}"
                    textSize = 10.5f
                    setTextColor(Color.rgb(214, 224, 240))
                    gravity = Gravity.CENTER
                    setPadding(0, dp(5), 0, 0)
                })
                previewSmartBox.addView(swatch, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addGlassMeter("🌙 تعتيم الشاشة", dimPct.coerceIn(0f, 0.7f))
            }
        }
    }

    /** Lightweight per-second update: keeps top fixed clock live across ALL sections. */
    private fun updateClockTickOnly() {
        if (!::previewClockView.isInitialized) return
        val sp = SettingsStore.prefs(this)
        val locObj = readLocationJson()
        val tzId = locObj.optString("timeZone", "Asia/Hebron")
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val rawClockStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKSTYLE, "classic")
        val clockStyle = when (rawClockStyle) {
            "accent", "amiri-royal", "kufi-arch", "gradient" -> "classic"
            else -> rawClockStyle
        }
        val use24 = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)
        val clockNum = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKNUMERALS, "en")
        val formatted = formatNativeClockText(use24, clockNum, clockStyle, tz)
        if (previewClockView.text != formatted) previewClockView.text = formatted
        val minKey = System.currentTimeMillis() / 60_000L
        if (minKey != lastMinuteKey) {
            updateLivePreview()
        }
    }

    private fun readLiveWeatherDetails(sp: SharedPreferences): Triple<String, String, String> {
        val cached = sp.getString("live_weather_cache", null)
        if (!cached.isNullOrBlank()) {
            try {
                val cur = JSONObject(cached).optJSONObject("current")
                val t = cur?.optDouble("temperature_2m", Double.NaN)
                val code = cur?.optInt("weather_code", 0) ?: 0
                val (cond, iconKey) = when (code) {
                    0 -> "صافٍ" to "sun"
                    1, 2 -> "غائم جزئياً" to "partly"
                    3 -> "غائم" to "cloud"
                    45, 48 -> "ضباب" to "fog"
                    in 51..67, in 80..82 -> "ممطر" to "rain"
                    in 71..77, 85, 86 -> "ثلج" to "cloud"
                    95, 96, 99 -> "عاصف" to "storm"
                    else -> "معتدل" to "sun"
                }
                if (t != null && !t.isNaN()) {
                    return Triple("${t.toInt()}°", cond, iconKey)
                }
            } catch (_: Throwable) { }
        }
        return Triple("24°", "صافٍ", "sun")
    }

    private fun readLiveWeatherSnippet(sp: SharedPreferences): Pair<String, String> {
        val (temp, cond, _) = readLiveWeatherDetails(sp)
        return "☀️  $temp" to cond
    }

    private fun applyWeatherGlyphMotion(
        target: View,
        mode: String,
        enabled: Boolean,
        iconKey: String,
        isSpotlight: Boolean
    ): Animator? {
        target.animate().cancel()
        target.scaleX = 1f
        target.scaleY = 1f
        target.rotation = 0f
        target.translationY = 0f
        if (!enabled || mode == "static") return null
        return when (mode) {
            "pulse" -> {
                val peak = if (isSpotlight) 1.20f else 1.15f
                val sx = ObjectAnimator.ofFloat(target, View.SCALE_X, 1f, peak).apply {
                    duration = 900L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                val sy = ObjectAnimator.ofFloat(target, View.SCALE_Y, 1f, peak).apply {
                    duration = 900L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                AnimatorSet().apply { playTogether(sx, sy); start() }
            }
            "float" -> {
                val dy = -dpF(if (isSpotlight) 5f else 3.5f)
                ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, 0f, dy).apply {
                    duration = 1400L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                    start()
                }
            }
            else -> {
                if (iconKey.contains("sun", ignoreCase = true)) {
                    ObjectAnimator.ofFloat(target, View.ROTATION, 0f, 360f).apply {
                        duration = 9000L
                        repeatCount = ValueAnimator.INFINITE
                        interpolator = LinearInterpolator()
                        start()
                    }
                } else {
                    null
                }
            }
        }
    }

    private var pendingRestoreIndex: Int = -1
    private var settingsDirty: Boolean = false
    private val dirtyKeys = LinkedHashSet<String>()
    private val sessionDirtyKeys = LinkedHashSet<String>()
    private var sessionBatchSent: Boolean = false
    private val dpadGuard = FocusEngine.DpadGuard(
        bounceWindowMs = 200L,
        initialRepeatDelayMs = 360L,
        repeatIntervalMs = 200L
    )
    private val persistExecutor = Executors.newSingleThreadExecutor()

    private fun detectScreensaverFocusGroup(v: View): String {
        val tagStr = (v.tag as? String ?: "")
        if (tagStr.contains("Clock", true) || tagStr.contains("DATEFORMAT", true) || tagStr.contains("ssClock", true) ||
            tagStr.contains("الساعة") || tagStr.contains("ساعة") || tagStr.contains("تدرج") || tagStr.contains("تاريخ")) return "clock"
        if (tagStr.contains("WEATHER", true) || tagStr.contains("ADHKAR", true) ||
            tagStr.contains("الطقس") || tagStr.contains("أذكار")) return "weather_adhkar"
        if (tagStr.contains("CARD", true) || tagStr.contains("FONTSIZE", true) || tagStr.contains("ROTATE", true) ||
            tagStr.contains("SWAP", true) || tagStr.contains("tabs", true) ||
            tagStr.contains("البطاقة") || tagStr.contains("بطاقة") || tagStr.contains("تبديل") ||
            tagStr.contains("خط") || tagStr.contains("موضع")) return "card"
        if (tagStr.contains("TICKER", true) || tagStr.contains("INFOBAR", true) || tagStr.contains("INFOSOURCE", true) ||
            tagStr.contains("PRAYERLINE", true) || tagStr.contains("ssslot", true) ||
            tagStr.contains("الشريط") || tagStr.contains("شريط") || tagStr.contains("الصلاة") || tagStr.contains("معلومات")) return "infobar"
        if (tagStr.contains("OLED", true) || tagStr.contains("SCREENSAVERENABLED", true) ||
            tagStr.contains("ss:preview", true) || tagStr.contains("ss:dreamsys", true) ||
            tagStr.contains("OLED") || tagStr.contains("شاشة التوقف")) return "oled"
        return "overview"
    }

    private fun detectFocusedElementPreview(v: View): String {
        val tagStr = (v.tag as? String ?: "")
        if (tagStr.contains(SettingsStore.KEY_SSWEATHERBGALPHA, true) ||
            tagStr.contains(SettingsStore.KEY_SSWEATHERBORDERWIDTH, true)) {
            return "ss_weather"
        }
        if (tagStr.contains(SettingsStore.KEY_SCREENSAVERADHKARALPHA, true)) {
            return "ss_adhkar"
        }
        if (tagStr.contains(SettingsStore.KEY_WEATHERBGALPHA, true) ||
            tagStr.contains(SettingsStore.KEY_WEATHERBORDERTHICKNESS, true) ||
            tagStr.contains(SettingsStore.KEY_SHOWTOPWEATHER, true) ||
            tagStr.contains(SettingsStore.KEY_WEATHERICONMOTION, true) ||
            tagStr.contains("كبسولة الطقس") ||
            tagStr.contains("حركة أيقونة الطقس") ||
            tagStr.contains("topvis:weather", true)) {
            return "weather"
        }
        if (tagStr.contains(SettingsStore.KEY_ADHKARALPHA, true) ||
            tagStr.contains("كبسولة الأذكار") ||
            tagStr.contains("الأذكار")) {
            return "adhkar"
        }
        return "none"
    }

    private fun applySpotlightWeatherStyle(alpha: Float, borderPx: Float, ar: Int, ag: Int, ab: Int) {
        val card = activeSpotlightWeatherCard ?: return
        val clamped = alpha.coerceIn(0f, 1f)
        val bPx = borderPx.coerceIn(0f, 3f)
        val fillTop = (clamped * 244f).roundToInt().coerceIn(0, 244)
        val fillBot = (clamped * 214f).roundToInt().coerceIn(0, 214)
        val borderAlpha = if (clamped <= 0.01f || bPx <= 0.05f) 0 else (clamped * 238f).roundToInt().coerceIn(0, 238)
        card.background = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
            colors = intArrayOf(
                Color.argb(fillTop, (ar * 0.16f + 26).toInt(), (ag * 0.16f + 38).toInt(), (ab * 0.16f + 62).toInt()),
                Color.argb(fillBot, 12, 20, 36)
            )
            if (borderAlpha > 0) {
                setStroke(dp(bPx.roundToInt().coerceIn(1, 3)), Color.argb(borderAlpha, ar, ag, ab))
            }
        }
        activeSpotlightWeatherDivider?.let { dv ->
            dv.alpha = clamped
            dv.background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(Color.argb(235, ar, ag, ab), Color.argb(130, 255, 255, 255), Color.argb(0, ar, ag, ab))
            }
        }
        activeSpotlightWeatherMeta?.text = "الشفافية: ${(clamped * 100).roundToInt()}%  •  سمك الإطار: ${String.format(Locale.US, "%.1f px", bPx)}"
    }

    private fun applySpotlightAdhkarStyle(alpha: Float, ar: Int, ag: Int, ab: Int) {
        val card = activeSpotlightAdhkarCard ?: return
        val clamped = alpha.coerceIn(0f, 1f)
        val bgAlpha = (clamped * 242f).roundToInt().coerceIn(0, 242)
        val borderAlpha = if (clamped <= 0.01f) 0 else (clamped * 228f).roundToInt().coerceIn(0, 228)
        card.background = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
            colors = intArrayOf(
                Color.argb(bgAlpha, (ar * 0.15f + 26).toInt(), (ag * 0.15f + 36).toInt(), (ab * 0.15f + 58).toInt()),
                Color.argb((bgAlpha * 0.88f).roundToInt(), 14, 22, 36)
            )
            if (borderAlpha > 0) setStroke(dp(1), Color.argb(borderAlpha, ar, ag, ab))
        }
        activeSpotlightAdhkarMeta?.text = "شفافية كبسولة الأذكار: ${(clamped * 100).roundToInt()}%"
    }

    private fun applyPreviewWeatherStyle(alpha: Float, borderPx: Float, ar: Int, ag: Int, ab: Int) {
        if (!::previewWeatherCapsule.isInitialized) return
        val clamped = alpha.coerceIn(0f, 1f)
        val bPx = borderPx.coerceIn(0f, 3f)
        val wFillAlphaTop = (clamped * 242f).roundToInt().coerceIn(0, 242)
        val wFillAlphaBot = (clamped * 212f).roundToInt().coerceIn(0, 212)
        val borderAlphaInt = if (clamped <= 0.01f || bPx <= 0.05f) 0 else (clamped * 228f).roundToInt().coerceIn(0, 228)
        previewWeatherCapsule.background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
            colors = intArrayOf(
                Color.argb(wFillAlphaTop, (ar * 0.14f + 26).toInt(), (ag * 0.14f + 38).toInt(), (ab * 0.14f + 62).toInt()),
                Color.argb(wFillAlphaBot, 14, 22, 38)
            )
            if (borderAlphaInt > 0) {
                setStroke(dp(bPx.roundToInt().coerceIn(1, 3)), Color.argb(borderAlphaInt, ar, ag, ab))
            }
        }
        if (::previewWeatherDivider.isInitialized) {
            previewWeatherDivider.alpha = clamped
            previewWeatherDivider.background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(Color.argb(230, ar, ag, ab), Color.argb(120, 255, 255, 255), Color.argb(0, ar, ag, ab))
            }
        }
    }

    private fun applyPreviewAdhkarAlpha(alpha: Float, ar: Int, ag: Int, ab: Int) {
        if (!::previewAdhkarPill.isInitialized) return
        val clamped = alpha.coerceIn(0f, 1f)
        val bgAlphaInt = (clamped * 240f).roundToInt().coerceIn(0, 240)
        val borderAlphaInt = if (clamped <= 0.01f) 0 else (clamped * 220f).roundToInt().coerceIn(0, 220)
        previewAdhkarPill.background = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
            colors = intArrayOf(
                Color.argb(bgAlphaInt, (ar * 0.14f + 26).toInt(), (ag * 0.14f + 36).toInt(), (ab * 0.14f + 56).toInt()),
                Color.argb((bgAlphaInt * 0.88f).roundToInt(), 14, 22, 36)
            )
            setStroke(if (borderAlphaInt > 0) dp(1) else 0, Color.argb(borderAlphaInt, ar, ag, ab))
        }
    }
    private fun rerenderKeepFocus(focusTag: String? = null) {
        pendingRestoreTag = focusTag ?: findFocusedTag(detailContainer)
        pendingRestoreScrollY = detailScroll.scrollY
        // Remember the position of the focused control so we can fall back to it
        // when the original view tag is no longer present (avoids jumping to top).
        val fc = currentFocus
        pendingRestoreIndex = if (fc != null) {
            var idx = 0
            var found = -1
            val stack = java.util.ArrayDeque<View>()
            stack.add(detailContainer)
            // simple depth-first count of focusable views before fc
            val all = ArrayList<View>()
            collectAllFocusables(detailContainer, all)
            all.indexOf(fc)
        } else -1
        renderSectionContent(activeSectionId, resetScroll = false)
    }

    private fun collectAllFocusables(v: View, out: ArrayList<View>) {
        if (v.isFocusable && v !== detailContainer) out.add(v)
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) collectAllFocusables(v.getChildAt(i), out)
        }
    }

    private fun findFocusedTag(group: ViewGroup): String? {
        val f = currentFocus ?: return null
        var p: Any? = f
        while (p is View) {
            val t = p.tag as? String
            if (!t.isNullOrBlank()) return t
            if (p === group) break
            p = p.parent
        }
        return null
    }

    private fun renderSectionContent(secId: String, resetScroll: Boolean = true) {
        val savedScrollY = if (resetScroll) 0 else (if (pendingRestoreScrollY >= 0) pendingRestoreScrollY else detailScroll.scrollY)
        val restoreTag = if (resetScroll) null else (pendingRestoreTag ?: findFocusedTag(detailContainer))
        val focusWasInDetail = isInsideDetail(currentFocus)
        pendingRestoreTag = null
        pendingRestoreScrollY = -1

        // Guard focus WITHOUT calling clearFocus(), and temporarily disable BOTH closeHeaderBtn
        // AND previewToggleBtn (plus navRecycler) until 100ms AFTER restoring focus on the pressed row
        // so focus can NEVER escape to (×) or jump to the Live Preview button in column 3.
        reenableCloseBtnRunnable?.let { handler.removeCallbacks(it) }
        reenableCloseBtnRunnable = null
        if (::closeHeaderBtn.isInitialized) {
            closeHeaderBtn.isFocusable = false
            closeHeaderBtn.isFocusableInTouchMode = false
        }
        if (::previewToggleBtn.isInitialized) {
            previewToggleBtn.isFocusable = false
            previewToggleBtn.isFocusableInTouchMode = false
        }
        if (::navRecycler.isInitialized) {
            navRecycler.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }
        detailContainer.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        suppressFocusGuard = true
        detailContainer.removeAllViews()
        val sp = SettingsStore.prefs(this)

        when (secId) {
            "appearance" -> renderAppearanceSection(sp)
            "location" -> renderLocationSection(sp)
            "radioWorship" -> renderRadioWorshipSection(sp)
            "screensaver" -> renderScreensaverSection(sp)
            "card" -> renderCardSection(sp)
            "detailWindows" -> renderDetailWindowsSection(sp)
            "dock" -> renderDockSection(sp)
            "topbar" -> renderTopbarSection(sp)
            "infobar" -> renderInfobarSection(sp)
            "ticker" -> renderTickerSection(sp)
            "fonts" -> renderFontsSection(sp)
            "notifications" -> renderNotificationsSection(sp)
            "kids" -> renderKidsCornerSection(sp)
            "device" -> renderDeviceSection()
            "setup" -> renderSetupSection()
            "backup" -> renderBackupSection(sp)
            "copyright" -> renderCopyrightSection()
        }
        detailContainer.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS

        var target = if (!restoreTag.isNullOrBlank()) detailContainer.findViewWithTag<View>(restoreTag) else null
        if (target == null && pendingRestoreIndex >= 0) {
            val all = ArrayList<View>()
            collectAllFocusables(detailContainer, all)
            if (pendingRestoreIndex in all.indices) target = all[pendingRestoreIndex]
        }
        pendingRestoreIndex = -1
        // Restore focus synchronously right after rebuilding so zero-frame escape cannot occur.
        if (target != null && (focusWasInDetail || !restoreTag.isNullOrBlank())) {
            try { 
                target.requestFocus()
                if (target is EditText) {
                    target.setSelection(target.text?.length ?: 0)
                }
            } catch (_: Throwable) { }
        }
        detailScroll.post {
            detailScroll.scrollTo(0, savedScrollY)
            lockDetailRightFocus()
            if (target != null && target.isAttachedToWindow) {
                try { 
                    target.requestFocus()
                    if (target is EditText) {
                        target.setSelection(target.text?.length ?: 0)
                    }
                } catch (_: Throwable) { }
            } else if (focusWasInDetail || !restoreTag.isNullOrBlank()) {
                val cur = currentFocus
                if (cur == null || cur === closeHeaderBtn || cur === previewToggleBtn || cur.tag == "hdr:close" || cur.tag == "hdr:livepreview" || !isInsideDetail(cur)) {
                    firstFocusableIn(detailContainer)?.let { try { it.requestFocus() } catch (_: Throwable) { } }
                }
            }
            val reenable = Runnable {
                reenableCloseBtnRunnable = null
                if (::closeHeaderBtn.isInitialized) {
                    closeHeaderBtn.isFocusable = true
                    closeHeaderBtn.isFocusableInTouchMode = true
                }
                if (::previewToggleBtn.isInitialized) {
                    previewToggleBtn.isFocusable = true
                    previewToggleBtn.isFocusableInTouchMode = true
                }
                if (!isNavLocked && ::navRecycler.isInitialized) {
                    navRecycler.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                }
                suppressFocusGuard = false
            }
            reenableCloseBtnRunnable = reenable
            handler.postDelayed(reenable, 100L)
        }
    }

    private fun firstFocusableIn(group: ViewGroup): View? {
        for (i in 0 until group.childCount) {
            val v = group.getChildAt(i)
            if (v.visibility != View.VISIBLE) continue
            if (v is ViewGroup) {
                val found = firstFocusableIn(v)
                if (found != null) return found
            }
            if (v.isFocusable) return v
        }
        return null
    }

    private fun isInsideDetail(v: View?): Boolean {
        var p: Any? = v
        while (p is View) {
            if (p === detailContainer) return true
            p = p.parent
        }
        return false
    }

    // ---------------------------------------------------------------------------------------------
    // 1. APPEARANCE
    // ---------------------------------------------------------------------------------------------
    private fun renderAppearanceSection(sp: SharedPreferences) {
        addChoiceChips(
            "قسم المظهر",
            listOf(
                "bg" to "الخلفيات",
                "clock" to "الساعة والتاريخ",
                "perf" to "الحركات",
                "modes" to "الأوضاع"
            ),
            appearanceSubTab
        ) {
            appearanceSubTab = it
            hoveredThemeModeId = null
            lastSmartPreviewSig = ""
            updateLivePreview()
            rerenderKeepFocus("chip:قسم المظهر:$it")
        }

        // Quick access controls moved from Home Top Bar (Calm Sleep Mode, Family Profiles, Friday Kahf toggle)
        val extraRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        val activeProf = try { SettingsStore.getActiveProfile(this) } catch (_: Throwable) { null }
        val sleepRem = try { SleepModeManager.remainingMinutes() } catch (_: Throwable) { 0 }
        extraRow.addView(makeActionBtn(
            if (sleepRem > 0) "🌙 النوم الهادئ (متبقي $sleepRem د)" else "🌙 وضع النوم الهادئ",
            focusTag = "home:sleepMode"
        ) {
            showSettingsSleepModeDialog()
        })
        extraRow.addView(makeActionBtn(
            "${activeProf?.icon ?: "👤"} الملفات العائلية (${activeProf?.name ?: "الرئيسي"})",
            focusTag = "home:familyProfiles"
        ) {
            showSettingsFamilyProfilesDialog()
        })
        detailContainer.addView(extraRow)
        addToggleRow("إظهار زر «📖 سورة الكهف» تلقائياً يوم الجمعة", SettingsStore.KEY_SHOW_FRIDAY_KAHF, true)

        if (appearanceSubTab == "clock") {
            renderAppearanceClockTab(sp)
            return
        }
        if (appearanceSubTab == "perf") {
            renderAppearancePerfTab(sp)
            return
        }
        if (appearanceSubTab == "modes") {
            renderAppearanceModesTab(sp)
            return
        }

        addSectionTitle("الخلفية والخلفيات المحلية والإنترنت")
        val wpOptions = ArrayList<Pair<String, String>>(DEFAULT_WALLPAPERS)
        val customWps = parseJsonArrayPref(sp, SettingsStore.KEY_CUSTOMWALLPAPERS)
        val wpSourceMap = LinkedHashMap<String, String>()
        for (i in 0 until customWps.length()) {
            val o = customWps.optJSONObject(i) ?: continue
            val idx = DEFAULT_WALLPAPERS.size + i
            wpOptions.add(idx.toString() to o.optString("name", "خلفية مخصصة ${i + 1}"))
            val thumbU = o.optString("thumbUrl", "")
            val fullU = o.optString("url", "")
            val pickUrl = when {
                fullU.startsWith(SettingsStore.LOCAL_WP_URL_PREFIX) -> fullU
                thumbU.startsWith("http") -> thumbU
                fullU.startsWith("http") -> makeThumbUrl(fullU)
                else -> ""
            }
            if (pickUrl.isNotBlank()) wpSourceMap[idx.toString()] = pickUrl
        }
        val curWp = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERIDX, 0).toString()
        addSectionSubtitle("الخلفية الحالية (${wpOptions.size})")
        val wpGrid = newFlowRow(hGapDp = 8, vGapDp = 6)
        for ((id, name) in wpOptions) {
            val isSel = id == curWp
            val idxNum = id.toIntOrNull() ?: 0
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isFocusable = true; isFocusableInTouchMode = true; isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(5), dp(4), dp(5), dp(4))
                layoutParams = ViewGroup.LayoutParams(dp(102), ViewGroup.LayoutParams.WRAP_CONTENT)
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(if (isSel) Color.argb(180, 30, 70, 112) else Color.argb(115, 28, 39, 60))
                    setStroke(dp(if (isSel) 2 else 1), if (isSel) accentColor else Color.argb(55, 148, 163, 184))
                }
            }
            val thumb = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(92), dp(52))
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = makeWallpaperPlaceholder(idxNum)
            }
            val srcUrl = wpSourceMap[id]
            val assetPick = if (srcUrl == null) DEFAULT_WALLPAPER_THUMBS.getOrElse(idxNum) { DEFAULT_WALLPAPER_THUMBS[0] } else null
            bindWallpaperThumbFast(thumb, srcUrl, assetPick, dp(92), dp(52), idxNum)

            card.addView(thumb)
            card.addView(TextView(this).apply {
                text = name
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (isSel) accentColor else Color.rgb(226, 232, 240))
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(dp(92), ViewGroup.LayoutParams.WRAP_CONTENT)
            })
            card.tag = "chip:الخلفية الحالية:$id"
            card.setOnFocusChangeListener { _, f ->
                card.background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(if (f || isSel) Color.argb(205, 30, 70, 112) else Color.argb(115, 28, 39, 60))
                    setStroke(dp(if (f || isSel) 2 else 1), if (f || isSel) accentColor else Color.argb(55, 148, 163, 184))
                }
            }
            card.setOnClickListener {
                savePref(SettingsStore.KEY_WALLPAPERIDX, idxNum)
                rerenderKeepFocus("chip:الخلفية الحالية:$id")
            }
            wpGrid.addView(card)
        }
        detailContainer.addView(wpGrid)

        val curWpSource = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WALLPAPER_SOURCE, "all")
        addChoiceChips(
            "مصدر الخلفيات",
            listOf(
                "all" to "الكل متجدد",
                "reddit" to "خلفيات Reddit المتجددة",
                "wikimedia" to "ويكيميديا المميزة",
                "bing" to "Bing UHD",
                "wallhaven" to "Wallhaven 4K",
                "nasa" to "ناسا"
            ),
            curWpSource
        ) { srcId ->
            savePref(SettingsStore.KEY_WALLPAPER_SOURCE, srcId)
            wpFetchStatus = "✓ تم اختيار المصدر — اضغط «تجديد يدوي الآن» لاستبدال الدفعة"
            rerenderKeepFocus("chip:مصدر الخلفيات:$srcId")
        }

        val autoRefillOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_WALLPAPER_AUTOREFILL, true)
        addChoiceChips(
            "التجديد التلقائي للدفعة عند انتهائها",
            listOf("on" to "مفعّل", "off" to "متوقف"),
            if (autoRefillOn) "on" else "off"
        ) { mode ->
            val enabled = mode == "on"
            SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_WALLPAPER_AUTOREFILL to enabled), broadcast = false)
            markSessionDirty(SettingsStore.KEY_WALLPAPER_AUTOREFILL)
            if (enabled) {
                // Immediately fetch a fresh batch of 20 high-resolution wallpapers in the background.
                SettingsStore.ensureAutoRefillBatchAsync(applicationContext, force = true)
            }
            wpFetchStatus = if (enabled) "✓ التجديد التلقائي مفعّل — جارٍ جلب دفعة من 20 صورة عالية الدقة الآن" else "تم إيقاف التجديد التلقائي للدفعة"
            rerenderKeepFocus("chip:التجديد التلقائي للدفعة عند انتهائها:$mode")
        }

        val wpActions = newFlowRow(hGapDp = 6, vGapDp = 5)
        wpActions.addView(makeActionBtn("تجديد يدوي الآن (استبدال الدفعة)", focusTag = "wp:refresh_replace") {
            fetchOnlineWallpapers(replaceExisting = true)
        })
        wpActions.addView(makeActionBtn("جلب المزيد", focusTag = "wp:fetchmore") {
            fetchOnlineWallpapers(replaceExisting = false)
        })
        wpActions.addView(makeActionBtn("جلب خلفيات", focusTag = "wp:fetch") {
            fetchOnlineWallpapers(replaceExisting = true)
        })
        wpActions.addView(makeActionBtn("صورة من الجهاز", focusTag = "wp:pickimg") {
            openDeviceImagePicker()
        })
        wpActions.addView(makeActionBtn("مجلد صور من الجهاز", focusTag = "wp:pickdir") {
            openDeviceFolderPicker()
        })
        wpActions.addView(makeActionBtn("إضافة رابط", focusTag = "wp:addurl") {
            promptTwoInputs("إضافة خلفية بالرابط", "اسم الخلفية", "مثال: غروب ساحر", "رابط الصورة (https://...)", "https://") { name, url ->
                if (url.startsWith("http", ignoreCase = true)) {
                    val trimmed = url.trim()
                    val arr = parseJsonArrayPref(sp, SettingsStore.KEY_CUSTOMWALLPAPERS)
                    arr.put(JSONObject().apply {
                        put("id", "custom-${System.currentTimeMillis()}")
                        put("name", name.ifBlank { "خلفية مخصصة" })
                        put("url", trimmed)
                        put("thumbUrl", makeThumbUrl(trimmed))
                    })
                    savePref(SettingsStore.KEY_CUSTOMWALLPAPERS, arr)
                    savePref(SettingsStore.KEY_WALLPAPERIDX, DEFAULT_WALLPAPERS.size + arr.length() - 1)
                    rerenderKeepFocus("wp:addurl")
                }
            }
        })
        if (customWps.length() > 0) {
            wpActions.addView(makeActionBtn("مسح المضافة (${customWps.length()})", focusTag = "wp:clear") {
                SettingsStore.clearLocalWallpapers(this)
                clearThumbCaches()
                savePref(SettingsStore.KEY_CUSTOMWALLPAPERS, JSONArray())
                if (SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERIDX, 0) >= DEFAULT_WALLPAPERS.size) {
                    savePref(SettingsStore.KEY_WALLPAPERIDX, 0)
                }
                wpFetchStatus = "✓ تم مسح جميع الخلفيات المضافة"
                rerenderKeepFocus("wp:pickimg")
            })
        }
        detailContainer.addView(wpActions)
        val seenCountNow = SettingsStore.getSeenWallpaperUrls(this).size
        val statusSummary = if (wpFetchStatus.isNotBlank()) {
            "$wpFetchStatus • تم تتبع $seenCountNow / 500 صورة لمنع التكرار"
        } else {
            "تم تتبع $seenCountNow / 500 صورة لمنع التكرار • التجديد التلقائي: ${if (autoRefillOn) "مفعّل" else "متوقف"}"
        }
        addInfoCard("حالة الخلفيات", statusSummary)

        val rotMin = SettingsStore.getIntSafely(sp, SettingsStore.KEY_WALLPAPERROTATEMINUTES, 5).toString()
        addChoiceChips(
            "تبديل الخلفية تلقائياً",
            listOf("0" to "متوقف", "1" to "1 د", "3" to "3 د", "5" to "5 د", "10" to "10 د", "15" to "15 د", "30" to "30 د"),
            rotMin
        ) {
            val m = it.toIntOrNull() ?: 5
            SettingsStore.updatePrefs(this, mapOf(
                SettingsStore.KEY_WALLPAPERROTATEMINUTES to m,
                SettingsStore.KEY_AUTOROTATEWALLPAPERS to (m > 0)
            ), broadcast = false)
            markSessionDirty(SettingsStore.KEY_WALLPAPERROTATEMINUTES, SettingsStore.KEY_AUTOROTATEWALLPAPERS)
            updateLivePreview()
            rerenderKeepFocus("chip:تبديل الخلفية تلقائياً:$it")
        }

        val wpTransition = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WALLPAPERTRANSITION, "fade")
        addChoiceChips(
            "حركة انتقال الخلفية",
            listOf(
                "fade" to "تلاشي",
                "zoom" to "تكبير (Ken Burns)",
                "slide" to "انزلاق",
                "flash" to "توهّج ضوئي",
                "none" to "فوري"
            ),
            wpTransition
        ) { mode ->
            wpTransitionPreviewToken++
            savePref(SettingsStore.KEY_WALLPAPERTRANSITION, mode)
            rerenderKeepFocus("chip:حركة انتقال الخلفية:$mode")
        }
    }

    private fun renderAppearancePerfTab(sp: SharedPreferences) {
        addSectionTitle("المعاينة الحية داخل الإعدادات")
        addToggleRow("المعاينة الحية الفورية (العمود الثالث)", KEY_LIVE_PREVIEW_ENABLED, true) {
            lastSmartPreviewSig = ""
            updatePreviewToggleVisual()
            updateLivePreview()
        }

        addSectionTitle("حركة أيقونة الطقس والأيقونات")
        val curWeatherMotion = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
            .let { if (it in listOf("default", "static", "pulse", "float")) it else "default" }
        addChoiceChips(
            "حركة أيقونة الطقس",
            listOf(
                "default" to "افتراضي / بدون تأثير إضافي",
                "static" to "ثابت",
                "pulse" to "نبض هادئ",
                "float" to "طفو عائم"
            ),
            curWeatherMotion
        ) {
            savePref(SettingsStore.KEY_WEATHERICONMOTION, it)
        }
        addToggleRow("حركة الأيقونات في الرئيسية", SettingsStore.KEY_ICONMOTIONHOME, true)
        addToggleRow("حركة الأيقونات في البطاقة", SettingsStore.KEY_ICONMOTIONCARD, true)
        addToggleRow("حركة الأيقونات في شاشة التوقف", SettingsStore.KEY_ICONMOTIONSS, true)

        addSectionTitle("لون السمة التكيفي")
        val colorMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_THEMECOLORMODE, "adaptive")
        addChoiceChips(
            "وضع لون السمة",
            listOf("adaptive" to "تلقائي من الخلفية", "custom" to "لون مخصص"),
            colorMode
        ) {
            savePref(SettingsStore.KEY_THEMECOLORMODE, it)
            rerenderKeepFocus("chip:وضع لون السمة:$it")
        }
        addFloatSliderRow("درجة سحب اللون التكيفي", SettingsStore.KEY_COLORPULLDEGREE, 1.0f, 0.0f, 2.0f)
        if (colorMode == "custom") {
            val hex = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CUSTOMCOLORHEX, "#38bdf8")
            addChoiceChips("اختيار اللون المخصص", ACCENT_SWATCHES, hex) {
                savePref(SettingsStore.KEY_CUSTOMCOLORHEX, it)
                rerenderKeepFocus("chip:اختيار اللون المخصص:$it")
            }
            detailContainer.addView(makeRowAction("إدخال كود لون HEX مخصص", hex, focusTag = "hex:accent") {
                promptOneInput("كود اللون (#RRGGBB)", "مثال: #38bdf8", hex) { v ->
                    if (Regex("^#[0-9a-fA-F]{6}$").matches(v.trim())) {
                        savePref(SettingsStore.KEY_CUSTOMCOLORHEX, v.trim())
                        rerenderKeepFocus("hex:accent")
                    }
                }
            })
        }

        addSectionTitle("الإضاءة والأذكار وخلفية الصفحات")
        addIntSliderRow("خفت إضاءة الشاشة (Screen Dim)", SettingsStore.KEY_SCREENDIM, SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENDIM, 0), 0, 70)
        addFloatSliderRow("شفافية كبسولة الأذكار", SettingsStore.KEY_ADHKARALPHA, 0.78f, 0.0f, 1.0f)

        val pageBgTheme = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGTHEME, "adaptive")
        addChoiceChips(
            "سمة خلفية الشاشات الفرعية (القرآن، الحديث، التفاصيل)",
            listOf("adaptive" to "تلقائي متكيف", "dark" to "داكن ثابت", "custom" to "لون مخصص"),
            pageBgTheme
        ) {
            savePref(SettingsStore.KEY_PAGEBGTHEME, it)
            rerenderKeepFocus("chip:سمة خلفية الشاشات الفرعية (القرآن، الحديث، التفاصيل):$it")
        }
        if (pageBgTheme == "custom") {
            val bgHex = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PAGEBGCUSTOMHEX, "#0e1524")
            addChoiceChips("درجة خلفية الصفحات المخصصة", PAGE_BG_PRESETS, bgHex) {
                savePref(SettingsStore.KEY_PAGEBGCUSTOMHEX, it)
                rerenderKeepFocus("chip:درجة خلفية الصفحات المخصصة:$it")
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 2. LOCATION
    // ---------------------------------------------------------------------------------------------
    private fun renderAppearanceClockTab(sp: SharedPreferences) {
        addSectionTitle("ساعة وتاريخ الشاشة الرئيسية")
        val rawClockStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKSTYLE, "classic")
        val normClockStyle = when (rawClockStyle) {
            "accent", "amiri-royal", "kufi-arch", "gradient" -> "classic"
            else -> rawClockStyle
        }
        addChoiceChips(
            "نمط ساعة الرئيسية",
            listOf(
                "classic" to "كلاسيكية أنيقة",
                "ruqaa" to "خط الرقعة المزخرف",
                "kufi" to "كوفي ريم الحديث",
                "amiri" to "أميري نسخي فاخر",
                "diwani" to "رقّاص / ديواني حر",
                "arabic-thin" to "عربي رفيع أنيق",
                "digital-bold" to "رقمي عريض عصري",
                "classic-balanced" to "كلاسيكي متوازن"
            ),
            normClockStyle
        ) {
            savePref(SettingsStore.KEY_CLOCKSTYLE, it)
        }
        addToggleRow("تلوين الساعة باللون التكيفي للخلفية", SettingsStore.KEY_CLOCKADAPTIVECOLOR, rawClockStyle == "accent")
        addChoiceChips(
            "أرقام الساعة",
            listOf("en" to "12:34 إنجليزية", "ar" to "١٢:٣٤ عربية"),
            if (SettingsStore.isEasternNumerals(sp)) "ar" else "en"
        ) {
            savePref(SettingsStore.KEY_CLOCKNUMERALS, it)
        }
        addChoiceChips(
            "تنسيق التاريخ في الرئيسية",
            listOf("both" to "هجري + ميلادي", "hijri" to "هجري فقط", "gregorian" to "ميلادي فقط"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_DATEFORMAT, "both")
        ) {
            savePref(SettingsStore.KEY_DATEFORMAT, it)
        }
        addToggleRow("نظام 24 ساعة", SettingsStore.KEY_USE24HOURCLOCK, false)
        addToggleRow("نبض الساعة عند تغيّر كل دقيقة", SettingsStore.KEY_CLOCKMINUTEPULSE, true)
        addToggleRow("إظهار التحية الذكية فوق الساعة", SettingsStore.KEY_SHOW_SMART_GREETING, true)

        addSectionTitle("اتجاه تدرج لون الساعة")
        addChoiceChips(
            "اتجاه التدرج",
            listOf(
                "to-left" to "من اليمين لليسار",
                "to-right" to "من اليسار لليمين",
                "to-top" to "من الأسفل للأعلى",
                "to-bottom" to "من الأعلى للأسفل"
            ),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKGRADIENTDIRECTION, "to-bottom")
        ) {
            savePref(SettingsStore.KEY_CLOCKGRADIENTDIRECTION, it)
        }
    }

    private fun renderLocationSection(sp: SharedPreferences) {
        val loc = readLocationJson()
        val curCountryName = loc.optString("countryName", "فلسطين").ifBlank { "فلسطين" }
        val curCityName = loc.optString("cityName", "أريحا").ifBlank { "أريحا" }

        addInfoCard(
            "الموقع النشط حالياً",
            "$curCityName — $curCountryName\n" +
                "الإحداثيات: ${String.format(Locale.US, "%.3f, %.3f", loc.optDouble("lat", 31.8667), loc.optDouble("lon", 35.45))}  •  المنطقة: ${loc.optString("timeZone", "Asia/Hebron")}"
        )

        val gpsRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        gpsRow.addView(makeActionBtn("📡 تحديد الموقع تلقائياً (GPS)", focusTag = "loc:gps") { detectDeviceLocation() })
        gpsRow.addView(makeActionBtn("🌐 بحث عالمي أونلاين", focusTag = "loc:online") {
            if (citySearchQuery.isBlank()) {
                promptOneInput("بحث مدينة عبر الإنترنت", "اكتب اسم المدينة (عربي/إنجليزي)", "") { q ->
                    if (q.isNotBlank()) { citySearchQuery = q; searchCityOnline(q) }
                }
            } else searchCityOnline(citySearchQuery)
        })
        gpsRow.addView(makeActionBtn("📍 إدخال إحداثيات يدوياً", focusTag = "loc:manual") {
            promptTwoInputs("تعيين إحداثيات مخصصة", "اسم المدينة", loc.optString("cityName", "مدينتي"), "خط العرض,خط الطول (مثال: 31.86,35.45)", "31.8667,35.4500") { name, coords ->
                val pts = coords.split(",", " ").mapNotNull { it.trim().toDoubleOrNull() }
                if (pts.size >= 2) {
                    applyCustomCoordinates(name.ifBlank { "موقع مخصص" }, pts[0], pts[1])
                }
            }
        })
        detailContainer.addView(gpsRow)
        if (locSearchStatus.isNotBlank()) addInfoCard("نتائج البحث والموقع", locSearchStatus)

        if (countriesCache == null) {
            countriesCache = try { JSONObject(readAssetText("data/cities/countries.json")).optJSONArray("countries") } catch (_: Throwable) { JSONArray() }
        }
        if (citiesCache == null) {
            preloadCatalogsAsync()
        }

        // Sleek Glass Buttons for Country and City Selection
        val selCountryBtn = makeActionBtn("🌐 اختر الدولة: $curCountryName", focusTag = "loc:country_btn") {
            showCountrySelectorDialog()
        }
        val selCityBtn = makeActionBtn("🏙️ اختر المدينة: $curCityName", focusTag = "loc:city_btn") {
            showCitySelectorDialog()
        }

        val selectorRow = newFlowRow(hGapDp = 8, vGapDp = 6)
        selectorRow.addView(selCountryBtn)
        selectorRow.addView(selCityBtn)
        detailContainer.addView(selectorRow)

        if (onlineCities.isNotEmpty()) {
            addSectionTitle("نتائج البحث أونلاين")
            for (o in onlineCities) {
                val cid = o.optString("cityId")
                val name = o.optString("cityName")
                val cc = o.optString("countryCode")
                detailContainer.addView(makeRowAction("🌐 $name (${o.optString("countryName", cc)})", "اختيار") {
                    val prevCc = readLocationJson().optString("countryCode", "PS")
                    SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_CITYID to cid, SettingsStore.KEY_LOCATION to o), broadcast = false)
                    markSessionDirty(SettingsStore.KEY_CITYID, SettingsStore.KEY_LOCATION)
                    if (cc.isNotBlank() && !prevCc.equals(cc, ignoreCase = true)) {
                        SettingsStore.syncLocalCurrenciesForCountry(this, cc, seedCommoditiesIfReset = false, broadcast = false)
                        markSessionDirty(SettingsStore.KEY_FOREXITEMS)
                    }
                    AthanScheduler.scheduleAll(this)
                    updateLivePreview()
                    rerenderKeepFocus("loc:gps")
                })
            }
        }
    }

    private fun showCountrySelectorDialog() {
        val (dialog, card) = buildGlassDialogShell("اختر الدولة")
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)

        val searchEt = EditText(this).apply {
            hint = "ابحث عن الدولة..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.argb(145, 203, 213, 225))
            textSize = 14f
            isSingleLine = true
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.argb(105, 12, 18, 32))
                setStroke(dp(1), Color.argb(125, ar, ag, ab))
            }
        }
        card.addView(searchEt, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        sv.addView(listLayout)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280).coerceAtMost((resources.displayMetrics.heightPixels * 0.48f).toInt())))

        val countries = countriesCache ?: JSONArray()
        fun populateList(query: String) {
            listLayout.removeAllViews()
            for (i in 0 until countries.length()) {
                val o = countries.optJSONObject(i) ?: continue
                val code = o.optString("code")
                val name = o.optString("name")
                if (query.isNotBlank() && !name.contains(query, true) && !code.contains(query, true)) continue
                val isCur = code.equals(selectedCountryCode, true)
                val row = TextView(this).apply {
                    text = "$name ($code)${if (isCur) "  ✓" else ""}"
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    fun applyStyle(f: Boolean) {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(if (f) Color.argb(185, ar, ag, ab) else if (isCur) Color.argb(85, ar, ag, ab) else Color.argb(45, 255, 255, 255))
                            setStroke(dp(1), if (f) Color.WHITE else if (isCur) accentColor else Color.argb(38, 255, 255, 255))
                        }
                        setTextColor(Color.WHITE)
                    }
                    applyStyle(false)
                    setOnFocusChangeListener { _, f -> applyStyle(f) }
                    setOnClickListener {
                        selectedCountryCode = code
                        onlineCities = emptyList()
                        dialog.dismiss()
                        val cities = citiesCache ?: JSONArray()
                        for (j in 0 until cities.length()) {
                            val c = cities.optJSONObject(j) ?: continue
                            if (c.optString("countryCode").equals(code, true)) {
                                val cid = c.optString("cityId")
                                val cname = c.optString("name")
                                val cMeta = o
                                val obj = JSONObject().apply {
                                    put("cityId", cid)
                                    put("cityName", cname)
                                    put("countryCode", code)
                                    put("countryName", name)
                                    put("lat", c.optDouble("lat", 31.8667))
                                    put("lon", c.optDouble("lon", 35.45))
                                    put("timeZone", c.optString("timezone", c.optString("timeZone", "Asia/Hebron")))
                                    put("method", cMeta.optInt("method", 4))
                                    put("gl", cMeta.optString("gl", code))
                                    put("ceid", cMeta.optString("ceid", "$code:ar"))
                                    put("source", "catalog")
                                }
                                SettingsStore.updatePrefs(this@SettingsActivity, mapOf(SettingsStore.KEY_CITYID to cid, SettingsStore.KEY_LOCATION to obj), broadcast = false)
                                markSessionDirty(SettingsStore.KEY_CITYID, SettingsStore.KEY_LOCATION)
                                SettingsStore.syncLocalCurrenciesForCountry(this@SettingsActivity, code, seedCommoditiesIfReset = false, broadcast = false)
                                markSessionDirty(SettingsStore.KEY_FOREXITEMS)
                                AthanScheduler.scheduleAll(this@SettingsActivity)
                                break
                            }
                        }
                        updateLivePreview()
                        rerenderKeepFocus("loc:country_btn")
                    }
                }
                listLayout.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
            }
        }
        populateList("")

        searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                populateList(s?.toString()?.trim() ?: "")
            }
        })

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        val cancelBtn = TextView(this).apply { text = "إغلاق"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(cancelBtn, primary = false)
        btnRow.addView(cancelBtn)
        card.addView(btnRow)
        dialog.show()
        listLayout.getChildAt(0)?.post { listLayout.getChildAt(0)?.requestFocus() }
    }

    private fun showCitySelectorDialog() {
        val (dialog, card) = buildGlassDialogShell("اختر المدينة")
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        val sp = SettingsStore.prefs(this)
        val curCityId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CITYID, "")

        val searchEt = EditText(this).apply {
            hint = "ابحث عن المدينة..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.argb(145, 203, 213, 225))
            textSize = 14f
            isSingleLine = true
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.argb(105, 12, 18, 32))
                setStroke(dp(1), Color.argb(125, ar, ag, ab))
            }
        }
        card.addView(searchEt, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        sv.addView(listLayout)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280).coerceAtMost((resources.displayMetrics.heightPixels * 0.48f).toInt())))

        val cities = citiesCache ?: JSONArray()
        val countries = countriesCache ?: JSONArray()
        val countryMetaMap = HashMap<String, JSONObject>()
        val countryNameMap = HashMap<String, String>()
        for (i in 0 until countries.length()) {
            val o = countries.optJSONObject(i) ?: continue
            val code = o.optString("code")
            countryMetaMap[code] = o
            countryNameMap[code] = o.optString("name", code)
        }

        fun populateCities(query: String) {
            listLayout.removeAllViews()
            var addedCount = 0
            for (i in 0 until cities.length()) {
                if (addedCount >= 100) break
                val c = cities.optJSONObject(i) ?: continue
                val cc = c.optString("countryCode")
                val name = c.optString("name")
                val nameEn = c.optString("nameEn")
                val cid = c.optString("cityId")
                val match = if (query.isNotBlank()) {
                    name.contains(query, true) || nameEn.contains(query, true)
                } else {
                    cc.equals(selectedCountryCode, true)
                }
                if (!match) continue
                addedCount++
                val isCur = cid == curCityId
                val cName = countryNameMap[cc] ?: cc
                val row = TextView(this).apply {
                    text = "$name ($cName)${if (isCur) "  ✓ محددة" else ""}"
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    fun applyStyle(f: Boolean) {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(if (f) Color.argb(185, ar, ag, ab) else if (isCur) Color.argb(85, ar, ag, ab) else Color.argb(45, 255, 255, 255))
                            setStroke(dp(1), if (f) Color.WHITE else if (isCur) accentColor else Color.argb(38, 255, 255, 255))
                        }
                        setTextColor(Color.WHITE)
                    }
                    applyStyle(false)
                    setOnFocusChangeListener { _, f -> applyStyle(f) }
                    setOnClickListener {
                        val prevCc = readLocationJson().optString("countryCode", "PS")
                        val cMeta = countryMetaMap[cc]
                        val obj = JSONObject().apply {
                            put("cityId", cid)
                            put("cityName", name)
                            put("countryCode", cc)
                            put("countryName", cName)
                            put("lat", c.optDouble("lat", 31.8667))
                            put("lon", c.optDouble("lon", 35.45))
                            put("timeZone", c.optString("timezone", c.optString("timeZone", cMeta?.optString("timeZone", "Asia/Hebron") ?: "Asia/Hebron")))
                            put("method", cMeta?.optInt("method", 4) ?: 4)
                            put("gl", cMeta?.optString("gl", cc) ?: cc)
                            put("ceid", cMeta?.optString("ceid", "$cc:ar") ?: "$cc:ar")
                            put("source", "catalog")
                        }
                        SettingsStore.updatePrefs(this@SettingsActivity, mapOf(SettingsStore.KEY_CITYID to cid, SettingsStore.KEY_LOCATION to obj), broadcast = false)
                        markSessionDirty(SettingsStore.KEY_CITYID, SettingsStore.KEY_LOCATION)
                        if (!prevCc.equals(cc, ignoreCase = true)) {
                            selectedCountryCode = cc
                            SettingsStore.syncLocalCurrenciesForCountry(this@SettingsActivity, cc, seedCommoditiesIfReset = false, broadcast = false)
                            markSessionDirty(SettingsStore.KEY_FOREXITEMS)
                        }
                        AthanScheduler.scheduleAll(this@SettingsActivity)
                        updateLivePreview()
                        dialog.dismiss()
                        rerenderKeepFocus("loc:city_btn")
                    }
                }
                listLayout.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
            }
        }
        populateCities("")

        searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                populateCities(s?.toString()?.trim() ?: "")
            }
        })

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        val cancelBtn = TextView(this).apply { text = "إغلاق"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(cancelBtn, primary = false)
        btnRow.addView(cancelBtn)
        card.addView(btnRow)
        dialog.show()
        listLayout.getChildAt(0)?.post { listLayout.getChildAt(0)?.requestFocus() }
    }

    // ---------------------------------------------------------------------------------------------
    // 3. RADIO & WORSHIP
    // ---------------------------------------------------------------------------------------------
    private fun renderRadioWorshipSection(sp: SharedPreferences) {
        addChoiceChips(
            "القسم الفرعي",
            listOf("radio" to "📻 الإذاعات المباشرة", "adhan" to "🕌 الأذان ومواقيت الصلاة"),
            radioSubTab
        ) {
            radioSubTab = it
            radioShownLimit = 24
            rerenderKeepFocus("chip:القسم الفرعي:$it")
        }

        if (radioSubTab == "radio") {
            val isRadioPlaying = RadioService.isPlaying
            val row = newFlowRow(hGapDp = 6, vGapDp = 5)
            row.addView(makeActionBtn(if (isRadioPlaying) "⏹ إيقاف الإذاعة" else "▶ تشغيل الإذاعة الآن", focusTag = "rad:play") {
                val intent = Intent(this, RadioService::class.java).apply { action = if (RadioService.isPlaying) "STOP" else "PLAY" }
                if (!RadioService.isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
                handler.postDelayed({ if (!isFinishing) rerenderKeepFocus("rad:play") }, 250L)
            })
            row.addView(makeActionBtn("➕ إضافة محطة مخصصة", focusTag = "rad:addcustom") {
                promptTwoInputs("محطة إذاعية مخصصة", "اسم المحطة", "إذاعتي", "رابط البث (https://...)", "https://") { name, url ->
                    if (url.startsWith("http", ignoreCase = true)) {
                        val arr = parseJsonArrayPref(sp, SettingsStore.KEY_CUSTOMRADIOSTATIONS)
                        val newId = "custom-radio-${System.currentTimeMillis()}"
                        arr.put(JSONObject().apply {
                            put("id", newId)
                            put("name", name.ifBlank { "محطة مخصصة" })
                            put("streamUrl", url.trim())
                        })
                        savePref(SettingsStore.KEY_CUSTOMRADIOSTATIONS, arr)
                        savePref(SettingsStore.KEY_RADIOSTATIONID, newId)
                        rerenderKeepFocus("rad:addcustom")
                    }
                }
            })
            detailContainer.addView(row)

            val rawVol = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_RADIOVOLUME, 0.8f)
            val volNorm = if (rawVol > 1.0f) (rawVol / 100f).coerceIn(0f, 1f) else rawVol.coerceIn(0f, 1f)
            addFloatSliderRow("مستوى صوت الإذاعة", SettingsStore.KEY_RADIOVOLUME, volNorm, 0.05f, 1.0f)

            addChoiceChips(
                "نطاق تشغيل الإذاعة",
                listOf("both" to "الرئيسية + التوقف", "screensaver" to "شاشة التوقف فقط", "main" to "الرئيسية فقط", "off" to "إيقاف"),
                SettingsStore.getStringSafely(sp, SettingsStore.KEY_RADIOPLAYBACKSCOPE, "both")
            ) { savePref(SettingsStore.KEY_RADIOPLAYBACKSCOPE, it); rerenderKeepFocus("chip:نطاق تشغيل الإذاعة:$it") }

            addChoiceChips(
                "تصنيف الإذاعات (1,286+ محطة)",
                listOf("general" to "الرئيسية", "local" to "المحلية", "reciters" to "القراء", "favorites" to "★ المفضلة", "custom" to "المخصصة", "all" to "الكل"),
                radioTab
            ) {
                radioTab = it
                radioShownLimit = 24
                savePref(SettingsStore.KEY_RADIOCATALOGTAB, it)
                rerenderKeepFocus("chip:تصنيف الإذاعات (1,286+ محطة):$it")
            }

            val searchBox = EditText(this).apply {
                tag = "rad:search"
                hint = "ابحث عن قارئ أو إذاعة..."
                setText(radioSearchQuery)
                setHintTextColor(Color.rgb(138, 152, 176))
                setTextColor(Color.WHITE)
                textSize = 14f
                isSingleLine = true
                isSoundEffectsEnabled = false
                setPadding(dp(12), dp(5), dp(12), dp(5))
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
                        if (q != radioSearchQuery) {
                            radioSearchQuery = q
                            radioShownLimit = 24
                            rerenderKeepFocus("rad:search")
                        }
                    }
                })
            }
            detailContainer.addView(searchBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })

            val curStation = SettingsStore.getStringSafely(sp, SettingsStore.KEY_RADIOSTATIONID, "quran-cairo")
            val favSet = parseStringSet(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FAVORITERADIOIDS, "[]"))
            val customStations = parseJsonArrayPref(sp, SettingsStore.KEY_CUSTOMRADIOSTATIONS)
            val mainStations = radioMainCache?.optJSONArray("RADIO_STATIONS") ?: JSONArray()
            val fullStations = radioAllCache ?: JSONArray()

            val pool = ArrayList<JSONObject>()
            if (radioTab == "custom") {
                for (i in 0 until customStations.length()) customStations.optJSONObject(i)?.let { pool.add(it) }
            } else if (radioTab == "general" && radioSearchQuery.isBlank()) {
                for (i in 0 until mainStations.length()) mainStations.optJSONObject(i)?.let { pool.add(it) }
            } else {
                val locCc = readLocationJson().optString("countryCode", "PS").lowercase(Locale.US)
                for (i in 0 until customStations.length()) customStations.optJSONObject(i)?.let { pool.add(it) }
                for (i in 0 until mainStations.length()) mainStations.optJSONObject(i)?.let { pool.add(it) }
                for (i in 0 until fullStations.length()) {
                    val o = fullStations.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val cat = o.optString("category", "").lowercase(Locale.US)
                    val cc = o.optString("countryCode", "").lowercase(Locale.US)
                    val keep = when (radioTab) {
                        "favorites" -> favSet.contains(id)
                        "local" -> cc == locCc || cat == "local"
                        "reciters" -> cat == "reciter" || cat == "reciters" || cat == "quran"
                        else -> true
                    }
                    if (keep) pool.add(o)
                }
            }

            val dedup = LinkedHashSet<String>()
            val matchingStations = ArrayList<JSONObject>()
            for (st in pool) {
                val id = st.optString("id")
                if (id.isBlank() || !dedup.add(id)) continue
                val name = st.optString("name", id)
                if (radioSearchQuery.isNotBlank() && !name.contains(radioSearchQuery, true)) continue
                matchingStations.add(st)
            }
            var count = 0
            for (st in matchingStations) {
                if (count >= radioShownLimit) break
                val id = st.optString("id")
                val name = st.optString("name", id)
                val isCur = id == curStation
                val isFav = favSet.contains(id)
                val rowItem = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(3) }
                }
                rowItem.addView(makeRowAction(name, if (isCur) "🔊 قيد الاختيار" else "تشغيل", focusTag = "rst:$id") {
                    savePref(SettingsStore.KEY_RADIOSTATIONID, id)
                    val i = Intent(this, RadioService::class.java).apply { action = "PLAY"; putExtra("stationId", id) }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i) else startService(i)
                    rerenderKeepFocus("rst:$id")
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
                rowItem.addView(makeActionBtn(if (isFav) "★" else "☆", focusTag = "rfav:$id") {
                    val nextFav = LinkedHashSet(favSet)
                    if (nextFav.contains(id)) nextFav.remove(id) else nextFav.add(id)
                    val arr = JSONArray(); nextFav.forEach { arr.put(it) }
                    savePref(SettingsStore.KEY_FAVORITERADIOIDS, arr)
                    rerenderKeepFocus("rfav:$id")
                })
                if (id.startsWith("custom-radio-")) {
                    rowItem.addView(makeActionBtn("🗑️", focusTag = "rdel:$id") {
                        val nextCustom = JSONArray()
                        for (j in 0 until customStations.length()) {
                            val o = customStations.optJSONObject(j) ?: continue
                            if (o.optString("id") != id) nextCustom.put(o)
                        }
                        savePref(SettingsStore.KEY_CUSTOMRADIOSTATIONS, nextCustom)
                        rerenderKeepFocus("rad:addcustom")
                    })
                }
                detailContainer.addView(rowItem)
                count++
            }
            if (matchingStations.isEmpty()) {
                addInfoCard("الإذاعات", "لا توجد محطات مطابقة للبحث/التصنيف الحالي")
            } else if (matchingStations.size > radioShownLimit) {
                detailContainer.addView(makeRowAction(
                    "عرض المزيد (المتبقي ${matchingStations.size - radioShownLimit} من ${matchingStations.size} محطة)",
                    "عرض",
                    focusTag = "rst:more"
                ) {
                    radioShownLimit += 24
                    rerenderKeepFocus("rst:more")
                })
            }
            return
        }

        // Adhan & Prayer Tab (short sections first, long controls/lists at the bottom)
        val adhanRoot = adhansCache ?: try { JSONObject(readAssetText("data/adhan/adhans.json")).also { adhansCache = it } } catch (_: Throwable) { null }
        val famous = adhanRoot?.optJSONArray("famous") ?: JSONArray()
        val fajrArr = adhanRoot?.optJSONArray("fajr") ?: JSONArray()
        val curAdhanId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDADHANID, "adhan-makkah-haram")
        var curMuadhdhinName = "الحرم المكي"
        for (i in 0 until famous.length()) {
            val o = famous.optJSONObject(i) ?: continue
            if (o.optString("id") == curAdhanId) {
                curMuadhdhinName = o.optString("name", "الحرم المكي")
                break
            }
        }
        val curFajrId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDFAJRADHANID, "fajr-same")
        var curFajrName = "نفس صوت المؤذن"
        for (i in 0 until fajrArr.length()) {
            val o = fajrArr.optJSONObject(i) ?: continue
            if (o.optString("id") == curFajrId) {
                curFajrName = o.optString("name", "نفس صوت المؤذن")
                break
            }
        }
        val methodsArr = adhanRoot?.optJSONArray("prayerCalculationMethods") ?: JSONArray()
        val methodPairs = if (methodsArr.length() > 0) {
            (0 until methodsArr.length()).mapNotNull { i -> methodsArr.optJSONObject(i)?.let { it.optString("id") to it.optString("label") } }
        } else {
            listOf("auto" to "تلقائي حسب البلد", "4" to "أم القرى", "3" to "رابطة العالم الإسلامي", "5" to "الهيئة المصرية")
        }
        val curMethodId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYERMETHOD, "auto")
        val curMethodLabel = methodPairs.firstOrNull { it.first == curMethodId }?.second ?: "تلقائي حسب البلد"

        // 1) صوت المؤذن وطريقة الحساب
        addSectionTitle("صوت المؤذن وطريقة الحساب")
        val selectRow = newFlowRow(hGapDp = 8, vGapDp = 6)
        selectRow.addView(makeActionBtn("🕌 اختر صوت المؤذن: $curMuadhdhinName", focusTag = "adh:muadhdhin_btn") {
            showMuadhdhinSelectorDialog()
        })
        selectRow.addView(makeActionBtn("🌅 اختر مؤذن الفجر: $curFajrName", focusTag = "adh:fajr_btn") {
            showFajrMuadhdhinSelectorDialog()
        })
        selectRow.addView(makeActionBtn("🧮 اختر طريقة الحساب: $curMethodLabel", focusTag = "adh:method_btn") {
            showCalculationMethodDialog()
        })
        detailContainer.addView(selectRow)

        // 2) تصميم الإشعار العائم للأذان (4 أشكال)
        addSectionTitle("تصميم الإشعار العائم للأذان (4 أشكال)")
        val curAdhanOverlayStyle = OverlayDesignBuilder.getSelectedAdhanStyle(this)
        addChoiceChips(
            "تصميم الإشعار العائم للأذان (4 أشكال)",
            OverlayDesignBuilder.ADHAN_STYLES,
            curAdhanOverlayStyle
        ) {
            savePref(SettingsStore.KEY_ADHANOVERLAYSTYLE, it)
        }
        val overlayPreviewRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        overlayPreviewRow.addView(makeActionBtn("🔔 تجربة الإشعار العائم للأذان", focusTag = "adh:preview") {
            showLiveOverlayPreview(isReminder = false)
        })
        detailContainer.addView(overlayPreviewRow)

        // 3) التنبيه قبل الصلاة والاختبار والسجل
        addSectionTitle("التنبيه قبل الصلاة والاختبار والسجل")
        addToggleRow("تنبيه قبل دخول وقت الصلاة", SettingsStore.KEY_ADHANREMINDERENABLED, true)
        addChoiceChips(
            "التنبيه قبل الصلاة بـ",
            listOf("5" to "5 د", "10" to "10 د", "15" to "15 د", "20" to "20 د", "30" to "30 د"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_ADHANREMINDERMINUTES, 10).toString()
        ) { savePref(SettingsStore.KEY_ADHANREMINDERMINUTES, it.toIntOrNull() ?: 10); AthanScheduler.scheduleAll(this) }
        addToggleRow("صوت تنبيه ما قبل الأذان", SettingsStore.KEY_ADHANREMINDERSOUND, false)

        val testRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        testRow.addView(makeActionBtn("🔊 اختبار الأذان الكامل", focusTag = "adh:test") {
            val city = readLocationJson().optString("cityName", "أريحا")
            val selectedId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDADHANID, "adhan-makkah-haram")
            startAdhanAudioPreview(selectedId, shortMode = false, isTest = true)
            val svc = Intent(this, AthanService::class.java).apply {
                action = AthanService.ACTION_START
                putExtra(AthanService.EXTRA_PRAYER, "dhuhr")
                putExtra(AthanService.EXTRA_TIME, "تجربة الأذان")
                putExtra(AthanService.EXTRA_CITY, city)
                putExtra(AthanService.EXTRA_SHORT, false)
                putExtra(AthanService.EXTRA_TEST, true)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
            } catch (_: Throwable) { }
            try {
                startActivity(Intent(this, AthanActivity::class.java).apply {
                    putExtra(AthanService.EXTRA_PRAYER, "dhuhr")
                    putExtra(AthanService.EXTRA_TIME, "تجربة الأذان")
                    putExtra(AthanService.EXTRA_CITY, city)
                    putExtra(AthanService.EXTRA_TEST, true)
                    putExtra("accentColor", accentColor)
                })
            } catch (_: Throwable) { }
        })
        testRow.addView(makeActionBtn("⏹ إيقاف الأذان", focusTag = "adh:stop") {
            try { startService(Intent(this, AthanService::class.java).setAction(AthanService.ACTION_STOP)) } catch (_: Throwable) { }
            try { startService(Intent(this, AdhanAudioService::class.java).setAction("STOP")) } catch (_: Throwable) { }
        })
        testRow.addView(makeActionBtn("↻ جدولة المواعيد", focusTag = "adh:resched") {
            AthanScheduler.scheduleAll(this)
            Toast.makeText(this, "تم تحديث جدول الأذان", Toast.LENGTH_SHORT).show()
        })
        detailContainer.addView(testRow)

        val histArr = parseJsonArrayPref(sp, SettingsStore.KEY_ADHANHISTORYLOG)
        if (histArr.length() > 0) {
            val sb = StringBuilder()
            for (i in 0 until minOf(histArr.length(), 5)) {
                val h = histArr.optJSONObject(i) ?: continue
                sb.append("• ").append(h.optString("prayer", "")).append(" — ").append(h.optString("time", "")).append("\n")
            }
            addInfoCard("سجل الأذان الأخير", sb.toString().trim())
            detailContainer.addView(makeRowAction("مسح سجل الأذان", "مسح", focusTag = "adh:clearlog") {
                savePref(SettingsStore.KEY_ADHANHISTORYLOG, JSONArray())
                rerenderKeepFocus("adh:test")
            })
        }

        // 4) إعدادات الأذان العامة (نُقلت للأسفل)
        addSectionTitle("إعدادات الأذان العامة")
        addToggleRow("تفعيل تنبيه الأذان", SettingsStore.KEY_ADHANENABLED, true)
        addChoiceChips(
            "تشغيل الأذان في الخلفية",
            listOf(
                "always" to "تشغيل دائماً (حتى خارج اللانشر)",
                "launcher_only" to "داخل اللانشر فقط (وإيقافه عند الخروج)"
            ),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHAN_BACKGROUND_MODE, "launcher_only")
        ) {
            savePref(SettingsStore.KEY_ADHAN_BACKGROUND_MODE, it)
            if (it == "launcher_only") {
                com.wael.tvlauncher.athan.AdhanAudioService.stop(this)
                try { stopService(Intent(this, com.wael.tvlauncher.athan.AthanService::class.java)) } catch (_: Throwable) { }
            }
            rerenderKeepFocus("chip:تشغيل الأذان في الخلفية:$it")
        }
        addChoiceChips(
            "نطاق تشغيل الأذان",
            listOf("both" to "الرئيسية + التوقف", "screensaver" to "شاشة التوقف", "main" to "الرئيسية فقط", "off" to "إيقاف"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHANSCOPE, "both")
        ) { savePref(SettingsStore.KEY_ADHANSCOPE, it); rerenderKeepFocus("chip:نطاق تشغيل الأذان:$it") }

        val curAutoPlay = SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHANAUTOPLAY, "auto")
        addChoiceChips(
            "التشغيل التلقائي عند دخول الوقت",
            listOf("auto" to "تلقائي مع الصوت", "manual" to "تنبيه بصري فقط"),
            if (curAutoPlay == "false" || curAutoPlay == "manual") "manual" else "auto"
        ) { savePref(SettingsStore.KEY_ADHANAUTOPLAY, it); rerenderKeepFocus("chip:التشغيل التلقائي عند دخول الوقت:$it") }

        addChoiceChips(
            "نمط مدة الأذان",
            listOf("full" to "أذان كامل", "snippet" to "مقطع مختصر"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_ADHANPLAYMODE, "full")
        ) { savePref(SettingsStore.KEY_ADHANPLAYMODE, it); rerenderKeepFocus("chip:نمط مدة الأذان:$it") }

        addChoiceChips(
            "مدة المقطع المختصر",
            listOf("15" to "15 ثانية", "25" to "25 ثانية", "40" to "40 ثانية"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_ADHANSNIPPETSECONDS, 25).toString()
        ) { savePref(SettingsStore.KEY_ADHANSNIPPETSECONDS, it.toIntOrNull() ?: 25) }

        val aVolRaw = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHANVOLUME, 0.85f)
        val aVolNorm = if (aVolRaw > 1.0f) (aVolRaw / 100f).coerceIn(0.1f, 1.0f) else aVolRaw.coerceIn(0.1f, 1.0f)
        addFloatSliderRow("مستوى صوت الأذان", SettingsStore.KEY_ADHANVOLUME, aVolNorm, 0.1f, 1.0f)
        addFloatSliderRow("خفض الإذاعة أثناء الأذان (Ducking)", SettingsStore.KEY_ADHANDUCKLEVEL, SettingsStore.getFloatSafely(sp, SettingsStore.KEY_ADHANDUCKLEVEL, 0.1f).coerceIn(0f, 0.5f), 0.0f, 0.5f)
        addToggleRow("تشغيل الدعاء بعد الأذان", SettingsStore.KEY_ADHANDUAENABLED, false)

        // 5) نمط كل صلاة وفروقات الدقائق (في أسفل الصفحة)
        addSectionTitle("نمط كل صلاة وفروقات الدقائق")
        val pModesObj = parseJsonObjectPref(sp, SettingsStore.KEY_ADHANPRAYERMODES)
        val pBoolObj = parseJsonObjectPref(sp, SettingsStore.KEY_ADHANPRAYERS)
        val modeLabels = listOf("full" to "كامل", "snippet" to "مختصر", "silent" to "صامت", "off" to "مغلق")
        for ((pk, pLabel) in PRAYER_KEYS) {
            val cur = pModesObj.optString(pk, if (pBoolObj.optBoolean(pk, true)) "full" else "off")
            addChoiceChips("صلاة $pLabel", modeLabels, cur) { nextM ->
                pModesObj.put(pk, nextM)
                pBoolObj.put(pk, nextM != "off")
                savePref(SettingsStore.KEY_ADHANPRAYERMODES, pModesObj)
                savePref(SettingsStore.KEY_ADHANPRAYERS, pBoolObj)
                AthanScheduler.scheduleAll(this)
            }
        }

        val offsetsObj = parseJsonObjectPref(sp, SettingsStore.KEY_PRAYEROFFSETS)
        for ((ok, oLabel) in OFFSET_KEYS) {
            val curOff = offsetsObj.optInt(ok, 0).coerceIn(-10, 10)
            addCustomStepper("تعديل $oLabel (دقيقة)", curOff, -10, 10, 1, "off:$ok") { next ->
                offsetsObj.put(ok, next)
                savePref(SettingsStore.KEY_PRAYEROFFSETS, offsetsObj)
                AthanScheduler.scheduleAll(this)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 4. SCREENSAVER
    // ---------------------------------------------------------------------------------------------
    private fun renderScreensaverSection(sp: SharedPreferences) {
        val dreamActive = ScreensaverLauncher.isDreamActive(this)
        addInfoCard(
            "شاشة توقف النظام (Android TV Dream)",
            if (dreamActive) "✓ مِحور TV مفعّل كشاشة توقف النظام — ستعمل المعاينة الحية عبر النظام مباشرة"
            else "لم يُعيّن مِحور TV كشاشة توقف افتراضية بعد — المعاينة ستعمل بمحرك شاشة التوقف المباشر المشترك"
        )
        val previewRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        previewRow.addView(makeActionBtn("👁️ معاينة شاشة التوقف الحية الآن", focusTag = "ss:preview") {
            ScreensaverLauncher.launchLivePreview(this, accentColor)
        })
        previewRow.addView(makeActionBtn("📺 إعدادات شاشة توقف النظام", focusTag = "ss:dreamsys") {
            ScreensaverLauncher.openDreamSettings(this)
        })
        detailContainer.addView(previewRow)

        addToggleRow("تفعيل شاشة التوقف", SettingsStore.KEY_SCREENSAVERENABLED, true)
        addToggleRow("حماية OLED بتحريك العناصر", SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)
        addChoiceChips(
            "سرعة تبديل البطاقة (ثوانٍ)",
            listOf("5" to "5 ث", "10" to "10 ث", "15" to "15 ث", "20" to "20 ث", "30" to "30 ث"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 10).toString()
        ) { savePref(SettingsStore.KEY_SCREENSAVERROTATESECONDS, it.toIntOrNull() ?: 10) }

        addSectionTitle("الساعة والخط والشفافية")
        val curSsClock = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, "analog-simple")
            .let { if (it == "digital" || it == "digital-gradient") "digital-modern" else it }
        addChoiceChips(
            "نمط ساعة شاشة التوقف",
            listOf(
                "analog-simple" to "عقارب بسيطة",
                "analog-classic" to "عقارب بأرقام عربية",
                "digital-modern" to "رقمية حديثة",
                "digital-wide" to "رقمية عريضة",
                "digital-arabic" to "رقمية بأرقام عربية",
                "ruqaa" to "خط الرقعة المزخرف",
                "kufi" to "كوفي ريم الحديث",
                "amiri" to "أميري نسخي فاخر",
                "diwani" to "رقّاص / ديواني حر",
                "arabic-thin" to "عربي رفيع أنيق",
                "digital-bold" to "رقمي عريض عصري",
                "classic-balanced" to "كلاسيكي متوازن"
            ),
            curSsClock
        ) { savePref(SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, it) }

        addFloatSliderRow("حجم ساعة شاشة التوقف", SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.1f, 0.7f, 1.4f)
        addFloatSliderRow("تعتيم ساعة التوقف", SettingsStore.KEY_SCREENSAVERCLOCKALPHA, 0.0f, 0.0f, 0.85f)

        addSectionTitle("اتجاه تدرج لون ساعة شاشة التوقف")
        addChoiceChips(
            "اتجاه التدرج",
            listOf(
                "to-left" to "من اليمين لليسار",
                "to-right" to "من اليسار لليمين",
                "to-top" to "من الأسفل للأعلى",
                "to-bottom" to "من الأعلى للأسفل"
            ),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SSCLOCKGRADIENTDIRECTION, "to-bottom")
        ) {
            savePref(SettingsStore.KEY_SSCLOCKGRADIENTDIRECTION, it)
        }

        val curFontSz = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERFONTSIZE, 1.0f)
        val closestFontKey = listOf("0.85" to 0.85f, "1" to 1.0f, "1.15" to 1.15f, "1.3" to 1.3f)
            .minByOrNull { kotlin.math.abs(it.second - curFontSz) }?.first ?: "1"
        addChoiceChips(
            "حجم خط بطاقة التوقف",
            listOf("0.85" to "صغير", "1" to "عادي", "1.15" to "كبير", "1.3" to "ضخم"),
            closestFontKey
        ) { savePref(SettingsStore.KEY_SCREENSAVERFONTSIZE, it.toFloatOrNull() ?: 1.0f) }

        addChoiceChips(
            "تاريخ شاشة التوقف",
            listOf("both" to "هجري + ميلادي", "hijri" to "هجري فقط", "gregorian" to "ميلادي فقط"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERDATEFORMAT, "both")
        ) { savePref(SettingsStore.KEY_SCREENSAVERDATEFORMAT, it) }

        addFloatSliderRow("شفافية أذكار شاشة التوقف", SettingsStore.KEY_SCREENSAVERADHKARALPHA, 0.78f, 0.0f, 1.0f)
        addToggleRow("الوضع المميز لبطاقة شاشة التوقف", SettingsStore.KEY_SSCARDFEATUREDMODE, true)
        addToggleRow("الوضع الزجاجي لبطاقة شاشة التوقف", SettingsStore.KEY_SSCARDGLASSMODE, true)
        addFloatSliderRow("شفافية بطاقة شاشة التوقف", SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.50f, 0.0f, 1.0f)

        addSectionTitle("كبسولة الطقس في شاشة التوقف")
        addFloatPxSliderRow("سمك إطار كبسولة الطقس", SettingsStore.KEY_SSWEATHERBORDERWIDTH, 1.5f, 0.0f, 3.0f)
        addFloatSliderRow("شفافية خلفية كبسولة الطقس", SettingsStore.KEY_SSWEATHERBGALPHA, 0.62f, 0.0f, 1.0f)

        addSectionTitle("العناصر والشريط السفلي")
        addChoiceChips(
            "شريط التوقف المتحرك",
            listOf("all" to "الكل (ذكر + أخبار + أسواق)", "news" to "أخبار فقط", "markets" to "أسواق فقط", "hidden" to "مخفي"),
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all")
        ) { savePref(SettingsStore.KEY_SCREENSAVERTICKERMODE, it) }
        addChoiceChips(
            "سرعة حركة الشريط المتحرك في شاشة التوقف",
            listOf("30" to "هادئة", "45" to "قياسية", "65" to "سريعة"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERTICKERSPEED, 45).toString()
        ) { savePref(SettingsStore.KEY_SCREENSAVERTICKERSPEED, it.toIntOrNull() ?: 45) }
        addFloatSliderRow("شفافية الشريط المتحرك في شاشة التوقف", SettingsStore.KEY_SCREENSAVERTICKERALPHA, 1.0f, 0.0f, 1.0f)
        addToggleRow("تلوين الشريط المتحرك بلون الخلفية", SettingsStore.KEY_SCREENSAVERTICKERADAPTIVECOLOR, true)
        addFloatSliderRow("نسبة سحب اللون من الخلفية للشريط المتحرك في شاشة التوقف", SettingsStore.KEY_SCREENSAVERTICKERCOLORPULL, 0.72f, 0.0f, 1.0f)
        addToggleRow("إيقاف الضبابية (NoBlur) للشريط المتحرك في شاشة التوقف", SettingsStore.KEY_SCREENSAVERTICKERNOBLUR, false)
        addFloatSliderRow("حجم نص الشريط المتحرك في شاشة التوقف", SettingsStore.KEY_SCREENSAVERTICKERSCALE, 1.0f, 0.80f, 1.30f)

        addToggleRow("عكس موضع الساعة والبطاقة", SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
        addToggleRow("إظهار سطر الصلاة القادمة", SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE, true)
        addToggleRow("إظهار شريط المعلومات السفلي", SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        addChoiceChips(
            "نمط خلفية شريط معلومات شاشة التوقف",
            listOf(
                "dark-glass" to "التدرج الزجاجي الأسود الداكن",
                "glass" to "زجاجي تكيفي",
                "solid" to "داكن متدرج موحد"
            ),
            SettingsStore.resolveSsInfoBarStyle(sp)
        ) {
            savePref(SettingsStore.KEY_SCREENSAVERINFOBARSTYLE, it)
            rerenderKeepFocus("chip:نمط خلفية شريط معلومات شاشة التوقف:$it")
        }
        addToggleRow("إظهار الخطوط الفاصلة في شريط معلومات شاشة التوقف", SettingsStore.KEY_SCREENSAVERINFOBARDIVIDERS, true)
        addFloatSliderRow("شفافية شريط معلومات شاشة التوقف", SettingsStore.KEY_SCREENSAVERINFOBARALPHA, 0.82f, 0.0f, 1.0f)
        addFloatSliderRow("نسبة سحب اللون من الخلفية لشريط معلومات شاشة التوقف", SettingsStore.KEY_SCREENSAVERINFOBARCOLORPULL, 0.0f, 0.0f, 1.0f)
        addToggleRow("إيقاف الضبابية (NoBlur) لشريط معلومات شاشة التوقف", SettingsStore.KEY_SCREENSAVERINFOBARNOBLUR, false)

        val infoSrc = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERINFOSOURCE, "main")
        addChoiceChips(
            "مصدر شريط معلومات شاشة التوقف",
            listOf("main" to "مطابق للشاشة الرئيسية", "custom" to "تخصيص مستقل (3 خانات)"),
            infoSrc
        ) { savePref(SettingsStore.KEY_SCREENSAVERINFOSOURCE, it); rerenderKeepFocus("chip:مصدر شريط معلومات شاشة التوقف:$it") }

        if (infoSrc == "custom") {
            renderSlotsEditor(sp, SettingsStore.KEY_SCREENSAVERSLOTS, "ssslot")
        }

        addSectionTitle("تبويبات شاشة التوقف الدوارة (15 تبويباً)")
        renderTabToggleChips(sp, SettingsStore.KEY_SCREENSAVERTABS)
    }

    // ---------------------------------------------------------------------------------------------
    // 5. CARD & TABS (4 Sub-tabs)
    // ---------------------------------------------------------------------------------------------
    private fun renderCardSection(sp: SharedPreferences) {
        addChoiceChips(
            "أقسام البطاقة والتبويبات",
            listOf(
                "card" to "🃏 البطاقة والتبويبات",
                "sports" to "⚽ الرياضة",
                "imsakiyyah" to "🌙 إمساكية رمضان",
                "news" to "📰 الأخبار"
            ),
            cardSubTab
        ) {
            cardSubTab = it
            rerenderKeepFocus("chip:أقسام البطاقة والتبويبات:$it")
        }

        when (cardSubTab) {
            "sports" -> {
                addSectionTitle("الدوري والفريق المفضل")
                val sports = sportsCache ?: try { JSONObject(readAssetText("data/main/sports.json")).also { sportsCache = it } } catch (_: Throwable) { null }
                val leaguesArr = sports?.optJSONArray("FAMOUS_LEAGUES_CATALOG") ?: JSONArray()
                val lPairs = (0 until leaguesArr.length()).mapNotNull { i -> leaguesArr.optJSONObject(i)?.let { it.optString("id") to it.optString("name") } }
                if (lPairs.isNotEmpty()) {
                    addChoiceChips("الدوري المعروض", lPairs, SettingsStore.getStringSafely(sp, SettingsStore.KEY_LEAGUEID, "laliga")) {
                        savePref(SettingsStore.KEY_LEAGUEID, it)
                        rerenderKeepFocus("chip:الدوري المعروض:$it")
                    }
                    val leagueRow = newFlowRow(hGapDp = 6, vGapDp = 5)
                    leagueRow.addView(makeActionBtn("☑ اختيار الدوريات المتابعة (قائمة متعددة)", focusTag = "sports:multileagues") {
                        val curLeague = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LEAGUEID, "laliga")
                        val names = lPairs.map { it.second }.toTypedArray()
                        val checked = BooleanArray(lPairs.size) { i -> lPairs[i].first == curLeague }
                        showGlassMultiChoice("اختيار الدوريات المتابعة", names, checked) {
                            val picked = lPairs.indices.filter { checked[it] }.map { lPairs[it].first }
                            if (picked.isNotEmpty()) {
                                savePref(SettingsStore.KEY_LEAGUEID, picked.first())
                                rerenderKeepFocus("sports:multileagues")
                            }
                        }
                    })
                    detailContainer.addView(leagueRow)
                }
                val locCc = readLocationJson().optString("countryCode", "PS")
                val teamsSet = LinkedHashSet<String>()
                val localObj = sports?.optJSONObject("LOCAL_SPORTS_TEAMS_BY_COUNTRY")?.optJSONObject(locCc)
                localObj?.optJSONObject("national")?.optString("name")?.takeIf { it.isNotBlank() }?.let { teamsSet.add(it) }
                localObj?.optJSONArray("clubs")?.let { arr -> for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { teamsSet.add(it) } }
                sports?.optJSONArray("INTERNATIONAL_CLUBS")?.let { arr -> for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { teamsSet.add(it) } }
                sports?.optJSONArray("WORLD_CUP_TEAMS")?.let { arr -> for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { teamsSet.add(it) } }

                val teamSearch = EditText(this).apply {
                    tag = "team:search"
                    hint = "تصفية الفرق والمنتخبات..."
                    setText(teamSearchQuery)
                    setHintTextColor(Color.rgb(138, 152, 176))
                    setTextColor(Color.WHITE)
                    textSize = 14f
                    isSingleLine = true
                    isSoundEffectsEnabled = false
                    setPadding(dp(12), dp(5), dp(12), dp(5))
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
                            if (q != teamSearchQuery) { teamSearchQuery = q; rerenderKeepFocus("team:search") }
                        }
                    })
                }
                detailContainer.addView(teamSearch, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
                val tPairs = teamsSet.filter { teamSearchQuery.isBlank() || it.contains(teamSearchQuery, true) }.map { it to it }
                if (tPairs.isNotEmpty()) {
                    addChoiceChips("الفريق المفضل", tPairs.take(30), SettingsStore.getStringSafely(sp, SettingsStore.KEY_FAVORITETEAM, "برشلونة")) {
                        savePref(SettingsStore.KEY_FAVORITETEAM, it)
                        rerenderKeepFocus("chip:الفريق المفضل:$it")
                    }
                }
            }
            "imsakiyyah" -> {
                addSectionTitle("إعدادات إمساكية رمضان والصيام")
                addChoiceChips(
                    "ظهور إمساكية رمضان في البطاقة",
                    listOf("always" to "دائم طوال العام (افتراضي)", "auto" to "تلقائي في شعبان ورمضان"),
                    SettingsStore.getStringSafely(sp, SettingsStore.KEY_IMSAKIYYAHMODE, "always")
                ) { savePref(SettingsStore.KEY_IMSAKIYYAHMODE, it); rerenderKeepFocus("chip:ظهور إمساكية رمضان في البطاقة:$it") }

                addChoiceChips(
                    "تعديل بداية الشهر الهجري (أيام)",
                    listOf("-2" to "-2 يوم", "-1" to "-1 يوم", "0" to "الرؤية الأصلية", "1" to "+1 يوم", "2" to "+2 يوم"),
                    SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0).toString()
                ) { savePref(SettingsStore.KEY_HIJRIOFFSETDAYS, it.toIntOrNull() ?: 0); rerenderKeepFocus("chip:تعديل بداية الشهر الهجري (أيام):$it") }

                addChoiceChips(
                    "موعد الإمساك قبل الفجر (دقائق)",
                    listOf("5" to "5 د", "10" to "10 د", "15" to "15 د", "20" to "20 د"),
                    SettingsStore.getIntSafely(sp, SettingsStore.KEY_IMSAKOFFSETMINUTES, 10).toString()
                ) { savePref(SettingsStore.KEY_IMSAKOFFSETMINUTES, it.toIntOrNull() ?: 10); rerenderKeepFocus("chip:موعد الإمساك قبل الفجر (دقائق):$it") }

                detailContainer.addView(makeRowAction("📅 فتح جدول إمساكية رمضان (30 يوماً)", "فتح الجدول", focusTag = "imsak:open") {
                    startActivity(Intent(this, DetailActivity::class.java).putExtra("panel", "imsakiyyah").putExtra("accentColor", accentColor))
                })
            }
            "news" -> {
                addSectionTitle("مصادر الأخبار المعروضة")
                val newsRoot = newsCache ?: try { JSONObject(readAssetText("data/main/news.json")).also { newsCache = it } } catch (_: Throwable) { JSONObject() }
                val cat = newsRoot.optJSONObject("NEWS_SOURCES_CATALOG")
                val selSrc = parseJsonObjectPref(sp, SettingsStore.KEY_SELECTEDNEWSSOURCES)
                val groupTitles = listOf("worldNews" to "🌍 العالمية", "localNews" to "📍 المحلية", "techNews" to "💻 التقنية")
                for ((gKey, gLabel) in groupTitles) {
                    val arr = cat?.optJSONArray(gKey) ?: continue
                    val opts = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { it.optString("id") to it.optString("name") } }
                    val activeArr = selSrc.optJSONArray(gKey)
                    val activeSet = LinkedHashSet<String>()
                    if (activeArr != null) {
                        for (j in 0 until activeArr.length()) activeArr.optString(j).takeIf { it.isNotBlank() }?.let { activeSet.add(it) }
                    } else {
                        opts.forEach { activeSet.add(it.first) }
                    }
                    addSectionSubtitle(gLabel)
                    val newsBtnRow = newFlowRow(hGapDp = 6, vGapDp = 5)
                    newsBtnRow.addView(makeActionBtn("☑ اختيار متعدد لمصادر $gLabel", focusTag = "nsbtn:$gKey") {
                        val labels = opts.map { it.second }.toTypedArray()
                        val checked = BooleanArray(opts.size) { i -> activeSet.contains(opts[i].first) }
                        showGlassMultiChoice("اختيار مصادر $gLabel", labels, checked) {
                            val nextIds = opts.indices.filter { checked[it] }.map { opts[it].first }
                            if (nextIds.isNotEmpty()) {
                                val ja = JSONArray(); nextIds.forEach { ja.put(it) }
                                selSrc.put(gKey, ja)
                                savePref(SettingsStore.KEY_SELECTEDNEWSSOURCES, selSrc)
                                rerenderKeepFocus("nsbtn:$gKey")
                            }
                        }
                    })
                    detailContainer.addView(newsBtnRow)
                    addMultiToggleChips(opts, activeSet, "ns:$gKey") { next ->
                        if (next.isNotEmpty()) {
                            val ja = JSONArray(); next.forEach { ja.put(it) }
                            selSrc.put(gKey, ja)
                            savePref(SettingsStore.KEY_SELECTEDNEWSSOURCES, selSrc)
                            rerenderKeepFocus("ns:$gKey")
                        }
                    }
                }
            }
            else -> {
                addSectionTitle("إعدادات البطاقة وإضاءتها")
                addToggleRow("إظهار البطاقة الرئيسية", SettingsStore.KEY_SHOWMAINCARD, true)
                addToggleRow("الوضع المميز للبطاقة (Featured Mode)", SettingsStore.KEY_CARDFEATUREDMODE, true)
                addToggleRow("الوضع الزجاجي للبطاقة", SettingsStore.KEY_CARDGLASSMODE, true)
                addToggleRow("عكس موضع البطاقة والساعة", SettingsStore.KEY_SWAPCENTERSTAGE, false)
                addFloatSliderRow("حجم البطاقة", SettingsStore.KEY_CARDSCALE, 1.0f, 0.75f, 1.25f)
                addFloatSliderRow("شفافية البطاقة", SettingsStore.KEY_CARDALPHA, 0.50f, 0.0f, 1.0f)
                addToggleRow("إضاءة وتوهج البطاقة عند التمرير", SettingsStore.KEY_CARDFOCUSGLOW, true)
                addFloatSliderRow("توهج إطار البطاقة", SettingsStore.KEY_CARDGLOW, readCompatFloat(sp, SettingsStore.KEY_CARDGLOW, 0.25f), 0.0f, 1.5f)
                addFloatSliderRow("إضاءة زجاج البطاقة", SettingsStore.KEY_CARDLIGHT, readCompatFloat(sp, SettingsStore.KEY_CARDLIGHT, 0.35f), 0.0f, 1.5f)
                addFloatSliderRow("سُمك إطار البطاقة", SettingsStore.KEY_CARDFRAME, readCompatFloat(sp, SettingsStore.KEY_CARDFRAME, 1.3f), 0.5f, 3.0f)
                addToggleRow("إلغاء الضبابية للبطاقة (NoBlur)", SettingsStore.KEY_CARDNOBLUR, false)
                addToggleRow("تبديل تلقائي للتبويبات", SettingsStore.KEY_AUTOROTATE, true)
                addChoiceChips(
                    "سرعة تبديل التبويبات (ثانية)",
                    listOf("5" to "5 ث", "8" to "8 ث", "10" to "10 ث", "15" to "15 ث", "20" to "20 ث", "30" to "30 ث"),
                    SettingsStore.getIntSafely(sp, SettingsStore.KEY_CARDROTATESECONDS, 10).toString()
                ) { savePref(SettingsStore.KEY_CARDROTATESECONDS, it.toIntOrNull() ?: 10) }

                addSectionTitle("التبويبات المفعّلة وترتيبها (15 تبويباً)")
                renderTabToggleChips(sp, SettingsStore.KEY_ENABLEDTABS)
                renderOrderListEditor(
                    title = "إعادة ترتيب التبويبات",
                    items = ALL_TABS,
                    currentOrder = parseStringListPref(sp, SettingsStore.KEY_TABORDER, ALL_TABS.map { it.first }),
                    prefKey = SettingsStore.KEY_TABORDER,
                    tagPrefix = "tabord"
                )

                addSectionTitle("بطاقة الصور (Photo Card)")
                addChoiceChips(
                    "عرض الصور في الشاشة الرئيسية",
                    listOf("off" to "مغلق", "replace" to "استبدال البطاقة بالصور"),
                    SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDMODEHOME, "off")
                ) { savePref(SettingsStore.KEY_PHOTOCARDMODEHOME, it) }
                addChoiceChips(
                    "عرض الصور في شاشة التوقف",
                    listOf("off" to "مغلق", "replace" to "استبدال البطاقة بالصور"),
                    SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDMODESS, "off")
                ) { savePref(SettingsStore.KEY_PHOTOCARDMODESS, it) }
                addFloatSliderRow("حجم بطاقة الصور في الشاشة الرئيسية", SettingsStore.KEY_PHOTOCARDSIZE, 1.0f, 0.60f, 1.40f)
                addFloatSliderRow("حجم بطاقة الصور في شاشة التوقف", SettingsStore.KEY_PHOTOCARDSIZESS, 1.0f, 0.60f, 1.40f)
                addChoiceChips(
                    "مدة عرض كل صورة (ثوانٍ)",
                    listOf("3" to "3 ث", "5" to "5 ث", "10" to "10 ث", "15" to "15 ث", "30" to "30 ث"),
                    SettingsStore.getIntSafely(sp, SettingsStore.KEY_PHOTOCARDINTERVALSEC, 5).toString()
                ) { savePref(SettingsStore.KEY_PHOTOCARDINTERVALSEC, it.toIntOrNull() ?: 5) }
                addChoiceChips(
                    "ملاءمة وتأثير انتقال الصور",
                    listOf("cover" to "ملء (Cover)", "contain" to "احتواء كامل"),
                    SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDFIT, "cover")
                ) { savePref(SettingsStore.KEY_PHOTOCARDFIT, it) }
                addChoiceChips(
                    "انتقال الصور",
                    listOf("fade" to "تلاشي", "slide" to "انزلاق", "zoom" to "تكبير", "none" to "فوري"),
                    SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDTRANSITION, "fade")
                ) { savePref(SettingsStore.KEY_PHOTOCARDTRANSITION, it) }
                addToggleRow("نقاط التقدم أسفل الصورة", SettingsStore.KEY_PHOTOCARDSHOWDOTS, true)
                addToggleRow("شريط التقدم المتحرك للصور", SettingsStore.KEY_PHOTOCARDSHOWPROGRESS, true)
                val photoImgs = parseJsonArrayPref(sp, SettingsStore.KEY_PHOTOCARDIMAGES)
                val photoActRow = newFlowRow(hGapDp = 6, vGapDp = 5)
                photoActRow.addView(makeActionBtn("➕ إضافة رابط صورة (${photoImgs.length()})", focusTag = "pc:add") {
                    promptOneInput("رابط صورة لبطاقة الصور", "https://...", "https://") { url ->
                        if (url.startsWith("http", ignoreCase = true)) {
                            photoImgs.put(url.trim())
                            savePref(SettingsStore.KEY_PHOTOCARDIMAGES, photoImgs)
                            rerenderKeepFocus("pc:add")
                        }
                    }
                })
                photoActRow.addView(makeActionBtn("🌐 جلب صور عشوائية للبطاقة", focusTag = "pc:fetch") {
                    fetchOnlinePhotoCardImages()
                })
                detailContainer.addView(photoActRow)
                if (photoFetchStatus.isNotBlank()) addInfoCard("حالة صور البطاقة", photoFetchStatus)
                if (photoImgs.length() > 0) {
                    val imgRow = newFlowRow(hGapDp = 6, vGapDp = 4)
                    for (i in 0 until photoImgs.length()) {
                        val rawUrl = photoImgs.optString(i, "").trim()
                        if (rawUrl.isEmpty()) continue
                        val shortLabel = "🗑 صورة ${i + 1}"
                        imgRow.addView(makeActionBtn(shortLabel, focusTag = "pc:del:$i") {
                            val updated = JSONArray()
                            for (j in 0 until photoImgs.length()) if (j != i) updated.put(photoImgs.opt(j))
                            savePref(SettingsStore.KEY_PHOTOCARDIMAGES, updated)
                            rerenderKeepFocus("pc:add")
                        })
                    }
                    detailContainer.addView(imgRow)
                }

                addSectionTitle("المذكرة وأعياد الميلاد")
                val notesRow = newFlowRow(hGapDp = 6, vGapDp = 5)
                notesRow.addView(makeActionBtn("➕ إضافة مهمة/ملاحظة", focusTag = "note:add") {
                    promptOneInput("إضافة مهمة أو ملاحظة سريعة", "اكتب النص...", "") { text ->
                        if (text.isNotBlank()) {
                            val arr = parseJsonArrayPref(sp, SettingsStore.KEY_NOTESTASKS)
                            arr.put(JSONObject().apply {
                                put("id", "n-${System.currentTimeMillis()}")
                                put("text", text.trim())
                                put("kind", "task")
                                put("done", false)
                            })
                            savePref(SettingsStore.KEY_NOTESTASKS, arr)
                            rerenderKeepFocus("note:add")
                        }
                    }
                })
                notesRow.addView(makeActionBtn("🎂 إضافة عيد ميلاد", focusTag = "bd:add") {
                    promptTwoInputs("إضافة تاريخ ميلاد", "الاسم", "أحمد", "اليوم/الشهر (مثال: 15/4)", "15/4") { name, dm ->
                        val p = dm.split("/", "-", " ").mapNotNull { it.trim().toIntOrNull() }
                        if (name.isNotBlank() && p.size >= 2) {
                            val arr = parseJsonArrayPref(sp, SettingsStore.KEY_BIRTHDAYS)
                            arr.put(JSONObject().apply {
                                put("id", "bd-${System.currentTimeMillis()}")
                                put("name", name.trim())
                                put("day", p[0].coerceIn(1, 31))
                                put("month", p[1].coerceIn(1, 12))
                                put("type", "birthday")
                            })
                            savePref(SettingsStore.KEY_BIRTHDAYS, arr)
                            rerenderKeepFocus("bd:add")
                        }
                    }
                })
                notesRow.addView(makeActionBtn("🕯 + إضافة تاريخ وفاة", focusTag = "mem:add") {
                    promptTwoInputs(
                        "إضافة تاريخ وفاة (ذكرى رحيل)",
                        "اسم الفقيد رحمه الله",
                        "",
                        "اليوم/الشهر أو اليوم/الشهر/السنة (مثال: 15/4/2018)",
                        ""
                    ) { name, dmy ->
                        val p = dmy.split("/", "-", " ", ".").mapNotNull { it.trim().toIntOrNull() }
                        if (name.isNotBlank() && p.size >= 2) {
                            val arr = parseJsonArrayPref(sp, SettingsStore.KEY_BIRTHDAYS)
                            arr.put(JSONObject().apply {
                                put("id", "mem-${System.currentTimeMillis()}")
                                put("name", name.trim())
                                put("day", p[0].coerceIn(1, 31))
                                put("month", p[1].coerceIn(1, 12))
                                if (p.size >= 3 && p[2] in 1800..2100) put("year", p[2])
                                put("type", "memorial")
                            })
                            savePref(SettingsStore.KEY_BIRTHDAYS, arr)
                            rerenderKeepFocus("mem:add")
                        }
                    }
                })
                detailContainer.addView(notesRow)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 6. DOCK
    // ---------------------------------------------------------------------------------------------
    private fun renderDockSection(sp: SharedPreferences) {
        addToggleRow("إظهار شريط التطبيقات (Dock)", SettingsStore.KEY_SHOWAPPDOCK, true)
        addToggleRow("فتح شبكة التطبيقات بالسهم لأسفل من Dock", SettingsStore.KEY_OPENAPPSGRIDONDOCKDOWN, true)
        addDockSizeDpSlider("حجم بطاقات وتطبيقات الشريط (36dp–110dp)", SettingsStore.resolveDockTileHeightDp(sp, 78f), 36f, 110f)
        addDpSliderRow("تقارب وتباعد التطبيقات (4dp–36dp)", SettingsStore.KEY_DOCKSPACING, SettingsStore.resolveDockSpacingDp(sp, 10f), 4f, 36f)
        addFloatSliderRow("تكبير الأيقونة عند التركيز", SettingsStore.KEY_DOCKFOCUSSCALE, 1.08f, 1.0f, 1.35f)

        val curGlowDp = SettingsStore.resolveDockGlowDp(sp, 8.0f).coerceIn(2f, 14f)
        addDpSliderRow("حجم توهج إطار Dock (2dp–14dp)", SettingsStore.KEY_DOCKGLOW, curGlowDp, 2f, 14f)
        val curBorderW = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBORDERWIDTH, 2.2f).coerceIn(0f, 5f)
        addFloatDpSliderRow("سمك ورفع الإطار المضيء لبطاقات Dock (0dp–5dp)", SettingsStore.KEY_DOCKBORDERWIDTH, curBorderW, 0.0f, 5.0f)
        val curGlowIntensity = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKGLOWINTENSITY, 0.72f).coerceIn(0f, 1f)
        addFloatSliderRow("شدة توهج أيقونة التركيز في Dock", SettingsStore.KEY_DOCKGLOWINTENSITY, curGlowIntensity, 0.0f, 1.0f)
        val curDockBgAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_DOCKBGALPHA, 0.0f).coerceIn(0f, 1f)
        addFloatSliderRow("شفافية خلفية بطاقة Dock", SettingsStore.KEY_DOCKBGALPHA, curDockBgAlpha, 0.0f, 1.0f)

        val glowColorMode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORMODE, "white")
        addChoiceChips(
            "لون توهج أيقونات Dock",
            listOf("white" to "أبيض زجاجي نقي (Projectivy)", "adaptive" to "تكيفي من الخلفية", "app" to "من لون كل تطبيق", "custom" to "لون مخصص"),
            glowColorMode
        ) { savePref(SettingsStore.KEY_DOCKGLOWCOLORMODE, it); rerenderKeepFocus("chip:لون توهج أيقونات Dock:$it") }
        if (glowColorMode == "custom") {
            addChoiceChips("لون توهج Dock المخصص", ACCENT_SWATCHES, SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWCOLORHEX, "#38bdf8")) {
                savePref(SettingsStore.KEY_DOCKGLOWCOLORHEX, it)
            }
        }
        val glowStyle = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKGLOWSTYLE, "shine")
        addChoiceChips(
            "تأثير تركيز Dock",
            listOf(
                "shine" to "1. لمعان متحرك (Shine)",
                "pulse" to "2. نبض متوهج (Pulse)",
                "halo" to "3. هالة ثابتة (Halo)",
                "shadow" to "4. ظل ثلاثي الأبعاد (Drop Shadow)",
                "double-ring" to "5. إطار مزدوج مضيء",
                "bottom-ray" to "6. إشعاع سفلي متدرج"
            ),
            glowStyle
        ) {
            savePref(SettingsStore.KEY_DOCKGLOWSTYLE, it)
        }

        val curShape = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKSHAPE, "rounded")
        addChoiceChips(
            "شكل حاوية شريط التطبيقات (8 أشكال)",
            listOf(
                "rounded" to "دائرية الزوايا",
                "pill" to "كبسولة",
                "circle" to "دائرية كاملة",
                "chamfer" to "مشطوفة",
                "hexagon" to "سداسية",
                "leaf" to "ورقية",
                "sharp" to "حادة",
                "custom" to "مخصصة"
            ),
            curShape
        ) { savePref(SettingsStore.KEY_DOCKSHAPE, it); rerenderKeepFocus("chip:شكل حاوية شريط التطبيقات (8 أشكال):$it") }
        if (curShape == "custom") {
            addStepperRow("درجة الاستدارة (0–100)", SettingsStore.KEY_DOCKROUNDNESS, 25, 0, 100, 5)
        }

        addSectionTitle("المفضلة الذكية وتطبيقات الشريط")
        addToggleRow("المفضلة الذكية حسب الاستخدام", SettingsStore.KEY_SMARTFAVORITESENABLED, true)
        addToggleRow("ترتيب Dock تلقائياً حسب الأكثر استخداماً", SettingsStore.KEY_DOCKSORTBYUSAGE, true)

        val dockActs = newFlowRow(hGapDp = 6, vGapDp = 5)
        dockActs.addView(makeActionBtn("📱 فتح شبكة التطبيقات والمفضلة", focusTag = "dock:grid") {
            startActivity(Intent(this, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
        })
        dockActs.addView(makeActionBtn("➕ إضافة تطبيق للشريط", focusTag = "dock:addapp") {
            val pm = packageManager
            val curSet = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKORDER, "")
                .split(",").map { it.trim().removePrefix("device:") }.filter { it.isNotBlank() }.toMutableList()
            val candidates = LinkedHashMap<String, String>()
            val leanIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            val stdIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            for (ri in (pm.queryIntentActivities(leanIntent, 0) + pm.queryIntentActivities(stdIntent, 0))) {
                val p = ri.activityInfo?.packageName ?: continue
                if (p == packageName || curSet.contains(p) || candidates.containsKey(p)) continue
                val lbl = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { p }
                candidates[p] = lbl
            }
            if (candidates.isEmpty()) {
                Toast.makeText(this, "كل التطبيقات المتاحة مضافة بالفعل", Toast.LENGTH_SHORT).show()
            } else {
                val entries = candidates.entries.sortedBy { it.value }
                val labels = entries.map { it.value }.toTypedArray()
                val checked = BooleanArray(entries.size) { false }
                showGlassMultiChoice("إضافة تطبيقات إلى شريط Dock", labels, checked) {
                    var added = false
                    entries.indices.forEach { i ->
                        if (checked[i]) {
                            val pkgToAdd = entries[i].key
                            if (!curSet.contains(pkgToAdd)) {
                                curSet.add(pkgToAdd)
                                added = true
                            }
                        }
                    }
                    if (added) {
                        savePref(SettingsStore.KEY_DOCKORDER, curSet.joinToString(","))
                        rerenderKeepFocus("dock:addapp")
                    }
                }
            }
        })
        dockActs.addView(makeActionBtn("🧹 تصفير عداد الاستخدام", focusTag = "dock:clearstats") {
            savePref(SettingsStore.KEY_APPLAUNCHCOUNTS, JSONObject())
            Toast.makeText(this, "تم تصفير إحصاءات الفتح", Toast.LENGTH_SHORT).show()
        })
        detailContainer.addView(dockActs)

        val curOrderStr = SettingsStore.getStringSafely(sp, SettingsStore.KEY_DOCKORDER, "")
        val curPkgs = curOrderStr.split(",").map { it.trim().removePrefix("device:") }.filter { it.isNotBlank() }
        if (curPkgs.isNotEmpty()) {
            addSectionSubtitle("ترتيب تطبيقات الشريط الحالية")
            val pm = packageManager
            curPkgs.forEachIndexed { idx, pkg ->
                val appLabel = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (_: Throwable) { pkg }
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(3) }
                }
                row.addView(TextView(this).apply {
                    text = "${idx + 1}. $appLabel"
                    setTextColor(Color.WHITE)
                    textSize = 13.5f
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                })
                row.addView(makeActionBtn("▲", focusTag = "dkup:$pkg") {
                    if (idx > 0) {
                        val mut = curPkgs.toMutableList()
                        val item = mut.removeAt(idx)
                        mut.add(idx - 1, item)
                        savePref(SettingsStore.KEY_DOCKORDER, mut.joinToString(","))
                        rerenderKeepFocus("dkup:$pkg")
                    }
                })
                row.addView(makeActionBtn("▼", focusTag = "dkdn:$pkg") {
                    if (idx < curPkgs.lastIndex) {
                        val mut = curPkgs.toMutableList()
                        val item = mut.removeAt(idx)
                        mut.add(idx + 1, item)
                        savePref(SettingsStore.KEY_DOCKORDER, mut.joinToString(","))
                        rerenderKeepFocus("dkdn:$pkg")
                    }
                })
                row.addView(makeActionBtn("✕ إزالة", focusTag = "dkrm:$pkg") {
                    val mut = curPkgs.toMutableList()
                    mut.removeAt(idx)
                    savePref(SettingsStore.KEY_DOCKORDER, mut.joinToString(","))
                    rerenderKeepFocus("dock:addapp")
                })
                detailContainer.addView(row)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 7. TOPBAR
    // ---------------------------------------------------------------------------------------------
    private fun renderTopbarSection(sp: SharedPreferences) {
        addFloatSliderRow("شفافية الشريط العلوي", SettingsStore.KEY_TOPBARALPHA, 0.78f, 0.20f, 1.0f)
        addFloatSliderRow("حجم الشريط العلوي", SettingsStore.KEY_TOPBARSCALE, 1.0f, 0.80f, 1.08f)
        addToggleRow("النمط الدائري للأزرار", SettingsStore.KEY_TOPBARCIRCULARMODE, false)
        addToggleRow("إبقاء شريط الأدوات مفتوحاً", SettingsStore.KEY_TOOLSPINNEDOPEN, false)

        addSectionTitle("كبسولة الطقس العلوية")
        addFloatPxSliderRow("سمك إطار كبسولة الطقس", SettingsStore.KEY_WEATHERBORDERTHICKNESS, 1.5f, 0.0f, 3.0f)
        addFloatSliderRow("شفافية خلفية كبسولة الطقس", SettingsStore.KEY_WEATHERBGALPHA, 0.62f, 0.0f, 1.0f)

        val hiddenSet = parseStringSet(SettingsStore.getStringSafely(sp, SettingsStore.KEY_HIDDENTOPIDS, "[]"))
        addSectionTitle("إظهار أو إخفاء عناصر الشريط العلوي")
        val topItems = listOf(
            "apps" to "التطبيقات",
            "tools" to "زر الأدوات",
            "weather" to "كبسولة الطقس",
            "wifi" to "شارة الواي فاي",
            "mushaf" to "أداة المصحف",
            "hadith" to "أداة الحديث",
            "radio" to "أداة الإذاعة",
            "device" to "أداة الواي فاي/الجهاز"
        )
        val visibleSet = LinkedHashSet(topItems.map { it.first }.filter {
            !hiddenSet.contains(it)
        })
        addMultiToggleChips(topItems, visibleSet, "topvis") { nextVisible ->
            val nextHidden = topItems.map { it.first }.filter { !nextVisible.contains(it) }
            val arr = JSONArray(); nextHidden.forEach { arr.put(it) }
            savePref(SettingsStore.KEY_HIDDENTOPIDS, arr)
            savePref(SettingsStore.KEY_SHOWTOPWEATHER, nextVisible.contains("weather"))
            savePref(SettingsStore.KEY_SHOWWIFIBADGE, nextVisible.contains("wifi"))
        }

        renderOrderListEditor(
            title = "ترتيب عناصر الأدوات السريعة",
            items = listOf(
                "mushaf" to "المصحف",
                "hadith" to "الحديث",
                "radio" to "الإذاعة",
                "device" to "الجهاز / الواي فاي"
            ),
            currentOrder = parseStringListPref(sp, SettingsStore.KEY_TOOLSORDER, listOf("mushaf", "hadith", "radio", "device")),
            prefKey = SettingsStore.KEY_TOOLSORDER,
            tagPrefix = "tord"
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 8. INFOBAR
    // ---------------------------------------------------------------------------------------------
    private fun renderInfobarSection(sp: SharedPreferences) {
        addToggleRow("إظهار شريط المعلومات السفلي", SettingsStore.KEY_SHOWCOMPACTBAR, true)
        addFloatSliderRow("شفافية شريط المعلومات", SettingsStore.KEY_COMPACTBARALPHA, 0.85f, 0.0f, 1.0f)
        addFloatSliderRow("نسبة سحب اللون من الخلفية", SettingsStore.KEY_COMPACTBARCOLORPULL, 0.0f, 0.0f, 1.0f)
        addChoiceChips(
            "نمط خلفية شريط المعلومات",
            listOf(
                "dark-glass" to "التدرج الزجاجي الأسود الداكن",
                "glass" to "زجاجي تكيفي",
                "solid" to "داكن متدرج موحد"
            ),
            SettingsStore.resolveCompactBarStyle(sp)
        ) {
            savePref(SettingsStore.KEY_COMPACTBARSTYLE, it)
            savePref(SettingsStore.KEY_COMPACTBARGLASS, it == "glass")
            rerenderKeepFocus("chip:نمط خلفية شريط المعلومات:$it")
        }
        addToggleRow("إيقاف الضبابية (NoBlur)", SettingsStore.KEY_COMPACTBARNOBLUR, false)
        addToggleRow("إظهار الخطوط الفاصلة بين الخانات الثلاث", SettingsStore.KEY_COMPACTBARDIVIDERS, true)

        addSectionTitle("تخصيص الخانات الثلاث لشريط المعلومات")
        renderSlotsEditor(sp, SettingsStore.KEY_COMPACTBARSLOTS, "cbSlot", alsoSyncLegacyFlags = true)
    }

    // ---------------------------------------------------------------------------------------------
    // 9. TICKER
    // ---------------------------------------------------------------------------------------------
    private fun renderTickerSection(sp: SharedPreferences) {
        addToggleRow("إظهار شريط الأخبار والعملات المتحرك", SettingsStore.KEY_SHOWTICKERBAR, true)
        addChoiceChips(
            "سرعة حركة الشريط",
            listOf("30" to "هادئة", "45" to "قياسية", "65" to "سريعة"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_TICKERSPEED, 45).toString()
        ) { savePref(SettingsStore.KEY_TICKERSPEED, it.toIntOrNull() ?: 45) }
        addFloatSliderRow("شفافية شريط الأخبار", SettingsStore.KEY_TICKERALPHA, 1.0f, 0.0f, 1.0f)
        addFloatSliderRow("حجم نص شريط الأخبار", SettingsStore.KEY_TICKERSCALE, 1.0f, 0.80f, 1.30f)
        addToggleRow("إيقاف الضبابية (NoBlur)", SettingsStore.KEY_TICKERNOBLUR, false)
        addToggleRow("تلوين الشريط بلون السمة التكيفي", SettingsStore.KEY_TICKERADAPTIVECOLOR, true)
        addFloatSliderRow("نسبة سحب ودمج اللون المتكيف من الخلفية", SettingsStore.KEY_TICKERCOLORPULL, 0.0f, 0.0f, 1.0f)

        addSectionTitle("الأقسام المعروضة في الشريط")
        val secDefs = listOf(
            "markets" to "العملات والمعادن",
            "localNews" to "أخبار محلية",
            "worldNews" to "أخبار عالمية",
            "techNews" to "التقنية",
            "sportsNews" to "الرياضة"
        )
        // Store and read tickerSections as a dictionary JSONObject {markets: true, ...} matching src/main.js
        val rawSec = SettingsStore.getStringSafely(sp, SettingsStore.KEY_TICKERSECTIONS, "")
        val activeSections = LinkedHashSet<String>()
        val parsedObj = try { if (rawSec.trim().startsWith("{")) JSONObject(rawSec) else null } catch (_: Throwable) { null }
        if (parsedObj != null) {
            for ((k, _) in secDefs) if (parsedObj.optBoolean(k, true)) activeSections.add(k)
        } else {
            val arrSet = parseStringSet(rawSec)
            if (arrSet.isNotEmpty()) activeSections.addAll(arrSet) else secDefs.forEach { activeSections.add(it.first) }
        }
        addMultiToggleChips(secDefs, activeSections, "tsec") { nextSet ->
            val obj = JSONObject()
            for ((k, _) in secDefs) obj.put(k, nextSet.contains(k))
            savePref(SettingsStore.KEY_TICKERSECTIONS, obj)
        }

        addSectionTitle("أسعار العملات والسلع والمعادن")
        val misc = miscCache ?: try { JSONObject(readAssetText("data/main/misc.json")).also { miscCache = it } } catch (_: Throwable) { JSONObject() }
        val curCountry = readLocationJson().optString("countryCode", "PS").ifBlank { "PS" }
        val curForex = parseJsonArrayPref(sp, SettingsStore.KEY_FOREXITEMS).let { arr ->
            if (arr.length() > 0) arr
            else {
                val seeded = SettingsStore.buildLocalCurrencyForexArray(this, curCountry)
                for (c in SettingsStore.buildDefaultCommodities(this)) seeded.put(c)
                seeded
            }
        }

        val addRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        addRow.addView(makeActionBtn("➕ إضافة زوج عملات", focusTag = "fx:addpair") {
            val currencies = misc.optJSONArray("FOREX_CURRENCIES_AR") ?: JSONArray()
            val cLabels = (0 until currencies.length()).mapNotNull { i ->
                currencies.optJSONObject(i)?.let { "${it.optString("code")} — ${it.optString("name")}" to it.optString("code") }
            }
            if (cLabels.isNotEmpty()) {
                val names = cLabels.map { it.first }.toTypedArray()
                showGlassSingleChoice("اختر العملة الأولى (Base)", names) { bIdx ->
                    val base = cLabels[bIdx].second
                    val bName = currencies.optJSONObject(bIdx)?.optString("shortName", base) ?: base
                    val existingIds = HashSet<String>()
                    for (j in 0 until curForex.length()) {
                        curForex.optJSONObject(j)?.optString("id")?.let { existingIds.add(it) }
                    }
                    val quoteChecked = BooleanArray(cLabels.size) { qIdx ->
                        existingIds.contains("fx-$base-${cLabels[qIdx].second}")
                    }
                    showGlassMultiChoice("اختر العملات المقابلة لـ $bName (متعدد)", names, quoteChecked) {
                        val nextArr = cloneJsonArray(curForex)
                        var changed = false
                        for (qIdx in cLabels.indices) {
                            if (!quoteChecked[qIdx]) continue
                            val quote = cLabels[qIdx].second
                            val id = "fx-$base-$quote"
                            if (base == quote || existingIds.contains(id)) continue
                            val qObj = currencies.optJSONObject(qIdx)
                            val qName = qObj?.optString("shortName", quote) ?: quote
                            val qSym = qObj?.optString("symbol", quote) ?: quote
                            nextArr.put(JSONObject().apply {
                                put("id", id)
                                put("kind", "forex")
                                put("base", base)
                                put("quote", quote)
                                put("label", "$bName / $qName")
                                put("symbol", qSym)
                                put("value", "تحديث...")
                                put("delta", "")
                                put("trend", "up")
                            })
                            existingIds.add(id)
                            changed = true
                        }
                        if (changed) {
                            savePref(SettingsStore.KEY_FOREXITEMS, nextArr)
                            rerenderKeepFocus("fx:addpair")
                        }
                    }
                }
            }
        })
        addRow.addView(makeActionBtn("🪙 إضافة سلعة/مؤشر", focusTag = "fx:addcmd") {
            val cmds = misc.optJSONArray("FOREX_COMMODITIES_CATALOG") ?: JSONArray()
            val cmdList = (0 until cmds.length()).mapNotNull { i -> cmds.optJSONObject(i) }
            if (cmdList.isNotEmpty()) {
                val cmdNames = cmdList.map { it.optString("label") }.toTypedArray()
                val existingIds = HashSet<String>()
                for (j in 0 until curForex.length()) {
                    curForex.optJSONObject(j)?.optString("id")?.let { existingIds.add(it) }
                }
                val checked = BooleanArray(cmdList.size) { i -> existingIds.contains(cmdList[i].optString("id")) }
                showGlassMultiChoice("اختيار السلع والمعادن والمؤشرات", cmdNames, checked) {
                    val nextArr = cloneJsonArray(curForex)
                    var changed = false
                    cmdList.indices.forEach { i ->
                        val c = cmdList[i]
                        val id = c.optString("id")
                        if (checked[i] && !existingIds.contains(id)) {
                            nextArr.put(c)
                            existingIds.add(id)
                            changed = true
                        }
                    }
                    if (changed) {
                        savePref(SettingsStore.KEY_FOREXITEMS, nextArr)
                        rerenderKeepFocus("fx:addcmd")
                    }
                }
            }
        })
        addRow.addView(makeActionBtn("↺ أزواج البلد والافتراضي", focusTag = "fx:reset") {
            SettingsStore.syncLocalCurrenciesForCountry(this, curCountry, seedCommoditiesIfReset = true, broadcast = false)
            markSessionDirty(SettingsStore.KEY_FOREXITEMS)
            updateLivePreview()
            rerenderKeepFocus("fx:addpair")
        })
        detailContainer.addView(addRow)

        for (i in 0 until curForex.length()) {
            val item = curForex.optJSONObject(i) ?: continue
            val fid = item.optString("id")
            val lbl = item.optString("label", fid)
            val valStr = item.optString("value", "")
            val autoTag = if (item.optBoolean("isAutoLocal", false)) " • تلقائي" else ""
            val infoText = if (valStr.isNotBlank()) "$lbl  ($valStr$autoTag)" else "$lbl$autoTag"
            detailContainer.addView(makeRowAction(infoText, "حذف ✕", focusTag = "fxrm:$fid") {
                val nextArr = JSONArray()
                for (j in 0 until curForex.length()) {
                    val o = curForex.optJSONObject(j) ?: continue
                    if (o.optString("id") != fid) nextArr.put(o)
                }
                savePref(SettingsStore.KEY_FOREXITEMS, nextArr)
                rerenderKeepFocus("fx:addpair")
            })
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 10. FONTS
    // ---------------------------------------------------------------------------------------------
    private fun renderFontsSection(sp: SharedPreferences) {
        val fRoot = fontsCache ?: try { JSONObject(readAssetText("data/main/fonts_main.json")).also { fontsCache = it } } catch (_: Throwable) { JSONObject() }
        fun readFontPairs(arrKey: String, fallback: List<Pair<String, String>>): List<Pair<String, String>> {
            val arr = fRoot.optJSONArray(arrKey) ?: return fallback
            if (arr.length() == 0) return fallback
            return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { it.optString("id") to it.optString("label") } }
        }
        val uiFonts = readFontPairs("FONT_FAMILIES_UI", listOf("tajawal" to "تجوال", "cairo" to "القاهرة", "almarai" to "المراعي", "readex" to "ريديكس", "ibmplex" to "آي بي إم", "notokufi" to "نوتو كوفي", "rubik" to "روبيك", "amiri" to "الأميري"))
        val clockFonts = readFontPairs("FONT_FAMILIES_CLOCK", listOf("tajawal" to "تجوال", "cairo" to "القاهرة", "rubik" to "روبيك", "readex" to "ريديكس", "ibmplex" to "آي بي إم", "amiri" to "الأميري"))
        val sacredFonts = readFontPairs("FONT_FAMILIES_SACRED", listOf("amiri" to "الأميري", "scheherazade" to "شهرزاد", "notokufi" to "نوتو كوفي", "cairo" to "القاهرة", "tajawal" to "تجوال"))

        val curUi = normalizeFontKey(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal"))
        val curClock = normalizeFontKey(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTCLOCK, "tajawal"))
        val curSacred = normalizeFontKey(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri"))

        addChoiceChips("خط الواجهة العام", uiFonts, curUi) {
            savePref(SettingsStore.KEY_FONTUI, it)
        }
        addChoiceChips("خط الساعة الرقمية", clockFonts, curClock) {
            savePref(SettingsStore.KEY_FONTCLOCK, it)
        }
        addChoiceChips("خط القرآن والحديث والأذكار", sacredFonts, curSacred) {
            savePref(SettingsStore.KEY_FONTSACRED, it)
        }

        addFloatSliderRow("مقياس حجم الخط العام", SettingsStore.KEY_FONTSCALE, 1.0f, 0.85f, 1.25f)
        addChoiceChips(
            "سُمك الخط العام",
            listOf("400" to "عادي (400)", "500" to "متوسط (500)", "700" to "عريض (700)"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_FONTWEIGHTMODE, 400).toString()
        ) { savePref(SettingsStore.KEY_FONTWEIGHTMODE, it.toIntOrNull() ?: 400) }

        val sampleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 31, 48))
                setStroke(dp(1), accentColor)
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) }
        }
        sampleBox.addView(TextView(this).apply {
            text = "نموذج النص القرآني: ﴿ بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ﴾"
            typeface = loadTypefaceSafe(curSacred, bold = false)
            textSize = 18f
            setTextColor(accentColor)
        })
        sampleBox.addView(TextView(this).apply {
            text = "نموذج خط الواجهة: مِحور TV · قراءة مريحة للتلفاز"
            typeface = loadTypefaceSafe(curUi, bold = false)
            textSize = 14.5f
            setTextColor(Color.WHITE)
            setPadding(0, dp(2), 0, 0)
        })
        detailContainer.addView(sampleBox)

        detailContainer.addView(makeActionBtn("↺ استعادة الخطوط الافتراضية", focusTag = "fnt:reset") {
            SettingsStore.updatePrefs(this, mapOf(
                SettingsStore.KEY_FONTUI to "tajawal",
                SettingsStore.KEY_FONTCLOCK to "tajawal",
                SettingsStore.KEY_FONTSACRED to "amiri",
                SettingsStore.KEY_FONTSCALE to 1.0f,
                SettingsStore.KEY_FONTWEIGHTMODE to 400
            ), broadcast = false)
            markSessionDirty(
                SettingsStore.KEY_FONTUI,
                SettingsStore.KEY_FONTCLOCK,
                SettingsStore.KEY_FONTSACRED,
                SettingsStore.KEY_FONTSCALE,
                SettingsStore.KEY_FONTWEIGHTMODE
            )
            updateLivePreview()
            rerenderKeepFocus("fnt:reset")
        })
    }

    // ---------------------------------------------------------------------------------------------
    // 11. DETAIL WINDOWS (التفاصيل والمعلومات المباشرة)
    // ---------------------------------------------------------------------------------------------
    private fun renderDetailWindowsSection(sp: SharedPreferences) {
        addSectionTitle("إعدادات نافذة التفاصيل والمعلومات المباشرة")
        addToggleRow("تفعيل التقليب التلقائي بين تبويبات التفاصيل", SettingsStore.KEY_DETAILAUTOSWITCH, false)
        addIntSliderRow(
            "مدة التقليب التلقائي (ثوانٍ)",
            SettingsStore.KEY_DETAILROTATESECONDS,
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_DETAILROTATESECONDS, 10).coerceIn(4, 60),
            4,
            60
        )
        addSectionTitle("التبويبات الظاهرة داخل نافذة التفاصيل")
        renderTabToggleChips(sp, SettingsStore.KEY_DETAILTABSENABLED)
        renderOrderListEditor(
            title = "إعادة ترتيب تبويبات نافذة التفاصيل",
            items = ALL_TABS,
            currentOrder = parseStringListPref(sp, SettingsStore.KEY_DETAILTABSORDER, ALL_TABS.map { it.first }),
            prefKey = SettingsStore.KEY_DETAILTABSORDER,
            tagPrefix = "detord"
        )
        addSectionTitle("اختبار مباشر")
        detailContainer.addView(makeRowAction("فتح نافذة التفاصيل والمعلومات الآن", "فتح", focusTag = "det:open") {
            startActivity(Intent(this, DetailActivity::class.java).putExtra("accentColor", accentColor))
        })
    }

    // ---------------------------------------------------------------------------------------------
    // THEME MODES (الأوضاع التصميمية الجاهزة — تبويب فرعي رابع في المظهر والساعة)
    // ---------------------------------------------------------------------------------------------
    private fun renderAppearanceModesTab(sp: SharedPreferences) {
        val activePreset = SettingsStore.getStringSafely(sp, SettingsStore.KEY_ACTIVE_THEME_PRESET, "default").ifBlank { "default" }
        addSectionTitle("الأوضاع التصميمية الجاهزة بنقرة واحدة")
        addSectionSubtitle("قف على أي وضع بالريموت لرؤيته فوراً في المعاينة الحية، واضغط لتطبيقه على اللانشر بالكامل:")
        val modes = listOf(
            Triple("default", "✨ الوضع الافتراضي الأصلي", "يُعيد كافة إعدادات المظهر والألوان والساعة والبطاقة والأشرطة لتصميم اللانشر المتوازن"),
            Triple("oled_royal", "👑 الوضع الليلي الملكي (OLED)", "سواد OLED نقي (#000000) + نظام الذهب الملكي الفاخر (#D4AF37) في الإطارات والساعة"),
            Triple("cinematic", "🎬 الوضع السينمائي الشفاف", "خلفية طبيعية مشرقة + بطاقة زجاجية عالية الشفافية + ساعة بخط أميري + شريط مدمج"),
            Triple("family_bright", "☀️ الوضع العائلي المشرق", "خطوط عريضة واضحة + تباين عالٍ للقراءة من بعيد + كبسولة أذكار مشرقة مضيئة"),
            Triple("minimal_focus", "🧘 وضع التركيز والبساطة", "واجهة هادئة تخفي البطاقة والأشرطة الثانوية وتُبرز الساعة والطقس والتطبيقات فقط")
        )
        modes.forEach { (id, title, desc) ->
            val selected = id == activePreset
            val card = LinearLayout(this).apply {
                tag = "mode:$id"
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                val accentForMode = when (id) {
                    "oled_royal" -> Color.parseColor("#D4AF37")
                    "cinematic" -> Color.parseColor("#38BDF8")
                    "family_bright" -> Color.parseColor("#FDE047")
                    "minimal_focus" -> Color.parseColor("#CBD5E1")
                    else -> accentColor
                }
                fun applyStyle(focused: Boolean) {
                    val mr = Color.red(accentForMode); val mg = Color.green(accentForMode); val mb = Color.blue(accentForMode)
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(when {
                            focused -> Color.argb(210, (mr * 0.28f + 16).toInt(), (mg * 0.28f + 22).toInt(), (mb * 0.28f + 36).toInt())
                            selected -> Color.argb(175, (mr * 0.2f + 14).toInt(), (mg * 0.2f + 20).toInt(), (mb * 0.2f + 32).toInt())
                            else -> Color.argb(130, 16, 23, 38)
                        })
                        setStroke(dp(if (focused || selected) 2 else 1), if (focused) accentForMode else if (selected) Color.argb(185, mr, mg, mb) else Color.argb(70, 255, 255, 255))
                    }
                }
                applyStyle(false)
                setOnFocusChangeListener { _, f ->
                    applyStyle(f)
                    if (f) {
                        hoveredThemeModeId = id
                        lastSmartPreviewSig = ""
                        scheduleLivePreviewRefresh(0L)
                    }
                }
                setOnClickListener { applyThemePreset(id) }
            }
            val txtCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            txtCol.addView(TextView(this).apply {
                text = title
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (id == "oled_royal") Color.parseColor("#F5D77F") else Color.WHITE)
            })
            txtCol.addView(TextView(this).apply {
                text = desc
                textSize = 10.8f
                setTextColor(Color.argb(200, 203, 213, 225))
                setPadding(0, dp(3), 0, 0)
            })
            card.addView(txtCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) })
            card.addView(TextView(this).apply {
                text = if (selected) "✓ مُطبّق" else "تطبيق"
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (selected) Color.parseColor("#0F172A") else Color.WHITE)
                setPadding(dp(11), dp(5), dp(11), dp(5))
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(if (selected) accentColor else Color.argb(85, 255, 255, 255))
                }
            })
            detailContainer.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        }
    }

    private fun applyThemePreset(presetId: String) {
        val updates = LinkedHashMap<String, Any?>()
        updates[SettingsStore.KEY_ACTIVE_THEME_PRESET] = presetId
        updates[SettingsStore.KEY_RESOLVEDACCENTRGB] = null
        val label: String
        when (presetId) {
            "default" -> {
                label = "الوضع الافتراضي الأصلي"
                updates[SettingsStore.KEY_THEMECOLORMODE] = "adaptive"
                updates[SettingsStore.KEY_PAGEBGTHEME] = "adaptive"
                updates[SettingsStore.KEY_PAGEBGCUSTOMHEX] = "#0e1524"
                updates[SettingsStore.KEY_WALLPAPERIDX] = 0
                updates[SettingsStore.KEY_SCREENDIM] = 0.0f
                updates[SettingsStore.KEY_CARDALPHA] = 0.50f
                updates[SettingsStore.KEY_CARDGLASSMODE] = true
                updates[SettingsStore.KEY_CARDGLOW] = 0.25f
                updates[SettingsStore.KEY_SHOWMAINCARD] = true
                updates[SettingsStore.KEY_SHOWTICKERBAR] = true
                updates[SettingsStore.KEY_SHOWCOMPACTBAR] = true
                updates[SettingsStore.KEY_SHOWTOPWEATHER] = true
                updates[SettingsStore.KEY_SHOW_SMART_GREETING] = true
                updates[SettingsStore.KEY_CLOCKSTYLE] = "classic"
                updates[SettingsStore.KEY_CLOCKADAPTIVECOLOR] = false
                updates[SettingsStore.KEY_TOPBARSCALE] = 1.0f
                updates[SettingsStore.KEY_TOPBARALPHA] = 0.78f
                updates[SettingsStore.KEY_ADHKARALPHA] = 0.78f
                updates[SettingsStore.KEY_FONTSCALE] = 1.0f
                updates[SettingsStore.KEY_FONTWEIGHTMODE] = 400
                updates[SettingsStore.KEY_DOCKGLOWINTENSITY] = 0.72f
            }
            "oled_royal" -> {
                label = "الوضع الليلي الملكي (OLED)"
                updates[SettingsStore.KEY_THEMECOLORMODE] = "custom"
                updates[SettingsStore.KEY_CUSTOMCOLORHEX] = "#D4AF37"
                updates[SettingsStore.KEY_PAGEBGTHEME] = "custom"
                updates[SettingsStore.KEY_PAGEBGCUSTOMHEX] = "#000000"
                updates[SettingsStore.KEY_SCREENDIM] = 0.28f
                updates[SettingsStore.KEY_CARDALPHA] = 0.62f
                updates[SettingsStore.KEY_CARDGLASSMODE] = true
                updates[SettingsStore.KEY_CARDGLOW] = 1.0f
                updates[SettingsStore.KEY_DOCKGLOWINTENSITY] = 1.0f
                updates[SettingsStore.KEY_SHOWMAINCARD] = true
                updates[SettingsStore.KEY_SHOWTICKERBAR] = true
                updates[SettingsStore.KEY_SHOWCOMPACTBAR] = true
                updates[SettingsStore.KEY_CLOCKSTYLE] = "amiri"
                updates[SettingsStore.KEY_CLOCKADAPTIVECOLOR] = true
                updates[SettingsStore.KEY_TOPBARALPHA] = 0.72f
                updates[SettingsStore.KEY_ADHKARALPHA] = 0.85f
                updates[SettingsStore.KEY_FONTSCALE] = 1.02f
                updates[SettingsStore.KEY_FONTWEIGHTMODE] = 500
                updates[SettingsStore.KEY_SCREENSAVEROLEDPROTECTION] = true
            }
            "cinematic" -> {
                label = "الوضع السينمائي الشفاف"
                updates[SettingsStore.KEY_THEMECOLORMODE] = "adaptive"
                updates[SettingsStore.KEY_PAGEBGTHEME] = "adaptive"
                updates[SettingsStore.KEY_WALLPAPERIDX] = 0
                updates[SettingsStore.KEY_CARDALPHA] = 0.24f
                updates[SettingsStore.KEY_CARDGLASSMODE] = true
                updates[SettingsStore.KEY_CARDGLOW] = 0.45f
                updates[SettingsStore.KEY_CLOCKSTYLE] = "amiri"
                updates[SettingsStore.KEY_CLOCKADAPTIVECOLOR] = false
                updates[SettingsStore.KEY_TOPBARSCALE] = 0.90f
                updates[SettingsStore.KEY_TOPBARALPHA] = 0.38f
                updates[SettingsStore.KEY_SCREENDIM] = 0.0f
                updates[SettingsStore.KEY_SHOWMAINCARD] = true
                updates[SettingsStore.KEY_SHOWTICKERBAR] = true
                updates[SettingsStore.KEY_SHOWCOMPACTBAR] = true
                updates[SettingsStore.KEY_ADHKARALPHA] = 0.55f
                updates[SettingsStore.KEY_FONTSCALE] = 0.98f
                updates[SettingsStore.KEY_FONTWEIGHTMODE] = 400
            }
            "family_bright" -> {
                label = "الوضع العائلي المشرق"
                updates[SettingsStore.KEY_THEMECOLORMODE] = "custom"
                updates[SettingsStore.KEY_CUSTOMCOLORHEX] = "#0EA5E9"
                updates[SettingsStore.KEY_PAGEBGTHEME] = "adaptive"
                updates[SettingsStore.KEY_FONTSCALE] = 1.18f
                updates[SettingsStore.KEY_FONTWEIGHTMODE] = 700
                updates[SettingsStore.KEY_ADHKARALPHA] = 0.96f
                updates[SettingsStore.KEY_CARDALPHA] = 0.86f
                updates[SettingsStore.KEY_CARDGLOW] = 0.5f
                updates[SettingsStore.KEY_SCREENDIM] = 0.0f
                updates[SettingsStore.KEY_CLOCKSTYLE] = "classic"
                updates[SettingsStore.KEY_CLOCKADAPTIVECOLOR] = false
                updates[SettingsStore.KEY_TOPBARSCALE] = 1.04f
                updates[SettingsStore.KEY_TOPBARALPHA] = 0.92f
                updates[SettingsStore.KEY_SHOWMAINCARD] = true
                updates[SettingsStore.KEY_SHOWTICKERBAR] = true
                updates[SettingsStore.KEY_SHOWCOMPACTBAR] = true
                updates[SettingsStore.KEY_SHOW_SMART_GREETING] = true
                updates[SettingsStore.KEY_KIDS_SHOW_IN_APPSGRID] = true
            }
            "minimal_focus" -> {
                label = "وضع التركيز والبساطة"
                updates[SettingsStore.KEY_THEMECOLORMODE] = "custom"
                updates[SettingsStore.KEY_CUSTOMCOLORHEX] = "#CBD5E1"
                updates[SettingsStore.KEY_PAGEBGTHEME] = "dark"
                updates[SettingsStore.KEY_SHOWMAINCARD] = false
                updates[SettingsStore.KEY_SHOWTICKERBAR] = false
                updates[SettingsStore.KEY_SHOWCOMPACTBAR] = false
                updates[SettingsStore.KEY_SHOWTOPWEATHER] = true
                updates[SettingsStore.KEY_SHOW_SMART_GREETING] = true
                updates[SettingsStore.KEY_CLOCKSTYLE] = "arabic-thin"
                updates[SettingsStore.KEY_CLOCKADAPTIVECOLOR] = false
                updates[SettingsStore.KEY_TOPBARSCALE] = 0.92f
                updates[SettingsStore.KEY_TOPBARALPHA] = 0.36f
                updates[SettingsStore.KEY_SCREENDIM] = 0.08f
                updates[SettingsStore.KEY_FONTSCALE] = 1.0f
                updates[SettingsStore.KEY_FONTWEIGHTMODE] = 300
            }
            else -> return
        }
        SettingsStore.updatePrefs(this, updates, broadcast = false)
        markSessionDirty(updates.keys)
        hoveredThemeModeId = presetId
        lastSmartPreviewSig = ""
        updateLivePreview()
        rerenderKeepFocus("mode:$presetId")
        Toast.makeText(this, "✓ تم تطبيق $label", Toast.LENGTH_SHORT).show()
    }

    private var activeAddonSubTab: String = "kids"
    private var addonUpdateCache: Map<String, com.wael.tvlauncher.updater.AppUpdater.AddonUpdateResult> = emptyMap()
    private var addonUpdateCheckedMs: Long = 0L

    private fun renderKidsCornerSection(sp: SharedPreferences) {
        val now = System.currentTimeMillis()
        if (now - addonUpdateCheckedMs > 60_000L) {
            addonUpdateCheckedMs = now
            com.wael.tvlauncher.updater.AppUpdater.checkAddonUpdatesAsync(this) { results ->
                if (!isFinishing && !isDestroyed) {
                    addonUpdateCache = results
                    if (activeSectionId == "kids") rerenderKeepFocus("addon_tab:$activeAddonSubTab")
                }
            }
        }

        val addons = com.wael.tvlauncher.updater.AppUpdater.ADDONS
        if (addons.none { it.id == activeAddonSubTab }) activeAddonSubTab = addons.first().id

        val tabRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        addons.forEach { spec ->
            val selected = spec.id == activeAddonSubTab
            val installed = try { packageManager.getPackageInfo(spec.pkg, 0); true } catch (_: Throwable) { false }
            val upd = addonUpdateCache[spec.id]
            val badge = when {
                upd?.hasUpdate == true -> "⬆ "
                installed -> "✓ "
                else -> ""
            }
            val btn = makeActionBtn(
                "$badge${spec.title}",
                focusTag = "addon_tab:${spec.id}"
            ) {
                activeAddonSubTab = spec.id
                rerenderKeepFocus("addon_tab:${spec.id}")
            }
            if (selected) {
                btn.background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(accentColor)
                }
                btn.setTextColor(Color.rgb(15, 23, 42))
            }
            tabRow.addView(btn)
        }
        detailContainer.addView(tabRow)

        val spec = addons.firstOrNull { it.id == activeAddonSubTab } ?: addons.first()
        val installed = try { packageManager.getPackageInfo(spec.pkg, 0); true } catch (_: Throwable) { false }
        val upd = addonUpdateCache[spec.id]
        val statusLine = when {
            upd?.hasUpdate == true -> "⬆ تحديث متاح! الإصدار المثبّت: v${upd.installedVersionName} ← الجديد: ${upd.remoteVersionName}\n"
            installed -> "✅ الإضافة مثبتة على الجهاز (${if (!upd?.installedVersionName.isNullOrBlank()) "v${upd?.installedVersionName}" else "أحدث إصدار"}).\n"
            else -> "⬇️ الإضافة غير مثبتة بعد — تظهر بألوان هادئة في شبكة التطبيقات وتتلوّن تدريجياً أثناء التحميل.\n"
        }
        addInfoCard(
            "${spec.title} (${spec.apkFileName})",
            statusLine + spec.description
        )
        addToggleRow("إظهار «${spec.title}» في شبكة التطبيقات", spec.showKey, true)

        if (installed) {
            when (spec.id) {
                "kids" -> {
                    val stars = SettingsStore.getIntSafely(sp, SettingsStore.KEY_KIDS_STARS, 0)
                    addToggleRow("تفعيل قفل الحماية الأبوية", SettingsStore.KEY_KIDS_PARENTAL_LOCK, false)
                    addStepperRow("مؤقت الراحة للأطفال (دقيقة)", SettingsStore.KEY_KIDS_TIMER_MINUTES, 30, 5, 120, 5)
                    addInfoCard("نجوم التشجيع", "الرصيد الحالي: $stars نجمة ذهبية")
                    addChoiceChips(
                        "طريقة عرض الصفحات في اقرأ لي يا ماما",
                        listOf("full" to "الوضع الكامل (الافتراضي)", "reading" to "وضع القراءة المكبّرة (عريض قابل للتمرير)"),
                        SettingsStore.getStringSafely(sp, SettingsStore.KEY_KIDS_ARCHIVE_DISPLAY_MODE, "full")
                    ) { savePref(SettingsStore.KEY_KIDS_ARCHIVE_DISPLAY_MODE, it) }
                    val kRow = newFlowRow(hGapDp = 6, vGapDp = 5)
                    kRow.addView(makeActionBtn("تصفير النجوم", focusTag = "kids:resetStars") {
                        confirmResetKidsStars(stars)
                    })
                    detailContainer.addView(kRow)
                }
                "livewallpapers" -> {
                    addChoiceChips(
                        "مصدر الخلفيات الحية",
                        listOf("fireplace" to "مدفأة حطب", "rain" to "مطر في الغابة", "waterfall" to "شلالات وأنهار", "ocean" to "أمواج المحيط", "forest" to "غابات وجبال", "space" to "NASA فضاء"),
                        SettingsStore.getStringSafely(sp, SettingsStore.KEY_LIVEWP_SOURCE, "fireplace")
                    ) { savePref(SettingsStore.KEY_LIVEWP_SOURCE, it) }
                    addChoiceChips(
                        "الصوت المرافق",
                        listOf("none" to "بدون صوت", "rain" to "مطر", "ocean" to "أمواج", "fire" to "نار دافئة"),
                        SettingsStore.getStringSafely(sp, SettingsStore.KEY_LIVEWP_SOUND, "none")
                    ) { savePref(SettingsStore.KEY_LIVEWP_SOUND, it) }
                    addChoiceChips(
                        "التبديل التلقائي بين الخلفيات",
                        listOf("0" to "إيقاف", "5" to "كل 5 دقائق", "15" to "كل 15 دقيقة", "30" to "كل 30 دقيقة"),
                        SettingsStore.getIntSafely(sp, SettingsStore.KEY_LIVEWP_ROTATE_MIN, 0).toString()
                    ) { savePref(SettingsStore.KEY_LIVEWP_ROTATE_MIN, it.toIntOrNull() ?: 0) }
                    addStepperRow("مؤقت إيقاف الخلفية الحية (دقيقة)", SettingsStore.KEY_LIVEWP_TIMER_MIN, 0, 0, 180, 15)
                    addToggleRow("استخدام كخلفية حية للشاشة الرئيسية", SettingsStore.KEY_LIVEWP_HOME_ENABLED, false)
                    addToggleRow("استخدام كشاشة توقف ذكية", SettingsStore.KEY_LIVEWP_SCREENSAVER_ENABLED, false)
                    addStepperRow("مهلة شاشة التوقف (دقيقة)", SettingsStore.KEY_LIVEWP_SCREENSAVER_MIN, 10, 5, 15, 5)
                }
            }
        }

        if (spec.id == "livewallpapers") {
            val aerialInstalled = try { packageManager.getPackageInfo("com.neilturner.aerialviews", 0); true } catch (_: Throwable) { false }
            addInfoCard(
                "شاشة التوقف العالمية Aerial Views (4K)",
                if (aerialInstalled) {
                    "✅ تطبيق Aerial Views 4K مثبّت على الجهاز — يمكنك فتحه مباشرة أو تعيينه كشاشة توقف التلفاز الافتراضية."
                } else {
                    "⬇️ ثبّت تطبيق Aerial Views المفتوح المصدر مباشرة من GitHub الرسمي للحصول على مشاهد 4K التلفزيونية السينمائية كشاشة توقف."
                }
            )
            val aerialRow = newFlowRow(hGapDp = 6, vGapDp = 5)
            aerialRow.addView(
                makeActionBtn(
                    if (aerialInstalled) "🚀 فتح / تعيين Aerial Views الرسمي (4K)" else "⬇️ تثبيت Aerial Views الرسمي (شاشة توقف 4K)",
                    focusTag = "addon:aerialViews"
                ) {
                    handleAerialViewsAction(aerialInstalled)
                }
            )
            detailContainer.addView(aerialRow)
        }

        val openRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        if (installed) {
            openRow.addView(makeActionBtn("🚀 فتح ${spec.title}", focusTag = "addon:open:${spec.id}") {
                val launch = packageManager.getLaunchIntentForPackage(spec.pkg)
                    ?: packageManager.getLeanbackLaunchIntentForPackage(spec.pkg)
                if (launch != null) startActivity(launch)
            })
            val updateLabel = if (upd?.hasUpdate == true) "⬆ تحديث الإضافة الآن (${upd.remoteVersionName})" else "🔄 فحص / إعادة تثبيت الإضافة"
            val updateBtn = makeActionBtn(updateLabel, focusTag = "addon:update:${spec.id}") {
                com.wael.tvlauncher.updater.AppUpdater.installAddon(this, spec.apkFileName, spec.title, accentColor)
            }
            if (upd?.hasUpdate == true) {
                updateBtn.background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(Color.parseColor("#16A34A")) }
                updateBtn.setTextColor(Color.WHITE)
            }
            openRow.addView(updateBtn)
            openRow.addView(makeActionBtn("🗑️ إلغاء التثبيت", focusTag = "addon:uninstall:${spec.id}") {
                try {
                    val before = try { packageManager.getPackageInfo(spec.pkg, 0); true } catch (_: Throwable) { false }
                    startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${spec.pkg}")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                    val h = android.os.Handler(android.os.Looper.getMainLooper())
                    val r = object : Runnable {
                        override fun run() {
                            val after = try { packageManager.getPackageInfo(spec.pkg, 0); true } catch (_: Throwable) { false }
                            if (after != before || !after) {
                                rerenderKeepFocus("addon_tab:$activeAddonSubTab")
                            } else {
                                h.postDelayed(this, 500)
                            }
                        }
                    }
                    h.postDelayed(r, 1000)
                } catch (_: Throwable) { }
            })
        } else {
            openRow.addView(makeActionBtn("⬇️ تثبيت الإضافة الآن من GitHub", focusTag = "addon:install:${spec.id}") {
                com.wael.tvlauncher.updater.AppUpdater.installAddon(this, spec.apkFileName, spec.title, accentColor)
            })
        }
        openRow.addView(makeActionBtn("🔍 فحص تحديثات الإضافات", focusTag = "addon:checkAll") {
            addonUpdateCheckedMs = 0L
            Toast.makeText(this, "جارٍ مقارنة إصدارات الإضافات مع GitHub...", Toast.LENGTH_SHORT).show()
            rerenderKeepFocus("addon:checkAll")
        })
        openRow.addView(makeActionBtn("📱 فتح شبكة التطبيقات", focusTag = "addon:grid") {
            startActivity(Intent(this, AppsGridActivity::class.java).putExtra("accentColor", accentColor))
        })
        detailContainer.addView(openRow)
        val uninstallAllRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        uninstallAllRow.addView(makeActionBtn("🗑️ إلغاء تثبيت اللانشر وجميع الإضافات المرتبطة", focusTag = "addon:uninstallAll") {
            android.app.AlertDialog.Builder(this)
                .setTitle("إلغاء تثبيت اللانشر")
                .setMessage("سيتم إلغاء تثبيت جميع الإضافات ثم اللانشر. متابعة؟")
                .setPositiveButton("نعم") { _, _ ->
                    val pkgs = listOf("com.wael.tvlauncher.kids", "com.wael.tvlauncher.islamic", "com.wael.tvlauncher.livewallpapers", "com.wael.tvlauncher.cleaner", "com.wael.tvlauncher")
                    for (pkg in pkgs) {
                        try { startActivity(android.content.Intent(android.content.Intent.ACTION_DELETE, android.net.Uri.parse("package:$pkg")).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }) } catch (_: Throwable) { }
                    }
                }
                .setNegativeButton("إلغاء", null)
                .show()
        })
        detailContainer.addView(uninstallAllRow)
    }

    private fun handleAerialViewsAction(installed: Boolean) {
        val aerialPkg = "com.neilturner.aerialviews"
        if (installed) {
            android.app.AlertDialog.Builder(this)
                .setTitle("🎬 Aerial Views 4K")
                .setMessage("اختر فتح تطبيق Aerial Views مباشرة أو الانتقال إلى إعدادات شاشة التوقف (Screen Saver) في التلفاز:")
                .setPositiveButton("🚀 فتح Aerial Views") { _, _ ->
                    val launch = packageManager.getLaunchIntentForPackage(aerialPkg)
                        ?: packageManager.getLeanbackLaunchIntentForPackage(aerialPkg)
                    if (launch != null) {
                        startActivity(launch)
                    } else {
                        openTvDreamSettings()
                    }
                }
                .setNeutralButton("⚙️ إعدادات شاشة التوقف") { _, _ ->
                    openTvDreamSettings()
                }
                .setNegativeButton("إغلاق", null)
                .show()
            return
        }

        Toast.makeText(this, "جارٍ جلب أحدث نسخة رسمية من Aerial Views على GitHub...", Toast.LENGTH_SHORT).show()
        Thread {
            var assetName = "aerial-views-1.9.1.apk"
            var dlUrl = "https://github.com/theothernt/AerialViews/releases/download/1.9.1/aerial-views-1.9.1.apk"
            var tag = "1.9.1"
            var conn: HttpURLConnection? = null
            try {
                conn = (URL("https://api.github.com/repos/theothernt/AerialViews/releases/latest").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "WaelOriginalLauncher/1.0")
                }
                if (conn.responseCode in 200..299) {
                    val obj = JSONObject(conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() })
                    val t = obj.optString("tag_name", "").trim()
                    if (t.isNotBlank()) tag = t
                    val assets = obj.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val a = assets.optJSONObject(i) ?: continue
                            val nm = a.optString("name", "").trim()
                            val url = a.optString("browser_download_url", "").trim()
                            if (nm.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                                assetName = nm
                                dlUrl = url
                                break
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try { conn?.disconnect() } catch (_: Throwable) { }
            }
            val info = AppUpdater.UpdateInfo(
                buildNumber = 1,
                versionName = if (tag.startsWith("v", true)) tag else "v$tag",
                assetName = assetName,
                downloadUrl = dlUrl,
                notes = "Aerial Views 4K Screensaver"
            )
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    AppUpdater.startDownloadAndInstall(this, info, accentColor)
                }
            }
        }.start()
    }

    private fun openTvDreamSettings() {
        for (action in listOf(Settings.ACTION_DREAM_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)) {
            try {
                startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Throwable) { }
        }
    }

    private fun showSettingsSleepModeDialog() {
        val sp = SettingsStore.prefs(this)
        val durations = listOf(15, 30, 45, 60, 90, 120)
        var selectedMin = 30
        var selectedAudioId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SLEEP_AUDIO_ID, "quran_radio")

        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(246, 14, 21, 36))
                setStroke(dp(1), Color.argb(160, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
        }
        val remNow = SleepModeManager.remainingMinutes()
        root.addView(TextView(this).apply {
            text = "🌙 وضع النوم الهادئ"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = if (remNow > 0) "المؤقت نشط الآن — متبقي حوالي $remNow دقيقة" else "يُخفَّض صوت النظام الفعلي وتُعتم الشاشة تدريجياً ثم تنطفئ تلقائياً"
            textSize = 12.5f
            setTextColor(Color.rgb(203, 213, 225))
            setPadding(0, dp(4), 0, dp(10))
        })

        val durRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        val durBtns = mutableListOf<TextView>()
        durations.forEach { m ->
            val b = makeActionBtn("$m دقيقة", focusTag = "sleep:dur:$m") {
                selectedMin = m
                durBtns.forEachIndexed { idx, tv ->
                    val act = durations[idx] == selectedMin
                    tv.background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(if (act) accentColor else Color.argb(130, 30, 41, 59))
                    }
                    tv.setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                }
            }
            if (m == selectedMin) {
                b.background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(accentColor) }
                b.setTextColor(Color.rgb(15, 23, 42))
            }
            durBtns.add(b)
            durRow.addView(b)
        }
        root.addView(durRow)

        root.addView(TextView(this).apply {
            text = "الصوت الهادئ المرافق:"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, dp(12), 0, dp(6))
        })
        val audioRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        val audioBtns = mutableListOf<TextView>()
        SleepModeManager.AUDIO_OPTIONS.forEach { opt ->
            val b = makeActionBtn(opt.label, focusTag = "sleep:aud:${opt.id}") {
                selectedAudioId = opt.id
                audioBtns.forEachIndexed { idx, tv ->
                    val act = SleepModeManager.AUDIO_OPTIONS[idx].id == selectedAudioId
                    tv.background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(if (act) accentColor else Color.argb(130, 30, 41, 59))
                    }
                    tv.setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                }
            }
            if (opt.id == selectedAudioId) {
                b.background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(accentColor) }
                b.setTextColor(Color.rgb(15, 23, 42))
            }
            audioBtns.add(b)
            audioRow.addView(b)
        }
        root.addView(audioRow)

        val actRow = newFlowRow(hGapDp = 8, vGapDp = 6)
        actRow.setPadding(0, dp(14), 0, 0)
        actRow.addView(makeActionBtn("بدء النوم الهادئ") {
            SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_SLEEP_AUDIO_ID to selectedAudioId), broadcast = false)
            SleepModeManager.start(this, selectedMin, selectedAudioId)
            dlg.dismiss()
            rerenderKeepFocus("home:sleepMode")
            Toast.makeText(this, "تم تفعيل وضع النوم الهادئ لمدة $selectedMin دقيقة", Toast.LENGTH_SHORT).show()
        })
        actRow.addView(makeActionBtn("إيقاف المؤقت") {
            SleepModeManager.stop(this)
            dlg.dismiss()
            rerenderKeepFocus("home:sleepMode")
            Toast.makeText(this, "تم إيقاف مؤقت النوم الهادئ واستعادة الصوت", Toast.LENGTH_SHORT).show()
        })
        actRow.addView(makeActionBtn("إغلاق") { dlg.dismiss() })
        root.addView(actRow)
        dlg.setContentView(root)
        dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.62f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    private fun showSettingsFamilyProfilesDialog() {
        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(246, 14, 21, 36))
                setStroke(dp(1), Color.argb(160, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
        }
        fun rebuild() {
            box.removeAllViews()
            val profiles = SettingsStore.getFamilyProfiles(this)
            val activeId = SettingsStore.getActiveProfile(this).id
            box.addView(TextView(this).apply {
                text = "👤 الملفات الشخصية للعائلة"
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(10))
            })
            profiles.forEach { prof ->
                val isAct = prof.id == activeId
                val r = newFlowRow(hGapDp = 6, vGapDp = 4)
                r.addView(makeActionBtn((if (isAct) "✓ " else "") + "${prof.icon} ${prof.name} — التحية: ${prof.greetingName}") {
                    SettingsStore.setActiveProfile(this, prof.id)
                    dlg.dismiss()
                    rerenderKeepFocus("home:familyProfiles")
                    Toast.makeText(this, "تم التبديل إلى ${prof.name}", Toast.LENGTH_SHORT).show()
                })
                if (prof.id != "main") {
                    r.addView(makeActionBtn("حذف") {
                        SettingsStore.deleteFamilyProfile(this, prof.id)
                        rebuild()
                    })
                }
                box.addView(r)
            }
            val actRow = newFlowRow(hGapDp = 8, vGapDp = 5)
            actRow.setPadding(0, dp(12), 0, 0)
            actRow.addView(makeActionBtn("+ ملف جديد") {
                val inputBox = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(dp(20), dp(14), dp(20), dp(10))
                }
                val nameIn = android.widget.EditText(this).apply { hint = "اسم الملف (مثال: غرفة المعيشة)"; setSingleLine(true) }
                val greetIn = android.widget.EditText(this).apply { hint = "الاسم في التحية الذكية"; setSingleLine(true) }
                inputBox.addView(nameIn)
                inputBox.addView(greetIn)
                android.app.AlertDialog.Builder(this)
                    .setTitle("إنشاء ملف عائلي جديد")
                    .setView(inputBox)
                    .setNegativeButton("إلغاء", null)
                    .setPositiveButton("حفظ") { _, _ ->
                        val name = nameIn.text?.toString()?.trim().orEmpty()
                        if (name.isEmpty()) return@setPositiveButton
                        val greet = greetIn.text?.toString()?.trim().orEmpty().ifBlank { name }
                        SettingsStore.saveFamilyProfile(
                            this,
                            SettingsStore.FamilyProfile(
                                id = "prof_${System.currentTimeMillis()}",
                                name = name,
                                greetingName = greet,
                                icon = "🏠",
                                dockFavorites = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_DOCKFAVORITES, ""),
                                showMainCard = true
                            )
                        )
                        rebuild()
                    }
                    .show()
            })
            actRow.addView(makeActionBtn("إغلاق") { dlg.dismiss() })
            box.addView(actRow)
        }
        rebuild()
        dlg.setContentView(box)
        dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.60f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    private fun confirmResetKidsStars(stars: Int) {
        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(16))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(242, 18, 25, 42))
                setStroke(dp(1), Color.argb(140, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            addView(TextView(context).apply {
                text = "تصفير نجوم واحة الأطفال؟"
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = "سيتم مسح $stars نجمة ذهبية مكتسبة حالياً. هل أنت متأكد؟"
                textSize = 12.5f
                setTextColor(Color.argb(215, 226, 232, 240))
                setPadding(0, dp(8), 0, dp(14))
            })
            val row = newFlowRow(hGapDp = 8, vGapDp = 6)
            row.addView(makeActionBtn("نعم، تصفير") {
                savePref(SettingsStore.KEY_KIDS_STARS, 0)
                lastSmartPreviewSig = ""
                dlg.dismiss()
                rerenderKeepFocus("kids:resetStars")
                Toast.makeText(this@SettingsActivity, "تم تصفير عدّاد النجوم", Toast.LENGTH_SHORT).show()
            })
            row.addView(makeActionBtn("إلغاء") { dlg.dismiss() })
            addView(row)
        }
        dlg.setContentView(box)
        dlg.show()
    }

    // ---------------------------------------------------------------------------------------------
    // 13. NOTIFICATIONS
    // ---------------------------------------------------------------------------------------------
    private fun renderNotificationsSection(sp: SharedPreferences) {
        addSectionTitle("شكل إشعارات التذكير وتجربتها الحية")
        val curRemStyle = OverlayDesignBuilder.getSelectedReminderStyle(this)
        addChoiceChips(
            "تصميم إشعارات التذكير (3 أشكال — بدون أزرار)",
            OverlayDesignBuilder.REMINDER_STYLES,
            curRemStyle
        ) {
            savePref(SettingsStore.KEY_REMINDEROVERLAYSTYLE, it)
        }
        val remPreviewRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        remPreviewRow.addView(makeActionBtn("✨ تجربة إشعارات التذكير", focusTag = "ntf:preview") {
            showLiveOverlayPreview(isReminder = true)
        })
        detailContainer.addView(remPreviewRow)

        addSectionTitle("فئات الإشعارات")
        addToggleRow("تفعيل الإشعارات الذكية", SettingsStore.KEY_NOTIFICATIONSENABLED, true)
        addToggleRow("تذكير الملاحظات والمهام", SettingsStore.KEY_NOTIFTASKS, true)
        addToggleRow("تنبيه أعياد الميلاد والذكريات", SettingsStore.KEY_NOTIFBIRTHDAYS, true)
        addToggleRow("تنبيه المناسبات الإسلامية", SettingsStore.KEY_NOTIFISLAMIC, true)
        addToggleRow("تنبيه المناسبات الوطنية", SettingsStore.KEY_NOTIFNATIONAL, true)
        addToggleRow("تنبيه المناسبات العالمية", SettingsStore.KEY_NOTIFGLOBAL, true)

        addSectionTitle("التوقيت والتكرار")
        addChoiceChips(
            "التذكير المسبق بالأيام",
            listOf("0" to "نفس اليوم", "1" to "يوم واحد", "2" to "يومان", "3" to "3 أيام", "5" to "5 أيام", "7" to "أسبوع", "14" to "أسبوعان"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFLEADDAYS, 1).toString()
        ) { savePref(SettingsStore.KEY_NOTIFLEADDAYS, it.toIntOrNull() ?: 1) }

        addChoiceChips(
            "التذكير المسبق بالساعات",
            listOf("0" to "بدون", "1" to "1 س", "2" to "2 س", "3" to "3 س", "6" to "6 س", "12" to "12 س"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFLEADHOURS, 0).toString()
        ) { savePref(SettingsStore.KEY_NOTIFLEADHOURS, it.toIntOrNull() ?: 0) }

        addStepperRow("عدد مرات التكرار", SettingsStore.KEY_NOTIFREPEATCOUNT, 2, 1, 5, 1)
        addChoiceChips(
            "الفاصل بين التكرارات (دقيقة)",
            listOf("10" to "10 د", "15" to "15 د", "30" to "30 د", "60" to "ساعة", "120" to "ساعتان"),
            SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFREPEATEVERYMINUTES, 30).toString()
        ) { savePref(SettingsStore.KEY_NOTIFREPEATEVERYMINUTES, it.toIntOrNull() ?: 30) }

        addStepperRow("ساعة التذكير اليومي للمهام (0–23)", SettingsStore.KEY_NOTIFTASKSREMINDERHOUR, 20, 0, 23, 1)

        addSectionTitle("ساعات الهدوء والصوت")
        addToggleRow("تفعيل ساعات الهدوء الليلية", SettingsStore.KEY_NOTIFQUIETENABLED, false)
        addStepperRow("بداية ساعات الهدوء (ساعة 0–23)", SettingsStore.KEY_NOTIFQUIETSTART, 23, 0, 23, 1)
        addStepperRow("نهاية ساعات الهدوء (ساعة 0–23)", SettingsStore.KEY_NOTIFQUIETEND, 7, 0, 23, 1)
        addToggleRow("صوت تنبيه الإشعارات", SettingsStore.KEY_NOTIFSOUND, true)
    }

    // ---------------------------------------------------------------------------------------------
    // 14. DEVICE SETTINGS
    // ---------------------------------------------------------------------------------------------
    private fun renderDeviceSection() {
        val ip = resolveDeviceIp().ifBlank { "غير متصل" }
        val netType = resolveNetworkType()
        val dm = resources.displayMetrics
        addInfoCard(
            "معلومات الجهاز والشبكة",
            "الطراز: ${Build.MANUFACTURER} ${Build.MODEL}  •  Android ${Build.VERSION.RELEASE}\n" +
                "الدقة: ${dm.widthPixels}×${dm.heightPixels}  •  الشبكة: $netType  •  IP: $ip"
        )

        detailContainer.addView(makeRowAction("إعدادات النظام الكاملة", "فتح", focusTag = "dev:sys") {
            launchFirst(
                Intent(Settings.ACTION_SETTINGS),
                Intent("android.settings.SETTINGS"),
                Intent(Settings.ACTION_SETTINGS).setComponent(ComponentName("com.android.tv.settings", "com.android.tv.settings.MainSettings")),
                Intent(Settings.ACTION_SETTINGS).setComponent(ComponentName("com.google.android.tv.settings", "com.google.android.tv.settings.MainSettings"))
            )
        })
        detailContainer.addView(makeRowAction("إعدادات الواي فاي والشبكة", "فتح", focusTag = "dev:wifi") {
            launchFirst(Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS))
        })
        detailContainer.addView(makeRowAction("إعدادات الشاشة والعرض", "فتح", focusTag = "dev:disp") {
            launchFirst(Intent(Settings.ACTION_DISPLAY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
        })
        detailContainer.addView(makeRowAction("إعدادات الصوت والوسائط", "فتح", focusTag = "dev:snd") {
            launchFirst(Intent(Settings.ACTION_SOUND_SETTINGS), Intent(Settings.ACTION_SETTINGS))
        })
        detailContainer.addView(makeRowAction("إعدادات الموقع (GPS)", "فتح", focusTag = "dev:loc") {
            launchFirst(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
        })
        detailContainer.addView(makeRowAction("إدارة التطبيقات المثبتة", "فتح", focusTag = "dev:apps") {
            launchFirst(Intent(Settings.ACTION_APPLICATION_SETTINGS))
        })
        detailContainer.addView(makeRowAction("معلومات تطبيق مِحور TV في النظام", "فتح", focusTag = "dev:own") {
            launchFirst(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })
        detailContainer.addView(makeRowAction("تسريع وتحكم (تنظيف الذاكرة وإغلاق الشاشة)", "فتح", focusTag = "dev:boost") {
            showQuickBoostDialog()
        })
    }

    private fun showQuickBoostDialog() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val mi = android.app.ActivityManager.MemoryInfo()
        try { am?.getMemoryInfo(mi) } catch (_: Throwable) { }
        val totalMb = (mi.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availMb = (mi.availMem / (1024L * 1024L)).coerceAtLeast(0L)
        val usedPct = (((totalMb - availMb) * 100L) / totalMb).toInt().coerceIn(0, 100)
        val stat = try { android.os.StatFs(filesDir.absolutePath) } catch (_: Throwable) { null }
        val freeStorageGb = if (stat != null) String.format(Locale.US, "%.1f GB", (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)) else "—"

        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(244, 14, 21, 36))
                setStroke(dp(1), Color.argb(150, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
        }
        root.addView(TextView(this).apply {
            text = "⚡ التحكم السريع وتسريع الجهاز"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        val infoTv = TextView(this).apply {
            text = "استخدام الذاكرة (RAM): $usedPct%   •   المتاح: $availMb MB من $totalMb MB\nالمساحة الحرة للتخزين: $freeStorageGb"
            textSize = 13.5f
            setTextColor(Color.rgb(203, 213, 225))
            setPadding(0, dp(10), 0, dp(14))
        }
        root.addView(infoTv)

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val boostBtn = Button(this).apply {
            text = "تنظيف وتسريع الجهاز الآن"
            isAllCaps = false
            setTextColor(Color.rgb(15, 23, 42))
            background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(accentColor) }
            setOnClickListener {
                try { System.gc() } catch (_: Throwable) { }
                try {
                    val afterMi = android.app.ActivityManager.MemoryInfo()
                    am?.getMemoryInfo(afterMi)
                    val afterAvail = (afterMi.availMem / (1024L * 1024L)).coerceAtLeast(availMb)
                    val freed = (afterAvail - availMb).coerceAtLeast(0L)
                    val afterPct = (((totalMb - afterAvail) * 100L) / totalMb).toInt().coerceIn(0, 100)
                    infoTv.text = "استخدام الذاكرة (RAM): $afterPct%   •   المتاح: $afterAvail MB من $totalMb MB\nالمساحة الحرة للتخزين: $freeStorageGb"
                    Toast.makeText(this@SettingsActivity, if (freed > 0) "✓ تم تحرير $freed MB وتسريع الأداء" else "✓ الذاكرة محسّنة وتعمل بأفضل سرعة", Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) { }
            }
        }
        val screenOffBtn = Button(this).apply {
            text = "إغلاق الشاشة (Screen Off)"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.85f, accentColor, false)
            setOnClickListener {
                dlg.dismiss()
                enterScreenOff()
            }
        }
        val closeBtn = Button(this).apply {
            text = "إغلاق"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.7f, accentColor, false)
            setOnClickListener { dlg.dismiss() }
        }
        btnRow.addView(boostBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply { marginEnd = dp(8) })
        btnRow.addView(screenOffBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply { marginEnd = dp(8) })
        btnRow.addView(closeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)))
        root.addView(btnRow)
        dlg.setContentView(root)
        dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.56f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    private fun enterScreenOff() {
        try {
            if (com.wael.tvlauncher.RadioService.isPlaying) {
                startService(Intent(this, com.wael.tvlauncher.RadioService::class.java).setAction("STOP"))
            }
        } catch (_: Throwable) { }
        val decor = window.decorView as? ViewGroup ?: return
        val existing = decor.findViewWithTag<View>("screenOffOverlay")
        if (existing != null) {
            existing.visibility = View.VISIBLE
            return
        }
        val overlay = FrameLayout(this).apply {
            tag = "screenOffOverlay"
            setBackgroundColor(Color.BLACK)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { visibility = View.GONE }
            setOnKeyListener { _, _, event ->
                if (event.action == KeyEvent.ACTION_DOWN) { visibility = View.GONE; true } else false
            }
        }
        decor.addView(overlay, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        overlay.requestFocus()
    }

    // ---------------------------------------------------------------------------------------------
    // 15. ADVANCED SETUP
    // ---------------------------------------------------------------------------------------------
    private fun renderSetupSection() {
        val currentHome = try {
            packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        } catch (_: Throwable) { null }
        val isHome = currentHome == packageName
        val dreamOk = ScreensaverLauncher.isDreamActive(this)
        val accOk = com.wael.tvlauncher.setup.FullSetupState.isAccessibilityServiceEnabled(this)
        val canOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(this) else true

        addInfoCard(
            "حالة التكامل مع نظام التلفاز",
            "الشاشة الرئيسية الافتراضية: " + (if (isHome) "✓ مِحور TV" else "غير معيّن بعد") + "\n" +
                "خدمة زر الرئيسية السريع (Accessibility): " + (if (accOk) "✓ مفعّلة" else "غير مفعّلة بعد") + "\n" +
                "شاشة توقف النظام (Dream): " + (if (dreamOk) "✓ مِحور TV" else "غير معيّن بعد") + "\n" +
                "إذن الظهور فوق التطبيقات: " + (if (canOverlay) "✓ مفعّل" else "غير مفعّل")
        )

        detailContainer.addView(makeRowAction("تعيين كتطبيق شاشة رئيسية (Home Launcher)", if (isHome) "✓ نشط" else "طلب التعيين", focusTag = "stp:home") {
            requestDefaultHomeRole()
        })
        detailContainer.addView(makeRowAction("تعيين / مراجعة شاشة التوقف في النظام", if (dreamOk) "✓ نشط" else "فتح الإعدادات", focusTag = "stp:dream") {
            ScreensaverLauncher.openDreamSettings(this)
        })
        detailContainer.addView(makeRowAction("معالج الإعداد الكامل الآمن (بدون تعطيل لانشر النظام)", "تشغيل المعالج", focusTag = "stp:adb") {
            startActivity(Intent(this, SetupActivity::class.java).putExtra("undo", false))
        })
        detailContainer.addView(makeRowAction("التراجع واستعادة إعدادات اللانشر السابقة (Undo)", "تراجع ↺", focusTag = "stp:undo") {
            startActivity(Intent(this, SetupActivity::class.java).putExtra("undo", true))
        })
        detailContainer.addView(makeRowAction("إذن الظهور فوق التطبيقات (Overlay)", if (canOverlay) "✓ مفعّل" else "فتح الإذن", focusTag = "stp:overlay") {
            launchFirst(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        })
        detailContainer.addView(makeRowAction("تفعيل زر الرئيسية السريع (Accessibility — آمن 100%)", if (accOk) "✓ مفعّل" else "فتح الإعدادات", focusTag = "stp:acc") {
            launchFirst(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
        })
        detailContainer.addView(makeRowAction("إعادة تشغيل جولة الترحيب (Onboarding)", "تشغيل", focusTag = "stp:onb") {
            startActivity(Intent(this, OnboardingActivity::class.java).putExtra("accentColor", accentColor))
            finish()
        })

        addSectionTitle("التحديث التلقائي الذكي (GitHub Releases)")
        val installedVer = AppUpdater.getInstalledVersionName(this)
        val pendingUpdate = AppUpdater.getAvailableUpdate(this)
        val statusBody = buildString {
            append("الإصدار الحالي: ").append(installedVer)
            append("\nالمستودع: ").append(AppUpdater.REPO_OWNER).append("/").append(AppUpdater.REPO_NAME)
            if (pendingUpdate != null) {
                append("\n⬆️ تحديث جديد متاح: ").append(pendingUpdate.versionName).append(" (").append(pendingUpdate.assetName).append(")")
            } else if (updateStatusText.isNotBlank()) {
                append("\n").append(updateStatusText)
            }
        }
        addInfoCard("حالة تحديثات اللانشر", statusBody)
        addToggleRow("التحقق التلقائي من التحديثات", SettingsStore.KEY_AUTO_UPDATE_CHECK, true)
        detailContainer.addView(makeRowAction("التحقق من التحديثات الآن", if (pendingUpdate != null) "تثبيت ${pendingUpdate.versionName} ⬆️" else "فحص الآن", focusTag = "stp:update") {
            if (pendingUpdate != null) {
                AppUpdater.showUpdateDialog(this, pendingUpdate, accentColor)
            } else {
                updateStatusText = "جاري البحث عن أحدث إصدار على GitHub..."
                rerenderKeepFocus("stp:update")
                AppUpdater.checkNow(this, manual = true, onComplete = { info, msg ->
                    updateStatusText = msg
                    if (!isFinishing && !isDestroyed) {
                        if (info != null) {
                            rerenderKeepFocus("stp:update")
                            AppUpdater.showUpdateDialog(this, info, accentColor)
                        } else if (openedSectionId == "setup") {
                            rerenderKeepFocus("stp:update")
                        }
                    }
                })
            }
        })
    }

    // ---------------------------------------------------------------------------------------------
    // 16. BACKUP & MAINTENANCE
    // ---------------------------------------------------------------------------------------------
    private fun renderBackupSection(sp: SharedPreferences) {
        val file = File(filesDir, "launcher_state.json")
        val sizeKb = if (file.exists()) (file.length() / 1024.0).let { String.format(Locale.US, "%.1f KB", it) } else "غير منشأ"
        addInfoCard("ملف الذاكرة الدائمة (launcher_state.json)", "الحجم: $sizeKb   •   عدد الإعدادات المحفوظة: ${sp.all.size}")

        if (backupStatusText.isNotBlank()) addInfoCard("حالة النسخ والاستيراد", backupStatusText)
        if (selfCheckSummary.isNotBlank()) addInfoCard("نتيجة الفحص الذاتي", selfCheckSummary)

        detailContainer.addView(makeRowAction("حفظ فوري للذاكرة الدائمة الآن", "حفظ الآن", focusTag = "bkp:save") {
            SettingsStore.savePersistentState(this)
            backupStatusText = "✓ تم حفظ كافة الإعدادات في الذاكرة الدائمة بنجاح"
            rerenderKeepFocus("bkp:save")
        })
        detailContainer.addView(makeRowAction("تصدير نسخة احتياطية JSON خارجية", "تصدير", focusTag = "bkp:export") {
            try {
                SettingsStore.savePersistentState(this)
                val extDir = getExternalFilesDir(null) ?: filesDir
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val outFile = File(extDir, "mihwar_backup_$stamp.json")
                if (file.exists()) file.copyTo(outFile, overwrite = true)
                backupStatusText = "✓ تم التصدير إلى:\n${outFile.absolutePath}"
            } catch (e: Throwable) {
                backupStatusText = "تعذر التصدير: ${e.message}"
            }
            rerenderKeepFocus("bkp:export")
        })
        detailContainer.addView(makeRowAction("استيراد نسخة احتياطية (لصق JSON أو آخر ملف)", "استيراد", focusTag = "bkp:import") {
            val extDir = getExternalFilesDir(null) ?: filesDir
            val latest = extDir.listFiles { _, name -> name.startsWith("mihwar_backup_") && name.endsWith(".json") }
                ?.maxByOrNull { it.lastModified() }
            if (latest != null && latest.exists()) {
                showGlassMessageDialog(
                    title = "استيراد نسخة احتياطية",
                    message = "تم العثور على:\n${latest.name}\nهل تريد استعادتها أو لصق نص JSON؟",
                    positiveLabel = "استعادة الملف",
                    onPositive = { importStateJson(latest.readText(StandardCharsets.UTF_8)) },
                    neutralLabel = "لصق JSON",
                    onNeutral = { promptImportJsonDialog() }
                )
            } else {
                promptImportJsonDialog()
            }
        })
        detailContainer.addView(makeRowAction("تشغيل الفحص الذاتي للنظام والأصول", "فحص", focusTag = "bkp:check") {
            selfCheckSummary = runQuickSelfCheck()
            rerenderKeepFocus("bkp:check")
        })
        detailContainer.addView(
            makeRowAction(
                if (resetArmed) "اضغط مجدداً لتأكيد إعادة ضبط جميع الإعدادات!" else "إعادة ضبط الإعدادات الافتراضية",
                if (resetArmed) "تأكيد نهائي ⚠️" else "إعادة ضبط",
                focusTag = "bkp:reset"
            ) {
                if (!resetArmed) {
                    resetArmed = true
                    rerenderKeepFocus("bkp:reset")
                } else {
                    resetArmed = false
                    sp.edit().clear().commit()
                    File(filesDir, "launcher_state.json").delete()
                    SettingsStore.ensureDefaults(this)
                    markSessionDirty(SettingsStore.prefs(this).all.keys)
                    updateLivePreview()
                    backupStatusText = "✓ تمت استعادة الإعدادات الافتراضية"
                    rerenderKeepFocus("bkp:save")
                }
            }
        )
    }

    private fun computeApkSignatureSha256(): String {
        return try {
            val pm = packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pi = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val si = pi.signingInfo
                if (si != null) {
                    val sigs = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
                    sigs?.firstOrNull()?.toByteArray()
                } else null
            } else {
                @Suppress("DEPRECATION")
                val pi = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                pi.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null || certBytes.isEmpty()) {
                "غير متاح"
            } else {
                val digest = java.security.MessageDigest.getInstance("SHA-256").digest(certBytes)
                digest.joinToString(":") { String.format(Locale.US, "%02X", it) }
            }
        } catch (_: Throwable) {
            "غير متاح"
        }
    }

    private fun renderCopyrightSection() {
        val verName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.0"
        } catch (_: Throwable) {
            "1.0.0"
        }
        val sha256 = computeApkSignatureSha256()

        addInfoCard(
            "اسم التطبيق والمالك الرسمي",
            "Wael Original Launcher\nتطوير وملكية حصرية للمطور وائل (Wael)"
        )
        addInfoCard(
            "بيان الملكية الفكرية (All Rights Reserved)",
            "جميع حقوق التصميم، البرمجة، الواجهات، والهوية البصرية محفوظة بالكامل للمالك.\n" +
                "يُمنع منعاً باتاً نسخ الكود المصدري، تفكيك التطبيق، إعادة نشره، تعديله، " +
                "أو استخدامه تجارياً أو باسم آخر كلياً أو جزئياً دون إذن خطي مسبق من المالك."
        )
        addInfoCard(
            "توثيق الأصالة والنسخة الرسمية",
            "الإصدار الرسمي: v$verName\n" +
                "حزمة التطبيق (Package): $packageName\n" +
                "بصمة شهادة التوقيع الرقمية (APK Signature SHA-256):\n$sha256"
        )
        detailContainer.addView(makeRowAction("نسخ بصمة التوقيع SHA-256", "نسخ", focusTag = "cpy:sha") {
            try {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                cm?.setPrimaryClip(android.content.ClipData.newPlainText("APK SHA-256", sha256))
                Toast.makeText(this, "تم نسخ بصمة التوقيع SHA-256", Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
                Toast.makeText(this, "تعذر النسخ إلى الحافظة", Toast.LENGTH_SHORT).show()
            }
        })
        addInfoCard(
            "تنبيه حماية الأصالة",
            "أي نسخة لا تحمل نفس معرّف الحزمة ($packageName) أو نفس بصمة التوقيع SHA-256 أعلاه " +
                "تُعد نسخة مقلّدة أو معدّلة وغير رسمية."
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Complex Reusable Editors (Slots / Tabs / Reorder / Dialogs)
    // ---------------------------------------------------------------------------------------------

    private fun renderTabToggleChips(sp: SharedPreferences, prefKey: String) {
        val curTabs = parseStringSet(SettingsStore.getStringSafely(sp, prefKey, "[\"prayer\",\"weather\",\"news\",\"standings\",\"matches\",\"sacred\",\"notes\"]"))
        val btnRow = newFlowRow(hGapDp = 6, vGapDp = 5)
        btnRow.addView(makeActionBtn("☑ اختيار التبويبات (قائمة متعددة)", focusTag = "tabsdlg:$prefKey") {
            val labels = ALL_TABS.map { it.second }.toTypedArray()
            val checked = BooleanArray(ALL_TABS.size) { i -> curTabs.contains(ALL_TABS[i].first) }
            showGlassMultiChoice("اختيار التبويبات المعروضة", labels, checked) {
                val picked = ALL_TABS.indices.filter { checked[it] }.map { ALL_TABS[it].first }
                if (picked.isNotEmpty()) {
                    val arr = JSONArray()
                    picked.forEach { arr.put(it) }
                    savePref(prefKey, arr)
                    rerenderKeepFocus("tabsdlg:$prefKey")
                }
            }
        })
        detailContainer.addView(btnRow)
        addMultiToggleChips(ALL_TABS, curTabs, "tabs:$prefKey") { nextSet ->
            if (nextSet.isNotEmpty()) {
                val arr = JSONArray()
                nextSet.forEach { arr.put(it) }
                savePref(prefKey, arr)
                rerenderKeepFocus("tabs:$prefKey")
            }
        }
    }

    private fun renderSlotsEditor(sp: SharedPreferences, prefKey: String, tagPrefix: String, alsoSyncLegacyFlags: Boolean = false) {
        val defaults = listOf("prayer", "islamicEvents", "match")
        val raw = SettingsStore.getStringSafely(sp, prefKey, "")
        val arr = try { if (raw.isNotBlank()) JSONArray(raw) else null } catch (_: Throwable) { null }
        val slots = ArrayList<JSONObject>()
        for (i in 0 until 3) {
            val o = arr?.optJSONObject(i)
            slots.add(
                if (o != null) JSONObject(o.toString())
                else JSONObject().apply {
                    put("id", "slot-${i + 1}")
                    put("type", defaults[i])
                    put("visible", true)
                }
            )
        }
        fun normSlotType(rawType: String): String = when (rawType) {
            "occasion", "countdown" -> "islamicEvents"
            "note" -> "notes"
            else -> rawType
        }
        fun saveSlots() {
            val out = JSONArray()
            slots.forEach { out.put(it) }
            val map = linkedMapOf<String, Any?>(prefKey to out)
            if (alsoSyncLegacyFlags) {
                map[SettingsStore.KEY_SHOWCOMPACTPRAYER] = slots.any { normSlotType(it.optString("type", "")) == "prayer" && it.optBoolean("visible", true) }
                map[SettingsStore.KEY_SHOWCOMPACTOCCASION] = slots.any { normSlotType(it.optString("type", "")) == "islamicEvents" && it.optBoolean("visible", true) }
                map[SettingsStore.KEY_SHOWCOMPACTMATCH] = slots.any { normSlotType(it.optString("type", "")) == "match" && it.optBoolean("visible", true) }
            }
            SettingsStore.updatePrefs(this, map, broadcast = false)
            markSessionDirty(map.keys)
            updateLivePreview()
        }

        var hasVisibleBirthdays = false
        var hasVisibleNotes = false
        for (i in 0 until 3) {
            val slot = slots[i]
            val curType = normSlotType(slot.optString("type", defaults[i]))
            val vis = slot.optBoolean("visible", true)
            if (vis && curType == "birthdays") hasVisibleBirthdays = true
            if (vis && curType == "notes") hasVisibleNotes = true
            val typeLabel = SLOT_TYPE_OPTIONS.firstOrNull { it.first == curType }?.second ?: curType

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) }
            }
            row.addView(makeActionBtn("خانة ${i + 1}: $typeLabel", focusTag = "$tagPrefix:type:$i") {
                val labels = SLOT_TYPE_OPTIONS.map { it.second }.toTypedArray()
                showGlassSingleChoice("نوع محتوى الخانة ${i + 1}", labels) { idx ->
                    slot.put("type", SLOT_TYPE_OPTIONS[idx].first)
                    saveSlots()
                    rerenderKeepFocus("$tagPrefix:type:$i")
                }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
            row.addView(makeActionBtn(if (vis) "ظاهر ✓" else "مخفي", focusTag = "$tagPrefix:vis:$i") {
                slot.put("visible", !vis)
                saveSlots()
                rerenderKeepFocus("$tagPrefix:vis:$i")
            })
            if (i > 0) {
                row.addView(makeActionBtn("⇄", focusTag = "$tagPrefix:sw:$i") {
                    val tmp = slots[i]
                    slots[i] = slots[i - 1]
                    slots[i - 1] = tmp
                    saveSlots()
                    rerenderKeepFocus("$tagPrefix:sw:$i")
                })
            }
            detailContainer.addView(row)
        }

        if (hasVisibleBirthdays || hasVisibleNotes) {
            val inlineAddRow = newFlowRow(hGapDp = 6, vGapDp = 5)
            if (hasVisibleBirthdays) {
                inlineAddRow.addView(makeActionBtn("🎂 + إضافة عيد ميلاد", focusTag = "$tagPrefix:addbd") {
                    promptTwoInputs("إضافة تاريخ ميلاد", "الاسم", "أحمد", "اليوم/الشهر (مثال: 15/4)", "15/4") { name, dm ->
                        val p = dm.split("/", "-", " ").mapNotNull { it.trim().toIntOrNull() }
                        if (name.isNotBlank() && p.size >= 2) {
                            val bdArr = parseJsonArrayPref(sp, SettingsStore.KEY_BIRTHDAYS)
                            bdArr.put(JSONObject().apply {
                                put("id", "bd-${System.currentTimeMillis()}")
                                put("name", name.trim())
                                put("day", p[0].coerceIn(1, 31))
                                put("month", p[1].coerceIn(1, 12))
                                put("type", "birthday")
                            })
                            savePref(SettingsStore.KEY_BIRTHDAYS, bdArr)
                            updateLivePreview()
                            rerenderKeepFocus("$tagPrefix:addbd")
                        }
                    }
                })
                inlineAddRow.addView(makeActionBtn("🕯 + إضافة تاريخ وفاة", focusTag = "$tagPrefix:addmem") {
                    promptTwoInputs(
                        "إضافة تاريخ وفاة (ذكرى رحيل)",
                        "اسم الفقيد رحمه الله",
                        "",
                        "اليوم/الشهر أو اليوم/الشهر/السنة (مثال: 15/4/2018)",
                        ""
                    ) { name, dmy ->
                        val p = dmy.split("/", "-", " ", ".").mapNotNull { it.trim().toIntOrNull() }
                        if (name.isNotBlank() && p.size >= 2) {
                            val bdArr = parseJsonArrayPref(sp, SettingsStore.KEY_BIRTHDAYS)
                            bdArr.put(JSONObject().apply {
                                put("id", "mem-${System.currentTimeMillis()}")
                                put("name", name.trim())
                                put("day", p[0].coerceIn(1, 31))
                                put("month", p[1].coerceIn(1, 12))
                                if (p.size >= 3 && p[2] in 1800..2100) put("year", p[2])
                                put("type", "memorial")
                            })
                            savePref(SettingsStore.KEY_BIRTHDAYS, bdArr)
                            updateLivePreview()
                            rerenderKeepFocus("$tagPrefix:addmem")
                        }
                    }
                })
            }
            if (hasVisibleNotes) {
                inlineAddRow.addView(makeActionBtn("📝 + إضافة مهمة/ملاحظة", focusTag = "$tagPrefix:addnote") {
                    promptOneInput("إضافة مهمة أو ملاحظة سريعة", "اكتب النص...", "") { text ->
                        if (text.isNotBlank()) {
                            val nArr = parseJsonArrayPref(sp, SettingsStore.KEY_NOTESTASKS)
                            nArr.put(JSONObject().apply {
                                put("id", "n-${System.currentTimeMillis()}")
                                put("text", text.trim())
                                put("kind", "task")
                                put("done", false)
                            })
                            savePref(SettingsStore.KEY_NOTESTASKS, nArr)
                            updateLivePreview()
                            rerenderKeepFocus("$tagPrefix:addnote")
                        }
                    }
                })
            }
            detailContainer.addView(inlineAddRow)
        }
    }

    private fun renderOrderListEditor(
        title: String,
        items: List<Pair<String, String>>,
        currentOrder: List<String>,
        prefKey: String,
        tagPrefix: String
    ) {
        addSectionSubtitle(title)
        val map = items.toMap()
        val fullOrder = ArrayList<String>()
        for (id in currentOrder) if (map.containsKey(id) && !fullOrder.contains(id)) fullOrder.add(id)
        for ((id, _) in items) if (!fullOrder.contains(id)) fullOrder.add(id)

        fullOrder.forEachIndexed { idx, id ->
            val label = map[id] ?: id
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(3) }
            }
            row.addView(TextView(this).apply {
                text = "${idx + 1}. $label"
                setTextColor(Color.rgb(218, 228, 242))
                textSize = 13.5f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(makeActionBtn("▲", focusTag = "$tagPrefix:up:$id") {
                if (idx > 0) {
                    val next = fullOrder.toMutableList()
                    val x = next.removeAt(idx); next.add(idx - 1, x)
                    savePref(prefKey, JSONArray(next))
                    rerenderKeepFocus("$tagPrefix:up:$id")
                }
            })
            row.addView(makeActionBtn("▼", focusTag = "$tagPrefix:dn:$id") {
                if (idx < fullOrder.lastIndex) {
                    val next = fullOrder.toMutableList()
                    val x = next.removeAt(idx); next.add(idx + 1, x)
                    savePref(prefKey, JSONArray(next))
                    rerenderKeepFocus("$tagPrefix:dn:$id")
                }
            })
            detailContainer.addView(row)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Background Network & Device Actions
    // ---------------------------------------------------------------------------------------------

    // ---------------------------------------------------------------------------------------------
    // Fast Wallpaper Thumbnails (Memory LRU + Disk Cache + 4-Thread Pool + 5s Timeout)
    // ---------------------------------------------------------------------------------------------

    private fun makeThumbUrl(rawUrl: String): String {
        val u = rawUrl.trim()
        return when {
            u.contains("picsum.photos") -> u.replace(Regex("/\\d+/\\d+$"), "/320/180")
            u.contains("images.unsplash.com") -> {
                val base = u.substringBefore("?")
                "$base?w=320&h=180&q=70&fit=crop&auto=format"
            }
            u.contains("upload.wikimedia.org") && u.contains("/thumb/") ->
                u.replace(Regex("/\\d+px-"), "/320px-")
            else -> u
        }
    }

    private fun makeWallpaperPlaceholder(seed: Int): GradientDrawable {
        val palettes = arrayOf(
            intArrayOf(Color.rgb(26, 41, 66), Color.rgb(16, 24, 42)),
            intArrayOf(Color.rgb(22, 50, 48), Color.rgb(12, 26, 32)),
            intArrayOf(Color.rgb(52, 38, 28), Color.rgb(22, 20, 32)),
            intArrayOf(Color.rgb(38, 30, 58), Color.rgb(16, 19, 34))
        )
        val p = palettes[kotlin.math.abs(seed) % palettes.size]
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, p).apply {
            cornerRadius = dp(8).toFloat()
        }
    }

    private fun thumbDiskDir(): File {
        val d = File(cacheDir, "wp_thumbs")
        if (!d.exists()) try { d.mkdirs() } catch (_: Throwable) { }
        return d
    }

    private fun thumbDiskFile(key: String): File {
        val md = MessageDigest.getInstance("MD5").digest(key.toByteArray(StandardCharsets.UTF_8))
        val hex = md.joinToString("") { "%02x".format(it) }
        return File(thumbDiskDir(), "$hex.jpg")
    }

    private fun clearThumbCaches() {
        try { thumbMemCache.evictAll() } catch (_: Throwable) { }
        try { thumbDiskDir().listFiles()?.forEach { try { it.delete() } catch (_: Throwable) { } } } catch (_: Throwable) { }
    }

    private fun bindWallpaperThumbFast(
        thumb: ImageView,
        srcUrl: String?,
        assetPick: String?,
        reqW: Int,
        reqH: Int,
        seed: Int
    ) {
        val key = srcUrl ?: "asset:${assetPick ?: ""}"
        thumb.tag = key
        thumbMemCache.get(key)?.let { cached ->
            if (!cached.isRecycled) {
                thumb.setImageBitmap(cached)
                return
            }
        }
        thumb.setImageDrawable(null)
        thumb.background = makeWallpaperPlaceholder(seed)
        thumbExecutor.execute {
            try {
                var bmp: Bitmap? = null
                when {
                    srcUrl != null && srcUrl.startsWith(SettingsStore.LOCAL_WP_URL_PREFIX) -> {
                        val rel = srcUrl.removePrefix(SettingsStore.LOCAL_WP_URL_PREFIX)
                        val f = SettingsStore.resolveLocalWallpaperFile(this, rel)
                        if (f != null && f.exists()) {
                            bmp = decodeSampledBitmap(f.readBytes(), reqW, reqH)
                        }
                    }
                    srcUrl != null && srcUrl.startsWith("http") -> {
                        val disk = thumbDiskFile(key)
                        if (disk.exists() && disk.length() > 256L) {
                            bmp = decodeSampledBitmap(disk.readBytes(), reqW, reqH)
                        }
                        if (bmp == null) {
                            val conn = URL(srcUrl).openConnection() as HttpURLConnection
                            conn.instanceFollowRedirects = true
                            conn.connectTimeout = 5000
                            conn.readTimeout = 5000
                            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV) AppleWebKit/537.36 Chrome/120.0")
                            conn.setRequestProperty("Accept", "image/*,*/*;q=0.8")
                            val bytes = conn.inputStream.use { it.readBytes() }
                            conn.disconnect()
                            if (bytes.size > 256) {
                                bmp = decodeSampledBitmap(bytes, reqW, reqH)
                                bmp?.let { b ->
                                    try {
                                        FileOutputStream(disk).use { out ->
                                            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                                Bitmap.CompressFormat.WEBP_LOSSY
                                            } else {
                                                @Suppress("DEPRECATION")
                                                Bitmap.CompressFormat.WEBP
                                            }
                                            b.compress(fmt, 76, out)
                                        }
                                    } catch (_: Throwable) { }
                                }
                            }
                        }
                    }
                    !assetPick.isNullOrBlank() -> {
                        assets.open(assetPick).use { ins ->
                            bmp = decodeSampledBitmap(ins.readBytes(), reqW, reqH)
                        }
                    }
                }
                val result = bmp
                if (result != null) {
                    thumbMemCache.put(key, result)
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed && thumb.tag == key && thumb.parent != null) {
                            thumb.setImageBitmap(result)
                        }
                    }
                }
            } catch (_: Throwable) {
                // Keep clean gradient placeholder instead of black square.
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Local Device Image & Folder Pickers (Persistable + Copied into App Storage)
    // ---------------------------------------------------------------------------------------------

    private fun openDeviceImagePicker() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_PICK_WALLPAPER_IMAGE)
        } catch (_: Throwable) {
            try {
                val fallback = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }
                @Suppress("DEPRECATION")
                startActivityForResult(Intent.createChooser(fallback, "اختر صورة خلفية"), REQ_PICK_WALLPAPER_IMAGE)
            } catch (_: Throwable) {
                wpFetchStatus = "لا يوجد متصفح ملفات أو معرض صور متاح على هذا التلفاز"
                rerenderKeepFocus("wp:pickimg")
            }
        }
    }

    private fun openDeviceFolderPicker() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_PICK_WALLPAPER_FOLDER)
        } catch (_: Throwable) {
            wpFetchStatus = "لا يدعم هذا الجهاز اختيار مجلد الصور مباشرة — جرّب «صورة من الجهاز»"
            rerenderKeepFocus("wp:pickdir")
        }
    }

    @Deprecated("Handles local wallpaper image & folder picker results")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data == null) return
        val uri = data.data ?: return
        try {
            val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            if (flags != 0) {
                contentResolver.takePersistableUriPermission(uri, flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (_: Throwable) { }

        when (requestCode) {
            REQ_PICK_WALLPAPER_IMAGE -> importSingleDeviceImage(uri)
            REQ_PICK_WALLPAPER_FOLDER -> importDeviceFolderImages(uri)
        }
    }

    private fun copyScaledImageToLocalWallpapers(uri: Uri, labelHint: String): JSONObject? {
        return try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.size < 256) return null
            val maxW = if (SettingsStore.isLowRamDevice(this)) 1280 else 1920
            val maxH = if (SettingsStore.isLowRamDevice(this)) 720 else 1080
            val sampled = decodeSampledBitmap(bytes, maxW, maxH) ?: return null
            // Exactly cap oversized TV wallpapers to 1280x720 (low RAM) or 1920x1080 (standard) as WebP.
            val bmp = if (sampled.width > maxW || sampled.height > maxH) {
                val scale = minOf(maxW.toFloat() / sampled.width.toFloat(), maxH.toFloat() / sampled.height.toFloat())
                val tw = (sampled.width * scale).toInt().coerceAtLeast(1)
                val th = (sampled.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(sampled, tw, th, true)
                if (scaled !== sampled) {
                    releaseBitmapToPool(sampled)
                }
                scaled
            } else {
                sampled
            }
            val fileName = "local_${System.currentTimeMillis()}_${(Math.random() * 9999).toInt()}.webp"
            val outFile = File(SettingsStore.localWallpapersDir(this), fileName)
            FileOutputStream(outFile).use { out ->
                val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                bmp.compress(fmt, 80, out)
            }
            val url = "${SettingsStore.LOCAL_WP_URL_PREFIX}$fileName"
            val cleanName = labelHint.substringBeforeLast('.').trim().ifBlank { "صورة محلية" }.take(28)
            val thumbBmp = try {
                Bitmap.createScaledBitmap(bmp, dp(92).coerceAtLeast(48), dp(52).coerceAtLeast(28), true)
            } catch (_: Throwable) {
                null
            }
            if (thumbBmp != null) thumbMemCache.put(url, thumbBmp)
            if (thumbBmp !== bmp) releaseBitmapToPool(bmp)
            JSONObject().apply {
                put("id", "local-${outFile.nameWithoutExtension}")
                put("name", cleanName)
                put("url", url)
                put("thumbUrl", url)
                put("isLocal", true)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun importSingleDeviceImage(uri: Uri) {
        wpFetchStatus = "جاري استيراد الصورة وحفظها كخلفية دائمة..."
        rerenderKeepFocus("wp:pickimg")
        ioExecutor.execute {
            var label = "صورة محلية"
            try {
                contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) label = c.getString(0) ?: label
                }
            } catch (_: Throwable) { }
            val obj = copyScaledImageToLocalWallpapers(uri, label)
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                if (obj != null) {
                    val sp = SettingsStore.prefs(this)
                    val cur = parseJsonArrayPref(sp, SettingsStore.KEY_CUSTOMWALLPAPERS)
                    cur.put(obj)
                    savePref(SettingsStore.KEY_CUSTOMWALLPAPERS, cur)
                    savePref(SettingsStore.KEY_WALLPAPERIDX, DEFAULT_WALLPAPERS.size + cur.length() - 1)
                    wpFetchStatus = "✓ تم حفظ الخلفية «${obj.optString("name")}» وتطبيقها بنجاح!"
                } else {
                    wpFetchStatus = "تعذّر قراءة الصورة المختارة — تأكد أنها صورة صالحة"
                }
                if (activeSectionId == "appearance" && openedSectionId == "appearance") {
                    rerenderKeepFocus("wp:pickimg")
                }
            }
        }
    }

    private fun importDeviceFolderImages(treeUri: Uri) {
        wpFetchStatus = "جاري قراءة صور المجلد وحفظها في اللانشر..."
        rerenderKeepFocus("wp:pickdir")
        ioExecutor.execute {
            val imported = ArrayList<JSONObject>()
            try {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                val proj = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                )
                contentResolver.query(childrenUri, proj, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext() && imported.size < MAX_FOLDER_WALLPAPERS) {
                        val childId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: "خلفية"
                        val mime = cursor.getString(2) ?: ""
                        if (!mime.startsWith("image/")) continue
                        val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        copyScaledImageToLocalWallpapers(childUri, name)?.let { imported.add(it) }
                    }
                }
            } catch (_: Throwable) { }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                if (imported.isNotEmpty()) {
                    val sp = SettingsStore.prefs(this)
                    val cur = parseJsonArrayPref(sp, SettingsStore.KEY_CUSTOMWALLPAPERS)
                    imported.forEach { cur.put(it) }
                    savePref(SettingsStore.KEY_CUSTOMWALLPAPERS, cur)
                    wpFetchStatus = "✓ تم استيراد ${imported.size} صورة من المجلد بنجاح!"
                } else {
                    wpFetchStatus = "لم يتم العثور على صور مدعومة داخل المجلد المختار"
                }
                if (activeSectionId == "appearance" && openedSectionId == "appearance") {
                    rerenderKeepFocus("wp:pickdir")
                }
            }
        }
    }

    private data class OnlineImageCandidate(
        val name: String,
        val url: String,
        val thumbUrl: String
    )

    private fun fetchRandomOnlineImages(
        seenUrls: Set<String>,
        desiredCount: Int,
        fallbackSeedsCount: Int = 6
    ): List<OnlineImageCandidate> {
        val rng = java.util.Random(System.nanoTime() xor System.currentTimeMillis())
        val cb = System.currentTimeMillis()
        val seen = HashSet<String>(seenUrls)
        val candidates = ArrayList<OnlineImageCandidate>()

        fun addCandidate(name: String, url: String, thumbUrl: String = makeThumbUrl(url)) {
            val u = url.trim()
            if (!u.startsWith("http", ignoreCase = true)) return
            if (!seen.add(u)) return
            candidates.add(OnlineImageCandidate(name.trim().ifBlank { "منظر طبيعي" }.take(30), u, thumbUrl.trim().ifBlank { u }))
        }

        val randHexSeed = buildString {
            val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
            repeat(6) { append(chars[rng.nextInt(chars.length)]) }
        }

        // 1) Wallhaven public search API (true random seed + randomized page + random query)
        val whQueries = listOf(
            "mountain landscape", "ocean sunset", "forest sunlight", "desert dunes",
            "waterfall nature", "aurora night", "alpine lake", "islamic architecture"
        ).shuffled(rng).take(2)
        for (q in whQueries) {
            try {
                val page = 1 + rng.nextInt(8)
                val encQ = URLEncoder.encode(q, "UTF-8")
                val endpoint = "https://wallhaven.cc/api/v1/search?q=$encQ&categories=100&purity=100&atleast=1920x1080&ratios=16x9,16x10&sorting=random&seed=$randHexSeed&page=$page&cb=$cb"
                val conn = URL(endpoint).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "MihwarTVLauncher/1.0")
                conn.connectTimeout = 4500
                conn.readTimeout = 4500
                val root = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                conn.disconnect()
                val arr = root.optJSONArray("data")
                if (arr != null) {
                    val picks = (0 until arr.length()).shuffled(rng)
                    for (idx in picks) {
                        val item = arr.optJSONObject(idx) ?: continue
                        val fullUrl = item.optString("path", "")
                        val smallThumb = item.optJSONObject("thumbs")?.optString("small", "") ?: ""
                        if (fullUrl.startsWith("http")) {
                            addCandidate("خلفيات HD • ${q.substringBefore(' ')}", fullUrl, smallThumb.ifBlank { makeThumbUrl(fullUrl) })
                        }
                    }
                }
            } catch (_: Throwable) { }
        }

        // 2) Bing UHD Wallpaper Feed (randomized index + randomized regional market)
        val bingMarkets = listOf("en-US", "ar-EG", "de-DE", "ja-JP", "en-GB", "fr-FR").shuffled(rng)
        val bingIndices = (0..7).shuffled(rng).take(4)
        for (i in bingIndices.indices) {
            try {
                val idx = bingIndices[i]
                val mkt = bingMarkets[i % bingMarkets.size]
                val conn = URL("https://bing.biturl.top/?resolution=UHD&format=json&index=$idx&mkt=$mkt&cb=$cb").openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "MihwarTVLauncher/1.0")
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                val obj = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                conn.disconnect()
                val fullUrl = obj.optString("url", "")
                val title = obj.optString("copyright", "Bing UHD").substringBefore("(").trim()
                if (fullUrl.startsWith("http")) {
                    addCandidate(title.ifBlank { "صورة عالمية" }, fullUrl, makeThumbUrl(fullUrl))
                }
            } catch (_: Throwable) { }
        }

        // 3) Wikimedia Commons (randomized scenic topics + randomized offset + cache buster)
        val wmTopics = listOf(
            "mountain valley sunrise panorama",
            "ocean cliff sunset landscape",
            "islamic mosque courtyard architecture",
            "alpine lake pine forest",
            "sahara desert dunes twilight",
            "waterfall tropical canyon"
        ).shuffled(rng).take(2)
        for (topic in wmTopics) {
            try {
                val offset = rng.nextInt(40)
                val q = URLEncoder.encode(topic, "UTF-8")
                val wmUrl = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$q&gsrnamespace=6&gsrlimit=8&gsroffset=$offset&prop=imageinfo&iiprop=url&iiurlwidth=1280&format=json&cb=$cb"
                val wmConn = URL(wmUrl).openConnection() as HttpURLConnection
                wmConn.setRequestProperty("User-Agent", "MihwarTVLauncher/1.0")
                wmConn.connectTimeout = 4500
                wmConn.readTimeout = 4500
                val pages = JSONObject(wmConn.inputStream.bufferedReader().use { it.readText() })
                    .optJSONObject("query")?.optJSONObject("pages")
                wmConn.disconnect()
                if (pages != null) {
                    val keys = ArrayList<String>().apply { pages.keys().forEach { add(it) } }.shuffled(rng)
                    for (k in keys) {
                        val pageObj = pages.optJSONObject(k) ?: continue
                        val ii = pageObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                        val rawThumb = ii.optString("thumburl", "")
                        val u = if (rawThumb.isNotBlank()) rawThumb else ii.optString("url", "")
                        val lower = u.lowercase(Locale.ROOT)
                        if (u.startsWith("http") && (lower.contains(".jpg") || lower.contains(".jpeg") || lower.contains(".png") || lower.contains(".webp"))) {
                            val title = pageObj.optString("title", "معلم")
                                .replace("File:", "").substringBeforeLast('.').replace('_', ' ').take(24)
                            addCandidate(title, u, makeThumbUrl(u))
                        }
                    }
                }
            } catch (_: Throwable) { }
        }

        // 4) NASA Image & Video Library (randomized cosmic topic + random page)
        try {
            val nasaTopic = listOf("nebula", "aurora", "earth from space", "galaxy", "cosmos").shuffled(rng).first()
            val page = 1 + rng.nextInt(4)
            val nasaUrl = "https://images-api.nasa.gov/search?q=${URLEncoder.encode(nasaTopic, "UTF-8")}&media_type=image&page=$page&page_size=10&cb=$cb"
            val conn = URL(nasaUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "MihwarTVLauncher/1.0")
            conn.connectTimeout = 4500
            conn.readTimeout = 4500
            val items = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONObject("collection")?.optJSONArray("items")
            conn.disconnect()
            if (items != null) {
                val picks = (0 until items.length()).shuffled(rng).take(4)
                for (idx in picks) {
                    val item = items.optJSONObject(idx) ?: continue
                    val href = item.optJSONArray("links")?.optJSONObject(0)?.optString("href", "") ?: ""
                    val title = item.optJSONArray("data")?.optJSONObject(0)?.optString("title", "فضاء") ?: "فضاء"
                    if (href.startsWith("http") && !href.endsWith(".srt")) {
                        addCandidate("NASA • ${title.take(18)}", href, href)
                    }
                }
            }
        } catch (_: Throwable) { }

        // Shuffle online candidates so each fetch produces a distinct order & mix
        val shuffledOnline = candidates.shuffled(rng).take(desiredCount).toMutableList()

        // 5) Fallback dynamic random Picsum seeds (always unique via timestamp + random nonce, never miwhar0..N)
        if (shuffledOnline.size < desiredCount && fallbackSeedsCount > 0) {
            val needed = minOf(fallbackSeedsCount, desiredCount - shuffledOnline.size)
            for (i in 0 until needed) {
                val randNum = 100000 + rng.nextInt(899999)
                val seed = "w${cb % 1000000}-$randNum-$i"
                val full = "https://picsum.photos/seed/$seed/1280/720"
                val thumb = "https://picsum.photos/seed/$seed/320/180"
                if (seen.add(full)) {
                    shuffledOnline.add(OnlineImageCandidate("لقطة متجددة #${1 + rng.nextInt(999)}", full, thumb))
                }
            }
        }

        return shuffledOnline.take(desiredCount)
    }

    private fun fetchOnlineWallpapers(replaceExisting: Boolean = false) {
        val spNow = SettingsStore.prefs(this)
        val srcId = SettingsStore.getStringSafely(spNow, SettingsStore.KEY_WALLPAPER_SOURCE, "all")
        val focusId = if (replaceExisting) "wp:refresh_replace" else "wp:fetchmore"
        wpFetchStatus = if (replaceExisting) {
            "جاري استبدال الدفعة بخلفيات جديدة عالية الدقة (مع بقاء التجديد التلقائي مفعّلاً)..."
        } else {
            "جاري جلب خلفيات إضافية جديدة عالية الدقة..."
        }
        rerenderKeepFocus(focusId)
        ioExecutor.execute {
            val picked = SettingsStore.fetchWallpaperBatch(
                context = applicationContext,
                sourceId = srcId,
                desiredCount = 12,
                replaceExisting = replaceExisting,
                persistToWallpapers = true,
                keepAutoRefillEnabled = true
            )
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                if (picked.isNotEmpty()) {
                    if (replaceExisting) clearThumbCaches()
                    // Explicitly reinforce persistent auto-refill after manual refresh!
                    markSessionDirty(SettingsStore.KEY_CUSTOMWALLPAPERS, SettingsStore.KEY_WALLPAPER_AUTOREFILL, SettingsStore.KEY_WALLPAPERIDX)
                    wpFetchStatus = if (replaceExisting) {
                        "✓ تم استبدال الدفعة بـ ${picked.size} خلفية جديدة • التجديد التلقائي مستمر"
                    } else {
                        "✓ تمت إضافة ${picked.size} خلفية جديدة • التجديد التلقائي مستمر"
                    }
                    updateLivePreview()
                } else {
                    wpFetchStatus = "تعذر الاتصال بخوادم الخلفيات حالياً — تحقق من الإنترنت"
                }
                if (activeSectionId == "appearance" && openedSectionId == "appearance") rerenderKeepFocus(focusId)
            }
        }
    }

    private fun fetchOnlinePhotoCardImages() {
        photoFetchStatus = "جاري جلب صور عشوائية جديدة لبطاقة الصور..."
        rerenderKeepFocus("pc:fetch")
        val spNow = SettingsStore.prefs(this)
        val srcId = SettingsStore.getStringSafely(spNow, SettingsStore.KEY_WALLPAPER_SOURCE, "all")
        val existing = parseJsonArrayPref(spNow, SettingsStore.KEY_PHOTOCARDIMAGES)
        val seenUrls = HashSet<String>()
        for (i in 0 until existing.length()) {
            existing.optString(i, "").trim().takeIf { it.isNotBlank() }?.let { seenUrls.add(it) }
        }
        ioExecutor.execute {
            val picked = SettingsStore.fetchWallpaperBatch(
                context = applicationContext,
                sourceId = srcId,
                desiredCount = 8,
                replaceExisting = false,
                extraExcludedUrls = seenUrls,
                persistToWallpapers = false,
                keepAutoRefillEnabled = true
            )
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                var added = 0
                if (picked.isNotEmpty()) {
                    val sp = SettingsStore.prefs(this)
                    val cur = parseJsonArrayPref(sp, SettingsStore.KEY_PHOTOCARDIMAGES)
                    val curUrls = HashSet<String>()
                    for (i in 0 until cur.length()) {
                        cur.optString(i, "").trim().takeIf { it.isNotBlank() }?.let { curUrls.add(it) }
                    }
                    val addedList = ArrayList<String>()
                    picked.forEach { c ->
                        if (curUrls.add(c.url)) {
                            cur.put(c.url)
                            addedList.add(c.url)
                            added++
                        }
                    }
                    if (added > 0) {
                        savePref(SettingsStore.KEY_PHOTOCARDIMAGES, cur)
                        SettingsStore.recordSeenWallpaperUrls(applicationContext, addedList, maxKeep = 500)
                    }
                    photoFetchStatus = if (added > 0) "✓ تمت إضافة $added صورة جديدة إلى بطاقة الصور!"
                    else "لم يتم العثور على صور إضافية حالياً"
                } else {
                    photoFetchStatus = "تعذر الاتصال بخوادم الصور حالياً — تحقق من الإنترنت"
                }
                if (activeSectionId == "card" && openedSectionId == "card") rerenderKeepFocus("pc:fetch")
            }
        }
    }

    private fun searchCityOnline(query: String) {
        locSearchStatus = "جاري البحث عبر Nominatim عن \"$query\"..."
        rerenderKeepFocus("loc:online")
        ioExecutor.execute {
            val found = ArrayList<JSONObject>()
            try {
                val url = "https://nominatim.openstreetmap.org/search?format=json&limit=8&accept-language=ar&q=${URLEncoder.encode(query, "UTF-8")}"
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "MihwarTVLauncher/1.0")
                conn.connectTimeout = 7000; conn.readTimeout = 7000
                val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val lat = o.optString("lat").toDoubleOrNull() ?: continue
                    val lon = o.optString("lon").toDoubleOrNull() ?: continue
                    val name = o.optString("name", "").ifBlank { o.optString("display_name", "").substringBefore(",") }
                    found.add(JSONObject().apply {
                        put("cityId", "nom-${o.optString("place_id", "$i")}")
                        put("cityName", name)
                        put("countryCode", "")
                        put("countryName", o.optString("display_name", "").substringAfterLast(",").trim())
                        put("lat", lat)
                        put("lon", lon)
                        put("timeZone", "auto")
                        put("method", 3)
                        put("source", "nominatim")
                    })
                }
            } catch (_: Throwable) { }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                onlineCities = found
                locSearchStatus = if (found.isNotEmpty()) "تم العثور على ${found.size} نتيجة:" else "لم يتم العثور على نتائج"
                if (activeSectionId == "location") rerenderKeepFocus("loc:online")
            }
        }
    }

    private fun detectDeviceLocation() {
        val fine = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 4102)
            locSearchStatus = "يرجى منح إذن الموقع من النافذة المنبثقة ثم الضغط مجدداً"
            rerenderKeepFocus("loc:gps")
            return
        }
        try {
            val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val best = lm?.getProviders(true)?.mapNotNull {
                try { lm.getLastKnownLocation(it) } catch (_: Throwable) { null }
            }?.maxByOrNull { it.time }
            if (best == null) {
                locSearchStatus = "لم يتوفر موقع GPS مسجّل على الجهاز — يمكنك اختيار المدينة من القائمة أو البحث"
                rerenderKeepFocus("loc:gps")
                return
            }
            val lat = best.latitude
            val lon = best.longitude
            locSearchStatus = "جاري تحديد اسم المدينة والدولة تلقائياً..."
            rerenderKeepFocus("loc:gps")
            persistExecutor.execute {
                val resolved = reverseGeocodeArabic(lat, lon)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    val cityName = resolved.first.ifBlank { "أريحا" }
                    val countryName = resolved.second.ifBlank { "فلسطين" }
                    val countryCode = resolved.third.ifBlank { selectedCountryCode }.uppercase(Locale.US)
                    val prevCc = readLocationJson().optString("countryCode", "PS")
                    val obj = JSONObject().apply {
                        put("cityId", "gps-${String.format(Locale.US, "%.3f_%.3f", lat, lon)}")
                        put("cityName", cityName)
                        put("countryCode", countryCode)
                        put("countryName", countryName)
                        put("lat", lat)
                        put("lon", lon)
                        put("timeZone", "auto")
                        put("method", 4)
                        put("source", "gps")
                    }
                    selectedCountryCode = countryCode
                    SettingsStore.updatePrefs(
                        this,
                        mapOf(SettingsStore.KEY_CITYID to obj.optString("cityId"), SettingsStore.KEY_LOCATION to obj),
                        broadcast = false
                    )
                    markSessionDirty(SettingsStore.KEY_CITYID, SettingsStore.KEY_LOCATION)
                    if (!prevCc.equals(countryCode, ignoreCase = true)) {
                        SettingsStore.syncLocalCurrenciesForCountry(this, countryCode, seedCommoditiesIfReset = false, broadcast = false)
                        markSessionDirty(SettingsStore.KEY_FOREXITEMS)
                    }
                    AthanScheduler.scheduleAll(this)
                    updateLivePreview()
                    locSearchStatus = "✓ تم تحديد الموقع: $countryName — $cityName"
                    if (activeSectionId == "location") rerenderKeepFocus("loc:gps")
                }
            }
        } catch (_: Throwable) {
            locSearchStatus = "تعذر قراءة مستشعر الموقع على هذا التلفاز"
            rerenderKeepFocus("loc:gps")
        }
    }

    private fun reverseGeocodeArabic(lat: Double, lon: Double): Triple<String, String, String> {
        // 1) Android Geocoder in Arabic
        try {
            if (Geocoder.isPresent()) {
                @Suppress("DEPRECATION")
                val list = Geocoder(this, Locale("ar")).getFromLocation(lat, lon, 1)
                val addr = list?.firstOrNull()
                if (addr != null) {
                    val city = listOfNotNull(addr.locality, addr.subAdminArea, addr.adminArea)
                        .firstOrNull { it.isNotBlank() }.orEmpty().trim()
                    val country = addr.countryName.orEmpty().trim()
                    val cc = addr.countryCode.orEmpty().trim().uppercase(Locale.US)
                    if (city.isNotBlank() && country.isNotBlank()) return Triple(city, country, cc)
                }
            }
        } catch (_: Throwable) { }
        // 2) OpenStreetMap Nominatim Arabic fallback
        try {
            val conn = (URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&accept-language=ar").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "WaelTVLauncher/1.1")
            }
            if (conn.responseCode in 200..299) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val a = json.optJSONObject("address")
                val city = listOf("city", "town", "village", "municipality", "county", "state")
                    .map { a?.optString(it, "").orEmpty().trim() }
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val country = a?.optString("country", "").orEmpty().trim()
                val cc = a?.optString("country_code", "").orEmpty().trim().uppercase(Locale.US)
                if (city.isNotBlank() || country.isNotBlank()) {
                    return Triple(city.ifBlank { country }, country.ifBlank { city }, cc)
                }
            }
        } catch (_: Throwable) { }
        // 3) BigDataCloud Arabic client API fallback
        try {
            val conn = (URL("https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=$lat&longitude=$lon&localityLanguage=ar").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "WaelTVLauncher/1.1")
            }
            if (conn.responseCode in 200..299) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val city = listOf(
                    json.optString("city", ""),
                    json.optString("locality", ""),
                    json.optString("principalSubdivision", "")
                ).firstOrNull { it.isNotBlank() }.orEmpty().trim()
                val country = json.optString("countryName", "").trim()
                val cc = json.optString("countryCode", "").trim().uppercase(Locale.US)
                if (city.isNotBlank() || country.isNotBlank()) {
                    return Triple(city.ifBlank { country }, country.ifBlank { city }, cc)
                }
            }
        } catch (_: Throwable) { }
        return Triple("", "", "")
    }

    private fun applyCustomCoordinates(cityName: String, lat: Double, lon: Double) {
        val prevCc = readLocationJson().optString("countryCode", "PS")
        val obj = JSONObject().apply {
            put("cityId", "custom-${System.currentTimeMillis()}")
            put("cityName", cityName)
            put("countryCode", selectedCountryCode)
            put("countryName", "موقع مخصص")
            put("lat", lat)
            put("lon", lon)
            put("timeZone", "auto")
            put("method", 4)
            put("source", "manual")
        }
        SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_CITYID to obj.optString("cityId"), SettingsStore.KEY_LOCATION to obj), broadcast = false)
        markSessionDirty(SettingsStore.KEY_CITYID, SettingsStore.KEY_LOCATION)
        if (!prevCc.equals(selectedCountryCode, ignoreCase = true)) {
            SettingsStore.syncLocalCurrenciesForCountry(this, selectedCountryCode, seedCommoditiesIfReset = false, broadcast = false)
            markSessionDirty(SettingsStore.KEY_FOREXITEMS)
        }
        AthanScheduler.scheduleAll(this)
        updateLivePreview()
        locSearchStatus = "✓ تم حفظ الإحداثيات: $cityName"
        rerenderKeepFocus("loc:manual")
    }

    private fun promptImportJsonDialog() {
        showGlassInputDialog(
            title = "استيراد نسخة JSON",
            hints = listOf("الصق محتوى النسخة الاحتياطية JSON هنا..." to ""),
            positiveLabel = "استيراد",
            singleLine = false
        ) { values ->
            importStateJson(values.firstOrNull().orEmpty())
        }
    }

    private fun importStateJson(raw: String) {
        try {
            val root = JSONObject(raw)
            val pObj = root.optJSONObject("prefs") ?: root
            val map = LinkedHashMap<String, Any?>()
            val keys = pObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = pObj.opt(k)
            }
            if (map.isNotEmpty()) {
                SettingsStore.updatePrefs(this, map, broadcast = false)
                markSessionDirty(map.keys)
                AthanScheduler.scheduleAll(this)
                updateLivePreview()
                backupStatusText = "✓ تم استيراد ${map.size} إعداداً بنجاح!"
            } else {
                backupStatusText = "لم يتم العثور على إعدادات صالحة في الملف"
            }
        } catch (e: Throwable) {
            backupStatusText = "خطأ في صيغة JSON: ${e.message}"
        }
        rerenderKeepFocus("bkp:import")
    }

    // ---------------------------------------------------------------------------------------------
    // Reusable TV UI Controls
    // ---------------------------------------------------------------------------------------------

    private fun addSectionTitle(label: String) {
        detailContainer.addView(TextView(this).apply {
            text = label
            setTextColor(accentColor)
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(5), 0, dp(2))
        })
    }

    private fun addSectionSubtitle(label: String) {
        detailContainer.addView(TextView(this).apply {
            text = label
            setTextColor(Color.rgb(206, 218, 236))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(2), 0, dp(2))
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
            setPadding(dp(12), dp(5), dp(12), dp(5))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(3) }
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
            textSize = 14f
            setPadding(0, dp(1), 0, 0)
        })
        detailContainer.addView(card)
    }

    private fun addToggleRow(label: String, key: String, defVal: Boolean, onChanged: ((Boolean) -> Unit)? = null) {
        val sp = SettingsStore.prefs(this)
        var cur = SettingsStore.getBooleanSafely(sp, key, defVal)
        val fTag = "tog:$key"
        lateinit var rowRef: LinearLayout
        rowRef = makeRowAction(label, if (cur) "مفعّل ✓" else "معطّل", focusTag = fTag) {
            cur = !cur
            // In-place view update: mutate ONLY the badge TextView without rebuilding rows or losing focus.
            (rowRef.getChildAt(1) as? TextView)?.text = if (cur) "مفعّل ✓" else "معطّل"
            savePref(key, cur)
            onChanged?.invoke(cur)
        }
        detailContainer.addView(rowRef)
    }

    private fun addStepperRow(label: String, key: String, defVal: Int, minVal: Int, maxVal: Int, step: Int) {
        val sp = SettingsStore.prefs(this)
        val cur = SettingsStore.getIntSafely(sp, key, defVal).coerceIn(minVal, maxVal)
        addCustomStepper(label, cur, minVal, maxVal, step, "stp:$key") { next ->
            savePref(key, next)
        }
    }

    private fun addCustomStepper(label: String, cur: Int, minVal: Int, maxVal: Int, step: Int, tagBase: String, onChanged: (Int) -> Unit) {
        var currentVal = cur.coerceIn(minVal, maxVal)
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(12), dp(5), dp(12), dp(5))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(3) }
        }
        val titleTv = TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 14f }
        val valTv = TextView(this).apply {
            text = "  $currentVal  "
            setTextColor(accentColor)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val minusBtn = makeActionBtn("−", focusTag = "$tagBase:-") {
            val next = (currentVal - step).coerceAtLeast(minVal)
            if (next != currentVal) {
                currentVal = next
                valTv.text = "  $currentVal  "
                onChanged(currentVal)
            }
        }
        val plusBtn = makeActionBtn("＋", focusTag = "$tagBase:+") {
            val next = (currentVal + step).coerceAtMost(maxVal)
            if (next != currentVal) {
                currentVal = next
                valTv.text = "  $currentVal  "
                onChanged(currentVal)
            }
        }
        wrap.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        wrap.addView(minusBtn)
        wrap.addView(valTv)
        wrap.addView(plusBtn)
        detailContainer.addView(wrap)
    }

    private fun addFloatSliderRow(label: String, key: String, defVal: Float, minVal: Float, maxVal: Float, step: Int = 1) {
        val sp = SettingsStore.prefs(this)
        val cur = SettingsStore.getFloatSafely(sp, key, defVal).coerceIn(minVal, maxVal)
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(2) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 14f }
        val pctTv = TextView(this).apply { text = "${(cur * 100).roundToInt()}%"; setTextColor(accentColor); textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(pctTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            tag = "fsl:$key"
            max = 100
            progress = (((cur - minVal) / (maxVal - minVal).coerceAtLeast(0.01f)) * 100f).roundToInt().coerceIn(0, 100)
            keyProgressIncrement = step.coerceAtLeast(1)
            isSoundEffectsEnabled = false
            var latestVal = cur
            val commit = object : Runnable {
                override fun run() {
                    pendingSliderCommits.remove(this)
                    savePref(key, latestVal, useApply = true)
                }
            }
            fun applyProgress(p: Int) {
                val snapped = if (step > 1) ((p + step / 2) / step) * step else p
                val clamped = snapped.coerceIn(0, max)
                val v = minVal + (clamped / 100f) * (maxVal - minVal)
                pctTv.text = "${(v * 100).roundToInt()}%"
                latestVal = v
                val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
                when (key) {
                    SettingsStore.KEY_ADHKARALPHA -> {
                        SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to v), broadcast = false, useApply = true, persist = false)
                        applyPreviewAdhkarAlpha(v, ar, ag, ab)
                        if (focusedElementPreview == "adhkar") applySpotlightAdhkarStyle(v, ar, ag, ab)
                        else if (isLivePreviewEnabled() && activePreviewSectionId() == "topbar") scheduleLivePreviewRefresh(30L)
                    }
                    SettingsStore.KEY_SCREENSAVERADHKARALPHA -> {
                        SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to v), broadcast = false, useApply = true, persist = false)
                        if (focusedElementPreview == "ss_adhkar") applySpotlightAdhkarStyle(v, ar, ag, ab)
                        else if (isLivePreviewEnabled()) scheduleLivePreviewRefresh(30L)
                    }
                    SettingsStore.KEY_WEATHERBGALPHA -> {
                        SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to v), broadcast = false, useApply = true, persist = false)
                        val curBorder = SettingsStore.getFloatSafely(SettingsStore.prefs(this@SettingsActivity), SettingsStore.KEY_WEATHERBORDERTHICKNESS, 1.5f)
                        applyPreviewWeatherStyle(v, curBorder, ar, ag, ab)
                        if (focusedElementPreview == "weather") applySpotlightWeatherStyle(v, curBorder, ar, ag, ab)
                        else if (isLivePreviewEnabled() && activePreviewSectionId() == "topbar") scheduleLivePreviewRefresh(30L)
                    }
                    SettingsStore.KEY_SSWEATHERBGALPHA -> {
                        SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to v), broadcast = false, useApply = true, persist = false)
                        val curBorder = SettingsStore.getFloatSafely(SettingsStore.prefs(this@SettingsActivity), SettingsStore.KEY_SSWEATHERBORDERWIDTH, 1.5f)
                        if (focusedElementPreview == "ss_weather") applySpotlightWeatherStyle(v, curBorder, ar, ag, ab)
                        else if (isLivePreviewEnabled()) scheduleLivePreviewRefresh(30L)
                    }
                    else -> {
                        if (isLivePreviewEnabled()) {
                            SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to v), broadcast = false, useApply = true, persist = false)
                            scheduleLivePreviewRefresh(16L)
                        }
                    }
                }
                handler.removeCallbacks(commit)
                pendingSliderCommits.remove(commit)
                pendingSliderCommits.add(commit)
                handler.postDelayed(commit, 150L)
            }
            seekStepHandlers[this] = { delta ->
                val stepSize = step.coerceAtLeast(1)
                val next = (progress + delta * stepSize).coerceIn(0, max)
                if (next != progress) progress = next
                applyProgress(next)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    applyProgress(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                    pendingSliderCommits.remove(commit)
                    savePref(key, latestVal, useApply = true)
                }
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
        detailContainer.addView(wrap)
    }

    private fun addDpSliderRow(label: String, key: String, curDp: Float, minDp: Float, maxDp: Float) {
        val clampedInit = curDp.coerceIn(minDp, maxDp).roundToInt()
        val minInt = minDp.roundToInt()
        val maxInt = maxDp.roundToInt()
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(2) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 14f }
        val valTv = TextView(this).apply { text = "${clampedInit}dp"; setTextColor(accentColor); textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(valTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            tag = "dsl:$key"
            max = (maxInt - minInt).coerceAtLeast(1)
            progress = (clampedInit - minInt).coerceIn(0, max)
            keyProgressIncrement = 1
            isSoundEffectsEnabled = false
            var latestVal = clampedInit.toFloat()
            val commit = object : Runnable {
                override fun run() {
                    pendingSliderCommits.remove(this)
                    savePref(key, latestVal, useApply = true)
                }
            }
            fun applyProgress(p: Int) {
                val vInt = (minInt + p).coerceIn(minInt, maxInt)
                valTv.text = "${vInt}dp"
                latestVal = vInt.toFloat()
                if (isLivePreviewEnabled()) {
                    SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to latestVal), broadcast = false, useApply = true, persist = false)
                    scheduleLivePreviewRefresh(35L)
                }
                handler.removeCallbacks(commit)
                pendingSliderCommits.remove(commit)
                pendingSliderCommits.add(commit)
                handler.postDelayed(commit, 150L)
            }
            seekStepHandlers[this] = { delta ->
                val next = (progress + delta).coerceIn(0, max)
                if (next != progress) progress = next
                applyProgress(next)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    applyProgress(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                    pendingSliderCommits.remove(commit)
                    savePref(key, latestVal, useApply = true)
                }
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
        detailContainer.addView(wrap)
    }

    /** Half-dp precision slider (e.g. 0.0dp..5.0dp for outer glowing dock frame thickness). */
    private fun addFloatDpSliderRow(label: String, key: String, initialDp: Float, minDp: Float, maxDp: Float, stepDp: Float = 0.5f) {
        val clampedInit = initialDp.coerceIn(minDp, maxDp)
        val totalSteps = (((maxDp - minDp) / stepDp).roundToInt()).coerceAtLeast(1)
        val initStep = (((clampedInit - minDp) / stepDp).roundToInt()).coerceIn(0, totalSteps)
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(2) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 14f }
        val valTv = TextView(this).apply {
            text = String.format(Locale.US, "%.1fdp", clampedInit)
            setTextColor(accentColor)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(valTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            tag = "fdsl:$key"
            max = totalSteps
            progress = initStep
            keyProgressIncrement = 1
            isSoundEffectsEnabled = false
            var latestVal = clampedInit
            val commit = object : Runnable {
                override fun run() {
                    pendingSliderCommits.remove(this)
                    savePref(key, latestVal, useApply = true)
                }
            }
            fun applyProgress(p: Int) {
                val v = (minDp + p * stepDp).coerceIn(minDp, maxDp)
                val rounded = ((v * 10f).roundToInt()) / 10f
                valTv.text = String.format(Locale.US, "%.1fdp", rounded)
                latestVal = rounded
                if (isLivePreviewEnabled()) {
                    SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to latestVal), broadcast = false, useApply = true, persist = false)
                    scheduleLivePreviewRefresh(35L)
                }
                handler.removeCallbacks(commit)
                pendingSliderCommits.remove(commit)
                pendingSliderCommits.add(commit)
                handler.postDelayed(commit, 150L)
            }
            seekStepHandlers[this] = { delta ->
                val next = (progress + delta).coerceIn(0, max)
                if (next != progress) progress = next
                applyProgress(next)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    applyProgress(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                    pendingSliderCommits.remove(commit)
                    savePref(key, latestVal, useApply = true)
                }
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
        detailContainer.addView(wrap)
    }

    private fun addFloatPxSliderRow(label: String, key: String, defVal: Float, minVal: Float, maxVal: Float) {
        val sp = SettingsStore.prefs(this)
        val cur = SettingsStore.getFloatSafely(sp, key, defVal).coerceIn(minVal, maxVal)
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(2) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 14f }
        val valTv = TextView(this).apply { text = String.format(Locale.US, "%.1f px", cur); setTextColor(accentColor); textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(valTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            tag = "fpx:$key"
            max = 30
            progress = (((cur - minVal) / (maxVal - minVal).coerceAtLeast(0.01f)) * 30f).roundToInt().coerceIn(0, 30)
            keyProgressIncrement = 1
            isSoundEffectsEnabled = false
            var latestVal = cur
            val commit = object : Runnable {
                override fun run() {
                    pendingSliderCommits.remove(this)
                    savePref(key, latestVal, useApply = true)
                }
            }
            fun applyProgress(p: Int) {
                val clamped = p.coerceIn(0, max)
                val v = minVal + (clamped / 30f) * (maxVal - minVal)
                valTv.text = String.format(Locale.US, "%.1f px", v)
                latestVal = v
                val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
                when (key) {
                    SettingsStore.KEY_WEATHERBORDERTHICKNESS -> {
                        SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to latestVal), broadcast = false, useApply = true, persist = false)
                        val curAlpha = SettingsStore.getFloatSafely(SettingsStore.prefs(this@SettingsActivity), SettingsStore.KEY_WEATHERBGALPHA, 0.62f)
                        applyPreviewWeatherStyle(curAlpha, latestVal, ar, ag, ab)
                        if (focusedElementPreview == "weather") applySpotlightWeatherStyle(curAlpha, latestVal, ar, ag, ab)
                        else if (isLivePreviewEnabled() && activePreviewSectionId() == "topbar") scheduleLivePreviewRefresh(30L)
                    }
                    SettingsStore.KEY_SSWEATHERBORDERWIDTH -> {
                        SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to latestVal), broadcast = false, useApply = true, persist = false)
                        val curAlpha = SettingsStore.getFloatSafely(SettingsStore.prefs(this@SettingsActivity), SettingsStore.KEY_SSWEATHERBGALPHA, 0.62f)
                        if (focusedElementPreview == "ss_weather") applySpotlightWeatherStyle(curAlpha, latestVal, ar, ag, ab)
                        else if (isLivePreviewEnabled()) scheduleLivePreviewRefresh(30L)
                    }
                    else -> {
                        if (isLivePreviewEnabled()) {
                            SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to latestVal), broadcast = false, useApply = true, persist = false)
                            scheduleLivePreviewRefresh(30L)
                        }
                    }
                }
                handler.removeCallbacks(commit)
                pendingSliderCommits.remove(commit)
                pendingSliderCommits.add(commit)
                handler.postDelayed(commit, 150L)
            }
            seekStepHandlers[this] = { delta ->
                val next = (progress + delta).coerceIn(0, max)
                if (next != progress) progress = next
                applyProgress(next)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    applyProgress(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                    pendingSliderCommits.remove(commit)
                    savePref(key, latestVal, useApply = true)
                }
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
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
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(2) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 14f }
        val valTv = TextView(this).apply { text = "$curVal%"; setTextColor(accentColor); textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(valTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            tag = "isl:$key"
            max = (maxVal - minVal).coerceAtLeast(1)
            progress = (curVal - minVal).coerceIn(0, max)
            keyProgressIncrement = 1
            isSoundEffectsEnabled = false
            var latestVal = curVal
            val commit = object : Runnable {
                override fun run() {
                    pendingSliderCommits.remove(this)
                    savePref(key, latestVal, useApply = true)
                }
            }
            fun applyProgress(p: Int) {
                val v = (minVal + p).coerceIn(minVal, maxVal)
                valTv.text = "$v%"
                latestVal = v
                if (isLivePreviewEnabled()) {
                    SettingsStore.updatePrefs(this@SettingsActivity, mapOf(key to latestVal), broadcast = false, useApply = true, persist = false)
                    scheduleLivePreviewRefresh(35L)
                }
                handler.removeCallbacks(commit)
                pendingSliderCommits.remove(commit)
                pendingSliderCommits.add(commit)
                handler.postDelayed(commit, 150L)
            }
            seekStepHandlers[this] = { delta ->
                val next = (progress + delta).coerceIn(0, max)
                if (next != progress) progress = next
                applyProgress(next)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    applyProgress(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                    pendingSliderCommits.remove(commit)
                    savePref(key, latestVal, useApply = true)
                }
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
        detailContainer.addView(wrap)
    }

    /** Dock card/icon size slider displayed in dp (36dp..110dp) and saved to canonical KEY_DOCKSCALE. */
    private fun addDockSizeDpSlider(label: String, curDp: Float, minDp: Float, maxDp: Float) {
        val baseH = 78f
        val clampedInit = curDp.coerceIn(minDp, maxDp).roundToInt()
        val minInt = minDp.roundToInt()
        val maxInt = maxDp.roundToInt()
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(180, 22, 30, 46))
                setStroke(dp(1), Color.rgb(46, 56, 77))
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(2) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 14f }
        val valTv = TextView(this).apply { text = "${clampedInit}dp"; setTextColor(accentColor); textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        top.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(valTv)
        wrap.addView(top)

        val seek = SeekBar(this).apply {
            tag = "dsl:${SettingsStore.KEY_DOCKSCALE}"
            max = (maxInt - minInt).coerceAtLeast(1)
            progress = (clampedInit - minInt).coerceIn(0, max)
            keyProgressIncrement = 2
            isSoundEffectsEnabled = false
            var latestScale = clampedInit / baseH
            val commit = object : Runnable {
                override fun run() {
                    pendingSliderCommits.remove(this)
                    savePref(SettingsStore.KEY_DOCKSCALE, latestScale, useApply = true)
                }
            }
            fun applyProgress(p: Int) {
                val vInt = (minInt + p).coerceIn(minInt, maxInt)
                valTv.text = "${vInt}dp"
                latestScale = vInt / baseH
                if (isLivePreviewEnabled()) {
                    SettingsStore.updatePrefs(this@SettingsActivity, mapOf(SettingsStore.KEY_DOCKSCALE to latestScale), broadcast = false, useApply = true, persist = false)
                    scheduleLivePreviewRefresh(35L)
                }
                handler.removeCallbacks(commit)
                pendingSliderCommits.remove(commit)
                pendingSliderCommits.add(commit)
                handler.postDelayed(commit, 150L)
            }
            seekStepHandlers[this] = { delta ->
                val next = (progress + delta * 2).coerceIn(0, max)
                if (next != progress) progress = next
                applyProgress(next)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    applyProgress(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    handler.removeCallbacks(commit)
                    pendingSliderCommits.remove(commit)
                    savePref(SettingsStore.KEY_DOCKSCALE, latestScale, useApply = true)
                }
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
        detailContainer.addView(wrap)
    }

    /** RTL-aware wrapping horizontal flow layout preventing crushed vertical text and random gaps. */
    private inner class RtlFlowLayout(
        context: Context,
        private val hGapPx: Int,
        private val vGapPx: Int
    ) : ViewGroup(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val maxW = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
                Int.MAX_VALUE
            } else {
                MeasureSpec.getSize(widthMeasureSpec)
            }
            val innerW = (maxW - paddingLeft - paddingRight).coerceAtLeast(1)
            var rowW = 0
            var rowH = 0
            var totalH = paddingTop + paddingBottom
            var maxLineW = 0

            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (child.visibility == View.GONE) continue
                val lp = child.layoutParams
                val cwSpec = if (lp != null && lp.width > 0) {
                    MeasureSpec.makeMeasureSpec(lp.width, MeasureSpec.EXACTLY)
                } else {
                    MeasureSpec.makeMeasureSpec(innerW, MeasureSpec.AT_MOST)
                }
                val chSpec = if (lp != null && lp.height > 0) {
                    MeasureSpec.makeMeasureSpec(lp.height, MeasureSpec.EXACTLY)
                } else {
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                }
                child.measure(cwSpec, chSpec)
                val cw = child.measuredWidth
                val ch = child.measuredHeight

                if (rowW > 0 && rowW + hGapPx + cw > innerW) {
                    totalH += rowH + vGapPx
                    if (rowW > maxLineW) maxLineW = rowW
                    rowW = cw
                    rowH = ch
                } else {
                    if (rowW > 0) rowW += hGapPx
                    rowW += cw
                    if (ch > rowH) rowH = ch
                }
            }
            if (rowH > 0) {
                totalH += rowH
                if (rowW > maxLineW) maxLineW = rowW
            }
            val resolvedW = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) maxW else (maxLineW + paddingLeft + paddingRight)
            setMeasuredDimension(resolvedW, totalH)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val width = r - l
            val innerLeft = paddingLeft
            val innerRight = width - paddingRight
            val innerW = (innerRight - innerLeft).coerceAtLeast(1)
            var curRight = innerRight
            var curTop = paddingTop
            var rowH = 0
            var rowCount = 0

            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (child.visibility == View.GONE) continue
                val cw = child.measuredWidth
                val ch = child.measuredHeight
                if (rowCount > 0 && curRight - cw < innerLeft) {
                    curTop += rowH + vGapPx
                    curRight = innerRight
                    rowH = 0
                    rowCount = 0
                }
                val childRight = curRight.coerceAtMost(innerRight)
                val childLeft = (childRight - cw).coerceAtLeast(innerLeft)
                child.layout(childLeft, curTop, childLeft + cw.coerceAtMost(innerW), curTop + ch)
                curRight = childLeft - hGapPx
                if (ch > rowH) rowH = ch
                rowCount++
            }
        }
    }

    private fun newFlowRow(hGapDp: Int = 6, vGapDp: Int = 5): RtlFlowLayout {
        return RtlFlowLayout(this, dp(hGapDp), dp(vGapDp)).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(4) }
        }
    }

    private fun addChoiceChips(
        label: String,
        options: List<Pair<String, String>>,
        selectedId: String,
        compact: Boolean = false,
        onSelect: (String) -> Unit
    ) {
        addSectionSubtitle(label)
        val flow = newFlowRow(hGapDp = if (compact) 4 else 6, vGapDp = if (compact) 4 else 5)
        var currentSelectedId = selectedId
        val chipRefs = ArrayList<Pair<String, TextView>>(options.size)
        for ((id, textLabel) in options) {
            val chip = TextView(this).apply {
                tag = "chip:$label:$id"
                text = textLabel
                textSize = if (compact) 11.5f else 12.5f
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                minHeight = 0
                minimumHeight = 0
                minWidth = dp(52)
                setPadding(
                    if (compact) dp(8) else dp(11),
                    if (compact) dp(4) else dp(5),
                    if (compact) dp(8) else dp(11),
                    if (compact) dp(4) else dp(5)
                )
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                styleChip(this, focused = false, selected = (id == currentSelectedId))
                setOnFocusChangeListener { _, f -> styleChip(this, f, id == currentSelectedId) }
                setOnClickListener {
                    // In-place selection highlight update without rebuilding detailContainer.
                    currentSelectedId = id
                    for ((cid, cv) in chipRefs) {
                        styleChip(cv, cv.hasFocus(), cid == currentSelectedId)
                    }
                    onSelect(id)
                }
            }
            chipRefs.add(id to chip)
            flow.addView(chip)
        }
        detailContainer.addView(flow)
    }

    private fun addMultiToggleChips(
        options: List<Pair<String, String>>,
        activeSet: Set<String>,
        tagPrefix: String,
        onChange: (LinkedHashSet<String>) -> Unit
    ) {
        val flow = newFlowRow(hGapDp = 6, vGapDp = 5)
        val currentSet = LinkedHashSet(activeSet)
        for ((id, textLabel) in options) {
            val chip = TextView(this).apply {
                tag = "$tagPrefix:$id"
                text = (if (currentSet.contains(id)) "✓ " else "") + textLabel
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                minWidth = dp(58)
                setPadding(dp(11), dp(5), dp(11), dp(5))
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                styleChip(this, focused = false, selected = currentSet.contains(id))
                setOnFocusChangeListener { _, f -> styleChip(this, f, currentSet.contains(id)) }
                setOnClickListener {
                    val nowSel = if (currentSet.contains(id)) {
                        currentSet.remove(id)
                        false
                    } else {
                        currentSet.add(id)
                        true
                    }
                    text = (if (nowSel) "✓ " else "") + textLabel
                    styleChip(this, hasFocus(), nowSel)
                    onChange(LinkedHashSet(currentSet))
                }
            }
            flow.addView(chip)
        }
        detailContainer.addView(flow)
    }

    private fun makeRowAction(label: String, badgeText: String, focusTag: String? = null, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            tag = focusTag ?: "row:$label"
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(2) }
        }
        val left = TextView(this).apply { text = label; textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        val right = TextView(this).apply { text = badgeText; textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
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

    private fun makeActionBtn(label: String, focusTag: String? = null, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            tag = focusTag ?: "btn:$label"
            text = label
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            minWidth = if (label.length <= 3) dp(40) else dp(72)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(if (label.length <= 3) dp(10) else dp(12), dp(5), if (label.length <= 3) dp(10) else dp(12), dp(5))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(5) }
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleChip(this, f, false) }
            setOnClickListener { onClick() }
        }
    }

    private fun styleNavBtn(tv: TextView, focused: Boolean, selected: Boolean) {
        val bg = when {
            focused -> chipFocusedBg
            selected -> navSelectedIdleBg
            else -> chipIdleBg
        }
        tv.background = bg.constantState?.newDrawable()?.mutate() ?: bg
        val textTint = if (focused) Color.rgb(18, 24, 38) else if (selected) accentColor else Color.WHITE
        tv.setTextColor(textTint)
        tv.compoundDrawablesRelative.firstOrNull()?.setTint(textTint)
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

    // ---------------------------------------------------------------------------------------------
    // Helpers & Dialogs
    // ---------------------------------------------------------------------------------------------

    private fun buildGlassDialogShell(title: String): Pair<Dialog, LinearLayout> {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(242, (ar * 0.14f + 22).toInt().coerceAtMost(255), (ag * 0.14f + 30).toInt().coerceAtMost(255), (ab * 0.14f + 48).toInt().coerceAtMost(255)),
                    Color.argb(246, 12, 17, 29)
                )
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1) + 1, Color.argb(175, ar, ag, ab))
            }
        }
        val titleTv = TextView(this).apply {
            text = title
            textSize = 17f
            typeface = NativeResourcePool.getFont(this@SettingsActivity, "amiri", bold = true)
            setTextColor(accentColor)
            setShadowLayer(dp(4).toFloat(), 0f, dp(1).toFloat(), 0xCC000000.toInt())
            setPadding(0, 0, 0, dp(10))
        }
        card.addView(titleTv)
        card.addView(View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.RIGHT_LEFT,
                intArrayOf(accentColor, Color.argb(60, 255, 255, 255), Color.TRANSPARENT)
            )
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1).coerceAtLeast(1)).apply { bottomMargin = dp(10) })
        dialog.setContentView(card)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.58f)
            val w = (resources.displayMetrics.widthPixels * 0.56f).toInt().coerceIn(dp(360), dp(640))
            setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        return dialog to card
    }

    private fun styleGlassDialogBtn(btn: TextView, primary: Boolean) {
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)
        btn.isFocusable = true
        btn.isFocusableInTouchMode = true
        btn.isClickable = true
        btn.isSoundEffectsEnabled = false
        btn.gravity = Gravity.CENTER
        btn.textSize = 13.5f
        btn.typeface = Typeface.DEFAULT_BOLD
        btn.setPadding(dp(18), dp(9), dp(18), dp(9))
        fun apply(focused: Boolean) {
            btn.background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(
                    when {
                        focused -> accentColor
                        primary -> Color.argb(120, ar, ag, ab)
                        else -> Color.argb(90, 30, 41, 59)
                    }
                )
                setStroke(dp(1), if (focused) Color.WHITE else if (primary) accentColor else Color.argb(95, 255, 255, 255))
            }
            btn.setTextColor(if (focused) Color.rgb(10, 14, 24) else Color.WHITE)
        }
        apply(false)
        btn.setOnFocusChangeListener { _, f -> apply(f) }
    }

    private fun showGlassSingleChoice(title: String, items: Array<String>, onPick: (Int) -> Unit) {
        val (dialog, card) = buildGlassDialogShell(title)
        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        items.forEachIndexed { idx, label ->
            val row = TextView(this).apply {
                text = label
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(14), dp(10), dp(14), dp(10))
                fun apply(f: Boolean) {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(if (f) Color.argb(165, ar, ag, ab) else Color.argb(55, 255, 255, 255))
                        setStroke(dp(1), if (f) Color.WHITE else Color.argb(40, 255, 255, 255))
                    }
                    setTextColor(Color.WHITE)
                }
                apply(false)
                setOnFocusChangeListener { _, f -> apply(f) }
                setOnClickListener { dialog.dismiss(); onPick(idx) }
            }
            list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })
        }
        sv.addView(list)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300).coerceAtMost((resources.displayMetrics.heightPixels * 0.52f).toInt())))
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        val cancelBtn = TextView(this).apply { text = "إلغاء"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(cancelBtn, primary = false)
        btnRow.addView(cancelBtn)
        card.addView(btnRow)
        dialog.show()
        list.getChildAt(0)?.post { list.getChildAt(0)?.requestFocus() }
    }

    private fun resolveAdhanPlaybackExtras(adhanId: String): Intent {
        val sp = SettingsStore.prefs(this)
        val effectiveId = if (adhanId.isBlank() || adhanId == "fajr-same") {
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDADHANID, "adhan-makkah-haram")
        } else {
            adhanId
        }
        val root = adhansCache ?: try {
            JSONObject(readAssetText("data/adhan/adhans.json")).also { adhansCache = it }
        } catch (_: Throwable) { null }
        var matched: JSONObject? = null
        val groups = listOf(root?.optJSONArray("famous"), root?.optJSONArray("fajr"))
        for (arr in groups) {
            if (arr == null || matched != null) continue
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("id") == effectiveId) {
                    matched = o
                    break
                }
            }
        }
        fun rawUriForFile(fileName: String?): String {
            if (fileName.isNullOrBlank()) return ""
            val base = fileName.substringBeforeLast(".").trim().lowercase(Locale.US)
            if (base.isEmpty()) return ""
            val resId = resources.getIdentifier(base, "raw", packageName)
            return if (resId != 0) "android.resource://$packageName/$resId" else ""
        }
        val makkahFallbackUri = rawUriForFile("athan_makkah.ogg")
        val primaryLocal = rawUriForFile(matched?.optString("localRaw"))
        val secondaryLocal = rawUriForFile(matched?.optString("localFallbackRaw")).ifBlank { makkahFallbackUri }
        val remotePrimary = matched?.optString("audioUrl")?.trim().orEmpty()
        val remoteSecondary = matched?.optString("fallbackAudioUrl")?.trim().orEmpty()

        return Intent(this, AdhanAudioService::class.java).apply {
            putExtra("url", primaryLocal.ifBlank { secondaryLocal }.ifBlank { remotePrimary })
            putExtra("fallbackUrl", secondaryLocal)
            putExtra("remoteUrl", remotePrimary)
            putExtra("remoteFallbackUrl", remoteSecondary)
            putExtra("adhanId", effectiveId)
        }
    }

    private fun startAdhanAudioPreview(adhanId: String, shortMode: Boolean, isTest: Boolean) {
        val intent = resolveAdhanPlaybackExtras(adhanId).apply {
            putExtra("shortMode", shortMode)
            putExtra("isTest", isTest)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        } catch (_: Throwable) {
            try { startService(intent) } catch (_: Throwable) { }
        }
    }

    private fun showMuadhdhinSelectorDialog() {
        val (dialog, card) = buildGlassDialogShell("اختر صوت المؤذن")
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        val sp = SettingsStore.prefs(this)
        val curAdhanId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDADHANID, "adhan-makkah-haram")

        val adhanRoot = adhansCache ?: try { JSONObject(readAssetText("data/adhan/adhans.json")).also { adhansCache = it } } catch (_: Throwable) { null }
        val famous = adhanRoot?.optJSONArray("famous") ?: JSONArray()

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        sv.addView(listLayout)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280).coerceAtMost((resources.displayMetrics.heightPixels * 0.48f).toInt())))

        for (i in 0 until famous.length()) {
            val o = famous.optJSONObject(i) ?: continue
            val id = o.optString("id")
            val name = o.optString("name")
            val isCur = id == curAdhanId
            val row = TextView(this).apply {
                text = "$name${if (isCur) "  ✓ محدد" else ""}"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(14), dp(10), dp(14), dp(10))
                fun applyStyle(f: Boolean) {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(if (f) Color.argb(185, ar, ag, ab) else if (isCur) Color.argb(85, ar, ag, ab) else Color.argb(45, 255, 255, 255))
                        setStroke(dp(1), if (f) Color.WHITE else if (isCur) accentColor else Color.argb(38, 255, 255, 255))
                    }
                    setTextColor(Color.WHITE)
                }
                applyStyle(false)
                setOnFocusChangeListener { _, f -> applyStyle(f) }
                setOnClickListener {
                    savePref(SettingsStore.KEY_SELECTEDADHANID, id)
                    AthanScheduler.scheduleAll(this@SettingsActivity)
                    startAdhanAudioPreview(id, shortMode = true, isTest = true)
                    Toast.makeText(this@SettingsActivity, "جاري تشغيل معاينة: $name", Toast.LENGTH_SHORT).show()
                    updateLivePreview()
                    dialog.dismiss()
                    rerenderKeepFocus("adh:muadhdhin_btn")
                }
            }
            listLayout.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
        }

        val btnRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        val cancelBtn2 = TextView(this).apply { text = "إغلاق"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(cancelBtn2, primary = false)
        btnRow2.addView(cancelBtn2)
        card.addView(btnRow2)
        dialog.show()
        listLayout.getChildAt(0)?.post { listLayout.getChildAt(0)?.requestFocus() }
    }

    private fun showFajrMuadhdhinSelectorDialog() {
        val (dialog, card) = buildGlassDialogShell("اختر مؤذن الفجر")
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        val sp = SettingsStore.prefs(this)
        val curFajrId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDFAJRADHANID, "fajr-same")

        val adhanRoot = adhansCache ?: try { JSONObject(readAssetText("data/adhan/adhans.json")).also { adhansCache = it } } catch (_: Throwable) { null }
        val fajrArr = adhanRoot?.optJSONArray("fajr") ?: JSONArray()

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        sv.addView(listLayout)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280).coerceAtMost((resources.displayMetrics.heightPixels * 0.48f).toInt())))

        for (i in 0 until fajrArr.length()) {
            val o = fajrArr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            val name = o.optString("name")
            val isCur = id == curFajrId
            val row = TextView(this).apply {
                text = "$name${if (isCur) "  ✓ محدد" else ""}"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(14), dp(10), dp(14), dp(10))
                fun applyStyle(f: Boolean) {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(if (f) Color.argb(185, ar, ag, ab) else if (isCur) Color.argb(85, ar, ag, ab) else Color.argb(45, 255, 255, 255))
                        setStroke(dp(1), if (f) Color.WHITE else if (isCur) accentColor else Color.argb(38, 255, 255, 255))
                    }
                    setTextColor(Color.WHITE)
                }
                applyStyle(false)
                setOnFocusChangeListener { _, f -> applyStyle(f) }
                setOnClickListener {
                    savePref(SettingsStore.KEY_SELECTEDFAJRADHANID, id)
                    AthanScheduler.scheduleAll(this@SettingsActivity)
                    startAdhanAudioPreview(id, shortMode = true, isTest = true)
                    Toast.makeText(this@SettingsActivity, "جاري تشغيل معاينة: $name", Toast.LENGTH_SHORT).show()
                    updateLivePreview()
                    dialog.dismiss()
                    rerenderKeepFocus("adh:fajr_btn")
                }
            }
            listLayout.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
        }

        val btnRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        val cancelBtn2 = TextView(this).apply { text = "إغلاق"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(cancelBtn2, primary = false)
        btnRow2.addView(cancelBtn2)
        card.addView(btnRow2)
        dialog.show()
        listLayout.getChildAt(0)?.post { listLayout.getChildAt(0)?.requestFocus() }
    }

    private fun showCalculationMethodDialog() {
        val (dialog, card) = buildGlassDialogShell("طريقة حساب المواقيت")
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        val sp = SettingsStore.prefs(this)
        val curMethodId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYERMETHOD, "auto")

        val adhanRoot = adhansCache ?: try { JSONObject(readAssetText("data/adhan/adhans.json")).also { adhansCache = it } } catch (_: Throwable) { null }
        val methodsArr = adhanRoot?.optJSONArray("prayerCalculationMethods") ?: JSONArray()
        val methodPairs = if (methodsArr.length() > 0) {
            (0 until methodsArr.length()).mapNotNull { i -> methodsArr.optJSONObject(i)?.let { it.optString("id") to it.optString("label") } }
        } else {
            listOf("auto" to "تلقائي حسب البلد", "4" to "أم القرى", "3" to "رابطة العالم الإسلامي", "5" to "الهيئة المصرية")
        }

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        sv.addView(listLayout)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280).coerceAtMost((resources.displayMetrics.heightPixels * 0.48f).toInt())))

        for ((id, label) in methodPairs) {
            val isCur = id == curMethodId
            val row = TextView(this).apply {
                text = "$label${if (isCur) "  ✓ محددة" else ""}"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(14), dp(10), dp(14), dp(10))
                fun applyStyle(f: Boolean) {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(if (f) Color.argb(185, ar, ag, ab) else if (isCur) Color.argb(85, ar, ag, ab) else Color.argb(45, 255, 255, 255))
                        setStroke(dp(1), if (f) Color.WHITE else if (isCur) accentColor else Color.argb(38, 255, 255, 255))
                    }
                    setTextColor(Color.WHITE)
                }
                applyStyle(false)
                setOnFocusChangeListener { _, f -> applyStyle(f) }
                setOnClickListener {
                    savePref(SettingsStore.KEY_PRAYERMETHOD, id)
                    AthanScheduler.scheduleAll(this@SettingsActivity)
                    updateLivePreview()
                    dialog.dismiss()
                    rerenderKeepFocus("adh:method_btn")
                }
            }
            listLayout.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
        }

        val btnRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        val cancelBtn2 = TextView(this).apply { text = "إغلاق"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(cancelBtn2, primary = false)
        btnRow2.addView(cancelBtn2)
        card.addView(btnRow2)
        dialog.show()
        listLayout.getChildAt(0)?.post { listLayout.getChildAt(0)?.requestFocus() }
    }

    private fun showGlassMultiChoice(title: String, items: Array<String>, checked: BooleanArray, onSave: () -> Unit) {
        val (dialog, card) = buildGlassDialogShell(title)
        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        items.forEachIndexed { idx, label ->
            val row = TextView(this).apply {
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(14), dp(10), dp(14), dp(10))
                fun apply(f: Boolean) {
                    val on = checked[idx]
                    text = "${if (on) "☑" else "☐"}  $label"
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(when {
                            f -> Color.argb(175, ar, ag, ab)
                            on -> Color.argb(80, ar, ag, ab)
                            else -> Color.argb(45, 255, 255, 255)
                        })
                        setStroke(dp(1), if (f) Color.WHITE else if (on) accentColor else Color.argb(38, 255, 255, 255))
                    }
                    setTextColor(Color.WHITE)
                }
                apply(false)
                setOnFocusChangeListener { _, f -> apply(f) }
                setOnClickListener {
                    checked[idx] = !checked[idx]
                    apply(hasFocus())
                }
            }
            list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })
        }
        sv.addView(list)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300).coerceAtMost((resources.displayMetrics.heightPixels * 0.50f).toInt())))
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        val saveBtn = TextView(this).apply { text = "تم / حفظ"; setOnClickListener { dialog.dismiss(); onSave() } }
        val cancelBtn = TextView(this).apply { text = "إلغاء"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(saveBtn, primary = true)
        styleGlassDialogBtn(cancelBtn, primary = false)
        btnRow.addView(cancelBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        btnRow.addView(saveBtn)
        card.addView(btnRow)
        dialog.show()
        list.getChildAt(0)?.post { list.getChildAt(0)?.requestFocus() }
    }

    private fun showGlassMessageDialog(
        title: String,
        message: String,
        positiveLabel: String,
        onPositive: () -> Unit,
        neutralLabel: String? = null,
        onNeutral: (() -> Unit)? = null
    ) {
        val (dialog, card) = buildGlassDialogShell(title)
        card.addView(TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(Color.argb(235, 241, 245, 249))
            setPadding(0, 0, 0, dp(14))
        })
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }
        val cancelBtn = TextView(this).apply { text = "إلغاء"; setOnClickListener { dialog.dismiss() } }
        styleGlassDialogBtn(cancelBtn, primary = false)
        btnRow.addView(cancelBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        if (!neutralLabel.isNullOrBlank() && onNeutral != null) {
            val nBtn = TextView(this).apply { text = neutralLabel; setOnClickListener { dialog.dismiss(); onNeutral() } }
            styleGlassDialogBtn(nBtn, primary = false)
            btnRow.addView(nBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
        val posBtn = TextView(this).apply { text = positiveLabel; setOnClickListener { dialog.dismiss(); onPositive() } }
        styleGlassDialogBtn(posBtn, primary = true)
        btnRow.addView(posBtn)
        card.addView(btnRow)
        dialog.show()
        posBtn.post { posBtn.requestFocus() }
    }

    private fun showGlassInputDialog(
        title: String,
        hints: List<Pair<String, String>>,
        positiveLabel: String = "حفظ",
        singleLine: Boolean = true,
        onSubmit: (List<String>) -> Unit
    ) {
        val (dialog, card) = buildGlassDialogShell(title)
        val fields = ArrayList<EditText>()
        for ((h, initVal) in hints) {
            val et = EditText(this).apply {
                hint = h
                setText(initVal)
                isSingleLine = singleLine
                if (!singleLine) { minLines = 3; maxLines = 6; gravity = Gravity.TOP or Gravity.START }
                setTextColor(Color.WHITE)
                setHintTextColor(Color.argb(145, 203, 213, 225))
                textSize = 14f
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(Color.argb(95, 10, 15, 28))
                    setStroke(dp(1), Color.argb(115, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                }
            }
            fields.add(et)
            card.addView(et, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })
        }
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(4), 0, 0) }
        val cancelBtn = TextView(this).apply { text = "إلغاء"; setOnClickListener { dialog.dismiss() } }
        val saveBtn = TextView(this).apply { text = positiveLabel; setOnClickListener { dialog.dismiss(); onSubmit(fields.map { it.text?.toString() ?: "" }) } }
        styleGlassDialogBtn(cancelBtn, primary = false)
        styleGlassDialogBtn(saveBtn, primary = true)
        btnRow.addView(cancelBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        btnRow.addView(saveBtn)
        card.addView(btnRow)
        dialog.show()
        fields.firstOrNull()?.post { fields.firstOrNull()?.requestFocus() }
    }

    private fun promptOneInput(title: String, hint: String, initial: String, onDone: (String) -> Unit) {
        showGlassInputDialog(title, listOf(hint to initial), positiveLabel = "حفظ") { values ->
            onDone(values.firstOrNull().orEmpty())
        }
    }

    private fun promptTwoInputs(title: String, hint1: String, init1: String, hint2: String, init2: String, onDone: (String, String) -> Unit) {
        showGlassInputDialog(title, listOf(hint1 to init1, hint2 to init2), positiveLabel = "حفظ") { values ->
            onDone(values.getOrNull(0).orEmpty(), values.getOrNull(1).orEmpty())
        }
    }

    private fun markSessionDirty(vararg keys: String) {
        synchronized(sessionDirtyKeys) {
            for (k in keys) sessionDirtyKeys.add(k)
        }
        synchronized(dirtyKeys) {
            for (k in keys) dirtyKeys.add(k)
        }
        settingsDirty = true
    }

    private fun markSessionDirty(keys: Collection<String>) {
        synchronized(sessionDirtyKeys) {
            sessionDirtyKeys.addAll(keys)
        }
        synchronized(dirtyKeys) {
            dirtyKeys.addAll(keys)
        }
        settingsDirty = true
    }

    private fun savePref(key: String, value: Any?, useApply: Boolean = true) {
        val updates = LinkedHashMap<String, Any?>()
        updates[key] = value
        if (key == SettingsStore.KEY_WALLPAPERIDX ||
            key == SettingsStore.KEY_THEMECOLORMODE ||
            key == SettingsStore.KEY_COLORPULLDEGREE
        ) {
            updates[SettingsStore.KEY_RESOLVEDACCENTRGB] = null
        }
        // Coalesce rapid slider/control writes via debounced batch commit (~80ms) while updating memory cache instantly.
        SettingsStore.updatePrefsDebounced(this, updates, broadcast = false, persist = false)
        markSessionDirty(updates.keys)
        // Push live-wallpaper settings to the installed add-on (if any).
        if (key.startsWith("liveWp")) {
            try {
                val i = Intent("com.wael.tvlauncher.livewallpapers.SYNC_SETTINGS")
                i.setPackage("com.wael.tvlauncher.livewallpapers")
                when (key) {
                    SettingsStore.KEY_LIVEWP_SOURCE -> i.putExtra("liveWpSource", value?.toString())
                    SettingsStore.KEY_LIVEWP_SOUND -> i.putExtra("liveWpSound", value?.toString())
                    SettingsStore.KEY_LIVEWP_ROTATE_MIN -> i.putExtra("liveWpRotateMin", (value as? Number)?.toInt() ?: value?.toString()?.toIntOrNull() ?: 0)
                    SettingsStore.KEY_LIVEWP_TIMER_MIN -> i.putExtra("liveWpTimerMin", (value as? Number)?.toInt() ?: value?.toString()?.toIntOrNull() ?: 0)
                    SettingsStore.KEY_LIVEWP_SCREENSAVER_MIN -> i.putExtra("liveWpScreensaverMin", (value as? Number)?.toInt() ?: value?.toString()?.toIntOrNull() ?: 10)
                }
                sendBroadcast(i)
            } catch (_: Throwable) { }
        }
        if (isLivePreviewEnabled() && key != KEY_LIVE_PREVIEW_ENABLED) {
            scheduleLivePreviewRefresh(0L)
        }
    }

    private fun flushPendingSliders() {
        if (pendingSliderCommits.isEmpty()) return
        for (r in ArrayList(pendingSliderCommits)) {
            try {
                handler.removeCallbacks(r)
                r.run()
            } catch (_: Throwable) { }
        }
        pendingSliderCommits.clear()
    }

    private val inBitmapPool = java.util.Collections.synchronizedList(ArrayList<Bitmap>())

    private fun releaseBitmapToPool(bmp: Bitmap?) {
        if (bmp == null || bmp.isRecycled) return
        if (!bmp.isMutable) {
            try { bmp.recycle() } catch (_: Throwable) { }
            return
        }
        synchronized(inBitmapPool) {
            if (inBitmapPool.size < 4) {
                inBitmapPool.add(bmp)
            } else {
                try { bmp.recycle() } catch (_: Throwable) { }
            }
        }
    }

    private fun findReusableBitmap(targetW: Int, targetH: Int, sampleSize: Int): Bitmap? {
        val neededBytes = ((targetW / sampleSize.coerceAtLeast(1)).coerceAtLeast(1) *
            (targetH / sampleSize.coerceAtLeast(1)).coerceAtLeast(1) * 4)
        synchronized(inBitmapPool) {
            val it = inBitmapPool.iterator()
            while (it.hasNext()) {
                val candidate = it.next()
                if (candidate.isRecycled || !candidate.isMutable) {
                    it.remove()
                    continue
                }
                if (candidate.allocationByteCount >= neededBytes) {
                    it.remove()
                    return candidate
                }
            }
        }
        return null
    }

    /** Decode an image scaled down to roughly reqW x reqH using inSampleSize + inBitmap reuse pool. */
    private fun decodeSampledBitmap(bytes: ByteArray, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val w = bounds.outWidth.coerceAtLeast(1)
            val h = bounds.outHeight.coerceAtLeast(1)
            var sample = 1
            while (w / (sample * 2) >= reqW.coerceAtLeast(1) && h / (sample * 2) >= reqH.coerceAtLeast(1)) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inMutable = true
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inBitmap = findReusableBitmap(w, h, sample)
            }
            try {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } catch (_: IllegalArgumentException) {
                // Fallback cleanly if driver rejects reused inBitmap dimensions/format.
                opts.inBitmap = null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun flushDirtySettings() {
        val hasDirty = synchronized(dirtyKeys) {
            if (!settingsDirty && dirtyKeys.isEmpty()) false else {
                dirtyKeys.clear()
                true
            }
        }
        settingsDirty = false
        if (!hasDirty) return
        val appCtx = applicationContext
        // Persist internal launcher_state.json + silent external backup off the UI thread.
        // Do NOT broadcast to the paused MainActivity WebView while still inside Settings!
        try {
            persistExecutor.execute {
                try { SettingsStore.savePersistentState(appCtx) } catch (_: Throwable) { }
            }
        } catch (_: Throwable) { }
    }

    private fun dispatchSessionBatchIfNeeded(markSessionSent: Boolean = true) {
        if (markSessionSent && sessionBatchSent) return
        val changedList = synchronized(sessionDirtyKeys) {
            if (sessionDirtyKeys.isEmpty()) return
            val copy = ArrayList(sessionDirtyKeys)
            sessionDirtyKeys.clear()
            copy
        }
        if (markSessionSent) sessionBatchSent = true
        val appCtx = applicationContext
        try {
            val intent = android.content.Intent("com.wael.tvlauncher.SETTINGS_CHANGED")
                .setPackage(packageName)
                .putExtra("isSessionBatch", true)
                .putStringArrayListExtra("changedKeys", changedList)
            appCtx.sendBroadcast(intent)
        } catch (_: Throwable) { }
    }

    private fun readCompatFloat(sp: SharedPreferences, key: String, def: Float): Float {
        return try {
            val raw = sp.all[key]
            when (raw) {
                is Boolean -> if (raw) def else 0.0f
                is Number -> raw.toFloat()
                is String -> raw.trim().toFloatOrNull() ?: def
                else -> def
            }
        } catch (_: Throwable) {
            def
        }
    }

    private fun parseJsonArrayPref(sp: SharedPreferences, key: String): JSONArray {
        val raw = SettingsStore.getStringSafely(sp, key, "[]")
        return try { if (raw.trim().startsWith("[")) JSONArray(raw) else JSONArray() } catch (_: Throwable) { JSONArray() }
    }

    private fun parseJsonObjectPref(sp: SharedPreferences, key: String): JSONObject {
        val raw = SettingsStore.getStringSafely(sp, key, "{}")
        return try { if (raw.trim().startsWith("{")) JSONObject(raw) else JSONObject() } catch (_: Throwable) { JSONObject() }
    }

    private fun cloneJsonArray(arr: JSONArray): JSONArray =
        try { JSONArray(arr.toString()) } catch (_: Throwable) { JSONArray() }

    private fun parseStringListPref(sp: SharedPreferences, key: String, fallback: List<String>): List<String> {
        val arr = parseJsonArrayPref(sp, key)
        if (arr.length() == 0) return fallback
        val list = ArrayList<String>()
        for (i in 0 until arr.length()) arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { list.add(it) }
        return if (list.isEmpty()) fallback else list
    }

    private fun parseStringSet(raw: String): LinkedHashSet<String> {
        val set = LinkedHashSet<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { set.add(it) }
        } catch (_: Throwable) { }
        return set
    }

    private fun normalizeFontKey(k: String): String = when (k.lowercase(Locale.US)) {
        "ibm" -> "ibmplex"
        "kufi" -> "notokufi"
        else -> k
    }

    private fun loadTypefaceSafe(fontKey: String, bold: Boolean): Typeface {
        val clean = fontKey.lowercase(Locale.US)
        if (clean == "thmanyah" || clean == "thmanyah-regular" || clean == "thmanyah-display") {
            return loadAssetTypeface(
                if (bold) "fonts/ThmanyahDisplay-Bold.otf" else "fonts/Thmanyah-Regular.otf",
                "tajawal"
            )
        }
        val resId = when (clean) {
            "tajawal" -> if (bold) SharedR.font.tajawal_700 else SharedR.font.tajawal_400
            "amiri" -> if (bold) SharedR.font.amiri_700 else SharedR.font.amiri_400
            "almarai" -> if (bold) SharedR.font.almarai_700 else SharedR.font.almarai_400
            "rubik" -> if (bold) SharedR.font.rubik_700 else SharedR.font.rubik_400
            "readex", "readex_pro" -> if (bold) SharedR.font.readex_pro_700 else SharedR.font.readex_pro_400
            "ibm", "ibmplex", "ibm_plex_sans_arabic" -> if (bold) SharedR.font.ibm_plex_sans_arabic_700 else SharedR.font.ibm_plex_sans_arabic_400
            "kufi", "notokufi", "noto_kufi_arabic" -> if (bold) SharedR.font.noto_kufi_arabic_700 else SharedR.font.noto_kufi_arabic_400
            "scheherazade", "scheherazade_new" -> if (bold) SharedR.font.scheherazade_new_700 else SharedR.font.scheherazade_new_400
            else -> if (bold) SharedR.font.cairo_700 else SharedR.font.cairo_400
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) resources.getFont(resId)
            else if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        } catch (_: Throwable) {
            if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    private fun loadAssetTypeface(assetPath: String, fallbackFontKey: String): Typeface {
        return try {
            Typeface.createFromAsset(assets, assetPath)
        } catch (_: Throwable) {
            loadTypefaceSafe(fallbackFontKey, bold = true)
        }
    }

    private fun applyPreviewClockGradient(tv: TextView, accent: Int, dir: String) {
        tv.post {
            val w = tv.width.toFloat().coerceAtLeast(1f)
            val h = tv.height.toFloat().coerceAtLeast(1f)
            val ar = Color.red(accent); val ag = Color.green(accent); val ab = Color.blue(accent)
            val light = Color.rgb(
                (ar + (255 - ar) * 0.45f).toInt().coerceIn(0, 255),
                (ag + (255 - ag) * 0.45f).toInt().coerceIn(0, 255),
                (ab + (255 - ab) * 0.45f).toInt().coerceIn(0, 255)
            )
            val (x0, y0, x1, y1) = when (dir) {
                "to-left" -> floatArrayOf(w, 0f, 0f, 0f)
                "to-right" -> floatArrayOf(0f, 0f, w, 0f)
                "to-top" -> floatArrayOf(0f, h, 0f, 0f)
                else -> floatArrayOf(0f, 0f, 0f, h) // to-bottom
            }
            tv.paint.shader = android.graphics.LinearGradient(
                x0, y0, x1, y1,
                intArrayOf(Color.WHITE, Color.WHITE, light, accent, accent),
                floatArrayOf(0f, 0.30f, 0.46f, 0.72f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            tv.invalidate()
        }
    }

    private fun isCalligraphyClockStyle(style: String): Boolean =
        style == "ruqaa" || style == "kufi" || style == "amiri" || style == "diwani" || style == "arabic-thin"

    /** Native preview clock string with Arabic period (ص/م) and no Latin AM/PM leakage. */
    private fun formatNativeClockText(use24: Boolean, clockNum: String, clockStyle: String, tz: java.util.TimeZone): String {
        val cal = Calendar.getInstance(tz).apply { time = Date() }
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val mm = cal.get(Calendar.MINUTE)
        val mmStr = if (mm < 10) "0$mm" else mm.toString()
        val timePart = if (use24) {
            val hh = if (h24 < 10) "0$h24" else h24.toString()
            "$hh:$mmStr"
        } else {
            val h12 = if (h24 % 12 == 0) 12 else h24 % 12
            "$h12:$mmStr"
        }
        val period = if (use24) "" else if (h24 >= 12) " م" else " ص"
        val raw = timePart + period
        val normNum = clockNum.trim().lowercase(Locale.US)
        return if (normNum in setOf("ar", "arab", "arabic", "eastern") || isCalligraphyClockStyle(clockStyle)) toArabicDigits(raw) else raw
    }

    private fun toArabicDigits(s: String): String {
        val arab = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder(s.length)
        for (ch in s) if (ch in '0'..'9') sb.append(arab[ch - '0']) else sb.append(ch)
        return sb.toString()
    }

    private fun readLocationJson(): JSONObject {
        val raw = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_LOCATION, "")
        val obj = try { JSONObject(raw) } catch (_: Throwable) { JSONObject() }
        if (obj.optString("cityName").isBlank() || obj.optString("countryName").isBlank()) {
            obj.put("cityId", "jericho")
            obj.put("cityName", "أريحا")
            obj.put("countryCode", "PS")
            obj.put("countryName", "فلسطين")
            obj.put("lat", 31.8667)
            obj.put("lon", 35.45)
            obj.put("timeZone", "Asia/Hebron")
            obj.put("method", 4)
            obj.put("gl", "PS")
            obj.put("ceid", "PS:ar")
            obj.put("source", "default")
        }
        return obj
    }

    private fun readAssetText(path: String): String {
        return try { assets.open(path).bufferedReader(StandardCharsets.UTF_8).use { it.readText() } } catch (_: Throwable) { "" }
    }

    private fun launchFirst(vararg intents: Intent) {
        for (i in intents) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(i)
                return
            } catch (_: Throwable) { }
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
            } catch (_: Throwable) { }
        }
        launchFirst(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    private fun resolveNetworkType(): String {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "غير محدد"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "غير متصل"
                when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "كابل Ethernet"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                    else -> "متصل"
                }
            } else "متصل"
        } catch (_: Throwable) { "متصل" }
    }

    private fun resolveDeviceIp(): String {
        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val ip = wm?.connectionInfo?.ipAddress ?: 0
            if (ip != 0) return "${ip and 0xff}.${(ip shr 8) and 0xff}.${(ip shr 16) and 0xff}.${(ip shr 24) and 0xff}"
        } catch (_: Throwable) { }
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) addr.hostAddress?.let { if (it.isNotBlank()) return it }
                }
            }
        } catch (_: Throwable) { }
        return ""
    }

    private fun runQuickSelfCheck(): String {
        val checks = listOf(
            "المدن" to "data/cities/cities.json",
            "المصحف" to "quran/pages.txt",
            "الحديث" to "hadith/index.txt",
            "الأذكار" to "adhkar/adhkar.txt",
            "الأذان" to "data/adhan/adhans.json",
            "الإذاعات" to "data/radio/radios.json",
            "الخطوط" to "data/main/fonts_main.json",
            "الأخبار" to "data/main/news.json"
        )
        val ok = checks.count { (_, p) -> try { assets.open(p).close(); true } catch (_: Throwable) { false } }
        return "سليم ($ok / ${checks.size} حزمة أصول نشطة)  •  16 قسماً أصلياً جاهزاً (100% Native)"
    }

    private fun startClockTicker() {
        val r = object : Runnable {
            override fun run() {
                if (!isFinishing) {
                    updateClockTickOnly()
                    handler.postDelayed(this, 1000L)
                }
            }
        }
        clockRunnable = r
        handler.postDelayed(r, 1000L)
    }

    private fun ensureChildVisibleInScroll(sv: ScrollView, container: ViewGroup, target: View) {
        sv.post {
            if (isFinishing || !target.isAttachedToWindow) return@post
            val r = android.graphics.Rect(0, 0, target.width, target.height)
            try { container.offsetDescendantRectToMyCoords(target, r) } catch (_: Throwable) { return@post }
            val viewH = sv.height
            if (viewH <= 0) return@post
            val padTop = dp(24)
            val padBot = dp(38)
            val curY = sv.scrollY
            if (r.top - padTop < curY) {
                sv.smoothScrollTo(0, (r.top - padTop).coerceAtLeast(0))
            } else if (r.bottom + padBot > curY + viewH) {
                sv.smoothScrollTo(0, (r.bottom + padBot - viewH).coerceAtLeast(0))
            }
        }
    }

    private fun collectFocusables(group: ViewGroup, out: MutableList<View>) {
        for (i in 0 until group.childCount) {
            val v = group.getChildAt(i)
            if (v.visibility != View.VISIBLE) continue
            if (v.isFocusable) out.add(v)
            if (v is ViewGroup && v.descendantFocusability != ViewGroup.FOCUS_BLOCK_DESCENDANTS) {
                collectFocusables(v, out)
            }
        }
    }

    private fun findVerticalRowFallback(cur: View, down: Boolean): View? {
        val list = ArrayList<View>()
        collectFocusables(detailContainer, list)
        if (list.isEmpty()) return null
        val curRect = android.graphics.Rect(0, 0, cur.width, cur.height)
        try { detailContainer.offsetDescendantRectToMyCoords(cur, curRect) } catch (_: Throwable) { return null }
        val curCx = curRect.centerX()

        var bestBandY: Int? = null
        val candidates = ArrayList<Pair<View, android.graphics.Rect>>()
        for (v in list) {
            if (v === cur) continue
            val r = android.graphics.Rect(0, 0, v.width, v.height)
            try { detailContainer.offsetDescendantRectToMyCoords(v, r) } catch (_: Throwable) { continue }
            if (down && r.top > curRect.bottom - dp(4)) {
                candidates.add(v to r)
                if (bestBandY == null || r.top < bestBandY) bestBandY = r.top
            } else if (!down && r.bottom < curRect.top + dp(4)) {
                candidates.add(v to r)
                if (bestBandY == null || r.bottom > bestBandY) bestBandY = r.bottom
            }
        }
        val bandY = bestBandY ?: return null
        val tolerance = dp(18)
        val band = candidates.filter { (_, r) ->
            if (down) kotlin.math.abs(r.top - bandY) <= tolerance else kotlin.math.abs(r.bottom - bandY) <= tolerance
        }
        return band.minByOrNull { (_, r) -> kotlin.math.abs(r.centerX() - curCx) }?.first
    }

    /** Show a live in-Activity floating preview of the chosen Adhan (4 styles) or Reminder (3 button-free styles). */
    private fun showLiveOverlayPreview(isReminder: Boolean) {
        dismissLiveOverlayPreview()
        val prevFocus = currentFocus
        livePreviewIsReminder = isReminder
        val styleId = if (isReminder) {
            OverlayDesignBuilder.getSelectedReminderStyle(this)
        } else {
            OverlayDesignBuilder.getSelectedAdhanStyle(this)
        }
        val city = readLocationJson().optString("cityName", "أريحا")
        val backdrop = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(if (isReminder) Color.argb(65, 4, 8, 16) else Color.argb(128, 4, 8, 16))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            tag = prevFocus
        }
        val card = if (isReminder) {
            OverlayDesignBuilder.buildReminderCard(
                context = this,
                styleId = styleId,
                title = "تذكير تجريبي",
                body = "تبقى 10 دقائق على صلاة العصر",
                meta = city,
                accentColor = accentColor
            )
        } else {
            OverlayDesignBuilder.buildAdhanCard(
                context = this,
                styleId = styleId,
                prayer = "dhuhr",
                time = "12:15 م · معاينة",
                city = city,
                accentColor = accentColor,
                animOut = livePreviewAnimators
            )
        }
        val gravity = if (isReminder) {
            OverlayDesignBuilder.windowGravityForReminder(styleId)
        } else {
            OverlayDesignBuilder.windowGravityForAdhan(styleId)
        }
        val topMargin = dp(
            if (isReminder) OverlayDesignBuilder.windowTopOffsetDpForReminder(styleId)
            else OverlayDesignBuilder.windowTopOffsetDpForAdhan(styleId)
        )
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            this.gravity = gravity
            this.topMargin = topMargin
            if (isReminder && styleId == "side-card") marginEnd = dp(24)
        }
        backdrop.addView(card, lp)
        if (!isReminder) {
            backdrop.setOnClickListener { dismissLiveOverlayPreview() }
        }
        livePreviewOverlay = backdrop
        activityRootFrame.addView(
            backdrop,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        card.alpha = 0f
        card.animate().alpha(1f).setDuration(200L).start()
        backdrop.post { backdrop.requestFocus() }
        val autoHide = Runnable { dismissLiveOverlayPreview() }
        livePreviewAutoHide = autoHide
        backdrop.postDelayed(autoHide, if (isReminder) 9000L else 14000L)
    }

    private fun dismissLiveOverlayPreview() {
        livePreviewAutoHide?.let { r -> livePreviewOverlay?.removeCallbacks(r) }
        livePreviewAutoHide = null
        livePreviewAnimators.forEach { try { it.cancel() } catch (_: Throwable) { } }
        livePreviewAnimators.clear()
        val ov = livePreviewOverlay ?: return
        livePreviewOverlay = null
        val restore = ov.tag as? View
        try {
            ov.animate().cancel()
            activityRootFrame.removeView(ov)
        } catch (_: Throwable) { }
        if (restore != null && restore.isAttachedToWindow) {
            try { restore.requestFocus() } catch (_: Throwable) { }
        } else {
            lastDetailFocus?.takeIf { it.isAttachedToWindow && isInsideDetail(it) }?.let {
                try { it.requestFocus() } catch (_: Throwable) { }
            }
        }
    }

    /**
     * Lock nextFocusRight on every focusable child inside detailContainer so pressing RIGHT
     * from the rightmost column edge can NEVER escape to the main sections nav list.
     * Only KEYCODE_BACK returns focus from detail content to the sections nav list.
     */
    private fun lockDetailRightFocus() {
        val list = ArrayList<View>()
        collectFocusables(detailContainer, list)
        if (list.isEmpty()) return
        val items = ArrayList<Pair<View, android.graphics.Rect>>()
        for (v in list) {
            if (v.id == View.NO_ID) v.id = View.generateViewId()
            val r = android.graphics.Rect(0, 0, v.width, v.height)
            try { detailContainer.offsetDescendantRectToMyCoords(v, r) } catch (_: Throwable) { continue }
            items.add(v to r)
        }
        if (items.isEmpty()) return
        val visited = BooleanArray(items.size)
        val bandTol = dp(18)
        for (i in items.indices) {
            if (visited[i]) continue
            val band = ArrayList<Pair<View, android.graphics.Rect>>()
            val baseCy = items[i].second.centerY()
            for (j in items.indices) {
                if (!visited[j] && kotlin.math.abs(items[j].second.centerY() - baseCy) <= bandTol) {
                    visited[j] = true
                    band.add(items[j])
                }
            }
            // Sort strictly right-to-left (highest right edge first)
            band.sortByDescending { it.second.right }
            band.forEachIndexed { idx, (view, _) ->
                view.nextFocusRightId = if (idx == 0) view.id else band[idx - 1].first.id
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (livePreviewOverlay != null) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                    dismissLiveOverlayPreview()
                    return true
                }
                if (!livePreviewIsReminder && (event.keyCode == KeyEvent.KEYCODE_ENTER || event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER)) {
                    dismissLiveOverlayPreview()
                    return true
                }
            }
            return true
        }
        if (dpadGuard.shouldConsume(event, currentFocus)) return true
        if (event.action == KeyEvent.ACTION_DOWN) {
            val cur = currentFocus
            if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                if (openedSectionId != null && (isNavLocked || isInsideDetail(cur))) {
                    if (unlockNavColumnAndFocusActive(commitChanges = true)) {
                        return true
                    }
                }
                return super.dispatchKeyEvent(event)
            }
            val dir = when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> View.FOCUS_UP
                KeyEvent.KEYCODE_DPAD_DOWN -> View.FOCUS_DOWN
                KeyEvent.KEYCODE_DPAD_LEFT -> View.FOCUS_LEFT
                KeyEvent.KEYCODE_DPAD_RIGHT -> View.FOCUS_RIGHT
                else -> 0
            }
            if (dir != 0 && cur != null) {
                val horizontal = event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                if (::previewToggleBtn.isInitialized && cur === previewToggleBtn) {
                    if (dir == View.FOCUS_RIGHT) {
                        if (closeHeaderBtn.isFocusable) closeHeaderBtn.requestFocus()
                    }
                    return true
                }
                if (cur === closeHeaderBtn) {
                    if (dir == View.FOCUS_LEFT && ::previewToggleBtn.isInitialized && previewToggleBtn.isFocusable) {
                        previewToggleBtn.requestFocus()
                        return true
                    }
                    if (dir == View.FOCUS_DOWN) {
                        val detailTarget = if (openedSectionId != null) {
                            lastDetailFocus?.takeIf { it.isAttachedToWindow && isInsideDetail(it) }
                                ?: firstFocusableIn(detailContainer)
                        } else null
                        if (detailTarget != null) {
                            lockNavColumn()
                            detailTarget.requestFocus()
                        } else {
                            unlockNavColumnAndFocusActive(commitChanges = true)
                        }
                    }
                    return true
                }
                if (openedSectionId != null && isInsideDetail(cur)) {
                    if (horizontal && cur is SeekBar) {
                        // RTL-aware explicit step control so SeekBar NEVER freezes at 0 or max
                        // and never leaks focus to navButtons or closeHeaderBtn.
                        val isRtl = cur.layoutDirection == View.LAYOUT_DIRECTION_RTL
                        val delta = if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                            if (isRtl) 1 else -1
                        } else {
                            if (isRtl) -1 else 1
                        }
                        val stepFn = seekStepHandlers[cur]
                        if (stepFn != null) {
                            stepFn(delta)
                        } else {
                            cur.progress = (cur.progress + delta * cur.keyProgressIncrement.coerceAtLeast(1)).coerceIn(0, cur.max)
                        }
                        return true
                    }
                    if (horizontal && cur is EditText) {
                        // Keep EditText cursor movement inside field without leaking RIGHT to navButtons.
                        val len = cur.text?.length ?: 0
                        val atEdge = cur.selectionStart <= 0 || cur.selectionEnd >= len
                        if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && atEdge &&
                            (cur.nextFocusRightId == View.NO_ID || cur.nextFocusRightId == cur.id)
                        ) {
                            return true
                        }
                        return super.dispatchKeyEvent(event)
                    }
                    var next = FocusFinder.getInstance().findNextFocus(detailContainer, cur, dir)
                    if (next == null || next === detailContainer || !isInsideDetail(next)) {
                        if (dir == View.FOCUS_DOWN || dir == View.FOCUS_UP) {
                            next = findVerticalRowFallback(cur, down = (dir == View.FOCUS_DOWN))
                        }
                    }
                    if (next != null && next !== detailContainer && isInsideDetail(next)) {
                        next.requestFocus(dir)
                        lastDetailFocus = next
                        return true
                    }
                    if (dir == View.FOCUS_DOWN && detailScroll.canScrollVertically(1)) {
                        detailScroll.smoothScrollBy(0, dp(140))
                        return true
                    }
                    if (dir == View.FOCUS_UP) {
                        if (detailScroll.canScrollVertically(-1)) {
                            detailScroll.smoothScrollBy(0, -dp(140))
                        } else if (closeHeaderBtn.isFocusable) {
                            closeHeaderBtn.requestFocus()
                        }
                        return true
                    }
                    // Strictly block RIGHT (and LEFT) from leaving detailContainer; ONLY BACK returns to nav list.
                    return true
                }
                if (navButtons.containsValue(cur)) {
                    if (dir == View.FOCUS_LEFT && openedSectionId == activeSectionId) {
                        val target = lastDetailFocus?.takeIf { it.isAttachedToWindow && isInsideDetail(it) } ?: firstFocusableIn(detailContainer)
                        if (target != null) {
                            lockNavColumn()
                            refreshNavStyles(focusedNavId = null, showOpenedIdle = true)
                            target.requestFocus()
                            return true
                        }
                    }
                    if (dir == View.FOCUS_UP || dir == View.FOCUS_DOWN) {
                        val idx = SECTIONS.indexOfFirst { navButtons[it.id] === cur }
                        if (idx >= 0) {
                            if (dir == View.FOCUS_UP && idx == 0) {
                                if (closeHeaderBtn.isFocusable) closeHeaderBtn.requestFocus()
                                return true
                            }
                            val nextIdx = (idx + if (dir == View.FOCUS_DOWN) 1 else -1)
                            if (nextIdx in SECTIONS.indices) {
                                ensureNavPositionVisible(nextIdx)
                                val nextView = navButtons[SECTIONS[nextIdx].id]
                                    ?: navRecycler.findViewHolderForAdapterPosition(nextIdx)?.itemView
                                if (nextView != null) {
                                    nextView.requestFocus()
                                } else {
                                    navRecycler.post {
                                        val vh = navRecycler.findViewHolderForAdapterPosition(nextIdx)
                                        (navButtons[SECTIONS[nextIdx].id] ?: vh?.itemView)?.requestFocus()
                                    }
                                }
                            }
                        }
                        return true
                    }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        previewWeatherMotionAnimator?.cancel()
        previewWeatherMotionAnimator = null
        spotlightWeatherMotionAnimator?.cancel()
        spotlightWeatherMotionAnimator = null
        smartPreviewOverlayAnimators.forEach { try { it.cancel() } catch (_: Throwable) { } }
        smartPreviewOverlayAnimators.clear()
        dismissLiveOverlayPreview()
        previewUpdateRunnable?.let { handler.removeCallbacks(it) }
        previewUpdateRunnable = null
        accentReceiver?.let { rx ->
            try { unregisterReceiver(rx) } catch (_: Throwable) { }
        }
        accentReceiver = null
        clockRunnable?.let { handler.removeCallbacks(it) }
        clockRunnable = null
        reenableCloseBtnRunnable?.let { handler.removeCallbacks(it) }
        reenableCloseBtnRunnable = null
        globalFocusListener?.let { l ->
            try { rootLayout.viewTreeObserver.removeOnGlobalFocusChangeListener(l) } catch (_: Throwable) { }
        }
        globalFocusListener = null
        flushPendingSliders()
        SettingsStore.flushPendingPrefs(commitSync = true)
        seekStepHandlers.clear()
        flushDirtySettings()
        if (isFinishing) {
            dispatchSessionBatchIfNeeded()
        }
        synchronized(inBitmapPool) {
            for (b in inBitmapPool) {
                try { if (!b.isRecycled) b.recycle() } catch (_: Throwable) { }
            }
            inBitmapPool.clear()
        }
        try { persistExecutor.shutdown() } catch (_: Throwable) { }
        super.onDestroy()
    }

    private fun submitNavSections(newSections: List<SectionDef>) {
        val oldList = navItemsSnapshot
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldList.size
            override fun getNewListSize(): Int = newSections.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldList[oldItemPosition].id == newSections[newItemPosition].id
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldList[oldItemPosition] == newSections[newItemPosition]
        })
        navItemsSnapshot = newSections
        diff.dispatchUpdatesTo(navAdapter)
    }

    private inner class NavSectionViewHolder(val btn: TextView) : RecyclerView.ViewHolder(btn) {
        var boundId: String = ""
    }

    private inner class NavSectionAdapter : RecyclerView.Adapter<NavSectionViewHolder>() {
        init {
            setHasStableIds(true)
        }

        override fun getItemCount(): Int = navItemsSnapshot.size

        override fun getItemId(position: Int): Long = navItemsSnapshot[position].id.hashCode().toLong()

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NavSectionViewHolder {
            val navBtn = TextView(this@SettingsActivity).apply {
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(10), dp(4), dp(10), dp(4))
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(2) }
            }
            return NavSectionViewHolder(navBtn)
        }

        override fun onBindViewHolder(holder: NavSectionViewHolder, position: Int) {
            val sec = navItemsSnapshot[position]
            val btn = holder.btn
            if (holder.boundId.isNotEmpty() && navButtons[holder.boundId] === btn) {
                navButtons.remove(holder.boundId)
            }
            holder.boundId = sec.id
            navButtons[sec.id] = btn
            btn.text = sec.title
            val isOpenedIdle = openedSectionId != null && sec.id == openedSectionId
            val iconPx = dp(17)
            val iconTint = if (btn.hasFocus()) Color.rgb(18, 24, 38) else if (isOpenedIdle) accentColor else Color.WHITE
            val drawable = try {
                getDrawable(sec.iconRes)?.mutate()?.apply {
                    setBounds(0, 0, iconPx, iconPx)
                    setTint(iconTint)
                }
            } catch (_: Throwable) { null }
            btn.compoundDrawablePadding = dp(8)
            btn.setCompoundDrawablesRelative(drawable, null, null, null)
            styleNavBtn(btn, focused = btn.hasFocus(), selected = !btn.hasFocus() && isOpenedIdle)
            btn.setOnFocusChangeListener { _, f ->
                if (isNavLocked) return@setOnFocusChangeListener
                if (f) {
                    refreshNavStyles(focusedNavId = sec.id, showOpenedIdle = false)
                    ensureNavPositionVisible(position)
                    if (openedSectionId == null && activeSectionId != sec.id) {
                        activeSectionId = sec.id
                        updateSectionHeader(sec.id)
                        scheduleLivePreviewRefresh(35L)
                    }
                } else {
                    val stillOpenedIdle = openedSectionId != null && sec.id == openedSectionId
                    styleNavBtn(btn, focused = false, selected = stillOpenedIdle)
                }
            }
            btn.setOnClickListener {
                openSectionFromNav(sec.id)
            }
        }
    }

    /** Scroll navRecycler strictly when target item is outside completely visible viewport (no competing smooth scroll). */
    private fun ensureNavPositionVisible(position: Int) {
        if (!::navRecycler.isInitialized) return
        val lm = navRecycler.layoutManager as? LinearLayoutManager ?: return
        val first = lm.findFirstCompletelyVisibleItemPosition()
        val last = lm.findLastCompletelyVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION || last == RecyclerView.NO_POSITION) {
            navRecycler.scrollToPosition(position)
            return
        }
        if (position < first) {
            lm.scrollToPositionWithOffset(position, 0)
        } else if (position > last) {
            navRecycler.scrollToPosition(position)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density

    override fun finish() {
        flushPendingSliders()
        SettingsStore.flushPendingPrefs(commitSync = true)
        flushDirtySettings()
        dispatchSessionBatchIfNeeded()
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}