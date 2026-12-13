@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.Forecast
import dev.aetheria.data.IssLive
import dev.aetheria.data.Prefs
import dev.aetheria.data.Satellites
import dev.aetheria.data.WeatherInfo
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.SectionCard
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.detail.FactRow
import dev.aetheria.ui.detail.Gap
import dev.aetheria.ui.detail.Note
import dev.aetheria.ui.map.DarkMapFilter
import dev.aetheria.ui.map.MapCamera
import dev.aetheria.ui.map.Mercator
import dev.aetheria.ui.map.TileLoader
import dev.aetheria.ui.map.TileSource
import dev.aetheria.ui.map.anchorAt
import dev.aetheria.ui.map.drawTiles
import dev.aetheria.ui.map.mapGestures
import dev.aetheria.ui.theme.LocalAppColors
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Live ISS on a map (13.8.11).
 *
 * Map approach: the app's own tiled map, reused from the map tab — [TileLoader] basemap
 * (CARTO Dark Matter / Positron, OpenStreetMap fallback), [MapCamera] with pan, pinch
 * zoom and double-tap zoom, drawn with [drawTiles]. That is a real map, not a drawn
 * approximation: coastlines and labels come from the tiles, offline tiles come from the
 * same disk cache as the map tab, and the look matches the rest of the app. A stylised
 * drawn world was not used because the app already has this infrastructure and the
 * tiles look better than any coastline data we could invent (there is no coastline
 * dataset in the app).
 *
 * On top of the tiles, everything is drawn thin, in the approved sky-chart spirit:
 * the ground track ±45 min around now (solid for the past, dashed for the future),
 * the day/night terminator as one thin dashed line from the sub-solar point, the ISS
 * as a satellite chip with a pulsing dot, and a small dot for the observer's place.
 * No shading of the night side: a half-world polygon over tiles looked messy, so it
 * was left out — the dashed terminator alone reads cleanly.
 *
 * Live data: [IssLive] (Keplerian + J2 + drag from the shared CelesTrak TLE cache;
 * see its header for the honest accuracy note). The TLE is loaded once; a 10 s
 * ticker only re-runs the maths, never the network. The camera centres on the ISS
 * on first fix, then only re-centres when the ISS has drifted off-screen, so panning
 * is never fought; the button at the bottom right centres on the ISS at any time.
 * Next passes come from [Satellites.loadPasses] (full SGP4) and are shown exactly
 * like in the satellites section.
 */
@Composable
fun IssMapScreen(forecast: Forecast, onBack: () -> Unit) {
    val context = LocalContext.current
    val lat = forecast.latitude
    val lon = if (forecast.longitude.isNaN()) 0.0 else forecast.longitude
    val zone = forecast.zone
    val settings by remember(context) { Prefs(context).settings }.collectAsState()
    val fmt = remember(settings) { Fmt(settings, zone) }
    val dark = LocalAppColors.current.isDark
    val cs = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // TLE once (shared cache with Satellites); the ticker below never refetches.
    // BY: retry without leaving the screen. Both loads re-run when
    // reloadNonce changes (produceState restarts and cancels the previous
    // run); the button only exists while nothing is loading, and onRetry
    // refuses while a retry is already in flight, so a double-tap can
    // never start two loads. The settled flags tell loading apart from
    // "finished with nothing": both loaders always complete (null / an
    // empty Result on failure), so a retry that stays offline still ends.
    var reloadNonce by remember { mutableIntStateOf(0) }
    var reloading by remember { mutableStateOf(false) }
    var tleSettled by remember { mutableStateOf(false) }
    var passesSettled by remember { mutableStateOf(false) }
    val tle by produceState<IssLive.Tle?>(initialValue = null, reloadNonce) {
        tleSettled = false
        value = IssLive.loadTle(context)
        tleSettled = true
    }
    val passes by produceState<Satellites.Result?>(initialValue = null, forecast, reloadNonce) {
        passesSettled = false
        // GU-1 (2026-12-10): as passagens calculam-se a partir do relógio
        // do aparelho, não de forecast.current.time — a hora do modelo
        // (até ~1 h velha; com cache desatualizado e sem rede, dias) é o
        // início da janela de 48 h do loadPasses, por isso com a previsão
        // velha a janela acabava antes de agora e a tela dizia "sem
        // passagens" havendo passes esta noite. Mesma classe dos defeitos
        // DT, GJ-1 e GQ-1. (A tela dos eventos já usava o relógio.)
        value = Satellites.loadPasses(context, lat, lon, System.currentTimeMillis() / 1000)
        passesSettled = true
    }
    val loading = reloading || !tleSettled || !passesSettled
    // Not keyed on reloadNonce: the effect only re-runs when a settled
    // flag changes, so it cannot clear the guard before the restarted
    // producers have had their say.
    LaunchedEffect(tleSettled, passesSettled) {
        if (reloading && tleSettled && passesSettled) reloading = false
    }
    val onRetry = {
        if (!reloading) {
            reloading = true
            reloadNonce++
        }
    }
    var nowSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            nowSec = System.currentTimeMillis() / 1000
        }
    }
    val fix = remember(tle, nowSec) { tle?.let { IssLive.positionAt(it, nowSec.toDouble()) } }
    val track = remember(tle, nowSec) { tle?.let { IssLive.track(it, nowSec.toDouble()) }.orEmpty() }
    val subsolar = remember(nowSec) { IssLive.subsolarPoint(nowSec) }
    val terminator = remember(subsolar) { terminatorPoints(subsolar.first, subsolar.second) }
    val today = remember(nowSec) { fmt.localDate(nowSec) }

    // The peak must still be ahead: a pass whose maximum has just gone by
    // in the seconds since the load started must not stay listed. Same
    // guard as the satellite detail in SkyChartScreen.
    val issPasses = remember(passes, nowSec) {
        passes?.passes?.filter { it.satellite == Satellites.Tracked.ISS && it.maxTime >= nowSec }?.take(3).orEmpty()
    }

    remember { TileLoader.init(context) }
    DisposableEffect(Unit) {
        onDispose {
            TileLoader.cancelAll()
            TileLoader.trimMemory()
        }
    }
    val camera = rememberSaveable(saver = MapCamera.Saver) { MapCamera(Mercator.x(lon), Mercator.y(lat), 2.0) }
    camera.tileSize = with(density) { 256.dp.toPx() }

    var centred by rememberSaveable { mutableStateOf(false) }
    // BC: with no fix the re-centre button would otherwise do nothing at all
    // on tap (fix is null exactly when there is no TLE — positionAt never
    // returns null for a loaded TLE). Each no-fix tap shows the offline note
    // again, briefly, as a chip on the map; a fix arriving hides it.
    var noFixHint by remember { mutableStateOf(false) }
    var noFixHintNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(noFixHintNonce) {
        if (noFixHintNonce == 0) return@LaunchedEffect
        noFixHint = true
        delay(3_000)
        noFixHint = false
    }
    LaunchedEffect(fix) {
        val f = fix
        if (f != null) noFixHint = false
        if (!centred && f != null) {
            centred = true
            camera.flyTo(scope, f.lat, f.lon, camera.zoom, motion.slowSpatialSpec())
        }
    }
    // Follow gently: re-centre only once the ISS has drifted off-screen.
    LaunchedEffect(nowSec, fix) {
        val f = fix ?: return@LaunchedEffect
        if (camera.width == 0 || camera.height == 0) return@LaunchedEffect
        val sx = camera.screenX(Mercator.x(f.lon))
        val sy = camera.screenY(Mercator.y(f.lat))
        val m = 0.08
        if (sx < -camera.width * m || sx > camera.width * (1 + m) ||
            sy < -camera.height * m || sy > camera.height * (1 + m)
        ) {
            camera.set(Mercator.x(f.lon), Mercator.y(f.lat))
        }
    }

    val baseSource = TileLoader.basemap(dark)
    val baseFilter = if (dark && baseSource === TileSource.Osm) DarkMapFilter else null

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onBack,
                // 13.8.112: FilledTonalIconButton não tem parâmetro border
                // neste Material3 — a borda de vidro vai no Modifier.
                modifier = Modifier.size(TopCircleButtonSize).touchPhysics().then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ),
            ) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back), modifier = Modifier.size(TopCircleIconSize)) }
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.a5issmap_title), style = MaterialTheme.typography.headlineSmallEmphasized)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clipToBounds()
                            .background(cs.surfaceContainerLow),
                    ) {
                        Canvas(
                            Modifier
                                .fillMaxSize()
                                .onSizeChanged {
                                    camera.width = it.width
                                    camera.height = it.height
                                }
                                .mapGestures(camera, scope) { motion.defaultSpatialSpec() },
                        ) {
                            TileLoader.version.intValue // repaint when tiles arrive
                            drawTiles(camera, baseSource, 1f, priority = 0, colorFilter = baseFilter)
                            // Day/night terminator: one thin dashed line.
                            drawGeoLine(
                                camera, terminator, cs.onSurfaceVariant.copy(alpha = 0.55f),
                                with(density) { 1.2.dp.toPx() }, dashed = true,
                            )
                            // Ground track: past solid, future dashed.
                            drawGeoLine(
                                camera, track.filter { it.epochSec <= nowSec }.map { it.lon to it.lat },
                                cs.primary, with(density) { 2.dp.toPx() }, dashed = false,
                            )
                            drawGeoLine(
                                camera, track.filter { it.epochSec >= nowSec }.map { it.lon to it.lat },
                                cs.primary.copy(alpha = 0.55f), with(density) { 2.dp.toPx() }, dashed = true,
                            )
                            TileLoader.endPass()
                        }
                        // Observer's place: a small quiet dot, no label.
                        Box(
                            Modifier
                                .anchorAt(camera, Mercator.x(lon), Mercator.y(lat))
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(cs.tertiary)
                                .border(1.5.dp, cs.surface, CircleShape),
                        )
                        fix?.let { f ->
                            IssMarker(
                                Modifier.anchorAt(
                                    camera, Mercator.x(f.lon), Mercator.y(f.lat),
                                    ay = 1f, dy = with(density) { 7.dp.toPx() },
                                ),
                            )
                        }
                        if (tle?.stale == true) {
                            Surface(
                                shape = CircleShape,
                                color = cs.errorContainer,
                                contentColor = cs.onErrorContainer,
                                shadowElevation = 3.dp,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                            ) {
                                Text(
                                    stringResource(R.string.a5issmap_stale),
                                    Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        // BC: transient answer to a tap on the re-centre
                        // button with no fix. Same string as the persistent
                        // offline chip in the middle of the map; it never
                        // overlaps the stale chip above (stale needs a TLE,
                        // this hint needs the lack of one).
                        if (noFixHint) {
                            Surface(
                                shape = CircleShape,
                                color = cs.errorContainer,
                                contentColor = cs.onErrorContainer,
                                shadowElevation = 3.dp,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                            ) {
                                Text(
                                    stringResource(R.string.a5issmap_offline),
                                    Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh.copy(alpha = 0.9f),
                            contentColor = cs.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                        ) {
                            Text(
                                if (TileLoader.cartoBlocked.value) "© OpenStreetMap contributors" else "© OpenStreetMap © CARTO",
                                Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        FloatingActionButton(
                            onClick = {
                                val f = fix
                                if (f != null) {
                                    camera.flyTo(scope, f.lat, f.lon, camera.zoom, motion.slowSpatialSpec())
                                } else {
                                    // No fix (no TLE): nothing to centre on —
                                    // say so instead of silently doing nothing.
                                    noFixHintNonce++
                                }
                            },
                            shape = CircleShape,
                            containerColor = glassOr(cs.surfaceContainerHigh),
                            contentColor = cs.onSurface,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).touchPhysics(),
                        ) { Icon(Icons.Rounded.MyLocation, stringResource(R.string.a5issmap_cd_recenter)) }
                        // No TLE at all (fresh install, no cache, no
                        // network): the map has nothing to draw. While a
                        // load is in flight the chip says Loading instead
                        // of the offline message — that covers the first
                        // entry as well as a retry — and the button is
                        // gone until the load settles, so a second tap
                        // cannot start a second load. On success the
                        // chip and button vanish with the fix (the
                        // LaunchedEffect on fix centres the camera).
                        if (tle == null) {
                            Column(
                                Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = cs.errorContainer,
                                    contentColor = cs.onErrorContainer,
                                    shadowElevation = 3.dp,
                                ) {
                                    Text(
                                        stringResource(if (loading) R.string.map_loading else R.string.a5issmap_offline),
                                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                                if (!loading) {
                                    FilledTonalButton(onClick = onRetry, modifier = Modifier.touchPhysics()) {
                                        Text(stringResource(R.string.map_retry))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                SectionCard(
                    stringResource(R.string.a5issmap_live_title),
                    Icons.Rounded.SatelliteAlt, MaterialShapes.Cookie9Sided,
                    // 40 dp badge (20 dp glyph): the satellite reads as a
                    // generic blob at the default 32 dp.
                    badgeSize = 40.dp,
                ) {
                    val f = fix
                    if (f != null) {
                        FactRow(stringResource(R.string.a5issmap_latitude), formatLat(f.lat))
                        FactRow(stringResource(R.string.a5issmap_longitude), formatLon(f.lon))
                        FactRow(
                            stringResource(R.string.a5issmap_altitude),
                            "${fmt.distanceNum(f.altitudeKm * 1000)} ${fmt.distanceUnit}",
                        )
                        // Same warning as the chip on the map: the live
                        // position comes from an old orbit. (Not the
                        // offline-passes string: that one is about passes.)
                        if (tle?.stale == true) {
                            Gap()
                            Note(stringResource(R.string.a5issmap_stale))
                        }
                    } else {
                        Text(
                            stringResource(R.string.a3feat_sat_offline_note),
                            Modifier.padding(horizontal = 18.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                SectionCard(
                    stringResource(R.string.a5issmap_next_passes),
                    Icons.Rounded.Schedule, MaterialShapes.Cookie6Sided,
                ) {
                    when {
                        passes == null -> Text(
                            stringResource(R.string.a3feat_sat_loading),
                            Modifier.padding(horizontal = 18.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        passes?.isOffline(Satellites.Tracked.ISS) == true && issPasses.isEmpty() -> Text(
                            stringResource(R.string.a3feat_sat_offline_note),
                            Modifier.padding(horizontal = 18.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        issPasses.isEmpty() -> Text(
                            stringResource(R.string.a3feat_sat_no_pass),
                            Modifier.padding(horizontal = 18.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            issPasses.forEach { p ->
                                FactRow(
                                    p.satellite.displayName,
                                    fmt.time(p.maxTime),
                                    "${fmt.dayName(fmt.localDate(p.maxTime), today)} · " +
                                        stringResource(
                                            R.string.a3feat_sat_pass,
                                            p.maxElevation.roundToInt(),
                                            WeatherInfo.compass(p.maxAzimuth),
                                            p.durationMin.roundToInt(),
                                        ),
                                    icon = Icons.Rounded.SatelliteAlt,
                                    shape = MaterialShapes.Cookie6Sided,
                                    // 40 dp badge (20 dp glyph): at the default 32 dp the
                                    // satellite glyph read as a generic blob on the phone.
                                    badgeSize = 40.dp,
                                )
                            }
                        }
                    }
                    // No aggregate offline note here: passes.offline covers
                    // Tiangong and Hubble too, so it warned about fresh ISS
                    // passes when only another satellite lost its TLE. Its
                    // only per-satellite trigger for the ISS cannot happen
                    // with passes listed — a missing ISS TLE yields no ISS
                    // passes (the empty branch above) — and a stale ISS TLE
                    // is already covered by the note below.
                    // Stale TLE (old cache or the copy bundled with the app):
                    // the times above were computed from out-of-date orbital
                    // data, so they may be off. Per-satellite, from the
                    // passes themselves — not the aggregate Result.stale,
                    // which also covers Tiangong and Hubble. (The map chip
                    // above flags the same stale TLE for the live position,
                    // from the screen's own TLE load on the same cache.)
                    if (passes?.isStale(Satellites.Tracked.ISS) == true && issPasses.isNotEmpty()) {
                        Gap()
                        Note(stringResource(R.string.a3feat_sat_stale))
                    }
                }
            }
            item {
                Note(stringResource(R.string.a3feat_sat_note))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------

// EE (2026-12-10): cardinal points localised — in pt-BR east is "L"
// and west is "O" (d_dir_e/d_dir_w), not the fixed English "E"/"W".
private fun formatLat(lat: Double): String =
    String.format(Locale.getDefault(), "%.1f° %s", abs(lat), if (lat >= 0) L.s(R.string.d_dir_n) else L.s(R.string.d_dir_s))

private fun formatLon(lon: Double): String =
    String.format(Locale.getDefault(), "%.1f° %s", abs(lon), if (lon >= 0) L.s(R.string.d_dir_e) else L.s(R.string.d_dir_w))

/**
 * Day/night terminator as (lon, lat) points: the great circle 90° from the sub-solar
 * point (φs, λs) is tan φ = −cos φs · cos(λ − λs) / sin φs.
 *
 * Evaluated with atan, not atan2: the latitude is a single-valued function of
 * longitude in (−90, 90). atan2 returns the other branch (latitude ∓ 180°)
 * whenever the sub-solar point is south — sin φs < 0, about September to March —
 * which squashed the whole terminator onto the top/bottom edges of the map
 * (December: latitudes −177°..177° instead of −67°..67°). At the exact equinox
 * the 0/0 at the equator crossing is NaN and reads as latitude 0, where the
 * terminator does cross the equator; elsewhere a 0 denominator is ±∞ and atan
 * gives ±90°, the terminator through the poles, as it should.
 */
private fun terminatorPoints(subLat: Double, subLon: Double): List<Pair<Double, Double>> {
    val phiS = subLat * PI / 180.0
    val lamS = subLon * PI / 180.0
    return (-180..180 step 3).map { lonDeg ->
        val dLam = lonDeg * PI / 180.0 - lamS
        val ratio = -cos(phiS) * cos(dLam) / sin(phiS)
        val lat = if (ratio.isNaN()) 0.0 else atan(ratio) * 180.0 / PI
        lonDeg.toDouble() to lat
    }
}

/**
 * Draws a (lon, lat) polyline on the map. The path breaks where the drawn line
 * would jump across the screen, so it never streaks across the map. The jump is
 * detected on the wrapped world x — the coordinate the point is actually drawn
 * at, relative to the camera — not on the raw world x and not on screen pixels.
 * A screen test breaks every long segment once zoomed in (ISS fixes are 60 s
 * apart, ~4.1°, ~990 px at z7, threshold ~half the viewport), which erased the
 * track and the terminator entirely above ~z6; a raw-world test only catches the
 * data crossing the antimeridian. The wrapped test catches both: the terminator
 * spans all longitudes, so it always crosses the meridian opposite the camera
 * centre once, and without this break it drew one full-width line across the
 * map. In wrapped world units the test is zoom-independent — genuine neighbours
 * are ~0.01 apart (60 s of track, 3° of terminator) — so 0.5 can never break a
 * real segment, at any zoom. It also keeps the track continuous when the camera
 * sits on the antimeridian, where the raw test cut one segment out.
 */
private fun DrawScope.drawGeoLine(
    camera: MapCamera,
    points: List<Pair<Double, Double>>,
    color: Color,
    widthPx: Float,
    dashed: Boolean,
) {
    if (points.size < 2) return
    val path = Path()
    var penDown = false
    var prevW = 0.0
    for ((lon, lat) in points) {
        val wx = Mercator.x(lon)
        val w = Mercator.wrapDelta(wx - camera.x)
        val x = camera.screenX(wx)
        val y = camera.screenY(Mercator.y(lat))
        if (!penDown || abs(w - prevW) > 0.5) {
            path.moveTo(x, y)
            penDown = true
        } else {
            path.lineTo(x, y)
        }
        prevW = w
    }
    drawPath(
        path, color,
        style = Stroke(
            widthPx, cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null,
        ),
    )
}

@Composable
private fun IssMarker(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val pulse by rememberInfiniteTransition(label = "iss-pulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "p",
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary, shadowElevation = 4.dp) {
            Row(
                Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.SatelliteAlt, null, Modifier.size(24.dp))
                Text("ISS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(3.dp))
        Canvas(Modifier.size(14.dp)) {
            val r = size.minDimension / 2
            drawCircle(cs.primary.copy(alpha = 0.35f * (1 - pulse)), r * (1f + pulse * 1.6f))
            drawCircle(cs.surface, r)
            drawCircle(cs.primary, r * 0.66f)
        }
    }
}
