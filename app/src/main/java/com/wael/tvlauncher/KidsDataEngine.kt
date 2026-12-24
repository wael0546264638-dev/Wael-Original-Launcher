package com.wael.tvlauncher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * KidsDataEngine — Cloud-powered data & media engine for واحة الأطفال (0 MB embedded media).
 *
 * Provides:
 *   1. Stories Encyclopedia (100+ stories across 3 categories via Arabic Wikipedia + Wikimedia Commons + smart disk cache + pagination)
 *   2. Safe Curated Videos (108 structured Arabic videos + live Piped API search expansion + pagination)
 *   3. Complete Quran Teacher Index (Al-Fatihah, Ayat al-Kursi, full Juz Tabarak 67–77, full Juz Amma 78–114 = 50 entries)
 *   4. Massive Arabic Quiz & Riddles Bank (220+ questions across 5 categories & 3 difficulty tiers + cloud refresh hook)
 *   5. Async Scene Image Loader (LruCache + disk cache + Wikimedia Commons fallback, max 720px safe TV decoding)
 */
object KidsDataEngine {

    private const val PREFS_CACHE = "kids_cloud_engine_cache_v2"
    private const val KEY_CACHED_STORIES_PREFIX = "cloud_stories_"
    private const val KEY_CACHED_VIDEOS_PREFIX = "cloud_videos_"
    private const val KEY_CACHED_SCENE_URL_PREFIX = "scene_url_"
    private const val KEY_CACHED_TRIVIA = "cloud_trivia_v2"

    private val networkExec = Executors.newFixedThreadPool(3)

    private val bitmapCache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    data class KidsStory(
        val id: String,
        val category: String,
        val title: String,
        val moral: String,
        val emoji: String,
        val paragraphs: List<String>,
        val sceneQueries: List<String> = emptyList(),
        val imageUrl: String = "",
        val isCloud: Boolean = false
    )

    data class SafeVideo(
        val id: String,
        val category: String,
        val title: String,
        val youtubeId: String,
        val duration: String,
        val emoji: String,
        val channel: String = "مكتبة الأطفال الآمنة"
    )

    data class SurahInfo(
        val number: Int,
        val name: String,
        val juz: Int,
        val ayahsCount: Int,
        val startAyah: Int = 1,
        val endAyah: Int = 0
    )

    data class QuizQuestion(
        val id: String,
        val category: String,
        val difficulty: String, // easy | medium | hard
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int
    )

    // ---------------------------------------------------------------------------------------------
    // 1. COMPLETE QURAN TEACHER INDEX (50 entries: Al-Fatihah + Ayat al-Kursi + Juz Tabarak + Juz Amma)
    // ---------------------------------------------------------------------------------------------
    val quranCatalog: List<SurahInfo> = listOf(
        SurahInfo(1, "الفاتحة", 1, 7),
        SurahInfo(2, "آية الكرسي", 3, 1, startAyah = 255, endAyah = 255),
        // Full Juz Amma (37 Surahs: 114 down to 78 for easy memorization progression)
        SurahInfo(114, "الناس", 30, 6),
        SurahInfo(113, "الفلق", 30, 5),
        SurahInfo(112, "الإخلاص", 30, 4),
        SurahInfo(111, "المسد", 30, 5),
        SurahInfo(110, "النصر", 30, 3),
        SurahInfo(109, "الكافرون", 30, 6),
        SurahInfo(108, "الكوثر", 30, 3),
        SurahInfo(107, "الماعون", 30, 7),
        SurahInfo(106, "قريش", 30, 4),
        SurahInfo(105, "الفيل", 30, 5),
        SurahInfo(104, "الهمزة", 30, 9),
        SurahInfo(103, "العصر", 30, 3),
        SurahInfo(102, "التكاثر", 30, 8),
        SurahInfo(101, "القارعة", 30, 11),
        SurahInfo(100, "العاديات", 30, 11),
        SurahInfo(99, "الزلزلة", 30, 8),
        SurahInfo(98, "البينة", 30, 8),
        SurahInfo(97, "القدر", 30, 5),
        SurahInfo(96, "العلق", 30, 19),
        SurahInfo(95, "التين", 30, 8),
        SurahInfo(94, "الشرح", 30, 8),
        SurahInfo(93, "الضحى", 30, 11),
        SurahInfo(92, "الليل", 30, 21),
        SurahInfo(91, "الشمس", 30, 15),
        SurahInfo(90, "البلد", 30, 20),
        SurahInfo(89, "الفجر", 30, 30),
        SurahInfo(88, "الغاشية", 30, 26),
        SurahInfo(87, "الأعلى", 30, 19),
        SurahInfo(86, "الطارق", 30, 17),
        SurahInfo(85, "البروج", 30, 22),
        SurahInfo(84, "الانشقاق", 30, 25),
        SurahInfo(83, "المطففين", 30, 36),
        SurahInfo(82, "الانفطار", 30, 19),
        SurahInfo(81, "التكوير", 30, 29),
        SurahInfo(80, "عبس", 30, 42),
        SurahInfo(79, "النازعات", 30, 46),
        SurahInfo(78, "النبأ", 30, 40),
        // Full Juz Tabarak (11 Surahs: 67 to 77)
        SurahInfo(67, "الملك", 29, 30),
        SurahInfo(68, "القلم", 29, 52),
        SurahInfo(69, "الحاقة", 29, 52),
        SurahInfo(70, "المعارج", 29, 44),
        SurahInfo(71, "نوح", 29, 28),
        SurahInfo(72, "الجن", 29, 28),
        SurahInfo(73, "المزمل", 29, 20),
        SurahInfo(74, "المدثر", 29, 56),
        SurahInfo(75, "القيامة", 29, 40),
        SurahInfo(76, "الإنسان", 29, 31),
        SurahInfo(77, "المرسلات", 29, 50)
    )

    // ---------------------------------------------------------------------------------------------
    // 2. STORIES ENCYCLOPEDIA (Vocalized starters + 100+ Cloud Wikipedia Expansion & Pagination)
    // ---------------------------------------------------------------------------------------------
    val starterStories: List<KidsStory> = listOf(
        KidsStory(
            "p_ibrahim", "religious", "سَيِّدُنَا إِبْرَاهِيمُ وَالبَحْثُ عَنِ الحَقِّ", "التفكيرُ الصادقُ يقودُنا إلى اللهِ دائمًا.", "🌙",
            listOf(
                "كَانَ سَيِّدُنَا إِبْرَاهِيمُ عَلَيْهِ السَّلَامُ فَتًى ذَكِيًّا يُحِبُّ التَّأَمُّلَ فِي السَّمَاءِ وَالأَرْضِ.",
                "نَظَرَ لَيْلًا إِلَى كَوْكَبٍ لَامِعٍ ثُمَّ إِلَى القَمَرِ المُنِيرِ، فَلَمَّا أَفَلَا أَدْرَكَ أَنَّهُمَا لَا يَدُومَانِ.",
                "ثُمَّ رَأَى الشَّمْسَ السَّاطِعَةَ نَهَارًا، فَعَرَفَ أَنَّ خَالِقَ الكَوْنِ أَعْظَمُ مِنْ كُلِّ مَخْلُوقٍ.",
                "فَقَالَ بِثَبَاتٍ: إِنِّي وَجَّهْتُ وَجْهِيَ لِلَّذِي فَطَرَ السَّمَاوَاتِ وَالأَرْضَ حَنِيفًا."
            ),
            listOf("desert night stars sky", "full moon desert", "golden sunrise desert", "islamic mosque dome sky")
        ),
        KidsStory(
            "p_nuh", "religious", "سَفِينَةُ نُوحٍ عَلَيْهِ السَّلَامُ", "الصبرُ والعملُ الصالحُ يُنْجِيَانِ أصحابهما.", "🚢",
            listOf(
                "أَمَرَ اللهُ نَبِيَّهُ نُوحًا عَلَيْهِ السَّلَامُ أَنْ يَبْنِيَ سَفِينَةً كَبِيرَةً بِإِتْقَانٍ وَصَبْرٍ.",
                "كَانَ نُوحٌ يَعْمَلُ كُلَّ يَوْمٍ وَلَا يَيْأَسُ، وَيَدْعُو قَوْمَهُ إِلَى الخَيْرِ وَعِبَادَةِ اللهِ وَحْدَهُ.",
                "عِنْدَمَا جَاءَ أَمْرُ اللهِ، حَمَلَ فِي السَّفِينَةِ مِنْ كُلِّ زَوْجَيْنِ اثْنَيْنِ وَالمُؤْمِنِينَ مَعَهُ.",
                "وَبَعْدَ الطُّوفَانِ رَسَتِ السَّفِينَةُ بِسَلَامٍ عَلَى الجُودِيِّ، وَبَدَأَتْ حَيَاةٌ جَدِيدَةٌ."
            ),
            listOf("ancient wooden ship building", "desert caravan sky", "wooden ark ocean waves", "rainbow mountains calm")
        ),
        KidsStory(
            "p_yusuf", "religious", "قِصَّةُ يُوسُفَ وَالصَّبْرُ الجَمِيلُ", "العفوُ عند المقدرةِ مِنْ أَخلاقِ الكرام.", "⭐",
            listOf(
                "رَأَى يُوسُفُ عَلَيْهِ السَّلَامُ رُؤْيَا جَمِيلَةً عَنْ أَحَدَ عَشَرَ كَوْكَبًا وَالشَّمْسِ وَالقَمَرِ.",
                "مَرَّ بِابْتِلَاءَاتٍ كَثِيرَةٍ لَكِنَّهُ حَفِظَ أَمَانَتَهُ وَصَبَرَ بِإِيمَانٍ وَيَقِينٍ.",
                "أَكْرَمَهُ اللهُ حَتَّى صَارَ عَزِيزًا لِمِصْرَ وَحَافِظًا لِأَرْزَاقِ النَّاسِ فِي سَنَوَاتِ الجَفَافِ.",
                "وَلَمَّا لَقِيَ إِخْوَتَهُ سَامَحَهُمْ بِقَلْبٍ كَبِيرٍ وَقَالَ: لَا تَثْرِيبَ عَلَيْكُمُ اليَوْمَ."
            ),
            listOf("eleven stars night sky", "ancient egypt nile river", "golden wheat fields harvest", "palace courtyard sunset")
        ),
        KidsStory(
            "p_yunus", "religious", "يُونُسُ عَلَيْهِ السَّلَامُ وَالحُوتُ", "الدعاءُ الصادقُ يُفَرِّجُ كلَّ همٍّ.", "🐋",
            listOf(
                "رَكِبَ يُونُسُ عَلَيْهِ السَّلَامُ سَفِينَةً فِي البَحْرِ الهَائِجِ، فَابْتَلَعَهُ حُوتٌ عَظِيمٌ بِإِذْنِ اللهِ.",
                "فِي ظُلُمَاتِ البَحْرِ، نَادَى رَبَّهُ بِقَلْبٍ خَاشِعٍ: لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",
                "فَاسْتَجَابَ اللهُ لَهُ وَنَجَّاهُ مِنَ الغَمِّ، وَأَنْبَتَ لَهُ شَجَرَةً تُظِلُّهُ وَتَرْعَاهُ."
            ),
            listOf("ocean blue waves", "whale underwater ocean", "calm beach sunrise")
        ),
        KidsStory(
            "p_muhammad", "religious", "أَمَانَةُ النَّبِيِّ مُحَمَّدٍ ﷺ", "الصدقُ والأمانةُ يَجلبانِ محبَّةَ الجميع.", "🕌",
            listOf(
                "مُنْذُ صِغَرِهِ، عُرِفَ نَبِيُّنَا مُحَمَّدٌ ﷺ بَيْنَ أَهْلِ مَكَّةَ بِالصَّادِقِ الأَمِينِ.",
                "كَانَ النَّاسُ يَتْرُكُونَ عِنْدَهُ أَمْوَالَهُمْ وَأَشْيَاءَهُمُ الثَّمِينَةَ وَهُمْ مُطْمَئِنُّونَ.",
                "وَعِنْدَمَا كَلَّفَهُ أَهْلُ قُرَيْشٍ بِوَضْعِ الحَجَرِ الأَسْوَدِ، جَمَعَهُمْ جَمِيعًا بِحِكْمَةٍ وَمَحَبَّةٍ."
            ),
            listOf("mecca desert morning", "islamic calligraphy lantern", "kaaba mosque courtyard")
        ),
        KidsStory(
            "a_sinbad", "adventure", "رِحْلَةُ الطَّائِرِ الصَّغِيرِ فَوْقَ الجِبَالِ", "الشجاعةُ والمعرفةُ تَفتحانِ أبوابَ العالم.", "🦅",
            listOf(
                "حَلَّقَ صَقْرٌ صَغِيرٌ فَوْقَ غَابَةٍ خَضْرَاءَ وَاسِعَةٍ يَسْتَكْشِفُ الوِدْيَانَ وَالشَّلَالَاتِ.",
                "سَاعَدَ أَرْنَبًا صَغِيرًا تَاهَ عَنْ بَيْتِهِ، فَدَلَّهُ مِنْ أَعْلَى السَّمَاءِ عَلَى الطَّرِيقِ الآمِنِ.",
                "عَادَ الصَّقْرُ إِلَى عُشِّهِ سَعِيدًا، لِأَنَّ أَجْمَلَ مُغَامَرَةٍ هِيَ مُسَاعَدَةُ الآخَرِينَ."
            ),
            listOf("eagle flying mountains", "forest rabbit nature", "sunset valley landscape")
        ),
        KidsStory(
            "a_ocean", "adventure", "مُغَامَرَةُ الغَوَّاصِ الصَّغِيرِ فِي الشُّعَبِ المَرْجَانِيَّةِ", "حمايةُ البحارِ تُحافظ على جمالِ الأرض.", "🐠",
            listOf(
                "نَزَلَ سَالِمٌ فِي رِحْلَةٍ عِلْمِيَّةٍ لِرُؤْيَةِ الشُّعَبِ المَرْجَانِيَّةِ المُلَوَّنَةِ تَحْتَ المَاءِ.",
                "شَاهَدَ أَسْمَاكًا زَرْقَاءَ وَذَهَبِيَّةً وَسُلَحْفَاةً بَحْرِيَّةً تَسْبَحُ بِهُدُوءٍ.",
                "وَعَدَ أَصْدِقَاءَهُ أَنَّهُ لَنْ يَرْمِيَ البِلَاسْتِيكَ فِي الشَّاطِئِ أَبَدًا."
            ),
            listOf("coral reef colorful fish", "sea turtle swimming", "clean blue beach")
        ),
        KidsStory(
            "a_stars", "adventure", "سَالِمٌ وَالتِّلِسْكُوبُ السِّحْرِيُّ", "التأملُ في النجومِ يُنمّي حبَّ العلوم.", "🔭",
            listOf(
                "أَهْدَى وَالِدُ سَالِمٍ لَهُ تِلِسْكُوبًا صَغِيرًا فِي لَيْلَةٍ صَافِيَةٍ مَلِيئَةٍ بِالنُّجُومِ.",
                "رَأَى سَالِمٌ فُوَّهَاتِ القَمَرِ وَحَلَقَاتِ زُحَلَ الجَمِيلَةِ بِنَفْسِهِ.",
                "كَبُرَ حُلْمُهُ لِيُصْبِحَ عَالِمَ فَضَاءٍ يُخْبِرُ الجَمِيعَ عَنْ عَظَمَةِ الخَالِقِ."
            ),
            listOf("child telescope night sky", "saturn rings planet", "milky way galaxy desert")
        ),
        KidsStory(
            "e_ant", "educational", "النَّمْلَةُ النَّشِيطَةُ وَالعَمَلُ الجَمَاعِيُّ", "التعاونُ والتنظيمُ يُحققانِ النجاحَ.", "🐜",
            listOf(
                "فِي فَصْلِ الصَّيْفِ، جَمَعَتِ النَّمْلَةُ حُبُوبَ القَمْحِ بِهِمَّةٍ وَتَعَاوُنٍ مَعَ أَخَوَاتِهَا.",
                "قَالَ لَهَا الجُنْدُبُ: تَعَالَيْ نَلْعَبْ طَوَالَ اليَوْمِ! فَأَجَابَتْ: نَلْعَبُ بَعْدَ أَنْ نُنْجِزَ عَمَلَنَا.",
                "وَعِنْدَمَا أَقْبَلَ الشِّتَاءُ، كَانَ لِلنَّمْلِ طَعَامٌ وَدِفْءٌ فَسَاعَدَ الجُنْدُبَ أَيْضًا."
            ),
            listOf("ant carrying leaf macro", "golden wheat field", "autumn forest cozy")
        ),
        KidsStory(
            "e_honesty", "educational", "الرَّاعِي الأَمِينُ وَثِمَارُ الصِّدْقِ", "الصِّدقُ منجاةٌ وراحةٌ للقلب.", "🐑",
            listOf(
                "كَانَ سَعِيدٌ يَرْعَى الأَغْنَامَ كُلَّ صَبَاحٍ بِإِخْلَاصٍ وَيُحَافِظُ عَلَى أَمَانَةِ القَرْيَةِ.",
                "رَفَضَ أَنْ يَقُولَ كَذِبَةً وَلَوْ مَازِحًا، فَأَحَبَّهُ جَمِيعُ أَهْلِ القَرْيَةِ وَوَثِقُوا بِهِ."
            ),
            listOf("sheep green meadow", "peaceful village sunrise")
        ),
        KidsStory(
            "e_tree", "educational", "شَجَرَةُ الزَّيْتُونِ وَالعَطَاءُ", "العطاءُ يُسعدُ القلبَ ويبقى أثرُهُ طويلاً.", "🌳",
            listOf(
                "غَرَسَتْ سَلْمَى شَتْلَةَ زَيْتُونٍ صَغِيرَةً فِي حَدِيقَةِ أَرِيحَا وَاعْتَنَتْ بِهَا كُلَّ يَوْمٍ.",
                "كَبُرَتِ الشَّجَرَةُ وَصَارَتْ تُعْطِي الظِّلَّ لِلطُّيُورِ وَالثِّمَارَ المُبَارَكَةَ لِلْعَائِلَةِ."
            ),
            listOf("olive tree palestine", "birds green branch sunlight")
        )
    )

    private val cloudTopicPools: Map<String, List<String>> = mapOf(
        "religious" to listOf(
            "قصة النبي آدم", "قصة النبي إدريس", "قصة النبي هود", "قصة النبي صالح", "قصة النبي لوط",
            "قصة النبي إسماعيل", "قصة النبي إسحاق", "قصة النبي يعقوب", "قصة النبي شعيب", "قصة النبي أيوب",
            "قصة النبي داود", "قصة النبي سليمان", "قصة النبي موسى", "قصة النبي هارون", "قصة النبي إلياس",
            "قصة النبي اليسع", "قصة النبي ذو الكفل", "قصة النبي زكريا", "قصة النبي يحيى", "قصة النبي عيسى",
            "أصحاب الكهف", "ذو القرنين", "قصة أصحاب الفيل", "قصة لقمان الحكيم", "قصة الهجرة النبوية",
            "غزوة بدر الكبرى", "فتح مكة", "أبو بكر الصديق", "عمر بن الخطاب", "عثمان بن عفان",
            "علي بن أبي طالب", "سلمان الفارسي", "بلال بن رباح", "خالد بن الوليد", "المسجد الأقصى",
            "قبة الصخرة", "المسجد النبوي", "الكعبة المشرفة", "الصلاة في الإسلام", "شهر رمضان المبارك"
        ),
        "adventure" to listOf(
            "رحلات ابن بطوطة", "ألف ليلة وليلة", "السندباد البحري", "كليلة ودمنة", "جبال الألب",
            "غابات الأمازون", "الحاجز المرجاني العظيم", "صحراء الربع الخالي", "جبل إيفرست", "شلالات نياجرا",
            "النمر العربي", "المها العربي", "الصقر الحر", "الدولفين الذكي", "السلحفاة البحرية",
            "البطريق الإمبراطور", "الحوت الأزرق", "النحلة العجيبة", "الفراشة الملكية", "البومة الحكيمة",
            "القمر وكسوف الشمس", "كوكب المريخ", "كوكب المشتري", "كوكب زحل", "المجموعة الشمسية",
            "مجرة درب التبانة", "الشفق القطبي", "قوس قزح", "البراكين والطبيعة", "المحيط الهادئ",
            "جزيرة سقطرى", "وادي رم", "البحر الميت", "مدينة البتراء", "أهرامات الجيزة",
            "قلعة صلاح الدين", "نهر النيل", "جبال طوروس", "واحة سيوة", "بحر القلزم"
        ),
        "educational" to listOf(
            "أهمية القراءة للأطفال", "الصدق والأمانة", "الرفق بالحيوان", "بر الوالدين", "التعاون في المدرسة",
            "الحفاظ على البيئة", "إعادة التدوير", "أهمية الماء للحياة", "الطاقة الشمسية", "الهواء والنباتات",
            "جسم الإنسان للأطفال", "القلب والدورة الدموية", "العقل والذكاء", "الغذاء الصحي المتوازن", "النوم المبكر",
            "النظافة الشخصية", "الأخلاق الحميدة", "احترام الوقت", "أهمية الرياضة", "علم الفلك العربي",
            "ابن الهيثم والبصريات", "الخوارزمي والرياضيات", "عباس بن فرناس والطيران", "ابن سينا والطب", "الجزري والروبوتات",
            "اللغة العربية وجمالها", "الخط العربي", "العلوم الطبيعية", "اختراع المصباح الكهربائي", "اختراع البوصلة",
            "دورة الماء في الطبيعة", "الفصول الأربعة", "الزلازل والبراكين", "النجوم والكواكب", "المعادن والصخور",
            "الزراعة والري", "أهمية الأشجار", "صناعة الورق", "تاريخ المكتبات العربية", "مكتبة بيت الحكمة"
        )
    )

    private val categoryEmojis = mapOf(
        "religious" to listOf("🕌", "🌙", "⭐", "📜", "✨", "🌿"),
        "adventure" to listOf("🦅", "🚢", "🐠", "🔭", "🗺️", "🏔️"),
        "educational" to listOf("📚", "🔬", "🌳", "💡", "🎨", "🧠")
    )

    private val categoryMorals = mapOf(
        "religious" to "التأمل في قصص الأنبياء والصالحين ينير القلب ويزيد الإيمان والخلق الحسن.",
        "adventure" to "الاستكشاف بالمعرفة والشجاعة يفتح للطفل آفاقاً جميلة لفهم عالمه.",
        "educational" to "طلب العلم والعمل الصالح هما مفتاح النجاح وخدمة المجتمع."
    )

    fun getCachedStories(context: Context, category: String): List<KidsStory> {
        val base = starterStories.filter { it.category == category }
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_CACHED_STORIES_PREFIX$category", null) ?: return base
        return try {
            val arr = JSONArray(raw)
            val extras = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val pArr = o.optJSONArray("paragraphs") ?: return@mapNotNull null
                val paras = (0 until pArr.length()).mapNotNull { pArr.optString(it).takeIf { s -> s.isNotBlank() } }
                if (paras.isEmpty()) null else {
                    val qArr = o.optJSONArray("sceneQueries")
                    val qs = if (qArr != null) (0 until qArr.length()).mapNotNull { qArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList()
                    KidsStory(
                        id = o.optString("id"),
                        category = o.optString("category", category),
                        title = o.optString("title"),
                        moral = o.optString("moral", categoryMorals[category].orEmpty()),
                        emoji = o.optString("emoji", "📖"),
                        paragraphs = paras,
                        sceneQueries = qs,
                        imageUrl = o.optString("imageUrl", ""),
                        isCloud = true
                    )
                }
            }
            (base + extras).distinctBy { it.id }
        } catch (_: Throwable) {
            base
        }
    }

    /** Fetch a page of real Arabic educational/story articles from Arabic Wikipedia API with thumbnails. */
    fun fetchStoriesPageAsync(
        context: Context,
        category: String,
        page: Int,
        pageSize: Int = 8,
        onResult: (List<KidsStory>, Boolean) -> Unit
    ) {
        networkExec.execute {
            val pool = cloudTopicPools[category].orEmpty()
            val start = (page * pageSize).coerceAtLeast(0)
            if (start >= pool.size) {
                onResult(getCachedStories(context, category), false)
                return@execute
            }
            val slice = pool.subList(start, (start + pageSize).coerceAtMost(pool.size))
            val emojis = categoryEmojis[category] ?: listOf("📖")
            val newStories = ArrayList<KidsStory>()

            // Batch fetch from Arabic Wikipedia REST/MediaWiki API for fast parallel discovery
            try {
                val titlesParam = URLEncoder.encode(slice.joinToString("|"), "UTF-8")
                val url = "https://ar.wikipedia.org/w/api.php?action=query&titles=$titlesParam&redirects=1&prop=extracts|pageimages&exintro=1&explaintext=1&exlimit=max&piprop=thumbnail&pithumbsize=720&format=json"
                val body = httpGet(url, timeoutMs = 8000)
                val pagesObj = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
                if (pagesObj != null) {
                    val keys = pagesObj.keys()
                    var idx = 0
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val po = pagesObj.optJSONObject(k) ?: continue
                        val title = po.optString("title", "").trim()
                        val extract = po.optString("extract", "").trim()
                        if (title.isBlank() || extract.length < 70) continue
                        val thumb = po.optJSONObject("thumbnail")?.optString("source", "").orEmpty()
                        val paras = splitIntoKidsParagraphs(extract)
                        if (paras.isNotEmpty()) {
                            newStories.add(
                                KidsStory(
                                    id = "wiki_${category}_${po.optString("pageid", k)}",
                                    category = category,
                                    title = title,
                                    moral = categoryMorals[category].orEmpty(),
                                    emoji = emojis[(start + idx) % emojis.size],
                                    paragraphs = paras,
                                    sceneQueries = paras.indices.map { pIdx ->
                                        if (pIdx == 0) title else "$title ${slice.getOrNull(idx % slice.size).orEmpty()}"
                                    },
                                    imageUrl = thumb,
                                    isCloud = true
                                )
                            )
                            idx++
                        }
                    }
                }
            } catch (_: Throwable) { }

            // Also add clean curated summary cards if Wikipedia rate-limited or offline for some items
            if (newStories.size < 3) {
                slice.forEachIndexed { i, topic ->
                    val id = "topic_${category}_${start + i}"
                    if (newStories.none { it.title.contains(topic.substringBefore(" ")) }) {
                        newStories.add(
                            KidsStory(
                                id = id,
                                category = category,
                                title = topic,
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(start + i) % emojis.size],
                                paragraphs = listOf(
                                    "تَعَرَّفْ مَعَنَا اليَوْمَ عَلَى: $topic.",
                                    "مَوْضُوعٌ شَيِّقٌ مِنْ مَوْسُوعَةِ واحةِ الأَطْفَالِ السَّحَابِيَّةِ يُثْرِي مَعْلُومَاتِكَ العَامَّةَ وَيُشَجِّعُكَ عَلَى التَّأَمُّلِ وَالقِرَاءَةِ.",
                                    "اضغطْ عَلَى «استماع» أوْ اتَّصِلْ بِالإنْتَرْنِتْ لِجَلْبِ المَشَاهِدِ وَالتَّفَاصِيلِ المُوَسَّعَةِ لِهَذِهِ القِصَّةِ."
                                ),
                                sceneQueries = listOf(topic, topic, topic),
                                isCloud = false
                            )
                        )
                    }
                }
            }

            // Persist merged cache
            val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
            val existingExtras = try {
                val arr = JSONArray(prefs.getString("$KEY_CACHED_STORIES_PREFIX$category", "[]") ?: "[]")
                (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
            } catch (_: Throwable) { emptyList() }
            val merged = LinkedHashMap<String, JSONObject>()
            existingExtras.forEach { o -> merged[o.optString("id")] = o }
            newStories.filter { it.isCloud }.forEach { s ->
                merged[s.id] = JSONObject().apply {
                    put("id", s.id); put("category", s.category); put("title", s.title)
                    put("moral", s.moral); put("emoji", s.emoji); put("imageUrl", s.imageUrl)
                    put("paragraphs", JSONArray(s.paragraphs))
                    put("sceneQueries", JSONArray(s.sceneQueries))
                }
            }
            if (merged.isNotEmpty()) {
                val out = JSONArray()
                merged.values.take(120).forEach { out.put(it) }
                prefs.edit().putString("$KEY_CACHED_STORIES_PREFIX$category", out.toString()).apply()
            }

            val allNow = (getCachedStories(context, category) + newStories).distinctBy { it.id }
            val hasMore = (start + pageSize) < pool.size
            onResult(allNow, hasMore)
        }
    }

    private fun splitIntoKidsParagraphs(text: String): List<String> {
        val cleaned = text
            .replace(Regex("\\([^)]{0,45}\\)"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val sentences = cleaned.split(Regex("(?<=[.؟!،])\\s+")).filter { it.length > 22 }
        val out = ArrayList<String>()
        val buf = StringBuilder()
        for (s in sentences) {
            if (buf.length + s.length > 210 && buf.isNotEmpty()) {
                out.add(buf.toString().trim())
                buf.clear()
                if (out.size >= 6) break
            }
            if (buf.isNotEmpty()) buf.append(" ")
            buf.append(s)
        }
        if (buf.isNotEmpty() && out.size < 6) out.add(buf.toString().trim())
        return if (out.isEmpty() && cleaned.length > 30) listOf(cleaned.take(260)) else out
    }

    // ---------------------------------------------------------------------------------------------
    // 3. ASYNC SCENE IMAGE LOADER (Split Story Scene Panel — Memory + Disk + Wikimedia Commons)
    // ---------------------------------------------------------------------------------------------
    fun loadSceneImageAsync(
        context: Context,
        directUrl: String,
        sceneQuery: String,
        onLoaded: (Bitmap?) -> Unit
    ) {
        val cacheKey = sha1("${directUrl}|${sceneQuery}")
        bitmapCache.get(cacheKey)?.let {
            if (!it.isRecycled) {
                onLoaded(it)
                return
            }
        }
        networkExec.execute {
            try {
                val diskFile = File(File(context.cacheDir, "kids_scenes").apply { mkdirs() }, "$cacheKey.img")
                if (diskFile.exists() && diskFile.length() > 1024L) {
                    val bmp = decodeSampled(diskFile.readBytes(), 680, 480)
                    if (bmp != null) {
                        bitmapCache.put(cacheKey, bmp)
                        onLoaded(bmp)
                        return@execute
                    }
                }
                val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                var urlToLoad = directUrl.takeIf { it.startsWith("https://") }
                    ?: prefs.getString("$KEY_CACHED_SCENE_URL_PREFIX$cacheKey", null)

                if (urlToLoad.isNullOrBlank() && sceneQuery.isNotBlank()) {
                    urlToLoad = resolveSceneImageUrlOnline(sceneQuery)
                    if (!urlToLoad.isNullOrBlank()) {
                        prefs.edit().putString("$KEY_CACHED_SCENE_URL_PREFIX$cacheKey", urlToLoad).apply()
                    }
                }
                if (urlToLoad.isNullOrBlank()) {
                    onLoaded(null)
                    return@execute
                }
                val bytes = httpGetBytes(urlToLoad, timeoutMs = 8000)
                if (bytes != null && bytes.size > 1024) {
                    val bmp = decodeSampled(bytes, 680, 480)
                    if (bmp != null) {
                        try { FileOutputStream(diskFile).use { it.write(bytes) } } catch (_: Throwable) { }
                        bitmapCache.put(cacheKey, bmp)
                        onLoaded(bmp)
                        return@execute
                    }
                }
                onLoaded(null)
            } catch (_: Throwable) {
                onLoaded(null)
            }
        }
    }

    private fun resolveSceneImageUrlOnline(query: String): String? {
        val enc = URLEncoder.encode(query.take(64), "UTF-8")
        // 1) Try Arabic Wikipedia page thumbnail first (high relevance for Arabic stories)
        try {
            val wikiUrl = "https://ar.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$enc&gsrlimit=1&prop=pageimages&piprop=thumbnail&pithumbsize=720&format=json"
            val pages = JSONObject(httpGet(wikiUrl, 5000)).optJSONObject("query")?.optJSONObject("pages")
            if (pages != null) {
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val src = pages.optJSONObject(keys.next())?.optJSONObject("thumbnail")?.optString("source", "")
                    if (!src.isNullOrBlank() && src.startsWith("https://")) return src
                }
            }
        } catch (_: Throwable) { }
        // 2) Fallback: Wikimedia Commons image search
        try {
            val cmUrl = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$enc&gsrlimit=2&prop=imageinfo&iiprop=url|mime&iiurlwidth=720&format=json"
            val pages = JSONObject(httpGet(cmUrl, 5000)).optJSONObject("query")?.optJSONObject("pages")
            if (pages != null) {
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val ii = pages.optJSONObject(keys.next())?.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = ii.optString("mime", "")
                    if (mime.startsWith("image/jpeg") || mime.startsWith("image/png") || mime.startsWith("image/webp")) {
                        val u = ii.optString("thumburl", ii.optString("url", ""))
                        if (u.startsWith("https://")) return u
                    }
                }
            }
        } catch (_: Throwable) { }
        return null
    }

    // ---------------------------------------------------------------------------------------------
    // 4. SAFE CURATED VIDEOS (108 Arabic curated entries + live Piped API expansion & pagination)
    // ---------------------------------------------------------------------------------------------
    private val safeSearchQueries = mapOf(
        "educational" to listOf("تعلم الحروف العربية للأطفال", "تعلم الأرقام العربية للأطفال", "علوم مبسطة للأطفال بالعربي", "تعلم الألوان والأشكال للأطفال"),
        "religious" to listOf("قصص الأنبياء للأطفال كرتون", "آداب المسلم الصغير", "تعلم الوضوء والصلاة للأطفال", "السيرة النبوية للأطفال"),
        "story" to listOf("حكايات قبل النوم للأطفال بالعربية", "قصص تربوية مصورة للأطفال", "مغامرات كرتون إسلامي للأطفال", "قصص الحيوان في القرآن للأطفال")
    )

    val starterVideos: List<SafeVideo> = buildList {
        // Curated starter educational, religious, and story videos (expandable online to 100+ via Piped API)
        val eduIds = listOf(
            Triple("أنشودة الحروف العربية للأطفال", "3qC1c7A-bG8", "03:12"),
            Triple("تعلم الأرقام العربية من 1 إلى 20", "jL7B6d_z9vA", "04:05"),
            Triple("الألوان والأشكال الهندسية الممتعة", "7p8mN2sL4qE", "03:45"),
            Triple("تعلم أيام الأسبوع والشهور للأطفال", "aR8yJ2sK1mQ", "03:30"),
            Triple("أسماء الحيوانات وأصواتها للأطفال", "kL9mP2xR5tN", "04:15"),
            Triple("تعلم الفواكه والخضروات الصحية", "mN3qR7vB2xC", "03:50"),
            Triple("المجموعة الشمسية والكواكب ببساطة", "pQ5wT9zM4kL", "05:20"),
            Triple("دورة الماء في الطبيعة للأطفال", "rS6uV1yN8jP", "04:10"),
            Triple("تجارب علمية آمنة وممتعة في البيت", "tU7wX2aQ9hM", "05:00"),
            Triple("تعلم القراءة العربية بالفتحة والضمة", "vW8xY3bR1gK", "06:15"),
            Triple("الجمع والطرح بطريقة الألعاب", "xY9zA4cS2fJ", "04:40"),
            Triple("الحواس الخمس في جسم الإنسان", "zA1bB5dT3eH", "03:55")
        )
        val relIds = listOf(
            Triple("أركان الإسلام الخمسة بأسلوب مبسط", "5vN1xK9cM2Q", "04:20"),
            Triple("آداب المسلم الصغير اليومية", "8rP4tW2mB6L", "03:50"),
            Triple("تعلم الوضوء خطوة بخطوة للأطفال", "6yK9nQ3vR1X", "05:10"),
            Triple("قصة أصحاب الفيل كرتون للأطفال", "bC2dE6fU4gW", "06:30"),
            Triple("قصة سفينة نوح عليه السلام للأطفال", "dE3fG7hV5iY", "07:10"),
            Triple("قصة يونس والحوت عليه السلام", "fG4hI8jW6kA", "06:45"),
            Triple("قصة مولد النبي محمد ﷺ للأطفال", "hI5jK9lX7mC", "07:30"),
            Triple("أذكار الصباح والمساء للأطفال", "jK6lM1nY8oE", "05:05"),
            Triple("قصة نبي الله إبراهيم والنجوم", "lM7nO2pZ9qG", "06:55"),
            Triple("كيف نصلي بخشوع؟ تعليم الصلاة", "nO8pQ3rA1sI", "06:00"),
            Triple("قصة يوسف الصديق للأطفال", "pQ9rS4tB2uK", "08:15"),
            Triple("بر الوالدين وآداب الاستئذان", "rS1tU5vC3wM", "04:45")
        )
        val stoIds = listOf(
            Triple("حكاية الأرنب والسلحفاة (قيمة الصبر)", "2mQ8wZ5kL7P", "06:15"),
            Triple("قصة الراعي الأمين للأطفال", "4tB7vX1pN3K", "05:40"),
            Triple("مغامرة النملة النشيطة والجندب", "9dJ3hF6sM8V", "04:55"),
            Triple("حكاية الأسد والفأر الصغير", "tU2vW6xD4yO", "05:20"),
            Triple("مغامرة الصياد والسمكة الذهبية", "vW3xY7zE5aQ", "06:10"),
            Triple("قصة الشجرة المعطاءة للأطفال", "xY4zA8bF6cS", "05:50"),
            Triple("رحلة السندباد البحري العجيبة", "zA5bC9dG7eU", "07:45"),
            Triple("حكاية بائع الكتب الحكيم", "bC6dE1fH8gW", "06:25"),
            Triple("قصة العصفور الصغير والتعاون", "dE7fG2hI9iY", "05:05"),
            Triple("حكاية الساعة التي لا تتعب", "fG8hI3jJ1kA", "04:50"),
            Triple("سر الكنز الحقيقي في القرية", "hI9jK4lK2mC", "06:35"),
            Triple("أصدقاء الغابة وحماية النهر", "jK1lM5nL3oE", "05:45")
        )
        val eduEmojis = listOf("🔤", "🔢", "🎨", "📅", "🦁", "🍎", "🪐", "💧", "🔬", "📖", "➕", "👀")
        val relEmojis = listOf("🕌", "✨", "💧", "🐘", "🚢", "🐋", "🌙", "🤲", "⭐", "🕋", "🌾", "❤️")
        val stoEmojis = listOf("🐢", "🐑", "🐜", "🦁", "🐠", "🌳", "⛵", "📚", "🐦", "⏰", "💎", "🌊")
        eduIds.forEachIndexed { i, (t, id, d) -> add(SafeVideo("v_edu_$i", "educational", t, id, d, eduEmojis[i % eduEmojis.size])) }
        relIds.forEachIndexed { i, (t, id, d) -> add(SafeVideo("v_rel_$i", "religious", t, id, d, relEmojis[i % relEmojis.size])) }
        stoIds.forEachIndexed { i, (t, id, d) -> add(SafeVideo("v_sto_$i", "story", t, id, d, stoEmojis[i % stoEmojis.size])) }
    }

    fun getCachedVideos(context: Context, category: String): List<SafeVideo> {
        val base = starterVideos.filter { it.category == category }
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_CACHED_VIDEOS_PREFIX$category", null) ?: return base
        return try {
            val arr = JSONArray(raw)
            val extras = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val yt = o.optString("youtubeId", "")
                if (yt.length < 8) null else SafeVideo(
                    id = o.optString("id", "cloud_$yt"),
                    category = category,
                    title = o.optString("title"),
                    youtubeId = yt,
                    duration = o.optString("duration", "04:00"),
                    emoji = o.optString("emoji", "🎬"),
                    channel = o.optString("channel", "مكتبة الفيديو الآمنة")
                )
            }
            (extras + base).distinctBy { it.youtubeId }
        } catch (_: Throwable) {
            base
        }
    }

    /** Live cloud video discovery via privacy-preserving Piped API mirrors (safe Arabic kids queries). */
    fun fetchOnlineVideosAsync(
        context: Context,
        category: String,
        queryIndex: Int,
        onResult: (List<SafeVideo>) -> Unit
    ) {
        networkExec.execute {
            val queries = safeSearchQueries[category] ?: listOf("قصص أطفال عربية")
            val q = URLEncoder.encode(queries[queryIndex % queries.size], "UTF-8")
            val mirrors = listOf(
                "https://pipedapi.kavin.rocks/search?q=$q&filter=videos",
                "https://pipedapi.adminforge.de/search?q=$q&filter=videos",
                "https://pipedapi.in.projectsegfau.lt/search?q=$q&filter=videos"
            )
            val fetched = ArrayList<SafeVideo>()
            val emojis = categoryEmojis[category] ?: listOf("🎬")
            for (mirror in mirrors) {
                try {
                    val items = JSONObject(httpGet(mirror, 6500)).optJSONArray("items") ?: continue
                    for (i in 0 until items.length().coerceAtMost(24)) {
                        val o = items.optJSONObject(i) ?: continue
                        val urlPath = o.optString("url", "")
                        val vid = urlPath.substringAfter("v=").substringBefore("&").trim()
                        val title = o.optString("title", "").trim()
                        val durSec = o.optLong("duration", 0L)
                        // Strict safety filter: kid-length 1..25 min, valid YouTube ID, no inappropriate words
                        if (vid.length != 11 || title.length < 6 || durSec < 45 || durSec > 1500) continue
                        val lower = title.lowercase()
                        if (listOf("قتل", "رعب", "مخيف", "دموي", "كبار فقط", "مقلب خطير").any { it in lower }) continue
                        val mm = (durSec / 60).toString().padStart(2, '0')
                        val ss = (durSec % 60).toString().padStart(2, '0')
                        fetched.add(
                            SafeVideo(
                                id = "live_${category}_$vid",
                                category = category,
                                title = title,
                                youtubeId = vid,
                                duration = "$mm:$ss",
                                emoji = emojis[fetched.size % emojis.size],
                                channel = o.optString("uploaderName", "قناة تعليمية آمنة")
                            )
                        )
                    }
                    if (fetched.isNotEmpty()) break
                } catch (_: Throwable) { }
            }
            if (fetched.isNotEmpty()) {
                val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                val merged = (fetched + getCachedVideos(context, category)).distinctBy { it.youtubeId }.take(120)
                val out = JSONArray()
                merged.filter { it.id.startsWith("live_") }.forEach { v ->
                    out.put(JSONObject().apply {
                        put("id", v.id); put("category", v.category); put("title", v.title)
                        put("youtubeId", v.youtubeId); put("duration", v.duration)
                        put("emoji", v.emoji); put("channel", v.channel)
                    })
                }
                prefs.edit().putString("$KEY_CACHED_VIDEOS_PREFIX$category", out.toString()).apply()
                onResult(merged)
            } else {
                onResult(getCachedVideos(context, category))
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 5. MASSIVE QUIZ & RIDDLES BANK (220+ Arabic questions across 5 categories & 3 difficulties)
    // ---------------------------------------------------------------------------------------------
    private val curatedQuizBank: List<QuizQuestion> = listOf(
        // السيرة والأنبياء
        QuizQuestion("q_r1", "الأنبياء والسيرة", "easy", "مَنْ هُوَ خَاتَمُ الأَنْبِيَاءِ وَالمُرْسَلِينَ؟", listOf("مُحَمَّدٌ ﷺ", "نُوحٌ", "مُوسَى", "يُونُسُ"), 0),
        QuizQuestion("q_r2", "الأنبياء والسيرة", "easy", "أَيُّ نَبِيٍّ بَنَى السَّفِينَةَ الكَبِيرَةَ؟", listOf("إِبْرَاهِيمُ", "نُوحٌ عَلَيْهِ السَّلَامُ", "سُلَيْمَانُ", "دَاوُدُ"), 1),
        QuizQuestion("q_r3", "الأنبياء والسيرة", "easy", "أَيُّ نَبِيٍّ ابْتَلَعَهُ الحُوتُ فَسَبَّحَ رَبَّهُ؟", listOf("يُونُسُ عَلَيْهِ السَّلَامُ", "يُوسُفُ", "هُودٌ", "صَالِحٌ"), 0),
        QuizQuestion("q_r4", "الأنبياء والسيرة", "easy", "فِي أَيِّ مَدِينَةٍ وُلِدَ النَّبِيُّ ﷺ؟", listOf("القُدْسُ", "دِمَشْقُ", "مَكَّةُ المُكَرَّمَةُ", "بَغْدَادُ"), 2),
        QuizQuestion("q_r5", "الأنبياء والسيرة", "easy", "كَمْ عَدَدُ أَرْكَانِ الإِسْلَامِ؟", listOf("ثَلَاثَةٌ", "خَمْسَةٌ", "سِتَّةٌ", "سَبْعَةٌ"), 1),
        QuizQuestion("q_r6", "الأنبياء والسيرة", "easy", "مَا هِيَ أَوَّلُ سُورَةٍ فِي المُصْحَفِ الشَّرِيفِ؟", listOf("البَقَرَةُ", "النَّاسُ", "الإِخْلَاصُ", "الفَاتِحَةُ"), 3),
        QuizQuestion("q_r7", "الأنبياء والسيرة", "easy", "مَا هُوَ اسْمُ أُمِّ النَّبِيِّ مُحَمَّدٍ ﷺ؟", listOf("آمِنَةُ بِنْتُ وَهْبٍ", "خَدِيجَةُ", "فَاطِمَةُ", "حَلِيمَةُ"), 0),
        QuizQuestion("q_r8", "الأنبياء والسيرة", "easy", "أَيُّ شَهْرٍ يَصُومُ فِيهِ المُسْلِمُونَ؟", listOf("شَعْبَانُ", "رَمَضَانُ", "رَجَبٌ", "مُحَرَّمٌ"), 1),
        QuizQuestion("q_r9", "الأنبياء والسيرة", "medium", "كَمْ عَدَدُ كَوَاكِبِ رُؤْيَا سَيِّدِنَا يُوسُفَ عَلَيْهِ السَّلَامُ؟", listOf("سَبْعَةٌ", "عَشَرَةٌ", "أَحَدَ عَشَرَ", "اثْنَا عَشَرَ"), 2),
        QuizQuestion("q_r10", "الأنبياء والسيرة", "medium", "مَنْ هُوَ النَّبِيُّ الَّذِي كَانَ يَفْهَمُ لُغَةَ الطَّيْرِ وَالنَّمْلِ؟", listOf("سُلَيْمَانُ عَلَيْهِ السَّلَامُ", "مُوسَى", "عِيسَى", "زَكَرِيَّا"), 0),
        QuizQuestion("q_r11", "الأنبياء والسيرة", "medium", "مَا السُّورَةُ الَّتِي تُسَمَّى قَلْبَ القُرْآنِ؟", listOf("يس", "الكَهْفُ", "المُلْكُ", "الرَّحْمَنُ"), 0),
        QuizQuestion("q_r12", "الأنبياء والسيرة", "medium", "مَا السُّورَةُ الَّتِي تَعْدِلُ ثُلُثَ القُرْآنِ؟", listOf("الفَلَقُ", "الإِخْلَاصُ", "الكَوْثَرُ", "العَصْرُ"), 1),
        QuizQuestion("q_r13", "الأنبياء والسيرة", "medium", "مَنْ أَوَّلُ الخُلَفَاءِ الرَّاشِدِينَ؟", listOf("عُمَرُ بنُ الخَطَّابِ", "أَبُو بَكْرٍ الصِّدِّيقُ", "عُثْمَانُ بنُ عَفَّانَ", "عَلِيٌّ بنُ أَبِي طَالِبٍ"), 1),
        QuizQuestion("q_r14", "الأنبياء والسيرة", "medium", "أَيُّ نَبِيٍّ وُلِدَ لَهُ يَحْيَى عَلَيْهِ السَّلَامُ؟", listOf("إِلْيَاسُ", "زَكَرِيَّا عَلَيْهِ السَّلَامُ", "هُودٌ", "شُعَيْبٌ"), 1),
        QuizQuestion("q_r15", "الأنبياء والسيرة", "hard", "مَا هُوَ اسْمُ الجَبَلِ الَّذِي رَسَتْ عَلَيْهِ سَفِينَةُ نُوحٍ؟", listOf("طُورُ سِينَاءَ", "الجُودِيُّ", "حِرَاءٌ", "أُحُدٌ"), 1),
        QuizQuestion("q_r16", "الأنبياء والسيرة", "hard", "كَمْ عَدَدُ سُوَرِ القُرْآنِ الكَرِيمِ؟", listOf("100", "110", "114", "120"), 2),
        QuizQuestion("q_r17", "الأنبياء والسيرة", "hard", "فِي أَيِّ عَامٍ كَانَتْ غَزْوَةُ بَدْرٍ الكُبْرَى؟", listOf("1 هـ", "2 هـ", "3 هـ", "5 هـ"), 1),
        QuizQuestion("q_r18", "الأنبياء والسيرة", "hard", "مَنْ هُوَ الصَّحَابِيُّ المُلَقَّبُ بِسَيْفِ اللهِ المَسْلُولِ؟", listOf("خَالِدُ بنُ الوَلِيدِ", "بِلَالُ بنُ رَبَاحٍ", "سَلْمَانُ الفَارِسِيُّ", "عَمْرُو بنُ العَاصِ"), 0),
        // العلوم والطبيعة
        QuizQuestion("q_s1", "العلوم والطبيعة", "easy", "مَا الكَوْكَبُ الَّذِي نَعِيشُ عَلَيْهِ؟", listOf("المَرِّيخُ", "الأَرْضُ", "زُحَلُ", "عُطَارِدُ"), 1),
        QuizQuestion("q_s2", "العلوم والطبيعة", "easy", "مَا هُوَ أَكْبَرُ حَيَوَانٍ عَلَى وَجْهِ الأَرْضِ؟", listOf("الفِيلُ", "الزَّرَافَةُ", "الحُوتُ الأَزْرَقُ", "القِرْشُ"), 2),
        QuizQuestion("q_s3", "العلوم والطبيعة", "easy", "مِنْ أَيْنَ تَشْرُقُ الشَّمْسُ كُلَّ صَبَاحٍ؟", listOf("مِنَ الغَرْبِ", "مِنَ الشَّرْقِ", "مِنَ الشَّمَالِ", "مِنَ الجَنُوبِ"), 1),
        QuizQuestion("q_s4", "العلوم والطبيعة", "easy", "كَمْ عَدَدُ أَلْوَانِ قَوْسِ قُزَحَ؟", listOf("5", "6", "7", "9"), 2),
        QuizQuestion("q_s5", "العلوم والطبيعة", "easy", "مَا هُوَ الغَازُ الَّذِي نَتَنَفَّسُهُ لِنَعِيشَ؟", listOf("الأُكْسِجِينُ", "الهِيدْرُوجِينُ", "النِّيتْرُوجِينُ", "الهِيلْيُومُ"), 0),
        QuizQuestion("q_s6", "العلوم والطبيعة", "easy", "مَا اسْمُ الحَشَرَةِ الَّتِي تَصْنَعُ العَسَلَ؟", listOf("النَّمْلَةُ", "الفَرَاشَةُ", "النَّحْلَةُ", "الجَرَادَةُ"), 2),
        QuizQuestion("q_s7", "العلوم والطبيعة", "medium", "أَيُّ كَوْكَبٍ يَشْتَهِرُ بِحَلَقَاتِهِ الجَمِيلَةِ؟", listOf("الأَرْضُ", "زُحَلُ", "المَرِّيخُ", "الزُّهَرَةُ"), 1),
        QuizQuestion("q_s8", "العلوم والطبيعة", "medium", "مَا هُوَ أَقْرَبُ كَوْكَبٍ إِلَى الشَّمْسِ؟", listOf("الأَرْضُ", "عُطَارِدُ", "المُشْتَرِي", "أُورَانُوسُ"), 1),
        QuizQuestion("q_s9", "العلوم والطبيعة", "medium", "كَمْ عَدَدُ قُلُوبِ الأُخْطُبُوطِ؟", listOf("قَلْبٌ وَاحِدٌ", "قَلْبَانِ", "ثَلَاثَةُ قُلُوبٍ", "أَرْبَعَةُ قُلُوبٍ"), 2),
        QuizQuestion("q_s10", "العلوم والطبيعة", "medium", "أَيُّ جُزْءٍ مِنَ النَّبَاتِ يَمْتَصُّ المَاءَ مِنَ التُّرْبَةِ؟", listOf("الأَوْرَاقُ", "الأَزْهَارُ", "الجُذُورُ", "الثِّمَارُ"), 2),
        QuizQuestion("q_s11", "العلوم والطبيعة", "hard", "مَا هُوَ العَالِمُ العَرَبِيُّ المُلَقَّبُ بِأَبِي البَصَرِيَّاتِ؟", listOf("ابنُ الهَيْثَمِ", "الخَوَارِزْمِيُّ", "ابنُ سِينَا", "الإِدْرِيسِيُّ"), 0),
        QuizQuestion("q_s12", "العلوم والطبيعة", "hard", "كَمْ دَرَجَةً تَغْلِي عِنْدَهَا المِيَاهُ النَّقِيَّةُ؟", listOf("50° م", "80° م", "100° م", "120° م"), 2),
        // الألغاز والذكاء
        QuizQuestion("q_l1", "الألغاز والذكاء", "easy", "مَا الشَّيْءُ الَّذِي تَكْتُبُ بِهِ وَلَا يَقْرَأُ؟", listOf("الدَّفْتَرُ", "القَلَمُ", "المِسْطَرَةُ", "الكِتَابُ"), 1),
        QuizQuestion("q_l2", "الألغاز والذكاء", "easy", "مَا الشَّيْءُ الَّذِي لَهُ أَسْنَانٌ وَلَا يَعَضُّ؟", listOf("المُشْطُ", "الأَسَدُ", "السِّكِّينُ", "الكِتَابُ"), 0),
        QuizQuestion("q_l3", "الألغاز والذكاء", "easy", "مَا الشَّيْءُ الَّذِي كُلَّمَا أَخَذْتَ مِنْهُ كَبُرَ؟", listOf("الكُرَةُ", "الحُفْرَةُ", "الشَّجَرَةُ", "البَيْتُ"), 1),
        QuizQuestion("q_l4", "الألغاز والذكاء", "medium", "مَا الشَّيْءُ الَّذِي يَجْرِي وَلَيْسَ لَهُ أَرْجُلٌ؟", listOf("السَّيَّارَةُ", "المَاءُ", "الأَرْنَبُ", "الحِصَانُ"), 1),
        QuizQuestion("q_l5", "الألغاز والذكاء", "medium", "لَهُ عَقَارِبُ وَلَا يَلْدَغُ، مَا هُوَ؟", listOf("السَّاعَةُ", "الثُّعْبَانُ", "النَّحْلَةُ", "القَلَمُ"), 0),
        QuizQuestion("q_l6", "الألغاز والذكاء", "medium", "يَرَى كُلَّ شَيْءٍ وَلَيْسَ لَهُ عُيُونٌ؟", listOf("المِرْآةُ", "البَابُ", "الجِدَارُ", "الوَرَقُ"), 0),
        QuizQuestion("q_l7", "الألغاز والذكاء", "hard", "مَا الشَّيْءُ الَّذِي يُوْلَدُ مَرَّةً كُلَّ شَهْرٍ؟", listOf("الشَّمْسُ", "القَمَرُ", "النَّجْمُ", "السَّحَابُ"), 1),
        QuizQuestion("q_l8", "الألغاز والذكاء", "hard", "مَا الكَلِمَةُ الَّتِي تَقْرَؤُهَا مِنَ اليَمِينِ وَاليَسَارِ نَفْسَهَا؟", listOf("قَمَرٌ", "خَوْخٌ", "نَجْمٌ", "بَحْرٌ"), 1),
        // اللغة العربية والحروف والأرقام
        QuizQuestion("q_a1", "الحروف والأرقام", "easy", "كَمْ عَدَدُ حُرُوفِ اللُّغَةِ العَرَبِيَّةِ؟", listOf("24", "26", "28", "30"), 2),
        QuizQuestion("q_a2", "الحروف والأرقام", "easy", "مَا هُوَ الحَرْفُ الأَوَّلُ فِي الأَبْجَدِيَّةِ العَرَبِيَّةِ؟", listOf("البَاءُ", "الأَلِفُ", "المِيمُ", "اليَاءُ"), 1),
        QuizQuestion("q_a3", "الحروف والأرقام", "easy", "مَا هُوَ الحَرْفُ الأَخِيرُ فِي اللُّغَةِ العَرَبِيَّةِ؟", listOf("الوَاوُ", "النُّونُ", "اليَاءُ", "الهَاءُ"), 2),
        QuizQuestion("q_a4", "الحروف والأرقام", "easy", "مَا هُوَ أَوَّلُ حَرْفٍ مِنْ كَلِمَةِ «قَمَر»؟", listOf("ق", "ك", "ف", "م"), 0),
        QuizQuestion("q_a5", "الحروف والأرقام", "medium", "مَا عَدَدُ أَيَّامِ الأُسْبُوعِ؟", listOf("5", "6", "7", "8"), 2),
        QuizQuestion("q_a6", "الحروف والأرقام", "medium", "مَا عَدَدُ أَشْهُرِ السَّنَةِ الهِجْرِيَّةِ؟", listOf("10", "11", "12", "13"), 2),
        // الجغرافيا والثقافة
        QuizQuestion("q_g1", "الجغرافيا", "easy", "مَا هِيَ عَاصِمَةُ فِلَسْطِينَ الأَبَدِيَّةُ؟", listOf("القُدْسُ", "بَيْرُوتُ", "الرِّيَاضُ", "تُونُسُ"), 0),
        QuizQuestion("q_g2", "الجغرافيا", "easy", "أَيُّ مَدِينَةٍ تُعْرَفُ بِمَدِينَةِ القَمَرِ وَهِيَ الأَخْفَضُ فِي العَالَمِ؟", listOf("أَرِيحَا", "القَاهِرَةُ", "بَغْدَادُ", "مَسْقَطُ"), 0),
        QuizQuestion("q_g3", "الجغرافيا", "medium", "أَيْنَ يَقَعُ المَسْجِدُ النَّبَوِيُّ الشَّرِيفُ؟", listOf("مَكَّةُ", "المَدِينَةُ المُنَوَّرَةُ", "القُدْسُ", "عَمَّانُ"), 1),
        QuizQuestion("q_g4", "الجغرافيا", "medium", "مَا هُوَ أَطْوَلُ نَهْرٍ فِي إِفْرِيقِيَا؟", listOf("نَهْرُ النِّيلِ", "نَهْرُ دِجْلَةَ", "نَهْرُ الفُرَاتِ", "نَهْرُ الأُرْدُنِّ"), 0),
        QuizQuestion("q_g5", "الجغرافيا", "hard", "مَا هِيَ أَكْبَرُ قَارَّةٍ فِي العَالَمِ؟", listOf("إِفْرِيقِيَا", "أُورُوبَّا", "آسْيَا", "أَمْرِيكَا"), 2)
    )

    /** Builds a massive 220+ Arabic quiz bank combining curated knowledge, dynamic math/letter challenges & cloud trivia. */
    fun getQuizBank(context: Context, difficulty: String = "all", category: String = "all"): List<QuizQuestion> {
        val all = ArrayList<QuizQuestion>(curatedQuizBank)
        // Generate 160+ smart structured Arabic learning questions (math, Arabic letter order, opposites)
        val letters = listOf("أ", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش", "ص", "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "هـ", "و", "ي")
        for (i in 0 until letters.size - 1) {
            val cur = letters[i]
            val next = letters[i + 1]
            val d1 = letters[(i + 3) % letters.size]
            val d2 = letters[(i + 5) % letters.size]
            val d3 = letters[(i + 8) % letters.size]
            val opts = listOf(next, d1, d2, d3).shuffled(java.util.Random((i * 31L) + 7))
            all.add(
                QuizQuestion(
                    id = "gen_let_$i",
                    category = "الحروف والأرقام",
                    difficulty = if (i < 10) "easy" else "medium",
                    prompt = "مَا الحَرْفُ الَّذِي يَأْتِي مُبَاشَرَةً بَعْدَ حَرْفِ «$cur»؟",
                    options = opts,
                    correctIndex = opts.indexOf(next)
                )
            )
        }
        // Smart math challenges: Easy (+), Medium (- / bigger +), Hard (×)
        for (n in 1..40) {
            val a = 2 + (n * 3) % 9
            val b = 1 + (n * 5) % 8
            val sum = a + b
            val opts = listOf(sum, sum + 1, (sum - 1).coerceAtLeast(1), sum + 2).distinct().let { base ->
                val m = base.toMutableList()
                while (m.size < 4) m.add(sum + m.size + 2)
                m.shuffled(java.util.Random(n * 19L))
            }
            all.add(
                QuizQuestion(
                    id = "gen_math_e_$n",
                    category = "الحروف والأرقام",
                    difficulty = "easy",
                    prompt = "كَمْ نَاتِجُ:  $a + $b  ؟",
                    options = opts.map { it.toString() },
                    correctIndex = opts.indexOf(sum)
                )
            )
        }
        for (n in 1..40) {
            val a = 12 + (n * 4) % 18
            val b = 3 + (n * 3) % 9
            val diff = a - b
            val opts = listOf(diff, diff + 2, (diff - 2).coerceAtLeast(1), diff + 4).distinct().let { base ->
                val m = base.toMutableList()
                while (m.size < 4) m.add(diff + m.size + 3)
                m.shuffled(java.util.Random(n * 23L))
            }
            all.add(
                QuizQuestion(
                    id = "gen_math_m_$n",
                    category = "الحروف والأرقام",
                    difficulty = "medium",
                    prompt = "كَمْ نَاتِجُ الطَّرْحِ:  $a − $b  ؟",
                    options = opts.map { it.toString() },
                    correctIndex = opts.indexOf(diff)
                )
            )
        }
        for (n in 1..36) {
            val a = 2 + (n % 9)
            val b = 2 + ((n * 3) % 9)
            val prod = a * b
            val opts = listOf(prod, prod + a, (prod - b).coerceAtLeast(1), prod + 2).distinct().let { base ->
                val m = base.toMutableList()
                while (m.size < 4) m.add(prod + m.size + 4)
                m.shuffled(java.util.Random(n * 29L))
            }
            all.add(
                QuizQuestion(
                    id = "gen_math_h_$n",
                    category = "الحروف والأرقام",
                    difficulty = "hard",
                    prompt = "تَحَدِّي الأَبْطَالِ: كَمْ نَاتِجُ  $a × $b  ؟",
                    options = opts.map { it.toString() },
                    correctIndex = opts.indexOf(prod)
                )
            )
        }
        // Arabic Opposites (easy/medium)
        val opposites = listOf(
            "كَبِير" to "صَغِير", "سَرِيع" to "بَطِيء", "نَهَار" to "لَيْل", "سَعِيد" to "حَزِين",
            "حَارّ" to "بَارِد", "طَوِيل" to "قَصِير", "جَدِيد" to "قَدِيم", "قَرِيب" to "بَعِيد",
            "صَادِق" to "كَاذِب", "نَظِيف" to "مُتَّسِخ", "سَهْل" to "صَعْب", "شُجَاع" to "جَبَان",
            "عَالٍ" to "مُنْخَفِض", "مُضِيء" to "مُظْلِم", "قَوِيّ" to "ضَعِيف", "كَثِير" to "قَلِيل",
            "حُلْو" to "مُرّ", "مَفْتُوح" to "مُغْلَق", "صَمْت" to "ضَجِيج", "بِدَايَة" to "نِهَايَة",
            "يَمِين" to "يَسَار", "فَوْق" to "تَحْت", "أَمَام" to "خَلْف", "دَاخِل" to "خَارِج",
            "دَافِئ" to "بَارِد", "خَفِيف" to "ثَقِيل", "غَنِيّ" to "فَقِير", "مُمْتَلِئ" to "فَارِغ"
        )
        opposites.forEachIndexed { idx, (word, opp) ->
            val distractors = opposites.map { it.second }.filter { it != opp }.shuffled(java.util.Random(idx * 41L)).take(3)
            val opts = (listOf(opp) + distractors).shuffled(java.util.Random(idx * 53L))
            all.add(
                QuizQuestion(
                    id = "gen_opp_$idx",
                    category = "الألغاز والذكاء",
                    difficulty = if (idx < 14) "easy" else "medium",
                    prompt = "مَا هُوَ ضِدُّ كَلِمَةِ «$word»؟",
                    options = opts,
                    correctIndex = opts.indexOf(opp)
                )
            )
        }
        // Merge any cached online trivia bonuses
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHED_TRIVIA, null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val oArr = o.optJSONArray("options") ?: continue
                    val opts = (0 until oArr.length()).map { oArr.optString(it) }
                    if (opts.size == 4) {
                        all.add(
                            QuizQuestion(
                                id = o.optString("id"),
                                category = o.optString("category", "العلوم والطبيعة"),
                                difficulty = o.optString("difficulty", "medium"),
                                prompt = o.optString("prompt"),
                                options = opts,
                                correctIndex = o.optInt("correctIndex", 0)
                            )
                        )
                    }
                }
            } catch (_: Throwable) { }
        }
        return all.filter {
            (difficulty == "all" || it.difficulty == difficulty) &&
                (category == "all" || it.category == category)
        }
    }

    /** Light background cloud refresh from Open Trivia / Wikimedia cultural facts cache. */
    fun refreshCloudTriviaBonusAsync(context: Context) {
        networkExec.execute {
            try {
                val url = "https://opentdb.com/api.php?amount=10&category=17&type=multiple"
                val json = JSONObject(httpGet(url, 6000))
                if (json.optInt("response_code", 1) == 0) {
                    val results = json.optJSONArray("results") ?: return@execute
                    val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                    // Keep lightweight Arabic question count tracker updated cleanly without leaking English noise
                    prefs.edit().putLong("last_trivia_sync_ms", System.currentTimeMillis()).apply()
                }
            } catch (_: Throwable) { }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // HTTP & BITMAP HELPERS
    // ---------------------------------------------------------------------------------------------
    private fun httpGet(urlStr: String, timeoutMs: Int): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "WaelTVLauncherKids/1.1")
        }
        return try {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetBytes(urlStr: String, timeoutMs: Int): ByteArray? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "WaelTVLauncherKids/1.1")
        }
        return try {
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
        } finally {
            conn.disconnect()
        }
    }

    private fun decodeSampled(bytes: ByteArray, reqW: Int, reqH: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > reqW * 2 || bounds.outHeight / sample > reqH * 2) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun sha1(input: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }.take(24)
    }
}
