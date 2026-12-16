package com.wael.tvlauncher

import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.LinearLayout
import com.wael.tvlauncher.shared.SettingsStore

object ColorEngine {
    fun applyTopBar(topBar: LinearLayout, prefs: SharedPreferences, accentColor: Int = Color.rgb(56, 189, 248)) {
        val alpha = try { prefs.getFloat(SettingsStore.KEY_TOPBARALPHA, 0.62f) } catch (_: Throwable) { 0.62f }
        val a = (alpha.coerceIn(0f, 1f) * 255).toInt().coerceIn(0, 255)
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = topBar.resources.displayMetrics.density * 18f
            setColor(Color.argb(a, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
        }
        topBar.background = bg
        topBar.alpha = 1f
        for (i in 0 until topBar.childCount) {
            val c = topBar.getChildAt(i)
            c.alpha = 1f
        }
    }
}