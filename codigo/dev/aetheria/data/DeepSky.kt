package dev.aetheria.data

import androidx.annotation.StringRes
import dev.aetheria.R

/**
 * Deep-sky targets for the sky pointer: Messier objects and constellations.
 *
 * The pointer already showed planets, the Moon and the galactic centre; these are
 * the targets for anyone with equipment — even when nothing is visible to the naked
 * eye, a pair of binoculars, a telescope or a camera on a tripod can still observe
 * and photograph them. Each target carries what the pointer shows: where it is, how
 * bright it is, what equipment it needs and a photo tip for its kind.
 *
 * Positions are J2000 RA/Dec in degrees (Messier data: SEDS, messier.obspm.fr;
 * constellation anchors are the brightest star of each constellation). Proper motion
 * and precession since J2000 shift these by far less than the pointer tolerance (15°).
 */
object DeepSky {

    /** Kind of deep-sky target, for the label and the photo tip. */
    enum class Kind { NEBULA, CLUSTER, GALAXY, CONSTELLATION }

    /** Minimum equipment that shows the target well. */
    enum class Equipment { NAKED_EYE, BINOCULARS, TELESCOPE, CAMERA }

    data class MessierObject(
        val designation: String,
        /** Common name, null when the object has none (shown as the designation alone). */
        @StringRes val nameRes: Int?,
        val kind: Kind,
        val raDeg: Double,
        val decDeg: Double,
        /** Apparent visual magnitude. */
        val magnitude: Double,
        val equipment: Equipment,
    )

    data class Constellation(
        @StringRes val nameRes: Int,
        /** Brightest star, the anchor the pointer aims at. */
        val anchorStar: String,
        val raDeg: Double,
        val decDeg: Double,
    )

    /** Label for a kind, e.g. "Galáxia". */
    fun kindLabel(kind: Kind): Int = when (kind) {
        Kind.NEBULA -> R.string.a3ds_kind_nebula
        Kind.CLUSTER -> R.string.a3ds_kind_cluster
        Kind.GALAXY -> R.string.a3ds_kind_galaxy
        Kind.CONSTELLATION -> R.string.a3ds_kind_constellation
    }

    /** Label for the equipment a target needs, e.g. "Binóculo". */
    fun equipmentLabel(equipment: Equipment): Int = when (equipment) {
        Equipment.NAKED_EYE -> R.string.a3ds_eq_naked_eye
        Equipment.BINOCULARS -> R.string.a3ds_eq_binoculars
        Equipment.TELESCOPE -> R.string.a3ds_eq_telescope
        Equipment.CAMERA -> R.string.a3ds_eq_camera
    }

    /** Photo tip for a kind of target. */
    fun tipRes(kind: Kind): Int = when (kind) {
        Kind.NEBULA -> R.string.a3ds_tip_nebula
        Kind.CLUSTER -> R.string.a3ds_tip_cluster
        Kind.GALAXY -> R.string.a3ds_tip_galaxy
        Kind.CONSTELLATION -> R.string.a3ds_tip_constellation
    }

    /** 24 Messier objects: the famous ones, spread across the sky and the seasons. */
    val messier: List<MessierObject> = listOf(
        MessierObject("M31", R.string.a3ds_m31_name, Kind.GALAXY, 10.68, 41.27, 3.4, Equipment.NAKED_EYE),
        MessierObject("M33", R.string.a3ds_m33_name, Kind.GALAXY, 23.48, 30.65, 5.7, Equipment.BINOCULARS),
        MessierObject("M45", R.string.a3ds_m45_name, Kind.CLUSTER, 56.75, 24.12, 1.6, Equipment.NAKED_EYE),
        MessierObject("M42", R.string.a3ds_m42_name, Kind.NEBULA, 83.85, -5.45, 4.0, Equipment.NAKED_EYE),
        MessierObject("M35", null, Kind.CLUSTER, 92.23, 24.33, 5.3, Equipment.BINOCULARS),
        MessierObject("M37", null, Kind.CLUSTER, 88.1, 32.55, 6.2, Equipment.BINOCULARS),
        MessierObject("M44", R.string.a3ds_m44_name, Kind.CLUSTER, 130.03, 19.98, 3.7, Equipment.NAKED_EYE),
        MessierObject("M67", null, Kind.CLUSTER, 132.6, 11.82, 6.9, Equipment.BINOCULARS),
        MessierObject("M81", R.string.a3ds_m81_name, Kind.GALAXY, 148.9, 69.07, 6.9, Equipment.BINOCULARS),
        MessierObject("M82", R.string.a3ds_m82_name, Kind.GALAXY, 148.95, 69.68, 8.4, Equipment.BINOCULARS),
        MessierObject("M101", R.string.a3ds_m101_name, Kind.GALAXY, 210.8, 54.35, 7.9, Equipment.CAMERA),
        MessierObject("M51", R.string.a3ds_m51_name, Kind.GALAXY, 202.48, 47.2, 8.4, Equipment.BINOCULARS),
        MessierObject("M63", R.string.a3ds_m63_name, Kind.GALAXY, 198.95, 42.03, 8.6, Equipment.BINOCULARS),
        MessierObject("M64", R.string.a3ds_m64_name, Kind.GALAXY, 194.18, 21.68, 8.5, Equipment.BINOCULARS),
        MessierObject("M104", R.string.a3ds_m104_name, Kind.GALAXY, 189.98, -11.62, 8.0, Equipment.BINOCULARS),
        MessierObject("M74", R.string.a3ds_m74_name, Kind.GALAXY, 24.18, 15.78, 9.4, Equipment.CAMERA),
        MessierObject("M13", R.string.a3ds_m13_name, Kind.CLUSTER, 250.43, 36.47, 5.8, Equipment.BINOCULARS),
        MessierObject("M8", R.string.a3ds_m8_name, Kind.NEBULA, 270.95, -24.38, 6.0, Equipment.BINOCULARS),
        MessierObject("M20", R.string.a3ds_m20_name, Kind.NEBULA, 270.65, -23.03, 6.3, Equipment.BINOCULARS),
        MessierObject("M16", R.string.a3ds_m16_name, Kind.NEBULA, 274.7, -13.78, 6.4, Equipment.BINOCULARS),
        MessierObject("M17", R.string.a3ds_m17_name, Kind.NEBULA, 275.2, -16.18, 6.0, Equipment.BINOCULARS),
        MessierObject("M57", R.string.a3ds_m57_name, Kind.NEBULA, 283.4, 33.03, 8.8, Equipment.TELESCOPE),
        MessierObject("M27", R.string.a3ds_m27_name, Kind.NEBULA, 299.9, 22.72, 7.5, Equipment.TELESCOPE),
        MessierObject("M97", R.string.a3ds_m97_name, Kind.NEBULA, 168.7, 55.02, 9.9, Equipment.TELESCOPE),
    )

    /** 16 constellations, each aimed at its brightest star. */
    val constellations: List<Constellation> = listOf(
        Constellation(R.string.a3ds_con_orion, "Betelgeuse", 88.79, 7.41),
        Constellation(R.string.a3ds_con_ursa_major, "Dubhe", 165.93, 61.75),
        Constellation(R.string.a3ds_con_ursa_minor, "Polaris", 37.95, 89.26),
        Constellation(R.string.a3ds_con_cassiopeia, "Schedar", 10.13, 56.54),
        Constellation(R.string.a3ds_con_cygnus, "Deneb", 310.36, 45.28),
        Constellation(R.string.a3ds_con_lyra, "Vega", 279.23, 38.78),
        Constellation(R.string.a3ds_con_aquila, "Altair", 297.7, 8.87),
        Constellation(R.string.a3ds_con_scorpius, "Antares", 247.35, -26.43),
        Constellation(R.string.a3ds_con_sagittarius, "Kaus Australis", 276.04, -34.38),
        Constellation(R.string.a3ds_con_centaurus, "Rigil Kentaurus", 219.9, -60.83),
        Constellation(R.string.a3ds_con_crux, "Acrux", 186.65, -63.1),
        Constellation(R.string.a3ds_con_gemini, "Pollux", 116.33, 28.03),
        Constellation(R.string.a3ds_con_taurus, "Aldebaran", 68.98, 16.51),
        Constellation(R.string.a3ds_con_leo, "Regulus", 152.09, 11.97),
        Constellation(R.string.a3ds_con_virgo, "Spica", 201.3, -11.16),
        Constellation(R.string.a3ds_con_canis_major, "Sirius", 101.29, -16.72),
    )
}
