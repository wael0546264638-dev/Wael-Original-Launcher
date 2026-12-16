package com.wael.tvlauncher.athan

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra("prayer") ?: "الأذان"
        val audioUrl = intent.getStringExtra("audioUrl") ?: ""
        val reminderMin = intent.getIntExtra("reminderMin", 0)
        val triggerAt = intent.getLongExtra("triggerAt", 0L)
        val isReminder = reminderMin > 0

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel("adhan_channel", "الأذان", NotificationManager.IMPORTANCE_HIGH)
            nm?.createNotificationChannel(ch)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            android.app.Notification.Builder(context, "adhan_channel")
        else android.app.Notification.Builder(context)
        val text = if (isReminder) "تذكير: $prayer بعد $reminderMin دقيقة" else "حان وقت $prayer"
        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(if (isReminder) "تذكير صلاة" else "الأذان")
            .setContentText(text)
            .setAutoCancel(true)
        nm?.notify((prayer.hashCode() + reminderMin), builder.build())

        // show AthanActivity overlay
        val act = Intent(context, com.wael.tvlauncher.AthanActivity::class.java)
        act.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_PRAYER, prayer)
        act.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_TIME, "")
        act.putExtra(com.wael.tvlauncher.athan.AthanService.EXTRA_CITY, "")
        act.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        context.startActivity(act)

        // Reschedule next day (best-effort) for actual adhan.
        if (!isReminder && triggerAt > 0L) {
            try { schedule(context, triggerAt + 86400000L, prayer, audioUrl) } catch (t: Throwable) { }
        }

        // start audio service only for actual adhan (not reminder)
        if (!isReminder && audioUrl.isNotBlank()) {
            val audioSvc = Intent(context, AdhanAudioService::class.java)
            audioSvc.putExtra("url", audioUrl)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(audioSvc)
            } else {
                context.startService(audioSvc)
            }
        }
    }

    companion object {
        fun schedule(context: Context, triggerAtMillis: Long, prayer: String, audioUrl: String = "") {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AdhanAlarmReceiver::class.java)
                .putExtra("prayer", prayer)
                .putExtra("audioUrl", audioUrl)
                .putExtra("reminderMin", 0)
                .putExtra("triggerAt", triggerAtMillis)
            val pi = PendingIntent.getBroadcast(
                context, prayer.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
            AdhanAlarmStore.add(context, AdhanAlarmStore.Alarm(triggerAtMillis, prayer, audioUrl, 0))
        }

        fun scheduleReminder(context: Context, triggerAtMillis: Long, prayer: String, minutes: Int, audioUrl: String = "") {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AdhanAlarmReceiver::class.java)
                .putExtra("prayer", prayer)
                .putExtra("audioUrl", audioUrl)
                .putExtra("reminderMin", minutes)
                .putExtra("triggerAt", triggerAtMillis)
            val pi = PendingIntent.getBroadcast(
                context, ("rem_" + prayer).hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
            AdhanAlarmStore.add(context, AdhanAlarmStore.Alarm(triggerAtMillis, prayer, audioUrl, minutes))
        }
    }
}