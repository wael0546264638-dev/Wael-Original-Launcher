package com.wael.tvlauncher.screensaver

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject

/**
 * Unified WebView-based Screensaver host matching 100% of the Home experience (?dream=1).
 */
class ScreensaverViewHost(
    private val context: Context,
    private val onRequestExit: () -> Unit,
    private val onSetScreenBright: ((Boolean) -> Unit)? = null
) {
    private var webView: WebView? = null

    fun createView(): View {
        val prefs = SettingsStore.prefs(context)
        val screenDim = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_SCREENSAVERSLEEPTIMEOUT, 0)
        try { onSetScreenBright?.invoke(screenDim > 0) } catch (_: Throwable) { }

        val wv = WebView(context)
        webView = wv
        wv.setBackgroundColor(Color.rgb(11, 15, 23))
        wv.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        wv.isFocusable = true
        wv.isFocusableInTouchMode = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            wv.setDefaultFocusHighlightEnabled(false)
        }

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .addPathHandler("/local-wp/") { path ->
                val f = SettingsStore.resolveLocalWallpaperFile(context, path)
                if (f != null) {
                    try {
                        WebResourceResponse(
                            SettingsStore.mimeForImageFile(f),
                            null,
                            java.io.FileInputStream(f)
                        )
                    } catch (_: Throwable) {
                        null
                    }
                } else null
            }
            .build()

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            defaultTextEncodingName = "UTF-8"
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportMultipleWindows(false)
        }

        wv.webChromeClient = WebChromeClient()
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                assetLoader.shouldInterceptRequest(request.url)
        }

        wv.addJavascriptInterface(ScreensaverSettingsBridge(context), "AndroidSettings")
        wv.loadUrl("https://appassets.androidplatform.net/assets/www/index.html?dream=1")
        return wv
    }

    fun destroy() {
        try {
            webView?.let { wv ->
                wv.stopLoading()
                wv.removeJavascriptInterface("AndroidSettings")
                (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                wv.destroy()
            }
        } catch (_: Throwable) { }
        webView = null
    }
}

class ScreensaverSettingsBridge(private val context: Context) {
    @JavascriptInterface
    fun getPrefs(): String {
        return try {
            val sp = SettingsStore.prefs(context)
            val webJson = sp.getString("__web_prefs_json", "") ?: ""
            val obj = try {
                if (webJson.trim().startsWith("{")) JSONObject(webJson) else JSONObject()
            } catch (_: Throwable) {
                JSONObject()
            }
            for ((k, v) in sp.all) {
                if (v == null || k == "__web_prefs_json") continue
                when (v) {
                    is Boolean, is Int, is Long, is Float, is Double -> obj.put(k, v)
                    is String -> {
                        val t = v.trim()
                        if (t.startsWith("{")) {
                            try { obj.put(k, JSONObject(t)) } catch (_: Throwable) { obj.put(k, v) }
                        } else if (t.startsWith("[")) {
                            try { obj.put(k, org.json.JSONArray(t)) } catch (_: Throwable) { obj.put(k, v) }
                        } else {
                            obj.put(k, v)
                        }
                    }
                }
            }
            obj.toString()
        } catch (_: Throwable) {
            "{}"
        }
    }
}
