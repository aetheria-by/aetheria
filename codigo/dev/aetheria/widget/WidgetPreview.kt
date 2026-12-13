package dev.aetheria.widget

import java.time.LocalDate
import kotlin.math.PI
import dev.aetheria.data.AirQuality
import java.time.ZoneId
import kotlin.math.sin
import dev.aetheria.data.Current
import dev.aetheria.data.Day
import dev.aetheria.data.Forecast
import dev.aetheria.data.Hour
import dev.aetheria.data.Minute
import dev.aetheria.data.Place
import dev.aetheria.data.Settings
import dev.aetheria.ui.UiState
import java.time.Instant

/** Fake-but-plausible data so the launcher's widget picker (Android 15+) has something to show. */
object WidgetPreview {
    fun model(): WidgetModel {
        val zone: ZoneId = ZoneId.systemDefault()
        val hourStart = System.currentTimeMillis() / 1000 / 3600 * 3600
        val today = LocalDate.now(zone)
        val codes = listOf(1, 2, 2, 3, 61, 80, 3, 2, 1, 0, 0, 1, 2, 3, 61, 63)
        val hours = (-24 until 48).map { offset ->
            val time = hourStart + offset * 3600L
            val hourOfDay = Instant.ofEpochSecond(time).atZone(zone).hour
            previewHour(time, hourOfDay, codes, offset)
        }
        val days = (0 until 16).map { offset ->
            val date = today.plusDays(offset.toLong())
            val sunrise = date.atTime(7, 2).atZone(zone).toEpochSecond()
            val sunset = date.atTime(18, 21).atZone(zone).toEpochSecond()
            val code = codes[offset]
            Day(
                date, code, 18.0 + (offset % 5) - 2, 8.0 + (offset % 3), 17.0, 7.0, sunrise, sunset,
                (sunset - sunrise).toDouble(), 20000.0, 4.0, if (code >= 61) 3.2 else 0.0, 2.0,
                if (code >= 61) 70.0 else 10.0, 22.0, 38.0, 240.0,
            )
        }
        val current = Current(
            hourStart, 16.0, 15.0, 62.0, 7.0, 0.0, 2, true, 40.0, 1016.0,
            12.0, 240.0, 24.0, 24000.0, 3.0,
        )
        val forecast = Forecast(
            zone = zone, latitude = 48.2, longitude = 16.4, elevation = 180.0, current = current,
            hourlyAll = hours, daily = days, minutely = (0 until 12).map { Minute(hourStart + it * 900L, 0.0) },
            air = previewAir(),
            fetchedAt = System.currentTimeMillis(),
        )
        return WidgetModel(
            key = UiState.CURRENT,
            place = Place("Vienna", "Austria", 48.2, 16.4),
            forecast = forecast,
            settings = Settings(),
        )
    }

    /** One invented hourly row: a sine-shaped day, rain in the late morning. */
    private fun previewHour(time: Long, hourOfDay: Int, codes: List<Int>, offset: Int): Hour {
        val temp = 14 + 6 * sin((hourOfDay - 9) / 24.0 * 2 * PI)
        val chance = if (offset in 5..9) 40.0 + offset * 5 else 5.0
        val wet = chance > 50
        return Hour(
            time = time, temp = temp, feelsLike = temp - 1.5, humidity = 62.0, dewPoint = 7.0,
            precipProb = chance, precip = if (wet) 0.6 else 0.0,
            code = if (wet) 61 else codes[(offset + 24) % codes.size].coerceAtMost(3),
            isDay = hourOfDay in 7..18, windSpeed = 12.0, windDir = 240.0, windGust = 24.0,
            uv = 3.0, pressure = 1016.0, visibility = 24000.0, cloudCover = 40.0,
        )
    }

    /** Invented air quality with two pollen types. */
    private fun previewAir(): AirQuality = AirQuality(
        euAqi = 32.0, usAqi = 42.0, pm25 = 9.0, pm10 = 16.0, co = 210.0,
        no2 = 12.0, so2 = 2.0, o3 = 60.0,
        pollen = listOf("Grass" to 24.0, "Birch" to 3.0),
    )
}
