@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.alerts.AlertConfig
import dev.vis.weather.alerts.AlertEngine
import dev.vis.weather.alerts.AlertPrefs
import dev.vis.weather.alerts.AlertScheduler
import dev.vis.weather.alerts.AlertType
import dev.vis.weather.alerts.Trigger
import dev.vis.weather.data.Place
import dev.vis.weather.data.Settings
import dev.vis.weather.ui.components.MorphingBlob
import dev.vis.weather.ui.components.SettingsGroup
import dev.vis.weather.ui.components.SettingsItemSurface
import dev.vis.weather.ui.components.SettingsSlider
import dev.vis.weather.ui.components.ShapeBadge
import dev.vis.weather.ui.components.SubScreen
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AlertDetailScreen(
    type: AlertType,
    settings: Settings,
    places: List<Place>,
    currentPlace: Place?,
    onBack: () -> Unit,
    onManageFriends: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember { AlertPrefs.get(context) }
    val configs by prefs.configs.collectAsState()
    val c = configs.getValue(type)
    val scope = rememberCoroutineScope()
    var testMessage by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    var picking by remember { mutableIntStateOf(0) }

    fun set(t: (AlertConfig) -> AlertConfig) {
        prefs.update(type, t)
        AlertScheduler.sync(context)
    }
    val askPermission = rememberNotificationPermission { ok ->
        if (ok) {
            set { it.copy(enabled = true) }
            if (type.trigger != Trigger.DAILY) AlertScheduler.runWatchNow(context)
        }
    }

    SubScreen(type.title, onBack) { w ->
        item {
            Hero(type, c.enabled, w)
        }
        item {
            Surface(
                onClick = { if (!c.enabled) askPermission() else set { it.copy(enabled = false) } },
                modifier = w,
                shape = RoundedCornerShape(32.dp),
                color = if (c.enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(Modifier.padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (c.enabled) R.string.al_on else R.string.al_off),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        modifier = Modifier.weight(1f),
                        color = if (c.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(checked = c.enabled, onCheckedChange = { if (it) askPermission() else set { x -> x.copy(enabled = false) } })
                }
            }
        }
        item {
            SettingsGroup(stringResource(R.string.al_how_it_works), w) {
                SettingsItemSurface(0, 1) {
                    Row(Modifier.padding(16.dp)) {
                        Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(howItWorks(type, c, settings), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // ---- schedule
        if (type.trigger == Trigger.DAILY) {
            item {
                SettingsGroup(stringResource(R.string.al_notification_time), w) {
                    SettingsItemSurface(0, 1) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimeChip(stringResource(R.string.al_alert_time), timeLabel(c.time, settings.use24h), Modifier.weight(1f)) { picking = 1 }
                        }
                    }
                }
            }
        }

        // ---- type-specific
        item { Options(type, c, w) { set(it) } }

        // ---- location
        item {
            LocationPicker(stringResource(R.string.al_location), c.location, places, currentPlace, w) { v -> set { it.copy(location = v) } }
        }

        item {
            val sentText = stringResource(R.string.al_test_sent)
            Column(w, horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = {
                        testing = true
                        scope.launch {
                            testMessage = AlertEngine.test(context, type) ?: sentText
                            testing = false
                        }
                    },
                    enabled = !testing,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(if (testing) R.string.al_checking_forecast else R.string.al_send_test), style = MaterialTheme.typography.titleMedium)
                }
                testMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (picking != 0) {
        TimeDialog(c.time, settings.use24h, onDismiss = { picking = 0 }) { m ->
            set { it.copy(time = m) }
            picking = 0
        }
    }
}

@Composable
private fun Hero(type: AlertType, enabled: Boolean, modifier: Modifier) {
    Column(modifier.padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            MorphingBlob(
                listOf(type.shape, MaterialShapes.Cookie12Sided, MaterialShapes.SoftBurst),
                if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                Modifier.size(150.dp),
            )
            Icon(
                type.icon, null, Modifier.size(64.dp),
                tint = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            type.description, style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

private fun howItWorks(type: AlertType, c: AlertConfig, s: Settings): String {
    val t = timeLabel(c.time, s.use24h)
    return when (type) {
        AlertType.ISS -> L.s(R.string.a4alr_how_iss, c.threshold.roundToInt())
        AlertType.METEOR -> L.s(R.string.al_how_meteor, t)
        AlertType.ECLIPSE -> L.s(R.string.a4alr_how_eclipse, t)
        AlertType.AURORA -> L.s(R.string.a4alr_how_aurora)
        AlertType.MILKYWAY -> L.s(R.string.a4alr_how_mw, t)
        AlertType.STARGAZING -> L.s(R.string.a4alr_how_star, t, c.threshold.roundToInt())
        AlertType.DEW -> L.s(R.string.a4alr_how_dew)
    }
}

@Composable
private fun Options(
    type: AlertType,
    c: AlertConfig,
    w: Modifier,
    set: ((AlertConfig) -> AlertConfig) -> Unit,
) {
    when (type) {
        AlertType.ISS -> SettingsGroup(stringResource(R.string.al_opt_thresholds), w) {
            SettingsSlider(
                stringResource(R.string.a4alr_opt_iss_min_elev), stringResource(R.string.a4alr_opt_degrees, c.threshold.roundToInt()), 0, 1,
                c.threshold.toFloat(), 10f..80f, steps = 13,
            ) { v -> set { it.copy(threshold = ((v / 5).roundToInt() * 5).toDouble()) } }
        }
        AlertType.STARGAZING -> SettingsGroup(stringResource(R.string.al_opt_thresholds), w) {
            SettingsSlider(
                stringResource(R.string.a4alr_opt_star_threshold), stringResource(R.string.a4alr_opt_percent, c.threshold.roundToInt()), 0, 1,
                c.threshold.toFloat(), 35f..90f, steps = 10,
            ) { v -> set { it.copy(threshold = ((v / 5).roundToInt() * 5).toDouble()) } }
        }
        else -> {}
    }
}

@Composable
private fun LocationPicker(
    title: String,
    value: String,
    places: List<Place>,
    currentPlace: Place?,
    w: Modifier,
    onPick: (String) -> Unit,
) {
    val follow = stringResource(R.string.al_loc_auto)
    val followSub = stringResource(R.string.al_loc_auto_sub)
    val current = stringResource(R.string.al_loc_current)
    val currentSub = currentPlace?.name ?: stringResource(R.string.al_loc_current_sub)
    val options = buildList {
        add(Triple("auto", follow, followSub))
        add(Triple("current", current, currentSub))
        places.forEach { add(Triple(it.key, it.name, it.region)) }
    }
    SettingsGroup(title, w) {
        options.forEachIndexed { i, (key, name, sub) ->
            val selected = key == value
            SettingsItemSurface(i, options.size, onClick = { onPick(key) }) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShapeBadge(
                        when (key) { "current", "auto" -> Icons.Rounded.MyLocation; else -> Icons.Rounded.Place },
                        if (selected) MaterialShapes.Cookie9Sided else MaterialShapes.Circle, size = 36.dp,
                        container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
