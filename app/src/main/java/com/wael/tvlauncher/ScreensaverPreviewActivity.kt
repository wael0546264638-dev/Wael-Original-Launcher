package com.wael.tvlauncher

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.screensaver.AnimatedWeatherIconView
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

class ScreensaverPreviewActivity : Activity() {
    private var root: FrameLayout? = null
    private var contentLayer: LinearLayout? = null
    private var backdropBitmap: Bitmap? = null
    private var clockView: TextView? = null
    private var periodView: TextView? = null
    private var dateHijriView: TextView? = null
    private var dateGregView: TextView? = null
    private var weatherIconView: AnimatedWeatherIconView? = null
    private var weatherView: TextView? = null
    private var weatherCityView: TextView? = null
    private var weatherFloatAnim: android.animation.ObjectAnimator? = null
    private var prayerTitleView: TextView? = null
    private var prayerListView: LinearLayout? = null
    private var dhikrLineView: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private var clockRunnable: Runnable? = null
    private var pixelShiftRunnable: Runnable? = null
    private var weatherFetchAttempted = false
    private var prayerTickerIdx = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.decorView.setBackgroundColor(Color.BLACK)

        val prefs = SettingsStore.prefs(this)
        val r = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.BLACK)
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, _, event ->
                if (event != null && event.action == KeyEvent.ACTION_DOWN) { finish(); true } else false
            }
            setOnTouchListener { _, _ -> finish(); true }
        }
        root = r

        val wallpaperImg = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        loadBackdrop(prefs, wallpaperImg)
        r.addView(wallpaperImg)

        val screenDim = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENDIM, 25).coerceIn(0, 85)
        val scrimAlpha = (140 + (screenDim * 1.1f)).toInt().coerceIn(130, 235)
        val scrim = View(this).apply {
            setBackgroundColor(Color.argb(scrimAlpha, 6, 10, 18))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        r.addView(scrim)

        val layer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(48), dp(28), dp(48), dp(28))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        contentLayer = layer
        r.addView(layer)

        val header = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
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
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.TOP or Gravity.LEFT }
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

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val clockCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(32) }
        }
        val clockScale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_SCREENSAVERCLOCKSCALE, 1.0f).coerceIn(0.75f, 1.4f)
        val clockRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM }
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
            layoutParams = LinearLayout.LayoutParams(dp(420), LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_VERTICAL }
        }
        prayerTitleView = TextView(this).apply {
            text = "مواقيت الصلاة"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(157, 184, 242))
            setPadding(0, 0, 0, dp(10))
        }
        prayerListView = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        cardCol.addView(prayerTitleView)
        cardCol.addView(prayerListView)

        val swapped = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSWAPLAYOUT, false)
        if (swapped) { center.addView(cardCol); center.addView(clockCol) }
        else { center.addView(clockCol); center.addView(cardCol) }
        layer.addView(center)

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(Color.argb(150, 14, 18, 28)) }
        }
        dhikrLineView = TextView(this).apply {
            text = "سبحان الله وبحمده · سبحان الله العظيم"
            textSize = 14f
            setTextColor(Color.rgb(220, 229, 245))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val hintView = TextView(this).apply { text = "اضغط أي زر للعودة"; textSize = 12f; setTextColor(Color.rgb(152, 163, 184)) }
        footer.addView(dhikrLineView)
        footer.addView(hintView)
        layer.addView(footer)

        setContentView(r)

        refreshClockAndInfo(prefs)
        startTimers(prefs)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean { finish(); return true }
    override fun onBackPressed() { finish() }

    override fun onDestroy() {
        clockRunnable?.let { handler.removeCallbacks(it) }
        pixelShiftRunnable?.let { handler.removeCallbacks(it) }
        try { backdropBitmap?.recycle() } catch (_: Throwable) { }
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun loadBackdrop(prefs: SharedPreferences, target: ImageView) {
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
        } catch (_: Throwable) { }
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
        return try { if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) resources.getFont(resId) else Typeface.DEFAULT_BOLD } catch (_: Throwable) { Typeface.DEFAULT_BOLD }
    }

    private fun readCityName(prefs: SharedPreferences): String {
        return try {
            val loc = JSONObject(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "{}"))
            loc.optString("cityName", "أريحا").ifBlank { "أريحا" }
        } catch (_: Throwable) { "أريحا" }
    }

    private fun refreshClockAndInfo(prefsOverride: SharedPreferences? = null) {
        val prefs = prefsOverride ?: SettingsStore.prefs(this)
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
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(4), 0, dp(4)) }
            val nTv = TextView(this).apply {
                text = p.name; textSize = 15f; typeface = if (isNext) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (isNext) Color.rgb(157, 184, 242) else Color.rgb(230, 236, 247))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tTv = TextView(this).apply {
                text = p.adhan; textSize = 15f; typeface = if (isNext) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (isNext) Color.rgb(157, 184, 242) else Color.WHITE)
            }
            row.addView(nTv); row.addView(tTv)
            prayerListView?.addView(row)
        }
    }

    private fun updateWeatherDisplay(prefs: SharedPreferences, isNight: Boolean, lat: Double, lon: Double, tzId: String) {
        val cached = prefs.getString("live_weather_cache", null)
        var tempLabel = "—"; var condLabel = ""; var code = if (isNight) 0 else 1
        var highLabel = ""; var lowLabel = ""
        if (!cached.isNullOrBlank()) {
            try {
                val cur = JSONObject(cached).optJSONObject("current")
                val t = cur?.optDouble("temperature_2m", Double.NaN)
                val wc = cur?.optInt("weather_code", -1) ?: -1
                if (t != null && !t.isNaN()) tempLabel = "${t.toInt()}°"
                if (wc >= 0) { code = wc; condLabel = wmoArabicLabel(wc, isNight) }
                val daily = JSONObject(cached).optJSONObject("daily")
                val maxArr = daily?.optJSONArray("temperature_2m_max")
                val minArr = daily?.optJSONArray("temperature_2m_min")
                val mx = maxArr?.optDouble(0, Double.NaN) ?: Double.NaN
                val mn = minArr?.optDouble(0, Double.NaN) ?: Double.NaN
                if (!mx.isNaN()) highLabel = "${mx.toInt()}°"
                if (!mn.isNaN()) lowLabel = "${mn.toInt()}°"
            } catch (_: Throwable) { }
        } else if (!weatherFetchAttempted) {
            weatherFetchAttempted = true
            Thread {
                try {
                    val tzParam = if (tzId != "auto" && tzId.isNotBlank()) java.net.URLEncoder.encode(tzId, "UTF-8") else "auto"
                    val u = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=$tzParam"
                    val conn = URL(u).openConnection() as HttpURLConnection
                    conn.connectTimeout = 8000; conn.readTimeout = 8000
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    prefs.edit().putString("live_weather_cache", text).putLong("live_weather_ts", System.currentTimeMillis()).commit()
                    handler.post { if (root != null) refreshClockAndInfo() }
                } catch (_: Throwable) { }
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
        1, 2 -> "غائم جزئياً"; 3 -> "غائم"; 45, 48 -> "ضباب"
        51, 53, 55, 56, 57 -> "رذاذ"
        61, 63, 65, 66, 67, 80, 81, 82 -> "ممطر"
        71, 73, 75, 77, 85, 86 -> "مثلج"
        95, 96, 99 -> "عاصفة رعدية"
        else -> "معتدل"
    }

    private fun startTimers(prefs: SharedPreferences) {
        val rotSec = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 14).coerceIn(5, 60)
        clockRunnable = object : Runnable {
            var tickCount = 0
            override fun run() {
                refreshClockAndInfo()
                tickCount++
                if (tickCount % (rotSec / 10).coerceAtLeast(1) == 0) prayerTickerIdx++
                handler.postDelayed(this, 10_000L)
            }
        }
        handler.postDelayed(clockRunnable!!, 10_000L)
        if (SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)) {
            pixelShiftRunnable = object : Runnable {
                var step = 0
                override fun run() {
                    step = (step + 1) % 4
                    val dx = when (step) { 1 -> dp(3).toFloat(); 2 -> dp(3).toFloat(); 3 -> 0f; else -> -dp(2).toFloat() }
                    val dy = if (step % 2 == 0) dp(2).toFloat() else -dp(2).toFloat()
                    contentLayer?.animate()?.translationX(dx)?.translationY(dy)?.setDuration(600L)?.start()
                    handler.postDelayed(this, 60_000L)
                }
            }
            handler.postDelayed(pixelShiftRunnable!!, 60_000L)
        }
    }
}
PY