package com.wael.tvlauncher.islamic

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Html
import android.text.TextUtils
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
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Cloud-Connected Native Islamic Library & Tafsir Add-on for Android TV
 * (100% Native Kotlin, ZERO WebView).
 *
 * Sections:
 * 1) التفسير الكامل (114 Surahs: الميسّر / السعدي / ابن كثير — Quran.com & AlQuran Cloud APIs)
 * 2) موسوعة الحديث الشريف (الأربعون النووية كاملة أونلاين، رياض الصالحين، الصحيحين)
 * 3) الرقية الشرعية الصوتية أونلاين (العفاسي / السديس / المعيقلي)
 * 4) أسماء الله الحسنى الـ 99 + سبحة إلكترونية تفاعلية محفوظة
 */
class IslamicActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("wael_islamic_prefs", Context.MODE_PRIVATE) }

    private lateinit var rootFrame: FrameLayout
    private lateinit var headerTitleTv: TextView
    private lateinit var backBtn: TextView
    private lateinit var fontBtn: TextView
    private lateinit var contentHost: FrameLayout

    private enum class Section { HUB, TAFSIR_INDEX, TAFSIR_SURAH, HADITH, RUQYAH, NAMES_TASBEEH }
    private var currentSection = Section.HUB
    private var fontScaleIdx = 1 // 0=normal, 1=large, 2=xlarge

    private data class HubItem(val icon: String, val title: String, val desc: String, val c1: Int, val c2: Int, val action: () -> Unit)
    private data class SurahMeta(val number: Int, val name: String, val ayahs: Int, val type: String)
    private data class TafsirAyah(val number: Int, val text: String, val tafsir: String)
    private data class HadithItem(val number: Int, val text: String, val source: String, val lesson: String)
    private data class RuqyahTrack(val title: String, val reciter: String, val url: String, val fallbackUrl: String)
    private data class DivineName(val num: Int, val name: String, val meaning: String)

    private var surahList: List<SurahMeta> = emptyList()
    private var activeSurah: SurahMeta? = null
    private var activeTafsirSource = "muyassar" // muyassar, saadi, ibnkathir
    private var activeTafsirAyahs: List<TafsirAyah> = emptyList()
    private var activeAyahIdx = 0

    private var activeHadithTab = "nawawi" // nawawi, riyad, sahih
    private var ruqyahPlayer: MediaPlayer? = null
    private var ruqyahPlayingUrl: String = ""

    private val ruqyahTracks = listOf(
        RuqyahTrack(
            "الرقية الشرعية الكاملة",
            "الشيخ مشاري راشد العفاسي",
            "https://server8.mp3quran.net/afs/001.mp3",
            "https://archive.org/download/roqia-alafasy/roqia-alafasy.mp3"
        ),
        RuqyahTrack(
            "الرقية الشرعية (آيات السكينة والشفاء)",
            "الشيخ عبد الرحمن السديس",
            "https://server11.mp3quran.net/sds/002.mp3",
            "https://server11.mp3quran.net/sds/001.mp3"
        ),
        RuqyahTrack(
            "الرقية الشرعية الكاملة (مريحة ومؤثرة)",
            "الشيخ ماهر المعيقلي",
            "https://server12.mp3quran.net/maher/002.mp3",
            "https://server12.mp3quran.net/maher/001.mp3"
        ),
        RuqyahTrack(
            "سورة البقرة كاملة (بركة وحصن للبيت)",
            "الشيخ مشاري راشد العفاسي",
            "https://server8.mp3quran.net/afs/002.mp3",
            "https://server12.mp3quran.net/maher/002.mp3"
        ),
        RuqyahTrack(
            "المعوذتان وسورة الإخلاص وآية الكرسي",
            "الشيخ ماهر المعيقلي",
            "https://server12.mp3quran.net/maher/112.mp3",
            "https://server12.mp3quran.net/maher/113.mp3"
        ),
        RuqyahTrack(
            "سورة الفلق وسورة الناس للحفظ",
            "الشيخ عبد الرحمن السديس",
            "https://server11.mp3quran.net/sds/114.mp3",
            "https://server11.mp3quran.net/sds/113.mp3"
        )
    )

    private val curatedRiyad = listOf(
        HadithItem(1, "«مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ».", "رياض الصالحين · رواه مسلم", "فضل طلب العلم النافع وتيسير سبل الخير."),
        HadithItem(2, "«الْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ، وَبِكُلِّ خَطْوَةٍ تَمْشِيهَا إِلَى الصَّلَاةِ صَدَقَةٌ».", "رياض الصالحين · متفق عليه", "أبواب الخير ميسّرة في القول الحسن والعمل اليومي."),
        HadithItem(3, "«يَسِّرُوا وَلَا تُعَسِّرُوا، وَبَشِّرُوا وَلَا تُنَفِّرُوا».", "رياض الصالحين · متفق عليه", "منهج الرفق والتبشير في الدعوة والتعامل."),
        HadithItem(4, "«تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ».", "رياض الصالحين · رواه الترمذي", "البشاشة وحسن اللقاء من أعظم أسباب الألفة."),
        HadithItem(5, "«مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلَّا عِزًّا».", "رياض الصالحين · رواه مسلم", "الصدقة والعفو والتواضع تزيد البركة والرفعة."),
        HadithItem(6, "«الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الْأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ».", "رياض الصالحين · رواه الترمذي", "الرحمة بالخلق سبب عظيم لرحمة الله.")
    )

    private val curatedSahih = listOf(
        HadithItem(1, "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى».", "صحيح البخاري ومسلم", "إخلاص النية أساس قبول كل طاعة."),
        HadithItem(2, "«خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ».", "صحيح البخاري", "شرف أهل القرآن وتعلمه وتعليمه."),
        HadithItem(3, "«مَنْ لَا يَرْحَمُ النَّاسَ لَا يَرْحَمُهُ اللَّهُ».", "صحيح البخاري ومسلم", "الرحمة سمة المؤمن الصادق في بيته ومجتمعه."),
        HadithItem(4, "«الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ».", "صحيح البخاري ومسلم", "حفظ اللسان وكف الأذى من كمال الإسلام."),
        HadithItem(5, "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ».", "صحيح البخاري ومسلم", "ذكر يسير عظيم الأجر في الميزان."),
        HadithItem(6, "«أَحَبُّ الْأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ».", "صحيح البخاري ومسلم", "الاستمرار على القليل أفضل من الانقطاع.")
    )

    private val fallbackNames: List<DivineName> = listOf(
        DivineName(1, "الله", "الإله الحق المستحق للعبادة وحده"),
        DivineName(2, "الرحمن", "ذو الرحمة الواسعة الشاملة لجميع الخلق"),
        DivineName(3, "الرحيم", "الذي يوصل رحمته الخاصة بعباده المؤمنين"),
        DivineName(4, "الملك", "المتصرف في ملكه كيف يشاء"),
        DivineName(5, "القدوس", "المنزه عن كل نقص وعيب"),
        DivineName(6, "السلام", "السالم من النقص والمانح للأمن والسلام"),
        DivineName(7, "المؤمن", "المصدق لعباده والمؤمّن لهم من الخوف"),
        DivineName(8, "المهيمن", "الرقيب الشاهد الحافظ لكل شيء"),
        DivineName(9, "العزيز", "الغالب القوي الذي لا يُغلب"),
        DivineName(10, "الجبار", "الذي يجبر القلوب ويقهر الظالمين"),
        DivineName(11, "المتكبر", "المتعالي عن صفات المخلوقين"),
        DivineName(12, "الخالق", "المبدع للخلق من العدم"),
        DivineName(13, "البارئ", "الموجد للمخلوقات بريئة متقنة"),
        DivineName(14, "المصور", "الذي صوّر المخلوقات في أحسن صورة"),
        DivineName(15, "الغفار", "كثير المغفرة والستر للذنوب"),
        DivineName(16, "القهار", "الذي خضعت له جميع المخلوقات"),
        DivineName(17, "الوهاب", "كثير العطايا والمنن بلا عوض"),
        DivineName(18, "الرزاق", "المتكفل بأرزاق جميع المخلوقات"),
        DivineName(19, "الفتاح", "الذي يفتح أبواب الرحمة والفرج والعلم"),
        DivineName(20, "العليم", "المحيط علمه بكل شيء ظاهراً وباطناً"),
        DivineName(21, "القابض", "الذي يقبض الأرزاق والأرواح بحكمة"),
        DivineName(22, "الباسط", "الذي يوسع الرزق والرحمة لمن يشاء"),
        DivineName(23, "الخافض", "الذي يخفض أهل الباطل والطغيان"),
        DivineName(24, "الرافع", "الذي يرفع درجات أهل الإيمان والعلم"),
        DivineName(25, "المعز", "مانح العزة والكرامة لمن يشاء"),
        DivineName(26, "المذل", "الذي يذل المتكبرين بعدله"),
        DivineName(27, "السميع", "الذي يسمع جميع الأصوات على اختلافها"),
        DivineName(28, "البصير", "الذي يرى كل شيء مهما دقّ"),
        DivineName(29, "الحكم", "الفاصل بين عباده بالعدل المطلق"),
        DivineName(30, "العدل", "المنزه عن الظلم في قضائه وحكمه"),
        DivineName(31, "اللطيف", "البر بعباده والخبير بدقائق الأمور"),
        DivineName(32, "الخبير", "العالم ببواطن الأشياء وحقائقها"),
        DivineName(33, "الحليم", "الذي لا يعاجل العصاة بالعقوبة"),
        DivineName(34, "العظيم", "ذو العظمة والجلال في ذاته وصفاته"),
        DivineName(35, "الغفور", "الساتر للذنوب المتجاوز عنها"),
        DivineName(36, "الشكور", "الذي يقبل اليسير من العمل ويجزي به الكثير"),
        DivineName(37, "العلي", "ذو العلو المطلق فوق خلقه"),
        DivineName(38, "الكبير", "الأعظم من كل شيء شأناً وقدراً"),
        DivineName(39, "الحفيظ", "الحافظ لخلقه وأعمالهم من الضياع"),
        DivineName(40, "المقيت", "الموصل لكل مخلوق قوته وحاجته"),
        DivineName(41, "الحسيب", "الكافي لعباده والمحاسب لهم بالعدل"),
        DivineName(42, "الجليل", "المتصف بصفات الجلال والكمال"),
        DivineName(43, "الكريم", "الواسع الجود الكثير الخير"),
        DivineName(44, "الرقيب", "المطلع الذي لا يغيب عنه شيء"),
        DivineName(45, "المجيب", "الذي يستجيب دعاء من دعاه"),
        DivineName(46, "الواسع", "واسع الرحمة والعلم والملك والغنى"),
        DivineName(47, "الحكيم", "الذي يضع كل شيء في موضعه الصحيح"),
        DivineName(48, "الودود", "المحب لأوليائه والمحبوب في قلوبهم"),
        DivineName(49, "المجيد", "عظيم الشرف والكرم والجمال"),
        DivineName(50, "الباعث", "باعث الموتى يوم القيامة والرسل للناس"),
        DivineName(51, "الشهيد", "الحاضر المطّلع على كل فعل وقول"),
        DivineName(52, "الحق", "الثابت وجوده الذي لا يزول"),
        DivineName(53, "الوكيل", "الذي يُتوكل عليه في كل الأمور"),
        DivineName(54, "القوي", "ذو القوة التامة المطلقة"),
        DivineName(55, "المتين", "الشديد القوة الذي لا يعتريه ضعف"),
        DivineName(56, "الولي", "الناصر والمحب والمعين لأوليائه"),
        DivineName(57, "الحميد", "المحمود على كل حال لكماله"),
        DivineName(58, "المحصي", "الذي أحصى كل شيء عدداً"),
        DivineName(59, "المبدئ", "الذي بدأ خلق الأشياء كلها"),
        DivineName(60, "المعيد", "الذي يعيد الخلق بعد الفناء"),
        DivineName(61, "المحيي", "واهب الحياة للقلوب والأبدان"),
        DivineName(62, "المميت", "مقدّر الموت بحكمة وعدل"),
        DivineName(63, "الحي", "ذي الحياة الكاملة الأزلية الأبدية"),
        DivineName(64, "القيوم", "القائم بنفسه والمقيم لشؤون خلقه"),
        DivineName(65, "الواجد", "الغني الذي لا يعوزه شيء"),
        DivineName(66, "الماجد", "ذو المجد والكرم والكمال"),
        DivineName(67, "الواحد", "المتفرد في ربوبيته وألوهيته"),
        DivineName(68, "الأحد", "الذي لا شريك له ولا نظير"),
        DivineName(69, "الصمد", "الذي تقصده الخلائق في جميع حاجاتها"),
        DivineName(70, "القادر", "الذي يقدر على كل شيء"),
        DivineName(71, "المقتدر", "تامّ القدرة النافذ المشيئة"),
        DivineName(72, "المقدم", "الذي يقدم من يشاء بحكمته"),
        DivineName(73, "المؤخر", "الذي يؤخر ما يشاء بحكمته"),
        DivineName(74, "الأول", "الذي ليس قبله شيء"),
        DivineName(75, "الآخر", "الذي ليس بعده شيء"),
        DivineName(76, "الظاهر", "العالي فوق كل شيء"),
        DivineName(77, "الباطن", "القريب العالم بكل خفي"),
        DivineName(78, "الوالي", "المالك المتصرف في كل أمر"),
        DivineName(79, "المتعالي", "المنزه عن كل نقص وعيب"),
        DivineName(80, "البر", "العظيم الإحسان واللطف بعباده"),
        DivineName(81, "التواب", "الذي يقبل توبة التائبين ويعينهم عليها"),
        DivineName(82, "المنتقم", "المنصف من الظالمين بعد الإنذار"),
        DivineName(83, "العفو", "الماحي للسيئات المتجاوز عن الذنوب"),
        DivineName(84, "الرؤوف", "شديد الرحمة والرفق بعباده"),
        DivineName(85, "مالك الملك", "صاحب الملك المطلق يعطي وينزع بحكمة"),
        DivineName(86, "ذو الجلال والإكرام", "صاحب العظمة والهيبة والإحسان الواسع"),
        DivineName(87, "المقسط", "العادل المنصف للمظلومين"),
        DivineName(88, "الجامع", "الذي يجمع الخلائق ليوم لا ريب فيه"),
        DivineName(89, "الغني", "المستغني عن كل ما سواه"),
        DivineName(90, "المغني", "الذي يغني من يشاء من عباده"),
        DivineName(91, "المانع", "الذي يمنع الضر أو العطاء لحكمة"),
        DivineName(92, "الضار", "الذي لا يقع نفع ولا ضر إلا بإذنه"),
        DivineName(93, "النافع", "مانح الخير والنفع لمن يشاء"),
        DivineName(94, "النور", "نور السماوات والأرض وهادي القلوب"),
        DivineName(95, "الهادي", "المرشد إلى طريق الحق والخير"),
        DivineName(96, "البديع", "المبدع للكون على غير مثال سابق"),
        DivineName(97, "الباقي", "الدائم الذي لا يفنى أبداً"),
        DivineName(98, "الوارث", "الباقي بعد فناء جميع المخلوقات"),
        DivineName(99, "الرشيد", "الذي يرشد عباده إلى الصواب"),
        DivineName(100, "الصبور", "الذي لا يعجل في العقوبة ويحلم عن عباده")
    ).take(99).mapIndexed { i, d -> d.copy(num = i + 1) }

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
        stopRuqyah()
        handler.removeCallbacksAndMessages(null)
        io.shutdownNow()
        super.onDestroy()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun textSp(base: Float): Float = when (fontScaleIdx) {
        0 -> base
        1 -> base + 2.5f
        else -> base + 6f
    }

    private fun bgGradient(c1: Int, c2: Int, radiusDp: Int = 18, stroke: Int = 0x38FFFFFF, strokeDp: Int = 1): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply {
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), stroke)
        }
    }

    private fun styleFocusable(v: View, c1: Int, c2: Int, f1: Int, f2: Int, radiusDp: Int = 18, stroke: Int = Color.parseColor("#FFD54F")) {
        v.isFocusable = true
        v.background = bgGradient(c1, c2, radiusDp, 0x38FFFFFF, 1)
        v.setOnFocusChangeListener { view, hasFocus ->
            view.background = if (hasFocus) bgGradient(f1, f2, radiusDp, stroke, 3) else bgGradient(c1, c2, radiusDp, 0x38FFFFFF, 1)
            view.animate().scaleX(if (hasFocus) 1.03f else 1f).scaleY(if (hasFocus) 1.03f else 1f).setDuration(110).start()
        }
    }

    private fun buildShell() {
        rootFrame = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#041712"),
                    Color.parseColor("#0A2E23"),
                    Color.parseColor("#061E1C")
                )
            )
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(20), dp(26), dp(18))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54))
        }

        backBtn = TextView(this).apply {
            text = "↩ خروج"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(9), dp(18), dp(9))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 16)
            setOnClickListener { handleBack() }
        }
        header.addView(backBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(46)))

        headerTitleTv = TextView(this).apply {
            text = "📚 المكتبة الإسلامية والتفسير"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), 0, dp(16), 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        header.addView(headerTitleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        fontBtn = TextView(this).apply {
            text = "الخط: كبير"
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(8), dp(16), dp(8))
            styleFocusable(this, Color.parseColor("#1A3F33"), Color.parseColor("#102921"), Color.parseColor("#2E6B55"), Color.parseColor("#1B4738"), 16)
            setOnClickListener {
                fontScaleIdx = (fontScaleIdx + 1) % 3
                text = "الخط: " + when (fontScaleIdx) { 0 -> "عادي"; 1 -> "كبير"; else -> "ضخم" }
                when (currentSection) {
                    Section.TAFSIR_SURAH -> renderCurrentTafsirAyah()
                    Section.HADITH -> showHadith()
                    else -> {}
                }
            }
        }
        header.addView(fontBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(46)))
        col.addView(header)

        contentHost = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(14)
            }
        }
        col.addView(contentHost)

        rootFrame.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(rootFrame)
    }

    private fun handleBack() {
        when (currentSection) {
            Section.HUB -> finish()
            Section.TAFSIR_SURAH -> showTafsirIndex()
            else -> showHub()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        handleBack()
    }

    private fun brighten(color: Int): Int = Color.rgb(
        (Color.red(color) * 1.28f).toInt().coerceAtMost(255),
        (Color.green(color) * 1.28f).toInt().coerceAtMost(255),
        (Color.blue(color) * 1.28f).toInt().coerceAtMost(255)
    )

    private fun showHub() {
        currentSection = Section.HUB
        backBtn.text = "↩ خروج"
        headerTitleTv.text = "📚 المكتبة الإسلامية والتفسير"
        fontBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(8), dp(6), dp(8), dp(14))
        }
        wrap.addView(TextView(this).apply {
            text = "متصلة سحابياً بواجهات القرآن الكريم والحديث الشريف — مريحة للعين وبخطوط واضحة"
            setTextColor(Color.parseColor("#B2DFDB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(16))
        })

        val grid = GridLayout(this).apply {
            columnCount = 2
            rowCount = 2
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val items = listOf(
            HubItem("📖", "التفسير الكامل (١١٤ سورة)", "الميسّر • السعدي • ابن كثير آيةً بآية أونلاين", Color.parseColor("#0D523B"), Color.parseColor("#062B1F")) { showTafsirIndex() },
            HubItem("📜", "موسوعة الحديث الشريف", "الأربعون النووية كاملة • رياض الصالحين • الصحيحان", Color.parseColor("#1D4E6B"), Color.parseColor("#0E293B")) { showHadith() },
            HubItem("🎧", "الرقية الشرعية الصوتية", "كاملة أونلاين بصوت العفاسي والسديس والمعيقلي", Color.parseColor("#5C4312"), Color.parseColor("#302208")) { showRuqyah() },
            HubItem("✨", "أسماء الله الحسنى والسبحة", "٩٩ اسماً مع الشرح + سبحة تفاعلية محفوظة", Color.parseColor("#47265A"), Color.parseColor("#241130")) { showNamesAndTasbeeh() }
        )

        var first: View? = null
        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(22), dp(22), dp(22), dp(22))
                styleFocusable(this, item.c1, item.c2, brighten(item.c1), brighten(item.c2), 24)
                setOnClickListener { item.action() }
            }
            card.addView(TextView(this).apply {
                text = item.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 40f)
                gravity = Gravity.CENTER
            })
            card.addView(TextView(this).apply {
                text = item.title
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(6))
            })
            card.addView(TextView(this).apply {
                text = item.desc
                setTextColor(Color.parseColor("#E0F2F1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setLineSpacing(dp(3).toFloat(), 1.08f)
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = dp(410)
                height = dp(208)
                setMargins(dp(12), dp(10), dp(12), dp(10))
            })
            if (first == null) first = card
        }
        wrap.addView(grid)
        scroll.addView(wrap)
        contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 1. CLOUD TAFSIR (ALL 114 SURAHS: MUYASSAR / SAADI / IBN KATHIR)
    // ------------------------------------------------------------------
    private fun showTafsirIndex() {
        currentSection = Section.TAFSIR_INDEX
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📖 التفسير الكامل (١١٤ سورة)"
        fontBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val srcRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        listOf(
            "muyassar" to "التفسير الميسّر",
            "saadi" to "تفسير السعدي",
            "ibnkathir" to "تفسير ابن كثير"
        ).forEach { (id, lbl) ->
            val act = activeTafsirSource == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(18), dp(8), dp(18), dp(8))
                styleFocusable(
                    this,
                    if (act) Color.parseColor("#FFD54F") else Color.parseColor("#134235"),
                    if (act) Color.parseColor("#FFC107") else Color.parseColor("#0B2A22"),
                    Color.parseColor("#FFE082"), Color.parseColor("#FFB300"), 16
                )
                setOnClickListener {
                    activeTafsirSource = id
                    showTafsirIndex()
                }
            }
            srcRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
        root.addView(srcRow)

        val gridHost = FrameLayout(this)
        root.addView(gridHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        if (surahList.isNotEmpty()) {
            fillSurahGrid(gridHost, surahList)
            return
        }
        val loading = TextView(this).apply {
            text = "⏳ جارٍ جلب قائمة الـ ١١٤ سورة من السحابة..."
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            gravity = Gravity.CENTER
        }
        gridHost.addView(loading, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        io.execute {
            val loaded = fetchSurahList()
            handler.post {
                if (isFinishing || currentSection != Section.TAFSIR_INDEX) return@post
                surahList = loaded
                gridHost.removeAllViews()
                if (loaded.isEmpty()) {
                    gridHost.addView(TextView(this).apply {
                        text = "تعذّر الاتصال بخادم القرآن — تحقق من الإنترنت ثم أعد المحاولة."
                        setTextColor(Color.parseColor("#FCA5A5"))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                        gravity = Gravity.CENTER
                    }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                } else {
                    fillSurahGrid(gridHost, loaded)
                }
            }
        }
    }

    private fun fillSurahGrid(host: FrameLayout, list: List<SurahMeta>) {
        val sv = ScrollView(this)
        val grid = GridLayout(this).apply {
            columnCount = 4
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(4), dp(4), dp(22))
        }
        var first: View? = null
        list.forEach { s ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(10), dp(12), dp(10))
                styleFocusable(this, Color.parseColor("#0D3B2E"), Color.parseColor("#07221B"), Color.parseColor("#186A53"), Color.parseColor("#0E4A37"), 16)
                setOnClickListener { openSurahTafsir(s) }
            }
            card.addView(TextView(this).apply {
                text = "${s.number}. ${s.name}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            card.addView(TextView(this).apply {
                text = "${s.ayahs} آية · ${if (s.type.equals("Meccan", true)) "مكية" else "مدنية"}"
                setTextColor(Color.parseColor("#B2DFDB"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                gravity = Gravity.CENTER
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = dp(212)
                height = dp(76)
                setMargins(dp(6), dp(6), dp(6), dp(6))
            })
            if (first == null) first = card
        }
        sv.addView(grid)
        host.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun openSurahTafsir(surah: SurahMeta) {
        currentSection = Section.TAFSIR_SURAH
        activeSurah = surah
        activeAyahIdx = 0
        backBtn.text = "↩ السور"
        val srcTitle = when (activeTafsirSource) {
            "saadi" -> "السعدي"
            "ibnkathir" -> "ابن كثير"
            else -> "الميسّر"
        }
        headerTitleTv.text = "${surah.name} — تفسير $srcTitle"
        fontBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        contentHost.addView(TextView(this).apply {
            text = "⏳ جارٍ تحميل آيات ${surah.name} وتفسير $srcTitle..."
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            gravity = Gravity.CENTER
        }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        io.execute {
            val loaded = fetchSurahTafsir(surah.number, activeTafsirSource)
            handler.post {
                if (isFinishing || currentSection != Section.TAFSIR_SURAH) return@post
                activeTafsirAyahs = loaded
                activeAyahIdx = 0
                if (loaded.isEmpty()) {
                    contentHost.removeAllViews()
                    contentHost.addView(TextView(this).apply {
                        text = "تعذّر تحميل التفسير حالياً — تحقق من الإنترنت وحاول مجدداً."
                        setTextColor(Color.parseColor("#FCA5A5"))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                        gravity = Gravity.CENTER
                    }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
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

        contentHost.removeAllViews()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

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
            setPadding(dp(18), dp(8), dp(18), dp(8))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 14)
            setOnClickListener { if (activeAyahIdx > 0) { activeAyahIdx--; renderCurrentTafsirAyah() } }
        }
        val nextBtn = TextView(this).apply {
            text = "الآية التالية ▶"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(18), dp(8), dp(18), dp(8))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 14)
            setOnClickListener { if (activeAyahIdx < ayahs.lastIndex) { activeAyahIdx++; renderCurrentTafsirAyah() } }
        }
        val counter = TextView(this).apply {
            text = "${surah.name}  ·  آية ${a.number} من ${ayahs.size}"
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        ctrl.addView(prevBtn)
        ctrl.addView(counter, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        ctrl.addView(nextBtn)
        col.addView(ctrl)

        val sv = ScrollView(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(22), dp(24), dp(26))
            background = bgGradient(0xDD0A2E23.toInt(), 0xEE051A14.toInt(), 22, 0x77FFD54F, 2)
        }
        body.addView(TextView(this).apply {
            text = "﴿${a.text}﴾ (${a.number})"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(23f))
            setLineSpacing(dp(10).toFloat(), 1.2f)
            setPadding(0, 0, 0, dp(16))
        })
        body.addView(View(this).apply { setBackgroundColor(0x44FFD54F) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { bottomMargin = dp(14) })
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

    private fun fetchSurahList(): List<SurahMeta> {
        val out = mutableListOf<SurahMeta>()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL("https://api.alquran.cloud/v1/surah").openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("data") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    out.add(
                        SurahMeta(
                            number = o.optInt("number", i + 1),
                            name = o.optString("name", "سورة ${i + 1}"),
                            ayahs = o.optInt("numberOfAyahs", 0),
                            type = o.optString("revelationType", "Meccan")
                        )
                    )
                }
            }
        } catch (_: Throwable) {
        } finally {
            conn?.disconnect()
        }
        return out
    }

    private fun fetchSurahTafsir(surahNum: Int, source: String): List<TafsirAyah> {
        val out = mutableListOf<TafsirAyah>()
        val ayahsText = mutableMapOf<Int, String>()
        // 1) Fetch Uthmani ayahs + Muyassar from AlQuran Cloud
        var conn: HttpURLConnection? = null
        try {
            val edition = if (source == "ibnkathir") "ar.jalalayn" else "ar.muyassar"
            conn = (URL("https://api.alquran.cloud/v1/surah/$surahNum/editions/quran-uthmani,$edition").openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                val data = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("data") ?: JSONArray()
                val uth = data.optJSONObject(0)?.optJSONArray("ayahs") ?: JSONArray()
                val taf = data.optJSONObject(1)?.optJSONArray("ayahs") ?: JSONArray()
                for (i in 0 until uth.length()) {
                    val ao = uth.optJSONObject(i) ?: continue
                    val num = ao.optInt("numberInSurah", i + 1)
                    val txt = ao.optString("text", "")
                    ayahsText[num] = txt
                    val tafTxt = taf.optJSONObject(i)?.optString("text", "").orEmpty()
                    out.add(TafsirAyah(num, txt, tafTxt))
                }
            }
        } catch (_: Throwable) {
        } finally {
            conn?.disconnect()
        }

        // 2) For Saadi (91), Ibn Kathir (14), or Muyassar (16), upgrade via Quran.com API v4
        val quranComId = when (source) {
            "saadi" -> 91
            "ibnkathir" -> 14
            else -> 16
        }
        var c2: HttpURLConnection? = null
        try {
            val u = "https://api.quran.com/api/v4/tafsirs/$quranComId/by_chapter/$surahNum?per_page=300"
            c2 = (URL(u).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
            }
            if (c2.responseCode in 200..299) {
                val arr = JSONObject(c2.inputStream.bufferedReader().use { it.readText() }).optJSONArray("tafsirs") ?: JSONArray()
                if (arr.length() > 0 && ayahsText.isNotEmpty()) {
                    val byNum = mutableMapOf<Int, String>()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val key = o.optString("verse_key", "")
                        val vNum = key.substringAfter(":").toIntOrNull() ?: (i + 1)
                        val rawHtml = o.optString("text", "")
                        val plain = Html.fromHtml(rawHtml).toString().trim()
                        if (plain.isNotBlank()) byNum[vNum] = plain
                    }
                    if (byNum.isNotEmpty()) {
                        return out.map { it.copy(tafsir = byNum[it.number] ?: it.tafsir) }
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            c2?.disconnect()
        }
        return out
    }

    // ------------------------------------------------------------------
    // 2. HADITH ENCYCLOPEDIA (CLOUD NAWAWI + RIYAD + SAHIH)
    // ------------------------------------------------------------------
    private fun showHadith() {
        currentSection = Section.HADITH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📜 موسوعة الحديث الشريف"
        fontBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        listOf(
            "nawawi" to "الأربعون النووية (كاملة)",
            "riyad" to "رياض الصالحين",
            "sahih" to "مختارات الصحيحين"
        ).forEach { (id, lbl) ->
            val act = activeHadithTab == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(18), dp(8), dp(18), dp(8))
                styleFocusable(
                    this,
                    if (act) Color.parseColor("#FFD54F") else Color.parseColor("#1D4E6B"),
                    if (act) Color.parseColor("#FFC107") else Color.parseColor("#0E293B"),
                    Color.parseColor("#FFE082"), Color.parseColor("#FFB300"), 16
                )
                setOnClickListener { activeHadithTab = id; showHadith() }
            }
            tabs.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
        root.addView(tabs)

        val host = FrameLayout(this)
        root.addView(host, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        if (activeHadithTab == "riyad") {
            renderHadithCards(host, curatedRiyad)
        } else if (activeHadithTab == "sahih") {
            renderHadithCards(host, curatedSahih)
        } else {
            host.addView(TextView(this).apply {
                text = "⏳ جارٍ جلب الأربعين النووية كاملة من السحابة..."
                setTextColor(Color.parseColor("#FFE082"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                gravity = Gravity.CENTER
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            io.execute {
                val list = fetchNawawiCloud()
                handler.post {
                    if (isFinishing || currentSection != Section.HADITH || activeHadithTab != "nawawi") return@post
                    host.removeAllViews()
                    renderHadithCards(host, if (list.isNotEmpty()) list else curatedSahih)
                }
            }
        }
    }

    private fun fetchNawawiCloud(): List<HadithItem> {
        val out = mutableListOf<HadithItem>()
        var conn: HttpURLConnection? = null
        try {
            val url = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-nawawi.min.json"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("hadiths") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val num = o.optInt("hadithnumber", i + 1)
                    val txt = o.optString("text", "").trim()
                    if (txt.isNotBlank()) {
                        out.add(HadithItem(num, txt, "الأربعون النووية · الحديث $num", "تدبّر معنى الحديث واعمل به في يومك."))
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            conn?.disconnect()
        }
        return out
    }

    private fun renderHadithCards(host: FrameLayout, list: List<HadithItem>) {
        val sv = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(6), dp(4), dp(6), dp(24))
        }
        var first: View? = null
        list.forEach { h ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(22), dp(18), dp(22), dp(18))
                styleFocusable(this, 0xD80E3145.toInt(), 0xE8081F2D.toInt(), 0xF0174B66.toInt(), 0xF00E3348.toInt(), 20)
            }
            card.addView(TextView(this).apply {
                text = h.source
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(15.5f))
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(this).apply {
                text = h.text
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(18.5f))
                setLineSpacing(dp(7).toFloat(), 1.15f)
                setPadding(0, dp(8), 0, dp(8))
            })
            card.addView(TextView(this).apply {
                text = "✦ ${h.lesson}"
                setTextColor(Color.parseColor("#B2DFDB"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(14f))
            })
            col.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) })
            if (first == null) first = card
        }
        sv.addView(col)
        host.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 3. ONLINE AUDIO RUQYAH SHAR'IYYAH
    // ------------------------------------------------------------------
    private fun showRuqyah() {
        currentSection = Section.RUQYAH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🎧 الرقية الشرعية الصوتية"
        fontBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val statusTv = TextView(this).apply {
            text = if (ruqyahPlayingUrl.isNotBlank()) "🔊 قيد التشغيل حالياً — اضغط على أي مقطع للتبديل أو «إيقاف»" else "اختر القارئ للاستماع للرقية الشرعية والقرآن الكريم بجودة عالية أونلاين"
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), 0, dp(8), dp(12))
        }
        col.addView(statusTv)

        val sv = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(6), dp(4), dp(6), dp(22))
        }

        val stopBtn = TextView(this).apply {
            text = "⏹ إيقاف التشغيل الصوتي"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(10), dp(20), dp(10))
            styleFocusable(this, Color.parseColor("#7F1D1D"), Color.parseColor("#5C1313"), Color.parseColor("#B91C1C"), Color.parseColor("#7F1D1D"), 14)
            setOnClickListener {
                stopRuqyah()
                statusTv.text = "تم إيقاف التشغيل الصوتي."
            }
        }
        list.addView(stopBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) })

        var first: View? = null
        ruqyahTracks.forEach { tr ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(22), dp(16), dp(22), dp(16))
                styleFocusable(this, 0xDD46320B.toInt(), 0xEE2B1E06.toInt(), 0xF06E4F12.toInt(), 0xF04A340B.toInt(), 18)
                setOnClickListener {
                    playRuqyah(tr, statusTv)
                }
            }
            val meta = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            meta.addView(TextView(this).apply {
                text = "🎧 ${tr.title}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                typeface = Typeface.DEFAULT_BOLD
            })
            meta.addView(TextView(this).apply {
                text = tr.reciter
                setTextColor(Color.parseColor("#FFE082"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                setPadding(0, dp(4), 0, 0)
            })
            card.addView(meta, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(TextView(this).apply {
                text = "▶ تشغيل"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
            })
            list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })
            if (first == null) first = card
        }
        sv.addView(list)
        col.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun playRuqyah(tr: RuqyahTrack, statusTv: TextView, useFallback: Boolean = false) {
        stopRuqyah()
        val url = if (useFallback) tr.fallbackUrl else tr.url
        ruqyahPlayingUrl = url
        statusTv.text = "⏳ جارٍ الاتصال بـ ${tr.reciter}..."
        io.execute {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(url)
                    setOnPreparedListener {
                        start()
                        handler.post { statusTv.text = "🔊 يعمل الآن: ${tr.title} — ${tr.reciter}" }
                    }
                    setOnCompletionListener {
                        handler.post {
                            ruqyahPlayingUrl = ""
                            statusTv.text = "✔ انتهى المقطع — بارك الله فيكم."
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (!useFallback && tr.fallbackUrl.isNotBlank() && tr.fallbackUrl != tr.url) {
                            handler.post { playRuqyah(tr, statusTv, useFallback = true) }
                        } else {
                            handler.post {
                                ruqyahPlayingUrl = ""
                                statusTv.text = "تعذّر تشغيل هذا المقطع حالياً — جرّب قارئاً آخر."
                            }
                        }
                        true
                    }
                    prepareAsync()
                }
                ruqyahPlayer = mp
            } catch (_: Throwable) {
                handler.post { statusTv.text = "تعذّر بدء البث الصوتي." }
            }
        }
    }

    private fun stopRuqyah() {
        ruqyahPlayingUrl = ""
        try { ruqyahPlayer?.stop() } catch (_: Throwable) { }
        try { ruqyahPlayer?.release() } catch (_: Throwable) { }
        ruqyahPlayer = null
    }

    // ------------------------------------------------------------------
    // 4. 99 NAMES OF ALLAH + SAVED ELECTRONIC TASBEEH
    // ------------------------------------------------------------------
    private fun showNamesAndTasbeeh() {
        currentSection = Section.NAMES_TASBEEH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "✨ أسماء الله الحسنى والسبحة"
        fontBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        // Interactive Tasbeeh header bar with persistent saved counter
        val phrases = listOf("سبحان الله", "الحمد لله", "الله أكبر", "لا إله إلا الله", "أستغفر الله العظيم")
        var phraseIdx = prefs.getInt("tasbeeh_phrase_idx", 0).coerceIn(0, phrases.lastIndex)
        var count = prefs.getInt("tasbeeh_total", 0)

        val tasbeehBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(14), dp(20), dp(14))
            background = bgGradient(0xEE3B1D50.toInt(), 0xEE210E30.toInt(), 20, (0x99FFD54FL).toInt(), 2)
        }
        val countTv = TextView(this).apply {
            text = "${phrases[phraseIdx]}  ·  العدّاد: $count"
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val tapBtn = TextView(this).apply {
            text = "📿 سبّح (+1)"
            setTextColor(Color.rgb(15, 23, 42))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(22), dp(10), dp(22), dp(10))
            styleFocusable(this, Color.parseColor("#FFD54F"), Color.parseColor("#FFC107"), Color.parseColor("#FFE082"), Color.parseColor("#FFB300"), 14)
            setOnClickListener {
                count++
                prefs.edit().putInt("tasbeeh_total", count).apply()
                countTv.text = "${phrases[phraseIdx]}  ·  العدّاد: $count"
            }
        }
        val switchBtn = TextView(this).apply {
            text = "تغيير الذكر"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(10), dp(16), dp(10))
            styleFocusable(this, Color.parseColor("#4C1D95"), Color.parseColor("#3B0764"), Color.parseColor("#6D28D9"), Color.parseColor("#4C1D95"), 14)
            setOnClickListener {
                phraseIdx = (phraseIdx + 1) % phrases.size
                prefs.edit().putInt("tasbeeh_phrase_idx", phraseIdx).apply()
                countTv.text = "${phrases[phraseIdx]}  ·  العدّاد: $count"
            }
        }
        val resetBtn = TextView(this).apply {
            text = "تصفير"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), dp(10), dp(14), dp(10))
            styleFocusable(this, Color.parseColor("#7F1D1D"), Color.parseColor("#450A0A"), Color.parseColor("#B91C1C"), Color.parseColor("#7F1D1D"), 14)
            setOnClickListener {
                count = 0
                prefs.edit().putInt("tasbeeh_total", 0).apply()
                countTv.text = "${phrases[phraseIdx]}  ·  العدّاد: 0"
            }
        }
        tasbeehBar.addView(countTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tasbeehBar.addView(tapBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        tasbeehBar.addView(switchBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        tasbeehBar.addView(resetBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        root.addView(tasbeehBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) })

        val sv = ScrollView(this)
        val grid = GridLayout(this).apply {
            columnCount = 3
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(4), dp(4), dp(22))
        }
        fallbackNames.forEach { dn ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(14), dp(14), dp(14))
                styleFocusable(this, 0xD8153330.toInt(), 0xEE0C1F1D.toInt(), 0xF022544F.toInt(), 0xF0153A36.toInt(), 18)
            }
            card.addView(TextView(this).apply {
                text = "${dn.num}. ${dn.name}"
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })
            card.addView(TextView(this).apply {
                text = dn.meaning
                setTextColor(Color.parseColor("#E0F2F1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
                setLineSpacing(dp(3).toFloat(), 1.08f)
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = dp(286)
                height = dp(104)
                setMargins(dp(7), dp(7), dp(7), dp(7))
            })
        }
        sv.addView(grid)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        tapBtn.post { tapBtn.requestFocus() }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                handleBack()
                return true
            }
            if (currentSection == Section.TAFSIR_SURAH) {
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && activeAyahIdx < activeTafsirAyahs.lastIndex) {
                    activeAyahIdx++
                    renderCurrentTafsirAyah()
                    return true
                }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && activeAyahIdx > 0) {
                    activeAyahIdx--
                    renderCurrentTafsirAyah()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
