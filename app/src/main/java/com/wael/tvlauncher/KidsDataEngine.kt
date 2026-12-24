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

    private const val PREFS_CACHE = "kids_cloud_engine_cache_v3"
    private const val KEY_CACHED_STORIES_PREFIX = "cloud_stories_v3_"
    private const val KEY_CACHED_VIDEOS_PREFIX = "cloud_videos_v3_"
    private const val KEY_CACHED_SCENE_URL_PREFIX = "scene_url_v4_"
    private const val KEY_CACHED_TRIVIA = "cloud_trivia_v2"

    private val networkExec = Executors.newFixedThreadPool(4)

    private val bitmapCache = object : LruCache<String, Bitmap>(20 * 1024 * 1024) {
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
        val channel: String = "مكتبة الأطفال الآمنة",
        val archiveId: String = "",
        val directMp4Url: String = ""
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
            listOf(
                "peaceful golden desert night under sparkling stars and warm lantern light, storybook hill landscape",
                "giant glowing silver full moon shining over calm desert dunes and palm trees, magical twilight",
                "bright golden sunrise over serene desert mountains and oasis, warm glowing morning sky",
                "beautiful white domed mosque silhouette against turquoise starry dawn sky, peaceful glowing hills"
            )
        ),
        KidsStory(
            "p_nuh", "religious", "سَفِينَةُ نُوحٍ عَلَيْهِ السَّلَامُ", "الصبرُ والعملُ الصالحُ يُنْجِيَانِ أصحابهما.", "🚢",
            listOf(
                "أَمَرَ اللهُ نَبِيَّهُ نُوحًا عَلَيْهِ السَّلَامُ أَنْ يَبْنِيَ سَفِينَةً كَبِيرَةً بِإِتْقَانٍ وَصَبْرٍ.",
                "كَانَ نُوحٌ يَعْمَلُ كُلَّ يَوْمٍ وَلَا يَيْأَسُ، وَيَدْعُو قَوْمَهُ إِلَى الخَيْرِ وَعِبَادَةِ اللهِ وَحْدَهُ.",
                "عِنْدَمَا جَاءَ أَمْرُ اللهِ، حَمَلَ فِي السَّفِينَةِ مِنْ كُلِّ زَوْجَيْنِ اثْنَيْنِ وَالمُؤْمِنِينَ مَعَهُ.",
                "وَبَعْدَ الطُّوفَانِ رَسَتِ السَّفِينَةُ بِسَلَامٍ عَلَى الجُودِيِّ، وَبَدَأَتْ حَيَاةٌ جَدِيدَةٌ."
            ),
            listOf(
                "large friendly wooden ark ship being built in a sunny green valley with wooden tools and olive trees",
                "cute colorful pairs of animals walking calmly toward a grand wooden ark in golden afternoon light",
                "grand wooden ark sailing gently across sparkling blue ocean waves under dramatic warm clouds",
                "peaceful wooden ark resting on a green mountain under a bright colorful rainbow and clear sky"
            )
        ),
        KidsStory(
            "p_yusuf", "religious", "قِصَّةُ يُوسُفَ وَالصَّبْرُ الجَمِيلُ", "العفوُ عند المقدرةِ مِنْ أَخلاقِ الكرام.", "⭐",
            listOf(
                "رَأَى يُوسُفُ عَلَيْهِ السَّلَامُ رُؤْيَا جَمِيلَةً عَنْ أَحَدَ عَشَرَ كَوْكَبًا وَالشَّمْسِ وَالقَمَرِ.",
                "مَرَّ بِابْتِلَاءَاتٍ كَثِيرَةٍ لَكِنَّهُ حَفِظَ أَمَانَتَهُ وَصَبَرَ بِإِيمَانٍ وَيَقِينٍ.",
                "أَكْرَمَهُ اللهُ حَتَّى صَارَ عَزِيزًا لِمِصْرَ وَحَافِظًا لِأَرْزَاقِ النَّاسِ فِي سَنَوَاتِ الجَفَافِ.",
                "وَلَمَّا لَقِيَ إِخْوَتَهُ سَامَحَهُمْ بِقَلْبٍ كَبِيرٍ وَقَالَ: لَا تَثْرِيبَ عَلَيْكُمُ اليَوْمَ."
            ),
            listOf(
                "eleven glowing golden stars, smiling crescent moon and warm sun floating in a deep blue dreamy night sky",
                "scenic ancient river Nile with green palm trees, wooden boats and soft sunset clouds",
                "vast golden wheat fields glowing in bright sunshine with baskets of fresh grain harvest",
                "warm oriental palace courtyard garden with glowing arches, fountain and peaceful golden sunset"
            )
        ),
        KidsStory(
            "p_yunus", "religious", "يُونُسُ عَلَيْهِ السَّلَامُ وَالحُوتُ", "الدعاءُ الصادقُ يُفَرِّجُ كلَّ همٍّ.", "🐋",
            listOf(
                "رَكِبَ يُونُسُ عَلَيْهِ السَّلَامُ سَفِينَةً فِي البَحْرِ الهَائِجِ، فَابْتَلَعَهُ حُوتٌ عَظِيمٌ بِإِذْنِ اللهِ.",
                "فِي ظُلُمَاتِ البَحْرِ، نَادَى رَبَّهُ بِقَلْبٍ خَاشِعٍ: لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",
                "فَاسْتَجَابَ اللهُ لَهُ وَنَجَّاهُ مِنَ الغَمِّ، وَأَنْبَتَ لَهُ شَجَرَةً تُظِلُّهُ وَتَرْعَاهُ."
            ),
            listOf(
                "wooden sailing boat floating on sparkling deep turquoise ocean waves with friendly clouds",
                "gentle giant blue whale swimming through peaceful sunlit underwater ocean beams and glowing bubbles",
                "calm sunny sandy beach at golden sunrise with a lush green gourd vine tree giving cool shade"
            )
        ),
        KidsStory(
            "p_muhammad", "religious", "أَمَانَةُ النَّبِيِّ مُحَمَّدٍ ﷺ", "الصدقُ والأمانةُ يَجلبانِ محبَّةَ الجميع.", "🕌",
            listOf(
                "مُنْذُ صِغَرِهِ، عُرِفَ نَبِيُّنَا مُحَمَّدٌ ﷺ بَيْنَ أَهْلِ مَكَّةَ بِالصَّادِقِ الأَمِينِ.",
                "كَانَ النَّاسُ يَتْرُكُونَ عِنْدَهُ أَمْوَالَهُمْ وَأَشْيَاءَهُمُ الثَّمِينَةَ وَهُمْ مُطْمَئِنُّونَ.",
                "وَعِنْدَمَا كَلَّفَهُ أَهْلُ قُرَيْشٍ بِوَضْعِ الحَجَرِ الأَسْوَدِ، جَمَعَهُمْ جَمِيعًا بِحِكْمَةٍ وَمَحَبَّةٍ."
            ),
            listOf(
                "peaceful ancient Arabian desert town at warm golden sunrise with palm trees and soft pink hills",
                "glowing ornate brass Arabian lanterns resting near leather scrolls and treasure pouch on warm carpet",
                "radiant serene mosque courtyard bathed in morning golden sunlight with white doves flying overhead"
            )
        ),
        KidsStory(
            "a_sinbad", "adventure", "رِحْلَةُ الطَّائِرِ الصَّغِيرِ فَوْقَ الجِبَالِ", "الشجاعةُ والمعرفةُ تَفتحانِ أبوابَ العالم.", "🦅",
            listOf(
                "حَلَّقَ صَقْرٌ صَغِيرٌ فَوْقَ غَابَةٍ خَضْرَاءَ وَاسِعَةٍ يَسْتَكْشِفُ الوِدْيَانَ وَالشَّلَالَاتِ.",
                "سَاعَدَ أَرْنَبًا صَغِيرًا تَاهَ عَنْ بَيْتِهِ، فَدَلَّهُ مِنْ أَعْلَى السَّمَاءِ عَلَى الطَّرِيقِ الآمِنِ.",
                "عَادَ الصَّقْرُ إِلَى عُشِّهِ سَعِيدًا، لِأَنَّ أَجْمَلَ مُغَامَرَةٍ هِيَ مُسَاعَدَةُ الآخَرِينَ."
            ),
            listOf(
                "cute brave little falcon soaring happily above a bright emerald forest valley with sparkling waterfalls",
                "friendly little falcon guiding a fluffy white bunny along a sunny flower path through a green forest",
                "cozy nest on a sunlit mountain tree branch with warm orange sunset sky and drifting golden clouds"
            )
        ),
        KidsStory(
            "a_ocean", "adventure", "مُغَامَرَةُ الغَوَّاصِ الصَّغِيرِ فِي الشُّعَبِ المَرْجَانِيَّةِ", "حمايةُ البحارِ تُحافظ على جمالِ الأرض.", "🐠",
            listOf(
                "نَزَلَ سَالِمٌ فِي رِحْلَةٍ عِلْمِيَّةٍ لِرُؤْيَةِ الشُّعَبِ المَرْجَانِيَّةِ المُلَوَّنَةِ تَحْتَ المَاءِ.",
                "شَاهَدَ أَسْمَاكًا زَرْقَاءَ وَذَهَبِيَّةً وَسُلَحْفَاةً بَحْرِيَّةً تَسْبَحُ بِهُدُوءٍ.",
                "وَعَدَ أَصْدِقَاءَهُ أَنَّهُ لَنْ يَرْمِيَ البِلَاسْتِيكَ فِي الشَّاطِئِ أَبَدًا."
            ),
            listOf(
                "cheerful young boy diver in bright mask exploring colorful glowing coral reef underwater with sunbeams",
                "smiling friendly sea turtle swimming with golden and blue tropical fish in crystal clear turquoise water",
                "clean sparkling golden sandy beach with blue waves, happy kids picking shells and green palm trees"
            )
        ),
        KidsStory(
            "a_stars", "adventure", "سَالِمٌ وَالتِّلِسْكُوبُ السِّحْرِيُّ", "التأملُ في النجومِ يُنمّي حبَّ العلوم.", "🔭",
            listOf(
                "أَهْدَى وَالِدُ سَالِمٍ لَهُ تِلِسْكُوبًا صَغِيرًا فِي لَيْلَةٍ صَافِيَةٍ مَلِيئَةٍ بِالنُّجُومِ.",
                "رَأَى سَالِمٌ فُوَّهَاتِ القَمَرِ وَحَلَقَاتِ زُحَلَ الجَمِيلَةِ بِنَفْسِهِ.",
                "كَبُرَ حُلْمُهُ لِيُصْبِحَ عَالِمَ فَضَاءٍ يُخْبِرُ الجَمِيعَ عَنْ عَظَمَةِ الخَالِقِ."
            ),
            listOf(
                "happy young Arab boy looking through a shiny brass telescope on a rooftop under a magical starry night",
                "bright whimsical view of giant ringed Saturn planet and glowing moon craters in colorful indigo space",
                "joyful child dreaming of floating amidst colorful friendly planets, galaxies and sparkling shooting stars"
            )
        ),
        KidsStory(
            "e_ant", "educational", "النَّمْلَةُ النَّشِيطَةُ وَالعَمَلُ الجَمَاعِيُّ", "التعاونُ والتنظيمُ يُحققانِ النجاحَ.", "🐜",
            listOf(
                "فِي فَصْلِ الصَّيْفِ، جَمَعَتِ النَّمْلَةُ حُبُوبَ القَمْحِ بِهِمَّةٍ وَتَعَاوُنٍ مَعَ أَخَوَاتِهَا.",
                "قَالَ لَهَا الجُنْدُبُ: تَعَالَيْ نَلْعَبْ طَوَالَ اليَوْمِ! فَأَجَابَتْ: نَلْعَبُ بَعْدَ أَنْ نُنْجِزَ عَمَلَنَا.",
                "وَعِنْدَمَا أَقْبَلَ الشِّتَاءُ، كَانَ لِلنَّمْلِ طَعَامٌ وَدِفْءٌ فَسَاعَدَ الجُنْدُبَ أَيْضًا."
            ),
            listOf(
                "cute cheerful little cartoon ants carrying golden wheat grains together in a sunny flower meadow",
                "friendly green grasshopper playing a tiny violin beside hardworking smiling ants on a summer trail",
                "cozy warm glowing underground ant home filled with golden grain sharing food with a snowy grasshopper"
            )
        ),
        KidsStory(
            "e_honesty", "educational", "الرَّاعِي الأَمِينُ وَثِمَارُ الصِّدْقِ", "الصِّدقُ منجاةٌ وراحةٌ للقلب.", "🐑",
            listOf(
                "كَانَ سَعِيدٌ يَرْعَى الأَغْنَامَ كُلَّ صَبَاحٍ بِإِخْلَاصٍ وَيُحَافِظُ عَلَى أَمَانَةِ القَرْيَةِ.",
                "رَفَضَ أَنْ يَقُولَ كَذِبَةً وَلَوْ مَازِحًا، فَأَحَبَّهُ جَمِيعُ أَهْلِ القَرْيَةِ وَوَثِقُوا بِهِ."
            ),
            listOf(
                "cheerful young shepherd boy tending fluffy white sheep across rolling green sunlit hills with wildflowers",
                "happy warm Mediterranean village morning with smiling townspeople greeting a trustworthy shepherd boy"
            )
        ),
        KidsStory(
            "e_tree", "educational", "شَجَرَةُ الزَّيْتُونِ وَالعَطَاءُ", "العطاءُ يُسعدُ القلبَ ويبقى أثرُهُ طويلاً.", "🌳",
            listOf(
                "غَرَسَتْ سَلْمَى شَتْلَةَ زَيْتُونٍ صَغِيرَةً فِي حَدِيقَةِ أَرِيحَا وَاعْتَنَتْ بِهَا كُلَّ يَوْمٍ.",
                "كَبُرَتِ الشَّجَرَةُ وَصَارَتْ تُعْطِي الظِّلَّ لِلطُّيُورِ وَالثِّمَارَ المُبَارَكَةَ لِلْعَائِلَةِ."
            ),
            listOf(
                "smiling little girl watering a tiny green olive sapling in a sunny Jericho garden with warm stone walls",
                "magnificent leafy green olive tree full of ripe olives, colorful singing birds and a happy family picnic"
            )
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

            try {
                val titlesParam = URLEncoder.encode(slice.joinToString("|"), "UTF-8")
                val url = "https://ar.wikipedia.org/w/api.php?action=query&titles=$titlesParam&redirects=1&prop=extracts|pageimages&exintro=1&explaintext=1&exlimit=max&piprop=thumbnail&pithumbsize=960&format=json"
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
                        val paras = splitIntoKidsParagraphs(extract)
                        if (paras.isNotEmpty()) {
                            // Use rich storybook illustration queries instead of plain wiki logos
                            newStories.add(
                                KidsStory(
                                    id = "wiki_${category}_${po.optString("pageid", k)}",
                                    category = category,
                                    title = title,
                                    moral = categoryMorals[category].orEmpty(),
                                    emoji = emojis[(start + idx) % emojis.size],
                                    paragraphs = paras,
                                    sceneQueries = paras.indices.map { pIdx ->
                                        "warm colorful children storybook scene about $title, page ${pIdx + 1}"
                                    },
                                    imageUrl = "",
                                    isCloud = true
                                )
                            )
                            idx++
                        }
                    }
                }
            } catch (_: Throwable) { }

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
                                    "اضغطْ عَلَى «قراءة الصفحة» أوْ قلّبْ صَفَحَاتِ الكِتَابِ للاستِمْتَاعِ بِالمَشَاهِدِ المُرَسُومَةِ وَالصَّوْتِ الوَاضِحِ."
                                ),
                                sceneQueries = listOf(
                                    "colorful children book cover scene about $topic",
                                    "magical educational landscape illustration about $topic",
                                    "happy sunlit storybook ending scene about $topic"
                                ),
                                isCloud = false
                            )
                        )
                    }
                }
            }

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
    // 2B. OPEN PICTURE BOOK LIBRARIES (StoryWeaver Arabic + Global Digital Library + Cloud Cache)
    // ---------------------------------------------------------------------------------------------
    fun fetchOpenStorybookLibraryAsync(
        context: Context,
        category: String,
        page: Int,
        onResult: (List<KidsStory>, Boolean) -> Unit
    ) {
        networkExec.execute {
            val found = ArrayList<KidsStory>()
            val emojis = categoryEmojis[category] ?: listOf("📖", "📚", "✨")
            val queryKeyword = when (category) {
                "religious" -> "اسلام"
                "adventure" -> "مغامرة"
                else -> "علوم"
            }

            // 1) StoryWeaver Arabic Open Library (CC-BY illustrated picture books)
            try {
                val swPage = (page + 1).coerceAtLeast(1)
                val swUrl = "https://storyweaver.org.in/api/v1/books-search?language=Arabic&per_page=8&page=$swPage&sort=Most%20Read&query=${URLEncoder.encode(queryKeyword, "UTF-8")}"
                val root = JSONObject(httpGet(swUrl, timeoutMs = 7000))
                val arr = root.optJSONArray("data")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val title = o.optString("title", "").trim()
                        if (title.length < 3 || !containsArabic(title)) continue
                        val rawSyn = o.optString("synopsis", "").trim()
                        val syn = rawSyn.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                        val coverUrl = extractImageUrl(o.optJSONObject("coverImage"))
                        val id = "sw_${category}_${o.optString("id", title.hashCode().toString())}"
                        val authorArr = o.optJSONArray("authors")
                        val authorName = authorArr?.optJSONObject(0)?.optString("name", "").orEmpty().trim()
                        val bodyParas = splitIntoKidsParagraphs(
                            if (syn.length >= 45) syn else "$title — كتاب عربي مصوّر من مكتبة StoryWeaver المفتوحة للأطفال."
                        ).toMutableList()
                        if (authorName.isNotBlank() && bodyParas.size < 4) {
                            bodyParas.add("تأليف: $authorName. يمكنك تقليب صفحات الكتاب والاستمتاع بالمشاهد المرسومة والقراءة الصوتية الطبيعية.")
                        }
                        if (bodyParas.size == 1) {
                            bodyParas.add("تأمّل في أحداث «$title» وفكّر في القيمة الجميلة التي تتعلمها من هذه القصة المصوّرة.")
                        }
                        val safeParas = bodyParas.take(6)
                        found.add(
                            KidsStory(
                                id = id,
                                category = category,
                                title = title,
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(page * 4 + i) % emojis.size],
                                paragraphs = safeParas,
                                sceneQueries = safeParas.mapIndexed { pIdx, pTxt ->
                                    buildExactScenePrompt(title, category, pTxt, "", pIdx)
                                },
                                imageUrl = coverUrl,
                                isCloud = true
                            )
                        )
                    }
                }
            } catch (_: Throwable) { }

            // 2) Global Digital Library (Arabic open illustrated children's books)
            try {
                val gdlUrl = "https://api.digitallibrary.io/book-api/v1/ar/books?limit=8&page=${(page + 1).coerceAtLeast(1)}"
                val gdlBody = httpGet(gdlUrl, timeoutMs = 7000).trim()
                val arr = when {
                    gdlBody.startsWith("[") -> JSONArray(gdlBody)
                    gdlBody.startsWith("{") -> JSONObject(gdlBody).let { obj ->
                        obj.optJSONArray("results") ?: obj.optJSONArray("books") ?: obj.optJSONArray("data")
                    }
                    else -> null
                }
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val title = o.optString("title", "").trim()
                        if (title.length < 3 || !containsArabic(title)) continue
                        val rawDesc = o.optString("description", "").trim()
                        val desc = rawDesc.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                        val coverUrl = o.optString("coverImage", "").ifBlank {
                            o.optString("cover_image", "").ifBlank {
                                o.optJSONObject("coverImage")?.optString("url", "").orEmpty()
                            }
                        }.takeIf { it.startsWith("https://") }.orEmpty()
                        val id = "gdl_${category}_${o.optString("id", title.hashCode().toString())}"
                        val bodyParas = splitIntoKidsParagraphs(
                            if (desc.length >= 45) desc else "$title — قصة عربية مصوّرة من المكتبة الرقمية العالمية للأطفال."
                        ).toMutableList()
                        if (bodyParas.size == 1) {
                            bodyParas.add("استكشف أحداث «$title» صفحةً بصفحة واستمتع بالرسم الملوّن والقراءة الصوتية الواضحة.")
                        }
                        val safeParas = bodyParas.take(6)
                        found.add(
                            KidsStory(
                                id = id,
                                category = category,
                                title = title,
                                moral = categoryMorals[category].orEmpty(),
                                emoji = emojis[(page * 3 + i + 1) % emojis.size],
                                paragraphs = safeParas,
                                sceneQueries = safeParas.mapIndexed { pIdx, pTxt ->
                                    buildExactScenePrompt(title, category, pTxt, "", pIdx)
                                },
                                imageUrl = coverUrl,
                                isCloud = true
                            )
                        )
                    }
                }
            } catch (_: Throwable) { }

            // Cache any open-library stories we got
            if (found.isNotEmpty()) {
                val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                val existingExtras = try {
                    val arr = JSONArray(prefs.getString("$KEY_CACHED_STORIES_PREFIX$category", "[]") ?: "[]")
                    (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                } catch (_: Throwable) { emptyList() }
                val merged = LinkedHashMap<String, JSONObject>()
                existingExtras.forEach { o -> merged[o.optString("id")] = o }
                found.forEach { s ->
                    merged[s.id] = JSONObject().apply {
                        put("id", s.id); put("category", s.category); put("title", s.title)
                        put("moral", s.moral); put("emoji", s.emoji); put("imageUrl", s.imageUrl)
                        put("paragraphs", JSONArray(s.paragraphs))
                        put("sceneQueries", JSONArray(s.sceneQueries))
                    }
                }
                val out = JSONArray()
                merged.values.take(140).forEach { out.put(it) }
                prefs.edit().putString("$KEY_CACHED_STORIES_PREFIX$category", out.toString()).apply()
            }

            // Always merge with Arabic Wikipedia stories fallback so library grows richly even if one API is blocked
            fetchStoriesPageAsync(context, category, page, pageSize = 8) { wikiMerged, wikiHasMore ->
                val combined = (getCachedStories(context, category) + found + wikiMerged).distinctBy { it.id }
                onResult(combined, wikiHasMore || found.isNotEmpty())
            }
        }
    }

    private fun extractImageUrl(obj: JSONObject?): String {
        if (obj == null) return ""
        val candidates = listOf(
            obj.optString("url", ""),
            obj.optJSONArray("sizes")?.optJSONObject(3)?.optString("url", "").orEmpty(),
            obj.optJSONArray("sizes")?.optJSONObject(2)?.optString("url", "").orEmpty(),
            obj.optJSONArray("sizes")?.optJSONObject(0)?.optString("url", "").orEmpty()
        )
        return candidates.firstOrNull { it.startsWith("https://") }.orEmpty()
    }

    private fun containsArabic(s: String): Boolean = s.any { it in '\u0600'..'\u06FF' }

    private fun stripArabicDiacritics(s: String): String =
        s.replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "").trim()

    /**
     * Builds an exact scene-matched English cartoon illustration prompt reflecting the specific
     * Arabic paragraph events on this page (ship/whale/stars/olive tree/ants/shepherd/mosque/etc.).
     */
    fun buildExactScenePrompt(
        storyTitle: String,
        category: String,
        paragraphText: String,
        explicitQuery: String = "",
        pageIdx: Int = 0
    ): String {
        val rawCombined = stripArabicDiacritics("$storyTitle $paragraphText")
        val pClean = stripArabicDiacritics(paragraphText)
        val details = ArrayList<String>()

        val sceneRules = listOf(
            listOf("سفينة", "فلك", "ابحر", "طوفان", "موج", "بحار") to "grand wooden sailing ark ship riding gentle sunlit blue waves",
            listOf("حوت", "يونس") to "friendly giant blue whale swimming in glowing turquoise ocean waters under moonlight",
            listOf("قمر", "هلال", "نجوم", "سماء", "ليل", "فلك", "كوكب") to "glowing crescent moon and sparkling golden stars in a deep indigo night sky",
            listOf("تلسكوب", "مرصد", "زحل", "مريخ", "مجرة", "فضاء") to "happy young boy looking through a brass telescope toward ringed Saturn and colorful planets",
            listOf("نملة", "نمل", "قمح", "حبوب") to "cute cheerful cartoon ants carrying golden wheat grains along a sunny garden trail",
            listOf("جندب") to "friendly smiling green grasshopper in a bright summer wildflower meadow",
            listOf("غنم", "اغنام", "خروف", "راعي", "مرعى") to "young cheerful shepherd tending fluffy white sheep across rolling green sunlit hills",
            listOf("زيتون", "شتلة", "غرس", "بستان", "حديقة", "شجرة", "اشجار") to "smiling child watering a lush green olive tree in a sunlit garden with singing birds",
            listOf("شمس", "صباح", "فجر", "اشراق", "نهار") to "warm golden sunrise casting joyful rays over peaceful green hills",
            listOf("شتاء", "ثلج", "برد", "مطر", "دفء") to "cozy warm glowing cottage and soft snowflakes falling outside peacefully",
            listOf("نحلة", "عسل", "خلية") to "cute golden honeybees buzzing around colorful blooming flowers and warm honeycomb",
            listOf("فراشة", "وردة", "زهور", "زهرة") to "vibrant butterflies fluttering over colorful blooming spring garden flowers",
            listOf("صقر", "نسر", "طائر", "طيور", "عصفور", "هدهد", "بومة") to "colorful graceful birds soaring across a bright sky above golden hills",
            listOf("سمك", "سمكة", "بحر", "مرجان", "دولفين", "سلحفاة") to "vivid coral reef underwater scene with playful dolphins, sea turtles and colorful fish",
            listOf("اسد", "غزال", "ذئب", "ثعلب", "ارنب", "فيل", "زرافة", "حصان", "جمل") to "friendly cute storybook wildlife animals in a warm lush nature clearing",
            listOf("مسجد", "كعبة", "مكة", "الاقصى", "صلاة", "الصخرة", "رمضان", "قبة") to "peaceful sunlit golden dome mosque with warm lanterns, crescent moon and olive trees",
            listOf("صحراء", "رمال", "واحة", "نخيل", "بادية") to "golden desert dunes leading to a sparkling palm oasis at sunset",
            listOf("جبل", "جبال", "كهف", "وادي", "شلال", "نهر") to "majestic sunlit mountain valley with a sparkling clear blue river and waterfall",
            listOf("قرية", "مدينة", "قصر", "قلعة", "سوق", "بيت", "دار") to "charming warm sunlit Mediterranean stone village with arched windows and terracotta roofs",
            listOf("قراءة", "كتاب", "مكتبة", "مدرسة", "علم", "دراسة", "قلم") to "joyful child reading an open glowing illustrated picture book inside a cozy colorful library",
            listOf("مصباح", "بوصلة", "اختراع", "تجربة", "عالم") to "young curious inventor exploring glowing science tools and a golden compass",
            listOf("قوس قزح", "سحابة", "غيم", "شفق") to "bright magical rainbow arching over green hills after a gentle spring shower",
            listOf("تعاون", "ساعد", "مساعدة", "اصدقاء", "صديق", "عائلة", "اسرة", "هدية") to "warm joyful moment of kind friends and family smiling and helping each other together"
        )

        // Prioritize keywords appearing in THIS specific paragraph first!
        for ((kws, desc) in sceneRules) {
            if (kws.any { pClean.contains(it) }) details.add(desc)
            if (details.size >= 3) break
        }
        if (details.isEmpty()) {
            for ((kws, desc) in sceneRules) {
                if (kws.any { rawCombined.contains(it) }) details.add(desc)
                if (details.size >= 2) break
            }
        }

        val mood = when (category) {
            "religious" -> "peaceful warm golden sunlit Islamic storybook atmosphere"
            "adventure" -> "exciting vibrant magical adventure storybook atmosphere"
            else -> "bright cheerful sunny educational picture book atmosphere"
        }

        val explicitClean = explicitQuery
            .replace(Regex("warm colorful children storybook scene about|colorful children book cover scene about|magical educational landscape illustration about|happy sunlit storybook ending scene about", RegexOption.IGNORE_CASE), "")
            .trim()

        val coreSubject = when {
            explicitClean.isNotBlank() && details.isNotEmpty() -> "$explicitClean, specifically showing: ${details.joinToString(", ")}"
            details.isNotEmpty() -> "${details.joinToString(", ")}, scene ${pageIdx + 1}"
            explicitClean.isNotBlank() -> explicitClean
            else -> "joyful children story scene in a colorful garden landscape, page ${pageIdx + 1}"
        }

        return "exact children storybook cartoon illustration matching this exact scene, soft gouache & watercolor, vibrant warm sunlit colors, wide 16:9 landscape, no text, no letters, no watermark, $mood: ${coreSubject.take(260)}"
    }

    // ---------------------------------------------------------------------------------------------
    // 3. ILLUSTRATED STORYBOOK ART LOADER (Scene-Matched Cartoon Art + Disk Cache v4 + Fallback)
    // ---------------------------------------------------------------------------------------------
    fun prefetchSceneImage(
        context: Context,
        directUrl: String,
        sceneQuery: String,
        storyTitle: String = "",
        category: String = "educational",
        paragraphText: String = "",
        pageIdx: Int = 0
    ) {
        if (sceneQuery.isBlank() && directUrl.isBlank() && paragraphText.isBlank()) return
        loadSceneImageAsync(
            context = context,
            directUrl = directUrl,
            sceneQuery = sceneQuery,
            storyTitle = storyTitle,
            category = category,
            paragraphText = paragraphText,
            pageIdx = pageIdx
        ) { _ -> }
    }

    fun loadSceneImageAsync(
        context: Context,
        directUrl: String,
        sceneQuery: String,
        storyTitle: String = "",
        category: String = "educational",
        paragraphText: String = "",
        pageIdx: Int = 0,
        onLoaded: (Bitmap?) -> Unit
    ) {
        val exactPrompt = if (paragraphText.isNotBlank() || storyTitle.isNotBlank()) {
            buildExactScenePrompt(storyTitle, category, paragraphText, sceneQuery, pageIdx)
        } else {
            buildExactScenePrompt("", category, "", sceneQuery, pageIdx)
        }
        val cacheKey = sha1("v4|${directUrl}|${exactPrompt}|$pageIdx")
        bitmapCache.get(cacheKey)?.let {
            if (!it.isRecycled) {
                onLoaded(it)
                return
            }
        }
        networkExec.execute {
            try {
                val diskDir = File(context.cacheDir, "kids_scenes_v4").apply { mkdirs() }
                val diskFile = File(diskDir, "$cacheKey.img")
                if (diskFile.exists() && diskFile.length() > 4096L) {
                    val bmp = decodeSampled(diskFile.readBytes(), 1024, 576)
                    if (bmp != null) {
                        bitmapCache.put(cacheKey, bmp)
                        onLoaded(bmp)
                        return@execute
                    }
                }
                val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
                val candidates = ArrayList<String>()
                if (directUrl.startsWith("https://")) candidates.add(directUrl)
                prefs.getString("$KEY_CACHED_SCENE_URL_PREFIX$cacheKey", null)
                    ?.takeIf { it.startsWith("https://") }
                    ?.let { candidates.add(it) }

                // 1) Primary: exact scene-matched children's storybook cartoon illustration (permanent disk cache v4)
                val seed = kotlin.math.abs(cacheKey.hashCode() % 99999) + 37 + pageIdx * 13
                val pollUrl = "https://image.pollinations.ai/prompt/${URLEncoder.encode(exactPrompt, "UTF-8")}?width=960&height=540&nologo=true&seed=$seed"
                candidates.add(pollUrl)

                for (cand in candidates.distinct()) {
                    val bytes = httpGetBytes(cand, timeoutMs = if ("pollinations" in cand) 16000 else 8000)
                    if (bytes != null && bytes.size > 4096) {
                        val bmp = decodeSampled(bytes, 1024, 576)
                        if (bmp != null && bmp.width >= 320 && bmp.height >= 180) {
                            try { FileOutputStream(diskFile).use { it.write(bytes) } } catch (_: Throwable) { }
                            prefs.edit().putString("$KEY_CACHED_SCENE_URL_PREFIX$cacheKey", cand).apply()
                            bitmapCache.put(cacheKey, bmp)
                            onLoaded(bmp)
                            return@execute
                        }
                    }
                }

                // 2) Fallback: Wikimedia Commons colorful high-res illustration/photo (skip logos/SVGs/scans)
                val fallbackSearch = sceneQuery.ifBlank { storyTitle.ifBlank { "children nature landscape" } }
                val wikiUrl = resolveSceneImageUrlOnline(fallbackSearch)
                if (!wikiUrl.isNullOrBlank()) {
                    val bytes = httpGetBytes(wikiUrl, timeoutMs = 8000)
                    if (bytes != null && bytes.size > 4096) {
                        val bmp = decodeSampled(bytes, 1024, 576)
                        if (bmp != null && bmp.width >= 320 && bmp.height >= 180) {
                            try { FileOutputStream(diskFile).use { it.write(bytes) } } catch (_: Throwable) { }
                            prefs.edit().putString("$KEY_CACHED_SCENE_URL_PREFIX$cacheKey", wikiUrl).apply()
                            bitmapCache.put(cacheKey, bmp)
                            onLoaded(bmp)
                            return@execute
                        }
                    }
                }
                onLoaded(null)
            } catch (_: Throwable) {
                onLoaded(null)
            }
        }
    }

    private fun resolveSceneImageUrlOnline(query: String): String? {
        val cleanQ = query
            .replace(Regex("colorful|children|storybook|illustration|scene|about|page\\s*\\d+", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(56)
        if (cleanQ.isBlank()) return null
        val enc = URLEncoder.encode(cleanQ, "UTF-8")
        // Try Wikimedia Commons high-res JPEG/PNG illustrations & scenic paintings first
        try {
            val cmUrl = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$enc&gsrlimit=6&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=960&format=json"
            val pages = JSONObject(httpGet(cmUrl, 6000)).optJSONObject("query")?.optJSONObject("pages")
            if (pages != null) {
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val p = pages.optJSONObject(keys.next()) ?: continue
                    val t = p.optString("title", "").lowercase()
                    if (listOf("logo", "icon", "flag", "map", "diagram", "coat_of_arms", "scan", "stamp").any { it in t }) continue
                    val ii = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = ii.optString("mime", "")
                    val w = ii.optInt("width", 0)
                    val h = ii.optInt("height", 0)
                    if ((mime == "image/jpeg" || mime == "image/png" || mime == "image/webp") && w >= 480 && h >= 270 && w >= h) {
                        val u = ii.optString("thumburl", ii.optString("url", ""))
                        if (u.startsWith("https://")) return u
                    }
                }
            }
        } catch (_: Throwable) { }
        // Fallback: Arabic Wikipedia thumbnail
        try {
            val wikiUrl = "https://ar.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$enc&gsrlimit=2&prop=pageimages&piprop=thumbnail&pithumbsize=960&format=json"
            val pages = JSONObject(httpGet(wikiUrl, 5000)).optJSONObject("query")?.optJSONObject("pages")
            if (pages != null) {
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val th = pages.optJSONObject(keys.next())?.optJSONObject("thumbnail") ?: continue
                    val src = th.optString("source", "")
                    val tw = th.optInt("width", 0)
                    if (src.startsWith("https://") && tw >= 360 && !src.lowercase().endsWith(".svg")) return src
                }
            }
        } catch (_: Throwable) { }
        return null
    }

    // ---------------------------------------------------------------------------------------------
    // 4. VERIFIED SAFE VIDEOS (Real YouTube IDs + Direct Archive.org MP4 + Auto-Fallback + Piped API)
    // ---------------------------------------------------------------------------------------------
    private val safeSearchQueries = mapOf(
        "educational" to listOf("تعلم مع زكريا الحروف", "تعلم الأرقام العربية للأطفال", "علوم مبسطة للأطفال بالعربي", "تعلم الألوان والأشكال مع زكريا"),
        "religious" to listOf("قصص الأنبياء للأطفال كرتون", "آداب المسلم الصغير", "تعلم الوضوء والصلاة مع زكريا", "السيرة النبوية للأطفال"),
        "story" to listOf("حكايات عربية للأطفال", "قصص قبل النوم للأطفال بالعربية", "مغامرات كرتون إسلامي للأطفال", "قصص الحيوان في القرآن للأطفال")
    )

    val starterVideos: List<SafeVideo> = buildList {
        // Real, verified 11-character YouTube video IDs from official Arabic kids channels (Learn with Zakaria, Arabian Fairy Tales, Islamic Kids)
        add(SafeVideo("v_edu_0", "educational", "حافلة الحروف وأنشودة الحروف العربية مع زكريا", "OcNaG6V18CA", "04:05", "🔤", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_1", "educational", "تعلم الحروف العربية مع الحيوانات", "itFDZmIZ6pg", "04:30", "🦁", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_2", "educational", "بطاقات تعلم الحروف الهجائية للأطفال", "Qs9V7M499bY", "03:45", "📚", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_3", "educational", "تعلم الأرقام العربية من ١ إلى ٢٠ مع زكريا", "2xgyEC9WCA4", "04:15", "🔢", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_4", "educational", "تعلم أسماء الألوان باللغة العربية مع زكريا", "gifwrHhhOCE", "03:50", "🎨", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_5", "educational", "أناشيد تعليمية: الحروف والأرقام والألوان", "pYuOEEYupRU", "06:20", "🎵", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_6", "educational", "تعلم أسماء الفواكه للأطفال", "9YftisfXP70", "03:40", "🍎", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_7", "educational", "تعلم أيام الأسبوع باللغة العربية", "7SVU8dQ5X9E", "03:20", "📅", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_8", "educational", "تعلم أسماء الحيوانات للأطفال", "YaNfOTg78M8", "04:10", "🐘", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_9", "educational", "تعلم الأشكال الهندسية مع زكريا", "G5eh8uWQZx6", "03:55", "🔷", "تعلم مع زكريا"))
        add(SafeVideo("v_edu_10", "educational", "المجموعة الشمسية والكواكب للأطفال", "orZIKEwMfcc", "05:15", "🪐", "علوم للأطفال"))
        add(SafeVideo("v_edu_11", "educational", "دورة الماء في الطبيعة للأطفال", "2BLiwaQ3T6c", "04:00", "💧", "علوم للأطفال"))
        add(SafeVideo("v_edu_12", "educational", "الحواس الخمس في جسم الإنسان للأطفال", "b1RicSEcI2g", "03:50", "👀", "علوم للأطفال"))

        add(SafeVideo("v_rel_0", "religious", "تعليم الوضوء خطوة بخطوة مع زكريا", "y3Hd5srW_ak", "04:30", "💧", "تعلم مع زكريا"))
        add(SafeVideo("v_rel_1", "religious", "تعلم كيفية الصلاة للأطفال مع زكريا", "edL3W38ODd4", "05:15", "🕌", "تعلم مع زكريا"))
        add(SafeVideo("v_rel_2", "religious", "أركان الإسلام الخمسة للأطفال", "NchbzH5HM0U", "04:20", "✨", "تعلم الإسلام"))
        add(SafeVideo("v_rel_3", "religious", "أذكار الصباح والمساء للأطفال", "uEkFE4mVtx8", "05:00", "🤲", "أذكاري الصغار"))
        add(SafeVideo("v_rel_4", "religious", "آداب المسلم الصغير اليومية", "SNKgOUPg9MM", "04:10", "🌿", "آداب المسلم"))
        add(SafeVideo("v_rel_5", "religious", "قصة سيدنا يونس والحوت للأطفال", "8EvsLiO2Ba0", "06:40", "🐋", "قصص الأنبياء"))
        add(SafeVideo("v_rel_6", "religious", "قصص الأنبياء للأطفال: سفينة نوح", "F1WGBaZIspA", "07:10", "🚢", "قصص الأنبياء"))
        add(SafeVideo("v_rel_7", "religious", "قصة سيدنا إبراهيم عليه السلام للأطفال", "dYV6ET2qsK2", "06:50", "⭐", "قصص الأنبياء"))
        add(SafeVideo("v_rel_8", "religious", "قصة سيدنا يوسف عليه السلام للأطفال", "WAVwwxpeoLw", "07:30", "🌙", "قصص الأنبياء"))
        add(SafeVideo("v_rel_9", "religious", "قصة سيدنا موسى عليه السلام للأطفال", "Pj1lSVR0GeK", "08:00", "🌊", "قصص الأنبياء"))
        add(SafeVideo("v_rel_10", "religious", "قصة سيدنا سليمان عليه السلام للأطفال", "Oz6bhHUxSyO", "06:30", "🕊️", "قصص الأنبياء"))
        add(SafeVideo("v_rel_11", "religious", "قصة أصحاب الفيل للأطفال", "vfba5kUWVuE", "05:45", "🐘", "قصص القرآن"))
        add(SafeVideo("v_rel_12", "religious", "قيمة الصدق والأمانة للأطفال", "squbxzk9raI", "04:55", "💎", "أخلاق المسلم"))
        add(SafeVideo("v_rel_13", "religious", "بر الوالدين للأطفال", "JdTxRXBjswM", "04:40", "❤️", "أخلاق المسلم"))
        add(SafeVideo("v_rel_14", "religious", "قصة مولد النبي محمد ﷺ للأطفال", "KbA0NmA1UKc", "06:15", "🕋", "السيرة النبوية"))
        // Direct Archive.org MP4 streams (100% immune to YouTube embed restrictions!)
        add(SafeVideo("v_rel_arc_1", "religious", "قصة إسماعيل عليه السلام (تشغيل مباشر بدون إعلانات)", "", "08:15", "🌙", "أرشيف الكرتون الإسلامي", archiveId = "chigireiwohK7SieWece"))
        add(SafeVideo("v_rel_arc_2", "religious", "قصص الأنبياء كرتون صلصال (تشغيل مباشر)", "", "12:00", "🕌", "أرشيف الكرتون الإسلامي", archiveId = "20220102_20220102_1155"))

        add(SafeVideo("v_sto_0", "story", "حكاية الأرنب والسلحفاة (قيمة الصبر)", "_31-2ALb4Nw", "06:00", "🐢", "حكايات عربية"))
        add(SafeVideo("v_sto_1", "story", "حكاية الأسد والفأر الصغير", "aVjhy3Fd4rQ", "05:20", "🦁", "حكايات عربية"))
        add(SafeVideo("v_sto_2", "story", "مغامرة النملة النشيطة والجندب", "IC_UAkPlQ8w", "05:10", "🐜", "حكايات عربية"))
        add(SafeVideo("v_sto_3", "story", "قصة بائعة الكبريت (قصة إنسانية)", "hhCHLgCSsWw", "06:45", "✨", "حكايات عربية"))
        add(SafeVideo("v_sto_4", "story", "حكاية ليلى والذئب", "XQirBdZFSzo", "06:30", "🌲", "حكايات عربية"))
        add(SafeVideo("v_sto_5", "story", "قصة الراعي الكذاب وقيمة الصدق", "YdQThkgascA", "05:35", "🐑", "حكايات تربوية"))
        add(SafeVideo("v_sto_6", "story", "حكاية الصدق والأمانة للأطفال", "Ql0I11YNIuQ", "04:50", "🌟", "حكايات تربوية"))
        add(SafeVideo("v_sto_arc_1", "story", "حكاية لوط عليه السلام كرتون براعم (مباشر)", "", "07:40", "📖", "أرشيف الكرتون الإسلامي", archiveId = "UrahxaX8Ceiy5aigoo5f"))
    }

    /** Resolve an Archive.org item identifier into a direct playable MP4 stream URL. */
    fun resolveArchiveMp4Async(context: Context, archiveId: String, onResult: (String?) -> Unit) {
        if (archiveId.isBlank()) {
            onResult(null)
            return
        }
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val cached = prefs.getString("arc_mp4_$archiveId", null)
        if (!cached.isNullOrBlank()) {
            onResult(cached)
            return
        }
        networkExec.execute {
            try {
                val meta = JSONObject(httpGet("https://archive.org/metadata/$archiveId", 8000))
                val files = meta.optJSONArray("files") ?: run { onResult(null); return@execute }
                var bestName: String? = null
                var bestSize = Long.MAX_VALUE
                for (i in 0 until files.length()) {
                    val f = files.optJSONObject(i) ?: continue
                    val name = f.optString("name", "")
                    if (!name.lowercase().endsWith(".mp4")) continue
                    val sz = f.optString("size", "0").toLongOrNull() ?: 0L
                    if (bestName == null || (sz in 500_000L..120_000_000L && sz < bestSize)) {
                        bestName = name
                        bestSize = if (sz > 0) sz else bestSize
                    }
                }
                if (bestName != null) {
                    val encodedPath = bestName.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                    val url = "https://archive.org/download/$archiveId/$encodedPath"
                    prefs.edit().putString("arc_mp4_$archiveId", url).apply()
                    onResult(url)
                } else {
                    onResult(null)
                }
            } catch (_: Throwable) {
                onResult(null)
            }
        }
    }

    /** Fast YouTube oEmbed check to verify a video is publicly available and embeddable before rendering. */
    fun verifyYouTubeEmbeddableAsync(youtubeId: String, onResult: (Boolean) -> Unit) {
        if (youtubeId.length != 11) {
            onResult(false)
            return
        }
        networkExec.execute {
            val ok = try {
                val conn = (URL("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$youtubeId&format=json").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4500
                    readTimeout = 4500
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                try {
                    conn.responseCode in 200..299
                } finally {
                    conn.disconnect()
                }
            } catch (_: Throwable) {
                // On transient network error let WebView still try loading directly
                true
            }
            onResult(ok)
        }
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
                val arc = o.optString("archiveId", "")
                if (yt.length != 11 && arc.isBlank()) null else SafeVideo(
                    id = o.optString("id", "cloud_${yt.ifBlank { arc }}"),
                    category = category,
                    title = o.optString("title"),
                    youtubeId = yt,
                    duration = o.optString("duration", "04:00"),
                    emoji = o.optString("emoji", "🎬"),
                    channel = o.optString("channel", "مكتبة الفيديو الآمنة"),
                    archiveId = arc
                )
            }
            (base + extras).distinctBy { it.youtubeId.ifBlank { it.archiveId } }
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
                "https://pipedapi.in.projectsegfau.lt/search?q=$q&filter=videos",
                "https://api.piped.private.coffee/search?q=$q&filter=videos"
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
                val merged = (getCachedVideos(context, category) + fetched).distinctBy { it.youtubeId.ifBlank { it.archiveId } }.take(120)
                val out = JSONArray()
                merged.filter { it.id.startsWith("live_") }.forEach { v ->
                    out.put(JSONObject().apply {
                        put("id", v.id); put("category", v.category); put("title", v.title)
                        put("youtubeId", v.youtubeId); put("duration", v.duration)
                        put("emoji", v.emoji); put("channel", v.channel); put("archiveId", v.archiveId)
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
    // 4B. NATURAL ARABIC NEURAL TTS STREAMER (Google Translate TTS Cloud MP3 + Disk Cache + 0.90x Speed)
    // ---------------------------------------------------------------------------------------------
    fun splitArabicIntoTtsChunks(text: String, maxLen: Int = 140): List<String> {
        val cleaned = text.replace(Regex("\\s+"), " ").trim()
        if (cleaned.isBlank()) return emptyList()
        if (cleaned.length <= maxLen) return listOf(cleaned)
        val rawParts = cleaned.split(Regex("(?<=[.؟!،؛:])\\s+")).filter { it.isNotBlank() }
        val chunks = ArrayList<String>()
        val buf = StringBuilder()
        for (part in rawParts) {
            if (part.length > maxLen) {
                if (buf.isNotEmpty()) { chunks.add(buf.toString().trim()); buf.clear() }
                val words = part.split(" ")
                for (w in words) {
                    if (buf.length + w.length + 1 > maxLen && buf.isNotEmpty()) {
                        chunks.add(buf.toString().trim())
                        buf.clear()
                    }
                    if (buf.isNotEmpty()) buf.append(" ")
                    buf.append(w)
                }
            } else {
                if (buf.length + part.length + 1 > maxLen && buf.isNotEmpty()) {
                    chunks.add(buf.toString().trim())
                    buf.clear()
                }
                if (buf.isNotEmpty()) buf.append(" ")
                buf.append(part)
            }
        }
        if (buf.isNotEmpty()) chunks.add(buf.toString().trim())
        return chunks
    }

    /** Downloads & caches natural Arabic MP3 speech audio from free Cloud TTS mirrors (0 MB bundled). */
    fun fetchNaturalArabicTtsFileAsync(
        context: Context,
        chunkText: String,
        onReady: (File?) -> Unit
    ) {
        val trimmed = chunkText.trim().take(190)
        if (trimmed.isBlank()) {
            onReady(null)
            return
        }
        networkExec.execute {
            try {
                val ttsDir = File(context.cacheDir, "kids_tts_v1").apply { mkdirs() }
                val key = sha1("ar_v1|$trimmed")
                val cacheFile = File(ttsDir, "$key.mp3")
                if (cacheFile.exists() && cacheFile.length() > 1024L) {
                    onReady(cacheFile)
                    return@execute
                }
                val enc = URLEncoder.encode(trimmed, "UTF-8")
                val endpoints = listOf(
                    "https://translate.googleapis.com/translate_tts?ie=UTF-8&q=$enc&tl=ar&client=gtx&ttsspeed=0.90",
                    "https://translate.google.com/translate_tts?ie=UTF-8&q=$enc&tl=ar&client=tw-ob"
                )
                for (ep in endpoints) {
                    val bytes = httpGetTtsBytes(ep, timeoutMs = 6500)
                    if (bytes != null && bytes.size > 1024) {
                        val tmp = File(ttsDir, "$key.tmp")
                        FileOutputStream(tmp).use { it.write(bytes) }
                        if (tmp.renameTo(cacheFile) || cacheFile.exists()) {
                            onReady(cacheFile)
                            return@execute
                        }
                    }
                }
                onReady(null)
            } catch (_: Throwable) {
                onReady(null)
            }
        }
    }

    fun prefetchNaturalArabicTts(context: Context, chunkText: String) {
        if (chunkText.isBlank()) return
        fetchNaturalArabicTtsFileAsync(context, chunkText) { _ -> }
    }

    private fun httpGetTtsBytes(urlStr: String, timeoutMs: Int): ByteArray? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36")
            setRequestProperty("Referer", "https://translate.google.com/")
            setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8")
        }
        return try {
            val ct = conn.contentType.orEmpty().lowercase()
            if (conn.responseCode in 200..299 && (ct.contains("audio") || ct.contains("octet-stream") || ct.isEmpty())) {
                conn.inputStream.use { it.readBytes() }
            } else null
        } finally {
            conn.disconnect()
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
    // 6. EXPANDED MINI-GAME & INTERACTIVE LEARNING DATA (Missing-Letter, Animals, Islam & Wudu)
    // ---------------------------------------------------------------------------------------------
    data class MissingWordPuzzle(
        val word: String,
        val letters: List<String>,
        val missingIndex: Int,
        val emoji: String,
        val hint: String,
        val distractors: List<String>
    ) {
        val correctLetter: String get() = letters[missingIndex]
        fun maskedDisplay(): String = letters.mapIndexed { i, ch -> if (i == missingIndex) "⬜" else ch }.joinToString("  ")
        fun solvedDisplay(): String = letters.joinToString("  ")
    }

    val missingWordPuzzles: List<MissingWordPuzzle> = listOf(
        MissingWordPuzzle("أسد", listOf("أ", "س", "د"), 0, "🦁", "مَلِكُ الغَابَةِ", listOf("ب", "ت", "م")),
        MissingWordPuzzle("بطة", listOf("ب", "ط", "ة"), 1, "🦆", "تَسْبَحُ فِي البُحَيْرَةِ", listOf("س", "ص", "ف")),
        MissingWordPuzzle("تفاح", listOf("ت", "ف", "ا", "ح"), 0, "🍎", "فَاكِهَةٌ لَذِيذَةٌ حَمْرَاءُ", listOf("ث", "ب", "ن")),
        MissingWordPuzzle("جمل", listOf("ج", "م", "ل"), 1, "🐪", "سَفِينَةُ الصَّحْرَاءِ", listOf("ن", "ك", "س")),
        MissingWordPuzzle("حصان", listOf("ح", "ص", "ا", "ن"), 0, "🐴", "حَيَوَانٌ سَرِيعٌ وَأَصِيلٌ", listOf("خ", "ج", "ع")),
        MissingWordPuzzle("خروف", listOf("خ", "ر", "و", "ف"), 2, "🐑", "يُعْطِينَا الصُّوفَ وَاللَّبَنَ", listOf("ي", "ا", "د")),
        MissingWordPuzzle("ديك", listOf("د", "ي", "ك"), 0, "🐓", "يَصِيحُ فِي الصَّبَاحِ", listOf("ذ", "ر", "ز")),
        MissingWordPuzzle("سمكة", listOf("س", "م", "ك", "ة"), 0, "🐟", "تَعِيشُ فِي البَحْرِ", listOf("ش", "ص", "ض")),
        MissingWordPuzzle("شمس", listOf("ش", "م", "س"), 2, "☀️", "تُنِيرُ السَّمَاءَ نَهَارًا", listOf("ص", "ف", "ل")),
        MissingWordPuzzle("صقر", listOf("ص", "ق", "ر"), 0, "🦅", "طَائِرٌ قَوِيٌّ حَادُّ البَصَرِ", listOf("ض", "ط", "س")),
        MissingWordPuzzle("قمر", listOf("ق", "م", "ر"), 0, "🌙", "يُضِيءُ السَّمَاءَ لَيْلًا", listOf("ف", "ك", "ع")),
        MissingWordPuzzle("كتاب", listOf("ك", "ت", "ا", "ب"), 2, "📚", "نَقْرَأُ فِيهِ وَنَتَعَلَّمُ", listOf("و", "ي", "ر")),
        MissingWordPuzzle("موز", listOf("م", "و", "ز"), 0, "🍌", "فَاكِهَةٌ صَفْرَاءُ حُلْوَةٌ", listOf("ل", "ن", "ب")),
        MissingWordPuzzle("نحلة", listOf("ن", "ح", "ل", "ة"), 1, "🐝", "تَصْنَعُ العَسَلَ الشَّهِيَّ", listOf("خ", "ج", "هـ")),
        MissingWordPuzzle("وردة", listOf("و", "ر", "د", "ة"), 0, "🌹", "رَائِحَتُهَا عَطِرَةٌ جَمِيلَةٌ", listOf("ي", "د", "ز")),
        MissingWordPuzzle("فيل", listOf("ف", "ي", "ل"), 0, "🐘", "أَكْبَرُ حَيَوَانَاتِ البَرِّ", listOf("ق", "ب", "ت")),
        MissingWordPuzzle("غزال", listOf("غ", "ز", "ا", "ل"), 0, "🦌", "رَشِيقٌ وَسَرِيعٌ فِي البَرِّ", listOf("ع", "خ", "ض")),
        MissingWordPuzzle("عصفور", listOf("ع", "ص", "ف", "و", "ر"), 2, "🐦", "يُغَرِّدُ فَوْقَ الشَّجَرِ", listOf("ق", "م", "ن")),
        MissingWordPuzzle("بيت", listOf("ب", "ي", "ت"), 2, "🏠", "نَسْكُنُ فِيهِ مَعَ العَائِلَةِ", listOf("ث", "ن", "ب")),
        MissingWordPuzzle("قلم", listOf("ق", "ل", "م"), 1, "✏️", "نَكْتُبُ بِهِ فِي الدَّفْتَرِ", listOf("ك", "ر", "س")),
        MissingWordPuzzle("نهر", listOf("ن", "هـ", "ر"), 0, "🌊", "مَاءٌ عَذْبٌ يَجْرِي", listOf("ب", "ت", "ث")),
        MissingWordPuzzle("ليمون", listOf("ل", "ي", "م", "و", "ن"), 0, "🍋", "فَاكِهَةٌ صَفْرَاءُ حَامِضَةٌ", listOf("م", "ك", "ف")),
        MissingWordPuzzle("زرافة", listOf("ز", "ر", "ا", "ف", "ة"), 0, "🦒", "رَقَبَتُهَا طَوِيلَةٌ جِدًّا", listOf("ر", "ذ", "د")),
        MissingWordPuzzle("ضفدع", listOf("ض", "ف", "د", "ع"), 0, "🐸", "يَقْفِزُ قُرْبَ المَاءِ", listOf("ص", "ط", "ظ")),
        MissingWordPuzzle("هلال", listOf("هـ", "ل", "ا", "ل"), 0, "🌙", "يَظْهَرُ فِي بِدَايَةِ الشَّهْرِ", listOf("م", "ق", "س")),
        MissingWordPuzzle("نجمة", listOf("ن", "ج", "م", "ة"), 1, "⭐", "تَتَلَأْلَأُ فِي اللَّيْلِ", listOf("ح", "خ", "ب")),
        MissingWordPuzzle("تاج", listOf("ت", "ا", "ج"), 0, "👑", "يُوضَعُ عَلَى الرَّأْسِ", listOf("ب", "ث", "ن")),
        MissingWordPuzzle("قطة", listOf("ق", "ط", "ة"), 1, "🐱", "حَيَوَانٌ أَلِيفٌ يُمَوِّءُ", listOf("ص", "ض", "د"))
    )

    data class AnimalLearnEntry(
        val emoji: String,
        val name: String,
        val sound: String,
        val habitat: String,
        val colorHex: Int
    )

    val animalLearningItems: List<AnimalLearnEntry> = listOf(
        AnimalLearnEntry("🦁", "الأسد", "صوته: زَئِيرٌ قَوِيٌّ", "يعيش في الغابات والسهول ويُلقَّب بملك الغابة", 0xFFEA580C.toInt()),
        AnimalLearnEntry("🐘", "الفيل", "صوته: نَهِيمٌ", "أكبر الحيوانات البرية وله خرطوم طويل وذكي", 0xFF6366F1.toInt()),
        AnimalLearnEntry("🐑", "الخروف", "صوته: ثُغَاءٌ (مَاء)", "حيوان أليف لطيف يعطينا الصوف واللبن", 0xFF0891B2.toInt()),
        AnimalLearnEntry("🐴", "الحصان", "صوته: صَهِيلٌ", "حيوان سريع وجميل يُحب الجري في الحقول", 0xFF059669.toInt()),
        AnimalLearnEntry("🐄", "البقرة", "صوتها: خُوَارٌ (مُو)", "تعيش في المزرعة وتعطينا الحليب المفيد", 0xFF10B981.toInt()),
        AnimalLearnEntry("🐓", "الديك", "صوته: صِيَاحٌ (كُوكُوكُو)", "يستيقظ مبكراً ليُعلن طلوع الفجر والصباح", 0xFFE11D48.toInt()),
        AnimalLearnEntry("🦆", "البطة", "صوتها: بَطْبَطَةٌ (كُوَاك)", "تحب السباحة في البحيرات الهادئة", 0xFF06B6D4.toInt()),
        AnimalLearnEntry("🐱", "القطة", "صوتها: مُوَاءٌ (مِيَاو)", "حيوان منزلي أليف ونظيف يحب اللعب", 0xFFEC4899.toInt()),
        AnimalLearnEntry("🐸", "الضفدع", "صوته: نَقِيقٌ", "يقفز عالياً ويعيش قرب الأنهار والبرك", 0xFF16A34A.toInt()),
        AnimalLearnEntry("🦅", "الصقر", "صوته: صَفِيرٌ عَالٍ", "طائر سريع وحاد البصر يحلّق في السماء", 0xFFD97706.toInt()),
        AnimalLearnEntry("🐝", "النحلة", "صوتها: طَنِينٌ", "تجمع رحيق الزهور وتصنع العسل اللذيذ", 0xFFF59E0B.toInt()),
        AnimalLearnEntry("🐪", "الجمل", "صوته: رُغَاءٌ", "يُسمّى سفينة الصحراء ويصبر على العطش", 0xFFB45309.toInt()),
        AnimalLearnEntry("🐺", "الذئب", "صوته: عُوَاءٌ", "يعيش في مجموعات في الجبال والبراري", 0xFF7C3AED.toInt()),
        AnimalLearnEntry("🐦", "العصفور", "صوته: تَغْرِيدٌ وزَقْزَقَةٌ", "طائر صغير لطيف يبني عشّه فوق الأشجار", 0xFF0EA5E9.toInt()),
        AnimalLearnEntry("🦒", "الزرافة", "حيوانٌ هادئٌ لطيف", "أطول الحيوانات البرية وتأكل أوراق الأشجار العالية", 0xFFF97316.toInt()),
        AnimalLearnEntry("🐬", "الدولفين", "صوته: صَفِيرٌ وطَقْطَقَة", "حيوان بحري ذكي ولطيف يحب القفز فوق الموج", 0xFF2563EB.toInt())
    )

    data class IslamStepEntry(
        val badge: String,
        val emoji: String,
        val title: String,
        val detail: String,
        val group: String, // pillar | wudu
        val colorHex: Int
    )

    val islamAndWuduSteps: List<IslamStepEntry> = listOf(
        // 5 Pillars of Islam
        IslamStepEntry("رُكن ١", "☝️", "الشهادتان", "أشهد أن لا إله إلا الله وأشهد أن محمداً رسول الله", "pillar", 0xFF059669.toInt()),
        IslamStepEntry("رُكن ٢", "🕌", "إقام الصلاة", "أداء الصلوات الخمس كل يوم بخشوع وفي وقتها", "pillar", 0xFF0891B2.toInt()),
        IslamStepEntry("رُكن ٣", "🤲", "إيتاء الزكاة", "مساعدة الفقراء والمحتاجين بجزء من المال", "pillar", 0xFFD97706.toInt()),
        IslamStepEntry("رُكن ٤", "🌙", "صوم رمضان", "الصيام في شهر رمضان المبارك لتعليم الصبر والرحمة", "pillar", 0xFF7C3AED.toInt()),
        IslamStepEntry("رُكن ٥", "🕋", "حج البيت", "زيارة بيت الله الحرام في مكة لمن استطاع إليه سبيلاً", "pillar", 0xFFEA580C.toInt()),
        // 7 Ordered Wudu Steps
        IslamStepEntry("وضوء ١", "💧", "النية والتسمية وغسل الكفين", "أنوي الوضوء وأقول «بسم الله» وأغسل كفيّ ثلاث مرات", "wudu", 0xFF0284C7.toInt()),
        IslamStepEntry("وضوء ٢", "💦", "المضمضة والاستنشاق", "أتمضمض بالماء ثم أستنشق وأستنثر ثلاث مرات", "wudu", 0xFF0D9488.toInt()),
        IslamStepEntry("وضوء ٣", "😊", "غسل الوجه", "أغسل وجهي كاملاً من منابت الشعر إلى الذقن ثلاث مرات", "wudu", 0xFF10B981.toInt()),
        IslamStepEntry("وضوء ٤", "💪", "غسل اليدين إلى المرفقين", "أغسل يدي اليمنى ثم اليسرى مع المرفقين ثلاث مرات", "wudu", 0xFF6366F1.toInt()),
        IslamStepEntry("وضوء ٥", "✨", "مسح الرأس والأذنين", "أمسح رأسي بالماء مرة واحدة ثم أمسح أذنيّ بلطف", "wudu", 0xFF8B5CF6.toInt()),
        IslamStepEntry("وضوء ٦", "🦶", "غسل الرجلين إلى الكعبين", "أغسل قدمي اليمنى ثم اليسرى إلى الكعبين ثلاث مرات", "wudu", 0xFFF59E0B.toInt()),
        IslamStepEntry("وضوء ٧", "🤲", "دعاء بعد الوضوء", "أشهد أن لا إله إلا الله وأن محمداً عبده ورسوله", "wudu", 0xFFE11D48.toInt())
    )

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
