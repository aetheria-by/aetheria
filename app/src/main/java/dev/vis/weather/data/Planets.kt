package dev.vis.weather.data

import androidx.annotation.StringRes
import dev.vis.weather.R
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Visible planets Mercury–Saturn, computed on the device (no network).
 *
 * Positions use the JPL Keplerian elements for approximate positions of the major planets
 * (valid 1800–2050, good to about an arcminute for the outer planets, a few arcminutes for
 * Mercury/Venus) — the same table Paul Schlyter documents in "How to compute planetary
 * positions". Magnitudes use the standard low-precision phase formulas (Schlyter / Mallama):
 * Mercury −0.60, Venus −4.47, Mars −1.52, Jupiter −9.40, Saturn −8.88 (plus a ring term
 * from the ring opening angle). All of it is approximate — good enough to find the planet
 * in the sky, not for an ephemeris.
 */
enum class Planet(
    @StringRes val nameRes: Int,
    // Keplerian elements at J2000 + rate per Julian century: a (AU), e, I (°), L (°), ϖ (°), Ω (°).
    private val a0: Double, private val aDot: Double,
    private val e0: Double, private val eDot: Double,
    private val i0: Double, private val iDot: Double,
    private val l0: Double, private val lDot: Double,
    private val lp0: Double, private val lpDot: Double,
    private val o0: Double, private val oDot: Double,
) {
    MERCURY(
        R.string.dt_planet_mercury,
        0.38709927, 0.00000037, 0.20563593, 0.00001906, -7.00497902, -0.00594749,
        252.25032350, 149472.67411175, 77.45779628, 0.16047689, 48.33076593, -0.12534081,
    ),
    VENUS(
        R.string.dt_planet_venus,
        0.72333566, 0.00000390, 0.00677672, -0.00004107, 3.39467605, -0.00078890,
        181.97909950, 58517.81538729, 131.60246718, 0.00268329, 76.67984255, -0.27769418,
    ),
    MARS(
        R.string.dt_planet_mars,
        1.52371034, 0.00001847, 0.09339410, 0.00007882, 1.84969142, -0.00813131,
        -4.55343205, 19140.30268499, -23.94362959, 0.44441088, 49.55953891, -0.29257343,
    ),
    JUPITER(
        R.string.dt_planet_jupiter,
        5.20288700, -0.00011607, 0.04838624, -0.00013253, 1.30439695, -0.00183714,
        34.39644051, 3034.74612775, 14.72847983, 0.21252668, 100.47390909, 0.20469106,
    ),
    SATURN(
        R.string.dt_planet_saturn,
        9.53667594, -0.00125060, 0.05386179, -0.00050991, 2.48599187, 0.00193609,
        49.95424423, 1222.49362201, 92.59887831, -0.41897216, 113.66242448, -0.28867794,
    );

    companion object {
        // Earth, needed to go from heliocentric to geocentric.
        private val EARTH = doubleArrayOf(
            1.00000261, 0.00000562, 0.01671123, -0.00004392, -0.00001531, -0.01294668,
            100.46457166, 35999.37244981, 102.93768193, 0.32327364, 0.0, 0.0,
        )
    }

    internal fun helio(jd: Double): Helio {
        val t = (jd - 2451545.0) / 36525.0
        val a = a0 + aDot * t
        val e = e0 + eDot * t
        val inc = i0 + iDot * t
        val l = l0 + lDot * t
        val lp = lp0 + lpDot * t
        val om = o0 + oDot * t
        return helioFromElements(a, e, inc, l, lp, om)
    }

    internal fun earthHelio(jd: Double): Helio {
        val t = (jd - 2451545.0) / 36525.0
        val e = EARTH
        return helioFromElements(
            e[0] + e[1] * t, e[2] + e[3] * t, e[4] + e[5] * t,
            e[6] + e[7] * t, e[8] + e[9] * t, e[10] + e[11] * t,
        )
    }

    private fun helioFromElements(a: Double, e: Double, inc: Double, l: Double, lp: Double, om: Double): Helio {
        val w = norm(lp - om) // argument of perihelion
        val m = norm(l - lp) // mean anomaly
        // Solve Kepler's equation by Newton iteration.
        var ea = norm(m) * RAD
        val mr = m * RAD
        repeat(8) { ea -= (ea - e * sin(ea) - mr) / (1 - e * cos(ea)) }
        val xp = a * (cos(ea) - e)
        val yp = a * sqrt(1 - e * e) * sin(ea)
        val v = atan2(yp, xp) * DEG
        val r = sqrt(xp * xp + yp * yp)
        val u = v + w
        val x = r * (cosD(om) * cosD(u) - sinD(om) * sinD(u) * cosD(inc))
        val y = r * (sinD(om) * cosD(u) + cosD(om) * sinD(u) * cosD(inc))
        val z = r * (sinD(u) * sinD(inc))
        return Helio(x, y, z, r)
    }
}

/** Heliocentric ecliptic rectangular coordinates (AU) and distance from the sun. */
internal data class Helio(val x: Double, val y: Double, val z: Double, val r: Double)

data class PlanetState(
    val planet: Planet,
    val altitude: Double,
    val azimuth: Double,
    val magnitude: Double,
    val distanceAu: Double,
    /** Rise/set today (local time), 0 when the planet neither rises nor sets today. */
    val rise: Long,
    val set: Long,
    val alwaysUp: Boolean,
)

private const val RAD = PI / 180
private const val DEG = 180 / PI
private fun norm(d: Double): Double = ((d % 360) + 360) % 360
private fun sinD(d: Double) = sin(d * RAD)
private fun cosD(d: Double) = cos(d * RAD)
private fun jd(epochSec: Long): Double = epochSec / 86400.0 + 2440587.5

object Planets {
    private const val EPS = 23.4393 // mean obliquity, good enough at this precision

    private fun gmst(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525
        return norm(280.46061837 + 360.98564736629 * (jd - 2451545.0) + t * t * (0.000387933 - t / 38710000))
    }

    /** Altitude/azimuth (degrees) from RA/Dec. Same formulae as [Astro]. */
    private fun horizontal(ra: Double, dec: Double, jd: Double, lat: Double, lon: Double): Astro.Position {
        val h = norm(gmst(jd) + lon - ra)
        val alt = asin(sinD(lat) * sinD(dec) + cosD(lat) * cosD(dec) * cosD(h)) * DEG
        val az = norm(atan2(sinD(h), cosD(h) * sinD(lat) - tan(dec * RAD) * cosD(lat)) * DEG + 180)
        return Astro.Position(alt, az)
    }

    /** Geocentric ecliptic → equatorial (RA/Dec in degrees), distance in AU, phase angle. */
    private fun geo(planet: Planet, jd: Double): Triple<Double, Double, Geo> {
        val p = planet.helio(jd)
        val e = planet.earthHelio(jd)
        val dx = p.x - e.x
        val dy = p.y - e.y
        val dz = p.z - e.z
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        // Ecliptic longitude/latitude of the planet as seen from Earth.
        val lonEcl = atan2(dy, dx) * DEG
        val latEcl = atan2(dz, sqrt(dx * dx + dy * dy)) * DEG
        // Rotate to equatorial.
        val xe = dx
        val ye = dy * cosD(EPS) - dz * sinD(EPS)
        val ze = dy * sinD(EPS) + dz * cosD(EPS)
        val ra = norm(atan2(ye, xe) * DEG)
        val dec = atan2(ze, sqrt(xe * xe + ye * ye)) * DEG
        // Phase angle (sun–planet–earth): cos i = (r² + Δ² − R²) / (2rΔ).
        val cosI = ((p.r * p.r + dist * dist - e.r * e.r) / (2 * p.r * dist)).coerceIn(-1.0, 1.0)
        return Triple(ra, dec, Geo(dist, acos(cosI) * DEG, latEcl, p.r))
    }

    private data class Geo(val dist: Double, val phaseDeg: Double, val latEcl: Double, val helioR: Double)

    private fun magnitude(planet: Planet, g: Geo): Double {
        val fiveLog = 5 * log10(g.helioR * g.dist)
        val i = g.phaseDeg
        return when (planet) {
            Planet.MERCURY -> -0.60 + fiveLog + 0.0498 * i - 0.000433 * i * i
            Planet.VENUS -> -4.47 + fiveLog + 0.0103 * i + 0.000057 * i * i
            Planet.MARS -> -1.52 + fiveLog + 0.016 * i
            Planet.JUPITER -> -9.40 + fiveLog + 0.005 * i
            Planet.SATURN -> {
                // Ring opening |B| ≈ |geocentric ecliptic latitude|.
                val sinB = kotlin.math.abs(sinD(g.latEcl))
                -8.88 + fiveLog + 0.044 * i - 2.60 * sinB + 1.25 * sinB * sinB
            }
        }
    }

    private fun altitudeAt(planet: Planet, epochSec: Long, lat: Double, lon: Double): Double {
        val j = jd(epochSec)
        val (ra, dec, _) = geo(planet, j)
        return horizontal(ra, dec, j, lat, lon).altitude
    }

    /** Rise and set today (local), from a 10-minute scan refined by bisection. */
    private fun riseSet(planet: Planet, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): Pair<Long, Long> {
        val start = date.atStartOfDay(zone).toEpochSecond()
        val step = 600L
        var prevT = start
        var prevAlt = altitudeAt(planet, prevT, lat, lon)
        var rise = 0L
        var set = 0L
        var anyUp = prevAlt > 0
        var t = start + step
        while (t <= start + 86400) {
            val alt = altitudeAt(planet, t, lat, lon)
            if (alt > 0) anyUp = true
            if (prevAlt <= 0 && alt > 0 && rise == 0L) rise = bisect(planet, prevT, t, lat, lon, true)
            if (prevAlt > 0 && alt <= 0 && set == 0L) set = bisect(planet, prevT, t, lat, lon, false)
            prevT = t; prevAlt = alt
            t += step
        }
        if (!anyUp) return 0L to 0L
        return rise to set
    }

    private fun bisect(planet: Planet, lo: Long, hi: Long, lat: Double, lon: Double, rising: Boolean): Long {
        var a = lo; var b = hi
        repeat(10) {
            val mid = (a + b) / 2
            val alt = altitudeAt(planet, mid, lat, lon)
            if ((alt > 0) == rising) b = mid else a = mid
        }
        return (a + b) / 2
    }

    /**
     * Culmination (highest altitude) of [planet] between local noon of [date] and
     * noon the next day — the best time to see it tonight. 10-minute scan,
     * refined to the minute around the best step.
     */
    fun culmination(planet: Planet, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): Long {
        val start = date.atStartOfDay(zone).plusHours(12).toEpochSecond()
        val step = 600L
        var bestT = start
        var bestAlt = altitudeAt(planet, start, lat, lon)
        var t = start + step
        while (t <= start + 86400) {
            val alt = altitudeAt(planet, t, lat, lon)
            if (alt > bestAlt) { bestAlt = alt; bestT = t }
            t += step
        }
        var rt = bestT - step
        var rBestT = bestT
        var rBestAlt = bestAlt
        while (rt <= bestT + step) {
            val alt = altitudeAt(planet, rt, lat, lon)
            if (alt > rBestAlt) { rBestAlt = alt; rBestT = rt }
            rt += 60
        }
        return rBestT
    }

    /**
     * All five naked-eye planets at [epochSec], with today's rise/set for the local [date].
     * Returns an empty list without a location.
     */
    fun states(epochSec: Long, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): List<PlanetState> {
        if (lat.isNaN() || lon.isNaN()) return emptyList()
        val j = jd(epochSec)
        return Planet.entries.map { p ->
            val (ra, dec, g) = geo(p, j)
            val pos = horizontal(ra, dec, j, lat, lon)
            val (rise, set) = riseSet(p, date, lat, lon, zone)
            val alwaysUp = rise == 0L && set == 0L && pos.altitude > 0
            PlanetState(p, pos.altitude, pos.azimuth, magnitude(p, g), g.dist, rise, set, alwaysUp)
        }
    }

    /** How many of the five are above the horizon right now. */
    fun visibleCount(states: List<PlanetState>): Int = states.count { it.altitude > 0 }
}
