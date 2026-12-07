#!/usr/bin/env bash
set -e

mkdir -p tv-wrapper/app/src/main/java/com/wael/tvlauncher
mkdir -p tv-wrapper/app/src/main/assets/www
mkdir -p tv-wrapper/app/src/main/res/values
cp -r dist/* tv-wrapper/app/src/main/assets/www/

cat << 'EOF' > tv-wrapper/settings.gradle
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "WaelTVLauncher"
include ':app'
EOF

cat << 'EOF' > tv-wrapper/build.gradle
plugins {
    id 'com.android.application' version '8.2.2' apply false
    id 'org.jetbrains.kotlin.android' version '1.9.22' apply false
}
EOF

cat << 'EOF' > tv-wrapper/app/build.gradle
plugins {
    id 'com.android.application'
    id 'org.jetbrains.kotlin.android'
}
android {
    namespace 'com.wael.tvlauncher'
    compileSdk 34
    defaultConfig {
        applicationId "com.wael.tvlauncher"
        minSdk 23
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }
    buildTypes {
        release {
            minifyEnabled false
        }
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = '17'
    }
}
dependencies {
    implementation 'androidx.core:core-ktx:1.12.0'
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'androidx.webkit:webkit:1.10.0'
}
EOF

cat << 'EOF' > tv-wrapper/app/src/main/res/values/styles.xml
<resources>
    <style name="Theme.TVLauncher" parent="Theme.AppCompat.NoActionBar">
        <item name="android:windowFullscreen">true</item>
        <item name="android:windowNoTitle">true</item>
        <item name="android:windowActionBar">false</item>
        <item name="android:windowBackground">@android:color/black</item>
        <item name="android:colorBackground">@android:color/black</item>
        <item name="android:windowDisablePreview">true</item>
        <item name="android:windowLightStatusBar">false</item>
        <item name="android:statusBarColor">@android:color/transparent</item>
        <item name="android:navigationBarColor">@android:color/black</item>
        <item name="android:windowLayoutInDisplayCutoutMode">shortEdges</item>
    </style>
</resources>
EOF

cat << 'EOF' > tv-wrapper/app/src/main/AndroidManifest.xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <!-- Needed on API 30+ so the launcher can enumerate every installed app. -->
    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />

    <uses-feature android:name="android.software.leanback" android:required="false" />
    <uses-feature android:name="android.hardware.touchscreen" android:required="false" />

    <!-- Package visibility: query TV apps (LEANBACK_LAUNCHER) and phone-style
         apps (LAUNCHER) together, so nothing installed on the device is hidden. -->
    <queries>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LEANBACK_LAUNCHER" />
        </intent>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent>
    </queries>

    <application
        android:allowBackup="true"
        android:label="Wael TV Launcher"
        android:theme="@style/Theme.TVLauncher"
        android:usesCleartextTraffic="true"
        android:hardwareAccelerated="true">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTask"
            android:screenOrientation="landscape"
            android:stateNotNeeded="true"
            android:configChanges="keyboard|keyboardHidden|navigation|orientation|screenSize|screenLayout|smallestScreenSize|uiMode|density"
            android:theme="@style/Theme.TVLauncher">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.HOME" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="android.intent.category.LEANBACK_LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF

cat << 'EOF' > tv-wrapper/app/src/main/java/com/wael/tvlauncher/MainActivity.kt
package com.wael.tvlauncher

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.view.KeyEvent
import android.view.View
import android.webkit.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Solid dark window from the very first frame: no white flash, no title bar.
        window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.BLACK
        hideSystemUI()

        webView = WebView(this)
        webView.setBackgroundColor(Color.BLACK)
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        setContentView(webView)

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

        // The launcher paints its own focus ring; the WebView's default outer
        // focus highlight is what framed the whole screen when it opened.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.setDefaultFocusHighlightEnabled(false)
        }

        webView.addJavascriptInterface(TVBridge(), "AndroidTV")
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? =
                assetLoader.shouldInterceptRequest(r.url)
        }
        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
        webView.isFocusable = true
        webView.requestFocus()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        // Legacy flags keep immersive mode on older TV firmware too.
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Catch the remote's Back key before the WebView consumes it and forward it to
        // the web app instead of letting the Activity finish (launcher must stay open).
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.action == KeyEvent.ACTION_DOWN) dispatchBackToWeb()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        dispatchBackToWeb()
    }

    private fun dispatchBackToWeb() {
        // Prefer the JS entry point; fall back to a real bubbling Escape keydown for older builds.
        val script = """
            (function () {
              try {
                if (typeof window.__tvBack === 'function') { window.__tvBack(); return; }
              } catch (err) {}
              try {
                var target = document.activeElement || document.body || document;
                target.dispatchEvent(new KeyboardEvent('keydown', {
                  key: 'Escape', code: 'Escape', keyCode: 27, which: 27,
                  bubbles: true, cancelable: true
                }));
              } catch (err) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    inner class TVBridge {
        /**
         * Every installed app the user could launch: TV apps (LEANBACK_LAUNCHER) and
         * regular apps (LAUNCHER) are both queried and merged by package name.
         */
        @JavascriptInterface
        fun getInstalledApps(): String {
            val pm = packageManager
            val self = packageName
            val found = LinkedHashMap<String, JSONObject>()
            val intents = listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            )

            for (intent in intents) {
                val resolved: List<android.content.pm.ResolveInfo> = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                    } else {
                        pm.queryIntentActivities(intent, 0)
                    }
                } catch (t: Throwable) {
                    emptyList()
                }

                for (info in resolved) {
                    val pkg = info.activityInfo?.packageName ?: continue
                    if (pkg == self || found.containsKey(pkg)) continue
                    val label = try {
                        info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    } catch (t: Throwable) {
                        pkg
                    }
                    val icon = try {
                        toBase64(info.loadIcon(pm))
                    } catch (t: Throwable) {
                        ""
                    }
                    found[pkg] = JSONObject().apply {
                        put("name", label)
                        put("packageName", pkg)
                        put("icon", icon)
                    }
                }
            }

            val arr = JSONArray()
            found.values.sortedBy { it.optString("name") }.forEach { arr.put(it) }
            return arr.toString()
        }

        @JavascriptInterface
        fun launchApp(pkg: String): Boolean {
            return try {
                val intent = packageManager.getLeanbackLaunchIntentForPackage(pkg)
                    ?: packageManager.getLaunchIntentForPackage(pkg)
                    ?: return false
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (t: Throwable) {
                false
            }
        }

        private fun toBase64(d: Drawable?): String {
            if (d == null) return ""
            return try {
                val width = d.intrinsicWidth.takeIf { it > 0 } ?: 96
                val height = d.intrinsicHeight.takeIf { it > 0 } ?: 96
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                d.setBounds(0, 0, canvas.width, canvas.height)
                d.draw(canvas)
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.PNG, 85, out)
                "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            } catch (t: Throwable) {
                ""
            }
        }
    }
}
EOF

cd tv-wrapper

cat << 'EOF' > gradle.properties
android.useAndroidX=true
android.nonTransitiveRClass=true
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
org.gradle.daemon=false
kotlin.code.style=official
EOF

# Point Gradle at the SDK that CI provides, whatever the variable is called.
if [ -n "${ANDROID_HOME:-}" ]; then
  echo "sdk.dir=$ANDROID_HOME" > local.properties
elif [ -n "${ANDROID_SDK_ROOT:-}" ]; then
  echo "sdk.dir=$ANDROID_SDK_ROOT" > local.properties
fi

if ! command -v gradle >/dev/null 2>&1 && [ ! -x ./gradlew ]; then
  echo "error: neither 'gradle' nor './gradlew' is available" >&2
  exit 1
fi

if [ ! -x ./gradlew ] && command -v gradle >/dev/null 2>&1; then
  gradle wrapper --gradle-version 8.5 --no-daemon
fi

./gradlew assembleDebug --no-daemon --stacktrace
