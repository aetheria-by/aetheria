package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R

/**
 * Bright-star chart data: the stars the chart draws, and the stick figures
 * of the 16 constellations the app already knows (same set as [DeepSky]).
 *
 * Positions are J2000 RA/Dec in degrees, magnitudes are visual magnitudes
 * (standard values, e.g. Yale Bright Star Catalogue). The chart only needs
 * them to about half a degree — it is a guide for finding things in the
 * sky, not an ephemeris. Only the brightest stars are listed (roughly
 * magnitude 3.7 and brighter); the figures use the principal stars of each
 * constellation.
 *
 * Distances, spectral types, temperatures, radii and luminosities are
 * standard catalogue values (SIMBAD / Yale Bright Star Catalogue), rounded
 * and approximate; a null means the value is not confidently known for that
 * star, never an invented one. Temperatures are effective temperatures in
 * kelvin, radii and luminosities in solar units.
 *
 * The chart draws ONLY thin lines connecting the stars, plus labels — no
 * mythological figure drawings and no photo background (the decision,
 * 2026-12-06).
 *
 * Confirmed planets ([confirmedPlanets]) come from the NASA Exoplanet
 * Archive: only confirmed planets, never candidates or refuted claims.
 * Sirius has none confirmed; Fomalhaut b was refuted (a dust cloud, not a
 * planet); Aldebaran b is an unconfirmed candidate; Vega has none
 * confirmed; Rigil Kentaurus has none — the planets of the Alpha Centauri
 * system orbit Proxima Centauri, a different star, not Alpha Centauri A.
 * Only Pollux and Ain, of the stars in this table, have a confirmed planet.
 */
object SkyChart {

    /**
     * A chart star. [name] is a proper noun, the same in every language.
     * [distanceLy], [spectralType], [tempK], [radiusSolar] and
     * [luminositySolar] are standard values, null when not confidently known.
     * [constellation] is the Latin constellation name (same in every language).
     */
    data class Star(
        val name: String,
        val raDeg: Double,
        val decDeg: Double,
        val mag: Double,
        val distanceLy: Double? = null,
        val spectralType: String? = null,
        val constellation: String,
        val tempK: Double? = null,
        val radiusSolar: Double? = null,
        val luminositySolar: Double? = null,
    )

    val stars: List<Star> = listOf(
        Star("Sirius", 101.29, -16.72, -1.46, 8.6, "A1V", "Canis Major", 9940.0, 1.71, 25.0),
        Star("Canopus", 95.99, -52.70, -0.74, 310.0, "A9II", "Carina", 7400.0, 71.0, 13600.0),
        Star("Rigil Kentaurus", 219.90, -60.83, -0.27, 4.37, "G2V", "Centaurus", 5790.0, 1.22, 1.52),
        Star("Arcturus", 213.92, 19.18, -0.05, 37.0, "K1.5III", "Boötes", 4290.0, 26.0, 170.0),
        Star("Vega", 279.23, 38.78, 0.03, 25.0, "A0V", "Lyra", 9600.0, 2.36, 40.0),
        Star("Capella", 79.17, 45.99, 0.08, 43.0, "G8III", "Auriga", 4900.0, 12.0, 79.0),
        Star("Rigel", 78.63, -8.20, 0.13, 860.0, "B8Ia", "Orion", 12100.0, 79.0, 120000.0),
        Star("Procyon", 114.83, 5.22, 0.34, 11.5, "F5IV-V", "Canis Minor", 6530.0, 2.05, 6.9),
        Star("Achernar", 24.43, -57.24, 0.46, 139.0, "B6Vep", "Eridanus", 15000.0, 7.3, 3150.0),
        Star("Betelgeuse", 88.79, 7.41, 0.50, 640.0, "M2Iab", "Orion", 3600.0, 640.0, 140000.0),
        Star("Hadar", 210.96, -60.37, 0.61, 390.0, "B1III", "Centaurus", 25000.0, 8.7, 41700.0),
        Star("Acrux", 186.65, -63.10, 0.76, 320.0, "B0.5IV", "Crux", 28000.0, 7.8, 25000.0),
        Star("Altair", 297.70, 8.87, 0.77, 17.0, "A7V", "Aquila", 7550.0, 1.6, 10.6),
        Star("Aldebaran", 68.98, 16.51, 0.86, 65.0, "K5III", "Taurus", 3910.0, 44.0, 440.0),
        Star("Antares", 247.35, -26.43, 0.96, 550.0, "M1.5Iab", "Scorpius", 3660.0, 680.0, 75000.0),
        Star("Spica", 201.30, -11.16, 0.97, 250.0, "B1III-IV", "Virgo", 25400.0, 7.4, 20500.0),
        Star("Pollux", 116.33, 28.03, 1.14, 34.0, "K0III", "Gemini", 4660.0, 8.8, 32.0),
        Star("Fomalhaut", 344.41, -29.62, 1.16, 25.0, "A3V", "Piscis Austrinus", 8590.0, 1.84, 16.6),
        Star("Deneb", 310.36, 45.28, 1.25, 2600.0, "A2Ia", "Cygnus", 8520.0, 203.0, 196000.0),
        Star("Mimosa", 191.93, -59.69, 1.25, 280.0, "B0.5III", "Crux", 27000.0, 8.4, 34000.0),
        Star("Regulus", 152.09, 11.97, 1.35, 79.0, "B8IV", "Leo", 12460.0, 3.5, 360.0),
        Star("Adhara", 104.66, -28.97, 1.50, 430.0, "B2II", "Canis Major", 22500.0, 13.9, 38000.0),
        Star("Castor", 113.65, 31.89, 1.58, 51.0, "A1V", "Gemini", 10300.0, 2.4, 30.0),
        Star("Shaula", 263.40, -37.10, 1.63, 570.0, "B1.5IV", "Scorpius", 25000.0, 8.8, null),
        Star("Gacrux", 187.79, -57.11, 1.63, 88.0, "M3.5III", "Crux", 3620.0, 84.0, 1500.0),
        Star("Bellatrix", 81.28, 6.35, 1.64, 250.0, "B2III", "Orion", 22000.0, 5.8, 9210.0),
        Star("Elnath", 81.57, 28.61, 1.65, 130.0, "B7III", "Taurus", 13600.0, 4.6, 700.0),
        Star("Alnilam", 84.05, -1.20, 1.69, 2000.0, "B0Ia", "Orion", 27000.0, 28.0, 375000.0),
        Star("Alnitak", 85.19, -1.94, 1.77, null, "O9.5Iab", "Orion", 29500.0, 20.0, 100000.0),
        Star("Alioth", 193.51, 55.96, 1.77, 83.0, "A1III", "Ursa Major", 9400.0, 4.1, 102.0),
        Star("Dubhe", 165.93, 61.75, 1.79, 123.0, "K0III", "Ursa Major", 4660.0, 17.0, 300.0),
        Star("Kaus Australis", 276.04, -34.38, 1.79, 140.0, "B9.5III", "Sagittarius", 13300.0, 6.8, 900.0),
        Star("Wezen", 107.10, -26.31, 1.82, 1800.0, "F8Ia", "Canis Major", 6200.0, 215.0, 82000.0),
        Star("Alkaid", 206.89, 49.31, 1.86, 104.0, "B3V", "Ursa Major", 16900.0, 3.4, 600.0),
        Star("Sargas", 264.33, -43.02, 1.87, 300.0, "F0II", "Scorpius", 7200.0, 20.0, 1200.0),
        Star("Alhena", 99.06, 16.40, 1.93, 110.0, "A0IV", "Gemini", 9260.0, 4.9, 160.0),
        Star("Mirzam", 95.68, -17.96, 1.98, 500.0, "B1II-III", "Canis Major", 24500.0, 10.0, 26000.0),
        Star("Polaris", 37.95, 89.26, 1.98, 433.0, "F7Ib", "Ursa Minor", 6015.0, 46.0, 2500.0),
        Star("Hamal", 31.79, 23.46, 2.00, 66.0, "K2III", "Aries", 4480.0, 15.0, 90.0),
        Star("Nunki", 283.52, -26.30, 2.05, 220.0, "B2.5V", "Sagittarius", 20000.0, 6.8, null),
        Star("Menkent", 211.67, -36.37, 2.06, 60.0, "K0III", "Centaurus", 4700.0, 12.0, 70.0),
        Star("Alpheratz", 2.10, 29.09, 2.07, 97.0, "B8IV", "Andromeda", 13800.0, 2.7, 200.0),
        Star("Mirach", 17.72, 35.62, 2.07, 200.0, "M0III", "Andromeda", 3800.0, 86.0, 1900.0),
        Star("Kochab", 222.68, 74.16, 2.07, 130.0, "K4III", "Ursa Minor", 4400.0, 42.0, 400.0),
        Star("Algieba", 154.99, 19.84, 2.08, 130.0, "K0III", "Leo", 4500.0, 23.0, 300.0),
        Star("Saiph", 86.94, -9.67, 2.09, 650.0, "B0.5Ia", "Orion", 26500.0, 22.0, 56000.0),
        Star("Denebola", 177.26, 14.57, 2.11, 36.0, "A3V", "Leo", 8500.0, 1.7, 12.0),
        Star("Almach", 30.98, 42.33, 2.10, 350.0, "K3IIb", "Andromeda", 4200.0, 70.0, 1500.0),
        Star("Mintaka", 83.00, -0.30, 2.23, 1200.0, "O9.5II", "Orion", 29500.0, 16.0, 190000.0),
        Star("Mizar", 200.98, 54.93, 2.23, 83.0, "A2V", "Ursa Major", 9500.0, 2.4, 30.0),
        Star("Sadr", 305.56, 40.26, 2.23, 1800.0, "F8Iab", "Cygnus", 6100.0, 180.0, 65000.0),
        Star("Schedar", 10.13, 56.54, 2.24, 230.0, "K0III", "Cassiopeia", 4600.0, 42.0, 600.0),
        Star("Caph", 2.29, 59.15, 2.27, 54.0, "F2III", "Cassiopeia", 7000.0, 4.3, 60.0),
        Star("Dschubba", 240.08, -22.62, 2.32, 400.0, "B0.5IV", "Scorpius", 28000.0, 5.0, 14000.0),
        Star("Merak", 165.46, 56.38, 2.37, 79.0, "A1V", "Ursa Major", 9480.0, 3.0, 70.0),
        Star("Scheat", 345.94, 28.05, 2.42, 200.0, "M2.5II-III", "Pegasus", 3600.0, 95.0, 1500.0),
        Star("Phecda", 178.46, 53.69, 2.44, 84.0, "A0V", "Ursa Major", 9500.0, 3.0, 70.0),
        Star("Megrez", 183.86, 57.03, 3.31, 81.0, "A3V", "Ursa Major", 9500.0, 2.0, 20.0),
        Star("Aludra", 111.19, -29.30, 2.45, null, "B5Ia", "Canis Major", 13500.0, 30.0, 100000.0),
        Star("Gienah Cygni", 311.55, 33.97, 2.46, 150.0, "K0III", "Cygnus", 4750.0, 12.0, 80.0),
        Star("Gamma Cassiopeiae", 14.18, 60.72, 2.47, 550.0, "B0.5IVe", "Cassiopeia", 25000.0, 10.0, 34000.0),
        Star("Markab", 346.19, 15.21, 2.48, 130.0, "B9V", "Pegasus", 9800.0, 4.5, 180.0),
        Star("Zosma", 168.53, 20.52, 2.56, 58.0, "A4V", "Leo", 8300.0, 2.2, 20.0),
        Star("Ascella", 285.65, -29.89, 2.60, 90.0, null, "Sagittarius", 8500.0, null, null),
        Star("Girtab", 265.62, -39.03, 2.62, 460.0, "B1.5III", "Scorpius", 25000.0, 7.0, null),
        Star("Ruchbah", 21.45, 60.24, 2.68, 100.0, "A5III", "Cassiopeia", 7600.0, 3.5, 100.0),
        Star("Lesath", 262.69, -37.30, 2.69, 500.0, "B2IV", "Scorpius", 22000.0, 7.0, null),
        Star("Tarazed", 296.56, 10.61, 2.72, 270.0, "K3II", "Aquila", 4100.0, 54.0, 700.0),
        Star("Kaus Media", 275.25, -29.79, 2.72, 360.0, "K2III", "Sagittarius", 4200.0, 36.0, 500.0),
        Star("Porrima", 190.42, -1.45, 2.74, 38.0, "F0V", "Virgo", 7000.0, 2.4, 20.0),
        Star("Jabbah", 243.00, -19.46, 2.78, 400.0, "B2IV", "Scorpius", 22000.0, 6.0, null),
        Star("Imai", 183.79, -58.75, 2.79, 350.0, "B2IV", "Crux", 24000.0, 6.0, null),
        Star("Kaus Borealis", 276.99, -25.42, 2.82, 80.0, "K1III", "Sagittarius", 4800.0, 12.0, 80.0),
        Star("Tau Scorpii", 248.98, -28.22, 2.82, 470.0, "B0V", "Scorpius", 30000.0, 6.0, null),
        Star("Vindemiatrix", 195.54, 10.95, 2.83, 110.0, "G8III", "Virgo", 5000.0, 12.0, 80.0),
        Star("Algenib", 3.31, 15.18, 2.84, 390.0, "B2IV", "Pegasus", 21000.0, 4.5, 7000.0),
        Star("Delta Cygni", 296.16, 45.13, 2.87, 170.0, "B9.5III", "Cygnus", 9800.0, 5.0, 200.0),
        Star("Tejat", 95.74, 22.51, 2.87, 200.0, "M3III", "Gemini", 3600.0, 80.0, 1500.0),
        Star("Pi Scorpii", 239.71, -26.11, 2.89, 500.0, "B1V", "Scorpius", 24000.0, 7.0, null),
        Star("Sigma Scorpii", 245.30, -25.59, 2.89, 600.0, "B1III", "Scorpius", 26000.0, 8.0, null),
        Star("Muhlifain", 190.38, -48.96, 2.89, 130.0, "A0IV", "Centaurus", 10000.0, 3.5, 100.0),
        Star("Auva", 193.90, 3.40, 2.92, 290.0, "M3III", "Virgo", 3800.0, 50.0, 800.0),
        Star("Zeta Tauri", 84.41, 21.14, 2.97, 440.0, "B4III", "Taurus", 15000.0, 5.0, 700.0),
        Star("Alnasl", 271.45, -30.42, 2.98, 100.0, "K0III", "Sagittarius", 4600.0, 10.0, 60.0),
        Star("Pherkad", 230.24, 71.83, 3.00, 480.0, "A3II", "Ursa Minor", 8600.0, 6.0, null),
        Star("Furud", 95.08, -30.06, 3.02, 360.0, "B2.5V", "Canis Major", 20000.0, 5.0, null),
        Star("Mebsuta", 100.98, 25.16, 3.06, 840.0, "G8Ib", "Gemini", 4700.0, 35.0, 800.0),
        Star("Albireo", 292.69, 27.96, 3.18, 430.0, "K3II", "Cygnus", 4200.0, 55.0, 1200.0),
        Star("Phi Sagittarii", 281.41, -27.01, 3.17, 240.0, "B8III", "Sagittarius", 13500.0, 5.0, 800.0),
        Star("Rasalas", 147.99, 26.01, 3.24, 130.0, "K2III", "Leo", 4600.0, 14.0, 100.0),
        Star("Sulafat", 284.74, 32.69, 3.26, null, "B9III", "Lyra", 11000.0, 5.0, null),
        Star("Tau Sagittarii", 286.74, -27.58, 3.32, 120.0, "K1III", "Sagittarius", 4700.0, 11.0, 70.0),
        Star("Segin", 28.26, 63.67, 3.38, null, "B3V", "Cassiopeia", 16000.0, 6.0, null),
        Star("Chertan", 168.56, 15.43, 3.43, 180.0, "A2V", "Leo", 9300.0, 3.2, 90.0),
        Star("Adhafera", 154.17, 23.42, 3.43, 260.0, "F0III", "Leo", 7200.0, 5.0, 200.0),
        Star("Sheliak", 282.52, 33.35, 3.52, 960.0, "B8II", "Lyra", 12000.0, 15.0, null),
        Star("Wasat", 110.03, 21.98, 3.53, 100.0, "F0IV", "Gemini", 7000.0, 2.4, 20.0),
        Star("Ain", 66.84, 19.18, 3.53, 160.0, "K0III", "Taurus", 4900.0, 12.0, 80.0),
        Star("Ginan", 185.74, -60.41, 3.59, 50.0, "K1III", "Crux", 4200.0, 12.0, 70.0),
        Star("Zavijava", 177.69, 1.76, 3.59, 36.0, "F9V", "Virgo", 6100.0, 1.7, 3.0),
        Star("Gamma Tauri", 64.95, 15.63, 3.65, 160.0, "K0III", "Taurus", 4900.0, 12.0, 80.0),
        Star("Alshain", 298.83, 6.41, 3.71, 45.0, "G8IV", "Aquila", 5100.0, 3.0, 10.0),
        // Zaniah (Eta Virginis, A2V, 246 ly): the star the Virgo figure
        // needs — "Porrima to Zaniah to Zavijava" was silently dropped
        // (star() returned null) because it was missing from this table,
        // leaving the figure with only 3 of its 5 segments.
        Star("Zaniah", 184.98, -0.67, 3.89, 246.0, "A2V", "Virgo", 9300.0, null, 130.0),
    )

    private val byName: Map<String, Star> = stars.associateBy { it.name }

    /**
     * Confirmed planets per star (NASA Exoplanet Archive), by star name.
     * Only stars with a confirmed planet are listed; every other star in the
     * table has none confirmed. Pollux b (Thestias, 2006) and Ain b
     * (Amateru, 2007) are the only confirmed planets among these stars.
     */
    val confirmedPlanets: Map<String, List<String>> = mapOf(
        "Pollux" to listOf("Thestias (Pollux b)"),
        "Ain" to listOf("Amateru (Ain b)"),
    )

    /** Confirmed planet names for [starName], empty when none are confirmed. */
    fun planetsOf(starName: String): List<String> = confirmedPlanets[starName].orEmpty()

    /**
     * The two supermassive black holes on the chart, drawn as special
     * markers (EHT style: black shadow + thick bright photon ring, one side
     * brighter, soft orange glow — never a thin disc). Both are invisible to
     * the naked eye. Sagittarius A* sits at the Milky Way centre, so it
     * replaces the old separate "Milky Way" label at the same position.
     * Masses in solar masses; distances in light-years (standard values).
     */
    data class BlackHole(
        val name: String,
        val raDeg: Double,
        val decDeg: Double,
        val constellation: String,
        /** Host galaxy (string resource: the Milky Way name is translated). */
        @StringRes val galaxyRes: Int,
        /** Mass in solar masses. */
        val massSolar: Double,
        val distanceLy: Double,
        /** Real photo URL, null when there is none (both black holes have one now: EHT). */
        val photoUrl: String?,
    )

    val blackHoles: List<BlackHole> = listOf(
        BlackHole(
            "Sagittarius A*", 266.4168, -29.0078, "Sagittarius", R.string.a3ptr_milky_way, 4_300_000.0, 26_000.0,
            // Event Horizon Telescope image, Wikimedia Commons
            // ("EHT Sagittarius A black hole.tif").
            "https://commons.wikimedia.org/wiki/File:EHT_Sagittarius_A_black_hole.tif",
        ),
        BlackHole(
            "M87*", 187.7059, 12.3911, "Virgo", R.string.a5chart_galaxy_m87, 6_500_000_000.0, 55_000_000.0,
            // Event Horizon Telescope image, Wikimedia Commons
            // ("Black hole - Messier 87 crop max res.jpg", 1024 px thumb).
            // Hash path 4/4f verified against the file's MD5.
            "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4f/Black_hole_-_Messier_87_crop_max_res.jpg/1024px-Black_hole_-_Messier_87_crop_max_res.jpg",
        ),
    )

    /**
     * Bright quasars (verified: Wikipedia / SIMBAD). 3C 273 is the first
     * quasar identified and the optically brightest in the sky (V 12.9);
     * 3C 48 was the second recognised (V 16.2). Distances are light-travel
     * distances in billions of light-years.
     */
    data class Quasar(
        val name: String,
        val raDeg: Double,
        val decDeg: Double,
        val constellation: String,
        val magnitude: Double,
        val distanceGly: Double,
        val redshift: Double,
    )

    val quasars: List<Quasar> = listOf(
        Quasar("3C 273", 187.278, 2.0525, "Virgo", 12.9, 2.44, 0.158),
        Quasar("3C 48", 24.421, 33.159, "Triangulum", 16.2, 3.9, 0.367),
    )

    /** A constellation stick figure: pairs of star names joined by a thin line. */
    data class Figure(val constellation: DeepSky.Constellation, val segments: List<Pair<String, String>>)

    val figures: List<Figure> = DeepSky.constellations.map { c ->
        val segs: List<Pair<String, String>> = when (c.anchorStar) {
            "Betelgeuse" -> listOf(
                "Betelgeuse" to "Alnitak", "Bellatrix" to "Mintaka",
                "Alnitak" to "Alnilam", "Alnilam" to "Mintaka",
                "Alnitak" to "Saiph", "Mintaka" to "Rigel",
            )
            "Dubhe" -> listOf(
                "Dubhe" to "Merak", "Merak" to "Phecda", "Phecda" to "Megrez",
                "Megrez" to "Dubhe", "Megrez" to "Alioth", "Alioth" to "Mizar",
                "Mizar" to "Alkaid",
            )
            "Polaris" -> listOf("Polaris" to "Kochab", "Kochab" to "Pherkad")
            "Schedar" -> listOf(
                "Caph" to "Schedar", "Schedar" to "Gamma Cassiopeiae",
                "Gamma Cassiopeiae" to "Ruchbah", "Ruchbah" to "Segin",
            )
            "Deneb" -> listOf(
                "Deneb" to "Sadr", "Sadr" to "Albireo",
                "Delta Cygni" to "Sadr", "Sadr" to "Gienah Cygni",
            )
            "Vega" -> listOf(
                "Vega" to "Sheliak", "Vega" to "Sulafat", "Sheliak" to "Sulafat",
            )
            "Altair" -> listOf("Tarazed" to "Altair", "Altair" to "Alshain")
            "Antares" -> listOf(
                "Jabbah" to "Dschubba", "Dschubba" to "Pi Scorpii",
                "Pi Scorpii" to "Sigma Scorpii", "Sigma Scorpii" to "Antares",
                "Antares" to "Tau Scorpii", "Tau Scorpii" to "Shaula",
                "Shaula" to "Lesath", "Lesath" to "Girtab", "Girtab" to "Sargas",
            )
            "Kaus Australis" -> listOf(
                "Kaus Borealis" to "Kaus Media", "Kaus Media" to "Nunki",
                "Nunki" to "Ascella", "Ascella" to "Alnasl",
                "Alnasl" to "Kaus Australis", "Kaus Australis" to "Kaus Borealis",
            )
            "Rigil Kentaurus" -> listOf(
                "Hadar" to "Rigil Kentaurus",
                "Menkent" to "Muhlifain", "Muhlifain" to "Hadar",
            )
            "Acrux" -> listOf("Gacrux" to "Acrux", "Mimosa" to "Imai")
            "Pollux" -> listOf(
                "Castor" to "Pollux", "Castor" to "Mebsuta", "Mebsuta" to "Alhena",
                "Pollux" to "Wasat", "Wasat" to "Alhena",
            )
            "Aldebaran" -> listOf(
                "Aldebaran" to "Ain", "Ain" to "Gamma Tauri",
                "Aldebaran" to "Elnath", "Elnath" to "Zeta Tauri",
            )
            "Regulus" -> listOf(
                "Regulus" to "Adhafera", "Adhafera" to "Rasalas",
                "Regulus" to "Algieba", "Algieba" to "Chertan",
                "Chertan" to "Zosma", "Zosma" to "Denebola",
            )
            "Spica" -> listOf(
                "Spica" to "Porrima", "Porrima" to "Auva", "Auva" to "Vindemiatrix",
                "Porrima" to "Zaniah", "Zaniah" to "Zavijava",
            )
            "Sirius" -> listOf(
                "Sirius" to "Mirzam", "Sirius" to "Adhara",
                "Adhara" to "Wezen", "Wezen" to "Aludra", "Sirius" to "Furud",
            )
            else -> emptyList()
        }
        Figure(c, segs)
    }

    /** Star by name, for resolving figure segments. */
    fun star(name: String): Star? = byName[name]

    /**
     * Distinct stars per constellation figure, precomputed once: the
     * chart model used to rebuild this set (flatMap + toSet over the
     * segments) for every figure on every drag frame, although it never
     * depends on the viewport — and the search needs the same count for
     * a constellation hit. Keyed by the constellation itself.
     */
    val figureStarCounts: Map<DeepSky.Constellation, Int> = figures.associate { fig ->
        fig.constellation to fig.segments.flatMap { listOf(it.first, it.second) }.toSet().size
    }
}
