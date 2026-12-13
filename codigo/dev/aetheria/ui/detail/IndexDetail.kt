@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.WbSunny
import dev.aetheria.L
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularWavyProgressIndicator
import dev.aetheria.R
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.data.AirQuality
import dev.aetheria.data.Current
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LinearWavyProgressIndicator
import dev.aetheria.data.Forecast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialShapes
import dev.aetheria.data.Hour
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import dev.aetheria.data.Indices
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import dev.aetheria.data.Insights
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import dev.aetheria.data.PrecipUnit
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import dev.aetheria.data.WeatherInfo
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import dev.aetheria.inSentence
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Alignment
import dev.aetheria.ui.Fmt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.ui.Modifier
import dev.aetheria.ui.components.SectionCard
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.Today
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Umbrella
import java.time.LocalDate
import androidx.compose.material.icons.rounded.Visibility
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.WaterDrop

/** True when the value is a real measurement, not NaN. */
private fun Double.ok() = !isNaN()

private fun Forecast.hoursOn(fmt: Fmt, date: LocalDate): List<Hour> =
    hourlyAll.filter { fmt.localDate(it.time) == date }

/** A colour scale from ARGB hex values. */
private fun scale(vararg hex: Long): List<Color> = hex.map { Color(it) }

private val HumidityColors = scale(0xFF4A9EFF, 0xFF35C7B0, 0xFF4CAF50, 0xFFFFC107, 0xFFFF9800, 0xFFF44336)
private val CoolingColors = scale(0xFF4A9EFF, 0xFF4CAF50, 0xFFFFC107, 0xFFFF9800, 0xFFF44336, 0xFF7E0023)
private val FireColors = scale(0xFF4CAF50, 0xFFFFC107, 0xFFFF9800, 0xFFF44336, 0xFF7E0023)

// Humidity -------------------------------------------------------------

/** The humidity cards: comfort today and the wet-bulb cooling comfort. */
@Composable
fun HumiditySections(f: Forecast, fmt: Fmt) =
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HumidityComfortCard(f, fmt)
        CoolingComfortCard(f, fmt)
    }

/** Humidity comfort for today (dew point + humidity). */
@Composable
fun HumidityComfortCard(f: Forecast, fmt: Fmt) {
    val today = fmt.today()
    val current = f.current
    val now = Indices.humidityComfort(current.dewPoint, current.humidity)
    val day = remember(f) { Insights.humidityDay(f, today) }
    HumidityComfortCardBody(f, fmt, today, current, now, day)
}

/** The humidity comfort card itself. */
@Composable
private fun HumidityComfortCardBody(f: Forecast, fmt: Fmt, today: LocalDate, current: Current, now: Indices.Band, day: Pair<String, String>?) =
    InsightCard(
        stringResource(R.string.dt_humidity_comfort), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided,
        day?.first ?: now.label,
        day?.second ?: now.text,
        accent = now.colour,
    ) {
        Gap()
        LevelScale(
            HumidityColors, now.level,
            labels = listOf(
                stringResource(R.string.dt_hum_lvl_dry), stringResource(R.string.dt_hum_lvl_comfy),
                stringResource(R.string.dt_hum_lvl_noticed), stringResource(R.string.dt_hum_lvl_sticky),
                stringResource(R.string.dt_hum_lvl_muggy), stringResource(R.string.dt_hum_lvl_heavy),
            ),
        )
        Gap()
        Body(
            stringResource(R.string.dt_hum_right_now, now.label.inSentence(), fmt.temp(current.dewPoint)),
            Modifier.padding(horizontal = 18.dp),
        )
        HumidityCardTail(f, fmt, today)
    }

/** The tail of the humidity card: the 7-day outlook. */
@Composable
private fun HumidityCardTail(f: Forecast, fmt: Fmt, today: LocalDate) {
    Gap()
    HumidityOutlook(f, fmt, today)
}

/** The 7-day humidity outlook under the comfort card. */
@Composable
private fun HumidityOutlook(f: Forecast, fmt: Fmt, today: LocalDate) =
    OutlookList(
        f.daily.take(7).mapNotNull { d ->
            val hours = f.hoursOn(fmt, d.date).filter { it.dewPoint.ok() }
            val dew = hours.maxOfOrNull { it.dewPoint } ?: return@mapNotNull null
            val band = Indices.humidityComfort(dew, hours.map { it.humidity }.filter { it.ok() }.average())
            OutlookItem(fmt.dayName(d.date, today), d.code, band.label, fmt.temp(dew), band.colour, (band.level + 1) / 6f)
        },
    )

/** Thermal comfort from the wet-bulb temperature: how well sweat can cool you. */
@Composable
fun CoolingComfortCard(f: Forecast, fmt: Fmt) {
    val today = fmt.today()
    val current = f.current
    val wetBulbNow = f.upcoming.firstOrNull()?.wetBulb ?: Indices.wetBulb(current.temp, current.humidity)
    val todayHours = f.hoursOn(fmt, today).filter { it.wetBulb.ok() }
    val peak = todayHours.maxByOrNull { it.wetBulb }
    val band = Indices.coolingComfort(wetBulbNow, current.temp)
    val peakBand = peak?.let { Indices.coolingComfort(it.wetBulb, it.temp) }
    CoolingComfortCardBody(f, fmt, today, current, wetBulbNow, peak, band, peakBand)
}

/** The cooling comfort card itself. */
@Composable
private fun CoolingComfortCardBody(f: Forecast, fmt: Fmt, today: LocalDate, current: Current, wetBulbNow: Double, peak: Hour?, band: Indices.Band, peakBand: Indices.Band?) =
    InsightCard(
        stringResource(R.string.dt_cooling_comfort), Icons.Rounded.Thermostat, MaterialShapes.Cookie7Sided,
        band.label,
        if (peak != null && peakBand != null && peakBand.level > band.level) {
            stringResource(R.string.dt_cooling_body_peak, band.text, peakBand.label, fmt.hour(peak.time))
        } else band.text,
        accent = band.colour,
    ) {
        Gap()
        LevelScale(CoolingColors, band.level)
        Gap()
        CoolingStatChips(fmt, current, wetBulbNow, peak)
        CoolingCardTail(f, fmt, today)
    }

/** The tail of the cooling card: the outlook and the explainer. */
@Composable
private fun CoolingCardTail(f: Forecast, fmt: Fmt, today: LocalDate) {
    Gap()
    CoolingOutlook(f, fmt, today)
    CoolingExplainer()
}

/** The wet-bulb chips: now, today's peak, and the feels-like temperature. */
@Composable
private fun CoolingStatChips(fmt: Fmt, current: Current, wetBulbNow: Double, peak: Hour?) =
    StatChips(
        listOfNotNull(
            Triple(stringResource(R.string.dt_wetbulb_now), fmt.temp(wetBulbNow), null),
            peak?.let { Triple(stringResource(R.string.dt_todays_peak), fmt.temp(it.wetBulb), fmt.hour(it.time)) },
            Triple(stringResource(R.string.dt_feels_like), fmt.temp(current.feelsLike), null),
        ),
    )

/** The 7-day wet-bulb outlook under the cooling card. */
@Composable
private fun CoolingOutlook(f: Forecast, fmt: Fmt, today: LocalDate) =
    OutlookList(
        f.daily.take(7).mapNotNull { d ->
            val hours = f.hoursOn(fmt, d.date).filter { it.wetBulb.ok() }
            val hottest = hours.maxByOrNull { it.wetBulb } ?: return@mapNotNull null
            val b = Indices.coolingComfort(hottest.wetBulb, d.max)
            OutlookItem(fmt.dayName(d.date, today), d.code, b.label, fmt.temp(hottest.wetBulb), b.colour, (b.level + 1) / 6f)
        },
    )

/** The explainer note under the cooling outlook. */
@Composable
private fun CoolingExplainer() {
    Gap()
    Note(Indices.COOLING_EXPLAINER)
}

// Precipitation ----------------------------------------------------------

/** The precipitation cards: today and this week. */
@Composable
fun PrecipSections(f: Forecast, fmt: Fmt) {
    val today = fmt.today()
    val todayRain = remember(f) { Insights.precipitationToday(f) }
    val week = remember(f) { Insights.weekRain(f) }
    val types = remember(f) { Insights.precipTypes(f.hoursOn(fmt, today)) }
    PrecipCards(f, fmt, today, todayRain, types, week)
}

/** The two precipitation cards in a column. */
@Composable
private fun PrecipCards(f: Forecast, fmt: Fmt, today: LocalDate, todayRain: Insights.PrecipToday, types: Insights.PrecipTypes, week: Insights.WeekRain) =
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PrecipTodayCard(f, fmt, todayRain, types)
        PrecipWeekCard(f, fmt, today, week)
    }

/** Today's precipitation: how much fell, how much is still to come, by type. */
@Composable
private fun PrecipTodayCard(f: Forecast, fmt: Fmt, todayRain: Insights.PrecipToday, types: Insights.PrecipTypes) =
    InsightCard(
        stringResource(R.string.dt_today), Icons.Rounded.Today, MaterialShapes.Clover8Leaf,
        todayRain.headline,
        listOfNotNull(
            if (todayRain.soFar >= 0.05) stringResource(R.string.dt_precip_so_far, fmt.precip(todayRain.soFar)) else null,
            if (todayRain.later >= 0.05) stringResource(R.string.dt_precip_more, fmt.precip(todayRain.later)) else null,
            todayRain.laterText.takeIf { it.isNotEmpty() },
        ).joinToString(" "),
        accent = Color(0xFF4A9EFF),
    ) {
        if (types.any) {
            Gap()
            PrecipTypeChips(types, fmt)
        }
        Gap()
        Note(Insights.precipGuidance(f), icon = Icons.Rounded.Umbrella)
    }

/** The precipitation-type chips: rain, snow and freezing rain. */
@Composable
private fun PrecipTypeChips(types: Insights.PrecipTypes, fmt: Fmt) =
    StatChips(
        listOfNotNull(
            Triple(stringResource(R.string.dt_rain), fmt.precip(types.rainMm), stringResource(R.string.dt_rain_incl_showers)),
            if (types.snowCm >= 0.1) Triple(stringResource(R.string.dt_snow), fmt.snow(types.snowCm), stringResource(R.string.dt_fresh_snow)) else null,
            if (types.iceMm >= 0.1) Triple(stringResource(R.string.dt_ice), fmt.precip(types.iceMm), stringResource(R.string.dt_freezing_rain)) else null,
        ),
    )

/** This week's precipitation: wet days, the wettest day, and the snow total. */
@Composable
private fun PrecipWeekCard(f: Forecast, fmt: Fmt, today: LocalDate, week: Insights.WeekRain) =
    InsightCard(
        stringResource(R.string.dt_this_week), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf,
        if (week.total < 0.5) stringResource(R.string.dt_dry_week)
        else stringResource(R.string.dt_precip_in_7_days, fmt.precip(week.total)),
        weekBodyText(f, week, fmt, today),
    )

/** The week card's body: the wet-days sentence plus the snow total, if any. */
@Composable
private fun weekBodyText(f: Forecast, week: Insights.WeekRain, fmt: Fmt, today: LocalDate): String {
    val snowTotal = f.daily.take(7).sumOf { if (it.snowfallSum.ok()) it.snowfallSum else 0.0 }
    val wet = when {
        week.wetDays == 0 -> stringResource(
            if (fmt.s.precipUnit == PrecipUnit.IN) R.string.dt_precip_no_wet_day_in
            else R.string.dt_precip_no_wet_day,
        )
        week.wettest != null -> pluralStringResource(
            R.plurals.dt_precip_wet_days, week.wetDays, week.wetDays,
            fmt.dayName(week.wettest.date, today).inSentence(), fmt.precip(week.wettest.precipSum),
        )
        else -> ""
    }
    val snow = if (snowTotal >= 0.5) stringResource(R.string.dt_precip_snow_total, fmt.snow(snowTotal)) else ""
    return listOf(wet, snow).filter { it.isNotEmpty() }.joinToString(" ")
}

// UV -----------------------------------------------------------------

/** The UV card: the protection window today and the peaks. */
@Composable
fun UvSections(f: Forecast, fmt: Fmt) {
    val window = remember(f) { Indices.uvWindow(f, fmt.today()) }
    val tomorrowWindow = remember(f) { Indices.uvWindow(f, fmt.today().plusDays(1)) }
    if (window == null && tomorrowWindow == null) return
    UvCard(f, fmt, window, tomorrowWindow)
}

/** The sun-protection card itself. */
@Composable
private fun UvCard(f: Forecast, fmt: Fmt, window: Indices.UvWindow?, tomorrowWindow: Indices.UvWindow?) =
    InsightCard(
        stringResource(R.string.dt_sun_protection), Icons.Rounded.WbSunny, MaterialShapes.Sunny,
        uvHeadline(window, fmt),
        uvBody(window, fmt),
    ) {
        UvPeaks(f, fmt, window, tomorrowWindow)
    }

/** The UV peaks under the card: today's and tomorrow's peak plus now. */
@Composable
private fun UvPeaks(f: Forecast, fmt: Fmt, window: Indices.UvWindow?, tomorrowWindow: Indices.UvWindow?) {
    Gap()
    UvPeakChips(f, fmt, window, tomorrowWindow)
}

/** The UV card's headline: when to protect, or that no protection is needed. */
@Composable
private fun uvHeadline(window: Indices.UvWindow?, fmt: Fmt): String {
    if (window == null) return stringResource(R.string.dt_uv_no_data)
    if (window.start == 0L) return stringResource(R.string.dt_uv_no_protection)
    return stringResource(R.string.dt_uv_protect, fmt.time(window.start), fmt.time(window.end))
}

/** The UV card's body: the protection window and its peak. */
@Composable
private fun uvBody(window: Indices.UvWindow?, fmt: Fmt): String {
    if (window == null || window.start == 0L) return stringResource(R.string.dt_uv_low_body)
    val text = stringResource(
        R.string.dt_uv_window_body, fmt.time(window.start), fmt.time(window.end),
        window.peak.roundToInt(), fmt.time(window.peakTime),
    )
    return text
}

/** The UV peak chips: today's peak, tomorrow's peak, and the current UV. */
@Composable
private fun UvPeakChips(f: Forecast, fmt: Fmt, window: Indices.UvWindow?, tomorrowWindow: Indices.UvWindow?) =
    StatChips(
        listOfNotNull(
            window?.let {
                Triple(
                    stringResource(R.string.dt_peak_today), "${it.peak.roundToInt()}",
                    stringResource(R.string.dt_dot_pair, fmt.time(it.peakTime), WeatherInfo.uvLevel(it.peak)),
                )
            },
            tomorrowWindow?.let {
                Triple(
                    stringResource(R.string.dt_peak_tomorrow), "${it.peak.roundToInt()}",
                    stringResource(R.string.dt_dot_pair, fmt.time(it.peakTime), WeatherInfo.uvLevel(it.peak)),
                )
            },
            Triple(
                stringResource(R.string.dt_now),
                if (f.current.uv.ok()) f.current.uv.roundToInt().toString() else "–",
                WeatherInfo.uvLevel(f.current.uv),
            ),
        ),
    )

// Air quality ----------------------------------------------------------

/** The air-quality cards: health (AQI) and pollutants. */
@Composable
fun AirSections(a: AirQuality, fmt: Fmt) {
    val (eu, us) = aqiBands(a)
    AirCards(a, eu, us)
}

/** The two air-quality cards in a column. */
@Composable
private fun AirCards(a: AirQuality, eu: Indices.Band, us: Indices.Band) =
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AqiHealthCard(a, eu, us)
        PollutantsCard(a)
    }

/** The EU and US AQI bands for one air-quality reading. */
private fun aqiBands(a: AirQuality) = Indices.euAqiBand(a.euAqi) to Indices.usAqiBand(a.usAqi)

/** The air-health card: the EU and US AQI boxes plus the guidance text. */
@Composable
private fun AqiHealthCard(a: AirQuality, eu: Indices.Band, us: Indices.Band) =
    SectionCard(stringResource(R.string.dt_health), Icons.Rounded.HealthAndSafety, MaterialShapes.Cookie6Sided) {
        Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AqiBox(stringResource(R.string.dt_eu_aqi), a.euAqi, eu, Modifier.weight(1f))
            AqiBox(stringResource(R.string.dt_us_aqi), a.usAqi, us, Modifier.weight(1f))
        }
        Gap()
        Body(us.text.ifEmpty { eu.text }, Modifier.padding(horizontal = 18.dp))
        if (eu.text.isNotEmpty() && eu.text != us.text) {
            Gap(6.dp)
            Body(stringResource(R.string.dt_eu_guidance, eu.text), Modifier.padding(horizontal = 18.dp))
        }
    }

/** The pollutants card: every pollutant against its WHO guideline. */
@Composable
private fun PollutantsCard(a: AirQuality) =
    SectionCard(stringResource(R.string.dt_pollutants_who), Icons.Rounded.Science, MaterialShapes.Flower) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PollutantRows(a)
        }
    }

/** The pollutant rows inside the pollutants card. */
@Composable
private fun PollutantRows(a: AirQuality) =
    Indices.pollutants(a).forEach { pollutant ->
        PollutantRow(pollutant)
    }

/** One pollutant row: name, value, WHO band, bar and guideline. */
@Composable
private fun PollutantRow(pollutant: Indices.Pollutant) {
    val status = Indices.whoStatus(pollutant.value, pollutant.limit)
    val fraction = if (pollutant.value.ok()) (pollutant.value / (pollutant.limit * 2)).toFloat().coerceIn(0f, 1f) else 0f
    PollutantRowColumn(pollutant, status, fraction)
}

/** The column of a pollutant row: header, bar and guideline. */
@Composable
private fun PollutantRowColumn(pollutant: Indices.Pollutant, status: Indices.Band, fraction: Float) =
    Column {
        PollutantRowHeader(pollutant, status)
        Spacer(Modifier.height(4.dp))
        LinearWavyProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth(), color = status.colour)
        Spacer(Modifier.height(4.dp))
        PollutantGuideline(pollutant)
    }

/** The WHO guideline line under a pollutant row. */
@Composable
private fun PollutantGuideline(pollutant: Indices.Pollutant) =
    Text(
        stringResource(R.string.dt_who_guideline, pollutant.about, pollutant.limit.roundToInt()),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/** The header of a pollutant row: name, band pill and formatted value. */
@Composable
private fun PollutantRowHeader(pollutant: Indices.Pollutant, status: Indices.Band) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(pollutant.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        if (status.level >= 0) BandPill(status.label, status.colour)
        Spacer(Modifier.width(8.dp))
        Text(
            if (pollutant.value.isNaN()) "–"
            else if (pollutant.value < 10) String.format("%.1f", pollutant.value)
            else pollutant.value.roundToInt().toString(),
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        if (!pollutant.value.isNaN()) Text(" µg/m³", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

/** One AQI box: a tinted surface with the label, value and band. */
@Composable
private fun AqiBox(label: String, v: Double, band: Indices.Band, modifier: Modifier) =
    Surface(modifier = modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = band.colour.copy(alpha = 0.18f)) {
        AqiBoxColumn(label, v, band)
    }

/** The label, value and band label inside an AQI box. */
@Composable
private fun AqiBoxColumn(label: String, v: Double, band: Indices.Band) =
    Column(Modifier.padding(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(if (v.ok()) v.roundToInt().toString() else "–", style = MaterialTheme.typography.displaySmallEmphasized)
        Text(band.label, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }

// Clouds & visibility ----------------------------------------------------

private fun cloudLabel(cover: Double): String {
    if (cover.isNaN()) return "–"
    if (cover < 12) return L.s(R.string.dt_cloud_clear)
    if (cover < 37) return L.s(R.string.dt_cloud_mostly_clear)
    if (cover < 62) return L.s(R.string.dt_cloud_partly)
    if (cover < 87) return L.s(R.string.dt_cloud_mostly_cloudy)
    return L.s(R.string.dt_cloud_overcast)
}

/** The sky-outlook card: cloud cover, visibility and the clearest hour. */
@Composable
fun CloudSections(f: Forecast, fmt: Fmt) {
    val current = f.current
    val visibility = Indices.visibilityRating(current.visibility)
    val clearest = f.upcoming.take(24).filter { it.cloudCover.ok() }.minByOrNull { it.cloudCover }
    CloudCard(f, fmt, current, visibility, clearest)
}

/** The sky-outlook card itself. */
@Composable
private fun CloudCard(f: Forecast, fmt: Fmt, current: Current, visibility: Indices.Band, clearest: Hour?) =
    InsightCard(
        stringResource(R.string.dt_sky_outlook), Icons.Rounded.Cloud, MaterialShapes.Bun,
        cloudLabel(current.cloudCover), Indices.cloudGuidance(current.cloudCover, f),
    ) {
        Gap()
        CloudStatChips(f, fmt, current, visibility, clearest)
        LowVisibilityNote(visibility)
    }

/** The sky-outlook chips: visibility, sunshine today and the clearest hour. */
@Composable
private fun CloudStatChips(f: Forecast, fmt: Fmt, current: Current, visibility: Indices.Band, clearest: Hour?) =
    StatChips(
        listOfNotNull(
            Triple(
                stringResource(R.string.dt_visibility),
                fmt.distance(current.visibility), visibility.label,
            ),
            f.today?.sunshine?.takeIf { it.ok() }?.let {
                Triple(stringResource(R.string.dt_sunshine_today), fmt.duration(it), null)
            },
            clearest?.let {
                Triple(
                    stringResource(R.string.dt_clearest), fmt.hour(it.time),
                    stringResource(R.string.dt_cloud_pct, it.cloudCover.roundToInt()),
                )
            },
        ),
    )

/** The low-visibility note under the sky outlook, when visibility is poor. */
@Composable
private fun LowVisibilityNote(visibility: Indices.Band) {
    if (visibility.level < 3) return
    Gap()
    Note(visibility.text, icon = Icons.Rounded.Visibility)
}

/** The visibility card: the rating and the worst hour ahead. */
@Composable
fun VisibilitySections(f: Forecast, fmt: Fmt) {
    val visibility = f.current.visibility
    val band = Indices.visibilityRating(visibility)
    val worst = f.upcoming.take(24).filter { it.visibility.ok() }.minByOrNull { it.visibility }
    VisibilityCard(fmt, band, worst, visibility)
}

/** The visibility rating card. */
@Composable
private fun VisibilityCard(fmt: Fmt, band: Indices.Band, worst: Hour?, visibility: Double) =
    InsightCard(
        stringResource(R.string.dt_visibility_rating), Icons.Rounded.Visibility, MaterialShapes.Oval,
        band.label, band.text, accent = band.colour,
    ) {
        WorstVisibilityNote(fmt, worst, visibility)
    }

/** The note about the worst visibility in the next 24 h, when it matters. */
@Composable
private fun WorstVisibilityNote(fmt: Fmt, worst: Hour?, visibility: Double) {
    if (worst == null || worst.visibility >= 4000 || worst.visibility >= visibility) return
    val text = stringResource(
        R.string.dt_vis_lowest,
        fmt.hour(worst.time), fmt.distanceNum(worst.visibility), fmt.distanceUnit,
        Indices.visibilityRating(worst.visibility).label.inSentence(),
    )
    Gap()
    Note(text)
}

// Feels like / temperature trend -----------------------------------------

/** The feels-like card: today compared with yesterday and tomorrow. */
@Composable
fun FeelsSections(f: Forecast) {
    val yesterday = remember(f) { Insights.compareYesterday(f) }
    val tomorrow = remember(f) { Insights.compareTomorrow(f) }
    if (yesterday == null && tomorrow == null) return
    val tomorrowText = tomorrow?.let {
        stringResource(
            R.string.dt_tomorrow_prefix,
            if (java.util.Locale.getDefault().language == "de") it
            else it.replaceFirstChar { c -> c.lowercase() },
        )
    } ?: ""
    FeelsCard(yesterday, tomorrowText)
}

/** The compared-with-yesterday card. */
@Composable
private fun FeelsCard(yesterday: String?, tomorrowText: String) =
    InsightCard(
        stringResource(R.string.dt_compared_yesterday), Icons.Rounded.Thermostat, MaterialShapes.Arch,
        yesterday ?: "–", tomorrowText,
    )

// Fire -----------------------------------------------------------------

fun fireSeries(f: Forecast): List<Double> {
    return f.upcoming.map { Indices.fireIndex(it) }
}

/** The fire hero: the FFWI dial with its band label and text. */
@Composable
fun FireHero(f: Forecast, fmt: Fmt) {
    val value = f.upcoming.firstOrNull()?.let { Indices.fireIndex(it) } ?: Double.NaN
    val band = Indices.fireBand(value)
    FireHeroColumn(value, band)
}

/** The fire hero column: dial, band label and text. */
@Composable
private fun FireHeroColumn(value: Double, band: Indices.Band) =
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        FireDial(value, band)
        Spacer(Modifier.height(18.dp))
        FireBandTexts(band)
    }

/** The FFWI dial: the wavy progress ring with the value in the middle. */
@Composable
private fun FireDial(value: Double, band: Indices.Band) =
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        CircularWavyProgressIndicator(
            progress = { ((if (value.ok()) value else 0.0) / 100).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.matchParentSize(),
            color = band.colour,
        )
        FireDialLabel(value)
    }

/** The FFWI number and label centred in the fire dial. */
@Composable
private fun FireDialLabel(value: Double) =
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (value.ok()) value.roundToInt().toString() else "–", style = MaterialTheme.typography.displayLargeEmphasized)
        Text("FFWI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

/** The fire band's label and text under the dial. */
@Composable
private fun FireBandTexts(band: Indices.Band) {
    Text(band.label, style = MaterialTheme.typography.titleLargeEmphasized)
    Spacer(Modifier.height(6.dp))
    Text(band.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** Today's fire peak: the worst hour, its band and the driving conditions. */
@Composable
fun FireSections(f: Forecast, fmt: Fmt) {
    val todays = fireTodayHours(f, fmt)
    val peak = todays.maxByOrNull { Indices.fireIndex(it).let { v -> if (v.isNaN()) -1.0 else v } }
    val peakValue = peak?.let { Indices.fireIndex(it) } ?: Double.NaN
    val peakBand = Indices.fireBand(peakValue)
    val current = f.current
    FirePeakCard(fmt, peak, peakBand, current)
}

/** Today's fire-peak card: the band, its scale and the driving conditions. */
@Composable
private fun FirePeakCard(fmt: Fmt, peak: Hour?, peakBand: Indices.Band, current: Current) =
    InsightCard(
        stringResource(R.string.dt_todays_peak), Icons.Rounded.LocalFireDepartment, MaterialShapes.SoftBurst,
        if (peak == null) "–" else stringResource(R.string.dt_label_around, peakBand.label, fmt.hour(peak.time)),
        peakBand.text, accent = peakBand.colour,
    ) {
        Gap()
        LevelScale(
            FireColors, peakBand.level,
            labels = listOf(
                stringResource(R.string.dt_fire_lvl_low), stringResource(R.string.dt_fire_lvl_moderate),
                stringResource(R.string.dt_fire_lvl_high), stringResource(R.string.dt_fire_lvl_very_high),
                stringResource(R.string.dt_fire_lvl_extreme),
            ),
        )
        Gap()
        FireStatChips(fmt, current)
        FireExplainer()
    }

/** Today's fire hours: the hours of today since an hour ago, or the next 12. */
private fun fireTodayHours(f: Forecast, fmt: Fmt): List<Hour> {
    val today = fmt.today()
    // DT (2026-12-10, ronda 2): "há uma hora" é o relógio do aparelho,
    // não f.current.time — a hora do modelo (até ~1 h velha; com cache
    // desatualizado, dias) deixava passar as horas de hoje já passadas.
    // Mesma classe dos defeitos DT da M11-A; o fallback f.upcoming já
    // usa o relógio do aparelho.
    val nowSec = System.currentTimeMillis() / 1000
    return f.hoursOn(fmt, today).filter { it.time >= nowSec - 3600 }.ifEmpty { f.upcoming.take(12) }
}

/** The fire stat chips: temperature, humidity and wind. */
@Composable
private fun FireStatChips(fmt: Fmt, current: Current) =
    StatChips(
        listOf(
            Triple(stringResource(R.string.dt_temperature), fmt.temp(current.temp), null),
            Triple(
                stringResource(R.string.dt_humidity), fmt.pct(current.humidity),
                if (current.humidity.ok() && current.humidity < 30) stringResource(R.string.dt_very_dry) else null,
            ),
            Triple(
                stringResource(R.string.dt_wind), fmt.wind(current.windSpeed),
                stringResource(R.string.dt_gusts_lc, fmt.windNum(current.windGust)),
            ),
        ),
    )

/** The explainer note under the fire stats. */
@Composable
private fun FireExplainer() {
    Gap()
    Note(Indices.FIRE_EXPLAINER, icon = Icons.Rounded.LocalFireDepartment)
}
