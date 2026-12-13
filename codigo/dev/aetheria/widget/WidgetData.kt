package dev.aetheria.widget

import android.content.Context
import dev.aetheria.MainActivity
import android.content.Intent
import androidx.work.CoroutineWorker
import dev.aetheria.data.Forecast
import androidx.core.net.toUri
import androidx.work.ExistingPeriodicWorkPolicy
import dev.aetheria.data.LocationProvider
import dev.aetheria.data.normalizePlaceKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.work.ExistingWorkPolicy
import dev.aetheria.data.Place
import androidx.datastore.preferences.core.longPreferencesKey
import dev.aetheria.data.Prefs
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.work.OneTimeWorkRequestBuilder
import dev.aetheria.data.Settings
import androidx.glance.GlanceId
import androidx.work.PeriodicWorkRequestBuilder
import dev.aetheria.ui.Fmt
import androidx.glance.action.ActionParameters
import androidx.work.WorkManager
import dev.aetheria.ui.UiState
import androidx.glance.appwidget.GlanceAppWidget
import androidx.work.WorkerParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.async
import androidx.glance.appwidget.action.ActionCallback
import kotlinx.coroutines.awaitAll
import androidx.glance.appwidget.state.getAppWidgetState
import kotlinx.coroutines.coroutineScope
import androidx.glance.appwidget.state.updateAppWidgetState
import java.util.concurrent.TimeUnit
import androidx.glance.state.PreferencesGlanceStateDefinition

/** Per-widget state, kept by Glance in a DataStore for each widget instance. */
object WidgetKeys {
    /** Place key this widget is pinned to; absent or "" means it follows the app's selected location. */
    val PLACE = stringPreferencesKey("place")
    /** Bumped whenever data changes so the composition reloads the cache. */
    val STAMP = longPreferencesKey("stamp")
    val BUSY = booleanPreferencesKey("busy")
}

/** All a widget needs to draw itself. */
class WidgetModel(
    /** Key identifying which location this model shows (UiState.CURRENT for the app selection). */
    val key: String,
    val place: Place,
    val forecast: Forecast?,
    val settings: Settings,
) {
    val isCurrent get() = key == UiState.CURRENT
    val fmt: Fmt? = forecast?.let { Fmt(settings, it.zone) }
} // WidgetModel

object WidgetRepo {
    /** Every location a widget can show: the device location (if ever resolved) plus saved places. */
    fun choices(context: Context): List<Pair<String, Place>> {
        val prefs = Prefs(context)
        val current = prefs.currentPlace?.let { UiState.CURRENT to it }
        return listOfNotNull(current) + prefs.places.map { it.key to it }
    }

    private fun Prefs.placeFor(key: String?): Place? = when (key) {
        null, "" -> null
        UiState.CURRENT -> currentPlace
        else -> places.firstOrNull { it.key == key }
    } // placeFor

    fun model(context: Context, pinned: String?): WidgetModel? {
        val prefs = Prefs(context)
        val (key, place) = resolve(context, pinned) ?: return null
        // Memory slot first (timestamp-checked against disk): parsing the
        // whole forecast JSON on every widget render, twice per widget,
        // was pure repetition.
        val forecast = dev.aetheria.data.ForecastRepo.cached(context, place)
        return WidgetModel(key, place, forecast, prefs.settings.value)
    }

    /** Resolves which location a widget shows: its pin first, then the app selection, then the first choice. */
    fun resolve(context: Context, pinned: String?): Pair<String, Place>? {
        val prefs = Prefs(context)
        pinned?.let { raw ->
            val key = normalizePlaceKey(raw)
            prefs.placeFor(key)?.let { return key to it }
        }
        val selected = prefs.selection
        prefs.placeFor(selected)?.let { return selected!! to it }
        return choices(context).firstOrNull()
    } // resolve

    suspend fun fetch(context: Context, place: Place, force: Boolean = true): Boolean {
        val result = runCatching {
            if (force) dev.aetheria.data.ForecastRepo.fetch(context, place)
            else dev.aetheria.data.ForecastRepo.get(context, place, maxAgeMs = 25 * 60_000L)
        }
        return result.isSuccess
    }
} // WidgetRepo

/** Stamp / busy / place updates applied to one widget's Glance state. */
private fun androidx.datastore.preferences.core.MutablePreferences.mark(
    place: String? = null,
    busy: Boolean? = null,
    stamp: Long = System.currentTimeMillis(),
) {
    if (place != null) this[WidgetKeys.PLACE] = place
    if (busy != null) this[WidgetKeys.BUSY] = busy
    this[WidgetKeys.STAMP] = stamp
}

/** The widget instance that owns [glanceId], if it is one of ours. */
private suspend fun ownerWidget(context: Context, glanceId: GlanceId): GlanceAppWidget? {
    val manager = GlanceAppWidgetManager(context)
    return WidgetUpdater.widgets.firstOrNull { candidate ->
        runCatching { manager.getGlanceIds(candidate.javaClass) }.getOrDefault(emptyList()).contains(glanceId)
    }
} // ownerWidget

object WidgetUpdater {
    /** The seven astronomy widgets (the only widgets the app ships). */
    val widgets: List<GlanceAppWidget>
        get() = listOf(
            StargazingWidget(), MoonWidget(), MilkyWayWidget(), SunArcWidget(),
            PlanetsWidget(), IssWidget(), SunMoonWidget(),
        )

    private suspend fun placedWidgets(context: Context): List<Pair<GlanceAppWidget, GlanceId>> {
        val manager = GlanceAppWidgetManager(context)
        val placed = mutableListOf<Pair<GlanceAppWidget, GlanceId>>()
        for (widget in widgets) {
            val ids = runCatching { manager.getGlanceIds(widget.javaClass) }.getOrDefault(emptyList())
            placed += ids.map { widget to it }
        }
        return placed
    }

    suspend fun hasWidgets(context: Context) = placedWidgets(context).isNotEmpty()

    /** Widgets pinned to a removed place go back to following the app
     *  selection ("") instead of resolving to whatever place happens to
     *  be first. Call before [updateAll] so the re-render already shows
     *  the followed place. */
    suspend fun clearPins(context: Context, placeKey: String) {
        for ((_, id) in placedWidgets(context)) {
            runCatching {
                val pinned = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)[WidgetKeys.PLACE]
                if (pinned == placeKey) {
                    updateAppWidgetState(context, id) { state -> state.mark(place = "") }
                }
            }
        }
    }

    /** Re-renders every widget from the cache — after the app fetched data or settings changed.
     *  Em paralelo: em série, o widget ISS (TLE + varredura, até 45 s)
     *  bloqueava a atualização de todos os que vinham depois dele. */
    suspend fun updateAll(context: Context, busy: Boolean? = null, except: GlanceId? = null) {
        coroutineScope {
            placedWidgets(context).filter { (_, id) -> id != except }.map { (widget, id) ->
                async {
                    runCatching {
                        updateAppWidgetState(context, id) { state -> state.mark(busy = busy) }
                        widget.update(context, id)
                    }
                }
            }.awaitAll()
        }
    } // updateAll

    /** Re-renders one widget from the cache. */
    suspend fun updateOne(context: Context, glanceId: GlanceId, busy: Boolean? = null) {
        val widget = ownerWidget(context, glanceId) ?: return
        runCatching {
            updateAppWidgetState(context, glanceId) { state -> state.mark(busy = busy) }
            widget.update(context, glanceId)
        }
    }

    /** Place key each placed widget is pinned to (null = follows the app selection). */
    private suspend fun pinnedKeys(context: Context, placed: List<Pair<GlanceAppWidget, GlanceId>>): List<String?> =
        placed.map { (_, id) ->
            runCatching { getAppWidgetState(context, PreferencesGlanceStateDefinition, id) }
                .getOrNull()?.get(WidgetKeys.PLACE)
        }

    /** With "Allow all the time", widgets showing your location follow you while the app is closed. */
    private suspend fun followDeviceIfNeeded(context: Context, keys: List<String?>) {
        val followsDevice = keys.any { WidgetRepo.resolve(context, it)?.first == UiState.CURRENT }
        if (!followsDevice || !LocationProvider.hasBackground(context)) return
        val prefs = Prefs(context)
        runCatching { LocationProvider.currentPlace(context, prefs.currentPlace) }
            .getOrNull()?.let { prefs.currentPlace = it }
    }

    /** Fetches fresh data for every location shown on any widget, then re-renders.
     *  Periodic runs pass force=false: a forecast fetched minutes ago (by
     *  the app or the last run) is fresh enough, and hitting the network
     *  every 30 min regardless was battery/data for nothing. Manual
     *  refresh keeps forcing. */
    suspend fun refreshAll(context: Context, force: Boolean = true) {
        val placed = placedWidgets(context)
        if (placed.isEmpty()) return
        // Busy já preso no início (processo morto a meio de um toque):
        // só esses se limpam no fim. Um busy que apareça durante este
        // refresh é de um toque/troca de lugar em curso — limpá-lo
        // aqui era o mesmo defeito do RefreshAction.
        val stuckBusy = placed.mapNotNull { (_, id) ->
            val busy = runCatching {
                getAppWidgetState(context, PreferencesGlanceStateDefinition, id)[WidgetKeys.BUSY]
            }.getOrNull() == true
            if (busy) id else null
        }.toSet()
        // Cache primeiro: compõe já com o que há, a rede atualiza depois.
        // Antes, sem rede (ou com rede lenta) os widgets ficavam com a
        // composição velha até o fetch desistir.
        updateAll(context)
        try {
            val keys = pinnedKeys(context, placed)
            followDeviceIfNeeded(context, keys)
            val places = keys.mapNotNull { WidgetRepo.resolve(context, it)?.second }.distinctBy { it.key }
            fetchPlaces(context, places, force)
        } finally {
            // busy=false mesmo com exceção/cancelamento, mas só nos que
            // já estavam presos: preso a true, o widget mostrava
            // "a carregar" para sempre. Os restantes recompõem sem
            // tocar no busy (null não escreve a chave).
            coroutineScope {
                placed.map { (widget, id) ->
                    async {
                        runCatching {
                            updateAppWidgetState(context, id) { state ->
                                state.mark(busy = if (id in stuckBusy) false else null)
                            }
                            widget.update(context, id)
                        }
                    }
                }.awaitAll()
            }
        }
    }

    /** Fetches fresh data for each [places] entry in parallel. */
    private suspend fun fetchPlaces(context: Context, places: List<Place>, force: Boolean) {
        coroutineScope { places.map { async { WidgetRepo.fetch(context, it, force) } }.awaitAll() }
    }
} // WidgetUpdater

/** Periodic worker that refreshes widget data in the background. */
class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val hasWidgets = WidgetUpdater.hasWidgets(ctx)
        if (hasWidgets) WidgetUpdater.refreshAll(ctx, force = false)
        return Result.success()
    } // doWork

    companion object {
        private const val PERIODIC = "widget-refresh"
        private const val NOW = "widget-refresh-now"

        // Sem constraint de rede: com CONNECTED, offline os widgets nem
        // recompunham da cache (relógio/fases velhos até a rede voltar).
        // O fetch falha em silêncio e a composição usa a cache.
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES)
                .build()
            val manager = WorkManager.getInstance(context)
            // UPDATE, não KEEP: um job antigo com constraint de rede
            // ficaria com ela para sempre. UPDATE mantém o período.
            manager.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
        } // schedule

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, request)
        }

        /** Último widget removido: o trabalho periódico não tem razão de existir. */
        fun cancel(context: Context) {
            val manager = WorkManager.getInstance(context)
            manager.cancelUniqueWork(PERIODIC)
            manager.cancelUniqueWork(NOW)
        }
    }
} // WidgetRefreshWorker

// ---- actions from widget taps

class RefreshAction : ActionCallback {
    override suspend fun onAction(ctx: Context, glanceId: GlanceId, parameters: ActionParameters) {
        // Só o widget tocado: marcar todos busy e buscar todos os lugares
        // por um toque num widget era trabalho (e "a carregar") nos
        // outros sem necessidade. Os restantes recompõem da cache no
        // fim, já com os dados novos se partilharem o lugar.
        val pinned = runCatching {
            getAppWidgetState(ctx, PreferencesGlanceStateDefinition, glanceId)[WidgetKeys.PLACE]
        }.getOrNull()
        val place = WidgetRepo.resolve(ctx, pinned)?.second
        WidgetUpdater.updateOne(ctx, glanceId, busy = true)
        try {
            if (place != null) WidgetRepo.fetch(ctx, place)
        } finally {
            // Busy só deste widget: updateAll(busy = false) limpava o
            // busy de outro widget a meio do seu próprio fetch/troca
            // de lugar. Os restantes recompõem da cache sem tocar no
            // busy deles (busy = null não escreve a chave).
            WidgetUpdater.updateOne(ctx, glanceId, busy = false)
            WidgetUpdater.updateAll(ctx, except = glanceId)
        }
    }
} // RefreshAction

/** Tapping the place name cycles the widget to the next location in the list. */
class NextPlaceAction : ActionCallback {
    override suspend fun onAction(ctx: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val choices = WidgetRepo.choices(ctx)
        if (choices.size < 2) return
        val state = getAppWidgetState(ctx, PreferencesGlanceStateDefinition, glanceId)
        val currentKey = WidgetRepo.resolve(ctx, state[WidgetKeys.PLACE])?.first
        val currentIndex = choices.indexOfFirst { it.first == currentKey }
        val next = choices[(currentIndex + 1).mod(choices.size)]
        val hasCache = Prefs(ctx).loadCache(next.second.key) != null
        updateAppWidgetState(ctx, glanceId) { it.mark(place = next.first, busy = !hasCache) }
        val widget = ownerWidget(ctx, glanceId) ?: return
        try {
            widget.update(ctx, glanceId)
            if (!hasCache) WidgetRepo.fetch(ctx, next.second)
        } finally {
            // busy limpo mesmo se o fetch/update lançar.
            if (!hasCache) {
                runCatching { updateAppWidgetState(ctx, glanceId) { it.mark(busy = false) } }
                runCatching { widget.update(ctx, glanceId) }
            }
        }
    }
} // NextPlaceAction

// ---- links into the app

object WidgetLinks {
    const val EXTRA_PLACE = "dev.aetheria.PLACE"
    const val EXTRA_METRIC = "dev.aetheria.METRIC"
    const val EXTRA_DAY = "dev.aetheria.DAY"

    fun open(context: Context, placeKey: String?, metric: String? = null, day: Int = -1): Intent {
        val intent = Intent(context, MainActivity::class.java)
            // A unique data URI so each tap target gets its own PendingIntent.
            .setData("weather://open/${placeKey.orEmpty()}/${metric.orEmpty()}/$day".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (placeKey != null) intent.putExtra(EXTRA_PLACE, placeKey)
        if (metric != null) intent.putExtra(EXTRA_METRIC, metric)
        if (day >= 0) intent.putExtra(EXTRA_DAY, day)
        return intent
    }
}
