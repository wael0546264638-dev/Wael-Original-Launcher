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
            setBackgroundColor(Color.argb(148, 7, 10, 18))
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isSoundEffectsEnabled = false
            setOnClickListener { close() }
        }

        val gold = Color.rgb(212, 175, 55)
        val blendedStroke = Color.argb(
            230,
            ((Color.red(gold) * 2 + Color.red(accentColor)) / 3),
            ((Color.green(gold) * 2 + Color.green(accentColor)) / 3),
            ((Color.blue(gold) * 2 + Color.blue(accentColor)) / 3)
        )

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumWidth = dp(380)
            setPadding(dp(40), dp(24), dp(40), dp(22))
            isSoundEffectsEnabled = false
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.argb(238, 19, 28, 48), Color.argb(244, 8, 14, 27))
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(26).toFloat()
                setStroke(dp(2), blendedStroke)
            }
            elevation = dp(14).toFloat()
        }

        val ornament = TextView(this).apply {
            text = "۞"
            textSize = 24f
            setTextColor(gold)
            gravity = Gravity.CENTER
        }
        card.addView(ornament)

        val badge = TextView(this).apply {
            text = "حان الآن وقت الصلاة"
            textSize = 14f
            setTextColor(Color.rgb(229, 193, 88))
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.05f
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, 0)
        }
        card.addView(badge)

        val divider = android.view.View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(76), dp(2)).apply { topMargin = dp(8) }
            setBackgroundColor(Color.argb(115, 212, 175, 55))
        }
        card.addView(divider)

        val amiriQuran = try {
            Typeface.createFromAsset(assets, "fonts/AmiriQuran-Regular.ttf")
        } catch (_: Throwable) {
            null
        }
        val name = TextView(this).apply {
            text = "صلاة ${prayerName(prayer)}"
            textSize = 32f
            setTextColor(Color.WHITE)
            typeface = amiriQuran ?: Typeface.create("sans-serif-medium", Typeface.BOLD)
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

        val hint = TextView(this).apply {
            text = "اضغط OK أو BACK للإغلاق"
            textSize = 12f
            setTextColor(Color.argb(185, 203, 213, 225))
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        }
        card.addView(hint)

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