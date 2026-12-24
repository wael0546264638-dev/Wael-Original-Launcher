package com.wael.tvlauncher.athan

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import com.wael.tvlauncher.shared.SettingsStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object AdhanGuard {
    const val MAX_LATE_MS = 120_000L
    const val MIN_VALID_YEAR = 2025
    const val ACTION_TIME_SYNCED = "com.wael.tvlauncher.TIME_SYNCED"

    fun isSystemTimeValid(nowMs: Long = System.currentTimeMillis()): Boolean {
        return try {
            val cal = Calendar.getInstance()
            cal.timeInMillis = nowMs
            cal.get(Calendar.YEAR) >= MIN_VALID_YEAR
        } catch (_: Throwable) {
            false
        }
    }

    fun prayerId(prayer: String): String {
        val p = prayer.trim()
        if (p.isEmpty()) return "adhan"
        return when (p.lowercase(Locale.US)) {
            "fajr", "الفجر" -> "fajr"
            "dhuhr", "zuhr", "الظهر" -> "dhuhr"
            "asr", "العصر" -> "asr"
            "maghrib", "المغرب" -> "maghrib"
            "isha", "العشاء" -> "isha"
            "sunrise", "الشروق" -> "sunrise"
            else -> p.replace(" ", "_")
        }
    }

    fun doneKey(context: Context, prayer: String): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getDefault() }
        return "adhan_done_${fmt.format(Date())}_${prayerId(prayer)}"
    }

    fun isDone(context: Context, prayer: String): Boolean {
        return try {
            SettingsStore.prefs(context).getBoolean(doneKey(context, prayer), false)
        } catch (_: Throwable) {
            false
        }
    }

    fun markDone(context: Context, prayer: String) {
        try {
            val prefs = SettingsStore.prefs(context)
            prefs.edit().putBoolean(doneKey(context, prayer), true).commit()
        } catch (_: Throwable) {
        }
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val base = prayer.hashCode()
            nm?.cancel(base)
            for (m in intArrayOf(5, 10, 15, 20, 30)) nm?.cancel(base + m)
        } catch (_: Throwable) {
        }
    }

    fun isLate(triggerAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (triggerAtMs <= 0L) return false
        return nowMs - triggerAtMs > MAX_LATE_MS
    }

    fun notifyTimeSynced(context: Context) {
        try {
            context.sendBroadcast(Intent(ACTION_TIME_SYNCED).setPackage(context.packageName))
        } catch (_: Throwable) {
        }
    }

    fun rescheduleAll(context: Context) {
        try { AthanScheduler.scheduleAll(context) } catch (_: Throwable) { }
        notifyTimeSynced(context)
        try { TimeSyncMonitor.start(context) } catch (_: Throwable) { }
    }
}
