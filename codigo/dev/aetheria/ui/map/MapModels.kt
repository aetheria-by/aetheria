package dev.aetheria.ui.map

import androidx.annotation.StringRes
import dev.aetheria.L
import dev.aetheria.R
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.floor
import kotlin.math.exp
import kotlin.math.atan
import kotlin.math.atanh
import kotlin.math.sinh

/**
 * One labelled point pinned to the map: the device location or a saved place.
 *
 * The property order is part of the public shape: callers in WeatherApp
 * construct markers positionally, so the order below must not change.
 */
data class MapMarker(
    val key: String, val label: String,
    val lat: Double, val lon: Double,
    val temp: Double?, val code: Int?,
    val isDay: Boolean, val kind: MarkerKind,
)

enum class MarkerKind { SELF, SAVED }

/** The weather overlays. Exactly one is visible at a time. */
enum class MapLayer(
    @StringRes private val titleRes: Int,
    @StringRes private val shortRes: Int,
    private val model: Boolean = false,
) {
    NONE(R.string.map_layer_none_title, R.string.map_layer_none_short),
    RADAR(R.string.map_layer_radar_title, R.string.map_layer_radar_short),
    TEMPERATURE(R.string.map_layer_temperature_title, R.string.map_layer_temperature_short, true),
    WIND(R.string.map_layer_wind_title, R.string.map_layer_wind_short, true),
    CLOUDS(R.string.map_layer_clouds_title, R.string.map_layer_clouds_short, true),
    PRECIPITATION(R.string.map_layer_precipitation_title, R.string.map_layer_precipitation_short, true),
    STORMS(R.string.map_layer_storms_title, R.string.map_layer_storms_short);

    val short: String get() = L.s(shortRes)
    val title: String get() = L.s(titleRes)

    /** Layers drawn from the sampled Open-Meteo forecast grid. */
    val isModel: Boolean get() = model
}
/**
 * Web Mercator in normalised world coordinates: both axes run 0..1, x from
 * 180°W to 180°E and y from 85.0511°N (0) to 85.0511°S (1). The world wraps
 * in x, so a longitude may be represented by any x offset by a whole number.
 */
object Mercator {
    /** Latitude where the Mercator projection is cut off. */
    const val MAX_LAT = 85.05112878

    private const val HALF_CIRCLE = 180.0
    private const val FULL_CIRCLE = 360.0

    fun x(lon: Double): Double = (lon + HALF_CIRCLE) / FULL_CIRCLE

    fun y(lat: Double): Double {
        val radians = lat.coerceIn(-MAX_LAT, MAX_LAT) * PI / HALF_CIRCLE
        return 0.5 - atanh(sin(radians)) / (2.0 * PI)
    }

    /** Longitude for a world x that may be unwrapped; the result is -180..180. */
    fun lon(x: Double): Double = (x - floor(x)) * FULL_CIRCLE - HALF_CIRCLE

    fun lat(y: Double): Double {
        val n = PI * (1.0 - 2.0 * y.coerceIn(0.0, 1.0))
        return atan(sinh(n)) * HALF_CIRCLE / PI
    }

    /** Shortest signed distance between two world x values, in -0.5..0.5. */
    fun wrapDelta(dx: Double): Double {
        val shifted = dx + 0.5
        return shifted - floor(shifted) - 0.5
    }
}
