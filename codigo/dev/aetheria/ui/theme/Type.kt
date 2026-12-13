package dev.aetheria.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import android.os.Build
import dev.aetheria.R
import dev.aetheria.data.FontEdges
import androidx.compose.ui.text.font.FontStyle as TextFontStyle
import dev.aetheria.data.FontStyle as AppFontStyle

/**
 * App typography built on the variable Google Sans Flex (opsz / wdth / wght /
 * ROND / slnt axes).
 *
 * Every style gets its own family whose optical size matches the style's font
 * size, so the 136 sp hero temperature uses display-cut glyphs while 11 sp
 * labels use the sturdier text cut.
 *  - DEFAULT: Google Sans Flex, wdth 100.
 *  - GROTESK: static Space Grotesk (SIL OFL 1.1, weights 300-700, no italic
 *    cut), selected through [typography]'s `spaceGrotesk` flag.
 *  - DYSLEXIC: OpenDyslexic, a touch smaller, with extra letter and line
 *    spacing (dyslexia-friendly guidance: ~1.5x line spacing and wider
 *    letter spacing).
 *  - SHARP / ROUNDED: ROND 0 / 100.
 * Below API 26 variable axes are unavailable, so the system sans is used
 * (Grotesk and Dyslexic still apply).
 *
 * Word spacing has no TextStyle parameter in Compose, so it cannot be set here.
 */
object AppType {
    private val flexFamilies = HashMap<FlexSpec, FontFamily>()
    private val builtTypographies = HashMap<BuiltKey, Typography>()

    private val flexWeights = (100..900 step 100).toList()

    /** Axes that identify one variable Flex family, plus a weight shift. */
    private data class FlexSpec(val opsz: Int, val wdth: Int, val rond: Int, val shift: Int)

    /** Cache key for a fully built [Typography]. */
    private data class BuiltKey(val style: AppFontStyle, val edges: FontEdges, val spaceGrotesk: Boolean)

    /** One variable Flex face: a single weight/slant combination. */
    private fun flexFace(weight: Int, slant: TextFontStyle, key: FlexSpec): Font {
        val axes = listOf(
            "wght" to (weight + key.shift).coerceIn(1, 1000).toFloat(),
            "wdth" to key.wdth.toFloat(),
            "ROND" to key.rond.toFloat(),
            "opsz" to key.opsz.toFloat(),
            "slnt" to if (slant == TextFontStyle.Italic) -10f else 0f,
        )
        return Font(
            R.font.google_sans_flex,
            weight = FontWeight(weight),
            style = slant,
            variationSettings = FontVariation.Settings(
                *axes.map { (axis, value) -> FontVariation.Setting(axis, value) }.toTypedArray()))
    }

    private fun flexFamily(key: FlexSpec): FontFamily {
        val cached = synchronized(flexFamilies) {
            flexFamilies.getOrPut(key) {
                val faces = flexWeights.flatMap { weight ->
                    listOf(TextFontStyle.Normal, TextFontStyle.Italic).map { slant -> flexFace(weight, slant, key) }
                }
                FontFamily(faces)
            }
        }
        return cached
    }

    /** Builds a static family from (font resource, weight) pairs. */
    private fun staticFamily(vararg faces: Pair<Int, FontWeight>): FontFamily =
        FontFamily(faces.map { (res, weight) -> Font(res, weight) })

    private val openDyslexic: FontFamily by lazy {
        staticFamily(
            R.font.open_dyslexic_regular to FontWeight.Normal,
            R.font.open_dyslexic_bold to FontWeight.Bold)
    }

    /**
     * Static Space Grotesk (SIL OFL 1.1, v2.000), weights 300-700. Static
     * files, so unlike the variable Flex face this works on every API level.
     * Upstream ships no italic cut: italic text falls back to the upright glyphs.
     */
    private val spaceGrotesk: FontFamily by lazy {
        staticFamily(
            R.font.space_grotesk_light to FontWeight.Light,
            R.font.space_grotesk_regular to FontWeight.Normal,
            R.font.space_grotesk_medium to FontWeight.Medium,
            R.font.space_grotesk_semibold to FontWeight.SemiBold,
            R.font.space_grotesk_bold to FontWeight.Bold)
    }

    /**
     * @param spaceGrotesk use the static Space Grotesk face instead of Google
     * Sans Flex. Defaults to false: the default font stays Google Sans Flex.
     * The dyslexia style still wins over this flag when it is active.
     */
    fun typography(style: AppFontStyle, edges: FontEdges, spaceGrotesk: Boolean = false): Typography =
        synchronized(builtTypographies) {
            builtTypographies.getOrPut(BuiltKey(style, edges, spaceGrotesk)) { buildTypography(style, edges, spaceGrotesk) }
        }

    private fun buildTypography(style: AppFontStyle, edges: FontEdges, spaceGrotesk: Boolean): Typography {
        val base = Typography()
        if (style == AppFontStyle.DYSLEXIC) {
            return base.mapAll { original ->
                // OpenDyslexic is wide with tall ascenders: a touch smaller, and
                // extra letter and line spacing (dyslexia-friendly guidance:
                // ~1.5x line spacing and wider letter spacing).
                val size = original.fontSize * 0.92f
                original.copy(
                    fontFamily = openDyslexic,
                    fontSize = size,
                    lineHeight = if (original.lineHeight.isSpecified) original.lineHeight * 1.5f else size * 1.5f,
                    // ~7% of the font size as extra letter spacing, capped so
                    // display sizes (hero numbers) do not spread apart.
                    letterSpacing = (original.fontSize.value * 0.07f).coerceAtMost(2f).sp,
                )
            }
        }
        if (spaceGrotesk) return base.mapAll { it.copy(fontFamily = this.spaceGrotesk) }
        if (Build.VERSION.SDK_INT < 26) return base
        // Variable axes need API 26+: pick the ROND axis from the edge style
        // and the optical size from the style's own font size.
        val rond = if (edges == FontEdges.ROUNDED) 100 else 0
        val flex = base.mapAll { original ->
            val size = original.fontSize.value
            // displayLarge is also blown up to 72–136 sp (hero
            // temperatures), so it gets the display cut.
            val opsz = if (size >= 50f) 120 else size.toInt().coerceIn(6, 144)
            original.copy(fontFamily = flexFamily(FlexSpec(opsz = opsz, wdth = 100, rond = rond, shift = 0)))
        }
        return flex
    }

    private inline fun Typography.mapAll(transform: (TextStyle) -> TextStyle) = Typography(
        displayLarge = transform(displayLarge), displayMedium = transform(displayMedium), displaySmall = transform(displaySmall),
        headlineLarge = transform(headlineLarge), headlineMedium = transform(headlineMedium), headlineSmall = transform(headlineSmall),
        titleLarge = transform(titleLarge), titleMedium = transform(titleMedium), titleSmall = transform(titleSmall),
        bodyLarge = transform(bodyLarge), bodyMedium = transform(bodyMedium), bodySmall = transform(bodySmall),
        labelLarge = transform(labelLarge), labelMedium = transform(labelMedium), labelSmall = transform(labelSmall),
        displayLargeEmphasized = transform(displayLargeEmphasized), displayMediumEmphasized = transform(displayMediumEmphasized),
        displaySmallEmphasized = transform(displaySmallEmphasized),
        headlineLargeEmphasized = transform(headlineLargeEmphasized), headlineMediumEmphasized = transform(headlineMediumEmphasized),
        headlineSmallEmphasized = transform(headlineSmallEmphasized),
        titleLargeEmphasized = transform(titleLargeEmphasized), titleMediumEmphasized = transform(titleMediumEmphasized),
        titleSmallEmphasized = transform(titleSmallEmphasized),
        bodyLargeEmphasized = transform(bodyLargeEmphasized), bodyMediumEmphasized = transform(bodyMediumEmphasized),
        bodySmallEmphasized = transform(bodySmallEmphasized),
        labelLargeEmphasized = transform(labelLargeEmphasized), labelMediumEmphasized = transform(labelMediumEmphasized),
        labelSmallEmphasized = transform(labelSmallEmphasized),
    )
}
