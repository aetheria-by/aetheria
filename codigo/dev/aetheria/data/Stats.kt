package dev.aetheria.data

import android.content.Context
import org.json.JSONArray
import androidx.core.content.edit
import java.time.LocalDate

/**
 * A snapshot of the user's own weather history, stored only on this device
 * and shown on the "Your activity" screen. Every field is optional in the
 * sense that a fresh install simply has nothing recorded yet.
 */
data class WeatherStats(
    /** First day anything was recorded, or null before the first check-in. */
    val installedSince: LocalDate?,
    /** Distinct days on which the weather was looked at. */
    val daysCheckedIn: Int,
    /** Current run of consecutive days, 0 when the run has lapsed. */
    val streak: Int,
    /** Longest run of consecutive days ever recorded. */
    val bestStreak: Int,
    /** Warmest temperature ever seen, NaN when nothing recorded yet. */
    val hottest: Double,
    /** Place where [hottest] was seen. */
    val hottestWhere: String,
    /** Coldest temperature ever seen, NaN when nothing recorded yet. */
    val coldest: Double,
    /** Place where [coldest] was seen. */
    val coldestWhere: String,
    /** Ordinals of the [Sky] conditions seen so far. */
    val conditions: Set<Int>,
    val places: Set<String>, // Names of the places checked so far.
)

/**
 * Persists [WeatherStats] in a dedicated SharedPreferences file. Nothing
 * leaves the device. Keys are stable across versions: a key that is absent
 * just means that value has never been seen.
 */
object Stats {
    private const val PREFS_NAME = "stats"

    private const val KEY_SINCE = "since"
    private const val KEY_LAST_DAY = "last_day"
    private const val KEY_DAYS = "days"
    private const val KEY_STREAK = "streak"
    private const val KEY_BEST = "best"
    private const val KEY_HOT = "hot"
    private const val KEY_HOT_WHERE = "hot_where"
    private const val KEY_COLD = "cold"
    private const val KEY_COLD_WHERE = "cold_where"
    private const val KEY_CONDS = "conds"
    private const val KEY_PLACES = "places"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun readDate(sp: android.content.SharedPreferences, key: String): LocalDate? =
        sp.safeString(key, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    // A corrupt stored set must not crash the activity screen (or wipe
    // the stats read): a bad element just reads as an empty set.
    private fun readIntSet(sp: android.content.SharedPreferences, key: String): Set<Int> =
        runCatching {
            JSONArray(sp.safeString(key, "[]")).let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() }
        }.getOrDefault(emptySet())

    private fun readStringSet(sp: android.content.SharedPreferences, key: String): Set<String> =
        runCatching {
            JSONArray(sp.safeString(key, "[]")).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
        }.getOrDefault(emptySet())

    /** Reads the stored snapshot; empty values when nothing was recorded yet. */
    fun read(context: Context): WeatherStats {
        val sp = prefs(context)
        val last = readDate(sp, KEY_LAST_DAY)
        val streakAlive = last != null && !last.isBefore(LocalDate.now().minusDays(1))
        return WeatherStats(
            installedSince = readDate(sp, KEY_SINCE),
            daysCheckedIn = sp.safeInt(KEY_DAYS, 0),
            streak = if (streakAlive) sp.safeInt(KEY_STREAK, 0) else 0,
            bestStreak = sp.safeInt(KEY_BEST, 0),
            hottest = if (sp.contains(KEY_HOT)) sp.safeFloat(KEY_HOT, 0f).toDouble() else Double.NaN,
            hottestWhere = sp.safeString(KEY_HOT_WHERE, "") ?: "",
            coldest = if (sp.contains(KEY_COLD)) sp.safeFloat(KEY_COLD, 0f).toDouble() else Double.NaN,
            coldestWhere = sp.safeString(KEY_COLD_WHERE, "") ?: "",
            // Out-of-range ordinals (corrupt prefs, or an enum that changed
            // shape) must not inflate the "N of 9" count: no cell can ever
            // light up for them, so they are dropped here, not displayed.
            conditions = readIntSet(sp, KEY_CONDS).filter { it in Sky.entries.indices }.toSet(),
            places = readStringSet(sp, KEY_PLACES),
        )
    }

    /** Bumps the day counter and the streak when a new calendar day starts. */
    private fun android.content.SharedPreferences.Editor.advanceDay(
        sp: android.content.SharedPreferences,
        last: LocalDate?,
        today: LocalDate,
    ) {
        putInt(KEY_DAYS, sp.safeInt(KEY_DAYS, 0) + 1)
        val streak = if (last == today.minusDays(1)) sp.safeInt(KEY_STREAK, 0) + 1 else 1
        putInt(KEY_STREAK, streak)
        putInt(KEY_BEST, maxOf(streak, sp.safeInt(KEY_BEST, 0)))
        putString(KEY_LAST_DAY, today.toString())
    }

    /** Updates the hottest/coldest records when [temp] beats them. */
    private fun android.content.SharedPreferences.Editor.noteTemperature(
        sp: android.content.SharedPreferences,
        place: Place,
        temp: Double,
    ) {
        if (temp.isNaN()) return
        updateExtreme(sp, KEY_HOT, KEY_HOT_WHERE, place, temp) { stored -> temp > stored }
        updateExtreme(sp, KEY_COLD, KEY_COLD_WHERE, place, temp) { stored -> temp < stored }
    }

    /** Stores [temp] as the record for [key] when it beats the stored value (or there is none). */
    private fun android.content.SharedPreferences.Editor.updateExtreme(
        sp: android.content.SharedPreferences,
        key: String,
        whereKey: String,
        place: Place,
        temp: Double,
        beats: (Float) -> Boolean,
    ) {
        if (sp.contains(key) && !beats(sp.safeFloat(key, 0f))) return
        putFloat(key, temp.toFloat())
        putString(whereKey, place.name)
    }

    /** Adds one value to a stored JSON set. */
    private fun <T> android.content.SharedPreferences.Editor.noteSeen(
        key: String,
        updated: Set<T>,
        encode: (Set<T>) -> String,
    ) {
        putString(key, encode(updated))
    }

    /** Records one successful look at the weather. Cheap; call after each refresh. */
    fun record(context: Context, place: Place, f: Forecast) {
        val sp = prefs(context)
        val today = LocalDate.now()
        val last = readDate(sp, KEY_LAST_DAY)
        sp.edit {
            if (!sp.contains(KEY_SINCE)) putString(KEY_SINCE, today.toString())
            if (last != today) advanceDay(sp, last, today)
            noteTemperature(sp, place, f.current.temp)
            noteSeen(KEY_CONDS, readIntSet(sp, KEY_CONDS) + WeatherInfo.sky(f.current.code).ordinal) { ints ->
                JSONArray(ints.toList()).toString()
            }
            noteSeen(KEY_PLACES, readStringSet(sp, KEY_PLACES) + place.name) { names ->
                JSONArray(names.toList()).toString()
            }
        }
    }
}
