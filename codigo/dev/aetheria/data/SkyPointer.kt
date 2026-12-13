package dev.aetheria.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dev.aetheria.L
import dev.aetheria.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sky pointer: point the phone at the sky and see what is in that direction.
 *
 * No permission is needed for the compass: the rotation vector (or the
 * accelerometer + magnetometer fallback) is not a runtime permission. Only the
 * location the app already has is used, to compute where the planets, the Moon,
 * the galactic centre, the Messier objects and the constellations are.
 *
 * The pure maths ([pointingFromRotationMatrix], [angularSeparation],
 * [snapshot], [targetsInDirection], [bestTarget]) is kept separate from the
 * sensor reading ([SkyPointerSensors]) so it can be checked by reading.
 *
 * "Pointing" means the direction the phone's top edge (+Y axis) looks at.
 * The card assumes portrait holding; in landscape the physical top edge is
 * still what is measured.
 */
object SkyPointer {

    private const val RAD = PI / 180
    private const val DEG = 180 / PI

    /** How close a target must be to the pointing direction to count as "in that direction". */
    const val DEFAULT_TOLERANCE_DEG = 15.0

    /** Where the phone points: azimuth clockwise from north, altitude above the horizon (degrees). */
    data class DevicePointing(val azimuth: Double, val altitude: Double)

    enum class Kind { PLANET, MOON, MILKY_WAY, DEEP_SKY, CONSTELLATION, STAR }

    data class SkyTarget(
        val kind: Kind,
        val name: String,
        val altitude: Double,
        val azimuth: Double,
        /** Visual magnitude for planets, null for the Moon and the Milky Way. */
        val magnitude: Double? = null,
        /** Extra detail: the Moon's phase name, the deep-sky kind label, or the anchor star of a constellation. */
        val detail: String? = null,
        /** Rise/set today (local time), 0 when the target neither rises nor sets today. Planets only. */
        val rise: Long = 0L,
        val set: Long = 0L,
        /** Planet identity, for the best-time scan. Null for the Moon and the Milky Way. */
        val planet: Planet? = null,
        /** Fixed sky position (RA/Dec, J2000, degrees) for deep-sky and constellation targets. */
        val raDeg: Double = Double.NaN,
        val decDeg: Double = Double.NaN,
        /** Deep-sky kind, for the label and the photo tip. Null for planets, the Moon and the Milky Way. */
        val deepSkyKind: DeepSky.Kind? = null,
        /** Minimum equipment that shows the target well. Null for planets, the Moon and the Milky Way. */
        val equipment: DeepSky.Equipment? = null,
    )

    /** The best photo target right now, with when and where it is highest. */
    data class BestTarget(
        val target: SkyTarget,
        /** Time of highest altitude in the next 12 h (0 when unknown). */
        val bestTime: Long,
        val bestAltitude: Double,
        val bestAzimuth: Double,
    )

    // ---------------------------------------------------------------- Pure maths

    /**
     * Pointing direction from a 3x3 rotation matrix as returned by
     * [SensorManager.getRotationMatrix] / getRotationMatrixFromVector
     * (row-major, world axes X east, Y north, Z up).
     *
     * The phone's top edge is its +Y axis, which in world coordinates is the
     * matrix's second column (R[1], R[4], R[7]): azimuth is atan2(east, north)
     * and altitude is asin(up).
     */
    fun pointingFromRotationMatrix(matrix: FloatArray): DevicePointing {
        require(matrix.size >= 9) { "rotation matrix needs 9 elements" }
        val east = matrix[1].toDouble()
        val north = matrix[4].toDouble()
        val up = matrix[7].toDouble().coerceIn(-1.0, 1.0)
        val azimuth = ((atan2(east, north) * DEG) % 360 + 360) % 360
        return DevicePointing(azimuth, asin(up) * DEG)
    }

    /** Angular separation between two sky directions, in degrees (0..180). */
    fun angularSeparation(alt1: Double, az1: Double, alt2: Double, az2: Double): Double {
        val cosC = (sin(alt1 * RAD) * sin(alt2 * RAD) +
            cos(alt1 * RAD) * cos(alt2 * RAD) * cos((az1 - az2) * RAD)).coerceIn(-1.0, 1.0)
        return acos(cosC) * DEG
    }

    /** Positions of the seven planets, the Moon, the galactic centre, the Messier objects and the constellations at [epochSec]. */
    fun snapshot(epochSec: Long, date: LocalDate, lat: Double, lon: Double, zone: ZoneId): List<SkyTarget> {
        if (lat.isNaN() || lon.isNaN()) return emptyList()
        val targets = ArrayList<SkyTarget>()
        Planets.states(epochSec, date, lat, lon, zone).forEach { p ->
            targets += SkyTarget(
                kind = Kind.PLANET,
                name = L.s(p.planet.nameRes),
                altitude = p.altitude,
                azimuth = p.azimuth,
                magnitude = p.magnitude,
                rise = p.rise,
                set = p.set,
                planet = p.planet,
            )
        }
        val moon = Astro.moonState(epochSec, lat, lon)
        targets += SkyTarget(
            kind = Kind.MOON,
            name = L.s(R.string.a3ptr_moon),
            altitude = moon.altitude,
            azimuth = moon.azimuth,
            detail = moon.name,
        )
        val gc = Astro.galacticCenterPosition(epochSec, lat, lon)
        targets += SkyTarget(
            kind = Kind.MILKY_WAY,
            name = L.s(R.string.a3ptr_milky_way),
            altitude = gc.altitude,
            azimuth = gc.azimuth,
        )
        DeepSky.messier.forEach { m ->
            val p = Astro.skyPosition(m.raDeg, m.decDeg, epochSec, lat, lon)
            targets += SkyTarget(
                kind = Kind.DEEP_SKY,
                name = m.nameRes?.let { "${m.designation} — ${L.s(it)}" } ?: m.designation,
                altitude = p.altitude,
                azimuth = p.azimuth,
                magnitude = m.magnitude,
                detail = L.s(DeepSky.kindLabel(m.kind)),
                raDeg = m.raDeg,
                decDeg = m.decDeg,
                deepSkyKind = m.kind,
                equipment = m.equipment,
            )
        }
        DeepSky.constellations.forEach { c ->
            val p = Astro.skyPosition(c.raDeg, c.decDeg, epochSec, lat, lon)
            targets += SkyTarget(
                kind = Kind.CONSTELLATION,
                name = L.s(c.nameRes),
                altitude = p.altitude,
                azimuth = p.azimuth,
                detail = c.anchorStar,
                raDeg = c.raDeg,
                decDeg = c.decDeg,
                deepSkyKind = DeepSky.Kind.CONSTELLATION,
                equipment = DeepSky.Equipment.NAKED_EYE,
            )
        }
        return targets
    }

    /** Targets above the horizon within [toleranceDeg] of the pointing direction, nearest first. */
    fun targetsInDirection(
        snapshot: List<SkyTarget>,
        pointing: DevicePointing,
        toleranceDeg: Double = DEFAULT_TOLERANCE_DEG,
    ): List<SkyTarget> =
        // Separation computed once per target: the filter + sortedBy
        // selector recomputed the trig for every comparison.
        snapshot.asSequence()
            .filter { it.altitude > 0 }
            .map { it to angularSeparation(pointing.altitude, pointing.azimuth, it.altitude, it.azimuth) }
            .filter { (_, separation) -> separation <= toleranceDeg }
            .sortedBy { (_, separation) -> separation }
            .map { (target, _) -> target }
            .toList()

    /**
     * The best photo target right now: the highest visible one among planets,
     * the Moon, the galactic centre, the Messier objects and the constellations
     * (altitude first, brighter magnitude breaks ties).
     * Null when nothing of these is above the horizon.
     * [bestTime] is when the winner is highest in the next 12 h (scanned every
     * 10 min for the Moon, the galactic centre and fixed deep-sky positions,
     * every 2 h refined to 30 min for planets).
     */
    fun bestTarget(snapshot: List<SkyTarget>, fromEpoch: Long, lat: Double, lon: Double, zone: ZoneId): BestTarget? {
        if (lat.isNaN() || lon.isNaN()) return null
        val winner = snapshot.filter { it.altitude > 0 }
            .sortedWith(compareByDescending<SkyTarget> { it.altitude }.thenBy { it.magnitude ?: Double.MAX_VALUE })
            .firstOrNull() ?: return null
        return when (winner.kind) {
            Kind.MOON -> scanBest(winner, fromEpoch) { t ->
                val m = Astro.moonState(t, lat, lon)
                m.altitude to m.azimuth
            }
            Kind.MILKY_WAY -> scanBest(winner, fromEpoch) { t ->
                val p = Astro.galacticCenterPosition(t, lat, lon)
                p.altitude to p.azimuth
            }
            Kind.PLANET -> scanBestPlanet(winner, fromEpoch, lat, lon, zone)
            // Fixed sky positions: the 10-minute scan works for them too.
            // STAR joins DEEP_SKY / CONSTELLATION here: a star's RA/Dec is fixed
            // for the scan, exactly like a deep-sky target.
            Kind.DEEP_SKY, Kind.CONSTELLATION, Kind.STAR -> scanBest(winner, fromEpoch) { t ->
                val p = Astro.skyPosition(winner.raDeg, winner.decDeg, t, lat, lon)
                p.altitude to p.azimuth
            }
        }
    }

    /** 10-minute scan over the next 12 h for the highest altitude. Includes [fromEpoch] itself. */
    private fun scanBest(winner: SkyTarget, fromEpoch: Long, posAt: (Long) -> Pair<Double, Double>): BestTarget {
        var bestT = fromEpoch
        var bestAlt = winner.altitude
        var bestAz = winner.azimuth
        var t = fromEpoch + 600
        while (t <= fromEpoch + 12 * 3600) {
            val (alt, az) = posAt(t)
            if (alt > bestAlt) { bestAlt = alt; bestAz = az; bestT = t }
            t += 600
        }
        return BestTarget(winner, bestT, bestAlt, bestAz)
    }

    /**
     * Best time for a planet. Planets.states() recomputes rise/set on every call,
     * so the scan is coarse (2 h steps over 12 h) and only refined to 30 min
     * around the peak — 7 + up to 9 calls, done once per forecast.
     */
    private fun scanBestPlanet(winner: SkyTarget, fromEpoch: Long, lat: Double, lon: Double, zone: ZoneId): BestTarget {
        val planet = winner.planet ?: return BestTarget(winner, fromEpoch, winner.altitude, winner.azimuth)
        fun altAzAt(t: Long): Pair<Double, Double> {
            val date = Instant.ofEpochSecond(t).atZone(zone).toLocalDate()
            val state = Planets.states(t, date, lat, lon, zone).firstOrNull { it.planet == planet }
                ?: return Double.NEGATIVE_INFINITY to Double.NaN
            return state.altitude to state.azimuth
        }
        var bestT = fromEpoch
        var bestAlt = winner.altitude
        var bestAz = winner.azimuth
        var t = fromEpoch + 2 * 3600
        while (t <= fromEpoch + 12 * 3600) {
            val (alt, az) = altAzAt(t)
            if (alt > bestAlt) { bestAlt = alt; bestAz = az; bestT = t }
            t += 2 * 3600
        }
        // Refine ±2 h around the peak in 30-minute steps, staying inside the
        // 12 h window: without the cap a peak at the end of the window would
        // be refined up to 14 h out.
        val refineEnd = (bestT + 2 * 3600).coerceAtMost(fromEpoch + 12 * 3600)
        var r = bestT - 2 * 3600 + 1800
        while (r <= refineEnd) {
            if (r > fromEpoch) {
                val (alt, az) = altAzAt(r)
                if (alt > bestAlt) { bestAlt = alt; bestAz = az; bestT = r }
            }
            r += 1800
        }
        return BestTarget(winner, bestT, bestAlt, bestAz)
    }
}

/**
 * Live compass reading. Prefers TYPE_ROTATION_VECTOR; falls back to
 * accelerometer + magnetometer when the device has no rotation vector sensor.
 * No permission needed. Create once, [start] in a DisposableEffect, [stop] on dispose.
 */
class SkyPointerSensors(context: Context) : SensorEventListener {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationVector = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    /** True when the device has a usable compass (rotation vector, or accel + magnetometer). */
    val available: Boolean get() = rotationVector != null || (accelerometer != null && magnetometer != null)

    private var onPointing: ((SkyPointer.DevicePointing) -> Unit)? = null
    private val rotationMatrix = FloatArray(9)
    private val accelReading = FloatArray(3)
    private val magReading = FloatArray(3)
    private var haveAccel = false
    private var haveMag = false

    /** Starts listening; returns false when the device has no compass sensors. */
    fun start(onPointing: (SkyPointer.DevicePointing) -> Unit): Boolean {
        if (!available) return false
        this.onPointing = onPointing
        if (rotationVector != null) {
            manager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else {
            manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
            manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI)
        }
        return true
    }

    fun stop() {
        onPointing = null
        manager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val listener = onPointing ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                listener(SkyPointer.pointingFromRotationMatrix(rotationMatrix))
            }
            Sensor.TYPE_ACCELEROMETER -> {
                event.values.copyInto(accelReading)
                haveAccel = true
                emitFromAccelMag(listener)
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                event.values.copyInto(magReading)
                haveMag = true
                emitFromAccelMag(listener)
            }
        }
    }

    private fun emitFromAccelMag(listener: (SkyPointer.DevicePointing) -> Unit) {
        if (!haveAccel || !haveMag) return
        if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
            listener(SkyPointer.pointingFromRotationMatrix(rotationMatrix))
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
}
