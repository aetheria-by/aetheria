package dev.vis.weather.data

import androidx.annotation.StringRes
import dev.vis.weather.R
import java.time.LocalDate
import java.time.MonthDay

/**
 * Annual meteor shower calendar, embedded in the app.
 *
 * Source: IMO 2026 Meteor Shower Calendar (ed. Jürgen Rendtel), Table 5 — Working List of
 * Visual Meteor Showers: activity dates, peak dates, radiant (α, δ J2000) and ZHR.
 * Parent bodies: NASA JPL Meteor Streams / IAU Meteor Data Center List of Parent Bodies.
 * Peak dates are the 2026 dates; the real peak shifts by about a day from year to year, so
 * they are stored as recurring month/day, not as a date of a specific year.
 * ZHR is null ("Var") for the periodic showers whose rate varies too much to give a number.
 * Visibility is judged for the southern tropics (latitude −7.5°), from the radiant
 * declination and the AMS/IMO notes.
 */
enum class ShowerVisibility(@StringRes val labelRes: Int) {
    EXCELLENT(R.string.dt_meteor_vis_excellent),
    GOOD(R.string.dt_meteor_vis_good),
    REDUCED(R.string.dt_meteor_vis_reduced),
    WEAK(R.string.dt_meteor_vis_weak),
    NONE(R.string.dt_meteor_vis_none),
}

enum class ParentCertainty { CONFIRMED, SUSPECTED, UNKNOWN }

data class Shower(
    val code: String,
    @StringRes val nameRes: Int,
    val activityStart: MonthDay,
    val activityEnd: MonthDay,
    val peak: MonthDay,
    /** Zenithal hourly rate; null when variable (no reliable typical value). */
    val zhr: Int?,
    val radiantRaDeg: Double,
    val radiantDecDeg: Double,
    val parent: String,
    val parentCertainty: ParentCertainty,
    val visibility: ShowerVisibility,
)

object MeteorShowers {
    val ALL: List<Shower> = listOf(
        Shower("QUA", R.string.dt_shower_qua, MonthDay.of(12, 28), MonthDay.of(1, 12), MonthDay.of(1, 3), 80, 230.0, 49.0, "2003 EH1 (196256)", ParentCertainty.CONFIRMED, ShowerVisibility.WEAK),
        Shower("ACE", R.string.dt_shower_ace, MonthDay.of(1, 31), MonthDay.of(2, 20), MonthDay.of(2, 8), 6, 211.0, -58.0, "", ParentCertainty.UNKNOWN, ShowerVisibility.EXCELLENT),
        Shower("LYR", R.string.dt_shower_lyr, MonthDay.of(4, 14), MonthDay.of(4, 30), MonthDay.of(4, 22), 18, 271.0, 34.0, "C/1861 G1 (Thatcher)", ParentCertainty.CONFIRMED, ShowerVisibility.REDUCED),
        Shower("PPU", R.string.dt_shower_ppu, MonthDay.of(4, 15), MonthDay.of(4, 28), MonthDay.of(4, 24), null, 110.0, -45.0, "26P/Grigg-Skjellerup", ParentCertainty.CONFIRMED, ShowerVisibility.EXCELLENT),
        Shower("ETA", R.string.dt_shower_eta, MonthDay.of(4, 19), MonthDay.of(5, 28), MonthDay.of(5, 6), 50, 338.0, -1.0, "1P/Halley", ParentCertainty.CONFIRMED, ShowerVisibility.EXCELLENT),
        Shower("SDA", R.string.dt_shower_sda, MonthDay.of(7, 12), MonthDay.of(8, 23), MonthDay.of(7, 31), 25, 340.0, -16.0, "96P/Machholz", ParentCertainty.SUSPECTED, ShowerVisibility.EXCELLENT),
        Shower("CAP", R.string.dt_shower_cap, MonthDay.of(7, 3), MonthDay.of(8, 15), MonthDay.of(7, 31), 5, 307.0, -10.0, "169P/NEAT", ParentCertainty.CONFIRMED, ShowerVisibility.GOOD),
        Shower("PER", R.string.dt_shower_per, MonthDay.of(7, 17), MonthDay.of(8, 24), MonthDay.of(8, 13), 100, 48.0, 58.0, "109P/Swift-Tuttle", ParentCertainty.CONFIRMED, ShowerVisibility.REDUCED),
        Shower("DRA", R.string.dt_shower_dra, MonthDay.of(10, 6), MonthDay.of(10, 10), MonthDay.of(10, 9), 5, 262.0, 54.0, "21P/Giacobini-Zinner", ParentCertainty.CONFIRMED, ShowerVisibility.WEAK),
        Shower("ORI", R.string.dt_shower_ori, MonthDay.of(10, 2), MonthDay.of(11, 7), MonthDay.of(10, 21), 20, 95.0, 16.0, "1P/Halley", ParentCertainty.CONFIRMED, ShowerVisibility.GOOD),
        Shower("STA", R.string.dt_shower_sta, MonthDay.of(9, 20), MonthDay.of(11, 20), MonthDay.of(11, 5), 7, 52.0, 15.0, "2P/Encke", ParentCertainty.CONFIRMED, ShowerVisibility.GOOD),
        Shower("NTA", R.string.dt_shower_nta, MonthDay.of(10, 20), MonthDay.of(12, 10), MonthDay.of(11, 12), 5, 58.0, 22.0, "2P/Encke", ParentCertainty.CONFIRMED, ShowerVisibility.GOOD),
        Shower("LEO", R.string.dt_shower_leo, MonthDay.of(11, 6), MonthDay.of(11, 30), MonthDay.of(11, 17), 15, 152.0, 22.0, "55P/Tempel-Tuttle", ParentCertainty.CONFIRMED, ShowerVisibility.GOOD),
        Shower("PHO", R.string.dt_shower_pho, MonthDay.of(12, 1), MonthDay.of(12, 5), MonthDay.of(12, 2), null, 8.0, -27.0, "289P/Blanpain", ParentCertainty.CONFIRMED, ShowerVisibility.EXCELLENT),
        Shower("PUP", R.string.dt_shower_pup, MonthDay.of(12, 1), MonthDay.of(12, 15), MonthDay.of(12, 7), 10, 123.0, -45.0, "", ParentCertainty.UNKNOWN, ShowerVisibility.EXCELLENT),
        Shower("GEM", R.string.dt_shower_gem, MonthDay.of(12, 4), MonthDay.of(12, 20), MonthDay.of(12, 14), 150, 112.0, 33.0, "3200 Phaethon", ParentCertainty.CONFIRMED, ShowerVisibility.REDUCED),
        Shower("URS", R.string.dt_shower_urs, MonthDay.of(12, 17), MonthDay.of(12, 26), MonthDay.of(12, 22), 10, 217.0, 76.0, "8P/Tuttle", ParentCertainty.CONFIRMED, ShowerVisibility.NONE),
    )

    /** Next occurrence of [shower]'s peak on or after [from]. */
    fun peakDate(shower: Shower, from: LocalDate): LocalDate {
        val thisYear = shower.peak.atYear(from.year)
        return if (!thisYear.isBefore(from)) thisYear else shower.peak.atYear(from.year + 1)
    }

    /** The shower whose peak comes next (with its peak date), or null (never — the list is non-empty). */
    fun nextPeak(from: LocalDate): Pair<Shower, LocalDate>? =
        ALL.map { it to peakDate(it, from) }.minByOrNull { it.second }

    /** Showers whose activity window contains [date] (windows may wrap the year boundary). */
    fun activeOn(date: LocalDate): List<Shower> {
        val md = MonthDay.from(date)
        return ALL.filter { s ->
            if (s.activityStart <= s.activityEnd) md in s.activityStart..s.activityEnd
            else md >= s.activityStart || md <= s.activityEnd
        }
    }

    /** Next few peaks after [from], soonest first. */
    fun upcomingPeaks(from: LocalDate, count: Int = 3): List<Pair<Shower, LocalDate>> =
        ALL.map { it to peakDate(it, from) }.sortedBy { it.second }.take(count)
}
