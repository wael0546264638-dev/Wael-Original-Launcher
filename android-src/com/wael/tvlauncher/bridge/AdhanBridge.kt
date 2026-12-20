package com.wael.tvlauncher.bridge

import android.content.Context
import android.webkit.JavascriptInterface
import com.wael.tvlauncher.athan.AdhanAlarmReceiver
import com.wael.tvlauncher.dock.Dock

class AdhanBridge(private val context: Context) {
    @JavascriptInterface
    fun scheduleAdhan(triggerAtMillis: Long, prayer: String, audioUrl: String = ""): Boolean {
        return try {
            AdhanAlarmReceiver.schedule(context, triggerAtMillis, prayer, audioUrl)
            true
        } catch (t: Throwable) { false }
    }

    @JavascriptInterface
    fun startAthanOverlay(prayer: String): Boolean = startAthanOverlay(prayer, false)

    @JavascriptInterface
    fun startAthanOverlay(prayer: String, shortMode: Boolean): Boolean {
        return startAthanOverlayInfo(prayer, "", "", shortMode, false)
    }

    /** Full overlay call: Arabic name, prayer time, city, short mode and test mode. */
    @JavascriptInterface
    fun startAthanOverlayInfo(
        prayer: String,
        time: String,
        city: String,
        shortMode: Boolean,
        testMode: Boolean
    ): Boolean {
        return try {
            val svc = android.content.Intent(context, com.wael.tvlauncher.athan.AthanService::class.java)
            svc.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_PRAYER, prayer)
            svc.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_TIME, time)
            svc.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_CITY, city)
            svc.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_SHORT, shortMode)
            svc.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_TEST, testMode)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(svc)
            } else {
                context.startService(svc)
            }
            true
        } catch (t: Throwable) { false }
    }

    @JavascriptInterface
    fun testAdhan(prayer: String, audioUrl: String = ""): Boolean {
        return try {
            startAthanOverlay(prayer, true)
            if (audioUrl.isNotBlank()) {
                val audioSvc = android.content.Intent(context, com.wael.tvlauncher.athan.AdhanAudioService::class.java)
                audioSvc.putExtra("url", audioUrl)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(audioSvc)
                } else {
                    context.startService(audioSvc)
                }
            }
            true
        } catch (t: Throwable) { false }
    }

    @JavascriptInterface
    fun scheduleReminder(triggerAtMillis: Long, prayer: String, minutes: Int, audioUrl: String = ""): Boolean {
        return try {
            com.wael.tvlauncher.athan.AdhanAlarmReceiver.scheduleReminder(context, triggerAtMillis, prayer, minutes, audioUrl)
            true
        } catch (t: Throwable) { false }
    }

    @JavascriptInterface
    fun getDock(): String {
        return try { org.json.JSONArray(Dock.load(context)).toString() } catch (t: Throwable) { "[]" }
    }

    @JavascriptInterface
    fun addDock(pkg: String): Boolean {
        return try { Dock.add(context, pkg); true } catch (t: Throwable) { false }
    }

    @JavascriptInterface
    fun removeDock(pkg: String): Boolean {
        return try { Dock.remove(context, pkg); true } catch (t: Throwable) { false }
    }

    @JavascriptInterface
    fun openDua(): Boolean {
        return try {
            val i = android.content.Intent(context, com.wael.tvlauncher.DuaActivity::class.java)
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
            true
        } catch (t: Throwable) { false }
    }

    @JavascriptInterface
    fun getHijriDate(): String {
        return try { com.wael.tvlauncher.prayer.HijriDate.formatToday() } catch (t: Throwable) { "" }
    }

    @JavascriptInterface
    fun canDrawOverlays(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M)
            android.provider.Settings.canDrawOverlays(context) else true
    }

    /** Open the system page that lets the user allow floating windows over other apps. */
    @JavascriptInterface
    fun requestOverlayPermission(): Boolean {
        // Some TV firmwares reject the package-scoped page but accept the general
        // "Display over other apps" list, so try both before giving up.
        val candidates = listOf(
            android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:" + context.packageName)
            ),
            android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        )
        for (intent in candidates) {
            try {
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    return true
                }
            } catch (t: Throwable) {
                // Try the next candidate.
            }
        }
        // Last resort: the app info page, where most TVs still list the permission.
        return try {
            val info = android.content.Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:" + context.packageName)
            )
            info.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(info)
            true
        } catch (t: Throwable) {
            false
        }
    }
}
