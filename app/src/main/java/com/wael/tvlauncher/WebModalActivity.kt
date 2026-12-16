package com.wael.tvlauncher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject

abstract class WebModalActivity : Activity() {
    protected lateinit var webView: WebView
    protected abstract val modalParam: String

    private var accentColor: Int = Color.rgb(56, 189, 248)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.wael.tvlauncher.shared.SettingsStore.ensureDefaults(this)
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
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            webView.setDefaultFocusHighlightEnabled(false)
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest) =
                assetLoader.shouldInterceptRequest(request.url)
        }

        // Bridges.
        webView.addJavascriptInterface(SettingsBridge(this), "AndroidSettings")
        webView.addJavascriptInterface(SystemBridge(this), "AndroidTV")
        webView.addJavascriptInterface(AdhanBridgeLite(this), "AdhanTV")

        val modal = intent.getStringExtra("modal") ?: modalParam
        val accentParam = "${Color.red(accentColor)},${Color.green(accentColor)},${Color.blue(accentColor)}"
        val url = "https://appassets.androidplatform.net/assets/www/index.html?modal=$modal&accent=$accentParam"
        webView.loadUrl(url)
        webView.isFocusable = true
        webView.requestFocus()
        setContentView(webView)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                webView.evaluateJavascript(
                    "(function(){try{if(window.__tvBack)window.__tvBack();}catch(e){}})();", null
                )
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onBackPressed() {
        webView.evaluateJavascript(
            "(function(){try{if(window.__tvBack)window.__tvBack();}catch(e){}})();", null
        )
    }

    override fun onDestroy() {
        try {
            sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED"))
        } catch (_: Throwable) { }
        super.onDestroy()
    }

    // ---- SettingsBridge ----
    inner class SettingsBridge(private val activity: Activity) {
        @android.webkit.JavascriptInterface
        fun getPrefs(): String {
            return com.wael.tvlauncher.shared.SettingsStore.prefs(activity)
                .getString("__web_prefs_json", "") ?: ""
        }

        @android.webkit.JavascriptInterface
        fun setPrefs(json: String) {
            try {
                val obj = JSONObject(json)
                val sp = com.wael.tvlauncher.shared.SettingsStore.prefs(activity)
                val edit = sp.edit()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.get(k)
                    when (v) {
                        is Boolean -> edit.putBoolean(k, v)
                        is Int -> edit.putInt(k, v)
                        is Long -> edit.putLong(k, v)
                        is Number -> edit.putFloat(k, v.toFloat())
                        is String -> edit.putString(k, v)
                        else -> edit.putString(k, v.toString())
                    }
                }
                edit.putString("__web_prefs_json", json).apply()
                activity.sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED"))
            } catch (_: Throwable) { }
        }
    }

    // ---- SystemBridge (minimal port of TVBridge open* methods) ----
    inner class SystemBridge(private val activity: Activity) {
        private fun startFirstAvailable(intents: List<Intent>): Boolean {
            for (intent in intents) {
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (intent.resolveActivity(activity.packageManager) != null) {
                        activity.startActivity(intent)
                        return true
                    }
                } catch (_: Throwable) { }
            }
            for (intent in intents) {
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    activity.startActivity(intent)
                    return true
                } catch (_: Throwable) { }
            }
            return false
        }

        private fun settingsIntents(): List<Intent> {
            val intents = ArrayList<Intent>()
            intents.add(Intent(android.provider.Settings.ACTION_SETTINGS))
            intents.add(Intent("android.settings.SETTINGS"))
            val components = listOf(
                android.content.ComponentName("com.android.tv.settings", "com.android.tv.settings.MainSettings"),
                android.content.ComponentName("com.android.tv.settings", "com.android.tv.settings.RootSettings"),
                android.content.ComponentName("com.google.android.tv.settings", "com.google.android.tv.settings.MainSettings"),
                android.content.ComponentName("com.android.settings", "com.android.settings.MainSettings")
            )
            for (component in components) {
                intents.add(Intent(android.provider.Settings.ACTION_SETTINGS).setComponent(component))
            }
            return intents
        }

        private fun extendedSettingsIntents(): List<Intent> = listOf(
            Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS),
            Intent(android.provider.Settings.ACTION_APPLICATION_SETTINGS),
            Intent(android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS),
            Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
        )

        @android.webkit.JavascriptInterface
        fun openDeviceSettings(): String {
            if (startFirstAvailable(settingsIntents())) return "ok"
            if (startFirstAvailable(extendedSettingsIntents())) return "ok"
            return "failed"
        }

        @android.webkit.JavascriptInterface
        fun openHomeSettings(): String {
            try {
                val currentHome = activity.packageManager.resolveActivity(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                    android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
                )?.activityInfo?.packageName
                if (currentHome == activity.packageName) return "already"
            } catch (_: Throwable) { }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                try {
                    val roleManager = activity.getSystemService(Context.ROLE_SERVICE) as? android.app.role.RoleManager
                    if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                        if (roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)) return "already"
                        val intent = roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)
                        if (intent != null) {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            activity.runOnUiThread {
                                try { activity.startActivity(intent) } catch (_: Throwable) { }
                            }
                            return "ok"
                        }
                    }
                } catch (_: Throwable) { }
            }
            val primary = ArrayList<Intent>()
            primary.add(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
            primary.add(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            if (startFirstAvailable(primary)) return "ok"
            if (startFirstAvailable(settingsIntents())) return "fallback"
            if (startFirstAvailable(extendedSettingsIntents())) return "fallback"
            return "failed"
        }

        @android.webkit.JavascriptInterface
        fun openDreamSettings(): String {
            val dreamPages = listOf(
                Intent(android.provider.Settings.ACTION_DREAM_SETTINGS)
            )
            if (startFirstAvailable(dreamPages)) return "ok"
            if (startFirstAvailable(listOf(Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)))) return "fallback"
            if (startFirstAvailable(settingsIntents())) return "fallback"
            return "failed"
        }

        @android.webkit.JavascriptInterface
        fun openAccessibilitySettings(): String {
            val primary = listOf(
                Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
            )
            if (startFirstAvailable(primary)) return "ok"
            if (startFirstAvailable(settingsIntents())) return "fallback"
            return "failed"
        }

        @android.webkit.JavascriptInterface
        fun openDisplaySettings(): String =
            if (startFirstAvailable(listOf(Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)))) "ok" else "failed"

        @android.webkit.JavascriptInterface
        fun openSoundSettings(): String =
            if (startFirstAvailable(listOf(Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)))) "ok" else "failed"

        @android.webkit.JavascriptInterface
        fun openNetworkSettings(): String =
            if (startFirstAvailable(listOf(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)))) "ok" else "failed"

        @android.webkit.JavascriptInterface
        fun openLocationSettings(): String =
            if (startFirstAvailable(listOf(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)))) "ok" else "failed"

        @android.webkit.JavascriptInterface
        fun getDeviceIp(): String {
            return try {
                val wm = activity.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                val ip = wm?.connectionInfo?.ipAddress ?: 0
                if (ip == 0) "" else "${ip and 0xff}.${(ip shr 8) and 0xff}.${(ip shr 16) and 0xff}.${(ip shr 24) and 0xff}"
            } catch (_: Throwable) { "" }
        }

        @android.webkit.JavascriptInterface
        fun openOwnAppInfo(): String {
            return try {
                val i = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + activity.packageName))
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(i)
                "ok"
            } catch (_: Throwable) { "failed" }
        }

        @android.webkit.JavascriptInterface
        fun openAppInfo(pkg: String): Boolean {
            return try {
                val i = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:$pkg"))
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(i)
                true
            } catch (_: Throwable) { false }
        }
    }

    // ---- Minimal Adhan bridge (overlay permission) ----
    inner class AdhanBridgeLite(private val activity: Activity) {
        @android.webkit.JavascriptInterface
        fun canDrawOverlays(): Boolean {
            return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M)
                android.provider.Settings.canDrawOverlays(activity) else true
        }

        @android.webkit.JavascriptInterface
        fun requestOverlayPermission(): Boolean {
            val candidates = listOf(
                Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:" + activity.packageName)),
                Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            )
            for (intent in candidates) {
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (intent.resolveActivity(activity.packageManager) != null) {
                        activity.startActivity(intent)
                        return true
                    }
                } catch (_: Throwable) { }
            }
            return try {
                val info = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + activity.packageName))
                info.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(info)
                true
            } catch (_: Throwable) { false }
        }
    }
}
