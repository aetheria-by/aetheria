package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R
import java.util.Locale

/**
 * Historic space objects (13.8.14): searchable only, NEVER on the sky
 * chart. The ISS and the Hubble Space Telescope are NOT listed here —
 * they already exist in the app as live satellites ([Satellites.Tracked])
 * with real positions and details, and must not be duplicated; the
 * "history" category reuses their existing search hits instead.
 *
 * Each object below has a procedural 2D illustration (see
 * [HistoricVisual] in the search screen) and a short description.
 * Descriptions live in the string files (default English, pt-BR).
 */
object HistoricObjects {

    /** Which procedural illustration to draw for this object. */
    enum class Visual {
        SPUTNIK, APOLLO11, VOYAGER, SATURN_V, SHUTTLE, CASSINI, WEBB,
    }

    data class HistoricObject(
        val id: String,
        /** Portuguese display name. */
        val namePt: String,
        /** English display name. */
        val nameEn: String,
        /** Extra search spellings. */
        val aliases: List<String>,
        /** Year or years, as shown ("1957", "1967–1973"). */
        val years: String,
        /** One-sentence summary (search list + detail intro). */
        @StringRes val descriptionRes: Int,
        /** History: what it was, when it flew, what it did (detail screen). */
        @StringRes val historyRes: Int,
        /** Technical data (language-neutral numbers + units). */
        val mass: String,
        val dimensions: String,
        val durationPt: String,
        val durationEn: String,
        val destinationPt: String,
        val destinationEn: String,
        val visual: Visual,
        /** Real NASA photo bundled in assets/photos/ (13.8.1: shown at the end of the detail, correction 8). Null = illustration only. */
        val photoAsset: String? = null,
    ) {
        fun displayName(): String =
            if (Locale.getDefault().language == "pt") namePt else nameEn

        fun displayDuration(): String =
            if (Locale.getDefault().language == "pt") durationPt else durationEn

        fun displayDestination(): String =
            if (Locale.getDefault().language == "pt") destinationPt else destinationEn
    }

    val ALL: List<HistoricObject> = listOf(
        HistoricObject(
            "sputnik", "Sputnik 1", "Sputnik 1", listOf("Sputnik"),
            "1957", R.string.a5hist_sputnik_desc, R.string.a5hist_sputnik_hist, "83.6 kg", "58 cm de diâmetro", "4 out 1957 – 4 jan 1958", "4 Oct 1957 – 4 Jan 1958", "Órbita terrestre", "Earth orbit", Visual.SPUTNIK,
            // Real photo: full-scale mockup at the Paris Air Show, 1975 (NASA S76-22361). The real Sputnik 1 burned up in 1958; no NASA photo of the original in flight exists.
            photoAsset = "photos/hist_sputnik.jpg",
        ),
        HistoricObject(
            "apollo11", "Apollo 11", "Apollo 11", listOf("Apollo"),
            "1969", R.string.a5hist_apollo11_desc, R.string.a5hist_apollo11_hist, "≈45 t (módulo de comando + módulo lunar)", "Módulo lunar: 7 m de altura", "16–24 jul 1969 (8 dias)", "16–24 Jul 1969 (8 days)", "Lua", "the Moon", Visual.APOLLO11,
            photoAsset = "photos/hist_apollo11.jpg",
        ),
        HistoricObject(
            "voyager1", "Voyager 1", "Voyager 1", listOf("Voyager"),
            "1977", R.string.a5hist_voyager_desc, R.string.a5hist_voyager_hist, "825.5 kg", "Antena: 3.7 m de diâmetro", "1977 – (ativa)", "1977 – (still flying)", "Espaço interestelar", "Interstellar space", Visual.VOYAGER,
            // Real photo: Voyager 2 — the identical twin spacecraft — at Kennedy Space Center, August 1977 (NASA/JPL-Caltech/KSC PIA21743). No archival NASA photo of Voyager 1 itself was found in the library search.
            photoAsset = "photos/hist_voyager.jpg",
        ),
        HistoricObject(
            "saturnv", "Saturno V", "Saturn V", listOf("Saturno 5", "Saturn 5"),
            "1967–1973", R.string.a5hist_saturnv_desc, R.string.a5hist_saturnv_hist, "2 970 t (abastecido)", "111 m de altura × 10.1 m de diâmetro", "1967–1973 (13 lançamentos)", "1967–1973 (13 launches)", "Lua", "the Moon", Visual.SATURN_V,
            photoAsset = "photos/hist_saturnv.jpg",
        ),
        HistoricObject(
            "shuttle", "Ônibus Espacial", "Space Shuttle", listOf("Shuttle", "Onibus Espacial"),
            "1981–2011", R.string.a5hist_shuttle_desc, R.string.a5hist_shuttle_hist, "≈78 t (orbitador vazio)", "37.2 m de comprimento × 23.8 m de envergadura", "1981–2011 (135 missões)", "1981–2011 (135 missions)", "Órbita terrestre baixa", "Low Earth orbit", Visual.SHUTTLE,
            photoAsset = "photos/hist_shuttle.jpg",
        ),
        HistoricObject(
            "cassini", "Sonda Cassini", "Cassini", listOf("Cassini-Huygens"),
            "1997–2017", R.string.a5hist_cassini_desc, R.string.a5hist_cassini_hist, "5 712 kg (no lançamento)", "6.8 m de altura; 11 m com o braço do magnetômetro", "1997–2017 (20 anos)", "1997–2017 (20 years)", "Saturno", "Saturn", Visual.CASSINI,
            photoAsset = "photos/hist_cassini.jpg",
        ),
        HistoricObject(
            "webb", "Telescópio James Webb", "James Webb Space Telescope",
            listOf("James Webb", "Webb", "JWST"),
            "2021", R.string.a5hist_webb_desc, R.string.a5hist_webb_hist, "6 500 kg", "Espelho: 6.5 m; sunshield: 21.2 × 14.2 m", "2021 – (ativo)", "2021 – (active)", "Ponto L2 (1.5 milhão de km)", "Sun–Earth L2 (1.5 million km)", Visual.WEBB,
            photoAsset = "photos/hist_webb.jpg",
        ),
    )

    fun byId(id: String): HistoricObject? = ALL.firstOrNull { it.id == id }
}
