package com.wael.tvlauncher.games

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.random.Random

/**
 * Standalone Native Family Games Add-on for Android TV (100% Native Kotlin, ZERO WebView).
 *
 * Includes 4 complete D-Pad friendly games with saved high scores:
 * 1) تحدي الذاكرة (Memory Match)
 * 2) الحساب السريع (Quick Math)
 * 3) سباق الحروف (Arabic Letters Challenge)
 * 4) المسابقة الثقافية والإسلامية (Islamic & General Trivia)
 */
class GamesActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var rootFrame: FrameLayout
    private lateinit var headerTitleTv: TextView
    private lateinit var headerScoreTv: TextView
    private lateinit var backBtn: TextView
    private lateinit var contentHost: FrameLayout

    private enum class Screen { HUB, MEMORY, MATH, LETTERS, TRIVIA }
    private var currentScreen = Screen.HUB

    private val prefs by lazy { getSharedPreferences("wael_games_prefs", Context.MODE_PRIVATE) }

    // Memory match state
    private data class MemoryCard(val symbol: String, val colorHex: Int, var revealed: Boolean = false, var matched: Boolean = false)
    private var memCards: MutableList<MemoryCard> = mutableListOf()
    private var memViews: MutableList<TextView> = mutableListOf()
    private var memFirstIdx = -1
    private var memBusy = false
    private var memMoves = 0
    private var memPairs = 0

    // Math state
    private var mathDiff = 0 // 0=easy, 1=medium, 2=hard
    private var mathScore = 0
    private var mathStreak = 0

    // Letters state
    private var letterScore = 0
    private var letterStreak = 0

    // Trivia state
    private data class TriviaQ(val category: String, val q: String, val options: List<String>, val answerIdx: Int, val note: String)
    private var triviaDeck: List<TriviaQ> = emptyList()
    private var triviaIndex = 0
    private var triviaScore = 0

    private val triviaBank: List<TriviaQ> = listOf(
        TriviaQ("إسلاميات", "ما هي أطول سورة في القرآن الكريم؟", listOf("سورة البقرة", "سورة آل عمران", "سورة النساء", "سورة الأعراف"), 0, "عدد آياتها 286 آية."),
        TriviaQ("إسلاميات", "كم عدد أركان الإسلام؟", listOf("4 أركان", "5 أركان", "6 أركان", "7 أركان"), 1, "الشهادتان، الصلاة، الزكاة، الصوم، والحج."),
        TriviaQ("إسلاميات", "ما هي السورة التي تسمى قلب القرآن؟", listOf("سورة الملك", "سورة الكهف", "سورة يس", "سورة الرحمن"), 2, "سورة يس من السور المكية العظيمة."),
        TriviaQ("إسلاميات", "من هو أول مؤذن في الإسلام؟", listOf("بلال بن رباح", "سلمان الفارسي", "زيد بن حارثة", "أبو ذر الغفاري"), 0, "رضي الله عنه، كان نديّ الصوت."),
        TriviaQ("إسلاميات", "في أي شهر هجري أنزل القرآن الكريم؟", listOf("شعبان", "رجب", "رمضان", "محرم"), 2, "في ليلة القدر من شهر رمضان المبارك."),
        TriviaQ("إسلاميات", "ما هي أول قبلة للمسلمين؟", listOf("الكعبة المشرفة", "المسجد الأقصى", "المسجد النبوي", "مسجد قباء"), 1, "صلى المسلمون نحو الأقصى ثم حُوّلت إلى الكعبة."),
        TriviaQ("إسلاميات", "كم عدد السور في القرآن الكريم؟", listOf("110 سور", "112 سورة", "114 سورة", "120 سورة"), 2, "تبدأ بالفاتحة وتختم بالناس."),
        TriviaQ("إسلاميات", "ما هي السورة التي لا تبدأ بالبسملة؟", listOf("سورة التوبة", "سورة الأنفال", "سورة النمل", "سورة الحشر"), 0, "وتُعوض البسملة مرتين في سورة النمل."),
        TriviaQ("جغرافيا", "ما هي أقدم مدينة مأهولة في العالم؟", listOf("أريحا", "القاهرة", "بغداد", "دبي"), 0, "أريحا في فلسطين من أقدم المدن المأهولة في التاريخ."),
        TriviaQ("جغرافيا", "ما هو أكبر محيط على وجه الأرض؟", listOf("الأطلسي", "الهندي", "الهادئ", "المتجمد الشمالي"), 2, "يغطي أكثر من ثلث مساحة الكرة الأرضية."),
        TriviaQ("جغرافيا", "أين يقع جبل طارق؟", listOf("مضيق بين المغرب وإسبانيا", "شمال مصر", "شرق الأردن", "جنوب لبنان"), 0, "يصل البحر المتوسط بالمحيط الأطلسي."),
        TriviaQ("جغرافيا", "ما هو أطول نهر في العالم العربي؟", listOf("دجلة", "الفرات", "النيل", "الأردن"), 2, "يمتد لأكثر من 6650 كيلومتراً."),
        TriviaQ("جغرافيا", "كم عدد قارات العالم؟", listOf("5 قارات", "6 قارات", "7 قارات", "8 قارات"), 2, "آسيا، إفريقيا، أوروبا، أمريكا الشمالية، الجنوبية، أستراليا، وأنتاركتيكا."),
        TriviaQ("علوم", "ما هو أقرب كوكب إلى الشمس؟", listOf("الزهرة", "عطارد", "المريخ", "الأرض"), 1, "يُكمل دورته حول الشمس في 88 يوماً فقط."),
        TriviaQ("علوم", "ما هو الغاز الذي تتنفسه النباتات لصنع الغذاء؟", listOf("الأكسجين", "النيتروجين", "ثاني أكسيد الكربون", "الهيدروجين"), 2, "عبر عملية البناء الضوئي."),
        TriviaQ("علوم", "كم عدد ألوان قوس قزح؟", listOf("5 ألوان", "6 ألوان", "7 ألوان", "8 ألوان"), 2, "الأحمر، البرتقالي، الأصفر، الأخضر، الأزرق، النيلي، البنفسجي."),
        TriviaQ("علوم", "ما هو أسرع حيوان بري في العالم؟", listOf("الأسد", "الفهد الصياد", "الغزال", "النمر"), 1, "تصل سرعته إلى أكثر من 100 كم/ساعة."),
        TriviaQ("علوم", "ما هو العضو المسؤول عن ضخ الدم في الجسم؟", listOf("الكبد", "الرئة", "القلب", "المعدة"), 2, "ينبض نحو 100 ألف مرة يومياً."),
        TriviaQ("تاريخ ولغة", "كم عدد حروف اللغة العربية؟", listOf("26 حرفاً", "28 حرفاً", "30 حرفاً", "24 حرفاً"), 1, "وتسمى لغة الضاد."),
        TriviaQ("تاريخ ولغة", "من هو العالم المسلم مؤسس علم الجبر؟", listOf("ابن سينا", "الخوارزمي", "ابن الهيثم", "الإدريسي"), 1, "ومن اسمه اشتُقت كلمة الخوارزميات."),
        TriviaQ("تاريخ ولغة", "من بنى بيت الحكمة في بغداد وازدهر في عهده؟", listOf("المأمون العباسي", "صلاح الدين", "طارق بن زياد", "عمر المختار"), 0, "كان منارة علمية عالمية للترجمة والعلوم."),
        TriviaQ("تاريخ ولغة", "ما هو جمع كلمة «عصفور»؟", listOf("عصافير", "عصفورون", "عصافر", "معاصير"), 0, "جمع تكسير."),
        TriviaQ("إسلاميات", "كم عدد أيام شهر ذي الحجة غالباً؟", listOf("28", "29 أو 30", "31", "27"), 1, "الأشهر الهجرية القمرية إما 29 أو 30 يوماً."),
        TriviaQ("إسلاميات", "ما اسم النبي الذي بنى السفينة بأمر الله؟", listOf("إبراهيم عليه السلام", "نوح عليه السلام", "موسى عليه السلام", "يوسف عليه السلام"), 1, "أنجاه الله ومن آمن معه من الطوفان."),
        TriviaQ("علوم", "كم درجة غليان الماء النقي؟", listOf("80 مئوية", "90 مئوية", "100 مئوية", "120 مئوية"), 2, "عند مستوى سطح البحر.")
    )

    private data class LetterChallenge(val prompt: String, val targetLetter: String, val hint: String, val choices: List<String>)
    private val letterPool: List<LetterChallenge> = listOf(
        LetterChallenge("ما الحرف الأول في كلمة «قَلَم»؟", "ق", "أداة للكتابة", listOf("ق", "ك", "ف", "غ")),
        LetterChallenge("ما الحرف الأول في كلمة «ضِيَاء»؟", "ض", "نور وإشراق", listOf("ص", "ض", "ط", "ظ")),
        LetterChallenge("ما الحرف الأول في كلمة «زَيْتُون»؟", "ز", "شجرة مباركة في فلسطين", listOf("ر", "ز", "ذ", "د")),
        LetterChallenge("ما الحرف الأول في كلمة «نَخْلَة»؟", "ن", "تعطي التمر اللذيذ", listOf("ت", "ث", "ن", "ب")),
        LetterChallenge("ما الحرف الأول في كلمة «شَمْس»؟", "ش", "تضيء السماء نهاراً", listOf("س", "ش", "ص", "ث")),
        LetterChallenge("ما الحرف الأول في كلمة «مَسْجِد»؟", "م", "بيت الله للصلاة", listOf("ن", "ل", "م", "هـ")),
        LetterChallenge("ما الحرف الأول في كلمة «كِتَاب»؟", "ك", "نقرأ فيه القصص والعلم", listOf("ل", "ق", "ك", "ط")),
        LetterChallenge("ما الحرف الأول في كلمة «عَسَل»؟", "ع", "يصنعه النحل فيه شفاء", listOf("غ", "ع", "ح", "خ")),
        LetterChallenge("ما الحرف الناقص في «بَـ...ـر» (مياه واسعة)؟", "ح", "تسبح فيه الأسماك", listOf("ح", "خ", "ج", "د")),
        LetterChallenge("ما الحرف الناقص في «فَـ...ـر» (أول صلاة في اليوم)؟", "ج", "وقت شروق الصبح", listOf("ج", "ح", "خ", "ص")),
        LetterChallenge("ما الحرف الناقص في «قَـ...ـر» (ينير الليل)؟", "م", "يدور حول الأرض", listOf("ن", "م", "ل", "س")),
        LetterChallenge("ما الحرف الأول في كلمة «غَزَال»؟", "غ", "حيوان رشيق وسريع", listOf("ع", "غ", "خ", "ف")),
        LetterChallenge("ما الحرف الأول في كلمة «طَائِر»؟", "ط", "يطير في السماء بجناحيه", listOf("ظ", "ض", "ط", "ت")),
        LetterChallenge("ما الحرف الأول في كلمة «هَاتِف»؟", "هـ", "نتواصل به مع العائلة", listOf("هـ", "ح", "خ", "ع")),
        LetterChallenge("ما الحرف الأول في كلمة «ثَعْلَب»؟", "ث", "حيوان معروف بالذكاء", listOf("ت", "ب", "ث", "س")),
        LetterChallenge("ما الحرف الأول في كلمة «ظِلّ»؟", "ظ", "يحمي من حرارة الشمس", listOf("ط", "ض", "ظ", "ذ"))
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        buildShell()
        showHub()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun bgGradient(startHex: Int, endHex: Int, radiusDp: Int = 18, strokeHex: Int = 0, strokeDp: Int = 0): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(startHex, endHex)).apply {
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0 && strokeHex != 0) setStroke(dp(strokeDp), strokeHex)
        }
    }

    private fun applyFocusStyle(
        view: View,
        normalStart: Int,
        normalEnd: Int,
        focusStart: Int,
        focusEnd: Int,
        radiusDp: Int = 18,
        strokeColor: Int = Color.parseColor("#FFD54F")
    ) {
        view.isFocusable = true
        view.isFocusableInTouchMode = false
        view.background = bgGradient(normalStart, normalEnd, radiusDp, Color.argb(45, 255, 255, 255), 1)
        view.setOnFocusChangeListener { v, hasFocus ->
            v.background = if (hasFocus) {
                bgGradient(focusStart, focusEnd, radiusDp, strokeColor, 3)
            } else {
                bgGradient(normalStart, normalEnd, radiusDp, Color.argb(45, 255, 255, 255), 1)
            }
            v.animate().scaleX(if (hasFocus) 1.05f else 1f).scaleY(if (hasFocus) 1.05f else 1f).setDuration(130).start()
        }
    }

    private fun buildShell() {
        rootFrame = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#0D0A22"),
                    Color.parseColor("#1D1446"),
                    Color.parseColor("#0E1D34")
                )
            )
        }

        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(28), dp(22), dp(28), dp(20))
        }

        // Header bar
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58))
        }

        backBtn = TextView(this).apply {
            text = "↩ خروج"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(10), dp(20), dp(10))
            applyFocusStyle(
                this,
                Color.parseColor("#2A2250"), Color.parseColor("#1F1940"),
                Color.parseColor("#6A40C8"), Color.parseColor("#4527A0"),
                radiusDp = 16
            )
            setOnClickListener { handleBackAction() }
        }
        header.addView(backBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))

        headerTitleTv = TextView(this).apply {
            text = "متجر الألعاب العائلية"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(18), 0, dp(18), 0)
        }
        header.addView(headerTitleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        headerScoreTv = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = bgGradient(Color.argb(65, 255, 213, 79), Color.argb(30, 255, 213, 79), 16, Color.argb(120, 255, 213, 79), 1)
        }
        header.addView(headerScoreTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)))

        mainCol.addView(header)

        contentHost = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply { topMargin = dp(18) }
        }
        mainCol.addView(contentHost)

        rootFrame.addView(mainCol, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(rootFrame)
    }

    private fun handleBackAction() {
        handler.removeCallbacksAndMessages(null)
        if (currentScreen == Screen.HUB) {
            finish()
        } else {
            showHub()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        handleBackAction()
    }

    private fun showHub() {
        currentScreen = Screen.HUB
        backBtn.text = "↩ خروج"
        headerTitleTv.text = "🎮 متجر الألعاب العائلية"
        val totalBest = prefs.getInt("best_math", 0) + prefs.getInt("best_letters", 0) + prefs.getInt("best_trivia", 0)
        headerScoreTv.text = "أعلى مجموع: $totalBest"
        headerScoreTv.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val subtitle = TextView(this).apply {
            text = "ألعاب عربية 100% نيتف بدون إنترنت أو إعلانات — تحكّم كامل بالريموت"
            setTextColor(Color.parseColor("#D1C4E9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(22))
        }
        wrap.addView(subtitle)

        val grid = GridLayout(this).apply {
            columnCount = 2
            rowCount = 2
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val tiles = listOf(
            Quad("🧠", "تحدي الذاكرة", "طابق الأزواج بأقل عدد حركات · أفضل نتيجة: ${bestMovesText()}", Pair(Color.parseColor("#1D4E89"), Color.parseColor("#0D2B52"))) { startMemoryGame() },
            Quad("🔢", "الحساب السريع", "جمع وطرح وضرب بـ 3 مستويات · أفضل نتيجة: ${prefs.getInt("best_math", 0)}", Pair(Color.parseColor("#1B6B4F"), Color.parseColor("#0E3D2C"))) { startMathGame() },
            Quad("🔤", "سباق الحروف", "اختر الحرف الصحيح وتحدَّ العائلة · أفضل نتيجة: ${prefs.getInt("best_letters", 0)}", Pair(Color.parseColor("#8A4B08"), Color.parseColor("#4F2A04"))) { startLettersGame() },
            Quad("🏆", "المسابقة الثقافية", "أسئلة إسلامية وعلمية وجغرافية · أفضل نتيجة: ${prefs.getInt("best_trivia", 0)}", Pair(Color.parseColor("#6A287E"), Color.parseColor("#39114A"))) { startTriviaGame() }
        )

        var firstCard: View? = null
        tiles.forEach { t ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(26), dp(26), dp(26), dp(26))
                applyFocusStyle(
                    this,
                    t.colors.first, t.colors.second,
                    brighten(t.colors.first), brighten(t.colors.second),
                    radiusDp = 24
                )
                setOnClickListener { t.action() }
            }
            card.addView(TextView(this).apply {
                text = t.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 48f)
                gravity = Gravity.CENTER
            })
            card.addView(TextView(this).apply {
                text = t.title
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(6))
            })
            card.addView(TextView(this).apply {
                text = t.desc
                setTextColor(Color.parseColor("#E8EAF6"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
            })

            val lp = GridLayout.LayoutParams().apply {
                width = dp(400)
                height = dp(200)
                setMargins(dp(12), dp(12), dp(12), dp(12))
            }
            grid.addView(card, lp)
            if (firstCard == null) firstCard = card
        }

        wrap.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        firstCard?.post { firstCard?.requestFocus() }
    }

    private data class Quad(val icon: String, val title: String, val desc: String, val colors: Pair<Int, Int>, val action: () -> Unit)

    private fun brighten(color: Int): Int {
        val r = (Color.red(color) * 1.3f).toInt().coerceAtMost(255)
        val g = (Color.green(color) * 1.3f).toInt().coerceAtMost(255)
        val b = (Color.blue(color) * 1.3f).toInt().coerceAtMost(255)
        return Color.rgb(r, g, b)
    }

    private fun bestMovesText(): String {
        val v = prefs.getInt("best_mem_moves", 0)
        return if (v <= 0) "—" else "$v حركة"
    }

    // ------------------------------------------------------------------
    // 1. MEMORY MATCH
    // ------------------------------------------------------------------
    private fun startMemoryGame() {
        currentScreen = Screen.MEMORY
        backBtn.text = "↩ الألعاب"
        headerTitleTv.text = "🧠 تحدي الذاكرة"
        memMoves = 0
        memPairs = 0
        memFirstIdx = -1
        memBusy = false
        updateMemoryHud()

        val palette = listOf(
            "🌙" to Color.parseColor("#2E7D32"),
            "⭐" to Color.parseColor("#EF6C00"),
            "🌴" to Color.parseColor("#00838F"),
            "🕌" to Color.parseColor("#6A1B9A"),
            "🕊️" to Color.parseColor("#1565C0"),
            "📚" to Color.parseColor("#AD1457")
        )
        memCards = (palette + palette).shuffled().map { MemoryCard(it.first, it.second) }.toMutableList()
        memViews.clear()

        contentHost.removeAllViews()
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val grid = GridLayout(this).apply {
            columnCount = 4
            rowCount = 3
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        memCards.forEachIndexed { idx, card ->
            val tv = TextView(this).apply {
                text = "؟"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 42f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                isFocusable = true
                setOnFocusChangeListener { v, hasFocus ->
                    val c = memCards[idx]
                    val start = when {
                        c.matched -> c.colorHex
                        c.revealed -> c.colorHex
                        hasFocus -> Color.parseColor("#512DA8")
                        else -> Color.parseColor("#26204A")
                    }
                    val end = when {
                        c.matched -> brighten(c.colorHex)
                        c.revealed -> Color.parseColor("#1D1A35")
                        hasFocus -> Color.parseColor("#311B92")
                        else -> Color.parseColor("#191436")
                    }
                    v.background = bgGradient(
                        start, end, 20,
                        if (hasFocus) Color.parseColor("#FFD54F") else Color.argb(60, 255, 255, 255),
                        if (hasFocus) 4 else 1
                    )
                    v.animate().scaleX(if (hasFocus) 1.07f else 1f).scaleY(if (hasFocus) 1.07f else 1f).setDuration(110).start()
                }
                background = bgGradient(Color.parseColor("#26204A"), Color.parseColor("#191436"), 20, Color.argb(60, 255, 255, 255), 1)
                setOnClickListener { onMemoryCardClicked(idx) }
            }
            val lp = GridLayout.LayoutParams().apply {
                width = dp(170)
                height = dp(128)
                setMargins(dp(10), dp(10), dp(10), dp(10))
            }
            grid.addView(tv, lp)
            memViews.add(tv)
        }
        wrap.addView(grid)

        val restartBtn = TextView(this).apply {
            text = "🔄 جولة جديدة"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(26), dp(12), dp(26), dp(12))
            applyFocusStyle(
                this,
                Color.parseColor("#3949AB"), Color.parseColor("#283593"),
                Color.parseColor("#5C6BC0"), Color.parseColor("#3949AB"), 18
            )
            setOnClickListener { startMemoryGame() }
        }
        wrap.addView(restartBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })

        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        memViews.firstOrNull()?.post { memViews.firstOrNull()?.requestFocus() }
    }

    private fun updateMemoryHud() {
        headerScoreTv.text = "الحركات: $memMoves · الأزواج: $memPairs/6"
    }

    private fun paintMemoryCard(idx: Int) {
        val c = memCards[idx]
        val v = memViews[idx]
        v.text = if (c.revealed || c.matched) c.symbol else "؟"
        val hasFocus = v.hasFocus()
        val start = when {
            c.matched || c.revealed -> c.colorHex
            hasFocus -> Color.parseColor("#512DA8")
            else -> Color.parseColor("#26204A")
        }
        val end = when {
            c.matched -> brighten(c.colorHex)
            c.revealed -> Color.parseColor("#1D1A35")
            hasFocus -> Color.parseColor("#311B92")
            else -> Color.parseColor("#191436")
        }
        v.background = bgGradient(
            start, end, 20,
            if (hasFocus) Color.parseColor("#FFD54F") else if (c.matched) Color.parseColor("#81C784") else Color.argb(60, 255, 255, 255),
            if (hasFocus) 4 else 2
        )
    }

    private fun onMemoryCardClicked(idx: Int) {
        if (memBusy) return
        val c = memCards[idx]
        if (c.revealed || c.matched) return

        c.revealed = true
        paintMemoryCard(idx)

        if (memFirstIdx == -1) {
            memFirstIdx = idx
            return
        }

        val first = memFirstIdx
        memFirstIdx = -1
        memMoves++
        updateMemoryHud()

        if (memCards[first].symbol == c.symbol) {
            memCards[first].matched = true
            c.matched = true
            memPairs++
            paintMemoryCard(first)
            paintMemoryCard(idx)
            updateMemoryHud()
            if (memPairs == 6) {
                val prev = prefs.getInt("best_mem_moves", 0)
                if (prev == 0 || memMoves < prev) prefs.edit().putInt("best_mem_moves", memMoves).apply()
                headerScoreTv.text = "🎉 فوز رائع في $memMoves حركة! (الأفضل: ${prefs.getInt("best_mem_moves", memMoves)})"
            }
        } else {
            memBusy = true
            handler.postDelayed({
                if (currentScreen == Screen.MEMORY) {
                    memCards[first].revealed = false
                    memCards[idx].revealed = false
                    paintMemoryCard(first)
                    paintMemoryCard(idx)
                }
                memBusy = false
            }, 720L)
        }
    }

    // ------------------------------------------------------------------
    // 2. QUICK MATH
    // ------------------------------------------------------------------
    private fun startMathGame() {
        currentScreen = Screen.MATH
        backBtn.text = "↩ الألعاب"
        headerTitleTv.text = "🔢 الحساب السريع"
        mathScore = 0
        mathStreak = 0
        renderMathQuestion()
    }

    private fun renderMathQuestion() {
        headerScoreTv.text = "النقاط: $mathScore · السلسلة: $mathStreak · الأفضل: ${prefs.getInt("best_math", 0)}"
        contentHost.removeAllViews()

        val maxN = when (mathDiff) {
            0 -> 12
            1 -> 30
            else -> 60
        }
        val op = when (mathDiff) {
            0 -> if (Random.nextBoolean()) "+" else "-"
            1 -> listOf("+", "-", "×").random()
            else -> listOf("+", "-", "×").random()
        }
        var a = Random.nextInt(2, maxN + 1)
        var b = Random.nextInt(2, if (op == "×") (if (mathDiff == 2) 12 else 9) else maxN + 1)
        if (op == "-" && b > a) {
            val t = a; a = b; b = t
        }
        val correct = when (op) {
            "+" -> a + b
            "-" -> a - b
            else -> a * b
        }
        val choicesSet = mutableSetOf(correct)
        while (choicesSet.size < 4) {
            val delta = listOf(-10, -5, -4, -3, -2, -1, 1, 2, 3, 4, 5, 10).random()
            val candidate = correct + delta
            if (candidate >= 0) choicesSet.add(candidate)
        }
        val choices = choicesSet.toList().shuffled()

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        // Difficulty selector
        val diffRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val diffs = listOf("سهل", "متوسط", "تحدي")
        diffs.forEachIndexed { idx, label ->
            val active = idx == mathDiff
            val chip = TextView(this).apply {
                text = label
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(22), dp(8), dp(22), dp(8))
                applyFocusStyle(
                    this,
                    if (active) Color.parseColor("#2E7D32") else Color.parseColor("#2A244C"),
                    if (active) Color.parseColor("#1B5E20") else Color.parseColor("#1B1734"),
                    Color.parseColor("#43A047"), Color.parseColor("#2E7D32"), 16
                )
                setOnClickListener {
                    mathDiff = idx
                    renderMathQuestion()
                }
            }
            diffRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(8), 0, dp(8), 0)
            })
        }
        wrap.addView(diffRow)

        val qTv = TextView(this).apply {
            text = "$a  $op  $b  =  ؟"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 58f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(44), dp(28), dp(44), dp(28))
            background = bgGradient(Color.parseColor("#1B4D3E"), Color.parseColor("#0E2D24"), 28, Color.argb(90, 129, 199, 132), 2)
        }
        wrap.addView(qTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(24)
            bottomMargin = dp(22)
        })

        val feedbackTv = TextView(this).apply {
            text = "اختر الإجابة الصحيحة بالريموت"
            setTextColor(Color.parseColor("#B2DFDB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        wrap.addView(feedbackTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(18)
        })

        val grid = GridLayout(this).apply {
            columnCount = 2
            rowCount = 2
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        var locked = false
        var firstBtn: View? = null
        choices.forEach { value ->
            val btn = TextView(this).apply {
                text = value.toString()
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                applyFocusStyle(
                    this,
                    Color.parseColor("#2A3566"), Color.parseColor("#1B2347"),
                    Color.parseColor("#5C6BC0"), Color.parseColor("#3949AB"), 20
                )
                setOnClickListener {
                    if (locked) return@setOnClickListener
                    locked = true
                    if (value == correct) {
                        mathStreak++
                        mathScore += 10 + (mathStreak * 2)
                        if (mathScore > prefs.getInt("best_math", 0)) prefs.edit().putInt("best_math", mathScore).apply()
                        feedbackTv.text = "أحسنت! الإجابة الصحيحة $correct"
                        feedbackTv.setTextColor(Color.parseColor("#A5D6A7"))
                        background = bgGradient(Color.parseColor("#2E7D32"), Color.parseColor("#1B5E20"), 20, Color.parseColor("#A5D6A7"), 3)
                    } else {
                        mathStreak = 0
                        feedbackTv.text = "حاول مجدداً — الإجابة الصحيحة هي $correct"
                        feedbackTv.setTextColor(Color.parseColor("#FFAB91"))
                        background = bgGradient(Color.parseColor("#C62828"), Color.parseColor("#8E0000"), 20, Color.parseColor("#FFAB91"), 3)
                    }
                    handler.postDelayed({ if (currentScreen == Screen.MATH) renderMathQuestion() }, 900L)
                }
            }
            grid.addView(btn, GridLayout.LayoutParams().apply {
                width = dp(240)
                height = dp(86)
                setMargins(dp(10), dp(10), dp(10), dp(10))
            })
            if (firstBtn == null) firstBtn = btn
        }
        wrap.addView(grid)
        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        firstBtn?.post { firstBtn?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 3. ARABIC LETTERS CHALLENGE
    // ------------------------------------------------------------------
    private fun startLettersGame() {
        currentScreen = Screen.LETTERS
        backBtn.text = "↩ الألعاب"
        headerTitleTv.text = "🔤 سباق الحروف"
        letterScore = 0
        letterStreak = 0
        renderLetterQuestion()
    }

    private fun renderLetterQuestion() {
        headerScoreTv.text = "النقاط: $letterScore · السلسلة: $letterStreak · الأفضل: ${prefs.getInt("best_letters", 0)}"
        contentHost.removeAllViews()
        val item = letterPool.random()
        val choices = item.choices.shuffled()

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(44), dp(26), dp(44), dp(26))
            background = bgGradient(Color.parseColor("#6D3A08"), Color.parseColor("#3E2105"), 26, Color.argb(120, 255, 213, 79), 2)
        }
        card.addView(TextView(this).apply {
            text = item.prompt
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        card.addView(TextView(this).apply {
            text = "تلميح: ${item.hint}"
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })
        wrap.addView(card, LinearLayout.LayoutParams(dp(760), ViewGroup.LayoutParams.WRAP_CONTENT))

        val feedbackTv = TextView(this).apply {
            text = "اختر الحرف الصحيح"
            setTextColor(Color.parseColor("#FFE0B2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        wrap.addView(feedbackTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(20)
            bottomMargin = dp(18)
        })

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        var locked = false
        var firstBtn: View? = null
        choices.forEach { ch ->
            val btn = TextView(this).apply {
                text = ch
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                applyFocusStyle(
                    this,
                    Color.parseColor("#2A2454"), Color.parseColor("#1B1738"),
                    Color.parseColor("#FF8F00"), Color.parseColor("#E65100"), 24
                )
                setOnClickListener {
                    if (locked) return@setOnClickListener
                    locked = true
                    if (ch == item.targetLetter) {
                        letterStreak++
                        letterScore += 10 + (letterStreak * 2)
                        if (letterScore > prefs.getInt("best_letters", 0)) prefs.edit().putInt("best_letters", letterScore).apply()
                        feedbackTv.text = "ممتاز! الحرف الصحيح هو «${item.targetLetter}»"
                        feedbackTv.setTextColor(Color.parseColor("#A5D6A7"))
                        background = bgGradient(Color.parseColor("#2E7D32"), Color.parseColor("#1B5E20"), 24, Color.parseColor("#A5D6A7"), 3)
                    } else {
                        letterStreak = 0
                        feedbackTv.text = "الإجابة الصحيحة هي «${item.targetLetter}»"
                        feedbackTv.setTextColor(Color.parseColor("#FFAB91"))
                        background = bgGradient(Color.parseColor("#C62828"), Color.parseColor("#8E0000"), 24, Color.parseColor("#FFAB91"), 3)
                    }
                    handler.postDelayed({ if (currentScreen == Screen.LETTERS) renderLetterQuestion() }, 950L)
                }
            }
            row.addView(btn, LinearLayout.LayoutParams(dp(156), dp(126)).apply {
                setMargins(dp(12), dp(8), dp(12), dp(8))
            })
            if (firstBtn == null) firstBtn = btn
        }
        wrap.addView(row)
        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        firstBtn?.post { firstBtn?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 4. FAMILY TRIVIA
    // ------------------------------------------------------------------
    private fun startTriviaGame() {
        currentScreen = Screen.TRIVIA
        backBtn.text = "↩ الألعاب"
        headerTitleTv.text = "🏆 المسابقة الثقافية والإسلامية"
        triviaDeck = triviaBank.shuffled().take(12)
        triviaIndex = 0
        triviaScore = 0
        renderTriviaQuestion()
    }

    private fun renderTriviaQuestion() {
        contentHost.removeAllViews()
        if (triviaIndex >= triviaDeck.size) {
            if (triviaScore > prefs.getInt("best_trivia", 0)) prefs.edit().putInt("best_trivia", triviaScore).apply()
            headerScoreTv.text = "النتيجة النهائية: $triviaScore"
            val done = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            done.addView(TextView(this).apply {
                text = "🎉 انتهت الجولة!"
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 40f)
                typeface = Typeface.DEFAULT_BOLD
            })
            done.addView(TextView(this).apply {
                text = "حققت $triviaScore نقطة من أصل ${triviaDeck.size * 10} — أعلى نتيجة: ${prefs.getInt("best_trivia", 0)}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                setPadding(0, dp(16), 0, dp(26))
            })
            val replay = TextView(this).apply {
                text = "🔄 العب جولة جديدة"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(36), dp(14), dp(36), dp(14))
                applyFocusStyle(
                    this,
                    Color.parseColor("#6A1B9A"), Color.parseColor("#4A148C"),
                    Color.parseColor("#8E24AA"), Color.parseColor("#6A1B9A"), 20
                )
                setOnClickListener { startTriviaGame() }
            }
            done.addView(replay)
            contentHost.addView(done, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            replay.post { replay.requestFocus() }
            return
        }

        val item = triviaDeck[triviaIndex]
        headerScoreTv.text = "سؤال ${triviaIndex + 1}/${triviaDeck.size} · النقاط: $triviaScore"

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(10), dp(20), dp(10))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(36), dp(24), dp(36), dp(24))
            background = bgGradient(Color.parseColor("#4A1F66"), Color.parseColor("#2A0E3D"), 26, Color.argb(110, 206, 147, 216), 2)
        }
        card.addView(TextView(this).apply {
            text = "التصنيف: ${item.category}"
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
        })
        card.addView(TextView(this).apply {
            text = item.q
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 27f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })
        wrap.addView(card, LinearLayout.LayoutParams(dp(820), ViewGroup.LayoutParams.WRAP_CONTENT))

        val noteTv = TextView(this).apply {
            text = "اختر الإجابة الصحيحة"
            setTextColor(Color.parseColor("#E1BEE7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        wrap.addView(noteTv, LinearLayout.LayoutParams(dp(800), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(16)
            bottomMargin = dp(16)
        })

        val grid = GridLayout(this).apply {
            columnCount = 2
            rowCount = 2
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        var locked = false
        var firstBtn: View? = null
        item.options.forEachIndexed { idx, opt ->
            val btn = TextView(this).apply {
                text = opt
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(14), dp(20), dp(14))
                applyFocusStyle(
                    this,
                    Color.parseColor("#2A2454"), Color.parseColor("#1A1638"),
                    Color.parseColor("#7B1FA2"), Color.parseColor("#4A148C"), 18
                )
                setOnClickListener {
                    if (locked) return@setOnClickListener
                    locked = true
                    if (idx == item.answerIdx) {
                        triviaScore += 10
                        noteTv.text = "✔ إجابة صحيحة! ${item.note}"
                        noteTv.setTextColor(Color.parseColor("#A5D6A7"))
                        background = bgGradient(Color.parseColor("#2E7D32"), Color.parseColor("#1B5E20"), 18, Color.parseColor("#A5D6A7"), 3)
                    } else {
                        noteTv.text = "✖ الصواب: ${item.options[item.answerIdx]} — ${item.note}"
                        noteTv.setTextColor(Color.parseColor("#FFAB91"))
                        background = bgGradient(Color.parseColor("#C62828"), Color.parseColor("#8E0000"), 18, Color.parseColor("#FFAB91"), 3)
                    }
                    handler.postDelayed({
                        if (currentScreen == Screen.TRIVIA) {
                            triviaIndex++
                            renderTriviaQuestion()
                        }
                    }, 1500L)
                }
            }
            grid.addView(btn, GridLayout.LayoutParams().apply {
                width = dp(390)
                height = dp(82)
                setMargins(dp(10), dp(8), dp(10), dp(8))
            })
            if (firstBtn == null) firstBtn = btn
        }
        wrap.addView(grid)
        scroll.addView(wrap)
        contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        firstBtn?.post { firstBtn?.requestFocus() }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_BACK) {
            handleBackAction()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
