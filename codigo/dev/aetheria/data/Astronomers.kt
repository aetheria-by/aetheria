package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R

/**
 * People of astronomy (13.8.14): searchable only, NEVER on the sky chart,
 * the Messier catalogue or the pointer — they are history, not sky objects.
 * Each figure has a procedural 2D figure (see [AstronomerVisual] in the
 * search screen) and a short description. Names are proper nouns and are
 * not translated; descriptions live in the string files (default English,
 * pt-BR).
 */
object Astronomers {

    /** Which procedural figure to draw for this person. */
    enum class Visual {
        GALILEO, COPERNICUS, KEPLER, NEWTON, HUBBLE, SAGAN, RUBIN, LEAVITT,
        EINSTEIN, HAWKING, TYCHO, CAROLINE, PAYNE, CANNON, MITCHELL, BELL,
    }

    data class Figure(
        val id: String,
        val name: String,
        /** Extra search spellings (English variants, surnames). */
        val aliases: List<String>,
        /** Life dates, as shown ("1564–1642"). */
        val dates: String,
        /** One-sentence summary (search list + detail intro). */
        @StringRes val descriptionRes: Int,
        /** Biography: a few sentences on the life and context (detail screen). */
        @StringRes val bioRes: Int,
        /** Main contributions, one per line (detail screen). */
        @StringRes val contributionsRes: Int,
        val visual: Visual,
        /** Real portrait, asset in `photos/`, null when no verified good photo exists yet. */
        val photoAsset: String? = null,
    )

    val ALL: List<Figure> = listOf(
        Figure(
            "galileo", "Galileu Galilei", listOf("Galileo", "Galileo Galilei"),
            "1564–1642", R.string.a5fig_galileo_desc, R.string.a5fig_galileo_bio, R.string.a5fig_galileo_contrib, Visual.GALILEO, photoAsset = "photos/figure_galileo.jpg",
        ),
        Figure(
            "copernicus", "Nicolau Copérnico", listOf("Copernicus", "Nicolaus Copernicus", "Copérnico"),
            "1473–1543", R.string.a5fig_copernicus_desc, R.string.a5fig_copernicus_bio, R.string.a5fig_copernicus_contrib, Visual.COPERNICUS, photoAsset = "photos/figure_copernicus.jpg",
        ),
        Figure(
            "kepler", "Johannes Kepler", listOf("Kepler"),
            "1571–1630", R.string.a5fig_kepler_desc, R.string.a5fig_kepler_bio, R.string.a5fig_kepler_contrib, Visual.KEPLER, photoAsset = "photos/figure_kepler.jpg",
        ),
        Figure(
            "newton", "Isaac Newton", listOf("Newton"),
            "1643–1727", R.string.a5fig_newton_desc, R.string.a5fig_newton_bio, R.string.a5fig_newton_contrib, Visual.NEWTON, photoAsset = "photos/figure_newton.jpg",
        ),
        Figure(
            "hubble", "Edwin Hubble", listOf("Hubble"),
            "1889–1953", R.string.a5fig_hubble_desc, R.string.a5fig_hubble_bio, R.string.a5fig_hubble_contrib, Visual.HUBBLE, photoAsset = "photos/figure_hubble.jpg",
        ),
        Figure(
            "sagan", "Carl Sagan", listOf("Sagan"),
            "1934–1996", R.string.a5fig_sagan_desc, R.string.a5fig_sagan_bio, R.string.a5fig_sagan_contrib, Visual.SAGAN, photoAsset = "photos/figure_sagan.jpg",
        ),
        Figure(
            "rubin", "Vera Rubin", listOf("Rubin"),
            "1928–2016", R.string.a5fig_rubin_desc, R.string.a5fig_rubin_bio, R.string.a5fig_rubin_contrib, Visual.RUBIN, photoAsset = "photos/figure_rubin.jpg",
        ),
        Figure(
            "leavitt", "Henrietta Leavitt", listOf("Leavitt"),
            "1868–1921", R.string.a5fig_leavitt_desc, R.string.a5fig_leavitt_bio, R.string.a5fig_leavitt_contrib, Visual.LEAVITT, photoAsset = "photos/figure_leavitt.jpg",
        ),
        Figure(
            "einstein", "Albert Einstein", listOf("Einstein"),
            "1879–1955", R.string.a5fig_einstein_desc, R.string.a5fig_einstein_bio, R.string.a5fig_einstein_contrib, Visual.EINSTEIN, photoAsset = "photos/figure_einstein.jpg",
        ),
        Figure(
            "hawking", "Stephen Hawking", listOf("Hawking"),
            "1942–2018", R.string.a5fig_hawking_desc, R.string.a5fig_hawking_bio, R.string.a5fig_hawking_contrib, Visual.HAWKING, photoAsset = "photos/figure_hawking.jpg",
        ),
        Figure(
            "tycho", "Tycho Brahe", listOf("Tycho", "Brahe"),
            "1546–1601", R.string.a5fig_tycho_desc, R.string.a5fig_tycho_bio, R.string.a5fig_tycho_contrib, Visual.TYCHO, photoAsset = "photos/figure_tycho.jpg",
        ),
        Figure(
            "caroline", "Caroline Herschel", listOf("Herschel", "Caroline"),
            "1750–1848", R.string.a5fig_caroline_desc, R.string.a5fig_caroline_bio, R.string.a5fig_caroline_contrib, Visual.CAROLINE, photoAsset = "photos/figure_caroline.jpg",
        ),
        Figure(
            "payne", "Cecilia Payne-Gaposchkin", listOf("Payne", "Payne-Gaposchkin", "Cecilia Payne"),
            "1900–1979", R.string.a5fig_payne_desc, R.string.a5fig_payne_bio, R.string.a5fig_payne_contrib, Visual.PAYNE, photoAsset = "photos/figure_payne.jpg",
        ),
        Figure(
            "cannon", "Annie Jump Cannon", listOf("Cannon", "Annie Cannon"),
            "1863–1941", R.string.a5fig_cannon_desc, R.string.a5fig_cannon_bio, R.string.a5fig_cannon_contrib, Visual.CANNON, photoAsset = "photos/figure_cannon.jpg",
        ),
        Figure(
            "mitchell", "Maria Mitchell", listOf("Mitchell", "Maria"),
            "1818–1889", R.string.a5fig_mitchell_desc, R.string.a5fig_mitchell_bio, R.string.a5fig_mitchell_contrib, Visual.MITCHELL, photoAsset = "photos/figure_mitchell.jpg",
        ),
        Figure(
            "bell", "Jocelyn Bell Burnell", listOf("Bell Burnell", "Bell", "Jocelyn Bell"),
            "1943–", R.string.a5fig_bell_desc, R.string.a5fig_bell_bio, R.string.a5fig_bell_contrib, Visual.BELL, photoAsset = "photos/figure_bell.jpg",
        ),
    )

    fun byId(id: String): Figure? = ALL.firstOrNull { it.id == id }
}
