package com.wael.tvlauncher.screensaver

import android.graphics.Color
import android.webkit.JavascriptInterface

class ScreensaverNativeBridge(
    private val weather: NativeScreensaverWeather,
    private val infoBar: NativeScreensaverInfoBar,
    private val onLayoutMetrics: (Float, Float, Boolean) -> Unit = { _, _, _ -> }
) {
    @JavascriptInterface
    fun updateWeather(temp: String?, cond: String?, sub: String?, icon: String?) {
        weather.updateWeather(temp ?: "", cond ?: "", sub ?: "", icon ?: "")
    }

    @JavascriptInterface
    fun updateInfoBar(jsonArrayString: String?) {
        infoBar.updateItems(jsonArrayString)
    }

    @JavascriptInterface
    fun updateAccent(r: Int, g: Int, b: Int) {
        val color = Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        weather.setAccentColor(color)
        infoBar.setAccentColor(color)
    }

    @JavascriptInterface
    fun updateLayoutMetrics(tickerHeightCssPx: Float, viewHeightCssPx: Float, showTicker: Boolean) {
        try {
            onLayoutMetrics.invoke(tickerHeightCssPx, viewHeightCssPx, showTicker)
        } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun applySettings() {
        weather.applySettings()
        infoBar.applySettings()
    }
}
