package dev.vis.weather.alerts

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import dev.vis.weather.L
import dev.vis.weather.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** How an alert is triggered. */
enum class Trigger {
    /** Checked by the periodic background job (every 15–30 min). */
    WATCH,
    /** Fires once a day at [AlertConfig.time]. */
    DAILY,
    /** Not a notification event: a persistent notification refreshed in the background. */
    PERSISTENT,
}

enum class AlertGroup(@StringRes private val titleRes: Int) {
    EVENTS(R.string.a4alr_group_events_title),
    TONIGHT(R.string.a4alr_group_tonight_title);

    val title: String get() = L.s(titleRes)
}

/** Everything the app can notify about. Order = order on the Alerts screen. Astronomy only. */
enum class AlertType(
    @StringRes private val titleRes: Int,
    @StringRes private val subtitleRes: Int,
    @StringRes private val descriptionRes: Int,
    val trigger: Trigger,
    val group: AlertGroup,
    val channel: Channel,
    val defaultTime: Int = 7 * 60,
) {
    ISS(
        R.string.a4alr_type_iss_title, R.string.a4alr_type_iss_subtitle, R.string.a4alr_type_iss_desc,
        Trigger.WATCH, AlertGroup.EVENTS, Channel.ALERTS,
    ),
    METEOR(
        R.string.al_type_meteor_title, R.string.al_type_meteor_subtitle, R.string.al_type_meteor_desc,
        Trigger.DAILY, AlertGroup.EVENTS, Channel.DAILY, defaultTime = 19 * 60,
    ),
    ECLIPSE(
        R.string.a4alr_type_eclipse_title, R.string.a4alr_type_eclipse_subtitle, R.string.a4alr_type_eclipse_desc,
        Trigger.DAILY, AlertGroup.EVENTS, Channel.DAILY, defaultTime = 9 * 60,
    ),
    AURORA(
        R.string.al_type_aurora_title, R.string.al_type_aurora_subtitle, R.string.al_type_aurora_desc,
        Trigger.WATCH, AlertGroup.EVENTS, Channel.ALERTS,
    ),
    MILKYWAY(
        R.string.a4alr_type_mw_title, R.string.a4alr_type_mw_subtitle, R.string.a4alr_type_mw_desc,
        Trigger.DAILY, AlertGroup.TONIGHT, Channel.DAILY, defaultTime = 18 * 60,
    ),
    STARGAZING(
        R.string.a4alr_type_star_title, R.string.a4alr_type_star_subtitle, R.string.a4alr_type_star_desc,
        Trigger.DAILY, AlertGroup.TONIGHT, Channel.DAILY, defaultTime = 18 * 60,
    ),
    DEW(
        R.string.a3feat_al_type_dew_title, R.string.a3feat_al_type_dew_subtitle, R.string.a3feat_al_type_dew_desc,
        Trigger.WATCH, AlertGroup.TONIGHT, Channel.ALERTS,
    ),
    ;

    val title: String get() = L.s(titleRes)
    val subtitle: String get() = L.s(subtitleRes)
    val description: String get() = L.s(descriptionRes)
}

/** Notification channels (user can fine-tune sound/vibration per channel in system settings).
 * WARNINGS, NOWCAST, REMINDERS, FRIENDS and ONGOING have no alert type left; they stay
 * because Notifier.kt still references them — clean up together with Notifier. */
enum class Channel(val id: String, @StringRes private val titleRes: Int, @StringRes private val descriptionRes: Int, val importance: Int) {
    WARNINGS("warnings", R.string.al_channel_warnings_title, R.string.al_channel_warnings_desc, 4),
    NOWCAST("nowcast", R.string.al_channel_nowcast_title, R.string.al_channel_nowcast_desc, 4),
    ALERTS("alerts", R.string.a4alr_channel_alerts_title, R.string.a4alr_channel_alerts_desc, 3),
    DAILY("daily", R.string.a4alr_channel_daily_title, R.string.a4alr_channel_daily_desc, 3),
    REMINDERS("reminders", R.string.al_channel_reminders_title, R.string.al_channel_reminders_desc, 3),
    FRIENDS("friends", R.string.al_channel_friends_title, R.string.al_channel_friends_desc, 3),
    ONGOING("ongoing", R.string.al_channel_ongoing_title, R.string.al_channel_ongoing_desc, 2);

    val title: String get() = L.s(titleRes)
    val description: String get() = L.s(descriptionRes)
}

/**
 * Settings for one alert. Not every field applies to every type; see the detail screen for which are shown.
 * Times are minutes after midnight in the device's time zone.
 */
data class AlertConfig(
    val enabled: Boolean = false,
    val time: Int = 7 * 60,
    /** "auto" = the place selected in the app, "current" = device location, or a saved place key. */
    val location: String = "auto",
    /** Type-specific threshold (ISS: minimum max elevation in degrees; DEW: dew-point spread in °C; STARGAZING: minimum score). */
    val threshold: Double = 0.0,
    /** Look-ahead window in hours. */
    val lookahead: Int = 3,
    /** Retained for compatibility with saved configs; no current alert type uses it. */
    val allDay: Boolean = false,
    val endTime: Int = 19 * 60,
    /** Retained for compatibility with saved configs; no current alert type uses it. */
    val level: Int = 1,
    /** Retained for compatibility with saved configs; no current alert type uses it. */
    val flags: Set<String> = emptySet(),
    /** Retained for compatibility with saved configs; no current alert type uses it. */
    val extra: String = "",
) {
    fun toJson(): JSONObject = JSONObject()
        .put("enabled", enabled).put("time", time).put("location", location).put("threshold", threshold)
        .put("lookahead", lookahead).put("allDay", allDay).put("endTime", endTime).put("level", level)
        .put("flags", JSONArray(flags.toList())).put("extra", extra)

    companion object {
        fun fromJson(o: JSONObject, d: AlertConfig) = AlertConfig(
            enabled = o.optBoolean("enabled", d.enabled),
            time = o.optInt("time", d.time),
            location = o.optString("location", d.location),
            threshold = o.optDouble("threshold", d.threshold),
            lookahead = o.optInt("lookahead", d.lookahead),
            allDay = o.optBoolean("allDay", d.allDay),
            endTime = o.optInt("endTime", d.endTime),
            level = o.optInt("level", d.level),
            flags = o.optJSONArray("flags")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: d.flags,
            extra = o.optString("extra", d.extra),
        )

        fun default(type: AlertType): AlertConfig {
            val base = AlertConfig(time = type.defaultTime)
            return when (type) {
                // ISS: minimum elevation of the pass at its highest point, in degrees.
                AlertType.ISS -> base.copy(threshold = 30.0)
                // Stargazing: minimum score (75 = "Excellent").
                AlertType.STARGAZING -> base.copy(threshold = 75.0)
                // Dew-point spread in °C; lookahead in hours of night to watch.
                AlertType.DEW -> base.copy(threshold = 2.5, lookahead = 12)
                else -> base
            }
        }
    }
}

/** A delivered notification, kept for the in-app history. */
data class AlertLog(val time: Long, val type: AlertType, val title: String, val text: String, val place: String)

class AlertPrefs private constructor(context: Context) {
    private val sp = context.getSharedPreferences("alerts", Context.MODE_PRIVATE)

    private val _configs = MutableStateFlow(load())
    val configs: StateFlow<Map<AlertType, AlertConfig>> = _configs.asStateFlow()

    private fun load(): Map<AlertType, AlertConfig> = AlertType.entries.associateWith { t ->
        val d = AlertConfig.default(t)
        sp.getString("cfg_${t.name}", null)?.let { runCatching { AlertConfig.fromJson(JSONObject(it), d) }.getOrNull() } ?: d
    }

    fun config(type: AlertType): AlertConfig = _configs.value.getValue(type)

    fun update(type: AlertType, transform: (AlertConfig) -> AlertConfig) {
        val c = transform(config(type))
        _configs.value = _configs.value + (type to c)
        sp.edit { putString("cfg_${type.name}", c.toJson().toString()) }
    }

    // ---- global options

    var quietHours: Boolean
        get() = sp.getBoolean("quiet", false)
        set(v) = sp.edit { putBoolean("quiet", v) }
    var quietStart: Int
        get() = sp.getInt("quiet_start", 22 * 60)
        set(v) = sp.edit { putInt("quiet_start", v) }
    var quietEnd: Int
        get() = sp.getInt("quiet_end", 7 * 60)
        set(v) = sp.edit { putInt("quiet_end", v) }
    /** Dismissed the "allow exact alarms" banner. */
    var exactBannerDismissed: Boolean
        get() = sp.getBoolean("exact_banner_dismissed", false)
        set(v) = sp.edit { putBoolean("exact_banner_dismissed", v) }

    // ---- delivery state (dedupe + cooldowns)

    fun wasSent(key: String): Boolean = sp.getLong("sent_$key", 0L) > 0
    fun lastSent(key: String): Long = sp.getLong("sent_$key", 0L)
    fun markSent(key: String, time: Long = System.currentTimeMillis()) = sp.edit { putLong("sent_$key", time) }

    fun getString(key: String): String? = sp.getString("st_$key", null)
    fun putString(key: String, value: String?) = sp.edit { putString("st_$key", value) }

    /** Drop dedupe keys older than two weeks so the file doesn't grow forever. */
    fun prune() {
        val cutoff = System.currentTimeMillis() - 14 * 86_400_000L
        val stale = sp.all.filter { (k, v) -> k.startsWith("sent_") && v is Long && v < cutoff }.keys
        if (stale.isNotEmpty()) sp.edit { stale.forEach { remove(it) } }
    }

    // ---- history

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<AlertLog>> = _history.asStateFlow()

    private fun loadHistory(): List<AlertLog> = runCatching {
        val a = JSONArray(sp.getString("history", "[]"))
        (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            val type = AlertType.entries.firstOrNull { it.name == o.getString("type") } ?: return@mapNotNull null
            AlertLog(o.getLong("time"), type, o.getString("title"), o.getString("text"), o.optString("place"))
        }
    }.getOrDefault(emptyList())

    fun log(entry: AlertLog) {
        val list = (listOf(entry) + loadHistory()).take(40)
        _history.value = list
        sp.edit {
            putString("history", JSONArray().apply {
                list.forEach {
                    put(JSONObject().put("time", it.time).put("type", it.type.name).put("title", it.title).put("text", it.text).put("place", it.place))
                }
            }.toString())
        }
    }

    fun clearHistory() {
        _history.value = emptyList()
        sp.edit { remove("history") }
    }

    companion object {
        @Volatile private var instance: AlertPrefs? = null
        fun get(context: Context): AlertPrefs =
            instance ?: synchronized(this) { instance ?: AlertPrefs(context.applicationContext).also { instance = it } }
    }
}
