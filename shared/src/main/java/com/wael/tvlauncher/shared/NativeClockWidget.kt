package com.wael.tvlauncher.shared

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.animation.PathInterpolator
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/**
 * 100% Native Kotlin Clock Widget used by both Home and Screensaver.
 * Supports all 10 styles:
 * classic, arabic-thin, digital-bold, classic-balanced, amiri, ruqaa, kufi, diwani,
 * analog-simple, analog-classic
 * plus adaptive gradient direction, Eastern/Western numerals, 12h/24h, Hijri + Gregorian date,
 * next prayer countdown line, Ramadan countdown, and font/scale/opacity prefs.
 */
class NativeClockWidget(
    private val context: Context,
    private val isScreensaver: Boolean = false
) : LinearLayout(context) {

    private val greetingView = TextView(context)
    private val analogView = AnalogClockView(context)
    private val digitalRow = LinearLayout(context)
    private val timeView = TextView(context)
    private val periodView = TextView(context)
    private val dateView = TextView(context)
    private val prayerLineView = TextView(context)
    private val ramadanBadge = TextView(context)

    private val handler = Handler(Looper.getMainLooper())
    private var running = false

    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var clockStyle: String = "classic"
    private var useGradient: Boolean = false
    private var gradDirection: String = "to-bottom"
    private var use24Hour: Boolean = false
    private var easternDigits: Boolean = false
    private var dateFormat: String = "both"
    private var clockScale: Float = 1.0f
    private var clockAlpha: Float = 1.0f
    private var showPrayerLine: Boolean = true
    private var showSmartGreeting: Boolean = true
    private var pulseEnabled: Boolean = true
    private var hasPaintedMinute: Boolean = false
    private var activePulseAnimator: AnimatorSet? = null
    private var fontClockPref: String = "tajawal"
    private var lastMinuteKey: Int = -1
    private var lastShaderSig: String = ""
    private var lastGreetingText: String = ""
    private var lastTimeText: String = ""
    private var lastPeriodText: String = ""
    private var lastDateText: String = ""
    private var lastPrayerText: String = ""
    private var lastRamadanText: String = ""
    private var maxAvailableHeightPx: Int = 0
    private var baseGreetingSpValue: Float = 13f
    private var baseTimeSpValue: Float = 66f
    private var baseDialPxValue: Int = 142
    private var basePeriodSpValue: Float = 19f
    private var baseDateSpValue: Float = 15.5f
    private var basePrayerSpValue: Float = 13.5f
    private var baseRamadanSpValue: Float = 18f
    private var appliedFitScale: Float = 1.0f

    private val arabicMonthsGreg = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val arabicDays = arrayOf(
        "", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            updateClockNow()
            val analog = isAnalogStyle(clockStyle)
            val nowMs = System.currentTimeMillis()
            val delay = if (analog) {
                (1000L - (nowMs % 1000L)).coerceIn(200L, 1000L)
            } else {
                (60_000L - (nowMs % 60_000L)).coerceIn(1000L, 60_000L)
            }
            handler.postDelayed(this, delay)
        }
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        clipChildren = false
        clipToPadding = false
        isFocusable = false
        isClickable = false

        greetingView.includeFontPadding = false
        greetingView.gravity = Gravity.CENTER
        greetingView.setTextColor(NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.56f))
        greetingView.setShadowLayer(dpF(8f), 0f, dpF(2f), Color.argb(175, 0, 0, 0))
        greetingView.setPadding(dp(10), 0, dp(10), dp(4))
        addView(greetingView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })

        val dialSize = dp(if (isScreensaver) 176 else 148)
        addView(analogView, LayoutParams(dialSize, dialSize).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(6)
        })

        digitalRow.orientation = HORIZONTAL
        digitalRow.gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
        digitalRow.layoutDirection = View.LAYOUT_DIRECTION_LTR
        digitalRow.clipChildren = false
        digitalRow.clipToPadding = false

        timeView.includeFontPadding = false
        timeView.fontFeatureSettings = "tnum"
        timeView.setTextColor(Color.WHITE)
        timeView.setShadowLayer(dpF(14f), 0f, dpF(4f), Color.argb(145, 0, 0, 0))
        timeView.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, oldR, ob ->
            if ((r - l) != (oldR - ol) || (b - t) != (ob - ot)) {
                applyClockGradientIfNeeded(force = false)
            }
        }

        periodView.includeFontPadding = false
        periodView.setTextColor(Color.argb(215, 232, 240, 255))
        periodView.setShadowLayer(dpF(8f), 0f, dpF(2f), Color.argb(135, 0, 0, 0))
        periodView.setPadding(dp(6), 0, 0, dp(10))
        periodView.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, oldR, ob ->
            if ((r - l) != (oldR - ol) || (b - t) != (ob - ot)) {
                applyClockGradientIfNeeded(force = false)
            }
        }

        digitalRow.addView(timeView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        digitalRow.addView(periodView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(digitalRow, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })

        dateView.includeFontPadding = false
        dateView.gravity = Gravity.CENTER
        dateView.setTextColor(Color.argb(232, 240, 246, 255))
        dateView.setShadowLayer(dpF(8f), 0f, dpF(2f), Color.argb(165, 0, 0, 0))
        dateView.setPadding(dp(8), dp(2), dp(8), 0)
        addView(dateView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })

        prayerLineView.includeFontPadding = false
        prayerLineView.gravity = Gravity.CENTER
        prayerLineView.setTextColor(NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.34f))
        prayerLineView.setShadowLayer(dpF(8f), 0f, dpF(2f), Color.argb(195, 0, 0, 0))
        prayerLineView.setPadding(dp(10), dp(5), dp(10), 0)
        addView(prayerLineView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })

        ramadanBadge.includeFontPadding = true
        ramadanBadge.gravity = Gravity.CENTER
        ramadanBadge.setTextColor(Color.WHITE)
        ramadanBadge.setShadowLayer(dpF(10f), 0f, dpF(2f), Color.argb(165, 0, 0, 0))
        ramadanBadge.setPadding(dp(8), dp(2), dp(8), dp(2))
        ramadanBadge.visibility = View.GONE
        ramadanBadge.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, oldR, ob ->
            if ((r - l) != (oldR - ol) || (b - t) != (ob - ot)) {
                updateRamadanBadgeStyle()
            }
        }
        addView(ramadanBadge, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(8)
        })

        applySettings()
    }

    fun setAccentColor(color: Int) {
        if (accentColor != color) {
            accentColor = color
            analogView.accentColor = color
            greetingView.setTextColor(NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.56f))
            prayerLineView.setTextColor(NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.34f))
            lastShaderSig = ""
            lastMinuteKey = -1
            applyClockGradientIfNeeded(force = true)
            updateRamadanBadgeStyle()
            updateClockNow()
        }
    }

    fun applySettings() {
        val sp = SettingsStore.prefs(context)
        clockStyle = if (isScreensaver) {
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, "analog-simple")
        } else {
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKSTYLE, "classic")
        }.trim().lowercase(Locale.US)

        fontClockPref = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTCLOCK, "tajawal")
        useGradient = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CLOCKADAPTIVECOLOR, false)
        gradDirection = if (isScreensaver) {
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SSCLOCKGRADIENTDIRECTION, "to-bottom")
        } else {
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKGRADIENTDIRECTION, "to-bottom")
        }
        use24Hour = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)
        easternDigits = SettingsStore.isEasternNumerals(sp)
        dateFormat = if (isScreensaver) {
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERDATEFORMAT, "both")
        } else {
            SettingsStore.getStringSafely(sp, SettingsStore.KEY_DATEFORMAT, "both")
        }
        clockScale = if (isScreensaver) {
            SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.0f).coerceIn(0.65f, 1.6f)
        } else {
            1.0f
        }
        clockAlpha = if (isScreensaver) {
            SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCLOCKALPHA, 1.0f).coerceIn(0.25f, 1.0f)
        } else {
            1.0f
        }
        showPrayerLine = if (isScreensaver) {
            SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE, true)
        } else {
            true
        }
        showSmartGreeting = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOW_SMART_GREETING, true)
        greetingView.visibility = if (showSmartGreeting && !isScreensaver) View.VISIBLE else View.GONE
        pulseEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CLOCKMINUTEPULSE, true)
        if (!pulseEnabled) {
            cancelMinutePulse()
        }

        val isAnalog = isAnalogStyle(clockStyle)
        analogView.visibility = if (isAnalog) View.VISIBLE else View.GONE
        digitalRow.visibility = if (isAnalog) View.GONE else View.VISIBLE

        val tf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getClockFont(context, clockStyle, fontClockPref))
        val uiTf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal"), bold = false))
        val uiBoldTf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal"), bold = true))

        analogView.isClassic = (clockStyle == "analog-classic")
        analogView.accentColor = accentColor
        analogView.clockTypeface = tf

        baseTimeSpValue = when (clockStyle) {
            "arabic-thin" -> if (isScreensaver) 82f else 68f
            "digital-bold" -> if (isScreensaver) 86f else 70f
            "classic-balanced" -> if (isScreensaver) 78f else 64f
            "amiri" -> if (isScreensaver) 84f else 68f
            "ruqaa" -> if (isScreensaver) 82f else 66f
            "kufi" -> if (isScreensaver) 74f else 60f
            "diwani" -> if (isScreensaver) 86f else 70f
            else -> if (isScreensaver) 80f else 66f
        } * clockScale
        basePeriodSpValue = (19f * clockScale).coerceIn(12f, 30f)
        baseDialPxValue = dp((if (isScreensaver) 172 else 138) * clockScale)
        baseDateSpValue = (if (isScreensaver) 17f else 15.5f) * clockScale.coerceIn(0.8f, 1.25f)
        basePrayerSpValue = (if (isScreensaver) 14.5f else 13.5f) * clockScale.coerceIn(0.8f, 1.25f)
        baseRamadanSpValue = if (isScreensaver) 21f else 18f

        baseGreetingSpValue = if (isScreensaver) 15f else 13.5f
        greetingView.typeface = uiBoldTf
        timeView.typeface = tf
        timeView.letterSpacing = if (clockStyle == "arabic-thin") 0.04f else -0.01f
        periodView.typeface = uiBoldTf
        periodView.visibility = if (use24Hour) View.GONE else View.VISIBLE
        dateView.typeface = uiTf
        dateView.visibility = if (dateFormat == "none") View.GONE else View.VISIBLE
        prayerLineView.typeface = uiBoldTf
        prayerLineView.visibility = if (showPrayerLine) View.VISIBLE else View.GONE
        ramadanBadge.typeface = uiBoldTf

        applyFittedSizes(1.0f)
        updateRamadanBadgeStyle()

        alpha = clockAlpha
        lastShaderSig = ""
        lastMinuteKey = -1
        hasPaintedMinute = false
        lastGreetingText = ""
        lastTimeText = ""
        lastPeriodText = ""
        lastDateText = ""
        lastPrayerText = ""
        lastRamadanText = ""
        updateClockNow()
        fitWithinAvailableHeight()
        applyClockGradientIfNeeded(force = true)

        if (running) {
            handler.removeCallbacks(tickRunnable)
            handler.post(tickRunnable)
        }
    }

    /** Constrains the clock's real layout height strictly between Weather/TopBar and the protected Adhkar capsule. */
    fun setMaxAvailableHeightPx(maxPx: Int) {
        val safeMax = maxPx.coerceAtLeast(dp(96))
        if (kotlin.math.abs(maxAvailableHeightPx - safeMax) <= 2) return
        maxAvailableHeightPx = safeMax
        fitWithinAvailableHeight()
    }

    private fun applyFittedSizes(scale: Float) {
        appliedFitScale = scale
        greetingView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (baseGreetingSpValue * scale).coerceAtLeast(10f))
        greetingView.setPadding(dp(10), 0, dp(10), dp(3f * scale))
        timeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (baseTimeSpValue * scale).coerceAtLeast(28f))
        periodView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (basePeriodSpValue * scale).coerceAtLeast(10f))
        periodView.setPadding(dp(5f * scale), 0, 0, dp(8f * scale))

        val dialPx = (baseDialPxValue * scale).toInt().coerceAtLeast(dp(72))
        (analogView.layoutParams as? LayoutParams)?.let { lp ->
            val botM = dp(4f * scale).coerceAtLeast(dp(2))
            if (lp.width != dialPx || lp.height != dialPx || lp.bottomMargin != botM) {
                lp.width = dialPx
                lp.height = dialPx
                lp.bottomMargin = botM
                analogView.layoutParams = lp
            }
        }

        dateView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (baseDateSpValue * scale).coerceAtLeast(10.5f))
        dateView.setPadding(dp(8), dp(2f * scale), dp(8), 0)
        prayerLineView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (basePrayerSpValue * scale).coerceAtLeast(10.0f))
        prayerLineView.setPadding(dp(10), dp(4f * scale), dp(10), 0)
        ramadanBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, (baseRamadanSpValue * scale).coerceAtLeast(12f))
        (ramadanBadge.layoutParams as? LayoutParams)?.let { rlp ->
            val topM = dp(6f * scale).coerceAtLeast(dp(2))
            if (rlp.topMargin != topM) {
                rlp.topMargin = topM
                ramadanBadge.layoutParams = rlp
            }
        }
    }

    private fun fitWithinAvailableHeight() {
        val cap = maxAvailableHeightPx
        if (cap <= 0) return
        val maxW = (parent as? View)?.width?.takeIf { it > dp(80) }
            ?: (context.resources.displayMetrics.widthPixels * 0.44f).toInt()
        val wSpec = MeasureSpec.makeMeasureSpec(maxW.coerceAtLeast(dp(140)), MeasureSpec.AT_MOST)
        val hUnsp = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

        // Step down gently until the real measured layout height fits strictly within the clock budget
        val candidates = floatArrayOf(1.0f, 0.92f, 0.85f, 0.78f, 0.72f, 0.66f, 0.60f, 0.54f)
        for (s in candidates) {
            applyFittedSizes(s)
            measure(wSpec, hUnsp)
            if (measuredHeight <= cap) {
                break
            }
        }
        lastShaderSig = ""
        applyClockGradientIfNeeded(force = true)
        requestLayout()
    }

    private fun updateRamadanBadgeStyle() {
        // Matches .ramadan-countdown in src/styles.css: bold adaptive gradient text (no cramped pill)
        ramadanBadge.background = null
        val w = ramadanBadge.width.toFloat()
        val h = ramadanBadge.height.toFloat()
        if (w > 1f && h > 1f) {
            val endCol = NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.12f)
            ramadanBadge.paint.shader = LinearGradient(
                0f, 0f, w, h,
                Color.WHITE, endCol,
                Shader.TileMode.CLAMP
            )
            ramadanBadge.invalidate()
        } else {
            ramadanBadge.paint.shader = null
            ramadanBadge.setTextColor(NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.45f))
        }
    }

    private fun applyClockGradientIfNeeded(force: Boolean) {
        if (!useGradient) {
            if (timeView.paint.shader != null || force) {
                timeView.paint.shader = null
                timeView.setTextColor(Color.WHITE)
                timeView.invalidate()
            }
            if (periodView.paint.shader != null || force) {
                periodView.paint.shader = null
                periodView.setTextColor(Color.argb(220, 232, 240, 255))
                periodView.invalidate()
            }
            lastShaderSig = "solid"
            return
        }
        val w = timeView.width.toFloat()
        val h = timeView.height.toFloat()
        if (w <= 1f || h <= 1f) return
        val dir = gradDirection.trim().lowercase(Locale.US)
        val sig = "$dir|$accentColor|${w.toInt()}x${h.toInt()}|${periodView.width}x${periodView.height}"
        if (!force && sig == lastShaderSig) return
        lastShaderSig = sig

        // Exact 5-stop gradient from src/styles.css (.digital-clock.is-clock-adaptive)
        val accentLight = NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.46f)
        val stops = intArrayOf(
            Color.WHITE,
            Color.WHITE,
            accentLight,
            accentColor,
            accentColor
        )
        val positions = floatArrayOf(0f, 0.30f, 0.46f, 0.72f, 1.0f)

        fun buildShader(tw: Float, th: Float): LinearGradient {
            val q = when (dir) {
                "to-top" -> Quad(0f, th, 0f, 0f)
                "to-right" -> Quad(0f, 0f, tw, 0f)
                "to-left" -> Quad(tw, 0f, 0f, 0f)
                "diagonal" -> Quad(0f, 0f, tw, th)
                else -> Quad(0f, 0f, 0f, th) // to-bottom
            }
            return LinearGradient(q.a, q.b, q.c, q.d, stops, positions, Shader.TileMode.CLAMP)
        }

        // Preserve shader by setting textColor opaque white first (Android multiplies alpha).
        timeView.setTextColor(Color.WHITE)
        timeView.paint.shader = buildShader(w, h)
        timeView.invalidate()

        val pw = periodView.width.toFloat()
        val ph = periodView.height.toFloat()
        if (pw > 1f && ph > 1f) {
            periodView.setTextColor(Color.WHITE)
            periodView.paint.shader = buildShader(pw, ph)
            periodView.invalidate()
        }
    }

    private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)

    fun forceRefreshNow() {
        lastMinuteKey = -1
        lastGreetingText = ""
        lastPrayerText = ""
        lastDateText = ""
        lastTimeText = ""
        lastPeriodText = ""
        updateClockNow()
    }

    private fun computeSmartGreeting(cal: Calendar, hijri: HijriDateInfo): String {
        val profile = try { SettingsStore.getActiveProfile(context) } catch (_: Throwable) { null }
        val pName = profile?.greetingName?.trim().orEmpty()
        val withName: (String) -> String = { base ->
            if (pName.isNotEmpty() && !base.contains(pName)) "$base يا $pName" else base
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when (hour) {
            in 5..11 -> withName("صباح الخير")
            in 12..16 -> withName("طاب يومك")
            in 17..20 -> withName("طاب مساؤك")
            else -> withName("ليلة سعيدة")
        }
        return when {
            hijri.month == 9 -> "$timeGreeting · رمضان كريم"
            hijri.month == 10 && hijri.day in 1..3 -> "$timeGreeting · عيد فطر مبارك"
            hijri.month == 12 && hijri.day in 10..13 -> "$timeGreeting · عيد أضحى مبارك"
            cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY -> "$timeGreeting · جمعة مباركة"
            else -> timeGreeting
        }
    }

    fun updateClockNow() {
        val sp = SettingsStore.prefs(context)
        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val loc = try { JSONObject(locRaw) } catch (_: Throwable) { JSONObject() }
        val tzId = loc.optString("timeZone", "auto")
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val cal = Calendar.getInstance(tz)
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)

        val minKey = h24 * 60 + min + cal.get(Calendar.DAY_OF_YEAR) * 2000
        val minuteChanged = (minKey != lastMinuteKey)

        if (isAnalogStyle(clockStyle)) {
            analogView.setTime(h24, min, sec)
        } else {
            val formatted = if (use24Hour) {
                String.format(Locale.US, "%02d:%02d", h24, min)
            } else {
                val h12 = if (h24 % 12 == 0) 12 else h24 % 12
                String.format(Locale.US, "%d:%02d", h12, min)
            }
            val localizedTime = NativeResourcePool.localizeDigits(formatted, easternDigits)
            if (localizedTime != lastTimeText) {
                lastTimeText = localizedTime
                timeView.text = localizedTime
            }
            val periodStr = if (h24 >= 12) "م" else "ص"
            if (periodStr != lastPeriodText) {
                lastPeriodText = periodStr
                periodView.text = periodStr
            }
            if (timeView.paint.shader == null && useGradient) {
                applyClockGradientIfNeeded(force = false)
            }
        }

        if (!minuteChanged) return
        val shouldPulse = hasPaintedMinute && pulseEnabled && !isAnalogStyle(clockStyle)
        lastMinuteKey = minKey
        hasPaintedMinute = true
        if (shouldPulse) {
            playMinutePulse()
        }

        val hijriOffset = SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0)
        val hInfo = PrayerTimeCalculator.hijriDateFor(cal.timeInMillis, tzId, hijriOffset)
        if (showSmartGreeting && !isScreensaver) {
            val greeting = computeSmartGreeting(cal, hInfo)
            if (greeting != lastGreetingText) {
                lastGreetingText = greeting
                greetingView.text = greeting
            }
        }
        val dayName = arabicDays.getOrElse(cal.get(Calendar.DAY_OF_WEEK)) { "" }
        val gDay = cal.get(Calendar.DAY_OF_MONTH)
        val gMonth = arabicMonthsGreg.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val gYear = cal.get(Calendar.YEAR)

        val dateText = when (dateFormat) {
            "hijri" -> "${hInfo.weekdayAr} · ${hInfo.day} ${hInfo.monthName} ${hInfo.year} هـ"
            "gregorian" -> "$dayName · $gDay $gMonth $gYear"
            "none" -> ""
            else -> "$dayName · ${hInfo.day} ${hInfo.monthName} ${hInfo.year} هـ · $gDay $gMonth"
        }
        val localizedDate = NativeResourcePool.localizeDigits(dateText, easternDigits)
        if (localizedDate != lastDateText) {
            lastDateText = localizedDate
            dateView.text = localizedDate
        }

        if (showPrayerLine) {
            val lat = loc.optDouble("lat", 31.8667)
            val lon = loc.optDouble("lon", 35.45)
            val method = SettingsStore.getIntSafely(sp, SettingsStore.KEY_PRAYERMETHOD, 4)
            val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
            val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, method, cal.timeInMillis, offsets)
            val nowMin = h24 * 60 + min
            val validYear = cal.get(Calendar.YEAR) >= 2025
            val nextP = if (!validYear) null else prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMin }
                ?: prayers.firstOrNull { it.id == "fajr" }
            if (!validYear) {
                val syncText = NativeResourcePool.localizeDigits("🕌 جاري مزامنة الوقت...", easternDigits)
                if (syncText != lastPrayerText) {
                    lastPrayerText = syncText
                    prayerLineView.setTextColor(NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.34f))
                    prayerLineView.text = syncText
                }
            } else if (nextP != null) {
                val diff = if (nextP.minutes >= nowMin) nextP.minutes - nowMin else (1440 - nowMin) + nextP.minutes
                val dh = diff / 60
                val dm = diff % 60
                val remain = when {
                    dh > 0 && dm > 0 -> "بعد $dh س و $dm د"
                    dh > 0 -> "بعد $dh ساعة"
                    else -> "بعد $dm دقيقة"
                }
                val adhanStr = PrayerTimeCalculator.formatTime(nextP.minutes, use24Hour)
                val iconPart = "🕌 "
                val labelPart = "الصلاة القادمة: "
                val nameTimePart = NativeResourcePool.localizeDigits("${nextP.name} $adhanStr", easternDigits)
                val remainPart = NativeResourcePool.localizeDigits(" · $remain", easternDigits)
                val full = "$iconPart$labelPart$nameTimePart$remainPart"
                if (full != lastPrayerText) {
                    lastPrayerText = full
                    val sb = SpannableStringBuilder(full)
                    val brightAccent = NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.16f)
                    val softLight = NativeResourcePool.mixColor(accentColor, Color.WHITE, 0.56f)
                    val iEnd = iconPart.length
                    val lEnd = iEnd + labelPart.length
                    val nEnd = lEnd + nameTimePart.length
                    sb.setSpan(ForegroundColorSpan(accentColor), 0, iEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(ForegroundColorSpan(softLight), iEnd, lEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(ForegroundColorSpan(brightAccent), lEnd, nEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), lEnd, nEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(ForegroundColorSpan(Color.argb(235, 241, 245, 249)), nEnd, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    prayerLineView.setTextColor(softLight)
                    prayerLineView.text = sb
                }
            }
        }

        val prevRamVis = ramadanBadge.visibility
        val daysRam = PrayerTimeCalculator.daysUntilRamadan(tzId, hijriOffset)
        if (daysRam != null && daysRam in 0..60) {
            if (ramadanBadge.visibility != View.VISIBLE) ramadanBadge.visibility = View.VISIBLE
            val rawRam = if (daysRam == 0) "رمضان مبارك" else "باقي على رمضان $daysRam يوماً"
            val locRam = NativeResourcePool.localizeDigits(rawRam, easternDigits)
            if (locRam != lastRamadanText) {
                lastRamadanText = locRam
                ramadanBadge.text = locRam
            }
        } else {
            if (ramadanBadge.visibility != View.GONE) ramadanBadge.visibility = View.GONE
            lastRamadanText = ""
        }
        if (prevRamVis != ramadanBadge.visibility && maxAvailableHeightPx > 0) {
            fitWithinAvailableHeight()
        }
    }

    /** Exact WebView clock-pulse keyframes (src/styles.css): 1 -> 1.06 (35%) -> 1 (100%) in 900ms ease. */
    private fun playMinutePulse() {
        if (timeView.visibility != View.VISIBLE || digitalRow.visibility != View.VISIBLE) return
        cancelMinutePulse()
        val w = timeView.width
        val h = timeView.height
        if (w > 0 && h > 0) {
            timeView.pivotX = w * 0.5f
            timeView.pivotY = h * 0.5f
        }
        val ease = PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f)
        val upX = ObjectAnimator.ofFloat(timeView, View.SCALE_X, 1f, 1.06f).apply {
            duration = 315L
            interpolator = ease
        }
        val upY = ObjectAnimator.ofFloat(timeView, View.SCALE_Y, 1f, 1.06f).apply {
            duration = 315L
            interpolator = ease
        }
        val downX = ObjectAnimator.ofFloat(timeView, View.SCALE_X, 1.06f, 1f).apply {
            duration = 585L
            interpolator = ease
        }
        val downY = ObjectAnimator.ofFloat(timeView, View.SCALE_Y, 1.06f, 1f).apply {
            duration = 585L
            interpolator = ease
        }
        val upSet = AnimatorSet().apply { playTogether(upX, upY) }
        val downSet = AnimatorSet().apply { playTogether(downX, downY) }
        val seq = AnimatorSet().apply { playSequentially(upSet, downSet) }
        activePulseAnimator = seq
        seq.start()
    }

    private fun cancelMinutePulse() {
        activePulseAnimator?.cancel()
        activePulseAnimator = null
        if (timeView.scaleX != 1f) timeView.scaleX = 1f
        if (timeView.scaleY != 1f) timeView.scaleY = 1f
    }

    fun startTicking() {
        if (running) return
        running = true
        lastMinuteKey = -1
        hasPaintedMinute = false
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    fun stopTicking() {
        running = false
        handler.removeCallbacks(tickRunnable)
        cancelMinutePulse()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startTicking()
    }

    override fun onDetachedFromWindow() {
        stopTicking()
        super.onDetachedFromWindow()
    }

    private fun isAnalogStyle(style: String): Boolean =
        style == "analog-simple" || style == "analog-classic"

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dp(v: Float): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density
}
