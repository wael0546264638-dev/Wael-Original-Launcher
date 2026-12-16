package com.wael.tvlauncher.athan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        try { AthanScheduler.scheduleAll(context) } catch (t: Throwable) { }
        try {
            for (a in AdhanAlarmStore.all(context)) {
                if (a.reminderMin > 0) {
                    AdhanAlarmReceiver.scheduleReminder(context, a.triggerAtMillis, a.prayer, a.reminderMin, a.audioUrl)
                } else {
                    AdhanAlarmReceiver.schedule(context, a.triggerAtMillis, a.prayer, a.audioUrl)
                }
            }
        } catch (t: Throwable) { }
    }
}