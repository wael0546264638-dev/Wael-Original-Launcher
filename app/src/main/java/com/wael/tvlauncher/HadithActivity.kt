package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

class HadithActivity : Activity() {

    private data class Entry(
        val id: String,
        val sourceCode: String,
        val categoryIdx: Int,
        val grade: String,
        val titleText: String,
        val fullText: String
    )

    private data class Sharh(
        val id: String,
        val sourceLabel: String,
        val explanation: String,
        val benefits: String,
        val citations: String
    )

    companion object {
        private const val PAGE_SIZE = 12
        private val bgExecutor = Executors.newSingleThreadExecutor()

        @Volatile
        private var cachedCategories: List<String>? = null
        @Volatile
        private var cachedEntries: List<Entry>? = null
        @Volatile
        private var cachedSharh: Map<String, Sharh>? = null
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private val categories = mutableListOf<String>()
    private val entries = mutableListOf<Entry>()
    private val sharhMap = HashMap<String, Sharh>()
    private val chipViews = mutableListOf<TextView>()
    private val rowViews = mutableListOf<TextView>()

    private lateinit var categoryBar: LinearLayout
    private lateinit var listScroll: ScrollView
    private lateinit var listPane: LinearLayout
    private lateinit var pagerRow: LinearLayout
    private lateinit var prevPageBtn: TextView
    private lateinit var pageLabel: TextView
    private lateinit var nextPageBtn: TextView
    private lateinit var detailScroll: ScrollView
    private lateinit var detailGrade: TextView
    private lateinit var detailText: TextView
    private lateinit var detailSharh: TextView

    private lateinit var chipIdleBg: GradientDrawable
    private lateinit var chipSelectedBg: GradientDrawable
    private lateinit var chipFocusedBg: GradientDrawable
    private lateinit var rowIdleBg: GradientDrawable
    private lateinit var rowFocusedBg: GradientDrawable

    private var selectedCat = 0
    private var currentPage = 0
    private var filteredEntries: List<Entry> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        window.decorView.setBackgroundColor(Color.TRANSPARENT)
        window.decorView.isSoundEffectsEnabled = false

        chipIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.TRANSPARENT)
            setStroke(dp(1), Color.rgb(46, 55, 74))
        }
        chipSelectedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(235, 34, 42, 59))
            setStroke(dp(1), accentColor)
        }
        chipFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
            setStroke(dp(1), accentColor)
        }
        rowIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(220, 22, 28, 42))
            setStroke(dp(1), Color.rgb(46, 55, 74))
        }
        rowFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
            setStroke(dp(1), accentColor)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.rgb(12, 17, 27))
            setPadding(dp(34), dp(22), dp(34), dp(20))
            isSoundEffectsEnabled = false
        }

        val title = TextView(this).apply {
            text = "الحديث النبوي الشريف"
            setTextColor(accentColor)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(10))
        }
        root.addView(title)

        val catScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isSmoothScrollingEnabled = false
        }
        categoryBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        catScroll.addView(categoryBar)
        root.addView(catScroll)

        val split = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val leftCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        listScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isSmoothScrollingEnabled = false
            isFocusable = false
        }
        listPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        listScroll.addView(listPane)
        leftCol.addView(listScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        pagerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        prevPageBtn = TextView(this).apply {
            text = "▶ السابق"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            setPadding(dp(12), dp(6), dp(12), dp(6))
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleChip(this, f, false) }
            setOnClickListener {
                if (currentPage > 0) {
                    currentPage--
                    renderListPage(focusFirst = true)
                }
            }
        }
        pageLabel = TextView(this).apply {
            text = "1 / 1"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(176, 189, 209))
        }
        nextPageBtn = TextView(this).apply {
            text = "التالي ◀"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            setPadding(dp(12), dp(6), dp(12), dp(6))
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleChip(this, f, false) }
            setOnClickListener {
                val totalPages = ((filteredEntries.size + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
                if (currentPage + 1 < totalPages) {
                    currentPage++
                    renderListPage(focusFirst = true)
                }
            }
        }
        pagerRow.addView(prevPageBtn)
        pagerRow.addView(pageLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        pagerRow.addView(nextPageBtn)
        leftCol.addView(pagerRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        split.addView(
            leftCol,
            LinearLayout.LayoutParams(dp(370), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(18) }
        )

        detailScroll = ScrollView(this).apply {
            isSmoothScrollingEnabled = false
            isFocusable = true
            isFocusableInTouchMode = true
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(235, 22, 28, 42))
                setStroke(dp(1), Color.rgb(46, 55, 74))
            }
            setPadding(dp(26), dp(22), dp(26), dp(22))
        }
        val detailCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        detailGrade = TextView(this).apply {
            setTextColor(accentColor)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(10))
        }
        detailText = TextView(this).apply {
            text = "جاري تحميل الأحاديث..."
            setTextColor(Color.rgb(242, 245, 250))
            textSize = 20f
            setLineSpacing(0f, 1.45f)
            setPadding(0, 0, 0, dp(16))
        }
        detailSharh = TextView(this).apply {
            setTextColor(Color.rgb(176, 189, 209))
            textSize = 16f
            setLineSpacing(0f, 1.38f)
        }
        detailCol.addView(detailGrade)
        detailCol.addView(detailText)
        detailCol.addView(detailSharh)
        detailScroll.addView(detailCol)

        split.addView(detailScroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        root.addView(split, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
        loadHadithDataAsync()
    }

    private fun loadHadithDataAsync() {
        val cCats = cachedCategories
        val cEntries = cachedEntries
        val cSharh = cachedSharh
        if (cCats != null && cEntries != null && cSharh != null) {
            categories.addAll(cCats)
            entries.addAll(cEntries)
            sharhMap.putAll(cSharh)
            renderCategories()
            applyCategory(0, focusFirst = true)
            return
        }

        bgExecutor.execute {
            val loadedCats = ArrayList<String>(16)
            val loadedEntries = ArrayList<Entry>(600)
            val loadedSharh = HashMap<String, Sharh>(600)
            try {
                BufferedReader(InputStreamReader(assets.open("hadith/index.txt"), StandardCharsets.UTF_8)).use { br ->
                    val header = br.readLine()
                    if (!header.isNullOrBlank()) {
                        header.split("\t").map { it.trim() }.filter { it.isNotEmpty() }.forEach { loadedCats.add(it) }
                    }
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isBlank()) continue
                        val p = l.split("\t", limit = 6)
                        if (p.size < 5) continue
                        val cIdx = p[2].trim().toIntOrNull() ?: 0
                        val full = if (p.size >= 6 && p[5].trim().isNotEmpty()) p[5].trim() else p[4].trim()
                        loadedEntries.add(Entry(p[0].trim(), p[1].trim(), cIdx, p[3].trim(), p[4].trim(), full))
                    }
                }
            } catch (_: Throwable) {
            }
            try {
                BufferedReader(InputStreamReader(assets.open("hadith/sharh.txt"), StandardCharsets.UTF_8)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isBlank()) continue
                        val p = l.split("\t")
                        if (p.size < 3) continue
                        val id = p[0].trim()
                        val src = p[1].trim()
                        val expl = p[2].trim()
                        val ben = if (p.size > 3) p[3].trim() else ""
                        val cite = when {
                            p.size > 5 -> p[5].trim()
                            p.size > 4 -> p[4].trim()
                            else -> ""
                        }
                        loadedSharh[id] = Sharh(id, src, expl, ben, cite)
                    }
                }
            } catch (_: Throwable) {
            }
            cachedCategories = loadedCats
            cachedEntries = loadedEntries
            cachedSharh = loadedSharh
            if (!isFinishing && !isDestroyed) {
                runOnUiThread {
                    categories.clear()
                    categories.addAll(loadedCats)
                    entries.clear()
                    entries.addAll(loadedEntries)
                    sharhMap.clear()
                    sharhMap.putAll(loadedSharh)
                    renderCategories()
                    applyCategory(0, focusFirst = true)
                }
            }
        }
    }

    private fun renderCategories() {
        categoryBar.removeAllViews()
        chipViews.clear()
        for (i in categories.indices) {
            val tab = TextView(this).apply {
                text = categories[i]
                isFocusable = true
                isFocusableInTouchMode = true
                isSoundEffectsEnabled = false
                textSize = 13f
                setPadding(dp(14), dp(8), dp(14), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            }
            styleChip(tab, focused = false, selected = (i == selectedCat))
            tab.setOnFocusChangeListener { _, f -> styleChip(tab, f, i == selectedCat) }
            tab.setOnClickListener {
                applyCategory(i, focusFirst = false)
            }
            chipViews.add(tab)
            categoryBar.addView(tab)
        }
    }

    private fun applyCategory(catIndex: Int, focusFirst: Boolean) {
        selectedCat = catIndex
        for (i in chipViews.indices) {
            styleChip(chipViews[i], chipViews[i].hasFocus(), i == selectedCat)
        }
        filteredEntries = if (categories.isEmpty()) entries else entries.filter { it.categoryIdx == selectedCat }
        currentPage = 0
        renderListPage(focusFirst)
    }

    private fun renderListPage(focusFirst: Boolean, focusLast: Boolean = false) {
        listPane.removeAllViews()
        rowViews.clear()

        val totalPages = ((filteredEntries.size + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
        currentPage = currentPage.coerceIn(0, totalPages - 1)
        pageLabel.text = "${toArabicDigits(currentPage + 1)} / ${toArabicDigits(totalPages)}"

        val start = currentPage * PAGE_SIZE
        val end = (start + PAGE_SIZE).coerceAtMost(filteredEntries.size)
        val slice = if (start < end) filteredEntries.subList(start, end) else emptyList()

        for ((idxInPage, entry) in slice.withIndex()) {
            val item = TextView(this).apply {
                id = View.generateViewId()
                text = entry.titleText
                maxLines = 2
                isFocusable = true
                isFocusableInTouchMode = true
                isSoundEffectsEnabled = false
                textSize = 14f
                setPadding(dp(14), dp(10), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
            }
            styleRow(item, focused = false)
            item.setOnFocusChangeListener { _, f ->
                styleRow(item, f)
                if (f) showEntry(entry)
            }
            item.setOnClickListener { showEntry(entry) }
            item.setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (idxInPage == slice.lastIndex && currentPage + 1 < totalPages) {
                            currentPage++
                            renderListPage(focusFirst = true)
                            return@setOnKeyListener true
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (idxInPage == 0 && currentPage > 0) {
                            currentPage--
                            renderListPage(focusFirst = false, focusLast = true)
                            return@setOnKeyListener true
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        detailScroll.requestFocus()
                        return@setOnKeyListener true
                    }
                }
                false
            }
            rowViews.add(item)
            listPane.addView(item)
        }

        listScroll.scrollTo(0, 0)
        if (slice.isNotEmpty()) {
            showEntry(slice.first())
            if (focusLast) {
                rowViews.lastOrNull()?.requestFocus()
            } else if (focusFirst) {
                rowViews.firstOrNull()?.requestFocus()
            }
        } else {
            detailGrade.text = ""
            detailText.text = "لا توجد أحاديث في هذا التصنيف."
            detailSharh.text = ""
        }
    }

    private fun showEntry(entry: Entry) {
        val sh = sharhMap[entry.id]
        val src = if (sh != null && sh.sourceLabel.isNotBlank()) sh.sourceLabel else entry.sourceCode
        detailGrade.text = "$src   •   الحكم: ${entry.grade}"
        detailText.text = entry.fullText
        detailSharh.text = if (sh != null) {
            buildString {
                if (sh.explanation.isNotBlank()) append("الشرح:\n").append(sh.explanation).append("\n\n")
                if (sh.benefits.isNotBlank()) append("الفوائد:\n").append(sh.benefits).append("\n\n")
                if (sh.citations.isNotBlank()) append("التخريج:\n").append(sh.citations)
            }.trim()
        } else ""
        detailScroll.scrollTo(0, 0)
    }

    private fun styleChip(tv: TextView, focused: Boolean, selected: Boolean) {
        val src = when {
            focused -> chipFocusedBg
            selected -> chipSelectedBg
            else -> chipIdleBg
        }
        tv.background = src.constantState?.newDrawable()?.mutate() ?: src
        tv.setTextColor(if (focused) Color.rgb(20, 26, 39) else if (selected) accentColor else Color.WHITE)
    }

    private fun styleRow(tv: TextView, focused: Boolean) {
        val src = if (focused) rowFocusedBg else rowIdleBg
        tv.background = src.constantState?.newDrawable()?.mutate() ?: src
        tv.setTextColor(if (focused) Color.rgb(20, 26, 39) else Color.WHITE)
    }

    private fun toArabicDigits(n: Int): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return n.toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun finish() {
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}