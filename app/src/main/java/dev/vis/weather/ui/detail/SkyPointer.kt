@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.SkyPointer
import dev.vis.weather.data.SkyPointerSensors
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.ui.components.SectionCard
import java.util.Locale
import kotlin.math.roundToInt

private fun Forecast.lonOr0() = if (longitude.isNaN()) 0.0 else longitude

/**
 * Live sky pointer: shows where the phone points (azimuth + altitude), what is
 * in that direction right now (planets, Moon, Milky Way core), and photo
 * guidance for the best target. Called from the Umbral tab.
 *
 * Without compass sensors the card still renders: it says the compass is not
 * available and still shows the best target, so the user can find it by the
 * given direction. Target positions are computed once per forecast (they move
 * slowly); only the cheap angular-separation check runs on every sensor tick.
 */
@Composable
fun SkyPointerCard(f: Forecast, fmt: Fmt) {
    val context = LocalContext.current
    val sensors = remember { SkyPointerSensors(context) }
    val available = remember { sensors.available }
    var pointing by remember { mutableStateOf<SkyPointer.DevicePointing?>(null) }

    DisposableEffect(sensors) {
        sensors.start { pointing = it }
        onDispose { sensors.stop() }
    }

    val now = f.current.time
    val lat = f.latitude
    val lon = f.lonOr0()
    val snapshot = remember(f) { SkyPointer.snapshot(now, fmt.localDate(now), lat, lon, f.zone) }
    val best = remember(snapshot) { SkyPointer.bestTarget(snapshot, now, lat, lon, f.zone) }
    val inDirection = pointing?.let { SkyPointer.targetsInDirection(snapshot, it) } ?: emptyList()

    SectionCard(stringResource(R.string.a3ptr_title), Icons.Rounded.Explore, MaterialShapes.Cookie6Sided) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            }
        }
    }
}

/** Sub-line for a target in the pointing direction: altitude + magnitude / phase. */
private fun targetSub(t: SkyPointer.SkyTarget): String {
    val alt = "${t.altitude.roundToInt()}°"
    return when (t.kind) {
        SkyPointer.Kind.PLANET -> "$alt · mag ${String.format(Locale.US, "%.1f", t.magnitude ?: Double.NaN)}"
        SkyPointer.Kind.MOON -> if (t.detail != null) "$alt · ${t.detail}" else alt
        SkyPointer.Kind.MILKY_WAY -> alt
    }
}
