package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R
import java.time.LocalDate
import java.time.ZoneId
import java.util.EnumMap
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
 * Planets Mercury–Neptune (Earth is the observer, so it has no geocentric
 * position here), computed on the device (no network).
 *
 * Positions use the JPL Keplerian elements, Table 1 (valid 1800–2050) —
 * the same table Paul Schlyter documents in "How to compute planetary
 * positions". JPL's nominal errors over 1800–2050 are a few arcseconds in
 * heliocentric longitude for Mercury/Venus/Mars, ~7′ for Jupiter and ~10′
 * for Saturn; measured against DE440s the geocentric error is under 1′ for
 * Mercury/Venus/Mars/Uranus/Neptune, ~2′ for Jupiter and ~5′ for Saturn.
 * RA/Dec are J2000 (the chart's stars are J2000 too); alt/az and elongation
 * precess to the equinox of date first, because GMST and the Sun are
 * referred to it. Magnitudes use the low-precision phase formulas
 * (Hilton 2005 for Mercury/Venus, Mallama for the rest): Mercury −0.60,
 * Venus −4.47, Mars −1.52, Jupiter −9.40, Saturn −8.88 (plus a ring term
 * from the true ring opening angle), Uranus −7.19, Neptune −6.87. All of
 * it is approximate — good enough to find the planet in the sky, not for
 * an ephemeris.
 */
enum class Planet(
    @StringRes val nameRes: Int,
    /** Confirmed moons (IAU / NASA): Mercury 0, Venus 0, Mars 2, Jupiter 115, Saturn 274, Uranus 29, Neptune 16. */
    val moons: Int,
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
        0,
        // Inclination is +7.00497902 (JPL Table 1): a minus sign here mirrors
        // Mercury across the ecliptic and misplaces it by up to ~6°.
        0.38709927, 0.00000037, 0.20563593, 0.00001906, 7.00497902, -0.00594749,
        252.25032350, 149472.67411175, 77.45779628, 0.16047689, 48.33076593, -0.12534081,
    ),
    VENUS(
        R.string.dt_planet_venus,
        0,
        0.72333566, 0.00000390, 0.00677672, -0.00004107, 3.39467605, -0.00078890,
        181.97909950, 58517.81538729, 131.60246718, 0.00268329, 76.67984255, -0.27769418,
    ),
    MARS(
        R.string.dt_planet_mars,
        2,
        1.52371034, 0.00001847, 0.09339410, 0.00007882, 1.84969142, -0.00813131,
        -4.55343205, 19140.30268499, -23.94362959, 0.44441088, 49.55953891, -0.29257343,
    ),
    JUPITER(
        R.string.dt_planet_jupiter,
        115,
        5.20288700, -0.00011607, 0.04838624, -0.00013253, 1.30439695, -0.00183714,
        34.39644051, 3034.74612775, 14.72847983, 0.21252668, 100.47390909, 0.20469106,
    ),
    SATURN(
        R.string.dt_planet_saturn,
        274,
        9.53667594, -0.00125060, 0.05386179, -0.00050991, 2.48599187, 0.00193609,
        49.95424423, 1222.49362201, 92.59887831, -0.41897216, 113.66242448, -0.28867794,
    ),
    // Uranus and Neptune: JPL Table 1 (1800–2050), like the other five.
    // The values used before came from the long-range table (Table 2),
    // whose mean anomaly *must* be augmented by the Table 2b terms for
    // Jupiter–Neptune — used without them, Uranus sat ~0.85° off.
    URANUS(
        R.string.dt_planet_uranus,
        29,
        19.18916464, -0.00196176, 0.04725744, -0.00004397, 0.77263783, -0.00242939,
        313.23810451, 428.48202785, 170.95427630, 0.40805281, 74.01692503, 0.04240589,
    ),
    NEPTUNE(
        R.string.dt_planet_neptune,
        16,
        30.06992276, 0.00026291, 0.00859048, 0.00005105, 1.77004347, 0.00035372,
        -55.12002969, 218.45945325, 44.96476227, -0.32241464, 131.78422574, -0.00508664,
    );

    companion object {
        // Earth, needed to go from heliocentric to geocentric.
        private val EARTH = doubleArrayOf(
            1.00000261, 0.00000562, 0.01671123, -0.00004392, -0.00001531, -0.01294668,
            100.46457166, 35999.37244981, 102.93768193, 0.32327364, 0.0, 0.0,
        )
    }

    /** Mean semi-major axis (AU) — the planet's mean distance from the
     *  Sun, used for the Solar System orbit map (13.8.113): the planets
     *  sit on their orbits at near-real distances on a log scale, like
     *  the moons on the planet orbit maps. Earth is not in this enum;
     *  its distance is 1.0 AU by definition. */
    fun semiMajorAu(): Double = a0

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

    /** One astronomical unit, km. */
    private const val AU_KM = 149_597_870.7

    /**
     * Geocentric geometry per planet, cached for one epoch: [states],
     * [raDec] and [distanceKm] all need the same `geo()` (one Kepler
     * solve each), and the chart calls all three for the same [t] on
     * every rebuild — without this the solve ran 3× per planet per
     * rebuild. The cache holds a single epoch; a different epoch clears
     * it. Callers run on the main thread (composition / tap handlers)
     * and off it (the AR model and the search now build on
     * Dispatchers.Default), so every cache access is synchronised on
     * [cacheLock]; the Kepler solve itself runs outside the lock, so a
     * background build never blocks a main-thread caller behind it —
     * two threads may solve the same planet twice, which is exact,
     * just duplicated work.
     */
    private val cacheLock = Any()
    private var geoCacheEpochSec: Long = Long.MIN_VALUE
    private val geoCache = EnumMap<Planet, Triple<Double, Double, Geo>>(Planet::class.java)

    private fun geoAt(planet: Planet, epochSec: Long): Triple<Double, Double, Geo> {
        synchronized(cacheLock) {
            if (epochSec == geoCacheEpochSec) geoCache[planet]?.let { return it }
        }
        val solved = geo(planet, jd(epochSec))
        synchronized(cacheLock) {
            if (epochSec != geoCacheEpochSec) {
                geoCacheEpochSec = epochSec
                geoCache.clear()
            }
            geoCache[planet] = solved
        }
        return solved
    }

    /**
     * [states] result, cached by its full inputs: the rise/set scan is
     * ~1.150 Kepler evaluations, and the chart, the pointer, the search
     * and the orbit entry all ask for the same instant during one
     * rebuild / tap. The key includes the date and location, so a
     * different day or place recomputes. One entry only — the previous
     * instant is never asked for again.
     */
    private data class StatesKey(val epochSec: Long, val date: LocalDate, val lat: Double, val lon: Double, val zone: ZoneId)
    private var statesCacheKey: StatesKey? = null
    private var statesCache: List<PlanetState>? = null

    private fun gmst(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525
        return norm(280.46061837 + 360.98564736629 * (jd - 2451545.0) + t * t * (0.000387933 - t / 38710000))
    }

    /**
     * Precession J2000 → equinox of date, as a rotation along the ecliptic
     * (Schlyter §8). The positions in this file are J2000 (JPL Table 1,
     * fixed obliquity 23.4393°), but GMST and the Sun are referred to the
     * equinox of date — mixing the two without this step put alt/az and
     * elongation off by the precession since J2000 (~0.38° in 2026,
     * growing ~0.014°/yr). [raDec] stays J2000 for the chart, whose stars
     * are J2000 too; only the horizon and Sun comparisons precess.
     */
    private fun precessToDate(ra: Double, dec: Double, jd: Double): Pair<Double, Double> {
        val t = (jd - 2451545.0) / 36525
        val prec = (5028.796195 + 1.1054348 * t) * t / 3600.0 // degrees
        val epsDate = 23.4392911 - (46.8150 * t + 0.00059 * t * t - 0.001813 * t * t * t) / 3600.0
        // J2000 equatorial → J2000 ecliptic.
        val x = cosD(dec) * cosD(ra)
        val y = cosD(dec) * sinD(ra) * cosD(EPS) + sinD(dec) * sinD(EPS)
        val z = (-cosD(dec) * sinD(ra) * sinD(EPS) + sinD(dec) * cosD(EPS)).coerceIn(-1.0, 1.0)
        val lon = norm(atan2(y, x) * DEG) + prec
        val lat = asin(z) * DEG
        // Ecliptic of date → equatorial of date.
        val x2 = cosD(lat) * cosD(lon)
        val y2 = cosD(lat) * sinD(lon) * cosD(epsDate) - sinD(lat) * sinD(epsDate)
        val z2 = (cosD(lat) * sinD(lon) * sinD(epsDate) + sinD(lat) * cosD(epsDate)).coerceIn(-1.0, 1.0)
        return norm(atan2(y2, x2) * DEG) to asin(z2) * DEG
    }

    /** Altitude/azimuth (degrees) from RA/Dec. Same formulae as [Astro]. */
    private fun horizontal(ra: Double, dec: Double, jd: Double, lat: Double, lon: Double): Astro.Position {
        // RA/Dec arrive J2000; GMST is equinox of date — precess first.
        val (raDate, decDate) = precessToDate(ra, dec, jd)
        val h = norm(gmst(jd) + lon - raDate)
        // Clamped: at the zenith the sum can round past 1.0 and asin
        // would return NaN altitude (rise/set scan included).
        val alt = asin(
            (sinD(lat) * sinD(decDate) + cosD(lat) * cosD(decDate) * cosD(h)).coerceIn(-1.0, 1.0),
        ) * DEG
        val az = norm(atan2(sinD(h), cosD(h) * sinD(lat) - tan(decDate * RAD) * cosD(lat)) * DEG + 180)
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
        val lonEcl = norm(atan2(dy, dx) * DEG)
        val latEcl = atan2(dz, sqrt(dx * dx + dy * dy)) * DEG
        // Rotate to equatorial.
        val xe = dx
        val ye = dy * cosD(EPS) - dz * sinD(EPS)
        val ze = dy * sinD(EPS) + dz * cosD(EPS)
        val ra = norm(atan2(ye, xe) * DEG)
        val dec = atan2(ze, sqrt(xe * xe + ye * ye)) * DEG
        // Phase angle (sun–planet–earth): cos i = (r² + Δ² − R²) / (2rΔ).
        val cosI = ((p.r * p.r + dist * dist - e.r * e.r) / (2 * p.r * dist)).coerceIn(-1.0, 1.0)
        // Ring opening B for Saturn (Schlyter §15): the rings' tilt to the
        // ecliptic is ir = 28.06°, node Nr = 169.51° + 3.82e-5·d, d = days
        // since J2000; B = asin(sin(las)·cos ir − cos(las)·sin ir·sin(los−Nr)).
        // It is NOT the planet's ecliptic latitude (≤ 2.7°): B reaches ±27°.
        val ringSinB = if (planet == Planet.SATURN) {
            val ir = 28.06
            val nr = 169.51 + 3.82e-5 * (jd - 2451545.0)
            sinD(latEcl) * cosD(ir) - cosD(latEcl) * sinD(ir) * sinD(lonEcl - nr)
        } else 0.0
        return Triple(ra, dec, Geo(dist, acos(cosI) * DEG, p.r, ringSinB))
    }

    private data class Geo(val dist: Double, val phaseDeg: Double, val helioR: Double, val ringSinB: Double)

    private fun magnitude(planet: Planet, g: Geo): Double {
        val fiveLog = 5 * log10(g.helioR * g.dist)
        val i = g.phaseDeg
        return when (planet) {
            // Hilton (2005) eq. 3 — the full cubic: the quadratic alone turns
            // over past i ≈ 115° and gives −8.5 at inferior conjunction,
            // where Mercury is a thin crescent of about +5.
            Planet.MERCURY -> -0.60 + fiveLog + 0.0498 * i - 0.000488 * i * i + 0.00000302 * i * i * i
            // Hilton (2005) eq. 5: cubic to 163.6°, then the forward-scattering
            // tail (Venus brightens again towards inferior conjunction).
            Planet.VENUS -> if (i <= 163.6) {
                -4.47 + fiveLog + 0.0103 * i + 0.000057 * i * i + 0.00000013 * i * i * i
            } else {
                (0.98 - 0.0102 * i) + fiveLog
            }
            Planet.MARS -> -1.52 + fiveLog + 0.016 * i
            Planet.JUPITER -> -9.40 + fiveLog + 0.005 * i
            Planet.SATURN -> {
                // Ring term with the true opening |B| (see geo()): −2.60·sin|B|
                // + 1.25·sin²B (Mallama). With |B| ≈ |geocentric ecliptic
                // latitude| the rings looked edge-on all year and Saturn
                // came out ~0.9 mag too faint whenever they are open.
                val sinB = kotlin.math.abs(g.ringSinB)
                -8.88 + fiveLog + 0.044 * i - 2.60 * sinB + 1.25 * sinB * sinB
            }
            // Ice giants: V(1,0) −7.19 (Uranus) and −6.87 (Neptune); the
            // phase angle is at most ~3°, so the phase term is negligible.
            Planet.URANUS -> -7.19 + fiveLog
            Planet.NEPTUNE -> -6.87 + fiveLog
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
        // Next local midnight, not start + 86400: on a DST day the
        // local day is 23/25 h, and the fixed window scanned an hour
        // of the neighbouring day (or stopped an hour short).
        val end = date.plusDays(1).atStartOfDay(zone).toEpochSecond()
        val step = 600L
        var prevT = start
        var prevAlt = altitudeAt(planet, prevT, lat, lon)
        var rise = 0L
        var set = 0L
        var anyUp = prevAlt > 0
        var t = start + step
        while (true) {
            val sampleT = minOf(t, end)
            val alt = altitudeAt(planet, sampleT, lat, lon)
            if (alt > 0) anyUp = true
            if (prevAlt <= 0 && alt > 0 && rise == 0L) rise = bisect(planet, prevT, sampleT, lat, lon, true)
            if (prevAlt > 0 && alt <= 0 && set == 0L) set = bisect(planet, prevT, sampleT, lat, lon, false)
            prevT = sampleT; prevAlt = alt
            if (sampleT >= end) break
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
        // Local noon as a wall-clock time, not start-of-day + 12 h:
        // on a DST transition day the elapsed-hours form lands at
        // 11:00 or 13:00 local, shifting the whole scan window.
        val start = date.atTime(12, 0).atZone(zone).toEpochSecond()
        val end = date.plusDays(1).atTime(12, 0).atZone(zone).toEpochSecond()
        val step = 600L
        var bestT = start
        var bestAlt = altitudeAt(planet, start, lat, lon)
        var t = start + step
        while (t <= end) {
            val alt = altitudeAt(planet, t, lat, lon)
            if (alt > bestAlt) { bestAlt = alt; bestT = t }
            t += step
        }
        // Refinement stays inside the noon-to-noon window: at either
        // edge the unclamped ±step scan returned a culmination from
        // the neighbouring night, outside the window asked for.
        var rt = maxOf(start, bestT - step)
        val refineEnd = minOf(end, bestT + step)
        var rBestT = bestT
        var rBestAlt = bestAlt
        while (rt <= refineEnd) {
            val alt = altitudeAt(planet, rt, lat, lon)
            if (alt > rBestAlt) { rBestAlt = alt; rBestT = rt }
            rt += 60
        }
        return rBestT
    }

    /**
     * All seven planets at [epochSec], with today's rise/set for the local [date].
     * Returns an empty list without a location.
     */
    fun states(epochSec: Long, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): List<PlanetState> {
        if (lat.isNaN() || lon.isNaN()) return emptyList()
        val key = StatesKey(epochSec, date, lat, lon, zone)
        synchronized(cacheLock) {
            if (key == statesCacheKey) return statesCache ?: emptyList()
        }
        val j = jd(epochSec)
        val result = Planet.entries.map { p ->
            val (ra, dec, g) = geoAt(p, epochSec)
            val pos = horizontal(ra, dec, j, lat, lon)
            val (rise, set) = riseSet(p, date, lat, lon, zone)
            val alwaysUp = rise == 0L && set == 0L && pos.altitude > 0
            PlanetState(p, pos.altitude, pos.azimuth, magnitude(p, g), rise, set, alwaysUp)
        }
        synchronized(cacheLock) {
            statesCacheKey = key
            statesCache = result
        }
        return result
    }

    /** Geocentric RA/Dec (degrees) of [planet] at [epochSec]. */
    fun raDec(planet: Planet, epochSec: Long): Pair<Double, Double> {
        val (ra, dec, _) = geoAt(planet, epochSec)
        return ra to dec
    }

    /** Geocentric distance (km) of [planet] at [epochSec] — the same Keplerian positions as [raDec]. */
    fun distanceKm(planet: Planet, epochSec: Long): Double {
        val (_, _, g) = geoAt(planet, epochSec)
        return g.dist * AU_KM
    }

    /** Angular separation between two sky positions (degrees). */
    fun separation(ra1: Double, dec1: Double, ra2: Double, dec2: Double): Double {
        val cosSep = sinD(dec1) * sinD(dec2) + cosD(dec1) * cosD(dec2) * cosD(ra1 - ra2)
        return acos(cosSep.coerceIn(-1.0, 1.0)) * DEG
    }

    /** Elongation of [planet] from the Sun (degrees, 0–180) at [epochSec]. */
    fun elongation(planet: Planet, epochSec: Long): Double {
        // Planet RA/Dec are J2000, the Sun's are equinox of date — precess
        // the planet first, otherwise the elongation is off by ~0.38°.
        val (ra, dec) = raDec(planet, epochSec)
        val (raDate, decDate) = precessToDate(ra, dec, jd(epochSec))
        val (sunRa, sunDec) = Astro.sunRaDec(epochSec)
        return separation(raDate, decDate, sunRa, sunDec)
    }

}
