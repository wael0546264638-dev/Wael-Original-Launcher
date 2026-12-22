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
import android.webkit.WebView
import com.wael.tvlauncher.screensaver.ScreensaverNativeController
import com.wael.tvlauncher.screensaver.ScreensaverViewHost

class ScreensaverPreviewActivity : Activity() {
    private var host: ScreensaverViewHost? = null
    private var controller: ScreensaverNativeController? = null
    private var webViewRef: WebView? = null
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
        window.decorView.setBackgroundColor(Color.rgb(14, 20, 34))

        val nativeController = ScreensaverNativeController(this)
        controller = nativeController

        val viewHost = ScreensaverViewHost(
            context = this,
            onRequestExit = { finish(); overridePendingTransition(0, 0) },
            onPageStarted = { wv -> nativeController.injectHideCss(wv) },
            onPageLoaded = {
                val wv = webViewRef ?: (nativeController.root.getChildAt(0) as? WebView)
                nativeController.injectHideCss(wv)
                nativeController.injectPoll(wv)
                nativeController.markReady()
            },
            extraInterfaces = mapOf("AndroidNativeSS" to nativeController.bridge)
        )
        host = viewHost
        val wv = viewHost.createView(autoLoad = false) as WebView
        webViewRef = wv
        val root = nativeController.createRoot(wv)
        setContentView(root)
        root.requestFocus()
        viewHost.load()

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
        host?.destroy()
        controller = null
        webViewRef = null
        host = null
        super.onDestroy()
    }
}
