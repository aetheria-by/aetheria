package dev.aetheria.ui.theme

import kotlin.math.max
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.min
import com.materialkolor.dynamiccolor.ColorSpec
import dev.aetheria.data.PaletteStyle
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeVibrant
import com.materialkolor.palettes.TonalPalette
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.scheme.SchemeExpressive

/**
 * Full Material 3 colour schemes from a single seed, built on the HCT tonal
 * palettes of material-color-utilities (2025 "Expressive" colour spec).
 *
 * On top of the stock algorithm:
 *  - [Spec.accent] replaces the tertiary palette (electric yellow in a storm,
 *    sun gold on a partly cloudy day);
 *  - [Spec.primaryChroma] pins the primary chroma (charcoal storms and slate
 *    overcast stay grey, brand reds stay red);
 *  - purple guard: the stock tertiary hue rotation turns most blues into
 *    lavender. Unless the seed itself is purple, a tertiary landing in the
 *    purple band is swung back toward teal. */
object SchemeGen {

    private data class CacheKey(val spec: Spec, val dark: Boolean)

    private val cache = object : LinkedHashMap<CacheKey, ColorScheme>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, ColorScheme>?): Boolean = size > 96
    }

    data class Spec(
        val style: PaletteStyle,
        val seed: Int,
        val accent: Int? = null, val primaryChroma: Double? = null,
    )

    fun scheme(spec: Spec, dark: Boolean): ColorScheme = synchronized(cache) {
        cache.getOrPut(CacheKey(spec, dark)) { buildScheme(spec, dark) }
    }

    /** Spec for a user-picked colour, with the chroma pinned so saturated seeds stay vivid. */
    fun customSpec(seed: Int, style: PaletteStyle): Spec {
        val chroma = Hct.fromInt(seed).chroma
        val pinned = when (style) {
            PaletteStyle.BALANCED -> max(32.0, min(chroma, 56.0))
            PaletteStyle.VIBRANT -> max(74.0, min(chroma, 96.0))
            PaletteStyle.EXPRESSIVE -> max(48.0, min(chroma, 64.0))
        }
        // Near-greys stay grey.
        return Spec(style, seed, primaryChroma = if (chroma < 12) chroma + 6 else pinned)
    }

    fun scheme(seed: Int, dark: Boolean, style: PaletteStyle): ColorScheme =
        scheme(spec = customSpec(seed, style), dark = dark)

    private fun inPurpleBand(hue: Double) = hue >= 272.0 && hue < 335.0

    private fun buildScheme(spec: Spec, dark: Boolean): ColorScheme {
        val seedHct = Hct.fromInt(spec.seed)
        val version = ColorSpec.SpecVersion.SPEC_2025
        val stock: DynamicScheme = when (spec.style) {
            PaletteStyle.BALANCED -> SchemeTonalSpot(seedHct, dark, 0.0, version)
            PaletteStyle.VIBRANT -> SchemeVibrant(seedHct, dark, 0.0, version)
            PaletteStyle.EXPRESSIVE -> SchemeExpressive(seedHct, dark, 0.0, version)
        }
        val primary = spec.primaryChroma?.let {
            TonalPalette.fromHueAndChroma(stock.primaryPalette.hue, it)
        } ?: stock.primaryPalette
        val tertiary = resolveTertiary(spec, stock, seedHct)
        val secondary = if (!inPurpleBand(seedHct.hue) && inPurpleBand(stock.secondaryPalette.hue)) {
            TonalPalette.fromHueAndChroma(seedHct.hue, stock.secondaryPalette.chroma)
        } else {
            stock.secondaryPalette
        }
        val tuned = DynamicScheme(
            sourceColorHct = seedHct,
            variant = stock.variant,
            primaryPalette = primary,
            neutralPalette = stock.neutralPalette,
            secondaryPalette = secondary,
            neutralVariantPalette = stock.neutralVariantPalette,
            tertiaryPalette = tertiary,
            isDark = dark,
            contrastLevel = 0.0,
            platform = DynamicScheme.Platform.PHONE,
            specVersion = version,
            errorPalette = stock.errorPalette,
        )
        return tuned.toColorScheme()
    }

    private fun resolveTertiary(spec: Spec, stock: DynamicScheme, seedHct: Hct): TonalPalette {
        if (spec.accent != null) {
            val accentHct = Hct.fromInt(spec.accent)
            return TonalPalette.fromHueAndChroma(accentHct.hue, max(accentHct.chroma, 36.0))
        }
        val tertiary = stock.tertiaryPalette
        if (!inPurpleBand(seedHct.hue) && inPurpleBand(tertiary.hue)) {
            return TonalPalette.fromHueAndChroma((seedHct.hue - 55.0 + 360.0) % 360.0, tertiary.chroma)
        }
        return tertiary
    }

    private fun DynamicScheme.toColorScheme(): ColorScheme {
        fun c(argb: Int) = Color(argb)
        return ColorScheme(
            primary = c(primary), onPrimary = c(onPrimary),
            primaryContainer = c(primaryContainer), onPrimaryContainer = c(onPrimaryContainer),
            inversePrimary = c(inversePrimary),
            secondary = c(secondary), onSecondary = c(onSecondary),
            secondaryContainer = c(secondaryContainer), onSecondaryContainer = c(onSecondaryContainer),
            tertiary = c(tertiary), onTertiary = c(onTertiary),
            tertiaryContainer = c(tertiaryContainer), onTertiaryContainer = c(onTertiaryContainer),
            background = c(background), onBackground = c(onBackground),
            surface = c(surface), onSurface = c(onSurface),
            surfaceVariant = c(surfaceVariant), onSurfaceVariant = c(onSurfaceVariant),
            surfaceTint = c(surfaceTint),
            inverseSurface = c(inverseSurface), inverseOnSurface = c(inverseOnSurface),
            error = c(error), onError = c(onError),
            errorContainer = c(errorContainer), onErrorContainer = c(onErrorContainer),
            outline = c(outline), outlineVariant = c(outlineVariant),
            scrim = c(scrim),
            surfaceBright = c(surfaceBright), surfaceDim = c(surfaceDim),
            surfaceContainer = c(surfaceContainer), surfaceContainerHigh = c(surfaceContainerHigh),
            surfaceContainerHighest = c(surfaceContainerHighest), surfaceContainerLow = c(surfaceContainerLow),
            surfaceContainerLowest = c(surfaceContainerLowest),
            primaryFixed = c(primaryFixed), primaryFixedDim = c(primaryFixedDim),
            onPrimaryFixed = c(onPrimaryFixed), onPrimaryFixedVariant = c(onPrimaryFixedVariant),
            secondaryFixed = c(secondaryFixed), secondaryFixedDim = c(secondaryFixedDim),
            onSecondaryFixed = c(onSecondaryFixed), onSecondaryFixedVariant = c(onSecondaryFixedVariant),
            tertiaryFixed = c(tertiaryFixed), tertiaryFixedDim = c(tertiaryFixedDim),
            onTertiaryFixed = c(onTertiaryFixed), onTertiaryFixedVariant = c(onTertiaryFixedVariant),
        )
    }
}
