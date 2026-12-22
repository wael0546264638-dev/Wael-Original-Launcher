package com.wael.tvlauncher.screensaver

import android.content.Context
import android.content.Intent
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
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.floor

/**
 * Unified WebView-based Screensaver host matching 100% of the Home experience (?dream=1).
 */
class ScreensaverViewHost(
    private val context: Context,
    private val onRequestExit: () -> Unit,
    private val onPageLoaded: () -> Unit = {},
    private val extraInterfaces: Map<String, Any> = emptyMap(),
    private val onPageStarted: (WebView?) -> Unit = {}
) {
    private var webView: WebView? = null
    private var pendingLoad: Boolean = false
    private var hasLoaded: Boolean = false

    fun createView(autoLoad: Boolean = true): View {
        val wv = WebView(context)
        webView = wv
        // Transparent WebView so the host gradient shows until the first real page frame,
        // and no opaque black frame ever flashes.
        wv.setBackgroundColor(Color.TRANSPARENT)
        // Keep the default layer type (same as HomeModule): forcing LAYER_TYPE_HARDWARE on
        // the whole WebView caused black frames when the layer was re-created.
        wv.isFocusable = false
        wv.isFocusableInTouchMode = false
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

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                try { onPageStarted.invoke(view) } catch (_: Throwable) { }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                try { onPageLoaded.invoke() } catch (_: Throwable) { }
            }
        }

        wv.addJavascriptInterface(ScreensaverSettingsBridge(context), "AndroidSettings")
        for ((name, iface) in extraInterfaces) {
            wv.addJavascriptInterface(iface, name)
        }
        if (autoLoad) {
            load()
        } else {
            pendingLoad = true
        }
        return wv
    }

    /** Start loading the page after the host root is attached (prevents black/ghost frames). */
    fun load() {
        if (hasLoaded) return
        val wv = webView ?: return
        pendingLoad = false
        hasLoaded = true
        wv.loadUrl("https://appassets.androidplatform.net/assets/www/index.html?dream=1")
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
            val webJson = SettingsStore.getWebPrefsJson(context)
            val obj = try {
                if (webJson.trim().startsWith("{")) JSONObject(webJson) else JSONObject()
            } catch (_: Throwable) {
                JSONObject()
            }
            // Keep the web JSON authoritative (it preserves arrays/objects and exact types),
            // and only fill keys that are missing from it (e.g. native-side updates).
            for ((k, v) in sp.all) {
                if (v == null || k.startsWith("__") || obj.has(k)) continue
                when (v) {
                    is Boolean, is Int, is Long, is Float, is Double -> obj.put(k, v)
                    is String -> {
                        val t = v.trim()
                        if (t.startsWith("{")) {
                            try { obj.put(k, JSONObject(t)) } catch (_: Throwable) { obj.put(k, v) }
                        } else if (t.startsWith("[")) {
                            try { obj.put(k, JSONArray(t)) } catch (_: Throwable) { obj.put(k, v) }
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

    @JavascriptInterface
    fun setPrefs(json: String) {
        try {
            val obj = JSONObject(json)
            val sp = SettingsStore.prefs(context)
            val edit = sp.edit()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.get(k)
                when (v) {
                    is Boolean -> edit.putBoolean(k, v)
                    is Int -> edit.putInt(k, v)
                    is Long -> {
                        if (v in Int.MIN_VALUE..Int.MAX_VALUE) edit.putInt(k, v.toInt())
                        else edit.putLong(k, v)
                    }
                    is Double -> {
                        if (v.isFinite() && v == floor(v) && v >= Int.MIN_VALUE && v <= Int.MAX_VALUE) {
                            edit.putInt(k, v.toInt())
                        } else {
                            edit.putFloat(k, v.toFloat())
                        }
                    }
                    is Float -> edit.putFloat(k, v)
                    is Number -> edit.putFloat(k, v.toFloat())
                    is JSONObject, is JSONArray -> edit.putString(k, v.toString())
                    JSONObject.NULL -> edit.remove(k)
                    is String -> edit.putString(k, v)
                    else -> edit.putString(k, v.toString())
                }
            }
            edit.commit()
            SettingsStore.putWebPrefsJson(context, json, commitSync = true)
            try { SettingsStore.savePersistentState(context) } catch (_: Throwable) { }
            try {
                context.sendBroadcast(
                    Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(context.packageName)
                )
            } catch (_: Throwable) { }
        } catch (_: Throwable) {
        }
    }
}
