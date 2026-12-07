package dev.vis.weather.alerts

import android.content.Context
import androidx.core.content.edit
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.data.Astro
import dev.vis.weather.data.Eclipses
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.Insights
import dev.vis.weather.data.MeteorShowers
import dev.vis.weather.data.Place
import dev.vis.weather.data.Prefs
import dev.vis.weather.data.Satellites
import dev.vis.weather.data.Settings
import dev.vis.weather.data.SpaceWeather
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.ui.detail.pctOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/** Last known warnings per place, shared by the app (banners) and the background job (notifications). */
object WarningStore {
    data class Entry(val time: Long, val warnings: List<Warning>)

    private val _byPlace = MutableStateFlow<Map<String, Entry>>(emptyMap())
    val byPlace: StateFlow<Map<String, Entry>> = _byPlace.asStateFlow()

    private fun sp(c: Context) = c.getSharedPreferences("warnings", Context.MODE_PRIVATE)

    fun get(context: Context, key: String): Entry? {
        _byPlace.value[key]?.let { return it }
        val s = sp(context).getString(key, null) ?: return null
        return runCatching {
            val o = JSONObject(s)
            val a = o.getJSONArray("w")
            Entry(o.getLong("t"), (0 until a.length()).map { Warning.fromJson(a.getJSONObject(it)) })
        }.getOrNull()?.also { _byPlace.value = _byPlace.value + (key to it) }
    }

    fun put(context: Context, key: String, list: List<Warning>) {
        val e = Entry(System.currentTimeMillis(), list)
        _byPlace.value = _byPlace.value + (key to e)
        sp(context).edit { putString(key, JSONObject().put("t", e.time).put("w", JSONArray(list.map { it.toJson() })).toString()) }
    }

    /** Fetch if older than [maxAgeMs]; returns the cached list on failure. */
    suspend fun refresh(context: Context, place: Place, maxAgeMs: Long = 25 * 60_000L): List<Warning> {
        val cached = get(context, place.key)
        if (cached != null && System.currentTimeMillis() - cached.time < maxAgeMs) return active(cached.warnings)
        return runCatching { WarningsApi.fetch(context, place).also { put(context, place.key, it) } }
            .getOrElse { cached?.warnings?.let(::active) ?: emptyList() }
    }

    fun active(list: List<Warning>): List<Warning> {
        val now = System.currentTimeMillis() / 1000
        return list.filter { it.expires == 0L || it.expires > now }
    }
}

object AlertEngine {
    private fun Double.ok() = !isNaN()

    private fun fmt(settings: Settings, f: Forecast) = Fmt(settings, f.zone)

    private fun targetPlace(context: Context, cfg: AlertConfig): Pair<String, Place>? {
        val prefs = Prefs(context)
        val key = if (cfg.location == "auto") prefs.selection ?: "current" else cfg.location
        val place = ForecastRepo.resolve(context, key) ?: return null
        return (if (key == "current") "current" else place.key) to place
    }

    // ================================================================ periodic watch

    /** Run by the periodic background job. Never throws. */
    suspend fun runWatch(context: Context) {
        val alerts = AlertPrefs.get(context)
        val settings = Prefs(context).settings.value
        val cfg = alerts.configs.value
        alerts.prune()

        runCatching { if (cfg.getValue(AlertType.AURORA).enabled) checkAurora(context, settings, cfg.getValue(AlertType.AURORA)) }
        runCatching { if (cfg.getValue(AlertType.DEW).enabled) checkDew(context, settings, cfg.getValue(AlertType.DEW)) }
        runCatching { if (cfg.getValue(AlertType.ISS).enabled) checkIss(context, settings, cfg.getValue(AlertType.ISS)) }
    }

    // ---- satellite passes

    /**
     * ISS / Tiangong / Hubble watch: a visible pass starting within the next hour,
     * reaching at least [AlertConfig.threshold] degrees at its highest point.
     * The watch runs every 30 minutes, so the 60-minute window always catches a pass.
     */
    private suspend fun checkIss(context: Context, settings: Settings, cfg: AlertConfig) {
        val alerts = AlertPrefs.get(context)
        val (key, place) = targetPlace(context, cfg) ?: return
        val now = System.currentTimeMillis() / 1000
        val result = runCatching { Satellites.loadPasses(context, place.lat, place.lon, now, hoursAhead = 2) }.getOrNull() ?: return
        val zone = runCatching { ForecastRepo.get(context, place, maxAgeMs = 60 * 60_000L)?.zone }.getOrNull() ?: ZoneId.systemDefault()
        val fm = Fmt(settings, zone)
        val horizon = now + 3600
        for (pass in result.passes) {
            if (pass.start <= now || pass.start > horizon) continue
            if (pass.maxElevation < cfg.threshold) continue
            val dedupe = "iss:${pass.satellite.name}:${pass.start}"
            if (alerts.wasSent(dedupe)) continue
            alerts.markSent(dedupe)
            Notifier.post(context, issNote(pass, key, place, fm))
        }
    }

    private fun issNote(pass: Satellites.Pass, key: String, place: Place, fm: Fmt): Note {
        val sat = pass.satellite.displayName
        return Note(
            AlertType.ISS, "iss:${pass.satellite.name}:${pass.start}",
            L.s(R.string.a4alr_iss_title, sat, place.name),
            L.s(R.string.a4alr_iss_text, fm.hour(pass.maxTime), pass.maxElevation.roundToInt(), WeatherInfo.compass(pass.maxAzimuth)),
            bigText = L.s(R.string.a4alr_iss_big, fm.hour(pass.start), fm.hour(pass.end), fm.hour(pass.maxTime), pass.maxElevation.roundToInt(), WeatherInfo.compass(pass.maxAzimuth)),
            placeKey = key, placeName = place.name,
            icon = R.drawable.ic_stat_star, open = "metric:SKY",
        )
    }

    // ================================================================ daily alerts

    /**
     * Run at the configured time. When [force] (test button), thresholds are ignored where it makes sense.
     * Returns true if notified, false if there was nothing to say, null if the forecast couldn't be loaded.
     */
    suspend fun runDaily(context: Context, type: AlertType, force: Boolean = false): Boolean? {
        val alerts = AlertPrefs.get(context)
        val cfg = alerts.config(type)
        if (!cfg.enabled && !force) return false
        val settings = Prefs(context).settings.value
        val (key, place) = targetPlace(context, cfg) ?: return false
        val f = ForecastRepo.get(context, place, maxAgeMs = 30 * 60_000L) ?: return null
        val day = LocalDate.now()
        val dedupe = "daily:${type.name}:$day"
        if (!force && alerts.wasSent(dedupe)) return false
        val note = dailyNote(type, f, key, place, cfg, settings, force) ?: return false
        if (!force) alerts.markSent(dedupe)
        Notifier.post(context, note)
        return true
    }

    private fun dailyNote(
        type: AlertType, f: Forecast, key: String, place: Place, cfg: AlertConfig, settings: Settings, force: Boolean,
    ): Note? {
        val fm = fmt(settings, f)
        val base = Note(type, "${type.name}:${place.key}", "", "", placeKey = key, placeName = place.name)
        return when (type) {
            AlertType.METEOR -> {
                val todayDate = LocalDate.now(f.zone)
                val (shower, peakDate) = MeteorShowers.nextPeak(todayDate) ?: return null
                val daysUntil = ChronoUnit.DAYS.between(todayDate, peakDate)
                if (daysUntil !in 0..1 && !force) return null
                val moonIllum = Astro.moonState(peakDate.atTime(21, 0).atZone(f.zone).toEpochSecond(), place.lat, place.lon).illumination
                val zhr = shower.zhr?.toString() ?: L.s(R.string.al_meteor_zhr_var)
                val title = if (daysUntil == 0L) L.s(R.string.al_meteor_title_tonight, L.s(shower.nameRes))
                else L.s(R.string.al_meteor_title_tomorrow, L.s(shower.nameRes))
                base.copy(
                    title = title,
                    text = L.s(R.string.al_meteor_text, zhr, pctOf(moonIllum)),
                    icon = R.drawable.ic_stat_star, open = "metric:SKY",
                )
            }
            AlertType.ECLIPSE -> {
                val todayDate = LocalDate.now(f.zone)
                val next = Eclipses.ALL.filter { it.visibleBrazil && !it.date.isBefore(todayDate) }.minByOrNull { it.date } ?: return null
                val daysUntil = ChronoUnit.DAYS.between(todayDate, next.date)
                val kind = L.s(next.kind.labelRes)
                val typeLabel = L.s(next.type.labelRes)
                if (daysUntil > 1) {
                    // Too far away for the eve/day reminder; the test button shows the next one instead.
                    if (!force) return null
                    base.copy(
                        title = L.s(R.string.a4alr_eclipse_next_title),
                        text = L.s(R.string.a4alr_eclipse_next_text, kind, typeLabel, fm.shortDate(next.date)),
                        icon = R.drawable.ic_stat_moon, open = "metric:SKY",
                    )
                } else {
                    val maxEpoch = Eclipses.maxUtcEpoch(next)
                    val note = if (Locale.getDefault().language == "pt") next.brazilNotePt else next.brazilNoteEn
                    val big = L.s(R.string.a4alr_eclipse_big, kind, typeLabel, fm.hour(maxEpoch)) +
                        if (note.isNotBlank()) "\n\n$note" else ""
                    base.copy(
                        title = L.s(if (daysUntil == 0L) R.string.a4alr_eclipse_title_today else R.string.a4alr_eclipse_title_tomorrow, kind),
                        text = L.s(R.string.a4alr_eclipse_text, typeLabel, fm.hour(maxEpoch)),
                        bigText = big,
                        icon = R.drawable.ic_stat_moon, open = "metric:SKY",
                    )
                }
            }
            AlertType.MILKYWAY -> {
                val mw = Insights.milkyWay(f)
                if (mw == null) {
                    // No window tonight; the test button says when the next one is.
                    if (!force) return null
                    val next = Insights.milkyWayNext(f)
                    base.copy(
                        title = L.s(R.string.a4alr_mw_none_title),
                        text = next?.let { L.s(R.string.a4alr_mw_next, fm.shortDate(it.first)) } ?: L.s(R.string.a4alr_mw_next_none),
                        icon = R.drawable.ic_stat_moon, open = "metric:SKY",
                    )
                } else {
                    base.copy(
                        title = L.s(R.string.a4alr_mw_title, fm.hour(mw.window.start), fm.hour(mw.window.end)),
                        text = mw.sentence,
                        bigText = L.s(R.string.a4alr_mw_big, fm.hour(mw.window.best)) + "\n\n" + mw.sentence,
                        icon = R.drawable.ic_stat_moon, open = "metric:SKY",
                    )
                }
            }
            AlertType.STARGAZING -> {
                val sg = Insights.stargazing(f) ?: return null
                if (sg.score < cfg.threshold && !force) return null
                base.copy(
                    title = L.s(R.string.a4alr_star_title, sg.rating, sg.score),
                    text = sg.sentence,
                    bigText = L.s(R.string.a4alr_star_big, sg.score, fm.hour(sg.best)) + "\n\n" + sg.sentence,
                    icon = R.drawable.ic_stat_star, open = "metric:SKY",
                )
            }
            else -> null
        }
    }

    /** Aurora watch: Kp from SWPC, once per day per place, when a storm reaches this latitude. */
    private suspend fun checkAurora(context: Context, settings: Settings, cfg: AlertConfig, force: Boolean = false) {
        val alerts = AlertPrefs.get(context)
        val (key, place) = targetPlace(context, cfg) ?: return
        val day = LocalDate.now()
        val dedupe = "aurora:${place.key}:$day"
        if (!force && alerts.wasSent(dedupe)) return
        val note = auroraNote(context, key, place, settings) ?: return
        if (!force) alerts.markSent(dedupe)
        Notifier.post(context, note)
    }

    private suspend fun auroraNote(context: Context, key: String, place: Place, settings: Settings): Note? {
        val kp = SpaceWeather.kpNow(context) ?: return null
        val threshold = SpaceWeather.auroraThreshold(place.lat)
        if (kp.kp < threshold) return null
        val kpText = String.format(Locale.US, "%.1f", kp.kp)
        return Note(
            AlertType.AURORA, "aurora:${place.key}",
            L.s(R.string.al_aurora_title, kpText),
            L.s(R.string.al_aurora_text, kpText, place.name),
            placeKey = key, placeName = place.name,
            icon = R.drawable.ic_stat_moon, open = "metric:SKY",
        )
    }

    // ---- dew on the lens

    /** Dew watch: temperature within ~2.5 °C of the dew point during the night, at most once per night. */
    private suspend fun checkDew(context: Context, settings: Settings, cfg: AlertConfig) {
        val alerts = AlertPrefs.get(context)
        val (key, place) = targetPlace(context, cfg) ?: return
        val f = ForecastRepo.get(context, place) ?: return
        // The night is keyed by the evening it started on, so a check after midnight still counts as the same night.
        val nowLocal = Instant.now().atZone(f.zone)
        val night = if (nowLocal.hour < 12) nowLocal.toLocalDate().minusDays(1) else nowLocal.toLocalDate()
        val dedupe = "dew:${place.key}:$night"
        if (alerts.wasSent(dedupe)) return
        val note = dewNote(f, key, place, cfg, settings) ?: return
        alerts.markSent(dedupe)
        Notifier.post(context, note)
    }

    /** The night hour with the smallest temperature minus dew-point spread, if it is below the threshold. */
    private fun dewNote(f: Forecast, key: String, place: Place, cfg: AlertConfig, settings: Settings): Note? {
        val fm = fmt(settings, f)
        val now = f.current.time
        val nightHours = f.hourlyAll.filter {
            it.time >= now - 1800 && it.time < now + cfg.lookahead.coerceIn(3, 24) * 3600 &&
                !it.isDay && it.temp.ok() && it.dewPoint.ok()
        }
        val worst = nightHours.minByOrNull { it.temp - it.dewPoint } ?: return null
        val spread = worst.temp - worst.dewPoint
        if (spread >= cfg.threshold) return null
        // A spread is a temperature *difference*: convert the unit, don't convert the value as a temperature.
        val spreadText = if (settings.tempUnit == dev.vis.weather.data.TempUnit.F) {
            "${(spread * 9.0 / 5.0).roundToInt()} °F"
        } else {
            "${spread.roundToInt()} °C"
        }
        return Note(
            AlertType.DEW, "dew:${place.key}",
            L.s(R.string.a3feat_dew_title, spreadText),
            L.s(R.string.a3feat_dew_text, fm.hour(worst.time)),
            bigText = L.s(R.string.a3feat_dew_how),
            placeKey = key, placeName = place.name,
            icon = R.drawable.ic_w_drop, open = "metric:HUMIDITY",
        )
    }

    /** "Send test notification": the real content now, with thresholds relaxed. */
    suspend fun test(context: Context, type: AlertType): String? {
        val settings = Prefs(context).settings.value
        val cfg = AlertPrefs.get(context).config(type)
        return when (type) {
            AlertType.AURORA -> {
                val (key, place) = targetPlace(context, cfg) ?: return L.s(R.string.al_test_choose_place)
                val note = auroraNote(context, key, place, settings)
                Notifier.post(
                    context,
                    (note ?: Note(AlertType.AURORA, "aurora:${place.key}", L.s(R.string.al_test_nothing_title), L.s(R.string.al_test_nothing_text), placeKey = key, placeName = place.name)).copy(log = false),
                )
                null
            }
            AlertType.DEW -> {
                val (key, place) = targetPlace(context, cfg) ?: return L.s(R.string.al_test_choose_place)
                val f = ForecastRepo.get(context, place, 5 * 60_000L) ?: return L.s(R.string.al_test_load_failed)
                val note = dewNote(f, key, place, cfg, settings)
                Notifier.post(
                    context,
                    (note ?: Note(AlertType.DEW, "dew:${place.key}", L.s(R.string.al_test_nothing_title), L.s(R.string.al_test_nothing_text), placeKey = key, placeName = place.name)).copy(log = false),
                )
                null
            }
            AlertType.ISS -> {
                val (key, place) = targetPlace(context, cfg) ?: return L.s(R.string.al_test_choose_place)
                val now = System.currentTimeMillis() / 1000
                val result = runCatching { Satellites.loadPasses(context, place.lat, place.lon, now, hoursAhead = 48) }.getOrNull()
                val pass = result?.passes?.firstOrNull { it.maxElevation >= cfg.threshold }
                val zone = runCatching { ForecastRepo.get(context, place, maxAgeMs = 5 * 60_000L)?.zone }.getOrNull() ?: ZoneId.systemDefault()
                val fm = Fmt(settings, zone)
                Notifier.post(
                    context,
                    (pass?.let { issNote(it, key, place, fm) }
                        ?: Note(AlertType.ISS, "iss:${place.key}", L.s(R.string.al_test_nothing_title), L.s(R.string.al_test_nothing_text), placeKey = key, placeName = place.name)).copy(log = false),
                )
                null
            }
            else -> when (runDaily(context, type, force = true)) {
                true -> null
                false -> L.s(R.string.al_test_nothing_now)
                null -> L.s(R.string.al_test_load_failed)
            }
        }
    }
}

/** "Tue 14:00" or "14:00" today. */
fun Fmt.dayTime(epoch: Long): String {
    val d = localDate(epoch)
    val today = LocalDate.now(zone)
    return if (d == today) time(epoch) else "${dayName(d, today)} ${time(epoch)}"
}
