@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.components

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asComposePath
import dev.aetheria.R
import androidx.compose.runtime.remember
import androidx.graphics.shapes.CornerRounding
import androidx.compose.ui.Alignment
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.ui.Modifier
import androidx.graphics.shapes.toPath
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.sin

/** One vertex of the wind arrow: position in a unit square plus its corner rounding. */
private data class ArrowPoint(val x: Float, val y: Float, val rounding: Float)

/** Arrowhead with a notched tail, pointing up, drawn in a unit square. */
private val WindArrow: RoundedPolygon = arrowShape(
    ArrowPoint(0.5f, 0.04f, 0.07f), // tip
    ArrowPoint(0.93f, 0.9f, 0.08f), // right
    ArrowPoint(0.5f, 0.72f, 0.06f), // notch
    ArrowPoint(0.07f, 0.9f, 0.08f), // left
)

/** Builds a rounded polygon from [points]: each one gives a vertex and its rounding. */
private fun arrowShape(vararg points: ArrowPoint): RoundedPolygon = RoundedPolygon(
    vertices = points.flatMap { listOf(it.x, it.y) }.toFloatArray(),
    perVertexRounding = points.map { CornerRounding(it.rounding) },
)

/** Wind dial: one rounded arrow on a disc, pointing where the wind blows to. With a device heading it turns with the phone, so the arrow aims at the real-world direction and "N" marks true north. */
@Composable
fun LiveCompass(
    windFrom: Double,
    deviceHeading: Float?,
    layout: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val arrowPath = remember { WindArrow.toPath().asComposePath() }
    val cs = MaterialTheme.colorScheme
    val northStyle = MaterialTheme.typography.labelMedium.copy(color = cs.primary, fontWeight = FontWeight.Bold)
    val northLabel = stringResource(R.string.m_compass_north)
    val dialColor = cs.surfaceContainerHigh
    val arrowColor = cs.primaryContainer
    val turn = deviceHeading ?: 0f
    Box(layout, contentAlignment = Alignment.Center) {
        CompassCanvas(windFrom, deviceHeading, turn, arrowPath, measurer, northLabel, northStyle, dialColor, arrowColor)
    } // dial box
} // LiveCompass

@Composable
private fun BoxScope.CompassCanvas(
    windFrom: Double,
    deviceHeading: Float?,
    turn: Float,
    arrowPath: Path,
    measurer: TextMeasurer,
    northLabel: String,
    northStyle: TextStyle,
    dialColor: Color,
    arrowColor: Color,
) {
    Canvas(Modifier.matchParentSize()) {
        val radius = size.minDimension / 2
        val centre = Offset(size.width / 2, size.height / 2)
        drawCircle(dialColor, radius, centre)
        if (!windFrom.isNaN()) {
            drawWindArrow(arrowPath, arrowColor, centre, radius, windFrom, turn)
        }
        if (deviceHeading != null) {
            drawNorthMark(centre, radius, turn, measurer, northLabel, northStyle)
        }
    } // canvas
} // CompassCanvas

/** The wind arrow, scaled to the dial and rotated to the wind direction. */
private fun DrawScope.drawWindArrow(
    path: Path,
    color: Color,
    centre: Offset,
    radius: Float,
    windFrom: Double,
    turn: Float,
) {
    val scale = radius * 1.62f
    rotate(windFrom.toFloat() + 180f - turn, pivot = centre) {
        translate(centre.x - scale / 2, centre.y - scale / 2) {
            scale(scale, scale, pivot = Offset.Zero) { drawPath(path, color) }
        }
    }
} // drawWindArrow

/** Real north marker orbiting the rim of the dial. */
private fun DrawScope.drawNorthMark(
    centre: Offset,
    radius: Float,
    turn: Float,
    measurer: TextMeasurer,
    label: String,
    style: TextStyle,
) {
    val measured = measurer.measure(label, style)
    val angle = (-turn) * PI / 180
    val orbit = radius - 12.dp.toPx()
    drawText(
        measured,
        topLeft = Offset(
            centre.x + orbit * sin(angle).toFloat() - measured.size.width / 2,
            centre.y - orbit * cos(angle).toFloat() - measured.size.height / 2,
        ),
    )
}
