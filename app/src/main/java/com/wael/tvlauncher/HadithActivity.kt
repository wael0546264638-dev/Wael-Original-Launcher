package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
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
        private const val PAGE_SIZE = 14
        private val bgExecutor = Executors.newSingleThreadExecutor()

        @Volatile private var cachedCategories: List<String>? = null
        @Volatile private var cachedEntries: List<Entry>? = null
        @Volatile private var cachedSharh: Map<String, Sharh>? = null

        private val JSON_BOOKS = listOf(
            "data/hadith/nawawi_40.json" to "الأربعون النووية",
            "data/hadith/riyad_as_salihin.json" to "رياض الصالحين",
            "data/hadith/sahih_bukhari.json" to "صحيح البخاري",
            "data/hadith/sahih_muslim.json" to "صحيح مسلم"
        )
    }

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var pageBgColor: Int = Color.rgb(12, 17, 27)
    private val categories = mutableListOf<String>()
    private val entries = mutableListOf<Entry>()
    private val sharhMap = HashMap<String, Sharh>()
    private val chipViews = mutableListOf<TextView>()
    private val rowViews = mutableListOf<TextView>()
    private val favoritesSet = LinkedHashSet<String>()

    private lateinit var categoryBar: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var clearSearchBtn: TextView
    private lateinit var favFilterChip: TextView
    private lateinit var countBadge: TextView
    private lateinit var listScroll: ScrollView
    private lateinit var listPane: LinearLayout
    private lateinit var pagerRow: LinearLayout
    private lateinit var prevPageBtn: TextView
    private lateinit var pageLabel: TextView
    private lateinit var nextPageBtn: TextView
    private lateinit var detailScroll: ScrollView
    private lateinit var detailGrade: TextView
    private lateinit var favToggleBtn: TextView
    private lateinit var detailText: TextView
    private lateinit var detailSharh: TextView

    private lateinit var chipIdleBg: GradientDrawable
    private lateinit var chipSelectedBg: GradientDrawable
    private lateinit var chipFocusedBg: GradientDrawable
    private lateinit var rowIdleBg: GradientDrawable
    private lateinit var rowSelectedBg: GradientDrawable
    private lateinit var rowFocusedBg: GradientDrawable

    private var sacredTypeface: Typeface = Typeface.SERIF
    private var selectedCat = -1 // -1 = الكل، -2 = المفضلة، >=0 = تصنيف محدد
    private var currentPage = 0
    private var searchQuery = ""
    private var filteredEntries: List<Entry> = emptyList()
    private var activeEntry: Entry? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        pageBgColor = SettingsStore.resolvePageBgColor(this, accentColor)
        window.decorView.setBackgroundColor(pageBgColor)
        window.decorView.isSoundEffectsEnabled = false
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }

        loadFavoritesAndFont()

        chipIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(140, 22, 28, 42))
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
            setStroke(dp(1), Color.WHITE)
        }
        rowIdleBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(205, 22, 28, 42))
            setStroke(dp(1), Color.rgb(46, 55, 74))
        }
        rowSelectedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.argb(230, 30, 40, 62))
            setStroke(dp(1), accentColor)
        }
        rowFocusedBg = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
            setStroke(dp(1), Color.WHITE)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(pageBgColor)
            setPadding(dp(34), dp(20), dp(34), dp(18))
            isSoundEffectsEnabled = false
        }

        // Top header bar with title + search box + favorites quick chip + count
        val topHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        val title = TextView(this).apply {
            text = "الحديث النبوي الشريف"
            setTextColor(accentColor)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        topHeader.addView(title, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(16)
        })

        searchInput = EditText(this).apply {
            hint = "ابحث في متن الحديث أو الشرح..."
            setHintTextColor(Color.rgb(132, 146, 170))
            setTextColor(Color.WHITE)
            textSize = 14f
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            isSoundEffectsEnabled = false
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(215, 22, 29, 44))
                setStroke(dp(1), Color.rgb(52, 63, 84))
            }
            setOnFocusChangeListener { _, hasFocus ->
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(Color.argb(235, 26, 35, 52))
                    setStroke(dp(if (hasFocus) 2 else 1), if (hasFocus) accentColor else Color.rgb(52, 63, 84))
                }
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val q = s?.toString()?.trim() ?: ""
                    if (q != searchQuery) {
                        searchQuery = q
                        clearSearchBtn.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                        applyFilter(focusFirst = false)
                    }
                }
            })
        }
        topHeader.addView(searchInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8)
        })

        clearSearchBtn = TextView(this).apply {
            text = "مسح ✕"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            visibility = View.GONE
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            setPadding(dp(12), dp(8), dp(12), dp(8))
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleChip(this, f, false) }
            setOnClickListener {
                searchInput.setText("")
                searchQuery = ""
                visibility = View.GONE
                applyFilter(focusFirst = true)
            }
        }
        topHeader.addView(clearSearchBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(8)
        })

        favFilterChip = TextView(this).apply {
            text = "المفضلة ★"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            setPadding(dp(14), dp(8), dp(14), dp(8))
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f -> styleChip(this, f, selectedCat == -2) }
            setOnClickListener { applyCategory(-2, focusFirst = false) }
        }
        topHeader.addView(favFilterChip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(10)
        })

        countBadge = TextView(this).apply {
            text = "٠٠٠"
            setTextColor(Color.rgb(176, 189, 209))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
        }
        topHeader.addView(countBadge)
        root.addView(topHeader)

        val catScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isSmoothScrollingEnabled = false
        }
        categoryBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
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
            text = "١ / ١"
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
            LinearLayout.LayoutParams(dp(380), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(18) }
        )

        detailScroll = ScrollView(this).apply {
            isSmoothScrollingEnabled = false
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(235, 22, 28, 42))
                setStroke(dp(1), Color.rgb(46, 55, 74))
            }
            setPadding(dp(26), dp(20), dp(26), dp(20))
        }
        val detailCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val detailTopRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }
        detailGrade = TextView(this).apply {
            setTextColor(accentColor)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        favToggleBtn = TextView(this).apply {
            text = "☆ حفظ في المفضلة"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setPadding(dp(14), dp(7), dp(14), dp(7))
            styleChip(this, focused = false, selected = false)
            setOnFocusChangeListener { _, f ->
                val isFav = activeEntry?.let { favoritesSet.contains(it.id) } == true
                styleChip(this, f, isFav)
            }
            setOnClickListener { toggleCurrentFavorite() }
        }
        detailTopRow.addView(detailGrade, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(12)
        })
        detailTopRow.addView(favToggleBtn)
        detailCol.addView(detailTopRow)

        detailText = TextView(this).apply {
            text = "جاري تحميل الموسوعة الحديثية..."
            setTextColor(Color.rgb(245, 247, 251))
            textSize = 21f
            typeface = sacredTypeface
            setLineSpacing(0f, 1.5f)
            setPadding(0, 0, 0, dp(16))
        }
        detailSharh = TextView(this).apply {
            setTextColor(Color.rgb(184, 198, 220))
            textSize = 16f
            setLineSpacing(0f, 1.42f)
        }
        detailCol.addView(detailText)
        detailCol.addView(detailSharh)
        detailScroll.addView(detailCol)

        split.addView(detailScroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        root.addView(split, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
        loadHadithDataAsync()
    }

    private fun loadFavoritesAndFont() {
        val sp = SettingsStore.prefs(this)
        val rawFav = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FAVORITEHADITHIDS, "[]")
        try {
            val arr = JSONArray(rawFav)
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty()) favoritesSet.add(id)
            }
        } catch (_: Throwable) {
        }
        val fontKey = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri")
        sacredTypeface = resolveFont(fontKey)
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

    private fun loadHadithDataAsync() {
        val cCats = cachedCategories
        val cEntries = cachedEntries
        val cSharh = cachedSharh
        if (cCats != null && cEntries != null && cSharh != null) {
            categories.addAll(cCats)
            entries.addAll(cEntries)
            sharhMap.putAll(cSharh)
            finishInitAfterData()
            return
        }

        bgExecutor.execute {
            val loadedCats = ArrayList<String>(20)
            val loadedEntries = ArrayList<Entry>(4500)
            val loadedSharh = HashMap<String, Sharh>(1200)

            // 1) Indexed thematic collections + Sharh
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

            // 2) Full 4 Hadith Books under data/hadith/*.json
            for ((assetPath, defaultBookName) in JSON_BOOKS) {
                try {
                    val raw = assets.open(assetPath).bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                    val rootObj = JSONObject(raw)
                    val meta = rootObj.optJSONObject("metadata")
                    val bookTitle = meta?.optString("arabicName", "")?.takeIf { it.isNotBlank() } ?: defaultBookName
                    val sourceLabel = meta?.optString("source", "")?.takeIf { it.isNotBlank() } ?: bookTitle
                    val arr = rootObj.optJSONArray("hadiths") ?: continue
                    val catIndex = loadedCats.size
                    loadedCats.add(bookTitle)
                    val slug = assetPath.substringAfterLast('/').substringBefore('.')
                    val maxCap = arr.length().coerceAtMost(650)
                    for (i in 0 until maxCap) {
                        val item = arr.optJSONObject(i) ?: continue
                        val num = item.optInt("number", i + 1)
                        val arabic = item.optString("arabic", "").trim()
                        if (arabic.isBlank()) continue
                        val preview = if (arabic.length > 74) arabic.substring(0, 72).trim() + "…" else arabic
                        val grade = if (slug.contains("bukhari") || slug.contains("muslim")) "صحيح" else "متفق عليه / صحيح"
                        loadedEntries.add(
                            Entry(
                                id = "$slug-$num",
                                sourceCode = sourceLabel,
                                categoryIdx = catIndex,
                                grade = grade,
                                titleText = "${toArabicDigits(num)}. $preview",
                                fullText = arabic
                            )
                        )
                    }
                } catch (_: Throwable) {
                }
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
                    finishInitAfterData()
                }
            }
        }
    }

    private fun finishInitAfterData() {
        renderCategories()
        val sp = SettingsStore.prefs(this)
        val savedId = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SELECTEDHADITHID, "")
        val initialCat = if (categories.isNotEmpty()) -1 else 0
        applyCategory(initialCat, focusFirst = true)
        if (savedId.isNotBlank()) {
            val idx = filteredEntries.indexOfFirst { it.id == savedId }
            if (idx >= 0) {
                currentPage = idx / PAGE_SIZE
                renderListPage(focusFirst = false)
                showEntry(filteredEntries[idx])
                val idxInPage = idx % PAGE_SIZE
                rowViews.getOrNull(idxInPage)?.requestFocus()
            }
        }
    }

    private fun renderCategories() {
        categoryBar.removeAllViews()
        chipViews.clear()

        // "الكل" chip at index 0 -> maps to selectedCat = -1
        val allChip = makeCategoryChip("الكل (${toArabicDigits(entries.size)})", -1)
        chipViews.add(allChip)
        categoryBar.addView(allChip)

        for (i in categories.indices) {
            val chip = makeCategoryChip(categories[i], i)
            chipViews.add(chip)
            categoryBar.addView(chip)
        }
    }

    private fun makeCategoryChip(label: String, catIdx: Int): TextView {
        return TextView(this).apply {
            text = label
            tag = catIdx
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
            styleChip(this, focused = false, selected = (catIdx == selectedCat))
            setOnFocusChangeListener { _, f -> styleChip(this, f, (tag as? Int) == selectedCat) }
            setOnClickListener { applyCategory(catIdx, focusFirst = false) }
        }
    }

    private fun applyCategory(catIndex: Int, focusFirst: Boolean) {
        selectedCat = catIndex
        for (tv in chipViews) {
            val catTag = tv.tag as? Int
            styleChip(tv, tv.hasFocus(), catTag == selectedCat)
        }
        styleChip(favFilterChip, favFilterChip.hasFocus(), selectedCat == -2)
        applyFilter(focusFirst)
    }

    private fun applyFilter(focusFirst: Boolean) {
        val base = when {
            selectedCat == -2 -> entries.filter { favoritesSet.contains(it.id) }
            selectedCat >= 0 -> entries.filter { it.categoryIdx == selectedCat }
            else -> entries
        }
        filteredEntries = if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.lowercase()
            base.filter { e ->
                val sh = sharhMap[e.id]
                e.fullText.lowercase().contains(q) ||
                    e.sourceCode.lowercase().contains(q) ||
                    (sh != null && (sh.explanation.lowercase().contains(q) || sh.benefits.lowercase().contains(q)))
            }
        }
        countBadge.text = "${toArabicDigits(filteredEntries.size)} حديث"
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
            val starPrefix = if (favoritesSet.contains(entry.id)) "★ " else ""
            val item = TextView(this).apply {
                id = View.generateViewId()
                text = starPrefix + entry.titleText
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
            styleRow(item, focused = false, selected = (activeEntry?.id == entry.id))
            item.setOnFocusChangeListener { _, f ->
                styleRow(item, f, activeEntry?.id == entry.id)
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
                        favToggleBtn.requestFocus()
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
            if (activeEntry == null || slice.none { it.id == activeEntry?.id }) {
                showEntry(slice.first())
            }
            if (focusLast) {
                rowViews.lastOrNull()?.requestFocus()
            } else if (focusFirst) {
                rowViews.firstOrNull()?.requestFocus()
            }
        } else {
            activeEntry = null
            detailGrade.text = ""
            detailText.text = if (selectedCat == -2) "لا توجد أحاديث محفوظة في المفضلة بعد." else "لا توجد أحاديث مطابقة."
            detailSharh.text = ""
            favToggleBtn.visibility = View.GONE
        }
    }

    private fun showEntry(entry: Entry) {
        activeEntry = entry
        favToggleBtn.visibility = View.VISIBLE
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
        } else {
            "المصدر: $src"
        }
        updateFavToggleButton()
        detailScroll.scrollTo(0, 0)
        SettingsStore.prefs(this).edit().putString(SettingsStore.KEY_SELECTEDHADITHID, entry.id).apply()
    }

    private fun updateFavToggleButton() {
        val e = activeEntry ?: return
        val isFav = favoritesSet.contains(e.id)
        favToggleBtn.text = if (isFav) "★ في المفضلة" else "☆ حفظ في المفضلة"
        styleChip(favToggleBtn, favToggleBtn.hasFocus(), isFav)
    }

    private fun toggleCurrentFavorite() {
        val e = activeEntry ?: return
        if (favoritesSet.contains(e.id)) {
            favoritesSet.remove(e.id)
        } else {
            favoritesSet.add(e.id)
        }
        val arr = JSONArray()
        favoritesSet.forEach { arr.put(it) }
        SettingsStore.updatePrefs(
            this,
            mapOf(SettingsStore.KEY_FAVORITEHADITHIDS to arr.toString()),
            broadcast = false
        )
        updateFavToggleButton()
        if (selectedCat == -2) {
            applyFilter(focusFirst = false)
        } else {
            // Update row star prefixes without losing focus
            val start = currentPage * PAGE_SIZE
            for (i in rowViews.indices) {
                val entry = filteredEntries.getOrNull(start + i) ?: continue
                val prefix = if (favoritesSet.contains(entry.id)) "★ " else ""
                rowViews[i].text = prefix + entry.titleText
            }
        }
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

    private fun styleRow(tv: TextView, focused: Boolean, selected: Boolean = false) {
        val src = when {
            focused -> rowFocusedBg
            selected -> rowSelectedBg
            else -> rowIdleBg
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
                    val totalPages = ((filteredEntries.size + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
                    if (currentPage + 1 < totalPages) {
                        currentPage++
                        renderListPage(focusFirst = true)
                    }
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_PAGE_UP -> {
                    if (currentPage > 0) {
                        currentPage--
                        renderListPage(focusFirst = false, focusLast = true)
                    }
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    if (searchInput.hasFocus() || searchQuery.isNotEmpty()) {
                        searchInput.setText("")
                        searchQuery = ""
                        clearSearchBtn.visibility = View.GONE
                        applyFilter(focusFirst = true)
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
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