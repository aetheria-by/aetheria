@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package dev.aetheria.ui.alerts
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import dev.aetheria.R
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import dev.aetheria.alerts.Warning
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import dev.aetheria.data.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.Modifier
import dev.aetheria.ui.Fmt
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.res.stringResource
import dev.aetheria.ui.components.SubScreen
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.dp
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.liquidGlassActive

/**
 * All warnings for the selected place, fully expanded, followed by the other
 * saved places that have warnings. Reached from the alert settings.
 */
@Composable
fun WarningsScreen(
    placeName: String?, // shown in the heading when there are warnings
    warnings: List<Warning>,
    others: List<Pair<String, List<Warning>>>, // other saved places with warnings
    settings: Settings,
    fmt: Fmt?, // null when there is no forecast to format times with
    onBack: () -> Unit,
    onOpenAlertSettings: () -> Unit, // opens this place's alert settings
) = SubScreen(
    title = stringResource(R.string.al_warnings_title),
    onBack = onBack,
    actions = { WarningsSettingsAction(onOpenAlertSettings) },
) { w ->
    item {
        val heading = when {
            warnings.isNotEmpty() -> placeName ?: ""
            placeName != null -> stringResource(R.string.al_no_warnings_for, placeName)
            else -> stringResource(R.string.al_no_warnings_sentence)
        }
        Text(
            text = heading,
            style = MaterialTheme.typography.titleLarge,
            modifier = w.padding(horizontal = 4.dp),
        )
    }
    warnings.forEach { warn ->
        item { WarningCard(warn, fmt, w, expanded = true) }
    }
    others.forEach { (name, list) ->
        item { OtherPlaceHeading(name, w) }
        list.forEach { warn ->
            item { WarningCard(warn, fmt, w, expanded = false) }
        }
    }
    item { WarningsSources(w) }
}

/** The gear button in the top bar: a glass circle when liquid glass is on. */
@Composable
private fun WarningsSettingsAction(onOpenAlertSettings: () -> Unit) {
    val label = stringResource(R.string.al_warning_notifications)
    if (liquidGlassActive()) GlassSettingsAction(label, onOpenAlertSettings)
    else PlainSettingsAction(label, onOpenAlertSettings)
}

/** Glass circle button, used when liquid glass is active. */
@Composable
private fun GlassSettingsAction(label: String, onClick: () -> Unit) =
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
        border = glassBorderOr(null),
        modifier = Modifier.size(48.dp).touchPhysics(),
    ) {
        Icon(
            Icons.Rounded.Tune,
            contentDescription = label,
            modifier = Modifier.fillMaxSize().wrapContentSize(),
        )
    }

/** Plain icon button, used when liquid glass is off. */
@Composable
private fun PlainSettingsAction(label: String, onClick: () -> Unit) =
    IconButton(onClick = onClick, modifier = Modifier.touchPhysics()) {
        Icon(Icons.Rounded.Tune, contentDescription = label)
    }

/** Heading for one of the other saved places that has warnings. */
@Composable
private fun OtherPlaceHeading(name: String, w: Modifier) =
    Text(
        text = name,
        style = MaterialTheme.typography.titleLarge,
        modifier = w.padding(horizontal = 4.dp, vertical = 4.dp),
    )

/** Where the warnings come from, shown at the bottom of the screen. */
@Composable
private fun WarningsSources(w: Modifier) =
    Text(
        text = stringResource(R.string.al_warnings_sources),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = w.padding(horizontal = 4.dp),
    )
