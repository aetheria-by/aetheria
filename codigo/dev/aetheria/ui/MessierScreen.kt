package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.Astro
import dev.aetheria.data.DeepSky
import dev.aetheria.data.Forecast
import dev.aetheria.data.MessierCatalog
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.glassBorderColor
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.detail.Gap
import dev.aetheria.ui.detail.Note
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import kotlinx.coroutines.delay
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * The full Messier catalogue as a dedicated screen with search and type
 * filters — not a flat list of 110 items on a card (the user ruled that out).
 * Tapping a row centres the chart on the object and opens its details.
 * The list state, query and filter are hoisted (WeatherApp): back from a
 * catalogue-opened chart returns to the catalogue at the exact scroll
 * position, query and filter the user left.
 */
@Composable
internal fun MessierScreen(
    forecast: Forecast,
    onBack: () -> Unit,
    onCenterChart: (Double, Double, Picked?) -> Unit,
    listState: LazyListState,
    query: String,
    onQueryChange: (String) -> Unit,
    filter: MessierFilter,
    onFilterChange: (MessierFilter) -> Unit,
) {
    val lat = forecast.latitude
    val lon = if (forecast.longitude.isNaN()) 0.0 else forecast.longitude
    // Same 60 s live ticker as the search screen: the "visible now" dots
    // (and the tap positions) follow the real sky, not the hour the
    // forecast was fetched — an object that set 20 minutes ago kept its
    // green dot until the next forecast refresh. Initialised from the
    // device clock, not the model time (which can be up to an hour stale).
    var liveNow by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            liveNow = System.currentTimeMillis() / 1000
        }
    }
    val now = liveNow

    // Current altitude per object, computed once per forecast (not per keystroke).
    val altitudes = remember(now, lat, lon) {
        MessierCatalog.ALL.associate { it.designation to Astro.skyPosition(it.raDeg, it.decDeg, now, lat, lon).altitude }
    }
    val filtered = remember(query, filter) {
        MessierCatalog.ALL.filter { filter.matches(it.kind) && MessierCatalog.matches(it, query) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onBack,
                // 13.8.112: FilledTonalIconButton não tem parâmetro border
                // neste Material3 — a borda de vidro vai no Modifier.
                modifier = Modifier.size(TopCircleButtonSize).touchPhysics().then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ),
            ) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back), modifier = Modifier.size(TopCircleIconSize)) }
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.a5messier_title), style = MaterialTheme.typography.headlineSmallEmphasized)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            item {
                // Rounded pill, like the search screen: the old outlined
                // box read as a square rectangle with a border.
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text(stringResource(R.string.a5messier_search_hint)) },
                    // Text left, magnifier right (the user,
                    // 2026-12-13); while typing the clear button
                    // takes the right corner.
                    trailingIcon = {
                        if (query.isEmpty()) {
                            Icon(Icons.Rounded.Search, null, Modifier.padding(end = 16.dp).size(24.dp))
                        } else {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.touchPhysics().then(
                    if (liquidGlassActive()) Modifier.background(glassOr(Color.Transparent), CircleShape)
                        .border(glassBorderStroke(), CircleShape)
                    else Modifier,
                ),
                            ) { Icon(Icons.Rounded.Clear, null) }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = glassOr(Color.Transparent),
                        unfocusedContainerColor = glassOr(Color.Transparent),
                        focusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.primary),
                        unfocusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.outline),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Gap(12.dp)
            }
            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (f in MessierFilter.entries) {
                        val on = f == filter
                        FilterChip(
                            selected = on,
                            onClick = { onFilterChange(f) },
                            label = { Text(stringResource(f.labelRes)) },
                            leadingIcon = if (on) {
                                { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                            } else {
                                null
                            },
                            // Pills, not slightly-rounded rectangles.
                            shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
                        )
                    }
                }
                Gap(12.dp)
            }
            if (filtered.isEmpty()) {
                item { Note(stringResource(R.string.a5messier_none)) }
            } else {
                items(filtered, key = { it.designation }) { obj ->
                    MessierRow(
                        obj = obj,
                        visibleNow = (altitudes[obj.designation] ?: Double.NEGATIVE_INFINITY) > 0,
                        onClick = {
                            // The exact object, not just its RA/Dec: the
                            // chart opens this object's details every time
                            // instead of guessing the nearest one.
                            val pos = Astro.skyPosition(obj.raDeg, obj.decDeg, now, lat, lon)
                            onCenterChart(obj.raDeg, obj.decDeg, messierPicked(obj, pos.altitude, pos.azimuth))
                        },
                    )
                    Gap(8.dp)
                }
            }
        }
    }
}

/** Type filter. DeepSky.Kind has only NEBULA / CLUSTER / GALAXY, so the groups map directly. Hoisted state lives in WeatherApp, so this is internal. */
internal enum class MessierFilter(val labelRes: Int) {
    ALL(R.string.a5messier_filter_all),
    NEBULA(R.string.a5messier_filter_nebula),
    CLUSTER(R.string.a5messier_filter_cluster),
    GALAXY(R.string.a5messier_filter_galaxy);

    fun matches(kind: DeepSky.Kind): Boolean = when (this) {
        ALL -> true
        NEBULA -> kind == DeepSky.Kind.NEBULA
        CLUSTER -> kind == DeepSky.Kind.CLUSTER
        GALAXY -> kind == DeepSky.Kind.GALAXY
    }
}

@Composable
private fun MessierRow(obj: MessierCatalog.MessierObject, visibleNow: Boolean, onClick: () -> Unit) {
    val monthName = Month.of(obj.bestMonth).getDisplayName(TextStyle.FULL, Locale.getDefault())
    val sizeText = if (obj.sizeArcmin >= 60) "%.1f°".format(obj.sizeArcmin / 60) else "%.0f′".format(obj.sizeArcmin)
    val sub = "${L.s(DeepSky.kindLabel(obj.kind))} · ${obj.constellation} · mag ${"%.1f".format(obj.magnitude)} · $sizeText · " +
        L.s(R.string.a5messier_best_month, monthName)
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(obj.displayName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (visibleNow) {
                    Box(
                        Modifier.size(8.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.a5messier_visible_now),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
