package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.aetheria.R
import dev.aetheria.data.OrbitMoon
import dev.aetheria.data.orbitMoons
import dev.aetheria.data.Planet
import dev.aetheria.data.PlanetAppearance
import dev.aetheria.data.PlanetMoons
import dev.aetheria.data.Satellites
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Mapa de órbita de um planeta (13.8.1): ao entrar na órbita de um
 * planeta, a tela deixa de ser a carta do céu e passa a ser este mapa —
 * o planeta no centro e as suas luas espalhadas ao redor nas distâncias
 * próximas das reais, em escala logarítmica (ver
 * [PlanetMoons.orbitMapRadiusFraction], que reutiliza os orbitKm reais).
 * Desde a 13.8.11 o mapa é completo: mostra TODAS as luas do planeta
 * (principais em destaque, maiores e rotuladas; as menores como pontos
 * menores, com rótulo ao dar zoom), não só as principais. As luas são
 * 50% menores que os marcadores da carta. O ângulo de cada lua ao redor
 * do planeta é ilustrativo (ver [PlanetMoons.orbitAngleDeg]: ângulo
 * dourado por índice, sem correlação com a distância, para as luas
 * ficarem sobre os seus anéis circulares e não desenharem uma espiral)
 * — a posição orbital real exigiria as efemérides de cada lua, que o
 * app não carrega.
 * Pinça para zoom, arraste para passear, toque numa lua abre a ficha
 * dela; voltar sai do mapa e volta para a carta do céu. Pinça para fora
 * além da escala de encaixe (13.8.12) também sai do mapa sozinha, com
 * a animação de mola da entrada ao contrário — o espelho de dar pinça
 * para dentro para entrar na órbita.
 *
 * Órbita do Sol (13.8.113): o Sol também tem órbita — o mapa do
 * Sistema Solar, com os 8 planetas (incluindo a Terra) nas suas órbitas
 * ao redor do Sol, em distâncias próximas das reais em escala
 * logarítmica (semi-eixos médios em AU, ver [Planet.semiMajorAu]).
 * Só as distâncias (os anéis) seguem a escala: os discos são
 * simbólicos — o Sol tem 0,10 do raio máximo contra 0,22 do anel de
 * Mercúrio (o raio real do Sol é 0,012 da órbita de Mercúrio), e os
 * planetas e as luas são pontos de tamanho fixo, sem relação com o
 * diâmetro real. Abre e fecha automaticamente com o zoom, como as dos
 * planetas, e pelo "Ver órbita" na ficha do Sol. Os planetas NÃO
 * aparecem ao lado do Sol na carta normal — só dentro deste mapa.
 * Viagem no tempo (13.8.121): a barra sob o cabeçalho do mapa do Sol
 * desloca o instante do mapa ±1 dia por toque e ±30 dias no passo
 * largo, até um ano para cada lado, com botão de voltar a "agora" —
 * as longitudes são resolvidas de novo a cada passo, por isso os
 * planetas movem-se nas suas órbitas. Os mapas de luas e o da Terra
 * não têm controlos de tempo: os ângulos deles são ilustrativos, por
 * isso não há nada de real para o tempo mover.
 *
 * Órbitas aninhadas (13.8.113): dentro do mapa do Sol, continuar a dar
 * pinça num planeta entra na órbita dele (mapa de luas); pinça para
 * fora volta para o mapa do Sol, e mais para fora volta para a carta do
 * céu — uma pilha de órbitas, não um mapa único (ver SkyChartScreen).
 *
 * Órbita da Terra (13.8.113): a Lua mais os satélites que orbitam a
 * Terra — ISS, Hubble e Tiangong com rótulo — e o restante da população
 * como pontinhos minúsculos (a poluição de satélites). As posições dos
 * pontinhos são ilustrativas (órbita baixa, 400–2000 km de altitude,
 * ângulos fixos por semente), não efemérides reais — tal como os
 * ângulos das luas já são ilustrativos. As altitudes dos três
 * satélites com rótulo são médias aproximadas (ISS ~420 km, Hubble
 * ~540 km, Tiangong ~390 km).
 */
/** Pinch-out exit (13.8.12): below this map scale, pinching out leaves the orbit map for the sky chart. */
private const val ORBIT_EXIT_SCALE = 0.8f
/** Pinch-in entry (13.8.113, nested orbits): zooming in past this map
 *  scale on a planet inside the Solar System map enters that planet's
 *  orbit map. The map instance resets its scale to 1 on return, so the
 *  crossing cannot re-trigger by itself. */
private const val ORBIT_ENTER_SCALE = 1.8f
/** Earth mean radius, km — satellite orbit radii are centre distances. */
private const val EARTH_RADIUS_KM = 6371.0
/** Time travel on the solar map (13.8.121): one tap steps a day, the
 *  wide step jumps 30 days, clamped to a year either way. The JPL mean
 *  elements behind [Planet.helio] stay accurate far beyond that, but a
 *  year each way covers the point of the control — watching the planets
 *  move — without wandering into meaningless dates. */
private const val ORBIT_TIME_STEP_DAYS = 1
private const val ORBIT_TIME_JUMP_DAYS = 30
private const val ORBIT_TIME_MAX_DAYS = 365

/**
 * Time-travel controls for the Solar System orbit map (13.8.121): the
 * planets sit at their real heliocentric longitudes for one instant
 * (see [SolarOrbitMapScreen]), and these controls move that instant.
 * [offsetDays] is the shift from the opening moment in days,
 * [label] is the instant shown in the bar ("Now" at zero offset, else
 * the shifted date), [onStep] moves by the given days (clamped) and
 * [onReset] jumps back to now. Only the solar map passes one: the moon
 * maps and the Earth map keep illustrative angles (no per-moon
 * ephemerides), so time has nothing real to move there.
 */
internal data class OrbitTimeControls(
    val offsetDays: Int,
    val label: String,
    val onStep: (Int) -> Unit,
    val onReset: () -> Unit,
)

/** One body on an orbit map: a moon, a planet, or a satellite. */
internal data class OrbitEntry(
    val name: String,
    val orbitKm: Double,
    val isMajor: Boolean,
    /** The planet behind this entry (null = Earth, in the solar map). */
    val tag: Planet? = null,
    /** Fixed draw colour (null = real colour by tag, or a pale tint of the centre). */
    val color: Color? = null,
    /**
     * Position angle on the map, degrees (0° = east, counter-clockwise).
     * Null = the illustrative golden angle by index ([PlanetMoons.orbitAngleDeg]):
     * moons and satellites keep it — the app carries no per-moon
     * ephemerides. The solar map passes the real heliocentric longitude
     * instead (see [SolarOrbitMapScreen]).
     */
    val angleDeg: Double? = null,
    val onTap: () -> Unit = {},
)

/** Pale tint of the centre body's colour: the moons in the redesign are a light tone of the planet's colour — warm cream for warm planets, pale blue-white for the ice giants. Measured on the references (8153–8156, 8158): warm moons ~(213, 197, 174), cool moons ~(198, 212, 226), with only a small spread per moon, so one tint per family reads closer than mixing each planet's own colour towards white (which came out too bright for Saturn/Mars and too saturated for Neptune). */
private fun paleTint(color: Color): Color =
    if (color.blue > color.red + 0.08f) Color(0xFFC6D4E2) else Color(0xFFD5C5AE)

/** A tiny illustrative dot on an orbit map (satellite pollution). */
internal data class OrbitDot(val orbitKm: Double, val angleDeg: Double)

@Composable
fun OrbitMapScreen(
    planet: Planet,
    onBack: () -> Unit,
    onOpenMoon: (OrbitMoon, Planet) -> Unit,
    modifier: Modifier = Modifier,
    /** Tap on the planet at the centre: opens the planet's detail. */
    onOpenPlanet: (Planet) -> Unit = {},
) {
    val moons = remember(planet) { PlanetMoons.orbitMoons(planet) }
    val planetName = stringResource(planet.nameRes)
    // Moon names resolved here, in composable scope: stringResource
    // cannot be called inside the Canvas draw block. Principal moons
    // keep their resource names; minor moons carry literal names.
    val moonNames = moons.map { it.major?.let { m -> stringResource(m.nameRes) } ?: it.minor?.name.orEmpty() }
    val entries = remember(moons, moonNames) {
        moons.mapIndexed { i, moon ->
            OrbitEntry(
                name = moonNames[i],
                orbitKm = moon.orbitKm,
                isMajor = moon.isMajor,
                onTap = { onOpenMoon(moon, planet) },
            )
        }
    }
    OrbitMapCore(
        title = stringResource(R.string.a5orbit_title, planetName),
        centerColor = PlanetAppearance.forPlanet(planet).base,
        centerHasRings = PlanetAppearance.forPlanet(planet).rings != null,
        entries = entries,
        onBack = onBack,
        modifier = modifier,
        onTapCenter = { onOpenPlanet(planet) },
    )
}

/**
 * Solar System orbit map (13.8.113): the Sun at the centre, the 8
 * planets — including Earth — on their orbits at near-real distances
 * on a log scale. Tapping a planet opens its detail (Earth opens its
 * own detail); pinching in on a planet with an orbit map enters it
 * (see [onEnterOrbit]: planets with moons, and Earth with its
 * satellites); Mercury and Venus have neither moons nor satellites, so
 * pinching in on them stays on this map. Pinching out leaves for the
 * sky chart. The planets appear ONLY here, never next to the Sun on
 * the normal sky chart.
 *
 * The planets sit at their REAL heliocentric longitudes for the map's
 * instant (their own Kepler solver, [Planet.helio] /
 * [Planet.earthHelio]): before this they sat at golden angles by orbit
 * order, so Mercury always sat due east whatever the date. Ecliptic
 * longitude λ, counter-clockwise from the vernal equinox as seen from
 * ecliptic north, maps straight onto the map angle (0° = east,
 * counter-clockwise) — a top-down view with ecliptic north up.
 *
 * Time travel (13.8.121): the instant starts at "now" when the map
 * opens, and the bar under the header moves it — a day per tap, 30 days
 * on the wide step, up to a year either way, with a back-to-now button.
 * The longitudes are re-solved at the new instant, so the planets move
 * on their orbits as the user steps (a planet moves at most ~1°/day, so
 * the day step shows Mercury, Venus, Earth and Mars moving; the 30-day
 * jump moves Jupiter and Saturn visibly too). The base instant is
 * snapshotted once per visit, so stepping is relative to the opening
 * moment and the map never drifts under the user's fingers. The moons
 * on the planet maps keep their illustrative golden angles — time does
 * not move them.
 */
@Composable
fun SolarOrbitMapScreen(
    onBack: () -> Unit,
    onOpenPlanet: (Planet?) -> Unit,
    /** Pinch-in entry to a planet's orbit map; true when it navigated (Mercury/Venus have none, so false). */
    onEnterOrbit: (Planet?) -> Boolean,
    modifier: Modifier = Modifier,
    /** Tap on the Sun at the centre: opens the Sun's detail. */
    onOpenSun: () -> Unit = {},
) {
    val earthName = stringResource(R.string.a5search_earth)
    val planetNames = Planet.entries.associateWith { stringResource(it.nameRes) }
    // The map's instant: "now" when it opens, moved by the time
    // controls (see [OrbitTimeControls]) — the Kepler solve runs at
    // that instant, so the planets move on their orbits as the user
    // steps through time. The offset survives rotation, like the
    // zoom/pan in the core. `entries` below keys on `jd`, so stepping
    // re-solves every longitude.
    val baseNowSec = remember { System.currentTimeMillis() / 1000 }
    var timeOffsetDays by rememberSaveable { mutableIntStateOf(0) }
    val jd = (baseNowSec + timeOffsetDays * 86400L) / 86400.0 + 2440587.5
    // The label for the time bar: "Now" at zero offset (the map then
    // behaves exactly as before — live positions), else the shifted
    // date, in the device locale ("d MMM yyyy", as in the diary's day
    // stepper). The date comes from the same base instant as `jd`, so
    // the label and the positions can never disagree by a day boundary.
    val timeLabel = if (timeOffsetDays == 0) {
        stringResource(R.string.a5orbit_time_now)
    } else {
        val date = Instant.ofEpochSecond(baseNowSec + timeOffsetDays * 86400L)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()).format(date)
    }
    fun helioLonDeg(x: Double, y: Double): Double =
        ((atan2(y, x) * 180.0 / PI) % 360.0 + 360.0) % 360.0
    // Planets in orbit order (Mercury → Neptune), Earth slotted in by
    // distance. AU: mean semi-major axes (Planet.semiMajorAu); Earth
    // 1.0 AU by definition. Log scale is applied by the core, from km —
    // AU × km-per-AU keeps the ratios exact.
    val entries = remember(planetNames, earthName, jd) {
        val auKm = 149_597_870.7
        val byAu = mutableListOf<Triple<Double, Planet?, String>>()
        for (planet in Planet.entries) byAu += Triple(planet.semiMajorAu(), planet, planetNames.getValue(planet))
        byAu += Triple(1.0, null, earthName)
        byAu.sortedBy { it.first }.map { (au, planet, name) ->
            // earthHelio is an instance member that does not use the
            // planet; any entry works as the receiver.
            val helio = if (planet == null) Planet.MERCURY.earthHelio(jd) else planet.helio(jd)
            OrbitEntry(
                name = name,
                orbitKm = au * auKm,
                isMajor = true,
                tag = planet,
                color = if (planet == null) PlanetAppearance.EARTH.base else null,
                angleDeg = helioLonDeg(helio.x, helio.y),
                onTap = { onOpenPlanet(planet) },
            )
        }
    }
    OrbitMapCore(
        title = stringResource(R.string.a5orbit_solar_title),
        centerColor = Color(0xFFF7C042),
        isSun = true,
        entries = entries,
        hintRes = R.string.a5orbit_hint_solar,
        showStars = false,
        onBack = onBack,
        onZoomIn = { entry -> onEnterOrbit(entry.tag) },
        timeControls = OrbitTimeControls(
            offsetDays = timeOffsetDays,
            label = timeLabel,
            onStep = { days ->
                timeOffsetDays = (timeOffsetDays + days).coerceIn(-ORBIT_TIME_MAX_DAYS, ORBIT_TIME_MAX_DAYS)
            },
            onReset = { timeOffsetDays = 0 },
        ),
        modifier = modifier,
        onTapCenter = onOpenSun,
    )
}

/**
 * Earth orbit map (13.8.113): the Moon plus Earth's satellites — ISS,
 * Hubble and Tiangong labelled, and the rest of the population as tiny
 * dots (satellite pollution, illustrative positions — see the file
 * header). Tapping the Moon opens its detail; tapping a labelled
 * satellite opens its detail.
 */
@Composable
fun EarthOrbitMapScreen(
    onBack: () -> Unit,
    onOpenMoon: () -> Unit,
    onOpenSatellite: (Satellites.Tracked) -> Unit,
    modifier: Modifier = Modifier,
    /** Tap on the Earth at the centre: opens Earth's detail. */
    onOpenEarth: () -> Unit = {},
) {
    val moonName = stringResource(R.string.a3ptr_moon)
    // Mean altitudes (km) of the three labelled satellites; orbit
    // radius is measured from Earth's centre.
    val satAltKm = mapOf(
        Satellites.Tracked.ISS to 420.0,
        Satellites.Tracked.HUBBLE to 540.0,
        Satellites.Tracked.TIANGONG to 390.0,
    )
    val entries = remember(moonName) {
        val list = mutableListOf(
            OrbitEntry(
                name = moonName,
                orbitKm = PlanetMoons.earthMoon.orbitKm,
                isMajor = true,
                color = PlanetAppearance.MOON.base,
                onTap = onOpenMoon,
            ),
        )
        for (tracked in Satellites.Tracked.entries) {
            list += OrbitEntry(
                name = tracked.displayName,
                orbitKm = EARTH_RADIUS_KM + (satAltKm[tracked] ?: 420.0),
                isMajor = true,
                onTap = { onOpenSatellite(tracked) },
            )
        }
        list.sortedBy { it.orbitKm }
    }
    // Satellite pollution: ~140 tiny dots in low Earth orbit (400–2000
    // km altitude), fixed angles from a seed so the cloud is stable
    // every time the map opens. Illustrative only — not real positions.
    val dots = remember {
        val rnd = Random(20261208)
        List(140) {
            OrbitDot(
                orbitKm = EARTH_RADIUS_KM + 400.0 + rnd.nextDouble() * 1600.0,
                angleDeg = rnd.nextDouble() * 360.0,
            )
        }
    }
    OrbitMapCore(
        title = stringResource(R.string.a5orbit_earth_title),
        centerColor = PlanetAppearance.EARTH.base,
        entries = entries,
        dots = dots,
        hintRes = R.string.a5orbit_hint_earth,
        onBack = onBack,
        modifier = modifier,
        onTapCenter = onOpenEarth,
    )
}

/**
 * Shared orbit-map shell: header (back + title + log-scale subtitle),
 * the pannable/zoomable canvas with rings, centre disc, entries and
 * dots, and the hint line. Pinch-out past [ORBIT_EXIT_SCALE] leaves
 * via [onBack] with the entry animation played backwards. Pinch-in at or
 * past [ORBIT_ENTER_SCALE] with a body under the pinch centroid calls
 * [onZoomIn] with that body (nested orbits — only the solar map passes
 * one; 13.8.113 fix: the body is the one under the fingers, not the one
 * near the map centre).
 */
@Composable
private fun OrbitMapCore(
    title: String,
    centerColor: Color,
    entries: List<OrbitEntry>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    dots: List<OrbitDot> = emptyList(),
    hintRes: Int = R.string.a5orbit_hint,
    /** Background stars (redesign): sparse white dots — the solar map stays pure black, like the reference. */
    showStars: Boolean = true,
    /** The centre body has rings (Saturn). */
    centerHasRings: Boolean = false,
    /** The centre body is the Sun: its glow is wider than a planet's (redesign 8185: rings out to 2.43 R). */
    isSun: Boolean = false,
    /**
     * Pinch-in entry to a nested orbit map (solar map only): returns
     * true when the entry really navigated. The core latches the
     * once-per-visit flag only on true — the caller ignores
     * Mercury/Venus (no orbit map), and latching before the call left
     * the zoom, pinch-out exit included, dead for the rest of the
     * visit after one pinch on either of them.
     */
    onZoomIn: ((OrbitEntry) -> Boolean)? = null,
    /**
     * Tap on the centre disc (the planet, the Sun, the Earth): opens
     * that body's own detail. Before, only the bodies around it were
     * tappable and the centre did nothing — the planet could only be
     * opened back on the sky chart.
     */
    onTapCenter: (() -> Unit)? = null,
    /**
     * Time-travel controls (solar map only): the bar under the header
     * with step buttons, the instant label and the back-to-now button.
     * Null = no bar (planet-moon and Earth maps: their positions are
     * illustrative golden angles, not ephemerides, so there is nothing
     * real for time to move — see [OrbitTimeControls]).
     */
    timeControls: OrbitTimeControls? = null,
) {
    // Entrance (13.8.11): the map zooms in from the planet when it
    // opens — zoom or "Ver órbita" — instead of appearing instantly. One
    // progress value drives scale (0.96 → 1) and fade, direct tween
    // with no spring and no overshoot (2026-12-13, the user: no
    // spring on the chart or what opens from it); cheap (one
    // graphics layer), no main-thread work.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(durationMillis = 180))
    }
    // Exit on pinch-out (13.8.12): pinching out past the fit
    // scale plays the entrance animation backwards (scale 1 → 0.96,
    // fade) and only then leaves for the chart, mirroring the entry.
    // The back button keeps closing instantly, as before.
    var exiting by remember { mutableStateOf(false) }
    LaunchedEffect(exiting) {
        if (exiting) {
            enter.animateTo(0f, tween(durationMillis = 180))
            onBack()
        }
    }
    // Voltar durante a animação de saída: o onBack da animação ainda vai
    // disparar — um voltar a mais tirava um nível extra da pilha de
    // órbitas (da órbita de Júpiter, um toque no voltar durante a
    // saída ia parar à carta do céu em vez do mapa do Sol). O botão
    // fica desligado e o voltar do sistema é engolido até a saída
    // terminar; a saída em curso já fecha o mapa.
    BackHandler(enabled = exiting) { }
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer { alpha = enter.value },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Liquid glass (13.8.2): o preenchimento vira vidro com a
            // chave ligada e a borda clara do vidro acompanha — sem ela
            // o vidro some no OLED (fundo preto puro). Desligado, as
            // cores são exatamente as de antes (secondaryContainer).
            // FilledTonalIconButton não tem parâmetro de borda no
            // Material3, por isso a borda vai no Modifier (mesmo padrão
            // de ObjectSearchScreen) — só existe com o vidro ligado.
            val backBorder = glassBorderOr(null)
            FilledTonalIconButton(
                onClick = onBack,
                enabled = !exiting,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ),
                modifier = Modifier.size(TopCircleButtonSize).touchPhysics().then(if (backBorder != null) Modifier.border(backBorder, CircleShape) else Modifier),
            ) {
                Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.a5orbit_back), modifier = Modifier.size(TopCircleIconSize))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(R.string.a5orbit_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // Time travel (solar map only — see [OrbitTimeControls]): step
        // buttons move the map's instant back/forward, the label shows
        // the instant ("Now" at zero offset), and the restore button
        // jumps back to now. The step buttons read their own text aloud
        // ("minus 30", "plus 1"), so they need no content description;
        // the wide step is 30 days, the narrow one a day. Disabled at
        // the ±1-year clamp and while the exit animation is playing.
        if (timeControls != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val timeBorder = glassBorderOr(null)
                FilledTonalIconButton(
                    onClick = timeControls.onReset,
                    enabled = !exiting && timeControls.offsetDays != 0,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                    ),
                    modifier = Modifier.touchPhysics().then(if (timeBorder != null) Modifier.border(timeBorder, CircleShape) else Modifier),
                ) {
                    Icon(Icons.Rounded.Restore, stringResource(R.string.a5orbit_time_reset))
                }
                for ((label, days) in listOf("−30" to -ORBIT_TIME_JUMP_DAYS, "−1" to -ORBIT_TIME_STEP_DAYS)) {
                    FilledTonalButton(
                        onClick = { timeControls.onStep(days) },
                        enabled = !exiting && timeControls.offsetDays > -ORBIT_TIME_MAX_DAYS,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                        ),
                        border = glassBorderOr(null),
                        contentPadding = PaddingValues(0.dp), modifier = Modifier.width(52.dp).height(40.dp).touchPhysics(),
                    ) { Text(label) }
                }
                Text(
                    timeControls.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                )
                for ((label, days) in listOf("+1" to ORBIT_TIME_STEP_DAYS, "+30" to ORBIT_TIME_JUMP_DAYS)) {
                    FilledTonalButton(
                        onClick = { timeControls.onStep(days) },
                        enabled = !exiting && timeControls.offsetDays < ORBIT_TIME_MAX_DAYS,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                        ),
                        border = glassBorderOr(null),
                        contentPadding = PaddingValues(0.dp), modifier = Modifier.width(52.dp).height(40.dp).touchPhysics(),
                    ) { Text(label) }
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            // Zoom/pan survive rotation: losing them reset the map to
            // the fit scale on every turn of the phone.
            var scale by rememberSaveable { mutableFloatStateOf(1f) }
            var pan by rememberSaveable(
                saver = Saver<MutableState<Offset>, List<Float>>(
                    save = { listOf(it.value.x, it.value.y) },
                    restore = { mutableStateOf(Offset(it[0], it[1])) },
                ),
            ) { mutableStateOf(Offset.Zero) }
            // Nested-orbit entry, once per map visit (13.8.113 fix): set
            // when the entry fires, so a second gesture event before the
            // new map replaces this one cannot enter twice.
            var nestedEntered by remember { mutableStateOf(false) }
            val textMeasurer = rememberTextMeasurer()
            // Label layouts by name+style: measuring ~146 Saturn labels on
            // every draw (pan/pinch) was the orbit's dominant frame cost.
            // The style only varies with major/minor and the ink colour.
            val labelLayouts = remember { HashMap<Triple<String, Boolean, Long>, androidx.compose.ui.text.TextLayoutResult>() }
            // Orbit radii, as fractions of the map's maximum radius,
            // computed ONCE per entry list — not per draw: the fraction
            // sorts the whole orbit list (up to ~150 moons for Saturn)
            // and the draw block used to pay that sort once per entry
            // per frame, plus once more per ring, while pinching.
            val allOrbits = remember(entries, dots) { entries.map { it.orbitKm } + dots.map { it.orbitKm } }
            val entryFractions = remember(entries, allOrbits) {
                entries.map { PlanetMoons.orbitMapRadiusFraction(it.orbitKm, allOrbits) }
            }
            val dotFractions = remember(dots, entries) {
                // The dots do NOT join the spacing list: ~140 of them
                // share almost one log radius, so the minimum-gap
                // chain in orbitMapRadiusFraction spread them over
                // the whole map (out to 0.79, on the Moon's ring)
                // instead of the low-orbit cloud they are. Their
                // fractions come from the entries' radii only, so a
                // dot lands on its own log radius (0.22–0.25).
                val entryOrbits = entries.map { it.orbitKm }
                dots.map { PlanetMoons.orbitMapRadiusFraction(it.orbitKm, entryOrbits) }
            }
            // Background stars (redesign): ~70 sparse white dots, fixed
            // positions from a seed so the field is stable every time
            // the map opens. Normalised coords (-1..1) plus a radius.
            // Size and brightness measured on the references (8153–8156:
            // dots ~3 px on a 1400 px canvas, almost white).
            // Draw scratch, reused every frame: entry positions in
            // flat arrays (entryPositions() allocated a list of
            // Triples + Offsets per draw), the label order sorted
            // once per entry list (was sortedByDescending per draw),
            // and the accepted-label rects cleared, not recreated.
            val posX = remember(entries) { FloatArray(entries.size) }
            val posY = remember(entries) { FloatArray(entries.size) }
            val labelOrder = remember(entries) {
                entries.indices.sortedByDescending { entries[it].isMajor }.toIntArray()
            }
            val drawnLabelRects = remember { mutableListOf<Rect>() }
            val bgStars = remember {
                val rnd = Random(20261209)
                List(70) {
                    Triple(rnd.nextFloat() * 2f - 1f, rnd.nextFloat() * 2f - 1f, 1.5f + rnd.nextFloat() * 1.5f)
                }
            }
            // Ink: light on a dark map, dark on a light map — the map
            // background follows the theme, so the rings, dots, entries
            // and labels must too (they used to be hard-coded white).
            val ink = MaterialTheme.colorScheme.onSurface
            // Minor bodies and specks: a warm brown-yellow instead of
            // the ink — a dense field of tiny black dots (Saturn's
            // minor moons, the Earth pollution specks) is hard to look
            // at for the user, so they read as warm dust instead.
            // Fixed in both themes: it reads on white and on black.
            val minorColor = Color(0xFFB08D57)
            // The gesture blocks below are keyed only on (wPx, hPx), so
            // they keep the lambda from the first composition: reading
            // `entries` there directly meant taps and the nested-orbit
            // pinch kept hitting the bodies where they were BEFORE a
            // time-travel step moved them (the solar map rebuilds
            // entries with new longitudes; the draw block saw them,
            // the gestures did not). Holders keep the gestures on the
            // current entries/fractions/callbacks.
            val orbitLabelStyle = remember(ink) { TextStyle(color = ink.copy(alpha = 0.85f), fontSize = 12.sp) }
            val orbitMinorLabelStyle = remember(ink) { TextStyle(color = ink.copy(alpha = 0.65f), fontSize = 10.sp) }
            val currentEntries by rememberUpdatedState(entries)
            val currentEntryFractions by rememberUpdatedState(entryFractions)
            val currentOnZoomIn by rememberUpdatedState(onZoomIn)
            val currentOnTapCenter by rememberUpdatedState(onTapCenter)
            // Pan limit: the centre may leave the screen by at most
            // the map radius, so part of the map always stays in
            // reach. Unbounded pan lost the map entirely — and the
            // background-star tiling loops grow with |pan|, so a long
            // drag could make one draw iterate thousands of tiles.
            fun clampPan(p: Offset, atScale: Float = scale): Offset {
                val maxR = min(wPx, hPx) / 2f * 0.92f * atScale
                val limitX = wPx / 2f + maxR
                val limitY = hPx / 2f + maxR
                return Offset(p.x.coerceIn(-limitX, limitX), p.y.coerceIn(-limitY, limitY))
            }
            // What is drawn/hit-tested: clamped even when a restored
            // pan (saved before the limit existed, or at a bigger
            // zoom) is beyond it.
            val clampedPan = clampPan(pan)
            // Entry screen positions, recomputed from the current pan/zoom
            // so a tap hits the same body that is drawn.
            fun entryPositions(atScale: Float = scale): List<Triple<OrbitEntry, Offset, String>> {
                val atPan = clampPan(pan, atScale)
                val cx = wPx / 2f + atPan.x
                val cy = hPx / 2f + atPan.y
                val maxR = min(wPx, hPx) / 2f * 0.92f * atScale
                return currentEntries.mapIndexed { i, entry ->
                    val ang = (entry.angleDeg ?: PlanetMoons.orbitAngleDeg(i)) * PI / 180.0
                    val r = currentEntryFractions.getOrElse(i) { 0f } * maxR
                    Triple(
                        entry,
                        Offset(
                            (cx + r * cos(ang)).toFloat(),
                            (cy - r * sin(ang)).toFloat(),
                        ),
                        entry.name,
                    )
                }
            }
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(wPx, hPx) {
                        // Touch tolerance for the nested-orbit entry: a
                        // quarter of the small side, at least 96 dp — a
                        // pinch lands near the planet, not exactly on it.
                        val nestedTolerancePx = (min(wPx, hPx) * 0.25f).coerceAtLeast(96.dp.toPx())
                        detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
                            if (gestureZoom.isFinite() && gestureZoom > 0f && !exiting && !nestedEntered) {
                                val newScale = (scale * gestureZoom).coerceIn(0.6f, 4f)
                                // Pinch-out exit (13.8.12): zooming out
                                // past the fit scale leaves the orbit
                                // for the chart — the mirror of pinching
                                // in to enter it (SkyChartScreen). Below
                                // the fit scale the map only gets
                                // smaller, so there is nothing to lose.
                                if (gestureZoom < 1f && newScale <= ORBIT_EXIT_SCALE) {
                                    exiting = true
                                } else {
                                    // Zoom anchors on the pinch centroid,
                                    // not on the map centre: without this,
                                    // zooming moved the body under the
                                    // fingers away from them — a pinch on
                                    // Jupiter (scale 1 → 1.5) moved it
                                    // 180 px sideways and 200 px up on a
                                    // 1080×2400 screen — and the drift
                                    // defeated the nested-orbit entry for
                                    // Uranus and Neptune (their drift past
                                    // scale 1.8, 294/318 px, exceeds the
                                    // 270 px entry tolerance on any screen
                                    // size). The pan shift keeps the
                                    // content point under the centroid
                                    // fixed: pan' = centroid − centre −
                                    // (centroid − centre − pan)·(new/old).
                                    pan = clampPan(
                                        pan + (centroid - Offset(wPx / 2f, hPx / 2f) - pan) * (1f - newScale / scale),
                                        newScale,
                                    )
                                    scale = newScale
                                    // Nested-orbit entry (13.8.113 fix,
                                    // the user on device: pinching on a
                                    // planet in the solar map never
                                    // entered its orbit): the old trigger
                                    // required the planet to be near the
                                    // MAP CENTRE when the scale crossed
                                    // 1.8 — but a pinch happens ON the
                                    // planet, wherever it sits on screen
                                    // (Jupiter's ring sits far from the
                                    // centre), so the check never passed.
                                    // The planet is now the one under the
                                    // user's fingers — the pinch centroid
                                    // — and it fires whenever the map is
                                    // pinched in at or past the entry
                                    // scale with a planet under the
                                    // fingers, not only on the exact
                                    // crossing event (a slow pinch crosses
                                    // 1.8 between events; a map already
                                    // past 1.8 never crossed it again).
                                    // Mercury/Venus have no orbit map, so
                                    // the caller ignores them (stays here).
                                    val zoomIn = currentOnZoomIn
                                    if (zoomIn != null && gestureZoom > 1f && newScale >= ORBIT_ENTER_SCALE) {
                                        entryPositions(newScale)
                                            .minByOrNull { (_, pos) -> (pos - centroid).getDistance() }
                                            ?.takeIf { (_, pos) -> (pos - centroid).getDistance() <= nestedTolerancePx }
                                            ?.let { (entry, _, _) ->
                                                if (zoomIn(entry)) nestedEntered = true
                                            }
                                    }
                                }
                            }
                            // No pan while the exit animation plays (or
                            // after a nested entry): the zoom branch
                            // above already refused, but the pan was
                            // applied unconditionally and dragged the
                            // map under the exit animation.
                            if (!exiting && !nestedEntered &&
                                gesturePan.x.isFinite() && gesturePan.y.isFinite()
                            ) {
                                pan = clampPan(pan + gesturePan)
                            }
                        }
                    }
                    .pointerInput(wPx, hPx) {
                        detectTapGestures { tap ->
                            // No taps while the exit animation is playing:
                            // a stray tap then opened a detail over the
                            // chart the pinch-out was already leaving.
                            if (exiting) return@detectTapGestures
                            // Centre disc first: the planet / Sun / Earth
                            // in the middle opens its own detail. Its
                            // touch target is the glow radius (1.6× the
                            // disc) or 28 dp, whichever is bigger — the
                            // same generous target as the entries. The
                            // innermost orbit sits at 0.22 of the max
                            // radius, clear of the touch target (0.16), so
                            // a tap on the centre never steals a moon —
                            // but only while the 28 dp floor stays under
                            // it: on a small screen zoomed out (scale
                            // 0.8) the innermost ring sits under 28 dp,
                            // so a tap dead on that body opened the
                            // centre instead. The target is capped short
                            // of the innermost body, never below the disc
                            // itself.
                            // (The Sun's visual glow reaches 0.24 of the
                            // max radius and may wash over Mercury's ring;
                            // only the touch target matters here.)
                            val atPan = clampPan(pan)
                            val cx = wPx / 2f + atPan.x
                            val cy = hPx / 2f + atPan.y
                            val maxR = min(wPx, hPx) / 2f * 0.92f * scale
                            val centerR = (maxR * 0.10f).coerceAtLeast(8f)
                            val innermostR = (currentEntryFractions.minOrNull() ?: 1f) * maxR
                            val centerTouchR = maxOf(
                                centerR,
                                minOf(maxOf(centerR * 1.6f, 28.dp.toPx()), innermostR * 0.85f),
                            )
                            val tapCenter = currentOnTapCenter
                            if (tapCenter != null && (tap - Offset(cx, cy)).getDistance() <= centerTouchR) {
                                tapCenter()
                                return@detectTapGestures
                            }
                            // Nearest entry within a generous touch target.
                            val hit = entryPositions()
                                .minByOrNull { (_, pos) -> (pos - tap).getDistance() }
                                ?.takeIf { (_, pos) -> (pos - tap).getDistance() <= 28.dp.toPx() }
                            if (hit != null) hit.first.onTap()
                        }
                    },
            ) {
                val cx = wPx / 2f + clampedPan.x
                val cy = hPx / 2f + clampedPan.y
                val maxR = min(wPx, hPx) / 2f * 0.92f * scale
                // Background stars (redesign): sparse dots in the ink
                // colour (white on the dark map, dark on the light
                // one — hard-coded white was invisible in light theme), fixed
                // to the map — they pan and zoom with it. Tiled: the
                // field repeats every tile, so dragging never leaves an
                // empty black background.
                if (showStars && maxR > 1f) {
                    val tile = maxR * 2.3f
                    for ((sx, sy, sr) in bgStars) {
                        val bx = cx + sx * maxR * 1.15f
                        val by = cy - sy * maxR * 1.15f
                        val kMin = floor((0f - bx) / tile).toInt()
                        val kMax = floor((wPx - bx) / tile).toInt()
                        val mMin = floor((0f - by) / tile).toInt()
                        val mMax = floor((hPx - by) / tile).toInt()
                        for (k in kMin..kMax) {
                            for (m in mMin..mMax) {
                                val px = bx + k * tile
                                val py = by + m * tile
                                if (px < -8f || px > wPx + 8f || py < -8f || py > hPx + 8f) continue
                                drawCircle(
                                    color = ink.copy(alpha = 0.75f),
                                    radius = sr,
                                    center = Offset(px, py),
                                )
                            }
                        }
                    }
                }
                // Orbit rings, one per principal entry only, faint so the
                // bodies read first — a ring per minor moon would be a
                // solid disc of circles on a complete map.
                for ((index, entry) in entries.withIndex()) {
                    if (!entry.isMajor) continue
                    val r = entryFractions[index] * maxR
                    drawCircle(
                        color = ink.copy(alpha = 0.18f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1f),
                    )
                }
                // Centre disc (redesign): big disc in the body's real
                // colour, glow rings that fade outwards and a light spot
                // at the top left — the same drawing as the chart.
                // Glow radii measured on the references: planets
                // 1,22 / 1,40 / 1,62 R, the Sun 1,57 / 2,0 / 2,43 R
                // (8185); the alphas are the nested-composition ones
                // (see the chart's stars), so the final brightnesses
                // read 0,35 / 0,19 / 0,07 (planets) and
                // 0,38 / 0,19 / 0,07 (Sun).
                val centerR = (maxR * 0.10f).coerceAtLeast(8f)
                if (isSun) {
                    drawCircle(color = centerColor.copy(alpha = 0.07f), radius = centerR * 2.43f, center = Offset(cx, cy))
                    drawCircle(color = centerColor.copy(alpha = 0.13f), radius = centerR * 2f, center = Offset(cx, cy))
                    drawCircle(color = centerColor.copy(alpha = 0.235f), radius = centerR * 1.57f, center = Offset(cx, cy))
                } else {
                    drawCircle(color = centerColor.copy(alpha = 0.07f), radius = centerR * 1.62f, center = Offset(cx, cy))
                    drawCircle(color = centerColor.copy(alpha = 0.13f), radius = centerR * 1.4f, center = Offset(cx, cy))
                    drawCircle(color = centerColor.copy(alpha = 0.20f), radius = centerR * 1.22f, center = Offset(cx, cy))
                }
                drawCircle(color = centerColor, radius = centerR, center = Offset(cx, cy))
                if (centerHasRings) {
                    // Saturn's rings, nearly edge-on (redesign 8154:
                    // two thin ellipses, flattening 0,12, outer edge
                    // 1,82 R and inner edge 1,53 R).
                    drawOval(
                        color = Color(0xFFD9C9A0).copy(alpha = 0.8f),
                        topLeft = Offset(cx - centerR * 1.82f, cy - centerR * 0.22f),
                        size = Size(centerR * 3.64f, centerR * 0.44f),
                        style = Stroke(width = 1.5f),
                    )
                    drawOval(
                        color = Color(0xFFD9C9A0).copy(alpha = 0.5f),
                        topLeft = Offset(cx - centerR * 1.53f, cy - centerR * 0.18f),
                        size = Size(centerR * 3.06f, centerR * 0.37f),
                        style = Stroke(width = 1f),
                    )
                }
                drawCircle(color = Color.White.copy(alpha = 0.4f), radius = centerR * 0.4f, center = Offset(cx - centerR * 0.3f, cy - centerR * 0.32f))
                // Satellite pollution dots (Earth map only): tiny faint
                // points on their low orbits, no rings, no labels — and
                // NOT tappable: only the labelled satellites (ISS, Hubble,
                // Tiangong) open a detail. The dots are deliberately much
                // smaller than the labelled satellites' dots (13.8.113,
                // the user): 0.75 dp against the 5 dp of a major entry, and
                // they do not grow with the map zoom — they stay specks.
                if (dots.isNotEmpty()) {
                    val dotR = 0.75.dp.toPx()
                    for ((index, dot) in dots.withIndex()) {
                        val ang = dot.angleDeg * PI / 180.0
                        val r = dotFractions[index] * maxR
                        drawCircle(
                            color = minorColor.copy(alpha = 0.35f),
                            radius = dotR,
                            center = Offset(
                                (cx + r * cos(ang)).toFloat(),
                                (cy - r * sin(ang)).toFloat(),
                            ),
                        )
                    }
                }
                // Entries: 50% smaller than the chart markers — small pale
                // dots with a faint glow. Principal entries are bigger and
                // always labelled; minor entries are smaller points, with
                // their label only when zoomed in (scale ≥ 1.6) — tapping
                // one opens its detail, which shows the name.
                val labelStyle = orbitLabelStyle
                val minorLabelStyle = orbitMinorLabelStyle
                // Positions into the reused arrays (same maths as
                // entryPositions, which gestures still use).
                for (i in entries.indices) {
                    val entry = entries[i]
                    val ang = (entry.angleDeg ?: PlanetMoons.orbitAngleDeg(i)) * PI / 180.0
                    val r = entryFractions.getOrElse(i) { 0f } * maxR
                    posX[i] = (cx + r * cos(ang)).toFloat()
                    posY[i] = (cy - r * sin(ang)).toFloat()
                }
                for (i in entries.indices) {
                    val entry = entries[i]
                    val pos = Offset(posX[i], posY[i])
                    val coreR = (if (entry.isMajor) 5.dp else 2.5.dp).toPx() * scale
                    // Redesign: each body in its real colour — planets
                    // in the planet's colour, moons in a pale tint of
                    // the centre body's colour. Minor bodies keep the
                    // warm dust colour. Halo in two rings tight to the
                    // disc (redesign 8153: 1,25 R and 1,55 R).
                    val dotColor = when {
                        !entry.isMajor -> minorColor
                        entry.color != null -> entry.color
                        entry.tag != null -> PlanetAppearance.forPlanet(entry.tag).base
                        else -> paleTint(centerColor)
                    }
                    drawCircle(color = dotColor.copy(alpha = 0.15f), radius = coreR * 1.55f, center = pos)
                    drawCircle(color = dotColor.copy(alpha = 0.35f), radius = coreR * 1.25f, center = pos)
                    drawCircle(color = dotColor, radius = coreR, center = pos)
                    // Saturn keeps its rings, even small — nearly
                    // edge-on, like the centre body (redesign 8185).
                    if (entry.tag == Planet.SATURN) {
                        drawOval(
                            color = Color(0xFFD9C9A0).copy(alpha = 0.8f),
                            topLeft = Offset(pos.x - coreR * 1.82f, pos.y - coreR * 0.22f),
                            size = Size(coreR * 3.64f, coreR * 0.44f),
                            style = Stroke(width = 1f),
                        )
                    }
                }
                // Labels: only for a moon that is actually visible on
                // screen — a moon off screen used to get its label
                // pinned to the canvas edge, so all the outer moons
                // piled their names on the top and bottom edges. And
                // only when the label does not overlap one already
                // drawn, so a dense field (Saturn's 140+ minor moons)
                // stays readable. Principal entries go first, so they
                // always keep their label; a minor moon without room
                // stays a dot and shows its name when tapped.
                drawnLabelRects.clear()
                for (i in labelOrder) {
                    val entry = entries[i]
                    val pos = Offset(posX[i], posY[i])
                    val name = entry.name
                    if (!entry.isMajor && scale < 1.6f) continue
                    if (pos.x < 0f || pos.x > wPx || pos.y < 0f || pos.y > hPx) continue
                    val coreR = (if (entry.isMajor) 5.dp else 2.5.dp).toPx() * scale
                    val style = if (entry.isMajor) labelStyle else minorLabelStyle
                    val layout = labelLayouts.getOrPut(Triple(name, entry.isMajor, ink.value.toLong())) {
                        textMeasurer.measure(name, style)
                    }
                    val labelW = layout.size.width.toFloat()
                    val labelH = layout.size.height.toFloat()
                    // Labels sit right of the dot — but a body near
                    // the right edge had its label clipped off-screen
                    // (outermost moons, planets at the edge of the
                    // solar map). Flip it to the left of the dot when
                    // it would overflow, and keep it inside the canvas
                    // vertically (a body at the very top/bottom had its
                    // label half cut too).
                    var lx = pos.x + coreR + 4.dp.toPx()
                    if (lx + labelW > wPx) lx = pos.x - coreR - 4.dp.toPx() - labelW
                    lx = lx.coerceIn(0f, (wPx - labelW).coerceAtLeast(0f))
                    val ly = (pos.y - 8.sp.toPx()).coerceIn(0f, (hPx - labelH).coerceAtLeast(0f))
                    val rect = Rect(lx, ly, lx + labelW, ly + labelH)
                    if (drawnLabelRects.any { it.overlaps(rect) }) continue
                    drawnLabelRects.add(rect)
                    drawText(layout, topLeft = Offset(lx, ly))
                }
            }
        }
        Text(
            stringResource(hintRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
