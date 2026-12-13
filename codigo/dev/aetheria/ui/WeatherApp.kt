@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import androidx.compose.ui.semantics.clearAndSetSemantics

import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Button
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Surface
import androidx.compose.animation.core.FastOutSlowInEasing
import android.Manifest
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.tween
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import android.provider.Settings as AndroidSettings
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Row
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.size
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.snap
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.rounded.Home
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.scaleOut
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.slideInHorizontally
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.asPaddingValues
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material.icons.Icons
import androidx.compose.animation.slideOutVertically
import dev.aetheria.R
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.animation.slideInVertically
import dev.aetheria.alerts.AlertType
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.platform.LocalContext
import dev.aetheria.alerts.Warning
import dev.aetheria.alerts.WarningStore
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.aetheria.data.Blackout
import dev.aetheria.data.ForecastRepo
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.isRenderEffectSupported
import dev.aetheria.data.GlassMode
import dev.aetheria.data.LocationProvider
import dev.aetheria.data.Place
import dev.aetheria.data.RemoteNotice
import dev.aetheria.data.Settings
import dev.aetheria.data.SkyPointer
import dev.aetheria.ui.alerts.AlertDetailScreen
import dev.aetheria.ui.alerts.AlertsScreen
import dev.aetheria.ui.alerts.WarningsScreen
import dev.aetheria.ui.effects.StarfieldSky
import dev.aetheria.ui.effects.LocalHapticsEnabled
import dev.aetheria.ui.effects.LocalWeatherHaptics
import dev.aetheria.ui.effects.rememberWeatherHaptics
import dev.aetheria.ui.effects.touchPhysics
import dev.aetheria.ui.components.LocalBlurLevel
import dev.aetheria.ui.components.LocalCardRounding
import dev.aetheria.ui.components.LocalFrostBackdrop
import dev.aetheria.ui.components.LocalGlassAlphaScale
import dev.aetheria.ui.components.LocalGlassLevel
import dev.aetheria.ui.components.LocalGlassMode
import dev.aetheria.ui.components.LocalTabBackdrop
import dev.aetheria.ui.components.LocalBottomInset
import dev.aetheria.ui.components.LocalContentActive
import dev.aetheria.ui.components.LocalLiquidGlass
import dev.aetheria.ui.components.LocalGlassActive
import dev.aetheria.ui.components.LocalOpenMetric
import dev.aetheria.ui.components.Metric
import dev.aetheria.ui.components.PillNav
import dev.aetheria.ui.components.PillNavBottomMargin
import dev.aetheria.ui.components.PillNavHeight
import dev.aetheria.ui.components.PillNavItem
import dev.aetheria.ui.components.PillSearchDiameter
import dev.aetheria.ui.components.RedNightOverlay
import dev.aetheria.ui.components.RedNightState
import dev.aetheria.ui.components.defaultSetupMood
import dev.aetheria.ui.components.blurRadius
import dev.aetheria.ui.components.frostedAppliedWithContent
import dev.aetheria.ui.components.frostedGlassWithContent
import dev.aetheria.ui.components.frostSurfaceTint
import dev.aetheria.ui.components.translucencyScale
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassSpecularBrush
import dev.aetheria.ui.components.glassSurfaceColor
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.detail.AmbientSoundPlayer
import dev.aetheria.ui.detail.PhotoDownloader
import dev.aetheria.ui.map.MapMarker
import dev.aetheria.ui.map.MapScreen
import dev.aetheria.ui.map.MarkerKind
import dev.aetheria.ui.theme.WeatherMood
import dev.aetheria.ui.theme.WeatherTheme

/** Every full screen the app can show. `tab` marks the three destinations
 *  that live in the persistent bottom tab host (Início, Umbral, Lume);
 *  everything else is pushed on top of the current tab. */
enum class Screen(val tab: Boolean = false) {
    MAIN(true), METRIC(true),
    MAP, ALERTS,
    LOCATIONS, SETTINGS, DAY, ALERT_DETAIL, WARNINGS,
    APPEARANCE, LAYOUT, UNITS, WIDGETS, DATA, STATS,
    SKYCHART, EVENTS, DIARY, MESSIER, SEARCH, FOV, ASTROCALC, ISSMAP, SKYAR,
    WELCOME,
}

/** The three bottom-tab destinations, for the persistent tab host below. */
private enum class TabKey { MAIN, UMBRAL, LUME }

/** The Settings stack: the first Settings screen and every sub-screen
 *  opened from it (Appearance, Layout, Units, Widgets, Data, Stats).
 *  These all get the animated sky as their wallpaper; other pushed
 *  screens keep their opaque backing. */
private val settingsScreens = setOf(
    Screen.SETTINGS, Screen.APPEARANCE, Screen.LAYOUT, Screen.UNITS,
    Screen.WIDGETS, Screen.DATA, Screen.STATS,
    // Alerts and its detail are opened from Settings (SettingsPage.ALERTS
    // pushes ALERTS, a row there pushes ALERT_DETAIL): without them here
    // they lost the starfield wallpaper and the frost backdrop the rest
    // of the Settings stack gets, and read as a different app.
    Screen.ALERTS, Screen.ALERT_DETAIL,
)
private val Screen.isSettingsScreen: Boolean get() = this in settingsScreens

/** Opens a full screen from anywhere below WeatherApp (e.g. navigation cards in MetricScreen). */
val LocalOpenScreen = staticCompositionLocalOf<(Screen) -> Unit> { {} }

/**
 * Opens the AstroCalc with a given target pre-selected (an
 * [dev.aetheria.data.AstroCalcTarget] ordinal; 0 = Milky Way, the default).
 * Used by the FOV screen and the photo planner, whose buttons promise the
 * exposure "for this target" — a plain [LocalOpenScreen] push of
 * [Screen.ASTROCALC] always opens the default instead.
 */
val LocalOpenAstroCalc = staticCompositionLocalOf<(Int) -> Unit> { {} }

/** Saves the navigation stack across process death. */
/** Refreshes stale data whenever the app comes back to the foreground. */
@Composable
private fun RefreshOnResume(vm: WeatherViewModel) {
    val refresh = { vm.refreshIfStale() }
    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose { }
    }
}

/** Saves the navigation stack across process death. */
private val stackSaver = listSaver<List<Screen>, String>(
    save = { list -> list.map(Screen::name) },
    restore = { names ->
        names.mapNotNull { n -> Screen.entries.firstOrNull { it.name == n } }
            .ifEmpty { listOf(Screen.MAIN) }
    },
)

/** The app root: theme, navigation stack, tabs and the pushed screens. */
/** Opens the app's page in the system settings. */
private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(
            AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/** The settings screen branch: the settings home with its sub-screens. */
@Composable
private fun SettingsBranch(settings: Settings, updates: UpdateUi, vm: WeatherViewModel, pop: () -> Unit, push: (Screen) -> Unit, tab: (Screen) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val place = state.activePlace
    val placeLabel = when {
        place == null -> ""
        place.region.isNullOrBlank() -> place.name
        else -> "${place.name} · ${place.region}"
    }
    SettingsScreen(
        settings = settings,
        updates = updates,
        onBack = pop,
        update = vm::updateSettings,
        onCheckUpdates = { vm.checkForUpdate() },
        onInstallUpdate = vm::installUpdate,
        onOpen = { page -> openSettingsPage(page, push, tab) },
        placeLabel = placeLabel,
        onOpenLocations = { push(Screen.LOCATIONS) },
    )
}

/** Opens a settings sub-screen from the settings home. */
private fun openSettingsPage(page: SettingsPage, push: (Screen) -> Unit, tab: (Screen) -> Unit) {
    when (page) {
        SettingsPage.APPEARANCE -> push(Screen.APPEARANCE)
        SettingsPage.LAYOUT -> push(Screen.LAYOUT)
        SettingsPage.UNITS -> push(Screen.UNITS)
        SettingsPage.ALERTS -> push(Screen.ALERTS)
        SettingsPage.WIDGETS -> push(Screen.WIDGETS)
        SettingsPage.DATA -> push(Screen.DATA)
        SettingsPage.STATS -> push(Screen.STATS)
    }
}

/** The locations screen branch: places, search and picking. */
@Composable
private fun LocationsBranch(state: UiState, search: SearchState, vm: WeatherViewModel, requestLocation: () -> Unit, pop: () -> Unit) {
    LocationsScreen(
        state = state, search = search,
        onBack = { vm.clearSearch(); pop() },
        onQuery = vm::onQueryChange,
        onUseCurrent = { requestLocation(); vm.clearSearch(); pop() },
        onSelect = { vm.selectPlace(it); vm.clearSearch(); pop() },
        onRemove = vm::removePlace,
    )
}

/** The day screen branch: one day's detail, or back when there is none. */
@Composable
private fun DayBranch(state: UiState, settings: Settings, dayIndex: Int, onSelectDay: (Int) -> Unit, pop: () -> Unit) {
    val f = state.forecast
    LaunchedEffect(f) { if (f == null || f.daily.isEmpty()) pop() }
    if (f != null && f.daily.isNotEmpty()) {
        DayScreen(forecast = f, settings = settings, index = dayIndex, onSelectDay = onSelectDay, onBack = pop)
    }
}

/** The warnings screen branch: warnings for this place and the others. */
@Composable
private fun WarningsBranch(
    state: UiState,
    warnings: List<Warning>,
    warningMap: Map<String, WarningStore.Entry>,
    activeKey: String?,
    settings: Settings,
    pop: () -> Unit,
    openAlerts: () -> Unit,
) {
    val others = state.places.filter { it.key != activeKey }.mapNotNull { p ->
        warningMap[p.key]?.warnings?.let(WarningStore::active)?.takeIf { it.isNotEmpty() }?.let { p.name to it }
    }
    WarningsScreen(
        state.activePlace?.name, warnings, others, settings,
        state.forecast?.let { Fmt(settings, it.zone) },
        onBack = pop,
        // The gear opens the alerts list, not one alert's detail: the
        // user asked for the settings, and ISS was an arbitrary pick.
        onOpenAlertSettings = openAlerts,
    )
}

/** The Início tab: the main screen with its navigation callbacks. */
@Composable
private fun MainTab(
    state: UiState,
    settings: Settings,
    vm: WeatherViewModel,
    push: (Screen) -> Unit,
    requestLocation: () -> Unit,
    openAppSettings: () -> Unit,
    listState: LazyListState,
    active: Boolean = true,
    fullScreenSkyDrawn: Boolean = false,
    skyReady: Boolean = false,
    openLayout: (Int) -> Unit = {},
) {
    MainScreen(
        state = state,
        settings = settings,
        onRefresh = vm::refresh,
        onOpenLocations = { push(Screen.LOCATIONS) },
        onOpenSettings = { push(Screen.SETTINGS) },
        onRequestLocation = requestLocation,
        onOpenAppSettings = openAppSettings,
        onCustomize = { openLayout(0) },
        onSaveHomeCardOrder = { names ->
            vm.updateSettings { it.copy(homeCardOrder = names) }
        },
        listState = listState,
        active = active,
        fullScreenSkyDrawn = fullScreenSkyDrawn,
        skyReady = skyReady,
    )
}

/** The map screen branch: picks the place, builds the markers and opens the map. */
@Composable
private fun MapBranch(state: UiState, settings: Settings, context: Context, vm: WeatherViewModel, tab: (Screen) -> Unit) {
    val place = state.activePlace ?: state.currentPlace ?: state.places.firstOrNull()
    if (place == null) {
        Box(Modifier.fillMaxSize()) { Text(stringResource(R.string.m_choose_place_first), Modifier.fillMaxWidth()) }
        return
    }
    val markers = rememberMapMarkers(state, place, context)
    MapScreen(place, markers, settings, onOpenPlace = { key -> openMapPlace(key, state, vm, tab) })
}

/** The map markers: the active place plus every saved place with its cached weather. */
@Composable
private fun rememberMapMarkers(state: UiState, place: Place, context: Context): List<MapMarker> {
    // The active place needs no disk read (its weather is the live
    // forecast in memory), so it shows at once. The saved places
    // read their cached weather from disk — that used to run on the
    // main thread during composition, janking the first map open.
    // It now loads in the background and appears when ready.
    val selfMarker = remember(state.forecast, state.selection, place) {
        val f = state.forecast
        MapMarker(
            state.selection ?: place.key, place.name, place.lat, place.lon,
            f?.current?.temp, f?.current?.code, f?.current?.isDay ?: true,
            MarkerKind.SELF,
        )
    }
    val savedMarkers by produceState(initialValue = emptyList<MapMarker>(), state.places, place) {
        value = withContext(Dispatchers.IO) {
            buildList { addSavedMarkers(this, state, place, context) }
        }
    }
    return remember(selfMarker, savedMarkers) { listOf(selfMarker) + savedMarkers }
}

/** The markers for the saved places, with their cached weather. */
private fun addSavedMarkers(list: MutableList<MapMarker>, state: UiState, place: Place, context: Context) {
    state.places.filter { it.key != place.key }.forEach { p ->
        val c = ForecastRepo.cached(context, p)
        list.add(MapMarker(p.key, p.name, p.lat, p.lon, c?.current?.temp, c?.current?.code, c?.current?.isDay ?: true, MarkerKind.SAVED))
    }
}

/** Opens a place from the map: the current location or a saved place, back on Início. */
private fun openMapPlace(key: String, state: UiState, vm: WeatherViewModel, tab: (Screen) -> Unit) {
    if (key == UiState.CURRENT) {
        vm.useCurrentLocation()
        tab(Screen.MAIN)
        return
    }
    state.places.firstOrNull { it.key == key }?.let { vm.selectPlace(it); tab(Screen.MAIN) }
}

/** The app root: theme, navigation stack, tabs and the pushed screens. */
/** Back from a pushed screen, or to Início from a tab. */
@Composable
private fun BackHandlerSetup(stack: List<Screen>, screen: Screen, vm: WeatherViewModel, pop: () -> Unit, tab: (Screen) -> Unit) {
    // The welcome has no back: backing out would skip it without marking
    // it seen, and it is the root screen — there is nothing behind it.
    val canGoBack = screen != Screen.WELCOME && (stack.size > 1 || screen != Screen.MAIN)
    BackHandler(enabled = canGoBack) {
        goBack(stack, vm, pop, tab)
    }
}

/** Back: clear the search, then pop the stack or return to Início. */
private fun goBack(stack: List<Screen>, vm: WeatherViewModel, pop: () -> Unit, tab: (Screen) -> Unit) {
    vm.clearSearch()
    if (stack.size > 1) pop() else tab(Screen.MAIN)
}

/** The app root: theme, navigation stack, tabs and the pushed screens. */
@Composable
fun WeatherApp(vm: WeatherViewModel) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val nav by vm.nav.collectAsStateWithLifecycle()
    val search by vm.search.collectAsStateWithLifecycle()
    val updateUi by vm.update.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val warningMap by WarningStore.byPlace.collectAsState()

    RefreshOnResume(vm)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result -> vm.onPermissionResult(result.values.any { it }) }
    val requestLocation = {
        if (LocationProvider.hasPermission(context)) vm.useCurrentLocation()
        else permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }
    val openAppSettings = { openAppSettings(context) }

    val mood = state.forecast?.current?.let { WeatherMood(it.code, it.isDay) }
    WeatherTheme(settings, mood) {
        // Top circular buttons must render at TopCircleButtonSize
        // exactly (2026-12-13, the user): Material's 48 dp minimum
        // interactive size inflated every IconButton circle to 48 dp
        // whatever size was set, so Diary back/three-dots looked
        // bigger than the standard. Unspecified = size as written.
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        WeatherAppSurface(vm, settings, state, search, nav, updateUi, notice, warningMap, context, requestLocation, openAppSettings)
        }
    }
}

/** The app surface: navigation stack, tabs, pushed screens and the pill. */
@Composable
private fun WeatherAppSurface(
    vm: WeatherViewModel,
    settings: Settings,
    state: UiState,
    search: SearchState,
    nav: WidgetNav?,
    updateUi: UpdateUi,
    notice: RemoteNotice?,
    warningMap: Map<String, WarningStore.Entry>,
    context: Context,
    requestLocation: () -> Unit,
    openAppSettings: () -> Unit,
) {
    // The welcome shows once: on a new install and on the first open
    // after updating (the flag defaults to false, so an updating user
    // sees it once too), then never again.
    var stack by rememberSaveable(stateSaver = stackSaver) {
        mutableStateOf(if (settings.welcomeSeen) listOf(Screen.MAIN) else listOf(Screen.WELCOME))
    }
    val screen = stack.lastOrNull() ?: Screen.MAIN
    // AstroCalc entry target: which AstroCalcTarget the calculator opens
    // with. Set by [openAstroCalc] when pushing ASTROCALC; a plain push
    // of ASTROCALC (e.g. the Umbral nav card) resets it to the default
    // (Milky Way, ordinal 0) so a previous entry never leaks into the next.
    var astroCalcTargetIdx by rememberSaveable { mutableIntStateOf(0) }
    // Layout entry: which tab section it opens on, and whether it
    // starts in organize mode (the tabs' "Organizar" button).
    var layoutSection by rememberSaveable { mutableIntStateOf(0) }
    var layoutOrganizing by rememberSaveable { mutableStateOf(false) }
    // Whether the last navigation was a tab switch. The AnimatedContent
    // transition below needs it: MAIN and METRIC are both "tab" screens,
    // but METRIC pushed as a detail (stack > 1) is a real screen with a
    // fade, while a tab switch cross-fades two empty boxes there (the
    // tabs themselves live in the TabHost) and must not animate at all.
    var lastNavWasTabSwitch by remember { mutableStateOf(false) }
    // Explicit transition direction, set by the navigation itself:
    // inferring it from `initialState in stack` misread dedup pops
    // and deep-link stack rewrites.
    var navForward by remember { mutableStateOf(true) }
    // A tab switch from a pushed screen (e.g. a metric detail over
    // Início, pill tapped): the target tab must already be opaque
    // under the fading detail, or Início flashes through the tab
    // cross-fade (see TabHost instant + the transitionSpec below).
    var tabSwitchFromPushed by remember { mutableStateOf(false) }
    fun push(s: Screen) {
        lastNavWasTabSwitch = false
        tabSwitchFromPushed = false
        if (s == Screen.ASTROCALC) astroCalcTargetIdx = 0
        if (s == Screen.LAYOUT) { layoutSection = 0; layoutOrganizing = false }
        when {
            stack.lastOrNull() == s -> navForward = true
            // Already in the stack (Busca ↔ Carta cycle): pop back
            // to the existing screen instead of stacking a duplicate
            // every round trip.
            s in stack -> { navForward = false; stack = stack.take(stack.lastIndexOf(s) + 1) }
            else -> { navForward = true; stack += s }
        }
    }
    fun openAstroCalc(targetIdx: Int) { push(Screen.ASTROCALC); astroCalcTargetIdx = targetIdx }
    fun openLayout(section: Int) { push(Screen.LAYOUT); layoutSection = section; layoutOrganizing = true }
    fun pop() { lastNavWasTabSwitch = false; tabSwitchFromPushed = false; navForward = false; if (stack.size > 1) stack = stack.dropLast(1) }
    fun tab(s: Screen) { lastNavWasTabSwitch = true; tabSwitchFromPushed = stack.size > 1; navForward = true; stack = listOf(s) }

    // Ambient music for sky exploration: it plays through the whole
    // exploration area — sky chart, the object details that live
    // inside the chart, search and augmented reality — and stops on
    // leaving it. It never plays on Início (the home tab, including
    // its mini-chart): going back home silences it, and the rest of
    // the app (Umbral, Lume, Settings, …) has no music either.
    // The player lives here, above the screens, so the music neither
    // restarts nor stops when navigating between chart, details and
    // search; leaving and coming back starts a fresh shuffled order.
    // The download happens once, see AmbientSoundPlayer: it starts at
    // app launch (prefetch, below), not on first opening the chart,
    // so the music is already stored when exploration opens.
    val ambientSound = remember { AmbientSoundPlayer(context) }
    // Mute is session state, not a persisted preference: it must
    // survive a rotation (inside the session) — `remember` lost it
    // on every rotation and the sound came back. `rememberSaveable`
    // keeps it across rotations; a fresh launch starts with sound
    // on (the saved state is dropped when the app is swiped away).
    var soundMuted by rememberSaveable { mutableStateOf(false) }
    val exploringSky = screen == Screen.SKYCHART || screen == Screen.SEARCH || screen == Screen.SKYAR
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> ambientSound.onForeground()
                Lifecycle.Event.ON_STOP -> ambientSound.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Release the player when this composition leaves (e.g. a
    // rotation with the chart open): otherwise the old player is
    // abandoned — it keeps playing without control — and the new
    // player starts with `started = false`, so the mute button
    // controls a stopped player.
    DisposableEffect(Unit) {
        onDispose { ambientSound.stop() }
    }
    // Music: plays ONLY while exploring — the sky chart, its
    // details, search and AR. It does NOT play at app launch (that
    // was tried in build 18 and the user decided against it: the music
    // starts when the user opens the sky to explore, as before). The
    // player pauses on background and resumes on foreground itself.
    LaunchedEffect(exploringSky) {
        if (exploringSky) ambientSound.start() else ambientSound.stop()
    }
    LaunchedEffect(soundMuted) { ambientSound.setMuted(soundMuted) }
    // Prefetch of the ambient music: downloads the 9 tracks ONCE at
    // app launch, in the background and playing nothing — so that
    // when the user opens exploration the music is already stored and
    // starts at once (it starts as soon as the first track is stored;
    // see AmbientSoundPlayer.start). Once per process (see prefetch);
    // without network it retries when the network comes back (below)
    // or at the next launch.
    LaunchedEffect(Unit) { ambientSound.prefetch() }
    // The photo downloader lives here, above the network callback
    // below, so the callback can retry its prefetch too.
    val photoDownloader = remember { PhotoDownloader(context) }
    // Warm the photo-credit manifest at launch, so a detail's photo
    // never appears first and its credit line pops in afterwards
    // when the parse finishes (the parse is 69 KB on IO, once).
    rememberPhotoCredits()
    // Retry the music prefetch when the network comes back: the
    // launch prefetch above fails silently without network, and
    // until now nothing retried it in the same process
    // (AmbientSoundPlayer.retryPrefetch had no callers) — so if the
    // network returned while the user was already exploring, the
    // music stayed silent until leaving and re-entering exploration.
    // The same callback retries the photo prefetch below
    // (PhotoDownloader.retryPrefetch had no callers either): without
    // it, photos missed at launch waited for the next launch even
    // when the network came back in the same process.
    // registerDefaultNetworkCallback calls onAvailable when a
    // network appears, and once at registration if one is already
    // up; the retry is a no-op while a prefetch is already running,
    // and it only downloads the tracks still missing — the stored
    // ones are reused, never downloaded again. It never blocks the
    // launch: the retry runs on the player's own background thread.
    // (minSdk 24, so registerDefaultNetworkCallback is available;
    // ACCESS_NETWORK_STATE is already in the manifest.)
    DisposableEffect(Unit) {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                ambientSound.retryPrefetch()
                photoDownloader.retryPrefetch()
            }
        }
        runCatching { connectivity?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { connectivity?.unregisterNetworkCallback(callback) } }
    }
    // Photos: downloaded ONCE at app launch, in the background (see
    // PhotoDownloader) — same design as the music prefetch above — so
    // the detail photos are already stored when the user opens one.
    // Once per process (see prefetch); without network it retries
    // when the network comes back (the callback above) or at the next
    // launch. It never blocks the launch and never waits for
    // the photos: without them the app keeps working and the details
    // show the bundled photo (or the placeholder, once the bundled
    // photos are gone).
    LaunchedEffect(Unit) { photoDownloader.prefetch() }

    var metric by rememberSaveable { mutableStateOf(Metric.WIND) }
    var dayIndex by rememberSaveable { mutableIntStateOf(0) }
    var alertType by rememberSaveable { mutableStateOf(AlertType.ISS) }

    val activeKey = state.activePlace?.key
    val activeWarnings = warningMap[activeKey]?.warnings
    val warnings = remember(activeWarnings) { activeWarnings?.let(WarningStore::active).orEmpty() }

    // Frosted glass (13.8.114): the shared backdrop that records the
    // animated sky, and whether the frosted mode is drawn right now.
    // Computed here from Settings + the flows (not from the locals,
    // which are only provided below) so it can be handed to both
    // providers. Same condition as frostedActive() in LiquidGlass.kt.
    val frostBackdrop = rememberLayerBackdrop()
    // Second backdrop for the floating pill (13.8.114): the pill was
    // not reading as frosted — it only blurred the sky, which behind
    // the pill is a nearly flat pale gradient. Records the tab content
    // itself (see TabHost below), so the pill blurs what is actually
    // under it — sky + scrolling list.
    val tabBackdrop = rememberLayerBackdrop()
    val redNight by RedNightState.enabled.collectAsState()
    val blackout by Blackout.active.collectAsState()
    val frostActive = (settings.glassMode == GlassMode.FROSTED || settings.glassMode == GlassMode.BLUR) && isRenderEffectSupported() && !redNight && !blackout
    val glassActive = settings.glassMode != GlassMode.STANDARD && !redNight && !blackout
    val glassAlphaScale = if (settings.glassMode == GlassMode.STANDARD || redNight || blackout) 1f else translucencyScale(settings.translucencyLevel)
    // The recorded backdrop is current on every tab now (full sky or
    // recording starfield, see below), on Settings/Locations and on a
    // pushed metric detail — the dialog can blur it in all of them,
    // not only over Início.
    val dialogBackdropDrawn = screen.isSettingsScreen || screen == Screen.LOCATIONS || screen.tab
    // The sky must never show alone on launch: wait one frame after the
    // forecast arrives, so the screen content is laid out first — the
    // weather sky behind an empty screen reads as a meteorology
    // interface. Keyed by place: only the FIRST forecast for a place
    // waits a frame; keying on the forecast object reset the wait on
    // every refresh/place reload and the sky blinked. One shared,
    // saveable state for every reader — the full-screen background,
    // the Início hero, the Settings/Locations slot and the pill's sky
    // backdrop: each used to keep its own copy (Início's separate from
    // this one, the pill's missing entirely, so it could blur a
    // backdrop nothing had recorded into yet), and a rotation reset
    // the wait and blinked the sky over already-laid-out content.
    var skyReadyPlace by rememberSaveable { mutableStateOf<String?>(null) }
    val skyReady = state.forecast != null && skyReadyPlace == state.forecastKey
    LaunchedEffect(state.forecastKey, state.forecast != null) {
        if (state.forecast != null && skyReadyPlace != state.forecastKey) {
            withFrameNanos { }
            skyReadyPlace = state.forecastKey
        }
    }
    // Shared semantic haptics for the pill, switches and sliders.
    val weatherHaptics = rememberWeatherHaptics(settings)

    // A widget tile / notification deep link, applied once data for that place is on screen.
    LaunchedEffect(nav, state.forecast) {
        val n = nav ?: return@LaunchedEffect
        val open = n.open
        when (open) {
            "alerts" -> {
                tab(Screen.ALERTS)
                vm.consumeNav()
                return@LaunchedEffect
            }
            "map" -> {
                tab(Screen.MAP)
                vm.consumeNav()
                return@LaunchedEffect
            }
            "warnings" -> {
                navForward = true; tabSwitchFromPushed = false; stack = listOf(Screen.MAIN, Screen.WARNINGS)
                vm.consumeNav()
                return@LaunchedEffect
            }
            "wardrobe" -> {
                tab(Screen.MAIN)
                vm.consumeNav()
                return@LaunchedEffect
            }
        }
        val forecast = state.forecast ?: return@LaunchedEffect
        when {
            n.metric != null -> { metric = n.metric!!; lastNavWasTabSwitch = false; tabSwitchFromPushed = false; navForward = true; stack = listOf(Screen.MAIN, Screen.METRIC) }
            n.day >= 0 -> {
                if (forecast.daily.isEmpty()) {
                    vm.consumeNav()
                    return@LaunchedEffect
                }
                dayIndex = n.day.coerceIn(0, forecast.daily.lastIndex)
                navForward = true; tabSwitchFromPushed = false; stack = listOf(Screen.MAIN, Screen.DAY)
            }
        }
        vm.consumeNav() // deep link handled
    }
    BackHandlerSetup(stack, screen, vm, ::pop, ::tab)
    // The update dialog is a separate window, so it does not inherit
    // the frost backdrop from the tab content below — without it the
    // card renders solid instead of frosted. Provide the recorded sky
    // here so the dialog follows the Visual mode like every other card.
    // It ALSO needs the glass locals: this dialog is composed outside
    // the app box below (the only LocalLiquidGlass/LocalGlassMode
    // providers), so without them the default applies — glass off —
    // liquidGlassActive() is false, frostedActive() is false, and
    // AppCard renders the solid filled colour in every Visual mode.
    // The frost backdrop alone never applied: that was the 13.8.118
    // "card de atualização não fosco" defect, only half fixed.
    CompositionLocalProvider(
        LocalLiquidGlass provides (settings.glassMode != GlassMode.STANDARD),
        LocalGlassActive provides (settings.glassMode != GlassMode.STANDARD && !redNight && !blackout),
        LocalGlassMode provides settings.glassMode,
        LocalHapticsEnabled provides settings.haptics,
        LocalFrostBackdrop provides if (frostActive && dialogBackdropDrawn) frostBackdrop else null,
        // Translucency level (M5 2026-12-10): the update dialog and
        // the remote-notice card are separate windows composed
        // outside the app box below, so they get the slider level
        // here too — like every other card.
        LocalGlassAlphaScale provides glassAlphaScale,
        LocalGlassLevel provides settings.translucencyLevel,
        LocalBlurLevel provides settings.blurLevel,
        LocalCardRounding provides settings.cardRounding,
    ) {
        // M10 (2026-12-10): neither the update dialog nor a remote
        // notice may appear over the welcome flow — a first-time user
        // (or an updater seeing the welcome once) would meet an offer
        // before even seeing the app. The check still runs at launch
        // and the offer is kept: as soon as the welcome is finished
        // (stack leaves WELCOME) the dialog shows on Início — nothing
        // is lost, dismissed or re-checked. The notice waits the same
        // way, behind the update dialog as before.
        if (screen != Screen.WELCOME) {
            UpdateDialog(
                updateUi, onUpdate = vm::installUpdate, onLater = vm::dismissUpdate,
            )
            // A remote notice shows on open, but never on top of the update
            // dialog: when an update is offered, the notice waits until the
            // update dialog is dismissed.
            val updateShowing = updateUi.release != null && !updateUi.dismissed
            if (!updateShowing) {
                notice?.let { NoticeDialog(it, onDismiss = vm::dismissNotice) }
            }
        }
    }

    val openAlert: (AlertType) -> Unit = { type -> alertType = type; push(Screen.ALERT_DETAIL) }

    // Guided sky pointer: a screen (Messier / object search) asks to point at a
    // target; the Umbral tab then guides the user to it instead of the best target.
    var pointerFocus by remember { mutableStateOf<SkyPointer.SkyTarget?>(null) }
    // Sky chart focus: the object search or the Messier catalogue asks
    // the chart to centre on an object and open its details; the chart
    // consumes it once via onFocusConsumed. The focus carries the exact
    // object tapped, not just RA/Dec (see ChartFocus).
    var chartFocus by remember { mutableStateOf<ChartFocus?>(null) }
    // Scroll position of each tab, hoisted here so it survives leaving
    // the screen (opening an option and coming back) instead of
    // resetting to the top. One state per tab: Início, Umbral, Lume.
    val mainListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val moonListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val sunListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    // DZ (2026-12-10): scroll do detalhe de métrica empurrado (herói / cartão
    // da Início / widget) — sem ele o detalhe não tinha estado próprio (ver
    // o ramo Screen.METRIC abaixo) e voltava sempre ao topo.
    val metricListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    // Messier catalogue state, hoisted the same way: back from a
    // catalogue-opened chart returns to the catalogue at the exact
    // scroll position (and query/filter) the user left, not the top.
    val messierListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    var messierQuery by rememberSaveable { mutableStateOf("") }
    var messierFilter by rememberSaveable { mutableStateOf(MessierFilter.ALL) }
    val onOpenPointer: (SkyPointer.SkyTarget) -> Unit = { t ->
        pointerFocus = t
        metric = Metric.MOON
        tab(Screen.METRIC)
    }
    // Choosing an object centres the chart on it and the chart opens
    // its details (the focus carries the exact object tapped). From the
    // Messier catalogue the chart is pushed on top, so back returns to
    // the catalogue; from anywhere else the current screen is dropped,
    // so back returns to the tab, as before.
    // From the search the focus also carries fromSearch = true:
    // closing that detail returns to the search (query kept, cursor
    // at the end), not to the chart — see SkyChartScreen.closeDetail.
    // From the Messier catalogue it carries fromMessier = true: the
    // same, back to the catalogue (scroll, query and filter kept).
    fun centerChart(ra: Double, dec: Double, picked: Picked?, fromSearch: Boolean, fromMessier: Boolean = false) {
        chartFocus = ChartFocus(ra, dec, picked, fromSearch, fromMessier)
        lastNavWasTabSwitch = false
        tabSwitchFromPushed = false
        navForward = true
        // Stack the chart on top of the search or the Messier
        // catalogue, so closing the detail pops back to it (query and
        // scroll kept) instead of to Início — without duplicating a
        // chart already in the stack (Busca ↔ Carta cycle): an
        // existing chart moves to the top, and the return screen is
        // put back under it when the dedup pop removed it.
        val returnScreen = when {
            fromSearch -> Screen.SEARCH
            fromMessier -> Screen.MESSIER
            else -> null
        }
        stack = when {
            stack.lastOrNull() == Screen.SKYCHART -> {
                val below = stack.dropLast(1)
                if (returnScreen != null && returnScreen !in below) below + returnScreen + Screen.SKYCHART
                else stack
            }
            stack.lastOrNull() == Screen.MESSIER || stack.lastOrNull() == Screen.SEARCH ->
                stack.filter { it != Screen.SKYCHART } + Screen.SKYCHART
            else -> {
                val below = stack.dropLast(1)
                if (Screen.SKYCHART in below) below.take(below.lastIndexOf(Screen.SKYCHART) + 1)
                else below + Screen.SKYCHART
            }
        }
    }
    val onCenterChartFromSearch: (Double, Double, Picked?) -> Unit = { ra, dec, picked ->
        centerChart(ra, dec, picked, fromSearch = true)
    }
    val onCenterChartFromMessier: (Double, Double, Picked?) -> Unit = { ra, dec, picked ->
        centerChart(ra, dec, picked, fromSearch = false, fromMessier = true)
    }

    // Persistent tab host: the tab underneath the current screen — the
    // stack's first screen when it is a tab. Metric tabs split by
    // metric (MOON = Umbral, SUN = Lume). The visited set is a plain
    // set, not State: it only grows during composition, right before
    // the host reads it, so a tab renders in the same frame it is
    // first visited.
    val currentTab = when (stack.firstOrNull()) {
        Screen.MAIN -> TabKey.MAIN
        Screen.METRIC -> if (metric == Metric.MOON) TabKey.UMBRAL else TabKey.LUME
        else -> null
    }
    val visitedTabs = rememberSaveable(
        saver = listSaver<MutableSet<TabKey>, String>(
            save = { it.map { k -> k.name } },
            restore = { it.mapTo(mutableSetOf()) { name -> TabKey.valueOf(name) } },
        ),
    ) { mutableSetOf<TabKey>() }
    if (currentTab != null) visitedTabs += currentTab

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val showNav = screen.tab && state.selection != null
        val navBottom = WindowInsets.navigationBars
            .asPaddingValues().calculateBottomPadding()
        val bottomInset = if (showNav) PillNavHeight + 28.dp + navBottom else navBottom
        @Composable
        fun appBox() =
            // Theme background behind the sky and the tabs: when no sky
            // is drawn (glass off, hero background off, no forecast
            // yet) the tabs would otherwise show the window's pure
            // black instead of the theme background — the whole screen
            // reading as black and broken. The sky, when drawn, covers
            // this completely, so it only shows when there is no sky.
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                // Tab switches are slower: the default fade
                // (defaultEffectsSpec) was too quick and the switch felt
                // hurried, like the pill sliding. Tab switches use this
                // calm fade; pushed screens keep their own animations.
                val slowTabEffects = tween<Float>(durationMillis = 450, easing = FastOutSlowInEasing)
                val spatialScale = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
                val openMetric: (Metric) -> Unit = { m -> metric = m; push(Screen.METRIC) }
                CompositionLocalProvider(
                    LocalOpenMetric provides openMetric,
                    LocalOpenScreen provides { push(it) },
                    LocalOpenAstroCalc provides { openAstroCalc(it) },
                    LocalBottomInset provides bottomInset,
                    // Glass mode: STANDARD = off; TRANSLUCENT = on;
                    // FROSTED = on, with a real backdrop blur (see
                    // LocalFrostBackdrop below).
                    LocalLiquidGlass provides (settings.glassMode != GlassMode.STANDARD),
                    LocalGlassActive provides (settings.glassMode != GlassMode.STANDARD && !redNight && !blackout),
                    LocalGlassMode provides settings.glassMode,
        LocalHapticsEnabled provides settings.haptics,
                    LocalWeatherHaptics provides weatherHaptics,
                ) {
                    // Liquid animated background: the same live sky as the
                    // top of Início, full-screen behind the glass — only
                    // on the tabs and on the Settings stack, only with a
                    // forecast, and only when the hero sky itself is
                    // enabled. Not drawn in red night/blackout:
                    // liquidGlassActive() is false there.
                    // The sky is drawn in one of three slots: behind the
                    // tabs on the tabs, and ABOVE the TabHost (below the
                    // pushed screens) on the Settings stack — so it covers
                    // the tabs there and is the wallpaper the translucent
                    // cards float over, on the first screen and on every
                    // sub-screen — and behind the Locations screen (see
                    // skyOnLocations below). Only one slot is composed at
                    // a time, so there is still a single frame loop;
                    // moving between a tab and Settings restarts the sky
                    // animation (new instance). With the effect off the
                    // sky is not drawn and Settings keeps its opaque
                    // backing below.
                    val skyForecast = state.forecast
                    // skyReady is the shared saveable state hoisted at
                    // the surface root (see there): the background, the
                    // hero, this slot and the pill all read the same
                    // one-frame wait.
                    // "Fundo do destaque" removido (2026-12-10): o céu animado
                    // de fundo nunca mais aparece — o céu de estrelas é o
                    // fundo permanente. skyVisible e skyOnLocations ficam
                    // sempre desligados.
                    val skyVisible = false
                    // The METRIC tab counts too: the hero tap pushes it
                    // (stack.size 2), and without this the Moon screen
                    // opened from the hero had no sky at all — the slot
                    // above was off and the screen's own sky is off
                    // while the glass is on, so it went plain black.
                    // Third slot (13.8.114, correction 2): behind the
                    // Locations screen — with the real forecast when
                    // there is one, with the default clear-sky mood
                    // during setup (no forecast yet) — so the search
                    // field and the result cards are translucent instead
                    // of filled. Same position as the Settings slot
                    // (above the tabs, below the pushed screens).
                    val skyOnLocations = false
                    val skyIsDrawn = skyVisible || skyOnLocations
                    // Starfield behind Settings (and pushed metric details):
                    // the firefly stars are now the permanent background,
                    // so the settings cards float over stars instead of
                    // plain black.
                    // A pushed metric detail has an opaque root, so behind it
                    // the starfield is only a blur source for its cards: in
                    // Translúcido/Opaco composing (and animating) it full
                    // screen was pure waste. Settings keep it always — there
                    // the stars are the visible background.
                    val starfieldVisible = (screen.isSettingsScreen || (screen == Screen.LOCATIONS && glassActive) || (screen == Screen.METRIC && stack.size > 1 && frostActive))
                    // The backing fades with the pushed screen instead of
                    // switching with it: composed only while the target
                    // screen was Settings, it vanished on the first frame
                    // of the exit transition, leaving the transparent
                    // Settings root sliding/fading directly over Início —
                    // a third, ghost screen between the two (2026-12-13).
                    // Same effects spec as the AnimatedContent fade below,
                    // so backing and content leave together and Início is
                    // revealed by the cross-fade. The alpha sits on a
                    // wrapper layer around the recording node, so the
                    // frost backdrop keeps recording at full strength and
                    // the approved blur is untouched.
                    // Kept as State and read in the layer phase; the
                    // drawn boolean is derived, so the fade recomposes
                    // this box only when it crosses the threshold —
                    // reading the alpha in composition recomposed the
                    // whole appBox on every fade frame.
                    val starfieldAlpha = animateFloatAsState(
                        targetValue = if (starfieldVisible) 1f else 0f,
                        animationSpec = effects,
                        label = "settingsBackdropFade",
                    )
                    val starfieldDrawn by remember(starfieldVisible) {
                        derivedStateOf { starfieldVisible || starfieldAlpha.value > 0.01f }
                    }
                    // Same for the opaque backing of the other pushed
                    // screens (Locations, Alerts, …): it used to be a
                    // background modifier switched by the target screen,
                    // so on exit it vanished on the first frame and the
                    // transparent root ghosted over the tab underneath.
                    // Now it is its own layer fading with the same spec.
                    val needsOpaqueBacking = !(screen.tab || skyVisible || skyOnLocations || starfieldVisible)
                    val backingAlpha = animateFloatAsState(
                        targetValue = if (needsOpaqueBacking) 1f else 0f,
                        animationSpec = effects,
                        label = "pushedBackingFade",
                    )
                    val backingDrawn by remember(needsOpaqueBacking) {
                        derivedStateOf { needsOpaqueBacking || backingAlpha.value > 0.01f }
                    }
                    // The recorder for the frosted glass (13.8.114):
                    // the sky nodes below record into frostBackdrop
                    // while FROSTED is on, so the frosted surfaces can
                    // draw it blurred. Null when no sky is drawn — the
                    // surfaces then fall back to translucent.
                    // The backdrop is recorded whenever a blur needs
                    // it (13.8.114 fix): the FROSTED surfaces anywhere,
                    // and the Locations screen, whose search field and
                    // result cards blur the sky even in TRANSLUCENT mode
                    // ("translúcido de fato"). The recording costs one
                    // extra full-screen sky pass while it is on, so it
                    // stays off elsewhere in TRANSLUCENT mode — the
                    // Settings rows and the home cards there keep the
                    // sharp translucent fill, as approved in 13.8.113.
                    // Locations blurs even in TRANSLUCENT (liquidGlassBlur) —
                    // with skyOnLocations permanently off that blur was
                    // dead code: no backdrop was ever recorded/provided
                    // there. The starfield slot below is its source now.
                    val recordBackdrop = frostActive || (screen == Screen.LOCATIONS && glassActive)
                    val frostModifier = if (recordBackdrop) Modifier.layerBackdrop(frostBackdrop) else Modifier
                    // Plano de fundo ligado (2026-12-13): o céu colorido
                    // é o fundo inteiro das abas, não só os 620 dp do
                    // herói — sem isto, abaixo do herói o fundo era o
                    // preto do tema e o Desfoque/Fosco desfocava preto,
                    // com cor só nos cards. Gravado no frostBackdrop,
                    // é a fonte colorida do desfoque em todas as abas.
                    // Only on the tab itself (stack.size == 1): a pushed
                    // metric detail is also a "tab" screen, and without
                    // the stack check this sky kept animating hidden
                    // behind the detail in every Visual mode — the
                    // detail's own slot-2 sky/starfield below is its
                    // one backdrop source there.
                    val backgroundSkyDrawn = settings.backgroundImages && skyForecast != null && skyReady && !redNight && !blackout && screen.tab && stack.size == 1
                    // Still drawn while the backing fades out, so the
                    // exiting cards keep their blur until they are gone
                    // instead of dropping to the translucent fill at once.
                    // One coherent backdrop source per place: the full
                    // sky (fundo ligado), the recording starfield
                    // behind the tabs (fundo desligado, all three tabs
                    // alike — Umbral/Lume used to get no backdrop and
                    // read translucent while Início blurred), or the
                    // Settings/Locations/detail starfield slot.
                    val backdropDrawn = starfieldDrawn || backgroundSkyDrawn ||
                        (frostActive && screen.tab && stack.size == 1)
                    CompositionLocalProvider(
                        LocalFrostBackdrop provides if (recordBackdrop && backdropDrawn) frostBackdrop else null,
                        // Translucency level (13.8.114, M5 2026-12-10):
                        // the slider now applies on every screen — the
                        // tabs, the Settings stack and every pushed
                        // screen read the same level through
                        // glassSurfaceColor / frostSurfaceTint /
                        // frostBlurRadius / filledCardFill, so no
                        // per-screen change is needed. 0.5 (centre)
                        // keeps every mode exactly as before.
                        LocalGlassAlphaScale provides glassAlphaScale,
                        // Raw intensity level for the active mode
                        // (13.8.114, M5 2026-12-10): same scope — the
                        // slider drives the frost and the STANDARD
                        // fill opacity too, on every screen.
                        LocalGlassLevel provides settings.translucencyLevel,
                        LocalBlurLevel provides settings.blurLevel,
                        LocalCardRounding provides settings.cardRounding,
                    ) {
                        // Slot 1 — behind the tabs. Not for a pushed metric
                        // detail (stack.size > 1): there the detail sits on
                        // top of the TabHost, so a sky behind the host would
                        // be hidden by Início and the detail's transparent
                        // root would show Início bleeding through (overlap
                        // on hero/pill/card tap, 2026-12-10). The pushed
                        // detail gets its sky in slot 2, above the host.
                        // (Slot 1 do céu animado removido com o "Fundo do
                        // destaque" em 2026-12-10: o céu de estrelas é o
                        // fundo permanente.)
                        // The three tabs stay composed once visited (see
                        // TabHost): switching tabs only cross-fades between
                        // them instead of disposing and rebuilding the whole
                        // screen. Pushed screens still go through
                        // AnimatedContent below, on top of the host.
                        // Re-record the tab backdrop once the cross-fade
                        // ends: the fade itself only animates layer alpha,
                        // so on a static tab (Umbral/Lume) nothing else
                        // invalidates the recording afterwards and the pill
                        // kept blurring the half-faded frame — or nothing.
                        var tabBackdropTick by remember { mutableIntStateOf(0) }
                        // stack.size too: returning from a pushed metric
                        // detail (whose content the pill blurred — see
                        // screenAnimated) to a static tab re-records the
                        // tab once the exit fade ends, like a tab switch.
                        LaunchedEffect(currentTab, frostActive, stack.size) {
                            if (frostActive && currentTab != null) {
                                delay(500)
                                tabBackdropTick++
                            }
                        }
                        if (backgroundSkyDrawn) {
                            dev.aetheria.ui.components.LiquidAnimatedSky(
                                skyForecast!!, settings,
                                Modifier.fillMaxSize().then(frostModifier),
                            )
                        } else if (frostActive && screen.tab && stack.size == 1 && !starfieldDrawn) {
                            // Fundo desligado: the cards' blur source is
                            // a full-screen starfield recorded behind
                            // the tabs (alpha 0 on screen — the visible
                            // hero stars stay the 620 dp layer in
                            // Início, unchanged). Before, Início
                            // recorded only its fading 620 dp hero, so
                            // cards below it blurred transparency and
                            // Umbral/Lume got no backdrop at all: Fosco/
                            // Desfoque changed with tab and scroll. The
                            // wrapper alpha does not dim the recording
                            // (same as the Settings slot below).
                            // Not while the slot-2 starfield is drawn
                            // (Settings/Locations/detail exit fade): that
                            // visible starfield is already recording into
                            // the same backdrop — two recorders in one
                            // frame, last drawn winning, plus a second
                            // animating starfield nobody sees. One
                            // backdrop source per frame; this one takes
                            // over when the fade ends.
                            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 0f }) {
                                StarfieldSky(settings, Modifier.fillMaxSize().then(frostModifier))
                            }
                        }
                        TabHost(
                            currentTab = currentTab,
                            visitedTabs = visitedTabs,
                            // Covered by a pushed screen: semantics and
                            // touches stop at once, drawing stops once
                            // the enter transition is over (TabSlot).
                            covered = !screen.tab || stack.size > 1,
                            // From a pushed detail via the pill, the
                            // target tab is opaque at once under the
                            // fading detail — no Início flash.
                            instant = tabSwitchFromPushed && screen.tab && stack.size == 1,
                            // Tab-content backdrop for the floating pill
                            // (13.8.114): records the tabs (sky + list as
                            // actually shown) while FROSTED is on, so the
                            // pill blurs what is under it. The pill is a
                            // sibling of the host, never inside it, so it
                            // never records itself. Cost: one extra
                            // full-screen pass of the tab content per
                            // redraw while FROSTED is on; when idle nothing
                            // re-records. Only record when the pill is
                            // shown (a tab is current) — with the chart,
                            // search or RA open the tabs are invisible and
                            // recording them is a wasted full-screen pass.
                            // The theme background is painted INSIDE the
                            // recording: Umbral/Lume roots are transparent
                            // over the app background, so recording the tab
                            // content alone captured mostly transparent
                            // pixels there and the pill's blur vanished
                            // (read as plain translucent), while Início —
                            // whose hero/list paint opaque content — blurred
                            // fine. Same colour as the app box behind, so
                            // nothing changes on screen; the recording is
                            // now opaque on every tab and the pill behaves
                            // the same on all three. The tick read forces
                            // one re-record after each tab cross-fade.
                            // stack.size == 1 only: over a pushed metric
                            // detail the pill floats over the DETAIL, and
                            // recording the covered tab here made it blur
                            // Início underneath (then a frozen frame once
                            // drawCovered cut the tab's drawing). The
                            // detail records into the same backdrop in
                            // screenAnimated instead — one recorder.
                            modifier = if (frostActive && currentTab != null && screen.tab && showNav && stack.size == 1)
                                Modifier.layerBackdrop(tabBackdrop)
                                    // Com o plano de fundo ligado, NÃO pintar
                                    // o fundo do tema dentro da gravação: era
                                    // esse preto que a pílula desfocava. As
                                    // zonas transparentes deixam ver a camada
                                    // do céu colorido desenhada por baixo.
                                    .then(if (backgroundSkyDrawn) Modifier else Modifier.background(MaterialTheme.colorScheme.background))
                                    .drawWithContent { tabBackdropTick; drawContent() }
                            else Modifier,
                            // active = the slot's animating state (see
                            // TabSlot): the outgoing tab keeps animating
                            // until its cross-fade alpha reaches 0,
                            // while touches/semantics already stopped.
                            main = { animating ->
                                MainTab(state, settings, vm, ::push, requestLocation, openAppSettings, mainListState, active = animating, fullScreenSkyDrawn = backgroundSkyDrawn, skyReady = skyReady, openLayout = ::openLayout)
                            },
                            umbral = { animating ->
                                val f = state.forecast
                                if (f != null) MetricScreen(
                                    f, settings, Metric.MOON, onBack = ::pop,
                                    showBack = stack.size > 1,
                                    pointerFocus = pointerFocus,
                                    onClearPointerFocus = { pointerFocus = null },
                                    listState = moonListState,
                                    onSaveNavOrder = { m, names ->
                                        vm.updateSettings {
                                            if (m == Metric.MOON) it.copy(navOrderMoon = names)
                                            else it.copy(navOrderSun = names)
                                        }
                                    },
                                    onSaveSectionOrder = { m, names ->
                                        vm.updateSettings {
                                            if (m == Metric.MOON) it.copy(sectionOrderMoon = names)
                                            else it.copy(sectionOrderSun = names)
                                        }
                                    },
                                    onOpenLayout = { m -> openLayout(if (m == Metric.MOON) 1 else 2) },
                                    active = animating,
                                )
                                // GL-1 (2026-12-10): sem previsão (a carregar) a aba
                                // ficava vazia — só a pílula — se o utilizador
                                // trocasse para Umbral/Lume durante o carregamento.
                                else ForecastMissing(state) { vm.refresh() }
                            },
                            lume = { animating ->
                                val f = state.forecast
                                if (f != null) MetricScreen(
                                    f, settings, Metric.SUN, onBack = ::pop,
                                    showBack = stack.size > 1,
                                    pointerFocus = pointerFocus,
                                    onClearPointerFocus = { pointerFocus = null },
                                    listState = sunListState,
                                    onSaveNavOrder = { m, names ->
                                        vm.updateSettings {
                                            if (m == Metric.MOON) it.copy(navOrderMoon = names)
                                            else it.copy(navOrderSun = names)
                                        }
                                    },
                                    onSaveSectionOrder = { m, names ->
                                        vm.updateSettings {
                                            if (m == Metric.MOON) it.copy(sectionOrderMoon = names)
                                            else it.copy(sectionOrderSun = names)
                                        }
                                    },
                                    onOpenLayout = { m -> openLayout(if (m == Metric.MOON) 1 else 2) },
                                    active = animating,
                                )
                                else ForecastMissing(state) { vm.refresh() }
                            },
                        )
                        // Settings wallpaper: the second sky slot — above the
                        // tabs, below the pushed screens — so the animated sky,
                        // not the Início content, is what shows through the
                        // transparent Settings root. Only composed on the
                        // Settings stack; see the sky comment above for why it
                        // cannot live behind the TabHost. A pushed metric
                        // detail (hero/pill/card tap, stack.size > 1) needs
                        // (O céu animado do slot 2 foi removido com o
                        // "Fundo do destaque" em 2026-12-10: o céu de
                        // estrelas é o fundo permanente.)
                        // Starfield behind Settings (and pushed metric details)
                        // when the hero background is off: same slot as the
                        // settings wallpaper above, so the plain black behind
                        // the settings cards becomes the firefly stars.
                        // Not while the slot-1 background sky is drawn
                        // (exit back to a tab, fundo ligado): both slots
                        // drew the same animated sky and both recorded
                        // into frostBackdrop in the same frame. The
                        // slot-1 sky is the one source then — the exiting
                        // cards blur it, exactly the sky they floated
                        // over — and this slot only fades in/out where
                        // no slot-1 sky exists (fundo desligado, or the
                        // pushed detail, where backgroundSkyDrawn is off).
                        if (starfieldDrawn && !backgroundSkyDrawn) {
                            Box(Modifier.fillMaxSize().graphicsLayer { alpha = starfieldAlpha.value }) {
                                val bgForecast = skyForecast
                                if (settings.backgroundImages && bgForecast != null && skyReady && !redNight && !blackout) {
                                    dev.aetheria.ui.components.LiquidAnimatedSky(
                                        bgForecast, settings,
                                        Modifier.fillMaxSize().then(frostModifier),
                                    )
                                } else {
                                    StarfieldSky(settings, Modifier.fillMaxSize().then(frostModifier))
                                }
                            }
                        }
                        // (O papel de parede de Locais — céu animado — foi
                        // removido com o "Fundo do destaque" em 2026-12-10.)
                        @Composable
                        fun screenAnimated() =
                            AnimatedContent(
                                targetState = screen,
                                // Opaque backing for pushed screens: the persistent
                                // TabHost keeps the tabs composed underneath, and
                                // the pushed screens have transparent roots —
                                // without this, the tab content (Início, incl. the
                                // "Olá, tempo" welcome) bleeds through the
                                // locations/settings screens. Tab screens
                                // (MAIN/METRIC) render an empty box here and must
                                // stay transparent so the host shows. The Settings
                                // stack is the exception: with the effect on, the
                                // animated sky above the tabs is its backing, so it
                                // stays transparent too; with the effect off it
                                // keeps the opaque backing. The Locations
                                // screen is the same exception (13.8.114,
                                // correction 2): with the effect on, its own
                                // sky slot above is the backing.
                                // Not the liquid glass: the toggle defaults to off
                                // and is correctly gated (see liquidGlassActive) —
                                // the bleed is the live tabs underneath, not glass.
                                // The backing itself is the fading layer
                                // composed just below this AnimatedContent
                                // (see backingAlpha) — not a modifier here,
                                // or it would switch with the target screen
                                // and ghost on exit.
                                // Over a pushed metric detail the pill and
                                // search button float over the DETAIL, so
                                // the detail records into tabBackdrop for
                                // their content blur (the TabHost recording
                                // is off then — see there; one recorder at
                                // a time, and the pill is a sibling of both,
                                // so it never records itself). Every other
                                // pushed screen hides the pill, so recording
                                // it would be a wasted full-screen pass.
                                modifier = Modifier.fillMaxSize().then(
                                    if (frostActive && screen == Screen.METRIC && stack.size > 1 && showNav)
                                        Modifier.layerBackdrop(tabBackdrop)
                                    else Modifier,
                                ),
                                transitionSpec = {
                                    when {
                                        // Tab switch: both contents here are
                                        // empty boxes (the TabHost cross-fades
                                        // the tabs themselves) — animating
                                        // them only kept two empty layers
                                        // alive for 450 ms. A pushed METRIC
                                        // detail is not a tab switch
                                        // (lastNavWasTabSwitch) and keeps
                                        // its fade below.
                                        // From a pushed detail to a tab via
                                        // the pill: the detail fades out
                                        // over the target tab, which the
                                        // TabHost already shows opaque
                                        // (instant) — no cut, no Início
                                        // flash through the cross-fade.
                                        lastNavWasTabSwitch && tabSwitchFromPushed && targetState.tab ->
                                            EnterTransition.None togetherWith fadeOut(effects)
                                        initialState.tab && targetState.tab && lastNavWasTabSwitch ->
                                            EnterTransition.None togetherWith ExitTransition.None
                                        initialState.tab && targetState.tab -> fadeIn(animationSpec = slowTabEffects) togetherWith fadeOut(animationSpec = slowTabEffects)
                                        // Direction is explicit (set by
                                        // push/pop/tab/centerChart), not
                                        // inferred from stack membership.
                                        // Chart entry/exit: fade only, no
                                        // spatial spring or scale — the
                                        // chart moves directly, never
                                        // elastically (the user,
                                        // 2026-12-13).
                                        targetState == Screen.SKYCHART || initialState == Screen.SKYCHART ->
                                            fadeIn(effects) togetherWith fadeOut(effects)
                                        navForward ->
                                            (slideInHorizontally(animationSpec = spatial) { it / 3 } + fadeIn(effects)) togetherWith
                                                (scaleOut(spatialScale, targetScale = 0.94f) + fadeOut(effects))
                                        else -> (scaleIn(animationSpec = spatialScale, initialScale = 0.94f) + fadeIn(effects)) togetherWith
                                            (slideOutHorizontally(animationSpec = spatial) { it / 3 } + fadeOut(effects))
                                    }
                                },
                                label = "app-screen",
                            ) { current ->
                                when (current) {
                                    // The welcome: first screen, once. Finishing
                                    // marks it seen (persisted) and goes home.
                                    Screen.WELCOME -> WelcomeScreen(
                                        onFinish = {
                                            vm.updateSettings { it.copy(welcomeSeen = true) }
                                            tab(Screen.MAIN)
                                        },
                                    )
                                    // The tabs live in the TabHost above, not here:
                                    // AnimatedContent only cross-fades between two
                                    // empty contents on a tab switch, while the host
                                    // cross-fades the tabs themselves.
                                    Screen.MAIN -> Box(Modifier.fillMaxSize()) { }
                                    Screen.MAP -> MapBranch(state, settings, context, vm, ::tab)
                                    Screen.ALERTS -> AlertsScreen(
                                        settings = settings, place = state.activePlace,
                                        warnings = warnings, zone = state.forecast?.zone,
                                        onOpenAlert = openAlert, onOpenWarnings = { push(Screen.WARNINGS) },
                                        onBack = { if (stack.size > 1) pop() else tab(Screen.MAIN) },
                                    )
                                    Screen.ALERT_DETAIL -> AlertDetailScreen(
                                        type = alertType, settings = settings,
                                        places = state.places, currentPlace = state.currentPlace,
                                        onBack = ::pop,
                                    )
                                    Screen.WARNINGS -> WarningsBranch(state, warnings, warningMap, activeKey, settings, ::pop) { push(Screen.ALERTS) }
                                    Screen.LOCATIONS -> LocationsBranch(state, search, vm, requestLocation, ::pop)
                                    Screen.DAY -> DayBranch(state, settings, dayIndex, { dayIndex = it }, ::pop)
                                    // DZ (2026-12-10): o detalhe de métrica empurrado
                                    // (herói / cartão da Início / widget: metric = m +
                                    // push METRIC) não era renderizado em lado nenhum —
                                    // este ramo era uma caixa vazia e o TabHost só
                                    // mostra a aba por baixo (Início), por isso o toque
                                    // não abria nada. Com a pilha > 1 o detalhe abre
                                    // aqui, por cima da aba; com a pilha = 1 (troca de
                                    // aba Umbral/Lume) continua vazio e a aba renderiza.
                                    // Sem o fundo opaco quando não há céu (fundo do
                                    // herói desligado), a Início transparecia por trás
                                    // do detalhe; com céu, o céu é o fundo.
                                    Screen.METRIC -> if (stack.size > 1) {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) Box(
                                            Modifier.fillMaxSize()
                                                .then(Modifier.background(MaterialTheme.colorScheme.background)),
                                        ) {
                                            MetricScreen(
                                                f, settings, metric, onBack = ::pop,
                                                showBack = true,
                                                pointerFocus = pointerFocus,
                                                onClearPointerFocus = { pointerFocus = null },
                                                listState = metricListState,
                                                onSaveNavOrder = { m, names ->
                                                    vm.updateSettings {
                                                        if (m == Metric.MOON) it.copy(navOrderMoon = names)
                                                        else it.copy(navOrderSun = names)
                                                    }
                                                },
                                                onSaveSectionOrder = { m, names ->
                                                    vm.updateSettings {
                                                        if (m == Metric.MOON) it.copy(sectionOrderMoon = names)
                                                        else it.copy(sectionOrderSun = names)
                                                    }
                                                },
                                            )
                                        }
                                    } else Box(Modifier.fillMaxSize()) { }
                                    Screen.SKYCHART -> {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) SkyChartScreen(
                                            forecast = f, onBack = ::pop,
                                            onGoHome = { tab(Screen.MAIN) },
                                            onReturnToSearch = { pop() },
                                            onReturnToMessier = { pop() },
                                            onOpenPointer = onOpenPointer,
                                            onOpenSearch = { push(Screen.SEARCH) },
                                            onOpenAr = { push(Screen.SKYAR) },
                                            focus = chartFocus,
                                            onFocusConsumed = { chartFocus = null },
                                            soundMuted = soundMuted,
                                            onToggleMute = { soundMuted = !soundMuted },
                                        )
                                    }
                                    Screen.SKYAR -> {
                                        // Augmented reality: opens on top of the
                                        // chart; back returns to the chart. A tap
                                        // on an object opens its details OVER the
                                        // camera (the chart's DetailView, without
                                        // duplicating it). The ambient music
                                        // follows the existing rules: it plays on
                                        // the chart, in search and here too —
                                        // entering AR does not stop the music.
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) SkyArScreen(
                                            forecast = f, onBack = ::pop,
                                        )
                                    }
                                    Screen.EVENTS -> {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) EventsScreen(forecast = f, onBack = ::pop)
                                    }
                                    Screen.DIARY -> {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) DiaryScreen(forecast = f, onBack = ::pop)
                                    }
                                    Screen.MESSIER -> {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) MessierScreen(
                                            forecast = f, onBack = ::pop, onCenterChart = onCenterChartFromMessier,
                                            listState = messierListState,
                                            query = messierQuery,
                                            onQueryChange = { messierQuery = it },
                                            filter = messierFilter,
                                            onFilterChange = { messierFilter = it },
                                        )
                                    }
                                    // P4 (2026-12-10): sem previsão (a carregar) a busca
                                    // mostra o indicador em vez de voltar logo — a
                                    // pílula de busca está visível com lugar
                                    // escolhido mas previsão ainda nula, por isso
                                    // o toque antes era um beco sem saída (o ecrã
                                    // empurrado voltava logo). Igual ao GL-1 nas
                                    // abas; voltar continua disponível.
                                    Screen.SEARCH -> {
                                        val f = state.forecast
                                        if (f != null) ObjectSearchScreen(
                                            forecast = f, onBack = ::pop, onOpenPointer = onOpenPointer,
                                            onOpenChart = { push(Screen.SKYCHART) },
                                            onCenterChart = onCenterChartFromSearch,
                                        )
                                        else ForecastMissing(state) { vm.refresh() }
                                    }
                                    Screen.FOV -> {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) FovScreen(forecast = f, onBack = ::pop)
                                    }
                                    Screen.ASTROCALC -> {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) AstroCalcScreen(forecast = f, onBack = ::pop, initialTargetIdx = astroCalcTargetIdx)
                                    }
                                    Screen.ISSMAP -> {
                                        val f = state.forecast
                                        LaunchedEffect(f) { if (f == null) pop() }
                                        if (f != null) IssMapScreen(forecast = f, onBack = ::pop)
                                    }
                                    Screen.SETTINGS -> SettingsBranch(settings, updateUi, vm, ::pop, ::push, ::tab)
                                    Screen.APPEARANCE -> AppearanceScreen(
                                        settings, vm::updateSettings, onBack = ::pop,
                                    )
                                    Screen.LAYOUT -> LayoutScreen(
                                        settings, vm::updateSettings, onBack = ::pop,
                                        initialSection = layoutSection,
                                        startOrganizing = layoutOrganizing,
                                    )
                                    Screen.UNITS -> UnitsScreen(
                                        settings, vm::updateSettings, onBack = ::pop,
                                    )
                                    Screen.WIDGETS -> WidgetsScreen(onBack = ::pop)
                                    Screen.STATS -> StatsScreen(settings, onBack = ::pop)
                                    // Back is just back: changing the model or the
                                    // local correction already refreshes through
                                    // updateSettings, so refreshing again on the
                                    // way out only refetched unchanged data.
                                    Screen.DATA -> DataScreen(
                                        settings, vm::updateSettings, onBack = ::pop,
                                    )
                                }
                            }
                        if (backingDrawn) {
                            Box(
                                Modifier.fillMaxSize()
                                    .graphicsLayer { alpha = backingAlpha.value }
                                    .background(MaterialTheme.colorScheme.background),
                            )
                        }
                        screenAnimated()
                    } // nested provider: frost backdrop + translucency level
                }
                // Glass mode: the pill lives outside the provider above,
                // so it gets its own.
                // The pill's selection follows what is on screen: a pushed
                // Moon/Sun detail (hero/card tap over Início) selects
                // Umbral/Lume, not Início — the detail IS that metric.
                // Other pushed metrics keep the underlying tab selected,
                // and the TabHost underneath never moves either way.
                val pillSelectedTab = if (screen == Screen.METRIC && stack.size > 1) {
                    when (metric) {
                        Metric.MOON -> TabKey.UMBRAL
                        Metric.SUN -> TabKey.LUME
                        else -> currentTab
                    }
                } else currentTab
                // Fundo ligado: the pill/search also blur the recorded
                // full-screen sky (current on every tab, recorded
                // behind the TabHost) under the tab content — the tab
                // recording alone is transparent where no card sits,
                // so the pill blurred transparency. Fundo desligado
                // the sky backdrop stays out: there it is the
                // recording starfield, and the tab recording already
                // paints the theme background. skyReady too: before
                // the shared one-frame wait ends nothing has recorded
                // the sky yet, and the pill blurred an empty backdrop.
                // Tab itself only (stack.size == 1): over a pushed
                // metric detail the recorded detail content is the
                // pill's source (its root is opaque, so a sky pass
                // under it would be invisible extra blur).
                val pillSkyBackdrop = if (frostActive && settings.backgroundImages && skyReady && !redNight && !blackout && screen.tab && stack.size == 1) frostBackdrop else null
                PillNavSection(settings, showNav, screen, metric, ::tab, ::push, { metric = it; tab(Screen.METRIC) }, frostActive, glassActive, tabBackdrop, pillSkyBackdrop, pillSelectedTab, weatherHaptics)
                RedNightOverlay()
            }
        appBox()
    }
}
/**
 * Circular search button beside the floating pill (Google Photos-style):
 * same glass as the pill — translucent surface + light edge when the
 * effect is on, exactly the pill's colours when off — opening the same
 * "Buscar no céu" as the chart's search button (no new search).
 * 20% smaller than the pill bar's height — 48 dp against its 60 dp — still
 * vertically centred with the pill (the Row aligns it). The icon stays
 * 24 dp.
 */
@Composable
private fun PillSearchButton(onClick: () -> Unit) {
    val glass = liquidGlassActive()
    // Frosted like the pill: it blurs the tab content scrolling
    // under it (which already contains the hero sky/starfield as
    // shown) — never the separately recorded sky layer, which goes
    // stale on tabs where nothing re-records it. The
    // content pass uses a wider blur radius (~2x) so it samples
    // beyond a single bright card / list element and does not return
    // a stray white disc at the bottom of the button (the build 17
    // disc). Transparent while frosted, or the fill would paint over
    // the blur; the drop shadow moves outside the blur modifier
    // while frosted, or the blur layer would clip it away — same as
    // the pill. The small ball inside the circle, at the bottom, is
    // left untouched.
    val contentBackdrop = LocalTabBackdrop.current
    val frosted = frostedAppliedWithContent(contentBackdrop)
    // Sem ripple nem contorno ao apertar, como os botões da pílula ao
    // lado: o botão faz parte da mesma barra. O Surface(onClick) desta
    // versão do Material3 não aceita indication, por isso é uma Box
    // com o mesmo preenchimento, borda, sombra e desfoque, e um
    // clickable sem indicação.
    Box(
        modifier = Modifier
            .size(PillSearchDiameter)
            // Same spring family as the pill beside it, scaled for
            // the small circle: 13% give on press, elastic settle
            // with a visible overshoot on release. Layer scale only,
            // so the button never shifts the pill's layout.
            .touchPhysics(
                androidx.compose.foundation.shape.CircleShape,
                pressedScale = 0.87f,
                pressDamping = 0.75f,
                pressStiffness = 600f,
                releaseDamping = 0.42f,
                releaseStiffness = 260f,
            )
            .frostedGlassWithContent(androidx.compose.foundation.shape.CircleShape, frostSurfaceTint(overContent = true), contentBackdrop, blurRadius(LocalBlurLevel.current) * 2)
            .shadow(8.dp, androidx.compose.foundation.shape.CircleShape)
            .background(
                // Same opacity floor as the pill beside it (the user,
                // 2026-12-13: text behind showed through and confused
                // the magnifier): never below readable over content.
                if (frosted) Color.Transparent else if (glass) {
glassSurfaceColor(overContent = true)
                } else MaterialTheme.colorScheme.surfaceContainerHigh,
                androidx.compose.foundation.shape.CircleShape,
            )
            .then(if (glass) Modifier.border(glassBorderStroke(), androidx.compose.foundation.shape.CircleShape) else Modifier)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(
                interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // The glass sheen covers the whole 51 dp button, like the
        // pill beside it. It used to sit in a box wrapping the icon,
        // so matchParentSize sized it to the 24 dp icon and its
        // clipped edge read as a second, smaller ball behind the
        // magnifier.
        if (glass) Box(Modifier.matchParentSize().background(glassSpecularBrush(), androidx.compose.foundation.shape.CircleShape))
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
            Icon(Icons.Rounded.Search, stringResource(R.string.a5search_title), Modifier.size(24.dp))
        }
    }
}

/** The floating pill and search button, with their own glass provider. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.PillNavSection(
    settings: Settings,
    showNav: Boolean,
    screen: Screen,
    metric: Metric,
    tab: (Screen) -> Unit,
    push: (Screen) -> Unit,
    onSelectMetric: (Metric) -> Unit,
    frostActive: Boolean,
    glassActive: Boolean,
    tabBackdrop: LayerBackdrop,
    skyBackdrop: LayerBackdrop?,
    selectedTab: TabKey?,
    weatherHaptics: dev.aetheria.ui.effects.WeatherHaptics,
) =
    // Glass mode: the pill lives outside the provider above,
    // so it gets its own.
    CompositionLocalProvider(
        LocalLiquidGlass provides (settings.glassMode != GlassMode.STANDARD),
        LocalGlassActive provides glassActive,
        LocalGlassMode provides settings.glassMode,
        LocalHapticsEnabled provides settings.haptics,
        LocalWeatherHaptics provides weatherHaptics,
        // The pill and the search button blur the tab content
        // recorded by the TabHost, plus — fundo ligado only — the
        // recorded full-screen sky under it (see the call site: that
        // sky is current on every tab; the old 620 dp hero recording
        // went stale on Umbral/Lume and is never handed over).
        LocalFrostBackdrop provides skyBackdrop,
        // Tab-content backdrop for the pill: recorded by the TabHost
        // while a blur mode is on. Null when the pill is hidden or
        // the mode does not blur, so the pill then keeps the plain
        // translucent/opaque fill of the chosen mode.
        LocalTabBackdrop provides if (frostActive && screen.tab && showNav) tabBackdrop else null,
        // Translucency level for the pill (13.8.114, M5 2026-12-10):
        // the pill floats over every tab, so it follows the level
        // on all three — not only over Início.
        LocalGlassAlphaScale provides translucencyScale(settings.translucencyLevel),
        // Raw intensity level for the pill (13.8.114, M5 2026-12-10):
        // same scope — its frost follows the level on every tab.
        LocalGlassLevel provides settings.translucencyLevel,
        LocalBlurLevel provides settings.blurLevel,
        LocalCardRounding provides settings.cardRounding,
    ) {
        AnimatedVisibility(
            visible = showNav,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = PillNavBottomMargin),
            enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it * 2 } + fadeIn(),
            exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it * 2 } + fadeOut(),
        ) {
            // Search button beside the pill (Google
            // Photos-style): a 48 dp circle (20% under the bar's 60 dp), same
            // glass as the pill, opening the same "Buscar no
            // céu" as the chart's search button. The Row is
            // centred as a whole, so pill + button stay
            // centred together on screen.
            PillNavRow(selectedTab, tab, onSelectMetric, push)
        }
    }

/** The pill row: the three tab items and the search button. */
@Composable
private fun PillNavRow(
    selectedTab: TabKey?,
    tab: (Screen) -> Unit,
    onSelectMetric: (Metric) -> Unit,
    push: (Screen) -> Unit,
) =
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The selected item is [selectedTab]: the underlying tab,
        // except a pushed Moon/Sun detail, which selects Umbral/Lume
        // (see the call site) — showing Início selected over the Moon
        // detail read as the wrong place. The underlying tab itself
        // only changes on a pill tap or a `tab()` navigation.
        PillNav(
            listOf(
                PillNavItem(stringResource(R.string.a3nav_home), Icons.Rounded.Home, selectedTab == TabKey.MAIN) { tab(Screen.MAIN) },
                PillNavItem(stringResource(R.string.m_metric_moon), Icons.Rounded.DarkMode, selectedTab == TabKey.UMBRAL) { onSelectMetric(Metric.MOON) },
                PillNavItem(stringResource(R.string.m_metric_sun), Icons.Rounded.WbSunny, selectedTab == TabKey.LUME) { onSelectMetric(Metric.SUN) },
            ),
        )
        PillSearchButton { push(Screen.SEARCH) }
    }


@Composable
private fun ForecastMissing(state: UiState, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        if (state.loading || state.error == null) {
            // Paused in a hidden/covered tab (infinite animation).
            if (LocalContentActive.current) LoadingIndicator(Modifier.size(96.dp))
            else Spacer(Modifier.size(96.dp))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(state.error, style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onRetry, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.m_try_again)) }
            }
        }
    }
}

/**
 * Persistent tab host — the root cause of the old tab-switch cost.
 *
 * Before, every tab switch went through `AnimatedContent`, which DISPOSES
 * the previous tab's composition: switching tabs rebuilt the whole screen
 * from scratch (all sections, all `remember`/`produceState`, the full
 * LazyColumn) during the fade animation. Now each tab is composed once,
 * on its first visit, and kept alive underneath: a switch only
 * cross-fades the tabs' alpha, composing nothing new. The heavy
 * computations are also memoised, so even the first visit after a
 * forecast refresh stays cheap.
 *
 * A tab that is not visible is still laid out at full size (so its
 * LazyColumn items — and their `remember` state — stay composed) but
 * fully transparent and swallowing all touches, so no hidden button can
 * be tapped. The visible tab renders last, on top, and cross-fades in
 * with the same effects spec the old tab transition used.
 */
@Composable
private fun TabHost(
    currentTab: TabKey?,
    visitedTabs: Set<TabKey>,
    modifier: Modifier = Modifier,
    covered: Boolean = false,
    instant: Boolean = false,
    // Each tab receives its slot's animating state (see TabSlot):
    // true while visible and throughout the cross-fade out.
    main: @Composable (Boolean) -> Unit,
    umbral: @Composable (Boolean) -> Unit,
    lume: @Composable (Boolean) -> Unit,
) {
    // The visible tab renders last (on top); the hidden ones underneath.
    val ordered = listOf(TabKey.MAIN, TabKey.UMBRAL, TabKey.LUME).sortedBy { it == currentTab }
    Box(modifier.fillMaxSize()) {
        for (key in ordered) {
            if (key !in visitedTabs) continue
            key(key) {
                TabSlot(visible = key == currentTab, covered = covered, instant = instant) { animating ->
                    when (key) {
                        TabKey.MAIN -> main(animating)
                        TabKey.UMBRAL -> umbral(animating)
                        TabKey.LUME -> lume(animating)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabSlot(visible: Boolean, covered: Boolean, instant: Boolean, content: @Composable (Boolean) -> Unit) {
    // Tab switches fade slower: the default effects spec was too quick
    // and the switch felt hurried, like the pill sliding. 450 ms with
    // FastOutSlowInEasing: calm, unhurried. From a pushed detail via
    // the pill (instant) the target tab snaps opaque under the fading
    // detail instead of cross-fading through the tab underneath.
    val alpha = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (instant) snap() else tween<Float>(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "tabFade",
    )
    // Drawing under a pushed screen stops once its enter transition
    // is over (semantics/touches stop at once below): the covered
    // tab kept drawing every frame — lists, sky, images — under an
    // opaque screen. Composition stays alive, so returning is still
    // instant; only the drawing is cut, and it resumes the moment
    // the cover lifts, under the exit transition.
    var drawCovered by remember { mutableStateOf(false) }
    LaunchedEffect(covered) {
        if (covered) {
            delay(700)
            drawCovered = true
        } else {
            drawCovered = false
        }
    }
    val interactive = visible && !covered
    // Animating is separate from interactive: touches and semantics
    // stop the moment the tab stops being current, but its infinite
    // animations (sky, mini chart, icons, loading) keep running until
    // the cross-fade alpha reaches 0 — tying them to `interactive`
    // froze the outgoing tab mid-fade, a still picture dissolving
    // under the incoming one. Covered by a pushed screen still pauses
    // at once, as before. The derived boolean flips only when the
    // fade ends (reading alpha in composition would recompose the
    // whole tab on every fade frame), so the extra animation cost is
    // bounded by the 450 ms fade both tabs already draw through.
    val stillDrawn by remember(alpha) { derivedStateOf { alpha.value > 0f } }
    val animating = !covered && (visible || stillDrawn)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha.value }
            // A hidden tab (alpha 0) draws nothing — without the gate,
            // the invisible tab's content (mini chart, lists, images)
            // kept issuing draw commands every frame, and during the
            // cross-fade both full tabs drew at once over the animated
            // sky. The composition stays alive (that is what makes
            // returning to a tab instant, with nothing recalculated),
            // only the drawing is cut when there is nothing to see —
            // visually identical (alpha 0 was already invisible). During
            // the fade both draw, as a cross-fade requires; after it,
            // only the visible one. Same cut under a pushed screen,
            // once covered (drawCovered above).
            .drawWithContent { if (alpha.value > 0f && !drawCovered) drawContent() }
            // A hidden or covered tab must also leave the semantics
            // tree: touches were already swallowed below, but TalkBack
            // could still walk (and activate) its controls — under a
            // pushed screen the current tab was fully alive in the
            // tree.
            .then(if (interactive) Modifier else Modifier.clearAndSetSemantics { })
            .then(
                if (interactive) Modifier
                else Modifier.pointerInput(Unit) {
                    // Hidden/covered tab: swallow every touch so
                    // nothing under the visible screen can be tapped
                    // through its transparent areas.
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        }
                    }
                },
            ),
    ) {
        // Infinite animations pause in hidden/covered tabs — but only
        // once the cross-fade out has finished (animating above).
        CompositionLocalProvider(LocalContentActive provides animating) {
            content(animating)
        }
    }
}
