package com.wael.tvlauncher.screensaver

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject

/**
 * Native rendering of the screensaver bottom info bar (compact-info-bar in screensaver mode).
 * Visual styling mirrors the .compact-info-bar.is-glass / .ss-info-card CSS in the WebView.
 */
class NativeScreensaverInfoBar(private val context: Context) {

    val view: LinearLayout

    private val sp: SharedPreferences get() = SettingsStore.prefs(context)

    init {
        view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            clipChildren = false
            clipToPadding = false
        }
        applySettings()
    }

    fun applySettings() {
        android.os.Handler(android.os.Looper.getMainLooper()).post { applySettingsImpl() }
    }

    private fun applySettingsImpl() {
        val show = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        view.visibility = if (show) View.VISIBLE else View.GONE

        val alpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_COMPACTBARALPHA, 0.78f).coerceIn(0f, 1f)
        view.background = GradientDrawable().apply {
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
            colors = intArrayOf(
                Color.argb((alpha * 0.17f * 255).toInt().coerceIn(0, 255), 255, 255, 255),
                Color.argb((alpha * 0.72f * 255).toInt().coerceIn(0, 255), 22, 34, 56),
                Color.argb((alpha * 255).toInt().coerceIn(0, 255), 8, 12, 24)
            )
            gradientType = GradientDrawable.LINEAR_GRADIENT
            setStroke(dp(1), Color.argb((alpha * 0.24f * 255).toInt().coerceIn(0, 255), 255, 255, 255))
        }
    }

    fun updateItems(jsonArrayString: String?) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            updateItemsImpl(jsonArrayString)
        }
    }

    private fun updateItemsImpl(jsonArrayString: String?) {
        val items = mutableListOf<JSONObject>()
        try {
            val arr = JSONArray(jsonArrayString ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i)
                if (o != null) items.add(o)
            }
        } catch (_: Throwable) { }

        view.removeAllViews()
        for (o in items) {
            val label = o.optString("l", "")
            val value = o.optString("v", "")
            val sub = o.optString("s", "")

            val item = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(8), 0)
            }

            val icon = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(8) }
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(android.R.drawable.ic_menu_info_details)
                setColorFilter(Color.parseColor("#FFFFFF"))
            }

            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.START
            }
            val labelTv = TextView(context).apply {
                text = label
                textSize = 11f
                typeface = Typeface.DEFAULT
                setTextColor(Color.parseColor("#58D6FF"))
                maxLines = 1
            }
            val valueTv = TextView(context).apply {
                text = value
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#FFFFFF"))
                maxLines = 1
            }
            val subTv = TextView(context).apply {
                text = sub
                textSize = 11f
                setTextColor(Color.parseColor("#FFFFFFAD"))
                maxLines = 1
            }
            col.addView(labelTv)
            col.addView(valueTv)
            col.addView(subTv)

            item.addView(icon)
            item.addView(col)
            view.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density
}
"