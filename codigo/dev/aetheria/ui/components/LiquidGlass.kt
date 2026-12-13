package dev.aetheria.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.isRenderEffectSupported
import dev.aetheria.data.Blackout
import dev.aetheria.data.Forecast
import dev.aetheria.data.BlurLevel
import dev.aetheria.data.CardRounding
import dev.aetheria.data.GlassMode
import dev.aetheria.data.Settings
import dev.aetheria.ui.effects.WeatherSky
import dev.aetheria.ui.theme.LocalAppColors
import dev.aetheria.ui.theme.WeatherMood
import kotlin.math.pow

/**
 * Liquid glass (13.8.11, experimental, off by default — see
 * [Settings.liquidGlass][dev.aetheria.data.Settings.liquidGlass]).
 * Internal work for future versions; not enabled by default.
 *
 * What it is: the glass identity for the floating pill and the main
 * cards — a translucent surface (the content behind shows through
 * faintly) with a light top edge that fades down, keeping the same
 * layout, colours and Aetheria identity.
 *
 * What it is NOT: refraction. There is no lens effect — the
 *  backdrop is only blurred, never bent (the user, 13.8.114: the true
 *  liquid-glass refraction stays out — experimental and heavy).
 *
 * 13.8.114 (the user): the frosted mode is back, this time as a REAL
 *  backdrop blur. The engine is Kyant0/backdrop (Apache-2.0,
 *  permissive) used directly — its [LayerBackdrop] records the
 *  animated sky into a layer once, and each frosted surface draws
 *  that layer blurred ([Modifier.frostedGlass]) with the glass tint
 *  on top. No static blobs, no fake frost. Cost: one extra full-screen
 *  render pass for the sky while FROSTED is on (the recording), plus
 *  one GPU blur per frosted surface — the blur is hardware-accelerated
 *  (RenderEffect) and the surfaces are surface-sized, so it stays
 *  cheap; the sky is still a single frame loop. The blur needs API 31+
 *  (RenderEffect); below that FROSTED falls back to TRANSLUCENT (see
 *  [frostedActive]) — never to a fake or solid fill.
 *
 *  Scope of the blur: the recorded backdrop is the animated sky
 *  (the app's wallpaper). Surfaces that float over the sky — the home
 *  cards, the Settings rows, the pill — blur it correctly when FROSTED
 *  is on. The Locations screen (first-open city search) blurs too,
 *  even in TRANSLUCENT mode (the user: "translúcido de fato" is the
 *  blurred background, not just seeing through) — its search field
 *  and result cards draw the blurred sky behind them. Surfaces on
 *  pushed screens without a sky behind them (chart, AR, search…)
 *  get no backdrop at all ([LocalFrostBackdrop] is null there) and
 *  fall back to the translucent look, so nothing turns solid: the
 *  blur only applies where the sky is actually drawn. Small
 *  glassOr surfaces elsewhere (buttons, chips, fields) keep the
 *  translucent fill without blur in this version — each would need
 *  its own backdrop modifier and its own GPU blur.
 *  13.8.114 fix (the user — frost everywhere): that last line is out —
 *  in FROSTED mode EVERY surface that is translucent in TRANSLUCENT
 *  mode is frosted instead. [glassSurfaceColor] itself returns the
 *  milky frost tint when FROSTED is on, so all the small glassOr
 *  surfaces (buttons, chips, fields, search bars, dialog containers)
 *  turn frosted with no per-site change; the blur only shows where a
 *  backdrop is recorded (cards, rows, pill, Locations). Where the
 *  background is flat there is nothing to blur, so the frost there is
 *  the milky tint alone — same colour as the blurred surfaces. The
 *  chart screen is the one exception on purpose (see SkyChartScreen):
 *  its detail sheet sits BELOW the chart canvas in the layout, never
 *  over it, so recording the canvas would buy no visible blur — the
 *  sheet is frosted by the tint, like the rest. The floating pill is
 *  the other special case: it hovers over the scrolling list, and the
 *  sky behind it is a nearly flat pale gradient, so blurring only the
 *  sky read as plain translucent — the pill now also blurs the tab
 *  content recorded into [LocalTabBackdrop] (see there).
 *  Edge shine in FROSTED mode (13.8.114, the user — corrected: NOT
 *  removed, only softer): the border light and the specular sheen
 *  stay on every card, at half brightness ([glassBorderStroke],
 *  [glassSpecularBrush], [glassBorderColor]).
 *
 * Re-checked in 13.8.113 (the user: "o fosco não é fosco"): the frosted
 * option still shows the background sharp through the glass — no blur.
 * Re-examined, same conclusion: there is no honest way to blur the
 * background behind a Compose surface short of the capture-based pass
 * above, which would cost a render pass per surface and hurt fluency.
 * Closing re-check in 13.8.113 (the user, again: the frosted option "não
 * deixa nada opaco"): since a real backdrop blur is not available, the
 * frosted mode was made SOLID instead of pretending — its fill was
 * fully opaque (see [glassSurfaceColor]), so nothing behind it could
 * be read through it. the solution for the look itself was a
 * STATIC frosted blur ([FrostBlurLayer]) — soft white blobs with soft
 * radial gradients, drawn under the content of every frosted glass
 * surface. On device it read as big pale smudges behind the cards,
 * like a blurry photo put behind the glass — the user called it
 * ridiculous, and asked for a humbler blur with no blobs at all.
 * 13.8.113 fix2 (the decision): the FROSTED option was REMOVED
 * entirely instead — the opaque mode would only cause problems — so
 * the selector only offers STANDARD and TRANSLUCENT, the frost layer
 * and every frosted branch are gone, and a saved FROSTED falls back
 * to STANDARD (see Prefs). A true live backdrop blur stays future
 * work (refractor + real frosted + opaque, per the user) and is not
 * faked. — All of the above was the state before 13.8.114: the
 * backdrop engine now provides the live blur, so FROSTED is back
 * (see the 13.8.114 note above).
 *
 * Red night / blackout: the glass switches off entirely in those modes
 * (see [liquidGlassActive]) — a translucent white/blue surface would
 * leak light and break night vision; the app falls back to its current
 * colours there.
 *
 * AMOLED / pure-black background (13.8.11): in the OLED theme the
 * background is pure black (pixels off — see `ColorScheme.toOled()`).
 * There is nothing behind the glass to refract, so a translucent fill
 * would only read as a gray smudge, light pixels and cost battery.
 * The fill therefore depends on whether the surface floats over real
 * content (see [glassSurfaceColor]): cards sit on the plain black
 * background and stay transparent — pure black, pixels off — the glass
 * reading only through the edge light ([glassBorderStroke], brighter on
 * OLED) and the faint specular sheen ([glassSpecularBrush]); the
 * floating PillNav hovers over lists / the sky chart / photos, so it
 * keeps a (dimmer) translucent fill — the content scrolling behind it
 * is what the glass shows. On the light theme and on dark without OLED
 * the background is a real colour, so the translucent fill is used
 * everywhere.
 */

/** Whether the experimental liquid glass toggle is on. Provided at the app root from Settings. */
val LocalLiquidGlass = compositionLocalOf { false }

/**
 * [liquidGlassActive] resolved once at the root (toggle + red night +
 * blackout), provided next to [LocalLiquidGlass]. Null where no provider
 * ran — then the function falls back to collecting the flows itself.
 * Without this, every card/row created two flow subscriptions per call,
 * several calls per surface, on every item entering a list.
 */
val LocalGlassActive = compositionLocalOf<Boolean?> { null }

/** The selected glass mode. Provided at the app root from Settings, next to [LocalLiquidGlass]. */
val LocalGlassMode = compositionLocalOf { GlassMode.TRANSLUCENT }

val LocalBlurLevel = compositionLocalOf { BlurLevel.DEFAULT }

val LocalCardRounding = compositionLocalOf { CardRounding.LARGE }

class ContinuousCornerShape(
    private val topStart: Dp,
    private val topEnd: Dp,
    private val bottomEnd: Dp,
    private val bottomStart: Dp,
) : Shape {
    constructor(radius: Dp) : this(radius, radius, radius, radius)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val limit = minOf(size.width, size.height) / 2f
        fun px(value: Dp) = with(density) { value.toPx() }.coerceIn(0f, limit)
        val tl = px(if (layoutDirection == LayoutDirection.Ltr) topStart else topEnd)
        val tr = px(if (layoutDirection == LayoutDirection.Ltr) topEnd else topStart)
        val br = px(if (layoutDirection == LayoutDirection.Ltr) bottomEnd else bottomStart)
        val bl = px(if (layoutDirection == LayoutDirection.Ltr) bottomStart else bottomEnd)
        val w = size.width
        val h = size.height
        val path = Path()
        fun corner(cx: Float, cy: Float, r: Float, fromDeg: Double) {
            if (r < 0.5f) {
                path.lineTo(cx, cy)
                return
            }
            val steps = 16
            for (i in 0..steps) {
                val t = Math.toRadians(fromDeg + 90.0 * i / steps)
                val c = kotlin.math.cos(t)
                val sn = kotlin.math.sin(t)
                val x = cx + r * (kotlin.math.sign(c) * kotlin.math.abs(c).pow(0.72)).toFloat()
                val y = cy + r * (kotlin.math.sign(sn) * kotlin.math.abs(sn).pow(0.72)).toFloat()
                if (i == 0) path.lineTo(x, y) else path.lineTo(x, y)
            }
        }
        path.moveTo(tl, 0f)
        path.lineTo(w - tr, 0f)
        corner(w - tr, tr, tr, -90.0)
        path.lineTo(w, h - br)
        corner(w - br, h - br, br, 0.0)
        path.lineTo(bl, h)
        corner(bl, h - bl, bl, 90.0)
        path.lineTo(0f, tl)
        corner(tl, tl, tl, 180.0)
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        other is ContinuousCornerShape && topStart == other.topStart && topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd && bottomStart == other.bottomStart

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        return result
    }
}

fun continuousCardShape(radius: Dp): Shape = ContinuousCornerShape(radius)


/** The shared backdrop that records the animated sky (13.8.114,
 *  frosted glass). Provided at the app root — the recorded [LayerBackdrop]
 *  while a sky is actually drawn behind the glass (tabs, Settings,
 *  Locations), null everywhere else (pushed screens without a sky:
 *  chart, AR, search…) so those surfaces fall back to the translucent
 *  look instead of blurring a flat colour. The recorder is attached
 *  to the sky itself (see WeatherApp). */
val LocalFrostBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/** The backdrop that records the tab content itself (13.8.114,
 *  pill frost): the floating pill hovers over the scrolling list, and
 *  the sky behind it there is a nearly flat pale gradient — blurring
 *  only the sky made the pill read as plain translucent, not frosted
 *  (the user, debug 3: "só falta colocar o fosco na pílula"). The pill
 *  therefore draws a second backdrop — the TabHost, recorded with
 *  [Modifier.layerBackdrop] while FROSTED is on — blurred under the
 *  milky tint, so it blurs what is actually under it (sky + list).
 *  Provided only to the pill (its own provider in WeatherApp); null
 *  everywhere else. Cost: one extra full-screen pass of the tab
 *  content per redraw while FROSTED is on (scroll frames); when idle
 *  nothing re-records. The pill itself is a sibling of the TabHost,
 *  never inside it, so it never records itself. */
val LocalTabBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/** Default translucency level (13.8.114): exactly as before, and the
 *  centre of the slider — one side goes more opaque, the other more
 *  translucent. The reset button in the slider row restores this. */
const val DefaultTranslucencyLevel = 0.5f

/**
 * Multiplier for the glass fill alpha from a translucency level
 * (13.8.114): [DefaultTranslucencyLevel] gives exactly 1 (as before);
 * 0 gives 2 (the fill reaches solid) and 1 gives 0 (the fill
 * disappears, edge + sheen only). The first version used
 * (1.5 − level) — 1.5 at most, 0.5 at least — and the user found the
 * range too weak ("pode ser mais agressivo"). The full 0..2 range is
 * the aggressive version: the extremes really are the extremes.
 */
fun translucencyScale(level: Float): Float = (2f - 2f * level).coerceIn(0f, 2f)

/** Multiplier for the glass fill alpha (13.8.114, translucency
 *  level). 1 = exactly as before. Provided as [translucencyScale]
 *  at the app root (see WeatherApp), so the slider applies on
 *  every screen; the default 1 only applies outside the app
 *  composition (previews). See [glassSurfaceColor]. */
val LocalGlassAlphaScale = compositionLocalOf { 1f }

/** The raw intensity level (0..1) for the active glass mode
 *  (13.8.114, the user): the slider in the "Visual do Card" card is
 *  shown for all three modes and drives the intensity of the active
 *  one — translucency in TRANSLUCENT, frost in FROSTED, fill opacity
 *  in STANDARD. 0.5 is the default and keeps every mode exactly as
 *  it is today. Provided at the app root (the level from Settings),
 *  so the level applies on every screen — same scope as
 *  [LocalGlassAlphaScale]. */
val LocalGlassLevel = compositionLocalOf { DefaultTranslucencyLevel }

/**
 * Frosted blur radius from the intensity level (13.8.114, the user):
 * the slider drives the frost too — 0.5 gives 28 dp, exactly as
 * before; 0 gives 48 dp (heavy frost) and 1 gives 8 dp (light
 * frost). See [frostSurfaceTint] for the matching veil.
 */
fun frostBlurRadius(level: Float): Dp = (48f - 40f * level).dp

fun blurRadius(level: BlurLevel): Dp = level.radiusDp.dp

/**
 * Whether the frosted mode is actually drawn right now: FROSTED
 * selected, the blur supported (API 31+ — [isRenderEffectSupported]),
 * and neither red night mode nor blackout active. Below API 31 the
 * mode falls back to the translucent look (the same fill, no blur) —
 * never to a fake or solid fill.
 */
@Composable
fun frostedActive(): Boolean {
    val mode = LocalGlassMode.current
    return (mode == GlassMode.FROSTED || mode == GlassMode.BLUR) && isRenderEffectSupported() && liquidGlassActive()
}

/** Whether a frosted surface actually draws the blurred backdrop
 *  right now: the mode is on AND a backdrop is recorded (a sky is
 *  drawn behind the glass). On pushed screens without a sky the
 *  backdrop is null and the surface keeps its translucent fill —
 *  never transparent, never solid. */
@Composable
fun frostedApplied(): Boolean = frostedActive() && LocalFrostBackdrop.current != null

/** Whether a surface that also blurs the tab content under it (the
 *  floating pill) actually draws frost right now: the mode is on AND
 *  at least one backdrop is recorded — the sky, the tab content, or
 *  both. The pill can frost from the tab content alone (e.g. with the
 *  animated sky switched off, there is no sky backdrop but the list
 *  is still there to blur). */
@Composable
fun frostedAppliedWithContent(contentBackdrop: LayerBackdrop?): Boolean =
    frostedActive() && (LocalFrostBackdrop.current != null || contentBackdrop != null)

/** Milky tint for a blurred-glass surface (13.8.114, the user: the
 *  frost has to read as frost). The translucent fill (0.55) is the
 *  same in both modes, so a frosted surface looked exactly like a
 *  translucent one even with the blur — the veil is what sells the
 *  frost. Non-OLED surfaces get 0.75 (milky, background visibly
 *  veiled and blurred); OLED keeps the fill off for cards (pixels
 *  off) and dimmer over content, as in [glassSurfaceColor]. */
@Composable
fun frostSurfaceTint(overContent: Boolean = false, blurredBackdrop: Boolean = true): Color {
    val oled = LocalAppColors.current.oled
    val base = when {
        // OLED cards keep a faint veil (0.25) instead of none: with no
        // veil at all the frosted cards over the black night sky were
        // pure black — not translucent, not opaque, just black — and
        // the screen read as broken. The background itself stays true
        // black; only the cards get this faint grey so they read as
        // frosted.
        oled && !overContent -> 0.25f
        oled -> 0.5f
        else -> 0.75f
    }
    // Intensity level (13.8.114, the user): the slider scales the milky
    // veil too — 0.5 keeps the values above, 0 doubles them (fully
    // milky, capped at 1) and 1 removes the veil.
    // The clean veil is a property of the MODE (Desfoque), not of
    // whether a backdrop happens to be recorded behind this surface:
    // requiring blurredBackdrop made every Desfoque surface without a
    // backdrop (small glassOr buttons/chips/fields, pushed screens)
    // wear the full milky Fosco veil, so Desfoque read as Fosco
    // exactly where there was no blur to tell them apart. Fosco keeps
    // the milky veil with or without a backdrop, as before.
    // ([blurredBackdrop] stays in the signature for callers; the veil
    // no longer depends on it.)
    val clear = LocalGlassMode.current == GlassMode.BLUR
    val alpha = ((if (clear) base * 0.35f else base) * translucencyScale(LocalGlassLevel.current)).coerceIn(0f, 1f)
    return if (alpha == 0f) Color.Transparent
    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)
}

/** Whether a surface draws the blurred backdrop right now in
 *  TRANSLUCENT mode too (13.8.114, setup search): the glass is on
 *  and a backdrop is recorded (a sky is drawn behind). Used by the
 *  Locations screen, whose search field and result cards are
 *  "translúcido de fato" — blurred background, not just
 *  see-through — even when FROSTED is not selected. */
@Composable
fun liquidBlurApplied(): Boolean = liquidGlassActive() && LocalFrostBackdrop.current != null

/**
 * Frosted-glass background for a surface (13.8.114): draws the
 * recorded backdrop (the animated sky) blurred, plus the glass [tint]
 * on top, clipped to [shape]. Returns the modifier unchanged when the
 * frosted mode is not active (no backdrop, API < 31, red night /
 * blackout) — the caller then uses the translucent fill instead, so
 * the surface keeps its normal look. The caller's surface colour must
 * be [Color.Transparent] while frosted, or it would paint over the
 * blur (drawBackdrop draws the backdrop UNDER the content).
 */
@Composable
fun Modifier.frostedGlass(shape: Shape, tint: Color): Modifier =
    blurredBackdrop(shape, tint, frostedApplied())

/**
 * Blurred-glass background for the setup search screen (13.8.114):
 * same drawing as [frostedGlass], but applied whenever the glass is
 * on and a backdrop is recorded — not only in FROSTED mode. The
 * Locations screen's search field and result cards use this, so they
 * read as liquid glass ("translúcido de fato") in the default
 * TRANSLUCENT mode too. Returns the modifier unchanged when the blur
 * does not apply; the caller then uses the translucent fill.
 */
@Composable
fun Modifier.liquidGlassBlur(shape: Shape, tint: Color): Modifier =
    blurredBackdrop(shape, tint, liquidBlurApplied())

/**
 * Frosted-glass background for a surface that also blurs the content
 * under it (13.8.114, the floating pill): draws the recorded sky
 * blurred, then the recorded tab content blurred, with the milky
 * [tint] on top — all clipped to [shape]. Either backdrop may be
 * missing (sky off, or no tab recording); the tint is drawn by the
 * last pass that applies, so the surface is frosted from whichever
 * backdrop exists. Returns the modifier unchanged when the frost
 * does not apply at all — the caller then uses the translucent fill.
 * The caller's surface colour must be [Color.Transparent] while
 * frosted, or it would paint over the blur.
 */

@Composable
private fun glassLuminosityLayer(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF262626).copy(alpha = 0.16f)
    else Color(0xFFF5F5F5).copy(alpha = 0.16f)

@Composable
fun Modifier.frostedGlassWithContent(shape: Shape, tint: Color, contentBackdrop: LayerBackdrop?, contentBlurRadius: Dp? = null): Modifier {
    val skyBackdrop = LocalFrostBackdrop.current
    if (!frostedAppliedWithContent(contentBackdrop) || (skyBackdrop == null && contentBackdrop == null)) return this
    val radiusPx = with(LocalDensity.current) { blurRadius(LocalBlurLevel.current).toPx() }
    // A wider blur for the content pass samples beyond a single bright
    // card (intervals / theme background), lowering the local mean so a
    // small circle does not return a white disc — the pill escapes by
    // being wide; a small circle needs the wider radius.
    val contentRadiusPx = contentBlurRadius?.let { with(LocalDensity.current) { it.toPx() } } ?: radiusPx
    val luminosity = glassLuminosityLayer()
    // Both backdrops: the sky first (no tint), the tab content on top
    // of it, carrying the tint — the stacking matches the screen
    // (sky behind, list in front). One backdrop only: that pass
    // carries the tint, exactly like frostedGlass.
    return when {
        skyBackdrop != null && contentBackdrop != null -> this
            .drawPlainBackdrop(backdrop = skyBackdrop, shape = { shape }, effects = { blur(radiusPx) })
            .drawPlainBackdrop(backdrop = contentBackdrop, shape = { shape }, effects = { blur(contentRadiusPx) }, onDrawSurface = { drawRect(tint); drawRect(luminosity, blendMode = BlendMode.Luminosity) })
        contentBackdrop != null -> this
            .drawPlainBackdrop(backdrop = contentBackdrop, shape = { shape }, effects = { blur(contentRadiusPx) }, onDrawSurface = { drawRect(tint); drawRect(luminosity, blendMode = BlendMode.Luminosity) })
        else -> this
            .drawPlainBackdrop(backdrop = skyBackdrop!!, shape = { shape }, effects = { blur(radiusPx) }, onDrawSurface = { drawRect(tint); drawRect(luminosity, blendMode = BlendMode.Luminosity) })
    }
}

@Composable
private fun Modifier.blurredBackdrop(shape: Shape, tint: Color, apply: Boolean): Modifier {
    val backdrop = LocalFrostBackdrop.current
    if (!apply || backdrop == null) return this
    val radiusPx = with(LocalDensity.current) { blurRadius(LocalBlurLevel.current).toPx() }
    val luminosity = glassLuminosityLayer()
    return this.drawPlainBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = { blur(radiusPx) },
        onDrawSurface = { drawRect(tint); drawRect(luminosity, blendMode = BlendMode.Luminosity) },
    )
}

/**
 * Whether liquid glass is actually drawn right now: the toggle on AND
 * neither red night mode nor blackout active. Both flows are live at
 * the root (RedNightOverlay refreshes its own; Blackout sets its flow
 * when toggled), so no refresh is needed here.
 */
@Composable
fun liquidGlassActive(): Boolean {
    LocalGlassActive.current?.let { return it }
    val enabled = LocalLiquidGlass.current
    val redNight by RedNightState.enabled.collectAsState()
    val blackout by Blackout.active.collectAsState()
    return enabled && !redNight && !blackout
}

/** Translucent glass surface colour (surfaceContainerHigh).
 *  (13.8.113 fix2: the FROSTED option was removed by the
 *  decision, so there is no frosted branch anymore — the glass is
 *  either off (STANDARD) or the translucent 13.8.11 fill below.)
 *  13.8.114: FROSTED is back as a real blur (see the file header);
 *  the fill here stays the translucent one — the frosted surfaces
 *  draw the blurred backdrop + this colour as a tint instead.
 *  @param overContent true for surfaces floating over real content
 *  (the floating PillNav: lists, the sky chart, photos scroll behind
 *  it) — translucency is real there. False for cards, which sit on the
 *  plain screen background: on OLED that background is pure black, so
 *  the surface stays transparent (pixels off, no gray smudge, no extra
 *  battery) and the glass reads only through the edge light + specular
 *  sheen. On OLED over content the fill is dimmer (0.35) than on other
 *  themes (0.55), because what is behind it is dark.
 *  The translucency level (13.8.114, M5 2026-12-10) scales the alpha
 *  through [LocalGlassAlphaScale] ([translucencyScale]) on every
 *  screen: (2 − 2·level) — the default level 0.5 keeps exactly the
 *  values above, 0 goes solid and 1 fully see-through. On OLED the
 *  cards are transparent by default, so the level can only add a fill
 *  there when moved toward "more solid". */
@Composable
fun glassSurfaceColor(overContent: Boolean = false): Color {
    // Frosted everywhere (13.8.114, the user — general principle): in
    // FROSTED mode every glass surface is frost, not translucent —
    // the milky tint — in the same places where the glass turns
    // translucent. Surfaces with a backdrop blur (cards, rows, pill)
    // use Transparent + frostedGlass instead (they guard on
    // frostedApplied), so they are not double-tinted here; everything
    // else — buttons, chips, fields, dialog containers, search bars —
    // gets the frost tint here, with no blur (there is no backdrop
    // behind them to blur, or the background is flat). Below API 31
    // FROSTED falls back to TRANSLUCENT (frostedActive is false), so
    // the translucent fill stays there.
    if (frostedActive()) return frostSurfaceTint(overContent, blurredBackdrop = false)
    val oled = LocalAppColors.current.oled
    val scale = LocalGlassAlphaScale.current
    val base = when {
        oled && !overContent -> 0f
        oled -> 0.35f
        else -> 0.55f
    }
    val alpha = if (base == 0f) {
        ((scale - 1f) * 0.55f).coerceIn(0f, 0.55f)
    } else {
        (base * scale).coerceIn(0f, 1f)
    }
    return if (alpha == 0f) Color.Transparent
    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)
}

/** The glass edge alpha: the border shine, halved in FROSTED mode (13.8.114) — the shine stays, only softer.
 *  Shared by [glassBorderStroke] and [glassBorderColor] so the two never drift apart. */
@Composable
fun glassEdgeAlpha(): Float =
    (if (LocalAppColors.current.oled) 0.45f else 0.35f) * if (frostedActive()) 0.5f else 1f

/** Light edge for glass: bright at the top, fading down the surface.
 *  On OLED the edge is the main glass cue (the fill is transparent),
 *  so it is a touch brighter. In FROSTED mode (13.8.114, the user) the
 *  edge shine stays, but softer — half as bright — on every card and
 *  glass surface; it is never removed, only calmed down. */
@Composable
fun glassBorderStroke(width: Dp = 1.dp, alphaScale: Float = 1f): BorderStroke {
    val oled = LocalAppColors.current.oled
    // Softer edge shine in FROSTED mode (13.8.114, the user): the shine
    // stays, at half intensity — not removed, just calmer.
    val soft = if (frostedActive()) 0.5f else 1f
    val edgeAlpha = glassEdgeAlpha()
    // Memoised by its parameters: a fresh gradient brush per
    // recomposition per card/row was pure allocation churn.
    return remember(width, alphaScale, oled, soft, edgeAlpha) {
        BorderStroke(
            width,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = edgeAlpha * alphaScale),
                    Color.White.copy(alpha = (if (oled) 0.08f else 0.06f) * soft * alphaScale),
                ),
            ),
        )
    }
}

/** Light specular sheen: a faint diagonal reflection, strongest at the
 *  top-left, fading to nothing — the second glass cue on OLED, where
 *  the fill is transparent. Subtle on purpose (0.08 max): it must read
 *  as a reflection on glass, not as a lit surface. Drawn UNDER the
 *  content, so it never washes text. In FROSTED mode (13.8.114, the user)
 *  the sheen stays, but softer — half as bright — like the edge. */
@Composable
fun glassSpecularBrush(): Brush {
    // Softer specular sheen in FROSTED mode (13.8.114, the user): the
    // shine stays, at half intensity — not removed, just calmer.
    val soft = if (frostedActive()) 0.5f else 1f
    return remember(soft) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.08f * soft),
                Color.White.copy(alpha = 0.02f * soft),
                Color.Transparent,
            ),
            start = Offset.Zero,
            end = Offset(500f, 500f),
        )
    }
}

/**
 * Animated live-sky background behind the liquid glass (13.8.11).
 *
 * This reuses the exact sky the top of Início already draws
 * ([WeatherSky]: gradient + live weather — rain angled by the wind and
 * as dense as the precipitation says, snow, drifting clouds, twinkling
 * stars, the odd shooting star, Moon, lightning) — full-screen, with
 * the slow star drift on top ([SkyEngine.starDrift]). Same inputs as
 * the Início hero (mood, wind, the minutely precipitation rate), so
 * the background and the hero agree: when it rains, it rains here too.
 * Nothing new is drawn from scratch; the sky is the app's own.
 *
 * Pause rules (no light leak, no wasted battery): the caller only
 * composes this while the liquid glass is active ([liquidGlassActive]
 * is already false in red night / blackout), on the tabs (a pushed
 * screen removes it from composition, which stops its frame loop),
 * and [WeatherSky] itself drops to the static gradient when the app
 * is backgrounded, in battery saver, or with the animator scale at 0.
 * Cost: one [WeatherSky] frame loop — and on Início it REPLACES the
 * hero sky layer (see MainScreen), so the total stays one engine
 * there. If it ever proves heavy on device, simplify (fewer stars /
 * drops for the background) instead of cutting it silently.
 */
@Composable
fun LiquidAnimatedSky(forecast: Forecast, settings: Settings, modifier: Modifier = Modifier) {
    val f = forecast
    // "Agora" é o relógio do aparelho, não a hora do modelo (DT/GX-1):
    // a taxa de chuva do céu animado atrás do vidro vinha do passo de
    // 15 min da hora do modelo — com a previsão desatualizada, chovia
    // no fundo depois de a chuva ter parado (ou faltava chuva que já
    // tinha começado). A série minutely está por ordem crescente, por
    // isso o primeiro passo a partir de agora é o passo em curso.
    val nowSec = System.currentTimeMillis() / 1000
    val precipRate = f.minutely.firstOrNull { it.time >= nowSec }?.precip?.times(4)
        ?: f.current.precipitation
    LiquidAnimatedSky(
        WeatherMood(f.current.code, f.current.isDay),
        f.current.windSpeed, precipRate, settings, modifier,
    )
}

/** The same live sky from a mood instead of a forecast (13.8.114,
 *  correction 2): the setup screen (choosing a city) has no forecast
 *  yet, so it draws the sky with the default mood — clear sky, day
 *  or night by the current hour — instead of a flat background. No
 *  wind or precipitation: the sky is calm until the first forecast
 *  arrives. */
@Composable
fun LiquidAnimatedSky(mood: WeatherMood, settings: Settings, modifier: Modifier = Modifier) {
    LiquidAnimatedSky(mood, windKmh = 0.0, precipMm = 0.0, settings, modifier)
}

@Composable
private fun LiquidAnimatedSky(mood: WeatherMood, windKmh: Double, precipMm: Double, settings: Settings, modifier: Modifier = Modifier) {
    WeatherSky(
        mood,
        windKmh, precipMm, settings,
        modifier, starDrift = true,
    )
}

/** Default mood for the setup sky (13.8.114, correction 2): a clear
 *  sky (WMO code 0), day or night by the current hour — the same sky
 *  the app would draw for a clear forecast. */
fun defaultSetupMood(): WeatherMood {
    val hour = java.time.LocalTime.now().hour
    return WeatherMood(code = 0, isDay = hour in 6..18)
}
