@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package dev.aetheria.ui.map
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.runtime.Composable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Thermostat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.lifecycle.compose.currentStateAsState
import dev.aetheria.L
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.R
import dev.aetheria.data.Place
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import dev.aetheria.data.Settings
import dev.aetheria.data.WeatherInfo
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import dev.aetheria.ui.Fmt
import dev.aetheria.ui.theme.LocalAppColors
import dev.aetheria.ui.components.LocalBottomInset
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import dev.aetheria.ui.components.ShapeBadge
import dev.aetheria.ui.components.WeatherIcon
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassOr
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import java.time.ZoneId
import kotlin.math.abs
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ModalBottomSheet
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.material3.toShape

private const val INITIAL_ZOOM = 7.0
private const val RADAR_ALPHA = 0.75f
private const val FIELD_ALPHA = 0.55f
private const val RADAR_STALE_MS = 5 * 60_000L
private const val RADAR_POLL_MS = 60_000L
private const val GRID_STALE_MS = 45 * 60_000L
private const val STORMS_STALE_MS = 15 * 60_000L

/** Data that outlives the tab: switching away from the map and back keeps radar
 * frames, forecast grids and storms instead of downloading them again. */
@Stable
internal object MapSession {
    var radarIndex by mutableIntStateOf(0)
    var radar by mutableStateOf<RadarData?>(null)
    var stormsAt = 0L
    var grid by mutableStateOf<FieldGrid?>(null)
    var playing by mutableStateOf<Boolean?>(null)
    var retry by mutableIntStateOf(0)
    var storms by mutableStateOf<List<Storm>?>(null)
    var error by mutableStateOf<String?>(null)
    var loading by mutableIntStateOf(0)
    val grids = ArrayList<FieldGrid>()

    private fun errorMessage(what: String): String {
        val res = mapOf(
            "radar" to R.string.map_error_radar,
            "forecast map" to R.string.map_error_forecast,
            "storms" to R.string.map_error_storms,
        )[what] ?: R.string.map_error_generic
        return L.s(res)
    }

    private fun clearError(what: String) {
        if (error == null || errorKey != what) return
        error = null
        errorKey = null
    }

    private fun fail(what: String) {
        errorKey = what
        error = errorMessage(what)
    }

    suspend fun <T> fetch(what: String, load: suspend () -> T): T? {
        loading++
        val outcome = runCatching { load() }
        loading--
        if (outcome.isFailure) {
            val e = outcome.exceptionOrNull()!!
            if (e is CancellationException || e !is Exception) throw e
            fail(what)
            return null
        }
        clearError(what)
        return outcome.getOrNull()
    }

    /**
     * Radar playback: advances only once the next frame's visible tiles are in
     * memory, so the animation never flickers on a slow connection.
     */
    suspend fun playRadar(camera: MapCamera, radar: RadarData) {
        while (true) advanceRadarFrame(camera, radar)
    }

    private suspend fun advanceRadarFrame(camera: MapCamera, radar: RadarData) {
        delay(if (radarIndex >= radar.frames.lastIndex) 1500 else 550)
        val next = (radarIndex + 1) % radar.frames.size
        withTimeoutOrNull(3000) {
            snapshotFlow { TileLoader.version.intValue; missingTiles(camera, radar.frames[next].source) }.first { it == 0 }
        }
        radarIndex = next
    }

    /** Keeps radar frames fresh while the radar layer is shown; re-checks every minute. */
    suspend fun pollRadar(animations: Boolean) {
        while (true) pollRadarOnce(animations)
    }

    private suspend fun pollRadarOnce(animations: Boolean) {
        refreshRadarIfStale(animations)
        delay(RADAR_POLL_MS)
    }

    private suspend fun refreshRadarIfStale(animations: Boolean) {
        val current = radar
        if (current != null && System.currentTimeMillis() - current.fetchedAt <= RADAR_STALE_MS) return
        val wasLatest = current == null || radarIndex >= current.latestPast
        val fresh = fetch("radar") { MapData.radar() } ?: return
        radar = fresh
        if (wasLatest || radarIndex > fresh.frames.lastIndex) radarIndex = fresh.latestPast
        if (playing == null) playing = animations
    }

    /**
     * Makes sure a forecast grid covers the current viewport: reuses the live
     * grid or a cached one, otherwise downloads the grid around the camera.
     */
    suspend fun refreshGridFor(camera: MapCamera, hour: Int, onHour: (Int) -> Unit) {
        if (camera.width == 0 || camera.height == 0) return
        fun fresh(g: FieldGrid) = System.currentTimeMillis() - g.fetchedAt < GRID_STALE_MS
        val current = grid
        if (current != null && fresh(current) && current.spec.covers(camera)) return
        delay(600)
        val cached = grids.lastOrNull { fresh(it) && it.spec.covers(camera) }
        if (cached != null) {
            grid = cached
            return
        }
        val spec = GridSpec.around(camera)
        val fetched = fetch("forecast map") { MapData.grid(spec) } ?: return
        // An empty grid (no hourly values) would crash every hour lookup
        // below: coerceIn(0, hours - 1) throws on an empty range. Treat
        // it as a failed fetch and keep the previous grid instead.
        if (fetched.hours == 0) return
        grids += fetched
        while (grids.size > 6) grids.removeAt(0)
        grid = fetched
        if (hour > fetched.hours - 1) onHour(0)
    }

    /** Downloads the active-storms list when it is missing or stale. */
    suspend fun refreshStorms() {
        if (storms != null && System.currentTimeMillis() - stormsAt <= STORMS_STALE_MS) return
        val fresh = fetch("storms") { MapData.storms() } ?: return
        storms = fresh
        stormsAt = System.currentTimeMillis()
    }

    /** Untranslated `what` key of the request that produced [error]. */
    private var errorKey: String? = null
}

private class FieldImage(
    val grid: FieldGrid,
    val layer: MapLayer,
    val image: ImageBitmap,
)

/** Renders one forecast field (temperature / wind / clouds / precipitation) to a bitmap, off the UI thread. */
private suspend fun renderFieldImage(grid: FieldGrid?, layer: MapLayer, hour: Int, dark: Boolean): FieldImage? {
    val ramp = Ramp.forLayer(layer, dark)
    val values = grid?.values(layer)
    if (grid == null || grid.hours == 0 || ramp == null || values == null) return null
    val h = hour.coerceIn(0, grid.hours - 1)
    val bitmap = withContext(Dispatchers.Default) { buildField(grid, values, h, ramp).asImageBitmap() }
    return FieldImage(grid, layer, bitmap)
}

/** Full-screen map tab: basemap, radar and forecast layers, saved places and storms. */
@Composable
fun MapScreen(
    center: Place, markers: List<MapMarker>,
    settings: Settings, onOpenPlace: (key: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appContext = LocalContext.current
    remember { TileLoader.init(appContext) }
    DisposableEffect(Unit) {
        onDispose { TileLoader.cancelAll(); TileLoader.trimMemory() }
    }
    val dark = LocalAppColors.current.isDark
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    val haptics = LocalHapticFeedback.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val scope = rememberCoroutineScope()
    val fmt = remember(settings) { Fmt(settings, ZoneId.systemDefault()) }
    val resumed = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val tick: (HapticFeedbackType) -> Unit = { if (settings.haptics) haptics.performHapticFeedback(it) }

    val camera = rememberSaveable(saver = MapCamera.Saver) {
        MapCamera(x = Mercator.x(center.lon), y = Mercator.y(center.lat), zoom = INITIAL_ZOOM)
    }
    camera.tileSize = with(density) { 256.dp.toPx() }
    var hour by rememberSaveable { mutableIntStateOf(0) }
    var layer by rememberSaveable { mutableStateOf(MapLayer.RADAR) }
    var openStorm by remember { mutableStateOf<Storm?>(null) }
    var showSources by remember { mutableStateOf(false) }
    val session = MapSession
    val flyTo: (Double, Double, Double) -> Unit = { lat, lon, minZoom ->
        camera.flyTo(scope, lat, lon, maxOf(camera.zoom, minZoom), motion.slowSpatialSpec())
    }
    val onLayerChange: (MapLayer) -> Unit = {
        tick(HapticFeedbackType.SegmentTick)
        layer = it
    }
    val onHourChange: (Int) -> Unit = {
        if (it != hour) tick(HapticFeedbackType.SegmentFrequentTick)
        hour = it
    }
    val onStormSelect: (Storm) -> Unit = { storm ->
        openStorm = storm
        flyTo(storm.lat, storm.lon, 5.0)
    }
    val onRecenterMap: () -> Unit = {
        tick(HapticFeedbackType.Confirm)
        flyTo(center.lat, center.lon, INITIAL_ZOOM)
    }

    // Follow the app's selected place when it changes (not on first show: keep the restored camera).
    var lastCenterKey by rememberSaveable { mutableStateOf(center.key) }
    LaunchedEffect(center.key) {
        if (center.key == lastCenterKey) return@LaunchedEffect
        lastCenterKey = center.key
        flyTo(center.lat, center.lon, 6.0)
    }

    // ---- loading

    LaunchedEffect(layer == MapLayer.RADAR, session.retry, resumed) {
        if (layer != MapLayer.RADAR || !resumed) return@LaunchedEffect
        session.pollRadar(settings.animations)
    }

    LaunchedEffect(layer.isModel, session.retry) {
        if (!layer.isModel) return@LaunchedEffect
        snapshotFlow { camera.x + camera.y * 3 + camera.zoom * 7 + camera.width * 11.0 + camera.height * 13.0 }
            .collectLatest { session.refreshGridFor(camera, hour) { hour = it } }
    }

    LaunchedEffect(layer == MapLayer.STORMS, session.retry) {
        if (layer != MapLayer.STORMS) return@LaunchedEffect
        session.refreshStorms()
    }

    // Radar playback advances only once the next frame's visible tiles are in memory (no flicker).
    val radar = session.radar
    val playing = session.playing == true && resumed && layer == MapLayer.RADAR
    LaunchedEffect(playing, radar) {
        if (!playing || radar == null || radar.frames.size < 2) return@LaunchedEffect
        session.playRadar(camera, radar)
    }

    val field by produceState<FieldImage?>(null, session.grid, layer, hour, dark) {
        value = renderFieldImage(session.grid, layer, hour, dark)
    }

    // ---- drawing resources, allocated once and reused every frame

    val baseSource = TileLoader.basemap(dark)
    val background = scheme.surfaceContainerLow
    val ink = if (dark) Color.White else Color(0xFF1B1B1F)
    val arrowPath = remember(density) { windArrowPath(with(density) { 18.dp.toPx() }) }
    val arrowColor = ink.copy(alpha = if (dark) 0.85f else 0.75f)
    val radarIndex = session.radarIndex
    val mapModifier = Modifier
        .fillMaxSize()
        .onSizeChanged {
            camera.width = it.width
            camera.height = it.height
        }
        .mapGestures(camera, scope) { motion.defaultSpatialSpec() }

    val boxModifier = modifier
        .background(background)
        .clipToBounds()
        .fillMaxSize()

    Box(boxModifier) {
        Canvas(mapModifier) {
            drawMap(camera, layer, radar, radarIndex, field, hour, baseSource, dark, arrowPath, arrowColor)
        }

        // ---- map-pinned content

        val currentField = field
        if (layer.isModel && currentField != null && currentField.layer == layer) {
            FieldLabels(currentField, hour, camera, fmt)
        }
        if (layer == MapLayer.STORMS) {
            StormMarkers(session.storms, camera, settings.animations) { openStorm = it }
        }
        MapMarkers(markers, fmt, camera, settings.animations, onOpenPlace)

        // ---- chrome (top scrim and panels)

        // Soft scrim keeping the status bar legible over busy map areas.
        val scrimHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 24.dp
        Box(
            Modifier.fillMaxWidth().height(scrimHeight)
                .background(Brush.verticalGradient(listOf(scheme.surface.copy(alpha = 0.7f), Color.Transparent))),
        )

        TopPanel(
            layer, fmt, radar, radarIndex, currentField, hour, session.storms, session.loading > 0, session.error,
            onRetry = { session.error = null; session.retry++ },
            onStorm = onStormSelect,
        )

        // Bottom controls: timeline cards and the layer picker.
        BottomPanel(
            radar = radar,
            layer = layer,
            onLayer = onLayerChange,
            radarIndex = radarIndex,
            playing = session.playing == true,
            onPlayToggle = {
                tick(HapticFeedbackType.ToggleOn)
                session.playing = session.playing != true
            },
            onRadarIndex = {
                if (it != session.radarIndex) tick(HapticFeedbackType.SegmentFrequentTick)
                session.playing = false
                session.radarIndex = it
            },
            grid = session.grid,
            hour = hour,
            onHour = onHourChange,
            fmt = fmt,
            onRecenter = onRecenterMap,
        ) { showSources = true }
    }

    if (showSources) {
        SourcesSheet { showSources = false }
    }
    openStorm?.let { storm -> StormSheet(storm, fmt) { openStorm = null } }
}

// Drawing the map
// ---------------------------------------------------------------------------------------------

/** Base tiles plus the active layer — radar frames or a forecast field. */
private fun DrawScope.drawMap(
    camera: MapCamera, layer: MapLayer,
    radar: RadarData?, radarIndex: Int,
    field: FieldImage?, hour: Int,
    baseSource: TileSource, dark: Boolean,
    arrow: Path, arrowColor: Color,
) {
    TileLoader.version.intValue // repaint when tiles arrive
    val baseFilter = if (dark && baseSource === TileSource.Osm) DarkMapFilter else null
    drawTiles(camera, baseSource, 1f, priority = 0, colorFilter = baseFilter)
    when {
        layer == MapLayer.RADAR && radar != null && radar.frames.isNotEmpty() -> drawRadar(camera, radar, radarIndex)
        layer.isModel -> field?.let { f ->
            if (f.layer == layer) drawField(camera, f, hour, arrow, arrowColor)
        }
    }
    TileLoader.endPass()
}

/** Draws the current radar frame and preloads the frames that come next. */
private fun DrawScope.drawRadar(camera: MapCamera, radar: RadarData, radarIndex: Int) {
    val idx = radarIndex.coerceIn(0, radar.frames.lastIndex)
    val currentSource = radar.frames[idx].source
    drawTiles(camera, currentSource, RADAR_ALPHA, priority = 1)
    preloadRadarFrames(camera, radar, idx, currentSource)
}

/** Preloads the frames that come next, but only as many as memory holds — otherwise the LRU would evict and re-read frames forever. */
private fun DrawScope.preloadRadarFrames(camera: MapCamera, radar: RadarData, idx: Int, currentSource: TileSource): Int {
    val perFrame = visibleTileCount(camera, currentSource).coerceAtLeast(1)
    val ahead = minOf(radar.frames.size - 1, TileLoader.overlayTileCapacity / perFrame - 1)
    for (k in 1..ahead) {
        prefetchTiles(camera, radar.frames[(idx + k) % radar.frames.size].source, priority = 2)
    }
    return ahead
}

/** Arrow pointing up (north), centred on the origin. */
private fun windArrowPath(len: Float): Path {
    val half = len / 2
    val headLen = len * 0.42f
    val headW = len * 0.3f
    val shaftW = len * 0.09f
    val path = Path().apply {
        moveTo(0f, -half)
        lineTo(headW, -half + headLen)
        lineTo(shaftW, -half + headLen * 0.82f)
        lineTo(shaftW, half)
        lineTo(-shaftW, half)
        lineTo(-shaftW, -half + headLen * 0.82f)
        lineTo(-headW, -half + headLen)
        close()
    }
    return path
}

/** Draws one forecast field: the raster image and (for wind) arrows. */
private fun DrawScope.drawField(
    camera: MapCamera, f: FieldImage,
    hour: Int, arrow: Path,
    arrowColor: Color,
) {
    val spec = f.grid.spec
    val world = camera.worldSize
    val widthPx = ((spec.x1 - spec.x0) * world).toFloat()
    val left = camera.screenX((spec.x0 + spec.x1) / 2) - widthPx / 2
    val top = camera.screenY(spec.y0)
    val bottom = camera.screenY(spec.y1)
    drawImage(
        f.image, IntOffset.Zero, IntSize(f.image.width, f.image.height),
        IntOffset(left.roundToInt(), top.roundToInt()), IntSize(widthPx.roundToInt(), (bottom - top).roundToInt()),
        alpha = FIELD_ALPHA, filterQuality = FilterQuality.Low,
    )
    if (f.layer == MapLayer.WIND) drawWindArrows(f, hour, left, top, widthPx, bottom - top, arrow, arrowColor)
}

/** Wind arrows, one per grid cell, pointing where the wind is going. Returns how many were drawn. */
private fun DrawScope.drawWindArrows(
    f: FieldImage,
    hour: Int,
    left: Float,
    top: Float,
    widthPx: Float,
    heightPx: Float,
    arrow: Path,
    arrowColor: Color,
): Int {
    val grid = f.grid
    val spec = grid.spec
    val base = hour.coerceIn(0, grid.hours - 1) * spec.size
    var drawn = 0
    for (j in 0 until spec.rows) {
        for (i in 0 until spec.cols) {
            val k = base + j * spec.cols + i
            if (drawWindArrow(grid, k, i, j, spec, left, top, widthPx, heightPx, arrow, arrowColor)) drawn++
        }
    }
    return drawn
}

/** One arrow: skipped when the cell has no wind or sits off-screen. */
private fun DrawScope.drawWindArrow(
    grid: FieldGrid, k: Int, i: Int, j: Int, spec: GridSpec,
    left: Float, top: Float, widthPx: Float, heightPx: Float,
    arrow: Path, arrowColor: Color,
): Boolean {
    val speed = grid.wind[k]
    val direction = grid.windDir[k]
    if (speed.isNaN() || direction.isNaN()) return false
    val x = left + widthPx * i / (spec.cols - 1)
    val y = top + heightPx * j / (spec.rows - 1)
    val margin = 40f
    if (x < -margin || y < -margin || x > size.width + margin || y > size.height + margin) return false
    val scale = 0.75f + (speed / 60f).coerceIn(0f, 1f) * 0.6f
    // Meteorological direction is where the wind comes FROM; the arrow shows where it goes.
    rotate(direction + 180f, pivot = Offset(x, y)) {
        translate(x, y) {
            scale(scale, scale, pivot = Offset.Zero) { drawPath(arrow, arrowColor) }
        }
    }
    return true
}

// Composables pinned to the map
// ---------------------------------------------------------------------------------------------

/** Active storms pinned to their positions; tapping one opens its sheet. */
@Composable
private fun StormMarkers(storms: List<Storm>?, camera: MapCamera, animate: Boolean, onStorm: (Storm) -> Unit): Unit =
    storms.orEmpty().forEach { storm ->
        StormMarkerAt(storm, camera, animate, onStorm)
    }

/** One storm marker, keyed so it survives list updates. */
@Composable
private fun StormMarkerAt(storm: Storm, camera: MapCamera, animate: Boolean, onStorm: (Storm) -> Unit): Unit =
    key(storm.id, storm.name) {
        StormMarker(
            storm, animate,
            Modifier.anchorAt(camera, Mercator.x(storm.lon), Mercator.y(storm.lat), ay = 0.33f),
        ) { onStorm(storm) }
    }

/**
 * Saved places and the device location, pinned to the map. Saved
 * markers draw first so the device dot sits on top of them.
 */
@Composable
private fun MapMarkers(
    markers: List<MapMarker>,
    fmt: Fmt,
    camera: MapCamera,
    animate: Boolean,
    onOpenPlace: (key: String) -> Unit,
) {
    val showNames by remember { derivedStateOf { camera.zoom >= 6.0 } }
    val dotOffset = with(LocalDensity.current) { 7.dp.toPx() }
    MapMarkerList(markers, fmt, camera, showNames, animate, dotOffset, onOpenPlace)
}

/** The sorted markers, each pinned to the map. */
@Composable
private fun MapMarkerList(markers: List<MapMarker>, fmt: Fmt, camera: MapCamera, showNames: Boolean, animate: Boolean, dotOffset: Float, onOpenPlace: (key: String) -> Unit): Unit =
    markers.sortedBy { mapOf(MarkerKind.SAVED to 0, MarkerKind.SELF to 1)[it.kind] ?: 0 }.forEach { marker ->
        MapMarkerAt(marker, fmt, camera, showNames, animate, dotOffset, onOpenPlace)
    }

/** One marker, keyed by its place and kind. */
@Composable
private fun MapMarkerAt(marker: MapMarker, fmt: Fmt, camera: MapCamera, showNames: Boolean, animate: Boolean, dotOffset: Float, onOpenPlace: (key: String) -> Unit): Unit =
    key(marker.key, marker.kind) {
        PlaceMarker(
            marker, fmt, showNames, animate,
            Modifier.anchorAt(camera, Mercator.x(marker.lon), Mercator.y(marker.lat), ay = 1f, dy = dotOffset),
        ) { onOpenPlace(marker.key) }
    }

/** The value shown at one grid cell, formatted for the layer (null = no label here). */
private fun labelFor(layer: MapLayer, fmt: Fmt, value: Double): String? = when (layer) {
    MapLayer.TEMPERATURE -> fmt.temp(value)
    MapLayer.WIND -> fmt.windNum(value)
    MapLayer.CLOUDS -> fmt.pct(value)
    MapLayer.PRECIPITATION -> if (value >= 0.1) fmt.precip(value) else null
    else -> null
}

/** Value labels over the forecast field, one per grid cell. */
@Composable
private fun FieldLabels(f: FieldImage, hour: Int, camera: MapCamera, fmt: Fmt) {
    val grid = f.grid
    val spec = grid.spec
    val values = grid.values(f.layer) ?: return
    val h = hour.coerceIn(0, grid.hours - 1)
    val base = h * spec.size
    val wind = f.layer == MapLayer.WIND
    val dy = with(LocalDensity.current) { if (wind) 20.dp.toPx() else 0f }
    val labels = (1 until spec.rows - 1 step 2).flatMap { j ->
        (1 until spec.cols - 1 step 2).mapNotNull { i ->
            val v = values[base + j * spec.cols + i].toDouble()
            if (v.isNaN()) return@mapNotNull null
            labelFor(f.layer, fmt, v)?.let { text -> Triple(i, j, text) }
        }
    }
    labels.forEach { (i, j, text) -> key(i, j) { ValueChip(text, Modifier.anchorAt(camera, spec.px(i), spec.py(j), dy = dy)) } }
}

/** Small pill with one grid value. */
@Composable
private fun ValueChip(text: String, chipModifier: Modifier): Unit =
    Surface(
        chipModifier,
        shape = CircleShape,
        shadowElevation = 1.dp,
        color = glassOr(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f)),
        border = glassBorderOr(null),
    ) {
        ValueChipText(text)
    }

/** The value text inside the pill. */
@Composable
private fun ValueChipText(text: String): Unit =
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        fontWeight = FontWeight.Bold,
    )

/** Accessibility description: "Lisbon, 21°, Clear sky". */
private fun markerDescription(m: MapMarker, fmt: Fmt): String = buildString {
    append(m.label)
    if (m.temp != null) append(", ").append(fmt.temp(m.temp))
    if (m.code != null) append(", ").append(WeatherInfo.describe(m.code, m.isDay))
}

/** The leading avatar: a compass needle for the device, a spacer for saved places. */
@Composable
private fun MarkerAvatar(m: MapMarker): Unit =
    if (m.kind == MarkerKind.SELF) {
        Icon(Icons.Rounded.NearMe, null, Modifier.size(18.dp))
    } else {
        Spacer(Modifier.width(2.dp))
    }

@Composable
private fun PlaceMarker(m: MapMarker, fmt: Fmt,
    showName: Boolean, animate: Boolean,
    modifier: Modifier, onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val container: Color
    val content: Color
    if (m.kind == MarkerKind.SELF) {
        container = cs.primary
        content = cs.onPrimary
    } else {
        container = cs.surfaceContainerHighest
        content = cs.onSurface
    }
    val description = markerDescription(m, fmt)
    MarkerColumn(modifier, description, container, content, m, fmt, showName, animate, onClick)
}

/** The marker's vertical stack: the chip with its avatar, icon, temperature and name, then the dot. */
@Composable
private fun MarkerColumn(
    modifier: Modifier, description: String, container: Color, content: Color,
    m: MapMarker, fmt: Fmt, showName: Boolean, animate: Boolean, onClick: () -> Unit,
): Unit =
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val cs = MaterialTheme.colorScheme
        Surface(
            shape = CircleShape,
            color = container,
            onClick = onClick,
            shadowElevation = 4.dp,
            contentColor = content, modifier = Modifier.touchPhysics(),
        ) {
            MarkerChipRow(m, fmt, showName, cs)
        }
        Spacer(Modifier.height(3.dp))
        LocationDot(container, pulsing = m.kind == MarkerKind.SELF && animate)
    }

/** The chip's row: avatar, weather icon, temperature and name. */
@Composable
private fun MarkerChipRow(m: MapMarker, fmt: Fmt, showName: Boolean, cs: ColorScheme): Unit =
    Row(
        Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarkerAvatar(m)
        MarkerWeatherIcon(m, cs)
        MarkerTemperature(m, fmt)
        MarkerNameLabel(showName, m)
    }

/** The temperature, shown when the marker carries one. */
@Composable
private fun MarkerTemperature(m: MapMarker, fmt: Fmt) {
    if (m.temp == null) return
    Text(fmt.temp(m.temp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
}

/** Round weather icon, only when the marker carries a condition code. */
@Composable
private fun MarkerWeatherIcon(m: MapMarker, cs: ColorScheme) {
    if (m.code == null) return
    Box(
        Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (m.kind == MarkerKind.SAVED) Color.Transparent else cs.surfaceContainerLowest.copy(alpha = 0.9f))
            .padding(3.dp),
    ) { WeatherIcon(m.code, m.isDay, Modifier.fillMaxSize()) }
}

/** The place name, shown on its own when there is no temperature to anchor the chip. */
@Composable
private fun MarkerNameLabel(showName: Boolean, m: MapMarker): Unit =
    AnimatedVisibility(
        showName || m.temp == null,
        enter = expandHorizontally() + fadeIn(),
        exit = shrinkHorizontally() + fadeOut(),
    ) {
        MarkerNameText(m)
    }

/** The name text, capped at 120 dp with an ellipsis. */
@Composable
private fun MarkerNameText(m: MapMarker): Unit =
    Text(
        m.label,
        Modifier.widthIn(max = 120.dp),
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )

/** Expanding ring progress for the pulsing device dot; -1 when the dot is static. */
@Composable
private fun rememberPulse(pulse: Boolean): Float {
    if (!pulse) return -1f
    val transition = rememberInfiniteTransition(label = "pulse")
    val v by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "p")
    return v
}

/** The device dot: a ring with a pulsing halo when animating. */
@Composable
private fun LocationDot(color: Color, pulsing: Boolean) {
    val ring = MaterialTheme.colorScheme.surface
    val progress = rememberPulse(pulsing)
    DotCanvas(ring, color, progress)
}

/** The dot on the canvas: an optional expanding ring plus the dot itself. */
@Composable
private fun DotCanvas(ring: Color, color: Color, progress: Float): Unit =
    Canvas(Modifier.size(14.dp)) {
        val r = size.minDimension / 2
        if (progress >= 0f) drawCircle(color.copy(alpha = 0.35f * (1 - progress)), r * (1f + progress * 1.6f))
        drawDot(ring, color, r)
    }

/** The dot itself: a ring with a smaller coloured centre. */
private fun DrawScope.drawDot(ring: Color, color: Color, r: Float) {
    drawCircle(ring, r)
    drawCircle(color, r * 0.66f)
}

/** The cyclone's rotation angle; 0 when animation is off. */
@Composable
private fun rememberSpin(animate: Boolean): Float {
    if (!animate) return 0f
    val transition = rememberInfiniteTransition(label = "storm")
    val v by transition.animateFloat(0f, -360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "r")
    return v
}

/**
 * The cyclone swirl: two arcs, drawn twice (outline under colour), mirrored
 * south of the equator, with the eye as three concentric circles.
 */
private fun DrawScope.drawCyclone(centre: Offset, radius: Float, rotation: Float, flip: Float, color: Color, outline: Color) {
    rotate(rotation * flip, pivot = centre) {
        scale(flip, 1f, pivot = centre) {
            drawSwirlPass(centre, radius, outline, radius * 0.34f)
            drawSwirlPass(centre, radius, color, radius * 0.2f)
        }
    }
    drawEye(centre, radius, color, outline)
}

/** One swirl pass: two arcs, one wide, one narrow, sharing the same centre. */
private fun DrawScope.drawSwirlPass(centre: Offset, radius: Float, passColor: Color, stroke: Float) {
    drawArc(passColor, 180f, 110f, false, Offset(centre.x - radius * 0.3f, centre.y - radius * 0.65f), Size(radius * 1.3f, radius * 1.3f), style = Stroke(stroke, cap = StrokeCap.Round))
    drawArc(passColor, 0f, 110f, false, Offset(centre.x - radius, centre.y - radius * 0.65f), Size(radius * 1.3f, radius * 1.3f), style = Stroke(stroke, cap = StrokeCap.Round))
}

/** The eye: three concentric circles at the swirl's centre. */
private fun DrawScope.drawEye(centre: Offset, radius: Float, color: Color, outline: Color) {
    drawCircle(outline, radius * 0.42f, centre)
    drawCircle(color, radius * 0.32f, centre)
    drawCircle(outline, radius * 0.12f, centre)
}

/** One storm on the map: rotating swirl above its name tag. */
@Composable
private fun StormMarker(
    storm: Storm, animate: Boolean,
    modifier: Modifier, onClick: () -> Unit,
) {
    val color = stormColor(storm)
    val outline = MaterialTheme.colorScheme.surface
    val rotation = rememberSpin(animate)
    val description = stringResource(R.string.map_storm_cd, storm.classLabel, storm.name)
    val badge = stormBadge(storm)
    val columnModifier = modifier
        .clip(RoundedCornerShape(20.dp))
        .touchPhysics().clickable(onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = description }
    StormCard(columnModifier, storm, rotation, color, outline, badge)
}

/** Short badge text: the category ("Cat 3") or the classification ("Tropical Storm"). */
@Composable
private fun stormBadge(storm: Storm): String =
    // Locale.ROOT: the classification is an English API value — with the
    // device locale (e.g. Turkish) a bare uppercase() would turn
    // "Tropical" into "TROPİCAL" (dotted capital I).
    if (storm.category > 0) stringResource(R.string.map_storm_cat_short, storm.category) else storm.classification.uppercase(java.util.Locale.ROOT)

/** The storm's card: the swirl above the name tag. */
@Composable
private fun StormCard(
    modifier: Modifier, storm: Storm, rotation: Float, color: Color, outline: Color, badge: String,
): Unit =
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StormSwirl(storm, rotation, color, outline)
        StormNameTag(storm, badge, color)
    }

/** The rotating cyclone swirl. */
@Composable
private fun StormSwirl(storm: Storm, rotation: Float, color: Color, outline: Color): Unit =
    Canvas(Modifier.size(44.dp)) {
        val r = size.minDimension / 2
        // Southern-hemisphere cyclones turn (and are drawn) the other way round.
        val flip = if (storm.lat < 0) -1f else 1f
        drawCyclone(center, r, rotation, flip, color, outline)
    }

/** The name tag under the swirl. */
@Composable
private fun StormNameTag(storm: Storm, badge: String, color: Color): Unit =
    Surface(shape = CircleShape, color = color, contentColor = Color(0xFF1B1B1F), shadowElevation = 3.dp) {
        StormNameText(storm, badge)
    }

/** The name text inside the tag. */
@Composable
private fun StormNameText(storm: Storm, badge: String): Unit =
    Text(
        stringResource(R.string.map_storm_marker, storm.name, badge),
        Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        fontWeight = FontWeight.Bold,
    )

// Overlay panels
// ---------------------------------------------------------------------------------------------

/** Toolbar icon per layer. */
private val LAYER_ICONS: Map<MapLayer, ImageVector> = mapOf(
    MapLayer.NONE to Icons.Rounded.Map,
    MapLayer.RADAR to Icons.Rounded.Radar,
    MapLayer.TEMPERATURE to Icons.Rounded.Thermostat,
    MapLayer.WIND to Icons.Rounded.Air,
    MapLayer.CLOUDS to Icons.Rounded.Cloud,
    MapLayer.PRECIPITATION to Icons.Rounded.WaterDrop,
    MapLayer.STORMS to Icons.Rounded.Cyclone,
)

private fun MapLayer.icon(): ImageVector = LAYER_ICONS.getValue(this)

/** Badge shape per layer. */
private val LAYER_SHAPES: Map<MapLayer, RoundedPolygon> = mapOf(
    MapLayer.NONE to MaterialShapes.Circle,
    MapLayer.RADAR to MaterialShapes.Cookie9Sided,
    MapLayer.TEMPERATURE to MaterialShapes.Sunny,
    MapLayer.WIND to MaterialShapes.Clover4Leaf,
    MapLayer.CLOUDS to MaterialShapes.Cookie7Sided,
    MapLayer.PRECIPITATION to MaterialShapes.Pill,
    MapLayer.STORMS to MaterialShapes.SoftBurst,
)

private fun MapLayer.shape(): RoundedPolygon = LAYER_SHAPES.getValue(this)

/** "−25 min", "+2 h", "+1 h 30 min" — radar frame offsets relative to the latest past frame. */
private fun relativeLabel(minutes: Long): String {
    if (minutes == 0L) return L.s(R.string.map_now)
    val amount = abs(minutes)
    val sign = if (minutes < 0) "−" else "+"
    return relativeLabelFor(amount, sign)
}

private fun relativeLabelFor(amount: Long, sign: String): String = when {
    amount < 60 -> L.s(R.string.map_rel_minutes, sign, amount)
    amount % 60 == 0L -> L.s(R.string.map_rel_hours, sign, amount / 60)
    else -> L.s(R.string.map_rel_hours_minutes, sign, amount / 60, amount % 60)
}

/** "−25 min" label for one radar frame, relative to the latest past frame. */
internal fun radarLabel(r: RadarData, i: Int): String {
    val latest = r.frames.getOrNull(r.latestPast)?.time ?: return ""
    val frame = r.frames.getOrNull(i) ?: return ""
    return relativeLabel((frame.time - latest) / 60)
}

/** "Now · Today, 14:00" style pair for one forecast hour. */
private fun hourLabel(fmt: Fmt, g: FieldGrid, h: Int): Pair<String, String> {
    val today = fmt.localDate(System.currentTimeMillis().div(1000))
    val i = h.coerceIn(0..g.hours - 1)
    val epoch = g.times[i]
    val day = fmt.dayName(fmt.localDate(epoch), today)
    val relative = if (i == 0) L.s(R.string.map_now) else L.s(R.string.map_rel_hours, "+", i)
    val label = L.s(R.string.map_day_time, day, fmt.hour(epoch))
    return relative to label
}

/** Subtitle under the layer title: radar time, model hour, storm count or a loading line. */
@Composable
private fun layerSubtitle(
    layer: MapLayer, fmt: Fmt,
    radar: RadarData?, radarIndex: Int,
    field: FieldImage?, hour: Int,
    storms: List<Storm>?,
): String = when {
    layer == MapLayer.RADAR && radar != null && radar.frames.isNotEmpty() -> {
        val frame = radar.frames[radarIndex.coerceIn(0, radar.frames.lastIndex)]
        stringResource(R.string.map_sub_radar, radarLabel(radar, radarIndex), fmt.time(frame.time))
    }
    layer == MapLayer.RADAR && radar != null -> stringResource(R.string.map_sub_radar_empty)
    layer.isModel && field != null -> {
        val (relative, dayTime) = hourLabel(fmt, field.grid, hour)
        stringResource(R.string.map_sub_model, relative, dayTime)
    }
    layer == MapLayer.STORMS && storms != null ->
        if (storms.isEmpty()) "NOAA National Hurricane Center"
        else pluralStringResource(R.plurals.map_sub_storms_active, storms.size, storms.size)
    else -> stringResource(R.string.map_loading)
}

/** The red error pill with a retry button. */
@Composable
private fun ErrorBanner(error: String, onRetry: () -> Unit): Unit =
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer, shadowElevation = 3.dp) {
        ErrorBannerRow(error, onRetry)
    }

/** The error row: icon, message and retry button. */
@Composable
private fun ErrorBannerRow(error: String, onRetry: () -> Unit): Unit =
    Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(error, style = MaterialTheme.typography.labelLarge)
        TextButton(onClick = onRetry, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.map_retry)) }
    }

/** "No active storms" pill shown when the hurricane centre reports an empty list. */
@Composable
private fun NoStormsBanner(): Unit =
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, shadowElevation = 3.dp) {
        NoStormsRow()
    }

/** The empty-state row: sun icon and message. */
@Composable
private fun NoStormsRow(): Unit =
    Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.WbSunny, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.map_no_storms), style = MaterialTheme.typography.labelLarge)
    }

/** Horizontally scrolling storm chips; tapping one flies the camera to it. */
@Composable
private fun StormChips(storms: List<Storm>, fmt: Fmt, onStorm: (Storm) -> Unit): Unit =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StormChipList(storms, fmt, onStorm)
    }

/** The chips themselves, one per storm. */
@Composable
private fun StormChipList(storms: List<Storm>, fmt: Fmt, onStorm: (Storm) -> Unit): Unit =
    storms.forEach { storm ->
        StormChip(storm, fmt, MaterialTheme.colorScheme, onStorm)
    }

/** One storm chip: cyclone dot, name and wind. */
@Composable
private fun StormChip(storm: Storm, fmt: Fmt, cs: ColorScheme, onStorm: (Storm) -> Unit): Unit =
    Surface(onClick = { onStorm(storm) }, shape = CircleShape, color = cs.surfaceContainerHigh, shadowElevation = 3.dp, modifier = Modifier.touchPhysics()) {
        StormChipRow(storm, fmt, cs)
    }

/** The chip's row: cyclone dot, name and wind. */
@Composable
private fun StormChipRow(storm: Storm, fmt: Fmt, cs: ColorScheme): Unit =
    Row(Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).clip(MaterialShapes.SoftBurst.toShape()).background(stormColor(storm)))
        Spacer(Modifier.width(8.dp))
        Text(storm.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        Text(fmt.wind(storm.windKmh), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
    }

/** Top info panel: layer title, subtitle, legend, error and storm chips. */
@Composable
private fun BoxScope.TopPanel(
    layer: MapLayer, fmt: Fmt,
    radar: RadarData?, radarIndex: Int,
    field: FieldImage?, hour: Int,
    storms: List<Storm>?, loading: Boolean,
    error: String?, onRetry: () -> Unit,
    onStorm: (Storm) -> Unit,
) {
    TopPanelColumn(layer, fmt, radar, radarIndex, field, hour, storms, loading, error, onRetry, onStorm)
}

/** The top panel's column: layer card, error pill and storm banners. */
@Composable
private fun BoxScope.TopPanelColumn(
    layer: MapLayer, fmt: Fmt,
    radar: RadarData?, radarIndex: Int,
    field: FieldImage?, hour: Int,
    storms: List<Storm>?, loading: Boolean,
    error: String?, onRetry: () -> Unit,
    onStorm: (Storm) -> Unit,
): Unit =
    Column(
        Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val motion = MaterialTheme.motionScheme
        val panelEnter = fadeIn(motion.defaultEffectsSpec()) + expandVertically(motion.defaultSpatialSpec())
        val panelExit = fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.fastSpatialSpec())
        AnimatedVisibility(
            layer != MapLayer.NONE,
            enter = panelEnter,
            exit = panelExit,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 6.dp,
                color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)),
                border = glassBorderOr(null),
            ) {
                PanelContent(layer, fmt, radar, radarIndex, field, hour, storms, loading)
            }
        }
        ErrorBannerSlot(error, onRetry)
        StormBanners(layer, storms, fmt, onStorm)
    }

/** The error pill under the layer card, shown when a request failed. */
@Composable
private fun ErrorBannerSlot(error: String?, onRetry: () -> Unit): Unit =
    AnimatedVisibility(error != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        ErrorBanner(error.orEmpty(), onRetry)
    }

/** The layer card's content: title row and legend. */
@Composable
private fun PanelContent(
    layer: MapLayer, fmt: Fmt,
    radar: RadarData?, radarIndex: Int,
    field: FieldImage?, hour: Int,
    storms: List<Storm>?, loading: Boolean,
): Unit =
    Column(
        Modifier
            .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        PanelHeader(layer, fmt, radar, radarIndex, field, hour, storms, loading)
        Legend(layer, fmt)
    }

/** The layer card's title row: badge, title, subtitle and the loading spinner. */
@Composable
private fun PanelHeader(
    layer: MapLayer, fmt: Fmt,
    radar: RadarData?, radarIndex: Int,
    field: FieldImage?, hour: Int,
    storms: List<Storm>?, loading: Boolean,
): Unit =
    Row(verticalAlignment = Alignment.CenterVertically) {
        ShapeBadge(
            layer.icon(), layer.shape(), size = 40.dp,
            container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(layer.title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1)
            Text(
                layerSubtitle(layer, fmt, radar, radarIndex, field, hour, storms),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        PanelLoadingSpinner(loading)
    }

/** The loading spinner at the end of the title row, shown while data loads. */
@Composable
private fun PanelLoadingSpinner(loading: Boolean): Unit =
    AnimatedVisibility(loading, enter = fadeIn(), exit = fadeOut()) {
        LoadingIndicator(Modifier.size(36.dp))
    }

/** Storm banners under the layer card: the empty-state pill or the storm chips. */
@Composable
private fun StormBanners(layer: MapLayer, storms: List<Storm>?, fmt: Fmt, onStorm: (Storm) -> Unit) {
    AnimatedVisibility(layer == MapLayer.STORMS && storms != null && storms.isEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        NoStormsBanner()
    }
    StormChipsBanner(layer, storms, fmt, onStorm)
}

/** The storm chips banner, shown when there is at least one active storm. */
@Composable
private fun StormChipsBanner(layer: MapLayer, storms: List<Storm>?, fmt: Fmt, onStorm: (Storm) -> Unit): Unit =
    AnimatedVisibility(layer == MapLayer.STORMS && !storms.isNullOrEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        StormChips(storms.orEmpty(), fmt, onStorm)
    }

/** Gradient colours + end labels for the layer legend (null for NONE). */
@Composable
private fun legendStops(layer: MapLayer, fmt: Fmt, dark: Boolean): Pair<List<Color>, List<String>>? = when (layer) {
    MapLayer.RADAR -> Ramp.RadarLegend to listOf(
        stringResource(R.string.map_legend_radar_light),
        stringResource(R.string.map_legend_radar_moderate),
        stringResource(R.string.map_legend_radar_heavy),
    )
    MapLayer.TEMPERATURE -> Ramp.Temperature.legend() to listOf(fmt.temp(-40.0), fmt.temp(-10.0), fmt.temp(20.0), fmt.temp(50.0))
    MapLayer.WIND -> Ramp.Wind.legend() to listOf(fmt.windNum(0.0), fmt.windNum(60.0), "${fmt.windNum(120.0)} ${fmt.windUnit}")
    MapLayer.CLOUDS -> Ramp.forLayer(layer, dark)!!.legend() to listOf(
        stringResource(R.string.map_legend_cloud_clear),
        stringResource(R.string.map_legend_cloud_partly),
        stringResource(R.string.map_legend_cloud_overcast),
    )
    // Non-linear scale: show the stops evenly (0.1 · 0.5 · 1.5 · 3 · 6 · 12 · 25 mm).
    MapLayer.PRECIPITATION -> Ramp.Precipitation.stopColors() to listOf(fmt.precip(0.1), fmt.precip(3.0), stringResource(R.string.map_legend_per_hour, fmt.precip(25.0)))
    MapLayer.STORMS -> listOf(Color(0xFF4A9EFF), Color(0xFF35C7B0), Color(0xFFFFD84D), Color(0xFFFFA63D), Color(0xFFFF6B3D), Color(0xFFE5304D), Color(0xFFC2185B)) to
        listOf("TD", "TS", "1", "2", "3", "4", "5")
    MapLayer.NONE -> null
}

/** Storm legend: one labelled segment per category (TD, TS, 1–5). */
@Composable
private fun StormLegendBar(colors: List<Color>, labels: List<String>): Unit =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        StormLegendSegments(colors, labels)
    }

/** The segments, one per category. */
@Composable
private fun RowScope.StormLegendSegments(colors: List<Color>, labels: List<String>): Unit =
    colors.forEachIndexed { i, c ->
        StormLegendSegment(c, labels[i], i == 0, i == colors.lastIndex, Modifier.weight(1f))
    }

/** One storm-legend segment: a rounded bar with its category label. */
@Composable
private fun StormLegendSegment(c: Color, label: String, first: Boolean, last: Boolean, modifier: Modifier = Modifier): Unit =
    Box(
        modifier
            .height(22.dp)
            .clip(RoundedCornerShape(if (first) 11.dp else 4.dp, if (last) 11.dp else 4.dp, if (last) 11.dp else 4.dp, if (first) 11.dp else 4.dp))
            .background(c),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1B1B1F))
    }

/** Gradient bar with a label under each end. */
@Composable
private fun GradientLegendBar(colors: List<Color>, labels: List<String>) {
    val cs = MaterialTheme.colorScheme
    LegendBar(colors, cs.surfaceContainerLowest)
    Spacer(Modifier.height(4.dp))
    LegendLabels(labels, cs.onSurfaceVariant)
}

/** The gradient bar itself, over a solid underlay so dark ends stay visible. */
@Composable
private fun LegendBar(colors: List<Color>, under: Color) {
    val barModifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(CircleShape)
        .background(under)
        .background(Brush.horizontalGradient(colors))
    Box(barModifier)
}

/** The labels under the gradient bar, spread across its width. */
@Composable
private fun LegendLabels(labels: List<String>, color: Color): Unit =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = color) }
    }

/** The legend under the layer title: gradient bar or storm segments. */
@Composable
private fun Legend(
    layer: MapLayer, fmt: Fmt,
) {
    val dark = LocalAppColors.current.isDark
    val stops = legendStops(layer, fmt, dark) ?: return
    val (colors, labels) = stops
    Spacer(Modifier.height(10.dp))
    LegendBarFor(layer, colors, labels)
}

/** Picks the legend bar for the layer: storm segments or the gradient bar. */
@Composable
private fun LegendBarFor(layer: MapLayer, colors: List<Color>, labels: List<String>): Unit =
    if (layer == MapLayer.STORMS) {
        StormLegendBar(colors, labels)
    } else {
        GradientLegendBar(colors, labels)
    }

/** Attribution pill + recenter button, pinned above the bottom controls. */
@Composable
private fun AttributionRow(onSources: () -> Unit, onRecenter: () -> Unit): Unit =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        val cs = MaterialTheme.colorScheme
        Surface(
            onClick = onSources,
            shape = CircleShape,
            color = glassOr(cs.surfaceContainerHigh.copy(alpha = 0.9f)),
            border = glassBorderOr(null),
            contentColor = cs.onSurfaceVariant, modifier = Modifier.touchPhysics(),
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (TileLoader.cartoBlocked.value) "© OpenStreetMap contributors" else "© OpenStreetMap © CARTO", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Info, stringResource(R.string.map_cd_sources), Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        FloatingActionButton(
            onClick = onRecenter,
            shape = CircleShape,
            containerColor = glassOr(cs.surfaceContainerHigh),
            contentColor = cs.onSurface, modifier = Modifier.touchPhysics(),
        ) { Icon(Icons.Rounded.MyLocation, stringResource(R.string.map_cd_recenter)) }
    }

/** Radar playback card: play/pause, frame label and the frame slider. */
@Composable
private fun RadarTimelineCard(
    radar: RadarData?, frames: List<RadarFrame>,
    radarIndex: Int, playing: Boolean,
    onPlayToggle: () -> Unit, onRadarIndex: (Int) -> Unit,
    fmt: Fmt,
): Unit =
    TimelineCard {
        FilledIconButton(
            onClick = onPlayToggle,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp).touchPhysics(),
        ) {
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(if (playing) R.string.map_cd_pause else R.string.map_cd_play))
        }
        Spacer(Modifier.width(10.dp))
        RadarTimelineContent(radar, frames, radarIndex, fmt, onRadarIndex, Modifier.weight(1f))
    }

/** The frame label, slider and range labels inside the radar card. */
@Composable
private fun RadarTimelineContent(radar: RadarData?, frames: List<RadarFrame>, radarIndex: Int, fmt: Fmt, onRadarIndex: (Int) -> Unit, modifier: Modifier = Modifier): Unit =
    Column(modifier) {
        val r = radar
        val idx = radarIndex.coerceIn(0, (frames.size - 1).coerceAtLeast(0))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (r != null) radarLabel(r, idx) else "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            frames.getOrNull(idx)?.let {
                Text(
                    if (it.forecast) stringResource(R.string.map_radar_forecast_time, fmt.time(it.time)) else fmt.time(it.time),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        @Suppress("DEPRECATION")
        Slider(
            value = idx.toFloat(),
            onValueChange = { onRadarIndex(it.roundToInt()) },
            valueRange = 0f..(frames.size - 1).coerceAtLeast(1).toFloat(),
            steps = (frames.size - 2).coerceAtLeast(0), modifier = Modifier.touchPhysics(cancelOnMove = false, shrink = false),
        )
        RadarRangeSlot(r, frames)
    }

/** The first/last frame labels, shown when there is at least one frame. */
@Composable
private fun RadarRangeSlot(r: RadarData?, frames: List<RadarFrame>) {
    if (frames.isEmpty() || r == null) return
    RadarRangeRow(r, frames, MaterialTheme.colorScheme)
}

/** The first/last frame labels under the radar slider. */
@Composable
private fun RadarRangeRow(r: RadarData, frames: List<RadarFrame>, cs: ColorScheme): Unit =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(radarLabel(r, 0), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        Text(radarLabel(r, frames.lastIndex), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }

/** Forecast-hour card: back-to-now, hour label and the hour slider. */
@Composable
private fun ModelTimelineCard(grid: FieldGrid, hour: Int, onHour: (Int) -> Unit, fmt: Fmt): Unit =
    TimelineCard {
        FilledTonalIconButton(
            onClick = { onHour(0) },
            enabled = hour != 0,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp).touchPhysics(),
        ) { Icon(Icons.Rounded.Restore, stringResource(R.string.map_cd_back_to_now)) }
        Spacer(Modifier.width(10.dp))
        ModelTimelineContent(grid, hour, onHour, fmt, Modifier.weight(1f))
    }

/** The hour label, slider and range labels inside the forecast-hour card. */
@Composable
private fun ModelTimelineContent(grid: FieldGrid, hour: Int, onHour: (Int) -> Unit, fmt: Fmt, modifier: Modifier = Modifier): Unit =
    Column(modifier) {
        val maxH = (grid.hours - 1).coerceAtLeast(1)
        val (relative, dayTime) = hourLabel(fmt, grid, hour)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(relative, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(dayTime, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        @Suppress("DEPRECATION")
        Slider(
            value = hour.coerceIn(0, maxH).toFloat(),
            onValueChange = { onHour(it.roundToInt()) },
            valueRange = 0f..maxH.toFloat(), modifier = Modifier.touchPhysics(cancelOnMove = false, shrink = false),
        )
        ModelRangeRow(maxH)
    }

/** The now / half / max hour labels under the forecast slider. */
@Composable
private fun ModelRangeRow(maxH: Int): Unit =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val cs = MaterialTheme.colorScheme
        Text(stringResource(R.string.map_now), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        Text(stringResource(R.string.map_rel_hours, "+", maxH / 2), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        Text(stringResource(R.string.map_rel_hours, "+", maxH), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }

/** The layer picker: one toggle per layer, the active one expanded with its name. */
@Composable
private fun ColumnScope.LayerToolbar(layer: MapLayer, onLayer: (MapLayer) -> Unit): Unit =
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = Modifier.align(Alignment.CenterHorizontally),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
    ) {
        LayerToolbarRow(layer, onLayer)
    }

/** The scrolling row of layer toggles inside the picker. */
@Composable
private fun LayerToolbarRow(layer: MapLayer, onLayer: (MapLayer) -> Unit): Unit =
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LayerToggleList(layer, onLayer)
    }

/** The toggles, one per layer. */
@Composable
private fun LayerToggleList(layer: MapLayer, onLayer: (MapLayer) -> Unit): Unit =
    MapLayer.entries.forEach { l ->
        LayerToggleButton(l, l == layer, onLayer)
    }

/** One layer toggle: icon, expanding to show the name when active. */
@Composable
private fun LayerToggleButton(l: MapLayer, checked: Boolean, onLayer: (MapLayer) -> Unit): Unit =
    ToggleButton(
        checked = checked,
        onCheckedChange = { onLayer(l) },
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = Modifier
            .height(48.dp)
            .semantics { contentDescription = l.title }.touchPhysics(),
    ) {
        Icon(l.icon(), null, Modifier.size(22.dp))
        LayerToggleLabel(checked, l)
    }

/** The layer name, expanding in when the toggle is active. */
@Composable
private fun LayerToggleLabel(checked: Boolean, l: MapLayer): Unit =
    AnimatedVisibility(
        checked,
        enter = expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        Text(l.short, Modifier.padding(start = 8.dp), maxLines = 1, style = MaterialTheme.typography.labelLarge)
    }

/** Bottom controls: attribution + recenter, radar/model timeline cards, layer picker. */
@Composable
private fun BoxScope.BottomPanel(
    layer: MapLayer, onLayer: (MapLayer) -> Unit,
    radar: RadarData?, radarIndex: Int,
    playing: Boolean, onPlayToggle: () -> Unit,
    onRadarIndex: (Int) -> Unit, grid: FieldGrid?,
    hour: Int, onHour: (Int) -> Unit,
    fmt: Fmt, onRecenter: () -> Unit,
    onSources: () -> Unit,
): Unit =
    Column(
        Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            // The map itself runs under the floating pill navigator; only the controls sit above it.
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp + LocalBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AttributionRow(onSources, onRecenter)
        RadarTimelineSection(layer, radar, radarIndex, playing, onPlayToggle, onRadarIndex, fmt)
        ModelTimelineSection(layer, grid, hour, onHour, fmt)
        LayerToolbar(layer, onLayer)
    }

/** Radar timeline card, shown only when the radar layer has more than one frame. */
@Composable
private fun RadarTimelineSection(
    layer: MapLayer, radar: RadarData?, radarIndex: Int,
    playing: Boolean, onPlayToggle: () -> Unit, onRadarIndex: (Int) -> Unit, fmt: Fmt,
): Unit =
    AnimatedVisibility(
        layer == MapLayer.RADAR && (radar?.frames?.size ?: 0) > 1,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
    ) {
        RadarTimelineCard(radar, radar?.frames.orEmpty(), radarIndex, playing, onPlayToggle, onRadarIndex, fmt)
    }

/** Forecast-hour card, shown only for a model layer with a grid. */
@Composable
private fun ModelTimelineSection(layer: MapLayer, grid: FieldGrid?, hour: Int, onHour: (Int) -> Unit, fmt: Fmt): Unit =
    AnimatedVisibility(
        layer.isModel && grid != null,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
    ) {
        val g = grid ?: return@AnimatedVisibility
        ModelTimelineCard(g, hour, onHour, fmt)
    }

/** Shared card shell for the radar and model timeline cards. */
@Composable
private fun TimelineCard(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit): Unit =
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 6.dp,
        color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)),
        border = glassBorderOr(null),
    ) {
        TimelineCardRow(content)
    }

/** The card's row: padded, vertically centred, filled by the caller's content. */
@Composable
private fun TimelineCardRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit): Unit =
    Row(
        Modifier.padding(start = 10.dp, end = 16.dp).padding(top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }

// Bottom sheets
// ---------------------------------------------------------------------------------------------

private class Source(
    val name: String, val what: String, val license: String,
    val url: String, val icon: ImageVector, val shape: RoundedPolygon,
)

// Names and licences stay untranslated; descriptions resolve per call so they follow the locale.
private fun sources() = listOf(
    Source(
        "OpenStreetMap contributors", L.s(R.string.map_source_osm_what), "Open Database License (ODbL)",
        "https://www.openstreetmap.org/copyright", Icons.Rounded.Map, MaterialShapes.Cookie4Sided,
    ),
    Source(
        "CARTO", L.s(R.string.map_source_carto_what), "© CARTO",
        "https://carto.com/attributions", Icons.Rounded.Map, MaterialShapes.Cookie6Sided,
    ),
    Source(
        "RainViewer", L.s(R.string.map_source_rainviewer_what), L.s(R.string.map_source_rainviewer_license),
        "https://www.rainviewer.com/api.html", Icons.Rounded.Radar, MaterialShapes.Cookie9Sided,
    ),
    Source(
        "Open-Meteo", L.s(R.string.map_source_openmeteo_what), "CC BY 4.0",
        "https://open-meteo.com/", Icons.Rounded.Thermostat, MaterialShapes.Sunny,
    ),
    Source(
        "NOAA National Hurricane Center", L.s(R.string.map_source_nhc_what), L.s(R.string.map_source_nhc_license),
        "https://www.nhc.noaa.gov/", Icons.Rounded.Cyclone, MaterialShapes.SoftBurst,
    ),
)

/** One source row: badge, name, what it provides + licence, and an external-link icon. */
@Composable
private fun SourceRow(src: Source, onOpen: (String) -> Unit): Unit =
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { runCatching { onOpen(src.url) } }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cs = MaterialTheme.colorScheme
        ShapeBadge(src.icon, src.shape, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(src.name, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.map_source_line, src.what, src.license), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp), tint = cs.onSurfaceVariant)
    }

/** The data-sources sheet, opened from the attribution row. */
@Composable
private fun SourcesSheet(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    SourcesSheetContent(onDismiss) { url -> uriHandler.openUri(url) }
}

/** The sources sheet's content: title, body and one row per source. */
@Composable
private fun SourcesSheetContent(onDismiss: () -> Unit, onOpen: (String) -> Unit): Unit =
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        SourcesSheetColumn(onOpen)
    }

/** The sources sheet's column: title, body and one row per source. */
@Composable
private fun SourcesSheetColumn(onOpen: (String) -> Unit): Unit =
    Column(sheetColumnModifier()) {
        Text(
            text = stringResource(R.string.map_sources_title),
            style = MaterialTheme.typography.headlineSmallEmphasized,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.map_sources_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        sources().forEach { src -> SourceRow(src, onOpen) }
    }

/** The bottom-sheet column: full width, clear of the navigation bar, padded. */
private fun sheetColumnModifier(): Modifier =
    Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 16.dp)

/** Storm header: cyclone badge, name and classification. */
@Composable
private fun StormHeader(storm: Storm): Unit =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(56.dp)
                .clip(MaterialShapes.SoftBurst.toShape())
                .background(stormColor(storm)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Cyclone, null, Modifier.size(28.dp), tint = Color(0xFF1B1B1F)) }
        Spacer(Modifier.width(16.dp))
        StormHeaderText(storm, MaterialTheme.colorScheme)
    }

/** The storm's name and classification, next to the badge. */
@Composable
private fun StormHeaderText(storm: Storm, cs: ColorScheme): Unit =
    Column {
        Text(storm.name, style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(storm.classLabel, style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
    }

/** Wind / pressure / movement / position / updated rows for a storm. */
private fun stormDetailRows(storm: Storm, fmt: Fmt): List<Pair<String, String>> = buildList {
    add(L.s(R.string.map_storm_wind) to if (storm.intensityKt.isNaN()) "–" else "${fmt.wind(storm.windKmh)} · ${storm.intensityKt.roundToInt()} kt")
    add(L.s(R.string.map_storm_pressure) to if (storm.pressureMb.isNaN()) "–" else "${fmt.pressureNum(storm.pressureMb)} ${fmt.pressureUnit}")
    add(
        L.s(R.string.map_storm_moving) to if (storm.movementDir.isNaN() || storm.movementMph.isNaN()) L.s(R.string.map_storm_stationary)
        else L.s(R.string.map_storm_moving_value, WeatherInfo.compass(storm.movementDir), fmt.wind(storm.movementKmh)),
    )
    add(
        L.s(R.string.map_storm_position) to String.format(
            java.util.Locale.US, "%.1f°%s, %.1f°%s",
            abs(storm.lat), L.s(if (storm.lat >= 0) R.string.map_hemi_north else R.string.map_hemi_south),
            abs(storm.lon), L.s(if (storm.lon >= 0) R.string.map_hemi_east else R.string.map_hemi_west),
        ),
    )
    updatedRow(storm, fmt)?.let { add(it) }
}

/** The "updated" row, only when the storm carries a parseable update time. */
private fun updatedRow(storm: Storm, fmt: Fmt): Pair<String, String>? {
    val iso = storm.lastUpdate ?: return null
    val t = runCatching { java.time.Instant.parse(iso).epochSecond }.getOrNull() ?: return null
    return L.s(R.string.map_storm_updated) to fmt.time(t)
}

/** Storm detail sheet: header, detail rows and the advisory link. */
@Composable
private fun StormSheet(storm: Storm, fmt: Fmt, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    StormSheetContent(storm, fmt, onDismiss) { url -> uriHandler.openUri(url) }
}

/** The storm sheet's content. */
@Composable
private fun StormSheetContent(storm: Storm, fmt: Fmt, onDismiss: () -> Unit, onOpen: (String) -> Unit): Unit =
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        StormSheetColumn(storm, fmt, onOpen)
    }

/** The storm sheet's column: header, detail card and advisory button. */
@Composable
private fun StormSheetColumn(storm: Storm, fmt: Fmt, onOpen: (String) -> Unit): Unit =
    Column(sheetColumnModifier()) {
        StormHeader(storm)
        Spacer(Modifier.height(16.dp))
        StormDetailCard(storm, fmt)
        StormAdvisoryButton(storm.advisoryUrl, onOpen)
    }

/** The detail rows in a rounded card. */
@Composable
private fun StormDetailCard(storm: Storm, fmt: Fmt): Unit =
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        StormDetailCardColumn(storm, fmt)
    }

/** The card's column, padded vertically. */
@Composable
private fun StormDetailCardColumn(storm: Storm, fmt: Fmt): Unit =
    Column(Modifier.padding(vertical = 6.dp)) {
        StormDetailRows(storm, fmt)
    }

/** All detail rows for a storm. */
@Composable
private fun StormDetailRows(storm: Storm, fmt: Fmt): Unit =
    stormDetailRows(storm, fmt).forEach { (k, v) ->
        StormDetailRow(k, v)
    }

/** One detail row: label on the left, value on the right. */
@Composable
private fun StormDetailRow(k: String, v: String): Unit =
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }

/** The advisory button, shown only when the storm carries an advisory URL. */
@Composable
private fun StormAdvisoryButton(url: String?, onOpen: (String) -> Unit) {
    if (url == null) return
    Spacer(Modifier.height(12.dp))
    FilledTonalButton(onClick = { runCatching { onOpen(url) } }, modifier = Modifier.fillMaxWidth().touchPhysics()) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.map_storm_advisory))
    }
}
