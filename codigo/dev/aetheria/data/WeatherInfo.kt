package dev.aetheria.data

import java.time.Instant
import dev.aetheria.L
import dev.aetheria.R

/** The broad sky family a WMO weather code falls into. */
enum class Sky { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, FREEZING, SNOW, THUNDER }

/**
 * Human words for weather codes and measurements. Every label comes from
 * string resources so it follows the app language; thresholds follow the
 * usual public scales (Beaufort, WMO weather codes, US/EU AQI bands).
 */
object WeatherInfo {

    /** WMO code → sky family, as (first code, last code, family) ranges. */
    private val SKY_RANGES = listOf(
        0 to Sky.CLEAR, 1 to Sky.PARTLY, 2 to Sky.PARTLY, 3 to Sky.CLOUDY,
        45 to Sky.FOG, 48 to Sky.FOG,
        51 to Sky.DRIZZLE, 53 to Sky.DRIZZLE, 55 to Sky.DRIZZLE,
        56 to Sky.FREEZING, 57 to Sky.FREEZING, 66 to Sky.FREEZING, 67 to Sky.FREEZING,
        61 to Sky.RAIN, 63 to Sky.RAIN, 65 to Sky.RAIN, 80 to Sky.RAIN, 81 to Sky.RAIN, 82 to Sky.RAIN,
        71 to Sky.SNOW, 73 to Sky.SNOW, 75 to Sky.SNOW, 77 to Sky.SNOW, 85 to Sky.SNOW, 86 to Sky.SNOW,
        95 to Sky.THUNDER, 96 to Sky.THUNDER, 99 to Sky.THUNDER,
    )

    fun sky(code: Int): Sky = SKY_RANGES.firstOrNull { it.first == code }?.second ?: Sky.CLOUDY

    /** WMO code → description resource. Codes 0 and 1 depend on day/night. */
    private val DESCRIPTIONS = mapOf(
        2 to R.string.d_wx_partly_cloudy,
        3 to R.string.d_wx_overcast,
        45 to R.string.d_wx_fog,
        48 to R.string.d_wx_freezing_fog,
        51 to R.string.d_wx_light_drizzle,
        53 to R.string.d_wx_drizzle,
        55 to R.string.d_wx_heavy_drizzle,
        56 to R.string.d_wx_freezing_drizzle,
        57 to R.string.d_wx_freezing_drizzle,
        61 to R.string.d_wx_light_rain,
        63 to R.string.d_wx_rain,
        65 to R.string.d_wx_heavy_rain,
        66 to R.string.d_wx_freezing_rain,
        67 to R.string.d_wx_freezing_rain,
        71 to R.string.d_wx_light_snow,
        73 to R.string.d_wx_snow,
        75 to R.string.d_wx_heavy_snow,
        77 to R.string.d_wx_snow_grains,
        80 to R.string.d_wx_light_showers,
        81 to R.string.d_wx_showers,
        82 to R.string.d_wx_violent_showers,
        85 to R.string.d_wx_snow_showers,
        86 to R.string.d_wx_heavy_snow_showers,
        95 to R.string.d_wx_thunderstorm,
        96 to R.string.d_wx_thunderstorm_with_hail,
        99 to R.string.d_wx_thunderstorm_with_hail,
    )

    fun describe(code: Int, isDay: Boolean = true): String {
        val res = when (code) {
            0 -> if (isDay) R.string.d_wx_sunny else R.string.d_wx_clear
            1 -> if (isDay) R.string.d_wx_mostly_sunny else R.string.d_wx_mostly_clear
            else -> DESCRIPTIONS[code]
        } ?: return L.s(R.string.d_wx_unknown)
        return L.s(res)
    }

    /** Beaufort scale, upper bounds in km/h with their label resources. */
    private val BEAUFORT = listOf(
        1.0 to R.string.d_bft_calm,
        6.0 to R.string.d_bft_light_air,
        12.0 to R.string.d_bft_light_breeze,
        20.0 to R.string.d_bft_gentle_breeze,
        29.0 to R.string.d_bft_moderate_breeze,
        39.0 to R.string.d_bft_fresh_breeze,
        50.0 to R.string.d_bft_strong_breeze,
        62.0 to R.string.d_bft_near_gale,
        75.0 to R.string.d_bft_gale,
        89.0 to R.string.d_bft_strong_gale,
        103.0 to R.string.d_bft_storm,
        118.0 to R.string.d_bft_violent_storm,
    )

    fun beaufort(kmh: Double): String {
        // NaN used to read as hurricane force: every `kmh < bound` test is
        // false for NaN, so it fell through to the top band. Reachable from
        // the wind hero when the API omits wind speed entirely.
        if (kmh.isNaN()) return "–"
        return L.s(BEAUFORT.firstOrNull { kmh < it.first }?.second ?: R.string.d_bft_hurricane_force)
    }

    /** Sixteen compass points, starting at north and going clockwise. */
    private val COMPASS_POINTS = intArrayOf(
        R.string.d_dir_n, R.string.d_dir_nne, R.string.d_dir_ne, R.string.d_dir_ene, R.string.d_dir_e, R.string.d_dir_ese, R.string.d_dir_se, R.string.d_dir_sse,
        R.string.d_dir_s, R.string.d_dir_ssw, R.string.d_dir_sw, R.string.d_dir_wsw, R.string.d_dir_w, R.string.d_dir_wnw, R.string.d_dir_nw, R.string.d_dir_nnw,
    )

    /** Wind direction in degrees → sixteen-point compass label. */
    fun compass(deg: Double): String {
        // ∞ used to fall through as north: ∞ % 360 is NaN and NaN.toInt() is 0.
        if (!deg.isFinite()) return "–"
        val normalised = ((deg % 360) + 360) % 360
        val slot = ((normalised / 22.5 + 0.5).toInt()) % 16
        return L.s(COMPASS_POINTS[slot])
    }

    /** (Upper bound, label) pairs for a value split into bands; the first bound the value is below wins. */
    private fun banded(value: Double, missing: String, bands: List<Pair<Double, Int>>, topRes: Int): String {
        if (value.isNaN()) return missing
        return L.s(bands.firstOrNull { value < it.first }?.second ?: topRes)
    }

    /** UV index bands (WHO scale). */
    private val UV_BANDS = listOf(
        3.0 to R.string.d_uv_low,
        6.0 to R.string.d_uv_moderate,
        8.0 to R.string.d_uv_high,
        11.0 to R.string.d_uv_very_high,
    )

    fun uvLevel(uv: Double): String = banded(uv, "–", UV_BANDS, R.string.d_uv_extreme)

    private val UV_ADVICE_BANDS = listOf(
        3.0 to R.string.d_uv_advice_low,
        6.0 to R.string.d_uv_advice_moderate,
        8.0 to R.string.d_uv_advice_high,
    )

    fun uvAdvice(uv: Double): String = banded(uv, "", UV_ADVICE_BANDS, R.string.d_uv_advice_very_high)

    /** Visibility bands in metres. */
    private val VISIBILITY_BANDS = listOf(
        1000.0 to R.string.d_vis_fog_very_poor,
        4000.0 to R.string.d_vis_poor,
        10000.0 to R.string.d_vis_moderate,
        20000.0 to R.string.d_vis_good,
    )

    fun visibilityLevel(m: Double): String = banded(m, "–", VISIBILITY_BANDS, R.string.d_vis_excellent)

    /** One US AQI band: label, colour and advice. */
    data class AqiBand(val label: String, val color: Long, val advice: String)

    /** US AQI breakpoints: upper value, colour, label and advice resources. */
    private data class UsBand(val limit: Double, val color: Long, val labelRes: Int, val adviceRes: Int)

    private val US_AQI_BANDS = listOf(
        UsBand(50.0, 0xFF4CAF50, R.string.d_usaqi_good, R.string.d_usaqi_good_advice),
        UsBand(100.0, 0xFFFFC107, R.string.d_usaqi_moderate, R.string.d_usaqi_moderate_advice),
        UsBand(150.0, 0xFFFF9800, R.string.d_usaqi_sensitive, R.string.d_usaqi_sensitive_advice),
        UsBand(200.0, 0xFFF44336, R.string.d_usaqi_unhealthy, R.string.d_usaqi_unhealthy_advice),
        UsBand(300.0, 0xFF9C27B0, R.string.d_usaqi_very_unhealthy, R.string.d_usaqi_very_unhealthy_advice),
    )

    fun usAqi(v: Double): AqiBand {
        // NaN used to read as hazardous: every `v <= limit` test is false
        // for NaN, so it fell through to the top band. (Callers guard NaN
        // today; this keeps the function itself honest.)
        if (v.isNaN()) return AqiBand("–", 0xFF9E9E9E, "")
        val hit = US_AQI_BANDS.firstOrNull { v <= it.limit }
        return if (hit == null) {
            AqiBand(L.s(R.string.d_usaqi_hazardous), 0xFF7E0023, L.s(R.string.d_usaqi_hazardous_advice))
        } else {
            AqiBand(L.s(hit.labelRes), hit.color, L.s(hit.adviceRes))
        }
    }

    /** European AQI bands (upper bound, label). */
    private val EU_AQI_BANDS = listOf(
        20.0 to R.string.d_euaqi_good,
        40.0 to R.string.d_euaqi_fair,
        60.0 to R.string.d_euaqi_moderate,
        80.0 to R.string.d_euaqi_poor,
        100.0 to R.string.d_euaqi_very_poor,
    )

    fun euAqi(v: Double): String {
        // NaN used to read as "extremely poor" (same fall-through as usAqi).
        if (v.isNaN()) return "–"
        return L.s(EU_AQI_BANDS.firstOrNull { v <= it.first }?.second ?: R.string.d_euaqi_extremely_poor)
    }

    /** Pollen grains/m³ → (label, fill fraction of the bar). */
    private val POLLEN_BANDS = listOf(
        1.0 to (R.string.d_pollen_none to 0f),
        20.0 to (R.string.d_pollen_low to 0.25f),
        50.0 to (R.string.d_pollen_moderate to 0.5f),
        200.0 to (R.string.d_pollen_high to 0.75f),
    )

    fun pollenLevel(v: Double): Pair<String, Float> {
        // NaN used to read as "very high" with a full bar: every `v < bound`
        // test is false for NaN, so it fell through to the top band.
        if (v.isNaN()) return "–" to 0f
        val (res, fill) = POLLEN_BANDS.firstOrNull { v < it.first }?.second
            ?: (R.string.d_pollen_very_high to 1f)
        return L.s(res) to fill
    }

    // ---- Moon phase

    /** Phase, illumination and timing for one moment. */
    data class MoonInfo(val phase: Double, val illumination: Double, val name: String, val daysToFull: Double, val daysToNew: Double)

    /** Days from [phase] until the cycle reaches [target] (0..1), wrapping around. */
    private fun daysUntil(phase: Double, target: Double): Double = ((target - phase + 1) % 1) * SYNODIC

    /** Length of one lunation in days. */
    private const val SYNODIC = 29.530588853

    /** Moon phase at [epochSec] (now by default), from [Astro]'s Meeus computation. */
    fun moon(epochSec: Long = Instant.now().epochSecond): MoonInfo {
        val m = Astro.moonState(epochSec)
        return MoonInfo(m.phase, m.illumination, m.name, daysUntil(m.phase, 0.5), daysUntil(m.phase, 0.0))
    }
}
