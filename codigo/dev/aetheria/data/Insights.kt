package dev.aetheria.data

import java.time.Instant
import kotlin.math.atan
import dev.aetheria.L
import java.time.LocalDate
import kotlin.math.pow
import dev.aetheria.R
import java.time.ZoneId
import kotlin.math.sqrt
import kotlin.math.abs

private fun Double.present() = !isNaN()
private fun List<Double>.maxValid() = filter { it.present() }.maxOrNull() ?: Double.NaN
private fun List<Double>.minValid() = filter { it.present() }.minOrNull() ?: Double.NaN
private fun List<Double>.sumValid() = filter { it.present() }.sum()
private fun List<Double>.avgValid() = filter { it.present() }.takeIf { it.isNotEmpty() }?.average() ?: Double.NaN

/** Indices derived from the weather: all inputs metric (°C, %, km/h, hPa, mm). */
object Indices {
    /** A step on a qualitative scale: [level] 0 is best/lowest, [color] is ARGB. */
    data class Band(val label: String, val level: Int, val color: Long, val text: String)

    private const val MAROON = 0xFF7E0023
    private const val PURPLE = 0xFF9C27B0
    private const val RED = 0xFFF44336
    private const val ORANGE = 0xFFFF9800
    private const val YELLOW = 0xFFFFC107
    private const val BLUE = 0xFF4A9EFF
    private const val TEAL = 0xFF35C7B0
    private const val GREEN = 0xFF4CAF50

    private fun unknownBand() = Band("–", -1, TEAL, "")

    // ---- wet bulb, cooling comfort

    /** Stull (2011) wet-bulb approximation: RH 5–99 %, T −20…50 °C. */
    fun wetBulb(t: Double, rh: Double): Double {
        if (t.isNaN() || rh.isNaN()) return Double.NaN
        val humidity = rh.coerceIn(5.0, 99.0)
        val root = sqrt(humidity + 8.313659)
        return t * atan(0.151977 * root) + atan(t + humidity) - atan(humidity - 1.676331) +
            0.00391838 * humidity.pow(1.5) * atan(0.023101 * humidity) - 4.686035
    }

    /** Cooling-comfort steps above the "cool day" special case: (upper wet-bulb, label, text, colour). */
    private val COOLING_STEPS = listOf(
        Triple(21.0, R.string.d_cool_good to R.string.d_cool_good_text, GREEN),
        Triple(24.0, R.string.d_cool_reduced to R.string.d_cool_reduced_text, YELLOW),
        Triple(27.0, R.string.d_cool_difficult to R.string.d_cool_difficult_text, ORANGE),
        Triple(31.0, R.string.d_cool_very_difficult to R.string.d_cool_very_difficult_text, RED),
    )

    val COOLING_EXPLAINER: String get() = L.s(R.string.d_cool_explainer) // shown under the cooling card

    /** How well sweat can cool the body, from the wet-bulb temperature. */
    fun coolingComfort(wetBulb: Double, temp: Double = Double.NaN): Band {
        if (wetBulb.isNaN()) return unknownBand()
        if (!temp.isNaN() && temp < 20 && wetBulb < 18) {
            return Band(L.s(R.string.d_cool_normal), 0, BLUE, L.s(R.string.d_cool_normal_text))
        }
        val step = COOLING_STEPS.indexOfFirst { wetBulb < it.first }
        if (step < 0) return Band(L.s(R.string.d_cool_critical), 5, MAROON, L.s(R.string.d_cool_critical_text))
        val (limit, texts, color) = COOLING_STEPS[step]
        val band = Band(L.s(texts.first), step + 1, color, L.s(texts.second))
        return band
    }

    // ---- humidity comfort

    /** Comfort from the dew point; [rh] (optional) keeps damp, cool air from being called "dry". */
    fun humidityComfort(dew: Double, rh: Double = Double.NaN): Band {
        if (dew.isNaN()) return unknownBand()
        // Damp, cool air is "comfortable", not "dry".
        if (dew < 10 && !rh.isNaN() && rh >= 55) {
            return Band(L.s(R.string.d_humid_comfortable), 1, TEAL, L.s(R.string.d_humid_comfortable_damp_text))
        }
        val step = HUMIDITY_STEPS.indexOfFirst { dew < it.limit }
        if (step < 0) return Band(L.s(R.string.d_humid_oppressive), 5, RED, L.s(R.string.d_humid_oppressive_text))
        val hit = HUMIDITY_STEPS[step]
        return Band(L.s(hit.labelRes), step, hit.color, L.s(hit.textRes))
    }

    /** Dew-point comfort steps: (upper dew point, label, text, colour). */
    private val HUMIDITY_STEPS = listOf(
        Quad(10.0, R.string.d_humid_dry, R.string.d_humid_dry_text, BLUE),
        Quad(15.0, R.string.d_humid_comfortable, R.string.d_humid_comfortable_text, TEAL),
        Quad(18.0, R.string.d_humid_noticeable, R.string.d_humid_noticeable_text, GREEN),
        Quad(21.0, R.string.d_humid_sticky, R.string.d_humid_sticky_text, YELLOW),
        Quad(24.0, R.string.d_humid_muggy, R.string.d_humid_muggy_text, ORANGE),
    )

    // ---- fire weather

    /** Fosberg Fire Weather Index (0–100) from °C, %RH, km/h. Ignores fuel dryness and recent rain. */
    fun fosberg(tempC: Double, rh: Double, windKmh: Double): Double {
        if (tempC.isNaN() || rh.isNaN() || windKmh.isNaN()) return Double.NaN
        val tempF = tempC * 9 / 5 + 32
        val humidity = rh.coerceIn(0.0, 100.0)
        val windMph = windKmh * 0.621371
        // Equilibrium moisture content of fine fuel, % (three humidity regimes).
        val moisture = when {
            humidity < 10 -> 0.03229 + 0.281073 * humidity - 0.000578 * humidity * tempF
            humidity <= 50 -> 2.22749 + 0.160107 * humidity - 0.01478 * tempF
            else -> 21.0606 + 0.005565 * humidity * humidity - 0.00035 * humidity * tempF - 0.483199 * humidity
        }.coerceAtLeast(0.0)
        val ratio = (moisture / 30).coerceAtMost(1.0)
        val drying = 1 - 2 * ratio + 1.5 * ratio * ratio - 0.5 * ratio * ratio * ratio
        return (drying * sqrt(1 + windMph * windMph) / 0.3002).coerceIn(0.0, 100.0)
    }

    /** The hourly index, damped while it rains or snow covers the ground. */
    fun fireIndex(h: Hour): Double {
        val value = fosberg(h.temp, h.humidity, h.windSpeed)
        val damped = when {
            value.isNaN() -> value
            !h.snowDepth.isNaN() && h.snowDepth > 0.02 -> minOf(value, 5.0)
            !h.precip.isNaN() && h.precip >= 0.5 -> value * 0.4
            else -> value
        }
        return damped
    }

    private val FIRE_STEPS = listOf(
        Triple(15.0, R.string.d_fire_low to R.string.d_fire_low_text, GREEN),
        Triple(30.0, R.string.d_fire_moderate to R.string.d_fire_moderate_text, YELLOW),
        Triple(50.0, R.string.d_fire_high to R.string.d_fire_high_text, ORANGE),
        Triple(75.0, R.string.d_fire_very_high to R.string.d_fire_very_high_text, RED),
    )

    val FIRE_EXPLAINER: String get() = L.s(R.string.d_fire_explainer) // shown under the fire card

    fun fireBand(v: Double): Band {
        if (v.isNaN()) return unknownBand()
        val step = FIRE_STEPS.indexOfFirst { v < it.first }
        if (step < 0) return Band(L.s(R.string.d_fire_extreme), 4, MAROON, L.s(R.string.d_fire_extreme_text))
        val (limit, texts, color) = FIRE_STEPS[step]
        return Band(L.s(texts.first), step, color, L.s(texts.second))
    }

    // ---- ultraviolet

    /** The UV window on one day. */
    data class UvWindow(val start: Long, val end: Long, val peakTime: Long, val peak: Double)

    /** The hours on [date] when UV ≥ [threshold]; null when it never gets there. */
    fun uvWindow(f: Forecast, date: LocalDate, threshold: Double = 3.0): UvWindow? {
        val hours = uvHours(f, date)
        if (hours.isEmpty()) return null
        val peak = hours.maxBy { it.uv }
        return windowOf(hours, threshold, peak)
    }

    /** The day's hours with a UV reading. */
    private fun uvHours(f: Forecast, date: LocalDate): List<Hour> =
        f.hourlyAll.filter {
            Instant.ofEpochSecond(it.time).atZone(f.zone).toLocalDate() == date && it.uv.present()
        }

    /** The window from the hours above [threshold], with [peak] for the peak time/value. */
    private fun windowOf(hours: List<Hour>, threshold: Double, peak: Hour): UvWindow {
        val above = hours.filter { it.uv >= threshold }
        return if (above.isEmpty()) UvWindow(0, 0, peak.time, peak.uv)
        else UvWindow(above.first().time, above.last().time + 3600, peak.time, peak.uv)
    }

    // ---- air quality (WHO)

    /** One pollutant against its WHO guideline limit. */
    data class Pollutant(val name: String, val key: String, val value: Double, val limit: Double, val about: String)

    private data class PollutantSpec(val name: String, val key: String, val value: Double, val limit: Double, val aboutRes: Int)

    fun pollutants(a: AirQuality): List<Pollutant> =
        listOf(
            PollutantSpec("PM2.5", "pm25", a.pm25, 15.0, R.string.d_pollutant_pm25_about),
            PollutantSpec("PM10", "pm10", a.pm10, 45.0, R.string.d_pollutant_pm10_about),
            PollutantSpec(L.s(R.string.d_pollutant_o3), "o3", a.o3, 100.0, R.string.d_pollutant_o3_about),
            PollutantSpec("NO₂", "no2", a.no2, 25.0, R.string.d_pollutant_no2_about),
            PollutantSpec("SO₂", "so2", a.so2, 40.0, R.string.d_pollutant_so2_about),
            PollutantSpec("CO", "co", a.co, 4000.0, R.string.d_pollutant_co_about),
        ).map { Pollutant(it.name, it.key, it.value, it.limit, L.s(it.aboutRes)) }

    /** WHO 2021 guideline comparison, 24 h / 8 h guideline values. */
    fun whoStatus(v: Double, limit: Double): Band {
        if (v.isNaN()) return unknownBand()
        val ratio = v / limit
        val step = WHO_STEPS.indexOfFirst { ratio < it.first }
        if (step < 0) return Band(L.s(R.string.d_who_well_above_limit), 3, RED, "")
        val (upper, labelRes, color) = WHO_STEPS[step]
        return Band(L.s(labelRes), step, color, "")
    }

    /** WHO 2021 guideline steps: (upper ratio to the guideline, label, colour). */
    private val WHO_STEPS = listOf(
        Triple(0.5, R.string.d_who_well_below_limit, GREEN),
        Triple(1.0, R.string.d_who_near_limit, YELLOW),
        Triple(2.0, R.string.d_who_above_limit, ORANGE),
    )

    /** EU AQI bands: (upper value, label, text, colour). */
    private val EU_AQI_STEPS = listOf(
        Quad(20.0, R.string.d_euaqib_good, R.string.d_euaqib_good_text, 0xFF50F0E6),
        Quad(40.0, R.string.d_euaqib_fair, R.string.d_euaqib_fair_text, 0xFF50CCAA),
        Quad(60.0, R.string.d_euaqib_moderate, R.string.d_euaqib_moderate_text, 0xFFF0E641),
        Quad(80.0, R.string.d_euaqib_poor, R.string.d_euaqib_poor_text, 0xFFFF5050),
        Quad(100.0, R.string.d_euaqib_very_poor, R.string.d_euaqib_very_poor_text, 0xFF960032),
    )

    private data class Quad(val limit: Double, val labelRes: Int, val textRes: Int, val color: Long)

    fun euAqiBand(v: Double): Band {
        if (v.isNaN()) return unknownBand()
        val step = EU_AQI_STEPS.indexOfFirst { v <= it.limit }
        if (step < 0) return Band(L.s(R.string.d_euaqib_extremely_poor), 5, 0xFF7D2181, L.s(R.string.d_euaqib_extremely_poor_text))
        val hit = EU_AQI_STEPS[step]
        return Band(L.s(hit.labelRes), step, hit.color, L.s(hit.textRes))
    }

    private val US_AQI_STEPS = listOf(
        Quad(50.0, R.string.d_usaqib_good, R.string.d_usaqib_good_text, GREEN),
        Quad(100.0, R.string.d_usaqib_moderate, R.string.d_usaqib_moderate_text, YELLOW),
        Quad(150.0, R.string.d_usaqib_unhealthy_for_sensitive_groups, R.string.d_usaqib_unhealthy_for_sensitive_groups_text, ORANGE),
        Quad(200.0, R.string.d_usaqib_unhealthy, R.string.d_usaqib_unhealthy_text, RED),
        Quad(300.0, R.string.d_usaqib_very_unhealthy, R.string.d_usaqib_very_unhealthy_text, PURPLE),
    )

    fun usAqiBand(v: Double): Band {
        if (v.isNaN()) return unknownBand()
        val step = US_AQI_STEPS.indexOfFirst { v <= it.limit }
        if (step < 0) return Band(L.s(R.string.d_usaqib_hazardous), 5, MAROON, L.s(R.string.d_usaqib_hazardous_text))
        val hit = US_AQI_STEPS[step]
        return Band(L.s(hit.labelRes), step, hit.color, L.s(hit.textRes))
    }

    // ---- clouds, visibility

    /** A sentence about the cloud cover now and where it is heading. */
    fun cloudGuidance(cover: Double, f: Forecast): String {
        if (cover.isNaN()) return ""
        val trend = cloudTrend(f, cover)
        val base = cloudBase(cover, f.current.isDay)
        val guidance = if (trend.isEmpty()) base else "$base $trend"
        return guidance
    }

    /** How the cloud cover is changing over the next hours: "" or a trend phrase. */
    private fun cloudTrend(f: Forecast, cover: Double): String {
        val later = f.upcoming.take(12).map { it.cloudCover }.drop(4).avgValid()
        if (later.isNaN()) return ""
        if (later < cover - 25) return L.s(R.string.d_cloud_clearing)
        if (later > cover + 25) return L.s(R.string.d_cloud_building)
        return ""
    }

    /** The base phrase for the current cover, day or night. */
    private fun cloudBase(cover: Double, isDay: Boolean): String = when {
        cover < 12 -> if (isDay) L.s(R.string.d_cloud_full_sun) else L.s(R.string.d_cloud_clear_night)
        cover < 37 -> if (isDay) L.s(R.string.d_cloud_mostly_sunny) else L.s(R.string.d_cloud_mostly_clear_night)
        cover < 62 -> L.s(R.string.d_cloud_mixed)
        cover < 87 -> if (isDay) L.s(R.string.d_cloud_mostly_grey) else L.s(R.string.d_cloud_mostly_cloudy_night)
        else -> L.s(R.string.d_cloud_overcast)
    }

    /** Visibility bands, worst first: (upper metres, label, text, colour). */
    private val VISIBILITY_STEPS = listOf(
        Quad(200.0, R.string.d_visr_dense_fog, R.string.d_visr_dense_fog_text, RED),
        Quad(1000.0, R.string.d_visr_fog, R.string.d_visr_fog_text, ORANGE),
        Quad(4000.0, R.string.d_visr_poor, R.string.d_visr_poor_text, YELLOW),
        Quad(10000.0, R.string.d_visr_moderate, R.string.d_visr_moderate_text, TEAL),
        Quad(20000.0, R.string.d_visr_good, R.string.d_visr_good_text, GREEN),
    )

    fun visibilityRating(m: Double): Band {
        if (m.isNaN()) return unknownBand()
        val step = VISIBILITY_STEPS.indexOfFirst { m < it.limit }
        if (step < 0) return Band(L.s(R.string.d_visr_excellent), 0, BLUE, L.s(R.string.d_visr_excellent_text))
        val hit = VISIBILITY_STEPS[step]
        // Levels run 5 (worst) down to 1; the best band above is level 0.
        val band = Band(L.s(hit.labelRes), 5 - step, hit.color, L.s(hit.textRes))
        return band
    }
} // Indices

/** Plain-language comparisons and summaries of the forecast. */
object Insights {
    private fun date(f: Forecast, epoch: Long): LocalDate = Instant.ofEpochSecond(epoch).atZone(f.zone).toLocalDate()

    private fun pick(options: List<String>, seed: LocalDate): String =
        options[Math.floorMod(seed.toEpochDay(), options.size.toLong()).toInt()]

    /**
     * Comparison phrases, as a flat table. Index = (today ? 12 : 0) + band * 3 + direction,
     * where band is 0 same / 1 a little / 2 a few degrees / 3 much, and direction is
     * 0 warmer / 1 cooler / 2 colder. Each entry holds three wording variants; one is
     * picked by the day, so the text varies without repeating. For "same" the
     * direction makes no difference, so the three entries repeat.
     */
    private val CMP_TABLE: List<List<Int>> = run {
        fun r3(a: Int, b: Int, c: Int) = listOf(a, b, c)
        val yday = listOf(
            r3(R.string.d_cmp_yday_same_1, R.string.d_cmp_yday_same_2, R.string.d_cmp_yday_same_3),
            r3(R.string.d_cmp_yday_same_1, R.string.d_cmp_yday_same_2, R.string.d_cmp_yday_same_3),
            r3(R.string.d_cmp_yday_same_1, R.string.d_cmp_yday_same_2, R.string.d_cmp_yday_same_3),
            r3(R.string.d_cmp_yday_little_warmer_1, R.string.d_cmp_yday_little_warmer_2, R.string.d_cmp_yday_little_warmer_3),
            r3(R.string.d_cmp_yday_little_cooler_1, R.string.d_cmp_yday_little_cooler_2, R.string.d_cmp_yday_little_cooler_3),
            r3(R.string.d_cmp_yday_little_colder_1, R.string.d_cmp_yday_little_colder_2, R.string.d_cmp_yday_little_colder_3),
            r3(R.string.d_cmp_yday_few_warmer_1, R.string.d_cmp_yday_few_warmer_2, R.string.d_cmp_yday_few_warmer_3),
            r3(R.string.d_cmp_yday_few_cooler_1, R.string.d_cmp_yday_few_cooler_2, R.string.d_cmp_yday_few_cooler_3),
            r3(R.string.d_cmp_yday_few_colder_1, R.string.d_cmp_yday_few_colder_2, R.string.d_cmp_yday_few_colder_3),
            r3(R.string.d_cmp_yday_much_warmer_1, R.string.d_cmp_yday_much_warmer_2, R.string.d_cmp_yday_much_warmer_3),
            r3(R.string.d_cmp_yday_much_cooler_1, R.string.d_cmp_yday_much_cooler_2, R.string.d_cmp_yday_much_cooler_3),
            r3(R.string.d_cmp_yday_much_colder_1, R.string.d_cmp_yday_much_colder_2, R.string.d_cmp_yday_much_colder_3),
        )
        val today = listOf(
            r3(R.string.d_cmp_today_same_1, R.string.d_cmp_today_same_2, R.string.d_cmp_today_same_3),
            r3(R.string.d_cmp_today_same_1, R.string.d_cmp_today_same_2, R.string.d_cmp_today_same_3),
            r3(R.string.d_cmp_today_same_1, R.string.d_cmp_today_same_2, R.string.d_cmp_today_same_3),
            r3(R.string.d_cmp_today_little_warmer_1, R.string.d_cmp_today_little_warmer_2, R.string.d_cmp_today_little_warmer_3),
            r3(R.string.d_cmp_today_little_cooler_1, R.string.d_cmp_today_little_cooler_2, R.string.d_cmp_today_little_cooler_3),
            r3(R.string.d_cmp_today_little_colder_1, R.string.d_cmp_today_little_colder_2, R.string.d_cmp_today_little_colder_3),
            r3(R.string.d_cmp_today_few_warmer_1, R.string.d_cmp_today_few_warmer_2, R.string.d_cmp_today_few_warmer_3),
            r3(R.string.d_cmp_today_few_cooler_1, R.string.d_cmp_today_few_cooler_2, R.string.d_cmp_today_few_cooler_3),
            r3(R.string.d_cmp_today_few_colder_1, R.string.d_cmp_today_few_colder_2, R.string.d_cmp_today_few_colder_3),
            r3(R.string.d_cmp_today_much_warmer_1, R.string.d_cmp_today_much_warmer_2, R.string.d_cmp_today_much_warmer_3),
            r3(R.string.d_cmp_today_much_cooler_1, R.string.d_cmp_today_much_cooler_2, R.string.d_cmp_today_much_cooler_3),
            r3(R.string.d_cmp_today_much_colder_1, R.string.d_cmp_today_much_colder_2, R.string.d_cmp_today_much_colder_3),
        )
        yday + today
    }

    /** [today]: compare against today (else yesterday). */
    private fun phrase(diff: Double, today: Boolean, seed: LocalDate): String {
        val magnitude = abs(diff)
        val band = when {
            magnitude < 1.0 -> 0
            magnitude < 3.0 -> 1
            magnitude < 6.0 -> 2
            else -> 3
        }
        // 0 = warmer; cooler/colder alternate by day for variety.
        val direction = if (diff > 0) 0 else 1 + abs(seed.dayOfYear) % 2
        val index = (if (today) 12 else 0) + band * 3 + direction
        val text = pick(CMP_TABLE[index].map { L.s(it) }, seed)
        return text
    }

    /** Yesterday's high: from the daily summary, else the max hourly temperature. */
    private fun yesterdayMax(f: Forecast): Double {
        f.yesterday?.max?.takeIf { it.present() }?.let { return it }
        val today = f.today?.date ?: return Double.NaN
        return f.hourlyAll.filter { date(f, it.time) == today.minusDays(1) }.map { it.temp }.maxValid()
    }

    /** "A few degrees warmer than yesterday": today's high vs yesterday's high. Null without data. */
    fun compareYesterday(f: Forecast): String? {
        val today = f.today ?: return null
        val yesterday = yesterdayMax(f)
        if (yesterday.isNaN() || today.max.isNaN()) return null
        return phrase(today.max - yesterday, false, today.date)
    }

    /** "Much colder than today": tomorrow's high vs today's high. Null without data. */
    fun compareTomorrow(f: Forecast): String? {
        val today = f.today ?: return null
        val tomorrow = f.daily.getOrNull(1) ?: return null
        if (today.max.isNaN() || tomorrow.max.isNaN()) return null
        return phrase(tomorrow.max - today.max, true, tomorrow.date)
    }

    /** Today's rain, split at the current time. */
    data class PrecipToday(
        /** One of: none so far, fell earlier, falling now. */
        val headline: String,
        /** Detail like "2.4 mm more expected this evening", unit-agnostic (caller formats amounts). */
        val laterText: String,
        val total: Double,
        /** mm fallen since midnight, per the model. */
        val soFar: Double,
        /** mm still expected before midnight. */
        val later: Double,
        /** Fresh snow, cm. */
        val snowLater: Double,
        val snowSoFar: Double,
    )

    /** Today's accumulation, split at the current time.
     * M11-A (2026-12-10): o corte passado/futuro era f.current.time — a
     * hora corrente do modelo (até ~1 h velha; com cache desatualizado,
     * dias). Com ela, chuva já caída contava como "ainda esperada" e o
     * nowcast procurava o passo de 15 min junto à hora do modelo, não
     * junto a agora. Mesma família DT de WeatherApi.readDaily e de
     * Seeing.forecast: "agora" é o relógio do aparelho. */
    fun precipitationToday(f: Forecast): PrecipToday {
        val nowSec = System.currentTimeMillis() / 1000
        val today = f.today?.date ?: date(f, nowSec)
        val todayHours = f.hourlyAll.filter { date(f, it.time) == today }
        // An hourly value is the amount during the preceding hour.
        val past = todayHours.filter { it.time <= nowSec }
        val future = todayHours.filter { it.time > nowSec }
        val soFar = past.map { it.precip }.sumValid()
        val later = future.map { it.precip }.sumValid()
        val snowSoFar = past.map { it.snowfall }.sumValid()
        val snowLater = future.map { it.snowfall }.sumValid()
        val nowPrecip = maxOf(
            f.current.precipitation.takeIf { it.present() } ?: 0.0,
            f.minutely.firstOrNull { it.time >= nowSec - 900 }?.precip?.takeIf { it.present() } ?: 0.0,
        )
        val skyNow = WeatherInfo.sky(f.current.code)
        val wetSky = skyNow == Sky.RAIN || skyNow == Sky.DRIZZLE || skyNow == Sky.SNOW ||
            skyNow == Sky.THUNDER || skyNow == Sky.FREEZING
        val falling = nowPrecip >= 0.05 || (wetSky && nowPrecip > 0)
        val headline = precipHeadline(falling, skyNow, soFar)
        val wetLater = future.filter { it.precip.present() && it.precip >= 0.1 }
        val laterText = precipLaterText(wetLater, soFar, falling, f)
        return PrecipToday(
            headline = headline,
            laterText = laterText,
            total = soFar + later,
            soFar = soFar,
            later = later,
            snowLater = snowLater,
            snowSoFar = snowSoFar,
        )
    }

    /** The headline for today's rain: falling now, fell earlier, or none so far. */
    private fun precipHeadline(falling: Boolean, skyNow: Sky, soFar: Double): String = when {
        falling -> if (skyNow == Sky.SNOW) L.s(R.string.d_prec_snowing_now) else L.s(R.string.d_prec_falling_now)
        soFar >= 0.05 -> L.s(R.string.d_prec_fell_earlier)
        else -> L.s(R.string.d_prec_none_so_far)
    }

    /** The "more expected" detail line, or the drying-out/staying-dry line. */
    private fun precipLaterText(wetLater: List<Hour>, soFar: Double, falling: Boolean, f: Forecast): String = when {
        wetLater.isEmpty() -> if (soFar >= 0.05 || falling) L.s(R.string.d_prec_drying_out) else L.s(R.string.d_prec_staying_dry)
        else -> moreExpectedText(wetLater.first().time, f)
    }

    /** "More rain expected this evening/morning/...", from the first wet hour. */
    private fun moreExpectedText(firstWetTime: Long, f: Forecast): String {
        val hour = Instant.ofEpochSecond(firstWetTime - 3600).atZone(f.zone).hour
        return L.s(when (hour) {
            in 0..5 -> R.string.d_prec_more_overnight
            in 6..11 -> R.string.d_prec_more_morning
            in 12..17 -> R.string.d_prec_more_afternoon
            else -> R.string.d_prec_more_evening
        })
    }

    /** Rain, snow and ice amounts over a set of hours. */
    data class PrecipTypes(val rainMm: Double, val snowCm: Double, val iceMm: Double) {
        val any get() = listOf(rainMm, snowCm, iceMm).any { it >= 0.1 }
    }

    /** Rain (rain + showers) vs snow vs freezing rain/drizzle over the given [hours]. */
    fun precipTypes(hours: List<Hour>): PrecipTypes {
        var rain = 0.0
        var snow = 0.0
        var ice = 0.0
        for (h in hours) {
            val freezing = h.code in listOf(56, 57, 66, 67)
            val liquid = (if (h.rain.present()) h.rain else 0.0) + (if (h.showers.present()) h.showers else 0.0)
            val liquidOrTotal = if (h.rain.isNaN() && h.showers.isNaN()) {
                // Model without the split: attribute by weather code.
                val total = if (h.precip.present()) h.precip else 0.0
                if (WeatherInfo.sky(h.code) == Sky.SNOW) {
                    // Estimate from the water total only when the model
                    // gives no snowfall: otherwise the snowfall added
                    // below already counts the same snow and it would be
                    // counted twice.
                    if (!h.snowfall.present()) snow += total * 0.7
                    0.0
                } else {
                    total
                }
            } else {
                liquid
            }
            if (freezing) ice += liquidOrTotal else rain += liquidOrTotal
            if (h.snowfall.present()) snow += h.snowfall
        }
        val types = PrecipTypes(rainMm = rain, snowCm = snow, iceMm = ice)
        return types
    }

    /** The week's rain: total, wet days, and the wettest day. */
    data class WeekRain(val total: Double, val wetDays: Int, val wettest: Day?)

    /** Rain over the next 7 days. */
    fun weekRain(f: Forecast): WeekRain {
        val week = f.daily.take(7)
        val total = week.map { it.precipSum }.sumValid()
        val wet = week.filter { it.precipSum.present() && it.precipSum >= 1.0 }
        val result = WeekRain(total, wet.size, wet.maxByOrNull { it.precipSum })
        return result
    }

    /** What to say about the rain in the next hours. */
    fun precipGuidance(f: Forecast): String {
        val next6 = f.upcoming.take(6)
        val prob = next6.map { it.precipProb }.maxValid()
        val amount = next6.map { it.precip }.sumValid()
        val types = precipTypes(f.upcoming.take(12))
        return guidanceFor(types, amount, prob)
    }

    /** The guidance phrase for the next hours' precipitation. */
    private fun guidanceFor(types: PrecipTypes, amount: Double, prob: Double): String = when {
        types.iceMm >= 0.2 -> L.s(R.string.d_precg_freezing)
        types.snowCm >= 2 -> L.s(R.string.d_precg_snow)
        amount >= 10 -> L.s(R.string.d_precg_heavy)
        amount >= 2 || (prob.present() && prob >= 60) -> L.s(R.string.d_precg_umbrella)
        prob.present() && prob >= 30 -> L.s(R.string.d_precg_shower)
        else -> L.s(R.string.d_precg_none)
    }

    // ---- humidity by part of day

    /** "Sticky afternoon" + sentence, from the stickiest part of [date]. */
    fun humidityDay(f: Forecast, date: LocalDate): Pair<String, String>? {
        val hours = f.hourlyAll.filter { date(f, it.time) == date && it.dewPoint.present() }
            .takeIf { it.isNotEmpty() } ?: return null
        val byPart = hours.groupBy { dayPart(it, f) }
        fun bandOf(values: List<Hour>): Indices.Band {
            val stickiest = values.maxBy { it.dewPoint }
            return Indices.humidityComfort(stickiest.dewPoint, values.map { it.humidity }.avgValid())
        }
        val bands = byPart.mapValues { (_, values) -> bandOf(values) }
        val worstEntry = bands.maxByOrNull { it.value.level } ?: return null
        val band = worstEntry.value
        val best = bands.values.minBy { it.level }
        return humiditySummary(worstEntry.key, band, best)
    }

    /** The part of day an hour belongs to: morning/afternoon/evening/night. Internal key, not shown. */
    private fun dayPart(h: Hour, f: Forecast): String = when (Instant.ofEpochSecond(h.time).atZone(f.zone).hour) {
        in 6..11 -> "morning"
        in 12..17 -> "afternoon"
        in 18..23 -> "evening"
        else -> "night"
    }

    /** The humidity-day summary for the worst part of day, given the best band too. */
    private fun humiditySummary(worst: String, band: Indices.Band, best: Indices.Band): Pair<String, String> = when {
        band.level <= 0 -> L.s(R.string.d_humday_dry) to L.s(R.string.d_humday_dry_text)
        band.level <= 1 -> L.s(R.string.d_humday_comfortable) to L.s(R.string.d_humday_comfortable_text)
        best.level == band.level -> L.s(R.string.d_humday_all_day, band.label) to band.text
        else -> L.s(partRes(worst), band.label) to L.s(R.string.d_humday_other_times, band.text, best.label)
    }

    /** The string resource for a part-of-day key. */
    private fun partRes(part: String): Int = when (part) {
        "morning" -> R.string.d_humday_morning
        "afternoon" -> R.string.d_humday_afternoon
        "evening" -> R.string.d_humday_evening
        else -> R.string.d_humday_night
    }

    // ---- stargazing tonight

    /** How good tonight is for stargazing. */
    data class Stargazing(
        val score: Int,
        val level: Int,
        val rating: String,
        val sentence: String,
        val cloud: Double,
        val moonIllumination: Double,
        /** How much of the dark hours the moon is up. */
        val moonUp: Double,
        val darkEnd: Long,
        val darkStart: Long,
        val best: Long, // best hour to look up, or 0
    )

    /**
     * The local date whose night [nowSec] belongs to: before first light it is
     * still the previous evening's night.
     */
    private fun nightDate(f: Forecast, nowSec: Long): LocalDate {
        val today = date(f, nowSec)
        val todaySun = Astro.sunDay(today, f.latitude, if (f.longitude.present()) f.longitude else 0.0, f.zone)
        return if (todaySun.firstLight != 0L && nowSec < todaySun.firstLight) today.minusDays(1) else today
    }

    fun stargazing(f: Forecast): Stargazing? {
        val lat = f.latitude
        val lon = if (f.longitude.present()) f.longitude else 0.0
        if (lat.isNaN()) return null
        // M11-A (2026-12-10): era f.current.time — a hora corrente do
        // modelo (até ~1 h velha; com cache desatualizado, dias). Com ela,
        // "esta noite" podia ser a noite passada: nightDate caía no dia
        // anterior, o `now > end` não descartava a noite terminada e as
        // horas da noite incluíam horas já passadas. Mesma família DT de
        // Seeing.forecast (que já usa o relógio do aparelho).
        val now = System.currentTimeMillis() / 1000
        val night = nightDate(f, now)
        val eveSun = Astro.sunDay(night, lat, lon, f.zone)
        if (eveSun.polarDay) return null
        val mornSun = Astro.sunDay(night.plusDays(1), lat, lon, f.zone)
        val zone: ZoneId = f.zone
        val start = eveSun.astroDusk.takeIf { it != 0L } ?: eveSun.nauticalDusk.takeIf { it != 0L }
            ?: eveSun.lastLight.takeIf { it != 0L } ?: eveSun.sunset.takeIf { it != 0L }?.plus(3600)
            ?: night.atTime(21, 0).atZone(zone).toEpochSecond()
        val end = mornSun.astroDawn.takeIf { it != 0L && it > start } ?: mornSun.nauticalDawn.takeIf { it != 0L && it > start }
            ?: mornSun.firstLight.takeIf { it != 0L && it > start } ?: mornSun.sunrise.takeIf { it != 0L && it > start }?.minus(3600)
            ?: night.plusDays(1).atTime(5, 0).atZone(zone).toEpochSecond()
        // The dark window is over: before first light the night still maps
        // to yesterday, so without this the rating would describe a
        // finished night (best hour and dark end in the past) until dawn.
        if (now > end) return null
        val hours = nightHours(f, start, end, now)
        if (hours.isEmpty()) return null
        val cloud = hours.map { it.cloudCover }.avgValid()
        val moon = Astro.moonState(start + (end - start) / 2, lat, lon)
        val moonAlts = hours.map { it.time to Astro.moonState(it.time, lat, lon).altitude }
        val moonUp = moonAlts.count { it.second > 0 }.toDouble() / moonAlts.size
        val fogFrac = hours.count { WeatherInfo.sky(it.code) == Sky.FOG }.toDouble() / hours.size
        // A foggy hour blocks the sky as fully as 100% cloud. The old flat
        // −15 scored a clear-but-foggy night 85 ("Excelente") while the
        // sentence said fog hides most of the sky; counting the foggy hour
        // as 100% cloud keeps the score honest without double-counting
        // that hour's own cloud cover.
        val effCloud = hours.map { if (WeatherInfo.sky(it.code) == Sky.FOG) 100.0 else it.cloudCover }.avgValid()
        val cover = if (effCloud.isNaN()) 50.0 else effCloud
        val score = (100 - cover * 0.85 - moon.illumination * moonUp * 35)
            .coerceIn(0.0, 100.0).toInt()
        val (rating, level) = starRating(score)
        val best = bestStarHour(hours, moonAlts, moon.illumination)
        val moonBright = moon.illumination * moonUp
        // Whether the Milky Way core is up tonight: the dark-sky sentence must not
        // promise it when there is no window (see a3bug_star_*_no_mw).
        val mwVisible = Astro.milkyWay(night, lat, lon, f.zone).visible
        val sky = skyLevel(cover)
        // The fog sentence says fog "will hide most of the sky": only use it
        // when fog covers most of the night, matching the proportional score.
        val sentence = L.s(starSentence(fogFrac >= 0.5, cover, moonBright, mwVisible, sky, moon, moonUp))
        return Stargazing(
            score = score,
            level = level,
            rating = rating,
            sentence = sentence,
            cloud = cloud,
            moonIllumination = moon.illumination,
            moonUp = moonUp,
            darkEnd = end,
            darkStart = start,
            best = best,
        )
    }

    /** The forecast hours inside the dark window, preferring hours from now on. */
    // Hours start on the hour (Open-Meteo `time` is the start of the hour),
    // so the window is [start, end): the old `end + 3599` also pulled in the
    // first hour after dawn, dragging the cloud average with daylight data.
    private fun nightHours(f: Forecast, start: Long, end: Long, now: Long): List<Hour> =
        f.hourlyAll.filter { it.time in start until end && it.time >= now - 3600 }
            .ifEmpty { f.hourlyAll.filter { it.time in start until end } }

    /** Stargazing rating steps: (minimum score, label). */
    private val STAR_RATINGS = listOf(
        75 to R.string.d_star_excellent,
        55 to R.string.d_star_good,
        35 to R.string.d_star_fair,
    )

    /** The rating and level for a [score]: excellent/good/fair/poor. */
    private fun starRating(score: Int): Pair<String, Int> {
        val step = STAR_RATINGS.indexOfFirst { score >= it.first }
        if (step < 0) return L.s(R.string.d_star_poor) to 3
        return L.s(STAR_RATINGS[step].second) to step
    }

    /** The best hour to look up: the hour with the best per-hour score, using
     * the same weights as the nightly score (cloud 0.85, moon 35, a foggy hour
     * counts as 100% cloud). The old 1.0/30 mix could pick a moonlit clear
     * hour over a darker cloudier one with the better per-hour score. */
    private fun bestStarHour(hours: List<Hour>, moonAlts: List<Pair<Long, Double>>, illumination: Double): Long =
        hours.minByOrNull { h ->
            val alt = moonAlts.firstOrNull { it.first == h.time }?.second ?: 0.0
            val cover = if (WeatherInfo.sky(h.code) == Sky.FOG) 100.0
                else if (h.cloudCover.present()) h.cloudCover else 50.0
            cover * 0.85 + (if (alt > 0) illumination * 35 else 0.0)
        }?.time ?: 0L

    /** 0 = clear, 1 = mostly clear, 2 = patchy cloud (thicker cloud has its own sentence). */
    private fun skyLevel(cover: Double): Int = when {
        cover < 15 -> 0
        cover < 40 -> 1
        else -> 2
    }

    /** The stargazing sentence resource for tonight's conditions. */
    private fun starSentence(
        fog: Boolean, cover: Double, moonBright: Double, mwVisible: Boolean,
        sky: Int, moon: Astro.MoonState, moonUp: Double,
    ): Int = when {
        fog -> R.string.d_star_fog
        cover >= 70 -> R.string.d_star_cloudy
        // Dark-sky variants: only promise the Milky Way when there is a window tonight.
        // d_star_patchy_dark never mentions the Milky Way, so it needs no variant.
        moonBright < 0.2 && cover < 40 -> if (mwVisible) {
            if (sky == 0) R.string.d_star_clear_dark else R.string.d_star_mostly_clear_dark
        } else {
            if (sky == 0) R.string.a3bug_star_clear_dark_no_mw else R.string.a3bug_star_mostly_clear_dark_no_mw
        }
        moonBright < 0.2 -> R.string.d_star_patchy_dark
        moon.illumination > 0.7 && moonUp > 0.5 -> intArrayOf(
            R.string.d_star_clear_bright, R.string.d_star_mostly_clear_bright, R.string.d_star_patchy_bright,
        )[sky]
        moonUp < 0.5 -> intArrayOf(
            R.string.d_star_clear_partmoon, R.string.d_star_mostly_clear_partmoon, R.string.d_star_patchy_partmoon,
        )[sky]
        else -> intArrayOf(
            R.string.d_star_clear_some, R.string.d_star_mostly_clear_some, R.string.d_star_patchy_some,
        )[sky]
    }

    // ---- milky way

    data class MilkyWayNight(
        val window: Astro.MilkyWay,
        /** The mean cloud cover (%) during the window; NaN without data. */
        val cloud: Double,
        val moonIllumination: Double,
        val sentence: String,
        val moonUp: Double, // fraction of the window with the moon above the horizon
    )

    /** Milky Way window for tonight, crossed with clouds and moonlight. Null when the centre never rises or without location. */
    fun milkyWay(f: Forecast): MilkyWayNight? {
        val lat = f.latitude
        val lon = if (f.longitude.present()) f.longitude else 0.0
        if (lat.isNaN()) return null
        // M11-A (2026-12-10): era f.current.time — a hora corrente do
        // modelo. Com ela, uma janela já terminada continuava a ser
        // mostrada como "esta noite" (o `now > window.end` não disparava)
        // e as nuvens eram a média de horas já passadas. Mesma família
        // DT de stargazing, logo acima.
        val now = System.currentTimeMillis() / 1000
        val night = nightDate(f, now)
        val window = Astro.milkyWay(night, lat, lon, f.zone)
        if (!window.visible) return null
        // The window already ended (e.g. opened after 03:00, before first
        // light): it belongs to the past, not to "tonight" — callers fall
        // through to milkyWayNext instead of showing a finished window
        // with clouds averaged over hours that already passed.
        if (now > window.end) return null
        // Hours start on the hour: the window is [start, end), as in nightHours.
        val hours = f.hourlyAll.filter { it.time in window.start until window.end && it.time >= now - 3600 }
            .ifEmpty { f.hourlyAll.filter { it.time in window.start until window.end } }
        val cloud = hours.map { it.cloudCover }.avgValid()
        val moon = Astro.moonState(window.best, lat, lon)
        val moonAlts = hours.map { it.time to Astro.moonState(it.time, lat, lon).altitude }
        val moonUp = if (moonAlts.isEmpty()) 0.0 else moonAlts.count { it.second > 0 }.toDouble() / moonAlts.size
        val moonBright = moon.illumination * moonUp
        val cover = if (cloud.isNaN()) 50.0 else cloud
        // Fog had no branch here: a foggy night with clear skies promised
        // "Clear and dark". Reuses the stargazing fog sentence (no new strings);
        // "most of the sky" means fog over most of the window, as there.
        val fogFrac = if (hours.isEmpty()) 0.0
            else hours.count { WeatherInfo.sky(it.code) == Sky.FOG }.toDouble() / hours.size
        val sentence = L.s(when {
            fogFrac >= 0.5 -> R.string.d_star_fog
            cover >= 70 -> R.string.d_mw_cloudy
            moonBright < 0.2 && cover < 40 -> R.string.d_mw_clear_dark
            moonBright < 0.2 -> R.string.d_mw_patchy_dark
            moon.illumination > 0.7 && moonUp > 0.5 -> R.string.d_mw_bright
            moonUp < 0.5 -> R.string.d_mw_partmoon
            else -> R.string.d_mw_some
        })
        return MilkyWayNight(
            window = window,
            cloud = cloud,
            moonIllumination = moon.illumination,
            sentence = sentence,
            moonUp = moonUp,
        )
    }

    /**
     * Next night (from tomorrow on) with a Milky Way window, searching day by day up to [maxDays].
     * Null when the galactic centre never rises in that span (high latitudes in some seasons).
     */
    fun milkyWayNext(f: Forecast, maxDays: Int = 90): Pair<LocalDate, Astro.MilkyWay>? {
        val lat = f.latitude
        val lon = if (f.longitude.present()) f.longitude else 0.0
        if (lat.isNaN()) return null
        // M11-A (2026-12-10): era f.current.time — a hora corrente do
        // modelo. Com ela, a busca da "próxima noite" partia da noite do
        // modelo, não da noite do aparelho. Mesma família DT de
        // stargazing/milkyWay, logo acima.
        val night = nightDate(f, System.currentTimeMillis() / 1000)
        for (offset in 1..maxDays) {
            val candidate = night.plusDays(offset.toLong())
            val window = Astro.milkyWay(candidate, lat, lon, f.zone)
            if (window.visible) return candidate to window
        }
        return null
    }
}
