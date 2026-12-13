package dev.aetheria.ui.components

import androidx.annotation.StringRes
import dev.aetheria.L
import androidx.compose.runtime.staticCompositionLocalOf
import dev.aetheria.R

/** Every weather stat that has its own detail screen. */
enum class Metric(@StringRes private val res: Int) {
    WIND(R.string.m_metric_wind), HUMIDITY(R.string.m_metric_humidity),
    UV(R.string.m_metric_uv), FEELS(R.string.m_metric_feels),
    VISIBILITY(R.string.m_metric_visibility), PRECIP(R.string.m_metric_precip),
    CLOUD(R.string.m_metric_cloud), SUN(R.string.m_metric_sun),
    MOON(R.string.m_metric_moon), SKY(R.string.m_metric_sky),
    AIR(R.string.m_metric_air), POLLEN(R.string.m_metric_pollen),
    FIRE(R.string.m_metric_fire);

    val title: String
        get() = L.s(res)
}

/**
 * Lets any tile open its detail screen without threading a callback
 * through every composable in between. Provided by WeatherApp.
 */
val LocalOpenMetric = staticCompositionLocalOf<(Metric) -> Unit> { {} }
