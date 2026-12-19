package com.wael.tvlauncher.setup

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.wael.tvlauncher.MainActivity
import java.io.File

/**
 * Lightweight AccessibilityService whose sole job is intercepting remote KEYCODE_HOME
 * (and stray stock-launcher foreground flashes) and routing straight to MainActivity
 * with zero animation or delay.
 */
class HomeButtonService : AccessibilityService() {

    private var lastRedirectMs: Long = 0L
    private var cachedStockPkg: String = ""
    private var stockPkgCheckedAtMs: Long = 0L

    private val knownStockLaunchers = setOf(
        "com.google.android.apps.tv.launcherx",
        "com.google.android.tvlauncher",
        "com.google.android.leanbacklauncher",
        "com.tcl.tv.launcher",
        "com.tcl.cyberui",
        "com.mitv.tvhome",
        "com.android.tv.launcher",
        "com.hisense.tv.launcher",
        "com.sony.dtv.homelauncher",
        "com.amazon.tv.launcher"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            info.flags = info.flags or
                AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
                AccessibilityServiceInfo.FLAG_DEFAULT
            info.notificationTimeout = 50L
            serviceInfo = info
        } catch (_: Throwable) {
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        if (!isInterceptEnabled()) return false

        return when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) {
                    launchMainInstant()
                }
                true
            }
            KeyEvent.ACTION_UP -> true
            else -> false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.trim().orEmpty()
        if (pkg.isEmpty() || pkg == packageName) return
        if (!isInterceptEnabled()) return

        val stockPkg = getSavedStockHomePkg()
        val isStock = (stockPkg.isNotEmpty() && pkg == stockPkg) || knownStockLaunchers.contains(pkg)
        if (!isStock) return

        val now = System.currentTimeMillis()
        if (now - lastRedirectMs < 350L) return
        launchMainInstant()
    }

    override fun onInterrupt() {
        // No persistent audio/UI work to interrupt.
    }

    private fun isInterceptEnabled(): Boolean {
        return try {
            // Whenever the user explicitly enables HomeButtonService in Accessibility Settings,
            // it stays active unless Undo wrote the disable flag.
            !File(filesDir, "home-intercept-disabled.flag").exists()
        } catch (_: Throwable) {
            true
        }
    }

    private fun getSavedStockHomePkg(): String {
        val now = System.currentTimeMillis()
        if (now - stockPkgCheckedAtMs < 30_000L) return cachedStockPkg
        stockPkgCheckedAtMs = now
        cachedStockPkg = try {
            val f = File(filesDir, "home-before.txt")
            if (f.exists()) {
                val raw = f.readText().trim().substringBefore("/").trim()
                if (raw.isNotEmpty() && raw != packageName && raw != "null") raw else ""
            } else ""
        } catch (_: Throwable) {
            ""
        }
        return cachedStockPkg
    }

    private fun launchMainInstant() {
        lastRedirectMs = System.currentTimeMillis()
        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            startActivity(intent)
        } catch (_: Throwable) {
        }
    }
}
