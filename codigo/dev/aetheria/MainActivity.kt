package dev.aetheria
import dev.aetheria.data.safeLong

import android.content.Intent
import androidx.lifecycle.lifecycleScope
import android.os.Build
import dev.aetheria.alerts.AlertScheduler
import android.os.Bundle
import dev.aetheria.alerts.Notifier
import androidx.activity.ComponentActivity
import dev.aetheria.ui.WeatherApp
import androidx.activity.compose.setContent
import dev.aetheria.ui.WeatherViewModel
import androidx.activity.enableEdgeToEdge
import dev.aetheria.widget.WidgetLinks
import androidx.activity.viewModels
import dev.aetheria.widget.widgetReceivers
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.launch

/** Shared-prefs key recording which app version published the widget picker previews. */
private const val PREVIEWS_KEY = "widget_previews_v3"

/** Saved-state key: identity of the deep-link intent already routed (see MainActivity). */
private const val ROUTED_INTENT_KEY = "routed_deep_link"

class MainActivity : ComponentActivity() {
    private val vm by viewModels<WeatherViewModel>()

    /**
     * Identity (relevant extras) of the last deep link routed. Saved
     * across recreation so a rotation — or a process-death restore
     * from Recents with the ORIGINAL intent — does not route it
     * again, while a NEW deep link delivered to a recreated activity
     * (process death + widget/notification tap, savedInstanceState
     * non-null) still routes: the old `savedInstanceState == null`
     * gate dropped exactly that tap.
     */
    private var routedIntentKey: String? = null

    override fun onNewIntent(intent: Intent) {
        // Widget and notification taps re-enter through the same router as a cold launch.
        super.onNewIntent(intent)
        // Keep getIntent() current: without setIntent, a later
        // recreation saw the stale launch intent instead of this tap.
        setIntent(intent)
        // A fresh tap always routes, even with the same extras as
        // the previous one.
        routeIntent(intent, force = true)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(ROUTED_INTENT_KEY, routedIntentKey)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        routedIntentKey = savedInstanceState?.getString(ROUTED_INTENT_KEY)
        routeIntent(intent)
        setContent { WeatherApp(vm) }
        publishWidgetPreviews()
        // Reconciling alarms/workers reads prefs and touches WorkManager;
        // none of it is needed for the first frame, so it runs off the
        // main thread instead of delaying cold start.
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            AlertScheduler.sync(this@MainActivity)
            dev.aetheria.alerts.EventReminderWorker.schedule(this@MainActivity)
            // Migra a spec do worker de widgets (constraint de rede
            // antiga) e re-arma se tiver sido cancelado sem widgets.
            if (dev.aetheria.widget.WidgetUpdater.hasWidgets(this@MainActivity)) {
                dev.aetheria.widget.WidgetRefreshWorker.schedule(this@MainActivity)
            }
        }
    }

    /**
     * Deep links into the app, in priority order: a notification tap,
     * then a widget tap. Anything else is a plain launch.
     */
    private fun routeIntent(intent: Intent?, force: Boolean = false) {
        if (intent == null) return
        val key = deepLinkKey(intent) ?: return
        if (!force && key == routedIntentKey) return
        routedIntentKey = key
        if (!openFromNotification(intent)) openFromWidget(intent)
        // Consume the extras: a recreation in this process (rotation)
        // must not re-route the same tap. The saved routedIntentKey
        // covers the process-death restore, where the system
        // redelivers the original intent with its extras intact.
        intent.removeExtra(Notifier.EXTRA_OPEN)
        intent.removeExtra(Notifier.EXTRA_PLACE)
        intent.removeExtra(WidgetLinks.EXTRA_PLACE)
        intent.removeExtra(WidgetLinks.EXTRA_METRIC)
        intent.removeExtra(WidgetLinks.EXTRA_DAY)
    }

    /** Identity of a deep-link intent from its routing extras, or null for a plain launch. */
    private fun deepLinkKey(intent: Intent): String? {
        val open = intent.getStringExtra(Notifier.EXTRA_OPEN)
        val notifyPlace = intent.getStringExtra(Notifier.EXTRA_PLACE)
        val widgetPlace = intent.getStringExtra(WidgetLinks.EXTRA_PLACE)
        if (open == null && notifyPlace == null && widgetPlace == null) return null
        return listOf(
            intent.dataString.orEmpty(),
            open.orEmpty(),
            notifyPlace.orEmpty(),
            widgetPlace.orEmpty(),
            intent.getStringExtra(WidgetLinks.EXTRA_METRIC).orEmpty(),
            intent.getIntExtra(WidgetLinks.EXTRA_DAY, -1).toString(),
        ).joinToString("|")
    }

    /** A notification tap carries the screen to open and optionally a place key. */
    private fun openFromNotification(intent: Intent): Boolean {
        if (!intent.hasExtra(Notifier.EXTRA_OPEN) && !intent.hasExtra(Notifier.EXTRA_PLACE)) return false
        vm.openFromNotification(
            intent.getStringExtra(Notifier.EXTRA_OPEN),
            intent.getStringExtra(Notifier.EXTRA_PLACE),
        )
        return true
    }

    /** A widget tap carries a place key, optionally a metric and a day index. */
    private fun openFromWidget(intent: Intent) {
        val place = intent.getStringExtra(WidgetLinks.EXTRA_PLACE) ?: return
        val metric = intent.getStringExtra(WidgetLinks.EXTRA_METRIC)
        val day = intent.getIntExtra(WidgetLinks.EXTRA_DAY, -1)
        vm.openFromWidget(place, metric, day)
    }

    /** On Android 15+ the widget picker shows live-rendered previews; publish them once per app version. */
    private fun publishWidgetPreviews() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val prefs = getSharedPreferences("weather", MODE_PRIVATE)
        val version = BuildConfig.VERSION_CODE.toLong()
        // Bump the key when widget designs change so the picker gets fresh previews.
        if (prefs.safeLong(PREVIEWS_KEY, 0) == version) return
        lifecycleScope.launch {
            val manager = GlanceAppWidgetManager(this@MainActivity)
            if (publishAllPreviews(manager)) prefs.edit().putLong(PREVIEWS_KEY, version).apply()
        }
    }

    /** Publishes picker previews for every widget receiver; true when all of them succeeded. */
    private suspend fun publishAllPreviews(manager: GlanceAppWidgetManager): Boolean =
        widgetReceivers.all { receiver ->
            runCatching {
                manager.setWidgetPreviews(receiver) == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
            }.getOrDefault(false)
        }
}
