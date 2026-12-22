package com.wael.tvlauncher.shared

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/**
 * 100% Native Kotlin glassmorphic Center Card supporting ALL 15 tabs:
 * prayer, imsakiyyah, weather, news, worldNews, localNews, techNews,
 * standings, matches, sacred, notes, birthdays (including memorial / ذكرى وفاة),
 * islamicEvents, nationalEvents, globalEvents.
 *
 * Guarantees the bottom Progress Bar pauses IMMEDIATELY when setPausedForBrowse(true)
 * (OK / manual tab flip) and resumes ONLY on setPausedForBrowse(false) (BACK).
 */
class NativeCenterCardView(
    private val context: Context,
    private val isScreensaver: Boolean = false
) : FrameLayout(context) {

    private val contentWrap = LinearLayout(context)
    private val headerRow = LinearLayout(context)
    private val titleView = TextView(context)
    private val badgeView = TextView(context)
    private val tabDotsRow = LinearLayout(context)
    private val rowsContainer = LinearLayout(context)
    private val progressTrack = FrameLayout(context)
    private val progressFill = View(context)

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var cardFocused: Boolean = false
    private var pausedForBrowse: Boolean = false
    private var isHostPaused: Boolean = false
    private var autoRotateEnabled: Boolean = true
    private var rotateDurationMs: Long = 10_000L

    private var activeTabs: List<String> = DEFAULT_TAB_ORDER
    private var activeTabIdx: Int = 0
    private var snapshot: NativeDataEngine.LiveSnapshot = NativeDataEngine.getSnapshot(context)

    private var progressAnim: ValueAnimator? = null
    private var progressCurrentFraction: Float = 0f

    private var cardAlpha: Float = 0.78f
    private var cardScale: Float = 1.0f
    private var cardGlow: Float = 0.6f
    private var cardLight: Float = 1.0f
    private var cardFrameDp: Float = 1.3f
    private var cardNoBlur: Boolean = false
    private var fontScale: Float = 1.0f

    private var lastBgDrawable: GradientDrawable? = null

    init {
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        clipChildren = true
        clipToPadding = true
        isFocusable = false
        isClickable = false

        contentWrap.orientation = LinearLayout.VERTICAL
        contentWrap.layoutDirection = View.LAYOUT_DIRECTION_RTL
        contentWrap.setPadding(dp(18), dp(14), dp(18), dp(14))

        // Header row
        headerRow.orientation = LinearLayout.HORIZONTAL
        headerRow.gravity = Gravity.CENTER_VERTICAL
        headerRow.layoutDirection = View.LAYOUT_DIRECTION_RTL

        titleView.setTextColor(Color.WHITE)
        titleView.maxLines = 1
        titleView.ellipsize = TextUtils.TruncateAt.END
        titleView.includeFontPadding = false
        headerRow.addView(titleView, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        badgeView.setTextColor(Color.WHITE)
        badgeView.maxLines = 1
        badgeView.includeFontPadding = false
        badgeView.setPadding(dp(10), dp(3), dp(10), dp(3))
        headerRow.addView(badgeView, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(8)
        })
        contentWrap.addView(headerRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Tiny tab indicator dots
        tabDotsRow.orientation = LinearLayout.HORIZONTAL
        tabDotsRow.gravity = Gravity.CENTER
        tabDotsRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
        tabDotsRow.setPadding(0, dp(6), 0, dp(4))
        contentWrap.addView(tabDotsRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Body rows
        rowsContainer.orientation = LinearLayout.VERTICAL
        rowsContainer.layoutDirection = View.LAYOUT_DIRECTION_RTL
        rowsContainer.setPadding(0, dp(4), 0, dp(8))
        contentWrap.addView(rowsContainer, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        addView(contentWrap, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // Bottom progress bar track + fill (flush at bottom edge)
        progressTrack.setBackgroundColor(Color.argb(42, 255, 255, 255))
        progressFill.setBackgroundColor(accentColor)
        progressFill.pivotX = 0f
        progressFill.scaleX = 0f
        progressTrack.addView(progressFill, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(progressTrack, LayoutParams(LayoutParams.MATCH_PARENT, dp(3)).apply {
            gravity = Gravity.BOTTOM
        })

        // Use clipToOutline instead of clipPath to cut GPU overdraw
        clipToOutline = true

        applySettings()
        renderCurrentTab(animate = false)
    }

    fun getCurrentTabKey(): String = activeTabs.getOrElse(activeTabIdx) { "prayer" }
    fun getActiveTabListCsv(): String = activeTabs.joinToString(",")

    fun setAccentColor(color: Int) {
        if (accentColor != color) {
            accentColor = color
            applyCardSurface()
            progressFill.setBackgroundColor(color)
            renderDots()
        }
    }

    fun setFocusedVisual(focused: Boolean) {
        if (cardFocused != focused) {
            cardFocused = focused
            applyCardSurface()
        }
    }

    /**
     * Immediately pauses both auto-rotation AND the bottom progress bar on OK / manual browse,
     * and only resumes when released with BACK.
     */
    fun setPausedForBrowse(paused: Boolean) {
        if (pausedForBrowse == paused) return
        pausedForBrowse = paused
        applyCardSurface()
        syncProgressPlayback()
    }

    fun setHostPaused(paused: Boolean) {
        isHostPaused = paused
        syncProgressPlayback()
    }

    fun updateData(newSnapshot: NativeDataEngine.LiveSnapshot) {
        snapshot = newSnapshot
        renderCurrentTab(animate = false)
    }

    fun stepTab(delta: Int) {
        if (activeTabs.isEmpty()) return
        val size = activeTabs.size
        activeTabIdx = ((activeTabIdx + delta) % size + size) % size
        progressCurrentFraction = 0f
        progressFill.scaleX = 0f
        renderCurrentTab(animate = true)
        restartOrFreezeProgress()
    }

    fun applySettings() {
        val sp = SettingsStore.prefs(context)
        if (isScreensaver) {
            cardAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.72f).coerceIn(0.05f, 1.0f)
            cardScale = 1.0f
            fontScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERFONTSIZE, 1.0f).coerceIn(0.75f, 1.35f)
            rotateDurationMs = (SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 10).coerceIn(4, 120)) * 1000L
            autoRotateEnabled = true
            val ssTabsRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTABS, "")
            activeTabs = parseStringList(ssTabsRaw).ifEmpty { DEFAULT_TAB_ORDER }
        } else {
            cardAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDALPHA, 0.78f).coerceIn(0.05f, 1.0f)
            cardScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDSCALE, 1.0f).coerceIn(0.75f, 1.30f)
            cardGlow = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDGLOW, 0.6f).coerceIn(0f, 1.5f)
            cardLight = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDLIGHT, 1.0f).coerceIn(0.5f, 1.6f)
            cardFrameDp = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDFRAME, 1.3f).coerceIn(0f, 4f)
            cardNoBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDNOBLUR, false)
            fontScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_FONTSCALE, 1.0f).coerceIn(0.75f, 1.35f)
            rotateDurationMs = (SettingsStore.getIntSafely(sp, SettingsStore.KEY_CARDROTATESECONDS, 10).coerceIn(4, 120)) * 1000L
            val orderRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_TABORDER, "")
            val enabledRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_ENABLEDTABS, "")
            val order = parseStringList(orderRaw).ifEmpty { DEFAULT_TAB_ORDER }
            val enabled = parseStringList(enabledRaw).toSet()
            activeTabs = if (enabled.isNotEmpty()) {
                order.filter { it in enabled }.ifEmpty { listOf("prayer") }
            } else {
                order
            }
        }
        if (activeTabIdx >= activeTabs.size) activeTabIdx = 0

        val show = if (isScreensaver) true else SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWMAINCARD, true)
        visibility = if (show) View.VISIBLE else View.GONE

        scaleX = cardScale
        scaleY = cardScale
        applyCardSurface()
        progressFill.setBackgroundColor(accentColor)
        renderCurrentTab(animate = false)
        syncProgressPlayback()
    }

    private fun applyCardSurface() {
        val effAlpha = (cardAlpha * cardLight.coerceAtMost(1.25f)).coerceIn(0.08f, 0.96f)
        val topBase = NativeResourcePool.mixColor(Color.rgb(16, 22, 36), accentColor, if (cardNoBlur) 0.04f else 0.14f)
        val botBase = Color.rgb(10, 14, 24)
        val topFill = NativeResourcePool.withAlpha(topBase, effAlpha)
        val botFill = NativeResourcePool.withAlpha(botBase, (effAlpha * 0.92f).coerceIn(0.06f, 0.95f))

        val strokeDp = when {
            pausedForBrowse -> (cardFrameDp + 1.4f).coerceAtLeast(2.4f)
            cardFocused -> (cardFrameDp + 0.9f).coerceAtLeast(2.0f)
            else -> cardFrameDp
        }
        val strokeColor = when {
            pausedForBrowse -> NativeResourcePool.withAlpha(accentColor, 0.95f)
            cardFocused -> NativeResourcePool.withAlpha(Color.WHITE, 0.85f)
            else -> NativeResourcePool.withAlpha(accentColor, (0.28f + cardGlow * 0.25f).coerceIn(0.18f, 0.68f))
        }
        val gd = NativeResourcePool.applyGlassBackground(
            existing = lastBgDrawable,
            fillTop = topFill,
            fillBottom = botFill,
            cornerRadiusPx = dpF(20f),
            strokeWidthPx = dp(strokeDp),
            strokeColor = strokeColor,
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
        )
        lastBgDrawable = gd
        background = gd

        badgeView.background = NativeResourcePool.applyGlassBackground(
            existing = badgeView.background as? GradientDrawable,
            fillTop = NativeResourcePool.withAlpha(accentColor, 0.28f),
            fillBottom = NativeResourcePool.withAlpha(accentColor, 0.14f),
            cornerRadiusPx = dpF(999f),
            strokeWidthPx = dp(1),
            strokeColor = NativeResourcePool.withAlpha(accentColor, 0.50f)
        )
    }

    private fun canAutoRotate(): Boolean =
        visibility == View.VISIBLE && !isHostPaused && !pausedForBrowse && autoRotateEnabled && activeTabs.size > 1

    private fun ensureProgressAnim(): ValueAnimator {
        progressAnim?.let { return it }
        return ValueAnimator.ofFloat(0f, 1f).apply {
            interpolator = LinearInterpolator()
            duration = rotateDurationMs
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                progressCurrentFraction = f
                progressFill.scaleX = f
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationStart(animation: Animator) { cancelled = false }
                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled && canAutoRotate()) {
                        stepTab(1)
                    }
                }
            })
        }.also { progressAnim = it }
    }

    private fun syncProgressPlayback() {
        val anim = ensureProgressAnim()
        if (canAutoRotate()) {
            if (anim.duration != rotateDurationMs) anim.duration = rotateDurationMs
            if (!anim.isRunning) {
                anim.currentPlayTime = (progressCurrentFraction.coerceIn(0f, 0.99f) * rotateDurationMs).toLong()
                anim.start()
            }
        } else {
            // Immediately freeze the progress bar at its exact position on OK / pause.
            if (anim.isRunning) {
                anim.cancel()
                progressFill.scaleX = progressCurrentFraction
            }
        }
    }

    private fun restartOrFreezeProgress() {
        val anim = ensureProgressAnim()
        if (anim.isRunning) anim.cancel()
        progressCurrentFraction = 0f
        progressFill.scaleX = 0f
        if (canAutoRotate()) {
            anim.duration = rotateDurationMs
            anim.currentPlayTime = 0L
            anim.start()
        }
    }

    private fun renderDots() {
        tabDotsRow.removeAllViews()
        val count = activeTabs.size.coerceAtMost(15)
        if (count <= 1) return
        for (i in 0 until count) {
            val active = i == activeTabIdx
            val dot = View(context).apply {
                background = NativeResourcePool.applyGlassBackground(
                    existing = null,
                    fillTop = if (active) accentColor else Color.argb(95, 255, 255, 255),
                    fillBottom = if (active) accentColor else Color.argb(95, 255, 255, 255),
                    cornerRadiusPx = dpF(999f)
                )
            }
            tabDotsRow.addView(dot, LinearLayout.LayoutParams(dp(if (active) 16 else 5), dp(4)).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            })
        }
    }

    private fun renderCurrentTab(animate: Boolean) {
        val tab = getCurrentTabKey()
        val sp = SettingsStore.prefs(context)
        val uiFont = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal")
        val sacredFont = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri")
        val tfBold = NativeResourcePool.getFont(context, uiFont, bold = true)
        val tfNorm = NativeResourcePool.getFont(context, uiFont, bold = false)
        val tfSacred = NativeResourcePool.getFont(context, sacredFont, bold = false)
        val eastern = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKNUMERALS, "western") == "eastern"
        val use24 = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)

        titleView.typeface = tfBold
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f * fontScale)
        badgeView.typeface = tfBold
        badgeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f * fontScale)
        badgeView.text = if (pausedForBrowse) "وضع التصفح" else tabBadge(tab)

        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val loc = try { JSONObject(locRaw) } catch (_: Throwable) { JSONObject() }
        val lat = loc.optDouble("lat", 31.8667)
        val lon = loc.optDouble("lon", 35.45)
        val tz = loc.optString("timeZone", "auto")
        val method = SettingsStore.getIntSafely(sp, SettingsStore.KEY_PRAYERMETHOD, 4)
        val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val hijriOffset = SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0)

        rowsContainer.removeAllViews()
        titleView.text = tabTitle(tab)

        fun addRow(left: String, right: String, highlight: Boolean = false, memorial: Boolean = false, sacred: Boolean = false) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(10), dp(5), dp(10), dp(5))
                if (highlight || memorial) {
                    background = NativeResourcePool.applyGlassBackground(
                        existing = null,
                        fillTop = if (memorial) Color.argb(65, 92, 68, 128) else NativeResourcePool.withAlpha(accentColor, 0.24f),
                        fillBottom = if (memorial) Color.argb(40, 42, 30, 62) else NativeResourcePool.withAlpha(accentColor, 0.10f),
                        cornerRadiusPx = dpF(10f),
                        strokeWidthPx = dp(1),
                        strokeColor = if (memorial) Color.argb(120, 196, 181, 253) else NativeResourcePool.withAlpha(accentColor, 0.50f)
                    )
                }
            }
            val lTv = TextView(context).apply {
                text = NativeResourcePool.localizeDigits(left, eastern)
                typeface = if (sacred) tfSacred else if (highlight) tfBold else tfNorm
                setTextSize(TypedValue.COMPLEX_UNIT_SP, (if (sacred) 15f else 13f) * fontScale)
                setTextColor(if (highlight) Color.WHITE else Color.argb(232, 236, 244, 255))
                maxLines = if (sacred) 3 else 1
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
            }
            row.addView(lTv, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            if (right.isNotBlank()) {
                val rTv = TextView(context).apply {
                    text = NativeResourcePool.localizeDigits(right, eastern)
                    typeface = tfBold
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * fontScale)
                    setTextColor(if (memorial) Color.rgb(221, 214, 254) else if (highlight) accentColor else Color.argb(215, 203, 213, 225))
                    maxLines = 1
                    includeFontPadding = false
                    setPadding(dp(8), 0, 0, 0)
                }
                row.addView(rTv, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
            }
            rowsContainer.addView(row, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(3)
            })
        }

        when (tab) {
            "prayer" -> {
                val prayers = PrayerTimeCalculator.calculate(lat, lon, tz, method, System.currentTimeMillis(), offsets)
                val cal = Calendar.getInstance(PrayerTimeCalculator.resolveTimeZone(tz))
                val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                val nextId = prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMin }?.id ?: "fajr"
                for (p in prayers) {
                    addRow(p.name, PrayerTimeCalculator.formatTime(p.minutes, use24), highlight = (p.id == nextId))
                }
            }
            "imsakiyyah" -> {
                val imsakOff = SettingsStore.getIntSafely(sp, SettingsStore.KEY_IMSAKOFFSETMINUTES, 10)
                val days = PrayerTimeCalculator.calculateImsakiyyah30Days(lat, lon, tz, method, offsets, imsakOff, hijriOffset, use24)
                val todayIdx = days.indexOfFirst { it.isToday }.coerceAtLeast(0)
                for (d in days.drop(todayIdx).take(5)) {
                    addRow("${d.hijriDate} (${d.weekdayAr})", "إمساك ${d.imsak} · مغرب ${d.maghrib}", highlight = d.isToday)
                }
            }
            "weather" -> {
                val w = snapshot.weather
                addRow("${w.cityName} — ${w.condition}", w.tempText, highlight = true)
                addRow(w.highLowText, "")
                addRow("الرطوبة النسبية", "${w.humidity}%")
                addRow("سرعة الرياح", "${w.windKmh} كم/س")
            }
            "news", "worldNews", "localNews", "techNews" -> {
                val list = when (tab) {
                    "worldNews" -> snapshot.newsByCategory["worldNews"]
                    "localNews" -> snapshot.newsByCategory["localNews"]
                    "techNews" -> snapshot.newsByCategory["techNews"]
                    else -> snapshot.newsByCategory["sports"] ?: snapshot.newsByCategory.values.firstOrNull()
                } ?: emptyList()
                if (list.isEmpty()) addRow("جاري تحديث الأخبار…", "")
                for (n in list.take(4)) addRow(n.headline, n.timeLabel)
            }
            "standings" -> {
                val lid = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LEAGUEID, "laliga")
                val rows = snapshot.standings[lid] ?: snapshot.standings.values.firstOrNull() ?: emptyList()
                for (r in rows.take(5)) {
                    addRow("${r.rank}. ${r.team}", "${r.points} نقطة (${r.gd})", highlight = r.rank == 1)
                }
            }
            "matches" -> {
                for (m in snapshot.matches.take(5)) {
                    addRow("${m.home} × ${m.away}", m.timeOrScore, highlight = m.status == "live")
                }
            }
            "sacred" -> {
                val item = snapshot.sacred.getOrNull((Calendar.getInstance().get(Calendar.DAY_OF_YEAR)) % snapshot.sacred.size.coerceAtLeast(1))
                if (item != null) {
                    addRow(item.text, "", sacred = true)
                    if (item.reference.isNotBlank()) addRow("— ${item.reference}", "")
                } else {
                    addRow("﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾", "", sacred = true)
                }
            }
            "notes" -> {
                val raw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_NOTESTASKS, "[]")
                val arr = try { JSONArray(raw) } catch (_: Throwable) { JSONArray() }
                if (arr.length() == 0) {
                    addRow("لا توجد ملاحظات أو مهام حالياً", "")
                } else {
                    for (i in 0 until arr.length().coerceAtMost(5)) {
                        val o = arr.optJSONObject(i) ?: continue
                        val txt = o.optString("text", o.optString("title", ""))
                        val kind = if (o.optBoolean("done", false)) "منجز" else "مهمة"
                        if (txt.isNotBlank()) addRow(txt, kind)
                    }
                }
            }
            "birthdays" -> {
                val list = NativeEventsHelper.getBirthdaysAndMemorials(context, tz)
                if (list.isEmpty()) addRow("لا توجد مناسبات شخصية مسجلة", "")
                for (ev in list.take(5)) {
                    addRow(ev.title, ev.subtitle, highlight = ev.isToday && !ev.isMemorial, memorial = ev.isMemorial)
                }
            }
            "islamicEvents" -> {
                for (ev in NativeEventsHelper.getIslamicEvents(context, tz, hijriOffset).take(5)) {
                    addRow(ev.title, ev.subtitle, highlight = ev.isToday)
                }
            }
            "nationalEvents" -> {
                for (ev in NativeEventsHelper.getNationalEvents(context, tz).take(5)) {
                    addRow(ev.title, ev.subtitle, highlight = ev.isToday)
                }
            }
            "globalEvents" -> {
                for (ev in NativeEventsHelper.getGlobalEvents(context, tz).take(5)) {
                    addRow(ev.title, ev.subtitle, highlight = ev.isToday)
                }
            }
            else -> addRow("جاري عرض البيانات", "")
        }

        renderDots()
        if (animate) {
            rowsContainer.alpha = 0f
            rowsContainer.translationX = dpF(-14f)
            NativeResourcePool.runWithTemporaryLayer(rowsContainer) {
                alpha(1f).translationX(0f).setDuration(220L)
            }
        }
    }

    private fun tabTitle(key: String): String = when (key) {
        "prayer" -> "مواقيت الصلاة"
        "imsakiyyah" -> "إمساكية رمضان"
        "weather" -> "حالة الطقس"
        "news" -> "أهم الأخبار"
        "worldNews" -> "أخبار العالم"
        "localNews" -> "الأخبار المحلية"
        "techNews" -> "أخبار التقنية"
        "standings" -> "ترتيب الدوري"
        "matches" -> "المباريات"
        "sacred" -> "آية وحديث"
        "notes" -> "الملاحظات والمهام"
        "birthdays" -> "أعياد الميلاد والذكريات"
        "islamicEvents" -> "المناسبات الإسلامية"
        "nationalEvents" -> "المناسبات الوطنية"
        "globalEvents" -> "المناسبات العالمية"
        else -> "لوحة المعلومات"
    }

    private fun tabBadge(key: String): String = when (key) {
        "prayer" -> "اليوم"
        "imsakiyyah" -> "رمضان"
        "weather" -> snapshot.weather.tempText
        "worldNews" -> "عالمي"
        "localNews" -> "محلي"
        "techNews" -> "تقنية"
        "news" -> "رياضة"
        "standings" -> "الجدول"
        "matches" -> "مباشر"
        "sacred" -> "تذكير"
        "notes" -> "مهامي"
        "birthdays" -> "ذكريات"
        "islamicEvents" -> "هجري"
        "nationalEvents" -> "وطني"
        "globalEvents" -> "عالمي"
        else -> ""
    }

    private fun parseStringList(raw: String): List<String> {
        val t = raw.trim()
        if (!t.startsWith("[")) return emptyList()
        return try {
            val arr = JSONArray(t)
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun destroy() {
        try { progressAnim?.cancel() } catch (_: Throwable) { }
        progressAnim = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncProgressPlayback()
    }

    override fun onDetachedFromWindow() {
        try { progressAnim?.cancel() } catch (_: Throwable) { }
        super.onDetachedFromWindow()
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dp(v: Float): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density

    companion object {
        val DEFAULT_TAB_ORDER = listOf(
            "prayer", "imsakiyyah", "weather", "news", "worldNews", "localNews",
            "techNews", "standings", "matches", "sacred", "notes", "birthdays",
            "islamicEvents", "nationalEvents", "globalEvents"
        )
    }
}
