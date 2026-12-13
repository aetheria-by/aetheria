@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.theme

import android.app.Activity
import android.view.View
import dev.aetheria.data.CardStyle
import android.content.Context
import android.os.Build
import dev.aetheria.data.ColorSource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.isSystemInDarkTheme
import dev.aetheria.data.FontStyle
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import dev.aetheria.data.Settings
import androidx.compose.material3.dynamicDarkColorScheme
import dev.aetheria.data.ThemeMode
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Fallback palette (seed: sky blue) for devices without Material You (Android < 12).
// One role per line: the light and dark tables are long, and grouping them by
// family (primary / secondary / tertiary / error / surfaces) keeps the pairs
// readable when a value has to change.
internal val DarkScheme = darkColorScheme(
    // Primary
    primary = Color(0xFFA5C8FF),
    onPrimary = Color(0xFF00315E),
    primaryContainer = Color(0xFF0E4A85),
    onPrimaryContainer = Color(0xFFD4E3FF),
    inversePrimary = Color(0xFF2E6BB0),
    // Secondary
    secondary = Color(0xFFBCC7DC),
    onSecondary = Color(0xFF263141),
    secondaryContainer = Color(0xFF3D4758),
    onSecondaryContainer = Color(0xFFD8E3F8),
    // Tertiary
    tertiary = Color(0xFFFFB871),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBE),
    // Error
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    // Background / surface
    background = Color(0xFF111318),
    onBackground = Color(0xFFE1E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE1E2E9),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C6CF),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E),
    inverseSurface = Color(0xFFE1E2E9),
    inverseOnSurface = Color(0xFF2E3135),
    // Surface containers, lowest → highest
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
    surfaceDim = Color(0xFF111318),
    surfaceBright = Color(0xFF37393E),
)

internal val LightScheme = lightColorScheme(
    // Primary
    primary = Color(0xFF2E6BB0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4E3FF),
    onPrimaryContainer = Color(0xFF001C3A),
    inversePrimary = Color(0xFFA5C8FF),
    // Secondary
    secondary = Color(0xFF545F71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E3F8),
    onSecondaryContainer = Color(0xFF111C2B),
    // Tertiary
    tertiary = Color(0xFF8A5100),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2C1600),
    // Error
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    // Background / surface
    background = Color(0xFFF8F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C6CF),
    inverseSurface = Color(0xFF2E3135),
    inverseOnSurface = Color(0xFFEFF0F7),
    // Surface containers, lowest → highest
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F3FA),
    surfaceContainer = Color(0xFFECEEF4),
    surfaceContainerHigh = Color(0xFFE6E8EE),
    surfaceContainerHighest = Color(0xFFE1E2E9),
    surfaceDim = Color(0xFFD8DAE0),
    surfaceBright = Color(0xFFF8F9FF),
)

/**
 * True-black variant for OLED panels: pure black backgrounds. Containers keep
 * their normal dark grays (fixed, NOT dimmed): dimming them toward black
 * crushed the cards to near-black on the black background, so in OLED they
 * looked transparent. With the fixed values the cards read as very dark gray,
 * one tonal step below the chips, exactly as in normal dark mode. The
 * container values (#141414 / #1B1B1B / #222222) are about 50% darker than the
 * plain dark ones, dark gray, almost black, but still distinct from the black
 * background and from each other.
 */
fun ColorScheme.toOled(): ColorScheme {
    fun towardBlack(color: Color, fraction: Float) = lerp(color, Color.Black, fraction)
    val oled = copy(
        surfaceContainerLow = towardBlack(surfaceContainerLow, 0.65f),
        surfaceContainer = Color(0xFF141414),
        surfaceContainerHigh = Color(0xFF1B1B1B),
        surfaceContainerHighest = Color(0xFF222222),
        surfaceBright = towardBlack(surfaceBright, 0.4f),
        surfaceVariant = towardBlack(surfaceVariant, 0.4f),
        primaryContainer = towardBlack(primaryContainer, 0.35f),
        secondaryContainer = towardBlack(secondaryContainer, 0.35f),
        tertiaryContainer = towardBlack(tertiaryContainer, 0.35f),
        background = Color.Black,
        surface = Color.Black,
        inverseOnSurface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
    )
    return oled
}

/**
 * Neutral interface chrome: white on black (black on white in the light
 * theme). The sky, the weather icons and the data ramps (temperature, UV,
 * wind, rain) carry their own colours through [SkyPalette] and their own
 * ramps, not through the Material roles, so they stay coloured; what this
 * strips is the hue the sky seed leaks into switches, buttons, selected
 * badges, tinted icons and focused borders. Every role is reduced to the grey
 * of the same lightness, except the primary family, which is pinned to the
 * pill's own pair (white capsule / black glyph), and the error family, which
 * is semantic and keeps its red. Applied before [toOled], so the OLED
 * surfaces still win where they are defined.
 */
fun ColorScheme.toNeutralChrome(dark: Boolean): ColorScheme {
    fun g(c: Color): Color {
        val v = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
        return Color(v, v, v, c.alpha)
    }
    return copy(
        primary = if (dark) Color.White else Color(0xFF111111),
        onPrimary = if (dark) Color.Black else Color.White,
        primaryContainer = if (dark) Color(0xFF2E2E2E) else Color(0xFFE4E4E4),
        onPrimaryContainer = if (dark) Color(0xFFF2F2F2) else Color(0xFF111111),
        inversePrimary = g(inversePrimary),
        secondary = g(secondary),
        onSecondary = g(onSecondary),
        secondaryContainer = g(secondaryContainer),
        onSecondaryContainer = g(onSecondaryContainer),
        tertiary = g(tertiary),
        onTertiary = g(onTertiary),
        tertiaryContainer = g(tertiaryContainer),
        onTertiaryContainer = g(onTertiaryContainer),
        background = g(background),
        onBackground = g(onBackground),
        surface = g(surface),
        onSurface = g(onSurface),
        surfaceVariant = g(surfaceVariant),
        onSurfaceVariant = g(onSurfaceVariant),
        surfaceTint = g(surfaceTint),
        outline = g(outline),
        outlineVariant = g(outlineVariant),
        inverseSurface = g(inverseSurface),
        inverseOnSurface = g(inverseOnSurface),
        surfaceContainerLowest = g(surfaceContainerLowest),
        surfaceContainerLow = g(surfaceContainerLow),
        surfaceContainer = g(surfaceContainer),
        surfaceContainerHigh = g(surfaceContainerHigh),
        surfaceContainerHighest = g(surfaceContainerHighest),
        surfaceDim = g(surfaceDim),
        surfaceBright = g(surfaceBright),
        // Fixed roles too: the patch left them tinted, and unbrown()
        // can swap a container for its fixed dim tone.
        primaryFixed = g(primaryFixed),
        primaryFixedDim = g(primaryFixedDim),
        onPrimaryFixed = g(onPrimaryFixed),
        onPrimaryFixedVariant = g(onPrimaryFixedVariant),
        secondaryFixed = g(secondaryFixed),
        secondaryFixedDim = g(secondaryFixedDim),
        onSecondaryFixed = g(onSecondaryFixed),
        onSecondaryFixedVariant = g(onSecondaryFixedVariant),
        tertiaryFixed = g(tertiaryFixed),
        tertiaryFixedDim = g(tertiaryFixedDim),
        onTertiaryFixed = g(onTertiaryFixed),
        onTertiaryFixedVariant = g(onTertiaryFixedVariant),
        scrim = g(scrim),
    )
}

/** Colours the app reads outside MaterialTheme (sky, OLED, icon style). */
@Immutable
data class AppColors(val isDark: Boolean,
    /** Dark theme with true-black surfaces. */
    val oled: Boolean = false,
    val monoIcons: Boolean = false,
    val cardStyle: CardStyle = CardStyle.FILLED,
    /** Sky gradient + glow colours for the current mood and theme; use it for backdrops behind content. */
    val sky: SkyPalette = skyPalette(SkyKind.Default, isDark, oled),
    /** Conditions the colours were picked for (null before the first forecast). */
    val mood: WeatherMood? = null,
)

val LocalAppColors = staticCompositionLocalOf { AppColors(isDark = false) }

/** Light/dark as chosen in settings. */
@Composable
fun Settings.prefersDark(): Boolean {
    if (theme == ThemeMode.LIGHT) return false
    if (theme == ThemeMode.DARK) return true
    return isSystemInDarkTheme()
}

/** The colour scheme [settings] asks for, without animation. [mood] drives the
 * WEATHER source (and MATERIAL_YOU below Android 12). */
fun targetScheme(context: Context, settings: Settings, kind: SkyKind, dark: Boolean): ColorScheme {
    val base = when (settings.colorSource) {
        ColorSource.MATERIAL_YOU ->
            if (Build.VERSION.SDK_INT >= 31) {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                SchemeGen.scheme(kind.spec(settings.paletteStyle), dark)
            }
        ColorSource.WEATHER ->
            SchemeGen.scheme(kind.spec(settings.paletteStyle), dark)
    }
    // WEATHER (default): neutral chrome, the sky keeps its colour through
    // SkyPalette. MATERIAL_YOU ("Plano de fundo") is the opt-in that tints
    // the interface, by the person's own choice.
    val chrome = if (settings.colorSource == ColorSource.WEATHER) base.toNeutralChrome(dark) else base
    val oledAdjusted = if (dark && settings.oled) chrome.toOled() else chrome
    return if (dark) oledAdjusted.unbrown() else oledAdjusted
}

/** Dark orange/amber containers read as brown. In dark themes, warm containers
 * are swapped for their bright "fixed dim" tone (golden pills with dark text)
 * so sunny themes stay sunny. */
fun ColorScheme.unbrown(): ColorScheme {
    fun isBrownish(color: Color): Boolean {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        return hsv[0] in 20f..66f && hsv[1] > 0.18f && hsv[2] < 0.55f
    }
    val fixPrimary = isBrownish(primaryContainer)
    val fixSecondary = isBrownish(secondaryContainer)
    val fixTertiary = isBrownish(tertiaryContainer)
    val fixed = copy(
        primaryContainer = if (fixPrimary) primaryFixedDim else primaryContainer,
        onPrimaryContainer = if (fixPrimary) onPrimaryFixed else onPrimaryContainer,
        secondaryContainer = if (fixSecondary) secondaryFixedDim else secondaryContainer,
        onSecondaryContainer = if (fixSecondary) onSecondaryFixed else onSecondaryContainer,
        tertiaryContainer = if (fixTertiary) tertiaryFixedDim else tertiaryContainer,
        onTertiaryContainer = if (fixTertiary) onTertiaryFixed else onTertiaryContainer,
    )
    return fixed
}

/** Remembers the target scheme for the current settings, mood and theme. */
@Composable
fun rememberTargetScheme(settings: Settings, mood: WeatherMood?, dark: Boolean): ColorScheme {
    val kind = mood?.kind ?: SkyKind.Default
    val context = LocalContext.current
    val keys = arrayOf<Any?>(settings.colorSource, settings.paletteStyle, settings.oled, kind, dark)
    return remember(*keys) { targetScheme(context, settings, kind, dark) }
}

/** App theme. The sky is coloured by the weather; the interface chrome is neutral
 * ([ColorSource.WEATHER], default) or tinted by the wallpaper
 * ([ColorSource.MATERIAL_YOU]), and every colour role animates (~600 ms) when
 * the weather, theme or source changes.
 * @param mood current conditions from the forecast; null before data loads (a soft sky blue is used). */
@Composable
fun WeatherTheme(settings: Settings, mood: WeatherMood? = null, content: @Composable () -> Unit) {
    val dark = settings.prefersDark()
    val kind = mood?.kind ?: SkyKind.Default
    val typography = remember(settings.fontStyle, settings.fontEdges) {
        AppType.typography(settings.fontStyle, settings.fontEdges, spaceGrotesk = settings.fontStyle == FontStyle.GROTESK)
    }
    val scheme = animateColorScheme(rememberTargetScheme(settings, mood, dark))
    val sky = remember(kind, dark, settings.oled) { skyPalette(kind, dark, settings.oled) }
    applyEdgeToEdge(dark)

    val app = AppColors(isDark = dark,
        oled = dark && settings.oled,
        monoIcons = settings.monoIcons,
        cardStyle = settings.cardStyle,
        sky = sky,
        mood = mood,
    )
    CompositionLocalProvider(LocalAppColors provides app) { AppThemeContent(scheme, typography, content) }
}

/** Draws behind the system bars and tints them for the current theme. */
@Composable
private fun applyEdgeToEdge(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect { applyWindowBars(view, dark) }
}

private fun applyWindowBars(view: View, dark: Boolean) {
    val window = (view.context as? Activity)?.window ?: return
    val controller = WindowCompat.getInsetsController(window, view)
    controller.isAppearanceLightStatusBars = !dark
    controller.isAppearanceLightNavigationBars = !dark
}

/** Applies the resolved scheme, typography and motion to the content. */
@Composable
private fun AppThemeContent(
    scheme: ColorScheme,
    typography: Typography,
    content: @Composable () -> Unit,
) = MaterialExpressiveTheme(
    content = content,
    colorScheme = scheme,
    typography = typography,
    motionScheme = MotionScheme.expressive(),
)

private val RoleAnimation: AnimationSpec<Color> = tween(600, easing = FastOutSlowInEasing)

@Composable
private fun Color.animated(): Color = animateColorAsState(this, RoleAnimation, label = "role").value

/**
 * Animates every role of [target] so a weather change sweeps smoothly through
 * the whole UI. The roles are animated in [ColorScheme] constructor order and
 * then dealt back out by index, so the list below must stay in that order.
 */
@Composable
fun animateColorScheme(target: ColorScheme): ColorScheme {
    val animated = listOf(
        target.primary,
        target.onPrimary,
        target.primaryContainer,
        target.onPrimaryContainer,
        target.inversePrimary,
        target.secondary,
        target.onSecondary,
        target.secondaryContainer,
        target.onSecondaryContainer,
        target.tertiary,
        target.onTertiary,
        target.tertiaryContainer,
        target.onTertiaryContainer,
        target.background,
        target.onBackground,
        target.surface,
        target.onSurface,
        target.surfaceVariant,
        target.onSurfaceVariant,
        target.surfaceTint,
        target.inverseSurface,
        target.inverseOnSurface,
        target.error,
        target.onError,
        target.errorContainer,
        target.onErrorContainer,
        target.outline,
        target.outlineVariant,
        target.scrim,
        target.surfaceBright,
        target.surfaceDim,
        target.surfaceContainer,
        target.surfaceContainerHigh,
        target.surfaceContainerHighest,
        target.surfaceContainerLow,
        target.surfaceContainerLowest,
        target.primaryFixed,
        target.primaryFixedDim,
        target.onPrimaryFixed,
        target.onPrimaryFixedVariant,
        target.secondaryFixed,
        target.secondaryFixedDim,
        target.onSecondaryFixed,
        target.onSecondaryFixedVariant,
        target.tertiaryFixed,
        target.tertiaryFixedDim,
        target.onTertiaryFixed,
        target.onTertiaryFixedVariant,
    ).map { it.animated() }
    val scheme = ColorScheme(
        primary = animated[0],
        onPrimary = animated[1],
        primaryContainer = animated[2],
        onPrimaryContainer = animated[3],
        inversePrimary = animated[4],
        secondary = animated[5],
        onSecondary = animated[6],
        secondaryContainer = animated[7],
        onSecondaryContainer = animated[8],
        tertiary = animated[9],
        onTertiary = animated[10],
        tertiaryContainer = animated[11],
        onTertiaryContainer = animated[12],
        background = animated[13],
        onBackground = animated[14],
        surface = animated[15],
        onSurface = animated[16],
        surfaceVariant = animated[17],
        onSurfaceVariant = animated[18],
        surfaceTint = animated[19],
        inverseSurface = animated[20],
        inverseOnSurface = animated[21],
        error = animated[22],
        onError = animated[23],
        errorContainer = animated[24],
        onErrorContainer = animated[25],
        outline = animated[26],
        outlineVariant = animated[27],
        scrim = animated[28],
        surfaceBright = animated[29],
        surfaceDim = animated[30],
        surfaceContainer = animated[31],
        surfaceContainerHigh = animated[32],
        surfaceContainerHighest = animated[33],
        surfaceContainerLow = animated[34],
        surfaceContainerLowest = animated[35],
        primaryFixed = animated[36],
        primaryFixedDim = animated[37],
        onPrimaryFixed = animated[38],
        onPrimaryFixedVariant = animated[39],
        secondaryFixed = animated[40],
        secondaryFixedDim = animated[41],
        onSecondaryFixed = animated[42],
        onSecondaryFixedVariant = animated[43],
        tertiaryFixed = animated[44],
        tertiaryFixedDim = animated[45],
        onTertiaryFixed = animated[46],
        onTertiaryFixedVariant = animated[47],
    )
    return scheme
}
