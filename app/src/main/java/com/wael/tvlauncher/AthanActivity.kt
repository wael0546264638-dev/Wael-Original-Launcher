package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.athan.AdhanAudioService

class AthanActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(Color.TRANSPARENT)
        window.decorView.isSoundEffectsEnabled = false

        val prayer = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_PRAYER) ?: "الأذان"
        val time = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_TIME) ?: ""
        val city = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_CITY) ?: ""
        val accentColor = intent.getIntExtra("accentColor", Color.rgb(56, 189, 248))

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(145, 7, 10, 18))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setOnClickListener { close() }
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(34), dp(24), dp(34), dp(24))
            isSoundEffectsEnabled = false
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(Color.argb(238, 15, 22, 36))
                setStroke(dp(2), Color.argb(215, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            elevation = dp(12).toFloat()
        }

        val badge = TextView(this).apply {
            text = "حان الآن موعد الأذان"
            textSize = 13f
            setTextColor(accentColor)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        card.addView(badge)

        val name = TextView(this).apply {
            text = "صلاة ${prayerName(prayer)}"
            textSize = 30f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(4))
        }
        card.addView(name)

        if (time.isNotBlank() || city.isNotBlank()) {
            val meta = listOfNotNull(time.takeIf { it.isNotBlank() }, city.takeIf { it.isNotBlank() }).joinToString("  ·  ")
            val tv = TextView(this).apply {
                text = meta
                textSize = 15.5f
                setTextColor(Color.rgb(218, 226, 238))
                gravity = Gravity.CENTER
            }
            card.addView(tv)
        }

        val lp = FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.CENTER }
        root.addView(card, lp)
        setContentView(root)
        root.post { root.requestFocus() }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BACK,
                KeyEvent.KEYCODE_ESCAPE,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER -> {
                    close()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun close() {
        try {
            val stop = Intent(this, AdhanAudioService::class.java).apply { action = "STOP" }
            startService(stop)
        } catch (_: Throwable) { }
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