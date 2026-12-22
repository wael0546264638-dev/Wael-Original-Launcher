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
import android.webkit.WebView

class ScreensaverDreamService : DreamService() {
    private var host: ScreensaverViewHost? = null
    private var controller: ScreensaverNativeController? = null
    private var webViewRef: WebView? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            mainHandler.post {
                controller?.applySettings()
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        try { setScreenBright(true) } catch (_: Throwable) { }

        val nativeController = ScreensaverNativeController(this)
        controller = nativeController

        val viewHost = ScreensaverViewHost(
            context = this,
            onRequestExit = { finish() },
            onPageStarted = { wv -> nativeController.injectHideCss(wv) },
            onPageLoaded = {
                val wv = webViewRef ?: (controller?.root?.getChildAt(1) as? WebView)
                nativeController.injectHideCss(wv)
                nativeController.injectPoll(wv)
                nativeController.markReady()
            },
            extraInterfaces = mapOf("AndroidNativeSS" to nativeController.bridge)
        )
        host = viewHost
        // Create the view, attach the root, then start loading: WebView paints only after attach.
        val wv = viewHost.createView(autoLoad = false) as WebView
        webViewRef = wv

        val root = nativeController.createRoot(wv)
        setContentView(root)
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDetachedFromWindow() {
        if (receiverRegistered) {
            try { unregisterReceiver(settingsReceiver) } catch (_: Throwable) { }
            receiverRegistered = false
        }
        try { controller?.destroy() } catch (_: Throwable) { }
        host?.destroy()
        webViewRef = null
        controller = null
        host = null
        super.onDetachedFromWindow()
    }
}
