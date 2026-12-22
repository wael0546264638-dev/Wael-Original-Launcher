package com.wael.tvlauncher.screensaver

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageView
import com.wael.tvlauncher.shared.SettingsStore

/**
 * Shared native overlay controller for the screensaver (DreamService + PreviewActivity).
 * Renders weather, adhkar, info bar and ticker natively, hides the converted web copies,
 * feeds data from the WebView every 800ms, and applies OLED drift to the weather capsule.
 */
class ScreensaverNativeController(private val context: Context) {

    val root: FrameLayout = FrameLayout(context).apply {
        // Subtle dark gradient instead of pure black while the WebView paints its first frame.
        background = GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(Color.rgb(10, 14, 24), Color.rgb(22, 32, 54))
        )
        clipChildren = false
        clipToPadding = false
    }

    private var dataReady: Boolean = false
    private var wallpaperUnderlay: ImageView? = null

    val weather = NativeScreensaverWeather(context)
    val adhkar = NativeScreensaverAdhkar(context)
    val infoBar = NativeScreensaverInfoBar(context)
    val ticker = NativeScreensaverTicker(context)

    private val handler = Handler(Looper.getMainLooper())
    private val prefs get() = SettingsStore.prefs(context)

    private var adhkarLeftCss: Float = 0f
    private var adhkarTopCss: Float = 0f
    private var adhkarWidthCss: Float = 0f
    private var adhkarHeightCss: Float = 0f
    private var adhkarViewHeightCss: Float = 0f
    private var hasAdhkarRect: Boolean = false

    private var oledStep = 0
    private var driftX = 0f
    private var driftY = 0f
    private val oledSteps = arrayOf(2 to 0, 2 to 2, 0 to 2, -2 to 2, -2 to 0, -2 to -2, 0 to -2, 2 to -2)

    private val driftRunnable = object : Runnable {
        override fun run() {
            val enabled = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)
            if (enabled) {
                val st = oledSteps[oledStep % oledSteps.size]
                oledStep += 1
                driftX = dpF(st.first.toFloat())
                driftY = dpF(st.second.toFloat())
            } else {
                driftX = 0f
                driftY = 0f
            }
            applyDrift()
            handler.postDelayed(this, 180_000L)
        }
    }

    val bridge = ScreensaverNativeBridge(
        weather = weather,
        infoBar = infoBar,
        adhkar = adhkar,
        ticker = ticker,
        onAdhkarRect = { l, t, w, h, vh ->
            handler.post {
                adhkarLeftCss = l
                adhkarTopCss = t
                adhkarWidthCss = w
                adhkarHeightCss = h
                adhkarViewHeightCss = vh
                hasAdhkarRect = w > 1f && h > 1f
                layoutAdhkar()
            }
        },
        onSettingsApplied = { handler.post { applySettings() } }
    )

    private var attachedWebView: WebView? = null

    fun createRoot(webView: WebView): FrameLayout {
        attachedWebView = webView
        root.removeAllViews()

        // Immediate native wallpaper underlay directly behind the transparent WebView (zero black flash).
        val wpView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            isFocusable = false
            isClickable = false
            isImportantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            try {
                SettingsStore.loadWallpaperUnderlayBitmap(context)?.let { setImageBitmap(it) }
            } catch (_: Throwable) { }
        }
        wallpaperUnderlay = wpView
        root.addView(
            wpView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        root.addView(
            webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // Weather capsule: exact web position top:10px left:14px.
        root.addView(
            weather.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = dp(14)
                topMargin = dp(10)
            }
        )

        // Adhkar capsule: pinned to the original web slot (measured from the WebView).
        root.addView(
            adhkar.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = dp(100)
                topMargin = dp(400)
            }
        )
        adhkar.view.visibility = View.INVISIBLE

        // Info bar sits flush above the native ticker.
        val tickerH = ticker.visibleHeightPx()
        root.addView(
            infoBar.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = tickerH
            }
        )

        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> layoutAdhkar() }

        root.addView(
            ticker.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, if (tickerH > 0) tickerH else dp(1)).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = 0
            }
        )

        // No elevation on the bottom bars: keeps the info bar flush on the ticker (0dp gap).
        weather.view.elevation = 0f
        weather.view.translationZ = 0f
        adhkar.view.elevation = 0f
        adhkar.view.translationZ = 0f
        infoBar.view.elevation = 0f
        infoBar.view.translationZ = 0f
        ticker.view.elevation = 0f
        ticker.view.translationZ = 0f
        weather.view.bringToFront()
        infoBar.view.bringToFront()
        ticker.view.bringToFront()

        applySettings()
        startDrift()
        return root
    }

    /** Called once the web page is loaded and the first poll pushed live data. */
    fun markReady() {
        dataReady = true
        // Give the first poll a moment to push live data before revealing the overlays.
        handler.postDelayed({ applySettings() }, 150L)
    }

    private fun applyOverlayVisibility() {
        val showTicker = ticker.visibleHeightPx() > 0
        val showInfo = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        weather.view.visibility = if (dataReady) View.VISIBLE else View.INVISIBLE
        adhkar.view.visibility = if (dataReady && hasAdhkarRect) View.VISIBLE else View.INVISIBLE
        infoBar.view.visibility = when {
            !showInfo -> View.GONE
            dataReady -> View.VISIBLE
            else -> View.INVISIBLE
        }
        ticker.view.visibility = when {
            !showTicker -> View.GONE
            dataReady -> View.VISIBLE
            else -> View.INVISIBLE
        }
    }

    fun applySettings() {
        try {
            SettingsStore.loadWallpaperUnderlayBitmap(context)?.let { bmp ->
                wallpaperUnderlay?.setImageBitmap(bmp)
            }
        } catch (_: Throwable) { }
        weather.applySettings()
        adhkar.applySettings()
        infoBar.applySettings()
        ticker.applySettings()
        refreshLayout()
        updateDriftState()
        handler.post { applyOverlayVisibility() }
    }

    private fun refreshLayout() {
        val tickerH = ticker.visibleHeightPx()
        (ticker.view.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            lp.height = if (tickerH > 0) tickerH else dp(1)
            lp.bottomMargin = 0
            lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ticker.view.layoutParams = lp
            ticker.view.requestLayout()
        }
        (infoBar.view.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            lp.bottomMargin = tickerH
            lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            infoBar.view.layoutParams = lp
            infoBar.view.requestLayout()
        }
        layoutAdhkar()
        handler.post { applyOverlayVisibility() }
    }

    private fun layoutAdhkar() {
        val lp = adhkar.view.layoutParams as? FrameLayout.LayoutParams ?: return
        if (!hasAdhkarRect) {
            adhkar.view.visibility = View.INVISIBLE
            return
        }
        val rootH = root.height.takeIf { it > 0 } ?: context.resources.displayMetrics.heightPixels
        val scale = if (adhkarViewHeightCss > 1f) rootH.toFloat() / adhkarViewHeightCss else context.resources.displayMetrics.density
        lp.gravity = Gravity.TOP or Gravity.LEFT
        lp.leftMargin = (adhkarLeftCss * scale).toInt().coerceAtLeast(0)
        lp.topMargin = (adhkarTopCss * scale).toInt().coerceAtLeast(0)
        adhkar.view.layoutParams = lp
        adhkar.view.visibility = if (dataReady) View.VISIBLE else View.INVISIBLE
        adhkar.view.requestLayout()
    }

    private fun updateDriftState() {
        val enabled = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVEROLEDPROTECTION, true)
        if (!enabled) {
            driftX = 0f
            driftY = 0f
            applyDrift()
        }
    }

    private fun applyDrift() {
        weather.view.animate()
            .translationX(driftX)
            .translationY(driftY)
            .setDuration(1200L)
            .start()
    }

    private fun startDrift() {
        handler.removeCallbacks(driftRunnable)
        handler.postDelayed(driftRunnable, 180_000L)
    }

    fun injectHideCss(wv: WebView?) {
        try { wv?.evaluateJavascript(HIDE_CSS_JS, null) } catch (_: Throwable) { }
    }

    fun injectPoll(wv: WebView?) {
        try { wv?.evaluateJavascript(POLL_JS, null) } catch (_: Throwable) { }
    }

    fun destroy() {
        handler.removeCallbacks(driftRunnable)
        handler.removeCallbacksAndMessages(null)
        try { weather.destroy() } catch (_: Throwable) { }
        try { adhkar.destroy() } catch (_: Throwable) { }
        try { ticker.destroy() } catch (_: Throwable) { }
        attachedWebView = null
        root.removeAllViews()
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density

    companion object {
        private val HIDE_CSS_JS = """
            (function(){
              try {
                if (!document.getElementById('native-ss-hide-style')) {
                  var s = document.createElement('style');
                  s.id = 'native-ss-hide-style';
                  s.textContent = '.ss-weather,#btn-weather,.adhkar-pill,.compact-info-bar,#compact-info-bar,.ticker-bar,#screensaver-overlay,#screensaver-bottom-ambient{visibility:hidden!important;opacity:0!important;pointer-events:none!important}#screensaver-overlay,#screensaver-bottom-ambient{display:none!important}html,body,.wallpaper-stage{background:transparent!important}';
                  (document.head || document.documentElement).appendChild(s);
                }
              } catch(e) {}
            })();
        """.trimIndent()

        private val POLL_JS = """
            (function(){
              try {
                if (!document.getElementById('native-ss-hide-style')) {
                  var s = document.createElement('style');
                  s.id = 'native-ss-hide-style';
                  s.textContent = '.ss-weather,#btn-weather,.adhkar-pill,.compact-info-bar,#compact-info-bar,.ticker-bar,#screensaver-overlay,#screensaver-bottom-ambient{visibility:hidden!important;opacity:0!important;pointer-events:none!important}#screensaver-overlay,#screensaver-bottom-ambient{display:none!important}html,body,.wallpaper-stage{background:transparent!important}';
                  (document.head || document.documentElement).appendChild(s);
                }
              } catch(e) {}
              function txt(id) {
                var el = document.getElementById(id);
                return el ? (el.textContent || '').trim() : '';
              }
              function pushSsData() {
                var b = window.AndroidNativeSS;
                if (!b) return;
                try {
                  var t = document.getElementById('top-weather-temp') || document.getElementById('ss-weather-temp');
                  var c = document.getElementById('top-weather-cond') || document.getElementById('ss-weather-cond');
                  var sub = document.getElementById('top-weather-sub') || document.getElementById('ss-weather-sub');
                  var ic = document.getElementById('top-weather-icon') || document.getElementById('ss-weather-icon');
                  if (t && b.updateWeather) {
                    b.updateWeather(
                      (t.textContent || '').trim(),
                      c ? (c.textContent || '').trim() : '',
                      sub ? (sub.textContent || '').trim() : '',
                      ic ? (ic.innerHTML || '') : ''
                    );
                  }
                } catch(e) {}
                try {
                  if (b.updateAdhkar) {
                    b.updateAdhkar(txt('adhkar-label'), txt('adhkar-meta'));
                  }
                } catch(e) {}
                try {
                  var ael = document.getElementById('btn-adhkar');
                  if (ael && b.updateAdhkarRect) {
                    var r = ael.getBoundingClientRect();
                    var vh = window.innerHeight || document.documentElement.clientHeight || 0;
                    b.updateAdhkarRect(r.left, r.top, r.width, r.height, vh);
                  }
                } catch(e) {}
                try {
                  var nodes = [].slice.call(document.querySelectorAll('#compact-info-bar .compact-info-item'));
                  var rich = nodes.map(function(e){
                    var slotType = e.getAttribute('data-slot-type') || '';
                    if (!slotType) {
                      if (e.id === 'info-next-prayer') slotType = 'prayer';
                      else if (e.id === 'info-occasion') slotType = 'islamicEvents';
                      else if (e.id === 'info-match') slotType = 'match';
                    }
                    var lblEl = e.querySelector('.ss-info-label');
                    var valEl = e.querySelector('.ss-info-value');
                    var subEl = e.querySelector('.ss-info-sub');
                    var lbl = lblEl ? (lblEl.textContent || '').trim() : (e.getAttribute('data-slot-label') || '');
                    var val = valEl ? (valEl.textContent || '').trim() : (e.getAttribute('data-slot-value') || '');
                    var sb  = subEl ? (subEl.textContent || '').trim() : (e.getAttribute('data-slot-sub') || '');
                    if (!val) {
                      var full = (e.textContent || '').trim();
                      var parts = full.split('·').map(function(x){ return x.trim(); }).filter(Boolean);
                      val = parts[0] || full;
                      if (!sb) sb = parts.slice(1).join(' · ');
                    }
                    return { t: slotType || 'prayer', l: lbl, v: val, s: sb };
                  });
                  if (b.updateInfoBar) b.updateInfoBar(JSON.stringify(rich));
                } catch(e) {}
                try {
                  var grp = document.querySelector('#ticker-track .ticker-group');
                  var tnodes = grp ? [].slice.call(grp.querySelectorAll('.ticker-item')) : [];
                  if (b.updateTicker) {
                    var tcells = tnodes.map(function(e){
                      var kind = e.getAttribute('data-kind') || 'text';
                      if (kind === 'market') {
                        var ch = e.children;
                        var dEl = ch[2];
                        var dTxt = (dEl && !dEl.hidden) ? (dEl.textContent || '').trim() : '';
                        var isDown = dEl && dEl.className && dEl.className.indexOf('is-down') !== -1;
                        return { k: 'market', l: ch[0] ? (ch[0].textContent || '').trim() : '', v: ch[1] ? (ch[1].textContent || '').trim() : '', d: dTxt, tr: isDown ? 'down' : 'up' };
                      } else if (kind === 'news') {
                        var ch2 = e.children;
                        return { k: 'news', b: ch2[0] ? (ch2[0].textContent || '').trim() : '', text: ch2[1] ? (ch2[1].textContent || '').trim() : '' };
                      }
                      return { k: 'text', text: (e.textContent || '').trim() };
                    });
                    b.updateTicker(JSON.stringify(tcells));
                  }
                } catch(e) {}
                try {
                  var acc = getComputedStyle(document.documentElement).getPropertyValue('--accent-rgb') || '';
                  var ap = acc.split(',').map(function(x){ return parseInt(x.trim(), 10); });
                  if (ap.length === 3 && !isNaN(ap[0]) && b.updateAccent) {
                    b.updateAccent(ap[0], ap[1], ap[2]);
                  }
                } catch(e) {}
              }
              pushSsData();
              if (!window.__ssNativePoll) {
                window.__ssNativePoll = setInterval(pushSsData, 800);
              }
            })();
        """.trimIndent()
    }
}
