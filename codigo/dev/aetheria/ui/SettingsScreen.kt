@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.Dashboard
import dev.aetheria.R
import androidx.compose.runtime.remember
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.CalendarMonth
import dev.aetheria.data.LocationProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.rounded.Code
import dev.aetheria.data.Settings
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material.icons.rounded.SystemUpdate
import dev.aetheria.data.Updater
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Update
import dev.aetheria.ui.components.SettingsAction
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Widgets
import dev.aetheria.ui.components.SettingsGroup
import dev.aetheria.ui.components.SettingsInfo
import dev.aetheria.ui.components.SettingsRowInset
import dev.aetheria.ui.components.SettingsSwitch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material.icons.rounded.Info
import dev.aetheria.ui.components.SettingsItemSurface
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.material.icons.rounded.Palette
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.material.icons.rounded.Thermostat
import dev.aetheria.ui.components.SubScreen
import android.Manifest
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.widget.IssWidgetReceiver
import android.appwidget.AppWidgetManager
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import dev.aetheria.widget.MilkyWayWidgetReceiver
import android.content.ComponentName
import androidx.compose.material3.MaterialShapes
import dev.aetheria.widget.MoonWidgetReceiver
import android.content.Intent
import androidx.compose.material3.MaterialTheme
import dev.aetheria.widget.PlanetsWidgetReceiver
import android.net.Uri
import dev.aetheria.widget.StargazingWidgetReceiver
import android.os.Build
import dev.aetheria.widget.SunArcWidgetReceiver
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import dev.aetheria.widget.SunMoonWidgetReceiver
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import dev.aetheria.widget.WidgetRefreshWorker
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.Language
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material.icons.rounded.BugReport

/** Sub-screens reachable from the settings home. */
enum class SettingsPage { APPEARANCE, LAYOUT, UNITS, ALERTS, WIDGETS, DATA, STATS }

/** The settings home: look, weather, updates and about. */
@Composable
fun SettingsScreen(
    settings: Settings, updates: UpdateUi,
    onBack: () -> Unit, update: ((Settings) -> Settings) -> Unit,
    onCheckUpdates: () -> Unit, onInstallUpdate: () -> Unit,
    onOpen: (SettingsPage) -> Unit,
    placeLabel: String = "",
    onOpenLocations: () -> Unit = {},
) {
    val context = LocalContext.current
    SubScreen(stringResource(R.string.s_settings_title), onBack) { w ->
        SettingsScreenItems(w, settings, updates, update, onCheckUpdates, onInstallUpdate, onOpen, context, placeLabel, onOpenLocations)
    }
}

/** The settings home items: the four groups. */
private fun LazyListScope.SettingsScreenItems(
    w: Modifier, settings: Settings, updates: UpdateUi,
    update: ((Settings) -> Settings) -> Unit,
    onCheckUpdates: () -> Unit, onInstallUpdate: () -> Unit, onOpen: (SettingsPage) -> Unit,
    context: Context, placeLabel: String, onOpenLocations: () -> Unit,
) {
    item { SettingsLookGroup(w, onOpen, context) }
    item { SettingsWeatherGroup(w, onOpen, placeLabel, onOpenLocations) }
    item { SettingsUpdatesGroup(w, settings, updates, update, onCheckUpdates, onInstallUpdate) }
    item { SettingsAboutGroup(w, context, onOpen) }
    item { SettingsCoffeeGroup(w, context) }
}
/** The look group: appearance, widgets and language. */
@Composable
private fun SettingsLookGroup(w: Modifier, onOpen: (SettingsPage) -> Unit, context: Context) =
    SettingsGroup(stringResource(R.string.s_group_look), w) {
        val n = 4
        SettingsAction(
            stringResource(R.string.s_appearance), stringResource(R.string.s_appearance_sub),
            Icons.Rounded.Palette, MaterialShapes.Flower, 0, n, chevron = true,
        ) { onOpen(SettingsPage.APPEARANCE) }
        SettingsAction(
            stringResource(R.string.s_layout), stringResource(R.string.s_layout_sub),
            Icons.Rounded.Dashboard, MaterialShapes.Cookie6Sided, 1, n, chevron = true,
        ) { onOpen(SettingsPage.LAYOUT) }
        SettingsAction(
            stringResource(R.string.s_widgets), stringResource(R.string.s_widgets_sub),
            Icons.Rounded.Widgets, MaterialShapes.Cookie4Sided, 2, n, chevron = true,
        ) { onOpen(SettingsPage.WIDGETS) }
        val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
        val languageName = locale.getDisplayName(locale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        SettingsAction(
            stringResource(R.string.s_language), stringResource(R.string.s_language_sub, languageName),
            Icons.Rounded.Language, MaterialShapes.Clover4Leaf, 3, n, chevron = true,
        ) { openLanguageSettings(context) }
    }

/** The astronomy group: alerts, units and activity. */
@Composable
private fun SettingsWeatherGroup(w: Modifier, onOpen: (SettingsPage) -> Unit, placeLabel: String, onOpenLocations: () -> Unit) =
    SettingsGroup(stringResource(R.string.s_group_weather), w) {
        val n = 4
        // Location first (the user, 2026-12-13): it used to be the
        // pill at the top of Home; choosing a place lives here now,
        // same screen behind it.
        SettingsAction(
            stringResource(R.string.s_location), placeLabel,
            Icons.Rounded.NearMe, MaterialShapes.Circle, 0, n, chevron = true,
        ) { onOpenLocations() }
        SettingsAction(
            stringResource(R.string.s_units), stringResource(R.string.s_units_sub),
            Icons.Rounded.Thermostat, MaterialShapes.Arch, 1, n, chevron = true,
        ) { onOpen(SettingsPage.UNITS) }
        SettingsAction(
            stringResource(R.string.s_alerts), stringResource(R.string.s_alerts_sub),
            Icons.Rounded.Notifications, MaterialShapes.Sunny, 2, n, chevron = true,
        ) { onOpen(SettingsPage.ALERTS) }
        // IB (2026-12-10): the decision — the Stats screen ("Sua
        // atividade") gets an entry here, in the Astronomy group. The
        // screen itself and its navigation (openSettingsPage STATS ->
        // push(Screen.STATS)) already existed; only the row was missing.
        SettingsAction(
            stringResource(R.string.s_activity), stringResource(R.string.s_activity_sub),
            Icons.Rounded.CalendarMonth, MaterialShapes.Cookie7Sided, 3, n, chevron = true,
        ) { onOpen(SettingsPage.STATS) }
    }

/** The update status line: downloading, checking, a message or installed. */
@Composable
private fun updateStatus(updates: UpdateUi): String {
    val progress = updates.progress
    return if (progress != null) stringResource(R.string.s_update_downloading, (progress * 100).toInt())
    else if (updates.checking) stringResource(R.string.s_update_checking)
    else updates.message ?: stringResource(R.string.s_update_installed, Updater.currentVersion)
}

/** The updates group: auto-update switch and the check/install row. */
@Composable
private fun SettingsUpdatesGroup(
    w: Modifier, settings: Settings, updates: UpdateUi,
    update: ((Settings) -> Settings) -> Unit,
    onCheckUpdates: () -> Unit, onInstallUpdate: () -> Unit,
) =
    SettingsGroup(stringResource(R.string.s_group_updates), w) {
        val release = updates.release
        SettingsAction(
            if (release != null) stringResource(R.string.s_update_install, release.version)
            else stringResource(R.string.s_update_check),
            updateStatus(updates),
            Icons.Rounded.SystemUpdate, MaterialShapes.Flower, 0, 2,
        ) { if (release != null) onInstallUpdate() else onCheckUpdates() }
        SettingsSwitch(
            stringResource(R.string.s_auto_update), stringResource(R.string.s_auto_update_sub),
            Icons.Rounded.Update, MaterialShapes.Cookie9Sided, 1, 2, settings.autoUpdate,
        ) { v -> update { it.copy(autoUpdate = v) } }
    }

/** The about group: open data, data sources, version, source and bug report. */
@Composable
private fun SettingsAboutGroup(w: Modifier, context: Context, onOpen: (SettingsPage) -> Unit) =
    SettingsGroup(stringResource(R.string.s_group_about), w) {
        SettingsInfo("Aetheria", stringResource(R.string.s_about_version, Updater.currentVersion), 0, 4, Icons.Rounded.Info, trailing = stringResource(R.string.s_about_zui))
        SettingsAction(
            stringResource(R.string.s_data_title), stringResource(R.string.s_data_intro),
            Icons.Rounded.Source, MaterialShapes.Gem, 1, 4, chevron = true,
        ) { onOpen(SettingsPage.DATA) }
        SettingsAction(
            stringResource(R.string.s_source_code), Updater.REPO_URL.removePrefix("https://"),
            Icons.Rounded.Code, MaterialShapes.Cookie6Sided, 2, 4, chevron = true,
        ) { openUrl(context, Updater.REPO_URL) }
        SettingsAction(
            stringResource(R.string.s_report_bug), stringResource(R.string.s_report_bug_sub),
            Icons.Rounded.BugReport, MaterialShapes.Clover4Leaf, 3, 4, chevron = true,
        ) { openUrl(context, Updater.REPO_URL + "/issues/new") }
    }

private object CoffeeAddresses {
    const val SOL = "A8b2z1SBF7hPHcfKnJz9KutVXxhNGP7atZ6feiKT5L9m"
    const val BTC = "bc1qgjh0hn90pr96gxeujve879s03x4xj253wpx0gw"
    const val ETH = "0x81B9771802c51FB95DD0796048791e30337Ab059"
}

@Composable
private fun SettingsCoffeeGroup(w: Modifier, context: Context) =
    SettingsGroup(stringResource(R.string.s_coffee_title), w, Icons.Rounded.LocalCafe) {
        CoffeeRow(0, 3, R.drawable.ic_crypto_sol, "Solana (SOL)", CoffeeAddresses.SOL, context)
        CoffeeRow(1, 3, R.drawable.ic_crypto_btc, "Bitcoin (BTC)", CoffeeAddresses.BTC, context)
        CoffeeRow(2, 3, R.drawable.ic_crypto_eth, "Ethereum / EVM (ETH)", CoffeeAddresses.ETH, context)
    }

@Composable
private fun CoffeeRow(index: Int, count: Int, logo: Int, name: String, address: String, context: Context) =
    SettingsItemSurface(index, count) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = SettingsRowInset, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(logo),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp).clip(CircleShape),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = { copyAddress(context, address) }, modifier = Modifier.touchPhysics()) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.s_coffee_copy))
            }
        }
    }

private fun copyAddress(context: Context, address: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Aetheria", address))
    Toast.makeText(context, context.getString(R.string.s_coffee_copied), Toast.LENGTH_SHORT).show()
}

private fun openUrl(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun openLanguageSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= 33) {
        Intent(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
    } else {
        Intent(android.provider.Settings.ACTION_LOCALE_SETTINGS)
    }
    startLocaleSettings(context, intent)
}

/** Starts the locale settings, falling back to the system locale page. */
private fun startLocaleSettings(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { openLocaleSettingsFallback(context) }
}

/** The fallback locale page when the app-specific one fails to open. */
private fun openLocaleSettingsFallback(context: Context) =
    runCatching {
        context.startActivity(Intent(android.provider.Settings.ACTION_LOCALE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

// -- widgets ----------------------------------------------------------------

/** The widgets screen: location follow and pinning. */
@Composable
fun WidgetsScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val pinnable = Build.VERSION.SDK_INT >= 26 &&
        AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
    val requestBackgroundLocation = rememberBackgroundLocationAsk()
    val background = rememberBackgroundFollow(context)
    WidgetsScreenBody(onBack, context, pinnable, requestBackgroundLocation, background)
}

/** Whether location is followed in the background, re-checked on resume. */
@Composable
private fun rememberBackgroundFollow(context: Context): Boolean {
    val initial = LocationProvider.hasBackground(context)
    var follow by remember { mutableStateOf(initial) }
    // The grant usually happens on the system settings page, so re-check whenever we come back.
    LifecycleResumeEffect(Unit) {
        follow = LocationProvider.hasBackground(context)
        onPauseOrDispose { }
    }
    return follow
}

/** The widgets screen body: location group, pin group and the hint. */
@Composable
private fun WidgetsScreenBody(
    onBack: () -> Unit,
    context: Context,
    pinnable: Boolean,
    requestBackgroundLocation: () -> Unit,
    background: Boolean,
) =
    SubScreen(stringResource(R.string.s_widgets), onBack) { w ->
        item { WidgetsLocationGroup(w, background, requestBackgroundLocation, context) }
        item { WidgetsPinGroup(w, pinnable, context) }
        item { WidgetsHint(w) }
    }

/** The widgets location group: the follow-location switch. */
@Composable
private fun WidgetsLocationGroup(
    w: Modifier, background: Boolean,
    requestBackgroundLocation: () -> Unit, context: Context,
) =
    SettingsGroup(stringResource(R.string.s_widgets_location), w) {
        SettingsSwitch(
            stringResource(R.string.s_widgets_follow_location),
            stringResource(R.string.s_widgets_follow_location_desc),
            Icons.Rounded.NearMe, MaterialShapes.Circle, 0, 1, background,
        ) { on -> if (on) requestBackgroundLocation() else openAppDetails(context) }
    }

/** The widgets pin group: one row per pinnable widget. */
@Composable
private fun WidgetsPinGroup(w: Modifier, pinnable: Boolean, context: Context) =
    SettingsGroup(stringResource(if (pinnable) R.string.s_widgets_tap_to_add else R.string.s_widgets_add_from_picker), w) {
        pinnableWidgets.forEachIndexed { i, (titleRes, receiver) -> PinnableWidgetRow(i, titleRes, receiver, pinnable, context) }
    }

/** One pinnable widget row: label, description and the pin request on tap. */
@Composable
private fun PinnableWidgetRow(i: Int, titleRes: Int, receiver: Class<*>, pinnable: Boolean, context: Context) =
    SettingsAction(
        stringResource(titleRes),
        widgetDescriptions[titleRes]?.let { stringResource(it) },
        Icons.Rounded.Widgets, widgetShapes[i % widgetShapes.size], i, pinnableWidgets.size,
        // Sem suporte a fixar, a linha não faz nada ao toque — fica
        // desativada (sem ripple, esbatida) em vez de parecer tocável.
        enabled = pinnable,
    ) {
        if (pinnable) requestPinWidget(context, receiver)
    }

/** Asks the system to pin one widget to the home screen. */
private fun requestPinWidget(context: Context, receiver: Class<*>) {
    AppWidgetManager.getInstance(context)
        .requestPinAppWidget(ComponentName(context, receiver), null, null)
}

/** The hint under the widgets groups. */
@Composable
private fun WidgetsHint(w: Modifier) =
    Text(
        stringResource(R.string.s_widgets_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = w.padding(horizontal = SettingsRowInset),
    )

/** Asks for "Allow all the time" location, getting the foreground grant first when needed. */
@Composable
private fun rememberBackgroundLocationAsk(): () -> Unit {
    val ctx = LocalContext.current
    var askedAtMs by remember { mutableStateOf(0L) }
    val onGranted = { WidgetRefreshWorker.runNow(ctx) }
    val background = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onGranted()
        // Answered instantly = no UI was shown (denied before), so send them to the app's settings.
        else if (SystemClock.elapsedRealtime() - askedAtMs < 500) openAppDetails(ctx)
    }
    fun askBackground() {
        if (Build.VERSION.SDK_INT >= 29) {
            askedAtMs = SystemClock.elapsedRealtime()
            background.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else onGranted()
    }
    val foreground = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { granted -> granted }) askBackground() else openAppDetails(ctx)
    }
    val coarseAndFine = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
    val request: () -> Unit = {
        if (LocationProvider.hasPermission(ctx)) askBackground()
        else foreground.launch(coarseAndFine)
    }
    return request
}

/** Opens the app's page in the system settings. */
private fun openAppDetails(context: Context) {
    val intent = Intent(
        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private val widgetDescriptions = mapOf<Int, Int>(
    R.string.a4wid_stargazing_label to R.string.a4wid_stargazing_desc,
    R.string.a4wid_moon_label to R.string.a4wid_moon_desc,
    R.string.a4wid_milkyway_label to R.string.a4wid_milkyway_desc,
    R.string.a4wid_sunarc_label to R.string.a4wid_sunarc_desc,
    R.string.a4wid_planets_label to R.string.a4wid_planets_desc,
    R.string.a4wid_iss_label to R.string.a4wid_iss_desc,
    R.string.s_widget_sunmoon to R.string.s_widget_sunmoon_desc,
)

private val pinnableWidgets: List<Pair<Int, Class<*>>> = listOf(
    R.string.a4wid_stargazing_label to StargazingWidgetReceiver::class.java,
    R.string.a4wid_moon_label to MoonWidgetReceiver::class.java,
    R.string.a4wid_milkyway_label to MilkyWayWidgetReceiver::class.java,
    R.string.a4wid_sunarc_label to SunArcWidgetReceiver::class.java,
    R.string.a4wid_planets_label to PlanetsWidgetReceiver::class.java,
    R.string.a4wid_iss_label to IssWidgetReceiver::class.java,
    R.string.s_widget_sunmoon to SunMoonWidgetReceiver::class.java,
)

private val widgetShapes: List<RoundedPolygon> = listOf(
    MaterialShapes.Cookie4Sided, MaterialShapes.Cookie7Sided, MaterialShapes.Gem, MaterialShapes.Flower,
    MaterialShapes.Cookie12Sided, MaterialShapes.Square, MaterialShapes.Arch, MaterialShapes.Sunny,
    MaterialShapes.Clover4Leaf,
)
