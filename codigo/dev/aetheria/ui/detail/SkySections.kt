@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.aetheria.ui.detail
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.AstroCalcTarget
import dev.aetheria.data.Astro
import dev.aetheria.data.Eclipses
import dev.aetheria.data.Forecast
import dev.aetheria.data.KpForecastDay
import dev.aetheria.data.KpNow
import dev.aetheria.data.MeteorShowers
import dev.aetheria.data.NightPlan
import dev.aetheria.data.PhotoPlanner
import dev.aetheria.data.PhotoTarget
import dev.aetheria.data.PlanetState
import dev.aetheria.data.Planets
import dev.aetheria.data.Satellites
import dev.aetheria.data.Shower
import dev.aetheria.data.SpaceWeather
import dev.aetheria.data.WeatherInfo
import dev.aetheria.ui.Fmt
import dev.aetheria.ui.LocalOpenAstroCalc
import dev.aetheria.ui.TabComputeCache
import dev.aetheria.ui.components.SectionCard
import dev.aetheria.ui.components.ShapeBadge
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.liquidGlassActive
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
    // GX-5 (2026-12-10): "agora" e "hoje" são o relógio do aparelho, não
    // a hora do modelo — as alturas dos planetas (15°/h), a janela de 48 h
    // das passagens e a data dos meteoros/eclipses saíam do céu passado.
    // Mesma classe dos defeitos DT, GJ-1, GQ-1 e GU-1.
    val now = System.currentTimeMillis() / 1000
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
    // P4 (2026-12-10): keyed on the hour as well as `f` — Planets.states
    // reads the device clock (`now`), so with `f` alone the altitudes
    // froze at the first computation until the next forecast refresh
    // (the sky turns 15°/h). Same fix as the cached entries below.
    // Volta 3: era remember na main — ~1 150 avaliações de Kepler +
    // nascer/pôr dos 8 planetas a bloquear a abertura. Agora Default
    // com TabComputeCache (peek = cartão imediato ao voltar à aba),
    // como SatellitesSection. Balde de 5 min em vez de 1 h: altitude
    // cacheada fica a ≤1,25° do real, não a ≤15°. Chave barata
    // (lat/lon/balde/dia/fuso), sem equals das listas de `f`. Enquanto
    // calcula, sem cartão — o desenho final é o mesmo.
    val bucket = now / 300
    val cacheKey = listOf(lat, lon, bucket, today, f.zone)
    val planetsState by produceState<List<PlanetState>?>(initialValue = TabComputeCache.peek("planets", cacheKey), lat, lon, bucket, today, f.zone) {
        value = TabComputeCache.getOrCompute("planets", cacheKey) {
            withContext(Dispatchers.Default) { Planets.states(now, today, lat, lon, f.zone) }
        }
    }
    val planets = planetsState
    if (planets.isNullOrEmpty()) return
    SectionCard(stringResource(R.string.dt_planets), Icons.Rounded.AutoAwesome, MaterialShapes.Sunny) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            planets.forEachIndexed { i, p ->
                val pos = if (p.altitude > 0) {
                    "${p.altitude.roundToInt()}° ${WeatherInfo.compass(p.azimuth)}"
                } else {
                    stringResource(R.string.dt_planet_below)
                }
                // Um dos lados pode faltar (o planeta nasce à noite e só
                // se põe no dia seguinte, ou vice-versa): mostrar o lado
                // que existe e "–" no outro, em vez de esconder os dois
                // com "sem nascer ou pôr hoje" — ou de formatar o 0 como
                // uma hora da época 1970.
                val riseSet = when {
                    p.rise != 0L && p.set != 0L -> stringResource(R.string.dt_planet_rise_set, fmt.time(p.rise), fmt.time(p.set))
                    p.rise == 0L && p.set == 0L -> stringResource(R.string.dt_planet_no_rise_set)
                    else -> stringResource(
                        R.string.dt_planet_rise_set,
                        p.rise.takeIf { it != 0L }?.let { fmt.time(it) } ?: "–",
                        p.set.takeIf { it != 0L }?.let { fmt.time(it) } ?: "–",
                    )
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
                    dev.aetheria.data.ParentCertainty.SUSPECTED -> "${s.parent} · ${stringResource(R.string.dt_meteor_parent_suspected)}"
                    dev.aetheria.data.ParentCertainty.UNKNOWN -> stringResource(R.string.dt_meteor_parent_unknown)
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
    val never = SpaceWeather.auroraImpossible(lat)
    // The verdict is about visibility, so it uses the latitude requirement
    // itself — not auroraThreshold (the alert threshold, floored at G1 Kp 5:
    // at Tromsø Kp 3 is visible, but the threshold would say it is not).
    // A stale cached Kp must not claim "visible tonight": its age is shown
    // in the FactRow below, and the headline says so instead.
    val kpFresh = kpNow != null && SpaceWeather.isFreshTimeTag(kpNow!!.timeTag)
    val verdict = when {
        never -> stringResource(R.string.dt_aurora_never)
        kpNow != null && !kpFresh -> stringResource(R.string.dt_aurora_stale)
        kpNow != null && kpNow!!.kp >= required -> stringResource(R.string.dt_aurora_visible)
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
    val upcoming = remember(today, f.zone) { Eclipses.upcoming(today, f.zone, 4) }
    if (upcoming.isEmpty()) return
    val next = upcoming.first()
    val maxLocal = Eclipses.maxUtcEpoch(next)
    val kindType = "${L.s(next.kind.labelRes)} ${L.s(next.type.labelRes)}"
    val vis = if (next.visibleBrazil) stringResource(R.string.dt_eclipse_visible_brazil) else stringResource(R.string.dt_eclipse_not_brazil)
    val mag = String.format(Locale.US, "%.3f", next.magnitude).trimEnd('0').trimEnd('.')
    InsightCard(
        stringResource(R.string.dt_eclipses), Icons.Rounded.DarkMode, MaterialShapes.Gem,
        "$kindType — ${fmt.shortDate(Eclipses.localDate(next, f.zone))}",
        "${fmt.time(maxLocal)} · mag $mag" + (if (next.duration.isNotEmpty()) " · ${next.duration}" else "") + " · $vis",
    ) {
        Gap()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            upcoming.drop(1).forEach { e ->
                val region = if (isPt()) e.regionPt else e.regionEn
                FactRow(
                    "${L.s(e.kind.labelRes)} ${L.s(e.type.labelRes)}",
                    fmt.shortDate(Eclipses.localDate(e, f.zone)),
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
internal fun SatellitesSection(f: Forecast, fmt: Fmt, lat: Double, lon: Double, now: Long, today: LocalDate) {
    val context = LocalContext.current
    // 13.8.11: cached across tab switches (see TabComputeCache), and the
    // pass computation now runs off the main thread (it ran on it before).
    // P4 (2026-12-10): the key carries the hour bucket too — loadPasses
    // starts its 48 h window at the device clock (`now`), so with `f`
    // alone the passes froze at the first computation until the next
    // forecast refresh.
    val hour = TabComputeCache.hourBucket(now)
    val result by produceState<Satellites.Result?>(initialValue = TabComputeCache.peek("sat-passes", f to hour), f, hour) {
        value = TabComputeCache.getOrCompute("sat-passes", f to hour) {
            withContext(Dispatchers.Default) { Satellites.loadPasses(context, lat, lon, now) }
        }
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
        else -> {
            // Per satellite, not the aggregate Result.offline: a missing
            // Tiangong TLE must not label fresh ISS/Hubble passes as
            // "offline", and must not claim the card shows "the last
            // downloaded passes" when the passes on screen are fresh.
            // All three missing is the only case where the old aggregate
            // note ("no saved orbital data") is true — and then there
            // are no passes at all, so the two branches coincide.
            val missing = Satellites.Tracked.entries.filter { r.isOffline(it) }
            when {
                missing.isEmpty() -> stringResource(R.string.a3feat_sat_body)
                missing.size == Satellites.Tracked.entries.size ->
                    stringResource(R.string.a3feat_sat_offline_note)
                missing.size == 1 -> stringResource(
                    R.string.a3feat_sat_offline_one, missing[0].displayName,
                )
                else -> stringResource(
                    R.string.a3feat_sat_offline_two,
                    missing[0].displayName, missing[1].displayName,
                )
            }
        }
    }
    InsightCard(
        stringResource(R.string.a3feat_sat_title), Icons.Rounded.SatelliteAlt, MaterialShapes.Cookie9Sided,
        headline, body,
    ) {
        Gap()
        // Stale TLE (old cache or the copy bundled with the app): the times
        // were computed from out-of-date orbital data, so they may be off.
        // Per satellite, next to that satellite's passes — not the aggregate
        // Result.stale, which would warn about fresh ISS passes when only
        // Hubble's TLE is old. Shown once, after the first stale
        // satellite's row in display order, so two stale TLEs do not repeat
        // the same sentence; a stale satellite with no listed pass warns
        // about nothing (there is no time above to distrust).
        val firstStale = Satellites.Tracked.entries.firstOrNull { t ->
            result?.isStale(t) == true && result?.passes?.any { it.satellite == t } == true
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Satellites.Tracked.entries.forEach { t ->
                val p = result?.passes?.firstOrNull { it.satellite == t }
                if (p != null) {
                    SatelliteRow(
                        t,
                        fmt.time(p.maxTime),
                        "${fmt.dayName(fmt.localDate(p.maxTime), today)} · " +
                            stringResource(
                                R.string.a3feat_sat_pass,
                                p.maxElevation.roundToInt(),
                                WeatherInfo.compass(p.maxAzimuth),
                                p.durationMin.roundToInt(),
                            ),
                    )
                    if (t == firstStale) {
                        Note(stringResource(R.string.a3feat_sat_stale))
                    }
                } else if (result != null) {
                    SatelliteRow(
                        t,
                        "–",
                        // No TLE at all for this satellite: there is no
                        // data to say "no visible pass" about — say so
                        // instead of the no-pass line.
                        if (result?.isOffline(t) == true) stringResource(R.string.a3feat_sat_no_data)
                        else stringResource(R.string.a3feat_sat_no_pass),
                    )
                }
            }
        }
        Gap()
        Note(stringResource(R.string.a3feat_sat_note))
    }
}

/**
 * One satellite pass row. The old rows used FactRow's 32 dp badge, so the glyph
 * rendered at 16 dp and read on the phone as a generic blob/placeholder instead
 * of a satellite. These badges are 40 dp (20 dp glyph), and each satellite gets
 * its own glyph. ISS uses SatelliteAlt — the spacecraft — because the plain
 * Satellite icon is the maps "satellite view": a framed picture with
 * mountains, which reads as a generic image placeholder (that is what the
 * ISS row and the card header showed). Tiangong already had SatelliteAlt.
 * Hubble keeps a camera — it is a telescope — but PhotoCamera, with its
 * round lens, instead of the generic-looking CameraAlt.
 */
@Composable
private fun SatelliteRow(t: Satellites.Tracked, value: String, sub: String) {
    val icon = when (t) {
        Satellites.Tracked.ISS -> Icons.Rounded.SatelliteAlt
        Satellites.Tracked.TIANGONG -> Icons.Rounded.SatelliteAlt
        Satellites.Tracked.HUBBLE -> Icons.Rounded.PhotoCamera
    }
    Row(
        Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeBadge(icon, MaterialShapes.Cookie6Sided, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            value,
            style = MaterialTheme.typography.titleMediumEmphasized,
            textAlign = TextAlign.End,
        )
    }
}

// ---------------------------------------------------------------- Photo planner

@Composable
private fun PhotoPlannerSection(f: Forecast, fmt: Fmt, today: LocalDate) {
    val openAstroCalc = LocalOpenAstroCalc.current
    var targetOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val target = PhotoTarget.entries[targetOrdinal.coerceIn(0, PhotoTarget.entries.lastIndex)]
    val plans by produceState<List<NightPlan>?>(initialValue = null, f, target) {
        // GX-8 (2026-12-10): o plano usa o relógio do aparelho como
        // "agora" — com a hora do modelo, a noite em curso incluía horas
        // já passadas na média de nuvens e na melhor hora.
        value = withContext(Dispatchers.Default) { PhotoPlanner.plan(f, target, System.currentTimeMillis() / 1000) }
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
                    shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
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
        Gap()
        FilledTonalButton(
            // The planner target pre-selects the calculator target:
            // Milky Way → Milky Way, Moon → Moon, any planet → Planet
            // (AstroCalcTarget.photoTarget maps PLANET to Jupiter, the
            // representative planet — so the match is on "is a planet",
            // not on photoTarget equality). No planner target maps to
            // deep sky.
            // EE (2026-12-10): the old lookup matched photoTarget
            // equality only, so Mercury/Venus/Mars/Saturn found no
            // AstroCalcTarget and fell through to the Milky Way
            // fallback — the button opened the wrong calculator target.
            onClick = {
                openAstroCalc(
                    when (target) {
                        PhotoTarget.MILKY_WAY -> AstroCalcTarget.MILKY_WAY.ordinal
                        PhotoTarget.MOON -> AstroCalcTarget.MOON.ordinal
                        else -> AstroCalcTarget.PLANET.ordinal
                    },
                )
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(56.dp).touchPhysics(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
            ),
            border = if (liquidGlassActive()) glassBorderStroke() else null,
        ) {
            Text(stringResource(R.string.a5calc_open_from_planner), style = MaterialTheme.typography.titleMedium)
        }
    }
}
