package com.wael.tvlauncher.kids

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.media.PlaybackParams
import android.net.Uri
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
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import android.widget.MediaController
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

    private enum class KidsSection { HOME, STORIES, ARCHIVE, LEARNING, QURAN, GAMES, VIDEOS }

    private data class LearnItem(
        val glyph: String,
        val name: String,
        val example: String,
        val emoji: String,
        val color: Int
    )

    private val starterStories get() = KidsDataEngine.starterStories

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
        LearnItem("☀", "بنفسجي", "خماسي بنفسجي", "🟣", 0xFF8B5CF6.toInt()),
        LearnItem("☾", "فيروزي", "بيضاوي فيروزي", "💠", 0xFF06B6D4.toInt()),
        LearnItem("◆", "ذهبي", "هلال ذهبي", "🌙", 0xFFF59E0B.toInt()),
        LearnItem("♥", "سماوي", "سداسي سماوي", "🧊", 0xFF38BDF8.toInt())
    )

    private val animalLearnList: List<LearnItem> get() = KidsDataEngine.animalLearningItems.map { a ->
        LearnItem(a.emoji, a.name, "${a.sound} • ${a.habitat}", a.emoji, a.colorHex)
    }

    private val fruitLearnList: List<LearnItem> get() = KidsDataEngine.fruitLearningItems.map { f ->
        LearnItem(f.emoji, f.name, f.detail, f.emoji, f.colorHex)
    }

    private val vegLearnList: List<LearnItem> get() = KidsDataEngine.vegetableLearningItems.map { v ->
        LearnItem(v.emoji, v.name, v.detail, v.emoji, v.colorHex)
    }

    private val bodyLearnList: List<LearnItem> get() = KidsDataEngine.bodyPartLearningItems.map { b ->
        LearnItem(b.emoji, b.name, b.detail, b.emoji, b.colorHex)
    }

    private val foodLearnList: List<LearnItem> get() = KidsDataEngine.foodLearningItems.map { f ->
        LearnItem(f.emoji, f.name, f.detail, f.emoji, f.colorHex)
    }

    private val spaceLearnList: List<LearnItem> get() = KidsDataEngine.spaceLearningItems.map { s ->
        LearnItem(s.emoji, s.name, s.detail, s.emoji, s.colorHex)
    }

    private val transportLearnList: List<LearnItem> get() = KidsDataEngine.transportLearningItems.map { t ->
        LearnItem(t.emoji, t.name, t.detail, t.emoji, t.colorHex)
    }

    private val jobsLearnList: List<LearnItem> get() = KidsDataEngine.jobsLearningItems.map { j ->
        LearnItem(j.emoji, j.name, j.detail, j.emoji, j.colorHex)
    }

    private val landmarkLearnList: List<LearnItem> get() = KidsDataEngine.landmarkLearningItems.map { l ->
        LearnItem(l.emoji, l.name, l.detail, l.emoji, l.colorHex)
    }

    private val insectLearnList: List<LearnItem> get() = KidsDataEngine.insectLearningItems.map { e ->
        LearnItem(e.emoji, e.name, e.detail, e.emoji, e.colorHex)
    }
    private val birdLearnList: List<LearnItem> get() = KidsDataEngine.birdLearningItems.map { e ->
        LearnItem(e.emoji, e.name, e.detail, e.emoji, e.colorHex)
    }
    private val seaLearnList: List<LearnItem> get() = KidsDataEngine.seaLearningItems.map { e ->
        LearnItem(e.emoji, e.name, e.detail, e.emoji, e.colorHex)
    }
    private val householdLearnList: List<LearnItem> get() = KidsDataEngine.householdLearningItems.map { e ->
        LearnItem(e.emoji, e.name, e.detail, e.emoji, e.colorHex)
    }
    private val schoolLearnList: List<LearnItem> get() = KidsDataEngine.schoolLearningItems.map { e ->
        LearnItem(e.emoji, e.name, e.detail, e.emoji, e.colorHex)
    }

    private val richLearnTabs = setOf("animals", "fruits", "vegetables", "foods", "body", "space", "transport", "jobs", "landmarks")

    private val islamLearnList: List<LearnItem> get() = KidsDataEngine.islamAndWuduSteps.map { s ->
        LearnItem(s.emoji, "${s.badge}: ${s.title}", s.detail, s.emoji, s.colorHex)
    }

    private val quranList get() = KidsDataEngine.quranCatalog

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

    // 22 native D-Pad mini-games (100% Native, ZERO WebView)
    private val gameTabs: List<Pair<String, String>> = listOf(
        "memory" to "🧠 مطابقة الذاكرة",
        "quiz" to "❓ اختبر ذكاءك",
        "find" to "🎯 أين الحرف / الرقم؟",
        "missing" to "🧩 أكمل الكلمة",
        "sound" to "🔊 خمن صوت الحيوان",
        "shadow" to "👤 مطابقة الظلال",
        "count" to "🍎 عدّ الفواكه",
        "order" to "🔢 ترتيب الأرقام",
        "word" to "🖼️ تكوين الكلمة",
        "odd" to "🔍 أوجد الدخيل",
        "colors" to "🎨 لعبة الألوان",
        "shapes" to "🔷 لعبة الأشكال",
        "compare" to "⚖️ مقارنة الأعداد",
        "math" to "➕ الجمع والطرح",
        "classify" to "🧺 تصنيف الكائنات",
        "prophets" to "🕌 قصص الأنبياء",
        "spacequiz" to "🚀 علوم والفضاء",
        "speed" to "⚡ تحدي السرعة",
        "quranfill" to "📖 أكمل الآية",
        "wuduorder" to "💧 ترتيب الوضوء",
        "firstletter" to "🔤 أول حرف",
        "championship" to "🏆 بطولة النجوم",
        "animalfood" to "🍖 حيوان وطعامه",
        "animalhome" to "🏠 حيوان ومسكنه",
        "opposites" to "↔️ الأضداد والمتضادات",
        "timeclock" to "⏰ الوقت والساعة",
        "naturesounds" to "🌿 أصوات الطبيعة",
        "classify2" to "🥗 تصنيف الفواكه والخضروات",
        "wherelive" to "🌍 أين يعيش الكائن؟",
        "jobtools" to "🔧 اكتشف المهنة من أدواتها",
        "kidpuzzle" to "🧩 الألغاز المصوّرة",
        "mathpic" to "➕ حساب بالصور"
    )

    private fun getQuizBank(difficulty: String = "all", category: String = "all"): List<KidsDataEngine.QuizQuestion> =
        KidsDataEngine.getQuizBank(this, category = category, difficulty = difficulty)

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val rng = Random()
    private var gameLocked = false

    private lateinit var rootFrame: FrameLayout
    private lateinit var mainCol: LinearLayout
    private lateinit var headerBar: LinearLayout
    private lateinit var navRow: LinearLayout
    private lateinit var contentArea: FrameLayout
    private lateinit var controlsBar: LinearLayout
    private lateinit var topActionBarWrap: LinearLayout
    private lateinit var starsBadge: TextView
    private lateinit var timerBadge: TextView
    private lateinit var homeBackBtn: TextView
    private lateinit var exitBtn: TextView
    private lateinit var prevActionBtn: TextView
    private lateinit var nextActionBtn: TextView
    private lateinit var playPauseBtn: TextView
    private lateinit var resumeBtn: TextView
    private lateinit var autoReadToggleBtn: TextView
    private lateinit var otherStoriesBtn: TextView
    private lateinit var fullscreenBtn: TextView
    private lateinit var exitFullscreenOverlayBtn: TextView
    private lateinit var controlStatusTxt: TextView
    private lateinit var celebrationLayer: CelebrationView

    private var currentSection = KidsSection.HOME
    private var kidsErrorShown = false
    private var kidsRestarting = false
    private var isFullscreen = false
    private var isPlaying = false
    private var tts: TextToSpeech? = null
    private var animalSoundPool: SoundPool? = null
    private val animalSoundPoolIds = mutableMapOf<String, Int>()
    private var ttsReady = false
    private var cloudTtsPlayer: MediaPlayer? = null
    private var cloudTtsGen = 0
    private var storyHumanAudioPlayer: MediaPlayer? = null
    private var animalSfxPlayer: MediaPlayer? = null
    private var animalSfxGen = 0
    private var storyAutoReadToken = 0
    private var storyFallbackTimer: Runnable? = null
    private var archiveBookPagesMap = mutableMapOf<String, List<String>>()
    private var quranPlayer: MediaPlayer? = null
    private var kidsVideoView: VideoView? = null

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

    // Stories state (Full Illustrated Storybook Page + Cloud Pagination)
    private var storiesCatalog: List<KidsDataEngine.KidsStory> = emptyList()
    private var storyCategory = "religious"
    private var storyCloudPage = mutableMapOf("religious" to 0, "adventure" to 0, "educational" to 0)
    private var storyHasMore = mutableMapOf("religious" to true, "adventure" to true, "educational" to true)
    private var storyLoadingMore = false
    private var storyDrawerOpen = true
    private var storyAutoReadContinuous = true
    private var currentStory: KidsDataEngine.KidsStory? = null
    private var currentParagraphIdx = 0
    private var storyFontSp = 22f
    private var storyParagraphViews = ArrayList<TextView>()
    private var storyScroll: ScrollView? = null
    private var storySceneImgView: ImageView? = null
    private var storySceneFallbackView: LinearLayout? = null
    private var storySceneBackdropView: StorybookCanvasView? = null
    private var storySceneEmojiTv: TextView? = null
    private var storySceneCaptionTv: TextView? = null
    private var storySceneCounterTv: TextView? = null
    private var storySceneReqToken = ""

    // Archive.org classic illustrated books (اقرأ لي يا ماما) — one page in memory only
    private var archiveSeries = "green"
    private var archiveBooks: List<KidsDataEngine.ArchiveBook> = emptyList()
    private var archiveBooksLoading = false
    private var archiveBook: KidsDataEngine.ArchiveBook? = null
    private var archivePageIdx = 0
    private var archivePageCount = 0
    private var archivePageLoading = false
    private var archivePageToken = 0
    private val archiveBitmapCache = object : android.util.LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val archivePreloadingKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private var archivePinnedKey = ""
    private var archivePinnedBitmap: Bitmap? = null
    private var archiveShownPageKey = ""
    private var archiveListCol: LinearLayout? = null
    private var archiveImage: ImageView? = null
    private var archiveScrollView: ScrollView? = null
    private var archiveImageLeft: ImageView? = null
    private var archiveZoom: Float = 1.0f
    private var archiveStatusTv: TextView? = null
    private var archivePageTv: TextView? = null

    // Learning state
    private var learnTab = "letters" // letters | numbers | colors
    private var learnIndex = 0
    private var learnAutoTourRunnable: Runnable? = null

    // Quran state (50 surahs: Fatiha + Kursi + full Juz Amma + full Juz Tabarak + Memorization Quiz)
    private var quranJuzFilter = 0 // 0 = all, 30 = Juz Amma, 29 = Juz Tabarak
    private var quranMemorizeQuizMode = false
    private var currentSurah: KidsDataEngine.SurahInfo = KidsDataEngine.quranCatalog[0]
    private var currentSurahAyahs: List<String> = emptyList()
    private var currentAyahIdx = 0
    private var repeatAyahMode = 1 // 1 = once, 3 = 3 times, 0 = loop forever
    private var repeatCounter = 0
    private var quranAyahViews = ArrayList<TextView>()
    private var quranScroll: ScrollView? = null

    // Games state
    private var activeGameTab = "memory" // memory | quiz | find | missing | sound
    private var memoryTheme = "animals" // animals | fruits | shapes | letters
    private var memoryLevel = "medium" // easy | medium | hard
    private var quizDifficulty = "all" // all | easy | medium | hard
    private var quizCategory = "all" // all | prophets | science | riddles | letters | geo
    private var findPoolMode = "all" // all | letters | numbers

    // Star/UI refs
    private val kidsPrefs by lazy { getSharedPreferences(PREFS_KIDS, Context.MODE_PRIVATE) }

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
        // Loading must never crash the section: any failing source falls back safely.
        storiesCatalog = try { loadStoriesWithCache() } catch (_: Throwable) { emptyList() }
        try { fetchOnlineStoriesAsync() } catch (_: Throwable) { }
        try { initTts() } catch (_: Throwable) { ttsReady = false }
        try { initAnimalSoundPool() } catch (_: Throwable) { }

        val timerMins = try {
            KidsStore.getIntSafely(KidsStore.prefs(this), KidsStore.KEY_KIDS_TIMER_MINUTES, 30)
        } catch (_: Throwable) { 30 }
        timerSecondsLeft = if (timerMins > 0) timerMins * 60 else -1

        try {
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
            setPadding(dp(22), dp(14), dp(22), dp(22))
        }
        rootFrame.addView(mainCol, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        buildHeader()
        buildNavTabs()
        buildUnifiedControlsBar()

        contentArea = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }
        mainCol.addView(contentArea, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(8)
        })

        exitFullscreenOverlayBtn = makeBounceBtn("🗗 إظهار القوائم", COL_TEAL, COL_TEAL_DEEP) {
            if (currentSection == KidsSection.VIDEOS) {
                videoRightPane?.visibility = View.VISIBLE
                videoControlBar?.visibility = View.VISIBLE
            }
            setFullscreenState(false)
        }.apply {
            textSize = 12f
            setPadding(dp(12), dp(6), dp(12), dp(6))
            visibility = View.GONE
            alpha = 0.88f
        }
        rootFrame.addView(exitFullscreenOverlayBtn, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START).apply {
            topMargin = dp(12)
            marginStart = dp(14)
        })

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
        } catch (t: Throwable) {
            try { showKidsErrorScreen(t, "تعذّر فتح واحة الأطفال") } catch (_: Throwable) { }
        }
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
        val mainTitleTv = TextView(this).apply {
            tag = "kids_header_title"
            text = "واحة الأطفال"
            textSize = 21f
            typeface = loadBold()
            setTextColor(Color.WHITE)
        }
        texts.addView(mainTitleTv)
        texts.addView(TextView(this).apply {
            tag = "kids_header_sub"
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

        exitBtn = makeBounceBtn("↩ خروج", COL_ROSE, COL_ROSE_DEEP) { requestExitWithParentalGate() }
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
            Triple(KidsSection.ARCHIVE, "📖 اقرأ لي يا ماما", COL_TEAL_DEEP),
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
        topActionBarWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(10), dp(6), dp(10), dp(5))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xE00F1C33.toInt(), 0xE01A2847.toInt())
            ).apply {
                cornerRadius = dpF(16f)
                setStroke(dp(1.5f), 0x8838BDF8.toInt())
            }
            visibility = View.GONE
        }

        controlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false
            clipToPadding = false
        }

        fun compactBarBtn(lbl: String, c1: Int, c2: Int, onClick: () -> Unit): TextView =
            makeBounceBtn(lbl, c1, c2, onClick).apply {
                textSize = 12f
                setTextColor(Color.WHITE)
                setShadowLayer(2.5f, 0f, 1f, 0xCC000000.toInt())
                setSingleLine(true)
                maxLines = 1
                ellipsize = null
                setPadding(dp(14), dp(6), dp(14), dp(6))
                minWidth = 0
            }

        homeBackBtn = compactBarBtn("← الرئيسية", 0xFFB45309.toInt(), 0xFF78350F.toInt()) { showSection(KidsSection.HOME) }
        otherStoriesBtn = compactBarBtn("📚 قصص أخرى", 0xFFC2410C.toInt(), 0xFF7C2D12.toInt()) { showStoryPickerDialog() }
        prevActionBtn = compactBarBtn("◀ السابقة", 0xFFC2410C.toInt(), 0xFF9A3412.toInt()) { navigatePrevUnified() }
        nextActionBtn = compactBarBtn("التالية ▶", 0xFF047857.toInt(), 0xFF064E3B.toInt()) { navigateNextUnified() }
        playPauseBtn = compactBarBtn("▶ تشغيل", 0xFF0369A1.toInt(), 0xFF0C4A6E.toInt()) { togglePlayPauseUnified() }
        resumeBtn = compactBarBtn("⏩ متابعة", 0xFF6D28D9.toInt(), 0xFF4C1D95.toInt()) { resumeUnified() }
        autoReadToggleBtn = compactBarBtn("🔁 تلقائي: شغّال", 0xFF047857.toInt(), 0xFF064E3B.toInt()) {
            storyAutoReadContinuous = !storyAutoReadContinuous
            updateAutoReadButtonStyle()
            autoReadToggleBtn.requestFocus()
            if (storyAutoReadContinuous && currentSection == KidsSection.STORIES) {
                // Starting auto-read immediately reads the current page then keeps advancing to the end.
                isPlaying = true
                updatePlayPauseButton()
                playStoryFrom(currentParagraphIdx)
            }
            Toast.makeText(
                this,
                if (storyAutoReadContinuous) "تم تفعيل القراءة التلقائية المتواصلة" else "ستتوقف القراءة عند نهاية كل صفحة",
                Toast.LENGTH_SHORT
            ).show()
        }
        fullscreenBtn = compactBarBtn("⛶ ملء الشاشة", 0xFF0F766E.toInt(), 0xFF134E4A.toInt()) { toggleFullscreen() }
        updateAutoReadButtonStyle()

        controlStatusTxt = TextView(this).apply {
            text = "جاهز"
            textSize = 11.5f
            typeface = loadBold()
            setTextColor(0xFFBAE6FD.toInt())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL or Gravity.CENTER_HORIZONTAL
            setPadding(dp(8), dp(3), dp(8), 0)
        }

        val btnLp = { marginEndDp: Int ->
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(marginEndDp)
            }
        }
        // Home button removed: use BACK on the remote to return home.
        controlsBar.addView(otherStoriesBtn, btnLp(7))
        controlsBar.addView(prevActionBtn, btnLp(7))
        controlsBar.addView(nextActionBtn, btnLp(7))
        controlsBar.addView(playPauseBtn, btnLp(7))
        controlsBar.addView(resumeBtn, btnLp(7))
        controlsBar.addView(fullscreenBtn, btnLp(4))

        val barScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            clipChildren = false
            clipToPadding = false
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        barScroll.addView(controlsBar, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Move the unified control buttons into the top header bar, next to the exit button.
        headerBar.addView(barScroll, headerBar.indexOfChild(exitBtn))

        topActionBarWrap.addView(controlStatusTxt, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        mainCol.addView(topActionBarWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })
    }

    private fun updateAutoReadButtonStyle() {
        if (!::autoReadToggleBtn.isInitialized) return
        val keepFocus = autoReadToggleBtn.hasFocus()
        autoReadToggleBtn.text = if (storyAutoReadContinuous) "🔁 تلقائي: شغّال" else "⏹ تلقائي: متوقف"
        val idle = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            if (storyAutoReadContinuous) intArrayOf(COL_EMERALD, COL_EMERALD_DEEP) else intArrayOf(0xFF334155.toInt(), 0xFF1E293B.toInt())
        ).apply {
            cornerRadius = dpF(999f)
            setStroke(dp(1.5f), if (storyAutoReadContinuous) 0xCCFFFFFF.toInt() else 0x5594A3B8)
        }
        val foc = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            if (storyAutoReadContinuous) intArrayOf(COL_EMERALD, COL_EMERALD_DEEP) else intArrayOf(0xFF475569.toInt(), 0xFF334155.toInt())
        ).apply {
            cornerRadius = dpF(999f)
            setStroke(dp(3), Color.WHITE)
        }
        autoReadToggleBtn.background = if (autoReadToggleBtn.hasFocus()) foc else idle
        autoReadToggleBtn.setOnFocusChangeListener { v, f ->
            v.background = if (f) foc else idle
            bounceView(v, if (f) 1.07f else 1.0f)
        }
        // Focus lock: update the button in place and keep D-Pad focus on it (never jump to Exit).
        if (keepFocus) autoReadToggleBtn.post { try { autoReadToggleBtn.requestFocus() } catch (_: Throwable) { } }
    }

    private fun navigatePrevUnified() {
        when (currentSection) {
            KidsSection.STORIES -> {
                val st = currentStory ?: return
                if (currentParagraphIdx > 0) turnStoryPage(currentParagraphIdx - 1, autoRead = isPlaying)
            }
            KidsSection.ARCHIVE -> {
                if (archiveBook == null) return
                val prevIdx = (archivePageIdx - 2).coerceAtLeast(0)
                archivePageIdx = prevIdx
                loadArchivePage(prevIdx)
            }
            KidsSection.LEARNING -> {
                val list = activeLearnList()
                if (list.isEmpty()) return
                learnIndex = (learnIndex - 1 + list.size) % list.size
                kidsPrefs.edit().putString("last_learn_tab", learnTab).putInt("last_learn_idx", learnIndex).apply()
                renderLearning()
                val item = list[learnIndex]
                speakLearnCard(learnIndex, item)
                controlStatusTxt.text = "${item.name} — ${item.example}"
            }
            KidsSection.QURAN -> {
                if (currentSurahAyahs.isEmpty()) return
                val prevIdx = (currentAyahIdx - 1).coerceAtLeast(0)
                playQuranAyah(prevIdx)
            }
            KidsSection.GAMES -> {
                val tabs = gameTabs.map { it.first }
                val i = tabs.indexOf(activeGameTab).takeIf { it >= 0 } ?: 0
                activeGameTab = tabs[(i - 1 + tabs.size) % tabs.size]
                renderGames()
            }
            else -> Unit
        }
    }

    private fun navigateNextUnified() {
        when (currentSection) {
            KidsSection.STORIES -> {
                val st = currentStory ?: return
                if (currentParagraphIdx + 1 < st.paragraphs.size) {
                    turnStoryPage(currentParagraphIdx + 1, autoRead = isPlaying)
                } else {
                    addStars(2, "أتممت قراءة قصة «${st.title}»!")
                    turnStoryPage(0, autoRead = false)
                }
            }
            KidsSection.ARCHIVE -> {
                if (archiveBook == null) return
                val nextIdx = archivePageIdx + 2
                if (archivePageCount <= 0 || nextIdx < archivePageCount) {
                    archivePageIdx = nextIdx
                    loadArchivePage(nextIdx)
                } else {
                    archivePageIdx = 0
                    loadArchivePage(0)
                }
            }
            KidsSection.LEARNING -> {
                val list = activeLearnList()
                if (list.isEmpty()) return
                learnIndex = (learnIndex + 1) % list.size
                kidsPrefs.edit().putString("last_learn_tab", learnTab).putInt("last_learn_idx", learnIndex).apply()
                renderLearning()
                val item = list[learnIndex]
                speakLearnCard(learnIndex, item)
                controlStatusTxt.text = "${item.name} — ${item.example}"
            }
            KidsSection.QURAN -> {
                if (currentSurahAyahs.isEmpty()) return
                val nextIdx = (currentAyahIdx + 1).coerceAtMost(currentSurahAyahs.lastIndex)
                playQuranAyah(nextIdx)
            }
            KidsSection.GAMES -> {
                val tabs = gameTabs.map { it.first }
                val i = tabs.indexOf(activeGameTab).takeIf { it >= 0 } ?: 0
                activeGameTab = tabs[(i + 1) % tabs.size]
                renderGames()
            }
            else -> Unit
        }
    }

    private fun refreshNavTabStyles() {
        for (i in 0 until navRow.childCount) {
            val v = navRow.getChildAt(i) as? TextView ?: continue
            val sec = v.tag as? KidsSection ?: continue
            val col = when (sec) {
                KidsSection.HOME -> COL_GOLD_DEEP
                KidsSection.STORIES -> COL_ORANGE_DEEP
                KidsSection.ARCHIVE -> COL_TEAL_DEEP
                KidsSection.LEARNING -> COL_EMERALD_DEEP
                KidsSection.QURAN -> COL_PURPLE_DEEP
                KidsSection.GAMES -> COL_ROSE_DEEP
                KidsSection.VIDEOS -> COL_TEAL_DEEP
            }
            applyBounceFocus(v, col, selected = sec == currentSection)
        }
    }

    private fun stopAnimalSfx() {
        animalSfxGen++
        try { animalSfxPlayer?.stop() } catch (_: Throwable) { }
        try { animalSfxPlayer?.release() } catch (_: Throwable) { }
        animalSfxPlayer = null
    }

    private fun stopSpeechOnly() {
        cloudTtsGen++
        storyFallbackTimer?.let { handler.removeCallbacks(it) }
        storyFallbackTimer = null
        stopAnimalSfx()
        try { storyHumanAudioPlayer?.stop() } catch (_: Throwable) { }
        try { storyHumanAudioPlayer?.release() } catch (_: Throwable) { }
        storyHumanAudioPlayer = null
        try { cloudTtsPlayer?.stop() } catch (_: Throwable) { }
        try { cloudTtsPlayer?.release() } catch (_: Throwable) { }
        cloudTtsPlayer = null
        try { tts?.stop() } catch (_: Throwable) { }
    }

    private fun stopActiveMedia() {
        isPlaying = false
        storyAutoReadToken++
        archivePageToken++
        learnAutoTourRunnable?.let { handler.removeCallbacks(it) }
        learnAutoTourRunnable = null
        stopSpeechOnly()
        try { quranPlayer?.stop() } catch (_: Throwable) { }
        try { quranPlayer?.release() } catch (_: Throwable) { }
        quranPlayer = null
        try { kidsExoPlayer?.stop() } catch (_: Throwable) { }
        try { kidsExoPlayer?.release() } catch (_: Throwable) { }
        kidsExoPlayer = null
        kidsPlayerView = null

        updatePlayPauseButton()
    }

    private fun showSection(sec: KidsSection) {
        try {
            showSectionInternal(sec)
        } catch (t: Throwable) {
            try { showKidsErrorScreen(t, "تعذّر تحميل هذا القسم") } catch (_: Throwable) { }
        }
    }

    private fun showSectionInternal(sec: KidsSection) {
        if (isFullscreen && sec != currentSection) {
            setFullscreenState(false, rerenderArchive = false)
        }
        stopActiveMedia()
        currentSection = sec
        refreshNavTabStyles()
        contentArea.removeAllViews()

        val inSubSection = sec != KidsSection.HOME
        // Hide the mini section strip everywhere: on HOME the big cards are the only navigation.
        (navRow.parent as? View)?.visibility = View.GONE
        topActionBarWrap.visibility = if (inSubSection && !isFullscreen) View.VISIBLE else View.GONE

        // Tailor quick action buttons cleanly per sub-section
        val isMediaSec = sec in setOf(KidsSection.STORIES, KidsSection.ARCHIVE, KidsSection.LEARNING, KidsSection.QURAN, KidsSection.VIDEOS)
        prevActionBtn.visibility = if (isMediaSec) View.VISIBLE else View.GONE
        nextActionBtn.visibility = if (isMediaSec) View.VISIBLE else View.GONE
        playPauseBtn.visibility = if (isMediaSec) View.VISIBLE else View.GONE
        resumeBtn.visibility = if (isMediaSec) View.VISIBLE else View.GONE
        autoReadToggleBtn.visibility = View.GONE
        otherStoriesBtn.visibility = if (sec == KidsSection.STORIES) View.VISIBLE else View.GONE
        fullscreenBtn.visibility = if (isMediaSec) View.VISIBLE else View.GONE
        updateAutoReadButtonStyle()

        val headerTitleTv = headerBar.findViewWithTag<TextView>("kids_header_title")
        headerTitleTv?.text = when (sec) {
            KidsSection.HOME -> "واحة الأطفال"
            KidsSection.STORIES -> "📚 مكتبة القصص المصوّرة والناطقة"
            KidsSection.ARCHIVE -> "📖 اقرأ لي يا ماما — كتب التراث المصوّرة"
            KidsSection.LEARNING -> "🔤 بطاقات التعلّم التفاعلي"
            KidsSection.QURAN -> "🕋 تحفيظ القرآن الكريم"
            KidsSection.VIDEOS -> "🎬 فيديوهات آمنة للأطفال"
            KidsSection.GAMES -> "🎮 الألعاب التعليمية"
        }

        when (sec) {
            KidsSection.HOME -> renderHome()
            KidsSection.STORIES -> renderStories()
            KidsSection.ARCHIVE -> renderArchive()
            KidsSection.LEARNING -> renderLearning()
            KidsSection.QURAN -> renderQuran()
            KidsSection.VIDEOS -> renderVideos()
            KidsSection.GAMES -> {
                controlStatusTxt.text = "اختر لعبة واستمتع بجمع النجوم الذهبية"
                renderGames()
            }
        }
        updatePlayPauseButton()
    }

    private fun toggleFullscreen() {
        setFullscreenState(!isFullscreen)
    }

    private fun setFullscreenState(full: Boolean, rerenderArchive: Boolean = true) {
        isFullscreen = full
        val inSubSection = currentSection != KidsSection.HOME
        headerBar.visibility = if (full) View.GONE else View.VISIBLE
        (navRow.parent as? View)?.visibility = View.GONE
        topActionBarWrap.visibility = if (full || !inSubSection) View.GONE else View.VISIBLE
        exitFullscreenOverlayBtn.visibility = if (full) View.VISIBLE else View.GONE
        mainCol.setPadding(
            dp(if (full) 10 else 22),
            dp(if (full) 8 else 12),
            dp(if (full) 10 else 22),
            dp(if (full) 8 else 22)
        )
        fullscreenBtn.text = if (full) "🗗 إظهار القوائم" else "⛶ ملء الشاشة"
        if (rerenderArchive && currentSection == KidsSection.ARCHIVE) renderArchive()
        applyImmersive()
    }

    private fun updatePlayPauseButton() {
        if (::playPauseBtn.isInitialized) {
            playPauseBtn.text = if (isPlaying) "⏸ إيقاف" else "▶ تشغيل"
        }
    }

    private fun togglePlayPauseUnified() {
        when (currentSection) {
            KidsSection.STORIES -> {
                if (currentStory == null) currentStory = storiesCatalog.firstOrNull { it.category == storyCategory } ?: storiesCatalog.firstOrNull()
                if (isPlaying) {
                    stopSpeechOnly()
                    isPlaying = false
                    controlStatusTxt.text = "متوقف مؤقتاً"
                } else {
                    playStoryFrom(currentParagraphIdx)
                }
            }
            KidsSection.ARCHIVE -> {
                if (isPlaying) {
                    isPlaying = false
                    controlStatusTxt.text = "إيقاف التقليب التلقائي"
                } else {
                    isPlaying = true
                    controlStatusTxt.text = "اقلب الصفحات بأسهم الريموت أو زر التالية"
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
            KidsSection.VIDEOS -> {
                val p = kidsExoPlayer
                if (p != null) {
                    if (p.isPlaying) p.pause() else p.play()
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
            KidsSection.ARCHIVE -> {
                val savedId = kidsPrefs.getString("last_archive_id", "") ?: ""
                val savedPage = kidsPrefs.getInt("last_archive_page", 0)
                val picked = archiveBooks.firstOrNull { it.identifier == savedId } ?: archiveBook ?: archiveBooks.firstOrNull()
                if (picked != null) {
                    openArchiveBook(picked, startPage = savedPage)
                } else {
                    controlStatusTxt.text = "اختر كتاباً من القائمة أولاً"
                }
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
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }

        data class HomeCard(val sec: KidsSection, val emoji: String, val title: String, val sub: String, val c1: Int, val c2: Int)
        val mainCards = listOf(
            HomeCard(KidsSection.STORIES, "📚", "موسوعة القصص", "قصص الأنبياء، مغامرات وتربوية بصوت عربي", COL_ORANGE, COL_ORANGE_DEEP),
            HomeCard(KidsSection.ARCHIVE, "📖", "اقرأ لي يا ماما", "المكتبة الخضراء ومكتبة سمير صفحة بصفحة", COL_TEAL, COL_TEAL_DEEP),
            HomeCard(KidsSection.LEARNING, "🔤", "الصفحات التفاعلية", "الحروف، الأرقام، الفضاء، الحيوانات بالصوت", COL_EMERALD, COL_EMERALD_DEEP),
            HomeCard(KidsSection.QURAN, "🌙", "معلم القرآن الصغير", "جزء عمّ والمعوذات مع تكرار الآية بالمنشاوي", COL_PURPLE, COL_PURPLE_DEEP),
            HomeCard(KidsSection.GAMES, "🎮", "ألعاب الذكاء (٣٢+ لعبة)", "الذاكرة، الرياضيات، الوضوء، بطولة النجوم", COL_ROSE, COL_ROSE_DEEP),
            HomeCard(KidsSection.VIDEOS, "🎬", "فيديوهات آمنة", "تعليمية، دينية وقصصية مباشرة بدون إعلانات", 0xFF0284C7.toInt(), 0xFF0C4A6E.toInt())
        )

        var firstCard: View? = null
        fun buildCard(c: HomeCard, idx: Int): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                clipChildren = false
                clipToPadding = false
                setPadding(dp(14), dp(14), dp(14), dp(14))
                val normalBg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c.c1, c.c2)).apply {
                    cornerRadius = dpF(24f)
                    setStroke(dp(2.5f), 0x80FFFFFF.toInt())
                }
                val focusBg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c.c1, c.c2)).apply {
                    cornerRadius = dpF(24f)
                    setStroke(dp(4.5f), Color.WHITE)
                }
                background = normalBg
                setOnFocusChangeListener { v, f ->
                    v.background = if (f) focusBg else normalBg
                    bounceView(v, if (f) 1.05f else 1.0f)
                }
                setOnClickListener { showSection(c.sec) }

                addView(TextView(context).apply {
                    text = c.emoji
                    textSize = 36f
                    includeFontPadding = false
                    gravity = Gravity.CENTER
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

                addView(TextView(context).apply {
                    text = c.title
                    textSize = 19.5f
                    typeface = loadBold()
                    includeFontPadding = false
                    setTextColor(Color.WHITE)
                    setShadowLayer(4f, 0f, 2f, 0xCC000000.toInt())
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(8)
                })

                addView(TextView(context).apply {
                    text = c.sub
                    textSize = 12.5f
                    includeFontPadding = false
                    setTextColor(0xF5FFFFFF.toInt())
                    setShadowLayer(3f, 0f, 1f, 0x99000000.toInt())
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(5)
                })

                if (idx == 0) firstCard = this
            }
        }

        // 2 spacious rows of 3 large cards
        for (rowIdx in 0..1) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER
            }
            for (colIdx in 0..2) {
                val cardIdx = rowIdx * 3 + colIdx
                val card = buildCard(mainCards[cardIdx], cardIdx)
                row.addView(card, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    setMargins(dp(7), dp(6), dp(7), dp(6))
                })
            }
            outer.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }

        // Sleek golden stars & badges banner along the bottom
        val starsBanner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(20), dp(10), dp(20), dp(10))
            val normalBg = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(COL_GOLD, COL_GOLD_DEEP)).apply {
                cornerRadius = dpF(20f)
                setStroke(dp(2), 0xB3FFFFFF.toInt())
            }
            val focusBg = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(COL_GOLD, COL_GOLD_DEEP)).apply {
                cornerRadius = dpF(20f)
                setStroke(dp(4), Color.WHITE)
            }
            background = normalBg
            setOnFocusChangeListener { v, f ->
                v.background = if (f) focusBg else normalBg
                bounceView(v, if (f) 1.03f else 1.0f)
            }
            setOnClickListener {
                triggerCelebration("لديك ${toEastern(getStars().toString())} نجمة ذهبية! ${badgeTitle(getStars())}")
            }
            addView(TextView(context).apply {
                text = "🏆"
                textSize = 26f
                includeFontPadding = false
                setPadding(dp(10), 0, dp(10), 0)
            })
            addView(TextView(context).apply {
                text = "نجومي وأوسمتي:  ${toEastern(getStars().toString())} نجمة ذهبية  •  ${badgeTitle(getStars())}"
                textSize = 16.5f
                typeface = loadBold()
                includeFontPadding = false
                setTextColor(0xFF1F1600.toInt())
                gravity = Gravity.CENTER
            })
        }
        outer.addView(starsBanner, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(dp(7), dp(6), dp(7), dp(4))
        })

        contentArea.addView(outer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        firstCard?.post { firstCard?.requestFocus() }
    }

    // ---------------------------------------------------------------------------------------------
    // SAFE CURATED VIDEOS (ExoPlayer direct stream, no WebView / no YouTube embed)
    // ---------------------------------------------------------------------------------------------
    private var activeVideoCat: String = "educational"
    private var kidsExoPlayer: androidx.media3.exoplayer.ExoPlayer? = null
    private var kidsPlayerView: androidx.media3.ui.PlayerView? = null
    private var videoRightPane: LinearLayout? = null
    private var videoControlBar: LinearLayout? = null
    private var videoFsBtn: TextView? = null

    private fun renderVideos() {
        contentArea.removeAllViews()
        topActionBarWrap.visibility = View.GONE
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        // RIGHT PANE
        val rightPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(8), dp(2), dp(2), dp(2))
        }
        val catRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, 0, dp(8))
        }
        val cats = listOf("educational" to "🔬 تعليمية", "religious" to "🕌 دينية", "adventure" to "🗺️ مغامرات وتراث", "bedtime" to "🌙 قصص نوم")
        val catBtns = mutableListOf<TextView>()

        val backRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, 0, dp(4), dp(6))
        }
        val backBtn = makeBounceBtn("↩ رجوع للمسلسلات", 0xFF334155.toInt(), 0xFF1E293B.toInt()) { }
        backBtn.visibility = View.GONE
        backRow.addView(backBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val listScroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listScroll.addView(listCol)

        rightPane.addView(catRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        rightPane.addView(backRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        rightPane.addView(listScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // LEFT PANE
        val playerPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), 0, dp(10), 0)
        }
        val nowPlayingTv = TextView(this).apply {
            text = "🎬 اختر مقطعاً من القائمة اليمنى"
            textSize = 13f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            setShadowLayer(2f, 0f, 1f, Color.BLACK)
            setPadding(dp(6), dp(4), dp(6), dp(4))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        val videoFrame = FrameLayout(this).apply {
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = dpF(16f)
                setColor(0xFF060C18.toInt())
                setStroke(dp(2), COL_TEAL)
            }
        }
        val player = androidx.media3.exoplayer.ExoPlayer.Builder(this).build()
        kidsExoPlayer = player
        val playerView = androidx.media3.ui.PlayerView(this).apply {
            this.player = player
            useController = false
        }
        kidsPlayerView = playerView
        videoFrame.addView(playerView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        val bufferSpinner = android.widget.ProgressBar(this).apply {
            isIndeterminate = true
            visibility = View.GONE
        }
        videoFrame.addView(bufferSpinner, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER))
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                bufferSpinner.visibility = if (state == androidx.media3.common.Player.STATE_BUFFERING) View.VISIBLE else View.GONE
                if (state == androidx.media3.common.Player.STATE_ENDED && currentSection == KidsSection.VIDEOS) {
                    playAdjacentEpisode(1)
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                bufferSpinner.visibility = View.GONE
                nowPlayingTv.text = "⚠ تعذّر تشغيل المقطع — اختر مقطعاً آخر أو أعد المحاولة"
            }
        })
        var seriesCatalog: List<KidsDataEngine.Series> = emptyList()
        var allEpisodes: List<KidsDataEngine.Episode> = emptyList()
        var activeVideoId = ""
        var activeSeries: String? = null
        var renderEpisodeListRef: ((String?) -> Unit)? = null

        fun seriesList(): List<KidsDataEngine.Series> =
            seriesCatalog.filter { it.category == activeVideoCat }

        fun episodesOf(seriesId: String): List<KidsDataEngine.Episode> =
            allEpisodes.filter { it.seriesId == seriesId }
                .sortedWith(compareBy({ it.episode }, { it.part }, { it.id }))

        fun seekBy(sec: Int) {
            try { player.seekTo((player.currentPosition + sec * 1000L).coerceAtLeast(0L)) } catch (_: Throwable) { }
        }

        fun togglePlayPauseKids() {
            try { if (player.isPlaying) player.pause() else player.play() } catch (_: Throwable) { }
        }

        fun loadVideo(v: KidsDataEngine.Episode) {
            activeVideoId = v.id
            val seriesTitle = seriesCatalog.firstOrNull { it.id == v.seriesId }?.title.orEmpty()
            val seriesEmoji = seriesCatalog.firstOrNull { it.id == v.seriesId }?.emoji ?: "🎬"
            val epLabel = KidsDataEngine.episodeLabel(v)
            val subLine = if (seriesTitle.isNotBlank()) "$seriesTitle • $epLabel" else epLabel
            (headerBar.findViewWithTag<TextView>("kids_header_sub"))?.text = subLine
            val url = v.url
            if (url.isBlank()) {
                bufferSpinner.visibility = View.GONE
                nowPlayingTv.text = "تعذّر تشغيل هذا المقطع — اختر مقطعاً آخر"
                renderEpisodeListRef?.invoke(activeSeries)
                return
            }
            bufferSpinner.visibility = View.VISIBLE
            playerView.visibility = View.VISIBLE
            nowPlayingTv.text = "▶ $seriesEmoji ${v.title.ifBlank { epLabel }} • $seriesTitle"
            try {
                player.setMediaItem(androidx.media3.common.MediaItem.fromUri(url))
                player.prepare()
                player.playWhenReady = true
            } catch (_: Throwable) {
                bufferSpinner.visibility = View.GONE
                nowPlayingTv.text = "تعذّر تشغيل هذا المقطع — اختر مقطعاً آخر"
            }
            renderEpisodeListRef?.invoke(activeSeries)
        }

        fun renderSeriesList() {
            activeSeries = null
            backBtn.visibility = View.GONE
            listCol.removeAllViews()
            val series = seriesList()
            if (series.isEmpty()) {
                listCol.addView(TextView(this).apply {
                    text = "لا توجد مقاطع متاحة في هذا التصنيف حالياً"
                    textSize = 13f; typeface = loadBold(); setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER; setPadding(dp(10), dp(18), dp(10), dp(18))
                })
                return
            }
            series.forEach { sr ->
                val count = episodesOf(sr.id).size
                val row = makeBounceBtn("📺 ${sr.title}  ($count حلقة)", 0xFF0F2942.toInt(), 0xFF0B1F33.toInt()) {
                    activeSeries = sr.id
                    renderEpisodeListRef?.invoke(sr.id)
                }.apply {
                    gravity = Gravity.CENTER_VERTICAL or Gravity.START
                    setTextColor(Color.WHITE)
                    setShadowLayer(2f, 0f, 1f, 0xCC000000.toInt())
                    textSize = 13f
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                }
                listCol.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(7) })
            }
        }

        fun renderEpisodeList(series: String?) {
            if (series == null) { renderSeriesList(); return }
            activeSeries = series
            backBtn.visibility = View.VISIBLE
            backBtn.setOnClickListener { renderSeriesList() }
            listCol.removeAllViews()
            val shown = episodesOf(series)
            if (shown.isEmpty()) {
                listCol.addView(TextView(this).apply {
                    text = "لا توجد حلقات متاحة"
                    textSize = 13f; typeface = loadBold(); setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER; setPadding(dp(10), dp(18), dp(10), dp(18))
                })
                return
            }
            val seriesEmoji = seriesCatalog.firstOrNull { it.id == series }?.emoji ?: "🎬"
            shown.forEach { v ->
                val isSel = v.id == activeVideoId
                val epLabel = KidsDataEngine.episodeLabel(v)
                val display = if (v.title.isBlank()) "$seriesEmoji  $epLabel" else "$seriesEmoji  $epLabel — ${v.title}"
                val row = makeBounceBtn(
                    display,
                    if (isSel) 0xFF0369A1.toInt() else 0xFF0F2942.toInt(),
                    if (isSel) 0xFF0C4A6E.toInt() else 0xFF0B1F33.toInt()
                ) {
                    loadVideo(v)
                }.apply {
                    gravity = Gravity.CENTER_VERTICAL or Gravity.START
                    setTextColor(Color.WHITE)
                    setShadowLayer(2f, 0f, 1f, 0xCC000000.toInt())
                    textSize = 13f
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                }
                listCol.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(7) })
            }
        }




        val controlBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(6), dp(4), dp(6))
        }
        fun ctrlBtn(lbl: String, onClick: () -> Unit): TextView =
            makeBounceBtn(lbl, 0xFF1E3A5F.toInt(), 0xFF0F2338.toInt(), onClick).apply {
                textSize = 11.5f
                setTextColor(Color.WHITE)
                setShadowLayer(2f, 0f, 1f, 0xCC000000.toInt())
                setPadding(dp(10), dp(6), dp(10), dp(6))
                maxLines = 1
            }
        val seriesBackBtn = ctrlBtn("📋 المسلسلات") {
            activeSeries = null
            renderSeriesList()
        }
        val prevBtn = ctrlBtn("⏮ السابق") { playAdjacentEpisode(-1) }
        val back10Btn = ctrlBtn("⏪ -10s") { seekBy(-10) }
        val playPauseBtn = ctrlBtn("⏯ تشغيل/إيقاف") { togglePlayPauseKids() }
        val fwd10Btn = ctrlBtn("⏩ +10s") { seekBy(10) }
        val nextBtn = ctrlBtn("⏭ التالي") { playAdjacentEpisode(1) }
        val fsBtn = ctrlBtn("⛶ ملء الشاشة") { toggleVideoFullscreen(rightPane, controlBar, videoFrame) }
        videoFsBtn = fsBtn

        controlBar.addView(seriesBackBtn)
        controlBar.addView(prevBtn)
        controlBar.addView(back10Btn)
        controlBar.addView(playPauseBtn)
        controlBar.addView(fwd10Btn)
        controlBar.addView(nextBtn)
        controlBar.addView(fsBtn)

        playerPane.addView(nowPlayingTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        playerPane.addView(videoFrame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        playerPane.addView(controlBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        root.addView(rightPane, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f))
        root.addView(playerPane, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.7f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        renderEpisodeListRef = { ss -> renderEpisodeList(ss) }
        this.activeSeriesProvider = { activeSeries }
        this.allEpisodesProvider = { allEpisodes }
        this.activeVideoIdProvider2 = { activeVideoId }
        this.loadVideoCallback = { v -> loadVideo(v) }
        this.renderEpisodeListCallback = { s -> renderEpisodeList(s) }
        this.seriesListCallback = { renderSeriesList() }

        videoRightPane = rightPane
        videoControlBar = controlBar

        cats.forEach { (id, lbl) ->
            val sel = activeVideoCat == id
            val chip = makeCompactChip(lbl, if (sel) 0xFF0369A1.toInt() else 0xFF1E293B.toInt(), sel) {
                activeVideoCat = id
                activeSeries = null
                catBtns.forEachIndexed { idx, b ->
                    val s = cats[idx].first == activeVideoCat
                    applyBounceFocus(b, if (s) 0xFF0369A1.toInt() else 0xFF1E293B.toInt(), selected = s)
                    b.setTextColor(Color.WHITE)
                }
                renderSeriesList()
            }.apply {
                setTextColor(Color.WHITE)
                setShadowLayer(2f, 0f, 1f, 0xCC000000.toInt())
                textSize = 12f
                setPadding(dp(10), dp(6), dp(10), dp(6))
            }
            catBtns.add(chip)
            catRow.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(5) })
        }

        KidsDataEngine.loadVideoCatalogAsync(this) { catalog ->
            handler.post {
                if (isFinishing || isDestroyed || currentSection != KidsSection.VIDEOS) return@post
                seriesCatalog = catalog.series
                allEpisodes = catalog.episodes
                renderSeriesList()
            }
        }
    }


    private var activeSeriesProvider: (() -> String?)? = null
    private var allEpisodesProvider: (() -> List<KidsDataEngine.Episode>)? = null
    private var activeVideoIdProvider2: (() -> String)? = null
    private var loadVideoCallback: ((KidsDataEngine.Episode) -> Unit)? = null
    private var renderEpisodeListCallback: ((String?) -> Unit)? = null
    private var seriesListCallback: (() -> Unit)? = null

    private fun playAdjacentEpisode(delta: Int) {
        val series = activeSeriesProvider?.invoke() ?: return
        val list = allEpisodesProvider?.invoke() ?: return
        val shown = list.filter { it.seriesId == series }
            .sortedWith(compareBy({ it.episode }, { it.part }, { it.id }))
        if (shown.isEmpty()) return
        val curId = activeVideoIdProvider2?.invoke() ?: ""
        val idx = shown.indexOfFirst { it.id == curId }
        val newIdx = if (idx < 0) 0 else (idx + delta).coerceIn(0, shown.lastIndex)
        loadVideoCallback?.invoke(shown[newIdx])
    }

    private fun toggleVideoFullscreen(rightPane: LinearLayout, controlBar: LinearLayout, videoFrame: FrameLayout) {
        isFullscreen = !isFullscreen
        if (isFullscreen) {
            rightPane.visibility = View.GONE
            controlBar.visibility = View.GONE
            headerBar.visibility = View.GONE
            topActionBarWrap.visibility = View.GONE
            (navRow.parent as? View)?.visibility = View.GONE
            exitFullscreenOverlayBtn.visibility = View.VISIBLE
            videoFsBtn?.text = "🗗 إظهار القوائم"
        } else {
            rightPane.visibility = View.VISIBLE
            controlBar.visibility = View.VISIBLE
            headerBar.visibility = View.VISIBLE
            topActionBarWrap.visibility = View.GONE
            exitFullscreenOverlayBtn.visibility = View.GONE
            videoFsBtn?.text = "⛶ ملء الشاشة"
        }
        applyImmersive()
    }

    // 1. STORIES ENCYCLOPEDIA — FULL ILLUSTRATED STORYBOOK PAGE (كتاب قصص مصوّر حقيقي)
    // ---------------------------------------------------------------------------------------------
    private fun renderStories() {
        contentArea.removeAllViews()
        storyParagraphViews.clear()
        storySceneImgView = null
        storySceneFallbackView = null
        storySceneBackdropView = null
        storySceneEmojiTv = null
        storySceneCaptionTv = null
        storySceneCounterTv = null

        // Full-width cinematic storybook page (no static side list — picker lives in a glass dialog).
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val filtered = KidsDataEngine.getCachedStories(this, storyCategory)
            .filter { KidsDataEngine.isPureArabicScript(it.title) }
            .also { storiesCatalog = it }
        if (currentStory == null || filtered.none { it.id == currentStory?.id }) {
            currentStory = filtered.firstOrNull()
            currentParagraphIdx = 0
        }

        // FULL-BLEED ILLUSTRATED STORYBOOK PAGE
        val st = currentStory
        val bookFrame = FrameLayout(this).apply {
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF1F3B63.toInt(), 0xFF3E2260.toInt())
            ).apply {
                cornerRadius = dpF(26f)
                setStroke(dp(3), COL_GOLD)
            }
        }

        if (st != null && st.paragraphs.isNotEmpty()) {
            val safeIdx = currentParagraphIdx.coerceIn(0, st.paragraphs.size - 1)
            currentParagraphIdx = safeIdx
            val isLastPage = safeIdx == st.paragraphs.lastIndex

            // Layer 1: Rich Custom Native Islamic/Kids Vector Storybook Scene (0ms, zero prophet faces!)
            val paintedBackdrop = StorybookCanvasView(this).apply {
                setScene(st.id, st.title, st.category, safeIdx, st.paragraphs.getOrNull(safeIdx).orEmpty())
            }
            storySceneBackdropView = paintedBackdrop
            bookFrame.addView(paintedBackdrop, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

            // Layer 2: Full-Bleed Online Colorful Cartoon Illustration (CENTER_CROP with smooth crossfade!)
            val fullArtImg = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = 0f
            }
            storySceneImgView = fullArtImg
            bookFrame.addView(fullArtImg, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

            // Layer 3: Subtle cinematic top & bottom readability vignette so artwork shines while Arabic text stays crisp
            val topVig = View(this).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(0x59091529.toInt(), 0x1F091529.toInt(), Color.TRANSPARENT)
                )
            }
            bookFrame.addView(topVig, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42), Gravity.TOP))

            val botVig = View(this).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.BOTTOM_TOP,
                    intArrayOf(0x8C0A1426.toInt(), 0x400A1426.toInt(), 0x120A1426.toInt(), Color.TRANSPARENT)
                )
            }
            bookFrame.addView(botVig, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150), Gravity.BOTTOM))

            // Small floating status chip shown only while downloading real Archive.org / open-library book art
            val loadingChip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = pillBg(0x990F172A.toInt(), 0x88FBBF24.toInt(), 1)
                visibility = View.GONE
            }
            val emSmall = TextView(this).apply { text = st.emoji; textSize = 14f }
            storySceneEmojiTv = emSmall
            loadingChip.addView(emSmall)
            loadingChip.addView(TextView(this).apply {
                text = "  جارٍ تحميل صفحة الكتاب..."
                textSize = 11f
                typeface = loadBold()
                setTextColor(0xFFFDE68A.toInt())
            })
            storySceneFallbackView = loadingChip
            bookFrame.addView(loadingChip, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
                topMargin = dp(62)
                marginEnd = dp(16)
            })

            // Layer 4: Top Storybook Header Bar (Title, Page Counter, Audio, Shelf Toggle, Font Zoom)
            val topRibbon = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(16), dp(10), dp(16), dp(6))
            }
            topRibbon.addView(TextView(this).apply {
                text = "${st.emoji}  ${st.title}"
                textSize = 16.5f
                typeface = loadBold()
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(COL_GOLD)
                setShadowLayer(6f, 0f, 2f, Color.BLACK)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val counterTv = TextView(this).apply {
                text = "صفحة ${toEastern((safeIdx + 1).toString())} / ${toEastern(st.paragraphs.size.toString())}"
                textSize = 12f
                typeface = loadBold()
                setTextColor(Color.WHITE)
                setPadding(dp(11), dp(4), dp(11), dp(4))
                background = pillBg(0xB37C3AED.toInt(), COL_GOLD, 1)
            }
            storySceneCounterTv = counterTv
            topRibbon.addView(counterTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })

            topRibbon.addView(makeBounceBtn("A−", COL_TEAL, COL_TEAL_DEEP) {
                storyFontSp = (storyFontSp - 2f).coerceAtLeast(16f)
                renderStories()
            }.apply { textSize = 11.5f; setPadding(dp(9), dp(5), dp(9), dp(5)) })
            topRibbon.addView(View(this), LinearLayout.LayoutParams(dp(4), 1))
            topRibbon.addView(makeBounceBtn("A+", COL_EMERALD, COL_EMERALD_DEEP) {
                storyFontSp = (storyFontSp + 2f).coerceAtMost(32f)
                renderStories()
            }.apply { textSize = 11.5f; setPadding(dp(9), dp(5), dp(9), dp(5)) })
            bookFrame.addView(topRibbon, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP))

            // Layer 5: Soft Frosted Glass Reading Panel integrated at the bottom of the illustrated page!
            val bottomDock = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(16), dp(8), dp(16), dp(12))
            }

            val isReligious = st.category == "religious"
            val glassTextBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(22), dp(if (isReligious) 18 else 13), dp(22), dp(if (isReligious) 18 else 13))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    if (isReligious) intArrayOf(0xD90A2E2A.toInt(), 0xE60B1D36.toInt())
                    else intArrayOf(0x99111D33.toInt(), 0xB30D182C.toInt())
                ).apply {
                    cornerRadius = dpF(if (isReligious) 24f else 20f)
                    setStroke(dp(if (isReligious) 2.5f else 1.5f), if (isReligious) COL_GOLD else 0xAAFBBF24.toInt())
                }
            }
            if (isReligious && safeIdx == 0) {
                glassTextBox.addView(TextView(this).apply {
                    text = "﷽   •   قِصَصٌ إِسْلَامِيَّةٌ وَعِبَرٌ"
                    textSize = 13f
                    typeface = loadBold()
                    setTextColor(COL_GOLD)
                    gravity = Gravity.CENTER
                    setPadding(0, 0, 0, dp(8))
                })
            }
            val storyParaTv = TextView(this).apply {
                text = st.paragraphs[safeIdx]
                textSize = if (isFullscreen) storyFontSp + 3f else storyFontSp
                typeface = loadArabicReaderFont()
                setLineSpacing(dpF(7f), 1.28f)
                setTextColor(0xFFFFFBF0.toInt())
                gravity = Gravity.CENTER
                setShadowLayer(4f, 0f, 1.5f, 0xCC000000.toInt())
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                setOnClickListener { playStoryFrom(safeIdx) }
            }
            storyParagraphViews.add(storyParaTv)
            storySceneCaptionTv = storyParaTv
            glassTextBox.addView(storyParaTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            if (isLastPage) {
                glassTextBox.addView(TextView(this).apply {
                    text = "💡 العبرة الجميلة: ${st.moral}"
                    textSize = (storyFontSp - 5f).coerceAtLeast(13.5f)
                    typeface = loadBold()
                    setTextColor(0xFF1F1600.toInt())
                    gravity = Gravity.CENTER
                    setPadding(dp(14), dp(7), dp(14), dp(7))
                    background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(COL_GOLD, COL_ORANGE)).apply {
                        cornerRadius = dpF(999f)
                    }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
            }
            bottomDock.addView(glassTextBox)

            // Sleek clickable page indicator dots (primary navigation controls now live cleanly in topActionBar!)
            val dotsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, 0)
            }
            for (p in st.paragraphs.indices) {
                val activeDot = p == safeIdx
                val dot = View(this).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dpF(999f)
                        setColor(if (activeDot) COL_GOLD else 0x88FFFFFF.toInt())
                    }
                    isFocusable = true
                    isClickable = true
                    setOnClickListener { turnStoryPage(p, autoRead = isPlaying) }
                }
                dotsRow.addView(dot, LinearLayout.LayoutParams(dp(if (activeDot) 28 else 10), dp(9)).apply {
                    marginStart = dp(4); marginEnd = dp(4)
                })
            }
            bottomDock.addView(dotsRow)

            bookFrame.addView(bottomDock, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
            controlStatusTxt.text = "${st.title} • صفحة ${toEastern((safeIdx + 1).toString())}/${toEastern(st.paragraphs.size.toString())}"

            // Load exact scene-matched artwork for current page & prefetch next page silently!
            updateStoryScenePanel(st, safeIdx)
            if (safeIdx + 1 < st.paragraphs.size) {
                val nextPara = st.paragraphs[safeIdx + 1]
                val nextQ = st.sceneQueries.getOrNull(safeIdx + 1).orEmpty()
                KidsDataEngine.prefetchSceneImage(
                    context = this,
                    directUrl = "",
                    sceneQuery = nextQ,
                    storyTitle = st.title,
                    category = st.category,
                    paragraphText = nextPara,
                    pageIdx = safeIdx + 1
                )
            }
        }

        root.addView(bookFrame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** Large glassy picker dialog: choose a story category/story, then closes immediately. */
    private fun showStoryPickerDialog() {
        val previousFocus = currentFocus
        var pickedItem = false
        val dialog = Dialog(this).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xF215213D.toInt(), 0xF20B1220.toInt())
            ).apply {
                cornerRadius = dpF(24f)
                setStroke(dp(2.5f), COL_GOLD)
            }
        }
        val allStoryItems = (KidsDataEngine.getCachedStories(this, "religious") + KidsDataEngine.getCachedStories(this, "adventure") + KidsDataEngine.getCachedStories(this, "educational") + KidsDataEngine.getCachedStories(this, "story")).filter { KidsDataEngine.isPureArabicScript(it.title) }
        val totalStories = allStoryItems.size
        card.addView(TextView(this).apply {
            text = "📚 اختر قصة (${toEastern(totalStories.toString())} قصة)"
            textSize = 20f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        })
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        sv.addView(listCol)
        var focusFirst: View? = null
        var activeCat = storyCategory
        val catRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val chips = ArrayList<TextView>()
        fun storiesForCat(cat: String): List<KidsDataEngine.KidsStory> = when (cat) {
            "all" -> allStoryItems
            else -> KidsDataEngine.getCachedStories(this, cat).filter { KidsDataEngine.isPureArabicScript(it.title) }
        }
        fun rebuildList() {
            listCol.removeAllViews()
            val items = storiesForCat(activeCat)
            if (items.isEmpty()) {
                listCol.addView(TextView(this).apply {
                    text = "لا توجد قصص محفوظة لهذا التصنيف بعد"
                    textSize = 14f
                    setTextColor(0xFFCBD5E1.toInt())
                    gravity = Gravity.CENTER
                    setPadding(0, dp(20), 0, dp(20))
                })
            }
            items.forEach { stItem ->
                val done = isStoryCompleted(stItem.id)
                val row = TextView(this).apply {
                    text = "${stItem.emoji}  ${stItem.title}" + if (done) "   ✅ منتهية" else ""
                    textSize = 14f
                    typeface = loadBold()
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(if (done) COL_EMERALD else Color.WHITE)
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    applyBounceFocus(this, if (stItem.id == currentStory?.id) COL_ORANGE_DEEP else 0xFF283B5E.toInt(), selected = stItem.id == currentStory?.id)
                    setOnClickListener {
                        pickedItem = true
                        stopActiveMedia()
                        if (activeCat != "all") storyCategory = activeCat
                        currentStory = stItem
                        currentParagraphIdx = 0
                        saveStoryProgress()
                        dialog.dismiss()
                        renderStories()
                    }
                }
                listCol.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })
                if (focusFirst == null) focusFirst = row
            }
        }
        val storyCounts = mapOf(
            "all" to allStoryItems.size,
            "religious" to KidsDataEngine.getCachedStories(this, "religious").filter { KidsDataEngine.isPureArabicScript(it.title) }.size,
            "adventure" to KidsDataEngine.getCachedStories(this, "adventure").filter { KidsDataEngine.isPureArabicScript(it.title) }.size,
            "educational" to KidsDataEngine.getCachedStories(this, "educational").filter { KidsDataEngine.isPureArabicScript(it.title) }.size,
            "story" to KidsDataEngine.getCachedStories(this, "story").filter { KidsDataEngine.isPureArabicScript(it.title) }.size
        )
        listOf("all" to "الكل", "religious" to "الأنبياء", "adventure" to "مغامرات", "educational" to "تربوية", "story" to "قصص").forEach { (id, lbl) ->
            val chip = makeCompactChip("$lbl (${toEastern((storyCounts[id] ?: 0).toString())})", COL_ORANGE_DEEP, id == activeCat) {
                activeCat = id
                chips.forEach { c -> applyBounceFocus(c, COL_ORANGE_DEEP, (c.tag as? String) == activeCat) }
                rebuildList()
            }.apply { tag = id }
            chips.add(chip)
            catRow.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        }
        card.addView(catRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        rebuildList()
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val clearBtn = TextView(this).apply {
            text = "🗑️ مسح علامات القراءة"
            textSize = 13f
            typeface = loadBold()
            setTextColor(0xFFFCA5A5.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(8), dp(10), dp(8))
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnClickListener {
                android.app.AlertDialog.Builder(this@KidsActivity)
                    .setTitle("مسح علامات القراءة")
                    .setMessage("هل أنت متأكد من إزالة علامات القراءة عن جميع القصص المنتهية؟")
                    .setPositiveButton("نعم، إزالة العلامات") { _, _ ->
                        clearCompletedStories()
                        rebuildList()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }
        card.addView(clearBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        dialog.setContentView(card)
        dialog.show()
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val targetW = minOf(maxOf(dp(560), (screenW * 0.62f).toInt()), screenW - dp(40))
        val targetH = minOf(maxOf(dp(460), (screenH * 0.82f).toInt()), screenH - dp(40))
        dialog.window?.setLayout(targetW, targetH)
        dialog.setOnShowListener {
            for (c in chips) if ((c.tag as? String) == activeCat) c.requestFocus()
            focusFirst?.let { v -> v.post { try { v.requestFocus() } catch (_: Throwable) { } } }
        }
        dialog.setOnDismissListener {
            if (pickedItem) return@setOnDismissListener
            val restoreTarget = previousFocus?.takeIf { it.isAttachedToWindow && it != exitBtn && it != homeBackBtn }
                ?: otherStoriesBtn.takeIf { it.isAttachedToWindow && it.visibility == View.VISIBLE }
            restoreTarget?.post { try { restoreTarget.requestFocus() } catch (_: Throwable) { } }
        }
        handler.postDelayed({
            if (dialog.isShowing) { try { focusFirst?.requestFocus() } catch (_: Throwable) { } }
        }, 80L)
    }

    private fun turnStoryPage(targetIdx: Int, autoRead: Boolean) {
        val st = currentStory ?: return
        val safeIdx = targetIdx.coerceIn(0, (st.paragraphs.size - 1).coerceAtLeast(0))
        storyAutoReadToken++
        stopSpeechOnly()
        currentParagraphIdx = safeIdx
        saveStoryProgress()
        val st2 = currentStory
        if (st2 != null && safeIdx >= st2.paragraphs.size - 1 && st2.paragraphs.isNotEmpty()) {
            markStoryCompleted(st2.id)
        }
        renderStories()
        if (autoRead) {
            playStoryFrom(safeIdx)
        }
    }

    private fun updateStoryScenePanel(st: KidsDataEngine.KidsStory, paragraphIdx: Int) {
        val safeIdx = paragraphIdx.coerceIn(0, (st.paragraphs.size - 1).coerceAtLeast(0))
        storySceneCounterTv?.text = "صفحة ${toEastern((safeIdx + 1).toString())} / ${toEastern(st.paragraphs.size.toString())}"
        storySceneBackdropView?.setScene(st.id, st.title, st.category, safeIdx, st.paragraphs.getOrNull(safeIdx).orEmpty())
        val imgView = storySceneImgView ?: return
        val loadingChip = storySceneFallbackView
        val token = "${st.id}_$safeIdx"
        storySceneReqToken = token
        val query = st.sceneQueries.getOrNull(safeIdx).orEmpty()
        val paraText = st.paragraphs.getOrNull(safeIdx).orEmpty()

        // Direct illustrated page images (Comic-Time etc.): query is the real image URL.
        if (query.startsWith("https://") && !query.startsWith("archive_page:")) {
            loadRealPageBitmap(st, safeIdx, token, query, query, paraText, imgView, loadingChip)
            return
        }

        // Scanned Archive.org story pages: real page/n{i}_w900.jpg (allowed for religious scanned books too)
        if (query.startsWith("archive_page:")) {
            val rest = query.removePrefix("archive_page:")
            val ident = rest.substringBefore(':')
            val enc = java.net.URLEncoder.encode(ident, "UTF-8").replace("+", "%20")
            val pageUrl = "https://archive.org/download/$enc/page/n${safeIdx}_w720.jpg"
            loadRealPageBitmap(st, safeIdx, token, pageUrl, query, paraText, imgView, loadingChip)
            return
        }

        // Real illustrated page images from Bloom Library Arabic / Global Storybooks / Archive.org
        if (query.startsWith("bloom:") || query.startsWith("gsb:") || query.startsWith("archive:")) {
            val pageUrl = query.substringAfter(':')
            if (pageUrl.startsWith("https://")) {

                loadRealPageBitmap(st, safeIdx, token, pageUrl, query, paraText, imgView, loadingChip)
                return
            }
        }

        // If this is an Archive.org Islamic picture book, load real page images per page!
        val archIdent = when {
            query.startsWith("archive:") -> query.removePrefix("archive:").substringBefore(":")
            st.id.startsWith("arch_") -> st.id.removePrefix("arch_")
                .removePrefix("religious_").removePrefix("adventure_").removePrefix("educational_")
            else -> ""
        }
        val cachedPages = if (archIdent.isNotBlank()) archiveBookPagesMap[archIdent] else null
        if (archIdent.isNotBlank() && cachedPages == null) {
            loadingChip?.visibility = View.VISIBLE
            KidsDataEngine.fetchArchiveBookPageImagesAsync(archIdent) { urls ->
                handler.post {
                    archiveBookPagesMap[archIdent] = urls
                    if (!isFinishing && !isDestroyed && storySceneReqToken == token) {
                        val pageUrl = urls.getOrNull(safeIdx) ?: st.imageUrl
                        if (pageUrl.startsWith("https://")) {
                            loadRealPageBitmap(st, safeIdx, token, pageUrl, query, paraText, imgView, loadingChip)
                        } else {
                            loadingChip?.visibility = View.GONE
                        }
                    }
                }
            }
            return
        }

        val resolvedUrl = when {
            !cachedPages.isNullOrEmpty() -> cachedPages.getOrElse(safeIdx) { st.imageUrl }
            st.imageUrl.startsWith("https://") && safeIdx == 0 -> st.imageUrl
            else -> ""
        }
        // Strictly NO Wikimedia/Wikipedia random photos in Stories.
        // Religious/Prophets stories always display inside the ornate Islamic glass card with custom vector backdrop.
        if (st.category == "religious" || resolvedUrl.isBlank()) {
            imgView.setImageDrawable(null)
            imgView.alpha = 0f
            storySceneBackdropView?.visibility = View.VISIBLE
            loadingChip?.visibility = View.GONE
            return
        }
        loadRealPageBitmap(st, safeIdx, token, resolvedUrl, query, paraText, imgView, loadingChip)
    }

    private fun loadRealPageBitmap(
        st: KidsDataEngine.KidsStory,
        safeIdx: Int,
        token: String,
        directUrl: String,
        query: String,
        paraText: String,
        imgView: ImageView,
        loadingChip: LinearLayout?
    ) {
        loadingChip?.visibility = View.VISIBLE
        imgView.animate().cancel()
        KidsDataEngine.loadSceneImageAsync(
            context = this,
            directUrl = directUrl,
            sceneQuery = query,
            storyTitle = st.title,
            category = st.category,
            paragraphText = paraText,
            pageIdx = safeIdx
        ) { bmp ->
            handler.post {
                if (isFinishing || isDestroyed || storySceneReqToken != token) return@post
                if (bmp != null && !bmp.isRecycled) {
                    // Portrait illustrated pages show whole without cropping; wide art fills the whole frame.
                    imgView.scaleType = if (bmp.width < bmp.height) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
                    imgView.visibility = View.VISIBLE
                    imgView.setImageBitmap(bmp)
                    imgView.alpha = 1.0f
                    storySceneBackdropView?.visibility = View.GONE
                    loadingChip?.visibility = View.GONE
                } else {
                    imgView.setImageDrawable(null)
                    imgView.alpha = 0f
                    storySceneBackdropView?.visibility = View.VISIBLE
                    loadingChip?.visibility = View.GONE
                }
            }
        }
    }

    private fun paragraphBg(highlighted: Boolean): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dpF(16f)
        setColor(if (highlighted) 0x55FBBF24 else 0x26FFFFFF)
        setStroke(dp(if (highlighted) 2 else 1), if (highlighted) COL_GOLD else 0x33FFFFFF)
    }

    private fun onPageReadCompleted(story: KidsDataEngine.KidsStory, completedPageIdx: Int, myToken: Int) {
        if (isFinishing || isDestroyed) return
        if (myToken != storyAutoReadToken) return
        if (!isPlaying || currentSection != KidsSection.STORIES) return
        if (currentStory?.id != story.id) return
        if (storyAutoReadContinuous) {
            val nextIdx = completedPageIdx + 1
            if (nextIdx < story.paragraphs.size) {
                handler.postDelayed({
                    if (!isFinishing && !isDestroyed && myToken == storyAutoReadToken && isPlaying && currentSection == KidsSection.STORIES && currentStory?.id == story.id) {
                        playStoryFrom(nextIdx)
                    }
                }, 600L)
            } else {
                isPlaying = false
                updatePlayPauseButton()
                addStars(2, "أتممت قصة «${story.title}»!")
                renderStories()
            }
        } else {
            isPlaying = false
            updatePlayPauseButton()
            controlStatusTxt.text = "انتهت قراءة الصفحة • اضغط «التالية» أو فعّل التلقائي"
        }
    }

    private fun playStoryFrom(index: Int) {
        val st = currentStory ?: return
        val safeIdx = index.coerceIn(0, (st.paragraphs.size - 1).coerceAtLeast(0))
        val myToken = ++storyAutoReadToken
        val pageChanged = safeIdx != currentParagraphIdx
        currentParagraphIdx = safeIdx
        saveStoryProgress()
        if (pageChanged) {
            renderStories()
        } else {
            storySceneCounterTv?.text = "صفحة ${toEastern((safeIdx + 1).toString())} / ${toEastern(st.paragraphs.size.toString())}"
        }
        isPlaying = true
        updatePlayPauseButton()
        controlStatusTxt.text = "🎙 قراءة طبيعية: صفحة ${toEastern((safeIdx + 1).toString())}/${toEastern(st.paragraphs.size.toString())}"

        val text = st.paragraphs[safeIdx]
        val humanAudioUrl = st.audioUrls.getOrNull(safeIdx).orEmpty()
        // Pre-fetch next page's first sentence audio for seamless auto-flip transitions
        st.paragraphs.getOrNull(safeIdx + 1)?.let { nextPara ->
            KidsDataEngine.splitArabicIntoTtsChunks(nextPara).firstOrNull()?.let {
                KidsDataEngine.prefetchNaturalArabicTts(this, it)
            }
        }
        if (humanAudioUrl.startsWith("http")) {
            // Play the real human narrator MP3 for this page.
            try { storyHumanAudioPlayer?.release() } catch (_: Throwable) { }
            storyHumanAudioPlayer = null
            controlStatusTxt.text = "🎙 صوت الراوي: صفحة ${toEastern((safeIdx + 1).toString())}/${toEastern(st.paragraphs.size.toString())}"
            try {
                val mp = MediaPlayer()
                mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                val audioHeaders = hashMapOf<String, String>()
                audioHeaders["User-Agent"] = "Mozilla/5.0 (Linux; Android 10; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                if (humanAudioUrl.contains("comic-time.com")) audioHeaders["Referer"] = "https://comic-time.com/"
                mp.setDataSource(this@KidsActivity, android.net.Uri.parse(humanAudioUrl), audioHeaders)
                mp.setOnPreparedListener { ready ->
                    if (myToken != storyAutoReadToken) { try { ready.release() } catch (_: Throwable) { }; return@setOnPreparedListener }
                    try { ready.start() } catch (_: Throwable) { }
                }
                mp.setOnCompletionListener { finished ->
                    try { finished.release() } catch (_: Throwable) { }
                    if (storyHumanAudioPlayer === finished) storyHumanAudioPlayer = null
                    handler.post {
                        if (myToken == storyAutoReadToken && isPlaying && currentSection == KidsSection.STORIES && currentStory?.id == st.id) {
                            onPageReadCompleted(st, safeIdx, myToken)
                        }
                    }
                }
                mp.setOnErrorListener { failed, _, _ ->
                    try { failed.release() } catch (_: Throwable) { }
                    if (storyHumanAudioPlayer === failed) storyHumanAudioPlayer = null
                    handler.post {
                        if (myToken == storyAutoReadToken) speakNaturalArabicChunks(text, allowEstimatedFallback = true) { onPageReadCompleted(st, safeIdx, myToken) }
                    }
                    true
                }
                mp.prepareAsync()
                storyHumanAudioPlayer = mp
            } catch (_: Throwable) {
                speakNaturalArabicChunks(text, allowEstimatedFallback = true) { onPageReadCompleted(st, safeIdx, myToken) }
            }
        } else {
            speakNaturalArabicChunks(text, allowEstimatedFallback = true) {
                onPageReadCompleted(st, safeIdx, myToken)
            }
        }
    }

    private fun saveStoryProgress() {
        val st = currentStory ?: return
        kidsPrefs.edit()
            .putString("last_story_id", st.id)
            .putInt("last_story_para", currentParagraphIdx)
            .apply()
    }

    private fun completedStoriesKey(): String = "completed_story_ids"
    private fun completedBooksKey(): String = "completed_book_ids"
    private fun isStoryCompleted(id: String): Boolean =
        kidsPrefs.getStringSet(completedStoriesKey(), emptySet())?.contains(id) == true
    private fun isBookCompleted(id: String): Boolean =
        kidsPrefs.getStringSet(completedBooksKey(), emptySet())?.contains(id) == true
    private fun markStoryCompleted(id: String) {
        val set = (kidsPrefs.getStringSet(completedStoriesKey(), emptySet()) ?: emptySet()).toMutableSet()
        if (set.add(id)) kidsPrefs.edit().putStringSet(completedStoriesKey(), set).apply()
    }
    private fun markBookCompleted(id: String) {
        val set = (kidsPrefs.getStringSet(completedBooksKey(), emptySet()) ?: emptySet()).toMutableSet()
        if (set.add(id)) kidsPrefs.edit().putStringSet(completedBooksKey(), set).apply()
    }
    private fun clearCompletedStories() {
        kidsPrefs.edit().remove(completedStoriesKey()).apply()
    }
    private fun clearCompletedBooks() {
        kidsPrefs.edit().remove(completedBooksKey()).apply()
    }

    // ---------------------------------------------------------------------------------------------
    // 2. ARCHIVE.ORG CLASSIC ILLUSTRATED BOOKS ("اقرأ لي يا ماما") — ONE PAGE IN MEMORY ONLY
    // ---------------------------------------------------------------------------------------------
    private fun showArchiveBookPickerDialog() {
        val previousFocus = currentFocus
        var pickedBook = false
        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable().apply {
                cornerRadius = dpF(20f)
                setColor(0xF20F1C33.toInt())
                setStroke(dp(2), COL_TEAL)
            }
        }
        val titleTv = TextView(this).apply {
            text = "📚 اختيار الكتاب (0 كتاب)"
            textSize = 18f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(10))
        }
        box.addView(titleTv)
        val seriesRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
        }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        var archiveTab = "all"
        val chips = ArrayList<TextView>()
        fun tabCount(id: String): Int = when (id) {
            "all" -> archiveBooks.size
            "green" -> archiveBooks.count { it.title.contains("المكتبة الخضراء") || it.identifier.lowercase().startsWith("greenkids") }
            "kilani" -> archiveBooks.count { it.title.contains("كامل كيلاني") }
            "heritage" -> archiveBooks.count { !it.title.contains("المكتبة الخضراء") && !it.title.contains("كامل كيلاني") && !it.identifier.lowercase().startsWith("greenkids") }
            else -> archiveBooks.size
        }
        fun refreshChipLabels() {
            chips.forEach { c ->
                val id = c.tag as? String ?: return@forEach
                val lbl = when (id) {
                    "all" -> "📚 الكل"
                    "green" -> "📗 المكتبة الخضراء"
                    "kilani" -> "📘 كامل كيلاني"
                    else -> "📜 حكايات وتراث"
                }
                c.text = "$lbl (${toEastern(tabCount(id).toString())})"
            }
        }
        fun filteredArchiveBooks(): List<KidsDataEngine.ArchiveBook> = when (archiveTab) {
            "green" -> archiveBooks.filter { it.title.contains("المكتبة الخضراء") || it.identifier.lowercase().startsWith("greenkids") }
            "kilani" -> archiveBooks.filter { it.title.contains("كامل كيلاني") }
            "heritage" -> archiveBooks.filter { !it.title.contains("المكتبة الخضراء") && !it.title.contains("كامل كيلاني") && !it.identifier.lowercase().startsWith("greenkids") }
            else -> archiveBooks
        }
        fun fillBooks() {
            listCol.removeAllViews()
            titleTv.text = "📚 اختيار الكتاب (${toEastern(archiveBooks.size.toString())} كتاب)"
            refreshChipLabels()
            if (archiveBooksLoading) {
                listCol.addView(TextView(this).apply {
                    text = "⏳ جارٍ البحث في مكتبة الأطفال..."
                    textSize = 13.5f
                    setTextColor(0xFFBAE6FD.toInt())
                    setPadding(0, dp(16), 0, dp(16))
                })
                return
            }
            val shown = filteredArchiveBooks()
            if (shown.isEmpty()) {
                listCol.addView(TextView(this).apply {
                    text = "لا توجد كتب متاحة حالياً — تحقق من الإنترنت"
                    textSize = 13.5f
                    setTextColor(0xFFCBD5E1.toInt())
                    setPadding(0, dp(16), 0, dp(16))
                })
                return
            }
            shown.forEach { book ->
                val sel = archiveBook?.identifier == book.identifier
                val done = isBookCompleted(book.identifier)
                val label = "📘  ${book.title}" + if (done) "   ✅ منتهية" else ""
                val row = makeBounceBtn(label, if (done) COL_EMERALD else if (sel) COL_EMERALD else COL_TEAL, if (sel) COL_EMERALD_DEEP else COL_TEAL_DEEP) {
                    pickedBook = true
                    dlg.dismiss()
                    openArchiveBook(book)
                }
                listCol.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) })
            }
        }
        fun loadAllArchiveBooks() {
            if (archiveBooksLoading) return
            if (archiveBooks.isNotEmpty()) { fillBooks(); return }
            archiveBooks = emptyList()
            archiveBooksLoading = true
            fillBooks()
            KidsDataEngine.searchArchiveSeriesAsync("green") { books ->
                handler.post {
                    if (isFinishing || isDestroyed) return@post
                    archiveBooksLoading = false
                    archiveBooks = books
                    fillBooks()
                }
            }
        }
        listOf("all" to "📚 الكل", "green" to "📗 المكتبة الخضراء", "kilani" to "📘 كامل كيلاني", "heritage" to "📜 حكايات وتراث").forEach { (id, lbl) ->
            val chip = makeCompactChip(lbl, COL_TEAL_DEEP, archiveTab == id) {
                archiveTab = id
                chips.forEach { c -> applyBounceFocus(c, COL_TEAL_DEEP, (c.tag as? String) == archiveTab) }
                fillBooks()
            }.apply { tag = id }
            chips.add(chip)
            seriesRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
        refreshChipLabels()
        box.addView(seriesRow)
        loadAllArchiveBooks()
        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        sv.addView(listCol)
        box.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(320)))
        val clearBooksBtn = makeBounceBtn("🗑️ مسح علامات القراءة", COL_ROSE, COL_ROSE_DEEP) {
            android.app.AlertDialog.Builder(this@KidsActivity)
                .setTitle("مسح علامات القراءة")
                .setMessage("هل أنت متأكد من إزالة علامات القراءة عن جميع الكتب المنتهية؟")
                .setPositiveButton("نعم، إزالة العلامات") { _, _ ->
                    clearCompletedBooks()
                    fillBooks()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }
        box.addView(clearBooksBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        box.addView(makeBounceBtn("إغلاق", COL_ROSE, COL_ROSE_DEEP) { dlg.dismiss() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        dlg.setContentView(box)
        dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.64f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.setOnDismissListener {
            if (pickedBook) return@setOnDismissListener
            val restoreTarget = previousFocus?.takeIf { it.isAttachedToWindow && it != exitBtn && it != homeBackBtn }
                ?: prevActionBtn.takeIf { it.isAttachedToWindow && it.visibility == View.VISIBLE }
            restoreTarget?.post { try { restoreTarget.requestFocus() } catch (_: Throwable) { } }
        }
        dlg.show()
    }

    private fun isArchiveReadingMode(): Boolean =
        KidsStore.getStringSafely(KidsStore.prefs(this), KidsStore.KEY_KIDS_ARCHIVE_DISPLAY_MODE, "full") == "reading"

    private fun renderArchive() {
        contentArea.removeAllViews()
        archiveListCol = null
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        if (!isFullscreen) {
            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val pickBookBtn = makeBounceBtn("📚 اختيار الكتاب", COL_GOLD, COL_GOLD_DEEP) {
                showArchiveBookPickerDialog()
            }
            topRow.addView(pickBookBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10) })
            val zoomInBtn = makeBounceBtn("🔍+", COL_TEAL, COL_TEAL_DEEP) {
                archiveZoom = (archiveZoom * 1.25f).coerceAtMost(3.0f)
                archiveImage?.scaleX = archiveZoom
                archiveImage?.scaleY = archiveZoom
            }
            topRow.addView(zoomInBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
            val zoomOutBtn = makeBounceBtn("🔍-", COL_TEAL, COL_TEAL_DEEP) {
                archiveZoom = (archiveZoom / 1.25f).coerceAtLeast(0.5f)
                archiveImage?.scaleX = archiveZoom
                archiveImage?.scaleY = archiveZoom
            }
            topRow.addView(zoomOutBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10) })
            val bookLabel = TextView(this).apply {
                text = archiveBook?.title ?: "اضغط «اختيار الكتاب» — ◄ التالية  |  ► السابقة  |  OK ملء الشاشة"
                textSize = 13f
                typeface = loadBold()
                setTextColor(COL_EMERALD)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            topRow.addView(bookLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            root.addView(topRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        }

        val pageFrame = FrameLayout(this).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            background = GradientDrawable().apply {
                cornerRadius = dpF(if (isFullscreen) 0f else 20f)
                setColor(0xFF0A1220.toInt())
                setStroke(dp(if (isFullscreen) 0 else 2), COL_TEAL)
            }
            setOnFocusChangeListener { v, f ->
                if (!isFullscreen) {
                    (v.background as? GradientDrawable)?.setStroke(dp(if (f) 3 else 2), if (f) COL_GOLD else COL_TEAL)
                }
            }
            setOnClickListener { toggleFullscreen() }
            setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (isArchiveReadingMode()) {
                            archiveScrollView?.smoothScrollBy(0, -dp(90))
                            true
                        } else {
                            if (!isFullscreen) return@setOnKeyListener false
                            archiveZoom = (archiveZoom * 1.25f).coerceAtMost(3.0f)
                            archiveImage?.scaleX = archiveZoom
                            archiveImage?.scaleY = archiveZoom
                            true
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (isArchiveReadingMode()) {
                            archiveScrollView?.smoothScrollBy(0, dp(90))
                            true
                        } else {
                            if (!isFullscreen) return@setOnKeyListener false
                            archiveZoom = (archiveZoom / 1.25f).coerceAtLeast(0.5f)
                            archiveImage?.scaleX = archiveZoom
                            archiveImage?.scaleY = archiveZoom
                            true
                        }
                    }
                    // Arabic RTL book reading order: LEFT = next page (+1), RIGHT = previous page (-1)
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        val maxPage = (archivePageCount - 1).coerceAtLeast(archivePageIdx + 1)
                        val nextIdx = (archivePageIdx + 1).coerceAtMost(maxPage)
                        loadArchivePage(nextIdx)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        val prevIdx = (archivePageIdx - 1).coerceAtLeast(0)
                        loadArchivePage(prevIdx)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        toggleFullscreen()
                        true
                    }
                    else -> false
                }
            }
        }
        archiveScrollView = null
        val pageImg = ImageView(this).apply {
            if (isArchiveReadingMode()) {
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_START
            } else {
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            scaleX = archiveZoom
            scaleY = archiveZoom
            setPadding(dp(if (isFullscreen) 0 else 4), dp(if (isFullscreen) 0 else 4), dp(if (isFullscreen) 0 else 4), dp(if (isFullscreen) 0 else 4))
        }
        archiveImage = pageImg
        archiveImageLeft = null
        if (isArchiveReadingMode()) {
            val sv = ScrollView(this).apply {
                isVerticalScrollBarEnabled = true
                isFocusable = false
            }
            archiveScrollView = sv
            val screenW = resources.displayMetrics.widthPixels
            val imgWidth = (screenW * 0.78f).toInt()
            sv.addView(pageImg, LinearLayout.LayoutParams(imgWidth, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(8); bottomMargin = dp(8)
            })
            pageFrame.addView(sv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            val pagesRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER
            }
            pagesRow.addView(pageImg, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            pageFrame.addView(pagesRow, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        val statusTv = TextView(this).apply {
            text = if (archiveBook == null) "اضغط «اختيار الكتاب» لبدء القراءة المصوّرة" else "جارٍ تحميل الصفحة..."
            textSize = 16f
            typeface = loadBold()
            setTextColor(0xFFBAE6FD.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        archiveStatusTv = statusTv
        pageFrame.addView(statusTv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val pageTv = TextView(this).apply {
            text = ""
            textSize = 12.5f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            background = pillBg(0xCC0F172A.toInt(), COL_GOLD, 1)
            visibility = if (isFullscreen) View.GONE else View.GONE
        }
        archivePageTv = pageTv
        pageFrame.addView(pageTv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(10) })

        root.addView(pageFrame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        if (archiveBooks.isEmpty()) loadArchiveSeries(archiveSeries)
        val current = archiveBook
        if (current != null) {
            if (!isFullscreen) pageTv.visibility = View.VISIBLE
            pageTv.text = "صفحة ${toEastern((archivePageIdx + 1).toString())}" +
                if (archivePageCount > 0) " / ${toEastern(archivePageCount.toString())}" else ""
            val shownKey = archiveCacheKey(current.identifier, archivePageIdx)
            if (archiveImage?.drawable == null || archiveShownPageKey != shownKey) {
                loadArchivePage(archivePageIdx)
            }
        }
        pageFrame.post { pageFrame.requestFocus() }
    }

    private fun populateArchiveBookList() {
        val listCol = archiveListCol ?: return
        listCol.removeAllViews()
        if (archiveBooksLoading) {
            listCol.addView(TextView(this).apply {
                text = "⏳ جارٍ تحميل الكتب المصورة من أرشيف الإنترنت..."
                textSize = 13f
                typeface = loadBold()
                setTextColor(0xFFBAE6FD.toInt())
                gravity = Gravity.CENTER
                setPadding(0, dp(18), 0, dp(18))
            })
            return
        }
        if (archiveBooks.isEmpty()) {
            listCol.addView(TextView(this).apply {
                text = "لا توجد كتب ظاهرة الآن — تحقق من الإنترنت"
                textSize = 13f
                setTextColor(0xFFCBD5E1.toInt())
                gravity = Gravity.CENTER
                setPadding(0, dp(18), 0, dp(18))
            })
        }
        archiveBooks.forEach { book ->
            val sel = archiveBook?.identifier == book.identifier
            val row = TextView(this).apply {
                text = "📘  ${book.title}"
                textSize = 13f
                typeface = loadBold()
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.WHITE)
                setPadding(dp(12), dp(9), dp(12), dp(9))
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                applyBounceFocus(this, if (sel) COL_TEAL_DEEP else 0xFF1F3654.toInt(), selected = sel)
                setOnClickListener { openArchiveBook(book) }
            }
            listCol.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) })
        }
    }

    private fun loadArchiveSeries(series: String) {
        archiveBooksLoading = true
        populateArchiveBookList()
        controlStatusTxt.text = "جارٍ جلب كتب المكتبة المصورة..."
        KidsDataEngine.searchArchiveSeriesAsync(series) { books ->
            handler.post {
                if (isFinishing || isDestroyed || archiveSeries != series) return@post
                archiveBooksLoading = false
                archiveBooks = books
                populateArchiveBookList()
                if (archiveBook == null && books.isNotEmpty() && currentSection == KidsSection.ARCHIVE) {
                    openArchiveBook(books.first())
                } else {
                    controlStatusTxt.text = "اختر كتاباً من القائمة واقلب الصفحات بالريموت"
                }
            }
        }
    }

    private fun openArchiveBook(book: KidsDataEngine.ArchiveBook, startPage: Int = 0) {
        archiveBook = book
        archiveZoom = 1.0f
        archivePageIdx = startPage.coerceAtLeast(0)
        archivePageCount = 0
        archiveShownPageKey = ""
        archivePinnedKey = ""
        archivePinnedBitmap = null
        kidsPrefs.edit().putString("last_archive_id", book.identifier).putInt("last_archive_page", archivePageIdx).apply()
        populateArchiveBookList()
        controlStatusTxt.text = "📖 ${book.title}"
        archivePageTv?.visibility = View.VISIBLE
        archivePageTv?.text = "صفحة ${toEastern((archivePageIdx + 1).toString())}"
        archiveImage?.setImageDrawable(null)
        archiveStatusTv?.text = "جارٍ تحميل الصفحة..."
        archiveStatusTv?.visibility = View.VISIBLE
        // Start loading page 0 immediately in parallel with fetching the real scandata page count.
        loadArchivePage(archivePageIdx)
        val bookId = book.identifier
        KidsDataEngine.fetchArchivePageCountAsync(bookId) { count ->
            handler.post {
                if (isFinishing || isDestroyed || archiveBook?.identifier != bookId) return@post
                if (count > 0) archivePageCount = count
                val lbl = "صفحة ${toEastern((archivePageIdx + 1).toString())}" +
                    if (archivePageCount > 0) " / ${toEastern(archivePageCount.toString())}" else ""
                archivePageTv?.text = lbl
            }
        }
    }

    private fun archiveCacheKey(bookId: String, pageIdx: Int): String = "${bookId}#$pageIdx"

    private fun archiveCachePut(key: String, bmp: Bitmap) {
        try { archiveBitmapCache.put(key, bmp) } catch (_: Throwable) { }
        val pk = archivePinnedKey
        val pb = archivePinnedBitmap
        if (pk.isNotEmpty() && pb != null && !pb.isRecycled && archiveBitmapCache.get(pk) == null) {
            try { archiveBitmapCache.put(pk, pb) } catch (_: Throwable) { }
        }
    }

    private fun archivePin(key: String, bmp: Bitmap) {
        archivePinnedKey = key
        archivePinnedBitmap = bmp
        archiveCachePut(key, bmp)
    }

    private fun preloadArchiveNeighbor(bookId: String, pageIdx: Int) {
        if (pageIdx < 0) return
        if (archivePageCount > 0 && pageIdx >= archivePageCount) return
        val key = archiveCacheKey(bookId, pageIdx)
        val cached = archiveBitmapCache.get(key)
        if (cached != null && !cached.isRecycled) return
        if (!archivePreloadingKeys.add(key)) return
        KidsDataEngine.loadArchiveBookPageAsync(this, bookId, pageIdx) { bmp ->
            archivePreloadingKeys.remove(key)
            if (bmp != null && !bmp.isRecycled) archiveCachePut(key, bmp)
        }
    }

    private fun loadArchivePage(pageIdx: Int) {
        val book = archiveBook ?: return
        val safeIdx = pageIdx.coerceAtLeast(0)
        val token = ++archivePageToken
        archivePageIdx = safeIdx
        kidsPrefs.edit().putInt("last_archive_page", archivePageIdx).apply()
        val bookNow = archiveBook
        if (bookNow != null && archivePageCount > 0 && safeIdx >= archivePageCount - 1) {
            markBookCompleted(bookNow.identifier)
        }
        archivePageTv?.text = "صفحة ${toEastern((archivePageIdx + 1).toString())}" +
            if (archivePageCount > 0) " / ${toEastern(archivePageCount.toString())}" else ""

        // Instant 0ms flip if already in the 32MB memory LRU cache.
        val key = archiveCacheKey(book.identifier, safeIdx)
        val cached = archiveBitmapCache.get(key)
        if (cached != null && !cached.isRecycled) {
            archivePageLoading = false
            archiveShownPageKey = key
            archivePin(key, cached)
            archiveImage?.setImageBitmap(cached)
            archiveImage?.scaleX = archiveZoom
            archiveImage?.scaleY = archiveZoom
            archiveImage?.pivotX = (archiveImage?.width ?: 0) / 2f
            archiveImage?.pivotY = (archiveImage?.height ?: 0) / 2f
            archiveStatusTv?.visibility = View.GONE
            preloadArchiveNeighbor(book.identifier, safeIdx + 1)
            preloadArchiveNeighbor(book.identifier, safeIdx + 2)
            preloadArchiveNeighbor(book.identifier, safeIdx + 3)
            preloadArchiveNeighbor(book.identifier, safeIdx + 4)
            preloadArchiveNeighbor(book.identifier, safeIdx + 5)
            return
        }

        archivePageLoading = true
        val hasOldImage = archiveImage?.drawable != null && archiveShownPageKey.isNotEmpty()
        if (hasOldImage) {
            archiveStatusTv?.visibility = View.GONE
        } else {
            archiveStatusTv?.text = "جارٍ تحميل الصفحة..."
            archiveStatusTv?.visibility = View.VISIBLE
        }
        KidsDataEngine.loadArchiveBookPageAsync(this, book.identifier, safeIdx) { bmp ->
            handler.post {
                if (bmp != null && !bmp.isRecycled) archiveCachePut(key, bmp)
                if (isFinishing || isDestroyed || token != archivePageToken || archiveBook?.identifier != book.identifier) return@post
                archivePageLoading = false
                if (bmp != null && !bmp.isRecycled) {
                    archiveShownPageKey = key
                    archivePin(key, bmp)
                    archiveImage?.setImageBitmap(bmp)
                    archiveImage?.scaleX = archiveZoom
                    archiveImage?.scaleY = archiveZoom
                    archiveStatusTv?.visibility = View.GONE
                    preloadArchiveNeighbor(book.identifier, safeIdx + 1)
                    preloadArchiveNeighbor(book.identifier, safeIdx + 2)
                    preloadArchiveNeighbor(book.identifier, safeIdx + 3)
                    preloadArchiveNeighbor(book.identifier, safeIdx + 4)
                    preloadArchiveNeighbor(book.identifier, safeIdx + 5)
                } else if (!hasOldImage) {
                    archiveStatusTv?.text = "تعذّر تحميل هذه الصفحة — جرّب التالية"
                    archiveStatusTv?.visibility = View.VISIBLE
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 3. INTERACTIVE LEARNING (8 Rich Tabs + Voice Pronunciation + Real Animal Sounds)
    // ---------------------------------------------------------------------------------------------
    private fun activeLearnList(): List<LearnItem> = when (learnTab) {
        "numbers" -> arabicNumbers
        "colors" -> colorsAndShapes
        "animals" -> animalLearnList
        "fruits" -> fruitLearnList
        "vegetables" -> vegLearnList
        "foods" -> foodLearnList
        "body" -> bodyLearnList
        "space" -> spaceLearnList
        "transport" -> transportLearnList
        "jobs" -> jobsLearnList
        "landmarks" -> landmarkLearnList
        "insects" -> insectLearnList
        "birds" -> birdLearnList
        "sea" -> seaLearnList
        "household" -> householdLearnList
        "school" -> schoolLearnList
        "islam" -> islamLearnList
        else -> arabicLetters
    }

    private fun speakLearnCard(idx: Int, item: LearnItem) {
        if (learnTab == "animals") {
            playAnimalCardAudio(idx, item)
        } else {
            speakArabic("${item.name}. ${item.example}")
        }
    }

    private fun playAnimalSoundFileNow(entry: KidsDataEngine.AnimalLearnEntry, mySfxGen: Int) {
        if (entry.soundUrls.isEmpty()) return
        KidsDataEngine.fetchAnimalSoundFileAsync(this, entry.id, entry.soundUrls, searchQuery = entry.id) { sfxFile ->
            runOnUiThread {
                if (isFinishing || isDestroyed || currentSection != KidsSection.LEARNING || learnTab != "animals" || mySfxGen != animalSfxGen) {
                    return@runOnUiThread
                }
                if (sfxFile == null || !sfxFile.exists()) {
                    controlStatusTxt.text = "${entry.emoji} ${entry.name} — ${entry.sound}"
                    return@runOnUiThread
                }
                try {
                    try { animalSfxPlayer?.stop() } catch (_: Throwable) { }
                    try { animalSfxPlayer?.release() } catch (_: Throwable) { }
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(sfxFile.absolutePath)
                        setOnPreparedListener { ready ->
                            if (mySfxGen != animalSfxGen) {
                                try { ready.release() } catch (_: Throwable) { }
                                return@setOnPreparedListener
                            }
                            try { ready.start() } catch (_: Throwable) { }
                            controlStatusTxt.text = "🔊 صوت ${entry.name} الحقيقي!"
                        }
                        setOnCompletionListener { finished ->
                            try { finished.release() } catch (_: Throwable) { }
                            if (animalSfxPlayer === finished) animalSfxPlayer = null
                        }
                        setOnErrorListener { failed, _, _ ->
                            try { failed.release() } catch (_: Throwable) { }
                            if (animalSfxPlayer === failed) animalSfxPlayer = null
                            true
                        }
                        prepareAsync()
                    }
                    animalSfxPlayer = mp
                } catch (_: Throwable) {
                    controlStatusTxt.text = "${entry.emoji} ${entry.name} — ${entry.sound}"
                }
            }
        }
    }

    private fun playAnimalCardAudio(idx: Int, item: LearnItem) {
        val entry = KidsDataEngine.animalLearningItems.getOrNull(idx)
        if (entry == null || entry.soundUrls.isEmpty()) {
            speakArabic("${item.name}. ${item.example}")
            return
        }
        stopSpeechOnly()
        val mySfxGen = animalSfxGen
        val triggered = java.util.concurrent.atomic.AtomicBoolean(false)
        val triggerRealSound = {
            if (triggered.compareAndSet(false, true)) {
                if (animalSoundPoolIds.containsKey(entry.id)) {
                    playAnimalSoundPool(entry.id)
                    controlStatusTxt.text = "🔊 صوت ${entry.name} (0ms)!"
                } else {
                    playAnimalSoundFileNow(entry, mySfxGen)
                }
            }
        }
        controlStatusTxt.text = "${entry.emoji} ${entry.name} — ${entry.sound} (جارٍ تشغيل الصوت الحقيقي...)"
        // Speak the animal name first, then immediately play its real MP3 sound effect.
        speakNaturalArabicChunks(entry.name) {
            runOnUiThread { triggerRealSound() }
        }
        // 900ms fallback timer guarantees the real animal sound plays even if TTS onDone stalls!
        handler.postDelayed({
            if (!isFinishing && !isDestroyed && currentSection == KidsSection.LEARNING && learnTab == "animals" && mySfxGen == animalSfxGen) {
                triggerRealSound()
            }
        }, 900L)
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
            listOf(
                "letters" to "أ — ي الحروف",
                "numbers" to "١ — ٢٠ الأرقام",
                "colors" to "🎨 الألوان والأشكال",
                "animals" to "🦁 الحيوانات وأصواتها",
                "fruits" to "🍎 الفواكه",
                "vegetables" to "🥕 الخضروات",
                "foods" to "🍞 الأطعمة",
                "body" to "🧠 أعضاء الجسم",
                "space" to "🪐 الفضاء",
                "transport" to "🚗 وسائل النقل",
                "jobs" to "🩺 المهن",
                "landmarks" to "🕌 المعالم",
                "insects" to "🐛 الحشرات",
                "birds" to "🦅 الطيور",
                "sea" to "🌊 عالم البحار",
                "household" to "🏠 أدوات المنزل",
                "school" to "📚 أدوات المدرسة",
                "islam" to "🤲 الوضوء والصلاة"
            ).forEach { (id, lbl) ->
                val chip = makeCompactChip(lbl, COL_EMERALD_DEEP, learnTab == id) {
                    stopSpeechOnly()
                    learnTab = id
                    learnIndex = 0
                    kidsPrefs.edit().putString("last_learn_tab", id).putInt("last_learn_idx", 0).apply()
                    renderLearning()
                }
                chip.setSingleLine(true)
                chip.ellipsize = null
                tabs.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
            }
            val tabsHs = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            tabsHs.addView(tabs)
            root.addView(tabsHs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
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
                intArrayOf(selItem.color, KidsRes.mixColor(selItem.color, Color.BLACK, 0.28f))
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
        val iconIv = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
        }
        val mediaFrame = FrameLayout(this).apply {
            addView(glyphTv, FrameLayout.LayoutParams(dp(if (isFullscreen) 140 else 120), dp(if (isFullscreen) 120 else 108)).apply { gravity = Gravity.CENTER })
            addView(iconIv, FrameLayout.LayoutParams(dp(if (isFullscreen) 144 else 120), dp(if (isFullscreen) 144 else 120)).apply { gravity = Gravity.CENTER })
        }
        var spotlightName = selItem.name
        fun refreshSpotlightPhoto(item: LearnItem) {
            spotlightName = item.name
            iconIv.visibility = View.GONE
            glyphTv.visibility = View.VISIBLE
            glyphTv.text = item.glyph
            // Exclusively use Twemoji / OpenMoji cartoon PNGs (NO Wikimedia/Wikipedia photos!)
            val glyphWanted = item.glyph
            val tabAtIconReq = learnTab
            try {
                KidsDataEngine.loadCardIconAsync(this, glyphWanted) { bmp ->
                    handler.post {
                        if (isFinishing || isDestroyed || learnTab != tabAtIconReq || spotlightName != item.name) return@post
                        if (bmp != null && !bmp.isRecycled) {
                            iconIv.setImageBitmap(bmp)
                            iconIv.visibility = View.VISIBLE
                            glyphTv.visibility = View.GONE
                        }
                    }
                }
            } catch (_: Throwable) { }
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
        bigCard.addView(mediaFrame)
        bigCard.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (learnTab == "animals") {
            val listenAnimalBtn = makeBounceBtn("🔊 اسمع صوته", COL_GOLD, COL_GOLD_DEEP) {
                val entry = KidsDataEngine.animalLearningItems.getOrNull(learnIndex)
                if (entry != null && entry.soundUrls.isNotEmpty()) {
                    stopSpeechOnly()
                    val mySfxGen = animalSfxGen
                    controlStatusTxt.text = "🔊 جارٍ تشغيل صوت ${entry.name} الحقيقي..."
                    playAnimalSoundFileNow(entry, mySfxGen)
                } else {
                    val cur = list.getOrNull(learnIndex) ?: selItem
                    speakArabic("${cur.name}. ${cur.example}")
                }
            }.apply {
                setTextColor(0xFF1F1600.toInt())
                textSize = 14f
                setPadding(dp(18), dp(10), dp(18), dp(10))
                maxLines = 1
            }
            bigCard.addView(listenAnimalBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(12)
            })
        }
        root.addView(bigCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, if (isFullscreen) ViewGroup.LayoutParams.MATCH_PARENT else dp(126)).apply { bottomMargin = dp(10) })
        if (!isFullscreen) refreshSpotlightPhoto(selItem)

        if (!isFullscreen) {
            val isRichCardTab = learnTab in richLearnTabs
            val cols = when (learnTab) {
                "colors" -> 5
                "animals", "fruits", "vegetables", "foods", "body", "space", "transport", "jobs", "landmarks" -> 4
                else -> 7
            }
            val grid = GridLayout(this).apply {
                columnCount = cols
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                clipChildren = false
                clipToPadding = false
            }
            list.forEachIndexed { idx, item ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    val bgIdle = GradientDrawable().apply {
                        cornerRadius = dpF(16f)
                        setColor(if (idx == learnIndex) item.color else KidsRes.withAlpha(item.color, 0.34f))
                        setStroke(dp(if (idx == learnIndex) 3f else 1.5f), if (idx == learnIndex) Color.WHITE else item.color)
                    }
                    val bgFoc = GradientDrawable().apply {
                        cornerRadius = dpF(16f)
                        setColor(item.color)
                        setStroke(dp(3.5f), Color.WHITE)
                    }
                    background = bgIdle
                    setOnFocusChangeListener { v, f ->
                        v.background = if (f) bgFoc else bgIdle
                        bounceView(v, if (f) 1.07f else 1.0f)
                        if (f) {
                            learnIndex = idx
                            kidsPrefs.edit().putString("last_learn_tab", learnTab).putInt("last_learn_idx", idx).apply()
                            glyphTv.text = item.glyph
                            nameTv.text = "${item.emoji}   ${item.name}"
                            exTv.text = item.example
                            refreshSpotlightPhoto(item)
                            bigCard.background = GradientDrawable(
                                GradientDrawable.Orientation.TL_BR,
                                intArrayOf(item.color, KidsRes.mixColor(item.color, Color.BLACK, 0.28f))
                            ).apply { cornerRadius = dpF(24f); setStroke(dp(3), Color.WHITE) }
                            controlStatusTxt.text = "${item.name} — ${item.example}"
                            speakLearnCard(idx, item)
                        }
                    }
                    setOnClickListener {
                        learnIndex = idx
                        speakLearnCard(idx, item)
                        bounceView(bigCard, 1.04f)
                        handler.postDelayed({ bounceView(bigCard, 1.0f) }, 220L)
                    }
                }
                val tileGlyph = TextView(this).apply {
                    text = item.glyph
                    textSize = if (isRichCardTab) 28f else 24f
                    typeface = loadBold()
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                }
                val tileIcon = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    visibility = View.GONE
                }
                val tileGlyphFrame = FrameLayout(this).apply {
                    addView(tileGlyph, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply { gravity = Gravity.CENTER })
                    addView(tileIcon, FrameLayout.LayoutParams(dp(if (isRichCardTab) 40 else 34), dp(if (isRichCardTab) 40 else 34)).apply { gravity = Gravity.CENTER })
                }
                tile.addView(tileGlyphFrame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (isRichCardTab) 42 else 34)))
                try {
                    KidsDataEngine.loadCardIconAsync(this, item.glyph) { bmp ->
                        handler.post {
                            if (!isFinishing && !isDestroyed && bmp != null && !bmp.isRecycled) {
                                tileIcon.setImageBitmap(bmp)
                                tileIcon.visibility = View.VISIBLE
                                tileGlyph.visibility = View.GONE
                            }
                        }
                    }
                } catch (_: Throwable) { }
                tile.addView(TextView(this).apply {
                    text = item.name
                    textSize = if (isRichCardTab) 12.5f else 10.5f
                    typeface = if (isRichCardTab) loadBold() else Typeface.DEFAULT
                    setTextColor(0xF5FFFFFF.toInt())
                    maxLines = if (isRichCardTab) 2 else 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                })
                val lp = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(if (isRichCardTab) 90 else 66)
                    columnSpec = GridLayout.spec(idx % cols, 1f)
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                grid.addView(tile, lp)
            }
            val sv = ScrollView(this).apply {
                isVerticalScrollBarEnabled = false
                clipChildren = false
                clipToPadding = false
                setPadding(dp(4), dp(4), dp(4), dp(16))
            }
            sv.addView(grid)
            root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            controlStatusTxt.text = if (learnTab == "animals") {
                "قف على أي حيوان بالريموت لسماع اسمه ثم صوته الحقيقي!"
            } else {
                "قف على أي بطاقة بالريموت لسماع نطقها وشرحها فوراً"
            }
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
                speakLearnCard(learnIndex, item)
                controlStatusTxt.text = "جولة تلقائية: ${item.name}"
                handler.postDelayed(this, if (learnTab == "animals") 4800L else 3200L)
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
        // Full-width Mushaf page (no static surah sidebar — surah picker lives in a glass dialog).
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val pane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(12))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x991E1B4B.toInt(), 0x80111936.toInt())).apply {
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
            text = "📖 ${currentSurah.name} • الشيخ المنشاوي المعلم"
            textSize = 16.5f
            typeface = loadBold()
            setTextColor(COL_GOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        hdr.addView(makeBounceBtn("📚 اختيار السورة", COL_GOLD_DEEP, 0xFF92400E.toInt()) {
            showSurahPickerDialog()
        }.apply { textSize = 12f; setPadding(dp(12), dp(6), dp(12), dp(6)) })
        hdr.addView(View(this), LinearLayout.LayoutParams(dp(6), 1))
        hdr.addView(makeBounceBtn(if (quranMemorizeQuizMode) "📖 عرض السورة" else "🧠 اختبار الحفظ", COL_EMERALD, COL_EMERALD_DEEP) {
            quranMemorizeQuizMode = !quranMemorizeQuizMode
            renderQuran()
        })
        hdr.addView(View(this), LinearLayout.LayoutParams(dp(6), 1))
        val repLbl = when (repeatAyahMode) {
            3 -> "🔁 ٣ مرات"
            0 -> "🔁 مستمر"
            else -> "▶ مرة"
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

        val sv = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            clipChildren = false
            clipToPadding = false
            setPadding(dp(8), dp(6), dp(8), dp(10))
        }
        quranScroll = sv
        val ayahsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        if (currentSurahAyahs.isEmpty()) {
            loadSurahAndDisplay(currentSurah, startAyahIdx = currentAyahIdx, autoPlay = false)
            renderQuranCardBrightly()
            return
        } else if (quranMemorizeQuizMode && currentSurahAyahs.size >= 2) {
            val askIdx = rng.nextInt(currentSurahAyahs.size - 1)
            val promptAyah = currentSurahAyahs[askIdx]
            val rightNext = currentSurahAyahs[askIdx + 1]
            val wrongPool = currentSurahAyahs.filterIndexed { i, _ -> i != askIdx + 1 && i != askIdx }.shuffled(rng).take(2)
            val opts = (listOf(rightNext) + wrongPool).shuffled(rng)
            ayahsCol.addView(TextView(this).apply {
                text = "ما هي الآية التالية مباشرةً؟\n\n«$promptAyah»"
                textSize = 23f
                typeface = loadArabicReaderFont()
                gravity = Gravity.CENTER
                alpha = 1.0f
                setTextColor(COL_GOLD)
                setPadding(dp(16), dp(20), dp(16), dp(18))
            })
            val fbTv = TextView(this).apply {
                textSize = 17f; typeface = loadBold(); gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(8))
            }
            opts.forEach { opt ->
                val btn = makeBounceBtn(opt, COL_TEAL, COL_TEAL_DEEP) {
                    if (opt == rightNext) {
                        addStars(2, "ممتاز! إجابة صحيحة في حفظ ${currentSurah.name}")
                        handler.postDelayed({ if (quranMemorizeQuizMode && currentSection == KidsSection.QURAN) renderQuran() }, 1000L)
                    } else {
                        fbTv.text = "💡 حاول مرة أخرى — الآية الصحيحة: $rightNext"
                        fbTv.setTextColor(COL_GOLD)
                    }
                }
                ayahsCol.addView(btn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
            }
            ayahsCol.addView(fbTv)
        } else {
            // LUXURIOUS CONNECTED MUSHAF PAGE: continuous RTL flow, white Othmani/Amiri text,
            // golden ornate ayah numbers ﴿١﴾ ﴿٢﴾, each ayah focusable by D-Pad.
            val mushafFrame = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(20), dp(16), dp(20), dp(20))
                background = GradientDrawable().apply {
                    cornerRadius = dpF(20f)
                    setColor(0x66140F33.toInt())
                    setStroke(dp(3f), 0xFFFFD54F.toInt())
                }
            }
            val flow = MushafFlowLayout(this).apply {
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            currentSurahAyahs.forEachIndexed { idx, txt ->
                val dispNum = toEastern((if (currentSurah.startAyah > 1) currentSurah.startAyah + idx else idx + 1).toString())
                val rawVerse = "$txt ﴿$dispNum﴾"
                val spanVerse = android.text.SpannableStringBuilder(rawVerse).apply {
                    val mStart = rawVerse.lastIndexOf('﴿')
                    if (mStart >= 0) {
                        setSpan(
                            android.text.style.ForegroundColorSpan(0xFFFFD54F.toInt()),
                            mStart,
                            rawVerse.length,
                            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                }
                val tv = TextView(this).apply {
                    text = spanVerse
                    textSize = if (isFullscreen) 32f else 26f
                    typeface = loadArabicReaderFont()
                    gravity = Gravity.CENTER
                    setLineSpacing(dpF(9f), 1.35f)
                    setTextColor(Color.WHITE)
                    alpha = 1.0f
                    setShadowLayer(4f, 0f, 1.5f, 0xCC000000.toInt())
                    setPadding(dp(6), dp(4), dp(6), dp(4))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    background = quranAyahBg(isCurrent = idx == currentAyahIdx, isFocused = false)
                    setOnFocusChangeListener { v, f ->
                        val tView = v as TextView
                        tView.background = quranAyahBg(isCurrent = idx == currentAyahIdx, isFocused = f)
                        tView.setTextColor(Color.WHITE)
                        v.animate().cancel()
                        v.animate()
                            .scaleX(if (f) 1.03f else 1.0f)
                            .scaleY(if (f) 1.03f else 1.0f)
                            .setDuration(if (f) 170L else 120L)
                            .setInterpolator(if (f) OvershootInterpolator(1.3f) else DecelerateInterpolator())
                            .start()
                        if (f) scrollToQuranAyah(v)
                    }
                    setOnClickListener { playQuranAyah(idx) }
                }
                quranAyahViews.add(tv)
                flow.addView(tv, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            mushafFrame.addView(flow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            ayahsCol.addView(mushafFrame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        sv.addView(ayahsCol)
        pane.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(8) })
        root.addView(pane, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        renderQuranCardBrightly()
    }

    /** Forces the Quran card text to bright white (#FFFFFF) with golden ayah numbers (#FBBF24) and alpha 1.0f. */
    private fun renderQuranCardBrightly() {
        try {
            quranAyahViews.forEach { tv ->
                tv.setTextColor(Color.WHITE)
                tv.alpha = 1.0f
                val txt = tv.text
                if (txt is android.text.Spannable) {
                    val raw = txt.toString()
                    val mStart = raw.lastIndexOf('﴿')
                    if (mStart >= 0) {
                        txt.setSpan(
                            android.text.style.ForegroundColorSpan(0xFFFFD54F.toInt()),
                            mStart,
                            raw.length,
                            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                }
            }
        } catch (_: Throwable) { }
    }

    /** Scrolls the Quran page so the given ayah view stays visible while reading/focusing. */
    private fun scrollToQuranAyah(v: View) {
        try {
            val sv = quranScroll ?: return
            var y = v.top
            var p = v.parent
            while (p is View && p !== sv) {
                val pv: View = p
                y += pv.top
                p = pv.parent
            }
            sv.smoothScrollTo(0, (y - dp(64)).coerceAtLeast(0))
        } catch (_: Throwable) { }
    }

    /** Large glassy surah picker (Juz Amma + Juz Tabarak + Al-Fatihah & Ayat al-Kursi); closes at once. */
    private fun showSurahPickerDialog() {
        val previousFocus = currentFocus
        var pickedSurah = false
        val dialog = Dialog(this).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xF21B1746.toInt(), 0xF20B1220.toInt())
            ).apply {
                cornerRadius = dpF(24f)
                setStroke(dp(2.5f), COL_GOLD)
            }
        }
        card.addView(TextView(this).apply {
            text = "📖 اختيار السورة"
            textSize = 20f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        })
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        sv.addView(listCol)
        var focusFirst: View? = null
        var activeJuz = quranJuzFilter
        val juzRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val chips = ArrayList<TextView>()
        fun rebuildList() {
            listCol.removeAllViews()
            focusFirst = null
            val shown = quranList.filter { activeJuz == 0 || it.juz == activeJuz }
            shown.forEach { s ->
                val sel = s.number == currentSurah.number
                val tv = TextView(this).apply {
                    text = "📖  ${s.name}"
                    textSize = 15f
                    typeface = loadBold()
                    setTextColor(Color.WHITE)
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    applyBounceFocus(this, if (sel) COL_PURPLE_DEEP else 0xFF282452.toInt(), selected = sel)
                    setOnClickListener {
                        pickedSurah = true
                        quranMemorizeQuizMode = false
                        quranJuzFilter = activeJuz
                        dialog.dismiss()
                        loadSurahAndDisplay(s, startAyahIdx = 0, autoPlay = true)
                    }
                }
                listCol.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })
                if (focusFirst == null) focusFirst = tv
            }
        }
        listOf(0 to "الكل", 30 to "جزء عمّ", 29 to "جزء تبارك").forEach { (jNum, lbl) ->
            val chip = makeCompactChip(lbl, COL_PURPLE_DEEP, jNum == activeJuz) {
                activeJuz = jNum
                chips.forEach { c -> applyBounceFocus(c, COL_PURPLE_DEEP, (c.tag as? Int) == activeJuz) }
                rebuildList()
                focusFirst?.let { v -> v.post { try { v.requestFocus() } catch (_: Throwable) { } } }
            }.apply { tag = jNum }
            chips.add(chip)
            juzRow.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        }
        card.addView(juzRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        rebuildList()
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        dialog.setContentView(card)
        dialog.show()
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val targetW = minOf(maxOf(dp(560), (screenW * 0.62f).toInt()), screenW - dp(40))
        val targetH = minOf(maxOf(dp(460), (screenH * 0.82f).toInt()), screenH - dp(40))
        dialog.window?.setLayout(targetW, targetH)
        dialog.setOnDismissListener {
            if (pickedSurah) return@setOnDismissListener
            val restoreTarget = previousFocus?.takeIf { it.isAttachedToWindow && it != exitBtn && it != homeBackBtn }
                ?: prevActionBtn.takeIf { it.isAttachedToWindow && it.visibility == View.VISIBLE }
            restoreTarget?.post { try { restoreTarget.requestFocus() } catch (_: Throwable) { } }
        }
        handler.postDelayed({
            if (dialog.isShowing) { try { focusFirst?.requestFocus() } catch (_: Throwable) { } }
        }, 80L)
    }

    private fun loadSurahAndDisplay(info: KidsDataEngine.SurahInfo, startAyahIdx: Int, autoPlay: Boolean) {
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
        renderQuranCardBrightly()
        if (currentSurahAyahs.isNotEmpty()) {
            controlStatusTxt.text = "📖 ${info.name} • ${toEastern(currentSurahAyahs.size.toString())} آية"
        }
        if (currentSurahAyahs.isNotEmpty() && autoPlay) {
            playQuranAyah(currentAyahIdx)
        }
        if (cached.isNullOrBlank()) {
            if (currentSurahAyahs.isNotEmpty()) {
                controlStatusTxt.text = "📖 ${info.name} • ${toEastern(currentSurahAyahs.size.toString())} آية"
            }
            executor.execute {
                val fetched = fetchSurahAyahsOnline(info)
                if (fetched.isNotEmpty()) {
                    kidsPrefs.edit().putString(cacheKey, JSONArray(fetched).toString()).apply()
                    handler.post {
                        if (!isFinishing && !isDestroyed && currentSection == KidsSection.QURAN && currentSurah.number == info.number) {
                            currentSurahAyahs = fetched
                            renderQuran()
                            renderQuranCardBrightly()
                            controlStatusTxt.text = "📖 ${info.name} • ${toEastern(currentSurahAyahs.size.toString())} آية"
                            if (autoPlay && !isPlaying) playQuranAyah(currentAyahIdx)
                        }
                    }
                }
            }
        }
    }

    private fun fetchSurahAyahsOnline(info: KidsDataEngine.SurahInfo): List<String> {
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

    private fun quranAyahBg(isCurrent: Boolean, isFocused: Boolean): GradientDrawable = when {
        // Warm golden glow (#FBBF24) marks the focused or currently recited ayah on the Mushaf page.
        isFocused -> GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(0xB3FBBF24.toInt(), 0x80FDE68A.toInt())
        ).apply {
            cornerRadius = dpF(14f)
            setStroke(dp(3f), Color.WHITE)
        }
        isCurrent -> GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(0x80FBBF24.toInt(), 0x4DFDE68A.toInt())
        ).apply {
            cornerRadius = dpF(14f)
            setStroke(dp(2.5f), 0xFFFFE066.toInt())
        }
        else -> GradientDrawable().apply {
            cornerRadius = dpF(12f)
            setColor(Color.TRANSPARENT)
            setStroke(dp(0.5f), 0x22FFFFFF)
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
            val isCurr = i == safeIdx
            tv.background = quranAyahBg(isCurrent = isCurr, isFocused = tv.hasFocus())
            tv.setTextColor(if (isCurr || tv.hasFocus()) 0xFFFFFBEB.toInt() else Color.WHITE)
            if (isCurr) scrollToQuranAyah(tv)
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
    // 5. TV D-PAD MINI-GAMES (4 Games: Memory Themes, Quiz Categories, Find Filter, Missing Letter)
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
        gameTabs.forEach { (id, lbl) ->
            val b = makeCompactChip(lbl, COL_ROSE_DEEP, activeGameTab == id) {
                activeGameTab = id
                renderGames()
            }
            tabs.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
        val tabHs = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        tabHs.addView(tabs)
        root.addView(tabHs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })

        val stage = FrameLayout(this).apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xD91A2246.toInt(), 0xD9121B32.toInt())).apply {
                cornerRadius = dpF(22f)
                setStroke(dp(2), 0x88FB7185.toInt())
            }
        }
        when (activeGameTab) {
            "quiz" -> renderQuizGame(stage)
            "find" -> renderFindGame(stage)
            "missing" -> renderMissingLetterGame(stage)
            "sound" -> renderSoundGame(stage)
            "shadow" -> renderSmartGame(stage, "shadow")
            "count" -> renderSmartGame(stage, "count")
            "order" -> renderSmartGame(stage, "order")
            "word" -> renderSmartGame(stage, "word")
            "odd" -> renderSmartGame(stage, "odd")
            "colors" -> renderSmartGame(stage, "colors")
            "shapes" -> renderSmartGame(stage, "shapes")
            "compare" -> renderExtraGame(stage, "compare")
            "math" -> renderExtraGame(stage, "math")
            "classify" -> renderExtraGame(stage, "classify")
            "prophets" -> renderExtraGame(stage, "prophets")
            "spacequiz" -> renderExtraGame(stage, "spacequiz")
            "speed" -> renderSpeedChallengeGame(stage)
            "quranfill" -> renderExtraGame(stage, "quranfill")
            "wuduorder" -> renderWuduOrderGame(stage)
            "firstletter" -> renderExtraGame(stage, "firstletter")
            "championship" -> renderExtraGame(stage, "championship")
            "animalfood" -> renderExtraGame(stage, "animalfood")
            "animalhome" -> renderExtraGame(stage, "animalhome")
            "opposites" -> renderExtraGame(stage, "opposites")
            "timeclock" -> renderExtraGame(stage, "timeclock")
            "naturesounds" -> renderExtraGame(stage, "naturesounds")
            "classify2" -> renderExtraGame(stage, "classify2")
            "wherelive" -> renderExtraGame(stage, "wherelive")
            "jobtools" -> renderExtraGame(stage, "jobtools")
            "kidpuzzle" -> renderExtraGame(stage, "kidpuzzle")
            "mathpic" -> renderExtraGame(stage, "mathpic")
            else -> renderMemoryGame(stage)
        }
        root.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentArea.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun renderMemoryGame(stage: FrameLayout) {
        val themedEmojis = when (memoryTheme) {
            "fruits" -> listOf("🍎", "🍌", "🍇", "🍓", "🍉", "🍊", "🍋", "🥭")
            "shapes" -> listOf("★ نجمة", "● دائرة", "▲ مثلث", "■ مربع", "◆ معيّن", "♥ قلب", "☀ شمس", "☾ هلال")
            "letters" -> listOf("أ", "ب", "ت", "ج", "س", "م", "ن", "ف")
            else -> listOf("🦁", "🐘", "🦒", "🐬", "🐸", "🦋", "🐼", "🦅")
        }
        val pairsCount = when (memoryLevel) {
            "easy" -> 4
            "hard" -> 8
            else -> 6
        }
        val chosen = themedEmojis.shuffled(rng).take(pairsCount)
        val deck = (chosen + chosen).shuffled(rng)
        val gridRows = ((pairsCount * 2) + 3) / 4
        val matched = BooleanArray(deck.size)
        val views = ArrayList<TextView>(deck.size)
        var firstFlipped: Int? = null
        var secondFlipped: Int? = null
        var isCheckingMatch = false
        var isRevealing = false
        var moves = 0

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        // Progressive difficulty levels (4 / 6 / 8 pairs)
        val levelRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        listOf("easy" to "🟢 سهل ٤ أزواج", "medium" to "🟡 متوسط ٦ أزواج", "hard" to "🔴 بطل ٨ أزواج").forEach { (id, lbl) ->
            val chip = makeCompactChip(lbl, COL_TEAL_DEEP, memoryLevel == id) {
                memoryLevel = id
                renderMemoryGame(stage.apply { removeAllViews() })
            }
            levelRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
        }
        col.addView(levelRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })
        val themeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        listOf(
            "animals" to "🦁 حيوانات",
            "fruits" to "🍎 فواكه",
            "shapes" to "⭐ أشكال",
            "letters" to "🔤 حروف"
        ).forEach { (id, lbl) ->
            val chip = makeCompactChip(lbl, COL_PURPLE_DEEP, memoryTheme == id) {
                memoryTheme = id
                renderMemoryGame(stage.apply { removeAllViews() })
            }
            themeRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
        }
        col.addView(themeRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) })

        val status = TextView(this).apply {
            text = "ابحث عن الأزواج المتشابهة! المحاولات: ٠"
            textSize = 15.5f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        }
        col.addView(status)

        val revealBtn = makeBounceBtn("👁️ كشف البطاقات (3 ثوانٍ)", COL_ORANGE, COL_ORANGE_DEEP) {
            if (isRevealing || isCheckingMatch) return@makeBounceBtn
            isRevealing = true
            for (i in deck.indices) {
                if (!matched[i]) views[i].text = deck[i]
            }
            handler.postDelayed({
                for (i in deck.indices) {
                    if (!matched[i]) views[i].text = "❔"
                }
                isRevealing = false
            }, 3000L)
        }
        col.addView(revealBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6); gravity = Gravity.CENTER_HORIZONTAL })

        val grid = GridLayout(this).apply {
            columnCount = 4; rowCount = gridRows; layoutDirection = View.LAYOUT_DIRECTION_RTL
            clipChildren = false; clipToPadding = false
        }
        deck.forEachIndexed { idx, emo ->
            val card = TextView(this).apply {
                text = "❔"
                textSize = if (memoryTheme == "letters") 40f else if (memoryTheme == "shapes") 18f else 36f
                typeface = loadBold()
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                applyBounceFocus(this, COL_PURPLE_DEEP, selected = false)
                setOnClickListener {
                    if (isRevealing || isCheckingMatch || matched[idx]) return@setOnClickListener
                    if (firstFlipped != null && idx == firstFlipped) return@setOnClickListener
                    if (secondFlipped != null && idx == secondFlipped) return@setOnClickListener
                    if (firstFlipped != null && secondFlipped != null) return@setOnClickListener
                    text = emo
                    bounceView(this, 1.09f)
                    handler.postDelayed({ bounceView(this, 1.0f) }, 140L)
                    if (firstFlipped == null) {
                        firstFlipped = idx
                    } else {
                        secondFlipped = idx
                        moves++
                        val prev = firstFlipped!!
                        status.text = "ابحث عن الأزواج المتشابهة! المحاولات: ${toEastern(moves.toString())}"
                        if (deck[prev] == deck[idx]) {
                            matched[prev] = true
                            matched[idx] = true
                            firstFlipped = null
                            secondFlipped = null
                            views[prev].background = pillBg(COL_EMERALD_DEEP, Color.WHITE, 2)
                            views[idx].background = pillBg(COL_EMERALD_DEEP, Color.WHITE, 2)
                            speakArabic("أحسنت!")
                            if (matched.all { it }) {
                                addStars(3, "فزت في لعبة الذاكرة!")
                                handler.postDelayed({ if (activeGameTab == "memory" && currentSection == KidsSection.GAMES) renderGames() }, 1600L)
                            }
                        } else {
                            isCheckingMatch = true
                            handler.postDelayed({
                                views[prev].text = "❔"
                                views[idx].text = "❔"
                                firstFlipped = null
                                secondFlipped = null
                                isCheckingMatch = false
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
                setMargins(dp(7), dp(6), dp(7), dp(6))
            }
            grid.addView(card, lp)
        }
        col.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        views.firstOrNull()?.post { views.firstOrNull()?.requestFocus() }
    }

    private fun renderQuizGame(stage: FrameLayout) {
        val catParam = when (quizCategory) {
            "prophets" -> "الأنبياء والسيرة"
            "science" -> "العلوم والطبيعة"
            "riddles" -> "الألغاز والذكاء"
            "letters" -> "الحروف والأرقام"
            "geo" -> "الجغرافيا"
            else -> "all"
        }
        val bank = getQuizBank(difficulty = quizDifficulty, category = catParam)
        val shuffled = bank.shuffled(rng)
        var qIdx = 0
        var score = 0
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }

        // Category filter row
        val catRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        listOf(
            "all" to "الكل",
            "prophets" to "🕌 الأنبياء",
            "science" to "🔬 العلوم",
            "riddles" to "🧠 الألغاز",
            "letters" to "🔢 الحروف والأرقام",
            "geo" to "🌍 الجغرافيا"
        ).forEach { (id, lbl) ->
            val chip = makeCompactChip(lbl, COL_TEAL_DEEP, quizCategory == id) {
                quizCategory = id
                renderQuizGame(stage.apply { removeAllViews() })
            }.apply { textSize = 11.5f; setPadding(dp(10), dp(5), dp(10), dp(5)) }
            catRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(5) })
        }
        val catHs = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        catHs.addView(catRow)
        col.addView(catHs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })

        // Difficulty filter row
        val diffRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        listOf("all" to "المستوى: الكل (${toEastern(bank.size.toString())})", "easy" to "سهل", "medium" to "متوسط", "hard" to "بطل").forEach { (id, lbl) ->
            val chip = makeCompactChip(lbl, COL_PURPLE_DEEP, quizDifficulty == id) {
                quizDifficulty = id
                renderQuizGame(stage.apply { removeAllViews() })
            }.apply { textSize = 11.5f; setPadding(dp(10), dp(5), dp(10), dp(5)) }
            diffRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(5) })
        }
        col.addView(diffRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) })

        val badge = TextView(this).apply {
            textSize = 12.5f
            typeface = loadBold()
            setTextColor(0xFF1F1600.toInt())
            setPadding(dp(14), dp(4), dp(14), dp(4))
            background = pillBg(COL_GOLD, Color.WHITE, 1)
        }
        val prompt = TextView(this).apply {
            textSize = 21.5f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val optGrid = GridLayout(this).apply { columnCount = 2; rowCount = 2; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val feedback = TextView(this).apply {
            textSize = 16.5f
            typeface = loadBold()
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }

        col.addView(badge)
        col.addView(prompt)
        col.addView(optGrid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(152)))
        col.addView(feedback)

        fun showQ() {
            if (shuffled.isEmpty()) {
                prompt.text = "لا توجد أسئلة مطابقة لهذا الفلتر — اختر «الكل»"
                badge.text = "٠ سؤال"
                optGrid.removeAllViews()
                return
            }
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
                    textSize = 17.5f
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
                    setMargins(dp(7), dp(6), dp(7), dp(6))
                })
            }
            optGrid.getChildAt(0)?.post { optGrid.getChildAt(0)?.requestFocus() }
        }
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        showQ()
    }

    private fun renderFindGame(stage: FrameLayout) {
        val pool = when (findPoolMode) {
            "letters" -> arabicLetters
            "numbers" -> arabicNumbers
            else -> arabicLetters.take(20) + arabicNumbers.take(10)
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val filterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        listOf("all" to "🌟 الكل", "letters" to "أ — ي حروف فقط", "numbers" to "١ — ٢٠ أرقام فقط").forEach { (id, lbl) ->
            val chip = makeCompactChip(lbl, COL_TEAL_DEEP, findPoolMode == id) {
                findPoolMode = id
                renderFindGame(stage.apply { removeAllViews() })
            }
            filterRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
        }
        col.addView(filterRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })

        val prompt = TextView(this).apply {
            textSize = 23f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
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
                    setMargins(dp(10), dp(8), dp(10), dp(8))
                })
            }
            grid.getChildAt(0)?.post { grid.getChildAt(0)?.requestFocus() }
        }
        col.addView(prompt)
        col.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        nextRound()
    }

    private fun renderSoundGame(stage: FrameLayout) {
        val pool = KidsDataEngine.animalLearningItems
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        var wins = 0
        var currentTarget: KidsDataEngine.AnimalLearnEntry? = null
        val prompt = TextView(this).apply {
            textSize = 21f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        }
        val emojiTv = TextView(this).apply {
            text = "🔊❓"
            textSize = 46f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(6))
        }
        val grid = GridLayout(this).apply { columnCount = 2; rowCount = 2; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val feedback = TextView(this).apply {
            textSize = 16f
            typeface = loadBold()
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }

        fun playSoundOnly(entry: KidsDataEngine.AnimalLearnEntry) {
            stopSpeechOnly()
            if (animalSoundPoolIds.containsKey(entry.id)) {
                playAnimalSoundPool(entry.id)
                return
            }
            val myGen = animalSfxGen
            KidsDataEngine.fetchAnimalSoundFileAsync(this, entry.id, entry.soundUrls, searchQuery = entry.id) { sfxFile ->
                handler.post {
                    if (isFinishing || isDestroyed || currentSection != KidsSection.GAMES || activeGameTab != "sound" || myGen != animalSfxGen) return@post
                    if (sfxFile == null || !sfxFile.exists()) return@post
                    try {
                        animalSfxPlayer?.release()
                        val mp = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            setDataSource(sfxFile.absolutePath)
                            setOnPreparedListener { ready -> if (myGen == animalSfxGen) ready.start() }
                            setOnCompletionListener { finished -> try { finished.release() } catch (_: Throwable) { }; if (animalSfxPlayer === finished) animalSfxPlayer = null }
                            setOnErrorListener { failed, _, _ -> try { failed.release() } catch (_: Throwable) { }; if (animalSfxPlayer === failed) animalSfxPlayer = null; true }
                            prepareAsync()
                        }
                        animalSfxPlayer = mp
                    } catch (_: Throwable) { }
                }
            }
        }

        fun nextRound() {
            val choices = pool.shuffled(rng).take(4)
            val target = choices[rng.nextInt(choices.size)]
            currentTarget = target
            prompt.text = "🎧 خمن صوت الحيوان!  (نجوم: ${toEastern(wins.toString())})"
            emojiTv.text = "🔊❓"
            feedback.text = ""
            grid.removeAllViews()
            val colors = intArrayOf(COL_TEAL_DEEP, COL_ORANGE_DEEP, COL_EMERALD_DEEP, COL_PURPLE_DEEP)
            choices.forEachIndexed { idx, item ->
                val base = colors[idx % colors.size]
                val b = makeBounceBtn(item.name, base, KidsRes.mixColor(base, Color.BLACK, 0.3f)) {
                    if (item.id == target.id) {
                        wins++
                        emojiTv.text = item.emoji
                        feedback.text = "🌟 ممتاز! هذا هو ${item.name}"
                        feedback.setTextColor(COL_EMERALD)
                        speakArabic("ممتاز! هذا ${item.name}")
                        if (wins % 2 == 0) addStars(2, "بطل أصوات الحيوانات!")
                        handler.postDelayed({
                            if (activeGameTab == "sound" && currentSection == KidsSection.GAMES) nextRound()
                        }, 2400L)
                    } else {
                        feedback.text = "💡 هذا ${item.name}، استمع جيداً وحاول مرة أخرى"
                        feedback.setTextColor(COL_GOLD)
                    }
                }.apply { textSize = 17f }
                grid.addView(b, GridLayout.LayoutParams().apply {
                    width = 0; height = 0
                    columnSpec = GridLayout.spec(idx % 2, 1f)
                    rowSpec = GridLayout.spec(idx / 2, 1f)
                    setMargins(dp(8), dp(6), dp(8), dp(6))
                })
            }
            handler.postDelayed({
                if (!isFinishing && !isDestroyed && activeGameTab == "sound" && currentSection == KidsSection.GAMES && currentTarget?.id == target.id) {
                    playSoundOnly(target)
                }
            }, 400L)
        }

        col.addView(prompt)
        col.addView(emojiTv)
        col.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(160)))
        col.addView(feedback)
        col.addView(makeBounceBtn("🔊 إعادة سماع الصوت", COL_TEAL, COL_TEAL_DEEP) {
            currentTarget?.let { playSoundOnly(it) }
        }.apply { textSize = 14f }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        nextRound()
    }

    /** Generic native D-Pad choice game powering 7 light mini-games (shadow, count, order, word, odd, colors, shapes). */
    private fun renderSmartGame(stage: FrameLayout, kind: String) {
        val fruits = listOf("🍎" to "تفاح", "🍌" to "موز", "🍇" to "عنب", "🍓" to "فراولة", "🍉" to "بطيخ", "🍊" to "برتقال", "🍋" to "ليمون", "🥭" to "مانجو")
        val animals = listOf("🦁" to "أسد", "🐘" to "فيل", "🦒" to "زرافة", "🐬" to "دولفين", "🐸" to "ضفدع", "🦋" to "فراشة", "🐼" to "باندا", "🦅" to "نسر", "🐫" to "جمل", "🐢" to "سلحفاة")
        val words = listOf("🍎" to "تفاح", "🐘" to "فيل", "🚗" to "سيارة", "🏠" to "بيت", "☀️" to "شمس", "🌙" to "قمر", "📚" to "كتاب", "🌳" to "شجرة", "🐟" to "سمكة", "🌸" to "زهرة", "⭐" to "نجمة", "🕋" to "الكعبة", "🕌" to "مسجد", "🚀" to "صاروخ", "🚌" to "حافلة", "🍌" to "موز")
        val colorList = listOf("🔴" to "الأحمر", "🟢" to "الأخضر", "🔵" to "الأزرق", "🟡" to "الأصفر", "🟠" to "البرتقالي", "🟣" to "البنفسجي", "⚫" to "الأسود", "⚪" to "الأبيض")
        val shapeList = listOf("🔺" to "المثلث", "🟦" to "المربع", "⭐" to "النجمة", "❤️" to "القلب", "🔶" to "المعيّن", "🟢" to "الدائرة")

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val prompt = TextView(this).apply {
            textSize = 20f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        }
        val showTv = TextView(this).apply {
            text = ""
            textSize = 40f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setLineSpacing(dpF(6f), 1.2f)
            setPadding(dp(10), dp(8), dp(10), dp(10))
        }
        val grid = GridLayout(this).apply { columnCount = 2; rowCount = 2; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val feedback = TextView(this).apply {
            text = "🌟 ابدأ اللعب واجمع النجوم!"
            textSize = 15f
            typeface = loadBold()
            setTextColor(COL_EMERALD)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        var wins = 0
        var roundToken = 0
        val colors = intArrayOf(COL_TEAL_DEEP, COL_ORANGE_DEEP, COL_EMERALD_DEEP, COL_PURPLE_DEEP)

        fun nextRound() {
            roundToken++
            val token = roundToken
            grid.removeAllViews()
            showTv.setTextColor(Color.WHITE)
            var options: List<String> = emptyList()
            var correctIdx = 0
            when (kind) {
                "count" -> {
                    val fruit = fruits[rng.nextInt(fruits.size)]
                    val n = 1 + rng.nextInt(9)
                    prompt.text = "🍎 كم عدد ${fruit.second}؟"
                    showTv.text = List(n) { fruit.first }.joinToString(" ")
                    val opts = linkedSetOf(n)
                    while (opts.size < 4) {
                        val cand = 1 + rng.nextInt(9)
                        if (cand != n) opts.add(cand)
                    }
                    val list = opts.toList().shuffled(rng)
                    correctIdx = list.indexOf(n)
                    options = list.map { toEastern(it.toString()) }
                }
                "order" -> {
                    val start = 1 + rng.nextInt(15)
                    prompt.text = "🔢 ما الرقم الناقص في الترتيب؟"
                    showTv.text = "${toEastern(start.toString())}  ,  ${toEastern((start + 1).toString())}  ,  ${toEastern((start + 2).toString())}  ,  ؟"
                    val answer = start + 3
                    val opts = linkedSetOf(answer)
                    while (opts.size < 4) {
                        val cand = (start - 2) + rng.nextInt(10)
                        if (cand > 0 && cand != answer) opts.add(cand)
                    }
                    val list = opts.toList().shuffled(rng)
                    correctIdx = list.indexOf(answer)
                    options = list.map { toEastern(it.toString()) }
                }
                "shadow" -> {
                    val target = animals[rng.nextInt(animals.size)]
                    prompt.text = "👤 اضغط على صورة ${target.second} الصحيحة"
                    showTv.text = target.first
                    showTv.setTextColor(0xFF1F2937.toInt())
                    val opts = mutableListOf(target.first)
                    while (opts.size < 4) {
                        val cand = animals[rng.nextInt(animals.size)].first
                        if (cand !in opts) opts.add(cand)
                    }
                    val list = opts.shuffled(rng)
                    correctIdx = list.indexOf(target.first)
                    options = list
                }
                "word" -> {
                    val w = words[rng.nextInt(words.size)]
                    prompt.text = "🖼️ ما اسم هذه الصورة؟"
                    showTv.text = w.first
                    val opts = mutableListOf(w.second)
                    while (opts.size < 4) {
                        val cand = words[rng.nextInt(words.size)].second
                        if (cand !in opts) opts.add(cand)
                    }
                    val list = opts.shuffled(rng)
                    correctIdx = list.indexOf(w.second)
                    options = list
                }
                "odd" -> {
                    val base = animals[rng.nextInt(animals.size)].first
                    var diff = animals[rng.nextInt(animals.size)].first
                    while (diff == base) diff = animals[rng.nextInt(animals.size)].first
                    prompt.text = "🔍 اضغط على الحيوان المختلف!"
                    showTv.text = "👀"
                    val list = mutableListOf(base, base, base, diff).shuffled(rng)
                    correctIdx = list.indexOf(diff)
                    options = list
                }
                "colors" -> {
                    val target = colorList[rng.nextInt(colorList.size)]
                    prompt.text = "🎨 اختر اللون: ${target.second}"
                    showTv.text = "🌈"
                    val opts = mutableListOf(target.first)
                    while (opts.size < 4) {
                        val cand = colorList[rng.nextInt(colorList.size)].first
                        if (cand !in opts) opts.add(cand)
                    }
                    val list = opts.shuffled(rng)
                    correctIdx = list.indexOf(target.first)
                    options = list
                }
                else -> { // shapes
                    val target = shapeList[rng.nextInt(shapeList.size)]
                    prompt.text = "🔷 أين ${target.second}؟"
                    showTv.text = "🧩"
                    val opts = mutableListOf(target.first)
                    while (opts.size < 4) {
                        val cand = shapeList[rng.nextInt(shapeList.size)].first
                        if (cand !in opts) opts.add(cand)
                    }
                    val list = opts.shuffled(rng)
                    correctIdx = list.indexOf(target.first)
                    options = list
                }
            }
            val isEmojiOption = kind in setOf("shadow", "odd", "colors", "shapes")
            options.forEachIndexed { idx, opt ->
                val base = if (kind == "colors" || kind == "shapes") colorForSymbol(opt) else colors[idx % colors.size]
                lateinit var b: TextView
                b = makeBounceBtn(
                    opt,
                    base,
                    KidsRes.mixColor(base, Color.BLACK, 0.3f)
                ) {
                    if (gameLocked) return@makeBounceBtn
                    if (idx == correctIdx) {
                        wins++
                        feedback.text = "🌟 ممتاز! إجابة صحيحة (نجوم: ${toEastern(wins.toString())})"
                        feedback.setTextColor(COL_EMERALD)
                        speakArabic("ممتاز! إجابة صحيحة")
                        addStars(1, "إجابة صحيحة في اللعبة!")
                        gameLocked = true
                        handler.postDelayed({
                            gameLocked = false
                            if (!isFinishing && !isDestroyed && currentSection == KidsSection.GAMES && activeGameTab == kind && roundToken == token) nextRound()
                        }, 1500L)
                    } else {
                        feedback.text = "💡 حاول مرة أخرى، أنت تستطيع!"
                        feedback.setTextColor(COL_GOLD)
                        speakArabic("حاول مرة أخرى")
                        bounceView(b, 0.92f)
                        handler.postDelayed({ bounceView(b, 1.0f) }, 160L)
                    }
                }.apply {
                    textSize = if (isEmojiOption) 32f else 17f
                }
                grid.addView(b, GridLayout.LayoutParams().apply {
                    width = 0; height = 0
                    columnSpec = GridLayout.spec(idx % 2, 1f)
                    rowSpec = GridLayout.spec(idx / 2, 1f)
                    setMargins(dp(8), dp(6), dp(8), dp(6))
                })
            }
            grid.getChildAt(0)?.post { grid.getChildAt(0)?.requestFocus() }
        }

        col.addView(prompt)
        col.addView(showTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(110)))
        col.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170)))
        col.addView(feedback)
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        nextRound()
    }

    private fun renderMissingLetterGame(stage: FrameLayout) {
        val puzzles = KidsDataEngine.missingWordPuzzles.shuffled(rng)
        var pIdx = 0
        var wins = 0

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val badge = TextView(this).apply {
            textSize = 13f
            typeface = loadBold()
            setTextColor(0xFF1F1600.toInt())
            setPadding(dp(14), dp(4), dp(14), dp(4))
            background = pillBg(COL_GOLD, Color.WHITE, 1)
        }
        val emoTv = TextView(this).apply {
            textSize = 54f
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        }
        val maskedTv = TextView(this).apply {
            textSize = 38f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(10), dp(24), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dpF(20f)
                setColor(0x33FBBF24)
                setStroke(dp(2), COL_GOLD)
            }
        }
        val hintTv = TextView(this).apply {
            textSize = 16.5f
            setTextColor(0xFFBAE6FD.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(10))
        }
        val optRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val fbTv = TextView(this).apply {
            textSize = 17f
            typeface = loadBold()
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }

        col.addView(badge)
        col.addView(emoTv)
        col.addView(maskedTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        col.addView(hintTv)
        col.addView(optRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(88)))
        col.addView(fbTv)

        fun showPuzzle() {
            if (puzzles.isEmpty()) return
            val pz = puzzles[pIdx % puzzles.size]
            badge.text = "🧩 أكمل الحرف الناقص  •  الفوز: ${toEastern(wins.toString())}"
            emoTv.text = pz.emoji
            maskedTv.text = pz.maskedDisplay()
            maskedTv.setTextColor(Color.WHITE)
            hintTv.text = "تلميح: ${pz.hint}"
            fbTv.text = ""
            optRow.removeAllViews()
            speakArabic("ما هو الحرف الناقص في كلمة ${pz.word}؟")
            val choices = (listOf(pz.correctLetter) + pz.distractors).distinct().shuffled(rng)
            val cols = intArrayOf(COL_TEAL_DEEP, COL_ORANGE_DEEP, COL_EMERALD_DEEP, COL_PURPLE_DEEP)
            choices.forEachIndexed { idx, letter ->
                val b = TextView(this).apply {
                    text = letter
                    textSize = 34f
                    typeface = loadBold()
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    applyBounceFocus(this, cols[idx % cols.size], selected = false)
                    setOnClickListener {
                        if (letter == pz.correctLetter) {
                            wins++
                            maskedTv.text = pz.solvedDisplay()
                            maskedTv.setTextColor(COL_EMERALD)
                            fbTv.text = "🌟 أحسنت! الكلمة هي «${pz.word}»"
                            fbTv.setTextColor(COL_EMERALD)
                            speakArabic("أحسنت يا بطل! الكلمة هي ${pz.word}")
                            if (wins % 3 == 0) addStars(3, "بطل الكلمات العربية!")
                            pIdx++
                            handler.postDelayed({
                                if (activeGameTab == "missing" && currentSection == KidsSection.GAMES) showPuzzle()
                            }, 1350L)
                        } else {
                            fbTv.text = "💡 ليس «$letter»، حاول مرة أخرى!"
                            fbTv.setTextColor(COL_GOLD)
                            speakArabic("حاول مرة أخرى")
                            bounceView(this, 0.9f)
                            handler.postDelayed({ bounceView(this, 1.0f) }, 160L)
                        }
                    }
                }
                optRow.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dp(8); marginEnd = dp(8)
                })
            }
            optRow.getChildAt(0)?.post { optRow.getChildAt(0)?.requestFocus() }
        }
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        showPuzzle()
    }

    // ---------------------------------------------------------------------------------------------
    // 10 NEW NATIVE D-PAD GAMES (Total 22 Games — compare, math, classify, prophets, spacequiz,
    // speed, quranfill, wuduorder, firstletter, championship)
    // ---------------------------------------------------------------------------------------------
    private data class ExtraQ(val badge: String, val big: String, val prompt: String, val options: List<String>, val correct: String, val speak: String)

    private fun renderExtraGame(stage: FrameLayout, kind: String) {
        var wins = 0
        var round = 0
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val titleTv = TextView(this).apply {
            textSize = 18f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(6))
        }
        val bigTv = TextView(this).apply {
            textSize = 42f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dpF(20f)
                setColor(0x33FFFFFF)
                setStroke(dp(2), COL_GOLD)
            }
        }
        val promptTv = TextView(this).apply {
            textSize = 20f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val optGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val fbTv = TextView(this).apply {
            textSize = 17f
            typeface = loadBold()
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        col.addView(titleTv)
        col.addView(bigTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
        col.addView(promptTv)
        col.addView(optGrid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        col.addView(fbTv)

        val prophetQs = listOf(
            ExtraQ("🕌 قصص الأنبياء", "🚢", "مَنِ النَّبِيُّ الَّذِي بَنَى السَّفِينَةَ العَظِيمَةَ؟", listOf("نوح عليه السلام", "يونس عليه السلام", "موسى عليه السلام", "سليمان عليه السلام"), "نوح عليه السلام", "من النبي الذي بنى السفينة العظيمة؟"),
            ExtraQ("🕌 قصص الأنبياء", "🐋", "مَنِ النَّبِيُّ الَّذِي دَعَا اللهَ فِي بَطْنِ الحُوتِ؟", listOf("يونس عليه السلام", "إبراهيم عليه السلام", "يوسف عليه السلام", "داود عليه السلام"), "يونس عليه السلام", "من النبي الذي دعا الله في بطن الحوت؟"),
            ExtraQ("🕌 قصص الأنبياء", "🔥", "مَنِ النَّبِيُّ الَّذِي جَعَلَ اللهُ النَّارَ عَلَيْهِ بَرْدًا وَسَلَامًا؟", listOf("إبراهيم عليه السلام", "عيسى عليه السلام", "آدم عليه السلام", "صالح عليه السلام"), "إبراهيم عليه السلام", "من النبي الذي جعل الله النار عليه بردا وسلاما؟"),
            ExtraQ("🕌 قصص الأنبياء", "🌊", "مَنِ النَّبِيُّ الَّذِي انْفَلَقَ لَهُ البَحْرُ بِإِذْنِ اللهِ؟", listOf("موسى عليه السلام", "هود عليه السلام", "نوح عليه السلام", "شعيب عليه السلام"), "موسى عليه السلام", "من النبي الذي انفلق له البحر بإذن الله؟"),
            ExtraQ("🕌 قصص الأنبياء", "🐜", "مَنِ النَّبِيُّ الَّذِي سَمِعَ كَلَامَ النَّمْلَةِ وَتَبَسَّمَ؟", listOf("سليمان عليه السلام", "يعقوب عليه السلام", "إسماعيل عليه السلام", "زكريا عليه السلام"), "سليمان عليه السلام", "من النبي الذي سمع كلام النملة وتبسم؟"),
            ExtraQ("🕌 قصص الأنبياء", "⭐", "مَنِ النَّبِيُّ الَّذِي رَأَى أَحَدَ عَشَرَ كَوْكَبًا؟", listOf("يوسف عليه السلام", "إسحاق عليه السلام", "لوط عليه السلام", "إدريس عليه السلام"), "يوسف عليه السلام", "من النبي الذي رأى أحد عشر كوكبا؟"),
            ExtraQ("🕌 السيرة النبوية", "🕋", "بِمَاذَا كَانَ يُلَقَّبُ نَبِيُّنَا مُحَمَّدٌ ﷺ قَبْلَ البِعْثَةِ؟", listOf("الصادق الأمين", "الفاروق", "سيف الله", "ذو النورين"), "الصادق الأمين", "بماذا كان يلقب نبينا محمد صلى الله عليه وسلم؟")
        )
        val spaceQs = listOf(
            ExtraQ("🚀 علوم والفضاء", "🔴", "أَيُّ كَوْكَبٍ يُسَمَّى الكَوْكَبَ الأَحْمَرَ؟", listOf("المريخ", "الزهرة", "المشتري", "زحل"), "المريخ", "أي كوكب يسمى الكوكب الأحمر؟"),
            ExtraQ("🚀 علوم والفضاء", "🪐", "أَيُّ كَوْكَبٍ لَهُ حَلَقَاتٌ لَامِعَةٌ جَمِيلَةٌ؟", listOf("زحل", "عطارد", "الأرض", "نبتون"), "زحل", "أي كوكب له حلقات لامعة جميلة؟"),
            ExtraQ("🚀 علوم والفضاء", "🌍", "أَيُّ كَوْكَبٍ نَعِيشُ عَلَيْهِ وَفِيهِ المَاءُ العَذْبُ؟", listOf("الأرض", "المريخ", "الزهرة", "أورانوس"), "الأرض", "أي كوكب نعيش عليه؟"),
            ExtraQ("🚀 علوم والفضاء", "☀️", "مَا هُوَ أَقْرَبُ نَجْمٍ إِلَى كَوْكَبِ الأَرْضِ؟", listOf("الشمس", "القمر", "المشتري", "زحل"), "الشمس", "ما هو أقرب نجم إلى كوكب الأرض؟"),
            ExtraQ("🚀 علوم والفضاء", "🐘", "أَيُّ حَيَوَانٍ هُوَ الأَكْبَرُ عَلَى اليَابِسَةِ؟", listOf("الفيل", "الأسد", "الغزال", "الثعلب"), "الفيل", "أي حيوان هو الأكبر على اليابسة؟"),
            ExtraQ("🚀 علوم والفضاء", "🐝", "مَا الحَشَرَةُ الَّتِي تَصْنَعُ العَسَلَ اللَّذِيذَ؟", listOf("النحلة", "النملة", "الفراشة", "الجندب"), "النحلة", "ما الحشرة التي تصنع العسل اللذيذ؟"),
            ExtraQ("🚀 علوم والفضاء", "🌳", "مَاذَا تَحْتَاجُ النَّبَاتَاتُ لِتَكْبُرَ؟", listOf("الماء والشمس", "الظلام فقط", "البلاستيك", "الصوت العالي"), "الماء والشمس", "ماذا تحتاج النباتات لتكبر؟")
        )
        val quranQs = listOf(
            ExtraQ("📖 أكمل الآية", "سورة الإخلاص", "قُلْ هُوَ اللَّهُ ...", listOf("أَحَدٌ", "صَمَدٌ", "فَلَقٍ", "كَوْثَرَ"), "أَحَدٌ", "أكمل الآية: قل هو الله"),
            ExtraQ("📖 أكمل الآية", "سورة الفلق", "قُلْ أَعُوذُ بِرَبِّ ...", listOf("الْفَلَقِ", "النَّاسِ", "الْعَصْرِ", "الْفِيلِ"), "الْفَلَقِ", "أكمل الآية: قل أعوذ برب"),
            ExtraQ("📖 أكمل الآية", "سورة الكوثر", "إِنَّا أَعْطَيْنَاكَ ...", listOf("الْكَوْثَرَ", "الْعَصْرَ", "الْمَاعُونَ", "النَّصْرَ"), "الْكَوْثَرَ", "أكمل الآية: إنا أعطيناك"),
            ExtraQ("📖 أكمل الآية", "سورة النصر", "إِذَا جَاءَ نَصْرُ اللَّهِ ...", listOf("وَالْفَتْحُ", "وَالْقَمَرُ", "وَالنَّجْمُ", "وَالْفَجْرُ"), "وَالْفَتْحُ", "أكمل الآية: إذا جاء نصر الله"),
            ExtraQ("📖 أكمل الآية", "سورة العصر", "إِنَّ الْإِنسَانَ لَفِي ...", listOf("خُسْرٍ", "فَلَقٍ", "نَصْرٍ", "فَجْرٍ"), "خُسْرٍ", "أكمل الآية: إن الإنسان لفي"),
            ExtraQ("📖 أكمل الآية", "سورة الناس", "مِنَ الْجِنَّةِ ...", listOf("وَالنَّاسِ", "وَالْأَرْضِ", "وَاللَّيْلِ", "وَالنَّهَارِ"), "وَالنَّاسِ", "أكمل الآية: من الجنة"),
            ExtraQ("📖 أكمل الآية", "سورة الفاتحة", "الْحَمْدُ لِلَّهِ رَبِّ ...", listOf("الْعَالَمِينَ", "الْفَلَقِ", "السَّمَاءِ", "الْبَحْرِ"), "الْعَالَمِينَ", "أكمل الآية: الحمد لله رب")
        )
        val classifyPool = listOf(
            "🦁 أسد" to "حيوان", "🐘 فيل" to "حيوان", "🐬 دولفين" to "حيوان", "🐰 أرنب" to "حيوان",
            "🍎 تفاحة" to "فاكهة", "🍌 موزة" to "فاكهة", "🍇 عنب" to "فاكهة", "🍓 فراولة" to "فاكهة",
            "🥕 جزر" to "خضار", "🥒 خيار" to "خضار", "🥦 بروكلي" to "خضار", "🍅 طماطم" to "خضار",
            "🚗 سيارة" to "مركبة", "✈️ طائرة" to "مركبة", "🚢 سفينة" to "مركبة", "🚂 قطار" to "مركبة"
        )
        val firstLetterPool = listOf(
            Triple("🍎", "أ", "تفاحة") to listOf("ت", "ب", "م", "س"),
            Triple("🦁", "أ", "أسد") to listOf("أ", "ج", "ن", "ق"),
            Triple("🐪", "ج", "جمل") to listOf("ج", "خ", "ب", "ف"),
            Triple("🐟", "س", "سمكة") to listOf("س", "ص", "ر", "د"),
            Triple("🌙", "ق", "قمر") to listOf("ق", "ك", "ل", "و"),
            Triple("☀️", "ش", "شمس") to listOf("ش", "س", "ع", "هـ"),
            Triple("🐘", "ف", "فيل") to listOf("ف", "ق", "غ", "ط"),
            Triple("🐝", "ن", "نحلة") to listOf("ن", "م", "ي", "ز")
        )

        fun buildQuestion(effectiveKind: String): ExtraQ = when (effectiveKind) {
            "compare" -> {
                val a = 1 + rng.nextInt(15)
                val b = 1 + rng.nextInt(15)
                val ans = when {
                    a > b -> "أكبر من (>)"
                    a < b -> "أصغر من (<)"
                    else -> "يساوي (=)"
                }
                ExtraQ(
                    "⚖️ مقارنة الأعداد",
                    "${toEastern(a.toString())}   ؟   ${toEastern(b.toString())}",
                    "اختر الإشارة الصحيحة بين العددين:",
                    listOf("أكبر من (>)", "أصغر من (<)", "يساوي (=)"),
                    ans,
                    "العدد $a مقارنة مع العدد $b"
                )
            }
            "math" -> {
                val isAdd = rng.nextBoolean()
                val a = if (isAdd) 1 + rng.nextInt(9) else 4 + rng.nextInt(9)
                val b = if (isAdd) 1 + rng.nextInt(9) else 1 + rng.nextInt(a - 1)
                val ans = if (isAdd) a + b else a - b
                val op = if (isAdd) "+" else "−"
                val distractors = mutableSetOf(ans)
                while (distractors.size < 4) distractors.add((ans + rng.nextInt(7) - 3).coerceAtLeast(0))
                val appleRow = if (isAdd && a <= 6 && b <= 6) "🍎".repeat(a) + "  +  " + "🍏".repeat(b) else "${toEastern(a.toString())}  $op  ${toEastern(b.toString())}  =  ؟"
                ExtraQ(
                    "➕ الجمع والطرح بالصور",
                    appleRow,
                    "كم يساوي ${toEastern(a.toString())} $op ${toEastern(b.toString())}؟",
                    distractors.map { toEastern(it.toString()) }.shuffled(rng),
                    toEastern(ans.toString()),
                    if (isAdd) "كم يساوي $a زائد $b؟" else "كم يساوي $a ناقص $b؟"
                )
            }
            "classify" -> {
                val (item, cat) = classifyPool[rng.nextInt(classifyPool.size)]
                ExtraQ("🧺 تصنيف الكائنات", item, "إلى أي مجموعة ينتمي هذا الشيء؟", listOf("حيوان", "فاكهة", "خضار", "مركبة"), cat, "إلى أي مجموعة ينتمي ${item.substringAfter(' ')}؟")
            }
            "prophets" -> prophetQs[round % prophetQs.size]
            "spacequiz" -> spaceQs[round % spaceQs.size]
            "quranfill" -> quranQs[round % quranQs.size]
            "firstletter" -> {
                val (triple, opts) = firstLetterPool[round % firstLetterPool.size]
                val (emo, _, word) = triple
                ExtraQ("🔤 أول حرف في الكلمة", emo, "بأي حرف تبدأ كلمة «$word»؟", opts.shuffled(rng), opts.first(), "بأي حرف تبدأ كلمة $word؟")
            }
            "animalfood" -> {
                val pairs = listOf("🦁" to "لحم", "🐘" to "نباتات", "🐼" to "خيزران", "🐒" to "موز")
                val (emo, food) = pairs[round % pairs.size]
                ExtraQ("🍖 حيوان وطعامه", emo, "ما هو طعام ${emo} المفضل؟", listOf(food, "عشب", "سمك", "فواكه").distinct().shuffled(rng), food, "ما طعام الحيوان؟")
            }
            "animalhome" -> {
                val pairs = listOf("🐟" to "البحر", "camel".toCharArray().let { "🐪" } to "الصحراء", "🐻" to "الغابة", "🐧" to "الجليد")
                val (emo, home) = pairs[round % pairs.size]
                ExtraQ("🏠 حيوان ومسكنه", emo, "أين يعيش ${emo}؟", listOf(home, "البيت", "البيت", "الجبل").distinct().shuffled(rng), home, "أين يعيش الحيوان؟")
            }
            "opposites" -> {
                val pairs = listOf("كبير" to "صغير", "حار" to "بارد", "سريع" to "بطيء", "فوق" to "تحت", "ليل" to "نهار")
                val (a, b) = pairs[round % pairs.size]
                ExtraQ("↔️ الأضداد والمتضادات", a, "ما هو ضد «$a»؟", listOf(b, "متوسط", "مماثل", "آخر").shuffled(rng), b, "ما ضد $a؟")
            }
            "timeclock" -> {
                val h = 1 + rng.nextInt(12)
                ExtraQ("⏰ الوقت والساعة", "🕐", "إذا أشار عقرب الساعات إلى ${toEastern(h.toString())}، كم الساعة؟", listOf(toEastern(h.toString()), toEastern(((h%12)+1).toString()), toEastern(((h+2)%12+1).toString()), toEastern(((h+3)%12+1).toString())).shuffled(rng), toEastern(h.toString()), "كم الساعة؟")
            }
            "naturesounds" -> {
                val pairs = listOf("🌧️" to "مطر", "🌬️" to "رياح", "🌊" to "أمواج", "🐦" to "تغريد", "🔥" to "تصدع")
                val (emo, snd) = pairs[round % pairs.size]
                ExtraQ("🌿 أصوات الطبيعة", emo, "أي صوت يصدر من ${emo}؟", listOf(snd, "صمت", "ضوضاء", "موسيقى").shuffled(rng), snd, "أي صوت؟")
            }
            "classify2" -> {
                val (item, cat) = listOf("🍎" to "فاكهة", "🥕" to "خضار", "🍌" to "فاكهة", "🥦" to "خضار")[round % 4]
                ExtraQ("🥗 تصنيف الفواكه والخضروات", item, "إلى أي مجموعة ينتمي $item؟", listOf("فاكهة", "خضار", "حيوان", "مركبة"), cat, "تصنيف")
            }
            "wherelive" -> {
                val pairs = listOf("🐟" to "البحر", "camel".let { "🐪" } to "الصحراء", "🐻" to "الغابة", "🐧" to "الجليد")
                val (emo, place) = pairs[round % pairs.size]
                ExtraQ("🌍 أين يعيش الكائن؟", emo, "أين يعيش ${emo}؟", listOf(place, "البيت", "المدرسة", "الفضاء").shuffled(rng), place, "أين يعيش؟")
            }
            "jobtools" -> {
                val pairs = listOf("🔧" to "ميكانيكي", "✂️" to "خياط", "🍳" to "طباخ", "📚" to "معلم")
                val (tool, job) = pairs[round % pairs.size]
                ExtraQ("🔧 اكتشف المهنة من أدواتها", tool, "أي مهنة تستخدم ${tool}؟", listOf(job, "طبيب", "شرطي", "فلاح").shuffled(rng), job, "أي مهنة؟")
            }
            "kidpuzzle" -> {
                ExtraQ("🧩 الألغاز المصوّرة", "❓", "ما الشيء الذي له أربع أرجل ولا يمشي؟", listOf("الطاولة", "الكلب", "السيارة", "الشجرة"), "الطاولة", "لغز")
            }
            "mathpic" -> {
                val a = 1 + rng.nextInt(5); val b = 1 + rng.nextInt(5)
                ExtraQ("➕ حساب بالصور", "🍎".repeat(a) + " + " + "🍏".repeat(b), "كم يساوي ${toEastern(a.toString())} + ${toEastern(b.toString())}؟", listOf(toEastern((a+b).toString()), toEastern((a+b+1).toString()), toEastern((a+b-1).toString()), toEastern((a+b+2).toString())).shuffled(rng), toEastern((a+b).toString()), "حساب")
            }
            else -> {
                val pool = listOf("compare", "math", "classify", "prophets", "spacequiz", "quranfill", "firstletter")
                buildQuestion(pool[round % pool.size]).copy(badge = "🏆 بطولة النجوم الشاملة")
            }
        }

        fun showRound() {
            val q = buildQuestion(kind)
            titleTv.text = "${q.badge}   •   النقاط: ${toEastern(wins.toString())}"
            bigTv.text = q.big
            bigTv.textSize = if (q.big.length > 14) 26f else 42f
            promptTv.text = q.prompt
            fbTv.text = ""
            optGrid.removeAllViews()
            speakArabic(q.speak)

            val cols = intArrayOf(COL_TEAL_DEEP, COL_ORANGE_DEEP, COL_EMERALD_DEEP, COL_PURPLE_DEEP)
            val rows = q.options.shuffled(rng).chunked(2)
            var firstBtn: View? = null
            rows.forEachIndexed { rIdx, pair ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                pair.forEachIndexed { cIdx, opt ->
                    val btn = TextView(this).apply {
                        text = opt
                        textSize = if (opt.length > 14) 17f else 22f
                        typeface = loadBold()
                        gravity = Gravity.CENTER
                        setTextColor(Color.WHITE)
                        setShadowLayer(2f, 0f, 1f, 0xAA000000.toInt())
                        isFocusable = true
                        isFocusableInTouchMode = true
                        isClickable = true
                        isSoundEffectsEnabled = false
                        setPadding(dp(12), dp(14), dp(12), dp(14))
                        applyBounceFocus(this, cols[(rIdx * 2 + cIdx) % cols.size], selected = false)
                        setOnClickListener {
                            if (gameLocked) return@setOnClickListener
                            if (opt == q.correct) {
                                wins++
                                round++
                                fbTv.text = "🌟 أحسنت يا بطل! الإجابة الصحيحة: «${q.correct}»"
                                fbTv.setTextColor(COL_EMERALD)
                                speakArabic("أحسنت يا بطل! إجابة رائعة")
                                if (wins % 3 == 0) addStars(3, "إنجاز رائع في ${q.badge}!")
                                gameLocked = true
                                handler.postDelayed({
                                    gameLocked = false
                                    if (activeGameTab == kind && currentSection == KidsSection.GAMES) showRound()
                                }, 1250L)
                            } else {
                                fbTv.text = "💡 ليست «$opt»، فكّر وجرّب مرة أخرى!"
                                fbTv.setTextColor(COL_GOLD)
                                speakArabic("حاول مرة أخرى")
                                bounceView(this, 0.92f)
                                handler.postDelayed({ bounceView(this, 1.0f) }, 160L)
                            }
                        }
                    }
                    if (firstBtn == null) firstBtn = btn
                    row.addView(btn, LinearLayout.LayoutParams(0, dp(72), 1f).apply {
                        setMargins(dp(8), dp(6), dp(8), dp(6))
                    })
                }
                optGrid.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            firstBtn?.post { firstBtn?.requestFocus() }
        }

        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        showRound()
    }

    private fun renderSpeedChallengeGame(stage: FrameLayout) {
        var score = 0
        var timeLeft = 20
        var targetIdx = rng.nextInt(9)
        var running = true
        val emojis = listOf("⭐", "🍎", "🎈", "🦋", "🍓", "🌸", "🚀", "🎁", "💎")
        val targetEmo = emojis[rng.nextInt(emojis.size)]

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val hud = TextView(this).apply {
            textSize = 19f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(8))
        }
        val grid = GridLayout(this).apply { columnCount = 3; rowCount = 3 }
        val tiles = ArrayList<TextView>(9)

        fun updateGrid() {
            hud.text = "⚡ اضغط على «$targetEmo» بأسرع وقت!   •   النقاط: ${toEastern(score.toString())}   •   الوقت: ${toEastern(timeLeft.toString())} ث"
            tiles.forEachIndexed { idx, tv ->
                val isTarget = idx == targetIdx
                tv.text = if (isTarget) targetEmo else "🌿"
                applyBounceFocus(tv, if (isTarget) 0xFFD97706.toInt() else 0xFF1E3A5F.toInt(), selected = false)
            }
        }

        for (i in 0 until 9) {
            val tv = TextView(this).apply {
                textSize = 38f
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setOnClickListener {
                    if (!running) {
                        score = 0; timeLeft = 20; running = true; targetIdx = rng.nextInt(9); updateGrid()
                        return@setOnClickListener
                    }
                    if (i == targetIdx) {
                        score++
                        targetIdx = (targetIdx + 1 + rng.nextInt(8)) % 9
                        if (score == 10) addStars(3, "سريع كالبرق!")
                        updateGrid()
                    } else {
                        bounceView(this, 0.88f)
                        handler.postDelayed({ bounceView(this, 1.0f) }, 140L)
                    }
                }
            }
            tiles.add(tv)
            grid.addView(tv, GridLayout.LayoutParams().apply {
                width = 0; height = 0
                columnSpec = GridLayout.spec(i % 3, 1f)
                rowSpec = GridLayout.spec(i / 3, 1f)
                setMargins(dp(8), dp(8), dp(8), dp(8))
            })
        }

        col.addView(hud)
        col.addView(grid, LinearLayout.LayoutParams(dp(420), 0, 1f))
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        updateGrid()
        tiles.firstOrNull()?.post { tiles.firstOrNull()?.requestFocus() }

        val ticker = object : Runnable {
            override fun run() {
                if (isFinishing || isDestroyed || currentSection != KidsSection.GAMES || activeGameTab != "speed") return
                if (running) {
                    timeLeft--
                    if (timeLeft <= 0) {
                        running = false
                        hud.text = "🏁 انتهى الوقت! نتيجتك: ${toEastern(score.toString())} — اضغط أي مربع لإعادة التحدي"
                        addStars(if (score >= 8) 3 else 1, "أنهيت تحدي السرعة!")
                    } else {
                        hud.text = "⚡ اضغط على «$targetEmo» بأسرع وقت!   •   النقاط: ${toEastern(score.toString())}   •   الوقت: ${toEastern(timeLeft.toString())} ث"
                    }
                }
                handler.postDelayed(this, 1000L)
            }
        }
        handler.postDelayed(ticker, 1000L)
    }

    private fun renderWuduOrderGame(stage: FrameLayout) {
        val steps = listOf(
            "١. النية وبسم الله وغسل الكفين",
            "٢. المضمضة والاستنشاق ثلاثاً",
            "٣. غسل الوجه كاملاً ثلاثاً",
            "٤. غسل اليدين إلى المرفقين",
            "٥. مسح الرأس والأذنين",
            "٦. غسل الرجلين إلى الكعبين"
        )
        var nextExpected = 0
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val titleTv = TextView(this).apply {
            text = "💧 رتّب خطوات الوضوء بالترتيب الصحيح! (اضغط الخطوة رقم ١ أولاً)"
            textSize = 18.5f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(8))
        }
        val fbTv = TextView(this).apply {
            textSize = 16.5f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(6))
        }
        val grid = GridLayout(this).apply { columnCount = 2; rowCount = 3 }

        fun rebuild() {
            nextExpected = 0
            grid.removeAllViews()
            fbTv.text = "اختر الخطوة الأولى للوضوء..."
            fbTv.setTextColor(0xFFBAE6FD.toInt())
            val shuffled = steps.indices.toList().shuffled(rng)
            var first: View? = null
            shuffled.forEachIndexed { idx, stepIdx ->
                val cleanLbl = steps[stepIdx].substringAfter(". ")
                val btn = TextView(this).apply {
                    text = cleanLbl
                    textSize = 16.5f
                    typeface = loadBold()
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    isSoundEffectsEnabled = false
                    applyBounceFocus(this, COL_TEAL_DEEP, selected = false)
                    setOnClickListener {
                        if (stepIdx == nextExpected) {
                            text = "✓ ${steps[stepIdx]}"
                            applyBounceFocus(this, COL_EMERALD_DEEP, selected = true)
                            isEnabled = false
                            nextExpected++
                            speakArabic("أحسنت! $cleanLbl")
                            if (nextExpected >= steps.size) {
                                fbTv.text = "🎉 ما شاء الله! رتّبت خطوات الوضوء كلها بشكل صحيح!"
                                fbTv.setTextColor(COL_EMERALD)
                                addStars(4, "بطل الوضوء الصحيح!")
                                handler.postDelayed({
                                    if (activeGameTab == "wuduorder" && currentSection == KidsSection.GAMES) rebuild()
                                }, 1800L)
                            } else {
                                fbTv.text = "ممتاز! اختر الخطوة رقم ${toEastern((nextExpected + 1).toString())} الآن"
                                fbTv.setTextColor(COL_EMERALD)
                            }
                        } else {
                            fbTv.text = "💡 هذه ليست الخطوة التالية! ابحث عن الخطوة رقم ${toEastern((nextExpected + 1).toString())}"
                            fbTv.setTextColor(COL_GOLD)
                            speakArabic("حاول مرة أخرى بالترتيب الصحيح")
                        }
                    }
                }
                if (first == null) first = btn
                grid.addView(btn, GridLayout.LayoutParams().apply {
                    width = 0; height = 0
                    columnSpec = GridLayout.spec(idx % 2, 1f)
                    rowSpec = GridLayout.spec(idx / 2, 1f)
                    setMargins(dp(8), dp(6), dp(8), dp(6))
                })
            }
            first?.post { first?.requestFocus() }
        }

        col.addView(titleTv)
        col.addView(fbTv)
        col.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        stage.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        rebuild()
    }

    // ---------------------------------------------------------------------------------------------
    // STAR REWARDS & CELEBRATION
    // ---------------------------------------------------------------------------------------------
    private fun getStars(): Int = KidsStore.getIntSafely(KidsStore.prefs(this), KidsStore.KEY_KIDS_STARS, 0)

    private fun addStars(delta: Int, msg: String) {
        val next = getStars() + delta
        KidsStore.updatePrefs(this, mapOf(KidsStore.KEY_KIDS_STARS to next), broadcast = false)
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
    // ---------------------------------------------------------------------------------------------
    // SAFE ERROR SCREEN: never frozen, never behind a parental gate.
    // BACK exits to the launcher immediately; OK restarts MainActivity cleanly.
    // ---------------------------------------------------------------------------------------------
    private fun summarizeKidsError(t: Throwable?): String {
        if (t == null) return "خطأ غير معروف"
        val name = t.javaClass.simpleName ?: "Error"
        val msg = (t.message ?: "").trim().lineSequence().firstOrNull().orEmpty().take(150)
        return if (msg.isEmpty()) name else "$name: $msg"
    }

    private fun finishKidsWithoutGate() {
        kidsErrorShown = false
        try { finish() } catch (_: Throwable) { }
    }

    private fun restartMainCleanlyFromKids() {
        if (kidsRestarting) return
        kidsRestarting = true
        kidsErrorShown = false
        var started = false
        try {
            val i = Intent(this, KidsActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(i)
            started = true
        } catch (_: Throwable) { }
        kidsRestarting = false
        if (started) {
            finishKidsWithoutGate()
        } else {
            try { finish() } catch (_: Throwable) { }
        }
    }

    private fun showKidsErrorScreen(t: Throwable?, headline: String = "تعذّر تحميل الشاشة") {
        kidsErrorShown = true
        val summary = summarizeKidsError(t)
        try {
            java.io.File(filesDir, "kids_crash_last.txt").writeText(
                headline + "\n" + (if (t != null) android.util.Log.getStackTraceString(t) else summary)
            )
        } catch (_: Throwable) { }
        try { stopActiveMedia() } catch (_: Throwable) { }

        val screen = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            keepScreenOn = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0E233A.toInt(), 0xFF1A2552.toInt(), 0xFF0F2D3A.toInt())
            )
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { restartMainCleanlyFromKids() }
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(28), dp(28), dp(28), dp(28))
        }
        col.addView(TextView(this).apply {
            text = "🌟 واحة الأطفال"
            textSize = 24f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
        })
        col.addView(TextView(this).apply {
            text = headline
            textSize = 19f
            typeface = loadBold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
        })
        col.addView(TextView(this).apply {
            text = summary
            textSize = 12.5f
            setTextColor(0xFFFCA5A5.toInt())
            gravity = Gravity.CENTER
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(12), dp(6), dp(12), dp(6))
        })
        val retry = TextView(this).apply {
            text = "إعادة المحاولة (OK)"
            textSize = 18f
            typeface = loadBold()
            gravity = Gravity.CENTER
            setTextColor(0xFF1F1600.toInt())
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(COL_GOLD, COL_ORANGE_DEEP)
            ).apply {
                cornerRadius = dpF(18f)
                setStroke(dp(2), Color.WHITE)
            }
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { restartMainCleanlyFromKids() }
        }
        col.addView(retry, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
        col.addView(TextView(this).apply {
            text = "اضغط BACK للرجوع إلى الشاشة الرئيسية"
            textSize = 12.5f
            setTextColor(0xFFBAE6FD.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        screen.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        try { setContentView(screen) } catch (_: Throwable) { }
        try { retry.requestFocus() } catch (_: Throwable) { }
        handler.post { try { retry.requestFocus() } catch (_: Throwable) { } }
    }

    private fun handleKidsErrorKey(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> finishKidsWithoutGate()
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> restartMainCleanlyFromKids()
            }
        }
        return true
    }

    private fun requestExitWithParentalGate() {
        // Never trap the user behind the parental gate when the screen failed to load.
        if (kidsErrorShown) { finishKidsWithoutGate(); return }
        val sp = KidsStore.prefs(this)
        val lockOn = KidsStore.getBooleanSafely(sp, KidsStore.KEY_KIDS_PARENTAL_LOCK, true)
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
        val previousFocus = currentFocus
        val sp = KidsStore.prefs(this)
        val mode = KidsStore.getStringSafely(sp, KidsStore.KEY_KIDS_LOCK_MODE, "math")
        val targetPin = KidsStore.getStringSafely(sp, KidsStore.KEY_KIDS_PIN, "1234").ifBlank { "1234" }

        val dialog = Dialog(this).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        var unlockedOk = false
        val wrappedUnlock: () -> Unit = {
            unlockedOk = true
            onUnlocked()
        }
        dialog.setOnDismissListener {
            if (unlockedOk) return@setOnDismissListener
            val restoreTarget = previousFocus?.takeIf { it.isAttachedToWindow && it != exitBtn && it != homeBackBtn }
                ?: prevActionBtn.takeIf { it.isAttachedToWindow && it.visibility == View.VISIBLE }
            restoreTarget?.post { try { restoreTarget.requestFocus() } catch (_: Throwable) { } }
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xF815233E.toInt(), 0xF80F172A.toInt())).apply {
                cornerRadius = dpF(24f)
                setStroke(dp(2.5f), COL_GOLD)
            }
        }
        card.addView(TextView(this).apply {
            text = "🔒 $title"
            textSize = 22f
            typeface = loadBold()
            setTextColor(COL_GOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        })

        if (mode == "pin") {
            val entered = StringBuilder()
            val display = TextView(this).apply {
                text = "○  ○  ○  ○"
                textSize = 28f
                typeface = loadBold()
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, dp(16))
            }
            card.addView(display)
            fun updateDots() {
                display.text = (0 until 4).joinToString("  ") { if (it < entered.length) "●" else "○" }
            }
            val kp = GridLayout(this).apply { columnCount = 3; layoutDirection = View.LAYOUT_DIRECTION_LTR }
            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "✓")
            keys.forEach { k ->
                val btn = TextView(this).apply {
                    text = k
                    textSize = 22f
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
                                    wrappedUnlock()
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
                            wrappedUnlock()
                        }
                    }
                }
                kp.addView(btn, GridLayout.LayoutParams().apply {
                    width = dp(96); height = dp(56)
                    setMargins(dp(6), dp(6), dp(6), dp(6))
                })
            }
            card.addView(kp)
        } else {
            val a = 4 + rng.nextInt(8)
            val b = 3 + rng.nextInt(7)
            val ans = a + b
            card.addView(TextView(this).apply {
                text = "للتأكد أنك أحد الوالدين، ما هو ناتج المسألة التالية؟"
                textSize = 15.5f
                setTextColor(0xFFCBD5E1.toInt())
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(6))
            })
            card.addView(TextView(this).apply {
                text = "$a  +  $b  =  ؟"
                textSize = 30f
                typeface = loadBold()
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(12), dp(20), dp(12))
                background = GradientDrawable().apply {
                    cornerRadius = dpF(16f)
                    setColor(0x33FBBF24)
                    setStroke(dp(1.5f), COL_GOLD)
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4); bottomMargin = dp(18) })
            val opts = mutableListOf(ans, ans + 2, ans - 1, ans + 4).shuffled(rng)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            opts.forEach { v ->
                val bView = makeBounceBtn(v.toString(), COL_TEAL, COL_TEAL_DEEP) {
                    if (v == ans) {
                        dialog.dismiss()
                        wrappedUnlock()
                    } else {
                        Toast.makeText(this, "إجابة غير صحيحة — حاول مجدداً", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        showParentalGateDialog(title, onUnlocked)
                    }
                }.apply {
                    textSize = 22f
                    minWidth = dp(82)
                    setPadding(dp(16), dp(14), dp(16), dp(14))
                }
                row.addView(bView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(6); marginEnd = dp(6)
                })
            }
            card.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val cancel = makeBounceBtn("إلغاء", COL_ORANGE, COL_ORANGE_DEEP) { dialog.dismiss() }.apply {
            textSize = 16f
            setPadding(dp(28), dp(10), dp(28), dp(10))
        }
        card.addView(cancel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18) })
        dialog.setContentView(card)
        dialog.show()
        // Explicitly enforce minimum 420dp width (460dp target on TV screens) with WRAP_CONTENT height
        val screenW = resources.displayMetrics.widthPixels
        val targetW = minOf(maxOf(dp(460), (screenW * 0.56f).toInt()), screenW - dp(40))
        dialog.window?.setLayout(targetW, ViewGroup.LayoutParams.WRAP_CONTENT)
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
        // Focus trap: prevent D-Pad from leaking into controls behind the rest screen.
        mainCol.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFC0B1830.toInt(), 0xFC1B1848.toInt()))
            isClickable = true
            isFocusable = false
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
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
        val btnExtend = makeBounceBtn("⏱ تمديد ١٥ دقيقة (للوالدين)", COL_EMERALD, COL_EMERALD_DEEP) {
            showParentalGateDialog("تمديد وقت المشاهدة") {
                mainCol.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                rootFrame.removeView(overlay)
                breakScreenShown = false
                timerSecondsLeft = 15 * 60
                updateTimerBadge()
                handler.postDelayed(timerRunnable, 1000L)
            }
        }
        val btnExitToHome = makeBounceBtn("↩ خروج للرئيسية", COL_ROSE, COL_ROSE_DEEP) {
            requestExitWithParentalGate()
        }
        row.addView(btnExtend, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(12) })
        row.addView(btnExitToHome)
        overlay.addView(row)
        rootFrame.addView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        overlay.post { btnExitToHome.requestFocus() }
    }

    // ---------------------------------------------------------------------------------------------
    // ONLINE STORIES CACHE & TTS
    // ---------------------------------------------------------------------------------------------
    private fun loadStoriesWithCache(): List<KidsDataEngine.KidsStory> =
        KidsDataEngine.getCachedStories(this, storyCategory)

    private fun fetchOnlineStoriesAsync() {
        val cat = storyCategory
        KidsDataEngine.fetchOpenStorybookLibraryAsync(this, cat, 0) { updated, more ->
            storyCloudPage[cat] = 1
            storyHasMore[cat] = more
            handler.post {
                if (!isFinishing && !isDestroyed && storyCategory == cat) {
                    storiesCatalog = updated
                    if (currentSection == KidsSection.STORIES) renderStories()
                }
            }
        }
        KidsDataEngine.refreshCloudTriviaBonusAsync(this)
    }

    private fun initAnimalSoundPool() {
        animalSoundPool = SoundPool.Builder().setMaxStreams(4).build()
        val pool = animalSoundPool ?: return
        // Load any bundled animal_<id>.mp3 from res/raw (0ms playback).
        KidsDataEngine.animalLearningItems.forEach { entry ->
            try {
                val resId = resources.getIdentifier("animal_${entry.id}", "raw", packageName)
                if (resId != 0) {
                    val sid = pool.load(this, resId, 1)
                    animalSoundPoolIds[entry.id] = sid
                }
            } catch (_: Throwable) { }
        }
    }

    private fun playAnimalSoundPool(id: String) {
        val pool = animalSoundPool ?: return
        val sid = animalSoundPoolIds[id] ?: return
        try { pool.play(sid, 1f, 1f, 1, 0, 1f) } catch (_: Throwable) { }
    }

    private fun initTts() {
        try {
            val onInit = TextToSpeech.OnInitListener { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale("ar"))
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    if (ttsReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        val bestArVoice = tts?.voices
                            ?.filter { it.locale.language == "ar" }
                            ?.sortedByDescending { it.quality }
                            ?.firstOrNull { it.name.contains("google", ignoreCase = true) }
                            ?: tts?.voices?.filter { it.locale.language == "ar" }?.sortedByDescending { it.quality }?.firstOrNull()
                        if (bestArVoice != null) {
                            try { tts?.voice = bestArVoice } catch (_: Throwable) { }
                        }
                    }
                    tts?.setSpeechRate(0.88f)
                    tts?.setPitch(1.05f)
                }
            }
            tts = try { TextToSpeech(this, onInit, "com.google.android.tts") } catch (_: Throwable) { TextToSpeech(this, onInit) }
        } catch (_: Throwable) { ttsReady = false }
    }

    /**
     * Natural Cloud Neural Arabic TTS with short sentence chunking, disk caching, next-chunk pre-fetch,
     * 0.90x child-friendly speech pace, and seamless fallback to on-device Android TTS when offline.
     */
    private fun speakNaturalArabicChunks(
        text: String,
        allowEstimatedFallback: Boolean = false,
        onAllDone: (() -> Unit)? = null
    ) {
        stopSpeechOnly()
        val chunks = KidsDataEngine.splitArabicIntoTtsChunks(text, maxLen = 140)
        if (chunks.isEmpty()) {
            onAllDone?.invoke()
            return
        }
        val myGen = cloudTtsGen
        var doneFired = false

        fun fireAllDoneOnce() {
            if (doneFired || myGen != cloudTtsGen || isFinishing || isDestroyed) return
            doneFired = true
            storyFallbackTimer?.let { handler.removeCallbacks(it) }
            storyFallbackTimer = null
            onAllDone?.invoke()
        }

        fun scheduleEstimatedTimer(remainingText: String) {
            if (onAllDone == null || !allowEstimatedFallback) {
                fireAllDoneOnce()
                return
            }
            storyFallbackTimer?.let { handler.removeCallbacks(it) }
            val estMs = (remainingText.length * 72L).coerceIn(3200L, 16000L)
            val r = Runnable { fireAllDoneOnce() }
            storyFallbackTimer = r
            handler.postDelayed(r, estMs)
        }

        fun fallbackLocalTts(remainingText: String) {
            if (myGen != cloudTtsGen || isFinishing || isDestroyed) return
            if (!ttsReady || tts == null) {
                scheduleEstimatedTimer(remainingText)
                return
            }
            val uttId = "kids_fb_${System.currentTimeMillis()}"
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onError(utteranceId: String?) {
                    if (utteranceId == uttId) handler.post { fireAllDoneOnce() }
                }
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == uttId) handler.post { fireAllDoneOnce() }
                }
            })
            val speakRes = speakLocalAndroidTts(remainingText, uttId)
            if (speakRes == TextToSpeech.ERROR) {
                scheduleEstimatedTimer(remainingText)
            } else {
                // Safety watchdog in case an Android TV TTS engine omits onDone
                storyFallbackTimer?.let { handler.removeCallbacks(it) }
                val watchdogMs = (remainingText.length * 105L + 3500L).coerceIn(5000L, 26000L)
                val wd = Runnable { fireAllDoneOnce() }
                storyFallbackTimer = wd
                handler.postDelayed(wd, watchdogMs)
            }
        }

        fun playChunk(idx: Int) {
            if (myGen != cloudTtsGen || isFinishing || isDestroyed) return
            if (idx >= chunks.size) {
                fireAllDoneOnce()
                return
            }
            val chunk = chunks[idx]
            chunks.getOrNull(idx + 1)?.let { KidsDataEngine.prefetchNaturalArabicTts(this, it) }
            KidsDataEngine.fetchNaturalArabicTtsFileAsync(this, chunk) { mp3File ->
                handler.post {
                    if (myGen != cloudTtsGen || isFinishing || isDestroyed) return@post
                    if (mp3File == null || !mp3File.exists()) {
                        fallbackLocalTts(chunks.subList(idx, chunks.size).joinToString(" "))
                        return@post
                    }
                    try {
                        try { cloudTtsPlayer?.release() } catch (_: Throwable) { }
                        val mp = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            setDataSource(mp3File.absolutePath)
                            setOnPreparedListener { ready ->
                                if (myGen != cloudTtsGen) {
                                    try { ready.release() } catch (_: Throwable) { }
                                    return@setOnPreparedListener
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    try {
                                        ready.playbackParams = PlaybackParams().setSpeed(0.90f)
                                    } catch (_: Throwable) { }
                                }
                                ready.start()
                            }
                            setOnCompletionListener { finished ->
                                try { finished.release() } catch (_: Throwable) { }
                                if (cloudTtsPlayer === finished) cloudTtsPlayer = null
                                handler.post {
                                    if (myGen == cloudTtsGen) playChunk(idx + 1)
                                }
                            }
                            setOnErrorListener { failed, _, _ ->
                                try { failed.release() } catch (_: Throwable) { }
                                if (cloudTtsPlayer === failed) cloudTtsPlayer = null
                                handler.post {
                                    if (myGen == cloudTtsGen) fallbackLocalTts(chunks.subList(idx, chunks.size).joinToString(" "))
                                }
                                true
                            }
                            prepareAsync()
                        }
                        cloudTtsPlayer = mp
                    } catch (_: Throwable) {
                        fallbackLocalTts(chunks.subList(idx, chunks.size).joinToString(" "))
                    }
                }
            }
        }
        playChunk(0)
    }

    private fun speakArabic(text: String, uttId: String = "kids_${System.currentTimeMillis()}") {
        if (text.isBlank()) return
        speakNaturalArabicChunks(text, allowEstimatedFallback = false, onAllDone = null)
    }

    private fun speakLocalAndroidTts(text: String, uttId: String): Int {
        if (!ttsReady || text.isBlank()) return TextToSpeech.ERROR
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, uttId) ?: TextToSpeech.ERROR
            } else {
                @Suppress("DEPRECATION")
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null) ?: TextToSpeech.ERROR
            }
        } catch (_: Throwable) {
            TextToSpeech.ERROR
        }
    }

    // ---------------------------------------------------------------------------------------------
    // UI HELPERS
    // ---------------------------------------------------------------------------------------------
    private fun colorForSymbol(sym: String): Int = when (sym) {
        "🔴" -> 0xFFEF4444.toInt()
        "🟢" -> 0xFF10B981.toInt()
        "🔵" -> 0xFF3B82F6.toInt()
        "🟡" -> 0xFFFACC15.toInt()
        "🟠" -> 0xFFF97316.toInt()
        "🟣" -> 0xFF8B5CF6.toInt()
        "⚫" -> 0xFF1F2937.toInt()
        "⚪" -> 0xFFF8FAFC.toInt()
        "🔺", "▲" -> 0xFFEF4444.toInt()
        "🟦", "■" -> 0xFF3B82F6.toInt()
        "⭐", "★" -> 0xFFFACC15.toInt()
        "❤️", "♥" -> 0xFFEC4899.toInt()
        "🔶", "◆" -> 0xFFF97316.toInt()
        "●" -> 0xFF10B981.toInt()
        "☀" -> 0xFF8B5CF6.toInt()
        "☾" -> 0xFF06B6D4.toInt()
        else -> COL_TEAL_DEEP
    }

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
        val idle = pillBg(if (selected) baseColor else KidsRes.withAlpha(baseColor, 0.36f), if (selected) Color.WHITE else baseColor, if (selected) 2 else 1)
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

    private fun loadBold(): Typeface = KidsRes.getFont(this, "tajawal", bold = true)
    private fun loadArabicReaderFont(): Typeface = KidsRes.getFont(this, "amiri", bold = false)
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density
    private fun toEastern(s: String): String = KidsRes.localizeDigits(s, true)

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
        if (kidsErrorShown) return handleKidsErrorKey(event)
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

    @Deprecated("Back is handled in dispatchKeyEvent")
    override fun onBackPressed() {
        if (kidsErrorShown) { finishKidsWithoutGate(); return }
        super.onBackPressed()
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

    /**
     * Rich 0ms Custom Native Vector/Canvas Storybook Scene Painter.
     * Renders joyful, story-specific illustrations for every prophet, adventure & educational story
     * WITHOUT depicting prophet faces (honoring Islamic tradition).
     */
    private class StorybookCanvasView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private var storyId = ""
        private var storyTitle = ""
        private var category = "religious"
        private var pageIdx = 0
        private var paragraphText = ""

        fun setScene(id: String, title: String, cat: String, idx: Int, para: String) {
            storyId = id
            storyTitle = title
            category = cat
            pageIdx = idx
            paragraphText = para
            invalidate()
        }

        private fun drawSky(canvas: Canvas, w: Float, h: Float, colors: IntArray) {
            paint.style = Paint.Style.FILL
            paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, h, colors, null, android.graphics.Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
        }

        private fun drawStars(canvas: Canvas, w: Float, h: Float, count: Int = 18, alpha: Int = 210) {
            paint.color = Color.argb(alpha, 255, 250, 220)
            for (i in 0 until count) {
                val sx = ((i * 197 + pageIdx * 53) % 94 + 3) / 100f * w
                val sy = ((i * 89 + pageIdx * 29) % 44 + 4) / 100f * h
                val sr = if (i % 3 == 0) 4.2f else 2.4f
                canvas.drawCircle(sx, sy, sr, paint)
            }
        }

        private fun drawGoldenStar(canvas: Canvas, cx: Float, cy: Float, r: Float, col: Int = 0xFFFDE047.toInt()) {
            paint.color = col
            val p = Path()
            for (i in 0 until 10) {
                val ang = -Math.PI / 2.0 + i * Math.PI / 5.0
                val rad = if (i % 2 == 0) r else r * 0.44f
                val x = cx + (Math.cos(ang) * rad).toFloat()
                val y = cy + (Math.sin(ang) * rad).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            canvas.drawPath(p, paint)
        }

        private fun drawCrescent(canvas: Canvas, cx: Float, cy: Float, r: Float, skyColor: Int) {
            paint.color = 0x38FEF08A.toInt()
            canvas.drawCircle(cx, cy, r * 1.9f, paint)
            paint.color = 0xFFFFFBEB.toInt()
            canvas.drawCircle(cx, cy, r, paint)
            paint.color = skyColor
            canvas.drawCircle(cx + r * 0.36f, cy - r * 0.22f, r * 0.84f, paint)
        }

        private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, s: Float, col: Int = 0x48FFFFFF.toInt()) {
            paint.color = col
            canvas.drawCircle(cx, cy, 24f * s, paint)
            canvas.drawCircle(cx - 22f * s, cy + 7f * s, 18f * s, paint)
            canvas.drawCircle(cx + 22f * s, cy + 7f * s, 20f * s, paint)
        }

        private fun drawPalm(canvas: Canvas, bx: Float, by: Float, height: Float) {
            strokePaint.color = 0xFF78350F.toInt()
            strokePaint.strokeWidth = 9f
            val trunk = Path().apply {
                moveTo(bx, by)
                quadTo(bx + 12f, by - height * 0.5f, bx + 4f, by - height)
            }
            canvas.drawPath(trunk, strokePaint)
            val tx = bx + 4f
            val ty = by - height
            paint.color = 0xFF15803D.toInt()
            listOf(-42f to -14f, -34f to 10f, 40f to -12f, 34f to 14f, 0f to -28f).forEach { (dx, dy) ->
                val leaf = Path().apply {
                    moveTo(tx, ty)
                    quadTo(tx + dx * 0.6f, ty + dy - 16f, tx + dx, ty + dy + 8f)
                    quadTo(tx + dx * 0.5f, ty + dy, tx, ty)
                }
                canvas.drawPath(leaf, paint)
            }
        }

        private fun drawDove(canvas: Canvas, cx: Float, cy: Float, s: Float, withOlive: Boolean = false) {
            paint.color = 0xFFFFFBF5.toInt()
            val body = Path().apply {
                moveTo(cx - 24f * s, cy)
                quadTo(cx, cy - 22f * s, cx + 22f * s, cy - 4f * s)
                quadTo(cx + 6f * s, cy + 12f * s, cx - 24f * s, cy)
            }
            canvas.drawPath(body, paint)
            val wing = Path().apply {
                moveTo(cx - 4f * s, cy - 4f * s)
                quadTo(cx - 18f * s, cy - 30f * s, cx - 2f * s, cy - 20f * s)
                quadTo(cx + 8f * s, cy - 12f * s, cx - 4f * s, cy - 4f * s)
            }
            canvas.drawPath(wing, paint)
            if (withOlive) {
                strokePaint.color = 0xFF22C55E.toInt()
                strokePaint.strokeWidth = 3f * s
                canvas.drawLine(cx + 22f * s, cy - 4f * s, cx + 36f * s, cy + 4f * s, strokePaint)
                paint.color = 0xFF4ADE80.toInt()
                canvas.drawCircle(cx + 34f * s, cy + 2f * s, 4f * s, paint)
            }
        }

        private fun drawWaves(canvas: Canvas, w: Float, h: Float, baseY: Float, col1: Int, col2: Int) {
            val shift = (pageIdx % 4) * 28f
            paint.color = col1
            val wave1 = Path().apply {
                moveTo(0f, h)
                lineTo(0f, baseY)
                var x = -shift
                while (x < w + 120f) {
                    quadTo(x + 40f, baseY - 18f, x + 80f, baseY)
                    quadTo(x + 120f, baseY + 18f, x + 160f, baseY)
                    x += 160f
                }
                lineTo(w, h)
                close()
            }
            canvas.drawPath(wave1, paint)
            paint.color = col2
            val wave2 = Path().apply {
                moveTo(0f, h)
                lineTo(0f, baseY + 34f)
                var x = -shift + 55f
                while (x < w + 140f) {
                    quadTo(x + 45f, baseY + 16f, x + 90f, baseY + 34f)
                    quadTo(x + 135f, baseY + 52f, x + 180f, baseY + 34f)
                    x += 180f
                }
                lineTo(w, h)
                close()
            }
            canvas.drawPath(wave2, paint)
        }

        /** Removes tashkeel/tatweel and unifies alef/ya/ta-marbuta so scene matching survives diacritics. */
        private fun normalizeArabicForScene(raw: String): String {
            val stripped = raw.replace(Regex("[\\u064B-\\u065F\\u0670\\u0640\\u06D6-\\u06ED]"), "")
            val sb = StringBuilder(stripped.length)
            for (ch in stripped) {
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                    'ى' -> sb.append('ي')
                    'ة' -> sb.append('ه')
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        override fun onDraw(canvas: Canvas) {
            try {
                drawSceneSafe(canvas)
            } catch (_: Throwable) {
                try { canvas.drawColor(0xFF0B1530.toInt()) } catch (_: Throwable) { }
            }
        }

        private fun drawSceneSafe(canvas: Canvas) {
            val rawW = width.toFloat().coerceAtLeast(1f)
            val rawH = height.toFloat().coerceAtLeast(1f)
            // Resolution-independent design space (960x540): scale uniformly to any TV/phone panel size.
            val scale = minOf(rawW / 960f, rawH / 540f).coerceAtLeast(0.01f)
            canvas.drawColor(0xFF0B1530.toInt())
            canvas.save()
            try {
            canvas.translate((rawW - 960f * scale) * 0.5f, (rawH - 540f * scale) * 0.5f)
            canvas.scale(scale, scale)
            val w = 960f
            val h = 540f
            val idLow = storyId.lowercase()
            val combined = normalizeArabicForScene("$storyTitle $paragraphText")

            when {
                // 1) Prophet Nuh: Grand wooden ark, ocean waves, rainbow, white dove with olive twig
                idLow.contains("nuh") || combined.contains("نوح") || combined.contains("سفينه") -> {
                    val isCalm = pageIdx >= 6 || combined.contains("قوس") || combined.contains("حمامه") || combined.contains("رست")
                    drawSky(
                        canvas, w, h,
                        if (isCalm) intArrayOf(0xFF0284C7.toInt(), 0xFF38BDF8.toInt(), 0xFFFEF08A.toInt())
                        else intArrayOf(0xFF0F2942.toInt(), 0xFF1E4E79.toInt(), 0xFF60A5FA.toInt())
                    )
                    if (isCalm) {
                        val rbCols = intArrayOf(0x99EF4444.toInt(), 0x99F97316.toInt(), 0x99FACC15.toInt(), 0x9922C55E.toInt(), 0x9938BDF8.toInt())
                        strokePaint.strokeWidth = 10f
                        rbCols.forEachIndexed { i, c ->
                            strokePaint.color = c
                            val pad = i * 11f
                            canvas.drawArc(w * 0.14f + pad, h * 0.14f + pad, w * 0.86f - pad, h * 0.96f - pad, 180f, 180f, false, strokePaint)
                        }
                        paint.color = 0xFFFDE047.toInt()
                        canvas.drawCircle(w * 0.80f, h * 0.22f, minOf(w, h) * 0.08f, paint)
                    } else {
                        drawCloud(canvas, w * 0.26f, h * 0.18f, 1.8f, 0x70CBD5E1.toInt())
                        drawCloud(canvas, w * 0.72f, h * 0.16f, 1.9f, 0x70CBD5E1.toInt())
                    }
                    // Wooden Ark silhouette
                    val ax = w * 0.48f + ((pageIdx % 3) - 1) * w * 0.05f
                    val ay = h * 0.56f
                    paint.color = 0xFF92400E.toInt()
                    val hull = Path().apply {
                        moveTo(ax - 150f, ay - 16f)
                        lineTo(ax + 150f, ay - 16f)
                        lineTo(ax + 108f, ay + 48f)
                        lineTo(ax - 108f, ay + 48f)
                        close()
                    }
                    canvas.drawPath(hull, paint)
                    paint.color = 0xFFB45309.toInt()
                    canvas.drawRect(ax - 88f, ay - 62f, ax + 88f, ay - 14f, paint)
                    paint.color = 0xFF78350F.toInt()
                    val roof = Path().apply {
                        moveTo(ax - 104f, ay - 60f)
                        lineTo(ax, ay - 106f)
                        lineTo(ax + 104f, ay - 60f)
                        close()
                    }
                    canvas.drawPath(roof, paint)
                    paint.color = 0xFFFDE68A.toInt()
                    for (win in -2..2) canvas.drawCircle(ax + win * 28f, ay - 38f, 7f, paint)
                    drawDove(canvas, w * 0.28f, h * 0.32f, 1.15f, withOlive = true)
                    drawDove(canvas, w * 0.70f, h * 0.28f, 0.9f, withOlive = false)
                    drawWaves(canvas, w, h, h * 0.60f, 0xDD0369A1.toInt(), 0xEE0C4A6E.toInt())
                }

                // 2) Prophet Yunus: Friendly blue whale, turquoise waves, moonlit stars, gourd vine shore
                idLow.contains("yunus") || combined.contains("يونس") || combined.contains("الحوت") -> {
                    val hasGourd = pageIdx >= 7 || combined.contains("يقطين") || combined.contains("شاطئ")
                    drawSky(
                        canvas, w, h,
                        if (hasGourd) intArrayOf(0xFF0EA5E9.toInt(), 0xFF38BDF8.toInt(), 0xFFFEF3C7.toInt())
                        else intArrayOf(0xFF0B193D.toInt(), 0xFF153B6B.toInt(), 0xFF0E7490.toInt())
                    )
                    if (!hasGourd) {
                        drawStars(canvas, w, h, 24)
                        drawCrescent(canvas, w * 0.20f, h * 0.20f, minOf(w, h) * 0.08f, 0xFF0B193D.toInt())
                    } else {
                        paint.color = 0xFFFDE047.toInt()
                        canvas.drawCircle(w * 0.22f, h * 0.20f, minOf(w, h) * 0.08f, paint)
                    }
                    // Friendly giant blue whale
                    val wx = w * 0.56f
                    val wy = h * 0.54f
                    paint.color = 0xFF2563EB.toInt()
                    canvas.drawOval(wx - 150f, wy - 64f, wx + 130f, wy + 74f, paint)
                    // Tail fluke
                    val tail = Path().apply {
                        moveTo(wx + 115f, wy)
                        lineTo(wx + 190f, wy - 56f)
                        quadTo(wx + 160f, wy, wx + 190f, wy + 52f)
                        close()
                    }
                    canvas.drawPath(tail, paint)
                    // Light belly & cute eye
                    paint.color = 0xFF93C5FD.toInt()
                    canvas.drawArc(wx - 135f, wy + 2f, wx + 90f, wy + 70f, 0f, 180f, true, paint)
                    paint.color = Color.WHITE
                    canvas.drawCircle(wx - 92f, wy - 8f, 9f, paint)
                    paint.color = 0xFF0F172A.toInt()
                    canvas.drawCircle(wx - 95f, wy - 8f, 5f, paint)
                    // Water spout
                    strokePaint.color = 0xCCBAE6FD.toInt()
                    strokePaint.strokeWidth = 6f
                    canvas.drawArc(wx - 88f, wy - 126f, wx - 40f, wy - 60f, 200f, 110f, false, strokePaint)
                    canvas.drawArc(wx - 44f, wy - 126f, wx + 4f, wy - 60f, 230f, 110f, false, strokePaint)
                    drawWaves(canvas, w, h, h * 0.58f, 0xCC0D9488.toInt(), 0xEE0F4C5C.toInt())
                    if (hasGourd) {
                        // Gentle sandy island with lush green gourd vine
                        paint.color = 0xFFD97706.toInt()
                        canvas.drawArc(-80f, h * 0.56f, w * 0.44f, h * 0.92f, 180f, 180f, true, paint)
                        paint.color = 0xFF16A34A.toInt()
                        canvas.drawCircle(w * 0.14f, h * 0.58f, 36f, paint)
                        canvas.drawCircle(w * 0.21f, h * 0.57f, 30f, paint)
                        paint.color = 0xFFF97316.toInt()
                        canvas.drawCircle(w * 0.17f, h * 0.61f, 14f, paint)
                    }
                }

                // 3) Prophet Ibrahim: Starry desert night, shooting star, crescent moon, rising sun & oasis
                idLow.contains("ibrahim") || combined.contains("ابراهيم") || combined.contains("كوكب") -> {
                    val isSunrise = pageIdx >= 5 || combined.contains("شمس") || combined.contains("نار")
                    drawSky(
                        canvas, w, h,
                        if (isSunrise) intArrayOf(0xFF1E3A8A.toInt(), 0xFFEA580C.toInt(), 0xFFFDE047.toInt())
                        else intArrayOf(0xFF0F172A.toInt(), 0xFF312E81.toInt(), 0xFF6366F1.toInt())
                    )
                    drawStars(canvas, w, h, 26)
                    if (isSunrise) {
                        paint.color = 0x55FEF08A.toInt()
                        canvas.drawCircle(w * 0.50f, h * 0.56f, minOf(w, h) * 0.24f, paint)
                        paint.color = 0xFFFDE047.toInt()
                        canvas.drawCircle(w * 0.50f, h * 0.56f, minOf(w, h) * 0.13f, paint)
                    } else {
                        drawCrescent(canvas, w * 0.78f, h * 0.22f, minOf(w, h) * 0.09f, 0xFF1E1B4B.toInt())
                        drawGoldenStar(canvas, w * 0.24f, h * 0.22f, 24f)
                        strokePaint.color = 0xAAFEF08A.toInt()
                        strokePaint.strokeWidth = 4f
                        canvas.drawLine(w * 0.24f, h * 0.22f, w * 0.10f, h * 0.15f, strokePaint)
                    }
                    // Warm desert dunes
                    paint.color = 0xFFD97706.toInt()
                    val dune1 = Path().apply {
                        moveTo(0f, h); lineTo(0f, h * 0.62f)
                        quadTo(w * 0.30f, h * 0.48f, w * 0.62f, h * 0.64f)
                        quadTo(w * 0.85f, h * 0.72f, w, h * 0.58f)
                        lineTo(w, h); close()
                    }
                    canvas.drawPath(dune1, paint)
                    paint.color = 0xFFB45309.toInt()
                    val dune2 = Path().apply {
                        moveTo(0f, h); lineTo(0f, h * 0.72f)
                        quadTo(w * 0.42f, h * 0.60f, w * 0.78f, h * 0.76f)
                        lineTo(w, h * 0.66f); lineTo(w, h); close()
                    }
                    canvas.drawPath(dune2, paint)
                    // Lush oasis & palms
                    paint.color = 0xFF06B6D4.toInt()
                    canvas.drawOval(w * 0.10f, h * 0.68f, w * 0.38f, h * 0.79f, paint)
                    drawPalm(canvas, w * 0.14f, h * 0.69f, 118f)
                    drawPalm(canvas, w * 0.34f, h * 0.70f, 96f)
                }

                // 4) Prophet Muhammad ﷺ: Mecca hills, noble Kaaba silhouette with gold band, palms, lanterns, white doves
                idLow.contains("muhammad") || combined.contains("مكه") || combined.contains("الكعبه") || combined.contains("النبي") -> {
                    drawSky(canvas, w, h, intArrayOf(0xFF14213D.toInt(), 0xFF3E4A89.toInt(), 0xFFF59E0B.toInt()))
                    drawStars(canvas, w, h, 22)
                    drawCrescent(canvas, w * 0.22f, h * 0.20f, minOf(w, h) * 0.085f, 0xFF14213D.toInt())
                    // Soft desert hills around Mecca
                    paint.color = 0xCC78350F.toInt()
                    val hills = Path().apply {
                        moveTo(0f, h); lineTo(0f, h * 0.56f)
                        quadTo(w * 0.24f, h * 0.42f, w * 0.50f, h * 0.56f)
                        quadTo(w * 0.76f, h * 0.40f, w, h * 0.54f)
                        lineTo(w, h); close()
                    }
                    canvas.drawPath(hills, paint)
                    // Marble courtyard glow
                    paint.color = 0xE6FEF3C7.toInt()
                    canvas.drawRect(0f, h * 0.62f, w, h, paint)
                    // Noble Kaaba cube with golden Kiswah band (reverent architectural icon, zero figures!)
                    val kx = w * 0.50f
                    val ky = h * 0.45f
                    val kw = 112f
                    val kh = 116f
                    paint.color = 0xFF111827.toInt()
                    canvas.drawRect(kx - kw / 2f, ky, kx + kw / 2f, ky + kh, paint)
                    paint.color = 0xFFFBBF24.toInt()
                    canvas.drawRect(kx - kw / 2f, ky + 24f, kx + kw / 2f, ky + 38f, paint)
                    canvas.drawRect(kx + 12f, ky + 62f, kx + 34f, ky + 102f, paint)
                    // Glowing hanging lanterns & palms
                    listOf(0.22f, 0.78f).forEach { fx ->
                        val lx = w * fx
                        strokePaint.color = 0xAAFBBF24.toInt()
                        strokePaint.strokeWidth = 3f
                        canvas.drawLine(lx, 0f, lx, h * 0.28f, strokePaint)
                        paint.color = 0x55FDE047.toInt()
                        canvas.drawCircle(lx, h * 0.30f, 34f, paint)
                        paint.color = 0xFFFBBF24.toInt()
                        canvas.drawRoundRect(lx - 14f, h * 0.28f, lx + 14f, h * 0.34f, 8f, 8f, paint)
                    }
                    drawPalm(canvas, w * 0.14f, h * 0.64f, 110f)
                    drawPalm(canvas, w * 0.86f, h * 0.64f, 110f)
                    drawDove(canvas, w * 0.34f, h * 0.28f, 0.9f)
                    drawDove(canvas, w * 0.66f, h * 0.25f, 0.9f)
                }

                // 5) Prophet Yusuf: 11 golden stars + sun + moon, Nile reed boat, wheat stalks, arched palace
                idLow.contains("yusuf") || combined.contains("يوسف") || combined.contains("النيل") || combined.contains("قمح") -> {
                    drawSky(canvas, w, h, intArrayOf(0xFF1E1B4B.toInt(), 0xFF3730A3.toInt(), 0xFFF59E0B.toInt()))
                    // 11 golden stars arching across the sky + Sun + Moon
                    for (i in 0 until 11) {
                        val ang = Math.PI * 0.14 + i * (Math.PI * 0.72 / 10.0)
                        val sx = w * 0.50f - Math.cos(ang).toFloat() * w * 0.34f
                        val sy = h * 0.36f - Math.sin(ang).toFloat() * h * 0.22f
                        drawGoldenStar(canvas, sx, sy, 15f)
                    }
                    paint.color = 0xFFFDE047.toInt()
                    canvas.drawCircle(w * 0.16f, h * 0.22f, 26f, paint)
                    drawCrescent(canvas, w * 0.84f, h * 0.22f, 24f, 0xFF1E1B4B.toInt())
                    // Warm arched palace courtyard
                    paint.color = 0xFFD97706.toInt()
                    canvas.drawRect(w * 0.62f, h * 0.48f, w * 0.92f, h * 0.68f, paint)
                    paint.color = 0xFF1E293B.toInt()
                    canvas.drawArc(w * 0.67f, h * 0.54f, w * 0.76f, h * 0.68f, 180f, 180f, true, paint)
                    canvas.drawArc(w * 0.79f, h * 0.54f, w * 0.88f, h * 0.68f, 180f, 180f, true, paint)
                    // Golden wheat stalks
                    strokePaint.color = 0xFFFBBF24.toInt()
                    strokePaint.strokeWidth = 5f
                    for (i in 0..7) {
                        val gx = w * (0.06f + i * 0.04f)
                        canvas.drawLine(gx, h * 0.72f, gx + (if (i % 2 == 0) 8f else -8f), h * 0.52f, strokePaint)
                        paint.color = 0xFFFDE047.toInt()
                        canvas.drawOval(gx - 6f, h * 0.49f, gx + 10f, h * 0.57f, paint)
                    }
                    drawWaves(canvas, w, h, h * 0.66f, 0xDD0284C7.toInt(), 0xEE0369A1.toInt())
                }

                // 6) Prophet Musa: Parted turquoise sea walls, golden dry path, Sinai peaks, reed basket
                idLow.contains("musa") || combined.contains("موسي") || combined.contains("انفلق") || combined.contains("سيناء") -> {
                    drawSky(canvas, w, h, intArrayOf(0xFF0C4A6E.toInt(), 0xFF0EA5E9.toInt(), 0xFFFEF08A.toInt()))
                    paint.color = 0xFFFDE047.toInt()
                    canvas.drawCircle(w * 0.50f, h * 0.24f, minOf(w, h) * 0.09f, paint)
                    // Sinai mountain peaks in distance
                    paint.color = 0xFF92400E.toInt()
                    val peaks = Path().apply {
                        moveTo(0f, h * 0.66f); lineTo(w * 0.18f, h * 0.44f); lineTo(w * 0.36f, h * 0.66f)
                        lineTo(w * 0.64f, h * 0.66f); lineTo(w * 0.82f, h * 0.42f); lineTo(w, h * 0.66f); close()
                    }
                    canvas.drawPath(peaks, paint)
                    // Golden parted path down the center
                    paint.color = 0xFFFCD34D.toInt()
                    val pathRoad = Path().apply {
                        moveTo(w * 0.43f, h * 0.58f); lineTo(w * 0.57f, h * 0.58f)
                        lineTo(w * 0.72f, h); lineTo(w * 0.28f, h); close()
                    }
                    canvas.drawPath(pathRoad, paint)
                    // Towering parted turquoise water walls on both sides
                    paint.color = 0xEE0284C7.toInt()
                    val leftWall = Path().apply {
                        moveTo(0f, h * 0.34f); quadTo(w * 0.28f, h * 0.36f, w * 0.43f, h * 0.58f)
                        lineTo(w * 0.28f, h); lineTo(0f, h); close()
                    }
                    canvas.drawPath(leftWall, paint)
                    val rightWall = Path().apply {
                        moveTo(w, h * 0.34f); quadTo(w * 0.72f, h * 0.36f, w * 0.57f, h * 0.58f)
                        lineTo(w * 0.72f, h); lineTo(w, h); close()
                    }
                    canvas.drawPath(rightWall, paint)
                    // White sea foam crests
                    strokePaint.color = 0xCCFFFFFF.toInt()
                    strokePaint.strokeWidth = 7f
                    canvas.drawLine(0f, h * 0.34f, w * 0.40f, h * 0.53f, strokePaint)
                    canvas.drawLine(w, h * 0.34f, w * 0.60f, h * 0.53f, strokePaint)
                    if (pageIdx <= 2 || combined.contains("تابوت") || combined.contains("سله")) {
                        paint.color = 0xFFB45309.toInt()
                        canvas.drawOval(w * 0.43f, h * 0.72f, w * 0.57f, h * 0.80f, paint)
                    }
                }

                // 7) Prophet Sulayman: Emerald palace arches, hoopoe bird, peaceful ants trail
                idLow.contains("sulayman") || combined.contains("سليمان") || combined.contains("الهدهد") || combined.contains("النمل") -> {
                    drawSky(canvas, w, h, intArrayOf(0xFF065F46.toInt(), 0xFF10B981.toInt(), 0xFFFEF08A.toInt()))
                    paint.color = 0xFFFDE047.toInt()
                    canvas.drawCircle(w * 0.20f, h * 0.20f, minOf(w, h) * 0.085f, paint)
                    // Emerald & gold palace arches
                    paint.color = 0xFF047857.toInt()
                    canvas.drawRect(w * 0.16f, h * 0.46f, w * 0.84f, h * 0.72f, paint)
                    paint.color = 0xFFFBBF24.toInt()
                    canvas.drawArc(w * 0.38f, h * 0.28f, w * 0.62f, h * 0.58f, 180f, 180f, true, paint)
                    paint.color = 0xFF064E3B.toInt()
                    listOf(0.24f, 0.44f, 0.64f).forEach { ax ->
                        canvas.drawArc(w * ax, h * 0.52f, w * (ax + 0.12f), h * 0.72f, 180f, 180f, true, paint)
                    }
                    // Graceful colorful Hoopoe bird flying above
                    val hx = w * 0.66f; val hy = h * 0.25f
                    paint.color = 0xFFEA580C.toInt()
                    canvas.drawOval(hx - 24f, hy - 14f, hx + 24f, hy + 14f, paint)
                    val crest = Path().apply {
                        moveTo(hx - 6f, hy - 12f); lineTo(hx - 26f, hy - 34f); lineTo(hx + 8f, hy - 18f); close()
                    }
                    canvas.drawPath(crest, paint)
                    // Tiny joyful garden hills & ants trail
                    paint.color = 0xFF15803D.toInt()
                    canvas.drawRect(0f, h * 0.68f, w, h, paint)
                    paint.color = 0xFF1F2937.toInt()
                    for (a in 0..5) {
                        val ax = w * (0.18f + a * 0.11f)
                        val ay = h * 0.75f + (if (a % 2 == 0) 0f else 6f)
                        canvas.drawCircle(ax, ay, 5f, paint)
                        canvas.drawCircle(ax + 8f, ay, 4f, paint)
                    }
                }

                // 8) Adventure & Educational joyful custom storybook landscapes
                category == "adventure" -> {
                    val isSpace = combined.contains("فضاء") || combined.contains("تلسكوب") || combined.contains("زحل") || combined.contains("كوكب")
                    val isSea = combined.contains("بحر") || combined.contains("مرجان") || combined.contains("سمك") || combined.contains("دولفين")
                    when {
                        isSpace -> {
                            drawSky(canvas, w, h, intArrayOf(0xFF090B2A.toInt(), 0xFF312E81.toInt(), 0xFF7C3AED.toInt()))
                            drawStars(canvas, w, h, 36, 240)
                            // Ringed Saturn
                            val sx = w * 0.66f; val sy = h * 0.30f
                            strokePaint.color = 0xAAFDE68A.toInt(); strokePaint.strokeWidth = 10f
                            canvas.drawOval(sx - 92f, sy - 22f, sx + 92f, sy + 22f, strokePaint)
                            paint.color = 0xFFF59E0B.toInt()
                            canvas.drawCircle(sx, sy, 48f, paint)
                            paint.color = 0xFF0F172A.toInt()
                            canvas.drawArc(-w * 0.1f, h * 0.64f, w * 1.1f, h * 1.2f, 180f, 180f, true, paint)
                        }
                        isSea -> {
                            drawSky(canvas, w, h, intArrayOf(0xFF0284C7.toInt(), 0xFF0891B2.toInt(), 0xFF0F766E.toInt()))
                            paint.color = 0x33FFFFFF.toInt()
                            for (b in 0..10) canvas.drawCircle(w * (0.1f + b * 0.08f), h * (0.18f + (b % 4) * 0.12f), 10f + (b % 3) * 6f, paint)
                            paint.color = 0xFFFB7185.toInt()
                            canvas.drawCircle(w * 0.18f, h * 0.66f, 44f, paint)
                            paint.color = 0xFFF97316.toInt()
                            canvas.drawCircle(w * 0.80f, h * 0.64f, 48f, paint)
                            drawWaves(canvas, w, h, h * 0.68f, 0xCC0D9488.toInt(), 0xEE115E59.toInt())
                        }
                        else -> {
                            drawSky(canvas, w, h, intArrayOf(0xFF0EA5E9.toInt(), 0xFF38BDF8.toInt(), 0xFFBAE6FD.toInt()))
                            paint.color = 0xFFFDE047.toInt()
                            canvas.drawCircle(w * 0.22f, h * 0.20f, minOf(w, h) * 0.085f, paint)
                            drawCloud(canvas, w * 0.36f, h * 0.22f, 1.4f)
                            drawCloud(canvas, w * 0.72f, h * 0.18f, 1.2f)
                            paint.color = 0xFF0D9488.toInt()
                            val mtn = Path().apply {
                                moveTo(0f, h); lineTo(0f, h * 0.60f)
                                lineTo(w * 0.28f, h * 0.36f); lineTo(w * 0.56f, h * 0.62f)
                                lineTo(w * 0.82f, h * 0.38f); lineTo(w, h * 0.60f); lineTo(w, h); close()
                            }
                            canvas.drawPath(mtn, paint)
                            // Sparkling waterfall
                            paint.color = 0xCC7DD3FC.toInt()
                            canvas.drawRect(w * 0.26f, h * 0.44f, w * 0.31f, h * 0.72f, paint)
                            drawWaves(canvas, w, h, h * 0.68f, 0xDD0284C7.toInt(), 0xEE0369A1.toInt())
                        }
                    }
                }

                // 9) Educational sunny meadow, olive tree, ants, wheat & open-book garden
                else -> {
                    drawSky(canvas, w, h, intArrayOf(0xFF0284C7.toInt(), 0xFF67E8F9.toInt(), 0xFFFEF9C3.toInt()))
                    paint.color = 0x55FEF08A.toInt()
                    canvas.drawCircle(w * 0.80f, h * 0.20f, minOf(w, h) * 0.15f, paint)
                    paint.color = 0xFFFDE047.toInt()
                    canvas.drawCircle(w * 0.80f, h * 0.20f, minOf(w, h) * 0.085f, paint)
                    drawCloud(canvas, w * 0.26f, h * 0.22f, 1.3f, 0x77FFFFFF.toInt())
                    drawCloud(canvas, w * 0.56f, h * 0.16f, 1.1f, 0x77FFFFFF.toInt())
                    paint.color = 0xFF22C55E.toInt()
                    val hill1 = Path().apply {
                        moveTo(0f, h); lineTo(0f, h * 0.60f)
                        quadTo(w * 0.34f, h * 0.44f, w * 0.66f, h * 0.62f)
                        quadTo(w * 0.86f, h * 0.70f, w, h * 0.56f); lineTo(w, h); close()
                    }
                    canvas.drawPath(hill1, paint)
                    paint.color = 0xFF15803D.toInt()
                    val hill2 = Path().apply {
                        moveTo(0f, h); lineTo(0f, h * 0.72f)
                        quadTo(w * 0.42f, h * 0.60f, w * 0.84f, h * 0.74f)
                        lineTo(w, h * 0.66f); lineTo(w, h); close()
                    }
                    canvas.drawPath(hill2, paint)
                    // Lush olive/fruit trees & colorful blossoms
                    listOf(0.18f to 0.56f, 0.82f to 0.58f).forEach { (tx, ty) ->
                        val cx = w * tx; val cy = h * ty
                        paint.color = 0xFF78350F.toInt()
                        canvas.drawRect(cx - 8f, cy, cx + 8f, cy + 56f, paint)
                        paint.color = 0xFF166534.toInt()
                        canvas.drawCircle(cx, cy - 14f, 36f, paint)
                        canvas.drawCircle(cx - 24f, cy + 4f, 24f, paint)
                        canvas.drawCircle(cx + 24f, cy + 4f, 24f, paint)
                    }
                    val flowerCols = intArrayOf(0xFFF43F5E.toInt(), 0xFFFACC15.toInt(), 0xFFA855F7.toInt(), 0xFFFB923C.toInt())
                    for (f in 0..9) {
                        paint.color = flowerCols[f % flowerCols.size]
                        canvas.drawCircle(w * (0.08f + f * 0.09f), h * (0.64f + (f % 2) * 0.05f), 8f, paint)
                    }
                    // Story-specific overlays so every educational story gets its own recognisable scene
                    val eduKind = when {
                        combined.contains("نمل") || combined.contains("جندب") || combined.contains("قمح") || combined.contains("سنبله") -> 1
                        combined.contains("كتاب") || combined.contains("قلم") || combined.contains("قرا") || combined.contains("مدرسه") || combined.contains("علم") -> 2
                        combined.contains("زيتون") || combined.contains("شجره") || combined.contains("بستان") || combined.contains("حديقه") -> 3
                        else -> 0
                    }
                    when (eduKind) {
                        1 -> {
                            paint.style = Paint.Style.FILL
                            paint.color = 0xFF451A03.toInt()
                            for (i in 0..4) {
                                val ax = w * (0.32f + i * 0.075f)
                                val ay = h * (0.80f - (i % 2) * 0.04f)
                                canvas.drawOval(ax - 11f, ay - 7f, ax + 11f, ay + 7f, paint)
                                canvas.drawCircle(ax - 14f, ay - 7f, 6f, paint)
                            }
                            paint.color = 0xFFCA8A04.toInt()
                            for (i in 0..2) {
                                val wx = w * (0.66f + i * 0.06f)
                                canvas.drawRect(wx - 3f, h * 0.62f, wx + 3f, h * 0.86f, paint)
                                canvas.drawOval(wx - 8f, h * 0.54f, wx + 12f, h * 0.64f, paint)
                            }
                        }
                        2 -> {
                            paint.style = Paint.Style.FILL
                            paint.color = 0xFFFFFBEB.toInt()
                            canvas.drawRoundRect(w * 0.30f, h * 0.48f, w * 0.50f, h * 0.74f, 14f, 14f, paint)
                            canvas.drawRoundRect(w * 0.50f, h * 0.48f, w * 0.70f, h * 0.74f, 14f, 14f, paint)
                            paint.color = 0xFF1D4ED8.toInt()
                            canvas.drawRect(w * 0.493f, h * 0.48f, w * 0.507f, h * 0.74f, paint)
                            strokePaint.color = 0xFF94A3B8.toInt()
                            strokePaint.strokeWidth = 4f
                            for (l in 0..3) {
                                val ly = h * (0.54f + l * 0.048f)
                                canvas.drawLine(w * 0.33f, ly, w * 0.47f, ly, strokePaint)
                                canvas.drawLine(w * 0.53f, ly, w * 0.67f, ly, strokePaint)
                            }
                        }
                        3 -> {
                            paint.style = Paint.Style.FILL
                            paint.color = 0xFF78350F.toInt()
                            canvas.drawRect(w * 0.46f, h * 0.50f, w * 0.54f, h * 0.76f, paint)
                            paint.color = 0xFF4D7C0F.toInt()
                            canvas.drawCircle(w * 0.50f, h * 0.44f, 72f, paint)
                            canvas.drawCircle(w * 0.40f, h * 0.50f, 46f, paint)
                            canvas.drawCircle(w * 0.60f, h * 0.50f, 46f, paint)
                            paint.color = 0xFF1A2E05.toInt()
                            for (o in 0..7) {
                                val ox = w * 0.50f + ((o * 37) % 110 - 55)
                                val oy = h * 0.46f + ((o * 53) % 80 - 40)
                                canvas.drawCircle(ox, oy, 7f, paint)
                            }
                        }
                        else -> { }
                    }
                }
            }
            } finally {
                canvas.restore()
            }
        }
    }

    /** Lightweight star confetti burst drawn on Canvas when a child finishes a story, surah, or game. */
    /** Connected RTL Mushaf flow layout: lays out ayah views in continuous wrapped lines. */
    private class MushafFlowLayout(context: Context) : ViewGroup(context) {
        private val hGap: Int = (6 * context.resources.displayMetrics.density).toInt()
        private val vGap: Int = (4 * context.resources.displayMetrics.density).toInt()

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val widthSize = MeasureSpec.getSize(widthMeasureSpec)
            val widthMode = MeasureSpec.getMode(widthMeasureSpec)
            val available = if (widthMode == MeasureSpec.UNSPECIFIED) 1920 else (widthSize - paddingLeft - paddingRight).coerceAtLeast(1)
            val parentWSpec = MeasureSpec.makeMeasureSpec(available + paddingLeft + paddingRight, MeasureSpec.AT_MOST)
            val parentHSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            var rowW = 0
            var rowH = 0
            var totalH = 0
            var maxW = 0
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (child.visibility == GONE) continue
                measureChild(child, parentWSpec, parentHSpec)
                val cw = child.measuredWidth.coerceAtMost(available)
                val ch = child.measuredHeight
                if (rowW > 0 && rowW + hGap + cw > available) {
                    totalH += rowH + vGap
                    if (rowW > maxW) maxW = rowW
                    rowW = 0
                    rowH = 0
                }
                rowW += (if (rowW > 0) hGap else 0) + cw
                if (ch > rowH) rowH = ch
            }
            if (rowW > 0) {
                totalH += rowH
                if (rowW > maxW) maxW = rowW
            }
            val measuredW = when (widthMode) {
                MeasureSpec.EXACTLY -> widthSize
                MeasureSpec.AT_MOST -> (maxW + paddingLeft + paddingRight).coerceAtMost(widthSize)
                else -> maxW + paddingLeft + paddingRight
            }
            setMeasuredDimension(measuredW, totalH + paddingTop + paddingBottom)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val available = (r - l - paddingLeft - paddingRight).coerceAtLeast(1)
            var y = paddingTop
            val row = ArrayList<View>()
            var rowW = 0
            var rowH = 0
            fun layoutRow(views: List<View>) {
                var x = r - l - paddingRight
                for (v in views) {
                    val cw = v.measuredWidth.coerceAtMost(available)
                    x -= cw
                    v.layout(x, y, x + cw, y + v.measuredHeight)
                    x -= hGap
                }
            }
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (child.visibility == GONE) continue
                val cw = child.measuredWidth.coerceAtMost(available)
                val ch = child.measuredHeight
                if (row.isNotEmpty() && rowW + hGap + cw > available) {
                    layoutRow(row)
                    y += rowH + vGap
                    row.clear()
                    rowW = 0
                    rowH = 0
                }
                row.add(child)
                rowW += (if (rowW > 0) hGap else 0) + cw
                if (ch > rowH) rowH = ch
            }
            if (row.isNotEmpty()) layoutRow(row)
        }
    }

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
