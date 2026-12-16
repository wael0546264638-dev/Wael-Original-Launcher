package com.wael.tvlauncher.shared

import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

data class PrayerTime(
    val id: String,
    val name: String,
    val minutes: Int,
    val adhan: String
)

object PrayerTimeCalculator {
    private val names = mapOf(
        "fajr" to "الفجر",
        "sunrise" to "الشروق",
        "dhuhr" to "الظهر",
        "asr" to "العصر",
        "maghrib" to "المغرب",
        "isha" to "العشاء"
    )

    fun formatArabic12h(hour24: Int, minute: Int): String {
        val period = if (hour24 >= 12) "م" else "ص"
        val h12 = hour24 % 12
        val h = if (h12 == 0) 12 else h12
        return String.format("%d:%02d %s", h, minute, period)
    }

    fun calculate(
        lat: Double,
        lon: Double,
        timeZoneId: String,
        method: Int,
        dateMillis: Long = System.currentTimeMillis(),
        offsetsJson: String = "{}"
    ): List<PrayerTime> {
        val tz = try {
            if (timeZoneId.isBlank() || timeZoneId == "auto") TimeZone.getDefault() else TimeZone.getTimeZone(timeZoneId)
        } catch (t: Throwable) { TimeZone.getDefault() }
        val cal = Calendar.getInstance(tz)
        cal.timeInMillis = dateMillis
        // date in tz
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val tzOffset = tz.getOffset(dateMillis) / 3600000.0

        // method params
        data class Mp(val fajr: Double, val isha: Double, val ishaMin: Int)
        val methods = mapOf(
            0 to Mp(16.0, 14.0, 0),
            1 to Mp(18.0, 18.0, 0),
            2 to Mp(15.0, 15.0, 0),
            3 to Mp(18.0, 17.0, 0),
            4 to Mp(18.5, 0.0, 90),
            5 to Mp(19.5, 17.5, 0)
        )
        val mp = methods[method] ?: methods[4]!!

        val rad = Math.PI / 180.0
        // Julian date
        val a = floor((14 - m) / 12.0).toInt()
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        val jd = d + floor((153 * mm + 2) / 5.0).toInt() + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045
        val D = jd - 2451545.0
        val g = 357.529 + 0.98560028 * D
        val q = 280.459 + 0.98564736 * D
        val L = q + 1.915 * sin(g * rad) + 0.020 * sin(2 * g * rad)
        val e = 23.439 - 0.00000036 * D
        val sinD = sin(e * rad) * sin(L * rad)
        val decl = asin(sinD) / rad
        val eqt = q / 15.0 - atan2(cos(e * rad) * sin(L * rad), cos(L * rad)) / rad / 15.0
        val noon = 12.0 + tzOffset - lon / 15.0 - eqt

        fun hourAngle(angle: Double): Double {
            val cosH = (sin(angle * rad) - sin(lat * rad) * sin(decl * rad)) /
                (cos(lat * rad) * cos(decl * rad))
            val clamped = cosH.coerceIn(-1.0, 1.0)
            return acos(clamped) / rad / 15.0
        }

        val fajr = noon - hourAngle(-mp.fajr)
        val sunrise = noon - hourAngle(-0.833)
        val asrAlt = atan(1.0 / (1.0 + tan(abs(lat - decl) * rad))) / rad
        val asr = noon + hourAngle(asrAlt)
        val maghrib = noon + hourAngle(-0.833)
        val isha = if (mp.ishaMin > 0) maghrib + mp.ishaMin / 60.0 else noon + hourAngle(-mp.isha)
        val dhuhrAdj = noon + 2.0 / 60.0

        fun toMinutes(h: Double): Int {
            var total = h * 60.0
            while (total < 0) total += 1440.0
            while (total >= 1440.0) total -= 1440.0
            return kotlin.math.round(total).toInt()
        }

        val offsets = try { JSONObject(offsetsJson) } catch (t: Throwable) { JSONObject() }
        fun off(id: String): Int = try { offsets.optInt(id, 0).coerceIn(-15, 15) } catch (t: Throwable) { 0 }

        val specs = listOf(
            Triple("fajr", toMinutes(fajr) + off("fajr"), 20),
            Triple("sunrise", toMinutes(sunrise) + off("sunrise"), 0),
            Triple("dhuhr", toMinutes(dhuhrAdj) + off("dhuhr"), 15),
            Triple("asr", toMinutes(asr) + off("asr"), 20),
            Triple("maghrib", toMinutes(maghrib) + off("maghrib"), 10),
            Triple("isha", toMinutes(isha) + off("isha"), 15)
        )

        val out = mutableListOf<PrayerTime>()
        for (s in specs) {
            var total = s.second
            while (total < 0) total += 1440
            while (total >= 1440) total -= 1440
            val hh = total / 60
            val mm = total % 60
            out.add(PrayerTime(s.first, names[s.first] ?: s.first, total, formatArabic12h(hh, mm)))
        }
        return out
    }
}