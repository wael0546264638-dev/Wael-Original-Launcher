package com.wael.tvlauncher.screensaver

import android.service.dreams.DreamService
import android.view.KeyEvent
import android.view.View

class ScreensaverDreamService : DreamService() {
    private var host: ScreensaverViewHost? = null
    private var hostView: View? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        // Keep the panel bright while the ambient screensaver is visible
        // (OLED protection keeps pixels moving instead of dimming the screen).
        try { setScreenBright(true) } catch (_: Throwable) { }

        val viewHost = ScreensaverViewHost(
            context = this,
            onRequestExit = { finish() }
        )
        host = viewHost
        val v = viewHost.createView()
        hostView = v
        setContentView(v)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDetachedFromWindow() {
        host?.destroy()
        hostView = null
        host = null
        super.onDetachedFromWindow()
    }
}
