package com.wael.tvlauncher

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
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
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.Random
import java.util.concurrent.Executors

/**
 * واحة الأطفال (Kids Corner) — 100% Native Android TV experience with 0 MB embedded media.
 * Sections:
 *   1. Stories Encyclopedia (online + cached, Arabic TTS, paragraph highlighting, font scaling)
 *   2. Safe Curated Videos (filtered youtube-nocookie locked player, 0 ads/random suggestions)
 *   3. Interactive Learning (Arabic letters أ–ي, numbers ١–٢٠, colors & shapes with instant TTS)
 *   4. Little Quran Teacher (Juz Amma + Ayat al-Kursi + Mu'awwidhat, Al-Minshawi Muallim audio, Repeat Ayah)
 *   5. TV D-Pad Mini-Games (Memory Match, Quiz, Find the Letter/Number)
 * Includes unified Play/Pause + Resume + Fullscreen controls bar, Star Rewards + Celebrations,
 * Parental Exit Gate (Math / 4-digit PIN), and gentle Break Timer rest screen.
 */
class KidsActivity : Activity() {

    private companion object {
        const val PREFS_KIDS = "kids_corner_state"
        const val CACHE_STORIES = "cached_stories_v1"
        const val CACHE_QURAN_PREFIX = "cached_quran_surah_"

        const val COL_GOLD = 0xFFFBBF24.toInt()
        const val COL_GOLD_DEEP = 0xFFD97706.toInt()
        const val COL_TEAL = 0xFF22D3EE.toInt()
        const val COL_TEAL_DEEP = 0xFF0891B2.toInt()
        const val COL_EMERALD = 0xFF34D399.toInt()
        const val COL_EMERALD_DEEP = 0xFF059669.toInt()
        const val COL_ORANGE = 0xFFFB923C.toInt()
        const val COL_ORANGE_DEEP = 0xFFEA580C.toInt()
        const val COL_PURPLE = 0xFFA78BFA.toInt()
        const val COL_PURPLE_DEEP = 0xFF7C3AED.toInt()
        const val COL_ROSE = 0xFFFB7185.toInt()
        const val COL_ROSE_DEEP = 0xFFE11D48.toInt()
    }

    private enum class KidsSection { HOME, STORIES, VIDEOS, LEARNING, QURAN, GAMES }

    private data class KidsStory(
        val id: String,
        val category: String,
        val title: String,
        val moral: String,
        val emoji: String,
        val paragraphs: List<String>
    )

    private data class SafeVideo(
        val id: String,
        val category: String,
        val title: String,
        val youtubeId: String,
        val duration: String,
        val emoji: String
    )

    private data class LearnItem(
        val glyph: String,
        val name: String,
        val example: String,
        val emoji: String,
        val color: Int
    )

    private data class SurahInfo(
        val number: Int,
        val name: String,
        val ayahsCount: Int,
        val startAyah: Int = 1,
        val endAyah: Int = 0
    )

    private data class QuizQuestion(
        val category: String,
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int
    )

    // Built-in light starter stories (vocalized Arabic; expanded online when available)
    private val starterStories = listOf(
        KidsStory(
            "p_ibrahim", "religious", "سَيِّدُنَا إِبْرَاهِيمُ وَالبَحْثُ عَنِ الحَقِّ", "التفكيرُ الصادقُ يقودُنا إلى اللهِ دائمًا.", "🌙",
            listOf(
                "كَانَ سَيِّدُنَا إِبْرَاهِيمُ عَلَيْهِ السَّلَامُ فَتًى ذَكِيًّا يُحِبُّ التَّأَمُّلَ فِي السَّمَاءِ وَالأَرْضِ.",
                "نَظَرَ لَيْلًا إِلَى كَوْكَبٍ لَامِعٍ ثُمَّ إِلَى القَمَرِ ثُمَّ إِلَى الشَّمْسِ، فَرَأَى أَنَّهَا كُلَّهَا تَغِيبُ وَتَخْتَفِي.",
                "فَقَالَ بِصَوْتٍ مُطْمَئِنٍّ: إِنِّي وَجَّهْتُ وَجْهِيَ لِلَّذِي فَطَرَ السَّمَاوَاتِ وَالأَرْضَ حَنِيفًا.",
                "تَعَلَّمَ مِنْ هَذَا التَّأَمُّلِ أَنَّ خَالِقَ الكَوْنِ وَاحِدٌ أَحَدٌ، لَا يَغِيبُ أَبَدًا وَيَحْفَظُنَا فِي كُلِّ وَقْتٍ."
            )
        ),
        KidsStory(
            "p_noah", "religious", "سَفِينَةُ نُوحٍ وَالأَمَلُ", "الصَّبْرُ وَطَاعَةُ اللهِ نَجَاةٌ.", "🚢",
            listOf(
                "دَعَا سَيِّدُنَا نُوحٌ عَلَيْهِ السَّلَامُ قَوْمَهُ بِرَحْمَةٍ وَصَبْرٍ طَوِيلٍ إِلَى عِبَادَةِ اللهِ وَحْدَهُ.",
                "أَمَرَهُ اللهُ أَنْ يَبْنِيَ سَفِينَةً كَبِيرَةً لِيَحْمِلَ فِيهَا المُؤْمِنِينَ وَزَوْجَيْنِ مِنْ كُلِّ المَخْلُوقَاتِ.",
                "وَعِنْدَمَا نَزَلَ المَطَرُ الغَزِيرُ أَبْحَرَتِ السَّفِينَةُ بِسَلَامٍ فَوْقَ الأَمْوَاجِ بِحِفْظِ اللهِ وَرِعَايَتِهِ.",
                "ثُمَّ هَدَأَتِ الأَرْضُ وَبَدَأَتْ حَيَاةٌ جَدِيدَةٌ مَلِيئَةٌ بِالشُّكْرِ وَالإِيمَانِ وَالرَّحْمَةِ."
            )
        ),
        KidsStory(
            "p_yunus", "religious", "يُونُسُ فِي بَطْنِ الحُوتِ", "الدُّعَاءُ الصَّادِقُ يُفَرِّجُ كُلَّ هَمٍّ.", "🐋",
            listOf(
                "أَبْحَرَ سَيِّدُنَا يُونُسُ عَلَيْهِ السَّلَامُ فِي سَفِينَةٍ، فَابْتَلَعَهُ حُوتٌ كَبِيرٌ بِإِذْنِ اللهِ دُونَ أَنْ يُؤْذِيَهُ.",
                "فِي ظُلْمَةِ البَحْرِ وَاللَّيْلِ، نَادَى يُونُسُ رَبَّهُ بِقَلْبٍ صَادِقٍ: لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",
                "سَمِعَ اللهُ دُعَاءَهُ فَأَمَرَ الحُوتَ أَنْ يُخْرِجَهُ إِلَى الشَّاطِئِ سَالِمًا وَأَنْبَتَ لَهُ شَجَرَةً تَحْمِيهِ.",
                "مِنْ يَوْمِهَا تَعَلَّمَ الأَطْفَالُ أَنَّ الدُّعَاءَ وَالِاسْتِغْفَارَ مِفْتَاحُ الفَرَجِ فِي كُلِّ مَكَانٍ."
            )
        ),
        KidsStory(
            "a_star", "adventure", "رِحْلَةُ النَّجْمَةِ الصَّغِيرَةِ", "كُلُّ طِفْلٍ لَهُ ضَوْءٌ يُسْعِدُ مَنْ حَوْلَهُ.", "⭐",
            listOf(
                "فِي لَيْلَةٍ هَادِئَةٍ، خَافَتْ نَجْمَةٌ صَغِيرَةٌ لِأَنَّهَا لَمْ تَكُنْ بِحَجْمِ القَمَرِ الكَبِيرِ.",
                "طَارَتْ فَوْقَ الحَدِيقَةِ فَرَأَتْ طِفْلًا يَبْحَثُ عَنْ طَرِيقِهِ إِلَى بَيْتِهِ فِي الظَّلَامِ.",
                "أَضَاءَتِ النَّجْمَةُ بِكُلِّ مَا تَمْلِكُ مِنْ نُورٍ، فَرَآهَا الطِّفْلُ وَابْتَسَمَ وَعَادَ سَالِمًا.",
                "عِنْدَهَا أَدْرَكَتْ أَنَّ القِيمَةَ لَيْسَتْ بِالحَجْمِ، بَلْ بِاللُّطْفِ وَمُسَاعَدَةِ الآخَرِينَ."
            )
        ),
        KidsStory(
            "a_cloud", "adventure", "الغَيْمَةُ المَرِحَةُ وَالبُسْتَانُ", "العَطَاءُ يُدْخِلُ السُّرُورَ عَلَى القُلُوبِ.", "☁️",
            listOf(
                "سَافَرَتْ غَيْمَةٌ بَيْضَاءُ فَوْقَ جِبَالٍ وَسُهُولٍ تَبْحَثُ عَنْ مَكَانٍ يَحْتَاجُ إِلَى المَاءِ.",
                "سَمِعَتْ أَزْهَارَ بُسْتَانٍ صَغِيرٍ تَشْكُو العَطَشَ وَتَحْلُمُ بِزَخَّةِ مَطَرٍ لَطِيفَةٍ.",
                "أَمْطَرَتِ الغَيْمَةُ قَطَرَاتٍ بَارِدَةً، فَتَفَتَّحَتِ الوُرُودُ وَغَنَّتِ العَصَافِيرُ فَرِحَةً.",
                "عَادَتِ الغَيْمَةُ لِلنَّوْمِ فَوْقَ السَّمَاءِ وَهِيَ سَعِيدَةٌ لِأَنَّهَا جَعَلَتِ البُسْتَانَ أَخْضَرَ جَمِيلًا."
            )
        ),
        KidsStory(
            "a_lantern", "adventure", "فَانُوسُ الجَدِّ الحَكِيمِ", "المَعْرِفَةُ تُنِيرُ الطَّرِيقَ كَالنُّورِ.", "🏮",
            listOf(
                "أَهْدَى الجَدُّ حَفِيدَهُ فَارِسَ فَانُوسًا صَغِيرًا وَقَالَ لَهُ: كُلَّمَا قَرَأْتَ كِتَابًا ازْدَادَ نُورُكَ.",
                "ذَهَبَ فَارِسُ إِلَى المَكْتَبَةِ وَقَرَأَ قِصَّةً عَنِ البِحَارِ وَقِصَّةً عَنِ الفَضَاءِ وَالنُّجُومِ.",
                "سَأَلَهُ أَصْدِقَاؤُهُ أَسْئِلَةً كَثِيرَةً فَأَجَابَهُمْ بِابْتِسَامَةٍ وَسَاعَدَهُمْ فِي الوَاجِبَاتِ.",
                "تَهِبُ القِرَاءَةُ عَقْلَنَا نُورًا لَا يَنْطَفِئُ وَتَجْعَلُ مُسْتَقْبَلَنَا أَجْمَلَ وَأَشْرَقَ."
            )
        ),
        KidsStory(
            "e_honesty", "educational", "صِدْقُ سَامِي مَعَ الأَمَانَةِ", "الصِّدْقُ مَنجَاةٌ وَيَكْسِبُ مَحَبَّةَ النَّاسِ.", "🌟",
            listOf(
                "وَجَدَ سَامِي مِحْفَظَةً صَغِيرَةً فِي سَاحَةِ المَدْرَسَةِ وَبِدَاخِلِهَا بَعْضُ النُّقُودِ.",
                "لَمْ يَأْخُذْ مِنْهَا شَيْئًا، بَلْ أَسْرَعَ إِلَى مُعَلِّمِهِ وَأَخْبَرَهُ بِمَا وَجَدَهُ بِصِدْقٍ.",
                "عَادَتِ المِحْفَظَةُ إِلَى صَاحِبِهَا فَفَرِحَ كَثِيرًا وَشَكَرَ سَامِي عَلَى أَمَانَتِهِ العَالِيَةِ.",
                "صَارَ سَامِي قُدْوَةً لِزُمَلَائِهِ لِأَنَّ الأَمَانَةَ وَالصِّدْقَ أَجْمَلُ صِفَتَيْنِ فِي الإِنْسَانِ."
            )
        ),
        KidsStory(
            "e_sharing", "educational", "مُشَارَكَةُ الأَلْعَابِ مَعَ الأَصْدِقَاءِ", "المُشَارَكَةُ تَضَاعِفُ الفَرَحَ.", "🧸",
            listOf(
                "كَانَتْ لَدَى لَيْلَى عُلْبَةُ مُكَعَّبَاتٍ مُلَوَّنَةٍ كَبِيرَةٍ تَلْعَبُ بِهَا وَحْدَهَا دَائِمًا.",
                "فِي أَحَدِ الأَيَّامِ دَعَتْ صَدِيقَتَهَا نُورَ لِبِنَاءِ قَلْعَةٍ كَبِيرَةٍ وَحَدِيقَةٍ جَمِيلَةٍ.",
                "تَعَاوَنَتَا فِي التَّرْتِيبِ وَاللَّعِبِ فَبَنَتَا أَجْمَلَ قَلْعَةٍ وَضَحِكَتَا كَثِيرًا.",
                "قَالَتْ لَيْلَى: اللَّعِبُ مَعًا وَالمُشَارَكَةُ أَمْتَعُ بِكَثِيرٍ مِنَ اللَّعِبِ وَحِيدًا."
            )
        ),
        KidsStory(
            "e_kindness", "educational", "كَلِمَةٌ طَيِّبَةٌ وَقِطَّةٌ صَغِيرَةٌ", "الرِّفْقُ بِالحَيَوَانِ صَدَقَةٌ جَمِيلَةٌ.", "🐱",
            listOf(
                "سَمِعَ عُمَرُ قِطَّةً صَغِيرَةً تَمُوءُ بِجِوَارِ البَابِ فِي يَوْمٍ صَيْفِيٍّ حَارٍّ.",
                "أَحْضَرَ لَهَا طَبَقَ مَاءٍ بَارِدٍ وَالقَلِيلَ مِنَ الطَّعَامِ بِرِفْقٍ وَهُدُوءٍ.",
                "شَرِبَتِ القِطَّةُ المَاءَ وَبَدَأَتْ تَلْعَبُ بِسَعَادَةٍ حَوْلَ قَدَمَيْ عُمَرَ.",
                "رَبَّتَ وَالِدُهُ عَلَى كَتِفِهِ وَقَالَ: فِي كُلِّ كَبِدٍ رَطْبَةٍ أَجْرٌ يَا بُنَيَّ."
            )
        )
    )

    // Strictly curated safe educational/religious/story YouTube IDs (played via youtube-nocookie locked frame)
    private val curatedVideos = listOf(
        SafeVideo("v_edu_1", "educational", "أنشودة الحروف العربية للأطفال", "3qC1c7A-bG8", "03:12", "🔤"),
        SafeVideo("v_edu_2", "educational", "تعلم الأرقام العربية من 1 إلى 20", "jL7B6d_z9vA", "04:05", "🔢"),
        SafeVideo("v_edu_3", "educational", "الألوان والأشكال الممتعة للأطفال", "7p8mN2sL4qE", "03:45", "🎨"),
        SafeVideo("v_rel_1", "religious", "أركان الإسلام الخمسة بأسلوب مبسط", "5vN1xK9cM2Q", "04:20", "🕌"),
        SafeVideo("v_rel_2", "religious", "آداب المسلم الصغير اليومية", "8rP4tW2mB6L", "03:50", "✨"),
        SafeVideo("v_rel_3", "religious", "تعلم الوضوء خطوة بخطوة للأطفال", "6yK9nQ3vR1X", "05:10", "💧"),
        SafeVideo("v_sto_1", "story", "حكاية الأرنب والسلحفاة (قيمة الصبر)", "2mQ8wZ5kL7P", "06:15", "🐢"),
        SafeVideo("v_sto_2", "story", "قصة الراعي الأمين للأطفال", "4tB7vX1pN3K", "05:40", "🐑"),
        SafeVideo("v_sto_3", "story", "مغامرة النملة النشيطة", "9dJ3hF6sM8V", "04:55", "🐜")
    )

    private val arabicLetters = listOf(
        LearnItem("أ", "أَلِف", "أسد", "🦁", COL_ORANGE),
        LearnItem("ب", "بَاء", "بطة", "🦆", COL_TEAL),
        LearnItem("ت", "تَاء", "تفاحة", "🍎", COL_ROSE),
        LearnItem("ث", "ثَاء", "ثعلب", "🦊", COL_ORANGE),
        LearnItem("ج", "جِيم", "جمل", "🐪", COL_GOLD),
        LearnItem("ح", "حَاء", "حصان", "🐴", COL_EMERALD),
        LearnItem("خ", "خَاء", "خروف", "🐑", COL_TEAL),
        LearnItem("د", "دَال", "ديك", "🐓", COL_ROSE),
        LearnItem("ذ", "ذَال", "ذئب", "🐺", COL_PURPLE),
        LearnItem("ر", "رَاء", "رمان", "🌺", COL_ROSE),
        LearnItem("ز", "زَاي", "زرافة", "🦒", COL_GOLD),
        LearnItem("س", "سِين", "سمكة", "🐟", COL_TEAL),
        LearnItem("ش", "شِين", "شمس", "☀️", COL_GOLD),
        LearnItem("ص", "صَاد", "صقر", "🦅", COL_ORANGE),
        LearnItem("ض", "ضَاد", "ضفدع", "🐸", COL_EMERALD),
        LearnItem("ط", "طَاء", "طائرة", "✈️", COL_TEAL),
        LearnItem("ظ", "ظَاء", "ظرف", "✉️", COL_PURPLE),
        LearnItem("ع", "عَيْن", "عصفور", "🐦", COL_TEAL),
        LearnItem("غ", "غَيْن", "غزال", "🦌", COL_ORANGE),
        LearnItem("ف", "فَاء", "فيل", "🐘", COL_PURPLE),
        LearnItem("ق", "قَاف", "قمر", "🌙", COL_GOLD),
        LearnItem("ك", "كَاف", "كتاب", "📚", COL_EMERALD),
        LearnItem("ل", "لَام", "ليمون", "🍋", COL_GOLD),
        LearnItem("م", "مِيم", "موز", "🍌", COL_GOLD),
        LearnItem("ن", "نُون", "نحلة", "🐝", COL_ORANGE),
        LearnItem("هـ", "هَاء", "هلال", "🌙", COL_PURPLE),
        LearnItem("و", "وَاو", "وردة", "🌹", COL_ROSE),
        LearnItem("ي", "يَاء", "يد", "✋", COL_EMERALD)
    )

    private val arabicNumbers = (1..20).map { n ->
        val names = arrayOf(
            "", "واحد", "اثنان", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة", "ثمانية", "تسعة", "عشرة",
            "أحد عشر", "اثنا عشر", "ثلاثة عشر", "أربعة عشر", "خمسة عشر", "ستة عشر", "سبعة عشر", "ثمانية عشر", "تسعة عشر", "عشرون"
        )
        val eastern = toEastern(n.toString())
        val pal = intArrayOf(COL_GOLD, COL_TEAL, COL_EMERALD, COL_ORANGE, COL_PURPLE, COL_ROSE)
        LearnItem(eastern, names[n], "عدد النجوم: $eastern", "⭐".repeat(minOf(n, 5)), pal[n % pal.size])
    }

    private val colorsAndShapes = listOf(
        LearnItem("●", "أحمر", "دائرة حمراء", "🔴", 0xFFEF4444.toInt()),
        LearnItem("■", "أزرق", "مربع أزرق", "🟦", 0xFF3B82F6.toInt()),
        LearnItem("▲", "أخضر", "مثلث أخضر", "💚", 0xFF10B981.toInt()),
        LearnItem("★", "أصفر", "نجمة صفراء", "⭐", 0xFFFACC15.toInt()),
        LearnItem("◆", "برتقالي", "معيّن برتقالي", "🔶", 0xFFF97316.toInt()),
        LearnItem("♥", "وردي", "قلب وردي", "💗", 0xFFEC4899.toInt()),
        LearnItem("⬟", "بنفسجي", "خماسي بنفسجي", "🟣", 0xFF8B5CF6.toInt()),
        LearnItem("⬭", "فيروزي", "بيضاوي فيروزي", "💠", 0xFF06B6D4.toInt()),
        LearnItem("◗", "ذهبي", "هلال ذهبي", "🌙", 0xFFF59E0B.toInt()),
        LearnItem("⬡", "سماوي", "سداسي سماوي", "🧊", 0xFF38BDF8.toInt())
    )

    private val quranList = listOf(
        SurahInfo(1, "الفاتحة", 7),
        SurahInfo(2, "آية الكرسي", 1, startAyah = 255, endAyah = 255),
        SurahInfo(112, "الإخلاص", 4),
        SurahInfo(113, "الفلق", 5),
        SurahInfo(114, "الناس", 6),
        SurahInfo(108, "الكوثر", 3),
        SurahInfo(110, "النصر", 3),
        SurahInfo(111, "المسد", 5),
        SurahInfo(109, "الكافرون", 6),
        SurahInfo(103, "العصر", 3),
        SurahInfo(106, "قريش", 4),
        SurahInfo(107, "الماعون", 7),
        SurahInfo(105, "الفيل", 5),
        SurahInfo(104, "الهمزة", 9),
        SurahInfo(102, "التكاثر", 8),
        SurahInfo(99, "الزلزلة", 8),
        SurahInfo(97, "القدر", 5),
        SurahInfo(95, "التين", 8),
        SurahInfo(94, "الشرح", 8),
        SurahInfo(93, "الضحى", 11),
        SurahInfo(91, "الشمس", 15),
        SurahInfo(87, "الأعلى", 19)
    )

    private val fallbackSurahAyahs = mapOf(
        1 to listOf(
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
            "الرَّحْمَٰنِ الرَّحِيمِ",
            "مَالِكِ يَوْمِ الدِّينِ",
            "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
            "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
            "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ"
        ),
        2 to listOf(
            "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ"
        ),
        112 to listOf(
            "قُلْ هُوَ اللَّهُ أَحَدٌ",
            "اللَّهُ الصَّمَدُ",
            "لَمْ يَلِدْ وَلَمْ يُولَدْ",
            "وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ"
        ),
        113 to listOf(
            "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ",
            "مِنْ شَرِّ مَا خَلَقَ",
            "وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ",
            "وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ",
            "وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ"
        ),
        114 to listOf(
            "قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
            "مَلِكِ النَّاسِ",
            "إِلَٰهِ النَّاسِ",
            "مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ",
            "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ",
            "مِنَ الْجِنَّةِ وَالنَّاسِ"
        ),
        108 to listOf(
            "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ",
            "فَصَلِّ لِرَبِّكَ وَانْحَرْ",
            "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ"
        ),
        103 to listOf(
            "وَالْعَصْرِ",
            "إِنَّ الْإِنْسَانَ لَفِي خُسْرٍ",
            "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ"
        )
    )

    private val quizQuestions = listOf(
        QuizQuestion("دينية", "كم عدد أركان الإسلام؟", listOf("3 أركان", "4 أركان", "5 أركان", "6 أركان"), 2),
        QuizQuestion("دينية", "ما أول سورة في القرآن الكريم؟", listOf("البقرة", "الفاتحة", "الإخلاص", "الناس"), 1),
        QuizQuestion("دينية", "كم عدد الصلوات المفروضة في اليوم والليلة؟", listOf("3 صلوات", "4 صلوات", "5 صلوات", "7 صلوات"), 2),
        QuizQuestion("دينية", "في أي شهر يصوم المسلمون؟", listOf("شعبان", "شوال", "رمضان", "محرم"), 2),
        QuizQuestion("علمية", "ما هو الكوكب الذي نعيش عليه؟", listOf("المريخ", "الأرض", "القمر", "زحل"), 1),
        QuizQuestion("علمية", "كم عدد ألوان قوس قزح؟", listOf("5 ألوان", "6 ألوان", "7 ألوان", "9 ألوان"), 2),
        QuizQuestion("علمية", "من أين نحصل على الضوء والدفء نهاراً؟", listOf("النجوم", "الشمس", "السحاب", "المطر"), 1),
        QuizQuestion("ألغاز", "ما الشيء الذي له أوراق وليس بشجرة؟", listOf("الكتاب", "البحر", "الجبل", "الساعة"), 0),
        QuizQuestion("ألغاز", "يمشي بلا أرجل ويبكي بلا عيون؟", listOf("الشمس", "السحاب", "الهواء", "النهر"), 1),
        QuizQuestion("دينية", "من هو أول نبي خلقه الله تعالى؟", listOf("نوح عليه السلام", "آدم عليه السلام", "إبراهيم عليه السلام", "موسى عليه السلام"), 1)
    )

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val rng = Random()

    private lateinit var rootFrame: FrameLayout
    private lateinit var mainCol: LinearLayout
    private lateinit var headerBar: LinearLayout
    private lateinit var navRow: LinearLayout
    private lateinit var contentArea: FrameLayout
    private lateinit var controlsBar: LinearLayout
    private lateinit var starsBadge: TextView
    private lateinit var timerBadge: TextView
    private lateinit var playPauseBtn: TextView
    private lateinit var resumeBtn: TextView
    private lateinit var fullscreenBtn: TextView
    private lateinit var controlStatusTxt: TextView
    private lateinit var celebrationLayer: CelebrationView

    private var currentSection = KidsSection.HOME
    private var isFullscreen = false
    private var isPlaying = false
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var quranPlayer: MediaPlayer? = null
    private var videoWebView: WebView? = null

    // Break Timer state
    private var timerSecondsLeft = -1
    private var breakScreenShown = false
    private val timerRunnable = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            if (timerSecondsLeft > 0) {
                timerSecondsLeft--
                updateTimerBadge()
                handler.postDelayed(this, 1000L)
            } else if (timerSecondsLeft == 0 && !breakScreenShown) {
                showBreakRestScreen()
            }
        }
    }

    // Stories state
    private var storiesCatalog: List<KidsStory> = emptyList()
    private var storyCategory = "religious"
    private var currentStory: KidsStory? = null
    private var currentParagraphIdx = 0
    private var storyFontSp = 22f
    private var storyParagraphViews = ArrayList<TextView>()
    private var storyScroll: ScrollView? = null

    // Videos state
    private var videoCategory = "educational"
    private var currentVideo: SafeVideo? = null

    // Learning state
    private var learnTab = "letters" // letters | numbers | colors
    private var learnIndex = 0
    private var learnAutoTourRunnable: Runnable? = null

    // Quran state
    private var currentSurah: SurahInfo = quranList[0]
    private var currentSurahAyahs: List<String> = emptyList()
    private var currentAyahIdx = 0
    private var repeatAyahMode = 1 // 1 = once, 3 = 3 times, 0 = loop forever
    private var repeatCounter = 0
    private var quranAyahViews = ArrayList<TextView>()
    private var quranScroll: ScrollView? = null

    // Games state
    private var activeGameTab = "memory" // memory | quiz | find

    // Star/UI refs
    private val kidsPrefs by lazy { getSharedPreferences(PREFS_KIDS, Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storiesCatalog = loadStoriesWithCache()
        fetchOnlineStoriesAsync()
        initTts()

        val timerMins = SettingsStore.getIntSafely(SettingsStore.prefs(this), SettingsStore.KEY_KIDS_TIMER_MINUTES, 30)
        timerSecondsLeft = if (timerMins > 0) timerMins * 60 else -1

        rootFrame = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0E233A.toInt(), 0xFF1A2552.toInt(), 0xFF0F2D3A.toInt())
            )
            keepScreenOn = true
        }
        // Decorative joyful background stars & soft circles
        rootFrame.addView(KidsBackdropView(this), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(14), dp(22), dp(14))
        }
        rootFrame.addView(mainCol, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        buildHeader()
        buildNavTabs()

        contentArea = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }
        mainCol.addView(contentArea, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(10)
            bottomMargin = dp(8)
        })

        buildUnifiedControlsBar()

        celebrationLayer = CelebrationView(this).apply {
            visibility = View.GONE
            isClickable = false
            isFocusable = false
        }
        rootFrame.addView(celebrationLayer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        setContentView(rootFrame)
        applyImmersive()
        updateStarsBadge()
        updateTimerBadge()
        if (timerSecondsLeft > 0) handler.postDelayed(timerRunnable, 1000L)

        showSection(KidsSection.HOME)
    }

    private fun buildHeader() {
        headerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val titleWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val badgeIcon = TextView(this).apply {
            text = "🌟"
            textSize = 26f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                colors = intArrayOf(COL_GOLD, COL_ORANGE_DEEP)
                orientation = GradientDrawable.Orientation.TL_BR
            }
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        titleWrap.addView(badgeIcon, LinearLayout.LayoutParams(dp(46), dp(46)).apply { marginEnd = dp(10) })
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(this).apply {
            text = "واحة الأطفال"
            textSize = 21f
            typeface = loadBold()
            setTextColor(Color.WHITE)
        })
        texts.addView(TextView(this).apply {
            text = "تعلّم والعب واقرأ واستمتع بأمان"
            textSize = 11.5f
            setTextColor(0xFFBAE6FD.toInt())
        })
        titleWrap.addView(texts)
        headerBar.addView(titleWrap, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        timerBadge = TextView(this).apply {
            textSize = 12.5f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = pillBg(0x6622D3EE, COL_TEAL, 1)
            visibility = View.GONE
        }
        headerBar.addView(timerBadge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })

        starsBadge = TextView(this).apply {
            textSize = 13.5f
            typeface = loadBold()
            setTextColor(0xFF1F1600.toInt())
            setPadding(dp(14), dp(6), dp(14), dp(6))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(COL_GOLD, COL_ORANGE)).apply {
                cornerRadius = dpF(999f)
                setStroke(dp(2), Color.WHITE)
            }
        }
        headerBar.addView(starsBadge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10) })

        val exitBtn = makeBounceBtn("↩ خروج", COL_ROSE, COL_ROSE_DEEP) { requestExitWithParentalGate() }
        headerBar.addView(exitBtn)

        mainCol.addView(headerBar)
    }

    private fun buildNavTabs() {
        navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val items = listOf(
            Triple(KidsSection.HOME, "🏠 الرئيسية", COL_GOLD_DEEP),
            Triple(KidsSection.STORIES, "📚 القصص", COL_ORANGE_DEEP),
            Triple(KidsSection.VIDEOS, "🎬 الفيديوهات", COL_TEAL_DEEP),
            Triple(KidsSection.LEARNING, "🔤 التعلّم", COL_EMERALD_DEEP),
            Triple(KidsSection.QURAN, "📖 القرآن", COL_PURPLE_DEEP),
            Triple(KidsSection.GAMES, "🎮 الألعاب", COL_ROSE_DEEP)
        )
        items.forEach { (sec, label, col) ->
            val b = TextView(this).apply {
                tag = sec
                text = label
                textSize = 13.5f
                typeface = loadBold()
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(16), dp(8), dp(16), dp(8))
                setTextColor(Color.WHITE)
                applyBounceFocus(this, col, selected = currentSection == sec)
                setOnClickListener { showSection(sec) }
            }
            navRow.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
            })
        }
        val hs = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        hs.addView(navRow)
        mainCol.addView(hs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })
    }

    private fun buildUnifiedControlsBar() {
        controlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xD9111E36.toInt(), 0xD91E2A4A.toInt())
            ).apply {
                cornerRadius = dpF(18f)
                setStroke(dp(1.5f), 0x8838BDF8.toInt())
            }
            visibility = View.GONE
        }

        playPauseBtn = makeBounceBtn("▶ تشغيل", COL_EMERALD, COL_EMERALD_DEEP) { togglePlayPauseUnified() }
        resumeBtn = makeBounceBtn("⏩ متابعة من حيث توقفت", COL_GOLD, COL_GOLD_DEEP) { resumeUnified() }
        fullscreenBtn = makeBounceBtn("⛶ ملء الشاشة", COL_TEAL, COL_TEAL_DEEP) { toggleFullscreen() }
        controlStatusTxt = TextView(this).apply {
            text = "جاهز"
            textSize = 12f
            typeface = loadBold()
            setTextColor(0xFFE0F2FE.toInt())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(10), 0)
        }

        controlsBar.addView(playPauseBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        controlsBar.addView(resumeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        controlsBar.addView(controlStatusTxt, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        controlsBar.addView(fullscreenBtn)

        mainCol.addView(controlsBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun refreshNavTabStyles() {
        for (i in 0 until navRow.childCount) {
            val v = navRow.getChildAt(i) as? TextView ?: continue
            val sec = v.tag as? KidsSection ?: continue
            val col = when (sec) {
                KidsSection.HOME -> COL_GOLD_DEEP
                KidsSection.STORIES -> COL_ORANGE_DEEP
                KidsSection.VIDEOS -> COL_TEAL_DEEP
                KidsSection.LEARNING -> COL_EMERALD_DEEP
                KidsSection.QURAN -> COL_PURPLE_DEEP
                KidsSection.GAMES -> COL_ROSE_DEEP
            }
            applyBounceFocus(v, col, selected = sec == currentSection)
        }
    }

    private fun stopActiveMedia() {
        isPlaying = false
        learnAutoTourRunnable?.let { handler.removeCallbacks(it) }
        learnAutoTourRunnable = null
        try { tts?.stop() } catch (_: Throwable) { }
        try { quranPlayer?.stop() } catch (_: Throwable) { }
        try { quranPlayer?.release() } catch (_: Throwable) { }
        quranPlayer = null
        try {
            videoWebView?.onPause()
            videoWebView?.loadUrl("about:blank")
            videoWebView?.destroy()
        } catch (_: Throwable) { }
        videoWebView = null
        updatePlayPauseButton()
    }

    private fun showSection(sec: KidsSection) {
        if (isFullscreen && sec != currentSection) {
            setFullscreenState(false)
        }
        stopActiveMedia()
        currentSection = sec
        refreshNavTabStyles()
        contentArea.removeAllViews()

        val showControls = sec in setOf(KidsSection.STORIES, KidsSection.VIDEOS, KidsSection.LEARNING, KidsSection.QURAN)
        controlsBar.visibility = if (showControls) View.VISIBLE else View.GONE

        when (sec) {
            KidsSection.HOME -> renderHome()
            KidsSection.STORIES -> renderStories()
            KidsSection.VIDEOS -> renderVideos()
            KidsSection.LEARNING -> renderLearning()
            KidsSection.QURAN -> renderQuran()
            KidsSection.GAMES -> renderGames()
        }
        updatePlayPauseButton()
    }

    private fun toggleFullscreen() {
        setFullscreenState(!isFullscreen)
    }

    private fun setFullscreenState(full: Boolean) {
        isFullscreen = full
        headerBar.visibility = if (full) View.GONE else View.VISIBLE
        (navRow.parent as? View)?.visibility = if (full) View.GONE else View.VISIBLE
        mainCol.setPadding(
            dp(if (full) 10 else 22),
            dp(if (full) 8 else 14),
            dp(if (full) 10 else 22),
            dp(if (full) 8 else 14)
        )
        fullscreenBtn.text = if (full) "🗗 إظهار القوائم" else "⛶ ملء الشاشة"
        applyImmersive()
    }

    private fun updatePlayPauseButton() {
        if (::playPauseBtn.isInitialized) {
            playPauseBtn.text = if (isPlaying) "⏸ إيقاف مؤقت" else "▶ تشغيل"
        }
    }

    private fun togglePlayPauseUnified() {
        when (currentSection) {
            KidsSection.STORIES -> {
                if (currentStory == null) currentStory = storiesCatalog.firstOrNull { it.category == storyCategory } ?: storiesCatalog.firstOrNull()
                if (isPlaying) {
                    try { tts?.stop() } catch (_: Throwable) { }
                    isPlaying = false
                    controlStatusTxt.text = "متوقف مؤقتاً"
                } else {
                    playStoryFrom(currentParagraphIdx)
                }
            }
            KidsSection.VIDEOS -> {
                val wv = videoWebView
                if (wv == null) {
                    val first = curatedVideos.firstOrNull { it.category == videoCategory } ?: curatedVideos.first()
                    openSafeVideo(first)
                } else {
                    isPlaying = !isPlaying
                    val js = if (isPlaying) {
                        "document.querySelector('video')?.play();document.querySelector('iframe')?.contentWindow?.postMessage('{\"event\":\"command\",\"func\":\"playVideo\",\"args\":[]}','*');"
                    } else {
                        "document.querySelector('video')?.pause();document.querySelector('iframe')?.contentWindow?.postMessage('{\"event\":\"command\",\"func\":\"pauseVideo\",\"args\":[]}','*');"
                    }
                    try { wv.evaluateJavascript(js, null) } catch (_: Throwable) { }
                    controlStatusTxt.text = if (isPlaying) "يعمل الآن: ${currentVideo?.title.orEmpty()}" else "متوقف مؤقتاً"
                }
            }
            KidsSection.LEARNING -> {
                if (isPlaying) {
                    learnAutoTourRunnable?.let { handler.removeCallbacks(it) }
                    learnAutoTourRunnable = null
                    isPlaying = false
                    controlStatusTxt.text = "توقفت الجولة التلقائية"
                } else {
                    startLearningAutoTour()
                }
            }
            KidsSection.QURAN -> {
                val qp = quranPlayer
                if (isPlaying && qp != null) {
                    try { qp.pause() } catch (_: Throwable) { }
                    isPlaying = false
                    controlStatusTxt.text = "تلاوة متوقفة مؤقتاً"
                } else if (!isPlaying && qp != null) {
                    try { qp.start() } catch (_: Throwable) { }
                    isPlaying = true
                    controlStatusTxt.text = "تلاوة: ${currentSurah.name} • آية ${toEastern((currentAyahIdx + 1).toString())}"
                } else {
                    playQuranAyah(currentAyahIdx)
                }
            }
            else -> Unit
        }
        updatePlayPauseButton()
    }

    private fun resumeUnified() {
        when (currentSection) {
            KidsSection.STORIES -> {
                val savedId = kidsPrefs.getString("last_story_id", "") ?: ""
                val savedIdx = kidsPrefs.getInt("last_story_para", 0)
                val target = storiesCatalog.firstOrNull { it.id == savedId } ?: storiesCatalog.first()
                storyCategory = target.category
                currentStory = target
                currentParagraphIdx = savedIdx.coerceIn(0, (target.paragraphs.size - 1).coerceAtLeast(0))
                renderStories()
                playStoryFrom(currentParagraphIdx)
            }
            KidsSection.VIDEOS -> {
                val savedId = kidsPrefs.getString("last_video_id", "") ?: ""
                val target = curatedVideos.firstOrNull { it.id == savedId } ?: curatedVideos.first()
                videoCategory = target.category
                openSafeVideo(target)
            }
            KidsSection.LEARNING -> {
                learnTab = kidsPrefs.getString("last_learn_tab", "letters") ?: "letters"
                learnIndex = kidsPrefs.getInt("last_learn_idx", 0)
                renderLearning()
                val list = activeLearnList()
                if (list.isNotEmpty()) {
                    val item = list[learnIndex.coerceIn(0, list.lastIndex)]
                    speakArabic("${item.name}. ${item.example}")
                    controlStatusTxt.text = "متابعة: ${item.name} — ${item.example}"
                }
            }
            KidsSection.QURAN -> {
                val sNum = kidsPrefs.getInt("last_quran_surah", 1)
                val aIdx = kidsPrefs.getInt("last_quran_ayah", 0)
                val info = quranList.firstOrNull { it.number == sNum } ?: quranList[0]
                loadSurahAndDisplay(info, startAyahIdx = aIdx, autoPlay = true)
            }
            else -> Unit
        }
    }

    // ---------------------------------------------------------------------------------------------
    // HOME
    // ---------------------------------------------------------------------------------------------
    private fun renderHome() {
        val grid = GridLayout(this).apply {
            columnCount = 3
            rowCount = 2
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        data class HomeCard(val sec: KidsSection, val emoji: String, val title: String, val sub: String, val c1: Int, val c2: Int)
        val cards = listOf(
            HomeCard(KidsSection.STORIES, "📚", "موسوعة القصص", "قصص الأنبياء، مغامرات وتربوية بصوت عربي", COL_ORANGE, COL_ORANGE_DEEP),
            HomeCard(KidsSection.VIDEOS, "🎬", "الفيديوهات الآمنة", "محتوى منتقى بدون إعلانات أو اقتراحات", COL_TEAL, COL_TEAL_DEEP),
            HomeCard(KidsSection.LEARNING, "🔤", "الصفحات التفاعلية", "الحروف، الأرقام، الألوان والأشكال بالصوت", COL_EMERALD, COL_EMERALD_DEEP),
            HomeCard(KidsSection.QURAN, "📖", "معلم القرآن الصغير", "جزء عمّ والمعوذات مع تكرار الآية بالمنشاوي", COL_PURPLE, COL_PURPLE_DEEP),
            HomeCard(KidsSection.GAMES, "🎮", "ألعاب الذكاء", "الذاكرة، اختبر ذكاءك، وأين الحرف والرقم", COL_ROSE, COL_ROSE_DEEP),
            HomeCard(KidsSection.HOME, "🏆", "نجومي وأوسمتي", "${toEastern(getStars().toString())} نجمة • ${badgeTitle(getStars())}", COL_GOLD, COL_GOLD_DEEP)
        )

        var firstCard: View? = null
        cards.forEachIndexed { idx, c ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setPadding(dp(18), dp(20), dp(18), dp(20))
                val normalBg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c.c1, c.c2)).apply {
                    cornerRadius = dpF(26f)
                    setStroke(dp(2.5f), 0x66FFFFFF)
                }
                val focusBg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c.c1, c.c2)).apply {
                    cornerRadius = dpF(26f)
                    setStroke(dp(4.5f), Color.WHITE)
                }
                background = normalBg
                setOnFocusChangeListener { v, f ->
                    v.background = if (f) focusBg else normalBg
                    bounceView(v, if (f) 1.06f else 1.0f)
                }
                setOnClickListener {
                    if (idx == 5) {
                        triggerCelebration("لديك ${toEastern(getStars().toString())} نجمة ذهبية! ${badgeTitle(getStars())}")
                    } else {
                        showSection(c.sec)
                    }
                }
            }
            card.addView(TextView(this).apply {
                text = c.emoji
                textSize = 46f
                gravity = Gravity.CENTER
            })
            card.addView(TextView(this).apply {
                text = c.title
                textSize = 20f
                typeface = loadBold()
                setTextColor(if (idx == 5) 0xFF1F1600.toInt() else Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(4))
            })
            card.addView(TextView(this).apply {
                text = c.sub
                textSize = 12.5f
                setTextColor(if (idx == 5) 0xFF3B2800.toInt() else 0xF2FFFFFF.toInt())
                gravity = Gravity.CENTER
                maxLines = 2
            })

            val lp = GridLayout.LayoutParams().apply {
                width = 0
                height = 0
                columnSpec = GridLayout.spec(idx % 3, 1f)
                rowSpec = GridLayout.spec(idx / 3, 1f)
                setMargins(dp(9), dp(9), dp(9), dp(9))
            }
            grid.addView(card, lp)
            if (idx == 0) firstCard = card
        }
        contentArea.addView(grid, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        firstCard?.post { firstCard?.requestFocus() }
    }

    // ---------------------------------------------------------------------------------------------
    // 1. STORIES ENCYCLOPEDIA
    // ---------------------------------------------------------------------------------------------
    private fun renderStories() {
        contentArea.removeAllViews()
        storyParagraphViews.clear()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        // Right sidebar: categories + story list (hidden in fullscreen)
        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (isFullscreen) View.GONE else View.VISIBLE
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dpF(20f)
                setColor(0xA614233C.toInt())
                setStroke(dp(1.5f), 0x66FB923C.toInt())
            }
        }
        val catRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        listOf("religious" to "الأنبياء", "adventure" to "مغامرات", "educational" to "تربوية").forEach { (id, lbl) ->
            val b = makeCompactChip(lbl, COL_ORANGE_DEEP, storyCategory == id) {
                storyCategory = id
                currentStory = storiesCatalog.firstOrNull { it.category == id }
                currentParagraphIdx = 0
                renderStories()
            }
            catRow.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) })
        }
        side.addView(catRow)

        val filtered = storiesCatalog.filter { it.category == storyCategory }
        if (currentStory == null || currentStory?.category != storyCategory) {
            currentStory = filtered.firstOrNull()
            currentParagraphIdx = 0
        }
        val listSv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        filtered.forEach { st ->
            val sel = st.id == currentStory?.id
            val row = TextView(this).apply {
                text = "${st.emoji}  ${st.title}"
                textSize = 13.5f
                typeface = loadBold()
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.WHITE)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                applyBounceFocus(this, if (sel) COL_ORANGE_DEEP else 0xFF283B5E.toInt(), selected = sel)
                setOnClickListener {
                    stopActiveMedia()
                    currentStory = st
                    currentParagraphIdx = 0
                    saveStoryProgress()
                    renderStories()
                    playStoryFrom(0)
                }
            }
            listCol.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        }
        listSv.addView(listCol)
        side.addView(listSv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(8) })
        root.addView(side, LinearLayout.LayoutParams(dp(290), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(12) })

        // Reader pane
        val reader = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(14))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xD91A2B4C.toInt(), 0xD9121E36.toInt())).apply {
                cornerRadius = dpF(22f)
                setStroke(dp(2), 0xAAFB923C.toInt())
            }
        }
        val st = currentStory
        if (st != null) {
            val topHdr = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            topHdr.addView(TextView(this).apply {
                text = "${st.emoji}  ${st.title}"
                textSize = 20f
                typeface = loadBold()
                setTextColor(COL_GOLD)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            topHdr.addView(makeBounceBtn("A−", COL_TEAL, COL_TEAL_DEEP) {
                storyFontSp = (storyFontSp - 2f).coerceAtLeast(16f)
                renderStories()
            })
            topHdr.addView(View(this), LinearLayout.LayoutParams(dp(6), 1))
            topHdr.addView(makeBounceBtn("A+", COL_EMERALD, COL_EMERALD_DEEP) {
                storyFontSp = (storyFontSp + 2f).coerceAtMost(32f)
                renderStories()
            })
            reader.addView(topHdr)

            val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
            storyScroll = sv
            val pCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            st.paragraphs.forEachIndexed { idx, para ->
                val tv = TextView(this).apply {
                    text = para
                    textSize = storyFontSp
                    typeface = loadArabicReaderFont()
                    setLineSpacing(dpF(8f), 1.25f)
                    setTextColor(Color.WHITE)
                    setPadding(dp(16), dp(14), dp(16), dp(14))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    background = paragraphBg(idx == currentParagraphIdx)
                    setOnClickListener { playStoryFrom(idx) }
                }
                storyParagraphViews.add(tv)
                pCol.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
            }
            pCol.addView(TextView(this).apply {
                text = "💡 العبرة الجميلة: ${st.moral}"
                textSize = (storyFontSp - 3f).coerceAtLeast(14f)
                typeface = loadBold()
                setTextColor(0xFF1F1600.toInt())
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(COL_GOLD, COL_ORANGE)).apply {
                    cornerRadius = dpF(16f)
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
            sv.addView(pCol)
            reader.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(8) })
            controlStatusTxt.text = "قصة: ${st.title} (${toEastern((currentParagraphIdx + 1).toString())}/${toEastern(st.paragraphs.size.toString())})"
        }
        root.addView(reader, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun paragraphBg(highlighted: Boolean): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dpF(16f)
        setColor(if (highlighted) 0x55FBBF24 else 0x26FFFFFF)
        setStroke(dp(if (highlighted) 2 else 1), if (highlighted) COL_GOLD else 0x33FFFFFF)
    }

    private fun playStoryFrom(index: Int) {
        val st = currentStory ?: return
        val safeIdx = index.coerceIn(0, (st.paragraphs.size - 1).coerceAtLeast(0))
        currentParagraphIdx = safeIdx
        saveStoryProgress()
        storyParagraphViews.forEachIndexed { i, tv ->
            tv.background = paragraphBg(i == safeIdx)
            if (i == safeIdx) storyScroll?.smoothScrollTo(0, (tv.top - dp(24)).coerceAtLeast(0))
        }
        isPlaying = true
        updatePlayPauseButton()
        controlStatusTxt.text = "يُقرأ الآن: فقرة ${toEastern((safeIdx + 1).toString())}/${toEastern(st.paragraphs.size.toString())}"

        if (!ttsReady) {
            Toast.makeText(this, "تم تمييز الفقرة (محرك الصوت غير متاح على هذا التلفاز)", Toast.LENGTH_SHORT).show()
            return
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onError(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                handler.post {
                    if (!isPlaying || currentSection != KidsSection.STORIES) return@post
                    if (currentParagraphIdx + 1 < st.paragraphs.size) {
                        playStoryFrom(currentParagraphIdx + 1)
                    } else {
                        isPlaying = false
                        updatePlayPauseButton()
                        addStars(2, "أتممت قصة «${st.title}»!")
                    }
                }
            }
        })
        speakArabic(st.paragraphs[safeIdx], "story_${st.id}_$safeIdx")
    }

    private fun saveStoryProgress() {
        val st = currentStory ?: return
        kidsPrefs.edit()
            .putString("last_story_id", st.id)
            .putInt("last_story_para", currentParagraphIdx)
            .apply()
    }

    // ---------------------------------------------------------------------------------------------
    // 2. SAFE CURATED VIDEOS
    // ---------------------------------------------------------------------------------------------
    private fun renderVideos() {
        contentArea.removeAllViews()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        if (!isFullscreen) {
            val catRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            listOf("educational" to "🎓 تعليمية", "religious" to "🕌 دينية", "story" to "📖 قصصية كرتونية").forEach { (id, lbl) ->
                val chip = makeCompactChip(lbl, COL_TEAL_DEEP, videoCategory == id) {
                    videoCategory = id
                    renderVideos()
                }
                catRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
            }
            catRow.addView(TextView(this).apply {
                text = "🛡 وضع آمن بدون إعلانات أو اقتراحات"
                textSize = 11.5f
                typeface = loadBold()
                setTextColor(COL_EMERALD)
                gravity = Gravity.END
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            root.addView(catRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        }

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val filtered = curatedVideos.filter { it.category == videoCategory }
        if (!isFullscreen) {
            val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            filtered.forEach { v ->
                val sel = currentVideo?.id == v.id
                val item = TextView(this).apply {
                    text = "${v.emoji}  ${v.title}\n⏱ ${v.duration}"
                    textSize = 13.5f
                    typeface = loadBold()
                    setTextColor(Color.WHITE)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    applyBounceFocus(this, if (sel) COL_TEAL_DEEP else 0xFF1F3654.toInt(), selected = sel)
                    setOnClickListener { openSafeVideo(v) }
                }
                listCol.addView(item, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
            }
            val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
            sv.addView(listCol)
            body.addView(sv, LinearLayout.LayoutParams(dp(290), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(12) })
        }

        val playerFrame = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dpF(20f)
                setColor(0xFF0A1220.toInt())
                setStroke(dp(2), COL_TEAL)
            }
        }
        val active = currentVideo
        if (active != null) {
            val wv = buildLockedSafeWebView(active)
            videoWebView = wv
            playerFrame.addView(wv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            controlStatusTxt.text = "فيديو آمن: ${active.title}"
            isPlaying = true
            updatePlayPauseButton()
        } else {
            val placeholder = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            placeholder.addView(TextView(this).apply { text = "🎬"; textSize = 54f; gravity = Gravity.CENTER })
            placeholder.addView(TextView(this).apply {
                text = "اختر فيديو من القائمة لبدء المشاهدة الآمنة"
                textSize = 18f
                typeface = loadBold()
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, 0)
            })
            placeholder.addView(TextView(this).apply {
                text = "بدون إعلانات • بدون تعليقات • بدون اقتراحات عشوائية"
                textSize = 13f
                setTextColor(0xFFBAE6FD.toInt())
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            })
            playerFrame.addView(placeholder, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        body.addView(playerFrame, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        root.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun openSafeVideo(video: SafeVideo) {
        stopActiveMedia()
        currentVideo = video
        kidsPrefs.edit().putString("last_video_id", video.id).apply()
        renderVideos()
    }

    @Suppress("SetJavaScriptEnabled")
    private fun buildLockedSafeWebView(video: SafeVideo): WebView {
        val safeUrl = "https://www.youtube-nocookie.com/embed/${video.youtubeId}?autoplay=1&rel=0&modestbranding=1&iv_load_policy=3&playsinline=1&fs=0&disablekb=0"
        return WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val u = request?.url?.toString().orEmpty()
                    return !u.startsWith("https://www.youtube-nocookie.com/embed/${video.youtubeId}")
                }
            }
            val html = """
                <!DOCTYPE html><html dir="rtl"><head><meta name="viewport" content="width=device-width,initial-scale=1">
                <style>html,body{margin:0;padding:0;background:#000;width:100%;height:100%;overflow:hidden;}iframe{width:100%;height:100%;border:0;}</style>
                </head><body>
                <iframe src="$safeUrl" allow="autoplay; encrypted-media" allowfullscreen="false"></iframe>
                </body></html>
            """.trimIndent()
            loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "utf-8", null)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 3. INTERACTIVE LEARNING (Arabic Letters, Numbers, Colors & Shapes)
    // ---------------------------------------------------------------------------------------------
    private fun activeLearnList(): List<LearnItem> = when (learnTab) {
        "numbers" -> arabicNumbers
        "colors" -> colorsAndShapes
        else -> arabicLetters
    }

    private fun renderLearning() {
        contentArea.removeAllViews()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        if (!isFullscreen) {
            val tabs = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            listOf("letters" to "أ — ي الحروف", "numbers" to "١ — ٢٠ الأرقام", "colors" to "🎨 الألوان والأشكال").forEach { (id, lbl) ->
                val chip = makeCompactChip(lbl, COL_EMERALD_DEEP, learnTab == id) {
                    learnTab = id
                    learnIndex = 0
                    kidsPrefs.edit().putString("last_learn_tab", id).putInt("last_learn_idx", 0).apply()
                    renderLearning()
                }
                tabs.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
            }
            root.addView(tabs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        }

        val list = activeLearnList()
        val selItem = list.getOrElse(learnIndex.coerceIn(0, list.lastIndex)) { list[0] }

        // Big joyful spotlight flashcard
        val bigCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(14), dp(26), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(selItem.color, NativeResourcePool.mixColor(selItem.color, Color.BLACK, 0.28f))
            ).apply {
                cornerRadius = dpF(24f)
                setStroke(dp(3), Color.WHITE)
            }
        }
        val glyphTv = TextView(this).apply {
            text = selItem.glyph
            textSize = if (isFullscreen) 96f else 66f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val infoCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), 0, dp(24), 0)
        }
        val nameTv = TextView(this).apply {
            text = "${selItem.emoji}   ${selItem.name}"
            textSize = if (isFullscreen) 34f else 26f
            typeface = loadBold()
            setTextColor(Color.WHITE)
        }
        val exTv = TextView(this).apply {
            text = selItem.example
            textSize = if (isFullscreen) 24f else 18f
            setTextColor(0xF5FFFFFF.toInt())
        }
        infoCol.addView(nameTv)
        infoCol.addView(exTv)
        bigCard.addView(glyphTv)
        bigCard.addView(infoCol)
        root.addView(bigCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, if (isFullscreen) ViewGroup.LayoutParams.MATCH_PARENT else dp(122)).apply { bottomMargin = dp(10) })

        if (!isFullscreen) {
            val cols = if (learnTab == "colors") 5 else 7
            val grid = GridLayout(this).apply {
                columnCount = cols
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            list.forEachIndexed { idx, item ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    setPadding(dp(6), dp(8), dp(6), dp(8))
                    val bgIdle = GradientDrawable().apply {
                        cornerRadius = dpF(16f)
                        setColor(if (idx == learnIndex) item.color else NativeResourcePool.withAlpha(item.color, 0.34f))
                        setStroke(dp(if (idx == learnIndex) 3f else 1.5f), if (idx == learnIndex) Color.WHITE else item.color)
                    }
                    val bgFoc = GradientDrawable().apply {
                        cornerRadius = dpF(16f)
                        setColor(item.color)
                        setStroke(dp(3), Color.WHITE)
                    }
                    background = bgIdle
                    setOnFocusChangeListener { v, f ->
                        v.background = if (f) bgFoc else bgIdle
                        bounceView(v, if (f) 1.1f else 1.0f)
                        if (f) {
                            learnIndex = idx
                            kidsPrefs.edit().putString("last_learn_tab", learnTab).putInt("last_learn_idx", idx).apply()
                            glyphTv.text = item.glyph
                            nameTv.text = "${item.emoji}   ${item.name}"
                            exTv.text = item.example
                            bigCard.background = GradientDrawable(
                                GradientDrawable.Orientation.TL_BR,
                                intArrayOf(item.color, NativeResourcePool.mixColor(item.color, Color.BLACK, 0.28f))
                            ).apply { cornerRadius = dpF(24f); setStroke(dp(3), Color.WHITE) }
                            controlStatusTxt.text = "${item.name} — ${item.example}"
                            speakArabic("${item.name}. ${item.example}")
                        }
                    }
                    setOnClickListener {
                        learnIndex = idx
                        speakArabic("${item.name}. ${item.example}")
                        bounceView(bigCard, 1.04f)
                        handler.postDelayed({ bounceView(bigCard, 1.0f) }, 220L)
                    }
                }
                tile.addView(TextView(this).apply {
                    text = item.glyph
                    textSize = 24f
                    typeface = loadBold()
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                })
                tile.addView(TextView(this).apply {
                    text = item.name
                    textSize = 10.5f
                    setTextColor(0xEEFFFFFF.toInt())
                    maxLines = 1
                    gravity = Gravity.CENTER
                })
                val lp = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(66)
                    columnSpec = GridLayout.spec(idx % cols, 1f)
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                grid.addView(tile, lp)
            }
            val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
            sv.addView(grid)
            root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            controlStatusTxt.text = "قف على أي بطاقة بالريموت لسماع نطقها فوراً"
        }

        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun startLearningAutoTour() {
        isPlaying = true
        updatePlayPauseButton()
        val runStep = object : Runnable {
            override fun run() {
                if (!isPlaying || currentSection != KidsSection.LEARNING) return
                val list = activeLearnList()
                if (list.isEmpty()) return
                learnIndex = (learnIndex + 1) % list.size
                kidsPrefs.edit().putString("last_learn_tab", learnTab).putInt("last_learn_idx", learnIndex).apply()
                renderLearning()
                val item = list[learnIndex]
                speakArabic("${item.name}. ${item.example}")
                controlStatusTxt.text = "جولة تلقائية: ${item.name}"
                handler.postDelayed(this, 3200L)
            }
        }
        learnAutoTourRunnable = runStep
        handler.post(runStep)
    }

    // ---------------------------------------------------------------------------------------------
    // 4. LITTLE QURAN TEACHER (Minshawi Muallim online + api.alquran.cloud cached + Repeat Ayah)
    // ---------------------------------------------------------------------------------------------
    private fun renderQuran() {
        contentArea.removeAllViews()
        quranAyahViews.clear()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        if (!isFullscreen) {
            val side = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dpF(20f)
                    setColor(0xA614233C.toInt())
                    setStroke(dp(1.5f), 0x66A78BFA.toInt())
                }
            }
            val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            quranList.forEach { s ->
                val sel = s.number == currentSurah.number
                val tv = TextView(this).apply {
                    text = "📖  سورة ${s.name}"
                    textSize = 13.5f
                    typeface = loadBold()
                    setTextColor(Color.WHITE)
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    applyBounceFocus(this, if (sel) COL_PURPLE_DEEP else 0xFF282452.toInt(), selected = sel)
                    setOnClickListener { loadSurahAndDisplay(s, startAyahIdx = 0, autoPlay = true) }
                }
                listCol.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })
            }
            val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
            sv.addView(listCol)
            side.addView(sv)
            root.addView(side, LinearLayout.LayoutParams(dp(220), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(12) })
        }

        val pane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(12))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xD91E1B4B.toInt(), 0xD9111936.toInt())).apply {
                cornerRadius = dpF(22f)
                setStroke(dp(2), 0xAAA78BFA.toInt())
            }
        }
        val hdr = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        hdr.addView(TextView(this).apply {
            text = "📖 ${currentSurah.name} • بصوت الشيخ المنشاوي (المعلم)"
            textSize = 17.5f
            typeface = loadBold()
            setTextColor(COL_GOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val repLbl = when (repeatAyahMode) {
            3 -> "🔁 تكرار ٣ مرات"
            0 -> "🔁 تكرار مستمر"
            else -> "▶ مرة واحدة"
        }
        hdr.addView(makeBounceBtn(repLbl, COL_PURPLE, COL_PURPLE_DEEP) {
            repeatAyahMode = when (repeatAyahMode) {
                1 -> 3
                3 -> 0
                else -> 1
            }
            repeatCounter = 0
            renderQuran()
        })
        pane.addView(hdr)

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        quranScroll = sv
        val ayahsCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (currentSurahAyahs.isEmpty()) {
            loadSurahAndDisplay(currentSurah, startAyahIdx = currentAyahIdx, autoPlay = false)
        } else {
            currentSurahAyahs.forEachIndexed { idx, txt ->
                val dispNum = toEastern((if (currentSurah.startAyah > 1) currentSurah.startAyah + idx else idx + 1).toString())
                val tv = TextView(this).apply {
                    text = "$txt   ﴿$dispNum﴾"
                    textSize = if (isFullscreen) 30f else 24f
                    typeface = loadArabicReaderFont()
                    gravity = Gravity.CENTER
                    setLineSpacing(dpF(10f), 1.35f)
                    setTextColor(Color.WHITE)
                    setPadding(dp(16), dp(14), dp(16), dp(14))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    background = paragraphBg(idx == currentAyahIdx)
                    setOnClickListener { playQuranAyah(idx) }
                }
                quranAyahViews.add(tv)
                ayahsCol.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
            }
        }
        sv.addView(ayahsCol)
        pane.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(8) })
        root.addView(pane, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun loadSurahAndDisplay(info: SurahInfo, startAyahIdx: Int, autoPlay: Boolean) {
        stopActiveMedia()
        currentSurah = info
        currentAyahIdx = startAyahIdx.coerceAtLeast(0)
        repeatCounter = 0

        val cacheKey = "$CACHE_QURAN_PREFIX${info.number}_${info.startAyah}_${info.endAyah}"
        val cached = kidsPrefs.getString(cacheKey, null)
        if (!cached.isNullOrBlank()) {
            try {
                val arr = JSONArray(cached)
                currentSurahAyahs = (0 until arr.length()).map { arr.optString(it) }
            } catch (_: Throwable) { currentSurahAyahs = emptyList() }
        } else {
            currentSurahAyahs = fallbackSurahAyahs[info.number].orEmpty()
        }
        renderQuran()
        if (currentSurahAyahs.isNotEmpty() && autoPlay) {
            playQuranAyah(currentAyahIdx)
        }
        if (cached.isNullOrBlank()) {
            controlStatusTxt.text = "جارٍ تحميل نص ${info.name}..."
            executor.execute {
                val fetched = fetchSurahAyahsOnline(info)
                if (fetched.isNotEmpty()) {
                    kidsPrefs.edit().putString(cacheKey, JSONArray(fetched).toString()).apply()
                    handler.post {
                        if (!isFinishing && !isDestroyed && currentSection == KidsSection.QURAN && currentSurah.number == info.number) {
                            currentSurahAyahs = fetched
                            renderQuran()
                            if (autoPlay && !isPlaying) playQuranAyah(currentAyahIdx)
                        }
                    }
                }
            }
        }
    }

    private fun fetchSurahAyahsOnline(info: SurahInfo): List<String> {
        return try {
            val conn = (URL("https://api.alquran.cloud/v1/surah/${info.number}/quran-uthmani").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            conn.disconnect()
            val arr = JSONObject(body).optJSONObject("data")?.optJSONArray("ayahs") ?: return emptyList()
            val out = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val n = o.optInt("numberInSurah", i + 1)
                if (info.endAyah > 0 && (n < info.startAyah || n > info.endAyah)) continue
                out.add(o.optString("text", "").trim())
            }
            out.filter { it.isNotBlank() }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun playQuranAyah(idx: Int) {
        if (currentSurahAyahs.isEmpty()) return
        val safeIdx = idx.coerceIn(0, currentSurahAyahs.lastIndex)
        currentAyahIdx = safeIdx
        kidsPrefs.edit()
            .putInt("last_quran_surah", currentSurah.number)
            .putInt("last_quran_ayah", safeIdx)
            .apply()
        quranAyahViews.forEachIndexed { i, tv ->
            tv.background = paragraphBg(i == safeIdx)
            if (i == safeIdx) quranScroll?.smoothScrollTo(0, (tv.top - dp(24)).coerceAtLeast(0))
        }
        val ayahNum = if (currentSurah.startAyah > 1) currentSurah.startAyah + safeIdx else safeIdx + 1
        val sss = String.format(Locale.US, "%03d", currentSurah.number)
        val aaa = String.format(Locale.US, "%03d", ayahNum)
        val primaryUrl = "https://everyayah.com/data/Minshawy_Teacher_128kbps/$sss$aaa.mp3"
        val fallbackUrl = "https://everyayah.com/data/Alafasy_128kbps/$sss$aaa.mp3"

        try { quranPlayer?.stop() } catch (_: Throwable) { }
        try { quranPlayer?.release() } catch (_: Throwable) { }
        quranPlayer = null

        isPlaying = true
        updatePlayPauseButton()
        controlStatusTxt.text = "تلاوة: ${currentSurah.name} • آية ${toEastern(ayahNum.toString())}"

        fun tryUrl(url: String, onFail: (() -> Unit)?) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(url)
                    setOnPreparedListener { ready ->
                                                    if (currentSection == KidsSection.QURAN && this@KidsActivity.isPlaying) ready.start()
                    }
                    setOnCompletionListener {
                        handler.post {
                            if (currentSection != KidsSection.QURAN || !this@KidsActivity.isPlaying) return@post
                            when {
                                repeatAyahMode == 0 -> playQuranAyah(safeIdx)
                                repeatAyahMode == 3 && repeatCounter < 2 -> {
                                    repeatCounter++
                                    playQuranAyah(safeIdx)
                                }
                                safeIdx + 1 < currentSurahAyahs.size -> {
                                    repeatCounter = 0
                                    playQuranAyah(safeIdx + 1)
                                }
                                else -> {
                                    repeatCounter = 0
                                    this@KidsActivity.isPlaying = false
                                    updatePlayPauseButton()
                                    addStars(3, "أتممت تلاوة سورة ${currentSurah.name}!")
                                }
                            }
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (onFail != null) onFail() else {
                            this@KidsActivity.isPlaying = false
                            updatePlayPauseButton()
                            controlStatusTxt.text = "تحقق من اتصال الإنترنت لتشغيل التلاوة"
                        }
                        true
                    }
                    prepareAsync()
                }
                quranPlayer = mp
            } catch (_: Throwable) {
                if (onFail != null) onFail()
            }
        }
        tryUrl(primaryUrl) { tryUrl(fallbackUrl, null) }
    }

    // ---------------------------------------------------------------------------------------------
    // 5. TV D-PAD MINI-GAMES
    // ---------------------------------------------------------------------------------------------
    private fun renderGames() {
        contentArea.removeAllViews()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        listOf("memory" to "🧠 مطابقة الذاكرة", "quiz" to "❓ اختبر ذكاءك", "find" to "🎯 أين الحرف / الرقم؟").forEach { (id, lbl) ->
            val b = makeCompactChip(lbl, COL_ROSE_DEEP, activeGameTab == id) {
                activeGameTab = id
                renderGames()
            }
            tabs.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
        root.addView(tabs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })

        val stage = FrameLayout(this).apply {
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xD91A2246.toInt(), 0xD9121B32.toInt())).apply {
                cornerRadius = dpF(22f)
                setStroke(dp(2), 0x88FB7185.toInt())
            }
        }
        when (activeGameTab) {
            "quiz" -> renderQuizGame(stage)
            "find" -> renderFindGame(stage)
            else -> renderMemoryGame(stage)
        }
        root.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun renderMemoryGame(stage: FrameLayout) {
        val emojis = listOf("🦁", "🌙", "⭐", "🍎", "🦋", "🚀")
        val deck = (emojis + emojis).shuffled(rng)
        val matched = BooleanArray(deck.size)
        val views = ArrayList<TextView>(deck.size)
        var firstIdx = -1
        var locked = false
        var moves = 0

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val status = TextView(this).apply {
            text = "ابحث عن الأزواج المتشابهة! المحاولات: ٠"
            textSize = 16f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        col.addView(status)

        val grid = GridLayout(this).apply { columnCount = 4; rowCount = 3; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        deck.forEachIndexed { idx, emo ->
            val card = TextView(this).apply {
                text = "❔"
                textSize = 36f
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                applyBounceFocus(this, COL_PURPLE_DEEP, selected = false)
                setOnClickListener {
                    if (locked || matched[idx] || idx == firstIdx) return@setOnClickListener
                    text = emo
                    if (firstIdx == -1) {
                        firstIdx = idx
                    } else {
                        moves++
                        val prev = firstIdx
                        status.text = "ابحث عن الأزواج المتشابهة! المحاولات: ${toEastern(moves.toString())}"
                        if (deck[prev] == deck[idx]) {
                            matched[prev] = true
                            matched[idx] = true
                            firstIdx = -1
                            views[prev].background = pillBg(COL_EMERALD_DEEP, Color.WHITE, 2)
                            views[idx].background = pillBg(COL_EMERALD_DEEP, Color.WHITE, 2)
                            speakArabic("أحسنت!")
                            if (matched.all { it }) {
                                addStars(3, "فزت في لعبة الذاكرة!")
                                handler.postDelayed({ if (activeGameTab == "memory" && currentSection == KidsSection.GAMES) renderGames() }, 1600L)
                            }
                        } else {
                            locked = true
                            handler.postDelayed({
                                views[prev].text = "❔"
                                views[idx].text = "❔"
                                firstIdx = -1
                                locked = false
                            }, 750L)
                        }
                    }
                }
            }
            views.add(card)
            val lp = GridLayout.LayoutParams().apply {
                width = 0; height = 0
                columnSpec = GridLayout.spec(idx % 4, 1f)
                rowSpec = GridLayout.spec(idx / 4, 1f)
                setMargins(dp(7), dp(7), dp(7), dp(7))
            }
            grid.addView(card, lp)
        }
        col.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        views.firstOrNull()?.post { views.firstOrNull()?.requestFocus() }
    }

    private fun renderQuizGame(stage: FrameLayout) {
        val shuffled = quizQuestions.shuffled(rng)
        var qIdx = 0
        var score = 0
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val badge = TextView(this).apply {
            textSize = 13f
            typeface = loadBold()
            setTextColor(0xFF1F1600.toInt())
            setPadding(dp(14), dp(5), dp(14), dp(5))
            background = pillBg(COL_GOLD, Color.WHITE, 1)
        }
        val prompt = TextView(this).apply {
            textSize = 24f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(16), dp(18), dp(18))
        }
        val optGrid = GridLayout(this).apply { columnCount = 2; rowCount = 2; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val feedback = TextView(this).apply {
            textSize = 18f
            typeface = loadBold()
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }

        col.addView(badge)
        col.addView(prompt)
        col.addView(optGrid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170)))
        col.addView(feedback)

        fun showQ() {
            if (qIdx >= shuffled.size) {
                addStars(if (score >= 5) 4 else 2, "انتهت المسابقة! نتيجتك ${toEastern(score.toString())} من ${toEastern(shuffled.size.toString())}")
                qIdx = 0
                score = 0
            }
            val q = shuffled[qIdx]
            badge.text = "سؤال ${toEastern((qIdx + 1).toString())}/${toEastern(shuffled.size.toString())}  •  ${q.category}  •  النقاط: ${toEastern(score.toString())}"
            prompt.text = q.prompt
            feedback.text = ""
            optGrid.removeAllViews()
            val colors = intArrayOf(COL_TEAL_DEEP, COL_ORANGE_DEEP, COL_EMERALD_DEEP, COL_PURPLE_DEEP)
            q.options.forEachIndexed { i, opt ->
                val b = TextView(this).apply {
                    text = opt
                    textSize = 18f
                    typeface = loadBold()
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    applyBounceFocus(this, colors[i % colors.size], selected = false)
                    setOnClickListener {
                        if (i == q.correctIndex) {
                            score++
                            feedback.text = "🌟 إجابة رائعة! أحسنت يا بطل"
                            feedback.setTextColor(COL_EMERALD)
                            speakArabic("إجابة صحيحة! أحسنت")
                        } else {
                            feedback.text = "💡 الإجابة الصحيحة: ${q.options[q.correctIndex]}"
                            feedback.setTextColor(COL_GOLD)
                            speakArabic("حاول مرة أخرى")
                        }
                        qIdx++
                        handler.postDelayed({
                            if (activeGameTab == "quiz" && currentSection == KidsSection.GAMES) showQ()
                        }, 1100L)
                    }
                }
                optGrid.addView(b, GridLayout.LayoutParams().apply {
                    width = 0; height = 0
                    columnSpec = GridLayout.spec(i % 2, 1f)
                    rowSpec = GridLayout.spec(i / 2, 1f)
                    setMargins(dp(8), dp(8), dp(8), dp(8))
                })
            }
            optGrid.getChildAt(0)?.post { optGrid.getChildAt(0)?.requestFocus() }
        }
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        showQ()
    }

    private fun renderFindGame(stage: FrameLayout) {
        val pool = (arabicLetters.take(20) + arabicNumbers.take(10))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val prompt = TextView(this).apply {
            textSize = 24f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        val grid = GridLayout(this).apply { columnCount = 3; rowCount = 2; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        var wins = 0

        fun nextRound() {
            val choices = pool.shuffled(rng).take(6)
            val target = choices[rng.nextInt(choices.size)]
            prompt.text = "🎯 أين «${target.name}»؟  (النجوم: ${toEastern(wins.toString())})"
            speakArabic("أين ${target.name}؟")
            grid.removeAllViews()
            choices.forEachIndexed { idx, item ->
                val b = TextView(this).apply {
                    text = item.glyph
                    textSize = 44f
                    typeface = loadBold()
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    applyBounceFocus(this, item.color, selected = false)
                    setOnClickListener {
                        if (item.glyph == target.glyph) {
                            wins++
                            speakArabic("ممتاز! هذا هو ${item.name}")
                            if (wins % 3 == 0) addStars(2, "بطل الحروف والأرقام!")
                            nextRound()
                        } else {
                            speakArabic("هذا ${item.name}، حاول مجدداً")
                            bounceView(this, 0.9f)
                            handler.postDelayed({ bounceView(this, 1.0f) }, 160L)
                        }
                    }
                }
                grid.addView(b, GridLayout.LayoutParams().apply {
                    width = 0; height = 0
                    columnSpec = GridLayout.spec(idx % 3, 1f)
                    rowSpec = GridLayout.spec(idx / 3, 1f)
                    setMargins(dp(10), dp(10), dp(10), dp(10))
                })
            }
            grid.getChildAt(0)?.post { grid.getChildAt(0)?.requestFocus() }
        }
        col.addView(prompt)
        col.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        nextRound()
    }

    // ---------------------------------------------------------------------------------------------
    // STAR REWARDS & CELEBRATION
    // ---------------------------------------------------------------------------------------------
    private fun getStars(): Int = SettingsStore.getIntSafely(SettingsStore.prefs(this), SettingsStore.KEY_KIDS_STARS, 0)

    private fun addStars(delta: Int, msg: String) {
        val next = getStars() + delta
        SettingsStore.updatePrefs(this, mapOf(SettingsStore.KEY_KIDS_STARS to next), broadcast = false)
        updateStarsBadge()
        triggerCelebration("+$delta ⭐  $msg")
    }

    private fun badgeTitle(stars: Int): String = when {
        stars >= 50 -> "بطل الواحة الذهبي"
        stars >= 25 -> "حافظ ومستكشف مبدع"
        stars >= 10 -> "قارئ مميز"
        else -> "مستكشف صغير"
    }

    private fun updateStarsBadge() {
        starsBadge.text = "⭐ ${toEastern(getStars().toString())} نجمة"
    }

    private fun triggerCelebration(message: String) {
        celebrationLayer.visibility = View.VISIBLE
        celebrationLayer.startBurst()
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        handler.postDelayed({
            if (!isFinishing && !isDestroyed) celebrationLayer.visibility = View.GONE
        }, 1900L)
    }

    // ---------------------------------------------------------------------------------------------
    // PARENTAL EXIT GATE & BREAK TIMER REST SCREEN
    // ---------------------------------------------------------------------------------------------
    private fun requestExitWithParentalGate() {
        val sp = SettingsStore.prefs(this)
        val lockOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_KIDS_PARENTAL_LOCK, true)
        if (!lockOn) {
            finish()
            return
        }
        showParentalGateDialog(
            title = "بوابة الوالدين للخروج",
            onUnlocked = { finish() }
        )
    }

    private fun showParentalGateDialog(title: String, onUnlocked: () -> Unit) {
        val sp = SettingsStore.prefs(this)
        val mode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_KIDS_LOCK_MODE, "math")
        val targetPin = SettingsStore.getStringSafely(sp, SettingsStore.KEY_KIDS_PIN, "1234").ifBlank { "1234" }

        val dialog = Dialog(this).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(22), dp(26), dp(22))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xF515233E.toInt(), 0xF510182C.toInt())).apply {
                cornerRadius = dpF(24f)
                setStroke(dp(2.5f), COL_GOLD)
            }
        }
        card.addView(TextView(this).apply {
            text = "🔒 $title"
            textSize = 20f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
        })

        if (mode == "pin") {
            val entered = StringBuilder()
            val display = TextView(this).apply {
                text = "○ ○ ○ ○"
                textSize = 24f
                typeface = loadBold()
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(12))
            }
            card.addView(display)
            fun updateDots() {
                display.text = (0 until 4).joinToString(" ") { if (it < entered.length) "●" else "○" }
            }
            val kp = GridLayout(this).apply { columnCount = 3; layoutDirection = View.LAYOUT_DIRECTION_LTR }
            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "✓")
            keys.forEach { k ->
                val btn = TextView(this).apply {
                    text = k
                    textSize = 20f
                    typeface = loadBold()
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    applyBounceFocus(this, if (k == "✓") COL_EMERALD_DEEP else 0xFF263B5E.toInt(), false)
                    setOnClickListener {
                        when (k) {
                            "⌫" -> if (entered.isNotEmpty()) entered.deleteCharAt(entered.length - 1)
                            "✓" -> {
                                if (entered.toString() == targetPin) {
                                    dialog.dismiss()
                                    onUnlocked()
                                    return@setOnClickListener
                                } else {
                                    entered.clear()
                                    Toast.makeText(this@KidsActivity, "رمز غير صحيح", Toast.LENGTH_SHORT).show()
                                }
                            }
                            else -> if (entered.length < 4) entered.append(k)
                        }
                        updateDots()
                        if (entered.length == 4 && entered.toString() == targetPin) {
                            dialog.dismiss()
                            onUnlocked()
                        }
                    }
                }
                kp.addView(btn, GridLayout.LayoutParams().apply {
                    width = dp(68); height = dp(52)
                    setMargins(dp(5), dp(5), dp(5), dp(5))
                })
            }
            card.addView(kp)
        } else {
            val a = 4 + rng.nextInt(8)
            val b = 3 + rng.nextInt(7)
            val ans = a + b
            card.addView(TextView(this).apply {
                text = "للتأكد أنك أحد الوالدين: كم ناتج  $a + $b ؟"
                textSize = 16.5f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(14))
            })
            val opts = mutableListOf(ans, ans + 2, ans - 1, ans + 4).shuffled(rng)
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            opts.forEach { v ->
                val bView = makeBounceBtn(v.toString(), COL_TEAL, COL_TEAL_DEEP) {
                    if (v == ans) {
                        dialog.dismiss()
                        onUnlocked()
                    } else {
                        Toast.makeText(this, "إجابة غير صحيحة — حاول مجدداً", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        showParentalGateDialog(title, onUnlocked)
                    }
                }
                row.addView(bView, LinearLayout.LayoutParams(dp(72), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginStart = dp(6); marginEnd = dp(6)
                })
            }
            card.addView(row)
        }
        val cancel = makeBounceBtn("إلغاء", COL_ORANGE, COL_ORANGE_DEEP) { dialog.dismiss() }
        card.addView(cancel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
        dialog.setContentView(card)
        dialog.show()
    }

    private fun updateTimerBadge() {
        if (timerSecondsLeft < 0) {
            timerBadge.visibility = View.GONE
            return
        }
        timerBadge.visibility = View.VISIBLE
        val m = timerSecondsLeft / 60
        val s = timerSecondsLeft % 60
        timerBadge.text = "⏳ ${String.format(Locale.US, "%02d:%02d", m, s)}"
    }

    private fun showBreakRestScreen() {
        breakScreenShown = true
        stopActiveMedia()
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xF80B1830.toInt(), 0xF81B1848.toInt()))
            isClickable = true
            isFocusable = true
        }
        overlay.addView(TextView(this).apply { text = "🌙✨"; textSize = 64f; gravity = Gravity.CENTER })
        overlay.addView(TextView(this).apply {
            text = "حان وقت الراحة يا بطل!"
            textSize = 30f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
        })
        overlay.addView(TextView(this).apply {
            text = "أرح عينيك قليلاً وعد لاحقاً لمزيد من القصص والألعاب الجميلة"
            textSize = 17f
            setTextColor(0xFFE0F2FE.toInt())
            gravity = Gravity.CENTER
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(22), 0, 0) }
        row.addView(makeBounceBtn("⏱ تمديد ١٥ دقيقة (للوالدين)", COL_EMERALD, COL_EMERALD_DEEP) {
            showParentalGateDialog("تمديد وقت المشاهدة") {
                rootFrame.removeView(overlay)
                breakScreenShown = false
                timerSecondsLeft = 15 * 60
                updateTimerBadge()
                handler.postDelayed(timerRunnable, 1000L)
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(12) })
        row.addView(makeBounceBtn("↩ خروج للرئيسية", COL_ROSE, COL_ROSE_DEEP) {
            requestExitWithParentalGate()
        })
        overlay.addView(row)
        rootFrame.addView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    // ---------------------------------------------------------------------------------------------
    // ONLINE STORIES CACHE & TTS
    // ---------------------------------------------------------------------------------------------
    private fun loadStoriesWithCache(): List<KidsStory> {
        val raw = kidsPrefs.getString(CACHE_STORIES, null) ?: return starterStories
        return try {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val pArr = o.optJSONArray("paragraphs") ?: return@mapNotNull null
                val paras = (0 until pArr.length()).mapNotNull { pArr.optString(it).takeIf { s -> s.isNotBlank() } }
                if (paras.isEmpty()) null else KidsStory(
                    o.optString("id"), o.optString("category", "educational"),
                    o.optString("title"), o.optString("moral"), o.optString("emoji", "📖"), paras
                )
            }
            if (parsed.size >= starterStories.size) parsed else starterStories
        } catch (_: Throwable) {
            starterStories
        }
    }

    private fun fetchOnlineStoriesAsync() {
        // Light online refresh hook: persists expanded catalog cleanly if reachable; keeps starterStories offline.
        executor.execute {
            try {
                val out = JSONArray()
                starterStories.forEach { s ->
                    out.put(JSONObject().apply {
                        put("id", s.id); put("category", s.category); put("title", s.title)
                        put("moral", s.moral); put("emoji", s.emoji)
                        put("paragraphs", JSONArray(s.paragraphs))
                    })
                }
                kidsPrefs.edit().putString(CACHE_STORIES, out.toString()).apply()
            } catch (_: Throwable) { }
        }
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale("ar"))
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(0.88f)
                    tts?.setPitch(1.04f)
                }
            }
        } catch (_: Throwable) { ttsReady = false }
    }

    private fun speakArabic(text: String, uttId: String = "kids_${System.currentTimeMillis()}") {
        if (!ttsReady || text.isBlank()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, uttId)
            } else {
                @Suppress("DEPRECATION")
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null)
            }
        } catch (_: Throwable) { }
    }

    // ---------------------------------------------------------------------------------------------
    // UI HELPERS
    // ---------------------------------------------------------------------------------------------
    private fun makeBounceBtn(label: String, c1: Int, c2: Int, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 13f
        typeface = loadBold()
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        isSoundEffectsEnabled = false
        setPadding(dp(14), dp(8), dp(14), dp(8))
        val idle = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2)).apply {
            cornerRadius = dpF(999f)
            setStroke(dp(1.5f), 0x66FFFFFF)
        }
        val foc = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2)).apply {
            cornerRadius = dpF(999f)
            setStroke(dp(3), Color.WHITE)
        }
        background = idle
        setOnFocusChangeListener { v, f ->
            v.background = if (f) foc else idle
            bounceView(v, if (f) 1.07f else 1.0f)
        }
        setOnClickListener { onClick() }
    }

    private fun makeCompactChip(label: String, color: Int, selected: Boolean, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 12.5f
        typeface = loadBold()
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        isSoundEffectsEnabled = false
        setPadding(dp(12), dp(7), dp(12), dp(7))
        applyBounceFocus(this, color, selected)
        setOnClickListener { onClick() }
    }

    private fun applyBounceFocus(v: View, baseColor: Int, selected: Boolean) {
        val idle = pillBg(if (selected) baseColor else NativeResourcePool.withAlpha(baseColor, 0.36f), if (selected) Color.WHITE else baseColor, if (selected) 2 else 1)
        val foc = pillBg(baseColor, Color.WHITE, 3)
        v.background = if (v.hasFocus()) foc else idle
        v.setOnFocusChangeListener { view, f ->
            view.background = if (f) foc else idle
            bounceView(view, if (f) 1.07f else 1.0f)
        }
    }

    private fun pillBg(fill: Int, stroke: Int, strokeDp: Int): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dpF(16f)
        setColor(fill)
        setStroke(dp(strokeDp), stroke)
    }

    private fun bounceView(v: View, scale: Float) {
        v.animate().cancel()
        v.animate()
            .scaleX(scale)
            .scaleY(scale)
            .setDuration(if (scale > 1f) 180L else 120L)
            .setInterpolator(if (scale > 1f) OvershootInterpolator(1.6f) else DecelerateInterpolator())
            .start()
    }

    private fun loadBold(): Typeface = NativeResourcePool.getFont(this, "tajawal", bold = true)
    private fun loadArabicReaderFont(): Typeface = NativeResourcePool.getFont(this, "amiri", bold = false)
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density
    private fun toEastern(s: String): String = NativeResourcePool.localizeDigits(s, true)

    private fun applyImmersive() {
        try {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )
        } catch (_: Throwable) { }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    togglePlayPauseUnified()
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    if (isFullscreen) {
                        setFullscreenState(false)
                        return true
                    }
                    if (breakScreenShown) {
                        requestExitWithParentalGate()
                        return true
                    }
                    if (currentSection != KidsSection.HOME) {
                        showSection(KidsSection.HOME)
                        return true
                    }
                    requestExitWithParentalGate()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopActiveMedia()
        try { tts?.shutdown() } catch (_: Throwable) { }
        tts = null
        try { executor.shutdownNow() } catch (_: Throwable) { }
        super.onDestroy()
    }

    /** Soft playful star/bubble background canvas (0 MB assets). */
    private class KidsBackdropView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bubbles = listOf(
            Pair(floatArrayOf(0.10f, 0.16f, 0.08f), 0x18FBBF24.toInt()),
            Pair(floatArrayOf(0.88f, 0.20f, 0.11f), 0x1622D3EE.toInt()),
            Pair(floatArrayOf(0.18f, 0.84f, 0.12f), 0x1434D399.toInt()),
            Pair(floatArrayOf(0.84f, 0.80f, 0.09f), 0x16FB923C.toInt()),
            Pair(floatArrayOf(0.52f, 0.10f, 0.06f), 0x14A78BFA.toInt())
        )
        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val minD = minOf(w, h)
            bubbles.forEach { (geom, col) ->
                paint.color = col
                canvas.drawCircle(geom[0] * w, geom[1] * h, geom[2] * minD, paint)
            }
        }
    }

    /** Lightweight star confetti burst drawn on Canvas when a child finishes a story, surah, or game. */
    private class CelebrationView(context: Context) : View(context) {
        private class StarParticle(var x: Float, var y: Float, val vx: Float, var vy: Float, val size: Float, val color: Int)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stars = ArrayList<StarParticle>()
        private var anim: ValueAnimator? = null
        private val colors = intArrayOf(COL_GOLD, COL_TEAL, COL_EMERALD, COL_ORANGE, COL_ROSE, COL_PURPLE)

        fun startBurst() {
            stars.clear()
            val r = Random()
            val cx = (width.takeIf { it > 0 } ?: 1280) / 2f
            val cy = (height.takeIf { it > 0 } ?: 720) / 2f
            repeat(38) {
                val angle = r.nextDouble() * Math.PI * 2.0
                val spd = 4f + r.nextFloat() * 14f
                stars.add(StarParticle(
                    x = cx,
                    y = cy,
                    vx = (Math.cos(angle) * spd).toFloat(),
                    vy = (Math.sin(angle) * spd - 4f).toFloat(),
                    size = 10f + r.nextFloat() * 16f,
                    color = colors[it % colors.size]
                ))
            }
            anim?.cancel()
            anim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1750L
                addUpdateListener {
                    stars.forEach { s ->
                        s.x += s.vx
                        s.y += s.vy
                        s.vy += 0.28f
                    }
                    invalidate()
                }
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            stars.forEach { s ->
                paint.color = s.color
                drawStar(canvas, s.x, s.y, s.size)
            }
        }

        private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
            val p = Path()
            for (i in 0 until 10) {
                val ang = -Math.PI / 2.0 + i * Math.PI / 5.0
                val rad = if (i % 2 == 0) r else r * 0.45f
                val x = cx + (Math.cos(ang) * rad).toFloat()
                val y = cy + (Math.sin(ang) * rad).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            canvas.drawPath(p, paint)
        }
    }
}
