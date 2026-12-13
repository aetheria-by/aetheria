package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.graphics.shapes.*
import dev.aetheria.R
import dev.aetheria.data.Place
import dev.aetheria.ui.components.*
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
// Segmented-list corners: 24 dp on a group's outer edges, 6 dp where rows
// meet. DayScreen's HourRow depends on this exact rounding.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun segmentShape(index: Int, count: Int): RoundedCornerShape =
    with(segmentRadii(index, count)) { RoundedCornerShape(first, first, second, second) }
// Outer and inner radii for one row of a segmented list, as (top, bottom).
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun segmentRadii(index: Int, count: Int): Pair<Dp, Dp> {
    val outer = 24.dp
    val inner = 6.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return top to bottom
}
// Search places, jump to the current location, or manage saved places.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun LocationsScreen(
    state: UiState, search: SearchState,
    onBack: () -> Unit, onQuery: (String) -> Unit,
    onUseCurrent: () -> Unit, onSelect: (Place) -> Unit, onRemove: (Place) -> Unit) {
    val focusManager = LocalFocusManager.current
    val dismissKeyboard = { focusManager.clearFocus() }
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        SearchHeader(search.query, onBack, onQuery, dismissKeyboard)
        LocationList(state, search, dismissKeyboard, onUseCurrent, onSelect, onRemove) }
}
// Back button, search field and clear button in one row: the bar sits
// between the two circles, never under either of them.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun SearchHeader(query: String, onBack: () -> Unit, onQuery: (String) -> Unit, onDismissKeyboard: () -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassCircleButton(Icons.Rounded.ChevronLeft, stringResource(R.string.s_back), onBack, blur = true)
        SearchField(query, onQuery, onDismissKeyboard, Modifier.weight(1f))
        if (query.isNotEmpty()) GlassCircleButton(Icons.Rounded.Close, stringResource(R.string.s_loc_clear), { onQuery("") }, blur = true) }
}
// The query box: pill-shaped, blurring the sky behind it while the
// glass is on — translucent, not just see-through. Text left,
// magnifier right; the clear button lives outside the field (see
// SearchHeader) in both modes.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun SearchField(query: String, onQuery: (String) -> Unit, onDismissKeyboard: () -> Unit, modifier: Modifier = Modifier) {
    val blurred = liquidBlurApplied()
    val fieldFill = if (blurred) Color.Transparent else glassOr(MaterialTheme.colorScheme.surfaceContainerHigh)
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = fieldFill,
        unfocusedContainerColor = fieldFill,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent)
    val edge = glassBorderOr(null)
    // The veil over the blur follows the Visual mode: the frost veil
    // only in FROSTED (glassSurfaceColor returns it there); in
    // TRANSLUCENT the mode's own translucent fill. The frost veil here
    // unconditionally (0.75 / 0.50) made the field read as filled, not
    // translucent, in TRANSLUCENT mode — heavier than any other
    // translucent surface in the app (0.55 / 0.35).
    Box(
        modifier
            .liquidGlassBlur(CircleShape, glassSurfaceColor(overContent = true))
            .then(if (edge != null) Modifier.border(edge, CircleShape) else Modifier)) {
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.s_loc_search_hint)) },
            // Text in the left corner, magnifier in the right one
            // (the user, 2026-12-13). The clear button lives outside
            // the field in both modes (see SearchHeader).
            trailingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.padding(end = 16.dp).size(24.dp)) },
            singleLine = true,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onDismissKeyboard() }),
            colors = fieldColors) }
}
// The scrollable part: search hits while typing, saved places otherwise.
// Rows sit 8 dp apart, each its own card.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun LocationList(
    state: UiState, search: SearchState, onDismissKeyboard: () -> Unit,
    onUseCurrent: () -> Unit, onSelect: (Place) -> Unit, onRemove: (Place) -> Unit) {
    val rail = Modifier.widthIn(max = 720.dp).fillMaxWidth()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp + bottomInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (search.query.isNotBlank()) searchHits(search, rail, onDismissKeyboard, onSelect)
        else savedPlaces(state, rail, onUseCurrent, onSelect, onRemove) }
}
// Rows shown while a query is typed: spinner, error, empty hint, then hits.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.searchHits(
    search: SearchState, rail: Modifier, onDismissKeyboard: () -> Unit, onSelect: (Place) -> Unit) {
    when {
        search.searching -> item {
            Box(rail.padding(32.dp), contentAlignment = Alignment.Center) { LoadingIndicator() } }
        search.error != null -> item { Hint(search.error, rail) }
        search.results.isEmpty() -> item { Hint(stringResource(R.string.s_loc_no_results, search.query), rail) } }
    itemsIndexed(search.results, key = { i, p -> "r$i${p.key}" }) { _, p ->
        PlaceRow(
            title = p.name,
            subtitle = searchResultLine(p),
            icon = Icons.Rounded.Place,
            shape = MaterialShapes.Pill,
            selected = false,
            modifier = rail,
            onClick = { onDismissKeyboard(); onSelect(p) }) }
}
// "Region · 12.34, 56.78" under a search hit; blank parts are dropped.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun searchResultLine(place: Place): String {
    val coords = String.format(java.util.Locale.US, "%.2f, %.2f", place.lat, place.lon)
    return listOf(place.region, coords).filter(String::isNotBlank).joinToString(" · ")
}
// The default view: the current-location row, then the saved places.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.savedPlaces(
    state: UiState, rail: Modifier,
    onUseCurrent: () -> Unit, onSelect: (Place) -> Unit, onRemove: (Place) -> Unit) {
    item { SectionLabel(stringResource(R.string.s_loc_your_location), rail) }
    item {
        PlaceRow(
            title = stringResource(R.string.s_loc_current),
            subtitle = currentPlaceLine(state),
            icon = Icons.Rounded.MyLocation,
            shape = MaterialShapes.Cookie7Sided,
            selected = state.usingCurrent,
            modifier = rail,
            onClick = onUseCurrent) }
    item { SectionLabel(stringResource(R.string.s_loc_saved), rail.padding(top = 18.dp)) }
    if (state.places.isEmpty()) item { Hint(stringResource(R.string.s_loc_empty), rail) }
    itemsIndexed(state.places, key = { _, p -> p.key }) { _, p ->
        PlaceRow(
            title = p.name,
            subtitle = p.region,
            icon = Icons.Rounded.LocationOn,
            shape = MaterialShapes.Clover4Leaf,
            selected = state.selection == p.key,
            modifier = rail.animateItem(),
            onClick = { onSelect(p) },
            trailing = {
                GlassCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = stringResource(R.string.s_loc_remove, p.name),
                    onClick = { onRemove(p) },
                    // Inside the tappable PlaceRow, which already
                    // shrinks/lights on press — no second, inner
                    // touchPhysics on the delete button.
                    nested = true,
                )
            }) }
}
// "Name, Region" under the current-location row, or its fallback caption.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun currentPlaceLine(state: UiState): String {
    val current = state.currentPlace ?: return stringResource(R.string.s_loc_current_sub)
    return listOf(current.name, current.region).filter(String::isNotBlank).joinToString(", ")
}
// A 48 dp round button: glass circle with the effect on, plain icon button with it off.
// With blur, the circle draws the blurred sky behind it and stays transparent.
// [nested]: inside a tappable row that already has touchPhysics — the
// button then carries none of its own, or both shrink together.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun GlassCircleButton(icon: ImageVector, label: String, onClick: () -> Unit, blur: Boolean = false, nested: Boolean = false) {
    if (!liquidGlassActive()) { IconButton(onClick = onClick, modifier = if (nested) Modifier.size(TopCircleButtonSize) else Modifier.size(TopCircleButtonSize).touchPhysics()) { Icon(icon, label, modifier = Modifier.size(TopCircleIconSize)) }; return }
    val blurred = blur && liquidBlurApplied()
    Surface(onClick = onClick, shape = CircleShape, color = if (blurred) Color.Transparent else glassOr(MaterialTheme.colorScheme.surfaceContainerHigh), border = glassBorderOr(null), modifier = Modifier.size(TopCircleButtonSize).then(if (nested) Modifier else Modifier.touchPhysics(CircleShape)).then(if (blur) Modifier.liquidGlassBlur(CircleShape, glassSurfaceColor(overContent = true)) else Modifier)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, modifier = Modifier.size(TopCircleIconSize)) } }
}
// Small primary-coloured caption above a group of rows.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun SectionLabel(text: String, modifier: Modifier) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = modifier.padding(start = 8.dp, bottom = 8.dp))
}
// Muted note for loading errors and empty states.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun Hint(text: String, modifier: Modifier) {
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = hintColor, modifier = modifier.padding(16.dp))
}
// One place as its own card: fully rounded on every corner, blurring
// the sky behind it while the glass is on. Shape badge, name, subtitle,
// check mark, optional trailing slot.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun PlaceRow(
    title: String, subtitle: String, icon: ImageVector, shape: RoundedPolygon,
    selected: Boolean, modifier: Modifier,
    onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val badgeContainer = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val badgeContent = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    val rowFill = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer
    val cardShape = continuousCardShape(LocalCardRounding.current.radiusDp.dp)
    val blurred = liquidBlurApplied()
    // The veil over the blur follows the Visual mode (see SearchField):
    // frost veil only in FROSTED, the translucent fill in TRANSLUCENT —
    // the unconditional frost veil read as a filled card there.
    // Selected row keeps its secondaryContainer hue: as the blur tint
    // when blurred, as a tinted glass fill otherwise — plain glassOr /
    // the neutral blur tint made selected and unselected rows identical
    // apart from the badge and check.
    val blurTint = if (selected) glassTintedOr(rowFill) else glassSurfaceColor(overContent = true)
    Surface(onClick = onClick, modifier = modifier.touchPhysics(cardShape).liquidGlassBlur(cardShape, blurTint), shape = cardShape, color = if (blurred) Color.Transparent else if (selected) glassTintedOr(rowFill) else glassOr(rowFill), border = glassBorderOr(null)) {
        Row(modifier = Modifier.padding(14.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(icon, shape, size = 42.dp, container = badgeContainer, content = badgeContent)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                PlaceSubtitle(subtitle) }
            if (selected) Icon(imageVector = Icons.Rounded.Check, contentDescription = stringResource(R.string.s_selected), modifier = Modifier.padding(horizontal = 8.dp).size(20.dp), tint = MaterialTheme.colorScheme.primary)
            if (trailing != null) trailing() } }
}
// The second line of a place row; nothing is drawn when it is blank.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun PlaceSubtitle(subtitle: String) {
    if (subtitle.isBlank()) return
    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
