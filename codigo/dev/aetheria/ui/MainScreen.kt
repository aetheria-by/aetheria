@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.animation.core.LinearEasing
import androidx.compose.material3.Button
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.animation.core.tween
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.animation.fadeIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.fadeOut
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.produceState
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.clickable
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Surface
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Text
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import dev.aetheria.L
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import dev.aetheria.R
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.toShape
import dev.aetheria.data.Astro
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import dev.aetheria.data.Events
import dev.aetheria.data.Forecast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.LaunchedEffect
import dev.aetheria.data.Insights
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import dev.aetheria.data.PlanetState
import dev.aetheria.data.Planets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.remember
import dev.aetheria.data.Settings
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.setValue
import dev.aetheria.data.Sky
import dev.aetheria.data.SkyEvent
import dev.aetheria.data.Stats
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import dev.aetheria.ui.components.LocalOpenMetric
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import dev.aetheria.ui.components.Metric
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import dev.aetheria.ui.components.MoonPhase
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import dev.aetheria.ui.components.MorphingBlob
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.font.FontWeight
import dev.aetheria.ui.components.WeatherIcon
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.collectAsState
import dev.aetheria.data.Blackout
import dev.aetheria.ui.components.LocalCardRounding
import dev.aetheria.ui.components.continuousCardShape
import dev.aetheria.ui.components.RedNightState
import dev.aetheria.ui.components.pillBorder
import dev.aetheria.ui.components.glassBorderOr
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.ui.text.style.TextOverflow
import dev.aetheria.ui.components.glassBorderStroke
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.ui.unit.dp
import dev.aetheria.ui.components.glassContentColor
import androidx.compose.material.icons.rounded.MyLocation
import dev.aetheria.ui.components.glassOnLightContentColor
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.heroColors
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.effects.WeatherSky
import dev.aetheria.ui.effects.StarfieldSky
import dev.aetheria.ui.effects.rememberWeatherHaptics
import dev.aetheria.ui.theme.WeatherMood
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The home tab: place bar, then the reorderable astronomy cards (or welcome / loading / error states). */
@Composable
fun MainScreen(
    listState: LazyListState,
    state: UiState,
    settings: Settings,
    onRequestLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocations: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    // Kept for the caller's signature: the footer "Personalizar início"
    // button that used it was removed (the "Organizar" button at the top
    // of the screen already reorders the cards); the layout screen is
    // still reachable from Ajustes.
    onCustomize: () -> Unit = {},
    // Saves the home-card order when it is reordered (see Content).
    onSaveHomeCardOrder: ((List<String>) -> Unit)? = null,
    // Whether this tab is the visible one: a hidden tab keeps its sky
    // composed but the frame loop pauses (see WeatherSky).
    active: Boolean = true,
    // Whether WeatherApp is already drawing the full-screen animated
    // sky behind the tabs (background on, on a tab). Then the hero's
    // own 620 dp sky layer stays off: both drew the same sky — double
    // rain/stars over the hero, and a visible seam where the 620 dp
    // layer faded out over the full-screen one while scrolling.
    fullScreenSkyDrawn: Boolean = false,
    // The shared one-frame sky wait, hoisted saveable in WeatherApp
    // (the background, this hero, the Settings slot and the pill all
    // read the same state — this screen used to keep its own copy).
    skyReady: Boolean = false,
) {
    val forecast = state.forecast
    val context = LocalContext.current
    val redNight by RedNightState.enabled.collectAsState()
    val blackout by Blackout.active.collectAsState()
    LaunchedEffect(Unit) {
        RedNightState.refresh(context)
        Blackout.refresh(context)
    }
    // skyReady (the one-frame wait so the sky never shows alone on
    // launch) is shared from WeatherApp — see the parameter.
    // With liquid glass on, the full-screen animated sky behind the glass
    // (see WeatherApp) already IS this sky, with the same inputs — so the
    // "Fundo do destaque" removido (2026-12-10): o céu animado do herói
    // nunca mais aparece — o céu de estrelas é o fundo permanente.
    // 620 dp hero layer stays off to avoid drawing the same sky twice
    // (double rain/stars at the top, double frame loops).
    val backgroundSky = settings.backgroundImages && forecast != null && skyReady && !redNight && !blackout
    // One sky instance: with the full-screen background drawn behind
    // the tabs, the hero layer would only duplicate it (see
    // fullScreenSkyDrawn). It still draws when a pushed screen covers
    // the tabs — the full-screen sky is off then, and the hero sky is
    // what shows behind the transition, as before. The starfield
    // follows the background, not the hero layer, so it does not pop
    // in over the full-screen sky.
    val showSky = backgroundSky && !fullScreenSkyDrawn
    val showStarfield = !backgroundSky && (forecast == null || skyReady)
    MainScreenBox(forecast, showSky, showStarfield, state, settings, listState, onRequestLocation, onOpenAppSettings, onOpenLocations, onRefresh, onOpenSettings, onSaveHomeCardOrder, active, onCustomize)
}

/** The screen box: the hero sky behind the place bar and the content. */
@Composable
private fun MainScreenBox(
    forecast: Forecast?,
    showSky: Boolean,
    showStarfield: Boolean,
    state: UiState,
    settings: Settings,
    listState: LazyListState,
    onRequestLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocations: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveHomeCardOrder: ((List<String>) -> Unit)?,
    active: Boolean = true,
    onCustomize: () -> Unit = {},
) =
    Box(Modifier.fillMaxSize()) {
        val fade = rememberSkyFade(listState)
        // Once scrolled past the hero the sky is alpha 0; stop its frame
        // loop (and the backdrop recordings it invalidates) until the
        // list comes back up. Boolean derived state: this box recomposes
        // only when visibility flips, not per scroll pixel.
        val skyVisible by remember { derivedStateOf { fade.value > 0f } }
        // No backdrop recording here: WeatherApp records the coherent
        // full-screen source (sky with fundo ligado, starfield with
        // it off). Recording only this fading 620 dp hero made cards
        // below it blur transparency, and Umbral/Lume — which never
        // re-recorded — blur a stale Início frame.
        if (showSky && forecast != null) {
            HeroSky(forecast, settings, listState, active && skyVisible)
        }
        if (showStarfield) {
            StarfieldSky(
                settings,
                Modifier.fillMaxWidth().height(620.dp).graphicsLayer { alpha = fade.value },
                active = active && skyVisible,
            )
        }
        MainScreenBody(state, settings, forecast, listState, onRequestLocation, onOpenAppSettings, onOpenLocations, onRefresh, onOpenSettings, onSaveHomeCardOrder, active, onCustomize)
    }

/** The live sky behind the top of the screen, fading as the forecast scrolls over it. */
@Composable
private fun HeroSky(forecast: Forecast, settings: Settings, listState: LazyListState, active: Boolean = true) {
    val fade by rememberSkyFade(listState)
    val nowSec = System.currentTimeMillis() / 1000
    val precipRate = forecast.minutely.firstOrNull { it.time >= nowSec }?.precip?.times(4)
        ?: forecast.current.precipitation
    WeatherSky(
        WeatherMood(forecast.current.code, forecast.current.isDay),
        forecast.current.windSpeed, precipRate, settings,
        Modifier.fillMaxWidth().height(620.dp).graphicsLayer { alpha = fade },
        active = active,
    )
}

/** The sky fade: 1 at the top, 0 once the list has scrolled past the hero. */
@Composable
private fun rememberSkyFade(listState: LazyListState): androidx.compose.runtime.State<Float> =
    remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 0f
            else (1f - listState.firstVisibleItemScrollOffset / 900f).coerceIn(0f, 1f)
        }
    }

/** The screen body: the place bar and the state-dependent content. */
@Composable
private fun MainScreenBody(
    state: UiState,
    settings: Settings,
    forecast: Forecast?,
    listState: LazyListState,
    onRequestLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocations: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveHomeCardOrder: ((List<String>) -> Unit)?,
    active: Boolean = true,
    onCustomize: () -> Unit = {},
) =
    Box(Modifier.fillMaxSize()) {
        // The place pill + gear hide while scrolling down and come
        // back scrolling up (the user, 2026-12-13). The bar overlays
        // the list and the list reserves its height as top content
        // padding, so hiding it never shifts the layout: the cards
        // simply scroll under where it was. Direction is accumulated
        // from the list position, with a small threshold so jitter
        // does not flicker it; at the very top it always shows.
        var topBarVisible by remember { mutableStateOf(true) }
        val density = LocalDensity.current
        var topBarHeight by remember {
            mutableStateOf(72.dp)
        }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        LaunchedEffect(listState) {
            var lastIndex = listState.firstVisibleItemIndex
            var lastOffset = listState.firstVisibleItemScrollOffset
            var accumulated = 0f
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                .collect { (index, offset) ->
                    val delta = when {
                        index > lastIndex -> 100f
                        index < lastIndex -> -100f
                        else -> (offset - lastOffset).toFloat()
                    }
                    lastIndex = index
                    lastOffset = offset
                    if (index == 0 && offset == 0) {
                        accumulated = 0f
                        topBarVisible = true
                    } else if (delta != 0f) {
                        // Reset on direction change so a long scroll
                        // down does not need an equally long scroll
                        // up before the bar returns.
                        if ((delta > 0f) != (accumulated > 0f)) accumulated = 0f
                        accumulated += delta
                        if (accumulated > 24f) topBarVisible = false
                        else if (accumulated < -24f) topBarVisible = true
                    }
                }
        }
        MainScreenStateContent(state, settings, forecast, listState, onRequestLocation, onOpenAppSettings, onOpenLocations, onRefresh, onOpenSettings, onSaveHomeCardOrder, active, onCustomize, topBarHeight + statusTop)
        AnimatedVisibility(
            visible = topBarVisible,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .onSizeChanged { topBarHeight = with(density) { it.height.toDp() } - statusTop },
            enter = slideInVertically(tween(220)) { -it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(220)),
        ) {
            TopBar(onOpenSettings)
        }
    }

/** The state-dependent content under the place bar. */
@Composable
private fun MainScreenStateContent(
    state: UiState,
    settings: Settings,
    forecast: Forecast?,
    listState: LazyListState,
    onRequestLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocations: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveHomeCardOrder: ((List<String>) -> Unit)?,
    active: Boolean = true,
    onCustomize: () -> Unit = {},
    topInset: androidx.compose.ui.unit.Dp = 0.dp,
) =
    when {
        // Denied during the first launch, before any place was picked:
        // the welcome above would swallow the denial silently (no error
        // shown, no way to the app settings) — and a second tap may not
        // even show the system dialog again. Show the permission state
        // instead, with its retry, settings and search escape hatches.
        state.selection == null && state.needsPermission && forecast == null ->
            PermissionNeeded(onRequestLocation, onOpenAppSettings, onOpenLocations)
        state.selection == null -> Welcome(onRequestLocation, onOpenLocations)
        state.usingCurrent && state.needsPermission && forecast == null ->
            PermissionNeeded(onRequestLocation, onOpenAppSettings, onOpenLocations)
        forecast == null && state.loading -> Loading()
        forecast == null -> ErrorState(state.error ?: stringResource(R.string.m_no_data_yet), onRefresh, onOpenLocations)
        else -> Content(settings, forecast, state, listState, onRefresh, onSaveHomeCardOrder, active, onCustomize, topInset)
    }

/** The top bar: just the settings gear (the user, 2026-12-13 —
 *  choosing a location moved to Settings > Astronomy; the place
 *  pill that used to sit here is gone). */
@Composable
private fun TopBar(onOpenSettings: () -> Unit) =
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconButton(onOpenSettings)
    }

/** The settings button at the right of the place bar. */
@Composable
private fun SettingsIconButton(onOpenSettings: () -> Unit) =
    FilledTonalIconButton(
        onClick = onOpenSettings,
        modifier = Modifier.size(TopCircleButtonSize).touchPhysics().then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
        ),
    ) {
        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.m_settings), modifier = Modifier.size(TopCircleIconSize))
    }

// ---------------------------------------------------------------- content

/** The Início cards in their default order; keys match the LazyColumn item keys. "activity" (Sua atividade) goes last, at the end of the scroll. */
internal val DEFAULT_HOME_CARDS = listOf(
    "hero", "skychart", "milkyway", "stargazing", "nights", "sunarc", "suntoday", "daylight", "activity",
)

/** Orders [DEFAULT_HOME_CARDS] by the saved key list; unknown or missing keys fall back to the default position at the end. */
internal fun orderedHomeCards(saved: List<String>): List<String> {
    if (saved.isEmpty()) return DEFAULT_HOME_CARDS
    val ordered = saved.filter { it in DEFAULT_HOME_CARDS }
    val missing = DEFAULT_HOME_CARDS.filter { it !in saved }
    return ordered + missing
}

/** Scrolls the home list to the top when the forecast changes. */
@Composable
private fun ScrollToTopEffect(listState: LazyListState, state: UiState) {
    LaunchedEffect(state.forecastKey) { listState.scrollToItem(0) }
}

/** The refresh haptic: a tick when a pull-to-refresh finishes without an error. */
@Composable
private fun RefreshHapticsEffect(f: Forecast, state: UiState, haptics: dev.aetheria.ui.effects.WeatherHaptics) =
    run {
        var wasLoading by remember { mutableStateOf(false) }
        LaunchedEffect(state.loading) {
            if (wasLoading && !state.loading && state.error == null) {
                haptics.onRefresh(WeatherMood(f.current.code, f.current.isDay))
            }
            wasLoading = state.loading
        }
    }

/** The reorderable Início cards with pull-to-refresh. */
@Composable
private fun Content(
    settings: Settings,
    f: Forecast,
    state: UiState,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onSaveHomeCardOrder: ((List<String>) -> Unit)? = null,
    active: Boolean = true,
    onCustomize: () -> Unit = {},
    topInset: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val pullState = rememberPullToRefreshState()
    val fmt = remember(settings, f.zone) { Fmt(settings, f.zone) }
    val haptics = rememberWeatherHaptics(settings)
    RefreshHapticsEffect(f, state, haptics)

    ScrollToTopEffect(listState, state)

    // Home-card order: the saved order (homeCardOrder), default when empty.
    // Reordering reuses the Umbral/Lume "Organizar" pattern (long-press a
    // card and drag it; the order is saved as soon as a drag ends),
    // adapted for cards of different heights: a card swaps with its
    // neighbour once its centre passes the neighbour's centre.
    // During a drag the order lives locally: saving on every swap rewrote
    // ~40 preference keys and recomposed the whole app mid-gesture. The
    // saved order is written once, when the drag ends (or is cancelled —
    // swaps already made used to persist even then).
    var dragOrder by remember { mutableStateOf<List<String>?>(null) }
    val order = dragOrder ?: orderedHomeCards(settings.homeCardOrder)
    val currentOrder by rememberUpdatedState(order)
    var organizing by remember { mutableStateOf(false) }
    // Organize mode does not survive leaving the tab (switching tab or
    // pushing a screen makes this tab inactive): coming back to a
    // screen still swallowing taps was a trap.
    LaunchedEffect(active) { if (!active) organizing = false }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    val spacingPx = with(LocalDensity.current) { 14.dp.toPx() }

    fun swapIfCrossed(key: String, dy: Float): Float {
        // Swap with EVERY neighbour crossed in this one event: a fast
        // drag used to move one card per pointer event, so the card
        // lagged behind the finger and caught up over later events.
        var list = currentOrder
        var rest = dy
        val height = heights[key] ?: return dy
        while (true) {
            val from = list.indexOf(key)
            if (from < 0) break
            when {
                rest > 0 && from < list.lastIndex -> {
                    val nextHeight = heights[list[from + 1]] ?: break
                    if (rest <= height / 2f + spacingPx + nextHeight / 2f) break
                    val moved = list.toMutableList()
                    moved.add(from + 1, moved.removeAt(from))
                    list = moved
                    rest -= nextHeight + spacingPx
                }
                rest < 0 && from > 0 -> {
                    val prevHeight = heights[list[from - 1]] ?: break
                    if (rest >= -(prevHeight / 2f + spacingPx + height / 2f)) break
                    val moved = list.toMutableList()
                    moved.add(from - 1, moved.removeAt(from))
                    list = moved
                    rest += prevHeight + spacingPx
                }
                else -> break
            }
        }
        if (list !== currentOrder) dragOrder = list
        return rest
    }

    fun LazyListScope.homeDragItem(key: String, w: Modifier) =
        item(key = key) {
            val isDragging = dragKey == key
            Box(
                Modifier
                    .fillMaxWidth()
                    // The dragged card draws above its neighbours while
                    // it crosses them; without this the neighbour it
                    // overlaps (later in the list) painted over it.
                    .zIndex(if (isDragging) 1f else 0f)
                    .onGloballyPositioned { if (it.size.height > 0 && heights[key] != it.size.height) heights[key] = it.size.height }
                    .graphicsLayer { translationY = if (isDragging) dragDy else 0f }
                    // Spring swap: when the order changes, the other
                    // cards spring to their new place instead of
                    // jumping. Not on the dragged card — its
                    // position already follows the finger via
                    // dragDy, and a placement animation would fight
                    // it (see the dragDy adjustment on swap).
                    .then(if (isDragging) Modifier else Modifier.animateItem())
                    .then(
                        if (organizing) Modifier.pointerInput(key) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragKey = key; dragDy = 0f },
                                onDragEnd = {
                                    dragKey = null
                                    dragDy = 0f
                                    onSaveHomeCardOrder?.invoke(currentOrder)
                                    dragOrder = null
                                },
                                onDragCancel = {
                                    dragKey = null
                                    dragDy = 0f
                                    if (dragOrder != null) onSaveHomeCardOrder?.invoke(currentOrder)
                                    dragOrder = null
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                dragDy = swapIfCrossed(key, dragDy + dragAmount.y)
                            }
                        } else Modifier,
                    ),
            ) {
                HomeCardContent(key, f, fmt, settings, w, active)
                // In organize mode a tap must not open anything.
                if (organizing) OrganizeOverlay()
            }
        }

    @Composable
    fun homeList() =
        LazyColumn(
            state = listState,
            // No scrolling while a card is being dragged, so the drag
            // gesture is not stolen by the list; scrolling works again
            // as soon as the drag ends.
            userScrollEnabled = dragKey == null,
            modifier = Modifier.fillMaxSize(),
            // No horizontal padding here: it held the hero (and its
            // carousels) 16 dp off each edge, so the rows never ran
            // to the screen edge (2026-12-13). Normal cards
            // carry their own 16 dp in [w]; the hero is full-bleed.
            contentPadding = PaddingValues(
                // Reserves the overlay place bar's height: at rest the
                // hero sits below it as before, and scrolling down the
                // cards pass under where the (hidden) bar was.
                top = 4.dp + topInset,
                bottom = 24.dp + dev.aetheria.ui.components.LocalBottomInset.current,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val w = Modifier.fillMaxWidth().widthIn(max = 720.dp).padding(horizontal = 16.dp)
            if (state.error != null) {
                item(key = "err") {
                    CachedErrorItem(state, fmt, f, w)
                }
            }
            // Astronomy only; the TopBar stays fixed outside the reorderable area.
            order.forEach { key ->
                homeDragItem(key, w)
            }
            // Same pill button as "Organizar" in Umbral/Lume — at the END
            // of the list (last item), not at the top, centred below the
            // last card (the user, 2026-12-08). Outside organize mode the
            // cards behave exactly as before.
            item(key = "organize") {
                Row(w, horizontalArrangement = Arrangement.Center) {
                    OrganizeButton(false) { onCustomize() }
                }
            }
        }

    HomePullToRefresh(state, pullState, onRefresh, topInset) { homeList() }
}

/** The pull-to-refresh box around the home list. */
@Composable
private fun HomePullToRefresh(state: UiState, pullState: androidx.compose.material3.pulltorefresh.PullToRefreshState, onRefresh: () -> Unit, topInset: androidx.compose.ui.unit.Dp = 0.dp, content: @Composable () -> Unit) =
    PullToRefreshBox(
        isRefreshing = state.loading,
        state = pullState,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        indicator = { PullRefreshIndicator(pullState, state.loading, topInset) },
    ) {
        content()
    }

/** The pull-to-refresh loading indicator, centred at the top. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.PullRefreshIndicator(pullState: androidx.compose.material3.pulltorefresh.PullToRefreshState, loading: Boolean, topInset: androidx.compose.ui.unit.Dp = 0.dp) =
    PullToRefreshDefaults.LoadingIndicator(
        state = pullState,
        isRefreshing = loading,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = topInset),
    )

/** The "Organizar" pill at the end of the home list. */
@Composable
private fun OrganizeButton(organizing: Boolean, onToggle: () -> Unit) =
    Button(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        border = glassBorderOr(null),
        colors = ButtonDefaults.buttonColors(
            containerColor = glassOr(Color(0xFF1B1B1B)),
            // With glass on in the light theme the pill
            // turns light — the white text would vanish on
            // it, so the content goes black there.
            contentColor = glassOnLightContentColor(Color.White),
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp), modifier = Modifier.touchPhysics(),
    ) {
        Text(
            stringResource(if (organizing) R.string.a5organize_done else R.string.a5organize_title),
            maxLines = 1,
        )
    }

/** The tap-blocking overlay over a card in organize mode. */
@Composable
private fun BoxScope.OrganizeOverlay() =
    Box(
        Modifier.matchParentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    )

/** The cached-data error banner at the top of the home list. */
@Composable
private fun CachedErrorItem(state: UiState, fmt: Fmt, f: Forecast, w: Modifier) =
    Surface(w, shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp), color = MaterialTheme.colorScheme.errorContainer) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(10.dp))
            CachedErrorText(state, fmt, f)
        }
    }

/** The cached-data error message inside the banner. */
@Composable
private fun CachedErrorText(state: UiState, fmt: Fmt, f: Forecast) =
    Text(
        stringResource(R.string.m_error_showing_cached, state.error.orEmpty(), fmt.time(f.fetchedAt / 1000)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
    )

/** One Início card, by its order key. */
@Composable
private fun HomeCardContent(key: String, f: Forecast, fmt: Fmt, settings: Settings, w: Modifier, active: Boolean = true) {
    when (key) {
        "hero" -> SkyHero(f, fmt, settings, Modifier.fillMaxWidth())
        "skychart" -> {
            val open = LocalOpenScreen.current
            dev.aetheria.ui.components.AppCard(modifier = w, onClick = { open(Screen.SKYCHART) }) {
                SkyChartMini(forecast = f, modifier = Modifier.fillMaxWidth().height(220.dp), active = active)
            }
        }
        "milkyway" -> Box(w) { dev.aetheria.ui.detail.MilkyWayCard(f, fmt) }
        "stargazing" -> Box(w) { dev.aetheria.ui.detail.StargazingCard(f, fmt) }
        "nights" -> Box(w) { dev.aetheria.ui.detail.MoonCalendar(f, fmt) }
        "sunarc" -> Box(w) { dev.aetheria.ui.detail.SunArcSection(f, fmt) }
        "suntoday" -> Box(w) { dev.aetheria.ui.detail.SunTodayCard(f, fmt) }
        "daylight" -> Box(w) { dev.aetheria.ui.detail.DaylightCard(f, fmt) }
        "activity" -> ActivityHomeCard(w)
    }
}

/** "Sua atividade" at the end of Início: a compact summary (current and best streak) that opens the full activity screen. It only reads the stats StatsScreen shows — it never records anything. The streaks are not in any pill or expressive card, so nothing repeats. */
@Composable
private fun ActivityHomeCard(w: Modifier) {
    val context = LocalContext.current
    val stats = remember { Stats.read(context) }
    val open = LocalOpenScreen.current
    dev.aetheria.ui.components.AppCard(modifier = w, onClick = { open(Screen.STATS) }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.CalendarMonth, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.s_activity),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.ChevronRight, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActivityStreak(
                    value = "${stats.streak}",
                    label = stringResource(R.string.s_stats_streak),
                    sub = pluralStringResource(R.plurals.s_stats_days_unit, stats.streak),
                    modifier = Modifier.weight(1f),
                )
                ActivityStreak(
                    value = "${stats.bestStreak}",
                    label = stringResource(R.string.s_stats_best_streak),
                    sub = pluralStringResource(R.plurals.s_stats_days_unit, stats.bestStreak),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** One streak number in the activity card: big value, label and unit. */
@Composable
private fun ActivityStreak(value: String, label: String, sub: String, modifier: Modifier) =
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMediumEmphasized)
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

// ---------------------------------------------------------------- heroes

/**
 * The astronomy hero: same layout as the weather hero (verdict, big
 * number, icon in the morphing blob, chips, one-line summary) but about
 * tonight's sky — the stargazing score, the moon, the best hour and the
 * Milky Way window. The hero itself leads nowhere (the user's
 * decision): only the expressive cards inside it open their screens.
 * Without stargazing data it shows the loading hero.
 */
@Composable
private fun SkyHero(f: Forecast, fmt: Fmt, settings: Settings, modifier: Modifier) {
    // The night rating and the Milky Way (sweeps up to 90 days) run in
    // the background — done in remember on the main thread they delayed
    // opening Início. While calculating, the astronomy hero shows
    // loading (moon + "Buscando o céu…") — never the weather hero, so
    // Início opens as astronomy from the first frame. Cached across
    // tab switches (see TabComputeCache).
    val skyData by rememberSkyData(f)
    val star = skyData?.first
    // DT (2026-12-10, ronda 2): "agora" é o relógio do aparelho, não
    // f.current.time — a hora do modelo (até ~1 h velha; com cache
    // desatualizado, dias) fazia os planetas visíveis, a Lua e o próximo
    // evento saírem do céu passado. Mesma classe do GX-3 (MetricScreen)
    // e dos defeitos DT. A avaliação da noite (star) continua a ser do
    // modelo — é uma avaliação da previsão, não de "agora".
    val nowSec = System.currentTimeMillis() / 1000
    val today = fmt.localDate(nowSec)
    val moon = remember(f, today) {
        Astro.moonState(nowSec, f.latitude, if (f.longitude.isNaN()) 0.0 else f.longitude)
    }
    val cs = MaterialTheme.colorScheme
    val skyColors = dev.aetheria.ui.theme.LocalAppColors.current.sky
    val withBg = false // "Fundo do destaque" removido (2026-12-10): sem fundo, sempre o céu de estrelas.
    val fg = skyColors.onSky
    val content = if (withBg) fg else cs.onSurface
    if (star == null) {
        SkyHeroLoading(modifier, moon, f)
        return
    }
    val mw = skyData?.second
    val open = LocalOpenMetric.current
    // Visible planets, one hero chip: 1 planet → name + best time
    // (culmination tonight); 2 planets → both names, no time; 3+ →
    // count only; 0 → none above the horizon.
    val visiblePlanets = remember(f, today, TabComputeCache.hourBucket(nowSec)) {
        Planets.states(
            nowSec, today, f.latitude,
            if (f.longitude.isNaN()) 0.0 else f.longitude, f.zone,
        ).filter { it.altitude > 0 }
    }
    // Best time tonight for the single visible planet (its culmination).
    val singlePlanetBest = remember(f, today, visiblePlanets) {
        singlePlanetBestTime(f, visiblePlanets, today)
    }
    // The one-line summary also names the visible planet(s): 1 planet →
    // its name; 2 → both names; 3+ → all names.
    val sentence = remember(star.sentence, visiblePlanets) {
        skyHeroSentence(star, visiblePlanets, fmt)
    }
    // Next sky event (eclipse, shower, opposition, conjunction,
    // elongation) in the coming year, computed off the main thread:
    // Events.upcoming sweeps 365 days, which is too slow to run inline.
    val nextEvent by produceState<SkyEvent?>(initialValue = null, f, today) {
        value = withContext(Dispatchers.Default) {
            Events.upcoming(
                today, f.zone, f.latitude,
                if (f.longitude.isNaN()) 0.0 else f.longitude,
            ).firstOrNull()
        }
    }

    // The hero: centred moon, chips, expressive cards and the verdict below them.
    SkyHeroBox(modifier, open, star, mw, moon, f, fmt, withBg, fg, content, visiblePlanets, singlePlanetBest, sentence, cs, nextEvent)
}

/** The astronomy hero while the night rating / Milky Way calculate: the moon and a loading line. Never the weather hero. */
@Composable
private fun SkyHeroLoading(
    modifier: Modifier,
    moon: Astro.MoonState,
    f: Forecast,
) =
    Box(modifier) {
        Column(Modifier.padding(top = 20.dp, bottom = 4.dp)) {
            // The moon, centred — same as the loaded hero.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MoonPhase(moon.phase, f.latitude < 0, Modifier.size(92.dp))
            }
            Spacer(Modifier.height(32.dp))
            // Same 16 dp horizontal inset as the loaded hero's sentence
            // card: without it the loading card ran edge to edge and
            // jumped inward when the rating arrived.
            dev.aetheria.ui.components.AppCard(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    stringResource(R.string.m_loading),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            // Reserve the loaded hero's height (pills + expressive
            // cards + sentence below the moon): without it the whole
            // list jumped down when the rating arrived.
            Spacer(Modifier.height(264.dp))
        }
    }

/** The night rating and Milky Way data for the astronomy hero, computed in the background. */
@Composable
private fun rememberSkyData(f: Forecast): androidx.compose.runtime.State<Pair<Insights.Stargazing?, Insights.MilkyWayNight?>?> {
    // P4 (2026-12-10): the key carries the hour bucket too — stargazing
    // and milkyWay read the device clock inside (Insights, M11-A), so
    // with `f` alone a finished night kept its rating past dawn until
    // the next forecast refresh.
    val hour = TabComputeCache.hourBucket(System.currentTimeMillis() / 1000)
    return produceState<Pair<Insights.Stargazing?, Insights.MilkyWayNight?>?>(
        initialValue = TabComputeCache.peek("sky-hero", f to hour), f, hour,
    ) {
        value = computeSkyData(f, hour)
    }
}

/** Computes the stargazing rating and Milky Way window for a forecast, off the main thread. */
private suspend fun computeSkyData(f: Forecast, hour: Long): Pair<Insights.Stargazing?, Insights.MilkyWayNight?>? =
    TabComputeCache.getOrCompute("sky-hero", f to hour) {
        withContext(Dispatchers.Default) {
            Insights.stargazing(f) to Insights.milkyWay(f)
        }
    }

/** The best time tonight for the single visible planet: its culmination (0 when there is not exactly one). */
private fun singlePlanetBestTime(f: Forecast, visiblePlanets: List<PlanetState>, today: java.time.LocalDate): Long {
    if (visiblePlanets.size != 1) return 0L
    return Planets.culmination(
        visiblePlanets.first().planet, today, f.latitude,
        if (f.longitude.isNaN()) 0.0 else f.longitude, f.zone,
    )
}

/** The astronomy hero sentence: the stargazing verdict plus the visible planet(s). */
private fun skyHeroSentence(star: Insights.Stargazing, visiblePlanets: List<PlanetState>, fmt: Fmt): String {
    val planetClause = when {
        visiblePlanets.isEmpty() -> null
        visiblePlanets.size == 1 -> L.s(
            R.string.a4hero_sentence_planet_one,
            L.s(visiblePlanets.first().planet.nameRes),
        )
        visiblePlanets.size == 2 -> L.s(
            R.string.a4hero_sentence_planets_two,
            L.s(visiblePlanets[0].planet.nameRes),
            L.s(visiblePlanets[1].planet.nameRes),
        )
        else -> planetNamesSentence(visiblePlanets, fmt)
    }
    return if (planetClause != null) "${star.sentence} $planetClause" else star.sentence
}

/** The sentence naming three or more visible planets ("A, B and C"). */
private fun planetNamesSentence(visiblePlanets: List<PlanetState>, fmt: Fmt): String {
    val names = visiblePlanets.map { L.s(it.planet.nameRes) }
    return L.s(
        R.string.a4hero_sentence_planets_two,
        names.dropLast(1).joinToString(", "),
        names.last(),
    )
}

/** The astronomy hero box: centred moon, chips, expressive cards and the verdict below them. Not tappable — the hero leads nowhere. */
@Composable
private fun SkyHeroBox(
    modifier: Modifier,
    open: (dev.aetheria.ui.components.Metric) -> Unit,
    star: Insights.Stargazing,
    mw: Insights.MilkyWayNight?,
    moon: Astro.MoonState,
    f: Forecast,
    fmt: Fmt,
    withBg: Boolean,
    fg: Color,
    content: Color,
    visiblePlanets: List<PlanetState>,
    singlePlanetBest: Long,
    sentence: String,
    cs: androidx.compose.material3.ColorScheme,
    nextEvent: SkyEvent?,
) =
    // No clickable on the hero: it used to open Umbral, against the
    // decision that the hero leads nowhere (only its expressive cards
    // open screens; the pills open nothing).
    Box(modifier) {
        Column(Modifier.padding(top = 20.dp, bottom = 4.dp)) {
            // The moon, centred.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MoonPhase(moon.phase, f.latitude < 0, Modifier.size(92.dp))
            }
            Spacer(Modifier.height(32.dp))
            SkyHeroPills(star, mw, moon, fmt, withBg, fg, visiblePlanets, singlePlanetBest, f, nextEvent)
            Spacer(Modifier.height(16.dp))
            ExpressiveCardsRow(open, star, f, fmt, visiblePlanets)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.padding(horizontal = 16.dp)) { SkyHeroSentence(sentence) }
        }
    }

/** The one-line astronomy summary under the expressive cards, inside a card. */
@Composable
private fun SkyHeroSentence(sentence: String) =
    dev.aetheria.ui.components.AppCard {
        Text(
            sentence,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }

/** One expressive card: the blob's big value, and the label below it. */
private data class ExpressiveCardData(
    val icon: ImageVector,
    val value: String,
    val label: String,
    val onClick: () -> Unit,
)

/**
 * The expressive cards: organic M3 Expressive blobs — icon and big
 * value inside the blob, label below it, outside the blob — in a
 * single-line horizontal carousel. The shapes cycle through the
 * cookie/burst family, so the row doesn't read as identical coins.
 * They sit where the verdict text used to be, with the night's
 * essentials — diary, planets, Milky Way, score, moon, daylight,
 * sunrise — and the verdict text comes back below them.
 */
private val ExpressiveBlobShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.SoftBurst, MaterialShapes.Cookie7Sided,
    MaterialShapes.Sunny, MaterialShapes.Cookie6Sided, MaterialShapes.Clover8Leaf,
    MaterialShapes.Diamond, MaterialShapes.Flower,
)

/** Expressive blob size: the blob is a square; its label sits below it. */
private val ExpressiveBlobSize = 124.dp

/** One spacing for every home carousel: same gap between items and
 * same edge margin in the hero pills and the expressive cards, so
 * sliding either row reads at the same distance (2026-12-13). */
private val HomeCarouselGap = 12.dp
private val HomeCarouselEdge = 16.dp

@Composable
private fun ExpressiveCardsRow(
    open: (dev.aetheria.ui.components.Metric) -> Unit,
    star: Insights.Stargazing,
    f: Forecast,
    fmt: Fmt,
    visiblePlanets: List<PlanetState>,
) {
    val openScreen = LocalOpenScreen.current
    // "Hoje" é o relógio do aparelho, não a hora corrente do modelo
    // (até ~1 h velha e sem atualização à meia-noite): com a previsão
    // buscada às 23:55, estes cartões mostravam o nascer do sol e a
    // duração do dia de ontem depois da meia-noite. Mesmo conserto das
    // frentes FA-1/FB-1/GE-1. Os planetas acima continuam com a data da
    // hora do modelo — a culminação é a da noite em curso, que começa
    // na tarde dessa data; com a data de hoje depois da meia-noite ela
    // saltava para a noite seguinte.
    val today = fmt.today()
    val lat = f.latitude
    val lon = if (f.longitude.isNaN()) 0.0 else f.longitude
    val sun = remember(f, today) { Astro.sunDay(today, lat, lon, f.zone) }
    val sunYesterday = remember(f, today) { Astro.sunDay(today.minusDays(1), lat, lon, f.zone) }
    val deltaMin = (sun.daylight - sunYesterday.daylight) / 60.0
    val cards = listOf(
        ExpressiveCardData(Icons.Rounded.MenuBook, stringResource(R.string.a7blob_diary_value), stringResource(R.string.a7blob_diary_label)) { openScreen(Screen.DIARY) },
        ExpressiveCardData(Icons.Rounded.Circle, visiblePlanets.size.toString(), stringResource(R.string.a7blob_planets_label)) { open(Metric.SKY) },
        ExpressiveCardData(Icons.Rounded.AutoAwesome, "${star.score}%", stringResource(R.string.a7blob_score_label)) { open(Metric.MOON) },
        ExpressiveCardData(Icons.Rounded.LightMode, compactDuration(sun.daylight), stringResource(R.string.a7blob_daylight_label)) { open(Metric.SUN) },
        ExpressiveCardData(Icons.Rounded.WbSunny, fmt.time(sun.sunrise), stringResource(R.string.a7blob_sunrise_label)) { open(Metric.SUN) },
        ExpressiveCardData(Icons.Rounded.WbTwilight, daylightDeltaText(deltaMin), stringResource(R.string.a7blob_vs_yesterday_label)) { open(Metric.SUN) },
    )
    // Saveable: the hero item leaves the LazyColumn composition
    // when scrolled past, and a plain remember reset the carousel
    // to the start on the way back.
    val carouselState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    LazyRow(
        state = carouselState,
        horizontalArrangement = Arrangement.spacedBy(HomeCarouselGap),
        contentPadding = PaddingValues(horizontal = HomeCarouselEdge),
    ) {
        items(cards.size) { index ->
            val card = cards[index]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(ExpressiveBlobSize),
            ) {
                dev.aetheria.ui.components.AppCard(
                    modifier = Modifier.size(ExpressiveBlobSize),
                    shape = ExpressiveBlobShapes[index % ExpressiveBlobShapes.size].toShape(),
                    onClick = card.onClick,
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(card.icon, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            card.value,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    card.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** A compact duration for a card value ("12h58"): hours + two-digit minutes. */
private fun compactDuration(seconds: Double): String {
    if (seconds.isNaN()) return "–"
    val minutes = (seconds / 60.0).roundToInt()
    return "${minutes / 60}h${(minutes % 60).toString().padStart(2, '0')}"
}

/** The daylight change vs. yesterday for a card value ("+5 min"). */
private fun daylightDeltaText(deltaMin: Double): String = when {
    deltaMin.isNaN() -> "–"
    abs(deltaMin.roundToInt()) < 5 -> "0 min"
    deltaMin > 0 -> "+${deltaMin.roundToInt()} min"
    else -> "−${-deltaMin.roundToInt()} min"
}

/** One hero pill: the text it shows and the detail it opens when tapped. */
private data class HeroPillData(
    val text: String,
)

/** The astronomy hero chips: moon, planets, best hour, clouds, Milky Way, moon rise/set, next event and moon-up — a two-row scrollable carousel. The pills are display-only (decision 2026-12-10): they open nothing. */
@Composable
private fun SkyHeroPills(
    star: Insights.Stargazing,
    mw: Insights.MilkyWayNight?,
    moon: Astro.MoonState,
    fmt: Fmt,
    withBg: Boolean,
    fg: Color,
    visiblePlanets: List<PlanetState>,
    singlePlanetBest: Long,
    f: Forecast,
    nextEvent: SkyEvent?,
) {
    // Next moon rise/set after now: today and tomorrow, so the pill
    // always shows the next event even late at night. MoonDay returns
    // 0 for an event that does not happen that day, which the "after
    // now" check filters out.
    // DT (2026-12-10, ronda 2): "agora" é o relógio do aparelho, não
    // f.current.time — com cache desatualizado, um nascer/pôr da lua já
    // passado aparecia como "próximo". Keyed on today, so it rolls over
    // at midnight even when the forecast has not refreshed yet.
    val now = System.currentTimeMillis() / 1000
    val today = fmt.localDate(now)
    val lon = if (f.longitude.isNaN()) 0.0 else f.longitude
    val moonRiseSet = remember(f, today, TabComputeCache.hourBucket(now)) {
        val todayMoon = Astro.moonDay(today, f.zone, f.latitude, lon)
        val tomorrow = Astro.moonDay(today.plusDays(1), f.zone, f.latitude, lon)
        listOfNotNull(
            todayMoon.rise.takeIf { it > now }?.let { it to true },
            todayMoon.set.takeIf { it > now }?.let { it to false },
            tomorrow.rise.takeIf { it > now }?.let { it to true },
            tomorrow.set.takeIf { it > now }?.let { it to false },
        ).minByOrNull { it.first }
    }
    val pills = buildList {
        add(HeroPillData(stringResource(R.string.m_hero_moon, moon.name, fmt.pct(moon.illumination * 100))))
        add(
            HeroPillData(
                when {
                    visiblePlanets.isEmpty() -> stringResource(R.string.a4hero_planets_none)
                    visiblePlanets.size == 1 -> stringResource(
                        R.string.a4hero_planet_one,
                        L.s(visiblePlanets.first().planet.nameRes),
                        fmt.time(singlePlanetBest),
                    )
                    visiblePlanets.size == 2 -> stringResource(
                        R.string.a4hero_planets_two,
                        L.s(visiblePlanets[0].planet.nameRes),
                        L.s(visiblePlanets[1].planet.nameRes),
                    )
                    else -> stringResource(R.string.a4hero_planets_count, visiblePlanets.size)
                },
            ),
        )
        if (star.best != 0L) add(HeroPillData(stringResource(R.string.m_hero_best, fmt.time(star.best))))
        if (!star.cloud.isNaN()) add(HeroPillData(stringResource(R.string.m_hero_clouds, fmt.pct(star.cloud))))
        // Via Láctea: a janela de hoje, ou nada esta noite. É uma
        // pílula, não um card — como bolha não fazia sentido.
        add(
            HeroPillData(
                if (mw != null) stringResource(R.string.a7pill_mw, fmt.time(mw.window.start))
                else stringResource(R.string.a7pill_mw_none),
            ),
        )
        // Próximo nascer/pôr da lua: a hora do próximo evento. Dado
        // distinto da iluminação (pílula 1): é a hora, não o brilho.
        moonRiseSet?.let { (instant, isRise) ->
            add(
                HeroPillData(
                    stringResource(
                        if (isRise) R.string.a7pill_moonrise else R.string.a7pill_moonset,
                        fmt.time(instant),
                    ),
                ),
            )
        }
        // Próximo evento do céu (eclipse, chuva de meteoros, oposição,
        // conjunção, elongação) com a data curta. Não repete nada: os
        // eventos não estão em nenhuma pílula nem em card expressivo.
        nextEvent?.let { event ->
            add(
                HeroPillData(
                    "${eventTitle(event)} · ${fmt.shortDate(event.date)}",
                ),
            )
        }
        // Lua visível % da noite: a fração das horas escuras com a lua
        // acima do horizonte. Distinto da iluminação (brilho) e do
        // nascer/pôr (hora): é a duração.
        if (!star.moonUp.isNaN()) {
            add(
                HeroPillData(
                    stringResource(R.string.a7pill_moonup, (star.moonUp * 100).roundToInt()),
                ),
            )
        }
        // A Pontuação do céu NÃO vai para a pílula: ela já é um card
        // expressivo (a bolha com o 96% grande) — nas duas, duplicava.
    }
    // Carrossel de 2 linhas, rolável na horizontal — as pílulas são
    // de 2 linhas, como no desenho, e rolam para o lado se não couberem.
    // Cada pílula tem o tamanho do seu texto: o grid alargava a coluna
    // pela pílula mais larga e deixava um vão vazio entre as pílulas
    // (o amarelo) e no fim da linha (o verde). Aqui as duas linhas
    // rolam juntas, num só carrossel, e cada linha é uma fila compacta.
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    Row(
        modifier = Modifier.horizontalScroll(scrollState),
    ) {
        Spacer(Modifier.width(HomeCarouselEdge))
        // Hero pills sit at half the carousel gap on both axes (the
        // user, 2026-12-13): 6 dp between pills, edge margin kept.
        Column(verticalArrangement = Arrangement.spacedBy(HomeCarouselGap / 2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HomeCarouselGap / 2)) {
                for (i in pills.indices step 2) HeroPill(pills[i], withBg, fg)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HomeCarouselGap / 2)) {
                for (i in 1 until pills.size step 2) HeroPill(pills[i], withBg, fg)
            }
        }
        Spacer(Modifier.width(HomeCarouselEdge))
    }
}

/** A pill-shaped chip in the hero: feels-like, moon, planets, best hour. The pills do not open anything when tapped (decision 2026-12-10): they are display-only, the carousel still scrolls. In the light theme the pill is solid white: the translucent fill (dark at 12% over the yellow sky, or glass over it) read beige, while the expressive cards next to it are white. The dark theme keeps its translucent fill. */
@Composable
private fun HeroPill(pill: HeroPillData, withBg: Boolean, fg: Color) =
    Surface(
        // Só de leitura (decisão 2026-12-10): encolhe com a física do
        // toque, mas sem clickable — um clickable vazio anunciava
        // uma ação no TalkBack que não fazia nada. O touchPhysics só
        // observa, por isso o carrossel continua a rolar.
        modifier = Modifier.touchPhysics(CircleShape),
        shape = CircleShape,
        border = pillBorder(),
        color = if (!dev.aetheria.ui.theme.LocalAppColors.current.isDark) Color.White
        else if (withBg) fg.copy(alpha = 0.12f)
        else glassOr(MaterialTheme.colorScheme.surfaceContainerHigh).let { if (liquidGlassActive()) it.copy(alpha = minOf(it.alpha, 0.20f)) else it },
        contentColor = if (withBg) fg else MaterialTheme.colorScheme.onSurface,
    ) {
        HeroPillText(pill.text)
    }

/** The label inside a hero chip. */
@Composable
private fun HeroPillText(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
    )

// ---------------------------------------------------------------- states

@Composable
private fun Loading() =
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LoadingColumn()
    }

/** The loading spinner and label, centred. */
@Composable
private fun LoadingColumn() =
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (dev.aetheria.ui.components.LocalContentActive.current) LoadingIndicator(Modifier.size(96.dp))
        else Spacer(Modifier.size(96.dp))
        Spacer(Modifier.height(16.dp))
        LoadingText()
    }

/** The "loading" label under the spinner. */
@Composable
private fun LoadingText() =
    Text(
        stringResource(R.string.m_loading),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/** The big rotating shape with the state icon inside it. */
@Composable
private fun BigShapeIcon(content: @Composable () -> Unit) {
    val rotation = rememberSpinRotation()
    BigShapeBox(rotation, content)
}

/** The centred box holding the spinning shape and the icon. */
@Composable
private fun BigShapeBox(rotation: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, content: @Composable () -> Unit) =
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        SpinningShape(rotation)
        content()
    }

/** The slow spin of the state icon's background shape (one turn a minute). */
@Composable
private fun rememberSpinRotation(): androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    // Animatable, paused while the tab is hidden/covered and resumed
    // from the same angle. State, read in the layer phase:
    // delegating here recomposed the state screen on every frame.
    val spin = remember { androidx.compose.animation.core.Animatable(0f) }
    val active = dev.aetheria.ui.components.LocalContentActive.current
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        while (true) {
            val remaining = 360f - spin.value
            spin.animateTo(360f, tween((60_000 * remaining / 360f).toInt().coerceAtLeast(1), easing = LinearEasing))
            spin.snapTo(0f)
        }
    }
    return spin
}

/** The rotating shape behind the state icon. */
@Composable
private fun SpinningShape(rotation: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>) =
    Box(
        Modifier.size(200.dp)
            .graphicsLayer { rotationZ = rotation.value }
            .clip(MaterialShapes.Cookie12Sided.toShape())
            .background(MaterialTheme.colorScheme.primaryContainer),
    )

@Composable
private fun CenteredColumn(content: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(true, enter = fadeIn() + slideInVertically { it / 6 }, exit = fadeOut()) {
            CenteredColumnContent(content)
        }
    }

/** The centred, width-limited column inside the state screens. */
@Composable
private fun CenteredColumnContent(content: @Composable () -> Unit) =
    Column(
        Modifier.widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }

/** Shared primary / secondary button pair used by the welcome, permission and error states. */
@Composable
private fun PrimaryButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, onClick: () -> Unit) =
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp).touchPhysics(),
        colors = ButtonDefaults.buttonColors(
            containerColor = glassOr(MaterialTheme.colorScheme.primary),
            // With glass on the background turns to glass — the text
            // follows the surface in both themes.
            contentColor = glassContentColor(MaterialTheme.colorScheme.onPrimary),
        ),
        border = if (liquidGlassActive()) glassBorderStroke() else null,
    ) {
        if (icon != null) {
            Icon(icon, null)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }

@Composable
private fun SecondaryButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, onClick: () -> Unit) =
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp).touchPhysics(),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
        ),
        border = if (liquidGlassActive()) glassBorderStroke() else null,
    ) {
        if (icon != null) {
            Icon(icon, null)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }

/** The welcome state: no place chosen yet. */
@Composable
private fun Welcome(onRequestLocation: () -> Unit, onSearch: () -> Unit) = CenteredColumn {
    Image(painterResource(R.drawable.aetheria_logo), null, Modifier.size(220.dp))
    Spacer(Modifier.height(28.dp))
    Text(
        stringResource(R.string.m_welcome_title),
        style = MaterialTheme.typography.displaySmallEmphasized,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    StateBodyText(stringResource(R.string.m_welcome_body))
    Spacer(Modifier.height(28.dp))
    PrimaryButton(stringResource(R.string.m_use_my_location), Icons.Rounded.MyLocation, onRequestLocation)
    Spacer(Modifier.height(10.dp))
    SecondaryButton(stringResource(R.string.m_search_place), Icons.Rounded.Search, onSearch)
}

/** The body text of the welcome, permission and error states. */
@Composable
private fun StateBodyText(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/** The shared intro of the welcome, permission and error states: icon, title and body text. */
@Composable
private fun StateIntro(
    icon: @Composable () -> Unit,
    title: String,
    titleStyle: androidx.compose.ui.text.TextStyle,
    body: @Composable () -> Unit,
) {
    BigShapeIcon(icon)
    Spacer(Modifier.height(28.dp))
    Text(title, style = titleStyle, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    body()
}

/** The location-permission state: explains why the app needs the location. */
@Composable
private fun PermissionNeeded(onRequest: () -> Unit, onOpenAppSettings: () -> Unit, onSearch: () -> Unit) = CenteredColumn {
    StateIntro(
        icon = { Icon(Icons.Rounded.MyLocation, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) },
        title = stringResource(R.string.m_permission_title),
        titleStyle = MaterialTheme.typography.headlineMediumEmphasized,
        body = { StateBodyText(stringResource(R.string.m_permission_body)) },
    )
    Spacer(Modifier.height(24.dp))
    PrimaryButton(stringResource(R.string.m_allow_location), null, onRequest)
    Spacer(Modifier.height(8.dp))
    SettingsButton(onOpenAppSettings)
    Spacer(Modifier.height(8.dp))
    SecondaryButton(stringResource(R.string.m_search_instead), null, onSearch)
}

/** The "open the app settings" button of the permission state. */
@Composable
private fun SettingsButton(onOpenAppSettings: () -> Unit) =
    OutlinedButton(
        onClick = onOpenAppSettings,
        border = if (liquidGlassActive()) glassBorderStroke() else ButtonDefaults.outlinedButtonBorder(enabled = true),
        modifier = Modifier.fillMaxWidth().height(56.dp).touchPhysics(),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = glassOr(Color.Transparent)),
    ) { Text(stringResource(R.string.m_open_app_settings)) }

/** The error state: the message, a retry button and a search button. */
@Composable
private fun ErrorState(message: String, onRetry: () -> Unit, onSearch: () -> Unit) = CenteredColumn {
    StateIntro(
        icon = { Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) },
        title = stringResource(R.string.m_error_title),
        titleStyle = MaterialTheme.typography.headlineMediumEmphasized,
        body = { StateBodyText(message) },
    )
    Spacer(Modifier.height(24.dp))
    PrimaryButton(stringResource(R.string.m_try_again), null, onRetry)
    Spacer(Modifier.height(8.dp))
    SecondaryButton(stringResource(R.string.m_choose_another_place), null, onSearch)
}
