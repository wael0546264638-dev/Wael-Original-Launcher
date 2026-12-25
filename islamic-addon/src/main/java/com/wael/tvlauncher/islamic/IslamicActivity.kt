package com.wael.tvlauncher.islamic

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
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

/**
 * Standalone Native Islamic Library & Tafsir Add-on for Android TV (100% Native Kotlin, ZERO WebView).
 *
 * 4 Curated Arabic Sections:
 * 1) التفسير الميسر (Essential Surahs & Ayahs)
 * 2) الأربعين النووية (Authentic Hadiths)
 * 3) حصن المسلم (Interactive Adhkar & Tasbeeh Counter)
 * 4) محطات السيرة النبوية (Chronological Seerah Milestones)
 */
class IslamicActivity : Activity() {

    private lateinit var rootFrame: FrameLayout
    private lateinit var headerTitleTv: TextView
    private lateinit var backBtn: TextView
    private lateinit var fontBtn: TextView
    private lateinit var contentHost: FrameLayout

    private enum class Section { HUB, TAFSIR, HADITH, ADHKAR, SEERAH }
    private var currentSection = Section.HUB
    private var fontScaleIdx = 1 // 0=normal, 1=large, 2=xlarge

    private data class TafsirEntry(val title: String, val ayah: String, val tafsir: String, val benefit: String)
    private data class HadithEntry(val number: Int, val title: String, val narrator: String, val text: String, val source: String, val lesson: String)
    private data class DhikrEntry(val text: String, val count: Int, val reward: String)
    private data class SeerahEntry(val year: String, val title: String, val details: String, val lesson: String)
    private data class HubItem(val icon: String, val title: String, val desc: String, val c1: Int, val c2: Int, val action: () -> Unit)

    private val tafsirList = listOf(
        TafsirEntry(
            "سورة الفاتحة (أم الكتاب)",
            "﴿بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ﴾",
            "تُفتتح السورة بالبسملة استعانةً بالله، ثم الثناء عليه سبحانه بأنه رب الخلائق أجمعين والرحمن الرحيم ومالك يوم الجزاء. ويقرّ العبد بأن العبادة والاستعانة لا تكون إلا لله وحده، ويسأل الله الثبات على الطريق الواضح الموصل إلى رضاه.",
            "أعظم سورة في القرآن الكريم، وتجمع بين التوحيد والثناء والدعاء."
        ),
        TafsirEntry(
            "آية الكرسي (البقرة: ٢٥٥)",
            "﴿اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ﴾",
            "تقرر آية الكرسي كمال توحيد الله وحياته الأبدية وقيوميته على خلقه؛ فهو لا يغفل ولا ينام، وملكه وعلمه شامل لكل ما في السماوات والأرض، ولا يثقله حفظهما سبحانه لعظمته وجلاله.",
            "من قرأها دبر كل صلاة مكتوبة وعند النوم كان في حفظ الله تعالى."
        ),
        TafsirEntry(
            "سورة الإخلاص",
            "﴿قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ﴾",
            "بيان خالص لوحدانية الله المطلقة؛ فهو المتفرد بالكمال، الصمد الذي تقصده الخلائق في حوائجها، المنزه عن الوالد والولد والشريك والمثيل.",
            "تعدل ثلث القرآن في الأجر لتضمنها صفة الرحمن وتوحيده الخالص."
        ),
        TafsirEntry(
            "سورة الفلق وسورة الناس (المعوذتان)",
            "﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِنْ شَرِّ مَا خَلَقَ﴾ — ﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ﴾",
            "يعلم الله عباده الاعتصام والالتجاء إليه وحده من الشرور الظاهرة في الكون كالغسق والحاسد، ومن الشرور الباطنة كالوسواس الذي يلقي الشكوك في الصدور.",
            "حصن المؤمن صباحاً ومساءً وعند النوم."
        ),
        TafsirEntry(
            "سورة العصر",
            "﴿وَالْعَصْرِ ۝ إِنَّ الْإِنْسَانَ لَفِي خُسْرٍ ۝ إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ﴾",
            "يقسم الله بالزمن والعصر على أن الناس جميعاً في خسارة وهلاك إلا من اجتمعت فيه أربع صفات: الإيمان بالله، العمل الصالح، التواصي بالحق، والتواصي بالصبر عليه.",
            "قال الإمام الشافعي رحمه الله: لو ما أنزل الله حجة على خلقه إلا هذه السورة لكفتهم."
        ),
        TafsirEntry(
            "سورة الضحى",
            "﴿وَالضُّحَىٰ ۝ وَاللَّيْلِ إِذَا سَجَىٰ ۝ مَا وَدَّعَكَ رَبُّكَ وَمَا قَلَىٰ ۝ وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ﴾",
            "آيات مليئة بالرحمة والطمأنينة، تؤكد أن الله لم يترك نبيه ولن يبغضه، وأن العاقبة الطيبة والخير الواسع آتيان لا محالة، وتختم بالأمر بالإحسان إلى اليتيم والسائل والتحدث بنعم الله.",
            "تشرح الصدر وتغرس اليقين بأن بعد العسر يسراً."
        ),
        TafsirEntry(
            "سورة الشرح",
            "﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ فَإِذَا فَرَغْتَ فَانْصَبْ ۝ وَإِلَىٰ رَبِّكَ فَارْغَبْ﴾",
            "تذكير بنعمة انشراح الصدر ورفع الذكر، ثم وعد إلهي متكرر بأن مع كل ضيقٍ وشدةٍ فرجاً وتيسيراً من الله تعالى.",
            "لن يغلب عسرٌ يُسرَين أبداً كما قال أهل التفسير."
        ),
        TafsirEntry(
            "سورة الكوثر",
            "﴿إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ ۝ فَصَلِّ لِرَبِّكَ وَانْحَرْ ۝ إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ﴾",
            "بشرى للنبي ﷺ بالخير الكثير ونهر الكوثر في الجنة، وحث على شكر هذه النعمة بإخلاص الصلاة والنسك لله وحده، وأن مبغض الحق هو المنقطع الذكر.",
            "شكر النعم يكون بالعبادة الصادقة والإحسان."
        )
    )

    private val hadithList = listOf(
        HadithEntry(
            1, "الأعمال بالنيات", "عن عمر بن الخطاب رضي الله عنه",
            "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى اللهِ وَرَسُولِهِ فَهِجْرَتُهُ إِلَى اللهِ وَرَسُولِهِ...»",
            "متفق عليه (البخاري ومسلم)",
            "صلاح العمل وقبوله متوقف على إخلاص النية لله تعالى."
        ),
        HadithEntry(
            2, "الدين النصيحة", "عن تميم الداري رضي الله عنه",
            "«الدِّينُ النَّصِيحَةُ». قُلْنَا: لِمَنْ؟ قَالَ: «لِلَّهِ، وَلِكِتَابِهِ، وَلِرَسُولِهِ، وَلأَئِمَّةِ الْمُسْلِمِينَ، وَعَامَّتِهِمْ».",
            "رواه مسلم",
            "النصيحة الصادقة وإرادة الخير للناس من جوهر الإسلام."
        ),
        HadithEntry(
            3, "مراقبة الله وحسن الخلق", "عن أبي ذر ومعاذ بن جبل رضي الله عنهما",
            "«اتَّقِ اللهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ».",
            "رواه الترمذي",
            "وصية جامعة تجمع حق الله في التقوى، وحق النفس في التوبة، وحق الناس في حسن الخلق."
        ),
        HadithEntry(
            4, "ترك ما لا يعني المرء", "عن أبي هريرة رضي الله عنه",
            "«مِنْ حُسْنِ إِسْلامِ الْمَرْءِ تَرْكُهُ مَا لا يَعْنِيهِ».",
            "رواه الترمذي",
            "الانشغال بما ينفع في الدنيا والآخرة علامة كمال الإيمان والحكمة."
        ),
        HadithEntry(
            5, "محبة الخير للغير", "عن أنس بن مالك رضي الله عنه",
            "«لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ».",
            "متفق عليه",
            "سلامة الصدر من الحسد والغش وحب النفع للجميع أساس الأخوة الإيمانية."
        ),
        HadithEntry(
            6, "حفظ اللسان وإكرام الضيف", "عن أبي هريرة رضي الله عنه",
            "«مَنْ كَانَ يُؤْمِنُ بِاللهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْراً أَوْ لِيَصْمُتْ، وَمَنْ كَانَ يُؤْمِنُ بِاللهِ وَالْيَوْمِ الآخِرِ فَلْيُكْرِمْ جَارَهُ، وَمَنْ كَانَ يُؤْمِنُ بِاللهِ وَالْيَوْمِ الآخِرِ فَلْيُكْرِمْ ضَيْفَهُ».",
            "متفق عليه",
            "آداب اجتماعية راقية ترتبط ارتباطاً وثيقاً بصدق الإيمان."
        ),
        HadithEntry(
            7, "ضبط الغضب", "عن أبي هريرة رضي الله عنه",
            "أَنَّ رَجُلاً قَالَ لِلنَّبِيِّ ﷺ: أَوْصِنِي. قَالَ: «لا تَغْضَبْ». فَرَدَّدَ مِرَاراً، قَالَ: «لا تَغْضَبْ».",
            "رواه البخاري",
            "الحلم وكظم الغيظ يحمي الإنسان من الندم ويصون العلاقات."
        ),
        HadithEntry(
            8, "الإحسان إلى كل كائن", "عن أبي يعلى شداد بن أوس رضي الله عنه",
            "«إِنَّ اللهَ كَتَبَ الإِحْسَانَ عَلَى كُلِّ شَيْءٍ...»",
            "رواه مسلم",
            "الإتقان والرحمة والإحسان منهج حياة شامل لكل عمل."
        )
    )

    private val adhkarGroups: Map<String, List<DhikrEntry>> = linkedMapOf(
        "أذكار الصباح والمساء" to listOf(
            DhikrEntry("أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ: آية الكرسي (اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ...)", 1, "تحفظ قارئها بإذن الله حتى يمسي أو يصبح."),
            DhikrEntry("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.", 3, "من أعظم الأذكار أجراً ومضاعفة."),
            DhikrEntry("بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", 3, "لم يضره شيء بإذن الله."),
            DhikrEntry("رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.", 3, "كان حقاً على الله أن يرضيه يوم القيامة."),
            DhikrEntry("اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ... (سيد الاستغفار).", 1, "من قالها موقناً بها فمات من يومه دخل الجنة.")
        ),
        "أذكار بعد الصلاة" to listOf(
            DhikrEntry("أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.", 1, "سنة ثابتة عقب كل صلاة مفروضة."),
            DhikrEntry("سُبْحَانَ اللَّهِ", 33, "تغفر الخطايا وإن كانت مثل زبد البحر."),
            DhikrEntry("الْحَمْدُ لِلَّهِ", 33, "تملأ الميزان شكراً لله."),
            DhikrEntry("اللَّهُ أَكْبَرُ", 33, "إتمام التسبيح والتحميد والتكبير."),
            DhikrEntry("لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.", 1, "تمام المئة.")
        ),
        "أذكار النوم وأدعية قرآنية" to listOf(
            DhikrEntry("بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.", 1, "تذكير بنعمة الاستيقاظ من النوم."),
            DhikrEntry("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.", 3, "أكثر دعاء النبي ﷺ."),
            DhikrEntry("رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً ۚ إِنَّكَ أَنْتَ الْوَهَّابُ.", 1, "دعاء الثبات على الهداية.")
        )
    )

    private val seerahList = listOf(
        SeerahEntry("عام الفيل (571م)", "المولد المبارك والنشأة الكريمة", "وُلد النبي محمد ﷺ في مكة المكرمة يتيماً، وعاش بين قبائل العرب صافي الفطرة حتى عُرف بين قومه بلقب «الصادق الأمين» لحسن خلقه وأمانته.", "بناء الثقة والأمانة يسبق كل رسالة ناجحة."),
        SeerahEntry("40 عاماً قبل الهجرة", "نزول الوحي وبداية الرسالة", "في غار حراء نزل جبريل عليه السلام بأول كلمات الوحي: ﴿اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ﴾ فبدأت رحلة نورٍ وإصلاح للبشرية جمعاء.", "العلم والقراءة والتدبر أول مفاتيح النهضة."),
        SeerahEntry("السنة 10 من البعثة", "الإسراء والمعراج", "أُكرم النبي ﷺ برحلة الإسراء من المسجد الحرام إلى المسجد الأقصى المبارك ثم المعراج إلى السماوات العلى، وفيها فُرضت الصلوات الخمس رحمةً بالأمة.", "مكانة المسجد الأقصى العظيمة وكون الصلاة صلة مباشرة بالسماء."),
        SeerahEntry("1 هـ (622م)", "الهجرة النبوية المباركة", "هاجر النبي ﷺ مع صاحبه أبي بكر الصديق رضي الله عنه إلى المدينة المنورة، وبنى مسجد قباء والمسجد النبوي، وآخى بين المهاجرين والأنصار، ووضع وثيقة المدينة.", "التخطيط الدقيق والتوكل على الله وبناء المجتمع المتآخي."),
        SeerahEntry("2 هـ", "يوم بدر العظيم", "كان أول نصر حاسم في التاريخ الإسلامي؛ فقد ظهر فيه صدق الثبات والشورى والدعاء والرحمة بالأسرى رغم قلة العدد والعدة.", "النصر من عند الله مع الأخذ بالأسباب والتشاور."),
        SeerahEntry("6 هـ", "صلح الحديبية", "عقد النبي ﷺ اتفاق سلامٍ سماه القرآن الكريم «فتحاً مبيناً»، فانتشرت الدعوة في أمنٍ وطمأنينة ودخل الناس في دين الله أفواجاً.", "الحكمة وبعد النظر وتغليب السلام حين يحقق المصلحة العليا."),
        SeerahEntry("8 هـ", "فتح مكة والصفح الجميل", "دخل النبي ﷺ مكة متواضعاً خاشعاً شاكراً لله، وعفا عن أهلها بقوله الخالد: «اذْهَبُوا فَأَنْتُمُ الطُّلَقَاءُ».", "العفو عند المقدرة أسمى مراتب القوة والأخلاق."),
        SeerahEntry("10 هـ", "حجة الوداع", "ألقى النبي ﷺ خطبة الوداع الجامعة التي أرست قواعد المساواة وحفظ الحقوق والدماء والأموال والإحسان إلى النساء والتآخي بين الناس.", "قيم إنسانية خالدة صالحة لكل زمان ومكان.")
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

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun textSp(base: Float): Float = when (fontScaleIdx) {
        0 -> base
        1 -> base + 3f
        else -> base + 7f
    }

    private fun bgGradient(startHex: Int, endHex: Int, radiusDp: Int = 18, strokeHex: Int = 0, strokeDp: Int = 0): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(startHex, endHex)).apply {
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0 && strokeHex != 0) setStroke(dp(strokeDp), strokeHex)
        }
    }

    private fun styleFocusable(v: View, normalStart: Int, normalEnd: Int, focusStart: Int, focusEnd: Int, radiusDp: Int = 18, stroke: Int = Color.parseColor("#FFD54F")) {
        v.isFocusable = true
        v.background = bgGradient(normalStart, normalEnd, radiusDp, Color.argb(50, 255, 255, 255), 1)
        v.setOnFocusChangeListener { view, hasFocus ->
            view.background = if (hasFocus) {
                bgGradient(focusStart, focusEnd, radiusDp, stroke, 3)
            } else {
                bgGradient(normalStart, normalEnd, radiusDp, Color.argb(50, 255, 255, 255), 1)
            }
            view.animate().scaleX(if (hasFocus) 1.03f else 1f).scaleY(if (hasFocus) 1.03f else 1f).setDuration(120).start()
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
            setPadding(dp(28), dp(22), dp(28), dp(18))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
        }

        backBtn = TextView(this).apply {
            text = "↩ خروج"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(10), dp(20), dp(10))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 16)
            setOnClickListener { handleBack() }
        }
        header.addView(backBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))

        headerTitleTv = TextView(this).apply {
            text = "المكتبة الإسلامية والتفسير"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(18), 0, dp(18), 0)
        }
        header.addView(headerTitleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        fontBtn = TextView(this).apply {
            text = "الخط: كبير"
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(10), dp(18), dp(10))
            styleFocusable(this, Color.parseColor("#1A3F33"), Color.parseColor("#102921"), Color.parseColor("#2E6B55"), Color.parseColor("#1B4738"), 16)
            setOnClickListener {
                fontScaleIdx = (fontScaleIdx + 1) % 3
                text = "الخط: " + when (fontScaleIdx) {
                    0 -> "عادي"
                    1 -> "كبير"
                    else -> "ضخم"
                }
                when (currentSection) {
                    Section.TAFSIR -> showTafsir()
                    Section.HADITH -> showHadith()
                    Section.ADHKAR -> showAdhkar()
                    Section.SEERAH -> showSeerah()
                    else -> {}
                }
            }
        }
        header.addView(fontBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))
        col.addView(header)

        contentHost = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(18)
            }
        }
        col.addView(contentHost)

        rootFrame.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(rootFrame)
    }

    private fun handleBack() {
        if (currentSection == Section.HUB) finish() else showHub()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        handleBack()
    }

    private fun showHub() {
        currentSection = Section.HUB
        backBtn.text = "↩ خروج"
        headerTitleTv.text = "📚 المكتبة الإسلامية والتفسير"
        fontBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        wrap.addView(TextView(this).apply {
            text = "مكتبة إسلامية خفيفة ومريحة للعين للقراءة على شاشة التلفاز"
            setTextColor(Color.parseColor("#B2DFDB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(22))
        })

        val grid = GridLayout(this).apply {
            columnCount = 2
            rowCount = 2
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val items = listOf(
            HubItem("📖", "التفسير الميسر", "معاني السور القصيرة وآية الكرسي بفوائدها", Color.parseColor("#0D523B"), Color.parseColor("#062B1F")) { showTafsir() },
            HubItem("📜", "الأربعين النووية", "مختارات من جوامع الكلم والأحاديث الصحيحة", Color.parseColor("#1D4E6B"), Color.parseColor("#0E293B")) { showHadith() },
            HubItem("📿", "حصن المسلم (الأذكار)", "أذكار الصباح والمساء وبعد الصلاة مع عدّاد تسبيح", Color.parseColor("#5C4312"), Color.parseColor("#302208")) { showAdhkar() },
            HubItem("🕌", "محطات السيرة النبوية", "أهم أحداث السيرة مرتبة زمنياً بالدروس والعبر", Color.parseColor("#47265A"), Color.parseColor("#241130")) { showSeerah() }
        )

        var first: View? = null
        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(26), dp(24), dp(26), dp(24))
                styleFocusable(this, item.c1, item.c2, brighten(item.c1), brighten(item.c2), 24)
                setOnClickListener { item.action() }
            }
            card.addView(TextView(this).apply {
                text = item.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
                gravity = Gravity.CENTER
            })
            card.addView(TextView(this).apply {
                text = item.title
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(6))
            })
            card.addView(TextView(this).apply {
                text = item.desc
                setTextColor(Color.parseColor("#E0F2F1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
            })
            grid.addView(card, GridLayout.LayoutParams().apply {
                width = dp(405)
                height = dp(196)
                setMargins(dp(12), dp(12), dp(12), dp(12))
            })
            if (first == null) first = card
        }
        wrap.addView(grid)
        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun brighten(color: Int): Int {
        return Color.rgb(
            (Color.red(color) * 1.3f).toInt().coerceAtMost(255),
            (Color.green(color) * 1.3f).toInt().coerceAtMost(255),
            (Color.blue(color) * 1.3f).toInt().coerceAtMost(255)
        )
    }

    private fun makeReadingCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(dp(26), dp(22), dp(26), dp(22))
        styleFocusable(
            this,
            Color.argb(215, 11, 46, 36), Color.argb(235, 7, 30, 24),
            Color.argb(235, 18, 66, 51), Color.argb(245, 10, 44, 34),
            radiusDp = 22
        )
    }

    private fun showTafsir() {
        currentSection = Section.TAFSIR
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📖 التفسير الميسر"
        fontBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(6), dp(4), dp(6), dp(24))
        }
        var first: View? = null
        tafsirList.forEach { entry ->
            val card = makeReadingCard()
            card.addView(TextView(this).apply {
                text = entry.title
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(18f))
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(this).apply {
                text = entry.ayah
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(21f))
                setLineSpacing(dp(8).toFloat(), 1.15f)
                setPadding(0, dp(10), 0, dp(10))
            })
            card.addView(TextView(this).apply {
                text = "التفسير: ${entry.tafsir}"
                setTextColor(Color.parseColor("#E0F2F1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(16f))
                setLineSpacing(dp(6).toFloat(), 1.1f)
            })
            card.addView(TextView(this).apply {
                text = "✦ فائدة: ${entry.benefit}"
                setTextColor(Color.parseColor("#A5D6A7"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(15f))
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(10), 0, 0)
            })
            list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            })
            if (first == null) first = card
        }
        scroll.addView(list)
        contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun showHadith() {
        currentSection = Section.HADITH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📜 الأربعين النووية"
        fontBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(6), dp(4), dp(6), dp(24))
        }
        var first: View? = null
        hadithList.forEach { h ->
            val card = makeReadingCard()
            card.addView(TextView(this).apply {
                text = "الحديث ${h.number}: ${h.title}  ·  (${h.source})"
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(17f))
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(this).apply {
                text = "${h.narrator}: ${h.text}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(20f))
                setLineSpacing(dp(7).toFloat(), 1.15f)
                setPadding(0, dp(10), 0, dp(10))
            })
            card.addView(TextView(this).apply {
                text = "✦ المعنى المستفاد: ${h.lesson}"
                setTextColor(Color.parseColor("#B2DFDB"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(15f))
                typeface = Typeface.DEFAULT_BOLD
            })
            list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            })
            if (first == null) first = card
        }
        scroll.addView(list)
        contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun showAdhkar() {
        currentSection = Section.ADHKAR
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📿 حصن المسلم (اضغط موافق للتسبيح)"
        fontBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(6), dp(4), dp(6), dp(24))
        }
        var first: View? = null
        adhkarGroups.forEach { (groupName, entries) ->
            list.addView(TextView(this).apply {
                text = groupName
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(6), dp(12), dp(6), dp(8))
            })
            entries.forEach { d ->
                var remaining = d.count
                val card = makeReadingCard()
                val textTv = TextView(this).apply {
                    text = d.text
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(19f))
                    setLineSpacing(dp(6).toFloat(), 1.15f)
                }
                val bottomRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(0, dp(10), 0, 0)
                }
                val rewardTv = TextView(this).apply {
                    text = d.reward
                    setTextColor(Color.parseColor("#B2DFDB"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(14f))
                }
                val counterBadge = TextView(this).apply {
                    text = "المتبقي: $remaining"
                    setTextColor(Color.parseColor("#111A14"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(dp(18), dp(6), dp(18), dp(6))
                    background = bgGradient(Color.parseColor("#FFD54F"), Color.parseColor("#FFC107"), 14)
                }
                bottomRow.addView(rewardTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                bottomRow.addView(counterBadge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                card.addView(textTv)
                card.addView(bottomRow)

                card.setOnClickListener {
                    if (remaining > 0) {
                        remaining--
                        if (remaining == 0) {
                            counterBadge.text = "✔ تم بحمد الله"
                            counterBadge.setTextColor(Color.WHITE)
                            counterBadge.background = bgGradient(Color.parseColor("#2E7D32"), Color.parseColor("#1B5E20"), 14)
                        } else {
                            counterBadge.text = "المتبقي: $remaining"
                        }
                    } else {
                        remaining = d.count
                        counterBadge.text = "المتبقي: $remaining"
                        counterBadge.setTextColor(Color.parseColor("#111A14"))
                        counterBadge.background = bgGradient(Color.parseColor("#FFD54F"), Color.parseColor("#FFC107"), 14)
                    }
                }
                list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(12)
                })
                if (first == null) first = card
            }
        }
        scroll.addView(list)
        contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun showSeerah() {
        currentSection = Section.SEERAH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🕌 محطات السيرة النبوية"
        fontBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(6), dp(4), dp(6), dp(24))
        }
        var first: View? = null
        seerahList.forEach { s ->
            val card = makeReadingCard()
            card.addView(TextView(this).apply {
                text = "${s.year}  ·  ${s.title}"
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(18f))
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(this).apply {
                text = s.details
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(17f))
                setLineSpacing(dp(7).toFloat(), 1.15f)
                setPadding(0, dp(8), 0, dp(8))
            })
            card.addView(TextView(this).apply {
                text = "✦ العبرة: ${s.lesson}"
                setTextColor(Color.parseColor("#A5D6A7"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(15f))
                typeface = Typeface.DEFAULT_BOLD
            })
            list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            })
            if (first == null) first = card
        }
        scroll.addView(list)
        contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_BACK) {
            handleBack()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
