package com.wael.tvlauncher.screensaver

import android.webkit.JavascriptInterface

class ScreensaverNativeBridge(
    private val weather: NativeScreensaverWeather,
    private val infoBar: NativeScreensaverInfoBar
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
    fun applySettings() {
        weather.applySettings()
        infoBar.applySettings()
    }
}
"