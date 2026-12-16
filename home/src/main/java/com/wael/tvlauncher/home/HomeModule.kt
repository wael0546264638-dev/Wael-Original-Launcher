package com.wael.tvlauncher.home

import android.content.Context
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader

/** Passive WebView display layer for the home screen. */
object HomeModule {
    const val MODULE_NAME = "home"

    /** Create the (unfocusable) WebView that renders the passive home display. */
    fun createWebView(
        context: Context,
        onCardRect: (String) -> Unit = {},
        onAdhkarRect: (String) -> Unit = {},
        onAccentColor: (String) -> Unit = {}
    ): WebView {
        val webView = WebView(context)
        webView.setBackgroundColor(android.graphics.Color.BLACK)
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        // Never steal focus from the native Android UI.
        webView.isFocusable = false
        webView.isFocusableInTouchMode = false
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            webView.setDefaultFocusHighlightEnabled(false)
        }

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest) =
                assetLoader.shouldInterceptRequest(request.url)
        }

        webView.addJavascriptInterface(HomeBridge(onCardRect, onAdhkarRect, onAccentColor), "AndroidHome")
        return webView
    }
}

/** Bidirectional bridge between the passive WebView and Android. */
class HomeBridge(
    private val onCardRect: (String) -> Unit,
    private val onAdhkarRect: (String) -> Unit,
    private val onAccentColor: (String) -> Unit = {}
) {
    @JavascriptInterface
    fun onCardRect(json: String) {
        try { onCardRect(json) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun onAdhkarRect(json: String) {
        try { onAdhkarRect(json) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun onAccentColor(rgb: String) {
        try { onAccentColor(rgb) } catch (_: Throwable) { }
    }
}