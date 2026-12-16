package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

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

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private val categories = mutableListOf<String>()
    private val entries = mutableListOf<Entry>()
    private val sharhMap = HashMap<String, Sharh>()

    private lateinit var categoryBar: LinearLayout
    private lateinit var listPane: LinearLayout
    private lateinit var detailGrade: TextView
    private lateinit var detailText: TextView
    private lateinit var detailSharh: TextView

    private var selectedCat = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        window.decorView.setBackgroundColor(Color.rgb(12, 17, 27))

        loadHadithData()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.rgb(12, 17, 27))
            setPadding(dp(34), dp(22), dp(34), dp(22))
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

        val listScroll = ScrollView(this)
        listPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        listScroll.addView(listPane)
        split.addView(
            listScroll,
            LinearLayout.LayoutParams(dp(370), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(18) }
        )

        val detailScroll = ScrollView(this).apply {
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
        renderCategories()
        renderList()
    }

    private fun loadHadithData() {
        try {
            BufferedReader(InputStreamReader(assets.open("hadith/index.txt"), StandardCharsets.UTF_8)).use { br ->
                val header = br.readLine()
                if (!header.isNullOrBlank()) {
                    header.split("\t").map { it.trim() }.filter { it.isNotEmpty() }.forEach { categories.add(it) }
                }
                var line: String?
                while (br.readLine().also { line = it } != null) {
                    val l = line ?: continue
                    if (l.isBlank()) continue
                    val p = l.split("\t", limit = 6)
                    if (p.size < 5) continue
                    val cIdx = p[2].trim().toIntOrNull() ?: 0
                    val full = if (p.size >= 6 && p[5].trim().isNotEmpty()) p[5].trim() else p[4].trim()
                    entries.add(Entry(p[0].trim(), p[1].trim(), cIdx, p[3].trim(), p[4].trim(), full))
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
                    sharhMap[id] = Sharh(id, src, expl, ben, cite)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun renderCategories() {
        categoryBar.removeAllViews()
        for (i in categories.indices) {
            val tab = TextView(this).apply {
                text = categories[i]
                isFocusable = true
                isFocusableInTouchMode = true
                textSize = 13f
                setPadding(dp(14), dp(8), dp(14), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            }
            styleChip(tab, focused = false, selected = (i == selectedCat))
            tab.setOnFocusChangeListener { _, f -> styleChip(tab, f, i == selectedCat) }
            tab.setOnClickListener {
                selectedCat = i
                renderCategories()
                renderList()
            }
            categoryBar.addView(tab)
        }
    }

    private fun renderList() {
        listPane.removeAllViews()
        val filtered = if (categories.isEmpty()) entries else entries.filter { it.categoryIdx == selectedCat }
        val limit = filtered.take(100)
        for (entry in limit) {
            val item = TextView(this).apply {
                text = entry.titleText
                maxLines = 2
                isFocusable = true
                isFocusableInTouchMode = true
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
            listPane.addView(item)
        }
        if (filtered.isNotEmpty()) {
            showEntry(filtered.first())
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
    }

    private fun styleChip(tv: TextView, focused: Boolean, selected: Boolean) {
        tv.background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(if (focused) accentColor else if (selected) Color.argb(235, 34, 42, 59) else Color.TRANSPARENT)
            setStroke(dp(1), if (focused || selected) accentColor else Color.rgb(46, 55, 74))
        }
        tv.setTextColor(if (focused) Color.rgb(20, 26, 39) else if (selected) accentColor else Color.WHITE)
    }

    private fun styleRow(tv: TextView, focused: Boolean) {
        tv.background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(if (focused) accentColor else Color.argb(220, 22, 28, 42))
            setStroke(dp(1), if (focused) accentColor else Color.rgb(46, 55, 74))
        }
        tv.setTextColor(if (focused) Color.rgb(20, 26, 39) else Color.WHITE)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}