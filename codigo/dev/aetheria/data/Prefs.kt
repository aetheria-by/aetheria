package dev.aetheria.data

import android.content.Context
import kotlinx.coroutines.flow.asStateFlow
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Everything the app remembers, in two shared-preference files:
 * "weather" for settings/places and "weather_cache" for offline forecasts.
 * Preference keys are part of the on-device format and never renamed here,
 * so updates keep the user's settings and cache.
 */

/**
 * Typed preference reads that survive a value stored under the same key
 * with a different type (an older build, a half-finished migration):
 * SharedPreferences getters throw ClassCastException there, which used
 * to crash on launch before any screen could recover. A mismatched
 * value reads as the default, exactly like a missing one, and the next
 * persist overwrites it with the right type.
 */
internal fun SharedPreferences.safeString(key: String, def: String?): String? =
    runCatching { getString(key, def) }.getOrDefault(def)
internal fun SharedPreferences.safeBoolean(key: String, def: Boolean): Boolean =
    runCatching { getBoolean(key, def) }.getOrDefault(def)
internal fun SharedPreferences.safeInt(key: String, def: Int): Int =
    runCatching { getInt(key, def) }.getOrDefault(def)
internal fun SharedPreferences.safeLong(key: String, def: Long): Long =
    runCatching { getLong(key, def) }.getOrDefault(def)
internal fun SharedPreferences.safeFloat(key: String, def: Float): Float =
    runCatching { getFloat(key, def) }.getOrDefault(def)
internal fun SharedPreferences.safeStringSet(key: String, def: Set<String>): Set<String> =
    runCatching { getStringSet(key, def)?.toSet() }.getOrNull() ?: def

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)
    private val cache = context.getSharedPreferences(CACHE_FILE, Context.MODE_PRIVATE)

    // Um só flow por processo: construir Prefs em dezenas de sítios
    // relia ~40 chaves de cada vez, e cada instância tinha o seu flow —
    // uma escrita numa não se via nas outras (telas com settings velhos
    // até serem recriadas). A primeira instância carrega; as seguintes
    // partilham. Lugares/cache continuam a ler o disco a cada acesso.
    private val _settings = sharedSettings { loadSettings() }
    val settings = _settings.asStateFlow()

    private inline fun <reified T : Enum<T>> readEnum(key: String, default: T): T =
        sp.safeString(key, null)?.let { stored -> enumValues<T>().firstOrNull { it.name == stored } } ?: default

    private fun readStringList(key: String): List<String> =
        sp.safeString(key, null)?.split(",")?.filter { it.isNotEmpty() }?.distinct() ?: emptyList()

    private fun loadSettings(): Settings {
        val defaults = Settings()
        // The reading font became a font style: a stored dyslexia font still
        // means DYSLEXIC, anything else falls back to the stored style.
        val fontStyle = when (sp.safeString("reading_font", null)) {
            "OPEN_DYSLEXIC" -> FontStyle.DYSLEXIC
            else -> readEnum("font_style_v2", defaults.fontStyle)
        }
        // "glass_mode" is new; older installs saved the boolean "liquid_glass".
        // A saved FROSTED loads as FROSTED again (real backdrop blur); unknown
        // names fall through to the legacy boolean below, never straight to
        // TRANSLUCENT. The legacy boolean is only consulted while "glass_mode"
        // is absent (or unknown), and it must be told apart from never having
        // been stored at all: on means the translucent variant, off means the
        // solid look, which is STANDARD (Preenchido) in the new selector —
        // not FROSTED. TRANSLUCENT stays the default only for installs that never
        // stored either key. Once any setting is saved, persistSettings writes
        // "glass_mode" and drops "liquid_glass", so this migration runs once.
        val glassMode = (
            sp.safeString("glass_mode", null)?.let { stored ->
                if (stored == GlassMode.FROSTED.name) GlassMode.BLUR
                else GlassMode.entries.firstOrNull { it.name == stored }
            } ?: if (sp.contains("liquid_glass")) {
                if (sp.safeBoolean("liquid_glass", false)) GlassMode.TRANSLUCENT else GlassMode.STANDARD
            } else defaults.glassMode
        )
        // M8 — the removed "Personalizada" source was stored as CUSTOM. It
        // migrates explicitly to MATERIAL_YOU (Plano de fundo), the same
        // destination the generic fallback used to reach by accident; making
        // it explicit keeps the intent visible and stops a future change to
        // the fallback from silently moving these users elsewhere. Any other
        // unknown name also lands on MATERIAL_YOU through readEnum, so the
        // colour source can never be left in an invalid state.
        val colorSource = when (sp.safeString("color_source", null)) {
            "CUSTOM" -> ColorSource.MATERIAL_YOU
            else -> readEnum("color_source", defaults.colorSource)
        }
        // fontEdges/cardStyle have no UI any more, but a value saved
        // while they had one still applied (sharp type / outlined
        // cards) with no way back. One-time reset to the defaults:
        // forced here until the marker is persisted (persistSettings
        // writes it with the forced values), then the stored values
        // are read normally again — so a future UI is not overridden.
        val edgesStyleResetDone = sp.safeBoolean("font_edges_card_style_reset_v1", false)
        val loaded = Settings(
            theme = readEnum("theme", defaults.theme),
            oled = sp.safeBoolean("oled", defaults.oled),
            colorSource = colorSource,
            paletteStyle = readEnum("palette_style", defaults.paletteStyle),
            fontStyle = fontStyle,
            fontEdges = if (edgesStyleResetDone) readEnum("font_edges", defaults.fontEdges) else defaults.fontEdges,
            cardStyle = if (edgesStyleResetDone) readEnum("card_style", defaults.cardStyle) else defaults.cardStyle,
            monoIcons = sp.safeBoolean("mono_icons", defaults.monoIcons),
            backgroundImages = sp.safeBoolean("background_images", defaults.backgroundImages),
            animations = sp.safeBoolean("animations", defaults.animations),
            pauseOnBatterySaver = sp.safeBoolean("pause_battery_saver", defaults.pauseOnBatterySaver),
            haptics = sp.safeBoolean("haptics", defaults.haptics),
            // EB (2026-12-10): "hourly_style" e "daily_days" removidos —
            // sem interface e sem leitura; as chaves antigas são
            // descartadas em persistSettings.
            navOrderMoon = readStringList("nav_order_moon"),
            navOrderSun = readStringList("nav_order_sun"),
            homeCardOrder = readStringList("home_card_order"),
            glassMode = glassMode,
            // Glass intensity, 0..1: 0 is more solid, 1 more see-through; 0.5 keeps the previous look.
            translucencyLevel = sp.safeFloat("translucency_level", defaults.translucencyLevel)
                .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: defaults.translucencyLevel,
            blurLevel = readEnum("blur_level", defaults.blurLevel),
            cardRounding = readEnum("card_rounding", defaults.cardRounding),
            sectionOrderMoon = readStringList("section_order_moon"),
            sectionOrderSun = readStringList("section_order_sun"),
            tempUnit = readEnum("temp", defaults.tempUnit),
            windUnit = readEnum("wind", defaults.windUnit),
            precipUnit = readEnum("precip", defaults.precipUnit),
            pressureUnit = readEnum("pressure", defaults.pressureUnit),
            distanceUnit = readEnum(
                "distance",
                if (sp.safeString("temp", null) == "F") DistanceUnit.MI else defaults.distanceUnit,
            ),
            use24h = sp.safeBoolean("24h", defaults.use24h),
            forecastModel = sp.safeString("forecast_model", defaults.forecastModel)
                ?.takeIf { it.isNotEmpty() } ?: defaults.forecastModel,
            localCorrection = sp.safeBoolean("local_correction", defaults.localCorrection),
            // EB (2026-12-10): "show_source" removido — o interruptor não
            // fazia nada; a chave antiga é descartada em persistSettings.
            autoUpdate = sp.safeBoolean("auto_update", defaults.autoUpdate),
            welcomeSeen = sp.safeBoolean("welcome_seen", defaults.welcomeSeen),
        )
        return loaded
    }

    /** Applies [transform] to the settings and persists the result. The read-modify-write is atomic on the flow; the persisted value is the one that was installed. */
    fun updateSettings(transform: (Settings) -> Settings) {
        // Serializado entre instâncias/threads (lock do companion, como
        // o flow partilhado): sem isto, duas atualizações concorrentes
        // instalavam A depois B no flow mas persistiam B depois A —
        // disco velho sobre memória nova, e o reinício revertia a
        // última alteração. O lock cobre update+persist como um só
        // passo; synchronized é reentrante, um transform que volte a
        // chamar updateSettings não deadlocka.
        synchronized(settingsLock) {
            var next: Settings? = null
            var changed = false
            _settings.update { current ->
                val transformed = transform(current)
                // The glass level is always kept in range, in memory and on disk.
                transformed.copy(translucencyLevel = transformed.translucencyLevel.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0.5f)
                    .also { next = it; changed = it != current }
            }
            // An unchanged result writes nothing: persistSettings rewrites
            // every key, and callers that re-apply the current value (a
            // slider finishing where it started, a reorder that landed
            // back) paid that full write for nothing.
            if (changed) next?.let(::persistSettings)
        }
    }

    /** Stores an enum as its name. */
    private fun SharedPreferences.Editor.putEnum(key: String, value: Enum<*>) = putString(key, value.name)

    /** Stores a list of names as one comma-separated string. */
    private fun SharedPreferences.Editor.putNames(key: String, names: List<String>) =
        putString(key, names.joinToString(","))

    /** Writes [s] to the "weather" file, dropping keys from removed features. */
    private fun persistSettings(s: Settings) = sp.edit {
        // Theme & colour
        putEnum("theme", s.theme)
        putBoolean("oled", s.oled)
        putEnum("color_source", s.colorSource)
        remove("dynamic")
        remove("custom_seed")
        putEnum("palette_style", s.paletteStyle)
        remove("secret_theme")
        // Fonts
        putEnum("font_style_v2", s.fontStyle)
        putEnum("font_edges", s.fontEdges)
        // The one-time fontEdges/cardStyle reset (see loadSettings)
        // is done once these values are on disk.
        putBoolean("font_edges_card_style_reset_v1", true)
        remove("reading_font")
        // Hero & cards
        remove("sky_backdrop")
        remove("hero_bg")
        putEnum("card_style", s.cardStyle)
        putBoolean("mono_icons", s.monoIcons)
        putBoolean("background_images", s.backgroundImages)
        // Motion & feedback
        putBoolean("animations", s.animations)
        putBoolean("haptics", s.haptics)
        // Battery
        putBoolean("pause_battery_saver", s.pauseOnBatterySaver)
        // Hourly strip
        // EB (2026-12-10): "hourly_style" e "daily_days" removidos —
        // sem interface e sem leitura; descartam-se as chaves antigas.
        remove("hourly_style")
        remove("show_wet_bulb")
        remove("daily_days")
        // EB (2026-12-13): card_order/hidden_cards/tile_order/
        // hidden_tiles removidos — sem consumidores; descartam-se as
        // chaves antigas.
        remove("card_order")
        remove("hidden_cards")
        remove("tile_order")
        remove("hidden_tiles")
        putNames("nav_order_moon", s.navOrderMoon)
        putNames("nav_order_sun", s.navOrderSun)
        putNames("home_card_order", s.homeCardOrder)
        putEnum("glass_mode", s.glassMode)
        // The legacy boolean is only read while "glass_mode" is absent, and
        // this write always stores "glass_mode", so it is dead after the
        // first persist — drop it instead of carrying it forever.
        remove("liquid_glass")
        putFloat("translucency_level", s.translucencyLevel)
        putEnum("blur_level", s.blurLevel)
        putEnum("card_rounding", s.cardRounding)
        putNames("section_order_moon", s.sectionOrderMoon)
        putNames("section_order_sun", s.sectionOrderSun)
        // Units
        putEnum("temp", s.tempUnit)
        putEnum("wind", s.windUnit)
        putEnum("precip", s.precipUnit)
        putEnum("pressure", s.pressureUnit)
        putEnum("distance", s.distanceUnit)
        // Clock
        putBoolean("24h", s.use24h)
        // Forecast source & refresh
        putString("forecast_model", s.forecastModel)
        // Correction & source badge
        putBoolean("local_correction", s.localCorrection)
        // EB (2026-12-10): "show_source" removido — o interruptor não
        // fazia nada; descarta-se a chave antiga.
        remove("show_source")
        // Background refresh
        putBoolean("auto_update", s.autoUpdate)
        // Welcome screen (once): seen on first install or first open after updating.
        putBoolean("welcome_seen", s.welcomeSeen)
    }

    /** Red night mode (preserves night vision); mirrored in memory by RedNightState. */
    var redNight: Boolean
        get() = sp.safeBoolean("red_night", false)
        set(value) = sp.edit { putBoolean("red_night", value) }

    // ---- saved places

    private fun Place.toJson(): JSONObject =
        JSONObject().put("name", name).put("region", region).put("lat", lat).put("lon", lon)

    private fun JSONObject.toPlace(): Place {
        val place = Place(getString("name"), optString("region"), getDouble("lat"), getDouble("lon"))
        // A stored place with no name or with impossible coordinates is
        // malformed like a missing field: drop the entry instead of
        // carrying NaN or out-of-range coordinates into a forecast fetch
        // (the URL would carry "NaN" and every retry would fail the same
        // way). The callers already drop entries that throw here.
        require(place.name.isNotBlank()) { "place without a name" }
        require(place.lat.isFinite() && place.lon.isFinite()) { "place with non-finite coordinates" }
        require(place.lat in -90.0..90.0 && place.lon in -180.0..180.0) { "place with out-of-range coordinates" }
        return place
    }

    /** A malformed entry is dropped on its own; it must never wipe the whole list. */
    private fun parsePlaces(json: String): List<Place> =
        runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { runCatching { arr.getJSONObject(it).toPlace() }.getOrNull() }
        }.getOrDefault(emptyList())

    private fun encodePlaces(places: List<Place>): String =
        JSONArray().apply { places.forEach { put(it.toJson()) } }.toString()

    var places: List<Place>
        get() = parsePlaces(sp.safeString("places", "[]") ?: "[]")
        set(value) = sp.edit { putString("places", encodePlaces(value)) }

    var currentPlace: Place?
        get() = sp.safeString("current_place", null)?.let { raw ->
            runCatching { JSONObject(raw).toPlace() }.getOrNull()
        }
        set(value) = sp.edit { putString("current_place", value?.toJson()?.toString()) }

    /** Which place is selected: "current" for device location, a saved place key, or null if never chosen. */
    var selection: String?
        get() = sp.safeString("selection", null)?.let { normalizePlaceKey(it) }
        set(value) {
            sp.edit { putString("selection", value) }
        }

    // ---- event reminders (events calendar): event ids the user asked to be reminded of

    fun eventReminders(): Set<String> =
        sp.safeStringSet("event_reminders", emptySet())

    fun setEventReminder(id: String, on: Boolean) {
        val cur = eventReminders().toMutableSet()
        if (on) cur.add(id) else cur.remove(id)
        sp.edit { putStringSet("event_reminders", cur) }
    }

    /** Event ids already notified (so the worker never reminds twice). */
    fun notifiedEventReminders(): Set<String> =
        sp.safeStringSet("event_reminders_notified", emptySet())

    fun markEventReminderNotified(id: String) {
        val cur = notifiedEventReminders().toMutableSet()
        cur.add(id)
        sp.edit { putStringSet("event_reminders_notified", cur) }
    }

    /**
     * Drops notified ids for which [isExpired] is true. Only writes when
     * something was actually removed, so a run with nothing expired costs
     * no disk write. The caller decides expiry; unknown or malformed ids
     * must be kept — only ids whose event is provably past may be expired.
     * Returns the removed ids, so the caller can also cancel the system
     * notification posted for each of them.
     */
    fun pruneNotifiedEventReminders(isExpired: (String) -> Boolean): Set<String> {
        val cur = notifiedEventReminders()
        val kept = cur.filterNot(isExpired).toSet()
        if (kept.size != cur.size) sp.edit { putStringSet("event_reminders_notified", kept) }
        return cur - kept
    }

    // ---- remote notices: ids the user already dismissed (never show again)

    fun dismissedNotices(): Set<String> =
        sp.safeStringSet("notices_dismissed", emptySet())

    fun dismissNotice(id: String) {
        val cur = dismissedNotices().toMutableSet()
        cur.add(id)
        sp.edit { putStringSet("notices_dismissed", cur) }
    }

    // ---- offline cache: the last successful response per place

    /** Stores the forecast and air-quality JSON plus the raw METAR JSON used for the local correction. */
    fun saveCache(key: String, forecast: String, air: String?, time: Long, metar: String? = null) {
        // Drop entries for places that no longer exist. Removing a saved place
        // never deleted its cache, and every device location the user moves
        // away from left one behind too, so this file grew without bound —
        // and SharedPreferences loads the whole file into memory on first
        // access. Only saved places, the current place and the key being
        // saved now are kept.
        val live = (places.map { it.key } + listOfNotNull(currentPlace?.key) + key).toSet()
        val orphaned = cache.all.keys.filter { k ->
            k.length > 2 && k[1] == '_' && k[0] in "faot" && k.drop(2) !in live
        }
        cache.edit {
            putString("o_$key", metar)
            putString("f_$key", forecast)
            putString("a_$key", air)
            putLong("t_$key", time)
            orphaned.forEach { remove(it) }
        }
    }

    /** The cached METAR JSON for [key] (null when none was stored). */
    fun loadMetar(key: String): String? = cache.safeString("o_$key", null)

    /** When the cached forecast for [key] was fetched (0 when none), without reading the payloads. */
    fun cacheTime(key: String): Long = cache.safeLong("t_$key", 0L)

    /** Drops the offline cache of one place — the place was removed. */
    fun removeCache(key: String) {
        cache.edit {
            remove("f_$key"); remove("a_$key"); remove("o_$key"); remove("t_$key")
        }
    }

    fun loadCache(key: String): Triple<String, String?, Long>? {
        val forecast = cache.safeString("f_$key", null) ?: return null
        val air = cache.safeString("a_$key", null)
        val time = cache.safeLong("t_$key", 0L)
        return Triple(forecast, air, time)
    }

    companion object {
        private const val PREFS_FILE = "weather"
        private const val CACHE_FILE = "weather_cache"

        @Volatile
        private var shared: MutableStateFlow<Settings>? = null

        /** Serializa updateSettings+persistSettings entre todas as instâncias (ver updateSettings). */
        private val settingsLock = Any()

        private fun sharedSettings(load: () -> Settings): MutableStateFlow<Settings> {
            shared?.let { return it }
            return synchronized(this) {
                shared ?: MutableStateFlow(load()).also { shared = it }
            }
        }
    }
}
