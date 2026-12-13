package dev.aetheria.ui.effects

import android.view.View
import android.view.HapticFeedbackConstants
import android.os.VibratorManager
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.SystemClock
import android.os.Build
import android.content.pm.PackageManager
import android.content.Context
import android.Manifest
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineScope
import dev.aetheria.ui.theme.WeatherMood
import dev.aetheria.data.Sky
import dev.aetheria.data.Settings

/** Subtle haptics that match the weather. Everything is a no-op when "Haptic
 * feedback" is off.
 *
 * On Android 11+ with the VIBRATE permission and a vibrator that supports
 * composition primitives, patterns use [VibrationEffect.Composition] (thuds,
 * low ticks) for a real rumble. Otherwise they fall back to short sequences
 * of [View.performHapticFeedback], which needs no permission. */
class WeatherHaptics internal constructor(
    private val view: View,
    private val scope: CoroutineScope,
    private val vibrator: Vibrator?,
    private val enabled: () -> Boolean,
) {
    // Dedupe state is process-wide, not per instance: several
    // instances exist (root, Appearance, Início, sky) and a switch
    // row plus its caller reporting the same flip through DIFFERENT
    // instances buzzed twice — the per-instance window never saw
    // the other report.
    private companion object {
        var lastThunderAt = 0L
        var lastTickAt = 0L
        var lastToggleAt = 0L
        var lastToggleValue: Boolean? = null
    }

    private fun buzz(constant: Int) = view.performHapticFeedback(constant)

    private val tickConstant: Int
        get() = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        else HapticFeedbackConstants.CLOCK_TICK

    private val confirmConstant: Int
        get() = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM
        else HapticFeedbackConstants.VIRTUAL_KEY

    private fun toggleConstant(on: Boolean): Int = when {
        Build.VERSION.SDK_INT >= 34 -> if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
        else -> HapticFeedbackConstants.CLOCK_TICK
    }

    /** Runs a composition when possible; false means the caller should fall back to view haptics. */
    private fun tryCompose(build: (VibrationEffect.Composition) -> Unit, vararg primitives: Int): Boolean {
        val vib = vibrator ?: return false
        if (Build.VERSION.SDK_INT < 31) return false
        if (!vib.areAllPrimitivesSupported(*primitives)) return false
        return runCatching {
            val composition = VibrationEffect.startComposition()
            build(composition)
            vib.vibrate(composition.compose())
        }.isSuccess
    }

    /**
     * Rich semantic cues (2026-12-13, the decision after the
     * Iris/Mochi study): each meaning has its own signature, played
     * with composition primitives where the hardware supports them
     * and an amplitude envelope on Android 16+, falling back to the
     * system constants everywhere else. Contained by design — normal
     * buttons stay silent; only selection, toggles, thresholds and
     * results speak. A shared throttle keeps fast scrubbing from
     * turning ticks into a buzz.
     */
    private fun tickThrottled(): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastTickAt < 35) return true
        lastTickAt = now
        return false
    }

    /** Envelope cue on Android 16+; false means fall back. */
    private fun tryEnvelope(build: (VibrationEffect.WaveformEnvelopeBuilder) -> Unit): Boolean {
        val vib = vibrator ?: return false
        if (Build.VERSION.SDK_INT < 36) return false
        if (!vib.areEnvelopeEffectsSupported()) return false
        return runCatching {
            val builder = VibrationEffect.WaveformEnvelopeBuilder()
            build(builder)
            vib.vibrate(builder.build())
        }.isSuccess
    }

    /** A light tick for selections: scrubbing the hourly chart, flipping a switch. */
    fun onTick() {
        if (!enabled() || tickThrottled()) return
        val played = tryCompose(
            { it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f) },
            VibrationEffect.Composition.PRIMITIVE_TICK,
        )
        if (!played) buzz(tickConstant)
    }

    /** Crossing a detent while scrubbing: a touch firmer than a tick. */
    fun onSelect() {
        if (!enabled() || tickThrottled()) return
        val played = tryCompose(
            { it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f) },
            VibrationEffect.Composition.PRIMITIVE_TICK,
        )
        if (!played) buzz(tickConstant)
    }

    /** Feedback for switches and choices being toggled. */
    fun onToggle(on: Boolean) {
        if (!enabled()) return
        // A switch row and its caller may both report the same flip;
        // the same value inside a short window is one event, not two.
        val now = SystemClock.uptimeMillis()
        if (lastToggleValue == on && now - lastToggleAt < 150) return
        lastToggleAt = now
        lastToggleValue = on
        val played = tryCompose(
            {
                if (on) {
                    it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.4f)
                    it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.6f, 30)
                } else {
                    it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f)
                    it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f, 30)
                }
            },
            VibrationEffect.Composition.PRIMITIVE_TICK,
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
        )
        if (!played) buzz(toggleConstant(on))
    }

    /** A tap confirming something completed successfully. */
    fun onConfirm() {
        if (!enabled()) return
        val played = tryEnvelope {
            it.addControlPoint(0.0f, 120f, 12)
                .addControlPoint(0.7f, 160f, 18)
                .addControlPoint(0.0f, 200f, 24)
        } || tryCompose(
            {
                it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f)
                it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.4f, 45)
            },
            VibrationEffect.Composition.PRIMITIVE_CLICK,
            VibrationEffect.Composition.PRIMITIVE_TICK,
        )
        if (!played) buzz(confirmConstant)
    }

    /** The pill settling on a tab after a drag: a soft landing. */
    fun onSettle() {
        if (!enabled()) return
        val played = tryEnvelope {
            it.addControlPoint(0.0f, 90f, 10)
                .addControlPoint(0.45f, 110f, 16)
                .addControlPoint(0.0f, 130f, 26)
        } || tryCompose(
            { it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.5f) },
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
        )
        if (!played) buzz(tickConstant)
    }

    /** Hitting a boundary: a low, dull stop. */
    fun onBoundary() {
        if (!enabled() || tickThrottled()) return
        val played = tryCompose(
            { it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.45f) },
            VibrationEffect.Composition.PRIMITIVE_THUD,
        )
        if (!played) buzz(HapticFeedbackConstants.LONG_PRESS)
    }

    /** A rejected action: two dull beats, never a buzz. */
    fun onReject() {
        if (!enabled()) return
        val played = tryCompose(
            {
                it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.5f)
                it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.4f, 70)
            },
            VibrationEffect.Composition.PRIMITIVE_THUD,
        )
        if (!played) buzz(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT
            else HapticFeedbackConstants.LONG_PRESS,
        )
    }

    /** Refresh finished: raindrops when it's wet, a rumble in a storm, a soft tap otherwise. */
    fun onRefresh(mood: WeatherMood?) {
        if (enabled()) playForSky(mood?.sky, mood)
    }

    private fun playForSky(sky: Sky?, mood: WeatherMood?): Unit = when (sky) {
        Sky.SNOW -> playSnowTap()
        Sky.THUNDER -> onThunder(0.6f)
        Sky.RAIN, Sky.DRIZZLE, Sky.FREEZING -> playRain(mood)
        else -> run { buzz(confirmConstant) }
    }

    private fun playRain(mood: WeatherMood?) {
        val drops = if (mood?.sky == Sky.DRIZZLE) 3 else 5
        playRaindrops(drops)
    }

    private fun playSnowTap() {
        val played = tryCompose(
            { it.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f) },
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
        )
        if (!played) buzz(tickConstant)
    }

    private fun playRaindrops(count: Int) {
        val gapsMs = intArrayOf(0, 70, 45, 110, 60, 90)
        val played = tryCompose(
            { composition ->
                for (i in 0 until count) {
                    val strength = 0.25f + (i % 2) * 0.2f
                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, strength, gapsMs[i % gapsMs.size])
                }
            },
            VibrationEffect.Composition.PRIMITIVE_TICK,
        )
        if (!played) fallbackRaindrops(count, gapsMs)
    }

    private fun fallbackRaindrops(count: Int, gapsMs: IntArray) = scope.launch {
        dropLoop(count, gapsMs)
    }

    private suspend fun dropLoop(count: Int, gapsMs: IntArray) =
        List(count) { i -> gapsMs[(i + 1) % gapsMs.size].toLong() + 20 }.forEach { pause ->
            buzz(tickConstant)
            delay(pause)
        }

    /** A low rumble for a lightning strike; [strength] 0..1. Throttled so
     * overlapping strikes (and the live sky + a refresh at once) never buzz
     * continuously. */
    fun onThunder(strength: Float = 1f) {
        if (!enabled() || thunderThrottled(SystemClock.uptimeMillis())) return
        val s = strength.coerceIn(0.1f, 1f)
        val played = tryCompose(
            { composition ->
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.9f * s)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.7f * s, 40)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.5f * s, 60)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.3f * s, 90)
            },
            VibrationEffect.Composition.PRIMITIVE_THUD,
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
        )
        if (!played) fallbackRumble()
    }

    /** Returns true when a strike this soon after the last one must be skipped. */
    private fun thunderThrottled(now: Long): Boolean {
        if (now - lastThunderAt < 1800) return true
        lastThunderAt = now
        return false
    }

    private fun fallbackRumble() = scope.launch {
        buzz(HapticFeedbackConstants.LONG_PRESS)
        delay(110)
        buzz(tickConstant)
        delay(140)
        buzz(tickConstant)
    }
}
private fun systemVibrator(context: Context): Vibrator? {
    if (context.checkSelfPermission(Manifest.permission.VIBRATE) != PackageManager.PERMISSION_GRANTED) return null
    val vibrator = if (Build.VERSION.SDK_INT >= 31) modernVibrator(context) else legacyVibrator(context)
    return vibrator?.takeIf { it.hasVibrator() }
}

private fun modernVibrator(context: Context): Vibrator? =
    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator

@Suppress("DEPRECATION")
private fun legacyVibrator(context: Context): Vibrator? =
    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

val LocalHapticsEnabled = compositionLocalOf { true }

/** The shared semantic haptics, provided at the root; null in previews. */
val LocalWeatherHaptics = compositionLocalOf<WeatherHaptics?> { null }

/** Haptics for the current view, tracking [Settings.haptics] live. */
@Composable
fun rememberWeatherHaptics(settings: Settings): WeatherHaptics {
    // One shared instance: below the root provider, hand back the
    // root's instance instead of minting a new one per screen (the
    // Appearance switches double-buzzed through two instances).
    val shared = LocalWeatherHaptics.current
    val scope = rememberCoroutineScope()
    val on = rememberUpdatedState(settings.haptics)
    val view = LocalView.current
    val context = LocalContext.current
    val own = remember(view, scope) { WeatherHaptics(view, scope, systemVibrator(context)) { on.value } }
    return shared ?: own
}
