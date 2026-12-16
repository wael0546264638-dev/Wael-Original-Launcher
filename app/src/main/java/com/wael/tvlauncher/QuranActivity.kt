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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Locale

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
            Reciter("minshawi", "محمد صديق المنشاوي", "https://server10.mp3quran.net/minsh/"),
            Reciter("husary", "محمود خليل الحصري", "https://server13.mp3quran.net/husr/")
        )

        private var cachedVerses: List<Ayah>? = null
        private var cachedPages: List<PageStart>? = null
        private var cachedTafsir: Map<String, String>? = null
        private var cachedAmiri: Typeface? = null
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private lateinit var allVerses: List<Ayah>
    private lateinit var pageStarts: List<PageStart>
    private lateinit var tafsirMap: Map<String, String>

    private lateinit var headerView: TextView
    private lateinit var pageView: TextView
    private lateinit var tafsirScroll: ScrollView
    private lateinit var tafsirView: TextView
    private lateinit var suraDrawer: ScrollView
    private lateinit var tafsirBtn: TextView
    private lateinit var audioBtn: TextView
    private lateinit var reciterBtn: TextView
    private lateinit var kahfBtn: TextView

    private var currentPage = 1
    private var currentSura = 1
    private var reciterIdx = 0
    private var tafsirVisible = false
    private var surahPlayer: MediaPlayer? = null
    private var audioPlaying = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        window.decorView.setBackgroundColor(Color.rgb(12, 17, 27))

        loadQuranAssets()

        val prefs = SettingsStore.prefs(this)
        val savedReciter = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_MUSHAFRECITERID, "alafasy")
        reciterIdx = RECITERS.indexOfFirst { it.id == savedReciter }.coerceAtLeast(0)

        currentPage = if (intent.hasExtra("sura")) {
            val sura = intent.getIntExtra("sura", 1).coerceIn(1, 114)
            val ayah = intent.getIntExtra("ayah", 1).coerceAtLeast(1)
            pageFor(sura, ayah)
        } else {
            SettingsStore.getIntSafely(prefs, "khatmah_page", 1).coerceIn(1, 604)
        }

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.rgb(12, 17, 27))
        }

        // Toolbar (SaudiTV Reader layout).
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(36), dp(14), dp(36), dp(8))
        }
        toolbar.addView(pillButton("فهرس السور") { toggleSuraDrawer() })
        toolbar.addView(pillButton("الصفحة التالية ◀") { goToPage(currentPage + 1) })
        toolbar.addView(pillButton("▶ السابقة") { goToPage(currentPage - 1) })
        tafsirBtn = pillButton("التفسير الميسر") { toggleTafsir() }
        toolbar.addView(tafsirBtn)
        audioBtn = pillButton("استماع للسورة") { toggleAudio() }
        toolbar.addView(audioBtn)
        reciterBtn = pillButton("القارئ: ${RECITERS[reciterIdx].nameAr}") { cycleReciter() }
        toolbar.addView(reciterBtn)
        val kahfDone = SettingsStore.getBooleanSafely(prefs, "kahf_done", false)
        kahfBtn = pillButton(if (kahfDone) "الكهف ✓" else "سورة الكهف") {
            goToPage(293)
            prefs.edit().putBoolean("kahf_done", true).apply()
            kahfBtn.text = "الكهف ✓"
        }
        toolbar.addView(kahfBtn)
        shell.addView(toolbar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Main Split Body: Sura Drawer (collapsible) + Mushaf Reader pane.
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        suraDrawer = buildSuraDrawer()
        suraDrawer.visibility = View.GONE
        body.addView(suraDrawer, LinearLayout.LayoutParams(dp(240), ViewGroup.LayoutParams.MATCH_PARENT))

        val readerPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(40), dp(8), dp(40), dp(18))
        }

        headerView = TextView(this).apply {
            setTextColor(accentColor)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        }
        readerPane.addView(headerView)

        pageView = TextView(this).apply {
            typeface = amiriFont()
            setTextColor(Color.rgb(235, 240, 248))
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.35f)
            setPadding(dp(30), dp(18), dp(30), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(232, 22, 28, 42))
                setStroke(dp(1), Color.rgb(46, 55, 74))
            }
        }
        readerPane.addView(pageView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        tafsirScroll = ScrollView(this).apply {
            visibility = View.GONE
            setPadding(dp(20), dp(12), dp(20), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(244, 30, 38, 56))
                setStroke(dp(1), accentColor)
            }
        }
        tafsirView = TextView(this).apply {
            setTextColor(Color.rgb(230, 236, 247))
            textSize = 15f
            setLineSpacing(0f, 1.35f)
        }
        tafsirScroll.addView(tafsirView)
        val tlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(148)).apply {
            topMargin = dp(10)
        }
        readerPane.addView(tafsirScroll, tlp)

        body.addView(readerPane, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        shell.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(shell)
        shell.post { renderPage() }
    }

    private fun amiriFont(): Typeface {
        cachedAmiri?.let { return it }
        val tf = try {
            Typeface.createFromAsset(assets, "fonts/AmiriQuran-Regular.ttf")
        } catch (_: Throwable) {
            Typeface.SERIF
        }
        cachedAmiri = tf
        return tf
    }

    private fun loadQuranAssets() {
        allVerses = cachedVerses ?: run {
            val out = ArrayList<Ayah>(6240)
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
                            out.add(Ayah(s, a, p[2].trim()))
                        }
                    }
                }
            } catch (_: Throwable) {
            }
            cachedVerses = out
            out
        }

        pageStarts = cachedPages ?: run {
            val out = ArrayList<PageStart>(604)
            try {
                BufferedReader(InputStreamReader(assets.open("quran/pages.txt"), StandardCharsets.UTF_8)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isEmpty() || l.startsWith("#")) continue
                        val p = l.split("|")
                        if (p.size >= 5) {
                            out.add(
                                PageStart(
                                    p[0].trim().toIntOrNull() ?: continue,
                                    p[1].trim().toIntOrNull() ?: 1,
                                    p[2].trim().toIntOrNull() ?: 1,
                                    p[3].trim().toIntOrNull() ?: 1,
                                    p[4].trim().toIntOrNull() ?: 1
                                )
                            )
                        }
                    }
                }
            } catch (_: Throwable) {
            }
            cachedPages = out
            out
        }

        tafsirMap = cachedTafsir ?: run {
            val map = HashMap<String, String>(6240)
            try {
                BufferedReader(InputStreamReader(assets.open("quran/tafsir-muyassar.txt"), StandardCharsets.UTF_8)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isEmpty() || l.startsWith("#")) continue
                        val p = l.split("|", limit = 3)
                        if (p.size == 3) {
                            map["${p[0].trim()}:${p[1].trim()}"] = p[2].trim()
                        }
                    }
                }
            } catch (_: Throwable) {
            }
            cachedTafsir = map
            map
        }
    }

    private fun pageFor(sura: Int, ayah: Int): Int {
        var best = 1
        for (ps in pageStarts) {
            if (ps.sura < sura || (ps.sura == sura && ps.ayah <= ayah)) best = ps.page
            else break
        }
        return best
    }

    private fun buildSuraDrawer(): ScrollView {
        val sv = ScrollView(this).apply {
            setBackgroundColor(Color.argb(245, 22, 28, 42))
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        for (s in 1..114) {
            val suraNum = s
            val item = TextView(this).apply {
                text = "${toArabicDigits(s)}. ${surahName(s)}"
                isFocusable = true
                isFocusableInTouchMode = true
                textSize = 15f
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setTextColor(Color.WHITE)
                background = drawerPillBg(false)
                setOnFocusChangeListener { v, f ->
                    v.background = drawerPillBg(f)
                    setTextColor(if (f) Color.rgb(20, 26, 39) else Color.WHITE)
                }
                setOnClickListener {
                    goToPage(pageFor(suraNum, 1))
                    suraDrawer.visibility = View.GONE
                }
            }
            list.addView(
                item,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(4)
                }
            )
        }
        sv.addView(list)
        return sv
    }

    private fun drawerPillBg(focused: Boolean) = GradientDrawable().apply {
        cornerRadius = dp(10).toFloat()
        setColor(if (focused) accentColor else Color.argb(140, 34, 42, 59))
        setStroke(dp(1), if (focused) accentColor else Color.rgb(46, 55, 74))
    }

    private fun pillButton(label: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setTextColor(Color.WHITE)
            background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, false)
            setOnFocusChangeListener { v, f ->
                v.background = ColorEngine.pillBackground(resources.displayMetrics.density, 0.8f, accentColor, f)
                v.animate().scaleX(if (f) 1.05f else 1f).scaleY(if (f) 1.05f else 1f).setDuration(120L).start()
            }
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
        }
    }

    private fun toggleSuraDrawer() {
        val show = suraDrawer.visibility != View.VISIBLE
        suraDrawer.visibility = if (show) View.VISIBLE else View.GONE
        if (show) suraDrawer.requestFocus()
    }

    private fun toggleTafsir() {
        tafsirVisible = !tafsirVisible
        tafsirScroll.visibility = if (tafsirVisible) View.VISIBLE else View.GONE
        tafsirBtn.text = if (tafsirVisible) "إخفاء التفسير" else "التفسير الميسر"
        pageView.post { renderPage() }
    }

    private fun goToPage(page: Int) {
        currentPage = page.coerceIn(1, 604)
        renderPage()
    }

    private fun renderPage() {
        val idx = (currentPage - 1).coerceIn(0, (pageStarts.size - 1).coerceAtLeast(0))
        val ps = pageStarts.getOrNull(idx) ?: PageStart(1, 1, 1, 1, 1)
        val nextPs = pageStarts.getOrNull(idx + 1)
        currentSura = ps.sura

        headerView.text =
            "سورة ${surahName(currentSura)}   •   صفحة ${toArabicDigits(currentPage)} / ٦٠٤   •   الجزء ${toArabicDigits(ps.juz)}"

        val bodySb = StringBuilder()
        val tafsirSb = StringBuilder()
        for (v in allVerses) {
            val afterStart = v.sura > ps.sura || (v.sura == ps.sura && v.ayah >= ps.ayah)
            val beforeNext = nextPs == null || v.sura < nextPs.sura || (v.sura == nextPs.sura && v.ayah < nextPs.ayah)
            if (!afterStart) continue
            if (!beforeNext) break
            if (v.ayah == 1) {
                if (bodySb.isNotEmpty()) bodySb.append("\n\n")
                bodySb.append("﴿ سورة ").append(surahName(v.sura)).append(" ﴾\n")
            }
            bodySb.append(v.text).append(" ﴿").append(toArabicDigits(v.ayah)).append("﴾ ")
            val t = tafsirMap["${v.sura}:${v.ayah}"]
            if (!t.isNullOrBlank()) {
                tafsirSb.append("﴿").append(toArabicDigits(v.ayah)).append("﴾ ").append(t).append("\n")
            }
        }
        val bodyStr = bodySb.toString().trim().ifEmpty { "جاري تحميل المصحف الشريف..." }

        val availW = (pageView.width - pageView.paddingLeft - pageView.paddingRight)
            .takeIf { it > 100 } ?: (resources.displayMetrics.widthPixels - dp(160)).coerceAtLeast(480)
        val availH = (pageView.height - pageView.paddingTop - pageView.paddingBottom)
            .takeIf { it > 100 } ?: (resources.displayMetrics.heightPixels - dp(210)).coerceAtLeast(280)

        val optimalPx = computeOptimalTextSizePx(bodyStr, pageView.paint, availW, availH, sp(17f), sp(36f))
        pageView.setTextSize(TypedValue.COMPLEX_UNIT_PX, optimalPx)
        pageView.text = bodyStr
        tafsirView.text = tafsirSb.toString().trim().ifEmpty { "لا يوجد تفسير لهذه الصفحة." }

        val prefs = SettingsStore.prefs(this)
        prefs.edit()
            .putInt("khatmah_page", currentPage)
            .putInt(SettingsStore.KEY_ACTIVESURAHNUM, currentSura)
            .putInt(SettingsStore.KEY_MUSHAFBOOKMARKSURAH, currentSura)
            .putInt(SettingsStore.KEY_MUSHAFBOOKMARKAYAH, ps.ayah)
            .apply()
        if (currentSura == 18 && currentPage >= 304) {
            prefs.edit().putBoolean("kahf_done", true).apply()
            kahfBtn.text = "الكهف ✓"
        }
    }

    private fun computeOptimalTextSizePx(
        text: CharSequence,
        basePaint: TextPaint,
        widthPx: Int,
        heightPx: Int,
        minPx: Float,
        maxPx: Float
    ): Float {
        if (widthPx <= 0 || heightPx <= 0 || text.isEmpty()) return minPx
        val probe = TextPaint(basePaint).apply { flags = flags or Paint.ANTI_ALIAS_FLAG }
        var lo = minPx
        var hi = maxPx
        var best = minPx
        for (i in 0 until 14) {
            val mid = (lo + hi) / 2f
            probe.textSize = mid
            val h = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                StaticLayout.Builder.obtain(text, 0, text.length, probe, widthPx)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.35f)
                    .setIncludePad(false)
                    .build().height
            } else {
                @Suppress("DEPRECATION")
                StaticLayout(text, probe, widthPx, Layout.Alignment.ALIGN_CENTER, 1.35f, 0f, false).height
            }
            if (h <= heightPx) {
                best = mid
                lo = mid + 0.5f
            } else {
                hi = mid - 0.5f
            }
        }
        return best
    }

    private fun cycleReciter() {
        reciterIdx = (reciterIdx + 1) % RECITERS.size
        val rec = RECITERS[reciterIdx]
        reciterBtn.text = "القارئ: ${rec.nameAr}"
        SettingsStore.prefs(this).edit().putString(SettingsStore.KEY_MUSHAFRECITERID, rec.id).apply()
        if (audioPlaying) startSurahAudio(currentSura)
    }

    private fun toggleAudio() {
        if (audioPlaying) stopSurahAudio() else startSurahAudio(currentSura)
    }

    private fun startSurahAudio(sura: Int) {
        stopSurahAudio()
        val rec = RECITERS[reciterIdx]
        val url = rec.baseUrl + String.format(Locale.US, "%03d.mp3", sura)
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
                    mp.start()
                    audioPlaying = true
                    audioBtn.text = "إيقاف التلاوة"
                }
                setOnCompletionListener {
                    val autoNext = SettingsStore.getBooleanSafely(
                        SettingsStore.prefs(this@QuranActivity),
                        SettingsStore.KEY_MUSHAFAUTONEXT,
                        true
                    )
                    if (autoNext && currentSura < 114) {
                        goToPage(pageFor(currentSura + 1, 1))
                        startSurahAudio(currentSura)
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

    private fun stopSurahAudio() {
        audioPlaying = false
        audioBtn.text = "استماع للسورة"
        try { surahPlayer?.stop() } catch (_: Throwable) { }
        try { surahPlayer?.release() } catch (_: Throwable) { }
        surahPlayer = null
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_PAGE_DOWN -> {
                    goToPage(currentPage + 1); return true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_PAGE_UP -> {
                    goToPage(currentPage - 1); return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    if (suraDrawer.visibility == View.VISIBLE) {
                        suraDrawer.visibility = View.GONE
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        stopSurahAudio()
        super.onDestroy()
    }

    private fun surahName(sura: Int): String =
        if (sura in 1 until SURAH_NAMES.size) SURAH_NAMES[sura] else "سورة $sura"

    private fun toArabicDigits(n: Int): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return n.toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun sp(v: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)
}