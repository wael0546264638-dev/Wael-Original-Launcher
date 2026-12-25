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

data class HijriDateInfo(
    val year: Int,
    val month: Int,
    val day: Int,
    val monthName: String,
    val weekdayAr: String,
    val formatted: String
)

data class ImsakiyyahDay(
    val ramadanDay: Int,
    val hijriDate: String,
    val gregDate: String,
    val weekdayAr: String,
    val dateMillis: Long,
    val isToday: Boolean,
    val imsak: String,
    val imsakMinutes: Int,
    val fajr: String,
    val fajrMinutes: Int,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val maghribMinutes: Int,
    val isha: String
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

    fun formatTime(totalMinutes: Int, use24Hour: Boolean = false): String {
        val norm = ((totalMinutes % 1440) + 1440) % 1440
        val h = norm / 60
        val m = norm % 60
        return if (use24Hour) formatArabic24h(h, m) else formatArabic12h(h, m)
    }

    fun resolveTimeZone(timeZoneId: String): TimeZone {
        return try {
            if (timeZoneId.isBlank() || timeZoneId == "auto") TimeZone.getDefault()
            else TimeZone.getTimeZone(timeZoneId)
        } catch (_: Throwable) {
            TimeZone.getDefault()
        }
    }

    fun hijriDateFor(
        dateMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = "auto",
        hijriOffsetDays: Int = 0
    ): HijriDateInfo {
        val tz = resolveTimeZone(timeZoneId)
        val realCal = Calendar.getInstance(tz).apply { timeInMillis = dateMillis }
        val dayName = arabicDays.getOrElse(realCal.get(Calendar.DAY_OF_WEEK)) { "" }

        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = dateMillis
            add(Calendar.DAY_OF_MONTH, hijriOffsetDays.coerceIn(-3, 3))
        }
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
        return HijriDateInfo(
            year = hy,
            month = hm,
            day = hd,
            monthName = monthName,
            weekdayAr = dayName,
            formatted = "$dayName · $hd $monthName $hy هـ"
        )
    }

    fun hijriArabicToday(timeZoneId: String = "auto", hijriOffsetDays: Int = 0): String =
        hijriDateFor(System.currentTimeMillis(), timeZoneId, hijriOffsetDays).formatted

    fun daysUntilRamadan(timeZoneId: String = "auto", hijriOffsetDays: Int = 0): Int? {
        val tz = resolveTimeZone(timeZoneId)
        val baseCal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayInfo = hijriDateFor(baseCal.timeInMillis, timeZoneId, hijriOffsetDays)
        if (todayInfo.month == 9) return 0
        for (i in 1..400) {
            val probe = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val info = hijriDateFor(probe.timeInMillis, timeZoneId, hijriOffsetDays)
            if (info.month == 9 && info.day == 1) return i
        }
        return null
    }

    fun isShabanOrRamadan(timeZoneId: String = "auto", hijriOffsetDays: Int = 0): Boolean {
        val m = hijriDateFor(System.currentTimeMillis(), timeZoneId, hijriOffsetDays).month
        return m == 8 || m == 9
    }

    fun calculateImsakiyyah30Days(
        lat: Double,
        lon: Double,
        timeZoneId: String,
        method: Int,
        offsetsJson: String = "{}",
        imsakOffsetMinutes: Int = 10,
        hijriOffsetDays: Int = 0,
        use24Hour: Boolean = false
    ): List<ImsakiyyahDay> {
        val tz = resolveTimeZone(timeZoneId)
        val todayCal = Calendar.getInstance(tz)
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH)
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        val noonCal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentHijri = hijriDateFor(noonCal.timeInMillis, timeZoneId, hijriOffsetDays)
        val startCal = (noonCal.clone() as Calendar)
        var found = false

        if (currentHijri.month == 9) {
            for (back in 0..31) {
                val probe = (noonCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -back) }
                val h = hijriDateFor(probe.timeInMillis, timeZoneId, hijriOffsetDays)
                if (h.month == 9 && h.day == 1) {
                    startCal.timeInMillis = probe.timeInMillis
                    found = true
                    break
                }
            }
            if (!found) {
                startCal.add(Calendar.DAY_OF_MONTH, -(currentHijri.day - 1).coerceAtLeast(0))
                found = true
            }
        } else {
            for (ahead in 0..380) {
                val probe = (noonCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, ahead) }
                val h = hijriDateFor(probe.timeInMillis, timeZoneId, hijriOffsetDays)
                if (h.month == 9 && h.day == 1) {
                    startCal.timeInMillis = probe.timeInMillis
                    found = true
                    break
                }
            }
        }
        if (!found) return emptyList()

        val safeImsakOffset = imsakOffsetMinutes.coerceIn(5, 30)
        val out = mutableListOf<ImsakiyyahDay>()
        for (i in 0 until 30) {
            val dayCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val ms = dayCal.timeInMillis
            val h = hijriDateFor(ms, timeZoneId, hijriOffsetDays)
            if (i > 27 && h.month != 9) break
            val prayers = calculate(lat, lon, timeZoneId, method, ms, offsetsJson)
            val byId = prayers.associateBy { it.id }
            val fajrMin = byId["fajr"]?.minutes ?: 300
            val imsakMin = ((fajrMin - safeImsakOffset) + 1440) % 1440
            val sunriseMin = byId["sunrise"]?.minutes ?: 380
            val dhuhrMin = byId["dhuhr"]?.minutes ?: 720
            val asrMin = byId["asr"]?.minutes ?: 930
            val maghribMin = byId["maghrib"]?.minutes ?: 1080
            val ishaMin = byId["isha"]?.minutes ?: 1170

            val isToday = dayCal.get(Calendar.YEAR) == todayYear &&
                dayCal.get(Calendar.MONTH) == todayMonth &&
                dayCal.get(Calendar.DAY_OF_MONTH) == todayDay

            val gMonth = dayCal.get(Calendar.MONTH) + 1
            val gDay = dayCal.get(Calendar.DAY_OF_MONTH)
            out.add(
                ImsakiyyahDay(
                    ramadanDay = if (h.month == 9) h.day else i + 1,
                    hijriDate = "${h.day} رمضان",
                    gregDate = String.format(Locale.US, "%02d/%02d", gDay, gMonth),
                    weekdayAr = h.weekdayAr,
                    dateMillis = ms,
                    isToday = isToday,
                    imsak = formatTime(imsakMin, use24Hour),
                    imsakMinutes = imsakMin,
                    fajr = formatTime(fajrMin, use24Hour),
                    fajrMinutes = fajrMin,
                    sunrise = formatTime(sunriseMin, use24Hour),
                    dhuhr = formatTime(dhuhrMin, use24Hour),
                    asr = formatTime(asrMin, use24Hour),
                    maghrib = formatTime(maghribMin, use24Hour),
                    maghribMinutes = maghribMin,
                    isha = formatTime(ishaMin, use24Hour)
                )
            )
        }
        return out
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
        val dhuhrAdj = noon

        fun toMinutes(h: Double): Int {
            var total = h * 60.0
            while (total < 0) total += 1440.0
            while (total >= 1440.0) total -= 1440.0
            return round(total).toInt()
        }

        val offsets = try { JSONObject(offsetsJson) } catch (_: Throwable) { JSONObject() }
        fun off(id: String): Int = try { offsets.optInt(id, 0).coerceIn(-10, 10) } catch (_: Throwable) { 0 }

        val specs = listOf(
            "fajr" to (toMinutes(fajr) + 2 + off("fajr")),
            "sunrise" to (toMinutes(sunrise) + 2 + off("sunrise")),
            "dhuhr" to (toMinutes(dhuhrAdj) + 2 + off("dhuhr")),
            "asr" to (toMinutes(asr) + 2 + off("asr")),
            "maghrib" to (toMinutes(maghrib) + 2 + off("maghrib")),
            "isha" to (toMinutes(isha) + 2 + off("isha"))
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