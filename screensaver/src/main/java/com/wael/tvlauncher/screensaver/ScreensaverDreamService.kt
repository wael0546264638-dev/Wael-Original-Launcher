package com.wael.tvlauncher.screensaver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.KeyEvent

/**
 * 100% Native Kotlin Android TV DreamService (zero WebView, instant 0ms frame-0 startup).
 */
class ScreensaverDreamService : DreamService() {
    companion object {
        @Volatile
        var isActive: Boolean = false
            private set
    }

    private var controller: ScreensaverNativeController? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action.orEmpty()
            mainHandler.post {
                if (action == "com.wael.tvlauncher.ACCENT_CHANGED") {
                    controller?.applyAccentNow(intent?.getIntExtra("accentColor", 0) ?: 0)
                } else {
                    controller?.applySettings()
                }
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isActive = true
        isInteractive = true
        isFullscreen = true
        try { setScreenBright(true) } catch (_: Throwable) { }

        val nativeController = ScreensaverNativeController(this)
        controller = nativeController
        setContentView(nativeController.createNativeRoot())

        if (!receiverRegistered) {
            try {
                val filter = IntentFilter("com.wael.tvlauncher.SETTINGS_CHANGED").apply {
                    addAction("com.wael.tvlauncher.ACCENT_CHANGED")
                    addAction("com.wael.tvlauncher.TIME_SYNCED")
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(settingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(settingsReceiver, filter)
                }
                receiverRegistered = true
            } catch (_: Throwable) { }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDetachedFromWindow() {
        isActive = false
        mainHandler.removeCallbacksAndMessages(null)
        if (receiverRegistered) {
            try { unregisterReceiver(settingsReceiver) } catch (_: Throwable) { }
            receiverRegistered = false
        }
        try { controller?.destroy() } catch (_: Throwable) { }
        controller = null
        super.onDetachedFromWindow()
    }
}
