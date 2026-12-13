package dev.aetheria.ui

import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import dev.aetheria.data.Forecast

/**
 * Memo cache for the heavy tab computations (13.8.11, tab-switch fluency).
 *
 * Why: tab switching goes through `AnimatedContent` in WeatherApp, which
 * DISPOSES the previous tab's composition on every switch — so every
 * `produceState` in Início/Umbral/Lume (night rating, Milky Way sweeps,
 * dark window, diary read, pointer snapshot, daylight year, satellite
 * passes) re-ran from scratch on every return to the tab, during the
 * switch animation, and each section flashed "A calcular…" again.
 *
 * The cache is keyed by exactly the inputs each `produceState` already
 * uses, so invalidation is unchanged: a new forecast, a new day, a new
 * place or a manual refresh (tick) still recomputes. A tab switch does
 * not change any key, so the returning tab reads the cached result as
 * the `produceState` initial value — no recompute, no flash.
 *
 * The key is scoped by the computation's label (13.8.111): the label is
 * part of the map key (`label to key`), because several computations
 * share the same input (the Forecast `f`) with DIFFERENT result types
 * — e.g. "sky-hero" caches a `Pair<Stargazing?, MilkyWayNight?>` while
 * "milky-way" caches a `Pair<MilkyWayNight?, …>` and "stargazing" a
 * bare `Stargazing`. Before 13.8.111 the label was only a log tag, so
 * the first computation cached under `f` won and every later one got
 * that value back through the erased unchecked cast — a
 * `ClassCastException` the moment it was read. On Início the hero
 * cached first, so scrolling down to the Milky Way card crashed the
 * app; on Umbral the same `f` key poisoned the moon section
 * (MilkyWayCard, StargazingCard, SkyPointerCard), the satellites and
 * the "not visible" section — while Lume, which uses no cached
 * computation keyed by `f`, scrolled fine. That is the 13.8.11 scroll
 * crash the user reported, and why it hit Início and Umbral but not Lume.
 * With the label in the key, each computation has its own entry and
 * the collision cannot happen.
 *
 * This is memoisation of pure computations, not state: the composables
 * still dispose normally on tab switches (sensors and the camera in the
 * pointer card keep their usual lifetime), and the cache holds no UI
 * state. Bounded (32 entries, eldest evicted first) and process-local:
 * a fresh process recomputes once, as before. Cache misses are logged with
 * their duration under the "TabPerf" tag, so a logcat read while
 * switching tabs shows whether anything recomputed (after the first
 * visit to each tab, a switch must log nothing).
 *
 * Concurrent duplicate computation (13.8.119): the TabHost in WeatherApp
 * keeps every visited tab composed at once (Início, Umbral and Lume stay
 * alive underneath, only their alpha changes), and three labels are
 * shared by two tabs — "milky-way" and "stargazing" (Início + Umbral)
 * and "daylight-year" (Início + Lume). Every forecast refresh hands all
 * three tabs a new Forecast at the same moment, so both tabs' `produceState`
 * restarted together and both missed the cache: the same computation ran
 * twice on Dispatchers.Default (the Milky Way one sweeps up to 90 days).
 * `getOrCompute` therefore deduplicates in flight: the first caller for a
 * key starts the computation in the cache's own scope and later callers
 * for the same key await that one job instead of computing again. The job
 * is owned by the cache, not by any caller, so cancelling one tab's
 * `produceState` (a key change, a disposed composition) does not cancel
 * the computation the other tab is waiting for — and its result still
 * lands in the cache. A failed computation is not cached: the in-flight
 * entry is dropped on failure and the next caller retries.
 *
 * No stale result can overwrite a newer one through this path: every
 * computation is a pure function of its key. Most keys are the Forecast
 * (or latitude/longitude/year) alone — but the computations that read
 * the device clock do NOT get `now` from `f.current.time` (the model
 * hour, up to ~1 h old, days with a stale cache): satellite passes,
 * the pointer snapshot, the "not visible" sweep, the hero rating, the
 * Milky Way window and the stargazing rating all read
 * `System.currentTimeMillis()` inside the computation (or take `now` as
 * a captured argument — see the N3 note in the round-2/3 sweep). Keyed
 * by `f` alone, those entries froze at the first computation: planet
 * altitudes 15°/h out of date, a finished night still rated, passes
 * for a 48 h window that started hours ago. Their keys therefore
 * carry the hour bucket too ([hourBucket]): the entry still survives
 * tab switches and recompositions within the hour, and recomputes —
 * once, through the same invalidation path as a forecast refresh —
 * when the hour rolls over. Two callers for the same key still compute
 * the same result, because they share the same hour bucket.
 */
object TabComputeCache {
    private const val MAX_ENTRIES = 32
    private val lock = Any()
    // Eldest evicted first (13.8.119): the old `values.clear()` when full
    // wiped the whole cache at once — and every refresh adds ~7 new keys
    // (Forecast is a data class with fetchedAt, so each fetch is a new
    // key), so the cache self-invalidated every ~4-5 refreshes and the
    // next tab switch recomputed everything. Evicting one entry keeps
    // the bound without dropping the current forecast's entries.
    private val values = object : LinkedHashMap<Any, Any?>(MAX_ENTRIES + 1, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any, Any?>): Boolean =
            size > MAX_ENTRIES
    }
    // Computations currently running, by the same `label to key` key as
    // [values]: a second caller for a key already being computed awaits
    // this job instead of starting its own (see [getOrCompute]). Entries
    // are removed when the job completes, so the map only ever holds
    // genuinely in-flight work.
    private val inFlight = mutableMapOf<Any, Deferred<Any?>>()
    // The in-flight jobs run here, not in any caller's coroutine: a caller
    // being cancelled must not cancel a computation another tab is
    // awaiting. The scope is never cancelled (process-local cache).
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Hour bucket of an epoch-seconds instant, for cache keys of
     *  computations that read the device clock (see the class doc):
     *  `now / 3600`, so the key is stable within the hour and changes
     *  when the hour rolls over. Callers pass the same `now` the
     *  computation itself reads. */
    fun hourBucket(nowSec: Long): Long = nowSec / 3600

    /** The cached result for [label] + [key], or null on a miss. A
     *  cached null result also reads as null here — that is the value
     *  itself, not a miss (see [getOrCompute]).
     *  The label scopes the key (13.8.111): different computations over the
     *  same inputs must not share an entry — see the class doc. */
    @Suppress("UNCHECKED_CAST")
    fun <T> peek(label: String, key: Any): T? =
        synchronized(lock) { values[label to normalizeKey(key)] as T? }

    /**
     * A chave sem o hash das listas da Forecast: Forecast é data class e
     * o hashCode/equals percorria hourlyAll/daily/minutely inteiros em
     * cada peek/getOrCompute (várias vezes por recomposição). A
     * identidade útil é lugar + fetchedAt + modelo — o conteúdo vem
     * daí. Pair/Triple normalizam recursivamente (f to hour, etc.).
     */
    private fun normalizeKey(key: Any?): Any? = when (key) {
        is Forecast -> listOf("forecast", key.latitude, key.longitude, key.fetchedAt, key.model)
        is Pair<*, *> -> normalizeKey(key.first) to normalizeKey(key.second)
        is Triple<*, *, *> -> Triple(normalizeKey(key.first), normalizeKey(key.second), normalizeKey(key.third))
        else -> key
    }

    /**
     * The cached result for [label] + [key], computing it and caching it
     * on a miss. [label] is the short logcat tag for the computation AND part
     * of the cache key.
     *
     * If the same key is already being computed (two tabs sharing a label
     * after a forecast refresh — see the class doc), the caller awaits
     * that computation instead of running it again. The computation runs
     * in the cache's own scope, so cancelling one caller does not cancel
     * it for the others, and its result is cached for the next caller.
     * A computation that throws is not cached, so the next caller retries.
     */
    @Suppress("UNCHECKED_CAST")
    suspend fun <T> getOrCompute(label: String, key: Any, compute: suspend () -> T): T {
        // containsKey, not a null check: a computation may legitimately
        // return null — Insights.stargazing does (no night hours, polar
        // day, no location) — and a cached null is a hit. The old
        // `?.let` fast path missed it, so the null result was recomputed
        // (and the card flashed "A calcular…") on every tab switch.
        val mapKey = label to normalizeKey(key)
        val deferred: Deferred<T>
        synchronized(lock) {
            if (values.containsKey(mapKey)) return values[mapKey] as T
            val existing = inFlight[mapKey] as Deferred<T>?
            if (existing != null) {
                deferred = existing
            } else {
                val start = SystemClock.uptimeMillis()
                val created = scope.async {
                    val result = compute()
                    Log.d("TabPerf", "$label ${SystemClock.uptimeMillis() - start}ms (miss)")
                    result as Any?
                }
                // Insert before attaching the completion handler: the job
                // can complete before this block returns, and the handler
                // must find its own entry in the map. (Attaching first
                // would let a fast completion run the handler while the
                // entry was not yet stored, leaking a completed job in
                // the map and never caching its result. Attaching after
                // is safe: invokeOnCompletion on an already completed
                // job runs the handler immediately.)
                inFlight[mapKey] = created
                created.invokeOnCompletion {
                    // Cache the result and drop the in-flight entry in one
                    // step, under the same lock: a caller arriving after
                    // this sees the cache hit, one arriving before awaits
                    // the (already completed) job — neither can start a
                    // duplicate computation.
                    synchronized(lock) {
                        if (inFlight[mapKey] === created) {
                            inFlight.remove(mapKey)
                            if (created.getCompletionExceptionOrNull() == null) {
                                values[mapKey] = created.getCompleted()
                            }
                        }
                    }
                }
                deferred = created as Deferred<T>
            }
        }
        return deferred.await()
    }
}
