package com.somethingtv.launcher

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class City(val name: String, val lat: Double, val lon: Double, val utcOffset: Int)

// Offsets are WIB (+7), WITA (+8) and WIT (+9).
val CITIES = listOf(
    City("Banda Aceh", 5.5483, 95.3238, 7),
    City("Medan", 3.5952, 98.6722, 7),
    City("Padang", -0.9471, 100.4172, 7),
    City("Pekanbaru", 0.5071, 101.4478, 7),
    City("Batam", 1.0456, 104.0305, 7),
    City("Jambi", -1.6101, 103.6131, 7),
    City("Palembang", -2.9761, 104.7754, 7),
    City("Bengkulu", -3.8004, 102.2655, 7),
    City("Bandar Lampung", -5.3971, 105.2668, 7),
    City("Serang", -6.1200, 106.1503, 7),
    City("Tangerang", -6.1783, 106.6319, 7),
    City("Jakarta", -6.2088, 106.8456, 7),
    City("Bekasi", -6.2383, 106.9756, 7),
    City("Depok", -6.4025, 106.7942, 7),
    City("Bogor", -6.5971, 106.8060, 7),
    City("Bandung", -6.9175, 107.6191, 7),
    City("Cirebon", -6.7320, 108.5523, 7),
    City("Tasikmalaya", -7.3274, 108.2207, 7),
    City("Semarang", -6.9667, 110.4167, 7),
    City("Yogyakarta", -7.7956, 110.3695, 7),
    City("Solo", -7.5755, 110.8243, 7),
    City("Surabaya", -7.2575, 112.7521, 7),
    City("Malang", -7.9666, 112.6326, 7),
    City("Pontianak", -0.0263, 109.3425, 7),
    City("Palangka Raya", -2.2161, 113.9135, 7),
    City("Denpasar", -8.6705, 115.2126, 8),
    City("Mataram", -8.5833, 116.1167, 8),
    City("Kupang", -10.1772, 123.6070, 8),
    City("Banjarmasin", -3.3186, 114.5944, 8),
    City("Balikpapan", -1.2379, 116.8529, 8),
    City("Samarinda", -0.5022, 117.1536, 8),
    City("Makassar", -5.1477, 119.4327, 8),
    City("Palu", -0.8917, 119.8707, 8),
    City("Kendari", -3.9985, 122.5130, 8),
    City("Manado", 1.4748, 124.8421, 8),
    City("Gorontalo", 0.5435, 123.0568, 8),
    City("Ambon", -3.6954, 128.1814, 9),
    City("Ternate", 0.7893, 127.3772, 9),
    City("Sorong", -0.8762, 131.2558, 9),
    City("Jayapura", -2.5337, 140.7181, 9),
)

/** Twilight angles; [ishaMinutes] replaces the Isha angle when set (Umm al-Qura). */
enum class Method(val label: String, val fajr: Double, val isha: Double, val ishaMinutes: Int? = null, val ihtiyat: Int = 0) {
    KEMENAG("Kemenag RI", 20.0, 18.0, ihtiyat = 2),
    MWL("Muslim World League", 18.0, 17.0),
    EGYPT("Egyptian", 19.5, 17.5),
    KARACHI("Karachi", 18.0, 18.0),
    UMM_AL_QURA("Umm al-Qura", 18.5, 0.0, ishaMinutes = 90),
}

val PRAYER_NAMES = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

/** Today's six times for [city], in the city's local time. Shafi'i Asr. */
fun prayerTimes(city: City, method: Method, date: LocalDate): List<LocalTime> {
    val jd = julian(date) - city.lon / (15 * 24)
    val lat = city.lat
    // PrayTimes.org approach: two passes, each refining from the previous estimate.
    var t = doubleArrayOf(5.0, 6.0, 12.0, 13.0, 18.0, 18.0, 18.0)
    repeat(2) {
        val d = t.map { it / 24 }
        t = doubleArrayOf(
            sunAngleTime(jd, lat, method.fajr, d[0], ccw = true),
            sunAngleTime(jd, lat, 0.833, d[1], ccw = true),
            midDay(jd, d[2]),
            asrTime(jd, lat, d[3]),
            sunAngleTime(jd, lat, 0.833, d[4], ccw = false),
            sunAngleTime(jd, lat, method.isha, d[5], ccw = false),
            0.0,
        )
    }
    val shift = city.utcOffset - city.lon / 15
    val hours = t.take(6).map { it + shift }.toMutableList()
    method.ishaMinutes?.let { hours[5] = hours[4] + it / 60.0 }
    return hours.mapIndexed { i, h ->
        // Kemenag adds a safety margin (ihtiyat) to every time except sunrise, which it subtracts.
        val margin = if (i == 1) -method.ihtiyat else method.ihtiyat
        val minutes = Math.floorMod(Math.round(h * 60).toInt() + margin, 24 * 60)
        LocalTime.of(minutes / 60, minutes % 60)
    }
}

data class NextPrayer(val name: String, val time: LocalTime, val tomorrow: Boolean)

/** The next of Fajr, Dhuhr, Asr, Maghrib, Isha after [now] (sunrise is not a prayer). */
fun nextPrayer(city: City, method: Method, now: LocalDateTime): NextPrayer {
    val today = prayerTimes(city, method, now.toLocalDate())
    for (i in listOf(0, 2, 3, 4, 5)) {
        if (today[i].isAfter(now.toLocalTime())) return NextPrayer(PRAYER_NAMES[i], today[i], false)
    }
    val fajr = prayerTimes(city, method, now.toLocalDate().plusDays(1))[0]
    return NextPrayer(PRAYER_NAMES[0], fajr, true)
}

private fun julian(date: LocalDate): Double {
    var y = date.year
    var m = date.monthValue
    if (m <= 2) { y -= 1; m += 12 }
    val a = floor(y / 100.0)
    val b = 2 - a + floor(a / 4)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + date.dayOfMonth + b - 1524.5
}

private fun dsin(d: Double) = sin(Math.toRadians(d))
private fun dcos(d: Double) = cos(Math.toRadians(d))
private fun dtan(d: Double) = tan(Math.toRadians(d))
private fun fix(a: Double, b: Double) = (a - b * floor(a / b)).let { if (it < 0) it + b else it }

/** Sun declination (degrees) and equation of time (hours). */
private fun sunPosition(jd: Double): Pair<Double, Double> {
    val d = jd - 2451545.0
    val g = fix(357.529 + 0.98560028 * d, 360.0)
    val q = fix(280.459 + 0.98564736 * d, 360.0)
    val l = fix(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360.0)
    val e = 23.439 - 0.00000036 * d
    val ra = fix(Math.toDegrees(atan2(dcos(e) * dsin(l), dcos(l))) / 15, 24.0)
    val decl = Math.toDegrees(asin(dsin(e) * dsin(l)))
    val eqt = q / 15 - ra
    return decl to eqt
}

private fun midDay(jd: Double, t: Double): Double = fix(12 - sunPosition(jd + t).second, 24.0)

private fun sunAngleTime(jd: Double, lat: Double, angle: Double, t: Double, ccw: Boolean): Double {
    val decl = sunPosition(jd + t).first
    val noon = midDay(jd, t)
    val cosH = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))
    val h = Math.toDegrees(acos(cosH.coerceIn(-1.0, 1.0))) / 15
    return noon + if (ccw) -h else h
}

private fun asrTime(jd: Double, lat: Double, t: Double): Double {
    val decl = sunPosition(jd + t).first
    val angle = -Math.toDegrees(atan(1 / (1 + dtan(abs(lat - decl)))))
    return sunAngleTime(jd, lat, angle, t, ccw = false)
}
