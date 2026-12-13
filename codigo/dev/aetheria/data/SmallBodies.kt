package dev.aetheria.data

import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dwarf planets and large asteroids (13.8.14): searchable only, NEVER drawn
 * on the sky chart (the rule: Earth, dwarf planets and asteroids appear
 * in the search, never on the chart).
 *
 * Positions are Keplerian, from osculating elements at a stated epoch
 * (JPL Small-Body Database / Minor Planet Center MPCORB, epoch
 * JD 2461200.5 = 2026-06-09 unless noted), propagated with the mean motion
 * n = 0.9856076686 / a^1.5 deg/day — the same Kepler solver pattern as
 * [Planets] and [Comets], but with mean anomaly at epoch instead of
 * J2000 elements + rates. No planetary perturbations are applied, so a
 * position is good to roughly a degree near the epoch and drifts slowly
 * after it: good enough to say where the object is and when it is up,
 * not an ephemeris. Magnitudes use m = H + 5·log10(r·Δ) (no phase term),
 * so they are a guide, not a promise.
 *
 * Physical data (diameters, periods, moons) are the standard published
 * values: NASA/JPL Small-Body Database and Wikipedia (IAU dwarf-planet
 * data). Pluto's moons: Charon, Styx, Nix, Kerberos, Hydra (5). Eris: 1
 * (Dysnomia). Haumea: 2 (Hiʻiaka, Namaka). Makemake: 1 (MK2). Ceres: 0.
 */
object SmallBodies {

    enum class Kind { DWARF, ASTEROID }

    /** One searchable small body. [epochJd] is the Julian day the elements below belong to. */
    data class SmallBody(
        val designation: String,
        /** Portuguese display name (shown when the device language is Portuguese). */
        val namePt: String,
        /** English display name. */
        val nameEn: String,
        val kind: Kind,
        /** Osculating elements at [epochJd]: a (AU), e, i (°), Ω (°), ω (°), M (°). */
        val a: Double,
        val e: Double,
        val iDeg: Double,
        val nodeDeg: Double,
        val argPeriDeg: Double,
        val meanAnomalyDeg: Double,
        val epochJd: Double,
        /** Absolute magnitude H. */
        val h: Double,
        /** Mean diameter, km. */
        val diameterKm: Double,
        /** Orbital period, years. */
        val periodYr: Double,
        val moons: Int,
        /** Moon names (Portuguese), null when none. */
        val moonNames: String?,
        /** Real photo of the body, asset in `photos/`, null when no verified good photo exists yet. */
        val photoAsset: String? = null,
    ) {
        /** Display name in the device language (Portuguese names only differ for a few bodies). */
        fun displayName(): String =
            if (Locale.getDefault().language == "pt") namePt else nameEn
    }

    /** Epoch shared by most bodies below: 2026-06-09 (JD 2461200.5), the JPL/MPCORB epoch. */
    private const val EPOCH_2026 = 2461200.5

    val DWARF_PLANETS: List<SmallBody> = listOf(
        // Pluto: JPL SBDB, epoch JD 2457588.5 (a/e/i/Ω/ω/M from the
        // SpaceCatalog JPL extract; H −0.55). Diameter 2,377 km (New
        // Horizons), period 248.1 yr.
        SmallBody(
            "134340", "Plutão", "Pluto", Kind.DWARF,
            39.5886, 0.2488, 17.15, 110.29, 113.71, 38.68, 2457588.5,
            -0.55, 2377.0, 248.1, 5, "Caronte, Estige, Nix, Cérbero, Hidra",
            photoAsset = "photos/body_pluto.jpg",
        ),
        // Ceres: MPCORB, epoch JD 2461200.5 (M 274.41935, ω 73.29420,
        // Ω 80.24863, i 10.58803, e 0.0796923, a 2.7655526, H 3.34).
        // Diameter 939 km, period 4.60 yr.
        SmallBody(
            "1", "Ceres", "Ceres", Kind.DWARF,
            2.7655526, 0.0796923, 10.58803, 80.24863, 73.29420, 274.41935, EPOCH_2026,
            3.34, 939.0, 4.60, 0, null,
            photoAsset = "photos/body_ceres.jpg",
        ),
        // Eris: JPL Horizons, epoch JD 2461200.5 (a 67.9339, e 0.4382385,
        // i 43.92583, Ω 36.00477, ω 150.79492, M 211.77443, H −1.26).
        // Diameter 2,326 km, period ~557 yr.
        SmallBody(
            "136199", "Éris", "Eris", Kind.DWARF,
            67.9339, 0.4382385, 43.92583, 36.00477, 150.79492, 211.77443, EPOCH_2026,
            -1.26, 2326.0, 557.0, 1, "Disnomia",
            photoAsset = "photos/body_eris.jpg",
        ),
        // Haumea: Wikipedia/JPL, epoch JD 2459200.5 (17 Dec 2020)
        // (a 43.116, e 0.19642, i 28.2137, Ω 122.167, ω 239.041,
        // M 218.205, H 0.43). Diameter ~1,632 km, period 283.1 yr.
        SmallBody(
            "136108", "Haumea", "Haumea", Kind.DWARF,
            43.116, 0.19642, 28.2137, 122.167, 239.041, 218.205, 2459200.5,
            0.43, 1632.0, 283.1, 2, "Hiʻiaka, Namaka",
            photoAsset = "photos/body_haumea.jpg",
        ),
        // Makemake: JPL SBDB, epoch JD 2461200.5 (a 45.5712106,
        // e 0.1588850, i 29.02785, Ω 79.29501, ω 297.09336,
        // M 169.93639, H −0.24). Diameter ~1,430 km, period 307.6 yr.
        SmallBody(
            "136472", "Makemake", "Makemake", Kind.DWARF,
            45.5712106, 0.1588850, 29.02785, 79.29501, 297.09336, 169.93639, EPOCH_2026,
            -0.24, 1430.0, 307.6, 1, "MK2",
            photoAsset = "photos/body_makemake.jpg",
        ),
    )

    val ASTEROIDS: List<SmallBody> = listOf(
        // 4 Vesta: MPCORB, epoch JD 2461200.5 (M 81.19019, ω 151.46856,
        // Ω 103.70135, i 7.14393, e 0.0902037, a 2.3613660, H 3.25).
        // Diameter 525 km, period 3.63 yr.
        SmallBody(
            "4", "Vesta", "Vesta", Kind.ASTEROID,
            2.3613660, 0.0902037, 7.14393, 103.70135, 151.46856, 81.19019, EPOCH_2026,
            3.25, 525.0, 3.63, 0, null,
            photoAsset = "photos/body_vesta.jpg",
        ),
        // 2 Pallas: MPCORB, epoch JD 2461200.5 (M 254.24963,
        // ω 310.96993, Ω 172.88661, i 34.93279, e 0.2307001,
        // a 2.7695590, H 4.12). Diameter 512 km, period 4.62 yr.
        SmallBody(
            "2", "Palas", "Pallas", Kind.ASTEROID,
            2.7695590, 0.2307001, 34.93279, 172.88661, 310.96993, 254.24963, EPOCH_2026,
            4.12, 512.0, 4.62, 0, null,
            photoAsset = "photos/body_pallas.jpg",
        ),
        // 10 Hygiea: MPCORB, epoch JD 2461200.5 (M 252.03443,
        // ω 312.42429, Ω 283.11984, i 3.82953, e 0.1067093,
        // a 3.1509741, H 5.65). Diameter 434 km, period 5.59 yr.
        SmallBody(
            "10", "Higia", "Hygiea", Kind.ASTEROID,
            3.1509741, 0.1067093, 3.82953, 283.11984, 312.42429, 252.03443, EPOCH_2026,
            5.65, 434.0, 5.59, 0, null,
            photoAsset = "photos/body_hygiea.jpg",
        ),
        // 3 Juno: MPCORB, epoch JD 2461200.5 (M 262.73228, ω 247.89506,
        // Ω 169.81163, i 12.98659, e 0.2556999, a 2.6709895, H 5.21).
        // Diameter 247 km, period 4.37 yr.
        SmallBody(
            "3", "Juno", "Juno", Kind.ASTEROID,
            2.6709895, 0.2556999, 12.98659, 169.81163, 247.89506, 262.73228, EPOCH_2026,
            5.21, 247.0, 4.37, 0, null,
            photoAsset = "photos/body_juno.jpg",
        ),
        // 433 Eros: JPL SBDB, epoch JD 2461200.5 (a 1.4582437,
        // e 0.2228780, i 10.82855, Ω 304.26797, ω 178.91814,
        // M 62.51145, H 11.16). Mean diameter 16.8 km, period 1.76 yr.
        SmallBody(
            "433", "Eros", "Eros", Kind.ASTEROID,
            1.4582437, 0.2228780, 10.82855, 304.26797, 178.91814, 62.51145, EPOCH_2026,
            11.16, 16.8, 1.76, 0, null,
            photoAsset = "photos/body_eros.jpg",
        ),
        // 511 Davida: JPL SBDB, epoch JD 2461200.5 (a 3.1617928,
        // e 0.1893733, i 15.94980, Ω 107.55416, ω 336.52984,
        // M 70.43603, H 6.42). Diameter ~289 km, period 5.62 yr.
        SmallBody(
            "511", "Davida", "Davida", Kind.ASTEROID,
            3.1617928, 0.1893733, 15.94980, 107.55416, 336.52984, 70.43603, EPOCH_2026,
            6.42, 289.0, 5.62, 0, null,
            photoAsset = "photos/body_davida.jpg",
        ),
        // 704 Interamnia: JPL SBDB, epoch JD 2461200.5 (a 3.056812,
        // e 0.155059, i 17.315282, Ω 280.167224, ω 94.061726,
        // M 221.14, H 6.34). Diameter 306 km, period 5.34 yr.
        SmallBody(
            "704", "Interamnia", "Interamnia", Kind.ASTEROID,
            3.056812, 0.155059, 17.315282, 280.167224, 94.061726, 221.14, EPOCH_2026,
            6.34, 306.0, 5.34, 0, null,
            photoAsset = "photos/body_interamnia.jpg",
        ),
        // 52 Europa: JPL SBDB, epoch JD 2461200.5 (a 3.094, e 0.112483,
        // i 7.48, Ω 128.57, ω 342.80, M 348.92, H 6.65).
        // Mean diameter ~319 km, period 5.44 yr.
        SmallBody(
            "52", "Europa", "Europa", Kind.ASTEROID,
            3.094, 0.112483, 7.48, 128.57, 342.80, 348.92, EPOCH_2026,
            6.65, 319.0, 5.44, 0, null,
            photoAsset = "photos/body_europa52.jpg",
        ),
    )

    val ALL: List<SmallBody> = DWARF_PLANETS + ASTEROIDS

    data class SmallBodyState(
        val body: SmallBody,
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

    private const val RAD = PI / 180
    private const val DEG = 180 / PI
    private const val EPS = 23.4393 // mean obliquity
    private fun norm(d: Double): Double = ((d % 360) + 360) % 360
    private fun sinD(d: Double) = sin(d * RAD)
    private fun cosD(d: Double) = cos(d * RAD)
    private fun jd(epochSec: Long): Double = epochSec / 86400.0 + 2440587.5

    /** Earth's heliocentric position (JPL Keplerian elements, same table as [Planets]). */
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

    /** Geocentric position and magnitude of [body] at [epochSec]; null when the solver fails. */
    fun state(body: SmallBody, epochSec: Long, lat: Double, lon: Double): SmallBodyState? {
        val j = jd(epochSec)
        // Mean motion from the Gaussian constant: n = 0.9856076686 / a^1.5 deg/day.
        val n = 0.9856076686 / (body.a * sqrt(body.a))
        val mDeg = norm(body.meanAnomalyDeg + n * (j - body.epochJd))
        var ea = (mDeg + body.e * sinD(mDeg)) * RAD
        val mr = mDeg * RAD
        repeat(20) { ea -= (ea - body.e * sin(ea) - mr) / (1 - body.e * cos(ea)) }
        val xp = body.a * (cos(ea) - body.e)
        val yp = body.a * sqrt(1 - body.e * body.e) * sin(ea)
        val v = atan2(yp, xp) * DEG
        val r = sqrt(xp * xp + yp * yp)
        val u = v + body.argPeriDeg
        val x = r * (cosD(body.nodeDeg) * cosD(u) - sinD(body.nodeDeg) * sinD(u) * cosD(body.iDeg))
        val y = r * (sinD(body.nodeDeg) * cosD(u) + cosD(body.nodeDeg) * sinD(u) * cosD(body.iDeg))
        val z = r * (sinD(u) * sinD(body.iDeg))
        val (ex, ey, ez) = earthHelio(j)
        val dx = x - ex
        val dy = y - ey
        val dz = z - ez
        val delta = sqrt(dx * dx + dy * dy + dz * dz)
        if (delta <= 0 || r <= 0) return null
        val xe = dx
        val ye = dy * cosD(EPS) - dz * sinD(EPS)
        val ze = dy * sinD(EPS) + dz * cosD(EPS)
        val ra = norm(atan2(ye, xe) * DEG)
        val dec = atan2(ze, sqrt(xe * xe + ye * ye)) * DEG
        val mag = body.h + 5 * log10(r * delta)
        val pos = Astro.skyPosition(ra, dec, epochSec, lat, lon)
        return SmallBodyState(body, ra, dec, r, delta, mag, pos.altitude, pos.azimuth)
    }
}
