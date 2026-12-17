package com.wael.tvlauncher.screensaver

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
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
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class ScreensaverDreamService : DreamService() {
    private var root: FrameLayout? = null
    private var contentLayer: LinearLayout? = null
    private var backdropBitmap: Bitmap? = null
    private var weatherIconBitmap: Bitmap? = null
    private var clockView: TextView? = null
    private var periodView: TextView? = null
    private var dateHijriView: TextView? = null
    private var dateGregView: TextView? = null
    private var weatherIconView: AnimatedWeatherIconView? = null
    private var weatherView: TextView? = null
    private var weatherCityView: TextView? = null
    private var weatherFloatAnim: ObjectAnimator? = null
    private var prayerTitleView: TextView? = null
    private var prayerListView: LinearLayout? = null
    private var dhikrLineView: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private var clockRunnable: Runnable? = null
    private var pixelShiftRunnable: Runnable? = null
    private var dimRunnable: Runnable? = null
    private var prayerTickerIdx = 0
    private var weatherFetchAttempted = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true

        val prefs = SettingsStore.prefs(this)
        val screenDim = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENDIM, 25).coerceIn(0, 85)
        try { setScreenBright(screenDim < 40) } catch (_: Throwable) { }

        val r = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.BLACK)
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, _, event ->
                if (event != null && event.action == KeyEvent.ACTION_DOWN) {
                    finish()
                    true
                } else false
            }
            setOnTouchListener { _, _ ->
                finish()
                true
            }
        }
        root = r

        // 1. Wallpaper backdrop layer.
        val wallpaperImg = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        loadBackdrop(prefs, wallpaperImg)
        r.addView(wallpaperImg)

        // 2. Protective dim scrim.
        val scrimAlpha = (140 + (screenDim * 1.1f)).toInt().coerceIn(130, 235)
        val scrim = View(this).apply {
            setBackgroundColor(Color.argb(scrimAlpha, 6, 10, 18))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        r.addView(scrim)

        // 3. Ambient content container (OLED-shiftable).
        val layer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(48), dp(28), dp(48), dp(28))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        contentLayer = layer
        r.addView(layer)

        // Top ambient strip: glass weather capsule at visual top-left (animated icon + temp + city).
        val header = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val weatherRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(14), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(120, 14, 20, 34))
                setStroke(dp(1), Color.argb(72, 255, 255, 255))
            }
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.TOP or Gravity.LEFT }
        }
        val motionOn = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_ICONMOTIONSS, true)
        val animatedIcon = AnimatedWeatherIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(8) }
            if (motionOn) startAnim()
        }
        weatherIconView = animatedIcon

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        row1.addView(animatedIcon)
        weatherView = TextView(this).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(245, 248, 255))
            setPadding(dp(2), 0, dp(6), 0)
        }
        row1.addView(weatherView)
        weatherRow.addView(row1)

        weatherCityView = TextView(this).apply {
            text = readCityName(prefs)
            textSize = 13f
            setTextColor(Color.rgb(200, 212, 232))
            setPadding(0, dp(2), 0, 0)
        }
        weatherRow.addView(weatherCityView)

        val divider = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)).apply { topMargin = dp(6) }
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.LEFT_RIGHT
                colors = intArrayOf(Color.argb(0, 96, 178, 224), Color.argb(200, 96, 178, 224), Color.argb(0, 96, 178, 224))
            }
        }
        weatherRow.addView(divider)
        header.addView(weatherRow)
        layer.addView(header)

        // Center stage: Left column = Ambient Card (Next prayers), Right column = Clock + Hijri/Gregorian.
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val clockCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(32)
            }
        }

        val clockScale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.0f).coerceIn(0.75f, 1.4f)
        val clockRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
        }
        val clockTf = loadClockTypeface(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_FONTCLOCK, "cairo"))
        clockView = TextView(this).apply {
            typeface = clockTf
            textSize = 72f * clockScale
            setTextColor(Color.WHITE)
            setShadowLayer(12f, 0f, 3f, Color.argb(190, 0, 0, 0))
        }
        periodView = TextView(this).apply {
            textSize = 24f * clockScale
            setTextColor(Color.rgb(157, 184, 242))
            setPadding(dp(8), 0, dp(8), dp(10))
        }
        clockRow.addView(clockView)
        clockRow.addView(periodView)
        clockCol.addView(clockRow)

        dateHijriView = TextView(this).apply {
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(228, 236, 247))
            setPadding(0, dp(8), 0, dp(2))
        }
        dateGregView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.rgb(152, 163, 184))
        }
        clockCol.addView(dateHijriView)
        clockCol.addView(dateGregView)

        val cardAlpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.72f).coerceIn(0f, 1f)
        val cardCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb((cardAlpha * 215).toInt(), 20, 26, 40))
                setStroke(dp(1), Color.argb(70, 157, 184, 242))
            }
            layoutParams = LinearLayout.LayoutParams(dp(420), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
        }
        prayerTitleView = TextView(this).apply {
            text = "مواقيت الصلاة"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(157, 184, 242))
            setPadding(0, 0, 0, dp(10))
        }
        prayerListView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        cardCol.addView(prayerTitleView)
        cardCol.addView(prayerListView)

        val swapped = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
        if (swapped) {
            center.addView(cardCol)
            center.addView(clockCol)
        } else {
            center.addView(clockCol)
            center.addView(cardCol)
        }
        layer.addView(center)

        // Footer bar: dhikr/prayer notice + dismiss hint.
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.argb(150, 14, 18, 28))
            }
        }
        dhikrLineView = TextView(this).apply {
            text = "سبحان الله وبحمده · سبحان الله العظيم"
            textSize = 14f
            setTextColor(Color.rgb(220, 229, 245))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val hintView = TextView(this).apply {
            text = "اضغط أي زر للعودة"
            textSize = 12f
            setTextColor(Color.rgb(152, 163, 184))
        }
        footer.addView(dhikrLineView)
        footer.addView(hintView)
        layer.addView(footer)

        setContentView(r)

        refreshClockAndInfo()
        startTimers(prefs)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        try { root?.requestFocus() } catch (_: Throwable) { }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDetachedFromWindow() {
        weatherFloatAnim?.cancel()
        weatherFloatAnim = null
        try { weatherIconView?.stopAnim() } catch (_: Throwable) { }
        clockRunnable?.let { handler.removeCallbacks(it) }
        pixelShiftRunnable?.let { handler.removeCallbacks(it) }
        dimRunnable?.let { handler.removeCallbacks(it) }
        try { backdropBitmap?.recycle() } catch (_: Throwable) { }
        backdropBitmap = null
        try { weatherIconBitmap?.recycle() } catch (_: Throwable) { }
        weatherIconBitmap = null
        root = null
        super.onDetachedFromWindow()
    }

    private fun startTimers(prefs: android.content.SharedPreferences) {
        val rotSec = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 14).coerceIn(5, 60)
        clockRunnable = object : Runnable {
            var tickCount = 0
            override fun run() {
                refreshClockAndInfo()
                tickCount++
                if (tickCount % (rotSec / 10).coerceAtLeast(1) == 0) {
                    prayerTickerIdx++
                }
                handler.postDelayed(this, 10_000L)
            }
        }
        handler.postDelayed(clockRunnable!!, 10_000L)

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
                try { setScreenBright(false) } catch (_: Throwable) { }
                contentLayer?.animate()?.alpha(0.55f)?.setDuration(800L)?.start()
            }
            handler.postDelayed(dimRunnable!!, sleepMin * 60_000L)
        }
    }

    private fun refreshClockAndInfo() {
        val prefs = SettingsStore.prefs(this)
        val locStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "")
        val loc = try { if (locStr.isNotBlank()) JSONObject(locStr) else null } catch (_: Throwable) { null }
        val tzId = loc?.optString("timeZone", "auto") ?: "auto"
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val cal = Calendar.getInstance(tz)
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val isNight = h24 < 6 || h24 >= 18
        val use24 = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_USE24HOURCLOCK, false)

        if (use24) {
            clockView?.text = String.format(Locale.US, "%02d:%02d", h24, min)
            periodView?.visibility = View.GONE
        } else {
            val h12 = if (h24 % 12 == 0) 12 else (h24 % 12)
            clockView?.text = String.format(Locale.US, "%d:%02d", h12, min)
            periodView?.text = if (h24 >= 12) "م" else "ص"
            periodView?.visibility = View.VISIBLE
        }

        dateHijriView?.text = PrayerTimeCalculator.hijriArabicToday(tzId)
        dateGregView?.text = SimpleDateFormat("d MMMM yyyy", Locale("ar")).apply { timeZone = tz }.format(Date())

        val lat = loc?.optDouble("lat", 31.8667) ?: 31.8667
        val lon = loc?.optDouble("lon", 35.45) ?: 35.45
        updateWeatherDisplay(prefs, isNight, lat, lon, tzId)

        val method = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYERMETHOD, "auto").toIntOrNull() ?: 4
        val offsets = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, method, System.currentTimeMillis(), offsets)
        val nowMins = h24 * 60 + min
        val nextId = prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMins }?.id ?: "fajr"

        prayerListView?.removeAllViews()
        for (p in prayers) {
            val isNext = p.id == nextId
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(4), 0, dp(4))
            }
            val nTv = TextView(this).apply {
                text = p.name
                textSize = 15f
                typeface = if (isNext) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (isNext) Color.rgb(157, 184, 242) else Color.rgb(230, 236, 247))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tTv = TextView(this).apply {
                text = p.adhan
                textSize = 15f
                typeface = if (isNext) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (isNext) Color.rgb(157, 184, 242) else Color.WHITE)
            }
            row.addView(nTv)
            row.addView(tTv)
            prayerListView?.addView(row)
        }
    }

    private fun updateWeatherDisplay(
        prefs: android.content.SharedPreferences,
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
                val cur = JSONObject(cached).optJSONObject("current")
                val t = cur?.optDouble("temperature_2m", Double.NaN)
                val wc = cur?.optInt("weather_code", -1) ?: -1
                if (t != null && !t.isNaN()) {
                    tempLabel = "${t.toInt()}°"
                }
                if (wc >= 0) {
                    code = wc
                    condLabel = wmoArabicLabel(wc, isNight)
                }
                val daily = JSONObject(cached).optJSONObject("daily")
                val maxArr = daily?.optJSONArray("temperature_2m_max")
                val minArr = daily?.optJSONArray("temperature_2m_min")
                val mx = maxArr?.optDouble(0, Double.NaN) ?: Double.NaN
                val mn = minArr?.optDouble(0, Double.NaN) ?: Double.NaN
                if (!mx.isNaN()) highLabel = "${mx.toInt()}°"
                if (!mn.isNaN()) lowLabel = "${mn.toInt()}°"
            } catch (_: Throwable) {
            }
        } else if (!weatherFetchAttempted) {
            weatherFetchAttempted = true
            Thread {
                try {
                    val tzParam = if (tzId != "auto" && tzId.isNotBlank()) java.net.URLEncoder.encode(tzId, "UTF-8") else "auto"
                    val u = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=$tzParam"
                    val conn = URL(u).openConnection() as HttpURLConnection
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    prefs.edit().putString("live_weather_cache", text).putLong("live_weather_ts", System.currentTimeMillis()).commit()
                    handler.post { if (root != null) refreshClockAndInfo() }
                } catch (_: Throwable) {
                }
            }.start()
        }

        weatherView?.text = if (condLabel.isNotEmpty()) "$tempLabel  $condLabel" else tempLabel
        try {
            val city = readCityName(prefs)
            val range = if (highLabel.isNotBlank() && lowLabel.isNotBlank()) " · $highLabel / $lowLabel" else ""
            weatherCityView?.text = "$city$range"
        } catch (_: Throwable) { }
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

    private fun drawWeatherIconBitmap(code: Int, isNight: Boolean, sizePx: Int): Bitmap {
        val sz = sizePx.coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = sz / 48f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        fun drawSun(cx: Float, cy: Float, r: Float) {
            p.color = Color.rgb(251, 191, 36)
            p.style = Paint.Style.FILL
            c.drawCircle(cx, cy, r, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2.6f * s
            p.strokeCap = Paint.Cap.ROUND
            for (i in 0 until 8) {
                val a = Math.toRadians((i * 45).toDouble())
                c.drawLine(
                    (cx + cos(a) * (r + 3.5f * s)).toFloat(),
                    (cy + sin(a) * (r + 3.5f * s)).toFloat(),
                    (cx + cos(a) * (r + 7.5f * s)).toFloat(),
                    (cy + sin(a) * (r + 7.5f * s)).toFloat(),
                    p
                )
            }
        }

        fun drawMoon(cx: Float, cy: Float, r: Float) {
            p.color = Color.rgb(226, 232, 240)
            p.style = Paint.Style.FILL
            val path = Path().apply {
                addCircle(cx, cy, r, Path.Direction.CW)
            }
            val cut = Path().apply {
                addCircle(cx + r * 0.45f, cy - r * 0.25f, r * 0.85f, Path.Direction.CW)
            }
            path.op(cut, Path.Op.DIFFERENCE)
            c.drawPath(path, p)
        }

        fun drawCloud(cx: Float, cy: Float, color: Int) {
            p.color = color
            p.style = Paint.Style.FILL
            c.drawRoundRect(RectF(cx - 13 * s, cy - 2 * s, cx + 14 * s, cy + 9 * s), 6 * s, 6 * s, p)
            c.drawCircle(cx - 5 * s, cy - 3 * s, 7.5f * s, p)
            c.drawCircle(cx + 4 * s, cy - 6 * s, 8.5f * s, p)
        }

        when (code) {
            0 -> {
                if (isNight) drawMoon(24f * s, 24f * s, 11f * s)
                else drawSun(24f * s, 24f * s, 8.5f * s)
            }
            1, 2 -> {
                if (isNight) drawMoon(30f * s, 17f * s, 8f * s)
                else drawSun(30f * s, 16f * s, 6.2f * s)
                drawCloud(22f * s, 27f * s, Color.rgb(235, 241, 250))
            }
            45, 48 -> {
                drawCloud(24f * s, 20f * s, Color.rgb(203, 213, 225))
                p.color = Color.argb(200, 148, 163, 184)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.6f * s
                p.strokeCap = Paint.Cap.ROUND
                c.drawLine(10f * s, 34f * s, 38f * s, 34f * s, p)
                c.drawLine(14f * s, 40f * s, 34f * s, 40f * s, p)
            }
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> {
                drawCloud(24f * s, 19f * s, Color.rgb(203, 213, 225))
                p.color = Color.rgb(96, 165, 250)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.8f * s
                p.strokeCap = Paint.Cap.ROUND
                c.drawLine(16f * s, 32f * s, 13f * s, 40f * s, p)
                c.drawLine(24f * s, 32f * s, 21f * s, 40f * s, p)
                c.drawLine(32f * s, 32f * s, 29f * s, 40f * s, p)
            }
            71, 73, 75, 77, 85, 86 -> {
                drawCloud(24f * s, 19f * s, Color.rgb(226, 232, 240))
                p.color = Color.WHITE
                p.style = Paint.Style.FILL
                c.drawCircle(16f * s, 35f * s, 2.3f * s, p)
                c.drawCircle(24f * s, 37f * s, 2.3f * s, p)
                c.drawCircle(32f * s, 35f * s, 2.3f * s, p)
            }
            95, 96, 99 -> {
                drawCloud(24f * s, 18f * s, Color.rgb(148, 163, 184))
                p.color = Color.rgb(250, 204, 21)
                p.style = Paint.Style.FILL
                val bolt = Path().apply {
                    moveTo(26f * s, 26f * s)
                    lineTo(19f * s, 35f * s)
                    lineTo(25f * s, 35f * s)
                    lineTo(21f * s, 44f * s)
                    lineTo(31f * s, 32f * s)
                    lineTo(25f * s, 32f * s)
                    close()
                }
                c.drawPath(bolt, p)
            }
            else -> {
                drawCloud(24f * s, 24f * s, Color.rgb(226, 232, 240))
            }
        }
        return bmp
    }

    private fun loadBackdrop(prefs: android.content.SharedPreferences, target: ImageView) {
        val wallpapers = listOf(
            "images/wallpapers/wallpaper_alpine_dusk_1796509236632.jpg",
            "images/wallpapers/wallpaper_desert_sunrise_1796509235907.jpg",
            "images/wallpapers/wallpaper_emerald_valley_1796509235868.jpg",
            "images/wallpapers/wallpaper_twilight_coast_1796509236364.jpg"
        )
        val idx = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_WALLPAPERIDX, 0).coerceIn(0, wallpapers.lastIndex)
        try {
            assets.open(wallpapers[idx]).use { ins ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                backdropBitmap = BitmapFactory.decodeStream(ins, null, opts)
                backdropBitmap?.let { target.setImageBitmap(it) }
            }
        } catch (_: Throwable) {
        }
    }

    private fun loadClockTypeface(fontKey: String): Typeface {
        val resId = when (fontKey.lowercase(Locale.US)) {
            "tajawal" -> SharedR.font.tajawal_700
            "amiri" -> SharedR.font.amiri_700
            "almarai" -> SharedR.font.almarai_700
            "rubik" -> SharedR.font.rubik_700
            "readex", "readex_pro" -> SharedR.font.readex_pro_700
            "ibm", "ibm_plex_sans_arabic" -> SharedR.font.ibm_plex_sans_arabic_700
            "kufi", "noto_kufi_arabic" -> SharedR.font.noto_kufi_arabic_700
            "scheherazade", "scheherazade_new" -> SharedR.font.scheherazade_new_700
            else -> SharedR.font.cairo_700
        }
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                resources.getFont(resId)
            } else Typeface.DEFAULT_BOLD
        } catch (_: Throwable) {
            Typeface.DEFAULT_BOLD
        }
    }

    private fun readCityName(prefs: android.content.SharedPreferences): String {
        return try {
            val loc = JSONObject(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "{}"))
            loc.optString("cityName", "أريحا").ifBlank { "أريحا" }
        } catch (_: Throwable) {
            "أريحا"
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

/** Animated, colored weather symbol for the screensaver capsule (matches icons.js states). */
class AnimatedWeatherIconView(context: android.content.Context) : View(context) {
    private var weatherCode: Int = 1
    private var isNight: Boolean = false
    private var phase: Float = 0f
    private var animator: ValueAnimator? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val cutPath = Path()
    private val rect = RectF()

    fun setWeather(code: Int, night: Boolean) {
        if (weatherCode == code && isNight == night) return
        weatherCode = code
        isNight = night
        invalidate()
    }

    fun startAnim() {
        if (animator != null) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 4200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = (it.animatedValue as Float)
                invalidate()
            }
            start()
        }
    }

    fun stopAnim() {
        try { animator?.cancel() } catch (_: Throwable) { }
        animator = null
    }

    override fun onDetachedFromWindow() {
        stopAnim()
        super.onDetachedFromWindow()
    }

    private fun drawSun(c: Canvas, cx: Float, cy: Float, r: Float, s: Float, rot: Float) {
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(251, 191, 36)
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.4f * s
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.rgb(253, 224, 71)
        val base = rot * 360f
        for (i in 0 until 8) {
            val a = Math.toRadians((i * 45 + base).toDouble())
            c.drawLine(
                (cx + cos(a) * (r + 3.2f * s)).toFloat(),
                (cy + sin(a) * (r + 3.2f * s)).toFloat(),
                (cx + cos(a) * (r + 7.0f * s)).toFloat(),
                (cy + sin(a) * (r + 7.0f * s)).toFloat(),
                paint
            )
        }
    }

    private fun drawMoon(c: Canvas, cx: Float, cy: Float, r: Float, pulse: Float) {
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(196, 181, 253)
        path.reset()
        path.addCircle(cx, cy, r, Path.Direction.CW)
        cutPath.reset()
        cutPath.addCircle(cx + r * 0.45f, cy - r * 0.25f, r * 0.85f, Path.Direction.CW)
        path.op(cutPath, Path.Op.DIFFERENCE)
        paint.alpha = (205 + (pulse * 50).toInt()).coerceAtMost(255)
        c.drawPath(path, paint)
        paint.alpha = 255
    }

    private fun drawCloud(c: Canvas, cx: Float, cy: Float, s: Float, color: Int, bloom: Float) {
        paint.style = Paint.Style.FILL
        paint.color = color
        rect.set(cx - 13 * s, cy - 2 * s, cx + 14 * s, cy + 9 * s)
        c.drawRoundRect(rect, 6 * s, 6 * s, paint)
        c.drawCircle(cx - 5 * s + bloom, cy - 3 * s, 7.5f * s, paint)
        c.drawCircle(cx + 4 * s + bloom, cy - 6 * s, 8.5f * s, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sz = minOf(width, height).toFloat()
        if (sz <= 0f) return
        val s = sz / 48f
        val cx = width / 2f
        val cy = height / 2f
        val t = phase * 2f * Math.PI.toFloat()
        val drift = kotlin.math.sin(t) * 1.3f * s
        val bob = kotlin.math.sin(t * 2f) * 0.9f * s
        val pulse = (kotlin.math.sin(t * 1.5f) + 1f) / 2f

        when (weatherCode) {
            0 -> {
                if (isNight) drawMoon(canvas, cx, cy + bob, 11f * s, pulse)
                else drawSun(canvas, cx, cy, 8.5f * s, s, phase)
            }
            1, 2 -> {
                if (isNight) drawMoon(canvas, cx + 6f * s, cy - 7f * s + bob, 8f * s, pulse)
                else drawSun(canvas, cx + 7f * s, cy - 8f * s, 6.2f * s, s, phase)
                drawCloud(canvas, cx - 2f * s + drift, cy + 4f * s, s, Color.rgb(235, 241, 250), drift * 0.4f)
            }
            45, 48 -> {
                drawCloud(canvas, cx + drift * 0.6f, cy - 4f * s, s, Color.rgb(203, 213, 225), drift * 0.4f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.4f * s
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.rgb(148, 163, 184)
                canvas.drawLine(cx - 14 * s, cy + 10 * s, cx + 14 * s, cy + 10 * s, paint)
                canvas.drawLine(cx - 10 * s, cy + 16 * s, cx + 10 * s, cy + 16 * s, paint)
            }
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> {
                drawCloud(canvas, cx + drift * 0.6f, cy - 5f * s, s, Color.rgb(203, 213, 225), drift * 0.4f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.6f * s
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.rgb(96, 165, 250)
                for (i in 0 until 3) {
                    val fall = ((phase * 2f + i * 0.33f) % 1f)
                    val x = cx + (-8f + i * 8f) * s
                    val y = cy + (3f + fall * 13f) * s
                    canvas.drawLine(x, y, x - 3f * s, y + 7f * s, paint)
                }
            }
            71, 73, 75, 77, 85, 86 -> {
                drawCloud(canvas, cx + drift * 0.6f, cy - 5f * s, s, Color.rgb(226, 232, 240), drift * 0.4f)
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                for (i in 0 until 3) {
                    val fall = ((phase * 1.4f + i * 0.33f) % 1f)
                    canvas.drawCircle(cx + (-8f + i * 8f) * s, cy + (5f + fall * 10f) * s, 2.2f * s, paint)
                }
            }
            95, 96, 99 -> {
                drawCloud(canvas, cx + drift * 0.4f, cy - 6f * s, s, Color.rgb(148, 163, 184), drift * 0.4f)
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(250, 204, 21)
                paint.alpha = (170 + (pulse * 85).toInt()).coerceAtMost(255)
                path.reset()
                path.moveTo(cx + 2f * s, cy + 2f * s)
                path.lineTo(cx - 5f * s, cy + 11f * s)
                path.lineTo(cx + 1f * s, cy + 11f * s)
                path.lineTo(cx - 3f * s, cy + 20f * s)
                path.lineTo(cx + 7f * s, cy + 8f * s)
                path.lineTo(cx + 1f * s, cy + 8f * s)
                path.close()
                canvas.drawPath(path, paint)
                paint.alpha = 255
            }
            else -> drawCloud(canvas, cx + drift, cy, s, Color.rgb(226, 232, 240), drift * 0.4f)
        }
    }
}
