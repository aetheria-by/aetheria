@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.vis.weather.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Satellite
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.data.Astro
import dev.vis.weather.data.Eclipses
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.KpForecastDay
import dev.vis.weather.data.KpNow
import dev.vis.weather.data.MeteorShowers
import dev.vis.weather.data.NightPlan
import dev.vis.weather.data.PhotoPlanner
import dev.vis.weather.data.PhotoTarget
import dev.vis.weather.data.Planets
import dev.vis.weather.data.Satellites
import dev.vis.weather.data.Shower
import dev.vis.weather.data.SpaceWeather
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.ui.components.SectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private fun Forecast.lonOr0() = if (longitude.isNaN()) 0.0 else longitude
private fun isPt() = Locale.getDefault().language == "pt"

/** The astronomy dashboard: planets, meteor showers, aurora and eclipses. */
@Composable
fun SkySections(f: Forecast, fmt: Fmt) {
    val lat = f.latitude
    val lon = f.lonOr0()
    val now = f.current.time
    val today = fmt.localDate(now)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PlanetsSection(f, fmt, lat, lon, now, today)
        SatellitesSection(f, fmt, lat, lon, now, today)
        MeteorsSection(f, fmt, lat, lon, today)
        AuroraSection(f, fmt, lat)
        EclipsesSection(f, fmt, today)
        PhotoPlannerSection(f, fmt, today)
    }
}

// ---------------------------------------------------------------- Planets

@Composable
private fun PlanetsSection(f: Forecast, fmt: Fmt, lat: Double, lon: Double, now: Long, today: LocalDate) {
    val planets = remember(f) { Planets.states(now, today, lat, lon, f.zone) }
    if (planets.isEmpty()) return
    SectionCard(stringResource(R.string.dt_planets), Icons.Rounded.AutoAwesome, MaterialShapes.Sunny) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            planets.forEachIndexed { i, p ->
                val pos = if (p.altitude > 0) {
                    "${p.altitude.roundToInt()}° ${WeatherInfo.compass(p.azimuth)}"
                } else {
                    stringResource(R.string.dt_planet_below)
                }
                val riseSet = when {
                    p.rise != 0L && p.set != 0L -> stringResource(R.string.dt_planet_rise_set, fmt.time(p.rise), fmt.time(p.set))
                    else -> stringResource(R.string.dt_planet_no_rise_set)
                }
                FactRow(
                    L.s(p.planet.nameRes),
                    "mag ${String.format(Locale.US, "%.1f", p.magnitude)}",
                    "$pos · $riseSet",
                    icon = Icons.Rounded.Circle,
                    shape = listOf(MaterialShapes.Circle, MaterialShapes.Cookie6Sided, MaterialShapes.Gem, MaterialShapes.Pill, MaterialShapes.Sunny)[i % 5],
                )
            }
        }
        Gap()
        Note(stringResource(R.string.dt_planet_note))
    }
}

// ---------------------------------------------------------------- Meteor showers

@Composable
private fun MeteorsSection(f: Forecast, fmt: Fmt, lat: Double, lon: Double, today: LocalDate) {
    val next = remember(today) { MeteorShowers.nextPeak(today) }
    val active = remember(today) { MeteorShowers.activeOn(today) }
    val upcoming = remember(today) { MeteorShowers.upcomingPeaks(today, 3) }
    if (next == null) return
    val (shower, peakDate) = next
    // Moonlight on peak night (illumination barely changes within a day; 21:00 local is representative).
    val moonIllum = remember(peakDate) {
        Astro.moonState(peakDate.atTime(21, 0).atZone(f.zone).toEpochSecond(), lat, lon).illumination
    }
    val zhr = shower.zhr?.let { stringResource(R.string.dt_meteor_zhr, it) } ?: stringResource(R.string.dt_meteor_zhr_var)
    InsightCard(
        stringResource(R.string.dt_meteors), Icons.Rounded.AutoAwesome, MaterialShapes.Gem,
        L.s(shower.nameRes),
        "${fmt.shortDate(peakDate)} · $zhr · ${stringResource(R.string.dt_meteor_moon, pctOf(moonIllum))}",
    ) {
        Gap()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val rows: List<Pair<Shower, LocalDate>> =
                if (active.isNotEmpty()) active.filter { it != shower }.map { it to MeteorShowers.peakDate(it, today) }
                else upcoming.filter { it.first != shower }
            if (active.isNotEmpty() && rows.isNotEmpty()) {
                Text(
                    stringResource(R.string.dt_meteor_active),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
            rows.forEach { (s, pd) ->
                val z = s.zhr?.let { stringResource(R.string.dt_meteor_zhr, it) } ?: stringResource(R.string.dt_meteor_zhr_var)
                val parent = when (s.parentCertainty) {
                    dev.vis.weather.data.ParentCertainty.SUSPECTED -> "${s.parent} · ${stringResource(R.string.dt_meteor_parent_suspected)}"
                    dev.vis.weather.data.ParentCertainty.UNKNOWN -> stringResource(R.string.dt_meteor_parent_unknown)
                    else -> s.parent
                }
                FactRow(
                    L.s(s.nameRes), z,
                    "${fmt.shortDate(pd)} · ${L.s(s.visibility.labelRes)}" + if (parent.isNotEmpty()) " · $parent" else "",
                    icon = Icons.Rounded.AutoAwesome,
                    shape = MaterialShapes.Cookie6Sided,
                )
            }
        }
        Gap()
        Note(stringResource(R.string.dt_meteor_note))
    }
}

// ---------------------------------------------------------------- Aurora & space weather

@Composable
private fun AuroraSection(f: Forecast, fmt: Fmt, lat: Double) {
    val context = LocalContext.current
    val kpNow by produceState<KpNow?>(initialValue = null, f) { value = SpaceWeather.kpNow(context) }
    val kpFc by produceState<List<KpForecastDay>?>(initialValue = null, f) { value = SpaceWeather.kpForecast(context) }
    val required = SpaceWeather.requiredKp(lat)
    val never = required >= 9.0
    val verdict = when {
        never -> stringResource(R.string.dt_aurora_never)
        kpNow != null && kpNow!!.kp >= SpaceWeather.auroraThreshold(lat) -> stringResource(R.string.dt_aurora_visible)
        else -> stringResource(R.string.dt_aurora_not_visible)
    }
    InsightCard(
        stringResource(R.string.dt_aurora), Icons.Rounded.Nightlight, MaterialShapes.Cookie9Sided,
        if (kpNow != null) "Kp ${String.format(Locale.US, "%.1f", kpNow!!.kp)} · ${SpaceWeather.stormScale(kpNow!!.kp)} — $verdict"
        else stringResource(R.string.dt_aurora_offline),
        "${stringResource(R.string.dt_kp_required)}: ${String.format(Locale.US, "%.1f", required)}",
    ) {
        Gap()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (kpNow != null) {
                FactRow(
                    stringResource(R.string.dt_kp_now),
                    String.format(Locale.US, "%.1f", kpNow!!.kp),
                    "${SpaceWeather.stormScale(kpNow!!.kp)} · ${kpNow!!.timeTag} UTC",
                    icon = Icons.Rounded.Nightlight,
                    shape = MaterialShapes.Circle,
                )
            }
            kpFc?.forEach { day ->
                FactRow(
                    fmt.shortDate(day.date),
                    "Kp ${String.format(Locale.US, "%.1f", day.maxKp)}",
                    SpaceWeather.stormScale(day.maxKp),
                    icon = Icons.Rounded.DarkMode,
                    shape = MaterialShapes.Cookie6Sided,
                )
            }
        }
        Gap()
        Note(stringResource(R.string.dt_aurora_note))
    }
}

// ---------------------------------------------------------------- Eclipses

@Composable
private fun EclipsesSection(f: Forecast, fmt: Fmt, today: LocalDate) {
    val upcoming = remember(today) { Eclipses.upcoming(today, 4) }
    if (upcoming.isEmpty()) return
    val next = upcoming.first()
    val maxLocal = Eclipses.maxUtcEpoch(next)
    val kindType = "${L.s(next.kind.labelRes)} ${L.s(next.type.labelRes)}"
    val vis = if (next.visibleBrazil) stringResource(R.string.dt_eclipse_visible_brazil) else stringResource(R.string.dt_eclipse_not_brazil)
    val mag = String.format(Locale.US, "%.3f", next.magnitude).trimEnd('0').trimEnd('.')
    InsightCard(
        stringResource(R.string.dt_eclipses), Icons.Rounded.DarkMode, MaterialShapes.Gem,
        "$kindType — ${fmt.shortDate(next.date)}",
        "${fmt.time(maxLocal)} · mag $mag" + (if (next.duration.isNotEmpty()) " · ${next.duration}" else "") + " · $vis",
    ) {
        Gap()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            upcoming.drop(1).forEach { e ->
                val region = if (isPt()) e.regionPt else e.regionEn
                FactRow(
                    "${L.s(e.kind.labelRes)} ${L.s(e.type.labelRes)}",
                    fmt.shortDate(e.date),
                    region + if (e.visibleBrazil) " · ${stringResource(R.string.dt_eclipse_visible_brazil)}" else "",
                    icon = Icons.Rounded.DarkMode,
                    shape = MaterialShapes.Cookie6Sided,
                )
            }
            if (next.brazilNotePt.isNotEmpty()) {
                Text(
                    if (isPt()) next.brazilNotePt else next.brazilNoteEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
        }
        Gap()
        Note(stringResource(R.string.dt_eclipse_note))
    }
}

// ---------------------------------------------------------------- Satellites

@Composable
private fun SatellitesSection(f: Forecast, fmt: Fmt, lat: Double, lon: Double, now: Long, today: LocalDate) {
    val context = LocalContext.current
    val result by produceState<Satellites.Result?>(initialValue = null, f) {
        value = Satellites.loadPasses(context, lat, lon, now)
    }
    val next = result?.passes?.minByOrNull { it.maxTime }
    val headline = when {
        result == null -> stringResource(R.string.a3feat_sat_loading)
        next != null -> stringResource(
            R.string.a3feat_sat_headline,
            next.satellite.displayName,
            fmt.shortDate(fmt.localDate(next.maxTime)),
            fmt.time(next.maxTime),
        )
        else -> stringResource(R.string.a3feat_sat_none)
    }
    val body = when (val r = result) {
        null -> ""
        else -> when {
            r.offline && r.passes.isEmpty() -> stringResource(R.string.a3feat_sat_offline_note)
            r.offline -> stringResource(R.string.a3feat_sat_offline)
            else -> stringResource(R.string.a3feat_sat_body)
        }
    }
    InsightCard(
        stringResource(R.string.a3feat_sat_title), Icons.Rounded.Satellite, MaterialShapes.Cookie9Sided,
        headline, body,
    ) {
        Gap()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Satellites.Tracked.entries.forEach { t ->
                val p = result?.passes?.firstOrNull { it.satellite == t }
                if (p != null) {
                    FactRow(
                        t.displayName,
                        fmt.time(p.maxTime),
                        "${fmt.dayName(fmt.localDate(p.maxTime), today)} · " +
                            stringResource(
                                R.string.a3feat_sat_pass,
                                p.maxElevation.roundToInt(),
                                WeatherInfo.compass(p.maxAzimuth),
                                p.durationMin.roundToInt(),
                            ),
                        icon = Icons.Rounded.Satellite,
                        shape = MaterialShapes.Cookie6Sided,
                    )
                } else if (result != null) {
                    FactRow(
                        t.displayName,
                        "–",
                        stringResource(R.string.a3feat_sat_no_pass),
                        icon = Icons.Rounded.Satellite,
                        shape = MaterialShapes.Cookie6Sided,
                    )
                }
            }
        }
        Gap()
        Note(stringResource(R.string.a3feat_sat_note))
    }
}

// ---------------------------------------------------------------- Photo planner

@Composable
private fun PhotoPlannerSection(f: Forecast, fmt: Fmt, today: LocalDate) {
    var targetOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val target = PhotoTarget.entries[targetOrdinal]
    val plans by produceState<List<NightPlan>?>(initialValue = null, f, target) {
        value = withContext(Dispatchers.Default) { PhotoPlanner.plan(f, target) }
    }
    val best = plans?.firstOrNull()
    val headline = when {
        plans == null -> stringResource(R.string.a3feat_planner_loading)
        best != null -> "${fmt.shortDate(best.date)} · ${fmt.time(best.bestTime)}"
        else -> stringResource(R.string.a3feat_planner_none)
    }
    val body = when {
        best == null -> ""
        target == PhotoTarget.MILKY_WAY -> stringResource(
            R.string.a3feat_planner_best_mw,
            best.bestAltitude.roundToInt(),
            WeatherInfo.compass(best.bestAzimuth),
        )
        target == PhotoTarget.MOON -> stringResource(
            R.string.a3feat_planner_best_moon,
            best.bestAltitude.roundToInt(),
            WeatherInfo.compass(best.bestAzimuth),
            pctOf(best.moonIllumination),
        )
        else -> stringResource(
            R.string.a3feat_planner_best_planet,
            L.s(target.nameRes),
            best.bestAltitude.roundToInt(),
            WeatherInfo.compass(best.bestAzimuth),
        )
    }
    InsightCard(
        stringResource(R.string.a3feat_planner_title), Icons.Rounded.CameraAlt, MaterialShapes.Gem,
        headline, body,
    ) {
        Gap()
        FlowRow(
            Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PhotoTarget.entries.forEachIndexed { i, t ->
                val on = i == targetOrdinal
                FilterChip(
                    selected = on,
                    onClick = { targetOrdinal = i },
                    label = { Text(L.s(t.nameRes)) },
                    leadingIcon = if (on) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                )
            }
        }
        Gap()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            plans?.drop(1)?.forEach { p ->
                val cloudText = if (p.cloud.isNaN()) {
                    stringResource(R.string.a3feat_planner_no_cloud)
                } else {
                    stringResource(R.string.a3feat_planner_cloud, p.cloud.roundToInt())
                }
                FactRow(
                    fmt.shortDate(p.date),
                    fmt.time(p.bestTime),
                    "${p.bestAltitude.roundToInt()}° ${WeatherInfo.compass(p.bestAzimuth)} · $cloudText",
                    icon = Icons.Rounded.CameraAlt,
                    shape = MaterialShapes.Cookie6Sided,
                )
            }
        }
        Gap()
        Note(
            stringResource(
                if (plans?.any { it.cloud.isNaN() } == true) R.string.a3feat_planner_no_cloud_note
                else R.string.a3feat_planner_note,
            ),
        )
    }
}
