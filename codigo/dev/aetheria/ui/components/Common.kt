@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.components
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material3.ToggleButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.core.LinearEasing
import androidx.compose.material3.ToggleButtonDefaults
import dev.aetheria.data.CardStyle
import dev.aetheria.data.GlassMode
import androidx.compose.material3.toShape
import dev.aetheria.data.Sky
import androidx.compose.runtime.Composable
import dev.aetheria.ui.theme.LocalAppColors
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.foundation.layout.Column
import androidx.graphics.shapes.Morph
import androidx.compose.foundation.layout.ColumnScope
import androidx.graphics.shapes.toPath
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.role
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Surface
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material3.Text

// -- top circular buttons ----------------------------------------------------

/** The one size for every back button and equivalent top circular
 * button (three dots, settings gear) in the whole app — no
 * exceptions (2026-12-13, the user). */
val TopCircleButtonSize: Dp = 40.dp

/** The one icon size inside [TopCircleButtonSize]. */
val TopCircleIconSize: Dp = 22.dp

// -- colour helpers -----------------------------------------------------------

/** Temperature (°C) → colour ramp used by range bars. */
private val TEMP_STOPS = doubleArrayOf(-15.0, 0.0, 10.0, 20.0, 30.0, 40.0)
private val TEMP_COLORS = listOf(
    Color(0xFF9C7CFF), Color(0xFF4A9EFF), Color(0xFF35C7B0),
    Color(0xFFFFC94D), Color(0xFFFF8A3D), Color(0xFFE5484D),
)

fun tempColor(c: Double): Color {
    val temps = TEMP_STOPS
    val colors = TEMP_COLORS
    if (c.isNaN()) return colors[2]
    if (c <= temps.first()) return colors.first()
    if (c >= temps.last()) return colors.last()
    val upper = temps.indexOfFirst { it > c }
    val fraction = ((c - temps[upper - 1]) / (temps[upper] - temps[upper - 1])).toFloat()
    return androidx.compose.ui.graphics.lerp(colors[upper - 1], colors[upper], fraction)
}

/** Hero container colours, tinted by the current conditions. */
@Composable
fun heroColors(sky: Sky, isDay: Boolean): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return if (!isDay) scheme.secondaryContainer to scheme.onSecondaryContainer
    else if (sky == Sky.CLEAR || sky == Sky.PARTLY) scheme.tertiaryContainer to scheme.onTertiaryContainer
    else scheme.primaryContainer to scheme.onPrimaryContainer
}

// -- glass-aware surfaces -----------------------------------------------------

/**
 * Container colour for cards, honouring the "Card style" setting.
 * With liquid glass on, cards become the glass surface instead; off,
 * exactly as before. Cards sit on the plain screen background, so on
 * OLED the glass fill is transparent (pure black, pixels off) and the
 * card reads only through its edge light + specular sheen.
 * In STANDARD mode the fill follows the translucency slider (13.8.114,
 *  M5 2026-12-10): 0.5 keeps the fill as before, 1 fades it out — on
 *  every screen, like the glass fill.
 */
@Composable
fun cardColor(): Color {
    if (liquidGlassActive()) return glassSurfaceColor(overContent = false)
    if (LocalGlassMode.current == GlassMode.STANDARD) return MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 1f)
    if (LocalAppColors.current.cardStyle != CardStyle.FILLED) return Color.Transparent
    return filledCardFill()
}

/** The colour actually visible behind card content (used for "cut-out" rings on dots). */
@Composable
fun cardBackdrop(): Color {
    if (liquidGlassActive()) return glassSurfaceColor(overContent = false)
    if (LocalGlassMode.current == GlassMode.STANDARD) return MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 1f)
    if (LocalAppColors.current.cardStyle != CardStyle.FILLED) return MaterialTheme.colorScheme.background
    return filledCardFill()
}

/** The filled card surface, with the STANDARD-mode fill opacity from the slider (13.8.114). */
@Composable
private fun filledCardFill(): Color =
    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = LocalGlassAlphaScale.current.coerceIn(0f, 1f))

/** The card border: glass edge when on, outline when the style says so, none otherwise. */
@Composable
fun cardBorder(): BorderStroke? =
    if (liquidGlassActive()) glassBorderStroke()
    else if (LocalGlassMode.current == GlassMode.STANDARD) null
    else if (LocalAppColors.current.cardStyle == CardStyle.OUTLINED) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    else null

/**
 * The hero pills' border: the same edge as the cards, only weaker and
 * thinner (half the width, just over half the strength) so the pills
 * stay quiet next to the expressive cards without losing the outline.
 */
@Composable
fun pillBorder(): BorderStroke? =
    if (liquidGlassActive()) glassBorderStroke(width = 0.5.dp, alphaScale = 0.55f)
    else if (LocalGlassMode.current == GlassMode.STANDARD) null
    else if (LocalAppColors.current.cardStyle == CardStyle.OUTLINED)
        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    else null

/** Glass-or-fallback surface: with liquid glass on, the translucent glass surface; off, exactly [fallback]. */
@Composable
fun glassOr(fallback: Color, overContent: Boolean = true): Color =
    if (liquidGlassActive()) glassSurfaceColor(overContent) else fallback

/**
 * Selected-state surface: like [glassOr], but the selected hue
 * survives the glass. Plain glassOr turns selected and unselected
 * chips/buttons into the same neutral glass surface, so the
 * selection vanished (day chip, Events tabs, place rows). With glass
 * on, [fallback] keeps its colour at the glass alpha the connected
 * choice's selected button already uses (0.55, 0.35 on OLED, scaled
 * by the translucency level); off, exactly [fallback].
 */
@Composable
fun glassTintedOr(fallback: Color): Color {
    if (!liquidGlassActive()) return fallback
    val alpha = ((if (LocalAppColors.current.oled) 0.35f else 0.55f) *
        LocalGlassAlphaScale.current).coerceIn(0f, 1f)
    return fallback.copy(alpha = alpha)
}

/** Glass-or-fallback border: the glass edge when on, [fallback] when off. */
@Composable
fun glassBorderOr(fallback: BorderStroke?): BorderStroke? =
    if (liquidGlassActive()) glassBorderStroke() else fallback

/** Glass border as a plain colour, for components that take a border colour instead of a [BorderStroke]. */
@Composable
fun glassBorderColor(fallback: Color): Color =
    if (liquidGlassActive()) Color.White.copy(alpha = glassEdgeAlpha()) else fallback

/**
 * Content colour for a filled glass button: with liquid glass on in the
 * LIGHT theme the glass fill is light, so the usual white content would
 * read white-on-white — black instead. In the dark theme the glass stays
 * dark, so the white content stays; with glass off, exactly [fallback].
 */
@Composable
fun glassOnLightContentColor(fallback: Color): Color =
    if (liquidGlassActive() && !LocalAppColors.current.isDark) Color.Black else fallback

/**
 * Content colour for a button whose container turns to glass: with glass
 * on, the container is the glass surface — dark in the dark theme, light
 * in the light theme — so the content must follow the surface, not the
 * original container colour. With glass off, exactly [fallback].
 */
@Composable
fun glassContentColor(fallback: Color): Color =
    if (liquidGlassActive()) MaterialTheme.colorScheme.onSurface else fallback

// -- shared widgets -----------------------------------------------------------

/** An icon centred inside one of the M3 Expressive shapes. */
@Composable
fun ShapeBadge(icon: ImageVector, shape: RoundedPolygon,
    modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 36.dp,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) =
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size).clip(shape.toShape()).background(container),
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(size * 0.5f), tint = content)
    }

/**
 * A card surface that follows the card-style setting. With liquid glass
 * on, a faint specular sheen is drawn UNDER the content (never over
 * text); plain content when off. Frosted (13.8.114): the card draws the
 * recorded sky blurred behind it, so its colour is transparent while
 * frosted — a fill would paint over the blur. Where there is no sky
 * behind the card the frosted branch does not apply and the card keeps
 * its translucent fill.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier, shape: Shape? = null,
    onClick: (() -> Unit)? = null,
    // Cor explícita (opcional): quando dada, usa-a em vez da cor calculada
    // pelo modo Visual. Serve para superfícies que precisam de um meio-termo
    // fixo entre translúcido e legível (ex.: o diálogo de atualização, que
    // fica sobre texto e não pode ser transparente demais).
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val rounding = LocalCardRounding.current.radiusDp.dp
    val defaultShape = remember(rounding) { continuousCardShape(rounding) }
    val cardShape = shape ?: defaultShape
    val inner: @Composable () -> Unit = { GlassSheenBox(cardShape, content) }
    val frosted = frostedApplied()
    // An explicit, near-opaque colour (the update dialog's 95% veil)
    // would paint over the blurred backdrop almost entirely: drawing
    // the blur under it is a wasted GPU pass nobody can see.
    // touchPhysics OUTSIDE frostedGlass, as on the pill: with the
    // blur outside, the press shrink scaled only the content while
    // the blurred backdrop stayed put, and the finger light was
    // drawn under the backdrop pass (halo blurred away).
    val frostTail = if (color != null && color.alpha >= 0.9f) Modifier
    else Modifier.frostedGlass(cardShape, frostSurfaceTint(overContent = false))
    val surfaceColor = color ?: if (frosted) Color.Transparent else cardColor()
    if (onClick == null) {
        Surface(modifier = modifier.then(frostTail), shape = cardShape, color = surfaceColor, border = cardBorder(), content = inner)
        return
    }
    val pressModifier = modifier.touchPhysics(cardShape).then(frostTail)
    Surface(onClick = onClick, modifier = pressModifier, shape = cardShape, color = surfaceColor, border = cardBorder(), content = inner)
}

/** A box that draws the faint specular sheen under card content when liquid glass is on
 *  (plain content otherwise); shared by [AppCard] and the settings rows. */
@Composable
fun GlassSheenBox(shape: Shape, content: @Composable () -> Unit) {
    if (!liquidGlassActive()) {
        content()
        return
    }
    Box {
        Box(Modifier.matchParentSize().background(glassSpecularBrush(), shape))
        content()
    }
}

/** Morphs between M3 Expressive shapes while slowly rotating: holds each shape, then springs into the next. */
@Composable
fun MorphingBlob(
    shapes: List<RoundedPolygon>, color: Color,
    modifier: Modifier = Modifier, holdMs: Int = 2600, morphMs: Int = 900,
) {
    val morphs = remember(shapes) {
        shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) }
    }
    val path = remember { android.graphics.Path() }
    val step = holdMs + morphMs
    // Animatables, not an infinite transition: while the tab is
    // hidden/covered the morph pauses and resumes where it was,
    // instead of running (and redrawing) unseen forever. Read in
    // the draw phase below: delegating here recomposed the blob on
    // every animation frame for no reason.
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    val rotation = remember { androidx.compose.animation.core.Animatable(0f) }
    val active = LocalContentActive.current
    androidx.compose.runtime.LaunchedEffect(active, shapes.size, step) {
        if (!active) return@LaunchedEffect
        launch {
            while (true) {
                val total = shapes.size.toFloat()
                val remaining = total - progress.value
                progress.animateTo(total, tween((step * shapes.size * remaining / total).toInt().coerceAtLeast(1), easing = LinearEasing))
                progress.snapTo(0f)
            }
        }
        while (true) {
            val remaining = 360f - rotation.value
            rotation.animateTo(360f, tween((60_000 * remaining / 360f).toInt().coerceAtLeast(1), easing = LinearEasing))
            rotation.snapTo(0f)
        }
    }
    BlobCanvas(modifier, morphs, path, progress, rotation, shapes, step, holdMs, morphMs, color)
}

/** The canvas of a morphing blob: current shape, rotated and scaled to fit. */
@Composable
private fun BlobCanvas(
    modifier: Modifier,
    morphs: List<Morph>,
    path: android.graphics.Path,
    progress: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    rotation: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    shapes: List<RoundedPolygon>,
    step: Int,
    holdMs: Int,
    morphMs: Int,
    color: Color,
) =
    Canvas(modifier) {
        val p = progress.value
        val index = p.toInt().coerceIn(0, shapes.lastIndex)
        val local = ((p - index) * step - holdMs) / morphMs
        val eased = FastOutSlowInEasing.transform(local.coerceIn(0f, 1f))
        path.rewind()
        morphs[index].toPath(eased, path)
        val composed = path.asComposePath()
        val s = size.minDimension
        rotate(rotation.value, pivot = center) {
            drawScaledBlob(composed, color, s)
        }
    }

/** One blob path, scaled to the canvas. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawScaledBlob(
    path: androidx.compose.ui.graphics.Path,
    color: Color,
    s: Float,
) =
    scale(s, s, pivot = Offset.Zero) {
        drawPath(path, color)
    }

/** A titled card: icon badge + title row, then the content. */
@Composable
fun SectionCard(
    title: String, icon: ImageVector, shape: RoundedPolygon,
    modifier: Modifier = Modifier, badgeSize: androidx.compose.ui.unit.Dp = 32.dp,
    trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) =
    AppCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 18.dp)) {
            SectionCardHeader(title, icon, shape, badgeSize, trailing)
            Spacer(Modifier.padding(top = 12.dp))
            SectionCardBody(content)
        }
    }

/** The title row of a section card: badge, title and optional trailing content. */
@Composable
private fun SectionCardHeader(
    title: String, icon: ImageVector, shape: RoundedPolygon,
    badgeSize: androidx.compose.ui.unit.Dp, trailing: (@Composable () -> Unit)?,
) =
    Row(
        Modifier.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeBadge(icon, shape, size = badgeSize)
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }

/** The content of a section card, invoked inside its column. */
@Composable
private fun ColumnScope.SectionCardBody(content: @Composable ColumnScope.() -> Unit) {
    content()
}

/** A connected button group (M3 Expressive) for a single choice. */
@Composable
fun <T> ConnectedChoice(
    options: List<T>, selected: T,
    label: (T) -> String, onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        // Widths proportional to the label, so a long word
        // (Translúcido) keeps its letter size instead of shrinking
        // to fit an equal share. Padrão stays last, on the right.
        options.forEachIndexed { index, option -> ChoiceButton(index, option, options, selected, label, onSelect, Modifier.weight(label(option).length.coerceAtLeast(4).toFloat())) }
    }

/** The button shapes for one position of a connected button group. */
@Composable
private fun <T> choiceShapes(index: Int, options: List<T>) = when (index) {
    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
}

private fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

private fun readableOn(background: Color, candidateA: Color, candidateB: Color): Color =
    if (contrastRatio(candidateA, background) >= contrastRatio(candidateB, background)) candidateA else candidateB

private val ChoiceButtonPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)

/** One toggle button of a connected choice group. */
@Composable
private fun <T> ChoiceButton(
    index: Int, option: T, options: List<T>,
    selected: T, label: (T) -> String, onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = liquidGlassActive()
    val container = glassOr(scheme.surfaceContainerHighest, overContent = false)
    // With glass on the buttons turn to glass too: the
    // unselected one gets the glass surface, the selected one
    // a translucent secondaryContainer so the two states stay
    // distinguishable by colour. Off, exactly as before.
    val checkedContainer = if (glass) {
        // The selected button follows the translucency slider
        // like the unselected one (glassOr → glassSurfaceColor):
        // with a fixed 0.55/0.35 it stayed half-solid at level
        // 1 (unselected fully see-through) and half-faded at
        // level 0 (unselected solid). 0.5 keeps it exactly as
        // before (scale 1).
        scheme.secondaryContainer.copy(
            alpha = ((if (LocalAppColors.current.oled) 0.35f else 0.55f) *
                LocalGlassAlphaScale.current).coerceIn(0f, 1f),
        )
    } else scheme.secondaryContainer
    val card = if (frostedApplied()) frostSurfaceTint(overContent = false) else cardColor()
    val backdrop = card.compositeOver(scheme.background)
    var checkedFill = checkedContainer
    while (checkedFill.alpha in 0.01f..0.98f &&
        maxOf(
            contrastRatio(scheme.onSurface, checkedFill.compositeOver(backdrop)),
            contrastRatio(scheme.inverseOnSurface, checkedFill.compositeOver(backdrop)),
        ) < 4.5f
    ) {
        checkedFill = checkedFill.copy(alpha = checkedFill.alpha * 0.8f)
    }
    val content = if (glass) {
        readableOn(container.compositeOver(backdrop), scheme.onSurface, scheme.inverseOnSurface)
    } else scheme.onSurfaceVariant
    val checkedContent = if (checkedFill.alpha >= 0.99f) {
        scheme.onSecondaryContainer
    } else {
        readableOn(checkedFill.compositeOver(backdrop), scheme.onSurface, scheme.inverseOnSurface)
    }
    val colors = ToggleButtonDefaults.colors(
        containerColor = container,
        contentColor = content,
        checkedContainerColor = checkedFill,
        checkedContentColor = checkedContent,
    )
    ToggleButton(
        checked = option == selected,
        onCheckedChange = { onSelect(option) },
        modifier = modifier.touchPhysics().semantics { role = Role.RadioButton },
        shapes = choiceShapes(index, options),
        colors = colors,
        contentPadding = ChoiceButtonPadding,
    ) {
        ChoiceLabel(label(option), MaterialTheme.typography.labelLarge)
    }
}

/** The label of a connected choice button; wide fonts shrink to fit instead of cutting off. */
@Composable
private fun ChoiceLabel(text: String, style: androidx.compose.ui.text.TextStyle) {
    Text(
        text,
        maxLines = 1,
        style = style,
        softWrap = false,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
            minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp,
        ),
    )
}
