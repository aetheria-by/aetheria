package dev.aetheria.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import dev.aetheria.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 13.8.1 — new local-only features (G1–G6, M1–M4). Everything here is stored
 * on the device only (SharedPreferences + private files), no account, no
 * cloud, no data leaves the device. The diary export file (M1) is the only
 * exception, and only because the user chooses where to save it.
 */

// ---------------------------------------------------------------- G1: sky memory

object SkyMemory {
    enum class Outcome { OBSERVED, QUASE, NOT_OBSERVED }

    data class NightRecord(
        val entryId: Long,
        val place: String,
        /** Local date, epoch seconds at start of day. */
        val date: Long,
        val outcome: Outcome,
        val cloudCover: Double = Double.NaN,
        val seeing: String? = null,
        val milkyWay: Boolean = false,
        val dewAlert: Boolean = false,
    )

    private const val PREFS = "sky_memory"
    private const val KEY = "nights"
    private const val MIN_NIGHTS = 10

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun record(context: Context, record: NightRecord) {
        val all = loadAll(context).filter { it.entryId != record.entryId } + record
        saveAll(context, all)
    }

    fun removeForEntry(context: Context, entryId: Long) {
        saveAll(context, loadAll(context).filter { it.entryId != entryId })
    }

    fun loadAll(context: Context): List<NightRecord> = runCatching {
        val raw = prefs(context).safeString(KEY, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            NightRecord(
                entryId = o.optLong("entryId", 0L),
                place = o.optString("place", ""),
                date = o.optLong("date", 0L),
                outcome = runCatching { Outcome.valueOf(o.optString("outcome", "OBSERVED")) }.getOrDefault(Outcome.OBSERVED),
                cloudCover = o.optDouble("cloud", Double.NaN),
                seeing = o.optString("seeing", null)?.takeIf { it.isNotEmpty() },
                milkyWay = o.optBoolean("milkyWay", false),
                dewAlert = o.optBoolean("dew", false),
            )
        }.filter { it.entryId != 0L }
    }.getOrDefault(emptyList())

    private fun saveAll(context: Context, records: List<NightRecord>) {
        val arr = JSONArray()
        records.forEach { r ->
            val o = JSONObject().put("entryId", r.entryId).put("place", r.place).put("date", r.date)
                .put("outcome", r.outcome.name).put("milkyWay", r.milkyWay).put("dew", r.dewAlert)
            if (!r.cloudCover.isNaN()) o.put("cloud", r.cloudCover)
            if (r.seeing != null) o.put("seeing", r.seeing)
            arr.put(o)
        }
        prefs(context).edit().putString(KEY, arr.toString()).apply()
    }

    fun recordsFor(context: Context, place: String): List<NightRecord> =
        loadAll(context).filter { it.place == place }.sortedBy { it.date }

    fun countFor(context: Context, place: String): Int = recordsFor(context, place).size

    fun observedCountFor(context: Context, place: String): Int =
        recordsFor(context, place).count { it.outcome == Outcome.OBSERVED }

    fun deletePlace(context: Context, place: String) {
        saveAll(context, loadAll(context).filter { it.place != place })
    }

    fun deleteAll(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }

    /**
     * Typical good window for [place] in [month], from recorded nights only.
     * Returns null below [MIN_NIGHTS] nights. The window is the day-of-month
     * range of the recorded observed nights in that month (never invented).
     */
    fun typicalWindow(context: Context, place: String, month: Int, zone: ZoneId): Pair<Int, Int>? {
        val nights = recordsFor(context, place)
        if (nights.size < MIN_NIGHTS) return null
        val goodDays = nights.filter { it.outcome == Outcome.OBSERVED }
            .map { Instant.ofEpochSecond(it.date).atZone(zone).toLocalDate() }
            .filter { it.monthValue == month }.map { it.dayOfMonth }
        if (goodDays.isEmpty()) return null
        return goodDays.min() to goodDays.max()
    }
}

// ---------------------------------------------------------------- M2: night list

object NightList {
    enum class State { POR_VER, VISTO, NAO_DEU }

    data class Item(
        val name: String,
        val type: String = "",
        val bestTime: Long = 0L,
        val altitude: Double = Double.NaN,
        val state: State = State.POR_VER,
        val reason: String? = null,
    )

    data class Night(val dateKey: String, val items: List<Item>)

    private const val PREFS = "night_list"
    // Por lugar: "active:<placeKey>" / "history:<placeKey>". Sem lugar, a
    // lista de um sítio aparecia (e arquivava) no outro. As chaves
    // antigas sem lugar são adotadas pelo primeiro lugar que as ler.
    private const val KEY_ACTIVE = "active"
    private const val KEY_HISTORY = "history"
    private val lock = Any()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun activeKey(placeKey: String) = "$KEY_ACTIVE:$placeKey"
    private fun historyKey(placeKey: String) = "$KEY_HISTORY:$placeKey"

    fun todayKey(zone: ZoneId): String =
        LocalDate.now(zone).format(DateTimeFormatter.ISO_LOCAL_DATE)

    private fun itemToJson(i: Item): JSONObject {
        val o = JSONObject().put("name", i.name).put("type", i.type).put("state", i.state.name)
        if (i.bestTime != 0L) o.put("bestTime", i.bestTime)
        if (!i.altitude.isNaN()) o.put("alt", i.altitude)
        if (i.reason != null) o.put("reason", i.reason)
        return o
    }

    private fun itemFromJson(o: JSONObject): Item = Item(
        name = o.optString("name", ""),
        type = o.optString("type", ""),
        bestTime = o.optLong("bestTime", 0L),
        altitude = o.optDouble("alt", Double.NaN),
        state = runCatching { State.valueOf(o.optString("state", "POR_VER")) }.getOrDefault(State.POR_VER),
        reason = o.optString("reason", null)?.takeIf { it.isNotEmpty() },
    )

    private fun nightToJson(n: Night): JSONObject {
        val arr = JSONArray()
        n.items.forEach { arr.put(itemToJson(it)) }
        return JSONObject().put("date", n.dateKey).put("items", arr)
    }

    private fun nightFromJson(o: JSONObject): Night? {
        val date = o.optString("date", "")
        if (date.isEmpty()) return null
        val arr = o.optJSONArray("items") ?: JSONArray()
        return Night(date, (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::itemFromJson) })
    }

    fun active(context: Context, zone: ZoneId, placeKey: String): Night = synchronized(lock) {
        val sp = prefs(context)
        // Adoção do formato antigo (sem lugar), uma só vez.
        if (!sp.contains(activeKey(placeKey)) && sp.contains(KEY_ACTIVE)) {
            sp.edit()
                .putString(activeKey(placeKey), sp.safeString(KEY_ACTIVE, null))
                .putString(historyKey(placeKey), sp.safeString(KEY_HISTORY, null))
                .remove(KEY_ACTIVE).remove(KEY_HISTORY)
                .apply()
        }
        val raw = sp.safeString(activeKey(placeKey), null)
            ?: return Night(todayKey(zone), emptyList())
        val night = runCatching { nightFromJson(JSONObject(raw)) }.getOrNull()
        // Yesterday's list becomes history; today starts empty — e fica
        // GRAVADO: sem gravar hoje, cada leitura re-arquivava a noite
        // anterior (escrita em cada active()).
        if (night == null || night.dateKey != todayKey(zone)) {
            if (night != null && night.items.isNotEmpty()) archive(context, placeKey, night)
            val today = Night(todayKey(zone), emptyList())
            saveActive(context, placeKey, today)
            return today
        }
        night
    }

    private fun archive(context: Context, placeKey: String, night: Night) {
        val hist = history(context, placeKey).filter { it.dateKey != night.dateKey } + night
        val arr = JSONArray()
        hist.sortedByDescending { it.dateKey }.take(30).forEach { arr.put(nightToJson(it)) }
        prefs(context).edit().putString(historyKey(placeKey), arr.toString()).apply()
    }

    fun history(context: Context, placeKey: String): List<Night> = runCatching {
        val raw = prefs(context).safeString(historyKey(placeKey), null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::nightFromJson) }
    }.getOrDefault(emptyList())

    private fun saveActive(context: Context, placeKey: String, night: Night) {
        prefs(context).edit().putString(activeKey(placeKey), nightToJson(night).toString()).apply()
    }

    /** Add once: returns false when the object is already on tonight's list. */
    fun add(context: Context, zone: ZoneId, placeKey: String, item: Item): Boolean = synchronized(lock) {
        val cur = active(context, zone, placeKey)
        if (cur.items.any { it.name.equals(item.name, ignoreCase = true) }) return false
        saveActive(context, placeKey, cur.copy(items = cur.items + item))
        true
    }

    fun setState(context: Context, zone: ZoneId, placeKey: String, name: String, state: State, reason: String? = null) {
        synchronized(lock) {
            val cur = active(context, zone, placeKey)
            saveActive(context, placeKey, cur.copy(items = cur.items.map {
                if (it.name.equals(name, ignoreCase = true)) it.copy(state = state, reason = reason) else it
            }))
        }
    }

    fun remove(context: Context, zone: ZoneId, placeKey: String, name: String) {
        synchronized(lock) {
            val cur = active(context, zone, placeKey)
            saveActive(context, placeKey, cur.copy(items = cur.items.filterNot { it.name.equals(name, ignoreCase = true) }))
        }
    }

    fun clear(context: Context, zone: ZoneId, placeKey: String) {
        synchronized(lock) { saveActive(context, placeKey, Night(todayKey(zone), emptyList())) }
    }

    fun copyFromHistory(context: Context, zone: ZoneId, placeKey: String, night: Night) {
        synchronized(lock) {
            val cur = active(context, zone, placeKey)
            val merged = cur.items + night.items.filter { n -> cur.items.none { it.name.equals(n.name, ignoreCase = true) } }
                .map { it.copy(state = State.POR_VER, reason = null) }
            saveActive(context, placeKey, cur.copy(items = merged))
        }
    }
}

// ---------------------------------------------------------------- G2: blackout

object Blackout {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private fun prefs(context: Context) = context.getSharedPreferences("blackout", Context.MODE_PRIVATE)

    fun refresh(context: Context) { _active.value = prefs(context).safeBoolean("active", false) }

    fun isActive(context: Context): Boolean = prefs(context).safeBoolean("active", false)

    /**
     * Extreme-red emergency mode. Persists across leaving the app and
     * restarting it; restores the previous red-night state on exit.
     * System brightness is not changed (the app has no WRITE_SETTINGS
     * permission): the app's own brightness control is locked at the
     * minimum useful level while blackout is active.
     */
    fun setActive(context: Context, value: Boolean) {
        val sp = prefs(context)
        // Guarda de transição: só entrar/sair de verdade mexe no estado.
        // Entrar já ativo lia o vermelho já forçado como "anterior" (ao
        // sair, o modo noturno voltava sempre ligado); sair sem estar
        // ativo repunha um prev_red_night velho por cima da escolha
        // atual do utilizador.
        val was = sp.safeBoolean("active", false)
        if (value == was) {
            _active.value = was
            return
        }
        if (value) {
            sp.edit().putBoolean("prev_red_night", Prefs(context).redNight).apply()
        }
        sp.edit().putBoolean("active", value).apply()
        _active.value = value
        if (value) {
            dev.aetheria.ui.components.RedNightState.setFromBlackout(context, true)
        } else {
            dev.aetheria.ui.components.RedNightState.setFromBlackout(
                context, sp.safeBoolean("prev_red_night", false),
            )
        }
    }
}

// ---------------------------------------------------------------- M4: eye timer

object EyeTimer {
    private const val PREFS = "eye_timer"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    data class Running(val startMs: Long, val durationMin: Int, val broken: Boolean)

    fun start(context: Context, durationMin: Int) {
        prefs(context).edit()
            .putLong("start", System.currentTimeMillis())
            .putInt("duration", durationMin)
            .putBoolean("broken", false)
            .apply()
    }

    fun stop(context: Context) { prefs(context).edit().remove("start").remove("broken").apply() }

    fun markBroken(context: Context) { prefs(context).edit().putBoolean("broken", true).apply() }

    fun running(context: Context): Running? {
        val start = prefs(context).safeLong("start", 0L)
        if (start == 0L) return null
        return Running(start, prefs(context).safeInt("duration", 20), prefs(context).safeBoolean("broken", false))
    }

    fun remainingMs(context: Context, nowMs: Long = System.currentTimeMillis()): Long {
        val r = running(context) ?: return 0L
        return (r.startMs + r.durationMin * 60_000L - nowMs).coerceAtLeast(0L)
    }
}

// ---------------------------------------------------------------- M3: dark window

object DarkWindow {
    data class Result(
        val start: Long,
        val end: Long,
        /** Null when a window exists; otherwise the reason there is none. */
        val noWindowReason: String? = null,
        /** Next night (local date) with a window, when there is none tonight. */
        val nextNightWithWindow: LocalDate? = null,
        /** Note when a window exists but was cut by the Moon, e.g. "Janela começa ao pôr da Lua". */
        val moonNote: String? = null,
    )

    /**
     * Total-dark window for [date]: after astronomical dusk and before
     * astronomical dawn, cut by moonrise/moonset when the Moon is up and
     * bright (illumination > 0.10). Hours are epoch seconds; nothing is
     * invented — when there is no window, the reason is reported.
     */
    fun forDate(date: LocalDate, zone: ZoneId, lat: Double, lon: Double): Result {
        val sun = Astro.sunDay(date, lat, lon, zone)
        // M11-A (2026-12-10): o guarda também exigia sun.astroDawn — mas
        // esse é o crepúsculo da MANHÃ de `date`, o fim da noite anterior,
        // não desta. Na primeira noite da estação em que o Sol volta a
        // descer abaixo de −18°, o crepúsculo da manhã ainda não existe e
        // a função dizia "sem janela" para uma noite que tem janela. Só
        // o crepúsculo da noite (astroDusk) decide se esta noite escurece;
        // o da madrugada seguinte é o nextSun.astroDawn, tratado abaixo.
        if (sun.astroDusk == 0L) {
            return Result(0L, 0L, "O crepúsculo astronômico não termina nesta noite", nextWithWindow(date, zone, lat, lon))
        }
        val nextSun = Astro.sunDay(date.plusDays(1), lat, lon, zone)
        var start = sun.astroDusk
        var end = nextSun.astroDawn
        if (end == 0L) {
            // O Sol fica abaixo de −18° para lá de amanhã (só acima de ~84° de
            // latitude, no inverno profundo): a janela vai até ao próximo
            // crepúsculo astronômico. A reserva anterior (a madrugada de
            // hoje) ficava antes do início e devolvia "Lua a noite toda"
            // por engano, além de esconder uma janela de vários dias.
            for (i in 2..14) {
                val dawn = Astro.sunDay(date.plusDays(i.toLong()), lat, lon, zone).astroDawn
                if (dawn != 0L) { end = dawn; break }
            }
        }
        if (end == 0L) {
            return Result(0L, 0L, "O crepúsculo astronômico não termina nesta noite", nextWithWindow(date, zone, lat, lon))
        }
        // M11-A (2026-12-10): a noite atravessa a meia-noite, mas
        // moonDay(date) só cobre o dia local `date` — um pôr da Lua às
        // 01:00 ou um nascer às 02:00 (madrugada de date+1) não cortava a
        // janela e ela era dada como escura com a Lua no céu. O dia
        // seguinte entra no cálculo; e "Lua a noite toda" passa a ser
        // julgado na janela (Lua acima do horizonte no início e sem pôr
        // antes do fim), não no alwaysUp do dia local — que é do dia,
        // não da janela, e falha na madrugada.
        val moonToday = Astro.moonDay(date, zone, lat, lon)
        val moonTomorrow = Astro.moonDay(date.plusDays(1), zone, lat, lon)
        val moonSet = listOf(moonToday.set, moonTomorrow.set)
            .firstOrNull { it in (start + 1) until end } ?: 0L
        val moonRise = listOf(moonToday.rise, moonTomorrow.rise)
            .firstOrNull { it in (start + 1) until end } ?: 0L
        val illum = Astro.moonState(sun.astroDusk, lat, lon).illumination
        var cutByMoon: String? = null
        if (illum > 0.10) {
            val moonUpAtStart = Astro.moonState(start, lat, lon).altitude > 0
            // Moon sets during the night: darkness starts at moonset.
            if (moonSet != 0L) { start = moonSet; cutByMoon = "começa ao pôr da Lua" }
            // Moon rises during the night: darkness ends at moonrise.
            if (moonRise != 0L) { end = moonRise; cutByMoon = "termina ao nascer da Lua" }
            // Moon up the whole window.
            if (moonSet == 0L && moonUpAtStart) {
                return Result(0L, 0L, "Lua a noite toda", nextWithWindow(date, zone, lat, lon))
            }
        }
        if (end <= start) {
            return Result(0L, 0L, "Lua a noite toda", nextWithWindow(date, zone, lat, lon))
        }
        return Result(start, end, null, null, cutByMoon?.let { "Janela $it" })
    }

    private fun nextWithWindow(from: LocalDate, zone: ZoneId, lat: Double, lon: Double): LocalDate? {
        for (i in 1..14) {
            val d = from.plusDays(i.toLong())
            val r = forDate(d, zone, lat, lon)
            if (r.noWindowReason == null) return d
        }
        return null
    }
}

// ---------------------------------------------------------------- G3: not visible today

object NotVisible {
    data class Item(val name: String, val reason: String, val becomesVisibleAt: Long? = null)

    /**
     * Objects below the horizon right now, from the pointer snapshot the
     * app already computes, plus cloud cover from the current forecast.
     * Reasons are only what the app already calculates; nothing invented.
     */
    fun fromSnapshot(
        snapshot: List<SkyPointer.SkyTarget>,
        now: Long,
        cloudCover: Double,
        moonIllumination: Double,
    ): List<Item> {
        val out = mutableListOf<Item>()
        snapshot.filter { it.altitude <= 0 }.forEach { t ->
            out += Item(t.name, "abaixo do horizonte")
        }
        if (cloudCover > 70) {
            out += Item("Céu em geral", "nuvens previstas (${cloudCover.roundToInt()}% de nebulosidade)")
        }
        if (moonIllumination > 0.85) {
            out += Item("Objetos fracos", "Lua a ofuscar (${(moonIllumination * 100).roundToInt()}% iluminada)")
        }
        return out
    }
}

// ---------------------------------------------------------------- M1: diary export / import

object DiaryExport {
    const val FORMAT_VERSION = 1
    const val MIME_TYPE = "application/json"

    data class ImportReport(
        val imported: Int,
        val skippedExisting: Int,
        val skippedDamaged: Int,
        val conflictsKeptDevice: Int,
        val missingAttachments: List<String>,
        val error: String? = null,
    )

    /** Single local file with the whole diary: entries + base64 audio/photos. */
    fun buildJson(context: Context): JSONObject {
        val entries = Diary.load(context)
        val arr = JSONArray()
        var audioCount = 0
        var photoCount = 0
        entries.forEach { e ->
            val o = JSONObject()
                .put("id", e.id).put("date", e.date).put("place", e.place).put("notes", e.notes)
                .put("kind", e.kind).put("durationMin", e.durationMin)
                .put("cause", e.cause).put("objectName", e.objectName)
            e.audio?.let { name ->
                val f = Diary.audioFileFor(context, name)
                if (f.exists()) {
                    o.put("audioName", name)
                    o.put("audioBase64", Base64.encodeToString(f.readBytes(), Base64.NO_WRAP))
                    audioCount++
                }
            }
            if (e.photos.isNotEmpty()) {
                val photos = JSONArray()
                e.photos.forEach { name ->
                    val f = Diary.photoFileFor(context, name)
                    if (f.exists()) {
                        photos.put(JSONObject().put("name", name).put("base64", Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)))
                        photoCount++
                    }
                }
                o.put("photos", photos)
            }
            arr.put(o)
        }
        return JSONObject()
            .put("format", "aetheria-diary")
            .put("formatVersion", FORMAT_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("entries", arr)
            .put("audioCount", audioCount)
            .put("photoCount", photoCount)
    }

    /** Validate first, then merge; never deletes the current diary on failure. */
    fun importFrom(context: Context, uri: Uri): ImportReport {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytesBounded(256 * 1024 * 1024).toString(Charsets.UTF_8) }
        }.getOrNull() ?: return ImportReport(0, 0, 0, 0, emptyList(), context.getString(R.string.a5diary_import_error_read))
        val root = runCatching { JSONObject(text) }.getOrNull()
            ?: return ImportReport(0, 0, 0, 0, emptyList(), context.getString(R.string.a5diary_import_error_invalid))
        if (root.optString("format") != "aetheria-diary") {
            return ImportReport(0, 0, 0, 0, emptyList(), context.getString(R.string.a5diary_import_error_format))
        }
        val arr = root.optJSONArray("entries") ?: return ImportReport(0, 0, 0, 0, emptyList(), context.getString(R.string.a5diary_import_error_no_entries))
        val existing = Diary.load(context).associateBy { it.id }.toMutableMap()
        var imported = 0
        var skippedExisting = 0
        var skippedDamaged = 0
        var conflicts = 0
        val missing = mutableListOf<String>()
        val toAdd = mutableListOf<Diary.Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: run { skippedDamaged++; continue }
            val id = o.optLong("id", 0L)
            if (id == 0L) { skippedDamaged++; continue }
            // A date of 0 (or negative) is not a day: it would load as
            // 1 Jan 1970 and sort last. The id check above already rejects
            // id 0; the date needs the same gate.
            if (o.optLong("date", 0L) <= 0L) { skippedDamaged++; continue }
            val entry = runCatching {
                Diary.Entry(
                    id = id,
                    date = o.optLong("date", 0L),
                    place = o.optString("place", ""),
                    notes = o.optString("notes", ""),
                    audio = null,
                    photos = emptyList(),
                    // Unknown kinds are not observations of a known type:
                    // normalise to "Observei" instead of round-tripping a
                    // stray string the UI treats as observed anyway.
                    kind = o.optString("kind", Diary.KIND_OBSERVED)
                        .takeIf { it == Diary.KIND_OBSERVED || it == Diary.KIND_QUASE }
                        ?: Diary.KIND_OBSERVED,
                    durationMin = o.optInt("durationMin", 0),
                    cause = o.optString("cause", ""),
                    objectName = o.optString("objectName", ""),
                )
            }.getOrNull() ?: run { skippedDamaged++; continue }
            val old = existing[id]
            if (old != null) {
                if (old.notes != entry.notes || old.place != entry.place) conflicts++
                skippedExisting++
                continue
            }
            // Attachments: restore what is present; report what is missing.
            // Names must be this entry's own files ("<id>.m4a",
            // "<id>_<n>.jpg"): the file is untrusted input, and an
            // unchecked name could overwrite another entry's audio/photo
            // ("111.m4a" while importing entry 999) or escape the diary
            // folder ("../x.m4a"). A name that is not the entry's own is
            // reported as missing instead of written.
            var audioName: String? = null
            o.optString("audioName", null)?.takeIf { it.isNotEmpty() }?.let { name ->
                val b64 = o.optString("audioBase64", "")
                if (name != "$id.m4a" || b64.isEmpty()) { missing += name; return@let }
                runCatching {
                    Diary.audioFileFor(context, name).writeBytes(Base64.decode(b64, Base64.DEFAULT))
                    audioName = name
                }.onFailure { missing += name }
            }
            val photos = mutableListOf<String>()
            o.optJSONArray("photos")?.let { pa ->
                for (j in 0 until pa.length()) {
                    val po = pa.optJSONObject(j) ?: continue
                    val name = po.optString("name", "")
                    val b64 = po.optString("base64", "")
                    if (name.isEmpty() || b64.isEmpty()) { if (name.isNotEmpty()) missing += name; continue }
                    val prefix = "${id}_"
                    val index = name.takeIf { it.startsWith(prefix) && it.endsWith(".jpg") }
                        ?.removePrefix(prefix)?.removeSuffix(".jpg")?.toIntOrNull()
                    if (index == null) { missing += name; continue }
                    runCatching {
                        Diary.photoFileFor(context, name).writeBytes(Base64.decode(b64, Base64.DEFAULT))
                        photos += name
                    }.onFailure { missing += name }
                }
            }
            toAdd += entry.copy(audio = audioName, photos = photos)
            existing[id] = entry
            imported++
        }
        toAdd.forEach { Diary.add(context, it) }
        // Rebuild sky memory from the imported entries, without duplicates.
        toAdd.forEach { e ->
            SkyMemory.record(context, SkyMemory.NightRecord(
                entryId = e.id, place = e.place, date = e.date,
                outcome = if (e.kind == Diary.KIND_QUASE) SkyMemory.Outcome.QUASE else SkyMemory.Outcome.OBSERVED,
            ))
        }
        return ImportReport(imported, skippedExisting, skippedDamaged, conflicts, missing)
    }
}
