package com.wael.tvlauncher.athan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try { AthanScheduler.scheduleAll(context) } catch (t: Throwable) { }
    }
}