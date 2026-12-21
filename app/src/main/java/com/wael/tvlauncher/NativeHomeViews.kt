package com.wael.tvlauncher

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore

/**
 * Native rendering of the home elements that were previously drawn by the WebView:
 * weather capsule, adhkar pill, compact info bar and ticker. Visual styling mirrors
 * the CSS in shared/assets/www/assets/index-*.css as closely as possible.
 *
 * Data is fed from the WebView through a polling JS shim that calls the bridge
 * methods exposed by [NativeHomeBridge].
 */
class NativeHomeViews(private val activity: MainActivity) {

    private val ctx: Context = activity
    private val handler = Handler(Looper.getMainLooper())

    private val sp: SharedPreferences get() = SettingsStore.prefs(ctx)

    // root containers
    val weatherView: LinearLayout
    val adhkarView: LinearLayout
    val compactBar: LinearLayout
    val tickerBar: FrameLayout
    private val tickerTrack: LinearLayout
    private val tickerAnimator: android.animation.ObjectAnimator
    private var tickerSpeedPx: Float = 45f

    private var weatherAnimator: Animator? = null
    private var currentCondText: String = ""

    // weather children
    private val weatherTemp: TextView
    private val weatherCond: TextView
    private val weatherIcon: ImageView
    private val weatherSub: TextView
    private val weatherDivider: View

    // adhkar children
    private val adhkarIcon: ImageView
    private val adhkarTitle: TextView
    private val adhkarMeta: TextView

    // compact
    private val compactItems = mutableListOf<LinearLayout>()

    // ticker items
    private val tickerItems = mutableListOf<TextView>()

    init {
        // ---- Weather capsule ----
        weatherView = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            visibility = View.VISIBLE
            setPadding(dp(18), dp(9), dp(18), dp(8))
        }
        weatherIcon = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(R.drawable.ic_weather_cloudy)
        }
        weatherTemp = TextView(ctx).apply {
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#FFFFFF"))
            setPadding(dp(6), 0, 0, 0)
        }
        weatherCond = TextView(ctx).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#FFFFFFF0"))
            setPadding(dp(6), 0, 0, 0)
        }
        weatherSub = TextView(ctx).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#FFFFFFC7"))
        }
        weatherDivider = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(120), dp(2)).apply { topMargin = dp(4) }
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(0, 0, 0, dp(2))
        }
        val mainCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }
        val mainRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
        }
        mainRow.addView(weatherTemp)
        mainRow.addView(weatherCond)
        mainCol.addView(mainRow)
        topRow.addView(weatherIcon)
        topRow.addView(mainCol)
        weatherView.addView(topRow)
        weatherView.addView(weatherSub)
        weatherView.addView(weatherDivider)

        // ---- Adhkar pill ----
        adhkarView = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            visibility = View.VISIBLE
            setPadding(dp(16), dp(8), dp(12), dp(8))
        }
        adhkarIcon = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(10) }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(R.drawable.ic_weather_night)
            setColorFilter(Color.parseColor("#FFFFFF"))
        }
        val adhkarCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        adhkarTitle = TextView(ctx).apply {
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#F8FAFC"))
        }
        adhkarMeta = TextView(ctx).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#F1F5F9C7"))
        }
        adhkarCol.addView(adhkarTitle)
        adhkarCol.addView(adhkarMeta)
        adhkarView.addView(adhkarIcon)
        adhkarView.addView(adhkarCol)

        // ---- Compact info bar ----
        compactBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
        }
        for (i in 0 until 3) {
            val item = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(8), 0)
            }
            compactItems.add(item)
            compactBar.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }

        // ---- Ticker ----
        tickerBar = FrameLayout(ctx)
        tickerTrack = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        tickerBar.addView(tickerTrack, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        tickerAnimator = android.animation.ObjectAnimator.ofFloat(tickerTrack, "translationX", 0f, 0f).apply {
            interpolator = LinearInterpolator()
            repeatCount = android.animation.ValueAnimator.INFINITE
            duration = 12000L
        }
    }

    fun setWeatherFocused(focused: Boolean) {
        activity.runOnUiThread {
            weatherView.animate().scaleX(if (focused) 1.03f else 1f).scaleY(if (focused) 1.03f else 1f).setDuration(180).start()
        }
    }

    fun setAdhkarFocused(focused: Boolean) {
        activity.runOnUiThread {
            adhkarView.animate().translationY(if (focused) -1f else 0f).setDuration(140).start()
        }
    }

    fun applySettings() {
        activity.runOnUiThread { applySettingsImpl() }
    }

    private fun applySettingsImpl() {
        val s = sp
        // weather
        val wAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_WEATHERBGALPHA, 0.62f)
        val wBorder = SettingsStore.getFloatSafely(s, SettingsStore.KEY_WEATHERBORDERTHICKNESS, 1.5f)
        val showWeather = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWTOPWEATHER, true)
        weatherView.visibility = if (showWeather) View.VISIBLE else View.GONE
        weatherView.background = GradientDrawable().apply {
            cornerRadius = dpF(16f)
            colors = intArrayOf(
                Color.argb(((wAlpha * 0.14f) * 255).toInt().coerceIn(0, 255), 255, 255, 255),
                Color.argb((wAlpha * 255).toInt().coerceIn(0, 255), 16, 22, 36)
            )
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.TL_BR
            setStroke(dp(wBorder.toInt().coerceAtLeast(1)), Color.argb(((wAlpha * 0.72f) * 255).toInt().coerceIn(0, 255), 96, 178, 224))
        }
        weatherDivider.background = GradientDrawable().apply {
            colors = intArrayOf(Color.argb(((wAlpha * 0.72f) * 255).toInt().coerceIn(0, 255), 96, 178, 224), Color.TRANSPARENT)
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.LEFT_RIGHT
        }
        applyWeatherAnimation()

        // adhkar
        val aAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_ADHKARALPHA, 0.78f)
        adhkarView.visibility = View.VISIBLE
        adhkarView.background = GradientDrawable().apply {
            cornerRadius = dpF(14f)
            setColor(Color.argb((aAlpha * 255).toInt().coerceIn(0, 255), 16, 21, 32))
            setStroke(dp(1), Color.argb(((aAlpha * 0.24f) * 255).toInt().coerceIn(0, 255), 255, 255, 255))
        }

        // compact bar
        val cAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_COMPACTBARALPHA, 0.78f)
        val showCompact = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWCOMPACTBAR, true)
        compactBar.visibility = if (showCompact) View.VISIBLE else View.GONE
        compactBar.background = GradientDrawable().apply {
            colors = intArrayOf(
                Color.argb((cAlpha * 255).toInt().coerceIn(0, 255), 14, 18, 28),
                Color.argb(((cAlpha * 0.35f) * 255).toInt().coerceIn(0, 255), 14, 18, 28)
            )
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
        }

        // ticker
        val tAlpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERALPHA, 0.76f)
        val tScale = SettingsStore.getFloatSafely(s, SettingsStore.KEY_TICKERSCALE, 1.0f)
        val showTicker = SettingsStore.getBooleanSafely(s, SettingsStore.KEY_SHOWTICKERBAR, true)
        val tSpeed = SettingsStore.getIntSafely(s, SettingsStore.KEY_TICKERSPEED, 45)
        tickerSpeedPx = tSpeed.toFloat().coerceAtLeast(10f)
        tickerBar.visibility = if (showTicker) View.VISIBLE else View.GONE
        tickerBar.scaleY = tScale
        tickerBar.scaleX = tScale
        tickerBar.background = GradientDrawable().apply {
            setColor(Color.argb((tAlpha * 255).toInt().coerceIn(0, 255), 14, 18, 28))
        }
        if (tickerTrack.childCount > 0) tickerTrack.post { startTicker() }
    }

    fun updateWeather(temp: String, cond: String, sub: String, icon: String) {
        activity.runOnUiThread {
            weatherTemp.text = temp
            weatherCond.text = cond
            weatherSub.text = sub
            weatherIcon.setImageResource(resolveWeatherIcon(cond, icon, sub, temp))
            currentCondText = cond
            applyWeatherAnimation()
        }
    }

    fun updateAdhkar(title: String, meta: String) {
        activity.runOnUiThread {
            adhkarTitle.text = title
            adhkarMeta.text = meta
        }
    }

    fun updateCompact(items: List<String>) {
        activity.runOnUiThread {
            compactItems.forEachIndexed { idx, v ->
                if (idx < items.size) {
                    v.removeAllViews()
                    val tv = TextView(ctx).apply {
                        text = items[idx]
                        textSize = 12f
                        setTextColor(Color.parseColor("#F8FAFC"))
                        setPadding(dp(4), 0, dp(4), 0)
                    }
                    v.addView(tv)
                } else {
                    v.removeAllViews()
                }
            }
        }
    }

    fun updateTicker(items: List<String>) {
        activity.runOnUiThread {
            tickerTrack.removeAllViews()
            // Duplicate the items so the marquee loops seamlessly.
            val all = items + items
            for (t in all) {
                val tv = TextView(ctx).apply {
                    text = t + "   ·   "
                    textSize = 13f
                    setTextColor(Color.parseColor("#F8FAFC"))
                    setPadding(dp(6), 0, dp(6), 0)
                }
                tickerTrack.addView(tv)
            }
            tickerTrack.post { startTicker() }
        }
    }

    private fun startTicker() {
        try { tickerAnimator.cancel() } catch (_: Throwable) { }
        val totalW = tickerTrack.measuredWidth.coerceAtLeast(1)
        val half = (totalW / 2).coerceAtLeast(1)
        // Arabic RTL marquee: content flows rightwards (start on the left enters, moves right)
        // so the sentence can be read from right to left like the screensaver ticker.
        tickerTrack.translationX = -half.toFloat()
        tickerAnimator.setFloatValues(-half.toFloat(), 0f)
        val speed = tickerSpeedPx.coerceAtLeast(10f)
        val duration = ((half / speed) * 1000f * 2f).toLong().coerceAtLeast(8000L)
        tickerAnimator.duration = duration
        tickerAnimator.start()
    }

    private fun applyWeatherAnimation() {
        weatherAnimator?.cancel()
        weatherAnimator = null
        weatherIcon.scaleX = 1f
        weatherIcon.scaleY = 1f
        weatherIcon.rotation = 0f
        weatherIcon.translationY = 0f
        weatherIcon.alpha = 1f

        val motionEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONHOME, true)
        val mode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
        if (!motionEnabled || mode == "static") return

        val animator: Animator? = when (mode) {
            "pulse" -> {
                val sx = ObjectAnimator.ofFloat(weatherIcon, "scaleX", 1f, 1.08f).apply {
                    duration = 900L
                    repeatCount = android.animation.ValueAnimator.INFINITE
                    repeatMode = android.animation.ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                val sy = ObjectAnimator.ofFloat(weatherIcon, "scaleY", 1f, 1.08f).apply {
                    duration = 900L
                    repeatCount = android.animation.ValueAnimator.INFINITE
                    repeatMode = android.animation.ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                AnimatorSet().apply { playTogether(sx, sy) }
            }
            "float" -> ObjectAnimator.ofFloat(weatherIcon, "translationY", 0f, -dpF(4f)).apply {
                duration = 1800L
                repeatCount = android.animation.ValueAnimator.INFINITE
                repeatMode = android.animation.ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }
            else -> {
                val c = currentCondText.lowercase()
                when {
                    c.contains("صافي") || c.contains("sun") -> ObjectAnimator.ofFloat(weatherIcon, "rotation", 0f, 360f).apply {
                        duration = 8000L
                        repeatCount = android.animation.ValueAnimator.INFINITE
                        repeatMode = android.animation.ValueAnimator.RESTART
                        interpolator = LinearInterpolator()
                    }
                    c.contains("ممطر") || c.contains("مطر") || c.contains("rain") ||
                        c.contains("عاصف") || c.contains("رعد") || c.contains("storm") ->
                        ObjectAnimator.ofFloat(weatherIcon, "translationY", 0f, dpF(3f)).apply {
                            duration = 900L
                            repeatCount = android.animation.ValueAnimator.INFINITE
                            repeatMode = android.animation.ValueAnimator.REVERSE
                            interpolator = AccelerateDecelerateInterpolator()
                        }
                    else -> ObjectAnimator.ofFloat(weatherIcon, "alpha", 0.85f, 1f).apply {
                        duration = 1200L
                        repeatCount = android.animation.ValueAnimator.INFINITE
                        repeatMode = android.animation.ValueAnimator.REVERSE
                        interpolator = AccelerateDecelerateInterpolator()
                    }
                }
            }
        }
        animator?.start()
        weatherAnimator = animator
    }

    private fun resolveWeatherIcon(cond: String, icon: String, sub: String, temp: String): Int {
        val c = (cond ?: "").lowercase()
        val i = (icon ?: "").lowercase()
        val s = (sub ?: "").lowercase()
        val isNight = s.contains("ليل") || i.contains("moon") || i.contains("night") || c.contains("ليل")
        return when {
            c.contains("عاصف") || c.contains("رعد") || i.contains("storm") || i.contains("thunder") || i.contains("lightning") -> R.drawable.ic_weather_storm
            c.contains("ممطر") || c.contains("مطر") || i.contains("rain") -> R.drawable.ic_weather_rain
            c.contains("ضباب") || c.contains("ضبابي") || i.contains("fog") || i.contains("mist") || i.contains("haze") -> R.drawable.ic_weather_fog
            c.contains("صافي") || c.contains("صاف") || i.contains("sun-rays") || i.contains("sun") -> if (isNight) R.drawable.ic_weather_night else R.drawable.ic_weather_sun
            c.contains("جزئ") || i.contains("partly") -> R.drawable.ic_weather_partly
            i.contains("moon") -> R.drawable.ic_weather_night
            else -> R.drawable.ic_weather_cloudy
        }
    }

    private fun dp(v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * ctx.resources.displayMetrics.density
}

