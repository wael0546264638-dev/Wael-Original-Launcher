package com.wael.tvlauncher.screensaver

import android.graphics.Color
import android.os.Build
import android.service.dreams.DreamService
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ScreensaverDreamService : DreamService() {
    private var root: FrameLayout? = null
    private var pixelShiftRunnable: Runnable? = null
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        try { setScreenBright(false) } catch (t: Throwable) { }

        val prefs = SettingsStore.prefs(this)
        val r = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        r.isFocusable = true
        r.isFocusableInTouchMode = true
        r.setOnKeyListener { _, _, event ->
            if (event != null && event.action == android.view.KeyEvent.ACTION_DOWN) { finish(); true } else false
        }
        root = r

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(44), dp(16), dp(44), dp(8))
        }
        // weather
        val weather = TextView(this).apply {
            text = readWeather()
            textSize = 20f
            setTextColor(Color.WHITE)
        }
        header.addView(weather)
        // date
        val date = TextView(this).apply {
            text = SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar")).format(Date())
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.END
        }
        val dateLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) }
        date.layoutParams = dateLp
        header.addView(date)

        r.addView(header, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))

        val hint = TextView(this).apply {
            text = "اضغط أي زر للعودة"
            textSize = 12f
            setTextColor(Color.argb(158, 255, 255, 255))
            gravity = Gravity.CENTER
        }
        r.addView(hint, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; bottomMargin = dp(24) })

        setContentView(r)

        // OLED pixel shift
        if (prefs.getBoolean(SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)) {
            startPixelShift()
        }
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        try { root?.requestFocus() } catch (t: Throwable) { }
    }

    // key handling via root view listener (set in onAttachedToWindow)

    override fun onDetachedFromWindow() {
        try { pixelShiftRunnable?.let { handler.removeCallbacks(it) } } catch (t: Throwable) { }
        try { root = null } catch (t: Throwable) { }
        super.onDetachedFromWindow()
    }

    private fun startPixelShift() {
        pixelShiftRunnable = object : Runnable {
            var dx = 0
            override fun run() {
                dx = if (dx == 0) dp(2) else 0
                root?.translationX = dx.toFloat()
                root?.translationY = dx.toFloat()
                handler.postDelayed(this, 60000L)
            }
        }
        handler.postDelayed(pixelShiftRunnable!!, 60000L)
    }

    private fun readWeather(): String {
        return try {
            val prefs = SettingsStore.prefs(this)
            val cached = prefs.getString("live_weather_cache", null)
            if (cached.isNullOrBlank()) "—" else {
                val o = org.json.JSONObject(cached)
                val cur = o.optJSONObject("current")
                val t = cur?.optDouble("temperature_2m")
                if (t != null) "${t.toInt()}°" else "—"
            }
        } catch (t: Throwable) { "—" }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}