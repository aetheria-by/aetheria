@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Satellite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import dev.vis.weather.R
import dev.vis.weather.data.DistanceUnit
import dev.vis.weather.data.PrecipUnit
import dev.vis.weather.data.PressureUnit
import dev.vis.weather.data.Settings
import dev.vis.weather.data.TempUnit
import dev.vis.weather.data.WindUnit
import dev.vis.weather.ui.components.SettingsChoice
import dev.vis.weather.ui.components.SettingsGroup
import dev.vis.weather.ui.components.SettingsItemSurface
import dev.vis.weather.ui.components.SettingsSwitch
import dev.vis.weather.ui.components.ShapeBadge
import dev.vis.weather.ui.components.SubScreen
import dev.vis.weather.ui.components.SettingsChoice
import dev.vis.weather.ui.components.SettingsGroup
import dev.vis.weather.ui.components.SettingsItemSurface
import dev.vis.weather.ui.components.SettingsSwitch
import dev.vis.weather.ui.components.SubScreen

/**
 * Astronomy sections on the home screen and in the Umbral and Lume guides.
 * Read-only: the home screen shows these in a fixed order, so there is nothing
 * to reorder or hide here.
 */
@Composable
fun LayoutScreen(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) {
    SubScreen(stringResource(R.string.h_customize_home), onBack) { w ->
        item {
            SettingsGroup(stringResource(R.string.a4set_layout_home), w) {
                Text(
                    stringResource(R.string.a4set_layout_hint),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                )
                SectionList(
                    listOf(
                        LayoutEntry.Row(stringResource(R.string.dt_milky_way), Icons.Rounded.Bedtime, MaterialShapes.Gem),
                        LayoutEntry.Row(stringResource(R.string.dt_stargazing_tonight), Icons.Rounded.AutoAwesome, MaterialShapes.Sunny),
                        LayoutEntry.Row(pluralStringResource(R.plurals.dt_next_nights, 30, 30), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf),
                        LayoutEntry.Row(stringResource(R.string.a4set_sun_arc), Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst),
                        LayoutEntry.Row(stringResource(R.string.dt_sun_today), Icons.Rounded.WbSunny, MaterialShapes.Sunny),
                        LayoutEntry.Row(stringResource(R.string.dt_daylight), Icons.Rounded.ViewDay, MaterialShapes.Cookie9Sided),
                    ),
                )
            }
        }
        item {
            SettingsGroup(stringResource(R.string.m_metric_moon), w) {
                SectionList(
                    listOf(
                        LayoutEntry.Row(stringResource(R.string.dt_milky_way), Icons.Rounded.Bedtime, MaterialShapes.Gem),
                        LayoutEntry.Row(stringResource(R.string.dt_stargazing_tonight), Icons.Rounded.AutoAwesome, MaterialShapes.Sunny),
                        LayoutEntry.Row(stringResource(R.string.a3ptr_title), Icons.Rounded.Navigation, MaterialShapes.Cookie6Sided),
                        LayoutEntry.Row(stringResource(R.string.dt_moon_facts), Icons.Rounded.DarkMode, MaterialShapes.Cookie9Sided),
                        LayoutEntry.Header(stringResource(R.string.m_metric_sky)),
                        LayoutEntry.Row(stringResource(R.string.dt_planets), Icons.Rounded.Public, MaterialShapes.Sunny),
                        LayoutEntry.Row(stringResource(R.string.dt_meteors), Icons.Rounded.Star, MaterialShapes.Gem),
                        LayoutEntry.Row(stringResource(R.string.dt_aurora), Icons.Rounded.Nightlight, MaterialShapes.Cookie9Sided),
                        LayoutEntry.Row(stringResource(R.string.dt_eclipses), Icons.Rounded.DarkMode, MaterialShapes.Gem),
                        LayoutEntry.Row(stringResource(R.string.a3feat_sat_title), Icons.Rounded.Satellite, MaterialShapes.Cookie9Sided),
                        LayoutEntry.Row(stringResource(R.string.a3feat_planner_title), Icons.Rounded.CameraAlt, MaterialShapes.Gem),
                        LayoutEntry.Header(stringResource(R.string.a4set_layout_support)),
                        LayoutEntry.Row(stringResource(R.string.m_metric_cloud), Icons.Rounded.Cloud, MaterialShapes.Cookie7Sided),
                        LayoutEntry.Row(stringResource(R.string.m_metric_precip), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided),
                        LayoutEntry.Row(stringResource(R.string.m_metric_visibility), Icons.Rounded.Visibility, MaterialShapes.Oval),
                        LayoutEntry.Row(stringResource(R.string.m_metric_air), Icons.Rounded.Air, MaterialShapes.Cookie6Sided),
                    ),
                )
            }
        }
        item {
            SettingsGroup(stringResource(R.string.m_metric_sun), w) {
                SectionList(
                    listOf(
                        LayoutEntry.Row(stringResource(R.string.dt_sun_today), Icons.Rounded.WbSunny, MaterialShapes.Sunny),
                        LayoutEntry.Row(stringResource(R.string.dt_twilight), Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst),
                        LayoutEntry.Row(stringResource(R.string.dt_daylight), Icons.Rounded.ViewDay, MaterialShapes.Cookie9Sided),
                        LayoutEntry.Row(stringResource(R.string.dt_seasonal_highlights), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf),
                        LayoutEntry.Header(stringResource(R.string.a4set_layout_support)),
                        LayoutEntry.Row(stringResource(R.string.m_metric_uv), Icons.Rounded.LightMode, MaterialShapes.Sunny),
                        LayoutEntry.Row(stringResource(R.string.m_metric_feels), Icons.Rounded.Thermostat, MaterialShapes.Arch),
                        LayoutEntry.Row(stringResource(R.string.dt_cooling_comfort), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided),
                    ),
                )
            }
        }
    }
}

private sealed interface LayoutEntry {
    data class Row(val title: String, val icon: ImageVector, val shape: RoundedPolygon) : LayoutEntry
    data class Header(val title: String) : LayoutEntry
}

@Composable
private fun SectionList(entries: List<LayoutEntry>) {
    val total = entries.count { it is LayoutEntry.Row }
    var i = 0
    entries.forEach { entry ->
        when (entry) {
            is LayoutEntry.Header -> Text(
                entry.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 8.dp),
            )
            is LayoutEntry.Row -> {
                SectionRow(entry.title, entry.icon, entry.shape, i, total)
                i++
            }
        }
    }
}

@Composable
private fun SectionRow(title: String, icon: ImageVector, shape: RoundedPolygon, index: Int, count: Int) {
    SettingsItemSurface(index, count) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(icon, shape, size = 40.dp)
            Spacer(Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun UnitsScreen(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) {
    SubScreen(stringResource(R.string.s_units), onBack) { w ->
        item {
            SettingsGroup(null, w) {
                val n = 6
                SettingsChoice(stringResource(R.string.s_units_temperature), Icons.Rounded.Thermostat, MaterialShapes.Arch, 0, n, TempUnit.entries, settings.tempUnit, {
                    if (it == TempUnit.C) "°C" else "°F"
                }) { v -> update { it.copy(tempUnit = v) } }
                SettingsChoice(stringResource(R.string.s_units_wind), Icons.Rounded.Air, MaterialShapes.Cookie6Sided, 1, n, WindUnit.entries, settings.windUnit, {
                    when (it) { WindUnit.KMH -> "km/h"; WindUnit.MS -> "m/s"; WindUnit.MPH -> "mph"; WindUnit.KN -> "kn" }
                }) { v -> update { it.copy(windUnit = v) } }
                SettingsChoice(stringResource(R.string.s_units_precip), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided, 2, n, PrecipUnit.entries, settings.precipUnit, {
                    if (it == PrecipUnit.MM) "mm" else "in"
                }) { v -> update { it.copy(precipUnit = v) } }
                SettingsChoice(stringResource(R.string.s_units_pressure), Icons.Rounded.Compress, MaterialShapes.Gem, 3, n, PressureUnit.entries, settings.pressureUnit, {
                    when (it) { PressureUnit.HPA -> "hPa"; PressureUnit.INHG -> "inHg"; PressureUnit.MMHG -> "mmHg" }
                }) { v -> update { it.copy(pressureUnit = v) } }
                SettingsChoice(stringResource(R.string.s_units_distance), Icons.Rounded.Straighten, MaterialShapes.Pill, 4, n, DistanceUnit.entries, settings.distanceUnit, {
                    if (it == DistanceUnit.KM) "km" else "mi"
                }) { v -> update { it.copy(distanceUnit = v) } }
                SettingsSwitch(stringResource(R.string.s_units_24h), null, Icons.Rounded.Schedule, MaterialShapes.Cookie12Sided, 5, n, settings.use24h) { v ->
                    update { it.copy(use24h = v) }
                }
            }
        }
        item {
            Column(w.padding(horizontal = 8.dp)) {
                Text(
                    stringResource(R.string.s_units_presets), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                )
                Row {
                    TextButton(onClick = {
                        update { it.copy(tempUnit = TempUnit.C, windUnit = WindUnit.KMH, precipUnit = PrecipUnit.MM, pressureUnit = PressureUnit.HPA, distanceUnit = DistanceUnit.KM, use24h = true) }
                    }) { Text(stringResource(R.string.s_units_preset_metric)) }
                    TextButton(onClick = {
                        update { it.copy(tempUnit = TempUnit.F, windUnit = WindUnit.MPH, precipUnit = PrecipUnit.IN, pressureUnit = PressureUnit.INHG, distanceUnit = DistanceUnit.MI, use24h = false) }
                    }) { Text(stringResource(R.string.s_units_preset_imperial)) }
                    TextButton(onClick = {
                        update { it.copy(tempUnit = TempUnit.C, windUnit = WindUnit.MPH, precipUnit = PrecipUnit.MM, pressureUnit = PressureUnit.HPA, distanceUnit = DistanceUnit.MI, use24h = true) }
                    }) { Text(stringResource(R.string.s_units_preset_uk)) }
                }
            }
        }
    }
}
