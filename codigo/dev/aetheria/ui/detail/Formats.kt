package dev.aetheria.ui.detail

import dev.aetheria.L
import java.time.LocalDate
import dev.aetheria.R
import java.time.format.DateTimeFormatter
import dev.aetheria.data.DistanceUnit
import java.time.format.TextStyle
import dev.aetheria.data.PrecipUnit
import java.time.temporal.ChronoUnit
import dev.aetheria.data.TempUnit
import java.util.Locale
import dev.aetheria.ui.Fmt
import kotlin.math.abs
import java.time.Instant
import kotlin.math.roundToInt

/**
 * Extra formatting for the detail screens, as extensions on [Fmt] so the
 * core class stays small. All inputs are metric (metres, centimetres,
 * km/h, kilometres) unless the name says otherwise.
 */

/** Default locale, re-read on every use so a locale change applies immediately. */
private val loc: Locale
    get() = Locale.getDefault()
private val Fmt.miles: Boolean get() = s.distanceUnit == DistanceUnit.MI
private val missing = "–"

// -- heights and distances --------------------------------------------------

/** Wave height in metres, or feet when distances are in miles. */
fun Fmt.waveValue(m: Double): Double = if (miles) m * 3.28084 else m

val Fmt.waveUnit: String get() = if (miles) "ft" else "m"

fun Fmt.waveNum(m: Double): String {
    if (!m.isFinite()) return missing
    if (!miles) return String.format(loc, "%.1f", m)
    val feet = waveValue(m)
    return if (abs(feet) < 10.0) String.format(loc, "%.1f", feet) else feet.roundToInt().toString()
}

fun Fmt.wave(m: Double): String =
    if (!m.isFinite()) missing else "${waveNum(m)} $waveUnit"

/** Signed tide height, e.g. "+1.2 m" or "−0.8 ft". */
fun Fmt.tide(m: Double): String =
    if (!m.isFinite()) missing else (if (m >= 0) "+" else "−") + waveNum(abs(m)) + " " + waveUnit

/** Fresh snow: centimetres, or inches when precipitation is in inches. */
fun Fmt.snow(cm: Double): String {
    if (!cm.isFinite()) return missing
    if (s.precipUnit == PrecipUnit.IN) return String.format(loc, "%.1f in", cm / 2.54)
    if (cm > 0.0 && cm < 0.1) return "<0.1 cm"
    if (cm < 10.0) return String.format(loc, "%.1f cm", cm)
    return "${cm.roundToInt()} cm"
}

/** Height above sea level, rounded to the nearest 10 m / 10 ft. */
fun Fmt.altitude(m: Double): String = when {
    // ∞ used to overflow here: roundToInt() clamps to Int.MAX_VALUE and
    // * 10 wraps around, so +∞ came out as "-10 ft".
    !m.isFinite() -> missing
    miles -> "${(m * 3.28084 / 10.0).roundToInt() * 10} ft"
    else -> "${(m / 10.0).roundToInt() * 10} m"
}

/** A distance given in kilometres, rendered in the user's distance unit. */
fun Fmt.km(km: Double): String = distance(km * 1000.0)

// -- relative times ---------------------------------------------------------

/** Signed "4 min 12 s" style change, e.g. "+2 min 30 s". */
fun signedMinutes(seconds: Double): String {
    if (!seconds.isFinite()) return missing
    val sign = if (seconds >= 0) "+" else "−"
    val total = abs(seconds).roundToInt()
    val minutes = total / 60
    val secs = total % 60
    if (minutes == 0) return L.s(R.string.dt_signed_s, sign, secs)
    if (minutes >= 60) return L.s(R.string.dt_signed_h_min, sign, minutes / 60, minutes % 60)
    return L.s(R.string.dt_signed_min_s, sign, minutes, secs)
}

fun Fmt.weekday(epoch: Long): String =
    Instant.ofEpochSecond(epoch).atZone(zone).dayOfWeek.getDisplayName(TextStyle.SHORT, loc)

fun Fmt.longDate(date: LocalDate): String =
    DateTimeFormatter.ofPattern("EEE d MMM", loc).format(date)

fun Fmt.dateOf(epoch: Long): String =
    localDate(epoch).let { longDate(it) }

/** "Today 14:20", "Tomorrow 03:10", "Yesterday 22:05" or "Thu 14:20". */
fun Fmt.whenText(epoch: Long, now: Long): String {
    if (epoch == 0L) return missing
    val day = localDate(epoch)
    val today = localDate(now)
    val t = time(epoch)
    if (day == today) return L.s(R.string.dt_when_today, t)
    if (day == today.plusDays(1)) return L.s(R.string.dt_when_tomorrow, t)
    if (day == today.minusDays(1)) return L.s(R.string.dt_when_yesterday, t)
    return L.s(R.string.dt_when_day, weekday(epoch), t)
}

/** Relative day count: "today", "tomorrow" or "in N days". */
fun Fmt.inDays(epoch: Long, now: Long): String {
    val days = ChronoUnit.DAYS.between(localDate(now), localDate(epoch))
    if (days == 0L) return L.s(R.string.dt_today_lc)
    if (days == 1L) return L.s(R.string.dt_tomorrow_lc)
    return L.p(R.plurals.dt_in_days, days.toInt())
}

// -- misc -------------------------------------------------------------------

/** Compass bearing with degrees: "SW 236°". */
fun bearing(deg: Double): String {
    if (!deg.isFinite()) return missing
    // Round to the nearest degree inside 0..359: 359.6° used to print "N 360°".
    val rounded = (((deg % 360) + 360) % 360).roundToInt() % 360
    return "${dev.aetheria.data.WeatherInfo.compass(deg)} $rounded°"
}

/** A 0..1 fraction as a percentage: "42%". */
fun pctOf(v: Double): String = if (!v.isFinite()) missing else "${(v * 100.0).roundToInt()}%"

/** A signed temperature difference with one decimal, e.g. "+1.5°". */
fun Fmt.tempDelta(c: Double): String {
    if (!c.isFinite()) return missing
    val v = if (s.tempUnit == TempUnit.F) c * 9.0 / 5.0 else c
    val rounded = (v * 10.0).roundToInt() / 10.0
    return (if (rounded >= 0) "+" else "−") + String.format(loc, "%.1f", abs(rounded)) + "°"
}
