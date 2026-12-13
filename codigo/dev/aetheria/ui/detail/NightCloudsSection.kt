package dev.aetheria.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import dev.aetheria.R
import dev.aetheria.data.Astro
import dev.aetheria.data.Forecast
import dev.aetheria.ui.Fmt
import dev.aetheria.ui.components.SectionCard

/**
 * Hourly cloud cover through tonight's astronomical night: from today's
 * astronomical dusk to tomorrow's astronomical dawn (sunset → sunrise when
 * the sun never gets 18° below the horizon). [dev.aetheria.ui.components.HourlyGraph]
 * only draws temperature / rain / wind / UV, so this draws its own small
 * line chart in the same dark style as the other graphs.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NightCloudsSection(f: Forecast, fmt: Fmt) {
    val lat = f.latitude
    val lon = if (f.longitude.isNaN()) 0.0 else f.longitude
    // GX-7 (2026-12-10): a noite é a de hoje pelo relógio do aparelho, não
    // pela hora do modelo — com ela, depois da meia-noite a janela era a
    // da noite passada (já acabada) e a secção dizia que não havia nuvens.
    val today = fmt.today()
    // Keyed on today as well as f: the window is tonight by the device
    // clock, so after midnight it must move to the new night even when
    // the forecast has not refreshed yet.
    val night = remember(f, today) {
        val dusk = Astro.sunDay(today, lat, lon, f.zone)
        val dawn = Astro.sunDay(today.plusDays(1), lat, lon, f.zone)
        val start = dusk.astroDusk.takeIf { it != 0L } ?: dusk.sunset
        val end = dawn.astroDawn.takeIf { it != 0L } ?: dawn.sunrise
        start to end
    }
    val (start, end) = night
    val hours = remember(f, start, end) {
        f.hourlyAll.filter { it.time in start..<end && !it.cloudCover.isNaN() }
    }
    SectionCard(stringResource(R.string.a5clouds_title), Icons.Rounded.Cloud, MaterialShapes.Cookie6Sided) {
        if (hours.isEmpty() || end <= start) {
            Note(stringResource(R.string.a5clouds_none))
            return@SectionCard
        }
        val best = hours.minBy { it.cloudCover }
        Column {
            CloudChart(hours.map { it.time to it.cloudCover }, fmt, Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 14.dp))
            Gap()
            Text(
                stringResource(R.string.a5clouds_best, fmt.hour(best.time)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}

/** Thin line + soft fill, x = time, y = cloud % (0–100). Hour labels every 2 h. */
@Composable
private fun CloudChart(points: List<Pair<Long, Double>>, fmt: Fmt, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant)
    val line = Color(0xFF7FA8C9)
    Canvas(modifier) {
        if (points.isEmpty()) return@Canvas
        val left = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 20.dp.toPx()
        fun x(i: Int) = if (points.size == 1) (left + right) / 2 else left + (right - left) * i / (points.size - 1f)
        fun y(v: Double) = bottom - (v.coerceIn(0.0, 100.0) / 100).toFloat() * (bottom - top)
        val path = Path().apply {
            moveTo(x(0), y(points[0].second))
            for (i in 1 until points.size) lineTo(x(i), y(points[i].second))
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(x(points.lastIndex), bottom)
            lineTo(x(0), bottom)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(line.copy(alpha = 0.30f), line.copy(alpha = 0.04f)), top, bottom))
        drawPath(path, line, style = Stroke(2.5.dp.toPx()))
        points.forEachIndexed { i, (t, v) ->
            drawCircle(line, 3.dp.toPx(), androidx.compose.ui.geometry.Offset(x(i), y(v)))
        }
        // Hour labels every 2 h (always label the first and last hour).
        points.forEachIndexed { i, (t, _) ->
            val isLabel = i == 0 || i == points.lastIndex || (points[i].first - points[0].first) % 7200L == 0L
            if (!isLabel) return@forEachIndexed
            val m = measurer.measure(fmt.hour(t), labelStyle)
            drawText(
                m,
                topLeft = androidx.compose.ui.geometry.Offset(
                    (x(i) - m.size.width / 2).coerceIn(0f, size.width - m.size.width),
                    size.height - m.size.height,
                ),
            )
        }
    }
}
