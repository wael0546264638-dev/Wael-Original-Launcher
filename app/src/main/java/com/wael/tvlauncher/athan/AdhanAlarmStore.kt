package com.wael.tvlauncher.athan

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object AdhanAlarmStore {
    private const val PREFS = "adhan_alarms"
    private const val KEY = "alarms"

    data class Alarm(val triggerAtMillis: Long, val prayer: String, val audioUrl: String, val reminderMin: Int = 0)

    fun add(ctx: Context, a: Alarm) {
        val arr = loadRaw(ctx)
        // replace existing same prayer
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("prayer") == a.prayer) continue
            out.put(o)
        }
        out.put(JSONObject().apply {
            put("trigger", a.triggerAtMillis)
            put("prayer", a.prayer)
            put("audioUrl", a.audioUrl)
            put("reminderMin", a.reminderMin)
        })
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, out.toString()).apply()
    }

    fun all(ctx: Context): List<Alarm> {
        val arr = loadRaw(ctx)
        val out = mutableListOf<Alarm>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(Alarm(o.optLong("trigger"), o.optString("prayer"), o.optString("audioUrl"), o.optInt("reminderMin")))
        }
        return out
    }

    fun clear(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()

    private fun loadRaw(ctx: Context): JSONArray {
        val s = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try { JSONArray(s) } catch (t: Throwable) { JSONArray() }
    }
}