package dev.aetheria.alerts
import dev.aetheria.data.safeString

import android.content.Context
import org.json.JSONObject
import dev.aetheria.L
import androidx.core.content.edit
import java.time.Instant
import dev.aetheria.R
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import dev.aetheria.data.Astro
import kotlinx.coroutines.flow.StateFlow
import java.time.ZoneId
import dev.aetheria.data.Eclipses
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import dev.aetheria.data.Forecast
import org.json.JSONArray
import dev.aetheria.data.ForecastRepo
import dev.aetheria.data.Insights
import dev.aetheria.data.KpNow
import dev.aetheria.data.MeteorShowers
import dev.aetheria.data.Place
import dev.aetheria.data.Prefs
import dev.aetheria.data.Satellites
import dev.aetheria.data.Settings
import dev.aetheria.data.SpaceWeather
import dev.aetheria.data.TempUnit
import dev.aetheria.data.WeatherInfo
import dev.aetheria.ui.Fmt
import dev.aetheria.ui.detail.pctOf
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Last known official warnings per place, shared by the app (warnings screen) and the
 * background job (notifications). Persisted in the "warnings" preferences as JSON.
 */
object WarningStore {
    /** One place's cached warnings, with the time they were fetched. */
    data class Entry(val time: Long, val warnings: List<Warning>)

    private val _byPlace = MutableStateFlow(emptyMap<String, Entry>())
    val byPlace: StateFlow<Map<String, Entry>> = _byPlace.asStateFlow()

    private fun prefs(c: Context) = c.getSharedPreferences("warnings", Context.MODE_PRIVATE)

    /** The cached warnings for [key], from memory or disk. */
    fun get(context: Context, key: String): Entry? {
        _byPlace.value[key]?.let { return it }
        return readEntry(context, key)
    }

    /** Reads one place's warnings from disk, caching them in memory. */
    private fun readEntry(context: Context, key: String): Entry? {
        val raw = prefs(context).safeString(key, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val array = o.getJSONArray("w")
            val warnings = buildList {
                for (i in 0 until array.length()) add(Warning.fromJson(array.getJSONObject(i)))
            }
            Entry(o.getLong("t"), warnings)
        }.getOrNull()?.also { cache(key, it) }
    }

    /** Remembers one entry in memory. */
    private fun cache(key: String, entry: Entry) {
        _byPlace.value = _byPlace.value + (key to entry)
    }

    /** Stores one place's warnings, in memory and on disk. */
    fun put(context: Context, key: String, list: List<Warning>) {
        val entry = Entry(System.currentTimeMillis(), list)
        _byPlace.value = _byPlace.value + (key to entry)
        val json = JSONObject()
            .put("t", entry.time)
            .put("w", JSONArray(list.map { it.toJson() }))
        prefs(context).edit { putString(key, json.toString()) }
    }

    /** Drops one place's warnings (memory + disk) — the place was removed. */
    fun remove(context: Context, key: String) {
        _byPlace.value = _byPlace.value - key
        prefs(context).edit { remove(key) }
    }

    /** Returns the cached warnings when they are fresh enough, otherwise fetches them. */
    suspend fun refresh(context: Context, place: Place, maxAgeMs: Long = 25 * 60_000L): List<Warning> {
        val cached = get(context, place.key)
        val freshEnough = cached != null && System.currentTimeMillis() - cached.time < maxAgeMs
        if (freshEnough) return active(cached.warnings)
        return runCatching {
            WarningsApi.fetch(context, place).also { put(context, place.key, it) }
        }.getOrElse { cached?.warnings?.let(::active) ?: emptyList() }
    }

    /** Warnings whose expiry is still in the future (or unknown). */
    fun active(list: List<Warning>): List<Warning> =
        list.filter { it.expires == 0L || it.expires > System.currentTimeMillis() / 1000 }
}

/** The place an alert watches, plus the key notifications should open. */
private data class Target(val key: String, val place: Place)

object AlertEngine {
    /** A Kp estimate older than this cannot support an "aurora now" alert (see [isFreshKp]). */
    private const val KP_MAX_AGE_HOURS = 3L

    private fun Double.hasValue() = !isNaN()

    private fun formatter(settings: Settings, f: Forecast) = Fmt(settings, f.zone)

    /** Resolve the place a config points at ("auto" follows the app's selected place). */
    private fun targetPlace(context: Context, cfg: AlertConfig): Target? {
        val prefs = Prefs(context)
        // A config pointing at a removed saved place never resolved,
        // so the alert silently never fired. Migrate every config on
        // that dead key to "auto" and resolve as "auto" now, so this
        // very run already watches the selected place.
        val orphaned = cfg.location != "auto" && cfg.location != "current" &&
            prefs.places.none { it.key == cfg.location }
        if (orphaned) AlertPrefs.get(context).migrateLocationToAuto(cfg.location)
        val key = resolveKey(prefs, if (orphaned) "auto" else cfg.location)
        val place = ForecastRepo.resolve(context, key) ?: return null
        return Target(if (key == "current") "current" else place.key, place)
    }

    /** The place key a config points at ("auto" follows the app's selected place). */
    private fun resolveKey(prefs: Prefs, location: String): String =
        if (location == "auto") prefs.selection ?: "current" else location

    // ---- periodic watch

    /** The periodic background job's entry point. Never throws. */
    suspend fun runWatch(context: Context) {
        val alerts = AlertPrefs.get(context)
        alerts.prune()
        // Without the notification permission every watcher would fetch (Kp,
        // TLEs, forecast) every 30 min and throw the result away — the post
        // fails, nothing is marked, and the next run does it all again.
        // Skip the work, not the schedule: the periodic job keeps running,
        // so the watch resumes on its own as soon as permission is back.
        if (!Notifier.permitted(context)) return
        val settings = Prefs(context).settings.value
        val cfg = alerts.configs.value
        runWatchers(context, settings, cfg)
    }

    /** Runs each enabled watcher, never letting one failure stop the others. */
    private suspend fun runWatchers(context: Context, settings: Settings, cfg: Map<AlertType, AlertConfig>) {
        val watchers = listOf(
            AlertType.AURORA to suspend { checkAurora(context, settings, cfg.getValue(AlertType.AURORA)) },
            AlertType.DEW to suspend { checkDew(context, settings, cfg.getValue(AlertType.DEW)) },
            AlertType.ISS to suspend { checkIss(context, settings, cfg.getValue(AlertType.ISS)) },
        )
        watchers
            .filter { (type, _) -> cfg.getValue(type).enabled }
            .forEach { (_, run) -> runCatching { run() } }
    }

    // ---- satellite passes

    /**
     * ISS / Tiangong / Hubble watch: a visible pass starting within the next hour (or
     * already in progress — a watch run deferred by Doze must not lose a pass that is
     * still overhead), reaching at least [AlertConfig.threshold] degrees at its
     * highest point. The watch runs every 30 minutes, so the 60-minute window
     * always catches a pass that starts on schedule.
     */
    private suspend fun checkIss(context: Context, settings: Settings, cfg: AlertConfig) {
        val alerts = AlertPrefs.get(context)
        val target = targetPlace(context, cfg) ?: return
        val now = System.currentTimeMillis() / 1000
        val result = runCatching {
            Satellites.loadPasses(context, target.place.lat, target.place.lon, now, hoursAhead = 2)
        }.getOrNull() ?: return
        val zone = runCatching {
            ForecastRepo.get(context, target.place, maxAgeMs = 60 * 60_000L)?.zone
        }.getOrNull() ?: ZoneId.systemDefault()
        val fm = Fmt(settings, zone)
        notifyPasses(context, alerts, result.passes, target, fm, now, cfg.threshold)
        cancelEndedIssNotes(context, alerts, now)
    }

    /**
     * Cancels ISS notifications for passes that already ended. A visible
     * pass never lasts more than ~10 min above the horizon, so a note whose
     * pass started over 15 min ago is certainly stale; without this it
     * stayed in the shade until dismissed by hand. The pass list only
     * covers passes from now on, so the sent markers are the record of
     * what was posted.
     */
    private fun cancelEndedIssNotes(context: Context, alerts: AlertPrefs, now: Long) {
        for (key in alerts.sentKeys("iss:")) {
            val start = key.substringAfterLast(":").toLongOrNull() ?: continue
            if (start + 15 * 60 < now) Notifier.cancel(context, key)
        }
    }

    /**
     * Cancels the system notifications of the alert types that are
     * currently disabled. Called from [AlertScheduler.sync] (app open,
     * boot, settings change): disabling an alert used to leave its
     * notification in the shade forever, because nothing ever cancelled
     * it. A type whose place cannot be resolved is skipped — its key
     * cannot be known. Cancelling a notification that was never posted
     * is a no-op.
     */
    fun cancelDisabledNotes(context: Context) {
        val alerts = AlertPrefs.get(context)
        val known = knownPlaceKeys(context)
        for (type in AlertType.entries) {
            if (alerts.config(type).enabled) continue
            if (type == AlertType.ISS) {
                // One notification per pass, its key in the sent marker.
                for (key in alerts.sentKeys("iss:")) Notifier.cancel(context, key)
                continue
            }
            cancelKnownNotes(context, type, knownKeys = known)
        }
    }

    /** Cancela todas as notas de um lugar removido, de todos os tipos. */
    fun cancelNotesForPlace(context: Context, placeKey: String) {
        for (type in AlertType.entries) {
            if (type == AlertType.ISS) {
                for (key in AlertPrefs.get(context).sentKeys("iss:$placeKey:")) {
                    Notifier.cancel(context, key)
                }
            } else {
                Notifier.cancel(context, noteKey(type, placeKey))
                Notifier.cancel(context, "test:" + noteKey(type, placeKey))
                Notifier.cancel(context, noteKey(type, placeKey) + ":test")
            }
        }
    }

    /** A chave da notificação de [type] para um lugar. */
    private fun noteKey(type: AlertType, placeKey: String): String = when (type) {
        AlertType.AURORA -> "aurora:$placeKey"
        AlertType.DEW -> "dew:$placeKey"
        else -> "${type.name}:$placeKey"
    }

    /**
     * Cancela a notificação de [type] em todos os lugares conhecidos
     * (guardados + posição do aparelho). A chave leva o lugar onde a
     * nota foi posta: cancelar só o lugar resolvido agora deixava a
     * nota presa na barra quando o alerta mudava de lugar (ou o lugar
     * selecionado mudava) entre o envio e o cancelamento. Cancelar uma
     * chave nunca posta é um no-op. [exceptPlaceKey] poupa o lugar
     * atual quando a nota dele vai ser (re)posta já a seguir.
     */
    private fun knownPlaceKeys(context: Context): List<String> {
        val prefs = Prefs(context)
        return (prefs.places.map { it.key } + listOfNotNull(prefs.currentPlace?.key)).distinct()
    }

    private fun cancelKnownNotes(
        context: Context,
        type: AlertType,
        exceptPlaceKey: String? = null,
        knownKeys: List<String>? = null,
    ) {
        val keys = knownKeys ?: knownPlaceKeys(context)
        for (placeKey in keys) {
            if (placeKey == exceptPlaceKey) continue
            Notifier.cancel(context, noteKey(type, placeKey))
            Notifier.cancel(context, "test:" + noteKey(type, placeKey))
            Notifier.cancel(context, noteKey(type, placeKey) + ":test")
        }
    }

    /** Notifies about visible passes starting within the next hour, or still in progress. */
    private fun notifyPasses(
        context: Context,
        alerts: AlertPrefs,
        passes: List<Satellites.Pass>,
        target: Target,
        fm: Fmt,
        now: Long,
        minElevation: Double,
    ) {
        val horizon = now + 3600
        passes
            // end > now, not start > now: a run deferred past the start (Doze, no
            // network on the previous run) must still notify while the pass is
            // overhead. The dedupe key is the pass start, so a pass is still
            // notified at most once.
            .filter { it.end > now && it.start <= horizon && it.maxElevation >= minElevation }
            .forEach { pass -> notifyPass(context, alerts, pass, target, fm) }
    }

    /** Notifies about one pass, unless it was already sent. */
    private fun notifyPass(context: Context, alerts: AlertPrefs, pass: Satellites.Pass, target: Target, fm: Fmt) {
        // Com o lugar: a mesma passagem vista de outro lugar é outro
        // alerta (hora/elevação diferentes) — sem ele, mudar de lugar
        // ficava bloqueado pelo marcador do lugar anterior. O marcador
        // antigo (sem lugar) ainda conta, para a atualização não
        // duplicar uma passagem já avisada.
        val dedupe = "iss:${target.place.key}:${pass.satellite.name}:${pass.start}"
        if (alerts.wasSent(dedupe) || alerts.wasSent("iss:${pass.satellite.name}:${pass.start}")) return
        // Mark only when the notification was actually delivered: if the
        // user revoked the permission, the pass must stay eligible so a
        // later run can still notify about it once permission is back.
        if (Notifier.post(context, issNote(pass, target, fm))) alerts.markSent(dedupe)
    }

    private fun issNote(pass: Satellites.Pass, target: Target, fm: Fmt): Note {
        val satellite = pass.satellite.displayName
        val direction = WeatherInfo.compass(pass.maxAzimuth)
        val peak = pass.maxElevation.roundToInt()
        val note = Note(
            type = AlertType.ISS,
            key = "iss:${target.place.key}:${pass.satellite.name}:${pass.start}",
            title = L.s(R.string.a4alr_iss_title, satellite, target.place.name),
            text = L.s(R.string.a4alr_iss_text, fm.hour(pass.maxTime), peak, direction),
            bigText = L.s(R.string.a4alr_iss_big, fm.hour(pass.start), fm.hour(pass.end), fm.hour(pass.maxTime), peak, direction),
            placeKey = target.key,
            placeName = target.place.name,
            icon = R.drawable.ic_stat_star,
            open = "metric:SKY",
        )
        return note
    }

    // ---- daily alerts

    /**
     * Runs at the configured time. With [force] (the test button), thresholds are ignored
     * where it makes sense. Returns true when it notified, false when there was nothing to
     * say, null when the forecast could not be loaded.
     */
    suspend fun runDaily(context: Context, type: AlertType, force: Boolean = false): Boolean? {
        val cfg = AlertPrefs.get(context).config(type)
        if (!shouldRun(cfg, force)) return false
        // Same as the watch: without the permission the forecast fetch below
        // is wasted — the note could never be delivered — and the alarm only
        // fires once a day, so there is no later run to catch it anyway.
        // (The test button checks the permission itself before calling here.)
        if (!Notifier.permitted(context)) return false
        val alerts = AlertPrefs.get(context)
        val settings = Prefs(context).settings.value
        val target = targetPlace(context, cfg) ?: return false
        val forecast = ForecastRepo.get(context, target.place, maxAgeMs = 30 * 60_000L) ?: return null
        // Lugar + data no fuso do lugar: sem o lugar, mudar o alerta de
        // lugar no mesmo dia ficava bloqueado pelo marcador anterior; com
        // a data do aparelho, um lugar noutro fuso consumia o dia errado.
        val dedupe = "daily:${type.name}:${target.place.key}:${LocalDate.now(forecast.zone)}"
        if (!force && alerts.wasSent(dedupe)) return false
        val note = dailyNote(type, forecast, target, cfg, settings, force) ?: run {
            // DX (2026-12-10): hoje não há nada a dizer — remove a nota de
            // ontem, que tem a mesma chave e ficaria na barra para sempre.
            // Em todos os lugares conhecidos, não só neste (ver
            // cancelKnownNotes).
            if (!force) cancelKnownNotes(context, type)
            return false
        }
        if (!force) cancelKnownNotes(context, type, exceptPlaceKey = target.place.key)
        return deliver(alerts, dedupe, note, force, context)
    }

    /** A daily alert runs when it is enabled, or when the test button forces it. */
    private fun shouldRun(cfg: AlertConfig, force: Boolean): Boolean = cfg.enabled || force

    /** Posts a daily note, recording the dedupe marker unless forced. */
    private fun deliver(alerts: AlertPrefs, dedupe: String, note: Note, force: Boolean, context: Context): Boolean =
        run {
            // DX (2026-12-10): o teste usa uma chave própria ("…:test") —
            // com a chave real ele substituía a notificação verdadeira do
            // dia pelo conteúdo de teste (limites relaxados).
            val postNote = if (force) note.copy(key = "${note.key}:test") else note
            val delivered = Notifier.post(context = context, note = postNote)
            // Only consume the day's dedupe marker when the notification
            // was actually delivered; otherwise the alert stays eligible
            // for a later run instead of being lost for the whole day.
            if (!force && delivered) alerts.markSent(dedupe)
            delivered
        }

    private fun dailyNote(
        type: AlertType,
        f: Forecast,
        target: Target,
        cfg: AlertConfig,
        settings: Settings,
        force: Boolean,
    ): Note? {
        val fm = formatter(settings, f)
        val base = Note(
            type = type,
            key = "${type.name}:${target.place.key}",
            title = "",
            text = "",
            placeKey = target.key,
            placeName = target.place.name,
        )
        return dailyNoteFor(type, f, target, base, fm, cfg, force)
    }

    /** Dispatches a daily alert to the note builder for its type. */
    private fun dailyNoteFor(
        type: AlertType,
        f: Forecast,
        target: Target,
        base: Note,
        fm: Fmt,
        cfg: AlertConfig,
        force: Boolean,
    ): Note? = when (type) {
        AlertType.METEOR -> meteorNote(f, target, base, fm, force)
        AlertType.ECLIPSE -> eclipseNote(f, base, fm, force)
        AlertType.MILKYWAY -> milkyWayNote(f, base, fm, force)
        AlertType.STARGAZING -> stargazingNote(f, base, fm, cfg, force)
        AlertType.ISS, AlertType.AURORA, AlertType.DEW -> null
    }

    private fun meteorNote(f: Forecast, target: Target, base: Note, fm: Fmt, force: Boolean): Note? {
        val today = LocalDate.now(f.zone)
        val (shower, peakDate) = MeteorShowers.nextPeak(today) ?: return null
        val daysUntil = ChronoUnit.DAYS.between(today, peakDate)
        if (daysUntil !in 0..1 && !force) return null
        val peakEvening = peakDate.atTime(21, 0).atZone(f.zone).toEpochSecond()
        val moonIllum = Astro.moonState(peakEvening, target.place.lat, target.place.lon).illumination
        val zhr = shower.zhr?.toString() ?: L.s(R.string.al_meteor_zhr_var)
        val titleRes = if (daysUntil == 0L) R.string.al_meteor_title_tonight else R.string.al_meteor_title_tomorrow
        val note = base.copy(
            title = L.s(titleRes, L.s(shower.nameRes)),
            text = L.s(R.string.al_meteor_text, zhr, pctOf(moonIllum)),
            icon = R.drawable.ic_stat_star,
            open = "metric:SKY",
        )
        return note
    }

    private fun eclipseNote(f: Forecast, base: Note, fm: Fmt, force: Boolean): Note? {
        val today = LocalDate.now(f.zone)
        // Local date of the maximum in the place's zone, derived from the real
        // instant (Eclipses.localDate) — not the UTC table date. Same fix as
        // Eclipses.upcoming(): e.g. S06 peaks 2028-07-22 02:55 UTC, which is
        // 2028-07-21 23:55 in São Paulo; filtering on the UTC date would list
        // it on 22 Jul after it had already happened and say "hoje" wrongly.
        val next = Eclipses.ALL
            .filter { it.visibleBrazil && !Eclipses.localDate(it, f.zone).isBefore(today) }
            .minByOrNull { Eclipses.maxUtcEpoch(it) } ?: return null
        val localDate = Eclipses.localDate(next, f.zone)
        val daysUntil = ChronoUnit.DAYS.between(today, localDate)
        val kind = L.s(next.kind.labelRes)
        val typeLabel = L.s(next.type.labelRes)
        if (daysUntil > 1) {
            // Too far away for the eve/day reminder; the test button shows the next one instead.
            if (!force) return null
            return base.copy(
                title = L.s(R.string.a4alr_eclipse_next_title),
                text = L.s(R.string.a4alr_eclipse_next_text, kind, typeLabel, fm.shortDate(localDate)),
                icon = R.drawable.ic_stat_moon,
                open = "metric:SKY",
            )
        }
        val maxEpoch = Eclipses.maxUtcEpoch(next)
        val localNote = if (Locale.getDefault().language == "pt") next.brazilNotePt else next.brazilNoteEn
        val titleRes = if (daysUntil == 0L) R.string.a4alr_eclipse_title_today else R.string.a4alr_eclipse_title_tomorrow
        val big = L.s(R.string.a4alr_eclipse_big, kind, typeLabel, fm.hour(maxEpoch)) +
            if (localNote.isNotBlank()) "\n\n$localNote" else ""
        val note = base.copy(
            title = L.s(titleRes, kind),
            text = L.s(R.string.a4alr_eclipse_text, typeLabel, fm.hour(maxEpoch)),
            bigText = big,
            icon = R.drawable.ic_stat_moon,
            open = "metric:SKY",
        )
        return note
    }

    private fun milkyWayNote(f: Forecast, base: Note, fm: Fmt, force: Boolean): Note? {
        val tonight = Insights.milkyWay(f)
        if (tonight == null) {
            // No window tonight; the test button says when the next one is.
            if (!force) return null
            val next = Insights.milkyWayNext(f)
            return base.copy(
                title = L.s(R.string.a4alr_mw_none_title),
                text = next?.let { L.s(R.string.a4alr_mw_next, fm.shortDate(it.first)) }
                    ?: L.s(R.string.a4alr_mw_next_none),
                icon = R.drawable.ic_stat_moon,
                open = "metric:SKY",
            )
        }
        // The window is astronomical only: it says nothing about the weather.
        // Under a closed sky the galactic centre is invisible, so a "Via
        // Láctea hoje à noite" notification would promise what the user
        // cannot see. Same 70% line the sentence itself uses for "cloudy"
        // (d_mw_cloudy). NaN (no cloud data) is not >= 70, so a forecast
        // without cloud cover still notifies.
        if (!force && tonight.cloud >= 70.0) return null
        val note = base.copy(
            title = L.s(R.string.a4alr_mw_title, fm.hour(tonight.window.start), fm.hour(tonight.window.end)),
            text = tonight.sentence,
            bigText = L.s(R.string.a4alr_mw_big, fm.hour(tonight.window.best)) + "\n\n" + tonight.sentence,
            icon = R.drawable.ic_stat_moon,
            open = "metric:SKY",
        )
        return note
    }

    private fun stargazingNote(f: Forecast, base: Note, fm: Fmt, cfg: AlertConfig, force: Boolean): Note? {
        val tonight = Insights.stargazing(f) ?: return null
        if (tonight.score < cfg.threshold && !force) return null
        val note = base.copy(
            title = L.s(R.string.a4alr_star_title, tonight.rating, tonight.score),
            text = tonight.sentence,
            bigText = L.s(R.string.a4alr_star_big, tonight.score, fm.hour(tonight.best)) + "\n\n" + tonight.sentence,
            icon = R.drawable.ic_stat_star,
            open = "metric:SKY",
        )
        return note
    }

    // ---- aurora

    /** Aurora watch: Kp from SWPC, once per day per place, when a storm reaches this latitude. */
    private suspend fun checkAurora(context: Context, settings: Settings, cfg: AlertConfig) {
        val alerts = AlertPrefs.get(context)
        val target = targetPlace(context, cfg) ?: return
        // Data no fuso do lugar (da previsão em cache; sem cache, o do
        // aparelho): "uma vez por dia" é o dia de lá, não o daqui.
        val zone = ForecastRepo.cached(context, target.place)?.zone ?: ZoneId.systemDefault()
        val dedupe = "aurora:${target.place.key}:${LocalDate.now(zone)}"
        if (alerts.wasSent(dedupe)) return
        val note = auroraNote(context, target, settings) ?: run {
            // DX (2026-12-10): sem aurora hoje — remove a nota de um dia
            // anterior, que tem a mesma chave e ficaria na barra para sempre.
            cancelKnownNotes(context, AlertType.AURORA)
            return
        }
        cancelKnownNotes(context, AlertType.AURORA, exceptPlaceKey = target.place.key)
        postNote(context, alerts, dedupe, note)
    }

    /** Posts the notification, recording the dedupe marker only when it was actually delivered. */
    private fun postNote(context: Context, alerts: AlertPrefs, dedupe: String, note: Note) {
        if (Notifier.post(context = context, note = note)) alerts.markSent(dedupe)
    }

    /** A Kp estimate older than [KP_MAX_AGE_HOURS] cannot support an "aurora now"
     * alert. kpNow() falls back to the last known value however old when
     * offline, so without this a storm cached days ago would fire one false
     * aurora alert per day (the dedupe is once per day per place) until the
     * network came back. Delegates to [SpaceWeather.isFreshTimeTag], which
     * parses the real SWPC tag format ("2026-12-09T23:37:00", with T and no
     * offset) — the previous local parse only tried the space-separated
     * format and Instant.parse, both of which fail on the real tag, so every
     * Kp counted as fresh and the guard never blocked anything. An unparsable
     * tag cannot prove staleness, so it stays eligible. */
    private fun isFreshKp(kp: KpNow): Boolean =
        SpaceWeather.isFreshTimeTag(kp.timeTag, KP_MAX_AGE_HOURS)

    /** True when a Kp value exists but is too old to support an aurora alert
     * (the test button's "nothing to report" would otherwise blame the
     * threshold for what is really stale data). */
    private suspend fun isStaleKp(context: Context): Boolean {
        val kp = SpaceWeather.kpNow(context) ?: return false
        return !isFreshKp(kp)
    }

    private suspend fun auroraNote(context: Context, target: Target, settings: Settings): Note? {
        val kp = SpaceWeather.kpNow(context) ?: return null
        if (!isFreshKp(kp)) return null
        if (kp.kp < SpaceWeather.auroraThreshold(target.place.lat)) return null
        val kpText = String.format(Locale.US, "%.1f", kp.kp)
        val note = Note(
            type = AlertType.AURORA,
            key = "aurora:${target.place.key}",
            title = L.s(R.string.al_aurora_title, kpText),
            text = L.s(R.string.al_aurora_text, kpText, target.place.name),
            placeKey = target.key,
            placeName = target.place.name,
            icon = R.drawable.ic_stat_moon,
            open = "metric:SKY",
        )
        return note
    }

    // ---- dew on the lens

    /** Dew watch: temperature within ~2.5 °C of the dew point during the night, at most once per night. */
    private suspend fun checkDew(context: Context, settings: Settings, cfg: AlertConfig) {
        val alerts = AlertPrefs.get(context)
        val target = targetPlace(context, cfg) ?: return
        val f = ForecastRepo.get(context, target.place) ?: return
        // The night is keyed by the evening it started on, so a check after midnight still counts as the same night.
        val nowLocal = Instant.now().atZone(f.zone)
        val night = if (nowLocal.hour < 12) nowLocal.toLocalDate().minusDays(1) else nowLocal.toLocalDate()
        val dedupe = "dew:${target.place.key}:$night"
        if (alerts.wasSent(dedupe)) return
        val note = dewNote(f, target, cfg, settings) ?: run {
            // DX (2026-12-10): sem orvalho esta noite — remove a nota de
            // uma noite anterior, que tem a mesma chave e ficaria na barra
            // para sempre.
            cancelKnownNotes(context, AlertType.DEW)
            return
        }
        cancelKnownNotes(context, AlertType.DEW, exceptPlaceKey = target.place.key)
        postNote(context, alerts, dedupe, note)
    }

    /** The night hour with the smallest temperature minus dew-point spread, if it is below the threshold. */
    private fun dewNote(f: Forecast, target: Target, cfg: AlertConfig, settings: Settings): Note? {
        val fm = formatter(settings, f)
        // HH (2026-12-10): era f.current.time (hora do modelo) — com a
        // previsão desatualizada, a "pior" hora de orvalho podia ser uma
        // hora já passada e a nota citava uma hora passada. O relógio do
        // aparelho define a janela; os 30 min para trás cobrem a
        // granularidade horária da previsão.
        val now = System.currentTimeMillis() / 1000
        val windowEnd = now + cfg.lookahead.coerceIn(3, 24) * 3600
        val nightHours = f.hourlyAll.filter { hour ->
            hour.time in (now - 1800) until windowEnd && !hour.isDay &&
                hour.temp.hasValue() && hour.dewPoint.hasValue()
        }
        val worst = nightHours.minByOrNull { it.temp - it.dewPoint } ?: return null
        val spread = worst.temp - worst.dewPoint
        if (spread >= cfg.threshold) return null
        // A spread is a temperature *difference*: convert the unit, don't convert the value as a temperature.
        val spreadText = if (settings.tempUnit == TempUnit.F) {
            "${(spread * 9.0 / 5.0).roundToInt()} °F"
        } else {
            "${spread.roundToInt()} °C"
        }
        val note = Note(
            type = AlertType.DEW,
            key = "dew:${target.place.key}",
            title = L.s(R.string.a3feat_dew_title, spreadText),
            text = L.s(R.string.a3feat_dew_text, fm.hour(worst.time)),
            bigText = L.s(R.string.a3feat_dew_how),
            placeKey = target.key,
            placeName = target.place.name,
            icon = R.drawable.ic_w_drop,
            open = "metric:HUMIDITY",
        )
        return note
    }

    // ---- test button

    /** The "send test notification" button: the real content now, thresholds relaxed. */
    suspend fun test(context: Context, type: AlertType): String? {
        // Sem a permissão, o Notifier descarta a notificação em silêncio —
        // sem este guarda, o botão dizia "Enviada" e nada chegava.
        if (!Notifier.permitted(context)) return L.s(R.string.al_test_no_permission)
        val cfg = AlertPrefs.get(context).config(type)
        val settings = Prefs(context).settings.value
        val outcome = when (type) {
            AlertType.AURORA -> {
                val target = targetPlace(context, cfg) ?: return L.s(R.string.al_test_choose_place)
                val real = auroraNote(context, target, settings)
                val fallback = if (real == null && isStaleKp(context)) {
                    // The Kp is too old to say anything about the aurora: say so,
                    // instead of "nothing to report", which would blame the threshold.
                    Note(
                        type = AlertType.AURORA,
                        key = "aurora:${target.place.key}",
                        title = L.s(R.string.dt_aurora_stale),
                        text = L.s(R.string.al_test_aurora_stale_text),
                        placeKey = target.key,
                        placeName = target.place.name,
                    )
                } else {
                    Note(
                        type = AlertType.AURORA,
                        key = "aurora:${target.place.key}",
                        title = L.s(R.string.al_test_nothing_title),
                        text = L.s(R.string.al_test_nothing_text),
                        placeKey = target.key,
                        placeName = target.place.name,
                    )
                }
                // DX (2026-12-10): o teste usa uma chave própria ("test:…") —
                // com a chave real ele substituía a notificação verdadeira
                // da aurora pelo conteúdo de teste ("Nada a informar").
                Notifier.post(context, (real ?: fallback).copy(log = false, key = "test:aurora:${target.place.key}"))
                null
            }
            AlertType.DEW -> {
                val target = targetPlace(context, cfg) ?: return L.s(R.string.al_test_choose_place)
                val f = ForecastRepo.get(context, target.place, 5 * 60_000L)
                    ?: return L.s(R.string.al_test_load_failed)
                val real = dewNote(f, target, cfg, settings)
                val fallback = Note(
                    type = AlertType.DEW,
                    key = "dew:${target.place.key}",
                    title = L.s(R.string.al_test_nothing_title),
                    text = L.s(R.string.al_test_nothing_text),
                    placeKey = target.key,
                    placeName = target.place.name,
                )
                // DX (2026-12-10): chave própria de teste, como na aurora —
                // a chave real substituía a notificação verdadeira de orvalho.
                Notifier.post(context, (real ?: fallback).copy(log = false, key = "test:dew:${target.place.key}"))
                null
            }
            AlertType.ISS -> {
                val target = targetPlace(context, cfg) ?: return L.s(R.string.al_test_choose_place)
                val now = System.currentTimeMillis() / 1000
                val result = runCatching {
                    Satellites.loadPasses(context, target.place.lat, target.place.lon, now, hoursAhead = 48)
                }.getOrNull()
                val pass = result?.passes?.firstOrNull { it.maxElevation >= cfg.threshold }
                val zone = runCatching {
                    ForecastRepo.get(context, target.place, maxAgeMs = 5 * 60_000L)?.zone
                }.getOrNull() ?: ZoneId.systemDefault()
                val fm = Fmt(settings, zone)
                val fallback = Note(
                    type = AlertType.ISS,
                    key = "iss:${target.place.key}",
                    title = L.s(R.string.al_test_nothing_title),
                    text = L.s(R.string.al_test_nothing_text),
                    placeKey = target.key,
                    placeName = target.place.name,
                )
                val note = if (pass != null) issNote(pass, target, fm) else fallback
                // DX (2026-12-10): chave própria de teste — com a chave real
                // da passagem, o teste deixava na barra uma notificação de
                // uma passagem até 48 h à frente, que o watch depois
                // republicava sem voltar a avisar.
                Notifier.post(context, note.copy(log = false, key = "test:iss:${target.place.key}"))
                null
            }
            else -> testDaily(context, type)
        }
        return outcome
    }

    /** Tests a daily alert by running it with thresholds relaxed. */
    private suspend fun testDaily(context: Context, type: AlertType): String? {
        val outcome = runDaily(context, type, force = true)
        return describeOutcome(outcome)
    }

    /** The test button's message for a daily run's outcome. */
    private fun describeOutcome(outcome: Boolean?): String? =
        if (outcome == true) null
        else if (outcome == false) L.s(R.string.al_test_nothing_now)
        else L.s(R.string.al_test_load_failed)
}

/** "Tue 14:00", or just "14:00" when it is today. */
fun Fmt.dayTime(epoch: Long): String {
    val date = localDate(epoch)
    val today = LocalDate.now(zone)
    return if (date == today) time(epoch) else "${dayName(date, today)} ${time(epoch)}"
}
