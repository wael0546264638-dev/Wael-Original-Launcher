package com.wael.tvlauncher

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.wael.tvlauncher.shared.NativeDataEngine

/**
 * Background data sync service powered by pure Kotlin NativeDataEngine.
 * Syncs weather, news RSS, and markets off the UI thread and pushes updates via listener events.
 */
class LiveDataSyncService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NativeDataEngine.syncAllAsync(this, force = true)
        stopSelf(startId)
        return START_NOT_STICKY
    }

    companion object {
        fun syncWeather(context: Context) {
            NativeDataEngine.syncAllAsync(context, force = true)
        }

        fun schedule(context: Context, intervalMs: Long = 30 * 60 * 1000L) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, LiveDataSyncService::class.java)
            val pi = PendingIntent.getService(context, 77, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + intervalMs, intervalMs, pi)
        }
    }
}