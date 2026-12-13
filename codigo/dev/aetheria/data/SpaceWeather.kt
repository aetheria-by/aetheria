package dev.aetheria.data

import android.content.Context
import dev.aetheria.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Space weather from NOAA's Space Weather Prediction Center (SWPC), no API key.
 *
 * - Real-time Kp: https://services.swpc.noaa.gov/json/planetary_k_index_1m.json
 *   (one item per minute, ~6 h window; fields time_tag, kp_index, estimated_kp, kp).
 *   The current Kp is the last item's estimated_kp.
 * - 3-day Kp forecast: https://services.swpc.noaa.gov/products/noaa-planetary-k-index-forecast.json
 *   (3-hour steps; fields time_tag, kp, observed = observed/estimated/predicted).
 *   Verified live 2026-12-06. The older guessed URL planetary_k_index_3d.json is 404.
 *
 * The data are US government public-domain data (NWS disclaimer): free to use, with credit
 * to NOAA/NWS SWPC and no suggestion of endorsement. Cadence is respected (1 min for the
 * real-time file, ~1 h for the forecast) and results are cached; the last known value is
 * shown with its time_tag when offline.
 */
data class KpNow(val kp: Double, val timeTag: String)
data class KpForecastDay(val date: LocalDate, val maxKp: Double)

object SpaceWeather {
    private const val KP_NOW_URL = "https://services.swpc.noaa.gov/json/planetary_k_index_1m.json"
    private const val KP_FORECAST_URL = "https://services.swpc.noaa.gov/products/noaa-planetary-k-index-forecast.json"
    private const val NOW_TTL_MS = 10 * 60_000L
    private const val FORECAST_TTL_MS = 60 * 60_000L

    private fun prefs(context: Context) = context.getSharedPreferences("space_weather", Context.MODE_PRIVATE)

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("User-Agent", "Aetheria/${BuildConfig.VERSION_NAME}")
            if (conn.responseCode != 200) throw java.io.IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.use { it.readTextBounded(2097152) }
        } finally {
            conn.disconnect()
        }
    }

    /** Current Kp (last 1-minute estimate), cached 10 minutes. Null when offline and uncached. */
    suspend fun kpNow(context: Context): KpNow? = withContext(Dispatchers.IO) {
        val sp = prefs(context)
        val cachedAt = sp.safeLong("kp_now_fetched", 0L)
        if (System.currentTimeMillis() - cachedAt < NOW_TTL_MS) {
            val kp = sp.safeFloat("kp_now_value", Float.NaN)
            val tag = sp.safeString("kp_now_time", null)
            if (!kp.isNaN() && tag != null) return@withContext KpNow(kp.toDouble(), tag)
        }
        runCatching {
            val arr = JSONArray(get(KP_NOW_URL))
            if (arr.length() == 0) return@runCatching null
            val last = arr.getJSONObject(arr.length() - 1)
            // Kp is defined on 0–9; clamp a stray out-of-range value instead
            // of showing e.g. "Kp 12.0".
            val kp = last.getDouble("estimated_kp").coerceIn(0.0, 9.0)
            val tag = last.getString("time_tag")
            sp.edit().putFloat("kp_now_value", kp.toFloat()).putString("kp_now_time", tag)
                .putLong("kp_now_fetched", System.currentTimeMillis()).apply()
            KpNow(kp, tag)
        }.getOrNull() ?: run {
            // Offline: fall back to the last known value, however old, so the section still says something.
            val kp = sp.safeFloat("kp_now_value", Float.NaN)
            val tag = sp.safeString("kp_now_time", null)
            if (!kp.isNaN() && tag != null) KpNow(kp.toDouble(), tag) else null
        }
    }

    /** Daily maximum predicted Kp for the next 3 days, cached 1 hour. */
    suspend fun kpForecast(context: Context): List<KpForecastDay>? = withContext(Dispatchers.IO) {
        val sp = prefs(context)
        val cachedAt = sp.safeLong("kp_fc_fetched", 0L)
        val cachedRaw = sp.safeString("kp_fc_raw", null)
        val raw = if (System.currentTimeMillis() - cachedAt < FORECAST_TTL_MS && cachedRaw != null) cachedRaw
        else runCatching { get(KP_FORECAST_URL) }.getOrNull()?.also {
            sp.edit().putString("kp_fc_raw", it).putLong("kp_fc_fetched", System.currentTimeMillis()).apply()
        } ?: cachedRaw ?: return@withContext null
        runCatching {
            val arr = JSONArray(raw)
            val byDay = LinkedHashMap<LocalDate, Double>()
            for (i in 0 until arr.length()) {
                // One malformed entry (short time_tag, missing kp) must not
                // drop the whole 3-day forecast: skip just that entry.
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("observed") != "predicted") continue
                val date = runCatching { LocalDate.parse(o.optString("time_tag").substring(0, 10)) }.getOrNull()
                    ?: continue
                val kp = o.optDouble("kp", Double.NaN)
                if (kp.isNaN()) continue
                byDay[date] = maxOf(byDay[date] ?: 0.0, kp.coerceIn(0.0, 9.0))
            }
            byDay.entries.sortedBy { it.key }.take(3).map { KpForecastDay(it.key, it.value) }
        }.getOrNull()
    }

    /**
     * Kp needed for the aurora to reach [latitude] (approximation of the
     * horizon-visibility line, not the oval overhead: Kp 5 → ~55°, Kp 7 →
     * ~50°, Kp 9 → ~45°, quiet oval ~67°; edge ≈ 67.5° − 2.5° per Kp unit).
     * 0–9. At tropical latitudes this exceeds 9, i.e. the aurora is
     * practically impossible there. Geographic latitude is only an
     * approximation — magnetic latitude can differ by up to ~15°.
     */
    private fun requiredKpRaw(latitude: Double): Double =
        (67.5 - kotlin.math.abs(latitude)) / 2.5

    fun requiredKp(latitude: Double): Double = requiredKpRaw(latitude).coerceIn(0.0, 9.0)

    /** True when even Kp 9 cannot bring the aurora to [latitude]. Note the
     * strict ">": at exactly the Kp-9 edge (raw = 9.0, |lat| = 45°) a G5
     * storm does reach, so that latitude is not impossible. */
    fun auroraImpossible(latitude: Double): Boolean = requiredKpRaw(latitude) > 9.0

    /** Alert threshold: the latitude requirement, but never below a G1 storm (Kp 5). */
    fun auroraThreshold(latitude: Double): Double = maxOf(requiredKp(latitude), 5.0)

    /**
     * True when a SWPC time_tag is recent (within [maxAgeHours] of now).
     * SWPC tags look like "2026-12-09T23:37:00" (UTC, no offset). An
     * unparsable tag cannot prove staleness, so it counts as fresh.
     */
    fun isFreshTimeTag(timeTag: String, maxAgeHours: Long = 3): Boolean {
        val at = runCatching { LocalDateTime.parse(timeTag).atZone(ZoneOffset.UTC).toInstant() }.getOrNull()
            ?: runCatching {
                LocalDateTime.parse(timeTag, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    .atZone(ZoneOffset.UTC).toInstant()
            }.getOrNull()
            ?: runCatching { Instant.parse(timeTag) }.getOrNull()
            ?: return true
        return Duration.between(at, Instant.now()).toHours() < maxAgeHours
    }

    /** NOAA geomagnetic storm scale for a Kp value (G0 = below storm). */
    fun stormScale(kp: Double): String = when {
        kp >= 9 -> "G5"
        kp >= 8 -> "G4"
        kp >= 7 -> "G3"
        kp >= 6 -> "G2"
        kp >= 5 -> "G1"
        else -> "G0"
    }
}
