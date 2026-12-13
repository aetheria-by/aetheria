package dev.aetheria.alerts

import android.Manifest
import android.content.pm.PackageManager
import android.app.Notification
import android.app.NotificationChannel
import android.os.Build
import dev.aetheria.MainActivity
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import dev.aetheria.R
import android.app.PendingIntent
import androidx.core.app.NotificationManagerCompat
import android.content.Context
import androidx.core.content.ContextCompat
import android.content.Intent
import java.time.LocalTime

/**
 * A notification ready to be shown. [key] is stable: re-posting with the same
 * key replaces the notification instead of adding another one.
 */
data class Note(
    val type: AlertType,
    /** Re-posting with the same key replaces the notification. */
    val key: String,
    val title: String,
    /** Short body shown collapsed. */
    val text: String,
    /** Expanded text shown when the notification is pulled open. */
    val bigText: String? = null,
    /** Where tapping goes: "alerts", "metric:PRECIP", "day:1"… */
    val open: String? = null,
    val placeKey: String? = null,
    /** Shown under the title when non-blank. */
    val placeName: String = "",
    val icon: Int = R.drawable.ic_stat_bell,
    /** Accent colour, or null for the default. */
    val color: Int? = null,
    /** Severe things may break through quiet hours. */
    val urgent: Boolean = false,
    /** (Label, destination) action buttons. */
    val actions: List<Pair<String, String>> = emptyList(),
    val log: Boolean = true, // false for previews that must not enter the in-app history
)

/** Posts [Note]s as system notifications and owns the app's channels. */
object Notifier {
    const val EXTRA_OPEN = "dev.aetheria.OPEN"
    const val EXTRA_PLACE = "dev.aetheria.NOTIFY_PLACE"

    /** (Re)create the channels the app uses and remove the ones it no longer uses. */
    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        for (channel in Channel.entries) {
            val created = NotificationChannel(channel.id, channel.title, channel.importance)
            created.description = channel.description
            manager.createNotificationChannel(created)
        }
        // Channels removed in 13.8.14 (non-astronomy). A channel created on the device stays
        // in the system notification settings even after the app stops creating it, so delete
        // them here — that also dismisses any notification still posted to them. No alert
        // type ever posted to these channels, so there is nothing else to cancel.
        for (removedId in Channel.REMOVED_CHANNEL_IDS) manager.deleteNotificationChannel(removedId)
    }

    /** True when the app is allowed to post notifications at all. */
    fun permitted(context: Context): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** True when the clock is inside the user's quiet hours (which wrap past midnight). */
    private fun isQuietNow(prefs: AlertPrefs): Boolean {
        if (!prefs.quietHours) return false
        val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
        val start = prefs.quietStart
        val end = prefs.quietEnd
        // Início == fim com o silêncio ligado é o dia todo: antes era uma
        // janela vazia e o silêncio nunca se aplicava.
        if (start == end) return true
        return if (start < end) nowMinutes in start until end else nowMinutes >= start || nowMinutes < end
    }

    /** The intent a tap (or an action button) opens: MainActivity, deep-linked. */
    fun openIntent(context: Context, open: String?, placeKey: String?, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_OPEN, open)
        if (placeKey != null) intent.putExtra(EXTRA_PLACE, placeKey)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Stable notification id for a key: positive, and above 0x100 so it never collides with the worker's id. */
    private fun notificationId(key: String): Int = key.hashCode() and 0x7FFFFFFF or 0x100

    private fun buildNotification(context: Context, note: Note): Notification {
        ensureChannels(context)
        val id = notificationId(note.key)
        val silent = isQuietNow(AlertPrefs.get(context)) && !note.urgent
        val expanded = NotificationCompat.BigTextStyle().bigText(note.bigText ?: note.text)
        val builder = NotificationCompat.Builder(context, note.type.channel.id)
            .setContentTitle(note.title)
            .setContentText(note.text)
            .setSmallIcon(note.icon)
            .setStyle(expanded)
            .setContentIntent(openIntent(context, note.open, note.placeKey, id))
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(silent)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
        if (note.placeName.isNotBlank()) builder.setSubText(note.placeName)
        if (note.color != null) builder.setColor(note.color)
        if (note.urgent) builder.setPriority(NotificationCompat.PRIORITY_HIGH)
        note.actions.forEachIndexed { index, (label, destination) ->
            builder.addAction(0, label, openIntent(context, destination, note.placeKey, id + index + 1))
        }
        return builder.build()
    }

    /**
     * Shows [note], unless notifications are not allowed on this device.
     * Returns true only when the notification was actually posted — false
     * when it was discarded (no permission) or the post itself failed, so
     * callers must not record the alert as sent on a false return.
     */
    fun post(context: Context, note: Note): Boolean {
        if (!permitted(context)) return false
        val notification = buildNotification(context, note)
        val delivered = runCatching {
            NotificationManagerCompat.from(context).notify(note.key, notificationId(note.key), notification)
        }.isSuccess
        if (delivered) logIfNeeded(context, note)
        return delivered
    }

    /** Appends [note] to the in-app history, unless it is a preview. */
    private fun logIfNeeded(context: Context, note: Note) {
        if (!note.log) return
        AlertPrefs.get(context).log(
            AlertLog(System.currentTimeMillis(), note.type, note.title, note.text, note.placeName),
        )
    }

    fun cancel(context: Context, key: String) =
        NotificationManagerCompat.from(context).cancel(key, notificationId(key))
}
