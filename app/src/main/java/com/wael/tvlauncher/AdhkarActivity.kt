package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.Executors

class AdhkarActivity : Activity() {

    private data class Item(
        val id: Int,
        val categoryIdx: Int,
        val repeatCount: Int,
        val text: String,
        val fadl: String
    )

    companion object {
        private val CATEGORIES = listOf(
            "أذكار الصباح",
            "أذكار المساء",
            "المأثور والجوامع",
            "الورد الكامل"
        )
        private val bgExecutor = Executors.newSingleThreadExecutor()
        @Volatile
        private var cachedItems: List<Item>? = null
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var pageBgColor: Int = Color.rgb(12, 17, 27)
    private val allItems = mutableListOf<Item>()
    private val currentList = mutableListOf<Item>()
    private val tabViews = mutableListOf<TextView>()
    private val remainingMap = HashMap<Int, Int>()

    private lateinit var tabsRow: LinearLayout
    private lateinit var progressBadge: TextView
    private lateinit var card: LinearLayout
    private lateinit var dhikrScroll: ScrollView
    private lateinit var dhikrText: TextView
    private lateinit var fadlText: TextView
    private lateinit var counterBtn: TextView
    private lateinit var resetBtn: TextView
    private lateinit var indexLabel: TextView

    private lateinit var btnIdleBg: GradientDrawable
    private lateinit var btnSelectedBg: GradientDrawable
    private lateinit var btnFocusedBg: GradientDrawable

    private var sacredTypeface: Typeface = Typeface.SERIF
    private var activeCat = 0
    private var cursor = 0
    private var remaining = 1

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        pageBgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(pageBgColor)
        window.decorView.isSoundEffectsEnabled = false
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }

        val sp = SettingsStore.prefs(this)
        sacredTypeface = resolveFont(SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri"))
        loadSavedCounts()

        btnIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(150, 22, 28, 42))
            setStroke(dp(1), Color.rgb(46, 55, 74))
        }
        btnSelectedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(235, 34, 42, 59))
            setStroke(dp(1), accentColor)
        }
        btnFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
            setStroke(dp(1), Color.WHITE)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(pageBgColor)
            setPadding(dp(44), dp(22), dp(44), dp(22))
            isSoundEffectsEnabled = false
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }
        val header = TextView(this).apply {
            text = "الأذكار والتحصين اليومي"
            setTextColor(accentColor)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        progressBadge = TextView(this).apply {
            text = "الورد: ٠ / ٠"
            setTextColor(Color.rgb(176, 192, 214))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
        }
        headerRow.addView(header)
        headerRow.addView(progressBadge, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(headerRow)

        tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(14))
        }
        root.addView(tabsRow)

        card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(238, 22, 28, 42))
                setStroke(dp(1), Color.rgb(46, 55, 74))
            }
            setPadding(dp(34), dp(24), dp(34), dp(24))
        }

        dhikrScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isSmoothScrollingEnabled = false
            isFocusable = false
        }
        val cardInner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        dhikrText = TextView(this).apply {
            text = "جاري تحميل الأذكار..."
            setTextColor(Color.WHITE)
            textSize = 23f
            typeface = sacredTypeface
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.52f)
        }
        cardInner.addView(dhikrText)

        fadlText = TextView(this).apply {
            setTextColor(Color.rgb(168, 180, 200))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
        }
        cardInner.addView(fadlText)
        dhikrScroll.addView(cardInner)
        card.addView(dhikrScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(16), 0, 0)
        }
        counterBtn = actionBtn("تسبيح (١)") { decrementCounter() }
        controls.addView(counterBtn)
        controls.addView(actionBtn("قراءة صوتية") {
            if (currentList.isNotEmpty()) speak(currentList[cursor].text)
        })
        controls.addView(actionBtn("▶ السابق") { stepItem(-1) })
        controls.addView(actionBtn("التالي ◀") { stepItem(1) })
        resetBtn = actionBtn("إعادة الورد ↺") { resetCategoryCounts() }
        controls.addView(resetBtn)

        indexLabel = TextView(this).apply {
            setTextColor(Color.rgb(168, 180, 200))
            textSize = 14f
            gravity = Gravity.END
        }
        controls.addView(indexLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(controls)

        setContentView(root)
        renderTabs()
        counterBtn.requestFocus()
        loadAdhkarAsync()
        initTts()
    }

    private fun resolveFont(key: String): Typeface {
        val file = when (key.lowercase()) {
            "amiriquaran", "amiri_quran", "quran" -> "fonts/AmiriQuran-Regular.ttf"
            "amiri" -> "fonts/Amiri-Regular.ttf"
            "cairo" -> "fonts/Cairo-Regular.ttf"
            "tajawal" -> "fonts/Tajawal-Regular.ttf"
            "almarai" -> "fonts/Almarai-Regular.ttf"
            "scheherazade" -> "fonts/ScheherazadeNew-Regular.ttf"
            "noto", "notonaskh" -> "fonts/NotoNaskhArabic-Regular.ttf"
            else -> "fonts/Amiri-Regular.ttf"
        }
        return try {
            Typeface.createFromAsset(assets, file)
        } catch (_: Throwable) {
            Typeface.SERIF
        }
    }

    private fun loadSavedCounts() {
        remainingMap.clear()
        val raw = SettingsStore.getStringSafely(SettingsStore.prefs(this), SettingsStore.KEY_ADHKARREMAINING, "{}")
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toIntOrNull() ?: continue
                remainingMap[id] = obj.optInt(k, 0).coerceAtLeast(0)
            }
        } catch (_: Throwable) {
        }
    }

    private fun persistSavedCounts() {
        val obj = JSONObject()
        for ((k, v) in remainingMap) {
            obj.put(k.toString(), v)
        }
        SettingsStore.updatePrefs(
            this,
            mapOf(SettingsStore.KEY_ADHKARREMAINING to obj.toString()),
            broadcast = false
        )
    }

    private fun loadAdhkarAsync() {
        val preCached = cachedItems
        if (preCached != null) {
            allItems.clear()
            allItems.addAll(preCached)
            loadCategory(activeCat)
            return
        }
        bgExecutor.execute {
            val loaded = ArrayList<Item>(120)
            try {
                BufferedReader(InputStreamReader(assets.open("adhkar/adhkar.txt"), StandardCharsets.UTF_8)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isBlank() || l.startsWith("#")) continue
                        val p = l.split("|", limit = 5)
                        if (p.size < 4) continue
                        val id = p[0].trim().toIntOrNull() ?: continue
                        val cat = p[1].trim().toIntOrNull() ?: 0
                        val cnt = (p[2].trim().toIntOrNull() ?: 1).coerceAtLeast(1)
                        val text = p[3].trim()
                        val fadl = if (p.size >= 5) p[4].trim() else ""
                        loaded.add(Item(id, cat, cnt, text, fadl))
                    }
                }
            } catch (_: Throwable) {
            }
            cachedItems = loaded
            if (!isFinishing && !isDestroyed) {
                runOnUiThread {
                    allItems.clear()
                    allItems.addAll(loaded)
                    loadCategory(activeCat)
                }
            }
        }
    }

    private fun initTts() {
        bgExecutor.execute {
            try {
                tts = TextToSpeech(applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val res = tts?.setLanguage(Locale("ar")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                        ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                        pendingSpeak?.let {
                            pendingSpeak = null
                            if (ttsReady) speak(it)
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun speak(text: String) {
        if (text.isBlank()) return
        if (!ttsReady) {
            pendingSpeak = text
            return
        }
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "adhkar_utt")
        } catch (_: Throwable) {
        }
    }

    private fun renderTabs() {
        tabsRow.removeAllViews()
        tabViews.clear()
        for (i in CATEGORIES.indices) {
            val tab = TextView(this).apply {
                text = CATEGORIES[i]
                isFocusable = true
                isFocusableInTouchMode = true
                isSoundEffectsEnabled = false
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(16), dp(8), dp(16), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            }
            styleBtn(tab, focused = false, selected = (i == activeCat))
            tab.setOnFocusChangeListener { _, f -> styleBtn(tab, f, i == activeCat) }
            tab.setOnClickListener {
                activeCat = i
                for (j in tabViews.indices) {
                    styleBtn(tabViews[j], tabViews[j].hasFocus(), j == activeCat)
                }
                loadCategory(i)
            }
            tabViews.add(tab)
            tabsRow.addView(tab)
        }
    }

    private fun loadCategory(catIdx: Int) {
        currentList.clear()
        val filtered = when (catIdx) {
            0 -> allItems.filter { it.categoryIdx == 0 || it.categoryIdx == 1 }
            1 -> allItems.filter { it.categoryIdx == 0 || it.categoryIdx == 2 }
            2 -> allItems.filter { it.repeatCount >= 3 || it.categoryIdx == 3 }
            else -> allItems
        }
        currentList.addAll(if (filtered.isNotEmpty()) filtered else allItems)
        cursor = 0
        bindCurrent()
    }

    private fun bindCurrent() {
        if (currentList.isEmpty()) {
            dhikrText.text = "لا توجد أذكار محملة."
            fadlText.text = ""
            progressBadge.text = ""
            return
        }
        val it = currentList[cursor]
        remaining = remainingMap[it.id] ?: it.repeatCount
        dhikrText.text = it.text
        fadlText.text = it.fadl
        counterBtn.text = if (remaining <= 0) "مكتمل ✓" else "التكرار المتبقي: ${toArabicDigits(remaining)}"
        indexLabel.text = "${toArabicDigits(cursor + 1)} / ${toArabicDigits(currentList.size)}"
        dhikrScroll.scrollTo(0, 0)

        val doneCount = currentList.count { (remainingMap[it.id] ?: it.repeatCount) == 0 }
        progressBadge.text = "المنجز: ${toArabicDigits(doneCount)} / ${toArabicDigits(currentList.size)}"
    }

    private fun decrementCounter() {
        if (currentList.isEmpty()) return
        val it = currentList[cursor]
        if (remaining > 1) {
            remaining--
            remainingMap[it.id] = remaining
            counterBtn.text = "التكرار المتبقي: ${toArabicDigits(remaining)}"
            persistSavedCounts()
        } else {
            remaining = 0
            remainingMap[it.id] = 0
            persistSavedCounts()
            stepItem(1)
        }
    }

    private fun resetCategoryCounts() {
        for (item in currentList) {
            remainingMap[item.id] = item.repeatCount
        }
        persistSavedCounts()
        cursor = 0
        bindCurrent()
    }

    private fun stepItem(delta: Int) {
        if (currentList.isEmpty()) return
        cursor = (cursor + delta + currentList.size) % currentList.size
        bindCurrent()
    }

    private fun actionBtn(label: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(18), dp(10), dp(18), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(10) }
            styleBtn(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleBtn(this, f, false) }
            setOnClickListener { action() }
        }
    }

    private fun styleBtn(tv: TextView, focused: Boolean, selected: Boolean) {
        val src = when {
            focused -> btnFocusedBg
            selected -> btnSelectedBg
            else -> btnIdleBg
        }
        tv.background = src.constantState?.newDrawable()?.mutate() ?: src
        tv.setTextColor(if (focused) Color.rgb(20, 26, 39) else if (selected) accentColor else Color.WHITE)
    }

    private val dpadGuard = FocusEngine.DpadGuard()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (dpadGuard.shouldConsume(event, currentFocus)) return true
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_PAGE_DOWN -> {
                    stepItem(1); return true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_PAGE_UP -> {
                    stepItem(-1); return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun toArabicDigits(n: Int): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return n.toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    }

    override fun onDestroy() {
        try { tts?.stop(); tts?.shutdown() } catch (_: Throwable) { }
        tts = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun finish() {
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}