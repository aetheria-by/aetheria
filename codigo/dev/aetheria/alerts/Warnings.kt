package dev.aetheria.alerts
import dev.aetheria.data.readTextBounded
import dev.aetheria.data.safeString

import android.content.Context
import org.json.JSONObject
import dev.aetheria.BuildConfig
import androidx.annotation.StringRes
import java.io.IOException
import dev.aetheria.L
import androidx.core.content.edit
import java.net.HttpURLConnection
import dev.aetheria.R
import kotlinx.coroutines.Dispatchers
import java.net.URL
import dev.aetheria.data.Place
import kotlinx.coroutines.async
import java.text.Normalizer
import dev.aetheria.data.Updater
import kotlinx.coroutines.coroutineScope
import java.time.OffsetDateTime
import kotlinx.coroutines.withContext
import java.util.Locale
import org.json.JSONArray

/** A geographic point, latitude first. */
data class LatLon(val lat: Double, val lon: Double)

/** How bad an official warning is, from the CAP severity scale. */
enum class Severity(
    @StringRes private val labelRes: Int,
    @StringRes private val colorRes: Int,
    val argb: Long,
    val onArgb: Long,
) {
    MINOR(labelRes = R.string.al_severity_minor, colorRes = R.string.al_level_blue, argb = 0xFF4F8EF7, onArgb = 0xFFFFFFFF),
    MODERATE(labelRes = R.string.al_severity_moderate, colorRes = R.string.al_level_yellow, argb = 0xFFFFC928, onArgb = 0xFF241A00),
    SEVERE(labelRes = R.string.al_severity_severe, colorRes = R.string.al_level_amber, argb = 0xFFFF8A1F, onArgb = 0xFF2A1200),
    EXTREME(labelRes = R.string.al_severity_extreme, colorRes = R.string.al_level_red, argb = 0xFFE5312B, onArgb = 0xFFFFFFFF);

    companion object {
        /** CAP severity words ("Minor", "Moderate", "Severe", "Extreme"); anything else is minor. */
        fun fromCap(word: String): Severity =
            CAP_SEVERITIES[word.trim().lowercase(Locale.ROOT)] ?: MINOR

        private val CAP_SEVERITIES = mapOf(
            "extreme" to EXTREME,
            "severe" to SEVERE,
            "moderate" to MODERATE,
        )
    }

    val label get() = L.s(labelRes)
    val colorName get() = L.s(colorRes)
}

/** What kind of weather a warning is about, guessed from its event text. */
enum class Hazard(@StringRes private val labelRes: Int) {
    THUNDERSTORM(R.string.al_hazard_thunderstorm),
    WIND(R.string.al_hazard_wind),
    RAIN(R.string.al_hazard_rain),
    FLOOD(R.string.al_hazard_flood),
    SNOW_ICE(R.string.al_hazard_snow_ice),
    FOG(R.string.al_hazard_fog),
    HEAT(R.string.al_hazard_heat),
    COLD(R.string.al_hazard_cold),
    COASTAL(R.string.al_hazard_coastal),
    FIRE(R.string.al_hazard_fire),
    AVALANCHE(R.string.al_hazard_avalanche),
    TORNADO(R.string.al_hazard_tornado),
    HURRICANE(R.string.al_hazard_hurricane),
    DUST(R.string.al_hazard_dust),
    WEATHER(R.string.al_hazard_weather);

    companion object {
        /**
         * Keywords per hazard, in several languages, in priority order: the first hazard
         * with a keyword present in the text wins. Order matters — "thunderstorm" must be
         * checked before "storm" (wind), "storm surge" before "storm".
         */
        private val KEYWORDS: List<Pair<Hazard, List<String>>> = listOf(
            TORNADO to listOf("tornado"),
            HURRICANE to listOf("hurricane", "typhoon", "cyclone", "tropical storm"),
            THUNDERSTORM to listOf("thunder", "gewitter", "orage", "tormenta", "temporal", "onweer", "lightning"),
            AVALANCHE to listOf("avalanche", "lawine", "valanghe", "aludes"),
            FIRE to listOf("fire", "brand", "incendi", "feu"),
            COASTAL to listOf("coast", "surf", "tide", "storm surge", "küste", "sturmflut", "marine", "high seas", "waves"),
            FLOOD to listOf("flood", "hochwasser", "inond", "inund", "overstroming"),
            SNOW_ICE to listOf(
                "snow", "ice", "icy", "frost", "freez", "glätte", "glatteis", "schnee", "neige", "verglas",
                "nieve", "hielo", "neve", "gelo", "sneeuw", "gladheid", "sleet", "blizzard", "winter",
            ),
            FOG to listOf("fog", "nebel", "brouillard", "niebla", "nebbia", "mist"),
            HEAT to listOf("heat", "hitze", "canicule", "calor", "caldo", "hitte", "high temperature"),
            COLD to listOf("cold", "kälte", "froid", "frío", "freddo", "chill", "low temperature"),
            WIND to listOf("wind", "gale", "gust", "sturm", "böen", "orkan", "vent", "viento", "vento", "storm"),
            RAIN to listOf("rain", "regen", "pluie", "lluvia", "pioggia", "precip", "starkregen", "dauerregen"),
            DUST to listOf("dust", "sand", "staub"),
        )

        fun from(text: String): Hazard =
            KEYWORDS.firstOrNull { (_, words) -> words.any { it in text.lowercase(Locale.ROOT) } }?.first ?: WEATHER
    }

    val label get() = L.s(labelRes)
}

/** One official warning for a place. */
data class Warning(
    /** Feed-specific id, e.g. "nws:..." or "ma:...". */
    val id: String,
    val severity: Severity,
    val event: String,
    val headline: String,
    val hazard: Hazard,
    val description: String,
    val instruction: String,
    /** Start, in epoch seconds; 0 when unknown. */
    val onset: Long,
    val expires: Long,
    /** Who issued the warning. */
    val sender: String,
    /** The feed it came from ("NWS", "DWD", "ECCC", "MeteoAlarm"). */
    val source: String,
    /** Link to the warning or the service, when the feed provides one. */
    val url: String?,
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("event", event)
        o.put("headline", headline)
        o.put("description", description)
        o.put("instruction", instruction)
        o.put("severity", severity.name)
        o.put("hazard", hazard.name)
        o.put("onset", onset)
        o.put("expires", expires)
        o.put("sender", sender)
        o.put("source", source)
        o.put("url", url)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Warning {
            val severity = runCatching { Severity.valueOf(o.getString("severity")) }.getOrDefault(Severity.MODERATE)
            val hazard = runCatching { Hazard.valueOf(o.getString("hazard")) }.getOrDefault(Hazard.WEATHER)
            return Warning(
                id = o.getString("id"),
                severity = severity,
                event = o.optString("event"),
                headline = o.optString("headline"),
                hazard = hazard,
                description = o.optString("description"),
                instruction = o.optString("instruction"),
                onset = o.optLong("onset"),
                expires = o.optLong("expires"),
                sender = o.optString("sender"),
                source = o.optString("source"),
                url = storedUrl(o),
            )
        }

        /** The stored URL, ignoring blanks and the literal "null". */
        private fun storedUrl(o: JSONObject): String? =
            o.optString("url").takeIf { it.isNotBlank() && it != "null" }
    }

    val title get() = event.replaceFirstChar { it.titlecase(Locale.getDefault()) }
}

// Official weather warnings, fetched from free public feeds that need no key:
//
// - United States — National Weather Service (api.weather.gov), point query
// - Germany — Deutscher Wetterdienst, via Bright Sky (api.brightsky.dev), point query
// - Canada — Environment and Climate Change Canada (api.weather.gc.ca), bounding-box query
// - 37 other European countries — MeteoAlarm / EUMETNET (feeds.meteoalarm.org),
//   matched by CAP polygon or by region name
//
// Which feed serves a place depends on its country, resolved once per place through
// OpenStreetMap Nominatim and cached by [PlaceRegions].
object WarningsApi {
    private val USER_AGENT = "Aetheria/${BuildConfig.VERSION_NAME} (+${Updater.REPO_URL})"

    /** Human-readable service names for the point-query feeds, by ISO country code. */
    private val COVERAGE_NAMES = mapOf(
        "us" to "National Weather Service",
        "de" to "Deutscher Wetterdienst",
        "ca" to "Environment Canada",
    )

    /** MeteoAlarm feed slugs by ISO country code. */
    private val meteoAlarmSlugs = mapOf(
        "at" to "austria", "be" to "belgium", "ba" to "bosnia-herzegovina", "bg" to "bulgaria",
        "hr" to "croatia", "cy" to "cyprus", "cz" to "czechia", "dk" to "denmark", "ee" to "estonia",
        "fi" to "finland", "fr" to "france", "gr" to "greece", "hu" to "hungary", "is" to "iceland",
        "ie" to "ireland", "il" to "israel", "it" to "italy", "lv" to "latvia", "lt" to "lithuania",
        "lu" to "luxembourg", "mt" to "malta", "md" to "moldova", "me" to "montenegro",
        "nl" to "netherlands", "no" to "norway", "pl" to "poland", "pt" to "portugal",
        "ro" to "romania", "rs" to "serbia", "sk" to "slovakia", "si" to "slovenia", "es" to "spain",
        "se" to "sweden", "ch" to "switzerland", "ua" to "ukraine", "gb" to "united-kingdom",
    )

    /** Human-readable name of the service behind a place's warnings, for the UI. Null when unknown. */
    fun coverage(countryCode: String?): String? =
        COVERAGE_NAMES[countryCode] ?: if (countryCode in meteoAlarmSlugs) "MeteoAlarm" else null

    /** The active and upcoming warnings for [place], most severe first. Throws on network failure. */
    suspend fun fetch(context: Context, place: Place): List<Warning> = withContext(Dispatchers.IO) {
        val raw = fetchRaw(context, place)
        val now = System.currentTimeMillis() / 1000
        val current = raw.filter { it.expires == 0L || it.expires > now }
        sortWarnings(current.distinctBy { it.id })
    }

    /** Deduplicated warnings, most severe first, then earliest onset. */
    private fun sortWarnings(warnings: List<Warning>): List<Warning> =
        warnings.sortedWith(compareByDescending<Warning> { it.severity.ordinal }.thenBy { it.onset })

    /** The raw warnings from the feed that serves [place]. */
    private suspend fun fetchRaw(context: Context, place: Place): List<Warning> {
        val region = PlaceRegions.get(context, place)
        return fetchForRegion(place, region)
    }

    /** The raw warnings from the feed that serves a place's country. */
    private suspend fun fetchForRegion(place: Place, region: PlaceRegions.Region?): List<Warning> {
        val cc = region?.countryCode
        val raw = when {
            cc == "us" -> fromNws(place)
            cc == "de" -> fromBrightSky(place)
            cc == "ca" -> fromEccc(place)
            cc != null && cc in meteoAlarmSlugs -> fromMeteoAlarm(meteoAlarmSlugs.getValue(cc), place, region?.names.orEmpty())
            cc == null -> coroutineScope {
                // Country unknown (offline geocoder): ask the two point-based feeds in parallel.
                val nws = async { runCatching { fromNws(place) }.getOrDefault(emptyList()) }
                val dwd = async { runCatching { fromBrightSky(place) }.getOrDefault(emptyList()) }
                nws.await() + dwd.await()
            }
            else -> listOf()
        }
        return raw
    }

    // ---- HTTP and small parsing helpers

    private fun fetchText(url: String, accept: String = "application/json"): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 25_000
        conn.setRequestProperty("Accept", accept)
        conn.setRequestProperty("User-Agent", USER_AGENT)
        return runCatching { readChecked(conn, url) }.also { conn.disconnect() }.getOrThrow()
    }

    /** Checks the status and reads the body. */
    private fun readChecked(conn: HttpURLConnection, url: String): String {
        if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode} for $url")
        return conn.inputStream.use { it.readTextBounded(8388608) }
    }

    private fun coord(v: Double) = String.format(Locale.US, "%.4f", v)

    /** ISO-8601 text to epoch seconds; 0 when missing or unparsable. */
    private fun epoch(text: String?): Long =
        runCatching { OffsetDateTime.parse(text).toEpochSecond() }.getOrDefault(0L)

    /** CAP descriptions separate paragraphs with single newlines; fold those into spaces. */
    private fun flatten(text: String): String = text.replace(Regex("\n(?!\n)"), " ").trim()

    /** First non-blank of the candidates, or "". */
    private fun firstText(vararg values: String?): String =
        values.firstOrNull { !it.isNullOrBlank() && it != "null" }.orEmpty()

    // ---- United States: National Weather Service

    private fun fromNws(place: Place): List<Warning> {
        val root = JSONObject(fetchText("https://api.weather.gov/alerts/active?point=${coord(place.lat)},${coord(place.lon)}", "application/geo+json"))
        val features = root.optJSONArray("features") ?: return emptyList()
        return (0 until features.length()).mapNotNull { i -> nwsWarning(features.getJSONObject(i)) }
    }

    /** One NWS alert as a warning, or null when it is not actually in force. */
    private fun nwsWarning(feature: JSONObject): Warning? {
        val props = feature.optJSONObject("properties") ?: return null
        if (props.optString("status") != "Actual") return null
        val event = props.optString("event")
        val end = firstText(props.optString("ends"), props.optString("expires"))
        return Warning(
            id = "nws:" + props.optString("id"),
            event = event,
            source = "NWS",
            headline = props.optString("headline"),
            url = "https://alerts.weather.gov",
            description = flatten(props.optString("description")),
            severity = Severity.fromCap(props.optString("severity")),
            instruction = flatten(firstText(props.optString("instruction"))),
            hazard = Hazard.from(event),
            onset = epoch(firstText(props.optString("onset"), props.optString("effective"))),
            sender = props.optString("senderName").ifBlank { "National Weather Service" },
            expires = epoch(end.takeIf { it.isNotBlank() }),
        )
    }

    // ---- Germany: Deutscher Wetterdienst via Bright Sky

    private fun fromBrightSky(place: Place): List<Warning> {
        val root = JSONObject(fetchText("https://api.brightsky.dev/alerts?lat=${coord(place.lat)}&lon=${coord(place.lon)}"))
        val alerts = root.optJSONArray("alerts") ?: return emptyList()
        val german = Locale.getDefault().language == "de"
        return (0 until alerts.length()).map { i -> brightSkyWarning(alerts.getJSONObject(i), german) }
    }

    /** One Bright Sky alert as a warning. */
    private fun brightSkyWarning(a: JSONObject, german: Boolean): Warning {
        // Each field comes in German and English; prefer the device language, fall back to English.
        fun localized(field: String): String {
            val preferred = if (german) "${field}_de" else "${field}_en"
            return firstText(a.optString(preferred), a.optString("${field}_en"))
        }
        val eventEn = a.optString("event_en")
        return Warning(
            id = "dwd:" + a.optString("alert_id"),
            event = localized("event").lowercase().replaceFirstChar { it.titlecase() },
            source = "DWD",
            headline = localized("headline"),
            url = "https://www.dwd.de/warnungen",
            description = localized("description"),
            severity = Severity.fromCap(a.optString("severity")),
            instruction = localized("instruction"),
            hazard = Hazard.from(eventEn),
            onset = epoch(a.optString("onset")),
            sender = "Deutscher Wetterdienst",
            expires = epoch(a.optString("expires")),
        )
    }

    /** ECCC severity from the risk colour, falling back to the alert type. */
    private fun ecccSeverity(colour: String, props: JSONObject): Severity =
        if (colour == "red") Severity.EXTREME
        else if (colour == "orange") Severity.SEVERE
        else if (colour == "yellow") Severity.MODERATE
        else if (props.optString("alert_type") == "warning") Severity.SEVERE
        else if (props.optString("alert_type") == "watch") Severity.MODERATE
        else Severity.MINOR

    private fun fromEccc(place: Place): List<Warning> {
        val d = 0.02
        val bbox = "${coord(place.lon - d)},${coord(place.lat - d)},${coord(place.lon + d)},${coord(place.lat + d)}"
        val root = JSONObject(fetchText("https://api.weather.gc.ca/collections/weather-alerts/items?f=json&limit=50&bbox=$bbox"))
        val features = root.optJSONArray("features") ?: return emptyList()
        val french = Locale.getDefault().language == "fr"
        return (0 until features.length())
            .mapNotNull { i -> ecccWarning(features.getJSONObject(i), french, place) }
            .distinctBy { it.event + it.onset }
    }

    /** One ECCC alert as a warning, or null when it ended or is outside the place. */
    private fun ecccWarning(feat: JSONObject, french: Boolean, place: Place): Warning? {
        val props = feat.optJSONObject("properties") ?: return null
        if (props.optString("status_en") == "ended") return null
        val geometry = feat.optJSONObject("geometry")
        if (geometry != null && !geoJsonContains(geometry, LatLon(place.lat, place.lon))) return null
        fun localized(field: String): String {
            val v = props.optString(if (french) "${field}_fr" else "${field}_en")
            return v.takeIf { it.isNotBlank() && it != "None" }.orEmpty()
        }
        val nameEn = props.optString("alert_name_en")
        val colour = props.optString("risk_colour_en").lowercase(Locale.ROOT)
        val severity = ecccSeverity(colour, props)
        return Warning(
            id = "eccc:" + props.optString("alert_code") + ":" + props.optString("publication_datetime") + ":" + nameEn,
            event = localized("alert_name").replaceFirstChar { it.titlecase() },
            source = "ECCC",
            headline = localized("alert_short_name"),
            url = "https://weather.gc.ca/warnings/index_e.html",
            description = localized("alert_text"),
            severity = severity,
            instruction = localized("impact"),
            hazard = Hazard.from(nameEn),
            onset = epoch(firstText(props.optString("validity_datetime"), props.optString("publication_datetime"))),
            sender = "Environment and Climate Change Canada",
            expires = epoch(firstText(props.optString("event_end_datetime"), props.optString("expiration_datetime"))),
        )
    }

    // ---- Europe: MeteoAlarm

    private fun fromMeteoAlarm(slug: String, place: Place, regionNames: List<String>): List<Warning> {
        val root = JSONObject(fetchText("https://feeds.meteoalarm.org/api/v1/warnings/feeds-$slug"))
        val feed = root.optJSONArray("warnings") ?: return emptyList()
        val language = Locale.getDefault().language
        val wanted = regionNames.map { normalize(it) }.filter { it.length >= 3 }.toSet()
        val here = LatLon(place.lat, place.lon)
        return (0 until feed.length())
            .mapNotNull { i -> feed.getJSONObject(i).optJSONObject("alert") }
            .mapNotNull { alert -> meteoAlarmWarning(alert, language, here, wanted) }
    }

    /** One MeteoAlarm alert as a warning, when it covers the place. */
    private fun meteoAlarmWarning(alert: JSONObject, language: String, here: LatLon, wanted: Set<String>): Warning? {
        if (isCancelled(alert)) return null
        val infos = alert.optJSONArray("info") ?: return null
        val all = (0 until infos.length()).map { infos.getJSONObject(it) }
        val info = pickInfo(all, language) ?: return null
        val areas = info.optJSONArray("area") ?: all.firstNotNullOfOrNull { it.optJSONArray("area") } ?: return null
        if (!areasCover(areas, here, wanted)) return null
        var severity = Severity.fromCap(info.optString("severity"))
        severity = awarenessLevel(info, severity)
        val eventText = info.optString("event")
        if (severity == Severity.MINOR && eventText.contains("green", ignoreCase = true)) return null
        val englishEvent = all.firstOrNull { it.optString("language").startsWith("en") }?.optString("event") ?: eventText
        val web = info.optString("web").takeIf { it.startsWith("http") } ?: "https://meteoalarm.org"
        return Warning(
            id = "ma:" + alert.optString("identifier"),
            event = eventText,
            source = "MeteoAlarm",
            headline = info.optString("headline"),
            url = web,
            description = info.optString("description"),
            severity = severity,
            instruction = info.optString("instruction"),
            hazard = Hazard.from(englishEvent + " " + awarenessType(info)),
            onset = epoch(firstText(info.optString("onset"), info.optString("effective"))),
            sender = info.optString("senderName").ifBlank { "MeteoAlarm" },
            expires = epoch(info.optString("expires")),
        )
    }

    /** A MeteoAlarm alert that was cancelled or is not actually in force. */
    private fun isCancelled(alert: JSONObject): Boolean =
        alert.optString("msgType") == "Cancel" || alert.optString("status") != "Actual"

    /** The info block in the device language, else English, else the first one. */
    private fun pickInfo(all: List<JSONObject>, language: String): JSONObject? =
        all.firstOrNull { it.optString("language").startsWith(language) }
            ?: all.firstOrNull { it.optString("language").startsWith("en") }
            ?: all.firstOrNull()

    /** True when any listed area covers the place, by polygon or by region name. */
    private fun areasCover(areas: JSONArray, here: LatLon, wantedNames: Set<String>): Boolean {
        for (k in 0 until areas.length()) {
            val area = areas.getJSONObject(k)
            val polygons = area.optJSONArray("polygon")
            if (polygons != null && polygons.length() > 0) {
                    for (p in 0 until polygons.length()) {
                    if (capPolygonContains(polygons.getString(p), here)) return true
                    }
            } else if (areaNameMatches(area.optString("areaDesc"), wantedNames)) {
                    return true
            }
        }
        return false
    }

    /** The MeteoAlarm awareness level ("2; yellow; Moderate") beats CAP severity for the colour. */
    private fun awarenessLevel(info: JSONObject, fallback: Severity): Severity {
        val params = info.optJSONArray("parameter") ?: return fallback
        for (p in 0 until params.length()) {
            val param = params.getJSONObject(p)
            if (param.optString("valueName") == "awareness_level") {
                    return when (param.optString("value").substringBefore(';').trim()) {
                    "1" -> Severity.MINOR
                    "2" -> Severity.MODERATE
                    "3" -> Severity.SEVERE
                    "4" -> Severity.EXTREME
                    else -> fallback
                    }
            }
        }
        return fallback
    }

    /** The MeteoAlarm awareness type ("wind", "rain", …), or "" when absent. */
    private fun awarenessType(info: JSONObject): String {
        val params = info.optJSONArray("parameter") ?: return ""
        return (0 until params.length())
            .map { params.getJSONObject(it) }
            .firstOrNull { it.optString("valueName") == "awareness_type" }
            ?.optString("value")?.substringAfter(';')?.trim().orEmpty()
    }

    // ---- name matching

    /**
     * Words that carry no meaning in an administrative name ("district", "county", "city of"…),
     * dropped before comparing region names so "Landkreis München" matches "München".
     */
    private val NAME_STOPWORDS = setOf(
        "landkreis", "kreis", "bezirk", "stadt", "provincia", "province", "provinz", "departement",
        "county", "region", "regione", "comunidad", "okres", "powiat", "wojewodztwo", "kommune",
        "municipality", "district", "city", "of", "gemeente", "arrondissement", "canton", "kanton",
        "zona", "litoral", "interior", "di", "de", "del", "la", "le", "les", "du", "des", "land",
    )

    /** Lowercase, accents stripped, stopwords dropped, single spaces. */
    fun normalize(s: String): String {
        val stripped = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return stripped.split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() && it !in NAME_STOPWORDS }
            .joinToString(" ")
    }

    /** An area description may list several areas ("A | B, C"); match whole normalized names, either containing the other. */
    private fun areaNameMatches(areaDesc: String, names: Set<String>): Boolean {
        if (names.isEmpty()) return false
        val candidates = areaDesc.split('|', ',', ';', '/')
            .map { normalize(it) }
            .filter { it.length >= 3 }
        for (area in candidates) {
            for (name in names) {
                    if (area == name) return true
                    if (name.length >= 5 && Regex("\\b${Regex.escape(name)}\\b").containsMatchIn(area)) return true
                    if (area.length >= 5 && Regex("\\b${Regex.escape(area)}\\b").containsMatchIn(name)) return true
            }
        }
        return false
    }

    // ---- geometry

    /** CAP polygon text ("lat,lon lat,lon …") contains the point. */
    private fun capPolygonContains(poly: String, here: LatLon): Boolean {
        val ring = poly.trim().split(Regex("\\s+")).mapNotNull { pair ->
            val parts = pair.split(',')
            if (parts.size < 2) return@mapNotNull null
            val lat = parts[0].toDoubleOrNull() ?: return@mapNotNull null
            val lon = parts[1].toDoubleOrNull() ?: return@mapNotNull null
            LatLon(lat, lon)
        }
        return pointInRing(ring, here)
    }

    /** GeoJSON Polygon / MultiPolygon (holes excluded) contains the point; other types pass. */
    private fun geoJsonContains(geom: JSONObject, here: LatLon): Boolean {
        val coords = geom.optJSONArray("coordinates") ?: return true
        return geoJsonTypeContains(geom.optString("type"), coords, here)
    }

    /** Whether a GeoJSON geometry of [type] contains the point; other types pass. */
    private fun geoJsonTypeContains(type: String, coords: JSONArray, here: LatLon): Boolean =
        when (type) {
            "Polygon" -> geoPolygon(coords, here)
            "MultiPolygon" -> (0 until coords.length()).any { geoPolygon(coords.getJSONArray(it), here) }
            else -> true
        }

    /** A GeoJSON polygon (holes excluded) contains the point. */
    private fun geoPolygon(rings: JSONArray, here: LatLon): Boolean {
        fun ring(json: JSONArray): List<LatLon> =
            (0 until json.length()).map { val p = json.getJSONArray(it); LatLon(p.getDouble(1), p.getDouble(0)) }

        if (rings.length() == 0) return false
        if (!pointInRing(ring(rings.getJSONArray(0)), here)) return false
        for (h in 1 until rings.length()) {
            if (pointInRing(ring(rings.getJSONArray(h)), here)) return false
        }
        return true
    }

    /** Ray casting over a ring of points. */
    fun pointInRing(pts: List<Pair<Double, Double>>, lat: Double, lon: Double): Boolean =
        pointInRing(pts.map { LatLon(it.first, it.second) }, LatLon(lat, lon))

    private fun pointInRing(ring: List<LatLon>, here: LatLon): Boolean =
        if (ring.size < 3) false
        else ring.fold(false to ring.last()) { (inside, prev), point ->
            val crosses = (point.lat > here.lat) != (prev.lat > here.lat)
            val edgeLon = (prev.lon - point.lon) * (here.lat - point.lat) / (prev.lat - point.lat) + point.lon
            (inside xor (crosses && here.lon < edgeLon)) to point
        }.first
}

// Country code and local administrative names for a place, reverse-geocoded once through
// OpenStreetMap Nominatim (in the local language, which is what the national warning feeds use)
// and cached forever per place, so it costs one request per place.
object PlaceRegions {
    private val memory = mutableMapOf<String, Region>()

    data class Region(val countryCode: String?, val names: List<String>)

    /** Administrative levels worth keeping as region names, most specific first. */
    private val NAME_KEYS = listOf(
        "city", "town", "village", "municipality", "city_district", "suburb", "county",
        "state_district", "state", "region", "province", "district", "borough",
        "ISO3166-2-lvl4", "ISO3166-2-lvl6",
    )

    /** The cached region for [place], from memory or disk. */
    fun cached(context: Context, place: Place): Region? {
        memory[place.key]?.let { return it }
        val stored = context.getSharedPreferences("regions", Context.MODE_PRIVATE).safeString(place.key, null)
            ?: return null
        return parseRegion(stored)?.also { memory[place.key] = it }
    }

    /** A region stored as JSON, or null when it is malformed. */
    private fun parseRegion(stored: String): Region? = runCatching {
        val o = JSONObject(stored)
        val names = o.getJSONArray("names")
        Region(
            countryCode = o.optString("cc").takeIf { it.isNotBlank() },
            names = (0 until names.length()).map { names.getString(it) },
        )
    }.getOrNull()

    /** Drops one place's cached region — the place was removed. */
    fun remove(context: Context, key: String) {
        memory.remove(key)
        context.getSharedPreferences("regions", Context.MODE_PRIVATE).edit { remove(key) }
    }

    /** The region for [place], fetched and cached when missing. */
    suspend fun get(context: Context, place: Place): Region? {
        cached(context, place)?.let { return it }
        val fetched = withContext(Dispatchers.IO) { lookup(place) } ?: return null
        memory[place.key] = fetched
        val json = JSONObject()
            .put("cc", fetched.countryCode)
            .put("names", JSONArray(fetched.names))
        context.getSharedPreferences("regions", Context.MODE_PRIVATE).edit {
            putString(place.key, json.toString())
        }
        return fetched
    }

    private fun lookup(place: Place): Region? {
        return runCatching {
            val url = "https://nominatim.openstreetmap.org/reverse" +
                    "?lat=${String.format(Locale.US, "%.4f", place.lat)}" +
                    "&lon=${String.format(Locale.US, "%.4f", place.lon)}" +
                    "&format=jsonv2&zoom=12&addressdetails=1"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty(
                    "User-Agent",
                    "Aetheria/${BuildConfig.VERSION_NAME} (+${Updater.REPO_URL})",
            )
            val body = try {
                    conn.inputStream.use { it.readTextBounded(8388608) }
            } finally {
                    conn.disconnect()
            }
            val address = JSONObject(body).getJSONObject("address")
            val names = NAME_KEYS.mapNotNull { key -> address.optString(key).takeIf { it.isNotBlank() } }.distinct()
            Region(address.optString("country_code").takeIf { it.isNotBlank() }, names)
        }.getOrNull()
    }
}
