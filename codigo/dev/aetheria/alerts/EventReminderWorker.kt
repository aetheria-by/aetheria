package dev.aetheria.alerts

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.Eclipses
import dev.aetheria.data.EventKind
import dev.aetheria.data.Events
import dev.aetheria.data.ForecastRepo
import dev.aetheria.data.MeteorShowers
import dev.aetheria.data.SkyEvent
import dev.aetheria.data.Prefs
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Event reminders (events calendar): every 6 hours, check the events of
 * the next 24 hours. For each event the user asked to be reminded of that
 * has not been notified yet, post one notification and mark it notified,
 * so it never fires twice. ISS passes are not covered here — the ISS alert
 * already watches them.
 */
class EventReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val prefs = Prefs(ctx)
        // Same place the Events screen shows: the selected place ("auto"
        // follows Prefs.selection), not just the first saved place — a
        // reminder set for another city must be computed for that city.
        // Falls back to the old resolution when nothing is selected.
        val place = ForecastRepo.resolve(ctx, "auto")
            ?: prefs.places.firstOrNull()
            ?: prefs.currentPlace
            ?: return Result.success()
        // The place's own time zone, from the cached forecast (the
        // Open-Meteo "timezone" field, parsed by WeatherApi.zoneOf) — no
        // network, no new persistence. The screen builds reminder ids
        // from local dates in forecast.zone, so computing them in
        // ZoneId.systemDefault() here made the ids differ whenever the
        // device zone was not the place zone (opposition / conjunction /
        // elongation ids embed the local date) and the reminder never
        // fired. Without a cache yet, keeps the old system-default
        // behaviour instead of failing.
        val zone = runCatching { ForecastRepo.cached(ctx, place)?.zone }.getOrNull()
            ?: ZoneId.systemDefault()
        val today = Instant.ofEpochSecond(System.currentTimeMillis() / 1000).atZone(zone).toLocalDate()
        // Prune first, on every run — even with no reminders wanted: the
        // notified set only grows otherwise (one id per notified event,
        // forever), and an expired id can never fire again. The expiry
        // test uses the place zone, not the device zone: the ids embed the
        // place-local date, and pruning on the device date could drop an
        // id for an event still due today at the place.
        prefs.pruneNotifiedEventReminders { isExpiredNotifiedId(it, today, zone) }
            // DX (2026-12-10): a notificação do evento expirou junto com o
            // id — sem isto ela ficava na barra para sempre, porque nada
            // nunca a cancelava (Notifier.cancel não era chamado em lado nenhum).
            .forEach { Notifier.cancel(ctx, "event:$it") }
        val wanted = prefs.eventReminders()
        if (wanted.isEmpty()) return Result.success()
        val notified = prefs.notifiedEventReminders()
        val now = System.currentTimeMillis() / 1000
        val events = Events.upcoming(today, zone, place.lat, place.lon, days = 2)
            .filter { it.id in wanted && it.id !in notified && it.time in now..(now + 24 * 3600) }
        for (e in events) {
            val title = eventTitle(e)
            // The worker fires up to 24 h early, so "Tonight" is wrong for
            // an event tomorrow — and for a morning event today (06:00
            // elongation, morning eclipse): the text names the day it falls
            // on instead of always claiming tonight.
            val hour = Instant.ofEpochSecond(e.time).atZone(zone).hour
            val text = when {
                e.date == today && hour >= 12 -> L.s(R.string.a5events_reminder_text, eventTime(e, zone), title)
                e.date == today -> L.s(R.string.a5events_reminder_text_today, eventTime(e, zone), title)
                else -> L.s(R.string.a5events_reminder_text_tomorrow, eventTime(e, zone), title)
            }
            val type = when (e.kind) {
                EventKind.ECLIPSE -> AlertType.ECLIPSE
                EventKind.SHOWER -> AlertType.METEOR
                EventKind.ISS_PASS -> AlertType.ISS
                else -> AlertType.STARGAZING
            }
            // Mark notified only when the notification was actually
            // delivered: with the permission revoked, the event must stay
            // eligible so a later run can still remind about it once
            // permission is back (the 24 h window still applies).
            if (Notifier.post(
                ctx,
                Note(
                    type = type,
                    key = "event:${e.id}",
                    title = title,
                    text = text,
                ),
            )) prefs.markEventReminderNotified(e.id)
        }
        return Result.success()
    }

    /**
     * True only when the event behind a notified id can never fire again:
     * its local date in the place zone is before [today]. The ids embed
     * the place-local date ("opp:mars:2027-03-03", "conj:…:…:2027-03-03",
     * "elong:mercury:2027-03-03", "shower:PER:2027", "eclipse:S03" — the
     * last one resolved through the eclipse table), and the worker only
     * fires events in the next 24 h, so a past date can never come back:
     * the next occurrence gets a new id. Today's ids are kept — an
     * evening event today, or a morning elongation already past, still
     * counts as "could fire" until the day is over — and unknown or
     * malformed ids are kept, never dropped.
     */
    private fun isExpiredNotifiedId(id: String, today: LocalDate, zone: ZoneId): Boolean {
        val parts = id.split(":")
        return when (parts.firstOrNull()) {
            "opp", "conj", "elong" -> {
                // Last segment is the local date, e.g. "2027-03-03".
                val date = parts.lastOrNull()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?: return false
                date.isBefore(today)
            }
            "shower" -> {
                val year = parts.getOrNull(2)?.toIntOrNull() ?: return false
                if (year < today.year) return true
                if (year > today.year) return false
                // Same year: expired once this year's peak date has passed (per-year overrides apply).
                val shower = MeteorShowers.ALL.firstOrNull { it.code == parts.getOrNull(1) }
                    ?: return false
                shower.peakIn(year).atYear(year).isBefore(today)
            }
            "eclipse" -> {
                val eclipse = Eclipses.ALL.firstOrNull { it.id == parts.getOrNull(1) } ?: return false
                Eclipses.localDate(eclipse, zone).isBefore(today)
            }
            else -> false
        }
    }

    private fun eventTitle(e: SkyEvent): String = when (e.kind) {
        EventKind.ECLIPSE -> e.eclipse?.let { "${L.s(it.kind.labelRes)} · ${L.s(it.type.labelRes)}" } ?: L.s(R.string.a5events_title)
        EventKind.SHOWER -> e.shower?.let { L.s(it.nameRes) } ?: L.s(R.string.a5events_title)
        EventKind.OPPOSITION -> e.planet?.let { "${L.s(it.nameRes)} · ${L.s(R.string.a5events_opposition)}" } ?: L.s(R.string.a5events_title)
        EventKind.CONJUNCTION -> if (e.planet != null && e.planet2 != null) {
            "${L.s(e.planet.nameRes)} – ${L.s(e.planet2.nameRes)} · ${L.s(R.string.a5events_conjunction)}"
        } else L.s(R.string.a5events_title)
        EventKind.ELONGATION -> e.planet?.let { "${L.s(it.nameRes)} · ${L.s(R.string.a5events_elongation)}" } ?: L.s(R.string.a5events_title)
        EventKind.ISS_PASS -> e.satellite?.displayName ?: L.s(R.string.a5events_title)
    }

    private fun eventTime(e: SkyEvent, zone: ZoneId): String {
        return java.time.format.DateTimeFormatter.ofPattern("HH:mm")
            .format(Instant.ofEpochSecond(e.time).atZone(zone))
    }

    companion object {
        private const val UNIQUE_NAME = "event-reminders"

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<EventReminderWorker>(6, TimeUnit.HOURS).build(),
            )
        }
    }
}
