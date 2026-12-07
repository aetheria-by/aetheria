package dev.vis.weather.data

import android.content.Context
import dev.vis.weather.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneOffset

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
data class KpNow(val kp: Double, val timeTag: String, val fetchedAtMs: Long)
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
            return conn.inputStream.bufferedReader().readText()
        } finally {
            conn.disconnect()
        }
    }

    /** Current Kp (last 1-minute estimate), cached 10 minutes. Null when offline and uncached. */
    suspend fun kpNow(context: Context): KpNow? = withContext(Dispatchers.IO) {
        val sp = prefs(context)
        val cachedAt = sp.getLong("kp_now_fetched", 0L)
        if (System.currentTimeMillis() - cachedAt < NOW_TTL_MS) {
            val kp = sp.getFloat("kp_now_value", Float.NaN)
            val tag = sp.getString("kp_now_time", null)
            if (!kp.isNaN() && tag != null) return@withContext KpNow(kp.toDouble(), tag, cachedAt)
        }
        runCatching {
            val arr = JSONArray(get(KP_NOW_URL))
            if (arr.length() == 0) return@runCatching null
            val last = arr.getJSONObject(arr.length() - 1)
            val kp = last.getDouble("estimated_kp")
            val tag = last.getString("time_tag")
            sp.edit().putFloat("kp_now_value", kp.toFloat()).putString("kp_now_time", tag)
                .putLong("kp_now_fetched", System.currentTimeMillis()).apply()
            KpNow(kp, tag, System.currentTimeMillis())
        }.getOrNull() ?: run {
            // Offline: fall back to the last known value, however old, so the section still says something.
            val kp = sp.getFloat("kp_now_value", Float.NaN)
            val tag = sp.getString("kp_now_time", null)
            if (!kp.isNaN() && tag != null) KpNow(kp.toDouble(), tag, cachedAt) else null
        }
    }

    /** Daily maximum predicted Kp for the next 3 days, cached 1 hour. */
    suspend fun kpForecast(context: Context): List<KpForecastDay>? = withContext(Dispatchers.IO) {
        val sp = prefs(context)
        val cachedAt = sp.getLong("kp_fc_fetched", 0L)
        val cachedRaw = sp.getString("kp_fc_raw", null)
        val raw = if (System.currentTimeMillis() - cachedAt < FORECAST_TTL_MS && cachedRaw != null) cachedRaw
        else runCatching { get(KP_FORECAST_URL) }.getOrNull()?.also {
            sp.edit().putString("kp_fc_raw", it).putLong("kp_fc_fetched", System.currentTimeMillis()).apply()
        } ?: cachedRaw ?: return@withContext null
        runCatching {
            val arr = JSONArray(raw)
            val byDay = LinkedHashMap<LocalDate, Double>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("observed") != "predicted") continue
                val date = LocalDate.parse(o.getString("time_tag").substring(0, 10))
                val kp = o.getDouble("kp")
                byDay[date] = maxOf(byDay[date] ?: 0.0, kp)
            }
            byDay.entries.sortedBy { it.key }.take(3).map { KpForecastDay(it.key, it.value) }
        }.getOrNull()
    }

    /**
     * Kp needed for the aurora to reach [latitude] (approximation of the auroral oval's
     * equatorward edge: edge ≈ 65° − 2.5° per Kp unit). 0–9. At tropical latitudes this
     * exceeds 9, i.e. the aurora is practically impossible there.
     */
    fun requiredKp(latitude: Double): Double =
        ((65.0 - kotlin.math.abs(latitude)) / 2.5).coerceIn(0.0, 9.0)

    /** Alert threshold: the latitude requirement, but never below a G1 storm (Kp 5). */
    fun auroraThreshold(latitude: Double): Double = maxOf(requiredKp(latitude), 5.0)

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
