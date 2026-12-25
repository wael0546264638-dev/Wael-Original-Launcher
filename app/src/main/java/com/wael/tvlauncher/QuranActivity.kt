package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.wael.tvlauncher.shared.R as SharedR
import com.wael.tvlauncher.shared.SettingsStore
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

class QuranActivity : Activity() {

    private data class Ayah(val sura: Int, val ayah: Int, val text: String)
    private data class PageStart(val page: Int, val sura: Int, val ayah: Int, val juz: Int, val hizb: Int)
    private data class Reciter(val id: String, val nameAr: String, val baseUrl: String)

    companion object {
        private val SURAH_NAMES = arrayOf(
            "", "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال",
            "التوبة", "يونس", "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف",
            "مريم", "طه", "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص",
            "العنكبوت", "الروم", "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص",
            "الزمر", "غافر", "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح",
            "الحجرات", "ق", "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة",
            "الحشر", "الممتحنة", "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم",
            "الحاقة", "المعارج", "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ",
            "النازعات", "عبس", "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية",
            "الفجر", "البلد", "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة",
            "الزلزلة", "العاديات", "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر",
            "الكافرون", "النصر", "المسد", "الإخلاص", "الفلق", "الناس"
        )

        private val RECITERS = listOf(
            Reciter("alafasy", "مشاري راشد العفاسي", "https://server8.mp3quran.net/afs/"),
            Reciter("maher", "ماهر المعيقلي", "https://server12.mp3quran.net/maher/"),
            Reciter("sudais", "عبدالرحمن السديس", "https://server11.mp3quran.net/sds/"),
            Reciter("shuraim", "سعود الشريم", "https://server7.mp3quran.net/shur/"),
            Reciter("minshawi", "محمد صديق المنشاوي", "https://server10.mp3quran.net/minsh/"),
            Reciter("husary", "محمود خليل الحصري", "https://server13.mp3quran.net/husr/"),
            Reciter("abdulbasit", "عبد الباسط عبد الصمد", "https://server7.mp3quran.net/basit/"),
            Reciter("ghamdi", "سعد الغامدي", "https://server7.mp3quran.net/s_gmd/"),
            Reciter("ayyub", "محمد أيوب", "https://server8.mp3quran.net/ayyub/"),
            Reciter("jaber", "علي جابر", "https://server11.mp3quran.net/a_jbr/"),
            Reciter("abkar", "إدريس أبكر", "https://server6.mp3quran.net/abkr/"),
            Reciter("jalil", "خالد الجليل", "https://server10.mp3quran.net/jleel/"),
            Reciter("dosari", "ياسر الدوسري", "https://server11.mp3quran.net/yasser/"),
            Reciter("qatami", "ناصر القطامي", "https://server6.mp3quran.net/qtm/"),
            Reciter("ajmi", "أحمد العجمي", "https://server10.mp3quran.net/ajm/"),
            Reciter("abbad", "فارس عباد", "https://server8.mp3quran.net/frs/"),
            Reciter("basfar", "عبد الله بصفر", "https://server6.mp3quran.net/bsfr/"),
            Reciter("shatri", "أبو بكر الشاطري", "https://server11.mp3quran.net/shatri/"),
            Reciter("balushi", "هزاع البلوشي", "https://server11.mp3quran.net/hzam/"),
            Reciter("bukhatir", "صلاح بوخاطر", "https://server8.mp3quran.net/bu_khtr/"),
            Reciter("taniji", "خليفة الطنيجي", "https://server12.mp3quran.net/tnjy/"),
            Reciter("tablawi", "محمود الطبلاوي", "https://server12.mp3quran.net/tblawy/"),
            Reciter("shaat", "محمد شعيشع", "https://server10.mp3quran.net/sh3/"),
            Reciter("lahdani", "مفتاح السلامي", "https://server13.mp3quran.net/mftah/"),
            Reciter("haddad", "أحمد الحداد", "https://server6.mp3quran.net/ahmad_haddad/")
        )

        private val bgExecutor = Executors.newSingleThreadExecutor()

        @Volatile private var cachedPages: List<PageStart>? = null
        @Volatile private var cachedPageBodies: Array<String?>? = null
        @Volatile private var cachedPageTafsirs: Array<String?>? = null
        @Volatile private var cachedAmiri: Typeface? = null

        private val sizeCache = ConcurrentHashMap<String, Float>()
        private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

        private fun toArabicDigitsStatic(n: Int): String =
            n.toString().map { if (it in '0'..'9') AR_DIGITS[it - '0'] else it }.joinToString("")
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var pageBgColor: Int = Color.rgb(12, 17, 27)
    private var pageStarts: List<PageStart> = emptyList()
    private var pageBodies: Array<String?> = emptyArray()
    private var pageTafsirs: Array<String?> = emptyArray()
    @Volatile private var dataReady = false

    private lateinit var shell: LinearLayout
    private lateinit var toolbar: LinearLayout
    private lateinit var bodyRow: LinearLayout
    private lateinit var headerView: TextView
    private lateinit var resumeBadge: TextView
    private lateinit var pageView: TextView
    private lateinit var tafsirScroll: ScrollView
    private lateinit var tafsirView: TextView
    private var suraDrawer: ScrollView? = null
    private var reciterDrawer: ScrollView? = null
    private val reciterItemViews = mutableListOf<TextView>()

    private lateinit var suraDrawerBtn: TextView
    private lateinit var tafsirBtn: TextView
    private lateinit var audioBtn: TextView
    private lateinit var reciterBtn: TextView
    private lateinit var fullscreenBtn: TextView
    private lateinit var kahfBtn: TextView

    // Bottom audio player bar
    private lateinit var playerBar: LinearLayout
    private lateinit var playPauseBtn: TextView
    private lateinit var stopAudioBtn: TextView
    private lateinit var playerTitleView: TextView
    private lateinit var playerTimeView: TextView
    private lateinit var playerSeekBar: SeekBar

    private lateinit var pageIdleBg: GradientDrawable
    private lateinit var pageFocusedBg: GradientDrawable
    private lateinit var drawerIdleBg: GradientDrawable
    private lateinit var drawerFocusedBg: GradientDrawable

    private var currentPage = 1
    private var currentSura = 1
    private var reciterIdx = 0
    private var tafsirVisible = false
    private var isFullscreenMode = false

    private var surahPlayer: MediaPlayer? = null
    private var audioPlaying = false
    private var audioPaused = false
    private var audioPrepared = false
    private var playingSura = 0
    private val handler = Handler(Looper.getMainLooper())
    private var seekRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        pageBgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(pageBgColor)
        window.decorView.isSoundEffectsEnabled = false

        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        pageIdleBg = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.argb(232, 18, 24, 38))
            setStroke(dp(1), Color.argb(95, ar, ag, ab))
        }
        pageFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.argb(242, 20, 28, 44))
            setStroke(dp(2), accentColor)
        }
        drawerIdleBg = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(Color.argb(145, 30, 39, 58))
            setStroke(dp(1), Color.rgb(46, 55, 74))
        }
        drawerFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(accentColor)
            setStroke(dp(1), accentColor)
        }

        val prefs = SettingsStore.prefs(this)
        val savedReciter = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_MUSHAFRECITERID, "alafasy")
        reciterIdx = RECITERS.indexOfFirst { it.id == savedReciter }.coerceAtLeast(0)
        val initialSuraIntent = when {
            intent.hasExtra("surahNumber") -> intent.getIntExtra("surahNumber", 1).coerceIn(1, 114)
            intent.hasExtra("sura") -> intent.getIntExtra("sura", 1).coerceIn(1, 114)
            else -> null
        }
        val initialAyahIntent = intent.getIntExtra("ayah", 1).coerceAtLeast(1)
        val savedPage = SettingsStore.getIntSafely(prefs, "khatmah_page", 1).coerceIn(1, 604)
        currentPage = savedPage
        isFullscreenMode = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_MUSHAFFULLSCREEN, false)

        shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(pageBgColor)
            isSoundEffectsEnabled = false
        }

        // Toolbar
        toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(28), dp(12), dp(28), dp(6))
        }
        suraDrawerBtn = pillButton("فهرس السور") { toggleSuraDrawer() }
        toolbar.addView(suraDrawerBtn)
        toolbar.addView(pillButton("التالية ◀") { goToPage(currentPage + 1) })
        toolbar.addView(pillButton("▶ السابقة") { goToPage(currentPage - 1) })
        tafsirBtn = pillButton("التفسير") { toggleTafsir() }
        toolbar.addView(tafsirBtn)
        audioBtn = pillButton("استماع للسورة") { toggleAudio() }
        toolbar.addView(audioBtn)
        reciterBtn = pillButton("القراء: ${RECITERS[reciterIdx].nameAr}") { toggleReciterDrawer() }
        toolbar.addView(reciterBtn)
        fullscreenBtn = pillButton("ملء الشاشة") { setFullscreen(!isFullscreenMode) }
        toolbar.addView(fullscreenBtn)
        val kahfDone = SettingsStore.isKahfDoneToday(this)
        kahfBtn = pillButton(if (kahfDone) "الكهف ✓" else "الكهف") {
            goToPage(293)
            SettingsStore.updatePrefs(this, mapOf("kahf_done" to true), broadcast = false)
            kahfBtn.text = "الكهف"
        }
        toolbar.addView(kahfBtn)
        shell.addView(toolbar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Main Split Body: Lazy Sura Drawer / Reciters Drawer + Mushaf Reader pane.
        bodyRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val readerPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(36), dp(6), dp(36), dp(10))
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }
        headerView = TextView(this).apply {
            text = ""
            setTextColor(accentColor)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        resumeBadge = TextView(this).apply {
            text = if (savedPage > 1 && initialSuraIntent == null) "متابعة القراءة · ص ${toArabicDigits(savedPage)}" else ""
            visibility = if (text.isNotBlank()) View.VISIBLE else View.GONE
            textSize = 12f
            setTextColor(Color.rgb(200, 224, 248))
            setPadding(dp(10), dp(3), dp(10), dp(3))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.argb(120, ar, ag, ab))
            }
        }
        headerRow.addView(headerView)
        headerRow.addView(resumeBadge)
        readerPane.addView(headerRow)

        pageView = TextView(this).apply {
            typeface = sacredFont(prefs)
            text = ""
            textSize = 24f
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            setTextColor(Color.rgb(240, 244, 250))
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.38f)
            setPadding(dp(28), dp(16), dp(28), dp(16))
            background = pageIdleBg
            setOnFocusChangeListener { v, f ->
                v.background = if (f) pageFocusedBg else pageIdleBg
            }
            setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { goToPage(currentPage + 1); true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { goToPage(currentPage - 1); true }
                    else -> false
                }
            }
        }
        readerPane.addView(pageView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        tafsirScroll = ScrollView(this).apply {
            visibility = View.GONE
            isSmoothScrollingEnabled = false
            setPadding(dp(20), dp(12), dp(20), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(244, 26, 34, 52))
                setStroke(dp(1), accentColor)
            }
        }
        tafsirView = TextView(this).apply {
            setTextColor(Color.rgb(230, 236, 247))
            textSize = 15f
            setLineSpacing(0f, 1.35f)
        }
        tafsirScroll.addView(tafsirView)
        readerPane.addView(tafsirScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(140)).apply {
            topMargin = dp(8)
        })

        bodyRow.addView(readerPane, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        shell.addView(bodyRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom Audio Playback Progress Bar
        playerBar = buildPlayerBar()
        shell.addView(playerBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(dp(36), 0, dp(36), dp(10))
        })

        setContentView(shell)
        applyFullscreenUi(save = false)
        pageView.requestFocus()
        loadQuranAsync(initialSuraIntent, initialAyahIntent)
    }

    private fun buildPlayerBar(): LinearLayout {
        val ar = Color.red(accentColor); val ag = Color.green(accentColor); val ab = Color.blue(accentColor)
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.argb(235, 20, 28, 44))
                setStroke(dp(1), Color.argb(145, ar, ag, ab))
            }
        }
        playPauseBtn = pillButton("⏸ إيقاف مؤقت") { togglePlayPause() }
        stopAudioBtn = pillButton("⏹ إيقاف") { stopSurahAudio() }
        playerTitleView = TextView(this).apply {
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.WHITE)
            setPadding(dp(6), 0, dp(12), 0)
            layoutParams = LinearLayout.LayoutParams(dp(220), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        playerSeekBar = SeekBar(this).apply {
            max = 1000
            progress = 0
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(12)
                marginStart = dp(12)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && audioPrepared) {
                        val mp = surahPlayer ?: return
                        val dur = mp.duration
                        if (dur > 0) {
                            mp.seekTo((dur.toLong() * progress / 1000L).toInt())
                        }
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        playerTimeView = TextView(this).apply {
            text = "00:00 / 00:00"
            textSize = 12.5f
            setTextColor(Color.rgb(185, 202, 226))
        }
        bar.addView(playPauseBtn)
        bar.addView(stopAudioBtn)
        bar.addView(playerTitleView)
        bar.addView(playerSeekBar)
        bar.addView(playerTimeView)
        return bar
    }

    private fun sacredFont(prefs: android.content.SharedPreferences): Typeface {
        val key = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTSACRED, "amiri")
        if (key == "amiri" || key.isBlank()) {
            cachedAmiri?.let { return it }
            val tf = try { Typeface.createFromAsset(assets, "fonts/AmiriQuran-Regular.ttf") } catch (_: Throwable) { Typeface.SERIF }
            cachedAmiri = tf
            return tf
        }
        val resId = when (key.lowercase(Locale.US)) {
            "scheherazade", "scheherazade_new" -> SharedR.font.scheherazade_new_400
            "cairo" -> SharedR.font.cairo_400
            "tajawal" -> SharedR.font.tajawal_400
            "kufi", "noto_kufi_arabic" -> SharedR.font.noto_kufi_arabic_400
            else -> SharedR.font.amiri_400
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) resources.getFont(resId)
            else Typeface.SERIF
        } catch (_: Throwable) {
            Typeface.SERIF
        }
    }

    private fun loadQuranAsync(initialSura: Int?, initialAyah: Int) {
        val cPages = cachedPages; val cBodies = cachedPageBodies; val cTafsirs = cachedPageTafsirs
        if (cPages != null && cBodies != null && cTafsirs != null) {
            pageStarts = cPages; pageBodies = cBodies; pageTafsirs = cTafsirs
            dataReady = true
            if (initialSura != null) currentPage = pageFor(initialSura, initialAyah)
            pageView.post { renderPage() }
            return
        }

        bgExecutor.execute {
            val verses = ArrayList<Ayah>(6240)
            try {
                BufferedReader(InputStreamReader(assets.open("quran/quran-uthmani.txt"), StandardCharsets.UTF_8)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isEmpty() || l.startsWith("#")) continue
                        val p = l.split("|", limit = 3)
                        if (p.size == 3) {
                            val s = p[0].trim().toIntOrNull() ?: continue
                            val a = p[1].trim().toIntOrNull() ?: continue
                            verses.add(Ayah(s, a, p[2].trim()))
                        }
                    }
                }
            } catch (_: Throwable) { }

            val pages = ArrayList<PageStart>(604)
            try {
                BufferedReader(InputStreamReader(assets.open("quran/pages.txt"), StandardCharsets.UTF_8)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isEmpty() || l.startsWith("#")) continue
                        val p = l.split("|")
                        if (p.size >= 5) {
                            pages.add(PageStart(p[0].trim().toIntOrNull() ?: continue, p[1].trim().toIntOrNull() ?: 1, p[2].trim().toIntOrNull() ?: 1, p[3].trim().toIntOrNull() ?: 1, p[4].trim().toIntOrNull() ?: 1))
                        }
                    }
                }
            } catch (_: Throwable) { }

            val tafsirMap = HashMap<String, String>(6240)
            try {
                BufferedReader(InputStreamReader(assets.open("quran/tafsir-muyassar.txt"), StandardCharsets.UTF_8)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isEmpty() || l.startsWith("#")) continue
                        val p = l.split("|", limit = 3)
                        if (p.size == 3) tafsirMap["${p[0].trim()}:${p[1].trim()}"] = p[2].trim()
                    }
                }
            } catch (_: Throwable) { }

            val bodies = arrayOfNulls<String>(605)
            val tafsirs = arrayOfNulls<String>(605)
            var vIdx = 0
            val vCount = verses.size
            val bodySb = StringBuilder(1024)
            val tafsirSb = StringBuilder(1024)
            for (pIdx in pages.indices) {
                val ps = pages[pIdx]
                val nextPs = pages.getOrNull(pIdx + 1)
                bodySb.setLength(0); tafsirSb.setLength(0)
                while (vIdx < vCount) {
                    val v = verses[vIdx]
                    val beforeNext = nextPs == null || v.sura < nextPs.sura || (v.sura == nextPs.sura && v.ayah < nextPs.ayah)
                    if (!beforeNext) break
                    if (v.ayah == 1) {
                        if (bodySb.isNotEmpty()) bodySb.append("\n\n")
                        bodySb.append("۞ ﴿ سورة ").append(surahName(v.sura)).append(" ﴾ ۞\n")
                    }
                    bodySb.append(v.text).append(" ﴿").append(toArabicDigitsStatic(v.ayah)).append("﴾ ")
                    val t = tafsirMap["${v.sura}:${v.ayah}"]
                    if (!t.isNullOrBlank()) tafsirSb.append("﴿").append(toArabicDigitsStatic(v.ayah)).append("﴾ ").append(t).append("\n")
                    vIdx++
                }
                val pageNum = ps.page.coerceIn(1, 604)
                bodies[pageNum] = bodySb.toString().trim()
                tafsirs[pageNum] = tafsirSb.toString().trim()
            }

            cachedPages = pages; cachedPageBodies = bodies; cachedPageTafsirs = tafsirs
            if (!isFinishing && !isDestroyed) {
                runOnUiThread {
                    pageStarts = pages; pageBodies = bodies; pageTafsirs = tafsirs; dataReady = true
                    if (initialSura != null) currentPage = pageFor(initialSura, initialAyah)
                    renderPage()
                }
            }
        }
    }

    private fun pageFor(sura: Int, ayah: Int): Int {
        var best = 1
        for (ps in pageStarts) {
            if (ps.sura < sura || (ps.sura == sura && ps.ayah <= ayah)) best = ps.page else break
        }
        return best
    }

    private fun ensureSuraDrawer(): ScrollView {
        suraDrawer?.let { return it }
        val sv = ScrollView(this).apply {
            isSmoothScrollingEnabled = false
            setBackgroundColor(Color.argb(245, 18, 24, 38))
            visibility = View.GONE
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        for (s in 1..114) {
            val suraNum = s
            val item = TextView(this).apply {
                text = "${toArabicDigits(s)}. ${surahName(s)}"
                isFocusable = true; isFocusableInTouchMode = true; isSoundEffectsEnabled = false
                textSize = 14.5f
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setTextColor(Color.WHITE)
                background = drawerIdleBg.constantState?.newDrawable()?.mutate() ?: drawerIdleBg
                setOnFocusChangeListener { v, f ->
                    val src = if (f) drawerFocusedBg else drawerIdleBg
                    v.background = src.constantState?.newDrawable()?.mutate() ?: src
                    setTextColor(if (f) Color.rgb(18, 24, 38) else Color.WHITE)
                }
                setOnClickListener {
                    goToPage(pageFor(suraNum, 1))
                    sv.visibility = View.GONE
                    pageView.requestFocus()
                }
            }
            list.addView(item, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
        }
        sv.addView(list)
        bodyRow.addView(sv, 0, LinearLayout.LayoutParams(dp(240), ViewGroup.LayoutParams.MATCH_PARENT))
        suraDrawer = sv
        return sv
    }

    private fun ensureReciterDrawer(): ScrollView {
        reciterDrawer?.let { return it }
        val sv = ScrollView(this).apply {
            isSmoothScrollingEnabled = false
            setBackgroundColor(Color.argb(245, 18, 24, 38))
            visibility = View.GONE
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        reciterItemViews.clear()
        RECITERS.forEachIndexed { idx, rec ->
            val tv = TextView(this).apply {
                text = (if (idx == reciterIdx) "✓  " else "     ") + rec.nameAr
                isFocusable = true; isFocusableInTouchMode = true; isSoundEffectsEnabled = false
                textSize = 14.5f
                setPadding(dp(12), dp(9), dp(12), dp(9))
                setTextColor(if (idx == reciterIdx) accentColor else Color.WHITE)
                background = drawerIdleBg.constantState?.newDrawable()?.mutate() ?: drawerIdleBg
                setOnFocusChangeListener { v, f ->
                    val src = if (f) drawerFocusedBg else drawerIdleBg
                    v.background = src.constantState?.newDrawable()?.mutate() ?: src
                    setTextColor(if (f) Color.rgb(18, 24, 38) else if (idx == reciterIdx) accentColor else Color.WHITE)
                }
                setOnClickListener {
                    selectReciter(idx)
                    sv.visibility = View.GONE
                    pageView.requestFocus()
                }
            }
            reciterItemViews.add(tv)
            list.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
        }
        sv.addView(list)
        bodyRow.addView(sv, 0, LinearLayout.LayoutParams(dp(260), ViewGroup.LayoutParams.MATCH_PARENT))
        reciterDrawer = sv
        return sv
    }

    private fun selectReciter(idx: Int) {
        reciterIdx = idx.coerceIn(0, RECITERS.lastIndex)
        val rec = RECITERS[reciterIdx]
        reciterBtn.text = "القراء: ${rec.nameAr}"
        reciterItemViews.forEachIndexed { i, tv ->
            val r = RECITERS[i]
            tv.text = (if (i == reciterIdx) "✓  " else "     ") + r.nameAr
            if (!tv.hasFocus()) tv.setTextColor(if (i == reciterIdx) accentColor else Color.WHITE)
        }
        SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_MUSHAFRECITERID to rec.id), broadcast = false)
        if (audioPlaying || audioPaused) startSurahAudio(currentSura)
    }

    private fun pillButton(label: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true; isSoundEffectsEnabled = false
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setTextColor(Color.WHITE)
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, false)
            setOnFocusChangeListener { v, f ->
                v.background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, f)
                v.animate().scaleX(if (f) 1.05f else 1f).scaleY(if (f) 1.05f else 1f).setDuration(80L).start()
            }
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
        }
    }

    private fun toggleSuraDrawer() {
        reciterDrawer?.visibility = View.GONE
        val drawer = ensureSuraDrawer()
        val show = drawer.visibility != View.VISIBLE
        drawer.visibility = if (show) View.VISIBLE else View.GONE
        if (show) drawer.requestFocus() else pageView.requestFocus()
        pageView.post { if (dataReady) renderPage() }
    }

    private fun toggleReciterDrawer() {
        suraDrawer?.visibility = View.GONE
        val drawer = ensureReciterDrawer()
        val show = drawer.visibility != View.VISIBLE
        drawer.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            reciterItemViews.getOrNull(reciterIdx)?.requestFocus() ?: drawer.requestFocus()
        } else {
            pageView.requestFocus()
        }
        pageView.post { if (dataReady) renderPage() }
    }

    private fun toggleTafsir() {
        tafsirVisible = !tafsirVisible
        tafsirScroll.visibility = if (tafsirVisible) View.VISIBLE else View.GONE
        tafsirBtn.text = if (tafsirVisible) "إخفاء التفسير" else "التفسير"
        pageView.post { if (dataReady) renderPage() }
    }

    private fun setFullscreen(fs: Boolean) {
        isFullscreenMode = fs
        applyFullscreenUi(save = true)
    }

    private fun applyFullscreenUi(save: Boolean) {
        toolbar.visibility = if (isFullscreenMode) View.GONE else View.VISIBLE
        headerView.visibility = if (isFullscreenMode) View.GONE else View.VISIBLE
        if (isFullscreenMode) {
            resumeBadge.visibility = View.GONE
            suraDrawer?.visibility = View.GONE
            reciterDrawer?.visibility = View.GONE
            pageView.requestFocus()
        }
        fullscreenBtn.text = if (isFullscreenMode) "إنهاء الملء" else "ملء الشاشة"
        if (save) {
            SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_MUSHAFFULLSCREEN to isFullscreenMode), broadcast = false)
        }
        pageView.post { if (dataReady) renderPage() }
    }

    private fun goToPage(page: Int) {
        currentPage = page.coerceIn(1, 604)
        resumeBadge.visibility = View.GONE
        if (dataReady) renderPage()
    }

    private fun buildOrnamentalPageSpan(raw: String): CharSequence {
        val sb = SpannableStringBuilder(raw)
        val headerRegex = Regex("۞ ﴿ سورة [^﴾]+ ﴾ ۞")
        for (m in headerRegex.findAll(raw)) {
            sb.setSpan(ForegroundColorSpan(accentColor), m.range.first, m.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), m.range.first, m.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(1.08f), m.range.first, m.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val ayahNumColor = Color.rgb(
            (Color.red(accentColor) * 0.7f + 75).toInt().coerceAtMost(255),
            (Color.green(accentColor) * 0.7f + 75).toInt().coerceAtMost(255),
            (Color.blue(accentColor) * 0.7f + 75).toInt().coerceAtMost(255)
        )
        val numRegex = Regex("﴿[٠-٩]+﴾")
        for (m in numRegex.findAll(raw)) {
            sb.setSpan(ForegroundColorSpan(ayahNumColor), m.range.first, m.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(0.84f), m.range.first, m.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sb
    }

    private fun renderPage() {
        if (!dataReady) return
        val idx = (currentPage - 1).coerceIn(0, (pageStarts.size - 1).coerceAtLeast(0))
        val ps = pageStarts.getOrNull(idx) ?: PageStart(1, 1, 1, 1, 1)
        currentSura = ps.sura

        headerView.text =
            "سورة ${surahName(currentSura)}   •   صفحة ${toArabicDigits(currentPage)} / ٦٠٤   •   الجزء ${toArabicDigits(ps.juz)}"

        val bodyStr = pageBodies.getOrNull(currentPage)?.takeIf { it.isNotEmpty() } ?: ""
        val tafsirStr = pageTafsirs.getOrNull(currentPage)?.takeIf { it.isNotEmpty() } ?: "لا يوجد تفسير لهذه الصفحة."

        val availW = (pageView.width - pageView.paddingLeft - pageView.paddingRight)
            .takeIf { it > 100 } ?: (resources.displayMetrics.widthPixels - dp(150)).coerceAtLeast(480)
        val availH = (pageView.height - pageView.paddingTop - pageView.paddingBottom)
            .takeIf { it > 100 } ?: (resources.displayMetrics.heightPixels - dp(180)).coerceAtLeast(280)

        val cacheKey = "$currentPage:$availW:$availH"
        val optimalPx = sizeCache[cacheKey] ?: computeOptimalTextSizePx(
            bodyStr, pageView.paint, availW, availH, sp(17f), sp(38f)
        ).also { sizeCache[cacheKey] = it }

        pageView.setTextSize(TypedValue.COMPLEX_UNIT_PX, optimalPx)
        pageView.text = buildOrnamentalPageSpan(bodyStr)
        tafsirView.text = tafsirStr
        prewarmNeighborSizes(currentPage, availW, availH)

        val updates = mutableMapOf<String, Any?>(
            "khatmah_page" to currentPage,
            SettingsStore.KEY_ACTIVESURAHNUM to currentSura,
            SettingsStore.KEY_MUSHAFBOOKMARKSURAH to currentSura,
            SettingsStore.KEY_MUSHAFBOOKMARKAYAH to ps.ayah
        )
        if (currentSura == 18 && currentPage >= 304) {
            updates["kahf_done"] = true
            val wasDone = SettingsStore.isKahfDoneToday(this)
            SettingsStore.markKahfDoneToday(this)
            kahfBtn.text = "الكهف ✓"
            if (!wasDone) {
                android.widget.Toast.makeText(this, "✓ تقبّل الله قراءتك لسورة الكهف", android.widget.Toast.LENGTH_LONG).show()
            }
        }
        SettingsStore.updatePrefs(this, updates, broadcast = false)
    }

    private fun prewarmNeighborSizes(centerPage: Int, availW: Int, availH: Int) {
        val basePaint = TextPaint(pageView.paint)
        val minPx = sp(17f); val maxPx = sp(38f)
        bgExecutor.execute {
            for (p in intArrayOf(centerPage + 1, centerPage - 1)) {
                if (p < 1 || p > 604) continue
                val key = "$p:$availW:$availH"
                if (sizeCache.containsKey(key)) continue
                val txt = pageBodies.getOrNull(p) ?: continue
                if (txt.isEmpty()) continue
                sizeCache[key] = computeOptimalTextSizePx(txt, basePaint, availW, availH, minPx, maxPx)
            }
        }
    }

    private fun computeOptimalTextSizePx(
        text: CharSequence, basePaint: TextPaint, widthPx: Int, heightPx: Int, minPx: Float, maxPx: Float
    ): Float {
        if (widthPx <= 0 || heightPx <= 0 || text.isEmpty()) return minPx
        val probe = TextPaint(basePaint).apply { flags = flags or Paint.ANTI_ALIAS_FLAG }
        var lo = minPx; var hi = maxPx; var best = minPx
        for (i in 0 until 10) {
            val mid = (lo + hi) / 2f
            probe.textSize = mid
            val h = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                StaticLayout.Builder.obtain(text, 0, text.length, probe, widthPx)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.38f)
                    .setIncludePad(false)
                    .build().height
            } else {
                @Suppress("DEPRECATION")
                StaticLayout(text, probe, widthPx, Layout.Alignment.ALIGN_CENTER, 1.38f, 0f, false).height
            }
            if (h <= heightPx) { best = mid; lo = mid + 0.5f } else hi = mid - 0.5f
        }
        return best
    }

    private fun toggleAudio() {
        if (audioPlaying || audioPaused) stopSurahAudio() else startSurahAudio(currentSura)
    }

    private fun togglePlayPause() {
        val mp = surahPlayer ?: return
        if (!audioPrepared) return
        try {
            if (mp.isPlaying) {
                mp.pause()
                audioPlaying = false; audioPaused = true
                playPauseBtn.text = "▶ استئناف"
                audioBtn.text = "استئناف التلاوة"
            } else {
                mp.start()
                audioPlaying = true; audioPaused = false
                playPauseBtn.text = "⏸ إيقاف مؤقت"
                audioBtn.text = "إيقاف التلاوة"
                startSeekUpdater()
            }
        } catch (_: Throwable) { }
    }

    private fun startSurahAudio(sura: Int) {
        stopSurahAudio()
        val rec = RECITERS[reciterIdx]
        playingSura = sura
        val url = rec.baseUrl + String.format(Locale.US, "%03d.mp3", sura)
        playerTitleView.text = "سورة ${surahName(sura)} — ${rec.nameAr}"
        playerTimeView.text = "جارٍ التحميل..."
        playerSeekBar.progress = 0
        playerBar.visibility = View.VISIBLE
        playPauseBtn.text = "⏸ إيقاف مؤقت"
        try {
            surahPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { mp ->
                    audioPrepared = true
                    mp.start()
                    audioPlaying = true; audioPaused = false
                    audioBtn.text = "إيقاف التلاوة"
                    startSeekUpdater()
                }
                setOnCompletionListener {
                    val autoNext = SettingsStore.getBooleanSafely(
                        SettingsStore.prefs(this@QuranActivity),
                        SettingsStore.KEY_MUSHAFAUTONEXT,
                        true
                    )
                    if (autoNext && playingSura < 114) {
                        val nextS = playingSura + 1
                        goToPage(pageFor(nextS, 1))
                        startSurahAudio(nextS)
                    } else {
                        stopSurahAudio()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stopSurahAudio()
                    true
                }
                prepareAsync()
            }
        } catch (_: Throwable) {
            stopSurahAudio()
        }
    }

    private fun startSeekUpdater() {
        seekRunnable?.let { handler.removeCallbacks(it) }
        val r = object : Runnable {
            override fun run() {
                val mp = surahPlayer
                if (mp != null && audioPrepared && (audioPlaying || audioPaused)) {
                    try {
                        val pos = mp.currentPosition
                        val dur = mp.duration.coerceAtLeast(1)
                        playerSeekBar.progress = ((pos.toLong() * 1000L) / dur).toInt().coerceIn(0, 1000)
                        playerTimeView.text = "${formatMmSs(pos)} / ${formatMmSs(dur)}"
                    } catch (_: Throwable) { }
                    if (audioPlaying) handler.postDelayed(this, 500L)
                }
            }
        }
        seekRunnable = r
        handler.post(r)
    }

    private fun formatMmSs(ms: Int): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
    }

    private fun stopSurahAudio() {
        audioPlaying = false; audioPaused = false; audioPrepared = false
        seekRunnable?.let { handler.removeCallbacks(it) }
        seekRunnable = null
        audioBtn.text = "استماع للسورة"
        playerBar.visibility = View.GONE
        try { surahPlayer?.stop() } catch (_: Throwable) { }
        try { surahPlayer?.release() } catch (_: Throwable) { }
        surahPlayer = null
    }

    private val dpadGuard = FocusEngine.DpadGuard()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (dpadGuard.shouldConsume(event, currentFocus)) return true
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_PAGE_DOWN -> { goToPage(currentPage + 1); return true }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_PAGE_UP -> { goToPage(currentPage - 1); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlayPause(); return true }
                KeyEvent.KEYCODE_BACK -> {
                    if (reciterDrawer?.visibility == View.VISIBLE) {
                        reciterDrawer?.visibility = View.GONE
                        pageView.requestFocus()
                        return true
                    }
                    if (suraDrawer?.visibility == View.VISIBLE) {
                        suraDrawer?.visibility = View.GONE
                        pageView.requestFocus()
                        return true
                    }
                    if (isFullscreenMode) {
                        setFullscreen(false)
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        SettingsStore.savePersistentState(this)
        stopSurahAudio()
        super.onDestroy()
    }

    private fun surahName(sura: Int): String = if (sura in 1 until SURAH_NAMES.size) SURAH_NAMES[sura] else "سورة $sura"
    private fun toArabicDigits(n: Int): String = toArabicDigitsStatic(n)
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun sp(v: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    override fun finish() {
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}