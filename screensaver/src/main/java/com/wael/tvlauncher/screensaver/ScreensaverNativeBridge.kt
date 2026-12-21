package com.wael.tvlauncher.screensaver

import android.graphics.Color
import android.webkit.JavascriptInterface

class ScreensaverNativeBridge(
    private val weather: NativeScreensaverWeather,
    private val infoBar: NativeScreensaverInfoBar,
    private val adhkar: NativeScreensaverAdhkar,
    private val ticker: NativeScreensaverTicker,
    private val onAdhkarRect: (left: Float, top: Float, width: Float, height: Float, viewHeight: Float) -> Unit = { _, _, _, _, _ -> },
    private val onSettingsApplied: () -> Unit = {}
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
    fun updateAdhkar(title: String?, meta: String?) {
        adhkar.updateAdhkar(title ?: "", meta ?: "")
    }

    @JavascriptInterface
    fun updateAdhkarRect(left: Float, top: Float, width: Float, height: Float, viewHeight: Float) {
        try {
            onAdhkarRect(left, top, width, height, viewHeight)
        } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun updateTicker(jsonArrayString: String?) {
        ticker.updateTickerJson(jsonArrayString)
    }

    @JavascriptInterface
    fun updateAccent(r: Int, g: Int, b: Int) {
        val color = Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        weather.setAccentColor(color)
        infoBar.setAccentColor(color)
        adhkar.setAccentColor(color)
        ticker.setAccentColor(color)
    }

    @JavascriptInterface
    fun updateLayoutMetrics(tickerHeightCssPx: Float, viewHeightCssPx: Float, showTicker: Boolean) {
        // Layout is owned natively; re-apply settings so the anchor stays correct.
        try { onSettingsApplied.invoke() } catch (_: Throwable) { }
    }

    @JavascriptInterface
    fun applySettings() {
        weather.applySettings()
        infoBar.applySettings()
        adhkar.applySettings()
        ticker.applySettings()
        try { onSettingsApplied.invoke() } catch (_: Throwable) { }
    }
}
