package com.wael.tvlauncher.screensaver

import android.service.dreams.DreamService
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

class ScreensaverDreamService : DreamService() {
    private var host: ScreensaverViewHost? = null
    private var hostView: View? = null
    private var nativeWeather: NativeScreensaverWeather? = null
    private var nativeInfoBar: NativeScreensaverInfoBar? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        // Keep the panel bright while the ambient screensaver is visible
        // (OLED protection keeps pixels moving instead of dimming the screen).
        try { setScreenBright(true) } catch (_: Throwable) { }

        val weather = NativeScreensaverWeather(this)
        nativeWeather = weather
        try { weather.applySettings() } catch (_: Throwable) { }

        val infoBar = NativeScreensaverInfoBar(this)
        nativeInfoBar = infoBar
        try { infoBar.applySettings() } catch (_: Throwable) { }

        val bridge = ScreensaverNativeBridge(weather, infoBar)

        val viewHost = ScreensaverViewHost(
            context = this,
            onRequestExit = { finish() },
            onPageLoaded = {
                try {
                    hostView?.let { root ->
                        // find the webview inside root? root is FrameLayout with webview child 0
                    }
                    val wv = (hostView as? FrameLayout)?.getChildAt(0) as? android.webkit.WebView
                    wv?.evaluateJavascript(
                        "(function(){try{var s=document.createElement('style');s.textContent='.ss-weather,.compact-info-bar{display:none!important}';document.head.appendChild(s);}catch(e){}try{if(window.__ssNativePoll) return; window.__ssNativePoll=setInterval(function(){try{var t=document.getElementById('ss-weather-temp');var c=document.getElementById('ss-weather-cond');var s=document.getElementById('ss-weather-sub');var ic=document.getElementById('ss-weather-icon');window.AndroidNativeSS&&window.AndroidNativeSS.updateWeather(t?t.textContent:'',c?c.textContent:'',s?s.textContent:'',ic?ic.innerHTML:'');}catch(e){}try{var items=[].slice.call(document.querySelectorAll('.compact-info-item.ss-info-card')).map(function(e){var l=e.querySelector('.ss-info-label');var v=e.querySelector('.ss-info-value');var s=e.querySelector('.ss-info-sub');return {l:l?l.textContent:'',v:v?v.textContent:'',s:s?s.textContent:''};});window.AndroidNativeSS&&window.AndroidNativeSS.updateInfoBar(JSON.stringify(items));}catch(e){}},800);}catch(e){}try{window.AndroidNativeSS&&window.AndroidNativeSS.applySettings();}catch(e){}})();",
                        null
                    )
                } catch (_: Throwable) { }
            },
            extraInterfaces = mapOf("AndroidNativeSS" to bridge)
        )
        host = viewHost
        val wv = viewHost.createView()

        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        root.addView(wv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        // Overlay native weather at top-left (mirroring ss-weather position).
        root.addView(weather.view, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = dp(14)
            topMargin = dp(16)
        })
        root.addView(infoBar.view, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = android.view.Gravity.BOTTOM
            bottomMargin = dp(52)
        })
        weather.view.translationZ = dp(12).toFloat()
        infoBar.view.translationZ = dp(12).toFloat()
        weather.view.bringToFront()
        infoBar.view.bringToFront()
        hostView = root
        setContentView(root)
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
        nativeWeather = null
        nativeInfoBar = null
        super.onDetachedFromWindow()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
