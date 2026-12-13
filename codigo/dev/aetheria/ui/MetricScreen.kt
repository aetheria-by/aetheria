@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialShapes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.toShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.remember
import androidx.compose.material.icons.rounded.Book
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.geometry.Size
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.runtime.key
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.drawText
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Science
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.FilledTonalIconButton
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Icon
import java.time.LocalDate
import dev.aetheria.L
import androidx.compose.material3.LinearWavyProgressIndicator
import kotlin.math.roundToInt
import dev.aetheria.R
import dev.aetheria.data.Comets
import dev.aetheria.data.Day
import dev.aetheria.data.Forecast
import dev.aetheria.data.Indices
import dev.aetheria.data.MeteorShowers
import dev.aetheria.data.Planets
import dev.aetheria.data.Seeing
import dev.aetheria.data.Settings
import dev.aetheria.data.SkyPointer
import dev.aetheria.data.WeatherInfo
import dev.aetheria.inSentence
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.LiveCompass
import dev.aetheria.ui.components.Metric
import dev.aetheria.ui.components.MoonPhase
import dev.aetheria.ui.components.MorphingBlob
import dev.aetheria.ui.components.SectionCard
import dev.aetheria.ui.components.SettingsGroup
import dev.aetheria.ui.components.SettingsItemSurface
import dev.aetheria.ui.components.SettingsRowIcon
import dev.aetheria.ui.components.SettingsRowInset
import dev.aetheria.ui.components.ShapeBadge
import dev.aetheria.ui.components.WaterFill
import dev.aetheria.ui.components.WeatherIcon
import dev.aetheria.ui.components.cardBackdrop
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassOnLightContentColor
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.rememberHeading
import dev.aetheria.ui.components.rememberSlosh
import dev.aetheria.ui.components.uvColor
import dev.aetheria.ui.detail.AirSections
import dev.aetheria.ui.detail.CloudSections
import dev.aetheria.ui.detail.CoolingComfortCard
import dev.aetheria.ui.detail.FactRow
import dev.aetheria.ui.detail.FeelsSections
import dev.aetheria.ui.detail.FireHero
import dev.aetheria.ui.detail.FireSections
import dev.aetheria.ui.detail.HumiditySections
import dev.aetheria.ui.detail.MoonCalendar
import dev.aetheria.ui.detail.MoonHeroText
import dev.aetheria.ui.detail.MoonSections
import dev.aetheria.ui.detail.NightCloudsSection
import dev.aetheria.ui.detail.Note
import dev.aetheria.ui.detail.PrecipSections
import dev.aetheria.ui.detail.SatellitesSection
import dev.aetheria.ui.detail.SkySections
import dev.aetheria.ui.detail.SunArc
import dev.aetheria.ui.detail.SunHeroTimes
import dev.aetheria.ui.detail.SunSections
import dev.aetheria.ui.detail.UvSections
import dev.aetheria.ui.detail.VisibilitySections
import dev.aetheria.ui.detail.fireSeries
import dev.aetheria.ui.theme.WeatherMood
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import java.util.Locale

private val Teal = Color(0xFF35C7B0)
private val Slate = Color(0xFF9AA6B5)
private val Amber = Color(0xFFFFB627)
private val Blue = Color(0xFF4A9EFF)

private val POLLEN_NAMES = listOf(
    R.string.dt_pollen_alder, R.string.dt_pollen_birch,
    R.string.dt_pollen_grass, R.string.dt_pollen_mugwort,
    R.string.dt_pollen_olive, R.string.dt_pollen_ragweed,
)

/** True when the value is a real number (not NaN). */
private fun Double.ok() = !isNaN()
private fun List<Double>.cleanMax() = filter { it.ok() }.maxOrNull() ?: Double.NaN
private fun List<Double>.cleanMin() = filter { it.ok() }.minOrNull() ?: Double.NaN

private fun aqiColor(v: Double): Color {
    if (v.isNaN()) return Slate
    return Color(WeatherInfo.usAqi(v).color)
}

private fun pollenColor(v: Double): Color {
    val fraction = WeatherInfo.pollenLevel(if (v.isNaN()) 0.0 else v).second
    if (fraction <= 0.25f) return Color(0xFF4CAF50)
    if (fraction <= 0.5f) return Color(0xFFFFC107)
    if (fraction <= 0.75f) return Color(0xFFFF9800)
    return Color(0xFFF44336)
}

/** One plotted series over time: values, labels and the optional second line. */
private class Series(
    val times: List<Long>, val icons: List<Pair<Int, Boolean>>?,
    val values: List<Double>, val label: (Double) -> String,
    val bars: Boolean, val color: Color,
    val bottom: ((Int) -> String)? = null, val bottomColor: Color? = null,
    val lo: Double? = null, val hi: Double? = null,
    val second: List<Double>? = null, val secondName: String? = null,
    val barColor: ((Double) -> Color)? = null,
)

/** One day's range bar, from [min] to [max] on the shared scale. */
private class DayRange(
    val date: LocalDate,
    val code: Int?,
    val min: Double,
    val max: Double,
    val minText: String,
    val maxText: String,
    val color: Color,
    val extra: String = "",
)

/** Metrics whose detail screen shows the insight cards between the hero and the hourly chart. Umbral/Lume (SUN/MOON) are not here: they are tab sections, rendered one item per section above, so their TopSections branches would be dead code. */
private val TOP_SECTIONS = setOf(
    Metric.HUMIDITY, Metric.UV, Metric.FEELS, Metric.VISIBILITY, Metric.PRECIP,
    Metric.CLOUD, Metric.SKY, Metric.AIR, Metric.FIRE,
)

/**
 * One metric in detail — or one of the two tabs (Umbral = MOON,
 * Lume = SUN), whose content sections are reorderable.
 */
@Composable
fun MetricScreen(
    f: Forecast,
    settings: Settings,
    metric: Metric,
    onBack: () -> Unit,
    // The Umbral/Lume tabs have no back button: navigation is the bottom
    // bar, and the button did nothing there. Detail screens opened on top
    // of a tab (stack > 1) still show it, so back keeps working there.
    showBack: Boolean = true,
    pointerFocus: SkyPointer.SkyTarget? = null,
    onClearPointerFocus: (() -> Unit)? = null,
    // Hoisted list state: the scroll position survives leaving the screen
    // (opening an option and coming back) instead of resetting to the top.
    listState: androidx.compose.foundation.lazy.LazyListState,
    // Saves the option order for a tab (Umbral/Lume) when it is reordered.
    onSaveNavOrder: ((Metric, List<String>) -> Unit)? = null,
    // Saves the content-section order for a tab (Umbral/Lume) when it is
    // reordered with the tab's "Organizar" button (see below).
    onSaveSectionOrder: ((Metric, List<String>) -> Unit)? = null,
    // Opens the Layout/Organizar menu on this tab's section (the
    // "Organizar" button at the end of the tab, 2026-12-13).
    onOpenLayout: ((Metric) -> Unit)? = null,
    // Whether this tab is the visible one — the pointer card's sensors and
    // camera only run while it is (see SkyPointerCard). The tab host
    // passes false for the tabs underneath.
    active: Boolean = true,
) {
    val fmt = remember(settings, f.zone) { Fmt(settings, f.zone) }
    // Chaves baratas em vez de `f` inteiro: remember comparava a
    // Forecast por equals (listas hourlyAll/daily inteiras) a cada
    // recomposição. Lugar+fetchedAt+modelo identificam o conteúdo
    // (mesma identidade do TabComputeCache); settings fica — as
    // unidades entram nos valores formatados. O cálculo em si é
    // dezenas de itens (48 h / ~16 dias): Default só trocava isso
    // por cartões a aparecerem depois (chart/days fora da ordem das
    // abas), por isso fica síncrono e memorizado.
    val days = remember(f.latitude, f.longitude, f.fetchedAt, f.model, settings, metric) { daysFor(f, fmt, metric) }
    val series = remember(f.latitude, f.longitude, f.fetchedAt, f.model, settings, metric) { seriesFor(f, fmt, metric) }

    // "Organizar" for the Umbral/Lume content sections: the same pattern
    // as the Início cards and the option rows — long-press a card and drag
    // it; the order is saved on the device, per tab, as soon as a drag
    // ends. Only the two tabs have reorderable sections; the other metric
    // detail screens keep their single "insights" item.
    val tabSections = metric == Metric.MOON || metric == Metric.SUN
    // Sections that render nothing are left out of the reorderable list:
    // "chart" and "days" emit no card on the Umbral/Lume tabs (seriesFor
    // returns null and daysFor returns emptyList() for SUN/MOON), so
    // their item stays 0 high, never registers a height, and swapSection
    // refuses every swap past them — which stranded "mooncal"/"suntable"
    // and "about" at the end of the list. The condition mirrors
    // TabSectionContent.
    // The saved order keeps the sections that are not on screen right now
    // in their places: "air" while there is no air-quality data, and
    // "chart"/"days", which never render on the tabs. Saving the filtered
    // list instead dropped them, so any drag done while air data was absent
    // moved "air" to the end of the list when the data came back — its
    // saved position was lost. mergeSavedOrder below puts the dragged
    // (visible) keys back into the full order, leaving the absent ones
    // where they were.
    // A ordem COMPLETA, com as secções ausentes agora ("air" sem dados):
    // era orderedTabSections(..., f.air != null), que excluía "air" da
    // ordem completa — reordenar sem dados de ar gravava a ordem sem
    // "air" e, quando os dados voltavam, ela caía para o fim. A lista
    // visível abaixo é que filtra o que não renderiza.
    val fullSectionOrder = orderedTabSections(metric, settings, hasAir = true)
    // During a drag the visible order lives locally; saving on every swap
    // rewrote ~40 preference keys and recomposed the app mid-gesture. The
    // merged order is written once, when the drag ends or is cancelled.
    var dragSectionOrder by remember { mutableStateOf<List<String>?>(null) }
    val sectionOrder = dragSectionOrder ?: fullSectionOrder
        .filter { key ->
            when (key) {
                "chart" -> series != null && series.values.isNotEmpty()
                "days" -> days.isNotEmpty()
                "air" -> f.air != null
                else -> true
            }
        }

    /** Puts a reordered visible list back into the full saved order, keeping sections that are absent right now ("air", "chart", "days") in their places. */
    fun mergeSavedOrder(moved: List<String>): List<String> {
        val order = moved.iterator()
        return fullSectionOrder.map { key ->
            if (key in moved && order.hasNext()) order.next() else key
        }
    }
    val currentSectionOrder by rememberUpdatedState(sectionOrder)
    var organizing by remember { mutableStateOf(false) }
    // Organize mode does not survive leaving the tab (switching tab or
    // pushing a screen makes this tab inactive), same as Início.
    LaunchedEffect(active) { if (!active) organizing = false }
    var dragKey by remember { mutableStateOf<String?>(null) }
    // A nav row being dragged (see NavCardsBody): like a section drag,
    // the list must not scroll under the finger.
    var navDragging by remember { mutableStateOf(false) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    val spacingPx = with(LocalDensity.current) { 14.dp.toPx() }

    fun swapSection(key: String, dy: Float): Float {
        // Swap with EVERY neighbour crossed in this one event (same
        // fix as Início): one swap per pointer event left the
        // section lagging behind a fast finger.
        var list = currentSectionOrder
        var rest = dy
        val height = heights[key] ?: return dy
        while (true) {
            val from = list.indexOf(key)
            if (from < 0) break
            when {
                rest > 0 && from < list.lastIndex -> {
                    val nextHeight = heights[list[from + 1]] ?: break
                    if (rest <= height / 2f + spacingPx + nextHeight / 2f) break
                    val moved = list.toMutableList()
                    moved.add(from + 1, moved.removeAt(from))
                    list = moved
                    rest -= nextHeight + spacingPx
                }
                rest < 0 && from > 0 -> {
                    val prevHeight = heights[list[from - 1]] ?: break
                    if (rest >= -(prevHeight / 2f + spacingPx + height / 2f)) break
                    val moved = list.toMutableList()
                    moved.add(from - 1, moved.removeAt(from))
                    list = moved
                    rest += prevHeight + spacingPx
                }
                else -> break
            }
        }
        if (list !== currentSectionOrder) dragSectionOrder = list
        return rest
    }

    /** The card holding the next-days ranges. */
    @Composable
    fun DaysSectionCard(days: List<DayRange>, fmt: Fmt) =
        SectionCard(pluralStringResource(R.plurals.dt_next_days, days.size, days.size), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf) {
            DayRanges(days, fmt)
        }

    /** The "next days" item of the tail, or nothing when there are no days. */
    fun LazyListScope.daysItem(w: Modifier, days: List<DayRange>, fmt: Fmt) {
        if (days.isEmpty()) return
        item(key = "days", content = { Box(w) { DaysSectionCard(days, fmt) } })
    }

    /** The row holding the organize button, centred under the last card like Início. */
    @Composable
    fun OrganizeRow(w: Modifier, organizing: Boolean, onToggle: () -> Unit) =
        Row(w, horizontalArrangement = Arrangement.Center) {
            OrganizeToggleButton(organizing, onToggle)
        }

    /** The "organize" item of the tail, shown while the tab sections are editable. */
    fun LazyListScope.organizeItem(w: Modifier) {
        if (!tabSections) return
        item(key = "organize", content = { OrganizeRow(w, false) { onOpenLayout?.invoke(metric) } })
    }

    fun LazyListScope.tailItems(w: Modifier) {
        if (series != null && series.values.isNotEmpty()) {
            item(key = "chart") { Box(w) { ChartCard(series, fmt, metric) } }
        }
        daysItem(w, days, fmt)
        when (metric) {
            Metric.SUN -> item(key = "sun") { Box(w) { SunTable(f, fmt) } }
            Metric.MOON -> item(key = "moon") { Box(w) { MoonCalendar(f, fmt) } }
            Metric.POLLEN -> f.air?.let { a -> item(key = "pl") { Box(w) { PollenTypes(a) } } }
            else -> {}
        }
        item(key = "about") { Box(w) { AboutCard(metric) } }
    }

    fun LazyListScope.tabSectionItem(key: String, w: Modifier) =
        item(key = "sec:$key") {
            val isDragging = dragKey == key
            Box(
                Modifier
                    // The dragged section draws above its neighbours
                    // while crossing them (the nav rows already did).
                    .zIndex(if (isDragging) 1f else 0f)
                    .onGloballyPositioned { if (it.size.height > 0 && heights[key] != it.size.height) heights[key] = it.size.height }
                    .graphicsLayer { translationY = if (isDragging) dragDy else 0f }
                    // Spring swap: when the order changes, the
                    // other sections spring to their new place
                    // instead of jumping. Not on the dragged
                    // section — its position already follows
                    // the finger via dragDy.
                    .then(if (isDragging) Modifier else Modifier.animateItem())
                    .then(
                        if (organizing) Modifier.pointerInput(key) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragKey = key; dragDy = 0f },
                                onDragEnd = {
                                    dragKey = null
                                    dragDy = 0f
                                    onSaveSectionOrder?.invoke(metric, mergeSavedOrder(currentSectionOrder))
                                    dragSectionOrder = null
                                },
                                onDragCancel = {
                                    dragKey = null
                                    dragDy = 0f
                                    if (dragSectionOrder != null) {
                                        onSaveSectionOrder?.invoke(metric, mergeSavedOrder(currentSectionOrder))
                                    }
                                    dragSectionOrder = null
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                dragDy = swapSection(key, dragDy + dragAmount.y)
                            }
                        } else Modifier,
                    ),
            ) {
                Box(w) {
                    TabSectionContent(
                        key, f, fmt, metric, pointerFocus, onClearPointerFocus,
                        settings, onSaveNavOrder, active, series, days,
                        organizing = organizing,
                        onDraggingChange = { navDragging = it },
                    )
                }
                // In organize mode a tap must not open anything — except
                // on the option rows: they need the touch for their own
                // drag, and the overlay would swallow it (the rows show
                // their saved order but could never be reordered).
                if (organizing && key != "navcards") TabSectionOverlay()
            }
        }

    @Composable
    fun screenColumn() =
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            MetricHeader(metric, showBack, onBack)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                // No scrolling while a section — or a nav row inside one —
                // is being dragged, so the drag gesture is not stolen by
                // the list; scrolling works again as soon as the drag ends.
                userScrollEnabled = dragKey == null && !navDragging,
                contentPadding = PaddingValues(
                    top = 8.dp, start = 16.dp, end = 16.dp,
                    // The floating PillNav sits over the content: the end of
                    // the list has to stay above it, or the last cards (e.g.
                    // the pointer's "Orientação de foto") end up cut off
                    // underneath. LocalBottomInset is the navigation's real
                    // height; the other screens with navigation use the same
                    // calculation.
                    bottom = 24.dp + dev.aetheria.ui.components.LocalBottomInset.current,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val w = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                item(key = "hero") { Box(w) { Hero(f, fmt, metric) } }
                if (tabSections) {
                    // Umbral/Lume: one LazyColumn item per content section, so
                    // each can be dragged to a new position in organize mode
                    // (same swap rule as the Início cards: a card swaps with
                    // its neighbour once its centre passes the neighbour's).
                    sectionOrder.forEach { key ->
                        tabSectionItem(key, w)
                    }
                } else if (metric in TOP_SECTIONS) {
                    item(key = "insights") {
                        Box(w) { TopSections(f, fmt, metric) }
                    }
                }
                // Fixed tail items: only for non-tab metric screens.
                // Umbral/Lume render these from the reorderable section list
                // above ("chart", "days", "mooncal"/"suntable", "about"), so
                // "Organizar" can move them.
                if (!tabSections) {
                    tailItems(w)
                }
                // "Organizar" for the tab sections: the same pill as Início
                // and the option rows, at the END of the list (last item),
                // not at the top — the user scrolls to the bottom to reorder
                // the sections. Outside organize mode the cards behave exactly
                // as before. (Not inside the "if" above: organizeItem itself
                // returns early for non-tab screens.)
                organizeItem(w)
            }
        }

    // The live sky behind the screen, same as Início: without it the
    // "Fundo do destaque" removido (2026-12-10): o céu animado de fundo
    // nunca mais aparece aqui — o céu de estrelas é o fundo permanente.
    Box(Modifier.fillMaxSize()) {
        screenColumn()
    }
}

/** The header row of the detail screen: the back button and the metric title. */
@Composable
private fun MetricHeader(metric: Metric, showBack: Boolean, onBack: () -> Unit) =
    Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (showBack) {
            FilledTonalIconButton(
                onClick = onBack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ), modifier = Modifier.size(TopCircleButtonSize).touchPhysics(),
            ) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back), modifier = Modifier.size(TopCircleIconSize)) }
            Spacer(Modifier.width(12.dp))
        }
        MetricTitle(metric)
    }

/** The metric title at the top of the detail screen. */
@Composable
private fun MetricTitle(metric: Metric) =
    Text(metric.title, style = MaterialTheme.typography.headlineSmallEmphasized)

/** The tap-blocking overlay over a tab section in organize mode. */
@Composable
private fun BoxScope.TabSectionOverlay() =
    Box(
        Modifier.matchParentSize()
            .touchPhysics().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    )

/** The pill button that toggles organize mode (shared by the tabs, the option rows and "Personalizar início" — internal so LayoutScreen can use the same button in the SubScreen bar). Named OrganizeToggleButton (not OrganizeButton) because MainScreen.kt already has a private OrganizeButton with the same signature — two visible overloads in one package do not compile. */
@Composable
internal fun OrganizeToggleButton(organizing: Boolean, onClick: () -> Unit) =
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        border = glassBorderOr(null),
        colors = ButtonDefaults.buttonColors(
            containerColor = glassOr(Color(0xFF1B1B1B)),
            // With glass on in the light theme the pill turns light —
            // the white text would vanish on it.
            contentColor = glassOnLightContentColor(Color.White),
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp), modifier = Modifier.touchPhysics(),
    ) {
        Text(
            stringResource(if (organizing) R.string.a5organize_done else R.string.a5organize_title),
            maxLines = 1,
        )
    }

/** The hourly chart wrapped in its section card, with the second-series legend when present. */
@Composable
private fun ChartCard(series: Series, fmt: Fmt, metric: Metric) =
    SectionCard(pluralStringResource(R.plurals.dt_next_hours, series.values.size, series.values.size), Icons.Rounded.Schedule, MaterialShapes.Cookie4Sided) {
        if (series.secondName != null) ChartLegendRow(series, series.secondName, metric)
        Chart(series, fmt)
    }

/** The legend row above the hourly chart when a second series is plotted. */
@Composable
private fun ChartLegendRow(series: Series, secondName: String, metric: Metric) {
    Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Legend(series.color, metric.title, dashed = false)
        Spacer(Modifier.width(16.dp))
        Legend(series.color.copy(alpha = 0.6f), secondName, dashed = true)
    }
    Spacer(Modifier.height(8.dp))
}

/** The "about this metric" card with its explanatory scale, when the metric has one. */
@Composable
private fun AboutCard(metric: Metric) =
    SectionCard(stringResource(R.string.dt_about_metric, metric.title.inSentence()), Icons.Rounded.Info, MaterialShapes.Circle) {
        Text(
            about(metric),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp),
        )
        scale(metric).takeIf { it.isNotEmpty() }?.let { rows ->
            Spacer(Modifier.height(12.dp))
            AboutScaleRows(rows)
        }
    }

/** The explanatory scale rows of the "about this metric" card. */
@Composable
private fun AboutScaleRows(rows: List<Triple<Color, String, String>>) =
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { (color, label, text) ->
            AboutScaleRow(color, label, text)
        }
    }

/** One explanatory scale row: the colour dot, the label and its text. */
@Composable
private fun AboutScaleRow(color: Color, label: String, text: String) =
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 4.dp).size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

// ---- tab sections ----------------------------------------------------------

/** Default order of the Umbral (MOON) and Lume (SUN) content sections. Keys match the LazyColumn item keys ("sec:<key>"). */
internal val DEFAULT_TAB_SECTIONS = mapOf(
    Metric.MOON to listOf(
        "darkwindow", "moon", "navcards", "seeing", "nightclouds",
        "satellites", "notvisible", "nightlist", "eyetimer", "blackout",
        "comets", "cloud", "precip", "visibility", "air",
        "chart", "days", "mooncal", "skymemory", "about",
    ),
    Metric.SUN to listOf(
        "sun", "uv", "feels", "cooling", "navcards",
        "chart", "days", "suntable", "about",
    ),
)

/**
 * The tab sections in their saved order (empty = default). Sections that
 * are not available for this forecast (air quality) are left out; saved
 * keys that no longer exist are dropped. A section missing from the saved
 * order — new in an update, or back after its data was absent — lands
 * right after the section that precedes it by default (the same rule
 * Prefs.readOrder uses for new entries), instead of falling to the end:
 * an "air" that was dropped from a saved order made while its data was
 * absent comes back after "visibility", where it belongs, not last.
 */
internal fun orderedTabSections(metric: Metric, settings: Settings, hasAir: Boolean): List<String> {
    val defaults = DEFAULT_TAB_SECTIONS[metric] ?: return emptyList()
    val available = defaults.filter { it != "air" || hasAir }
    val saved = when (metric) {
        Metric.MOON -> settings.sectionOrderMoon
        Metric.SUN -> settings.sectionOrderSun
        else -> emptyList()
    }
    if (saved.isEmpty()) return available
    val ordered = saved.filter { it in available }
    val missing = available.filter { it !in saved }
    return missing.fold(ordered) { acc, key ->
        val prev = defaults.getOrNull(defaults.indexOf(key) - 1)
        val at = if (prev == null) acc.size
        else acc.indexOf(prev).let { if (it == -1) acc.size else it + 1 }
        acc.take(at) + key + acc.drop(at)
    }
}

/**
 * One Umbral/Lume content section, by its order key — the same sections
 * [TopSections] shows for these tabs, one per LazyColumn item so they can
 * be reordered with the tab's "Organizar" button.
 */
@Composable
private fun TabSectionContent(
    key: String,
    f: Forecast,
    fmt: Fmt,
    metric: Metric,
    pointerFocus: SkyPointer.SkyTarget?,
    onClearPointerFocus: (() -> Unit)?,
    settings: Settings,
    onSaveNavOrder: ((Metric, List<String>) -> Unit)?,
    active: Boolean = true,
    series: Series? = null,
    days: List<DayRange> = emptyList(),
    // Organize mode for the option rows ("navcards"): the tabs pass
    // their own organizing state down, so the rows are draggable there
    // too. [onDraggingChange] reports a row drag so the tab list can
    // stop scrolling under the finger (see userScrollEnabled above).
    organizing: Boolean = false,
    onDraggingChange: (Boolean) -> Unit = {},
) {
    when (key) {
        "blackout" -> BlackoutSection()
        "darkwindow" -> DarkWindowCard(f, fmt, active)
        "eyetimer" -> EyeTimerSection(active)
        "moon" -> MoonSections(f, fmt, pointerFocus, onClearPointerFocus, active)
        "satellites" -> SatellitesSection(f, fmt, f.latitude, if (f.longitude.isNaN()) 0.0 else f.longitude, System.currentTimeMillis() / 1000, fmt.today())
        "navcards" -> OrganizableNavCards(metric, settings, onSaveNavOrder, open = LocalOpenScreen.current, organizing = organizing, onDraggingChange = onDraggingChange)
        "comets" -> CometsSection(f, fmt)
        "seeing" -> SeeingSection(f, fmt)
        "nightclouds" -> NightCloudsSection(f, fmt)
        "cloud" -> CloudSections(f, fmt)
        "precip" -> PrecipSections(f, fmt)
        "visibility" -> VisibilitySections(f, fmt)
        "air" -> f.air?.let { AirSections(it, fmt) }
        "notvisible" -> NotVisibleSection(f, fmt)
        "nightlist" -> NightListSection(f, fmt)
        "skymemory" -> SkyMemorySection(f, fmt)
        "sun" -> SunSections(f, fmt)
        "uv" -> UvSections(f, fmt)
        "feels" -> FeelsSections(f)
        "cooling" -> CoolingComfortCard(f, fmt)
        // The old fixed tail items, now reorderable sections ("30 dias
        // da lua", "nascer e pôr do sol", "sobre o Umbral / sobre o
        // Lume"). Chart/days come with them so the default order stays
        // exactly as before.
        "chart" -> if (series != null && series.values.isNotEmpty()) ChartCard(series, fmt, metric)
        "days" -> if (days.isNotEmpty()) {
            SectionCard(pluralStringResource(R.plurals.dt_next_days, days.size, days.size), Icons.Rounded.CalendarMonth, MaterialShapes.Clover4Leaf) {
                DayRanges(days, fmt)
            }
        }
        "mooncal" -> MoonCalendar(f, fmt)
        "suntable" -> SunTable(f, fmt)
        "about" -> AboutCard(metric)
    }
}

/** The insight cards between the hero and the hourly chart, for one metric. */
@Composable
private fun TopSections(
    f: Forecast,
    fmt: Fmt,
    metric: Metric,
) =
    when (metric) {
        Metric.FEELS -> FeelsSections(f)
        Metric.UV -> UvSections(f, fmt)
        Metric.HUMIDITY -> HumiditySections(f, fmt)
        Metric.CLOUD -> CloudSections(f, fmt)
        Metric.PRECIP -> PrecipSections(f, fmt)
        Metric.VISIBILITY -> VisibilitySections(f, fmt)
        // Umbral/Lume have no branch here: they are tab sections, so
        // this screen never reaches TopSections for them (see
        // TOP_SECTIONS) — the old SUN/MOON branches were dead code.
        Metric.SKY -> SkySections(f, fmt)
        Metric.FIRE -> FireSections(f, fmt)
        Metric.AIR -> f.air?.let { AirSections(it, fmt) }
        else -> {}
    }

// ---- Umbral navigation: shortcuts to the new full screens.

internal data class NavOption(
    @androidx.annotation.StringRes val title: Int,
    val icon: ImageVector,
    val shape: RoundedPolygon,
    val screen: Screen,
)

/** The Umbral/Lume option rows in their default order. */
internal val DEFAULT_NAV_OPTIONS = listOf(
    NavOption(R.string.a5chart_title, Icons.Rounded.AutoAwesome, MaterialShapes.Cookie6Sided, Screen.SKYCHART),
    NavOption(R.string.a5events_title, Icons.Rounded.CalendarMonth, MaterialShapes.Cookie6Sided, Screen.EVENTS),
    NavOption(R.string.a5diary_title, Icons.Rounded.Book, MaterialShapes.Cookie6Sided, Screen.DIARY),
    NavOption(R.string.a5messier_title, Icons.Rounded.AutoAwesome, MaterialShapes.Cookie6Sided, Screen.MESSIER),
    NavOption(R.string.a5search_title, Icons.Rounded.Search, MaterialShapes.Cookie6Sided, Screen.SEARCH),
    NavOption(R.string.a5fov_title, Icons.Rounded.CameraAlt, MaterialShapes.Cookie6Sided, Screen.FOV),
    NavOption(R.string.a5calc_title, Icons.Rounded.PhotoCamera, MaterialShapes.Cookie6Sided, Screen.ASTROCALC),
    NavOption(R.string.a5issmap_title, Icons.Rounded.SatelliteAlt, MaterialShapes.Cookie6Sided, Screen.ISSMAP),
)

/** Orders [DEFAULT_NAV_OPTIONS] by the saved screen-name list; names that are unknown or missing fall back to the default position at the end. */
internal fun orderedNavOptions(saved: List<String>): List<NavOption> {
    if (saved.isEmpty()) return DEFAULT_NAV_OPTIONS
    val byName = DEFAULT_NAV_OPTIONS.associateBy { it.screen.name }
    val ordered = saved.mapNotNull { byName[it] }
    val missing = DEFAULT_NAV_OPTIONS.filter { it.screen.name !in saved }
    return ordered + missing
}

/**
 * The option list. The rows keep their saved order (per tab, Umbral/Lume)
 * — there is no organize button here any more: the button above the rows
 * read as a stray button in the middle of the screen. Shared with
 * "Personalizar início" (LayoutScreen), which shows the same rows with the
 * same saved order — [open] is null there, so the rows have no action and
 * show no chevron. Pass null (not a no-op lambda) for "no action": a
 * no-op lambda would look like a real action and the chevron would stay.
 * In organize mode ([organizing]) the rows are draggable, exactly like in
 * the tabs; [onDraggingChange] reports a row drag so the surrounding list
 * can stop scrolling under the finger.
 */
@Composable
internal fun OrganizableNavCards(
    metric: Metric,
    settings: dev.aetheria.data.Settings?,
    onSaveNavOrder: ((Metric, List<String>) -> Unit)?,
    open: ((Screen) -> Unit)? = null,
    organizing: Boolean = false,
    onDraggingChange: (Boolean) -> Unit = {},
    grouped: Boolean = false,
) {
    val saved = when (metric) {
        Metric.MOON -> settings?.navOrderMoon ?: emptyList()
        Metric.SUN -> settings?.navOrderSun ?: emptyList()
        else -> emptyList()
    }
    val items = orderedNavOptions(saved)
    NavCards(
        items = items,
        grouped = grouped,
        organizing = organizing,
        onReorder = { reordered ->
            onSaveNavOrder?.invoke(metric, reordered.map { it.screen.name })
        },
        open = open,
        onDraggingChange = onDraggingChange,
    )
}

/**
 * The Umbral/Lume option rows. In reorder mode (organizing), long-press a
 * row and drag it up or down to move it; the row follows the finger and
 * swaps with the row it crosses in a local order, and the new order is
 * saved once when the drag ends. Outside reorder mode the rows open
 * their screens as before.
 */
@Composable
internal fun NavCards(
    items: List<NavOption>,
    organizing: Boolean,
    onReorder: (List<NavOption>) -> Unit,
    open: ((Screen) -> Unit)?,
    onDraggingChange: (Boolean) -> Unit = {},
    grouped: Boolean = false,
) =
    NavCardsBody(items, organizing, onReorder, open, onDraggingChange, grouped)

/** One drag step of a nav row: how far it moved and whether it swapped with a neighbour. */
private fun navDragStep(pitch: Int, items: List<NavOption>, screen: Screen, dragDy: Float, onReorder: (List<NavOption>) -> Unit): Float {
    if (pitch <= 0) return dragDy
    val from = items.indexOfFirst { it.screen == screen }
    if (from < 0) return dragDy
    val step = (dragDy / pitch).roundToInt()
    val to = (from + step).coerceIn(0, items.lastIndex)
    if (to == from) return dragDy
    val moved = items.toMutableList()
    val item = moved.removeAt(from)
    moved.add(to, item)
    onReorder(moved)
    return dragDy - (to - from) * pitch
}

/** The "best tonight" text of a comet: its best time and altitude. */
private fun bestText(best: Comets.BestTonight, fmt: Fmt) =
    L.s(R.string.a5comets_best, "${fmt.time(best.time)} · ${best.altitude.roundToInt()}°")

/** The reorderable option rows of Umbral/Lume. */
@Composable
private fun NavCardsBody(
    items: List<NavOption>,
    organizing: Boolean,
    onReorder: (List<NavOption>) -> Unit,
    open: ((Screen) -> Unit)?,
    onDraggingChange: (Boolean) -> Unit = {},
    grouped: Boolean = false,
) {
    var rowH by remember { mutableIntStateOf(0) }
    // Passo real entre linhas: altura + espaçamento. Fora do grupo as
    // linhas estão a 8 dp; dentro do cartão agrupado (Layout) encostam.
    // Sem os 8 dp, cada troca consumia menos distância do que a linha
    // anda no ecrã e o arrasto descolava do dedo a cada passo.
    val rowSpacingPx = with(LocalDensity.current) { if (grouped) 0 else 8.dp.roundToPx() }
    val pitch = rowH + rowSpacingPx
    // O pointerInput é Unit (não reinicia): sem isto capturava o pitch
    // da primeira composição, ainda com rowH = 0.
    val currentPitch by rememberUpdatedState(pitch)
    var dragScreen by remember { mutableStateOf<Screen?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    // During a drag the row order lives locally, like the Início cards
    // and the sections above: saving on every swap rewrote the
    // preferences and recomposed the app mid-gesture. onReorder (the
    // save) fires once, when the drag ends.
    var dragItems by remember { mutableStateOf<List<NavOption>?>(null) }
    val displayItems = dragItems ?: items
    val currentItems by rememberUpdatedState(displayItems)
    val currentOnDraggingChange by rememberUpdatedState(onDraggingChange)
    @Composable
    fun navRowItem(opt: NavOption) =
        key(opt.screen) {
            val isDragging = dragScreen == opt.screen
            NavRow(
                title = opt.title,
                icon = opt.icon,
                shape = opt.shape,
                organizing = organizing,
                grouped = grouped,
                dragging = isDragging,
                index = displayItems.indexOf(opt),
                count = displayItems.size,
                modifier = Modifier
                    .zIndex(if (isDragging) 1f else 0f)
                    .onGloballyPositioned { if (it.size.height > 0 && rowH != it.size.height) rowH = it.size.height }
                    .graphicsLayer { translationY = if (isDragging) dragDy else 0f }
                    .then(
                        if (organizing) Modifier.pointerInput(Unit) {
                            // The row claims the gesture at the down: the
                            // section detector above it (tabSectionItem)
                            // only starts on an unconsumed down, so it
                            // never fires together with the row detector
                            // on the same long-press — without this the
                            // section and the row would drag at once. In
                            // organize mode the rows have no tap action,
                            // so claiming the down costs nothing. Same
                            // shape as detectDragGesturesAfterLongPress
                            // (long-press, then past the touch slop, then
                            // drag), written out so the down can be
                            // consumed first; swaps only move the local
                            // order, saved once when the drag ends.
                            awaitEachGesture {
                                val down = awaitFirstDown().also { it.consume() }
                                if (awaitLongPressOrCancellation(down.id) == null) return@awaitEachGesture
                                dragScreen = opt.screen
                                dragDy = 0f
                                currentOnDraggingChange(true)
                                var dragged = false
                                try {
                                    var overSlop = Offset.Zero
                                    val first = awaitTouchSlopOrCancellation(down.id) { change, over ->
                                        change.consume()
                                        overSlop = over
                                    }
                                    if (first != null) {
                                        dragged = true
                                        dragDy += overSlop.y
                                        dragDy = navDragStep(currentPitch, currentItems, opt.screen, dragDy) { dragItems = it }
                                        drag(first.id) { change ->
                                            change.consume()
                                            // Position delta since the last
                                            // event: positionChange() no
                                            // longer exists in this Compose
                                            // version (positionChange is now
                                            // an internal Boolean flag).
                                            dragDy += (change.position - change.previousPosition).y
                                            dragDy = navDragStep(currentPitch, currentItems, opt.screen, dragDy) { dragItems = it }
                                        }
                                    }
                                } finally {
                                    // No finally, não depois dele: um
                                    // cancelamento (sair do modo organizar,
                                    // trocar de aba a meio do gesto) lança
                                    // CancellationException e o código após
                                    // o try nunca corria — dragItems ficava
                                    // preso e a lista mostrava a ordem do
                                    // arrasto para sempre, sem gravar.
                                    dragScreen = null
                                    dragDy = 0f
                                    currentOnDraggingChange(false)
                                    if (dragged) {
                                        onReorder(currentItems)
                                        dragItems = null
                                    }
                                }
                            }
                        } else Modifier,
                    ),
                // No action, no tap: a null [open] (Personalizar início)
                // leaves the row unclickable, and NavRow hides the
                // chevron for it.
                onClick = if (organizing || open == null) null else ({ open(opt.screen) }),
            )
        }
    @Composable
    fun navRows() =
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (opt in displayItems) {
                navRowItem(opt)
            }
        }
    // In Settings → Layout the rows share one grouped card (Cue pattern);
    // in the tabs they stay separate cards, exactly as before.
    if (grouped) {
        SettingsGroup(null) {
            for (opt in displayItems) {
                navRowItem(opt)
            }
        }
    } else {
        navRows()
    }
}

/** One reorderable option row: its icon, title and — when the row does something — its trailing mark.
 *  Grouped (Settings → Layout) it is a plain row inside the shared card;
 *  in the tabs it stays its own card with the shape badge. */
@Composable
internal fun NavRow(
    @androidx.annotation.StringRes title: Int,
    icon: ImageVector,
    shape: RoundedPolygon,
    organizing: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
    grouped: Boolean = false,
    dragging: Boolean = false,
    index: Int = 0,
    count: Int = 1,
) {
    if (grouped) {
        SettingsItemSurface(index, count, onClick = onClick, modifier = modifier) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .then(
                        // The dragged row lifts off the shared card on its
                        // own fill so it stays readable over its neighbours.
                        if (dragging) Modifier.background(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                        ) else Modifier,
                    )
                    .padding(horizontal = SettingsRowInset, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsRowIcon(icon)
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NavRowTail(organizing, onClick)
            }
        }
        return
    }
    AppCard(onClick = onClick, modifier = modifier) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShapeBadge(icon, shape, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            NavRowTail(organizing, onClick)
        }
    }
}

/** The trailing mark of a nav row: a drag handle while reordering, a
 *  chevron when a tap opens something, nothing when the row has no
 *  action — a chevron on a row that does nothing (Personalizar início)
 *  reads as broken. */
@Composable
private fun NavRowTail(organizing: Boolean, onClick: (() -> Unit)?) {
    if (organizing) {
        Icon(
            Icons.Rounded.DragHandle,
            null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else if (onClick != null) {
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            null,
            modifier = Modifier.size(TopCircleIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
    }
}

// ---- Bright comets tonight.

@Composable
private fun CometsSection(f: Forecast, fmt: Fmt) =
    SectionCard(stringResource(R.string.a5comets_title), Icons.Rounded.Science, MaterialShapes.Cookie6Sided) {
        // GX-2 (2026-12-10): "esta noite" é o relógio do aparelho, não a
        // hora do modelo — com ela, depois da meia-noite a lista era a da
        // noite passada. Mesma classe dos defeitos DT, GJ-1 e GQ-1.
        val now = System.currentTimeMillis() / 1000
        val lon = if (f.longitude.isNaN()) 0.0 else f.longitude
        val visible = remember(f) { Comets.visibleTonight(now, fmt.localDate(now), f.latitude, lon, f.zone) }
        CometsSectionContent(visible, now, fmt)
    }

/** The bright-comet list (or the "none tonight" note with the next perihelion). */
@Composable
private fun CometsSectionContent(visible: List<Pair<Comets.CometState, Comets.BestTonight>>, now: Long, fmt: Fmt) =
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (visible.isEmpty()) {
            Note(stringResource(R.string.a5comets_none))
            Comets.nextPerihelion(now)?.let { (comet, tp) ->
                Note(
                    L.s(
                        R.string.a5comets_next,
                        "${comet.designation} ${comet.name} · ${fmt.shortDate(fmt.localDate(tp))}",
                    ),
                )
            }
        } else {
            CometFactRows(visible, fmt)
        }
    }

/** The bright-comet rows, one per visible comet. */
@Composable
private fun CometFactRows(visible: List<Pair<Comets.CometState, Comets.BestTonight>>, fmt: Fmt) {
    visible.forEach { (state, best) ->
        CometFactRowItem(state, best, fmt)
    }
}
/** One bright comet tonight: its name, magnitude and best time. */
@Composable
private fun CometFactRowItem(state: Comets.CometState, best: Comets.BestTonight, fmt: Fmt) =
    CometFactRow(
        "${state.comet.designation} ${state.comet.name}",
        "mag ${String.format(Locale.US, "%.1f", state.magnitude)}",
        bestText(best, fmt),
    )

/** One bright comet tonight: name, magnitude and its best time. */
@Composable
private fun CometFactRow(title: String, magnitude: String, best: String) =
    FactRow(
        title,
        magnitude,
        sub = best,
        icon = Icons.Rounded.Science,
        shape = MaterialShapes.Cookie6Sided,
    )

// ---- Seeing forecast for tonight.

@Composable
private fun SeeingSection(f: Forecast, fmt: Fmt) =
    SectionCard(stringResource(R.string.a5seeing_title), Icons.Rounded.Visibility, MaterialShapes.Cookie6Sided) {
        val seeing = remember(f) { Seeing.forecast(f) }
        SeeingSectionContent(seeing, fmt)
    }

/** Tonight's seeing: the note when there is no forecast, or the details. */
@Composable
private fun SeeingSectionContent(seeing: Seeing.Forecast?, fmt: Fmt) =
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (seeing == null) {
            Note(stringResource(R.string.a5seeing_note))
        } else {
            SeeingDetails(seeing, fmt)
        }
    }

/** Tonight's seeing details: the rating, the limiting factor and the averages. */
@Composable
private fun SeeingDetails(seeing: Seeing.Forecast, fmt: Fmt) =
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val rating = when {
            seeing.score >= 5 -> R.string.d_star_excellent
            seeing.score == 4 -> R.string.d_star_good
            seeing.score == 3 -> R.string.d_star_fair
            else -> R.string.d_star_poor
        }
        val factorLabel = when (seeing.factor) {
            Seeing.Factor.CLOUD -> stringResource(R.string.m_metric_cloud)
            Seeing.Factor.WIND -> stringResource(R.string.m_metric_wind)
            Seeing.Factor.HUMIDITY -> stringResource(R.string.m_metric_humidity)
            Seeing.Factor.NONE -> null
        }
        FactRow(stringResource(rating), "${seeing.score}/5", sub = factorLabel)
        FactRow(stringResource(R.string.m_metric_cloud), fmt.pct(seeing.cloudAvg))
        FactRow(stringResource(R.string.m_metric_wind), fmt.wind(seeing.windAvg))
        FactRow(stringResource(R.string.m_metric_humidity), fmt.pct(seeing.humidityAvg))
        Note(stringResource(R.string.a5seeing_note))
    }

/** The seeing forecast for tonight. */
@Composable
private fun Legend(c: Color, text: String, dashed: Boolean) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        LegendCanvas(c, dashed)
        Spacer(Modifier.width(6.dp))
        LegendText(text)
    }

/** The label of a chart legend. */
@Composable
private fun LegendText(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** The line sample of a chart legend: solid for the main series, dashed for the second. */
@Composable
private fun LegendCanvas(c: Color, dashed: Boolean) =
    Canvas(Modifier.size(22.dp, 10.dp)) {
        drawLine(
            c, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 3.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
        )
    }

// ---- the hero visuals

@Composable
private fun BigNumber(value: String, unit: String, caption: String, sub: String = "") =
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (value.isNotEmpty()) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MaterialTheme.typography.displayLargeEmphasized.copy(fontSize = 72.sp, lineHeight = 76.sp))
                if (unit.isNotEmpty()) BigNumberUnit(unit)
            }
        }
        if (caption.isNotEmpty()) {
            Text(caption, style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
        }
        if (sub.isNotEmpty()) BigNumberSub(sub)
    }

/** The unit next to a big number. */
@Composable
private fun BigNumberUnit(unit: String) =
    Text(
        unit,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, bottom = 12.dp),
    )

/** The subtitle under a big number. */
@Composable
private fun BigNumberSub(sub: String) {
    Spacer(Modifier.height(6.dp))
    Text(sub, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** The hero visual inside a morphing blob. */
@Composable
private fun BlobHero(shapes: List<RoundedPolygon>, color: Color, content: @Composable () -> Unit) =
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BlobHeroInner(shapes, color, content)
    }

/** The morphing blob with the hero visual inside it. */
@Composable
private fun BlobHeroInner(shapes: List<RoundedPolygon>, color: Color, content: @Composable () -> Unit) =
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        MorphingBlob(shapes, color, Modifier.matchParentSize())
        content()
    }

/** The metric hero: the big visual for the metric (compass, water, UV ring, blob, sun arc, moon). */
@Composable
private fun Hero(f: Forecast, fmt: Fmt, metric: Metric) =
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        HeroVisual(f, fmt, metric, f.current, MaterialTheme.colorScheme, f.today)
    }

/** The hero visual for one metric: the big compass, water, ring, blob, arc or moon. */
@Composable
private fun HeroVisual(
    f: Forecast,
    fmt: Fmt,
    metric: Metric,
    current: dev.aetheria.data.Current,
    cs: androidx.compose.material3.ColorScheme,
    today: dev.aetheria.data.Day?,
) =
    when (metric) {
        Metric.WIND -> WindHeroVisual(f, fmt, current)
        Metric.HUMIDITY -> HumidityHeroVisual(fmt, current, cs)
        Metric.UV -> UvHeroVisual(fmt, current, today)
        Metric.FEELS -> FeelsHeroVisual(fmt, current, cs)
        Metric.VISIBILITY -> VisibilityHeroVisual(fmt, current, cs)
        Metric.PRECIP -> PrecipHeroVisual(f, fmt, cs)
        Metric.CLOUD -> CloudHeroVisual(f, fmt, current)
        Metric.SUN -> SunHeroVisual(f, fmt, today)
        Metric.MOON -> MoonHeroVisual(f, fmt)
        Metric.SKY -> SkyHeroVisual(f, fmt, current, cs)
        Metric.AIR -> AirHeroVisual(f, fmt)
        Metric.POLLEN -> PollenHeroVisual(f, fmt)
        Metric.FIRE -> FireHero(f, fmt)
    }

/** The wind hero: the live compass and the wind speed, direction and gusts. */
@Composable
private fun WindHeroVisual(f: Forecast, fmt: Fmt, current: dev.aetheria.data.Current) {
    val heading by rememberHeading(f.latitude, if (f.longitude.isNaN()) 0.0 else f.longitude)
    LiveCompass(current.windDir, heading, Modifier.size(260.dp))
    Spacer(Modifier.height(18.dp))
    BigNumber(
        fmt.windNum(current.windSpeed), fmt.windUnit,
        stringResource(
            R.string.dt_wind_from,
            WeatherInfo.compass(current.windDir), WeatherInfo.beaufort(current.windSpeed),
        ),
        stringResource(R.string.dt_wind_gusts_up_to, fmt.wind(current.windGust)) + " " +
            stringResource(if (heading != null) R.string.dt_wind_compass_note else R.string.dt_wind_no_compass),
    )
}

/** The humidity hero: the water fill and the comfort label. */
@Composable
private fun HumidityHeroVisual(fmt: Fmt, current: dev.aetheria.data.Current, cs: androidx.compose.material3.ColorScheme) {
    val slosh = rememberSlosh()
    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        WaterFill(
            fraction = ((if (current.humidity.ok()) current.humidity else 0.0) / 100).toFloat(),
            slosh = slosh,
            modifier = Modifier.matchParentSize()
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(cs.surfaceContainerHigh),
        )
        Text(fmt.pct(current.humidity), style = MaterialTheme.typography.displayMediumEmphasized, color = Color.White)
    }
    Spacer(Modifier.height(18.dp))
    BigNumber(
        "", "",
        Indices.humidityComfort(current.dewPoint, current.humidity).label,
        stringResource(R.string.dt_hum_hero_sub, fmt.temp(current.dewPoint)),
    )
}

/** The UV hero: the wavy ring and today's UV level and advice. */
@Composable
private fun UvHeroVisual(fmt: Fmt, current: dev.aetheria.data.Current, today: dev.aetheria.data.Day?) {
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        CircularWavyProgressIndicator(
            progress = { ((if (current.uv.ok()) current.uv else 0.0) / 11).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.matchParentSize(),
            color = uvColor(if (current.uv.ok()) current.uv else 0.0),
        )
        Text(
            if (current.uv.ok()) current.uv.roundToInt().toString() else "–",
            style = MaterialTheme.typography.displayLargeEmphasized,
        )
    }
    Spacer(Modifier.height(18.dp))
    BigNumber(
        "", "",
        WeatherInfo.uvLevel(current.uv),
        WeatherInfo.uvAdvice(
            maxOf(
                current.uv.takeIf { it.ok() } ?: 0.0,
                today?.uvMax?.takeIf { it.ok() } ?: 0.0,
            ),
        ),
    )
}

/** The feels-like hero: the blob with the apparent temperature and the comparison word. */
@Composable
private fun FeelsHeroVisual(fmt: Fmt, current: dev.aetheria.data.Current, cs: androidx.compose.material3.ColorScheme) {
    BlobHero(listOf(MaterialShapes.Cookie12Sided, MaterialShapes.Arch, MaterialShapes.Cookie7Sided), cs.tertiaryContainer) {
        Text(fmt.temp(current.feelsLike), style = MaterialTheme.typography.displayLargeEmphasized, color = cs.onTertiaryContainer)
    }
    Spacer(Modifier.height(18.dp))
    val diff = current.feelsLike - current.temp
    BigNumber(
        "", "",
        stringResource(R.string.dt_feels_actual, fmt.temp(current.temp)),
        feelsComparisonWord(diff, current),
    )
}

/** Feels warmer/colder than the air temperature — and why (wind chill, humidity). */
@Composable
private fun feelsComparisonWord(diff: Double, current: dev.aetheria.data.Current): String =
    when {
        diff.isNaN() -> ""
        diff < -1.5 && current.windSpeed > 10 -> stringResource(R.string.dt_feels_wind_chill)
        diff < -1.5 -> stringResource(R.string.dt_feels_colder)
        diff > 1.5 && current.humidity > 60 -> stringResource(R.string.dt_feels_humid)
        diff > 1.5 -> stringResource(R.string.dt_feels_warmer)
        else -> stringResource(R.string.dt_feels_close)
    }

/** The visibility hero: the blob with the distance and its rating. */
@Composable
private fun VisibilityHeroVisual(fmt: Fmt, current: dev.aetheria.data.Current, cs: androidx.compose.material3.ColorScheme) {
    BlobHero(listOf(MaterialShapes.Oval, MaterialShapes.Pill, MaterialShapes.Cookie6Sided), cs.secondaryContainer) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fmt.distanceNum(current.visibility), style = MaterialTheme.typography.displayLargeEmphasized, color = cs.onSecondaryContainer)
            // No unit under a missing value: "–" alone, never "– km"
            // (same class as EW-1 "– km/h").
            if (current.visibility.isFinite()) {
                Text(fmt.distanceUnit, style = MaterialTheme.typography.titleMedium, color = cs.onSecondaryContainer)
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    BigNumber("", "", Indices.visibilityRating(current.visibility).label, stringResource(R.string.dt_vis_hero_sub))
}

/** The precipitation hero: the next 24 hours of rain in a pill, with the chance. */
@Composable
private fun PrecipHeroVisual(f: Forecast, fmt: Fmt, cs: androidx.compose.material3.ColorScheme) {
    val next24 = f.upcoming.take(24).sumOf { if (it.precip.ok()) it.precip else 0.0 }
    val slosh = rememberSlosh()
    Box(Modifier.size(200.dp, 240.dp), contentAlignment = Alignment.Center) {
        WaterFill(
            fraction = (next24 / 20.0).toFloat().coerceIn(0.04f, 1f),
            slosh = slosh,
            modifier = Modifier.matchParentSize().clip(MaterialShapes.Pill.toShape()).background(cs.surfaceContainerHigh),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fmt.precip(next24).substringBefore(' '), style = MaterialTheme.typography.displayMediumEmphasized)
            Text(fmt.precip(next24).substringAfter(' ', ""), style = MaterialTheme.typography.titleMedium)
        }
    }
    Spacer(Modifier.height(18.dp))
    val prob = f.upcoming.take(24).map { it.precipProb }.cleanMax()
    BigNumber(
        "", "",
        stringResource(R.string.dt_precip_hero_caption),
        if (prob.ok()) stringResource(R.string.dt_precip_hero_chance, prob.roundToInt()) else "",
    )
}

/** The cloud hero: the ring with the cloud icon and the cloud word. */
@Composable
private fun CloudHeroVisual(f: Forecast, fmt: Fmt, current: dev.aetheria.data.Current) {
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        CircularWavyProgressIndicator(
            progress = { ((if (current.cloudCover.ok()) current.cloudCover else 0.0) / 100).toFloat() },
            modifier = Modifier.matchParentSize(),
        )
        WeatherIcon(current.code, current.isDay, Modifier.size(110.dp), animated = true)
    }
    Spacer(Modifier.height(18.dp))
    BigNumber(fmt.pct(current.cloudCover), "", cloudWord(current.cloudCover), stringResource(R.string.dt_cloud_hero_sub))
}

/** The sun hero: the sun arc, today's times and the daylight total. */
@Composable
private fun SunHeroVisual(f: Forecast, fmt: Fmt, today: dev.aetheria.data.Day?) {
    SunArc(f, Modifier.fillMaxWidth().height(170.dp))
    Spacer(Modifier.height(10.dp))
    SunHeroTimes(f, fmt)
    Spacer(Modifier.height(14.dp))
    if (today != null) SunHeroBigNumber(today, fmt)
}

/** The daylight total under the sun arc. */
@Composable
private fun SunHeroBigNumber(today: dev.aetheria.data.Day, fmt: Fmt) =
    BigNumber(
        "", "", "",
        stringResource(R.string.dt_sun_hero_sub, fmt.duration(today.daylight), fmt.duration(today.sunshine)),
    )

/** The moon hero: the moon phase and tonight's moon text. */
@Composable
private fun MoonHeroVisual(f: Forecast, fmt: Fmt) {
    // DT (2026-12-10, ronda 2): a fase é "agora" — relógio do aparelho,
    // não current.time (hora do modelo, até ~1 h velha; com cache
    // desatualizado, dias). Keyed on today, so it rolls over at midnight
    // even when the forecast has not refreshed yet.
    val nowSec = System.currentTimeMillis() / 1000
    val moon = remember(f, fmt.today()) { dev.aetheria.data.Astro.moonState(nowSec) }
    MoonPhase(moon.phase, f.latitude < 0, Modifier.size(220.dp))
    Spacer(Modifier.height(18.dp))
    MoonHeroText(f, fmt)
}

/** The sky hero: the visible planets and the next meteor shower peak. */
@Composable
private fun SkyHeroVisual(f: Forecast, fmt: Fmt, current: dev.aetheria.data.Current, cs: androidx.compose.material3.ColorScheme) {
    // GX-3 (2026-12-10): as alturas dos planetas são do relógio do
    // aparelho, não da hora do modelo — o céu gira 15°/h, por isso com a
    // hora do modelo um planeta junto ao horizonte aparecia como visível
    // (ou invisível) por engano. Mesma classe dos defeitos DT e GJ-1.
    val nowSec = System.currentTimeMillis() / 1000
    val planets = remember(f) {
        Planets.states(
            nowSec, fmt.localDate(nowSec), f.latitude,
            if (f.longitude.isNaN()) 0.0 else f.longitude, f.zone,
        )
    }
    val visiblePlanets = planets.filter { it.altitude > 0 }
    val nextMeteor = remember(f) { MeteorShowers.nextPeak(fmt.localDate(nowSec)) }
    BlobHero(listOf(MaterialShapes.Sunny, MaterialShapes.Cookie12Sided, MaterialShapes.Gem), cs.tertiaryContainer) {
        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(110.dp), tint = cs.onTertiaryContainer)
    }
    Spacer(Modifier.height(18.dp))
    BigNumber(
        visiblePlanets.size.toString(), "",
        // Same rule as the Céu card: 1 planet → its name; several → their names; 0 → none.
        when {
            visiblePlanets.isEmpty() -> stringResource(R.string.a3nav_sky_planets_none)
            visiblePlanets.size == 1 -> L.s(visiblePlanets.first().planet.nameRes)
            else -> visiblePlanets.joinToString(", ") { L.s(it.planet.nameRes) }
        },
        nextMeteor?.let { (shower, peakDate) ->
            stringResource(R.string.dt_sky_next_peak, L.s(shower.nameRes), fmt.shortDate(peakDate))
        } ?: "",
    )
}

/** The air quality hero: the AQI number on its band colour, with the European index. */
@Composable
private fun AirHeroVisual(f: Forecast, fmt: Fmt) {
    val air = f.air
    val value = air?.usAqi ?: Double.NaN
    // DZ (2026-12-10): sem dados de ar, usAqi(0.0) lia "Bom" — sem dado não
    // há banda; usAqi(NaN) devolve "–" (ver WeatherInfo).
    val band = WeatherInfo.usAqi(value)
    Box(
        Modifier.size(220.dp).clip(MaterialShapes.Cookie12Sided.toShape()).background(aqiColor(value).copy(alpha = 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (value.ok()) value.roundToInt().toString() else "–", style = MaterialTheme.typography.displayLargeEmphasized)
            Text(stringResource(R.string.dt_us_aqi), style = MaterialTheme.typography.labelLarge)
        }
    }
    Spacer(Modifier.height(18.dp))
    BigNumber(
        "", "", band.label,
        // DZ (2026-12-10): sem conselho do AQI dos EUA (sem dados), o sufixo
        // europeu não leva espaço à frente.
        listOfNotNull(
            band.advice.takeIf { it.isNotEmpty() },
            air?.euAqi?.takeIf { it.ok() }?.let {
                stringResource(R.string.dt_air_eu_suffix, it.roundToInt(), WeatherInfo.euAqi(it))
            },
        ).joinToString(" "),
    )
}

/** The pollen hero: the top pollen type in a flower blob. */
@Composable
private fun PollenHeroVisual(f: Forecast, fmt: Fmt) {
    val top = f.air?.pollen?.maxByOrNull { it.second }
    BlobHero(
        listOf(MaterialShapes.Flower, MaterialShapes.Clover4Leaf, MaterialShapes.Clover8Leaf),
        pollenColor(top?.second ?: 0.0).copy(alpha = 0.35f),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(top?.second?.roundToInt()?.toString() ?: "–", style = MaterialTheme.typography.displayLargeEmphasized)
            Text(stringResource(R.string.dt_pollen_unit), style = MaterialTheme.typography.labelLarge)
        }
    }
    Spacer(Modifier.height(18.dp))
    BigNumber(
        "", "",
        top?.let { stringResource(R.string.dt_label_value, it.first, WeatherInfo.pollenLevel(it.second).first) }
            ?: stringResource(R.string.dt_pollen_none),
        stringResource(R.string.dt_pollen_europe_only),
    )
}

private fun cloudWord(cover: Double): String {
    if (cover.isNaN()) return ""
    if (cover < 12) return L.s(R.string.dt_cloud_clear)
    if (cover < 37) return L.s(R.string.dt_cloud_mostly_clear)
    if (cover < 62) return L.s(R.string.dt_cloud_partly)
    if (cover < 87) return L.s(R.string.dt_cloud_mostly_cloudy)
    return L.s(R.string.dt_cloud_overcast)
}

// ---- the hourly chart

/** The hourly chart series of a metric, or null when it has none. */
private fun seriesFor(f: Forecast, fmt: Fmt, m: Metric): Series? {
    // SUN/MOON/SKY não têm série: sair antes de montar upcoming/
    // times/icons — as abas Umbral/Lume pagavam isso na main a cada
    // f/settings novo para deitar fora.
    if (m == Metric.SUN || m == Metric.MOON || m == Metric.SKY) return null
    val hrs = f.upcoming
    val times = hrs.map { it.time }
    val icons = hrs.map { it.code to it.isDay }
    return when (m) {
        Metric.WIND -> windSeries(hrs, times, icons, fmt)
        Metric.HUMIDITY -> humiditySeries(hrs, times, icons, fmt)
        Metric.UV -> uvSeries(hrs, times, icons, fmt)
        Metric.FEELS -> feelsSeries(hrs, times, icons, fmt)
        Metric.VISIBILITY -> visibilitySeries(hrs, times, icons, fmt)
        Metric.PRECIP -> precipSeries(hrs, times, icons, fmt)
        Metric.CLOUD -> cloudSeries(hrs, times, icons, fmt)
        Metric.AIR -> airSeries(f, fmt)
        Metric.FIRE -> fireChartSeries(f, hrs, times, icons, fmt)
        Metric.POLLEN -> pollenSeries(f, fmt)
        Metric.SUN, Metric.MOON, Metric.SKY -> null
    }
}
/** A chart value label: the rounded number, or "–" when there is none. */
private fun dashLabel(v: Double) = if (v.isNaN()) "–" else v.roundToInt().toString()

private fun windSeries(hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series =
    Series(
        times, icons, hrs.map { fmt.windValue(it.windSpeed) }, { dashLabel(it) }, false, Teal,
        lo = 0.0, second = hrs.map { fmt.windValue(it.windGust) }, secondName = L.s(R.string.dt_gusts),
        bottom = { WeatherInfo.compass(hrs[it].windDir) },
    )

private fun humiditySeries(hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series =
    Series(
        times, icons, hrs.map { it.humidity }, { "${dashLabel(it)}%" }, false, Blue, lo = 0.0, hi = 100.0,
        bottom = { fmt.temp(hrs[it].dewPoint) },
    )

private fun uvSeries(hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series =
    Series(
        times, icons, hrs.map { it.uv }, { dashLabel(it) }, true, Amber,
        lo = 0.0, hi = maxOf(hrs.map { it.uv }.cleanMax().takeIf { it.ok() } ?: 0.0, 8.0),
        barColor = { uvColor(it) },
    )

private fun feelsSeries(hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series =
    Series(
        times, icons, hrs.map { fmt.tempValue(it.feelsLike) }, { "${dashLabel(it)}°" }, false, Color(0xFFFF8A3D),
        second = hrs.map { fmt.tempValue(it.temp) }, secondName = L.s(R.string.dt_actual),
    )

private fun visibilitySeries(hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series =
    Series(
        times, icons, hrs.map { it.visibility / 1000 }, { fmt.distanceNum(it * 1000) }, false, Teal, lo = 0.0,
    )

private fun precipSeries(hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series =
    Series(
        times, icons, hrs.map { if (it.precip.ok()) it.precip else 0.0 },
        { if (it <= 0) "" else fmt.precip(it).substringBefore(' ') }, true, Blue,
        lo = 0.0, hi = maxOf(hrs.map { it.precip }.cleanMax().takeIf { it.ok() } ?: 0.0, 2.0),
        bottom = { val p = hrs[it].precipProb; if (p.ok()) "${p.roundToInt()}%" else "" }, bottomColor = Blue,
    )

private fun cloudSeries(hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series =
    Series(times, icons, hrs.map { it.cloudCover }, { "${dashLabel(it)}%" }, true, Slate, lo = 0.0, hi = 100.0)

private fun airSeries(f: Forecast, fmt: Fmt): Series? {
    // DT (2026-12-10, ronda 2): "próximas 48 h" a partir do relógio do
    // aparelho, não de f.current.time — a hora do modelo (até ~1 h
    // velha; com cache desatualizado, dias) mostrava horas já passadas
    // como se fossem as próximas. Mesma classe dos defeitos DT da M11-A
    // (Forecast.upcoming já usa o relógio do aparelho).
    val nowSec = System.currentTimeMillis() / 1000
    val airHours = f.air?.hourly?.filter { it.time > nowSec - 3600 }?.take(48).orEmpty()
    if (airHours.isEmpty()) return null
    return Series(
        airHours.map { it.time }, null, airHours.map { it.usAqi }, { dashLabel(it) }, true, Teal,
        lo = 0.0, hi = maxOf(airHours.map { it.usAqi }.cleanMax().takeIf { it.ok() } ?: 0.0, 100.0),
        barColor = { aqiColor(it) },
        bottom = { val p = airHours[it].pm25; if (p.ok()) "${p.roundToInt()}" else "" },
    )
}

private fun pollenSeries(f: Forecast, fmt: Fmt): Series? {
    // DT (2026-12-10, ronda 2): como airSeries acima — "próximas 48 h"
    // a partir do relógio do aparelho, não da hora do modelo.
    val nowSec = System.currentTimeMillis() / 1000
    val airHours = f.air?.hourly?.filter { it.time > nowSec - 3600 }?.take(48).orEmpty()
    val values = airHours.map { it.pollen.cleanMax() }
    if (airHours.isEmpty() || values.all { it.isNaN() }) return null
    return Series(
        airHours.map { it.time }, null, values, { dashLabel(it) }, true, Color(0xFF4CAF50),
        lo = 0.0, hi = maxOf(values.cleanMax(), 10.0), barColor = { pollenColor(it) },
        bottom = { i ->
            airHours[i].pollen.withIndex().filter { it.value.ok() }.maxByOrNull { it.value }
                ?.let { L.s(POLLEN_NAMES[it.index]).take(5) } ?: ""
        },
    )
}

private fun fireChartSeries(f: Forecast, hrs: List<dev.aetheria.data.Hour>, times: List<Long>, icons: List<Pair<Int, Boolean>>?, fmt: Fmt): Series? {
    val values = fireSeries(f)
    if (values.all { it.isNaN() }) return null
    return Series(
        times, icons, values, { dashLabel(it) }, true, Color(0xFFFF9800),
        lo = 0.0, hi = maxOf(values.cleanMax().takeIf { it.ok() } ?: 0.0, 50.0),
        barColor = { Color(Indices.fireBand(it).color) },
        bottom = { fmt.pct(hrs[it].humidity) },
    )
}

/** The hourly chart: hour labels and icons above the scrolling graph. */
@Composable
private fun Chart(s: Series, fmt: Fmt) {
    val colW = 56.dp
    val n = s.values.size
    val headerH = if (s.icons != null) 62.dp else 26.dp
    val cs = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val ring = cardBackdrop()
    val track = cs.surfaceContainerHighest
    val labelStyle = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface, fontWeight = FontWeight.SemiBold)
    val subStyle = MaterialTheme.typography.labelMedium.copy(color = cs.onSurfaceVariant)
    ChartScrollRow(s, fmt, colW, n, headerH, cs, measurer, labelStyle, subStyle, ring, track)
}

/** The horizontally scrolling row of the hourly chart. */
@Composable
private fun ChartScrollRow(
    s: Series,
    fmt: Fmt,
    colW: androidx.compose.ui.unit.Dp,
    n: Int,
    headerH: androidx.compose.ui.unit.Dp,
    cs: androidx.compose.material3.ColorScheme,
    measurer: androidx.compose.ui.text.TextMeasurer,
    labelStyle: androidx.compose.ui.text.TextStyle,
    subStyle: androidx.compose.ui.text.TextStyle,
    ring: Color,
    track: Color,
) =
    Row(Modifier.horizontalScroll(rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }).padding(horizontal = 18.dp)) {
        ChartScrollBox(s, fmt, colW, n, headerH, cs, measurer, labelStyle, subStyle, ring, track)
    }

/** The box holding the chart header and its canvas. */
@Composable
private fun ChartScrollBox(
    s: Series,
    fmt: Fmt,
    colW: androidx.compose.ui.unit.Dp,
    n: Int,
    headerH: androidx.compose.ui.unit.Dp,
    cs: androidx.compose.material3.ColorScheme,
    measurer: androidx.compose.ui.text.TextMeasurer,
    labelStyle: androidx.compose.ui.text.TextStyle,
    subStyle: androidx.compose.ui.text.TextStyle,
    ring: Color,
    track: Color,
) =
    Box(Modifier.width(colW * n).height(headerH + 120.dp)) {
        ChartHeaderRow(s, fmt, colW, cs)
        ChartCanvas(s, colW, headerH, measurer, labelStyle, subStyle, ring, track)
    }

/** The canvas of the hourly chart. */
@Composable
private fun BoxScope.ChartCanvas(
    s: Series,
    colW: androidx.compose.ui.unit.Dp,
    headerH: androidx.compose.ui.unit.Dp,
    measurer: androidx.compose.ui.text.TextMeasurer,
    labelStyle: androidx.compose.ui.text.TextStyle,
    subStyle: androidx.compose.ui.text.TextStyle,
    ring: Color,
    track: Color,
) =
    Canvas(Modifier.matchParentSize()) {
        val scale = chartScale(s, colW, headerH)
        if (s.bars) drawChartBars(s, scale, measurer, labelStyle, track)
        else drawChartLines(s, scale, measurer, labelStyle, ring)
        drawChartBottom(s, scale, measurer, subStyle, s.values.size)
    }

/** The hour labels and weather icons above the hourly chart. */
@Composable
private fun ChartHeaderRow(s: Series, fmt: Fmt, colW: androidx.compose.ui.unit.Dp, cs: androidx.compose.material3.ColorScheme) =
    Row {
        for (i in s.values.indices) {
            ChartHeaderCell(s, fmt, colW, cs, i)
        }
    }

/** One hour cell of the chart header: the hour label and its weather icon. */
@Composable
private fun ChartHeaderCell(s: Series, fmt: Fmt, colW: androidx.compose.ui.unit.Dp, cs: androidx.compose.material3.ColorScheme, i: Int) =
    Column(Modifier.width(colW), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (i == 0) stringResource(R.string.dt_now) else fmt.hour(s.times[i]),
            style = MaterialTheme.typography.labelMedium,
            color = if (i == 0) cs.primary else cs.onSurfaceVariant,
            fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
        s.icons?.let {
            Spacer(Modifier.height(6.dp))
            WeatherIcon(it[i].first, it[i].second, Modifier.size(28.dp))
        }
    }

/** The chart's vertical scale: column width and the top, bottom and label rows. */
private class ChartScale(
    val cw: Float,
    val top: Float,
    val bottom: Float,
    val textY: Float,
    val lo: Double,
    val hi: Double,
    val span: Double,
) {
    fun y(v: Double) = bottom - ((v - lo) / span).toFloat().coerceIn(0f, 1f) * (bottom - top)
}

/** Computes the chart scale from the series and the layout. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.chartScale(s: Series, colW: androidx.compose.ui.unit.Dp, headerH: androidx.compose.ui.unit.Dp): ChartScale {
    val cw = colW.toPx()
    val top = headerH.toPx() + 30.dp.toPx()
    val bottom = headerH.toPx() + 88.dp.toPx()
    val textY = bottom + 8.dp.toPx()
    val all = s.values + (s.second ?: emptyList())
    val lo = s.lo ?: all.cleanMin().takeIf { it.ok() } ?: 0.0
    val hi = s.hi ?: all.cleanMax().takeIf { it.ok() } ?: 1.0
    val span = (hi - lo).takeIf { it > 1e-6 } ?: 1.0
    return ChartScale(cw, top, bottom, textY, lo, hi, span)
}

/** Draws one value label above a point or bar. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChartLabel(
    scale: ChartScale,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: androidx.compose.ui.text.TextStyle,
    i: Int,
    text: String,
    yy: Float,
) {
    if (text.isEmpty()) return
    val measured = measurer.measure(text, style)
    drawText(
        measured,
        topLeft = Offset(i * scale.cw + scale.cw / 2 - measured.size.width / 2, yy - measured.size.height - 4.dp.toPx()),
    )
}

/** Draws the bars of a bar series, with their value labels. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChartBars(
    s: Series,
    scale: ChartScale,
    measurer: androidx.compose.ui.text.TextMeasurer,
    labelStyle: androidx.compose.ui.text.TextStyle,
    track: Color,
) {
    val barW = scale.cw * 0.42f
    s.values.forEachIndexed { i, v ->
        val x = i * scale.cw + (scale.cw - barW) / 2
        drawRoundRect(track, Offset(x, scale.top), Size(barW, scale.bottom - scale.top), CornerRadius(barW / 2))
        if (v.ok() && v > 0) {
            val height = maxOf(scale.bottom - scale.y(v), barW)
            drawRoundRect(s.barColor?.invoke(v) ?: s.color, Offset(x, scale.bottom - height), Size(barW, height), CornerRadius(barW / 2))
        }
        drawChartLabel(scale, measurer, labelStyle, i, if (v.ok()) s.label(v) else "", scale.top)
    }
}
/** Draws a line series: the dashed second line, the filled main line and its points. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChartLines(
    s: Series,
    scale: ChartScale,
    measurer: androidx.compose.ui.text.TextMeasurer,
    labelStyle: androidx.compose.ui.text.TextStyle,
    ring: Color,
) {
    fun pathOf(vals: List<Double>): Pair<Path, List<Offset>> {
        val pts = vals.mapIndexed { i, v -> Offset(i * scale.cw + scale.cw / 2, if (v.ok()) scale.y(v) else scale.bottom) }
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val midX = (pts[i - 1].x + pts[i].x) / 2
                cubicTo(midX, pts[i - 1].y, midX, pts[i].y, pts[i].x, pts[i].y)
            }
        }
        return path to pts
    }
    s.second?.let { second ->
        val (secondPath, _) = pathOf(second)
        drawPath(
            secondPath, s.color.copy(alpha = 0.6f),
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))),
        )
    }
    val (path, points) = pathOf(s.values)
    val fill = Path().apply {
        addPath(path)
        lineTo(points.last().x, scale.bottom + 6.dp.toPx())
        lineTo(points.first().x, scale.bottom + 6.dp.toPx())
        close()
    }
    drawPath(fill, Brush.verticalGradient(listOf(s.color.copy(alpha = 0.22f), Color.Transparent), scale.top, scale.bottom + 6.dp.toPx()))
    drawPath(path, s.color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    points.forEachIndexed { i, pt ->
        drawCircle(ring, 6.dp.toPx(), pt)
        drawCircle(s.color, 4.dp.toPx(), pt)
        drawChartLabel(scale, measurer, labelStyle, i, if (s.values[i].ok()) s.label(s.values[i]) else "", pt.y)
    }
}
/** Draws the bottom labels of a series (wind direction, dew point, rain chance). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChartBottom(
    s: Series,
    scale: ChartScale,
    measurer: androidx.compose.ui.text.TextMeasurer,
    subStyle: androidx.compose.ui.text.TextStyle,
    n: Int,
) {
    val bottomFn = s.bottom ?: return
    val style = subStyle.copy(color = s.bottomColor ?: subStyle.color)
    for (i in 0 until n) {
        drawChartBottomLabel(scale, measurer, style, i, bottomFn(i))
    }
}
/** Draws one bottom label of a series. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChartBottomLabel(
    scale: ChartScale,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: androidx.compose.ui.text.TextStyle,
    i: Int,
    text: String,
) {
    if (text.isEmpty()) return
    val measured = measurer.measure(text, style)
    drawText(measured, topLeft = Offset(i * scale.cw + scale.cw / 2 - measured.size.width / 2, scale.textY))
}
// ---- the daily ranges

/** A daily range value: the rounded number, or "–" when there is none. */
private fun rounded(v: Double) = if (v.isNaN()) "–" else v.roundToInt().toString()

/** The daily ranges of a metric: one range per day. */
private fun daysFor(f: Forecast, fmt: Fmt, m: Metric): List<DayRange> {
    // SUN/MOON/SKY não têm dias: sair antes do groupBy de hourlyAll
    // inteiro — as abas Umbral/Lume pagavam isso na main a cada
    // f/settings novo para devolver emptyList().
    if (m == Metric.SUN || m == Metric.MOON || m == Metric.SKY) return emptyList()
    val hoursByDate = f.hourlyAll.groupBy { fmt.localDate(it.time) }
    fun hourly(
        select: (dev.aetheria.data.Hour) -> Double,
        color: Color,
        text: (Double) -> String,
        convert: (Double) -> Double = { it },
    ) = f.daily.mapNotNull { d ->
        val values = hoursByDate[d.date]?.map { convert(select(it)) } ?: return@mapNotNull null
        val lo = values.cleanMin()
        val hi = values.cleanMax()
        if (lo.isNaN()) null else DayRange(d.date, d.code, lo, hi, text(lo), text(hi), color)
    }
    return when (m) {
        Metric.WIND -> windDayRanges(f, fmt, hoursByDate)
        Metric.HUMIDITY -> hourly({ it.humidity }, Blue, { "${rounded(it)}%" })
        Metric.UV -> uvDayRanges(f, fmt)
        Metric.FEELS -> feelsDayRanges(f, fmt)
        Metric.VISIBILITY -> hourly({ it.visibility }, Teal, { fmt.distanceNum(it) })
        Metric.PRECIP -> precipDayRanges(f, fmt)
        Metric.CLOUD -> hourly({ it.cloudCover }, Slate, { "${rounded(it)}%" })
        Metric.AIR, Metric.POLLEN -> airPollenDayRanges(f, fmt, m)
        Metric.FIRE -> fireDayRanges(f, fmt, hoursByDate)
        Metric.SUN, Metric.MOON, Metric.SKY -> emptyList()
    }
}
/** The daily wind ranges: the day's lowest and highest wind, with the peak direction. */
private fun windDayRanges(f: Forecast, fmt: Fmt, byDate: Map<java.time.LocalDate, List<dev.aetheria.data.Hour>>): List<DayRange> =
    f.daily.map { d ->
        val values = byDate[d.date]?.map { fmt.windValue(it.windSpeed) }.orEmpty()
        DayRange(
            d.date, d.code, values.cleanMin(), fmt.windValue(d.windMax),
            rounded(values.cleanMin()), rounded(fmt.windValue(d.windMax)), Teal,
            WeatherInfo.compass(d.windDir),
        )
    }

/** The daily UV ranges, coloured by the day's peak UV. */
private fun uvDayRanges(f: Forecast, fmt: Fmt): List<DayRange> =
    f.daily.map { d ->
        DayRange(d.date, d.code, 0.0, d.uvMax, "", rounded(d.uvMax), uvColor(if (d.uvMax.ok()) d.uvMax else 0.0), WeatherInfo.uvLevel(d.uvMax))
    }

/** The daily feels-like ranges. */
private fun feelsDayRanges(f: Forecast, fmt: Fmt): List<DayRange> =
    f.daily.map { d ->
        DayRange(d.date, d.code, fmt.tempValue(d.feelsMin), fmt.tempValue(d.feelsMax), fmt.temp(d.feelsMin), fmt.temp(d.feelsMax), Color(0xFFFF8A3D))
    }

/** The daily precipitation ranges, with the day's highest rain chance. */
private fun precipDayRanges(f: Forecast, fmt: Fmt): List<DayRange> =
    f.daily.map { d ->
        DayRange(
            d.date, d.code, 0.0, d.precipSum, "", fmt.precip(d.precipSum), Blue,
            if (d.precipProbMax.ok()) "${d.precipProbMax.roundToInt()}%" else "",
        )
    }

/** The daily air-quality or pollen ranges, from the hourly air data. */
private fun airPollenDayRanges(f: Forecast, fmt: Fmt, m: Metric): List<DayRange> {
    // Previsão sem dias (resposta truncada/cache antiga) com dados de
    // ar presentes: f.daily.first() rebentava. Sem dias não há faixa
    // diária para mostrar — lista vazia, como os outros dias.
    val firstDay = f.daily.firstOrNull()?.date ?: return emptyList()
    val airByDate = f.air?.hourly.orEmpty().groupBy { fmt.localDate(it.time) }
    return airByDate.keys.sorted().filter { !it.isBefore(firstDay) }.mapNotNull { date ->
        val values = airByDate[date]!!.map { if (m == Metric.AIR) it.usAqi else it.pollen.cleanMax() }
        val lo = values.cleanMin()
        val hi = values.cleanMax()
        if (hi.isNaN()) null else DayRange(
            date, f.daily.firstOrNull { it.date == date }?.code, lo, hi, rounded(lo), rounded(hi),
            if (m == Metric.AIR) aqiColor(hi) else pollenColor(hi),
            if (m == Metric.AIR) WeatherInfo.usAqi(hi).label else WeatherInfo.pollenLevel(hi).first,
        )
    }
}
/** The daily fire-danger ranges, from the hourly fire index. */
private fun fireDayRanges(f: Forecast, fmt: Fmt, byDate: Map<java.time.LocalDate, List<dev.aetheria.data.Hour>>): List<DayRange> =
    f.daily.mapNotNull { d ->
        val value = byDate[d.date]?.map { Indices.fireIndex(it) }?.cleanMax() ?: return@mapNotNull null
        if (value.isNaN()) null else {
            val band = Indices.fireBand(value)
            DayRange(d.date, d.code, 0.0, value, "", rounded(value), Color(band.color), band.label)
        }
    }
/** The daily ranges list: one row per day with its bar. */
@Composable
private fun DayRanges(days: List<DayRange>, fmt: Fmt) =
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Os chamadores já filtram vazio; guarda na mesma — days.first()
        // era o mesmo crash à espera de um chamador novo.
        val today = days.firstOrNull()?.date ?: return@Column
        val track = MaterialTheme.colorScheme.surfaceContainerHighest
        val zeroBased = days.any { it.minText.isEmpty() }
        val lo = if (zeroBased) 0.0 else days.map { it.min }.cleanMin().let { if (it.isNaN()) 0.0 else it }
        val hi = days.map { it.max }.cleanMax().let { if (it.isNaN() || it <= lo) lo + 1 else it }
        days.forEach { d ->
            DayRangesRow(d, fmt, today, lo, hi, track)
        }
    }

/** One daily range row: the day, the icon, the min, the bar and the max. */
@Composable
private fun DayRangesRow(d: DayRange, fmt: Fmt, today: java.time.LocalDate, lo: Double, hi: Double, track: Color) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            fmt.dayName(d.date, today),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.width(78.dp),
            maxLines = 1,
        )
        if (d.code != null) WeatherIcon(d.code, true, Modifier.size(24.dp)) else Spacer(Modifier.size(24.dp))
        Text(
            d.minText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(52.dp),
            maxLines = 1,
        )
        Canvas(Modifier.weight(1f).height(10.dp).padding(horizontal = 8.dp)) {
            drawDayRangeBar(d, lo, hi, track)
        }
        DayRangeMaxColumn(d)
    }

/** Draws one daily range bar: the track with the day's filled range. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDayRangeBar(d: DayRange, lo: Double, hi: Double, track: Color) {
    val height = size.height
    drawRoundRect(track, size = size, cornerRadius = CornerRadius(height / 2))
    if (d.max.ok()) {
        val span = hi - lo
        val x0 = (((if (d.min.ok()) d.min else lo) - lo) / span * size.width).toFloat()
        val x1 = ((d.max - lo) / span * size.width).toFloat().coerceAtLeast(x0 + height)
        drawRoundRect(d.color, Offset(x0, 0f), Size(x1 - x0, height), CornerRadius(height / 2))
    }
}
/** The day's maximum value and its extra note. */
@Composable
private fun DayRangeMaxColumn(d: DayRange) =
    Column(Modifier.width(78.dp)) {
        Text(d.maxText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        if (d.extra.isNotEmpty()) {
            Text(d.extra, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }

// ---- sunrise, pollen and the rest

/** The sunrise and sunset table, one row per day. */
@Composable
private fun SunTable(f: Forecast, fmt: Fmt) {
    // Sem dias na previsão não há tabela: f.daily.first() rebentava.
    // Não emitir o cartão (vazio) em vez de crashar a aba Lume.
    val today = f.daily.firstOrNull()?.date ?: return
    SectionCard(stringResource(R.string.dt_sunrise_sunset), Icons.Rounded.CalendarMonth, MaterialShapes.SoftBurst) {
        SunTableRows(f, fmt, today)
    }
}

/** The sunrise and sunset rows, one per day. */
@Composable
private fun SunTableRows(f: Forecast, fmt: Fmt, today: java.time.LocalDate) =
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        f.daily.forEach { d ->
            SunTableRow(d, fmt, today)
        }
    }

/** One sunrise and sunset row. */
@Composable
private fun SunTableRow(d: Day, fmt: Fmt, today: java.time.LocalDate) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(fmt.dayName(d.date, today), style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(84.dp))
        Text("↑ ${fmt.time(d.sunrise)}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Text("↓ ${fmt.time(d.sunset)}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(fmt.duration(d.daylight), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.dt_sun_duration, fmt.duration(d.sunshine)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

@Composable
private fun PollenTypes(a: dev.aetheria.data.AirQuality) {
    val pollen = a.pollen
    if (pollen.isEmpty()) return
    SectionCard(stringResource(R.string.dt_by_plant), Icons.Rounded.Science, MaterialShapes.Clover4Leaf) {
        PollenTypesContent(pollen)
    }
}
/** The pollen rows, one per plant type. */
@Composable
private fun PollenTypesContent(pollen: List<Pair<String, Double>>) =
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        pollen.forEach { (name, value) ->
            PollenRow(name, value)
        }
    }
/** One pollen row: the plant name, its level bar and the grains count. */
@Composable
private fun PollenRow(name: String, value: Double) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        val (level, fraction) = WeatherInfo.pollenLevel(value)
        Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(84.dp))
        LinearWavyProgressIndicator(progress = { fraction }, modifier = Modifier.weight(1f), color = pollenColor(value))
        Column(Modifier.width(90.dp).padding(start = 10.dp)) {
            Text(level, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(
                stringResource(R.string.dt_pollen_grains, value.roundToInt()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }

// ---- what each metric means

/** The explanation text of a metric. */
private fun about(m: Metric): String = when (m) {
    Metric.UV -> L.s(R.string.dt_about_uv)
    Metric.WIND -> L.s(R.string.dt_about_wind)
    Metric.FEELS -> L.s(R.string.dt_about_feels)
    Metric.HUMIDITY -> L.s(R.string.dt_about_humidity)
    Metric.CLOUD -> L.s(R.string.dt_about_cloud)
    Metric.PRECIP -> L.s(R.string.dt_about_precip)
    Metric.MOON -> L.s(R.string.dt_about_moon)
    Metric.SUN -> L.s(R.string.dt_about_sun)
    Metric.SKY -> L.s(R.string.dt_about_sky)
    Metric.VISIBILITY -> L.s(R.string.dt_about_visibility)
    Metric.AIR -> L.s(R.string.dt_about_air)
    Metric.POLLEN -> L.s(R.string.dt_about_pollen)
    Metric.FIRE -> Indices.FIRE_EXPLAINER
}

/** The legend scale of a metric: one coloured row per level. */
private fun scale(m: Metric): List<Triple<Color, String, String>> {
    fun row(color: Color, label: Int, text: Int) = Triple(color, L.s(label), L.s(text))
    fun rowKmh(color: Color, label: String, text: Int) = Triple(color, label, L.s(text))
    val rows = when (m) {
        Metric.UV -> uvScale(::row)
        Metric.AIR -> airScale(::row)
        Metric.HUMIDITY -> humidityScale(::row)
        Metric.FIRE -> fireScale(::row)
        Metric.WIND -> windScale(::rowKmh)
        else -> emptyList()
    }
    return rows
}

/** The UV scale rows. */
private fun uvScale(row: (Color, Int, Int) -> Triple<Color, String, String>) = listOf(
    row(Color(0xFF4CAF50), R.string.dt_scale_uv_low, R.string.dt_scale_uv_low_text),
    row(Color(0xFFFFC107), R.string.dt_scale_uv_moderate, R.string.dt_scale_uv_moderate_text),
    row(Color(0xFFFF9800), R.string.dt_scale_uv_high, R.string.dt_scale_uv_high_text),
    row(Color(0xFFF44336), R.string.dt_scale_uv_very_high, R.string.dt_scale_uv_very_high_text),
    row(Color(0xFF9C27B0), R.string.dt_scale_uv_extreme, R.string.dt_scale_uv_extreme_text),
)

/** The air-quality scale rows. */
private fun airScale(row: (Color, Int, Int) -> Triple<Color, String, String>) = listOf(
    row(Color(0xFF4CAF50), R.string.dt_scale_aqi_good, R.string.dt_scale_aqi_good_text),
    row(Color(0xFFFFC107), R.string.dt_scale_aqi_moderate, R.string.dt_scale_aqi_moderate_text),
    row(Color(0xFFFF9800), R.string.dt_scale_aqi_sensitive, R.string.dt_scale_aqi_sensitive_text),
    row(Color(0xFFF44336), R.string.dt_scale_aqi_unhealthy, R.string.dt_scale_aqi_unhealthy_text),
    row(Color(0xFF9C27B0), R.string.dt_scale_aqi_very_unhealthy, R.string.dt_scale_aqi_very_unhealthy_text),
    row(Color(0xFF7E0023), R.string.dt_scale_aqi_hazardous, R.string.dt_scale_aqi_hazardous_text),
)

/** The humidity scale rows. */
private fun humidityScale(row: (Color, Int, Int) -> Triple<Color, String, String>) = listOf(
    row(Color(0xFF4A9EFF), R.string.dt_scale_hum_dry, R.string.dt_scale_hum_dry_text),
    row(Color(0xFF35C7B0), R.string.dt_scale_hum_comfortable, R.string.dt_scale_hum_comfortable_text),
    row(Color(0xFF4CAF50), R.string.dt_scale_hum_noticeable, R.string.dt_scale_hum_noticeable_text),
    row(Color(0xFFFFC107), R.string.dt_scale_hum_sticky, R.string.dt_scale_hum_sticky_text),
    row(Color(0xFFFF9800), R.string.dt_scale_hum_muggy, R.string.dt_scale_hum_muggy_text),
    row(Color(0xFFF44336), R.string.dt_scale_hum_oppressive, R.string.dt_scale_hum_oppressive_text),
)

/** The fire-danger scale rows. */
private fun fireScale(row: (Color, Int, Int) -> Triple<Color, String, String>) = listOf(
    row(Color(0xFF4CAF50), R.string.dt_scale_fire_low, R.string.dt_scale_fire_low_text),
    row(Color(0xFFFFC107), R.string.dt_scale_fire_moderate, R.string.dt_scale_fire_moderate_text),
    row(Color(0xFFFF9800), R.string.dt_scale_fire_high, R.string.dt_scale_fire_high_text),
    row(Color(0xFFF44336), R.string.dt_scale_fire_very_high, R.string.dt_scale_fire_very_high_text),
    row(Color(0xFF7E0023), R.string.dt_scale_fire_extreme, R.string.dt_scale_fire_extreme_text),
)

/** The wind scale rows, with km/h labels. */
private fun windScale(row: (Color, String, Int) -> Triple<Color, String, String>) = listOf(
    row(Color(0xFF4CAF50), "< 20 km/h", R.string.dt_scale_wind_light_text),
    row(Color(0xFFFFC107), "20–38 km/h", R.string.dt_scale_wind_moderate_text),
    row(Color(0xFFFF9800), "39–61 km/h", R.string.dt_scale_wind_strong_text),
    row(Color(0xFFF44336), "62+ km/h", R.string.dt_scale_wind_gale_text),
)
