package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Locale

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
            "أذكار الصباح والمساء",
            "أذكار الصلاة وما بعدها",
            "أذكار النوم والاستيقاظ",
            "أذكار وأدعية عامة"
        )
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private val allItems = mutableListOf<Item>()
    private val currentList = mutableListOf<Item>()

    private lateinit var tabsRow: LinearLayout
    private lateinit var dhikrText: TextView
    private lateinit var fadlText: TextView
    private lateinit var counterBtn: TextView
    private lateinit var indexLabel: TextView

    private var activeCat = 0
    private var cursor = 0
    private var remaining = 1

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        window.decorView.setBackgroundColor(Color.rgb(12, 17, 27))

        loadAdhkar()
        initTts()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.rgb(12, 17, 27))
            setPadding(dp(44), dp(24), dp(44), dp(24))
        }

        val header = TextView(this).apply {
            text = "الأذكار والتحصين اليومي"
            setTextColor(accentColor)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(12))
        }
        root.addView(header)

        tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(14))
        }
        root.addView(tabsRow)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(238, 22, 28, 42))
                setStroke(dp(1), Color.rgb(46, 55, 74))
            }
            setPadding(dp(34), dp(26), dp(34), dp(26))
        }

        dhikrText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.45f)
        }
        card.addView(dhikrText)

        fadlText = TextView(this).apply {
            setTextColor(Color.rgb(168, 180, 200))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
        }
        card.addView(fadlText)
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
        controls.addView(actionBtn("السابق") { stepItem(-1) })
        controls.addView(actionBtn("التالي") { stepItem(1) })

        indexLabel = TextView(this).apply {
            setTextColor(Color.rgb(168, 180, 200))
            textSize = 14f
            gravity = Gravity.END
        }
        controls.addView(indexLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(controls)

        setContentView(root)
        renderTabs()
        loadCategory(0)
        counterBtn.requestFocus()
    }

    private fun loadAdhkar() {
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
                    allItems.add(Item(id, cat, cnt, text, fadl))
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun initTts() {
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

    private fun tickChime() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 35)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 55)
        } catch (_: Throwable) {
        }
    }

    private fun renderTabs() {
        tabsRow.removeAllViews()
        for (i in CATEGORIES.indices) {
            val tab = TextView(this).apply {
                text = CATEGORIES[i]
                isFocusable = true
                isFocusableInTouchMode = true
                textSize = 14f
                setPadding(dp(16), dp(8), dp(16), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            }
            styleBtn(tab, focused = false, selected = (i == activeCat))
            tab.setOnFocusChangeListener { _, f -> styleBtn(tab, f, i == activeCat) }
            tab.setOnClickListener {
                activeCat = i
                renderTabs()
                loadCategory(i)
            }
            tabsRow.addView(tab)
        }
    }

    private fun loadCategory(catIdx: Int) {
        currentList.clear()
        currentList.addAll(allItems.filter { it.categoryIdx == catIdx })
        if (currentList.isEmpty()) currentList.addAll(allItems)
        cursor = 0
        bindCurrent()
    }

    private fun bindCurrent() {
        if (currentList.isEmpty()) {
            dhikrText.text = "لا توجد أذكار محملة."
            fadlText.text = ""
            return
        }
        val it = currentList[cursor]
        remaining = it.repeatCount
        dhikrText.text = it.text
        fadlText.text = it.fadl
        counterBtn.text = "التكرار المتبقي: ${toArabicDigits(remaining)}"
        indexLabel.text = "${toArabicDigits(cursor + 1)} / ${toArabicDigits(currentList.size)}"
    }

    private fun decrementCounter() {
        tickChime()
        if (remaining > 1) {
            remaining--
            counterBtn.text = "التكرار المتبقي: ${toArabicDigits(remaining)}"
        } else {
            stepItem(1)
        }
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
        tv.background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(if (focused) accentColor else if (selected) Color.argb(235, 34, 42, 59) else Color.TRANSPARENT)
            setStroke(dp(1), if (focused || selected) accentColor else Color.rgb(46, 55, 74))
        }
        tv.setTextColor(if (focused) Color.rgb(20, 26, 39) else if (selected) accentColor else Color.WHITE)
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
}