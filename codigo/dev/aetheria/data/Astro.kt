package dev.aetheria.data

import androidx.annotation.StringRes
import kotlin.math.acos
import dev.aetheria.L
import java.time.Instant
import kotlin.math.asin
import dev.aetheria.R
import java.time.LocalDate
import kotlin.math.atan2
import java.time.ZoneId
import kotlin.math.cos
import java.time.ZoneOffset
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.tan
import kotlin.math.abs

// Sun and moon astronomy computed on the device (no network).
// Sun: NOAA / Meeus low-precision solar coordinates (~0.01°). Moon: Meeus ch. 47 main terms (~0.05°).
// Times are epoch seconds; 0 means "doesn't happen" (e.g. polar day/night).
object Astro {
    const val SYNODIC = 29.530588853
    private const val AU_KM = 149_597_870.7
    private const val RAD = PI / 180
    private const val DEG = 180 / PI
    /** Julian day of the Unix epoch (1970-01-01 00:00 UTC). */
    private const val JD_UNIX_EPOCH = 2440587.5

    private fun jd(epochSec: Long): Double = epochSec / 86400.0 + JD_UNIX_EPOCH
    private fun jd(epochSec: Double): Double = epochSec / 86400.0 + JD_UNIX_EPOCH
    private fun epochOf(jd: Double): Long = ((jd - JD_UNIX_EPOCH) * 86400).toLong()
    private fun wrap360(d: Double): Double = ((d % 360) + 360) % 360
    private fun sinD(degrees: Double): Double = sin(degrees * RAD)
    private fun cosD(degrees: Double): Double = cos(degrees * RAD)

    /** A sky position: height above the horizon and bearing from north. */
    data class Position(val altitude: Double, val azimuth: Double)

    /** Greenwich mean sidereal time, degrees. */
    private fun sidereal(jd: Double): Double {
        val centuries = (jd - 2451545.0) / 36525
        val angle = 280.46061837 + 360.98564736629 * (jd - 2451545.0) +
            centuries * centuries * (0.000387933 - centuries / 38710000)
        return wrap360(angle)
    }

    /** Equatorial (RA/Dec) → horizontal (alt/az, azimuth from north, clockwise). */
    private fun toHorizontal(ra: Double, dec: Double, jd: Double, lat: Double, lon: Double): Position {
        val hourAngle = wrap360(sidereal(jd) + lon - ra)
        // asin fora de [-1, 1] dá NaN: o argumento é matematicamente ≤ 1,
        // mas o arredondamento pode passar um pouco de 1 com o objeto
        // perto do zênite/nadir — e um NaN aqui envenenava a carta do
        // céu (posição NaN nunca passa nos filtros de visibilidade).
        // O mesmo guarda que altAzToRaDec (RA) já usa.
        val alt = asin((sinD(lat) * sinD(dec) + cosD(lat) * cosD(dec) * cosD(hourAngle)).coerceIn(-1.0, 1.0)) * DEG
        val az = wrap360(
            atan2(sinD(hourAngle), cosD(hourAngle) * sinD(lat) - tan(dec * RAD) * cosD(lat)) * DEG + 180,
        )
        val position = Position(alt, az)
        return position
    }

    // ---- Sun

    /** Solar ephemeris at one instant: equatorial coordinates, ecliptic longitude, distance, equation of time. */
    private class SolarEphemeris(
        val rightAscension: Double,
        val declination: Double,
        val longitude: Double,
        val distanceKm: Double,
        val equationOfTimeMin: Double,
    )

    private fun solarEphemeris(jd: Double): SolarEphemeris {
        val t = (jd - 2451545.0) / 36525
        val meanLongitude = wrap360(280.46646 + t * (36000.76983 + t * 0.0003032))
        val anomaly = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val eccentricity = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val centre = sinD(anomaly) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sinD(2 * anomaly) * (0.019993 - 0.000101 * t) + sinD(3 * anomaly) * 0.000289
        val trueLongitude = meanLongitude + centre
        val trueAnomaly = anomaly + centre
        val radiusAu = 1.000001018 * (1 - eccentricity * eccentricity) / (1 + eccentricity * cosD(trueAnomaly))
        val omega = 125.04 - 1934.136 * t
        val apparentLongitude = trueLongitude - 0.00569 - 0.00478 * sinD(omega)
        val meanObliquity = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60) / 60
        val obliquity = meanObliquity + 0.00256 * cosD(omega)
        val ra = wrap360(atan2(cosD(obliquity) * sinD(apparentLongitude), cosD(apparentLongitude)) * DEG)
        val dec = asin(sinD(obliquity) * sinD(apparentLongitude)) * DEG
        // Equation of time (minutes).
        val y = tan(obliquity / 2 * RAD).let { it * it }
        val l0 = meanLongitude * RAD
        val m = anomaly * RAD
        val eot = 4 * DEG * (
            y * sin(2 * l0) - 2 * eccentricity * sin(m) + 4 * eccentricity * y * sin(m) * cos(2 * l0) -
                0.5 * y * y * sin(4 * l0) - 1.25 * eccentricity * eccentricity * sin(2 * m)
            )
        val ephemeris = SolarEphemeris(ra, dec, wrap360(apparentLongitude), radiusAu * AU_KM, eot)
        return ephemeris
    }

    /** Sun altitude/azimuth (degrees) at [epochSec]; altitude without a refraction correction. */
    fun sunPosition(epochSec: Long, lat: Double, lon: Double): Position {
        val j = jd(epochSec)
        val ephemeris = solarEphemeris(j)
        return toHorizontal(ephemeris.rightAscension, ephemeris.declination, j, lat, lon)
    }

    /** Sun RA/Dec (degrees) at [epochSec]. */
    fun sunRaDec(epochSec: Long): Pair<Double, Double> {
        val s = solarEphemeris(jd(epochSec))
        return s.rightAscension to s.declination
    }

    /** Moon RA/Dec (degrees) at [epochSec]. Same pattern as [sunRaDec]. */
    fun moonRaDec(epochSec: Long): Pair<Double, Double> {
        val m = lunarCoords(jd(epochSec))
        return m.rightAscension to m.declination
    }

    data class Window(val start: Long, val end: Long)

    /** The sun's events for one local calendar day. */
    data class SunDay(
        val date: LocalDate,
        /** First light: civil dawn, sun 6° below the horizon. */
        val firstLight: Long,
        val sunset: Long,
        val sunrise: Long,
        val solarNoon: Long,
        /** Last light: civil dusk. */
        val lastLight: Long,
        /** Nautical dawn/dusk (sun 12° below the horizon). */
        val nauticalDawn: Long,
        val nauticalDusk: Long,
        /** Astronomical dawn/dusk (sun 18° below the horizon). */
        val astroDawn: Long,
        val astroDusk: Long,
        /**
         * Golden hour (sun 0–6° above the horizon), morning and evening.
         * Null when the sun never enters the band that day; a partial
         * window (sun rises but never reaches +6°, polar day dipping
         * into the band) is limited to solar noon/midnight instead of
         * carrying an epoch-0 end.
         */
        val goldenMorning: Window?,
        val goldenEvening: Window?,
        /** Blue hour (sun 4–8° below the horizon), morning and evening. Null/limited as above. */
        val blueMorning: Window?,
        val blueEvening: Window?,
        /** Seconds between sunrise and sunset (0 in polar night, 86400 in polar day). */
        val daylight: Double,
        /** Sun height above the horizon at solar noon, degrees. */
        val noonElevation: Double,
        val polarDay: Boolean,
        /** Compass bearing of sunrise / sunset, degrees from north. */
        val riseAzimuth: Double,
        val polarNight: Boolean,
        val setAzimuth: Double,
    )

    // Julian day when the sun's centre reaches altitude [altitudeDeg] on the
    // [rising] or setting side of solar noon [noonJd]. Null when it never does
    // (the sun stays above or below that altitude all day).
    private fun eventTime(noonJd: Double, lat: Double, lon: Double, altitudeDeg: Double, rising: Boolean): Double? =
        (1..3).fold(noonJd as Double?) { t, _ ->
            t?.let { refineEventTime(it, noonJd, lat, lon, altitudeDeg, rising) }
        }

    /** One refinement step for an event time, or null when the sun never reaches the altitude. */
    private fun refineEventTime(t: Double, noonJd: Double, lat: Double, lon: Double, altitudeDeg: Double, rising: Boolean): Double? {
        val dec = solarEphemeris(t).declination
        val cosH = (sinD(altitudeDeg) - sinD(lat) * sinD(dec)) / (cosD(lat) * cosD(dec))
        if (cosH < -1 || cosH > 1) return null
        val hourAngle = acos(cosH) * DEG
        return noonJd + (if (rising) -hourAngle else hourAngle) / 360.0
    }

    /**
     * Julian day of solar noon on [date] at longitude [lon].
     *
     * Without [zone] the noon is anchored on midnight UTC of [date] (the
     * previous behaviour). With [zone] it is anchored on the local day:
     * solar noon is localMidnight + ((N − M) mod 1440) minutes, with
     * N = 720 − 4λ − EoT (minutes from UTC midnight to solar noon) and
     * M = −offsetMin. The UTC anchor breaks where the zone offset is
     * more than 12 h away from the longitude — e.g. Apia, Samoa
     * (lon −171.77, UTC+13): the noon it found belonged to the next
     * local day, so sunDay(2026-12-10) returned the 11 Dec sunrise.
     *
     * The offset is the one at local midnight, not at local noon: the
     * anchor is local midnight, so noon − localMidnight = N + offset.
     * Using the noon offset would move the anchor by the clock jump on
     * a DST transition day (verified: Sydney 2026-10-04 would give
     * sunrise 07:28 instead of 06:28). Counting absolute minutes from
     * local midnight puts the noon inside the local day even then.
     */
    private fun noonJd(date: LocalDate, lon: Double, zone: ZoneId? = null): Double {
        if (zone == null) {
            val midnight = date.atStartOfDay().toEpochSecond(ZoneOffset.UTC).toDouble()
            val firstNoon = midnight + (720 - 4 * lon) * 60
            return jd(refineNoon(midnight, lon, refineNoon(midnight, lon, firstNoon)))
        }
        val localMidnight = date.atStartOfDay(zone).toEpochSecond().toDouble()
        val offsetMin = zone.rules.getOffset(Instant.ofEpochSecond(localMidnight.toLong())).totalSeconds / 60.0
        val firstNoon = localMidnight + wrap1440(720 - 4 * lon + offsetMin) * 60
        return jd(refineNoonZoned(localMidnight, lon, offsetMin, refineNoonZoned(localMidnight, lon, offsetMin, firstNoon)))
    }

    /** One refinement of the noon estimate using the equation of time. */
    private fun refineNoon(midnight: Double, lon: Double, noon: Double): Double =
        midnight + (720 - 4 * lon - solarEphemeris(jd(noon)).equationOfTimeMin) * 60

    /** One refinement of the noon estimate anchored on the local day (see [noonJd]). */
    private fun refineNoonZoned(localMidnight: Double, lon: Double, offsetMin: Double, noon: Double): Double {
        val minutes = 720 - 4 * lon - solarEphemeris(jd(noon)).equationOfTimeMin + offsetMin
        return localMidnight + wrap1440(minutes) * 60
    }

    /** Minutes wrapped into [0, 1440): the noon of the local day, not the neighbouring one. */
    private fun wrap1440(minutes: Double): Double = ((minutes % 1440) + 1440) % 1440

    /** The sun events for the local calendar [date] at [lat]/[lon]. */
    fun sunDay(date: LocalDate, lat: Double, lon: Double, zone: ZoneId? = null): SunDay {
        val noon = noonJd(date, lon, zone)
        val ephemeris = solarEphemeris(noon)
        val noonPos = toHorizontal(ephemeris.rightAscension, ephemeris.declination, noon, lat, lon)
        val rise = eventTime(noon, lat, lon, -0.833, true)
        val set = eventTime(noon, lat, lon, -0.833, false)
        val dawn = eventTime(noon, lat, lon, -6.0, true)
        val dusk = eventTime(noon, lat, lon, -6.0, false)
        val nauticalDawn = eventTime(noon, lat, lon, -12.0, true)
        val nauticalDusk = eventTime(noon, lat, lon, -12.0, false)
        val astroDawn = eventTime(noon, lat, lon, -18.0, true)
        val astroDusk = eventTime(noon, lat, lon, -18.0, false)
        // Golden hour: sun 0–6° above the horizon. Morning: sunrise → +6°; evening: +6° → sunset.
        val goldRise = eventTime(noon, lat, lon, 6.0, true)
        val goldSet = eventTime(noon, lat, lon, 6.0, false)
        // Blue hour: sun 4–8° below the horizon. Morning: −8° → −4°; evening: −4° → −8°.
        val blue4Rise = eventTime(noon, lat, lon, -4.0, true)
        val blue8Rise = eventTime(noon, lat, lon, -8.0, true)
        val blue4Set = eventTime(noon, lat, lon, -4.0, false)
        val blue8Set = eventTime(noon, lat, lon, -8.0, false)
        fun epoch(j: Double?) = j?.let { epochOf(it) } ?: 0L
        // Golden/blue window between two band crossings. A missing
        // crossing does not mean epoch 0: the sun may stay in the
        // band past solar noon/midnight (never reaches +6°, never
        // drops to −8°, polar day/night grazing the band), so the
        // open end is limited to [limitStart]/[limitEnd]. Both
        // crossings missing means the sun is either in the band all
        // day (noon altitude inside it — the whole limited window)
        // or never in it (null, not a fake 1970 window). The result
        // is never inverted.
        fun window(
            a: Double?,
            b: Double?,
            limitStart: Long,
            limitEnd: Long,
            bandLow: Double,
            bandHigh: Double,
        ): Window? {
            if (a == null && b == null) {
                return if (noonPos.altitude in bandLow..bandHigh) Window(limitStart, limitEnd) else null
            }
            val start = a?.let { epochOf(it) } ?: limitStart
            val end = b?.let { epochOf(it) } ?: limitEnd
            return if (start <= end) Window(start, end) else Window(end, start)
        }
        val noonEpoch = epochOf(noon)
        val polarDay = rise == null && noonPos.altitude > 0
        val polarNight = rise == null && noonPos.altitude <= 0
        fun azimuthAt(j: Double?): Double {
            val e = j?.let { solarEphemeris(it) } ?: return Double.NaN
            return toHorizontal(e.rightAscension, e.declination, j, lat, lon).azimuth
        }
        val daylight = dayLength(polarDay, polarNight, rise, set)
        val day = SunDay(
            date = date,
            firstLight = epoch(dawn),
            sunset = epoch(set),
            sunrise = epoch(rise),
            solarNoon = epochOf(noon),
            lastLight = epoch(dusk),
            nauticalDawn = epoch(nauticalDawn),
            nauticalDusk = epoch(nauticalDusk),
            astroDawn = epoch(astroDawn),
            astroDusk = epoch(astroDusk),
            goldenMorning = window(rise, goldRise, noonEpoch - 43200, noonEpoch, -0.833, 6.0),
            goldenEvening = window(goldSet, set, noonEpoch, noonEpoch + 43200, -0.833, 6.0),
            blueMorning = window(blue8Rise, blue4Rise, noonEpoch - 43200, noonEpoch, -8.0, -4.0),
            blueEvening = window(blue4Set, blue8Set, noonEpoch, noonEpoch + 43200, -8.0, -4.0),
            daylight = daylight,
            noonElevation = noonPos.altitude,
            polarDay = polarDay,
            riseAzimuth = azimuthAt(rise),
            polarNight = polarNight,
            setAzimuth = azimuthAt(set),
        )
        return day
    }

    /** Seconds between sunrise and sunset (0 in polar night, 86400 in polar day). */
    private fun dayLength(polarDay: Boolean, polarNight: Boolean, rise: Double?, set: Double?): Double = when {
        polarDay -> 86400.0
        polarNight || rise == null || set == null -> 0.0
        else -> (set - rise) * 86400
    }

    /** Daylight length in seconds — the fast path for charts. */
    fun daylight(date: LocalDate, lat: Double, lon: Double, zone: ZoneId? = null): Double {
        val noon = noonJd(date, lon, zone)
        val dec = solarEphemeris(noon).declination
        val cosH = (sinD(-0.833) - sinD(lat) * sinD(dec)) / (cosD(lat) * cosD(dec))
        return dayLengthFromCosH(cosH)
    }

    /** Daylight seconds from the cosine of the sunrise hour angle. */
    private fun dayLengthFromCosH(cosH: Double): Double = when {
        cosH <= -1 -> 86400.0
        cosH >= 1 -> 0.0
        else -> 2 * acos(cosH) * DEG / 360.0 * 86400
    }

    /** The daylight for every day of [year], index 0 = 1 January. */
    fun yearDaylight(year: Int, lat: Double, lon: Double, zone: ZoneId? = null): List<Double> {
        val start = LocalDate.of(year, 1, 1)
        return List(start.lengthOfYear()) { daylight(start.plusDays(it.toLong()), lat, lon, zone) }
    }

    /** The four solstices and equinoxes. */
    enum class SeasonEvent(@StringRes private val labelRes: Int) {
        MARCH_EQUINOX(R.string.d_astro_march_equinox),
        JUNE_SOLSTICE(R.string.d_astro_june_solstice),
        SEPTEMBER_EQUINOX(R.string.d_astro_september_equinox),
        DECEMBER_SOLSTICE(R.string.d_astro_december_solstice);

        val label get() = L.s(labelRes)
    }

    /**
     * Meeus ch. 27 start values: (base Julian day, then the y, y², y³, y⁴
     * coefficients, with y = (year − 2000) / 1000).
     */
    private val SEASON_START = listOf(
        doubleArrayOf(2451623.80984, 365242.37404, 0.05169, -0.00411, -0.00057),
        doubleArrayOf(2451716.56767, 365241.62603, 0.00325, 0.00888, -0.00030),
        doubleArrayOf(2451810.21715, 365242.01767, -0.11575, 0.00337, 0.00078),
        doubleArrayOf(2451900.05952, 365242.74049, -0.06223, -0.00823, 0.00032),
    )

    /** The exact time of a solstice/equinox in [year] — Meeus ch. 27 start values, refined on the sun's longitude. */
    fun seasonEvent(year: Int, e: SeasonEvent): Long {
        var j = seasonStartJd(year, e)
        val target = e.ordinal * 90.0
        repeat(4) { j = refineSeason(j, target) }
        val epoch = epochOf(j)
        return epoch
    }

    /** Meeus ch. 27 start value for a solstice/equinox in [year]. */
    private fun seasonStartJd(year: Int, e: SeasonEvent): Double {
        val y = (year - 2000) / 1000.0
        val terms = SEASON_START[e.ordinal]
        return terms[0] + terms[1] * y + terms[2] * y * y + terms[3] * y * y * y + terms[4] * y * y * y * y
    }

    /** One refinement step toward the target solar longitude. */
    private fun refineSeason(j: Double, target: Double): Double {
        val diff = ((target - solarEphemeris(j).longitude + 540) % 360) - 180
        return j + 58 * sinD(diff)
    }

    /** The next solstice or equinox after [fromEpoch], with its time. */
    fun nextSeasonEvent(fromEpoch: Long, zone: ZoneId): Pair<SeasonEvent, Long> {
        val year = Instant.ofEpochSecond(fromEpoch).atZone(zone).year
        val found = (year..year + 1).firstNotNullOfOrNull { yr ->
            SeasonEvent.entries.firstNotNullOfOrNull { e ->
                val t = seasonEvent(yr, e)
                if (t > fromEpoch) e to t else null
            }
        }
        return found ?: (SeasonEvent.MARCH_EQUINOX to seasonEvent(year + 1, SeasonEvent.MARCH_EQUINOX))
    }

    /** The hemisphere-aware name: "Summer solstice", "Spring equinox", and so on. */
    fun seasonName(e: SeasonEvent, lat: Double): String {
        val (northName, southName) = seasonNames(e)
        return L.s(if (lat >= 0) northName else southName)
    }

    /** A solstice/equinox name per hemisphere: (northern name, southern name). */
    private fun seasonNames(e: SeasonEvent): Pair<Int, Int> = when (e) {
        SeasonEvent.MARCH_EQUINOX -> R.string.d_astro_spring_equinox to R.string.d_astro_autumn_equinox
        SeasonEvent.JUNE_SOLSTICE -> R.string.d_astro_summer_solstice to R.string.d_astro_winter_solstice
        SeasonEvent.SEPTEMBER_EQUINOX -> R.string.d_astro_autumn_equinox to R.string.d_astro_spring_equinox
        SeasonEvent.DECEMBER_SOLSTICE -> R.string.d_astro_winter_solstice to R.string.d_astro_summer_solstice
    }

    // ---- Moon

    /** Lunar coordinates: ecliptic longitude/latitude, distance, equatorial RA/Dec. */
    private class LunarCoords(
        val longitude: Double,
        val latitude: Double,
        val distanceKm: Double,
        val rightAscension: Double,
        val declination: Double,
    )

    // One Meeus ch. 47 periodic term: multiples of D (mean elongation), M (sun anomaly),
    // M' (moon anomaly) and F (argument of latitude), with the longitude coefficient
    // (1e-6 °) and the distance coefficient (1e-3 km).
    private data class LunarTerm(val d: Int, val m: Int, val mp: Int, val f: Int, val lonCoeff: Int, val distCoeff: Int)

    /** Same pattern, latitude coefficient only (1e-6 °). */
    private data class LatitudeTerm(val d: Int, val m: Int, val mp: Int, val f: Int, val coeff: Int)

    private val LON_DIST_TERMS = listOf(
        LunarTerm(0, 0, 1, 0, 6288774, -20905355), LunarTerm(2, 0, -1, 0, 1274027, -3699111),
        LunarTerm(2, 0, 0, 0, 658314, -2955968), LunarTerm(0, 0, 2, 0, 213618, -569925),
        LunarTerm(0, 1, 0, 0, -185116, 48888), LunarTerm(0, 0, 0, 2, -114332, -3149),
        LunarTerm(2, 0, -2, 0, 58793, 246158), LunarTerm(2, -1, -1, 0, 57066, -152138),
        LunarTerm(2, 0, 1, 0, 53322, -170733), LunarTerm(2, -1, 0, 0, 45758, -204586),
        LunarTerm(0, 1, -1, 0, -40923, -129620), LunarTerm(1, 0, 0, 0, -34720, 108743),
        LunarTerm(0, 1, 1, 0, -30383, 104755), LunarTerm(2, 0, 0, -2, 15327, 10321),
        LunarTerm(0, 0, 1, 2, -12528, 0), LunarTerm(0, 0, 1, -2, 10980, 79661),
        LunarTerm(4, 0, -1, 0, 10675, -34782), LunarTerm(0, 0, 3, 0, 10034, -23210),
        LunarTerm(4, 0, -2, 0, 8548, -21636), LunarTerm(2, 1, -1, 0, -7888, 24208),
        LunarTerm(2, 1, 0, 0, -6766, 30824), LunarTerm(1, 0, -1, 0, -5163, -8379),
        LunarTerm(1, 1, 0, 0, 4987, -16675), LunarTerm(2, -1, 1, 0, 4036, -12831),
        LunarTerm(2, 0, 2, 0, 3994, -10445), LunarTerm(4, 0, 0, 0, 3861, -11650),
        LunarTerm(2, 0, -3, 0, 3665, 14403), LunarTerm(0, 1, -2, 0, -2689, -7003),
    )

    private val LAT_TERMS = listOf(
        LatitudeTerm(0, 0, 0, 1, 5128122), LatitudeTerm(0, 0, 1, 1, 280602),
        LatitudeTerm(0, 0, 1, -1, 277693), LatitudeTerm(2, 0, 0, -1, 173237),
        LatitudeTerm(2, 0, -1, 1, 55413), LatitudeTerm(2, 0, -1, -1, 46271),
        LatitudeTerm(2, 0, 0, 1, 32573), LatitudeTerm(0, 0, 2, 1, 17198),
        LatitudeTerm(2, 0, 1, -1, 9266), LatitudeTerm(0, 0, 2, -1, 8822),
        LatitudeTerm(2, -1, 0, -1, 8216), LatitudeTerm(2, 0, -2, -1, 4324),
        LatitudeTerm(2, 0, 1, 1, 4200),
    )

    private fun lunarCoords(jd: Double): LunarCoords {
        val t = (jd - 2451545.0) / 36525
        val meanLongitude = wrap360(218.3164477 + 481267.88123421 * t)
        val elongation = wrap360(297.8501921 + 445267.1114034 * t)
        val sunAnomaly = wrap360(357.5291092 + 35999.0502909 * t)
        val moonAnomaly = wrap360(134.9633964 + 477198.8675055 * t)
        val argLatitude = wrap360(93.2720950 + 483202.0175233 * t)
        val ecc = 1 - 0.002516 * t - 0.0000074 * t * t
        // Additive terms (Meeus table 47.B): Venus, and two Earth terms.
        val venus = 119.75 + 131.849 * t
        val earth1 = 53.09 + 479264.290 * t
        val earth2 = 313.45 + 481266.484 * t
        fun eccFactor(power: Int) = when (abs(power)) {
            1 -> ecc
            2 -> ecc * ecc
            else -> 1.0
        }
        var sumLon = 0.0
        var sumDist = 0.0
        var sumLat = 0.0
        for (term in LON_DIST_TERMS) {
            val arg = term.d * elongation + term.m * sunAnomaly + term.mp * moonAnomaly + term.f * argLatitude
            val factor = eccFactor(term.m)
            sumLon += term.lonCoeff * factor * sinD(arg)
            sumDist += term.distCoeff * factor * cosD(arg)
        }
        for (term in LAT_TERMS) {
            val arg = term.d * elongation + term.m * sunAnomaly + term.mp * moonAnomaly + term.f * argLatitude
            sumLat += term.coeff * eccFactor(term.m) * sinD(arg)
        }
        sumLon += 3958 * sinD(venus) + 1962 * sinD(meanLongitude - argLatitude) + 318 * sinD(earth1)
        sumLat += -2235 * sinD(meanLongitude) + 382 * sinD(earth2) + 175 * sinD(venus - argLatitude) +
            175 * sinD(venus + argLatitude) + 127 * sinD(meanLongitude - moonAnomaly) - 115 * sinD(meanLongitude + moonAnomaly)
        val lambda = wrap360(meanLongitude + sumLon / 1e6)
        val beta = sumLat / 1e6
        val distance = 385000.56 + sumDist / 1000
        val obliquity = 23.439291 - 0.0130042 * t
        val ra = wrap360(
            atan2(sinD(lambda) * cosD(obliquity) - tan(beta * RAD) * sinD(obliquity), cosD(lambda)) * DEG,
        )
        val dec = asin(sinD(beta) * cosD(obliquity) + cosD(beta) * sinD(obliquity) * sinD(lambda)) * DEG
        val coords = LunarCoords(lambda, beta, distance, ra, dec)
        return coords
    }

    /** The moon's state at one instant. */
    data class MoonState(
        /** Phase 0..1: 0 new, 0.25 first quarter, 0.5 full, 0.75 last quarter. */
        val phase: Double,
        val distanceKm: Double,
        val name: String,
        /** Illuminated fraction 0..1. */
        val illumination: Double,
        val waxing: Boolean,
        /** Bearing from north, degrees. */
        val azimuth: Double,
        /** Height above the horizon, degrees. */
        val altitude: Double,
    )

    /** Phase boundaries (upper end) and the name for each range. */
    private val PHASE_NAMES = listOf(
        0.0339 to R.string.d_moon_new,
        0.216 to R.string.d_moon_waxing_crescent,
        0.284 to R.string.d_moon_first_quarter,
        0.466 to R.string.d_moon_waxing_gibbous,
        0.534 to R.string.d_moon_full,
        0.716 to R.string.d_moon_waning_gibbous,
        0.784 to R.string.d_moon_last_quarter,
        0.966 to R.string.d_moon_waning_crescent,
    )

    fun phaseName(p: Double): String =
        L.s(PHASE_NAMES.firstOrNull { p < it.first }?.second ?: R.string.d_moon_new)

    /** The moon's elongation east of the sun, 0..360°. */
    private fun elongation(jd: Double): Double =
        wrap360(lunarCoords(jd).longitude - solarEphemeris(jd).longitude)

    fun moonState(epochSec: Long, lat: Double = 0.0, lon: Double = 0.0): MoonState {
        val julian = jd(epochSec)
        val moon = lunarCoords(julian)
        val sun = solarEphemeris(julian)
        val elong = wrap360(moon.longitude - sun.longitude)
        // Phase angle (Meeus 48.2/48.3).
        val cosPhase = cosD(moon.latitude) * cosD(moon.longitude - sun.longitude)
        val phaseAngle = acos(cosPhase.coerceIn(-1.0, 1.0))
        val phaseAngle2 = atan2(sun.distanceKm * sin(phaseAngle), moon.distanceKm - sun.distanceKm * cosPhase)
        val illuminated = (1 + cos(phaseAngle2)) / 2
        val phase = elong / 360
        val pos = toHorizontal(moon.rightAscension, moon.declination, julian, lat, lon)
        val state = MoonState(
            phase = phase,
            distanceKm = moon.distanceKm,
            name = phaseName(phase),
            illumination = illuminated,
            waxing = elong < 180,
            azimuth = pos.azimuth,
            altitude = pos.altitude,
        )
        return state
    }

    /** Moon altitude minus the standard rise/set altitude h0 (centre, with parallax and refraction). */
    private fun moonAltitudeAboveH0(epochSec: Double, lat: Double, lon: Double): Double {
        val j = jd(epochSec)
        val moon = lunarCoords(j)
        val parallax = asin(6378.14 / moon.distanceKm) * DEG
        val h0 = 0.7275 * parallax - 0.5667
        return toHorizontal(moon.rightAscension, moon.declination, j, lat, lon).altitude - h0
    }

    data class MoonDay(val rise: Long, val set: Long, val alwaysDown: Boolean, val alwaysUp: Boolean)

    /** Moonrise and moonset on the local calendar [date]; 0 when it doesn't happen that day. */
    fun moonDay(date: LocalDate, zone: ZoneId, lat: Double, lon: Double): MoonDay {
        val (start, end) = dayBounds(date, zone)
        val step = 600.0
        var rise = 0L
        var set = 0L
        var t0 = start
        var alt0 = moonAltitudeAboveH0(t0, lat, lon)
        val firstAlt = alt0
        var anyUp = alt0 > 0
        while (t0 < end) {
            val t1 = minOf(t0 + step, end)
            val alt1 = moonAltitudeAboveH0(t1, lat, lon)
            if (alt1 > 0) anyUp = true
            if ((alt0 <= 0) != (alt1 <= 0)) {
                // Bisection for a crisp time.
                var lo = t0
                var hi = t1
                var altLo = alt0
                repeat(12) {
                    val mid = (lo + hi) / 2
                    val altMid = moonAltitudeAboveH0(mid, lat, lon)
                    if ((altMid <= 0) == (altLo <= 0)) {
                        lo = mid
                        altLo = altMid
                    } else {
                        hi = mid
                    }
                }
                val at = ((lo + hi) / 2).toLong()
                if (alt0 <= 0 && alt1 > 0) {
                    if (rise == 0L) rise = at
                } else {
                    if (set == 0L) set = at
                }
            }
            t0 = t1
            alt0 = alt1
        }
        val day = MoonDay(
            rise,
            set,
            alwaysDown = rise == 0L && set == 0L && !anyUp,
            alwaysUp = rise == 0L && set == 0L && firstAlt > 0,
        )
        return day
    }

    /** The day's bounds in epoch seconds. */
    private fun dayBounds(date: LocalDate, zone: ZoneId): Pair<Double, Double> {
        val start = date.atStartOfDay(zone).toEpochSecond().toDouble()
        val end = date.plusDays(1).atStartOfDay(zone).toEpochSecond().toDouble()
        return start to end
    }

    /** The next time after [fromEpoch] when the moon/sun elongation reaches [targetDeg]: 0 new, 90 first quarter, 180 full, 270 last quarter. */
    fun nextPhase(fromEpoch: Long, targetDeg: Double): Long {
        var julian = jd(fromEpoch)
        // Coarse step forward until we pass the target, then refine.
        var prev = elongationDiff(julian, targetDeg)
        var steps = 0
        while (steps < 140) {
            val next = julian + 0.25
            val d = elongationDiff(next, targetDeg)
            if (prev < 0 && d >= 0) return refinePhase(julian, next, targetDeg)
            prev = d
            julian = next
            steps++
        }
        return epochOf(julian)
    }

    /** Elongation minus the target, wrapped to -180..180; crosses 0 upward at the event. */
    private fun elongationDiff(jd: Double, targetDeg: Double): Double =
        ((elongation(jd) - targetDeg + 540) % 360) - 180

    /** Bisects the step where the elongation crosses the target. */
    private fun refinePhase(lo: Double, hi: Double, targetDeg: Double): Long {
        var low = lo
        var high = hi
        repeat(20) {
            val mid = (low + high) / 2
            if (elongationDiff(mid, targetDeg) < 0) low = mid else high = mid
        }
        return epochOf((low + high) / 2)
    }

    /** The next full moon after [fromEpoch]. */
    fun nextFullMoon(fromEpoch: Long): Long = nextPhase(fromEpoch, 180.0)

    /** The next new moon after [fromEpoch]. */
    fun nextNewMoon(fromEpoch: Long): Long = nextPhase(fromEpoch, 0.0)

    // ---------------------------------------------------------------- Milky Way

    /** Altitude/azimuth (degrees) of a fixed sky position (RA/Dec, J2000) at [epochSec]. */
    fun skyPosition(raDeg: Double, decDeg: Double, epochSec: Long, lat: Double, lon: Double): Position =
        toHorizontal(raDeg, decDeg, jd(epochSec), lat, lon)

    /** A Milky Way window only counts when it lasts at least this long (sampled)… */
    const val MIN_MW_WINDOW_SEC = 1800L
    /** …and the galactic centre gets at least this high (degrees) at its best. */
    const val MIN_MW_BEST_ALT_DEG = 5.0

    /** Galactic centre (Sgr A*, J2000): RA 17h 45m 40s, Dec −29° 00′ 28″. */
    private const val GC_RA = 266.41683
    private const val GC_DEC = -29.00781

    /** Galactic centre altitude/azimuth (degrees) at [epochSec]. */
    fun galacticCenterPosition(epochSec: Long, lat: Double, lon: Double): Position =
        toHorizontal(GC_RA, GC_DEC, jd(epochSec), lat, lon)

    data class MilkyWay(
        /** Start/end of the window with the galactic centre above the horizon during astronomical night (0 when none). */
        val start: Long,
        val end: Long,
        /** Best time to photograph (highest galactic centre), or 0. */
        val best: Long,
        val bestAltitude: Double,
        val bestAzimuth: Double,
        /** True when the centre rises above the horizon at all during the night. */
        val visible: Boolean,
    )

    // Milky Way window for the night starting on [date]: the galactic centre above the horizon
    // while the sun is below −18° (astronomical night), sampled every 10 minutes.
    // Returns [MilkyWay.visible] = false when the centre never rises that night.
    //
    // A window only counts when it is usable: at least 30 minutes long (sampled) and the
    // centre at least 5° high at its best. Near the Sun (December–January at low latitudes)
    // the centre only grazes the horizon for one 10-minute sample just before astronomical
    // dawn — e.g. "04:05–04:05" at 0° — which is not a window worth promising: the card
    // would say "no window tonight" while the chips showed a zero-length one.
    fun milkyWay(date: LocalDate, lat: Double, lon: Double, zone: ZoneId? = null): MilkyWay {
        val noWindow = MilkyWay(0, 0, 0, Double.NaN, Double.NaN, false)
        val evening = sunDay(date, lat, lon, zone)
        val morning = sunDay(date.plusDays(1), lat, lon, zone)
        if (evening.polarDay) return noWindow
        val start = evening.astroDusk.takeIf { it != 0L } ?: evening.nauticalDusk.takeIf { it != 0L }
            ?: evening.lastLight.takeIf { it != 0L } ?: evening.sunset.takeIf { it != 0L }?.plus(3600)
            ?: return noWindow
        val end = morning.astroDawn.takeIf { it != 0L && it > start } ?: morning.nauticalDawn.takeIf { it != 0L && it > start }
            ?: morning.firstLight.takeIf { it != 0L && it > start } ?: morning.sunrise.takeIf { it != 0L && it > start }?.minus(3600)
            ?: return noWindow
        var windowStart = 0L
        var windowEnd = 0L
        var best = 0L
        var bestAlt = Double.NEGATIVE_INFINITY
        var bestAz = Double.NaN
        var t = start
        while (t <= end) {
            val pos = galacticCenterPosition(t, lat, lon)
            if (pos.altitude > bestAlt) {
                bestAlt = pos.altitude
                best = t
                bestAz = pos.azimuth
            }
            if (pos.altitude > 0) {
                if (windowStart == 0L) windowStart = t
                windowEnd = t
            }
            t += 600
        }
        if (windowStart == 0L) return noWindow
        // A sliver at the horizon is not a window: it has to last and to get up in the sky.
        if (windowEnd - windowStart < MIN_MW_WINDOW_SEC || bestAlt < MIN_MW_BEST_ALT_DEG) {
            return noWindow
        }
        return MilkyWay(windowStart, windowEnd, best, bestAlt, bestAz, true)
    }
}
