package com.wael.tvlauncher.athan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wael.tvlauncher.LiveDataSyncService
import com.wael.tvlauncher.shared.SettingsStore
import com.wael.tvlauncher.updater.AppUpdater

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != "com.htc.intent.action.QUICKBOOT_POWERON" &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        if (action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            try { SettingsStore.restorePersistentStateIfNeeded(context) } catch (_: Throwable) { }
            try { SettingsStore.ensureDefaults(context) } catch (_: Throwable) { }
            try { AppUpdater.clearIfUpToDate(context) } catch (_: Throwable) { }
            try { SettingsStore.saveSilentBackup(context) } catch (_: Throwable) { }
        }
        // Watch network/time changes so prayer times recalculate as soon as NTP syncs after boot.
        try { TimeSyncMonitor.start(context) } catch (_: Throwable) { }
        // Only schedule when the system clock is valid (Year >= 2025). Otherwise wait for TIME_SET / network.
        if (AdhanGuard.isSystemTimeValid()) {
            try { AthanScheduler.scheduleAll(context) } catch (_: Throwable) { }
        }
        try { LiveDataSyncService.schedule(context) } catch (_: Throwable) { }
    }
}