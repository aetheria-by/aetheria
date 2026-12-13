package dev.aetheria.ui.effects

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import dev.aetheria.ui.theme.WeatherMood
import dev.aetheria.data.Sky
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Particle simulation behind [WeatherSky]. All state lives in preallocated
 * primitive arrays; [step] and [draw] allocate nothing per frame. Units: px
 * and seconds. */
internal class SkyEngine {
    companion object {
        /** Particle kinds stored in [dropKinds]. */
        const val RAIN: Byte = 0; const val DRIZZLE: Byte = 1
        const val SNOW: Byte = 2; const val HAIL: Byte = 3
        const val PELLET: Byte = 4

        /** Radius of the soft radial brushes; shapes are scaled from it. */
        const val UNIT = 100f

        private const val MAX_DROPS = 360
        private const val MAX_CLOUDS = 9
        private const val BOLT_POINTS = 14
        private const val MAX_STARS = 120
        private const val BRANCH_POINTS = 6
        private const val MAX_FOG = 6
        /**
         * Star drift speed: fraction of the canvas width per second. 0.002 →
         * a star crosses the whole sky in ~8 minutes: slow enough to never
         * compete with the content, fast enough to read as alive; wrapping
         * keeps it endless without a visible jump (positions are random, so
         * no pattern repeats).
         */
        private const val STAR_DRIFT = 0.002f

        // Puff layout of one cloud, in cloud-width units: x, y, radius.
        private val PUFFS = listOf(
            Triple(-0.55f, 0.10f, 0.42f),
            Triple(-0.18f, -0.14f, 0.58f),
            Triple(0.26f, -0.06f, 0.50f),
            Triple(0.62f, 0.12f, 0.36f),
            Triple(0.04f, 0.20f, 0.52f),
        )
    }

    /**
     * Slow star drift (liquid animated background only): the star field
     * slides sideways and wraps when true, so the sky never sits still and
     * never repeats in a session. The hero keeps this off (its stars only
     * twinkle). See [STAR_DRIFT].
     */
    var starDrift = false

    var width = 0f
    var height = 0f
    var density = 1f

    private val random = Random.Default
    private val dp get() = density
    private var clock = 0f
    // Star-drift phase (0..1 of the canvas width), advanced in step() —
    // NOT derived from `clock`: the clock wraps at 3600 s, and
    // (clock * STAR_DRIFT) % 1f jumps by 0.2 widths at the wrap, which
    // moved the whole star field at once, once an hour. The accumulator
    // wraps at exactly 1.0, so the drift is continuous forever.
    private var driftPhase = 0f

    // ---- configuration (rebuilt when the mood changes)
    private var lastCode = Int.MIN_VALUE
    private var lastDay = true
    private var lastWind = -1.0
    private var lastPrecip = -1.0
    private var seededWidth = 0f
    private var seededHeight = 0f
    private var reseedPending = true

    private var windTilt = 0f // vx / vy for falling particles
    private var intensity = 0.5f
    private var sky = Sky.CLEAR
    private var isDay = true
    private var dropKind: Byte = RAIN
    private var dropCount = 0
    private var extraKind: Byte = HAIL
    private var extraCount = 0 // hail / ice pellets appended after the drops
    private var cloudCount = 0
    private var cloudsDark = false
    private var starCount = 0
    private var fogCount = 0
    private var sunStrength = 0f   // 0..1
    private var moonStrength = 0f
    private var hasLightning = false
    private var hasShootingStars = false

    // ---- drops / flakes (parallel arrays, one slot per particle)
    private val dropX = FloatArray(MAX_DROPS)
    private val dropY = FloatArray(MAX_DROPS)
    private val dropFall = FloatArray(MAX_DROPS)
    private val dropLen = FloatArray(MAX_DROPS)
    private val dropAlpha = FloatArray(MAX_DROPS)
    private val dropPhase = FloatArray(MAX_DROPS)
    private val dropSway = FloatArray(MAX_DROPS)
    private val dropKinds = ByteArray(MAX_DROPS)

    // ---- clouds
    private val cloudX = FloatArray(MAX_CLOUDS)
    private val cloudY = FloatArray(MAX_CLOUDS)
    private val cloudW = FloatArray(MAX_CLOUDS)
    private val cloudSpeed = FloatArray(MAX_CLOUDS)
    private val cloudAlpha = FloatArray(MAX_CLOUDS)

    // ---- stars (fractions of the canvas)
    private val starX = FloatArray(MAX_STARS)
    private val starY = FloatArray(MAX_STARS)
    private val starR = FloatArray(MAX_STARS)
    private val starPhase = FloatArray(MAX_STARS)
    private val starTempo = FloatArray(MAX_STARS)

    // ---- fog banks
    private val fogX = FloatArray(MAX_FOG)
    private val fogY = FloatArray(MAX_FOG)
    private val fogW = FloatArray(MAX_FOG)
    private val fogH = FloatArray(MAX_FOG)
    private val fogSpeed = FloatArray(MAX_FOG)
    private val fogAlpha = FloatArray(MAX_FOG)

    // ---- lightning
    private var nextStrikeIn = 3f
    private var strikeAge = 99f
    private var strikePower = 1f
    private val boltX = FloatArray(BOLT_POINTS)
    private val boltY = FloatArray(BOLT_POINTS)
    private val branchX = FloatArray(BRANCH_POINTS)
    private val branchY = FloatArray(BRANCH_POINTS)
    private var branchStart = 0

    // ---- shooting star
    private var nextMeteorIn = 6f
    private var meteorAge = 99f
    private var meteorX = 0f
    private var meteorY = 0f
    private var meteorVx = 0f
    private var meteorVy = 0f

    private fun rand(a: Float, b: Float) = a + random.nextFloat() * (b - a)

    private fun Double.orZero() = if (isNaN()) 0.0 else this

    fun configure(mood: WeatherMood, windKmh: Double, precipMm: Double) {
        val wind = windKmh.orZero()
        val precip = precipMm.orZero()
        if (mood.code == lastCode && mood.isDay == lastDay && wind == lastWind && precip == lastPrecip) return
        lastCode = mood.code
        lastDay = mood.isDay
        lastWind = wind
        lastPrecip = precip
        isDay = mood.isDay
        sky = mood.sky
        intensity = max(codeBaseFor(mood.code), precipIntensity(precip))
        windTilt = tiltFor(wind)
        resetState()
        applySky(mood)
    }

    /** Base particle intensity for a WMO code; heavy codes dominate the rain. */
    private fun codeBaseFor(code: Int): Float = when (code) {
        95 -> 0.65f
        96, 99 -> 0.8f
        53, 63, 73, 81 -> 0.55f
        55, 65, 75, 82, 86, 57, 67 -> 0.85f
        else -> 0.3f
    }

    /** Intensity implied by the precipitation rate alone (log scale, 0..1). */
    private fun precipIntensity(precip: Double): Float =
        (ln(1.0 + precip) / ln(11.0)).toFloat().coerceIn(0f, 1f)

    /** How far falling particles lean with the wind (0..0.5 of vertical speed). */
    private fun tiltFor(wind: Double): Float = (wind / 70.0).toFloat().coerceIn(0f, 0.5f)

    private fun resetState() {
        dropCount = 0
        extraCount = 0
        cloudCount = 0
        starCount = 0
        fogCount = 0
        sunStrength = 0f
        moonStrength = 0f
        hasLightning = false
        hasShootingStars = false
        cloudsDark = false
    }

    private fun applySky(mood: WeatherMood) {
        when (sky) {
            Sky.CLEAR -> if (isDay) sunStrength = 1f else {
                starCount = MAX_STARS
                moonStrength = 1f
                hasShootingStars = true
            }
            Sky.PARTLY -> {
                cloudCount = 4
                if (isDay) sunStrength = 0.7f else {
                    starCount = 70
                    moonStrength = 0.7f
                    hasShootingStars = true
                }
            }
            Sky.CLOUDY -> cloudCount = 8
            Sky.FOG -> {
                fogCount = MAX_FOG
                cloudCount = 2
            }
            Sky.DRIZZLE -> {
                cloudCount = 5
                dropKind = DRIZZLE
                dropCount = (60 + 80 * intensity).toInt()
            }
            Sky.RAIN -> {
                cloudCount = 6
                cloudsDark = true
                dropKind = RAIN
                dropCount = (50 + 200 * intensity).toInt()
            }
            Sky.FREEZING -> {
                cloudCount = 5
                dropKind = DRIZZLE
                dropCount = (50 + 90 * intensity).toInt()
                extraKind = PELLET
                extraCount = (16 + 30 * intensity).toInt()
            }
            Sky.SNOW -> {
                cloudCount = 4
                dropKind = SNOW
                dropCount = (40 + 140 * intensity).toInt()
            }
            Sky.THUNDER -> {
                cloudCount = 7
                cloudsDark = true
                hasLightning = true
                dropKind = RAIN
                dropCount = (90 + 170 * intensity).toInt()
                addHailIfNeeded(mood)
            }
        }
        reseedPending = true
    }

    private fun addHailIfNeeded(mood: WeatherMood) {
        if (!mood.hail) return
        extraKind = HAIL
        extraCount = 40
    }

    /** Steps the simulation one frame. Returns the strength (0..1) of a lightning strike that began this frame, else 0. */
    fun step(dt: Float): Float {
        if (width <= 0f || height <= 0f) return 0f
        if (reseedPending || width != seededWidth || height != seededHeight) seed(width, height)
        clock += dt
        if (clock > 3600f) clock -= 3600f
        driftPhase = (driftPhase + dt * STAR_DRIFT) % 1f
        stepDrops(dt, width, height)
        stepClouds(dt, width)
        stepFog(dt, width)
        stepMeteor(dt, width, height)
        return stepLightning(dt, width, height)
    }

    private fun stepDrops(dt: Float, w: Float, h: Float) {
        val total = activeDropCount()
        (0 until total).forEach { i -> stepDrop(i, dt, w, h) }
    }

    private fun stepDrop(i: Int, dt: Float, w: Float, h: Float) {
        val fall = dropFall[i]
        dropY[i] += fall * dt
        val tilt = if (dropKinds[i] == SNOW) 0.6f else 1f
        dropX[i] += fall * windTilt * dt * tilt
        val len = dropLen[i]
        if (dropY[i] - len > h || dropX[i] - len > w) placeDrop(i, w, h, top = true)
    }

    private fun stepClouds(dt: Float, w: Float) {
        (0 until cloudCount).forEach { i -> stepCloud(i, dt, w) }
    }

    private fun stepCloud(i: Int, dt: Float, w: Float) {
        cloudX[i] += cloudSpeed[i] * dt
        if (cloudX[i] - cloudW[i] > w) cloudX[i] = -cloudW[i] * rand(0.9f, 1.4f)
    }

    private fun stepFog(dt: Float, w: Float) {
        (0 until fogCount).forEach { i -> stepFogBank(i, dt, w) }
    }

    private fun stepFogBank(i: Int, dt: Float, w: Float) {
        fogX[i] += fogSpeed[i] * dt
        if (fogX[i] - fogW[i] > w) fogX[i] = -fogW[i]
        if (fogX[i] + fogW[i] < 0f) fogX[i] = w + fogW[i]
    }

    private fun stepMeteor(dt: Float, w: Float, h: Float) {
        if (!hasShootingStars) return
        meteorAge += dt
        nextMeteorIn -= dt
        if (nextMeteorIn <= 0f) {
            nextMeteorIn = rand(7f, 16f)
            meteorAge = 0f
            val toLeft = random.nextBoolean()
            meteorX = w * rand(0.15f, 0.85f)
            meteorY = h * rand(0.03f, 0.25f)
            val speed = rand(520f, 760f) * dp
            val angle = rand(0.35f, 0.6f)
            meteorVx = (if (toLeft) -1f else 1f) * speed * cos(angle)
            meteorVy = speed * sin(angle)
        }
        if (meteorAge < 1f) moveMeteor(dt)
    }

    private fun moveMeteor(dt: Float) {
        meteorX += meteorVx * dt
        meteorY += meteorVy * dt
    }

    private fun stepLightning(dt: Float, w: Float, h: Float): Float {
        if (!hasLightning) return 0f
        strikeAge += dt
        nextStrikeIn -= dt
        if (nextStrikeIn > 0f) return 0f
        nextStrikeIn = rand(3.5f, 10f)
        strikeAge = 0f
        strikePower = rand(0.55f, 1f)
        buildBolt(w, h)
        return strikePower
    }

    private fun activeDropCount() = min(MAX_DROPS, scaledCount(dropCount) + scaledCount(extraCount))

    /** Particle counts are tuned for a ~400 dp wide sky; scale with the actual width. */
    private fun scaledCount(n: Int): Int = (n * ((width / dp) / 400f).coerceIn(0.6f, 2.2f)).toInt()

    private fun seed(w: Float, h: Float) {
        reseedPending = false
        seededWidth = w
        seededHeight = h
        seedDrops(w, h)
        seedClouds(w, h)
        seedStars()
        seedFog(w, h)
        nextStrikeIn = rand(1.5f, 4f)
        strikeAge = 99f
        nextMeteorIn = rand(3f, 9f)
        meteorAge = 99f
    }

    private fun seedDrops(w: Float, h: Float) {
        val drops = min(MAX_DROPS, scaledCount(dropCount))
        val total = activeDropCount()
        (0 until total).forEach { i -> seedDrop(i, drops, w, h) }
    }

    private fun seedDrop(i: Int, drops: Int, w: Float, h: Float) {
        dropKinds[i] = if (i < drops) dropKind else extraKind
        placeDrop(i, w, h, top = false)
    }

    private fun seedClouds(w: Float, h: Float) {
        (0 until cloudCount).forEach { i -> seedCloud(i, w, h) }
    }

    private fun seedCloud(i: Int, w: Float, h: Float) {
        val layer = i % 3 // 0 far, 2 near
        val wide = if (sky == Sky.CLOUDY || cloudsDark) 1.25f else 1f
        cloudW[i] = rand(70f, 110f) * dp * (0.75f + layer * 0.3f) * wide
        cloudX[i] = rand(-0.2f, 1.1f) * w
        cloudY[i] = h * if (sky == Sky.CLOUDY || cloudsDark) rand(0.02f, 0.42f) else rand(0.06f, 0.36f)
        cloudSpeed[i] = (rand(4f, 9f) + layer * 5f) * dp * (1f + windTilt * 3f)
        cloudAlpha[i] = when {
            cloudsDark -> rand(0.18f, 0.32f)
            sky == Sky.CLOUDY -> rand(0.22f, 0.4f)
            else -> rand(0.32f, 0.55f)
        } * (0.7f + layer * 0.15f)
    }

    private fun seedStars() {
        (0 until starCount).forEach { i -> seedStar(i) }
    }

    private fun seedStar(i: Int) {
        starX[i] = random.nextFloat()
        starY[i] = random.nextFloat() * random.nextFloat() * 0.8f // denser near the top
        starR[i] = rand(0.5f, 1.6f) * dp
        starPhase[i] = rand(0f, 2f * PI.toFloat())
        starTempo[i] = rand(0.8f, 3.2f)
    }

    private fun seedFog(w: Float, h: Float) {
        (0 until fogCount).forEach { i -> seedFogBank(i, w, h) }
    }

    private fun seedFogBank(i: Int, w: Float, h: Float) {
        fogW[i] = w * rand(0.6f, 1.1f)
        fogH[i] = rand(28f, 60f) * dp
        fogX[i] = rand(-0.3f, 1.3f) * w
        fogY[i] = h * (0.12f + 0.75f * i / max(1, fogCount - 1).toFloat()) + rand(-12f, 12f) * dp
        fogSpeed[i] = (if (i % 2 == 0) 1f else -1f) * rand(5f, 12f) * dp
        fogAlpha[i] = rand(0.22f, 0.4f)
    }

    private fun placeDrop(i: Int, w: Float, h: Float, top: Boolean) {
        val kind = dropKinds[i]
        val depth = random.nextFloat() // 0 far … 1 near
        when (kind) {
            RAIN -> {
                dropFall[i] = (900f + 450f * depth) * dp
                dropLen[i] = (12f + 14f * depth) * dp
                dropAlpha[i] = 0.18f + 0.4f * depth
            }
            DRIZZLE -> {
                dropFall[i] = (420f + 220f * depth) * dp
                dropLen[i] = (5f + 5f * depth) * dp
                dropAlpha[i] = 0.18f + 0.35f * depth
            }
            SNOW -> {
                dropFall[i] = (26f + 52f * depth) * dp
                dropLen[i] = (1.1f + 2.6f * depth) * dp // radius
                dropAlpha[i] = 0.45f + 0.5f * depth
                dropSway[i] = (6f + 14f * depth) * dp
            }
            HAIL -> {
                dropFall[i] = (620f + 300f * depth) * dp
                dropLen[i] = (1.5f + 1.4f * depth) * dp
                dropAlpha[i] = 0.6f + 0.35f * depth
            }
            else -> { // PELLET
                dropFall[i] = (480f + 220f * depth) * dp
                dropLen[i] = (0.9f + 0.8f * depth) * dp
                dropAlpha[i] = 0.5f + 0.4f * depth
            }
        }
        dropPhase[i] = rand(0f, 2f * PI.toFloat())
        // Spawn upwind so tilted rain still covers the whole width.
        val drift = h * windTilt
        dropY[i] = if (top) -rand(0f, h * 0.25f) - dropLen[i] else rand(-h * 0.1f, h)
        dropX[i] = rand(-drift, w)
    }

    private fun buildBolt(w: Float, h: Float) {
        var x = w * rand(0.15f, 0.85f)
        val end = h * rand(0.4f, 0.7f)
        for (i in 0 until BOLT_POINTS) {
            boltX[i] = x
            boltY[i] = end * i / (BOLT_POINTS - 1)
            x += rand(-16f, 16f) * dp
        }
        branchStart = 3 + random.nextInt(5)
        buildBranch(boltX[branchStart], boltY[branchStart])
    }

    private fun buildBranch(bx0: Float, by0: Float) {
        var bx = bx0
        var by = by0
        val dir = if (random.nextBoolean()) 1f else -1f
        for (i in 0 until BRANCH_POINTS) {
            branchX[i] = bx
            branchY[i] = by
            bx += dir * rand(6f, 16f) * dp
            by += rand(8f, 16f) * dp
        }
        // The branch always forks part-way down the bolt (see branchStart).
    }

    private fun flashAlpha(): Float = flashEnvelope(strikeAge) * strikePower

    /** Paints the current frame into [scope]. */
    fun draw(
        scope: DrawScope, particle: Color,
        glow: Color, cloudBrush: Brush,
        glowBrush: Brush, strength: Float,
        dark: Boolean,
    ) = with(scope) { drawFrame(particle, glow, cloudBrush, glowBrush, strength, dark) }

    private fun DrawScope.drawFrame(particle: Color, glow: Color, cloudBrush: Brush, glowBrush: Brush, strength: Float, dark: Boolean) {
        val w = size.width
        val h = size.height
        if (w <= 0f || reseedPending) return
        // Light added to a dark sky should brighten it, not muddy it (yellow over navy = olive).
        val blend = blendFor(dark)

        drawSun(w, h, glowBrush, strength, dark, blend)
        drawMoonAndStars(w, h, glowBrush, strength, blend)
        drawClouds(h, cloudBrush, strength, dark)
        drawFog(h, cloudBrush, strength, dark)
        drawLightning(glow, strength)
        drawDrops(particle, strength)
    }

    /** Screen blending on dark skies, plain overdraw on light ones. */
    private fun blendFor(dark: Boolean) = if (dark) BlendMode.Screen else BlendMode.SrcOver

    private fun DrawScope.drawSun(w: Float, h: Float, glowBrush: Brush, strength: Float, dark: Boolean, blend: BlendMode) {
        if (sunStrength <= 0f) return
        val cx = w * 0.86f
        val cy = h * 0.07f
        val pulse = 1f + 0.05f * sin(clock * 0.7f)
        val radius = min(190f * dp, w * 0.7f) * pulse
        softDisc(glowBrush, cx, cy, radius, radius, (if (dark) 0.38f else 0.75f) * sunStrength * strength, blend)
        // Soft beams: long, narrow soft ellipses fanned around the sun.
        drawSunBeams(cx, cy, w, glowBrush, strength, dark, blend)
    }

    private fun DrawScope.drawSunBeams(cx: Float, cy: Float, w: Float, glowBrush: Brush, strength: Float, dark: Boolean, blend: BlendMode) {
        val rotation = clock * 2.5f
        (0 until 10).forEach { i -> drawSunBeam(i, cx, cy, w, rotation, glowBrush, strength, dark, blend) }
    }

    private fun DrawScope.drawSunBeam(i: Int, cx: Float, cy: Float, w: Float, rotation: Float, glowBrush: Brush, strength: Float, dark: Boolean, blend: BlendMode) {
        val shimmer = 0.5f + 0.5f * sin(clock * 0.9f + i * 1.7f)
        val len = min((100f + 60f * shimmer) * dp, w * 0.45f)
        beamDisc(cx, cy, len, shimmer, glowBrush, strength, dark, blend, rotation, i)
    }

    private fun DrawScope.beamDisc(cx: Float, cy: Float, len: Float, shimmer: Float, glowBrush: Brush, strength: Float, dark: Boolean, blend: BlendMode, rotation: Float, i: Int) =
        rotate(rotation + i * 36f, Offset(cx, cy)) {
            softDisc(
                glowBrush, cx + 60f * dp + len, cy, len, (10f + 6f * shimmer) * dp,
                (0.08f + 0.08f * shimmer) * sunStrength * strength * (if (dark) 0.7f else 1f), blend,
            )
        }

    private fun DrawScope.drawMoonAndStars(w: Float, h: Float, glowBrush: Brush, strength: Float, blend: BlendMode) {
        if (moonStrength > 0f) {
            softDisc(glowBrush, w * 0.84f, h * 0.09f, 120f * dp, 120f * dp, 0.28f * moonStrength * strength, blend)
        }
        for (i in 0 until starCount) {
            val y = starY[i] * h
            val twinkle = 0.55f + 0.45f * sin(clock * starTempo[i] + starPhase[i])
            val fade = 1f - (y / h) * 1.1f
            if (fade <= 0f) continue
            // Slow drift (liquid background only): stars slide sideways
            // and wrap — one multiply-add per star, no allocation.
            val x = if (starDrift) ((starX[i] + driftPhase) % 1f) * w else starX[i] * w
            drawCircle(Color.White, starR[i], Offset(x, y), alpha = (0.35f + 0.6f * twinkle) * fade * strength)
        }
        if (hasShootingStars && meteorAge < 1f) drawMeteorTail(strength)
    }

    private fun DrawScope.drawMeteorTail(strength: Float) {
        val life = 1f - meteorAge
        val alpha = life * life * strength
        (0 until 4).forEach { seg -> drawMeteorSegment(seg, alpha) }
    }

    private fun DrawScope.drawMeteorSegment(seg: Int, alpha: Float) {
        val k0 = seg * 0.03f
        val k1 = k0 + 0.03f
        drawLine(
            Color.White,
            Offset(meteorX - meteorVx * k0, meteorY - meteorVy * k0),
            Offset(meteorX - meteorVx * k1, meteorY - meteorVy * k1),
            strokeWidth = (1.8f - seg * 0.35f) * dp, cap = StrokeCap.Round, alpha = alpha * (1f - seg * 0.24f),
        )
    }

    private fun DrawScope.drawClouds(h: Float, cloudBrush: Brush, strength: Float, dark: Boolean) {
        // Clouds: clusters of soft puffs. On dark skies they stay a hint, so text on top stays readable.
        val dim = if (dark) 0.42f else 1f
        (0 until cloudCount).forEach { i -> drawCloud(i, cloudBrush, strength, dim) }
    }

    private fun DrawScope.drawCloud(i: Int, cloudBrush: Brush, strength: Float, dim: Float) {
        val u = cloudW[i]
        val bob = sin(clock * 0.25f + i) * 3f * dp
        PUFFS.forEach { (px, py, pr) -> drawPuff(i, px, py, pr, u, bob, cloudBrush, strength, dim) }
    }

    private fun DrawScope.drawPuff(i: Int, px: Float, py: Float, pr: Float, u: Float, bob: Float, cloudBrush: Brush, strength: Float, dim: Float) {
        val radius = pr * u
        softDisc(
            cloudBrush, cloudX[i] + px * u, cloudY[i] + bob + py * u,
            radius, radius, cloudAlpha[i] * strength * dim,
        )
    }

    private fun DrawScope.drawFog(h: Float, cloudBrush: Brush, strength: Float, dark: Boolean) {
        (0 until fogCount).forEach { i -> drawFogBank(i, cloudBrush, strength, dark) }
    }

    private fun DrawScope.drawFogBank(i: Int, cloudBrush: Brush, strength: Float, dark: Boolean) {
        val bob = sin(clock * 0.3f + i * 1.3f) * 6f * dp
        softDisc(cloudBrush, fogX[i], fogY[i] + bob, fogW[i], fogH[i], fogAlpha[i] * strength * (if (dark) 0.6f else 1f))
    }

    private fun DrawScope.drawLightning(glow: Color, strength: Float) {
        if (!hasLightning || strikeAge >= 0.6f) return
        val flash = flashAlpha()
        drawRect(glow, alpha = flash * 0.22f * strength)
        drawRect(Color.White, alpha = flash * 0.12f * strength)
        if (strikeAge >= 0.35f) return
        (0 until 2).forEach { pass -> drawBoltPass(pass, glow, flash) }
    }

    private fun DrawScope.drawBoltPass(pass: Int, glow: Color, flash: Float) {
        val width = if (pass == 0) 7f * dp else 1.8f * dp
        val color = if (pass == 0) glow else Color(0xFFFFFCE8)
        val alpha = if (pass == 0) flash * 0.35f else flash
        drawBoltLines(boltX, boltY, BOLT_POINTS, width, color, alpha)
        drawBoltLines(branchX, branchY, BRANCH_POINTS, width * 0.7f, color, alpha * 0.8f)
    }

    private fun DrawScope.drawBoltLines(xs: FloatArray, ys: FloatArray, count: Int, width: Float, color: Color, alpha: Float) =
        (0 until count - 1).forEach { i ->
            drawLine(color, Offset(xs[i], ys[i]), Offset(xs[i + 1], ys[i + 1]), width, StrokeCap.Round, alpha = alpha)
        }

    private fun DrawScope.drawDrops(particle: Color, strength: Float) {
        val total = activeDropCount()
        (0 until total).forEach { i -> drawDrop(i, particle, strength) }
    }

    private fun DrawScope.drawDrop(i: Int, particle: Color, strength: Float): Unit = when (dropKinds[i]) {
        RAIN, DRIZZLE -> {
            val len = dropLen[i]
            drawLine(
                particle, Offset(dropX[i], dropY[i]), Offset(dropX[i] - len * windTilt, dropY[i] - len),
                strokeWidth = (if (dropKinds[i] == RAIN) 1.3f else 1f) * dp, cap = StrokeCap.Round,
                alpha = dropAlpha[i] * strength,
            )
        }
        SNOW -> {
            val sway = sin(clock * (0.6f + dropLen[i] / dp * 0.2f) + dropPhase[i]) * dropSway[i]
            drawCircle(particle, dropLen[i], Offset(dropX[i] + sway, dropY[i]), alpha = dropAlpha[i] * strength)
        }
        else -> drawCircle(particle, dropLen[i], Offset(dropX[i], dropY[i]), alpha = dropAlpha[i] * strength)
    }

    /** Draws the unit soft brush as an ellipse with radii [rx], [ry] centred at ([cx], [cy]). */
    private fun DrawScope.softDisc(brush: Brush, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float, blend: BlendMode = BlendMode.SrcOver) {
        if (alpha <= 0.003f) return
        withTransform({ translate(cx, cy); scale(rx / UNIT, ry / UNIT, pivot = Offset.Zero) }) { drawCircle(brush, UNIT, Offset.Zero, alpha = alpha.coerceAtMost(1f), blendMode = blend) }
    }

    /** Double-flash envelope for a strike of the given age. */
    private fun flashEnvelope(age: Float): Float = when {
        age < 0.06f -> 1f
        age < 0.10f -> 0.25f
        age < 0.16f -> 0.85f
        age < 0.6f -> 0.85f * (1f - (age - 0.16f) / 0.44f)
        else -> 0f
    }
}
