package dev.aetheria.data

import java.time.ZoneId

/**
 * Seeing forecast for tonight: how steady the air will be for
 * astrophotography, beyond the stargazing score (which is mostly about
 * clouds and moonlight).
 *
 * Seeing is turbulence: wind shakes the air, humidity haze softens
 * details, and cloud cover ends the night. The app has no jet-stream
 * data, so this is an estimate from what Open-Meteo already fetches for
 * tonight's astronomical night: mean cloud cover, mean wind speed and
 * mean humidity. 5 is the steadiest air, 1 the worst. The label reuses
 * the stargazing words (Excellent / Good / Fair / Poor).
 */
object Seeing {
    enum class Factor { NONE, CLOUD, WIND, HUMIDITY }

    data class Forecast(
        /** 1 (worst) to 5 (best). */
        val score: Int,
        val factor: Factor,
        val cloudAvg: Double,
        val windAvg: Double,
        val humidityAvg: Double,
    )

    fun forecast(f: dev.aetheria.data.Forecast): Forecast? {
        val lat = f.latitude
        val lon = f.longitude
        if (lat.isNaN() || lon.isNaN()) return null
        // HU (2026-12-10): era f.current.time (hora do modelo) — com a
        // previsão buscada às 23:55 e lida às 00:05, "esta noite" era a
        // noite passada e o índice descrevia uma noite já terminada.
        // Mesma família DT das frentes FA/FB/GX/HA/HC/HH.
        val now = System.currentTimeMillis() / 1000
        val today = java.time.Instant.ofEpochSecond(now).atZone(f.zone).toLocalDate()
        // Before first light the night still belongs to the previous evening
        // (same rule as Insights.nightDate): without this, in the small hours
        // "tonight" would describe the next night while the current one is
        // still under way.
        val todaySun = Astro.sunDay(today, lat, lon, f.zone)
        val night = if (todaySun.firstLight != 0L && now < todaySun.firstLight) today.minusDays(1) else today
        val eve = Astro.sunDay(night, lat, lon, f.zone)
        val morn = Astro.sunDay(night.plusDays(1), lat, lon, f.zone)
        // N2 (2026-12-10): the window fell back straight from astro dusk
        // to sunset (and astro dawn to sunrise), skipping the nautical
        // and civil twilight steps Insights.stargazing uses for the same
        // night. Where astro dusk never happens (high latitudes in
        // summer) the averages then covered bright twilight hours, and
        // in polar night the function gave up entirely (sunset = 0)
        // while stargazing still rates the night. Same chain as
        // stargazing, so the two agree on what "tonight" is.
        val zone: ZoneId = f.zone
        val start = eve.astroDusk.takeIf { it != 0L } ?: eve.nauticalDusk.takeIf { it != 0L }
            ?: eve.lastLight.takeIf { it != 0L } ?: eve.sunset.takeIf { it != 0L }?.plus(3600)
            ?: night.atTime(21, 0).atZone(zone).toEpochSecond()
        val end = morn.astroDawn.takeIf { it != 0L && it > start } ?: morn.nauticalDawn.takeIf { it != 0L && it > start }
            ?: morn.firstLight.takeIf { it != 0L && it > start } ?: morn.sunrise.takeIf { it != 0L && it > start }?.minus(3600)
            ?: night.plusDays(1).atTime(5, 0).atZone(zone).toEpochSecond()
        // Hours already past must not set the averages for the night
        // still ahead: prefer the hours from now on, falling back to
        // the whole window when the forecast does not reach that far
        // (same rule as Insights.nightHours). Hours start on the hour,
        // so the window is [start, end).
        val hours = f.hourlyAll.filter { it.time in start until end && it.time >= now - 3600 }
            .ifEmpty { f.hourlyAll.filter { it.time in start until end } }
        if (hours.isEmpty()) return null
        val cloud = hours.map { it.cloudCover }.filter { !it.isNaN() }.average().takeIf { !it.isNaN() } ?: 50.0
        val wind = hours.map { it.windSpeed }.filter { !it.isNaN() }.average().takeIf { !it.isNaN() } ?: 10.0
        val hum = hours.map { it.humidity }.filter { !it.isNaN() }.average().takeIf { !it.isNaN() } ?: 70.0
        var score = 5
        var factor = Factor.NONE
        if (cloud > 40) { score -= 1; factor = Factor.CLOUD }
        if (cloud > 70) { score -= 1; factor = Factor.CLOUD }
        if (wind > 25) { score -= 1; if (factor == Factor.NONE) factor = Factor.WIND }
        if (hum > 85) { score -= 1; if (factor == Factor.NONE) factor = Factor.HUMIDITY }
        return Forecast(score.coerceIn(1, 5), factor, cloud, wind, hum)
    }
}
