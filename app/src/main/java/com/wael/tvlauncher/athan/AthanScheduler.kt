package com.wael.tvlauncher.athan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

object AthanScheduler {
    fun scheduleAll(context: Context) {
        if (!AdhanGuard.isSystemTimeValid()) return
        val prefs = SettingsStore.prefs(context)
        val enabled = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_ADHANENABLED, true)
        if (!enabled) { cancelAll(context); return }
        val scope = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANSCOPE, "both")
        if (scope == "off") { cancelAll(context); return }

        val locStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_LOCATION, "")
        if (locStr.isBlank()) return
        val loc = try { JSONObject(locStr) } catch (_: Throwable) { return }
        val lat = loc.optDouble("lat", 0.0)
        val lon = loc.optDouble("lon", 0.0)
        val tz = loc.optString("timeZone", "auto")
        val cc = loc.optString("countryCode", "")
        val city = loc.optString("cityName", "")

        val methodStr = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYERMETHOD, "auto")
        val method = resolveMethod(context, methodStr, cc)
        val offsets = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val adhanPrayers = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANPRAYERS, "{}")
        val prayerModes = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_ADHANPRAYERMODES, "{}")
        val adhanId = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SELECTEDADHANID, "")
        val fajrId = SettingsStore.getStringSafely(prefs, SettingsStore.KEY_SELECTEDFAJRADHANID, "")
        val reminderEnabled = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_ADHANREMINDERENABLED, false)
        val reminderMin = SettingsStore.getIntSafely(prefs, SettingsStore.KEY_ADHANREMINDERMINUTES, 10)

        val prayers = PrayerTimeCalculator.calculate(lat, lon, tz, method, System.currentTimeMillis(), offsets)
        val conf = try { JSONObject(adhanPrayers) } catch (_: Throwable) { JSONObject() }
        val modes = try { JSONObject(prayerModes) } catch (_: Throwable) { JSONObject() }
        val now = System.currentTimeMillis()
        val zone = TimeZone.getTimeZone(if (tz.isBlank() || tz == "auto") TimeZone.getDefault().id else tz)

        for (p in prayers) {
            if (p.id == "sunrise") continue
            if (!conf.optBoolean(p.id, true)) continue
            if (modes.optString(p.id, "full") == "off") continue

            val audioId = if (p.id == "fajr" && fajrId.isNotBlank() && fajrId != "fajr-same") fajrId else adhanId
            val audioUrl = rawUrl(context, audioId)
            val cal = Calendar.getInstance(zone).apply {
                set(Calendar.HOUR_OF_DAY, p.minutes / 60)
                set(Calendar.MINUTE, p.minutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            var trigger = cal.timeInMillis
            if (trigger <= now) trigger += 86_400_000L

            AdhanAlarmReceiver.schedule(context, trigger, p.name, audioUrl, p.adhan, city, audioId)
            if (reminderEnabled && reminderMin > 0) {
                val remTrigger = trigger - reminderMin * 60_000L
                if (remTrigger > now) {
                    AdhanAlarmReceiver.scheduleReminder(context, remTrigger, p.name, reminderMin, audioUrl, p.adhan, city, audioId)
                }
            }
        }

        // Daily refresh at 00:01 local time.
        try {
            val cal = Calendar.getInstance(zone).apply {
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 1)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyRefreshReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context, 99, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC, cal.timeInMillis, pi)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC, cal.timeInMillis, pi)
            } else {
                am.setExact(AlarmManager.RTC, cal.timeInMillis, pi)
            }
        } catch (_: Throwable) {
        }
    }

    private fun resolveMethod(context: Context, methodStr: String, cc: String): Int {
        if (methodStr != "auto") return methodStr.toIntOrNull() ?: 4
        return try {
            val json = context.assets.open("data/cities/countries.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(json).optJSONArray("countries") ?: return 4
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("code") == cc) return o.optInt("method", 4)
            }
            4
        } catch (_: Throwable) {
            4
        }
    }

    fun cancelAll(context: Context) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val prayers = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
            for (prayer in prayers) {
                for (code in listOf(prayer.hashCode(), ("rem_$prayer").hashCode())) {
                    val pi = PendingIntent.getBroadcast(
                        context, code, Intent(context, AdhanAlarmReceiver::class.java),
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (pi != null) { try { am.cancel(pi) } catch (_: Throwable) { }; try { pi.cancel() } catch (_: Throwable) { } }
                }
            }
            val dpi = PendingIntent.getBroadcast(
                context, 99, Intent(context, DailyRefreshReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (dpi != null) { try { am.cancel(dpi) } catch (_: Throwable) { }; try { dpi.cancel() } catch (_: Throwable) { } }
            AdhanAlarmStore.clear(context)
            AdhanAudioService.stop(context)
            try { context.stopService(Intent(context, AthanService::class.java)) } catch (_: Throwable) { }
        } catch (_: Throwable) { }
    }

    private fun rawUrl(context: Context, id: String): String {
        if (id.isBlank()) return ""
        return try {
            val json = context.assets.open("data/adhan/adhans.json").bufferedReader().use { it.readText() }
            val root = JSONObject(json)
            val lists = listOf(root.optJSONArray("famous"), root.optJSONArray("fajr"))
            for (arr in lists) {
                if (arr == null) continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optString("id") == id) {
                        val raw = o.optString("localRaw", "")
                        if (raw.isNotBlank()) {
                            val name = raw.substringBeforeLast(".")
                            val resId = context.resources.getIdentifier(name, "raw", context.packageName)
                            if (resId != 0) return "android.resource://${context.packageName}/$resId"
                        }
                        val remote = o.optString("audioUrl", "")
                        if (remote.isNotBlank()) return remote
                        val fallbackRaw = o.optString("localFallbackRaw", "")
                        if (fallbackRaw.isNotBlank()) {
                            val name = fallbackRaw.substringBeforeLast(".")
                            val resId = context.resources.getIdentifier(name, "raw", context.packageName)
                            if (resId != 0) return "android.resource://${context.packageName}/$resId"
                        }
                        val remoteFallback = o.optString("fallbackAudioUrl", "")
                        if (remoteFallback.isNotBlank()) return remoteFallback
                    }
                }
            }
            ""
        } catch (_: Throwable) {
            ""
        }
    }
}