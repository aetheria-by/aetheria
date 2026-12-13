@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.material3.Surface
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.role
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.positionInParent
import androidx.compose.material3.Badge
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.material3.BadgedBox
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.ui.theme.LocalAppColors
import dev.aetheria.ui.effects.LocalWeatherHaptics
import dev.aetheria.ui.effects.touchPhysics

/** Bottom space tab screens reserve so their last items scroll clear of the floating pill. */
val LocalBottomInset = compositionLocalOf { 0.dp }

/** Whether this content is actually on screen: the visible tab, or
 *  the outgoing one until its cross-fade alpha reaches 0 — never a
 *  tab covered by a pushed screen. Infinite animations pause while
 *  it is false — a hidden tab kept its sun/blob spinning forever,
 *  but the fading-out tab no longer freezes mid-cross-fade. */
val LocalContentActive = compositionLocalOf { true }

/** Height of the pill itself, without its outer margin. */
val PillNavHeight: Dp = 60.dp

/** Uniform gap between the white selected capsule and the pill bar's
 *  edge — the same on top, bottom and the side (the user,
 *  2026-12-13: the top gap read thinner than the lateral one). */
val PillNavCapsuleInset: Dp = 4.dp

/** Height of the selected capsule: the bar minus the uniform inset
 *  above and below it (52 dp in the 60 dp bar). */
val PillNavCapsuleHeight: Dp = PillNavHeight - PillNavCapsuleInset * 2

/** Diameter of the search circle beside the pill: exactly 20%
 *  smaller than the bar's height (48 dp against 60 dp, the user
 *  2026-12-13), derived from the bar so the two can never drift
 *  back to the same size. */
val PillSearchDiameter: Dp = PillNavHeight * 0.80f

/** Bottom margin of the floating pill: 26 dp centres it in the bottom reserved zone. */
val PillNavBottomMargin: Dp = 26.dp

/** One destination in the pill: label, icon, selection state, badge count and tap action. */
data class PillNavItem(val label: String, val icon: ImageVector, val selected: Boolean, val badge: Int = 0, val onClick: () -> Unit)

/** Floating pill navigator: a rounded capsule hovering over the content. The selected destination shows its label inside the highlight; the others stay as icons.
 *
 * The highlight is one liquid pill behind the buttons — a small pill
 * inside the big pill bar. It slides between the buttons and stretches
 * like liquid while it travels, then rounds up over the new button
 * around icon + label. It is a true stadium (its width animates, the
 * height stays 52 dp), never a circle stretched flat: scaling a circle
 * sideways makes a flat ellipse, while a stadium keeps round ends.
 * Drag to scrub: dragging a finger across the pill previews the option
 * under it and releasing over an option selects it; releasing outside
 * any option springs the pill back to the current selection. A plain tap
 * still selects as before, and vertical drags still scroll the list
 * underneath (only horizontal drags are consumed here). While the finger
 * moves the pill follows it 1:1, with no animation — the spring only
 * runs on release.
 *
 * The bar is a compact pill that hugs the buttons (it never stretches
 * across the screen — the bar plus the search button beside it are
 * centred on screen as a group), and the pill tracks its button in the
 * bar's coordinates — the row's own offset inside the bar is added, so
 * the pill sits exactly on its button instead of off-centre,
 * overlapping the neighbour and sticking out past it.
 */
@Composable
fun PillNav(destinations: List<PillNavItem>, modifier: Modifier = Modifier) {
    val latestItems by rememberUpdatedState(destinations)
    // Option under the finger while dragging; null when not dragging or
    // outside every button. The highlighted option is the preview while
    // dragging, the real selection otherwise.
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    // Button bounds in the row's coordinates, live as slots
    // collapse/expand; hit testing uses the nearest centre.
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    // Whether a drag is in progress, and the finger's last x in the row's
    // coordinates (decides on release whether an option is selected or
    // the pill springs back to the current selection).
    var dragging by remember { mutableStateOf(false) }
    var lastDragX by remember { mutableStateOf(0f) }
    // The row's left edge inside the bar's box, in the box's coordinates
    // (the row is centred in the bar, so it is not at the box's edge).
    // The indicator is positioned in the box, the button bounds in the
    // row — this offset converts between the two.
    var rowOffsetX by remember { mutableStateOf(0f) }
    // Indicator position/width while the finger drags, as plain
    // snapshot floats read only in the layout/layer phase below:
    // following the finger used to launch a coroutine per move event
    // to snapTo the Animatables, queueing snaps behind each other.
    var dragIndicatorX by remember { mutableFloatStateOf(0f) }
    var dragIndicatorW by remember { mutableFloatStateOf(0f) }
    // Set on release/cancel: the settle spring starts from where the
    // finger left the indicator, not from the old selection.
    var settleFromDrag by remember { mutableStateOf(false) }

    fun indexAt(x: Float): Int? =
        bounds.entries.firstOrNull { (_, rect) -> x in rect.left..rect.right }?.key
            ?: bounds.entries.minByOrNull { (_, rect) -> abs(x - rect.center.x) }?.key

    val selectedIndex = destinations.indexOfFirst { it.selected }.takeIf { it >= 0 } ?: 0
    val previewIndex = dragIndex ?: selectedIndex
    val glass = liquidGlassActive()
    // Frosted: the pill blurs the tab content scrolling under it
    // (which already contains the hero sky/starfield as shown) —
    // never the separately recorded sky layer, which goes stale on
    // tabs where nothing re-records it. Transparent while frosted, or the fill
    // would paint over the blur; the drop shadow moves outside the blur
    // modifier while frosted, or the blur layer would clip it away.
    val frosted = frostedAppliedWithContent(LocalTabBackdrop.current)
    val haptics = LocalWeatherHaptics.current
    // While scrubbing the bar itself shrinks in layout (the user,
    // 2026-12-13): every slot collapses to icon width, icons only,
    // no text — the compact Pinterest geometry. At rest it is the
    // original compact bar: selected slot carries icon + label, the
    // others are icon-only, never spread across the screen.
    val pillModifier = modifier.height(PillNavHeight)
        // Stronger spring than the size-based default (the wide pill
        // only shrank 3.5% and read as dry): a visible 8% give on
        // press, reached fast, and an elastic settle that overshoots
        // ~2% past full size on release. Layer scale only — layout,
        // bar width and the search button beside it never move, and
        // while scrubbing the pill stays held at the pressed scale.
        .touchPhysics(
            CircleShape,
            cancelOnMove = false,
            pressedScale = 0.92f,
            pressDamping = 0.75f,
            pressStiffness = 600f,
            releaseDamping = 0.42f,
            releaseStiffness = 260f,
        )
        .frostedGlassWithContent(CircleShape, frostSurfaceTint(overContent = true), LocalTabBackdrop.current)
        .then(if (frosted) Modifier.shadow(8.dp, CircleShape) else Modifier)

    // The liquid indicator: one circle that slides between the buttons
    // and stretches like liquid while it travels. It carries the
    // selected colour (the buttons themselves are transparent now), and
    // it moves on a layer only — position and width animate without
    // recomposing the buttons, so the slide stays fluid.
    val density = LocalDensity.current
    // Compact original geometry (the user, 2026-12-13, Pinterest
    // reference): only the selected slot is wide (icon + label
    // whole, measured so no label is ever cut), the others are
    // icon-width, destinations close together. The fixed equal
    // slots tried earlier spread the bar across the screen, icons
    // loose in empty space. While scrubbing every slot collapses
    // to icon width and the bar shrinks with it.
    val labelStyle = MaterialTheme.typography.labelLargeEmphasized
    val measurer = rememberTextMeasurer()
    val iconSlotDp = 42.dp
    val dragSlotDp = PillNavCapsuleHeight
    val selectedSlotDp = remember(destinations.map { it.label }, previewIndex, labelStyle) {
        val label = destinations.getOrNull(previewIndex)?.label.orEmpty()
        val w = measurer.measure(label, labelStyle, maxLines = 1).size.width
        // Middle ground inside the white capsule (the user,
        // 2026-12-13): the tight version left icon + label at the
        // limit and the generous one dominated the bar. The slot IS
        // the capsule width — the row's horizontal padding is the
        // same 4 dp inset the capsule has above and below, so the
        // white sits the same distance from the bar's edge on every
        // side. The bar stays compact — the icon-only slots beside
        // it do not change.
        with(density) { maxOf(88.dp, (24.dp + 6.dp + w.toDp() + 30.dp)) }
    }
    val capsulePx = with(density) { selectedSlotDp.toPx() }
    val dragCapsulePx = with(density) { PillNavCapsuleHeight.toPx() }
    val indicatorX = remember { Animatable(0f) }
    val indicatorW = remember { Animatable(0f) }
    // Settle on the target button (tap or release): the pill springs
    // to its centre and grows to its width — a stadium around icon +
    // label, with round ends at every width. The first layout snaps,
    // no slide-in. The button bounds are in the row's coordinates and
    // the indicator lives in the bar's box, so the row's own offset
    // inside the box is added — without it the pill sat off-centre,
    // overlapping the neighbour and sticking out past its button.
    // The effect is keyed on the button INDEX, not on its Rect: while
    // the label expands the Rect changes every frame, and keying on
    // it restarted the spring each time so the pill never settled
    // (it took 0.6–1.6 s to stop moving). With the index key, the
    // spring chases the moving Rect via snapshotFlow and settles as
    // soon as the bounds stop changing.
    LaunchedEffect(previewIndex, dragging, capsulePx) {
        if (dragging) return@LaunchedEffect
        if (settleFromDrag) {
            settleFromDrag = false
            indicatorX.snapTo(dragIndicatorX)
            indicatorW.snapTo(dragIndicatorW)
        }
        snapshotFlow { bounds[previewIndex] ?: bounds[selectedIndex] }
            .collectLatest { rect ->
                val r = rect ?: return@collectLatest
                val centre = r.center.x + rowOffsetX
                if (indicatorW.value == 0f) {
                    indicatorX.snapTo(centre)
                    indicatorW.snapTo(capsulePx)
                } else {
                    launch { indicatorX.animateTo(centre, spring<Float>(dampingRatio = 1f, stiffness = 320f)) }
                    launch { indicatorW.animateTo(capsulePx, spring<Float>(dampingRatio = 1f, stiffness = 700f)) }
                }
            }
    }
    // While the finger drags, the capsule follows it 1:1 (no
    // animation) at its constant width, clamped to the outer slot
    // centres so it never leaves the bar or changes size mid-gesture.
    fun followFinger(x: Float) {
        val centres = bounds.values.map { it.center.x }
        val clamped = if (centres.isEmpty()) x else x.coerceIn(centres.min(), centres.max())
        dragIndicatorX = clamped + rowOffsetX
        // Capsule shrinks to a circle around the icon while scrubbing
        // (no label to carry); eased per move event so it melts down
        // instead of jumping, and springs back to full width on settle.
        dragIndicatorW += (dragCapsulePx - dragIndicatorW) * 0.35f
    }

    Surface(
        shape = CircleShape,
        modifier = pillModifier,
        // Translucent with blur (the user, 2026-12-13): no opacity
        // floor — an 85% floor made the pill an opaque block.
        color = if (frosted) Color.Transparent else if (glass) {
glassSurfaceColor(overContent = true)
        } else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (glass) glassBorderStroke() else null,
        shadowElevation = if (frosted) 0.dp else 8.dp,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 3.dp,
    ) {
        Box {
            if (glass) Box(Modifier.matchParentSize().background(glassSpecularBrush(), CircleShape))
            // The liquid pill, behind the buttons: a stadium whose
            // width animates (its height stays 52 dp), so it keeps
            // round ends at every width — a small pill inside the big
            // pill bar. Its centre is indicatorX and its width
            // indicatorW. The width is applied in the layout phase
            // (Modifier.layout), not in composition: reading the
            // Animatable in Modifier.width recomposed the whole
            // PillNav on every animation frame; reading it in layout
            // only re-lays-out, and the translation stays layer-only,
            // so the slide stays fluid without recomposing the buttons.
            Surface(
                shape = CircleShape,
                // The selected pill does not change colour (the user,
                // final decision): black in the light theme, white in
                // the dark theme — never the weather/wallpaper primary,
                // which made it amber, blue or gold with the sky.
                color = if (LocalAppColors.current.isDark) Color.White else Color.Black,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .height(PillNavCapsuleHeight)
                    .layout { measurable, constraints ->
                        val w = (if (dragging) dragIndicatorW else indicatorW.value).roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                        layout(w, placeable.height) { placeable.place(0, 0) }
                    }
                    .graphicsLayer {
                        translationX = if (dragging) dragIndicatorX - dragIndicatorW / 2f
                        else indicatorX.value - indicatorW.value / 2f
                    },
            ) {}
            // The Row fills the rail vertically so the 52 dp buttons sit
            // centred in the 60 dp rail, and hugs the buttons in width so
            // the search button beside the pill still fits on screen.
            Row(
                Modifier
                    .fillMaxHeight()
                    .padding(horizontal = PillNavCapsuleInset)
                    .onPlaced { val x = it.positionInParent().x; if (rowOffsetX != x) rowOffsetX = x }
                    .then(
                        if (destinations.size > 1) Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { down ->
                                    dragIndicatorW = dragCapsulePx
                                    dragging = true
                                    lastDragX = down.x
                                    indexAt(down.x)?.let { dragIndex = it }
                                    followFinger(down.x)
                                },
                                onDragEnd = {
                                    // Release selects the previewed
                                    // option: releasing in the gap
                                    // between buttons used to cancel
                                    // even though a preview was showing.
                                    // Only a drag that never previewed
                                    // anything springs back.
                                    val target = dragIndex ?: indexAt(lastDragX)
                                    settleFromDrag = true
                                    dragging = false
                                    dragIndex = null
                                    if (target != null) {
                                        haptics?.onSettle()
                                        latestItems.getOrNull(target)?.onClick?.invoke()
                                    }
                                },
                                onDragCancel = {
                                    settleFromDrag = true
                                    dragging = false
                                    dragIndex = null
                                },
                            ) { change, _ ->
                                // 1:1 with the finger: the preview is the
                                // option under the finger, right away, with
                                // no hysteresis — in the gaps between
                                // buttons it stays on the last option. The
                                // liquid circle follows the finger too.
                                lastDragX = change.position.x
                                indexAt(change.position.x)?.let { at ->
                                    if (at != dragIndex) {
                                        dragIndex = at
                                        haptics?.onSelect()
                                    }
                                }
                                followFinger(change.position.x)
                            }
                        } else Modifier,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                destinations.forEachIndexed { index, item ->
                    PillNavButton(
                        item = item,
                        highlighted = index == previewIndex,
                        // Label only on the selected destination at
                        // rest (the user, 2026-12-13): while scrubbing
                        // there is no text, icons only, and the pill
                        // shrinks. On settle the label returns whole.
                        reserveLabel = index == previewIndex && !dragging,
                        dragging = dragging,
                        // Middle selected (the user, 2026-12-13): the
                        // bar grows a little so both neighbours sit
                        // farther from the white capsule — at the ends
                        // only one neighbour is close and it read
                        // fine. Slot widths animate (animateDpAsState
                        // in the button), so the bar widens smoothly
                        // on settle, no jump.
                        slotWidth = if (dragging) dragSlotDp else if (index == previewIndex) selectedSlotDp
                            else if (previewIndex == 1 && destinations.size == 3) iconSlotDp + 8.dp else iconSlotDp,
                        onBounds = { rect -> if (bounds[index] != rect) bounds[index] = rect },
                    )
                }
            }
        } // pill box
    }
} // PillNav

@Composable
private fun PillNavButton(item: PillNavItem, highlighted: Boolean, reserveLabel: Boolean, dragging: Boolean, slotWidth: Dp, onBounds: (Rect) -> Unit) {
    // Slow spring on release or tap; while the finger drags the icon
    // colour snaps instantly so it follows the finger 1:1. The button
    // itself is transparent — the capsule behind it carries the
    // selected colour. The label stays on the previewed destination
    // during the gesture too, inside its fixed equal slot.
    val haptics = LocalWeatherHaptics.current
    val spatial = spring<IntSize>(dampingRatio = 0.75f, stiffness = 220f)
    val slowColor = tween<Color>(durationMillis = 300)
    val snapColor = snap<Color>()
    val fg by animateColorAsState(
        // On the selected pill: white on the black pill (light theme),
        // black on the white pill (dark theme) — the inverse of the
        // pill colour above, not onPrimary, which followed the old
        // weather/wallpaper primary.
        if (highlighted) (if (LocalAppColors.current.isDark) Color.Black else Color.White) else MaterialTheme.colorScheme.onSurfaceVariant,
        if (dragging) snapColor else slowColor, label = "pillFg",
    )
    // Sem ripple nem contorno ao apertar: a cápsula que desliza é o
    // feedback inteiro, como na barra nativa. O Surface(onClick) desta
    // versão do Material3 não aceita indication e desenhava o ripple
    // por omissão sobre a cápsula a cada toque — por isso o botão é
    // uma Box transparente com clickable sem indicação, e a cor do
    // conteúdo vai por LocalContentColor, como o Surface fazia.
    val animatedSlot by animateDpAsState(
        slotWidth, spring(dampingRatio = 1f, stiffness = 380f), label = "pillSlot",
    )
    Box(
        modifier = Modifier
            .width(animatedSlot)
            .height(PillNavCapsuleHeight)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptics?.onSelect()
                    item.onClick()
                },
            )
            .onGloballyPositioned { coords ->
                onBounds(Rect(coords.positionInParent(), Size(coords.size.width.toFloat(), coords.size.height.toFloat())))
            }
            .semantics {
                role = Role.Tab
                selected = item.selected
            },
        contentAlignment = Alignment.Center,
    ) {
      CompositionLocalProvider(LocalContentColor provides fg) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PillNavIcon(item)
            }
            // No width animation on the label (2026-12-13, the user:
            // "Umbr" cut): expand/shrink clipped the text mid-flight
            // and the capsule lagged behind it. Layout is instant —
            // label whole or absent — only alpha fades, delayed on
            // settle until the capsule is back to full width.
            if (reserveLabel) {
                val labelAlpha by animateFloatAsState(
                    1f, tween(durationMillis = 120), label = "pillLabelAlpha",
                )
                Box(Modifier.graphicsLayer { alpha = labelAlpha }) { PillNavLabel(item) }
            }
        } // button row
      }
    }
} // PillNavButton

/** The button's icon, with its badge when there is one. */
@Composable
private fun PillNavIcon(item: PillNavItem) {
    if (item.badge > 0) {
        BadgedBox(badge = { Badge { Text(item.badge.toString()) } }) {
            Icon(item.icon, item.label, Modifier.size(24.dp))
        }
    } else {
        Icon(item.icon, item.label, Modifier.size(24.dp))
    }
} // PillNavIcon

/** The selected button's label, revealed beside the icon, inside the pill. */
@Composable
private fun PillNavLabel(item: PillNavItem) {
    Row {
        Spacer(Modifier.width(6.dp))
        Text(item.label, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1, softWrap = false)
    }
}
