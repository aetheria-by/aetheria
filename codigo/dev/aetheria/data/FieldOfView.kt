package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R
import kotlin.math.atan
import kotlin.math.PI

/**
 * Field-of-view maths for the camera simulator (pure Kotlin, no Android APIs).
 *
 * Approximations, all standard:
 * - Thin-lens / pinhole geometry: FOV = 2·atan(sensor / (2·f)). No distortion,
 *   no focus breathing, no crop from in-body stabilisation.
 * - Sensor sizes are the nominal full-frame / APS-C / Micro Four Thirds /
 *   1-inch / 1/1.3-inch values manufacturers quote; real sensors vary by a
 *   few tenths of a millimetre and APS-C varies by brand (Canon 22.2 mm vs
 *   the 23.6 mm used here).
 * - Target angular sizes are mean apparent sizes as seen from Earth
 *   (Sun/Moon ~0.5°; planets at a typical opposition; Messier objects are
 *   the bright core / visible extent, not the full photographic halo — e.g.
 *   M31 spans ~3° photographically, ~178' is the bright disc used here).
 *   Planets change size with distance, so the values are ballpark, good
 *   enough to tell "fills the frame" from "a dot".
 * - [framing] compares the target's angular size with the frame's
 *   horizontal field of view; the vertical fit follows from the sensor
 *   aspect (the screen draws the target against the frame, so a tall
 *   target can still overflow vertically — the circle is drawn to scale
 *   against the frame width, so it spills past the top and bottom when
 *   it fills the frame).
 */

/** 2·atan(sensor / (2·f)), in degrees. [sensorMm] is one side of the sensor. */
fun fovDegrees(focalMm: Double, sensorMm: Double): Double {
    if (focalMm <= 0 || sensorMm <= 0) return Double.NaN
    return 2 * atan(sensorMm / (2 * focalMm)) * 180 / PI
}

/** Focal ratio ("f-number"): focal length / aperture diameter. */
fun focalRatio(focalMm: Double, apertureMm: Double): Double {
    if (apertureMm <= 0) return Double.NaN
    return focalMm / apertureMm
}

/** A camera sensor: its physical width and height in millimetres. */
data class SensorPreset(
    val name: String,
    val widthMm: Double,
    val heightMm: Double,
) {
    /** Width : height. */
    val aspect: Double get() = widthMm / heightMm
}

/** The five sensors photographers actually meet, widest first. */
object SensorPresets {
    val FULL_FRAME = SensorPreset("Full frame", 36.0, 24.0)
    val APS_C = SensorPreset("APS-C", 23.6, 15.6)
    val MICRO_FOUR_THIRDS = SensorPreset("Micro Four Thirds", 17.3, 13.0)
    val ONE_INCH = SensorPreset("1-inch", 13.2, 8.8)
    /** Typical phone main sensor (1/1.3-inch class). */
    val PHONE = SensorPreset("Phone 1/1.3\"", 9.8, 7.3)

    val ALL: List<SensorPreset> = listOf(FULL_FRAME, APS_C, MICRO_FOUR_THIRDS, ONE_INCH, PHONE)
}

/** How a target sits in the frame at a given field of view. */
data class Framing(
    /** True when the target's angular size fits inside the field of view. */
    val fits: Boolean,
    /** Target angular size as a percentage of the field of view (can exceed 100). */
    val fillPercent: Double,
)

/**
 * Target angular size [objectArcmin] (arcminutes) against a horizontal field
 * of view [fovDeg] (degrees). Fill = size / FOV × 100.
 */
fun framing(objectArcmin: Double, fovDeg: Double): Framing {
    if (fovDeg <= 0 || fovDeg.isNaN()) return Framing(fits = false, fillPercent = Double.NaN)
    val fill = objectArcmin / 60.0 / fovDeg * 100.0
    return Framing(fits = fill <= 100.0, fillPercent = fill)
}

/** A photographic target: its display name (string resource), apparent size and kind. */
data class FovTarget(
    @StringRes val nameRes: Int,
    /** Apparent angular size in arcminutes. */
    val sizeArcmin: Double,
    val kind: Kind,
) {
    enum class Kind { SUN, MOON, PLANET, GALAXY, NEBULA, CLUSTER }
}

/** Targets photographers actually point a camera at, with standard apparent sizes. */
object FovTargets {
    // Planets: apparent diameters in arcseconds at a typical opposition, / 60.
    val ALL: List<FovTarget> = listOf(
        FovTarget(R.string.a5fov_target_moon, 31.0, FovTarget.Kind.MOON),
        FovTarget(R.string.a5fov_target_sun, 32.0, FovTarget.Kind.SUN),
        FovTarget(R.string.dt_planet_jupiter, 45.0 / 60, FovTarget.Kind.PLANET),
        FovTarget(R.string.dt_planet_saturn, 18.0 / 60, FovTarget.Kind.PLANET),
        FovTarget(R.string.a5fov_target_saturn_rings, 40.0 / 60, FovTarget.Kind.PLANET),
        FovTarget(R.string.dt_planet_mars, 10.0 / 60, FovTarget.Kind.PLANET),
        FovTarget(R.string.dt_planet_venus, 25.0 / 60, FovTarget.Kind.PLANET),
        FovTarget(R.string.dt_planet_mercury, 8.0 / 60, FovTarget.Kind.PLANET),
        FovTarget(R.string.a5fov_target_m31, 178.0, FovTarget.Kind.GALAXY),
        FovTarget(R.string.a5fov_target_m42, 85.0, FovTarget.Kind.NEBULA),
        FovTarget(R.string.a5fov_target_m13, 20.0, FovTarget.Kind.CLUSTER),
        FovTarget(R.string.a5fov_target_m45, 110.0, FovTarget.Kind.CLUSTER),
        FovTarget(R.string.a5fov_target_m8, 90.0, FovTarget.Kind.NEBULA),
        FovTarget(R.string.a5fov_target_m51, 11.0, FovTarget.Kind.GALAXY),
        FovTarget(R.string.a5fov_target_m101, 29.0, FovTarget.Kind.GALAXY),
        FovTarget(R.string.a5fov_target_m104, 9.0, FovTarget.Kind.GALAXY),
        FovTarget(R.string.a5fov_target_m57, 1.4, FovTarget.Kind.NEBULA),
    )
}
