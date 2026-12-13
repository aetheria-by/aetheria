@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package dev.aetheria.ui.alerts
import dev.aetheria.ui.effects.touchPhysics

import android.Manifest
import androidx.compose.material.icons.rounded.Waves
import android.content.pm.PackageManager
import android.content.Context
import androidx.compose.material.icons.rounded.SevereCold
import androidx.activity.compose.ManagedActivityResultLauncher
import android.content.Intent
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.AutoAwesome
import android.net.Uri
import androidx.compose.material.icons.rounded.Flood
import androidx.compose.material.icons.rounded.Contrast
import android.os.Build
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Nightlight
import android.provider.Settings as AndroidSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.rounded.NightsStay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TimePickerState
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import dev.aetheria.R
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TextButton
import dev.aetheria.alerts.AlertType
import androidx.compose.foundation.layout.height
import androidx.compose.material3.TimePicker
import dev.aetheria.alerts.Hazard
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.rememberTimePickerState
import dev.aetheria.alerts.Severity
import androidx.compose.foundation.layout.size
import androidx.compose.material3.toShape
import dev.aetheria.alerts.Warning
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import dev.aetheria.alerts.dayTime
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import dev.aetheria.ui.Fmt
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Modifier
import dev.aetheria.ui.components.LocalCardRounding
import dev.aetheria.ui.components.continuousCardShape
import dev.aetheria.ui.components.glassOr
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.Air
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.rounded.Cyclone
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material.icons.rounded.Tornado
import java.time.LocalTime
import androidx.compose.material.icons.rounded.Landslide
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import java.util.Locale

/** Icon for each alert type on the Alerts screen and in history. */
val AlertType.icon: ImageVector
    get() = when (this) {
        AlertType.ISS -> Icons.Rounded.SatelliteAlt
        AlertType.METEOR -> Icons.Rounded.AutoAwesome
        AlertType.ECLIPSE -> Icons.Rounded.Contrast
        AlertType.AURORA -> Icons.Rounded.Nightlight
        AlertType.MILKYWAY -> Icons.Rounded.NightsStay
        AlertType.STARGAZING -> Icons.Rounded.Visibility
        AlertType.DEW -> Icons.Rounded.WaterDrop
    }

/** A distinct expressive shape per alert type, used for its badge. */
val AlertType.shape: RoundedPolygon
    get() = when (this) {
        AlertType.ISS -> MaterialShapes.Cookie9Sided
        AlertType.METEOR -> MaterialShapes.Cookie7Sided
        AlertType.ECLIPSE -> MaterialShapes.Clover4Leaf
        AlertType.AURORA -> MaterialShapes.Sunny
        AlertType.MILKYWAY -> MaterialShapes.Gem
        AlertType.STARGAZING -> MaterialShapes.Cookie6Sided
        AlertType.DEW -> MaterialShapes.Flower
    }

/** Expressive Material icons for warning hazards (no emojis). */
private val HAZARD_ICONS: Map<Hazard, ImageVector> = mapOf(
    Hazard.THUNDERSTORM to Icons.Rounded.Thunderstorm,
    Hazard.WIND to Icons.Rounded.Air,
    Hazard.RAIN to Icons.Rounded.Umbrella,
    Hazard.FLOOD to Icons.Rounded.Flood,
    Hazard.SNOW_ICE to Icons.Rounded.AcUnit,
    Hazard.FOG to Icons.Rounded.Dehaze,
    Hazard.HEAT to Icons.Rounded.Thermostat,
    Hazard.COLD to Icons.Rounded.SevereCold,
    Hazard.COASTAL to Icons.Rounded.Waves,
    Hazard.FIRE to Icons.Rounded.LocalFireDepartment,
    Hazard.AVALANCHE to Icons.Rounded.Landslide,
    Hazard.TORNADO to Icons.Rounded.Tornado,
    Hazard.HURRICANE to Icons.Rounded.Cyclone,
    Hazard.DUST to Icons.Rounded.Grain,
    Hazard.WEATHER to Icons.Rounded.Warning,
)

val Hazard.icon: ImageVector get() = HAZARD_ICONS.getValue(this)

fun Severity.color(): Color = Color(argb)
fun Severity.onColor(): Color = Color(onArgb)

/** "19:30" or "7:30 PM" for minutes after midnight. */
fun timeLabel(minutes: Int, use24h: Boolean): String {
    val time = LocalTime.of(minutes / 60 % 24, minutes % 60)
    val pattern = if (use24h) "HH:mm" else "h:mm a"
    return time.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}

// Time picker in a dialog.
@Composable
fun TimeDialog(
    initial: Int,
    use24h: Boolean,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val state = rememberTimePickerState(initial / 60, initial % 60, use24h)
    TimePickerDialog(state, onDismiss, onPick)
}

// ---- Notification permission helpers

fun notificationsGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Returns a launcher that asks for the notification permission; when the user refuses,
 * opens the system notification settings instead. The result callback also fires when
 * permission is already granted.
 */
@Composable
fun rememberNotificationPermission(onResult: (Boolean) -> Unit = {}): () -> Unit {
    val ctx = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onResult(it)
        if (!it) openNotificationSettings(ctx)
    }
    return { requestNotificationPermission(ctx, permissionLauncher, onResult) }
}

/** Asks for the notification permission, or opens settings when it was refused. */
private fun requestNotificationPermission(
    context: Context,
    launcher: ManagedActivityResultLauncher<String, Boolean>,
    onResult: (Boolean) -> Unit,
) = when {
    Build.VERSION.SDK_INT >= 33 && !notificationsGranted(context) ->
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)

    !NotificationManagerCompat.from(context).areNotificationsEnabled() ->
        openNotificationSettings(context)

    else -> onResult(true)
}

/** Opens the system notification settings for this app. */
fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null))
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Opens the system screen for the exact-alarm permission. */
fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < 31) return
    val intent = Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        .setData(Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/** A coloured card for one official warning (blue / yellow / amber / red). */
@Composable
fun WarningCard(
    w: Warning,
    fmt: Fmt?,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val bg = w.severity.color()
    val fg = w.severity.onColor()
    val body: @Composable () -> Unit = {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            WarningCardHeader(w, fg)
            WarningCardWindow(w, fmt, fg)
            if (w.headline.isNotBlank() && w.headline != w.title) {
                Spacer(Modifier.height(6.dp))
                Text(
                    w.headline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = fg,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                )
            }
            if (expanded) WarningCardExpanded(w, fg)
        }
    }
    val shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp)
    WarningSurface(onClick, modifier, shape, bg, fg, body)
}

/** The warning card surface: clickable when an action is provided. */
@Composable
private fun WarningSurface(
    onClick: (() -> Unit)?,
    modifier: Modifier,
    shape: androidx.compose.ui.graphics.Shape,
    bg: Color,
    fg: Color,
    body: @Composable () -> Unit,
) =
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.touchPhysics(), shape = shape, color = bg, contentColor = fg, content = body)
    } else {
        Surface(modifier = modifier, shape = shape, color = bg, contentColor = fg, content = body)
    }

@Composable
private fun WarningCardHeader(w: Warning, fg: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Surface(
                Modifier.size(44.dp),
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = fg.copy(alpha = 0.16f),
            ) {}
            Icon(w.hazard.icon, null, Modifier.size(24.dp), tint = fg)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.al_warning_card_label, w.severity.colorName, w.hazard.label),
                style = MaterialTheme.typography.labelLarge,
                color = fg.copy(alpha = 0.85f),
            )
            WarningTitle(w.title, fg)
        }
    } // icon on the left, title on the right
}

/** The warning title, emphasised. */
@Composable
private fun WarningTitle(title: String, fg: Color) = Text(
    title,
    style = MaterialTheme.typography.titleMediumEmphasized,
    color = fg,
    fontWeight = FontWeight.SemiBold,
)

@Composable
private fun WarningCardWindow(w: Warning, fmt: Fmt?, fg: Color) {
    if (fmt == null) return
    val now = System.currentTimeMillis() / 1000
    val window = when {
        w.onset > now && w.expires > 0 ->
            stringResource(R.string.al_warning_from_until, fmt.dayTime(w.onset), fmt.dayTime(w.expires))

        w.expires > 0 -> stringResource(R.string.al_warning_until, fmt.dayTime(w.expires))
        else -> ""
    }
    if (window.isBlank()) return
    Spacer(Modifier.height(8.dp))
    Text(window, style = MaterialTheme.typography.bodyMedium, color = fg)
}

/** The time picker dialog itself, with confirm and dismiss buttons. */
@Composable
private fun TimePickerDialog(state: TimePickerState, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onPick(state.hour * 60 + state.minute) }, modifier = Modifier.touchPhysics()) {
                Text(stringResource(R.string.al_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.al_cancel)) }
        },
        text = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) }
        },
        containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp),
    ) // AlertDialog
}

/** The extra sections shown when a warning card is expanded. */
@Composable
private fun WarningCardExpanded(w: Warning, fg: Color) {
    if (w.description.isNotBlank()) {
        Spacer(Modifier.height(10.dp))
        Text(w.description, style = MaterialTheme.typography.bodyMedium, color = fg)
    }
    if (w.instruction.isNotBlank()) {
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.al_warning_what_to_do),
            style = MaterialTheme.typography.titleSmall,
            color = fg,
        )
        Text(w.instruction, style = MaterialTheme.typography.bodyMedium, color = fg)
    }
    Spacer(Modifier.height(10.dp))
    WarningCardSource(w, fg)
}

/** Who issued the warning and through which feed. */
@Composable
private fun WarningCardSource(w: Warning, fg: Color) {
    Text(
        stringResource(R.string.al_warning_issued_by_via, w.sender, w.source),
        style = MaterialTheme.typography.labelMedium,
        color = fg.copy(alpha = 0.8f),
    )
}
