package dev.aetheria.data

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Bright periodic comets, computed on the device (no network).
 *
 * Orbital elements (J2000, heliocentric ecliptic) from the JPL Small-Body
 * Database (ssd.jpl.nasa.gov/sbdb.cgi), consulted 2026-12-07. Positions use
 * the same Kepler solver pattern as [Planets]; magnitudes use the usual
 * comet law m = H + 5·log10(Δ) + 10·log10(r), with n = 4 for the coma
 * activity. All of it is approximate — comets outburst and fade, so a
 * magnitude is a guide, not a promise. C/2023 A3 is near-parabolic
 * (e ≈ 0.9999); the solver clamps e to 0.99, which moves it by far less
 * than the pointing tolerance while it is bright. The same clamp trick is
 * used for C/2026 A2 (true e = 0.998, a = 825 AU) and C/2024 T5 (true
 * e = 1.0, parabolic): their stored a is q / 0.01, so the perihelion
 * distance q is preserved exactly under the clamp.
 *
 * A comet only counts as "bright" when it is magnitude 8.5 or brighter and
 * above the horizon at night — fainter ones are listed nowhere, they would
 * only be noise. When none qualifies, the section says so and gives the
 * next perihelion instead.
 *
 * The sky chart is different: it shows telescope comets too, down to
 * magnitude 14.0 ([MAX_MAG_CHART]), so the five December 2026 comets
 * (161P, C/2026 A2, 2P, 29P, C/2024 T5, brightest ≈ 11.4) appear at
 * their real positions. Only the chart uses that limit; the bright-comet
 * section, the search and the pointer keep the 8.5 rule.
 *
 * H is calibrated, not raw JPL M1: the n = 4 law with the JPL M1 values
 * gives magnitudes ~4 mag fainter than what observers report for these
 * comets, so each H below was chosen so the law reproduces the
 * Heavens-Above observed magnitudes of early December 2026
 * (161P 11.4, C/2026 A2 12.1–12.8, 2P 12.5–13.5, 29P 12.7–13.0,
 * C/2024 T5 12.8–13.1). 29P is the extreme case: it outbursts often and
 * sits near 6 AU, so its JPL M1 of 10.1 would put it at mag ≈ 21 under
 * this law while observers see ≈ 13. Its H here is the outburst-season
 * value; in quiescence it is fainter, and the chart magnitude stays a
 * guide, not a promise.
 */
object Comets {
    private const val RAD = PI / 180
    private const val DEG = 180 / PI
    private const val GAUSS = 0.01720209895 // Gaussian gravitational constant, rad/day
    private const val EPS = 23.4393 // mean obliquity
    private const val MAX_MAG = 8.5
    /** Sky-chart limit (telescope comets): the chart — and only the chart — shows comets down to mag 14.0. */
    private const val MAX_MAG_CHART = 14.0

    data class Comet(
        val designation: String,
        val name: String,
        val a: Double, // AU
        val e: Double,
        val iDeg: Double,
        val nodeDeg: Double,
        val argPeriDeg: Double,
        /** Perihelion passage, epoch seconds. */
        val tp: Long,
        /** Absolute magnitude H. */
        val h: Double,
        /** Real photo of the comet, asset in `photos/`, null when no verified good photo exists yet. */
        val photoAsset: String? = null,
    )

    data class CometState(
        val comet: Comet,
        val ra: Double,
        val dec: Double,
        /** Heliocentric distance, AU. */
        val r: Double,
        /** Geocentric distance, AU. */
        val delta: Double,
        val magnitude: Double,
        val altitude: Double,
        val azimuth: Double,
    )

    /** Brightest time tonight: best altitude, or null when never up at night. */
    data class BestTonight(val time: Long, val altitude: Double, val azimuth: Double)

    val ALL: List<Comet> = listOf(
        // 1P/Halley — a=17.834, e=0.96714, i=162.262, Ω=58.420, ω=111.333, Tp 1986-02-09.
        Comet("1P", "Halley", 17.834, 0.96714, 162.262, 58.420, 111.333, 508_291_200L, 5.0, photoAsset = "photos/comet_halley.jpg"),
        // 12P/Pons-Brooks — a=17.18, e=0.95459, i=74.192, Ω=255.855, ω=199.028, Tp 2024-04-21.
        Comet("12P", "Pons-Brooks", 17.18, 0.95459, 74.192, 255.855, 199.028, 1_713_683_520L, 5.0, photoAsset = "photos/comet_ponsbrooks.jpg"),
        // 13P/Olbers — a=16.86, e=0.9303, i=44.609, Ω=85.977, ω=64.641, Tp 2024-06-30.
        Comet("13P", "Olbers", 16.86, 0.9303, 44.609, 85.977, 64.641, 1_719_705_600L, 5.0, photoAsset = "photos/comet_olbers.jpg"),
        // 29P/Schwassmann-Wachmann — a=6.05, e=0.0448, i=9.36, Ω=312, ω=50.7, Tp 2019-03-07 (JPL SBDB).
        // H calibrated to the observed ≈ 12.7–13.0 of early Dec 2026 (see the header note); JPL M1 is 10.1.
        Comet("29P", "Schwassmann-Wachmann", 6.05, 0.0448, 9.36, 312.0, 50.7, 1_552_003_200L, 0.7, photoAsset = "photos/comet_schwassmann.jpg"),
        // C/2023 A3 (Tsuchinshan-ATLAS) — q=0.3914, e≈0.9999 (clamped to 0.99), i=139.107, Ω=21.559, ω=308.481, Tp 2024-09-27.
        Comet("C/2023 A3", "Tsuchinshan-ATLAS", 39.14, 0.99, 139.107, 21.559, 308.481, 1_727_395_200L, 5.5, photoAsset = "photos/comet_tsuchinshan_atlas.jpg"),
        // 161P/Hartley-IRAS — a=7.72, e=0.835, i=95.8, Ω=1.58, ω=47, Tp 2026-11-28 (JPL SBDB).
        // H calibrated to the observed ≈ 11.4 of 2026-12-06; JPL M1 is 13.9.
        Comet("161P", "Hartley-IRAS", 7.72, 0.835, 95.8, 1.58, 47.0, 1_795_838_342L, 9.5, photoAsset = "photos/comet_hartley.jpg"),
        // 2P/Encke — a=2.22, e=0.847, i=11.3, Ω=334, ω=187, Tp 2023-10-22 (JPL SBDB); next perihelion Feb 2027.
        // H calibrated to the observed ≈ 12.5–13.5 of early Dec 2026; JPL M1 is 15.9.
        Comet("2P", "Encke", 2.22, 0.847, 11.3, 334.0, 187.0, 1_697_980_492L, 11.7, photoAsset = "photos/comet_encke.jpg"),
        // C/2026 A2 (Bok) — true a=825, e=0.998, q=1.94; stored a=194 with e=0.99 so q is preserved under the clamp.
        // i=82.3, Ω=207, ω=156, Tp 2026-12-22 (JPL SBDB). H calibrated to the observed ≈ 12.1–12.8; JPL M1 is 9.4.
        Comet("C/2026 A2", "Bok", 194.0, 0.99, 82.3, 207.0, 156.0, 1_797_928_012L, 8.8),
        // C/2024 T5 (ATLAS) — parabolic (e=1.0), q=3.84; stored a=384 with e=0.99 so q is preserved under the clamp.
        // i=52.4, Ω=101, ω=352, Tp 2027-05-06 (JPL SBDB). H calibrated to the observed ≈ 12.8–13.1; JPL M1 is 5.8.
        Comet("C/2024 T5", "ATLAS", 384.0, 0.99, 52.4, 101.0, 352.0, 1_809_583_027L, 4.4),
    )

    private fun norm(d: Double): Double = ((d % 360) + 360) % 360
    private fun sinD(d: Double) = sin(d * RAD)
    private fun cosD(d: Double) = cos(d * RAD)
    private fun jd(epochSec: Long): Double = epochSec / 86400.0 + 2440587.5

    // Earth's heliocentric position (JPL Keplerian elements, same table as Planets).
    private fun earthHelio(jd: Double): Triple<Double, Double, Double> {
        val t = (jd - 2451545.0) / 36525.0
        val a = 1.00000261 + 0.00000562 * t
        val e = 0.01671123 - 0.00004392 * t
        val inc = -0.00001531 - 0.01294668 * t
        val l = 100.46457166 + 35999.37244981 * t
        val lp = 102.93768193 + 0.32327364 * t
        val om = 0.0
        return helioFromElements(a, e, inc, l, lp, om)
    }

    private fun helioFromElements(a: Double, e: Double, inc: Double, l: Double, lp: Double, om: Double): Triple<Double, Double, Double> {
        val w = norm(lp - om)
        val m = norm(l - lp)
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
        return Triple(x, y, z)
    }

    /** Position and magnitude of [comet] at [epochSec]; null when the solver fails. */
    fun state(comet: Comet, epochSec: Long, lat: Double, lon: Double): CometState? {
        val e = comet.e.coerceAtMost(0.99)
        val periodDays = 2 * PI * comet.a * sqrt(comet.a) / GAUSS
        val mDeg = norm((epochSec - comet.tp) / 86400.0 / periodDays * 360.0)
        // Solve Kepler's equation by Newton iteration (robust initial guess for high e).
        var ea = (mDeg + e * sinD(mDeg)) * RAD
        val mr = mDeg * RAD
        repeat(20) { ea -= (ea - e * sin(ea) - mr) / (1 - e * cos(ea)) }
        val xp = comet.a * (cos(ea) - e)
        val yp = comet.a * sqrt(1 - e * e) * sin(ea)
        val v = atan2(yp, xp) * DEG
        val r = sqrt(xp * xp + yp * yp)
        val u = v + comet.argPeriDeg
        val x = r * (cosD(comet.nodeDeg) * cosD(u) - sinD(comet.nodeDeg) * sinD(u) * cosD(comet.iDeg))
        val y = r * (sinD(comet.nodeDeg) * cosD(u) + cosD(comet.nodeDeg) * sinD(u) * cosD(comet.iDeg))
        val z = r * (sinD(u) * sinD(comet.iDeg))
        val (ex, ey, ez) = earthHelio(jd(epochSec))
        val dx = x - ex
        val dy = y - ey
        val dz = z - ez
        val delta = sqrt(dx * dx + dy * dy + dz * dz)
        if (delta <= 0 || r <= 0) return null
        // Geocentric ecliptic → equatorial.
        val xe = dx
        val ye = dy * cosD(EPS) - dz * sinD(EPS)
        val ze = dy * sinD(EPS) + dz * cosD(EPS)
        val ra = norm(atan2(ye, xe) * DEG)
        val dec = atan2(ze, sqrt(xe * xe + ye * ye)) * DEG
        val mag = comet.h + 5 * log10(delta) + 10 * log10(r)
        // The Newton solve above can diverge for the near-parabolic
        // comets (e = 0.99) near perihelion — 1 − e·cos E ≈ 0 blows the
        // step up and the position goes NaN. A NaN comet used to pass
        // the magnitude filter (NaN comparisons are false) and land on
        // the chart with a NaN position; fail the state instead.
        if (!ra.isFinite() || !dec.isFinite() || !mag.isFinite()) return null
        val pos = Astro.skyPosition(ra, dec, epochSec, lat, lon)
        return CometState(comet, ra, dec, r, delta, mag, pos.altitude, pos.azimuth)
    }

    /** Brightest time tonight (astronomical night), or null when never up at night. */
    fun bestTonight(comet: Comet, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): BestTonight? {
        // Cached by its full inputs: the scan re-solves the orbit every
        // 10 min across the night, and the chart rebuilds (and re-asks)
        // on every drag/pinch frame — without this the same night was
        // scanned again for every frame. Pure in its inputs, so the
        // cache is exact; capped so a long session cannot grow it
        // without bound (a clear drops the oldest nights first).
        val key = BestKey(comet.designation, date, lat, lon, zone)
        // Synchronised: the AR model and the search now build off the
        // main thread while the chart still asks from it. The scan
        // itself runs outside the lock, so a background build never
        // blocks a main-thread caller behind a whole night scan.
        synchronized(bestTonightLock) {
            if (bestTonightCache.containsKey(key)) return bestTonightCache[key]
        }
        val result = bestTonightUncached(comet, date, lat, lon, zone)
        synchronized(bestTonightLock) {
            if (bestTonightCache.size >= BEST_CACHE_MAX) bestTonightCache.clear()
            bestTonightCache[key] = result
        }
        return result
    }

    private data class BestKey(val designation: String, val date: LocalDate, val lat: Double, val lon: Double, val zone: ZoneId)
    private const val BEST_CACHE_MAX = 64
    private val bestTonightLock = Any()
    private val bestTonightCache = mutableMapOf<BestKey, BestTonight?>()

    private fun bestTonightUncached(comet: Comet, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): BestTonight? {
        val eve = Astro.sunDay(date, lat, lon, zone)
        val morn = Astro.sunDay(date.plusDays(1), lat, lon, zone)
        // N2 (2026-12-10): same coarse window as Seeing had — astro dusk
        // straight to sunset, skipping nautical/civil twilight, and null
        // in polar night. The scan then picked a "best" time in bright
        // twilight at high latitudes in summer, and no best time at all
        // in polar night, while the comet is up all night. Same chain as
        // Insights.stargazing for the same night.
        val start = eve.astroDusk.takeIf { it != 0L } ?: eve.nauticalDusk.takeIf { it != 0L }
            ?: eve.lastLight.takeIf { it != 0L } ?: eve.sunset.takeIf { it != 0L }?.plus(3600)
            ?: date.atTime(21, 0).atZone(zone).toEpochSecond()
        val end = morn.astroDawn.takeIf { it != 0L && it > start } ?: morn.nauticalDawn.takeIf { it != 0L && it > start }
            ?: morn.firstLight.takeIf { it != 0L && it > start } ?: morn.sunrise.takeIf { it != 0L && it > start }?.minus(3600)
            ?: date.plusDays(1).atTime(5, 0).atZone(zone).toEpochSecond()
        var best: BestTonight? = null
        var t = start
        while (t <= end) {
            val s = state(comet, t, lat, lon)
            if (s != null && s.altitude > 0 && (best == null || s.altitude > best.altitude)) {
                best = BestTonight(t, s.altitude, s.azimuth)
            }
            t += 600
        }
        return best
    }

    /** Comets bright enough to show tonight (magnitude ≤ 8.5 and up at night), brightest first. */
    fun visibleTonight(now: Long, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): List<Pair<CometState, BestTonight>> =
        visibleUpTo(now, date, lat, lon, zone, MAX_MAG)

    /**
     * Comets for the sky chart: telescope comets too, down to magnitude 14.0
     * ([MAX_MAG_CHART]) and up at night, brightest first. Only the chart
     * uses this; the bright-comet section, the search and the pointer keep
     * [visibleTonight] and its 8.5 limit.
     */
    fun visibleOnChart(now: Long, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): List<Pair<CometState, BestTonight>> =
        visibleUpTo(now, date, lat, lon, zone, MAX_MAG_CHART)

    private fun visibleUpTo(now: Long, date: LocalDate, lat: Double, lon: Double, zone: ZoneId, maxMag: Double): List<Pair<CometState, BestTonight>> {
        if (lat.isNaN() || lon.isNaN()) return emptyList()
        return ALL.mapNotNull { c ->
            val s = state(c, now, lat, lon) ?: return@mapNotNull null
            if (s.magnitude > maxMag) return@mapNotNull null
            val best = bestTonight(c, date, lat, lon, zone) ?: return@mapNotNull null
            s to best
        }.sortedBy { it.first.magnitude }
    }

    /** Next perihelion after [now] among the tracked comets (for the "none bright" line). */
    fun nextPerihelion(now: Long): Pair<Comet, Long>? {
        fun nextTp(c: Comet): Long {
            val periodSec = (2 * PI * c.a * sqrt(c.a) / GAUSS * 86400).toLong()
            if (periodSec <= 0) return c.tp
            var tp = c.tp
            while (tp <= now) tp += periodSec
            return tp
        }
        return ALL.map { it to nextTp(it) }.minByOrNull { it.second }
    }
}
