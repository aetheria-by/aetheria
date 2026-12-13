package dev.aetheria.ui.map
import dev.aetheria.data.readTextBounded

import dev.aetheria.L
import dev.aetheria.R
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import org.json.JSONArray
import java.io.IOException
import java.net.URL
import java.net.HttpURLConnection
import java.util.Locale
import kotlin.math.sqrt
import kotlin.math.roundToInt

/** One RainViewer radar image set; [time] is epoch seconds. */
data class RadarFrame(
    val time: Long,
    val source: TileSource,
    val forecast: Boolean,
)

data class RadarData(
    val frames: List<RadarFrame>,
    val fetchedAt: Long,
) {
    /** Index of the newest observed (non-forecast) frame, or 0 when there is none. */
    val latestPast: Int get() = frames.indices.lastOrNull { !frames[it].forecast } ?: 0
}

/** Forecast values sampled on a Mercator rectangle, corners included. */
class GridSpec(
    val x0: Double, val y0: Double,
    val x1: Double, val y1: Double,
    val cols: Int, val rows: Int,
    val zoom: Double,
) {
    companion object {
        /** A grid over the viewport plus a 15 % margin, shaped to its aspect ratio. */
        fun around(camera: MapCamera): GridSpec {
            val viewW = camera.right - camera.left
            val viewH = camera.bottom - camera.top
            val gridW = minOf(viewW * 1.3, 1.0).let { if (it <= 0) 0.01 else it }
            val top = (camera.top - viewH * 0.15).coerceAtLeast(0.0)
            val bottom = (camera.bottom + viewH * 0.15).coerceAtMost(1.0)
            val gridH = (bottom - top).coerceAtLeast(1e-6)
            val cols = sqrt(TARGET_POINTS * (gridW / gridH)).roundToInt().coerceIn(4, 14)
            val rows = (TARGET_POINTS.toDouble() / cols).roundToInt().coerceIn(4, 14)
            val spec = GridSpec(
                x0 = camera.x - gridW / 2, y0 = top,
                x1 = camera.x + gridW / 2, y1 = bottom,
                cols = cols, rows = rows, zoom = camera.zoom,
            )
            return spec
        }

        private const val TARGET_POINTS = 84
    }

    fun px(i: Int): Double = x0 + (x1 - x0) * i.toDouble() / (cols - 1)
    fun py(j: Int): Double = y0 + (y1 - y0) * j.toDouble() / (rows - 1)

    /** Whether this grid still covers the viewport at a comparable resolution. */
    fun covers(camera: MapCamera): Boolean {
        if (kotlin.math.abs(camera.zoom - zoom) > 1.1) return false
        val centreShift = Math.round(camera.x - (x0 + x1) / 2).toDouble()
        val slack = (x1 - x0) * 0.02
        val covered = camera.left - centreShift >= x0 - slack &&
            camera.right - centreShift <= x1 + slack &&
            camera.top >= y0 - slack &&
            camera.bottom <= y1 + slack
        return covered
    }

    val size: Int get() = cols * rows
}

/** Hourly model values for every grid point, indexed [hour * size + row * cols + col].
 * Units are Open-Meteo's (°C, km/h, °, %, hPa, mm). */
class FieldGrid(
    val spec: GridSpec, val times: LongArray,
    val temp: FloatArray, val wind: FloatArray,
    val windDir: FloatArray, val cloud: FloatArray,
    val pressure: FloatArray, val precip: FloatArray,
    val fetchedAt: Long,
) {
    fun values(layer: MapLayer): FloatArray? = when (layer) {
        MapLayer.WIND -> wind
        MapLayer.TEMPERATURE -> temp
        MapLayer.PRECIPITATION -> precip
        MapLayer.CLOUDS -> cloud
        MapLayer.NONE, MapLayer.RADAR, MapLayer.STORMS -> null
    }

    val hours: Int get() = times.size
}

/** An active tropical cyclone from the NHC. Intensity is in knots and movement
 * speed in mph — the NHC's own units; the km/h conversions live below. */
data class Storm(
    val id: String, val name: String,
    val classification: String, val intensityKt: Double,
    val pressureMb: Double, val lat: Double,
    val lon: Double, val movementDir: Double,
    val movementMph: Double, val lastUpdate: String?,
    val advisoryUrl: String?,
) {
    val classLabel: String
        get() {
            val cls = classification.uppercase(Locale.US)
            return when (cls) {
                "TD" -> L.s(R.string.map_storm_td)
                "STD" -> L.s(R.string.map_storm_std)
                "TS" -> L.s(R.string.map_storm_ts)
                "STS" -> L.s(R.string.map_storm_sts)
                "HU" -> if (category > 0) L.s(R.string.map_storm_hu_cat, category) else L.s(R.string.map_storm_hu)
                "TY" -> if (category > 0) L.s(R.string.map_storm_ty_cat, category) else L.s(R.string.map_storm_ty)
                "PTC" -> L.s(R.string.map_storm_ptc)
                "PC" -> L.s(R.string.map_storm_pc)
                else -> classification.ifBlank { L.s(R.string.map_storm_generic) }
            }
        }

    /** Saffir–Simpson category (1–5) for hurricanes and typhoons, 0 otherwise. */
    val category: Int
        get() {
            if (intensityKt.isNaN()) return 0
            var cat = 0
            for (limit in doubleArrayOf(64.0, 83.0, 96.0, 113.0, 137.0)) {
                if (intensityKt < limit) break
                cat++
            }
            return cat
        }

    val movementKmh: Double get() = movementMph * 1.609344
    val windKmh: Double get() = intensityKt * 1.852
}

/** Network access for the map's weather layers. Hosts: api.rainviewer.com,
 * api.open-meteo.com, www.nhc.noaa.gov (tiles come from *.basemaps.cartocdn.com
 * and tilecache.rainviewer.com through [TileLoader]). */
object MapData {
    private const val CONNECT_MS = 15_000
    private const val READ_MS = 20_000
    private const val HOURLY_FIELDS = "temperature_2m,wind_speed_10m,wind_direction_10m,cloud_cover,pressure_msl,precipitation"

    private fun download(url: String): String {
        val conn = openConnection(url)
        val body = try {
            readOrThrow(conn)
        } finally {
            conn.disconnect() // always close, even on failure
        }
        return body
    }

    private fun openConnection(url: String): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = CONNECT_MS
        conn.readTimeout = READ_MS
        conn.setRequestProperty("User-Agent", MAP_USER_AGENT)
        conn.setRequestProperty("Accept", "application/json")
        return conn
    }

    private fun readOrThrow(conn: HttpURLConnection): String {
        val code = conn.responseCode
        if (code !in 200..299) {
            val detail = runCatching { conn.errorStream?.use { it.readTextBounded(65536) } }.getOrNull().orEmpty()
            throw IOException("Server returned HTTP $code ${detail.take(160)}")
        }
        return conn.inputStream.use { it.readTextBounded(8388608) }
    }

    suspend fun radar(): RadarData {
        val json = withContext(Dispatchers.IO) { download("https://api.rainviewer.com/public/weather-maps.json") }
        return parseRadar(json, System.currentTimeMillis())
    }

    fun parseRadar(payload: String, now: Long): RadarData {
        val radarRoot = JSONObject(payload)
        val radar = radarRoot.optJSONObject("radar") ?: return RadarData(emptyList(), now)
        val host = radarRoot.optString("host", "https://tilecache.rainviewer.com").trimEnd('/')
        val frames = ArrayList<RadarFrame>()
        collectFrames(radar.optJSONArray("past"), host, false, frames)
        collectFrames(radar.optJSONArray("nowcast"), host, true, frames)
        return RadarData(frames.sortedBy { it.time }, now)
    }

    private fun collectFrames(arr: JSONArray?, host: String, forecast: Boolean, out: MutableList<RadarFrame>) {
        if (arr == null) return
        (0 until arr.length()).forEach { i -> addFrame(arr, i, host, forecast, out) }
    }

    private fun addFrame(arr: JSONArray, i: Int, host: String, forecast: Boolean, out: MutableList<RadarFrame>) {
        val entry = arr.optJSONObject(i) ?: return
        val path = entry.optString("path").takeIf { it.isNotBlank() } ?: return
        out += RadarFrame(entry.optLong("time"), TileSource.radar(host, path), forecast)
    }

    private fun Double.threeDecimals() = String.format(Locale.US, "%.3f", this)

    suspend fun grid(spec: GridSpec): FieldGrid = withContext(Dispatchers.IO) {
        val (lats, lons) = specCoordinates(spec)
        val url = forecastUrl(lats, lons)
        parseGrid(spec, download(url), System.currentTimeMillis())
    }

    private fun specCoordinates(spec: GridSpec): Pair<StringBuilder, StringBuilder> {
        val lats = StringBuilder()
        val lons = StringBuilder()
        for (row in 0 until spec.rows) {
            for (col in 0 until spec.cols) {
                if (lats.isNotEmpty()) {
                    lats.append(',')
                    lons.append(',')
                }
                lats.append(Mercator.lat(spec.py(row)).coerceIn(-85.0, 85.0).threeDecimals())
                lons.append(Mercator.lon(spec.px(col)).threeDecimals())
            }
        }
        return lats to lons
    }

    private fun forecastUrl(lats: StringBuilder, lons: StringBuilder): String =
        "https://api.open-meteo.com/v1/forecast?latitude=$lats&longitude=$lons" +
            "&hourly=$HOURLY_FIELDS&forecast_hours=48&timezone=GMT&timeformat=unixtime"

    fun parseGrid(spec: GridSpec, json: String, now: Long): FieldGrid {
        val locations = locationsArray(json)
        val points = spec.size
        val timeArr = locations.optJSONObject(0)?.optJSONObject("hourly")?.optJSONArray("time")
            ?: throw IOException("Unexpected forecast response")
        val hours = timeArr.length()
        val times = LongArray(hours) { timeArr.optLong(it) }
        fun blank() = FloatArray(hours * points) { Float.NaN }
        val temp = blank()
        val wind = blank()
        val dir = blank()
        val cloud = blank()
        val pressure = blank()
        val precip = blank()
        val series = listOf(
            "temperature_2m" to temp,
            "wind_speed_10m" to wind,
            "wind_direction_10m" to dir,
            "cloud_cover" to cloud,
            "pressure_msl" to pressure,
            "precipitation" to precip,
        )
        for (k in 0 until minOf(locations.length(), points)) {
            val place = locations.optJSONObject(k) ?: continue
            val idx = if (place.has("location_id")) place.optInt("location_id", k) else k
            if (idx !in 0 until points) continue
            val hourly = place.optJSONObject("hourly") ?: continue
            for ((name, out) in series) {
                val values = hourly.optJSONArray(name) ?: continue
                for (t in 0 until minOf(hours, values.length())) {
                    if (!values.isNull(t)) out[t * points + idx] = values.optDouble(t, Double.NaN).toFloat()
                }
            }
        }
        return FieldGrid(spec, times, temp, wind, dir, cloud, pressure, precip, now)
    }

    private fun locationsArray(json: String): JSONArray {
        val trimmed = json.trimStart()
        return if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONArray().put(JSONObject(trimmed))
    }

    suspend fun storms(): List<Storm> {
        val json = withContext(Dispatchers.IO) { download("https://www.nhc.noaa.gov/CurrentStorms.json") }
        return parseStorms(JSONObject(json))
    }

    fun parseStorms(root: JSONObject): List<Storm> {
        val active = root.optJSONArray("activeStorms") ?: return emptyList()
        return activeStorms(active)
    }

    private fun activeStorms(active: JSONArray): List<Storm> =
        (0 until active.length()).mapNotNull { i ->
            val o = active.optJSONObject(i) ?: return@mapNotNull null
            val lat = o.numberOrNull("latitudeNumeric") ?: o.numberOrNull("latitude_numeric") ?: signedCoord(o.optString("latitude"))
            val lon = o.numberOrNull("longitudeNumeric") ?: o.numberOrNull("longitude_numeric") ?: signedCoord(o.optString("longitude"))
            if (lat == null || lon == null) return@mapNotNull null
            stormFrom(o, lat, lon)
        }

    private fun stormFrom(o: JSONObject, lat: Double, lon: Double): Storm =
        Storm(
            id = o.optString("id"),
            name = o.optString("name").ifBlank { L.s(R.string.map_storm_unnamed) },
            classification = o.optString("classification"),
            intensityKt = o.numberOrNull("intensity") ?: Double.NaN,
            pressureMb = o.numberOrNull("pressure") ?: Double.NaN,
            lat = lat,
            lon = lon,
            movementDir = o.numberOrNull("movementDir") ?: Double.NaN,
            movementMph = o.numberOrNull("movementSpeed") ?: Double.NaN,
            lastUpdate = o.optString("lastUpdate").takeIf { it.isNotBlank() && it != "null" },
            advisoryUrl = o.optJSONObject("publicAdvisory")?.optString("url")
                ?.takeIf { it.startsWith("https://www.nhc.noaa.gov/") },
        )

    /** The NHC encodes most numbers as strings ("105"); accept either form. */
    private fun JSONObject.numberOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = when (val v = opt(key)) {
            is Number -> v.toDouble()
            is String -> v.trim().toDoubleOrNull()
            else -> null
        } ?: return null
        return value.takeIf { !it.isNaN() }
    }

    /** Parses "17.1N" / "58.4W" style coordinates into signed degrees. */
    private fun signedCoord(s: String?): Double? {
        if (s.isNullOrBlank()) return null
        val text = s.trim().uppercase(Locale.US)
        val magnitude = text.dropLast(1).toDoubleOrNull() ?: return text.toDoubleOrNull()
        return if (text.last() == 'S' || text.last() == 'W') -magnitude else magnitude
    }
}
