package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import com.wael.tvlauncher.home.HomeModule
import com.wael.tvlauncher.shared.SettingsStore

class MainActivity : Activity() {
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)

        window.decorView.setBackgroundColor(Color.BLACK)

        webView = HomeModule.createWebView(this)
        setContentView(webView)

        // Load the passive home display from the shared module assets.
        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }

    override fun onResume() {
        super.onResume()
        // Keep the WebView passive: do not request focus.
    }
}
