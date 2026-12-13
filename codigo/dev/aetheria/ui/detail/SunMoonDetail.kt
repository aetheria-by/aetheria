@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.aetheria.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.remember
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Path
import dev.aetheria.L
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.PathEffect
import dev.aetheria.R
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.StrokeCap
import dev.aetheria.data.Astro
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.aetheria.data.Forecast
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.ui.graphics.drawscope.rotate
import dev.aetheria.data.Insights
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.ui.text.drawText
import dev.aetheria.data.WeatherInfo
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.ui.text.font.FontWeight
import dev.aetheria.ui.Fmt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.ui.text.rememberTextMeasurer
import dev.aetheria.ui.TabComputeCache
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.ui.text.style.TextAlign
import dev.aetheria.ui.components.AppCard
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.ui.res.stringResource
import dev.aetheria.ui.components.MoonPhase
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.ui.unit.dp
import dev.aetheria.ui.components.SectionCard
import androidx.compose.material.icons.rounded.WbSunny
import java.time.LocalDate
import java.time.ZoneId
import dev.aetheria.ui.components.cardBackdrop
import androidx.compose.material.icons.rounded.WbTwilight
import java.time.format.TextStyle
import dev.aetheria.ui.components.glassOr
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import androidx.compose.material3.MaterialShapes
import kotlin.math.abs
import kotlinx.coroutines.withContext
import androidx.compose.material3.MaterialTheme
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

private val Night = Color(0xFF5C6BC0)
private val Dusk = Color(0xFFFF7A59)
private val Amber = Color(0xFFFFB627)

private fun Forecast.lonOr0() = longitude.takeUnless { it.isNaN() } ?: 0.0

/** Today's sun events, worked out on the device. */
fun sunToday(f: Forecast, fmt: Fmt): Astro.SunDay =
    Astro.sunDay(fmt.today(), f.latitude, f.lonOr0(), f.zone)

private fun elevationWord(elevation: Double): String {
    if (elevation.isNaN()) return ""
    if (elevation < 0) return L.s(R.string.dt_below_horizon)
    if (elevation < 15) return L.s(R.string.dt_elev_very_low)
    if (elevation < 35) return L.s(R.string.dt_elev_low)
    if (elevation < 55) return L.s(R.string.dt_elev_mid)
    return L.s(R.string.dt_elev_high)
}

// ---------------------------------------------------------------- Sun

@Composable
fun SunSections(f: Forecast, fmt: Fmt) =
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SunTodayCard(f, fmt)
        TwilightCard(f, fmt)
        DaylightCard(f, fmt)
        SeasonalCard(f, fmt)
    }

/** First light, sunrise, sunset and last light under the sun arc. */
@Composable
fun SunHeroTimes(f: Forecast, fmt: Fmt) {
    // Keyed on today as well as f: sunToday is today by the device
    // clock, so after midnight it must move to the new day even when
    // the forecast has not refreshed yet.
    val today = fmt.today()
    val sun = remember(f, today) { sunToday(f, fmt) }
    val day = f.today
    val rise = day?.sunrise?.takeIf { it != 0L } ?: sun.sunrise
    val set = day?.sunset?.takeIf { it != 0L } ?: sun.sunset
    SunHeroRow(sun, rise, set, fmt)
}

/** The four sun times in a row: first light, sunrise, sunset, last light. */
@Composable
private fun SunHeroRow(sun: Astro.SunDay, rise: Long, set: Long, fmt: Fmt) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        TimeCol(stringResource(R.string.dt_first_light), fmt.time(sun.firstLight), Modifier.weight(1f), Alignment.Start)
        TimeCol(stringResource(R.string.a4hero_sunrise), fmt.time(rise), Modifier.weight(1f), Alignment.CenterHorizontally)
        TimeCol(stringResource(R.string.dt_sunset), fmt.time(set), Modifier.weight(1f), Alignment.CenterHorizontally)
        TimeCol(stringResource(R.string.dt_last_light), fmt.time(sun.lastLight), Modifier.weight(1f), Alignment.End)
    }

@Composable
private fun TimeCol(
    label: String, value: String, modifier: Modifier,
    align: Alignment.Horizontal, big: Boolean = false,
) =
    Column(modifier, horizontalAlignment = align) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            value,
            style = if (big) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleMedium,
            maxLines = 1,
        )
    }

/** Latitude, longitude and local date shared by the sun cards. */
private data class SunInputs(val lat: Double, val lon: Double, val today: LocalDate)

private fun sunInputs(f: Forecast, fmt: Fmt) = SunInputs(f.latitude, f.lonOr0(), fmt.today())

/** Today's sun: compass with rise/set bearings + solar noon, elevation, golden/blue hour. */
@Composable
fun SunTodayCard(f: Forecast, fmt: Fmt) {
    val (lat, lon, today) = sunInputs(f, fmt)
    val sun = remember(f, today) { Astro.sunDay(today, lat, lon, f.zone) }
    SunTodayContent(sun, fmt)
}

/** Today's sun card content: compass, stats and the polar note when it applies. */
@Composable
private fun SunTodayContent(sun: Astro.SunDay, fmt: Fmt) =
    SectionCard(stringResource(R.string.dt_sun_today), Icons.Rounded.WbSunny, MaterialShapes.Sunny) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            SunCompass(sun.riseAzimuth, sun.setAzimuth, Modifier.size(120.dp))
            Spacer(Modifier.width(16.dp))
            SunsetDirectionColumn(sun, Modifier.weight(1f))
        }
        Gap()
        StatChips(
            listOf(
                Triple(stringResource(R.string.dt_solar_noon), fmt.time(sun.solarNoon), stringResource(R.string.dt_sun_highest)),
                Triple(
                    stringResource(R.string.dt_max_elevation), "${sun.noonElevation.roundToInt()}°",
                    elevationWord(sun.noonElevation),
                ),
                Triple(stringResource(R.string.dt_golden_hour), sun.goldenEvening?.let { fmt.time(it.start) } ?: "–", stringResource(R.string.dt_before_sunset)),
                Triple(stringResource(R.string.dt_blue_hour), sun.blueEvening?.let { fmt.time(it.start) } ?: "–", stringResource(R.string.dt_after_sunset)),
            ),
        )
        when {
            sun.polarDay -> PolarNote(R.string.dt_midnight_sun)
            sun.polarNight -> PolarNote(R.string.dt_polar_night)
        }
    }

/** A one-line note for polar day or night. */
/** The sunset direction column: label, bearing and the rises-in/sets-in sentence. */
@Composable
private fun SunsetDirectionColumn(sun: Astro.SunDay, modifier: Modifier = Modifier) =
    Column(modifier) {
        Text(
            stringResource(R.string.dt_sunset_direction),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(bearing(sun.setAzimuth), style = MaterialTheme.typography.headlineSmallEmphasized)
        Spacer(Modifier.height(4.dp))
        Body(
            stringResource(
                R.string.dt_sun_rises_in,
                WeatherInfo.compass(sun.riseAzimuth),
                sun.riseAzimuth.takeIf { !it.isNaN() }?.roundToInt()?.toString() ?: "–",
                WeatherInfo.compass(sun.setAzimuth),
            ),
        )
    }

@Composable
private fun PolarNote(@androidx.annotation.StringRes text: Int) {
    Gap(10.dp)
    Body(stringResource(text), Modifier.padding(horizontal = 18.dp))
}

/** Twilight: civil, nautical and astronomical. */
@Composable
fun TwilightCard(f: Forecast, fmt: Fmt) {
    val (lat, lon, today) = sunInputs(f, fmt)
    val sun = remember(f, today) { Astro.sunDay(today, lat, lon, f.zone) }
    TwilightContent(sun, fmt)
}

/** Twilight card content: the six twilight rows. */
@Composable
private fun TwilightContent(sun: Astro.SunDay, fmt: Fmt) =
    SectionCard(stringResource(R.string.dt_twilight), Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TwilightRows(sun, fmt)
        }
    }

/** The six twilight rows: civil, nautical and astronomical dusk and dawn. */
@Composable
private fun TwilightRows(sun: Astro.SunDay, fmt: Fmt) =
    listOf(
        Triple(R.string.dt_civil_dusk, sun.lastLight, R.string.dt_sun_6_below),
        Triple(R.string.dt_nautical_dusk, sun.nauticalDusk, R.string.dt_sun_12_below),
        Triple(R.string.dt_astro_dusk, sun.astroDusk, R.string.dt_astro_night_begins),
        Triple(R.string.dt_astro_dawn, sun.astroDawn, R.string.dt_astro_night_ends),
        Triple(R.string.dt_nautical_dawn, sun.nauticalDawn, R.string.dt_sun_12_below),
        Triple(R.string.dt_civil_dawn, sun.firstLight, R.string.dt_sun_6_below),
    ).forEachIndexed { i, (label, time, sub) ->
        FactRow(
            stringResource(label), fmt.time(time), stringResource(sub),
            icon = Icons.Rounded.WbTwilight,
            shape = if (i % 2 == 0) MaterialShapes.Cookie6Sided else MaterialShapes.Sunny,
        )
    }

/** The year's daylight from the cache, computed on a background thread. */
@Composable
private fun daylightYearState(f: Forecast, year: Int, lat: Double, lon: Double): androidx.compose.runtime.State<List<Double>?> =
    produceState<List<Double>?>(
        initialValue = TabComputeCache.peek("daylight-year", Triple(f.latitude, f.longitude, year)),
        f.latitude, f.longitude, year,
    ) {
        value = TabComputeCache.getOrCompute("daylight-year", Triple(f.latitude, f.longitude, year)) {
            computeDaylightYear(year, lat, lon, f.zone)
        }
    }

/** One year of daylight lengths on a background thread. */
private suspend fun computeDaylightYear(year: Int, lat: Double, lon: Double, zone: ZoneId) =
    withContext(Dispatchers.Default) { Astro.yearDaylight(year, lat, lon, zone) }

@Composable
fun DaylightCard(f: Forecast, fmt: Fmt) {
    val (lat, lon, today) = sunInputs(f, fmt)
    val sun = remember(f, today) { Astro.sunDay(today, lat, lon, f.zone) }
    // The full year of daylight (365 days) runs in the background — done
    // in remember on the main thread it delayed opening Lume. Today's
    // summary (the header) shows at once; the year chart and the
    // extremes come in when the calculation finishes. Cached across tab
    // switches (see TabComputeCache).
    val year by daylightYearState(f, today.year, lat, lon)
    val yesterdayLight = remember(f, today) { Astro.daylight(today.minusDays(1), lat, lon, f.zone) }
    val weekAgoLight = remember(f, today) { Astro.daylight(today.minusDays(7), lat, lon, f.zone) }
    val deltaYesterday = sun.daylight - yesterdayLight
    val deltaWeek = sun.daylight - weekAgoLight
    val jan1 = LocalDate.of(today.year, 1, 1)
    // GX-6 (2026-12-10): o próximo evento da estação e os "faltam N dias"
    // contam-se a partir do relógio do aparelho, não da hora do modelo —
    // com ela, depois da meia-noite a contagem era a de ontem. Keyed on
    // today as well as f, so the next event moves on after midnight even
    // when the forecast has not refreshed yet.
    val nowSec = System.currentTimeMillis() / 1000
    val (event, eventTime) = remember(f, today) { Astro.nextSeasonEvent(nowSec, f.zone) }
    DaylightInsight(f, fmt, sun, year, today, lat, deltaYesterday, deltaWeek, jan1, event, eventTime)
}

/** The daylight insight card: header plus the year chart when it is ready. */
@Composable
private fun DaylightInsight(
    f: Forecast,
    fmt: Fmt,
    sun: Astro.SunDay,
    year: List<Double>?,
    today: LocalDate,
    lat: Double,
    deltaYesterday: Double,
    deltaWeek: Double,
    jan1: LocalDate,
    event: Astro.SeasonEvent,
    eventTime: Long,
) =
    InsightCard(
        stringResource(R.string.dt_daylight), Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst,
        if (abs(deltaYesterday) < 5) stringResource(R.string.dt_daylight_same)
        else stringResource(R.string.dt_daylight_vs_yesterday, signedMinutes(deltaYesterday)),
        stringResource(R.string.dt_daylight_today, fmt.duration(sun.daylight)) + " " + when {
            abs(deltaWeek) < 60 -> stringResource(R.string.dt_daylight_barely)
            deltaWeek > 0 -> stringResource(R.string.dt_daylight_longer, signedMinutes(deltaWeek))
            else -> stringResource(R.string.dt_daylight_shorter, signedMinutes(deltaWeek))
        },
    ) {
        Gap()
        val values = year
        values?.let { DaylightYearSection(it, today, jan1, event, eventTime, lat, f, fmt) }
    }

/** The year chart and its extremes, shown once the year is computed. */
@Composable
private fun DaylightYearSection(
    values: List<Double>,
    today: LocalDate,
    jan1: LocalDate,
    event: Astro.SeasonEvent,
    eventTime: Long,
    lat: Double,
    f: Forecast,
    fmt: Fmt,
) {
    val longestIdx = remember(values) { values.indices.maxBy { values[it] } }
    val shortestIdx = remember(values) { values.indices.minBy { values[it] } }
    DaylightYearChart(values, today.dayOfYear - 1, Modifier.fillMaxWidth().height(170.dp).padding(horizontal = 14.dp))
    Gap()
    StatChips(
        listOf(
            Triple(
                stringResource(R.string.dt_longest_day),
                fmt.shortDate(jan1.plusDays(longestIdx.toLong())), fmt.duration(values[longestIdx]),
            ),
            Triple(
                stringResource(R.string.dt_shortest_day),
                fmt.shortDate(jan1.plusDays(shortestIdx.toLong())), fmt.duration(values[shortestIdx]),
            ),
            Triple(
                Astro.seasonName(event, lat),
                fmt.shortDate(fmt.localDate(eventTime)), fmt.inDays(eventTime, System.currentTimeMillis() / 1000),
            ),
        ),
    )
}

/** Seasonal highlights: next solstices and equinoxes. */
@Composable
fun SeasonalCard(f: Forecast, fmt: Fmt) {
    val (lat, lon, today) = sunInputs(f, fmt)
    SeasonalContent(f, fmt, lat, lon, today)
}

/** Seasonal highlights card content: the next four season events. */
@Composable
private fun SeasonalContent(f: Forecast, fmt: Fmt, lat: Double, lon: Double, today: LocalDate) =
    SectionCard(stringResource(R.string.dt_seasonal_highlights), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf) {
        // Keyed on today, not just the year: the list is filtered to
        // events still ahead, so a solstice/equinox that has just passed
        // must drop out of the list the same day, not next year.
        val events = remember(today) {
            (Astro.SeasonEvent.entries.map { it to Astro.seasonEvent(today.year, it) } +
                Astro.SeasonEvent.entries.map { it to Astro.seasonEvent(today.year + 1, it) })
                .filter { it.second > System.currentTimeMillis() / 1000 }.take(4)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SeasonalRows(events, f, fmt, lat, lon)
        }
    }

/** One row per upcoming season event. */
@Composable
private fun SeasonalRows(events: List<Pair<Astro.SeasonEvent, Long>>, f: Forecast, fmt: Fmt, lat: Double, lon: Double) =
    events.forEach { (event, time) ->
        val date = fmt.localDate(time)
        FactRow(
            Astro.seasonName(event, lat),
            fmt.shortDate(date),
            stringResource(
                R.string.dt_season_sub, fmt.whenText(time, System.currentTimeMillis() / 1000),
                fmt.duration(Astro.daylight(date, lat, lon, f.zone)),
            ),
            icon = if (event == Astro.SeasonEvent.JUNE_SOLSTICE || event == Astro.SeasonEvent.DECEMBER_SOLSTICE) {
                Icons.Rounded.LightMode
            } else Icons.Rounded.WbTwilight,
            shape = if (event.ordinal % 2 == 0) MaterialShapes.Cookie6Sided else MaterialShapes.Sunny,
        )
    }

/** The sun arc with first light · sunrise · sunset · last light and the daylight summary. */
@Composable
fun SunArcSection(f: Forecast, fmt: Fmt) =
    AppCard(Modifier.fillMaxWidth()) {
        SunArcContent(f, fmt)
    }

/** The sun-arc card content: arc, hero times and the daylight summary. */
@Composable
private fun SunArcContent(f: Forecast, fmt: Fmt) =
    Column(Modifier.padding(vertical = 18.dp)) {
        SunArc(f, Modifier.fillMaxWidth().height(170.dp).padding(horizontal = 18.dp))
        Spacer(Modifier.height(10.dp))
        SunHeroTimes(f, fmt)
        val today = f.today
        if (today != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(R.string.dt_sun_hero_sub, fmt.duration(today.daylight), fmt.duration(today.sunshine)),
                // 15% smaller than bodyLarge, like the rest of the sun-arc card.
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize * 0.85f,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            )
        }
    }

/** Sun path arc for today; the dot marks the sun's position while it is up. */
@Composable
fun SunArc(f: Forecast, modifier: Modifier) {
    val day = f.today ?: return
    // GX-6 (2026-12-10): o ponto do Sol no arco é o relógio do aparelho,
    // não a hora do modelo — com ela, o ponto ficava até 1 h atrás da
    // posição real do Sol. Mesma classe dos defeitos DT e GJ-1.
    val now = System.currentTimeMillis() / 1000
    val scheme = MaterialTheme.colorScheme
    val progress = if (day.sunset > day.sunrise) {
        ((now - day.sunrise).toFloat() / (day.sunset - day.sunrise)).coerceIn(0f, 1f)
    } else 0f
    SunArcCanvas(day.sunrise, day.sunset, now, modifier, scheme, progress)
}

/** The sun-arc canvas: horizon, dashed track, travelled part and the sun dot. */
@Composable
private fun SunArcCanvas(
    sunrise: Long,
    sunset: Long,
    now: Long,
    modifier: Modifier,
    scheme: androidx.compose.material3.ColorScheme,
    progress: Float,
) =
    Canvas(modifier) {
        val pad = 20.dp.toPx()
        val width = size.width - pad * 2
        val baseY = size.height - 12.dp.toPx()
        val height = size.height - 36.dp.toPx()
        fun point(t: Float) = Offset(pad + width * t, baseY - height * sin(Math.PI * t).toFloat())
        drawLine(scheme.outlineVariant, Offset(0f, baseY), Offset(size.width, baseY), 1.dp.toPx())
        val track = Path().apply {
            moveTo(point(0f).x, point(0f).y)
            for (i in 1..80) point(i / 80f).let { lineTo(it.x, it.y) }
        }
        drawPath(track, scheme.outline, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f))))
        if (progress > 0f) {
            val done = Path().apply {
                moveTo(point(0f).x, point(0f).y)
                val steps = (80 * progress).toInt().coerceAtLeast(1)
                for (i in 1..steps) point(progress * i / steps).let { lineTo(it.x, it.y) }
            }
            drawPath(done, Amber, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        }
        if (now in sunrise..sunset) {
            drawCircle(Amber.copy(alpha = 0.25f), 24.dp.toPx(), point(progress))
            drawCircle(Amber, 13.dp.toPx(), point(progress))
        }
    }

/** A small compass showing the sunrise and sunset bearings. */
@Composable
private fun SunCompass(
    riseAz: Double, setAz: Double, modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
    val points = listOf(
        stringResource(R.string.dt_compass_n) to 0f,
        stringResource(R.string.dt_compass_e) to 90f,
        stringResource(R.string.dt_compass_s) to 180f,
        stringResource(R.string.dt_compass_w) to 270f,
    )
    SunCompassCanvas(riseAz, setAz, modifier, scheme, measurer, style, points)
}

/** The compass canvas: ring, cardinal points and the two bearing rays. */
@Composable
private fun SunCompassCanvas(
    riseAz: Double,
    setAz: Double,
    modifier: Modifier,
    scheme: androidx.compose.material3.ColorScheme,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: androidx.compose.ui.text.TextStyle,
    points: List<Pair<String, Float>>,
) =
    Canvas(modifier) {
        val radius = size.minDimension / 2 - 12.dp.toPx()
        val centre = center
        drawCircle(scheme.surfaceContainerHighest, radius + 8.dp.toPx(), centre)
        drawCircle(scheme.outlineVariant, radius, centre, style = Stroke(1.dp.toPx()))
        points.forEach { (label, angle) ->
            val measured = measurer.measure(label, style)
            val radians = Math.toRadians(angle.toDouble() - 90)
            val pos = Offset(
                centre.x + (radius - 10.dp.toPx()) * cos(radians).toFloat(),
                centre.y + (radius - 10.dp.toPx()) * sin(radians).toFloat(),
            )
            drawText(measured, topLeft = Offset(pos.x - measured.size.width / 2, pos.y - measured.size.height / 2))
        }
        fun ray(azimuth: Double, color: Color) {
            if (azimuth.isNaN()) return
            rotate(azimuth.toFloat(), pivot = centre) {
                drawLine(color, centre, Offset(centre.x, centre.y - radius), 4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color, 6.dp.toPx(), Offset(centre.x, centre.y - radius))
            }
        }
        ray(azimuth = riseAz, color = Amber)
        ray(azimuth = setAz, color = Dusk)
        drawCircle(scheme.onSurface, 3.dp.toPx(), centre)
    }

/** The year's daylight curve, with today's position marked. */
@Composable
fun DaylightYearChart(values: List<Double>, todayIdx: Int, modifier: Modifier) {
    values.ifEmpty { return }
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurfaceVariant)
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurface, fontWeight = FontWeight.Bold)
    val ring = cardBackdrop()
    val lineColor = Amber
    val label12h = stringResource(R.string.dt_chart_12h)
    val todayLabel = stringResource(R.string.dt_today)
    DaylightYearCanvas(values, todayIdx, modifier, scheme, measurer, style, labelStyle, ring, lineColor, label12h, todayLabel)
}

/** The daylight curve of one year as a path through the values. */
private fun daylightPath(values: List<Double>, x: (Int) -> Float, y: (Double) -> Float) = Path().apply {
    moveTo(x(0), y(values[0]))
    for (i in 1 until values.size step 2) lineTo(x(i), y(values[i]))
    lineTo(x(values.lastIndex), y(values.last()))
}

/** The daylight-year canvas: reference line, curve, month initials and today. */
@Composable
private fun DaylightYearCanvas(
    values: List<Double>,
    todayIdx: Int,
    modifier: Modifier,
    scheme: androidx.compose.material3.ColorScheme,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    ring: Color,
    lineColor: Color,
    label12h: String,
    todayLabel: String,
) =
    Canvas(modifier) {
        val top = 22.dp.toPx()
        val bottom = size.height - 18.dp.toPx()
        val lo = (values.min() / 3600).toInt().toDouble().coerceAtLeast(0.0)
        val hi = ((values.max() / 3600) + 0.999).toInt().toDouble().coerceAtMost(24.0).coerceAtLeast(lo + 1)
        val x: (Int) -> Float = { i -> i / (values.size - 1f) * size.width }
        val y: (Double) -> Float = { v -> bottom - (((v / 3600) - lo) / (hi - lo)).toFloat() * (bottom - top) }
        // 12 h reference line.
        if (12.0 in lo..hi) {
            val yy = y(12.0 * 3600)
            drawLine(
                scheme.outlineVariant, Offset(0f, yy), Offset(size.width, yy), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )
            val measured = measurer.measure(label12h, style)
            drawText(measured, topLeft = Offset(size.width - measured.size.width, yy - measured.size.height - 2.dp.toPx()))
        }
        val path = daylightPath(values, x, y)
        val fill = Path().apply {
            addPath(path)
            lineTo(size.width, bottom)
            lineTo(0f, bottom)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.30f), Night.copy(alpha = 0.06f)), top, bottom))
        drawPath(path, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        // Month initials.
        val months = (1..12).map { java.time.Month.of(it) }
        var day = 0
        months.forEach { month ->
            val length = month.length(values.size == 366)
            val initial = month.getDisplayName(TextStyle.NARROW, Locale.getDefault())
            val measured = measurer.measure(initial, style)
            drawText(measured, topLeft = Offset(x(day + length / 2) - measured.size.width / 2, bottom + 3.dp.toPx()))
            day += length
        }
        val today = todayIdx.coerceIn(0, values.lastIndex)
        val point = Offset(x(today), y(values[today]))
        drawLine(scheme.primary.copy(alpha = 0.5f), Offset(point.x, top - 6.dp.toPx()), Offset(point.x, bottom), 1.5.dp.toPx())
        drawCircle(ring, 8.dp.toPx(), point)
        drawCircle(scheme.primary, 6.dp.toPx(), point)
        val todayMeasured = measurer.measure(todayLabel, labelStyle)
        drawText(
            todayMeasured,
            topLeft = Offset((point.x - todayMeasured.size.width / 2).coerceIn(0f, size.width - todayMeasured.size.width), 0f),
        )
    }

// ------------------------------------------------------------- Moon

@Composable
fun MoonSections(
    f: Forecast,
    fmt: Fmt,
    pointerFocus: dev.aetheria.data.SkyPointer.SkyTarget? = null,
    onClearPointerFocus: (() -> Unit)? = null,
    // Whether this tab is the visible one — the pointer card's sensors
    // and camera only run while it is (see SkyPointerCard).
    active: Boolean = true,
) =
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MilkyWayCard(f, fmt)
        StargazingCard(f, fmt)
        SkyPointerCard(f, fmt, pointerFocus, onClearPointerFocus, active)
        MoonFactsCard(f, fmt)
    }

/** The moon hero: phase name, illumination line and rise/set times. */
@Composable
fun MoonHeroText(
    f: Forecast, fmt: Fmt,
) {
    val today = fmt.today()
    // GX-6 (2026-12-10): a posição da Lua (altura/rumo) é do relógio do
    // aparelho, não da hora do modelo — a Lua anda 15°/h, por isso a
    // altura e o rumo do herói ficavam até 1 h atrás. Mesma classe dos
    // defeitos DT e GJ-1. Keyed on today as well as f, so the position
    // and the rise/set day move on after midnight even when the forecast
    // has not refreshed yet.
    val state = remember(f, today) { Astro.moonState(System.currentTimeMillis() / 1000, f.latitude, f.lonOr0()) }
    val day = remember(f, today) { Astro.moonDay(today, f.zone, f.latitude, f.lonOr0()) }
    MoonHeroColumn(state, day, fmt)
}

/** The moon hero line: illumination, waxing/waning and position when it is up. */
@Composable
private fun moonLineText(state: Astro.MoonState, fmt: Fmt): String {
    val phase = stringResource(if (state.waxing) R.string.dt_waxing else R.string.dt_waning)
    return if (state.altitude > 0) {
        stringResource(
            R.string.dt_moon_line_up, pctOf(state.illumination), phase,
            state.altitude.roundToInt(), WeatherInfo.compass(state.azimuth),
        )
    } else stringResource(R.string.dt_moon_line_down, pctOf(state.illumination), phase)
}

/** The moon hero column: name, line and the rise/set row. */
@Composable
private fun MoonHeroColumn(state: Astro.MoonState, day: Astro.MoonDay, fmt: Fmt) =
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(state.name, style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            moonLineText(state, fmt),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        MoonRiseSetRow(day, fmt)
    }

/** The moonrise and moonset times. */
@Composable
private fun MoonRiseSetRow(day: Astro.MoonDay, fmt: Fmt) =
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        TimeCol(
            stringResource(R.string.dt_moonrise),
            if (day.rise != 0L) fmt.time(day.rise) else if (day.alwaysUp) stringResource(R.string.dt_up_all_day) else "–",
            Modifier.weight(1f), Alignment.Start, big = true,
        )
        TimeCol(
            stringResource(R.string.dt_moonset),
            if (day.set != 0L) fmt.time(day.set) else if (day.alwaysDown) stringResource(R.string.dt_down_all_day) else "–",
            Modifier.weight(1f), Alignment.End, big = true,
        )
    }

/**
 * Same tiles as [StatChips] (DetailKit.kt), but labels, values and
 * subtitles wrap onto the next line instead of being cut with ellipses.
 * Only the Milky Way and stargazing cards use it — the shared StatChips
 * stays untouched for the other cards.
 */
@Composable
private fun StatChipsWrap(items: List<Triple<String, String, String?>>, modifier: Modifier = Modifier, perRow: Int = 3) =
    // Equal tiles, equal side margins (the user, 2026-12-13): a
    // FlowRow sized each tile by its text, so the last tile came out
    // narrower and the right margin read double the left. Chunked
    // rows with equal weights keep every tile the same width and the
    // set centred between the card's 18 dp margins.
    Column(
        modifier.padding(horizontal = 18.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (label, value, sub) -> StatChipWrap(label, value, sub, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

/** One wrapping stat tile: label, value and an optional subtitle. */
@Composable
private fun StatChipWrap(label: String, value: String, sub: String?, modifier: Modifier = Modifier) =
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMediumEmphasized)
            StatChipSub(sub)
        }
    }

/** The subtitle of a wrapping stat tile, shown only when present. */
@Composable
private fun StatChipSub(sub: String?) {
    if (!sub.isNullOrEmpty()) Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Tonight's Milky Way window (and the next one, up to 90 days out) from the cache. */
@Composable
private fun milkyWayState(f: Forecast): androidx.compose.runtime.State<Pair<Insights.MilkyWayNight?, Pair<LocalDate, Astro.MilkyWay>?>?> {
    // P4 (2026-12-10): the key carries the hour bucket too — milkyWay
    // reads the device clock inside (Insights, M11-A), so with `f` alone
    // a finished window kept showing as "tonight" past its end until the
    // next forecast refresh.
    val hour = TabComputeCache.hourBucket(System.currentTimeMillis() / 1000)
    return produceState<Pair<Insights.MilkyWayNight?, Pair<LocalDate, Astro.MilkyWay>?>?>(
        initialValue = TabComputeCache.peek("milky-way", f to hour), f, hour,
    ) {
        value = TabComputeCache.getOrCompute("milky-way", f to hour) { computeMilkyWay(f) }
    }
}

/** Tonight's Milky Way window (and the next one) on a background thread. */
private suspend fun computeMilkyWay(f: Forecast) =
    withContext(Dispatchers.Default) {
        val tonight = Insights.milkyWay(f)
        tonight to if (tonight == null) Insights.milkyWayNext(f) else null
    }

/** The Milky Way tonight: window, best time and moonlight — or the next window. */
@Composable
fun MilkyWayCard(f: Forecast, fmt: Fmt) {
    // Tonight's Milky Way and the search for the next window (up to 90
    // days) run in the background — done in remember on the main thread
    // they delayed opening Lume. Cached across tab switches.
    val data by milkyWayState(f)
    val tonight = data?.first
    val next = data?.second
    MilkyWayContent(data, tonight, next, f, fmt)
}

/** The Milky Way card body: loading, tonight's window, the next window or none. */
@Composable
private fun MilkyWayContent(
    data: Pair<Insights.MilkyWayNight?, Pair<LocalDate, Astro.MilkyWay>?>?,
    tonight: Insights.MilkyWayNight?,
    next: Pair<LocalDate, Astro.MilkyWay>?,
    f: Forecast,
    fmt: Fmt,
) =
    when {
        data == null -> InsightCard(
            stringResource(R.string.dt_milky_way), Icons.Rounded.DarkMode, MaterialShapes.Gem,
            stringResource(R.string.a3feat_calc_loading), "",
        ) {}
        tonight != null -> InsightCard(
            stringResource(R.string.dt_milky_way), Icons.Rounded.DarkMode, MaterialShapes.Gem,
            tonight.sentence, "",
        ) {
            Gap()
            MilkyWayTonightChips(tonight, fmt)
        }
        next != null -> {
            val (nextDate, window) = next
            InsightCard(
                stringResource(R.string.dt_milky_way), Icons.Rounded.DarkMode, MaterialShapes.Gem,
                stringResource(R.string.dt_mw_none_tonight),
                stringResource(R.string.dt_mw_next, fmt.shortDate(nextDate)),
            ) {
                Gap()
                MilkyWayNextChips(window, f, fmt)
            }
        }
        else -> InsightCard(
            stringResource(R.string.dt_milky_way), Icons.Rounded.DarkMode, MaterialShapes.Gem,
            stringResource(R.string.dt_mw_none_tonight),
            stringResource(R.string.dt_mw_none_90),
        ) {}
    }

/** Tonight's Milky Way chips: window, best time and clouds. */
@Composable
private fun MilkyWayTonightChips(tonight: Insights.MilkyWayNight, fmt: Fmt) =
    StatChipsWrap(
        listOf(
            Triple(
                stringResource(R.string.dt_mw_up),
                "${fmt.time(tonight.window.start)}–${fmt.time(tonight.window.end)}",
                stringResource(R.string.dt_mw_above_horizon),
            ),
            Triple(
                stringResource(R.string.dt_best_time), fmt.time(tonight.window.best),
                "${tonight.window.bestAltitude.roundToInt()}° ${WeatherInfo.compass(tonight.window.bestAzimuth)}",
            ),
            Triple(
                stringResource(R.string.dt_clouds),
                if (tonight.cloud.isNaN()) "–" else "${tonight.cloud.roundToInt()}%",
                stringResource(R.string.dt_average_tonight),
            ),
        ),
    )

/** The next Milky Way window's chips: window, best time and moonlight. */
@Composable
private fun MilkyWayNextChips(window: Astro.MilkyWay, f: Forecast, fmt: Fmt) =
    StatChipsWrap(
        listOf(
            Triple(
                stringResource(R.string.dt_mw_up),
                "${fmt.time(window.start)}–${fmt.time(window.end)}",
                stringResource(R.string.dt_mw_above_horizon),
            ),
            Triple(
                stringResource(R.string.dt_best_time), fmt.time(window.best),
                "${window.bestAltitude.roundToInt()}° ${WeatherInfo.compass(window.bestAzimuth)}",
            ),
            Triple(
                stringResource(R.string.dt_moonlight),
                pctOf(Astro.moonState(window.best, f.latitude, f.lonOr0()).illumination),
                stringResource(R.string.dt_average_tonight),
            ),
        ),
    )

/** Tonight's stargazing rating from the cache, computed on a background thread. */
@Composable
private fun stargazingState(f: Forecast): androidx.compose.runtime.State<Insights.Stargazing?> {
    // P4 (2026-12-10): the key carries the hour bucket too — stargazing
    // reads the device clock inside (Insights, M11-A), so with `f` alone
    // a finished night kept its rating past dawn until the next forecast
    // refresh.
    val hour = TabComputeCache.hourBucket(System.currentTimeMillis() / 1000)
    return produceState<Insights.Stargazing?>(
        initialValue = TabComputeCache.peek("stargazing", f to hour), f, hour,
    ) {
        value = TabComputeCache.getOrCompute("stargazing", f to hour) { computeStargazing(f) }
    }
}

/** Tonight's stargazing rating on a background thread. */
private suspend fun computeStargazing(f: Forecast) =
    withContext(Dispatchers.Default) { Insights.stargazing(f) }

@Composable
fun StargazingCard(f: Forecast, fmt: Fmt) {
    // The night's rating runs in the background — done in remember on the
    // main thread it delayed opening Lume. While it calculates, the card
    // does not appear (as when there was no rating). Cached across tab
    // switches.
    val rating by stargazingState(f)
    val s = rating ?: return
    val colors = listOf(Color(0xFF4CAF50), Color(0xFF35C7B0), Color(0xFFFFC107), Color(0xFF9AA6B5))
    StargazingContent(s, colors, fmt)
}

/** The stargazing card content: level scale and condition chips. No headline/body here: the hero above already shows the rating and the one-line sentence. This card adds only the breakdown (scale + chips). */
@Composable
private fun StargazingContent(s: Insights.Stargazing, colors: List<Color>, fmt: Fmt) =
    SectionCard(
        stringResource(R.string.dt_stargazing_tonight), Icons.Rounded.AutoAwesome, MaterialShapes.Sunny,
    ) {
        Gap()
        LevelScale(
            colors.reversed(), 3 - s.level,
            labels = listOf(
                stringResource(R.string.dt_star_lvl_poor), stringResource(R.string.dt_star_lvl_fair),
                stringResource(R.string.dt_star_lvl_good), stringResource(R.string.dt_star_lvl_excellent),
            ),
        )
        Gap()
        StatChipsWrap(
            listOf(
                Triple(
                    stringResource(R.string.dt_clouds),
                    if (s.cloud.isNaN()) "–" else "${s.cloud.roundToInt()}%",
                    stringResource(R.string.dt_average_tonight),
                ),
                Triple(
                    stringResource(R.string.dt_moonlight), pctOf(s.moonIllumination),
                    if (s.moonUp < 0.1) stringResource(R.string.dt_moon_down)
                    else stringResource(R.string.dt_moon_up_pct, (s.moonUp * 100).roundToInt()),
                ),
                Triple(
                    stringResource(R.string.dt_best_time),
                    if (s.best != 0L) fmt.time(s.best) else "–",
                    stringResource(R.string.dt_dark_from, fmt.time(s.darkStart)),
                ),
            ),
        )
    }

/** Moon facts: next full/new moon, distance and current position. */
@Composable
fun MoonFactsCard(f: Forecast, fmt: Fmt) {
    // GX-6 (2026-12-10): a posição da Lua e as próximas fases contam-se
    // a partir do relógio do aparelho, não da hora do modelo — com ela, a
    // altura/rumo ficavam até 1 h atrás e a data do nascer/pôr podia ser a
    // de ontem. Mesma classe dos defeitos DT e GJ-1. Keyed on today as
    // well as f, so the position, the rise/set day and the next phases
    // move on after midnight even when the forecast has not refreshed yet.
    val now = System.currentTimeMillis() / 1000
    val today = fmt.localDate(now)
    val state = remember(f, today) { Astro.moonState(now, f.latitude, f.lonOr0()) }
    val day = remember(f, today) { Astro.moonDay(today, f.zone, f.latitude, f.lonOr0()) }
    val full = remember(f, today) { Astro.nextFullMoon(now) }
    val new = remember(f, today) { Astro.nextNewMoon(now) }
    MoonFactsContent(f, fmt, state, day, full, new, now)
}

/** Moon facts card content: rise/set, illumination, next phases, distance, position. */
@Composable
private fun MoonFactsContent(f: Forecast, fmt: Fmt, state: Astro.MoonState, day: Astro.MoonDay, full: Long, new: Long, now: Long) =
    SectionCard(stringResource(R.string.dt_moon_facts), Icons.Rounded.DarkMode, MaterialShapes.Cookie9Sided) {
        MoonFactsColumn(f, fmt, state, day, full, new, now)
    }

/** The moon facts rows: rise/set, illumination, next phases, distance, position. */
@Composable
private fun MoonFactsColumn(f: Forecast, fmt: Fmt, state: Astro.MoonState, day: Astro.MoonDay, full: Long, new: Long, now: Long) =
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FactRow(stringResource(R.string.dt_moonrise), if (day.rise != 0L) fmt.time(day.rise) else if (day.alwaysUp) stringResource(R.string.dt_up_all_day) else "–", null, Icons.Rounded.Nightlight, MaterialShapes.Circle)
        FactRow(stringResource(R.string.dt_moonset), if (day.set != 0L) fmt.time(day.set) else if (day.alwaysDown) stringResource(R.string.dt_down_all_day) else "–", null, Icons.Rounded.Bedtime, MaterialShapes.Cookie6Sided)
        FactRow(stringResource(R.string.w_tile_moon_illuminated), pctOf(state.illumination), null, Icons.Rounded.DarkMode, MaterialShapes.Pill)
        FactRow(
            stringResource(R.string.dt_next_full_moon), fmt.dateOf(full),
            stringResource(R.string.dt_dot_pair, fmt.inDays(full, now).replaceFirstChar { it.uppercase() }, fmt.time(full)),
            Icons.Rounded.Nightlight, MaterialShapes.Circle,
        )
        FactRow(
            stringResource(R.string.dt_next_new_moon), fmt.dateOf(new),
            stringResource(R.string.dt_dot_pair, fmt.inDays(new, now).replaceFirstChar { it.uppercase() }, fmt.time(new)),
            Icons.Rounded.Bedtime, MaterialShapes.Cookie6Sided,
        )
        FactRow(
            stringResource(R.string.dt_distance), fmt.km(state.distanceKm),
            moonDistanceSub(state),
            Icons.Rounded.Straighten, MaterialShapes.Pill,
        )
        FactRow(
            stringResource(R.string.dt_position_now),
            if (state.altitude > 0) "${state.altitude.roundToInt()}° ${WeatherInfo.compass(state.azimuth)}"
            else stringResource(R.string.dt_below_horizon),
            stringResource(R.string.dt_alt_compass), Icons.Rounded.Explore, MaterialShapes.Gem,
        )
    }

/** The distance subtitle: perigee, apogee or average. */
@Composable
private fun moonDistanceSub(state: Astro.MoonState): String = when {
    state.distanceKm < 362_000 -> stringResource(
        if (abs(state.phase - 0.5) < 0.04) R.string.dt_moon_perigee_super else R.string.dt_moon_perigee,
    )
    state.distanceKm > 402_000 -> stringResource(R.string.dt_moon_apogee)
    else -> stringResource(R.string.dt_moon_avg_distance)
}

/** The next 30 nights: moon phase and illumination for each night. */
@Composable
fun MoonCalendar(f: Forecast, fmt: Fmt) {
    val start = fmt.today()
    MoonCalendarContent(start, f, fmt)
}

/** The next 30 nights: one column per night with phase and illumination. */
@Composable
private fun MoonCalendarContent(start: LocalDate, f: Forecast, fmt: Fmt) =
    SectionCard(pluralStringResource(R.plurals.dt_next_nights, 30, 30), Icons.Rounded.CalendarMonth, MaterialShapes.Cookie9Sided) {
        MoonCalendarRow(start, f, fmt)
    }

/** The scrollable row of the next 30 nights. */
@Composable
private fun MoonCalendarRow(start: LocalDate, f: Forecast, fmt: Fmt) =
    Row(
        Modifier.horizontalScroll(rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }).padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 30 moon states, computed once per start/zone — before, every
        // recomposition of the card recomputed all 30 on the main thread.
        val nights = remember(start, f.zone) {
            (0 until 30).map { i ->
                val date = start.plusDays(i.toLong())
                val epoch = date.atTime(22, 0).atZone(f.zone).toEpochSecond()
                val moon = WeatherInfo.moon(epoch)
                Triple(date, moon.phase, moon.illumination)
            }
        }
        nights.forEachIndexed { i, (date, phase, illumination) ->
            MoonDayColumn(date, phase, illumination, i == 0, f.latitude < 0, fmt)
        }
    }

/** One night of the moon calendar: label, phase disc and illumination. */
@Composable
private fun MoonDayColumn(
    date: LocalDate,
    phase: Double,
    illumination: Double,
    isTonight: Boolean,
    southern: Boolean,
    fmt: Fmt,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(52.dp)) {
        Text(
            if (isTonight) stringResource(R.string.dt_tonight) else fmt.shortDate(date),
            style = MaterialTheme.typography.labelSmall, maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        MoonPhase(phase, southern, Modifier.size(40.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            "${(illumination * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
