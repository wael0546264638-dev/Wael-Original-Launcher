package com.wael.tvlauncher.screensaver

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore

class NativeScreensaverWeather(private val context: Context) {

    val view: LinearLayout

    private val temp: TextView
    private val cond: TextView
    private val sub: TextView
    private val icon: ImageView
    private val divider: View

    private val sp: SharedPreferences get() = SettingsStore.prefs(context)

    private var weatherAnimator: Animator? = null
    private var currentCondText: String = ""

    init {
        view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            setPadding(dp(18), dp(9), dp(18), dp(8))
        }
        icon = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(R.drawable.ic_weather_cloudy)
        }
        temp = TextView(context).apply {
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#FFFFFF"))
            setPadding(dp(6), 0, 0, 0)
        }
        cond = TextView(context).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#FFFFFFF0"))
            setPadding(dp(6), 0, 0, 0)
        }
        sub = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#FFFFFFC7"))
        }
        divider = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(140), dp(2)).apply { topMargin = dp(4) }
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(0, 0, 0, dp(2))
        }
        val mainRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
        }
        mainRow.addView(temp)
        mainRow.addView(cond)
        topRow.addView(icon)
        topRow.addView(mainRow)
        view.addView(topRow)
        view.addView(sub)
        view.addView(divider)
    }

    fun updateWeather(tempText: String, condText: String, subText: String, iconSvg: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            temp.text = tempText
            cond.text = condText
            sub.text = subText
            icon.setImageResource(resolveIcon(condText, iconSvg))
            currentCondText = condText
            applyWeatherAnimation()
        }
    }

    fun applySettings() {
        android.os.Handler(android.os.Looper.getMainLooper()).post { applySettingsImpl() }
    }

    private fun applySettingsImpl() {
        val s = sp
        val alpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_SSWEATHERBGALPHA, 0.62f)
        val border = SettingsStore.getFloatSafely(s, SettingsStore.KEY_SSWEATHERBORDERWIDTH, 1.5f)
        view.background = GradientDrawable().apply {
            cornerRadius = dpF(16f)
            colors = intArrayOf(
                Color.argb(((alpha * 0.14f) * 255).toInt().coerceIn(0, 255), 255, 255, 255),
                Color.argb((alpha * 255).toInt().coerceIn(0, 255), 16, 22, 36)
            )
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.TL_BR
            setStroke(dp(border.toInt().coerceAtLeast(1)), Color.argb(((alpha * 0.72f) * 255).toInt().coerceIn(0, 255), 96, 178, 224))
        }
        divider.background = GradientDrawable().apply {
            colors = intArrayOf(Color.argb(((alpha * 0.72f) * 255).toInt().coerceIn(0, 255), 96, 178, 224), Color.TRANSPARENT)
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.LEFT_RIGHT
        }
        applyWeatherAnimation()
    }

    private fun applyWeatherAnimation() {
        weatherAnimator?.cancel()
        weatherAnimator = null
        icon.scaleX = 1f
        icon.scaleY = 1f
        icon.rotation = 0f
        icon.translationY = 0f
        icon.alpha = 1f

        val motionEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONSS, true)
        val mode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
        if (!motionEnabled || mode == "static") return

        val animator: Animator? = when (mode) {
            "pulse" -> {
                val sx = ObjectAnimator.ofFloat(icon, "scaleX", 1f, 1.08f).apply {
                    duration = 900L
                    repeatCount = android.animation.ValueAnimator.INFINITE
                    repeatMode = android.animation.ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                val sy = ObjectAnimator.ofFloat(icon, "scaleY", 1f, 1.08f).apply {
                    duration = 900L
                    repeatCount = android.animation.ValueAnimator.INFINITE
                    repeatMode = android.animation.ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                AnimatorSet().apply { playTogether(sx, sy) }
            }
            "float" -> ObjectAnimator.ofFloat(icon, "translationY", 0f, -dpF(4f)).apply {
                duration = 1800L
                repeatCount = android.animation.ValueAnimator.INFINITE
                repeatMode = android.animation.ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }
            else -> {
                val c = currentCondText.lowercase()
                when {
                    c.contains("صافي") || c.contains("sun") -> ObjectAnimator.ofFloat(icon, "rotation", 0f, 360f).apply {
                        duration = 8000L
                        repeatCount = android.animation.ValueAnimator.INFINITE
                        repeatMode = android.animation.ValueAnimator.RESTART
                        interpolator = LinearInterpolator()
                    }
                    c.contains("ممطر") || c.contains("مطر") || c.contains("rain") ||
                        c.contains("عاصف") || c.contains("رعد") || c.contains("storm") ->
                        ObjectAnimator.ofFloat(icon, "translationY", 0f, dpF(3f)).apply {
                            duration = 900L
                            repeatCount = android.animation.ValueAnimator.INFINITE
                            repeatMode = android.animation.ValueAnimator.REVERSE
                            interpolator = AccelerateDecelerateInterpolator()
                        }
                    else -> ObjectAnimator.ofFloat(icon, "alpha", 0.85f, 1f).apply {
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

    private fun resolveIcon(cond: String, icon: String): Int {
        val c = (cond ?: "").lowercase()
        val i = (icon ?: "").lowercase()
        val isNight = i.contains("moon") || i.contains("night") || c.contains("ليل")
        return when {
            c.contains("عاصف") || c.contains("رعد") || i.contains("storm") || i.contains("thunder") -> R.drawable.ic_weather_storm
            c.contains("ممطر") || c.contains("مطر") || i.contains("rain") -> R.drawable.ic_weather_rain
            c.contains("ضباب") || i.contains("fog") || i.contains("mist") || i.contains("haze") -> R.drawable.ic_weather_fog
            c.contains("صافي") || c.contains("صاف") || i.contains("sun") -> if (isNight) R.drawable.ic_weather_night else R.drawable.ic_weather_sun
            c.contains("جزئ") || i.contains("partly") -> R.drawable.ic_weather_partly
            i.contains("moon") -> R.drawable.ic_weather_night
            else -> R.drawable.ic_weather_cloudy
        }
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density
}
}