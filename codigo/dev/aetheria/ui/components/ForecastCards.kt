@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.drawText
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.StrokeCap
import dev.aetheria.L
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.aetheria.R
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.aetheria.data.Hour
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.rotate
import dev.aetheria.ui.Fmt
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import kotlin.math.roundToInt

private val RainBlue: Color = Color(0xFF4A9EFF)
private val GustTeal: Color = Color(0xFF35C7B0)

/** UV index → colour, from green (low) to purple (extreme). */
private val UV_STOPS = listOf(
    3.0 to Color(0xFF4CAF50),
    6.0 to Color(0xFFFFC107),
    8.0 to Color(0xFFFF9800),
    11.0 to Color(0xFFF44336),
)

fun uvColor(uv: Double): Color {
    for ((limit, color) in UV_STOPS) if (uv < limit) return color
    return Color(0xFF9C27B0)
}

/** The four series the day screen's hourly graph can show. */
enum class HourlyMetric(@StringRes private val res: Int) {
    TEMP(R.string.m_hourly_temp),
    RAIN(R.string.m_hourly_rain),
    WIND(R.string.m_hourly_wind),
    UV(R.string.m_hourly_uv);

    val label: String
        get() = L.s(res)
}

/**
 * Hourly graph for one [metric]: a smoothed line for temperature and
 * wind (gusts as a dashed second line), bars for rain probability and
 * UV. The first column reads "Now" when [firstIsNow].
 */
@Composable
fun HourlyGraph(hours: List<Hour>, fmt: Fmt, metric: HourlyMetric, firstIsNow: Boolean) {
    if (hours.isEmpty()) return
    val colW: Dp = 58.dp
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val typography = MaterialTheme.typography
    val labelStyle = remember(typography, colors) {
        typography.labelLarge.copy(color = colors.onSurface, fontWeight = FontWeight.SemiBold)
    }
    val subStyle = remember(typography, colors) {
        typography.labelMedium.copy(color = colors.onSurfaceVariant)
    }
    val ring = cardBackdrop()
    val track = colors.surfaceContainerHighest

    // Memoised: mapping every hour on every recomposition (the
    // entrance animation used to recompose this per frame) was churn.
    val values: List<Double> = remember(hours, fmt, metric) { hourlyValues(hours, fmt, metric) }
    // Gusts share the wind scale so the gap between the two lines reads as gustiness.
    val gusts: List<Double>? = remember(hours, fmt, metric) {
        if (metric == HourlyMetric.WIND) hours.map { fmt.windValue(it.windGust) }.takeIf { g -> g.any { !it.isNaN() } }
        else null
    }
    // Entrance animation: the graph grows from the baseline on first
    // appearance. animateFloatAsState alone starts at its target, so a
    // bare target of 1f never animates — the target has to move 0 → 1.
    var graphTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { graphTarget = 1f }
    // Kept as State and read only in the canvas draw phase (see
    // GraphScope.progressState): delegating it here recomposed the whole
    // graph — header row included — on every animation frame.
    val animProgress = animateFloatAsState(graphTarget, tween(600), label = "graph")
    val chartHeight = if (gusts != null) 204.dp else 186.dp
    val density = LocalDensity.current
    val scope = with(density) {
        GraphScope(
            hours = hours, values = values, gusts = gusts, metric = metric, fmt = fmt,
            colW = colW.toPx(), top = 90.dp.toPx(), bottom = 150.dp.toPx(), bottomTextY = 160.dp.toPx(),
            labelStyle = labelStyle, subStyle = subStyle, ring = ring, track = track,
            lineColor = colors.primary,
            progressState = animProgress, measurer = measurer,
        )
    }
    HourlyGraphContent(colW, chartHeight, scope, firstIsNow, colors)
}

/** The chart itself plus the gust legend underneath, laid out in a column. */
@Composable
private fun HourlyGraphContent(
    colW: Dp,
    chartHeight: Dp,
    scope: GraphScope,
    firstIsNow: Boolean,
    colors: androidx.compose.material3.ColorScheme,
) =
    Column {
        HourlyChart(colW, chartHeight, scope, firstIsNow, colors)
        if (scope.gusts != null) GustLegend(scope.fmt, colors)
    }

/** The horizontally scrolling chart: header row on top, canvas with the graph below it. */
@Composable
private fun HourlyChart(
    colW: Dp,
    chartHeight: Dp,
    scope: GraphScope,
    firstIsNow: Boolean,
    colors: androidx.compose.material3.ColorScheme,
) =
    Row(Modifier.horizontalScroll(rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }).padding(horizontal = 18.dp)) {
        Box(Modifier.width(colW * scope.hours.size).height(chartHeight)) {
            HourHeaderRow(scope.hours, colW, scope.fmt, firstIsNow, colors)
            HourlyCanvas(scope)
        }
    }

/** The canvas that draws the lines or bars for one hourly graph. */
@Composable
private fun BoxScope.HourlyCanvas(scope: GraphScope) =
    Canvas(Modifier.matchParentSize()) {
        with(scope) { render() }
    }

/** The plotted value of each hour for the chosen metric. */
private fun hourlyValues(hours: List<Hour>, fmt: Fmt, metric: HourlyMetric): List<Double> =
    hours.map { h ->
        when (metric) {
            HourlyMetric.TEMP -> fmt.tempValue(h.temp)
            HourlyMetric.RAIN -> h.precipProb.takeIf { !it.isNaN() } ?: 0.0
            HourlyMetric.WIND -> fmt.windValue(h.windSpeed)
            HourlyMetric.UV -> h.uv.takeIf { !it.isNaN() } ?: 0.0
        }
    }

/** Header row of the hourly graph: time + icon per column. */
@Composable
private fun HourHeaderRow(
    hours: List<Hour>,
    colW: Dp,
    fmt: Fmt,
    firstIsNow: Boolean,
    colors: androidx.compose.material3.ColorScheme,
) =
    Row {
        hours.forEachIndexed { i, h -> HourColumn(i, h, colW, fmt, firstIsNow, colors) }
    }

/** One header column: the hour label and the weather icon. */
@Composable
private fun HourColumn(
    i: Int,
    h: Hour,
    colW: Dp,
    fmt: Fmt,
    firstIsNow: Boolean,
    colors: androidx.compose.material3.ColorScheme,
) =
    Column(Modifier.width(colW), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (i == 0 && firstIsNow) stringResource(R.string.m_now) else fmt.hour(h.time),
            style = MaterialTheme.typography.labelMedium,
            color = if (i == 0 && firstIsNow) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (i == 0 && firstIsNow) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        WeatherIcon(h.code, h.isDay, Modifier.size(30.dp))
    }

/** Legend under the wind graph: solid line = wind, dashed line = gusts. */
@Composable
private fun GustLegend(fmt: Fmt, colors: androidx.compose.material3.ColorScheme) =
    Row(
        Modifier.padding(horizontal = 18.dp).padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(width = 14.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(GustTeal))
        Text(stringResource(R.string.graph_wind_legend, fmt.windUnit), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(2) {
                Box(Modifier.size(width = 5.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(GustTeal.copy(alpha = 0.6f)))
            }
        }
        Text(stringResource(R.string.graph_gust_legend), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    }

/** Drawing state for one hourly graph, so the line and bar paths read alike. */
private class GraphScope(
    val hours: List<Hour>,
    val values: List<Double>,
    val gusts: List<Double>?,
    val metric: HourlyMetric,
    val fmt: Fmt,
    val colW: Float,
    val top: Float,
    val bottom: Float,
    val bottomTextY: Float,
    val labelStyle: TextStyle,
    val subStyle: TextStyle,
    val ring: Color,
    val track: Color,
    val lineColor: Color,
    val progressState: State<Float>,
    val measurer: TextMeasurer,
) {
    private fun yFor(v: Double, lo: Double, hi: Double): Float {
        val span = (hi - lo).takeIf { it > 0.0001 } ?: 1.0
        return (bottom - ((v - lo) / span).toFloat() * (bottom - top))
    }

    private fun DrawScope.label(i: Int, text: String, y: Float, style: TextStyle = labelStyle) {
        val measured = measurer.measure(text, style)
        val topLeft = Offset(i * colW + colW / 2 - measured.size.width / 2, y - measured.size.height - 4.dp.toPx())
        // Keep wind numbers readable where the dashed gust line runs behind them.
        if (gusts != null) {
            val pad = 3.dp.toPx()
            drawRoundRect(
                ring, Offset(topLeft.x - pad, topLeft.y),
                Size(measured.size.width + pad * 2, measured.size.height.toFloat()),
                CornerRadius(measured.size.height / 2f),
            )
        }
        drawText(measured, topLeft = topLeft)
    }

    private fun DrawScope.bottom(i: Int, text: String, color: Color = subStyle.color) {
        if (text.isEmpty()) return
        val measured = measurer.measure(text, subStyle.copy(color = color))
        drawText(measured, topLeft = Offset(i * colW + colW / 2 - measured.size.width / 2, bottomTextY))
    }

    /** Draws the lines or the bars, depending on the metric. */
    fun DrawScope.render() {
        when (metric) {
            HourlyMetric.TEMP, HourlyMetric.WIND -> drawLines()
            HourlyMetric.RAIN, HourlyMetric.UV -> drawBars()
        }
    }

    fun DrawScope.drawLines() {
        if (values.isEmpty()) return
        val vMin = values.minOrNull() ?: 0.0
        val vMax = maxOf(
            values.maxOrNull() ?: 1.0,
            gusts?.filter { !it.isNaN() }?.maxOrNull() ?: Double.NEGATIVE_INFINITY,
        )
        val color = if (metric == HourlyMetric.TEMP) lineColor else GustTeal
        fun point(i: Int, v: Double) =
            Offset(i * colW + colW / 2, yFor(v, vMin, vMax) * progressState.value + bottom * (1 - progressState.value))
        fun smoothPath(vals: List<Double>): Path = Path().apply {
            val pts = vals.mapIndexed { i, v -> point(i, v) }
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val midX = (pts[i - 1].x + pts[i].x) / 2
                cubicTo(midX, pts[i - 1].y, midX, pts[i].y, pts[i].x, pts[i].y)
            }
        }
        gusts?.let { g ->
            val gustPath = Path()
            var started = false
            g.forEachIndexed { i, v ->
                if (v.isNaN()) {
                    started = false
                    return@forEachIndexed
                }
                val p = point(i, v)
                if (!started) gustPath.moveTo(p.x, p.y) else gustPath.lineTo(p.x, p.y)
                started = true
            }
            drawPath(
                gustPath, GustTeal.copy(alpha = 0.6f),
                style = Stroke(
                    2.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                ),
            )
        }
        val path = smoothPath(values)
        val fill = Path().apply {
            addPath(path)
            val last = values.indices.last()
            lineTo(point(last, values[last]).x, bottom + 8.dp.toPx())
            lineTo(point(0, values[0]).x, bottom + 8.dp.toPx())
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent), top, bottom + 8.dp.toPx()))
        drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        drawValueDots(vMin, vMax, color)
    }

    /** One dot + label per hour on the line graph, with the wind arrow or rain chance below. */
    private fun DrawScope.drawValueDots(vMin: Double, vMax: Double, lineColor: Color) {
        fun point(i: Int, v: Double) =
            Offset(i * colW + colW / 2, yFor(v, vMin, vMax) * progressState.value + bottom * (1 - progressState.value))
        values.forEachIndexed { i, v ->
            val p = point(i, v)
            if (metric == HourlyMetric.TEMP) {
                val prob = hours[i].precipProb
                bottom(i, if (!prob.isNaN() && prob >= 10) "${prob.roundToInt()}%" else "", RainBlue)
            } else {
                windArrow(i)
                gusts?.getOrNull(i)?.takeIf { !it.isNaN() }?.let { g -> gustValueLabel(i, g) }
            }
            val dot = if (metric == HourlyMetric.TEMP) tempColor(hours[i].temp) else lineColor
            drawCircle(ring, 6.dp.toPx(), p)
            drawCircle(dot, 4.dp.toPx(), p)
            label(i, if (metric == HourlyMetric.TEMP) fmt.temp(hours[i].temp) else fmt.windNum(hours[i].windSpeed), p.y)
        }
    }

    /** Wind direction arrow under one column (points where the wind is blowing to). */
    private fun DrawScope.windArrow(i: Int) {
        val centre = Offset(i * colW + colW / 2, bottomTextY + 9.dp.toPx())
        rotate(hours[i].windDir.toFloat() + 180f, pivot = centre) {
            val a = 7.dp.toPx()
            val arrow = Path().apply {
                moveTo(centre.x, centre.y - a)
                lineTo(centre.x + a * 0.7f, centre.y + a)
                lineTo(centre.x, centre.y + a * 0.45f)
                lineTo(centre.x - a * 0.7f, centre.y + a)
                close()
            }
            drawPath(arrow, subStyle.color)
        }
    }

    /** The gust speed under one wind column. */
    private fun DrawScope.gustValueLabel(i: Int, g: Double) {
        val measured = measurer
            .measure(g.roundToInt().toString(), subStyle.copy(color = GustTeal.copy(alpha = 1f)))
        drawText(
            measured,
            topLeft = Offset(i * colW + colW / 2 - measured.size.width / 2, bottomTextY + 22.dp.toPx()),
        )
    }

    fun DrawScope.drawBars() {
        val hi = if (metric == HourlyMetric.RAIN) 100.0 else maxOf(values.maxOrNull() ?: 0.0, 8.0)
        values.forEachIndexed { i, v -> drawBar(i, v, hi) }
    }

    /** One bar of the rain / UV graph, with its value label on top. */
    private fun DrawScope.drawBar(i: Int, v: Double, hi: Double) {
        val barW = colW * 0.42f
        val x = i * colW + (colW - barW) / 2
        drawRoundRect(track, Offset(x, top), Size(barW, bottom - top), CornerRadius(barW / 2))
        val y = yFor(v, 0.0, hi)
        val height = (bottom - y) * progressState.value
        val color = if (metric == HourlyMetric.RAIN) RainBlue else uvColor(v)
        if (height > 0.5f) {
            drawRoundRect(color, Offset(x, bottom - maxOf(height, barW)), Size(barW, maxOf(height, barW)), CornerRadius(barW / 2))
        }
        if (metric == HourlyMetric.RAIN) {
            val mm = hours[i].precip
            bottom(i, if (!mm.isNaN() && mm > 0.0) fmt.precip(mm).substringBefore(' ') else "")
        }
        label(i, if (metric == HourlyMetric.RAIN) "${v.roundToInt()}%" else v.roundToInt().toString(), top)
    }
}
