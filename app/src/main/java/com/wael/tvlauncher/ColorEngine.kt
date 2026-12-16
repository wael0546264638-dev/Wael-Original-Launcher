package com.wael.tvlauncher

import android.content.SharedPreferences
import android.graphics.Color
import android.view.View
import android.widget.LinearLayout

object ColorEngine {
    fun applyTopBar(topBar: LinearLayout, prefs: SharedPreferences, accentColor: Int = Color.rgb(56, 189, 248)) {
        topBar.alpha = 1f
        for (i in 0 until topBar.childCount) {
            val c = topBar.getChildAt(i)
            c.alpha = 1f
        }
    }
}