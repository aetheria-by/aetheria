package dev.vis.weather.data

import androidx.annotation.StringRes
import dev.vis.weather.R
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
 *   night, darkest (least moonlight while the moon is up).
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
    /** Mean cloud cover (%) during the night's window, NaN without forecast. */
    val cloud: Double,
    /** Moon illumination 0–1 around the best time. */
    val moonIllumination: Double,
)

object PhotoPlanner {
    /** Best nights first, at most [take] of them. Empty without a location. */
    fun plan(f: Forecast, target: PhotoTarget, days: Int = 30, take: Int = 4): List<NightPlan> {
        val lat = f.latitude
        val lon = if (f.longitude.isNaN()) 0.0 else f.longitude
        if (lat.isNaN()) return emptyList()
        val today = f.today?.date ?: java.time.Instant.ofEpochSecond(f.current.time).atZone(f.zone).toLocalDate()
        val plans = mutableListOf<NightPlan>()
        for (d in 0 until days) {
            val date = today.plusDays(d.toLong())
            planNight(f, target, date, lat, lon)?.let { plans.add(it) }
        }
        return plans.sortedByDescending { it.score }.take(take)
    }

    private fun planNight(f: Forecast, target: PhotoTarget, date: LocalDate, lat: Double, lon: Double): NightPlan? {
        val (start, end) = nightWindow(date, lat, lon) ?: return null
        val cloud = meanCloud(f, start, end)
        val cloudScore = if (cloud.isNaN()) 12 else ((100.0 - cloud) / 100.0 * 25.0).roundToInt()
        return when (target) {
            PhotoTarget.MILKY_WAY -> {
                val w = Astro.milkyWay(date, lat, lon)
                if (!w.visible) return null
                val moonUp = moonUpFraction(start, end, lat, lon)
                val moon = Astro.moonState(w.best, lat, lon)
                val windowHours = (w.end - w.start) / 3600.0
                val score = (minOf(windowHours, 6.0) / 6.0 * 35.0).roundToInt() +
                    ((1.0 - moon.illumination * moonUp) * 40.0).roundToInt() + cloudScore
                NightPlan(date, score.coerceIn(0, 100), w.best, w.bestAltitude, w.bestAzimuth, cloud, moon.illumination)
            }
            PhotoTarget.MOON -> {
                var bestT = 0L
                var bestAlt = Double.NEGATIVE_INFINITY
                var bestAz = Double.NaN
                var t = start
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
                var t = start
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
    private fun nightWindow(date: LocalDate, lat: Double, lon: Double): Pair<Long, Long>? {
        val eve = Astro.sunDay(date, lat, lon)
        if (eve.polarDay) return null
        val morn = Astro.sunDay(date.plusDays(1), lat, lon)
        val start = eve.astroDusk.takeIf { it != 0L } ?: eve.nauticalDusk.takeIf { it != 0L }
            ?: eve.lastLight.takeIf { it != 0L } ?: eve.sunset.takeIf { it != 0L }?.plus(3600)
            ?: return null
        val end = morn.astroDawn.takeIf { it != 0L && it > start } ?: morn.nauticalDawn.takeIf { it != 0L && it > start }
            ?: morn.firstLight.takeIf { it != 0L && it > start } ?: morn.sunrise.takeIf { it != 0L && it > start }?.minus(3600)
            ?: return null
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
