package com.wael.tvlauncher.athan

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.wael.tvlauncher.AthanActivity
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra("prayer") ?: "الأذان"
        val prayerTime = intent.getStringExtra("time") ?: ""
        val city = intent.getStringExtra("city") ?: ""
        val audioUrl = intent.getStringExtra("audioUrl") ?: ""
        val adhanId = intent.getStringExtra("adhanId") ?: ""
        val reminderMin = intent.getIntExtra("reminderMin", 0)
        val triggerAt = intent.getLongExtra("triggerAt", 0L)
        val isReminder = reminderMin > 0

        // Strict time-window guard: never fire an adhan/notification late or with an invalid clock.
        val nowMs = System.currentTimeMillis()
        if (!AdhanGuard.isSystemTimeValid(nowMs)) return
        if (AdhanGuard.isLate(triggerAt, nowMs)) return
        if (!isReminder && AdhanGuard.isDone(context, prayer)) return

        val prefs = SettingsStore.prefs(context)
        if (!SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_ADHANENABLED, true)) return
        val bgMode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHAN_BACKGROUND_MODE, "always")
        val scope = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANSCOPE, "both")
        val isHomeFg = com.wael.tvlauncher.setup.HomeButtonService.isMainForeground
        val isSsFg = com.wael.tvlauncher.screensaver.ScreensaverDreamService.isActive
        if (scope == "off") return
        if (bgMode == "launcher_only" && !isHomeFg && !isSsFg) return
        if ((scope == "home" || scope == "main") && !isHomeFg) return
        if (scope == "screensaver" && !isSsFg) return
        val autoPlayRaw = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANAUTOPLAY, "auto")
        val autoPlay = autoPlayRaw != "false" && autoPlayRaw != "manual"
        val playMode = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANPLAYMODE, "full")
        val shortMode = playMode == "snippet"
        val reminderSound = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_ADHANREMINDERSOUND, false)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm?.createNotificationChannel(
                NotificationChannel("adhan_channel", "الأذان", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(context, "adhan_channel")
        else Notification.Builder(context)
        val text = if (isReminder) "تذكير: $prayer بعد $reminderMin دقيقة" else "حان الآن وقت صلاة $prayer"
        if (!isReminder) AdhanGuard.markDone(context, prayer)
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (isReminder) "تذكير صلاة" else "الأذان · $prayer")
            .setContentText(text)
            .setAutoCancel(true)
        nm?.notify(prayer.hashCode() + reminderMin, builder.build())

        if (isReminder && reminderSound) {
            try {
                val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                android.media.RingtoneManager.getRingtone(context, uri)?.play()
            } catch (_: Throwable) { }
        }

        val canOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true

        if (canOverlay) {
            try {
                val svc = Intent(context, AthanService::class.java).apply {
                    action = AthanService.ACTION_START
                    putExtra(AthanService.EXTRA_PRAYER, prayer)
                    putExtra(AthanService.EXTRA_TIME, prayerTime)
                    putExtra(AthanService.EXTRA_CITY, city)
                    putExtra(AthanService.EXTRA_REMINDER_MIN, reminderMin)
                    putExtra(AthanService.EXTRA_SHORT, shortMode)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                else context.startService(svc)
            } catch (_: Throwable) {
                launchAthanActivity(context, prayer, prayerTime, city)
            }
        } else {
            launchAthanActivity(context, prayer, prayerTime, city)
        }

        if (!isReminder) {
            recordHistory(context, prayer, prayerTime)
            try { AthanScheduler.scheduleAll(context) } catch (_: Throwable) { }
            if (autoPlay && (audioUrl.isNotBlank() || adhanId.isNotBlank())) {
                val audioSvc = Intent(context, AdhanAudioService::class.java).apply {
                    putExtra("url", audioUrl)
                    putExtra("adhanId", adhanId)
                    putExtra("prayer", prayer)
                    putExtra("triggerAt", triggerAt)
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(audioSvc)
                    else context.startService(audioSvc)
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun launchAthanActivity(context: Context, prayer: String, time: String, city: String) {
        try {
            val act = Intent(context, AthanActivity::class.java).apply {
                putExtra(AthanService.EXTRA_PRAYER, prayer)
                putExtra(AthanService.EXTRA_TIME, time)
                putExtra(AthanService.EXTRA_CITY, city)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(act)
        } catch (_: Throwable) {
        }
    }

    private fun recordHistory(context: Context, prayer: String, time: String) {
        try {
            val prefs = SettingsStore.prefs(context)
            val arr = try {
                JSONArray(SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANHISTORYLOG, "[]"))
            } catch (_: Throwable) {
                JSONArray()
            }
            arr.put(JSONObject().apply {
                put("prayer", prayer)
                put("time", time)
                put("ts", System.currentTimeMillis())
            })
            val trimmed = JSONArray()
            val start = (arr.length() - 20).coerceAtLeast(0)
            for (i in start until arr.length()) trimmed.put(arr.get(i))
            prefs.edit().putString(SettingsStore.KEY_ADHANHISTORYLOG, trimmed.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    companion object {
        fun schedule(
            context: Context,
            triggerAtMillis: Long,
            prayer: String,
            audioUrl: String = "",
            time: String = "",
            city: String = "",
            adhanId: String = ""
        ) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                putExtra("prayer", prayer)
                putExtra("audioUrl", audioUrl)
                putExtra("adhanId", adhanId)
                putExtra("time", time)
                putExtra("city", city)
                putExtra("reminderMin", 0)
                putExtra("triggerAt", triggerAtMillis)
            }
            val pi = PendingIntent.getBroadcast(
                context, prayer.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactSafe(am, triggerAtMillis, pi)
            AdhanAlarmStore.add(context, AdhanAlarmStore.Alarm(triggerAtMillis, prayer, audioUrl, 0))
        }

        fun scheduleReminder(
            context: Context,
            triggerAtMillis: Long,
            prayer: String,
            minutes: Int,
            audioUrl: String = "",
            time: String = "",
            city: String = "",
            adhanId: String = ""
        ) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                putExtra("prayer", prayer)
                putExtra("audioUrl", audioUrl)
                putExtra("adhanId", adhanId)
                putExtra("time", time)
                putExtra("city", city)
                putExtra("reminderMin", minutes)
                putExtra("triggerAt", triggerAtMillis)
            }
            val pi = PendingIntent.getBroadcast(
                context, ("rem_$prayer").hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactSafe(am, triggerAtMillis, pi)
            AdhanAlarmStore.add(context, AdhanAlarmStore.Alarm(triggerAtMillis, prayer, audioUrl, minutes))
        }

        private fun setExactSafe(am: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            } catch (_: SecurityException) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                    } else {
                        am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }
}