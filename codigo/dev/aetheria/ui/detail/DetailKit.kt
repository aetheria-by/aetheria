@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.aetheria.ui.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.material3.Surface
import dev.aetheria.data.Indices
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import dev.aetheria.ui.components.SectionCard
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.toShape
import dev.aetheria.ui.components.ShapeBadge
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import dev.aetheria.ui.components.WeatherIcon
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.getValue
import dev.aetheria.ui.components.glassOr
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.height
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material3.Icon

/*
 * The pieces the detail screens are built from: cards, scales, chips and
 * rows. Every screen that explains an index draws on these, so the look
 * stays the same without each screen laying the same rows out by hand.
 */

// ---- fact rows ----

/** A label + value row used in fact lists, with an optional sub-line and badge. */
@Composable
fun FactRow(
    label: String, value: String,
    sub: String? = null, icon: ImageVector? = null,
    shape: RoundedPolygon = MaterialShapes.Circle, badgeSize: Dp = 32.dp,
) =
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { badge ->
            ShapeBadge(badge, shape, size = badgeSize)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            sub?.takeIf { it.isNotEmpty() }?.let { detail -> FactSub(detail) }
        }
        Text(
            text = value,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
    }

/** The small sub-line under a fact row's label. */
@Composable
private fun FactSub(detail: String) {
    Text(
        text = detail,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Vertical breathing room between blocks inside a detail card. */
@Composable
fun Gap(h: Dp = 12.dp) {
    Spacer(modifier = Modifier.height(h))
}

/** Plain supporting paragraph, in the secondary text colour. */
@Composable
fun Body(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** An [Indices.Band] as a Compose colour. */
val Indices.Band.colour: Color
    get() = Color(color)

// ---- notes and pills ----

/** A rounded note with an info icon, for explainers and disclaimers. */
@Composable
fun Note(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Info,
) =
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.padding(horizontal = 18.dp).fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

/** Coloured label chip with a dot. */
@Composable
fun BandPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) =
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.18f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(color)
                    .size(8.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }

// ---- outlook rows ----

/** One outlook row: a day, an icon, a label pill and a value. */
class OutlookItem(
    val day: String,
    val code: Int?,
    val label: String,
    val value: String,
    val color: Color,
    val fraction: Float,
)

@Composable
fun OutlookList(
    items: List<OutlookItem>,
    modifier: Modifier = Modifier,
) =
    Column(
        modifier = modifier.padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (entry in items) {
            OutlookRow(entry)
        }
    }

@Composable
private fun OutlookRow(item: OutlookItem) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = item.day,
            modifier = Modifier.width(76.dp),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
        )
        val code = item.code
        if (code == null) {
            Spacer(modifier = Modifier.size(24.dp))
        } else {
            WeatherIcon(code, true, Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            OutlookBar(fraction = item.fraction, color = item.color, track = MaterialTheme.colorScheme.surfaceContainerHighest)
        }
        Text(
            text = item.value,
            modifier = Modifier.width(72.dp).padding(start = 10.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            maxLines = 1,
        )
    }

/** The thin fraction bar under an outlook label. */
@Composable
private fun OutlookBar(fraction: Float, color: Color, track: Color) =
    Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
        val clamped = fraction.coerceIn(0f, 1f)
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(color = track, size = size, cornerRadius = radius)
        if (clamped > 0f) {
            val fillWidth = (size.width * clamped).coerceAtLeast(size.height)
            val fillSize = Size(fillWidth, size.height)
            drawRoundRect(color = color, size = fillSize, cornerRadius = radius)
        }
    }

// ---- stat chips ----

/** A grid of small label/value tiles. */
@Composable
fun StatChips(
    items: List<Triple<String, String, String?>>,
    modifier: Modifier = Modifier,
    perRow: Int = 3,
) =
    // Equal tiles, equal side margins (the user, 2026-12-13): see
    // StatChipsWrap — chunked rows with equal weights, never a
    // FlowRow sizing tiles by their text.
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (row in items.chunked(perRow)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.height(IntrinsicSize.Max),
            ) {
                for (triple in row) {
                    StatChip(
                        label = triple.first, value = triple.second, sub = triple.third,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

@Composable
private fun StatChip(label: String, value: String, sub: String?, modifier: Modifier = Modifier) =
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            sub?.takeIf { it.isNotEmpty() }?.let { detail -> StatChipSub(detail, MaterialTheme.colorScheme) }
        }
    }

/** The small sub-line under a stat chip's value. */
@Composable
private fun StatChipSub(detail: String, scheme: androidx.compose.material3.ColorScheme) {
    Text(
        text = detail,
        style = MaterialTheme.typography.labelSmall,
        color = scheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

// ---- segmented scale ----

/** Where each segment of the scale sits, in pixels, for a given track width. */
private data class SegmentGeometry(val widthPx: Float, val gapPx: Float, val count: Int) {
    val pitch: Float get() = widthPx + gapPx
    fun startX(index: Int): Float = index * pitch
    fun centreX(position: Float): Float = position * pitch + widthPx / 2f
}

private fun segmentLayout(count: Int, totalWidth: Float, gapPx: Float): SegmentGeometry {
    val width = if (count > 0) (totalWidth - gapPx * (count - 1)) / count else 0f
    return SegmentGeometry(widthPx = width, gapPx = gapPx, count = count)
}

/** A translucent colour made solid against [base], for the segments that are not lit. */
private fun Color.blendToward(base: Color): Color {
    val solid = copy(alpha = 1f)
    return lerp(base, solid, alpha)
}

/** A segmented scale (connected segments, rounded ends) with the active level highlighted and springing into place. */
@Composable
fun LevelScale(colors: List<Color>, level: Int, modifier: Modifier = Modifier, labels: List<String>? = null) {
    val scheme = MaterialTheme.colorScheme
    val trackPaint = scheme.surfaceContainerHighest
    val markerPaint = scheme.onSurface
    val marker by animateFloatAsState(
        label = "lvl",
        targetValue = level.coerceAtLeast(0).toFloat(),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    Column(modifier = modifier.padding(horizontal = 18.dp)) {
        LevelScaleCanvas(colors, level, trackPaint, markerPaint, marker)
    }
    LevelScaleLabels(labels, level)
}

/** The segmented bar of a [LevelScale]: rounded segments, with a marker dot on the active level. */
@Composable
private fun LevelScaleCanvas(
    colors: List<Color>,
    level: Int,
    trackPaint: Color,
    markerPaint: Color,
    marker: Float,
) =
    Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
        val geometry = segmentLayout(colors.size, size.width, 3.dp.toPx())
        val barHeight = size.height
        val endRadius = barHeight / 2f
        val joinRadius = 3.dp.toPx()
        for ((index, segmentColor) in colors.withIndex()) {
            val lit = level >= 0 && index <= level
            val paint = if (lit) segmentColor else segmentColor.copy(alpha = 0.28f).blendToward(trackPaint)
            val corner = if (index == 0 || index == colors.lastIndex) endRadius else joinRadius
            drawRoundRect(
                color = paint,
                topLeft = Offset(geometry.startX(index), 0f),
                size = Size(geometry.widthPx, barHeight),
                cornerRadius = CornerRadius(corner),
            )
        }
        if (level >= 0) {
            val centre = Offset(geometry.centreX(marker), barHeight / 2f)
            val active = colors[level.coerceIn(0, colors.lastIndex)]
            drawCircle(color = markerPaint, radius = barHeight * 0.42f, center = centre)
            drawCircle(color = active, radius = barHeight * 0.26f, center = centre)
        }
    }

/** The caption row under a [LevelScale], with the active label emphasised. */
@Composable
private fun LevelScaleLabels(labels: List<String>?, level: Int) {
    if (labels == null) return
    Spacer(modifier = Modifier.height(6.dp))
    LevelLabels(names = labels, active = level)
}

/** The caption row under a [LevelScale], with the active label emphasised. */
@Composable
private fun LevelLabels(names: List<String>, active: Int) =
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        names.forEachIndexed { index, name -> LevelLabel(name, index == active, Modifier.weight(1f)) }
    }

/** One caption under a level scale, bold when it is the active level. */
@Composable
private fun LevelLabel(name: String, isActive: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = name,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

// ---- insight cards ----

/** Section card with an emphasised headline, supporting text and optional extra content. */
@Composable
fun InsightCard(title: String, icon: ImageVector, shape: RoundedPolygon,
    headline: String, body: String,
    modifier: Modifier = Modifier, accent: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) =
    SectionCard(
        title = title,
        icon = icon,
        shape = shape,
        modifier = modifier,
        trailing = trailing,
    ) {
        HeadlineBlock(headline = headline, accent = accent)
        InsightBodyText(body)
        content()
    }

/** The supporting paragraph of an insight card, shown only when there is text. */
@Composable
private fun InsightBodyText(body: String) {
    if (body.isEmpty()) return
    Spacer(modifier = Modifier.height(4.dp))
    Body(text = body, modifier = Modifier.padding(horizontal = 18.dp))
}

/** The headline line of an [InsightCard], with its optional accent dot. */
@Composable
private fun HeadlineBlock(headline: String, accent: Color?) =
    Column(modifier = Modifier.padding(horizontal = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (accent != null) AccentDot(accent)
            Text(style = MaterialTheme.typography.headlineSmallEmphasized, text = headline)
        }
    }

/** The small shape in the accent colour at the start of an insight headline. */
@Composable
private fun AccentDot(accent: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(MaterialShapes.Cookie4Sided.toShape())
            .background(accent),
    )
    Spacer(modifier = Modifier.width(10.dp))
}
