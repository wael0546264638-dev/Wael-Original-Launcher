package com.wael.tvlauncher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.Window
import android.view.WindowManager
import com.wael.tvlauncher.screensaver.ScreensaverNativeController

/**
 * 100% Native Kotlin Screensaver Preview Activity (zero WebView, zero black flash).
 */
class ScreensaverPreviewActivity : Activity() {
    private var controller: ScreensaverNativeController? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            mainHandler.post { controller?.applySettings() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.decorView.setBackgroundColor(Color.rgb(10, 14, 24))

        val nativeController = ScreensaverNativeController(this)
        controller = nativeController
        val root = nativeController.createNativeRoot()
        setContentView(root)
        root.requestFocus()

        if (!receiverRegistered) {
            try {
                val filter = IntentFilter("com.wael.tvlauncher.SETTINGS_CHANGED")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(settingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(settingsReceiver, filter)
                }
                receiverRegistered = true
            } catch (_: Throwable) { }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        finish()
        overridePendingTransition(0, 0)
        return true
    }

    @Deprecated("Handled directly")
    override fun onBackPressed() {
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            try { unregisterReceiver(settingsReceiver) } catch (_: Throwable) { }
            receiverRegistered = false
        }
        try { controller?.destroy() } catch (_: Throwable) { }
        controller = null
        super.onDestroy()
    }
}
