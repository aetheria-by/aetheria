@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import dev.aetheria.data.Astro
import dev.aetheria.data.Blackout
import dev.aetheria.data.DarkWindow
import dev.aetheria.data.EyeTimer
import dev.aetheria.data.Forecast
import dev.aetheria.data.ForecastRepo
import dev.aetheria.data.NightList
import dev.aetheria.data.NotVisible
import dev.aetheria.data.SkyMemory
import dev.aetheria.data.SkyPointer
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.LocalCardRounding
import dev.aetheria.ui.components.continuousCardShape
import dev.aetheria.ui.components.SectionCard
import dev.aetheria.ui.detail.FactRow
import dev.aetheria.ui.detail.Gap
import dev.aetheria.ui.detail.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassContentColor
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.liquidGlassActive

/**
 * 13.8.1 — secções de Umbral (G1, G2, G3, M2, M3, M4) e vista G6 do
 * calendário. Tudo local, sem conta, sem nuvem. Textos em português,
 * tom sóbrio, sem hype. Nada aqui inventa horas ou motivos: cada valor
 * vem dos dados que o app já calcula ou da camada de dados em
 * NewFeatures.kt.
 *
 * Simplificações registadas (ver aetheria-13.8.1-progress.md):
 * - G2: o gesto de três dedos fica para depois; só o botão.
 * - M2: adicionar é manual aqui em Umbral; a marcação automática pelo
 *   apontador precisa de um gancho no SkyPointerCard (fora do âmbito).
 * - M4: a quebra por luz branca é registada com um botão, porque a
 *   deteção automática de telas claras noutros ecrãs precisa de um
 *   gancho ao nível da app.
 */

private val RedDark = Color(0xFF400000)
private val RedText = Color(0xFFFF8A80)
private val RedExtremeBg = Color(0xFF200000)
private val RedExtremeText = Color(0xFFFF2D2D)

/** Local do diário / lugar ativo: nome do lugar, ou coordenadas arredondadas. */
private fun placeName(context: android.content.Context, f: Forecast): String {
    // O lugar SELECIONADO no app ("auto"): antes era a posição do
    // aparelho ou o primeiro guardado, ignorando a seleção — a memória
    // do céu agrupava as noites no lugar errado.
    val name = ForecastRepo.resolve(context, "auto")?.name
    if (!name.isNullOrBlank()) return name
    if (f.latitude.isNaN()) return ""
    val lon = if (f.longitude.isNaN()) 0.0 else f.longitude
    return String.format(Locale.US, "%.2f, %.2f", f.latitude, lon)
}

private fun lonOr0(f: Forecast) = if (f.longitude.isNaN()) 0.0 else f.longitude

/** Chave do lugar selecionado, para estado por lugar (lista da noite). */
private fun placeKey(context: android.content.Context, f: Forecast): String =
    ForecastRepo.resolve(context, "auto")?.key
        ?: dev.aetheria.data.cacheKeyFor(f.latitude, lonOr0(f))

/** "2h10" ou "45 min". */
private fun fmtDur(totalMin: Long): String {
    if (totalMin <= 0) return "0 min"
    return if (totalMin >= 60) "${totalMin / 60}h${(totalMin % 60).toString().padStart(2, '0')}"
    else "$totalMin min"
}

// ---------------------------------------------------------------- G2: apagão de luz

@Composable
fun BlackoutSection() {
    val context = LocalContext.current
    val active by Blackout.active.collectAsState()
    LaunchedEffect(Unit) { Blackout.refresh(context) }
    SectionCard(stringResource(R.string.aud_nf_blackout_title), Icons.Rounded.DarkMode, androidx.compose.material3.MaterialShapes.Cookie6Sided) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (active) {
                Text(
                    stringResource(R.string.aud_nf_blackout_on),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { Blackout.setActive(context, false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB00020),
                        contentColor = Color.White,
                    ), modifier = Modifier.touchPhysics(),
                ) { Text(stringResource(R.string.aud_nf_blackout_exit)) }
                Note(stringResource(R.string.aud_nf_blackout_note))
            } else {
                Text(
                    stringResource(R.string.aud_nf_blackout_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { Blackout.setActive(context, true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB00020),
                        contentColor = Color.White,
                    ), modifier = Modifier.touchPhysics(),
                ) { Text(stringResource(R.string.aud_nf_blackout_title)) }
            }
        }
    }
}

// ---------------------------------------------------------------- M3: escuro total hoje

/** Próxima noite com janela, calculada aqui: a ajuda em DarkWindow usa
 * noWindowReason como sinal, mas esse campo também vem preenchido nas
 * noites COM janela cortada pela Lua, por isso não serve. */
private fun nextNightWithWindow(from: LocalDate, zone: ZoneId, lat: Double, lon: Double): LocalDate? {
    for (i in 1..14) {
        val d = from.plusDays(i.toLong())
        val r = runCatching { DarkWindow.forDate(d, zone, lat, lon) }.getOrNull() ?: continue
        if (r.start > 0L && r.end > r.start) return d
    }
    return null
}

@Composable
fun DarkWindowCard(f: Forecast, fmt: Fmt, active: Boolean = true) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Só com a aba visível: as abas ficam compostas por baixo e o
    // ticker recompunha esta secção de 30 em 30 s sem ninguém a ver.
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        nowMs = System.currentTimeMillis()
        while (true) {
            delay(30_000)
            nowMs = System.currentTimeMillis()
        }
    }
    val lat = f.latitude
    val lon = lonOr0(f)
    val today = Instant.ofEpochSecond(nowMs / 1000).atZone(f.zone).toLocalDate()
    // M3: o cálculo da janela (crepúsculo astronómico + Lua, e a procura
    // da próxima noite com janela em 14 dias) corre em segundo plano —
    // feito em remember na thread principal, atrasava a abertura do
    // Umbral. Enquanto calcula, o cartão mostra "A calcular…".
    // 13.8.11: cached across tab switches (see TabComputeCache).
    val darkData by produceState<Pair<DarkWindow.Result?, LocalDate?>?>(initialValue = TabComputeCache.peek("dark-window", f to today), f, today) {
        value = TabComputeCache.getOrCompute("dark-window", f to today) {
            withContext(Dispatchers.Default) {
                if (lat.isNaN()) null to null else {
                    val r = runCatching { DarkWindow.forDate(today, f.zone, lat, lon) }.getOrNull()
                    val hasWindow = r != null && r.start > 0L && r.end > r.start
                    val n = if (r != null && !hasWindow) nextNightWithWindow(today, f.zone, lat, lon) else null
                    r to n
                }
            }
        }
    }
    val result = darkData?.first
    SectionCard(stringResource(R.string.aud_nf_dark_title), Icons.Rounded.DarkMode, androidx.compose.material3.MaterialShapes.Cookie6Sided) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (darkData == null) {
                Note(stringResource(R.string.a3feat_calc_loading))
                return@Column
            }
            if (result == null) {
                Note(stringResource(R.string.aud_nf_dark_noloc))
                return@Column
            }
            val hasWindow = result.start > 0L && result.end > result.start
            if (!hasWindow) {
                Text(
                    stringResource(R.string.aud_nf_dark_none),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Text(
                    result.noWindowReason ?: "Sem janela nesta noite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val next = darkData?.second
                Text(
                    if (next != null) stringResource(R.string.aud_nf_dark_next, fmt.shortDate(next))
                    else stringResource(R.string.aud_nf_dark_none14),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            val durMin = (result.end - result.start) / 60
            Text(
                stringResource(R.string.aud_nf_dark_range, fmt.time(result.start), fmt.time(result.end)),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Text(
                stringResource(R.string.aud_nf_duration, fmtDur(durMin)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val nowSec = nowMs / 1000
            val countdown = when {
                nowSec < result.start -> stringResource(R.string.aud_nf_dark_in, fmtDur((result.start - nowSec) / 60))
                nowSec < result.end -> stringResource(R.string.aud_nf_dark_left, fmtDur((result.end - nowSec) / 60))
                else -> stringResource(R.string.aud_nf_dark_ended, fmt.time(result.end))
            }
            Text(countdown, style = MaterialTheme.typography.bodyLarge)
            // Nota de janela cortada pela Lua.
            val moonNote = result.moonNote
            if (moonNote != null) Note(moonNote)
        }
    }
}

// ---------------------------------------------------------------- M4: adaptar o olho

@Composable
fun EyeTimerSection(active: Boolean = true) {
    val context = LocalContext.current
    val blackout by Blackout.active.collectAsState()
    LaunchedEffect(Unit) { Blackout.refresh(context) }
    var tick by remember { mutableStateOf(0) }
    // GQ-3 (2026-12-10): "adaptado" sobrevive à rotação — com remember
    // perdia-se e a secção voltava a oferecer 20/30 min como se a
    // contagem nunca tivesse terminado.
    var adapted by rememberSaveable { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val running = remember(tick) { EyeTimer.running(context) }
    // Idem: 1 s só com a aba visível. O fim da contagem continua a ser
    // detetado ao voltar (remaining lê o relógio, não o ticker).
    LaunchedEffect(running != null, active) {
        if (running != null && active) {
            nowMs = System.currentTimeMillis()
            while (true) {
                delay(1_000)
                nowMs = System.currentTimeMillis()
            }
        }
    }
    val remaining = if (running != null) EyeTimer.remainingMs(context, nowMs) else 0L
    LaunchedEffect(running, remaining) {
        if (running != null && remaining <= 0L) {
            EyeTimer.stop(context)
            adapted = true
            tick++
        }
    }
    val bg = if (blackout) RedExtremeBg else RedDark
    val fg = if (blackout) RedExtremeText else RedText
    SectionCard(stringResource(R.string.aud_nf_eye_title), Icons.Rounded.Schedule, androidx.compose.material3.MaterialShapes.Cookie6Sided) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                adapted -> {
                    Text(stringResource(R.string.aud_nf_eye_done_title), style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        stringResource(R.string.aud_nf_eye_done),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { adapted = false },
                        colors = ButtonDefaults.buttonColors(containerColor = glassOr(MaterialTheme.colorScheme.primary)),
                        border = if (liquidGlassActive()) glassBorderStroke() else null, modifier = Modifier.touchPhysics(),
                    ) { Text(stringResource(R.string.aud_nf_back)) }
                }
                running != null && running.broken -> {
                    Text(
                        stringResource(R.string.aud_nf_eye_broken),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                EyeTimer.start(context, running.durationMin)
                                adapted = false
                                tick++
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = glassOr(MaterialTheme.colorScheme.primary)),
                            border = if (liquidGlassActive()) glassBorderStroke() else null, modifier = Modifier.touchPhysics(),
                        ) { Text(stringResource(R.string.aud_nf_restart)) }
                        TextButton(
                            onClick = {
                                EyeTimer.stop(context)
                                tick++
                            },
                            colors = ButtonDefaults.textButtonColors(containerColor = glassOr(Color.Transparent)),
                            border = if (liquidGlassActive()) glassBorderStroke() else null, modifier = Modifier.touchPhysics(),
                        ) { Text(stringResource(R.string.aud_nf_stop)) }
                    }
                }
                running != null -> {
                    val total = running.durationMin * 60_000L
                    val done = (total - remaining).coerceIn(0L, total)
                    val mins = remaining / 60_000
                    val secs = (remaining % 60_000) / 1000
                    Column(
                        Modifier.fillMaxWidth().background(bg, RoundedCornerShape(20.dp)).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.displayMediumEmphasized,
                            color = fg,
                        )
                        LinearProgressIndicator(
                            progress = { (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = fg,
                            trackColor = fg.copy(alpha = 0.25f),
                        )
                        Text(
                            stringResource(R.string.aud_nf_eye_adapting),
                            style = MaterialTheme.typography.bodyMedium,
                            color = fg,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                EyeTimer.stop(context)
                                tick++
                            }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_stop), color = fg) }
                            TextButton(onClick = {
                                EyeTimer.markBroken(context)
                                tick++
                            }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_white_broke), color = fg) }
                        }
                    }
                    Note(stringResource(R.string.aud_nf_eye_note))
                }
                else -> {
                    Text(
                        stringResource(R.string.aud_nf_eye_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                EyeTimer.start(context, 20)
                                adapted = false
                                tick++
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                contentColor = glassContentColor(MaterialTheme.colorScheme.onSecondaryContainer),
                            ),
                            border = if (liquidGlassActive()) glassBorderStroke() else null, modifier = Modifier.touchPhysics(),
                        ) { Text("20 min") }
                        FilledTonalButton(
                            onClick = {
                                EyeTimer.start(context, 30)
                                adapted = false
                                tick++
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                                contentColor = glassContentColor(MaterialTheme.colorScheme.onSecondaryContainer),
                            ),
                            border = if (liquidGlassActive()) glassBorderStroke() else null, modifier = Modifier.touchPhysics(),
                        ) { Text("30 min") }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- G3: hoje não dá

/** G3 carregado em segundo plano: snapshot do céu, itens invisíveis e a hora a que cada um passa a dar. */
private data class NotVisibleData(
    val snapshot: List<SkyPointer.SkyTarget>,
    val items: List<NotVisible.Item>,
    val becomesVisibleAt: Map<String, Long>,
)

@Composable
fun NotVisibleSection(f: Forecast, fmt: Fmt) {
    val lat = f.latitude
    val lon = lonOr0(f)
    // GQ-1 (2026-12-10): "agora" é o relógio do aparelho, não
    // f.current.time — a hora do modelo (até ~1 h velha; com cache
    // desatualizado, dias) fazia o "hoje" voltar a ser ontem e os
    // motivos e as horas de "passa a dar" saírem do céu passado. Mesma
    // classe dos defeitos DT (eventos) e GJ-1 (Messier).
    val now = System.currentTimeMillis() / 1000
    val today = fmt.localDate(now)
    val cloud = f.current.cloudCover
    // G3: o snapshot do céu + o varrimento de 12 h em passos de 30 min
    // para cada alvo abaixo do horizonte correm em segundo plano — feitos
    // em remember na thread principal, atrasavam a abertura do Umbral.
    // Enquanto calcula, a secção mostra "A calcular…".
    // 13.8.11: cached across tab switches (see TabComputeCache).
    // P4 (2026-12-10): the key carries the hour bucket too — the snapshot
    // and the 12 h sweep start at the device clock (`now`), so with `f`
    // alone the "passa a dar" times froze at the first computation until
    // the next forecast refresh.
    val hour = TabComputeCache.hourBucket(now)
    val notVisibleData by produceState<NotVisibleData?>(initialValue = TabComputeCache.peek("not-visible", f to hour), f, hour) {
        value = TabComputeCache.getOrCompute("not-visible", f to hour) {
            withContext(Dispatchers.Default) {
                if (lat.isNaN()) return@withContext NotVisibleData(emptyList(), emptyList(), emptyMap())
                val snap = runCatching {
                    SkyPointer.snapshot(now, today, lat, lon, f.zone)
                }.getOrDefault(emptyList())
                val moonIllum = runCatching { Astro.moonState(now, lat, lon).illumination }.getOrDefault(Double.NaN)
                val list = runCatching { NotVisible.fromSnapshot(snap, now, cloud, moonIllum) }.getOrDefault(emptyList())
            // Hora a que um alvo abaixo do horizonte passa a dar (só o que
            // o app já calcula: nascer do planeta/Lua, ou varrimento de
            // 30 em 30 min).
            val moonDay = runCatching { Astro.moonDay(today, f.zone, lat, lon) }.getOrNull()
            val out = mutableMapOf<String, Long>()
            snap.filter { it.altitude <= 0 }.forEach { t ->
                val at: Long? = when {
                    t.kind == SkyPointer.Kind.PLANET && t.rise > now -> t.rise
                    t.kind == SkyPointer.Kind.MOON && moonDay != null && moonDay.rise > now -> moonDay.rise
                    t.kind == SkyPointer.Kind.PLANET || t.kind == SkyPointer.Kind.MOON -> null
                    else -> {
                        var found: Long? = null
                        var step = now + 1800
                        while (step <= now + 12 * 3600) {
                            val alt = when (t.kind) {
                                SkyPointer.Kind.MILKY_WAY -> Astro.galacticCenterPosition(step, lat, lon).altitude
                                else -> if (t.raDeg.isNaN()) Double.NaN else Astro.skyPosition(t.raDeg, t.decDeg, step, lat, lon).altitude
                            }
                            if (!alt.isNaN() && alt > 0) { found = step; break }
                            step += 1800
                        }
                        found
                    }
                }
                if (at != null) out[t.name] = at
            }
            NotVisibleData(snap, list, out)
            }
        }
    }
    val snapshot = notVisibleData?.snapshot ?: emptyList()
    val items = notVisibleData?.items ?: emptyList()
    val becomesVisibleAt = notVisibleData?.becomesVisibleAt ?: emptyMap()
    SectionCard(stringResource(R.string.aud_nf_notvis_title), Icons.Rounded.Visibility, androidx.compose.material3.MaterialShapes.Cookie6Sided) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (notVisibleData == null) {
                Note(stringResource(R.string.a3feat_calc_loading))
                return@Column
            }
            if (snapshot.isEmpty()) {
                Note(stringResource(R.string.aud_nf_notvis_nopos))
                return@Column
            }
            val general = items.filter { it.name == "Céu em geral" || it.name == "Objetos fracos" }
            val objects = items.filter { it.name != "Céu em geral" && it.name != "Objetos fracos" }
            if (objects.isEmpty() && general.isEmpty()) {
                Note(stringResource(R.string.aud_nf_notvis_none))
                return@Column
            }
            // Planetas, Lua e Via Láctea primeiro; do céu profundo, só os
            // mais brilhantes (a lista completa teria mais de cem linhas).
            val byName = snapshot.associateBy { it.name }
            val (priority, rest) = objects.partition {
                val k = byName[it.name]?.kind
                k != SkyPointer.Kind.DEEP_SKY && k != SkyPointer.Kind.CONSTELLATION
            }
            val deepSorted = rest.sortedBy { byName[it.name]?.magnitude ?: Double.MAX_VALUE }.take(8)
            val shown = priority + deepSorted
            shown.forEach { item ->
                val at = becomesVisibleAt[item.name]
                FactRow(
                    item.name,
                    "",
                    sub = "hoje não dá: ${item.reason}" + (at?.let { " · passa a dar às ${fmt.time(it)}" } ?: ""),
                )
            }
            val hidden = objects.size - shown.size
            if (hidden > 0) Note(stringResource(R.string.aud_nf_more_below, hidden))
            general.forEach { item ->
                FactRow(item.name, "", sub = item.reason)
            }
            if (cloud.isNaN()) Note(stringResource(R.string.aud_nf_notvis_nocloud))
            Gap()
            Note(stringResource(R.string.aud_nf_notvis_note))
        }
    }
}

// ---------------------------------------------------------------- M2: lista da noite

private fun stateLabel(s: NightList.State) = when (s) {
    NightList.State.POR_VER -> "Por ver"
    NightList.State.VISTO -> "Visto"
    NightList.State.NAO_DEU -> "Não deu"
}

private val NOT_GIVEN_REASONS = listOf("Nublou", "Abaixo do horizonte", "Não se encontrou")

@Composable
fun NightListSection(f: Forecast, fmt: Fmt) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    // placeKey resolve o lugar selecionado (Prefs.places/currentPlace:
    // parse JSON) — a cada recomposição era parse repetido na main.
    // Amarrado à identidade da previsão (lugar+fetchedAt, chaves
    // baratas; f inteiro pagava equals das listas): trocar de lugar
    // ou refrescar traz f novo e resolve outra vez.
    val place = remember(f.latitude, f.longitude, f.fetchedAt) { placeKey(context, f) }
    val night = remember(tick, place, f.zone) { NightList.active(context, f.zone, place) }
    val history = remember(tick, place) { NightList.history(context, place) }
    var newName by remember { mutableStateOf("") }
    var reasonFor by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    SectionCard(stringResource(R.string.aud_nf_list_title), Icons.Rounded.Book, androidx.compose.material3.MaterialShapes.Cookie6Sided) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (night.items.isEmpty()) {
                Note(stringResource(R.string.aud_nf_list_empty))
            } else {
                night.items.forEach { item ->
                    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMediumEmphasized)
                                val meta = buildList {
                                    if (item.type.isNotBlank()) add(item.type)
                                    if (item.bestTime != 0L) add("melhor hora ${fmt.time(item.bestTime)}")
                                    if (!item.altitude.isNaN()) add("${item.altitude.roundToInt()}°")
                                }.joinToString(" · ")
                                if (meta.isNotEmpty()) {
                                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val stateText = stateLabel(item.state) +
                                    (item.reason?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
                                Text(stateText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = {
                                val next = if (item.state == NightList.State.VISTO) NightList.State.POR_VER else NightList.State.VISTO
                                NightList.setState(context, f.zone, place, item.name, next)
                                tick++
                            }, modifier = Modifier.touchPhysics()) {
                                Text(if (item.state == NightList.State.VISTO) stringResource(R.string.aud_nf_unmark) else stringResource(R.string.aud_nf_state_seen))
                            }
                            TextButton(onClick = {
                                reasonFor = if (reasonFor == item.name) null else item.name
                            }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_state_missed)) }
                            TextButton(onClick = {
                                NightList.remove(context, f.zone, place, item.name)
                                tick++
                            }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_remove)) }
                        }
                        if (reasonFor == item.name) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                NOT_GIVEN_REASONS.forEach { reason ->
                                    TextButton(onClick = {
                                        NightList.setState(context, f.zone, place, item.name, NightList.State.NAO_DEU, reason)
                                        reasonFor = null
                                        tick++
                                    }, modifier = Modifier.touchPhysics()) { Text(reason) }
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.padding(horizontal = 18.dp).touchPhysics(),
                ) { Text(stringResource(R.string.aud_nf_clear_list)) }
            }
            Row(
                Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.aud_nf_add_object)) },
                    singleLine = true,
                    // Redondo como o campo de busca do app (50): o raio
                    // pequeno por omissão deixava o campo quase quadrado.
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    val name = newName.trim()
                    if (name.isNotEmpty()) {
                        NightList.add(context, f.zone, place, NightList.Item(name = name))
                        newName = ""
                        tick++
                    }
                }, shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_add)) }
            }
            if (history.isNotEmpty()) {
                Text(
                    stringResource(R.string.aud_nf_prev_nights),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
                history.forEach { past ->
                    val seen = past.items.count { it.state == NightList.State.VISTO }
                    Row(
                        Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(past.dateKey, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                stringResource(R.string.aud_nf_seen_of, seen, past.items.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = {
                            NightList.copyFromHistory(context, f.zone, place, past)
                            tick++
                        }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_copy_today)) }
                    }
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp),
            containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.aud_nf_clear_q)) },
            text = { Text(stringResource(R.string.aud_nf_clear_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    NightList.clear(context, f.zone, place)
                    confirmClear = false
                    tick++
                }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_cancel)) }
            },
        )
    }
}

// ---------------------------------------------------------------- G1: memória do céu local

@Composable
fun SkyMemorySection(f: Forecast, fmt: Fmt) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    // Mesmo parse por recomposição que placeKey na NightListSection.
    val place = remember(f.latitude, f.longitude, f.fetchedAt) { placeName(context, f) }
    // GQ-2 (2026-12-10): "hoje" é o relógio do aparelho, não
    // f.current.time — com cache desatualizado o mês mostrado e a
    // janela típica podiam ser os do mês passado. Mesma classe da GQ-1.
    val today = fmt.today()
    val monthName = today.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }
    // G1: a leitura do diário do disco e a janela típica correm em
    // segundo plano — feitas em remember na thread principal, atrasavam
    // a abertura do Umbral. Enquanto carrega, a secção mostra "A calcular…".
    // 13.8.11: cached across tab switches (see TabComputeCache).
    val memory by produceState<Pair<List<SkyMemory.NightRecord>, Pair<Int, Int>?>?>(initialValue = TabComputeCache.peek("sky-memory", Triple(tick, place, today)), tick, place, today) {
        value = TabComputeCache.getOrCompute("sky-memory", Triple(tick, place, today)) {
            withContext(Dispatchers.Default) {
                val loaded = SkyMemory.loadAll(context)
                val c = loaded.count { it.place == place }
                val w = if (c >= 10 && place.isNotBlank()) {
                    runCatching { SkyMemory.typicalWindow(context, place, today.monthValue, f.zone) }.getOrNull()
                } else null
                loaded to w
            }
        }
    }
    val loadedAll = memory?.first ?: emptyList()
    val byPlace = remember(loadedAll) { loadedAll.groupBy { it.place } }
    val count = byPlace[place]?.size ?: 0
    val window = memory?.second
    var confirmDeletePlace by remember { mutableStateOf<String?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    SectionCard(stringResource(R.string.aud_nf_mem_title), Icons.Rounded.Info, androidx.compose.material3.MaterialShapes.Cookie6Sided) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (place.isBlank()) {
                Note(stringResource(R.string.aud_nf_mem_noplace))
                return@Column
            }
            if (memory == null) {
                Note(stringResource(R.string.a3feat_calc_loading))
                return@Column
            }
            Text(place, style = MaterialTheme.typography.titleMediumEmphasized)
            if (count < 10) {
                Text(
                    stringResource(R.string.aud_nf_mem_few, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (window != null) {
                    Text(
                        stringResource(R.string.aud_nf_mem_window, monthName, window.first, window.second),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        stringResource(R.string.aud_nf_mem_nomonth),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stringResource(R.string.aud_nf_mem_based, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (count in 10..19) {
                    Note(stringResource(R.string.aud_nf_mem_small))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { confirmDeletePlace = place }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_del_history)) }
                TextButton(onClick = { confirmDeleteAll = true }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_del_all)) }
            }
            val others = byPlace.keys.filter { it != place }.sorted()
            if (others.isNotEmpty()) {
                Text(
                    stringResource(R.string.aud_nf_other_places),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                others.forEach { other ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(other, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                stringResource(R.string.aud_nf_nights_logged, byPlace[other]?.size ?: 0),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { confirmDeletePlace = other }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_delete)) }
                    }
                }
            }
            Gap()
            Note(stringResource(R.string.aud_nf_local_only))
        }
    }
    if (confirmDeletePlace != null) {
        AlertDialog(
            shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp),
            containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
            onDismissRequest = { confirmDeletePlace = null },
            title = { Text(stringResource(R.string.aud_nf_del_history_q)) },
            text = { Text(stringResource(R.string.aud_nf_del_history_msg, confirmDeletePlace.toString())) },
            confirmButton = {
                TextButton(onClick = {
                    SkyMemory.deletePlace(context, confirmDeletePlace!!)
                    confirmDeletePlace = null
                    tick++
                }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeletePlace = null }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_cancel)) }
            },
        )
    }
    if (confirmDeleteAll) {
        AlertDialog(
            shape = continuousCardShape(LocalCardRounding.current.radiusDp.dp),
            containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text(stringResource(R.string.aud_nf_del_all_q)) },
            text = { Text(stringResource(R.string.aud_nf_del_all_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    SkyMemory.deleteAll(context)
                    confirmDeleteAll = false
                    tick++
                }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_del_all)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }, modifier = Modifier.touchPhysics()) { Text(stringResource(R.string.aud_nf_cancel)) }
            },
        )
    }
}

// ---------------------------------------------------------------- G6: piores noites

private data class NightScore(
    val date: LocalDate,
    val score: Int,
    val reasons: List<String>,
    val partial: Boolean,
)

private fun scoreNights(f: Forecast, context: Context): List<NightScore> {
    val lat = f.latitude
    val lon = lonOr0(f)
    if (lat.isNaN() || f.daily.isEmpty()) return emptyList()
    return f.daily.map { day ->
        val date = day.date
        val sun = runCatching { Astro.sunDay(date, lat, lon, f.zone) }.getOrNull()
        val nextSun = runCatching { Astro.sunDay(date.plusDays(1), lat, lon, f.zone) }.getOrNull()
        val start = sun?.astroDusk?.takeIf { it != 0L } ?: sun?.sunset ?: 0L
        val end = nextSun?.astroDawn?.takeIf { it != 0L } ?: nextSun?.sunrise ?: 0L
        val hours = if (start != 0L && end > start) {
            f.hourlyAll.filter { it.time in start..end }
        } else emptyList()
        val cloudAvg = hours.map { it.cloudCover }.filter { !it.isNaN() }.average().takeIf { !it.isNaN() }
        val humAvg = hours.map { it.humidity }.filter { !it.isNaN() }.average().takeIf { !it.isNaN() }
        val windAvg = hours.map { it.windSpeed }.filter { !it.isNaN() }.average().takeIf { !it.isNaN() }
        var seeing: Int? = null
        if (cloudAvg != null) {
            var s = 5
            if (cloudAvg > 40) s -= 1
            if (cloudAvg > 70) s -= 1
            if ((windAvg ?: 0.0) > 25) s -= 1
            if ((humAvg ?: 0.0) > 85) s -= 1
            seeing = s.coerceIn(1, 5)
        }
        val moonIllum = runCatching {
            Astro.moonState(date.atTime(23, 0).atZone(f.zone).toEpochSecond(), lat, lon).illumination
        }.getOrDefault(Double.NaN)
        val reasons = mutableListOf<String>()
        if (!moonIllum.isNaN() && moonIllum > 0.7) {
            reasons += context.getString(R.string.a5wn_reason_moon, (moonIllum * 100).roundToInt())
        }
        if (cloudAvg != null && cloudAvg > 40) {
            reasons += context.getString(R.string.a5wn_reason_clouds, cloudAvg.roundToInt())
        }
        if (seeing != null && seeing <= 2) reasons += context.getString(R.string.a5wn_reason_seeing, seeing)
        if (humAvg != null && humAvg > 85) reasons += context.getString(R.string.a5wn_reason_dew)
        if (cloudAvg == null) reasons += context.getString(R.string.a5wn_reason_no_cloud)
        val score = (
            (if (moonIllum.isNaN()) 0.0 else moonIllum * 4) +
                (cloudAvg?.div(25.0) ?: 0.0) +
                (seeing?.let { (5 - it).toDouble() } ?: 0.0)
            ).roundToInt().coerceIn(0, 12)
        NightScore(date, score, reasons, partial = cloudAvg == null)
    }
}

/** Vista "Piores noites" do calendário: o mês ordenado do pior para o
 * melhor, com motivo por noite e pontuação visível. Cada noite má liga
 * à próxima noite boa. É previsão, não observação. */
@Composable
fun WorstNightsView(f: Forecast) {
    val context = LocalContext.current
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }
    val scores = remember(f, context) { scoreNights(f, context) }
    val sorted = remember(scores) { scores.sortedByDescending { it.score } }
    var expanded by remember { mutableStateOf<LocalDate?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Note(stringResource(R.string.a5wn_note_forecast))
        if (f.daily.isNotEmpty() && f.daily.size < 30) {
            Note(stringResource(R.string.a5wn_note_until, dateFmt.format(f.daily.last().date)))
        }
        if (scores.isEmpty()) {
            Note(stringResource(R.string.a5wn_note_empty))
            return@Column
        }
        val bad = sorted.filter { it.score >= 6 }
        if (bad.isEmpty()) {
            Text(
                stringResource(R.string.a5wn_no_bad_nights),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Text(
                stringResource(R.string.a5wn_best_nights),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            scores.sortedBy { it.score }.take(5).forEach { night ->
                WorstNightRow(night, dateFmt, null, expanded == night.date, onToggle = {
                    expanded = if (expanded == night.date) null else night.date
                })
            }
            return@Column
        }
        sorted.forEach { night ->
            val nextGood = if (night.score >= 6) {
                scores.filter { it.date > night.date && it.score <= 3 }.minByOrNull { it.date }
            } else null
            WorstNightRow(night, dateFmt, nextGood, expanded == night.date, onToggle = {
                expanded = if (expanded == night.date) null else night.date
            })
        }
    }
}

@Composable
private fun WorstNightRow(
    night: NightScore,
    dateFmt: DateTimeFormatter,
    nextGood: NightScore?,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    AppCard(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        dateFmt.format(night.date),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        night.reasons.joinToString("; ").ifEmpty { stringResource(R.string.a5wn_no_reasons) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (night.partial) {
                        Text(
                            stringResource(R.string.a5wn_partial),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "${night.score}/12",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
            }
            if (expanded) {
                if (night.score >= 6) {
                    Text(
                        if (nextGood != null) stringResource(R.string.a5wn_next_good, dateFmt.format(nextGood.date), nextGood.score)
                        else stringResource(R.string.a5wn_no_good_night),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        stringResource(R.string.a5wn_good_night_no_reasons),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
