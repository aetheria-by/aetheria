package dev.aetheria.data

import kotlinx.coroutines.Dispatchers
import kotlin.math.abs
import kotlin.math.atan2
import kotlinx.coroutines.withContext
import kotlin.math.asin
import org.json.JSONArray
import kotlin.math.cos
import java.io.IOException
import kotlin.math.exp
import java.net.HttpURLConnection
import kotlin.math.sin
import java.net.URL
import kotlin.math.sqrt
import java.util.Locale

/**
 * A live surface observation (METAR) from an airport weather station near the
 * location. [tempBias] / [dewBias] hold what was added to the model at the
 * observation time (°C); NaN while not applied.
 */
data class Observation(
    /** ICAO code, e.g. "EGLL". */
    val stationId: String,
    /** Station name, cleaned up for display. */
    val name: String,
    /** Station position. */
    val lat: Double,
    val lon: Double,
    /** How far the station is from the forecast location, km. */
    val distanceKm: Double,
    /** Station elevation in metres (NaN if unknown). */
    val elevation: Double,
    /** When the observation was taken, epoch seconds. */
    val time: Long,
    /** Air temperature, °C. */
    val temp: Double,
    /** Dew point, °C. */
    val dewPoint: Double,
    /** Wind speed, km/h. */
    val windSpeed: Double,
    /** Direction the wind comes from, degrees (NaN when variable). */
    val windDir: Double,
    /** The raw METAR string, for the detail screen. */
    val raw: String,
    /** What was added to the model temperature at the observation time (°C). */
    val tempBias: Double = Double.NaN,
    /** What was added to the model dew point (°C). */
    val dewBias: Double = Double.NaN,
) {
    /** True once the observation has actually nudged a forecast. */
    val applied: Boolean get() = !tempBias.isNaN() // tempBias is set only when the correction ran
}

// Local correction: nudges the model toward the nearest METAR station.
//
// Privacy: only a bounding box around the location (~±35 km, rounded to
// 0.1°) is sent to NOAA's aviationweather.gov; the API returns every station
// in that box and the nearest is chosen on the device.
object Observations {
    /** Stations farther than this are ignored. */
    const val RADIUS_KM = 35.0
    /** Older than this (relative to the fetch), an observation is ignored. */
    const val MAX_AGE_S = 90 * 60L
    /** The bias fades linearly to zero over this many seconds after the observation. */
    const val DECAY_S = 6 * 3600L
    /** Bigger differences are more likely a bad report or a very different site than a model error. */
    private const val MAX_BIAS = 6.0

    private const val METAR_HOST = "https://aviationweather.gov/api/data/metar"
    private val USER_AGENT = "Aetheria/${dev.aetheria.BuildConfig.VERSION_NAME} (+${Updater.REPO_URL})"

    private fun Double.oneDecimal() = String.format(Locale.US, "%.1f", this)

    /** Bounding box (~±35 km, rounded to 0.1°) around [lat]/[lon], as the API expects it. */
    private fun boundingBox(lat: Double, lon: Double): String {
        val spanLat = RADIUS_KM / 111.0 + 0.05
        val spanLon = spanLat / cos(Math.toRadians(lat)).coerceAtLeast(0.15)
        return "${(lat - spanLat).oneDecimal()},${(lon - spanLon).oneDecimal()}," +
            "${(lat + spanLat).oneDecimal()},${(lon + spanLon).oneDecimal()}"
    }

    /** A connection to aviationweather.gov for one bounding-box query. */
    private fun openMetar(bbox: String): HttpURLConnection =
        (URL("$METAR_HOST?bbox=$bbox&format=json").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }

    /** Raw METAR JSON for the area around [lat]/[lon]; null on any failure. Cache this string. */
    suspend fun fetchJson(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        runCatching { downloadMetar(lat, lon) }.fold(
            onSuccess = { it },
            onFailure = { e -> if (e is kotlinx.coroutines.CancellationException) throw e else null },
        )
    }

    /** Downloads the raw METAR JSON for the area; throws on HTTP errors. */
    private fun downloadMetar(lat: Double, lon: Double): String =
        withMetar(lat, lon) { conn ->
            when (val code = conn.responseCode) {
                204 -> "[]"
                in 200..299 -> conn.inputStream.use { it.readTextBounded(2097152) }
                else -> throw IOException("HTTP $code")
            }
        }

    /** Opens the METAR connection, runs [block], and always disconnects. */
    private fun withMetar(lat: Double, lon: Double, block: (HttpURLConnection) -> String): String {
        val conn = openMetar(boundingBox(lat, lon))
        val result = runCatching { block(conn) }
        conn.disconnect()
        return result.getOrThrow()
    }

    /** Fetches the area JSON and picks the nearest usable station in one go. */
    suspend fun fetch(lat: Double, lon: Double): Observation? = nearest(fetchJson(lat, lon), lat, lon)

    /** The nearest station with a temperature, within [RADIUS_KM] of the location. */
    fun nearest(json: String?, lat: Double, lon: Double): Observation? {
        val stations = parseStations(json, lat, lon)
        return stations.filter { it.distanceKm <= RADIUS_KM }.minByOrNull { it.distanceKm }
    }

    /** All stations with a usable temperature parsed from [fetchJson]'s output. */
    private fun parseStations(json: String?, lat: Double, lon: Double): List<Observation> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val stations = JSONArray(json)
            (0 until stations.length())
                .mapNotNull { i -> stations.optJSONObject(i)?.let { parseStation(it, lat, lon) } }
        }.getOrDefault(emptyList())
    }

    /** One station entry → [Observation], or null when it has no usable temperature/time. */
    private fun parseStation(o: org.json.JSONObject, lat: Double, lon: Double): Observation? {
        val stationLat = o.optDouble("lat", Double.NaN)
        val stationLon = o.optDouble("lon", Double.NaN)
        if (stationLat.isNaN() || stationLon.isNaN() || o.isNull("temp")) return null
        val raw = o.optString("rawOb", "")
        val (temp, dew) = preciseTemps(raw)
            ?: (o.optDouble("temp", Double.NaN) to if (o.isNull("dewp")) Double.NaN else o.optDouble("dewp", Double.NaN))
        if (temp.isNaN()) return null
        val time = o.optLong("obsTime", 0L)
        if (time <= 0L) return null
        val windDir = (o.opt("wdir") as? Number)?.toDouble() ?: Double.NaN // "VRB" → NaN
        return Observation(
            stationId = o.optString("icaoId", "").ifBlank { "?" },
            name = prettyName(o.optString("name", "")),
            lat = stationLat,
            lon = stationLon,
            distanceKm = distanceKm(lat, lon, stationLat, stationLon),
            elevation = if (o.isNull("elev")) Double.NaN else o.optDouble("elev", Double.NaN),
            time = time,
            temp = temp,
            dewPoint = dew,
            windSpeed = if (o.isNull("wspd")) Double.NaN else o.optDouble("wspd", Double.NaN) * 1.852,
            windDir = windDir,
            raw = raw,
        )
    }

    // US stations append a precise "T01110083" group (tenths of °C: sign, temp, sign, dew point).
    // Prefer it over the rounded `temp`/`dewp` fields when present.
    private fun preciseTemps(raw: String): Pair<Double, Double>? {
        val match = Regex("""\bT([01])(\d{3})([01])(\d{3})\b""").find(raw) ?: return null
        val groups = match.groupValues
        val sign = { flag: String -> if (flag == "1") -1.0 else 1.0 }
        return sign(groups[1]) * groups[2].toInt() / 10.0 to sign(groups[3]) * groups[4].toInt() / 10.0
    }

    /** "Amsterdam/Schiphol Arpt, NH, NL" becomes "Amsterdam/Schiphol Airport". */
    private fun prettyName(s: String): String =
        s.substringBefore(',')
            .replace(" Arpt", " Airport").replace(" Intl", " International")
            .replace(" Rgnl", " Regional").replace(" Muni", " Municipal")
            .trim()

    /** Mean Earth radius, km. */
    private const val EARTH_RADIUS_KM = 6371.0

    /** Great-circle distance, km (haversine, atan2 form). */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = haversine(dLat) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * haversine(dLon)
        return 2 * EARTH_RADIUS_KM * atan2(sqrt(a), sqrt(1 - a))
    }

    /** sin²(x / 2), the haversine of [x]. */
    private fun haversine(x: Double): Double = sin(x / 2).let { it * it }

    // ---- local correction

    /** Saturation vapour pressure, hPa, from the Magnus formula. */
    private fun es(t: Double) = 6.1094 * exp(17.625 * t / (t + 243.04))

    /** Relative humidity (%) from temperature and dew point. */
    fun relativeHumidity(t: Double, td: Double): Double = (100 * es(td) / es(t)).coerceIn(1.0, 100.0)

    /** Australian apparent temperature (Steadman) — the formula Open-Meteo uses. [windKmh] at 10 m. */
    fun apparent(t: Double, rh: Double, windKmh: Double): Double {
        val vapour = rh / 100 * es(t)
        val windMs = (if (windKmh.isNaN()) 0.0 else windKmh) / 3.6
        return t + 0.33 * vapour - 0.70 * windMs - 4.0
    }

    // How much of the bias still applies at [time]: full up to the observation, then fading to zero.
    private fun weight(time: Long, obsTime: Long): Double = when {
        time < obsTime - 3600 -> 0.0
        time <= obsTime -> 1.0
        else -> (1.0 - (time - obsTime).toDouble() / DECAY_S).coerceAtLeast(0.0)
    }

    /** The two biases plus the helper that applies them to one (temp, dew, humidity, feels-like) tuple. */
    private class Bias(val temp: Double, val dew: Double) {
        /** Returns (temp, dew point, humidity, feels-like) after applying [w] of the bias. */
        fun apply(t: Double, td: Double, rh: Double, feels: Double, wind: Double, w: Double): Array<Double> =
            if (w <= 0.0 || t.isNaN()) arrayOf(t, td, rh, feels)
            else corrected(t, td, rh, feels, wind, w)

        /** The corrected (temp, dew, humidity, feels-like) tuple for weight [w]. */
        private fun corrected(t: Double, td: Double, rh: Double, feels: Double, wind: Double, w: Double): Array<Double> {
            val newTemp = t + temp * w
            val newDew = if (td.isNaN()) td else minOf(td + dew * w, newTemp)
            val newRh = if (td.isNaN()) rh else relativeHumidity(newTemp, newDew)
            val newFeels = adjustedFeels(t, feels, rh, newTemp, newRh, wind)
            return arrayOf(newTemp, newDew, newRh, newFeels)
        }

        /** Feels-like after the correction: shift by the apparent-temperature change. */
        private fun adjustedFeels(t: Double, feels: Double, rh: Double, newTemp: Double, newRh: Double, wind: Double): Double =
            if (feels.isNaN() || rh.isNaN() || newRh.isNaN()) feels + (newTemp - t)
            else feels + (apparent(newTemp, newRh, wind) - apparent(t, rh, wind))
    }

    /** True when [obs] is recent enough relative to the fetch to correct [f]. */
    private fun recentEnough(f: Forecast, obs: Observation): Boolean {
        val age = f.fetchedAt / 1000 - obs.time
        return age <= MAX_AGE_S && age >= -15 * 60
    }

    // Applies [obs] to [f] when it is recent enough; returns [f] unchanged
    // otherwise (or when the observation is null). Temperatures are first
    // lapse-rate adjusted from the station's height to the forecast grid height.
    fun correct(f: Forecast, obs: Observation?): Forecast {
        if (obs == null || f.hourlyAll.isEmpty()) return f
        if (!recentEnough(f, obs)) return f
        val hours = f.hourlyAll
        // Model value at the observation time, linearly interpolated between hours.
        fun modelAt(sel: (Hour) -> Double): Double {
            val i = hours.indexOfLast { it.time <= obs.time }
            if (i < 0) return Double.NaN
            val first = hours[i]
            val second = hours.getOrNull(i + 1) ?: return sel(first)
            val fraction = (obs.time - first.time).toDouble() / (second.time - first.time)
            val a = sel(first)
            val b = sel(second)
            return if (a.isNaN()) b else if (b.isNaN()) a else a + (b - a) * fraction
        }
        val lapse = if (!obs.elevation.isNaN() && !f.elevation.isNaN()) {
            0.0065 * (obs.elevation - f.elevation)
        } else {
            0.0
        }
        val tempBias = (obs.temp + lapse - modelAt { it.temp }).takeIf { !it.isNaN() } ?: return f
        if (abs(tempBias) > MAX_BIAS) return f
        val dewBias = (obs.dewPoint + lapse - modelAt { it.dewPoint })
            .takeIf { !it.isNaN() && abs(it) <= MAX_BIAS } ?: 0.0
        val bias = Bias(tempBias, dewBias)
        val newHours = hours.map { h -> correctHour(h, obs, bias) }
        val current = f.current
        val cw = weight(current.time, obs.time)
        val fixedCurrent = bias.apply(current.temp, current.dewPoint, current.humidity, current.feelsLike, current.windSpeed, cw)
        val newCurrent = current.copy(
            temp = fixedCurrent[0], dewPoint = fixedCurrent[1],
            humidity = fixedCurrent[2], feelsLike = fixedCurrent[3],
        )
        // Keep today's high/low consistent with the corrected hours.
        val daily = correctToday(f, newHours, fixedCurrent[0])
        val corrected = f.copy(
            current = newCurrent,
            hourlyAll = newHours,
            daily = daily,
            observation = obs.copy(tempBias = tempBias, dewBias = dewBias),
        )
        return corrected
    }

    /** One hour corrected by [bias], or unchanged when the weight is zero. */
    private fun correctHour(h: Hour, obs: Observation, bias: Bias): Hour {
        val w = weight(h.time, obs.time)
        if (w <= 0.0) return h
        val fixed = bias.apply(h.temp, h.dewPoint, h.humidity, h.feelsLike, h.windSpeed, w)
        val wetBulbShift = if (h.wetBulb.isNaN()) 0.0 else {
            val shift = Indices.wetBulb(fixed[0], fixed[2]) - Indices.wetBulb(h.temp, h.humidity)
            if (shift.isNaN()) 0.0 else shift
        }
        val corrected = h.copy(
            temp = fixed[0], dewPoint = fixed[1], humidity = fixed[2],
            feelsLike = fixed[3], wetBulb = h.wetBulb + wetBulbShift,
        )
        return corrected
    }

    /** Recomputes today's high/low from the corrected hours (today = the first daily entry). */
    private fun correctToday(f: Forecast, newHours: List<Hour>, currentTemp: Double): List<Day> =
        f.daily.firstOrNull()?.date?.let { todayDate ->
            f.daily.mapIndexed { index, day ->
                if (index != 0) day else correctDay(f, newHours, todayDate, currentTemp, day)
            }
        } ?: f.daily

    /** One day's high/low from today's corrected hours; unchanged with too little data. */
    private fun correctDay(f: Forecast, newHours: List<Hour>, todayDate: java.time.LocalDate, currentTemp: Double, day: Day): Day {
        val todaysTemps = todayValues(f, newHours, todayDate) { it.temp } + currentTemp
        val todaysFeels = todayValues(f, newHours, todayDate) { it.feelsLike }
        if (todaysTemps.size < 12) return day
        return day.copy(
            max = todaysTemps.max(), min = todaysTemps.min(),
            feelsMax = todaysFeels.maxOrNull() ?: day.feelsMax,
            feelsMin = todaysFeels.minOrNull() ?: day.feelsMin,
        )
    }

    /** Values of [sel] from today's corrected hours, skipping NaNs. */
    private fun todayValues(f: Forecast, hours: List<Hour>, date: java.time.LocalDate, sel: (Hour) -> Double): List<Double> =
        hours.filter { java.time.Instant.ofEpochSecond(it.time).atZone(f.zone).toLocalDate() == date }
            .map(sel).filter { !it.isNaN() }
}
