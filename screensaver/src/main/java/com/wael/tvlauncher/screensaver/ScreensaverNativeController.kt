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

    private var dataReady: Boolean = true
    private var wallpaperUnderlay: ImageView? = null
    private var lastWallpaperKey: String = ""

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
            if (w > 1f && h > 1f) SettingsStore.saveNativeAdhkarRect(context, l, t, w, h, vh)
            handler.post {
                val changed = kotlin.math.abs(adhkarLeftCss - l) >= 1f ||
                    kotlin.math.abs(adhkarTopCss - t) >= 1f ||
                    kotlin.math.abs(adhkarViewHeightCss - vh) >= 1f ||
                    !hasAdhkarRect
                adhkarLeftCss = l
                adhkarTopCss = t
                adhkarWidthCss = w
                adhkarHeightCss = h
                adhkarViewHeightCss = vh
                hasAdhkarRect = w > 1f && h > 1f
                if (changed) layoutAdhkar()
            }
        },
        onSettingsApplied = { handler.post { applySettings() } }
    )

    private var attachedWebView: WebView? = null

    fun createRoot(webView: WebView): FrameLayout {
        attachedWebView = webView
        root.removeAllViews()

        // Immediate native wallpaper underlay directly behind the transparent WebView (zero black flash).
        lastWallpaperKey = SettingsStore.getActiveWallpaperCacheKey(context)
        val wpView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            isFocusable = false
            isClickable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            try {
                SettingsStore.loadWallpaperUnderlayBitmap(context)?.let { setImageBitmap(it) }
            } catch (_: Throwable) { }
        }
        wallpaperUnderlay = wpView
        root.addView(
            wpView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // Hydrate ALL 4 native overlays synchronously from local cache (0ms simultaneous frame-0 display).
        hydrateFromLocalCache()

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

        // Adhkar capsule: pinned to cached web slot immediately at frame 0 if available.
        root.addView(
            adhkar.view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = dp(100)
                topMargin = dp(400)
            }
        )
        if (hasAdhkarRect) layoutAdhkar() else adhkar.view.visibility = View.INVISIBLE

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

    private fun hydrateFromLocalCache() {
        try {
            val snap = SettingsStore.loadNativeOverlaySnapshot(context)
            if (snap.accentRgb != 0 && SettingsStore.getStringSafely(prefs, SettingsStore.KEY_THEMECOLORMODE, "adaptive") == "adaptive") {
                weather.setAccentColor(snap.accentRgb)
                adhkar.setAccentColor(snap.accentRgb)
                infoBar.setAccentColor(snap.accentRgb)
                ticker.setAccentColor(snap.accentRgb)
            }
            if (snap.weatherTemp.isNotBlank()) {
                weather.hydrateNow(snap.weatherTemp, snap.weatherCond, snap.weatherSub, snap.weatherIcon)
            }
            if (snap.adhkarTitle.isNotBlank()) {
                adhkar.hydrateNow(snap.adhkarTitle, snap.adhkarMeta)
            }
            if (snap.hasAdhkarRect) {
                adhkarLeftCss = snap.adhkarLeftCss
                adhkarTopCss = snap.adhkarTopCss
                adhkarWidthCss = snap.adhkarWidthCss
                adhkarHeightCss = snap.adhkarHeightCss
                adhkarViewHeightCss = snap.adhkarViewHeightCss
                hasAdhkarRect = true
            }
            val infoJson = snap.ssInfoJson.ifBlank { snap.compactJson }
            if (infoJson.length > 2) {
                infoBar.hydrateItemsNow(infoJson)
            }
            if (snap.tickerJson.length > 2) {
                ticker.hydrateTickerNow(snap.tickerJson)
            }
        } catch (_: Throwable) { }
    }

    /** Called once the web page is loaded (overlays are already visible at 0ms from cache). */
    fun markReady() {
        dataReady = true
        applyOverlayVisibility()
    }

    private fun applyOverlayVisibility() {
        val showTicker = ticker.visibleHeightPx() > 0
        val showInfo = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_SCREENSAVERSHOWINFOBAR, true)
        if (weather.view.visibility != View.VISIBLE) weather.view.visibility = View.VISIBLE
        val wantAdhkar = if (hasAdhkarRect) View.VISIBLE else View.INVISIBLE
        if (adhkar.view.visibility != wantAdhkar) adhkar.view.visibility = wantAdhkar
        val wantInfo = if (showInfo) View.VISIBLE else View.GONE
        if (infoBar.view.visibility != wantInfo) infoBar.view.visibility = wantInfo
        val wantTicker = if (showTicker) View.VISIBLE else View.GONE
        if (ticker.view.visibility != wantTicker) ticker.view.visibility = wantTicker
    }

    fun applySettings() {
        val wpKey = SettingsStore.getActiveWallpaperCacheKey(context)
        if (wpKey != lastWallpaperKey) {
            lastWallpaperKey = wpKey
            Thread {
                try {
                    val bmp = SettingsStore.loadWallpaperUnderlayBitmap(context)
                    if (bmp != null) handler.post { wallpaperUnderlay?.setImageBitmap(bmp) }
                } catch (_: Throwable) { }
            }.start()
        }
        weather.applySettings()
        adhkar.applySettings()
        infoBar.applySettings()
        ticker.applySettings()
        refreshLayout()
        updateDriftState()
        applyOverlayVisibility()
    }

    private fun refreshLayout() {
        val tickerH = ticker.visibleHeightPx()
        (ticker.view.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            val desiredH = if (tickerH > 0) tickerH else dp(1)
            if (lp.height != desiredH || lp.bottomMargin != 0) {
                lp.height = desiredH
                lp.bottomMargin = 0
                lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ticker.view.layoutParams = lp
                ticker.view.requestLayout()
            }
        }
        (infoBar.view.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            if (lp.bottomMargin != tickerH) {
                lp.bottomMargin = tickerH
                lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                infoBar.view.layoutParams = lp
                infoBar.view.requestLayout()
            }
        }
        layoutAdhkar()
        applyOverlayVisibility()
    }

    private fun layoutAdhkar() {
        val lp = adhkar.view.layoutParams as? FrameLayout.LayoutParams ?: return
        if (!hasAdhkarRect) {
            if (adhkar.view.visibility != View.INVISIBLE) adhkar.view.visibility = View.INVISIBLE
            return
        }
        val rootH = root.height.takeIf { it > 0 } ?: context.resources.displayMetrics.heightPixels
        val scale = if (adhkarViewHeightCss > 1f) rootH.toFloat() / adhkarViewHeightCss else context.resources.displayMetrics.density
        val nextLeft = (adhkarLeftCss * scale).toInt().coerceAtLeast(0)
        val nextTop = (adhkarTopCss * scale).toInt().coerceAtLeast(0)
        if (lp.leftMargin != nextLeft || lp.topMargin != nextTop || lp.gravity != (Gravity.TOP or Gravity.LEFT)) {
            lp.gravity = Gravity.TOP or Gravity.LEFT
            lp.leftMargin = nextLeft
            lp.topMargin = nextTop
            adhkar.view.layoutParams = lp
            adhkar.view.requestLayout()
        }
        if (adhkar.view.visibility != View.VISIBLE) adhkar.view.visibility = View.VISIBLE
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
              var _ls = window.__ssLastNat || (window.__ssLastNat = {});
              function pushSsData() {
                var b = window.AndroidNativeSS;
                if (!b) return;
                try {
                  var t = document.getElementById('top-weather-temp') || document.getElementById('ss-weather-temp');
                  var c = document.getElementById('top-weather-cond') || document.getElementById('ss-weather-cond');
                  var sub = document.getElementById('top-weather-sub') || document.getElementById('ss-weather-sub');
                  var ic = document.getElementById('top-weather-icon') || document.getElementById('ss-weather-icon');
                  if (t && b.updateWeather) {
                    var wt = (t.textContent || '').trim();
                    var wc = c ? (c.textContent || '').trim() : '';
                    var ws = sub ? (sub.textContent || '').trim() : '';
                    var wi = ic ? (ic.innerHTML || '') : '';
                    var wKey = wt + '|' + wc + '|' + ws + '|' + wi.length;
                    if (wKey !== _ls.w && wt) { _ls.w = wKey; b.updateWeather(wt, wc, ws, wi); }
                  }
                } catch(e) {}
                try {
                  if (b.updateAdhkar) {
                    var al = txt('adhkar-label'), am = txt('adhkar-meta');
                    var aKey = al + '|' + am;
                    if (aKey !== _ls.a && al) { _ls.a = aKey; b.updateAdhkar(al, am); }
                  }
                } catch(e) {}
                try {
                  var ael = document.getElementById('btn-adhkar');
                  if (ael && b.updateAdhkarRect) {
                    var r = ael.getBoundingClientRect();
                    var vh = window.innerHeight || document.documentElement.clientHeight || 0;
                    var rKey = Math.round(r.left) + '|' + Math.round(r.top) + '|' + Math.round(r.width) + '|' + vh;
                    if (r.width > 1 && rKey !== _ls.r) { _ls.r = rKey; b.updateAdhkarRect(r.left, r.top, r.width, r.height, vh); }
                  }
                } catch(e) {}
                try {
                  var nodes = [].slice.call(document.querySelectorAll('#compact-info-bar .compact-info-item'));
                  if (nodes.length && b.updateInfoBar) {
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
                    var iJson = JSON.stringify(rich);
                    if (iJson !== _ls.i) { _ls.i = iJson; b.updateInfoBar(iJson); }
                  }
                } catch(e) {}
                try {
                  var grp = document.querySelector('#ticker-track .ticker-group');
                  var tnodes = grp ? [].slice.call(grp.querySelectorAll('.ticker-item')) : [];
                  if (tnodes.length && b.updateTicker) {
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
                    var tJson = JSON.stringify(tcells);
                    if (tJson !== _ls.t) { _ls.t = tJson; b.updateTicker(tJson); }
                  }
                } catch(e) {}
                try {
                  var acc = getComputedStyle(document.documentElement).getPropertyValue('--accent-rgb') || '';
                  if (acc && acc !== _ls.acc) {
                    var ap = acc.split(',').map(function(x){ return parseInt(x.trim(), 10); });
                    if (ap.length === 3 && !isNaN(ap[0]) && b.updateAccent) {
                      _ls.acc = acc;
                      b.updateAccent(ap[0], ap[1], ap[2]);
                    }
                  }
                } catch(e) {}
              }
              pushSsData();
              setTimeout(pushSsData, 250);
              setTimeout(pushSsData, 900);
              if (!window.__ssNativePoll) {
                window.__ssNativePoll = setInterval(pushSsData, 2500);
              }
            })();
        """.trimIndent()
    }
}
