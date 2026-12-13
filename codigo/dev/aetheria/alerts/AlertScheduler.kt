package dev.aetheria.alerts
import dev.aetheria.data.safeLong

import android.app.AlarmManager
import dev.aetheria.R
import android.app.PendingIntent
import androidx.work.OneTimeWorkRequestBuilder
import android.content.BroadcastReceiver
import androidx.work.OutOfQuotaPolicy
import android.content.Context
import androidx.work.PeriodicWorkRequestBuilder
import android.content.Intent
import androidx.work.WorkManager
import android.os.Build
import androidx.work.WorkerParameters
import androidx.core.app.NotificationCompat
import androidx.work.workDataOf
import java.time.LocalDate
import androidx.work.CoroutineWorker
import java.time.LocalDateTime
import androidx.work.ExistingPeriodicWorkPolicy
import java.time.ZoneId
import androidx.work.ExistingWorkPolicy
import java.util.concurrent.TimeUnit
import androidx.work.ForegroundInfo

/** Keeps background work in line with the alert settings:
 *  - one periodic job (every 30 min) for the watch alerts (satellite passes, aurora, dew);
 *  - one alarm per daily alert at its exact time (when the system allows exact
 *    alarms; within a 10-minute window otherwise).
 */
object AlertScheduler {
    private const val WATCH = "alerts-watch" // unique name of the periodic watch job

    /** Broadcast action for a daily alert alarm; [EXTRA_TYPE] carries the [AlertType] name. */
    const val ACTION_DAILY = "dev.aetheria.action.DAILY_ALERT"
    const val EXTRA_TYPE = "type"

    /** When the daily alarm fired (epoch ms), so a worker that only runs
     *  hours later can tell it is too late to say "tonight". */
    const val EXTRA_AT = "at"
    internal const val DAILY_MAX_LATE_MS = 4 * 3600_000L

    // Sem constraint de rede, de propósito: com CONNECTED, um alarme das
    // 18h sem rede só corria quando a rede voltasse — de madrugada, a
    // dizer "esta noite" sobre a noite já passada — e o watch saltava
    // verificações que a cache responde (previsão guardada, TLE
    // guardado/bundled, Kp com guarda de frescura). Sem rede, cada
    // verificação usa a cache ou desiste; o diário tardio é descartado
    // no worker (DAILY_MAX_LATE_MS).

    /** Watch period in minutes, and the key remembering which period is currently enqueued. */
    private const val WATCH_MINUTES = 30L
    private const val WATCH_PERIOD_KEY = "watch_period"

    /** Run one daily alert through WorkManager (expedited when the quota allows). */
    fun runDailyNow(context: Context, type: AlertType) {
        enqueueDaily(WorkManager.getInstance(context), type)
    }

    /** Enqueues one daily alert run, replacing any pending one. */
    private fun enqueueDaily(work: WorkManager, type: AlertType) =
        work.enqueueUniqueWork("daily-${type.name}", ExistingWorkPolicy.REPLACE, dailyRequest(type))

    /** The one-shot request that runs one daily alert, expedited when the quota allows. */
    private fun dailyRequest(type: AlertType) =
        OneTimeWorkRequestBuilder<DailyAlertWorker>()
            .setInputData(workDataOf(EXTRA_TYPE to type.name, EXTRA_AT to System.currentTimeMillis()))
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

    /** Reconcile all background work with the current settings. Call after any change. */
    fun sync(context: Context) {
        val app = context.applicationContext
        // DX (2026-12-10): a poda dos marcadores de envio vivia só no
        // runWatch, que nem corre quando só há alertas diários — os
        // marcadores cresciam para sempre. Podar aqui cobre todos os casos.
        AlertPrefs.get(app).prune()
        // DX (2026-12-10): desativar um alerta deixava a notificação dele
        // na barra para sempre — nada nunca a cancelava.
        AlertEngine.cancelDisabledNotes(app)
        reconcileWatch(app)
        reconcileDaily(app)
    }

    /** Starts or cancels the periodic watch job, depending on the settings. */
    private fun reconcileWatch(app: Context) {
        Notifier.ensureChannels(app)
        val configs = AlertPrefs.get(app).configs.value
        val watchNeeded = configs.any { (type, config) -> config.enabled && type.trigger == Trigger.WATCH }
        val work = WorkManager.getInstance(app)
        if (watchNeeded) enqueueWatch(work, app) else work.cancelUniqueWork(WATCH)
    }

    /** (Re)schedules or cancels one alarm per daily alert. */
    private fun reconcileDaily(app: Context): List<AlertType> =
        AlertType.entries.filter { it.trigger == Trigger.DAILY }.onEach { type ->
            val config = AlertPrefs.get(app).configs.value.getValue(type)
            if (config.enabled) scheduleDaily(app, type, config.time) else cancelDaily(app, type)
        }

    private fun enqueueWatch(work: WorkManager, app: Context) {
        val prefs = app.getSharedPreferences("alerts", Context.MODE_PRIVATE)
        // Re-enqueue only when the period/spec changed; otherwise keep the
        // existing job untouched. O +1 é a versão da spec: jobs antigos
        // tinham constraint de rede e, com KEEP, ficariam com ela para
        // sempre — a primeira sync depois desta mudança faz UPDATE uma vez.
        val spec = WATCH_MINUTES * 10 + 1
        val policy = if (prefs.safeLong(WATCH_PERIOD_KEY, 0L) == spec) {
            ExistingPeriodicWorkPolicy.KEEP
        } else {
            ExistingPeriodicWorkPolicy.UPDATE
        }
        prefs.edit().putLong(WATCH_PERIOD_KEY, spec).apply()
        val request = PeriodicWorkRequestBuilder<AlertWatchWorker>(WATCH_MINUTES, TimeUnit.MINUTES)
            .build()
        work.enqueueUniquePeriodicWork(WATCH, policy, request)
    }

    /** Run the watcher right now — after enabling an alert or opening the app. */
    fun runWatchNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<AlertWatchWorker>()
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("$WATCH-now", ExistingWorkPolicy.REPLACE, request)
    }

    /** True when the app may schedule exact alarms (always true below Android 12). */
    fun canExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun dailyPendingIntent(context: Context, type: AlertType): PendingIntent {
        val intent = Intent(context, AlertReceiver::class.java)
            .setAction(ACTION_DAILY)
            .putExtra(EXTRA_TYPE, type.name)
        val pending = PendingIntent.getBroadcast(
            context,
            1000 + type.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return pending
    }

    /** Next occurrence of a minutes-after-midnight time. A time today that
     * has already passed rolls to tomorrow; a time still ahead today stays
     * today, even seconds ahead. The old 30-second guard pushed a same-day
     * alarm to tomorrow whenever anything re-armed it (app open, boot,
     * timezone change, settings save) in the 30 s before it fired — the
     * previously armed alarm was replaced, silently cancelling that day's
     * alert. */
    fun nextTrigger(minutes: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        // Clamped here too, not only on read: atTime(24, …) /
        // atTime(-1, …) throws, and a config built in memory (test
        // button, future caller) must not crash the scheduler.
        val clamped = minutes.coerceIn(0, 1439)
        val now = LocalDateTime.now(zone)
        var at = LocalDate.now(zone).atTime(clamped / 60, clamped % 60)
        if (!at.isAfter(now)) at = at.plusDays(1)
        return at.atZone(zone).toInstant().toEpochMilli()
    }

    /** (Re)schedules the daily alarm for [type] at [minutes] after midnight. */
    fun scheduleDaily(context: Context, type: AlertType, minutes: Int) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val at = nextTrigger(minutes)
        val pending = dailyPendingIntent(context, type)
        arm(alarms, at, pending, canExact(context))
    }

    /** Arms one alarm, exact when allowed, otherwise within a 10-minute window. */
    private fun arm(alarms: AlarmManager, at: Long, pending: PendingIntent, exact: Boolean) = runCatching {
        if (exact) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        else alarms.setWindow(AlarmManager.RTC_WAKEUP, at, 10 * 60_000L, pending)
    }

    /** Cancels the daily alarm for [type]. */
    fun cancelDaily(context: Context, type: AlertType) {
        context.getSystemService(AlarmManager::class.java).cancel(dailyPendingIntent(context, type))
    }
}

/** Alarm fired, device rebooted, clock changed, or app updated: re-sync, or run a daily alert. */
class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AlertScheduler.ACTION_DAILY) runDailyAlert(context, intent)
        else AlertScheduler.sync(context)
    }

    /** Runs one daily alert from its alarm, then re-arms it for tomorrow. */
    private fun runDailyAlert(context: Context, intent: Intent) {
        val type = AlertType.entries.firstOrNull {
            it.name == intent.getStringExtra(AlertScheduler.EXTRA_TYPE)
        } ?: return
        val config = AlertPrefs.get(context).config(type)
        if (!config.enabled) return
        AlertScheduler.runDailyNow(context, type)
        rearmDaily(context, type, config.time)
    }

    /** Re-arms tomorrow's alarm for a daily alert that just fired. */
    private fun rearmDaily(context: Context, type: AlertType, minutes: Int) =
        AlertScheduler.scheduleDaily(context, type, minutes)
}

/** Foreground notification for the daily astronomy worker, shown only on Android < 12. */
private fun dailyWorkerForegroundInfo(context: Context): ForegroundInfo {
    Notifier.ensureChannels(context)
    // The foreground notification for the daily astronomy worker. It used to live on the
    // removed ONGOING ("status bar weather") channel; DAILY is the astronomy channel for
    // the daily alerts this worker delivers.
    val notification = NotificationCompat.Builder(context, Channel.DAILY.id)
        .setContentTitle(context.getString(R.string.al_checking_weather))
        .setSmallIcon(R.drawable.ic_stat_cloud)
        .setPriority(NotificationCompat.PRIORITY_MIN)
        .setSilent(true)
        .build()
    return ForegroundInfo(42, notification)
}

/** The periodic watcher: satellite passes, aurora, dew — every 30 minutes. */
class AlertWatchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runWatch()
        notifyHooks()
        return Result.success()
    }

    private suspend fun runWatch() = AlertEngine.runWatch(applicationContext)

    /** Lets other background tasks run with the watcher; never fails the work. */
    private suspend fun notifyHooks() =
        runCatching { BackgroundHooks.afterWatch(applicationContext) }
}

/** One daily alert, fired by its alarm. */
class DailyAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun getForegroundInfo(): ForegroundInfo = dailyWorkerForegroundInfo(applicationContext)

    override suspend fun doWork(): Result {
        val type = AlertType.entries.firstOrNull {
            it.name == inputData.getString(AlertScheduler.EXTRA_TYPE)
        } ?: return Result.failure()
        // Tarde demais: o conteúdo fala de "hoje/esta noite" da hora do
        // alarme. Um worker retido horas (Doze, retries sem rede) não
        // deve entregar isso fora de horas — o alarme de amanhã trata.
        val firedAt = inputData.getLong(AlertScheduler.EXTRA_AT, 0L)
        if (firedAt > 0L && System.currentTimeMillis() - firedAt > AlertScheduler.DAILY_MAX_LATE_MS) {
            return Result.success()
        }
        val notified = runCatching { AlertEngine.runDaily(applicationContext, type) }.getOrNull()
        // null = the forecast couldn't be loaded (network still waking up?): retry a couple of times.
        return outcome(notified)
    }

    /** Success, unless the forecast failed to load and retries remain. */
    private fun outcome(notified: Boolean?): Result =
        if (notified == null && runAttemptCount < 2) Result.retry() else Result.success()
}

/** Extension point for other background tasks that should run with the watcher. */
object BackgroundHooks {
    var afterWatch: suspend (Context) -> Unit = { _ -> }

    /** Called after the app or a background job loaded a fresh forecast for the selected place. */
    var afterRefresh: suspend (Context, dev.aetheria.data.Settings, dev.aetheria.data.Forecast) -> Unit = { _, _, _ -> }
}
