package dev.aetheria.alerts
import dev.aetheria.data.normalizePlaceKey
import dev.aetheria.data.safeString
import dev.aetheria.data.safeBoolean
import dev.aetheria.data.safeInt
import dev.aetheria.data.safeLong

import android.content.Context
import kotlinx.coroutines.flow.StateFlow
import dev.aetheria.L
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.asStateFlow
import dev.aetheria.R
import androidx.core.content.edit
import org.json.JSONArray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject

/** What makes an alert fire. */
enum class Trigger {
    /** Checked by the periodic background job (every 30 min). */
    WATCH,

    /** Fires once a day at [AlertConfig.time]. */
    DAILY,

    /** Not a notification event: a persistent notification kept fresh in the background. */
    PERSISTENT, // kept fresh by the background job, never posted as an event
}

/** Where an alert type sits on the Alerts screen. */
enum class AlertGroup(@StringRes private val titleRes: Int) {
    EVENTS(R.string.a4alr_group_events_title),
    TONIGHT(R.string.a4alr_group_tonight_title);

    val title get() = L.s(titleRes)
}

// Everything the app can notify about. Declaration order is the order on the Alerts screen.
// Astronomy only.
enum class AlertType(
    @StringRes private val titleRes: Int, // screen title
    @StringRes private val subtitleRes: Int,
    @StringRes private val descriptionRes: Int, // long explanation on the detail screen
    val trigger: Trigger, // WATCH, DAILY or PERSISTENT
    val group: AlertGroup,
    val channel: Channel, // which notification channel it posts to
    val defaultTime: Int = 7 * 60, // minutes after midnight
) {
    ISS(
        titleRes = R.string.a4alr_type_iss_title,
        subtitleRes = R.string.a4alr_type_iss_subtitle,
        descriptionRes = R.string.a4alr_type_iss_desc,
        trigger = Trigger.WATCH,
        group = AlertGroup.EVENTS,
        channel = Channel.ALERTS,
    ),
    METEOR(
        titleRes = R.string.al_type_meteor_title,
        subtitleRes = R.string.al_type_meteor_subtitle,
        descriptionRes = R.string.al_type_meteor_desc,
        trigger = Trigger.DAILY,
        group = AlertGroup.EVENTS,
        channel = Channel.DAILY,
        defaultTime = 19 * 60,
    ),
    ECLIPSE(
        titleRes = R.string.a4alr_type_eclipse_title,
        subtitleRes = R.string.a4alr_type_eclipse_subtitle,
        descriptionRes = R.string.a4alr_type_eclipse_desc,
        trigger = Trigger.DAILY,
        group = AlertGroup.EVENTS,
        channel = Channel.DAILY,
        defaultTime = 9 * 60,
    ),
    AURORA(
        titleRes = R.string.al_type_aurora_title,
        subtitleRes = R.string.al_type_aurora_subtitle,
        descriptionRes = R.string.al_type_aurora_desc,
        trigger = Trigger.WATCH,
        group = AlertGroup.EVENTS,
        channel = Channel.ALERTS,
    ),
    MILKYWAY(
        titleRes = R.string.a4alr_type_mw_title,
        subtitleRes = R.string.a4alr_type_mw_subtitle,
        descriptionRes = R.string.a4alr_type_mw_desc,
        trigger = Trigger.DAILY,
        group = AlertGroup.TONIGHT,
        channel = Channel.DAILY,
        defaultTime = 18 * 60,
    ),
    STARGAZING(
        titleRes = R.string.a4alr_type_star_title,
        subtitleRes = R.string.a4alr_type_star_subtitle,
        descriptionRes = R.string.a4alr_type_star_desc,
        trigger = Trigger.DAILY,
        group = AlertGroup.TONIGHT,
        channel = Channel.DAILY,
        defaultTime = 18 * 60,
    ),
    DEW(
        titleRes = R.string.a3feat_al_type_dew_title,
        subtitleRes = R.string.a3feat_al_type_dew_subtitle,
        descriptionRes = R.string.a3feat_al_type_dew_desc,
        trigger = Trigger.WATCH,
        group = AlertGroup.TONIGHT,
        channel = Channel.ALERTS,
    )
    ;

    // Localised texts, resolved on access so they follow a language change.
    val title get() = L.s(titleRes)
    val subtitle get() = L.s(subtitleRes)
    val description get() = L.s(descriptionRes)
}

// Notification channels (the user can fine-tune sound and vibration per channel in system
// settings). Astronomy only: every alert type posts to ALERTS or DAILY. The non-astronomy
// channels (WARNINGS, NOWCAST, REMINDERS, FRIENDS, ONGOING) were removed in 13.8.14; their
// ids live in [REMOVED_CHANNEL_IDS] so [Notifier] can delete them from devices that already
// created them.
enum class Channel(
    val id: String,
    @StringRes private val titleRes: Int,
    @StringRes private val descriptionRes: Int,
    val importance: Int,
) {
    ALERTS("alerts", R.string.a4alr_channel_alerts_title, R.string.a4alr_channel_alerts_desc, 3),
    DAILY("daily", R.string.a4alr_channel_daily_title, R.string.a4alr_channel_daily_desc, 3);

    companion object {
        /** Ids of the channels removed in 13.8.14 (non-astronomy). Kept so the app can delete
         * them from the device on the next run; see Notifier.ensureChannels. */
        val REMOVED_CHANNEL_IDS = listOf("warnings", "nowcast", "reminders", "friends", "ongoing")
    }

    val title get() = L.s(titleRes)
    val description get() = L.s(descriptionRes)
}

// Settings for one alert. Not every field applies to every type; see the detail
// screen for which ones are shown. Times are minutes after midnight in the device's time zone.
data class AlertConfig(
    /** Whether this alert is on. */
    val enabled: Boolean = false,
    /** Daily fire time, minutes after midnight. */
    val time: Int = 7 * 60,
    /** "auto" = the place selected in the app, "current" = device location, otherwise a saved place key. */
    val location: String = "auto",
    /** Type-specific threshold (ISS: minimum max elevation in degrees; DEW: dew-point spread in °C; STARGAZING: minimum score). */
    val threshold: Double = 0.0,
    /** How far ahead, in hours, the alert looks. */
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
    companion object {
        /**
         * Reads a stored config, falling back field by field to the
         * type's default. Stored numbers are clamped to the ranges
         * the UI can produce: a corrupt/legacy time outside 0..1439
         * crashed AlertScheduler.nextTrigger (LocalTime.of), and a
         * threshold outside its slider range (or NaN) broke the
         * detail screen / silenced the alert forever.
         */
        fun fromJson(o: JSONObject, type: AlertType): AlertConfig {
            val d = default(type)
            val rawThreshold = o.optDouble("threshold", d.threshold)
            return AlertConfig(
                enabled = o.optBoolean("enabled", d.enabled),
                time = o.optInt("time", d.time).coerceIn(0, 1439),
                location = normalizePlaceKey(o.optString("location", d.location)),
                threshold = if (rawThreshold.isFinite()) {
                    rawThreshold.coerceIn(thresholdRange(type))
                } else {
                    d.threshold
                },
                lookahead = o.optInt("lookahead", d.lookahead).coerceIn(3, 24),
                allDay = o.optBoolean("allDay", d.allDay),
                endTime = o.optInt("endTime", d.endTime).coerceIn(0, 1439),
                level = o.optInt("level", d.level),
                flags = readFlags(o, d.flags),
                extra = o.optString("extra", d.extra),
            )
        }

        /** The threshold range the detail screen's slider offers per type (DEW has no slider: a sane spread). */
        private fun thresholdRange(type: AlertType): ClosedFloatingPointRange<Double> = when (type) {
            AlertType.ISS -> 10.0..80.0
            AlertType.STARGAZING -> 35.0..90.0
            AlertType.DEW -> 0.0..10.0
            else -> 0.0..100.0
        }

        /** The stored flag set, or the default when none was stored. */
        private fun readFlags(o: JSONObject, default: Set<String>): Set<String> {
            val flagArray = o.optJSONArray("flags") ?: return default
            return buildSet { for (i in 0 until flagArray.length()) add(flagArray.getString(i)) }
        }

        fun default(type: AlertType): AlertConfig =
            AlertConfig(time = type.defaultTime).let { base ->
                when (type) {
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

    fun toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled)
        put("time", time)
        put("location", location)
        put("threshold", threshold)
        put("lookahead", lookahead)
        put("allDay", allDay)
        put("endTime", endTime)
        put("level", level)
        put("flags", JSONArray(flags.toList()))
        put("extra", extra)
    }

    /** The config as a JSON string, for storage. */
    fun toJsonString(): String = toJson().toString()
}

// A delivered notification, kept for the in-app history.
data class AlertLog(val time: Long, val type: AlertType, val title: String, val text: String, val place: String)

/**
 * Alert settings and delivery state, persisted in the "alerts" shared preferences and exposed
 * as flows so the screens update live.
 */
class AlertPrefs private constructor(context: Context) {
    private val sp = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    // Serializa os read-modify-write (configs, histórico, marcadores):
    // a UI, o watch e os workers diários correm em threads diferentes, e
    // sem isto duas escritas concorrentes liam o mesmo estado e a
    // segunda apagava a primeira (entrada do histórico perdida, limiar
    // revertido). O update{} do flow torna a troca atómica; o lock
    // garante que a persistência segue a mesma ordem.
    private val lock = Any()

    private val _configs = MutableStateFlow(readAllConfigs())
    val configs: StateFlow<Map<AlertType, AlertConfig>> = _configs.asStateFlow()

    private fun readAllConfigs(): Map<AlertType, AlertConfig> =
        AlertType.entries.associateWith { type -> readConfig(type) }

    private fun readConfig(type: AlertType): AlertConfig {
        val defaults = AlertConfig.default(type)
        val raw = sp.safeString("cfg_${type.name}", null) ?: return defaults
        return runCatching { AlertConfig.fromJson(JSONObject(raw), type) }.getOrNull() ?: defaults
    }

    /** The current config for [type]. */
    fun config(type: AlertType): AlertConfig = _configs.value.getValue(type)

    fun update(
        type: AlertType,
        transform: (AlertConfig) -> AlertConfig,
    ) {
        synchronized(lock) {
            var updated: AlertConfig? = null
            var changed = false
            _configs.update { current ->
                val next = transform(current.getValue(type))
                updated = next
                changed = next != current.getValue(type)
                if (changed) current + (type to next) else current
            }
            if (changed) updated?.let { persist(type, it) }
        }
    }

    /**
     * Points every config watching [location] at "auto" instead. Used
     * when the saved place an alert pointed at was removed: the config
     * kept the dead key, the place never resolved, and the alert
     * silently never fired again. Migrating to "auto" (the place
     * selected in the app) keeps the alert alive and visible as such
     * in its detail screen.
     */
    fun migrateLocationToAuto(location: String) {
        for ((type, cfg) in _configs.value) {
            if (cfg.location == location) update(type) { it.copy(location = "auto") }
        }
    }

    /** Stores one alert's config. */
    private fun persist(type: AlertType, config: AlertConfig) {
        sp.edit { putString("cfg_${type.name}", config.toJsonString()) }
    }

    // ---- global options: quiet hours

    /** Silence all alerts during the quiet hours. */
    var quietHours: Boolean
        get() = sp.safeBoolean("quiet", false)
        set(v) {
            sp.edit { putBoolean("quiet", v) }
        }

    var quietStart: Int
        get() = sp.safeInt("quiet_start", 22 * 60).coerceIn(0, 1439)
        set(v) {
            sp.edit { putInt("quiet_start", v) }
        }

    var quietEnd: Int
        get() = sp.safeInt("quiet_end", 7 * 60).coerceIn(0, 1439)
        set(v) {
            sp.edit { putInt("quiet_end", v) }
        }

    /** The "allow exact alarms" banner was dismissed. */
    var exactBannerDismissed: Boolean
        get() = sp.safeBoolean("exact_banner_dismissed", false)
        set(v) {
            sp.edit { putBoolean("exact_banner_dismissed", v) }
        }

    // ---- delivery state: dedupe markers and cooldowns

    fun wasSent(key: String): Boolean = sp.safeLong("sent_$key", 0L) > 0

    fun markSent(key: String, time: Long = System.currentTimeMillis()) =
        synchronized(lock) { sp.edit { putLong("sent_$key", time) } }

    /** Notification keys recorded as sent whose key starts with [prefix],
     * without the "sent_" storage prefix (e.g. "iss:ISS:1796000000").
     * Coordenador (2026-12-10): a frente DX pôs esta função em Prefs.kt,
     * mas os marcadores "sent_" vivem nas prefs do AlertPrefs (wasSent /
     * markSent aqui) — lá nunca resolveria e devolveria sempre vazio. */
    fun sentKeys(prefix: String): List<String> =
        sp.all.keys.filter { it.startsWith("sent_$prefix") }.map { it.removePrefix("sent_") }

    /** Drop dedupe markers older than two weeks; the map would otherwise grow forever. */
    fun prune() {
        synchronized(lock) {
            val cutoff = System.currentTimeMillis() - 14 * 86_400_000L
            val stale = sp.all.entries
                .filter { (key, value) -> key.startsWith("sent_") && value is Long && value < cutoff }
                .map { it.key }
            if (stale.isEmpty()) return
            sp.edit { stale.forEach { remove(it) } }
        }
    }

    // ---- in-app history

    private val _history = MutableStateFlow(readHistory())
    val history: StateFlow<List<AlertLog>> = _history.asStateFlow()

    private fun readHistory(): List<AlertLog> = runCatching {
        val array = JSONArray(sp.safeString("history", "[]"))
        (0 until array.length()).mapNotNull { i -> parseLogEntry(array.getJSONObject(i)) }
    }.getOrDefault(emptyList())

    /** One history entry, or null when its type no longer exists. */
    private fun parseLogEntry(o: JSONObject): AlertLog? {
        val type = AlertType.entries.firstOrNull { it.name == o.getString("type") } ?: return null
        return AlertLog(o.getLong("time"), type, o.getString("title"), o.getString("text"), o.optString("place"))
    }

    private fun writeHistory(list: List<AlertLog>) {
        sp.edit { putString("history", historyJson(list).toString()) }
    }

    /** The history list as a JSON array. */
    private fun historyJson(list: List<AlertLog>): JSONArray =
        JSONArray().apply {
            for (entry in list) {
                put(
                    JSONObject()
                        .put("time", entry.time)
                        .put("type", entry.type.name)
                        .put("title", entry.title)
                        .put("text", entry.text)
                        .put("place", entry.place),
                )
            }
        }

    fun log(entry: AlertLog) {
        synchronized(lock) {
            // Sobre o flow, não sobre o disco: reler o histórico gravado
            // perdia entradas ainda só em memória de outra thread.
            var list: List<AlertLog> = emptyList()
            _history.update { current ->
                (listOf(entry) + current).take(40).also { list = it }
            }
            writeHistory(list)
        }
    }

    /** Drops the whole in-app history. */
    fun clearHistory() {
        synchronized(lock) {
            _history.value = emptyList()
            removeHistory()
        }
    }

    /** Drops the stored history. */
    private fun removeHistory() = sp.edit { remove("history") }

    companion object {
        /** SharedPreferences file holding the alert configs and delivery state. */
        private const val PREFS_FILE = "alerts"

        @Volatile
        private var instance: AlertPrefs? = null

        fun get(context: Context): AlertPrefs {
            instance?.let { return it }
            return synchronized(this) {
                instance ?: create(context)
            }
        }

        /** Builds the singleton from the application context. */
        private fun create(context: Context): AlertPrefs =
            AlertPrefs(context.applicationContext).also { instance = it }
    }
}
