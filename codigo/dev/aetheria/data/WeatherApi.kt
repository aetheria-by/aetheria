package dev.aetheria.data

import android.content.Context
import java.io.IOException
import dev.aetheria.L
import android.location.Geocoder
import java.net.HttpURLConnection
import dev.aetheria.R
import kotlinx.coroutines.Dispatchers
import java.net.URL
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import org.json.JSONArray
import java.time.ZoneId
import org.json.JSONObject
import java.util.Locale

/** Free, open data only, no API keys:
 *  - Open-Meteo forecast / air quality / geocoding (CC BY 4.0 data)
 *  - NOAA aviationweather.gov METAR for the local correction (see [Observations])
 *  - OpenStreetMap Nominatim for reverse geocoding (ODbL data)
 *
 * Endpoints and field names follow the public Open-Meteo documentation;
 * the parsing below is written against that documentation.
 */
object WeatherApi {
    private val USER_AGENT = "Aetheria/${dev.aetheria.BuildConfig.VERSION_NAME} (+${Updater.REPO_URL})"

    private const val FORECAST_HOST = "https://api.open-meteo.com/v1/forecast"
    private const val AIR_HOST = "https://air-quality-api.open-meteo.com/v1/air-quality"
    private const val GEO_HOST = "https://geocoding-api.open-meteo.com/v1/search"
    private const val NOMINATIM_HOST = "https://nominatim.openstreetmap.org/reverse"

    /** One GET, with timeouts and a plain error on a non-2xx status. */
    private fun fetchText(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        return runCatching { readResponse(conn) }.also { conn.disconnect() }.getOrThrow()
    }

    /** Configures the connection, checks the status and reads the body. */
    private fun readResponse(conn: HttpURLConnection): String {
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("User-Agent", USER_AGENT)
        val code = conn.responseCode
        if (code !in 200..299) throw httpError(conn, code)
        return conn.inputStream.use { it.readTextBounded(8388608) }
    }

    /** An IOException describing a non-2xx response, with a snippet of the error body. */
    private fun httpError(conn: HttpURLConnection, code: Int): IOException {
        val err = runCatching { conn.errorStream?.use { it.readTextBounded(65536) } }.getOrNull().orEmpty()
        return IOException(L.s(R.string.d_api_http_error, code, err.take(200)))
    }

    private fun Double.coord() = String.format(Locale.US, "%.4f", this)

    /** Hourly variables requested from the forecast endpoint. */
    private val HOURLY_VARS = listOf(
        "temperature_2m", "apparent_temperature", "relative_humidity_2m", "dew_point_2m",
        "precipitation_probability", "precipitation", "weather_code", "is_day", "wind_speed_10m",
        "wind_direction_10m", "wind_gusts_10m", "uv_index", "pressure_msl", "visibility", "cloud_cover",
        "rain", "showers", "snowfall", "snow_depth", "wet_bulb_temperature_2m",
    )

    /** Current-conditions variables requested from the forecast endpoint. */
    private val CURRENT_VARS = listOf(
        "temperature_2m", "apparent_temperature", "relative_humidity_2m", "dew_point_2m", "precipitation",
        "weather_code", "is_day", "cloud_cover", "pressure_msl", "wind_speed_10m", "wind_direction_10m",
        "wind_gusts_10m", "visibility", "uv_index", "rain", "showers", "snowfall",
    )

    /** Daily variables requested from the forecast endpoint. */
    private val DAILY_VARS = listOf(
        "weather_code", "temperature_2m_max", "temperature_2m_min", "apparent_temperature_max",
        "apparent_temperature_min", "sunrise", "sunset", "daylight_duration", "sunshine_duration",
        "uv_index_max", "precipitation_sum", "precipitation_hours", "precipitation_probability_max",
        "wind_speed_10m_max", "wind_gusts_10m_max", "wind_direction_10m_dominant",
        "snowfall_sum",
    )

    private const val POLLEN_VARS = "alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen"

    /**
     * Forecast JSON. With a specific [model] the request also asks for "best_match",
     * so variables or days the model doesn't provide (many national models lack
     * UV, visibility or rain chance, and end after 2–7 days) can be filled in by [parse].
     * Unknown/legacy ids are normalised via [ForecastModels.resolve].
     */
    suspend fun forecastJson(lat: Double, lon: Double, model: String = ForecastModels.AUTO): String =
        withContext(Dispatchers.IO) {
            val chosen = ForecastModels.resolve(model)
            val models = if (chosen == ForecastModels.AUTO) "" else "&models=$chosen,${ForecastModels.AUTO}"
            val query = "latitude=${lat.coord()}&longitude=${lon.coord()}" +
                "&current=${CURRENT_VARS.joinToString(",")}" +
                "&hourly=${HOURLY_VARS.joinToString(",")}" +
                "&daily=${DAILY_VARS.joinToString(",")}" +
                "&minutely_15=precipitation&forecast_minutely_15=12" +
                "&timezone=auto&timeformat=unixtime&forecast_days=16&past_days=1$models"
            fetchText("$FORECAST_HOST?$query")
        }

// Raw METAR JSON for the area (see [Observations]); pass `Observations.nearest(json, lat, lon)` to [parse].
    suspend fun metarJson(lat: Double, lon: Double): String? = Observations.fetchJson(lat, lon)

    suspend fun airJson(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        runCatching { fetchText("$AIR_HOST?${airQuery(lat, lon)}") }.getOrNull()
    }

    /** The air-quality request parameters for a place. */
    private fun airQuery(lat: Double, lon: Double): String =
        "latitude=${lat.coord()}&longitude=${lon.coord()}" +
            "&current=european_aqi,us_aqi,pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,$POLLEN_VARS" +
            "&hourly=us_aqi,european_aqi,pm2_5,pm10,ozone,nitrogen_dioxide,sulphur_dioxide,carbon_monoxide,$POLLEN_VARS" +
            "&forecast_days=5&timezone=auto&timeformat=unixtime"

    suspend fun search(query: String): List<Place> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val lang = Locale.getDefault().language.ifBlank { "en" }
        val json = JSONObject(fetchText("$GEO_HOST?name=$encoded&count=12&language=$lang&format=json"))
        val results = json.optJSONArray("results") ?: return@withContext emptyList()
        (0 until results.length()).mapNotNull { i -> results.optJSONObject(i)?.let(::placeFrom) }
    }

    /** One geocoding result as a place, or null when it has no usable name or coordinates: one bad result must not fail the whole search. */
    private fun placeFrom(r: JSONObject): Place? {
        val lat = r.optDouble("latitude", Double.NaN)
        val lon = r.optDouble("longitude", Double.NaN)
        if (!lat.isFinite() || !lon.isFinite()) return null
        // Same range Prefs.toPlace() enforces on load: a result outside
        // it would be saved by selectPlace and then dropped on the next
        // launch, clearing the selection and sending the user back to
        // the first-launch welcome with no place.
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        val name = r.optString("name").takeIf { it.isNotBlank() } ?: return null
        val region = listOfNotNull(r.optText("admin1"), r.optText("country"))
            .distinct().joinToString(", ")
        return Place(name, region, lat, lon)
    }

    // Reverse geocode: OSM Nominatim first, platform Geocoder as fallback.
    suspend fun reverse(context: Context, lat: Double, lon: Double): Place = withContext(Dispatchers.IO) {
        nominatim(lat, lon)?.let { return@withContext it }
        platformGeocode(context, lat, lon)?.let { return@withContext it }
        currentLocationPlace(lat, lon)
    }

    /** A place named "current location" with the coordinates as its region. */
    private fun currentLocationPlace(lat: Double, lon: Double): Place =
        Place(L.s(R.string.d_loc_current_location), String.format(Locale.US, "%.3f, %.3f", lat, lon), lat, lon)

    private fun nominatim(lat: Double, lon: Double): Place? = runCatching {
        val lang = Locale.getDefault().toLanguageTag()
        val url = "$NOMINATIM_HOST?lat=${lat.coord()}&lon=${lon.coord()}" +
            "&format=jsonv2&zoom=12&addressdetails=1&accept-language=$lang"
        val json = JSONObject(fetchText(url))
        val address = json.optJSONObject("address") ?: return@runCatching null
        val name = listOf("city", "town", "village", "municipality", "suburb", "hamlet", "county", "state")
            .firstNotNullOfOrNull { address.optText(it) } ?: return@runCatching null
        val region = listOfNotNull(address.optText("state"), address.optText("country"))
            .filter { it != name }.joinToString(", ")
        Place(name, region, lat, lon)
    }.getOrNull()

    private fun platformGeocode(context: Context, lat: Double, lon: Double): Place? = runCatching {
        if (!Geocoder.isPresent()) return@runCatching null
        @Suppress("DEPRECATION")
        val found = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)?.firstOrNull()
            ?: return@runCatching null
        val name = found.locality ?: found.subAdminArea ?: found.adminArea ?: return@runCatching null
        val region = listOfNotNull(found.adminArea, found.countryName)
            .filter { it != name }.joinToString(", ")
        Place(name, region, lat, lon)
    }.getOrNull()

    // ---- parsing helpers

    private fun JSONObject.optText(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    /** A missing or null number reads as NaN, so gaps stay visible to callers. */
    private fun JSONObject.asDouble(key: String): Double =
        if (!has(key) || isNull(key)) Double.NaN else optDouble(key, Double.NaN)

    private fun JSONArray?.atDouble(i: Int): Double =
        if (this == null || i >= length() || isNull(i)) Double.NaN else optDouble(i, Double.NaN)

    private fun JSONArray?.atLong(i: Int): Long =
        if (this == null || i >= length() || isNull(i)) 0L else optLong(i)

    /**
     * One variable, possibly answered by two models: the chosen model first,
     * best_match wherever it has a gap. With a single-model response the
     * fallback array is null and nothing is ever filled.
     */
    private class Series(val main: JSONArray?, val backup: JSONArray?) {
        fun num(i: Int): Double {
            val first = main.atDouble(i)
            if (!first.isNaN() || !hasBackup) return first
            return backup!!.atDouble(i)
        }

        /** A timestamp, with the same two-model fallback. */
        fun long(i: Int): Long {
            val first = main.atLong(i)
            if (first != 0L || !hasBackup) return first
            return backup!!.atLong(i)
        }

        /** Whether a backup model is available to fill gaps. */
        val hasBackup: Boolean get() = backup != null
    }

    /** One JSON block (hourly/daily/minutely) whose arrays may carry a model suffix. */
    private class Section(val obj: JSONObject?, val model: String?) {
        private val cache = mutableMapOf<String, Series>()

        fun series(key: String): Series = cache.getOrPut(key) { buildSeries(key) }

        /** The two-model series for one variable. */
        private fun buildSeries(key: String): Series =
            if (obj == null) Series(null, null)
            else if (model == null) Series(obj.optJSONArray(key), null)
            else Series(
                obj.optJSONArray("${key}_$model"),
                obj.optJSONArray("${key}_${ForecastModels.AUTO}"),
            )
    }

    // The explicitly chosen model in a two-model response, or null for a plain best_match response.
    private fun chosenModel(hourly: JSONObject): String? {
        val keys = hourly.keys().asSequence().toList()
        val autoSuffix = "_${ForecastModels.AUTO}"
        if (keys.none { it.endsWith(autoSuffix) }) return null
        val chosen = keys.firstOrNull { it.startsWith("temperature_2m_") && !it.endsWith(autoSuffix) }
        return chosen?.removePrefix("temperature_2m_") ?: ForecastModels.AUTO
    }

    fun parse(forecastJson: String, airJson: String?, fetchedAt: Long): Forecast =
        parse(forecastJson, airJson, fetchedAt, null)

    /**
     * Parses a forecast. [obs] is the nearest station observation; it is
     * applied as a local correction when recent enough.
     *
     * [requestedLat]/[requestedLon] are the coordinates the forecast was
     * asked for, and they are what the forecast carries: every sky
     * computation (chart centre, sun/moon, satellites) is for the
     * place, not for the model grid point the response echoes back
     * (which can sit tens of km away). The grid point is only a
     * sanity check — a response whose grid is more than 0.5 degrees
     * from the request is for somewhere else and is rejected, so the
     * caller keeps the stale copy instead of silently moving the
     * place. Without requested coordinates (legacy callers) the
     * grid point is used, inside its valid range.
     */
    fun parse(
        forecastJson: String,
        airJson: String?,
        fetchedAt: Long,
        obs: Observation? = null,
        requestedLat: Double = Double.NaN,
        requestedLon: Double = Double.NaN,
    ): Forecast {
        val root = JSONObject(forecastJson)
        val zone = zoneOf(root)

        val hourlyObj = root.getJSONObject("hourly")
        val model = chosenModel(hourlyObj)
        val hourly = readHourly(hourlyObj, model)
        val current = readCurrent(root.getJSONObject("current"), hourly)
        // DT (2026-12-10): "hoje" é o relógio do aparelho, não
        // current.time — essa é a hora corrente do modelo (até ~1 h
        // velha; com cache desatualizado, dias). Com ela, uma previsão
        // buscada às 23:55 e lida às 00:05 (dentro dos 20 min do cache)
        // punha "hoje" = ontem: o cartão do sol e o `Forecast.today`
        // mostravam o dia anterior. Mesmo conserto da EventsScreen.
        val nowSec = System.currentTimeMillis() / 1000
        val (daily, yesterday) = readDaily(root.getJSONObject("daily"), model, zone, nowSec)
        val minutely = readMinutely(root.optJSONObject("minutely_15"), model)
        val air = airJson?.let(::parseAir)

        val gridLat = root.asDouble("latitude").takeIf { it in -90.0..90.0 }
        val gridLon = root.asDouble("longitude").takeIf { it in -180.0..180.0 }
        val wantLat = requestedLat.takeIf { it in -90.0..90.0 }
        val wantLon = requestedLon.takeIf { it in -180.0..180.0 }
        if (gridLat != null && wantLat != null && kotlin.math.abs(gridLat - wantLat) > 0.5) {
            throw IllegalArgumentException("Forecast grid latitude too far from the request")
        }
        if (gridLon != null && wantLon != null) {
            val lonDiff = kotlin.math.abs(((gridLon - wantLon + 540.0) % 360.0) - 180.0)
            if (lonDiff > 0.5) {
                throw IllegalArgumentException("Forecast grid longitude too far from the request")
            }
        }
        val latitude = wantLat ?: gridLat
            ?: throw IllegalArgumentException("Forecast response has no usable latitude")
        val longitude = wantLon ?: gridLon
            ?: throw IllegalArgumentException("Forecast response has no usable longitude")
        val forecast = Forecast(
            zone = zone,
            latitude = latitude,
            model = model ?: ForecastModels.AUTO,
            longitude = longitude,
            elevation = root.asDouble("elevation"),
            yesterday = yesterday,
            fetchedAt = fetchedAt,
            air = air,
            current = current,
            hourlyAll = hourly,
            minutely = minutely,
            daily = daily,
        )
        // A degenerate-but-valid response (empty grids, no current time or
        // temperature) must never overwrite the good cache or be served from
        // disk as if it were a forecast: the caller treats the throw as a
        // failed refresh and keeps the stale copy instead.
        // DW (2026-12-10): a finite-but-absurd current temperature (e.g.
        // 999 °C from a corrupt model value) is degenerate too — outside
        // anything ever recorded on Earth (-89.2 °C / 56.7 °C, with
        // margin). Without the range the old isFinite() check let it
        // through to be displayed and cached as if it were weather.
        require(hourly.isNotEmpty() && daily.isNotEmpty() && current.time > 0 && current.temp in -90.0..70.0) {
            "Forecast response has no usable data"
        }
        return Observations.correct(forecast, obs)
    }

    /**
     * The response's time zone. A missing/invalid one rejects the
     * parse instead of silently assuming UTC: daily grouping,
     * sunrise/sunset days and "today" would all shift by the real
     * offset with no sign anything was wrong. Callers treat the
     * throw as a failed refresh and keep the stale copy.
     */
    private fun zoneOf(root: JSONObject): ZoneId {
        val name = root.optString("timezone").takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Forecast response has no timezone")
        return runCatching { ZoneId.of(name) }.getOrElse {
            throw IllegalArgumentException("Forecast response has an invalid timezone: $name")
        }
    }

    private fun readHourly(hourlyObj: JSONObject, model: String?): List<Hour> {
        val section = Section(hourlyObj, model)
        val times = hourlyObj.getJSONArray("time")
        val temp = section.series("temperature_2m")
        val feels = section.series("apparent_temperature")
        val humidity = section.series("relative_humidity_2m")
        val dew = section.series("dew_point_2m")
        val prob = section.series("precipitation_probability")
        val precip = section.series("precipitation")
        val code = section.series("weather_code")
        val day = section.series("is_day")
        val wind = section.series("wind_speed_10m")
        val dir = section.series("wind_direction_10m")
        val gust = section.series("wind_gusts_10m")
        val uv = section.series("uv_index")
        val pressure = section.series("pressure_msl")
        val visibility = section.series("visibility")
        val cloud = section.series("cloud_cover")
        val rain = section.series("rain")
        val showers = section.series("showers")
        val snow = section.series("snowfall")
        val depth = section.series("snow_depth")
        val wetBulb = section.series("wet_bulb_temperature_2m")
        val hours = (0 until times.length()).map { i ->
            val t = temp.num(i)
            val rh = humidity.num(i)
            Hour(
                time = times.atLong(i),
                temp = t,
                feelsLike = feels.num(i),
                humidity = rh,
                dewPoint = dew.num(i),
                precipProb = prob.num(i),
                precip = precip.num(i),
                code = code.num(i).let { if (it.isNaN()) 0 else it.toInt() },
                isDay = day.num(i) != 0.0,
                windSpeed = wind.num(i),
                windDir = dir.num(i),
                windGust = gust.num(i),
                uv = uv.num(i),
                pressure = pressure.num(i),
                visibility = visibility.num(i),
                cloudCover = cloud.num(i),
                rain = rain.num(i),
                showers = showers.num(i),
                snowfall = snow.num(i),
                snowDepth = depth.num(i),
                wetBulb = wetBulb.num(i).let { if (it.isNaN()) Indices.wetBulb(t, rh) else it },
            )
        }
        return hours
    }

    /**
     * "current" is unsuffixed and comes from the first (chosen) model; gaps
     * are filled from the hour the current time falls in.
     */
    private fun readCurrent(currentObj: JSONObject, hourly: List<Hour>): Current {
        val stamp = currentObj.optLong("time")
        val hourNow = hourly.lastOrNull { it.time <= stamp } ?: hourly.firstOrNull()
        fun value(key: String, fromHour: (Hour) -> Double): Double {
            val v = currentObj.asDouble(key)
            return if (v.isNaN() && hourNow != null) fromHour(hourNow) else v
        }
        val current = Current(
            time = stamp,
            temp = value("temperature_2m") { it.temp },
            feelsLike = value("apparent_temperature") { it.feelsLike },
            humidity = value("relative_humidity_2m") { it.humidity },
            dewPoint = value("dew_point_2m") { it.dewPoint },
            precipitation = value("precipitation") { it.precip },
            code = if (currentObj.has("weather_code") && !currentObj.isNull("weather_code")) {
                currentObj.optInt("weather_code", 0)
            } else {
                hourNow?.code ?: 0
            },
            isDay = if (currentObj.has("is_day") && !currentObj.isNull("is_day")) {
                currentObj.optInt("is_day", 1) == 1
            } else {
                hourNow?.isDay ?: true
            },
            cloudCover = value("cloud_cover") { it.cloudCover },
            pressure = value("pressure_msl") { it.pressure },
            windSpeed = value("wind_speed_10m") { it.windSpeed },
            windDir = value("wind_direction_10m") { it.windDir },
            windGust = value("wind_gusts_10m") { it.windGust },
            visibility = value("visibility") { it.visibility },
            uv = value("uv_index") { it.uv },
            rain = value("rain") { it.rain },
            showers = value("showers") { it.showers },
            snowfall = value("snowfall") { it.snowfall },
        )
        return current
    }

    private fun readDaily(
        dailyObj: JSONObject,
        model: String?,
        zone: ZoneId,
        nowSec: Long,
    ): Pair<List<Day>, Day?> {
        val section = Section(dailyObj, model)
        val times = dailyObj.getJSONArray("time")
        val today = java.time.Instant.ofEpochSecond(nowSec).atZone(zone).toLocalDate()
        val code = section.series("weather_code")
        val max = section.series("temperature_2m_max")
        val min = section.series("temperature_2m_min")
        val feelsMax = section.series("apparent_temperature_max")
        val feelsMin = section.series("apparent_temperature_min")
        val rise = section.series("sunrise")
        val set = section.series("sunset")
        val daylight = section.series("daylight_duration")
        val sunshine = section.series("sunshine_duration")
        val uvMax = section.series("uv_index_max")
        val precipSum = section.series("precipitation_sum")
        val precipHours = section.series("precipitation_hours")
        val precipProb = section.series("precipitation_probability_max")
        val windMax = section.series("wind_speed_10m_max")
        val gustMax = section.series("wind_gusts_10m_max")
        val windDir = section.series("wind_direction_10m_dominant")
        val snowSum = section.series("snowfall_sum")
        // Days are built from the daily section; the last forecast day is often
        // incomplete (no max/min), so trailing days like that are dropped below.
        val all = (0 until times.length()).map { i ->
            // Open-Meteo marks "the sun never rises/sets" with local
            // midnight: polar night gives sunrise == sunset == the day's
            // start, polar day gives sunrise == the day's start and
            // sunset == the next day's start (verified live against the
            // API: Longyearbyen 2026-12-21 and 2026-06-21). Without this
            // the day screen and the sun hero showed a fake "00:00" rise
            // and set. 0 is the app's "doesn't happen" (see Fmt.time and
            // Astro.sunDay); a real rise/set is never exactly at midnight.
            val dayStart = times.atLong(i)
            val date = java.time.Instant.ofEpochSecond(dayStart).atZone(zone).toLocalDate()
            // EA (2026-12-10): o último dia não tem próxima entrada; a
            // próxima meia-noite local vem do fuso, não de dayStart + 86400
            // — num dia de mudança de horário de verão o dia tem 23/25 h, e
            // o +86400 deixaria passar o marcador de dia polar e mostraria
            // um "00:00" falso de pôr do sol outra vez.
            val nextDayStart = if (i + 1 < times.length()) times.atLong(i + 1)
                else date.plusDays(1).atStartOfDay(zone).toEpochSecond()
            val sunrise = rise.long(i).takeUnless { it == dayStart } ?: 0L
            val sunset = set.long(i).takeUnless { it == dayStart || it == nextDayStart } ?: 0L
            Day(
                date = date,
                code = code.num(i).let { if (it.isNaN()) 0 else it.toInt() },
                max = max.num(i),
                min = min.num(i),
                feelsMax = feelsMax.num(i),
                feelsMin = feelsMin.num(i),
                sunrise = sunrise,
                sunset = sunset,
                daylight = daylight.num(i),
                sunshine = sunshine.num(i),
                uvMax = uvMax.num(i),
                precipSum = precipSum.num(i),
                precipHours = precipHours.num(i),
                precipProbMax = precipProb.num(i),
                windMax = windMax.num(i),
                gustMax = gustMax.num(i),
                windDir = windDir.num(i),
                snowfallSum = snowSum.num(i),
            )
        }
        val upcoming = all.filter { !it.date.isBefore(today) }
            .dropLastWhile { it.max.isNaN() && it.min.isNaN() }
        // A cache old enough that every daily date is in the past used
        // to parse to an empty daily list, fail the usable-data check
        // in parse(), and vanish — so offline there was no stale
        // fallback at all. Keep the (dated) days it has: stale data
        // with its real dates beats no data. Yesterday is then part
        // of that list, not a separate entry.
        val days = upcoming.ifEmpty {
            all.dropLastWhile { it.max.isNaN() && it.min.isNaN() }
        }
        val yesterday = if (upcoming.isEmpty()) null
            else all.lastOrNull { it.date == today.minusDays(1) }
        return days to yesterday
    }

    private fun readMinutely(minutelyObj: JSONObject?, model: String?): List<Minute> {
        val obj = minutelyObj ?: return emptyList()
        val times = obj.getJSONArray("time")
        val precip = Section(obj, model).series("precipitation")
        return (0 until times.length()).map { Minute(times.atLong(it), precip.num(it)) }
    }

    private fun parseAir(json: String): AirQuality? = runCatching {
        val root = JSONObject(json)
        val current = root.getJSONObject("current")
        val pollenKeys = listOf(
            "alder_pollen", "birch_pollen", "grass_pollen", "mugwort_pollen", "olive_pollen", "ragweed_pollen",
        )
        val pollenLabels = listOf(
            R.string.d_pollen_alder, R.string.d_pollen_birch, R.string.d_pollen_grass,
            R.string.d_pollen_mugwort, R.string.d_pollen_olive, R.string.d_pollen_ragweed,
        )
        val pollen = pollenLabels.zip(pollenKeys)
            .map { (labelRes, key) -> L.s(labelRes) to current.asDouble(key) }
            .filter { !it.second.isNaN() }
        val hourly = root.optJSONObject("hourly")?.let { h -> readAirHourly(h, pollenKeys) }.orEmpty()
        AirQuality(
            hourly = hourly,
            euAqi = current.asDouble("european_aqi"),
            pollen = pollen,
            usAqi = current.asDouble("us_aqi"),
            co = current.asDouble("carbon_monoxide"),
            pm25 = current.asDouble("pm2_5"),
            no2 = current.asDouble("nitrogen_dioxide"),
            pm10 = current.asDouble("pm10"),
            o3 = current.asDouble("ozone"),
            so2 = current.asDouble("sulphur_dioxide"),
        )
    }.getOrNull()

    /** The hourly air-quality rows. */
    private fun readAirHourly(h: JSONObject, pollenKeys: List<String>): List<AirHour> {
        val times = h.getJSONArray("time")
        return (0 until times.length()).map { i ->
            AirHour(
                time = times.atLong(i),
                usAqi = h.optJSONArray("us_aqi").atDouble(i),
                euAqi = h.optJSONArray("european_aqi").atDouble(i),
                pm25 = h.optJSONArray("pm2_5").atDouble(i),
                pm10 = h.optJSONArray("pm10").atDouble(i),
                o3 = h.optJSONArray("ozone").atDouble(i),
                no2 = h.optJSONArray("nitrogen_dioxide").atDouble(i),
                so2 = h.optJSONArray("sulphur_dioxide").atDouble(i),
                co = h.optJSONArray("carbon_monoxide").atDouble(i),
                pollen = pollenKeys.map { key -> h.optJSONArray(key).atDouble(i) },
            )
        }
    }
}
