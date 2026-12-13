@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.detail

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Verified
import dev.aetheria.L
import androidx.compose.foundation.shape.CircleShape
import dev.aetheria.R
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.data.Forecast
import androidx.compose.material3.Icon
import dev.aetheria.data.Observation
import androidx.compose.material3.MaterialTheme
import dev.aetheria.ui.Fmt
import androidx.compose.material3.Surface

/**
 * Text for the observation badge: "Locally verified · EHAM 12 km".
 * Shown when a nearby station observation corrected the forecast.
 */
fun observationLabel(o: Observation, fmt: Fmt): String {
    // HM (2026-12-10): o ".0 " só existia em locales com ponto
    // decimal — em pt-BR o fmt.km dá "12,0 km" e o selo mostrava
    // "EHAM 12,0 km" em vez de "EHAM 12 km". A vírgula também conta.
    val distance = fmt.km(o.distanceKm).replace(Regex("[.,]0 "), " ")
    return L.s(R.string.dt_obs_label, o.stationId, distance)
}

/** The icon + label row inside the observation pill, kept separate so the badge stays small. */
@Composable
private fun VerifiedPillRow(label: String) =
    Row(
        modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

/** Tonal pill for the hero or header; hidden entirely when no correction was applied. */
@Composable
fun ObservationBadge(
    f: Forecast,
    fmt: Fmt,
    modifier: Modifier = Modifier,
) {
    val applied = f.observation?.takeIf { it.applied } ?: return
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
    ) {
        VerifiedPillRow(observationLabel(applied, fmt))
    }
}
