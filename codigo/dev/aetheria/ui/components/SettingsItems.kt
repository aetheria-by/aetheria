package dev.aetheria.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.*
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.*
import androidx.graphics.shapes.*
import dev.aetheria.R
import dev.aetheria.ui.effects.LocalHapticsEnabled
import dev.aetheria.ui.effects.LocalWeatherHaptics
import dev.aetheria.ui.effects.touchPhysics
import androidx.compose.runtime.saveable.rememberSaveable

// Settings rows follow the Cue pattern (13.8.124): one large-radius card
// per group, rows inside it separated by a thin divider inset to the text
// column, a plain Material icon centred in a fixed slot, label plus grey
// subtitle, and a chevron only where the row navigates. The card itself
// keeps the house identity — the same fill, border, sheen and frosted blur
// as AppCard in every visual mode (Translúcido / Desfoque / Fosco /
// Opaco) and the user's card rounding — so a group reads as one card in
// all of them, including pure-black OLED where the fill is transparent
// and only the edge light and the dividers show. One surface per group
// also means one frosted blur per group instead of one per row.

/** Horizontal inset of a settings row inside its group card. */
val SettingsRowInset = 20.dp

/** Fixed slot the row icon is centred in, so every label starts on the same column. */
val SettingsIconSlot = 28.dp

/** Gap between the icon slot and the label. */
val SettingsIconGap = 14.dp

/** Where the label column starts; the divider between rows is inset to here. */
val SettingsTextInset = SettingsRowInset + SettingsIconSlot + SettingsIconGap

/** True while composing rows inside a [SettingsGroup] card: rows are then
 *  transparent (the card carries the fill) and separated by dividers.
 *  Outside a group a row surface is its own card, as before. */
private val LocalSettingsGrouped = compositionLocalOf { false }

// Connected corners for a row inside a group card: the card's radius on
// the outer corners of the first/last row, square where rows meet, so
// the ripple follows the card outline. Kept public with its old name and
// signature; the inner radius is now 0 because rows share one card
// instead of sitting 4 dp apart as separate cards.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun segmentedShape(index: Int, count: Int, outer: Dp = 24.dp): Shape =
    ContinuousCornerShape(
        topStart = if (index == 0) outer else 0.dp,
        topEnd = if (index == 0) outer else 0.dp,
        bottomEnd = if (index == count - 1) outer else 0.dp,
        bottomStart = if (index == count - 1) outer else 0.dp,
    )

// Full-screen scaffold: back arrow and large title, then a centred,
// width-limited list. The list itself comes from [content].
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SubScreen(title: String, onBack: () -> Unit,
    actions: @Composable () -> Unit = {}, userScrollEnabled: Boolean = true, initialItemIndex: Int = 0, content: LazyListScope.(Modifier) -> Unit) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val rail = Modifier.widthIn(max = 720.dp).fillMaxWidth()
    val screen = Modifier.fillMaxSize().statusBarsPadding()
    val groupGap = Arrangement.spacedBy(20.dp)
    Column(screen) {
        SubScreenBar(title, onBack, actions)
        Box(Modifier.fillMaxSize()) {
        // Saveable, keyed by title: rotation/process death kept the
        // screen but reset its scroll to the top, and the key keeps
        // one sub-screen's position out of the next.
        val listState = rememberSaveable(title, initialItemIndex, saver = LazyListState.Saver) { LazyListState(initialItemIndex) }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(),
            // No scrolling while a row is being dragged (LayoutScreen
            // passes false from its organize mode), so the drag gesture
            // is not stolen by the list.
            userScrollEnabled = userScrollEnabled,
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp + bottomInset),
            verticalArrangement = groupGap,
            horizontalAlignment = Alignment.CenterHorizontally) {
            content(rail)
        }
        }
    }
} // SubScreen

// Back button, large title and optional actions across the top of a sub-screen.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun SubScreenBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        GlassBackButton(onBack)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = title, style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        actions()
    }
}

// The back arrow: a glass circle when the effect is on, a plain icon button otherwise.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun GlassBackButton(onBack: () -> Unit) {
    if (!liquidGlassActive()) {
        IconButton(onClick = onBack, modifier = Modifier.size(TopCircleButtonSize).touchPhysics(CircleShape)) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.m_back), modifier = Modifier.size(TopCircleIconSize)) }
        return
    }
    Surface(onClick = onBack, shape = CircleShape, color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh, overContent = true), border = glassBorderOr(null), modifier = Modifier.size(TopCircleButtonSize).touchPhysics(CircleShape)) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.m_back), modifier = Modifier.size(TopCircleIconSize)) }
    }
}

// A titled group of rows in one card. With [grouped] false the caption and
// content stand alone (sections whose content is not plain rows — the
// Layout screen's blocks, active-warning cards); row surfaces inside then
// render as their own cards again.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsGroup(title: String?, modifier: Modifier = Modifier, icon: ImageVector? = null, grouped: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier) {
        GroupCaption(title, icon)
        if (grouped) GroupCard(content) else Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

// The group card: same fill, border, sheen and frosted blur as AppCard,
// at the user's card rounding. In FROSTED/BLUR mode the colour is
// transparent while the blurred backdrop draws — a fill would paint
// over the blur. Where there is no sky behind the card the frosted
// branch does not apply and the card keeps its translucent fill.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp)
    val frosted = frostedApplied()
    val surface = Modifier.fillMaxWidth().frostedGlass(shape, frostSurfaceTint(overContent = false))
    val surfaceColor = if (frosted) Color.Transparent else cardColor()
    Surface(modifier = surface, shape = shape, color = surfaceColor, border = cardBorder()) {
        GlassSheenBox(shape) {
            CompositionLocalProvider(LocalSettingsGrouped provides true) {
                Column(content = content)
            }
        }
    }
}

// The sober grey caption above a group, aligned with the row icons
// inside the card, or nothing when untitled.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun GroupCaption(title: String?, icon: ImageVector? = null) {
    if (title == null) return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = SettingsRowInset, bottom = 10.dp)) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// The thin divider between two rows of a group, inset to the label
// column on the left and to the row inset on the right. A faint
// on-surface line, so it stays visible on the transparent OLED card and
// quiet on the filled modes.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun RowDivider(inset: Dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = inset, end = SettingsRowInset),
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.16f else 0.12f),
    )
}

// One row's surface. Inside a group card the row is transparent — the
// card carries the fill, border and blur — with a divider above every
// row but the first, inset to [dividerInset] (the label column; rows
// without an icon pass [SettingsRowInset]). Outside a group the row is
// its own card with the AppCard fill, as before.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsItemSurface(index: Int, count: Int, onClick: (() -> Unit)? = null, enabled: Boolean = true, dividerInset: Dp = SettingsTextInset, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (LocalSettingsGrouped.current) {
        Column(modifier.fillMaxWidth()) {
            if (index > 0) RowDivider(dividerInset)
            val shape = segmentedShape(index, count, LocalCardRounding.current.radiusDp.dp)
            if (onClick == null) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = shape, color = Color.Transparent) { content() }
            } else {
                Surface(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().touchPhysics(shape, enabled = enabled), shape = shape, color = Color.Transparent) { content() }
            }
        }
        return
    }
    val shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp)
    val frosted = frostedApplied()
    val frostTail = Modifier.frostedGlass(shape, frostSurfaceTint(overContent = false))
    val surfaceColor = if (frosted) Color.Transparent else cardColor()
    if (onClick == null) {
        Surface(modifier = modifier.fillMaxWidth().then(frostTail), shape = shape, color = surfaceColor, border = cardBorder()) {
            GlassSheenBox(shape, content)
        }
        return
    }
    // touchPhysics outside frostedGlass, as on the pill/AppCard:
    // the shrink and finger light must wrap the blurred backdrop,
    // not sit under it.
    Surface(onClick = onClick, enabled = enabled, modifier = modifier.touchPhysics(shape, enabled = enabled).fillMaxWidth().then(frostTail), shape = shape, color = surfaceColor, border = cardBorder()) {
        GlassSheenBox(shape, content)
    }
}

// The plain row icon, exactly centred in its fixed slot. No badge
// container — the Cue pattern is the bare Material icon.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsRowIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Box(modifier = Modifier.size(SettingsIconSlot), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = tint)
    }
}

// Icon slot plus its gap; nothing when [icon] is null. The [shape] the
// callers still pass belonged to the old badge container and is unused.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun RowBadge(icon: ImageVector?, shape: RoundedPolygon) {
    if (icon == null) return
    SettingsRowIcon(icon)
    Spacer(modifier = Modifier.width(SettingsIconGap))
}

// Icon plus title and grey subtitle at the start of a row.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun RowHeader(icon: ImageVector?, shape: RoundedPolygon, title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        RowBadge(icon, shape)
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            RowSubtitle(subtitle)
        }
    }
} // RowHeader

// The grey subtitle under a row title, or nothing when there is none.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun RowSubtitle(subtitle: String?) {
    if (subtitle == null) return
    Spacer(modifier = Modifier.height(2.dp))
    Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
} // RowSubtitle

// The standard row padding: the house inset, 16 dp above and below, at
// least 64 dp tall so single-line rows keep the Cue rhythm.
private fun Modifier.settingsRowPadding(): Modifier =
    fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = SettingsRowInset, vertical = 16.dp)

// A row with a segmented choice control underneath the title.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun <T> SettingsChoice(title: String, icon: ImageVector?, shape: RoundedPolygon, index: Int, count: Int, options: List<T>, selected: T, label: (T) -> String, subtitle: String? = null, onSelect: (T) -> Unit) {
    SettingsItemSurface(index = index, count = count, dividerInset = if (icon == null) SettingsRowInset else SettingsTextInset) {
        Column(modifier = Modifier.padding(horizontal = SettingsRowInset, vertical = 16.dp)) {
            RowHeader(icon, shape, title, subtitle)
            Spacer(modifier = Modifier.height(14.dp))
            ConnectedChoice(options = options, selected = selected, label = label, onSelect = onSelect, modifier = Modifier.fillMaxWidth())
        }
    }
} // SettingsChoice


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun settingsSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.25f else 0.16f),
    uncheckedBorderColor = Color.Transparent,
    disabledCheckedThumbColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f),
    disabledCheckedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
    disabledUncheckedThumbColor = Color.White.copy(alpha = 0.4f),
    disabledUncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun settingsSliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.2f else 0.12f),
    activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f),
    inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
    disabledThumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
    disabledActiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
    disabledInactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
)

// A row with a switch on the right; tapping the row toggles it.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsSwitch(title: String, subtitle: String?, icon: ImageVector?, shape: RoundedPolygon, index: Int, count: Int, checked: Boolean, enabled: Boolean = true, indent: Boolean = false, onChange: (Boolean) -> Unit) {
    val haptics = LocalWeatherHaptics.current
    val toggle: (Boolean) -> Unit = { v -> haptics?.onToggle(v); onChange(v) }
    val thumb: (@Composable () -> Unit)? = if (checked) {
        { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
    } else null
    SettingsItemSurface(index = index, count = count, onClick = { toggle(!checked) }, enabled = enabled, dividerInset = (if (icon == null) SettingsRowInset else SettingsTextInset) + if (indent) SettingsIconSlot else 0.dp) {
        Row(modifier = Modifier.settingsRowPadding().padding(start = if (indent) SettingsIconSlot else 0.dp), verticalAlignment = Alignment.CenterVertically) {
            RowHeader(icon, shape, title, subtitle, Modifier.weight(1f).alpha(if (enabled) 1f else 0.45f))
            Spacer(modifier = Modifier.width(12.dp))
            // No touchPhysics on the switch itself: the row surface already
            // shrinks on press, and both together shrank twice. The row
            // observes the pointer in the initial pass, so a tap on the
            // switch still shrinks (and lights) the whole row.
            Switch(checked = checked, enabled = enabled, onCheckedChange = toggle, thumbContent = thumb, colors = settingsSwitchColors())
        }
    }
} // SettingsSwitch

// A tappable row; shows a chevron when [chevron] (for rows that open another screen).
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsAction(title: String, subtitle: String?, icon: ImageVector?, shape: RoundedPolygon, index: Int, count: Int, chevron: Boolean = false, enabled: Boolean = true, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    SettingsItemSurface(index = index, count = count, onClick = onClick, enabled = enabled, dividerInset = if (icon == null) SettingsRowInset else SettingsTextInset) {
        Row(modifier = Modifier.settingsRowPadding(), verticalAlignment = Alignment.CenterVertically) {
            RowHeader(icon, shape, title, subtitle, Modifier.weight(1f).alpha(if (enabled) 1f else 0.45f))
            RowTail(trailing, chevron)
        }
    }
} // SettingsAction

// Trailing slot and chevron at the end of an action row.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun RowTail(trailing: (@Composable () -> Unit)?, chevron: Boolean) {
    if (trailing != null) {
        Spacer(modifier = Modifier.width(12.dp))
        trailing()
    }
    if (chevron) {
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
            modifier = Modifier.size(TopCircleIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
    }
}

// An informational row: icon, title and body text.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsInfo(title: String, body: String, index: Int, count: Int, icon: ImageVector = Icons.Rounded.Info, trailing: String? = null) {
    SettingsItemSurface(index = index, count = count) {
        Row(modifier = Modifier.padding(horizontal = SettingsRowInset, vertical = 16.dp)) {
            SettingsRowIcon(icon)
            Spacer(modifier = Modifier.width(SettingsIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = trailing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    } // surface
} // SettingsInfo

// A slider row with a live value label.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsSlider(title: String, valueLabel: String, index: Int, count: Int, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int = 0, icon: ImageVector? = null, shape: RoundedPolygon = MaterialShapes.Circle, caption: String? = null, onFinished: (() -> Unit)? = null, onChange: (Float) -> Unit) {
    SettingsItemSurface(index = index, count = count, dividerInset = if (icon == null) SettingsRowInset else SettingsTextInset) {
        Column(modifier = Modifier.padding(horizontal = SettingsRowInset, vertical = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RowBadge(icon, shape)
                Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = valueLabel, style = MaterialTheme.typography.titleMediumEmphasized, color = MaterialTheme.colorScheme.onSurface)
            }
            val haptics = LocalHapticFeedback.current
            val richHaptics = LocalWeatherHaptics.current
            val hapticsEnabled = LocalHapticsEnabled.current
            var lastStep by remember(steps) { mutableStateOf(if (steps > 0) ((value - range.start) / (range.endInclusive - range.start) * (steps + 1)).toInt() else 0) }
            Slider(modifier = Modifier.fillMaxWidth().touchPhysics(cancelOnMove = false, shrink = false), value = value, onValueChange = { next ->
                if (steps > 0) {
                    val step = ((next - range.start) / (range.endInclusive - range.start) * (steps + 1)).toInt()
                    if (step != lastStep) {
                        lastStep = step
                        if (hapticsEnabled) { if (richHaptics != null) richHaptics.onTick() else haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
                    }
                }
                onChange(next)
            }, onValueChangeFinished = { onFinished?.invoke() }, valueRange = range, steps = steps, colors = settingsSliderColors())
            CaptionText(caption)
        }
    }
} // SettingsSlider

// A slider row for the glass level (13.8.114): title + slider + the two end labels ("more solid" / "more translucent").
// The value is 0..1; 0.5 is exactly as before. [onReset] restores the default level — the default sits in the centre
// of the slider, but nothing shows where it is, so the "Padrão" button puts it back in one tap. It only shows
// while the level is off the default.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsSlider(title: String, icon: ImageVector?, shape: RoundedPolygon, index: Int, count: Int, value: Float, onChange: (Float) -> Unit, onReset: (() -> Unit)? = null, onFinished: (() -> Unit)? = null) {
    SettingsItemSurface(index = index, count = count, dividerInset = if (icon == null) SettingsRowInset else SettingsTextInset) {
        Column(modifier = Modifier.padding(horizontal = SettingsRowInset, vertical = 16.dp)) {
            // The title row always reserves the "Padrão" button's height
            // (40 dp, the TextButton minimum) when a reset exists: the
            // button appearing/disappearing as the value leaves/returns
            // to the default used to grow/shrink the whole row and shift
            // everything below it.
            Row(modifier = Modifier.fillMaxWidth().heightIn(min = if (onReset != null) 40.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                RowBadge(icon, shape)
                Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (onReset != null && value != DefaultTranslucencyLevel) {
                    TextButton(onClick = onReset, modifier = Modifier.touchPhysics()) { Text(text = stringResource(R.string.s_glass_translucency_default)) }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Slider(modifier = Modifier.fillMaxWidth().touchPhysics(cancelOnMove = false, shrink = false), value = value, onValueChange = onChange, onValueChangeFinished = { onFinished?.invoke() }, valueRange = 0f..1f, colors = settingsSliderColors())
            SliderEndLabels()
        }
    }
} // SettingsSlider

// The two end labels under the glass slider: "more solid" on the left, "more translucent" on the right.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun SliderEndLabels() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = stringResource(R.string.s_glass_translucency_opaque), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = stringResource(R.string.s_glass_translucency_clear), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// The small caption under a slider, or nothing when there is none.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun CaptionText(caption: String?) {
    if (caption == null) return
    Text(text = caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
