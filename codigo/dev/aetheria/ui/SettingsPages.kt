@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialShapes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.rounded.Air
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Compress
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.material3.Icon
import dev.aetheria.R
import dev.aetheria.inSentence
import androidx.compose.material.icons.rounded.LightMode
import dev.aetheria.data.DistanceUnit
import androidx.compose.material.icons.rounded.Navigation
import dev.aetheria.data.PrecipUnit
import androidx.compose.material.icons.rounded.Nightlight
import dev.aetheria.data.PressureUnit
import androidx.compose.material.icons.rounded.Public
import dev.aetheria.data.Settings
import androidx.compose.material.icons.rounded.SatelliteAlt
import dev.aetheria.data.TempUnit
import androidx.compose.material.icons.rounded.Schedule
import dev.aetheria.data.WindUnit
import androidx.compose.material.icons.rounded.Science
import dev.aetheria.ui.components.AppCard
import androidx.compose.material.icons.rounded.Star
import dev.aetheria.ui.components.Metric
import androidx.compose.material.icons.rounded.Straighten
import dev.aetheria.ui.components.SettingsChoice
import androidx.compose.material.icons.rounded.Thermostat
import dev.aetheria.ui.components.SettingsGroup
import dev.aetheria.ui.components.SettingsItemSurface
import dev.aetheria.ui.components.SettingsRowIcon
import dev.aetheria.ui.components.SettingsRowInset
import androidx.compose.material.icons.rounded.ViewDay
import dev.aetheria.ui.components.SettingsSwitch
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import dev.aetheria.ui.components.SubScreen
import androidx.compose.material.icons.rounded.WbSunny

/**
 * Settings → Layout: what the astronomy sections contain, and the
 * reorderable Umbral/Lume option rows (same rows, same saved order as
 * the tabs' "Organizar" — dragging them here reorders them there too).
 */
@Composable
fun LayoutScreen(
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    // Which tab's section to open on (0 Início, 1 Umbral, 2 Lume) and
    // whether organize mode starts on — the tabs' "Organizar" button
    // opens this screen straight into dragging (2026-12-13).
    initialSection: Int = 0,
    startOrganizing: Boolean = false,
) {
    // Organize mode for the option rows, like the Umbral/Lume tabs: the
    // button sits in the SubScreen bar (coordinator decision — the same
    // place as the tabs' "Organizar", instead of a stray button in the
    // middle of the list), and the list stops scrolling while a row is
    // being dragged.
    // Organize mode survives rotation (rememberSaveable): with plain
    // remember, rotating while organising silently dropped the mode
    // (and the drag handles) mid-reorder. The transient drag flag
    // stays plain remember — a drag never survives rotation anyway.
    var organizing by rememberSaveable(initialSection, startOrganizing) { mutableStateOf(startOrganizing) }
    var navDragging by remember { mutableStateOf(false) }
    SubScreen(
        stringResource(R.string.s_layout),
        onBack,
        actions = { OrganizeToggleButton(organizing) { organizing = !organizing } },
        userScrollEnabled = !navDragging,
        initialItemIndex = initialSection,
    ) { w ->
        // Same persistence as "Organizar" in the Umbral/Lume tabs.
        val onSaveNavOrder: (Metric, List<String>) -> Unit = { m, names ->
            update { if (m == Metric.MOON) it.copy(navOrderMoon = names) else it.copy(navOrderSun = names) }
        }
        item { LayoutHomeSection(w, settings, update, organizing) { navDragging = it } }
        item { MoonSection(w, settings, update, onSaveNavOrder, organizing) { navDragging = it } }
        item { SunSection(w, settings, update, onSaveNavOrder, organizing) { navDragging = it } }
    }
}

/** The home section of the layout screen: the astronomy rows at the top. */
@Composable
private fun LayoutHomeSection(
    w: Modifier,
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    organizing: Boolean,
    onDraggingChange: (Boolean) -> Unit,
) =
    SettingsGroup(stringResource(R.string.a4set_layout_home), w, grouped = false) {
        // One rhythm for the whole screen: the hint card and the rows sit
        // 8.dp apart, like the rows inside each list — the group's own
        // 4.dp gap would pull the hint onto the first row.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The hint lives in a contoured card like every other row on
            // this screen, not as bare text between the cards.
            AppCard {
                Text(
                    stringResource(R.string.a4set_layout_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = SettingsRowInset, vertical = 16.dp),
                )
            }
            DraggableSectionRows(homeEntries(settings), organizing, onDraggingChange) { keys ->
                update { it.copy(homeCardOrder = keys) }
            }
        }
    }

/** The moon section of the layout screen, with its reorderable option rows. */
@Composable
private fun MoonSection(
    w: Modifier,
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onSaveNavOrder: (Metric, List<String>) -> Unit,
    organizing: Boolean,
    onDraggingChange: (Boolean) -> Unit,
) =
    SettingsGroup(stringResource(R.string.m_metric_moon), w, grouped = false) {
        // One rhythm for the whole screen: the three blocks sit 8.dp
        // apart, like the rows inside each list.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DraggableSectionRows(tabEntries(Metric.MOON, settings, beforeNav = true), organizing, onDraggingChange) { keys ->
                update { saveTabBlockOrder(it, Metric.MOON, keys, beforeNav = true) }
            }
            // The option rows, reorderable exactly like "Organizar" in the Umbral tab.
            OrganizableNavCards(Metric.MOON, settings, onSaveNavOrder, open = null, organizing = organizing, onDraggingChange = onDraggingChange, grouped = true)
            DraggableSectionRows(tabEntries(Metric.MOON, settings, beforeNav = false), organizing, onDraggingChange) { keys ->
                update { saveTabBlockOrder(it, Metric.MOON, keys, beforeNav = false) }
            }
        }
    }

/** The sun section of the layout screen, with its reorderable option rows. */
@Composable
private fun SunSection(
    w: Modifier,
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onSaveNavOrder: (Metric, List<String>) -> Unit,
    organizing: Boolean,
    onDraggingChange: (Boolean) -> Unit,
) =
    SettingsGroup(stringResource(R.string.m_metric_sun), w, grouped = false) {
        // One rhythm for the whole screen: the three blocks sit 8.dp
        // apart, like the rows inside each list.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DraggableSectionRows(tabEntries(Metric.SUN, settings, beforeNav = true), organizing, onDraggingChange) { keys ->
                update { saveTabBlockOrder(it, Metric.SUN, keys, beforeNav = true) }
            }
            // The option rows, reorderable exactly like "Organizar" in the Lume tab.
            OrganizableNavCards(Metric.SUN, settings, onSaveNavOrder, open = null, organizing = organizing, onDraggingChange = onDraggingChange, grouped = true)
            DraggableSectionRows(tabEntries(Metric.SUN, settings, beforeNav = false), organizing, onDraggingChange) { keys ->
                update { saveTabBlockOrder(it, Metric.SUN, keys, beforeNav = false) }
            }
        }
    }

/** One section's rows: each run of rows in one grouped card, headers as captions between cards. */
@Composable
private fun SectionList(entries: List<LayoutEntry>) =
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var run = mutableListOf<LayoutEntry.Row>()
        @Composable
        fun flush() {
            if (run.isEmpty()) return
            val rows = run
            SettingsGroup(null) {
                rows.forEachIndexed { index, row -> SectionRow(row.title, row.icon, index, rows.size) }
            }
            run = mutableListOf()
        }
        for (entry in entries) {
            when (entry) {
                is LayoutEntry.Header -> { flush(); SectionHeader(entry.title) }
                is LayoutEntry.Row -> run.add(entry)
            }
        }
        flush()
    }

/** A header caption between two row cards, aligned with the row icons. */
@Composable
private fun SectionHeader(title: String) =
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = SettingsRowInset, top = 6.dp),
    )

/** One informational row of a layout section: plain icon and title. */
@Composable
private fun SectionRow(
    title: String,
    icon: ImageVector,
    index: Int,
    count: Int,
    organizing: Boolean = false,
    dragging: Boolean = false,
    modifier: Modifier = Modifier,
) =
    SettingsItemSurface(index, count, modifier = modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .then(
                    if (dragging) Modifier.background(
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                        RoundedCornerShape(20.dp),
                    ) else Modifier,
                )
                .padding(horizontal = SettingsRowInset, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsRowIcon(icon)
            Spacer(Modifier.width(14.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (organizing) {
                Icon(
                    Icons.Rounded.DragHandle,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

/**
 * One block of layout rows, every row draggable in organize mode with
 * the same long-press drag as the option rows: the row follows the
 * finger, swaps with each neighbour crossed, and the new key order is
 * saved once when the drag ends (2026-12-13: handles on every section
 * of every tab, not only the option rows).
 */
@Composable
private fun DraggableSectionRows(
    entries: List<LayoutEntry>,
    organizing: Boolean,
    onDraggingChange: (Boolean) -> Unit,
    onReorder: (List<String>) -> Unit,
) {
    val rows = entries.filterIsInstance<LayoutEntry.Row>()
    var dragRows by remember { mutableStateOf<List<LayoutEntry.Row>?>(null) }
    val display = dragRows ?: rows
    val current by rememberUpdatedState(display)
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }

    fun swap(key: String, dy: Float): Float {
        var list = current
        var rest = dy
        val height = heights[key] ?: return dy
        while (true) {
            val from = list.indexOfFirst { it.key == key }
            if (from < 0) break
            when {
                rest > 0 && from < list.lastIndex -> {
                    val nextHeight = heights[list[from + 1].key] ?: break
                    if (rest <= height / 2f + nextHeight / 2f) break
                    val moved = list.toMutableList()
                    moved.add(from + 1, moved.removeAt(from))
                    list = moved
                    rest -= nextHeight
                }
                rest < 0 && from > 0 -> {
                    val prevHeight = heights[list[from - 1].key] ?: break
                    if (rest >= -(prevHeight / 2f + height / 2f)) break
                    val moved = list.toMutableList()
                    moved.add(from - 1, moved.removeAt(from))
                    list = moved
                    rest += prevHeight
                }
                else -> break
            }
        }
        if (list !== current) dragRows = list
        return rest
    }

    SettingsGroup(null) {
        display.forEachIndexed { index, row ->
            key(row.key) {
                val isDragging = dragKey == row.key
                SectionRow(
                    row.title, row.icon, index, display.size,
                    organizing = organizing,
                    dragging = isDragging,
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .onGloballyPositioned { if (it.size.height > 0 && heights[row.key] != it.size.height) heights[row.key] = it.size.height }
                        .graphicsLayer { translationY = if (isDragging) dragDy else 0f }
                        .then(
                            if (organizing) Modifier.pointerInput(row.key) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { dragKey = row.key; dragDy = 0f; onDraggingChange(true) },
                                    onDragEnd = {
                                        dragKey = null; dragDy = 0f; onDraggingChange(false)
                                        onReorder(current.map { it.key })
                                        dragRows = null
                                    },
                                    onDragCancel = {
                                        dragKey = null; dragDy = 0f; onDraggingChange(false)
                                        if (dragRows != null) onReorder(current.map { it.key })
                                        dragRows = null
                                    },
                                ) { change, dragAmount ->
                                    change.consume()
                                    dragDy = swap(row.key, dragDy + dragAmount.y)
                                }
                            } else Modifier,
                        ),
                )
            }
        }
    }
}

/** Saves one block's new order back into the tab's full section order, keeping the option rows and the other block where they were. */
private fun saveTabBlockOrder(settings: Settings, metric: Metric, blockKeys: List<String>, beforeNav: Boolean): Settings {
    val full = orderedTabSections(metric, settings, hasAir = true)
    val navAt = full.indexOf("navcards").let { if (it < 0) full.size else it }
    val merged = if (beforeNav) blockKeys + full.drop(navAt) else full.take(navAt + 1) + blockKeys
    return if (metric == Metric.MOON) settings.copy(sectionOrderMoon = merged)
    else settings.copy(sectionOrderSun = merged)
}

/**
 * As linhas derivam das ordens reais (DEFAULT_HOME_CARDS /
 * DEFAULT_TAB_SECTIONS): a lista fixa antiga ficou desatualizada —
 * secções novas (escuro total, lista da noite, apagão, memória do céu…)
 * nunca apareceram aqui e a ordem já não era a das abas. Uma chave nova
 * sem título mapeado aparece com a própria chave, para se notar.
 */
@Composable
private fun homeEntries(settings: Settings): List<LayoutEntry> = orderedHomeCards(settings.homeCardOrder).map { key ->
    when (key) {
        "hero" -> LayoutEntry.Row(key, stringResource(R.string.d_card_current), Icons.Rounded.WbSunny, MaterialShapes.Sunny)
        "skychart" -> LayoutEntry.Row(key, stringResource(R.string.a5chart_title), Icons.Rounded.AutoAwesome, MaterialShapes.Cookie6Sided)
        "milkyway" -> LayoutEntry.Row(key, stringResource(R.string.dt_milky_way), Icons.Rounded.Bedtime, MaterialShapes.Gem)
        "stargazing" -> LayoutEntry.Row(key, stringResource(R.string.dt_stargazing_tonight), Icons.Rounded.AutoAwesome, MaterialShapes.Sunny)
        "nights" -> LayoutEntry.Row(key, pluralStringResource(R.plurals.dt_next_nights, 30, 30), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf)
        "sunarc" -> LayoutEntry.Row(key, stringResource(R.string.a4set_sun_arc), Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst)
        "suntoday" -> LayoutEntry.Row(key, stringResource(R.string.dt_sun_today), Icons.Rounded.WbSunny, MaterialShapes.Sunny)
        "daylight" -> LayoutEntry.Row(key, stringResource(R.string.dt_daylight), Icons.Rounded.ViewDay, MaterialShapes.Cookie9Sided)
        "activity" -> LayoutEntry.Row(key, stringResource(R.string.s_activity), Icons.Rounded.CalendarMonth, MaterialShapes.Cookie6Sided)
        else -> LayoutEntry.Row(key, key, Icons.Rounded.Info, MaterialShapes.Circle)
    }
}

/** Secções da aba [metric] antes/depois das linhas de opções (navcards). */
@Composable
private fun tabEntries(metric: Metric, settings: Settings, beforeNav: Boolean): List<LayoutEntry> {
    val keys = orderedTabSections(metric, settings, hasAir = true)
    val navAt = keys.indexOf("navcards").let { if (it < 0) keys.size else it }
    val slice = if (beforeNav) keys.take(navAt) else keys.drop(navAt + 1)
    return slice.map { key -> tabEntry(metric, key) }
}

@Composable
private fun tabEntry(metric: Metric, key: String): LayoutEntry = when (key) {
    "darkwindow" -> LayoutEntry.Row(key, "Escuro total hoje", Icons.Rounded.DarkMode, MaterialShapes.Cookie6Sided)
    "moon" -> LayoutEntry.Row(key, Metric.MOON.title, Icons.Rounded.DarkMode, MaterialShapes.Cookie9Sided)
    "seeing" -> LayoutEntry.Row(key, stringResource(R.string.a5seeing_title), Icons.Rounded.Visibility, MaterialShapes.Cookie6Sided)
    "nightclouds" -> LayoutEntry.Row(key, stringResource(R.string.a5clouds_title), Icons.Rounded.Cloud, MaterialShapes.Cookie6Sided)
    "satellites" -> LayoutEntry.Row(key, stringResource(R.string.a3feat_sat_title), Icons.Rounded.SatelliteAlt, MaterialShapes.Cookie6Sided)
    "notvisible" -> LayoutEntry.Row(key, "Hoje não dá", Icons.Rounded.Visibility, MaterialShapes.Cookie6Sided)
    "nightlist" -> LayoutEntry.Row(key, "Lista da noite", Icons.Rounded.Book, MaterialShapes.Cookie6Sided)
    "eyetimer" -> LayoutEntry.Row(key, "Adaptar o olho", Icons.Rounded.Schedule, MaterialShapes.Cookie6Sided)
    "blackout" -> LayoutEntry.Row(key, "Apagão de luz", Icons.Rounded.DarkMode, MaterialShapes.Cookie6Sided)
    "comets" -> LayoutEntry.Row(key, stringResource(R.string.a5comets_title), Icons.Rounded.Science, MaterialShapes.Cookie6Sided)
    "cloud" -> LayoutEntry.Row(key, Metric.CLOUD.title, Icons.Rounded.Cloud, MaterialShapes.Cookie7Sided)
    "precip" -> LayoutEntry.Row(key, Metric.PRECIP.title, Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided)
    "visibility" -> LayoutEntry.Row(key, Metric.VISIBILITY.title, Icons.Rounded.Visibility, MaterialShapes.Oval)
    "air" -> LayoutEntry.Row(key, Metric.AIR.title, Icons.Rounded.Air, MaterialShapes.Cookie6Sided)
    "sun" -> LayoutEntry.Row(key, Metric.SUN.title, Icons.Rounded.WbSunny, MaterialShapes.Sunny)
    "uv" -> LayoutEntry.Row(key, Metric.UV.title, Icons.Rounded.LightMode, MaterialShapes.Sunny)
    "feels" -> LayoutEntry.Row(key, Metric.FEELS.title, Icons.Rounded.Thermostat, MaterialShapes.Arch)
    "cooling" -> LayoutEntry.Row(key, stringResource(R.string.dt_cooling_comfort), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided)
    "chart" -> LayoutEntry.Row(key, stringResource(R.string.d_card_hourly), Icons.Rounded.Schedule, MaterialShapes.Cookie4Sided)
    "days" -> LayoutEntry.Row(key, stringResource(R.string.d_card_daily), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf)
    "mooncal" -> LayoutEntry.Row(key, pluralStringResource(R.plurals.dt_next_nights, 30, 30), Icons.Rounded.CalendarMonth, MaterialShapes.Cookie9Sided)
    "suntable" -> LayoutEntry.Row(key, stringResource(R.string.dt_sunrise_sunset), Icons.Rounded.CalendarMonth, MaterialShapes.SoftBurst)
    "skymemory" -> LayoutEntry.Row(key, "Memória do céu local", Icons.Rounded.Info, MaterialShapes.Cookie6Sided)
    "about" -> LayoutEntry.Row(
        key, stringResource(R.string.dt_about_metric, metric.title.inSentence()),
        Icons.Rounded.Info, MaterialShapes.Circle,
    )
    else -> LayoutEntry.Row(key, key, Icons.Rounded.Info, MaterialShapes.Circle)
}

/** Settings → Units: temperature, wind, precipitation, pressure, distance and clock format. */
@Composable
fun UnitsScreen(
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
) =
    SubScreen(stringResource(R.string.s_units), onBack) { w ->
        item { UnitsGroup(settings, update, w) }
        item { UnitsPresets(update, w) }
    }

/** The six unit pickers on the units screen: temperature, wind, precipitation, pressure, distance, clock. */
@Composable
private fun UnitsGroup(settings: Settings, update: ((Settings) -> Settings) -> Unit, w: Modifier) =
    SettingsGroup(null, w) {
        val total = 6
        SettingsChoice(
            stringResource(R.string.s_units_temperature), Icons.Rounded.Thermostat, MaterialShapes.Arch, 0, total,
            TempUnit.entries, settings.tempUnit,
            { if (it == TempUnit.C) "°C" else "°F" },
        ) { v -> update { it.copy(tempUnit = v) } }
        SettingsChoice(
            stringResource(R.string.s_units_wind), Icons.Rounded.Air, MaterialShapes.Cookie6Sided, 1, total,
            WindUnit.entries, settings.windUnit,
            { when (it) { WindUnit.KMH -> "km/h"; WindUnit.MS -> "m/s"; WindUnit.MPH -> "mph"; WindUnit.KN -> "kn" } },
        ) { v -> update { it.copy(windUnit = v) } }
        SettingsChoice(
            stringResource(R.string.s_units_precip), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided, 2, total,
            PrecipUnit.entries, settings.precipUnit,
            { if (it == PrecipUnit.MM) "mm" else "in" },
        ) { v -> update { it.copy(precipUnit = v) } }
        SettingsChoice(
            stringResource(R.string.s_units_pressure), Icons.Rounded.Compress, MaterialShapes.Gem, 3, total,
            PressureUnit.entries, settings.pressureUnit,
            { when (it) { PressureUnit.HPA -> "hPa"; PressureUnit.INHG -> "inHg"; PressureUnit.MMHG -> "mmHg" } },
        ) { v -> update { it.copy(pressureUnit = v) } }
        SettingsChoice(
            stringResource(R.string.s_units_distance), Icons.Rounded.Straighten, MaterialShapes.Pill, 4, total,
            DistanceUnit.entries, settings.distanceUnit,
            { if (it == DistanceUnit.KM) "km" else "mi" },
        ) { v -> update { it.copy(distanceUnit = v) } }
        SettingsSwitch(
            stringResource(R.string.s_units_24h), stringResource(R.string.s_units_24h_sub), Icons.Rounded.Schedule,
            MaterialShapes.Cookie12Sided, 5, total, settings.use24h,
        ) { v -> update { it.copy(use24h = v) } }
    }

/** The presets block at the bottom of the units screen. */
@Composable
private fun UnitsPresets(update: ((Settings) -> Settings) -> Unit, w: Modifier) =
    SettingsGroup(stringResource(R.string.s_units_presets), w) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)) {
            UnitPresetButtons(update)
        }
    }

/** The Metric / Imperial / UK preset buttons at the bottom of the units screen. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.UnitPresetButtons(update: ((Settings) -> Settings) -> Unit) {
    TextButton(modifier = Modifier.weight(1f).touchPhysics(), onClick = {
        update {
            it.copy(
                tempUnit = TempUnit.C, windUnit = WindUnit.KMH, precipUnit = PrecipUnit.MM,
                pressureUnit = PressureUnit.HPA, distanceUnit = DistanceUnit.KM, use24h = true,
            )
        }
    }) { Text(stringResource(R.string.s_units_preset_metric)) }
    TextButton(modifier = Modifier.weight(1f).touchPhysics(), onClick = {
        update {
            it.copy(
                tempUnit = TempUnit.F, windUnit = WindUnit.MPH, precipUnit = PrecipUnit.IN,
                pressureUnit = PressureUnit.INHG, distanceUnit = DistanceUnit.MI, use24h = false,
            )
        }
    }) { Text(stringResource(R.string.s_units_preset_imperial)) }
    TextButton(modifier = Modifier.weight(1f).touchPhysics(), onClick = {
        update {
            it.copy(
                tempUnit = TempUnit.C, windUnit = WindUnit.MPH, precipUnit = PrecipUnit.MM,
                pressureUnit = PressureUnit.HPA, distanceUnit = DistanceUnit.MI, use24h = true,
            )
        }
    }) { Text(stringResource(R.string.s_units_preset_uk)) }
}

/** One row or header of the layout screen's sections. */
private sealed interface LayoutEntry {
    data class Row(val key: String, val title: String, val icon: ImageVector, val shape: RoundedPolygon) : LayoutEntry
    data class Header(val title: String) : LayoutEntry
}
