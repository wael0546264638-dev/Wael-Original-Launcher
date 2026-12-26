package com.wael.tvlauncher.islamic

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Royal Cloud Islamic Library Add-on for Android TV (:islamic-addon)
 * 100% Native Kotlin, ZERO WebView.
 *
 * 7 Complete Pillars:
 * 1) القراء والإذاعات (MP3Quran API v3 + 178+ Live Radios + Pro Audio Player)
 * 2) قصص الأنبياء الصوتية الكاملة (الشيخ عثمان الخميس وعبد الكريم علوه — Archive.org)
 * 3) التفسير الكامل الـ 114 سورة (الميسّر، السعدي، ابن كثير، الجلالين + Disk Cache + TTS)
 * 4) موسوعة الحديث الشريف (الأربعون النووية، رياض الصالحين، القدسية، البخاري، مسلم + بحث فوري)
 * 5) حصن المسلم وأذكار اليوم والليلة (٨ أقسام كاملة + عداد تنازلي محفوظ)
 * 6) الرقية الشرعية (الآيات والأدعية كاملة + تلاوات صوتية صافية أونلاين)
 * 7) أسماء الله الحسنى الـ 99 + السبحة الإلكترونية الذكية المحفوظة
 */
class IslamicActivity : Activity(), TextToSpeech.OnInitListener, IslamicAudioController.Listener {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("wael_islamic_prefs", Context.MODE_PRIVATE) }

    private lateinit var rootFrame: FrameLayout
    private lateinit var headerTitleTv: TextView
    private lateinit var backBtn: TextView
    private lateinit var fontBtn: TextView
    private lateinit var ttsBtn: TextView
    private lateinit var contentHost: FrameLayout

    // Sticky mini-player bar at bottom when audio is active
    private lateinit var miniPlayerBar: LinearLayout
    private lateinit var miniTitleTv: TextView
    private lateinit var miniStateTv: TextView
    private lateinit var miniPlayBtn: TextView
    private var proDialog: Dialog? = null
    private var proDialogRefreshRunnable: Runnable? = null

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isSpeaking = false

    private enum class Section {
        HUB,
        RECITERS_RADIOS,
        RECITER_SURAHS,
        PROPHETS,
        TAFSIR_INDEX,
        TAFSIR_SURAH,
        HADITH,
        ADHKAR,
        RUQYAH,
        NAMES_TASBEEH
    }

    private var currentSection = Section.HUB
    private var fontScaleIdx = 1 // 0=normal, 1=large, 2=xlarge

    private data class HubItem(
        val icon: String,
        val title: String,
        val desc: String,
        val c1: Int,
        val c2: Int,
        val action: () -> Unit
    )

    // State for Reciters & Radios
    private var recitersMode = "reciters" // "reciters" | "radios"
    private var reciterRewayaFilter = "الكل"
    private var reciterQuery = ""
    private var cachedReciters: List<IslamicDataEngine.ReciterInfo> = emptyList()
    private var cachedRadios: List<IslamicDataEngine.RadioStation> = emptyList()
    private var activeReciter: IslamicDataEngine.ReciterInfo? = null
    private var activeMoshafIdx = 0

    // State for Prophets Stories
    private var activeProphetSeries = "khamis_short" // "khamis_short", "khamis_full", "alwa_full"
    private var prophetQuery = ""
    private val prophetSeriesCache = HashMap<String, List<IslamicDataEngine.AudioTrack>>()

    // State for Tafsir
    private var lastSurahNumber = 0
    private var activeSurah: IslamicDataEngine.SurahMeta? = null
    private var activeTafsirSource = "muyassar" // muyassar, saadi, ibnkathir, jalalayn
    private var activeTafsirAyahs: List<IslamicDataEngine.TafsirAyah> = emptyList()
    private var activeAyahIdx = 0

    // State for Hadith
    private var activeHadithTab = "nawawi" // nawawi, riyad, qudsi, bukhari, muslim
    private val hadithCache = HashMap<String, List<IslamicDataEngine.HadithItem>>()
    private var hadithPage = 0
    private var hadithQuery = ""

    // State for Adhkar (daily countdown persisted in prefs)
    private var activeAdhkarCat = "الصباح"
    private val todayKey: String by lazy {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    // Hub focus restoration
    private var lastHubCardIdx = 0

    private val goldColor = Color.parseColor("#FBBF24")
    private val goldSoftColor = Color.parseColor("#FFE082")
    private val emeraldDarkTop = Color.parseColor("#06231B")
    private val emeraldDarkMid = Color.parseColor("#0A2C23")
    private val emeraldDarkBot = Color.parseColor("#0B1914")

    /** Golden geometric Islamic corner ornaments rendered natively via Canvas (ZERO bitmaps). */
    private class IslamicFrameView(context: Context) : View(context) {
        private val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 251, 191, 36)
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        private val faintGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 251, 191, 36)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        private val path = Path()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val m = 14f
            canvas.drawRoundRect(m, m, w - m, h - m, 24f, 24f, faintGold)
            canvas.drawRoundRect(m + 6f, m + 6f, w - m - 6f, h - m - 6f, 20f, 20f, faintGold)

            val s = 48f
            val corners = listOf(
                floatArrayOf(m, m, 1f, 1f),
                floatArrayOf(w - m, m, -1f, 1f),
                floatArrayOf(m, h - m, 1f, -1f),
                floatArrayOf(w - m, h - m, -1f, -1f)
            )
            for (c in corners) {
                val cx = c[0]; val cy = c[1]; val dx = c[2]; val dy = c[3]
                path.reset()
                path.moveTo(cx, cy + dy * s)
                path.lineTo(cx, cy + dy * 12f)
                path.quadTo(cx, cy, cx + dx * 12f, cy)
                path.lineTo(cx + dx * s, cy)
                canvas.drawPath(path, gold)

                val rx = cx + dx * 22f
                val ry = cy + dy * 22f
                canvas.save()
                canvas.rotate(45f, rx, ry)
                canvas.drawRect(rx - 6f, ry - 6f, rx + 6f, ry + 6f, gold)
                canvas.restore()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Guard: this addon runs only inside Wael Original Launcher.
        run {
            val launcherPkg = "com.wael.tvlauncher"
            val launcherInfo = try { packageManager.getPackageInfo(launcherPkg, android.content.pm.PackageManager.GET_SIGNATURES) } catch (_: Throwable) { null }
            val selfInfo = try { packageManager.getPackageInfo(packageName, android.content.pm.PackageManager.GET_SIGNATURES) } catch (_: Throwable) { null }
            val launcherSig = launcherInfo?.signatures?.firstOrNull()?.toByteArray()
            val selfSig = selfInfo?.signatures?.firstOrNull()?.toByteArray()
            if (launcherInfo == null || launcherSig == null || selfSig == null || !launcherSig.contentEquals(selfSig)) {
                android.app.AlertDialog.Builder(this)
                    .setTitle("إضافة لانشر وائل")
                    .setMessage("هذه الإضافة تعمل حصرياً داخل لانشر وائل الأصلي (Wael Original Launcher)")
                    .setCancelable(false)
                    .setPositiveButton("إغلاق") { _, _ -> finish() }
                    .show()
                return
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        try { tts = TextToSpeech(this, this) } catch (_: Throwable) { }
        IslamicAudioController.addListener(this)
        buildShell()
        showHub()
        updateMiniPlayerBar()
    }

    override fun onDestroy() {
        IslamicAudioController.removeListener(this)
        dismissProPlayerDialog()
        if (!IslamicAudioController.backgroundEnabled) {
            IslamicAudioController.stop()
        }
        stopSpeech()
        try { tts?.shutdown() } catch (_: Throwable) { }
        handler.removeCallbacksAndMessages(null)
        io.shutdownNow()
        super.onDestroy()
    }

    override fun onAudioStateChanged() {
        if (isFinishing) return
        updateMiniPlayerBar()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            try {
                val res = tts?.setLanguage(Locale("ar"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(0.92f)
            } catch (_: Throwable) { ttsReady = false }
        }
    }

    private fun speakText(text: String) {
        if (!ttsReady) return
        try {
            if (isSpeaking) {
                tts?.stop()
                isSpeaking = false
                updateTtsButtonLabel()
                return
            }
            // Avoid talking over active recitation
            if (IslamicAudioController.state == IslamicAudioController.PlayState.PLAYING) {
                IslamicAudioController.pause()
            }
            val clean = text.replace(Regex("[۝ۚۖۗۙۘ«»]"), " ").take(1200)
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "islamic_${System.currentTimeMillis()}")
            isSpeaking = true
            updateTtsButtonLabel()
        } catch (_: Throwable) { }
    }

    private fun stopSpeech() {
        try { tts?.stop() } catch (_: Throwable) { }
        isSpeaking = false
        if (::ttsBtn.isInitialized) updateTtsButtonLabel()
    }

    private fun updateTtsButtonLabel() {
        if (isSpeaking) {
            ttsBtn.text = "⏹ إيقاف"
        } else {
            ttsBtn.text = if (currentSection == Section.TAFSIR_SURAH) "🔊 استمع للتفسير" else "🔊 استمع"
        }
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun textSp(base: Float): Float = when (fontScaleIdx) {
        0 -> base
        1 -> base + 2.5f
        else -> base + 5.5f
    }

    private fun bgGradient(
        c1: Int,
        c2: Int,
        radiusDp: Int = 18,
        stroke: Int = 0x55FBBF24,
        strokeDp: Int = 1
    ): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply {
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), stroke)
        }
    }

    private fun styleFocusable(
        v: View,
        c1: Int,
        c2: Int,
        f1: Int,
        f2: Int,
        radiusDp: Int = 18,
        stroke: Int = goldColor
    ) {
        v.isFocusable = true
        v.isFocusableInTouchMode = true
        v.background = bgGradient(c1, c2, radiusDp, 0x44FBBF24, 1)
        v.setOnFocusChangeListener { view, hasFocus ->
            view.background = if (hasFocus) {
                bgGradient(f1, f2, radiusDp, stroke, 3)
            } else {
                bgGradient(c1, c2, radiusDp, 0x44FBBF24, 1)
            }
            view.animate().scaleX(if (hasFocus) 1.03f else 1f).scaleY(if (hasFocus) 1.03f else 1f).setDuration(110).start()
        }
    }

    private fun brighten(color: Int): Int = Color.rgb(
        (Color.red(color) * 1.32f).toInt().coerceAtMost(255),
        (Color.green(color) * 1.32f).toInt().coerceAtMost(255),
        (Color.blue(color) * 1.32f).toInt().coerceAtMost(255)
    )

    private fun makeSearchBox(hintText: String, initial: String = "", onChange: (String) -> Unit): EditText {
        return EditText(this).apply {
            hint = hintText
            setText(initial)
            setTextColor(Color.WHITE)
            setHintTextColor(0xAAFDE68A.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(dp(16), dp(9), dp(16), dp(9))
            background = bgGradient(Color.parseColor("#08241C"), Color.parseColor("#051712"), 14, 0x88FBBF24.toInt(), 1)
            setOnFocusChangeListener { v, f ->
                v.background = bgGradient(
                    if (f) Color.parseColor("#113D30") else Color.parseColor("#08241C"),
                    Color.parseColor("#051712"),
                    14,
                    if (f) goldColor else 0x88FBBF24.toInt(),
                    if (f) 2 else 1
                )
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    onChange(s?.toString().orEmpty().trim())
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
    }

    private fun buildShell() {
        rootFrame = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(emeraldDarkTop, emeraldDarkMid, emeraldDarkBot)
            )
        }
        rootFrame.addView(IslamicFrameView(this), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(28), dp(20), dp(28), dp(18))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        }

        backBtn = TextView(this).apply {
            text = "↩ خروج"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(8), dp(18), dp(8))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 14)
            setOnClickListener { handleBack() }
        }
        header.addView(backBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)))

        headerTitleTv = TextView(this).apply {
            text = "🕌 المكتبة الإسلامية الملكية الشاملة"
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), 0, dp(16), 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        header.addView(headerTitleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        ttsBtn = TextView(this).apply {
            text = "🔊 استمع"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(14), dp(8), dp(14), dp(8))
            styleFocusable(this, Color.parseColor("#4A3B10"), Color.parseColor("#2A2007"), Color.parseColor("#7A6118"), Color.parseColor("#47370A"), 14)
        }
        header.addView(ttsBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)).apply { marginEnd = dp(8) })

        fontBtn = TextView(this).apply {
            text = "A+ / A-"
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            styleFocusable(this, Color.parseColor("#1A3F33"), Color.parseColor("#102921"), Color.parseColor("#2E6B55"), Color.parseColor("#1B4738"), 14)
            setOnClickListener {
                fontScaleIdx = (fontScaleIdx + 1) % 3
                text = when (fontScaleIdx) { 0 -> "الخط: عادي"; 1 -> "الخط: كبير"; else -> "الخط: ضخم" }
                when (currentSection) {
                    Section.TAFSIR_SURAH -> renderCurrentTafsirAyah()
                    Section.HADITH -> showHadith()
                    Section.ADHKAR -> showAdhkar()
                    Section.RUQYAH -> showRuqyah()
                    else -> {}
                }
            }
        }
        header.addView(fontBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)))
        col.addView(header)

        contentHost = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(10)
            }
        }
        col.addView(contentHost)

        // Sticky Pro Mini-Player Bar
        miniPlayerBar = buildMiniPlayerBar()
        col.addView(miniPlayerBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })

        rootFrame.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(rootFrame)
    }

    private fun buildMiniPlayerBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = bgGradient(0xEE0B2B22.toInt(), 0xEE061913.toInt(), 16, goldColor, 2)
            visibility = View.GONE
        }
        val infoCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        miniTitleTv = TextView(this).apply {
            text = ""
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        miniStateTv = TextView(this).apply {
            text = ""
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
        }
        infoCol.addView(miniTitleTv)
        infoCol.addView(miniStateTv)
        bar.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) })

        fun miniBtn(label: String, bg1: Int = Color.parseColor("#134235"), bg2: Int = Color.parseColor("#0B2A22"), action: () -> Unit): TextView {
            return TextView(this).apply {
                text = label
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(6), dp(12), dp(6))
                styleFocusable(this, bg1, bg2, brighten(bg1), brighten(bg2), 12)
                setOnClickListener { action() }
            }
        }

        val prevB = miniBtn("⏮") { IslamicAudioController.prev() }
        val rwdB = miniBtn("-10ث") { IslamicAudioController.seekBy(-10_000) }
        miniPlayBtn = miniBtn("⏸", Color.parseColor("#854D0E"), Color.parseColor("#5C3308")) { IslamicAudioController.togglePlayPause() }
        val fwdB = miniBtn("+10ث") { IslamicAudioController.seekBy(10_000) }
        val nxtB = miniBtn("⏭") { IslamicAudioController.next() }
        val openProB = miniBtn("🎛️ المشغّل", Color.parseColor("#0D523B"), Color.parseColor("#062B1F")) { showProPlayerDialog() }
        val stopB = miniBtn("⏹", Color.parseColor("#7F1D1D"), Color.parseColor("#450A0A")) { IslamicAudioController.stop() }

        listOf(prevB, rwdB, miniPlayBtn, fwdB, nxtB, openProB, stopB).forEach { b ->
            bar.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(6)
            })
        }
        return bar
    }

    private fun updateMiniPlayerBar() {
        val tr = IslamicAudioController.currentTrack
        val st = IslamicAudioController.state
        if (tr == null || st == IslamicAudioController.PlayState.IDLE) {
            miniPlayerBar.visibility = View.GONE
            return
        }
        miniPlayerBar.visibility = View.VISIBLE
        miniTitleTv.text = "🎧 ${tr.title}"
        val sleepLeft = IslamicAudioController.remainingSleepMinutes()
        val sleepBadge = if (sleepLeft > 0) "  ·  ⏱ $sleepLeft د" else ""
        val spdBadge = if (!tr.isLiveStream) "  ·  ${IslamicAudioController.speed}x" else "  ·  بث مباشر"
        miniStateTv.text = when (st) {
            IslamicAudioController.PlayState.LOADING -> "⏳ جارٍ التحميل... (${tr.subtitle})"
            IslamicAudioController.PlayState.ERROR -> "⚠ ${IslamicAudioController.statusMessage}"
            IslamicAudioController.PlayState.PAUSED -> "⏸ متوقف مؤقتاً — ${tr.subtitle}$spdBadge$sleepBadge"
            else -> "▶ قيد التشغيل — ${tr.subtitle}$spdBadge$sleepBadge"
        }
        miniPlayBtn.text = if (st == IslamicAudioController.PlayState.PLAYING) "⏸" else "▶"
    }

    private fun showProPlayerDialog() {
        dismissProPlayerDialog()
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(22), dp(26), dp(22))
            background = bgGradient(Color.parseColor("#082920"), Color.parseColor("#041410"), 22, goldColor, 2)
        }

        val titleTv = TextView(this).apply {
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 2
        }
        val subTv = TextView(this).apply {
            setTextColor(Color.parseColor("#B2DFDB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(10))
        }
        val timeTv = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        }
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
        }
        box.addView(titleTv)
        box.addView(subTv)
        box.addView(timeTv)
        box.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10)).apply { bottomMargin = dp(14) })

        val transportRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        fun proBtn(lbl: String, c1: Int = Color.parseColor("#134235"), c2: Int = Color.parseColor("#0B2A22"), act: () -> Unit): TextView {
            return TextView(this).apply {
                text = lbl
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(10), dp(14), dp(10))
                styleFocusable(this, c1, c2, brighten(c1), brighten(c2), 14)
                setOnClickListener { act() }
            }
        }
        val prevBtn = proBtn("⏮ السابق") { IslamicAudioController.prev() }
        val r30Btn = proBtn("-30 ث") { IslamicAudioController.seekBy(-30_000) }
        val r10Btn = proBtn("-10 ث") { IslamicAudioController.seekBy(-10_000) }
        val playPauseBtn = proBtn("⏸ إيقاف مؤقت", Color.parseColor("#92620A"), Color.parseColor("#573804")) {
            IslamicAudioController.togglePlayPause()
        }
        val f10Btn = proBtn("+10 ث") { IslamicAudioController.seekBy(10_000) }
        val f30Btn = proBtn("+30 ث") { IslamicAudioController.seekBy(30_000) }
        val nextBtn = proBtn("التالي ⏭") { IslamicAudioController.next() }
        listOf(prevBtn, r30Btn, r10Btn, playPauseBtn, f10Btn, f30Btn, nextBtn).forEach { b ->
            transportRow.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        box.addView(transportRow)

        val optRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, dp(10), 0, 0)
        }
        val speedBtn = proBtn("⚡ السرعة: ${IslamicAudioController.speed}x") {
            IslamicAudioController.cycleSpeed()
        }
        val sleepBtn = proBtn("⏱ مؤقت النوم: بدون") {
            IslamicAudioController.cycleSleepTimer()
        }
        val bgBtn = proBtn("🔊 الخلفية: مفعّلة") {
            IslamicAudioController.toggleBackgroundMode(this)
        }
        val stopAllBtn = proBtn("⏹ إيقاف نهائي", Color.parseColor("#7F1D1D"), Color.parseColor("#450A0A")) {
            IslamicAudioController.stop()
            dismissProPlayerDialog()
        }
        val closeBtn = proBtn("↩ إغلاق") { dismissProPlayerDialog() }

        listOf(speedBtn, sleepBtn, bgBtn, stopAllBtn, closeBtn).forEach { b ->
            optRow.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        box.addView(optRow)

        fun refreshProUi() {
            val tr = IslamicAudioController.currentTrack
            if (tr == null || IslamicAudioController.state == IslamicAudioController.PlayState.IDLE) {
                titleTv.text = "لا يوجد تشغيل نشط"
                subTv.text = ""
                timeTv.text = "00:00 / 00:00"
                bar.progress = 0
                return
            }
            titleTv.text = tr.title
            subTv.text = "${tr.subtitle}  (${IslamicAudioController.currentIndex + 1} / ${IslamicAudioController.playlist.size.coerceAtLeast(1)})"
            if (tr.isLiveStream) {
                timeTv.text = "🔴 بث إذاعي مباشر"
                bar.isIndeterminate = IslamicAudioController.state == IslamicAudioController.PlayState.LOADING
                if (!bar.isIndeterminate) bar.progress = 1000
            } else {
                bar.isIndeterminate = IslamicAudioController.state == IslamicAudioController.PlayState.LOADING
                val pos = IslamicAudioController.getPositionMs()
                val dur = IslamicAudioController.getDurationMs()
                timeTv.text = "${formatMs(pos)}  /  ${if (dur > 0) formatMs(dur) else "--:--"}"
                bar.progress = if (dur > 0) ((pos.toLong() * 1000L) / dur).toInt().coerceIn(0, 1000) else 0
            }
            playPauseBtn.text = if (IslamicAudioController.state == IslamicAudioController.PlayState.PLAYING) "⏸ إيقاف مؤقت" else "▶ تشغيل"
            speedBtn.text = "⚡ السرعة: ${IslamicAudioController.speed}x"
            val rem = IslamicAudioController.remainingSleepMinutes()
            sleepBtn.text = if (rem > 0) "⏱ مؤقت: $rem د" else "⏱ مؤقت: بدون"
            bgBtn.text = if (IslamicAudioController.backgroundEnabled) "🔊 الخلفية: مفعّلة" else "🔇 الخلفية: معطّلة"
        }

        val ticker = object : Runnable {
            override fun run() {
                if (!dlg.isShowing || isFinishing) return
                refreshProUi()
                handler.postDelayed(this, 500L)
            }
        }
        proDialogRefreshRunnable = ticker
        refreshProUi()
        dlg.setContentView(box)
        dlg.setOnDismissListener {
            proDialogRefreshRunnable?.let { handler.removeCallbacks(it) }
            proDialogRefreshRunnable = null
            proDialog = null
        }
        dlg.show()
        dlg.window?.setLayout(dp(780), ViewGroup.LayoutParams.WRAP_CONTENT)
        handler.postDelayed(ticker, 500L)
        playPauseBtn.post { playPauseBtn.requestFocus() }
        proDialog = dlg
    }

    private fun dismissProPlayerDialog() {
        proDialogRefreshRunnable?.let { handler.removeCallbacks(it) }
        proDialogRefreshRunnable = null
        try { proDialog?.dismiss() } catch (_: Throwable) { }
        proDialog = null
    }

    private fun formatMs(ms: Int): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun handleBack() {
        stopSpeech()
        when (currentSection) {
            Section.HUB -> finish()
            Section.TAFSIR_SURAH -> showTafsirIndex()
            Section.RECITER_SURAHS -> showRecitersAndRadios()
            else -> showHub()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = handleBack()

    // ------------------------------------------------------------------
    // HUB: 7 COMPREHENSIVE ROYAL ISLAMIC PILLARS
    // ------------------------------------------------------------------
    private fun showHub() {
        currentSection = Section.HUB
        backBtn.text = "↩ خروج"
        headerTitleTv.text = "🕌 المكتبة الإسلامية الملكية الشاملة"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val items = listOf(
            HubItem("🎙️", "القراء والإذاعات", "٢٤٦+ قارئاً بروايات متعددة و١٧٨ إذاعة مباشرة", Color.parseColor("#0D523B"), Color.parseColor("#062B1F")) { showRecitersAndRadios() },
            HubItem("🕊️", "قصص الأنبياء الصوتية", "الشيخ عثمان الخميس وعبد الكريم علوه (آدم إلى عيسى)", Color.parseColor("#1D4E6B"), Color.parseColor("#0E293B")) { showProphetsStories() },
            HubItem("📖", "التفسير الكامل (١١٤ سورة)", "الميسّر • السعدي • ابن كثير • الجلالين مع استماع", Color.parseColor("#145E4A"), Color.parseColor("#072F24")) { showTafsirIndex() },
            HubItem("📜", "موسوعة الحديث الشريف", "الأربعون • رياض الصالحين • البخاري • مسلم • القدسية", Color.parseColor("#1B4965"), Color.parseColor("#0D2535")) { showHadith() },
            HubItem("🤲", "حصن المسلم والأذكار", "٨ أقسام متكاملة (الصباح، المساء، المسجد، السفر...)", Color.parseColor("#155E54"), Color.parseColor("#08332D")) { showAdhkar() },
            HubItem("🛡️", "الرقية الشرعية", "آيات الرقية كاملة + تلاوات صوتية صافية أونلاين", Color.parseColor("#5C4312"), Color.parseColor("#302208")) { showRuqyah() },
            HubItem("✨", "أسماء الله والسبحة", "٩٩ اسماً بالشرح + سبحة إلكترونية ذكية محفوظة", Color.parseColor("#47265A"), Color.parseColor("#241130")) { showNamesAndTasbeeh() }
        )

        val gridHost = FrameLayout(this)

        fun renderHubCards(query: String) {
            gridHost.removeAllViews()
            val q = IslamicDataEngine.normalizeAr(query)
            val filtered = if (q.isBlank()) items else items.filter {
                IslamicDataEngine.normalizeAr(it.title).contains(q) ||
                    IslamicDataEngine.normalizeAr(it.desc).contains(q)
            }
            if (filtered.isEmpty()) {
                gridHost.addView(TextView(this).apply {
                    text = "لا يوجد قسم مطابق لـ «$query» — اضغط على التفسير أو الحديث أو القراء للبحث بداخلها."
                    setTextColor(goldSoftColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    gravity = Gravity.CENTER
                }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                return
            }

            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER }
            val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER }

            var first: View? = null
            var restoreView: View? = null
            val split = if (filtered.size > 4) 4 else filtered.size

            filtered.forEachIndexed { idx, item ->
                val origIdx = items.indexOf(item)
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(14), dp(14), dp(14), dp(14))
                    styleFocusable(this, item.c1, item.c2, brighten(item.c1), brighten(item.c2), 20)
                    setOnClickListener {
                        lastHubCardIdx = origIdx
                        item.action()
                    }
                }
                card.addView(TextView(this).apply {
                    text = item.icon
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
                    gravity = Gravity.CENTER
                })
                card.addView(TextView(this).apply {
                    text = item.title
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(0, dp(6), 0, dp(4))
                })
                card.addView(TextView(this).apply {
                    text = item.desc
                    setTextColor(Color.parseColor("#E0F2F1"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                })
                val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    setMargins(dp(7), dp(6), dp(7), dp(6))
                }
                if (idx < split) row1.addView(card, lp) else row2.addView(card, lp)
                if (first == null) first = card
                if (origIdx == lastHubCardIdx) restoreView = card
            }
            box.addView(row1, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            if (row2.childCount > 0) {
                box.addView(row2, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            }
            gridHost.addView(box, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            if (query.isBlank()) {
                val target = restoreView ?: first
                target?.post { target.requestFocus() }
            }
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(8))
        }
        topBar.addView(TextView(this).apply {
            text = "الأقسام السبعة الشاملة — سريعة ومفحوصة 100%"
            setTextColor(Color.parseColor("#B2DFDB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(12), 0)
        })
        val searchBox = makeSearchBox("🔍 ابحث في أقسام المكتبة...") { renderHubCards(it) }
        topBar.addView(searchBox, LinearLayout.LayoutParams(0, dp(40), 1f))
        wrap.addView(topBar)
        wrap.addView(gridHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        renderHubCards("")
    }

    // ------------------------------------------------------------------
    // 1. MP3QURAN RECITERS & LIVE RADIOS
    // ------------------------------------------------------------------
    private fun showRecitersAndRadios() {
        currentSection = Section.RECITERS_RADIOS
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🎙️ مكتبة القراء والتلاوات والإذاعات"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(8))
        }
        listOf("reciters" to "🎙️ القراء والمصاحف", "radios" to "📻 الإذاعات المباشرة").forEach { (id, lbl) ->
            val act = recitersMode == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(16), dp(8), dp(16), dp(8))
                styleFocusable(
                    this,
                    if (act) goldColor else Color.parseColor("#134235"),
                    if (act) Color.parseColor("#D97706") else Color.parseColor("#0B2A22"),
                    goldSoftColor, Color.parseColor("#F59E0B"), 14
                )
                setOnClickListener {
                    recitersMode = id
                    showRecitersAndRadios()
                }
            }
            topBar.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }

        val listHost = FrameLayout(this)
        val searchBox = makeSearchBox(
            if (recitersMode == "reciters") "🔍 ابحث باسم القارئ..." else "🔍 ابحث باسم الإذاعة...",
            reciterQuery
        ) { q ->
            reciterQuery = q
            if (recitersMode == "reciters" && cachedReciters.isNotEmpty()) {
                renderRecitersGrid(listHost)
            } else if (recitersMode == "radios" && cachedRadios.isNotEmpty()) {
                renderRadiosGrid(listHost)
            }
        }
        topBar.addView(searchBox, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(topBar)

        if (recitersMode == "reciters") {
            val revBar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(0, 0, 0, dp(8))
            }
            listOf("الكل", "حفص", "ورش", "قالون", "المجود", "المعلم").forEach { rw ->
                val act = reciterRewayaFilter == rw
                val rChip = TextView(this).apply {
                    text = rw
                    setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    styleFocusable(
                        this,
                        if (act) goldSoftColor else Color.parseColor("#0D3B2E"),
                        if (act) goldColor else Color.parseColor("#07221B"),
                        goldSoftColor, goldColor, 12
                    )
                    setOnClickListener {
                        reciterRewayaFilter = rw
                        showRecitersAndRadios()
                    }
                }
                revBar.addView(rChip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
            }
            root.addView(revBar)
        }

        root.addView(listHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        if (recitersMode == "reciters") {
            if (cachedReciters.isNotEmpty()) {
                renderRecitersGrid(listHost)
                return
            }
            showLoading(listHost, "⏳ جارٍ جلب مكتبة القراء الرسمية من MP3Quran...")
            io.execute {
                val loaded = IslamicDataEngine.fetchMp3QuranReciters(this)
                handler.post {
                    if (isFinishing || currentSection != Section.RECITERS_RADIOS || recitersMode != "reciters") return@post
                    cachedReciters = loaded
                    renderRecitersGrid(listHost)
                }
            }
        } else {
            if (cachedRadios.isNotEmpty()) {
                renderRadiosGrid(listHost)
                return
            }
            showLoading(listHost, "⏳ جارٍ جلب الإذاعات الإسلامية المباشرة...")
            io.execute {
                val loaded = IslamicDataEngine.fetchMp3QuranRadios(this)
                handler.post {
                    if (isFinishing || currentSection != Section.RECITERS_RADIOS || recitersMode != "radios") return@post
                    cachedRadios = loaded
                    renderRadiosGrid(listHost)
                }
            }
        }
    }

    private fun renderRecitersGrid(host: FrameLayout) {
        host.removeAllViews()
        val q = IslamicDataEngine.normalizeAr(reciterQuery)
        val filtered = cachedReciters.filter { r ->
            val matchName = q.isBlank() || IslamicDataEngine.normalizeAr(r.name).contains(q)
            val matchRev = reciterRewayaFilter == "الكل" ||
                r.moshafs.any { IslamicDataEngine.normalizeAr(it.name).contains(IslamicDataEngine.normalizeAr(reciterRewayaFilter)) }
            matchName && matchRev
        }
        if (filtered.isEmpty()) {
            showEmpty(host, "لا يوجد قراء مطابقون حالياً.")
            return
        }
        val sv = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount = 3; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, dp(2), 0, dp(14)) }
        var first: View? = null
        filtered.take(120).forEach { rec ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                styleFocusable(this, Color.parseColor("#0D3B2E"), Color.parseColor("#07221B"), Color.parseColor("#186A53"), Color.parseColor("#0E4A37"), 14)
                setOnClickListener {
                    activeReciter = rec
                    activeMoshafIdx = if (reciterRewayaFilter == "الكل") 0 else {
                        rec.moshafs.indexOfFirst {
                            IslamicDataEngine.normalizeAr(it.name).contains(IslamicDataEngine.normalizeAr(reciterRewayaFilter))
                        }.coerceAtLeast(0)
                    }
                    showReciterSurahs()
                }
            }
            card.addView(TextView(this).apply {
                text = "🎙️ ${rec.name}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            val m0 = rec.moshafs.firstOrNull()
            card.addView(TextView(this).apply {
                text = "${m0?.name.orEmpty()}  (${rec.moshafs.size} مصحف)"
                setTextColor(goldSoftColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = 0; height = dp(74)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            })
            if (first == null) first = card
        }
        sv.addView(grid)
        host.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (reciterQuery.isBlank()) first?.post { first?.requestFocus() }
    }

    private fun showReciterSurahs() {
        val rec = activeReciter ?: return
        currentSection = Section.RECITER_SURAHS
        backBtn.text = "↩ القراء"
        headerTitleTv.text = "🎙️ ${rec.name}"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val moshaf = rec.moshafs.getOrNull(activeMoshafIdx) ?: rec.moshafs.firstOrNull() ?: return
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        if (rec.moshafs.size > 1) {
            val mBar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(0, 0, 0, dp(8))
            }
            rec.moshafs.forEachIndexed { idx, m ->
                val act = idx == activeMoshafIdx
                val chip = TextView(this).apply {
                    text = m.name
                    setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(14), dp(7), dp(14), dp(7))
                    styleFocusable(
                        this,
                        if (act) goldColor else Color.parseColor("#134235"),
                        if (act) Color.parseColor("#D97706") else Color.parseColor("#0B2A22"),
                        goldSoftColor, goldColor, 12
                    )
                    setOnClickListener { activeMoshafIdx = idx; showReciterSurahs() }
                }
                mBar.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
            }
            root.addView(mBar)
        }

        val queue = moshaf.surahNumbers.mapNotNull { sNum ->
            val meta = IslamicDataEngine.localSurahs114.getOrNull(sNum - 1) ?: return@mapNotNull null
            val padded = String.format(Locale.US, "%03d", sNum)
            IslamicDataEngine.AudioTrack(
                title = "سورة ${meta.name}",
                subtitle = "${rec.name} — ${moshaf.name}",
                url = "${moshaf.server}$padded.mp3"
            )
        }

        val sv = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount = 4; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, dp(2), 0, dp(16)) }
        var first: View? = null
        moshaf.surahNumbers.forEachIndexed { idx, sNum ->
            val meta = IslamicDataEngine.localSurahs114.getOrNull(sNum - 1) ?: return@forEachIndexed
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(8), dp(10), dp(8))
                styleFocusable(this, Color.parseColor("#0D3B2E"), Color.parseColor("#07221B"), Color.parseColor("#186A53"), Color.parseColor("#0E4A37"), 14)
                setOnClickListener {
                    IslamicAudioController.playQueue(this@IslamicActivity, queue, idx)
                }
            }
            card.addView(TextView(this).apply {
                text = "▶ ${meta.number}. ${meta.name}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            card.addView(TextView(this).apply {
                text = "${meta.ayahs} آية"
                setTextColor(goldSoftColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                gravity = Gravity.CENTER
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = 0; height = dp(66)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            })
            if (first == null) first = card
        }
        sv.addView(grid)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun renderRadiosGrid(host: FrameLayout) {
        host.removeAllViews()
        val q = IslamicDataEngine.normalizeAr(reciterQuery)
        val filtered = if (q.isBlank()) cachedRadios else cachedRadios.filter {
            IslamicDataEngine.normalizeAr(it.name).contains(q)
        }
        if (filtered.isEmpty()) {
            showEmpty(host, "لا توجد إذاعات مطابقة.")
            return
        }
        val queue = filtered.map { st ->
            IslamicDataEngine.AudioTrack(
                title = st.name,
                subtitle = "بث إذاعي مباشر — MP3Quran",
                url = st.url,
                isLiveStream = true
            )
        }
        val sv = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount = 3; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, dp(2), 0, dp(14)) }
        var first: View? = null
        filtered.take(120).forEachIndexed { idx, st ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                val c1 = if (st.featured) Color.parseColor("#5C4312") else Color.parseColor("#134235")
                val c2 = if (st.featured) Color.parseColor("#302208") else Color.parseColor("#0B2A22")
                styleFocusable(this, c1, c2, brighten(c1), brighten(c2), 14)
                setOnClickListener {
                    IslamicAudioController.playQueue(this@IslamicActivity, queue, idx)
                }
            }
            card.addView(TextView(this).apply {
                text = "📻 ${st.name}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            card.addView(TextView(this).apply {
                text = if (st.featured) "⭐ إذاعة مختارة · بث مباشر ٢٤ ساعة" else "بث مباشر ٢٤ ساعة"
                setTextColor(goldSoftColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = 0; height = dp(70)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            })
            if (first == null) first = card
        }
        sv.addView(grid)
        host.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (reciterQuery.isBlank()) first?.post { first?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 2. PROPHETS AUDIO STORIES (OTHMAN AL-KHAMIS & ABDUL KARIM ALWA)
    // ------------------------------------------------------------------
    private fun showProphetsStories() {
        currentSection = Section.PROPHETS
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🕊️ قصص الأنبياء الصوتية الكاملة"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        listOf(
            "khamis_short" to "الشيخ عثمان الخميس (٢١ حلقة)",
            "khamis_full" to "الشيخ عثمان الخميس (٦٥ حلقة)",
            "alwa_full" to "الشيخ عبد الكريم علوه (٥٣ حلقة)"
        ).forEach { (id, lbl) ->
            val act = activeProphetSeries == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14), dp(8), dp(14), dp(8))
                styleFocusable(
                    this,
                    if (act) goldColor else Color.parseColor("#1D4E6B"),
                    if (act) Color.parseColor("#D97706") else Color.parseColor("#0E293B"),
                    goldSoftColor, goldColor, 14
                )
                setOnClickListener {
                    activeProphetSeries = id
                    prophetQuery = ""
                    showProphetsStories()
                }
            }
            topBar.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }

        val listHost = FrameLayout(this)
        val searchBox = makeSearchBox("🔍 ابحث باسم النبي...", prophetQuery) { q ->
            prophetQuery = q
            prophetSeriesCache[activeProphetSeries]?.let { renderProphetEpisodes(listHost, it) }
        }
        topBar.addView(searchBox, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(topBar)
        root.addView(listHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val cached = prophetSeriesCache[activeProphetSeries]
        if (!cached.isNullOrEmpty()) {
            renderProphetEpisodes(listHost, cached)
            return
        }
        showLoading(listHost, "⏳ جارٍ تحميل قائمة حلقات قصص الأنبياء من Archive.org...")
        val seriesNow = activeProphetSeries
        io.execute {
            val loaded = IslamicDataEngine.fetchProphetsEpisodes(this, seriesNow)
            handler.post {
                if (isFinishing || currentSection != Section.PROPHETS || activeProphetSeries != seriesNow) return@post
                prophetSeriesCache[seriesNow] = loaded
                renderProphetEpisodes(listHost, loaded)
            }
        }
    }

    private fun renderProphetEpisodes(host: FrameLayout, fullList: List<IslamicDataEngine.AudioTrack>) {
        host.removeAllViews()
        val q = IslamicDataEngine.normalizeAr(prophetQuery)
        val filtered = if (q.isBlank()) fullList else fullList.filter {
            IslamicDataEngine.normalizeAr(it.title).contains(q)
        }
        if (filtered.isEmpty()) {
            showEmpty(host, "لا توجد حلقات مطابقة.")
            return
        }
        val sv = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount = 2; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, dp(2), 0, dp(14)) }
        var first: View? = null
        filtered.forEachIndexed { idx, tr ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(10), dp(16), dp(10))
                styleFocusable(this, Color.parseColor("#133B54"), Color.parseColor("#0A2130"), Color.parseColor("#1F5D82"), Color.parseColor("#10354D"), 14)
                setOnClickListener {
                    IslamicAudioController.playQueue(this@IslamicActivity, filtered, idx)
                }
            }
            card.addView(TextView(this).apply {
                text = "🎧 ${tr.title}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            card.addView(TextView(this).apply {
                text = tr.subtitle
                setTextColor(goldSoftColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = 0; height = dp(72)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            })
            if (first == null) first = card
        }
        sv.addView(grid)
        host.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (prophetQuery.isBlank()) first?.post { first?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 3. CLOUD TAFSIR (114 SURAHS INSTANT + MUYASSAR/SAADI/IBN KATHIR/JALALAYN)
    // ------------------------------------------------------------------
    private fun showTafsirIndex() {
        currentSection = Section.TAFSIR_INDEX
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📖 التفسير الكامل (١١٤ سورة)"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        listOf(
            "muyassar" to "التفسير الميسّر",
            "saadi" to "تفسير السعدي",
            "ibnkathir" to "تفسير ابن كثير",
            "jalalayn" to "الجلالين"
        ).forEach { (id, lbl) ->
            val act = activeTafsirSource == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14), dp(8), dp(14), dp(8))
                styleFocusable(
                    this,
                    if (act) goldColor else Color.parseColor("#134235"),
                    if (act) Color.parseColor("#D97706") else Color.parseColor("#0B2A22"),
                    goldSoftColor, goldColor, 14
                )
                setOnClickListener { activeTafsirSource = id; showTafsirIndex() }
            }
            topBar.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(7) })
        }

        val gridHost = FrameLayout(this)
        val searchBox = makeSearchBox("🔍 ابحث باسم السورة أو رقمها...") { q ->
            val clean = IslamicDataEngine.normalizeAr(q)
            val filtered = if (clean.isBlank()) IslamicDataEngine.localSurahs114 else IslamicDataEngine.localSurahs114.filter {
                IslamicDataEngine.normalizeAr(it.name).contains(clean) || it.number.toString() == clean
            }
            gridHost.removeAllViews()
            fillSurahGrid(gridHost, filtered)
        }
        topBar.addView(searchBox, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(topBar)
        root.addView(gridHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        fillSurahGrid(gridHost, IslamicDataEngine.localSurahs114)
    }

    private fun fillSurahGrid(host: FrameLayout, list: List<IslamicDataEngine.SurahMeta>) {
        val sv = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount = 4; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(dp(2), dp(4), dp(2), dp(16)) }
        var first: View? = null
        var restoreView: View? = null
        list.forEach { s ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(8), dp(10), dp(8))
                styleFocusable(this, Color.parseColor("#0D3B2E"), Color.parseColor("#07221B"), Color.parseColor("#186A53"), Color.parseColor("#0E4A37"), 14)
                setOnClickListener {
                    lastSurahNumber = s.number
                    openSurahTafsir(s)
                }
            }
            card.addView(TextView(this).apply {
                text = "${s.number}. سورة ${s.name}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            card.addView(TextView(this).apply {
                text = "${s.ayahs} آية · ${if (s.type.equals("Meccan", true)) "مكية" else "مدنية"}"
                setTextColor(Color.parseColor("#B2DFDB"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = 0; height = dp(70)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            })
            if (first == null) first = card
            if (s.number == lastSurahNumber) restoreView = card
        }
        sv.addView(grid)
        host.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val target = restoreView ?: first
        target?.post { target.requestFocus() }
    }

    private fun openSurahTafsir(surah: IslamicDataEngine.SurahMeta) {
        currentSection = Section.TAFSIR_SURAH
        activeSurah = surah
        activeAyahIdx = 0
        backBtn.text = "↩ السور"
        val srcTitle = when (activeTafsirSource) {
            "saadi" -> "السعدي"
            "ibnkathir" -> "ابن كثير"
            "jalalayn" -> "الجلالين"
            else -> "الميسّر"
        }
        headerTitleTv.text = "سورة ${surah.name} — تفسير $srcTitle"
        fontBtn.visibility = View.VISIBLE
        ttsBtn.visibility = View.VISIBLE
        updateTtsButtonLabel()
        contentHost.removeAllViews()
        showLoading(contentHost, "⏳ جارٍ تحميل آيات سورة ${surah.name} وتفسير $srcTitle...")

        io.execute {
            val loaded = IslamicDataEngine.fetchSurahTafsirCached(this, surah.number, activeTafsirSource)
            handler.post {
                if (isFinishing || currentSection != Section.TAFSIR_SURAH) return@post
                activeTafsirAyahs = loaded
                activeAyahIdx = 0
                if (loaded.isEmpty()) {
                    contentHost.removeAllViews()
                    showEmpty(contentHost, "تعذّر تحميل التفسير حالياً — تحقق من الإنترنت وحاول مجدداً.")
                } else {
                    renderCurrentTafsirAyah()
                }
            }
        }
    }

    private fun renderCurrentTafsirAyah() {
        val surah = activeSurah ?: return
        val ayahs = activeTafsirAyahs
        if (ayahs.isEmpty()) return
        activeAyahIdx = activeAyahIdx.coerceIn(0, ayahs.lastIndex)
        val a = ayahs[activeAyahIdx]

        val speakBody = { speakText("${a.text}. التفسير: ${a.tafsir}") }
        ttsBtn.setOnClickListener { speakBody() }

        contentHost.removeAllViews()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        val ctrl = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        val prevBtn = TextView(this).apply {
            text = "◀ الآية السابقة"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(8), dp(16), dp(8))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 14)
            setOnClickListener { stopSpeech(); if (activeAyahIdx > 0) { activeAyahIdx--; renderCurrentTafsirAyah() } }
        }
        val listenBtn = TextView(this).apply {
            text = "🔊 استماع للتفسير"
            setTextColor(Color.rgb(15, 23, 42))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(8), dp(16), dp(8))
            styleFocusable(this, goldColor, Color.parseColor("#D97706"), goldSoftColor, goldColor, 14)
            setOnClickListener { speakBody() }
        }
        val nextBtn = TextView(this).apply {
            text = "الآية التالية ▶"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(8), dp(16), dp(8))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 14)
            setOnClickListener { stopSpeech(); if (activeAyahIdx < ayahs.lastIndex) { activeAyahIdx++; renderCurrentTafsirAyah() } }
        }
        val counter = TextView(this).apply {
            text = "سورة ${surah.name}  ·  آية ${a.number} من ${ayahs.size}"
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        ctrl.addView(prevBtn)
        ctrl.addView(counter, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        ctrl.addView(listenBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        ctrl.addView(nextBtn)
        col.addView(ctrl)

        val sv = ScrollView(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(20), dp(24), dp(22))
            background = bgGradient(0xDD0A2E23.toInt(), 0xEE051A14.toInt(), 20, (0x88FBBF24L).toInt(), 2)
        }
        body.addView(TextView(this).apply {
            text = "﴿${a.text}﴾ (${a.number})"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(23f))
            setLineSpacing(dp(10).toFloat(), 1.2f)
            setPadding(0, 0, 0, dp(14))
        })
        body.addView(View(this).apply { setBackgroundColor(0x55FBBF24) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { bottomMargin = dp(14) })
        body.addView(TextView(this).apply {
            text = a.tafsir.ifBlank { "لا يوجد تفسير نصي متاح لهذه الآية في المصدر المحدد." }
            setTextColor(Color.parseColor("#E0F2F1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(17.5f))
            setLineSpacing(dp(8).toFloat(), 1.18f)
        })
        sv.addView(body)
        col.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        nextBtn.post { nextBtn.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 4. HUGE HADITH ENCYCLOPEDIA
    // ------------------------------------------------------------------
    private fun showHadith() {
        currentSection = Section.HADITH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📜 موسوعة الحديث الشريف"
        fontBtn.visibility = View.VISIBLE
        ttsBtn.visibility = View.VISIBLE
        updateTtsButtonLabel()
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        listOf(
            "nawawi" to "الأربعون النووية",
            "riyad" to "رياض الصالحين",
            "qudsi" to "القدسية",
            "bukhari" to "صحيح البخاري",
            "muslim" to "صحيح مسلم"
        ).forEach { (id, lbl) ->
            val act = activeHadithTab == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(12), dp(8), dp(12), dp(8))
                styleFocusable(
                    this,
                    if (act) goldColor else Color.parseColor("#1D4E6B"),
                    if (act) Color.parseColor("#D97706") else Color.parseColor("#0E293B"),
                    goldSoftColor, goldColor, 14
                )
                setOnClickListener {
                    activeHadithTab = id
                    hadithPage = 0
                    showHadith()
                }
            }
            topBar.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
        }

        val listHost = FrameLayout(this)
        val searchBox = makeSearchBox("🔍 ابحث في الأحاديث...", hadithQuery) { q ->
            hadithQuery = q
            hadithPage = 0
            hadithCache[activeHadithTab]?.let { renderHadithList(listHost, it) }
        }
        topBar.addView(searchBox, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(topBar)
        root.addView(listHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val cached = hadithCache[activeHadithTab]
        if (!cached.isNullOrEmpty()) {
            renderHadithList(listHost, cached)
            return
        }
        showLoading(listHost, "⏳ جارٍ تحميل كتاب الحديث وحفظه محلياً للسرعة الفائقة...")
        val tabNow = activeHadithTab
        io.execute {
            val loaded = IslamicDataEngine.fetchHadithEdition(this, tabNow)
            handler.post {
                if (isFinishing || currentSection != Section.HADITH || activeHadithTab != tabNow) return@post
                // Keep memory bounded for multi-megabyte collections
                if (hadithCache.size >= 2) hadithCache.clear()
                hadithCache[tabNow] = loaded
                renderHadithList(listHost, loaded)
            }
        }
    }

    private fun renderHadithList(host: FrameLayout, fullList: List<IslamicDataEngine.HadithItem>) {
        host.removeAllViews()
        val normQ = IslamicDataEngine.normalizeAr(hadithQuery)
        val filtered = if (normQ.isBlank()) fullList else fullList.filter {
            IslamicDataEngine.normalizeAr(it.text).contains(normQ) || it.number.toString() == normQ
        }
        if (filtered.isEmpty()) {
            showEmpty(host, "لا توجد أحاديث مطابقة لكلمة البحث.")
            return
        }

        val pageSize = 20
        val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        hadithPage = hadithPage.coerceIn(0, totalPages - 1)
        val slice = filtered.subList(hadithPage * pageSize, minOf(filtered.size, (hadithPage + 1) * pageSize))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val sv = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, 0, 0, dp(12)) }
        var firstCard: View? = null

        slice.forEach { h ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(18), dp(14), dp(18), dp(14))
                styleFocusable(this, 0xCC0D3549.toInt(), 0xEE08212E.toInt(), 0xEE185A7A.toInt(), 0xEE0E3A50.toInt(), 16)
                setOnClickListener { speakText(h.text) }
            }
            card.addView(TextView(this).apply {
                text = "${h.source}  (اضغط OK للاستماع)"
                setTextColor(goldSoftColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(this).apply {
                text = h.text
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(17f))
                setLineSpacing(dp(6).toFloat(), 1.15f)
                setPadding(0, dp(6), 0, if (h.lesson.isNotBlank()) dp(4) else 0)
            })
            if (h.lesson.isNotBlank()) {
                card.addView(TextView(this).apply {
                    text = "💡 ${h.lesson}"
                    setTextColor(Color.parseColor("#B2DFDB"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                })
            }
            list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
            if (firstCard == null) firstCard = card
        }
        sv.addView(list)
        col.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val pager = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, dp(6), 0, 0)
        }
        val firstP = TextView(this).apply {
            text = "⏮ الأولى"
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            styleFocusable(this, Color.parseColor("#1D4E6B"), Color.parseColor("#0E293B"), Color.parseColor("#2A729C"), Color.parseColor("#17435D"), 12)
            setOnClickListener { if (hadithPage != 0) { hadithPage = 0; renderHadithList(host, fullList) } }
        }
        val prevP = TextView(this).apply {
            text = "◀ السابقة"
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(6), dp(14), dp(6))
            styleFocusable(this, Color.parseColor("#1D4E6B"), Color.parseColor("#0E293B"), Color.parseColor("#2A729C"), Color.parseColor("#17435D"), 12)
            setOnClickListener { if (hadithPage > 0) { hadithPage--; renderHadithList(host, fullList) } }
        }
        val infoP = TextView(this).apply {
            text = "صفحة ${hadithPage + 1} من $totalPages  •  ${filtered.size} حديث"
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), 0, dp(16), 0)
        }
        val nextP = TextView(this).apply {
            text = "التالية ▶"
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(6), dp(14), dp(6))
            styleFocusable(this, Color.parseColor("#1D4E6B"), Color.parseColor("#0E293B"), Color.parseColor("#2A729C"), Color.parseColor("#17435D"), 12)
            setOnClickListener { if (hadithPage < totalPages - 1) { hadithPage++; renderHadithList(host, fullList) } }
        }
        pager.addView(firstP, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
        pager.addView(prevP)
        pager.addView(infoP)
        pager.addView(nextP)
        col.addView(pager)

        host.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ttsBtn.setOnClickListener { speakText(slice.firstOrNull()?.text.orEmpty()) }
        if (hadithQuery.isBlank()) firstCard?.post { firstCard?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 5. HISN AL-MUSLIM (8 FULL CATEGORIES + COUNTDOWN COUNTER)
    // ------------------------------------------------------------------
    private fun showAdhkar() {
        currentSection = Section.ADHKAR
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🤲 حصن المسلم وأذكار اليوم والليلة"
        fontBtn.visibility = View.VISIBLE
        ttsBtn.visibility = View.VISIBLE
        updateTtsButtonLabel()
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        IslamicDataEngine.adhkarCategories.forEach { c ->
            val act = activeAdhkarCat == c
            val chip = TextView(this).apply {
                text = c
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(12), dp(7), dp(12), dp(7))
                styleFocusable(
                    this,
                    if (act) goldColor else Color.parseColor("#155E54"),
                    if (act) Color.parseColor("#D97706") else Color.parseColor("#08332D"),
                    goldSoftColor, goldColor, 14
                )
                setOnClickListener { activeAdhkarCat = c; showAdhkar() }
            }
            tabRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
        }
        root.addView(tabRow)

        val sv = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, 0, 0, dp(16)) }
        val shown = IslamicDataEngine.adhkarList.filter { it.category == activeAdhkarCat }
        var first: View? = null

        shown.forEachIndexed { idx, entry ->
            val prefKey = "adhkar_rem_${todayKey}_${entry.category}_$idx"
            var remaining = prefs.getInt(prefKey, entry.target).coerceIn(0, entry.target)
            val complete = remaining == 0

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(18), dp(14), dp(18), dp(14))
                styleFocusable(
                    this,
                    if (complete) Color.parseColor("#14532D") else Color.parseColor("#0D3B2E"),
                    if (complete) Color.parseColor("#052E16") else Color.parseColor("#07221B"),
                    Color.parseColor("#1E7A56"), Color.parseColor("#0D4A33"), 16
                )
            }
            val textCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
            textCol.addView(TextView(this).apply {
                text = entry.text
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(17.5f))
                setLineSpacing(dp(6).toFloat(), 1.15f)
            })
            textCol.addView(TextView(this).apply {
                text = "✨ ${entry.virt}"
                setTextColor(Color.parseColor("#B2DFDB"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setPadding(0, dp(4), 0, 0)
            })
            val countTv = TextView(this).apply {
                text = if (complete) "✓ اكتمل" else "المتبقي\n$remaining"
                setTextColor(if (complete) Color.parseColor("#86EFAC") else goldSoftColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (complete) 16f else 17.5f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                minWidth = dp(96)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = bgGradient(0x44000000, 0x66000000, 12, 0x66FBBF24, 1)
            }
            card.setOnClickListener {
                remaining = if (remaining > 0) remaining - 1 else entry.target
                prefs.edit().putInt(prefKey, remaining).apply()
                val isDone = remaining == 0
                countTv.text = if (isDone) "✓ اكتمل" else "المتبقي\n$remaining"
                countTv.setTextColor(if (isDone) Color.parseColor("#86EFAC") else goldSoftColor)
                countTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isDone) 16f else 17.5f)
                val bgC1 = if (isDone) Color.parseColor("#14532D") else Color.parseColor("#0D3B2E")
                val bgC2 = if (isDone) Color.parseColor("#052E16") else Color.parseColor("#07221B")
                card.background = bgGradient(Color.parseColor("#1E7A56"), Color.parseColor("#0D4A33"), 16, goldColor, 3)
                card.setOnFocusChangeListener { view, hasFocus ->
                    view.background = if (hasFocus) {
                        bgGradient(Color.parseColor("#1E7A56"), Color.parseColor("#0D4A33"), 16, goldColor, 3)
                    } else {
                        bgGradient(bgC1, bgC2, 16, 0x44FBBF24, 1)
                    }
                    view.animate().scaleX(if (hasFocus) 1.03f else 1f).scaleY(if (hasFocus) 1.03f else 1f).setDuration(110).start()
                }
            }
            card.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(12) })
            card.addView(countTv)
            list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) })
            if (first == null) first = card
        }
        sv.addView(list)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ttsBtn.setOnClickListener { speakText(shown.joinToString(". ") { it.text }) }
        first?.post { first?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 6. RUQYAH SHAR'IYYAH (READABLE VERSES + VERIFIED ONLINE AUDIO)
    // ------------------------------------------------------------------
    private fun showRuqyah() {
        currentSection = Section.RUQYAH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🛡️ الرقية الشرعية (مكتوبة وصوتية)"
        fontBtn.visibility = View.VISIBLE
        ttsBtn.visibility = View.VISIBLE
        updateTtsButtonLabel()
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        val audioCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, 0, dp(10), 0) }
        audioCol.addView(TextView(this).apply {
            text = "🎧 التلاوات الصوتية الموثّقة (تعمل بالمشغّل الاحترافي)"
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        })

        val audioSv = ScrollView(this)
        val audioList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        var first: View? = null
        IslamicDataEngine.ruqyahTracks.forEachIndexed { idx, tr ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(11), dp(14), dp(11))
                styleFocusable(this, Color.parseColor("#47340D"), Color.parseColor("#2A1E06"), Color.parseColor("#7A5816"), Color.parseColor("#4A350B"), 14)
                setOnClickListener {
                    IslamicAudioController.playQueue(this@IslamicActivity, IslamicDataEngine.ruqyahTracks, idx)
                }
            }
            card.addView(TextView(this).apply { text = "▶ ${tr.title}"; setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f); typeface = Typeface.DEFAULT_BOLD })
            card.addView(TextView(this).apply { text = tr.subtitle; setTextColor(goldSoftColor); setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f) })
            audioList.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
            if (first == null) first = card
        }
        audioSv.addView(audioList)
        audioCol.addView(audioSv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val textSv = ScrollView(this)
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(18), dp(16), dp(18), dp(20))
            background = bgGradient(0xDD0A2E23.toInt(), 0xEE051A14.toInt(), 18, 0x66FBBF24, 1)
        }
        IslamicDataEngine.ruqyahVerses.forEach { (hdr, verse) ->
            textCol.addView(TextView(this).apply {
                text = hdr
                setTextColor(goldSoftColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(8), 0, dp(4))
            })
            textCol.addView(TextView(this).apply {
                text = verse
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(17f))
                setLineSpacing(dp(7).toFloat(), 1.18f)
                setPadding(0, 0, 0, dp(10))
            })
        }
        textSv.addView(textCol)

        root.addView(audioCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.95f))
        root.addView(textSv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.35f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ttsBtn.setOnClickListener { speakText(IslamicDataEngine.ruqyahVerses.joinToString(". ") { it.second }) }
        first?.post { first?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 7. 99 NAMES OF ALLAH + SMART ELECTRONIC TASBEEH
    // ------------------------------------------------------------------
    private fun showNamesAndTasbeeh() {
        currentSection = Section.NAMES_TASBEEH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "✨ أسماء الله الحسنى الـ ٩٩ والسبحة الذكية"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        var total = prefs.getInt("tasbeeh_total", 0)
        var session = 0
        val dhikrs = listOf("سبحان الله", "الحمد لله", "الله أكبر", "لا إله إلا الله", "أستغفر الله", "اللهم صلِّ على محمد ﷺ")
        var dhikrIdx = 0

        val tasbeehCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = bgGradient(Color.parseColor("#3B1F4D"), Color.parseColor("#1D0E29"), 22, (0x99FBBF24L).toInt(), 2)
        }
        val dhikrTv = TextView(this).apply {
            text = dhikrs[dhikrIdx]
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val countTv = TextView(this).apply {
            text = "$session"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 50f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }
        val totalTv = TextView(this).apply {
            text = "المجموع الكلي المحفوظ: $total"
            setTextColor(Color.parseColor("#E0F2F1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            gravity = Gravity.CENTER
        }
        val tapBtn = TextView(this).apply {
            text = "➕ سبّح (OK)"
            setTextColor(Color.rgb(20, 15, 0))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(13), dp(20), dp(13))
            styleFocusable(this, goldColor, Color.parseColor("#D97706"), goldSoftColor, goldColor, 18)
            setOnClickListener {
                session++; total++
                countTv.text = "$session"
                totalTv.text = "المجموع الكلي المحفوظ: $total"
                prefs.edit().putInt("tasbeeh_total", total).apply()
            }
        }
        val switchBtn = TextView(this).apply {
            text = "🔄 تغيير الذكر"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(9), dp(16), dp(9))
            styleFocusable(this, Color.parseColor("#5C2D75"), Color.parseColor("#3B1C4C"), Color.parseColor("#7E3FA0"), Color.parseColor("#55286E"), 14)
            setOnClickListener {
                dhikrIdx = (dhikrIdx + 1) % dhikrs.size
                dhikrTv.text = dhikrs[dhikrIdx]
                session = 0; countTv.text = "0"
            }
        }
        val resetSessionBtn = TextView(this).apply {
            text = "↺ تصفير الجلسة"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            styleFocusable(this, Color.parseColor("#47265A"), Color.parseColor("#241130"), Color.parseColor("#6B3A88"), Color.parseColor("#3B1C4C"), 12)
            setOnClickListener { session = 0; countTv.text = "0" }
        }
        tasbeehCard.addView(dhikrTv)
        tasbeehCard.addView(countTv)
        tasbeehCard.addView(totalTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) })
        tasbeehCard.addView(tapBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) })
        tasbeehCard.addView(switchBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        tasbeehCard.addView(resetSessionBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val namesCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, 0, dp(12), 0) }
        val gridHost = FrameLayout(this)
        fun renderNames(query: String) {
            gridHost.removeAllViews()
            val q = IslamicDataEngine.normalizeAr(query)
            val list = if (q.isBlank()) IslamicDataEngine.divineNames99 else IslamicDataEngine.divineNames99.filter {
                IslamicDataEngine.normalizeAr(it.name).contains(q) || IslamicDataEngine.normalizeAr(it.meaning).contains(q)
            }
            val sv = ScrollView(this)
            val grid = GridLayout(this).apply { columnCount = 3; layoutDirection = View.LAYOUT_DIRECTION_RTL }
            list.forEach { dn ->
                val c = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    styleFocusable(this, Color.parseColor("#3B2809"), Color.parseColor("#211604"), Color.parseColor("#6B4812"), Color.parseColor("#3F2A08"), 14)
                    setOnClickListener { speakText("${dn.name}. ${dn.meaning}") }
                }
                c.addView(TextView(this).apply { text = "${dn.num}. ${dn.name}"; setTextColor(goldSoftColor); setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER })
                c.addView(TextView(this).apply { text = dn.meaning; setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f); gravity = Gravity.CENTER; maxLines = 2 })
                grid.addView(c, GridLayout.LayoutParams().apply {
                    width = 0; height = dp(82)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(5), dp(5), dp(5), dp(5))
                })
            }
            sv.addView(grid)
            gridHost.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val search = makeSearchBox("🔍 ابحث في أسماء الله الحسنى...") { renderNames(it) }
        namesCol.addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)).apply { bottomMargin = dp(8) })
        namesCol.addView(gridHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        renderNames("")

        root.addView(tasbeehCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.72f))
        root.addView(namesCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.5f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        tapBtn.post { tapBtn.requestFocus() }
    }

    private fun showLoading(host: FrameLayout, msg: String) {
        host.removeAllViews()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        box.addView(ProgressBar(this).apply { isIndeterminate = true }, LinearLayout.LayoutParams(dp(44), dp(44)))
        box.addView(TextView(this).apply {
            text = msg
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f)
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), 0)
        })
        host.addView(box, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun showEmpty(host: FrameLayout, msg: String) {
        host.removeAllViews()
        host.addView(TextView(this).apply {
            text = msg
            setTextColor(goldSoftColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f)
            gravity = Gravity.CENTER
        }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }
}
