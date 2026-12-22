package com.wael.tvlauncher.shared

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

data class NativeEventItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val daysLeft: Int,
    val dateLabel: String,
    val category: String, // "islamic", "national", "global", "birthday", "memorial"
    val isMemorial: Boolean = false,
    val isToday: Boolean = false
)

/**
 * Pure Kotlin events & reminders calculator supporting Islamic, National, Global,
 * Birthdays, and Memorial (ذكرى وفاة) reminders with respectful Arabic wording.
 */
object NativeEventsHelper {
    @Volatile private var cachedMiscJson: JSONObject? = null

    private val arabicMonthsGreg = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val nationalDefaults = listOf(
        Triple("national-ps-indep", "عيد الاستقلال الفلسطيني", Pair(11, 15)),
        Triple("national-sa-found", "يوم التأسيس السعودي", Pair(2, 22)),
        Triple("national-sa-day", "اليوم الوطني السعودي", Pair(9, 23)),
        Triple("national-jo-indep", "عيد الاستقلال الأردني", Pair(5, 25)),
        Triple("national-eg-rev", "ذكرى ثورة 23 يوليو", Pair(7, 23)),
        Triple("national-ae-day", "اليوم الوطني الإماراتي", Pair(12, 2)),
        Triple("national-kw-day", "اليوم الوطني الكويتي", Pair(2, 25)),
        Triple("national-qa-day", "اليوم الوطني القطري", Pair(12, 18))
    )

    private fun loadMiscJson(context: Context): JSONObject {
        cachedMiscJson?.let { return it }
        return try {
            val raw = context.applicationContext.assets.open("data/main/misc.json")
                .bufferedReader().use { it.readText() }
            JSONObject(raw).also { cachedMiscJson = it }
        } catch (_: Throwable) {
            JSONObject()
        }
    }

    fun formatYearsPassed(year: Int, currentYear: Int): String {
        if (year <= 1800 || year > currentYear) return ""
        val diff = currentYear - year
        return when {
            diff <= 0 -> "هذا العام"
            diff == 1 -> "مضى عام واحد"
            diff == 2 -> "مضى عامان"
            diff in 3..10 -> "مضى $diff سنوات"
            else -> "مضى $diff سنة"
        }
    }

    private fun daysUntilGregorian(month: Int, day: Int, nowCal: Calendar): Int {
        val target = (nowCal.clone() as Calendar).apply {
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            val maxD = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxD))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis < today.timeInMillis) {
            target.add(Calendar.YEAR, 1)
        }
        return ((target.timeInMillis - today.timeInMillis) / 86_400_000L).toInt().coerceAtLeast(0)
    }

    fun getIslamicEvents(context: Context, timeZoneId: String = "auto", hijriOffset: Int = 0): List<NativeEventItem> {
        val arr = loadMiscJson(context).optJSONArray("ISLAMIC_OCCASIONS") ?: JSONArray()
        val tz = PrayerTimeCalculator.resolveTimeZone(timeZoneId)
        val base = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val out = ArrayList<NativeEventItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name", "").trim()
            val hm = o.optInt("hMonth", o.optInt("hijriMonth", o.optInt("month", 0)))
            val hd = o.optInt("hDay", o.optInt("hijriDay", o.optInt("day", 0)))
            if (name.isBlank() || hm !in 1..12 || hd !in 1..30) continue

            var daysLeft = -1
            for (d in 0..370) {
                val probe = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, d) }
                val hi = PrayerTimeCalculator.hijriDateFor(probe.timeInMillis, timeZoneId, hijriOffset)
                if (hi.month == hm && hi.day == hd) {
                    daysLeft = d
                    break
                }
            }
            if (daysLeft < 0) continue
            val sub = when (daysLeft) {
                0 -> "اليوم"
                1 -> "غداً"
                2 -> "بعد يومين"
                in 3..10 -> "بعد $daysLeft أيام"
                else -> "بعد $daysLeft يوماً"
            }
            out.add(
                NativeEventItem(
                    id = o.optString("id", "isl-$i"),
                    title = name,
                    subtitle = sub,
                    daysLeft = daysLeft,
                    dateLabel = o.optString("dateLabel", "$hd/$hm هـ"),
                    category = "islamic",
                    isToday = daysLeft == 0
                )
            )
        }
        out.sortBy { it.daysLeft }
        return out
    }

    fun getGlobalEvents(context: Context, timeZoneId: String = "auto"): List<NativeEventItem> {
        val arr = loadMiscJson(context).optJSONArray("GLOBAL_OCCASIONS") ?: JSONArray()
        val now = Calendar.getInstance(PrayerTimeCalculator.resolveTimeZone(timeZoneId))
        val out = ArrayList<NativeEventItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name", "").trim()
            val m = o.optInt("gMonth", o.optInt("month", o.optInt("gregMonth", 0)))
            val d = o.optInt("gDay", o.optInt("day", o.optInt("gregDay", 0)))
            if (name.isBlank() || m !in 1..12 || d !in 1..31) continue
            val left = daysUntilGregorian(m, d, now)
            val mName = arabicMonthsGreg.getOrElse(m - 1) { "$m" }
            val sub = when (left) {
                0 -> "اليوم"
                1 -> "غداً"
                2 -> "بعد يومين"
                in 3..10 -> "بعد $left أيام"
                else -> "بعد $left يوماً"
            }
            out.add(
                NativeEventItem(
                    id = o.optString("id", "glb-$i"),
                    title = name,
                    subtitle = sub,
                    daysLeft = left,
                    dateLabel = "$d $mName",
                    category = "global",
                    isToday = left == 0
                )
            )
        }
        out.sortBy { it.daysLeft }
        return out
    }

    fun getNationalEvents(context: Context, timeZoneId: String = "auto"): List<NativeEventItem> {
        val now = Calendar.getInstance(PrayerTimeCalculator.resolveTimeZone(timeZoneId))
        val sp = SettingsStore.prefs(context)
        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val country = try { JSONObject(locRaw).optString("countryCode", "").uppercase(Locale.US) } catch (_: Throwable) { "" }
        val out = ArrayList<NativeEventItem>()
        for ((id, name, md) in nationalDefaults) {
            val left = daysUntilGregorian(md.first, md.second, now)
            val mName = arabicMonthsGreg.getOrElse(md.first - 1) { "${md.first}" }
            val sub = when (left) {
                0 -> "اليوم"
                1 -> "غداً"
                2 -> "بعد يومين"
                in 3..10 -> "بعد $left أيام"
                else -> "بعد $left يوماً"
            }
            out.add(
                NativeEventItem(
                    id = id,
                    title = name,
                    subtitle = sub,
                    daysLeft = left,
                    dateLabel = "${md.second} $mName",
                    category = "national",
                    isToday = left == 0
                )
            )
        }
        // Prioritize user's country occasions first while keeping sort by daysLeft.
        out.sortWith(compareBy<NativeEventItem> {
            val prefMatch = when {
                country == "PS" && it.id.contains("-ps-") -> 0
                country == "SA" && it.id.contains("-sa-") -> 0
                country == "JO" && it.id.contains("-jo-") -> 0
                country == "EG" && it.id.contains("-eg-") -> 0
                country == "AE" && it.id.contains("-ae-") -> 0
                country == "KW" && it.id.contains("-kw-") -> 0
                country == "QA" && it.id.contains("-qa-") -> 0
                else -> 1
            }
            prefMatch
        }.thenBy { it.daysLeft })
        return out
    }

    /** Returns user birthdays & memorials (ذكرى وفاة) sorted by nearest date. */
    fun getBirthdaysAndMemorials(context: Context, timeZoneId: String = "auto"): List<NativeEventItem> {
        val sp = SettingsStore.prefs(context)
        val raw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_BIRTHDAYS, "[]")
        val arr = try {
            val parsed = JSONArray(raw)
            if (parsed.length() > 0) parsed else loadMiscJson(context).optJSONArray("DEFAULT_BIRTHDAYS") ?: JSONArray()
        } catch (_: Throwable) {
            loadMiscJson(context).optJSONArray("DEFAULT_BIRTHDAYS") ?: JSONArray()
        }
        val now = Calendar.getInstance(PrayerTimeCalculator.resolveTimeZone(timeZoneId))
        val curYear = now.get(Calendar.YEAR)
        val out = ArrayList<NativeEventItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name", "").trim()
            val m = o.optInt("month", 0)
            val d = o.optInt("day", 0)
            if (name.isBlank() || m !in 1..12 || d !in 1..31) continue
            val type = o.optString("type", "birthday").trim().lowercase(Locale.US)
            val isMemorial = type == "memorial" || type == "death"
            val refYear = o.optInt("year", 0)
            val left = daysUntilGregorian(m, d, now)
            val mName = arabicMonthsGreg.getOrElse(m - 1) { "$m" }
            val yearsLabel = if (refYear > 1800) formatYearsPassed(refYear, curYear) else ""
            val title = if (isMemorial) "ذكرى وفاة $name" else name
            val leftText = when (left) {
                0 -> "اليوم"
                1 -> "غداً"
                2 -> "بعد يومين"
                in 3..10 -> "بعد $left أيام"
                else -> "بعد $left يوماً"
            }
            val sub = if (isMemorial) {
                if (yearsLabel.isNotBlank()) "$yearsLabel · $leftText" else leftText
            } else {
                if (left == 0) "اليوم" else leftText
            }
            out.add(
                NativeEventItem(
                    id = o.optString("id", "bd-$i"),
                    title = title,
                    subtitle = sub,
                    daysLeft = left,
                    dateLabel = "$d $mName",
                    category = if (isMemorial) "memorial" else "birthday",
                    isMemorial = isMemorial,
                    isToday = left == 0
                )
            )
        }
        out.sortBy { it.daysLeft }
        return out
    }
}
