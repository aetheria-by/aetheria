package dev.aetheria.ui.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Animator duration scale, read once per process: every touchable
// control used to query Settings.Global on its first composition
// (150+ instances). The value only changes from developer options,
// which restarts the process in practice.
@Volatile private var cachedAnimatorScale: Float? = null
private val animatorScaleLock = Any()

private fun animatorScale(context: android.content.Context): Float =
    cachedAnimatorScale ?: synchronized(animatorScaleLock) {
        cachedAnimatorScale ?: android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ).also { cachedAnimatorScale = it }
    }

// Default glow outline when the caller passes no shape: the glow is
// clipped to the control (it used to spill past every no-shape
// control onto its neighbours), with the corner radius capped so a
// tall card is not clipped into a stadium. Only the glow is clipped,
// never the content, so a radius that differs from the surface's own
// cannot cut the surface itself.
private val DefaultGlowShape = object : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): Outline {
        val cap = with(density) { 36.dp.toPx() }
        val r = minOf(size.width, size.height) / 2f
        val radius = minOf(r, cap)
        return Outline.Rounded(
            androidx.compose.ui.geometry.RoundRect(
                Rect(0f, 0f, size.width, size.height),
                androidx.compose.ui.geometry.CornerRadius(radius, radius),
            ),
        )
    }
}

/** Plain (non-snapshot) press bookkeeping: width is only read inside the pointer loop. */
private class TouchState { var widthPx: Int = 0 }

/**
 * Touch physics for the floating glass controls (2026-12-13,
 * decision after the Iris/Mochi study): the control shrinks while held
 * — more for small controls, less for wide ones — and springs back
 * with a slight overshoot on release, while a soft light follows the
 * finger inside the glass. Written from scratch from the study's
 * recorded behaviour; no third-party code.
 *
 * Scope (2026-12-13, the decision after testing): every touchable
 * control — chrome, buttons, hero pills, tappable cards, switches,
 * sliders, segmented choices and settings rows. The pointer is only
 * observed in the initial pass and never consumed, so taps, drags and
 * scrolls keep working exactly as before — the tab still changes only
 * on release. Moving the finger past a small slop springs the control
 * back while the list scrolls under it, unless [cancelOnMove] is off
 * (the navigation pill scrub and sliders, where the drag IS the
 * interaction and the control stays held). Once past the slop the
 * press stays cancelled until the finger lifts — sliding back inside
 * the slop does not shrink the control again mid-scroll.
 *
 * [shrink] off keeps only the finger light, at full size: a slider's
 * thumb must stay exactly under the finger, and scaling the track
 * around its centre would move the thumb away from the touch point.
 *
 * [pressedScale] overrides the size-based shrink, and the press /
 * release spring parameters tune how fast the control gives and how
 * elastically it settles. The navigation pill and its search button
 * pass stronger values: at the defaults the wide pill only shrank
 * 3.5% and barely overshot on release, which read as dry. The scale
 * is a graphics layer, so a stronger spring never changes layout —
 * the bar's width and the search button's position stay put while
 * scrubbing between tabs.
 */
@Composable
fun Modifier.touchPhysics(
    shape: Shape? = null,
    enabled: Boolean = true,
    cancelOnMove: Boolean = true,
    shrink: Boolean = true,
    pressedScale: Float? = null,
    pressDamping: Float = 0.8f,
    pressStiffness: Float = 420f,
    releaseDamping: Float = 0.55f,
    releaseStiffness: Float = 300f,
): Modifier {
    // Reduce motion: with the system animator scale at 0 the control
    // stays still — no shrink, no glow, function unchanged. All
    // remembers run before the early return, so toggling [enabled]
    // cannot change the slot table.
    val context = androidx.compose.ui.platform.LocalContext.current
    val animatorScale = remember { animatorScale(context) }
    val shrinkScale = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(0f) }
    val state = remember { TouchState() }
    // Finger position, read only in the draw phase below, so moving
    // the finger invalidates the drawing, not the composition.
    var finger by remember { mutableStateOf<Offset?>(null) }
    val density = LocalDensity.current
    val pointerScope = androidx.compose.runtime.rememberCoroutineScope()
    if (!enabled || animatorScale == 0f) return this
    val glowRadiusPx = with(density) { 70.dp.toPx() }
    // One brush for the finger light, centred on the origin and
    // translated to the finger at draw time (the alpha rides on
    // drawCircle), instead of a fresh radial gradient per draw.
    val glowBrush = remember(glowRadiusPx) {
        Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.135f),
                Color.White.copy(alpha = 0.05f),
                Color.Transparent,
            ),
            center = Offset.Zero,
            radius = glowRadiusPx,
        )
    }
    val slopPx = with(density) { 18.dp.toPx() }
    return this
        .onSizeChanged { if (state.widthPx != it.width) state.widthPx = it.width }
        .pointerInput(cancelOnMove, shrink, pressedScale, pressDamping, pressStiffness, releaseDamping, releaseStiffness) {
            // Gesture bookkeeping lives in the pointer loop, not in
            // snapshot state: nothing outside the loop reads it, and
            // the press animations are launched from here — reading a
            // `pressed` state as a LaunchedEffect key recomposed the
            // host control on every press/release, and the effect also
            // ran (two coroutines) on entry for every instance.
            var downAt: Offset? = null
            var cancelled = false
            var pressed = false
            fun setPressed(nowPressed: Boolean) {
                if (pressed == nowPressed) return
                pressed = nowPressed
                if (nowPressed) {
                    if (shrink) {
                        // Shrink by size: a 48 dp button gives visibly,
                        // the wide pill only a little — the same
                        // absolute give would read as jelly on the pill
                        // and as nothing on the button.
                        val widthDp = with(density) { state.widthPx.toDp().value }
                        val targetScale = pressedScale ?: when {
                            widthDp <= 56f -> 0.90f
                            widthDp >= 240f -> 0.965f
                            else -> 0.90f + (widthDp - 56f) / (240f - 56f) * 0.065f
                        }
                        pointerScope.launch { shrinkScale.animateTo(targetScale, spring(dampingRatio = pressDamping, stiffness = pressStiffness)) }
                    }
                    pointerScope.launch { glowAlpha.animateTo(1f, tween(durationMillis = 160)) }
                } else {
                    if (shrink) {
                        pointerScope.launch { shrinkScale.animateTo(1f, spring(dampingRatio = releaseDamping, stiffness = releaseStiffness)) }
                    }
                    pointerScope.launch { glowAlpha.animateTo(0f, tween(durationMillis = 260)) }
                }
            }
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val down = event.changes.firstOrNull { it.pressed }
                    if (down == null) {
                        setPressed(false)
                        downAt = null
                        cancelled = false
                    } else {
                        if (downAt == null) {
                            downAt = down.position
                            cancelled = false
                        }
                        // Past the slop the gesture is a scroll (or a
                        // drag elsewhere): spring back and stay back
                        // until the finger lifts (latched — returning
                        // inside the slop does not press again).
                        if (cancelOnMove && (down.position - (downAt ?: down.position)).getDistance() > slopPx) {
                            cancelled = true
                        }
                        val nowPressed = !cancelled
                        // The light follows the finger only while
                        // pressed; once cancelled it fades where it
                        // was instead of chasing the scroll.
                        if (nowPressed && finger != down.position) finger = down.position
                        setPressed(nowPressed)
                    }
                }
            }
        }
        .then(
            if (shrink) {
                Modifier.graphicsLayer {
                    scaleX = shrinkScale.value
                    scaleY = shrinkScale.value
                }
            } else {
                Modifier
            },
        )
        .drawWithContent {
            drawContent()
            val centre = finger ?: return@drawWithContent
            val alpha = glowAlpha.value
            if (alpha <= 0.01f) return@drawWithContent
            // Smaller light on small controls: the 70 dp radius that
            // reads right on the wide pill flooded a 48 dp button.
            // The pill (240 dp+) keeps the full approved radius.
            val widthDp = size.width / density.density
            val radiusDp = (widthDp * 0.45f).coerceIn(32f, 70f)
            val radiusPx = radiusDp * density.density
            // Clip the glow to the control's shape (the caller's, or
            // the default outline) — unclipped, it spilled onto the
            // neighbours of every no-shape control.
            val outline = (shape ?: DefaultGlowShape).createOutline(size, layoutDirection, this)
            val clip = when (outline) {
                is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
                is Outline.Generic -> outline.path
                is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
            }
            clipPath(clip) {
                translate(centre.x, centre.y) {
                    // The brush is built for the 70 dp radius; scale
                    // the drawing so the gradient ends at the actual
                    // radius instead of being cut off mid-fade.
                    val k = radiusPx / glowRadiusPx
                    scale(k, k, pivot = Offset.Zero) {
                        drawCircle(
                            brush = glowBrush,
                            radius = glowRadiusPx,
                            center = Offset.Zero,
                            alpha = alpha,
                        )
                    }
                }
            }
        }
}
