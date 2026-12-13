package dev.aetheria.ui.theme

import androidx.compose.runtime.Immutable
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.PaletteStyle
import dev.aetheria.data.Sky
import dev.aetheria.data.WeatherInfo

/** Conditions driving the weather colour source and the live sky; null before data loads. */
@Immutable
data class WeatherMood(
    val code: Int,
    val isDay: Boolean,
) {
    /** Thunderstorm with hail (WMO 96 / 99). */
    val hail: Boolean get() = code == 96 || code == 99
    val sky: Sky get() = WeatherInfo.sky(code)
    val kind: SkyKind get() = SkyKind.of(sky, isDay)
}

/** Visual recipe for one sky: the seed and accent driving the Material colour
 * scheme, the gradient stops for light and dark themes (top → middle →
 * horizon), and the glow / particle colours. Seeds are hand-picked to stay off
 * purple; nights lean navy. */
@Immutable
data class SkyLook(
    /** Seed colour for the generated scheme. */
    val seed: Long,
    /** Accent colour for the generated scheme. */
    val accent: Long,
    /** Pinned primary chroma, when the look needs one (cloudy / stormy skies). */
    val primaryChroma: Double?,
    /** Gradient stops for the light theme, top → middle → horizon. */
    val light: LongArray,
    /** Gradient stops for the dark theme, top → middle → horizon. */
    val dark: LongArray,
    /** Rain, snow, cloud and star colour. */
    val particle: Long,
    /** Sun / moon / lightning glow. */
    val glow: Long,
)

/** Every look the sky can take, day and night, for each weather family. */
enum class SkyKind(
    @StringRes private val labelRes: Int,
    /** A representative WMO code for this look (used for previews and wet checks). */
    val sample: Int,
    val isDay: Boolean,
    val look: SkyLook,
) {
    CLEAR_DAY(
        labelRes = R.string.s_sky_clear_day, sample = 0, isDay = true,
        look = SkyLook(
            seed = 0xFFF5A623, accent = 0xFFFFC83D, primaryChroma = null,
            light = longArrayOf(0xFFFFBE5C, 0xFFFFD993, 0xFFFFF0D4),
            dark = longArrayOf(0xFF2A64A8, 0xFF1D4A80, 0xFF112C4E),
            glow = 0xFFFFC65C, particle = 0xFFFFFFFF,
        ),
    ),
    CLEAR_NIGHT(
        labelRes = R.string.s_sky_clear_night, sample = 0, isDay = false,
        look = SkyLook(
            seed = 0xFF2B4C8F, accent = 0xFFE8C66A, primaryChroma = null,
            light = longArrayOf(0xFF8EA5D8, 0xFFB4C3E6, 0xFFDCE4F5),
            dark = longArrayOf(0xFF0A1633, 0xFF0E1F45, 0xFF0B1530),
            glow = 0xFFCFDBFF, particle = 0xFFFFFFFF,
        ),
    ),
    PARTLY_DAY(
        labelRes = R.string.s_sky_partly_day, sample = 2, isDay = true,
        look = SkyLook(
            seed = 0xFF5DA9E9, accent = 0xFFF4B740, primaryChroma = null,
            light = longArrayOf(0xFF7DBDF0, 0xFFA8D3F5, 0xFFDCEEFB),
            dark = longArrayOf(0xFF1C4A78, 0xFF1A3B5E, 0xFF12283F),
            glow = 0xFFFFE08A, particle = 0xFFFFFFFF,
        ),
    ),
    PARTLY_NIGHT(
        labelRes = R.string.s_sky_partly_night, sample = 2, isDay = false,
        look = SkyLook(
            seed = 0xFF34558B, accent = 0xFFD9BE72, primaryChroma = null,
            light = longArrayOf(0xFF97A9CF, 0xFFB9C6E2, 0xFFE0E6F3),
            dark = longArrayOf(0xFF0F1A36, 0xFF16233F, 0xFF111A2C),
            glow = 0xFFC9D4F2, particle = 0xFF8C99B5,
        ),
    ),
    CLOUDY_DAY(
        labelRes = R.string.s_sky_cloudy_day, sample = 3, isDay = true,
        look = SkyLook(
            seed = 0xFF66788A, accent = 0xFF5E9AA8, primaryChroma = 14.0,
            light = longArrayOf(0xFF9AA6B4, 0xFFBAC3CD, 0xFFE1E6EB),
            dark = longArrayOf(0xFF2E3640, 0xFF262D36, 0xFF1B2027),
            glow = 0xFFE6EBF0, particle = 0xFFDDE3EA,
        ),
    ),
    CLOUDY_NIGHT(
        labelRes = R.string.s_sky_cloudy_night, sample = 3, isDay = false,
        look = SkyLook(
            seed = 0xFF4B5868, accent = 0xFF6F9FB8, primaryChroma = 12.0,
            light = longArrayOf(0xFF8E97A6, 0xFFB0B8C4, 0xFFDCE0E7),
            dark = longArrayOf(0xFF1A1E25, 0xFF171B21, 0xFF121519),
            glow = 0xFF9AA4B4, particle = 0xFF4A5260,
        ),
    ),
    FOG_DAY(
        labelRes = R.string.s_sky_fog_day, sample = 45, isDay = true,
        look = SkyLook(
            seed = 0xFF87A08F, accent = 0xFFA3B18A, primaryChroma = 16.0,
            light = longArrayOf(0xFFB3C2B8, 0xFFCAD5CE, 0xFFE7ECE8),
            dark = longArrayOf(0xFF2E3833, 0xFF27302C, 0xFF1C2320),
            glow = 0xFFF0F4F1, particle = 0xFFE8EEEA,
        ),
    ),
    FOG_NIGHT(
        labelRes = R.string.s_sky_fog_night, sample = 45, isDay = false,
        look = SkyLook(
            seed = 0xFF5F7468, accent = 0xFF8FA383, primaryChroma = 14.0,
            light = longArrayOf(0xFFA5B2AB, 0xFFC2CCC6, 0xFFE2E7E4),
            dark = longArrayOf(0xFF1C2320, 0xFF18201D, 0xFF121714),
            glow = 0xFF9AA79F, particle = 0xFF6E7C74,
        ),
    ),
    DRIZZLE_DAY(
        labelRes = R.string.s_sky_drizzle_day, sample = 53, isDay = true,
        look = SkyLook(
            seed = 0xFF4A9BAE, accent = 0xFF7FB8C9, primaryChroma = null,
            light = longArrayOf(0xFF8DBCC8, 0xFFAFD0D8, 0xFFDDECEF),
            dark = longArrayOf(0xFF1E4550, 0xFF193A43, 0xFF132A30),
            glow = 0xFFE0F2F6, particle = 0xFFCFE8F0,
        ),
    ),
    DRIZZLE_NIGHT(
        labelRes = R.string.s_sky_drizzle_night, sample = 53, isDay = false,
        look = SkyLook(
            seed = 0xFF2F6F80, accent = 0xFF6FA6C0, primaryChroma = null,
            light = longArrayOf(0xFF8FA9B8, 0xFFB0C4CF, 0xFFDCE6EB),
            dark = longArrayOf(0xFF0F2630, 0xFF112A33, 0xFF0D1C22),
            glow = 0xFFA9C8D6, particle = 0xFF9FC4D4,
        ),
    ),
    RAIN_DAY(
        labelRes = R.string.s_sky_rain_day, sample = 63, isDay = true,
        look = SkyLook(
            seed = 0xFF2C7DA0, accent = 0xFF45B0C2, primaryChroma = null,
            light = longArrayOf(0xFF6FA3B8, 0xFF95BCCB, 0xFFD4E5EB),
            dark = longArrayOf(0xFF173E52, 0xFF143444, 0xFF0F2531),
            glow = 0xFFDDF0F8, particle = 0xFFD9EEF7,
        ),
    ),
    RAIN_NIGHT(
        labelRes = R.string.s_sky_rain_night, sample = 63, isDay = false,
        look = SkyLook(
            seed = 0xFF1F5C78, accent = 0xFF4FA3B8, primaryChroma = null,
            light = longArrayOf(0xFF7F98AE, 0xFFA3B8C8, 0xFFD9E2EA),
            dark = longArrayOf(0xFF0B1C28, 0xFF0E2230, 0xFF0A1720),
            glow = 0xFF9DBFD2, particle = 0xFF9CC3D8,
        ),
    ),
    FREEZING_DAY(
        labelRes = R.string.s_sky_freezing_day, sample = 66, isDay = true,
        look = SkyLook(
            seed = 0xFF3FB8D0, accent = 0xFF7FB2E5, primaryChroma = null,
            light = longArrayOf(0xFF7FD3E3, 0xFFA9E3EE, 0xFFE0F6FA),
            dark = longArrayOf(0xFF134B58, 0xFF123D48, 0xFF0D2B33),
            glow = 0xFFE6FBFF, particle = 0xFFE6FBFF,
        ),
    ),
    FREEZING_NIGHT(
        labelRes = R.string.s_sky_freezing_night, sample = 66, isDay = false,
        look = SkyLook(
            seed = 0xFF2A8299, accent = 0xFF79A9D8, primaryChroma = null,
            light = longArrayOf(0xFF86B9C8, 0xFFAACFDA, 0xFFDCEEF2),
            dark = longArrayOf(0xFF0A2630, 0xFF0C2C36, 0xFF081D24),
            glow = 0xFFB5E6F0, particle = 0xFFC4EEF7,
        ),
    ),
    SNOW_DAY(
        labelRes = R.string.s_sky_snow_day, sample = 73, isDay = true,
        look = SkyLook(
            seed = 0xFF8DB3DA, accent = 0xFF9CC9E8, primaryChroma = null,
            light = longArrayOf(0xFFB8CDE3, 0xFFD2E0EE, 0xFFF0F5FA),
            dark = longArrayOf(0xFF2A3B52, 0xFF233245, 0xFF1A2533),
            glow = 0xFFFFFFFF, particle = 0xFFFFFFFF,
        ),
    ),
    SNOW_NIGHT(
        labelRes = R.string.s_sky_snow_night, sample = 73, isDay = false,
        look = SkyLook(
            seed = 0xFF5E80AB, accent = 0xFF8DB9DC, primaryChroma = null,
            light = longArrayOf(0xFFA6B6CF, 0xFFC6D2E3, 0xFFE8EDF5),
            dark = longArrayOf(0xFF141E30, 0xFF18233A, 0xFF111827),
            glow = 0xFFDCE6F5, particle = 0xFFF2F6FF,
        ),
    ),
    THUNDER_DAY(
        labelRes = R.string.s_sky_thunder_day, sample = 95, isDay = true,
        look = SkyLook(
            seed = 0xFF4A5059, accent = 0xFFFFD60A, primaryChroma = 8.0,
            light = longArrayOf(0xFF9AA0A8, 0xFFB6BAC0, 0xFFDCDEE1),
            dark = longArrayOf(0xFF1B1D22, 0xFF202329, 0xFF15171B),
            glow = 0xFFFFE14D, particle = 0xFFD0D8E0,
        ),
    ),
    THUNDER_NIGHT(
        labelRes = R.string.s_sky_thunder_night, sample = 95, isDay = false,
        look = SkyLook(
            seed = 0xFF3A3F47, accent = 0xFFFFD60A, primaryChroma = 6.0,
            light = longArrayOf(0xFF8C929B, 0xFFA9AEB5, 0xFFD6D8DC),
            dark = longArrayOf(0xFF0E0F12, 0xFF15171B, 0xFF0E0F12),
            glow = 0xFFFFE14D, particle = 0xFFB8C0CA,
        ),
    ),
    ;

    /** A mood that previews this look (used by the appearance screen). */
    val mood: WeatherMood get() = WeatherMood(sample, isDay)

    /** Whether this look has falling precipitation (drizzle, rain, freezing rain, thunder). */
    val wet: Boolean get() = sample in 50..69 || sample >= 95

    // Flat accessors kept so callers don't need to reach into [look].
    val seed: Long get() = look.seed
    val accent: Long get() = look.accent
    val primaryChroma: Double? get() = look.primaryChroma
    val lightSky: LongArray get() = look.light
    val darkSky: LongArray get() = look.dark
    val glow: Long get() = look.glow
    val particle: Long get() = look.particle

    /** Translated display name of this sky. */
    val label: String get() = L.s(labelRes)

    companion object {
        /** Used before the first forecast arrives. */
        val Default = PARTLY_DAY

        /** Day / night pair for each weather family. */
        private val BY_FAMILY: Map<Sky, Pair<SkyKind, SkyKind>> = mapOf(
            Sky.CLEAR to (CLEAR_DAY to CLEAR_NIGHT),
            Sky.PARTLY to (PARTLY_DAY to PARTLY_NIGHT),
            Sky.CLOUDY to (CLOUDY_DAY to CLOUDY_NIGHT),
            Sky.FOG to (FOG_DAY to FOG_NIGHT),
            Sky.DRIZZLE to (DRIZZLE_DAY to DRIZZLE_NIGHT),
            Sky.RAIN to (RAIN_DAY to RAIN_NIGHT),
            Sky.FREEZING to (FREEZING_DAY to FREEZING_NIGHT),
            Sky.SNOW to (SNOW_DAY to SNOW_NIGHT),
            Sky.THUNDER to (THUNDER_DAY to THUNDER_NIGHT),
        )

        fun of(sky: Sky, isDay: Boolean): SkyKind {
            val (day, night) = BY_FAMILY.getValue(sky)
            return if (isDay) day else night
        }
    }

    fun spec(style: PaletteStyle): SchemeGen.Spec =
        SchemeGen.Spec(style = style, seed = seed.toInt(), accent = accent.toInt(), primaryChroma = primaryChroma)
}

/** Resolved sky colours for the current theme: a top → [mid] → [horizon]
 * gradient that should fade into `colorScheme.background` below, plus the
 * glow/particle colours and [onSky], a readable content colour. */
@Immutable
data class SkyPalette(
    /** Overall strength of particles / glows (lower on OLED so the sky stays subtle). */
    val intensity: Float,
    val kind: SkyKind,
    val top: Color,
    val horizon: Color,
    val mid: Color,
    val particle: Color,
    val glow: Color,
    val onSky: Color,
)

/** Gradient stops for [kind] in the current theme, as resolved colours. */
private fun SkyKind.gradientStops(dark: Boolean): Triple<Color, Color, Color> {
    val stops = if (dark) look.dark else look.light
    return Triple(Color(stops[0]), Color(stops[1]), Color(stops[2]))
}

/** On OLED the horizon is pure black and the top only hints at the sky, so the
 * gradient stays subtle against the black background. */
private fun Triple<Color, Color, Color>.dimmedForOled(dark: Boolean, oled: Boolean): Triple<Color, Color, Color> {
    if (!dark || !oled) return this
    return Triple(
        lerp(first, Color.Black, 0.3f),
        lerp(second, Color.Black, 0.6f),
        Color.Black,
    )
}

/** Particle colour for [kind]. On light skies rain streaks need to be darker
 * than the sky to show up at all, so wet looks get pulled toward slate blue. */
private fun SkyKind.particleColor(dark: Boolean): Color =
    if (!dark && wet) lerp(Color(look.particle), Color(0xFF2F4E66), 0.6f) else Color(look.particle)

/** Overall particle / glow strength for the current theme. */
private fun skyIntensity(dark: Boolean, oled: Boolean): Float = when {
    dark && oled -> 0.7f
    dark -> 0.9f
    else -> 1f
}

/** Sky colours for [kind] in the current theme. */
fun skyPalette(kind: SkyKind, dark: Boolean, oled: Boolean): SkyPalette {
    val (top, mid, horizon) = kind.gradientStops(dark).dimmedForOled(dark, oled)
    val onSky = if (dark) Color(0xFFF4F6FA) else Color(0xFF15181D)
    return SkyPalette(
        intensity = skyIntensity(dark, oled),
        kind = kind,
        top = top,
        horizon = horizon,
        mid = mid,
        particle = kind.particleColor(dark),
        glow = Color(kind.look.glow),
        onSky = onSky,
    )
}
