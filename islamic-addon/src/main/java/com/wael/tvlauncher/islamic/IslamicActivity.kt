package com.wael.tvlauncher.islamic

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.text.Editable
import android.text.Html
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Royal Encyclopedic Native Islamic Library Add-on for Android TV
 * (100% Native Kotlin, ZERO WebView).
 *
 * Sections:
 * 1) التفسير الكامل (114 Surahs instant local index + QuranEnc / AlQuran Cloud / Quran.com v4 + local cache)
 * 2) موسوعة الحديث الشريف (الأربعون النووية، رياض الصالحين، صحيح البخاري عبر السحابة مع بحث فوري وتصفّح سريع)
 * 3) حصن المسلم وأذكار اليوم والليلة (عداد تكرار تفاعلي بالريموت + بحث + قراءة صوتية)
 * 4) الرقية الشرعية (نص مقروء كامل + تشغيل صوتي أونلاين بصوت العفاسي والسديس والمعيقلي)
 * 5) أسماء الله الحسنى الـ 99 + سبحة إلكترونية ذكية محفوظة
 */
class IslamicActivity : Activity(), TextToSpeech.OnInitListener {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("wael_islamic_prefs", Context.MODE_PRIVATE) }

    private lateinit var rootFrame: FrameLayout
    private lateinit var headerTitleTv: TextView
    private lateinit var backBtn: TextView
    private lateinit var fontBtn: TextView
    private lateinit var ttsBtn: TextView
    private lateinit var contentHost: FrameLayout

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isSpeaking = false

    private enum class Section { HUB, TAFSIR_INDEX, TAFSIR_SURAH, HADITH, ADHKAR, RUQYAH, NAMES_TASBEEH }
    private var currentSection = Section.HUB
    private var fontScaleIdx = 1 // 0=normal, 1=large, 2=xlarge

    private data class HubItem(val icon: String, val title: String, val desc: String, val c1: Int, val c2: Int, val action: () -> Unit)
    private data class SurahMeta(val number: Int, val name: String, val ayahs: Int, val type: String)
    private data class TafsirAyah(val number: Int, val text: String, val tafsir: String)
    private data class HadithItem(val number: Int, val text: String, val source: String, val lesson: String)
    private data class AdhkarEntry(val category: String, val text: String, val target: Int, val virt: String)
    private data class RuqyahTrack(val title: String, val reciter: String, val url: String, val fallbackUrl: String)
    private data class DivineName(val num: Int, val name: String, val meaning: String)

    // Instant local 114-surah index (0ms opening, no network wait!)
    private val localSurahs114: List<SurahMeta> = listOf(
        SurahMeta(1, "سُورَةُ ٱلْفَاتِحَةِ", 7, "Meccan"), SurahMeta(2, "سُورَةُ البَقَرَةِ", 286, "Medinan"),
        SurahMeta(3, "سُورَةُ آلِ عِمْرَانَ", 200, "Medinan"), SurahMeta(4, "سُورَةُ النِّسَاءِ", 176, "Medinan"),
        SurahMeta(5, "سُورَةُ المَائِدَةِ", 120, "Medinan"), SurahMeta(6, "سُورَةُ الأَنْعَامِ", 165, "Meccan"),
        SurahMeta(7, "سُورَةُ الأَعْرَافِ", 206, "Meccan"), SurahMeta(8, "سُورَةُ الأَنْفَالِ", 75, "Medinan"),
        SurahMeta(9, "سُورَةُ التَّوْبَةِ", 129, "Medinan"), SurahMeta(10, "سُورَةُ يُونُسَ", 109, "Meccan"),
        SurahMeta(11, "سُورَةُ هُودٍ", 123, "Meccan"), SurahMeta(12, "سُورَةُ يُوسُفَ", 111, "Meccan"),
        SurahMeta(13, "سُورَةُ الرَّعْدِ", 43, "Medinan"), SurahMeta(14, "سُورَةُ إِبْرَاهِيمَ", 52, "Meccan"),
        SurahMeta(15, "سُورَةُ الحِجْرِ", 99, "Meccan"), SurahMeta(16, "سُورَةُ النَّحْلِ", 128, "Meccan"),
        SurahMeta(17, "سُورَةُ الإِسْرَاءِ", 111, "Meccan"), SurahMeta(18, "سُورَةُ الكَهْفِ", 110, "Meccan"),
        SurahMeta(19, "سُورَةُ مَرْيَمَ", 98, "Meccan"), SurahMeta(20, "سُورَةُ طه", 135, "Meccan"),
        SurahMeta(21, "سُورَةُ الأَنْبِيَاءِ", 112, "Meccan"), SurahMeta(22, "سُورَةُ الحَجِّ", 78, "Medinan"),
        SurahMeta(23, "سُورَةُ المُؤْمِنُونَ", 118, "Meccan"), SurahMeta(24, "سُورَةُ النُّورِ", 64, "Medinan"),
        SurahMeta(25, "سُورَةُ الفُرْقَانِ", 77, "Meccan"), SurahMeta(26, "سُورَةُ الشُّعَرَاءِ", 227, "Meccan"),
        SurahMeta(27, "سُورَةُ النَّمْلِ", 93, "Meccan"), SurahMeta(28, "سُورَةُ القَصَصِ", 88, "Meccan"),
        SurahMeta(29, "سُورَةُ العَنْكَبُوتِ", 69, "Meccan"), SurahMeta(30, "سُورَةُ الرُّومِ", 60, "Meccan"),
        SurahMeta(31, "سُورَةُ لُقْمَانَ", 34, "Meccan"), SurahMeta(32, "سُورَةُ السَّجْدَةِ", 30, "Meccan"),
        SurahMeta(33, "سُورَةُ الأَحْزَابِ", 73, "Medinan"), SurahMeta(34, "سُورَةُ سَبَإٍ", 54, "Meccan"),
        SurahMeta(35, "سُورَةُ فَاطِرٍ", 45, "Meccan"), SurahMeta(36, "سُورَةُ يس", 83, "Meccan"),
        SurahMeta(37, "سُورَةُ الصَّافَّاتِ", 182, "Meccan"), SurahMeta(38, "سُورَةُ ص", 88, "Meccan"),
        SurahMeta(39, "سُورَةُ الزُّمَرِ", 75, "Meccan"), SurahMeta(40, "سُورَةُ غَافِرٍ", 85, "Meccan"),
        SurahMeta(41, "سُورَةُ فُصِّلَتْ", 54, "Meccan"), SurahMeta(42, "سُورَةُ الشُّورَى", 53, "Meccan"),
        SurahMeta(43, "سُورَةُ الزُّخْرُفِ", 89, "Meccan"), SurahMeta(44, "سُورَةُ الدُّخَانِ", 59, "Meccan"),
        SurahMeta(45, "سُورَةُ الجَاثِيَةِ", 37, "Meccan"), SurahMeta(46, "سُورَةُ الأَحْقَافِ", 35, "Meccan"),
        SurahMeta(47, "سُورَةُ مُحَمَّدٍ", 38, "Medinan"), SurahMeta(48, "سُورَةُ الفَتْحِ", 29, "Medinan"),
        SurahMeta(49, "سُورَةُ الحُجُرَاتِ", 18, "Medinan"), SurahMeta(50, "سُورَةُ ق", 45, "Meccan"),
        SurahMeta(51, "سُورَةُ الذَّارِيَاتِ", 60, "Meccan"), SurahMeta(52, "سُورَةُ الطُّورِ", 49, "Meccan"),
        SurahMeta(53, "سُورَةُ النَّجْمِ", 62, "Meccan"), SurahMeta(54, "سُورَةُ القَمَرِ", 55, "Meccan"),
        SurahMeta(55, "سُورَةُ الرَّحْمَٰن", 78, "Medinan"), SurahMeta(56, "سُورَةُ الوَاقِعَةِ", 96, "Meccan"),
        SurahMeta(57, "سُورَةُ الحَدِيدِ", 29, "Medinan"), SurahMeta(58, "سُورَةُ المُجَادَلَةِ", 22, "Medinan"),
        SurahMeta(59, "سُورَةُ الحَشْرِ", 24, "Medinan"), SurahMeta(60, "سُورَةُ المُمْتَحَنَةِ", 13, "Medinan"),
        SurahMeta(61, "سُورَةُ الصَّفِّ", 14, "Medinan"), SurahMeta(62, "سُورَةُ الجُمُعَةِ", 11, "Medinan"),
        SurahMeta(63, "سُورَةُ المُنَافِقُونَ", 11, "Medinan"), SurahMeta(64, "سُورَةُ التَّغَابُنِ", 18, "Medinan"),
        SurahMeta(65, "سُورَةُ الطَّلَاقِ", 12, "Medinan"), SurahMeta(66, "سُورَةُ التَّحْرِيمِ", 12, "Medinan"),
        SurahMeta(67, "سُورَةُ المُلْكِ", 30, "Meccan"), SurahMeta(68, "سُورَةُ القَلَمِ", 52, "Meccan"),
        SurahMeta(69, "سُورَةُ الحَاقَّةِ", 52, "Meccan"), SurahMeta(70, "سُورَةُ المَعَارِجِ", 44, "Meccan"),
        SurahMeta(71, "سُورَةُ نُوحٍ", 28, "Meccan"), SurahMeta(72, "سُورَةُ الجِنِّ", 28, "Meccan"),
        SurahMeta(73, "سُورَةُ المُزَّمِّلِ", 20, "Meccan"), SurahMeta(74, "سُورَةُ المُدَّثِّرِ", 56, "Meccan"),
        SurahMeta(75, "سُورَةُ القِيَامَةِ", 40, "Meccan"), SurahMeta(76, "سُورَةُ الإِنْسَانِ", 31, "Medinan"),
        SurahMeta(77, "سُورَةُ المُرْسَلَاتِ", 50, "Meccan"), SurahMeta(78, "سُورَةُ النَّبَإِ", 40, "Meccan"),
        SurahMeta(79, "سُورَةُ النَّازِعَاتِ", 46, "Meccan"), SurahMeta(80, "سُورَةُ عَبَسَ", 42, "Meccan"),
        SurahMeta(81, "سُورَةُ التَّكْوِيرِ", 29, "Meccan"), SurahMeta(82, "سُورَةُ الِانْفِطَارِ", 19, "Meccan"),
        SurahMeta(83, "سُورَةُ المُطَفِّفِينَ", 36, "Meccan"), SurahMeta(84, "سُورَةُ الِانْشِقَاقِ", 25, "Meccan"),
        SurahMeta(85, "سُورَةُ البُرُوجِ", 22, "Meccan"), SurahMeta(86, "سُورَةُ الطَّارِقِ", 17, "Meccan"),
        SurahMeta(87, "سُورَةُ الأَعْلَى", 19, "Meccan"), SurahMeta(88, "سُورَةُ الغَاشِيَةِ", 26, "Meccan"),
        SurahMeta(89, "سُورَةُ الفَجْرِ", 30, "Meccan"), SurahMeta(90, "سُورَةُ البَلَدِ", 20, "Meccan"),
        SurahMeta(91, "سُورَةُ الشَّمْسِ", 15, "Meccan"), SurahMeta(92, "سُورَةُ اللَّيْلِ", 21, "Meccan"),
        SurahMeta(93, "سُورَةُ الضُّحَى", 11, "Meccan"), SurahMeta(94, "سُورَةُ الشَّرْحِ", 8, "Meccan"),
        SurahMeta(95, "سُورَةُ التِّينِ", 8, "Meccan"), SurahMeta(96, "سُورَةُ العَلَقِ", 19, "Meccan"),
        SurahMeta(97, "سُورَةُ القَدْرِ", 5, "Meccan"), SurahMeta(98, "سُورَةُ البَيِّنَةِ", 8, "Medinan"),
        SurahMeta(99, "سُورَةُ الزَّلْزَلَةِ", 8, "Medinan"), SurahMeta(100, "سُورَةُ العَادِيَاتِ", 11, "Meccan"),
        SurahMeta(101, "سُورَةُ القَارِعَةِ", 11, "Meccan"), SurahMeta(102, "سُورَةُ التَّكَاثُرِ", 8, "Meccan"),
        SurahMeta(103, "سُورَةُ العَصْرِ", 3, "Meccan"), SurahMeta(104, "سُورَةُ الهُمَزَةِ", 9, "Meccan"),
        SurahMeta(105, "سُورَةُ الفِيلِ", 5, "Meccan"), SurahMeta(106, "سُورَةُ قُرَيْشٍ", 4, "Meccan"),
        SurahMeta(107, "سُورَةُ المَاعُونِ", 7, "Meccan"), SurahMeta(108, "سُورَةُ الكَوْثَرِ", 3, "Meccan"),
        SurahMeta(109, "سُورَةُ الكَافِرُونَ", 6, "Meccan"), SurahMeta(110, "سُورَةُ النَّصْرِ", 3, "Medinan"),
        SurahMeta(111, "سُورَةُ المَسَدِ", 5, "Meccan"), SurahMeta(112, "سُورَةُ الإِخْلَاصِ", 4, "Meccan"),
        SurahMeta(113, "سُورَةُ الفَلَقِ", 5, "Meccan"), SurahMeta(114, "سُورَةُ النَّاسِ", 6, "Meccan")
    )

    private var activeSurah: SurahMeta? = null
    private var activeTafsirSource = "muyassar" // muyassar, saadi, ibnkathir
    private var activeTafsirAyahs: List<TafsirAyah> = emptyList()
    private var activeAyahIdx = 0

    private var activeHadithTab = "nawawi" // nawawi, riyad, bukhari
    private val hadithCache = HashMap<String, List<HadithItem>>()
    private var hadithPage = 0
    private var hadithQuery = ""

    private var activeAdhkarCat = "الصباح"
    private val adhkarProgress = HashMap<String, Int>()

    private var ruqyahPlayer: MediaPlayer? = null
    private var ruqyahPlayingUrl: String = ""

    private val ruqyahTracks = listOf(
        RuqyahTrack("الرقية الشرعية الكاملة", "الشيخ مشاري راشد العفاسي", "https://server8.mp3quran.net/afs/001.mp3", "https://archive.org/download/roqia-alafasy/roqia-alafasy.mp3"),
        RuqyahTrack("الرقية الشرعية (آيات السكينة والشفاء)", "الشيخ عبد الرحمن السديس", "https://server11.mp3quran.net/sds/002.mp3", "https://server11.mp3quran.net/sds/001.mp3"),
        RuqyahTrack("الرقية الشرعية الكاملة (مريحة ومؤثرة)", "الشيخ ماهر المعيقلي", "https://server12.mp3quran.net/maher/002.mp3", "https://server12.mp3quran.net/maher/001.mp3"),
        RuqyahTrack("سورة البقرة كاملة (بركة وحصن للبيت)", "الشيخ مشاري راشد العفاسي", "https://server8.mp3quran.net/afs/002.mp3", "https://server12.mp3quran.net/maher/002.mp3"),
        RuqyahTrack("المعوذتان وسورة الإخلاص وآية الكرسي", "الشيخ ماهر المعيقلي", "https://server12.mp3quran.net/maher/112.mp3", "https://server12.mp3quran.net/maher/113.mp3"),
        RuqyahTrack("سورة الفلق وسورة الناس للحفظ", "الشيخ عبد الرحمن السديس", "https://server11.mp3quran.net/sds/114.mp3", "https://server11.mp3quran.net/sds/113.mp3")
    )

    private val ruqyahVerses: List<Pair<String, String>> = listOf(
        "سورة الفاتحة (٧ مرات)" to "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ۝ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ.",
        "آية الكرسي (البقرة: ٢٥٥)" to "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.",
        "خواتيم سورة البقرة (٢٨٥–٢٨٦)" to "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ... لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا...",
        "سورة الإخلاص (٣ مرات)" to "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ.",
        "سورة الفلق (٣ مرات)" to "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ.",
        "سورة الناس (٣ مرات)" to "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ.",
        "أدعية الرقية النبوية" to "أَذْهِبِ الْبَأْسَ رَبَّ النَّاسِ، اشْفِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.\nبِسْمِ اللَّهِ أَرْقِيكَ، مِنْ كُلِّ شَيْءٍ يُؤْذِيكَ، مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ، اللَّهُ يَشْفِيكَ، بِسْمِ اللَّهِ أَرْقِيكَ."
    )

    private val adhkarList: List<AdhkarEntry> = listOf(
        // الصباح
        AdhkarEntry("الصباح", "آية الكرسي: اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ...", 1, "حفظ من الشرور حتى المساء"),
        AdhkarEntry("الصباح", "سُورَةُ الإِخْلَاصِ وَالفَلَقِ وَالنَّاسِ.", 3, "تكفيه من كل شيء"),
        AdhkarEntry("الصباح", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.", 1, "شكر وتوكل مع مطلع الفجر"),
        AdhkarEntry("الصباح", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", 3, "لم يضره شيء بإذن الله"),
        AdhkarEntry("الصباح", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.", 3, "حقّ على الله أن يرضيه"),
        AdhkarEntry("الصباح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.", 100, "تحطّ خطاياه وإن كانت مثل زبد البحر"),
        AdhkarEntry("الصباح", "سَيِّدُ الِاسْتِغْفَارِ: اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ...", 1, "من قالها موقناً كان من أهل الجنة"),
        // المساء
        AdhkarEntry("المساء", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.", 1, "تسبيح وتفويض مع حلول المساء"),
        AdhkarEntry("المساء", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.", 3, "تحصين عظيم بالمساء"),
        AdhkarEntry("المساء", "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.", 7, "كفاه الله ما أهمه"),
        AdhkarEntry("المساء", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ.", 1, "سؤال العافية الشاملة"),
        AdhkarEntry("المساء", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.", 1, "تفويض الأمر لله تعالى"),
        // بعد الصلاة
        AdhkarEntry("بعد الصلاة", "أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ. اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ.", 1, "سنة نبوية عقب السلام"),
        AdhkarEntry("بعد الصلاة", "سُبْحَانَ اللَّهِ.", 33, "من التسبيحات الختامية"),
        AdhkarEntry("بعد الصلاة", "الْحَمْدُ لِلَّهِ.", 33, "من التسبيحات الختامية"),
        AdhkarEntry("بعد الصلاة", "اللَّهُ أَكْبَرُ.", 33, "تمام المئة بقول لا إله إلا الله وحده..."),
        AdhkarEntry("بعد الصلاة", "آيَةُ الكُرْسِيِّ دُبُرَ كُلِّ صَلَاةٍ مَكْتُوبَةٍ.", 1, "لم يمنعه من دخول الجنة إلا أن يموت"),
        // النوم
        AdhkarEntry("النوم", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.", 1, "ذكر عند وضع الرأس على الوسادة"),
        AdhkarEntry("النوم", "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.", 3, "سنة عند النوم على الشق الأيمن"),
        AdhkarEntry("النوم", "سُبْحَانَ اللَّهِ (٣٣) — الْحَمْدُ لِلَّهِ (٣٣) — اللَّهُ أَكْبَرُ (٣٤).", 1, "خير للمرء من خادم"),
        // الاستيقاظ
        AdhkarEntry("الاستيقاظ", "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.", 1, "شكر الله على نعمة يوم جديد"),
        AdhkarEntry("الاستيقاظ", "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي وَرَدَّ عَلَيَّ رُوحِي وَأَذِنَ لِي بِذِكْرِهِ.", 1, "دعاء الصباح الأول"),
        // الطعام والمنزل
        AdhkarEntry("اليومية", "قبل الطعام: بِسْمِ اللَّهِ. وإذا نسي أوله: بِسْمِ اللَّهِ أَوَّلَهُ وَآخِرَهُ.", 1, "بركة في الرزق"),
        AdhkarEntry("اليومية", "بعد الطعام: الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.", 1, "مغفرة الذنوب"),
        AdhkarEntry("اليومية", "عند الخروج من المنزل: بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.", 1, "يُقال: هُديتَ وكُفيتَ ووُقيتَ"),
        AdhkarEntry("اليومية", "عند الدخول للمنزل: بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى رَبِّنَا تَوَكَّلْنَا.", 1, "بركة وسلام لأهل البيت")
    )

    private val curatedRiyad = listOf(
        HadithItem(1, "«مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ».", "رياض الصالحين · رواه مسلم", "فضل طلب العلم النافع وتيسير سبل الخير."),
        HadithItem(2, "«الْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ، وَبِكُلِّ خَطْوَةٍ تَمْشِيهَا إِلَى الصَّلَاةِ صَدَقَةٌ».", "رياض الصالحين · متفق عليه", "أبواب الخير ميسّرة في القول الحسن."),
        HadithItem(3, "«يَسِّرُوا وَلَا تُعَسِّرُوا، وَبَشِّرُوا وَلَا تُنَفِّرُوا».", "رياض الصالحين · متفق عليه", "منهج الرفق والتبشير."),
        HadithItem(4, "«تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ».", "رياض الصالحين · رواه الترمذي", "البشاشة وحسن اللقاء من أسباب الألفة."),
        HadithItem(5, "«مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلَّا عِزًّا».", "رياض الصالحين · رواه مسلم", "الصدقة والعفو تزيد البركة والرفعة.")
    )

    private val curatedBukhari = listOf(
        HadithItem(1, "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى».", "صحيح البخاري ومسلم", "إخلاص النية أساس قبول كل طاعة."),
        HadithItem(2, "«خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ».", "صحيح البخاري", "شرف أهل القرآن وتعلمه وتعليمه."),
        HadithItem(3, "«الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ».", "صحيح البخاري ومسلم", "حفظ اللسان وكف الأذى."),
        HadithItem(4, "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ».", "صحيح البخاري ومسلم", "ذكر يسير عظيم الأجر."),
        HadithItem(5, "«أَحَبُّ الْأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ».", "صحيح البخاري ومسلم", "الاستمرار على القليل أفضل من الانقطاع.")
    )

    private val divineNames99: List<DivineName> = listOf(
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
        DivineName(99, "الصبور", "الذي لا يعجل في العقوبة ويحلم عن عباده")
    )

    /** Golden geometric Islamic corner ornaments rendered natively via Canvas (ZERO bitmaps/assets). */
    private class IslamicFrameView(context: Context) : View(context) {
        private val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 255, 213, 79)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        private val faintGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 255, 213, 79)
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

            val s = 44f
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
                // 8-point geometric star diamond
                val rx = cx + dx * 22f
                val ry = cy + dy * 22f
                canvas.drawRect(rx - 5f, ry - 5f, rx + 5f, ry + 5f, faintGold)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        try { tts = TextToSpeech(this, this) } catch (_: Throwable) { }
        buildShell()
        showHub()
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
                ttsBtn.text = "🔊 استمع"
                return
            }
            val clean = text.replace(Regex("[۝ۚۖۗۙۘ«»]"), " ").take(900)
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "islamic_${System.currentTimeMillis()}")
            isSpeaking = true
            ttsBtn.text = "⏹ إيقاف"
        } catch (_: Throwable) { }
    }

    private fun stopSpeech() {
        try { tts?.stop() } catch (_: Throwable) { }
        isSpeaking = false
        if (::ttsBtn.isInitialized) ttsBtn.text = "🔊 استمع"
    }

    override fun onDestroy() {
        stopRuqyah()
        stopSpeech()
        try { tts?.shutdown() } catch (_: Throwable) { }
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

    private fun bgGradient(c1: Int, c2: Int, radiusDp: Int = 18, stroke: Int = 0x44FFD54F, strokeDp: Int = 1): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply {
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), stroke)
        }
    }

    private fun styleFocusable(v: View, c1: Int, c2: Int, f1: Int, f2: Int, radiusDp: Int = 18, stroke: Int = Color.parseColor("#FFD54F")) {
        v.isFocusable = true
        v.background = bgGradient(c1, c2, radiusDp, 0x44FFD54F, 1)
        v.setOnFocusChangeListener { view, hasFocus ->
            view.background = if (hasFocus) bgGradient(f1, f2, radiusDp, stroke, 3) else bgGradient(c1, c2, radiusDp, 0x44FFD54F, 1)
            view.animate().scaleX(if (hasFocus) 1.03f else 1f).scaleY(if (hasFocus) 1.03f else 1f).setDuration(110).start()
        }
    }

    private fun makeSearchBox(hintText: String, initial: String = "", onChange: (String) -> Unit): EditText {
        return EditText(this).apply {
            hint = hintText
            setText(initial)
            setTextColor(Color.WHITE)
            setHintTextColor(0x99FFE082.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(dp(16), dp(9), dp(16), dp(9))
            background = bgGradient(Color.parseColor("#08241C"), Color.parseColor("#051712"), 14, 0x77FFD54F, 1)
            setOnFocusChangeListener { v, f ->
                v.background = bgGradient(
                    if (f) Color.parseColor("#113D30") else Color.parseColor("#08241C"),
                    Color.parseColor("#051712"), 14,
                    if (f) Color.parseColor("#FFD54F") else 0x77FFD54F,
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
                intArrayOf(
                    Color.parseColor("#031610"),
                    Color.parseColor("#0A3124"),
                    Color.parseColor("#051A16")
                )
            )
        }
        // Decorative golden geometric frame
        rootFrame.addView(IslamicFrameView(this), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(30), dp(22), dp(30), dp(20))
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
            text = "🕌 المكتبة الإسلامية الملكية"
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22.5f)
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
            setTextColor(Color.parseColor("#FFE082"))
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
                topMargin = dp(12)
            }
        }
        col.addView(contentHost)

        rootFrame.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(rootFrame)
    }

    private fun handleBack() {
        stopSpeech()
        when (currentSection) {
            Section.HUB -> finish()
            Section.TAFSIR_SURAH -> showTafsirIndex()
            else -> showHub()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = handleBack()

    private fun brighten(color: Int): Int = Color.rgb(
        (Color.red(color) * 1.28f).toInt().coerceAtMost(255),
        (Color.green(color) * 1.28f).toInt().coerceAtMost(255),
        (Color.blue(color) * 1.28f).toInt().coerceAtMost(255)
    )

    private var lastHubCardIdx = 0
    private var lastSurahNumber = 0

    private fun showHub() {
        currentSection = Section.HUB
        backBtn.text = "↩ خروج"
        headerTitleTv.text = "🕌 المكتبة الإسلامية الملكية"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        wrap.addView(TextView(this).apply {
            text = "موسوعة القرآن والتفسير والحديث والأذكار والرقية الشرعية — 100% محلية وسحابية سريعة"
            setTextColor(Color.parseColor("#B2DFDB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(14))
        })

        val items = listOf(
            HubItem("📖", "التفسير الكامل (١١٤ سورة)", "الميسّر • السعدي • ابن كثير مع بحث وحفظ محلي", Color.parseColor("#0D523B"), Color.parseColor("#062B1F")) { showTafsirIndex() },
            HubItem("📜", "موسوعة الحديث الشريف", "الأربعون النووية • رياض الصالحين • صحيح البخاري", Color.parseColor("#1D4E6B"), Color.parseColor("#0E293B")) { showHadith() },
            HubItem("🤲", "حصن المسلم والأذكار", "أذكار الصباح والمساء والنوم بعداد تفاعلي", Color.parseColor("#155E54"), Color.parseColor("#08332D")) { showAdhkar() },
            HubItem("🎧", "الرقية الشرعية (نص + صوت)", "الآيات كاملة مكتوبة + العفاسي والسديس والمعيقلي", Color.parseColor("#5C4312"), Color.parseColor("#302208")) { showRuqyah() },
            HubItem("✨", "أسماء الله الحسنى والسبحة", "٩٩ اسماً بالشرح + سبحة إلكترونية محفوظة", Color.parseColor("#47265A"), Color.parseColor("#241130")) { showNamesAndTasbeeh() }
        )

        var first: View? = null
        var restoreView: View? = null
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER }
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER }

        items.forEachIndexed { idx, item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(18), dp(18), dp(18))
                styleFocusable(this, item.c1, item.c2, brighten(item.c1), brighten(item.c2), 22)
                setOnClickListener {
                    lastHubCardIdx = idx
                    item.action()
                }
            }
            card.addView(TextView(this).apply {
                text = item.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 36f)
                gravity = Gravity.CENTER
            })
            card.addView(TextView(this).apply {
                text = item.title
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19.5f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(5))
            })
            card.addView(TextView(this).apply {
                text = item.desc
                setTextColor(Color.parseColor("#E0F2F1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                gravity = Gravity.CENTER
                maxLines = 2
            })
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                setMargins(dp(8), dp(7), dp(8), dp(7))
            }
            if (idx < 3) row1.addView(card, lp) else row2.addView(card, lp)
            if (first == null) first = card
            if (idx == lastHubCardIdx) restoreView = card
        }
        wrap.addView(row1, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        wrap.addView(row2, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val target = restoreView ?: first
        target?.post { target.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 1. CLOUD TAFSIR (114 SURAHS INSTANT + QURANENC / ALQURAN / QURAN.COM + CACHE)
    // ------------------------------------------------------------------
    private fun showTafsirIndex() {
        currentSection = Section.TAFSIR_INDEX
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📖 التفسير الكامل (١١٤ سورة)"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        listOf("muyassar" to "التفسير الميسّر", "saadi" to "تفسير السعدي", "ibnkathir" to "تفسير ابن كثير").forEach { (id, lbl) ->
            val act = activeTafsirSource == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(16), dp(8), dp(16), dp(8))
                styleFocusable(
                    this,
                    if (act) Color.parseColor("#FFD54F") else Color.parseColor("#134235"),
                    if (act) Color.parseColor("#FFC107") else Color.parseColor("#0B2A22"),
                    Color.parseColor("#FFE082"), Color.parseColor("#FFB300"), 14
                )
                setOnClickListener { activeTafsirSource = id; showTafsirIndex() }
            }
            topBar.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }

        val gridHost = FrameLayout(this)
        val searchBox = makeSearchBox("🔍 ابحث باسم السورة أو رقمها...") { q ->
            val clean = normalizeAr(q)
            val filtered = if (clean.isBlank()) localSurahs114 else localSurahs114.filter {
                normalizeAr(it.name).contains(clean) || it.number.toString() == clean
            }
            gridHost.removeAllViews()
            fillSurahGrid(gridHost, filtered)
        }
        topBar.addView(searchBox, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(topBar)
        root.addView(gridHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        fillSurahGrid(gridHost, localSurahs114)
    }

    private fun fillSurahGrid(host: FrameLayout, list: List<SurahMeta>) {
        val sv = ScrollView(this)
        val grid = GridLayout(this).apply {
            columnCount = 4
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(2), dp(4), dp(2), dp(20))
        }
        var first: View? = null
        var restoreView: View? = null
        list.forEach { s ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(9), dp(10), dp(9))
                styleFocusable(this, Color.parseColor("#0D3B2E"), Color.parseColor("#07221B"), Color.parseColor("#186A53"), Color.parseColor("#0E4A37"), 14)
                setOnClickListener {
                    lastSurahNumber = s.number
                    openSurahTafsir(s)
                }
            }
            card.addView(TextView(this).apply {
                text = "${s.number}. ${s.name}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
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
                width = 0
                height = dp(72)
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
        ttsBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        contentHost.addView(TextView(this).apply {
            text = "⏳ جارٍ تحميل آيات ${surah.name} وتفسير $srcTitle..."
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            gravity = Gravity.CENTER
        }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        io.execute {
            val loaded = fetchSurahTafsirCached(surah.number, activeTafsirSource)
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

        ttsBtn.setOnClickListener { speakText("${a.text}. التفسير: ${a.tafsir}") }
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
            setOnClickListener { stopSpeech(); if (activeAyahIdx > 0) { activeAyahIdx--; renderCurrentTafsirAyah() } }
        }
        val nextBtn = TextView(this).apply {
            text = "الآية التالية ▶"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(18), dp(8), dp(18), dp(8))
            styleFocusable(this, Color.parseColor("#134235"), Color.parseColor("#0B2A22"), Color.parseColor("#1E6B55"), Color.parseColor("#124738"), 14)
            setOnClickListener { stopSpeech(); if (activeAyahIdx < ayahs.lastIndex) { activeAyahIdx++; renderCurrentTafsirAyah() } }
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
            setPadding(dp(24), dp(22), dp(24), dp(24))
            background = bgGradient(0xDD0A2E23.toInt(), 0xEE051A14.toInt(), 20, (0x88FFD54FL).toInt(), 2)
        }
        body.addView(TextView(this).apply {
            text = "﴿${a.text}﴾ (${a.number})"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp(23f))
            setLineSpacing(dp(10).toFloat(), 1.2f)
            setPadding(0, 0, 0, dp(14))
        })
        body.addView(View(this).apply { setBackgroundColor(0x55FFD54F) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { bottomMargin = dp(14) })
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

    private fun fetchSurahTafsirCached(surahNum: Int, source: String): List<TafsirAyah> {
        val tafsirCacheDir = File(cacheDir, "tafsir_v2").apply { mkdirs() }
        val cacheFile = File(tafsirCacheDir, "${source}_$surahNum.json")
        if (cacheFile.exists() && cacheFile.length() > 30L) {
            try {
                val arr = JSONArray(cacheFile.readText(Charsets.UTF_8))
                val out = mutableListOf<TafsirAyah>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    out.add(TafsirAyah(o.optInt("n"), o.optString("a"), o.optString("t")))
                }
                if (out.isNotEmpty()) return out
            } catch (_: Throwable) { }
        }

        val fetched = fetchSurahTafsirRemote(surahNum, source)
        if (fetched.isNotEmpty()) {
            try {
                val arr = JSONArray()
                fetched.forEach {
                    arr.put(JSONObject().apply { put("n", it.number); put("a", it.text); put("t", it.tafsir) })
                }
                cacheFile.writeText(arr.toString(), Charsets.UTF_8)
            } catch (_: Throwable) { }
        }
        return fetched
    }

    private fun fetchSurahTafsirRemote(surahNum: Int, source: String): List<TafsirAyah> {
        // 1) Primary for Muyassar: QuranEnc API (fast, authoritative, clean Arabic)
        if (source == "muyassar") {
            try {
                val body = httpGet("https://quranenc.com/api/v1/translation/sura/arabic_moyassar/$surahNum", 9000)
                if (body.isNotBlank()) {
                    val res = JSONObject(body).optJSONArray("result")
                    if (res != null && res.length() > 0) {
                        val out = mutableListOf<TafsirAyah>()
                        for (i in 0 until res.length()) {
                            val o = res.optJSONObject(i) ?: continue
                            out.add(
                                TafsirAyah(
                                    number = o.optString("aya", (i + 1).toString()).toIntOrNull() ?: (i + 1),
                                    text = o.optString("arabic_text", ""),
                                    tafsir = o.optString("translation", "")
                                )
                            )
                        }
                        if (out.isNotEmpty()) return out
                    }
                }
            } catch (_: Throwable) { }
        }

        // 2) Fallback / Base Uthmani text from AlQuran Cloud
        val out = mutableListOf<TafsirAyah>()
        val ayahsText = mutableMapOf<Int, String>()
        try {
            val edition = if (source == "ibnkathir") "ar.jalalayn" else "ar.muyassar"
            val body = httpGet("https://api.alquran.cloud/v1/surah/$surahNum/editions/quran-uthmani,$edition", 11000)
            if (body.isNotBlank()) {
                val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
                val uth = data.optJSONObject(0)?.optJSONArray("ayahs") ?: JSONArray()
                val taf = data.optJSONObject(1)?.optJSONArray("ayahs") ?: JSONArray()
                for (i in 0 until uth.length()) {
                    val ao = uth.optJSONObject(i) ?: continue
                    val num = ao.optInt("numberInSurah", i + 1)
                    val txt = ao.optString("text", "")
                    ayahsText[num] = txt
                    out.add(TafsirAyah(num, txt, taf.optJSONObject(i)?.optString("text", "").orEmpty()))
                }
            }
        } catch (_: Throwable) { }

        // 3) Enrich Saadi (91), Ibn Kathir (14), Muyassar (16) via Quran.com API v4
        val quranComId = when (source) {
            "saadi" -> 91
            "ibnkathir" -> 14
            else -> 16
        }
        try {
            val body = httpGet("https://api.quran.com/api/v4/tafsirs/$quranComId/by_chapter/$surahNum?per_page=300", 11000)
            if (body.isNotBlank()) {
                val arr = JSONObject(body).optJSONArray("tafsirs") ?: JSONArray()
                if (arr.length() > 0 && ayahsText.isNotEmpty()) {
                    val byNum = mutableMapOf<Int, String>()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val vNum = o.optString("verse_key", "").substringAfter(":").toIntOrNull() ?: (i + 1)
                        val plain = Html.fromHtml(o.optString("text", "")).toString().trim()
                        if (plain.isNotBlank()) byNum[vNum] = plain
                    }
                    if (byNum.isNotEmpty()) return out.map { it.copy(tafsir = byNum[it.number] ?: it.tafsir) }
                }
            }
        } catch (_: Throwable) { }
        return out
    }

    // ------------------------------------------------------------------
    // 2. HUGE HADITH ENCYCLOPEDIA (NAWAWI + RIYAD + BUKHARI + SEARCH + PAGING)
    // ------------------------------------------------------------------
    private fun showHadith() {
        currentSection = Section.HADITH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "📜 موسوعة الحديث الشريف"
        fontBtn.visibility = View.VISIBLE
        ttsBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        listOf("nawawi" to "الأربعون النووية", "riyad" to "رياض الصالحين", "bukhari" to "صحيح البخاري").forEach { (id, lbl) ->
            val act = activeHadithTab == id
            val chip = TextView(this).apply {
                text = lbl
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(15), dp(8), dp(15), dp(8))
                styleFocusable(
                    this,
                    if (act) Color.parseColor("#FFD54F") else Color.parseColor("#1D4E6B"),
                    if (act) Color.parseColor("#FFC107") else Color.parseColor("#0E293B"),
                    Color.parseColor("#FFE082"), Color.parseColor("#FFB300"), 14
                )
                setOnClickListener {
                    activeHadithTab = id
                    hadithPage = 0
                    showHadith()
                }
            }
            topBar.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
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
        if (cached != null && cached.isNotEmpty()) {
            renderHadithList(listHost, cached)
            return
        }

        listHost.addView(TextView(this).apply {
            text = "⏳ جارٍ تحميل الموسوعة من السحابة..."
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            gravity = Gravity.CENTER
        }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val tabNow = activeHadithTab
        io.execute {
            val loaded = fetchHadithEdition(tabNow)
            handler.post {
                if (isFinishing || currentSection != Section.HADITH || activeHadithTab != tabNow) return@post
                hadithCache[tabNow] = loaded
                renderHadithList(listHost, loaded)
            }
        }
    }

    private fun fetchHadithEdition(tab: String): List<HadithItem> {
        val (url, srcLabel) = when (tab) {
            "riyad" -> "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-riyadussalihin.min.json" to "رياض الصالحين"
            "bukhari" -> "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.min.json" to "صحيح البخاري"
            else -> "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-nawawi.min.json" to "الأربعون النووية"
        }
        val cacheFile = File(File(cacheDir, "hadith_v2").apply { mkdirs() }, "$tab.json")
        val raw = try {
            if (cacheFile.exists() && cacheFile.length() > 500L) cacheFile.readText(Charsets.UTF_8)
            else httpGet(url, 15000).also { if (it.length > 500) cacheFile.writeText(it, Charsets.UTF_8) }
        } catch (_: Throwable) { "" }

        if (raw.isNotBlank()) {
            try {
                val arr = JSONObject(raw).optJSONArray("hadiths") ?: JSONArray()
                val out = mutableListOf<HadithItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val t = o.optString("text", "").trim()
                    if (t.length < 10) continue
                    val num = o.optInt("hadithnumber", i + 1)
                    out.add(HadithItem(num, t, "$srcLabel · حديث $num", ""))
                }
                if (out.isNotEmpty()) return out
            } catch (_: Throwable) { }
        }
        return when (tab) {
            "riyad" -> curatedRiyad
            "bukhari" -> curatedBukhari
            else -> curatedRiyad
        }
    }

    private fun renderHadithList(host: FrameLayout, fullList: List<HadithItem>) {
        host.removeAllViews()
        val normQ = normalizeAr(hadithQuery)
        val filtered = if (normQ.isBlank()) fullList else fullList.filter {
            normalizeAr(it.text).contains(normQ) || it.number.toString() == normQ
        }
        if (filtered.isEmpty()) {
            host.addView(TextView(this).apply {
                text = "لا توجد أحاديث مطابقة لكلمة البحث."
                setTextColor(Color.parseColor("#FFE082"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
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
                text = h.source
                setTextColor(Color.parseColor("#FFD54F"))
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

        // Pagination footer
        val pager = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, dp(6), 0, 0)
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
            setTextColor(Color.parseColor("#FFE082"))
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
        pager.addView(prevP)
        pager.addView(infoP)
        pager.addView(nextP)
        col.addView(pager)

        host.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ttsBtn.setOnClickListener { speakText(slice.firstOrNull()?.text.orEmpty()) }
        firstCard?.post { firstCard?.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 3. HISN AL-MUSLIM & DAILY ADHKAR WITH INTERACTIVE D-PAD COUNTER
    // ------------------------------------------------------------------
    private fun showAdhkar() {
        currentSection = Section.ADHKAR
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🤲 حصن المسلم وأذكار اليوم والليلة"
        fontBtn.visibility = View.VISIBLE
        ttsBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val cats = listOf("الصباح", "المساء", "بعد الصلاة", "النوم", "الاستيقاظ", "اليومية")
        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(10))
        }
        cats.forEach { c ->
            val act = activeAdhkarCat == c
            val chip = TextView(this).apply {
                text = c
                setTextColor(if (act) Color.rgb(15, 23, 42) else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(16), dp(8), dp(16), dp(8))
                styleFocusable(
                    this,
                    if (act) Color.parseColor("#FFD54F") else Color.parseColor("#155E54"),
                    if (act) Color.parseColor("#FFC107") else Color.parseColor("#08332D"),
                    Color.parseColor("#FFE082"), Color.parseColor("#FFB300"), 14
                )
                setOnClickListener { activeAdhkarCat = c; showAdhkar() }
            }
            tabRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(7) })
        }
        root.addView(tabRow)

        val sv = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, 0, 0, dp(16)) }
        val shown = adhkarList.filter { it.category == activeAdhkarCat }
        var first: View? = null

        shown.forEachIndexed { idx, entry ->
            val key = "${entry.category}_$idx"
            val done = adhkarProgress[key] ?: 0
            val complete = done >= entry.target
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
                text = if (complete) "✓ ${entry.target}/${entry.target}" else "$done / ${entry.target}"
                setTextColor(if (complete) Color.parseColor("#86EFAC") else Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                minWidth = dp(92)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = bgGradient(0x44000000, 0x66000000, 12, 0x66FFD54F, 1)
            }
            card.setOnClickListener {
                val cur = (adhkarProgress[key] ?: 0) + 1
                adhkarProgress[key] = if (cur > entry.target) 0 else cur
                val now = adhkarProgress[key] ?: 0
                val isDone = now >= entry.target
                countTv.text = if (isDone) "✓ ${entry.target}/${entry.target}" else "$now / ${entry.target}"
                countTv.setTextColor(if (isDone) Color.parseColor("#86EFAC") else Color.parseColor("#FFD54F"))
                if (now == 1) speakText(entry.text)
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
    // 4. RUQYAH (READABLE VERSES + ONLINE AUDIO)
    // ------------------------------------------------------------------
    private fun showRuqyah() {
        currentSection = Section.RUQYAH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "🎧 الرقية الشرعية (مقروءة وصوتية)"
        fontBtn.visibility = View.VISIBLE
        ttsBtn.visibility = View.VISIBLE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        // Right column: audio tracks
        val audioCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, 0, dp(10), 0) }
        val statusTv = TextView(this).apply {
            text = if (ruqyahPlayingUrl.isNotBlank()) "▶ قيد التشغيل..." else "اختر قارئاً للاستماع أونلاين"
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        }
        audioCol.addView(statusTv)
        val audioSv = ScrollView(this)
        val audioList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        var first: View? = null
        ruqyahTracks.forEach { tr ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                styleFocusable(this, Color.parseColor("#47340D"), Color.parseColor("#2A1E06"), Color.parseColor("#7A5816"), Color.parseColor("#4A350B"), 14)
                setOnClickListener {
                    playRuqyah(tr, statusTv)
                }
            }
            card.addView(TextView(this).apply { text = "🎧 ${tr.title}"; setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f); typeface = Typeface.DEFAULT_BOLD })
            card.addView(TextView(this).apply { text = tr.reciter; setTextColor(Color.parseColor("#FFE082")); setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f) })
            audioList.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
            if (first == null) first = card
        }
        audioList.addView(TextView(this).apply {
            text = "⏹ إيقاف الصوت"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(10))
            styleFocusable(this, Color.parseColor("#7F1D1D"), Color.parseColor("#450A0A"), Color.parseColor("#B91C1C"), Color.parseColor("#7F1D1D"), 14)
            setOnClickListener { stopRuqyah(); statusTv.text = "تم إيقاف التشغيل" }
        })
        audioSv.addView(audioList)
        audioCol.addView(audioSv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Left column: readable Ruqyah verses
        val textSv = ScrollView(this)
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(18), dp(16), dp(18), dp(20))
            background = bgGradient(0xDD0A2E23.toInt(), 0xEE051A14.toInt(), 18, 0x66FFD54F, 1)
        }
        ruqyahVerses.forEach { (hdr, verse) ->
            textCol.addView(TextView(this).apply {
                text = hdr
                setTextColor(Color.parseColor("#FFD54F"))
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
        ttsBtn.setOnClickListener { speakText(ruqyahVerses.joinToString(". ") { it.second }) }
        first?.post { first?.requestFocus() }
    }

    private fun playRuqyah(tr: RuqyahTrack, statusTv: TextView) {
        stopRuqyah()
        statusTv.text = "⏳ جارٍ تشغيل: ${tr.reciter}..."
        io.execute {
            val urls = listOf(tr.url, tr.fallbackUrl)
            var started = false
            for (u in urls) {
                try {
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        setDataSource(u)
                        setOnPreparedListener {
                            it.start()
                            handler.post { statusTv.text = "▶ ${tr.title} — ${tr.reciter}" }
                        }
                        setOnErrorListener { _, _, _ ->
                            handler.post { statusTv.text = "تعذّر تشغيل هذا الرابط — جرّب قارئاً آخر" }
                            true
                        }
                        prepareAsync()
                    }
                    ruqyahPlayer = mp
                    ruqyahPlayingUrl = u
                    started = true
                    break
                } catch (_: Throwable) { }
            }
            if (!started) handler.post { statusTv.text = "تعذّر الاتصال بخادم الصوت حالياً" }
        }
    }

    private fun stopRuqyah() {
        try { ruqyahPlayer?.stop() } catch (_: Throwable) { }
        try { ruqyahPlayer?.release() } catch (_: Throwable) { }
        ruqyahPlayer = null
        ruqyahPlayingUrl = ""
    }

    // ------------------------------------------------------------------
    // 5. 99 NAMES OF ALLAH + SMART ELECTRONIC TASBEEH (SAVED TOTAL)
    // ------------------------------------------------------------------
    private fun showNamesAndTasbeeh() {
        currentSection = Section.NAMES_TASBEEH
        backBtn.text = "↩ المكتبة"
        headerTitleTv.text = "✨ أسماء الله الحسنى الـ ٩٩ والسبحة الذكية"
        fontBtn.visibility = View.GONE
        ttsBtn.visibility = View.GONE
        contentHost.removeAllViews()

        val root = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        // Left/Side: Electronic Tasbeeh
        var total = prefs.getInt("tasbeeh_total", 0)
        var session = 0
        val dhikrs = listOf("سبحان الله", "الحمد لله", "الله أكبر", "لا إله إلا الله", "أستغفر الله")
        var dhikrIdx = 0

        val tasbeehCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = bgGradient(Color.parseColor("#3B1F4D"), Color.parseColor("#1D0E29"), 22, (0x99FFD54FL).toInt(), 2)
        }
        val dhikrTv = TextView(this).apply {
            text = dhikrs[dhikrIdx]
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val countTv = TextView(this).apply {
            text = "$session"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 52f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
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
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(14), dp(22), dp(14))
            styleFocusable(this, Color.parseColor("#FFD54F"), Color.parseColor("#F59E0B"), Color.parseColor("#FFF08A"), Color.parseColor("#FBBF24"), 18)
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
        tasbeehCard.addView(dhikrTv)
        tasbeehCard.addView(countTv)
        tasbeehCard.addView(totalTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) })
        tasbeehCard.addView(tapBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })
        tasbeehCard.addView(switchBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Right/Main: 99 Names with instant search
        val namesCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(0, 0, dp(12), 0) }
        val gridHost = FrameLayout(this)
        fun renderNames(query: String) {
            gridHost.removeAllViews()
            val q = normalizeAr(query)
            val list = if (q.isBlank()) divineNames99 else divineNames99.filter {
                normalizeAr(it.name).contains(q) || normalizeAr(it.meaning).contains(q)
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
                c.addView(TextView(this).apply { text = "${dn.num}. ${dn.name}"; setTextColor(Color.parseColor("#FFD54F")); setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER })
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

    private fun httpGet(urlStr: String, timeoutMs: Int): String {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "WaelTVLauncherIslamic/1.0")
            }
            if (conn.responseCode in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } else ""
        } finally {
            conn?.disconnect()
        }
    }

    private fun normalizeAr(s: String): String = s
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640\\u0671]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ة', 'ه').replace('ى', 'ي')
        .trim().lowercase(Locale.ROOT)
}
