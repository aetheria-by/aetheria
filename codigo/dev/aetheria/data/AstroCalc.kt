package dev.aetheria.data

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Astrophotography calculator: exposure, ISO and stacking plan for one
 * target. Pure Kotlin — no Compose, no Android APIs — so the UI lots and
 * unit tests can use it directly.
 *
 * Reuses [SensorPresets] / [FovTargets] from [FieldOfView.kt] and
 * [PhotoTarget] from [PhotoPlanner.kt]; nothing here duplicates them.
 *
 * Every formula below is a documented rule of thumb, not a measurement:
 * real trailing depends on the mount, the seeing and how much blur the
 * photographer tolerates, and the ISO advice assumes a modern sensor
 * (ISO-invariant-ish; older sensors behave worse at low ISO).
 */

/**
 * What the camera is pointed at. Each target carries the defaults the
 * calculator starts from.
 *
 * @property defaultDeclinationDeg Typical declination used when the user
 *   does not supply one. The Milky Way core sits near −30° (Sagittarius);
 *   the Moon and the planets stay near the ecliptic (≈ 0°); a generic
 *   deep-sky target is placed mid-northern-sky at +30°.
 * @property baseIso Starting ISO before the light-pollution and moonlight
 *   reductions in [AstroCalc.calculate]: faint targets need high ISO,
 *   the Moon is shot at base ISO.
 * @property fovTargetIndex Index into [FovTargets.ALL] for the matching
 *   field-of-view target when there is one (Moon 0, Jupiter 2 — the
 *   representative planet — M31 8 — the representative deep-sky object),
 *   null when no single FOV target represents the class.
 */
enum class AstroCalcTarget(
    val defaultDeclinationDeg: Double,
    val baseIso: Int,
    val fovTargetIndex: Int?,
) {
    MILKY_WAY(-30.0, 1600, null),
    MOON(0.0, 100, 0),
    PLANET(0.0, 400, 2),
    DEEP_SKY(30.0, 1600, 8);

    /** The matching [FovTarget] from [FovTargets.ALL], or null. */
    val fovTarget: FovTarget?
        get() = fovTargetIndex?.let { FovTargets.ALL.getOrNull(it) }

    /**
     * The matching [PhotoTarget] from the photo planner, or null when the
     * class has no single planner target (deep sky spans many objects).
     * Planets map to Jupiter as the representative naked-eye planet.
     */
    val photoTarget: PhotoTarget?
        get() = when (this) {
            MILKY_WAY -> PhotoTarget.MILKY_WAY
            MOON -> PhotoTarget.MOON
            PLANET -> PhotoTarget.JUPITER
            DEEP_SKY -> null
        }
}

/** Everything the calculator needs: optics, sensor, target and sky. */
data class AstroCalcInput(
    /** Lens focal length in millimetres, as marked on the lens. */
    val focalMm: Double,
    /** Aperture diameter in millimetres (focal length / f-number). */
    val apertureMm: Double,
    val sensor: SensorPreset,
    val target: AstroCalcTarget,
    /** Target declination in degrees; [AstroCalcTarget.defaultDeclinationDeg] when unknown. */
    val declinationDeg: Double,
    /** True when the camera rides on a tracking mount. */
    val tracked: Boolean,
    /** Light pollution, 1 (dark site) to 5 (city); clamped into range. */
    val lightPollution: Int,
    /** Moon illumination 0 (new) to 1 (full); clamped into range. */
    val moonIllumination: Double,
)

/** One exposure plan. All times are in seconds unless noted. */
data class AstroCalcResult(
    /** 500-rule exposure, using the full-frame-equivalent focal length. */
    val rule500Sec: Double,
    /** NPF-rule exposure at the target's declination. */
    val npfSec: Double,
    /** Exposure to use per frame. Fractions of a second when under 1 s. */
    val recommendedExposureSec: Double,
    /** Frames to stack. */
    val frames: Int,
    /** Total integration time in minutes ([frames] × [recommendedExposureSec]). */
    val totalMinutes: Double,
    /** Signal-to-noise gain from stacking: sqrt([frames]). */
    val snrGain: Double,
    /** ISO to use, after the light-pollution and moonlight reductions. */
    val suggestedIso: Int,
    /** Focal ratio (f-number): focal length / aperture diameter. */
    val focalRatio: Double,
    /** Warnings, in [AstroCalcWarning] declaration order. */
    val warnings: List<AstroCalcWarning>,
)

enum class AstroCalcWarning {
    /** Recommended exposure is under 1 s for a deep-sky / Milky Way target: trailing is likely. */
    TRAIL_RISK,
    /** A bright Moon (> 70% lit) will wash out this target. */
    MOON_INTERFERENCE,
    /** Target is so bright the exposure risks blown highlights even at low ISO. */
    TOO_BRIGHT,
    /** No tracker and the NPF limit is under 5 s: a tracker is recommended. */
    TRACKER_RECOMMENDED,
}

object AstroCalc {

    /** Longest single tracked sub-exposure for deep sky / Milky Way: 5 min. */
    const val TRACKED_DEEP_SKY_CAP_SEC = 300.0
    /** Longest single tracked sub-exposure for planets: 1 min (a guard, not a goal). */
    const val TRACKED_PLANET_CAP_SEC = 60.0
    /** Looney 11 Moon exposure at f/8 (f/8, ISO 100 → 1/125 s); the reference [moonExposureSec] scales from. */
    const val TRACKED_MOON_EXPOSURE_SEC = 1.0 / 125.0
    /** Untracked deep-sky / Milky Way integration goal: 30 min. */
    const val UNTRACKED_TARGET_MINUTES = 30.0
    /** Tracked deep-sky / Milky Way integration goal: 60 min. */
    const val TRACKED_TARGET_MINUTES = 60.0
    /** Lucky-imaging frames for the Moon. */
    const val MOON_FRAMES = 30
    /** Lucky-imaging frames for a planet. */
    const val PLANET_FRAMES = 60
    /** Moon illumination above this counts as "bright Moon". */
    const val BRIGHT_MOON_THRESHOLD = 0.7

    /**
     * Full plan for [input].
     *
     * Steps, in order:
     * 1. Rule of 500 on the full-frame-equivalent focal length and NPF on
     *    the marked focal length (see [rule500] / [npf]).
     * 2. Recommended exposure: without a tracker `min(rule500, NPF)`; with
     *    one the per-target cap (deep sky / Milky Way take the longest sub
     *    the tracker allows, 300 s, because longer subs beat read noise;
     *    planets keep the trailing-limited sub — lucky imaging needs short
     *    subs — capped at 60 s; the Moon takes the Looney 11 exposure for
     *    its f-number, 1/125 s at f/8 — see [moonExposureSec]).
     * 3. Frames: deep sky / Milky Way stack to 30 min untracked, 60 min
     *    tracked; Moon / planets shoot 30 / 60 short lucky-imaging frames.
     * 4. ISO: target base ISO, reduced for light pollution and moonlight
     *    (see [suggestedIso]), clamped to 100–6400.
     * 5. Warnings (see [AstroCalcWarning]).
     *
     * Invalid optics (focal length or aperture ≤ 0, or non-finite) return a
     * result of NaNs with 0 frames instead of throwing.
     */
    fun calculate(input: AstroCalcInput): AstroCalcResult {
        val focalMm = input.focalMm
        val apertureMm = input.apertureMm
        if (focalMm <= 0 || !focalMm.isFinite() ||
            apertureMm <= 0 || !apertureMm.isFinite() ||
            input.sensor.widthMm <= 0
        ) {
            return AstroCalcResult(
                rule500Sec = Double.NaN,
                npfSec = Double.NaN,
                recommendedExposureSec = Double.NaN,
                frames = 0,
                totalMinutes = Double.NaN,
                snrGain = 0.0,
                suggestedIso = input.target.baseIso.coerceIn(100, 6400),
                focalRatio = Double.NaN,
                warnings = emptyList(),
            )
        }

        val lightPollution = input.lightPollution.coerceIn(1, 5)
        val moonIllumination = input.moonIllumination.coerceIn(0.0, 1.0)
        val declinationDeg = input.declinationDeg.coerceIn(-90.0, 90.0)

        // Crop factor from the sensor width (full frame is 36 mm wide);
        // the 500 rule is defined for full-frame-equivalent focal length.
        val cropFactor = 36.0 / input.sensor.widthMm
        val equivalentFocalMm = focalMm * cropFactor

        val rule500Sec = rule500(equivalentFocalMm)
        val apertureF = focalRatio(focalMm, apertureMm)
        val npfSec = npf(focalMm, apertureF, pixelPitchUm(input.sensor), declinationDeg)

        val untrackedSec = minOf(rule500Sec, npfSec)
        // Looney 11 exposure for this lens (1/125 s at f/8, scaled by the
        // f-number — see [moonExposureSec]).
        val moonExposure = moonExposureSec(apertureF)
        val recommendedSec = when {
            !input.tracked -> untrackedSec
            input.target == AstroCalcTarget.MOON -> moonExposure
            input.target == AstroCalcTarget.PLANET -> minOf(untrackedSec, TRACKED_PLANET_CAP_SEC)
            else -> TRACKED_DEEP_SKY_CAP_SEC
        }.coerceAtLeast(1.0 / 8000.0) // fastest mechanical shutter; keeps frames finite

        val frames = when (input.target) {
            AstroCalcTarget.MOON -> MOON_FRAMES
            AstroCalcTarget.PLANET -> PLANET_FRAMES
            else -> {
                val targetSeconds = (if (input.tracked) TRACKED_TARGET_MINUTES else UNTRACKED_TARGET_MINUTES) * 60.0
                maxOf(1, ceil(targetSeconds / recommendedSec).toInt())
            }
        }

        val suggestedIso = suggestedIso(input.target, lightPollution, moonIllumination)

        val warnings = buildList {
            // Enum order: TRAIL_RISK, MOON_INTERFERENCE, TOO_BRIGHT, TRACKER_RECOMMENDED.
            if (recommendedSec < 1.0 &&
                (input.target == AstroCalcTarget.DEEP_SKY || input.target == AstroCalcTarget.MILKY_WAY)
            ) {
                add(AstroCalcWarning.TRAIL_RISK)
            }
            val brightMoon = moonIllumination > BRIGHT_MOON_THRESHOLD && input.target != AstroCalcTarget.MOON
            if (brightMoon) add(AstroCalcWarning.MOON_INTERFERENCE)
            // Bright target, little ISO headroom left: highlights will clip.
            // Tracked planet: suggested ISO already at (or near) the 100
            // floor. Moon: any trailing-limited (untracked) exposure is
            // far longer than the Looney 11 exposure for this lens; a
            // tracked Moon shoots at that exposure, the correct one, so it
            // never warns here. (The ISO test cannot apply to the Moon:
            // its base ISO is already 100, the floor, so
            // `suggestedIso <= 200` would be true for every tracked Moon
            // and the warning would fire even on the correct exposure.)
            val tooBright = when (input.target) {
                AstroCalcTarget.MOON ->
                    !input.tracked && recommendedSec > moonExposure
                AstroCalcTarget.PLANET -> input.tracked && suggestedIso <= 200
                else -> false
            }
            if (tooBright) add(AstroCalcWarning.TOO_BRIGHT)
            if (!input.tracked && npfSec < 5.0 &&
                (input.target == AstroCalcTarget.DEEP_SKY || input.target == AstroCalcTarget.MILKY_WAY)
            ) {
                add(AstroCalcWarning.TRACKER_RECOMMENDED)
            }
        }

        return AstroCalcResult(
            rule500Sec = rule500Sec,
            npfSec = npfSec,
            recommendedExposureSec = recommendedSec,
            frames = frames,
            totalMinutes = frames * recommendedSec / 60.0,
            snrGain = stackingGain(frames),
            suggestedIso = suggestedIso,
            focalRatio = apertureF,
            warnings = warnings,
        )
    }

    /**
     * Rule of 500: longest untracked exposure before stars trail,
     * `500 / focalMm` seconds.
     *
     * Approximation, in wide use since film days: it assumes ~20–30 µm of
     * acceptable trail on the sensor and was tuned for full-frame prints,
     * so it is optimistic on high-resolution sensors (small pixels show
     * trailing sooner) and pessimistic for small prints. Pass the
     * full-frame-equivalent focal length — [calculate] multiplies the
     * marked focal length by the sensor crop factor first.
     */
    fun rule500(focalMm: Double): Double {
        if (focalMm <= 0) return Double.NaN
        return 500.0 / focalMm
    }

    /**
     * NPF rule (Frédéric Michaud): longest untracked exposure before stars
     * trail, `(35 · N + 30 · p) / f` seconds, where N is the f-number,
     * p the pixel pitch in µm and f the focal length in mm.
     *
     * Unlike the 500 rule it accounts for aperture (a faster lens tolerates
     * a longer exposure before the trail exceeds the pixel) and pixel size.
     * The result is divided by cos(declination): stars near the celestial
     * equator move fastest across the frame, stars near the poles barely
     * move, so the same trailing allows a longer exposure there. The
     * declination is clamped to ±89° so the correction stays finite
     * (at the pole itself the stars only rotate in place).
     *
     * Source: Frédéric Michaud, "Règle NPF" (2014), as popularised by
     * Lonely Speck / Ian Norman's NPF-rule write-ups.
     */
    fun npf(focalMm: Double, apertureF: Double, pixelPitchUm: Double, declinationDeg: Double): Double {
        if (focalMm <= 0 || apertureF <= 0 || pixelPitchUm <= 0) return Double.NaN
        val decRad = declinationDeg.coerceIn(-89.0, 89.0) * PI / 180.0
        return (35.0 * apertureF + 30.0 * pixelPitchUm) / focalMm / cos(decRad)
    }

    /**
     * Moon exposure from the Looney 11 rule: 1/125 s at f/8, ISO 100,
     * scaled by (N / 8)² for the actual f-number N — the Moon's surface
     * brightness is fixed, so a faster lens needs a shorter exposure for
     * the same exposure value (two stops faster at f/4, so 1/500 s
     * there; about one stop slower at f/11, so ≈ 1/66 s). [TRACKED_MOON_EXPOSURE_SEC]
     * is the f/8 reference value this scales from.
     */
    fun moonExposureSec(apertureF: Double): Double {
        if (apertureF <= 0) return Double.NaN
        val ratio = apertureF / 8.0
        return TRACKED_MOON_EXPOSURE_SEC * ratio * ratio
    }

    /**
     * Pixel pitch in µm, estimated from the sensor's physical width and a
     * typical resolution for that sensor class — the app knows the sensor
     * size, not the camera model, so the megapixels are an assumption:
     *
     * - Full frame 24 MP (6000 × 4000): 36.0 / 6000 → 6.00 µm
     * - APS-C 24 MP (6000 × 4000): 23.6 / 6000 → 3.93 µm
     * - Micro Four Thirds 20 MP (5184 × 3888): 17.3 / 5184 → 3.34 µm
     * - 1-inch 20 MP (5472 × 3648): 13.2 / 5472 → 2.41 µm
     * - Phone 1/1.3" 50 MP (8192 × 6144): 9.8 / 8192 → 1.20 µm
     *
     * The phone value is the physical photosite pitch; most 50 MP phone
     * sensors are quad-bayer, so the effective colour pitch after binning
     * is ~2× larger and the NPF time from this value is conservative
     * (shorter than the binned reality). High-resolution variants of a
     * class (e.g. 45–60 MP full frame, ~4 µm) likewise get a shorter NPF
     * than the 24 MP estimate — the estimate errs on the safe side.
     *
     * An unknown sensor falls back to a 24 MP 3:2 estimate from its width
     * and aspect ratio.
     */
    fun pixelPitchUm(sensor: SensorPreset): Double {
        val horizontalPx = when (sensor) {
            SensorPresets.FULL_FRAME -> 6000.0
            SensorPresets.APS_C -> 6000.0
            SensorPresets.MICRO_FOUR_THIRDS -> 5184.0
            SensorPresets.ONE_INCH -> 5472.0
            SensorPresets.PHONE -> 8192.0
            else -> sqrt(24_000_000.0 * sensor.aspect)
        }
        if (horizontalPx <= 0 || sensor.widthMm <= 0) return Double.NaN
        return sensor.widthMm / horizontalPx * 1000.0
    }

    /**
     * Stacking gain: stacking N frames improves the signal-to-noise ratio
     * by √N (random noise averages down while signal adds up), assuming
     * the frames are aligned and the noise is uncorrelated between frames.
     * Read noise and fixed-pattern noise do not average out this way, so
     * the real gain is smaller — √N is the optimistic ceiling.
     */
    fun stackingGain(frames: Int): Double {
        if (frames <= 0) return 0.0
        return sqrt(frames.toDouble())
    }

    /**
     * Suggested ISO: the target's [AstroCalcTarget.baseIso], reduced when
     * the sky is bright — divide by 2 at light-pollution level ≥ 4, by 4
     * at level 5 for a faint target ([AstroCalcTarget.DEEP_SKY] /
     * [AstroCalcTarget.MILKY_WAY]) — and halved again when a bright Moon
     * (> 70% lit) interferes with any target but the Moon itself. The
     * reductions stack (light pollution first, then moonlight). Clamped to
     * 100–6400.
     *
     * Rationale: sky glow and moonlight add background signal that fills
     * the sensor's dynamic range; lowering ISO keeps the background off
     * the sensor's ceiling and is recovered by stacking more frames.
     * These are coarse halving steps, not a photometric model.
     */
    private fun suggestedIso(target: AstroCalcTarget, lightPollution: Int, moonIllumination: Double): Int {
        val faint = target == AstroCalcTarget.DEEP_SKY || target == AstroCalcTarget.MILKY_WAY
        var iso = target.baseIso
        if (lightPollution >= 5 && faint) {
            iso /= 4
        } else if (lightPollution >= 4) {
            iso /= 2
        }
        if (moonIllumination > BRIGHT_MOON_THRESHOLD && target != AstroCalcTarget.MOON) {
            iso /= 2
        }
        return iso.coerceIn(100, 6400)
    }
}
