@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.aetheria.R
import dev.aetheria.data.Astro
import dev.aetheria.data.AstroCalc
import dev.aetheria.data.AstroCalcInput
import dev.aetheria.data.AstroCalcTarget
import dev.aetheria.data.AstroCalcWarning
import dev.aetheria.data.SensorPresets
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.glassBorderColor
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.detail.Gap
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Astrophotography calculator: pick a focal length, aperture, sensor and
 * target, and see the longest single frame that stays sharp (500 rule and
 * NPF rule side by side), the recommended exposure, how many frames to
 * stack, the total time, the suggested ISO and the stacking SNR gain.
 *
 * Visual pattern follows [FovScreen]: header with a back button, a
 * LazyColumn of glass controls, `±` steppers on the numeric fields,
 * FilterChips for the discrete choices, results in an [AppCard].
 * (The press/stagger motion from the feature branch is not used here:
 * the clean tree has no `ui.motion` package.)
 *
 * Moon light: [dev.aetheria.data.Forecast] carries no direct
 * `moonIllumination` field, so — exactly like SkySections.kt does for the
 * meteor showers — the illumination is computed on-device with
 * [Astro.moonState] at the forecast's current time and location.
 *
 * Uses the API in data/AstroCalc.kt (field names verified against it):
 * - `AstroCalcTarget` enum: MILKY_WAY, MOON, PLANET, DEEP_SKY, each with
 *   `defaultDeclinationDeg: Double`.
 * - `AstroCalcInput(focalMm, apertureMm, sensor, target, declinationDeg,
 *   tracked, lightPollution, moonIllumination)`.
 * - `AstroCalc.calculate(input): AstroCalcResult` with
 *   `rule500Sec`, `npfSec`, `recommendedExposureSec`, `frames`,
 *   `totalMinutes`, `suggestedIso`, `snrGain`, `warnings`.
 * - `AstroCalcWarning` enum: TRAIL_RISK, MOON_INTERFERENCE, TOO_BRIGHT,
 *   TRACKER_RECOMMENDED.
 */
@Composable
fun AstroCalcScreen(forecast: dev.aetheria.data.Forecast, onBack: () -> Unit, initialTargetIdx: Int = 0) {
    val targets = AstroCalcTarget.entries
    val safeInitialTarget = initialTargetIdx.coerceIn(0, targets.lastIndex)

    var focalText by rememberSaveable { mutableStateOf("200") }
    var apertureText by rememberSaveable { mutableStateOf("50") }
    var sensorIdx by rememberSaveable { mutableIntStateOf(0) }
    var targetIdx by rememberSaveable { mutableIntStateOf(safeInitialTarget) }
    var declinationText by rememberSaveable {
        mutableStateOf(formatDeclination(targets[safeInitialTarget].defaultDeclinationDeg))
    }
    var tracked by rememberSaveable { mutableStateOf(false) }
    var lightPollution by rememberSaveable { mutableIntStateOf(3) }

    val focalMm = focalText.toIntOrNull()?.coerceIn(10, 2000) ?: 200
    val apertureMm = apertureText.toIntOrNull()?.coerceIn(5, 500) ?: 50
    val sensor = SensorPresets.ALL[sensorIdx.coerceIn(0, SensorPresets.ALL.lastIndex)]
    val target = targets[targetIdx.coerceIn(0, targets.lastIndex)]
    val declinationDeg = declinationText.toDoubleOrNull()?.coerceIn(-90.0, 90.0)
        ?: target.defaultDeclinationDeg

    // Same on-device source SkySections uses: no moon field on Forecast.
    // DT (2026-12-10, ronda 2): a iluminação é "agora" — relógio do
    // aparelho, não forecast.current.time (hora do modelo, até ~1 h
    // velha; com cache desatualizado, dias).
    val moonIllumination = Astro.moonState(
        System.currentTimeMillis() / 1000,
        forecast.latitude,
        forecast.longitude.takeIf { !it.isNaN() } ?: 0.0,
    ).illumination

    val result = AstroCalc.calculate(
        AstroCalcInput(
            focalMm = focalMm.toDouble(),
            apertureMm = apertureMm.toDouble(),
            sensor = sensor,
            target = target,
            declinationDeg = declinationDeg,
            tracked = tracked,
            lightPollution = lightPollution,
            moonIllumination = moonIllumination,
        ),
    )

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
            Text(stringResource(R.string.a5calc_title), style = MaterialTheme.typography.headlineSmallEmphasized)
        }
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.a5calc_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Gap(16.dp)
            }
            item {
                Text(stringResource(R.string.a5calc_focal), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { focalText = (focalMm - 10).coerceAtLeast(10).toString() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                        ),
                        border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
                    ) { Text("−10") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        focalText, { it.filter { c -> c.isDigit() }.take(4).let { t -> focalText = t } },
                        label = { Text(stringResource(R.string.a5calc_focal)) },
                        suffix = { Text("mm") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = glassOr(Color.Transparent),
                            unfocusedContainerColor = glassOr(Color.Transparent),
                            focusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.primary),
                            unfocusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.outline),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { focalText = (focalMm + 10).coerceAtMost(2000).toString() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                        ),
                        border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
                    ) { Text("+10") }
                }
                Gap(12.dp)
                Text(stringResource(R.string.a5calc_aperture), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { apertureText = (apertureMm - 5).coerceAtLeast(5).toString() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                        ),
                        border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
                    ) { Text("−5") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        apertureText, { it.filter { c -> c.isDigit() }.take(3).let { t -> apertureText = t } },
                        label = { Text(stringResource(R.string.a5calc_aperture)) },
                        suffix = { Text("mm") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = glassOr(Color.Transparent),
                            unfocusedContainerColor = glassOr(Color.Transparent),
                            focusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.primary),
                            unfocusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.outline),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { apertureText = (apertureMm + 5).coerceAtMost(500).toString() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                        ),
                        border = glassBorderOr(null), modifier = Modifier.touchPhysics(),
                    ) { Text("+5") }
                }
                Spacer(Modifier.height(6.dp))
                // Same f-number readout as FovScreen: the field takes the
                // aperture diameter in mm, so the f-number is what tells
                // the user what they actually typed (and the NPF rule
                // depends on it).
                Text(
                    if (result.focalRatio.isNaN()) "–" else String.format(Locale.US, "f/%.1f", result.focalRatio),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Gap(16.dp)
            }
            item {
                Text(stringResource(R.string.a5calc_sensor), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    SensorPresets.ALL.forEachIndexed { i, s ->
                        FilterChip(
                            selected = i == sensorIdx,
                            onClick = { sensorIdx = i },
                            label = { Text(s.name) },
                            shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
                        )
                    }
                }
                Gap(16.dp)
            }
            item {
                Text(stringResource(R.string.a5calc_target), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    targets.forEachIndexed { i, t ->
                        FilterChip(
                            selected = i == targetIdx,
                            onClick = {
                                targetIdx = i
                                // Novo alvo: a declinação volta ao padrão
                                // dele; o utilizador pode ajustar depois.
                                declinationText = formatDeclination(t.defaultDeclinationDeg)
                            },
                            label = { Text(stringResource(targetLabelRes(t))) },
                            shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
                        )
                    }
                }
                Gap(16.dp)
            }
            item {
                Text(stringResource(R.string.a5calc_declination), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    declinationText,
                    {
                        it.filter { c -> c.isDigit() || c == '-' || c == '.' || c == ',' }
                            .replace(',', '.').take(6).let { t -> declinationText = t }
                    },
                    label = { Text(stringResource(R.string.a5calc_declination)) },
                    suffix = { Text("°") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = glassOr(Color.Transparent),
                        unfocusedContainerColor = glassOr(Color.Transparent),
                        focusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.primary),
                        unfocusedBorderColor = glassBorderColor(MaterialTheme.colorScheme.outline),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Gap(16.dp)
            }
            item {
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tracked,
                        onClick = { tracked = true },
                        label = { Text(stringResource(R.string.a5calc_tracked)) },
                        shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
                    )
                    FilterChip(
                        selected = !tracked,
                        onClick = { tracked = false },
                        label = { Text(stringResource(R.string.a5calc_untracked)) },
                        shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
                    )
                }
                Gap(16.dp)
            }
            item {
                Text(stringResource(R.string.a5calc_light_pollution), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { level ->
                        FilterChip(
                            selected = level == lightPollution,
                            onClick = { lightPollution = level },
                            label = { Text(level.toString()) },
                            shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
                        )
                    }
                }
                Gap(16.dp)
            }
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        // Regra dos 500 e NPF lado a lado.
                        Row(Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.a5calc_rule500),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    formatExposure(result.rule500Sec),
                                    style = MaterialTheme.typography.titleLargeEmphasized,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.a5calc_rule_npf),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    formatExposure(result.npfSec),
                                    style = MaterialTheme.typography.titleLargeEmphasized,
                                )
                            }
                        }
                        Gap(16.dp)
                        ResultRow(
                            labelRes = R.string.a5calc_exposure_per_frame,
                            value = formatExposure(result.recommendedExposureSec),
                            emphasized = true,
                        )
                        ResultRow(
                            labelRes = R.string.a5calc_frames,
                            value = result.frames.toString(),
                        )
                        ResultRow(
                            labelRes = R.string.a5calc_total_time,
                            value = formatTotalMinutes(result.totalMinutes),
                        )
                        ResultRow(
                            labelRes = R.string.a5calc_iso,
                            value = "ISO ${result.suggestedIso}",
                        )
                        ResultRow(
                            labelRes = R.string.a5calc_snr_gain,
                            value = String.format(Locale.US, "×%.1f", result.snrGain),
                        )
                        if (result.warnings.isNotEmpty()) {
                            Gap(12.dp)
                            result.warnings.forEachIndexed { i, warning ->
                                Text(
                                    stringResource(warningLabelRes(warning)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (i < result.warnings.lastIndex) Gap(6.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One label/value row inside the results card. */
@Composable
private fun ResultRow(labelRes: Int, value: String, emphasized: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = if (emphasized) MaterialTheme.typography.titleMediumEmphasized
                else MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.End,
        )
    }
    Gap(8.dp)
}

/** Target label — the a5calc_target_* strings, never the FOV PhotoTarget. */
private fun targetLabelRes(target: AstroCalcTarget): Int = when (target) {
    AstroCalcTarget.MILKY_WAY -> R.string.a5calc_target_milky_way
    AstroCalcTarget.MOON -> R.string.a5calc_target_moon
    AstroCalcTarget.PLANET -> R.string.a5calc_target_planet
    AstroCalcTarget.DEEP_SKY -> R.string.a5calc_target_deep_sky
}

/** Warning text for one [AstroCalcWarning]. */
private fun warningLabelRes(warning: AstroCalcWarning): Int = when (warning) {
    AstroCalcWarning.TRAIL_RISK -> R.string.a5calc_warning_trail
    AstroCalcWarning.MOON_INTERFERENCE -> R.string.a5calc_warning_moon
    AstroCalcWarning.TOO_BRIGHT -> R.string.a5calc_warning_bright
    AstroCalcWarning.TRACKER_RECOMMENDED -> R.string.a5calc_warning_tracker
}

/**
 * Seconds as a photographer reads them: under 1 s as a fraction (1/125s),
 * 1–59 s with one decimal, 60 s and over as minutes ("2 min 30 s",
 * "5 min" when exact).
 */
private fun formatExposure(seconds: Double): String {
    if (seconds.isNaN() || seconds <= 0.0) return "–"
    if (seconds < 1.0) {
        val denom = (1.0 / seconds).roundToInt().coerceAtLeast(1)
        return "1/${denom}s"
    }
    if (seconds >= 60.0) {
        val total = seconds.roundToInt()
        val minutes = total / 60
        val rest = total % 60
        return if (rest == 0) "${minutes} min" else "${minutes} min ${rest} s"
    }
    return if (seconds == seconds.roundToInt().toDouble()) {
        "${seconds.roundToInt()} s"
    } else {
        String.format(Locale.US, "%.1f s", seconds)
    }
}

/** Total integration time, already in minutes: "30 min" / "1 h 5 min". */
private fun formatTotalMinutes(minutes: Double): String {
    if (minutes.isNaN() || minutes <= 0.0) return "–"
    if (minutes < 1.0) {
        // Totals under 1 min (e.g. tracked Moon: 30 × 1/125 s = 0.24 s)
        // would round to "0.0 min" as minutes — show seconds instead.
        val seconds = minutes * 60.0
        return if (seconds < 10.0) String.format(Locale.US, "%.1f s", seconds)
        else "${seconds.roundToInt()} s"
    }
    if (minutes < 60.0) return if (minutes == minutes.roundToInt().toDouble()) "${minutes.roundToInt()} min"
        else String.format(Locale.US, "%.1f min", minutes)
    val total = minutes.roundToInt()
    return if (total % 60 == 0) "${total / 60} h" else "${total / 60} h ${total % 60} min"
}

/** Declination without a trailing ".0" ("-27" instead of "-27.0"). */
private fun formatDeclination(degrees: Double): String =
    if (degrees == degrees.toLong().toDouble()) degrees.toLong().toString()
    else degrees.toString()
