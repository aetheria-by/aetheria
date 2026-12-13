package dev.aetheria.widget

import android.content.Context
import androidx.glance.appwidget.SizeMode
import dev.aetheria.R
import androidx.annotation.StringRes
import androidx.glance.appwidget.action.actionRunCallback
import android.os.Build
import androidx.glance.appwidget.action.actionStartActivity
import dev.aetheria.data.Day
import androidx.compose.runtime.Composable
import androidx.glance.appwidget.appWidgetBackground
import dev.aetheria.data.Forecast
import androidx.compose.runtime.CompositionLocalProvider
import androidx.glance.appwidget.cornerRadius
import androidx.compose.runtime.remember
import androidx.glance.appwidget.provideContent
import dev.aetheria.data.Prefs
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.glance.background
import dev.aetheria.data.Settings
import androidx.compose.ui.graphics.Color
import androidx.glance.currentState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.glance.layout.Alignment
import dev.aetheria.ui.Fmt
import androidx.compose.ui.unit.Dp
import androidx.glance.layout.Box
import dev.aetheria.ui.theme.DarkScheme
import androidx.compose.ui.unit.DpSize
import androidx.glance.layout.Column
import dev.aetheria.ui.theme.LightScheme
import androidx.compose.ui.unit.TextUnit
import androidx.glance.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.glance.layout.Row
import androidx.compose.ui.unit.sp
import androidx.glance.layout.Spacer
import androidx.datastore.preferences.core.Preferences
import androidx.glance.layout.fillMaxSize
import androidx.glance.ColorFilter
import androidx.glance.layout.height
import androidx.glance.GlanceId
import androidx.glance.layout.padding
import androidx.glance.GlanceModifier
import androidx.glance.layout.size
import androidx.glance.GlanceTheme
import androidx.glance.layout.width
import androidx.glance.Image
import androidx.glance.material3.ColorProviders
import androidx.glance.ImageProvider
import androidx.glance.text.FontWeight
import androidx.glance.LocalContext
import androidx.glance.text.Text
import androidx.glance.action.Action
import androidx.glance.text.TextAlign
import androidx.glance.action.clickable
import androidx.glance.text.TextStyle
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.unit.ColorProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import java.time.Instant
import java.time.LocalDate
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.color.ColorProvider as DayNight

/** Forecast data ready for drawing. */
class WData(
    val model: WidgetModel,
    /** The forecast this widget draws. */
    val f: Forecast,
    val busy: Boolean = false,
) {
    val nowSec = System.currentTimeMillis() / 1000
    val today: LocalDate = LocalDate.now(f.zone)
    val days: List<Day> = f.daily.filter { it.date >= today }
    val day: Day? = days.firstOrNull()

    val key get() = model.key
    val fmt: Fmt = model.fmt!!
    val stale get() = nowSec - f.fetchedAt / 1000 > 3 * 3600
    val updated get() = fmt.time(f.fetchedAt / 1000)
} // WData

/** Typical launcher sizes (about 90 × 111 dp per cell) for widget-picker previews. */
object PreviewSizes {
    val SMALL = DpSize(171.dp, 221.dp)
    val WIDE_3 = DpSize(359.dp, 332.dp)
    val WIDE = DpSize(359.dp, 221.dp)
} // PreviewSizes

/** Base for every widget: it loads the per-widget state and cache, themes it and handles empty states. */
abstract class WeatherWidget(private val previewSize: DpSize = PreviewSizes.SMALL) : GlanceAppWidget() {
    /** Previews use one representative size instead of the provider's minimum. */
    override val previewSizeMode: PreviewSizeMode get() = SizeMode.Responsive(setOf(previewSize))

    override val sizeMode: SizeMode = SizeMode.Exact

    /** False when a widget draws its own floating panes instead of one rounded card. */
    open val framed: Boolean = true

    /** Picker preview: fake data at one representative size. */
    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val model = WidgetPreview.model()
        provideContent {
            WidgetTheme(model.settings) { Body { Content(WData(model, model.forecast!!, false)) } }
        }
    } // providePreview

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // The fetch gate must look at this widget's own pinned place, not
        // the app selection: a widget pinned to a saved place with no
        // cache yet sat on "tap to load" whenever the selection did have
        // a cache, because the old check (pinned = null) saw that cache
        // and skipped the fetch.
        val pinnedKey = runCatching { getAppWidgetState(context, PreferencesGlanceStateDefinition, id) }
            .getOrNull()?.get(WidgetKeys.PLACE)
        refreshIfNoCache(context, pinnedKey)
        provideContent {
            val state = currentState<Preferences>()
            val pinned = state[WidgetKeys.PLACE]
            val stamp = state[WidgetKeys.STAMP] ?: 0L
            val model = remember(pinned, stamp) { WidgetRepo.model(context, pinned) }
            val busy = state[WidgetKeys.BUSY] == true
            WidgetTheme(model?.settings ?: Prefs(context).settings.value) {
                ContentFor(context, model, busy)
            }
        }
    } // provideGlance

    /** Kicks off a fetch when this widget's own place has no cached data yet. */
    private suspend fun refreshIfNoCache(context: Context, pinned: String?) {
        if (WidgetRepo.model(context, pinned)?.forecast == null) WidgetRefreshWorker.runNow(context)
    } // refreshIfNoCache

    @Composable
    private fun ContentFor(context: Context, model: WidgetModel?, busy: Boolean) {
        val forecast = model?.forecast
        when {
            model == null -> Empty(
                context.getString(R.string.w_pick_location),
                actionStartActivity(WidgetLinks.open(context, null)),
            )
            forecast == null -> Empty(
                context.getString(
                    if (busy) R.string.w_loading_place else R.string.w_tap_to_load_place,
                    model.place.name,
                ),
                actionRunCallback<RefreshAction>(),
                busy,
            )
            else -> Body { Content(WData(model, forecast, busy)) }
        }
    } // ContentFor

    @Composable
    protected fun Body(content: @Composable () -> Unit) {
        if (!framed) {
            Box(GlanceModifier.fillMaxSize().appWidgetBackground()) { content() }
            return
        }
        Frame(content = content)
    } // Body

    @Composable
    /** Draws this widget's content for [d]. */
    abstract fun Content(d: WData)
} // WeatherWidget

// ---- widget theme

/** Widget surfaces layered on GlanceTheme: the card and the tonal tiles nested in it. */
class WidgetPalette(val bg: ColorProvider, val tile: ColorProvider)

val LocalPalette = staticCompositionLocalOf<WidgetPalette> {
    WidgetPalette(
        bg = ColorProvider(R.color.widget_bg),
        tile = ColorProvider(R.color.widget_tile),
    )
} // LocalPalette

/** Wallpaper-following palette: resource colours resolve on the launcher, so they track wallpaper and dark mode live. */
private fun dynamicPalette(oled: Boolean) = WidgetPalette(
    ColorProvider(if (oled) R.color.widget_bg_oled else R.color.widget_bg),
    ColorProvider(if (oled) R.color.widget_tile_oled else R.color.widget_tile),
)

/** Fixed palette from the app's own light/dark schemes, for non-dynamic sources. */
private fun staticPalette(oled: Boolean) = WidgetPalette(
    DayNight(day = LightScheme.surfaceBright, night = if (oled) Color.Black else DarkScheme.surfaceContainer),
    DayNight(
        day = LightScheme.surfaceContainerHigh,
        night = if (oled) DarkScheme.surfaceContainerHigh else DarkScheme.surfaceContainerHighest,
    ),
)

@Composable fun WidgetTheme(settings: Settings, content: @Composable () -> Unit) {
    val oled = settings.oled
    // Widgets follow the wallpaper on Android 12+; older versions use the app's own schemes.
    val dynamic = Build.VERSION.SDK_INT >= 31
    val palette = remember(dynamic, oled) {
        if (dynamic) dynamicPalette(oled) else staticPalette(oled)
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        if (dynamic) {
            GlanceTheme(content = content)
        } else {
            GlanceTheme(colors = ColorProviders(light = LightScheme, dark = DarkScheme), content = content)
        }
    }
} // WidgetTheme

/** The widget card, rounded like the launcher's other widgets. */
@Composable
fun Frame(padding: Dp = 12.dp, content: @Composable () -> Unit) {
    val card = GlanceModifier.fillMaxSize()
        .appWidgetBackground()
        .background(LocalPalette.current.bg)
        .cornerRadius(android.R.dimen.system_app_widget_background_radius)
        .padding(padding)
    Box(card) { content() }
} // Frame

@Composable
internal fun Empty(text: String, action: Action, busy: Boolean = false) = Frame {
    Column(
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = GlanceModifier.fillMaxSize().clickable(action),
    ) {
        if (busy) {
            CircularProgressIndicator(GlanceModifier.size(24.dp), color = GlanceTheme.colors.primary)
        } else {
            Image(
                ImageProvider(R.drawable.ic_w_refresh), null,
                GlanceModifier.size(24.dp), colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Txt(text = text, size = 13.sp, color = GlanceTheme.colors.onSurfaceVariant, align = TextAlign.Center, maxLines = 2)
    }
} // Empty

// ---- text, numbers and icons

@Composable fun Txt(
    text: String, size: TextUnit = 13.sp,
    color: ColorProvider = GlanceTheme.colors.onSurface, weight: FontWeight = FontWeight.Normal,
    modifier: GlanceModifier = GlanceModifier, align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) = Text(
    text,
    modifier,
    TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = align),
    maxLines,
)

@Composable
fun dp2px(dp: Dp): Int {
    return (dp.value * LocalContext.current.resources.displayMetrics.density).toInt()
}

/** A string resource, resolved against the widget's Glance context. */
@Composable
fun wStr(@StringRes id: Int, vararg args: Any): String {
    return LocalContext.current.getString(id, *args)
}

/** A number in the app's chunky Google Sans Flex, drawn as a bitmap ([ChunkyText]) at the screen's density so it stays crisp. [size] is the font size; the image is cropped to the glyphs, so its height is about 0.75 × size. Shrinks to fit [maxWidth] when given. */
@Composable
fun Num(
    text: String, size: Dp, modifier: GlanceModifier = GlanceModifier,
    color: ColorProvider = GlanceTheme.colors.onSurface, maxWidth: Dp = 0.dp,
) {
    val density = LocalContext.current.resources.displayMetrics.density
    val context = LocalContext.current
    val opsz = when {
        size >= 40.dp -> 120
        else -> size.value.toInt().coerceIn(9, 120)
    }
    val glyphs = ChunkyText.render(context, text, size.value * density, maxWidth.value * density, opsz)
    val width = (glyphs.widthPx / density).dp
    val height = (glyphs.heightPx / density).dp
    Image(
        ImageProvider(glyphs.bitmap), text,
        modifier.width(width).height(height),
        contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(color),
    )
} // Num

/** A chunky value followed by a small unit ("12 km/h"). */
@Composable
fun NumUnit(
    value: String, unit: String,
    size: Dp, color: ColorProvider = GlanceTheme.colors.onSurface,
    maxWidth: Dp = 0.dp, unitSize: TextUnit = (size.value * 0.36f).coerceIn(11f, 18f).sp,
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Num(text = value, size = size, color = color, maxWidth = maxWidth)
        unit.takeIf { it.isNotEmpty() }?.let {
            Txt(
                text = it, size = unitSize, color = GlanceTheme.colors.onSurfaceVariant, weight = FontWeight.Medium,
                modifier = GlanceModifier.padding(start = (size.value * 0.08f).dp),
            )
        }
    } // unit row
} // NumUnit

/** A clock time as a chunky "6:41" with a small "AM" (12-hour clocks). */
@Composable
fun TimeNum(
    d: WData, epoch: Long, size: Dp,
    color: ColorProvider = GlanceTheme.colors.onSurface, maxWidth: Dp = 0.dp,
) {
    // Epoch 0 is the "no such event" sentinel (polar day/night
    // sunrise/sunset, no Milky Way window): show —, not the clock
    // time of 1970-01-01 in the place's zone.
    if (epoch <= 0L) {
        NumUnit("—", "", size, color, maxWidth)
        return
    }
    val shown = d.fmt.time(epoch)
    NumUnit(shown.substringBefore(' '), shown.substringAfter(' ', ""), size, color, maxWidth)
} // TimeNum

@Composable
fun Glyph(res: Int, size: Dp, tint: ColorProvider = GlanceTheme.colors.primary, desc: String? = null, modifier: GlanceModifier = GlanceModifier) {
    Image(ImageProvider(res), desc, modifier.size(size), colorFilter = ColorFilter.tint(tint))
}

/** A rounded Material icon tinted with a theme colour. */
@Composable
fun Sym(icon: ImageVector, size: Dp, tint: ColorProvider = GlanceTheme.colors.primary, desc: String? = null, modifier: GlanceModifier = GlanceModifier) {
    Image(ImageProvider(WidgetSymbols.mask(icon, dp2px(size))), desc, modifier.size(size), colorFilter = ColorFilter.tint(tint))
}

/** Two masks stacked: a tinted track under a tinted value layer. */
@Composable
fun Layered(back: android.graphics.Bitmap, front: android.graphics.Bitmap, modifier: GlanceModifier, backTint: ColorProvider, frontTint: ColorProvider) {
    Box(modifier) {
        maskImage(back, backTint)
        maskImage(front, frontTint)
    }
} // Layered

/** One full-size mask image, tinted. */
@Composable
private fun maskImage(bitmap: android.graphics.Bitmap, tint: ColorProvider) {
    Image(ImageProvider(bitmap), null, GlanceModifier.fillMaxSize(), ContentScale.FillBounds, ColorFilter.tint(tint))
}

// ---- tiles and labels

/** A tonal tile nested in the card (or any colour), with rounded corners. */
@Composable
fun Tile(
    modifier: GlanceModifier = GlanceModifier, color: ColorProvider = LocalPalette.current.tile,
    radius: Dp = 20.dp, padding: Dp = 10.dp,
    align: Alignment = Alignment.TopStart, content: @Composable () -> Unit,
) {
    Box(modifier.background(color).cornerRadius(radius).padding(padding), contentAlignment = align) { content() }
}

/** The coloured dot or icon that leads a [Pill], if any. */
@Composable
private fun PillLeading(dot: Long?, icon: ImageVector?, textColor: ColorProvider, height: Dp) {
    when {
        dot != null -> {
            Box(
                GlanceModifier.size(height * 0.34f)
                    .background(ColorProvider(Color(dot)))
                    .cornerRadius(height * 0.17f),
            ) {}
            Spacer(GlanceModifier.width(6.dp))
        }
        icon != null -> {
            Sym(icon, height * 0.6f, textColor)
            Spacer(GlanceModifier.width(4.dp))
        }
    }
} // PillLeading

/** Small rounded label: a level ("Moderate"), a date, a condition — with an optional coloured dot or icon in front. */
@Composable
fun Pill(
    text: String, color: ColorProvider = GlanceTheme.colors.secondaryContainer,
    textColor: ColorProvider = GlanceTheme.colors.onSecondaryContainer, dot: Long? = null,
    icon: ImageVector? = null, size: TextUnit = 12.sp,
    height: Dp = 24.dp, modifier: GlanceModifier = GlanceModifier,
) {
    val tile = modifier.height(height).background(color).cornerRadius(height / 2).padding(horizontal = height * 0.42f)
    Box(tile, contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PillLeading(dot, icon, textColor, height)
            Txt(text = text, size = size, color = textColor, weight = FontWeight.Medium)
        }
    }
} // Pill

/** Pin and place name in the accent colour; tapping pins the widget to the next saved location. */
@Composable
fun PlaceLabel(
    d: WData, size: TextUnit = 14.sp,
    modifier: GlanceModifier = GlanceModifier, color: ColorProvider = GlanceTheme.colors.primary,
) {
    Row(modifier.clickable(actionRunCallback<NextPlaceAction>()), verticalAlignment = Alignment.CenterVertically) {
        val iconSize = (size.value + 3).dp
        if (d.busy) {
            CircularProgressIndicator(GlanceModifier.size(iconSize - 2.dp), color = color)
        } else {
            Glyph(
                if (d.model.isCurrent) R.drawable.ic_w_near_me else R.drawable.ic_w_place,
                iconSize, color, wStr(R.string.w_switch_location),
            )
        }
        Spacer(GlanceModifier.width(4.dp))
        Txt(d.model.place.name, size, color, FontWeight.Medium)
        StaleNote(d, size)
    }
} // PlaceLabel

/** Data older than 3 h: say when it's from rather than pretending it's current. */
@Composable
private fun StaleNote(d: WData, size: TextUnit) {
    if (!d.stale) return
    Spacer(GlanceModifier.width(6.dp))
    // A bare time ("14:32") reads as today; data that is days old needs
    // its date too, or the note understates how stale it is.
    val fetchedDate = Instant.ofEpochSecond(d.f.fetchedAt / 1000).atZone(d.f.zone).toLocalDate()
    val whenText = if (fetchedDate == d.today) d.updated
    else "${d.fmt.shortDate(fetchedDate)} ${d.updated}"
    Txt(whenText, (size.value - 2).sp, GlanceTheme.colors.error)
} // StaleNote

@Composable
fun openApp(d: WData, metric: String? = null, day: Int = -1): Action {
    return actionStartActivity(WidgetLinks.open(LocalContext.current, d.key, metric, day))
}

// ---- fillers

/** Fills the rest of a Row or Column. */
@Composable
fun androidx.glance.layout.RowScope.Fill() {
    Spacer(GlanceModifier.defaultWeight())
} // RowScope.Fill

@Composable
fun androidx.glance.layout.ColumnScope.Fill() {
    Spacer(GlanceModifier.defaultWeight())
}
