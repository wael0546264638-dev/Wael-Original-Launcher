package com.wael.tvlauncher

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class LiveDataSyncService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Thread {
            try { syncWeather(this) } catch (t: Throwable) { }
            stopSelf(startId)
        }.start()
        return START_NOT_STICKY
    }

    companion object {
        fun syncWeather(context: Context) {
            val prefs = SettingsStore.prefs(context)
            val locStr = prefs.getString(SettingsStore.KEY_LOCATION, null) ?: return
            val loc = try { JSONObject(locStr) } catch (t: Throwable) { return }
            val lat = loc.optDouble("lat", 0.0)
            val lon = loc.optDouble("lon", 0.0)
            val tz = loc.optString("timeZone", "auto")
            val tzParam = if (tz != "auto" && tz.isNotBlank()) java.net.URLEncoder.encode(tz, "UTF-8") else "auto"
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=$tzParam"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            prefs.edit().putString("live_weather_cache", text).putLong("live_weather_ts", System.currentTimeMillis()).apply()
        }

        fun schedule(context: Context, intervalMs: Long = 30 * 60 * 1000L) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, LiveDataSyncService::class.java)
            val pi = PendingIntent.getService(context, 77, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + intervalMs, intervalMs, pi)
        }
    }
}