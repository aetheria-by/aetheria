package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R
import kotlin.math.ln

/**
 * A major moon of a planet: name, mean diameter, orbital semi-major axis
 * (from the planet's centre) and orbital period. Standard NASA/JPL values
 * (Planetary Satellite Physical Parameters / Mean Orbital Elements):
 * diameters are mean diameters, distances are semi-major axes, periods are
 * sidereal orbital periods in days. Only the principal moons are listed —
 * never the full catalogues (115 for Jupiter, 274 for Saturn).
 *
 * The Earth's Moon lives here too, as [earthMoon], for the Earth detail's
 * sphere; it never opens a new detail — tapping it opens the existing Moon
 * detail ([dev.aetheria.ui.Picked.Moon] is internal to the chart screen,
 * so the wiring stays there).
 */
data class MajorMoon(
    @StringRes val nameRes: Int,
    /** Mean diameter, km. */
    val diameterKm: Double,
    /** Semi-major axis, km from the planet's centre. */
    val orbitKm: Double,
    /** Sidereal orbital period, days. */
    val periodDays: Double,
    /** Retrograde orbit (Triton). */
    val retrograde: Boolean = false,
    /** One short characteristic of the moon. */
    @StringRes val noteRes: Int,
)

object PlanetMoons {

    /** The Earth's Moon (the same data as the chart's Moon detail). */
    val earthMoon = MajorMoon(
        R.string.a3ptr_moon, 3474.0, 384399.0, 27.322,
        noteRes = R.string.a5moon_moon_note,
    )

    fun forPlanet(planet: Planet): List<MajorMoon> = when (planet) {
        Planet.MERCURY, Planet.VENUS -> emptyList()
        Planet.MARS -> listOf(
            MajorMoon(R.string.a5moon_phobos, 22.0, 9377.0, 0.319, noteRes = R.string.a5moon_phobos_note),
            MajorMoon(R.string.a5moon_deimos, 12.0, 23460.0, 1.262, noteRes = R.string.a5moon_deimos_note),
        )
        Planet.JUPITER -> listOf(
            MajorMoon(R.string.a5moon_io, 3643.0, 421700.0, 1.769, noteRes = R.string.a5moon_io_note),
            MajorMoon(R.string.a5moon_europa, 3122.0, 671034.0, 3.551, noteRes = R.string.a5moon_europa_note),
            MajorMoon(R.string.a5moon_ganymede, 5268.0, 1070412.0, 7.155, noteRes = R.string.a5moon_ganymede_note),
            MajorMoon(R.string.a5moon_callisto, 4821.0, 1882709.0, 16.689, noteRes = R.string.a5moon_callisto_note),
        )
        Planet.SATURN -> listOf(
            MajorMoon(R.string.a5moon_mimas, 396.0, 185539.0, 0.942, noteRes = R.string.a5moon_mimas_note),
            MajorMoon(R.string.a5moon_enceladus, 504.0, 237950.0, 1.370, noteRes = R.string.a5moon_enceladus_note),
            MajorMoon(R.string.a5moon_tethys, 1062.0, 294619.0, 1.888, noteRes = R.string.a5moon_tethys_note),
            MajorMoon(R.string.a5moon_dione, 1123.0, 377396.0, 2.737, noteRes = R.string.a5moon_dione_note),
            MajorMoon(R.string.a5moon_rhea, 1527.0, 527108.0, 4.518, noteRes = R.string.a5moon_rhea_note),
            MajorMoon(R.string.a5moon_titan, 5150.0, 1221930.0, 15.945, noteRes = R.string.a5moon_titan_note),
            MajorMoon(R.string.a5moon_iapetus, 1470.0, 3560820.0, 79.322, noteRes = R.string.a5moon_iapetus_note),
        )
        Planet.URANUS -> listOf(
            MajorMoon(R.string.a5moon_miranda, 472.0, 129390.0, 1.413, noteRes = R.string.a5moon_miranda_note),
            MajorMoon(R.string.a5moon_ariel, 1158.0, 191020.0, 2.520, noteRes = R.string.a5moon_ariel_note),
            MajorMoon(R.string.a5moon_umbriel, 1169.0, 266300.0, 4.144, noteRes = R.string.a5moon_umbriel_note),
            MajorMoon(R.string.a5moon_titania, 1578.0, 435910.0, 8.706, noteRes = R.string.a5moon_titania_note),
            MajorMoon(R.string.a5moon_oberon, 1523.0, 583520.0, 13.463, noteRes = R.string.a5moon_oberon_note),
        )
        Planet.NEPTUNE -> listOf(
            MajorMoon(R.string.a5moon_proteus, 420.0, 117646.0, 1.122, noteRes = R.string.a5moon_proteus_note),
            MajorMoon(R.string.a5moon_triton, 2707.0, 354759.0, 5.877, retrograde = true, noteRes = R.string.a5moon_triton_note),
            MajorMoon(R.string.a5moon_nereid, 340.0, 5513818.0, 360.130, noteRes = R.string.a5moon_nereid_note),
        )
    }

    /**
     * Illustrative position angle (degrees) of a moon around its planet —
     * on the sky chart and on the detail sphere, the moons are spaced
     * evenly around the planet. The ANGULAR SEPARATION on the chart is
     * real (orbit radius ÷ Earth–planet distance); the angle around the
     * planet is NOT the real orbital phase — that would need each moon's
     * orbital elements at the epoch, which the app does not carry.
     */
    fun angleDeg(index: Int, count: Int): Double =
        if (count <= 1) 35.0 else 35.0 + index * (360.0 / count)

    /**
     * Position angle (degrees) of a moon on the ORBIT MAP (13.8.12):
     * the golden angle (137.508°) per index — consecutive moons land
     * ~137.5° apart, so the angle has NO correlation with the orbital
     * distance and the moons sit on their circular rings instead of
     * tracing a spiral (the old [angleDeg] spaces moons evenly, so with
     * radii growing with distance the map drew a spiral, as the user saw
     * on the 13.8.11 Jupiter map). The index is stable — [orbitMoons]
     * is a fixed list sorted by orbit — so each moon keeps the same
     * angle every time the map opens. Still illustrative, not the real
     * orbital phase (see [angleDeg]).
     */
    fun orbitAngleDeg(index: Int): Double = (index * 137.508) % 360.0

    /**
     * Display radius of a moon on the detail sphere, in units of the globe
     * radius: log-spaced between 1.22 R (innermost) and 1.62 R (outermost),
     * so the moons sit just outside the globe and fit the canvas. Real
     * orbital radii would put the outer moons far off screen (Callisto
     * orbits at 26 Jupiter radii, Nereid at 223 Neptune radii). A minimum
     * gap of 0.05 R between consecutive moons keeps close neighbours
     * (Saturn's inner moons) from piling onto each other.
     */
    fun displayRadiusR(moon: MajorMoon, moons: List<MajorMoon>): Float {
        if (moons.size <= 1) return 1.45f
        val sorted = moons.sortedBy { it.orbitKm }
        val minLn = ln(sorted.first().orbitKm)
        val maxLn = ln(sorted.last().orbitKm)
        fun logRadius(m: MajorMoon): Float {
            val f = if (maxLn <= minLn) 0.5 else (ln(m.orbitKm) - minLn) / (maxLn - minLn)
            return (1.22f + 0.40f * f).toFloat()
        }
        var prev = 0f
        for (m in sorted) {
            val r = maxOf(logRadius(m), prev + 0.05f)
            if (m == moon) return r
            prev = r
        }
        return logRadius(moon)
    }

    /**
     * Minimum on-screen distance of a moon from its planet on the sky
     * chart, in normalised chart units: log-spaced between 0.30
     * (innermost) and 0.70 (outermost), with a minimum gap of 0.05
     * between consecutive moons — so the moons spread over several
     * rings instead of all piling onto a single ring (which made
     * Saturn look like an atom). The floor is 0.30, not 0.20: at
     * strong zoom the planet's halo reaches 0.20 normalised units
     * (9 px × 12 zoom scale, over half the shortest screen side),
     * so a moon at 0.20 sat exactly on the halo edge and read as
     * touching the planet disc. Applies to every planet with moons,
     * not only Saturn. A moon whose real projected separation is larger
     * keeps it; this is only the floor.
     */
    fun chartMinRadiusNorm(orbitKm: Double, allOrbitKm: List<Double>): Float {
        val sorted = allOrbitKm.sorted()
        if (sorted.size <= 1) return 0.30f
        val minLn = ln(sorted.first())
        val maxLn = ln(sorted.last())
        fun logRadius(orbit: Double): Float {
            val f = if (maxLn <= minLn) 0.5 else (ln(orbit) - minLn) / (maxLn - minLn)
            return (0.30f + 0.40f * f).toFloat()
        }
        var prev = 0f
        for (orbit in sorted) {
            val r = maxOf(logRadius(orbit), prev + 0.05f)
            if (orbit == orbitKm) return r
            prev = r
        }
        return logRadius(orbitKm)
    }

    /**
     * Orbit radius on the orbit map, as a fraction of the map's maximum
     * radius: log-spaced between 0.22 (innermost) and 0.80 (outermost).
     * The planet disc on the map is 0.10 of the maximum radius, so even
     * the innermost moon sits clearly outside the disc — unlike the sky
     * chart, where the same moons crowd against the enlarged planet.
     * Real orbital radii would put the outer moons far off screen
     * (Callisto orbits at 26 Jupiter radii, Nereid at 223 Neptune
     * radii), so the log scale keeps the distances close to reality
     * while fitting every moon on one map.
     *
     * The minimum gap between consecutive moons is measured from the
     * previous orbit's LOG radius, not from the previous enforced
     * radius: the old chain (max(logR, prevEnforced + gap)) added one
     * gap per moon ON TOP of the log growth, so a complete map
     * overflowed the documented span — Jupiter's outer moons landed
     * at 1.24 and Saturn's at 1.23 (past the map edge at 1.0) instead
     * of 0.80, with 88 of 115 Jupiter moons and 205 of 274 Saturn
     * moons past 0.80. Here each moon sits at most one gap past its
     * true log radius (≤ 0.005 for Jupiter, ≤ 0.0022 for Saturn),
     * the outermost stays at 0.80, and neighbours on nearly the same
     * ring still differ in angle (golden angle), so they never overlap.
     */
    fun orbitMapRadiusFraction(orbitKm: Double, allOrbitKm: List<Double>): Float {
        val sorted = allOrbitKm.sorted()
        if (sorted.size <= 1) return 0.50f
        val minLn = ln(sorted.first())
        val maxLn = ln(sorted.last())
        // Minimum gap between consecutive moons shrinks with the count
        // (0.05 for a few moons, down to the span divided by the count
        // for a full system), so neighbours stay separable even when
        // their log radii are nearly the same.
        val gap = minOf(0.05f, (0.58f / sorted.size).toFloat())
        fun logRadius(orbit: Double): Float {
            val f = if (maxLn <= minLn) 0.5 else (ln(orbit) - minLn) / (maxLn - minLn)
            return (0.22f + 0.58f * f).toFloat()
        }
        var prevLog = Float.NEGATIVE_INFINITY
        for (orbit in sorted) {
            val r = maxOf(logRadius(orbit), prevLog + gap).coerceAtMost(0.80f)
            if (orbit == orbitKm) return r
            prevLog = logRadius(orbit)
        }
        return logRadius(orbitKm).coerceAtMost(0.80f)
    }
}

/**
 * A moon beyond the principal ones: name and orbital data as literal
 * values (no string resource), from published mean orbital elements
 * (Wikipedia, compiled from NASA/JPL). Diameter 0.0 means unknown;
 * period 0.0 means unknown. Never invented — a moon without a published
 * semi-major axis is not listed at all.
 */
data class MinorMoon(
    val name: String,
    val diameterKm: Double,
    val orbitKm: Double,
    val periodDays: Double,
    val retrograde: Boolean = false,
    /** Orbital group when published (e.g. Ananke, Norse), else "". */
    val group: String = "",
)

/**
 * One moon on the orbit map: either a principal moon (with string
 * resources, photo and full detail) or a minor moon (literal detail).
 */
data class OrbitMoon(
    val major: MajorMoon?,
    val minor: MinorMoon?,
) {
    val orbitKm: Double get() = major?.orbitKm ?: minor!!.orbitKm
    val diameterKm: Double get() = major?.diameterKm ?: minor!!.diameterKm
    val periodDays: Double get() = major?.periodDays ?: minor!!.periodDays
    val retrograde: Boolean get() = major?.retrograde ?: minor!!.retrograde
    val isMajor: Boolean get() = major != null
    val group: String get() = minor?.group ?: ""
}

/** All moons of a planet for the orbit map: principal + minor, by orbit. */
fun PlanetMoons.orbitMoons(planet: Planet): List<OrbitMoon> {
    val majors = forPlanet(planet).map { OrbitMoon(it, null) }
    val minors = minorMoons(planet).map { OrbitMoon(null, it) }
    return (majors + minors).sortedBy { it.orbitKm }
}
