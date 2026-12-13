package dev.aetheria.widget

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.Astro
import dev.aetheria.data.Insights
import dev.aetheria.data.Planets
import dev.aetheria.data.Prefs
import dev.aetheria.data.Satellites
import dev.aetheria.data.WeatherInfo
import dev.aetheria.ui.components.Metric
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * Astronomical home screen widgets. They reuse the same data the Umbral / Céu screens
 * already compute on-device (no new data sources): [Insights] for stargazing and the
 * Milky Way, [Astro] for the moon and the sun arc, [Planets] for the naked-eye planets
 * and [Satellites] for visible ISS / Tiangong / Hubble passes.
 */

/**
 * Next visible satellite passes for the ISS widget, loaded in
 * [IssWidget.provideGlance], tied to the place they were computed
 * for: the load can take up to 45 s, and the place can change under
 * it (place tap / app selection) — without the tie, the composition
 * drew the old place's passes under the new place's label.
 */
class IssPasses(val placeKey: String?, val result: Satellites.Result?)

val LocalIssPasses = staticCompositionLocalOf<IssPasses?> { null }

/** Rating dot for the stargazing score: same greens / amber / red as the AQI bands. */
private fun starColor(level: Int): Long = when (level) {
    0 -> 0xFF4CAF50
    1 -> 0xFF8BC34A
    2 -> 0xFFFFC107
    else -> 0xFFF44336
}

private fun formatKm(km: Double): String =
    String.format(java.util.Locale.getDefault(), "%,.0f", km)

// ---- Stargazing: score %, rating, best hour, cloud and moonlight

class StargazingWidget : WeatherWidget(PreviewSizes.WIDE) {
    @Composable
    override fun Content(d: WData) {
        val size = LocalSize.current
        val sg = Insights.stargazing(d.f)
        Column(GlanceModifier.fillMaxSize().clickable(openApp(d, Metric.SKY.name))) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PlaceLabel(d)
                Fill()
                if (sg != null) Pill(sg.rating, dot = starColor(sg.level), height = 26.dp)
            }
            if (sg == null) {
                Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Txt(wStr(R.string.a4wid_no_astro), 13.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center, maxLines = 2)
                }
                return@Column
            }
            Spacer(GlanceModifier.height(8.dp))
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Num("${sg.score}%", min(size.height * 0.34f, 56.dp), maxWidth = size.width * 0.42f)
                Spacer(GlanceModifier.width(12.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Txt(sg.sentence, 13.sp, weight = FontWeight.Bold, maxLines = 2)
                    if (size.height >= 150.dp) {
                        Spacer(GlanceModifier.height(2.dp))
                        Txt(
                            wStr(R.string.a4wid_dark, d.fmt.hour(sg.darkStart), d.fmt.hour(sg.darkEnd)),
                            12.sp, GlanceTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }
            Fill()
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (sg.best != 0L) {
                    Pill(wStr(R.string.a4wid_best, d.fmt.hour(sg.best)), height = 26.dp)
                    Spacer(GlanceModifier.width(6.dp))
                }
                if (size.width >= 250.dp) {
                    Pill(wStr(R.string.a4wid_cloud, d.fmt.pct(sg.cloud)), height = 26.dp)
                    if (size.width >= 330.dp) {
                        Spacer(GlanceModifier.width(6.dp))
                        Pill(wStr(R.string.a4wid_moonlight, d.fmt.pct(sg.moonIllumination * 100)), height = 26.dp)
                    }
                }
            }
        }
    }
}

// ---- Moon: phase disc, illumination, days to full, altitude and distance

class MoonWidget : WeatherWidget() {
    @Composable
    override fun Content(d: WData) {
        val size = LocalSize.current
        val m = Astro.moonState(d.nowSec, d.f.latitude, d.f.longitude)
        val info = WeatherInfo.moon(d.nowSec)
        val illum = (m.illumination * 100).roundToInt()
        Column(
            GlanceModifier.fillMaxSize().clickable(openApp(d, Metric.MOON.name)),
            horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically,
        ) {
            val s = min(size.height * 0.26f, 56.dp).coerceAtLeast(28.dp)
            Image(
                ImageProvider(WidgetArt.moonPhase(m.phase, d.f.latitude < 0, dp2px(s))), m.name,
                GlanceModifier.size(s),
            )
            Spacer(GlanceModifier.height(6.dp))
            Txt(m.name, 13.sp, weight = FontWeight.Bold, align = TextAlign.Center, maxLines = 1)
            Num("$illum%", min(size.height * 0.28f, 48.dp), maxWidth = size.width - 24.dp)
            val full = info.daysToFull.roundToInt()
            Txt(
                if (full == 0 || full >= 29) wStr(R.string.w_moon_full_tonight, illum)
                else LocalContext.current.resources.getQuantityString(R.plurals.w_moon_full_in, full, illum, full),
                11.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center,
            )
            if (size.height >= 190.dp) {
                Spacer(GlanceModifier.height(4.dp))
                Txt(
                    if (m.altitude > 0) wStr(R.string.a4wid_moon_up, m.altitude.roundToInt(), WeatherInfo.compass(m.azimuth))
                    else wStr(R.string.a4wid_moon_below),
                    11.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center,
                )
                Spacer(GlanceModifier.height(2.dp))
                Txt(
                    wStr(R.string.a4wid_moon_distance, formatKm(m.distanceKm)),
                    11.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center,
                )
            }
            if (size.height >= 150.dp) {
                Spacer(GlanceModifier.height(6.dp))
                PlaceLabel(d, 12.sp)
            }
        }
    }
}

// ---- Milky Way: tonight's window, or the next night with one

class MilkyWayWidget : WeatherWidget(PreviewSizes.WIDE) {
    @Composable
    override fun Content(d: WData) {
        val size = LocalSize.current
        val mw = Insights.milkyWay(d.f)
        Column(GlanceModifier.fillMaxSize().clickable(openApp(d, Metric.SKY.name))) {
            PlaceLabel(d, modifier = GlanceModifier.padding(start = 4.dp))
            Spacer(GlanceModifier.height(8.dp))
            if (mw != null) {
                Txt(wStr(R.string.a4wid_tonight), 12.sp, GlanceTheme.colors.onSurfaceVariant, FontWeight.Medium)
                Spacer(GlanceModifier.height(4.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TimeNum(d, mw.window.start, min(size.height * 0.2f, 34.dp), maxWidth = size.width * 0.4f)
                    Txt("–", 20.sp, GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.padding(horizontal = 6.dp))
                    TimeNum(d, mw.window.end, min(size.height * 0.2f, 34.dp), maxWidth = size.width * 0.4f)
                }
                Spacer(GlanceModifier.height(6.dp))
                if (mw.window.best != 0L) {
                    Txt(
                        wStr(R.string.a4wid_mw_best, d.fmt.hour(mw.window.best), mw.window.bestAltitude.roundToInt()),
                        13.sp, weight = FontWeight.Medium,
                    )
                    Spacer(GlanceModifier.height(2.dp))
                }
                Txt(mw.sentence, 12.sp, GlanceTheme.colors.onSurfaceVariant, maxLines = 2)
            } else {
                val next = Insights.milkyWayNext(d.f, 90)
                if (next != null) {
                    Txt(wStr(R.string.a4wid_mw_none_tonight), 14.sp, weight = FontWeight.Bold, maxLines = 2)
                    Spacer(GlanceModifier.height(6.dp))
                    Txt(
                        wStr(
                            R.string.a4wid_mw_next, d.fmt.shortDate(next.first),
                            d.fmt.hour(next.second.start), d.fmt.hour(next.second.end),
                        ),
                        13.sp, GlanceTheme.colors.onSurfaceVariant, maxLines = 2,
                    )
                } else {
                    Txt(wStr(R.string.a4wid_mw_none), 14.sp, weight = FontWeight.Bold, maxLines = 2)
                }
            }
        }
    }
}

// ---- Sun arc: first light, sunrise, sunset, last light

class SunArcWidget : WeatherWidget(PreviewSizes.WIDE) {
    @Composable
    override fun Content(d: WData) {
        val size = LocalSize.current
        if (d.f.latitude.isNaN()) {
            Column(GlanceModifier.fillMaxSize().clickable(openApp(d, Metric.SUN.name))) {
                PlaceLabel(d, modifier = GlanceModifier.padding(start = 4.dp))
                Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Txt(wStr(R.string.a4wid_no_astro), 13.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center, maxLines = 2)
                }
            }
            return
        }
        val sun = Astro.sunDay(d.today, d.f.latitude, d.f.longitude, d.f.zone)
        val day = d.day
        val now = d.nowSec
        // Polar day (midnight sun): rise/set are 0L, so the arc below
        // would sit empty all day — but the sun never sets, so the dot
        // follows its real elevation instead (see
        // WidgetArt.polarDayArcProgress). Polar night keeps -1f: the sun
        // really is down all day.
        val progress = when {
            sun.polarDay -> WidgetArt.polarDayArcProgress(now, sun.solarNoon)
            sun.sunrise == 0L || sun.sunset == 0L || now < sun.sunrise || now > sun.sunset -> -1f
            else -> (now - sun.sunrise).toFloat() / (sun.sunset - sun.sunrise).coerceAtLeast(1)
        }
        Column(GlanceModifier.fillMaxSize().clickable(openApp(d, Metric.SUN.name))) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PlaceLabel(d)
                Fill()
                if (day != null) Txt(
                    wStr(R.string.w_sun_of_daylight, d.fmt.duration(day.daylight)),
                    12.sp, GlanceTheme.colors.onSurfaceVariant, FontWeight.Medium,
                )
            }
            if (size.height >= 130.dp) {
                val arcH = min((size.width - 24.dp) / 2, size.height - 150.dp).coerceAtLeast(24.dp)
                val (track, fill) = WidgetArt.sunArc(progress, dp2px(arcH * 2).coerceAtMost(700), dp2px(arcH).coerceAtMost(350))
                Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Layered(track, fill, GlanceModifier.width(arcH * 2).height(arcH), GlanceTheme.colors.outline, GlanceTheme.colors.tertiary)
                }
            } else {
                Fill()
            }
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val num = if (size.height >= 150.dp) 24.dp else 20.dp
                Sym(Icons.Rounded.ArrowUpward, 16.dp)
                TimeNum(d, sun.sunrise, num, maxWidth = size.width / 2 - 40.dp)
                Fill()
                Sym(Icons.Rounded.ArrowDownward, 16.dp)
                TimeNum(d, sun.sunset, num, maxWidth = size.width / 2 - 40.dp)
            }
            if (size.height >= 170.dp) {
                Spacer(GlanceModifier.height(4.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // First/last light are epoch 0 when the sun never
                    // crosses −6° (polar day/night): —, not 1970.
                    Txt(wStr(R.string.a4wid_sun_first_light, if (sun.firstLight > 0) d.fmt.time(sun.firstLight) else "—"), 11.sp, GlanceTheme.colors.onSurfaceVariant)
                    Fill()
                    Txt(wStr(R.string.a4wid_sun_last_light, if (sun.lastLight > 0) d.fmt.time(sun.lastLight) else "—"), 11.sp, GlanceTheme.colors.onSurfaceVariant)
                }
            }
        }
    }
}

// ---- Planets: the five naked-eye planets, altitude and magnitude when up

class PlanetsWidget : WeatherWidget(PreviewSizes.WIDE_3) {
    @Composable
    override fun Content(d: WData) {
        val size = LocalSize.current
        val states = Planets.states(d.nowSec, d.today, d.f.latitude, d.f.longitude, d.f.zone)
        Column(GlanceModifier.fillMaxSize().clickable(openApp(d, Metric.SKY.name))) {
            PlaceLabel(d, modifier = GlanceModifier.padding(start = 4.dp, bottom = 8.dp))
            if (states.isEmpty()) {
                Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Txt(wStr(R.string.a4wid_no_astro), 13.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center, maxLines = 2)
                }
                return@Column
            }
            states.forEach { st ->
                Row(
                    GlanceModifier.fillMaxWidth().padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Txt(L.s(st.planet.nameRes), 14.sp, weight = FontWeight.Bold, modifier = GlanceModifier.width(96.dp))
                    Fill()
                    when {
                        st.altitude > 0 -> {
                            Txt("${st.altitude.roundToInt()}° ${WeatherInfo.compass(st.azimuth)}", 13.sp, weight = FontWeight.Medium)
                            Spacer(GlanceModifier.width(8.dp))
                            Txt(
                                wStr(R.string.a4wid_mag, String.format(java.util.Locale.getDefault(), "%.1f", st.magnitude)),
                                12.sp, GlanceTheme.colors.onSurfaceVariant,
                            )
                        }
                        st.rise != 0L -> Txt(wStr(R.string.a4wid_planet_rises, d.fmt.hour(st.rise)), 12.sp, GlanceTheme.colors.onSurfaceVariant)
                        else -> Txt(wStr(R.string.dt_planet_below), 12.sp, GlanceTheme.colors.onSurfaceVariant)
                    }
                }
            }
            if (size.height >= 250.dp) {
                Fill()
                Txt(wStr(R.string.dt_planet_note), 11.sp, GlanceTheme.colors.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}

// ---- ISS & satellites: next visible pass
//
// The passes need the TLEs (cached 24 h, fetched on first use) and an SGP4 scan, so they
// are loaded in provideGlance — the same suspend context the forecast fetch already uses —
// and handed to the composition through [LocalIssPasses]. The fetch is bounded: each TLE
// request already times out on its own, and the whole load gives up after 45 s so a
// stalled connection can never block a widget update.

class IssWidget : WeatherWidget(PreviewSizes.WIDE) {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val st0 = runCatching { getAppWidgetState(context, PreferencesGlanceStateDefinition, id) }.getOrNull()
        val model0 = WidgetRepo.model(context, st0?.get(WidgetKeys.PLACE))
        // Same wrong-key gate as the base widget had: the fetch must be
        // judged on this widget's own pinned place, not the app selection.
        if (model0?.forecast == null) WidgetRefreshWorker.runNow(context)
        val nowSec = System.currentTimeMillis() / 1000
        val passes = IssPasses(
            model0?.place?.key,
            model0?.forecast?.let { f ->
                withTimeoutOrNull(45_000) {
                    runCatching { Satellites.loadPasses(context, f.latitude, f.longitude, nowSec, 48) }.getOrNull()
                }
            },
        )
        provideContent {
            val st = currentState<Preferences>()
            val pinned = st[WidgetKeys.PLACE]
            val stamp = st[WidgetKeys.STAMP] ?: 0L
            val model = remember(pinned, stamp) { WidgetRepo.model(context, pinned) }
            val busy = st[WidgetKeys.BUSY] == true
            WidgetTheme(model?.settings ?: Prefs(context).settings.value) {
                val f = model?.forecast
                CompositionLocalProvider(LocalIssPasses provides passes) {
                    when {
                        model == null -> Empty(context.getString(R.string.w_pick_location), actionStartActivity(WidgetLinks.open(context, null)))
                        f == null -> Empty(context.getString(if (busy) R.string.w_loading_place else R.string.w_tap_to_load_place, model.place.name), actionRunCallback<RefreshAction>(), busy)
                        else -> Body { Content(WData(model, f, busy)) }
                    }
                }
            }
        }
    }

    @Composable
    override fun Content(d: WData) {
        val size = LocalSize.current
        val holder = LocalIssPasses.current
        // Passagens de outro lugar (o lugar mudou durante o cálculo):
        // não mostrar sob este rótulo. A atualização que mudou o lugar
        // já disparou o seu provideGlance; até lá, "a carregar".
        val wrongPlace = holder?.placeKey != null && holder.placeKey != d.model.place.key
        val result = if (wrongPlace) null else holder?.result
        // The header warning speaks only about the passes on screen, so it
        // follows the displayed passes' own satellites — not the aggregate
        // Result.offline / Result.stale, which also cover satellites whose
        // passes are not shown: a missing Tiangong TLE must not label fresh
        // ISS passes "offline", and a stale Hubble TLE must not flag fresh
        // ISS passes as stale. A shown pass can never be "offline" (a
        // satellite with no TLE contributes no passes), so staleness of a
        // displayed pass is the only warning that can truthfully apply here.
        // The second pass is only shown on tall widgets, same condition as
        // the body below.
        val nextShown = result?.passes?.minByOrNull { it.start }
        val secondShown = if (nextShown != null && size.height >= 170.dp) {
            result?.passes?.filter { it !== nextShown }?.minByOrNull { it.start }
        } else null
        val shownStale = nextShown != null && result != null &&
            (result.isStale(nextShown.satellite) || (secondShown != null && result.isStale(secondShown.satellite)))
        Column(GlanceModifier.fillMaxSize().clickable(openApp(d, Metric.SKY.name))) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PlaceLabel(d)
                Fill()
                // Warn only when a pass on screen was computed from a stale
                // TLE (see shownStale above): the times shown may be off.
                if (shownStale) Txt(wStr(R.string.a3feat_sat_stale), 11.sp, GlanceTheme.colors.onSurfaceVariant)
            }
            Spacer(GlanceModifier.height(8.dp))
            when {
                // provideGlance is suspend, so by render time the pass load
                // is finished, not in progress: a null result means the
                // load failed or timed out, and "Loading passes…" would sit
                // there until the next 30 min refresh. Say so instead, and
                // the next refresh (or a tap, via RefreshAction) retries.
                // Exceção: wrongPlace — aí há mesmo um cálculo novo a
                // caminho (o update que mudou o lugar), por isso loading.
                result == null -> Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Txt(wStr(if (wrongPlace) R.string.a3feat_sat_loading else R.string.a3feat_sat_offline_note), 13.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center, maxLines = 2)
                }
                result.passes.isEmpty() -> Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Txt(
                        // Only when every satellite lacks a TLE is "no saved
                        // orbital data" true — the aggregate Result.offline
                        // is set when any one is missing, which would blame
                        // a present, fresh TLE for the absence of a visible
                        // pass. Same rule as the app's satellite card.
                        wStr(if (Satellites.Tracked.entries.all { result.isOffline(it) }) R.string.a3feat_sat_offline_note else R.string.a3feat_sat_no_pass),
                        13.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center, maxLines = 2,
                    )
                }
                else -> {
                    val next = result.passes.minByOrNull { it.start }!!
                    val date = d.fmt.localDate(next.start)
                    Txt(next.satellite.displayName, 16.sp, weight = FontWeight.Bold)
                    Spacer(GlanceModifier.height(2.dp))
                    Txt(
                        if (date == d.today) d.fmt.time(next.start)
                        else "${d.fmt.shortDate(date)} · ${d.fmt.time(next.start)}",
                        13.sp, GlanceTheme.colors.onSurfaceVariant,
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Txt(
                        wStr(
                            R.string.a3feat_sat_pass, next.maxElevation.roundToInt(),
                            WeatherInfo.compass(next.maxAzimuth), next.durationMin.roundToInt(),
                        ),
                        13.sp, weight = FontWeight.Medium,
                    )
                    val second = result.passes.filter { it !== next }.minByOrNull { it.start }
                    if (second != null && size.height >= 170.dp) {
                        Spacer(GlanceModifier.height(10.dp))
                        val date2 = d.fmt.localDate(second.start)
                        Txt(second.satellite.displayName, 13.sp, weight = FontWeight.Bold)
                        Txt(
                            if (date2 == d.today) d.fmt.time(second.start)
                            else "${d.fmt.shortDate(date2)} · ${d.fmt.time(second.start)}",
                            12.sp, GlanceTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ---- receivers

class StargazingWidgetReceiver : WeatherWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = StargazingWidget() }
class MoonWidgetReceiver : WeatherWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = MoonWidget() }
class MilkyWayWidgetReceiver : WeatherWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = MilkyWayWidget() }
class SunArcWidgetReceiver : WeatherWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = SunArcWidget() }
class PlanetsWidgetReceiver : WeatherWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = PlanetsWidget() }
class IssWidgetReceiver : WeatherWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = IssWidget() }
