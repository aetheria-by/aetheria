package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.Astro
import dev.aetheria.data.Astronomers
import dev.aetheria.data.Comets
import dev.aetheria.data.DeepSky
import dev.aetheria.data.Forecast
import dev.aetheria.data.HistoricObjects
import dev.aetheria.data.IssLive
import dev.aetheria.data.MessierCatalog
import dev.aetheria.data.MeteorShowers
import dev.aetheria.data.MinorMoon
import dev.aetheria.data.minorMoons // DU (2026-12-10): extension em MinorMoons.kt — sem este import, PlanetMoons.minorMoons() não resolve (build 50).
import dev.aetheria.data.Planet
import dev.aetheria.data.PlanetAppearance
import dev.aetheria.data.PlanetMoons
import dev.aetheria.data.Planets
import dev.aetheria.data.PlanetState
import dev.aetheria.data.Prefs
import dev.aetheria.data.Satellites
import dev.aetheria.data.Shower
import dev.aetheria.data.SkyChart
import dev.aetheria.data.SkyPointer
import dev.aetheria.data.SmallBodies
import dev.aetheria.data.WeatherInfo
import dev.aetheria.ui.detail.Gap
import dev.aetheria.ui.detail.Note
import dev.aetheria.ui.detail.pctOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.tan
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.glassBorderColor
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassOnLightContentColor
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.TopCircleButtonSize

/**
 * Search the whole sky catalogue — stars, planets, planet moons,
 * satellites, Messier objects, constellations, comets, meteor showers,
 * black holes and quasars (plus the Sun and the Moon) — not only what
 * is visible now: objects below the horizon show their position and
 * next visibility, or that they are never visible from this latitude.
 *
 * TOP ROW: ONLY the back circle at the LEFT EDGE (83 px diameter, small
 * chevron centred inside, #1B1B1B). NO "Buscar" pill: the input field below
 * is already visible and focused with the keyboard shown, so the pill was
 * redundant. The field uses the standard text-field height so the text is
 * not clipped.
 *
 * LIST: big single-column rows, ONE object per row: name + info on the LEFT,
 * the object BIG in 3D on the RIGHT — same font and same sizes as the detail
 * screen, via the shared [DetailStyle] (name = headlineMedium, info =
 * bodyLarge, sphere = 160 dp). Every result is a normal row, including
 * the first (best match) — no featured big card at the top (the user,
 * 2026-12-08). The whole group (text + star) is centred
 * horizontally; the text block is vertically centred against the star; the
 * text lines have the SAME spacing between all of them (20 px). The green
 * "Visível agora" dot sits vertically aligned with the centre of the text
 * line it is next to. The star glow halo is 5% smaller than on the detail
 * screen (glowScale 0.95). Magnitude appears ONLY in details, NEVER in the
 * list — except comets, which show theirs (faint ones marked telescope-only,
 * see [addCometHit]). NO divider lines, NO cards — rows are loose clickable rows.
 *
 * MATCHING: the query and the names are normalised (lowercase + accents
 * stripped with java.text.Normalizer, so "sirio" finds Sirius and "galaxia"
 * finds "galáxia"); partial names (substring/prefix: "betel" finds
 * Betelgeuse), designations ("m42" finds the Orion Nebula — spaces stripped
 * for the comparison) and common names all match; light typo tolerance —
 * Levenshtein distance ≤ 2, for queries of 4+ characters, on each word of
 * the name. A compact alias map covers the ~20 brightest stars'
 * alternate/Portuguese names (see [STAR_ALIASES]).
 *
 * CATEGORY SEARCH: typing a category word lists everything of that category
 * (capped at ~30, brightest first): "estrela" → stars, "planeta" → planets,
 * "lua" → the Moon and the principal moons, "galáxia" → galaxies, "nebulosa" → nebulas, "buraco negro" → black holes,
 * "constelação" → constellations, "cometa" → comets, "satélite" →
 * satellites, "chuva de meteoros" → meteor showers, "quasar" → quasars.
 * The category word is matched normalised (accents stripped) against a
 * small multilingual keyword table (Portuguese + English, see
 * [CATEGORY_WORDS]); an exact match wins at any length, a prefix match
 * needs 3+ characters so a one-letter query does not swallow the name
 * search. A category match does NOT skip the name search any more: the
 * name search still runs and its hits are appended (deduped by key), so a
 * query that is both a category prefix and a name — "gal" is a prefix of
 * "galaxia" and of "Galileu" — finds both.
 *
 * VISIBILITY: computed from the object's RA/Dec with [Astro.skyPosition]:
 * above the horizon now → "Visível agora" (green dot); otherwise the first
 * rise in the next 24 h (10-min steps) → "Nasce às HH:MM"; if it never
 * rises in 24 h but its best altitude is above 0° → "Melhor às HH:MM"; if
 * its maximum altitude is below 0° (90 − |lat − dec| < 0) → "Nunca visível
 * desta latitude". Satellites use their real passes instead (a pass in
 * progress → visible now; the next pass → "Próxima passagem HH:MM").
 *
 * PER-KIND ROW VISUALS (same procedural renderers as the detail screen,
 * static here — no rotation, no drag): stars → the star sphere (real colour
 * + granulation + limb darkening + spikes, halo × 0.95); planets → the planet
 * sphere (bands, Saturn's rings, no spikes); the Sun → the SDO texture when
 * loaded, else the simulated G2V sphere; the Moon → the mottled Moon sphere;
 * Messier → a ring marker; constellations → their anchor star's sphere;
 * comets → nucleus + coma + ion tail (away from the Sun) + curved dust tail,
 * simplified (detailed = false); satellites → their real shape, procedural
 * (ISS = truss + BLUE panels, Tiangong = module + panels, Hubble = tube +
 * GOLDEN panels); black holes → the EHT-style rendering (black shadow +
 * thick bright photon ring, one side brighter, soft orange glow); quasars →
 * the star-like quasar marker; showers → the starburst. Individual METEORS
 * do NOT appear (transient); METEOR SHOWERS do, with radiant, peak and ZHR.
 *
 * TAPPING a result centres the chart on the object ([onCenterChart] with
 * the object's current RA/Dec) and the chart opens its details — the tap
 * carries the exact object tapped, so the details open every time instead
 * of the chart guessing the nearest object. The chart is pushed ON TOP of
 * the search ([onOpenChart] first, then [onCenterChart]), so closing the
 * detail goes back to the search — query and list position restored via
 * [SearchReturnState] — instead of the sky tab. The [onOpenPointer] param
 * is kept for compatibility but no tap uses it any more.
 *
 * RATOMILTON: a thank-you character (13.8.14), not a sky object, not a
 * person of astronomy and not history — he lives only in the search. He
 * is found ONLY by his explicit aliases ("felina", "ratomilton", see
 * [RATOMILTON_ALIASES]): the generic name matching is never applied to
 * him, because "rato" is a substring of "ratomilton" and would wrongly
 * surface him for "Rato". His tap does NOT centre the chart — the search
 * screen opens his own detail ([RatomiltonDetailScreen]) itself.
 */
@Composable
internal fun ObjectSearchScreen(
    forecast: Forecast,
    onBack: () -> Unit,
    onOpenPointer: (SkyPointer.SkyTarget) -> Unit = {},
    onOpenChart: () -> Unit = {},
    onCenterChart: (Double, Double, Picked?) -> Unit = { _, _, _ -> },
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    // Coletado, não lido uma vez: mudar unidades/24h com a tela aberta
    // (ou por baixo dela) tem de se refletir sem recriar a tela.
    val settings by remember(context) { Prefs(context).settings }.collectAsState()
    val zone = forecast.zone
    val fmt = remember(settings, zone) { Fmt(settings, zone) }
    val lat = forecast.latitude
    val lon = if (forecast.longitude.isNaN()) 0.0 else forecast.longitude
    // Same 60 s live ticker as the chart: positions and passes stay live.
    // Initialised from the device clock, not the model time (which can
    // be up to an hour stale): the first minute used to show positions
    // as of the forecast hour.
    var liveNow by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            liveNow = System.currentTimeMillis() / 1000
        }
    }
    val now = liveNow
    val date = remember(now, zone) { Instant.ofEpochSecond(now).atZone(zone).toLocalDate() }
    // The live positions move slowly, so the search clock is bucketed:
    // a minute tick used to rebuild the whole result list (and re-run
    // Planets.states, ~1.150 Kepler evaluations) on the main thread
    // while the user was typing or reading. Five minutes moves a planet
    // by far less than the pointing tolerance, and the satellite passes
    // (48 h window) are bucketed to 15 min.
    val searchNow = now / 300 * 300
    val passBucket = now / 900

    // Restored from [SearchReturnState] when coming back from a chart
    // detail opened from a result, so the query survives the round trip —
    // as a TextFieldValue with the cursor at the END of the query, so
    // coming back does not drop the cursor at position 0. (A plain
    // String restores with the cursor at the start.)
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(SearchReturnState.query, TextRange(SearchReturnState.query.length)),
        )
    }
    // "See all": the list first shows a page of results and a button to
    // reveal the whole catalogue. Reset on every new query — but kept
    // in [SearchReturnState] for the query it was opened on, so coming
    // back from a detail returns to the full list the user left, not
    // the first page (rememberSaveable alone lost it: the search
    // leaves the composition under the chart, and the reset effect
    // below ran again on the way back).
    var showAll by rememberSaveable { mutableStateOf(SearchReturnState.showAll) }
    // Ratomilton's detail, opened from his search hit (never the chart):
    // null shows the search list, non-null shows his detail instead.
    var ratomiltonPick by remember { mutableStateOf<Picked.Ratomilton?>(null) }
    // List position, restored from [SearchReturnState] on the way back
    // from a chart detail (same round trip as the query).
    val searchListState = remember {
        LazyListState(SearchReturnState.firstVisibleItemIndex, SearchReturnState.firstVisibleItemScrollOffset)
    }
    // Keep the return state current: the query on every change, the list
    // position when this screen leaves the composition (a result tap or
    // the back button). The query is saved continuously because the
    // DisposableEffect below would only see the first composition's value.
    LaunchedEffect(query) { SearchReturnState.query = query.text }
    DisposableEffect(Unit) {
        onDispose {
            SearchReturnState.firstVisibleItemIndex = searchListState.firstVisibleItemIndex
            SearchReturnState.firstVisibleItemScrollOffset = searchListState.firstVisibleItemScrollOffset
        }
    }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val qNorm = normalize(query.text.trim()).replace(WHITESPACE_REGEX, " ")
    LaunchedEffect(qNorm) {
        if (qNorm != SearchReturnState.showAllQuery) {
            showAll = false
            SearchReturnState.showAll = false
            SearchReturnState.showAllQuery = qNorm
        }
    }

    // Satellites load lazily: opening the search used to fetch the
    // TLEs and compute 48 h of passes before a single character was
    // typed, for results that mostly never mention a satellite. They
    // load once the query can actually produce a satellite hit (see
    // [needsSatellites]) and stay loaded for the session, so typing
    // around the match does not reload them. The Sun photo is lazier
    // still: the Sun row loads it itself when composed (addSunHit).
    var satellitesWanted by rememberSaveable { mutableStateOf(needsSatellites(qNorm)) }
    LaunchedEffect(qNorm) { if (needsSatellites(qNorm)) satellitesWanted = true }
    val satelliteFixes: Pair<IssLive.Fix?, Map<Satellites.Tracked, SatelliteLive.Fix?>> =
        if (satellitesWanted) rememberSatelliteFixes(searchNow) else null to emptyMap()
    val (issFix, satFixes) = satelliteFixes
    val passes by produceState<Satellites.Result?>(initialValue = null, lat, lon, passBucket, satellitesWanted) {
        value = if (satellitesWanted) Satellites.loadPasses(context, lat, lon, now) else null
    }

    // Tapping a result centres the chart AND opens its details — but the
    // chart must be pushed ON TOP of the search, not replace it: the plain
    // centre-chart callback drops the current screen from the stack, so
    // back from the detail used to land on the sky tab instead of the
    // search. Pushing first and then centring leaves [..., SEARCH,
    // SKYCHART], so back returns to this search (query + position kept
    // via [SearchReturnState]); the centre callback's own stack rewrite
    // keeps the search underneath (it drops only the pushed chart and
    // re-adds it).
    val centerChartFromSearch: (Double, Double, Picked?) -> Unit = { ra, dec, picked ->
        // 13.8.113 (the user): closing the detail must NOT reopen the
        // keyboard — coming back here is not asking to search again.
        // The search leaves the composition while the chart is on top,
        // so its focus LaunchedEffect runs again on the way back; this
        // flag tells it to skip the focus + keyboard that one time.
        SearchReturnState.suppressKeyboardOnce = true
        onOpenChart()
        onCenterChart(ra, dec, picked)
    }

    // A busca corre fora da thread principal, com debounce: cada tecla
    // reconstruía a lista inteira na main (catálogo todo, posições,
    // visibilidades) e ainda pagava Planets.states (~1 150 avaliações
    // de Kepler) no mesmo soluço. Agora espera 120 ms pela pausa de
    // escrita e constrói em Dispatchers.Default; os resultados
    // anteriores ficam no ecrã até os novos chegarem, por isso escrever
    // não pisca para "nada encontrado" nem perde a posição da lista.
    // O estado guarda a consulta a que os resultados pertencem, para
    // distinguir "ainda a procurar" de "procurado, sem resultados".
    // Os callbacks entram por rememberUpdatedState e são lidos no
    // toque, nunca capturados na construção: um resultado construído
    // fora da main abre a carta exatamente como antes.
    val latestCenterChart by rememberUpdatedState(centerChartFromSearch)
    val openRatomilton: () -> Unit = { ratomiltonPick = Picked.Ratomilton; keyboard?.hide() }
    val latestOpenRatomilton by rememberUpdatedState(openRatomilton)
    val searchState by produceState<Pair<String, List<SearchHit>>?>(
        initialValue = null,
        // passes/fixes only change while a satellite query is live
        // (they stay null/empty otherwise), and the Sun photo is not a
        // key at all any more — so an unrelated query no longer
        // rebuilds its results when a TLE, a pass list or the SDO
        // frame lands.
        qNorm, searchNow, date, lat, lon, zone, fmt, passes, issFix, satFixes,
    ) {
        if (qNorm.isEmpty()) {
            value = qNorm to emptyList()
            return@produceState
        }
        delay(SEARCH_DEBOUNCE_MS)
        value = qNorm to withContext(Dispatchers.Default) {
            val planetStates = Planets.states(searchNow, date, lat, lon, zone)
            buildSearchResults(
                qNorm, searchNow, date, lat, lon, zone, fmt, planetStates, passes, issFix, satFixes,
                onCenterChart = { ra, dec, picked -> latestCenterChart(ra, dec, picked) },
                onOpenRatomilton = { latestOpenRatomilton() },
            )
        }
    }
    val results: List<SearchHit> = searchState?.second ?: emptyList()
    val searchPending = qNorm.isNotEmpty() && searchState?.first != qNorm

    // The field is always visible, focused, with the keyboard up, so the
    // screen never opens empty: the user types straight away — except
    // on the way back from a detail opened from a result (13.8.113):
    // then the flag set by centerChartFromSearch skips the focus and
    // the keyboard that one time, and clears any focus the field kept,
    // so the keyboard does not pop back up on its own. Tapping the
    // field still focuses it normally. (Edge case, noted not hidden:
    // if the user leaves the chart for Início instead of closing the
    // detail back to the search, the flag stays set and the next fresh
    // entry skips the keyboard once — one tap on the field restores it.)
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        if (SearchReturnState.suppressKeyboardOnce) {
            SearchReturnState.suppressKeyboardOnce = false
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            // A short delay so the field is laid out before the focus request
            // lands — without it the keyboard often never opens on first entry.
            delay(200)
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    // Ratomilton's detail replaces the search list while open; back
    // returns to the list, with the query kept. This runs after every
    // hook above, so the early return below never skips one.
    BackHandler(enabled = ratomiltonPick != null) { ratomiltonPick = null }
    ratomiltonPick?.let { pick ->
        RatomiltonDetailScreen(pick, onBack = { ratomiltonPick = null })
        return
    }

    // Remembered outside the list DSL: a keystroke recomposes this
    // screen, and re-slicing the results / re-matching the category
    // there rebuilt the list content even though the results had not
    // changed yet.
    // "Mostrar todas" só vale para os resultados da consulta atual: com
    // resultados da consulta anterior ainda no ecrã (debounce), o botão
    // gravava showAll para a consulta nova e a lista nova já abria toda
    // — o vazamento para a query seguinte.
    val resultsCurrent = searchState?.first == qNorm
    val effectiveShowAll = showAll && resultsCurrent &&
        SearchReturnState.showAllQuery == qNorm
    val shown = remember(results, effectiveShowAll) {
        if (effectiveShowAll) results else results.take(SEARCH_INITIAL_LIMIT)
    }
    val showAllFeminine = remember(searchState?.first, qNorm) {
        when (categoryFor(searchState?.first ?: qNorm)) {
            SearchCategory.STAR, SearchCategory.GALAXY,
            SearchCategory.NEBULA, SearchCategory.CONSTELLATION,
            SearchCategory.SHOWER, SearchCategory.HISTORY,
            SearchCategory.MOON -> true
            else -> false
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // Cabeçalho numa só linha: a seta de voltar e o campo de busca
        // lado a lado, centrados na vertical — a seta numa linha própria
        // por cima do campo ficava desalinhada com ele (sem margem
        // horizontal, enquanto o campo tinha 16 dp). O toque volta à tela
        // anterior (onBack = pop); a busca fica guardada e é reposta ao
        // voltar a ela, como no regresso a partir de um detalhe.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchCircleButton(onClick = onBack, alignEnd = false) {
                Icon(
                    Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.dt_back),
                    modifier = Modifier.size(20.dp),
                    // 13.8.112: no tema claro com o Glass ligado o círculo
                    // fica claro — o ícone branco some nele.
                    tint = glassOnLightContentColor(Color.White),
                )
            }
            // O campo fica nesta linha, com foco e teclado. Sem botão X.
            // Liquid glass (13.8.2): o campo vira vidro (preenchimento
            // + borda clara) com a chave ligada; desligado, exatamente
            // a cor escura de antes.
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.a5search_title)) },
                // Text left, magnifier right (the user, 2026-12-13).
                trailingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.padding(end = 16.dp).size(24.dp)) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = glassOr(Color(0xFF1B1B1B)),
                    unfocusedContainerColor = glassOr(Color(0xFF1B1B1B)),
                    // 13.8.112: no tema claro com o Glass ligado o campo
                    // fica claro — o texto branco some nele.
                    focusedTextColor = glassOnLightContentColor(Color.White),
                    unfocusedTextColor = glassOnLightContentColor(Color.White),
                    cursorColor = glassOnLightContentColor(Color.White),
                    focusedPlaceholderColor = glassOnLightContentColor(Color.White).copy(alpha = 0.6f),
                    unfocusedPlaceholderColor = glassOnLightContentColor(Color.White).copy(alpha = 0.6f),
                    focusedBorderColor = glassBorderColor(Color.Transparent),
                    unfocusedBorderColor = glassBorderColor(Color.Transparent),
                ),
                shape = RoundedCornerShape(50),
            )
        }
        Gap(12.dp)
        LazyColumn(
            state = searchListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            // Mais espaço entre os resultados (13.8.113, the user): cada
            // resultado vive dentro do seu card, e os cards respiram
            // entre si — antes as linhas ficavam coladas umas às outras.
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                qNorm.isEmpty() -> item { Note(stringResource(R.string.a5search_hint)) }
                // A procurar e ainda sem resultados anteriores: nada no
                // ecrã durante o debounce/construção, nunca um falso
                // "nada encontrado" a piscar entre teclas.
                results.isEmpty() && searchPending -> Unit
                results.isEmpty() -> item { Note(stringResource(R.string.a5search_none)) }
                else -> {
                    // First page, then a "See all" button when the catalogue
                    // has more: the old hard cap of 30 hid most of the stars.
                    // Every result is a normal row, including the first (best
                    // match): no featured big card at the top (the user,
                    // 2026-12-08).
                    items(shown, key = { it.key }) { hit ->
                        SearchRow(hit, density)
                    }
                    if (!effectiveShowAll && resultsCurrent && results.size > SEARCH_INITIAL_LIMIT) {
                        item {
                            Button(
                                onClick = {
                                    showAll = true
                                    SearchReturnState.showAll = true
                                    SearchReturnState.showAllQuery = qNorm
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).touchPhysics(),
                                shape = RoundedCornerShape(50),
                                border = glassBorderOr(null),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = glassOr(Color(0xFF1B1B1B)),
                                    // 13.8.112: no tema claro com o Glass
                                    // ligado a pílula fica clara — o texto
                                    // branco some nela.
                                    contentColor = glassOnLightContentColor(Color.White),
                                ),
                            ) {
                                Text(
                                    if (showAllFeminine) stringResource(R.string.a5search_show_all_fem)
                                    else stringResource(R.string.a5search_show_all),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The top-row circle (back). The visual circle sits exactly at the
 * screen edge (aligned to the outer side of its 48 dp touch target, so the
 * button stays easy to tap while the circle itself is at the edge).
 * 13.8.2: the circle is 56 dp — the same height as the single-line search
 * field beside it (the old 83 px was about half the field height). Liquid
 * glass: fill + light edge when on, the dark fill exactly as before when off.
 * 13.8.113 fix (the user, on device): 20% smaller — 44.8 dp — still
 * vertically centred with the field (the header Row aligns it). The
 * 48 dp touch target does NOT shrink: the circle gets smaller, the tap
 * area stays easy to hit.
 */
@Composable
private fun SearchCircleButton(
    onClick: () -> Unit,
    alignEnd: Boolean,
    content: @Composable () -> Unit,
) {
    val circleSize = TopCircleButtonSize
    val border = glassBorderOr(null)
    Box(
        Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .touchPhysics().clickable(onClick = onClick),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(circleSize)
                .background(glassOr(Color(0xFF1B1B1B)), CircleShape)
                .then(if (border != null) Modifier.border(border, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

/**
 * A big single-column result row: name + info on the LEFT, the object BIG
 * in 3D on the RIGHT — same font and sizes as the detail screen (shared
 * [DetailStyle]). The whole group is centred horizontally; the text block is
 * vertically centred against the star; every text line is spaced the same
 * (20 px). The green dot sits vertically aligned with the centre of the
 * visibility text line. No magnitude in the list, no dividers. Every
 * result lives inside its own card (13.8.113, the user) — [AppCard], the
 * app's card with rounded borders — and the tap is on the card.
 */
@Composable
private fun SearchRow(hit: SearchHit, density: Float) {
    val lineSpacing = pxToDp(SEARCH_LIST_LINE_SPACING_PX, density)
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = { hit.onTap() }) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
        Column(
            Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(lineSpacing),
        ) {
            Text(hit.title, style = DetailStyle.nameStyle())
            for (line in hit.info) {
                Text(line, style = DetailStyle.infoStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hit.visibleNow) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(Color(0xFF4CAF50), CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    hit.visibilityText,
                    style = DetailStyle.infoStyle(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        hit.visual()
        }
    }
}

/**
 * A Messier object in a list row: its real bundled photo, in a circle
 * like the grey disc in a white ring, which read as nothing
 * recognisable. The photo carries its credit under it, discreet and
 * centred within the visual's width — the same 9 sp line as the detail
 * ([DetailStyle.photoCreditStyle], credit from the photo manifest via
 * [messierPhotoCredit]); a real photo is never shown uncredited just
 * because it is a thumbnail. While the photo loads (or when the asset
 * is missing) the ring marker stays as a placeholder, with no credit
 * (there is no photo to credit yet).
 */
@Composable
private fun MessierVisual(obj: MessierCatalog.MessierObject, size: Dp, modifier: Modifier = Modifier) {
    val bitmap = rememberAssetPhotoBitmap(messierAssetPath(obj.designation))
    val credits = rememberPhotoCredits()
    if (bitmap != null) {
        Column(modifier.width(size), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.size(size).clip(CircleShape),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
            val credit = messierPhotoCredit(obj.designation, credits)
            if (credit.isNotEmpty()) {
                Text(
                    stringResource(R.string.a5chart_photo_credit, credit),
                    style = DetailStyle.photoCreditStyle(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
    } else {
        Canvas(modifier.size(size)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = minOf(this.size.width, this.size.height) * 0.32f
            drawCircle(
                color = Color.White.copy(alpha = 0.8f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f),
            )
            drawCircle(color = Color.White.copy(alpha = 0.35f), radius = r * 0.45f, center = Offset(cx, cy))
        }
    }
}

/** A planet moon in a list row: the same grey mottled sphere as its detail ([PlanetMoonDetailContent]). */
// DU (2026-12-10): the search had no moon visual — moons were not searchable at all.
@Composable
internal fun PlanetMoonVisual(name: String, size: Dp, modifier: Modifier = Modifier) {
    PlanetSphereVisual(
        app = PlanetAppearance.Appearance(
            base = Color(0xFFB8B8B8),
            mottle = listOf(Color(0xFF8A8A8A), Color(0xFFD0D0D0), Color(0xFF9A9A9A)),
        ),
        seed = name.hashCode().toLong(),
        size = size,
        rotation = SphereRotation(),
        onRotate = null,
        modifier = modifier,
    )
}

/** An exoplanet in a list row: a generic temperate-world sphere (blue with clouds). */
@Composable
internal fun ExoplanetVisual(size: Dp, modifier: Modifier = Modifier) {
    PlanetSphereVisual(
        app = PlanetAppearance.Appearance(
            base = Color(0xFF4A7FBF),
            bands = listOf(
                PlanetAppearance.Band(Color(0xFF7FB8D8), 0.40f, 0.20f),
                PlanetAppearance.Band(Color(0xFF3A6FA8), -0.30f, 0.20f),
            ),
            clouds = true,
            atmosphere = Color(0xFFB8D8F0),
        ),
        seed = "exoplanet".hashCode().toLong(),
        size = size,
        rotation = SphereRotation(),
        onRotate = null,
        modifier = modifier,
    )
}

/** A constellation's anchor star as its row visual (white sphere fallback if the anchor is not in the star table). */
@Composable
private fun AnchorStarSphere(name: String, size: Dp) {
    val star = SkyChart.stars.firstOrNull { it.name == name }
    if (star != null) {
        StarSphere(star, size, glowScale = LIST_GLOW_SCALE)
    } else {
        StarSphereVisual(
            color = Color.White,
            seed = name.hashCode().toLong(),
            granScale = 0.12f,
            size = size,
            rotation = SphereRotation(),
            onRotate = null,
            glowScale = LIST_GLOW_SCALE,
        )
    }
}

/**
 * A constellation as it is: its stick figure (thin lines + points),
 * projected from the RA/Dec of the figure stars ([SkyChart.figures]) --
 * the same thin line as the chart, no mythological figure. Procedural,
 * in code, never a PNG. Without segments (never happens for the 16
 * current constellations), falls back to the anchor star's sphere.
 */
@Composable
internal fun ConstellationFigureVisual(constellation: DeepSky.Constellation, size: Dp) {
    val figure = remember(constellation) {
        SkyChart.figures.firstOrNull { it.constellation == constellation }
    }
    val stars = remember(figure) {
        figure?.segments?.flatMap { listOf(it.first, it.second) }?.toSet()
            ?.mapNotNull { SkyChart.star(it) }.orEmpty()
    }
    if (figure == null || stars.size < 2) {
        AnchorStarSphere(constellation.anchorStar, size)
        return
    }
    Canvas(Modifier.size(size)) {
        val cx = constellation.raDeg
        val cy = constellation.decDeg
        val cosDec = cos(Math.toRadians(cy)).coerceAtLeast(0.2)
        val spanRa = stars.maxOf { (it.raDeg - cx) * cosDec } - stars.minOf { (it.raDeg - cx) * cosDec }
        val spanDec = stars.maxOf { it.decDeg } - stars.minOf { it.decDeg }
        val span = maxOf(spanRa, spanDec, 1.0)
        val scale = (this.size.minDimension * 0.42f) / span.toFloat()
        fun point(star: SkyChart.Star): Offset {
            val x = ((star.raDeg - cx) * cosDec * scale).toFloat()
            val y = (-(star.decDeg - cy) * scale).toFloat()
            return Offset(center.x + x, center.y + y)
        }
        figure.segments.forEach { (a, b) ->
            val sa = SkyChart.star(a) ?: return@forEach
            val sb = SkyChart.star(b) ?: return@forEach
            drawLine(Color.White.copy(alpha = 0.85f), point(sa), point(sb), strokeWidth = 2.dp.toPx())
        }
        stars.forEach { star ->
            val r = (5f - star.mag.coerceIn(0.0, 4.5)).coerceAtLeast(1.5)
            drawCircle(Color.White, radius = r.dp.toPx() * 0.55f, center = point(star))
        }
    }
}

// ---------------------------------------------------------------- figures & historic objects (2D procedural visuals)

/** Skin and gold colours shared by the astronomer figures (each figure draws its own clothes now). */
private val FIGURE_SKIN = Color(0xFFE8C39A)
private val FIGURE_GOLD = Color(0xFFE8C47A)

/**
 * A person of astronomy, drawn procedurally in the same flat style as the
 * satellites — but each figure is drawn whole, with its own silhouette,
 * hair, clothes and attribute, so it reads as that person without the
 * name (13.8.141: the old shared "round head + blue robe + one prop"
 * made all sixteen look alike). No figure reuses another's body: robes,
 * coats, suits, sweaters and dresses are drawn per figure, and every
 * figure carries at least two of its own traits (hair + clothing, or
 * clothing + its defining object). Not a portrait — a recognisable glyph,
 * at the same size as the other row visuals.
 */
@Composable
internal fun AstronomerVisual(figure: Astronomers.Figure, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val u = minOf(this.size.width, this.size.height) / 160f
        // The person stands slightly left of centre; the attribute sits right.
        val px = cx - 14f * u
        val py = cy + 6f * u
        // Head centre (every figure's face sits here).
        val hx = px
        val hy = py - 14f * u

        /** The face, on top of whatever hair was drawn behind it. */
        fun face() {
            drawCircle(FIGURE_SKIN, radius = 13f * u, center = Offset(hx, hy))
        }

        /** A mass of hair behind the face: the face covers the middle, so the colour shows as a ring. */
        fun hairBack(color: Color) {
            drawCircle(color, radius = 15f * u, center = Offset(hx, hy - 2f * u))
        }

        /** A long body: shoulders (px ± [top]) widening to (px ± [bottom]) at [bottomY]. Robes, mantles and dresses. */
        fun body(color: Color, top: Float = 16f * u, bottom: Float = 20f * u, bottomY: Float = py + 32f * u) {
            val path = Path().apply {
                moveTo(px - top, py + 2f * u)
                lineTo(px + top, py + 2f * u)
                lineTo(px + bottom, bottomY)
                lineTo(px - bottom, bottomY)
                close()
            }
            drawPath(path, color)
        }

        /** Hair tied up: the bun on top of the head. */
        fun bun(color: Color) {
            drawCircle(color, radius = 5.5f * u, center = Offset(hx, hy - 16f * u))
        }

        /** Round spectacles. */
        fun glasses(color: Color = Color(0xFF2E2E2E)) {
            for (sx in listOf(-6f, 6f)) {
                drawCircle(color, radius = 4.5f * u, center = Offset(hx + sx * u, hy - 1f * u), style = Stroke(width = 1.2f * u))
            }
            drawLine(color, Offset(hx - 1.5f * u, hy - 1f * u), Offset(hx + 1.5f * u, hy - 1f * u), strokeWidth = 1.2f * u)
            drawLine(color, Offset(hx - 10.5f * u, hy - 1f * u), Offset(hx - 13f * u, hy - 3f * u), strokeWidth = 1.2f * u)
            drawLine(color, Offset(hx + 10.5f * u, hy - 1f * u), Offset(hx + 13f * u, hy - 3f * u), strokeWidth = 1.2f * u)
        }

        /** A moustache: two small ellipses under the nose. */
        fun mustache(color: Color) {
            drawOval(color, topLeft = Offset(hx - 9f * u, hy + 5f * u), size = Size(8f * u, 3.5f * u))
            drawOval(color, topLeft = Offset(hx + 1f * u, hy + 5f * u), size = Size(8f * u, 3.5f * u))
        }

        /** The high white lace ruff (rufo) around the neck. */
        fun ruff() {
            for (i in -2..2) {
                drawCircle(Color.White, radius = 4.5f * u, center = Offset(hx + i * 7f * u, py + 1f * u))
            }
            drawRoundRect(
                Color.White,
                topLeft = Offset(hx - 15f * u, py - 2f * u),
                size = Size(30f * u, 6f * u),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u),
            )
        }

        fun telescope(x1: Float, y1: Float, x2: Float, y2: Float, width: Float = 5f * u) {
            drawLine(Color(0xFF8A6F4D), Offset(x1, y1), Offset(x2, y2), strokeWidth = width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color(0xFF5A4632), Offset(x2, y2), Offset(x2 + (x2 - x1) * 0.12f, y2 + (y2 - y1) * 0.12f), strokeWidth = 2f * u)
        }

        fun star4(x: Float, y: Float, r: Float, color: Color = Color.White) {
            drawLine(color, Offset(x - r, y), Offset(x + r, y), strokeWidth = 1.5f * u)
            drawLine(color, Offset(x, y - r), Offset(x, y + r), strokeWidth = 1.5f * u)
        }

        fun comet(x: Float, y: Float, len: Float) {
            drawCircle(Color.White, radius = 3f * u, center = Offset(x, y))
            drawLine(Color(0xFFB8D8FF), Offset(x, y), Offset(x + len, y - len * 0.45f), strokeWidth = 2f * u)
            drawLine(Color(0xFFE8C47A), Offset(x, y), Offset(x + len * 0.8f, y - len * 0.15f), strokeWidth = 1.5f * u)
        }

        when (figure.visual) {
            Astronomers.Visual.GALILEO -> {
                // Old man: white fringe and side locks, a long white beard
                // down to the chest, a wide dark Renaissance tunic with a
                // gold belt, and the long luneta held up to the sky.
                drawCircle(Color.White, radius = 15f * u, center = Offset(hx, hy - 2f * u))
                face()
                drawCircle(Color.White, radius = 5f * u, center = Offset(hx - 12f * u, hy + 2f * u))
                drawCircle(Color.White, radius = 5f * u, center = Offset(hx + 12f * u, hy + 2f * u))
                body(Color(0xFF4A2E2E), top = 17f * u, bottom = 22f * u)
                val beardPath = Path().apply {
                    moveTo(hx - 10f * u, hy + 4f * u)
                    lineTo(hx + 10f * u, hy + 4f * u)
                    lineTo(hx + 4f * u, py + 24f * u)
                    lineTo(hx, py + 27f * u)
                    lineTo(hx - 4f * u, py + 24f * u)
                    close()
                }
                drawPath(beardPath, Color.White)
                drawLine(Color(0xFFE8C47A), Offset(px - 19f * u, py + 14f * u), Offset(px + 19f * u, py + 14f * u), strokeWidth = 2f * u)
                telescope(px + 14f * u, py + 2f * u, px + 56f * u, py - 34f * u)
                drawCircle(Color(0xFFE8C47A), radius = 2f * u, center = Offset(px + 56f * u, py - 34f * u))
            }
            Astronomers.Visual.COPERNICUS -> {
                // Dark Renaissance beret, grey-brown hair at the sides, a
                // long dark mantle clasped at the chest, and the
                // heliocentric model: the Sun at the centre, three orbits.
                hairBack(Color(0xFF6E6357))
                face()
                rotate(-8f, Offset(hx, hy - 12f * u)) {
                    drawOval(Color(0xFF2E2A26), topLeft = Offset(hx - 15f * u, hy - 22f * u), size = Size(30f * u, 9f * u))
                }
                drawCircle(Color(0xFF2E2A26), radius = 2f * u, center = Offset(hx + 2f * u, hy - 23f * u))
                body(Color(0xFF2E3A4A), top = 17f * u, bottom = 24f * u, bottomY = py + 34f * u)
                drawCircle(FIGURE_GOLD, radius = 2.5f * u, center = Offset(hx, py + 6f * u))
                val sx = px + 42f * u
                val sy = py - 12f * u
                for (r in listOf(10f, 16f, 22f)) {
                    drawCircle(Color.White.copy(alpha = 0.7f), radius = r * u, center = Offset(sx, sy), style = Stroke(width = 1f * u))
                }
                drawCircle(FIGURE_GOLD, radius = 5f * u, center = Offset(sx, sy))
                drawCircle(Color(0xFF7FB8FF), radius = 2f * u, center = Offset(sx + 16f * u, sy - 4f * u))
            }
            Astronomers.Visual.KEPLER -> {
                // Pointed dark beard and moustache (short, dark — not
                // Galileo's long white one), a white collar over the dark
                // robe, and the elliptical orbit with the Sun at one focus.
                hairBack(Color(0xFF5A4632))
                face()
                body(Color(0xFF3A2E2E), top = 16f * u, bottom = 21f * u)
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(hx - 9f * u, py - 1f * u),
                    size = Size(18f * u, 6f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u),
                )
                val beardPath = Path().apply {
                    moveTo(hx - 8f * u, hy + 5f * u)
                    lineTo(hx + 8f * u, hy + 5f * u)
                    lineTo(hx, py + 14f * u)
                    close()
                }
                drawPath(beardPath, Color(0xFF4A3A2A))
                mustache(Color(0xFF4A3A2A))
                val ox = px + 40f * u
                val oy = py - 10f * u
                rotate(-20f, Offset(ox, oy)) {
                    drawOval(Color.White.copy(alpha = 0.8f), topLeft = Offset(ox - 22f * u, oy - 11f * u), size = Size(44f * u, 22f * u), style = Stroke(width = 1.2f * u))
                }
                drawCircle(FIGURE_GOLD, radius = 4f * u, center = Offset(ox - 10f * u, oy))
                drawCircle(Color(0xFF7FB8FF), radius = 2.5f * u, center = Offset(ox + 18f * u, oy - 8f * u))
            }
            Astronomers.Visual.NEWTON -> {
                // Long white wig to the shoulders, a dark 17th-century coat
                // with a white cravat and brass buttons, the apple falling
                // beside him, and the prism splitting light into a rainbow.
                drawCircle(Color.White, radius = 15f * u, center = Offset(hx, hy - 4f * u))
                drawCircle(Color.White, radius = 9f * u, center = Offset(hx - 13f * u, hy + 2f * u))
                drawCircle(Color.White, radius = 9f * u, center = Offset(hx + 13f * u, hy + 2f * u))
                drawCircle(Color.White, radius = 6f * u, center = Offset(hx - 12f * u, hy + 10f * u))
                drawCircle(Color.White, radius = 6f * u, center = Offset(hx + 12f * u, hy + 10f * u))
                face()
                body(Color(0xFF23232E), top = 17f * u, bottom = 21f * u)
                val cravat = Path().apply {
                    moveTo(hx - 6f * u, py + 2f * u)
                    lineTo(hx + 6f * u, py + 2f * u)
                    lineTo(hx, py + 12f * u)
                    close()
                }
                drawPath(cravat, Color.White)
                for (by in listOf(16f, 22f, 28f)) {
                    drawCircle(FIGURE_GOLD, radius = 1.5f * u, center = Offset(hx, py + by * u))
                }
                // The apple, falling: red, with a stem and motion ticks.
                drawCircle(Color(0xFFC1440E), radius = 5f * u, center = Offset(px + 26f * u, py + 18f * u))
                drawLine(Color(0xFF3E7A3E), Offset(px + 26f * u, py + 13f * u), Offset(px + 30f * u, py + 8f * u), strokeWidth = 1.5f * u)
                for (my in listOf(2f, 6f)) {
                    drawLine(Color.White.copy(alpha = 0.6f), Offset(px + 26f * u, py + my * u), Offset(px + 26f * u, py + (my + 2f) * u), strokeWidth = 1.2f * u)
                }
                // The prism: a glass triangle splitting light into a rainbow fan.
                val prism = Path().apply {
                    moveTo(px + 38f * u, py - 30f * u)
                    lineTo(px + 50f * u, py - 14f * u)
                    lineTo(px + 38f * u, py - 14f * u)
                    close()
                }
                drawPath(prism, Color(0xFFB8D8FF).copy(alpha = 0.8f))
                val rainbow = listOf(Color(0xFFC1440E), Color(0xFFE8A34A), Color(0xFFE8D44A), Color(0xFF7FB84A), Color(0xFF4A7FB8))
                for (i in rainbow.indices) {
                    drawLine(rainbow[i], Offset(px + 50f * u, py - 18f * u + i * 1.6f * u), Offset(px + 66f * u, py - 26f * u + i * 3.2f * u), strokeWidth = 1.5f * u)
                }
            }
            Astronomers.Visual.HUBBLE -> {
                // Early-20th-century dark suit with a white shirt and tie,
                // slicked-back dark hair, a pipe at the mouth, and the big
                // telescope on its tripod.
                hairBack(Color(0xFF3A3A3A))
                face()
                body(Color(0xFF1F1F24), top = 17f * u, bottom = 20f * u)
                val shirt = Path().apply {
                    moveTo(hx - 6f * u, py + 2f * u)
                    lineTo(hx + 6f * u, py + 2f * u)
                    lineTo(hx, py + 12f * u)
                    close()
                }
                drawPath(shirt, Color.White)
                drawLine(Color(0xFF8A2E2E), Offset(hx, py + 6f * u), Offset(hx, py + 22f * u), strokeWidth = 3f * u)
                drawLine(Color(0xFF5A4632), Offset(hx + 12f * u, hy + 6f * u), Offset(hx + 18f * u, hy + 6f * u), strokeWidth = 2f * u)
                drawCircle(Color(0xFF5A4632), radius = 3f * u, center = Offset(hx + 19f * u, hy + 6f * u))
                drawArc(Color.White.copy(alpha = 0.6f), 180f, 180f, false, Offset(hx + 16f * u, hy - 2f * u), Size(6f * u, 6f * u), style = Stroke(width = 1f * u))
                telescope(px + 12f * u, py - 28f * u, px + 56f * u, py - 2f * u, 9f * u)
                drawLine(Color(0xFF8A6F4D), Offset(px + 32f * u, py - 14f * u), Offset(px + 26f * u, py + 24f * u), strokeWidth = 2f * u)
                drawLine(Color(0xFF8A6F4D), Offset(px + 32f * u, py - 14f * u), Offset(px + 40f * u, py + 24f * u), strokeWidth = 2f * u)
            }
            Astronomers.Visual.SAGAN -> {
                // 70s: dark wavy hair with a scalloped fringe, a blazer
                // with wide lapels over a black turtleneck, stars around.
                drawCircle(Color(0xFF3A2E22), radius = 15f * u, center = Offset(hx, hy - 3f * u))
                face()
                for (wx in listOf(-9f, -3f, 3f, 9f)) {
                    drawCircle(Color(0xFF3A2E22), radius = 4f * u, center = Offset(hx + wx * u, hy - 11f * u))
                }
                body(Color(0xFF2E2E38), top = 17f * u, bottom = 20f * u)
                drawRoundRect(
                    Color.Black,
                    topLeft = Offset(hx - 11f * u, py - 1f * u),
                    size = Size(22f * u, 9f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u, 4f * u),
                )
                val lapelL = Path().apply {
                    moveTo(hx - 11f * u, py + 2f * u)
                    lineTo(hx - 2f * u, py + 8f * u)
                    lineTo(hx - 8f * u, py + 16f * u)
                    close()
                }
                val lapelR = Path().apply {
                    moveTo(hx + 11f * u, py + 2f * u)
                    lineTo(hx + 2f * u, py + 8f * u)
                    lineTo(hx + 8f * u, py + 16f * u)
                    close()
                }
                drawPath(lapelL, Color(0xFF4A4A58))
                drawPath(lapelR, Color(0xFF4A4A58))
                star4(px + 34f * u, py - 26f * u, 5f * u)
                star4(px + 48f * u, py - 8f * u, 3.5f * u)
                drawCircle(Color.White, radius = 1.5f * u, center = Offset(px + 26f * u, py - 6f * u))
                star4(px + 56f * u, py - 30f * u, 3f * u, FIGURE_GOLD)
            }
            Astronomers.Visual.RUBIN -> {
                // Dark hair pulled back in a bun, round spectacles, a teal
                // dress, and the galaxy rotation curve: the spiral above,
                // the curve that rises and then stays flat.
                hairBack(Color(0xFF3A2E22))
                face()
                bun(Color(0xFF3A2E22))
                glasses()
                body(Color(0xFF3E6B6B), top = 15f * u, bottom = 19f * u)
                drawLine(Color.White.copy(alpha = 0.5f), Offset(hx - 8f * u, py + 2f * u), Offset(hx + 8f * u, py + 2f * u), strokeWidth = 1.5f * u)
                // Spiral galaxy (two arcs) + a rotation curve that flattens.
                val gx = px + 40f * u
                val gy = py - 22f * u
                drawArc(Color.White.copy(alpha = 0.85f), 200f, 140f, false, Offset(gx - 12f * u, gy - 12f * u), Size(24f * u, 24f * u), style = Stroke(width = 1.5f * u))
                drawArc(Color.White.copy(alpha = 0.85f), 20f, 140f, false, Offset(gx - 12f * u, gy - 12f * u), Size(24f * u, 24f * u), style = Stroke(width = 1.5f * u))
                drawCircle(FIGURE_GOLD, radius = 3f * u, center = Offset(gx, gy))
                val bx = px + 18f * u
                val by = py + 8f * u
                drawLine(Color.White.copy(alpha = 0.6f), Offset(bx, by + 12f * u), Offset(bx, by - 12f * u), strokeWidth = 1f * u)
                drawLine(Color.White.copy(alpha = 0.6f), Offset(bx, by + 12f * u), Offset(bx + 30f * u, by + 12f * u), strokeWidth = 1f * u)
                val curve = Path().apply {
                    moveTo(bx, by + 12f * u)
                    lineTo(bx + 8f * u, by - 2f * u)
                    lineTo(bx + 30f * u, by - 4f * u)
                }
                drawPath(curve, Color(0xFF7FB8FF), style = Stroke(width = 2f * u))
            }
            Astronomers.Visual.LEAVITT -> {
                // Dark hair in a bun, a long early-20th-century slate-blue
                // dress with a high white collar and a full skirt, and the
                // Cepheid: a pulsing star with its light curve below.
                hairBack(Color(0xFF5A4632))
                face()
                bun(Color(0xFF5A4632))
                body(Color(0xFF5A5A6E), top = 16f * u, bottom = 25f * u, bottomY = py + 34f * u)
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(hx - 8f * u, py - 1f * u),
                    size = Size(16f * u, 5f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u, 2f * u),
                )
                val sx = px + 40f * u
                val sy = py - 20f * u
                star4(sx, sy, 8f * u, FIGURE_GOLD)
                drawCircle(Color.White.copy(alpha = 0.6f), radius = 13f * u, center = Offset(sx, sy), style = Stroke(width = 1f * u))
                drawCircle(Color.White.copy(alpha = 0.35f), radius = 19f * u, center = Offset(sx, sy), style = Stroke(width = 1f * u))
                val wave = Path().apply {
                    moveTo(px + 14f * u, py + 18f * u)
                    for (i in 0..24) {
                        val wx = px + 14f * u + i * 1.6f * u
                        val wy = py + 18f * u + kotlin.math.sin(i * 0.55).toFloat() * 6f * u
                        lineTo(wx, wy)
                    }
                }
                drawPath(wave, Color(0xFF7FB8FF), style = Stroke(width = 1.5f * u))
            }
            Astronomers.Visual.EINSTEIN -> {
                // The most famous silhouette of the list: a big cloud of
                // wild white hair around the head, a bushy white moustache,
                // and a plain ribbed sweater — no robe, no coat.
                for ((dx, dy, r) in listOf(
                    Triple(0f, -16f, 11f), Triple(-14f, -10f, 10f), Triple(14f, -10f, 10f),
                    Triple(-17f, 2f, 9f), Triple(17f, 2f, 9f), Triple(0f, -20f, 9f),
                    Triple(-9f, -19f, 9f), Triple(9f, -19f, 9f),
                )) {
                    drawCircle(Color.White, radius = r * u, center = Offset(hx + dx * u, hy + dy * u))
                }
                drawCircle(FIGURE_SKIN, radius = 12f * u, center = Offset(hx, hy + 1f * u))
                mustache(Color.White)
                drawRoundRect(
                    Color(0xFF8A7A66),
                    topLeft = Offset(hx - 18f * u, py + 0f * u),
                    size = Size(36f * u, 32f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f * u, 10f * u),
                )
                drawLine(Color(0xFF6E6357), Offset(hx - 14f * u, py + 6f * u), Offset(hx + 14f * u, py + 6f * u), strokeWidth = 1.5f * u)
                drawLine(Color(0xFF6E6357), Offset(hx - 14f * u, py + 10f * u), Offset(hx + 14f * u, py + 10f * u), strokeWidth = 1.5f * u)
            }
            Astronomers.Visual.HAWKING -> {
                // Seated in the motorised wheelchair — the chair is the
                // figure, not an accessory: backrest, seat, a big spoked
                // rear wheel and a small front wheel. Dark suit with shirt
                // and tie, round spectacles, and the voice-synthesiser
                // screen on its arm.
                drawCircle(Color(0xFF8A8A8A), radius = 14f * u, center = Offset(hx, hy - 3f * u))
                face()
                glasses()
                drawRoundRect(
                    Color(0xFF1F1F24),
                    topLeft = Offset(hx - 15f * u, py - 2f * u),
                    size = Size(30f * u, 18f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u, 6f * u),
                )
                val shirt = Path().apply {
                    moveTo(hx - 5f * u, py - 2f * u)
                    lineTo(hx + 5f * u, py - 2f * u)
                    lineTo(hx, py + 7f * u)
                    close()
                }
                drawPath(shirt, Color.White)
                drawLine(Color(0xFF8A2E2E), Offset(hx, py + 3f * u), Offset(hx, py + 14f * u), strokeWidth = 2.5f * u)
                // Backrest and seat of the wheelchair.
                drawLine(Color(0xFF8A8A8A), Offset(hx - 16f * u, py - 4f * u), Offset(hx - 16f * u, py + 16f * u), strokeWidth = 2.5f * u)
                drawLine(Color(0xFF8A8A8A), Offset(hx - 16f * u, py + 16f * u), Offset(hx + 14f * u, py + 16f * u), strokeWidth = 2.5f * u)
                // Big rear wheel with spokes, small front wheel, footrest.
                val wheelC = Offset(hx - 4f * u, py + 26f * u)
                drawCircle(Color.White.copy(alpha = 0.85f), radius = 12f * u, center = wheelC, style = Stroke(width = 2f * u))
                for (a in 0 until 4) {
                    val ang = a * PI / 4.0
                    val dx = kotlin.math.cos(ang).toFloat() * 11f * u
                    val dy = kotlin.math.sin(ang).toFloat() * 11f * u
                    drawLine(Color.White.copy(alpha = 0.6f), Offset(wheelC.x + dx, wheelC.y + dy), Offset(wheelC.x - dx, wheelC.y - dy), strokeWidth = 1f * u)
                }
                drawCircle(Color(0xFF8A8A8A), radius = 2.5f * u, center = wheelC)
                drawCircle(Color.White.copy(alpha = 0.85f), radius = 6f * u, center = Offset(hx + 16f * u, py + 30f * u), style = Stroke(width = 1.5f * u))
                drawLine(Color(0xFF8A8A8A), Offset(hx + 14f * u, py + 16f * u), Offset(hx + 20f * u, py + 30f * u), strokeWidth = 2f * u)
                // The voice synthesiser screen on its arm.
                drawLine(Color(0xFF8A8A8A), Offset(hx + 12f * u, py + 14f * u), Offset(hx + 26f * u, py - 4f * u), strokeWidth = 2f * u)
                drawRoundRect(
                    Color(0xFF2E5A8A),
                    topLeft = Offset(hx + 22f * u, py - 14f * u),
                    size = Size(18f * u, 13f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u, 2f * u),
                )
                drawLine(Color.White, Offset(hx + 25f * u, py - 10f * u), Offset(hx + 37f * u, py - 10f * u), strokeWidth = 1f * u)
                drawLine(Color.White, Offset(hx + 25f * u, py - 6f * u), Offset(hx + 33f * u, py - 6f * u), strokeWidth = 1f * u)
            }
            Astronomers.Visual.TYCHO -> {
                // Moustache and a small pointed goatee, the high white lace
                // ruff around the neck, a noble dark doublet with gold
                // buttons, and the sextant: a 60° sector with ticks.
                hairBack(Color(0xFF8A7F72))
                face()
                mustache(Color(0xFF3A2E22))
                val goatee = Path().apply {
                    moveTo(hx - 4f * u, hy + 8f * u)
                    lineTo(hx + 4f * u, hy + 8f * u)
                    lineTo(hx, hy + 14f * u)
                    close()
                }
                drawPath(goatee, Color(0xFF3A2E22))
                body(Color(0xFF3A2A4A), top = 16f * u, bottom = 20f * u)
                for (by in listOf(10f, 16f, 22f)) {
                    drawCircle(FIGURE_GOLD, radius = 1.5f * u, center = Offset(hx, py + by * u))
                }
                ruff()
                val qx = px + 40f * u
                val qy = py + 2f * u
                drawLine(Color(0xFFE8C47A), Offset(qx, qy), Offset(qx - 17f * u, qy - 10f * u), strokeWidth = 2f * u)
                drawLine(Color(0xFFE8C47A), Offset(qx, qy), Offset(qx, qy - 20f * u), strokeWidth = 2f * u)
                drawArc(Color(0xFFE8C47A), 210f, 60f, false, Offset(qx - 20f * u, qy - 20f * u), Size(40f * u, 40f * u), style = Stroke(width = 2f * u))
                for (a in 0..3) {
                    val ang = (210 + a * 20) * PI / 180.0
                    val x1 = qx + kotlin.math.cos(ang).toFloat() * 20f * u
                    val y1 = qy + kotlin.math.sin(ang).toFloat() * 20f * u
                    val x2 = qx + kotlin.math.cos(ang).toFloat() * 16f * u
                    val y2 = qy + kotlin.math.sin(ang).toFloat() * 16f * u
                    drawLine(Color(0xFFE8C47A), Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.2f * u)
                }
            }
            Astronomers.Visual.CAROLINE -> {
                // Grey hair under a white 18th-century mob cap with a
                // frilled edge, a long mauve dress with a white fichu, a
                // small telescope on its stand, and her comet.
                hairBack(Color(0xFFD8D8D8))
                face()
                drawArc(Color.White, 180f, 180f, false, Offset(hx - 14f * u, hy - 14f * u), Size(28f * u, 28f * u), style = Stroke(width = 4f * u))
                for ((dx, dy) in listOf(-11f to -9f, 0f to -13f, 11f to -9f)) {
                    drawCircle(Color.White, radius = 3.5f * u, center = Offset(hx + dx * u, hy + dy * u))
                }
                body(Color(0xFF6B4A5A), top = 16f * u, bottom = 25f * u, bottomY = py + 34f * u)
                val fichu = Path().apply {
                    moveTo(hx - 7f * u, py + 2f * u)
                    lineTo(hx + 7f * u, py + 2f * u)
                    lineTo(hx, py + 11f * u)
                    close()
                }
                drawPath(fichu, Color.White)
                telescope(px + 12f * u, py - 28f * u, px + 46f * u, py - 40f * u)
                drawLine(Color(0xFF8A6F4D), Offset(px + 28f * u, py - 34f * u), Offset(px + 24f * u, py + 20f * u), strokeWidth = 2f * u)
                comet(px + 44f * u, py + 12f * u, 18f * u)
            }
            Astronomers.Visual.PAYNE -> {
                // 1920s bob: dark hair framing the face with a straight
                // fringe, a straight brown dress with a dropped waist and a
                // white collar, and a stellar spectrum: a band of colour
                // with dark hydrogen lines.
                drawCircle(Color(0xFF3A2E22), radius = 15f * u, center = Offset(hx, hy - 2f * u))
                face()
                drawRoundRect(
                    Color(0xFF3A2E22),
                    topLeft = Offset(hx - 15f * u, hy - 2f * u),
                    size = Size(7f * u, 16f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u),
                )
                drawRoundRect(
                    Color(0xFF3A2E22),
                    topLeft = Offset(hx + 8f * u, hy - 2f * u),
                    size = Size(7f * u, 16f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u),
                )
                drawRoundRect(
                    Color(0xFF5A4A3A),
                    topLeft = Offset(hx - 15f * u, py + 2f * u),
                    size = Size(30f * u, 30f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u, 4f * u),
                )
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(hx - 8f * u, py + 1f * u),
                    size = Size(16f * u, 4f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u, 2f * u),
                )
                val sx = px + 12f * u
                val sy = py - 26f * u
                val bands = listOf(Color(0xFFB84A39), Color(0xFFE8A34A), Color(0xFFE8D44A), Color(0xFF7FB84A), Color(0xFF4A7FB8))
                for (i in bands.indices) {
                    drawRect(bands[i], topLeft = Offset(sx + i * 9f * u, sy), size = Size(9f * u, 10f * u))
                }
                for (lx in listOf(6f, 20f, 33f)) {
                    drawLine(Color.Black, Offset(sx + lx * u, sy), Offset(sx + lx * u, sy + 10f * u), strokeWidth = 2f * u)
                }
                star4(px + 38f * u, py + 12f * u, 6f * u, FIGURE_GOLD)
            }
            Astronomers.Visual.CANNON -> {
                // Dark hair in an updo, a long dark teal dress with a white
                // collar, and the spectral classes: seven stars, one per
                // class, with its letter below (O B A F G K M).
                hairBack(Color(0xFF3A2E22))
                face()
                bun(Color(0xFF3A2E22))
                body(Color(0xFF2E4A5A), top = 16f * u, bottom = 25f * u, bottomY = py + 34f * u)
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(hx - 8f * u, py + 1f * u),
                    size = Size(16f * u, 4f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u, 2f * u),
                )
                val letters = listOf("O", "B", "A", "F", "G", "K", "M")
                val y0 = py - 34f * u
                for (i in letters.indices) {
                    val sx = px + 14f * u + i * 8f * u
                    drawCircle(Color.White, radius = 2.5f * u, center = Offset(sx, y0))
                    drawIntoCanvas { canvas ->
                        val paint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            textAlign = android.graphics.Paint.Align.CENTER
                            color = android.graphics.Color.WHITE
                            textSize = 9f * u
                        }
                        canvas.nativeCanvas.drawText(letters[i], sx, y0 + 14f * u, paint)
                    }
                }
                drawLine(Color.White.copy(alpha = 0.6f), Offset(px + 12f * u, y0 + 18f * u), Offset(px + 62f * u, y0 + 18f * u), strokeWidth = 1f * u)
            }
            Astronomers.Visual.MITCHELL -> {
                // Dark 19th-century bonnet framing the face, tied under the
                // chin, a wide steel-blue dress with a shawl, a telescope
                // on its tripod, and her comet.
                drawCircle(Color(0xFF3A2E2E), radius = 15f * u, center = Offset(hx, hy - 2f * u))
                face()
                drawArc(Color(0xFF3A2E2E), 180f, 180f, false, Offset(hx - 14f * u, hy - 13f * u), Size(28f * u, 28f * u), style = Stroke(width = 5f * u))
                drawLine(Color(0xFF3A2E2E), Offset(hx - 10f * u, hy + 9f * u), Offset(hx - 6f * u, hy + 16f * u), strokeWidth = 1.5f * u)
                drawLine(Color(0xFF3A2E2E), Offset(hx + 10f * u, hy + 9f * u), Offset(hx + 6f * u, hy + 16f * u), strokeWidth = 1.5f * u)
                body(Color(0xFF4A5A6B), top = 16f * u, bottom = 27f * u, bottomY = py + 34f * u)
                val shawl = Path().apply {
                    moveTo(hx - 15f * u, py + 2f * u)
                    lineTo(hx + 15f * u, py + 2f * u)
                    lineTo(hx, py + 12f * u)
                    close()
                }
                drawPath(shawl, Color(0xFF6B7A8A))
                telescope(px + 14f * u, py - 24f * u, px + 46f * u, py - 38f * u)
                drawLine(Color(0xFF8A6F4D), Offset(px + 30f * u, py - 31f * u), Offset(px + 26f * u, py + 18f * u), strokeWidth = 2f * u)
                comet(px + 42f * u, py + 10f * u, 22f * u)
                star4(px + 22f * u, py + 18f * u, 4f * u)
            }
            Astronomers.Visual.BELL -> {
                // 1960s: a dark bob with a gold headband, a straight
                // mustard shift dress with a white collar, and the pulsar:
                // the star, its two sweeping beams, and the periodic signal
                // — regular ticks — underneath.
                drawCircle(Color(0xFF3A2E22), radius = 15f * u, center = Offset(hx, hy - 2f * u))
                face()
                drawRoundRect(
                    Color(0xFF3A2E22),
                    topLeft = Offset(hx - 15f * u, hy - 2f * u),
                    size = Size(7f * u, 14f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u),
                )
                drawRoundRect(
                    Color(0xFF3A2E22),
                    topLeft = Offset(hx + 8f * u, hy - 2f * u),
                    size = Size(7f * u, 14f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u),
                )
                drawArc(FIGURE_GOLD, 180f, 180f, false, Offset(hx - 13f * u, hy - 12f * u), Size(26f * u, 26f * u), style = Stroke(width = 2f * u))
                drawRoundRect(
                    Color(0xFFB8862E),
                    topLeft = Offset(hx - 14f * u, py + 2f * u),
                    size = Size(28f * u, 28f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u, 4f * u),
                )
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(hx - 7f * u, py + 1f * u),
                    size = Size(14f * u, 4f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u, 2f * u),
                )
                val sx = px + 40f * u
                val sy = py - 20f * u
                star4(sx, sy, 7f * u, FIGURE_GOLD)
                drawLine(Color(0xFF7FB8FF), Offset(sx, sy), Offset(sx + 20f * u, sy - 14f * u), strokeWidth = 2f * u)
                drawLine(Color(0xFF7FB8FF), Offset(sx, sy), Offset(sx - 20f * u, sy + 14f * u), strokeWidth = 2f * u)
                for (i in 0..4) {
                    val tx = px + 16f * u + i * 10f * u
                    drawLine(Color.White, Offset(tx, py + 22f * u), Offset(tx, py + 12f * u), strokeWidth = 1.5f * u)
                }
                drawLine(Color.White.copy(alpha = 0.5f), Offset(px + 14f * u, py + 22f * u), Offset(px + 58f * u, py + 22f * u), strokeWidth = 1f * u)
            }
        }
    }
}

/**
 * A historic space object, drawn procedurally in the same flat style as
 * the satellites (ISS, Tiangong, Hubble): simple solid shapes, no photos.
 */
@Composable
internal fun HistoricVisual(obj: HistoricObjects.HistoricObject, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val u = minOf(this.size.width, this.size.height) / 160f
        when (obj.visual) {
            HistoricObjects.Visual.SPUTNIK -> {
                // A polished sphere with four whip antennas + signal arcs.
                drawCircle(Color(0xFFC8C8C8), radius = 16f * u, center = Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.5f), radius = 6f * u, center = Offset(cx - 5f * u, cy - 6f * u))
                for ((dx, dy) in listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)) {
                    drawLine(Color.White, Offset(cx + dx * 10f * u, cy + dy * 10f * u), Offset(cx + dx * 30f * u, cy + dy * 30f * u), strokeWidth = 1.5f * u)
                }
                drawArc(Color.White.copy(alpha = 0.6f), -30f, 60f, false, Offset(cx - 30f * u, cy - 30f * u), Size(60f * u, 60f * u), style = Stroke(width = 1.2f * u))
            }
            HistoricObjects.Visual.APOLLO11 -> {
                // The lunar module: gold foil body, four legs, a dish.
                drawRoundRect(Color(0xFFE8C47A), topLeft = Offset(cx - 16f * u, cy - 14f * u), size = Size(32f * u, 24f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u, 4f * u))
                drawRoundRect(Color(0xFF8A8A8A), topLeft = Offset(cx - 10f * u, cy - 26f * u), size = Size(20f * u, 12f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u, 2f * u))
                for (lx in listOf(-14f, 14f)) {
                    drawLine(Color(0xFF8A8A8A), Offset(cx + lx * u, cy + 10f * u), Offset(cx + lx * 1.5f * u, cy + 28f * u), strokeWidth = 2f * u)
                }
                drawLine(Color.White, Offset(cx - 16f * u, cy + 28f * u), Offset(cx + 16f * u, cy + 28f * u), strokeWidth = 1.5f * u)
                drawLine(Color.White, Offset(cx + 6f * u, cy - 26f * u), Offset(cx + 26f * u, cy - 40f * u), strokeWidth = 1.5f * u)
                drawCircle(Color.White, radius = 4f * u, center = Offset(cx + 28f * u, cy - 42f * u))
            }
            HistoricObjects.Visual.VOYAGER -> {
                // Bus + the big 3.7 m dish + the long boom.
                drawRoundRect(Color(0xFFB8B8B8), topLeft = Offset(cx - 14f * u, cy - 10f * u), size = Size(28f * u, 20f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u))
                drawCircle(Color.White, radius = 18f * u, center = Offset(cx - 4f * u, cy - 26f * u), style = Stroke(width = 2f * u))
                drawCircle(Color.White.copy(alpha = 0.4f), radius = 12f * u, center = Offset(cx - 4f * u, cy - 26f * u), style = Stroke(width = 1f * u))
                drawLine(Color(0xFF8A8A8A), Offset(cx + 14f * u, cy), Offset(cx + 44f * u, cy - 12f * u), strokeWidth = 3f * u)
                drawCircle(Color(0xFFE8C47A), radius = 4f * u, center = Offset(cx + 46f * u, cy - 13f * u))
                drawLine(Color(0xFF8A8A8A), Offset(cx - 14f * u, cy + 4f * u), Offset(cx - 34f * u, cy + 16f * u), strokeWidth = 2f * u)
            }
            HistoricObjects.Visual.SATURN_V -> {
                // The tall three-stage rocket, white with black bands.
                val x0 = cx - 11f * u
                drawRect(Color.White, topLeft = Offset(x0, cy - 52f * u), size = Size(22f * u, 96f * u))
                val nose = Path().apply {
                    moveTo(x0, cy - 52f * u)
                    lineTo(cx, cy - 68f * u)
                    lineTo(x0 + 22f * u, cy - 52f * u)
                    close()
                }
                drawPath(nose, Color(0xFFC1440E))
                for (by in listOf(-20f, 12f)) {
                    drawRect(Color.Black, topLeft = Offset(x0, cy + by * u), size = Size(22f * u, 4f * u))
                }
                drawRect(Color(0xFF2E5A8A), topLeft = Offset(x0, cy - 44f * u), size = Size(22f * u, 8f * u))
                for (i in 0 until 5) {
                    val ex = x0 + 1f * u + i * 4.4f * u
                    drawRect(Color(0xFF8A8A8A), topLeft = Offset(ex, cy + 44f * u), size = Size(3.4f * u, 8f * u))
                }
            }
            HistoricObjects.Visual.SHUTTLE -> {
                // The orbiter on its orange tank, flanked by the boosters.
                drawRoundRect(Color(0xFFC46A3A), topLeft = Offset(cx - 12f * u, cy - 56f * u), size = Size(24f * u, 104f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f * u, 10f * u))
                for (bx in listOf(-24f, 16f)) {
                    drawRoundRect(Color.White, topLeft = Offset(cx + bx * u, cy - 44f * u), size = Size(9f * u, 84f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u, 4f * u))
                }
                // Orbiter: white fuselage, black nose, delta wings.
                drawRoundRect(Color.White, topLeft = Offset(cx - 7f * u, cy - 34f * u), size = Size(14f * u, 52f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u, 6f * u))
                drawOval(Color.Black, topLeft = Offset(cx - 6f * u, cy - 34f * u), size = Size(12f * u, 10f * u))
                val wingL = Path().apply {
                    moveTo(cx - 7f * u, cy - 6f * u)
                    lineTo(cx - 26f * u, cy + 16f * u)
                    lineTo(cx - 7f * u, cy + 18f * u)
                    close()
                }
                val wingR = Path().apply {
                    moveTo(cx + 7f * u, cy - 6f * u)
                    lineTo(cx + 26f * u, cy + 16f * u)
                    lineTo(cx + 7f * u, cy + 18f * u)
                    close()
                }
                drawPath(wingL, Color.White)
                drawPath(wingR, Color.White)
            }
            HistoricObjects.Visual.CASSINI -> {
                // Bus + the big high-gain dish + the 11 m magnetometer boom.
                drawRoundRect(Color(0xFFB8B8B8), topLeft = Offset(cx - 13f * u, cy - 12f * u), size = Size(26f * u, 24f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u))
                drawCircle(Color.White, radius = 15f * u, center = Offset(cx, cy - 26f * u), style = Stroke(width = 2f * u))
                drawLine(Color(0xFF8A8A8A), Offset(cx + 13f * u, cy), Offset(cx + 48f * u, cy - 10f * u), strokeWidth = 2.5f * u)
                drawCircle(Color(0xFFE8C47A), radius = 3.5f * u, center = Offset(cx + 50f * u, cy - 11f * u))
                drawCircle(Color(0xFF7FB8FF), radius = 5f * u, center = Offset(cx - 20f * u, cy + 16f * u))
                drawLine(Color(0xFF8A8A8A), Offset(cx - 13f * u, cy + 8f * u), Offset(cx - 20f * u, cy + 16f * u), strokeWidth = 1.5f * u)
            }
            HistoricObjects.Visual.WEBB -> {
                // The gold hexagonal mirror above the silver sunshield kite.
                val hex = Path().apply {
                    val r = 26f * u
                    for (i in 0 until 6) {
                        val a = (60 * i - 30) * PI / 180.0
                        val hx = cx + kotlin.math.cos(a).toFloat() * r
                        val hy = cy - 22f * u + kotlin.math.sin(a).toFloat() * r
                        if (i == 0) moveTo(hx, hy) else lineTo(hx, hy)
                    }
                    close()
                }
                drawPath(hex, Color(0xFFE8C47A))
                drawLine(Color(0xFF8A6F4D), Offset(cx - 22f * u, cy - 22f * u), Offset(cx + 22f * u, cy - 22f * u), strokeWidth = 1f * u)
                val shield = Path().apply {
                    moveTo(cx - 34f * u, cy + 14f * u)
                    lineTo(cx, cy + 44f * u)
                    lineTo(cx + 34f * u, cy + 14f * u)
                    lineTo(cx, cy + 22f * u)
                    close()
                }
                drawPath(shield, Color(0xFFD8D8D8).copy(alpha = 0.85f))
                drawLine(Color(0xFF8A8A8A), Offset(cx, cy + 4f * u), Offset(cx, cy + 18f * u), strokeWidth = 2f * u)
            }
        }
    }
}

// ---------------------------------------------------------------- Ratomilton (a thank-you character, real photos + detail)

/** Ratomilton's Facebook page, opened from his detail (and shown as copyable text). */
private const val RATOMILTON_FACEBOOK_URL = "https://facebook.com/people/Ratomilton/61589460239951/"

/** One Ratomilton version: the same character in the same outfit, seen
 * from the four sides, bundled in `assets/photos/`. The four views are
 * JPGs with a black background, kept as is — the app is dark —
 * tight-cropped, and listed in the order a rightward drag turns him:
 * front, right side, back, left side (see [RatomiltonDetailVisual]).
 *
 * The angry render ([angry]) is different: a PNG with a transparent
 * background, not black — the rat images keep transparency — the same
 * middle-finger pose in this version's outfit, shown after three taps
 * on the detail photo (see [RatomiltonDetailVisual]).
 *
 * The side and back renders are generated views of the official front
 * renders. Some of the generated "right side" files actually faced
 * left, like the left side, so they were replaced by genuine
 * right-facing renders found among the generated files (propeller,
 * Christmas, demon), and the sunglasses right side — for which no
 * genuine right-facing render exists — is the left-facing render
 * mirrored horizontally, which is what the other side of this
 * near-symmetric character looks like.
 */
private data class RatomiltonVersion(
    val front: String,
    val right: String,
    val back: String,
    val left: String,
    val angry: String,
)

/**
 * Ratomilton's six official 3D renders, one [RatomiltonVersion] each.
 * One version is picked at random each time his detail opens; the
 * search row always shows the propeller cap, the most characteristic.
 */
private val RATOMILTON_VERSIONS: List<RatomiltonVersion> = listOf(
    RatomiltonVersion(
        front = "photos/ratomilton_sunglasses.png",
        right = "photos/ratomilton_sunglasses_right.png",
        back = "photos/ratomilton_sunglasses_back.png",
        left = "photos/ratomilton_sunglasses_left.png",
        angry = "photos/ratomilton_sunglasses_angry.png",
    ),
    RatomiltonVersion(
        front = "photos/ratomilton_propeller.png",
        right = "photos/ratomilton_propeller_right.png",
        back = "photos/ratomilton_propeller_back.png",
        left = "photos/ratomilton_propeller_left.png",
        angry = "photos/ratomilton_propeller_angry.png",
    ),
    RatomiltonVersion(
        front = "photos/ratomilton_jacket.png",
        right = "photos/ratomilton_jacket_right.png",
        back = "photos/ratomilton_jacket_back.png",
        left = "photos/ratomilton_jacket_left.png",
        angry = "photos/ratomilton_jacket_angry.png",
    ),
    RatomiltonVersion(
        front = "photos/ratomilton_halloween.png",
        right = "photos/ratomilton_halloween_right.png",
        back = "photos/ratomilton_halloween_back.png",
        left = "photos/ratomilton_halloween_left.png",
        angry = "photos/ratomilton_halloween_angry.png",
    ),
    RatomiltonVersion(
        front = "photos/ratomilton_natal.png",
        right = "photos/ratomilton_natal_right.png",
        back = "photos/ratomilton_natal_back.png",
        left = "photos/ratomilton_natal_left.png",
        angry = "photos/ratomilton_natal_angry.png",
    ),
    RatomiltonVersion(
        front = "photos/ratomilton_demonio.png",
        right = "photos/ratomilton_demonio_right.png",
        back = "photos/ratomilton_demonio_back.png",
        left = "photos/ratomilton_demonio_left.png",
        angry = "photos/ratomilton_demonio_angry.png",
    ),
)

/** The propeller-cap render: the search row's fixed version. */
private const val RATOMILTON_ROW_PHOTO = "photos/ratomilton_propeller.png"

/**
 * Ratomilton's photo, loaded from `assets/` like the Messier photos
 * (same [rememberAssetPhotoBitmap] helper, same memory cache). While
 * it loads the space stays empty so the layout does not jump.
 */
@Composable
internal fun RatomiltonVisual(size: Dp, modifier: Modifier = Modifier, assetPath: String = RATOMILTON_ROW_PHOTO) {
    val bitmap = rememberAssetPhotoBitmap(assetPath)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier.size(size),
            contentScale = ContentScale.Fit,
        )
    } else {
        Spacer(modifier.size(size))
    }
}

/** How much horizontal drag turns Ratomilton by one side (90°): a full swipe across his photo turns him by about two and a half sides. */
private val ROTATION_STEP = 64.dp

/**
 * Ratomilton's photo in his detail, with the two hidden interactions:
 *
 * - ROTATION: a horizontal drag turns the character through his four
 *   views — front, right side, back, left side, and back to front —
 *   one discrete swap per [ROTATION_STEP] of drag, with no
 *   interpolation: the photo is a still render from each side, so
 *   there is nothing to blend between. Dragging right turns him
 *   rightwards (front -> right -> back -> left -> front); dragging
 *   left turns him the other way. The view stays where the drag left
 *   it when the finger lifts — like a turntable left in place — and
 *   a new drag keeps turning from there. Without any drag he faces
 *   front. The old ±8° tilt is gone: the view swap replaces it.
 * - ANGER: three real taps on the photo swap it for the angry
 *   middle-finger render of the version currently open — each version
 *   has its own, in its own outfit (see [RatomiltonVersion]); a fourth
 *   tap goes back to normal. Taps are
 *   counted only on the photo, never in the search row, and a drag
 *   never counts: [detectTapGestures] fires only when the finger goes
 *   down and up without moving past the touch slop, while
 *   [detectHorizontalDragGestures] claims the gesture once it moves.
 *   No counter, no hint, no warning — the user finds it by tapping.
 *   While angry, dragging does nothing: the angry render has no
 *   other sides, so the view stays angry until the fourth tap.
 */
@Composable
private fun RatomiltonDetailVisual(version: RatomiltonVersion, size: Dp) {
    var angry by remember { mutableStateOf(false) }
    var taps by remember { mutableStateOf(0) }
    // The view the drag has turned him to: 0 front, 1 right, 2 back,
    // 3 left (the order the views are listed in [RatomiltonVersion]).
    // The drag remainder below carries the partial step across
    // gestures, so a slow drag keeps turning instead of restarting
    // each touch.
    var viewIndex by remember { mutableStateOf(0) }
    var dragRemainder by remember { mutableStateOf(0f) }
    val stepPx = with(LocalDensity.current) { ROTATION_STEP.toPx() }
    // All five bitmaps load up front, so the view swaps and the angry
    // swap are both instant.
    val frontBitmap = rememberAssetPhotoBitmap(version.front)
    val rightBitmap = rememberAssetPhotoBitmap(version.right)
    val backBitmap = rememberAssetPhotoBitmap(version.back)
    val leftBitmap = rememberAssetPhotoBitmap(version.left)
    val angryBitmap = rememberAssetPhotoBitmap(version.angry)
    val viewBitmaps = listOf(frontBitmap, rightBitmap, backBitmap, leftBitmap)
    val bitmap = if (angry) angryBitmap else viewBitmaps[viewIndex]
    Box(
        Modifier
            .size(size)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (angry) {
                            angry = false
                            taps = 0
                        } else {
                            taps += 1
                            if (taps >= 3) {
                                angry = true
                                taps = 0
                            }
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        if (!angry) {
                            dragRemainder += dragAmount
                            while (dragRemainder >= stepPx) {
                                viewIndex = (viewIndex + 1) % 4
                                dragRemainder -= stepPx
                            }
                            while (dragRemainder <= -stepPx) {
                                viewIndex = (viewIndex + 3) % 4
                                dragRemainder += stepPx
                            }
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

/**
 * Ratomilton's own detail, opened from the search list — never from the
 * chart, because he is not a sky object. Same loose layout as the other
 * details ([FigureDetail]/[HistoricDetail] in the chart screen): the big
 * photo, the name, the kind, the thank-you note, and
 * the Facebook link — a button that opens it (the app's usual
 * ACTION_VIEW mechanism, as in Settings) plus the URL itself as
 * selectable text, so it can be copied. [pick] carries no fields — the
 * name and the link are constants, like the Sun hit's
 * "1 AU" — but it keeps the detail in the same shape as the other
 * details, which take their [Picked].
 */
@Composable
private fun RatomiltonDetailScreen(pick: Picked.Ratomilton, onBack: () -> Unit) {
    val context = LocalContext.current
    // A different version every time the detail opens: picked once here,
    // kept while it is open, and re-picked on the next opening (a fresh
    // composition). The anger/tap state lives in [RatomiltonDetailVisual]
    // and resets with it.
    val version = remember { RATOMILTON_VERSIONS.random() }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
    ) {
        // Top row: only the back circle at the left edge, as in the search list.
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchCircleButton(onClick = onBack, alignEnd = false) {
                Icon(
                    Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.dt_back),
                    modifier = Modifier.size(20.dp),
                    // 13.8.112: no tema claro com o Glass ligado o círculo
                    // fica claro — o ícone branco some nele.
                    tint = glassOnLightContentColor(Color.White),
                )
            }
        }
        // Card para tudo (13.8.112): the detail content sits in a card
        // in both modes — glass with liquid on, outlined card with it
        // off — like every other searchable object.
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
        AppCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                RatomiltonDetailVisual(version, DetailStyle.sphereSize)
            }
            Text("Ratomilton", style = DetailStyle.nameStyle())
            Text(
                stringResource(R.string.a5search_ratomilton_kind),
                style = DetailStyle.infoStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Only the GREEN heart, no "Agradecimento" text beside it
            // (the detail: green, not red — the same green as the
            // "visible now" dot).
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Color(0xFF4CAF50),
                )
            }
            Text(stringResource(R.string.a5rat_thanks), style = DetailStyle.infoStyle())
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(RATOMILTON_FACEBOOK_URL))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
                modifier = Modifier.height(48.dp).touchPhysics(),
            ) {
                Text(stringResource(R.string.a5rat_facebook))
            }
            SelectionContainer {
                Text(
                    RATOMILTON_FACEBOOK_URL,
                    style = DetailStyle.infoStyle(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Gap(12.dp)
        }
        }
        }
    }
}

/** English planet name, for matching queries typed in English regardless of the app language. */
private fun Planet.englishName(): String = when (this) {
    Planet.MERCURY -> "Mercury"
    Planet.VENUS -> "Venus"
    Planet.MARS -> "Mars"
    Planet.JUPITER -> "Jupiter"
    Planet.SATURN -> "Saturn"
    Planet.URANUS -> "Uranus"
    Planet.NEPTUNE -> "Neptune"
}

/** List spheres use a halo 5% smaller than the detail screen (final adjustment 2026-12-07 01:32). */
private const val LIST_GLOW_SCALE = 0.95f

/** Results shown before the "See all" button: the old cap of 30 hid most of the catalogue. */
private const val SEARCH_INITIAL_LIMIT = 50

/** Pausa de escrita antes de a busca construir resultados (fora da main). */
private const val SEARCH_DEBOUNCE_MS = 120L

/** Category lists, sorted once instead of on every keystroke. */
private val STARS_BY_MAGNITUDE = SkyChart.stars.sortedBy { it.mag }
private val MESSIER_GALAXIES_BY_MAGNITUDE =
    MessierCatalog.ALL.filter { it.kind == DeepSky.Kind.GALAXY }.sortedBy { it.magnitude }
private val MESSIER_NEBULAE_BY_MAGNITUDE =
    MessierCatalog.ALL.filter { it.kind == DeepSky.Kind.NEBULA }.sortedBy { it.magnitude }

/**
 * The search the user was in when they tapped a result: query + list
 * position, kept while the process lives so that back from a chart detail
 * opened from the search returns to the SAME search instead of an empty
 * field at the top. It lives here, not hoisted to WeatherApp, because this
 * file alone may hold the state (the Messier catalogue hoists the same
 * thing in WeatherApp; moving this there is the follow-up if the search
 * state is ever hoisted too). [rememberSaveable] cannot do this: the
 * search leaves the composition while the chart is on top, which discards
 * its saved state.
 */
private object SearchReturnState {
    var query: String = ""
    /** "See all" was opened, and the normalised query it belongs to:
     *  restored together on the way back from a detail; a different
     *  query resets it. */
    var showAll: Boolean = false
    var showAllQuery: String = ""
    var firstVisibleItemIndex: Int = 0
    var firstVisibleItemScrollOffset: Int = 0
    /** Set when a result is tapped; consumed by the focus effect on the
     *  way back from the detail, so the keyboard does not reopen (13.8.113). */
    var suppressKeyboardOnce: Boolean = false
}

// ---------------------------------------------------------------- matching

/** Lowercase + accents stripped, so "sirio" finds Sirius and "galaxia" finds "galáxia". */
private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val WHITESPACE_REGEX = Regex("\\s+")

private fun normalize(s: String): String {
    val decomposed = Normalizer.normalize(s, Normalizer.Form.NFD)
    return decomposed.replace(DIACRITICS_REGEX, "").lowercase(Locale.ROOT)
}

private fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    var prev = IntArray(b.length + 1) { it }
    var curr = IntArray(b.length + 1)
    for (i in 1..a.length) {
        curr[0] = i
        for (j in 1..b.length) {
            curr[j] = minOf(
                prev[j] + 1,
                curr[j - 1] + 1,
                prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1,
            )
        }
        val tmp = prev
        prev = curr
        curr = tmp
    }
    return prev[b.length]
}

/**
 * Approximate match of a name against the already-normalised query:
 * substring/prefix on the normalised name, substring on the name with spaces
 * stripped (so "m42" finds "M 42"), and Levenshtein distance ≤ 2 on each
 * word of the name, for queries of 4+ characters.
 */
/**
 * Normalised catalogue names, cached across keystrokes: matchesApprox runs
 * over ~700 names per key, and re-normalising each one (NFD + regex +
 * lowercase) every time was the search's main-thread cost. Keyed by the
 * name itself, so a locale change simply adds its own entries.
 */
private val normalizedNameCache = java.util.concurrent.ConcurrentHashMap<String, String>()

private fun normalizedName(name: String): String =
    normalizedNameCache.getOrPut(name) { normalize(name) }

private fun matchesApprox(name: String, queryNorm: String): Boolean {
    if (queryNorm.isEmpty()) return false
    val n = normalizedName(name)
    if (n.contains(queryNorm)) return true
    val nCompact = n.replace(" ", "")
    if (nCompact.contains(queryNorm.replace(" ", ""))) return true
    if (queryNorm.length >= 4) {
        // Levenshtein ≤ 2 is impossible when lengths differ by more.
        if (n.split(" ").any {
                kotlin.math.abs(it.length - queryNorm.length) <= 2 && levenshtein(it, queryNorm) <= 2
            }
        ) return true
    }
    return false
}

/**
 * Latin (IAU) names of the 16 constellations, keyed by their [R.string]
 * name resource: the search matches the localised name, but the Latin
 * name is the international one — and the one the app itself shows on
 * star rows ([SkyChart.Star.constellation], e.g. Deneb → "Cygnus") — so
 * typing it in another locale must find the constellation too: "Cygnus"
 * found nothing in Portuguese ("Cisne"), "Ursa Major" nothing
 * ("Ursa Maior"), "Crux" nothing ("Cruzeiro do Sul"). Same pattern as
 * [STAR_ALIASES] and [Planet.englishName]: the localised name keeps
 * matching, the Latin name matches as well.
 */
private val CONSTELLATION_LATIN_NAMES: Map<Int, String> = mapOf(
    R.string.a3ds_con_orion to "Orion",
    R.string.a3ds_con_ursa_major to "Ursa Major",
    R.string.a3ds_con_ursa_minor to "Ursa Minor",
    R.string.a3ds_con_cassiopeia to "Cassiopeia",
    R.string.a3ds_con_cygnus to "Cygnus",
    R.string.a3ds_con_lyra to "Lyra",
    R.string.a3ds_con_aquila to "Aquila",
    R.string.a3ds_con_scorpius to "Scorpius",
    R.string.a3ds_con_sagittarius to "Sagittarius",
    R.string.a3ds_con_centaurus to "Centaurus",
    R.string.a3ds_con_crux to "Crux",
    R.string.a3ds_con_gemini to "Gemini",
    R.string.a3ds_con_taurus to "Taurus",
    R.string.a3ds_con_leo to "Leo",
    R.string.a3ds_con_virgo to "Virgo",
    R.string.a3ds_con_canis_major to "Canis Major",
)

/**
 * International (English/IAU) names of the 17 meteor showers, keyed by their
 * [R.string] name resource: the search matches the localised name, but the
 * English name is the international one — so typing it in another locale
 * must find the shower too: "Geminids" found nothing in Portuguese
 * ("Gemínidas", Levenshtein distance 3), "Southern Taurids" nothing
 * ("Táuridas do Sul"), "Quadrantids" nothing ("Quadrântidas"). Same
 * pattern as [CONSTELLATION_LATIN_NAMES]: the localised name keeps
 * matching, the international name matches as well.
 */
private val SHOWER_INTERNATIONAL_NAMES: Map<Int, String> = mapOf(
    R.string.dt_shower_qua to "Quadrantids",
    R.string.dt_shower_ace to "Alpha Centaurids",
    R.string.dt_shower_lyr to "Lyrids",
    R.string.dt_shower_ppu to "Pi Puppids",
    R.string.dt_shower_eta to "Eta Aquariids",
    R.string.dt_shower_sda to "Southern Delta Aquariids",
    R.string.dt_shower_cap to "Alpha Capricornids",
    R.string.dt_shower_per to "Perseids",
    R.string.dt_shower_dra to "Draconids",
    R.string.dt_shower_ori to "Orionids",
    R.string.dt_shower_sta to "Southern Taurids",
    R.string.dt_shower_nta to "Northern Taurids",
    R.string.dt_shower_leo to "Leonids",
    R.string.dt_shower_pho to "Phoenicids",
    R.string.dt_shower_pup to "Puppid-Velids",
    R.string.dt_shower_gem to "Geminids",
    R.string.dt_shower_urs to "Ursids",
)

/** Compact alias map: alternate / Portuguese names of the ~20 brightest stars. */
private val STAR_ALIASES: Map<String, List<String>> = mapOf(
    "Sirius" to listOf("Sírio", "Sirius A"),
    "Canopus" to listOf("Canopo"),
    "Rigil Kentaurus" to listOf("Alpha Centauri", "Alfa Centauri", "Alfa do Centauro", "Toliman"),
    "Arcturus" to listOf("Arcturo"),
    "Vega" to listOf("Wega"),
    "Capella" to listOf("Capela", "Alpha Aurigae", "Alfa Aurigae"),
    "Rigel" to listOf("Beta Orionis"),
    "Procyon" to listOf("Procion", "Procyon A"),
    "Betelgeuse" to listOf("Betelgeuse", "Alpha Orionis", "Alfa Orionis"),
    "Achernar" to listOf("Achenar"),
    "Hadar" to listOf("Beta Centauri", "Agena"),
    "Altair" to listOf("Atair"),
    "Aldebaran" to listOf("Aldebarã"),
    "Spica" to listOf("Espiga", "Alpha Virginis", "Alfa Virginis"),
    "Antares" to listOf("Alpha Scorpii", "Alfa Scorpii"),
    "Pollux" to listOf("Pólux", "Beta Geminorum"),
    "Deneb" to listOf("Alpha Cygni", "Alfa Cygni"),
    "Regulus" to listOf("Régulo", "Alpha Leonis", "Alfa Leonis"),
    "Castor" to listOf("Alpha Geminorum", "Alfa Geminorum"),
    "Bellatrix" to listOf("Gamma Orionis"),
    "Polaris" to listOf("Estrela Polar", "North Star", "Estrela do Norte", "Alpha Ursae Minoris"),
    "Alnilam" to listOf("Epsilon Orionis"),
    "Alnitak" to listOf("Zeta Orionis"),
    "Mintaka" to listOf("Delta Orionis"),
)

/**
 * Ratomilton's aliases, already normalised: the ONLY queries that find
 * him. "felina" is the name of the tester he thanks; "ratomilton" is his
 * full name. Deliberately NOT matched with [matchesApprox] on the name
 * "Ratomilton" — "rato" is a substring of "ratomilton", so the generic
 * matching would surface him for "Rato". See the alias check in
 * [buildSearchResults].
 */
private val RATOMILTON_ALIASES: Set<String> = setOf("felina", "ratomilton")

private enum class SearchCategory { STAR, PLANET, MOON, GALAXY, NEBULA, BLACK_HOLE, CONSTELLATION, COMET, SATELLITE, SHOWER, QUASAR, DWARF, ASTEROID, HUMAN, HISTORY }

/** Multilingual category keywords (Portuguese + English), normalised. */
private val CATEGORY_WORDS: Map<SearchCategory, List<String>> = mapOf(
    SearchCategory.STAR to listOf("estrela", "estrelas", "star", "stars"),
    SearchCategory.PLANET to listOf("planeta", "planetas", "planet", "planets"),
    // DU (2026-12-10): "lua" had no category — it only matched the Earth's
    // Moon by name, so "luas" found nothing at all.
    SearchCategory.MOON to listOf("lua", "luas", "moon", "moons"),
    SearchCategory.GALAXY to listOf("galaxia", "galaxias", "galaxy", "galaxies"),
    SearchCategory.NEBULA to listOf("nebulosa", "nebulosas", "nebula", "nebulae", "nebula"),
    SearchCategory.BLACK_HOLE to listOf("buraco negro", "buracos negros", "negro", "negros", "black hole", "black holes"),
    SearchCategory.CONSTELLATION to listOf("constelacao", "constelacoes", "constellation", "constellations"),
    SearchCategory.COMET to listOf("cometa", "cometas", "comet", "comets"),
    SearchCategory.SATELLITE to listOf("satelite", "satelites", "satellite", "satellites"),
    SearchCategory.SHOWER to listOf("chuva de meteoros", "meteor shower", "meteor showers", "chuva de meteoro"),
    SearchCategory.QUASAR to listOf("quasar", "quasares", "quasars"),
    SearchCategory.DWARF to listOf("planeta anao", "planetas anoes", "anao", "anoes", "dwarf", "dwarfs", "dwarf planet", "dwarf planets"),
    SearchCategory.ASTEROID to listOf("asteroide", "asteroides", "asteroid", "asteroids"),
    SearchCategory.HUMAN to listOf("humano", "humanos", "human", "humans", "personagem", "personagens", "character", "characters"),
    SearchCategory.HISTORY to listOf("historia", "historico", "historica", "historicos", "history", "historic", "historical"),
)

/** The category for a normalised query, or null: an exact keyword match wins at any length, a prefix match needs 3+ characters. */
private fun categoryFor(q: String): SearchCategory? {
    for ((category, words) in CATEGORY_WORDS) {
        if (words.any { it == q }) return category
    }
    if (q.length >= 3) {
        for ((category, words) in CATEGORY_WORDS) {
            if (words.any { it.startsWith(q) }) return category
        }
    }
    return null
}

/** Whether [q] can produce a satellite hit in [buildSearchResults]: the satellite/history categories, or a satellite's name. Mirrors the build exactly, so the lazy TLE/pass load never misses a hit that needs them. */
private fun needsSatellites(q: String): Boolean {
    // Uma letra ("i", "h", "t") já é substring de ISS/Hubble/Tiangong e
    // disparava o download de TLEs + 48 h de passagens por uma tecla.
    // Abaixo de 3 caracteres nenhuma consulta é plausivelmente um
    // satélite; a categoria também só casa por prefixo a partir de 3.
    if (q.length < 3) return false
    val category = categoryFor(q)
    if (category == SearchCategory.SATELLITE || category == SearchCategory.HISTORY) return true
    return Satellites.Tracked.entries.any { matchesApprox(it.displayName, q) }
}

// ---------------------------------------------------------------- visibility

private sealed interface SearchVisibility {
    data class VisibleNow(val altitude: Double, val azimuth: Double) : SearchVisibility
    data class RisesAt(val time: Long) : SearchVisibility
    data class BestAt(val time: Long, val altitude: Double) : SearchVisibility
    /** Maximum altitude below 0°: never visible from this latitude. */
    data object Never : SearchVisibility
    /** No visibility statement applies (e.g. a satellite with no pass in 48 h). */
    data object None : SearchVisibility
}

/**
 * Visibility of a fixed RA/Dec from the observer: now, first rise in 24 h,
 * best time, or never — computed analytically from the hour angle instead
 * of scanning the next 24 h in 10-minute steps (up to 145 `skyPosition`
 * calls per hit, on the main thread, on every keystroke: a category
 * search listing ~100 stars paid ~7.000 of them). The hour angle at
 * rise/set is cos H0 = −tan φ · tan δ; the next rise follows from the
 * current hour angle and the sidereal rate (360.9856°/solar day).
 * Verified against the old scan on 3.000 random (lat, dec, RA, time)
 * cases: same verdict everywhere, rise time within one old grid step
 * (≤ 600 s — the analytic value is the true crossing, the old one the
 * next 10-minute grid point after it).
 */
private fun visibilityFor(raDeg: Double, decDeg: Double, posNow: Astro.Position, now: Long, lat: Double, lon: Double): SearchVisibility {
    if (posNow.altitude > 0) return SearchVisibility.VisibleNow(posNow.altitude, posNow.azimuth)
    // Highest the object ever gets: 90° − |latitude − declination|.
    val maxAlt = 90.0 - abs(lat - decDeg)
    if (maxAlt <= 0) return SearchVisibility.Never
    val cosH0 = -tan(lat * PI / 180.0) * tan(decDeg * PI / 180.0)
    if (cosH0 < -1.0 || cosH0 > 1.0) return SearchVisibility.Never
    val h0 = acos(cosH0.coerceIn(-1.0, 1.0)) * 180.0 / PI
    val h = norm360(gmstDeg(now) + lon - raDeg)
    val rateDegPerHour = 360.98564736629 / 24.0
    var dtHours = (360.0 - h0 - h) / rateDegPerHour
    if (dtHours < 0) dtHours += 360.0 / rateDegPerHour
    if (dtHours > 24.0) {
        // Unreachable in practice (an object that rises does so within
        // a sidereal day), but keep the old "best time" answer instead
        // of inventing a rise: culmination, when the hour angle is 0.
        var dtTransitHours = (360.0 - h) / rateDegPerHour
        if (dtTransitHours < 0) dtTransitHours += 360.0 / rateDegPerHour
        return SearchVisibility.BestAt(now + (dtTransitHours * 3600).toLong(), maxAlt)
    }
    return SearchVisibility.RisesAt(now + (dtHours * 3600).toLong())
}

// ---------------------------------------------------------------- results

// Immutable: a hit never changes after it is built, so a keystroke
// that does not rebuild the results skips every row (and its sphere)
// instead of recomposing the visible list.
@Immutable
private data class SearchHit(
    val key: String,
    val title: String,
    /** Info lines under the name (kind/constellation + distance/etc.). No magnitude here — magnitude lives only in details. */
    val info: List<String>,
    val visibilityText: String,
    val visibleNow: Boolean,
    val raDeg: Double,
    val decDeg: Double,
    val visual: @Composable () -> Unit,
    val onTap: () -> Unit,
)

@Suppress("LongParameterList")
private fun buildSearchResults(
    q: String,
    now: Long,
    date: LocalDate,
    lat: Double,
    lon: Double,
    zone: ZoneId,
    fmt: Fmt,
    planetStates: List<PlanetState>,
    passes: Satellites.Result?,
    issFix: IssLive.Fix?,
    satFixes: Map<Satellites.Tracked, SatelliteLive.Fix?>,
    onCenterChart: (Double, Double, Picked?) -> Unit,
    /** Opens Ratomilton's own detail inside the search screen (never the chart). */
    onOpenRatomilton: () -> Unit = {},
): List<SearchHit> {
    val (sunRa, sunDec) = Astro.sunRaDec(now)
    val moonState = Astro.moonState(now, lat, lon)
    val moonDay = Astro.moonDay(date, zone, lat, lon)
    val (moonRa, moonDec) = Astro.moonRaDec(now)
    val fixes: Map<Satellites.Tracked, SatelliteLive.Fix?> =
        satFixes + (Satellites.Tracked.ISS to issFix?.let { SatelliteLive.Fix(it.lat, it.lon, it.altitudeKm) })
    val out = mutableListOf<SearchHit>()
    // Deduplication by hit key: the category search below falls through
    // to the name search, so an object can be reached both ways (e.g.
    // "estrela" lists the stars AND matches Polaris' alias "Estrela
    // Polar"); it must appear once.
    val seenKeys = mutableSetOf<String>()
    fun emit(hit: SearchHit) {
        if (seenKeys.add(hit.key)) out += hit
    }

    fun visText(raDeg: Double, decDeg: Double, pos: Astro.Position): Pair<String, Boolean> =
        when (val vis = visibilityFor(raDeg, decDeg, pos, now, lat, lon)) {
            is SearchVisibility.VisibleNow -> L.s(R.string.a5messier_visible_now) to true
            is SearchVisibility.RisesAt -> L.s(R.string.a5search_rises_at, fmt.time(vis.time)) to false
            is SearchVisibility.BestAt -> L.s(R.string.a5search_best_at, fmt.time(vis.time)) to false
            SearchVisibility.Never -> L.s(R.string.a5search_never_visible) to false
            SearchVisibility.None -> "–" to false
        }

    fun addHit(
        key: String,
        title: String,
        info: List<String>,
        raDeg: Double,
        decDeg: Double,
        visual: @Composable () -> Unit,
        // The exact object the tap opens in the chart, built from its
        // altitude/azimuth: without it the chart could only guess the
        // nearest object, and a tap often opened only the chart.
        picked: ((Double, Double) -> Picked?)? = null,
    ) {
        // One skyPosition per hit, shared by the visibility text and
        // the tap target: the visibility used to compute its own, so
        // every hit paid for the position twice.
        val pos = Astro.skyPosition(raDeg, decDeg, now, lat, lon)
        val (text, visibleNow) = visText(raDeg, decDeg, pos)
        emit(SearchHit(key, title, info, text, visibleNow, raDeg, decDeg, visual) {
            onCenterChart(raDeg, decDeg, picked?.invoke(pos.altitude, pos.azimuth))
        })
    }

    fun addStarHit(star: SkyChart.Star) {
        addHit(
            "star:${star.name}",
            star.name,
            listOf(star.constellation, L.s(R.string.a5chart_distance, formatDistanceLy(star.distanceLy))),
            star.raDeg,
            star.decDeg,
            { StarSphere(star, DetailStyle.sphereSize, glowScale = LIST_GLOW_SCALE) },
            { alt, az -> Picked.Star(star, alt, az) },
        )
    }

    fun addSunHit() {
        addHit(
            "sun",
            L.s(R.string.a5chart_sun),
            listOf(L.s(R.string.a5search_star), "1 AU"),
            sunRa,
            sunDec,
            // The SDO photo loads here, when the Sun row is actually
            // composed — not when the search opens.
            { SunSphere(size = DetailStyle.sphereSize, sdoBitmap = rememberPhotoBitmap(SDO_URL)) },
            { alt, az -> Picked.Sun(sunRa, sunDec, alt, az) },
        )
    }

    fun addMoonHit() {
        addHit(
            "moon",
            L.s(R.string.a3ptr_moon),
            listOf(moonState.name, "${L.s(R.string.w_tile_moon_illuminated)} ${pctOf(moonState.illumination)}"),
            moonRa,
            moonDec,
            { MoonSphere(DetailStyle.sphereSize) },
            { _, _ -> Picked.Moon(moonState, moonDay) },
        )
    }

    fun addPlanetHit(st: PlanetState) {
        val planet = st.planet
        val (ra, dec) = Planets.raDec(planet, now)
        // Um dos lados pode faltar: o planeta nasce à noite e só se põe
        // no dia seguinte (ou vice-versa) — Planets.riseSet só varre o
        // dia local, por isso o outro lado fica 0. O lado em falta é
        // "–", não a hora da época 1970 que fmt.time(0) devolvia
        // ("põe-se 21:00" para um planeta que ainda nem se pôs).
        val riseSet = if (st.rise == 0L && st.set == 0L) {
            L.s(R.string.dt_planet_no_rise_set)
        } else {
            L.s(
                R.string.dt_planet_rise_set,
                st.rise.takeIf { it != 0L }?.let { fmt.time(it) } ?: "–",
                st.set.takeIf { it != 0L }?.let { fmt.time(it) } ?: "–",
            )
        }
        addHit(
            "planet:${planet.name}",
            L.s(planet.nameRes),
            listOf(L.s(R.string.a5search_planet), riseSet),
            ra,
            dec,
            { PlanetSphere(planet, DetailStyle.sphereSize, fitRings = true) },
            { _, _ -> Picked.Planet(st) },
        )
    }

    /**
     * Earth: search only, never on the chart — it has no geocentric
     * position. The hit opens the Earth details with the chart centred
     * on the zenith (the sky overhead, "here"), not on a fake RA/Dec.
     * Visibility is honest: "You are here", not "visible now".
     */
    fun addEarthHit() {
        val zenithRa = norm360(gmstDeg(now) + lon)
        emit(SearchHit(
            "earth",
            L.s(R.string.a5search_earth),
            listOf(L.s(R.string.a5search_rocky_planet), "12 742 km · 1 AU"),
            L.s(R.string.a5search_you_are_here),
            true,
            zenithRa,
            lat,
            { PlanetSphereVisual(app = PlanetAppearance.EARTH, seed = "Earth".hashCode().toLong(), size = DetailStyle.sphereSize, rotation = SphereRotation(), onRotate = null, continents = true) },
        ) { onCenterChart(zenithRa, lat, Picked.Earth) })
    }

    /**
     * A principal moon of a planet: centred on its planet's current
     * position (a moon has no sky position of its own — it sits next to
     * its planet), and the tap opens the moon's own detail
     * ([Picked.PlanetMoon], dispatched in the chart) instead of the
     * planet's. Visibility is the planet's: the moon is beside it.
     * DU (2026-12-10): moons were not searchable at all — "Europa",
     * "Titã", "Fobos", "Ganimedes" all returned "Nada encontrado",
     * although the chart draws them and the planet detail lists them.
     */
    fun addPlanetMoonHit(moon: dev.aetheria.data.MajorMoon, planet: Planet) {
        val (ra, dec) = Planets.raDec(planet, now)
        addHit(
            "planetmoon:${planet.name}:${moon.nameRes}",
            L.s(moon.nameRes),
            listOf(L.s(R.string.a5chart_type_moon), L.s(planet.nameRes)),
            ra,
            dec,
            { PlanetMoonVisual(L.s(moon.nameRes), DetailStyle.sphereSize) },
            { _, _ -> Picked.PlanetMoon(moon, planet) },
        )
    }

    /**
     * A minor moon (beyond the principal ones): same tap as the orbit
     * map's ([Picked.PlanetMoonLiteral]), with the same note the orbit
     * map builds for it — group when published, else just its planet.
     * Amalthea keeps the chart's Portuguese name and note
     * (SkyChartScreen AMALTHEA_NAME / AMALTHEA_NOTE): the catalogue
     * lists it as "Amalthea" and the generic note would lose both.
     * DU (2026-12-10): "Carpo" and the other minor moons were not
     * searchable either — same gap as the principal moons.
     */
    fun addMinorMoonHit(minor: MinorMoon, planet: Planet) {
        val (ra, dec) = Planets.raDec(planet, now)
        val name = if (minor.name == "Amalthea") "Amalteia" else minor.name
        val note = if (minor.name == "Amalthea") {
            "Uma lua pequena e irregular, avermelhada, que orbita mais perto de Júpiter do que as luas galileanas."
        } else {
            when {
                minor.group == "Inner" -> "Lua interna de ${L.s(planet.nameRes)}"
                minor.group.isNotEmpty() -> "Lua do grupo ${minor.group} de ${L.s(planet.nameRes)}"
                else -> "Lua de ${L.s(planet.nameRes)}"
            }
        }
        addHit(
            "planetmoon:${planet.name}:minor:${minor.name}",
            name,
            listOf(L.s(R.string.a5chart_type_moon), L.s(planet.nameRes)),
            ra,
            dec,
            { PlanetMoonVisual(name, DetailStyle.sphereSize) },
            { _, _ ->
                Picked.PlanetMoonLiteral(
                    name = name,
                    note = note,
                    diameterKm = minor.diameterKm,
                    orbitKm = minor.orbitKm,
                    periodDays = minor.periodDays,
                    planet = planet,
                    retrograde = minor.retrograde,
                )
            },
        )
    }

    /** A dwarf planet or asteroid: real Keplerian position, search only, never on the chart. */
    fun addSmallBodyHit(body: SmallBodies.SmallBody) {
        val state = SmallBodies.state(body, now, lat, lon) ?: return
        val typeRes = if (body.kind == SmallBodies.Kind.DWARF) R.string.a5search_dwarf_planet else R.string.a5search_asteroid
        addHit(
            "smallbody:${body.designation}",
            body.displayName(),
            listOf(L.s(typeRes), "%.2f AU".format(state.r)),
            state.ra,
            state.dec,
            { SmallBodyVisual(body, DetailStyle.sphereSize) },
            { _, _ -> Picked.SmallBody(body, state) },
        )
    }

    /**
     * A person of astronomy: search only. No sky position exists, so the
     * hit opens the figure's details with the chart centred on the
     * zenith; visibility is "–", as for a satellite with no pass.
     */
    fun addFigureHit(figure: Astronomers.Figure) {
        val zenithRa = norm360(gmstDeg(now) + lon)
        emit(SearchHit(
            "figure:${figure.id}",
            figure.name,
            listOf(figure.dates, L.s(R.string.a5search_astronomer)),
            "–",
            false,
            zenithRa,
            lat,
            { AstronomerVisual(figure, DetailStyle.sphereSize) },
        ) { onCenterChart(zenithRa, lat, Picked.Figure(figure)) })
    }

    /** A historic space object: search only, same zenith-centred open as the figures. */
    fun addHistoricHit(obj: HistoricObjects.HistoricObject) {
        val zenithRa = norm360(gmstDeg(now) + lon)
        emit(SearchHit(
            "historic:${obj.id}",
            obj.displayName(),
            listOf(obj.years, L.s(R.string.a5search_historic)),
            "–",
            false,
            zenithRa,
            lat,
            { HistoricVisual(obj, DetailStyle.sphereSize) },
        ) { onCenterChart(zenithRa, lat, Picked.Historic(obj)) })
    }

    /**
     * Ratomilton: search only. No sky position exists, so the hit opens
     * his own detail inside the search screen — never the chart, never
     * the pointer, never the Messier catalogue. Visibility is "–", as for
     * the figures.
     */
    fun addRatomiltonHit() {
        val zenithRa = norm360(gmstDeg(now) + lon)
        emit(SearchHit(
            "ratomilton",
            "Ratomilton",
            listOf(L.s(R.string.a5search_ratomilton_kind)),
            "–",
            false,
            zenithRa,
            lat,
            { RatomiltonVisual(DetailStyle.sphereSize) },
        ) { onOpenRatomilton() })
    }

    /** Confirmed exoplanets (NASA Exoplanet Archive, bundled): the only
     * two in the catalogue, Thestias (Pollux b) and Amateru (Ain b), shown
     * at their host star's position with a generic temperate-world sphere. */
    fun addExoplanetHits() {
        for ((hostName, planets) in SkyChart.confirmedPlanets) {
            val host = SkyChart.stars.firstOrNull { it.name == hostName } ?: continue
            for (planetName in planets) {
                addHit(
                    "exoplanet:$planetName",
                    planetName,
                    listOf(L.s(R.string.a5search_exoplanet), "${L.s(R.string.a5search_host_star)} $hostName"),
                    host.raDeg,
                    host.decDeg,
                    { ExoplanetVisual(DetailStyle.sphereSize) },
                    { alt, az -> Picked.Exoplanet(host, planetName, alt, az) },
                )
            }
        }
    }

    fun addMessierHit(obj: MessierCatalog.MessierObject) {
        addHit(
            "messier:${obj.designation}",
            obj.displayName,
            listOf(L.s(DeepSky.kindLabel(obj.kind)), obj.constellation),
            obj.raDeg,
            obj.decDeg,
            { MessierVisual(obj, DetailStyle.sphereSize) },
            { alt, az -> messierPicked(obj, alt, az) },
        )
    }

    fun addConstellationHit(c: DeepSky.Constellation) {
        val figureStars = SkyChart.figureStarCounts[c] ?: 0
        addHit(
            "constellation:${c.nameRes}",
            L.s(c.nameRes),
            listOf(L.s(R.string.a5search_constellation), L.s(R.string.a3ds_brightest_star, c.anchorStar)),
            c.raDeg,
            c.decDeg,
            { ConstellationFigureVisual(c, DetailStyle.sphereSize) },
            { alt, az -> Picked.Constellation(c, figureStars, alt, az) },
        )
    }

    fun addCometHit(comet: Comets.Comet) {
        val state = Comets.state(comet, now, lat, lon) ?: return
        // Faint comets are listed too: marked telescope-only, with their
        // magnitude — the old cut at magnitude 8.5 hid every current
        // comet (~mag 11–13), so "cometa" found nothing and the detail
        // (with the real photo, e.g. Halley and Tsuchinshan-ATLAS) could
        // never be opened from the search.
        val best = Comets.bestTonight(comet, date, lat, lon, zone)
            // A comet with no "best tonight" (never up at night) still
            // opens: fall back to its current position, so the tap always
            // works instead of silently doing nothing.
            ?: Comets.BestTonight(now, state.altitude, state.azimuth)
        val bestLine = "${L.s(R.string.a3ptr_best_time)} ${fmt.time(best.time)}"
        // Magnitude in the list, for comets only (the other rows keep the
        // no-magnitude rule): faint ones carry the telescope marker.
        val magLine = if (state.magnitude > 8.5) {
            "mag ${"%.1f".format(state.magnitude)} · ${L.s(R.string.a3ds_eq_telescope)}"
        } else {
            "mag ${"%.1f".format(state.magnitude)}"
        }
        addHit(
            "comet:${comet.designation}",
            comet.name,
            listOf(L.s(R.string.a5search_comet), magLine, bestLine),
            state.ra,
            state.dec,
            {
                CometVisual(
                    sunAngleRad = tailAngleRad(state.ra, state.dec, sunRa, sunDec),
                    size = DetailStyle.sphereSize,
                    detailed = false,
                )
            },
            { _, _ -> Picked.Comet(state, best) },
        )
    }

    /** Satellites use their real passes for visibility. A satellite with
     * no live fix (TLE not loaded yet / offline) is still listed — it
     * just centres on the zenith and its detail shows "–" for the live
     * position — so it can always be found in the search. */
    fun addSatelliteHit(tracked: Satellites.Tracked) {
        val fix = fixes[tracked]
        val satPasses = passes?.passes?.filter { it.satellite == tracked }?.sortedBy { it.maxTime }.orEmpty()
        val current = satPasses.firstOrNull { now in it.start..it.end }
        val next = satPasses.firstOrNull { it.maxTime >= now }
        val (text, visibleNow) = when {
            current != null -> L.s(R.string.a5messier_visible_now) to true
            next != null -> "${L.s(R.string.a5chart_next_pass)} ${fmt.time(next.maxTime)}" to false
            else -> "–" to false
        }
        // passes == null é "ainda não pedido/a carregar", não "sem
        // passagem": dizer a3feat_sat_no_pass aqui afirmava um facto
        // que ninguém calculou (ex.: "is" casava ISS sem disparar o
        // TLE, ver needsSatellites). Sem TLE deste satélite também não
        // é "sem passagem" — é sem dados, como na secção de satélites.
        val passLine = next?.let {
            "${fmt.time(it.maxTime)} · ${L.s(R.string.a3feat_sat_pass, it.maxElevation.roundToInt(), WeatherInfo.compass(it.maxAzimuth), it.durationMin.roundToInt())}"
        } ?: when {
            passes == null -> L.s(R.string.a3feat_sat_loading)
            passes?.isOffline(tracked) == true -> L.s(R.string.a3feat_sat_no_data)
            else -> L.s(R.string.a3feat_sat_no_pass)
        }
        if (fix == null) {
            // No live position yet: list it anyway, centred on the
            // zenith; the detail shows "–" for lat/lon/altitude.
            val zenithRa = norm360(gmstDeg(now) + lon)
            emit(SearchHit(
                "satellite:${tracked.name}",
                tracked.displayName,
                listOf(L.s(R.string.a5search_satellite), passLine),
                text,
                visibleNow,
                zenithRa,
                lat,
                { SatelliteVisual(tracked, DetailStyle.sphereSize) },
            ) { onCenterChart(zenithRa, lat, Picked.Satellite(tracked, null, 0.0, 0.0)) })
            return
        }
        // Topocentric direction for this observer, not the geocentric
        // subpoint: LEO parallax is tens of degrees, so the chart
        // centre and the detail alt/az were far off (see
        // satelliteTopocentricRaDec in SkyChartScreen).
        val (raDeg, decDeg) = satelliteTopocentricRaDec(fix, now, lat, lon)
        val pos = Astro.skyPosition(raDeg, decDeg, now, lat, lon)
        emit(SearchHit(
            "satellite:${tracked.name}",
            tracked.displayName,
            listOf(L.s(R.string.a5search_satellite), passLine),
            text,
            visibleNow,
            raDeg,
            decDeg,
            { SatelliteVisual(tracked, DetailStyle.sphereSize) },
        ) { onCenterChart(raDeg, decDeg, Picked.Satellite(tracked, fix, pos.altitude, pos.azimuth)) })
    }

    fun addBlackHoleHit(bh: SkyChart.BlackHole) {
        addHit(
            "blackhole:${bh.name}",
            bh.name,
            listOf(L.s(R.string.a5chart_black_hole), L.s(R.string.a5chart_invisible)),
            bh.raDeg,
            bh.decDeg,
            { BlackHoleVisual(DetailStyle.sphereSize) },
            { alt, az -> Picked.BlackHole(bh, alt, az) },
        )
    }

    fun addQuasarHit(qso: SkyChart.Quasar) {
        addHit(
            "quasar:${qso.name}",
            qso.name,
            listOf(L.s(R.string.a5chart_quasar), L.s(R.string.a5chart_distance, "%.2f × 10⁹".format(qso.distanceGly))),
            qso.raDeg,
            qso.decDeg,
            { QuasarVisual(DetailStyle.sphereSize) },
            { alt, az -> Picked.Quasar(qso, alt, az) },
        )
    }

    fun addShowerHit(shower: Shower) {
        val peak = MeteorShowers.peakDate(shower, date)
        val zhrText = shower.zhr?.let { L.s(R.string.dt_meteor_zhr, it) } ?: L.s(R.string.dt_meteor_zhr_var)
        addHit(
            "shower:${shower.nameRes}",
            L.s(shower.nameRes),
            listOf(L.s(R.string.a5search_shower), "$zhrText · ${L.s(R.string.a5chart_peak)} ${fmt.shortDate(peak)}"),
            shower.radiantRaDeg,
            shower.radiantDecDeg,
            { ShowerVisual(DetailStyle.sphereSize) },
            { alt, az -> Picked.Shower(shower, peak, alt, az) },
        )
    }

    // Category search: the query is a category word — list that category, brightest first, capped at ~30.
    val category = categoryFor(q)
    if (category != null) {
        when (category) {
            SearchCategory.STAR -> {
                STARS_BY_MAGNITUDE.forEach { addStarHit(it) }
                addSunHit()
            }
            SearchCategory.PLANET -> {
                planetStates.forEach { addPlanetHit(it) }
                addEarthHit()
                addExoplanetHits()
            }
            // DU (2026-12-10): the Moon and the principal moons only —
            // the ~400 minor moons would flood the list; they are still
            // found by name below ("Carpo").
            SearchCategory.MOON -> {
                addMoonHit()
                planetStates.forEach { st ->
                    PlanetMoons.forPlanet(st.planet).forEach { addPlanetMoonHit(it, st.planet) }
                }
            }
            SearchCategory.DWARF -> SmallBodies.DWARF_PLANETS.forEach { addSmallBodyHit(it) }
            SearchCategory.ASTEROID -> SmallBodies.ASTEROIDS.forEach { addSmallBodyHit(it) }
            SearchCategory.HUMAN -> Astronomers.ALL.forEach { addFigureHit(it) }
            SearchCategory.HISTORY -> {
                // The seven new objects, plus the ISS and Hubble through
                // their EXISTING satellite hits — no duplicates.
                HistoricObjects.ALL.forEach { addHistoricHit(it) }
                addSatelliteHit(Satellites.Tracked.ISS)
                addSatelliteHit(Satellites.Tracked.HUBBLE)
            }
            SearchCategory.GALAXY -> MESSIER_GALAXIES_BY_MAGNITUDE.forEach { addMessierHit(it) }
            SearchCategory.NEBULA -> MESSIER_NEBULAE_BY_MAGNITUDE.forEach { addMessierHit(it) }
            SearchCategory.BLACK_HOLE -> SkyChart.blackHoles.forEach { addBlackHoleHit(it) }
            SearchCategory.CONSTELLATION -> DeepSky.constellations.forEach { addConstellationHit(it) }
            SearchCategory.COMET -> Comets.ALL.forEach { addCometHit(it) }
            SearchCategory.SATELLITE -> Satellites.Tracked.entries.forEach { addSatelliteHit(it) }
            SearchCategory.SHOWER -> MeteorShowers.ALL.forEach { addShowerHit(it) }
            SearchCategory.QUASAR -> SkyChart.quasars.forEach { addQuasarHit(it) }
        }
        // No early return: the name search below still runs, so a query
        // that matches a category by prefix AND a name still finds the
        // name — e.g. "gal"/"gali" is a prefix of "galaxia" (GALAXY) and
        // of "Galileu" (figure). Without this the figure was skipped.
        // [emit] dedupes objects reached both ways.
    }

    // Ratomilton: a thank-you character for Felina, a tester of the app
    // who appreciates the character. He is found ONLY by his explicit aliases — never by the
    // generic name matching below: "rato" is a substring of "ratomilton",
    // so matchesApprox("Ratomilton", "rato") is true, and he would wrongly
    // appear for "Rato". (Levenshtein alone would not bring him —
    // distance("ratomilton", "rato") is 6 — but the substring rule would.)
    // He belongs to no category, so "humano" and "história" never list him.
    if (q in RATOMILTON_ALIASES) addRatomiltonHit()

    // Name search: every kind, approximate matching.
    for (star in SkyChart.stars) {
        if (matchesApprox(star.name, q) || STAR_ALIASES[star.name].orEmpty().any { matchesApprox(it, q) }) {
            addStarHit(star)
        }
    }
    if (matchesApprox("Sol", q) || matchesApprox("Sun", q)) addSunHit()
    if (matchesApprox("Lua", q) || matchesApprox("Moon", q)) addMoonHit()
    // DU (2026-12-10): principal moons (Fobos, Europa, Titã, …) and minor
    // moons (Carpo, …) by name — previously neither was searched at all.
    for (st in planetStates) {
        for (moon in PlanetMoons.forPlanet(st.planet)) {
            if (matchesApprox(L.s(moon.nameRes), q)) addPlanetMoonHit(moon, st.planet)
        }
        for (minor in PlanetMoons.minorMoons(st.planet)) {
            // "Amalteia" still matches "Amalthea": Levenshtein distance 2.
            if (matchesApprox(minor.name, q)) addMinorMoonHit(minor, st.planet)
        }
    }
    for (st in planetStates) {
        val planet = st.planet
        if (matchesApprox(L.s(planet.nameRes), q) || matchesApprox(planet.englishName(), q)) {
            addPlanetHit(st)
        }
    }
    if (matchesApprox("Terra", q) || matchesApprox("Earth", q)) addEarthHit()
    for (body in SmallBodies.ALL) {
        if (matchesApprox(body.namePt, q) || matchesApprox(body.nameEn, q)) {
            addSmallBodyHit(body)
        }
    }
    for (figure in Astronomers.ALL) {
        if (matchesApprox(figure.name, q) || figure.aliases.any { matchesApprox(it, q) }) {
            addFigureHit(figure)
        }
    }
    for (obj in HistoricObjects.ALL) {
        if (matchesApprox(obj.namePt, q) || matchesApprox(obj.nameEn, q) ||
            obj.aliases.any { matchesApprox(it, q) }
        ) {
            addHistoricHit(obj)
        }
    }
    // Exoplanets by name ("Thestias", "Pollux b", "Amateru", "Ain b").
    for ((hostName, planets) in SkyChart.confirmedPlanets) {
        val host = SkyChart.stars.firstOrNull { it.name == hostName } ?: continue
        for (planetName in planets) {
            if (matchesApprox(planetName, q)) {
                addHit(
                    "exoplanet:$planetName",
                    planetName,
                    listOf(L.s(R.string.a5search_exoplanet), "${L.s(R.string.a5search_host_star)} $hostName"),
                    host.raDeg,
                    host.decDeg,
                    { ExoplanetVisual(DetailStyle.sphereSize) },
                    { alt, az -> Picked.Exoplanet(host, planetName, alt, az) },
                )
            }
        }
    }
    for (obj in MessierCatalog.ALL) {
        if (MessierCatalog.matches(obj, q) || matchesApprox(obj.displayName, q)) {
            addMessierHit(obj)
        }
    }
    for (c in DeepSky.constellations) {
        if (matchesApprox(L.s(c.nameRes), q) ||
            CONSTELLATION_LATIN_NAMES[c.nameRes]?.let { matchesApprox(it, q) } == true
        ) {
            addConstellationHit(c)
        }
    }
    for (comet in Comets.ALL) {
        if (matchesApprox(comet.name, q) || matchesApprox("${comet.designation} ${comet.name}", q)) {
            addCometHit(comet)
        }
    }
    // Abaixo de 3 caracteres não se emite satélite por nome: "is" é
    // substring de ISS mas needsSatellites não dispara TLE/passagens
    // para 1–2 caracteres, e o resultado saía a afirmar "sem passagem"
    // sem dados pedidos. Espelha o limiar de needsSatellites; a
    // categoria (palavra inteira, 7+ caracteres) continua a listar.
    if (q.length >= 3) {
        for (tracked in Satellites.Tracked.entries) {
            if (matchesApprox(tracked.displayName, q)) {
                addSatelliteHit(tracked)
            }
        }
    }
    for (bh in SkyChart.blackHoles) {
        if (matchesApprox(bh.name, q)) {
            addBlackHoleHit(bh)
        }
    }
    for (qso in SkyChart.quasars) {
        if (matchesApprox(qso.name, q)) {
            addQuasarHit(qso)
        }
    }
    for (shower in MeteorShowers.ALL) {
        if (matchesApprox(L.s(shower.nameRes), q) ||
            SHOWER_INTERNATIONAL_NAMES[shower.nameRes]?.let { matchesApprox(it, q) } == true
        ) {
            addShowerHit(shower)
        }
    }
    // Relevance first, catalogue order otherwise (stable sort): an exact
    // title match ("orion" → the constellation Orion, "marte" → Mars)
    // and a title starting with the query come before the fixed
    // kind-order list — before this the constellation sat after every
    // star whose alias mentions it (Betelgeuse, Rigel, …) and after M42.
    // Category listings keep their order: no title equals or starts
    // with a category word ("estrela", "planeta", "galaxia", …).
    return out.sortedWith(
        compareBy { hit ->
            val t = normalize(hit.title)
            when {
                t == q -> 0
                t.startsWith(q) -> 1
                else -> 2
            }
        },
    )
}
