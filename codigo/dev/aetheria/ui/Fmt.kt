package dev.aetheria.ui

import dev.aetheria.L
import java.time.Instant
import dev.aetheria.R
import java.time.LocalDate
import dev.aetheria.data.DistanceUnit
import java.time.ZoneId
import dev.aetheria.data.PrecipUnit
import java.time.format.DateTimeFormatter
import dev.aetheria.data.PressureUnit
import java.time.format.TextStyle
import dev.aetheria.data.Settings
import java.util.Locale
import dev.aetheria.data.TempUnit
import kotlin.math.roundToInt
import dev.aetheria.data.WindUnit

/**
 * Unit conversion and text formatting for weather values.
 *
 * Every value coming in is metric, as Open-Meteo returns it; every value
 * going out is rendered in the units the user picked in Settings. The
 * dash "–" is the single placeholder for a missing value, so callers
 * never have to special-case NaN themselves.
 */
class Fmt(val s: Settings, val zone: ZoneId) {
    private val locale: Locale = Locale.getDefault()
    private val missing = "–"

    private companion object {
        val WIND_LABELS = mapOf(
            WindUnit.KMH to "km/h",
            WindUnit.MS to "m/s",
            WindUnit.MPH to "mph",
            WindUnit.KN to "kn",
        )
        val PRESSURE_LABELS = mapOf(
            PressureUnit.HPA to "hPa",
            PressureUnit.INHG to "inHg",
            PressureUnit.MMHG to "mmHg",
        )
    }

    // -- temperature -------------------------------------------------------

    fun tempValue(c: Double): Double =
        if (s.tempUnit == TempUnit.F) c * 9.0 / 5.0 + 32.0 else c

    fun temp(c: Double): String =
        if (!c.isFinite()) missing else "${tempValue(c).roundToInt()}°"

    // -- wind ---------------------------------------------------------------

    fun windValue(kmh: Double): Double = kmh * when (s.windUnit) {
        WindUnit.KMH -> 1.0
        WindUnit.MS -> 1.0 / 3.6
        WindUnit.MPH -> 0.621371
        WindUnit.KN -> 0.539957
    }

    val windUnit: String get() = WIND_LABELS.getValue(s.windUnit)

    fun windNum(kmh: Double): String =
        if (!kmh.isFinite()) missing else windValue(kmh).roundToInt().toString()

    fun wind(kmh: Double): String =
        // Without the guard a missing wind came out as "– km/h" (windNum
        // returns the dash, then the unit was appended anyway) — the
        // class promises the dash alone for a missing value.
        if (!kmh.isFinite()) missing else "${windNum(kmh)} $windUnit"

    // -- precipitation ------------------------------------------------------

    fun precip(mm: Double): String {
        if (!mm.isFinite()) return missing
        if (s.precipUnit == PrecipUnit.IN) return String.format(locale, "%.2f in", mm / 25.4)
        if (mm > 0.0 && mm < 0.1) return "<0.1 mm"
        return String.format(locale, "%.1f mm", mm)
    }

    // -- pressure -----------------------------------------------------------

    fun pressureValue(hpa: Double): Double = hpa * when (s.pressureUnit) {
        PressureUnit.HPA -> 1.0
        PressureUnit.INHG -> 0.02953
        PressureUnit.MMHG -> 0.750062
    }

    val pressureUnit: String get() = PRESSURE_LABELS.getValue(s.pressureUnit)

    fun pressureNum(hpa: Double): String {
        if (!hpa.isFinite()) return missing
        val value = pressureValue(hpa)
        return if (s.pressureUnit == PressureUnit.INHG) String.format(locale, "%.2f", value)
        else value.roundToInt().toString()
    }

    // -- distance -----------------------------------------------------------

    private val imperial: Boolean get() = s.distanceUnit == DistanceUnit.MI

    val distanceUnit: String get() = if (imperial) "mi" else "km"

    fun distanceNum(m: Double): String {
        if (!m.isFinite()) return missing
        val v = if (imperial) m / 1609.34 else m / 1000.0
        return if (v < 10.0) String.format(locale, "%.1f", v) else v.roundToInt().toString()
    }

    fun distance(m: Double): String =
        // Without the guard a missing distance came out as "– km" (the
        // same class as EW-1 "– km/h" and EZ-2 "– hPa"): the dash alone
        // is the placeholder, never dash + unit.
        if (!m.isFinite()) missing else "${distanceNum(m)} $distanceUnit"

    // -- percentages and durations ------------------------------------------

    fun pct(v: Double): String = if (!v.isFinite()) missing else "${v.roundToInt()}%"

    fun duration(seconds: Double): String {
        // A negative or non-finite duration is bad data, not a duration:
        // without this, -90 s came out as "0h -1m" and ∞ as "35791394h 7m".
        if (!seconds.isFinite() || seconds < 0) return missing
        val minutes = (seconds / 60.0).roundToInt()
        return L.s(R.string.m_duration_hm, minutes / 60, minutes % 60)
    }

    // -- dates and times -----------------------------------------------------

    private val timePattern = if (s.use24h) "HH:mm" else "h:mm a"
    private val hourPattern = if (s.use24h) "HH:mm" else "h a"

    // Formatters are immutable and thread-safe; building one per call
    // (ofPattern parses the pattern and loads locale data) showed up in
    // every list that prints times. Build them once per Fmt.
    private val timeFormatter = DateTimeFormatter.ofPattern(timePattern, locale)
    private val hourFormatter = DateTimeFormatter.ofPattern(hourPattern, locale)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", locale)

    private fun at(epoch: Long) = Instant.ofEpochSecond(epoch).atZone(zone)

    fun time(epoch: Long): String =
        if (epoch == 0L) missing else timeFormatter.format(at(epoch))

    fun hour(epoch: Long): String =
        if (epoch == 0L) missing else hourFormatter.format(at(epoch))

    fun localDate(epoch: Long): LocalDate = at(epoch).toLocalDate()

    /**
     * Today's date in the place's zone, from the device clock — not
     * from the model's current hour (see DT/FA-1): a forecast fetched
     * at 23:55 and read at 00:05 would otherwise put "today" = yesterday.
     */
    fun today(): LocalDate = localDate(System.currentTimeMillis() / 1000)

    fun dayName(date: LocalDate, today: LocalDate): String {
        if (date == today) return L.s(R.string.m_today)
        if (date == today.plusDays(1)) return L.s(R.string.m_tomorrow)
        return date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
    }

    fun shortDate(date: LocalDate): String = shortDateFormatter.format(date)
}
