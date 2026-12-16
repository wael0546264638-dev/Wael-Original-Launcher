package com.wael.tvlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.wael.tvlauncher.bridge.AdhanBridge
import com.wael.tvlauncher.bridge.SettingsBridge
import com.wael.tvlauncher.bridge.SystemBridge
import com.wael.tvlauncher.shared.SettingsStore

abstract class WebModalActivity : Activity() {
    protected lateinit var webView: WebView
    protected abstract val modalParam: String

    private var accentColor: Int = Color.rgb(56, 189, 248)

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)
        accentColor = intent.getIntExtra("accentColor", accentColor)
        window.decorView.setBackgroundColor(Color.BLACK)

        webView = WebView(this)
        webView.setBackgroundColor(Color.BLACK)
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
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
            setSupportMultipleWindows(false)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.setDefaultFocusHighlightEnabled(false)
        }

        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                assetLoader.shouldInterceptRequest(request.url)
        }

        webView.addJavascriptInterface(SettingsBridge(this), "AndroidSettings")
        webView.addJavascriptInterface(SystemBridge(this), "AndroidTV")
        webView.addJavascriptInterface(AdhanBridge(this), "AdhanTV")

        val modal = intent.getStringExtra("modal") ?: modalParam
        val accentParam = "${Color.red(accentColor)},${Color.green(accentColor)},${Color.blue(accentColor)}"
        val onboardingExtra = if (modal == "onboarding") "&onboarding=1" else ""
        val url = "https://appassets.androidplatform.net/assets/www/index.html?modal=$modal&accent=$accentParam$onboardingExtra"
        webView.loadUrl(url)
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
        webView.requestFocus()
        setContentView(webView)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SystemBridge.REQ_LOCATION_PERM) {
            val granted = grantResults.any { it == PackageManager.PERMISSION_GRANTED }
            val permanentlyDenied = if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
                    !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
            } else false
            webView.evaluateJavascript(
                "(function(){try{if(window.__tvLocationPermissionResult)window.__tvLocationPermissionResult($granted,$permanentlyDenied);}catch(e){}})();",
                null
            )
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                webView.evaluateJavascript(
                    "(function(){try{var c=window.__tvBack?window.__tvBack():false;var ov=document.getElementById('modal-overlay');return (!ov||ov.hidden)?'closed':'open';}catch(e){return 'closed';}})();"
                ) { res ->
                    if (res == null || res.contains("closed")) {
                        finish()
                    }
                }
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Handled via dispatchKeyEvent")
    override fun onBackPressed() {
        webView.evaluateJavascript(
            "(function(){try{if(window.__tvBack)window.__tvBack();}catch(e){}})();", null
        )
    }

    override fun onDestroy() {
        try {
            sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(packageName))
        } catch (_: Throwable) {
        }
        try {
            webView.removeJavascriptInterface("AndroidSettings")
            webView.removeJavascriptInterface("AndroidTV")
            webView.removeJavascriptInterface("AdhanTV")
            webView.destroy()
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    companion object {
        fun launchSettings(context: Context, accentColor: Int) {
            context.startActivity(
                Intent(context, SettingsActivity::class.java).putExtra("accentColor", accentColor)
            )
        }
    }
}
