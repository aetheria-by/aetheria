package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Eclipses 2026–2030, embedded in the app.
 *
 * Source: Fred Espenak, NASA Goddard Space Flight Center, Eclipse Web Site —
 * "Solar Eclipses: 2021–2030" and "Lunar Eclipses: 2021–2030"
 * (eclipse.gsfc.nasa.gov/SEdecade/SEdecade2021.html, .../LEdecade/LEdecade2021.html),
 * consulted 2026-12-06. Credit required by NASA: "Eclipse Predictions by Fred Espenak,
 * NASA's GSFC".
 *
 * NASA publishes the time of maximum in Terrestrial Time (TD); the table keeps it as
 * published and [maxUtcEpoch] converts to UTC with ΔT ≈ 69 s for 2026–2030. No maximum
 * falls within a minute of midnight UTC, so the UTC date never differs from the TD date.
 * Solar magnitude is the fraction of the sun's diameter covered; lunar magnitude is the
 * umbral magnitude (negative for penumbral eclipses). Solar duration is the central
 * (totality/annularity) duration at maximum; lunar duration is the partial phase, with
 * the totality duration after the slash for total eclipses.
 * The "Brazil" flag follows the NASA visibility region (plus a check for São Paulo where
 * noted); even when it is set, how much of the eclipse is seen depends on the city
 * (sunrise/sunset, moonrise/moonset).
 */
enum class EclipseKind(@StringRes val labelRes: Int) {
    SOLAR(R.string.dt_eclipse_solar),
    LUNAR(R.string.dt_eclipse_lunar),
}

enum class EclipseType(@StringRes val labelRes: Int) {
    TOTAL(R.string.dt_eclipse_type_total),
    ANNULAR(R.string.dt_eclipse_type_annular),
    PARTIAL(R.string.dt_eclipse_type_partial),
    PENUMBRAL(R.string.dt_eclipse_type_penumbral),
}

data class Eclipse(
    val id: String,
    val kind: EclipseKind,
    /** UTC date of maximum (same as the TD date for all 24 events). */
    val date: LocalDate,
    /** Time of maximum as published by NASA, in Terrestrial Time. */
    val maxTd: LocalTime,
    val type: EclipseType,
    val saros: Int,
    val magnitude: Double,
    /** Central duration (solar) or partial [/ totality] duration (lunar); "" when none. */
    val duration: String,
    val regionEn: String,
    val regionPt: String,
    val centralEn: String,
    val centralPt: String,
    val visibleBrazil: Boolean,
    val brazilNoteEn: String = "",
    val brazilNotePt: String = "",
)

object Eclipses {
    /** ΔT (TD − UTC) in seconds, ≈ 69 s for 2026–2030. */
    private const val DELTA_T_SECONDS = 69L

    val ALL: List<Eclipse> = listOf(
        Eclipse("S01", EclipseKind.SOLAR, LocalDate.of(2026, 2, 17), LocalTime.of(12, 13, 5), EclipseType.ANNULAR, 121, 0.963, "02m20s",
            "s Argentina and Chile, s Africa, Antarctica", "s Argentina e Chile, s África, Antártida",
            "Antarctica", "Antártida", false),
        Eclipse("S02", EclipseKind.SOLAR, LocalDate.of(2026, 8, 12), LocalTime.of(17, 47, 5), EclipseType.TOTAL, 126, 1.039, "02m18s",
            "n North America, w Africa, Europe", "n América do Norte, o África, Europa",
            "Arctic, Greenland, Iceland, Spain", "Ártico, Gronelândia, Islândia, Espanha", false),
        Eclipse("S03", EclipseKind.SOLAR, LocalDate.of(2027, 2, 6), LocalTime.of(16, 0, 47), EclipseType.ANNULAR, 131, 0.928, "07m51s",
            "South America, Antarctica, w and s Africa", "América do Sul, Antártida, o e s África",
            "Chile, Argentina, Atlantic", "Chile, Argentina, Atlântico", true,
            "Partial in São Paulo (max. ~0.84); annularity only in Chile/Argentina/Atlantic.",
            "Parcial em São Paulo (máx. ~0,84); anularidade só no Chile/Argentina/Atlântico."),
        Eclipse("S04", EclipseKind.SOLAR, LocalDate.of(2027, 8, 2), LocalTime.of(10, 7, 49), EclipseType.TOTAL, 136, 1.079, "06m23s",
            "Africa, Europe, Middle East, w and s Asia", "África, Europa, Médio Oriente, o e s Ásia",
            "Morocco, Spain, Algeria, Libya, Egypt, Saudi Arabia, Yemen, Somalia", "Marrocos, Espanha, Argélia, Líbia, Egito, Arábia Saudita, Iémen, Somália", false),
        Eclipse("S05", EclipseKind.SOLAR, LocalDate.of(2028, 1, 26), LocalTime.of(15, 8, 58), EclipseType.ANNULAR, 141, 0.921, "10m27s",
            "e North America, Central and South America, w Europe, nw Africa", "l América do Norte, América Central e do Sul, o Europa, no África",
            "Ecuador, Peru, Brazil, Suriname, Spain, Portugal", "Equador, Peru, Brasil, Suriname, Espanha, Portugal", true,
            "Annularity crosses Brazil.",
            "A anularidade passa pelo Brasil."),
        Eclipse("S06", EclipseKind.SOLAR, LocalDate.of(2028, 7, 22), LocalTime.of(2, 56, 39), EclipseType.TOTAL, 146, 1.056, "05m10s",
            "SE Asia, East Indies, Australia, New Zealand", "SE Ásia, Índias Orientais, Austrália, Nova Zelândia",
            "Australia, New Zealand", "Austrália, Nova Zelândia", false),
        Eclipse("S07", EclipseKind.SOLAR, LocalDate.of(2029, 1, 14), LocalTime.of(17, 13, 47), EclipseType.PARTIAL, 151, 0.871, "",
            "North America, Central America", "América do Norte, América Central", "", "", false),
        Eclipse("S08", EclipseKind.SOLAR, LocalDate.of(2029, 6, 12), LocalTime.of(4, 6, 13), EclipseType.PARTIAL, 118, 0.458, "",
            "Arctic, Scandinavia, Alaska, n Asia, n Canada", "Ártico, Escandinávia, Alasca, n Ásia, n Canadá", "", "", false),
        Eclipse("S09", EclipseKind.SOLAR, LocalDate.of(2029, 7, 11), LocalTime.of(15, 37, 18), EclipseType.PARTIAL, 156, 0.230, "",
            "s Chile, s Argentina", "s Chile, s Argentina", "", "", false),
        Eclipse("S10", EclipseKind.SOLAR, LocalDate.of(2029, 12, 5), LocalTime.of(15, 3, 57), EclipseType.PARTIAL, 123, 0.891, "",
            "s Argentina, s Chile, Antarctica", "s Argentina, s Chile, Antártida", "", "", false),
        Eclipse("S11", EclipseKind.SOLAR, LocalDate.of(2030, 6, 1), LocalTime.of(6, 29, 13), EclipseType.ANNULAR, 128, 0.944, "05m21s",
            "Europe, n Africa, Middle East, Asia, Arctic, Alaska", "Europa, n África, Médio Oriente, Ásia, Ártico, Alasca",
            "Algeria, Tunisia, Greece, Turkey, Russia, n China, Japan", "Argélia, Tunísia, Grécia, Turquia, Rússia, n China, Japão", false),
        Eclipse("S12", EclipseKind.SOLAR, LocalDate.of(2030, 11, 25), LocalTime.of(6, 51, 37), EclipseType.TOTAL, 133, 1.047, "03m44s",
            "s Africa, s Indian Ocean, East Indies, Australia, Antarctica", "s África, s Oceano Índico, Índias Orientais, Austrália, Antártida",
            "Botswana, South Africa, Australia", "Botsuana, África do Sul, Austrália", false),
        Eclipse("L01", EclipseKind.LUNAR, LocalDate.of(2026, 3, 3), LocalTime.of(11, 34, 52), EclipseType.TOTAL, 133, 1.151, "03h27m / 00h58m",
            "e Asia, Australia, Pacific, Americas", "l Ásia, Austrália, Pacífico, Américas",
            "", "", true,
            "In the Southeast only the penumbral start is visible before moonset; totality happens with the moon below the horizon.",
            "No Sudeste só o início penumbral é visível antes do pôr da Lua; a totalidade ocorre com a Lua abaixo do horizonte."),
        Eclipse("L02", EclipseKind.LUNAR, LocalDate.of(2026, 8, 28), LocalTime.of(4, 14, 4), EclipseType.PARTIAL, 138, 0.930, "03h18m",
            "e Pacific, Americas, Europe, Africa", "l Pacífico, Américas, Europa, África",
            "", "", true,
            "Whole partial eclipse in São Paulo (27 Aug 23:34 – 28 Aug 02:52 local).",
            "Eclipse parcial inteiro em São Paulo (27 ago 23h34 – 28 ago 02h52, hora local)."),
        Eclipse("L03", EclipseKind.LUNAR, LocalDate.of(2027, 2, 20), LocalTime.of(23, 14, 6), EclipseType.PENUMBRAL, 143, -0.057, "",
            "Americas, Europe, Africa, Asia", "Américas, Europa, África, Ásia", "", "", true),
        Eclipse("L04", EclipseKind.LUNAR, LocalDate.of(2027, 7, 18), LocalTime.of(16, 4, 9), EclipseType.PENUMBRAL, 110, -1.068, "",
            "e Africa, Asia, Australia, Pacific", "l África, Ásia, Austrália, Pacífico", "", "", false),
        Eclipse("L05", EclipseKind.LUNAR, LocalDate.of(2027, 8, 17), LocalTime.of(7, 14, 59), EclipseType.PENUMBRAL, 148, -0.525, "",
            "Pacific, Americas", "Pacífico, Américas", "", "", true),
        Eclipse("L06", EclipseKind.LUNAR, LocalDate.of(2028, 1, 12), LocalTime.of(4, 14, 13), EclipseType.PARTIAL, 115, 0.066, "00h56m",
            "Americas, Europe, Africa", "Américas, Europa, África", "", "", true,
            "Very small partial eclipse (only 6.6% of the diameter).",
            "Eclipse parcial muito pequeno (só 6,6% do diâmetro)."),
        Eclipse("L07", EclipseKind.LUNAR, LocalDate.of(2028, 7, 6), LocalTime.of(18, 20, 57), EclipseType.PARTIAL, 120, 0.389, "02h21m",
            "Europe, Africa, Asia, Australia", "Europa, África, Ásia, Austrália", "", "", false),
        Eclipse("L08", EclipseKind.LUNAR, LocalDate.of(2028, 12, 31), LocalTime.of(16, 53, 15), EclipseType.TOTAL, 125, 1.246, "03h29m / 01h11m",
            "Europe, Africa, Asia, Australia, Pacific", "Europa, África, Ásia, Austrália, Pacífico", "", "", false),
        Eclipse("L09", EclipseKind.LUNAR, LocalDate.of(2029, 6, 26), LocalTime.of(3, 23, 22), EclipseType.TOTAL, 130, 1.844, "03h40m / 01h42m",
            "Americas, Europe, Africa, Middle East", "Américas, Europa, África, Médio Oriente", "", "", true,
            "Longest totality of the period (1h42m).",
            "Totalidade mais longa do período (1h42m)."),
        Eclipse("L10", EclipseKind.LUNAR, LocalDate.of(2029, 12, 20), LocalTime.of(22, 43, 12), EclipseType.TOTAL, 135, 1.117, "03h33m / 00h54m",
            "Americas, Europe, Africa, Asia", "Américas, Europa, África, Ásia", "", "", true),
        Eclipse("L11", EclipseKind.LUNAR, LocalDate.of(2030, 6, 15), LocalTime.of(18, 34, 34), EclipseType.PARTIAL, 140, 0.502, "02h24m",
            "Europe, Africa, Asia, Australia", "Europa, África, Ásia, Austrália", "", "", false),
        Eclipse("L12", EclipseKind.LUNAR, LocalDate.of(2030, 12, 9), LocalTime.of(22, 28, 51), EclipseType.PENUMBRAL, 145, -0.163, "",
            "Americas, Europe, Africa, Asia", "Américas, Europa, África, Ásia", "", "", true),
    )

    /** Time of maximum as UTC epoch seconds (NASA TD minus ΔT). */
    fun maxUtcEpoch(e: Eclipse): Long =
        e.date.atTime(e.maxTd).toEpochSecond(ZoneOffset.UTC) - DELTA_T_SECONDS

    /**
     * Local date of the maximum in [zone], derived from the real instant —
     * not the UTC table date. The table [Eclipse.date] stays the UTC date
     * of maximum (it feeds [maxUtcEpoch]), so callers that show a date
     * next to a local time must use this, not [Eclipse.date].
     */
    fun localDate(e: Eclipse, zone: ZoneId): LocalDate =
        Instant.ofEpochSecond(maxUtcEpoch(e)).atZone(zone).toLocalDate()

    /**
     * Next eclipses on or after [from], soonest first. The range filter
     * and the order use the local date of the maximum in [zone] — the same
     * fix Events applied: e.g. S06 peaks 2028-07-22 02:55 UTC, which is
     * 2028-07-21 23:55 in São Paulo; filtering on the UTC date listed it
     * on 22 Jul after it had already happened, and the card showed
     * "22 jul · 23:55", date and time on different days.
     */
    fun upcoming(from: LocalDate, zone: ZoneId, count: Int = 4): List<Eclipse> =
        ALL.filter { !localDate(it, zone).isBefore(from) }
            .sortedBy { maxUtcEpoch(it) }
            .take(count)

}
