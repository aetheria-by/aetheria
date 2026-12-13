package dev.aetheria.ui.map

import kotlin.math.floor
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color

/**
 * A value → colour lookup backed by a 256-entry table. Colours may carry alpha.
 * Stops must be given in ascending value order.
 */
class Ramp(private val values: FloatArray, private val colors: IntArray) {
    private val lut = IntArray(256).also { table ->
        for (i in 0 until 256) table[i] = sample(min + (max - min) * i / 255f)
    }

    private fun sample(v: Float): Int {
        if (v <= values.first()) return colors.first()
        if (v >= values.last()) return colors.last()
        // Binary search for the enclosing stop pair.
        var lo = 0
        var hi = values.size - 1
        while (hi - lo > 1) {
            val mid = (lo + hi) / 2
            if (values[mid] <= v) lo = mid else hi = mid
        }
        val f = (v - values[lo]) / (values[hi] - values[lo])
        return mixArgb(colors[lo], colors[hi], f)
    }

    fun argb(value: Float): Int {
        val slot = ((value - min) / (max - min) * 255f).toInt().coerceIn(0, 255)
        return if (value.isNaN()) 0 else lut[slot]
    }

    /** This ramp's own stop colours (opaque ones only), for non-linear scales like precipitation. */
    fun stopColors(): List<Color> {
        val opaque = colors.filter { (it ushr 24) > 0 }
        return opaque.map { Color(it).copy(alpha = 1f) }
    }

    /** Evenly spaced colours for a legend gradient (alpha lifted so the bar stays visible). */
    fun legend(steps: Int = 12): List<Color> = List(steps) { i ->
        val c = Color(argb(min + (max - min) * i / (steps - 1f)))
        c.copy(alpha = 1f - (1f - c.alpha) * 0.65f)
    }

    /** Built-in ramps. */
    companion object {
        private fun mixArgb(a: Int, b: Int, f: Float): Int {
            fun channel(shift: Int): Int {
                val from = (a shr shift) and 0xFF
                val to = (b shr shift) and 0xFF
                return (from + (to - from) * f).toInt()
            }
            return (channel(24) shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
        }

        private fun of(vararg stops: Pair<Float, Long>): Ramp {
            val stopValues = FloatArray(stops.size) { stops[it].first }
            val stopColors = IntArray(stops.size) { stops[it].second.toInt() }
            return Ramp(stopValues, stopColors)
        }

        /** °C — continues the app's tempColor() ramp at both ends. */
        val Temperature = of(
            -40f to 0xFFE6E9FF, -25f to 0xFFB7A6FF, -15f to 0xFF9C7CFF,
            0f to 0xFF4A9EFF, 10f to 0xFF35C7B0, 20f to 0xFFFFC94D,
            30f to 0xFFFF8A3D, 40f to 0xFFE5484D, 50f to 0xFF9E1F45,
        )

        /** Wind speed in km/h. */
        val Wind = of(
            0f to 0xFF3B6FD8, 10f to 0xFF4A9EFF, 20f to 0xFF35C7B0,
            35f to 0xFF8BD346, 50f to 0xFFFFC94D, 70f to 0xFFFF8A3D,
            90f to 0xFFE5484D, 120f to 0xFFB0306A,
        )

        /** Precipitation in mm per hour; transparent when dry. */
        val Precipitation = of(
            0f to 0x004A9EFF, 0.09f to 0x004A9EFF, 0.1f to 0x8077C4FF,
            0.5f to 0xC04A9EFF, 1.5f to 0xE02E7BD9, 3f to 0xF035C7B0,
            6f to 0xFFFFC94D, 12f to 0xFFFF8A3D, 25f to 0xFFE5484D,
        )

        val CloudsDark = of(
            0f to 0x00E8EEF5, 15f to 0x00E8EEF5, 60f to 0x99E8EEF5, 100f to 0xF2F4F7FB,
        )
        val CloudsLight = of(
            0f to 0x00566170, 15f to 0x00566170, 60f to 0x8C566170, 100f to 0xE6424B57,
        )

        /** RainViewer's "Universal Blue" scheme, approximated, for the radar legend only. */
        val RadarLegend = listOf(
            Color(0xFF9BE1FF), Color(0xFF3DA5F4), Color(0xFF0C6BC4),
            Color(0xFF00468F), Color(0xFFFFEE00), Color(0xFFFF9300),
            Color(0xFFFF2600), Color(0xFFC10087), Color(0xFFFFAAFF),
        )

        fun forLayer(layer: MapLayer, dark: Boolean): Ramp? {
            if (layer == MapLayer.TEMPERATURE) return Temperature
            if (layer == MapLayer.WIND) return Wind
            if (layer == MapLayer.CLOUDS) return if (dark) CloudsDark else CloudsLight
            if (layer == MapLayer.PRECIPITATION) return Precipitation
            return null
        }
    }

    val min: Float get() = values[0]
    val max: Float get() = values[values.lastIndex]
}

/** Bitmap pixels per grid cell; the GPU stretches the field with bilinear filtering. */
private const val CELL_PX = 12

/** Bilinearly interpolates one hour of [values] into an ARGB bitmap covering the grid's corners. */
fun buildField(grid: FieldGrid, values: FloatArray, hour: Int, ramp: Ramp): Bitmap {
    val gridSpec = grid.spec
    val n = gridSpec.size
    val base = hour.coerceIn(0, grid.hours - 1) * n
    val w = (gridSpec.cols - 1) * CELL_PX + 1
    val h = (gridSpec.rows - 1) * CELL_PX + 1
    val pixels = IntArray(w * h)
    for (yy in 0 until h) {
        paintRow(pixels, w, yy, gridSpec, values, base, ramp)
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

private fun paintRow(pixels: IntArray, w: Int, yy: Int, spec: GridSpec, values: FloatArray, base: Int, ramp: Ramp) {
    val gy = yy.toFloat() / CELL_PX
    val j0 = floor(gy).toInt().coerceAtMost(spec.rows - 2)
    val fy = gy - j0
    (0 until w).forEach { xx -> paintPixel(pixels, w, yy, xx, spec, values, base, ramp, j0, fy) }
}

private fun paintPixel(pixels: IntArray, w: Int, yy: Int, xx: Int, spec: GridSpec, values: FloatArray, base: Int, ramp: Ramp, j0: Int, fy: Float) {
    val gx = xx.toFloat() / CELL_PX
    val i0 = floor(gx).toInt().coerceAtMost(spec.cols - 2)
    val fx = gx - i0
    pixels[yy * w + xx] = ramp.argb(sampleBilinear(values, base, spec.cols, i0, j0, fx, fy))
}

private fun sampleBilinear(v: FloatArray, base: Int, cols: Int, i: Int, j: Int, fx: Float, fy: Float): Float {
    val row = base + j * cols + i
    val a = v[row]
    val b = v[row + 1]
    val c = v[row + cols]
    val d = v[row + cols + 1]
    val anyMissing = a.isNaN() || b.isNaN() || c.isNaN() || d.isNaN()
    if (anyMissing) {
        // Fall back to the nearest valid corner instead of punching a hole.
        val nearest = if (fx < 0.5f) (if (fy < 0.5f) a else c) else (if (fy < 0.5f) b else d)
        if (!nearest.isNaN()) return nearest
        return listOf(a, b, c, d).firstOrNull { !it.isNaN() } ?: Float.NaN
    }
    return lerp(lerp(a, b, fx), lerp(c, d, fx), fy)
}

private fun lerp(a: Float, b: Float, f: Float): Float = a + (b - a) * f

/** Colours by tropical cyclone category (TD, TS, Cat 1–5). */
fun stormColor(storm: Storm): Color {
    if (storm.category == 0) {
        return if (storm.intensityKt >= 34) Color(0xFF35C7B0) else Color(0xFF4A9EFF)
    }
    val byCategory = listOf(
        Color(0xFFFFD84D),
        Color(0xFFFFA63D),
        Color(0xFFFF6B3D),
        Color(0xFFE5304D),
        Color(0xFFC2185B),
    )
    return byCategory.getOrElse(storm.category - 1) { Color(0xFFC2185B) }
}
