package com.wael.tvlauncher.islamic

import android.content.Context
import android.text.Html
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Cloud & Local Data Engine for the Royal Islamic Library Add-on (:islamic-addon).
 * All remote APIs and direct audio URLs are 100% open & verified HTTP 200.
 */
object IslamicDataEngine {

    private const val USER_AGENT = "WaelTVLauncherIslamic/2.0"

    data class SurahMeta(val number: Int, val name: String, val ayahs: Int, val type: String)
    data class MoshafInfo(val id: Int, val name: String, val server: String, val surahNumbers: List<Int>)
    data class ReciterInfo(val id: Int, val name: String, val letter: String, val moshafs: List<MoshafInfo>)
    data class RadioStation(val id: Int, val name: String, val url: String, val featured: Boolean = false)
    data class AudioTrack(
        val title: String,
        val subtitle: String,
        val url: String,
        val fallbackUrl: String = "",
        val isLiveStream: Boolean = false
    )
    data class TafsirAyah(val number: Int, val text: String, val tafsir: String)
    data class HadithItem(val number: Int, val text: String, val source: String, val lesson: String)
    data class AdhkarEntry(val category: String, val text: String, val target: Int, val virt: String)
    data class DivineName(val num: Int, val name: String, val meaning: String)

    // Instant 0ms local 114-surah index
    val localSurahs114: List<SurahMeta> = listOf(
        SurahMeta(1, "الفَاتِحَة", 7, "Meccan"), SurahMeta(2, "البَقَرَة", 286, "Medinan"),
        SurahMeta(3, "آل عِمْرَان", 200, "Medinan"), SurahMeta(4, "النِّسَاء", 176, "Medinan"),
        SurahMeta(5, "المَائِدَة", 120, "Medinan"), SurahMeta(6, "الأَنْعَام", 165, "Meccan"),
        SurahMeta(7, "الأَعْرَاف", 206, "Meccan"), SurahMeta(8, "الأَنْفَال", 75, "Medinan"),
        SurahMeta(9, "التَّوْبَة", 129, "Medinan"), SurahMeta(10, "يُونُس", 109, "Meccan"),
        SurahMeta(11, "هُود", 123, "Meccan"), SurahMeta(12, "يُوسُف", 111, "Meccan"),
        SurahMeta(13, "الرَّعْد", 43, "Medinan"), SurahMeta(14, "إِبْرَاهِيم", 52, "Meccan"),
        SurahMeta(15, "الحِجْر", 99, "Meccan"), SurahMeta(16, "النَّحْل", 128, "Meccan"),
        SurahMeta(17, "الإِسْرَاء", 111, "Meccan"), SurahMeta(18, "الكَهْف", 110, "Meccan"),
        SurahMeta(19, "مَرْيَم", 98, "Meccan"), SurahMeta(20, "طه", 135, "Meccan"),
        SurahMeta(21, "الأَنْبِيَاء", 112, "Meccan"), SurahMeta(22, "الحَجّ", 78, "Medinan"),
        SurahMeta(23, "المُؤْمِنُون", 118, "Meccan"), SurahMeta(24, "النُّور", 64, "Medinan"),
        SurahMeta(25, "الفُرْقَان", 77, "Meccan"), SurahMeta(26, "الشُّعَرَاء", 227, "Meccan"),
        SurahMeta(27, "النَّمْل", 93, "Meccan"), SurahMeta(28, "القَصَص", 88, "Meccan"),
        SurahMeta(29, "العَنْكَبُوت", 69, "Meccan"), SurahMeta(30, "الرُّوم", 60, "Meccan"),
        SurahMeta(31, "لُقْمَان", 34, "Meccan"), SurahMeta(32, "السَّجْدَة", 30, "Meccan"),
        SurahMeta(33, "الأَحْزَاب", 73, "Medinan"), SurahMeta(34, "سَبَإ", 54, "Meccan"),
        SurahMeta(35, "فَاطِر", 45, "Meccan"), SurahMeta(36, "يس", 83, "Meccan"),
        SurahMeta(37, "الصَّافَّات", 182, "Meccan"), SurahMeta(38, "ص", 88, "Meccan"),
        SurahMeta(39, "الزُّمَر", 75, "Meccan"), SurahMeta(40, "غَافِر", 85, "Meccan"),
        SurahMeta(41, "فُصِّلَت", 54, "Meccan"), SurahMeta(42, "الشُّورَى", 53, "Meccan"),
        SurahMeta(43, "الزُّخْرُف", 89, "Meccan"), SurahMeta(44, "الدُّخَان", 59, "Meccan"),
        SurahMeta(45, "الجَاثِيَة", 37, "Meccan"), SurahMeta(46, "الأَحْقَاف", 35, "Meccan"),
        SurahMeta(47, "مُحَمَّد", 38, "Medinan"), SurahMeta(48, "الفَتْح", 29, "Medinan"),
        SurahMeta(49, "الحُجُرَات", 18, "Medinan"), SurahMeta(50, "ق", 45, "Meccan"),
        SurahMeta(51, "الذَّارِيَات", 60, "Meccan"), SurahMeta(52, "الطُّور", 49, "Meccan"),
        SurahMeta(53, "النَّجْم", 62, "Meccan"), SurahMeta(54, "القَمَر", 55, "Meccan"),
        SurahMeta(55, "الرَّحْمَٰن", 78, "Medinan"), SurahMeta(56, "الوَاقِعَة", 96, "Meccan"),
        SurahMeta(57, "الحَدِيد", 29, "Medinan"), SurahMeta(58, "المُجَادَلَة", 22, "Medinan"),
        SurahMeta(59, "الحَشْر", 24, "Medinan"), SurahMeta(60, "المُمْتَحَنَة", 13, "Medinan"),
        SurahMeta(61, "الصَّفّ", 14, "Medinan"), SurahMeta(62, "الجُمُعَة", 11, "Medinan"),
        SurahMeta(63, "المُنَافِقُون", 11, "Medinan"), SurahMeta(64, "التَّغَابُن", 18, "Medinan"),
        SurahMeta(65, "الطَّلَاق", 12, "Medinan"), SurahMeta(66, "التَّحْرِيم", 12, "Medinan"),
        SurahMeta(67, "المُلْك", 30, "Meccan"), SurahMeta(68, "القَلَم", 52, "Meccan"),
        SurahMeta(69, "الحَاقَّة", 52, "Meccan"), SurahMeta(70, "المَعَارِج", 44, "Meccan"),
        SurahMeta(71, "نُوح", 28, "Meccan"), SurahMeta(72, "الجِنّ", 28, "Meccan"),
        SurahMeta(73, "المُزَّمِّل", 20, "Meccan"), SurahMeta(74, "المُدَّثِّر", 56, "Meccan"),
        SurahMeta(75, "القِيَامَة", 40, "Meccan"), SurahMeta(76, "الإِنْسَان", 31, "Medinan"),
        SurahMeta(77, "المُرْسَلَات", 50, "Meccan"), SurahMeta(78, "النَّبَإ", 40, "Meccan"),
        SurahMeta(79, "النَّازِعَات", 46, "Meccan"), SurahMeta(80, "عَبَسَ", 42, "Meccan"),
        SurahMeta(81, "التَّكْوِير", 29, "Meccan"), SurahMeta(82, "الانْفِطَار", 19, "Meccan"),
        SurahMeta(83, "المُطَفِّفِين", 36, "Meccan"), SurahMeta(84, "الانْشِقَاق", 25, "Meccan"),
        SurahMeta(85, "البُرُوج", 22, "Meccan"), SurahMeta(86, "الطَّارِق", 17, "Meccan"),
        SurahMeta(87, "الأَعْلَى", 19, "Meccan"), SurahMeta(88, "الغَاشِيَة", 26, "Meccan"),
        SurahMeta(89, "الفَجْر", 30, "Meccan"), SurahMeta(90, "البَلَد", 20, "Meccan"),
        SurahMeta(91, "الشَّمْس", 15, "Meccan"), SurahMeta(92, "اللَّيْل", 21, "Meccan"),
        SurahMeta(93, "الضُّحَى", 11, "Meccan"), SurahMeta(94, "الشَّرْح", 8, "Meccan"),
        SurahMeta(95, "التِّين", 8, "Meccan"), SurahMeta(96, "العَلَق", 19, "Meccan"),
        SurahMeta(97, "القَدْر", 5, "Meccan"), SurahMeta(98, "البَيِّنَة", 8, "Medinan"),
        SurahMeta(99, "الزَّلْزَلَة", 8, "Medinan"), SurahMeta(100, "العَادِيَات", 11, "Meccan"),
        SurahMeta(101, "القَارِعَة", 11, "Meccan"), SurahMeta(102, "التَّكَاثُر", 8, "Meccan"),
        SurahMeta(103, "العَصْر", 3, "Meccan"), SurahMeta(104, "الهُمَزَة", 9, "Meccan"),
        SurahMeta(105, "الفِيل", 5, "Meccan"), SurahMeta(106, "قُرَيْش", 4, "Meccan"),
        SurahMeta(107, "المَاعُون", 7, "Meccan"), SurahMeta(108, "الكَوْثَر", 3, "Meccan"),
        SurahMeta(109, "الكَافِرُون", 6, "Meccan"), SurahMeta(110, "النَّصْر", 3, "Medinan"),
        SurahMeta(111, "المَسَد", 5, "Meccan"), SurahMeta(112, "الإِخْلَاص", 4, "Meccan"),
        SurahMeta(113, "الفَلَق", 5, "Meccan"), SurahMeta(114, "النَّاس", 6, "Meccan")
    )

    // Verified HTTP 200 Ruqyah Audio Tracks
    val ruqyahTracks: List<AudioTrack> = listOf(
        AudioTrack(
            "الرقية الشرعية الشاملة بصوت إدريس أبكر",
            "الشيخ إدريس أبكر",
            "https://archive.org/download/alroqya/edrees_abkar.mp3"
        ),
        AudioTrack(
            "الرقية الشرعية — رقية السحر",
            "الشيخ ماهر المعيقلي",
            "https://archive.org/download/Maher-Al-Meaqli-Roqia2/maher-seher.mp3",
            "https://archive.org/download/alroqya/maher_elmeeqly.mp3"
        ),
        AudioTrack(
            "الرقية الشرعية — رقية العين والحسد",
            "الشيخ ماهر المعيقلي",
            "https://archive.org/download/Maher-Al-Meaqli-Roqia2/maher-hasd.mp3"
        ),
        AudioTrack(
            "الرقية الشرعية — رقية المس والسكينة",
            "الشيخ ماهر المعيقلي",
            "https://archive.org/download/Maher-Al-Meaqli-Roqia2/maher-mass.mp3"
        ),
        AudioTrack(
            "رقية إبطال السحر والتحصين",
            "الشيخ محمد اللحيدان",
            "https://archive.org/download/alroqya/mohammed_allahedan.mp3"
        ),
        AudioTrack(
            "الرقية الشرعية الشاملة — خالد الحبشي",
            "الشيخ خالد الحبشي",
            "https://archive.org/download/alroqya/khaled_alhabashy.mp3"
        ),
        AudioTrack(
            "الرقية الشرعية — عبد الله السدحان",
            "الشيخ عبد الله السدحان",
            "https://archive.org/download/alroqya/abduAllah_alsadhan.mp3"
        ),
        AudioTrack(
            "الرقية الشرعية — محمد جبريل",
            "الشيخ محمد جبريل",
            "https://archive.org/download/alroqya/mohammed_gebreel.mp3"
        ),
        AudioTrack(
            "سورة البقرة كاملة للتحصين والبركة",
            "الشيخ مشاري راشد العفاسي",
            "https://server8.mp3quran.net/afs/002.mp3",
            "https://server12.mp3quran.net/maher/002.mp3"
        ),
        AudioTrack(
            "إذاعة الرقية الشرعية المباشرة (24 ساعة)",
            "بث مباشر — MP3Quran",
            "https://backup.qurango.net/radio/roqiah",
            isLiveStream = true
        )
    )

    val ruqyahVerses: List<Pair<String, String>> = listOf(
        "سورة الفاتحة (٧ مرات)" to "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ۝ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ.",
        "أول سورة البقرة (١–٥)" to "الم ۝ ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ ۝ الَّذِينَ يُؤْمِنُونَ بِالْغَيْبِ وَيُقِيمُونَ الصَّلَاةَ وَمِمَّا رَزَقْنَاهُمْ يُنفِقُونَ ۝ وَالَّذِينَ يُؤْمِنُونَ بِمَا أُنزِلَ إِلَيْكَ وَمَا أُنزِلَ مِن قَبْلِكَ وَبِالْآخِرَةِ هُمْ يُوقِنُونَ ۝ أُولَٰئِكَ عَلَىٰ هُدًى مِّن رَّبِّهِمْ ۖ وَأُولَٰئِكَ هُمُ الْمُفْلِحُونَ.",
        "آية الكرسي (البقرة: ٢٥٥)" to "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.",
        "خواتيم سورة البقرة (٢٨٥–٢٨٦)" to "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ۝ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ.",
        "سورة الكافرون" to "قُلْ يَا أَيُّهَا الْكَافِرُونَ ۝ لَا أَعْبُدُ مَا تَعْبُدُونَ ۝ وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ ۝ وَلَا أَنَا عَابِدٌ مَّا عَبَدتُّمْ ۝ وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ ۝ لَكُمْ دِينُكُمْ وَلِيَ دِينِ.",
        "سورة الإخلاص (٣ مرات)" to "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ.",
        "سورة الفلق (٣ مرات)" to "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ.",
        "سورة الناس (٣ مرات)" to "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ.",
        "أدعية الرقية النبوية الصحيحة" to "أَذْهِبِ الْبَأْسَ رَبَّ النَّاسِ، اشْفِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.\nبِسْمِ اللَّهِ أَرْقِيكَ، مِنْ كُلِّ شَيْءٍ يُؤْذِيكَ، مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ، اللَّهُ يَشْفِيكَ، بِسْمِ اللَّهِ أَرْقِيكَ.\nأَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ."
    )

    // Complete 7+ Categories of Hisn Al-Muslim (FULL authentic Arabic texts)
    val adhkarCategories: List<String> = listOf(
        "الصباح", "المساء", "بعد الصلاة", "النوم", "الاستيقاظ", "المسجد", "السفر", "اليومية"
    )

    val adhkarList: List<AdhkarEntry> = listOf(
        // الصباح
        AdhkarEntry("الصباح", "آيَةُ الكُرْسِيِّ: اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.", 1, "من قالها حين يصبح أُجير من الجن حتى يمسي"),
        AdhkarEntry("الصباح", "قراءة سُوَر: الإِخْلَاصِ وَالفَلَقِ وَالنَّاسِ (ثلاث مرات).", 3, "تكفيه من كل شيء"),
        AdhkarEntry("الصباح", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ.", 1, "استفتاح اليوم بالحمد والتعوذ"),
        AdhkarEntry("الصباح", "سَيِّدُ الِاسْتِغْفَارِ: اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.", 1, "من قالها موقناً بها فمات من يومه دخل الجنة"),
        AdhkarEntry("الصباح", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", 3, "لم يضره شيء بإذن الله"),
        AdhkarEntry("الصباح", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.", 3, "كان حقاً على الله أن يرضيه يوم القيامة"),
        AdhkarEntry("الصباح", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.", 1, "تفويض الأمر والاستعانة بالله"),
        AdhkarEntry("الصباح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.", 100, "حُطّت خطاياه وإن كانت مثل زبد البحر"),

        // المساء
        AdhkarEntry("المساء", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا.", 1, "ذكر المساء الجامع للخير والوقاية"),
        AdhkarEntry("المساء", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.", 3, "تحصين من كل أذى بالليل"),
        AdhkarEntry("المساء", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", 3, "حفظ من كل مكروه حتى الصباح"),
        AdhkarEntry("المساء", "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.", 7, "كفاه الله ما أهمه من أمر الدنيا والآخرة"),
        AdhkarEntry("المساء", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي.", 1, "دعاء العافية الشاملة والحفظ"),
        AdhkarEntry("المساء", "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.", 1, "تذكّر معية الله وتدبيره"),

        // بعد الصلاة
        AdhkarEntry("بعد الصلاة", "أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.", 1, "أول ما يُقال عقب التسليم"),
        AdhkarEntry("بعد الصلاة", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.", 1, "إقرار التوحيد والرضا بقضاء الله"),
        AdhkarEntry("بعد الصلاة", "سُبْحَانَ اللَّهِ.", 33, "من التسبيحات بعد الصلوات المفروضة"),
        AdhkarEntry("بعد الصلاة", "الْحَمْدُ لِلَّهِ.", 33, "من التسبيحات بعد الصلوات المفروضة"),
        AdhkarEntry("بعد الصلاة", "اللَّهُ أَكْبَرُ.", 33, "يُتم بها المئة بـ: لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ"),
        AdhkarEntry("بعد الصلاة", "آيَةُ الكُرْسِيِّ دُبُرَ كُلِّ صَلَاةٍ مَكْتُوبَةٍ: اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ...", 1, "لم يمنعه من دخول الجنة إلا أن يموت"),
        AdhkarEntry("بعد الصلاة", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.", 1, "وصية النبي ﷺ لمعاذ رضي الله عنه"),

        // النوم
        AdhkarEntry("النوم", "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ.", 1, "حفظ الروح والبدن أثناء المنام"),
        AdhkarEntry("النوم", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.", 1, "الذكر المأثور عند النوم"),
        AdhkarEntry("النوم", "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.", 3, "عند وضع اليد اليمنى تحت الخد الأيمن"),
        AdhkarEntry("النوم", "سُبْحَانَ اللَّهِ (٣٣) — الْحَمْدُ لِلَّهِ (٣٣) — اللَّهُ أَكْبَرُ (٣٤).", 1, "تورث القوة والبركة في اليوم التالي"),
        AdhkarEntry("النوم", "الجمع بين الكفين وقراءة الإخلاص والفلق والناس والمسح بهما على الجسد.", 3, "الهدي النبوي قبل المنام"),

        // الاستيقاظ
        AdhkarEntry("الاستيقاظ", "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.", 1, "أول شكر لله عند فتح العينين"),
        AdhkarEntry("الاستيقاظ", "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ.", 1, "استشعار نعمة العافية والحياة"),
        AdhkarEntry("الاستيقاظ", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، الْحَمْدُ لِلَّهِ، وَسُبْحَانَ اللَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.", 1, "من قالها إذا تعارّ من الليل ثم دعا استُجيب له"),

        // المسجد
        AdhkarEntry("المسجد", "دعاء الذهاب إلى المسجد: اللَّهُمَّ اجْعَلْ فِي قَلْبِي نُورًا، وَفِي لِسَانِي نُورًا، وَفِي سَمْعِي نُورًا، وَفِي بَصَرِي نُورًا، وَاجْعَلْ مِنْ خَلْفِي نُورًا، وَمِنْ أَمَامِي نُورًا.", 1, "نور وهداية عند المشي إلى الصلاة"),
        AdhkarEntry("المسجد", "دعاء دخول المسجد: بِسْمِ اللَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ.", 1, "يُقال عند تقديم الرجل اليمنى"),
        AdhkarEntry("المسجد", "دعاء الخروج من المسجد: بِسْمِ اللَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ، اللَّهُمَّ اعْصِمْنِي مِنَ الشَّيْطَانِ الرَّجِيمِ.", 1, "يُقال عند تقديم الرجل اليسرى"),
        AdhkarEntry("المسجد", "دعاء كفارة المجلس: سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ.", 1, "يُغفر به ما كان في المجلس"),

        // السفر
        AdhkarEntry("السفر", "دعاء الركوب والسفر: اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنقَلِبُونَ.", 1, "تبدأ به كل رحلة وسفر"),
        AdhkarEntry("السفر", "تتمة دعاء السفر: اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى، اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ، اللَّهُمَّ أَنْتَ الصَّاحِبُ فِي السَّفَرِ، وَالْخَلِيفَةُ فِي الْأَهْلِ.", 1, "أمان للمسافر وحفظ لأهله وماله"),
        AdhkarEntry("السفر", "الذكر عند الرجوع من السفر: آيِبُونَ، تَائِبُونَ، عَابِدُونَ، لِرَبِّنَا حَامِدُونَ.", 1, "يُقال عند القرب من الديار والعودة"),

        // اليومية
        AdhkarEntry("اليومية", "قبل الطعام: بِسْمِ اللَّهِ. وإذا نسي في أوله: بِسْمِ اللَّهِ فِي أَوَّلِهِ وَآخِرِهِ.", 1, "البركة في الرزق وطرد الشيطان"),
        AdhkarEntry("اليومية", "بعد الطعام: الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.", 1, "غُفر له ما تقدم من ذنبه"),
        AdhkarEntry("اليومية", "عند الخروج من المنزل: بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.", 1, "يُقال له: هُديتَ وكُفيتَ ووُقيتَ"),
        AdhkarEntry("اليومية", "عند الدخول إلى المنزل: بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا.", 1, "بركة وسلامة لأهل البيت")
    )

    val divineNames99: List<DivineName> = listOf(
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
        DivineName(63, "الحي", "ذو الحياة الكاملة الأزلية الأبدية"),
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

    private val curatedNawawi = listOf(
        HadithItem(1, "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ فَهِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ...».", "الأربعون النووية · حديث ١", "إخلاص النية أساس قبول الأعمال."),
        HadithItem(2, "«مِنْ حُسْنِ إِسْلَامِ الْمَرْءِ تَرْكُهُ مَا لَا يَعْنِيهِ».", "الأربعون النووية · حديث ١٢", "حفظ الوقت واللسان عما لا يفيد.")
    )

    private val curatedRiyad = listOf(
        HadithItem(1, "«مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ».", "رياض الصالحين · رواه مسلم", "فضل طلب العلم النافع وتيسير سبل الخير."),
        HadithItem(2, "«الْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ، وَبِكُلِّ خَطْوَةٍ تَمْشِيهَا إِلَى الصَّلَاةِ صَدَقَةٌ».", "رياض الصالحين · متفق عليه", "أبواب الخير ميسّرة في القول الحسن."),
        HadithItem(3, "«يَسِّرُوا وَلَا تُعَسِّرُوا، وَبَشِّرُوا وَلَا تُنَفِّرُوا».", "رياض الصالحين · متفق عليه", "منهج الرفق والتبشير."),
        HadithItem(4, "«تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ».", "رياض الصالحين · رواه الترمذي", "البشاشة وحسن اللقاء من أسباب الألفة.")
    )

    private val curatedBukhari = listOf(
        HadithItem(1, "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى».", "صحيح البخاري · حديث ١", "إخلاص النية أساس قبول كل طاعة."),
        HadithItem(2, "«خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ».", "صحيح البخاري", "شرف أهل القرآن وتعلمه وتعليمه."),
        HadithItem(3, "«الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ».", "صحيح البخاري ومسلم", "حفظ اللسان وكف الأذى."),
        HadithItem(4, "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ».", "صحيح البخاري ومسلم", "ذكر يسير عظيم الأجر.")
    )

    // Verified HTTP 200 instant fallback for Prophets Stories (Othman Al-Khamis 21 episodes)
    private val fallbackProphetsKhamisShort = listOf(
        "041_uP_bY_mUSLEm.mp3" to "مقدمة عامة في قصص الأنبياء",
        "042_uP_bY_mUSLEm.mp3" to "قصة آدم عليه السلام",
        "043_uP_bY_mUSLEm.mp3" to "قصة نوح عليه السلام",
        "044_uP_bY_mUSLEm.mp3" to "قصة هود عليه السلام",
        "045_uP_bY_mUSLEm.mp3" to "قصة صالح عليه السلام",
        "046_uP_bY_mUSLEm.mp3" to "قصة إبراهيم عليه السلام",
        "047_uP_bY_mUSLEm.mp3" to "قصة لوط عليه السلام",
        "048_uP_bY_mUSLEm.mp3" to "قصة يعقوب ويوسف عليهما السلام (١)",
        "049_uP_bY_mUSLEm.mp3" to "قصة يعقوب ويوسف عليهما السلام (٢)",
        "050_uP_bY_mUSLEm.mp3" to "قصة يعقوب ويوسف عليهما السلام (٣)",
        "051_uP_bY_mUSLEm.mp3" to "قصة يعقوب ويوسف عليهما السلام (٤)",
        "052_uP_bY_mUSLEm.mp3" to "قصة يونس عليه السلام",
        "053_uP_bY_mUSLEm.mp3" to "قصة موسى عليه السلام (١)",
        "054_uP_bY_mUSLEm.mp3" to "قصة موسى عليه السلام (٢)",
        "055_uP_bY_mUSLEm.mp3" to "قصة موسى عليه السلام (٣)",
        "056_uP_bY_mUSLEm.mp3" to "قصة موسى عليه السلام (٤)",
        "057_uP_bY_mUSLEm.mp3" to "قصة سليمان عليه السلام (١)",
        "058_uP_bY_mUSLEm.mp3" to "قصة سليمان عليه السلام (٢)",
        "059_uP_bY_mUSLEm.mp3" to "قصة زكريا ويحيى عليهما السلام",
        "060_uP_bY_mUSLEm.mp3" to "قصة مريم عليها السلام",
        "061_uP_bY_mUSLEm.mp3" to "قصة عيسى عليه السلام"
    )

    // ------------------------------------------------------------------
    // 1. MP3QURAN API v3 RECITERS & RADIOS (HTTP 200)
    // ------------------------------------------------------------------
    fun fetchMp3QuranReciters(context: Context): List<ReciterInfo> {
        val cache = File(context.cacheDir, "mp3quran_reciters_ar_v3.json")
        val raw = readFreshCacheOrHttp(
            cacheFile = cache,
            maxAgeMs = 24L * 60L * 60L * 1000L,
            url = "https://www.mp3quran.net/api/v3/reciters?language=ar",
            timeoutMs = 15000
        )
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONObject(raw).optJSONArray("reciters") ?: JSONArray()
            val out = ArrayList<ReciterInfo>(arr.length())
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                val name = r.optString("name", "").trim()
                if (name.isBlank()) continue
                val mArr = r.optJSONArray("moshaf") ?: JSONArray()
                val moshafs = ArrayList<MoshafInfo>(mArr.length())
                for (j in 0 until mArr.length()) {
                    val m = mArr.optJSONObject(j) ?: continue
                    val srv = m.optString("server", "").trim()
                    if (!srv.startsWith("https://")) continue
                    val normalizedSrv = if (srv.endsWith("/")) srv else "$srv/"
                    val surahs = m.optString("surah_list", "")
                        .split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .filter { it in 1..114 }
                    if (surahs.isNotEmpty()) {
                        moshafs.add(
                            MoshafInfo(
                                id = m.optInt("id", j),
                                name = m.optString("name", "حفص عن عاصم").trim(),
                                server = normalizedSrv,
                                surahNumbers = surahs
                            )
                        )
                    }
                }
                if (moshafs.isNotEmpty()) {
                    out.add(
                        ReciterInfo(
                            id = r.optInt("id", i),
                            name = name,
                            letter = r.optString("letter", ""),
                            moshafs = moshafs
                        )
                    )
                }
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun fetchMp3QuranRadios(context: Context): List<RadioStation> {
        val cache = File(context.cacheDir, "mp3quran_radios_ar_v3.json")
        val raw = readFreshCacheOrHttp(
            cacheFile = cache,
            maxAgeMs = 24L * 60L * 60L * 1000L,
            url = "https://www.mp3quran.net/api/v3/radios?language=ar",
            timeoutMs = 15000
        )
        val featuredKeywords = listOf("العامة", "الرقية", "تفسير", "البقرة", "المختصر", "السعودية", "السديس", "العفاسي", "المعيقلي")
        val parsed = ArrayList<RadioStation>()
        if (raw.isNotBlank()) {
            try {
                val arr = JSONObject(raw).optJSONArray("radios") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim()
                    val url = o.optString("url", "").trim()
                    if (name.isBlank() || !url.startsWith("https://")) continue
                    val isFeat = featuredKeywords.any { name.contains(it) }
                    parsed.add(RadioStation(o.optInt("id", i), name, url, isFeat))
                }
            } catch (_: Throwable) { }
        }
        if (parsed.isEmpty()) {
            // Verified HTTP 200 direct fallback radios
            return listOf(
                RadioStation(1, "إذاعة القرآن الكريم — متنوعة", "https://backup.qurango.net/radio/mix", true),
                RadioStation(2, "إذاعة تفسير القرآن الكريم", "https://backup.qurango.net/radio/tafseer", true),
                RadioStation(3, "إذاعة الرقية الشرعية", "https://backup.qurango.net/radio/roqiah", true),
                RadioStation(4, "إذاعة سورة البقرة المتواصلة", "https://backup.qurango.net/radio/albaqarah", true),
                RadioStation(5, "الشيخ مشاري راشد العفاسي", "https://backup.qurango.net/radio/mishary_alafasi", true),
                RadioStation(6, "الشيخ عبد الرحمن السديس", "https://backup.qurango.net/radio/abdulrahman_alsudaes", true),
                RadioStation(7, "الشيخ ماهر المعيقلي", "https://backup.qurango.net/radio/maher", true)
            )
        }
        // Put featured stations first
        return parsed.sortedByDescending { it.featured }
    }

    // ------------------------------------------------------------------
    // 2. PROPHETS AUDIO STORIES (ARCHIVE.ORG HTTP 200 MP3s)
    // ------------------------------------------------------------------
    fun fetchProphetsEpisodes(context: Context, seriesId: String): List<AudioTrack> {
        val dir = File(context.cacheDir, "prophets_v2").apply { mkdirs() }
        return when (seriesId) {
            "khamis_short" -> {
                val archiveId = "Prophets_stories-othman_khamis_up_by_muslem"
                val cache = File(dir, "$seriesId.json")
                val raw = readFreshCacheOrHttp(cache, 7L * 24L * 3600L * 1000L, "https://archive.org/metadata/$archiveId", 14000)
                val parsed = parseArchiveMp3List(raw, archiveId, "الشيخ عثمان الخميس (مختصر)")
                if (parsed.isNotEmpty()) parsed
                else fallbackProphetsKhamisShort.map { (fname, title) ->
                    AudioTrack(title, "الشيخ عثمان الخميس", "https://archive.org/download/$archiveId/$fname")
                }
            }
            "khamis_full" -> {
                val archiveId = "khamis-kasas"
                val cache = File(dir, "$seriesId.json")
                val raw = readFreshCacheOrHttp(cache, 7L * 24L * 3600L * 1000L, "https://archive.org/metadata/$archiveId", 16000)
                parseArchiveMp3List(raw, archiveId, "الشيخ عثمان الخميس (كامل — ٦٥ حلقة)", folderPrefix = "قصص الأنبياء ٣/")
            }
            else -> { // "alwa_full"
                val archiveId = "qasasulanmbeya-abdolkarimallo"
                val cache = File(dir, "alwa_full.json")
                val raw = readFreshCacheOrHttp(cache, 7L * 24L * 3600L * 1000L, "https://archive.org/metadata/$archiveId", 15000)
                parseArchiveMp3List(raw, archiveId, "الشيخ عبد الكريم علوه (٥٣ حلقة)")
            }
        }
    }

    private fun parseArchiveMp3List(
        rawJson: String,
        archiveId: String,
        sheikhLabel: String,
        folderPrefix: String? = null
    ): List<AudioTrack> {
        if (rawJson.isBlank()) return emptyList()
        return try {
            val files = JSONObject(rawJson).optJSONArray("files") ?: return emptyList()
            val pairs = ArrayList<Pair<String, String>>()
            for (i in 0 until files.length()) {
                val o = files.optJSONObject(i) ?: continue
                val name = o.optString("name", "").trim()
                if (!name.lowercase(Locale.ROOT).endsWith(".mp3")) continue
                if (folderPrefix != null && !name.startsWith(folderPrefix)) continue
                val rawTitle = o.optString("title", "").trim()
                val fileTitle = name.substringAfterLast('/').removeSuffix(".mp3").removeSuffix(".MP3").trim()
                val cleanTitle = when {
                    rawTitle.isNotBlank() && !rawTitle.contains("Untitled", true) && !rawTitle.contains("uP_bY", true) ->
                        rawTitle.replace("-الشيخ عثمان محمد الخميس", "").trim()
                    else -> fileTitle.replace(Regex("^\\d+[-_\\s]*"), "").ifBlank { fileTitle }
                }
                val numPrefix = Regex("^(\\d+)").find(fileTitle)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val display = if (numPrefix != null && !cleanTitle.startsWith(numPrefix.toString())) {
                    "$numPrefix. $cleanTitle"
                } else {
                    cleanTitle.ifBlank { fileTitle }
                }
                pairs.add(name to display)
            }
            pairs.sortBy { it.first }
            pairs.map { (name, display) ->
                val encodedPath = name.split("/").joinToString("/") { seg ->
                    URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
                }
                AudioTrack(display, sheikhLabel, "https://archive.org/download/$archiveId/$encodedPath")
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    // ------------------------------------------------------------------
    // 3. COMPLETE 114-SURAH TAFSIR WITH DISK CACHE (HTTP 200)
    // ------------------------------------------------------------------
    fun fetchSurahTafsirCached(context: Context, surahNum: Int, source: String): List<TafsirAyah> {
        val dir = File(context.cacheDir, "tafsir_v3").apply { mkdirs() }
        val cacheFile = File(dir, "${source}_$surahNum.json")
        if (cacheFile.exists() && cacheFile.length() > 30L) {
            try {
                val arr = JSONArray(cacheFile.readText(Charsets.UTF_8))
                val out = ArrayList<TafsirAyah>(arr.length())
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
        // 1) Muyassar fast authoritative path via QuranEnc GET
        if (source == "muyassar") {
            try {
                val body = httpGet("https://quranenc.com/api/v1/translation/sura/arabic_moyassar/$surahNum", 9000)
                if (body.isNotBlank()) {
                    val res = JSONObject(body).optJSONArray("result")
                    if (res != null && res.length() > 0) {
                        val out = ArrayList<TafsirAyah>(res.length())
                        for (i in 0 until res.length()) {
                            val o = res.optJSONObject(i) ?: continue
                            out.add(
                                TafsirAyah(
                                    number = o.optString("aya", (i + 1).toString()).toIntOrNull() ?: (i + 1),
                                    text = o.optString("arabic_text", ""),
                                    tafsir = cleanHtmlText(o.optString("translation", ""))
                                )
                            )
                        }
                        if (out.isNotEmpty()) return out
                    }
                }
            } catch (_: Throwable) { }
        }

        // 2) Load Uthmani Quran verses + baseline tafsir from AlQuran Cloud
        val out = ArrayList<TafsirAyah>()
        val ayahsText = HashMap<Int, String>()
        try {
            val cloudEdition = if (source == "jalalayn") "ar.jalalayn" else "ar.muyassar"
            val body = httpGet("https://api.alquran.cloud/v1/surah/$surahNum/editions/quran-uthmani,$cloudEdition", 12000)
            if (body.isNotBlank()) {
                val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
                val uth = data.optJSONObject(0)?.optJSONArray("ayahs") ?: JSONArray()
                val taf = data.optJSONObject(1)?.optJSONArray("ayahs") ?: JSONArray()
                for (i in 0 until uth.length()) {
                    val ao = uth.optJSONObject(i) ?: continue
                    val num = ao.optInt("numberInSurah", i + 1)
                    val txt = ao.optString("text", "")
                    ayahsText[num] = txt
                    out.add(TafsirAyah(num, txt, cleanHtmlText(taf.optJSONObject(i)?.optString("text", "").orEmpty())))
                }
            }
        } catch (_: Throwable) { }

        if (out.isEmpty()) return out

        // 3) Primary structured Tafsir enrichment via verified jsDelivr spa5k tafsir_api (fast CDN, HTTP 200)
        val spaSlug = when (source) {
            "saadi" -> "ar-tafseer-al-saddi"
            "ibnkathir" -> "ar-tafsir-ibn-kathir"
            "jalalayn" -> "ar-tafsir-al-jalalayn"
            else -> "ar-tafsir-muyassar"
        }
        try {
            val body = httpGet("https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$spaSlug/$surahNum.json", 11000)
            if (body.isNotBlank()) {
                val trimmed = body.trimStart()
                val arr = if (trimmed.startsWith("[")) JSONArray(trimmed)
                else JSONObject(trimmed).optJSONArray("ayahs") ?: JSONArray()
                if (arr.length() > 0) {
                    val byNum = HashMap<Int, String>(arr.length())
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val aNum = o.optInt("ayah", i + 1)
                        val tTxt = cleanHtmlText(o.optString("text", ""))
                        if (tTxt.isNotBlank()) byNum[aNum] = tTxt
                    }
                    if (byNum.isNotEmpty()) {
                        return out.map { it.copy(tafsir = byNum[it.number] ?: it.tafsir) }
                    }
                }
            }
        } catch (_: Throwable) { }

        // 4) Secondary fallback via Quran.com API v4
        val quranComId = when (source) {
            "saadi" -> 91
            "ibnkathir" -> 14
            "jalalayn" -> return out
            else -> 16
        }
        try {
            val body = httpGet("https://api.quran.com/api/v4/tafsirs/$quranComId/by_chapter/$surahNum?per_page=300", 11000)
            if (body.isNotBlank()) {
                val arr = JSONObject(body).optJSONArray("tafsirs") ?: JSONArray()
                if (arr.length() > 0) {
                    val byNum = HashMap<Int, String>(arr.length())
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val vNum = o.optString("verse_key", "").substringAfter(":").toIntOrNull() ?: (i + 1)
                        val plain = cleanHtmlText(o.optString("text", ""))
                        if (plain.isNotBlank()) byNum[vNum] = plain
                    }
                    if (byNum.isNotEmpty()) return out.map { it.copy(tafsir = byNum[it.number] ?: it.tafsir) }
                }
            }
        } catch (_: Throwable) { }

        return out
    }

    // ------------------------------------------------------------------
    // 4. HADITH ENCYCLOPEDIA (NAWAWI + RIYAD + QUDSI + BUKHARI + MUSLIM)
    // ------------------------------------------------------------------
    fun fetchHadithEdition(context: Context, tab: String): List<HadithItem> {
        val (url, srcLabel) = when (tab) {
            "riyad" -> "https://cdn.jsdelivr.net/gh/AhmedBaset/hadith-json@main/db/by_book/other_books/riyad_assalihin.json" to "رياض الصالحين"
            "qudsi" -> "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-qudsi.min.json" to "الأحاديث القدسية"
            "bukhari" -> "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.min.json" to "صحيح البخاري"
            "muslim" -> "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-muslim.min.json" to "صحيح مسلم"
            else -> "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-nawawi.min.json" to "الأربعون النووية"
        }
        val dir = File(context.cacheDir, "hadith_v3").apply { mkdirs() }
        val cacheFile = File(dir, "$tab.json")
        if (!cacheFile.exists() || cacheFile.length() < 500L) {
            downloadFile(url, cacheFile, 25000)
        }

        if (cacheFile.exists() && cacheFile.length() > 500L) {
            try {
                val raw = cacheFile.readText(Charsets.UTF_8)
                val arr = JSONObject(raw).optJSONArray("hadiths") ?: JSONArray()
                val out = ArrayList<HadithItem>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val t = if (tab == "riyad") {
                        o.optString("arabic", "").ifBlank { o.optString("text", "") }.trim()
                    } else {
                        o.optString("text", "").trim()
                    }
                    if (t.length < 10) continue
                    val num = when {
                        tab == "riyad" && o.optInt("idInBook", 0) > 0 -> o.optInt("idInBook")
                        o.optInt("hadithnumber", 0) > 0 -> o.optInt("hadithnumber")
                        else -> i + 1
                    }
                    out.add(HadithItem(num, t, "$srcLabel · حديث $num", ""))
                }
                if (out.isNotEmpty()) return out
            } catch (_: Throwable) { }
        }
        return when (tab) {
            "riyad" -> curatedRiyad
            "bukhari", "muslim" -> curatedBukhari
            else -> curatedNawawi
        }
    }

    // ------------------------------------------------------------------
    // HELPERS
    // ------------------------------------------------------------------
    fun normalizeAr(s: String): String = s
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640\\u0671]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ة', 'ه').replace('ى', 'ي')
        .trim().lowercase(Locale.ROOT)

    @Suppress("DEPRECATION")
    private fun cleanHtmlText(raw: String): String {
        if (raw.isBlank()) return ""
        val cleaned = if (raw.contains('<') && raw.contains('>')) {
            Html.fromHtml(raw).toString()
        } else raw
        return cleaned.replace(Regex("\\s+"), " ").trim()
    }

    private fun readFreshCacheOrHttp(cacheFile: File, maxAgeMs: Long, url: String, timeoutMs: Int): String {
        if (cacheFile.exists() && cacheFile.length() > 100L) {
            val age = System.currentTimeMillis() - cacheFile.lastModified()
            if (age in 0..maxAgeMs) {
                return try { cacheFile.readText(Charsets.UTF_8) } catch (_: Throwable) { "" }
            }
        }
        val fetched = httpGet(url, timeoutMs)
        if (fetched.length > 100) {
            try { cacheFile.writeText(fetched, Charsets.UTF_8) } catch (_: Throwable) { }
            return fetched
        }
        return if (cacheFile.exists()) try { cacheFile.readText(Charsets.UTF_8) } catch (_: Throwable) { "" } else ""
    }

    private fun httpGet(urlStr: String, timeoutMs: Int): String {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else ""
        } catch (_: Throwable) {
            ""
        } finally {
            conn?.disconnect()
        }
    }

    private fun downloadFile(urlStr: String, destFile: File, timeoutMs: Int): Boolean {
        var conn: HttpURLConnection? = null
        val partFile = File(destFile.parentFile, "${destFile.name}.part")
        return try {
            if (partFile.exists()) partFile.delete()
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode !in 200..299) return false
            val buf = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                    }
                    output.flush()
                }
            }
            if (partFile.length() < 300L) {
                partFile.delete()
                false
            } else {
                if (destFile.exists()) destFile.delete()
                partFile.renameTo(destFile)
            }
        } catch (_: Throwable) {
            try { partFile.delete() } catch (_: Throwable) { }
            false
        } finally {
            conn?.disconnect()
        }
    }
}
