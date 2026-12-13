@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.aetheria.R
import dev.aetheria.data.EventKind
import dev.aetheria.data.Events
import dev.aetheria.data.Forecast
import dev.aetheria.data.Prefs
import dev.aetheria.data.Satellites
import dev.aetheria.data.SkyEvent
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassContentColor
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.glassTintedOr
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Events calendar: eclipses, meteor shower peaks, planet oppositions,
 * planet conjunctions, greatest elongations and ISS passes for the next
 * year, soonest first, grouped by month. The bell toggles a reminder —
 * the worker posts one notification on the night of the event, never twice.
 */
@Composable
fun EventsScreen(forecast: Forecast, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { Prefs(context) }
    val lat = forecast.latitude
    val lon = if (forecast.longitude.isNaN()) 0.0 else forecast.longitude
    val zone = forecast.zone
    // DT (2026-12-10): "agora" é o relógio do aparelho, não
    // forecast.current.time — esse é o carimbo da hora corrente do
    // Open-Meteo (até ~1 h velho; com cache desatualizado, dias). Com ele,
    // `today` voltava a ser ontem: a lista incluía os eventos de ontem e
    // os passes da ISS eram todos calculados a partir do passado.
    val now = System.currentTimeMillis() / 1000
    val today = Instant.ofEpochSecond(now).atZone(zone).toLocalDate()

    var events by remember { mutableStateOf<List<SkyEvent>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var reminders by remember { mutableStateOf(prefs.eventReminders()) }
    // 13.8.1 (G6): vista "Piores noites" ao lado da vista normal de eventos.
    var showWorst by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(lat, lon) {
        val computed = withContext(Dispatchers.Default) { Events.upcoming(today, zone, lat, lon) }
        val passes = runCatching {
            withContext(Dispatchers.IO) { Satellites.loadPasses(context, lat, lon, now, 48) }
        }.getOrDefault(Satellites.Result(emptyList(), offline = false))
        val issEvents = passes.passes.map { p ->
            SkyEvent(
                id = "iss:${p.satellite.name.lowercase(Locale.ROOT)}:${p.maxTime}",
                kind = EventKind.ISS_PASS,
                time = p.maxTime,
                date = Instant.ofEpochSecond(p.maxTime).atZone(zone).toLocalDate(),
                value = p.maxElevation,
                satellite = p.satellite,
            )
        }
        // DT (2026-12-10): só passes com o pico ainda à frente — o mesmo
        // guarda do mapa da ISS (IssMapScreen) e do detalhe do satélite
        // (SkyChartScreen): sem ele, um passe cujo máximo acabou de passar
        // continua listado como próximo.
        events = (computed + issEvents.filter { it.time >= now }).sortedBy { it.time }
        loading = false
    }

    val grouped = remember(events) {
        events.groupBy { it.date.year to it.date.month }
            .entries.sortedBy { (key, _) -> key.first * 100 + key.second.value }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onBack,
                // 13.8.112: FilledTonalIconButton não tem parâmetro border
                // neste Material3 — a borda de vidro vai no Modifier.
                modifier = Modifier.size(TopCircleButtonSize).touchPhysics().then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ),
            ) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back), modifier = Modifier.size(TopCircleIconSize)) }
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.a5events_title), style = MaterialTheme.typography.headlineSmallEmphasized)
        }
        // GN-1 (2026-12-10): as abas estavam invertidas — a aba ativa era a
        // DESATIVADA (enabled = false → cinzenta) e a inativa ficava com a
        // cor primária, por isso quem olhava lia a aba inativa como
        // selecionada. Agora as duas estão sempre ativas e a seleção é
        // só cor: ativa primária, inativa secundária — como a pílula.
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showWorst = false },
                colors = ButtonDefaults.buttonColors(
                    // Selected tab keeps its primary hue under the glass
                    // (glassTintedOr); plain glassOr made both tabs identical.
                    containerColor = if (showWorst) glassOr(MaterialTheme.colorScheme.secondaryContainer) else glassTintedOr(MaterialTheme.colorScheme.primary),
                    // 13.8.113: com o Glass ligado o fundo vira vidro — o
                    // texto acompanha a superfície nos dois temas.
                    contentColor = glassContentColor(if (showWorst) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary),
                ),
                border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
            ) { Text(stringResource(R.string.a5events_tab_events)) }
            Button(
                onClick = { showWorst = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (showWorst) glassTintedOr(MaterialTheme.colorScheme.primary) else glassOr(MaterialTheme.colorScheme.secondaryContainer),
                    // 13.8.113: com o Glass ligado o fundo vira vidro — o
                    // texto acompanha a superfície nos dois temas.
                    contentColor = glassContentColor(if (showWorst) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer),
                ),
                border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
            ) { Text(stringResource(R.string.a5events_tab_worst)) }
        }
        if (showWorst) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            ) {
                item { WorstNightsView(forecast) }
            }
            return@Column
        }
        if (loading) {
            // A spinner, not the "no events" text: the computation runs in
            // the background and the empty text flashed first.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@Column
        }
        if (events.isEmpty()) {
            Text(
                stringResource(R.string.a5events_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            for ((key, monthEvents) in grouped) {
                val (year, month) = key
                item {
                    Text(
                        "${month.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) }} $year",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                    )
                }
                items(monthEvents) { e ->
                    val on = e.id in reminders
                    AppCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                when (e.kind) {
                                    EventKind.ECLIPSE -> Icons.Rounded.DarkMode
                                    EventKind.SHOWER -> Icons.Rounded.Star
                                    EventKind.OPPOSITION -> Icons.Rounded.Public
                                    EventKind.CONJUNCTION -> Icons.Rounded.Public
                                    EventKind.ELONGATION -> Icons.Rounded.Visibility
                                    EventKind.ISS_PASS -> Icons.Rounded.SatelliteAlt
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(eventTitle(e), style = MaterialTheme.typography.titleMedium)
                                Text(eventSubtitle(e, zone), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // No bell on ISS passes: EventReminderWorker only
                            // checks Events.upcoming() (no ISS) — the ISS alert
                            // watches passes instead. Offering the bell here
                            // would promise a reminder that never fires.
                            if (e.kind != EventKind.ISS_PASS) {
                                IconButton(
                                    onClick = {
                                        val next = !on
                                        prefs.setEventReminder(e.id, next)
                                        reminders = prefs.eventReminders()
                                    },
                                    modifier = Modifier.touchPhysics().then(
                    if (liquidGlassActive()) Modifier.background(glassOr(Color.Transparent), CircleShape)
                        .border(glassBorderStroke(), CircleShape)
                    else Modifier,
                ),
                                ) {
                                    Icon(
                                        if (on) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                        contentDescription = stringResource(R.string.a5events_remind),
                                        tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun eventTitle(e: SkyEvent): String = when (e.kind) {
    EventKind.ECLIPSE -> e.eclipse?.let { "${stringResource(it.kind.labelRes)} · ${stringResource(it.type.labelRes)}" } ?: stringResource(R.string.a5events_title)
    EventKind.SHOWER -> e.shower?.let { stringResource(it.nameRes) } ?: stringResource(R.string.a5events_title)
    EventKind.OPPOSITION -> e.planet?.let { "${stringResource(it.nameRes)} · ${stringResource(R.string.a5events_opposition)}" } ?: stringResource(R.string.a5events_title)
    EventKind.CONJUNCTION -> if (e.planet != null && e.planet2 != null) {
        "${stringResource(e.planet.nameRes)} – ${stringResource(e.planet2.nameRes)} · ${stringResource(R.string.a5events_conjunction)}"
    } else stringResource(R.string.a5events_title)
    EventKind.ELONGATION -> e.planet?.let { "${stringResource(it.nameRes)} · ${stringResource(R.string.a5events_elongation)}" } ?: stringResource(R.string.a5events_title)
    EventKind.ISS_PASS -> e.satellite?.displayName ?: stringResource(R.string.a5events_title)
}

@Composable
private fun eventSubtitle(e: SkyEvent, zone: ZoneId): String {
    val context = LocalContext.current
    // Coletado, não lido uma vez: mudar unidades/24h com a tela aberta
    // (ou por baixo dela) tem de se refletir sem recriar a tela.
    val settings by remember(context) { Prefs(context).settings }.collectAsState()
    val fmt = remember(settings, zone) { Fmt(settings, zone) }
    val date = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()).format(e.date)
    // The time follows the 12/24 h setting like everywhere else
    // (Fmt.time), not a hardcoded 24 h pattern.
    val time = fmt.time(e.time)
    val extra = when (e.kind) {
        EventKind.SHOWER -> if (e.value > 0) " · ZHR ${e.value.toInt()}" else ""
        EventKind.CONJUNCTION -> if (e.value > 0) " · ${"%.1f".format(Locale.getDefault(), e.value)}°" else ""
        EventKind.ELONGATION -> if (e.value > 0) " · ${"%.0f".format(Locale.getDefault(), e.value)}°" else ""
        EventKind.ECLIPSE -> if (e.visibleBrazil) " · ${stringResource(R.string.a5events_brazil)}" else ""
        EventKind.ISS_PASS -> if (e.value > 0) " · ${"%.0f".format(Locale.getDefault(), e.value)}°" else ""
        EventKind.OPPOSITION -> ""
    }
    return "$date · $time$extra"
}
