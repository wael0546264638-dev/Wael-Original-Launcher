package com.wael.tvlauncher

import android.graphics.Color
import android.webkit.JavascriptInterface
import org.json.JSONArray

class NativeHomeBridge(private val views: NativeHomeViews) {
    @JavascriptInterface
    fun updateWeather(temp: String?, cond: String?, sub: String?, icon: String?) {
        views.updateWeather(temp ?: "", cond ?: "", sub ?: "", icon ?: "")
    }

    @JavascriptInterface
    fun updateAdhkar(title: String?, meta: String?) {
        views.updateAdhkar(title ?: "", meta ?: "")
    }

    @JavascriptInterface
    fun updateCompactRich(jsonArrayString: String?) {
        views.updateCompactRich(jsonArrayString)
    }

    @JavascriptInterface
    fun updateCompact(jsonArrayString: String?) {
        val items = mutableListOf<String>()
        try {
            val arr = JSONArray(jsonArrayString ?: "[]")
            for (i in 0 until arr.length()) items.add(arr.optString(i))
        } catch (_: Throwable) { }
        views.updateCompact(items)
    }

    @JavascriptInterface
    fun updateTickerRich(jsonArrayString: String?) {
        views.updateTickerRich(jsonArrayString)
    }

    @JavascriptInterface
    fun updateTicker(jsonArrayString: String?) {
        val items = mutableListOf<String>()
        try {
            val arr = JSONArray(jsonArrayString ?: "[]")
            for (i in 0 until arr.length()) items.add(arr.optString(i))
        } catch (_: Throwable) { }
        views.updateTicker(items)
    }

    @JavascriptInterface
    fun updateAccent(r: Int, g: Int, b: Int) {
        views.setAccentColor(Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255)))
    }

    @JavascriptInterface
    fun applySettings() {
        views.applySettings()
    }
}