package dev.aetheria.data

import androidx.compose.ui.graphics.Color

/**
 * Procedural appearance data for the rendered spheres on the sky chart
 * detail screen and in the search list.
 *
 * Nothing here is a handmade image per object: ONE generic renderer draws
 * every star and planet from these parameters (colour, bands, rings,
 * mottling). All colours are approximate — close enough to recognise the
 * object, not a photometric measurement.
 *
 * STARS — colour by spectral class, measured on the redesign
 * references (8162–8167, the six star colours): O/B blue #A2B8F2,
 * A white #FEFDFF, F pale yellow #FFFFD4, G golden #EAD055,
 * K orange #E99F4A, M red #E95E41. Granulation cell size is driven by
 * the star's class: LARGE cells for supergiants/giants, FINE grain for
 * dwarfs. The rule ([StarAppearance.granulationScale]) takes the larger
 * of the class-based and the radius-based value, so a star counts as
 * "large-celled" when either its luminosity class or its radius says so;
 * unknown class/radius falls back to fine grain, and an unknown
 * spectral type falls back to white.
 *
 * PLANETS — bands for the gas giants (procedural horizontal bands in each
 * planet's approximate colours, wavy with turbulence), rings from real data
 * (Saturn: C 1.24–1.53, B 1.53–1.95, Cassini Division 1.95–2.03,
 * A 2.03–2.27 planetary radii, tilt 27°; Uranus's rings are omitted —
 * nearly edge-on thin lines at this scale, they would read as an error),
 * mottled texture for rocky planets and the Moon, polar caps and clouds
 * for Earth (and Mars's caps). Earth is encoded here even though the
 * [Planet] enum covers Mercury–Neptune only, so the renderer is complete
 * if Earth is ever drawn.
 */
object StarAppearance {

    /** Real colour for a spectral type (first letter O/B/A/F/G/K/M); white when unknown. Measured on the redesign references (8162–8167). */
    fun colorFor(spectralType: String?): Color = when (spectralType?.firstOrNull()?.uppercaseChar()) {
        'O' -> Color(0xFFA2B8F2)
        'B' -> Color(0xFFA2B8F2)
        'A' -> Color(0xFFFEFDFF)
        'F' -> Color(0xFFFFFFD4)
        'G' -> Color(0xFFEAD055)
        'K' -> Color(0xFFE99F4A)
        'M' -> Color(0xFFE95E41)
        else -> Color.White
    }

    /**
     * Granulation cell diameter as a fraction of the sphere radius.
     * Supergiant (I) 0.55, bright giant (II) 0.42, giant (III) 0.30,
     * subgiant (IV) 0.20, dwarf (V / unknown) 0.12. The radius rule gives
     * the same ladder (≥100 R☉ → 0.55, ≥30 → 0.42, ≥10 → 0.30, ≥3 → 0.20,
     * else 0.12); the larger of the two wins.
     */
    fun granulationScale(radiusSolar: Double?, spectralType: String?): Float {
        val byClass = when {
            spectralType == null -> 0.12f
            spectralType.contains("III") -> 0.30f
            spectralType.contains("IV") -> 0.20f
            spectralType.contains("II") -> 0.42f
            spectralType.contains("V") -> 0.12f
            spectralType.contains("I") -> 0.55f
            else -> 0.12f
        }
        val byRadius = when {
            radiusSolar == null -> 0.12f
            radiusSolar >= 100.0 -> 0.55f
            radiusSolar >= 30.0 -> 0.42f
            radiusSolar >= 10.0 -> 0.30f
            radiusSolar >= 3.0 -> 0.20f
            else -> 0.12f
        }
        return maxOf(byClass, byRadius)
    }
}

object PlanetAppearance {

    /** One horizontal band: colour, centre height (−1 bottom .. +1 top), half-height. */
    data class Band(val color: Color, val y: Float, val halfHeight: Float)

    /** One ring band: inner/outer radius in planetary radii, colour. */
    data class RingBand(val innerR: Double, val outerR: Double, val color: Color)

    data class Appearance(
        val base: Color,
        /** Gas-giant bands (empty = mottled rocky surface instead). */
        val bands: List<Band> = emptyList(),
        /** Blotch colours for mottled surfaces (rocky planets, Moon, Earth continents). */
        val mottle: List<Color> = emptyList(),
        /** Great Red Spot (Jupiter only). */
        val hasSpot: Boolean = false,
        /** White polar caps (Earth, Mars). */
        val polarCaps: Boolean = false,
        /** White cloud blotches (Earth). */
        val clouds: Boolean = false,
        /** Saturn's rings (null = no rings). Tilt in degrees. */
        val rings: List<RingBand>? = null,
        val ringTiltDeg: Double = 0.0,
        /** Thin atmosphere thread on the limb. */
        val atmosphere: Color? = null,
    )

    /** Saturn's rings in three bands with the Cassini Division (1.95–2.03 R, left as a gap). */
    private val SATURN_RINGS = listOf(
        RingBand(1.24, 1.53, Color(0xFFB8A888)), // C ring, faint
        RingBand(1.53, 1.95, Color(0xFFD9C9A0)), // B ring, brightest
        RingBand(2.03, 2.27, Color(0xFFC9B58A)), // A ring
    )

    fun forPlanet(planet: Planet): Appearance = when (planet) {
        Planet.MERCURY -> Appearance(
            // Neutral grey (redesign 8185: the disc reads grey, not brown).
            base = Color(0xFFA9A9A9),
            mottle = listOf(Color(0xFF8A8A8A), Color(0xFFC2C2C2), Color(0xFF9A9A9A)),
        )
        Planet.VENUS -> Appearance(
            // Pale creamy white-yellow (the list: Vênus branco-amarelado),
            // measured on the redesign (8185).
            base = Color(0xFFE8CDA0),
            bands = listOf(
                Band(Color(0xFFF8EBC8), 0.55f, 0.22f),
                Band(Color(0xFFE0C48A), -0.10f, 0.25f),
                Band(Color(0xFFF8EBC8), -0.60f, 0.20f),
            ),
            atmosphere = Color(0xFFFFE9B0),
        )
        Planet.MARS -> Appearance(
            // Bright orange (redesign 8158/8185), not the old dark red.
            base = Color(0xFFFF9645),
            mottle = listOf(Color(0xFFD86A20), Color(0xFFFFB060), Color(0xFFE07840)),
            polarCaps = true,
            atmosphere = Color(0xFFFFC9A8),
        )
        Planet.JUPITER -> Appearance(
            // Warm tan (redesign 8153/8185).
            base = Color(0xFFD1B48C),
            bands = listOf(
                Band(Color(0xFFF2EDE0), 0.72f, 0.14f),
                Band(Color(0xFFA67C52), 0.42f, 0.14f),
                Band(Color(0xFFE8D9B0), 0.12f, 0.15f),
                Band(Color(0xFFD9A066), -0.18f, 0.15f),
                Band(Color(0xFFF2EDE0), -0.48f, 0.14f),
                Band(Color(0xFFA67C52), -0.75f, 0.13f),
            ),
            hasSpot = true,
            atmosphere = Color(0xFFFFE0B8),
        )
        Planet.SATURN -> Appearance(
            // Pale yellow (redesign 8154/8185).
            base = Color(0xFFE6D297),
            bands = listOf(
                Band(Color(0xFFEBD9A8), 0.50f, 0.20f),
                Band(Color(0xFFD9BE82), -0.15f, 0.22f),
                Band(Color(0xFFEBD9A8), -0.62f, 0.18f),
            ),
            rings = SATURN_RINGS,
            ringTiltDeg = 27.0,
            atmosphere = Color(0xFFFFEEC0),
        )
        // Ice giants: almost featureless. Uranus is a pale cyan disc with
        // only the faintest bands; Neptune is deep blue with subtle darker
        // bands and a thin atmosphere thread.
        Planet.URANUS -> Appearance(
            // Saturated cyan (redesign 8155/8185).
            base = Color(0xFF77DCE6),
            bands = listOf(
                Band(Color(0xFFB8E2E2), 0.45f, 0.18f),
                Band(Color(0xFF8AC8D0), -0.30f, 0.20f),
            ),
            atmosphere = Color(0xFFD8F0F0),
        )
        Planet.NEPTUNE -> Appearance(
            // Bright blue (redesign 8156/8185).
            base = Color(0xFF466EEA),
            bands = listOf(
                Band(Color(0xFF5A80E0), 0.50f, 0.16f),
                Band(Color(0xFF2E4EB8), -0.10f, 0.20f),
                Band(Color(0xFF5A80E0), -0.60f, 0.15f),
            ),
            atmosphere = Color(0xFF9AB8F0),
        )
    }

    /** Earth (not in [Planet], which covers Mercury–Neptune — encoded so the renderer is complete). Bright blue (redesign 8159/8185). */
    val EARTH: Appearance = Appearance(
        base = Color(0xFF5AAAFF),
        mottle = listOf(Color(0xFF3E7A3E), Color(0xFF8A6F4D), Color(0xFF2E5A8A)),
        polarCaps = true,
        clouds = true,
        atmosphere = Color(0xFF7FB8FF),
    )

    /** The Moon: white-grey (redesign 8159: the disc reads almost white), mottled, no bands, no rings, no spikes. */
    val MOON: Appearance = Appearance(
        base = Color(0xFFE6E6E6),
        mottle = listOf(Color(0xFFC2C2C2), Color(0xFFF2F2F2), Color(0xFFD0D0D0)),
    )
}
