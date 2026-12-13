package dev.aetheria.data

import dev.aetheria.L
import dev.aetheria.data.DeepSky.Equipment as Eq
import dev.aetheria.data.DeepSky.Kind as Kind
import java.text.Normalizer
import java.util.Locale

/**
 * The full Messier catalogue, M1–M110.
 *
 * Standard J2000 catalogue values (RA/Dec, visual magnitude, largest angular
 * size) — approximate, as in [DeepSky] and [SkyChart]: good to about half a
 * degree, a guide for finding things in the sky, not an ephemeris. Sources:
 * the standard Messier catalogue values (SEDS / messier.obspm.fr).
 *
 * [DeepSky.Kind] has only NEBULA / CLUSTER / GALAXY / CONSTELLATION, so
 * planetary nebulae and supernova remnants are NEBULA here, and globular
 * and open clusters are both CLUSTER. Three objects have no neat kind:
 * M40 is a double star, M24 a star cloud and M73 an asterism — all three
 * are CLUSTER, the nearest available kind. M25's catalogue number is an
 * IC number (IC 4725); M40 has no NGC/IC number, so its [MessierObject.ngc]
 * is empty.
 *
 * [MessierObject.bestMonth] is the month the object transits near midnight,
 * from the documented rule bestMonth = (((raHours + 12) / 2 + 3) % 12) + 1
 * with raHours = raDeg / 15 — computed from RA, not stored per object.
 *
 * [MessierObject.equipment] follows the spirit of [DeepSky.messier]: the
 * 24 objects it already lists keep exactly its equipment value; the rest
 * are mapped the same way (bright and large → naked eye or binoculars,
 * faint or small → telescope, large but very low surface brightness → camera).
 */
object MessierCatalog {

    /** Hubble type (shape) of a galaxy — only meaningful when [kind] is [Kind.GALAXY]. */
    enum class GalaxyType {
        SPIRAL, BARRED_SPIRAL, ELLIPTICAL, LENTICULAR, IRREGULAR,
        /** No reliable type recorded: shown as "Tipo não registado", never guessed. */
        UNKNOWN,
    }

    /** String resource for a galaxy type, e.g. "Espiral barrada". */
    fun galaxyTypeLabel(type: GalaxyType): Int = when (type) {
        GalaxyType.SPIRAL -> dev.aetheria.R.string.a5galaxy_spiral
        GalaxyType.BARRED_SPIRAL -> dev.aetheria.R.string.a5galaxy_barred_spiral
        GalaxyType.ELLIPTICAL -> dev.aetheria.R.string.a5galaxy_elliptical
        GalaxyType.LENTICULAR -> dev.aetheria.R.string.a5galaxy_lenticular
        GalaxyType.IRREGULAR -> dev.aetheria.R.string.a5galaxy_irregular
        GalaxyType.UNKNOWN -> dev.aetheria.R.string.a5galaxy_unknown
    }

    data class MessierObject(
        val designation: String,
        /** NGC number ("NGC 1976"), "IC 4725" for M25, "" for M40 (no NGC/IC number). */
        val ngc: String,
        /** Common name (English proper noun, same in every language), null when the object has none. */
        val commonName: String?,
        val kind: Kind,
        /** Constellation, Latin name as a plain string (same in every language). */
        val constellation: String,
        /** Apparent visual magnitude. */
        val magnitude: Double,
        /** Largest angular size, arcminutes. */
        val sizeArcmin: Double,
        /** J2000 RA/Dec, degrees. */
        val raDeg: Double,
        val decDeg: Double,
        val equipment: Eq,
        /**
         * Hubble type of the galaxy (spiral, barred spiral, elliptical,
         * lenticular, irregular), for [Kind.GALAXY] only; [GalaxyType.UNKNOWN]
         * otherwise. Standard SEDS Hubble types for the 40 Messier galaxies.
         */
        val galaxyType: GalaxyType = GalaxyType.UNKNOWN,
    ) {
        /** Month (1–12) the object transits near midnight, computed from RA (see file header). */
        val bestMonth: Int
            get() {
                val raHours = raDeg / 15.0
                return (((raHours + 12.0) / 2.0 + 3.0) % 12.0).toInt() + 1
            }

        /** "M42 — Orion Nebula", or the designation alone when the object has no common name. */
        val displayName: String get() = commonName?.let { "$designation — $it" } ?: designation
    }

    /** All 110 Messier objects, in catalogue order. One line per object. */
    val ALL: List<MessierObject> = listOf(
        MessierObject("M1", "NGC 1952", "Crab Nebula", Kind.NEBULA, "Taurus", 8.4, 6.0, 83.63, 22.01, Eq.TELESCOPE),
        MessierObject("M2", "NGC 7089", null, Kind.CLUSTER, "Aquarius", 6.5, 16.0, 323.38, -0.82, Eq.BINOCULARS),
        MessierObject("M3", "NGC 5272", null, Kind.CLUSTER, "Canes Venatici", 6.2, 18.0, 205.55, 28.38, Eq.BINOCULARS),
        MessierObject("M4", "NGC 6121", null, Kind.CLUSTER, "Scorpius", 5.6, 26.0, 245.90, -26.52, Eq.BINOCULARS),
        MessierObject("M5", "NGC 5904", null, Kind.CLUSTER, "Serpens", 5.7, 23.0, 229.65, 2.08, Eq.BINOCULARS),
        MessierObject("M6", "NGC 6405", "Butterfly Cluster", Kind.CLUSTER, "Scorpius", 4.2, 25.0, 265.03, -32.22, Eq.NAKED_EYE),
        MessierObject("M7", "NGC 6475", "Ptolemy Cluster", Kind.CLUSTER, "Scorpius", 3.3, 80.0, 268.48, -34.82, Eq.NAKED_EYE),
        MessierObject("M8", "NGC 6523", "Lagoon Nebula", Kind.NEBULA, "Sagittarius", 6.0, 90.0, 270.95, -24.38, Eq.BINOCULARS),
        MessierObject("M9", "NGC 6333", null, Kind.CLUSTER, "Ophiuchus", 7.9, 12.0, 259.80, -24.20, Eq.BINOCULARS),
        MessierObject("M10", "NGC 6254", null, Kind.CLUSTER, "Ophiuchus", 6.6, 20.0, 254.28, -4.10, Eq.BINOCULARS),
        MessierObject("M11", "NGC 6705", "Wild Duck Cluster", Kind.CLUSTER, "Scutum", 5.8, 14.0, 282.78, -6.27, Eq.BINOCULARS),
        MessierObject("M12", "NGC 6218", null, Kind.CLUSTER, "Ophiuchus", 6.1, 18.0, 251.80, -1.95, Eq.BINOCULARS),
        MessierObject("M13", "NGC 6205", "Great Hercules Cluster", Kind.CLUSTER, "Hercules", 5.8, 20.0, 250.43, 36.46, Eq.BINOCULARS),
        MessierObject("M14", "NGC 6402", null, Kind.CLUSTER, "Ophiuchus", 7.6, 12.0, 264.40, -3.25, Eq.BINOCULARS),
        MessierObject("M15", "NGC 7078", null, Kind.CLUSTER, "Pegasus", 6.2, 18.0, 322.50, 12.17, Eq.BINOCULARS),
        MessierObject("M16", "NGC 6611", "Eagle Nebula", Kind.NEBULA, "Serpens", 6.4, 7.0, 274.70, -13.78, Eq.BINOCULARS),
        MessierObject("M17", "NGC 6618", "Omega Nebula", Kind.NEBULA, "Sagittarius", 6.0, 46.0, 275.20, -16.18, Eq.BINOCULARS),
        MessierObject("M18", "NGC 6613", null, Kind.CLUSTER, "Sagittarius", 6.9, 9.0, 274.98, -17.13, Eq.BINOCULARS),
        MessierObject("M19", "NGC 6273", null, Kind.CLUSTER, "Ophiuchus", 7.2, 17.0, 255.65, -26.27, Eq.BINOCULARS),
        MessierObject("M20", "NGC 6514", "Trifid Nebula", Kind.NEBULA, "Sagittarius", 6.3, 28.0, 270.65, -23.03, Eq.BINOCULARS),
        MessierObject("M21", "NGC 6531", null, Kind.CLUSTER, "Sagittarius", 5.9, 13.0, 271.15, -22.50, Eq.BINOCULARS),
        MessierObject("M22", "NGC 6656", null, Kind.CLUSTER, "Sagittarius", 5.1, 32.0, 279.10, -23.90, Eq.BINOCULARS),
        MessierObject("M23", "NGC 6494", null, Kind.CLUSTER, "Sagittarius", 6.9, 27.0, 269.20, -19.02, Eq.BINOCULARS),
        MessierObject("M24", "NGC 6603", "Sagittarius Star Cloud", Kind.CLUSTER, "Sagittarius", 4.6, 90.0, 274.23, -18.50, Eq.BINOCULARS),
        MessierObject("M25", "IC 4725", null, Kind.CLUSTER, "Sagittarius", 4.9, 40.0, 277.90, -19.23, Eq.BINOCULARS),
        MessierObject("M26", "NGC 6694", null, Kind.CLUSTER, "Scutum", 8.0, 15.0, 281.30, -9.38, Eq.TELESCOPE),
        MessierObject("M27", "NGC 6853", "Dumbbell Nebula", Kind.NEBULA, "Vulpecula", 7.5, 8.0, 299.90, 22.72, Eq.TELESCOPE),
        MessierObject("M28", "NGC 6626", null, Kind.CLUSTER, "Sagittarius", 6.8, 11.0, 276.13, -24.87, Eq.BINOCULARS),
        MessierObject("M29", "NGC 6913", null, Kind.CLUSTER, "Cygnus", 6.6, 7.0, 305.98, 38.52, Eq.BINOCULARS),
        MessierObject("M30", "NGC 7099", null, Kind.CLUSTER, "Capricornus", 7.2, 12.0, 325.10, -23.18, Eq.BINOCULARS),
        MessierObject("M31", "NGC 224", "Andromeda Galaxy", Kind.GALAXY, "Andromeda", 3.4, 178.0, 10.68, 41.27, Eq.NAKED_EYE, GalaxyType.SPIRAL),
        MessierObject("M32", "NGC 221", null, Kind.GALAXY, "Andromeda", 8.1, 8.0, 10.68, 40.87, Eq.BINOCULARS, GalaxyType.ELLIPTICAL),
        MessierObject("M33", "NGC 598", "Triangulum Galaxy", Kind.GALAXY, "Triangulum", 5.7, 73.0, 23.48, 30.65, Eq.BINOCULARS, GalaxyType.SPIRAL),
        MessierObject("M34", "NGC 1039", null, Kind.CLUSTER, "Perseus", 5.5, 35.0, 40.50, 42.78, Eq.BINOCULARS),
        MessierObject("M35", "NGC 2168", null, Kind.CLUSTER, "Gemini", 5.3, 28.0, 92.23, 24.33, Eq.BINOCULARS),
        MessierObject("M36", "NGC 1960", null, Kind.CLUSTER, "Auriga", 6.3, 12.0, 84.03, 34.08, Eq.BINOCULARS),
        MessierObject("M37", "NGC 2099", null, Kind.CLUSTER, "Auriga", 6.2, 24.0, 88.10, 32.55, Eq.BINOCULARS),
        MessierObject("M38", "NGC 1912", null, Kind.CLUSTER, "Auriga", 6.4, 21.0, 82.18, 35.83, Eq.BINOCULARS),
        MessierObject("M39", "NGC 7092", null, Kind.CLUSTER, "Cygnus", 4.6, 32.0, 323.05, 48.43, Eq.BINOCULARS),
        MessierObject("M40", "", "Winnecke 4", Kind.CLUSTER, "Ursa Major", 8.4, 1.0, 185.60, 58.08, Eq.TELESCOPE),
        MessierObject("M41", "NGC 2287", null, Kind.CLUSTER, "Canis Major", 4.5, 38.0, 101.50, -20.75, Eq.NAKED_EYE),
        MessierObject("M42", "NGC 1976", "Orion Nebula", Kind.NEBULA, "Orion", 4.0, 85.0, 83.85, -5.45, Eq.NAKED_EYE),
        MessierObject("M43", "NGC 1982", "De Mairan's Nebula", Kind.NEBULA, "Orion", 9.0, 20.0, 83.90, -5.27, Eq.TELESCOPE),
        MessierObject("M44", "NGC 2632", "Beehive Cluster", Kind.CLUSTER, "Cancer", 3.7, 95.0, 130.03, 19.98, Eq.NAKED_EYE),
        MessierObject("M45", "NGC 1432", "Pleiades", Kind.CLUSTER, "Taurus", 1.6, 110.0, 56.75, 24.12, Eq.NAKED_EYE),
        MessierObject("M46", "NGC 2437", null, Kind.CLUSTER, "Puppis", 6.1, 27.0, 115.45, -14.82, Eq.BINOCULARS),
        MessierObject("M47", "NGC 2422", null, Kind.CLUSTER, "Puppis", 4.4, 30.0, 114.15, -14.50, Eq.NAKED_EYE),
        MessierObject("M48", "NGC 2548", null, Kind.CLUSTER, "Hydra", 5.5, 54.0, 123.45, -5.80, Eq.BINOCULARS),
        MessierObject("M49", "NGC 4472", null, Kind.GALAXY, "Virgo", 8.4, 10.0, 187.45, 8.00, Eq.BINOCULARS, GalaxyType.ELLIPTICAL),
        MessierObject("M50", "NGC 2323", null, Kind.CLUSTER, "Monoceros", 5.9, 16.0, 105.65, -8.33, Eq.BINOCULARS),
        MessierObject("M51", "NGC 5194", "Whirlpool Galaxy", Kind.GALAXY, "Canes Venatici", 8.4, 11.0, 202.48, 47.20, Eq.BINOCULARS, GalaxyType.SPIRAL),
        MessierObject("M52", "NGC 7654", null, Kind.CLUSTER, "Cassiopeia", 7.3, 13.0, 351.05, 61.58, Eq.BINOCULARS),
        MessierObject("M53", "NGC 5024", null, Kind.CLUSTER, "Coma Berenices", 7.6, 16.0, 198.23, 18.17, Eq.BINOCULARS),
        MessierObject("M54", "NGC 6715", null, Kind.CLUSTER, "Sagittarius", 7.6, 12.0, 283.78, -30.48, Eq.BINOCULARS),
        MessierObject("M55", "NGC 6809", null, Kind.CLUSTER, "Sagittarius", 7.0, 19.0, 295.00, -30.97, Eq.BINOCULARS),
        MessierObject("M56", "NGC 6779", null, Kind.CLUSTER, "Lyra", 8.3, 7.0, 289.15, 30.18, Eq.TELESCOPE),
        MessierObject("M57", "NGC 6720", "Ring Nebula", Kind.NEBULA, "Lyra", 8.8, 1.4, 283.40, 33.03, Eq.TELESCOPE),
        MessierObject("M58", "NGC 4579", null, Kind.GALAXY, "Virgo", 9.7, 6.0, 189.43, 11.82, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M59", "NGC 4621", null, Kind.GALAXY, "Virgo", 9.8, 5.0, 190.50, 11.65, Eq.TELESCOPE, GalaxyType.ELLIPTICAL),
        MessierObject("M60", "NGC 4649", null, Kind.GALAXY, "Virgo", 8.8, 7.0, 190.93, 11.55, Eq.BINOCULARS, GalaxyType.ELLIPTICAL),
        MessierObject("M61", "NGC 4303", null, Kind.GALAXY, "Virgo", 9.7, 6.0, 185.48, 4.47, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M62", "NGC 6266", null, Kind.CLUSTER, "Ophiuchus", 6.5, 15.0, 255.30, -30.12, Eq.BINOCULARS),
        MessierObject("M63", "NGC 5055", "Sunflower Galaxy", Kind.GALAXY, "Canes Venatici", 8.6, 13.0, 198.95, 42.03, Eq.BINOCULARS, GalaxyType.SPIRAL),
        MessierObject("M64", "NGC 4826", "Black Eye Galaxy", Kind.GALAXY, "Coma Berenices", 8.5, 10.0, 194.18, 21.68, Eq.BINOCULARS, GalaxyType.SPIRAL),
        MessierObject("M65", "NGC 3623", null, Kind.GALAXY, "Leo", 9.3, 10.0, 169.73, 13.08, Eq.BINOCULARS, GalaxyType.BARRED_SPIRAL),
        MessierObject("M66", "NGC 3627", null, Kind.GALAXY, "Leo", 8.9, 9.0, 170.05, 12.98, Eq.BINOCULARS, GalaxyType.BARRED_SPIRAL),
        MessierObject("M67", "NGC 2682", null, Kind.CLUSTER, "Cancer", 6.9, 30.0, 132.60, 11.82, Eq.BINOCULARS),
        MessierObject("M68", "NGC 4590", null, Kind.CLUSTER, "Hydra", 7.8, 12.0, 189.88, -26.75, Eq.BINOCULARS),
        MessierObject("M69", "NGC 6637", null, Kind.CLUSTER, "Sagittarius", 7.6, 10.0, 277.85, -32.35, Eq.BINOCULARS),
        MessierObject("M70", "NGC 6681", null, Kind.CLUSTER, "Sagittarius", 7.9, 8.0, 280.80, -32.28, Eq.BINOCULARS),
        MessierObject("M71", "NGC 6838", null, Kind.CLUSTER, "Sagitta", 8.2, 7.0, 298.45, 18.78, Eq.TELESCOPE),
        MessierObject("M72", "NGC 6981", null, Kind.CLUSTER, "Aquarius", 9.3, 6.0, 313.38, -12.53, Eq.TELESCOPE),
        MessierObject("M73", "NGC 6994", null, Kind.CLUSTER, "Aquarius", 9.0, 3.0, 314.75, -12.63, Eq.TELESCOPE),
        MessierObject("M74", "NGC 628", "Phantom Galaxy", Kind.GALAXY, "Pisces", 9.4, 10.0, 24.18, 15.78, Eq.CAMERA, GalaxyType.SPIRAL),
        MessierObject("M75", "NGC 6864", null, Kind.CLUSTER, "Sagittarius", 8.5, 6.0, 301.53, -21.92, Eq.TELESCOPE),
        MessierObject("M76", "NGC 650", "Little Dumbbell Nebula", Kind.NEBULA, "Perseus", 10.1, 2.7, 25.60, 51.58, Eq.TELESCOPE),
        MessierObject("M77", "NGC 1068", null, Kind.GALAXY, "Cetus", 8.9, 7.0, 40.68, -0.05, Eq.BINOCULARS, GalaxyType.BARRED_SPIRAL),
        MessierObject("M78", "NGC 2068", null, Kind.NEBULA, "Orion", 8.3, 8.0, 86.68, 0.08, Eq.TELESCOPE),
        MessierObject("M79", "NGC 1904", null, Kind.CLUSTER, "Lepus", 7.7, 9.0, 81.13, -24.55, Eq.BINOCULARS),
        MessierObject("M80", "NGC 6093", null, Kind.CLUSTER, "Scorpius", 7.3, 10.0, 244.25, -22.98, Eq.BINOCULARS),
        MessierObject("M81", "NGC 3031", "Bode's Galaxy", Kind.GALAXY, "Ursa Major", 6.9, 27.0, 148.90, 69.07, Eq.BINOCULARS, GalaxyType.SPIRAL),
        MessierObject("M82", "NGC 3034", "Cigar Galaxy", Kind.GALAXY, "Ursa Major", 8.4, 11.0, 148.98, 69.68, Eq.BINOCULARS, GalaxyType.IRREGULAR),
        MessierObject("M83", "NGC 5236", "Southern Pinwheel Galaxy", Kind.GALAXY, "Hydra", 7.5, 13.0, 204.25, -29.87, Eq.BINOCULARS, GalaxyType.BARRED_SPIRAL),
        MessierObject("M84", "NGC 4374", null, Kind.GALAXY, "Virgo", 9.1, 6.5, 186.28, 12.88, Eq.BINOCULARS, GalaxyType.LENTICULAR),
        MessierObject("M85", "NGC 4382", null, Kind.GALAXY, "Coma Berenices", 9.1, 7.0, 186.35, 18.18, Eq.BINOCULARS, GalaxyType.LENTICULAR),
        MessierObject("M86", "NGC 4406", null, Kind.GALAXY, "Virgo", 8.9, 9.0, 186.55, 12.95, Eq.BINOCULARS, GalaxyType.LENTICULAR),
        MessierObject("M87", "NGC 4486", "Virgo A", Kind.GALAXY, "Virgo", 8.6, 8.0, 187.70, 12.40, Eq.BINOCULARS, GalaxyType.ELLIPTICAL),
        MessierObject("M88", "NGC 4501", null, Kind.GALAXY, "Coma Berenices", 9.5, 7.0, 188.00, 14.42, Eq.TELESCOPE, GalaxyType.SPIRAL),
        MessierObject("M89", "NGC 4552", null, Kind.GALAXY, "Virgo", 9.8, 5.0, 188.93, 12.55, Eq.TELESCOPE, GalaxyType.ELLIPTICAL),
        MessierObject("M90", "NGC 4569", null, Kind.GALAXY, "Virgo", 9.5, 10.0, 189.20, 13.17, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M91", "NGC 4548", null, Kind.GALAXY, "Coma Berenices", 10.2, 5.0, 188.85, 14.50, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M92", "NGC 6341", null, Kind.CLUSTER, "Hercules", 6.4, 14.0, 259.28, 43.14, Eq.BINOCULARS),
        MessierObject("M93", "NGC 2447", null, Kind.CLUSTER, "Puppis", 6.0, 22.0, 116.15, -23.87, Eq.BINOCULARS),
        MessierObject("M94", "NGC 4736", null, Kind.GALAXY, "Canes Venatici", 8.2, 14.0, 192.73, 41.12, Eq.BINOCULARS, GalaxyType.SPIRAL),
        MessierObject("M95", "NGC 3351", null, Kind.GALAXY, "Leo", 9.7, 7.0, 161.00, 11.70, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M96", "NGC 3368", null, Kind.GALAXY, "Leo", 9.2, 8.0, 161.70, 11.82, Eq.BINOCULARS, GalaxyType.BARRED_SPIRAL),
        MessierObject("M97", "NGC 3587", "Owl Nebula", Kind.NEBULA, "Ursa Major", 9.9, 3.4, 168.70, 55.02, Eq.TELESCOPE),
        MessierObject("M98", "NGC 4192", null, Kind.GALAXY, "Coma Berenices", 10.1, 10.0, 183.45, 14.90, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M99", "NGC 4254", null, Kind.GALAXY, "Coma Berenices", 9.9, 5.0, 184.70, 14.42, Eq.TELESCOPE, GalaxyType.SPIRAL),
        MessierObject("M100", "NGC 4321", null, Kind.GALAXY, "Coma Berenices", 9.3, 7.0, 185.73, 15.82, Eq.BINOCULARS, GalaxyType.BARRED_SPIRAL),
        MessierObject("M101", "NGC 5457", "Pinwheel Galaxy", Kind.GALAXY, "Ursa Major", 7.9, 29.0, 210.80, 54.35, Eq.CAMERA, GalaxyType.SPIRAL),
        MessierObject("M102", "NGC 5866", "Spindle Galaxy", Kind.GALAXY, "Draco", 9.9, 6.0, 226.63, 55.73, Eq.TELESCOPE, GalaxyType.LENTICULAR),
        MessierObject("M103", "NGC 581", null, Kind.CLUSTER, "Cassiopeia", 7.4, 6.0, 23.30, 60.67, Eq.BINOCULARS),
        MessierObject("M104", "NGC 4594", "Sombrero Galaxy", Kind.GALAXY, "Virgo", 8.0, 9.0, 190.00, -11.62, Eq.BINOCULARS, GalaxyType.SPIRAL),
        MessierObject("M105", "NGC 3379", null, Kind.GALAXY, "Leo", 9.3, 5.0, 161.95, 12.58, Eq.BINOCULARS, GalaxyType.ELLIPTICAL),
        MessierObject("M106", "NGC 4258", null, Kind.GALAXY, "Canes Venatici", 8.4, 19.0, 184.75, 47.30, Eq.BINOCULARS, GalaxyType.BARRED_SPIRAL),
        MessierObject("M107", "NGC 6171", null, Kind.CLUSTER, "Ophiuchus", 7.9, 13.0, 248.13, -13.05, Eq.BINOCULARS),
        MessierObject("M108", "NGC 3556", null, Kind.GALAXY, "Ursa Major", 10.0, 9.0, 167.88, 55.67, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M109", "NGC 3992", null, Kind.GALAXY, "Ursa Major", 9.8, 8.0, 179.40, 53.37, Eq.TELESCOPE, GalaxyType.BARRED_SPIRAL),
        MessierObject("M110", "NGC 205", null, Kind.GALAXY, "Andromeda", 8.5, 22.0, 10.10, 41.68, Eq.BINOCULARS, GalaxyType.ELLIPTICAL),
    )

    private val byDesignationMap: Map<String, MessierObject> =
        ALL.associateBy { it.designation.uppercase(Locale.ROOT) }

    /** Messier object by designation ("M42", case-insensitive), null when unknown. */
    fun byDesignation(designation: String): MessierObject? =
        byDesignationMap[designation.trim().uppercase(Locale.ROOT)]

    /**
     * Lowercase + accents stripped, so "andrômeda" matches "Andromeda"
     * and "órion" matches "Orion Nebula" — the catalogue values are
     * English/Latin, the user types Portuguese with or without accents.
     * Same normalisation as the search screen ([ObjectSearchScreen]).
     */
    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    private fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "").lowercase(Locale.ROOT)

    /**
     * True when [query] matches the object: designation ("M42", "42", "m 42"),
     * NGC number ("NGC 1976", "1976"), common name, constellation or the
     * localised kind ("Nebulosa", "Galáxia", "Aglomerado"),
     * case- and accent-insensitive. An empty query matches everything.
     * A multi-word query ("nebulosa de orion", "galaxia de andromeda")
     * matches when every significant word (3+ letters — "de"/"do"/"da"
     * carry no meaning) appears somewhere in those fields: before this
     * the whole phrase was compared as one string, so no Portuguese
     * multi-word query ever matched — and the kind was not compared at
     * all, so "galaxia", "nebulosa" and "aglomerado" found nothing in
     * the Messier screen (the common names are English: "Galaxy",
     * "Nebula", "Cluster").
     */
    fun matches(obj: MessierObject, query: String): Boolean {
        val q = normalize(query.trim())
        if (q.isEmpty()) return true
        val compact = q.replace(" ", "")
        val hay = listOfNotNull(
            obj.designation, obj.ngc, obj.commonName, obj.constellation,
            // Best-effort lookup: plain L.s would throw before L.init.
            L.sOrNull(DeepSky.kindLabel(obj.kind)),
        ).joinToString(" ").let { normalize(it).replace(" ", "") }
        if (hay.contains(compact)) return true
        val words = q.split(" ").filter { it.length >= 3 }
        return words.size > 1 && words.all { hay.contains(it) }
    }

    /** Sky-pointer target for [obj] at [epochSec] from [lat]/[lon]. */
    fun targetFor(obj: MessierObject, epochSec: Long, lat: Double, lon: Double): SkyPointer.SkyTarget {
        val p = Astro.skyPosition(obj.raDeg, obj.decDeg, epochSec, lat, lon)
        return SkyPointer.SkyTarget(
            kind = SkyPointer.Kind.DEEP_SKY,
            name = obj.displayName,
            altitude = p.altitude,
            azimuth = p.azimuth,
            magnitude = obj.magnitude,
            detail = L.s(DeepSky.kindLabel(obj.kind)),
            raDeg = obj.raDeg,
            decDeg = obj.decDeg,
            deepSkyKind = obj.kind,
            equipment = obj.equipment,
        )
    }
}
