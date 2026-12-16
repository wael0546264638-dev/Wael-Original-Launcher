package com.wael.tvlauncher.shared

import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.tan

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

    private val hijriMonths = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val arabicDays = arrayOf(
        "", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    fun formatArabic12h(hour24: Int, minute: Int): String {
        val period = if (hour24 >= 12) "م" else "ص"
        val h12 = hour24 % 12
        val h = if (h12 == 0) 12 else h12
        return String.format(Locale.US, "%d:%02d %s", h, minute, period)
    }

    fun formatArabic24h(hour24: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour24, minute)

    fun resolveTimeZone(timeZoneId: String): TimeZone {
        return try {
            if (timeZoneId.isBlank() || timeZoneId == "auto") TimeZone.getDefault()
            else TimeZone.getTimeZone(timeZoneId)
        } catch (_: Throwable) {
            TimeZone.getDefault()
        }
    }

    fun hijriArabicToday(timeZoneId: String = "auto"): String {
        val tz = resolveTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz)
        val dayName = arabicDays.getOrElse(cal.get(Calendar.DAY_OF_WEEK)) { "" }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val jd = if ((y > 1582) || (y == 1582 && m > 10) || (y == 1582 && m == 10 && d > 14)) {
            ((1461 * (y + 4800 + (m - 14) / 12)) / 4 +
                (367 * (m - 2 - 12 * ((m - 14) / 12))) / 12 -
                (3 * ((y + 4900 + (m - 14) / 12) / 100)) / 4 + d - 32075)
        } else {
            (367 * y - (7 * (y + 5001 + (m - 9) / 7)) / 4 + (275 * m) / 9 + d + 1729777)
        }

        val l0 = jd - 1948440 + 10632
        val n = (l0 - 1) / 10631
        var l = l0 - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hm = (24 * l) / 709
        val hd = l - (709 * hm) / 24
        val hy = 30 * n + j - 30
        val monthName = hijriMonths.getOrElse(hm - 1) { "" }
        return "$dayName · $hd $monthName $hy هـ"
    }

    fun calculate(
        lat: Double,
        lon: Double,
        timeZoneId: String,
        method: Int,
        dateMillis: Long = System.currentTimeMillis(),
        offsetsJson: String = "{}"
    ): List<PrayerTime> {
        val tz = resolveTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz)
        cal.timeInMillis = dateMillis
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val tzOffset = tz.getOffset(dateMillis) / 3600000.0

        data class Mp(val fajr: Double, val isha: Double, val ishaMin: Int, val maghribAngle: Double = 0.833)
        val methods = mapOf(
            0 to Mp(16.0, 14.0, 0, 4.0),   // Jafari
            1 to Mp(18.0, 18.0, 0),        // Karachi
            2 to Mp(15.0, 15.0, 0),        // ISNA
            3 to Mp(18.0, 17.0, 0),        // MWL
            4 to Mp(18.5, 0.0, 90),        // Makkah (Umm al-Qura)
            5 to Mp(19.5, 17.5, 0),        // Egypt
            8 to Mp(19.5, 0.0, 90),        // Gulf Region
            9 to Mp(18.0, 17.5, 0),        // Kuwait
            10 to Mp(18.0, 0.0, 90),       // Qatar
            12 to Mp(12.0, 12.0, 0),       // France
            15 to Mp(18.2, 18.2, 0),       // Dubai
            23 to Mp(19.0, 17.0, 0)        // Morocco
        )
        val mp = methods[method] ?: methods[4]!!

        val rad = Math.PI / 180.0
        val a = floor((14 - m) / 12.0).toInt()
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        val jd = d + floor((153 * mm + 2) / 5.0).toInt() + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045
        val bigD = jd - 2451545.0
        val g = 357.529 + 0.98560028 * bigD
        val q = 280.459 + 0.98564736 * bigD
        val sunL = q + 1.915 * sin(g * rad) + 0.020 * sin(2 * g * rad)
        val e = 23.439 - 0.00000036 * bigD
        val sinD = sin(e * rad) * sin(sunL * rad)
        val decl = asin(sinD) / rad
        val eqt = q / 15.0 - atan2(cos(e * rad) * sin(sunL * rad), cos(sunL * rad)) / rad / 15.0
        val noon = 12.0 + tzOffset - lon / 15.0 - eqt

        fun hourAngle(angle: Double): Double {
            val cosH = (sin(angle * rad) - sin(lat * rad) * sin(decl * rad)) /
                (cos(lat * rad) * cos(decl * rad))
            return acos(cosH.coerceIn(-1.0, 1.0)) / rad / 15.0
        }

        val fajr = noon - hourAngle(-mp.fajr)
        val sunrise = noon - hourAngle(-0.833)
        val asrAlt = atan(1.0 / (1.0 + tan(abs(lat - decl) * rad))) / rad
        val asr = noon + hourAngle(asrAlt)
        val maghrib = noon + hourAngle(-mp.maghribAngle)
        val isha = if (mp.ishaMin > 0) maghrib + mp.ishaMin / 60.0 else noon + hourAngle(-mp.isha)
        val dhuhrAdj = noon + 2.0 / 60.0

        fun toMinutes(h: Double): Int {
            var total = h * 60.0
            while (total < 0) total += 1440.0
            while (total >= 1440.0) total -= 1440.0
            return round(total).toInt()
        }

        val offsets = try { JSONObject(offsetsJson) } catch (_: Throwable) { JSONObject() }
        fun off(id: String): Int = try { offsets.optInt(id, 0).coerceIn(-15, 15) } catch (_: Throwable) { 0 }

        val specs = listOf(
            "fajr" to (toMinutes(fajr) + off("fajr")),
            "sunrise" to (toMinutes(sunrise) + off("sunrise")),
            "dhuhr" to (toMinutes(dhuhrAdj) + off("dhuhr")),
            "asr" to (toMinutes(asr) + off("asr")),
            "maghrib" to (toMinutes(maghrib) + off("maghrib")),
            "isha" to (toMinutes(isha) + off("isha"))
        )

        val out = mutableListOf<PrayerTime>()
        for ((id, minsRaw) in specs) {
            var total = minsRaw
            while (total < 0) total += 1440
            while (total >= 1440) total -= 1440
            out.add(PrayerTime(id, names[id] ?: id, total, formatArabic12h(total / 60, total % 60)))
        }
        return out
    }
}