package dev.aetheria.ui.effects

import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalContext
import dev.aetheria.data.Prefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

/**
 * Occasional sky animations (the user, 2026-12-13): every so often a
 * visible constellation draws its stick-figure lines progressively
 * and fades, and rarer still a meteor streaks across. Shared by the
 * sky chart and the AR view; each interprets [figureKey] and
 * [meteorSeed] in its own coordinates.
 *
 * Cost discipline: between events nothing runs and nothing redraws —
 * the loop sleeps until the next event. During an event only
 * [figureProgress]/[meteorProgress] change, read in the draw phase,
 * so composition never reruns per frame. Respects the animations
 * setting and pause-on-battery-saver.
 */
internal class SkyFigureSlot {
    // Stable constellation identity (nameRes), never an index into
    // the current model's figure list: that list only holds the
    // figures inside the viewport, so indices shift on every pan
    // and a running animation jumped to whatever constellation
    // landed on its index — finished figures "reappeared" just by
    // rotating the chart . The rhythm is purely
    // temporal: an event runs its 7.5 s whatever the gesture does,
    // and when it ends it ends.
    var key by mutableIntStateOf(-1)
    var lastKey = -1
    var progress by mutableFloatStateOf(0f)
    val alpha: Float
        get() = when {
            key < 0 -> 0f
            progress < 0.08f -> (progress / 0.08f).coerceIn(0f, 1f)
            progress < 0.86f -> 1f
            else -> (1f - (progress - 0.86f) / 0.14f).coerceIn(0f, 1f)
        }
    val drawn: Float
        get() = (progress / 0.45f).coerceIn(0f, 1f)
}

internal class SkyAnimationState {
    // Several figures animate in parallel, staggered : a generous middle ground — frequent, never a
    // queue, never the whole sky at once.
    val figures: List<SkyFigureSlot> = List(6) { SkyFigureSlot() }
    var meteorSeed by mutableIntStateOf(0)
    var meteorProgress by mutableFloatStateOf(-1f)
    val meteorAlpha: Float
        get() = if (meteorProgress < 0f) 0f else sin(meteorProgress * Math.PI).toFloat().coerceIn(0f, 1f)
}

private const val FIGURE_DURATION_MS = 7500L
private const val METEOR_DURATION_MS = 1000L

/**
 * Runs the occasional-animation loop while composed. [pickFigure]
 * returns a key for a currently visible constellation (or -1 for
 * none); it is called only when an event starts.
 */
@Composable
internal fun rememberSkyAnimations(pickFigure: () -> Int): SkyAnimationState {
    val state = remember { SkyAnimationState() }
    val context = LocalContext.current
    val latestPick by rememberUpdatedState(pickFigure)
    LaunchedEffect(Unit) {
        val random = Random(System.nanoTime())
        // One independent channel per slot: Orion never waits for
        // Cão Maior. Staggered starts, short rests, long bright
        // draw + hold (7.5 s) before fading.
        state.figures.forEachIndexed { index, slot ->
            launch {
                delay(800L + index * 900L + random.nextLong(0L, 700L))
                while (true) {
                    if (!skyAnimationsAllowed(context)) {
                        delay(5_000L)
                        continue
                    }
                    var key = latestPick()
                    var tries = 0
                    // Never the same figure twice in a row on this
                    // channel, and never one another channel is
                    // already drawing: ended is ended.
                    while (key >= 0 && (key == slot.lastKey || state.figures.any { it !== slot && it.key == key }) && tries < 6) {
                        key = latestPick()
                        tries++
                    }
                    if (key >= 0 && key != slot.lastKey && state.figures.none { it !== slot && it.key == key }) {
                        slot.key = key
                        slot.lastKey = key
                        animateProgress(FIGURE_DURATION_MS) { slot.progress = it }
                        slot.key = -1
                        slot.progress = 0f
                    }
                    delay(random.nextLong(800L, 2_800L))
                }
            }
        }
        launch {
            while (true) {
                delay(random.nextLong(14_000L, 28_000L))
                if (!skyAnimationsAllowed(context)) continue
                state.meteorSeed = random.nextInt()
                animateProgress(METEOR_DURATION_MS) { state.meteorProgress = it }
                state.meteorProgress = -1f
            }
        }
    }
    return state
}

private suspend fun animateProgress(durationMs: Long, set: (Float) -> Unit) {
    var startFrame = -1L
    while (true) {
        val frame = withFrameMillis { it }
        if (startFrame < 0L) startFrame = frame
        val p = (frame - startFrame).toFloat() / durationMs
        if (p >= 1f) {
            set(1f)
            return
        }
        set(p)
    }
}

private fun skyAnimationsAllowed(context: Context): Boolean {
    val settings = Prefs(context).settings.value
    if (!settings.animations) return false
    if (settings.pauseOnBatterySaver) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm?.isPowerSaveMode == true) return false
    }
    // No animator-duration-scale gate: zeroing the system scales
    // for speed (a common tweak) silently killed this content
    // animation too. The app's own animations toggle and the
    // battery-saver pause above remain the switches.
    return true
}
