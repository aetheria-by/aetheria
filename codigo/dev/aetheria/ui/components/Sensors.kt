package dev.aetheria.ui.components

import android.hardware.GeomagneticField
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import android.hardware.Sensor
import androidx.compose.ui.Modifier
import android.hardware.SensorEvent
import androidx.compose.ui.geometry.Offset
import android.hardware.SensorEventListener
import androidx.compose.ui.graphics.Brush
import android.hardware.SensorManager
import androidx.compose.ui.graphics.Color
import android.view.Surface
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.DisposableEffect
import kotlin.math.PI
import androidx.compose.runtime.LaunchedEffect
import kotlin.math.abs
import androidx.compose.runtime.Stable
import kotlin.math.atan2
import androidx.compose.runtime.State
import kotlin.math.exp
import androidx.compose.runtime.getValue
import kotlin.math.hypot
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.sin
import androidx.compose.runtime.mutableStateOf
import kotlin.math.sqrt
import androidx.compose.runtime.remember
import kotlin.math.tan
import androidx.compose.runtime.setValue

/** Device heading in degrees clockwise from TRUE north (magnetic declination applied), low-pass filtered and "unwrapped" (may exceed 0..360) so rotations animate smoothly. Null when the device has no compass. */
@Composable
fun rememberHeading(lat: Double, lon: Double): State<Float?> {
    val state = remember { mutableStateOf<Float?>(null) }
    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(lat, lon) {
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        if (sensorManager == null || sensor == null) return@DisposableEffect onDispose { }
        val declination = declinationFor(lat, lon)
        val rotation = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var smoothed = Float.NaN
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}

            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotation, e.values)
                var axisX = SensorManager.AXIS_X
                var axisY = SensorManager.AXIS_Y
                when (view.display?.rotation ?: Surface.ROTATION_0) {
                    Surface.ROTATION_90 -> { axisX = SensorManager.AXIS_Y; axisY = SensorManager.AXIS_MINUS_X }
                    Surface.ROTATION_180 -> { axisX = SensorManager.AXIS_MINUS_X; axisY = SensorManager.AXIS_MINUS_Y }
                    Surface.ROTATION_270 -> { axisX = SensorManager.AXIS_MINUS_Y; axisY = SensorManager.AXIS_X }
                }
                SensorManager.remapCoordinateSystem(rotation, axisX, axisY, remapped)
                SensorManager.getOrientation(remapped, orientation)
                val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat() + declination
                if (smoothed.isNaN()) smoothed = azimuth
                val delta = ((azimuth - smoothed) % 360f + 540f) % 360f - 180f
                smoothed += delta * 0.18f
                // The compass fires ~50×/s even with the phone still — its
                // noise would recompose readers non-stop. Only emit when
                // the heading moved at least 0.5°: the dial stays fluid
                // and a still phone recomposes nothing.
                val last = state.value
                val moved = last == null ||
                    abs(((smoothed - last) % 360f + 540f) % 360f - 180f) >= 0.5f
                if (moved) state.value = smoothed
            }
        }
        // UI delay is plenty for a compass dial (GAME fired ~50x/s
        // and burned battery for a 0.5-degree deadband downstream).
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }
    return state
} // rememberHeading

/** Magnetic declination at [lat]/[lon] now, or 0 when it can't be computed. */
private fun declinationFor(lat: Double, lon: Double): Float = runCatching {
    GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination
}.getOrDefault(0f)

/** Liquid state driven by the accelerometer: tilt follows gravity, shakes make waves. */
@Stable
class SloshState {
    /** Surface tilt in radians, in screen space (positive = clockwise). */
    var tilt by mutableFloatStateOf(0f)

    /** Wave amplitude as a fraction of the container height. */
    var amp by mutableFloatStateOf(0.02f)

    var phase by mutableFloatStateOf(0f)
    internal var vel = 0f
    internal var kick = 0f
    internal var target = 0f
} // SloshState

@Composable fun rememberSlosh(): SloshState {
    val state = remember { SloshState() }
    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) return@DisposableEffect onDispose { }
        var lastMagnitude = Float.NaN
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}

            override fun onSensorChanged(e: SensorEvent) {
                var x = e.values[0]
                var y = e.values[1]
                val z = e.values[2]
                when (view.display?.rotation ?: Surface.ROTATION_0) {
                    Surface.ROTATION_90 -> { val t = x; x = -y; y = t }
                    Surface.ROTATION_180 -> { x = -x; y = -y }
                    Surface.ROTATION_270 -> { val t = x; x = y; y = -t }
                }
                // Direction of "up" in the screen plane; fades out when the phone lies flat.
                val inPlane = hypot(x, y)
                val weight = (inPlane / 4f).coerceIn(0f, 1f)
                state.target = (atan2(x, y) * weight).coerceIn(-0.75f, 0.75f)
                val magnitude = sqrt(x * x + y * y + z * z)
                if (!lastMagnitude.isNaN()) {
                    // Deadband: sensor noise on a still phone kept
                    // kicking the surface awake forever.
                    val delta = abs(magnitude - lastMagnitude)
                    if (delta > 0.15f) state.kick += delta.coerceAtMost(12f) * 0.006f
                }
                lastMagnitude = magnitude
            }
        }
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }
    LaunchedEffect(state) {
        var lastFrame = 0L
        while (true) {
            // Settled water stops the frame loop: amplitude used to
            // floor at 0.012 and phase advanced forever, so a still
            // phone recomposed and redrew the fill at frame rate
            // indefinitely. While settled, poll slowly for a new
            // tilt/kick from the sensor instead of spinning frames.
            val settled = state.amp == 0f && state.kick == 0f &&
                abs(state.target - state.tilt) < 0.0005f && abs(state.vel) < 0.001f
            if (settled) {
                if (state.tilt != state.target) state.tilt = state.target
                state.vel = 0f
                lastFrame = 0L
                delay(50)
                continue
            }
            withFrameNanos { now ->
                val dt = if (lastFrame == 0L) 0.016f
                else ((now - lastFrame) / 1e9f).coerceIn(0.001f, 0.05f)
                lastFrame = now
                // Under-damped spring: the surface overshoots and settles like real water.
                val force = (state.target - state.tilt) * 38f - state.vel * 3.2f
                state.vel += force * dt
                val newTilt = state.tilt + state.vel * dt
                if (abs(newTilt - state.tilt) > 0.00001f) state.tilt = newTilt
                var amplitude = state.amp * exp(-1.1f * dt) + abs(state.vel) * dt * 0.05f + state.kick
                state.kick = 0f
                amplitude = amplitude.coerceIn(0f, 0.22f)
                // Snap the tail to exactly zero so the loop above can stop.
                if (amplitude < 0.0005f && abs(state.vel) < 0.001f) amplitude = 0f
                if (amplitude != state.amp) state.amp = amplitude
                if (amplitude > 0f) state.phase += dt * (2.2f + amplitude * 14f)
            }
        } // frame loop
    }
    return state
} // rememberSlosh

/** Water that fills [fraction] of the canvas and sloshes with [slosh]. Clip the modifier to a shape. */
@Composable fun WaterFill(
    fraction: Float,
    slosh: SloshState,
    color: Color = Color(0xFF4A9EFF),
    modifier: Modifier = Modifier,
) {
    val top = lerpColor(color, Color.White, 0.25f)
    val back = color.copy(alpha = 0.45f)
    val backPath = remember { Path() }
    val frontPath = remember { Path() }
    Canvas(modifier) {
        val width = size.width
        val height = size.height
        val f = fraction.coerceIn(0f, 1f)
        val baseY = height * (1 - f)
        val slope = tan(slosh.tilt)
        val amp = slosh.amp * height
        val phase = slosh.phase

        fun surfaceY(x: Float, frequency: Float, shift: Float): Float =
            baseY + (x - width / 2) * slope +
                sin(x / width * 2 * PI.toFloat() * 1.3f * frequency + phase + shift) * amp * 0.6f +
                sin(x / width * 2 * PI.toFloat() * 0.6f - phase * 1.4f + shift) * amp * 0.4f

        fun wavePath(path: Path, frequency: Float, shift: Float): Path = path.apply {
            reset()
            moveTo(0f, height)
            val steps = 40
            for (i in 0..steps) {
                val x = width * i / steps
                lineTo(x, surfaceY(x, frequency, shift))
            }
            lineTo(width, height)
            close()
        }
        drawPath(wavePath(backPath, 1.4f, 2.1f), back)
        drawPath(
            wavePath(frontPath, 1f, 0f),
            Brush.verticalGradient(listOf(top, color), startY = baseY - amp, endY = height),
        )
        // Bubbles rising through the water.
        for (i in 0 until 5) {
            val bubbleX = width * (0.15f + i * 0.17f)
            val travel = ((phase * 0.08f + i * 0.37f) % 1f)
            val bubbleY = height - travel * (height - baseY)
            if (bubbleY > surfaceY(bubbleX, 1f, 0f) + 4f) {
                drawCircle(Color.White.copy(alpha = 0.25f), 2.5f + i % 3, Offset(bubbleX, bubbleY))
            }
        } // bubbles
    }
} // WaterFill

private fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)
