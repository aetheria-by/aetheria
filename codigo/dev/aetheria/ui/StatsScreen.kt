@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package dev.aetheria.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.MaterialTheme
import dev.aetheria.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Text
import dev.aetheria.data.Settings
import androidx.compose.foundation.background
import androidx.compose.material3.toShape
import dev.aetheria.data.Sky
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import dev.aetheria.data.Stats
import dev.aetheria.data.WeatherStats
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import dev.aetheria.ui.components.AppCard
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import dev.aetheria.ui.components.SubScreen
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.Modifier
import dev.aetheria.ui.components.WeatherIcon
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.foundation.layout.size
import java.time.ZoneId
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import java.time.format.DateTimeFormatter
import androidx.compose.material3.MaterialShapes
import java.util.Locale

/** Settings → Activity: streaks, temperature records and the conditions seen so far. */
@Composable
fun StatsScreen(
    settings: Settings,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val stats = remember { Stats.read(context) }
    val fmt = remember(settings) { Fmt(settings, ZoneId.systemDefault()) }
    val since = stats.installedSince?.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
    StatsContent(stats, fmt, since, onBack)
}

/** The activity screen's list: tile rows, the conditions card and the privacy note. */
@Composable
private fun StatsContent(stats: WeatherStats, fmt: Fmt, since: String?, onBack: () -> Unit) =
    SubScreen(stringResource(R.string.s_activity), onBack) { w ->
        item { StreakRow(stats, w) }
        item { RecordsRow(stats, fmt, w) }
        item { TotalsRow(stats, since, w) }
        item { ConditionsCard(stats, w) }
        item { PrivacyNote(w) }
    }

/** The streak tiles: current streak and best streak. */
@Composable
private fun StreakRow(stats: WeatherStats, w: Modifier) =
    Row(w, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            value = "${stats.streak}",
            label = stringResource(R.string.s_stats_streak),
            sub = pluralStringResource(R.plurals.s_stats_days_unit, stats.streak),
            shape = MaterialShapes.Sunny,
            bg = MaterialTheme.colorScheme.primaryContainer,
            fg = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            value = "${stats.bestStreak}",
            label = stringResource(R.string.s_stats_best_streak),
            sub = pluralStringResource(R.plurals.s_stats_days_unit, stats.bestStreak),
            shape = MaterialShapes.Cookie9Sided,
            bg = MaterialTheme.colorScheme.tertiaryContainer,
            fg = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f),
        )
    }

/** The temperature-record tiles: hottest and coldest day seen. */
@Composable
private fun RecordsRow(stats: WeatherStats, fmt: Fmt, w: Modifier) =
    Row(w, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            value = fmt.temp(stats.hottest),
            label = stringResource(R.string.s_stats_hottest),
            sub = stats.hottestWhere,
            shape = MaterialShapes.SoftBurst,
            bg = Color(0xFFFFB59A),
            fg = Color(0xFF3A0B00),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            value = fmt.temp(stats.coldest),
            label = stringResource(R.string.s_stats_coldest),
            sub = stats.coldestWhere,
            shape = MaterialShapes.Flower,
            bg = Color(0xFFB7DCFF),
            fg = Color(0xFF00213D),
            modifier = Modifier.weight(1f),
        )
    }

/** The totals tiles: days checked in and places visited. */
@Composable
private fun TotalsRow(stats: WeatherStats, since: String?, w: Modifier) =
    Row(w, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            value = "${stats.daysCheckedIn}",
            label = stringResource(R.string.s_stats_days_checked_in),
            sub = since?.let { stringResource(R.string.s_stats_since, it) } ?: "",
            shape = MaterialShapes.Cookie12Sided,
            bg = MaterialTheme.colorScheme.secondaryContainer,
            fg = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            value = "${stats.places.size}",
            label = stringResource(R.string.s_stats_places),
            sub = "",
            shape = MaterialShapes.Clover8Leaf,
            bg = MaterialTheme.colorScheme.surfaceContainerHighest,
            fg = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }

/** The card listing every sky condition and whether it has been seen yet. */
@Composable
private fun ConditionsCard(stats: WeatherStats, w: Modifier) =
    AppCard(w) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                text = stringResource(R.string.s_stats_conditions, stats.conditions.size, Sky.entries.size),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                // Centred grid, equal side margins (the user,
                // 2026-12-13): left-aligned rows left the last row
                // and the right margin uneven.
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Sky.entries.forEach { sky -> ConditionCell(sky, sky.ordinal in stats.conditions) }
            }
        }
    }

/** One condition cell: the icon when seen, a question mark otherwise. */
@Composable
private fun ConditionCell(sky: Sky, seen: Boolean) =
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.size(width = 64.dp, height = 84.dp),
    ) {
        Box(
            modifier = Modifier.size(56.dp)
                .clip(MaterialShapes.Cookie6Sided.toShape())
                .background(
                    if (seen) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (seen) WeatherIcon(codeFor(sky), true, Modifier.size(34.dp))
            else Text(
                "?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(skyLabel(sky)),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            color = if (seen) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** Small print at the bottom: the activity data never leaves the device. */
@Composable
private fun PrivacyNote(w: Modifier) =
    Text(
        text = stringResource(R.string.s_stats_privacy),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = w.padding(horizontal = 20.dp),
    )

/** One big number tile: coloured shape on top, label and subtitle below. */
@Composable
private fun StatTile(
    value: String,
    label: String,
    sub: String,
    shape: RoundedPolygon,
    bg: Color,
    fg: Color,
    modifier: Modifier,
) =
    // Every tile the same width (row weights) and height (the
    // user, 2026-12-13): a missing subtitle or a wrapped label used
    // to make neighbouring tiles different heights.
    AppCard(modifier.height(172.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StatTileValue(value, shape, bg, fg)
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 2, textAlign = TextAlign.Center)
            StatTileSub(sub.ifBlank { " " })
        }
    }

/** The coloured shape with the big number of a stat tile. */
@Composable
private fun StatTileValue(value: String, shape: RoundedPolygon, bg: Color, fg: Color) =
    Box(
        modifier = Modifier.size(84.dp).clip(shape.toShape()).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(value, style = MaterialTheme.typography.headlineMediumEmphasized, color = fg, maxLines = 1)
    }

/** The subtitle line of a stat tile. */
@Composable
private fun StatTileSub(sub: String) {
    Text(
        sub,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

/** The string resource for a sky condition's label. */
private fun skyLabel(sky: Sky): Int = when (sky) {
    Sky.CLEAR -> R.string.s_stats_sky_clear
    Sky.PARTLY -> R.string.s_stats_sky_partly
    Sky.CLOUDY -> R.string.s_stats_sky_cloudy
    Sky.FOG -> R.string.s_stats_sky_fog
    Sky.DRIZZLE -> R.string.s_stats_sky_drizzle
    Sky.RAIN -> R.string.s_stats_sky_rain
    Sky.FREEZING -> R.string.s_stats_sky_freezing
    Sky.SNOW -> R.string.s_stats_sky_snow
    Sky.THUNDER -> R.string.s_stats_sky_thunder
}

private fun codeFor(sky: Sky): Int = when (sky) {
    Sky.CLEAR -> 0
    Sky.PARTLY -> 2
    Sky.CLOUDY -> 3
    Sky.FOG -> 45
    Sky.DRIZZLE -> 53
    Sky.RAIN -> 63
    Sky.FREEZING -> 66
    Sky.SNOW -> 73
    Sky.THUNDER -> 95
}
