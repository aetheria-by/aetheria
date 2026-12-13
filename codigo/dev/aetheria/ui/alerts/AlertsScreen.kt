@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.alerts
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import dev.aetheria.L
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import dev.aetheria.R
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.TextButton
import dev.aetheria.alerts.AlertConfig
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import dev.aetheria.alerts.AlertGroup
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import dev.aetheria.alerts.AlertLog
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import dev.aetheria.alerts.AlertPrefs
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import dev.aetheria.alerts.AlertScheduler
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableStateOf
import dev.aetheria.alerts.AlertType
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import dev.aetheria.alerts.PlaceRegions
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.setValue
import dev.aetheria.alerts.Trigger
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Alignment
import dev.aetheria.alerts.Warning
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import dev.aetheria.alerts.WarningsApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.platform.LocalContext
import dev.aetheria.data.Place
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.ui.res.stringResource
import dev.aetheria.data.Settings
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.ui.text.style.TextOverflow
import dev.aetheria.ui.Fmt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.ui.unit.dp
import dev.aetheria.ui.components.LocalBottomInset
import dev.aetheria.ui.components.LocalCardRounding
import dev.aetheria.ui.components.continuousCardShape
import androidx.compose.material.icons.rounded.History
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.aetheria.ui.components.SettingsGroup
import androidx.compose.material.icons.rounded.NotificationsOff
import java.time.Instant
import dev.aetheria.ui.components.SettingsItemSurface
import dev.aetheria.ui.components.SettingsRowIcon
import dev.aetheria.ui.components.SettingsRowInset
import androidx.compose.material3.Button
import java.time.ZoneId
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import java.time.format.DateTimeFormatter
import dev.aetheria.ui.components.glassBorderOr
import androidx.compose.material3.Icon
import java.util.Locale
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize

/** How often watch alerts are checked, in minutes. */
private const val CHECK_INTERVAL_MINUTES = 30

/** One-line status for an alert row: "07:00", "Every 30 min"… */
fun AlertType.status(c: AlertConfig, use24h: Boolean): String = when {
    !c.enabled -> L.s(R.string.al_off)
    trigger == Trigger.DAILY -> L.s(R.string.al_status_daily_at, timeLabel(c.time, use24h))
    trigger == Trigger.PERSISTENT -> L.s(R.string.al_status_always_on)
    else -> L.p(R.plurals.al_status_checks_every, CHECK_INTERVAL_MINUTES)
}

/** The alerts screen: warnings, alert rows, quiet hours and history. */
@Composable
fun AlertsScreen(
    zone: ZoneId?,
    settings: Settings,
    onOpenWarnings: () -> Unit,
    place: Place?,
    warnings: List<Warning>,
    onOpenAlert: (AlertType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The screen reads alert state from the prefs store.
    val context = LocalContext.current
    // Alert state flows.
    val prefs = remember { AlertPrefs.get(context) }
    val history by prefs.history.collectAsState()
    val configs by prefs.configs.collectAsState()

    // Permission and exact-alarm state can change while the user is in system settings;
    // re-read them every time the screen resumes.
    var refreshTick by remember { mutableIntStateOf(0) }
    val notificationsOn = remember(refreshTick) {
        notificationsGranted(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val exactAlarmsOn = remember(refreshTick) { AlertScheduler.canExact(context) }
    val hasDailyEnabled = configs.any { (type, config) -> config.enabled && type.trigger == Trigger.DAILY }
    var exactBannerDismissed by remember { mutableStateOf(prefs.exactBannerDismissed) }

    // Enabling an alert from its row needs permission first; remember which one was tapped.
    var pendingEnable by remember { mutableStateOf<AlertType?>(null) }

    fun enableAlert(type: AlertType) {
        prefs.update(type) { it.copy(enabled = true) }
        AlertScheduler.sync(context)
        // Como no toggle: um diário não tem verificação imediata para
        // correr — o watch só trata dos WATCH.
        if (type.trigger != Trigger.DAILY) AlertScheduler.runWatchNow(context)
    }

    LifecycleResumeEffect(Unit) {
        refreshTick++
        // The enable request survives a trip to system settings: when the user
        // refuses the permission dialog, the launcher opens Settings instead;
        // if they grant it there, the alert they tapped is enabled on return,
        // instead of the request being silently dropped and the alert staying
        // off until they tap the row again. Same pattern as AlertDetailScreen.
        pendingEnable?.let { type ->
            pendingEnable = null
            if (notificationsGranted(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                enableAlert(type)
            }
        }
        onPauseOrDispose { }
    }

    val askPermission = rememberNotificationPermission { granted ->
        refreshTick++
        if (granted) {
            pendingEnable?.let { enableAlert(it) }
            pendingEnable = null
        }
        // Denied: keep pendingEnable — the launcher opens the system settings,
        // and the resume effect above enables the alert if permission is granted there.
    }

    val fmt = remember(settings, zone) { zone?.let { Fmt(settings, it) } }
    val coverage = remember(place) {
        place?.let { PlaceRegions.cached(context, it) }?.countryCode?.let { WarningsApi.coverage(it) }
    }

    fun toggle(type: AlertType, on: Boolean) {
        if (on && !notificationsOn) {
            pendingEnable = type
            askPermission()
            return
        }
        prefs.update(type) { it.copy(enabled = on) }
        AlertScheduler.sync(context)
        if (on && type.trigger != Trigger.DAILY) AlertScheduler.runWatchNow(context)
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 0.dp,
            bottom = 24.dp + LocalBottomInset.current,
        ),
    ) {
        val w = Modifier.widthIn(max = 720.dp).fillMaxWidth()
        item { ScreenHeader(w, onBack) }
        if (!notificationsOn) {
            item {
                Banner(
                    modifier = w,
                    icon = Icons.Rounded.NotificationsOff,
                    title = stringResource(R.string.al_banner_notif_title),
                    body = stringResource(R.string.al_banner_notif_body),
                    action = stringResource(R.string.al_banner_notif_action),
                    onAction = { askPermission() },
                )
            }
        } else if (hasDailyEnabled && !exactAlarmsOn && !exactBannerDismissed) {
            item {
                ExactAlarmBanner(w, context, prefs) { exactBannerDismissed = true }
            }
        }
        item { WarningsSection(place, warnings, fmt, coverage, w, onOpenWarnings) }
        alertGroups(configs, settings, w, onOpenAlert) { type, on -> toggle(type, on) }
        item { QuietHours(prefs, settings, w) }
        if (history.isNotEmpty()) {
            historySection(history, settings, w, onClear = { prefs.clearHistory() })
        }
    }
} // AlertsScreen

/** The alert groups, one section per group. */
private fun LazyListScope.alertGroups(
    configs: Map<AlertType, AlertConfig>,
    settings: Settings,
    w: Modifier,
    onOpenAlert: (AlertType) -> Unit,
    onToggle: (AlertType, Boolean) -> Unit,
) {
    for (group in AlertGroup.entries) {
        val types = AlertType.entries.filter { it.group == group }
        item(key = group.name) {
            AlertGroupSection(group, types, configs, settings, w, onOpenAlert, onToggle)
        }
    }
} // alertGroups

/** One alert group's card. */
@Composable
private fun AlertGroupSection(
    group: AlertGroup,
    types: List<AlertType>,
    configs: Map<AlertType, AlertConfig>,
    settings: Settings,
    w: Modifier,
    onOpenAlert: (AlertType) -> Unit,
    onToggle: (AlertType, Boolean) -> Unit,
) {
    SettingsGroup(group.title, w) {
        types.forEachIndexed { index, type ->
            AlertRow(
                type = type,
                config = configs.getValue(type),
                index = index,
                onClick = { onOpenAlert(type) },
                count = types.size,
                use24h = settings.use24h,
                onToggle = { on -> onToggle(type, on) },
            )
        }
    }
} // AlertGroupSection

/** The banner asking for the exact-alarm permission. */
@Composable
private fun ExactAlarmBanner(w: Modifier, context: android.content.Context, prefs: AlertPrefs, onDismissed: () -> Unit) {
    Banner(
        modifier = w,
        icon = Icons.Rounded.Alarm,
        title = stringResource(R.string.al_banner_exact_title),
        body = stringResource(R.string.al_banner_exact_body),
        action = stringResource(R.string.al_banner_exact_action),
        onDismiss = {
            prefs.exactBannerDismissed = true
            onDismissed()
        },
        onAction = { openExactAlarmSettings(context) },
    )
}

/** The screen title and subtitle. */
@Composable
private fun ScreenHeader(w: Modifier, onBack: () -> Unit) {
    Column(w.statusBarsPadding().padding(top = 8.dp, start = 4.dp)) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh, overContent = true),
            border = glassBorderOr(null),
            modifier = Modifier.size(TopCircleButtonSize).touchPhysics(),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.m_back), modifier = Modifier.size(TopCircleIconSize))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.al_screen_title), style = MaterialTheme.typography.displaySmallEmphasized)
        Text(
            stringResource(R.string.al_screen_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
} // ScreenHeader

/** The active-warnings card. */
@Composable
private fun WarningsSection(
    place: Place?,
    warnings: List<Warning>,
    fmt: Fmt?,
    coverage: String?,
    w: Modifier,
    onOpenWarnings: () -> Unit,
) {
    val title = if (place != null) {
        stringResource(R.string.al_active_warnings_place, place.name)
    } else {
        stringResource(R.string.al_active_warnings)
    }
    SettingsGroup(title, w, grouped = warnings.isEmpty()) {
        if (warnings.isEmpty()) {
            SettingsItemSurface(0, 1, onClick = onOpenWarnings) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = SettingsRowInset, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsRowIcon(Icons.Rounded.CheckCircle, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(14.dp))
                    TitleAndSubtitle(
                        title = stringResource(R.string.al_no_warnings),
                        subtitle = coverage?.let { stringResource(R.string.al_checked_with, it) }
                            ?: stringResource(R.string.al_coverage),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                        modifier = Modifier.size(TopCircleIconSize),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        } else {
            WarningsList(warnings, fmt, onOpenWarnings)
        }
    }
} // WarningsSection

/** The list of active warning cards. */
@Composable
private fun WarningsList(warnings: List<Warning>, fmt: Fmt?, onOpenWarnings: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        warnings.forEach { warning ->
            WarningCard(warning, fmt, Modifier.fillMaxWidth(), onClick = onOpenWarnings)
        }
    }
} // WarningsList

/** One alert row: icon, title, status and toggle. */
@Composable
private fun AlertRow(
    index: Int,
    type: AlertType,
    config: AlertConfig,
    onClick: () -> Unit,
    count: Int,
    use24h: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SettingsItemSurface(index, count, onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = SettingsRowInset, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsRowIcon(type.icon, tint = if (config.enabled) colors.onSurface else colors.onSurfaceVariant)
            Spacer(Modifier.width(14.dp))
            AlertRowText(type, config, use24h, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            // No touchPhysics on the switch: the row surface already
            // shrinks/lights on press (see SettingsSwitch).
            Switch(checked = config.enabled, onCheckedChange = onToggle)
            // A linha navega para o detalhe do alerta (o interruptor só
            // liga/desliga): o chevron diz isso, como nas outras linhas
            // que navegam — sem ele a linha parecia só um interruptor.
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                modifier = Modifier.size(TopCircleIconSize),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
} // AlertRow

/** The alert row's title and status line. */
@Composable
private fun AlertRowText(type: AlertType, config: AlertConfig, use24h: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Text(type.title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (config.enabled) type.status(config, use24h) else type.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = if (config.enabled) colors.onSurface else colors.onSurfaceVariant,
        )
    }
} // AlertRowText

/** A title line with a smaller subtitle line. */
@Composable
private fun TitleAndSubtitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
} // TitleAndSubtitle

private fun LazyListScope.historySection(
    history: List<AlertLog>,
    settings: Settings,
    w: Modifier,
    onClear: () -> Unit,
) {
    val shown = history.take(12)
    item {
        Column(w) {
            Row(Modifier.padding(start = SettingsRowInset), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.al_recent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClear, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.al_clear)) }
            }
            Spacer(Modifier.height(2.dp))
            SettingsGroup(null) {
                shown.forEachIndexed { i, entry -> HistoryRow(entry, settings, i, shown.size) }
            }
        }
    }
} // historySection

/** One history entry row inside the grouped card. */
@Composable
private fun HistoryRow(entry: AlertLog, settings: Settings, index: Int, count: Int) {
    SettingsItemSurface(index, count) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = SettingsRowInset, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsRowIcon(entry.type.icon, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    entry.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            val pattern = if (settings.use24h) "EEE HH:mm" else "EEE h:mm a"
            Text(
                Instant.ofEpochMilli(entry.time).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
} // HistoryRow

/** The quiet-hours card with its time pickers. */
@Composable
private fun QuietHours(prefs: AlertPrefs, settings: Settings, modifier: Modifier) {
    var start by remember { mutableIntStateOf(prefs.quietStart) }
    var end by remember { mutableIntStateOf(prefs.quietEnd) }
    var on by remember { mutableStateOf(prefs.quietHours) }
    // 0 = no picker, 1 = start, 2 = end.
    var picking by remember { mutableIntStateOf(0) }
    SettingsGroup(stringResource(R.string.al_quiet_hours), modifier) {
        val count = if (on) 2 else 1
        SettingsItemSurface(0, count, onClick = { on = !on; prefs.quietHours = on }) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = SettingsRowInset, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsRowIcon(Icons.Rounded.Bedtime)
                Spacer(Modifier.width(14.dp))
                TitleAndSubtitle(
                    title = stringResource(R.string.al_quiet_hours),
                    subtitle = stringResource(R.string.al_quiet_hours_desc),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Switch(checked = on, onCheckedChange = { checked -> on = checked; prefs.quietHours = checked })
            }
        }
        if (on) QuietHoursPickers(start, end, settings.use24h) { picking = it }
    }
    if (picking != 0) {
        QuietHoursPicker(picking, start, end, settings.use24h,
            onPick = { which, minutes ->
                if (which == 1) {
                    start = minutes
                    prefs.quietStart = minutes
                } else {
                    end = minutes
                    prefs.quietEnd = minutes
                }
                picking = 0
            },
            onDismiss = { picking = 0 },
        )
    }
} // QuietHours

/** The two time chips shown while quiet hours are on. */
@Composable
private fun QuietHoursPickers(start: Int, end: Int, use24h: Boolean, onPick: (Int) -> Unit) {
    SettingsItemSurface(1, 2, dividerInset = SettingsRowInset) {
        Row(Modifier.padding(horizontal = SettingsRowInset, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeChip(
                label = stringResource(R.string.al_quiet_from),
                value = timeLabel(start, use24h),
                modifier = Modifier.weight(1f),
            ) { onPick(1) }
            TimeChip(
                label = stringResource(R.string.al_quiet_until),
                value = timeLabel(end, use24h),
                modifier = Modifier.weight(1f),
            ) { onPick(2) }
        }
    }
} // QuietHoursPickers

/** The time picker dialog for a quiet-hours bound. */
@Composable
private fun QuietHoursPicker(
    picking: Int,
    start: Int,
    end: Int,
    use24h: Boolean,
    onPick: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = if (picking == 1) start else end
    TimeDialog(current, use24h, onDismiss = onDismiss) { minutes ->
        onPick(picking, minutes)
    }
} // QuietHoursPicker

/** A chip showing a label and a time value. */
@Composable
fun TimeChip(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.touchPhysics(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(vertical = 10.dp, horizontal = 16.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(text = value, style = MaterialTheme.typography.headlineSmallEmphasized, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
} // TimeChip

/** A dismissible banner with an action button. */
@Composable
private fun Banner(
    icon: ImageVector,
    action: String,
    onDismiss: (() -> Unit)? = null,
    title: String,
    body: String,
    onAction: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier, shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp), color = colors.tertiaryContainer) {
        Column(Modifier.padding(horizontal = SettingsRowInset, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsRowIcon(icon, tint = colors.onTertiaryContainer)
                Spacer(Modifier.width(14.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = colors.onTertiaryContainer,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.onTertiaryContainer)
            Spacer(Modifier.height(12.dp))
            BannerActions(action, onAction, onDismiss)
        }
    }
} // Banner

/** The action row at the bottom of a banner. */
@Composable
private fun BannerActions(action: String, onAction: () -> Unit, onDismiss: (() -> Unit)?) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onAction, modifier = Modifier.touchPhysics()) {
            Text(action)
        }
        if (onDismiss != null) {
            TextButton(onClick = onDismiss, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.al_not_now)) }
        }
    }
} // BannerActions
