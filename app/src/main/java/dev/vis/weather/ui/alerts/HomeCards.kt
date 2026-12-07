@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package dev.vis.weather.ui.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.toShape
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.alerts.AlertPrefs
import dev.vis.weather.alerts.AlertType
import dev.vis.weather.alerts.Wardrobe
import dev.vis.weather.alerts.WardrobeAdvice
import dev.vis.weather.alerts.Warning
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.Settings
import dev.vis.weather.ui.Fmt
import dev.vis.weather.ui.components.AppCard
import dev.vis.weather.ui.components.ConnectedChoice
import dev.vis.weather.ui.components.SubScreen
import java.time.LocalTime

/** Compact stack of warning banners for the top of the main screen. */
@Composable
fun WarningsBanner(warnings: List<Warning>, fmt: Fmt, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    if (warnings.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WarningCard(warnings.first(), fmt, Modifier.fillMaxWidth(), onClick = onOpen)
        if (warnings.size > 1) {
            Surface(onClick = onOpen, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(
                    pluralStringResource(R.plurals.al_more_warnings, warnings.size - 1, warnings.size - 1),
                    style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** Every warning for the selected place, fully expanded, plus other saved places with warnings. */
@Composable
fun WarningsScreen(
    placeName: String?,
    warnings: List<Warning>,
    others: List<Pair<String, List<Warning>>>,
    settings: Settings,
    fmt: Fmt?,
    onBack: () -> Unit,
    onOpenAlertSettings: () -> Unit,
) {
    SubScreen(stringResource(R.string.al_warnings_title), onBack, actions = {
        IconButton(onClick = onOpenAlertSettings) { Icon(Icons.Rounded.Tune, stringResource(R.string.al_warning_notifications)) }
    }) { w ->
        item {
            Text(
                if (warnings.isEmpty()) {
                    if (placeName != null) stringResource(R.string.al_no_warnings_for, placeName) else stringResource(R.string.al_no_warnings_sentence)
                } else placeName ?: "",
                style = MaterialTheme.typography.titleLarge, modifier = w.padding(horizontal = 4.dp),
            )
        }
        warnings.forEach { warn -> item { WarningCard(warn, fmt, w, expanded = true) } }
        others.forEach { (name, list) ->
            item { Text(name, style = MaterialTheme.typography.titleLarge, modifier = w.padding(horizontal = 4.dp, vertical = 4.dp)) }
            list.forEach { warn -> item { WarningCard(warn, fmt, w, expanded = false) } }
        }
        item {
            Text(
                stringResource(R.string.al_warnings_sources),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = w.padding(horizontal = 4.dp),
            )
        }
    }
}

