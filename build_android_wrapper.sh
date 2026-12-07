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
        <item name="android:windowBackground">@android:color/black</item>
    </style>
</resources>
EOF

cat << 'EOF' > tv-wrapper/app/src/main/AndroidManifest.xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />
    <uses-feature android:name="android.software.leanback" android:required="false" />
    <uses-feature android:name="android.hardware.touchscreen" android:required="false" />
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
            android:stateNotNeeded="true">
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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Base64
import android.view.KeyEvent
import android.view.View
import android.webkit.*
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemUI()
        webView = WebView(this)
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

        webView.setBackgroundColor(0xFF000000.toInt())
        webView.addJavascriptInterface(TVBridge(), "AndroidTV")
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? =
                assetLoader.shouldInterceptRequest(r.url)
        }
        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    private fun hideSystemUI() {
        @Suppress("DEPRECATION")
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
        @JavascriptInterface
        fun getInstalledApps(): String {
            val pm = packageManager
            var list = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)
            if (list.isEmpty()) list = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            val arr = JSONArray()
            val seen = HashSet<String>()
            for (info in list) {
                val pkg = info.activityInfo.packageName
                if (pkg == packageName || !seen.add(pkg)) continue
                arr.put(JSONObject().apply {
                    put("name", info.loadLabel(pm).toString())
                    put("packageName", pkg)
                    put("icon", toBase64(info.loadIcon(pm)))
                })
            }
            return arr.toString()
        }

        @JavascriptInterface
        fun launchApp(pkg: String): Boolean {
            val i = packageManager.getLeanbackLaunchIntentForPackage(pkg) ?: packageManager.getLaunchIntentForPackage(pkg) ?: return false
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        }

        private fun toBase64(d: Drawable): String {
            val bmp = if (d is BitmapDrawable && d.bitmap != null) d.bitmap else Bitmap.createBitmap(
                d.intrinsicWidth.coerceAtLeast(96), d.intrinsicHeight.coerceAtLeast(96), Bitmap.Config.ARGB_8888
            ).also { Canvas(it).let { c -> d.setBounds(0, 0, c.width, c.height); d.draw(c) } }
            return "data:image/png;base64," + Base64.encodeToString(ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 85, it) }.toByteArray(), Base64.NO_WRAP)
        }
    }
}
EOF

cd tv-wrapper
echo "android.useAndroidX=true" > gradle.properties
gradle wrapper --gradle-version 8.5
./gradlew assembleDebug

