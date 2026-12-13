package dev.aetheria.data
import android.content.Context
import dev.aetheria.R
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
// Forecasts for the app, widgets and alerts all flow through this one registry.
// A place keeps a single slot: one coroutine gate plus the newest forecast held
// in memory. Disk is only read when the slot is empty, and a stale disk copy is
// what callers fall back to when the network is unavailable.
object ForecastRepo {
    // One slot per place. The forecast field is volatile because reads happen
    // outside the gate (cached / remember) while writes happen inside it.
    private class Slot {
        val gate = Mutex()
        @Volatile var held: Forecast? = null
        fun snapshot(): Forecast? = held
        fun store(value: Forecast) { held = value }
        fun drop() { held = null }
    }
    // Registry of slots, keyed by Place.key. Guarded by synchronizing on the
    // map itself, so no extra lock object or concurrent-map type is needed.
    private val slots = HashMap<String, Slot>()
    private fun slotFor(key: String): Slot = synchronized(slots) { slots.getOrPut(key) { Slot() } }
    // True when the candidate exists and was fetched less than limitMs ago.
    // Age must be >= 0: a future fetchedAt (clock moved back) has negative
    // age, which used to pass "< limit" forever and pin the stale copy.
    private fun freshEnough(candidate: Forecast?, limitMs: Long): Boolean =
        candidate != null && System.currentTimeMillis() - candidate.fetchedAt in 0 until limitMs
    // Resolve a location token ("auto" / "current" / saved-place key) to a place.
    fun resolve(context: Context, location: String): Place? {
        val store = Prefs(context)
        val wanted = if (location == "auto") store.selection else normalizePlaceKey(location)
        if (wanted == null) return store.currentPlace ?: store.places.firstOrNull()
        if (wanted == "current") return store.currentPlace
        return store.places.firstOrNull { saved -> saved.key == wanted }
    }
    // Human label for a location token, for pickers and widget configuration.
    fun label(context: Context, location: String): String {
        if (location == "auto") return context.getString(R.string.d_loc_selected_place)
        if (location == "current") return context.getString(R.string.d_loc_current_location)
        return resolve(context, location)?.name ?: context.getString(R.string.d_loc_saved_place)
    }
    // Return the in-memory forecast, loading the disk copy into the slot first
    // when the slot is still empty. Never touches the network.
    fun cached(context: Context, place: Place): Forecast? {
        val slot = slotFor(place.key)
        // The memory copy wins unless another process wrote a newer one
        // to disk meanwhile — the timestamp check is one prefs read,
        // the parse it usually saves is the whole forecast JSON.
        slot.snapshot()?.let { held ->
            if (Prefs(context).cacheTime(place.key) <= held.fetchedAt) return held
        }
        val disk = readFromDisk(context, place) ?: return slot.snapshot()
        slot.store(disk)
        return disk
    }
    // Parse the disk cache for a place without consulting the memory slot.
    fun parseCache(context: Context, place: Place): Forecast? = readFromDisk(context, place)
    // Decode the stored forecast/air-quality/METAR bundle, if one was saved.
    private fun readFromDisk(ctx: Context, place: Place): Forecast? {
        val store = Prefs(ctx)
        val bundle = store.loadCache(place.key) ?: return null
        val station = Observations.nearest(store.loadMetar(place.key), place.lat, place.lon)
        return runCatching {
            WeatherApi.parse(bundle.first, bundle.second, bundle.third, station, place.lat, place.lon)
        }.getOrNull()
    }
    // Remember a forecast fetched elsewhere so background work reuses it.
    fun remember(place: Place, forecast: Forecast) {
        slotFor(place.key).store(forecast)
    }
    // Forget one place's in-memory copy — the place was removed.
    fun forget(key: String) {
        synchronized(slots) { slots.remove(key) }
    }
    // Forget every in-memory copy, for example after the forecast model changed.
    fun clearMemory() {
        synchronized(slots) { slots.values.forEach { it.drop() } }
    }
    // Fresh-enough copy when there is one, otherwise one network attempt, with
    // the stale copy as the answer when that attempt fails. One caller per
    // place at a time: the slot gate serialises concurrent get() calls.
    suspend fun get(context: Context, place: Place, maxAgeMs: Long = 20 * 60_000L): Forecast? =
        slotFor(place.key).gate.withLock { loadOrRefresh(context, place, maxAgeMs) }
    // Runs inside the place gate. Disk parsing is moved off the caller thread.
    private suspend fun loadOrRefresh(ctx: Context, place: Place, limitMs: Long): Forecast? {
        val snapshot = withContext(Dispatchers.Default) { cached(ctx, place) }
        if (freshEnough(snapshot, limitMs)) return snapshot
        val slot = slotFor(place.key)
        // Cancellation is not a refresh failure: swallowing it here kept
        // a cancelled caller alive serving the stale snapshot and broke
        // structured cancellation of the gate holder.
        return try {
            refreshUnderLock(ctx, place, slot)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            snapshot
        }
    }
    // Fetch, parse, store in the slot and hand the result back to the caller.
    private suspend fun refreshUnderLock(ctx: Context, place: Place, slot: Slot): Forecast {
        val fresh = downloadAndParse(ctx, place)
        slot.store(fresh)
        return fresh
    }
    // Always hits the network; throws on failure. The caller decides what a
    // failure means (get() serves the stale copy, direct callers surface it).
    // Takes the same per-place gate as get(): without it a widget fetch and a
    // UI refresh for one place could download, parse and save concurrently.
    suspend fun fetch(context: Context, place: Place): Forecast {
        val slot = slotFor(place.key)
        return slot.gate.withLock {
            val outcome = downloadAndParse(context, place)
            slot.store(outcome)
            outcome
        }
    }
    // Download forecast and air quality in parallel, add the station report
    // only when the local correction is switched on, then parse and persist.
    private suspend fun downloadAndParse(ctx: Context, place: Place): Forecast {
        val store = Prefs(ctx)
        val cfg = store.settings.value
        val payload = coroutineScope {
            val forecastJob = async(Dispatchers.IO) { WeatherApi.forecastJson(place.lat, place.lon, cfg.forecastModel) }
            val airJob = async(Dispatchers.IO) { WeatherApi.airJson(place.lat, place.lon) }
            val metarJob = async(Dispatchers.IO) {
                if (!cfg.localCorrection) null else try {
                    WeatherApi.metarJson(place.lat, place.lon)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    null
                }
            }
            Downloaded(forecastJob.await(), airJob.await(), metarJob.await(), System.currentTimeMillis())
        }
        val nearby = Observations.nearest(payload.metarText, place.lat, place.lon)
        val parsed = withContext(Dispatchers.Default) {
            WeatherApi.parse(payload.forecastText, payload.airText, payload.stampedAt, nearby, place.lat, place.lon)
        }
        withContext(Dispatchers.IO) { store.saveCache(place.key, payload.forecastText, payload.airText, payload.stampedAt, payload.metarText) }
        return parsed
    }
    // Raw payloads plus the instant they were collected, for parse and cache.
    // Nested types sit at the end of the object, after the functions that use them.
    private data class Downloaded(
        val forecastText: String,
        val airText: String?,
        val metarText: String?,
        val stampedAt: Long,
    )
}
