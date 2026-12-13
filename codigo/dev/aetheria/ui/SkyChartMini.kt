package dev.aetheria.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.aetheria.data.Forecast
import dev.aetheria.ui.components.frostedApplied
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Live miniature of the sky chart for the home screen: the same 3D sphere
 * projection, thin lines and labels, updating live (same 60 s ticker).
 * NON-interactive: no gestures, no tap handling — the parent wraps it in
 * the tappable card ("Toca para abrir em tela cheia"). A wider field of
 * view (110°) shows more sky in the small card; the centre is the zenith.
 * The Milky Way band is drawn here too, like in the full chart.
 */
@Composable
fun SkyChartMini(forecast: Forecast, modifier: Modifier = Modifier, active: Boolean = true) {
    val lat = forecast.latitude
    val lon = if (forecast.longitude.isNaN()) 0.0 else forecast.longitude
    val zone = forecast.zone
    // Initialised from the device clock, not the model time (which can
    // be up to an hour stale): the first minute used to show the sky
    // as of the forecast hour.
    var liveNow by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    // Hidden tab: no ticker, no model rebuild every minute. On return
    // the clock refreshes at once, so the mini chart is never stale.
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        liveNow = System.currentTimeMillis() / 1000
        while (true) {
            delay(60_000)
            liveNow = System.currentTimeMillis() / 1000
        }
    }
    val t = liveNow
    val date = remember(t, zone) { Instant.ofEpochSecond(t).atZone(zone).toLocalDate() }
    val (issFix, satFixes) = rememberSatelliteFixes(t)
    // Built off the main thread, like the AR model: buildChartModel
    // runs buildCelestialData (whole catalogue, planet rise/set,
    // comet scans) and used to run in composition every minute and
    // on every satellite-fix change — a visible hitch on the home
    // screen. produceState keeps the previous model on screen while
    // the new one builds (positions a minute old, never a blank
    // card); only the very first build shows the empty card.
    val model by produceState<ChartModel?>(
        initialValue = null,
        t, date, lat, lon, zone, issFix, satFixes,
    ) {
        value = withContext(Dispatchers.Default) {
            buildChartModel(t, date, lat, lon, zone, norm360(gmstDeg(t) + lon), lat, 110.0, issFix, satFixes)
        }
    }
    BoxWithConstraints(modifier) {
        val current = model
        if (current != null) {
            // Frosted (13.8.114): in FROSTED mode the canvas paints no
            // opaque background, so the frosted card (blurred sky + milky
            // tint) shows through instead of pure white.
            SkyChartCanvas(
                model = current,
                interactive = false,
                transparentBackground = frostedApplied(),
            )
        }
    }
}
