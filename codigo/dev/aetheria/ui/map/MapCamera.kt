package dev.aetheria.ui.map

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlin.math.abs
import kotlinx.coroutines.launch
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.pow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.runtime.Stable
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.positionChanged

const val MAX_ZOOM = 17.0
const val MIN_ZOOM = 2.0

/** The map camera. Its position is the normalised Mercator point at the centre
 * of the viewport; [zoom] is fractional, so tiles are scaled between integer
 * levels. The fields are snapshot state, so anything that reads them during
 * draw or layout is invalidated without a recomposition. */
@Stable class MapCamera(x: Double, y: Double, zoom: Double) {
    internal var animJob: Job? = null

    var height by mutableIntStateOf(0)
        internal set
    var width by mutableIntStateOf(0)
        internal set

    /** Size of one tile on screen at an integer zoom, in px (256 dp). */
    var tileSize = 256f
        internal set

    companion object {
        val Saver: Saver<MapCamera, *> = listSaver(
            save = { camera -> listOf(camera.x, camera.y, camera.zoom) },
            restore = { saved -> MapCamera(saved[0], saved[1], saved[2]) },
        )
    }

    var zoom by mutableDoubleStateOf(zoom.coerceIn(MIN_ZOOM, MAX_ZOOM))
        private set
    var x by mutableDoubleStateOf(x)
        private set
    var y: Double by mutableDoubleStateOf(y)
        private set

    /** World size in px at the current zoom. */
    val worldSize: Double get() = tileSize.toDouble() * 2.0.pow(zoom)

    private val halfWidth: Double get() = width / 2.0
    private val halfHeight: Double get() = height / 2.0

    fun screenX(wx: Double): Float = (Mercator.wrapDelta(wx - x) * worldSize + halfWidth).toFloat()
    fun screenY(wy: Double): Float = ((wy - y) * worldSize + halfHeight).toFloat()
    fun worldX(sx: Float): Double = x + (sx - halfWidth) / worldSize
    fun worldY(sy: Float): Double = y + (sy - halfHeight) / worldSize

    /** Visible bounds in (unwrapped) world units. */
    val left: Double get() = worldX(0f)
    val right: Double get() = worldX(width.toFloat())
    val top: Double get() = worldY(0f)
    val bottom: Double get() = worldY(height.toFloat())

    fun set(wx: Double, wy: Double, wz: Double = zoom) {
        zoom = wz.coerceIn(MIN_ZOOM, MAX_ZOOM)
        x = wx.mod(1.0)
        y = clampY(wy)
    }

    fun panBy(deltaX: Float, deltaY: Float) {
        set(x - deltaX / worldSize, y - deltaY / worldSize)
    }

    /** Changes the zoom while keeping the world point under [anchor] fixed on screen. */
    fun zoomAround(anchor: Offset, newZoom: Double) {
        val (wx, wy) = worldPoint(anchor)
        zoom = newZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        set(wx - (anchor.x - halfWidth) / worldSize, wy - (anchor.y - halfHeight) / worldSize)
    }

    /** Clamps latitude so the map always fills the viewport vertically. */
    private fun clampY(ny: Double): Double {
        val half = height / 2.0 / worldSize
        if (half >= 0.5) return 0.5
        return ny.coerceIn(half, 1 - half)
    }

    private fun stopAnimation() {
        animJob?.cancel()
        animJob = null
    }

    /** Flies to a place; [spec] should be a spatial spring from the motion scheme. */
    fun flyTo(scope: CoroutineScope, lat: Double, lon: Double, targetZoom: Double, spec: AnimationSpec<Float>) {
        val startX = x
        val startY = y
        val startZoom = zoom
        // Take the short way round the antimeridian.
        val destX = startX + Mercator.wrapDelta(Mercator.x(lon) - startX)
        val destY = Mercator.y(lat)
        val move = { progress: Float ->
            val t = progress.toDouble()
            // Interpolate in screen space at the start zoom so long hops don't overshoot.
            set(
                startX + (destX - startX) * t,
                startY + (destY - startY) * t,
                startZoom + (targetZoom - startZoom) * t,
            )
        }
        launchProgress(scope, spec, move)
    }

    fun animateZoomBy(scope: CoroutineScope, anchor: Offset, spec: AnimationSpec<Float>, delta: Double) {
        val start = zoom
        val target = (start + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)
        launchProgress(scope, spec) { progress -> zoomAround(anchor, start + (target - start) * progress) }
    }

    /**
     * Runs [onProgress] with a 0 → 1 progress value driven by [spec], cancelling
     * any animation already in flight. Both camera flights go through here.
     */
    private fun launchProgress(scope: CoroutineScope, spec: AnimationSpec<Float>, onProgress: (Float) -> Unit) {
        stopAnimation()
        val job = scope.launch {
            Animatable(0f).animateTo(1f, spec) { onProgress(value) }
        }
        animJob = job
    }

    private fun worldPoint(anchor: Offset): Pair<Double, Double> =
        worldX(anchor.x) to worldY(anchor.y)
}

/** Mutable state of one drag / pinch gesture: how far it has moved, how many
 * fingers are down, and the virtual pointer position fed to the fling tracker. */
private class DragState(downTime: Long) {
    var pastSlop = false
    var panAcc = Offset.Zero
    var zoomAcc = 1f
    var pointers = 1
    var maxPointers = 1
    var lastUptime = downTime
    var virtual = Offset.Zero
}

/** Pan (with fling), pinch-zoom around the centroid and double-tap zoom, all in
 * one detector so taps and drags never fight each other. One session lives for
 * the whole pointer-input block and remembers the last tap across gestures. */
private class GestureSession(
    private val camera: MapCamera,
    private val scope: CoroutineScope,
    private val zoomSpec: () -> AnimationSpec<Float>,
    private val slop: Float,
    private val doubleTapTimeout: Long,
    private val doubleTapSlop: Float,
) {
    private var lastTapTime = 0L
    private var lastTapPos = Offset.Zero

    suspend fun AwaitPointerEventScope.handle() {
        val down = awaitFirstDown(requireUnconsumed = false)
        camera.animJob?.cancel()
        val tracker = VelocityTracker()
        val state = DragState(down.uptimeMillis)
        tracker.addPosition(down.uptimeMillis, state.virtual)
        var ended = false
        while (!ended) {
            ended = handleEvent(tracker, state)
        }
        finish(down, state, tracker)
    }

    private suspend fun AwaitPointerEventScope.handleEvent(tracker: VelocityTracker, state: DragState): Boolean {
        val event = awaitPointerEvent()
        if (event.changes.any { it.isConsumed }) return true
        val pressed = event.changes.count { it.pressed }
        if (pressed == 0) {
            state.lastUptime = event.changes.first().uptimeMillis
            return true
        }
        trackMotion(event, state, tracker)
        return false
    }

    private fun trackMotion(event: PointerEvent, state: DragState, tracker: VelocityTracker) {
        val pressed = event.changes.count { it.pressed }
        state.maxPointers = max(state.maxPointers, pressed)
        val zoomChange = event.calculateZoom()
        val pan = event.calculatePan()
        if (!state.pastSlop) {
            state.zoomAcc *= zoomChange
            state.panAcc += pan
            val zoomMotion = abs(1 - state.zoomAcc) * event.calculateCentroidSize(useCurrent = false)
            if (zoomMotion > slop || state.panAcc.getDistance() > slop) state.pastSlop = true
        }
        if (state.pastSlop) {
            val centroid = event.calculateCentroid(useCurrent = false)
            if (zoomChange != 1f && centroid != Offset.Unspecified) {
                camera.zoomAround(centroid, camera.zoom + log2(zoomChange.toDouble()))
            }
            if (pan != Offset.Zero) camera.panBy(pan.x, pan.y)
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        }
        if (pressed != state.pointers) {
            // Finger count changed: restart velocity tracking so the centroid jump isn't read as a fling.
            state.pointers = pressed
            tracker.resetTracking()
        }
        state.virtual += pan
        tracker.addPosition(event.changes.first().uptimeMillis, state.virtual)
    }

    private fun finish(down: PointerInputChange, state: DragState, tracker: VelocityTracker): Unit =
        when {
            state.pastSlop -> maybeFling(state, tracker)
            state.maxPointers == 1 -> handleTap(down, state)
            state.maxPointers == 2 -> zoomOutFromCentre()
            else -> {}
        }

    private fun zoomOutFromCentre() {
        // Two-finger tap zooms out, like most map apps.
        camera.animateZoomBy(scope, Offset(camera.width / 2f, camera.height / 2f), zoomSpec(), -1.0)
    }

    private fun maybeFling(state: DragState, tracker: VelocityTracker) {
        if (state.pointers != 1) return
        val velocity = tracker.calculateVelocity().let { Offset(it.x, it.y) }
        if (velocity.getDistance() <= 300f) return
        camera.animJob = scope.launch { decayFling(velocity) }
    }

    private suspend fun decayFling(velocity: Offset) {
        var last = Offset.Zero
        val onDelta: (Offset) -> Unit = { value ->
            val delta = value - last
            last = value
            camera.panBy(delta.x, delta.y)
        }
        Animatable(Offset.Zero, Offset.VectorConverter).animateDecay(velocity, decay) { onDelta(value) }
    }

    private fun handleTap(down: PointerInputChange, state: DragState) {
        val pos = down.position
        val doubleTap = state.lastUptime - lastTapTime < doubleTapTimeout &&
            (pos - lastTapPos).getDistance() < doubleTapSlop
        if (doubleTap) {
            lastTapTime = 0L
            camera.animateZoomBy(scope, pos, zoomSpec(), 1.0)
            return
        }
        lastTapTime = state.lastUptime
        lastTapPos = pos
    }

    private val decay = exponentialDecay<Offset>(frictionMultiplier = 1.6f)
}

fun Modifier.mapGestures(
    cam: MapCamera,
    scope: CoroutineScope,
    zoomSpec: () -> AnimationSpec<Float>,
): Modifier = pointerInput(cam) {
    val session = GestureSession(
        camera = cam,
        scope = scope,
        zoomSpec = zoomSpec,
        slop = viewConfiguration.touchSlop,
        doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis,
        doubleTapSlop = 48.dp.toPx(),
    )
    awaitEachGesture { with(session) { handle() } }
}
