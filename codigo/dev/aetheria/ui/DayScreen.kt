@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.ColorScheme
import androidx.compose.animation.fadeIn
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.WbSunny
import dev.aetheria.L
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.WbTwilight
import dev.aetheria.R
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.ViewTimeline
import dev.aetheria.data.Astro
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.data.Day
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.FilledTonalIconButton
import dev.aetheria.data.Forecast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Icon
import dev.aetheria.data.Hour
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialShapes
import dev.aetheria.data.Indices
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import dev.aetheria.data.Insights
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Surface
import dev.aetheria.data.Settings
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.Text
import dev.aetheria.data.Sky
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import dev.aetheria.data.WeatherInfo
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import dev.aetheria.ui.components.AppCard
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.LaunchedEffect
import dev.aetheria.ui.components.ConnectedChoice
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import dev.aetheria.ui.components.HourlyGraph
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.mutableStateOf
import dev.aetheria.ui.components.HourlyMetric
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.remember
import dev.aetheria.ui.components.LocalCardRounding
import dev.aetheria.ui.components.LocalTileShape
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.saveable.rememberSaveable
import dev.aetheria.ui.components.MoonPhase
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.setValue
import dev.aetheria.ui.components.MorphingBlob
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Alignment
import dev.aetheria.ui.components.SectionCard
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import dev.aetheria.ui.components.ShapeBadge
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Color
import dev.aetheria.ui.components.WeatherIcon
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.graphics.vector.ImageVector
import dev.aetheria.ui.components.glassBorderOr
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.text.font.FontWeight
import dev.aetheria.ui.components.glassContentColor
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.text.style.TextOverflow
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.glassTintedOr
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.res.stringResource
import dev.aetheria.ui.components.heroColors
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import dev.aetheria.ui.detail.snow
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import androidx.compose.material.icons.Icons
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import androidx.compose.material.icons.rounded.Air
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material.icons.rounded.Cloud
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.rounded.Compress
import java.time.format.TextStyle
import androidx.compose.material.icons.rounded.DarkMode
import java.util.Locale
import androidx.compose.material.icons.rounded.DeviceThermostat
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.Grain

/*
 * One day in detail: the hero with the day's extremes, the through-the-day
 * graph, the grid of stat tiles, the sun and moon card and the hour-by-hour
 * list. The stat tiles are built from a list of specs (see DayStatSpec)
 * instead of a hand-written ladder of layout calls, so adding or moving a
 * tile means editing data, not layout.
 */

private val RainBlue = Color(74, 158, 255)

/** One day in detail: hero, hourly graph, stat tiles and the hour-by-hour list. */
@Composable
fun DayScreen(
    forecast: Forecast, settings: Settings, index: Int,
    onSelectDay: (Int) -> Unit, onBack: () -> Unit,
) {
    val fmt = remember(settings, forecast.zone) { Fmt(s = settings, zone = forecast.zone) }
    val days = forecast.daily
    // A forecast always carries days (the parser rejects an empty one),
    // but a day index arriving from a widget/notification must never be
    // able to crash this screen if that ever changes.
    if (days.isEmpty()) return
    val selected = index.coerceIn(0, days.lastIndex)
    val firstDate = days.first().date
    DayScreenContent(days, selected, firstDate, onBack, fmt, forecast, onSelectDay)
}

/** The day screen's column: header, day strip and the animated day content. */
@Composable
private fun DayScreenContent(
    days: List<Day>,
    selected: Int,
    firstDate: LocalDate,
    onBack: () -> Unit,
    fmt: Fmt,
    forecast: Forecast,
    onSelectDay: (Int) -> Unit,
) =
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        val enter = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val exit = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        DayHeader(days = days, selected = selected, firstDate = firstDate, onBack = onBack)
        DayStrip(days, selected, fmt, onSelectDay)
        AnimatedContent(
            targetState = selected,
            transitionSpec = { fadeIn(enter) togetherWith fadeOut(exit) },
            label = "day",
        ) { dayIndex ->
            DayContent(forecast, days[dayIndex], fmt)
        }
    }

/** Back button plus the animated title of the selected day. */
@Composable
private fun DayHeader(days: List<Day>, selected: Int, firstDate: LocalDate, onBack: () -> Unit) =
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.size(TopCircleButtonSize).touchPhysics()) {
            Icon(imageVector = Icons.Rounded.ChevronLeft, contentDescription = stringResource(R.string.dt_back), modifier = Modifier.size(TopCircleIconSize))
        }
        Spacer(modifier = Modifier.width(12.dp))
        AnimatedContent(
            targetState = selected,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "title",
        ) { dayIndex ->
            DayTitleColumn(days[dayIndex], firstDate)
        }
    }

/** The two title lines of the day header: day name and full date. */
@Composable
private fun DayTitleColumn(day: Day, firstDate: LocalDate) =
    Column {
        Text(
            text = dayTitle(day.date, firstDate),
            style = MaterialTheme.typography.headlineSmallEmphasized,
        )
        Text(
            text = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()).format(day.date),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** "Today" / "Tomorrow" for the first two days, the weekday name after that. */
@Composable
private fun dayTitle(date: LocalDate, firstDate: LocalDate): String = when (date) {
    firstDate -> stringResource(R.string.dt_today)
    firstDate.plusDays(1) -> stringResource(R.string.dt_tomorrow)
    else -> date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
}

/** Horizontal strip of days; the selected day scrolls into view. */
@Composable
private fun DayStrip(days: List<Day>, selected: Int, fmt: Fmt, onSelect: (Int) -> Unit) {
    val stripState = rememberLazyListState()
    val firstDate = days.first().date
    LaunchedEffect(selected) {
        stripState.animateScrollToItem((selected - 1).coerceAtLeast(0))
    }
    val stripPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    DayStripRow(days, selected, firstDate, fmt, onSelect, stripState, stripPadding)
}

/** The horizontally scrolling row of day chips. */
@Composable
private fun DayStripRow(
    days: List<Day>,
    selected: Int,
    firstDate: LocalDate,
    fmt: Fmt,
    onSelect: (Int) -> Unit,
    stripState: androidx.compose.foundation.lazy.LazyListState,
    stripPadding: PaddingValues,
) =
    LazyRow(
        state = stripState,
        contentPadding = stripPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(days, key = { _, day -> day.date.toString() }) { idx, day -> DayChip(day, day.date == firstDate, idx == selected, fmt) { onSelect(idx) } }
    }

/** One day in the strip: name, date, icon, high and low. */
@Composable
private fun DayChip(day: Day, isToday: Boolean, isSelected: Boolean, fmt: Fmt, onClick: () -> Unit) {
    val corner by animateDpAsState(
        targetValue = if (isSelected) 22.dp else 32.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "c",
    )
    val background by animateColorAsState(
        targetValue = if (isSelected) {
            // Tinted, not plain glassOr: selected and unselected were
            // the same neutral glass, so the chosen day vanished.
            glassTintedOr(MaterialTheme.colorScheme.primary)
        } else {
            glassOr(MaterialTheme.colorScheme.surfaceContainerHigh)
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "bg",
    )
    // With glass on, the chip background turns to glass, so the label colour
    // follows the surface instead of the tinted container, in both themes.
    val foreground = if (isSelected) {
        glassContentColor(MaterialTheme.colorScheme.onPrimary)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    DayChipSurface(day, isToday, fmt, onClick, corner, background, foreground)
}

/** The tappable surface of a day chip, with its column of labels and icon. */
@Composable
private fun DayChipSurface(
    day: Day,
    isToday: Boolean,
    fmt: Fmt,
    onClick: () -> Unit,
    corner: Dp,
    background: Color,
    foreground: Color,
) =
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = background,
        contentColor = foreground,
        border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
    ) {
        Column(
            modifier = Modifier.width(64.dp).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isToday) {
                    stringResource(R.string.dt_today)
                } else {
                    day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0])
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = foreground.copy(alpha = 0.75f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            WeatherIcon(day.code, true, Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(6.dp))
            DayChipTemps(day, fmt, foreground)
        }
    }

/** The high and low temperatures at the bottom of a day chip. */
@Composable
private fun DayChipTemps(day: Day, fmt: Fmt, foreground: Color) {
    Text(text = fmt.temp(day.max), style = MaterialTheme.typography.titleSmallEmphasized)
    Text(
        text = fmt.temp(day.min),
        style = MaterialTheme.typography.labelMedium,
        color = foreground.copy(alpha = 0.7f),
    )
}

// ---- small numeric helpers ----

/** Mean of the values that are actually present; NaN when there are none. */
private fun List<Double>.meanPresent(): Double =
    filter { !it.isNaN() }.takeIf { it.isNotEmpty() }?.average() ?: Double.NaN

private fun List<Double>.lowestPresent(): Double =
    filter { !it.isNaN() }.minOrNull() ?: Double.NaN

private fun List<Double>.highestPresent(): Double =
    filter { !it.isNaN() }.maxOrNull() ?: Double.NaN

/** Whether this hour covers the moment [now] (its 60-minute slot). */
private fun Hour.covers(now: Long): Boolean = time <= now && now < time + 3600

// ---- day content ----

@Composable
private fun DayContent(forecast: Forecast, day: Day, fmt: Fmt) {
    val hours = remember(forecast, day) { forecast.hourlyAll.filter { hour -> fmt.localDate(hour.time) == day.date } }
    var metric: HourlyMetric by rememberSaveable { mutableStateOf(HourlyMetric.TEMP) }
    DayContentList(forecast, day, hours, fmt, metric, { metric = it })
}

/** The scrolling list of a day: hero, graph, stats, hour rows and source note. */
@Composable
private fun DayContentList(
    forecast: Forecast,
    day: Day,
    hours: List<Hour>,
    fmt: Fmt,
    metric: HourlyMetric,
    onMetric: (HourlyMetric) -> Unit,
) = run {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp,
        ),
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val columnWidth = Modifier.widthIn(max = 720.dp).fillMaxWidth()
        val hasHours = hours.isNotEmpty()
        item(key = "hero") { DayHero(day, hours, fmt, columnWidth) }

        if (hasHours) item(key = "graph") { ThroughDayCard(hours, fmt, metric, onMetric, columnWidth) }

        item(key = "stats") { Box(columnWidth) { DayStats(forecast, day, hours, fmt) } }

        if (hasHours) {
            item(key = "hhdr") { HourListHeader(columnWidth) }
            // GR-1 (2026-12-10): a hora destacada é a do relógio do
            // aparelho, não forecast.current.time — a hora do modelo
            // (até ~1 h velha; com cache desatualizado, dias) destacava
            // uma hora passada. Mesma classe dos defeitos DT, GJ-1 e GQ-1.
            val nowSec = System.currentTimeMillis() / 1000
            itemsIndexed(hours, key = { _, h -> "h${h.time}" }) { idx, h -> HourRow(h, fmt, idx, hours.size, columnWidth, highlight = h.covers(nowSec)) }
        }

        item(key = "src") { SourceNote(scheme) }
    }
}

/** Small print at the bottom: where the hourly data comes from. */
@Composable
private fun SourceNote(scheme: ColorScheme) {
    Text(
        text = stringResource(R.string.dt_hourly_source),
        modifier = Modifier.padding(top = 4.dp),
        color = scheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
    )
}

/** The through-the-day graph card with its metric picker. */
@Composable
private fun ThroughDayCard(
    hours: List<Hour>,
    fmt: Fmt,
    metric: HourlyMetric,
    onMetric: (HourlyMetric) -> Unit,
    width: Modifier,
) =
    Box(width) {
        ThroughDaySection(hours, fmt, metric, onMetric)
    }

/** The section card of the through-the-day graph: metric picker plus graph. */
@Composable
private fun ThroughDaySection(
    hours: List<Hour>,
    fmt: Fmt,
    metric: HourlyMetric,
    onMetric: (HourlyMetric) -> Unit,
) =
    SectionCard(
        title = stringResource(R.string.dt_through_the_day),
        icon = Icons.Rounded.Schedule,
        shape = MaterialShapes.Cookie4Sided,
    ) {
        ConnectedChoice(
            options = HourlyMetric.entries,
            selected = metric,
            label = { it.label },
            onSelect = onMetric,
            modifier = Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        HourlyGraph(hours, fmt, metric, firstIsNow = false)
    }

/** Heading above the hour-by-hour list. */
@Composable
private fun HourListHeader(width: Modifier) =
    Row(
        modifier = width.padding(top = 6.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeBadge(Icons.Rounded.ViewTimeline, MaterialShapes.Pill, size = 32.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            style = MaterialTheme.typography.titleMediumEmphasized,
            text = stringResource(R.string.dt_hour_by_hour),
        )
    }

// ---- hero ----

@Composable
private fun DayHero(day: Day, hours: List<Hour>, fmt: Fmt, modifier: Modifier) {
    val sky = WeatherInfo.sky(day.code)
    val blob = heroColors(sky, true).first
    DayHeroColumn(day, hours, fmt, modifier, sky, blob)
}

/** The hero's column: temperatures and icon on top, one-line summary below. */
@Composable
private fun DayHeroColumn(
    day: Day,
    hours: List<Hour>,
    fmt: Fmt,
    modifier: Modifier,
    sky: Sky,
    blob: Color,
) =
    Column(modifier = modifier.padding(horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeroTemperatures(day, fmt, Modifier.weight(1f))
            HeroIcon(day, sky, blob)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = daySummary(day, hours, fmt),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }

/** Condition, high/low and the feels-like range on the left of the hero. */
@Composable
private fun HeroTemperatures(d: Day, fmt: Fmt, modifier: Modifier = Modifier) =
    Column(modifier = modifier) {
        Text(text = WeatherInfo.describe(d.code), style = MaterialTheme.typography.titleLargeEmphasized)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = fmt.temp(d.max),
                style = MaterialTheme.typography.displayLargeEmphasized.copy(
                    fontSize = 84.sp,
                    lineHeight = 88.sp,
                    letterSpacing = (-3).sp,
                ),
            )
            Text(
                text = " / ${fmt.temp(d.min)}",
                modifier = Modifier.padding(bottom = 14.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        Text(
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            text = stringResource(R.string.dt_feels_like_range, fmt.temp(d.feelsMax), fmt.temp(d.feelsMin)),
        )
    }

/** Morphing blob with the animated condition icon on the right of the hero. */
@Composable
private fun HeroIcon(d: Day, sky: Sky, blob: Color) =
    Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
        MorphingBlob(blobShapes(sky), blob, Modifier.matchParentSize())
        WeatherIcon(d.code, true, Modifier.size(88.dp), animated = true)
    }

/** Clear skies get sunny shapes, anything else gets cloudy ones. */
private fun blobShapes(sky: Sky): List<RoundedPolygon> =
    if (sky == Sky.CLEAR || sky == Sky.PARTLY) {
        listOf(MaterialShapes.SoftBurst, MaterialShapes.Sunny, MaterialShapes.Cookie12Sided)
    } else {
        listOf(MaterialShapes.Cookie7Sided, MaterialShapes.Cookie9Sided, MaterialShapes.Clover8Leaf)
    }

// ---- one-line day summary ----

private fun StringBuilder.addSentence(sentence: String) {
    if (isNotEmpty()) append(' ')
    append(sentence)
}

private fun daySummary(d: Day, hours: List<Hour>, fmt: Fmt): String =
    StringBuilder().apply {
        rainSentence(d, hours, fmt)?.let { addSentence(it) }
        extremesSentence(hours, fmt)?.let { addSentence(it) }
        windSentence(d, fmt)?.let { addSentence(it) }
    }.toString()

private fun rainSentence(d: Day, hours: List<Hour>, fmt: Fmt): String? {
    val wet = hours.filter { hour -> !hour.precipProb.isNaN() && hour.precipProb >= 40 }
    if (wet.isEmpty()) {
        return if (!d.precipProbMax.isNaN() && d.precipProbMax < 20) L.s(R.string.dt_day_dry) else null
    }
    val from = fmt.hour(wet.first().time)
    val until = fmt.hour(wet.last().time + 3600)
    val sentence = if (!d.precipSum.isNaN() && d.precipSum > 0) {
        L.s(R.string.dt_day_precip_likely_total, from, until, fmt.precip(d.precipSum))
    } else {
        L.s(R.string.dt_day_precip_likely, from, until)
    }
    return sentence
}

private fun extremesSentence(hours: List<Hour>, fmt: Fmt): String? {
    val warmest = hours.filter { hour -> !hour.temp.isNaN() }.maxByOrNull { hour -> hour.temp }
    val coldest = hours.filter { hour -> !hour.temp.isNaN() }.minByOrNull { hour -> hour.temp }
    if (warmest == null || coldest == null) return null
    return L.s(R.string.dt_day_warmest, fmt.hour(warmest.time), fmt.hour(coldest.time))
}

private fun windSentence(d: Day, fmt: Fmt): String? {
    if (d.windMax.isNaN()) return null
    val direction = WeatherInfo.compass(d.windDir)
    val sentence = if (!d.gustMax.isNaN() && d.gustMax > d.windMax) {
        L.s(R.string.dt_day_wind_gusts, fmt.wind(d.windMax), direction, fmt.wind(d.gustMax))
    } else {
        L.s(R.string.dt_day_wind, fmt.wind(d.windMax), direction)
    }
    return sentence
}

// ---- stats grid, built from data ----

/** Everything one stat tile needs, already formatted. */
private data class DayStatSpec(
    val title: String,
    val icon: ImageVector,
    val shape: RoundedPolygon,
    val value: String,
    val unit: String,
    val caption: String,
)

private val InnerCorner = 10.dp

@Composable
private fun DayStats(forecast: Forecast, day: Day, hours: List<Hour>, fmt: Fmt) =
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val specs = dayStatSpecs(forecast, day, hours, fmt)
        specs.chunked(2).forEach { (first, second) ->
            StatPair(first, second)
        }
        Spacer(modifier = Modifier.height(8.dp))
        SunMoon(forecast, day, fmt)
    }

/** The twelve tiles, in display order. */
@Composable
private fun dayStatSpecs(f: Forecast, d: Day, hours: List<Hour>, fmt: Fmt): List<DayStatSpec> {
    val humidity = hours.map { it.humidity }
    val dewPoints = hours.map { it.dewPoint }
    val pressures = hours.map { it.pressure }
    val visibilities = hours.map { it.visibility }
    val clouds = hours.map { it.cloudCover }
    val uvWindow = remember(f, d) { Indices.uvWindow(f, d.date) }
    val humidityDay = remember(f, d) { Insights.humidityDay(f, d.date) }
    val missing = "–"
    return listOf(
        precipitationSpec(d, fmt),
        windSpec(d, fmt),
        uvSpec(d, fmt, uvWindow),
        sunshineSpec(d, fmt),
        humiditySpec(humidity, fmt, missing),
        dewPointSpec(dewPoints, humidity, humidityDay, fmt),
        pressureSpec(pressures, fmt),
        visibilitySpec(visibilities, fmt),
        cloudSpec(clouds, fmt, missing),
        feelsLikeSpec(d, fmt),
        fireSpec(hours, fmt, missing),
        coolingSpec(hours, d, fmt),
    )
}

/** "12.4 mm" -> ("12.4", "mm"); a bare value has no unit part. */
private fun splitValueUnit(formatted: String): Pair<String, String> =
    formatted.substringBefore(' ') to formatted.substringAfter(' ', "")

private fun captionParts(vararg parts: String?): String =
    parts.filterNotNull().joinToString(" · ")

/** The precipitation tile: expected rain, with what fell so far and what is still to come. */
@Composable
private fun precipitationSpec(d: Day, fmt: Fmt): DayStatSpec {
    val (amount, unit) = splitValueUnit(fmt.precip(d.precipSum))
    val notes = captionParts(
        d.precipProbMax.takeIf { !it.isNaN() }?.let { stringResource(R.string.dt_pct_chance, it.roundToInt()) },
        d.precipHours.takeIf { !it.isNaN() && it > 0 }?.let { stringResource(R.string.dt_hours_of_rain, it.roundToInt()) },
        d.snowfallSum.takeIf { !it.isNaN() && it >= 0.1 }?.let { stringResource(R.string.dt_amount_of_snow, fmt.snow(it)) },
    )
    return DayStatSpec(
        title = stringResource(R.string.dt_precipitation),
        icon = Icons.Rounded.Grain,
        shape = MaterialShapes.Clover8Leaf,
        value = amount,
        unit = unit,
        caption = notes,
    )
}

/** The wind tile: strongest wind, with a gust caption when gusts beat it. */
@Composable
private fun windSpec(d: Day, fmt: Fmt): DayStatSpec {
    val gusty = !d.gustMax.isNaN() && d.gustMax > d.windMax
    val caption = if (gusty) {
        stringResource(
            R.string.dt_day_wind_caption_gusts,
            fmt.wind(d.gustMax),
            WeatherInfo.compass(d.windDir),
            WeatherInfo.beaufort(d.windMax),
        )
    } else {
        stringResource(
            R.string.dt_day_wind_caption,
            WeatherInfo.compass(d.windDir),
            WeatherInfo.beaufort(d.windMax),
        )
    }
    return DayStatSpec(
        title = stringResource(R.string.dt_wind),
        icon = Icons.Rounded.Air,
        shape = MaterialShapes.Cookie6Sided,
        value = fmt.windNum(d.windMax),
        // No unit under a missing value: "–" alone, never "– km/h"
        // (same class as EW-1; visibilitySpec already guards this).
        unit = if (d.windMax.isNaN()) "" else fmt.windUnit,
        caption = caption,
    )
}

/** The UV tile: the day's peak, with its safe-exposure window. */
@Composable
private fun uvSpec(d: Day, fmt: Fmt, window: Indices.UvWindow?): DayStatSpec {
    val level = WeatherInfo.uvLevel(d.uvMax)
    val advice = WeatherInfo.uvAdvice(d.uvMax)
    val caption = when {
        window == null -> stringResource(R.string.dt_day_uv_caption, level, advice)
        window.start == 0L -> stringResource(
            R.string.dt_day_uv_caption_peak, level, fmt.time(window.peakTime), advice,
        )
        else -> stringResource(
            R.string.dt_day_uv_caption_protect, level, fmt.time(window.peakTime),
            fmt.time(window.start), fmt.time(window.end),
        )
    }
    return DayStatSpec(
        title = stringResource(R.string.dt_uv_max),
        icon = Icons.Rounded.WbSunny,
        shape = MaterialShapes.Sunny,
        value = if (d.uvMax.isNaN()) "–" else d.uvMax.roundToInt().toString(),
        unit = "",
        caption = caption,
    )
}

/** The sunshine tile: total sunshine duration for the day. */
@Composable
private fun sunshineSpec(d: Day, fmt: Fmt): DayStatSpec {
    val (amount, unit) = splitValueUnit(fmt.duration(d.sunshine))
    val caption = if (!d.daylight.isNaN() && !d.sunshine.isNaN() && d.daylight > 0) {
        stringResource(
            R.string.dt_day_sunshine_pct,
            (d.sunshine / d.daylight * 100).roundToInt(),
            fmt.duration(d.daylight),
        )
    } else {
        ""
    }
    return DayStatSpec(
        title = stringResource(R.string.dt_sunshine),
        icon = Icons.Rounded.WbTwilight,
        shape = MaterialShapes.SoftBurst,
        value = amount,
        unit = unit,
        caption = caption,
    )
}

/** The humidity tile: the day's average relative humidity. */
@Composable
private fun humiditySpec(values: List<Double>, fmt: Fmt, missing: String): DayStatSpec {
    val average = values.meanPresent()
    return DayStatSpec(
        title = stringResource(R.string.dt_humidity),
        icon = Icons.Rounded.WaterDrop,
        shape = MaterialShapes.Cookie7Sided,
        value = if (average.isNaN()) missing else average.roundToInt().toString(),
        // No unit under a missing value: "–" alone, never "– %"
        // (same class as EW-1; visibilitySpec already guards this).
        unit = if (average.isNaN()) "" else "%",
        caption = if (values.lowestPresent().isNaN()) "" else stringResource(
            R.string.dt_range,
            fmt.pct(values.lowestPresent()),
            fmt.pct(values.highestPresent()),
        ),
    )
}

/** The dew point tile: the day's average dew point. */
@Composable
private fun dewPointSpec(
    dewPoints: List<Double>,
    humidity: List<Double>,
    humidityDay: Pair<String, String>?,
    fmt: Fmt,
): DayStatSpec {
    val average = dewPoints.meanPresent()
    return DayStatSpec(
        title = stringResource(R.string.dt_dew_point),
        icon = Icons.Rounded.DeviceThermostat,
        shape = MaterialShapes.Arch,
        value = fmt.temp(average),
        unit = "",
        caption = humidityDay?.first ?: Indices.humidityComfort(average, humidity.meanPresent()).label,
    )
}

/** The pressure tile: the day's average sea-level pressure. */
@Composable
private fun pressureSpec(values: List<Double>, fmt: Fmt): DayStatSpec {
    val mean = values.meanPresent()
    return DayStatSpec(
        title = stringResource(R.string.dt_pressure),
        icon = Icons.Rounded.Compress,
        shape = MaterialShapes.Gem,
        value = fmt.pressureNum(mean),
        // No unit under a missing value: "–" alone, never "– hPa"
        // (same class as EW-1; visibilitySpec already guards this).
        unit = if (mean.isNaN()) "" else fmt.pressureUnit,
        caption = if (values.lowestPresent().isNaN()) "" else stringResource(
            R.string.dt_range,
            fmt.pressureNum(values.lowestPresent()),
            fmt.pressureNum(values.highestPresent()),
        ),
    )
}

/** The visibility tile: the day's lowest visibility. */
@Composable
private fun visibilitySpec(values: List<Double>, fmt: Fmt): DayStatSpec {
    val lowest = values.lowestPresent()
    return DayStatSpec(
        title = stringResource(R.string.dt_visibility),
        icon = Icons.Rounded.Visibility,
        shape = MaterialShapes.Oval,
        value = fmt.distanceNum(lowest),
        // No unit under a missing value: "–" alone, never "– km"
        // (same class as EW-1 "– km/h"). The tile hides an empty unit.
        unit = if (lowest.isNaN()) "" else fmt.distanceUnit,
        caption = stringResource(R.string.dt_lowest_of_day, WeatherInfo.visibilityLevel(lowest)),
    )
}

/** The cloud tile: the day's average cloud cover. */
@Composable
private fun cloudSpec(values: List<Double>, fmt: Fmt, missing: String): DayStatSpec {
    val average = values.meanPresent()
    return DayStatSpec(
        title = stringResource(R.string.dt_cloud_cover),
        icon = Icons.Rounded.Cloud,
        shape = MaterialShapes.Bun,
        value = if (average.isNaN()) missing else average.roundToInt().toString(),
        // No unit under a missing value: "–" alone, never "– %"
        // (same class as EW-1; visibilitySpec already guards this).
        unit = if (average.isNaN()) "" else "%",
        caption = stringResource(R.string.dt_average_over_day),
    )
}

/** The feels-like tile: the day's feels-like range. */
@Composable
private fun feelsLikeSpec(d: Day, fmt: Fmt): DayStatSpec {
    val caption = when {
        d.feelsMax.isNaN() || d.max.isNaN() -> ""
        d.feelsMax - d.max > 2 -> stringResource(R.string.dt_feels_warmer_afternoon, fmt.temp(d.max))
        d.feelsMin - d.min < -2 -> stringResource(R.string.dt_feels_colder_coldest, fmt.temp(d.min))
        else -> stringResource(R.string.dt_feels_close_actual, fmt.temp(d.min), fmt.temp(d.max))
    }
    return DayStatSpec(
        title = stringResource(R.string.dt_feels_like),
        icon = Icons.Rounded.Thermostat,
        shape = MaterialShapes.Cookie4Sided,
        // Both ends missing is one dash, never "– – –".
        value = if (d.feelsMin.isNaN() && d.feelsMax.isNaN()) "–"
            else "${fmt.temp(d.feelsMin)} – ${fmt.temp(d.feelsMax)}",
        unit = "",
        caption = caption,
    )
}

/** The fire-weather tile: the day's peak fire danger. */
@Composable
private fun fireSpec(hours: List<Hour>, fmt: Fmt, missing: String): DayStatSpec {
    val peak = hours.maxByOrNull { hour ->
        Indices.fireIndex(hour).let { value -> if (value.isNaN()) -1.0 else value }
    }
    val value = peak?.let { hour -> Indices.fireIndex(hour) } ?: Double.NaN
    val band = Indices.fireBand(value)
    return DayStatSpec(
        title = stringResource(R.string.dt_fire_weather),
        icon = Icons.Rounded.LocalFireDepartment,
        shape = MaterialShapes.SoftBurst,
        value = if (value.isNaN()) missing else value.roundToInt().toString(),
        unit = "",
        caption = if (peak == null || value.isNaN()) {
            ""
        } else {
            stringResource(R.string.dt_fire_peak, band.label, fmt.hour(peak.time))
        },
    )
}

/** The cooling-comfort tile: the day's wet-bulb peak. */
@Composable
private fun coolingSpec(hours: List<Hour>, d: Day, fmt: Fmt): DayStatSpec {
    val peak = hours.filter { hour -> !hour.wetBulb.isNaN() }.maxByOrNull { hour -> hour.wetBulb }
    val band = Indices.coolingComfort(peak?.wetBulb ?: Double.NaN, d.max)
    return DayStatSpec(
        title = stringResource(R.string.dt_cooling_comfort),
        icon = Icons.Rounded.WaterDrop,
        shape = MaterialShapes.Cookie7Sided,
        value = fmt.temp(peak?.wetBulb ?: Double.NaN),
        unit = "",
        caption = if (peak == null) {
            ""
        } else {
            stringResource(R.string.dt_wetbulb_peak, band.label, fmt.hour(peak.time))
        },
    )
}

/** Two tiles side by side, with mirrored outer corners. */
@Composable
private fun StatPair(left: DayStatSpec, right: DayStatSpec) =
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val outerCorner = LocalCardRounding.current.radiusDp.dp
        PairedStatTile(left, RoundedCornerShape(outerCorner, InnerCorner, InnerCorner, outerCorner), Modifier.weight(1f).fillMaxHeight())
        PairedStatTile(right, RoundedCornerShape(InnerCorner, outerCorner, outerCorner, InnerCorner), Modifier.weight(1f).fillMaxHeight())
    }

/** One tile of a stat pair, with the tile shape for its side. */
@Composable
private fun PairedStatTile(spec: DayStatSpec, shape: RoundedCornerShape, modifier: Modifier = Modifier) =
    CompositionLocalProvider(
        LocalTileShape provides shape,
    ) {
        StatTile(spec, modifier)
    }

@Composable
private fun StatTile(spec: DayStatSpec, modifier: Modifier) =
    AppCard(modifier = modifier.heightIn(min = 132.dp), shape = LocalTileShape.current) {
        StatTileBody(spec)
    }

/** The contents of a day stat tile: title, value with unit, optional caption. */
@Composable
private fun StatTileBody(spec: DayStatSpec) =
    Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(spec.icon, spec.shape, size = 28.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = spec.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = spec.value,
                maxLines = 1,
                style = MaterialTheme.typography.headlineLargeEmphasized,
            )
            if (spec.unit.isNotEmpty()) {
                Text(
                    text = spec.unit,
                    modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
        if (spec.caption.isNotEmpty()) StatTileCaption(spec.caption)
    }

/** The caption line at the bottom of a day stat tile. */
@Composable
private fun StatTileCaption(caption: String) {
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}

// ---- sun and moon ----

@Composable
private fun SunMoon(
    f: Forecast,
    d: Day,
    fmt: Fmt,
) {
    val longitude = if (f.longitude.isNaN()) 0.0 else f.longitude
    val sun = remember(f, d) { Astro.sunDay(d.date, f.latitude, longitude, f.zone) }
    val moon = remember(f, d) {
        Astro.moonState(d.date.atTime(21, 0).atZone(f.zone).toEpochSecond(), f.latitude, longitude)
    }
    val moonDay = remember(f, d) { Astro.moonDay(d.date, f.zone, f.latitude, longitude) }
    SunMoonCard(d, fmt, sun, moon, moonDay, f.latitude)
}

/** The sun and moon card of the day screen: times, daylight line and moon row. */
@Composable
private fun SunMoonCard(
    d: Day,
    fmt: Fmt,
    sun: Astro.SunDay,
    moon: Astro.MoonState,
    moonDay: Astro.MoonDay,
    latitude: Double,
) =
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            SunMoonHeader()
            Spacer(modifier = Modifier.height(12.dp))
            SunTimesRow(d, fmt)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.dt_sun_line,
                    fmt.time(sun.firstLight),
                    fmt.time(sun.lastLight),
                    sun.noonElevation.roundToInt(),
                    fmt.time(sun.solarNoon),
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(16.dp))
            MoonRow(moon, moonDay, fmt, southern = latitude < 0.0)
        }
    }

@Composable
private fun SunMoonHeader() =
    Row(verticalAlignment = Alignment.CenterVertically) {
        ShapeBadge(Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst, size = 28.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            text = stringResource(R.string.dt_sun_and_moon),
        )
    }

@Composable
private fun SunTimesRow(d: Day, fmt: Fmt) =
    Row(modifier = Modifier.fillMaxWidth()) {
        SunMoment(
            label = stringResource(R.string.dt_sunrise),
            value = fmt.time(d.sunrise),
            alignment = Alignment.Start,
            valueStyle = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier.weight(1f),
        )
        SunMoment(
            label = stringResource(R.string.dt_daylight),
            value = fmt.duration(d.daylight),
            alignment = Alignment.CenterHorizontally,
            valueStyle = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        SunMoment(
            label = stringResource(R.string.dt_sunset),
            value = fmt.time(d.sunset),
            alignment = Alignment.End,
            valueStyle = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier.weight(1f),
        )
    }

@Composable
private fun SunMoment(
    label: String,
    value: String,
    alignment: Alignment.Horizontal,
    valueStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
) =
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(text = value, style = valueStyle)
    }

@Composable
private fun MoonRow(moon: Astro.MoonState, moonDay: Astro.MoonDay, fmt: Fmt, southern: Boolean) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        MoonPhase(moon.phase, southern = southern, modifier = Modifier.size(56.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(text = moon.name, style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                text = stringResource(R.string.dt_pct_illuminated, (moon.illumination * 100).roundToInt()),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = stringResource(R.string.dt_moon_rise, if (moonDay.rise != 0L) fmt.time(moonDay.rise) else if (moonDay.alwaysUp) stringResource(R.string.dt_up_all_day) else "–"),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = stringResource(R.string.dt_moon_set, if (moonDay.set != 0L) fmt.time(moonDay.set) else if (moonDay.alwaysDown) stringResource(R.string.dt_down_all_day) else "–"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(
            imageVector = Icons.Rounded.DarkMode,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

// ---- hour list ----

@Composable
private fun HourRow(hour: Hour, fmt: Fmt, index: Int, count: Int, modifier: Modifier, highlight: Boolean) =
    Surface(
        shape = segmentShape(index, count),
        modifier = modifier,
        color = if (highlight) glassTintedOr(MaterialTheme.colorScheme.secondaryContainer) else glassOr(MaterialTheme.colorScheme.surfaceContainerLow),
        contentColor = if (highlight) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        border = glassBorderOr(null),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = fmt.hour(hour.time),
                modifier = Modifier.width(56.dp),
                maxLines = 1,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                style = MaterialTheme.typography.labelLarge,
            )
            WeatherIcon(hour.code, hour.isDay, Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = WeatherInfo.describe(hour.code, hour.isDay),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = hourDetail(hour, fmt),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            HourValues(hour, fmt)
        }
    }

/** Rain chance and temperature at the end of an hour row. */
@Composable
private fun RowScope.HourValues(hour: Hour, fmt: Fmt) {
    Text(
        text = if (!hour.precipProb.isNaN() && hour.precipProb >= 5) "${hour.precipProb.roundToInt()}%" else "",
        modifier = Modifier.width(40.dp),
        color = RainBlue,
        style = MaterialTheme.typography.labelMedium,
    )
    Text(
        text = fmt.temp(hour.temp),
        modifier = Modifier.width(40.dp),
        style = MaterialTheme.typography.titleMediumEmphasized,
    )
}

/** Wind, direction, humidity and precipitation for one hour row. */
@Composable
private fun hourDetail(hour: Hour, fmt: Fmt): String {
    val wind = fmt.wind(hour.windSpeed)
    val direction = WeatherInfo.compass(hour.windDir)
    val humidity = fmt.pct(hour.humidity)
    return when {
        !hour.snowfall.isNaN() && hour.snowfall >= 0.1 -> stringResource(
            R.string.dt_hour_line_snow, wind, direction, humidity, fmt.snow(hour.snowfall),
        )
        !hour.precip.isNaN() && hour.precip >= 0.1 -> stringResource(
            R.string.dt_hour_line_precip, wind, direction, humidity, fmt.precip(hour.precip),
        )
        else -> stringResource(R.string.dt_hour_line, wind, direction, humidity)
    }
}
