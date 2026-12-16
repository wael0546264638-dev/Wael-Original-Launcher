package com.wael.tvlauncher

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore

class DetailActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val type = intent.getStringExtra("type") ?: ""
        val root = FrameLayout(this).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        val cache = SettingsStore.prefs(this).getString("live_weather_cache", "") ?: ""
        val tv = TextView(this).apply {
            text = "التفاصيل: $type\n$cache"
            textSize = 16f
            gravity = Gravity.CENTER
        }
        root.addView(tv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
    }

    override fun onBackPressed() { finish() }
}