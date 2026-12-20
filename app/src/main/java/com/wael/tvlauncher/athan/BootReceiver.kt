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
        try { AthanScheduler.scheduleAll(context) } catch (_: Throwable) { }
        try {
            val now = System.currentTimeMillis()
            for (a in AdhanAlarmStore.all(context)) {
                if (a.triggerAtMillis <= now) continue
                if (a.reminderMin > 0) {
                    AdhanAlarmReceiver.scheduleReminder(context, a.triggerAtMillis, a.prayer, a.reminderMin, a.audioUrl)
                } else {
                    AdhanAlarmReceiver.schedule(context, a.triggerAtMillis, a.prayer, a.audioUrl)
                }
            }
        } catch (_: Throwable) {
        }
        try { LiveDataSyncService.schedule(context) } catch (_: Throwable) { }
    }
}