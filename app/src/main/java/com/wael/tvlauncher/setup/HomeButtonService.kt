package com.wael.tvlauncher.setup

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.ActivityOptions
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.wael.tvlauncher.MainActivity
import java.io.File

/**
 * 100% boot-safe AccessibilityService for Android TV / Google TV / Operator boxes
 * (Partner TV, Technicolor, TCL, Xiaomi, etc.).
 *
 * Intercepts remote KEYCODE_HOME directly in [onKeyEvent] (zero flash / zero delay)
 * and catches stray stock-launcher foreground appearances in [onAccessibilityEvent]
 * WITHOUT disabling any system package or stock launcher.
 */
class HomeButtonService : AccessibilityService() {

    companion object {
        @Volatile
        var isMainForeground: Boolean = false
    }

    private var lastRedirectMs: Long = 0L
    private var lastKeyHomeMs: Long = 0L
    private var cachedStockPkg: String = ""
    private var stockPkgCheckedAtMs: Long = 0L
    private var discoveredHomePkgs: Set<String> = emptySet()
    private var homePkgsCheckedAtMs: Long = 0L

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

    private val ignoredSystemPackages = setOf(
        "android",
        "com.android.settings",
        "com.android.tv.settings",
        "com.android.systemui",
        "com.android.fallbackhome",
        "com.android.provision",
        "com.google.android.tungsten.setupwraith",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            info.flags = info.flags or
                AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            info.notificationTimeout = 0L
            serviceInfo = info
        } catch (_: Throwable) {
        }
        // Pre-warm discovered HOME packages (works even on Partner TV / Technicolor without hardcoding).
        refreshDiscoveredHomePackages(force = true)
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        // Boot guard: never swallow HOME during the first seconds after boot / provisioning handoff.
        if (SystemClock.elapsedRealtime() < 8_000L) return false
        if (!isInterceptEnabled()) return false

        return when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0 && !event.isCanceled) {
                    lastKeyHomeMs = SystemClock.uptimeMillis()
                    if (!isMainForeground) {
                        // Only consume the key when the launcher actually opened; otherwise let the system handle HOME.
                        return launchMainInstant()
                    }
                }
                false
            }
            KeyEvent.ACTION_UP -> false
            else -> false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        // Avoid interfering with initial boot handoff / provisioning on operator boxes.
        if (SystemClock.elapsedRealtime() < 8_000L) return

        val pkg = event.packageName?.toString()?.trim().orEmpty()
        if (pkg.isEmpty() || pkg == packageName || ignoredSystemPackages.contains(pkg)) return
        if (!isInterceptEnabled()) return

        // Skip transient system dialogs or permission overlays that may belong to another host.
        val cls = event.className?.toString()?.trim().orEmpty()
        if (cls.contains("ResolverActivity") || cls.contains("PermissionActivity")) return

        val stockPkg = getSavedStockHomePkg()
        val dynamicLaunchers = getDiscoveredHomePackages()
        val isStockLauncher =
            (stockPkg.isNotEmpty() && pkg == stockPkg) ||
                knownStockLaunchers.contains(pkg) ||
                dynamicLaunchers.contains(pkg)
        if (!isStockLauncher) return

        if (isMainForeground) return
        val now = SystemClock.uptimeMillis()
        if (now - lastRedirectMs < 450L || now - lastKeyHomeMs < 600L) return
        launchMainInstant()
    }

    override fun onInterrupt() {
        // No persistent audio/UI work to interrupt.
    }

    private fun isInterceptEnabled(): Boolean {
        return try {
            // Whenever the user explicitly enables HomeButtonService in Accessibility Settings,
            // it stays active immediately unless explicit Undo wrote the disable flag.
            !File(filesDir, "home-intercept-disabled.flag").exists()
        } catch (_: Throwable) {
            true
        }
    }

    private fun getSavedStockHomePkg(): String {
        val now = SystemClock.uptimeMillis()
        if (now - stockPkgCheckedAtMs < 30_000L) return cachedStockPkg
        stockPkgCheckedAtMs = now
        cachedStockPkg = try {
            val f = File(filesDir, "home-before.txt")
            if (f.exists()) {
                val raw = f.readText().trim().substringBefore("/").trim()
                if (raw.isNotEmpty() && raw != packageName && raw != "null" && !ignoredSystemPackages.contains(raw)) raw else ""
            } else ""
        } catch (_: Throwable) {
            ""
        }
        return cachedStockPkg
    }

    private fun getDiscoveredHomePackages(): Set<String> {
        val now = SystemClock.uptimeMillis()
        if (discoveredHomePkgs.isEmpty() || now - homePkgsCheckedAtMs > 60_000L) {
            refreshDiscoveredHomePackages(force = false)
        }
        return discoveredHomePkgs
    }

    private fun refreshDiscoveredHomePackages(force: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (!force && now - homePkgsCheckedAtMs < 15_000L) return
        homePkgsCheckedAtMs = now
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(homeIntent, 0)
            }
            val found = LinkedHashSet<String>()
            for (ri in resolved) {
                val p = ri.activityInfo?.packageName?.trim().orEmpty()
                if (p.isNotEmpty() && p != packageName && !ignoredSystemPackages.contains(p)) {
                    found.add(p)
                }
            }
            discoveredHomePkgs = found
        } catch (_: Throwable) {
        }
    }

    private fun launchMainInstant(): Boolean {
        lastRedirectMs = SystemClock.uptimeMillis()
        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            val opts = try {
                ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
            } catch (_: Throwable) {
                null
            }
            if (opts != null) {
                startActivity(intent, opts)
            } else {
                startActivity(intent)
            }
            return true
        } catch (_: Throwable) {
        }
        // Fallback: ask the system for the HOME activity so a failed explicit launch never leaves the TV without a home.
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            startActivity(homeIntent)
            return true
        } catch (_: Throwable) {
        }
        return false
    }
}
