package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Photo planner: the best nights to photograph one target in the next 30 days.
 *
 * Targets: the Milky Way, the Moon, or one naked-eye planet (Mercury–Saturn).
 * Reuses what the app already computes — [Astro.milkyWay] /
 * [Insights.milkyWay] for the Milky Way, [Astro.moonState] for the Moon,
 * [Planets.states] for planets — and scores each night from the observing
 * window, the moonlight and the cloud cover.
 *
 * - Milky Way: longest window with the galactic centre up during astronomical
 *   night, darkest (least moonlight while the moon is up during that window).
 * - Moon: brightest and highest in the sky during the night. (The Moon is the
 *   subject here, so a dark, moonless night would leave nothing to photograph.)
 * - Planet: highest altitude reached during the night.
 * - Clouds only enter the score when an hourly forecast exists for that night
 *   (about 16 days ahead); beyond that the night is ranked without clouds and
 *   [NightPlan.cloud] is NaN, so the UI can say so explicitly.
 */
enum class PhotoTarget(@StringRes val nameRes: Int, val planet: Planet? = null) {
    MILKY_WAY(R.string.a3feat_planner_milky_way),
    MOON(R.string.a3feat_planner_moon),
    MERCURY(R.string.dt_planet_mercury, Planet.MERCURY),
    VENUS(R.string.dt_planet_venus, Planet.VENUS),
    MARS(R.string.dt_planet_mars, Planet.MARS),
    JUPITER(R.string.dt_planet_jupiter, Planet.JUPITER),
    SATURN(R.string.dt_planet_saturn, Planet.SATURN),
}

data class NightPlan(
    val date: LocalDate,
    /** 0–100: window/moonlight/altitude plus clouds when forecast. */
    val score: Int,
    /** Best time to shoot (epoch seconds), 0 when there is none. */
    val bestTime: Long,
    /** Target altitude (degrees) at [bestTime], NaN when not applicable. */
    val bestAltitude: Double,
    /** Target azimuth (degrees) at [bestTime], NaN when not applicable. */
    val bestAzimuth: Double,
    /** Mean cloud cover (%) during the plan's window (the Milky Way window for that target), NaN without forecast. */
    val cloud: Double,
    /** Moon illumination 0–1 around the best time. */
    val moonIllumination: Double,
)

object PhotoPlanner {
    /** Best nights first, at most [take] of them. Empty without a location. */
    fun plan(f: Forecast, target: PhotoTarget, nowSec: Long, days: Int = 30, take: Int = 4): List<NightPlan> {
        val lat = f.latitude
        val lon = f.longitude
        if (lat.isNaN() || lon.isNaN()) return emptyList()
        val now = nowSec
        val today = f.today?.date ?: java.time.Instant.ofEpochSecond(now).atZone(f.zone).toLocalDate()
        // Before first light the night still belongs to the previous evening
        // (same rule as Insights.nightDate / Seeing.forecast): without this,
        // in the small hours the planner would skip the night still under way
        // and start at tonight instead — e.g. at 02:00 on 11 Dec in Lisbon
        // the night of 10 Dec still has 4.15 h of astronomical night left.
        val todaySun = Astro.sunDay(today, lat, lon, f.zone)
        val firstDate = if (todaySun.firstLight != 0L && now < todaySun.firstLight) today.minusDays(1) else today
        val plans = mutableListOf<NightPlan>()
        for (d in 0 until days) {
            val date = firstDate.plusDays(d.toLong())
            planNight(f, target, date, lat, lon, now)?.let { plans.add(it) }
        }
        return plans.sortedByDescending { it.score }.take(take)
    }

    private fun planNight(f: Forecast, target: PhotoTarget, date: LocalDate, lat: Double, lon: Double, now: Long): NightPlan? {
        val (start, end) = nightWindow(date, lat, lon, f.zone) ?: return null
        // Only the night still ahead counts: for the night in progress the
        // hours already past must not pick the best time, the clouds or the
        // moonlight. Future nights start after now, so the clamp is a no-op
        // there. (It also drops the first night when the astronomical night
        // already ended but first light is still ahead — astro dawn comes
        // before civil dawn — so no finished night is ever recommended.)
        val effStart = maxOf(start, now)
        if (effStart >= end) return null
        val cloud = meanCloud(f, effStart, end)
        val cloudScore = if (cloud.isNaN()) 12 else ((100.0 - cloud) / 100.0 * 25.0).roundToInt()
        return when (target) {
            PhotoTarget.MILKY_WAY -> {
                val w = Astro.milkyWay(date, lat, lon, f.zone)
                if (!w.visible) return null
                // Moonlight and clouds only matter while the centre is up:
                // over the whole night they under- or over-count the
                // interference. E.g. Lisbon 21 Aug 2026: the moon (67% lit)
                // is up for the whole Milky Way window (21:59–01:29) but only
                // half the night, so the old score was 72 instead of 58; and
                // on 4 Sep 2026 it was the reverse (71 instead of 79).
                val mwStart = maxOf(w.start, now)
                if (mwStart > w.end) return null
                var best = w.best
                var bestAlt = w.bestAltitude
                var bestAz = w.bestAzimuth
                if (best < now) {
                    // The centre already culminated: the best time left is the
                    // highest it still gets before it sets.
                    best = 0L
                    bestAlt = Double.NEGATIVE_INFINITY
                    bestAz = Double.NaN
                    var t = mwStart
                    while (t <= w.end) {
                        val pos = Astro.galacticCenterPosition(t, lat, lon)
                        if (pos.altitude > bestAlt) {
                            bestAlt = pos.altitude
                            best = t
                            bestAz = pos.azimuth
                        }
                        t += 600
                    }
                    if (best == 0L || bestAlt <= 0) return null
                }
                val moonUp = moonUpFraction(mwStart, w.end, lat, lon)
                val moon = Astro.moonState(best, lat, lon)
                val mwCloud = meanCloud(f, mwStart, w.end)
                val mwCloudScore = if (mwCloud.isNaN()) 12 else ((100.0 - mwCloud) / 100.0 * 25.0).roundToInt()
                val windowHours = (w.end - mwStart) / 3600.0
                val score = (minOf(windowHours, 6.0) / 6.0 * 35.0).roundToInt() +
                    ((1.0 - moon.illumination * moonUp) * 40.0).roundToInt() + mwCloudScore
                NightPlan(date, score.coerceIn(0, 100), best, bestAlt, bestAz, mwCloud, moon.illumination)
            }
            PhotoTarget.MOON -> {
                var bestT = 0L
                var bestAlt = Double.NEGATIVE_INFINITY
                var bestAz = Double.NaN
                var t = effStart
                while (t <= end) {
                    val m = Astro.moonState(t, lat, lon)
                    if (m.altitude > bestAlt) {
                        bestAlt = m.altitude
                        bestT = t
                        bestAz = m.azimuth
                    }
                    t += 1800
                }
                if (bestT == 0L || bestAlt <= 0) return null
                val illum = Astro.moonState(bestT, lat, lon).illumination
                val score = (illum * 50.0).roundToInt() + (bestAlt / 90.0 * 25.0).roundToInt() + cloudScore
                NightPlan(date, score.coerceIn(0, 100), bestT, bestAlt, bestAz, cloud, illum)
            }
            else -> {
                val planet = target.planet ?: return null
                var bestT = 0L
                var bestAlt = Double.NEGATIVE_INFINITY
                var bestAz = Double.NaN
                var t = effStart
                while (t <= end) {
                    val state = Planets.states(t, date, lat, lon, f.zone)
                        .firstOrNull { it.planet == planet }
                    if (state != null && state.altitude > bestAlt) {
                        bestAlt = state.altitude
                        bestT = t
                        bestAz = state.azimuth
                    }
                    t += 3600
                }
                if (bestT == 0L || bestAlt <= 0) return null
                val illum = Astro.moonState(bestT, lat, lon).illumination
                val score = (bestAlt / 90.0 * 75.0).roundToInt() + cloudScore
                NightPlan(date, score.coerceIn(0, 100), bestT, bestAlt, bestAz, cloud, illum)
            }
        }
    }

    /** Astronomical night for the night starting on [date] (astro dusk → astro dawn, with fallbacks). */
    private fun nightWindow(date: LocalDate, lat: Double, lon: Double, zone: ZoneId): Pair<Long, Long>? {
        val eve = Astro.sunDay(date, lat, lon, zone)
        if (eve.polarDay) return null
        val morn = Astro.sunDay(date.plusDays(1), lat, lon, zone)
        val start = eve.astroDusk.takeIf { it != 0L } ?: eve.nauticalDusk.takeIf { it != 0L }
            ?: eve.lastLight.takeIf { it != 0L } ?: eve.sunset.takeIf { it != 0L }?.plus(3600)
            // The sun stays below −18° all day (lat ≳ 84.6° in winter): the
            // whole local day is astronomical night. E.g. the North Pole on
            // 10 Dec 2026 (noon −22.8°) had no night at all before this.
            ?: if (eve.polarNight && eve.noonElevation < -18.0) date.atStartOfDay(zone).toEpochSecond() else return null
        val end = morn.astroDawn.takeIf { it != 0L && it > start } ?: morn.nauticalDawn.takeIf { it != 0L && it > start }
            ?: morn.firstLight.takeIf { it != 0L && it > start } ?: morn.sunrise.takeIf { it != 0L && it > start }?.minus(3600)
            ?: if (morn.polarNight && morn.noonElevation < -18.0) date.plusDays(1).atStartOfDay(zone).toEpochSecond() else return null
        return start to end
    }

    /** Fraction of the window with the moon above the horizon (hourly samples). */
    private fun moonUpFraction(start: Long, end: Long, lat: Double, lon: Double): Double {
        var up = 0
        var samples = 0
        var t = start
        while (t <= end) {
            if (Astro.moonState(t, lat, lon).altitude > 0) up++
            samples++
            t += 3600
        }
        return if (samples == 0) 0.0 else up.toDouble() / samples
    }

    /** Mean cloud cover (%) during [start]..[end], NaN when the forecast does not reach that far. */
    private fun meanCloud(f: Forecast, start: Long, end: Long): Double {
        val values = f.hourlyAll.filter { it.time in start..end }.map { it.cloudCover }.filter { !it.isNaN() }
        return if (values.isEmpty()) Double.NaN else values.average()
    }
}
