@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.Thunderstorm
import dev.aetheria.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import dev.aetheria.data.ForecastModels
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Warning
import dev.aetheria.data.Observations
import androidx.compose.material.icons.rounded.AutoAwesome
import dev.aetheria.data.Settings
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.data.Updater
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material3.Icon
import dev.aetheria.ui.components.SettingsAction
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.MaterialShapes
import dev.aetheria.ui.components.SettingsGroup
import androidx.compose.material.icons.rounded.Masks
import androidx.compose.material3.MaterialTheme
import dev.aetheria.ui.components.SettingsInfo
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.RadioButton
import dev.aetheria.ui.components.SettingsSwitch
import androidx.compose.material.icons.rounded.Public
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import dev.aetheria.ui.components.SubScreen
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Source
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.graphics.shapes.RoundedPolygon

/** One provider row in the data-sources list. */
private data class Source(
    val name: String, val use: String,
    val licence: String, val url: String,
    val icon: ImageVector, val shape: RoundedPolygon,
)

/** Settings → Data: forecast model, local correction and the credited data providers. */
@Composable
fun DataScreen(
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
) {
    val uri = LocalUriHandler.current
    val selected = ForecastModels.byId(settings.forecastModel)
    val models = ForecastModels.all
    val open: (String) -> Unit = { runCatching { uri.openUri(it) } }
    DataScreenContent(settings, update, onBack, open, selected, models)
}

/** The data screen's list: intro, model picker, notes, accuracy switches and sources. */
@Composable
private fun DataScreenContent(
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    open: (String) -> Unit,
    selected: dev.aetheria.data.ForecastModel,
    models: List<dev.aetheria.data.ForecastModel>,
) =
    SubScreen(stringResource(R.string.s_data_title), onBack) { w ->
        item(key = "intro") { IntroGroup(w) }
        item(key = "model") { ModelGroup(models, selected, update, w) }
        item(key = "modelnote") { ModelNoteGroup(w) }
        item(key = "accuracy") { AccuracyGroup(settings, update, w) }
        item(key = "sources") { SourcesGroup(dataSources(selected), open, w) }
    }

/** The intro card of the data screen. */
@Composable
private fun IntroGroup(w: Modifier) =
    SettingsGroup(null, w) {
        SettingsInfo(
            stringResource(R.string.s_data_intro),
            stringResource(R.string.s_data_intro_body),
            0, 1, Icons.Rounded.Source,
        )
    }

/** The forecast-model picker of the data screen. */
@Composable
private fun ModelGroup(
    models: List<dev.aetheria.data.ForecastModel>,
    selected: dev.aetheria.data.ForecastModel,
    update: ((Settings) -> Settings) -> Unit,
    w: Modifier,
) =
    SettingsGroup(stringResource(R.string.s_data_group_model), w) {
        models.forEachIndexed { i, model ->
            ModelRow(model, i, models.size, model.id == selected.id) { update { it.copy(forecastModel = model.id) } }
        }
    }

/** One model row: name, detail and a radio button. */
@Composable
private fun ModelRow(
    model: dev.aetheria.data.ForecastModel,
    index: Int,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    SettingsAction(
        title = model.name,
        subtitle = modelDetail(model),
        icon = if (model.id == ForecastModels.AUTO) Icons.Rounded.AutoAwesome else Icons.Rounded.Public,
        shape = if (model.id == ForecastModels.AUTO) MaterialShapes.Sunny else SHAPES[index % SHAPES.size],
        index = index,
        count = count,
        trailing = { RadioButton(selected = isSelected, onClick = null, modifier = Modifier.touchPhysics()) },
        onClick = onClick,
    )
}

/** The subtitle of a model row: its own detail, or provider, region and detail. */
private fun modelDetail(model: dev.aetheria.data.ForecastModel): String =
    if (model.id == ForecastModels.AUTO) model.detail
    else "${model.provider}\n${model.region} · ${model.detail}"

/** The note about forecast models on the data screen. */
@Composable
private fun ModelNoteGroup(w: Modifier) =
    SettingsGroup(null, w) {
        SettingsInfo(
            stringResource(R.string.s_data_about_models),
            stringResource(R.string.s_data_about_models_body),
            0, 1,
        )
    }

/** The accuracy switches of the data screen: local correction only.
 * (EB 2026-12-10: the "show data source" switch was removed — it
 * promised a model/station line at the bottom of the forecast, but no
 * code ever read the value, so it did nothing.) */
@Composable
private fun AccuracyGroup(settings: Settings, update: ((Settings) -> Settings) -> Unit, w: Modifier) =
    SettingsGroup(stringResource(R.string.s_data_group_accuracy), w) {
        SettingsSwitch(
            stringResource(R.string.s_data_local_correction),
            stringResource(R.string.s_data_local_correction_sub, Observations.RADIUS_KM.toInt()),
            Icons.Rounded.Verified, MaterialShapes.Cookie9Sided, 0, 1, settings.localCorrection,
        ) { v -> update { it.copy(localCorrection = v) } }
    }

/** The list of data providers on the data screen. */
@Composable
private fun SourcesGroup(sources: List<Source>, open: (String) -> Unit, w: Modifier) =
    SettingsGroup(stringResource(R.string.s_data_group_sources), w) {
        sources.forEachIndexed { i, source -> SourceRow(source, i, sources.size, open) }
    }

/** One provider row: name, use and licence, opening its website on tap. */
@Composable
private fun SourceRow(source: Source, index: Int, count: Int, open: (String) -> Unit) {
    SettingsAction(
        title = source.name,
        subtitle = "${source.use}\n${source.licence}",
        icon = source.icon,
        shape = source.shape,
        index = index,
        count = count,
        trailing = {
            Icon(
                Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.s_open_website),
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        },
        onClick = { open(source.url) },
    )
}

/** Every provider the app credits, in display order. */
@Composable
private fun dataSources(selected: dev.aetheria.data.ForecastModel): List<Source> {
    val modelSource = if (selected.id == ForecastModels.AUTO) {
        Source(
            stringResource(R.string.s_src_national), stringResource(R.string.s_src_national_use),
            stringResource(R.string.s_src_national_licence), "https://open-meteo.com/en/docs",
            Icons.Rounded.Public, MaterialShapes.Clover4Leaf,
        )
    } else {
        Source(
            selected.provider, stringResource(R.string.s_src_model_use, selected.name),
            selected.licence, selected.url, Icons.Rounded.Public, MaterialShapes.Clover4Leaf,
        )
    }
    return listOf(
        Source("Open-Meteo", stringResource(R.string.s_src_openmeteo_use), "CC BY 4.0", "https://open-meteo.com", Icons.Rounded.Cloud, MaterialShapes.Cookie6Sided),
        modelSource,
        Source("Copernicus Atmosphere Monitoring Service", stringResource(R.string.s_src_cams_use), stringResource(R.string.s_src_cams_licence), "https://atmosphere.copernicus.eu", Icons.Rounded.Masks, MaterialShapes.Flower),
        Source("NOAA Aviation Weather Center", stringResource(R.string.s_src_awc_use), stringResource(R.string.s_src_public_domain), "https://aviationweather.gov", Icons.Rounded.Flight, MaterialShapes.Cookie9Sided),
        Source("OpenStreetMap Nominatim", stringResource(R.string.s_src_nominatim_use), stringResource(R.string.s_src_nominatim_licence), "https://www.openstreetmap.org/copyright", Icons.Rounded.Place, MaterialShapes.Pill),
        Source("RainViewer", stringResource(R.string.s_src_rainviewer_use), stringResource(R.string.s_src_rainviewer_licence), "https://www.rainviewer.com", Icons.Rounded.Radar, MaterialShapes.Circle),
        Source("CARTO", stringResource(R.string.s_src_carto_use), stringResource(R.string.s_src_carto_licence), "https://carto.com/attributions", Icons.Rounded.Map, MaterialShapes.Square),
        Source("NOAA National Hurricane Center", stringResource(R.string.s_src_nhc_use), stringResource(R.string.s_src_public_domain), "https://www.nhc.noaa.gov", Icons.Rounded.Thunderstorm, MaterialShapes.SoftBurst),
        Source("National Weather Service", stringResource(R.string.s_src_nws_use), stringResource(R.string.s_src_public_domain), "https://www.weather.gov", Icons.Rounded.Warning, MaterialShapes.Arch),
        Source("MeteoAlarm (EUMETNET)", stringResource(R.string.s_src_meteoalarm_use), "CC BY 4.0", "https://meteoalarm.org", Icons.Rounded.Warning, MaterialShapes.Cookie7Sided),
        Source("DWD via Bright Sky", stringResource(R.string.s_src_dwd_use), stringResource(R.string.s_src_dwd_licence), "https://brightsky.dev", Icons.Rounded.Warning, MaterialShapes.Oval),
        Source("Environment and Climate Change Canada", stringResource(R.string.s_src_eccc_use), stringResource(R.string.s_src_eccc_licence), "https://weather.gc.ca", Icons.Rounded.Warning, MaterialShapes.Clover8Leaf),
        Source("GitHub", stringResource(R.string.s_src_github_use), stringResource(R.string.s_src_github_licence), Updater.REPO_URL, Icons.Rounded.SystemUpdate, MaterialShapes.Gem),
    )
}

/** Shapes cycled through the model picker rows. */
private val SHAPES = listOf(
    MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided,
    MaterialShapes.Clover4Leaf, MaterialShapes.Cookie7Sided, MaterialShapes.Gem,
    MaterialShapes.Pill, MaterialShapes.Cookie9Sided, MaterialShapes.Arch,
    MaterialShapes.Bun, MaterialShapes.SoftBurst, MaterialShapes.Flower,
    MaterialShapes.Oval, MaterialShapes.Clover8Leaf, MaterialShapes.Cookie12Sided,
)
