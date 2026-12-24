package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.widget.FrameLayout
import com.wael.tvlauncher.athan.AdhanAudioService

class AthanActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(Color.TRANSPARENT)
        window.decorView.isSoundEffectsEnabled = false

        val prayer = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_PRAYER) ?: "الأذان"
        val time = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_TIME) ?: ""
        val city = intent.getStringExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_CITY) ?: ""
        val isTest = intent.getBooleanExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_TEST, false)
        if (!isTest && prayer.isNotBlank()) {
            try { com.wael.tvlauncher.athan.AdhanGuard.markDone(this, prayer) } catch (_: Throwable) { }
        }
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

        val styleId = com.wael.tvlauncher.athan.OverlayDesignBuilder.getSelectedAdhanStyle(this)
        val card = com.wael.tvlauncher.athan.OverlayDesignBuilder.buildAdhanCard(
            context = this,
            styleId = styleId,
            prayer = prayer,
            time = time,
            city = city,
            accentColor = accentColor,
            animOut = waveAnimators
        )

        val lp = FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.CENTER }
        root.addView(card, lp)
        setContentView(root)
        root.post { root.requestFocus() }
    }

    private val waveAnimators = ArrayList<android.animation.ObjectAnimator>()

    override fun onDestroy() {
        waveAnimators.forEach { try { it.cancel() } catch (_: Throwable) { } }
        waveAnimators.clear()
        super.onDestroy()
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
        try { AdhanAudioService.stop(this) } catch (_: Throwable) { }
        try { stopService(Intent(this, com.wael.tvlauncher.athan.AthanService::class.java)) } catch (_: Throwable) { }
        finish()
    }

    override fun finish() {
        super.finish()
        try { overridePendingTransition(0, 0) } catch (_: Throwable) { }
    }
}