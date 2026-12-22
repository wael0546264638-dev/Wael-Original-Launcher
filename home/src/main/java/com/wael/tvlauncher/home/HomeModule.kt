package com.wael.tvlauncher.home

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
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
        onWeatherRect: (String) -> Unit = {},
        onAccentColor: (String) -> Unit = {},
        onOpenDetail: (String) -> Unit = {},
        onPanelChanged: (String) -> Unit = {},
        onBottomChromeHeight: (Int, Int) -> Unit = { _, _ -> },
        onRenderGone: (WebView?) -> Unit = {},
        onPageLoaded: () -> Unit = {},
        extraInterfaces: Map<String, Any> = emptyMap()
    ): WebView {
        val webView = WebView(context)
        // Transparent WebView: the host gradient shows until the first real page frame paints.
        webView.setBackgroundColor(Color.TRANSPARENT)
        // Keep the default layer type: forcing LAYER_TYPE_HARDWARE on the whole
        // display WebView caused a black frame while the layer was re-created.

        // Never steal focus from the native Android UI.
        webView.isFocusable = false
        webView.isFocusableInTouchMode = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.setDefaultFocusHighlightEnabled(false)
        }

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .addPathHandler("/local-wp/") { path ->
                val f = com.wael.tvlauncher.shared.SettingsStore.resolveLocalWallpaperFile(context, path)
                if (f != null) {
                    try {
                        WebResourceResponse(
                            com.wael.tvlauncher.shared.SettingsStore.mimeForImageFile(f),
                            null,
                            java.io.FileInputStream(f)
                        )
                    } catch (_: Throwable) {
                        null
                    }
                } else null
            }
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
            defaultTextEncodingName = "UTF-8"
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportMultipleWindows(false)
        }

        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                assetLoader.shouldInterceptRequest(request.url)

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                try {
                    onPageLoaded.invoke()
                } catch (_: Throwable) {
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                // Do not let the launcher crash when the WebView renderer dies;
                // the host recreates a fresh WebView instead.
                try {
                    onRenderGone.invoke(view)
                } catch (_: Throwable) {
                }
                return true
            }
        }

        webView.addJavascriptInterface(
            HomeBridge(onCardRect, onAdhkarRect, onWeatherRect, onAccentColor, onOpenDetail, onPanelChanged, onBottomChromeHeight),
            "AndroidHome"
        )
        for ((name, iface) in extraInterfaces) {
            webView.addJavascriptInterface(iface, name)
        }
        return webView
    }
}

/** Bidirectional bridge between the passive WebView and Android. */
class HomeBridge(
    private val onCardRect: (String) -> Unit,
    private val onAdhkarRect: (String) -> Unit,
    private val onWeatherRect: (String) -> Unit = {},
    private val onAccentColor: (String) -> Unit = {},
    private val onOpenDetail: (String) -> Unit = {},
    private val onPanelChanged: (String) -> Unit = {},
    private val onBottomChromeHeight: (Int, Int) -> Unit = { _, _ -> }
) {
    @JavascriptInterface
    fun onCardRect(json: String) {
        try { onCardRect.invoke(json) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun onAdhkarRect(json: String) {
        try { onAdhkarRect.invoke(json) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun onWeatherRect(json: String) {
        try { onWeatherRect.invoke(json) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun onAccentColor(rgb: String) {
        try { onAccentColor.invoke(rgb) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun openDetail(panel: String) {
        try { onOpenDetail.invoke(panel) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun onPanelChanged(panel: String) {
        try { onPanelChanged.invoke(panel) } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun onBottomChromeHeight(chromeHeightPx: Int, viewHeightPx: Int) {
        try { onBottomChromeHeight.invoke(chromeHeightPx, viewHeightPx) } catch (_: Throwable) { }
    }
}