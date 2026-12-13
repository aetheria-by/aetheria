@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui

import androidx.compose.runtime.setValue

import androidx.compose.runtime.mutableStateOf

import androidx.compose.material.icons.rounded.Waves

import androidx.compose.material.icons.rounded.Grain

import dev.aetheria.ui.components.translucencyScale

import dev.aetheria.ui.components.LocalGlassLevel

import dev.aetheria.ui.components.LocalGlassAlphaScale

import dev.aetheria.data.CardRounding

import dev.aetheria.data.BlurLevel

import android.os.Build
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.MaterialTheme
import dev.aetheria.L
import dev.aetheria.R
import androidx.compose.foundation.clickable
import dev.aetheria.data.Astro
import androidx.compose.foundation.layout.Arrangement
import dev.aetheria.data.ColorSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Surface
import dev.aetheria.data.FontEdges
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import dev.aetheria.data.FontStyle
import androidx.compose.foundation.layout.Row
import dev.aetheria.data.GlassMode
import dev.aetheria.data.PaletteStyle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import dev.aetheria.data.Settings
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import dev.aetheria.data.ThemeMode
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.pillBorder
import dev.aetheria.ui.components.DefaultTranslucencyLevel
import dev.aetheria.data.Blackout
import dev.aetheria.ui.components.RedNightState
import dev.aetheria.ui.components.SettingsAction
import dev.aetheria.ui.components.SettingsChoice
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import dev.aetheria.ui.components.SettingsGroup
import dev.aetheria.ui.components.SettingsInfo
import dev.aetheria.ui.components.SettingsItemSurface
import androidx.compose.ui.Alignment
import dev.aetheria.ui.components.SettingsSlider
import dev.aetheria.ui.components.SettingsSwitch
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Modifier
import dev.aetheria.ui.components.SubScreen
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BatterySaver
import dev.aetheria.ui.effects.WeatherHaptics
import dev.aetheria.ui.effects.rememberWeatherHaptics
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.ui.graphics.Color
import dev.aetheria.ui.theme.AppColors
import dev.aetheria.ui.theme.LocalAppColors
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.ui.platform.LocalContext
import dev.aetheria.ui.theme.SkyKind
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.ui.res.stringResource
import dev.aetheria.ui.theme.animateColorScheme
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.ui.text.font.FontWeight
import dev.aetheria.ui.theme.targetScheme
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.WbCloudy

/** Settings → Appearance: live preview, then theme, cards, colour, background and movement, and text. */
@Composable
fun AppearanceScreen(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) {
    val haptics = rememberWeatherHaptics(settings)
    val app = LocalAppColors.current
    val previewKind = app.mood?.kind ?: SkyKind.Default
    val redNight by RedNightState.enabled.collectAsState()
    val blackout by Blackout.active.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { RedNightState.refresh(context); Blackout.refresh(context) }

    var nivelLocal by remember { mutableStateOf(settings.translucencyLevel) }
    var nivelArrastar by remember { mutableStateOf(false) }
    LaunchedEffect(settings.translucencyLevel, nivelArrastar) {
        if (!nivelArrastar) nivelLocal = settings.translucencyLevel
    }
    // The level is written only when the drag finishes (onNivelFim
    // below): a debounced write mid-drag persisted ~40 preference keys
    // while the finger was still down, for a value about to change
    // again. The preview follows nivelLocal live either way.
    CompositionLocalProvider(
        LocalGlassAlphaScale provides if (settings.glassMode == GlassMode.STANDARD || redNight) 1f else translucencyScale(nivelLocal),
        LocalGlassLevel provides nivelLocal,
    ) {
    SubScreen(stringResource(R.string.s_appearance), onBack) { w ->
        previewItem(previewKind, settings, w)

        item(key = "theme") { AppearanceThemeGroup(settings, haptics, update, redNight, blackout, w) { v -> RedNightState.set(context, v) } }

        item(key = "cards") {
            AppearanceCardsGroup(
                settings, haptics, update, w, nivelLocal,
                onNivel = { nivelArrastar = true; nivelLocal = it },
                onNivelFim = { nivelArrastar = false; update { it.copy(translucencyLevel = nivelLocal) } },
                onNivelPadrao = {
                    nivelLocal = DefaultTranslucencyLevel
                    update { it.copy(translucencyLevel = DefaultTranslucencyLevel) }
                },
            )
        }

        item(key = "colour") { AppearanceColourGroup(settings, haptics, update, w) }

        item(key = "background") { AppearanceBackgroundGroup(settings, haptics, update, w) }

        item(key = "text") { AppearanceTextGroup(settings, haptics, update, w) }
    }
    }
}

/** The live preview item at the top of the Appearance screen. */
private fun androidx.compose.foundation.lazy.LazyListScope.previewItem(previewKind: SkyKind, settings: Settings, w: Modifier) {
    item(key = "preview") { LivePreview(previewKind, settings, w) }
}

/** The theme group: light/dark/system, OLED black and red night. */
@Composable
private fun AppearanceThemeGroup(settings: Settings, haptics: WeatherHaptics, update: ((Settings) -> Settings) -> Unit, redNight: Boolean, blackout: Boolean, w: Modifier, onRedNight: (Boolean) -> Unit) =
    SettingsGroup(stringResource(R.string.s_ap_group_theme), w) {
        SettingsChoice(
            stringResource(R.string.s_ap_theme), Icons.Rounded.Contrast, MaterialShapes.Cookie4Sided, 0, 3,
            ThemeMode.entries, settings.theme,
            { when (it) { ThemeMode.SYSTEM -> L.s(R.string.s_ap_theme_system); ThemeMode.LIGHT -> L.s(R.string.s_ap_theme_light); ThemeMode.DARK -> L.s(R.string.s_ap_theme_dark) } },
        ) { v -> update { it.copy(theme = v) } }
        SettingsSwitch(
            stringResource(R.string.s_ap_oled), stringResource(R.string.s_ap_oled_sub),
            Icons.Rounded.DarkMode, MaterialShapes.Cookie9Sided, 1, 3, settings.oled,
        ) { v -> haptics.onToggle(v); update { it.copy(oled = v) } }
        SettingsSwitch(
            stringResource(R.string.a3feat_red_night), stringResource(R.string.a3feat_red_night_sub),
            Icons.Rounded.Nightlight, MaterialShapes.Cookie9Sided, 2, 3, redNight,
            enabled = !blackout,
        ) { v -> haptics.onToggle(v); onRedNight(v) }
    }

/** The cards group: card style, level and rounding. */
@Composable
private fun AppearanceCardsGroup(settings: Settings, haptics: WeatherHaptics, update: ((Settings) -> Settings) -> Unit, w: Modifier, nivelLocal: Float, onNivel: (Float) -> Unit, onNivelFim: () -> Unit, onNivelPadrao: () -> Unit) =
    SettingsGroup(stringResource(R.string.s_ap_group_cards), w) {
        // Desfoque needs the API 31+ backdrop blur: below that
        // they silently fell back to Translúcido while still offered
        // (and selectable) here, with no notice. It is hidden on
        // API < 31 — the same treatment Material You gets in
        // colourSources() — and a saved Desfoque (e.g. restored
        // from a newer device) gets the fallback note as subtitle,
        // since no option then reads as selected. The blur-level row
        // below already only shows where the blur can run, with
        // Padrão on the right as before.
        val blurSupported = Build.VERSION.SDK_INT >= 31
        val blurMode = settings.glassMode == GlassMode.BLUR && blurSupported
        val visualCount = 2 + (if (settings.glassMode != GlassMode.STANDARD) 1 else 0) + (if (blurMode) 1 else 0)
        var index = 0
        SettingsChoice(
            stringResource(R.string.s_glass_visual_card), Icons.Rounded.Grain, MaterialShapes.Cookie6Sided, index++, visualCount,
            if (blurSupported) listOf(GlassMode.TRANSLUCENT, GlassMode.BLUR, GlassMode.STANDARD)
            else listOf(GlassMode.TRANSLUCENT, GlassMode.STANDARD), settings.glassMode,
            {
                when (it) {
                    GlassMode.TRANSLUCENT -> L.s(R.string.s_glass_translucent)
                    GlassMode.BLUR -> L.s(R.string.s_glass_blur)
                    GlassMode.FROSTED -> L.s(R.string.s_glass_frosted)
                    GlassMode.STANDARD -> L.s(R.string.s_glass_standard)
                }
            },
            subtitle = if (!blurSupported && settings.glassMode == GlassMode.BLUR)
                stringResource(R.string.s_glass_blur_unavailable_sub) else null,
        ) { v -> haptics.onTick(); update { it.copy(glassMode = v) } }
        if (settings.glassMode != GlassMode.STANDARD) {
            SettingsSlider(
                stringResource(R.string.s_glass_translucency),
                Icons.Rounded.Tune, MaterialShapes.Cookie6Sided, index++, visualCount,
                nivelLocal,
                onChange = onNivel,
                onReset = onNivelPadrao,
                onFinished = onNivelFim,
            )
        }
        if (blurMode) {
            SettingsChoice(
                stringResource(R.string.s_glass_blur_level), Icons.Rounded.Waves, MaterialShapes.Clover4Leaf, index++, visualCount,
                listOf(BlurLevel.LESS, BlurLevel.MEDIUM, BlurLevel.MAXIMUM, BlurLevel.DEFAULT), settings.blurLevel,
                {
                    when (it) {
                        BlurLevel.DEFAULT -> L.s(R.string.s_glass_translucency_default)
                        BlurLevel.LESS -> L.s(R.string.s_glass_blur_less)
                        BlurLevel.MEDIUM -> L.s(R.string.s_glass_blur_medium)
                        BlurLevel.MAXIMUM -> L.s(R.string.s_glass_blur_maximum)
                    }
                },
            ) { v -> haptics.onTick(); update { it.copy(blurLevel = v) } }
        }
        SettingsChoice(
            stringResource(R.string.s_card_rounding), Icons.Rounded.RoundedCorner, MaterialShapes.Circle, index, visualCount,
            listOf(CardRounding.SMALL, CardRounding.MEDIUM, CardRounding.LARGE, CardRounding.DEFAULT), settings.cardRounding,
            {
                when (it) {
                    CardRounding.SMALL -> L.s(R.string.s_card_rounding_little)
                    CardRounding.MEDIUM -> L.s(R.string.s_card_rounding_medium)
                    CardRounding.LARGE -> L.s(R.string.s_card_rounding_much)
                    CardRounding.DEFAULT -> L.s(R.string.s_glass_translucency_default)
                }
            },
        ) { v -> haptics.onTick(); update { it.copy(cardRounding = v) } }
    }

/** The colour group: source and palette style. (The preset-seed card was removed entirely — no preset colours — and the 'Personalizada' source was removed too: only Tempo and Plano de fundo remain.) */
@Composable
private fun AppearanceColourGroup(settings: Settings, haptics: WeatherHaptics, update: ((Settings) -> Settings) -> Unit, w: Modifier) =
    SettingsGroup(stringResource(R.string.s_ap_group_colour), w) {
        val sources = colourSources()
        val selected = if (settings.colorSource in sources) settings.colorSource else sources.first()
        // The palette style only shapes the wallpaper (Material You) colours:
        // with the weather source the chrome is neutral, so the row is hidden
        // and the grouped-card indices close up.
        val showPalette = selected == ColorSource.MATERIAL_YOU
        val p = if (showPalette) 1 else 0
        val n = 2 + p
        SettingsChoice(
            stringResource(R.string.s_ap_colour_source), Icons.Rounded.Palette, MaterialShapes.Flower, 0, n,
            sources, selected,
            { when (it) { ColorSource.WEATHER -> L.s(R.string.s_ap_source_weather); ColorSource.MATERIAL_YOU -> L.s(R.string.s_ap_source_wallpaper) } },
            subtitle = if (selected == ColorSource.MATERIAL_YOU) stringResource(R.string.s_ap_source_wallpaper_sub) else null,
        ) { v -> haptics.onTick(); update { it.copy(colorSource = v) } }
        if (showPalette) SettingsChoice(
            stringResource(R.string.s_ap_palette), Icons.Rounded.Gradient, MaterialShapes.SoftBurst, 1, n,
            PaletteStyle.entries, settings.paletteStyle,
            { when (it) { PaletteStyle.BALANCED -> L.s(R.string.s_ap_palette_balanced); PaletteStyle.VIBRANT -> L.s(R.string.s_ap_palette_vibrant); PaletteStyle.EXPRESSIVE -> L.s(R.string.s_ap_palette_expressive) } },
            subtitle = stringResource(R.string.s_ap_palette_sub),
        ) { v -> haptics.onTick(); update { it.copy(paletteStyle = v) } }
        SettingsChoice(
            stringResource(R.string.s_ap_icons), Icons.Rounded.WbCloudy, MaterialShapes.Cookie7Sided, 1 + p, n,
            listOf(false, true), settings.monoIcons,
            { if (it) L.s(R.string.s_ap_icons_mono) else L.s(R.string.s_ap_icons_colour) },
        ) { v -> haptics.onTick(); update { it.copy(monoIcons = v) } }
    }

/** The colour sources on this device: the weather sky, always, plus Material You on Android 12+. (A opção 'Personalizada' foi removida.) */
private fun colourSources(): List<ColorSource> = buildList {
    add(ColorSource.WEATHER)
    if (Build.VERSION.SDK_INT >= 31) add(ColorSource.MATERIAL_YOU)
}

/** The text group: font style only. (The edge-rounding choice and the font sample were removed; the saved edge setting still applies.) */
@Composable
private fun AppearanceTextGroup(settings: Settings, haptics: WeatherHaptics, update: ((Settings) -> Settings) -> Unit, w: Modifier) =
    SettingsGroup(stringResource(R.string.s_ap_group_text), w) {
        val n = 1
        SettingsChoice(
            stringResource(R.string.s_ap_font_style), Icons.Rounded.TextFields, MaterialShapes.Square, 0, n,
            listOf(FontStyle.GROTESK, FontStyle.DYSLEXIC, FontStyle.DEFAULT), settings.fontStyle,
            { when (it) { FontStyle.DEFAULT -> L.s(R.string.s_ap_font_default); FontStyle.GROTESK -> L.s(R.string.s_ap_font_grotesk); FontStyle.DYSLEXIC -> L.s(R.string.s_ap_font_dyslexic) } },
            subtitle = when (settings.fontStyle) { FontStyle.DEFAULT -> "Google Sans Flex"; FontStyle.GROTESK -> "Space Grotesk"; FontStyle.DYSLEXIC -> "OpenDyslexic" },
        ) { v -> haptics.onTick(); update { it.copy(fontStyle = v) } }
    }

/** The background and movement group: background, animations with its battery-saver child, and haptics. */
@Composable
private fun AppearanceBackgroundGroup(settings: Settings, haptics: WeatherHaptics, update: ((Settings) -> Settings) -> Unit, w: Modifier) =
    SettingsGroup(stringResource(R.string.s_ap_group_background), w) {
        SettingsSwitch(
            stringResource(R.string.s_ap_background), stringResource(R.string.s_ap_background_sub),
            Icons.Rounded.Wallpaper, MaterialShapes.Cookie6Sided, 0, 4, settings.backgroundImages,
        ) { v -> haptics.onToggle(v); update { it.copy(backgroundImages = v) } }
        SettingsSwitch(
            stringResource(R.string.s_ap_animations), stringResource(R.string.s_ap_animations_sub),
            Icons.Rounded.Animation, MaterialShapes.Sunny, 1, 4, settings.animations,
        ) { v -> haptics.onToggle(v); update { it.copy(animations = v) } }
        SettingsSwitch(
            stringResource(R.string.s_ap_battery_saver), stringResource(R.string.s_ap_battery_saver_sub),
            Icons.Rounded.BatterySaver, MaterialShapes.Pill, 2, 4, settings.pauseOnBatterySaver,
            enabled = settings.animations,
        ) { v -> haptics.onToggle(v); update { it.copy(pauseOnBatterySaver = v) } }
        SettingsSwitch(
            stringResource(R.string.s_ap_haptics), stringResource(R.string.s_ap_haptics_sub),
            Icons.Rounded.Vibration, MaterialShapes.Clover4Leaf, 3, 4, settings.haptics,
        ) { v -> haptics.onToggle(v); update { it.copy(haptics = v) } }
    }

/** A window onto Início: the live sky for [kind], with the colours and type it would get. */
@Composable
private fun LivePreview(kind: SkyKind, settings: Settings, modifier: Modifier) {
    val app = LocalAppColors.current
    val dark = app.isDark
    val scheme = previewScheme(kind, settings, dark)
    LivePreviewThemed(kind, settings, modifier, app, scheme)
}

/** The animated scheme for the preview: the target scheme for [kind] and the settings. */
@Composable
private fun previewScheme(kind: SkyKind, settings: Settings, dark: Boolean): androidx.compose.material3.ColorScheme {
    val context = LocalContext.current
    return animateColorScheme(
        remember(kind, settings.colorSource, settings.paletteStyle, settings.oled, dark) {
            targetScheme(context, settings, kind, dark)
        },
    )
}

/** The preview wrapped in its own theme and mood provider. */
@Composable
private fun LivePreviewThemed(kind: SkyKind, settings: Settings, modifier: Modifier, app: AppColors, scheme: androidx.compose.material3.ColorScheme) =
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography) {
        LivePreviewMood(kind, settings, modifier, app)
    }

/** The preview under the mood provider. */
@Composable
private fun LivePreviewMood(kind: SkyKind, settings: Settings, modifier: Modifier, app: AppColors) =
    CompositionLocalProvider(LocalAppColors provides app.copy(mood = kind.mood)) {
        LivePreviewBox(modifier)
    }

/** The preview box: the sample hero and the two pills. */
@Composable
private fun LivePreviewBox(modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    LivePreviewBoxContent(modifier, cs)
}

/** The preview box itself: the hero and the pills inside a translucent card, straight on the starfield. */
@Composable
private fun LivePreviewBoxContent(modifier: Modifier, cs: androidx.compose.material3.ColorScheme) =
    AppCard(modifier.height(212.dp)) {
        Box(Modifier.fillMaxSize()) {
            LivePreviewHero(cs)
            LivePreviewPills(cs)
        }
    }

/** The sample hero in the preview: the stargazing title and the 77%. */
@Composable
private fun LivePreviewHero(cs: androidx.compose.material3.ColorScheme) =
    Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
        Text(
            stringResource(R.string.dt_stargazing_tonight),
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = cs.onSurface,
        )
        LivePreviewScore(cs)
    }

/** The 77% score in the preview hero. */
@Composable
private fun LivePreviewScore(cs: androidx.compose.material3.ColorScheme) =
    Row {
        Text(
            "77",
            style = MaterialTheme.typography.displayLargeEmphasized.copy(
                fontSize = 88.sp, lineHeight = 92.sp, fontWeight = FontWeight.Medium,
            ),
            color = cs.onSurface,
        )
        Text(
            "%",
            style = MaterialTheme.typography.displayMedium,
            color = cs.primary,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp),
        )
    }

/** The two pills at the bottom of the preview: moon and Milky Way. Same look as the hero pills: translucent over the sky, opaque light text. */
@Composable
private fun BoxScope.LivePreviewPills(cs: androidx.compose.material3.ColorScheme) =
    Row(
        Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pill(
            stringResource(R.string.m_hero_moon, Astro.phaseName(0.9), "5%"),
            cs.onSurface.copy(alpha = 0.08f), cs.onSurface, Modifier.weight(1f, fill = false),
        )
        Pill(
            stringResource(R.string.m_hero_mw, "04:05", "05:30"),
            cs.onSurface.copy(alpha = 0.08f), cs.onSurface, Modifier.weight(1f, fill = false),
        )
    }

@Composable
private fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) =
    Surface(modifier = modifier, shape = CircleShape, color = bg, contentColor = fg, border = pillBorder()) {
        Text(
            text,
            style = MaterialTheme.typography.labelLargeEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }

// The preset-seed card was removed entirely (no preset colours), and the
// 'Personalizada' source was removed too: CustomColorDialog and its helpers
// (live preview, hue/saturation/brightness sliders, hex field) are gone, as
// is Dot, which only the dialog used. The custom seed is gone entirely
// (field removed from Settings; the stored key is cleared on persist);
// a stored CUSTOM source migrates explicitly to MATERIAL_YOU (Plano de
// fundo) when read (see Prefs.loadSettings).
