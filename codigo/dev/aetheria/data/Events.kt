package dev.aetheria.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Dated sky events for the events calendar: eclipses, meteor shower peaks,
 * planet oppositions, planet conjunctions, greatest elongations of Mercury
 * and Venus. Everything is computed on the device from the embedded tables
 * and the planet math — no network. ISS passes are loaded separately in the
 * UI (they need fresh TLEs from CelesTrak).
 *
 * Times are epoch seconds; dates are local to [zone]. Opposition and
 * conjunction dates come from a daily scan, good to about a day — the
 * calendar is a guide for planning, not an ephemeris.
 */
enum class EventKind { ECLIPSE, SHOWER, OPPOSITION, CONJUNCTION, ELONGATION, ISS_PASS }

data class SkyEvent(
    /** Stable id for reminders, e.g. "eclipse:S03", "shower:PER:2027", "opp:mars:2027-03-03". */
    val id: String,
    val kind: EventKind,
    /** Epoch seconds of the event (peak / maximum / best time). */
    val time: Long,
    val date: LocalDate,
    /** Extra number for the row: separation in degrees (conjunction), elongation (elongation), ZHR (shower); 0 when none. */
    val value: Double = 0.0,
    val eclipse: Eclipse? = null,
    val shower: Shower? = null,
    val planet: Planet? = null,
    val planet2: Planet? = null,
    val satellite: Satellites.Tracked? = null,
    val visibleBrazil: Boolean = false,
)

object Events {

    /** Local noon (epoch seconds) of [date] in [zone]. */
    private fun noon(date: LocalDate, zone: ZoneId): Long =
        date.atTime(12, 0).atZone(zone).toEpochSecond()

    /** Evening (19:00 local) of [date] in [zone]. */
    private fun evening(date: LocalDate, zone: ZoneId): Long =
        date.atTime(19, 0).atZone(zone).toEpochSecond()

    /** Morning (06:00 local) of [date] in [zone]. */
    private fun morning(date: LocalDate, zone: ZoneId): Long =
        date.atTime(6, 0).atZone(zone).toEpochSecond()

    /**
     * Events in the next [days] days from [from], soonest first.
     * ISS passes are not included (they need the network — see the UI).
     */
    fun upcoming(from: LocalDate, zone: ZoneId, lat: Double, lon: Double, days: Int = 365): List<SkyEvent> {
        val end = from.plusDays(days.toLong())
        val out = mutableListOf<SkyEvent>()

        // Eclipses 2026–2030 (embedded table). The table date is the UTC
        // date of maximum, but the calendar groups and shows the event on
        // its local date: e.g. S06 peaks 2028-07-22 02:55 UTC, which is
        // 2028-07-21 23:55 in São Paulo — showing "22 jul · 23:55" put the
        // date and the time on different days, and listed the eclipse on
        // 22 Jul after it had already happened.
        for (e in Eclipses.ALL) {
            val maxEpoch = Eclipses.maxUtcEpoch(e)
            val localDate = Instant.ofEpochSecond(maxEpoch).atZone(zone).toLocalDate()
            if (localDate in from..end) {
                out.add(
                    SkyEvent(
                        id = "eclipse:${e.id}",
                        kind = EventKind.ECLIPSE,
                        time = maxEpoch,
                        date = localDate,
                        eclipse = e,
                        visibleBrazil = e.visibleBrazil,
                    ),
                )
            }
        }

        // Meteor shower peaks (recurring month/day, with per-year overrides in Shower.peakIn).
        for (s in MeteorShowers.ALL) {
            for (year in from.year..end.year) {
                // A Feb 29 peak would throw in MonthDay.atYear on a
                // non-leap year and crash the events screen (the call
                // is unguarded in the UI): skip that year instead. No
                // shower peaks on Feb 29 today — this is only a guard
                // for a future table edit.
                val monthDay = s.peakIn(year)
                if (!monthDay.isValidYear(year)) continue
                val peak = monthDay.atYear(year)
                if (peak in from..end) {
                    out.add(
                        SkyEvent(
                            id = "shower:${s.code}:$year",
                            kind = EventKind.SHOWER,
                            time = evening(peak, zone),
                            date = peak,
                            value = (s.zhr ?: 0).toDouble(),
                            shower = s,
                        ),
                    )
                }
            }
        }

        if (!lat.isNaN() && !lon.isNaN()) {
            // The daily scans below sample one day either side of the window
            // (-1..days+1) and test d in 0..days: a peak needs both
            // neighbours, so sampling only 0..days and testing 1 until days
            // dropped a peak on `from` itself — on opposition day the event
            // vanished from the calendar — and one on the last day.
            // Outer-planet oppositions: local maxima of the Sun–planet elongation above 170°.
            for (p in listOf(Planet.MARS, Planet.JUPITER, Planet.SATURN)) {
                val elong = (-1..days + 1).map { d -> Planets.elongation(p, noon(from.plusDays(d.toLong()), zone)) }
                for (d in 0..days) {
                    val i = d + 1
                    if (elong[i] > 170.0 && elong[i] >= elong[i - 1] && elong[i] >= elong[i + 1]) {
                        val date = from.plusDays(d.toLong())
                        out.add(
                            SkyEvent(
                                id = "opp:${p.name.lowercase()}:$date",
                                kind = EventKind.OPPOSITION,
                                time = evening(date, zone),
                                date = date,
                                value = elong[i],
                                planet = p,
                            ),
                        )
                    }
                }
            }

            // Planet conjunctions: local minima of the pair separation below 3°.
            val planets = Planet.entries
            for (i in planets.indices) for (j in i + 1 until planets.size) {
                val p1 = planets[i]
                val p2 = planets[j]
                val seps = (-1..days + 1).map { d ->
                    val t = noon(from.plusDays(d.toLong()), zone)
                    val (ra1, dec1) = Planets.raDec(p1, t)
                    val (ra2, dec2) = Planets.raDec(p2, t)
                    Planets.separation(ra1, dec1, ra2, dec2)
                }
                for (d in 0..days) {
                    val k = d + 1
                    if (seps[k] < 3.0 && seps[k] <= seps[k - 1] && seps[k] <= seps[k + 1]) {
                        val date = from.plusDays(d.toLong())
                        out.add(
                            SkyEvent(
                                id = "conj:${p1.name.lowercase()}:${p2.name.lowercase()}:$date",
                                kind = EventKind.CONJUNCTION,
                                time = evening(date, zone),
                                date = date,
                                value = seps[k],
                                planet = p1,
                                planet2 = p2,
                            ),
                        )
                    }
                }
            }

            // Greatest elongations of Mercury and Venus: local maxima above the threshold.
            for ((p, threshold) in listOf(Planet.MERCURY to 18.0, Planet.VENUS to 40.0)) {
                val elong = (-1..days + 1).map { d -> Planets.elongation(p, noon(from.plusDays(d.toLong()), zone)) }
                for (d in 0..days) {
                    val i = d + 1
                    if (elong[i] > threshold && elong[i] >= elong[i - 1] && elong[i] >= elong[i + 1]) {
                        val date = from.plusDays(d.toLong())
                        // East of the Sun (evening) when the planet's RA is ahead of the Sun's.
                        val t = noon(date, zone)
                        val (ra, _) = Planets.raDec(p, t)
                        val (sunRa, _) = Astro.sunRaDec(t)
                        val eastern = ((ra - sunRa + 540) % 360) - 180 > 0
                        out.add(
                            SkyEvent(
                                id = "elong:${p.name.lowercase()}:$date",
                                kind = EventKind.ELONGATION,
                                time = if (eastern) evening(date, zone) else morning(date, zone),
                                date = date,
                                value = elong[i],
                                planet = p,
                            ),
                        )
                    }
                }
            }
        }

        return out.sortedBy { it.time }
    }
}
