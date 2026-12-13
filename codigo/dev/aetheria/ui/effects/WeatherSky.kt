package dev.aetheria.ui.effects

import android.content.BroadcastReceiver
import android.content.Intent
import android.content.Context
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.PowerManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings as AndroidSettings
import androidx.compose.runtime.MutableLongState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import dev.aetheria.ui.theme.LocalAppColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import dev.aetheria.ui.theme.SkyPalette
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import dev.aetheria.ui.theme.WeatherMood
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import dev.aetheria.ui.theme.skyPalette
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import dev.aetheria.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive

/** Full-bleed animated sky for [mood]: a gradient that fades into
 * `colorScheme.background` at the bottom edge, plus live weather — rain angled
 * by [windKmh] and as dense as [precipMm] (mm/h) says, drizzle, snow, hail,
 * fog banks, drifting clouds, sun rays, twinkling stars with the odd shooting
 * star, and lightning (with a haptic rumble).
 *
 * Draw it behind the top of the main screen (e.g. `Box { WeatherSky(...,
 * Modifier.matchParentSize()) ; content }` or a fixed-height layer under a
 * transparent list). One Canvas, a frame loop with preallocated particle
 * arrays. Shows only the static gradient when animations are off, in battery
 * saver ([Settings.pauseOnBatterySaver]), when the system animator scale is 0,
 * or while the screen isn't visible. */
@Composable
fun WeatherSky(
    mood: WeatherMood, windKmh: Double,
    precipMm: Double, settings: Settings,
    modifier: Modifier = Modifier,
    /**
     * Slow star drift (liquid animated background only): the star field slides
     * sideways and wraps instead of only twinkling. Off by default — the
     * Início hero keeps its static stars.
     */
    starDrift: Boolean = false,
    /**
     * Whether this sky is the visible one: hidden tabs keep their sky
     * composed (so returning is instant), but the frame loop must pause
     * — otherwise every visited tab runs its own 60 fps loop behind the
     * visible one, burning battery for nothing.
     */
    active: Boolean = true,
) {
    val kind = mood.kind
    val app = LocalAppColors.current
    val target = remember(kind, app.isDark, app.oled) { skyPalette(kind, app.isDark, app.oled) }
    val colors = rememberAnimatedSkyColors(target)
    val background = MaterialTheme.colorScheme.background

    val gradient = remember(colors, background) {
        Brush.verticalGradient(0f to colors.top, 0.42f to colors.mid, 0.78f to colors.horizon, 1f to background)
    }
    // Unit-radius (100 px) soft blobs, scaled into puffs, fog banks and glows at draw time.
    // Dark skies: clouds take on the sky colour (storm clouds stay heavy, not white);
    // glows go paler so they read as light rather than turning brown over the dark gradient.
    val cloudColor = skyCloudColor(app.isDark, kind.sample, colors.particle, colors.top)
    val glowColor = if (app.isDark) lerp(colors.glow, Color.White, 0.45f) else colors.glow
    val cloudBrush = remember(cloudColor) { radialBrush(cloudColor) }
    val glowBrush = remember(glowColor) { radialBrush(glowColor) }

    val haptics = rememberWeatherHaptics(settings)
    val running = rememberSkyRunning(settings, active)
    val engine = rememberConfiguredEngine(mood, windKmh, precipMm, starDrift)
    val frameClock = rememberFrameClock(engine, running, haptics)

    SkyCanvas(modifier, frameClock, gradient, engine, colors, cloudBrush, glowBrush, target.intensity, running, app.isDark)
}

/** Starfield for the hero when the hero background is off: sparse white dots
 * that twinkle gently, with the odd shooting star — no gradient, no weather,
 * just stars on the plain background. Same animation guards as [WeatherSky]. */
@Composable
fun StarfieldSky(
    settings: Settings,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val running = rememberSkyRunning(settings, active)
    val density = LocalDensity.current.density
    val background = MaterialTheme.colorScheme.background
    val stars = remember { StarfieldStars(density) }
    val meteor = remember { StarfieldMeteor(density) }
    val frameClock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        var pending = 0f
        while (isActive) withFrameNanos { now ->
            val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            pending += dt
            // The twinkle is slow; redrawing at full refresh rate (60-120 Hz)
            // only burns GPU/battery — and where the canvas feeds the blur
            // backdrop, every tick also re-records the screen behind the
            // cards and the pill. Step at ~15 fps while the meteor is idle
            // (the twinkle/drift frequencies are well under 1 Hz, and under
            // 6-24 dp of blur the granularity is invisible), every frame
            // while it streaks. The clock advances by the accumulated
            // delta, so the motion itself is unchanged.
            val meteorLive = meteor.age < 1f || meteor.nextIn < 0.1f
            if (!meteorLive && pending < 1f / 15f) return@withFrameNanos
            stars.clock += pending
            meteor.step(pending, stars.width, stars.height)
            pending = 0f
            frameClock.longValue = now
        }
    }
    Canvas(modifier.clipToBounds()) {
        frameClock.value
        stars.width = size.width
        stars.height = size.height
        drawStarfield(stars, meteor, running, background)
    }
}

/** The starfield state: sparse fixed stars and one meteor at a time. */
private class StarfieldStars(density: Float) {
    val count = 90
    val x = FloatArray(count)
    val y = FloatArray(count)
    val r = FloatArray(count)
    val phase = FloatArray(count)
    val tempo = FloatArray(count)
    val driftAmpX = FloatArray(count)
    val driftAmpY = FloatArray(count)
    val driftTempoX = FloatArray(count)
    val driftTempoY = FloatArray(count)
    val driftPhaseX = FloatArray(count)
    val driftPhaseY = FloatArray(count)
    val sizeTempo = FloatArray(count)
    val sizePhase = FloatArray(count)
    var clock = 0f
    var width = 0f
    var height = 0f
    private val random = kotlin.random.Random(417)
    private val dp = density
    init {
        for (i in 0 until count) {
            x[i] = random.nextFloat()
            y[i] = random.nextFloat() * random.nextFloat() * 0.8f
            r[i] = (0.5f + random.nextFloat() * 1.1f) * dp
            phase[i] = random.nextFloat() * 2f * kotlin.math.PI.toFloat()
            tempo[i] = 0.8f + random.nextFloat() * 2.4f
            driftAmpX[i] = (3f + random.nextFloat() * 9f) * dp
            driftAmpY[i] = (2f + random.nextFloat() * 6f) * dp
            driftTempoX[i] = 0.12f + random.nextFloat() * 0.25f
            driftTempoY[i] = 0.1f + random.nextFloat() * 0.22f
            driftPhaseX[i] = random.nextFloat() * 2f * kotlin.math.PI.toFloat()
            driftPhaseY[i] = random.nextFloat() * 2f * kotlin.math.PI.toFloat()
            sizeTempo[i] = 0.25f + random.nextFloat() * 0.6f
            sizePhase[i] = random.nextFloat() * 2f * kotlin.math.PI.toFloat()
        }
    }
}

/** One shooting star: idle most of the time, then a quick streak. */
private class StarfieldMeteor(density: Float) {
    var nextIn = 6f
    var age = 99f
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    private val random = kotlin.random.Random(818)
    val dp = density
    fun step(dt: Float, w: Float, h: Float) {
        age += dt
        nextIn -= dt
        if (nextIn <= 0f) {
            nextIn = 7f + random.nextFloat() * 9f
            age = 0f
            val toLeft = random.nextBoolean()
            x = w * (0.15f + random.nextFloat() * 0.7f)
            y = h * (0.03f + random.nextFloat() * 0.22f)
            val speed = (520f + random.nextFloat() * 240f) * dp
            val angle = 0.35f + random.nextFloat() * 0.25f
            vx = (if (toLeft) -1f else 1f) * speed * kotlin.math.cos(angle)
            vy = speed * kotlin.math.sin(angle)
        }
        if (age < 1f) {
            x += vx * dt
            y += vy * dt
        }
    }
}

/** One starfield frame: the twinkling stars, then the meteor tail. */
private fun DrawScope.drawStarfield(stars: StarfieldStars, meteor: StarfieldMeteor, running: Boolean, background: Color) {
    // Opaque backing: the starfield sits above the TabHost (Settings slot),
    // and without it the home content would bleed through the gaps between
    // the stars and the transparent pushed screen above.
    drawRect(background)
    // White stars vanish on a light background: in the light theme the
    // same field is drawn in near-black, at the same alphas.
    val starColor = if (background.luminance() > 0.5f) Color(0xFF14161A) else Color.White
    val w = size.width
    val h = size.height
    for (i in 0 until stars.count) {
        val baseY = stars.y[i] * h
        val fade = 1f - (baseY / h) * 1.1f
        if (fade <= 0f) continue
        val t = if (running) stars.clock else 0f
        val dx = kotlin.math.sin(t * stars.driftTempoX[i] + stars.driftPhaseX[i]) * stars.driftAmpX[i]
        val dy = kotlin.math.sin(t * stars.driftTempoY[i] + stars.driftPhaseY[i]) * stars.driftAmpY[i]
        val sizePulse = 1f + 0.55f * kotlin.math.sin(t * stars.sizeTempo[i] + stars.sizePhase[i])
        val twinkle = if (running) 0.55f + 0.45f * kotlin.math.sin(t * stars.tempo[i] + stars.phase[i]) else 0.8f
        drawCircle(starColor, stars.r[i] * sizePulse, Offset(stars.x[i] * w + dx, baseY + dy), alpha = (0.35f + 0.6f * twinkle) * fade)
    }
    if (running && meteor.age < 1f) {
        val life = 1f - meteor.age
        val alpha = life * life
        (0 until 4).forEach { seg ->
            val k0 = seg * 0.03f
            val k1 = k0 + 0.03f
            drawLine(
                starColor,
                Offset(meteor.x - meteor.vx * k0, meteor.y - meteor.vy * k0),
                Offset(meteor.x - meteor.vx * k1, meteor.y - meteor.vy * k1),
                strokeWidth = (1.8f - seg * 0.35f) * meteor.dp, cap = StrokeCap.Round, alpha = alpha * (1f - seg * 0.24f),
            )
        }
    }
}

/** The canvas that paints one sky frame per frame-clock tick. */
@Composable
private fun SkyCanvas(
    modifier: Modifier,
    frameClock: State<Long>,
    gradient: Brush,
    engine: SkyEngine,
    colors: AnimatedSkyColors,
    cloudBrush: Brush,
    glowBrush: Brush,
    intensity: Float,
    running: Boolean,
    dark: Boolean,
): Unit =
    Canvas(modifier.clipToBounds()) {
        frameClock.value // redraw every frame while running (draw-phase read: no recomposition)
        drawSkyFrame(gradient, engine, colors, cloudBrush, glowBrush, intensity, running, dark)
    }

/** One sky frame: the gradient, then the live particles when animations run. */
private fun DrawScope.drawSkyFrame(
    gradient: Brush,
    engine: SkyEngine,
    colors: AnimatedSkyColors,
    cloudBrush: Brush,
    glowBrush: Brush,
    intensity: Float,
    running: Boolean,
    dark: Boolean,
) {
    engine.width = size.width
    engine.height = size.height
    drawRect(gradient)
    if (running) engine.draw(this, colors.particle, colors.glow, cloudBrush, glowBrush, intensity, dark)
}

/** Creates the engine once and applies the current mood, wind and precipitation to it. */
@Composable
private fun rememberConfiguredEngine(mood: WeatherMood, windKmh: Double, precipMm: Double, starDrift: Boolean): SkyEngine {
    val engine = remember { SkyEngine() }
    engine.density = LocalDensity.current.density
    engine.starDrift = starDrift
    engine.configure(mood, windKmh, precipMm)
    return engine
}

/** The five sky colours, each animated toward its target so a weather change sweeps smoothly. */
private data class AnimatedSkyColors(
    val top: Color,
    val horizon: Color,
    val mid: Color,
    val glow: Color,
    val particle: Color,
)

@Composable
private fun rememberAnimatedSkyColors(target: SkyPalette): AnimatedSkyColors {
    val tweenSpec = remember { tween<Color>(600, easing = FastOutSlowInEasing) }
    val top by animateColorAsState(target.top, tweenSpec, label = "skyTop")
    val horizon by animateColorAsState(target.horizon, tweenSpec, label = "skyHorizon")
    val mid by animateColorAsState(target.mid, tweenSpec, label = "skyMid")
    val glow by animateColorAsState(target.glow, tweenSpec, label = "skyGlow")
    val particle by animateColorAsState(target.particle, tweenSpec, label = "skyParticle")
    return AnimatedSkyColors(top, horizon, mid, glow, particle)
}

/** The frame clock: while [running], steps the engine every frame (capped at a
 * 50 ms delta so a hitch doesn't fling the particles) and rumbles on lightning. */
@Composable
private fun rememberFrameClock(engine: SkyEngine, running: Boolean, haptics: WeatherHaptics): State<Long> {
    val frameClock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(running) {
        if (running) runFrameLoop(engine, haptics, frameClock)
    }
    return frameClock
}

/** Frame loop: steps the engine on every frame until the coroutine is cancelled. */
private suspend fun CoroutineScope.runFrameLoop(engine: SkyEngine, haptics: WeatherHaptics, clock: MutableLongState) {
    var last = 0L
    while (isActive) withFrameNanos { now -> last = stepFrame(engine, haptics, clock, last, now) }
}

/** Advances the engine one frame and records the frame time; returns the new `last`. */
private fun stepFrame(engine: SkyEngine, haptics: WeatherHaptics, clock: MutableLongState, last: Long, now: Long): Long {
    val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
    val strike = engine.step(dt)
    if (strike > 0f) haptics.onThunder(strike)
    clock.longValue = now
    return now
}

private fun skyCloudColor(dark: Boolean, sample: Int, particle: Color, top: Color): Color = when {
    dark -> lerp(particle, top, 0.5f)
    sample >= 95 -> lerp(particle, Color(0xFF4A5560), 0.25f)
    // Night cloud colours are dark; on a light sky they'd smudge the text, so lift them.
    particle.luminance() < 0.4f -> lerp(particle, Color.White, 0.6f)
    else -> particle
}

private fun radialBrush(color: Color): Brush {
    val stops = listOf(
        0f to color,
        0.45f to color.copy(alpha = color.alpha * 0.75f),
        1f to color.copy(alpha = 0f),
    )
    return Brush.radialGradient(*stops.toTypedArray(), center = Offset.Zero, radius = SkyEngine.UNIT)
}

/** Whether the sky may animate right now: the setting is on, the screen is
 * visible, battery saver isn't pausing it, and the animator scale is above 0.
 * `active` is false for a hidden tab (its sky stays composed but frozen). */
@Composable
private fun rememberSkyRunning(settings: Settings, active: Boolean): Boolean {
    val animatorScale by rememberAnimatorScale()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val powerSave by rememberPowerSaveMode()
    if (!active) return false
    if (!settings.animations) return false
    if (!lifecycle.isAtLeast(Lifecycle.State.STARTED)) return false
    if (settings.pauseOnBatterySaver && powerSave) return false
    return animatorScale > 0f
}

/** Tracks the system battery-saver mode. */
@Composable
private fun rememberPowerSaveMode(): State<Boolean> {
    val appContext = LocalContext.current.applicationContext
    val powerManager = remember { appContext.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val powerState = remember { mutableStateOf(powerManager.isPowerSaveMode) }
    observePowerSave(appContext, powerManager) { powerState.value = powerManager.isPowerSaveMode }
    return powerState
}

/** Registers the battery-saver receiver and refreshes the state on subscribe. */
@Composable
private fun observePowerSave(appContext: Context, powerManager: PowerManager, onChange: () -> Unit) =
    DisposableEffect(appContext) {
        val receiver = powerSaveReceiver(onChange)
        ContextCompat.registerReceiver(
            appContext, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onChange()
        onDispose { appContext.unregisterReceiver(receiver) }
    }

private fun powerSaveReceiver(onChange: () -> Unit): BroadcastReceiver =
    object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) = onChange()
    }

/** Tracks the system animator-duration scale (0 means animations are off). */
@Composable
private fun rememberAnimatorScale(): State<Float> {
    val resolver = LocalContext.current.applicationContext.contentResolver
    fun readScale() = AndroidSettings.Global.getFloat(resolver, AndroidSettings.Global.ANIMATOR_DURATION_SCALE, 1f)
    val scaleState = remember { mutableStateOf(readScale()) }
    observeAnimatorScale(resolver) { scaleState.value = readScale() }
    return scaleState
}

/** Watches the system animator-duration scale and calls [onChange] when it moves. */
@Composable
private fun observeAnimatorScale(resolver: android.content.ContentResolver, onChange: () -> Unit) =
    DisposableEffect(resolver) {
        val observer = animatorObserver(onChange)
        resolver.registerContentObserver(animatorScaleUri(), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }

private fun animatorObserver(onChange: () -> Unit): ContentObserver =
    object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = onChange()
    }

private fun animatorScaleUri() =
    AndroidSettings.Global.getUriFor(AndroidSettings.Global.ANIMATOR_DURATION_SCALE)
