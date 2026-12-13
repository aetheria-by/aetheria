@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.alerts
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import dev.aetheria.L
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Surface
import dev.aetheria.R
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import dev.aetheria.alerts.AlertConfig
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import dev.aetheria.alerts.AlertEngine
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import dev.aetheria.alerts.AlertPrefs
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import dev.aetheria.alerts.AlertScheduler
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import dev.aetheria.alerts.AlertType
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import dev.aetheria.alerts.Trigger
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import dev.aetheria.data.Place
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import dev.aetheria.data.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.rememberCoroutineScope
import dev.aetheria.ui.components.LocalCardRounding
import dev.aetheria.ui.components.continuousCardShape
import dev.aetheria.ui.components.MorphingBlob
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.setValue
import dev.aetheria.ui.components.SettingsGroup
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.Alignment
import dev.aetheria.ui.components.SettingsItemSurface
import dev.aetheria.ui.components.SettingsRowIcon
import dev.aetheria.ui.components.SettingsRowInset
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.ui.Modifier
import dev.aetheria.ui.components.SettingsSlider
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.Place
import androidx.compose.ui.res.stringResource
import dev.aetheria.ui.components.SubScreen
import androidx.compose.material3.Button
import androidx.compose.ui.unit.dp
import dev.aetheria.ui.components.glassBorderOr
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import kotlinx.coroutines.launch
import dev.aetheria.ui.components.glassOr
import androidx.compose.material3.Icon
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.roundToInt

/**
 * Settings for one alert type: on/off, when it fires, where it watches, its thresholds,
 * and a test button that sends the real notification now.
 */
@Composable
fun AlertDetailScreen(
    currentPlace: Place?,
    onBack: () -> Unit,
    settings: Settings,
    places: List<Place>,
    type: AlertType,
) {
    // The screen reads alert state from the prefs store.
    val context = LocalContext.current
    val prefs = remember { AlertPrefs.get(context) }
    val scope = rememberCoroutineScope()
    val configs by prefs.configs.collectAsState()
    val config = configs.getValue(type)
    var testMessage by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    // 0 = no picker, 1 = notification time.
    var picking by remember { mutableIntStateOf(0) }

    fun update(transform: (AlertConfig) -> AlertConfig) {
        prefs.update(type, transform)
        AlertScheduler.sync(context)
    }

    // O limiar não muda o agendamento (nem liga/desliga, nem muda a hora
    // ou o lugar): gravá-lo não precisa do sync, que reconcilia
    // WorkManager/alarmes. Só o valor fica guardado para a próxima
    // verificação.
    fun updateThreshold(transform: (AlertConfig) -> AlertConfig) {
        prefs.update(type, transform)
    }

    // O pedido de ativar fica pendente quando o usuário nega e o app o leva
    // aos Ajustes: ao voltar de lá com a permissão concedida, a tela retoma
    // sem passar pelo launcher — sem esta re-verificação, o pedido ficava
    // perdido e o alerta continuava desligado até o usuário tocar outra
    // vez em ativar. Mesmo padrão da RA (SkyArScreen) e da lista de
    // alertas (AlertsScreen).
    var pendingEnable by remember { mutableStateOf(false) }
    val askPermission = rememberNotificationPermission { granted ->
        if (!granted) {
            pendingEnable = true
            return@rememberNotificationPermission
        }
        pendingEnable = false
        update { it.copy(enabled = true) }
        if (type.trigger == Trigger.DAILY) return@rememberNotificationPermission
        AlertScheduler.runWatchNow(context)
    }
    LifecycleResumeEffect(Unit) {
        if (pendingEnable) {
            pendingEnable = false
            if (notificationsGranted(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                update { it.copy(enabled = true) }
                if (type.trigger != Trigger.DAILY) AlertScheduler.runWatchNow(context)
            }
        }
        onPauseOrDispose { }
    }

    // The notification-time picker.
    if (picking != 0) {
        TimePickerHost(config.time, settings.use24h,
            onPick = { minutes ->
                update { it.copy(time = minutes) }
                picking = 0
            },
            onDismiss = { picking = 0 },
        )
    }

    // The screen content.
    SubScreen(type.title, onBack) { w ->
        item { AlertHero(type, config.enabled, w) }
        item {
            EnableCard(
                enabled = config.enabled,
                modifier = w,
                onEnable = { askPermission() },
                onDisable = { update { it.copy(enabled = false) } },
            )
        }
        item {
            HowItWorksCard(type, config, settings, w)
        }
        if (type.trigger == Trigger.DAILY) {
            item {
                NotificationTimeCard(config, settings, w) { picking = 1 }
            }
        }
        item { TypeOptions(type, config, w) { updateThreshold(it) } }
        item {
            LocationPicker(
                title = stringResource(R.string.al_location),
                // A location pointing at a removed place shows as
                // "auto" — what the engine migrates it to on its next
                // run — instead of no row selected at all.
                value = config.location.takeIf { loc ->
                    loc == "auto" || loc == "current" || places.any { it.key == loc }
                } ?: "auto",
                places = places,
                currentPlace = currentPlace,
                modifier = w,
            ) { picked -> update { it.copy(location = picked) } }
        }
        item {
            val sentText = stringResource(R.string.al_test_sent)
            TestSection(
                testing = testing,
                testMessage = testMessage,
                sentText = sentText,
                w = w,
                onTest = {
                    testing = true
                    scope.launch {
                        testMessage = AlertEngine.test(context, type) ?: sentText
                        testing = false
                    }
                },
            )
        }
    }
} // AlertDetailScreen

/** The notification-time picker dialog. */
@Composable
private fun TimePickerHost(time: Int, use24h: Boolean, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    TimeDialog(time, use24h, onDismiss = onDismiss) { minutes ->
        onPick(minutes)
    }
} // TimePickerHost

/** The hero: morphing blob with the alert icon and description. */
@Composable
private fun AlertHero(type: AlertType, enabled: Boolean, modifier: Modifier) {
    Column(modifier.padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AlertHeroIcon(type, enabled)
        Spacer(Modifier.height(12.dp))
        Text(
            type.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
} // AlertHero

/** The morphing blob with the alert icon. */
@Composable
private fun AlertHeroIcon(type: AlertType, enabled: Boolean) {
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        val blobColor = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
        MorphingBlob(
            shapes = listOf(type.shape, MaterialShapes.Cookie12Sided, MaterialShapes.SoftBurst),
            color = blobColor,
            modifier = Modifier.size(150.dp),
        )
        Icon(
            type.icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = if (enabled) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
} // AlertHeroIcon

/** The card explaining when this alert fires. */
@Composable
private fun HowItWorksCard(type: AlertType, config: AlertConfig, settings: Settings, w: Modifier) {
    SettingsGroup(stringResource(R.string.al_how_it_works), w) {
        SettingsItemSurface(0, 1) {
            HowItWorksRow(type, config, settings)
        }
    }
} // HowItWorksCard

/** The icon and explanation inside the how-it-works card. */
@Composable
private fun HowItWorksRow(type: AlertType, config: AlertConfig, settings: Settings) {
    Row(Modifier.padding(horizontal = SettingsRowInset, vertical = 16.dp)) {
        SettingsRowIcon(Icons.Rounded.Info, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(
            howItWorks(type, config, settings),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(top = 3.dp),
        )
    }
} // HowItWorksRow

/** The notification-time card, shown for daily alerts. */
@Composable
private fun NotificationTimeCard(config: AlertConfig, settings: Settings, w: Modifier, onPick: () -> Unit) {
    SettingsGroup(stringResource(R.string.al_notification_time), w) {
        SettingsItemSurface(0, 1) {
            NotificationTimeRow(config, settings, onPick)
        }
    }
} // NotificationTimeCard

/** The time chip inside the notification-time card. */
@Composable
private fun NotificationTimeRow(config: AlertConfig, settings: Settings, onPick: () -> Unit) {
    Row(Modifier.padding(horizontal = SettingsRowInset, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TimeChip(
            label = stringResource(R.string.al_alert_time),
            value = timeLabel(config.time, settings.use24h),
            modifier = Modifier.weight(1f),
        ) { onPick() }
    }
} // NotificationTimeRow

/** The test button and its result message. */
@Composable
private fun TestSection(
    testing: Boolean,
    testMessage: String?,
    sentText: String,
    w: Modifier,
    onTest: () -> Unit,
) {
    Column(w, horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onTest,
            enabled = !testing,
            modifier = Modifier.fillMaxWidth().height(56.dp).touchPhysics(),
        ) {
            Icon(Icons.Rounded.NotificationsActive, null)
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(if (testing) R.string.al_checking_forecast else R.string.al_send_test),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        testMessage?.let { message ->
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
} // TestSection

/** The on/off card with its switch. */
@Composable
private fun EnableCard(
    enabled: Boolean,
    modifier: Modifier,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background = if (enabled) {
        glassOr(colors.primaryContainer)
    } else {
        glassOr(colors.surfaceContainerHigh)
    }
    Surface(
        onClick = { if (enabled) onDisable() else onEnable() },
        modifier = modifier.touchPhysics(),
        shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp),
        color = background,
        border = glassBorderOr(null),
    ) {
        Row(Modifier.padding(horizontal = SettingsRowInset, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(if (enabled) R.string.al_on else R.string.al_off),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f),
                color = if (enabled) colors.onPrimaryContainer else colors.onSurface,
            )
            // No touchPhysics on the switch: the card already
            // shrinks/lights on press (see SettingsSwitch).
            Switch(
                checked = enabled,
                onCheckedChange = { checked -> if (checked) onEnable() else onDisable() },
            )
        }
    }
} // EnableCard

/** Plain-language explanation of when this alert fires. */
private fun howItWorks(type: AlertType, c: AlertConfig, s: Settings): String {
    val time = timeLabel(c.time, s.use24h)
    return when (type) {
        AlertType.ISS -> L.s(R.string.a4alr_how_iss, c.threshold.roundToInt())
        AlertType.METEOR -> L.s(R.string.al_how_meteor, time)
        AlertType.ECLIPSE -> L.s(R.string.a4alr_how_eclipse, time)
        AlertType.AURORA -> L.s(R.string.a4alr_how_aurora)
        AlertType.MILKYWAY -> L.s(R.string.a4alr_how_mw, time)
        AlertType.STARGAZING -> L.s(R.string.a4alr_how_star, time, c.threshold.roundToInt())
        AlertType.DEW -> L.s(R.string.a4alr_how_dew)
    }
} // howItWorks

/** Threshold sliders; only ISS and stargazing have one. */
@Composable
private fun TypeOptions(
    type: AlertType,
    c: AlertConfig,
    w: Modifier,
    set: ((AlertConfig) -> AlertConfig) -> Unit,
) {
    // Sliders snap to steps of 5. O valor vive em estado local durante o
    // arrasto: gravar a cada tick escrevia nas prefs (e, antes, ainda
    // sincronizava o agendamento) na thread principal, dezenas de vezes
    // por gesto. Grava-se uma vez, quando o dedo levanta.
    fun snap(value: Float) = ((value / 5).roundToInt() * 5).toDouble()
    var local by remember(type) { mutableStateOf(c.threshold.toFloat()) }
    var dragging by remember(type) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(c.threshold, dragging) {
        if (!dragging) local = c.threshold.toFloat()
    }
    val onSlide: (Float) -> Unit = { v -> dragging = true; local = snap(v).toFloat() }
    val onSlideEnd: () -> Unit = {
        dragging = false
        set { it.copy(threshold = local.toDouble()) }
    }
    when (type) {
        AlertType.ISS -> SettingsGroup(stringResource(R.string.al_opt_thresholds), w) {
            SettingsSlider(
                title = stringResource(R.string.a4alr_opt_iss_min_elev),
                valueLabel = stringResource(R.string.a4alr_opt_degrees, local.roundToInt()),
                index = 0,
                count = 1,
                value = local,
                range = 10f..80f,
                steps = 13,
                onFinished = onSlideEnd,
            ) { v -> onSlide(v) }
        }
        AlertType.STARGAZING -> SettingsGroup(stringResource(R.string.al_opt_thresholds), w) {
            SettingsSlider(
                title = stringResource(R.string.a4alr_opt_star_threshold),
                valueLabel = stringResource(R.string.a4alr_opt_percent, local.roundToInt()),
                index = 0,
                count = 1,
                value = local,
                range = 35f..90f,
                steps = 10,
                onFinished = onSlideEnd,
            ) { v -> onSlide(v) }
        }
        else -> Unit
    }
} // TypeOptions // TypeOptions

/** The location picker: auto, current, or a saved place. */
@Composable
private fun LocationPicker(
    value: String,
    title: String,
    places: List<Place>,
    currentPlace: Place?,
    modifier: Modifier,
    onPick: (String) -> Unit,
) {
    val options = buildList {
        add(Triple("auto", stringResource(R.string.al_loc_auto), stringResource(R.string.al_loc_auto_sub)))
        val currentSub = currentPlace?.name ?: stringResource(R.string.al_loc_current_sub)
        add(Triple("current", stringResource(R.string.al_loc_current), currentSub))
        places.forEach { place -> add(Triple(place.key, place.name, place.region)) }
    }
    SettingsGroup(title, modifier) {
        options.forEachIndexed { index, (key, name, sub) ->
            LocationRow(key, name, sub, key == value, index, options.size) { onPick(key) }
        }
    }
} // LocationPicker // LocationPicker

/** One location option row. */
@Composable
private fun LocationRow(
    key: String,
    name: String,
    sub: String,
    selected: Boolean,
    index: Int,
    count: Int,
    onPick: () -> Unit,
) {
    val badgeIcon = if (key == "current" || key == "auto") Icons.Rounded.MyLocation else Icons.Rounded.Place
    SettingsItemSurface(index, count, onClick = onPick) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = SettingsRowInset, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsRowIcon(
                badgeIcon,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                if (sub.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selected) {
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
} // LocationRow
