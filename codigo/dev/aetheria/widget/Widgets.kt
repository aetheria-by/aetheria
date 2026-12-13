package dev.aetheria.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dev.aetheria.R
import androidx.compose.material.icons.Icons
import androidx.glance.layout.Alignment
import dev.aetheria.data.Astro
import dev.aetheria.data.WeatherInfo
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.glance.layout.Box
import dev.aetheria.ui.components.Metric
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.glance.layout.Column
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.glance.layout.Row
import androidx.compose.runtime.Composable
import androidx.glance.layout.Spacer
import androidx.compose.ui.unit.dp
import androidx.glance.layout.fillMaxHeight
import androidx.compose.ui.unit.min
import androidx.glance.layout.fillMaxSize
import androidx.compose.ui.unit.sp
import androidx.glance.layout.fillMaxWidth
import androidx.glance.GlanceModifier
import androidx.glance.layout.height
import androidx.glance.GlanceTheme
import androidx.glance.layout.padding
import androidx.glance.Image
import androidx.glance.layout.size
import androidx.glance.ImageProvider
import androidx.glance.layout.width
import androidx.glance.LocalContext
import androidx.glance.text.FontWeight
import androidx.glance.LocalSize
import androidx.glance.text.TextAlign
import androidx.glance.action.clickable
import kotlin.math.roundToInt
import androidx.glance.appwidget.GlanceAppWidget

// Sun & moon: the astronomy widget that pairs the daylight arc (sunrise /
// sunset) with the moon phase. The other astronomy widgets live in
// AstroWidgets.kt; the weather widgets that used to live here are gone.

// ---- Sun & moon widget

class SunMoonWidget : WeatherWidget(PreviewSizes.WIDE) {
    @Composable override fun Content(d: WData) {
        SunMoonContent(d)
    }
} // SunMoonWidget

@Composable
private fun SunMoonContent(d: WData) {
    val size = LocalSize.current
    val day = d.day
    val showMoon = size.width >= 250.dp || day == null
    val sunWidth = if (showMoon) size.width - 160.dp else size.width - 24.dp
    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
            if (day != null) {
                SunTile(d, GlanceModifier.defaultWeight().fillMaxHeight(), sunWidth)
            }
            if (showMoon) {
                if (day != null) Spacer(GlanceModifier.width(6.dp))
                val moonModifier = if (day == null) {
                    GlanceModifier.defaultWeight().fillMaxHeight()
                } else {
                    GlanceModifier.width(128.dp).fillMaxHeight()
                }
                MoonTile(d, moonModifier)
            }
        }
        if (size.height >= 150.dp) {
            Spacer(GlanceModifier.height(8.dp))
            PlaceLabel(d, 13.sp, GlanceModifier.padding(start = 4.dp))
        }
    }
} // SunMoonContent

@Composable
private fun SunTile(d: WData, modifier: GlanceModifier, width: androidx.compose.ui.unit.Dp) {
    val day = d.day ?: return
    val size = LocalSize.current
    Tile(modifier.clickable(openApp(d, Metric.SUN.name)), radius = 22.dp, padding = 12.dp) {
        Column(GlanceModifier.fillMaxSize()) {
            val now = d.nowSec
            // Polar day (midnight sun): the forecast Day has no rise/set
            // (both 0L), so the arc below would sit empty all day — but
            // the sun never sets, so the dot follows its real elevation
            // instead (see WidgetArt.polarDayArcProgress). Polar night
            // keeps -1f: the sun really is down all day.
            val sun = Astro.sunDay(d.today, d.f.latitude, d.f.longitude, d.f.zone)
            val progress = when {
                sun.polarDay -> WidgetArt.polarDayArcProgress(now, sun.solarNoon)
                day.sunrise <= 0L || day.sunset <= 0L || now < day.sunrise || now > day.sunset -> -1f
                else -> (now - day.sunrise).toFloat() / (day.sunset - day.sunrise).coerceAtLeast(1)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Sym(Icons.Rounded.WbTwilight, 16.dp)
                Spacer(GlanceModifier.width(6.dp))
                Txt(
                    wStr(R.string.w_sun_of_daylight, d.fmt.duration(day.daylight)),
                    12.sp, GlanceTheme.colors.onSurfaceVariant, FontWeight.Medium,
                )
            }
            if (size.height >= 130.dp) {
                val arcHeight = min((width - 24.dp) / 2, size.height - 130.dp).coerceAtLeast(24.dp)
                val (track, travelled) = WidgetArt.sunArc(
                    progress,
                    dp2px(arcHeight * 2).coerceAtMost(700),
                    dp2px(arcHeight).coerceAtMost(350),
                )
                Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Layered(
                        track, travelled,
                        GlanceModifier.width(arcHeight * 2).height(arcHeight),
                        GlanceTheme.colors.outline, GlanceTheme.colors.tertiary,
                    )
                }
            } else {
                Fill()
            }
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val numSize = if (size.height >= 150.dp) 24.dp else 20.dp
                Sym(Icons.Rounded.ArrowUpward, 16.dp)
                TimeNum(d, day.sunrise, numSize, maxWidth = width / 2 - 40.dp)
                Fill()
                Sym(Icons.Rounded.ArrowDownward, 16.dp)
                TimeNum(d, day.sunset, numSize, maxWidth = width / 2 - 40.dp)
            }
        }
    } // tile
} // SunTile

@Composable
private fun MoonTile(d: WData, modifier: GlanceModifier) {
    val moon = WeatherInfo.moon()
    val size = LocalSize.current
    Tile(modifier.clickable(openApp(d, Metric.MOON.name)), radius = 22.dp, padding = 10.dp, align = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
            val disc = min(size.height * 0.3f, 56.dp).coerceAtLeast(32.dp)
            Image(
                ImageProvider(WidgetArt.moonPhase(moon.phase, d.f.latitude < 0, dp2px(disc))),
                moon.name,
                GlanceModifier.size(disc),
            )
            Spacer(GlanceModifier.height(6.dp))
            Txt(moon.name, 12.sp, weight = FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
            val daysToFull = moon.daysToFull.roundToInt()
            val illumination = (moon.illumination * 100).roundToInt()
            val caption = if (daysToFull == 0 || daysToFull >= 29) {
                wStr(R.string.w_moon_full_tonight, illumination)
            } else {
                LocalContext.current.resources.getQuantityString(
                    R.plurals.w_moon_full_in, daysToFull, illumination, daysToFull,
                )
            }
            Txt(caption, 11.sp, GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center)
        }
    }
} // MoonTile

// ---- widget receivers

abstract class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(ctx: Context) {
        super.onEnabled(ctx)
        WidgetRefreshWorker.schedule(ctx)
        WidgetRefreshWorker.runNow(ctx)
    }

    override fun onDisabled(ctx: Context) {
        super.onDisabled(ctx)
        // Último widget DESTE tipo removido. Só cancela o worker quando
        // não resta nenhum widget nosso de tipo nenhum — antes o
        // periódico corria para sempre, mesmo sem widgets.
        val manager = android.appwidget.AppWidgetManager.getInstance(ctx)
        val anyLeft = widgetReceivers.any { receiver ->
            manager.getAppWidgetIds(android.content.ComponentName(ctx, receiver.java)).isNotEmpty()
        }
        if (!anyLeft) WidgetRefreshWorker.cancel(ctx)
    }
} // WeatherWidgetReceiver

class SunMoonWidgetReceiver : WeatherWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SunMoonWidget()
}

/** Every widget receiver, for the Android 15+ picker previews published by MainActivity. */
val widgetReceivers = listOf(
    StargazingWidgetReceiver::class, MoonWidgetReceiver::class, MilkyWayWidgetReceiver::class,
    SunArcWidgetReceiver::class, PlanetsWidgetReceiver::class, IssWidgetReceiver::class,
    SunMoonWidgetReceiver::class,
)
