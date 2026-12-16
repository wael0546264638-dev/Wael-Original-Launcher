package com.wael.tvlauncher.athan

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.wael.tvlauncher.shared.PrayerTimeCalculator
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

object AthanScheduler {
    fun scheduleAll(context: Context) {
        val prefs = SettingsStore.prefs(context)
        val locStr = prefs.getString(SettingsStore.KEY_LOCATION, null) ?: return
        val loc = try { JSONObject(locStr) } catch (t: Throwable) { return }
        val lat = loc.optDouble("lat", 0.0)
        val lon = loc.optDouble("lon", 0.0)
        val tz = loc.optString("timeZone", "auto")
        val cc = loc.optString("countryCode", "")
        val methodStr = prefs.getString(SettingsStore.KEY_PRAYERMETHOD, "auto") ?: "auto"
        val method = resolveMethod(context, methodStr, cc)
        val offsets = prefs.getString(SettingsStore.KEY_PRAYEROFFSETS, "{}") ?: "{}"
        val adhanPrayers = prefs.getString(SettingsStore.KEY_ADHANPRAYERS, "{}") ?: "{}"
        val prayerModes = prefs.getString(SettingsStore.KEY_ADHANPRAYERMODES, "{}") ?: "{}"
        val enabled = prefs.getBoolean(SettingsStore.KEY_ADHANENABLED, true)
        if (!enabled) return
        val adhanId = prefs.getString(SettingsStore.KEY_SELECTEDADHANID, "") ?: ""
        val fajrId = prefs.getString(SettingsStore.KEY_SELECTEDFAJRADHANID, "") ?: ""
        val reminderEnabled = prefs.getBoolean(SettingsStore.KEY_ADHANREMINDERENABLED, false)
        val reminderMin = prefs.getInt(SettingsStore.KEY_ADHANREMINDERMINUTES, 10)
        val prayers = PrayerTimeCalculator.calculate(lat, lon, tz, method, System.currentTimeMillis(), offsets)
        val scope = prefs.getString(SettingsStore.KEY_ADHANSCOPE, "both") ?: "both"
        for (p in prayers) {
            if (p.id == "sunrise") continue
            val conf = try { JSONObject(adhanPrayers) } catch (t: Throwable) { JSONObject() }
            if (conf.optBoolean(p.id, true) == false) continue
            val modes = try { JSONObject(prayerModes) } catch (t: Throwable) { JSONObject() }
            if (modes.optString(p.id, "full") == "off") continue
            val audioId = if (p.id == "fajr" && fajrId.isNotBlank() && fajrId != "fajr-same") fajrId else adhanId
            val audioUrl = rawUrl(context, audioId)
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance(TimeZone.getTimeZone(if (tz == "auto") TimeZone.getDefault().id else tz))
            cal.set(Calendar.HOUR_OF_DAY, p.minutes / 60)
            cal.set(Calendar.MINUTE, p.minutes % 60)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            var trigger = cal.timeInMillis
            if (trigger <= now) trigger += 24 * 60 * 60 * 1000L
            AdhanAlarmReceiver.schedule(context, trigger, p.name, audioUrl)
            if (reminderEnabled) {
                val remTrigger = trigger - reminderMin * 60 * 1000L
                if (remTrigger > now) {
                    AdhanAlarmReceiver.scheduleReminder(context, remTrigger, p.name, reminderMin, audioUrl)
                }
            }
        }
        // schedule daily refresh at next midnight
        try {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 1)
            cal.set(Calendar.SECOND, 0)
            val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = Intent(context, DailyRefreshReceiver::class.java)
            val pi = PendingIntent.getBroadcast(context, 99, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC, cal.timeInMillis, pi)
        } catch (t: Throwable) { }
    }

    private fun resolveMethod(context: Context, methodStr: String, cc: String): Int {
        if (methodStr != "auto") return methodStr.toIntOrNull() ?: 4
        return try {
            val json = context.assets.open("data/cities/countries.json").bufferedReader().use { it.readText() }
            val arr = org.json.JSONObject(json).optJSONArray("countries") ?: return 4
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("code") == cc) return o.optInt("method", 4)
            }
            4
        } catch (t: Throwable) { 4 }
    }

    private fun rawUrl(context: Context, id: String): String {
        if (id.isBlank()) return ""
        return try {
            val json = context.assets.open("data/adhan/adhans.json").bufferedReader().use { it.readText() }
            val root = org.json.JSONObject(json)
            val lists = listOf(root.optJSONArray("famous"), root.optJSONArray("fajr"))
            for (arr in lists) {
                if (arr == null) continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optString("id") == id) {
                        val raw = o.optString("localRaw", "")
                        if (raw.isNotBlank()) {
                            val name = raw.substringBeforeLast(".")
                            return "android.resource://${context.packageName}/raw/$name"
                        }
                    }
                }
            }
            ""
        } catch (t: Throwable) { "" }
    }
}