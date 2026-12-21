package com.wael.tvlauncher.screensaver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import com.wael.tvlauncher.shared.SettingsStore
import kotlin.math.roundToInt

class ScreensaverDreamService : DreamService() {
    private var host: ScreensaverViewHost? = null
    private var hostView: View? = null
    private var webViewRef: WebView? = null
    private var nativeWeather: NativeScreensaverWeather? = null
    private var nativeInfoBar: NativeScreensaverInfoBar? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastTickerBottomPx: Int = -1
    private var receiverRegistered = false

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            mainHandler.post {
                nativeWeather?.applySettings()
                nativeInfoBar?.applySettings()
                updateInfoBarAnchor(fallbackBottomPx())
            }
        }
    }

    private val hideDuplicateCssJs = """
        (function(){
          try {
            if (!document.getElementById('native-ss-hide-style')) {
              var s = document.createElement('style');
              s.id = 'native-ss-hide-style';
              s.textContent = '.ss-weather,#btn-weather,.compact-info-bar,#compact-info-bar{visibility:hidden!important;opacity:0!important;pointer-events:none!important}';
              (document.head || document.documentElement).appendChild(s);
            }
          } catch(e) {}
        })();
    """.trimIndent()

    private val pollNativeSsJs = """
        (function(){
          try {
            if (!document.getElementById('native-ss-hide-style')) {
              var s = document.createElement('style');
              s.id = 'native-ss-hide-style';
              s.textContent = '.ss-weather,#btn-weather,.compact-info-bar,#compact-info-bar{visibility:hidden!important;opacity:0!important;pointer-events:none!important}';
              (document.head || document.documentElement).appendChild(s);
            }
          } catch(e) {}
          function pushSsData() {
            var b = window.AndroidNativeSS;
            if (!b) return;
            try {
              var t = document.getElementById('ss-weather-temp');
              var c = document.getElementById('ss-weather-cond');
              var sub = document.getElementById('ss-weather-sub');
              var ic = document.getElementById('ss-weather-icon');
              b.updateWeather(
                t ? (t.textContent || '').trim() : '',
                c ? (c.textContent || '').trim() : '',
                sub ? (sub.textContent || '').trim() : '',
                ic ? (ic.innerHTML || '') : ''
              );
            } catch(e) {}
            try {
              var items = [].slice.call(document.querySelectorAll('.compact-info-item.ss-info-card')).map(function(e){
                var st = e.getAttribute('data-slot-type') || '';
                var l = e.querySelector('.ss-info-label');
                var v = e.querySelector('.ss-info-value');
                var sb = e.querySelector('.ss-info-sub');
                return {
                  t: st,
                  l: l ? (l.textContent || '').trim() : '',
                  v: v ? (v.textContent || '').trim() : '',
                  s: sb ? (sb.textContent || '').trim() : ''
                };
              });
              if (items.length) b.updateInfoBar(JSON.stringify(items));
            } catch(e) {}
            try {
              var acc = getComputedStyle(document.documentElement).getPropertyValue('--accent-rgb') || '';
              var ap = acc.split(',').map(function(x){ return parseInt(x.trim(), 10); });
              if (ap.length === 3 && !isNaN(ap[0]) && b.updateAccent) {
                b.updateAccent(ap[0], ap[1], ap[2]);
              }
            } catch(e) {}
            try {
              var tb = document.getElementById('ticker-bar');
              var showTb = !!(tb && !tb.hidden && tb.offsetHeight > 2);
              var tbH = showTb ? tb.getBoundingClientRect().height : 0;
              var vh = window.innerHeight || document.documentElement.clientHeight || 0;
              if (b.updateLayoutMetrics) {
                b.updateLayoutMetrics(tbH, vh, showTb);
              }
            } catch(e) {}
          }
          pushSsData();
          if (!window.__ssNativePoll) {
            window.__ssNativePoll = setInterval(pushSsData, 800);
          }
          try { window.AndroidNativeSS && window.AndroidNativeSS.applySettings(); } catch(e) {}
        })();
    """.trimIndent()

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

        val bridge = ScreensaverNativeBridge(
            weather = weather,
            infoBar = infoBar,
            onLayoutMetrics = { tickerH, viewH, showTicker ->
                mainHandler.post {
                    val rootH = hostView?.height?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
                    val targetBottom = if (showTicker && tickerH > 1f) {
                        val sy = if (viewH > 1f) rootH.toFloat() / viewH else resources.displayMetrics.density
                        // Sit flush right above WebView ticker bar (0dp gap = exact original CSS bottom-chrome flex stack)
                        (tickerH * sy).roundToInt().coerceAtLeast(0)
                    } else {
                        0
                    }
                    updateInfoBarAnchor(targetBottom)
                }
            }
        )

        val viewHost = ScreensaverViewHost(
            context = this,
            onRequestExit = { finish() },
            onPageStarted = { wv ->
                try { wv?.evaluateJavascript(hideDuplicateCssJs, null) } catch (_: Throwable) { }
            },
            onPageLoaded = {
                try {
                    val wv = webViewRef ?: (hostView as? FrameLayout)?.getChildAt(0) as? WebView
                    wv?.evaluateJavascript(pollNativeSsJs, null)
                } catch (_: Throwable) { }
            },
            extraInterfaces = mapOf("AndroidNativeSS" to bridge)
        )
        host = viewHost
        val wv = viewHost.createView() as WebView
        webViewRef = wv

        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        root.addView(wv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Pin strictly to top-left (Gravity.LEFT works identically on RTL Arabic Android TVs!)
        root.addView(
            weather.view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = dp(14)
                topMargin = dp(16)
            }
        )

        val initBottom = fallbackBottomPx()
        lastTickerBottomPx = initBottom
        root.addView(
            infoBar.view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = initBottom
            }
        )

        val z = dpF(24f)
        weather.view.elevation = z
        weather.view.translationZ = z
        infoBar.view.elevation = z
        infoBar.view.translationZ = z
        weather.view.bringToFront()
        infoBar.view.bringToFront()

        hostView = root
        setContentView(root)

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

    private fun fallbackBottomPx(): Int {
        val sp = SettingsStore.prefs(this)
        val showTicker = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWTICKERBAR, true)
        if (!showTicker) return 0
        val tScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_TICKERSCALE, 1.0f).coerceIn(0.8f, 1.3f)
        return dp((50f * tScale).roundToInt().coerceAtLeast(34))
    }

    private fun updateInfoBarAnchor(bottomPx: Int) {
        val bar = nativeInfoBar?.view ?: return
        val clamped = bottomPx.coerceAtLeast(0)
        if (kotlin.math.abs(clamped - lastTickerBottomPx) <= 1) return
        lastTickerBottomPx = clamped
        val lp = bar.layoutParams as? FrameLayout.LayoutParams ?: return
        lp.bottomMargin = clamped
        bar.layoutParams = lp
        bar.requestLayout()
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
        try { nativeWeather?.destroy() } catch (_: Throwable) { }
        host?.destroy()
        webViewRef = null
        hostView = null
        host = null
        nativeWeather = null
        nativeInfoBar = null
        super.onDetachedFromWindow()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density
}
