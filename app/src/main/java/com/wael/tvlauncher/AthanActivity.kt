package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.athan.AdhanAudioService

class AthanActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(Color.TRANSPARENT)
        val prayer = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_PRAYER) ?: "الأذان"
        val time = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_TIME) ?: ""
        val city = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_CITY) ?: ""
        val root = android.widget.FrameLayout(this).apply { setBackgroundColor(Color.argb(180, 0, 0, 0)) }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        val bg = GradientDrawable().apply {
            setColor(Color.rgb(16, 20, 30))
            cornerRadius = dp(16).toFloat()
        }
        card.background = bg
        val name = TextView(this).apply {
            text = prayerName(prayer)
            textSize = 30f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        card.addView(name)
        if (time.isNotBlank()) {
            val tv = TextView(this).apply { text = time; textSize = 17f; setTextColor(Color.rgb(232, 237, 243)); gravity = Gravity.CENTER }
            card.addView(tv)
        }
        if (city.isNotBlank()) {
            val cv = TextView(this).apply { text = city; textSize = 13f; setTextColor(Color.rgb(159, 176, 195)); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) }
            card.addView(cv)
        }
        val hint = TextView(this).apply {
            text = "OK للإغلاق"
            textSize = 11.5f
            setTextColor(Color.rgb(11, 18, 32))
            gravity = Gravity.CENTER
            val pill = GradientDrawable().apply { setColor(Color.rgb(212, 175, 55)); cornerRadius = dp(20).toFloat() }
            background = pill
            setPadding(dp(14), dp(5), dp(14), dp(5))
        }
        val hp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) }
        hint.layoutParams = hp
        card.addView(hint)
        card.isClickable = true
        card.isFocusable = true
        card.setOnClickListener { close() }
        card.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_BACK)) {
                close(); true
            } else false
        }
        val lp = android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER }
        root.addView(card, lp)
        setContentView(root)
    }

    private fun close() {
        try {
            val stop = Intent(this, AdhanAudioService::class.java).apply { action = "STOP" }
            startService(stop)
        } catch (t: Throwable) { }
        finish()
    }

    private fun prayerName(p: String): String = when (p.lowercase()) {
        "fajr" -> "الفجر"
        "dhuhr" -> "الظهر"
        "asr" -> "العصر"
        "maghrib" -> "المغرب"
        "isha" -> "العشاء"
        else -> p
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun finish() {
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}