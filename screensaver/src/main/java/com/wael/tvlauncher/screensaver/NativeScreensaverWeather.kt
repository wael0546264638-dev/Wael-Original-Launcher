package com.wael.tvlauncher.screensaver

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.SettingsStore
import kotlin.math.roundToInt

/**
 * Native rendering of the Screensaver top-left weather capsule (.screensaver-overlay .ss-weather)
 * with exact glass styling, adaptive accent border/divider, and colored animated weather icons.
 */
class NativeScreensaverWeather(private val context: Context) {

    val view: LinearLayout

    private val temp: TextView
    private val cond: TextView
    private val sub: TextView
    private val icon: ImageView
    private val divider: View
    private val mainHandler = Handler(Looper.getMainLooper())

    private val sp: SharedPreferences get() = SettingsStore.prefs(context)

    private var accentColor: Int = SettingsStore.resolveAccentColor(context)
    private var weatherAnimator: Animator? = null
    private var currentCondText: String = ""
    private var currentIconHint: String = ""

    init {
        view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.START
            minimumWidth = dp(158)
            clipChildren = false
            clipToPadding = false
            setPadding(dp(18), dp(9), dp(18), dp(8))
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dpF(16f))
                }
            }
            clipToOutline = false
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(2))
        }
        val mainRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.BOTTOM or Gravity.START
        }

        temp = TextView(context).apply {
            text = "—"
            textSize = 20f
            typeface = NativeResourcePool.getThmanyahFont(context, "bold")
            includeFontPadding = false
            setTextColor(Color.WHITE)
            setShadowLayer(dpF(6f), 0f, dpF(1.5f), Color.argb(150, 0, 0, 0))
            maxLines = 1
        }
        cond = TextView(context).apply {
            text = ""
            textSize = 13f
            typeface = NativeResourcePool.getThmanyahFont(context, "medium")
            includeFontPadding = false
            setTextColor(Color.argb(242, 248, 250, 252))
            setShadowLayer(dpF(5f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
            setPadding(0, 0, dp(6), dp(1))
            maxLines = 1
        }
        mainRow.addView(temp)
        mainRow.addView(cond)

        icon = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(R.drawable.ic_weather_cloudy)
            setColorFilter(Color.parseColor("#E2E8F0"))
        }

        val spacer = View(context)
        topRow.addView(mainRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        topRow.addView(spacer, LinearLayout.LayoutParams(dp(10), 1, 1f))
        topRow.addView(icon, LinearLayout.LayoutParams(dp(26), dp(26)))

        sub = TextView(context).apply {
            text = ""
            textSize = 11.5f
            typeface = NativeResourcePool.getThmanyahFont(context, "regular")
            includeFontPadding = false
            setTextColor(Color.argb(235, 241, 245, 249))
            setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            setPadding(dp(1), dp(2), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        divider = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)).apply {
                topMargin = dp(4)
            }
        }

        view.addView(topRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        view.addView(sub, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        view.addView(divider)
    }

    fun setAccentColor(color: Int) {
        mainHandler.post {
            if (accentColor != color) {
                accentColor = color
                applySettingsImpl()
            }
        }
    }

    fun hydrateNow(tempText: String, condText: String, subText: String, iconSvg: String) {
        if (tempText.isNotBlank()) temp.text = tempText
        cond.text = condText
        sub.text = subText
        val iconRes = resolveIcon(condText, iconSvg, subText)
        icon.setImageResource(iconRes)
        icon.setColorFilter(resolveIconTint(iconRes))
        currentCondText = condText
        currentIconHint = iconSvg
        applyWeatherAnimation()
    }

    fun updateWeather(tempText: String, condText: String, subText: String, iconSvg: String) {
        if (tempText.isNotBlank()) SettingsStore.saveNativeWeather(context, tempText, condText, subText, iconSvg)
        mainHandler.post {
            if (tempText.isNotBlank() && temp.text.toString() != tempText) temp.text = tempText
            if (cond.text.toString() != condText) cond.text = condText
            if (sub.text.toString() != subText) sub.text = subText
            val changed = condText != currentCondText || iconSvg != currentIconHint
            if (changed) {
                val iconRes = resolveIcon(condText, iconSvg, subText)
                icon.setImageResource(iconRes)
                icon.setColorFilter(resolveIconTint(iconRes))
                currentCondText = condText
                currentIconHint = iconSvg
                applyWeatherAnimation()
            }
        }
    }

    fun applySettings() {
        mainHandler.post { applySettingsImpl() }
    }

    private fun applySettingsImpl() {
        val s = sp
        accentColor = SettingsStore.resolveAccentColor(context)
        val pal = SettingsStore.resolveAdaptivePalette(context)
        val alpha = SettingsStore.getFloatSafely(s, SettingsStore.KEY_SSWEATHERBGALPHA, 0.62f).coerceIn(0f, 1f)
        val borderDp = SettingsStore.getFloatSafely(s, SettingsStore.KEY_SSWEATHERBORDERWIDTH, 1.5f).coerceIn(0f, 3f)
        val adaptiveBorder = true

        val ar = Color.red(pal.accent)
        val ag = Color.green(pal.accent)
        val ab = Color.blue(pal.accent)

        val isTransparent = alpha <= 0.005f
        val showBorder = adaptiveBorder && borderDp > 0.01f && !isTransparent

        temp.setTextColor(pal.text)
        cond.setTextColor(pal.text)
        sub.setTextColor(pal.sub)
        val shadowAlpha = if (isTransparent) 220 else 0
        temp.setShadowLayer(if (isTransparent) dpF(3.5f) else 0f, 0f, if (isTransparent) dpF(1.2f) else 0f, Color.argb(shadowAlpha, 0, 0, 0))
        cond.setShadowLayer(if (isTransparent) dpF(3.5f) else 0f, 0f, if (isTransparent) dpF(1.2f) else 0f, Color.argb(shadowAlpha, 0, 0, 0))
        sub.setShadowLayer(if (isTransparent) dpF(3.5f) else 0f, 0f, if (isTransparent) dpF(1.2f) else 0f, Color.argb(shadowAlpha, 0, 0, 0))

        view.background = if (isTransparent) {
            null
        } else {
            val topTint = NativeResourcePool.mixColor(pal.panel, pal.accent, 0.10f)
            GradientDrawable().apply {
                cornerRadius = dpF(16f)
                gradientType = GradientDrawable.LINEAR_GRADIENT
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(
                    NativeResourcePool.withAlpha(topTint, (alpha * 0.86f).coerceIn(0f, 1f)),
                    NativeResourcePool.withAlpha(pal.panel, alpha)
                )
                if (showBorder) {
                    setStroke(
                        dpF(borderDp).roundToInt().coerceAtLeast(1),
                        NativeResourcePool.withAlpha(pal.accent, (alpha * 0.62f).coerceIn(0.15f, 0.85f))
                    )
                }
            }
        }
        divider.alpha = 1.0f
        divider.visibility = View.VISIBLE
        divider.background = GradientDrawable().apply {
            gradientType = GradientDrawable.LINEAR_GRADIENT
            orientation = GradientDrawable.Orientation.RIGHT_LEFT
            colors = intArrayOf(
                Color.argb(255, ar, ag, ab),
                Color.argb(180, ar, ag, ab),
                Color.TRANSPARENT
            )
            cornerRadius = dpF(2f)
        }
        // Adaptive accent glow
        try {
            if (showBorder) {
                view.elevation = dpF(10f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    view.outlineSpotShadowColor = Color.argb(150, ar, ag, ab)
                    view.outlineAmbientShadowColor = Color.argb(110, ar, ag, ab)
                }
            } else {
                view.elevation = 0f
            }
        } catch (_: Throwable) { }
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
                val sx = ObjectAnimator.ofFloat(icon, "scaleX", 1f, 1.1f).apply {
                    duration = 950L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                val sy = ObjectAnimator.ofFloat(icon, "scaleY", 1f, 1.1f).apply {
                    duration = 950L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = AccelerateDecelerateInterpolator()
                }
                AnimatorSet().apply { playTogether(sx, sy) }
            }
            "float" -> ObjectAnimator.ofFloat(icon, "translationY", 0f, -dpF(3.5f)).apply {
                duration = 1800L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }
            else -> {
                val c = currentCondText.lowercase()
                val i = currentIconHint.lowercase()
                when {
                    (c.contains("صافي") || c.contains("صاف") || i.contains("sun")) && !i.contains("moon") ->
                        ObjectAnimator.ofFloat(icon, "rotation", 0f, 360f).apply {
                            duration = 9000L
                            repeatCount = ValueAnimator.INFINITE
                            repeatMode = ValueAnimator.RESTART
                            interpolator = LinearInterpolator()
                        }
                    c.contains("ممطر") || c.contains("مطر") || i.contains("rain") ||
                        c.contains("عاصف") || c.contains("رعد") || i.contains("storm") ->
                        ObjectAnimator.ofFloat(icon, "translationY", -dpF(1.5f), dpF(2.5f)).apply {
                            duration = 950L
                            repeatCount = ValueAnimator.INFINITE
                            repeatMode = ValueAnimator.REVERSE
                            interpolator = AccelerateDecelerateInterpolator()
                        }
                    else -> ObjectAnimator.ofFloat(icon, "translationY", 0f, -dpF(2.5f)).apply {
                        duration = 2200L
                        repeatCount = ValueAnimator.INFINITE
                        repeatMode = ValueAnimator.REVERSE
                        interpolator = AccelerateDecelerateInterpolator()
                    }
                }
            }
        }
        animator?.start()
        weatherAnimator = animator
    }

    private fun resolveIcon(cond: String, icon: String, sub: String): Int {
        val c = cond.lowercase()
        val i = icon.lowercase()
        val s = sub.lowercase()
        val isNight = s.contains("ليل") || i.contains("moon") || i.contains("night") || c.contains("ليل")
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

    private fun resolveIconTint(resId: Int): Int = when (resId) {
        R.drawable.ic_weather_sun, R.drawable.ic_weather_partly -> Color.parseColor("#FBBF24")
        R.drawable.ic_weather_rain, R.drawable.ic_weather_storm -> Color.parseColor("#60A5FA")
        R.drawable.ic_weather_night -> Color.parseColor("#C4B5FD")
        else -> Color.parseColor("#E2E8F0")
    }

    fun destroy() {
        try { weatherAnimator?.cancel() } catch (_: Throwable) { }
        weatherAnimator = null
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density
}
