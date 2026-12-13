@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.detail
import dev.aetheria.ui.effects.touchPhysics

import android.content.Context
import android.hardware.GeomagneticField
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.Blackout
import dev.aetheria.data.DeepSky
import dev.aetheria.data.Forecast
import dev.aetheria.data.SkyPointer
import dev.aetheria.data.SkyPointerSensors
import dev.aetheria.data.WeatherInfo
import dev.aetheria.ui.Fmt
import dev.aetheria.ui.TabComputeCache
import dev.aetheria.ui.components.SectionCard
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassContentColor
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.theme.LocalAppColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun Forecast.lonOr0() = if (longitude.isNaN()) 0.0 else longitude

/**
 * Live sky pointer: shows where the phone points (azimuth + altitude), what is
 * in that direction right now (planets, Moon, Milky Way core, Messier objects and
 * constellations), and photo guidance for the best target. Called from the Umbral tab.
 *
 * Without compass sensors the card still renders: it says the compass is not
 * available and still shows the best target, so the user can find it by the
 * given direction. Target positions are computed once per forecast (they move
 * slowly); only the cheap angular-separation check runs on every sensor tick.
 *
 * The compass reads magnetic north and the target bearings are true north, so the
 * pointing azimuth is corrected by the local magnetic declination (about −20° in
 * São Paulo) before anything is compared — without it a small target like a
 * nebula would be a full hand's width off. The declination comes from
 * GeomagneticField, on-device, with no permission or network.
 */
@Composable
fun SkyPointerCard(
    f: Forecast,
    fmt: Fmt,
    focusTarget: SkyPointer.SkyTarget? = null,
    onClearFocus: (() -> Unit)? = null,
    // 13.8.11: the Umbral tab stays composed when the user leaves it (tab
    // host in WeatherApp), so the sensors below must only run while this
    // tab is the visible one — otherwise the listener would keep running
    // on the other tabs.
    active: Boolean = true,
) {
    val context = LocalContext.current
    // G5: alvo da pausa "Pare e respire" (guardado ao tocar no botão).
    var breatheTarget by remember { mutableStateOf<SkyPointer.SkyTarget?>(null) }
    // G2: o texto da pausa fica em vermelho quando o apagão está ativo.
    val blackoutActive by Blackout.active.collectAsState()
    LaunchedEffect(Unit) { Blackout.refresh(context) }
    // Sem câmera no apontador: só a esfera (o mostrador). O botão de
    // câmera e o fundo de câmera foram removidos — a RA continua a ter
    // câmera (SkyArScreen), só o apontador não.
    val sensors = remember { SkyPointerSensors(context) }
    val available = remember { sensors.available }
    var pointing by remember { mutableStateOf<SkyPointer.DevicePointing?>(null) }

    // "Agora" é o relógio do aparelho, não a hora do modelo (DT/FA-1):
    // o instantâneo das posições e a procura do melhor alvo partem daqui
    // — com a hora do modelo, um alvo podia estar até 15° fora do sítio
    // (o céu gira 15°/h) e "esta noite" podia ser a noite passada depois
    // da meia-noite. O instantâneo continua guardado por previsão
    // (TabComputeCache, chave f), por isso só fica certo na hora em que
    // é calculado e envelhece como antes — mas sem o desvio inicial.
    val now = System.currentTimeMillis() / 1000
    val lat = f.latitude
    val lon = f.lonOr0()
    val declination = remember(lat, lon) {
        GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble()
    }

    // Os sensores disparam ~15–20×/s (SENSOR_DELAY_UI) mesmo com o telefone
    // parado — o ruído recompunha o cartão do apontador sem parar. Só se
    // atualiza quando a direção mudou ≥ 0,5°: o mostrador continua fluido
    // e o telefone parado não recompõe nada.
    val lastPointing = remember { mutableStateOf<SkyPointer.DevicePointing?>(null) }
    DisposableEffect(sensors, declination, active) {
        if (!active) return@DisposableEffect onDispose { }
        sensors.start { p ->
            val np = p.copy(azimuth = ((p.azimuth + declination) % 360 + 360) % 360)
            val last = lastPointing.value
            if (last == null ||
                abs(((np.azimuth - last.azimuth) % 360 + 540) % 360 - 180) >= 0.5 ||
                abs(np.altitude - last.altitude) >= 0.5
            ) {
                lastPointing.value = np
                pointing = np
            }
        }
        onDispose { sensors.stop() }
    }
    // Dropping the stale pointing when the card goes inactive, so the
    // dial does not show an old direction on return to the tab.
    LaunchedEffect(active) {
        if (!active) {
            pointing = null
            lastPointing.value = null
        }
    }

    // Apontador: o snapshot do céu e o melhor alvo correm em segundo
    // plano — feitos em remember na thread principal, atrasavam a
    // abertura do Umbral (e o mesmo snapshot era calculado duas vezes:
    // aqui e no G3). Enquanto calcula, mostra "A calcular…" em vez de
    // "sem alvo", a não ser que já haja um alvo focado (da busca ou do
    // catálogo), que aparece logo.
    // 13.8.11: cached across tab switches (see TabComputeCache).
    // P4 (2026-12-10): the key carries the hour bucket too — the snapshot
    // and the best target are computed from the device clock (`now`), so
    // with `f` alone they froze at the first computation until the next
    // forecast refresh (the sky turns 15°/h).
    val hour = TabComputeCache.hourBucket(now)
    val pointerData by produceState<Pair<List<SkyPointer.SkyTarget>, SkyPointer.BestTarget?>?>(initialValue = TabComputeCache.peek("pointer-snapshot", f to hour), f, hour) {
        value = TabComputeCache.getOrCompute("pointer-snapshot", f to hour) {
            withContext(Dispatchers.Default) {
                val snap = SkyPointer.snapshot(now, fmt.localDate(now), lat, lon, f.zone)
                snap to SkyPointer.bestTarget(snap, now, lat, lon, f.zone)
            }
        }
    }
    val snapshot = pointerData?.first ?: emptyList()
    val best = pointerData?.second
    val inDirection = pointing?.let { SkyPointer.targetsInDirection(snapshot, it) } ?: emptyList()

    SectionCard(stringResource(R.string.a3ptr_title), Icons.Rounded.Explore, MaterialShapes.Cookie6Sided) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Guided pointer first: where to point the phone for the active target.
            // The active target is the focused one (from Messier / object search) or
            // the best target right now; its CURRENT altitude/azimuth drive the
            // instruction — best.bestAltitude/bestAzimuth are the 12 h peak, not now.
            val activeTarget = focusTarget ?: best?.target
            if (activeTarget == null) {
                Note(
                    stringResource(
                        if (pointerData == null) R.string.a3feat_calc_loading
                        else R.string.a3ptr_no_target_now
                    )
                )
            } else {
                val target = activeTarget
                Text(
                    L.s(R.string.a3ptr_guide_visible, target.name),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
                Text(
                    L.s(
                        R.string.a3ptr_guide_point,
                        WeatherInfo.compass(target.azimuth),
                        target.azimuth.roundToInt(),
                        target.altitude.roundToInt(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
                // Zona de orientação (13.8.1): o desenho próprio do
                // apontador é sempre o primeiro plano — o mostrador grande
                // no centro, com a instrução de viragem por baixo e a lista
                // de alvos a seguir. Só a esfera, sobre o fundo escuro
                // original do mostrador — sem texto "Sem câmera" no meio da
                // tela e sem caixa preta vazia. A altura é fixa (220 dp)
                // para o cartão não crescer nem encolher.
            val deltaAz = pointing?.let { ((target.azimuth - it.azimuth + 540) % 360) - 180 }
            val deltaAlt = pointing?.let { target.altitude - it.altitude }
            val separation = pointing?.let {
                SkyPointer.angularSeparation(it.altitude, it.azimuth, target.altitude, target.azimuth)
            }
            // Só a esfera, sem cor atrás dela: o mostrador flutua sobre
            // o fundo do cartão — sem o retângulo azul-escuro que havia
            // atrás do mostrador.
            Box(
                Modifier.fillMaxWidth().height(220.dp).padding(top = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Só a esfera: o mostrador do apontador, sem câmera.
                SkyCompassDial(pointing, target)
            }
            val turnLine = if (pointing == null || separation == null || deltaAz == null || deltaAlt == null) {
                ""
            } else if (separation <= 15.0) {
                stringResource(R.string.a3ptr_guide_on_target)
            } else {
                buildList {
                    if (abs(deltaAz) >= 5) {
                        add(
                            L.s(
                                if (deltaAz > 0) R.string.a3ptr_guide_right else R.string.a3ptr_guide_left,
                                abs(deltaAz).roundToInt(),
                            ),
                        )
                    }
                    if (abs(deltaAlt) >= 5) {
                        add(
                            L.s(
                                if (deltaAlt > 0) R.string.a3ptr_guide_up else R.string.a3ptr_guide_down,
                                abs(deltaAlt).roundToInt(),
                            ),
                        )
                    }
                }.joinToString(" · ")
            }
            Text(
                turnLine,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 18.dp),
            )
            // G5: o botão "Pare e respire" só aparece quando o objeto
            // apontado é difícil (ver isDifficultTarget): o objeto mais
            // próximo na direção do telefone, ou o objeto focado pelo
            // usuário. Para a Lua e planetas brilhantes não aparece.
            val breatheCandidate: SkyPointer.SkyTarget? = when {
                pointing == null -> activeTarget?.takeIf { isDifficultTarget(it) }
                else -> inDirection.firstOrNull()?.takeIf { isDifficultTarget(it) }
                    ?: focusTarget?.takeIf { isDifficultTarget(it) }
            }
            Row(
                Modifier.fillMaxWidth().height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (focusTarget != null && onClearFocus != null) {
                    TextButton(
                        onClick = onClearFocus,
                        modifier = Modifier.padding(horizontal = 10.dp).touchPhysics(),
                    ) {
                        Text(stringResource(R.string.a3ptr_guide_clear))
                    }
                }
                if (breatheCandidate != null) {
                    TextButton(
                        onClick = { breatheTarget = breatheCandidate },
                        modifier = Modifier.padding(horizontal = 10.dp).touchPhysics(),
                    ) {
                        Text(stringResource(R.string.a3ptr_breathe_pause))
                    }
                }
            }
            }

            // Fixed-height scrollable list ("Voltar ao melhor alvo"): the
            // targets in the pointing direction change with position (3 in
            // one place, 6 in another), so the list scrolls inside a
            // fixed-height area instead of resizing the card. All targets
            // stay reachable; only the card size stops changing.
            Column(
                Modifier.fillMaxWidth().height(168.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    !available -> Note(stringResource(R.string.a3ptr_no_compass))
                    pointing == null -> Note(stringResource(R.string.a3ptr_waiting))
                    else -> {
                        val p = pointing!!
                        FactRow(
                            stringResource(R.string.a3ptr_pointing_at),
                            bearing(p.azimuth),
                            sub = "${stringResource(R.string.a3ptr_altitude)} ${p.altitude.roundToInt()}°",
                            icon = Icons.Rounded.Explore,
                            shape = MaterialShapes.Circle,
                        )
                        if (inDirection.isEmpty()) {
                            Note(stringResource(R.string.a3ptr_nothing_here))
                        } else {
                            inDirection.forEach { t ->
                                FactRow(
                                    t.name,
                                    bearing(t.azimuth),
                                    sub = targetSub(t),
                                    icon = Icons.Rounded.Explore,
                                    shape = MaterialShapes.Circle,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                stringResource(R.string.a3ptr_photo_heading),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
            if (best == null) {
                Note(stringResource(R.string.a3ptr_no_target_now))
            } else {
                StatChips(
                    listOf(
                        Triple(
                            stringResource(R.string.a3ptr_best_target),
                            best.target.name,
                            "${best.bestAltitude.roundToInt()}° ${WeatherInfo.compass(best.bestAzimuth)}",
                        ),
                        Triple(
                            stringResource(R.string.a3ptr_best_time),
                            fmt.whenText(best.bestTime, now),
                            "${best.bestAltitude.roundToInt()}° ${WeatherInfo.compass(best.bestAzimuth)}",
                        ),
                    ),
                    perRow = 2,
                )
                Gap()
                Note(
                    L.s(
                        R.string.a3ptr_photo_tip,
                        bearing(best.bestAzimuth),
                        best.bestAltitude.roundToInt(),
                        fmt.time(best.bestTime),
                    ),
                )
                // Deep-sky and constellation winners also say what equipment they need
                // and how to photograph them.
                if (best.target.deepSkyKind != null) {
                    Gap()
                    Note(
                        L.s(
                            R.string.a3ds_equipment,
                            best.target.equipment?.let { L.s(DeepSky.equipmentLabel(it)) } ?: "",
                        ) + " " + L.s(DeepSky.tipRes(best.target.deepSkyKind)),
                    )
                }
            }
        }
    }

    // G5: a pausa é um diálogo de tela cheia por cima do apontador; ao
    // terminar (tempo, toque ou voltar), volta ao apontador com o alvo e
    // a posição ao vivo — os sensores nunca param durante a pausa.
    if (breatheTarget != null) {
        BreathePauseOverlay(
            target = breatheTarget!!,
            blackoutActive = blackoutActive,
            onEnd = { breatheTarget = null },
        )
    }
}

/** Fixed pseudo-random star positions on the dial sphere (pairs in 0..1), so the sphere reads as sky. */
private val DIAL_STARS = floatArrayOf(
    0.12f, 0.18f, 0.34f, 0.09f, 0.61f, 0.14f, 0.83f, 0.22f,
    0.21f, 0.38f, 0.47f, 0.31f, 0.72f, 0.41f, 0.90f, 0.52f,
    0.08f, 0.63f, 0.30f, 0.71f, 0.55f, 0.66f, 0.78f, 0.74f,
    0.18f, 0.86f, 0.42f, 0.90f, 0.66f, 0.88f, 0.88f, 0.85f,
)

/**
 * 3D compass dial (120 dp, inside the same fixed 124 dp zone): the sphere is
 * the sky around the user and the phone's pointing direction is its centre.
 *
 * - Sphere: radial shading, light from above, dark limb — the same procedural
 *   volume feel as the app's star spheres, drawn locally and simply.
 * - Horizon ring: the great circle at altitude 0, projected as an ellipse
 *   (semi-minor r·|sin pointing altitude|). The half in front of the user is
 *   bright, the half behind is a faint ghost; level, it is a straight line.
 * - Cardinals (N, L, S, O) sit on the horizon ring where they are in the sky
 *   for the current pointing azimuth; the ones behind the user are dimmed.
 * - Target marker: orthographic projection of the target direction onto the
 *   sphere (u = right from deltaAz, v = up from deltaAlt, in the pointing
 *   frame). Near the centre it is big and bright; near the rim it shrinks and
 *   dims; behind the user (separation > 90°) it is pinned to the rim, small
 *   and faded, so the user sees they must turn around.
 * - 3D arrow: a tapered shaft + head from the centre (the phone, a small dot)
 *   toward the marker. Its in-plane angle is atan2(u, v) from straight up, so
 *   it turns with deltaAz and tilts with deltaAlt; its length shortens in
 *   perspective as the target comes straight ahead (sin of the separation),
 *   so a target high above reads as a short, steep arrow and a target to the
 *   side as a long, flat one. On target (separation ≤ 15°) the arrow gives
 *   way to a ring around the centred marker.
 *
 * Without sensors there is no pointing to project from, so only the sphere,
 * its stars and a level horizon line are drawn — no arrow, no marker.
 */
@Composable
private fun SkyCompassDial(
    pointing: SkyPointer.DevicePointing?,
    target: SkyPointer.SkyTarget,
) {
    // No tema claro o mostrador é claro como o resto da tela (13.8.113):
    // esfera cinzenta clara com marcas escuras; no escuro, a esfera
    // cinzenta escura como já é, sem azul. "mark" é a cor das marcas
    // (branca no escuro) — e também do marcador e da seta: o apontador
    // só tem cinzentos neutros, sem azul (decisão).
    val light = !LocalAppColors.current.isDark
    val mark = if (light) Color(0xFF1A1A1A) else Color.White
    val textMeasurer = rememberTextMeasurer()
    Canvas(Modifier.size(180.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val centre = Offset(cx, cy)
        // Sphere: light from above, dark limb. Neutral greys, no blue:
        // the dial is just the sphere, with no blue colour behind it
        // or in it.
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to if (light) Color(0xFFE9E9EA) else Color(0xFF3A3A40),
                    0.55f to if (light) Color(0xFFC9C9CC) else Color(0xFF1C1C20),
                    1.0f to if (light) Color(0xFF9B9BA0) else Color(0xFF060607),
                ),
                center = Offset(cx - r * 0.28f, cy - r * 0.34f),
                radius = r * 1.2f,
            ),
            radius = r,
            center = centre,
        )
        // Faint fixed stars, so the sphere reads as sky, not a ball.
        for (i in 0 until 16) {
            val sx = DIAL_STARS[i * 2] * 2f - 1f
            val sy = DIAL_STARS[i * 2 + 1] * 2f - 1f
            if (sx * sx + sy * sy > 0.81f) continue
            drawCircle(
                mark.copy(alpha = 0.28f),
                radius = 1.2f,
                center = Offset(cx + sx * r * 0.92f, cy + sy * r * 0.92f),
            )
        }
        // Limb darkening + rim.
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.78f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.35f),
                ),
                center = centre,
                radius = r,
            ),
            radius = r,
            center = centre,
        )
        drawCircle(
            mark.copy(alpha = 0.20f),
            radius = r,
            center = centre,
            style = Stroke(width = 1.5f),
        )

        val pAlt = pointing?.altitude
        val pAz = pointing?.azimuth
        if (pAlt != null && pAz != null) {
            val pAltR = pAlt * PI / 180
            val sinP = sin(pAltR)
            val cosP = cos(pAltR)
            // Horizon ring: ellipse with semi-minor r·|sin pAlt|, front half
            // bright, back half a faint ghost; level, a straight line.
            val ry = r * abs(sinP).toFloat()
            if (ry < 1.5f) {
                drawLine(
                    mark.copy(alpha = 0.35f),
                    Offset(cx - r, cy),
                    Offset(cx + r, cy),
                    strokeWidth = 1.5f,
                )
            } else {
                val topLeft = Offset(cx - r, cy - ry)
                val ellipseSize = Size(2 * r, 2 * ry)
                val frontStart = if (sinP >= 0) 0f else 180f
                drawArc(
                    mark.copy(alpha = 0.10f),
                    frontStart + 180f,
                    180f,
                    false,
                    topLeft,
                    ellipseSize,
                    style = Stroke(width = 1.5f),
                )
                drawArc(
                    mark.copy(alpha = 0.45f),
                    frontStart,
                    180f,
                    false,
                    topLeft,
                    ellipseSize,
                    style = Stroke(width = 1.5f),
                )
            }
            // Cardinal points on the horizon ring, where they are in the sky.
            // Localised initials (N/L/S/O in pt-BR, N/E/S/W in English…):
            // the old hardcoded "L"/"O" was wrong in every other locale.
            val cardinals = listOf(0.0, 90.0, 180.0, 270.0).map { az -> WeatherInfo.compass(az) to az }
            for ((letter, az) in cardinals) {
                val dAz = ((az - pAz + 540) % 360 - 180) * PI / 180
                val u = sin(dAz)
                val v = -sinP * cos(dAz)
                val z = cosP * cos(dAz)
                val pos = Offset(cx + (u * r).toFloat(), cy - (v * r).toFloat())
                val labelStyle = TextStyle(
                    color = mark.copy(alpha = if (z >= 0) 0.85f else 0.35f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                val layout = textMeasurer.measure(letter, labelStyle)
                drawText(
                    textMeasurer,
                    letter,
                    topLeft = pos - Offset(layout.size.width / 2f, layout.size.height / 2f),
                    style = labelStyle,
                )
            }
            // Target marker: orthographic projection of the target direction
            // onto the sphere (u = right, v = up, in the pointing frame).
            val dAz = ((target.azimuth - pAz + 540) % 360 - 180) * PI / 180
            val tAltR = target.altitude * PI / 180
            val u = cos(tAltR) * sin(dAz)
            val v = cosP * sin(tAltR) - sinP * cos(tAltR) * cos(dAz)
            val sep = SkyPointer.angularSeparation(pAlt, pAz, target.altitude, target.azimuth)
            val z = cos(sep * PI / 180)
            val behind = sep > 90.0
            val markerDir = run {
                val len = sqrt(u * u + v * v)
                if (len > 0.05) Offset((u / len).toFloat(), (-v / len).toFloat()) else Offset(0f, 1f)
            }
            val markerPos = if (behind) {
                centre + markerDir * (r * 0.90f)
            } else {
                Offset(cx + (u * r).toFloat(), cy - (v * r).toFloat())
            }
            val depthScale = if (behind) 0.42f else (0.55f + 0.45f * z).toFloat()
            val markerAlpha = if (behind) 0.45f else (0.55f + 0.45f * z).toFloat()
            val markerR = r * 0.10f * depthScale
            // Glow halo + solid core + white heart, all in neutral grey.
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(mark.copy(alpha = 0.45f * markerAlpha), mark.copy(alpha = 0f)),
                    center = markerPos,
                    radius = markerR * 3.4f,
                ),
                radius = markerR * 3.4f,
                center = markerPos,
            )
            drawCircle(mark.copy(alpha = markerAlpha), radius = markerR, center = markerPos)
            drawCircle(
                Color.White.copy(alpha = 0.9f * markerAlpha),
                radius = markerR * 0.38f,
                center = markerPos,
            )
            if (sep <= 15.0) {
                // On target: the marker sits on the centre — ring it, no arrow.
                drawCircle(
                    mark.copy(alpha = 0.85f),
                    radius = markerR * 2.3f,
                    center = markerPos,
                    style = Stroke(width = 1.5f),
                )
            } else {
                // 3D arrow from the centre (the phone) toward the marker.
                // In-plane angle = atan2(u, v) from straight up; length
                // shortens in perspective as the target comes ahead
                // (sin of the separation), so a target high above reads as a
                // short, steep arrow and a target to the side as a long,
                // flat one. Width tapers with the same depth factor.
                val toMarker = markerPos - centre
                val dist = toMarker.getDistance()
                val dir = toMarker / dist
                val perp = Offset(-dir.y, dir.x)
                val arrowLen = dist * 0.72f
                val tip = centre + dir * arrowLen
                val df = (0.45f + 0.55f * sin(sep * PI / 180)).toFloat()
                val headLen = r * 0.16f * df
                val wBase = r * 0.055f * df
                val wTip = r * 0.02f * df
                val wHead = r * 0.085f * df
                val shaftBase = tip - dir * headLen
                val shaft = Path().apply {
                    moveTo((centre + perp * wBase).x, (centre + perp * wBase).y)
                    lineTo((shaftBase + perp * wTip).x, (shaftBase + perp * wTip).y)
                    lineTo((shaftBase - perp * wTip).x, (shaftBase - perp * wTip).y)
                    lineTo((centre - perp * wBase).x, (centre - perp * wBase).y)
                    close()
                }
                val head = Path().apply {
                    moveTo((shaftBase + perp * wHead).x, (shaftBase + perp * wHead).y)
                    lineTo((shaftBase - perp * wHead).x, (shaftBase - perp * wHead).y)
                    lineTo(tip.x, tip.y)
                    close()
                }
                drawPath(shaft, mark.copy(alpha = 0.85f * markerAlpha))
                drawPath(head, mark)
            }
            // The phone: a small dot at the centre, where the arrow starts.
            drawCircle(mark.copy(alpha = 0.9f), radius = 2.5f, center = centre)
        }
    }
}

/** Sub-line for a target in the pointing direction: altitude + magnitude / phase / kind. */
private fun targetSub(t: SkyPointer.SkyTarget): String {
    val alt = "${t.altitude.roundToInt()}°"
    return when (t.kind) {
        SkyPointer.Kind.PLANET -> "$alt · mag ${String.format(Locale.US, "%.1f", t.magnitude ?: Double.NaN)}"
        SkyPointer.Kind.MOON -> if (t.detail != null) "$alt · ${t.detail}" else alt
        SkyPointer.Kind.MILKY_WAY -> alt
        SkyPointer.Kind.DEEP_SKY -> {
            val mag = "mag ${String.format(Locale.US, "%.1f", t.magnitude ?: Double.NaN)}"
            if (t.detail != null) "$alt · $mag · ${t.detail}" else "$alt · $mag"
        }
        // Constellations: the anchor star is the detail ("Acrux").
        SkyPointer.Kind.CONSTELLATION -> if (t.detail != null) "$alt · ${t.detail}" else alt
        // Stars: altitude + magnitude + constellation, like deep-sky objects.
        SkyPointer.Kind.STAR -> {
            val mag = "mag ${String.format(Locale.US, "%.1f", t.magnitude ?: Double.NaN)}"
            if (t.detail != null) "$alt · $mag · ${t.detail}" else "$alt · $mag"
        }
    }
}

// ---------------------------------------------------------------- G5: "Pare e respire"

/** Duração da pausa "Pare e respire": 15–20 s pela especificação; 18 s. */
private const val BREATHE_PAUSE_SECONDS = 18L

/**
 * Limiar de magnitude para um objeto contar como "difícil" (G5): magnitude
 * 8,0 ou mais fraca. A Lua não tem magnitude e os planetas brilhantes
 * ficam abaixo deste limiar, por isso o botão não aparece para eles.
 */
private const val BREATHE_MIN_MAGNITUDE = 8.0

/**
 * Um objeto é "difícil" (mostra o botão "Pare e respire") quando é uma
 * galáxia — objeto extenso e fraco mesmo quando a magnitude integrada
 * parece limítrofe (ex.: M101, mag 7,9) — ou quando a sua magnitude é
 * 8,0 ou mais fraca (galáxia fraca, cometa ou outro objeto fraco).
 *
 * Nota: o snapshot do apontador não inclui cometas; um cometa só chegaria
 * aqui pela regra da magnitude se alguma vez for incluído no snapshot.
 */
private fun isDifficultTarget(target: SkyPointer.SkyTarget): Boolean {
    if (target.deepSkyKind == DeepSky.Kind.GALAXY) return true
    val mag = target.magnitude
    return mag != null && mag >= BREATHE_MIN_MAGNITUDE
}

/**
 * Pausa "Pare e respire" (G5): tela quase preta de tela cheia com só o nome
 * do objeto e a altitude — sem descrição, sem dados, sem botões, sem mapa.
 *
 * - Termina sozinha ao fim de [BREATHE_PAUSE_SECONDS] e volta ao apontador
 *   sem perder o alvo; um toque na tela termina mais cedo; o botão de
 *   voltar funciona (onDismissRequest do diálogo).
 * - Com o apagão (G2) ativo o texto fica em vermelho, sem branco.
 * - Se o app for para segundo plano (ex.: uma chamada), a pausa é
 *   cancelada e o apontador volta ao estado normal.
 * - Os sensores do apontador continuam a correr durante a pausa, por isso
 *   ao voltar o apontador mostra a posição atual do alvo, mesmo que o
 *   telefone se tenha movido.
 */
@Composable
private fun BreathePauseOverlay(
    target: SkyPointer.SkyTarget,
    blackoutActive: Boolean,
    onEnd: () -> Unit,
) {
    val latestOnEnd by rememberUpdatedState(onEnd)
    LaunchedEffect(target) {
        delay(BREATHE_PAUSE_SECONDS * 1000)
        latestOnEnd()
    }
    // Uma chamada (ou outra saída do app) cancela a pausa.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) latestOnEnd()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val textColor = if (blackoutActive) Color(0xFFFF3B30) else Color.White.copy(alpha = 0.9f)
    Dialog(
        onDismissRequest = onEnd,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = true,
        ),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color(0xFF050505)).clickable { onEnd() },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Text(
                    target.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = textColor,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "${stringResource(R.string.a3ptr_altitude)} ${target.altitude.roundToInt()}°",
                    style = MaterialTheme.typography.titleLarge,
                    color = textColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
