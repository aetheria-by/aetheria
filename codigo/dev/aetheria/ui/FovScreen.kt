@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.aetheria.R
import dev.aetheria.data.AstroCalcTarget
import dev.aetheria.data.FovTarget
import dev.aetheria.data.FovTargets
import dev.aetheria.data.SensorPresets
import dev.aetheria.data.focalRatio
import dev.aetheria.data.fovDegrees
import dev.aetheria.data.framing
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
 * Field-of-view simulator: pick a focal length, aperture and sensor, pick a
 * target, and see how much of the frame it fills. Thin-lens geometry only —
 * see [dev.aetheria.data] FieldOfView.kt for the approximations.
 */
@Composable
fun FovScreen(forecast: dev.aetheria.data.Forecast, onBack: () -> Unit) {
    val openAstroCalc = LocalOpenAstroCalc.current
    var focalText by rememberSaveable { mutableStateOf("200") }
    var apertureText by rememberSaveable { mutableStateOf("50") }
    var sensorIdx by rememberSaveable { mutableIntStateOf(0) }
    var targetIdx by rememberSaveable { mutableIntStateOf(0) }

    val focalMm = focalText.toIntOrNull()?.coerceIn(10, 2000) ?: 200
    val apertureMm = apertureText.toIntOrNull()?.coerceIn(5, 500) ?: 50
    val sensor = SensorPresets.ALL[sensorIdx.coerceIn(0, SensorPresets.ALL.lastIndex)]
    val target = FovTargets.ALL[targetIdx.coerceIn(0, FovTargets.ALL.lastIndex)]

    val hFov = fovDegrees(focalMm.toDouble(), sensor.widthMm)
    val vFov = fovDegrees(focalMm.toDouble(), sensor.heightMm)
    val fr = framing(target.sizeArcmin, hFov)
    val fill = fr.fillPercent
    val ratio = focalRatio(focalMm.toDouble(), apertureMm.toDouble())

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
            Text(stringResource(R.string.a5fov_title), style = MaterialTheme.typography.headlineSmallEmphasized)
        }
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.a5fov_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Gap(8.dp)
                Text(
                    stringResource(R.string.a5fov_example),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Gap(16.dp)
            }
            item {
                Text(stringResource(R.string.a5fov_focal), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        label = { Text(stringResource(R.string.a5fov_focal)) },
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
                Text(stringResource(R.string.a5fov_aperture), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        label = { Text(stringResource(R.string.a5fov_aperture)) },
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
                Text(
                    if (ratio.isNaN()) "–" else String.format(Locale.US, "f/%.1f", ratio),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Gap(16.dp)
            }
            item {
                Text(stringResource(R.string.a5fov_sensor), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text(stringResource(R.string.a5fov_target), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    FovTargets.ALL.forEachIndexed { i, t ->
                        FilterChip(
                            selected = i == targetIdx,
                            onClick = { targetIdx = i },
                            label = { Text(stringResource(t.nameRes)) },
                            shape = RoundedCornerShape(50), modifier = Modifier.touchPhysics(),
                        )
                    }
                }
                Gap(16.dp)
            }
            item {
                FramePreview(sensor.aspect, fill)
                Gap(12.dp)
                Text(
                    String.format(Locale.US, "%.1f° × %.1f°", hFov, vFov),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        fill > 100 -> stringResource(R.string.a5fov_too_big)
                        fill >= 80 -> stringResource(R.string.a5fov_fill, fill.roundToInt())
                        else -> stringResource(R.string.a5fov_fits)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Gap(16.dp)
                FilledTonalButton(
                    onClick = { openAstroCalc(astroCalcTargetIdx(target)) },
                    modifier = Modifier.fillMaxWidth().height(56.dp).touchPhysics(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                    ),
                    border = glassBorderOr(null),
                ) {
                    Text(stringResource(R.string.a5calc_open_from_fov), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/**
 * FOV target → AstroCalc target: the Moon and the planets map directly,
 * galaxies/nebulae/clusters are deep sky. The Sun has no calculator
 * target (the calculator has no solar entry), so it keeps the default
 * (Milky Way, ordinal 0) instead of pretending to be another target.
 */
private fun astroCalcTargetIdx(target: FovTarget): Int = when (target.kind) {
    FovTarget.Kind.MOON -> AstroCalcTarget.MOON.ordinal
    FovTarget.Kind.PLANET -> AstroCalcTarget.PLANET.ordinal
    FovTarget.Kind.GALAXY, FovTarget.Kind.NEBULA, FovTarget.Kind.CLUSTER -> AstroCalcTarget.DEEP_SKY.ordinal
    FovTarget.Kind.SUN -> AstroCalcTarget.MILKY_WAY.ordinal
}

/**
 * The sensor frame as a dark rectangle (aspect from the sensor preset) with
 * the target drawn as a circle to scale: diameter = fill % of the frame width
 * (fill is measured against the horizontal field of view). A target that
 * overflows spills past the frame — the canvas is taller than the frame so
 * the overflow stays visible.
 */
@Composable
private fun FramePreview(aspect: Double, fillPercent: Double) {
    val cs = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxWidth().height(240.dp)) {
        val pad = 28.dp.toPx()
        val availW = size.width - pad * 2
        val availH = size.height - pad * 2
        // Largest rect of the sensor aspect that fits the canvas.
        val frameW = minOf(availW, availH * aspect.toFloat())
        val frameH = frameW / aspect.toFloat()
        val frameLeft = (size.width - frameW) / 2
        val frameTop = (size.height - frameH) / 2
        val center = Offset(size.width / 2, size.height / 2)
        drawRect(
            cs.surfaceContainerHighest,
            topLeft = Offset(frameLeft, frameTop),
            size = Size(frameW, frameH),
        )
        drawRect(
            cs.outline,
            topLeft = Offset(frameLeft, frameTop),
            size = Size(frameW, frameH),
            style = Stroke(2.dp.toPx()),
        )
        if (!fillPercent.isNaN()) {
            // Cap the drawn circle so a hugely overflowing target still reads
            // as "spilling out" instead of painting the whole canvas.
            val diameter = (fillPercent.toFloat() / 100f * frameW)
                .coerceAtLeast(4.dp.toPx())
                .coerceAtMost(maxOf(size.width, size.height) * 1.5f)
            drawCircle(cs.primary, diameter / 2, center)
            drawCircle(cs.onPrimary, (diameter / 2 * 0.55f).coerceAtLeast(0f), center)
        }
    }
}
