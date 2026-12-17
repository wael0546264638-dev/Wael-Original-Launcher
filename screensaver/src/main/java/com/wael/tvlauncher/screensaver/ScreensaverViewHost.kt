package com.wael.tvlauncher.screensaver

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.R as SharedR
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Shared native ambient Screensaver host used by both ScreensaverDreamService
 * and ScreensaverPreviewActivity (100% parity with SaudiTV ambient layout).
 */
class ScreensaverViewHost(
    private val context: Context,
    private val onRequestExit: () -> Unit,
    private val onSetScreenBright: ((Boolean) -> Unit)? = null
) {
    private var root: FrameLayout? = null
    private var contentLayer: LinearLayout? = null
    private var backdropBitmap: Bitmap? = null

    private var weatherIconView: AnimatedWeatherIconView? = null
    private var weatherView: TextView? = null
    private var weatherCityView: TextView? = null
    private var weatherDivider: View? = null

    private var analogClockView: AnalogClockView? = null
    private var digitalClockRow: LinearLayout? = null
    private var clockView: TextView? = null
    private var periodView: TextView? = null
    private var dateHijriView: TextView? = null
    private var dateGregView: TextView? = null
    private var worshipLineView: TextView? = null
    private var adhkarPill: LinearLayout? = null
    private var adhkarLabelView: TextView? = null
    private var adhkarMetaView: TextView? = null

    private var cardCol: LinearLayout? = null
    private var cardTitleView: TextView? = null
    private var cardDotsRow: LinearLayout? = null
    private var cardBodyView: LinearLayout? = null
    private var cardProgressTrack: View? = null
    private var cardProgressFill: View? = null

    private var compactBarRow: LinearLayout? = null
    private var slot1Title: TextView? = null
    private var slot1Sub: TextView? = null
    private var slot2Title: TextView? = null
    private var slot2Sub: TextView? = null
    private var slot3Title: TextView? = null
    private var slot3Sub: TextView? = null

    private var footerBar: LinearLayout? = null
    private var tickerTextView: TextView? = null
    private var hintView: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private var tickRunnable: Runnable? = null
    private var pixelShiftRunnable: Runnable? = null
    private var dimRunnable: Runnable? = null

    private var currentTabIdx = 0
    private var secondsIntoSlide = 0
    private var weatherFetchAttempted = false
    private var accentColor: Int = Color.rgb(56, 189, 248)

    private var cachedNewsItems: List<Pair<String, String>>? = null
    private var cachedSportsJson: JSONObject? = null
    private var cachedSacredPairs: List<Pair<String, String>>? = null

    fun createView(): FrameLayout {
        val prefs = SettingsStore.prefs(context)
        val screenDim = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENDIM, 25).coerceIn(0, 85)
        try { onSetScreenBright?.invoke(screenDim < 40) } catch (_: Throwable) { }

        val r = FrameLayout(context).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.rgb(11, 15, 23))
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            setOnKeyListener { _, _, event ->
                if (event != null && event.action == KeyEvent.ACTION_DOWN) {
                    onRequestExit()
                    true
                } else false
            }
            setOnTouchListener { _, _ ->
                onRequestExit()
                true
            }
        }
        root = r

        // 1. Wallpaper backdrop + adaptive accent extraction
        val wallpaperImg = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        loadBackdropAndAccent(prefs, wallpaperImg)
        r.addView(wallpaperImg)

        // 2. Protective dim scrim
        val scrimAlpha = (135 + (screenDim * 1.15f)).toInt().coerceIn(120, 238)
        val scrim = View(context).apply {
            setBackgroundColor(Color.argb(scrimAlpha, 6, 10, 18))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        r.addView(scrim)

        // 3. Ambient content layer (OLED-shiftable)
        val layer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(44), dp(26), dp(44), dp(20))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        contentLayer = layer
        r.addView(layer)

        // Header: Top-left vertical rounded glass weather capsule matching Home (16dp radius + bottom gradient line)
        val header = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val weatherCapsule = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            minimumWidth = dp(164)
            setPadding(dp(16), dp(9), dp(18), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(128, 12, 17, 29))
            }
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.TOP or Gravity.LEFT }
        }
        val motionOn = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_ICONMOTIONSS, true)
        val animatedIcon = AnimatedWeatherIconView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(8) }
            if (motionOn) startAnim()
        }
        weatherIconView = animatedIcon

        val row1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        row1.addView(animatedIcon)
        weatherView = TextView(context).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(248, 250, 252))
            setPadding(dp(2), 0, dp(6), 0)
        }
        row1.addView(weatherView)
        weatherCapsule.addView(row1)

        weatherCityView = TextView(context).apply {
            text = readCityName(prefs)
            textSize = 12.5f
            setTextColor(Color.rgb(203, 213, 225))
            setPadding(0, dp(2), 0, 0)
        }
        weatherCapsule.addView(weatherCityView)

        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)
        weatherDivider = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)).apply { topMargin = dp(6) }
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(
                    Color.argb(230, ar, ag, ab),
                    Color.argb(120, 255, 255, 255),
                    Color.argb(0, ar, ag, ab)
                )
            }
        }
        weatherCapsule.addView(weatherDivider)
        header.addView(weatherCapsule)
        layer.addView(header)

        // Center stage: Clock & Dates column + Rotating Multi-Tab Card column
        val center = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val clockCol = buildClockColumn(prefs)
        val cardColumn = buildRotatingCardColumn(prefs)

        val swapped = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
        if (swapped) {
            center.addView(cardColumn)
            center.addView(clockCol)
        } else {
            center.addView(clockCol)
            center.addView(cardColumn)
        }
        layer.addView(center)

        // Compact 3-slot ambient InfoBar (optional via screensaverShowInfobar)
        compactBarRow = buildCompactBar(prefs)
        layer.addView(compactBarRow)

        // Footer bar: Ticker / Dhikr strip + exit hint
        footerBar = buildFooter(prefs)
        layer.addView(footerBar)

        refreshAll()
        startTimers(prefs)
        return r
    }

    private fun buildClockColumn(prefs: SharedPreferences): LinearLayout {
        val swapped = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
        val clockScale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.1f).coerceIn(0.7f, 1.45f)
        val clockAlpha = (1f - SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERCLOCKALPHA, 0f).coerceIn(0f, 0.85f))
        val clockTf = loadTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTCLOCK, "cairo"), bold = true)
        val uiTf = loadTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTUI, "tajawal"), bold = false)

        val clockCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL or (if (swapped) Gravity.END else Gravity.START)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (swapped) marginStart = dp(28) else marginEnd = dp(28)
            }
        }

        val dialPx = (dp(190) * clockScale).toInt()
        analogClockView = AnalogClockView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dialPx, dialPx).apply { bottomMargin = dp(8) }
            this.accentColor = this@ScreensaverViewHost.accentColor
            this.clockTypeface = clockTf
            alpha = clockAlpha
            visibility = View.GONE
        }
        clockCol.addView(analogClockView)

        digitalClockRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            alpha = clockAlpha
        }
        clockView = TextView(context).apply {
            typeface = clockTf
            textSize = 68f * clockScale
            setTextColor(Color.WHITE)
            setShadowLayer(12f, 0f, 3f, Color.argb(190, 0, 0, 0))
        }
        periodView = TextView(context).apply {
            typeface = clockTf
            textSize = 22f * clockScale
            setTextColor(accentColor)
            setPadding(dp(8), 0, dp(8), dp(10))
        }
        digitalClockRow?.addView(clockView)
        digitalClockRow?.addView(periodView)
        clockCol.addView(digitalClockRow)

        dateHijriView = TextView(context).apply {
            typeface = uiTf
            textSize = 19f
            setTypeface(uiTf, Typeface.BOLD)
            setTextColor(Color.rgb(232, 239, 249))
            setPadding(0, dp(6), 0, dp(2))
            setShadowLayer(6f, 0f, 2f, Color.argb(150, 0, 0, 0))
        }
        dateGregView = TextView(context).apply {
            typeface = uiTf
            textSize = 14.5f
            setTextColor(Color.rgb(168, 182, 204))
            setShadowLayer(6f, 0f, 2f, Color.argb(150, 0, 0, 0))
        }
        clockCol.addView(dateHijriView)
        clockCol.addView(dateGregView)

        worshipLineView = TextView(context).apply {
            typeface = uiTf
            textSize = 14f
            setTypeface(uiTf, Typeface.BOLD)
            setTextColor(accentColor)
            setPadding(0, dp(8), 0, 0)
            setShadowLayer(6f, 0f, 2f, Color.argb(150, 0, 0, 0))
        }
        clockCol.addView(worshipLineView)

        val ssAdhkarAlpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERADHKARALPHA, 0.78f).coerceIn(0f, 1f)
        adhkarPill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb((ssAdhkarAlpha * 185).toInt(), 16, 22, 36))
                setStroke(dp(1), Color.argb((ssAdhkarAlpha * 110).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            visibility = if (ssAdhkarAlpha <= 0.02f) View.GONE else View.VISIBLE
        }
        adhkarLabelView = TextView(context).apply {
            typeface = uiTf
            textSize = 13f
            setTypeface(uiTf, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        adhkarMetaView = TextView(context).apply {
            typeface = uiTf
            textSize = 12f
            setTextColor(Color.rgb(186, 200, 224))
            setPadding(dp(8), 0, 0, 0)
        }
        adhkarPill?.addView(adhkarLabelView)
        adhkarPill?.addView(adhkarMetaView)
        clockCol.addView(adhkarPill)

        return clockCol
    }

    private fun buildRotatingCardColumn(prefs: SharedPreferences): LinearLayout {
        val cardAlpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.72f).coerceIn(0f, 1f)
        val uiTf = loadTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTUI, "tajawal"), bold = false)

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(16), dp(22), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb((cardAlpha * 212).toInt(), 16, 22, 36))
                setStroke(dp(1), Color.argb((cardAlpha.coerceAtLeast(0.25f) * 115).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            layoutParams = LinearLayout.LayoutParams(dp(440), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
        }
        cardCol = card

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        cardTitleView = TextView(context).apply {
            typeface = uiTf
            setTypeface(uiTf, Typeface.BOLD)
            textSize = 15.5f
            setTextColor(accentColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        cardDotsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(cardTitleView)
        topRow.addView(cardDotsRow)
        card.addView(topRow)

        cardBodyView = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        card.addView(cardBodyView)

        val trackFrame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)).apply {
                topMargin = dp(12)
            }
            background = GradientDrawable().apply {
                cornerRadius = dp(2).toFloat()
                setColor(Color.argb(42, 255, 255, 255))
            }
        }
        cardProgressTrack = trackFrame
        cardProgressFill = View(context).apply {
            layoutParams = FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT)
            background = GradientDrawable().apply {
                cornerRadius = dp(2).toFloat()
                setColor(accentColor)
            }
        }
        trackFrame.addView(cardProgressFill)
        card.addView(trackFrame)

        return card
    }

    private fun buildCompactBar(prefs: SharedPreferences): LinearLayout {
        val showInfoBar = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        val alpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_COMPACTBARALPHA, 0.58f).coerceIn(0f, 1f)
        val uiTf = loadTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTUI, "tajawal"), bold = false)

        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = if (showInfoBar) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }

        fun makeSlot(): Triple<LinearLayout, TextView, TextView> {
            val box = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(Color.argb((alpha * 190).toInt().coerceIn(55, 215), 14, 20, 32))
                    setStroke(dp(1), Color.argb(44, 255, 255, 255))
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(10)
                }
            }
            val t1 = TextView(context).apply {
                typeface = uiTf
                setTypeface(uiTf, Typeface.BOLD)
                textSize = 13f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.WHITE)
            }
            val t2 = TextView(context).apply {
                typeface = uiTf
                textSize = 11.5f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.rgb(168, 184, 210))
                setPadding(0, dp(2), 0, 0)
            }
            box.addView(t1)
            box.addView(t2)
            return Triple(box, t1, t2)
        }

        val s1 = makeSlot()
        val s2 = makeSlot()
        val s3 = makeSlot()
        (s3.first.layoutParams as LinearLayout.LayoutParams).marginEnd = 0
        slot1Title = s1.second; slot1Sub = s1.third
        slot2Title = s2.second; slot2Sub = s2.third
        slot3Title = s3.second; slot3Sub = s3.third
        bar.addView(s1.first)
        bar.addView(s2.first)
        bar.addView(s3.first)
        return bar
    }

    private fun buildFooter(prefs: SharedPreferences): LinearLayout {
        val tickerMode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all")
        val uiTf = loadTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTUI, "tajawal"), bold = false)
        val tickerAlpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_TICKERALPHA, 0.76f).coerceIn(0.2f, 1f)

        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(9), dp(16), dp(9))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.argb((tickerAlpha * 205).toInt(), 12, 17, 29))
                setStroke(dp(1), Color.argb(40, 255, 255, 255))
            }
            visibility = if (tickerMode == "hidden") View.GONE else View.VISIBLE
        }
        tickerTextView = TextView(context).apply {
            typeface = uiTf
            textSize = 13.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1
            isSelected = true
            isSingleLine = true
            setTextColor(Color.rgb(228, 236, 248))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(16)
            }
        }
        hintView = TextView(context).apply {
            typeface = uiTf
            text = "اضغط أي زر للعودة"
            textSize = 12f
            setTextColor(Color.rgb(162, 176, 200))
        }
        footer.addView(tickerTextView)
        footer.addView(hintView)
        return footer
    }

    private fun startTimers(prefs: SharedPreferences) {
        val rotSec = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 14).coerceIn(5, 60)
        tickRunnable = object : Runnable {
            override fun run() {
                refreshTimeOnly()
                secondsIntoSlide++
                if (secondsIntoSlide >= rotSec) {
                    secondsIntoSlide = 0
                    currentTabIdx++
                    refreshCardAndBars()
                } else {
                    updateProgressTrack(rotSec)
                }
                handler.postDelayed(this, 1000L)
            }
        }
        handler.postDelayed(tickRunnable!!, 1000L)

        if (SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)) {
            pixelShiftRunnable = object : Runnable {
                var step = 0
                override fun run() {
                    step = (step + 1) % 4
                    val dx = when (step) {
                        1 -> dp(3).toFloat()
                        2 -> dp(3).toFloat()
                        3 -> 0f
                        else -> -dp(2).toFloat()
                    }
                    val dy = if (step % 2 == 0) dp(2).toFloat() else -dp(2).toFloat()
                    contentLayer?.animate()?.translationX(dx)?.translationY(dy)?.setDuration(600L)?.start()
                    handler.postDelayed(this, 60_000L)
                }
            }
            handler.postDelayed(pixelShiftRunnable!!, 60_000L)
        }

        val sleepMin = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENSAVERSLEEPTIMEOUT, 0)
        if (sleepMin > 0) {
            dimRunnable = Runnable {
                try { onSetScreenBright?.invoke(false) } catch (_: Throwable) { }
                contentLayer?.animate()?.alpha(0.52f)?.setDuration(800L)?.start()
            }
            handler.postDelayed(dimRunnable!!, sleepMin * 60_000L)
        }
    }

    private fun refreshAll() {
        refreshTimeOnly()
        refreshCardAndBars()
        val rotSec = SettingsStore.getIntSafely(SettingsStore.prefs(context), SettingsStore.KEY_SCREENSAVERROTATESECONDS, 14).coerceIn(5, 60)
        updateProgressTrack(rotSec)
    }

    private fun refreshTimeOnly() {
        val prefs = SettingsStore.prefs(context)
        val locStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "")
        val loc = try { if (locStr.isNotBlank()) JSONObject(locStr) else null } catch (_: Throwable) { null }
        val tzId = loc?.optString("timeZone", "auto") ?: "auto"
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val cal = Calendar.getInstance(tz)
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        val isNight = h24 < 6 || h24 >= 18

        val style = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERCLOCKSTYLE, "analog-simple")
        val isAnalog = style == "analog-simple" || style == "analog-classic"
        if (isAnalog) {
            analogClockView?.visibility = View.VISIBLE
            digitalClockRow?.visibility = View.GONE
            analogClockView?.isClassic = (style == "analog-classic")
            analogClockView?.setTime(h24, min, sec)
        } else {
            analogClockView?.visibility = View.GONE
            digitalClockRow?.visibility = View.VISIBLE
            val use24 = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_USE24HOURCLOCK, false)
            val useArabDigits = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_CLOCKNUMERALS, "en") in setOf("ar", "arab") ||
                style == "digital-arabic"
            val clockScale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.1f).coerceIn(0.7f, 1.45f)
            clockView?.textSize = (if (style == "digital-wide") 76f else 68f) * clockScale
            val rawClock = if (use24) {
                periodView?.visibility = View.GONE
                String.format(Locale.US, "%02d:%02d", h24, min)
            } else {
                val h12 = if (h24 % 12 == 0) 12 else (h24 % 12)
                periodView?.text = if (h24 >= 12) "م" else "ص"
                periodView?.visibility = View.VISIBLE
                String.format(Locale.US, "%d:%02d", h12, min)
            }
            clockView?.text = if (useArabDigits) toArabicDigits(rawClock) else rawClock
            if (style == "digital-gradient" || style == "accent") {
                clockView?.setTextColor(accentColor)
            } else {
                clockView?.setTextColor(Color.WHITE)
            }
        }

        val dateFmt = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERDATEFORMAT, "both")
        dateHijriView?.visibility = if (dateFmt == "gregorian") View.GONE else View.VISIBLE
        dateGregView?.visibility = if (dateFmt == "hijri") View.GONE else View.VISIBLE
        dateHijriView?.text = PrayerTimeCalculator.hijriArabicToday(tzId)
        dateGregView?.text = SimpleDateFormat("d MMMM yyyy", Locale("ar")).apply { timeZone = tz }.format(Date())

        val lat = loc?.optDouble("lat", 31.8667) ?: 31.8667
        val lon = loc?.optDouble("lon", 35.45) ?: 35.45
        updateWeatherDisplay(prefs, isNight, lat, lon, tzId)

        // Worship & Ramadan line
        val showPrayerLine = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSHOWPRAYERLINE, true)
        if (showPrayerLine) {
            val method = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYERMETHOD, "auto").toIntOrNull() ?: 4
            val offsets = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYEROFFSETS, "{}")
            val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, method, System.currentTimeMillis(), offsets)
            val nowMins = h24 * 60 + min
            val next = prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMins }
                ?: prayers.firstOrNull { it.id == "fajr" }
            val diff = if (next != null) {
                var d = next.minutes - nowMins
                if (d < 0) d += 1440
                val dh = d / 60
                val dm = d % 60
                if (dh > 0) "الصلاة القادمة: ${next.name} (${next.adhan}) · بعد ${dh}س ${dm}د"
                else "الصلاة القادمة: ${next.name} (${next.adhan}) · بعد ${dm} دقيقة"
            } else ""
            worshipLineView?.text = diff
            worshipLineView?.visibility = if (diff.isNotBlank()) View.VISIBLE else View.GONE
        } else {
            worshipLineView?.visibility = View.GONE
        }

        // Adhkar remaining pill
        val isEvening = h24 >= 15 || h24 < 4
        adhkarLabelView?.text = if (isEvening) "أذكار المساء" else "أذكار الصباح"
        val remTotal = try {
            val obj = JSONObject(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHKARREMAINING, "{}"))
            var total = 0
            val keys = obj.keys()
            while (keys.hasNext()) total += obj.optInt(keys.next(), 0)
            total
        } catch (_: Throwable) { 0 }
        adhkarMetaView?.text = if (remTotal > 0) "· $remTotal ذكراً" else "· أتممت الورد"
    }

    private fun updateProgressTrack(rotSec: Int) {
        val trackW = cardProgressTrack?.width ?: 0
        if (trackW <= 0) return
        val ratio = (secondsIntoSlide.toFloat() / rotSec.toFloat()).coerceIn(0.03f, 1f)
        val lp = cardProgressFill?.layoutParams
        if (lp != null) {
            lp.width = (trackW * ratio).toInt()
            cardProgressFill?.layoutParams = lp
        }
    }

    private fun refreshCardAndBars() {
        val prefs = SettingsStore.prefs(context)
        val enabledTabs = readScreensaverTabs(prefs)
        val safeTabs = if (enabledTabs.isNotEmpty()) enabledTabs else listOf("prayer", "weather", "news", "sacred")
        val idx = ((currentTabIdx % safeTabs.size) + safeTabs.size) % safeTabs.size
        val activeTab = safeTabs[idx]

        val rawFontSz = try { prefs.all[SettingsStore.KEY_SCREENSAVERFONTSIZE] } catch (_: Throwable) { null }
        val ssFontScale = when (rawFontSz) {
            is Number -> rawFontSz.toFloat().coerceIn(0.75f, 1.5f)
            is String -> when (rawFontSz.trim().lowercase(Locale.US)) {
                "sm" -> 0.85f
                "md" -> 1.0f
                "lg" -> 1.15f
                "xl" -> 1.3f
                else -> rawFontSz.trim().toFloatOrNull()?.coerceIn(0.75f, 1.5f) ?: 1.0f
            }
            else -> 1.0f
        }
        val uiTf = loadTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTUI, "tajawal"), bold = false)
        val sacredTf = loadTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTSACRED, "amiri"), bold = false)

        // Update dots
        cardDotsRow?.removeAllViews()
        safeTabs.forEachIndexed { i, _ ->
            val dot = View(context).apply {
                val active = i == idx
                layoutParams = LinearLayout.LayoutParams(dp(if (active) 14 else 6), dp(6)).apply {
                    marginStart = dp(4)
                }
                background = GradientDrawable().apply {
                    cornerRadius = dp(4).toFloat()
                    setColor(if (active) accentColor else Color.argb(80, 255, 255, 255))
                }
            }
            cardDotsRow?.addView(dot)
        }

        val locStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "")
        val loc = try { if (locStr.isNotBlank()) JSONObject(locStr) else null } catch (_: Throwable) { null }
        val tzId = loc?.optString("timeZone", "auto") ?: "auto"
        val lat = loc?.optDouble("lat", 31.8667) ?: 31.8667
        val lon = loc?.optDouble("lon", 35.45) ?: 35.45
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val cal = Calendar.getInstance(tz)
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val method = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYERMETHOD, "auto").toIntOrNull() ?: 4
        val offsets = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, method, System.currentTimeMillis(), offsets)
        val nextPrayer = prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMins } ?: prayers.first()

        cardBodyView?.removeAllViews()
        when (activeTab) {
            "prayer" -> {
                cardTitleView?.text = "🕌  مواقيت الصلاة"
                for (p in prayers) {
                    val isNext = p.id == nextPrayer.id
                    cardBodyView?.addView(buildKeyValueRow(p.name, p.adhan, isNext, ssFontScale, uiTf))
                }
            }
            "weather" -> {
                cardTitleView?.text = "🌤️  توقعات الطقس"
                val cached = prefs.getString("live_weather_cache", null)
                var added = 0
                if (!cached.isNullOrBlank()) {
                    try {
                        val daily = JSONObject(cached).optJSONObject("daily")
                        val dates = daily?.optJSONArray("time")
                        val maxA = daily?.optJSONArray("temperature_2m_max")
                        val minA = daily?.optJSONArray("temperature_2m_min")
                        val codes = daily?.optJSONArray("weather_code")
                        val count = minOf(dates?.length() ?: 0, 4)
                        val dayFmt = SimpleDateFormat("EEEE", Locale("ar")).apply { timeZone = tz }
                        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        for (i in 0 until count) {
                            val dStr = dates?.optString(i) ?: continue
                            val dLabel = if (i == 0) "اليوم" else try { dayFmt.format(inFmt.parse(dStr)!!) } catch (_: Throwable) { dStr }
                            val mx = maxA?.optDouble(i)?.toInt() ?: 0
                            val mn = minA?.optDouble(i)?.toInt() ?: 0
                            val wmo = wmoArabicLabel(codes?.optInt(i, 1) ?: 1, false)
                            cardBodyView?.addView(buildKeyValueRow("$dLabel · $wmo", "$mx° / $mn°", i == 0, ssFontScale, uiTf))
                            added++
                        }
                    } catch (_: Throwable) { }
                }
                if (added == 0) {
                    cardBodyView?.addView(buildBodyText("المدينة: ${readCityName(prefs)}\nيتم تحديث بيانات الطقس المباشرة تلقائياً عند توفر الاتصال.", ssFontScale, uiTf))
                }
            }
            "news" -> {
                cardTitleView?.text = "📰  أبرز الأخبار"
                val items = loadNewsItems().take(4)
                items.forEachIndexed { i, (headline, src) ->
                    cardBodyView?.addView(buildHeadlineItem(headline, src, i == 0, ssFontScale, uiTf))
                }
            }
            "standings" -> {
                cardTitleView?.text = "🏆  ترتيب الدوري"
                val sports = loadSportsJson()
                val leagueId = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LEAGUEID, "laliga")
                val favTeam = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FAVORITETEAM, "")
                val league = sports?.optJSONObject("LEAGUES")?.optJSONObject(leagueId)
                    ?: sports?.optJSONObject("LEAGUES")?.optJSONObject("laliga")
                val leagueName = league?.optString("name", "") ?: ""
                if (leagueName.isNotBlank()) {
                    cardTitleView?.text = "🏆  $leagueName"
                }
                val rows = league?.optJSONArray("standings")
                val n = minOf(rows?.length() ?: 0, 5)
                for (i in 0 until n) {
                    val st = rows?.optJSONObject(i) ?: continue
                    val team = st.optString("team")
                    val pts = st.optInt("points", 0)
                    val rank = st.optInt("rank", i + 1)
                    val isFav = favTeam.isNotBlank() && team.contains(favTeam)
                    cardBodyView?.addView(buildKeyValueRow("$rank. $team", "$pts نقطة", isFav, ssFontScale, uiTf))
                }
            }
            "matches" -> {
                cardTitleView?.text = "⚽  المباريات المرتقبة"
                val matches = loadSportsJson()?.optJSONArray("UPCOMING_MATCHES")
                val n = minOf(matches?.length() ?: 0, 4)
                for (i in 0 until n) {
                    val m = matches?.optJSONObject(i) ?: continue
                    val title = "${m.optString("home")} × ${m.optString("away")}"
                    val meta = "${m.optString("scoreOrTime")} · ${m.optString("channel")}"
                    cardBodyView?.addView(buildHeadlineItem(title, meta, m.optString("status") == "مباشر", ssFontScale, uiTf))
                }
            }
            "sacred" -> {
                cardTitleView?.text = "📖  آية وحديث"
                val pair = loadSacredPairs().let { list ->
                    if (list.isEmpty()) "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾" to "سورة الرعد · آية ٢٨"
                    else list[(currentTabIdx / safeTabs.size.coerceAtLeast(1)) % list.size]
                }
                cardBodyView?.addView(buildBodyText(pair.first, ssFontScale * 1.1f, sacredTf))
                cardBodyView?.addView(buildMutedSub(pair.second, ssFontScale, uiTf))
            }
            else -> {
                cardTitleView?.text = "📝  المهام والمناسبات"
                val notesArr = try { JSONArray(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_NOTESTASKS, "[]")) } catch (_: Throwable) { JSONArray() }
                var shown = 0
                for (i in 0 until notesArr.length()) {
                    if (shown >= 3) break
                    val o = notesArr.optJSONObject(i) ?: continue
                    if (o.optBoolean("done", false)) continue
                    cardBodyView?.addView(buildHeadlineItem("• ${o.optString("text")}", if (o.optString("kind") == "task") "مهمة يومية" else "ملاحظة", false, ssFontScale, uiTf))
                    shown++
                }
                if (shown == 0) {
                    cardBodyView?.addView(buildBodyText("لا توجد مهام معلقة حالياً · يمكنك إضافة الملاحظات والمناسبات من البطاقة التفصيلية.", ssFontScale, uiTf))
                }
            }
        }

        // Update 3-slot bottom compact bar (honors screensaverInfoSource: main vs custom slots)
        val infoSource = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERINFOSOURCE, "main")
        val slotsRaw = SettingsStore.getStringSafely(
            prefs,
            if (infoSource == "custom") SettingsStore.KEY_SCREENSAVERSLOTS else SettingsStore.KEY_COMPACTBARSLOTS,
            ""
        )
        val slotArr = try { if (slotsRaw.isNotBlank()) JSONArray(slotsRaw) else null } catch (_: Throwable) { null }
        val defaultTypes = listOf("prayer", "islamicEvents", "match")
        val firstMatch = loadSportsJson()?.optJSONArray("UPCOMING_MATCHES")?.optJSONObject(0)
        val firstSacred = loadSacredPairs().firstOrNull()
        val notesArr = try { JSONArray(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_NOTESTASKS, "[]")) } catch (_: Throwable) { JSONArray() }
        val birthdaysArr = try { JSONArray(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_BIRTHDAYS, "[]")) } catch (_: Throwable) { JSONArray() }
        val miscJson = try {
            val txt = context.assets.open("data/main/misc.json").bufferedReader().use { it.readText() }
            JSONObject(txt)
        } catch (_: Throwable) { null }
        val locObj = try { JSONObject(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "{}")) } catch (_: Throwable) { JSONObject() }

        fun fillSlot(index: Int, tView: TextView?, sView: TextView?) {
            val slotObj = slotArr?.optJSONObject(index)
            val vis = slotObj?.optBoolean("visible", true) ?: true
            val box = tView?.parent as? View
            box?.visibility = if (vis) View.VISIBLE else View.GONE
            if (!vis) return
            val rawType = slotObj?.optString("type", defaultTypes[index]).orEmpty().ifBlank { defaultTypes[index] }
            val slotType = when (rawType) {
                "occasion", "countdown" -> "islamicEvents"
                "note" -> "notes"
                else -> rawType
            }
            when (slotType) {
                "prayer" -> {
                    tView?.text = "الصلاة القادمة: ${nextPrayer.name}"
                    sView?.text = "موعد الأذان ${nextPrayer.adhan}"
                }
                "islamicEvents" -> {
                    val islamicArr = miscJson?.optJSONArray("ISLAMIC_OCCASIONS")
                    val firstEv = islamicArr?.optJSONObject(0)
                    tView?.text = firstEv?.optString("name", "المناسبات الدينية")?.ifBlank { "المناسبات الدينية" } ?: "المناسبات الدينية"
                    sView?.text = PrayerTimeCalculator.hijriArabicToday(tzId)
                }
                "match" -> {
                    if (firstMatch != null) {
                        tView?.text = "${firstMatch.optString("home")} × ${firstMatch.optString("away")}"
                        val st = firstMatch.optString("scoreOrTime", firstMatch.optString("displayTime", ""))
                        sView?.text = "$st · ${firstMatch.optString("channel")}"
                    } else {
                        tView?.text = "المباريات المرتقبة"
                        sView?.text = "محدّث تلقائياً"
                    }
                }
                "notes" -> {
                    var pendingCount = 0
                    var firstPending = ""
                    for (i in 0 until notesArr.length()) {
                        val o = notesArr.optJSONObject(i) ?: continue
                        if (!o.optBoolean("done", false)) {
                            pendingCount++
                            if (firstPending.isBlank()) firstPending = o.optString("text", "")
                        }
                    }
                    tView?.text = if (pendingCount > 0) "المهام ($pendingCount)" else "المذكرة والمهام"
                    sView?.text = if (firstPending.isNotBlank()) firstPending else "لا توجد مهام معلقة"
                }
                "birthdays" -> {
                    val firstBd = birthdaysArr.optJSONObject(0)
                    if (firstBd != null) {
                        tView?.text = "عيد ميلاد ${firstBd.optString("name", "")}".trim()
                        sView?.text = "${firstBd.optInt("day", 1)}/${firstBd.optInt("month", 1)}"
                    } else {
                        tView?.text = "أعياد الميلاد"
                        sView?.text = "أضف مناسبة من الإعدادات"
                    }
                }
                "nationalEvents" -> {
                    val countryName = locObj.optString("countryName", "").ifBlank { "الوطن" }
                    tView?.text = "مناسبات $countryName"
                    sView?.text = PrayerTimeCalculator.hijriArabicToday(tzId)
                }
                "globalEvents" -> {
                    val globalArr = miscJson?.optJSONArray("GLOBAL_OCCASIONS")
                    val firstGl = globalArr?.optJSONObject(0)
                    tView?.text = firstGl?.optString("name", "المناسبات العالمية")?.ifBlank { "المناسبات العالمية" } ?: "المناسبات العالمية"
                    sView?.text = "${firstGl?.optInt("gDay", 1) ?: 1}/${firstGl?.optInt("gMonth", 1) ?: 1}"
                }
                "weather" -> {
                    tView?.text = "الطقس: ${weatherView?.text ?: "معتدل"}"
                    sView?.text = readCityName(prefs)
                }
                "sacred" -> {
                    tView?.text = firstSacred?.first ?: "ذكر اليوم"
                    sView?.text = firstSacred?.second ?: "سبحان الله وبحمده"
                }
                else -> {
                    val firstNews = loadNewsItems().firstOrNull()
                    if (firstNews != null) {
                        tView?.text = firstNews.first
                        sView?.text = firstNews.second
                    } else {
                        tView?.text = "ذكر اليوم"
                        sView?.text = "سبحان الله وبحمده · سبحان الله العظيم"
                    }
                }
            }
        }
        fillSlot(0, slot1Title, slot1Sub)
        fillSlot(1, slot2Title, slot2Sub)
        fillSlot(2, slot3Title, slot3Sub)

        // Update ticker strip by mode
        val tickerMode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERTICKERMODE, "all")
        val headlines = loadNewsItems().take(5).joinToString("   ◆   ") { it.first }
        val marketsStr = "الذهب 2650$  ◆  اليورو 1.08$  ◆  النفط 72.4$"
        val dhikrStr = "سبحان الله وبحمده · سبحان الله العظيم · لا إله إلا الله وحده لا شريك له"
        tickerTextView?.text = when (tickerMode) {
            "news" -> headlines.ifBlank { dhikrStr }
            "markets" -> marketsStr
            "all" -> listOf(dhikrStr, headlines, marketsStr).filter { it.isNotBlank() }.joinToString("   ◆   ")
            else -> dhikrStr
        }
    }

    private fun buildKeyValueRow(left: String, right: String, highlight: Boolean, scale: Float, tf: Typeface): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(5), dp(8), dp(5))
            if (highlight) {
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(Color.argb(46, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                }
            }
        }
        val t1 = TextView(context).apply {
            typeface = tf
            if (highlight) setTypeface(tf, Typeface.BOLD)
            text = left
            textSize = 14.5f * scale
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(if (highlight) accentColor else Color.rgb(232, 238, 248))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
        }
        val t2 = TextView(context).apply {
            typeface = tf
            setTypeface(tf, Typeface.BOLD)
            text = right
            textSize = 14.5f * scale
            setTextColor(if (highlight) accentColor else Color.WHITE)
        }
        row.addView(t1)
        row.addView(t2)
        return row
    }

    private fun buildHeadlineItem(title: String, meta: String, highlight: Boolean, scale: Float, tf: Typeface): View {
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(6))
        }
        val t1 = TextView(context).apply {
            typeface = tf
            setTypeface(tf, Typeface.BOLD)
            text = title
            textSize = 13.5f * scale
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(if (highlight) accentColor else Color.WHITE)
        }
        val t2 = TextView(context).apply {
            typeface = tf
            text = meta
            textSize = 11.5f * scale
            maxLines = 1
            setTextColor(Color.rgb(164, 178, 202))
            setPadding(0, dp(2), 0, 0)
        }
        col.addView(t1)
        col.addView(t2)
        return col
    }

    private fun buildBodyText(text: String, scale: Float, tf: Typeface): View {
        return TextView(context).apply {
            typeface = tf
            this.text = text
            textSize = 15.5f * scale
            setLineSpacing(dp(4).toFloat(), 1.15f)
            setTextColor(Color.rgb(244, 248, 255))
            setPadding(0, dp(4), 0, dp(8))
        }
    }

    private fun buildMutedSub(text: String, scale: Float, tf: Typeface): View {
        return TextView(context).apply {
            typeface = tf
            this.text = text
            textSize = 12.5f * scale
            setTextColor(accentColor)
        }
    }

    private fun readScreensaverTabs(prefs: SharedPreferences): List<String> {
        val raw = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SCREENSAVERTABS, "")
        if (raw.isBlank()) return listOf("prayer", "weather", "news", "standings", "matches", "sacred", "notes")
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.optString(i)
                if (s.isNotBlank()) list.add(s)
            }
            list
        } catch (_: Throwable) {
            listOf("prayer", "weather", "news", "sacred")
        }
    }

    private fun loadNewsItems(): List<Pair<String, String>> {
        cachedNewsItems?.let { return it }
        val out = mutableListOf<Pair<String, String>>()
        try {
            val txt = context.assets.open("data/main/news.json").bufferedReader().use { it.readText() }
            val cats = JSONObject(txt).optJSONArray("NEWS_CATEGORIES")
            for (c in 0 until (cats?.length() ?: 0)) {
                val items = cats?.optJSONObject(c)?.optJSONArray("items") ?: continue
                for (i in 0 until minOf(items.length(), 2)) {
                    val o = items.optJSONObject(i) ?: continue
                    out.add(o.optString("headline") to "${o.optString("source")} · ${o.optString("time")}")
                }
            }
        } catch (_: Throwable) { }
        cachedNewsItems = out
        return out
    }

    private fun loadSportsJson(): JSONObject? {
        cachedSportsJson?.let { return it }
        return try {
            val txt = context.assets.open("data/main/sports.json").bufferedReader().use { it.readText() }
            JSONObject(txt).also { cachedSportsJson = it }
        } catch (_: Throwable) { null }
    }

    private fun loadSacredPairs(): List<Pair<String, String>> {
        cachedSacredPairs?.let { return it }
        val list = mutableListOf<Pair<String, String>>()
        try {
            val txt = context.assets.open("quran/quran-uthmani.txt").bufferedReader().use { reader ->
                reader.lineSequence().take(60).toList()
            }
            for (line in txt) {
                val parts = line.split("|")
                if (parts.size >= 3 && parts[2].length in 24..140) {
                    list.add("﴿ ${parts[2]} ﴾" to "سورة رقم ${parts[0]} · آية ${parts[1]}")
                }
            }
        } catch (_: Throwable) { }
        if (list.isEmpty()) {
            list.add("﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً ﴾" to "سورة البقرة · آية ٢٠١")
        }
        cachedSacredPairs = list
        return list
    }

    private fun updateWeatherDisplay(
        prefs: SharedPreferences,
        isNight: Boolean,
        lat: Double,
        lon: Double,
        tzId: String
    ) {
        val cached = prefs.getString("live_weather_cache", null)
        var tempLabel = "—"
        var condLabel = ""
        var code = if (isNight) 0 else 1
        var highLabel = ""
        var lowLabel = ""
        if (!cached.isNullOrBlank()) {
            try {
                val rootObj = JSONObject(cached)
                val cur = rootObj.optJSONObject("current")
                val t = cur?.optDouble("temperature_2m", Double.NaN)
                val wc = cur?.optInt("weather_code", -1) ?: -1
                if (t != null && !t.isNaN()) tempLabel = "${t.toInt()}°"
                if (wc >= 0) { code = wc; condLabel = wmoArabicLabel(wc, isNight) }
                val daily = rootObj.optJSONObject("daily")
                val mx = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, Double.NaN) ?: Double.NaN
                val mn = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, Double.NaN) ?: Double.NaN
                if (!mx.isNaN()) highLabel = "${mx.toInt()}°"
                if (!mn.isNaN()) lowLabel = "${mn.toInt()}°"
            } catch (_: Throwable) { }
        } else if (!weatherFetchAttempted) {
            weatherFetchAttempted = true
            Thread {
                try {
                    val tzParam = if (tzId != "auto" && tzId.isNotBlank()) java.net.URLEncoder.encode(tzId, "UTF-8") else "auto"
                    val u = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code&forecast_days=4&timezone=$tzParam"
                    val conn = URL(u).openConnection() as HttpURLConnection
                    conn.connectTimeout = 8000; conn.readTimeout = 8000
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    prefs.edit().putString("live_weather_cache", text).putLong("live_weather_ts", System.currentTimeMillis()).commit()
                    handler.post { if (root != null) refreshAll() }
                } catch (_: Throwable) { }
            }.start()
        }

        weatherView?.text = if (condLabel.isNotEmpty()) "$tempLabel  $condLabel" else tempLabel
        val city = readCityName(prefs)
        val range = if (highLabel.isNotBlank() && lowLabel.isNotBlank()) " · $highLabel / $lowLabel" else ""
        weatherCityView?.text = "$city$range"
        weatherIconView?.setWeather(code, isNight)
    }

    private fun wmoArabicLabel(code: Int, isNight: Boolean): String = when (code) {
        0 -> if (isNight) "سماء صافية" else "مشمس"
        1, 2 -> "غائم جزئياً"
        3 -> "غائم"
        45, 48 -> "ضباب"
        51, 53, 55, 56, 57 -> "رذاذ"
        61, 63, 65, 66, 67, 80, 81, 82 -> "ممطر"
        71, 73, 75, 77, 85, 86 -> "مثلج"
        95, 96, 99 -> "عاصفة رعدية"
        else -> "معتدل"
    }

    private fun loadBackdropAndAccent(prefs: SharedPreferences, target: ImageView) {
        val wallpapers = listOf(
            "images/wallpapers/wallpaper_desert_sunrise_1796509235907.jpg",
            "images/wallpapers/wallpaper_emerald_valley_1796509235868.jpg",
            "images/wallpapers/wallpaper_twilight_coast_1796509236364.jpg",
            "images/wallpapers/wallpaper_alpine_dusk_1796509236632.jpg"
        )
        val rawIdx = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_WALLPAPERIDX, 0)
        val idx = rawIdx.coerceAtLeast(0) % wallpapers.size
        try {
            context.assets.open(wallpapers[idx]).use { ins ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = BitmapFactory.decodeStream(ins, null, opts)
                backdropBitmap = bmp
                bmp?.let { target.setImageBitmap(it) }
            }
        } catch (_: Throwable) { }

        val colorMode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_THEMECOLORMODE, "adaptive")
        if (colorMode == "custom") {
            val hex = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_CUSTOMCOLORHEX, "#38bdf8")
            accentColor = try { Color.parseColor(hex) } catch (_: Throwable) { Color.rgb(56, 189, 248) }
        } else {
            val bmp = backdropBitmap
            if (bmp != null) {
                var rSum = 0L; var gSum = 0L; var bSum = 0L; var cnt = 0
                val stepX = (bmp.width / 12).coerceAtLeast(1)
                val stepY = (bmp.height / 12).coerceAtLeast(1)
                var x = 0
                while (x < bmp.width) {
                    var y = 0
                    while (y < bmp.height) {
                        val px = bmp.getPixel(x, y)
                        val r = Color.red(px); val g = Color.green(px); val b = Color.blue(px)
                        if (r + g + b in 90..660) {
                            rSum += r; gSum += g; bSum += b; cnt++
                        }
                        y += stepY
                    }
                    x += stepX
                }
                if (cnt > 0) {
                    val hsv = FloatArray(3)
                    Color.RGBToHSV((rSum / cnt).toInt(), (gSum / cnt).toInt(), (bSum / cnt).toInt(), hsv)
                    hsv[1] = hsv[1].coerceAtLeast(0.42f)
                    hsv[2] = hsv[2].coerceIn(0.68f, 0.94f)
                    accentColor = Color.HSVToColor(hsv)
                }
            }
        }
    }

    private fun loadTypeface(fontKey: String, bold: Boolean): Typeface {
        val resId = when (fontKey.lowercase(Locale.US)) {
            "tajawal" -> if (bold) SharedR.font.tajawal_700 else SharedR.font.tajawal_400
            "amiri" -> if (bold) SharedR.font.amiri_700 else SharedR.font.amiri_400
            "almarai" -> if (bold) SharedR.font.almarai_700 else SharedR.font.almarai_400
            "rubik" -> if (bold) SharedR.font.rubik_700 else SharedR.font.rubik_400
            "readex", "readex_pro" -> if (bold) SharedR.font.readex_pro_700 else SharedR.font.readex_pro_400
            "ibm", "ibmplex", "ibm_plex_sans_arabic" -> if (bold) SharedR.font.ibm_plex_sans_arabic_700 else SharedR.font.ibm_plex_sans_arabic_400
            "kufi", "notokufi", "noto_kufi_arabic" -> if (bold) SharedR.font.noto_kufi_arabic_700 else SharedR.font.noto_kufi_arabic_400
            "scheherazade", "scheherazade_new" -> if (bold) SharedR.font.scheherazade_new_700 else SharedR.font.scheherazade_new_400
            else -> if (bold) SharedR.font.cairo_700 else SharedR.font.cairo_400
        }
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.resources.getFont(resId)
            } else if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        } catch (_: Throwable) {
            if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    private fun readCityName(prefs: SharedPreferences): String {
        return try {
            val loc = JSONObject(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "{}"))
            loc.optString("cityName", "أريحا").ifBlank { "أريحا" }
        } catch (_: Throwable) { "أريحا" }
    }

    private fun toArabicDigits(s: String): String {
        val arab = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (ch in '0'..'9') sb.append(arab[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun requestFocus() {
        try { root?.requestFocus() } catch (_: Throwable) { }
    }

    fun destroy() {
        try { weatherIconView?.stopAnim() } catch (_: Throwable) { }
        tickRunnable?.let { handler.removeCallbacks(it) }
        pixelShiftRunnable?.let { handler.removeCallbacks(it) }
        dimRunnable?.let { handler.removeCallbacks(it) }
        tickRunnable = null
        pixelShiftRunnable = null
        dimRunnable = null
        try { backdropBitmap?.recycle() } catch (_: Throwable) { }
        backdropBitmap = null
        root = null
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
