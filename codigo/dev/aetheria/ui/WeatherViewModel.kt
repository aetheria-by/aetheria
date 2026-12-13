package dev.aetheria.ui

import android.app.Application
import android.content.pm.PackageInstaller
import kotlinx.coroutines.flow.MutableStateFlow
import dev.aetheria.L
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow
import dev.aetheria.R
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.asStateFlow
import dev.aetheria.data.Forecast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import dev.aetheria.data.ForecastRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import dev.aetheria.data.LocationProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import dev.aetheria.data.Place
import dev.aetheria.data.Prefs
import dev.aetheria.data.RemoteNotice
import dev.aetheria.data.RemoteNotices
import dev.aetheria.data.Settings
import dev.aetheria.data.Stats
import dev.aetheria.data.Updater
import dev.aetheria.data.WeatherApi
import dev.aetheria.ui.components.Metric
import dev.aetheria.widget.WidgetUpdater
import kotlin.coroutines.coroutineContext

/** Everything the home screen needs: places, the selected place, the forecast and load state. */
data class UiState(val places: List<Place> = emptyList(),
    /** "current", a place key, or null when the user hasn't picked anything yet. */
    val selection: String? = null, val currentPlace: Place? = null,
    val forecast: Forecast? = null, val forecastKey: String? = null,
    val loading: Boolean = false, val error: String? = null,
    val needsPermission: Boolean = false,
) {
    companion object { const val CURRENT = "current" }

    val usingCurrent: Boolean get() = selection == CURRENT

    val activePlace: Place?
        get() = if (usingCurrent) currentPlace else places.firstOrNull { it.key == selection }
}

/**
 * Where a widget or notification tap should land. [open] is one of
 * "alerts", "map", "warnings", "wardrobe", "metric:X" or "day:N".
 * An unknown target is dropped by [WeatherViewModel.openFromNotification]
 * and never reaches [open] as a plain target.
 */
data class WidgetNav(val metric: Metric?, val day: Int, val open: String? = null)

/** State of the in-app update check / download, shown by [UpdateDialog]. */
data class UpdateUi(
    val release: dev.aetheria.data.Release? = null, val checking: Boolean = false,
    /** Download progress 0..1 while an update is being fetched; -1f when the total size is unknown (indeterminate). */
    val progress: Float? = null, val message: String? = null,
    val dismissed: Boolean = false,
)

/** State of the place search box on the locations screen. */
data class SearchState(
    val query: String = "",
    val results: List<Place> = emptyList(),
    val searching: Boolean = false,
    val error: String? = null,
)

/** The app's view model: settings, forecast, places, search and updates. */
class WeatherViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs: Prefs = Prefs(app)

    /** The settings flow, read straight from the preferences. */
    val settings = prefs.settings

    private var refreshJob: Job? = null

    /** The forecast state the home screen observes. */
    private val _state = MutableStateFlow(UiState(prefs.places, prefs.selection, prefs.currentPlace))
    val state = _state.asStateFlow()

    /** The place search state. */
    private val _search = MutableStateFlow(SearchState())
    val search = _search.asStateFlow()

    /** A pending widget / notification deep link. */
    private val _nav = MutableStateFlow<WidgetNav?>(null)
    val nav = _nav.asStateFlow()

    /** The in-app update state. */
    private val _update = MutableStateFlow(UpdateUi())
    val update = _update.asStateFlow()

    /** The active remote notice, if any (fetched on launch; dormant while no notices.json is published). */
    private val _notice = MutableStateFlow<RemoteNotice?>(null)
    val notice = _notice.asStateFlow()

    init {
        // A saved selection whose place is gone (a malformed entry
        // dropped on load, or a wiped places list) must not leave the
        // home screen on an error state whose retry does nothing: with
        // no place to fetch for, the refresh is a no-op. Clear it so
        // the first-launch welcome shows instead, with both ways to
        // pick a place.
        repairStaleSelection()
        showCached()
        refreshIfSelected()
        maybeCheckForUpdate()
        checkNotices()
        observeInstallStatus()
    }

    /** Clears a selection that points at no saved place. */
    private fun repairStaleSelection() {
        val current = _state.value
        if (current.selection != null && current.selection != UiState.CURRENT && current.activePlace == null) {
            prefs.selection = null
            _state.update { it.copy(selection = null) }
        }
    }

    /** Refreshes at launch when a place is already selected. */
    private fun refreshIfSelected() {
        if (_state.value.selection != null) refresh()
    }

    /** Checks for an update at launch, every launch (when auto-update
     *  is on). It used to run only when the last check was over 6 h
     *  old — so a release published less than 6 h after the previous
     *  check was never offered until the throttle expired, and the
     *  user had to tap "check for updates" by hand. Checking on every
     *  launch is one lightweight API call and is what "check
     *  automatically when the app opens" means. */
    private fun maybeCheckForUpdate() {
        if (settings.value.autoUpdate) checkForUpdate(manual = false)
    }

    // -- updates ------------------------------------------------------------

    private var updateCheckJob: Job? = null

    fun checkForUpdate(manual: Boolean = true) {
        // The job guard closes the TOCTOU in the flag read below: two quick
        // calls (automatic at launch + a manual tap) used to both pass and
        // fire two API calls. The job is set synchronously, on this thread.
        if (_update.value.checking || _update.value.progress != null || updateCheckJob?.isActive == true) {
            return
        }
        updateCheckJob = viewModelScope.launch { doUpdateCheck(manual) }
    }

    /** Runs one update check, applying its result or its failure. */
    private suspend fun doUpdateCheck(manual: Boolean) {
        val self = coroutineContext[Job]
        // No dismissed reset here: a failed re-check must not resurrect a
        // dialog the user already dismissed (see onCheckFailed). Only a
        // fresh offer re-arms it (see onCheckResult).
        _update.update { it.copy(checking = true, message = null) }
        try {
            // A null release is a successful check with no update, not a
            // failure: it must reach onCheckResult(null) so the previous
            // offer is cleared instead of staying on offer forever. Only
            // a thrown check is a failure (previous offer survives it).
            val release = try {
                Updater.check()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                onCheckFailed(e, manual)
                return
            }
            onCheckResult(release)
        } finally {
            // A cancelled check must not leave the dialog spinning; only this
            // job may clear the flag, so a newer check is never reset by an old one.
            if (updateCheckJob == self) _update.update { it.copy(checking = false) }
        }
    }

    /**
     * Applies a failed update check: the message, only on a manual check.
     * A failure proves nothing about the last known release, so the previous
     * offer and its dismissal survive it — a failed re-check must not
     * resurrect a dialog the user already dismissed.
     */
    private fun onCheckFailed(e: Throwable, manual: Boolean) =
        _update.update {
            it.copy(checking = false, message = if (manual) checkFailedMessage(e) else null)
        }

    /** The failure message: rate-limiting gets its own, distinct from a generic failure. */
    private fun checkFailedMessage(e: Throwable): String =
        if (e is Updater.GithubHttpException && e.rateLimited) L.s(R.string.d_update_http_error, e.status)
        else L.s(R.string.m_update_check_failed)

    /** Applies a finished update check: the release, if any, and its message. */
    private fun onCheckResult(release: dev.aetheria.data.Release?) =
        _update.update {
            it.copy(
                checking = false,
                release = release,
                // Only a fresh offer re-arms the dialog; a check with no
                // news leaves a previous dismissal alone.
                dismissed = if (release != null) false else it.dismissed,
                message = if (release == null) L.s(R.string.m_update_latest, Updater.currentVersion)
                else L.s(R.string.m_update_available, release.version),
            )
        }

    fun installUpdate() {
        if (_update.value.progress != null) return
        val release = _update.value.release ?: return
        val app = getApplication<Application>()
        if (!Updater.canInstall(app)) return askInstallPermission(app)
        // Set the flag synchronously: two quick taps must not start two downloads.
        _update.update { it.copy(progress = 0f, message = null) }
        viewModelScope.launch { doInstall(app, release) }
    }

    /** Points the user at the install-permission setting and says so in the dialog. */
    private fun askInstallPermission(app: Application) {
        _update.update { it.copy(message = L.s(R.string.m_update_allow_install)) }
        Updater.openInstallPermissionSettings(app)
    }

    /** Downloads the release APK and hands it to the installer. */
    private suspend fun doInstall(app: Application, release: dev.aetheria.data.Release) {
        _update.update { it.copy(progress = 0f, message = null) }
        // Progress arrives per 64 KB chunk (~285 emissions for an 18 MB
        // APK), each recomposing the root that collects the update state.
        // Whole-percent steps are all the dialog can show anyway.
        var lastPercent = -2
        val apk = runCatching {
            Updater.download(app, release) { p ->
                val percent = if (p < 0f) -1 else (p * 100).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    _update.update { it.copy(progress = p) }
                }
            }
        }
            .onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e else onInstallFailed(e, release) }
            .getOrNull() ?: return
        // The install itself can throw (bad session, unreadable APK, no
        // permission) — it belongs in the same runCatching as the download,
        // not outside it where it would crash the app on "Update".
        runCatching { Updater.install(app, apk) }
            .onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e else onInstallFailed(e, release) }
            .getOrNull() ?: return
        _update.update { it.copy(progress = null, message = L.s(R.string.m_update_installing, release.version)) }
    }

    /** Clears the "installing" state when the installer reports back: the commit is async, so a failed install only surfaces here (see Updater.InstallReceiver). */
    private fun observeInstallStatus() =
        viewModelScope.launch {
            Updater.installStatus.collect { status ->
                when (status) {
                    PackageInstaller.STATUS_SUCCESS ->
                        // The offer is gone once installed: without this,
                        // a process that survives the install keeps
                        // offering (and re-downloading) the version it
                        // already has.
                        _update.update { it.copy(progress = null, message = null, release = null) }
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> Unit
                    // Every other status is a failure (STATUS_FAILURE and
                    // its ABORTED/BLOCKED/CONFLICT/INCOMPATIBLE/INVALID/
                    // STORAGE variants): handling only STATUS_FAILURE left
                    // the dialog on "installing" forever for the rest.
                    else ->
                        _update.update { it.copy(progress = null, message = L.s(R.string.m_update_failed, L.s(R.string.m_unknown_error))) }
                }
            }
        }

    /** Applies a failed update download: the failure message. */
    private fun onInstallFailed(e: Throwable, release: dev.aetheria.data.Release) =
        _update.update {
            it.copy(progress = null, message = L.s(R.string.m_update_failed, e.message ?: L.s(R.string.m_unknown_error)))
        }

    /** Hides the update dialog without installing. */
    fun dismissUpdate() = _update.update { it.copy(dismissed = true) }

    // -- remote notices -----------------------------------------------------

    /** Fetches the notices file and shows the first one this build hasn't dismissed. Runs on every launch, like the update check — but it is not gated on the auto-update setting: a notice is information, not an update. Any failure (no file, no network) just means no notice. */
    fun checkNotices() {
        viewModelScope.launch {
            val active = RemoteNotices.fetch()
                .firstOrNull { it.id !in prefs.dismissedNotices() }
            _notice.value = active
        }
    }

    /** Dismisses the current notice for good (its id is recorded, so it never shows again). */
    fun dismissNotice() {
        _notice.value?.let { prefs.dismissNotice(it.id) }
        _notice.value = null
    }

    // -- settings -----------------------------------------------------------

    fun updateSettings(t: (Settings) -> Settings) {
        val old = settings.value
        prefs.updateSettings(t)
        val after = settings.value
        if (after.forecastModel != old.forecastModel || after.localCorrection != old.localCorrection) {
            ForecastRepo.clearMemory()
            refresh()
            // The data itself changed: re-render the widgets from the cache
            // now (doRefresh syncs them again once the fresh data lands).
            syncWidgets()
        } else if (affectsWidgets(old, after)) {
            syncWidgets()
        }
        // Any other change (haptics, animations, card order, glass, …)
        // leaves the widgets untouched — syncing them on every toggle was
        // pure overhead.
    }

    /** True when the change reaches something the widgets render from: appearance or units. */
    // EB (2026-12-10): "dailyDays" removido daqui junto com o campo —
    // nenhum widget lia o valor, só a comparação existia.
    // Restrito ao que os widgets realmente leem: OLED (paleta),
    // fontEdges (números desenhados) e unidades/24h (Fmt). Tema, fonte
    // de cor, paleta e estilo de fonte não chegam aos widgets — a paleta
    // segue o wallpaper/sistema e o texto Glance não usa a fonte do app
    // — sincronizar por eles era recompor todos os widgets à toa.
    private fun affectsWidgets(old: Settings, new: Settings): Boolean =
        old.oled != new.oled || old.fontEdges != new.fontEdges ||
            old.tempUnit != new.tempUnit || old.windUnit != new.windUnit ||
            old.precipUnit != new.precipUnit || old.pressureUnit != new.pressureUnit ||
            old.distanceUnit != new.distanceUnit || old.use24h != new.use24h

    private fun syncWidgets() =
        viewModelScope.launch { runCatching { WidgetUpdater.updateAll(getApplication()) } }

    // -- deep links from widgets and notifications --------------------------

    /** Switch to a widget's place, then jump to the detail it was tapped on. */
    fun openFromWidget(placeKey: String?, metric: String?, day: Int) {
        switchToPlace(placeKey)
        val found = metric?.let { name -> Metric.entries.firstOrNull { it.name == name } }
        if (found != null || day >= 0) _nav.value = WidgetNav(found, day)
    }

    fun consumeNav() {
        _nav.value = null
    }

    /** Opened from a notification: same place switch, then a "metric:X" / "day:N" / plain target. Unknown targets are dropped, never passed on as "plain". */
    fun openFromNotification(open: String?, placeKey: String?) {
        switchToPlace(placeKey)
        if (open == null) return
        val metricName = open.removePrefix("metric:").takeIf { open.startsWith("metric:") }
        val metric = metricName?.let { name -> Metric.entries.firstOrNull { it.name == name } }
        val day = open.removePrefix("day:").takeIf { open.startsWith("day:") }?.toIntOrNull() ?: -1
        _nav.value = notificationNav(open, metric, day)
    }

    /** The deep link for a notification tap: metric, day, or the plain target. */
    private fun notificationNav(open: String, metric: Metric?, day: Int) =
        // Only a known plain target passes through: an unparsable
        // "metric:DESCONHECIDO" or "day:abc" used to be forwarded as a plain
        // target and silently ignored downstream — now it is dropped here.
        WidgetNav(metric, day, open.takeIf { metric == null && day < 0 && open in KNOWN_NOTIFICATION_TARGETS })

    companion object {
        /** Plain targets a notification tap may open; anything else is dropped, never passed on as "plain". */
        private val KNOWN_NOTIFICATION_TARGETS = setOf("alerts", "map", "warnings", "wardrobe")
    }

    private fun switchToPlace(placeKey: String?) {
        val current = _state.value
        if (placeKey == null || placeKey == current.selection) return
        if (placeKey == UiState.CURRENT) useCurrentLocation()
        else current.places.firstOrNull { it.key == placeKey }?.let { selectPlace(it) }
    }

    // -- forecast loading ---------------------------------------------------

    /** Records a finished refresh and kicks off its background work. */
    private fun afterRefresh(place: Place, forecast: Forecast) {
        val app = getApplication<Application>()
        ForecastRepo.remember(place, forecast)
        afterRefreshBackground(app, place, forecast)
    }

    /** The background work after a refresh: warnings and post-refresh hooks. */
    private fun afterRefreshBackground(app: Application, place: Place, forecast: Forecast) =
        viewModelScope.launch {
            // Stats writes preferences (JSON sets): off the main thread,
            // with the rest of the post-refresh work.
            runCatching { Stats.record(app, place, forecast) }
            runCatching { dev.aetheria.alerts.WarningStore.refresh(app, place) }
            runCatching { dev.aetheria.alerts.BackgroundHooks.afterRefresh(app, settings.value, forecast) }
        }

    private fun showCached() {
        val place = _state.value.activePlace
        if (place == null) return
        // DW (2026-12-10): capture the selection now — the disk read in
        // loadCached runs async, so it must only publish while this
        // selection is still active.
        val selection = _state.value.selection
        viewModelScope.launch { loadCached(place, selection) }
    }

    /** Loads the cached forecast for a place, if the state has none yet. */
    private suspend fun loadCached(place: Place, selection: String?) {
        // Warm the warnings cache off the main thread too: get() reads and
        // parses JSON from disk on a cold process.
        val cached = withContext(Dispatchers.Default) {
            dev.aetheria.alerts.WarningStore.get(getApplication(), place.key)
            ForecastRepo.parseCache(getApplication(), place)
        }
        if (cached == null) return
        // DW (2026-12-10): the disk read is async — a quick place switch
        // between showCached() and here used to publish the previous
        // place's cache under the new selection (forecast == null was the
        // only guard, and selectPlace clears it), so with the fetch then
        // failing offline the user saw the wrong place's weather. Publish
        // only while this place is still the active one; for "current" the
        // coordinates may legitimately be re-resolved by the refresh, so
        // the selection alone is the guard there.
        _state.update { current ->
            val stillActive = current.selection == selection &&
                (selection == UiState.CURRENT || current.activePlace?.key == place.key)
            if (current.forecast != null || !stillActive) current
            else current.copy(forecast = cached, forecastKey = place.key)
        }
    }

    /** Refreshes when the forecast is missing or older than 15 minutes. */
    fun refreshIfStale() {
        val forecast = _state.value.forecast
        val stale = forecast == null || System.currentTimeMillis() - forecast.fetchedAt > 15 * 60_000
        if (_state.value.selection != null && !_state.value.loading && stale) refresh()
    }

    /** Starts a fresh fetch, cancelling any refresh already running. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch { doRefresh() }
    }

    /** One refresh: resolve the place, fetch, and publish the forecast. */
    private suspend fun doRefresh() {
        val self = coroutineContext[Job]
        _state.update { it.copy(loading = true, error = null) }
        try {
            val place = resolvePlaceForRefresh() ?: return
            val forecast = runCatching { ForecastRepo.fetch(getApplication(), place) }
                .onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e else onRefreshFailed(e) }
                .getOrNull() ?: return
            _state.update { it.copy(forecast = forecast, forecastKey = place.key, loading = false, error = null) }
            syncWidgets()
            afterRefresh(place, forecast)
        } finally {
            // A cancelled refresh must not leave the spinner on — and must
            // not switch off the spinner of the refresh that replaced it.
            if (refreshJob == self) _state.update { it.copy(loading = false) }
        }
    }

    /** The place a refresh should fetch for, resolving the current location when needed. */
    private suspend fun resolvePlaceForRefresh(): Place? =
        if (_state.value.usingCurrent) resolveCurrentPlace()
        else _state.value.activePlace ?: noPlaceToRefresh()

    /** No place is selected: stop loading and report nothing to fetch. */
    private fun noPlaceToRefresh(): Place? {
        _state.update { it.copy(loading = false) }
        return null
    }

    /** Applies a failed refresh: the network error in the user's language. */
    private fun onRefreshFailed(e: Throwable) =
        _state.update {
            it.copy(
                loading = false,
                error = errorMessage(e),
            )
        }

    /** The user-facing message for a fetch failure. */
    private fun errorMessage(e: Throwable): String = when (e) {
        is java.net.UnknownHostException -> L.s(R.string.m_err_no_internet)
        is java.net.SocketTimeoutException -> L.s(R.string.m_err_timeout)
        else -> e.message ?: L.s(R.string.m_err_generic)
    }

    /** Resolves the user's current place from the location provider. */
    private suspend fun resolveCurrentPlace(): Place? {
        val app = getApplication<Application>()
        if (!LocationProvider.hasPermission(app)) return noLocationPermission(app)
        clearPermissionFlag()
        // The widget worker may have moved it while the app was closed.
        val previous = prefs.currentPlace ?: _state.value.currentPlace
        val place = LocationProvider.currentPlace(app, previous) ?: return noCurrentPlace(app, previous)
        prefs.currentPlace = place
        return place.also { rememberCurrentPlace(it) }
    }

    /** Publishes a resolved current place to the state. */
    private fun rememberCurrentPlace(place: Place) =
        _state.update { it.copy(currentPlace = place) }

    /** Clears the location-permission flag now that permission is granted. */
    private fun clearPermissionFlag() =
        _state.update { it.copy(needsPermission = false) }

    /** No location permission: flag it, explain in the error slot, and stop loading. */
    private fun noLocationPermission(app: Application): Place? {
        // EC (2026-12-10): sem o erro, a permissão revogada depois (com
        // uma previsão já na tela) era silenciosa — a Início seguia
        // mostrando os dados antigos sem nenhum aviso: o banner de dados
        // em cache só aparece com error != null, e a tela de permissão
        // só aparece sem previsão. Mesmo texto que denyPermission() usa.
        _state.update { it.copy(loading = false, needsPermission = true, error = L.s(R.string.m_err_permission_denied)) }
        return null
    }

    /** No current place could be resolved: keep the previous one, or report why. */
    private fun noCurrentPlace(app: Application, previous: Place?): Place? {
        if (previous != null) return previous
        val message = if (!LocationProvider.isLocationEnabled(app)) L.s(R.string.m_err_location_off)
        else L.s(R.string.m_err_location_failed)
        _state.update { it.copy(loading = false, error = message) }
        return null
    }

    // -- places -------------------------------------------------------------

    /** Switches to the user's current location and refreshes it. */
    fun useCurrentLocation() {
        prefs.selection = UiState.CURRENT
        selectCurrent()
        // DW (2026-12-10): widgets that follow the app selection must move
        // to the new place now, from its cache — the sync after the fetch
        // only runs on success, so on a failed fetch they kept showing the
        // old place until the next worker run.
        syncWidgets()
        // Cache first, then the network fetch: the two reads must not race —
        // the cached forecast shows while the fresh one loads, and the fresh
        // one always wins because loadCached only publishes when none is set.
        showCached()
        refresh()
    }

    /** Publishes the switch to the current location, clearing the old forecast. */
    private fun selectCurrent() =
        _state.update { it.copy(selection = UiState.CURRENT, forecast = null, error = null) }

    /** Applies the outcome of the location permission request. */
    fun onPermissionResult(granted: Boolean) {
        if (granted) useCurrentLocation() else denyPermission()
    }

    /** The user denied location: flag it and explain in the error slot. */
    private fun denyPermission() =
        _state.update {
            it.copy(needsPermission = true, error = L.s(R.string.m_err_permission_denied))
        }

    fun selectPlace(place: Place) {
        val known = _state.value.places
        val updated = if (known.none { it.key == place.key }) known + place else known
        prefs.places = updated
        prefs.selection = place.key
        _state.update { it.copy(places = updated, selection = place.key, forecast = null, error = null) }
        // DW (2026-12-10): widgets that follow the app selection must move
        // to the new place now, from its cache (see useCurrentLocation).
        syncWidgets()
        // Cache first, then the network fetch (see useCurrentLocation).
        showCached()
        refresh()
    }

    /** Removes a saved place, falling back to the next one when it was selected. */
    fun removePlace(place: Place) {
        val remaining = _state.value.places.filter { it.key != place.key }
        prefs.places = remaining
        val wasSelected = _state.value.selection == place.key
        val next = if (!wasSelected) _state.value.selection else remaining.firstOrNull()?.key
            ?: if (_state.value.currentPlace != null) UiState.CURRENT else null
        if (wasSelected) prefs.selection = next
        _state.update {
            if (wasSelected) it.copy(places = remaining, selection = next, forecast = null)
            else it.copy(places = remaining)
        }
        // Tudo o que apontava para o lugar removido migra/limpa já, não
        // na próxima verificação: alertas presos à chave morta nunca
        // disparavam, widgets presos resolviam para o primeiro lugar, e
        // warnings/região/cache ficavam órfãos no disco. E os widgets
        // sincronizam sempre — remover um lugar não selecionado também
        // os pode afetar (pin nesse lugar).
        val app = getApplication<Application>()
        dev.aetheria.alerts.AlertPrefs.get(app).migrateLocationToAuto(place.key)
        dev.aetheria.alerts.AlertEngine.cancelNotesForPlace(app, place.key)
        dev.aetheria.alerts.WarningStore.remove(app, place.key)
        dev.aetheria.alerts.PlaceRegions.remove(app, place.key)
        prefs.removeCache(place.key)
        ForecastRepo.forget(place.key)
        viewModelScope.launch {
            runCatching { WidgetUpdater.clearPins(app, place.key) }
            runCatching { WidgetUpdater.updateAll(app) }
        }
        if (!wasSelected) return
        showCached()
        if (next != null) refresh()
    }

    // -- search -------------------------------------------------------------

    private var searchJob: Job? = null

    fun onQueryChange(q: String) {
        _search.update { it.copy(query = q, error = null) }
        searchJob?.cancel()
        if (q.isBlank()) return clearResults()
        searchJob = viewModelScope.launch { runSearch(q) }
    }

    /** Clears the search results for a blank query. */
    private fun clearResults() {
        _search.update { it.copy(results = emptyList(), searching = false) }
    }

    /** One debounced search: waits 350 ms, then queries the API. */
    private suspend fun runSearch(q: String) {
        val self = coroutineContext[Job]
        try {
            delay(350)
            _search.update { it.copy(searching = true) }
            val results = runCatching { WeatherApi.search(q) }
                .onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e else onSearchFailed() }
                .getOrNull() ?: return
            _search.update { it.copy(results = results, searching = false) }
        } finally {
            // A cancelled search must not leave the spinner on — and must
            // not switch off the spinner of the search that replaced it.
            if (searchJob == self) _search.update { it.copy(searching = false) }
        }
    }

    /** Applies a failed search: the failure message. */
    private fun onSearchFailed() =
        _search.update { it.copy(searching = false, error = L.s(R.string.m_search_failed)) }

    /** Clears the search box and its results. */
    fun clearSearch() = onQueryChange("")
}
