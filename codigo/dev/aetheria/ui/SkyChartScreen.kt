package dev.aetheria.ui
import dev.aetheria.ui.effects.SkyAnimationState
import dev.aetheria.ui.effects.rememberSkyAnimations
import dev.aetheria.ui.effects.touchPhysics
import dev.aetheria.data.readBytesBounded
import dev.aetheria.data.readTextBounded
import dev.aetheria.data.safeString
import dev.aetheria.data.safeLong

import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import dev.aetheria.BuildConfig
import dev.aetheria.L
import dev.aetheria.R
import dev.aetheria.data.Astro
import dev.aetheria.data.Comets
import dev.aetheria.data.DeepSky
import dev.aetheria.data.EARTH_COAST_RINGS
import dev.aetheria.data.Forecast
import dev.aetheria.data.Insights
import dev.aetheria.data.IssLive
import dev.aetheria.data.MajorMoon
import dev.aetheria.data.MessierCatalog
import dev.aetheria.data.MeteorShowers
import dev.aetheria.data.Planet
import dev.aetheria.data.PlanetAppearance
import dev.aetheria.data.PlanetMoons
import dev.aetheria.data.Planets
import dev.aetheria.data.PlanetState
import dev.aetheria.data.Prefs
import dev.aetheria.data.Satellites
import dev.aetheria.data.Shower
import dev.aetheria.data.SkyChart
import dev.aetheria.data.SkyPointer
import dev.aetheria.data.StarAppearance
import dev.aetheria.data.WeatherInfo
import dev.aetheria.ui.detail.Gap
import dev.aetheria.ui.detail.Note
import dev.aetheria.ui.detail.PhotoDownloads
import dev.aetheria.ui.detail.km
import dev.aetheria.ui.detail.pctOf
import dev.aetheria.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Collections
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import dev.aetheria.ui.components.AppCard
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassContentColor
import dev.aetheria.ui.components.glassOnLightContentColor
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.glassSpecularBrush
import dev.aetheria.ui.components.liquidGlassActive
import dev.aetheria.ui.components.TopCircleButtonSize
import dev.aetheria.ui.components.TopCircleIconSize

/**
 * Interactive sky chart (13.8.11): a true 3D celestial sphere. Every object
 * has a 3D unit vector from its RA/Dec; drag rotates the sphere (the centre
 * RA/Dec moves, Dec clamped, RA wraps), pinch zooms (FOV 0.25°–150°).
 * Projection is orthographic + scale — cleaner than perspective at these
 * fields of view — and points behind the camera / beyond the visible
 * hemisphere are culled. Constellation segments follow the sphere as
 * polylines interpolating the great circle between the two stars.
 *
 * Drawn style, unchanged: thin lines + labels, dark, no mythological figure
 * drawings, no photo background. Objects below the horizon are drawn dimmed.
 * The Milky Way is a wide faint band of glow along the galactic plane
 * (galactic equator, b = 0, converted to RA/Dec), brighter and denser near
 * the core in Sagittarius — drawn glow only, no photo. Tapping the band or
 * its bright core opens the Milky Way details; the precise Sgr A* marker
 * keeps priority on a tap right on it.
 *
 * The detail area is LOOSE: no AppCard / SectionCard / Surface containers
 * anywhere — label + value text, the big 3D sphere at the top, two close
 * data columns below it, the "Ver no apontador" button at the bottom left.
 * In OLED mode the background is pure AMOLED black (#000000), on the chart
 * and on the detail — the theme already guarantees this
 * (Theme.kt: toOled() sets background/surface to Color.Black and
 * LocalAppColors.oled is true), and the canvas paints #000000 explicitly
 * too, so nothing underneath can show through.
 *
 * The rendered spheres are PROCEDURAL, never per-object art: ONE generic
 * renderer draws every star and planet from catalogue data (colour from
 * spectral type / temperature, granulation cell size from the star's class,
 * bands and rings from the planet table in [PlanetAppearance]). The
 * surfaces are SIMULATED — faithful to colour and type, not photographs.
 * There is no real photo of the surface of any star besides the Sun, whose
 * detail uses a real NASA SDO texture when it loads.
 *
 * Real photos (manual loading + BitmapFactory, no new dependency, memory
 * cache only, graceful failure — a missing or undecodable file shows a
 * short note, never a crash, never an empty broken frame):
 * - Messier nebulae/galaxies: bundled in `assets/photos/` (listed in
 *   `manifest.json`) — the credit shown is the manifest's, per object:
 *   each photo is credited individually to its photographer or survey
 *   (for example ESA/Hubble & NASA, Chuck Ayoub, NOIRLab, ESO).
 * - M87*: the Event Horizon Telescope photo, bundled as
 *   `assets/photos/m87_eht.jpg` (the Wikimedia 1024 px thumb URL is
 *   broken — HTTP 400 — so no remote URL is used any more).
 * - The Milky Way: the ESO panorama over Paranal (Bruno Gilli/ESO),
 *   bundled as `assets/photos/milkyway.jpg`.
 * - The Sun stays remote on the sphere: NASA SDO HMI intensitygram,
 *   latest image, loaded over the network because it is live — and a
 *   bundled snapshot of the same image (`sun_sdo.jpg`) is shown at the
 *   end of the Sun detail, so the photo is there offline too.
 * Credits: "Foto: <manifest credit, per object>",
 * "Foto: Event Horizon Telescope Collaboration", "Foto: NASA/SDO",
 * "Foto: ESO/Bruno Gilli".
 * Globular/open clusters get no photo: a procedural 3D ball of stars
 * ([ClusterSphere]), dense in the centre and sparse at the edge, in the
 * same style as the star spheres.
 *
 * Sizes the user gave in pixels (260 px search width, 83 px circles, 20 px
 * line spacing, 16 px gaps) are device pixels, converted with the screen
 * density — see [pxToDp] and the *_PX constants below. A 260 dp "Buscar"
 * button could not fit in the header next to the title on a ~360 dp phone,
 * so the px reading is the one that fits; the coordinator may change the
 * single constants if the user meant dp.
 */
internal const val CHART_SHARED_WIDTH_PX = 260f
internal const val SEARCH_GAP_PX = 16f
internal const val SEARCH_LIST_LINE_SPACING_PX = 20f
internal const val SEARCH_BAR_HEIGHT_PX = 83f

/** Pixel sizes → dp at the current screen density. */
internal fun pxToDp(px: Float, density: Float): Dp = (px / density).dp

/**
 * Shared detail-screen tokens: the search list uses EXACTLY these sizes —
 * same font, same name size, same info size, same sphere size as the
 * detail screen.
 */
internal object DetailStyle {
    /**
     * Sphere size on the detail screen AND in the search list (the list
     * uses exactly this size). 160 dp: big on the detail screen, and small
     * enough that sphere + text fit side by side in a list row on a phone.
     */
    val sphereSize = 160.dp
    @Composable
    fun nameStyle(): TextStyle = MaterialTheme.typography.headlineMedium

    @Composable
    fun infoStyle(): TextStyle = MaterialTheme.typography.bodyLarge

    @Composable
    fun labelStyle(): TextStyle = MaterialTheme.typography.labelSmall

    /** Crédito da foto real na ficha (13.8.113): menor que o rótulo
     *  (labelSmall, 11 sp) — os créditos longos (ex.: M42) ocupavam
     *  demasiado espaço — mas ainda legível a 9 sp. Centrado sob a
     *  foto (13.8.113 fix, the user: fica melhor centrado). */
    @Composable
    fun photoCreditStyle(): TextStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
}

/** GMST in degrees. Same formula as Astro.gmst (private there), so satellite RA stays consistent with [Astro.skyPosition]. */
internal fun gmstDeg(epochSec: Long): Double {
    val jd = epochSec / 86400.0 + 2440587.5
    val t = (jd - 2451545.0) / 36525.0
    return ((280.46061837 + 360.98564736629 * (jd - 2451545.0) + t * t * (0.000387933 - t / 38710000)) % 360.0 + 360.0) % 360.0
}

internal fun norm360(d: Double): Double = ((d % 360.0) + 360.0) % 360.0

/**
 * Topocentric RA/Dec (degrees) of a satellite [fix] as seen from
 * ([lat], [lon]) at [epochSec] — NOT the geocentric direction of its
 * subpoint (RA = GMST + fix.lon, Dec = fix.lat). A LEO satellite is
 * only ~400 km up, so the observer's parallax shifts it by tens of
 * degrees: the geocentric direction put the marker (and its alt/az)
 * far from where the satellite actually is in the observer's sky.
 * Same spherical-Earth geometry as [Satellites]' topocentric pass
 * conversion: satellite and observer positions in ECEF, the
 * observer→satellite vector rotated into equatorial coordinates by
 * GMST. Feeding the result to [Astro.skyPosition] gives the true
 * altitude/azimuth, and plotting it on the chart/AR puts the marker
 * in the observer's direction.
 */
internal fun satelliteTopocentricRaDec(
    fix: SatelliteLive.Fix,
    epochSec: Long,
    lat: Double,
    lon: Double,
): Pair<Double, Double> {
    val earthRadiusKm = 6378.137
    val satLat = fix.lat * PI / 180.0
    val satLon = fix.lon * PI / 180.0
    val satR = earthRadiusKm + fix.altitudeKm
    val obsLat = lat * PI / 180.0
    val obsLon = lon * PI / 180.0
    // Observer→satellite vector in ECEF (km).
    val dx = satR * cos(satLat) * cos(satLon) - earthRadiusKm * cos(obsLat) * cos(obsLon)
    val dy = satR * cos(satLat) * sin(satLon) - earthRadiusKm * cos(obsLat) * sin(obsLon)
    val dz = satR * sin(satLat) - earthRadiusKm * sin(obsLat)
    val range = sqrt(dx * dx + dy * dy + dz * dz)
    if (range <= 0.0 || !range.isFinite()) return norm360(gmstDeg(epochSec) + fix.lon) to fix.lat
    val dec = asin((dz / range).coerceIn(-1.0, 1.0)) * 180.0 / PI
    val ra = norm360(gmstDeg(epochSec) + atan2(dy, dx) * 180.0 / PI)
    return ra to dec
}

/** Angular distance between two RA/Dec positions, in degrees. */
internal fun angularDistDeg(ra1: Double, dec1: Double, ra2: Double, dec2: Double): Double {
    val r1 = ra1 * PI / 180.0
    val d1 = dec1 * PI / 180.0
    val r2 = ra2 * PI / 180.0
    val d2 = dec2 * PI / 180.0
    return acos((sin(d1) * sin(d2) + cos(d1) * cos(d2) * cos(r1 - r2)).coerceIn(-1.0, 1.0)) * 180.0 / PI
}

// ---------------------------------------------------------------- chicken (easter egg)

/** Taps in a row on the chart canvas that summon the chicken. */
internal const val CHICKEN_TAP_COUNT = 10

/** Longest gap (ms) between two taps that still counts as "in a row". */
internal const val CHICKEN_TAP_GAP_MS = 2000L

/** The chicken must sit this far (degrees) from any drawn object. */
private const val CHICKEN_CLEARANCE_DEG = 8.0

/**
 * Strong-zoom threshold (FOV, degrees): at or below this, the planets'
 * major moons are drawn on the chart. 1° is ~90× zoom from the 90° default
 * — far past ordinary navigation, only when the user deliberately forces
 * the pinch to the deep end (it goes down to 0.25°) — so the chart stays
 * clean until then, and the moons show up big around the planet.
 */
private const val PLANET_MOON_FOV_DEG = 5.0

/**
 * A random spot for the chicken: inside the current viewport, at least
 * [CHICKEN_CLEARANCE_DEG] away from every drawn object, so it never sits
 * on top of a star, planet, Messier object or anything else. Falls back
 * to the last sampled in-view point when no clear spot turns up.
 */
internal fun randomChickenPosition(model: ChartModel, centerRa: Double, centerDec: Double, fovDeg: Double): Pair<Double, Double> {
    val camera = Camera(centerRa, centerDec, fovDeg)
    var fallback: Pair<Double, Double>? = null
    repeat(30) {
        val ra = norm360(centerRa + (kotlin.random.Random.nextDouble() - 0.5) * fovDeg * 1.4)
        val dec = (centerDec + (kotlin.random.Random.nextDouble() - 0.5) * fovDeg * 1.4).coerceIn(-85.0, 85.0)
        val p = camera.project(vecFromRaDec(ra, dec)) ?: return@repeat
        if (kotlin.math.abs(p.first) > 0.85f || kotlin.math.abs(p.second) > 0.85f) return@repeat
        if (fallback == null) fallback = ra to dec
        if (model.objects.all { angularDistDeg(it.raDeg, it.decDeg, ra, dec) >= CHICKEN_CLEARANCE_DEG }) {
            return ra to dec
        }
    }
    return fallback ?: (norm360(centerRa + 20.0) to centerDec.coerceIn(-85.0, 85.0))
}

/**
 * The chicken, drawn flat in solid colours: a plump filled oval body
 * with a wing, a fanned tail, a round head with a three-bump comb, a
 * beak, a wattle, legs and one eye — facing right, so it reads as a
 * hen at a glance instead of a generic blob with a beak. [u] is the
 * unit size in px (the marker scale on the chart, a larger unit in
 * the dialog).
 */
internal fun DrawScope.drawChicken(cx: Float, cy: Float, u: Float, color: Color, alpha: Float) {
    // Flat 2D, solid colours only: no shading, no gradient, no shadow.
    // Filled body and head, grey-beige wing, red comb and wattle, orange
    // beak and legs, black fine lines for feathers, mouth and pupil.
    val c = color.copy(alpha = alpha)
    val dark = Color.Black.copy(alpha = alpha)
    val red = Color(0xFFE5484D).copy(alpha = alpha)
    val orange = Color(0xFFF08A24).copy(alpha = alpha)
    val wingGrey = Color(0xFFE3DCCB).copy(alpha = alpha)
    // Legs and feet, behind the body: two legs, three toes each.
    // (Unrolled, not a list: the chicken is drawn every frame while
    // it is on screen, so no per-frame allocations here.)
    fun leg(lx: Float) {
        drawLine(orange, Offset(lx, cy + 3.5f * u), Offset(lx, cy + 8.5f * u), strokeWidth = 1f * u)
        drawLine(orange, Offset(lx, cy + 8.5f * u), Offset(lx - 2f * u, cy + 9.5f * u), strokeWidth = 0.9f * u)
        drawLine(orange, Offset(lx, cy + 8.5f * u), Offset(lx, cy + 10f * u), strokeWidth = 0.9f * u)
        drawLine(orange, Offset(lx, cy + 8.5f * u), Offset(lx + 2f * u, cy + 9.5f * u), strokeWidth = 0.9f * u)
    }
    leg(cx - 2f * u)
    leg(cx + 2f * u)
    // Tail: three filled feathers fanning up, each with its quill line.
    fun feather(bx: Float, by: Float, tip: Offset) {
        drawPath(Path().apply {
            moveTo(bx, by); lineTo(tip.x, tip.y); lineTo(bx + 1.5f * u, by + 2f * u); close()
        }, c)
        drawLine(dark, Offset(bx, by), tip, strokeWidth = 0.7f * u)
    }
    feather(cx - 5.5f * u, cy - 2f * u, Offset(cx - 12f * u, cy - 6f * u))
    feather(cx - 5f * u, cy - 2.5f * u, Offset(cx - 11f * u, cy - 8.5f * u))
    feather(cx - 4f * u, cy - 2.5f * u, Offset(cx - 8f * u, cy - 10.5f * u))
    // Filled body + breast line.
    drawOval(c, topLeft = Offset(cx - 7f * u, cy - 3f * u), size = Size(13f * u, 8f * u))
    drawPath(Path().apply {
        moveTo(cx - 6f * u, cy + 2f * u)
        quadraticTo(cx - 1f * u, cy + 4.5f * u, cx + 4f * u, cy + 3.5f * u)
    }, dark, style = Stroke(width = 0.8f * u))
    // Filled wing, with outline and two feather lines.
    drawOval(wingGrey, topLeft = Offset(cx - 4.5f * u, cy - 1f * u), size = Size(7f * u, 4f * u))
    drawOval(dark, topLeft = Offset(cx - 4.5f * u, cy - 1f * u), size = Size(7f * u, 4f * u), style = Stroke(width = 0.8f * u))
    drawLine(dark, Offset(cx - 3.5f * u, cy + 0.5f * u), Offset(cx + 0.5f * u, cy + 2f * u), strokeWidth = 0.7f * u)
    drawLine(dark, Offset(cx - 3f * u, cy - 0.5f * u), Offset(cx + 1f * u, cy + 1f * u), strokeWidth = 0.7f * u)
    // Filled head, with outline.
    drawCircle(c, radius = 3f * u, center = Offset(cx + 5f * u, cy - 4.5f * u))
    drawCircle(dark, radius = 3f * u, center = Offset(cx + 5f * u, cy - 4.5f * u), style = Stroke(width = 0.9f * u))
    // Comb: three red bumps.
    drawCircle(red, radius = 1.2f * u, center = Offset(cx + 3.4f * u, cy - 7.2f * u))
    drawCircle(red, radius = 1.2f * u, center = Offset(cx + 5f * u, cy - 7.9f * u))
    drawCircle(red, radius = 1.2f * u, center = Offset(cx + 6.6f * u, cy - 7.2f * u))
    // Orange beak + mouth line.
    drawPath(Path().apply {
        moveTo(cx + 7.8f * u, cy - 5.4f * u)
        lineTo(cx + 11f * u, cy - 4.2f * u)
        lineTo(cx + 7.8f * u, cy - 3f * u)
        close()
    }, orange)
    drawLine(dark, Offset(cx + 7.8f * u, cy - 4.2f * u), Offset(cx + 10.2f * u, cy - 4.2f * u), strokeWidth = 0.7f * u)
    // Red wattle.
    drawCircle(red, radius = 1f * u, center = Offset(cx + 7.8f * u, cy - 1.4f * u))
    // Eye: black pupil with a white glint (a white dot would vanish on
    // the now-filled head).
    drawCircle(dark, radius = 0.9f * u, center = Offset(cx + 5.8f * u, cy - 5.2f * u))
    drawCircle(c, radius = 0.3f * u, center = Offset(cx + 5.5f * u, cy - 5.5f * u))
}

/** The chicken, big, for its dialog. */
@Composable
internal fun ChickenVisual(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = minOf(this.size.width, this.size.height) / 24f
        drawChicken(this.size.width / 2f, this.size.height / 2f, u, Color.White, 1f)
    }
}

// ---------------------------------------------------------------- 3D sphere

internal data class Vec3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Double) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun norm(): Vec3 {
        val l = sqrt(x * x + y * y + z * z)
        return if (l < 1e-12) this else Vec3(x / l, y / l, z / l)
    }
}

private fun vecFromRaDec(raDeg: Double, decDeg: Double): Vec3 {
    val ra = raDeg * PI / 180.0
    val dec = decDeg * PI / 180.0
    return Vec3(cos(dec) * cos(ra), cos(dec) * sin(ra), sin(dec))
}

/** A 3D unit vector → (RA, Dec) in degrees. */
private fun raDecFromVec(v: Vec3): Pair<Double, Double> =
    norm360(atan2(v.y, v.x) * 180.0 / PI) to asin(v.z.coerceIn(-1.0, 1.0)) * 180.0 / PI

/** Great-circle interpolation between two unit vectors. */
private fun slerp(a: Vec3, b: Vec3, t: Double): Vec3 {
    val omega = acos(a.dot(b).coerceIn(-1.0, 1.0))
    if (omega < 1e-6) return a
    val s = sin(omega)
    // Antipodal points (omega ≈ π) make sin(omega) ≈ 0 too: dividing by
    // it would give NaN, so the far end is the answer instead.
    if (s < 1e-6) return b
    return a * (sin((1.0 - t) * omega) / s) + b * (sin(t * omega) / s)
}

/** Rotate [v] around the unit [axis] by [angleRad] (Rodrigues). */
private fun rotateVec(v: Vec3, axis: Vec3, angleRad: Double): Vec3 {
    val c = cos(angleRad)
    val sn = sin(angleRad)
    val cross = axis.cross(v)
    val d = axis.dot(v) * (1.0 - c)
    return Vec3(
        v.x * c + cross.x * sn + axis.x * d,
        v.y * c + cross.y * sn + axis.y * d,
        v.z * c + cross.z * sn + axis.z * d,
    ).norm()
}

/**
 * Camera: forward = the viewport centre, right = east, up = north —
 * unless [upHint] carries a transported orientation. While panning,
 * the whole basis rotates with the centre (parallel transport), so
 * the field only translates: re-deriving "north up" from every new
 * centre twisted the sky near a pole and dragging at the edge spun
 * it like a lever (the user, 2026-12-13, video). North is up again
 * whenever the centre is set from outside the gesture (focus,
 * restore), which clears the hint.
 */
private class Camera(centerRaDeg: Double, centerDecDeg: Double, fovDeg: Double, upHint: Vec3? = null) {
    private val f = vecFromRaDec(centerRaDeg, centerDecDeg)
    val r: Vec3
    val u: Vec3
    val sinHalfFov = sin(fovDeg * PI / 360.0)

    init {
        val hinted = upHint?.let { it - f * f.dot(it) }
        if (hinted != null && hinted.dot(hinted) > 1e-12) {
            u = hinted.norm()
            r = u.cross(f).norm()
        } else {
            val cross = Vec3(0.0, 0.0, 1.0).cross(f)
            r = if (cross.dot(cross) < 1e-12) Vec3(1.0, 0.0, 0.0) else cross.norm()
            u = f.cross(r).norm()
        }
    }

    /** Normalised screen coords (−1..1 at the FOV edge), null behind the camera. */
    fun project(v: Vec3): Pair<Float, Float>? {
        val x = v.dot(r)
        val y = v.dot(u)
        val z = v.dot(f)
        if (z <= 0.02) return null
        return (x / sinHalfFov).toFloat() to (y / sinHalfFov).toFloat()
    }

    /** Inverse of [project]: the sky direction at normalised screen
     * coords ([nx], [ny]), or null when that point is outside the
     * visible hemisphere (past the limb). */
    fun unproject(nx: Double, ny: Double): Vec3? {
        val s2 = (nx * nx + ny * ny) * sinHalfFov * sinHalfFov
        if (s2 > 1.0) return null
        val z = sqrt(1.0 - s2)
        return Vec3(
            r.x * nx * sinHalfFov + u.x * ny * sinHalfFov + f.x * z,
            r.y * nx * sinHalfFov + u.y * ny * sinHalfFov + f.y * z,
            r.z * nx * sinHalfFov + u.z * ny * sinHalfFov + f.z * z,
        )
    }
}

/**
 * Galactic (l, b) → equatorial (RA, Dec), J2000, with the standard rotation
 * matrix. Verified numerically: l=0, b=0 gives RA 266.4050°, Dec −28.9362°
 * (the galactic centre); b=+90° gives RA 192.8595°, Dec +27.1283° (the
 * galactic north pole); l=180°, b=0 gives RA 86.4050°, Dec +28.9362° (the
 * anticentre). The Milky Way band is drawn from the galactic equator (b=0).
 */
internal fun galacticToEquatorial(lDeg: Double, bDeg: Double): Pair<Double, Double> {
    val l = lDeg * PI / 180.0
    val b = bDeg * PI / 180.0
    val cb = cos(b)
    val sb = sin(b)
    val cl = cos(l)
    val sl = sin(l)
    val x = -0.0548755604 * cb * cl + 0.4941094279 * cb * sl - 0.8676661490 * sb
    val y = -0.8734370902 * cb * cl - 0.4448296300 * cb * sl - 0.1980763734 * sb
    val z = -0.4838350155 * cb * cl + 0.7469822445 * cb * sl + 0.4559837762 * sb
    return norm360(atan2(y, x) * 180.0 / PI) to asin(z.coerceIn(-1.0, 1.0)) * 180.0 / PI
}

/**
 * The Milky Way band, as fixed RA/Dec points on the celestial sphere,
 * computed once: the galactic equator (b = 0) never moves, so converting
 * it on every model rebuild (121 + 31 `galacticToEquatorial` calls per
 * frame of a drag) was pure waste — the rebuild only projects them.
 */
private val MILKY_WAY_BAND_RA_DEC: List<Pair<Double, Double>> =
    (0..360 step 3).map { galacticToEquatorial(it.toDouble(), 0.0) }
/** The band section within ±45° of the galactic centre, brighter and denser. */
private val MILKY_WAY_CORE_RA_DEC: List<Pair<Double, Double>> =
    (-45..45 step 3).map { galacticToEquatorial(it.toDouble(), 0.0) }

/** One dust speckle on the band: fixed sky position, dot radius and alpha. */
private data class SpeckleSeed(val raDeg: Double, val decDeg: Double, val radius: Float, val alpha: Float)

/**
 * The dust speckles, fixed once: same deterministic values the old
 * per-rebuild loop produced (one `Random` seeded per (l, b), same
 * keep/radius/alpha draws, same order) — but computed a single time
 * instead of creating 605 `Random`s on every rebuild, with the
 * galactic-to-equatorial conversion already applied.
 */
private val MILKY_WAY_SPECKLE_SEEDS: List<SpeckleSeed> = buildList {
    for (l in 0..360 step 3) {
        for (b in listOf(-4.0, -2.0, 0.0, 2.0, 4.0)) {
            val rnd = kotlin.random.Random(l * 31L + (b * 10).toLong())
            if (rnd.nextFloat() > 0.55f) continue
            val (ra, dec) = galacticToEquatorial(l.toDouble(), b)
            add(SpeckleSeed(ra, dec, 0.8f + rnd.nextFloat() * 1.0f, 0.05f + rnd.nextFloat() * 0.10f))
        }
    }
}

// ---------------------------------------------------------------- satellites

/**
 * Live position for Tiangong and Hubble, from the same CelesTrak TLE cache
 * as [Satellites] and [IssLive] (SharedPreferences "satellites", keys
 * `tle_<catnr>` / `tle_<catnr>_fetched`, 24 h TTL, same URL). The
 * propagation is the same J2 Keplerian approximation as
 * [IssLive.positionAt] — copied from there, same accuracy caveat: within a
 * few tens of kilometres while the TLE is less than a day old, good enough
 * to place a marker on the chart and to read off latitude/longitude/
 * altitude, NOT for pointing a telescope. Visible passes still come from
 * [Satellites.loadPasses], which uses the full validated SGP4. The ISS
 * itself uses [IssLive] directly; this helper covers the other two.
 */
internal object SatelliteLive {
    data class Fix(val lat: Double, val lon: Double, val altitudeKm: Double)

    internal data class Tle(
        val epochSec: Double,
        val incl: Double,
        val raan: Double,
        val ecc: Double,
        val argp: Double,
        val meanAnomaly: Double,
        val meanMotion: Double,
        val ndot: Double,
    )

    private const val TLE_URL = "https://celestrak.org/NORAD/elements/gp.php"
    private const val TLE_TTL_MS = 24 * 3600_000L
    private const val J2 = 0.001082616
    private const val MU_KM3_S2 = 398600.4418
    private const val RE_KM = 6378.137
    private const val WGS84_E2 = 0.00669437999014

    private fun prefs(context: Context) = context.getSharedPreferences("satellites", Context.MODE_PRIVATE)

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("User-Agent", "Aetheria/${BuildConfig.VERSION_NAME}")
            if (conn.responseCode != 200) throw java.io.IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.use { it.readTextBounded(65536) }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * The parsed TLE for [tracked] (24 h prefs cache, network refresh
     * when stale), null when no TLE is available. Split out of [fix]:
     * the TLE barely changes within an hour, while the position moves
     * every second — callers cache the TLE by the hour and recompute
     * the position from it cheaply (see [rememberSatelliteFixes]).
     */
    suspend fun loadTle(context: Context, tracked: Satellites.Tracked): Tle? = withContext(Dispatchers.IO) {
        val sp = prefs(context)
        val catnr = tracked.catnr
        val cachedAt = sp.safeLong("tle_${catnr}_fetched", 0L)
        val cached = sp.safeString("tle_$catnr", null)
        val nowMs = System.currentTimeMillis()
        if (nowMs - cachedAt < TLE_TTL_MS && cached != null) {
            parseTle(cached)?.let { return@withContext it }
        }
        val fresh = runCatching { get("$TLE_URL?CATNR=$catnr&FORMAT=tle") }.getOrNull()
            ?.split("\n")?.filter { it.isNotBlank() }?.takeIf { it.size >= 3 }
            ?.let { it[1] to it[2] } // line 0 is the satellite name
        if (fresh != null) {
            val raw = "${fresh.first}\n${fresh.second}"
            // Only a TLE that parses is stored: a malformed reply must not
            // overwrite the last good cache.
            parseTle(raw)?.let { parsed ->
                sp.edit {
                    putString("tle_$catnr", raw)
                    putLong("tle_${catnr}_fetched", nowMs)
                }
                return@withContext parsed
            }
        }
        // Offline: fall back to the last known TLE, however old, so the satellite still has a position.
        if (cached != null) parseTle(cached)?.let { return@withContext it }
        // Fresh install with no cache and no network: the TLE bundled
        // with the app, so the satellite still has a position.
        bundledTle(context, tracked)?.let { return@withContext it }
        null
    }

    /** The TLE bundled with the app (`assets/tle/<name>.txt`), a snapshot from the release date. */
    private fun bundledTle(context: Context, tracked: Satellites.Tracked): Tle? {
        val asset = when (tracked) {
            Satellites.Tracked.ISS -> "tle/iss.txt"
            Satellites.Tracked.TIANGONG -> "tle/tiangong.txt"
            Satellites.Tracked.HUBBLE -> "tle/hubble.txt"
        }
        return runCatching {
            context.assets.open(asset).bufferedReader().readText()
        }.getOrNull()?.let { parseTle(it) }
    }

    private fun parseTle(raw: String): Tle? = runCatching {
        val lines = raw.split("\n")
        if (lines.size < 2) return null
        val line1 = lines[0]
        val line2 = lines[1]
        val year = line1.substring(18, 20).trim().toInt()
        val fullYear = if (year < 57) 2000 + year else 1900 + year
        val day = line1.substring(20, 32).trim().toDouble()
        val yearStartSec = LocalDate.of(fullYear, 1, 1).atStartOfDay(ZoneId.of("UTC")).toEpochSecond()
        Tle(
            epochSec = yearStartSec + (day - 1.0) * 86400.0,
            incl = line2.substring(8, 16).trim().toDouble() * PI / 180.0,
            raan = line2.substring(17, 25).trim().toDouble() * PI / 180.0,
            ecc = ("0." + line2.substring(26, 33).trim()).toDouble(),
            argp = line2.substring(34, 42).trim().toDouble() * PI / 180.0,
            meanAnomaly = line2.substring(43, 51).trim().toDouble() * PI / 180.0,
            meanMotion = line2.substring(52, 63).trim().toDouble() * 2 * PI / 1440.0,
            ndot = line1.substring(33, 43).trim().toDouble() * 2 * PI / 1440.0.pow(2),
        )
    }.getOrNull()?.takeIf { it.meanMotion > 0.0 && it.ecc < 1.0 }

    private fun gmst(jd: Double): Double {
        val tut1 = (jd - 2451545.0) / 36525.0
        val temp = -6.2e-6 * tut1 * tut1 * tut1 + 0.093104 * tut1 * tut1 +
            (876600.0 * 3600 + 8640184.812866) * tut1 + 67310.54841
        val t = (temp * PI / 180.0 / 240.0) % (2 * PI)
        return if (t < 0) t + 2 * PI else t
    }

    private fun norm2pi(x: Double): Double {
        val r = x % (2 * PI)
        return if (r < 0) r + 2 * PI else r
    }

    internal fun positionAt(tle: Tle, epochSec: Double): Fix {
        val dtMin = (epochSec - tle.epochSec) / 60.0
        val nS = tle.meanMotion / 60.0
        val a = (MU_KM3_S2 / (nS * nS)).pow(1.0 / 3.0)
        val p = a * (1.0 - tle.ecc * tle.ecc)
        val cosI = cos(tle.incl)
        val k = 1.5 * J2 * (RE_KM / p).pow(2.0) * tle.meanMotion
        val nodeDot = -k * cosI
        val argpDot = 0.5 * k * (5.0 * cosI * cosI - 1.0)
        val mDot = tle.meanMotion * (1.0 + 0.75 * J2 * (RE_KM / p).pow(2.0) *
            sqrt(1.0 - tle.ecc * tle.ecc) * (3.0 * cosI * cosI - 1.0))
        val m = norm2pi(tle.meanAnomaly + mDot * dtMin + 0.5 * tle.ndot * dtMin * dtMin)
        val raan = tle.raan + nodeDot * dtMin
        val argp = tle.argp + argpDot * dtMin
        var e = m
        repeat(8) { e -= (e - tle.ecc * sin(e) - m) / (1.0 - tle.ecc * cos(e)) }
        val nu = atan2(sqrt(1.0 - tle.ecc * tle.ecc) * sin(e), cos(e) - tle.ecc)
        val r = a * (1.0 - tle.ecc * cos(e))
        val u = argp + nu
        val cosU = cos(u)
        val sinU = sin(u)
        val cosO = cos(raan)
        val sinO = sin(raan)
        val sinI = sin(tle.incl)
        val x = r * (cosO * cosU - sinO * sinU * cosI)
        val y = r * (sinO * cosU + cosO * sinU * cosI)
        val z = r * (sinU * sinI)
        val jd = epochSec / 86400.0 + 2440587.5
        val th = gmst(jd)
        val xe = x * cos(th) + y * sin(th)
        val ye = -x * sin(th) + y * cos(th)
        val ze = z
        val lon = atan2(ye, xe) * 180.0 / PI
        val pxy = sqrt(xe * xe + ye * ye)
        var lat = atan2(ze, pxy * (1.0 - WGS84_E2))
        var alt = 0.0
        repeat(3) {
            val sinLat = sin(lat)
            val nn = RE_KM / sqrt(1.0 - WGS84_E2 * sinLat * sinLat)
            alt = pxy / cos(lat) - nn
            lat = atan2(ze, pxy * (1.0 - WGS84_E2 * nn / (nn + alt)))
        }
        return Fix(lat * 180.0 / PI, lon, alt)
    }
}

/** ISS (via [IssLive]) + Tiangong/Hubble (via [SatelliteLive]) fixes at [t]. */
@Composable
internal fun rememberSatelliteFixes(t: Long): Pair<IssLive.Fix?, Map<Satellites.Tracked, SatelliteLive.Fix?>> {
    val context = LocalContext.current
    // The TLEs are reloaded at most once an hour (they barely change,
    // and the load parses + may hit the network); the live position is
    // still recomputed from them every minute below, so the markers
    // stay live instead of freezing for an hour.
    val satFixHour = t / 3600
    // EF (2026-12-10): the ISS TLE was keyed on Unit, so it loaded once
    // per chart session while Tiangong/Hubble reloaded hourly below —
    // after a day on the chart the ISS marker ran on a TLE past its
    // 24 h TTL, and a network that came back never refreshed it.
    val issTle by produceState<IssLive.Tle?>(initialValue = null, satFixHour) { value = IssLive.loadTle(context) }
    val issFix = remember(issTle, t) { issTle?.let { IssLive.positionAt(it, t.toDouble()) } }
    val otherTles by produceState<Map<Satellites.Tracked, SatelliteLive.Tle?>>(initialValue = emptyMap(), satFixHour) {
        value = mapOf(
            Satellites.Tracked.TIANGONG to SatelliteLive.loadTle(context, Satellites.Tracked.TIANGONG),
            Satellites.Tracked.HUBBLE to SatelliteLive.loadTle(context, Satellites.Tracked.HUBBLE),
        )
    }
    val satFixes = remember(otherTles, t) {
        otherTles.mapValues { (_, tle) -> tle?.let { SatelliteLive.positionAt(it, t.toDouble()) } }
    }
    return issFix to satFixes
}

// ---------------------------------------------------------------- photos

/** NASA SDO HMI intensitygram, latest 1024 px image, updated every 15 min. Verified against NASA's own best-practice page (pattern latest_[resolution]_[wavelength].jpg). */
internal const val SDO_URL = "https://sdo.gsfc.nasa.gov/assets/img/latest/latest_1024_HMIIC.jpg"

/**
 * Bundled photos in `assets/photos/` (verified real photos, listed in
 * `manifest.json` with designation, layer, credit and pixscale per file):
 * one JPEG per Messier nebula/galaxy (`M<n>.jpg`), the EHT photo of M87*
 * (`m87_eht.jpg`, 1280 px thumb) and the ESO Milky Way panorama
 * (`milkyway.jpg`). The Sun stays remote ([SDO_URL]) because it is live.
 */
internal const val M87_ASSET_PHOTO = "photos/m87_eht.jpg"
/** Sgr A*, bundled (`photos/sgra_eht.jpg`). */
internal const val SGRA_ASSET_PHOTO = "photos/sgra_eht.jpg"

/** The Milky Way over Paranal (Bruno Gilli/ESO, 2009): the arch of the galaxy above the VLT. */
internal const val MILKY_WAY_ASSET_PHOTO = "photos/milkyway.jpg"

/**
 * Credit for a Messier photo: the manifest's credit for the file
 * ([credits] from [rememberPhotoCredits]). Every bundled Messier photo
 * has its own credit in `manifest.json` (photographer or survey, per
 * object), so there is no fixed fallback: when the manifest cannot be
 * parsed the credit is unknown and this returns "" — callers omit the
 * credit line instead of showing an invented source.
 */
internal fun messierPhotoCredit(designation: String, credits: Map<String, String>? = null): String =
    credits?.get(messierAssetPath(designation).removePrefix("photos/")) ?: ""

/** Asset path of a Messier object's bundled photo (`photos/M<n>.jpg`). */
internal fun messierAssetPath(designation: String): String = "photos/$designation.jpg"

/** The Earth's Moon, bundled (`photos/moon_moon.jpg`). */
internal const val MOON_ASSET_PHOTO = "photos/moon_moon.jpg"

/**
 * Asset path of a tracked satellite's bundled photo (`photos/sat_<name>.jpg`):
 * ISS, Tiangong and Hubble all have verified real photos (NASA / CNSA).
 * The procedural [SatelliteVisual] stays on top; the photo goes at the
 * end of the detail, like the moons.
 */
internal fun satelliteAssetPath(tracked: Satellites.Tracked): String = when (tracked) {
    Satellites.Tracked.ISS -> "photos/sat_iss.jpg"
    Satellites.Tracked.TIANGONG -> "photos/sat_tiangong.jpg"
    Satellites.Tracked.HUBBLE -> "photos/sat_hubble.jpg"
}

/** The Sun, bundled snapshot (`photos/sun_sdo.jpg`): the same SDO HMI
 * intensitygram the Sun sphere uses live ([SDO_URL]), saved so the
 * photo is also shown at the end of the Sun detail when offline. */
internal const val SUN_ASSET_PHOTO = "photos/sun_sdo.jpg"

/** Earth, bundled (`photos/planet_earth.jpg`). */
internal const val EARTH_ASSET_PHOTO = "photos/planet_earth.jpg"

/** Asset path of a planet's bundled photo (`photos/planet_<name>.jpg`). */
internal fun planetAssetPath(planet: Planet): String = "photos/planet_${planet.name.lowercase()}.jpg"

/**
 * Asset path of a major moon's bundled photo (`photos/moon_<name>.jpg`),
 * or null when the moon has no bundled photo: the detail then shows only
 * the 3D sphere. Matched on the moon's name resource — the stable
 * identifier a [MajorMoon] carries — not on the translated name.
 */
internal fun planetMoonAssetPath(moon: MajorMoon): String? = when (moon.nameRes) {
    R.string.a5moon_io -> "photos/moon_io.jpg"
    R.string.a5moon_europa -> "photos/moon_europa.jpg"
    R.string.a5moon_ganymede -> "photos/moon_ganymede.jpg"
    R.string.a5moon_callisto -> "photos/moon_callisto.jpg"
    R.string.a5moon_titan -> "photos/moon_titan.jpg"
    R.string.a5moon_enceladus -> "photos/moon_enceladus.jpg"
    R.string.a5moon_rhea -> "photos/moon_rhea.jpg"
    R.string.a5moon_iapetus -> "photos/moon_iapetus.jpg"
    R.string.a5moon_dione -> "photos/moon_dione.jpg"
    R.string.a5moon_tethys -> "photos/moon_tethys.jpg"
    R.string.a5moon_phobos -> "photos/moon_phobos.jpg"
    R.string.a5moon_deimos -> "photos/moon_deimos.jpg"
    R.string.a5moon_triton -> "photos/moon_triton.jpg"
    R.string.a5moon_titania -> "photos/moon_titania.jpg"
    R.string.a5moon_oberon -> "photos/moon_oberon.jpg"
    R.string.a5moon_ariel -> "photos/moon_ariel.jpg"
    R.string.a5moon_umbriel -> "photos/moon_umbriel.jpg"
    R.string.a5moon_miranda -> "photos/moon_miranda.jpg"
    R.string.a5moon_mimas -> "photos/moon_mimas.jpg"
    R.string.a5moon_proteus -> "photos/moon_proteus.jpg"
    R.string.a5moon_nereid -> "photos/moon_nereid.jpg"
    else -> null
}

/**
 * Asset path of a literal (minor) moon's bundled photo, by its English
 * name as carried in [Picked.PlanetMoonLiteral] — or null when the moon
 * has no bundled photo (the detail then shows only the 3D sphere).
 * 13.8.112: Carpo — real photo: one frame of the three-image CFHT
 * animation of 25 February 2003 (Brett Gladman/CFHT), the moon as a
 * point of light moving against the stars — plus the sweep of the other
 * literal moons: every named moon with a verifiable real photo got one
 * (Galileo, Cassini, Voyager 2, Hubble). Cordelia and Ophelia share one
 * Voyager frame, labelled with both moons. Still without a clean
 * individual photo, recorded: Himalia (the Wikipedia image is a
 * composite with a diagram) and Thalassa (only the trio discovery
 * frame, with three moons labelled together).
 */
internal fun planetMoonLiteralAssetPath(name: String): String? = when (name) {
    "Carpo" -> "photos/moon_carpo.jpg"
    "Adrastea" -> "photos/moon_adrastea.jpg"
    "Amalthea" -> "photos/moon_amalthea.jpg"
    "Belinda" -> "photos/moon_belinda.jpg"
    "Bianca" -> "photos/moon_bianca.jpg"
    "Calypso" -> "photos/moon_calypso.jpg"
    "Cordelia", "Ophelia" -> "photos/moon_cordelia_ophelia.jpg"
    "Cressida" -> "photos/moon_cressida.jpg"
    "Desdemona" -> "photos/moon_desdemona.jpg"
    "Despina" -> "photos/moon_despina.jpg"
    "Epimetheus" -> "photos/moon_epimetheus.jpg"
    "Galatea" -> "photos/moon_galatea.jpg"
    "Helene" -> "photos/moon_helene.jpg"
    "Hyperion" -> "photos/moon_hyperion.jpg"
    "Janus" -> "photos/moon_janus.jpg"
    "Juliet" -> "photos/moon_juliet.jpg"
    "Larissa" -> "photos/moon_larissa.jpg"
    "Metis" -> "photos/moon_metis.jpg"
    "Naiad" -> "photos/moon_naiad.jpg"
    "Pandora" -> "photos/moon_pandora.jpg"
    "Phoebe" -> "photos/moon_phoebe.jpg"
    "Portia" -> "photos/moon_portia.jpg"
    "Prometheus" -> "photos/moon_prometheus.jpg"
    "Puck" -> "photos/moon_puck.jpg"
    "Rosalind" -> "photos/moon_rosalind.jpg"
    "Telesto" -> "photos/moon_telesto.jpg"
    "Thebe" -> "photos/moon_thebe.jpg"
    else -> null
}

/**
 * File → credit from the bundled `assets/photos/manifest.json`, parsed
 * generically at runtime (org.json, no new dependency): a JSON array of
 * objects with "file" and "credit" fields — nothing about the values is
 * assumed, so new entries (planets, moons) are picked up without code
 * changes. Parsed once per process; the result lives in one shared state,
 * so every detail screen updates when the parse finishes. Null when the
 * manifest cannot be read or parsed, in which case callers show the
 * photo without a credit line (Messier: [messierPhotoCredit] returns "";
 * planets/moons: the photo shows without a credit line).
 */
private val photoCreditsState = mutableStateOf<Map<String, String>?>(null)
private var photoCreditsLoadStarted = false

private suspend fun loadPhotoCredits(context: Context): Map<String, String>? = withContext(Dispatchers.IO) {
    runCatching {
        val json = context.assets.open("photos/manifest.json").bufferedReader().readText()
        val map = mutableMapOf<String, String>()
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val file = obj.optString("file").takeIf { it.isNotEmpty() } ?: continue
            val credit = obj.optString("credit").takeIf { it.isNotEmpty() } ?: continue
            map[file] = credit
        }
        map
    }.getOrNull()
}

/** The manifest's file → credit map, or null while loading / on failure. */
@Composable
internal fun rememberPhotoCredits(): Map<String, String>? {
    val context = LocalContext.current
    LaunchedEffect(context) {
        if (!photoCreditsLoadStarted) {
            photoCreditsLoadStarted = true
            try {
                val credits = loadPhotoCredits(context)
                if (credits != null) {
                    photoCreditsState.value = credits
                } else {
                    // Failed parse: allow a later detail to retry
                    // instead of leaving credits null for the process.
                    photoCreditsLoadStarted = false
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Left the detail before the parse finished: the flag
                // must not stay set, or credits never load again.
                photoCreditsLoadStarted = false
                throw e
            }
        }
    }
    return photoCreditsState.value
}

/**
 * Loads a photo: first the copy downloaded on first launch
 * (`filesDir/photos/`, see [PhotoDownloads]), and only then — while
 * the migration is not complete — the bundled file in `assets/`
 * (no network, no black guard — the bundled files were verified real
 * photos). Same memory cache as [loadPhotoBitmap], keyed by the asset
 * path. Returns null on any failure. A downloaded copy that fails to
 * decode falls back to the bundled file, never to a crash.
 */

/**
 * Decodes [bytes] with the longest side capped at [PHOTO_MAX_SIDE_PX]:
 * photos show at card width, so a full-size decode (several megapixels)
 * was memory and GC for pixels nobody sees. Power-of-two sampling keeps
 * the aspect and never upscales.
 */
private const val PHOTO_MAX_SIDE_PX = 1600

private fun decodeSampled(bytes: ByteArray): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PHOTO_MAX_SIDE_PX) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

internal suspend fun loadAssetPhotoBitmap(context: Context, assetPath: String): ImageBitmap? {
    photoCacheGet(assetPath)?.let { return it }
    val bitmap = withContext(Dispatchers.IO) {
        val fileName = assetPath.removePrefix("photos/")
        val downloaded = if (fileName != assetPath) {
            PhotoDownloads.downloadedFile(context, fileName)?.let {
                runCatching { decodeSampled(it.readBytes())?.asImageBitmap() }.getOrNull()
            }
        } else {
            null
        }
        downloaded ?: runCatching {
            context.assets.open(assetPath).use { decodeSampled(it.readBytes())?.asImageBitmap() }
        }.getOrNull()
    }
    photoCachePut(assetPath, bitmap)
    return bitmap
}

/**
 * In-memory photo cache, shared by the bundled-asset and remote loaders.
 * Synchronised (writes happen on Dispatchers.IO, reads on the main
 * thread) and capped: the eldest entry is evicted past [PHOTO_CACHE_MAX_ENTRIES],
 * so the 1024 px SDO frame and the Messier/planet/moon photos cannot
 * accumulate without bound for the life of the process. A null value is
 * a failed load, retried on the next request (same as before).
 */
private const val PHOTO_CACHE_MAX_ENTRIES = 32
private const val PHOTO_CACHE_MAX_BYTES = 48L * 1024 * 1024
private val photoCache: MutableMap<String, ImageBitmap?> = Collections.synchronizedMap(
    object : LinkedHashMap<String, ImageBitmap?>(PHOTO_CACHE_MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap?>): Boolean =
            size > PHOTO_CACHE_MAX_ENTRIES
    },
)
/** When each cached photo was loaded, for the live-Sun expiry below. */
private val photoCacheLoadedAt: MutableMap<String, Long> = Collections.synchronizedMap(mutableMapOf())
/** The SDO frame ([SDO_URL]) is refreshed by NASA every 15 min — a
 *  cached copy older than this is stale and must be re-fetched. */
internal const val SDO_PHOTO_TTL_MS = 15 * 60_000L

/** The cached bitmap for [url], or null when absent — or, for the live
 *  SDO frame only, when the cached copy is older than [SDO_PHOTO_TTL_MS]. */
private fun photoCacheGet(url: String): ImageBitmap? {
    if (url == SDO_URL) {
        val loadedAt = photoCacheLoadedAt[url] ?: return photoCache[url]
        if (System.currentTimeMillis() - loadedAt > SDO_PHOTO_TTL_MS) return null
    }
    return photoCache[url]
}

private fun photoCachePut(url: String, bitmap: ImageBitmap?) {
    synchronized(photoCache) {
        photoCache[url] = bitmap
        photoCacheLoadedAt[url] = System.currentTimeMillis()
        // Byte cap on top of the entry cap: 32 large bitmaps could retain
        // hundreds of MB. Eldest (least recently used) go first.
        var total = photoCache.values.sumOf { it?.let { b -> b.width.toLong() * b.height * 4 } ?: 0L }
        val it = photoCache.entries.iterator()
        while (total > PHOTO_CACHE_MAX_BYTES && it.hasNext()) {
            val eldest = it.next()
            if (eldest.key == url) continue
            total -= eldest.value?.let { b -> b.width.toLong() * b.height * 4 } ?: 0L
            photoCacheLoadedAt.remove(eldest.key)
            it.remove()
        }
    }
}

/**
 * Loads a photo URL with plain HttpURLConnection + BitmapFactory, memory
 * cache only. Returns null on any failure — and also when the decoded frame
 * is black everywhere (an object outside the survey footprint returns a
 * black cutout, which reads as a broken image). Never throws.
 *
 * The black test looks at the BRIGHTEST sampled pixel, not the mean: a
 * real photo of a faint object (a nebula, or a huge low-surface-brightness
 * galaxy like M31 in a wide field) is mostly black sky with bright stars
 * and a core in it, so its mean luminance is tiny and a mean test rejected
 * every nebula photo and M31's — while the brighter, smaller galaxies
 * (M33, M81) passed. A truly black cutout has no bright pixel at all.
 */
internal suspend fun loadPhotoBitmap(url: String): ImageBitmap? {
    photoCacheGet(url)?.let { return it }
    val bitmap = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 15_000
                conn.readTimeout = 20_000
                conn.setRequestProperty("User-Agent", "Aetheria/${BuildConfig.VERSION_NAME}")
                if (conn.responseCode != 200) return@runCatching null
                val bmp = decodeSampled(conn.inputStream.use { it.readBytesBounded(16 * 1024 * 1024) }) ?: return@runCatching null
                // Black guard: sample pixels and keep the brightest one. A
                // cutout outside the survey footprint is black everywhere
                // (brightest sampled pixel still nearly black); a real photo
                // always has bright pixels in it — stars, the object's core
                // — however dark the sky around them is.
                var maxSum = 0
                val stepX = (bmp.width / 32).coerceAtLeast(1)
                val stepY = (bmp.height / 32).coerceAtLeast(1)
                var y = 0
                while (y < bmp.height) {
                    var x = 0
                    while (x < bmp.width) {
                        val px = bmp.getPixel(x, y)
                        val s = ((px shr 16) and 0xFF) + ((px shr 8) and 0xFF) + (px and 0xFF)
                        if (s > maxSum) maxSum = s
                        x += stepX
                    }
                    y += stepY
                }
                if (maxSum < 45) null else bmp.asImageBitmap()
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
    photoCachePut(url, bitmap)
    return bitmap
}

private sealed interface PhotoState {
    data object Loading : PhotoState
    data class Ok(val bitmap: ImageBitmap) : PhotoState
    data object Unavailable : PhotoState
}

@Composable
private fun rememberPhoto(url: String, expiryBucket: Long = 0L): PhotoState {
    // A cache hit is Ok from the first frame, not Loading until the
    // effect runs: reopening a detail flashed the empty/loading state
    // for a photo already in memory.
    var state by remember(url) {
        mutableStateOf<PhotoState>(photoCacheGet(url)?.let { PhotoState.Ok(it) } ?: PhotoState.Loading)
    }
    // [expiryBucket] re-triggers the load when the caller says the
    // cached copy may have expired: the Sun detail passes t / 15 min,
    // so the live SDO frame is re-fetched on its 15-minute rhythm
    // instead of staying frozen on the first frame. Every other photo
    // keeps bucket 0 and loads once, as before.
    LaunchedEffect(url, expiryBucket) {
        val bitmap = loadPhotoBitmap(url)
        state = if (bitmap != null) {
            PhotoState.Ok(bitmap)
        } else if (state is PhotoState.Ok) {
            // The refresh failed (offline, transient error): keep the
            // last good frame instead of blanking the photo — the old
            // code showed "unavailable" and the Sun lost its live photo
            // on any failed 15-minute refresh.
            state
        } else {
            PhotoState.Unavailable
        }
    }
    return state
}

/** The loaded bitmap for a photo URL, or null while loading / when unavailable. */
@Composable
internal fun rememberPhotoBitmap(url: String): ImageBitmap? =
    (rememberPhoto(url) as? PhotoState.Ok)?.bitmap

@Composable
private fun rememberAssetPhoto(assetPath: String): PhotoState {
    val context = LocalContext.current
    // A versão do download das fotos: quando uma foto é guardada, as
    // fichas abertas voltam a tentar carregá-la e passam a mostrá-la
    // (sem isto, uma ficha aberta durante o download ficava sem a foto
    // até se voltar a abrir). O bitmap em memória continua a ser
    // reaproveitado, por isso a nova tentativa é barata.
    val photosVersion = PhotoDownloads.version.value
    // Cache hit = Ok immediately (see rememberPhoto), not Loading.
    var state by remember(assetPath) {
        mutableStateOf<PhotoState>(photoCacheGet(assetPath)?.let { PhotoState.Ok(it) } ?: PhotoState.Loading)
    }
    LaunchedEffect(assetPath, photosVersion) {
        // The version is global: it bumps for EVERY downloaded photo,
        // so this effect relaunches for every open detail on each of
        // the ~218 arrivals. A photo already shown never needs the
        // reload; one still unavailable only needs it when ITS file
        // has actually arrived (the bundled copy already failed, or
        // it would be Ok) — checking that is one stat on IO instead
        // of a full load attempt per unrelated arrival.
        if (state is PhotoState.Ok) return@LaunchedEffect
        if (state is PhotoState.Unavailable) {
            val fileName = assetPath.removePrefix("photos/")
            val arrived = fileName != assetPath && withContext(Dispatchers.IO) {
                PhotoDownloads.downloadedFile(context, fileName) != null
            }
            if (!arrived) return@LaunchedEffect
        }
        state = loadAssetPhotoBitmap(context, assetPath)?.let { PhotoState.Ok(it) } ?: PhotoState.Unavailable
    }
    return state
}

/** The loaded bitmap for a bundled asset photo, or null while loading / when unavailable. */
@Composable
internal fun rememberAssetPhotoBitmap(assetPath: String): ImageBitmap? =
    (rememberAssetPhoto(assetPath) as? PhotoState.Ok)?.bitmap

/**
 * A real photo of a planet or moon, at the bottom of its detail:
 * full width, square, rounded 16 dp corners like the other photos in the
 * app. Shown ONLY when the photo exists and loads — while loading or when
 * there is no photo, nothing is shown at all (no note, no empty frame):
 * the 3D sphere above stays the visual. EXCEPT while the photo is still
 * being downloaded (see [PhotoPlaceholder]): then the reserved space
 * is shown instead, and the photo appears when it arrives.
 *
 * The photo comes first from the copy downloaded on first launch and
 * only then from the bundled file (see [loadAssetPhotoBitmap]).
 *
 * Tap to expand (13.8.113, the user): the photo grows to the size of the
 * card; tap again and it shrinks back, directly, with no spring
 * (2026-12-13, the user: no spring anywhere on the chart).
 * Expanded, the photo is taller (2:3) as well as full
 * width, so it reads as the card's photo, not just a bigger square.
 *
 * The credit ("Foto: ...") sits BELOW the photo, WITHIN its limits —
 * aligned to the photo's edges, never extending past them
 * (13.8.113, the user — not overlaid inside the photo). The photo's
 * corners are rounded 16 dp, so its bottom edge starts 16 dp inside
 * its side edge: the credit is inset by the same 16 dp on both sides,
 * so its block spans exactly the photo's bottom edge — in the Kepler
 * portrait the credit started left of that edge. Small type (9 sp,
 * centred under the photo — 13.8.113 fix, the user),
 * see [DetailStyle.photoCreditStyle]). The credit line appears only when
 * the manifest has a credit for the file; the photo itself never waits
 * for the manifest.
 */
@Composable
private fun ObjectPhoto(assetPath: String) {
    val photo = rememberAssetPhoto(assetPath)
    val credits = rememberPhotoCredits()
    if (photo is PhotoState.Ok) {
        var expanded by remember(assetPath) { mutableStateOf(false) }
        androidx.compose.foundation.Image(
            bitmap = photo.bitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth()
                .aspectRatio(if (expanded) 2f / 3f else 1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { expanded = !expanded },
            contentScale = ContentScale.Crop,
        )
        credits?.get(assetPath.removePrefix("photos/"))?.let { credit ->
            Text(
                stringResource(R.string.a5chart_photo_credit, credit),
                style = DetailStyle.photoCreditStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
        return
    }
    // A foto ainda não está guardada e o download não terminou: o
    // espaço reservado fica no lugar da foto (ver PhotoPlaceholder).
    // Quando o download já terminou e mesmo assim não há foto, não há
    // nada a mostrar — como antes, nada é desenhado.
    val context = LocalContext.current
    // isPhotoPending stats the downloaded file: that is I/O and must
    // not run in composition (it ran on every recomposition of a
    // detail whose photo was not Ok). Checked on IO, rechecked when
    // a photo arrives or the package completes.
    val photosVersion = PhotoDownloads.version.value
    val photosComplete = PhotoDownloads.complete.value
    val pending by produceState(initialValue = false, assetPath, photosVersion, photosComplete) {
        value = withContext(Dispatchers.IO) { PhotoDownloads.isPhotoPending(context, assetPath) }
    }
    if (pending) {
        PhotoPlaceholder()
    }
}

/**
 * Space reserved for a real photo while it is still being downloaded
 * (see [dev.aetheria.ui.detail.PhotoDownloader]): the same square,
 * rounded 16 dp frame as the photo, muted surface, camera glyph and
 * "A baixar a foto…". It only ever appears once the bundled photos
 * are gone — today the bundled copy loads at once, so the photo is
 * Ok before this is reached, and the placeholder stays dormant.
 */
@Composable
private fun PhotoPlaceholder() {
    Box(
        modifier = Modifier.fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Rounded.PhotoCamera,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(32.dp),
            )
            Text(
                stringResource(R.string.a5chart_photo_downloading),
                style = DetailStyle.photoCreditStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- chart model

internal enum class ChartKind { STAR, MESSIER, PLANET, PLANET_MOON, MOON, SUN, SATELLITE, COMET, SHOWER, BLACK_HOLE, QUASAR, CONSTELLATION, CHICKEN }

/**
 * A request to centre the chart on an object and open its details.
 * [picked] is the EXACT object the user tapped (search result or Messier
 * row); null means "open the nearest drawn object within 5°" (fallback for
 * callers that only know RA/Dec). Carrying the object — instead of only
 * RA/Dec and letting the chart guess the nearest one in its stale
 * pre-centre model — is what makes a tap open the details every time:
 * the old guess found nothing whenever the object lay outside the viewport
 * the chart happened to show before centring, so the tap opened only the
 * chart, intermittently, depending on where the chart was pointing.
 */
internal data class ChartFocus(val raDeg: Double, val decDeg: Double, val picked: Picked? = null, val fromSearch: Boolean = false, val fromMessier: Boolean = false)

/** One level of the orbit-map stack (13.8.113, nested orbits): a
 *  planet's moon map, the Sun's Solar System map, or Earth's
 *  satellite map. The chart holds a stack of these, not one planet. */
internal sealed interface OrbitTarget {
    data class PlanetOrbit(val planet: Planet) : OrbitTarget
    data object SolarOrbit : OrbitTarget
    data object EarthOrbit : OrbitTarget
}

/** Whether the open detail belongs to [planet] (13.8.113): the planet
 *  itself or one of its moons — the only details that let the
 *  automatic orbit entry through (see onPanZoom). */
internal fun pickedIsOfPlanet(picked: Picked?, planet: Planet): Boolean = when (picked) {
    is Picked.Planet -> picked.state.planet == planet
    is Picked.PlanetMoon -> picked.planet == planet
    is Picked.PlanetMoonLiteral -> picked.planet == planet
    else -> false
}

/** The object a tap selected, with everything its detail view needs. */
internal sealed interface Picked {
    data class Star(val star: SkyChart.Star, val altitude: Double, val azimuth: Double) : Picked
    data class Planet(val state: PlanetState) : Picked
    data class Messier(val obj: DeepSky.MessierObject, val cat: MessierCatalog.MessierObject?, val altitude: Double, val azimuth: Double) : Picked
    data class Constellation(val constellation: DeepSky.Constellation, val figureStars: Int, val altitude: Double, val azimuth: Double) : Picked
    data class Moon(val state: Astro.MoonState, val day: Astro.MoonDay) : Picked
    /** A major moon of a planet: from the planet detail's moon list, or from the chart at strong zoom. */
    data class PlanetMoon(val moon: MajorMoon, val planet: dev.aetheria.data.Planet) : Picked
    /**
     * A major moon with no string resource (Amalthea: there is no XML
     * string for it, so its name and note ride as literal text). Same
     * detail as [PlanetMoon], same photo rules.
     */
    data class PlanetMoonLiteral(
        val name: String,
        val note: String,
        val diameterKm: Double,
        val orbitKm: Double,
        val periodDays: Double,
        val planet: dev.aetheria.data.Planet,
        val retrograde: Boolean = false,
    ) : Picked
    data class Sun(val raDeg: Double, val decDeg: Double, val altitude: Double, val azimuth: Double) : Picked
    /**
     * A confirmed exoplanet (NASA Exoplanet Archive, bundled): the only
     * two in the catalogue, Thestias (Pollux b) and Amateru (Ain b).
     * The host star carries the position and the distance; the planet
     * itself is a generic temperate world (see [ExoplanetDetail]).
     * Search only — the chart never draws exoplanets apart from their
     * host star.
     */
    data class Exoplanet(val host: SkyChart.Star, val planetName: String, val altitude: Double, val azimuth: Double) : Picked
    data class Satellite(val tracked: Satellites.Tracked, val fix: SatelliteLive.Fix?, val altitude: Double, val azimuth: Double) : Picked
    data class Comet(val state: Comets.CometState, val best: Comets.BestTonight) : Picked
    data class Shower(val shower: dev.aetheria.data.Shower, val peakDate: LocalDate, val altitude: Double, val azimuth: Double) : Picked
    data class BlackHole(val bh: SkyChart.BlackHole, val altitude: Double, val azimuth: Double) : Picked
    data class Quasar(val q: SkyChart.Quasar, val altitude: Double, val azimuth: Double) : Picked
    /** The Milky Way band / core: position is the galactic centre's current altitude/azimuth. */
    data class MilkyWay(val altitude: Double, val azimuth: Double) : Picked
    /** Earth: search only, never drawn on the chart — it has no geocentric RA/Dec. */
    data object Earth : Picked
    /** Ratomilton: a thank-you character, search only, never on the chart — the search screen opens his own detail itself. */
    data object Ratomilton : Picked
    /** A dwarf planet or asteroid: search only, never drawn on the chart. */
    data class SmallBody(val body: dev.aetheria.data.SmallBodies.SmallBody, val state: dev.aetheria.data.SmallBodies.SmallBodyState) : Picked
    /** A person of astronomy: search only, never on the chart. */
    data class Figure(val figure: dev.aetheria.data.Astronomers.Figure) : Picked
    /** A historic space object: search only, never on the chart. */
    data class Historic(val obj: dev.aetheria.data.HistoricObjects.HistoricObject) : Picked
    /** The hidden chicken (easter egg): chart only, never in the search. */
    data class Chicken(val raDeg: Double, val decDeg: Double) : Picked
}

internal data class ChartItem(
    val nx: Float,
    val ny: Float,
    val label: String?,
    val kind: ChartKind,
    val mag: Double,
    val belowHorizon: Boolean,
    val picked: Picked,
    /**
     * Tap radius in px for this item, proportional to its drawn radius
     * (see [touchRadiusPxFor]): the markers scale with the zoom, so a
     * fixed 56 px missed the Moon's visible edge at deep zoom and was
     * too generous when zoomed out. At least 28 px, so small markers
     * stay tappable.
     */
    val touchRadiusPx: Float = 28f,
    /**
     * Estrela suplementar (as da RA, ver [CHART_EXTRA_STARS]): um
     * pontinho simples até mag 5,0, sem o ×2 nem a cor/anéis das
     * estrelas brilhantes, e sem o corte de magnitude do desenho.
     * Só a carta cheia as desenha; a minicarta não as mostra.
     */
    val isExtraStar: Boolean = false,
)

/** Every drawn object, for the focus mechanism (independent of the viewport). */
internal data class ChartObject(val raDeg: Double, val decDeg: Double, val picked: Picked)

internal data class ChartModel(
    val items: List<ChartItem>,
    /** Constellation segments as polylines in normalised coords (great-circle interpolation). */
    val segments: List<List<Offset>>,
    val objects: List<ChartObject>,
    /** Milky Way band: the galactic equator (b = 0) as polylines in normalised coords. */
    val milkyWayBand: List<List<Offset>>,
    /** Milky Way core: the band section within ±45° of the galactic centre, brighter and denser. */
    val milkyWayCore: List<List<Offset>>,
    /** Screen position of the galactic centre in normalised coords, null when behind the camera. */
    val milkyWayCoreCenter: Offset?,
    /** Full band width in normalised units (band half-width 5° on the sky). */
    val bandWidthNorm: Float,
    /** Milky Way dust speckles: tiny faint stars along the band, in
     * normalised coords, each with a fixed size and alpha (seeded by
     * galactic longitude/latitude, so they stay put as the sky moves). */
    val milkyWaySpeckles: List<Speckle> = emptyList(),
    /** Galactic centre position (altitude/azimuth) at the model time. */
    val milkyWayPosition: Astro.Position,
    /** Field of view in degrees: the canvas scales every marker radius by
     * (90 / fovDeg) so a pinch-zoom is a real magnification — the stars
     * grow as the view narrows, instead of only spreading apart. */
    val fovDeg: Double = 90.0,
    /** Constellation stick figures, tagged per constellation, so a tap on
     * a figure opens that constellation (see the tap handler). The same
     * polylines also live untagged in [segments], for drawing. */
    val constellationFigures: List<ConstellationFigureHit> = emptyList(),
    /**
     * Band + core polylines together, for the tap handler: built once
     * per model instead of allocating a combined list on every tap.
     */
    val milkyWayCombined: List<List<Offset>> = emptyList(),
)

/** One constellation's stick figure as tap targets: its detail + its segment polylines in normalised coords. */
internal data class ConstellationFigureHit(
    val picked: Picked.Constellation,
    val polys: List<List<Offset>>,
    /**
     * Convex hull of the figure's stars, in the same normalised coords,
     * precomputed when the model is built: the tap handler used to
     * recompute it from scratch on every tap.
     */
    val hull: List<Offset> = emptyList(),
)

/** Tap distance to a constellation's figure segments that still counts as touching the figure. */
private const val CONSTELLATION_FIGURE_TAP_PX = 32f
/** Two markers count as the same dot on screen within this: a constellation
 * and its anchor star share the same RA/Dec, so they project to the same
 * pixel, while the nearest other catalogue star is 2.02° away (Sigma
 * Scorpii from Antares, ~47 px in portrait) — 4 px never confuses them.
 * Same value as the RA guard (AR_SAME_DOT_PX, private to SkyArScreen.kt). */
private const val CHART_SAME_DOT_PX = 4f

/** One dust speckle on the Milky Way band: position in normalised coords, dot radius and alpha. */
internal data class Speckle(val nx: Float, val ny: Float, val radius: Float, val alpha: Float)

/** Star-label density by zoom: wide shows only the brightest, zoomed in shows fainter ones. */
internal fun labelMagLimit(fovDeg: Double): Double = when {
    fovDeg >= 120.0 -> 1.5
    fovDeg >= 90.0 -> 2.0
    fovDeg >= 60.0 -> 2.5
    fovDeg >= 40.0 -> 3.0
    else -> 3.5
}

/**
 * Estrelas suplementares da carta (as da RA): as mesmas 1 518 estrelas
 * até mag 5,0 que a RA desenha (AR_EXTRA_STARS em SkyArScreen.kt),
 * aqui como [SkyChart.Star] — a mesma conversão que a RA faz em
 * AR_EXTRA_CHART_STARS, com os mesmos valores e na mesma ordem, para
 * a carta desenhar a mesma quantidade de estrelas que a RA. São os
 * factos do catálogo (Yale BSC 5.ª ed. via HYG v3.8); nada de novo
 * precisa de crédito. Não entram na busca nem nas figuras de
 * constelação. Na carta são pontinhos brancos simples, sem rótulo,
 * que crescem com o zoom (ver o desenho em SkyChartCanvas) e abrem
 * a mesma ficha das outras estrelas ao tocar.
 *
 * A lista é uma cópia dos dados da RA, não uma referência: a RA
 * guarda a sua como `private`, por isso a carta traz a sua própria
 * cópia — se a RA mudar, esta lista tem de ser regenerada a partir
 * dela (mesma ordem, mesmos valores).
 *
 * Dividida em 4 funções (e não um só `listOf`): as 1 518 entradas
 * num só inicializador estouravam o limite de 64 KB por método da
 * JVM (`MethodTooLargeException` no `<clinit>`). Cada função é um
 * método separado, bem abaixo do limite.
 */
private fun chartExtraStarsA(): List<SkyChart.Star> = listOf(
SkyChart.Star("3 Andromedae", 346.0455, 50.0521, 4.64, 176.7, "K0III", "Andromeda", null, null, 35.6),
SkyChart.Star("58 Andromedae", 32.1218, 37.8591, 4.78, 191.4, "A5IV-V", "Andromeda", null, null, 36.7),
SkyChart.Star("60 Andromedae", 33.3055, 44.2317, 4.84, 530.3, "K4III", "Andromeda", null, null, 266.9),
SkyChart.Star("65 Andromedae", 36.4059, 50.2786, 4.73, 369.4, "K4III", "Andromeda", null, null, 143.2),
SkyChart.Star("7 Andromedae", 348.1374, 49.4062, 4.53, 80.2, "F0V", "Andromeda", null, null, 8.12),
SkyChart.Star("8 Andromedae", 349.436, 49.0153, 4.82, 563.3, "M2III", "Andromeda", null, null, 306.8),
SkyChart.Star("Adhil", 20.5851, 45.5288, 4.87, 214.4, "K0III-IV", "Andromeda", null, null, 42.4),
SkyChart.Star("HR 483", 25.4457, 42.6134, 4.96, 41.5, "G2V", "Andromeda", null, null, 1.47),
SkyChart.Star("Nembus", 24.4981, 48.6282, 3.59, 177.2, "K3III", "Andromeda", null, null, 94.2),
SkyChart.Star("Titawin", 24.1995, 41.4055, 4.1, 44.0, "F8V", "Andromeda", null, null, 3.63),
SkyChart.Star("δ Andromedae", 9.8319, 30.861, 3.27, 105.5, "K3III", "Andromeda", null, null, 44.9),
SkyChart.Star("ε Andromedae", 9.639, 29.3118, 4.34, 163.8, "G5III", "Andromeda", null, null, 40.4),
SkyChart.Star("ζ Andromedae", 11.8347, 24.2672, 4.08, 189.2, "K1II", "Andromeda", null, null, 68.4),
SkyChart.Star("η Andromedae", 14.3017, 23.4176, 4.4, 229.7, "G8III-IV", "Andromeda", null, null, 75.1),
SkyChart.Star("θ Andromedae", 4.2729, 38.6816, 4.61, 308.9, "A2V", "Andromeda", null, null, 111.9),
SkyChart.Star("ι Andromedae", 354.5342, 43.2681, 4.29, 499.5, "B8V", "Andromeda", null, null, 392.6),
SkyChart.Star("κ Andromedae", 355.102, 44.3339, 4.15, 168.4, "B9IVn", "Andromeda", null, null, 50.8),
SkyChart.Star("λ Andromedae", 354.3908, 46.4582, 3.81, 86.1, "G8III-IV", "Andromeda", null, null, 18.2),
SkyChart.Star("μ Andromedae", 14.1883, 38.4993, 3.86, 129.7, "A5V", "Andromeda", null, null, 39.4),
SkyChart.Star("ν Andromedae", 12.4535, 41.0789, 4.53, 617.7, "B5V SB", "Andromeda", null, null, 481.7),
SkyChart.Star("ο Andromedae", 345.4803, 42.326, 3.62, 686.6, "B6pv SB", "Andromeda", null, null, 1377.0),
SkyChart.Star("π Andromedae", 9.2202, 33.7193, 4.34, 598.5, "B5V", "Andromeda", null, null, 538.5),
SkyChart.Star("σ Andromedae", 4.5819, 36.7852, 4.51, 134.8, "A2V", "Andromeda", null, null, 23.4),
SkyChart.Star("τ Andromedae", 25.1451, 40.577, 4.96, 712.1, "B8III", "Andromeda", null, null, 430.9),
SkyChart.Star("φ Andromedae", 17.3755, 47.2418, 4.26, 716.8, "B7III", "Andromeda", null, null, 831.8),
SkyChart.Star("ψ Andromedae", 356.5085, 46.4203, 4.97, 1003.6, "G5Ib", "Andromeda", null, null, 848.0),
SkyChart.Star("ω Andromedae", 21.9137, 45.4067, 4.83, 93.3, "F5IV", "Andromeda", null, null, 8.34),
SkyChart.Star("α Antliae", 156.7879, -31.0678, 4.28, 366.1, "K4III", "Antlia", null, null, 213.0),
SkyChart.Star("ε Antliae", 142.3113, -35.9513, 4.51, 710.6, "K3III", "Antlia", null, null, 649.2),
SkyChart.Star("θ Antliae", 146.0504, -27.7695, 4.78, 339.4, "A7V+", "Antlia", null, null, 115.5),
SkyChart.Star("ι Antliae", 164.1793, -37.1378, 4.6, 190.1, "K0III", "Antlia", null, null, 42.7),
SkyChart.Star("α Apodis", 221.9655, -79.0448, 3.83, 446.8, "K5III", "Apus", null, null, 480.0),
SkyChart.Star("β Apodis", 250.7719, -77.5174, 4.23, 157.0, "K0III", "Apus", null, null, 41.0),
SkyChart.Star("γ Apodis", 248.3641, -78.8971, 3.86, 156.3, "K0IV SB", "Apus", null, null, 57.1),
SkyChart.Star("δ¹ Apodis", 245.0868, -78.6957, 4.68, 762.0, "M5III", "Apus", null, null, 638.6),
SkyChart.Star("ζ Apodis", 260.498, -67.7707, 4.76, 297.3, "K1III", "Apus", null, null, 90.3),
SkyChart.Star("η Apodis", 214.5582, -81.0078, 4.89, 138.1, "A2m", "Apus", null, null, 17.3),
SkyChart.Star("101 Aquarii", 353.3193, -20.9145, 4.7, 293.6, "A0V", "Aquarius", null, null, 93.0),
SkyChart.Star("104 Aquarii", 355.4409, -17.8165, 4.82, 838.4, "G2Ib/II", "Aquarius", null, null, 679.2),
SkyChart.Star("3 Aquarii", 311.9343, -5.0277, 4.43, 585.6, "M3IIIvar", "Aquarius", null, null, 474.7),
SkyChart.Star("66 Aquarii", 340.8968, -18.8304, 4.68, 433.1, "K3III", "Aquarius", null, null, 206.3),
SkyChart.Star("86 Aquarii", 346.6702, -23.7431, 4.48, 216.3, "G8III", "Aquarius", null, null, 61.8),
SkyChart.Star("88 Aquarii", 347.3616, -21.1724, 3.68, 270.7, "K1III", "Aquarius", null, null, 202.3),
SkyChart.Star("89 Aquarii", 347.4787, -22.4576, 4.71, 504.1, "A3IV:", "Aquarius", null, null, 271.6),
SkyChart.Star("98 Aquarii", 350.7426, -20.1006, 3.96, 163.4, "K0III", "Aquarius", null, null, 57.0),
SkyChart.Star("99 Aquarii", 351.5116, -20.642, 4.38, 283.4, "K4III", "Aquarius", null, null, 116.4),
SkyChart.Star("Albali", 311.919, -9.4958, 3.78, 207.7, "A1V", "Aquarius", null, null, 108.7),
SkyChart.Star("Ancha", 334.2085, -7.7833, 4.17, 187.4, "G8III-IV", "Aquarius", null, null, 61.8),
SkyChart.Star("Bunda", 324.438, -7.8542, 4.68, 178.6, "A7V", "Aquarius", null, null, 35.1),
SkyChart.Star("Sadachbia", 335.4141, -1.3873, 3.86, 163.7, "A0V", "Aquarius", null, null, 62.7),
SkyChart.Star("Sadalmelik", 331.446, -0.3199, 2.95, 523.5, "G2Ib", "Aquarius", null, null, 1483.0),
SkyChart.Star("Sadalsuud", 322.8897, -5.5712, 2.9, 537.3, "G0Ib", "Aquarius", null, null, 1635.0),
SkyChart.Star("Skat", 343.6626, -15.8208, 3.27, 160.6, "A3V", "Aquarius", null, null, 103.8),
SkyChart.Star("ζ¹ Aquarii", 337.208, -0.02, 3.65, 91.9, "F3III-IV", "Aquarius", null, null, 24.0),
SkyChart.Star("η Aquarii", 338.8391, -0.1175, 4.04, 167.9, "B9IV-Vn", "Aquarius", null, null, 55.9),
SkyChart.Star("ι Aquarii", 331.6093, -13.8697, 4.29, 175.2, "B8V", "Aquarius", null, null, 48.3),
SkyChart.Star("λ Aquarii", 343.1536, -7.5796, 3.73, 385.1, "M2IIIvar", "Aquarius", null, null, 391.2),
SkyChart.Star("μ Aquarii", 313.1635, -8.9833, 4.73, 157.3, "A3m", "Aquarius", null, null, 26.0),
SkyChart.Star("ν Aquarii", 317.3985, -11.3717, 4.5, 159.3, "G8III", "Aquarius", null, null, 32.9),
SkyChart.Star("ο Aquarii", 330.8285, -2.1554, 4.74, 435.5, "B7IVe", "Aquarius", null, null, 197.3),
SkyChart.Star("π Aquarii", 336.3193, 1.3774, 4.8, 782.1, "B1Ve", "Aquarius", null, null, 602.0),
SkyChart.Star("σ Aquarii", 337.6617, -10.6779, 4.82, 289.7, "A0IVs", "Aquarius", null, null, 81.1),
SkyChart.Star("τ² Aquarii", 342.3979, -13.5926, 4.05, 317.6, "K5III", "Aquarius", null, null, 198.1),
SkyChart.Star("φ Aquarii", 348.5807, -6.049, 4.22, 202.1, "M2III", "Aquarius", null, null, 68.5),
SkyChart.Star("χ Aquarii", 349.2123, -7.7265, 4.93, 613.1, "M3III", "Aquarius", null, null, 328.1),
SkyChart.Star("ψ² Aquarii", 349.4759, -9.1825, 4.41, 401.7, "B5Vn", "Aquarius", null, null, 227.4),
SkyChart.Star("ψ³ Aquarii", 349.7403, -9.6107, 4.99, 261.6, "A0V", "Aquarius", null, null, 56.5),
SkyChart.Star("ψ¹ Aquarii", 348.9729, -9.0877, 4.24, 149.8, "K0III", "Aquarius", null, null, 37.0),
SkyChart.Star("ω² Aquarii", 355.6806, -14.5449, 4.49, 148.5, "B9V", "Aquarius", null, null, 28.9),
SkyChart.Star("ω¹ Aquarii", 354.9461, -14.2222, 4.97, 142.2, "A7IV", "Aquarius", null, null, 17.0),
SkyChart.Star("12 Aquilae", 285.4201, -5.7391, 4.02, 143.9, "K1IIIvar", "Aquila", null, null, 41.8),
SkyChart.Star("26 Aquilae", 290.1371, -5.4158, 4.98, 154.2, "G8III-IV", "Aquila", null, null, 19.8),
SkyChart.Star("69 Aquilae", 307.4125, -2.8855, 4.91, 199.9, "K2III", "Aquila", null, null, 35.5),
SkyChart.Star("70 Aquilae", 309.1818, -2.55, 4.91, 1299.4, "K5II", "Aquila", null, null, 1502.0),
SkyChart.Star("71 Aquilae", 309.5845, -1.1051, 4.31, 337.3, "G8III SB", "Aquila", null, null, 175.9),
SkyChart.Star("Libertas", 298.562, 8.4615, 4.71, 183.5, "K0III", "Aquila", null, null, 36.0),
SkyChart.Star("Okab", 286.3525, 13.8635, 2.99, 83.0, "A0Vn", "Aquila", null, null, 35.9),
SkyChart.Star("δ Aquilae", 291.3746, 3.1148, 3.36, 50.6, "F0IV", "Aquila", null, null, 9.51),
SkyChart.Star("ε Aquilae", 284.9057, 15.0683, 4.02, 154.9, "K2III", "Aquila", null, null, 48.5),
SkyChart.Star("η Aquilae", 298.1182, 1.0057, 3.87, 1382.0, "F6Ibv SB", "Aquila", null, null, 4426.0),
SkyChart.Star("θ Aquilae", 302.8262, -0.8215, 3.24, 286.4, "B9.5III", "Aquila", null, null, 339.5),
SkyChart.Star("ι Aquilae", 294.1803, -1.2866, 4.36, 391.1, "B5III", "Aquila", null, null, 225.7),
SkyChart.Star("κ Aquilae", 294.2227, -7.0275, 4.93, 1681.2, "B0.5III", "Aquila", null, null, 2468.0),
SkyChart.Star("λ Aquilae", 286.5623, -4.8826, 3.43, 123.7, "B9Vn", "Aquila", null, null, 53.2),
SkyChart.Star("μ Aquilae", 293.5223, 7.3789, 4.45, 107.6, "K3III", "Aquila", null, null, 15.7),
SkyChart.Star("ν Aquilae", 291.6295, 0.3386, 4.64, 2836.1, "F2Ib", "Aquila", null, null, 9179.0),
SkyChart.Star("ρ Aquilae", 303.5692, 15.1976, 4.94, 150.0, "A2V", "Aquila", null, null, 19.5),
SkyChart.Star("α Arae", 262.9604, -49.8761, 2.84, 267.3, "B2Vne", "Ara", null, null, 427.8),
SkyChart.Star("β Arae", 261.325, -55.5299, 2.84, 645.9, "K3Ib-II", "Ara", null, null, 2498.0),
SkyChart.Star("γ Arae", 261.3486, -56.3777, 3.31, 1113.2, "B1Ib", "Ara", null, null, 4813.0),
SkyChart.Star("δ Arae", 262.7748, -60.6838, 3.6, 197.9, "B8V", "Ara", null, null, 116.4),
SkyChart.Star("ε¹ Arae", 254.896, -53.1604, 4.06, 360.8, "K4III", "Ara", null, null, 253.3),
SkyChart.Star("ζ Arae", 254.6551, -55.9901, 3.12, 486.1, "K5III", "Ara", null, null, 1092.0),
SkyChart.Star("η Arae", 252.4464, -59.0414, 3.77, 299.2, "K5III", "Ara", null, null, 227.6),
SkyChart.Star("θ Arae", 271.6578, -50.0915, 3.65, 813.4, "B2Ib", "Ara", null, null, 1878.0),
SkyChart.Star("λ Arae", 265.0991, -49.4156, 4.76, 70.0, "F3IV", "Ara", null, null, 5.0),
SkyChart.Star("σ Arae", 263.915, -46.5057, 4.56, 378.4, "A0V", "Ara", null, null, 175.7),
SkyChart.Star("14 Arietis", 32.3555, 25.9399, 4.98, 288.6, "F2III", "Aries", null, null, 69.5),
SkyChart.Star("35 Arietis", 40.863, 27.7071, 4.65, 343.0, "B3V", "Aries", null, null, 132.9),
SkyChart.Star("Bharani", 42.4959, 27.2605, 3.61, 165.6, "B8Vn", "Aries", null, null, 80.8),
SkyChart.Star("Botein", 47.9073, 19.7267, 4.35, 169.7, "K2IIIvar", "Aries", null, null, 42.9),
SkyChart.Star("HR 999", 50.0848, 29.0485, 4.47, 542.7, "K2II-III", "Aries", null, null, 393.0),
SkyChart.Star("Lilii Borea", 41.9772, 29.2471, 4.52, 171.6, "K1III", "Aries", null, null, 37.5),
SkyChart.Star("Mesarthim", 28.3825, 19.2939, 3.88, 164.1, "A1p Si", "Aries", null, null, 61.8),
SkyChart.Star("Sheratan", 28.66, 20.808, 2.64, 58.7, "A5V", "Aries", null, null, 24.8),
SkyChart.Star("ε Arietis", 44.803, 21.3404, 4.63, 332.5, "A2Vs", "Aries", null, null, 127.3),
SkyChart.Star("ζ Arietis", 48.7254, 21.0444, 4.87, 262.2, "A1V", "Aries", null, null, 63.4),
SkyChart.Star("λ Arietis", 29.4822, 23.5961, 4.79, 128.8, "F0V", "Aries", null, null, 16.5),
SkyChart.Star("16 Aurigae", 79.544, 33.3716, 4.54, 232.3, "K3III", "Auriga", null, null, 67.5),
SkyChart.Star("2 Aurigae", 73.1583, 36.7032, 4.79, 601.8, "K3III", "Auriga", null, null, 359.7),
SkyChart.Star("63 Aurigae", 107.9138, 39.3205, 4.91, 485.4, "K4II-III", "Auriga", null, null, 209.5),
SkyChart.Star("9 Aurigae", 76.6693, 51.5977, 4.98, 85.7, "F0V", "Auriga", null, null, 6.13),
SkyChart.Star("Almaaz", 75.4922, 43.8233, 3.03, 2131.7, "F0Ia", "Auriga", null, null, 22845.0),
SkyChart.Star("Haedus", 76.6287, 41.2345, 3.18, 243.4, "B3V", "Auriga", null, null, 259.2),
SkyChart.Star("Hassaleh", 74.2484, 33.1661, 2.69, 493.4, "K3IIvar", "Auriga", null, null, 1673.0),
SkyChart.Star("Mahasim", 89.9303, 37.2126, 2.65, 165.6, "A0p Si", "Auriga", null, null, 195.5),
SkyChart.Star("Menkalinan", 89.8822, 44.9474, 1.9, 81.1, "A2V", "Auriga", null, null, 93.6),
SkyChart.Star("Saclateni", 75.6195, 41.0758, 3.69, 785.9, "K4II comp", "Auriga", null, null, 1690.0),
SkyChart.Star("δ Aurigae", 89.8817, 54.2847, 3.72, 126.0, "K0III", "Auriga", null, null, 42.3),
SkyChart.Star("κ Aurigae", 93.8446, 29.4981, 4.32, 177.0, "G8IIIvar", "Auriga", null, null, 48.0),
SkyChart.Star("λ Aurigae", 79.7849, 40.0991, 4.69, 41.2, "G0V", "Auriga", null, null, 1.85),
SkyChart.Star("μ Aurigae", 78.3572, 38.4845, 4.82, 153.0, "A4m", "Auriga", null, null, 22.6),
SkyChart.Star("ν Aurigae", 87.8725, 39.1485, 3.97, 230.3, "K0III", "Auriga", null, null, 112.2),
SkyChart.Star("ξ Aurigae", 88.7116, 55.7069, 4.96, 238.2, "A2V", "Auriga", null, null, 48.2),
SkyChart.Star("π Aurigae", 89.9838, 45.9367, 4.3, 751.5, "M3IIvar", "Auriga", null, null, 881.5),
SkyChart.Star("τ Aurigae", 87.2935, 39.1811, 4.51, 206.8, "G8III", "Auriga", null, null, 55.0),
SkyChart.Star("υ Aurigae", 87.7601, 37.3056, 4.72, 522.7, "M1III", "Auriga", null, null, 289.5),
SkyChart.Star("χ Aurigae", 83.182, 32.192, 4.71, null, "B5Iab", "Auriga", null, null, null),
SkyChart.Star("ψ² Aurigae", 99.8326, 42.4889, 4.8, 416.0, "K3III", "Auriga", null, null, 170.3),
SkyChart.Star("ψ¹ Aurigae", 96.2246, 49.2879, 4.92, null, "K5Iabvar", "Auriga", null, null, null),
SkyChart.Star("ψ⁷ Aurigae", 102.6915, 41.7812, 4.99, 378.8, "K3III", "Auriga", null, null, 118.6),
SkyChart.Star("ω Aurigae", 74.8142, 37.8902, 4.93, 170.5, "A1V", "Auriga", null, null, 25.4),
SkyChart.Star("12 Boötis", 212.5997, 25.0917, 4.82, 122.1, "F9IVw", "Boötes", null, null, 14.4),
SkyChart.Star("20 Boötis", 214.9385, 16.3069, 4.84, 187.0, "K3III", "Boötes", null, null, 33.2),
SkyChart.Star("31 Boötis", 220.4115, 8.1618, 4.86, 537.3, "G8IIIvar", "Boötes", null, null, 268.9),
SkyChart.Star("34 Boötis", 220.8557, 26.5279, 4.8, 704.4, "M3III", "Boötes", null, null, 488.4),
SkyChart.Star("44 Boötis", 225.9476, 47.6541, 4.83, 40.8, "G2V + G2V", "Boötes", null, null, 1.59),
SkyChart.Star("45 Boötis", 226.8252, 24.8692, 4.93, 63.8, "F5V", "Boötes", null, null, 3.55),
SkyChart.Star("6 Boötis", 207.4285, 21.2641, 4.92, 401.2, "K4III", "Boötes", null, null, 141.9),
SkyChart.Star("Alkalurops", 231.1227, 37.3772, 4.31, 113.1, "F0V", "Boötes", null, null, 19.8),
SkyChart.Star("HR 5361", 214.4993, 35.5095, 4.8, 233.5, "K1III", "Boötes", null, null, 53.7),
SkyChart.Star("HR 5385", 215.8446, 8.4466, 4.86, 215.0, "A0V", "Boötes", null, null, 43.1),
SkyChart.Star("HR 5475", 220.1815, 16.4183, 4.49, 305.7, "B9p MnHg", "Boötes", null, null, 122.3),
SkyChart.Star("HR 5774", 232.9458, 40.8993, 4.98, 388.3, "A5V", "Boötes", null, null, 125.8),
SkyChart.Star("Izar", 221.2468, 27.0742, 2.35, 202.6, "A0", "Boötes", null, null, 385.8),
SkyChart.Star("Muphrid", 208.6712, 18.3977, 2.68, 37.2, "G0IV", "Boötes", null, null, 9.59),
SkyChart.Star("Nekkar", 225.4865, 40.3906, 3.49, 225.2, "G8III", "Boötes", null, null, 166.9),
SkyChart.Star("Seginus", 218.0195, 38.3083, 3.04, 86.8, "A7IIIvar", "Boötes", null, null, 37.5),
SkyChart.Star("Xuange", 214.0961, 46.0883, 4.18, 99.0, "A0sh", "Boötes", null, null, 17.1),
SkyChart.Star("δ Boötis", 228.8756, 33.3148, 3.46, 121.8, "G8III", "Boötes", null, null, 50.2),
SkyChart.Star("ζ Boötis", 220.2873, 13.7283, 3.78, 175.7, "A3IVn", "Boötes", null, null, 77.8),
SkyChart.Star("θ Boötis", 216.2995, 51.8507, 4.04, 47.4, "F7V", "Boötes", null, null, 4.45),
SkyChart.Star("ι Boötis", 214.0416, 51.3672, 4.75, 94.8, "A9V", "Boötes", null, null, 9.26),
SkyChart.Star("κ² Boötis", 213.3708, 51.79, 4.53, 163.4, "A8IV", "Boötes", null, null, 33.7),
SkyChart.Star("ξ Boötis", 222.8474, 19.1005, 4.54, 21.9, "G8V + K4V", "Boötes", null, null, 0.6),
SkyChart.Star("ο Boötis", 221.3103, 16.9643, 4.6, 243.0, "K0III", "Boötes", null, null, 69.9),
SkyChart.Star("ρ Boötis", 217.9575, 30.3714, 3.57, 160.1, "K3III", "Boötes", null, null, 78.3),
SkyChart.Star("σ Boötis", 218.67, 29.7451, 4.47, 51.6, "F3Vwvar", "Boötes", null, null, 3.56),
SkyChart.Star("τ Boötis", 206.8157, 17.4569, 4.5, 50.9, "F7V", "Boötes", null, null, 3.37),
SkyChart.Star("υ Boötis", 207.3693, 15.7979, 4.05, 263.5, "K5IIIvar", "Boötes", null, null, 136.3),
SkyChart.Star("ψ Boötis", 226.1115, 26.9476, 4.52, 246.0, "K2III", "Boötes", null, null, 77.1),
SkyChart.Star("ω Boötis", 225.5271, 25.0081, 4.8, 371.5, "K4III", "Boötes", null, null, 135.9),
SkyChart.Star("α Caeli", 70.1406, -41.8638, 4.44, 65.8, "F2V", "Caelum", null, null, 5.93),
SkyChart.Star("γ¹ Caeli", 76.1016, -35.483, 4.55, 181.3, "K2III", "Caelum", null, null, 40.7),
SkyChart.Star("7 Camelopardalis", 74.3217, 53.7521, 4.43, 371.9, "A1V", "Camelopardalis", null, null, 191.4),
SkyChart.Star("HR 1035", 52.2672, 59.9403, 4.21, 1941.4, "B9Ia", "Camelopardalis", null, null, 6386.0),
SkyChart.Star("HR 1040", 52.4781, 58.8787, 4.55, 2508.9, "A0Ia SB:", "Camelopardalis", null, null, 7798.0),
SkyChart.Star("HR 1129", 56.5097, 63.345, 4.78, 991.4, "A3V", "Camelopardalis", null, null, 985.4),
SkyChart.Star("HR 1155", 57.3804, 65.526, 4.39, 795.5, "M1III", "Camelopardalis", null, null, 908.7),
SkyChart.Star("HR 1204", 59.356, 63.0723, 4.95, 360.8, "B9.5V", "Camelopardalis", null, null, 111.6),
SkyChart.Star("HR 1205", 59.2845, 61.1089, 4.99, 1462.6, "K3I-II", "Camelopardalis", null, null, 1767.0),
SkyChart.Star("HR 1242", 61.1132, 59.1555, 5.0, 2038.5, "F0II", "Camelopardalis", null, null, 3401.0),
SkyChart.Star("HR 2209", 94.7116, 69.3198, 4.76, 175.0, "A0Vn", "Camelopardalis", null, null, 31.3),
SkyChart.Star("HR 2527", 105.0162, 76.9774, 4.55, 183.7, "K4III", "Camelopardalis", null, null, 41.8),
SkyChart.Star("HR 2742", 112.7687, 82.4115, 4.92, 499.5, "M4IIIa", "Camelopardalis", null, null, 219.8),
SkyChart.Star("HR 985", 49.9969, 65.6523, 4.74, 762.0, "B2.5Vne", "Camelopardalis", null, null, 604.2),
SkyChart.Star("α Camelopardalis", 73.5125, 66.3427, 4.26, null, "O9.5Ia SB:", "Camelopardalis", null, null, null),
SkyChart.Star("β Camelopardalis", 75.8545, 60.4422, 4.03, 872.1, "G0Ib", "Camelopardalis", null, null, 1522.0),
SkyChart.Star("γ Camelopardalis", 57.5895, 71.3323, 4.59, 358.8, "A2IVn", "Camelopardalis", null, null, 153.7),
SkyChart.Star("Acubens", 134.6218, 11.8577, 4.26, 188.3, "A5m", "Cancer", null, null, 57.4),
SkyChart.Star("Asellus Australis", 131.1712, 18.1543, 3.94, 130.6, "K0III", "Cancer", null, null, 37.1),
SkyChart.Star("Asellus Borealis", 130.8215, 21.4685, 4.66, 181.2, "A1IV", "Cancer", null, null, 36.8),
SkyChart.Star("Tarf", 124.1288, 9.1855, 3.53, 303.4, "K4III", "Cancer", null, null, 291.9),
SkyChart.Star("Tegmine", 123.053, 17.6478, 4.67, 81.8, "G0V", "Cancer", null, null, 7.43),
SkyChart.Star("ι Cancri", 131.6743, 28.7599, 4.03, 331.1, "G8Iab:", "Cancer", null, null, 219.4),
SkyChart.Star("20 Canum Venaticorum", 199.3857, 40.5726, 4.72, 264.3, "F3III", "Canes Venatici", null, null, 74.0),
SkyChart.Star("24 Canum Venaticorum", 203.6137, 49.016, 4.68, 180.3, "A5V", "Canes Venatici", null, null, 35.7),
SkyChart.Star("25 Canum Venaticorum", 204.3652, 36.2949, 4.82, 198.6, "A7III", "Canes Venatici", null, null, 38.1),
SkyChart.Star("5 Canum Venaticorum", 186.0062, 51.5623, 4.76, 386.4, "G7III", "Canes Venatici", null, null, 152.5),
SkyChart.Star("Chara", 188.4362, 41.3575, 4.24, 27.5, "G0V", "Canes Venatici", null, null, 1.25),
SkyChart.Star("Cor Caroli", 194.0071, 38.3184, 2.89, 114.8, "A0spe", "Canes Venatici", null, null, 75.4),
SkyChart.Star("HR 4997", 198.429, 40.1529, 4.94, 459.4, "K0III", "Canes Venatici", null, null, 182.6),
SkyChart.Star("HR 5110", 203.6991, 37.1824, 4.91, 148.9, "F2IV SB", "Canes Venatici", null, null, 19.7),
SkyChart.Star("HR 5219", 207.9478, 34.4442, 4.76, 600.7, "K5III", "Canes Venatici", null, null, 368.5),
SkyChart.Star("15 Canis Majoris", 103.3871, -20.2243, 4.82, 1217.0, "B1Ib", "Canis Major", null, null, 1431.0),
SkyChart.Star("27 Canis Majoris", 108.5634, -26.3525, 4.42, 1734.9, "B3III", "Canis Major", null, null, 4203.0),
SkyChart.Star("29 Canis Majoris", 109.6682, -24.5587, 4.88, 1907.3, "O7f", "Canis Major", null, null, 3327.0),
SkyChart.Star("HR 2244", 93.937, -13.7184, 5.0, 407.7, "B9V", "Canis Major", null, null, 136.1),
SkyChart.Star("HR 2387", 97.964, -23.4184, 4.34, 1382.0, "B1III", "Canis Major", null, null, 2871.0),
SkyChart.Star("HR 2414", 98.7641, -22.9648, 4.54, 441.3, "A0III", "Canis Major", null, null, 243.7),
SkyChart.Star("HR 2429", 99.171, -19.2559, 3.95, 64.4, "K1III+", "Canis Major", null, null, 8.94),
SkyChart.Star("HR 2443", 99.4726, -18.2375, 4.42, 421.4, "K0II/III", "Canis Major", null, null, 248.0),
SkyChart.Star("HR 2450", 99.8197, -14.1458, 4.82, 988.4, "K2III", "Canis Major", null, null, 943.6),
SkyChart.Star("HR 2764", 109.1535, -23.3156, 4.83, 1418.1, "K4III", "Canis Major", null, null, 1925.0),
SkyChart.Star("HR 2766", 109.1458, -27.8812, 4.66, 405.2, "M2III", "Canis Major", null, null, 183.8),
SkyChart.Star("HR 2812", 110.5564, -19.0166, 4.94, 481.1, "B5II/III", "Canis Major", null, null, 200.3),
SkyChart.Star("Muliphein", 105.9396, -15.6333, 4.11, 441.9, "B8II", "Canis Major", null, null, 363.1),
SkyChart.Star("Nganurganity", 105.4298, -27.9348, 3.49, 1120.8, "K4III", "Canis Major", null, null, 4134.0),
SkyChart.Star("θ Canis Majoris", 103.5475, -12.0386, 4.08, 260.7, "K4III", "Canis Major", null, null, 129.9),
SkyChart.Star("ι Canis Majoris", 104.0343, -17.0542, 4.36, 2508.9, "B3Ib/II", "Canis Major", null, null, 9290.0),
SkyChart.Star("κ Canis Majoris", 102.4602, -32.5085, 3.5, 658.9, "B1.5IVne", "Canis Major", null, null, 1415.0),
SkyChart.Star("λ Canis Majoris", 97.0425, -32.5801, 4.47, 423.6, "B4V", "Canis Major", null, null, 239.4),
SkyChart.Star("μ Canis Majoris", 104.0277, -14.0434, 5.0, 1244.9, "B9.5V", "Canis Major", null, null, 1268.0),
SkyChart.Star("ο² Canis Majoris", 105.7561, -23.8333, 3.02, 2764.0, "B3Ia", "Canis Major", null, null, 38761.0),
SkyChart.Star("ο¹ Canis Majoris", 103.5331, -24.1842, 3.89, null, "K3Iab", "Canis Major", null, null, null),
SkyChart.Star("π Canis Majoris", 103.906, -20.1365, 4.66, 96.5, "F2IV/V", "Canis Major", null, null, 10.4),
SkyChart.Star("τ Canis Majoris", 109.677, -24.9544, 4.37, 2992.3, "O9Ib", "Canis Major", null, null, 13098.0),
SkyChart.Star("ω Canis Majoris", 108.7027, -26.7727, 4.01, 911.1, "B2IV/Ve", "Canis Major", null, null, 1692.0),
SkyChart.Star("6 Canis Minoris", 112.4491, 12.0066, 4.55, 572.2, "K2III", "Canis Minor", null, null, 405.9),
SkyChart.Star("Gomeisa", 111.7877, 8.2893, 2.89, 161.7, "B8Vvar", "Canis Minor", null, null, 149.4),
SkyChart.Star("HR 3145", 120.5664, 2.3346, 4.39, 254.0, "K2III", "Canis Minor", null, null, 92.6),
SkyChart.Star("γ Canis Minoris", 112.0408, 8.9255, 4.33, 318.2, "K3III SB", "Canis Minor", null, null, 153.6),
SkyChart.Star("ε Canis Minoris", 111.4121, 9.2761, 4.99, 1042.0, "G8III", "Canis Minor", null, null, 897.0),
SkyChart.Star("24 Capricorni", 316.782, -25.0059, 4.49, 456.2, "K5/M0III", "Capricornus", null, null, 272.4),
SkyChart.Star("36 Capricorni", 322.1808, -21.8072, 4.5, 171.1, "K0III", "Capricornus", null, null, 38.0),
SkyChart.Star("Algedi", 304.5136, -12.5449, 3.58, 105.8, "G6/G8III", "Capricornus", null, null, 33.9),
SkyChart.Star("Alshat", 305.1659, -12.7591, 4.77, 253.2, "B9IV", "Capricornus", null, null, 64.9),
SkyChart.Star("Dabih", 305.2528, -14.7814, 3.05, 326.8, "A5:n", "Capricornus", null, null, 526.7),
SkyChart.Star("Deneb Algedi", 326.7602, -16.1273, 2.85, 38.7, "A5mF2 (IV)", "Capricornus", null, null, 8.89),
SkyChart.Star("Nashira", 325.0227, -16.6623, 3.69, 157.0, "A7III:mp", "Capricornus", null, null, 67.5),
SkyChart.Star("α¹ Capricorni", 304.4119, -12.5082, 4.3, 569.2, "G3Ib", "Capricornus", null, null, 505.4),
SkyChart.Star("ε Capricorni", 324.2701, -19.466, 4.51, 1055.5, "B3V:p", "Capricornus", null, null, 1432.0),
SkyChart.Star("ζ Capricorni", 321.6668, -22.4113, 3.77, 385.5, "G4Ibp", "Capricornus", null, null, 377.7),
SkyChart.Star("η Capricorni", 316.1013, -19.855, 4.82, 161.5, "A5V", "Capricornus", null, null, 25.2),
SkyChart.Star("θ Capricorni", 316.4868, -17.2329, 4.08, 162.2, "A1V", "Capricornus", null, null, 50.3),
SkyChart.Star("ι Capricorni", 320.5616, -16.8345, 4.28, 196.7, "G8III", "Capricornus", null, null, 61.5),
SkyChart.Star("κ Capricorni", 325.6646, -18.8663, 4.72, 294.1, "G8III", "Capricornus", null, null, 91.6),
SkyChart.Star("ρ Capricorni", 307.2151, -17.8137, 4.77, 98.7, "F3V", "Capricornus", null, null, 9.86),
SkyChart.Star("ψ Capricorni", 311.5239, -25.2709, 4.13, 47.9, "F5V", "Capricornus", null, null, 4.18),
SkyChart.Star("ω Capricorni", 312.9554, -26.9191, 4.12, 842.8, "K4III", "Capricornus", null, null, 1307.0),
SkyChart.Star("Aspidiske", 139.2726, -59.2752, 2.21, 765.6, "A8Ib", "Carina", null, null, 6269.0),
SkyChart.Star("Avior", 125.6285, -59.5095, 1.86, 605.1, "K3III+B2V", "Carina", null, null, 5405.0),
SkyChart.Star("HR 2435", 98.7441, -52.9756, 4.35, 1364.7, "B9III", "Carina", null, null, 2775.0),
SkyChart.Star("HR 2554", 102.4638, -53.6224, 4.41, 544.5, "G6II", "Carina", null, null, 418.0),
SkyChart.Star("HR 2934", 113.9155, -52.5338, 4.93, 392.5, "K3III", "Carina", null, null, 134.5),
SkyChart.Star("HR 3159", 120.0832, -63.5675, 4.81, 499.5, "B3V", "Carina", null, null, 243.2),
SkyChart.Star("HR 3220", 122.2532, -61.3024, 4.74, 65.2, "F5V", "Carina", null, null, 4.42),
SkyChart.Star("HR 3414", 128.832, -58.0092, 4.84, 222.0, "K0III", "Carina", null, null, 46.8),
SkyChart.Star("HR 3457", 130.1543, -59.761, 4.31, 1443.2, "B1.5III", "Carina", null, null, 3218.0),
SkyChart.Star("HR 3498", 131.6773, -56.7698, 4.5, 605.1, "B3Vne", "Carina", null, null, 475.1),
SkyChart.Star("HR 3571", 133.7619, -60.6446, 3.84, 319.8, "B8III", "Carina", null, null, 243.7),
SkyChart.Star("HR 3582", 134.2434, -59.2293, 4.93, 673.9, "B2IV-V", "Carina", null, null, 396.6),
SkyChart.Star("HR 3642", 136.4099, -70.5385, 4.66, 967.8, "B2IVe", "Carina", null, null, 1049.0),
SkyChart.Star("HR 3643", 136.2868, -72.6027, 4.47, 400.7, "F6II-III", "Carina", null, null, 214.2),
SkyChart.Star("HR 3659", 137.7421, -58.9669, 3.43, 446.8, "B2IV", "Carina", null, null, 693.7),
SkyChart.Star("HR 3663", 137.8198, -62.317, 3.96, 542.7, "B3IV", "Carina", null, null, 628.6),
SkyChart.Star("HR 3696", 139.0504, -57.5415, 4.34, 488.3, "M1III", "Carina", null, null, 358.4),
SkyChart.Star("HR 3728", 140.2368, -62.4046, 4.79, 233.6, "G6III", "Carina", null, null, 54.3),
SkyChart.Star("HR 3825", 143.6111, -59.2298, 4.08, 1325.8, "B5II", "Carina", null, null, 3357.0),
SkyChart.Star("HR 3856", 144.8376, -61.3281, 4.51, 225.7, "B9V", "Carina", null, null, 65.5),
SkyChart.Star("HR 3884", 146.3118, -62.5079, 3.69, 1560.6, "G5Iab/Ib", "Carina", null, null, 6662.0),
SkyChart.Star("HR 4050", 154.2708, -61.3323, 3.39, 657.6, "K3II", "Carina", null, null, 1560.0),
SkyChart.Star("HR 4089", 155.7424, -66.9015, 4.97, 401.7, "B8V", "Carina", null, null, 135.8),
SkyChart.Star("HR 4102", 156.0989, -74.0316, 3.99, 52.9, "F2IV", "Carina", null, null, 5.81),
SkyChart.Star("HR 4110", 156.852, -57.6388, 4.65, null, "A6Ia", "Carina", null, null, null),
SkyChart.Star("HR 4114", 156.9697, -58.7394, 3.81, 1342.2, "F2II", "Carina", null, null, 4414.0),
SkyChart.Star("HR 4138", 157.5837, -71.9928, 4.72, 260.5, "A2III", "Carina", null, null, 71.9),
SkyChart.Star("HR 4140", 158.0061, -61.6853, 3.3, 483.2, "B4Vne", "Carina", null, null, 914.5),
SkyChart.Star("HR 4142", 157.7586, -73.2215, 4.94, 1032.1, "K4/K5III", "Carina", null, null, 922.1),
SkyChart.Star("HR 4159", 158.8971, -57.5576, 4.45, 1177.5, "K3/K4II", "Carina", null, null, 1885.0),
SkyChart.Star("HR 4177", 159.6875, -59.183, 4.69, 2346.4, "K4/K5III:", "Carina", null, null, 5998.0),
SkyChart.Star("HR 4196", 160.5589, -64.4664, 4.76, 453.6, "B3V", "Carina", null, null, 210.1),
SkyChart.Star("HR 4200", 160.8846, -60.5666, 4.58, 1140.4, "K3Ib", "Carina", null, null, 1567.0),
SkyChart.Star("HR 4205", 161.0289, -63.9611, 4.8, 491.9, "B5Vn", "Carina", null, null, 238.1),
SkyChart.Star("HR 4222", 161.7135, -64.3835, 4.87, 480.3, "B3IV", "Carina", null, null, 213.0),
SkyChart.Star("HR 4257", 163.3734, -58.8532, 3.78, 95.0, "K0III-IV", "Carina", null, null, 22.7),
SkyChart.Star("HR 4325", 166.6352, -62.4241, 4.62, 398.2, "G8III", "Carina", null, null, 184.3),
SkyChart.Star("HR 4337", 167.1475, -58.975, 3.93, null, "G0Ia0", "Carina", null, null, null),
SkyChart.Star("HR 4352", 168.1501, -60.3176, 4.59, null, "A6Ia", "Carina", null, null, null),
SkyChart.Star("Miaplacidus", 138.3006, -69.7172, 1.67, 113.2, "A2IV", "Carina", null, null, 225.3),
SkyChart.Star("θ Carinae", 160.7392, -64.3945, 2.74, 455.5, "B0Vp", "Carina", null, null, 1361.0),
SkyChart.Star("υ Carinae", 146.7755, -65.072, 2.92, 1436.8, "A9", "Carina", null, null, 11482.0),
SkyChart.Star("χ Carinae", 119.1947, -52.9824, 3.46, 454.9, "B3IVp", "Carina", null, null, 699.5),
SkyChart.Star("ω Carinae", 153.4344, -70.0379, 3.29, 341.9, "B8III", "Carina", null, null, 462.2),
SkyChart.Star("1 Cassiopeiae", 346.6534, 59.4198, 4.84, 1128.6, "B0.5IV", "Cassiopeia", null, null, 1209.0),
SkyChart.Star("4 Cassiopeiae", 351.2094, 62.2828, 4.96, 785.9, "M1III", "Cassiopeia", null, null, 524.8),
SkyChart.Star("48 Cassiopeiae", 30.4897, 70.907, 4.49, 115.0, "A3IV", "Cassiopeia", null, null, 17.3),
SkyChart.Star("50 Cassiopeiae", 30.859, 72.4213, 3.95, 157.1, "A2V", "Cassiopeia", null, null, 53.2),
SkyChart.Star("Achird", 12.2739, 57.8152, 3.46, 19.4, "G0V SB", "Cassiopeia", null, null, 1.28),
SkyChart.Star("Castula", 14.1665, 59.1811, 4.62, 199.9, "G8III-IV", "Cassiopeia", null, null, 46.4),
SkyChart.Star("Fulu", 9.2428, 53.8969, 3.69, 593.0, "B2IV", "Cassiopeia", null, null, 962.1),
SkyChart.Star("HR 244", 13.2677, 61.124, 4.8, 61.1, "F8V", "Cassiopeia", null, null, 3.68),
SkyChart.Star("HR 8926", 352.508, 58.5489, 4.89, 621.2, "B3IV", "Cassiopeia", null, null, 349.6),
SkyChart.Star("HR 932", 47.9844, 74.3937, 4.85, 165.4, "A2Vnn", "Cassiopeia", null, null, 25.7),
SkyChart.Star("θ Cassiopeiae", 17.7753, 55.1499, 4.34, 133.6, "A7Vvar", "Cassiopeia", null, null, 26.8),
SkyChart.Star("ι Cassiopeiae", 37.2666, 67.4025, 4.46, 132.9, "A5p Sr", "Cassiopeia", null, null, 23.8),
SkyChart.Star("κ Cassiopeiae", 8.25, 62.9318, 4.17, null, "B1Ia", "Cassiopeia", null, null, null),
SkyChart.Star("λ Cassiopeiae", 7.9431, 54.5223, 4.74, 377.5, "B8Vn", "Cassiopeia", null, null, 148.2),
SkyChart.Star("ν Cassiopeiae", 12.2084, 50.9682, 4.9, 411.8, "B9III", "Cassiopeia", null, null, 152.2),
SkyChart.Star("ξ Cassiopeiae", 10.5162, 50.5125, 4.8, 1430.5, "B2.5V", "Cassiopeia", null, null, 2014.0),
SkyChart.Star("ο Cassiopeiae", 11.1813, 48.2844, 4.48, 702.9, "B5III", "Cassiopeia", null, null, 652.8),
SkyChart.Star("π Cassiopeiae", 10.867, 47.0245, 4.95, 175.1, "A5V", "Cassiopeia", null, null, 26.3),
SkyChart.Star("ρ Cassiopeiae", 358.596, 57.4994, 4.51, null, "F8Iavar", "Cassiopeia", null, null, null),
SkyChart.Star("σ Cassiopeiae", 359.7522, 55.7549, 4.88, null, "B1V", "Cassiopeia", null, null, null),
SkyChart.Star("τ Cassiopeiae", 356.7643, 58.652, 4.88, 173.9, "K1III", "Cassiopeia", null, null, 27.7),
SkyChart.Star("υ¹ Cassiopeiae", 13.7507, 58.9727, 4.83, 328.5, "K2III", "Cassiopeia", null, null, 103.3),
SkyChart.Star("φ Cassiopeiae", 20.0205, 58.2316, 4.95, null, "F0Ia", "Cassiopeia", null, null, null),
SkyChart.Star("χ Cassiopeiae", 23.4829, 59.232, 4.68, 208.1, "K0III", "Cassiopeia", null, null, 47.6),
SkyChart.Star("ψ Cassiopeiae", 21.4831, 68.13, 4.72, 195.1, "K0III", "Cassiopeia", null, null, 40.3),
SkyChart.Star("ω Cassiopeiae", 29.0001, 68.6852, 4.97, 701.4, "B8III", "Cassiopeia", null, null, 414.2),
SkyChart.Star("1 Centauri", 206.4221, -33.0437, 4.23, 63.3, "F3V", "Centaurus", null, null, 6.66),
SkyChart.Star("2 Centauri", 207.3614, -34.4508, 4.19, 183.0, "M5III", "Centaurus", null, null, 57.8),
SkyChart.Star("3 Centauri", 207.9567, -32.9941, 4.32, 343.7, "B5", "Centaurus", null, null, 181.0),
SkyChart.Star("4 Centauri", 208.3023, -31.9276, 4.75, 637.0, "B4IV", "Centaurus", null, null, 418.4),
SkyChart.Star("HR 4396", 170.8029, -36.1648, 5.0, 1055.5, "K4III", "Centaurus", null, null, 912.0),
SkyChart.Star("HR 4460", 173.6903, -54.2641, 4.62, 426.3, "B9V", "Centaurus", null, null, 211.3),
SkyChart.Star("HR 4499", 175.2235, -62.0901, 4.93, 888.7, "G3Ib", "Centaurus", null, null, 689.9),
SkyChart.Star("HR 4511", 175.88, -62.4894, 5.0, null, "F9Ia", "Centaurus", null, null, null),
SkyChart.Star("HR 4522", 176.6285, -61.1784, 4.11, 389.7, "G0II", "Centaurus", null, null, 282.1),
SkyChart.Star("HR 4523", 176.6306, -40.5004, 4.89, 30.1, "G3/G5V", "Centaurus", null, null, 0.82),
SkyChart.Star("HR 4537", 177.4212, -63.7885, 4.3, 595.2, "B3V", "Centaurus", null, null, 552.6),
SkyChart.Star("HR 4546", 177.7863, -45.1735, 4.47, 433.1, "K4III", "Centaurus", null, null, 250.3),
SkyChart.Star("HR 4618", 182.0218, -50.6613, 4.46, 438.4, "B2IIIne", "Centaurus", null, null, 258.7),
SkyChart.Star("HR 4732", 186.6324, -51.4506, 4.82, 448.0, "B3Vn", "Centaurus", null, null, 193.9),
SkyChart.Star("HR 4817", 189.9689, -39.9873, 4.63, 364.8, "B8II/III", "Centaurus", null, null, 153.2),
SkyChart.Star("HR 4831", 190.6479, -48.8131, 4.66, 190.6, "K0III", "Centaurus", null, null, 40.7),
SkyChart.Star("HR 4874", 192.6715, -33.9993, 4.9, 400.2, "B9V", "Centaurus", null, null, 143.7),
SkyChart.Star("HR 4888", 193.2789, -48.9433, 4.33, 294.4, "K3/K4III", "Centaurus", null, null, 131.5),
SkyChart.Star("HR 4889", 193.3591, -40.1789, 4.25, 148.6, "A4IV", "Centaurus", null, null, 36.1),
SkyChart.Star("HR 4933", 195.8888, -49.5273, 4.83, 220.5, "A0V", "Centaurus", null, null, 46.6),
SkyChart.Star("HR 4940", 196.5696, -48.4633, 4.71, 390.1, "B5V", "Centaurus", null, null, 162.8),
SkyChart.Star("HR 4942", 196.7277, -49.9062, 4.27, 467.3, "B1.5V", "Centaurus", null, null, 350.3),
SkyChart.Star("HR 4975", 198.0734, -59.9206, 4.58, 378.8, "B8V", "Centaurus", null, null, 173.0),
SkyChart.Star("HR 4979", 198.0135, -37.803, 4.85, 67.4, "G3V", "Centaurus", null, null, 4.27),
SkyChart.Star("HR 4989", 198.5637, -59.1032, 4.9, 59.4, "F7IV", "Centaurus", null, null, 3.16),
SkyChart.Star("HR 5035", 200.6582, -60.9884, 4.52, 354.5, "B3V", "Centaurus", null, null, 160.1),
SkyChart.Star("HR 5041", 201.0019, -64.5357, 4.52, 260.3, "G5III-IV", "Centaurus", null, null, 86.3),
SkyChart.Star("HR 5089", 202.7611, -39.4073, 3.9, 906.0, "G8II/III", "Centaurus", null, null, 1850.0),
SkyChart.Star("HR 5141", 205.4366, -54.5594, 4.99, 271.3, "B8Vn+", "Centaurus", null, null, 60.8),
SkyChart.Star("HR 5172", 206.6641, -51.4328, 4.64, 262.6, "G8/K0III", "Centaurus", null, null, 78.6),
SkyChart.Star("HR 5241", 209.4121, -63.6867, 4.71, 209.6, "K4III", "Centaurus", null, null, 47.0),
SkyChart.Star("HR 5297", 212.4786, -53.4389, 4.74, 182.4, "G8III", "Centaurus", null, null, 34.6),
SkyChart.Star("HR 5358", 215.0814, -56.3865, 4.3, 1226.2, "B6Ib", "Centaurus", null, null, 2346.0),
SkyChart.Star("HR 5371", 215.6546, -58.4591, 4.76, 383.3, "G8/K1 + F/G", "Centaurus", null, null, 150.0),
SkyChart.Star("HR 5378", 215.7593, -39.5118, 4.41, 457.4, "B2V", "Centaurus", null, null, 295.1),
SkyChart.Star("HR 5471", 220.49, -37.7935, 4.01, 339.0, "B2.5V", "Centaurus", null, null, 234.2),
SkyChart.Star("HR 5485", 220.9144, -35.1737, 4.06, 209.5, "K3III", "Centaurus", null, null, 85.4),
SkyChart.Star("HR 5489", 221.2467, -35.1918, 4.92, 214.3, "A0V", "Centaurus", null, null, 40.5),
SkyChart.Star("δ Centauri", 182.0897, -50.7224, 2.58, 415.0, "B2IVne", "Centaurus", null, null, 1310.0),
SkyChart.Star("ε Centauri", 204.9719, -53.4664, 2.29, 427.5, "B1III", "Centaurus", null, null, 1815.0),
SkyChart.Star("ζ Centauri", 208.885, -47.2884, 2.55, 381.9, "B2.5IV", "Centaurus", null, null, 1141.0),
SkyChart.Star("η Centauri", 218.8768, -42.1578, 2.33, 305.7, "B1Vn + A", "Centaurus", null, null, 894.5),
SkyChart.Star("ι Centauri", 200.1494, -36.7123, 2.75, 58.8, "A2V", "Centaurus", null, null, 22.5),
SkyChart.Star("κ Centauri", 224.7904, -42.1042, 3.13, 383.3, "B2IV", "Centaurus", null, null, 673.0),
SkyChart.Star("λ Centauri", 173.9454, -63.0198, 3.11, 419.8, "B9II:", "Centaurus", null, null, 822.6),
SkyChart.Star("μ Centauri", 207.4041, -42.4737, 3.47, 505.7, "B2IV-Ve", "Centaurus", null, null, 856.6),
SkyChart.Star("ν Centauri", 207.3762, -41.6877, 3.41, 436.6, "B2IV", "Centaurus", null, null, 674.8),
SkyChart.Star("π Centauri", 170.2518, -54.491, 3.9, 357.6, "B5Vn", "Centaurus", null, null, 288.4),
SkyChart.Star("ρ Centauri", 182.913, -52.3685, 3.97, 378.8, "B3V", "Centaurus", null, null, 303.4),
SkyChart.Star("σ Centauri", 187.01, -50.2306, 3.91, 411.8, "B3V", "Centaurus", null, null, 378.8),
SkyChart.Star("τ Centauri", 189.4259, -48.5413, 3.85, 131.2, "A2V", "Centaurus", null, null, 40.7),
SkyChart.Star("υ² Centauri", 210.4312, -45.6034, 4.34, 1269.1, "F6II", "Centaurus", null, null, 2421.0),
SkyChart.Star("υ¹ Centauri", 209.6698, -44.8036, 3.87, 427.5, "B2IV-V", "Centaurus", null, null, 423.4),
SkyChart.Star("φ Centauri", 209.5678, -42.1008, 3.83, 525.2, "B2IV", "Centaurus", null, null, 663.7),
SkyChart.Star("χ Centauri", 211.5115, -41.1796, 4.36, 510.4, "B2V", "Centaurus", null, null, 384.4),
SkyChart.Star("ψ Centauri", 215.1393, -37.8853, 4.05, 258.9, "A0IV", "Centaurus", null, null, 131.6),
SkyChart.Star("11 Cephei", 325.4798, 71.3114, 4.55, 182.4, "K0III", "Cepheus", null, null, 41.2),
SkyChart.Star("24 Cephei", 332.4516, 72.3412, 4.79, 394.4, "G8III", "Cepheus", null, null, 154.5),
SkyChart.Star("9 Cephei", 324.4801, 62.0819, 4.76, null, "B2Ib", "Cepheus", null, null, null),
SkyChart.Star("Alderamin", 319.6445, 62.5856, 2.45, 49.0, "A7IV-V", "Cepheus", null, null, 20.6),
SkyChart.Star("Alfirk", 322.1649, 70.5607, 3.23, 685.2, "B2IIIv SB", "Cepheus", null, null, 1962.0),
SkyChart.Star("Errai", 354.8373, 77.6323, 3.21, 46.0, "K1IV", "Cepheus", null, null, 9.0),
SkyChart.Star("HR 285", 17.1842, 86.2571, 4.24, 280.2, "K2II-III", "Cepheus", null, null, 129.4),
SkyChart.Star("HR 7955", 311.3382, 57.5797, 4.52, 89.0, "F8IV-V", "Cepheus", null, null, 10.1),
SkyChart.Star("HR 8702", 341.8707, 83.1538, 4.77, 313.3, "K3III", "Cepheus", null, null, 99.4),
SkyChart.Star("HR 8748", 343.6018, 84.3462, 4.7, 355.7, "K4III", "Cepheus", null, null, 136.5),
SkyChart.Star("Kurhah", 330.947, 64.628, 4.26, 96.5, "Am", "Cepheus", null, null, 15.1),
SkyChart.Star("δ Cephei", 337.2927, 58.4152, 4.07, 865.1, "G2Ibvar", "Cepheus", null, null, 1443.0),
SkyChart.Star("ε Cephei", 333.7582, 57.0436, 4.18, 85.4, "F0IV", "Cepheus", null, null, 12.7),
SkyChart.Star("ζ Cephei", 332.7136, 58.2013, 3.39, 836.3, "K1Ibv SB", "Cepheus", null, null, 2523.0),
)

private fun chartExtraStarsB(): List<SkyChart.Star> = listOf(
SkyChart.Star("η Cephei", 311.3222, 61.8388, 3.41, 46.5, "K0IV", "Cepheus", null, null, 7.66),
SkyChart.Star("θ Cephei", 307.3952, 62.9941, 4.21, 136.5, "A7III", "Cepheus", null, null, 31.6),
SkyChart.Star("ι Cephei", 342.4203, 66.2004, 3.5, 115.3, "K0III", "Cepheus", null, null, 43.3),
SkyChart.Star("κ Cephei", 302.2222, 77.7114, 4.38, 314.8, "B9III", "Cepheus", null, null, 143.6),
SkyChart.Star("μ Cephei", 325.8769, 58.78, 4.23, null, "M2Ia", "Cepheus", null, null, null),
SkyChart.Star("ν Cephei", 326.3622, 61.1208, 4.25, null, "A2Iavar", "Cepheus", null, null, null),
SkyChart.Star("ο Cephei", 349.656, 68.1114, 4.75, 203.1, "K0III", "Cepheus", null, null, 42.5),
SkyChart.Star("π Cephei", 346.9743, 75.3875, 4.41, 246.7, "G2III", "Cepheus", null, null, 85.8),
SkyChart.Star("2 Ceti", 0.935, -17.336, 4.55, 272.3, "B9IVn", "Cetus", null, null, 91.9),
SkyChart.Star("20 Ceti", 13.2521, -1.1443, 4.78, 586.6, "M0III", "Cetus", null, null, 345.1),
SkyChart.Star("3 Ceti", 1.1255, -10.5095, 4.99, 2090.7, "K3Ibvar", "Cetus", null, null, 3611.0),
SkyChart.Star("46 Ceti", 21.4051, -14.5988, 4.9, 287.6, "K2III", "Cetus", null, null, 74.3),
SkyChart.Star("56 Ceti", 29.1675, -22.5268, 4.92, 353.0, "K3III", "Cetus", null, null, 109.8),
SkyChart.Star("6 Ceti", 2.8161, -15.468, 4.89, 61.1, "F5V", "Cetus", null, null, 3.39),
SkyChart.Star("7 Ceti", 3.6601, -18.9329, 4.44, 447.4, "M1III", "Cetus", null, null, 274.4),
SkyChart.Star("Baten Kaitos", 27.8651, -10.335, 3.74, 235.0, "K2III", "Cetus", null, null, 144.3),
SkyChart.Star("Diphda", 10.8973, -17.9866, 2.04, 96.3, "K0III", "Cetus", null, null, 116.1),
SkyChart.Star("HR 500", 25.6813, -3.6902, 4.98, 1190.4, "K3II-III", "Cetus", null, null, 1181.0),
SkyChart.Star("HR 649", 33.25, 8.8467, 4.36, 383.3, "G8II:", "Cetus", null, null, 216.8),
SkyChart.Star("HR 718", 37.0398, 8.4601, 4.3, 193.1, "B9III", "Cetus", null, null, 58.2),
SkyChart.Star("Kaffaljidhma", 40.8252, 3.2358, 3.47, 79.6, "A3V", "Cetus", null, null, 21.2),
SkyChart.Star("Menkar", 45.5699, 4.0897, 2.54, 249.2, "M2III", "Cetus", null, null, 489.8),
SkyChart.Star("δ Ceti", 39.8707, 0.3285, 4.08, 649.7, "B2IV", "Cetus", null, null, 806.1),
SkyChart.Star("ε Ceti", 39.891, -11.8722, 4.83, 70.1, "F5V", "Cetus", null, null, 4.7),
SkyChart.Star("η Ceti", 17.1475, -10.1823, 3.46, 123.9, "K2III", "Cetus", null, null, 52.0),
SkyChart.Star("θ Ceti", 21.0058, -8.1833, 3.6, 113.8, "K0III", "Cetus", null, null, 38.5),
SkyChart.Star("ι Ceti", 4.857, -8.8239, 3.56, 274.5, "K2III", "Cetus", null, null, 232.5),
SkyChart.Star("κ¹ Ceti", 49.8404, 3.3702, 4.84, 29.8, "G5Vvar", "Cetus", null, null, 0.84),
SkyChart.Star("λ Ceti", 44.9288, 8.9074, 4.71, 576.2, "B6III", "Cetus", null, null, 355.1),
SkyChart.Star("μ Ceti", 41.2356, 10.1141, 4.27, 84.1, "F1III-IV", "Cetus", null, null, 11.3),
SkyChart.Star("ν Ceti", 38.9686, 5.5932, 4.87, 340.1, "G8III", "Cetus", null, null, 106.8),
SkyChart.Star("π Ceti", 41.0306, -13.8587, 4.24, 393.0, "B7IV", "Cetus", null, null, 254.7),
SkyChart.Star("ρ Ceti", 36.4875, -12.2905, 4.88, 456.2, "A0V", "Cetus", null, null, 190.2),
SkyChart.Star("σ Ceti", 38.0218, -15.2447, 4.74, 87.1, "F5V", "Cetus", null, null, 7.88),
SkyChart.Star("τ Ceti", 26.0172, -15.9375, 3.49, 11.9, "G8V", "Cetus", null, null, 0.47),
SkyChart.Star("υ Ceti", 30.0013, -21.0778, 3.99, 292.8, "K5/M0III", "Cetus", null, null, 178.0),
SkyChart.Star("φ¹ Ceti", 11.0475, -10.6096, 4.77, 233.6, "K0IIIvar", "Cetus", null, null, 55.3),
SkyChart.Star("χ Ceti", 27.3963, -10.6864, 4.66, 75.6, "F3III", "Cetus", null, null, 6.4),
SkyChart.Star("α Chamaeleontis", 124.6305, -76.9197, 4.05, 63.8, "F5III", "Chamaeleon", null, null, 7.99),
SkyChart.Star("β Chamaeleontis", 184.5872, -79.3122, 4.24, 298.4, "B5Vn", "Chamaeleon", null, null, 146.8),
SkyChart.Star("γ Chamaeleontis", 158.8675, -78.6078, 4.11, 417.6, "M0III", "Chamaeleon", null, null, 324.2),
SkyChart.Star("δ² Chamaeleontis", 161.4463, -80.5402, 4.45, 350.7, "B2.5IV", "Chamaeleon", null, null, 167.2),
SkyChart.Star("ε Chamaeleontis", 179.9069, -78.2218, 4.88, 361.6, "B9Vn", "Chamaeleon", null, null, 119.6),
SkyChart.Star("θ Chamaeleontis", 125.1617, -77.4845, 4.34, 155.3, "K0III-IV", "Chamaeleon", null, null, 36.3),
SkyChart.Star("α Circini", 220.6274, -64.9751, 3.18, 54.0, "F1Vp", "Circinus", null, null, 12.8),
SkyChart.Star("β Circini", 229.3788, -58.8012, 4.07, 99.7, "A3V", "Circinus", null, null, 19.1),
SkyChart.Star("γ Circini", 230.8444, -59.3208, 4.48, 448.6, "B5III + F8", "Circinus", null, null, 266.0),
SkyChart.Star("ε Circini", 229.412, -63.6105, 4.85, 407.7, "K2.5III", "Circinus", null, null, 156.3),
SkyChart.Star("Elkurud", 91.8818, -37.2529, 5.0, 721.6, "B8:IV", "Columba", null, null, 426.2),
SkyChart.Star("Phact", 84.9123, -34.0741, 2.65, 261.3, "B7IV", "Columba", null, null, 487.1),
SkyChart.Star("Wazn", 87.7399, -35.7683, 3.12, 87.2, "K1.5III", "Columba", null, null, 35.2),
SkyChart.Star("γ Columbae", 89.3842, -35.2833, 4.36, 869.7, "B2.5IV", "Columba", null, null, 1117.0),
SkyChart.Star("δ Columbae", 95.5285, -33.4364, 3.85, 234.0, "G7II", "Columba", null, null, 129.3),
SkyChart.Star("ε Columbae", 82.8031, -35.4705, 3.86, 263.2, "K1II/III", "Columba", null, null, 162.2),
SkyChart.Star("η Columbae", 89.7867, -42.8151, 3.96, 472.0, "K0III", "Columba", null, null, 475.6),
SkyChart.Star("κ Columbae", 94.1381, -35.1405, 4.37, 182.5, "G8II", "Columba", null, null, 48.7),
SkyChart.Star("λ Columbae", 88.2787, -33.8014, 4.88, 334.5, "B5V", "Columba", null, null, 102.3),
SkyChart.Star("ξ Columbae", 88.8746, -37.1207, 4.97, 332.8, "K1IIICN", "Columba", null, null, 93.2),
SkyChart.Star("ο Columbae", 79.3712, -34.8952, 4.81, 105.8, "K0/K1III/IV", "Columba", null, null, 10.9),
SkyChart.Star("11 Comae Berenices", 185.1793, 17.7929, 4.72, 289.9, "G8III", "Coma Berenices", null, null, 89.0),
SkyChart.Star("12 Comae Berenices", 185.6263, 25.8462, 4.78, 294.6, "F8:p", "Coma Berenices", null, null, 87.0),
SkyChart.Star("14 Comae Berenices", 186.6003, 27.2682, 4.92, 275.9, "F0p", "Coma Berenices", null, null, 67.1),
SkyChart.Star("16 Comae Berenices", 186.7471, 26.8257, 4.98, 277.8, "A4V", "Coma Berenices", null, null, 64.4),
SkyChart.Star("23 Comae Berenices", 188.7129, 22.6293, 4.8, 310.0, "A0IV", "Coma Berenices", null, null, 94.6),
SkyChart.Star("31 Comae Berenices", 192.9247, 27.5407, 4.93, 290.7, "G0III", "Coma Berenices", null, null, 73.8),
SkyChart.Star("35 Comae Berenices", 193.3239, 21.2449, 4.89, 283.1, "G8III", "Coma Berenices", null, null, 72.6),
SkyChart.Star("36 Comae Berenices", 194.731, 17.4094, 4.76, 324.2, "M0III", "Coma Berenices", null, null, 107.3),
SkyChart.Star("37 Comae Berenices", 195.0686, 30.785, 4.88, 660.2, "K1IIIp", "Coma Berenices", null, null, 398.5),
SkyChart.Star("41 Comae Berenices", 196.7947, 27.6247, 4.8, 331.5, "K5III", "Coma Berenices", null, null, 108.1),
SkyChart.Star("7 Comae Berenices", 184.0856, 23.9454, 4.93, 249.4, "K0III", "Coma Berenices", null, null, 54.3),
SkyChart.Star("Diadem", 197.497, 17.5294, 4.32, 58.1, "F5V", "Coma Berenices", null, null, 5.18),
SkyChart.Star("HR 4668", 184.1256, 33.0615, 4.99, 316.3, "K1III", "Coma Berenices", null, null, 82.7),
SkyChart.Star("β Comae Berenices", 197.9686, 27.8782, 4.23, 29.8, "G0V", "Coma Berenices", null, null, 1.48),
SkyChart.Star("γ Comae Berenices", 186.7345, 28.2684, 4.35, 167.3, "K2IIICN+", "Coma Berenices", null, null, 41.7),
SkyChart.Star("HR 6749", 271.7079, -43.4252, 4.92, 136.5, "A5V", "Corona Australis", null, null, 16.4),
SkyChart.Star("Meridiana", 287.368, -37.9045, 4.11, 125.3, "A0/A1V", "Corona Australis", null, null, 29.2),
SkyChart.Star("β Coronae Australis", 287.5073, -39.3408, 4.1, 474.1, "K0II/IIICN", "Corona Australis", null, null, 421.5),
SkyChart.Star("γ Coronae Australis (HR 7226)", 286.6046, -37.0634, 4.23, 56.4, "F7IV-V", "Corona Australis", null, null, 5.3),
SkyChart.Star("δ Coronae Australis", 287.0873, -40.4967, 4.57, 178.5, "K1III", "Corona Australis", null, null, 38.8),
SkyChart.Star("ε Coronae Australis", 284.6808, -37.1074, 4.83, 98.4, "F3IV/V", "Corona Australis", null, null, 9.28),
SkyChart.Star("ζ Coronae Australis", 285.7786, -42.0951, 4.74, 193.1, "A0Vn", "Corona Australis", null, null, 38.8),
SkyChart.Star("θ Coronae Australis", 278.3757, -42.3125, 4.62, 557.5, "G5III", "Corona Australis", null, null, 361.1),
SkyChart.Star("Alphecca", 233.6719, 26.7147, 2.22, 75.0, "A0V", "Corona Borealis", null, null, 59.7),
SkyChart.Star("Nusakan", 231.9573, 29.1057, 3.66, 111.8, "F0p", "Corona Borealis", null, null, 35.2),
SkyChart.Star("γ Coronae Borealis", 235.6857, 26.2956, 3.81, 146.1, "A1Vs", "Corona Borealis", null, null, 52.3),
SkyChart.Star("δ Coronae Borealis", 237.3986, 26.0684, 4.59, 170.0, "G5III-IV", "Corona Borealis", null, null, 34.5),
SkyChart.Star("ε Coronae Borealis", 239.3969, 26.8779, 4.14, 221.4, "K3III", "Corona Borealis", null, null, 88.6),
SkyChart.Star("ζ¹ Coronae Borealis", 234.8445, 36.6358, 4.64, 473.4, "B7V+", "Corona Borealis", null, null, 255.6),
SkyChart.Star("η Coronae Borealis", 230.8012, 30.2878, 4.99, 58.3, "G2V", "Corona Borealis", null, null, 2.81),
SkyChart.Star("θ Coronae Borealis", 233.2324, 31.3591, 4.14, 375.3, "B6Vnn", "Corona Borealis", null, null, 254.7),
SkyChart.Star("ι Coronae Borealis", 240.3607, 29.8511, 4.98, 311.8, "A0p", "Corona Borealis", null, null, 81.1),
SkyChart.Star("κ Coronae Borealis", 237.8081, 35.6574, 4.79, 99.5, "K0III-IV", "Corona Borealis", null, null, 9.83),
SkyChart.Star("ξ Coronae Borealis", 245.5243, 30.892, 4.86, 183.4, "K0III", "Corona Borealis", null, null, 31.3),
SkyChart.Star("τ Coronae Borealis", 242.2429, 36.4909, 4.73, 116.7, "K0III-IV", "Corona Borealis", null, null, 14.3),
SkyChart.Star("Alchiba", 182.1034, -24.7289, 4.02, 48.7, "F0IV/V", "Corvus", null, null, 4.79),
SkyChart.Star("Algorab", 187.4661, -16.5154, 2.94, 86.9, "B9.5V", "Corvus", null, null, 41.2),
SkyChart.Star("Gienah", 183.9516, -17.5419, 2.58, 153.6, "B8III", "Corvus", null, null, 179.5),
SkyChart.Star("Kraz", 188.5968, -23.3968, 2.65, 145.7, "G5II", "Corvus", null, null, 151.4),
SkyChart.Star("ε Corvi", 182.5312, -22.6198, 3.02, 317.9, "K2III", "Corvus", null, null, 512.4),
SkyChart.Star("η Corvi", 188.0176, -16.196, 4.3, 59.6, "F2V", "Corvus", null, null, 5.55),
SkyChart.Star("Alkes", 164.9437, -18.2988, 4.08, 159.2, "K1III", "Crater", null, null, 48.4),
SkyChart.Star("β Crateris", 167.9145, -22.8258, 4.46, 340.1, "A1V", "Crater", null, null, 155.7),
SkyChart.Star("γ Crateris", 171.2205, -17.684, 4.06, 82.3, "A9V", "Crater", null, null, 13.2),
SkyChart.Star("δ Crateris", 169.8352, -14.7785, 3.56, 185.7, "K0III", "Crater", null, null, 106.4),
SkyChart.Star("ε Crateris", 171.1525, -10.8593, 4.81, 376.2, "K5III", "Crater", null, null, 138.0),
SkyChart.Star("ζ Crateris", 176.1907, -18.3507, 4.71, 353.0, "G8III", "Crater", null, null, 133.3),
SkyChart.Star("θ Crateris", 174.1705, -9.8022, 4.7, 280.4, "B9.5Vn", "Crater", null, null, 84.9),
SkyChart.Star("HR 4823", 190.4858, -59.6858, 4.91, 956.5, "B6IV", "Crux", null, null, 813.6),
SkyChart.Star("HR 4848", 191.5947, -56.4888, 4.62, 384.6, "B3V", "Crux", null, null, 171.9),
SkyChart.Star("HR 4898", 193.6485, -57.1779, 4.03, 414.4, "B2IV-V", "Crux", null, null, 343.6),
SkyChart.Star("ζ Crucis", 184.6095, -64.0031, 4.06, 357.6, "B2.5V", "Crux", null, null, 248.9),
SkyChart.Star("η Crucis", 181.7203, -64.6137, 4.14, 64.4, "F2III", "Crux", null, null, 7.5),
SkyChart.Star("θ² Crucis", 181.0801, -63.1657, 4.72, 853.8, "B2IV", "Crux", null, null, 772.7),
SkyChart.Star("θ¹ Crucis", 180.7567, -63.3129, 4.32, 235.0, "Am", "Crux", null, null, 84.6),
SkyChart.Star("ι Crucis", 191.4083, -60.9813, 4.69, 120.0, "K1III", "Crux", null, null, 15.7),
SkyChart.Star("λ Crucis", 193.6633, -59.1467, 4.62, 383.7, "B4Vn", "Crux", null, null, 171.1),
SkyChart.Star("15 Cygni", 296.0691, 37.3544, 4.89, 289.1, "G8III", "Cygnus", null, null, 75.7),
SkyChart.Star("17 Cygni", 296.6067, 33.7276, 5.0, 69.2, "F5", "Cygnus", null, null, 3.93),
SkyChart.Star("2 Cygni", 291.0316, 29.6213, 4.99, 842.8, "B3IV", "Cygnus", null, null, 586.7),
SkyChart.Star("22 Cygni", 298.9657, 38.4867, 4.95, 1443.2, "B5IV", "Cygnus", null, null, 1785.0),
SkyChart.Star("28 Cygni", 302.3567, 36.8396, 4.93, 1035.4, "B2.5V", "Cygnus", null, null, 935.8),
SkyChart.Star("29 Cygni", 303.6334, 36.8063, 4.93, 139.3, "A2V", "Cygnus", null, null, 16.9),
SkyChart.Star("30 Cygni", 303.3252, 46.8157, 4.8, 610.8, "A5IIIn", "Cygnus", null, null, 367.1),
SkyChart.Star("31 Cygni", 303.4079, 46.7413, 3.8, 883.9, "K2II+", "Cygnus", null, null, 1932.0),
SkyChart.Star("32 Cygni", 303.868, 47.7142, 3.96, 1058.9, "K3Ib-II comp", "Cygnus", null, null, 2392.0),
SkyChart.Star("33 Cygni", 303.3493, 56.5677, 4.28, 159.3, "A3IV-Vn", "Cygnus", null, null, 40.3),
SkyChart.Star("34 Cygni", 304.4467, 38.0329, 4.77, null, "B2pe", "Cygnus", null, null, null),
SkyChart.Star("39 Cygni", 305.9651, 32.1902, 4.43, 249.9, "K3III", "Cygnus", null, null, 86.5),
SkyChart.Star("41 Cygni", 307.3489, 30.3686, 4.01, 769.2, "F5II", "Cygnus", null, null, 1206.0),
SkyChart.Star("47 Cygni", 308.4758, 35.2509, 4.61, 2764.0, "K2Ib comp", "Cygnus", null, null, 8962.0),
SkyChart.Star("52 Cygni", 311.4156, 30.7197, 4.22, 201.1, "K0III", "Cygnus", null, null, 67.9),
SkyChart.Star("55 Cygni", 312.2346, 46.1141, 4.81, 2329.7, "B3Ia", "Cygnus", null, null, 5292.0),
SkyChart.Star("57 Cygni", 313.3115, 44.3873, 4.8, 525.2, "B5V", "Cygnus", null, null, 271.6),
SkyChart.Star("59 Cygni", 314.9565, 47.521, 4.74, 1418.1, "B1ne", "Cygnus", null, null, 2091.0),
SkyChart.Star("63 Cygni", 316.6504, 47.6484, 4.56, 1032.1, "K4II", "Cygnus", null, null, 1309.0),
SkyChart.Star("72 Cygni", 323.6939, 38.5341, 4.87, 231.5, "K1III", "Cygnus", null, null, 49.4),
SkyChart.Star("8 Cygni", 292.943, 34.453, 4.74, 860.6, "B3IV", "Cygnus", null, null, 770.5),
SkyChart.Star("Azelfafage", 325.5236, 51.1896, 4.69, 1725.7, "B3IV", "Cygnus", null, null, 3245.0),
SkyChart.Star("HR 7633", 298.9808, 58.846, 4.98, 916.2, "K5II-III", "Cygnus", null, null, 700.2),
SkyChart.Star("HR 7956", 311.7948, 34.3741, 4.93, 445.0, "K3IIIvar", "Cygnus", null, null, 172.8),
SkyChart.Star("HR 8309", 326.0357, 28.7426, 4.49, 72.5, "F6V", "Cygnus", null, null, 6.89),
SkyChart.Star("HR 8335", 326.6984, 49.3096, 4.23, 1105.6, "B3III", "Cygnus", null, null, 2034.0),
SkyChart.Star("ζ Cygni", 318.2341, 30.2269, 3.21, 143.1, "G8II SB", "Cygnus", null, null, 87.2),
SkyChart.Star("η Cygni", 299.0766, 35.0834, 3.89, 134.9, "K0IIIvar", "Cygnus", null, null, 41.5),
SkyChart.Star("θ Cygni", 294.1106, 50.2211, 4.49, 59.8, "F4V", "Cygnus", null, null, 4.68),
SkyChart.Star("ι² Cygni", 292.4265, 51.7298, 3.76, 121.3, "A5Vn", "Cygnus", null, null, 37.8),
SkyChart.Star("κ Cygni", 289.2756, 53.3685, 3.8, 124.2, "K0III", "Cygnus", null, null, 38.1),
SkyChart.Star("λ Cygni", 311.8522, 36.4907, 4.53, 769.2, "B6IV", "Cygnus", null, null, 746.8),
SkyChart.Star("ν Cygni", 314.2934, 41.1671, 3.94, 374.5, "A1Vn", "Cygnus", null, null, 304.8),
SkyChart.Star("ξ Cygni", 316.2328, 43.9279, 3.72, 842.8, "K5Ibv SB", "Cygnus", null, null, 1890.0),
SkyChart.Star("ρ Cygni", 323.4952, 45.5918, 3.98, 123.6, "G8III", "Cygnus", null, null, 32.0),
SkyChart.Star("σ Cygni", 319.354, 39.3947, 4.22, 2886.3, "B9Iab", "Cygnus", null, null, 13996.0),
SkyChart.Star("τ Cygni", 318.6978, 38.0453, 3.74, 66.3, "F1IV", "Cygnus", null, null, 11.5),
SkyChart.Star("υ Cygni", 319.4795, 34.8969, 4.41, 642.0, "B2Vne", "Cygnus", null, null, 581.3),
SkyChart.Star("φ Cygni", 294.8442, 30.1533, 4.68, 266.2, "G8III-IV", "Cygnus", null, null, 77.9),
SkyChart.Star("ψ Cygni", 298.9075, 52.4389, 4.91, 281.4, "A4Vn", "Cygnus", null, null, 70.5),
SkyChart.Star("ω¹ Cygni", 307.5147, 48.9516, 4.94, 908.5, "B2.5IV", "Cygnus", null, null, 714.5),
SkyChart.Star("Aldulfin", 308.3032, 11.3033, 4.03, 330.5, "B6III", "Delphinus", null, null, 218.4),
SkyChart.Star("Rotanev", 309.3872, 14.5951, 3.64, 100.9, "F5IV", "Delphinus", null, null, 29.2),
SkyChart.Star("Sualocin", 309.9095, 15.9121, 3.77, 253.8, "B9V", "Delphinus", null, null, 163.7),
SkyChart.Star("γ² Delphini", 311.6646, 16.1243, 4.27, 126.3, "K1IV", "Delphinus", null, null, 25.6),
SkyChart.Star("δ Delphini", 310.8647, 15.0746, 4.43, 223.2, "A7IIIp d Del", "Delphinus", null, null, 69.0),
SkyChart.Star("ζ Delphini", 308.8272, 14.6742, 4.64, 220.1, "A3V", "Delphinus", null, null, 55.3),
SkyChart.Star("HR 2102", 88.5249, -63.0896, 4.65, 85.6, "K1III/IV", "Dorado", null, null, 8.28),
SkyChart.Star("α Doradus", 68.499, -55.045, 3.3, 168.6, "A0V:", "Dorado", null, null, 111.5),
SkyChart.Star("β Doradus", 83.4063, -62.4898, 3.76, 1006.7, "F6Ia", "Dorado", null, null, 2599.0),
SkyChart.Star("γ Doradus", 64.0065, -51.4866, 4.26, 66.7, "F4III", "Dorado", null, null, 7.21),
SkyChart.Star("δ Doradus", 86.1933, -65.7355, 4.34, 149.6, "A7V", "Dorado", null, null, 33.7),
SkyChart.Star("ζ Doradus", 76.3778, -57.4727, 4.71, 38.0, "F7V", "Dorado", null, null, 1.54),
SkyChart.Star("θ Doradus", 78.4393, -67.1853, 4.81, 491.2, "K2III", "Dorado", null, null, 235.3),
SkyChart.Star("10 Draconis", 207.8581, 64.7233, 4.58, 371.5, "M3III", "Draco", null, null, 166.4),
SkyChart.Star("15 Draconis", 246.996, 68.7681, 4.94, 486.8, "A0III", "Draco", null, null, 205.1),
SkyChart.Star("18 Draconis", 250.2297, 64.589, 4.84, 736.2, "K1p", "Draco", null, null, 514.3),
SkyChart.Star("19 Draconis", 254.0062, 65.1348, 4.88, 49.8, "F6Vvar", "Draco", null, null, 2.26),
SkyChart.Star("36 Draconis", 273.4732, 64.3973, 4.99, 74.8, "F5V", "Draco", null, null, 4.62),
SkyChart.Star("39 Draconis", 275.9776, 58.8007, 4.98, 184.2, "A3V", "Draco", null, null, 28.3),
SkyChart.Star("45 Draconis", 278.1438, 57.0456, 4.77, 2117.9, "F7Ib", "Draco", null, null, 4537.0),
SkyChart.Star("54 Draconis", 288.4798, 57.7051, 5.0, 165.2, "K2III", "Draco", null, null, 22.3),
SkyChart.Star("6 Draconis", 188.6835, 70.0218, 4.95, 601.8, "K2III", "Draco", null, null, 310.5),
SkyChart.Star("Aldhibah", 257.1967, 65.7147, 3.17, 328.5, "B6III", "Draco", null, null, 476.4),
SkyChart.Star("Alsafi", 293.0872, 69.6612, 4.67, 18.8, "K0V", "Draco", null, null, 0.39),
SkyChart.Star("Altais", 288.1384, 67.6615, 3.07, 97.4, "G9III", "Draco", null, null, 46.0),
SkyChart.Star("Athebyne", 245.9979, 61.5142, 2.73, 92.1, "G8III", "Draco", null, null, 56.2),
SkyChart.Star("Dziban", 265.4847, 72.1488, 4.57, 74.5, "F5IV-V", "Draco", null, null, 6.75),
SkyChart.Star("Edasich", 231.2324, 58.9661, 3.29, 101.2, "K2III", "Draco", null, null, 40.5),
SkyChart.Star("Eltanin", 269.1516, 51.4889, 2.24, 154.3, "K5III", "Draco", null, null, 247.5),
SkyChart.Star("Fafnir", 276.496, 65.5635, 4.82, 314.8, "K2III", "Draco", null, null, 95.8),
SkyChart.Star("Giausar", 172.8511, 69.3311, 3.82, 333.2, "M0IIIvar", "Draco", null, null, 269.4),
SkyChart.Star("Grumium", 268.382, 56.8726, 3.73, 112.5, "K2III", "Draco", null, null, 33.4),
SkyChart.Star("HR 3751", 144.2723, 81.3264, 4.28, 994.4, "K3III", "Draco", null, null, 1572.0),
SkyChart.Star("HR 4126", 158.7732, 75.7129, 4.86, 247.3, "K0III", "Draco", null, null, 57.0),
SkyChart.Star("HR 5960", 239.4479, 54.7498, 4.96, 109.5, "F0IV", "Draco", null, null, 10.2),
SkyChart.Star("HR 6237", 251.3242, 56.7819, 4.84, 85.2, "F2V", "Draco", null, null, 6.88),
SkyChart.Star("HR 6555", 263.0665, 55.173, 4.86, 99.4, "Am", "Draco", null, null, 9.21),
SkyChart.Star("HR 7137", 283.3064, 50.7082, 4.92, 456.2, "G8III", "Draco", null, null, 183.3),
SkyChart.Star("Rastaban", 262.6082, 52.3014, 2.79, 380.1, "G2II", "Draco", null, null, 906.1),
SkyChart.Star("Thuban", 211.0975, 64.3758, 3.67, 303.1, "A0III SB", "Draco", null, null, 256.1),
SkyChart.Star("ε Draconis", 297.0428, 70.2679, 3.84, 148.0, "G8III", "Draco", null, null, 52.2),
SkyChart.Star("θ Draconis", 240.473, 58.5653, 4.01, 68.6, "F8IV-V", "Draco", null, null, 9.59),
SkyChart.Star("κ Draconis", 188.3709, 69.7882, 3.85, 490.5, "B6IIIp", "Draco", null, null, 568.1),
SkyChart.Star("μ Draconis", 256.3339, 54.47, 4.91, 89.5, "F5", "Draco", null, null, 7.13),
SkyChart.Star("ο Draconis", 282.8002, 59.3884, 4.63, 341.9, "K0II-III SB", "Draco", null, null, 134.5),
SkyChart.Star("π Draconis", 290.167, 65.7145, 4.6, 228.9, "A2IIIs", "Draco", null, null, 62.0),
SkyChart.Star("ρ Draconis", 300.7044, 67.8736, 4.51, 428.6, "K3III", "Draco", null, null, 236.2),
SkyChart.Star("τ Draconis", 288.8884, 73.3555, 4.45, 146.4, "K3III", "Draco", null, null, 29.1),
SkyChart.Star("υ Draconis", 283.5992, 71.2972, 4.82, 344.0, "K0III", "Draco", null, null, 114.4),
SkyChart.Star("φ Draconis", 275.1893, 71.3378, 4.22, 302.8, "A0p (Si)", "Draco", null, null, 154.0),
SkyChart.Star("χ Draconis", 275.261, 72.7328, 3.55, 26.3, "F7Vvar", "Draco", null, null, 2.15),
SkyChart.Star("ω Draconis", 264.2379, 68.758, 4.77, 75.6, "F5V", "Draco", null, null, 5.78),
SkyChart.Star("Kitalpha", 318.956, 5.2478, 3.92, 190.3, "G0III+", "Equuleus", null, null, 80.2),
SkyChart.Star("γ Equulei", 317.5854, 10.1316, 4.7, 118.4, "F0p", "Equuleus", null, null, 15.1),
SkyChart.Star("δ Equulei", 318.6201, 10.007, 4.47, 60.3, "F5V+", "Equuleus", null, null, 4.85),
SkyChart.Star("15 Eridani", 49.5921, -22.5111, 4.86, 255.4, "K0III", "Eridanus", null, null, 60.8),
SkyChart.Star("17 Eridani", 52.6544, -5.0751, 4.74, 404.2, "B9Vs", "Eridanus", null, null, 170.0),
SkyChart.Star("32 Eridani", 58.5729, -2.9547, 4.46, 313.0, "G8III", "Eridanus", null, null, 131.9),
SkyChart.Star("39 Eridani", 63.5987, -10.2563, 4.87, 242.3, "K3III", "Eridanus", null, null, 54.2),
SkyChart.Star("45 Eridani", 67.9694, -0.044, 4.91, 656.2, "K3II-III", "Eridanus", null, null, 383.0),
SkyChart.Star("54 Eridani", 70.1105, -19.6715, 4.32, 368.5, "M3/M4III", "Eridanus", null, null, 208.0),
SkyChart.Star("64 Eridani", 74.9822, -12.5374, 4.78, 290.2, "F0V", "Eridanus", null, null, 84.4),
SkyChart.Star("82 G. Eri", 49.9792, -43.0698, 4.26, 19.7, "G8V", "Eridanus", null, null, 0.63),
SkyChart.Star("Acamar", 44.5653, -40.3047, 2.88, 161.2, "A4III+", "Eridanus", null, null, 150.0),
SkyChart.Star("Angetenar", 42.7597, -21.004, 4.76, 186.9, "K0III", "Eridanus", null, null, 35.7),
SkyChart.Star("Azha", 44.1069, -8.8981, 3.89, 136.5, "K1III-IV", "Eridanus", null, null, 42.4),
SkyChart.Star("Beemim", 66.0092, -34.0168, 3.97, 296.2, "K4III", "Eridanus", null, null, 185.5),
SkyChart.Star("Beid", 62.9664, -6.8376, 4.04, 121.7, "F2II-III", "Eridanus", null, null, 29.3),
SkyChart.Star("Cursa", 76.9624, -5.0864, 2.78, 89.4, "A3IIIvar", "Eridanus", null, null, 50.5),
SkyChart.Star("HR 1106", 54.2737, -40.2745, 4.57, 230.8, "K0III", "Eridanus", null, null, 64.8),
SkyChart.Star("HR 1143", 55.7086, -37.3135, 4.59, 184.3, "K2IIICN", "Eridanus", null, null, 40.6),
SkyChart.Star("HR 1189", 57.1494, -37.6202, 4.3, 165.5, "A+", "Eridanus", null, null, 42.7),
SkyChart.Star("HR 1195", 57.3636, -36.2002, 4.17, 209.9, "G8III", "Eridanus", null, null, 77.5),
SkyChart.Star("HR 1483", 69.7231, -12.1231, 4.99, 232.6, "A0V", "Eridanus", null, null, 44.7),
SkyChart.Star("HR 789", 39.9499, -42.8917, 4.74, 116.4, "A2V", "Eridanus", null, null, 14.1),
SkyChart.Star("Keid", 63.8181, -7.6529, 4.43, 16.3, "K1V", "Eridanus", null, null, 0.37),
SkyChart.Star("Ran", 53.2327, -9.4583, 3.72, 10.5, "K2V", "Eridanus", null, null, 0.29),
SkyChart.Star("Rana", 55.8121, -9.7634, 3.52, 29.5, "K0IV", "Eridanus", null, null, 2.78),
SkyChart.Star("Sceptrum", 69.5451, -14.304, 3.86, 109.9, "K1III", "Eridanus", null, null, 28.2),
SkyChart.Star("Theemin", 68.8877, -30.5623, 3.81, 213.9, "G8III", "Eridanus", null, null, 112.1),
SkyChart.Star("Zaurak", 59.5074, -13.5085, 2.97, 203.3, "M1IIIb Ca-1", "Eridanus", null, null, 219.6),
SkyChart.Star("Zibal", 48.9584, -8.8197, 4.8, 109.7, "A5m", "Eridanus", null, null, 11.9),
SkyChart.Star("ι Eridani", 40.1667, -39.8554, 4.11, 150.6, "K0III", "Eridanus", null, null, 42.2),
SkyChart.Star("κ Eridani", 36.7463, -47.7038, 4.24, 508.0, "B5IV", "Eridanus", null, null, 425.4),
SkyChart.Star("λ Eridani", 77.2866, -8.7541, 4.25, 811.3, "B2IVn", "Eridanus", null, null, 1075.0),
SkyChart.Star("μ Eridani", 71.3756, -3.2547, 4.01, 521.8, "B5IV", "Eridanus", null, null, 555.1),
SkyChart.Star("ν Eridani", 69.0798, -3.3525, 3.93, 675.3, "B2III SB", "Eridanus", null, null, 1000.0),
SkyChart.Star("π Eridani", 56.5356, -12.1016, 4.43, 481.1, "M1III", "Eridanus", null, null, 320.3),
SkyChart.Star("τ³ Eridani", 45.5979, -23.6245, 4.08, 88.6, "A4V", "Eridanus", null, null, 15.0),
SkyChart.Star("τ¹ Eridani", 41.2757, -18.5726, 4.47, 46.4, "F5/F6V", "Eridanus", null, null, 2.87),
SkyChart.Star("τ⁴ Eridani", 49.8792, -21.7579, 3.7, 304.5, "M3/M4III", "Eridanus", null, null, 251.4),
SkyChart.Star("τ⁵ Eridani", 53.447, -21.6329, 4.26, 293.3, "B9V", "Eridanus", null, null, 139.2),
SkyChart.Star("τ⁶ Eridani", 56.7121, -23.2497, 4.22, 57.5, "F3/F5V", "Eridanus", null, null, 5.55),
SkyChart.Star("τ⁸ Eridani", 58.4279, -24.6122, 4.64, 377.1, "B5V", "Eridanus", null, null, 162.2),
SkyChart.Star("τ⁹ Eridani", 59.9812, -24.0162, 4.62, 327.5, "Ap Si", "Eridanus", null, null, 124.6),
SkyChart.Star("υ¹ Eridani", 68.3773, -29.7665, 4.49, 127.1, "K0III", "Eridanus", null, null, 21.1),
SkyChart.Star("υ⁴ Eridani", 64.4736, -33.7983, 3.55, 177.9, "B9V", "Eridanus", null, null, 98.5),
SkyChart.Star("φ Eridani", 34.1273, -51.5122, 3.56, 153.7, "B8IV-V", "Eridanus", null, null, 72.8),
SkyChart.Star("χ Eridani", 28.9885, -51.6089, 3.69, 58.2, "G5IV", "Eridanus", null, null, 9.27),
SkyChart.Star("ψ Eridani", 75.3598, -7.174, 4.8, 739.6, "B3V", "Eridanus", null, null, 538.5),
SkyChart.Star("ω Eridani", 73.2236, -5.4527, 4.36, 235.0, "A9IV", "Eridanus", null, null, 81.5),
SkyChart.Star("Dalim", 48.0187, -28.9876, 3.8, 46.4, "F8V", "Fornax", null, null, 5.33),
SkyChart.Star("β Fornacis", 42.2725, -32.4059, 4.45, 172.7, "G8III", "Fornax", null, null, 40.5),
SkyChart.Star("δ Fornacis", 55.5621, -31.9384, 4.99, 847.2, "B5III", "Fornax", null, null, 593.2),
SkyChart.Star("ν Fornacis", 31.1227, -29.2968, 4.68, 371.1, "B9.5p (Si)", "Fornax", null, null, 151.4),
SkyChart.Star("ω Fornacis", 38.4613, -28.2323, 4.96, 483.9, "B9V", "Fornax", null, null, 199.0),
SkyChart.Star("1 Geminorum", 91.0301, 23.2633, 4.16, 155.1, "G7III", "Gemini", null, null, 42.7),
SkyChart.Star("30 Geminorum", 100.9971, 13.228, 4.49, 288.9, "K1III", "Gemini", null, null, 109.3),
SkyChart.Star("38 Geminorum", 103.661, 13.1778, 4.73, 83.6, "F0Vp", "Gemini", null, null, 7.34),
SkyChart.Star("81 Geminorum", 116.531, 18.51, 4.89, 339.4, "K5III", "Gemini", null, null, 104.3),
SkyChart.Star("Alzirr", 101.3224, 12.8956, 3.35, 58.7, "F5IV", "Gemini", null, null, 12.9),
SkyChart.Star("Jishui", 114.7914, 34.5843, 4.89, 166.3, "F3III", "Gemini", null, null, 25.1),
SkyChart.Star("Mekbuda", 106.0272, 20.5703, 4.01, 1376.2, "G3Ibv SB", "Gemini", null, null, 3858.0),
SkyChart.Star("Propus", 93.7194, 22.5068, 3.31, 384.6, "M3III", "Gemini", null, null, 574.4),
SkyChart.Star("θ Geminorum", 103.1972, 33.9613, 3.6, 189.1, "A3III", "Gemini", null, null, 106.3),
SkyChart.Star("ι Geminorum", 111.4317, 27.7981, 3.78, 120.4, "G9III+", "Gemini", null, null, 36.5),
SkyChart.Star("κ Geminorum", 116.1119, 24.398, 3.57, 141.4, "G8III", "Gemini", null, null, 61.1),
SkyChart.Star("λ Geminorum", 109.5232, 16.5404, 3.58, 100.9, "A3V", "Gemini", null, null, 30.8),
SkyChart.Star("ν Geminorum", 97.2408, 20.2121, 4.13, 544.5, "B6III", "Gemini", null, null, 541.0),
SkyChart.Star("ρ Geminorum", 112.2779, 31.7845, 4.16, 58.9, "F0V", "Gemini", null, null, 6.15),
SkyChart.Star("σ Geminorum", 115.828, 28.8835, 4.23, 125.1, "K1III SB", "Gemini", null, null, 26.0),
SkyChart.Star("τ Geminorum", 107.7849, 30.2452, 4.41, 321.0, "K2III", "Gemini", null, null, 145.3),
SkyChart.Star("υ Geminorum", 113.9806, 26.8957, 4.06, 270.9, "K5III", "Gemini", null, null, 142.8),
SkyChart.Star("φ Geminorum", 118.3742, 26.7658, 4.97, 222.5, "A3V", "Gemini", null, null, 41.6),
SkyChart.Star("χ Geminorum", 120.8795, 27.7943, 4.94, 256.2, "K2III", "Gemini", null, null, 56.8),
SkyChart.Star("Aldhanab", 328.4821, -37.3649, 3.0, 211.1, "B8III", "Grus", null, null, 230.1),
SkyChart.Star("Alnair", 332.0581, -46.961, 1.73, 101.0, "B7IV", "Grus", null, null, 169.8),
SkyChart.Star("HR 8486", 333.9038, -41.3467, 4.79, 274.8, "G8III+", "Grus", null, null, 75.0),
SkyChart.Star("Tiaki", 340.6667, -46.8846, 2.07, 177.0, "M5III", "Grus", null, null, 380.9),
SkyChart.Star("δ² Gruis", 337.4393, -43.7492, 4.12, 330.1, "M4.5IIIa", "Grus", null, null, 200.6),
SkyChart.Star("δ¹ Gruis", 337.3174, -43.4956, 3.97, 309.4, "G6/G8III", "Grus", null, null, 202.5),
SkyChart.Star("ε Gruis", 342.1386, -51.3169, 3.49, 128.9, "A3V", "Grus", null, null, 54.7),
SkyChart.Star("ζ Gruis", 345.2202, -52.7541, 4.11, 108.9, "G8III", "Grus", null, null, 22.0),
SkyChart.Star("η Gruis", 341.4078, -53.5001, 4.84, 415.0, "K2IIICNIV", "Grus", null, null, 163.4),
SkyChart.Star("θ Gruis", 346.7198, -43.5204, 4.28, 131.9, "F5me", "Grus", null, null, 27.6),
SkyChart.Star("ι Gruis", 347.5896, -45.2467, 3.88, 183.2, "K0III SB", "Grus", null, null, 77.1),
SkyChart.Star("λ Gruis", 331.5287, -39.5434, 4.47, 242.1, "M0III", "Grus", null, null, 78.2),
SkyChart.Star("ρ Gruis", 340.8749, -41.4143, 4.84, 230.3, "K0III", "Grus", null, null, 50.4),
SkyChart.Star("102 Herculis", 272.1895, 20.8146, 4.37, 916.2, "B2IV", "Hercules", null, null, 1228.0),
SkyChart.Star("104 Herculis", 272.9757, 31.4053, 4.96, 544.5, "M3III", "Hercules", null, null, 251.9),
SkyChart.Star("106 Herculis", 275.0746, 21.9613, 4.92, 392.0, "M1III", "Hercules", null, null, 135.4),
SkyChart.Star("109 Herculis", 275.9245, 21.7698, 3.85, 118.9, "K2III", "Hercules", null, null, 33.4),
SkyChart.Star("110 Herculis", 281.4155, 20.5463, 4.19, 62.7, "F6V", "Hercules", null, null, 6.77),
SkyChart.Star("111 Herculis", 281.7553, 18.1815, 4.34, 94.2, "A5III", "Hercules", null, null, 13.4),
SkyChart.Star("113 Herculis", 283.687, 22.6451, 4.57, 472.0, "G4III+", "Hercules", null, null, 271.1),
SkyChart.Star("29 Herculis", 248.1512, 11.488, 4.84, 351.1, "K4III", "Hercules", null, null, 116.9),
SkyChart.Star("30 Herculis", 247.1606, 41.8817, 4.83, 354.1, "M6III:var", "Hercules", null, null, 120.1),
SkyChart.Star("42 Herculis", 249.6869, 48.9283, 4.86, 414.4, "M2.5III", "Hercules", null, null, 160.0),
SkyChart.Star("52 Herculis", 252.3092, 45.9833, 4.82, 180.2, "A2p", "Hercules", null, null, 31.4),
SkyChart.Star("60 Herculis", 256.3445, 12.7408, 4.89, 133.3, "A4IV", "Hercules", null, null, 16.1),
SkyChart.Star("68 Herculis", 259.3315, 33.1001, 4.8, 665.6, "B1.5Vp", "Hercules", null, null, 436.1),
SkyChart.Star("69 Herculis", 259.4178, 37.2915, 4.64, 175.4, "A2V", "Hercules", null, null, 35.1),
SkyChart.Star("93 Herculis", 270.0142, 16.7509, 4.67, 671.1, "K0II-III", "Hercules", null, null, 499.8),
SkyChart.Star("95 Herculis", 270.3767, 21.5958, 4.26, 417.1, "G5", "Hercules", null, null, 281.6),
SkyChart.Star("98 Herculis", 271.5079, 22.2189, 4.96, 737.9, "M3IIIa+", "Hercules", null, null, 462.6),
SkyChart.Star("Cujam", 246.354, 14.0333, 4.57, 250.1, "B9p Cr", "Hercules", null, null, 76.1),
SkyChart.Star("HR 6337", 255.7828, 14.0919, 4.97, 394.9, "M3III", "Hercules", null, null, 131.2),
SkyChart.Star("HR 6791", 271.8698, 43.4619, 5.0, 409.7, "G8III", "Hercules", null, null, 137.4),
SkyChart.Star("Kornephoros", 247.555, 21.4896, 2.78, 139.1, "G8III", "Hercules", null, null, 122.5),
SkyChart.Star("Maasym", 262.6846, 26.1106, 4.41, 369.4, "K3IIIvar", "Hercules", null, null, 192.3),
SkyChart.Star("Marsic", 242.0189, 17.047, 5.0, 367.7, "G8III", "Hercules", null, null, 110.7),
SkyChart.Star("Rasalgethi", 258.6619, 14.3903, 2.78, 359.6, "M5IIvar", "Hercules", null, null, 818.1),
SkyChart.Star("Sarin", 258.758, 24.8392, 3.12, 75.1, "A3IVv SB", "Hercules", null, null, 26.1),
SkyChart.Star("γ Herculis", 245.4801, 19.1531, 3.74, 192.6, "A9III", "Hercules", null, null, 97.0),
SkyChart.Star("ε Herculis", 255.0724, 30.9264, 3.92, 155.0, "A0V", "Hercules", null, null, 53.2),
SkyChart.Star("ζ Herculis", 250.3217, 31.6027, 2.81, 35.0, "F9IV", "Hercules", null, null, 7.52),
SkyChart.Star("η Herculis", 250.724, 38.9223, 3.48, 108.6, "G8III-IV", "Hercules", null, null, 39.2),
SkyChart.Star("θ Herculis", 269.0633, 37.2505, 3.86, 753.2, "K1IIvar", "Hercules", null, null, 1328.0),
SkyChart.Star("ι Herculis", 264.8662, 46.0063, 3.82, 454.9, "B3V SB", "Hercules", null, null, 502.1),
SkyChart.Star("μ Herculis", 266.6148, 27.7207, 3.42, 27.1, "G5IV", "Hercules", null, null, 2.58),
SkyChart.Star("ν Herculis", 269.6256, 30.1893, 4.41, 860.6, "F2II", "Hercules", null, null, 1044.0),
SkyChart.Star("ξ Herculis", 269.4412, 29.2479, 3.7, 136.8, "K0III", "Hercules", null, null, 50.7),
SkyChart.Star("ο Herculis", 271.8856, 28.7625, 3.84, 338.0, "B9.5V", "Hercules", null, null, 272.1),
SkyChart.Star("π Herculis", 258.7618, 36.8092, 3.16, 376.6, "K3IIvar", "Hercules", null, null, 632.1),
SkyChart.Star("ρ Herculis", 260.9206, 37.1459, 4.15, 393.4, "B9.5III", "Hercules", null, null, 277.2),
SkyChart.Star("σ Herculis", 248.5258, 42.437, 4.2, 314.8, "B9Vvar", "Hercules", null, null, 169.5),
SkyChart.Star("τ Herculis", 244.9352, 46.3134, 3.91, 307.4, "B5IV", "Hercules", null, null, 211.1),
SkyChart.Star("υ Herculis", 240.6995, 46.0367, 4.72, 371.5, "B9III", "Hercules", null, null, 146.3),
SkyChart.Star("φ Herculis", 242.1924, 44.9349, 4.23, 204.0, "B9MNp", "Hercules", null, null, 69.2),
SkyChart.Star("χ Herculis", 238.1685, 42.4515, 4.6, 51.8, "F9V", "Hercules", null, null, 3.18),
SkyChart.Star("α Horologii", 63.5004, -42.2944, 3.85, 115.0, "K1III", "Horologium", null, null, 31.2),
SkyChart.Star("β Horologii", 44.6991, -64.0713, 4.98, 294.6, "A5III", "Horologium", null, null, 72.4),
SkyChart.Star("δ Horologii", 62.7106, -41.9936, 4.93, 178.8, "A9V", "Horologium", null, null, 27.9),
SkyChart.Star("12 Hydrae", 131.5939, -13.5477, 4.32, 245.0, "G8III", "Hydra", null, null, 92.0),
SkyChart.Star("26 Hydrae", 139.9433, -11.9749, 4.77, 336.9, "G8III", "Hydra", null, null, 114.9),
SkyChart.Star("27 Hydrae", 140.1209, -9.5557, 4.8, 222.5, "F5V+", "Hydra", null, null, 48.7),
SkyChart.Star("51 Hydrae", 215.7741, -27.754, 4.78, 157.4, "K3III", "Hydra", null, null, 24.8),
SkyChart.Star("52 Hydrae", 217.0435, -29.4916, 4.97, 393.4, "B7/B8V", "Hydra", null, null, 130.3),
SkyChart.Star("58 Hydrae", 222.5722, -27.9604, 4.42, 331.1, "K3III", "Hydra", null, null, 153.2),
SkyChart.Star("6 Hydrae", 130.0061, -12.4754, 4.98, 388.3, "K3III", "Hydra", null, null, 125.8),
SkyChart.Star("9 Hydrae", 130.4306, -15.9434, 4.87, 211.8, "K0IIICN", "Hydra", null, null, 41.4),
SkyChart.Star("Alphard", 141.8969, -8.6586, 1.99, 180.3, "K3III", "Hydra", null, null, 425.8),
SkyChart.Star("Ashlesha", 131.6938, 6.4188, 3.38, 129.3, "G0III-IV", "Hydra", null, null, 60.8),
SkyChart.Star("Felis", 148.7175, -19.0094, 4.94, 614.2, "K5III", "Hydra", null, null, 326.6),
SkyChart.Star("HR 3314", 126.4151, -3.9064, 3.91, 122.3, "A0V", "Hydra", null, null, 33.5),
SkyChart.Star("HR 3459", 130.9182, -7.2337, 4.63, 769.2, "G2Ib", "Hydra", null, null, 681.1),
SkyChart.Star("HR 3749", 141.8267, -22.3438, 4.72, 156.6, "K1III", "Hydra", null, null, 26.0),
SkyChart.Star("HR 3834", 144.6137, 4.6493, 4.68, 295.4, "K3III", "Hydra", null, null, 95.9),
SkyChart.Star("HR 3858", 145.3209, -23.5915, 4.76, 506.5, "B5V", "Hydra", null, null, 262.1),
SkyChart.Star("HR 3862", 145.5602, -23.9156, 4.93, 49.0, "G0V", "Hydra", null, null, 2.09),
SkyChart.Star("HR 3919", 148.5514, -25.9323, 4.87, 341.9, "K2III", "Hydra", null, null, 107.8),
SkyChart.Star("HR 4162", 159.3072, -27.4126, 4.87, 487.5, "M1III", "Hydra", null, null, 219.4),
SkyChart.Star("HR 4163", 159.3886, -13.3845, 4.89, 679.5, "C", "Hydra", null, null, 418.4),
SkyChart.Star("HR 4443", 173.0684, -29.261, 4.93, 85.8, "F8V", "Hydra", null, null, 6.42),
SkyChart.Star("Minchir", 129.6893, 3.3414, 4.45, 372.7, "K2III", "Hydra", null, null, 188.8),
SkyChart.Star("Ukdah", 144.964, -1.1428, 3.9, 263.2, "K3IIIvar", "Hydra", null, null, 156.3),
SkyChart.Star("Zhang", 147.8696, -14.8466, 4.11, 263.9, "G6/G8III", "Hydra", null, null, 129.4),
SkyChart.Star("β Hydrae", 178.2272, -33.9081, 4.29, 309.7, "Ap Si", "Hydra", null, null, 151.1),
SkyChart.Star("γ Hydrae", 199.7304, -23.1715, 2.99, 133.8, "G8III", "Hydra", null, null, 93.4),
SkyChart.Star("δ Hydrae", 129.414, 5.7038, 4.14, 160.4, "A1Vnn", "Hydra", null, null, 46.5),
SkyChart.Star("ζ Hydrae", 133.8485, 5.9456, 3.11, 167.2, "G8III-IV", "Hydra", null, null, 130.5),
SkyChart.Star("η Hydrae", 130.8062, 3.3987, 4.3, 586.6, "B3V", "Hydra", null, null, 537.0),
SkyChart.Star("θ Hydrae", 138.5911, 2.3143, 3.89, 113.5, "B9.5V", "Hydra", null, null, 29.3),
SkyChart.Star("λ Hydrae", 152.647, -12.3541, 3.61, 112.5, "K0III", "Hydra", null, null, 37.3),
SkyChart.Star("μ Hydrae", 156.5226, -16.8363, 3.83, 234.1, "K4III", "Hydra", null, null, 131.8),
SkyChart.Star("ν Hydrae", 162.4062, -16.1936, 3.11, 143.7, "K0/K1III", "Hydra", null, null, 96.5),
SkyChart.Star("ξ Hydrae", 173.2506, -31.8576, 3.54, 129.6, "G8III", "Hydra", null, null, 52.8),
SkyChart.Star("ο Hydrae", 175.0533, -34.7447, 4.7, 448.6, "B9V", "Hydra", null, null, 217.2),
SkyChart.Star("π Hydrae", 211.5929, -26.6824, 3.25, 101.0, "K2III", "Hydra", null, null, 41.8),
SkyChart.Star("ρ Hydrae", 132.1082, 5.8378, 4.35, 354.1, "A0Vn", "Hydra", null, null, 186.9),
SkyChart.Star("τ² Hydrae", 142.9955, -1.1847, 4.54, 517.7, "A3V", "Hydra", null, null, 335.1),
SkyChart.Star("τ¹ Hydrae", 142.2871, -2.769, 4.59, 56.5, "F6V", "Hydra", null, null, 3.82),
SkyChart.Star("υ² Hydrae", 151.2811, -13.0646, 4.6, 313.6, "B8V", "Hydra", null, null, 116.4),
)

private fun chartExtraStarsC(): List<SkyChart.Star> = listOf(
SkyChart.Star("φ³ Hydrae", 159.6456, -16.8766, 4.91, 210.6, "G8III", "Hydra", null, null, 39.4),
SkyChart.Star("χ¹ Hydrae", 166.333, -27.2936, 4.92, 141.0, "F3IV/V", "Hydra", null, null, 17.5),
SkyChart.Star("ψ Hydrae", 197.2636, -23.1181, 4.94, 231.5, "K0III", "Hydra", null, null, 46.3),
SkyChart.Star("ω Hydrae", 136.4932, 5.0923, 4.99, 896.0, "K2II-III", "Hydra", null, null, 663.1),
SkyChart.Star("α Hydri", 29.6918, -61.5699, 2.86, 71.8, "F0V", "Hydrus", null, null, 30.3),
SkyChart.Star("β Hydri", 6.4187, -77.2542, 2.82, 24.3, "G2IV", "Hydrus", null, null, 3.61),
SkyChart.Star("γ Hydri", 56.8094, -74.239, 3.26, 214.0, "M2III", "Hydrus", null, null, 186.2),
SkyChart.Star("δ Hydri", 35.4375, -68.6594, 4.08, 139.7, "A3V", "Hydrus", null, null, 37.3),
SkyChart.Star("ε Hydri", 39.897, -68.2669, 4.12, 151.8, "B9III", "Hydrus", null, null, 42.5),
SkyChart.Star("ζ Hydri", 41.3857, -67.6166, 4.83, 284.4, "A2IV/V", "Hydrus", null, null, 77.4),
SkyChart.Star("η² Hydri", 28.7336, -67.6473, 4.68, 218.7, "G5III", "Hydrus", null, null, 52.6),
SkyChart.Star("ν Hydri", 42.6188, -75.0669, 4.76, 339.4, "K3III", "Hydrus", null, null, 117.6),
SkyChart.Star("α Indi", 309.3917, -47.2915, 3.11, 98.3, "K0III", "Indus", null, null, 45.1),
SkyChart.Star("β Indi", 313.7025, -58.4542, 3.67, 611.9, "K0III", "Indus", null, null, 1043.0),
SkyChart.Star("δ Indi", 329.4794, -54.9926, 4.4, 188.1, "F0IV", "Indus", null, null, 50.4),
SkyChart.Star("ε Indi", 330.8323, -56.786, 4.69, 11.8, "K5V", "Indus", null, null, 0.15),
SkyChart.Star("ζ Indi", 312.3706, -46.2268, 4.9, 412.9, "K5III", "Indus", null, null, 153.0),
SkyChart.Star("η Indi", 311.0095, -51.921, 4.51, 78.8, "A6:var", "Indus", null, null, 7.99),
SkyChart.Star("θ Indi", 319.9664, -53.4494, 4.39, 98.8, "A5V", "Indus", null, null, 14.0),
SkyChart.Star("1 Lacertae", 333.9924, 37.7487, 4.14, 621.2, "K3III", "Lacerta", null, null, 697.6),
SkyChart.Star("10 Lacertae", 339.8153, 39.0503, 4.89, 1725.7, "O9V", "Lacerta", null, null, 2699.0),
SkyChart.Star("11 Lacertae", 340.1285, 44.2763, 4.5, 332.8, "K3III", "Lacerta", null, null, 143.7),
SkyChart.Star("15 Lacertae", 343.0084, 43.3124, 4.95, 325.2, "M0III", "Lacerta", null, null, 90.6),
SkyChart.Star("2 Lacertae", 335.2564, 46.5366, 4.55, 554.7, "B6V", "Lacerta", null, null, 381.2),
SkyChart.Star("4 Lacertae", 336.1291, 49.4764, 4.55, 2249.4, "B9Iab", "Lacerta", null, null, 6269.0),
SkyChart.Star("5 Lacertae", 337.3826, 47.7069, 4.34, 1647.3, "M0II", "Lacerta", null, null, 4081.0),
SkyChart.Star("6 Lacertae", 337.6219, 43.1234, 4.52, 1716.6, "B2IV", "Lacerta", null, null, 3753.0),
SkyChart.Star("9 Lacertae", 339.3435, 51.5451, 4.64, 171.7, "A8IV", "Lacerta", null, null, 33.6),
SkyChart.Star("HR 8485", 333.4697, 39.7149, 4.5, 482.5, "K3III", "Lacerta", null, null, 302.0),
SkyChart.Star("HR 8726", 344.1083, 49.7335, 4.99, 1598.8, "K5Ibvar", "Lacerta", null, null, 2113.0),
SkyChart.Star("α Lacertae", 337.8227, 50.2825, 3.76, 102.6, "A1V", "Lacerta", null, null, 27.0),
SkyChart.Star("β Lacertae", 335.8901, 52.229, 4.42, 170.0, "G9III", "Lacerta", null, null, 40.4),
SkyChart.Star("10 Leonis", 144.3028, 6.8358, 5.0, 245.6, "K1IIIvar", "Leo", null, null, 49.4),
SkyChart.Star("31 Leonis", 151.9761, 9.9975, 4.39, 295.4, "K4III", "Leo", null, null, 125.3),
SkyChart.Star("40 Leonis", 154.9341, 19.4709, 4.78, 69.7, "F6IV", "Leo", null, null, 4.87),
SkyChart.Star("54 Leonis", 163.9033, 24.7497, 4.3, 286.9, "A1", "Leo", null, null, 128.4),
SkyChart.Star("58 Leonis", 165.1402, 3.6175, 4.84, 360.4, "K1III", "Leo", null, null, 123.3),
SkyChart.Star("59 Leonis", 165.1867, 6.1014, 4.98, 151.2, "A5III", "Leo", null, null, 19.1),
SkyChart.Star("60 Leonis", 165.5824, 20.1798, 4.42, 126.8, "A1m", "Leo", null, null, 22.4),
SkyChart.Star("61 Leonis", 165.457, -2.4846, 4.73, 584.5, "K5III", "Leo", null, null, 358.8),
SkyChart.Star("72 Leonis", 168.801, 23.0955, 4.56, 959.3, "M3III", "Leo", null, null, 1130.0),
SkyChart.Star("87 Leonis", 172.5787, -3.0035, 4.77, 604.0, "K4III", "Leo", null, null, 369.1),
SkyChart.Star("93 Leonis", 176.9964, 20.2189, 4.5, 232.6, "A comp SB", "Leo", null, null, 70.2),
SkyChart.Star("Alterf", 142.9301, 22.968, 4.32, 329.1, "K5IIIvar", "Leo", null, null, 166.0),
SkyChart.Star("Ras Elased Australis", 146.4628, 23.7743, 2.97, 246.7, "G0II", "Leo", null, null, 323.3),
SkyChart.Star("Subra", 145.2876, 9.8923, 3.52, 130.3, "A5V+", "Leo", null, null, 54.4),
SkyChart.Star("η Leonis", 151.8331, 16.7627, 3.48, 1269.1, "A0Ib", "Leo", null, null, 5346.0),
SkyChart.Star("ι Leonis", 170.981, 10.5295, 4.0, 77.2, "F2IV SB", "Leo", null, null, 12.3),
SkyChart.Star("κ Leonis", 141.1636, 26.1823, 4.47, 201.3, "K2III", "Leo", null, null, 54.1),
SkyChart.Star("ξ Leonis", 142.9864, 11.2998, 4.99, 215.6, "K0IIIvar", "Leo", null, null, 38.4),
SkyChart.Star("π Leonis", 150.0534, 8.0442, 4.68, 406.2, "M2III", "Leo", null, null, 181.3),
SkyChart.Star("ρ Leonis", 158.2028, 9.3066, 3.84, null, "B1Ib SB", "Leo", null, null, null),
SkyChart.Star("σ Leonis", 170.2841, 6.0293, 4.05, 220.1, "B9.5Vs", "Leo", null, null, 95.1),
SkyChart.Star("τ Leonis", 171.9843, 2.8563, 4.95, 562.3, "G8II-III", "Leo", null, null, 271.1),
SkyChart.Star("υ Leonis", 174.2372, -0.8237, 4.3, 181.5, "G9III", "Leo", null, null, 51.4),
SkyChart.Star("φ Leonis", 169.1654, -3.6516, 4.45, 184.2, "A7IVn", "Leo", null, null, 46.1),
SkyChart.Star("χ Leonis", 166.2543, 7.336, 4.62, 94.6, "F2III-IVvar", "Leo", null, null, 10.4),
SkyChart.Star("10 Leonis Minoris", 143.5558, 36.3976, 4.54, 185.0, "G8III", "Leo Minor", null, null, 42.8),
SkyChart.Star("21 Leonis Minoris", 151.8573, 35.2447, 4.49, 92.1, "A7V", "Leo Minor", null, null, 11.1),
SkyChart.Star("30 Leonis Minoris", 156.4784, 33.7961, 4.72, 233.3, "F0V", "Leo Minor", null, null, 57.7),
SkyChart.Star("37 Leonis Minoris", 159.6801, 31.9762, 4.68, 578.3, "G0II", "Leo Minor", null, null, 367.8),
SkyChart.Star("Praecipua", 163.3279, 34.2149, 3.79, 94.9, "K0III-IV", "Leo Minor", null, null, 22.4),
SkyChart.Star("β Leonis Minoris", 156.9709, 36.7072, 4.2, 153.9, "G8III-IV", "Leo Minor", null, null, 40.5),
SkyChart.Star("17 Leporis", 91.2464, -16.4844, 4.92, 908.5, "Ap shell", "Lepus", null, null, 727.8),
SkyChart.Star("Arneb", 83.1826, -17.8223, 2.58, 2218.7, "F0Ib", "Lepus", null, null, 37428.0),
SkyChart.Star("HR 1621", 75.3566, -20.0519, 4.91, 197.9, "B9V", "Lepus", null, null, 34.8),
SkyChart.Star("HR 1762", 80.1122, -21.2398, 4.7, 416.0, "A0V", "Lepus", null, null, 186.7),
SkyChart.Star("Nihal", 82.0613, -20.7594, 2.81, 160.4, "G5II", "Lepus", null, null, 158.2),
SkyChart.Star("γ Leporis", 86.1159, -22.4484, 3.59, 29.1, "F7V", "Lepus", null, null, 2.54),
SkyChart.Star("δ Leporis", 87.8304, -20.8791, 3.76, 113.7, "G8III/IV", "Lepus", null, null, 33.2),
SkyChart.Star("ε Leporis", 76.3653, -22.371, 3.19, 213.3, "K4III", "Lepus", null, null, 197.3),
SkyChart.Star("ζ Leporis", 86.7389, -14.8219, 3.55, 70.5, "A2Vann", "Lepus", null, null, 15.5),
SkyChart.Star("η Leporis", 89.1012, -14.1677, 3.71, 48.5, "F1V", "Lepus", null, null, 6.33),
SkyChart.Star("θ Leporis", 91.5388, -14.9353, 4.67, 172.8, "A0V", "Lepus", null, null, 33.1),
SkyChart.Star("ι Leporis", 78.0746, -11.8692, 4.45, 231.8, "B8V", "Lepus", null, null, 73.0),
SkyChart.Star("κ Leporis", 78.3078, -12.9413, 4.36, 728.0, "B7V", "Lepus", null, null, 782.7),
SkyChart.Star("λ Leporis", 79.8939, -13.1768, 4.29, 851.6, "B0.5IV", "Lepus", null, null, 1142.0),
SkyChart.Star("μ Leporis", 78.2329, -16.2055, 3.29, 185.9, "B9IV: HgMn", "Lepus", null, null, 136.8),
SkyChart.Star("11 Librae", 222.7545, -2.2992, 4.93, 218.6, "G8", "Libra", null, null, 41.7),
SkyChart.Star("16 Librae", 224.2958, -4.3465, 4.47, 87.7, "F0V", "Libra", null, null, 10.3),
SkyChart.Star("37 Librae", 233.5446, -10.0645, 4.61, 94.3, "K1IV", "Libra", null, null, 10.4),
SkyChart.Star("42 Librae", 235.0704, -23.8181, 4.97, 382.4, "K3III", "Libra", null, null, 123.0),
SkyChart.Star("48 Librae", 239.5474, -14.2794, 4.95, 467.9, "B8Ia/Iab", "Libra", null, null, 187.8),
SkyChart.Star("Brachium", 226.0176, -25.282, 3.25, 288.4, "M3/M4III", "Libra", null, null, 341.4),
SkyChart.Star("Zubenelgenubi", 222.7197, -16.0418, 2.75, 75.8, "A3IV", "Libra", null, null, 37.4),
SkyChart.Star("Zubenelhakrabi", 233.8816, -14.7895, 3.91, 163.2, "K0III", "Libra", null, null, 59.5),
SkyChart.Star("Zubeneschamali", 229.2517, -9.3829, 2.61, 185.1, "B8V", "Libra", null, null, 253.5),
SkyChart.Star("δ Librae", 225.2431, -8.5189, 4.91, 293.6, "B9.5V", "Libra", null, null, 76.6),
SkyChart.Star("ε Librae", 231.0495, -10.3223, 4.92, 101.9, "F5IV", "Libra", null, null, 9.15),
SkyChart.Star("θ Librae", 238.4564, -16.7293, 4.13, 168.5, "K0III", "Libra", null, null, 51.8),
SkyChart.Star("ι¹ Librae", 228.0554, -19.7917, 4.54, 379.7, "Asp", "Libra", null, null, 180.3),
SkyChart.Star("κ Librae", 235.4867, -19.6788, 4.75, 308.6, "K5III", "Libra", null, null, 98.2),
SkyChart.Star("τ Librae", 234.6641, -29.7778, 3.66, 366.9, "B2.5V", "Libra", null, null, 378.4),
SkyChart.Star("υ Librae", 234.256, -28.1351, 3.6, 223.7, "K3III", "Libra", null, null, 148.7),
SkyChart.Star("1 Lupi", 228.6555, -31.5191, 4.91, 1953.0, "F3III", "Lupus", null, null, 3392.0),
SkyChart.Star("2 Lupi", 229.4577, -30.1487, 4.35, 325.8, "K1II/III", "Lupus", null, null, 158.2),
SkyChart.Star("HR 5364", 215.1774, -45.1871, 4.78, 142.1, "F0IV", "Lupus", null, null, 20.2),
SkyChart.Star("HR 5651", 228.2066, -44.5004, 4.83, 504.1, "B3IV", "Lupus", null, null, 243.2),
SkyChart.Star("HR 5698", 230.5346, -47.9278, 4.99, 116.9, "F8V", "Lupus", null, null, 11.3),
SkyChart.Star("HR 5724", 231.3343, -38.7336, 4.6, 392.5, "A0V", "Lupus", null, null, 182.3),
SkyChart.Star("HR 5781", 233.9719, -44.9584, 4.55, 428.0, "B3IVp", "Lupus", null, null, 227.0),
SkyChart.Star("HR 5825", 235.2976, -44.6612, 4.64, 56.9, "F5IV-V", "Lupus", null, null, 3.69),
SkyChart.Star("HR 5943", 239.8761, -41.7444, 4.99, 436.0, "G8III", "Lupus", null, null, 157.0),
SkyChart.Star("HR 5967", 240.8508, -38.6025, 4.9, 399.7, "B6III/IV", "Lupus", null, null, 143.5),
SkyChart.Star("α Lupi", 220.4823, -47.3882, 2.3, 464.6, "B1.5III", "Lupus", null, null, 2124.0),
SkyChart.Star("β Lupi", 224.6331, -43.134, 2.68, 382.8, "B2III", "Lupus", null, null, 1017.0),
SkyChart.Star("γ Lupi", 233.7852, -41.1668, 2.8, 420.8, "B2IV", "Lupus", null, null, 1100.0),
SkyChart.Star("δ Lupi", 230.343, -40.6475, 3.22, 883.9, "B1.5IV", "Lupus", null, null, 3296.0),
SkyChart.Star("ε Lupi", 230.6703, -44.6896, 3.37, 512.0, "B2IV-V", "Lupus", null, null, 962.9),
SkyChart.Star("ζ Lupi", 228.0714, -52.0992, 3.41, 117.3, "G8III", "Lupus", null, null, 48.8),
SkyChart.Star("η Lupi", 240.0305, -38.3967, 3.42, 441.9, "B2.5IV", "Lupus", null, null, 685.5),
SkyChart.Star("θ Lupi", 241.6481, -36.8023, 4.22, 414.4, "B2.5Vn", "Lupus", null, null, 288.4),
SkyChart.Star("ι Lupi", 214.8509, -46.0581, 3.55, 338.0, "B2.5IV", "Lupus", null, null, 355.5),
SkyChart.Star("κ¹ Lupi", 227.9838, -48.7378, 3.88, 180.0, "B9V", "Lupus", null, null, 74.4),
SkyChart.Star("λ Lupi", 227.2109, -45.2799, 4.07, 776.6, "B3V", "Lupus", null, null, 1163.0),
SkyChart.Star("μ Lupi", 229.6335, -47.8753, 4.27, 335.6, "B8V", "Lupus", null, null, 180.6),
SkyChart.Star("ο Lupi", 222.9096, -43.5754, 4.32, 404.2, "B5IV", "Lupus", null, null, 250.3),
SkyChart.Star("π Lupi", 226.2795, -47.0512, 3.91, 443.1, "B5", "Lupus", null, null, 438.9),
SkyChart.Star("ρ Lupi", 219.4718, -49.4258, 4.05, 316.0, "B5V", "Lupus", null, null, 196.2),
SkyChart.Star("σ Lupi", 218.1544, -50.4572, 4.44, 575.2, "B2III", "Lupus", null, null, 453.7),
SkyChart.Star("τ² Lupi", 216.545, -45.3793, 4.33, 319.1, "A7:+", "Lupus", null, null, 154.6),
SkyChart.Star("τ¹ Lupi", 216.5343, -45.2214, 4.56, 1090.8, "B2IV", "Lupus", null, null, 1462.0),
SkyChart.Star("φ² Lupi", 230.789, -36.8585, 4.54, 519.4, "B4V", "Lupus", null, null, 337.3),
SkyChart.Star("φ¹ Lupi", 230.4516, -36.2614, 3.57, 275.0, "K5III", "Lupus", null, null, 231.2),
SkyChart.Star("χ Lupi", 237.7397, -33.6272, 3.97, 195.2, "B9.5III-IV", "Lupus", null, null, 80.5),
SkyChart.Star("ψ² Lupi", 235.6709, -34.7104, 4.75, 363.6, "B5V", "Lupus", null, null, 136.3),
SkyChart.Star("ψ¹ Lupi", 234.9416, -34.4119, 4.66, 219.6, "G8/K0III", "Lupus", null, null, 54.0),
SkyChart.Star("ω Lupi", 234.5135, -42.5673, 4.34, 218.6, "K4.5III", "Lupus", null, null, 71.8),
SkyChart.Star("12 Lyncis", 101.5589, 59.4417, 4.86, 214.7, "A3V", "Lynx", null, null, 42.9),
SkyChart.Star("15 Lyncis", 104.3192, 58.4228, 4.35, 178.3, "G5III-IV", "Lynx", null, null, 47.4),
SkyChart.Star("16 Lyncis", 104.4046, 45.0941, 4.9, 240.9, "A2Vn", "Lynx", null, null, 52.1),
SkyChart.Star("2 Lyncis", 94.9058, 59.011, 4.44, 156.6, "A2Vs", "Lynx", null, null, 33.6),
SkyChart.Star("21 Lyncis", 111.6786, 49.2115, 4.61, 273.6, "A1V", "Lynx", null, null, 87.8),
SkyChart.Star("24 Lyncis", 115.7518, 58.7104, 4.93, 266.9, "A3IVn", "Lynx", null, null, 62.2),
SkyChart.Star("27 Lyncis", 122.1144, 51.5067, 4.78, 250.1, "A2V", "Lynx", null, null, 62.7),
SkyChart.Star("38 Lyncis", 139.711, 36.8026, 3.82, 124.8, "A1V", "Lynx", null, null, 37.8),
SkyChart.Star("Alsciaukat", 125.7088, 43.1881, 4.25, 382.4, "K5III", "Lynx", null, null, 238.8),
SkyChart.Star("HR 2751", 109.6332, 49.4648, 5.0, 348.8, "A4IIIn", "Lynx", null, null, 99.6),
SkyChart.Star("HR 3579", 135.1603, 41.7829, 3.96, 52.4, "F5V", "Lynx", null, null, 5.86),
SkyChart.Star("HR 3612", 136.6324, 38.4522, 4.56, 817.4, "G8Ib-II", "Lynx", null, null, 820.4),
SkyChart.Star("HR 3809", 143.766, 39.6215, 4.81, 215.4, "K0III", "Lynx", null, null, 45.2),
SkyChart.Star("α Lyncis", 140.2639, 34.3926, 3.14, 203.1, "M0IIIvar", "Lynx", null, null, 187.2),
SkyChart.Star("13 Lyrae", 283.8337, 43.9461, 4.08, 298.1, "M5IIIvar", "Lyra", null, null, 169.8),
SkyChart.Star("16 Lyrae", 285.3599, 46.9348, 5.0, 122.1, "A7V", "Lyra", null, null, 12.2),
SkyChart.Star("Aladfar", 288.4395, 39.146, 4.43, 1387.9, "B2.5IV", "Lyra", null, null, 2667.0),
SkyChart.Star("HR 7064", 281.5187, 26.6621, 4.83, 254.8, "K3III", "Lyra", null, null, 62.2),
SkyChart.Star("δ² Lyrae", 283.6262, 36.8986, 4.22, 736.2, "M4IIvar", "Lyra", null, null, 910.3),
SkyChart.Star("ε² Lyrae", 281.0949, 39.6127, 4.59, 155.5, "A8Vn", "Lyra", null, null, 28.9),
SkyChart.Star("ε¹ Lyrae", 281.0848, 39.6701, 4.67, 162.3, "F1V", "Lyra", null, null, 29.2),
SkyChart.Star("ζ¹ Lyrae", 281.1931, 37.6051, 4.34, 156.1, "Am", "Lyra", null, null, 36.6),
SkyChart.Star("θ Lyrae", 289.0921, 38.1337, 4.35, 832.0, "K0II", "Lyra", null, null, 1032.0),
SkyChart.Star("κ Lyrae", 274.9655, 36.0645, 4.33, 251.7, "K2IIIvar", "Lyra", null, null, 96.1),
SkyChart.Star("λ Lyrae", 285.0034, 32.1455, 4.94, 1105.6, "K3III", "Lyra", null, null, 1058.0),
SkyChart.Star("α Microscopii", 312.492, -33.7797, 4.89, 378.4, "G8III", "Microscopium", null, null, 129.7),
SkyChart.Star("γ Microscopii", 315.3228, -32.2578, 4.67, 229.0, "G8III", "Microscopium", null, null, 58.2),
SkyChart.Star("ε Microscopii", 319.4845, -32.1725, 4.71, 182.2, "A0V", "Microscopium", null, null, 35.5),
SkyChart.Star("θ¹ Microscopii", 320.1901, -40.8095, 4.8, 197.2, "A2p", "Microscopium", null, null, 38.3),
SkyChart.Star("13 Monocerotis", 98.2259, 7.333, 4.47, null, "A0Ib", "Monoceros", null, null, null),
SkyChart.Star("15 Monocerotis", 100.2444, 9.8958, 4.66, 918.7, "O7", "Monoceros", null, null, 945.4),
SkyChart.Star("17 Monocerotis", 101.8326, 8.0373, 4.77, 492.7, "K4III", "Monoceros", null, null, 245.7),
SkyChart.Star("18 Monocerotis", 101.9652, 2.4122, 4.48, 368.1, "K0III", "Monoceros", null, null, 179.1),
SkyChart.Star("19 Monocerotis", 105.7282, -4.2392, 4.99, 1217.0, "B1V", "Monoceros", null, null, 1223.0),
SkyChart.Star("20 Monocerotis", 107.557, -4.2371, 4.91, 202.8, "K0III", "Monoceros", null, null, 36.6),
SkyChart.Star("27 Monocerotis", 119.934, -3.6796, 4.93, 274.8, "K2III", "Monoceros", null, null, 65.9),
SkyChart.Star("28 Monocerotis", 120.3056, -1.3926, 4.69, 449.9, "K4III", "Monoceros", null, null, 220.4),
SkyChart.Star("3 Monocerotis", 90.4601, -10.5979, 4.92, 784.0, "B5III", "Monoceros", null, null, 542.0),
SkyChart.Star("α Monocerotis", 115.3118, -9.5511, 3.94, 147.8, "K0III", "Monoceros", null, null, 47.5),
SkyChart.Star("β Monocerotis", 97.2045, -7.0331, 3.76, 676.7, "B3Ve", "Monoceros", null, null, 1175.0),
SkyChart.Star("γ Monocerotis", 93.7139, -6.2748, 3.99, 497.9, "K3III", "Monoceros", null, null, 514.8),
SkyChart.Star("δ Monocerotis", 107.9661, -0.4928, 4.15, 384.2, "A2V", "Monoceros", null, null, 264.2),
SkyChart.Star("ε Monocerotis", 95.942, 4.5929, 4.39, 122.3, "A5IV", "Monoceros", null, null, 21.5),
SkyChart.Star("ζ Monocerotis", 122.1485, -2.9838, 4.36, 1058.9, "G2Ib", "Monoceros", null, null, 1655.0),
SkyChart.Star("HR 4538", 177.4859, -70.2258, 4.98, 948.1, "G5Ib", "Musca", null, null, 749.5),
SkyChart.Star("HR 4549", 177.9636, -65.2059, 4.89, 362.4, "B4V", "Musca", null, null, 119.0),
SkyChart.Star("HR 5002", 199.3043, -66.7834, 4.86, 1194.7, "K2Ib/II", "Musca", null, null, 1329.0),
SkyChart.Star("α Muscae", 189.2961, -69.1356, 2.69, 315.4, "B2IV-V", "Musca", null, null, 683.6),
SkyChart.Star("β Muscae", 191.5702, -68.1081, 3.04, 341.5, "B2V", "Musca", null, null, 580.8),
SkyChart.Star("γ Muscae", 188.117, -72.133, 3.84, 324.9, "B5V", "Musca", null, null, 251.4),
SkyChart.Star("δ Muscae", 195.5664, -71.5489, 3.61, 90.9, "K2III", "Musca", null, null, 24.3),
SkyChart.Star("ε Muscae", 184.3938, -67.9607, 4.06, 301.4, "M5III", "Musca", null, null, 176.8),
SkyChart.Star("η Muscae", 198.8124, -67.8946, 4.79, 382.8, "B8V", "Musca", null, null, 145.6),
SkyChart.Star("λ Muscae", 176.4021, -66.7288, 3.63, 127.2, "A7III", "Musca", null, null, 46.8),
SkyChart.Star("μ Muscae", 177.0604, -66.8149, 4.75, 429.7, "K4III", "Musca", null, null, 190.4),
SkyChart.Star("γ² Normae", 244.9603, -50.1555, 4.01, 128.8, "G8III", "Norma", null, null, 33.8),
SkyChart.Star("γ¹ Normae", 244.2539, -50.0681, 4.97, 1469.2, "F9Ia", "Norma", null, null, 1816.0),
SkyChart.Star("δ Normae", 241.6226, -45.1732, 4.73, 122.3, "Am", "Norma", null, null, 15.7),
SkyChart.Star("ε Normae", 246.796, -47.5548, 4.46, 530.3, "B4V", "Norma", null, null, 378.8),
SkyChart.Star("η Normae", 240.8037, -49.2297, 4.65, 219.5, "G8III", "Norma", null, null, 54.5),
SkyChart.Star("ι¹ Normae", 240.884, -57.7751, 4.63, 128.5, "A7IV", "Norma", null, null, 19.0),
SkyChart.Star("κ Normae", 243.3697, -54.6305, 4.95, 428.0, "G4III", "Norma", null, null, 157.0),
SkyChart.Star("μ Normae", 248.5209, -44.0453, 4.86, null, "B0Ia", "Norma", null, null, null),
SkyChart.Star("β Octantis", 341.5154, -81.3816, 4.13, 149.3, "A9IV/V", "Octans", null, null, 40.7),
SkyChart.Star("δ Octantis", 216.732, -83.6679, 4.31, 299.0, "K2III", "Octans", null, null, 138.2),
SkyChart.Star("θ Octantis", 0.3992, -77.0657, 4.78, 217.1, "K2III", "Octans", null, null, 47.3),
SkyChart.Star("ν Octantis", 325.3688, -77.39, 3.73, 69.1, "K0III", "Octans", null, null, 12.6),
SkyChart.Star("20 Ophiuchi", 252.4584, -10.783, 4.64, 104.3, "F7IV", "Ophiuchus", null, null, 12.4),
SkyChart.Star("30 Ophiuchi", 255.265, -4.2226, 4.82, 405.2, "K4III", "Ophiuchus", null, null, 158.6),
SkyChart.Star("41 Ophiuchi", 259.1529, -0.4453, 4.72, 205.8, "K2III", "Ophiuchus", null, null, 44.9),
SkyChart.Star("44 Ophiuchi", 261.5926, -24.1753, 4.16, 83.2, "A3IV:m", "Ophiuchus", null, null, 12.3),
SkyChart.Star("45 Ophiuchi", 261.8386, -29.867, 4.28, 111.6, "F3III", "Ophiuchus", null, null, 19.8),
SkyChart.Star("51 Ophiuchi", 262.854, -23.9626, 4.78, 405.7, "A0V", "Ophiuchus", null, null, 165.0),
SkyChart.Star("58 Ophiuchi", 265.8575, -21.6832, 4.86, 57.6, "F6/F7V", "Ophiuchus", null, null, 3.09),
SkyChart.Star("66 Ophiuchi", 270.0658, 4.3686, 4.79, 651.0, "B2Ve", "Ophiuchus", null, null, 421.1),
SkyChart.Star("67 Ophiuchi", 270.1613, 2.9316, 3.93, 1230.8, "B5Ib", "Ophiuchus", null, null, 3324.0),
SkyChart.Star("68 Ophiuchi", 270.4383, 1.3051, 4.42, 292.5, "A2Vn", "Ophiuchus", null, null, 119.6),
SkyChart.Star("70 Ophiuchi", 271.3637, 2.5001, 4.03, 16.6, "K0V SB", "Ophiuchus", null, null, 0.55),
SkyChart.Star("71 Ophiuchi", 271.8265, 8.7339, 4.64, 272.7, "G8III-IV", "Ophiuchus", null, null, 84.8),
SkyChart.Star("72 Ophiuchi", 271.8374, 9.5638, 3.71, 86.9, "A4IVs", "Ophiuchus", null, null, 20.3),
SkyChart.Star("74 Ophiuchi", 275.2169, 3.3772, 4.85, 260.5, "G8III", "Ophiuchus", null, null, 63.8),
SkyChart.Star("Cebalrai", 265.8681, 4.5673, 2.76, 81.8, "K2III", "Ophiuchus", null, null, 43.2),
SkyChart.Star("Guniibuu", 258.8375, -26.6028, 4.33, 19.4, "K2:III:", "Ophiuchus", null, null, 0.57),
SkyChart.Star("HR 6196", 250.3933, -17.7422, 4.91, 412.3, "G8II/III", "Ophiuchus", null, null, 151.2),
SkyChart.Star("HR 6493", 261.6578, -5.0866, 4.53, 98.1, "F3V", "Ophiuchus", null, null, 12.1),
SkyChart.Star("Marfik", 247.7284, 1.9839, 3.82, 173.1, "A2V", "Ophiuchus", null, null, 72.8),
SkyChart.Star("Rasalhague", 263.7336, 12.56, 2.08, 48.6, "A5III", "Ophiuchus", null, null, 28.4),
SkyChart.Star("Sabik", 257.5945, -15.7249, 2.43, 88.4, "A2.5Va", "Ophiuchus", null, null, 68.2),
SkyChart.Star("Yed Posterior", 244.5804, -4.6925, 3.23, 106.4, "G8III", "Ophiuchus", null, null, 47.4),
SkyChart.Star("Yed Prior", 243.5864, -3.6943, 2.73, 171.1, "M1III", "Ophiuchus", null, null, 193.9),
SkyChart.Star("γ Ophiuchi", 266.9732, 2.7073, 3.75, 102.8, "A0V", "Ophiuchus", null, null, 27.4),
SkyChart.Star("ζ Ophiuchi", 249.2897, -10.5671, 2.54, 366.1, "O9.5V", "Ophiuchus", null, null, 1058.0),
SkyChart.Star("θ Ophiuchi", 260.5024, -24.9995, 3.27, 436.0, "B2IV", "Ophiuchus", null, null, 765.6),
SkyChart.Star("ι Ophiuchi", 253.502, 10.1654, 4.39, 245.2, "B8V", "Ophiuchus", null, null, 86.4),
SkyChart.Star("κ Ophiuchi", 254.4171, 9.375, 3.19, 91.5, "K2IIIvar", "Ophiuchus", null, null, 36.3),
SkyChart.Star("μ Ophiuchi", 264.4613, -8.1188, 4.58, 755.0, "B8II-IIIMNp", "Ophiuchus", null, null, 687.4),
SkyChart.Star("ν Ophiuchi", 269.7566, -9.7736, 3.32, 150.7, "K0III", "Ophiuchus", null, null, 87.4),
SkyChart.Star("ξ Ophiuchi", 260.2515, -21.1129, 4.39, 56.6, "F2/F3V", "Ophiuchus", null, null, 4.6),
SkyChart.Star("ρ Ophiuchi", 246.3963, -23.4472, 4.57, 361.2, "B2V", "Ophiuchus", null, null, 158.8),
SkyChart.Star("σ Ophiuchi", 261.6287, 4.1404, 4.34, 901.0, "K3IIvar", "Ophiuchus", null, null, 1220.0),
SkyChart.Star("τ Ophiuchi", 270.7705, -8.1803, 4.77, 167.4, "F5V+", "Ophiuchus", null, null, 28.4),
SkyChart.Star("υ Ophiuchi", 246.9508, -8.3717, 4.62, 133.6, "A3m", "Ophiuchus", null, null, 20.7),
SkyChart.Star("φ Ophiuchi", 247.7849, -16.6127, 4.29, 243.6, "G8/K0III", "Ophiuchus", null, null, 93.4),
SkyChart.Star("χ Ophiuchi", 246.756, -18.4563, 4.22, 525.2, "B2Vne", "Ophiuchus", null, null, 463.4),
SkyChart.Star("ψ Ophiuchi", 246.0258, -20.0373, 4.48, 199.5, "K0III", "Ophiuchus", null, null, 52.6),
SkyChart.Star("ω Ophiuchi", 248.0342, -21.4664, 4.45, 168.6, "Ap", "Ophiuchus", null, null, 38.7),
SkyChart.Star("11 Orionis", 76.1423, 15.4041, 4.65, 365.2, "A0p Si", "Orion", null, null, 150.8),
SkyChart.Star("15 Orionis", 77.4248, 15.5972, 4.81, 538.2, "F2IV", "Orion", null, null, 282.6),
SkyChart.Star("22 Orionis", 80.4406, -0.3825, 4.72, 929.2, "B2IV-V", "Orion", null, null, 914.5),
SkyChart.Star("23 Orionis", 80.7083, 3.5445, 4.99, 1553.1, "B1V", "Orion", null, null, 1993.0),
SkyChart.Star("29 Orionis", 80.9868, -7.8081, 4.13, 157.3, "G8III", "Orion", null, null, 45.2),
SkyChart.Star("31 Orionis", 82.4333, -1.0922, 4.71, 508.0, "K5III", "Orion", null, null, 275.9),
SkyChart.Star("32 Orionis", 82.696, 5.9481, 4.2, 302.8, "B5V", "Orion", null, null, 156.9),
SkyChart.Star("42 Orionis", 83.8465, -4.8384, 4.58, 883.9, "B2III", "Orion", null, null, 941.9),
SkyChart.Star("49 Orionis", 84.7212, -7.2128, 4.77, 145.5, "A4V", "Orion", null, null, 21.4),
SkyChart.Star("51 Orionis", 85.6193, 1.4746, 4.9, 293.6, "K1III", "Orion", null, null, 77.3),
SkyChart.Star("56 Orionis", 88.1102, 1.8551, 4.76, 1259.3, "K2IIvar", "Orion", null, null, 1620.0),
SkyChart.Star("69 Orionis", 93.0137, 16.1304, 4.95, 528.6, "B5Vn", "Orion", null, null, 239.7),
SkyChart.Star("HR 1544", 72.653, 8.9002, 4.35, 224.5, "A1Vn", "Orion", null, null, 75.1),
SkyChart.Star("HR 1552", 72.8015, 5.6051, 3.68, 1052.1, "B2III SB", "Orion", null, null, 3056.0),
SkyChart.Star("HR 1567", 73.5629, 2.4407, 3.71, 1342.2, "B2III SB", "Orion", null, null, 4839.0),
SkyChart.Star("HR 1570", 73.7239, 10.1508, 4.64, 116.3, "A0V", "Orion", null, null, 15.4),
SkyChart.Star("HR 1601", 74.6371, 1.714, 4.47, 945.4, "K2IIvar", "Orion", null, null, 1192.0),
SkyChart.Star("HR 1887", 83.7612, -6.002, 4.78, 1614.6, "B0.5V", "Orion", null, null, 2613.0),
SkyChart.Star("HR 1952", 85.2113, -1.1288, 4.95, 898.5, "B2IV-V", "Orion", null, null, 691.8),
SkyChart.Star("HR 2113", 90.014, -3.0743, 4.53, 420.8, "K2IIIvar", "Orion", null, null, 223.5),
SkyChart.Star("HR 2275", 94.9983, -2.9445, 4.91, 464.6, "M1III", "Orion", null, null, 192.0),
SkyChart.Star("Hatysa", 83.8583, -5.9099, 2.75, 2329.7, "O9III", "Orion", null, null, 35286.0),
SkyChart.Star("Meissa", 83.7845, 9.9342, 3.39, 1098.2, "O", "Orion", null, null, 4349.0),
SkyChart.Star("Tabit", 72.46, 6.9613, 3.19, 26.3, "F6V", "Orion", null, null, 3.0),
SkyChart.Star("η Orionis", 81.1192, -2.3971, 3.35, 976.5, "B1V + B2", "Orion", null, null, 3568.0),
SkyChart.Star("θ¹ Orionis", 83.8159, -5.3873, 4.98, null, "O7", "Orion", null, null, null),
SkyChart.Star("μ Orionis", 90.5958, 9.6473, 4.12, 154.9, "Am", "Orion", null, null, 44.2),
SkyChart.Star("ν Orionis", 91.893, 14.7685, 4.42, 516.1, "B3IV", "Orion", null, null, 371.9),
SkyChart.Star("ξ Orionis", 92.985, 14.2088, 4.45, 607.4, "B3IV", "Orion", null, null, 501.2),
SkyChart.Star("ο² Orionis", 74.0928, 13.5145, 4.06, 185.9, "K2III", "Orion", null, null, 67.3),
SkyChart.Star("ο¹ Orionis", 73.1332, 14.2506, 4.71, 651.0, "M3Sv", "Orion", null, null, 453.3),
SkyChart.Star("ρ Orionis", 78.3228, 2.8613, 4.46, 350.0, "K3III", "Orion", null, null, 164.9),
SkyChart.Star("σ Orionis", 84.6865, -2.6001, 3.77, 1072.9, "O9.5V", "Orion", null, null, 2927.0),
SkyChart.Star("τ Orionis", 79.4016, -6.8444, 3.59, 494.2, "B5III", "Orion", null, null, 732.5),
SkyChart.Star("υ Orionis", 82.9827, -7.3015, 4.62, 2861.0, "B0V", "Orion", null, null, 9506.0),
SkyChart.Star("φ² Orionis", 84.2266, 9.2907, 4.09, 117.5, "G8III-IV", "Orion", null, null, 26.1),
SkyChart.Star("φ¹ Orionis", 83.7052, 9.4896, 4.39, 1087.2, "B0IV", "Orion", null, null, 1697.0),
SkyChart.Star("χ² Orionis", 90.9799, 20.1385, 4.64, 1802.0, "B2Iavar", "Orion", null, null, 3705.0),
SkyChart.Star("χ¹ Orionis", 88.5958, 20.2762, 4.39, 28.3, "G0V", "Orion", null, null, 1.15),
SkyChart.Star("ψ² Orionis", 81.7093, 3.0957, 4.59, 1136.4, "B2IV", "Orion", null, null, 1543.0),
SkyChart.Star("ψ¹ Orionis", 81.1868, 1.8464, 4.89, 1038.7, "B1V:pe", "Orion", null, null, 977.2),
SkyChart.Star("ω Orionis", 84.7964, 4.1215, 4.5, 1382.0, "B3IIIe", "Orion", null, null, 2477.0),
SkyChart.Star("HR 7012", 281.362, -64.8713, 4.78, 93.1, "A7V", "Pavo", null, null, 8.69),
SkyChart.Star("HR 7625", 300.4364, -59.3759, 4.95, 475.4, "M6III", "Pavo", null, null, 193.7),
SkyChart.Star("Peacock", 306.4119, -56.7351, 1.94, 178.8, "B2IV", "Pavo", null, null, 438.5),
SkyChart.Star("β Pavonis", 311.2397, -66.2032, 3.42, 135.1, "A5IV", "Pavo", null, null, 64.0),
SkyChart.Star("γ Pavonis", 321.6106, -65.3662, 4.21, 30.2, "F6V", "Pavo", null, null, 1.55),
SkyChart.Star("δ Pavonis", 302.1774, -66.1821, 3.55, 19.9, "G5IV-Vvar", "Pavo", null, null, 1.24),
SkyChart.Star("ε Pavonis", 300.1477, -72.9105, 3.97, 105.1, "A0V", "Pavo", null, null, 23.3),
SkyChart.Star("ζ Pavonis", 280.7589, -71.4281, 4.01, 218.5, "K2III", "Pavo", null, null, 97.3),
SkyChart.Star("η Pavonis", 266.4333, -64.7239, 3.61, 352.2, "K1III", "Pavo", null, null, 365.4),
SkyChart.Star("κ Pavonis", 284.2377, -67.2335, 4.4, 500.2, "F5Ib-II:", "Pavo", null, null, 356.1),
SkyChart.Star("λ Pavonis", 283.0543, -62.1876, 4.22, 1430.5, "B2II-III", "Pavo", null, null, 3436.0),
SkyChart.Star("ν Pavonis", 277.8434, -62.2783, 4.63, 439.0, "B8III", "Pavo", null, null, 221.8),
SkyChart.Star("ξ Pavonis", 275.8068, -61.4939, 4.35, 468.6, "M1III SB", "Pavo", null, null, 327.2),
SkyChart.Star("π Pavonis", 272.145, -63.6686, 4.33, 130.0, "Am", "Pavo", null, null, 25.6),
SkyChart.Star("ρ Pavonis", 309.397, -61.5299, 4.86, 189.6, "Fm delta Del", "Pavo", null, null, 33.5),
SkyChart.Star("φ¹ Pavonis", 308.895, -60.5817, 4.75, 90.6, "F1III", "Pavo", null, null, 8.47),
SkyChart.Star("1 Pegasi", 320.5217, 19.8045, 4.08, 155.8, "K1III", "Pegasus", null, null, 46.4),
SkyChart.Star("2 Pegasi", 322.4871, 23.6388, 4.52, 393.9, "M1III", "Pegasus", null, null, 197.7),
SkyChart.Star("31 Pegasi", 335.3795, 12.2052, 4.82, 1622.7, "B2IV-V", "Pegasus", null, null, 2544.0),
SkyChart.Star("32 Pegasi", 335.3306, 28.3305, 4.78, 695.4, "B9III", "Pegasus", null, null, 484.8),
SkyChart.Star("35 Pegasi", 336.9647, 4.6957, 4.78, 148.3, "K0III", "Pegasus", null, null, 22.1),
SkyChart.Star("55 Pegasi", 346.7511, 9.4095, 4.54, 328.8, "M2III", "Pegasus", null, null, 135.1),
SkyChart.Star("56 Pegasi", 346.7781, 25.4683, 4.76, 591.9, "K0IIp", "Pegasus", null, null, 357.8),
SkyChart.Star("70 Pegasi", 352.2887, 12.7606, 4.54, 174.9, "G8III", "Pegasus", null, null, 38.3),
SkyChart.Star("72 Pegasi", 353.4883, 31.3253, 4.97, 549.1, "K4III", "Pegasus", null, null, 253.7),
SkyChart.Star("78 Pegasi", 355.9978, 29.3615, 4.93, 224.3, "K0III", "Pegasus", null, null, 43.9),
SkyChart.Star("9 Pegasi", 326.1279, 17.35, 4.34, 926.6, "G5Ib", "Pegasus", null, null, 1291.0),
SkyChart.Star("Alkarab", 351.3449, 23.4041, 4.42, 170.4, "F8IV", "Pegasus", null, null, 40.6),
SkyChart.Star("Biham", 332.5499, 6.1979, 3.52, 92.3, "A2V", "Pegasus", null, null, 27.3),
SkyChart.Star("Enif", 326.0465, 9.875, 2.38, 689.5, "K2Ibvar", "Pegasus", null, null, 4349.0),
SkyChart.Star("HR 8454", 332.4969, 33.1782, 4.28, 263.0, "F5III", "Pegasus", null, null, 110.0),
SkyChart.Star("Homam", 340.3655, 10.8314, 3.41, 204.4, "B8.5V", "Pegasus", null, null, 147.9),
SkyChart.Star("Matar", 340.7506, 30.2212, 2.93, 214.3, "G2II-III", "Pegasus", null, null, 253.0),
SkyChart.Star("Sadalbari", 342.5008, 24.6016, 3.51, 106.1, "M2III", "Pegasus", null, null, 36.3),
SkyChart.Star("Salm", 350.1593, 23.7403, 4.58, 161.7, "A5V", "Pegasus", null, null, 31.5),
SkyChart.Star("ι Pegasi", 331.7527, 25.3451, 3.77, 38.2, "F5V", "Pegasus", null, null, 3.72),
SkyChart.Star("κ Pegasi", 326.1614, 25.645, 4.14, 111.6, "F5IV", "Pegasus", null, null, 22.5),
SkyChart.Star("λ Pegasi", 341.6328, 23.5657, 3.97, 365.2, "G8II-III", "Pegasus", null, null, 282.1),
SkyChart.Star("ν Pegasi", 331.4198, 5.0585, 4.86, 271.6, "K4III", "Pegasus", null, null, 68.7),
SkyChart.Star("ξ Pegasi", 341.6732, 12.1729, 4.2, 53.2, "F7V", "Pegasus", null, null, 4.84),
SkyChart.Star("ο Pegasi", 340.4392, 29.3076, 4.8, 298.7, "A1IV", "Pegasus", null, null, 87.8),
SkyChart.Star("ρ Pegasi", 343.807, 8.8162, 4.91, 312.1, "A1V", "Pegasus", null, null, 86.6),
SkyChart.Star("χ Pegasi", 3.6507, 20.2067, 4.79, 368.1, "M2III", "Pegasus", null, null, 134.6),
SkyChart.Star("ψ Pegasi", 359.4397, 25.1414, 4.63, 476.1, "M3III", "Pegasus", null, null, 261.1),
SkyChart.Star("12 Persei", 40.5622, 40.1939, 4.91, 78.9, "F9V", "Perseus", null, null, 5.54),
SkyChart.Star("16 Persei", 42.6459, 38.3186, 4.22, 120.8, "F2III", "Perseus", null, null, 24.5),
SkyChart.Star("17 Persei", 42.8785, 35.0597, 4.56, 467.3, "K5III", "Perseus", null, null, 268.2),
SkyChart.Star("24 Persei", 44.7653, 35.1831, 4.94, 368.1, "K2III", "Perseus", null, null, 117.3),
SkyChart.Star("32 Persei", 50.3607, 43.3297, 4.96, 150.6, "A3V", "Perseus", null, null, 19.3),
SkyChart.Star("34 Persei", 52.3418, 49.5089, 4.67, 539.1, "B3V", "Perseus", null, null, 322.4),
SkyChart.Star("4 Persei", 30.5754, 54.4875, 4.99, 728.0, "B8III", "Perseus", null, null, 438.1),
SkyChart.Star("40 Persei", 55.5944, 33.965, 4.97, 1055.5, "B0.5V", "Perseus", null, null, 937.6),
SkyChart.Star("48 Persei", 62.1654, 47.7125, 3.96, 476.8, "B3Ve", "Perseus", null, null, 485.3),
SkyChart.Star("52 Persei", 63.7221, 40.4837, 4.67, 950.9, "G5II comp", "Perseus", null, null, 1004.0),
SkyChart.Star("53 Persei", 65.3882, 46.4989, 4.8, 507.2, "B4IV", "Perseus", null, null, 253.3),
SkyChart.Star("54 Persei", 65.1027, 34.5667, 4.93, 218.3, "G8III", "Perseus", null, null, 41.6),
SkyChart.Star("58 Persei", 69.1726, 41.2648, 4.25, 797.4, "G8II comp", "Perseus", null, null, 1038.0),
SkyChart.Star("Algol", 47.0422, 40.9556, 2.09, 89.9, "B8V", "Perseus", null, null, 96.6),
SkyChart.Star("Atik", 56.0797, 32.2882, 3.84, 1120.8, "B1III", "Perseus", null, null, 2995.0),
SkyChart.Star("HR 1034", 52.0128, 49.0629, 4.99, 524.4, "B5V", "Perseus", null, null, 227.2),
SkyChart.Star("HR 1324", 64.5608, 50.2955, 4.6, 313.6, "A2V", "Perseus", null, null, 116.4),
SkyChart.Star("HR 1533", 72.4777, 37.4883, 4.89, 503.3, "K4II", "Perseus", null, null, 229.5),
SkyChart.Star("HR 918", 46.3851, 56.7057, 4.77, 211.1, "K0II-III", "Perseus", null, null, 45.1),
SkyChart.Star("HR 991", 49.6826, 34.2227, 4.85, 1177.5, "K2II", "Perseus", null, null, 1304.0),
SkyChart.Star("Menkib", 59.7412, 35.791, 3.98, 1244.9, "O7.5Iab:", "Perseus", null, null, 3245.0),
SkyChart.Star("Miram", 42.6742, 55.8955, 3.77, 879.1, "K3Ib comp SB", "Perseus", null, null, 1964.0),
SkyChart.Star("Mirfak", 51.0807, 49.8612, 1.79, 506.5, "F5Ib", "Perseus", null, null, 4040.0),
SkyChart.Star("Misam", 47.3739, 44.8575, 3.79, 112.7, "K0III", "Perseus", null, null, 31.7),
SkyChart.Star("γ Persei", 46.1991, 53.5064, 2.91, 243.2, "G8III+", "Perseus", null, null, 332.0),
SkyChart.Star("δ Persei", 55.7312, 47.7876, 3.01, 516.1, "B5III SB", "Perseus", null, null, 1363.0),
SkyChart.Star("ε Persei", 59.4635, 40.0102, 2.9, 638.3, "B0.5V", "Perseus", null, null, 2308.0),
SkyChart.Star("ζ Persei", 58.533, 31.8836, 2.84, 751.5, "B1Ib", "Perseus", null, null, 3382.0),
SkyChart.Star("θ Persei", 41.0495, 49.2284, 4.1, 36.3, "F7V", "Perseus", null, null, 2.47),
SkyChart.Star("ι Persei", 47.2651, 49.6133, 4.05, 34.4, "G0V", "Perseus", null, null, 2.32),
SkyChart.Star("λ Persei", 61.646, 50.3513, 4.25, 421.9, "A0IVn", "Perseus", null, null, 290.8),
SkyChart.Star("μ Persei", 63.7244, 48.4093, 4.12, 901.0, "G0Ib", "Perseus", null, null, 1494.0),
SkyChart.Star("ν Persei", 56.2985, 42.5785, 3.77, 556.6, "F5IIvar", "Perseus", null, null, 787.8),
SkyChart.Star("π Persei", 44.6903, 39.6627, 4.68, 309.7, "A2Vn", "Perseus", null, null, 105.5),
SkyChart.Star("ρ Persei", 46.294, 38.8403, 3.32, 307.7, "M3IIIvar", "Perseus", null, null, 364.1),
SkyChart.Star("σ Persei", 52.6437, 47.9952, 4.36, 359.6, "K3III", "Perseus", null, null, 190.9),
SkyChart.Star("τ Persei", 43.5644, 52.7625, 3.93, 254.2, "G4III", "Perseus", null, null, 141.8),
SkyChart.Star("φ Persei", 25.9151, 50.6887, 4.01, 718.4, "B2Vpe", "Perseus", null, null, 1052.0),
SkyChart.Star("ψ Persei", 54.1224, 48.1926, 4.32, 583.5, "B5Ve", "Perseus", null, null, 521.4),
SkyChart.Star("ω Persei", 47.8224, 39.6116, 4.61, 288.1, "K1III", "Perseus", null, null, 97.4),
SkyChart.Star("Ankaa", 6.5708, -42.306, 2.4, 84.7, "K0III", "Phoenix", null, null, 64.4),
SkyChart.Star("HR 574", 29.2919, -47.3853, 4.82, 248.2, "G8III", "Phoenix", null, null, 59.5),
SkyChart.Star("HR 8959", 354.4624, -45.4924, 4.74, 200.2, "A2V", "Phoenix", null, null, 41.7),
SkyChart.Star("Wurren", 17.0961, -55.2458, 3.94, 298.7, "B6V + B0V", "Phoenix", null, null, 193.9),
SkyChart.Star("β Phoenicis", 16.5211, -46.7184, 3.32, null, "G8IIIvar", "Phoenix", null, null, null),
SkyChart.Star("γ Phoenicis", 22.0914, -43.3182, 3.41, 233.6, "K5II-III", "Phoenix", null, null, 193.4),
SkyChart.Star("δ Phoenicis", 22.8128, -49.0727, 3.93, 142.1, "K0III-IV", "Phoenix", null, null, 44.3),
SkyChart.Star("ε Phoenicis", 2.3525, -45.7474, 3.88, 144.2, "K0III", "Phoenix", null, null, 47.8),
SkyChart.Star("η Phoenicis", 10.8385, -57.4631, 4.36, 246.3, "A0IV", "Phoenix", null, null, 89.6),
SkyChart.Star("ι Phoenicis", 353.769, -42.6151, 4.69, 248.8, "A2V", "Phoenix", null, null, 67.4),
SkyChart.Star("κ Phoenicis", 6.5507, -43.6798, 3.93, 77.7, "A7V", "Phoenix", null, null, 13.2),
SkyChart.Star("λ¹ Phoenicis", 7.8539, -48.8035, 4.76, 172.8, "A0V", "Phoenix", null, null, 30.5),
SkyChart.Star("μ Phoenicis", 10.3315, -46.085, 4.59, 245.8, "G8III", "Phoenix", null, null, 72.2),
SkyChart.Star("ν Phoenicis", 18.7956, -45.5317, 4.97, 49.3, "F8V", "Phoenix", null, null, 2.05),
SkyChart.Star("ψ Phoenicis", 28.4115, -46.3027, 4.39, 341.9, "M4III SB", "Phoenix", null, null, 167.8),
SkyChart.Star("α Pictoris", 102.0479, -61.9414, 3.24, 96.6, "A7IV", "Pictor", null, null, 38.6),
SkyChart.Star("β Pictoris", 86.8212, -51.0665, 3.85, 63.4, "A3V", "Pictor", null, null, 9.49),
SkyChart.Star("γ Pictoris", 87.4568, -56.1667, 4.5, 176.8, "K1III", "Pictor", null, null, 40.6),
SkyChart.Star("δ Pictoris", 92.5746, -54.9686, 4.72, 1299.4, "B0.5IV", "Pictor", null, null, 1790.0),
SkyChart.Star("19 Piscium", 356.598, 3.4868, 4.95, 898.5, "C5II", "Pisces", null, null, 691.8),
)

private fun chartExtraStarsD(): List<SkyChart.Star> = listOf(
SkyChart.Star("27 Piscium", 359.6682, -3.556, 4.88, 234.5, "G9III", "Pisces", null, null, 50.3),
SkyChart.Star("30 Piscium", 0.4901, -6.0141, 4.37, 432.0, "M3III", "Pisces", null, null, 272.9),
SkyChart.Star("33 Piscium", 1.3339, -5.7076, 4.61, 128.8, "K1III", "Pisces", null, null, 19.5),
SkyChart.Star("Alpherg", 22.8709, 15.3458, 3.62, 349.6, "G8III", "Pisces", null, null, 356.8),
SkyChart.Star("Alrescha", 30.5118, 2.7638, 3.82, 150.6, "A2", "Pisces", null, null, 55.1),
SkyChart.Star("Fumalsamakah", 345.9692, 3.82, 4.48, 408.2, "B6Ve", "Pisces", null, null, 220.2),
SkyChart.Star("Torcular", 26.3485, 9.1577, 4.26, 279.5, "K0III", "Pisces", null, null, 126.5),
SkyChart.Star("γ Piscium", 349.2914, 3.2823, 3.7, 138.0, "G7III", "Pisces", null, null, 51.6),
SkyChart.Star("δ Piscium", 12.1706, 7.5851, 4.44, 311.2, "K5III", "Pisces", null, null, 132.8),
SkyChart.Star("ε Piscium", 15.7359, 7.8901, 4.27, 181.8, "K0III", "Pisces", null, null, 53.0),
SkyChart.Star("θ Piscium", 351.9921, 6.379, 4.27, 148.5, "K1III", "Pisces", null, null, 35.4),
SkyChart.Star("ι Piscium", 354.9877, 5.6263, 4.13, 44.7, "F7V", "Pisces", null, null, 3.65),
SkyChart.Star("κ Piscium", 351.7331, 1.2556, 4.95, 153.5, "A0p", "Pisces", null, null, 20.2),
SkyChart.Star("λ Piscium", 355.5117, 1.78, 4.49, 106.6, "A7V", "Pisces", null, null, 14.9),
SkyChart.Star("μ Piscium", 22.5463, 6.1438, 4.84, 304.0, "K4III", "Pisces", null, null, 87.7),
SkyChart.Star("ν Piscium", 25.3579, 5.4876, 4.45, 363.2, "K3III", "Pisces", null, null, 179.3),
SkyChart.Star("ξ Piscium", 28.389, 3.1875, 4.61, 179.1, "K0III SB", "Pisces", null, null, 37.6),
SkyChart.Star("τ Piscium", 17.9151, 30.0896, 4.51, 168.8, "K0III-IV", "Pisces", null, null, 36.6),
SkyChart.Star("υ Piscium", 19.8666, 27.2641, 4.74, 308.0, "A3V", "Pisces", null, null, 98.7),
SkyChart.Star("φ Piscium", 18.4373, 24.5837, 4.67, 446.2, "K0III", "Pisces", null, null, 220.8),
SkyChart.Star("χ Piscium", 17.8634, 21.0346, 4.66, 383.7, "K0III", "Pisces", null, null, 164.9),
SkyChart.Star("ω Piscium", 359.8279, 6.8633, 4.03, 104.3, "F4IV", "Pisces", null, null, 21.8),
SkyChart.Star("β Piscis Austrini", 337.8764, -32.3461, 4.29, 142.8, "A1V", "Piscis Austrinus", null, null, 32.1),
SkyChart.Star("γ Piscis Austrini", 343.1314, -32.8755, 4.46, 215.4, "A0III", "Piscis Austrinus", null, null, 62.5),
SkyChart.Star("δ Piscis Austrini", 343.9871, -32.5396, 4.2, 154.1, "G8III", "Piscis Austrinus", null, null, 40.6),
SkyChart.Star("ε Piscis Austrini", 340.1639, -27.0436, 4.18, 486.8, "B8V", "Piscis Austrinus", null, null, 413.0),
SkyChart.Star("ι Piscis Austrini", 326.2367, -33.0258, 4.35, 204.2, "B9.5V", "Piscis Austrinus", null, null, 62.1),
SkyChart.Star("μ Piscis Austrini", 332.0958, -32.9885, 4.5, 135.8, "A2V", "Piscis Austrinus", null, null, 23.9),
SkyChart.Star("τ Piscis Austrini", 332.5364, -32.5484, 4.94, 59.6, "F6V", "Piscis Austrinus", null, null, 3.08),
SkyChart.Star("υ Piscis Austrini", 332.1081, -34.0438, 4.99, 424.1, "K4III", "Piscis Austrinus", null, null, 148.6),
SkyChart.Star("1 Puppis", 115.8849, -28.4109, 4.63, 772.9, "K5III", "Puppis", null, null, 687.4),
SkyChart.Star("11 Puppis", 119.2148, -22.8801, 4.2, 521.8, "F7/F8II", "Puppis", null, null, 466.0),
SkyChart.Star("16 Puppis", 122.2568, -19.245, 4.4, 465.3, "B5V", "Puppis", null, null, 307.9),
SkyChart.Star("19 Puppis", 122.8179, -12.927, 4.72, 176.7, "K0III", "Puppis", null, null, 33.1),
SkyChart.Star("20 Puppis", 123.3332, -15.7882, 4.99, 869.7, "G5Ib/II", "Puppis", null, null, 625.2),
SkyChart.Star("3 Puppis", 115.9519, -28.9548, 3.94, null, "A2Iab", "Puppis", null, null, null),
SkyChart.Star("Azmidi", 117.3236, -24.8598, 3.34, 1199.1, "G6Ia", "Puppis", null, null, 5430.0),
SkyChart.Star("HR 2549", 102.7181, -34.3673, 4.99, 815.4, "K2/K3III", "Puppis", null, null, 549.5),
SkyChart.Star("HR 2608", 104.0666, -48.7211, 4.94, 860.6, "M1III", "Puppis", null, null, 640.9),
SkyChart.Star("HR 2672", 105.9734, -49.5839, 4.92, 197.6, "A4IV", "Puppis", null, null, 34.4),
SkyChart.Star("HR 2702", 107.2128, -39.6557, 4.83, 728.0, "B3IV/V", "Puppis", null, null, 507.7),
SkyChart.Star("HR 2740", 108.1402, -46.7593, 4.49, 69.9, "F0IV", "Puppis", null, null, 6.4),
SkyChart.Star("HR 2746", 108.3057, -45.1827, 4.87, 184.4, "Ap", "Puppis", null, null, 31.4),
SkyChart.Star("HR 2748", 108.3846, -44.6397, 4.42, 208.9, "M5e", "Puppis", null, null, 61.0),
SkyChart.Star("HR 2762", 108.6589, -48.2719, 4.75, 376.6, "B8/B9V", "Puppis", null, null, 146.2),
SkyChart.Star("HR 2787", 109.5767, -36.734, 4.65, 803.3, "B2V+", "Puppis", null, null, 729.1),
SkyChart.Star("HR 2874", 112.4642, -23.0243, 4.85, 3106.2, "A6Ib/II", "Puppis", null, null, 9070.0),
SkyChart.Star("HR 2881", 112.6775, -30.9623, 4.65, 1503.0, "G2Ib", "Puppis", null, null, 2554.0),
SkyChart.Star("HR 2902", 113.4498, -14.5239, 4.82, 1538.5, "A4Ia", "Puppis", null, null, 2287.0),
SkyChart.Star("HR 2906", 113.5133, -22.2961, 4.44, 82.5, "F6V", "Puppis", null, null, 9.33),
SkyChart.Star("HR 2922", 113.8454, -28.3693, 4.65, 221.6, "B8V", "Puppis", null, null, 55.5),
SkyChart.Star("HR 2937", 114.3421, -34.9685, 4.53, 360.4, "B8IV/V", "Puppis", null, null, 164.0),
SkyChart.Star("HR 2944", 114.5752, -25.3648, 4.69, 618.9, "B8IV", "Puppis", null, null, 417.3),
SkyChart.Star("HR 2948", 114.7078, -26.8038, 3.8, 346.6, "B5IV", "Puppis", null, null, 297.0),
SkyChart.Star("HR 2959", 115.0967, -15.2639, 4.98, 695.4, "K3III", "Puppis", null, null, 403.3),
SkyChart.Star("HR 2961", 114.8639, -38.308, 4.84, 555.6, "B3V", "Puppis", null, null, 293.0),
SkyChart.Star("HR 3017", 116.3137, -37.9686, 3.62, 1132.5, "K4III", "Puppis", null, null, 3743.0),
SkyChart.Star("HR 3046", 117.0841, -47.0777, 4.69, 232.3, "K0III", "Puppis", null, null, 58.8),
SkyChart.Star("HR 3055", 117.3096, -46.3732, 4.1, 1647.3, "B0III", "Puppis", null, null, 5091.0),
SkyChart.Star("HR 3080", 118.0543, -40.5758, 3.71, 352.6, "G5III", "Puppis", null, null, 333.9),
SkyChart.Star("HR 3084", 118.161, -38.8628, 4.49, 648.4, "B2V", "Puppis", null, null, 550.6),
SkyChart.Star("HR 3089", 118.2652, -49.613, 4.63, 758.5, "B1.5Vp", "Puppis", null, null, 662.5),
SkyChart.Star("HR 3090", 118.3257, -48.1029, 4.22, 1655.6, "B0.5Ib", "Puppis", null, null, 4605.0),
SkyChart.Star("HR 3113", 119.4171, -30.3346, 4.76, 1212.5, "A7III", "Puppis", null, null, 1501.0),
SkyChart.Star("HR 3129", 119.5602, -49.2449, 4.47, 959.3, "B1Vp + B2", "Puppis", null, null, 1228.0),
SkyChart.Star("HR 3131", 119.9669, -18.3992, 4.61, 241.2, "A1V", "Puppis", null, null, 68.2),
SkyChart.Star("HR 3225", 122.8396, -39.6185, 4.44, 1698.7, "K4III", "Puppis", null, null, 3955.0),
SkyChart.Star("HR 3226", 122.8579, -42.9873, 4.73, null, "A7Ib", "Puppis", null, null, null),
SkyChart.Star("HR 3237", 123.373, -35.8995, 4.78, 929.2, "B2ne", "Puppis", null, null, 865.4),
SkyChart.Star("HR 3243", 123.5121, -40.3479, 4.42, 298.4, "K1II/III", "Puppis", null, null, 124.4),
SkyChart.Star("HR 3270", 124.6389, -36.6593, 4.44, 93.4, "A4m", "Puppis", null, null, 12.0),
SkyChart.Star("HR 3282", 125.346, -33.0544, 4.83, 1006.7, "K2/K3III", "Puppis", null, null, 970.1),
SkyChart.Star("Naos", 120.8961, -40.0031, 2.21, 1083.6, "O5IAf", "Puppis", null, null, 12555.0),
SkyChart.Star("Tureis", 121.8861, -24.3043, 2.83, 63.5, "F2mF5IIp", "Puppis", null, null, 24.4),
SkyChart.Star("ν Puppis", 99.4403, -43.1959, 3.17, 371.5, "B8III SB", "Puppis", null, null, 609.8),
SkyChart.Star("ο Puppis", 117.0215, -25.9372, 4.4, 1418.1, "B1IV:nne", "Puppis", null, null, 2860.0),
SkyChart.Star("π Puppis", 109.2857, -37.0975, 2.71, 807.3, "K3Ib", "Puppis", null, null, 4397.0),
SkyChart.Star("σ Puppis", 112.3077, -43.3014, 3.25, 193.7, "K5III SB", "Puppis", null, null, 153.9),
SkyChart.Star("τ Puppis", 102.484, -50.6146, 2.94, 182.0, "K0III", "Puppis", null, null, 180.8),
SkyChart.Star("α Pyxidis", 130.8981, -33.1864, 3.68, 879.1, "B1.5III", "Pyxis", null, null, 2134.0),
SkyChart.Star("β Pyxidis", 130.0256, -35.3084, 3.97, 416.0, "G5II/III", "Pyxis", null, null, 365.8),
SkyChart.Star("γ Pyxidis", 132.6331, -27.7098, 4.02, 207.3, "K3III", "Pyxis", null, null, 86.8),
SkyChart.Star("δ Pyxidis", 133.8815, -27.6819, 4.87, 247.3, "A3IV", "Pyxis", null, null, 56.4),
SkyChart.Star("ζ Pyxidis", 129.927, -29.5611, 4.86, 244.3, "G5III", "Pyxis", null, null, 55.6),
SkyChart.Star("θ Pyxidis", 140.3733, -25.9654, 4.71, 502.6, "M0III", "Pyxis", null, null, 270.1),
SkyChart.Star("κ Pyxidis", 137.012, -25.8585, 4.62, 560.4, "K4/K5III", "Pyxis", null, null, 364.8),
SkyChart.Star("λ Pyxidis", 140.8011, -28.8339, 4.71, 192.1, "G8III", "Pyxis", null, null, 39.4),
SkyChart.Star("α Reticuli", 63.6061, -62.4739, 3.33, 161.6, "G7III", "Reticulum", null, null, 99.5),
SkyChart.Star("β Reticuli", 56.0489, -64.8069, 3.84, 97.4, "K0IV SB", "Reticulum", null, null, 22.6),
SkyChart.Star("γ Reticuli", 60.2242, -62.1593, 4.48, 469.3, "M4III", "Reticulum", null, null, 291.1),
SkyChart.Star("δ Reticuli", 59.6864, -61.4002, 4.56, 526.1, "M2III", "Reticulum", null, null, 339.8),
SkyChart.Star("ε Reticuli", 64.1211, -59.3022, 4.44, 59.5, "K2IV", "Reticulum", null, null, 4.85),
SkyChart.Star("ι Reticuli", 60.3255, -61.0788, 4.97, 319.1, "K4III", "Reticulum", null, null, 85.7),
SkyChart.Star("κ Reticuli", 52.3434, -62.9375, 4.71, 70.7, "F5IV-V", "Reticulum", null, null, 5.35),
SkyChart.Star("Sham", 295.0241, 18.0139, 4.39, 425.2, "G0II", "Sagitta", null, null, 259.7),
SkyChart.Star("β Sagittae", 295.2622, 17.476, 4.39, 439.6, "G8II", "Sagitta", null, null, 277.5),
SkyChart.Star("γ Sagittae", 299.6893, 19.4921, 3.51, 258.4, "K5III", "Sagitta", null, null, 215.8),
SkyChart.Star("δ Sagittae", 296.8469, 18.5343, 3.68, 594.1, "M2II + B6", "Sagitta", null, null, 974.5),
SkyChart.Star("11 Sagittarii", 272.9305, -23.7012, 4.96, 256.0, "K0III", "Sagittarius", null, null, 55.7),
SkyChart.Star("21 Sagittarii", 276.3377, -20.5417, 4.81, 410.3, "A1/A2V", "Sagittarius", null, null, 164.1),
SkyChart.Star("3 Sagittarii", 266.8901, -27.8308, 4.53, 985.4, "F7II", "Sagittarius", null, null, 1226.0),
SkyChart.Star("4 Sagittarii", 269.9481, -23.8161, 4.74, 415.5, "B9V", "Sagittarius", null, null, 179.6),
SkyChart.Star("43 Sagittarii", 289.4087, -18.9529, 4.88, 481.8, "K0III", "Sagittarius", null, null, 212.2),
SkyChart.Star("52 Sagittarii", 294.1768, -24.8836, 4.59, 189.6, "B8/B9V", "Sagittarius", null, null, 42.9),
SkyChart.Star("56 Sagittarii", 296.5906, -19.7611, 4.87, 207.6, "K0III", "Sagittarius", null, null, 39.8),
SkyChart.Star("59 Sagittarii", 299.2368, -27.1699, 4.54, 832.0, "K3III", "Sagittarius", null, null, 866.2),
SkyChart.Star("60 Sagittarii", 299.7383, -26.1958, 4.84, 313.3, "G8II/III", "Sagittarius", null, null, 93.2),
SkyChart.Star("62 Sagittarii", 300.6645, -27.7098, 4.43, 448.6, "M4III", "Sagittarius", null, null, 278.5),
SkyChart.Star("Ainalrami", 283.5424, -22.7448, 4.86, 1124.7, "K1II", "Sagittarius", null, null, 1178.0),
SkyChart.Star("Albaldah", 287.441, -21.0236, 2.88, 509.6, "F2II/III", "Sagittarius", null, null, 1498.0),
SkyChart.Star("Arkab Posterior", 290.8046, -44.7998, 4.27, 134.2, "F2III", "Sagittarius", null, null, 28.9),
SkyChart.Star("Arkab Prior", 290.6595, -44.459, 3.96, 313.6, "B9V", "Sagittarius", null, null, 209.9),
SkyChart.Star("HR 6693", 269.772, -30.253, 5.0, 1012.9, "K5/M0III", "Sagittarius", null, null, 840.2),
SkyChart.Star("HR 6766", 272.0207, -28.4571, 4.55, 339.0, "K0IIICNpvar", "Sagittarius", null, null, 142.4),
SkyChart.Star("HR 6842", 274.5133, -27.0426, 4.66, 762.0, "K3III", "Sagittarius", null, null, 650.4),
SkyChart.Star("HR 7029", 281.0807, -35.642, 4.86, 466.6, "B2V", "Sagittarius", null, null, 202.9),
SkyChart.Star("HR 7120", 283.7797, -22.6713, 5.0, 273.9, "K1Ib/II", "Sagittarius", null, null, 61.4),
SkyChart.Star("HR 7150", 284.4325, -21.1067, 3.52, 365.2, "G8/K0II/III", "Sagittarius", null, null, 427.0),
SkyChart.Star("HR 7652", 300.8894, -37.9407, 4.77, 366.5, "K4III", "Sagittarius", null, null, 135.9),
SkyChart.Star("HR 7659", 301.0816, -32.0563, 4.99, 290.7, "K1III/IV", "Sagittarius", null, null, 69.8),
SkyChart.Star("Polis", 273.4409, -21.0588, 3.84, null, "B2III:", "Sagittarius", null, null, null),
SkyChart.Star("Rukbat", 290.9715, -40.6159, 3.96, 181.8, "B8V", "Sagittarius", null, null, 70.5),
SkyChart.Star("Terebellum", 298.9598, -26.2995, 4.7, 84.8, "G3/G5III", "Sagittarius", null, null, 7.76),
SkyChart.Star("γ¹ Sagittarii", 271.2551, -29.5801, 4.66, 869.7, "G0Ib/II", "Sagittarius", null, null, 847.2),
SkyChart.Star("η Sagittarii", 274.4069, -36.7617, 3.1, 145.9, "M2III", "Sagittarius", null, null, 100.4),
SkyChart.Star("θ¹ Sagittarii", 299.9341, -35.2763, 4.37, 518.5, "B2.5IV", "Sagittarius", null, null, 393.4),
SkyChart.Star("ι Sagittarii", 298.8154, -41.8683, 4.12, 181.8, "K0III", "Sagittarius", null, null, 60.9),
SkyChart.Star("ο Sagittarii", 286.1707, -21.7415, 3.76, 142.1, "K0III", "Sagittarius", null, null, 51.8),
SkyChart.Star("ρ¹ Sagittarii", 290.4182, -17.8472, 3.92, 127.0, "F0III/IV", "Sagittarius", null, null, 35.7),
SkyChart.Star("υ Sagittarii", 290.4318, -15.955, 4.52, 1782.3, "F2p", "Sagittarius", null, null, 4048.0),
SkyChart.Star("ψ Sagittarii", 288.8851, -25.2567, 4.86, 298.4, "K0/K1III+", "Sagittarius", null, null, 82.9),
SkyChart.Star("1 Scorpii", 237.7448, -25.7513, 4.63, 494.9, "B1.5Vn", "Scorpius", null, null, 282.1),
SkyChart.Star("13 Scorpii", 243.0759, -27.9264, 4.58, 478.9, "B2V", "Scorpius", null, null, 276.4),
SkyChart.Star("2 Scorpii", 238.403, -25.3271, 4.59, 502.6, "B2.5Vn", "Scorpius", null, null, 301.7),
SkyChart.Star("22 Scorpii", 247.552, -25.1152, 4.79, 413.4, "B3V", "Scorpius", null, null, 169.8),
SkyChart.Star("Acrab", 241.3593, -19.8055, 2.56, 404.2, "B0.5V", "Scorpius", null, null, 1266.0),
SkyChart.Star("Fuyue", 267.4645, -37.0433, 3.19, 125.8, "K0/K1III", "Scorpius", null, null, 68.7),
SkyChart.Star("Graffias", 241.0916, -11.3746, 4.84, 79.4, "F6 IV-V", "Scorpius", null, null, 5.98),
SkyChart.Star("HR 5969", 240.8359, -25.8652, 4.96, 207.6, "K3III", "Scorpius", null, null, 36.6),
SkyChart.Star("HR 6070", 244.5746, -28.614, 4.8, 134.7, "A0V:", "Scorpius", null, null, 17.8),
SkyChart.Star("HR 6143", 247.8456, -34.7044, 4.24, 554.7, "B2III-IV", "Scorpius", null, null, 507.2),
SkyChart.Star("HR 6166", 249.0936, -35.2553, 4.18, 342.6, "K5III", "Scorpius", null, null, 204.6),
SkyChart.Star("HR 6334", 256.2056, -34.1229, 4.83, null, "B2Iab", "Scorpius", null, null, null),
SkyChart.Star("HR 6546", 264.1368, -38.6353, 4.26, 165.8, "G8/K0III/IV", "Scorpius", null, null, 44.5),
SkyChart.Star("HR 6628", 267.2937, -31.7032, 4.79, 556.6, "B8Ib/II", "Scorpius", null, null, 307.9),
SkyChart.Star("HR 6675", 269.1976, -44.3422, 4.85, 289.9, "K2III", "Scorpius", null, null, 79.0),
SkyChart.Star("HR 6682", 269.4492, -41.7163, 4.88, 451.7, "M0III", "Scorpius", null, null, 186.6),
SkyChart.Star("Iklil", 239.2212, -29.2141, 3.87, 472.0, "B2IV/V", "Scorpius", null, null, 516.7),
SkyChart.Star("Larawag", 252.5412, -34.2932, 2.29, 63.7, "K2IIIb", "Scorpius", null, null, 40.3),
SkyChart.Star("Pipirima", 253.0839, -38.0175, 3.56, 474.1, "B2IV", "Scorpius", null, null, 693.1),
SkyChart.Star("Xamidimura", 252.9676, -38.0474, 3.0, 501.0, "B1.5IV + B", "Scorpius", null, null, 1297.0),
SkyChart.Star("ζ² Scorpii", 253.646, -42.3613, 3.62, 132.3, "K4III", "Scorpius", null, null, 51.1),
SkyChart.Star("ζ¹ Scorpii", 253.4989, -42.362, 4.7, 2568.2, "B1Iae", "Scorpius", null, null, 7119.0),
SkyChart.Star("η Scorpii", 258.0383, -43.2392, 3.32, 73.5, "F3p", "Scorpius", null, null, 20.8),
SkyChart.Star("ι² Scorpii", 267.5463, -40.0904, 4.78, 2548.1, "A6Ib", "Scorpius", null, null, 6510.0),
SkyChart.Star("ι¹ Scorpii", 266.8962, -40.127, 2.99, 1929.9, "F3Ia", "Scorpius", null, null, 19427.0),
SkyChart.Star("ο Scorpii", 245.1591, -24.1693, 4.55, 879.1, "A4II/III", "Scorpius", null, null, 957.6),
SkyChart.Star("ψ Scorpii", 243.0, -10.0643, 4.93, 155.6, "A3IV", "Scorpius", null, null, 21.1),
SkyChart.Star("ω² Scorpii", 241.8514, -20.8688, 4.31, 290.7, "G6/G8III", "Scorpius", null, null, 130.6),
SkyChart.Star("ω¹ Scorpii", 241.7018, -20.6692, 3.93, 471.3, "B1V", "Scorpius", null, null, 487.1),
SkyChart.Star("α Sculptoris", 14.6515, -29.3574, 4.3, 776.6, "B7IIIp", "Sculptor", null, null, 941.0),
SkyChart.Star("β Sculptoris", 353.2427, -37.8183, 4.38, 174.0, "B9.5IVMNpe", "Sculptor", null, null, 43.9),
SkyChart.Star("γ Sculptoris", 349.706, -32.532, 4.41, 182.2, "K1III", "Sculptor", null, null, 46.8),
SkyChart.Star("δ Sculptoris", 357.2314, -28.1303, 4.59, 137.4, "A0V", "Sculptor", null, null, 22.6),
SkyChart.Star("η Sculptoris", 6.9821, -33.0072, 4.86, 451.7, "M2/M3III", "Sculptor", null, null, 190.0),
SkyChart.Star("α Scuti", 278.8018, -8.2441, 3.85, 199.1, "K2III", "Scutum", null, null, 93.6),
SkyChart.Star("β Scuti", 281.7936, -4.7479, 4.22, 916.2, "G5II", "Scutum", null, null, 1410.0),
SkyChart.Star("γ Scuti", 277.2994, -14.5658, 4.67, 319.4, "A1IV/V", "Scutum", null, null, 113.2),
SkyChart.Star("δ Scuti", 280.5684, -9.0525, 4.7, 202.5, "F2IIIp d Del", "Scutum", null, null, 44.3),
SkyChart.Star("ε Scuti", 280.8802, -8.2752, 4.88, 538.2, "G8II", "Scutum", null, null, 265.0),
SkyChart.Star("ζ Scuti", 275.9149, -8.9344, 4.66, 206.7, "K0III", "Scutum", null, null, 47.8),
SkyChart.Star("η Scuti", 284.2653, -5.8463, 4.83, 202.3, "K1III", "Scutum", null, null, 39.2),
SkyChart.Star("Alya", 284.0549, 4.2036, 4.62, 154.6, "A5V", "Serpens", null, null, 27.8),
SkyChart.Star("Gudja", 237.1849, 18.1416, 4.09, 381.9, "M1III", "Serpens", null, null, 276.2),
SkyChart.Star("Unukalhai", 236.067, 6.4256, 2.63, 74.0, "K2III", "Serpens", null, null, 39.7),
SkyChart.Star("β Serpentis", 236.5469, 15.4218, 3.65, 155.1, "A3V", "Serpens", null, null, 68.3),
SkyChart.Star("γ Serpentis", 239.1132, 15.6616, 3.85, 36.7, "F6V", "Serpens", null, null, 3.18),
SkyChart.Star("δ Serpentis", 233.7006, 10.5389, 3.8, 228.1, "F0IV", "Serpens", null, null, 128.6),
SkyChart.Star("ε Serpentis", 237.704, 4.4777, 3.71, 70.4, "A2m", "Serpens", null, null, 13.3),
SkyChart.Star("ζ Serpentis", 270.1209, -3.6903, 4.62, 76.8, "F3V", "Serpens", null, null, 6.85),
SkyChart.Star("η Serpentis", 275.3275, -2.8988, 3.23, 60.5, "K0III-IV", "Serpens", null, null, 15.3),
SkyChart.Star("ι Serpentis", 235.3877, 19.6704, 4.51, 190.1, "A1V", "Serpens", null, null, 46.4),
SkyChart.Star("λ Serpentis", 236.6109, 7.3531, 4.42, 39.5, "G0Vvar", "Serpens", null, null, 2.18),
SkyChart.Star("μ Serpentis", 237.405, -3.4302, 3.54, 169.6, "A0V", "Serpens", null, null, 90.4),
SkyChart.Star("ν Serpentis", 260.2069, -12.8469, 4.32, 203.2, "A0/A1V", "Serpens", null, null, 63.3),
SkyChart.Star("ξ Serpentis", 264.3967, -15.3986, 3.54, 105.3, "F0IIIp", "Serpens", null, null, 34.8),
SkyChart.Star("ο Serpentis", 265.3536, -12.8753, 4.24, 173.2, "A2Va", "Serpens", null, null, 49.5),
SkyChart.Star("π Serpentis", 240.5737, 22.8045, 4.82, 179.0, "A3V", "Serpens", null, null, 31.0),
SkyChart.Star("ρ Serpentis", 237.8163, 20.9779, 4.74, 374.9, "K5III", "Serpens", null, null, 146.2),
SkyChart.Star("σ Serpentis", 245.5181, 1.029, 4.82, 88.9, "F0V", "Serpens", null, null, 7.64),
SkyChart.Star("α Sextantis", 151.9845, -0.3716, 4.48, 283.4, "A0III", "Sextans", null, null, 106.2),
SkyChart.Star("10 Tauri", 54.2183, 0.4017, 4.29, 45.5, "F9V", "Taurus", null, null, 3.27),
SkyChart.Star("104 Tauri", 76.8625, 18.6451, 4.91, 50.3, "G4V", "Taurus", null, null, 2.25),
SkyChart.Star("109 Tauri", 79.8192, 22.0965, 4.96, 247.3, "G8III", "Taurus", null, null, 52.0),
SkyChart.Star("111 Tauri", 81.1061, 17.3835, 5.0, 46.9, "F8V SB", "Taurus", null, null, 1.8),
SkyChart.Star("114 Tauri", 81.9087, 21.937, 4.88, 624.8, "B2.5IV", "Taurus", null, null, 357.1),
SkyChart.Star("119 Tauri", 83.0531, 18.5942, 4.32, 1792.1, "M2Ib", "Taurus", null, null, 4920.0),
SkyChart.Star("126 Tauri", 85.3238, 16.5341, 4.84, 635.8, "B3IV", "Taurus", null, null, 383.4),
SkyChart.Star("132 Tauri", 87.254, 24.5675, 4.88, 363.6, "G8IIIvar", "Taurus", null, null, 120.9),
SkyChart.Star("134 Tauri", 87.3872, 12.6513, 4.89, 248.8, "B9IV", "Taurus", null, null, 56.1),
SkyChart.Star("136 Tauri", 88.3319, 27.6123, 4.56, 423.0, "A0V", "Taurus", null, null, 219.8),
SkyChart.Star("139 Tauri", 89.4986, 25.9539, 4.81, 1553.1, "B1Ib", "Taurus", null, null, 2353.0),
SkyChart.Star("37 Tauri", 61.1738, 22.0819, 4.36, 187.1, "K0III", "Taurus", null, null, 51.7),
SkyChart.Star("47 Tauri", 63.4849, 9.2638, 4.84, 331.8, "G5III", "Taurus", null, null, 104.4),
SkyChart.Star("5 Tauri", 52.7182, 12.9367, 4.14, 342.2, "K0II-III", "Taurus", null, null, 211.8),
SkyChart.Star("71 Tauri", 66.5864, 15.6183, 4.48, 160.1, "F0V", "Taurus", null, null, 33.9),
SkyChart.Star("75 Tauri", 67.1099, 16.3597, 4.96, 186.7, "K2IIIvar", "Taurus", null, null, 29.6),
SkyChart.Star("88 Tauri", 68.9136, 10.1608, 4.25, 156.2, "A5m", "Taurus", null, null, 39.8),
SkyChart.Star("90 Tauri", 69.5394, 12.5108, 4.27, 153.6, "A6V", "Taurus", null, null, 37.8),
SkyChart.Star("Alcyone", 56.8712, 24.1051, 2.85, 403.2, "B7III", "Taurus", null, null, 963.8),
SkyChart.Star("Atlas", 57.2906, 24.0534, 3.62, 382.4, "B8III", "Taurus", null, null, 426.6),
SkyChart.Star("Chamukuy", 67.1656, 15.8709, 3.4, 150.4, "A7III", "Taurus", null, null, 80.8),
SkyChart.Star("Electra", 56.2189, 24.1133, 3.72, 404.7, "B6III", "Taurus", null, null, 435.7),
SkyChart.Star("HR 1427", 67.6401, 16.194, 4.78, 140.9, "A6IV", "Taurus", null, null, 19.9),
SkyChart.Star("Maia", 56.4567, 24.3677, 3.87, 383.3, "B8III", "Taurus", null, null, 340.4),
SkyChart.Star("Merope", 56.5816, 23.9484, 4.14, 380.1, "B6IV", "Taurus", null, null, 261.3),
SkyChart.Star("Secunda Hyadum", 65.7337, 17.5425, 3.77, 155.6, "G8III", "Taurus", null, null, 61.5),
SkyChart.Star("Taygeta", 56.3021, 24.4673, 4.3, 409.2, "B6V", "Taurus", null, null, 261.3),
SkyChart.Star("δ² Tauri", 66.024, 17.4441, 4.8, 161.4, "A7V", "Taurus", null, null, 25.6),
SkyChart.Star("δ³ Tauri", 66.3724, 17.9279, 4.3, 148.5, "A2IV", "Taurus", null, null, 34.4),
SkyChart.Star("θ¹ Tauri", 67.1437, 15.9622, 3.84, 154.4, "G7III", "Taurus", null, null, 56.8),
SkyChart.Star("ι Tauri", 75.7739, 21.59, 4.62, 172.8, "A7V", "Taurus", null, null, 34.7),
SkyChart.Star("κ¹ Tauri", 66.3423, 22.2939, 4.21, 153.9, "A7IV-V", "Taurus", null, null, 40.1),
SkyChart.Star("λ Tauri", 60.1701, 12.4903, 3.41, 483.9, "B3V + A", "Taurus", null, null, 829.5),
SkyChart.Star("μ Tauri", 63.8836, 8.8924, 4.27, 455.5, "B3IV", "Taurus", null, null, 332.7),
SkyChart.Star("ν Tauri", 60.7891, 5.9893, 3.91, 116.9, "A1V", "Taurus", null, null, 30.6),
SkyChart.Star("ξ Tauri", 51.7923, 9.7327, 3.73, 209.1, "B9Vn", "Taurus", null, null, 115.2),
SkyChart.Star("ο Tauri", 51.2033, 9.0289, 3.61, 291.0, "G8III", "Taurus", null, null, 249.3),
SkyChart.Star("π Tauri", 66.6516, 14.7138, 4.69, 416.5, "G8III", "Taurus", null, null, 189.0),
SkyChart.Star("ρ Tauri", 68.4621, 14.8444, 4.65, 158.3, "A8V", "Taurus", null, null, 28.3),
SkyChart.Star("σ² Tauri", 69.8187, 15.918, 4.67, 155.5, "A5Vn", "Taurus", null, null, 26.8),
SkyChart.Star("τ Tauri", 70.5613, 22.9569, 4.27, 398.2, "B3V", "Taurus", null, null, 254.4),
SkyChart.Star("υ Tauri", 66.5769, 22.8136, 4.28, 153.8, "A8Vn", "Taurus", null, null, 37.6),
SkyChart.Star("φ Tauri", 65.0884, 27.3508, 4.97, 321.0, "K1III", "Taurus", null, null, 86.8),
SkyChart.Star("ω² Tauri", 64.3153, 20.5786, 4.93, 94.4, "A3m", "Taurus", null, null, 7.78),
SkyChart.Star("α Telescopii", 276.7434, -45.9685, 3.49, 277.8, "B3IV", "Telescopium", null, null, 254.0),
SkyChart.Star("δ¹ Telescopii", 277.9393, -45.9148, 4.92, 707.5, "B6IV", "Telescopium", null, null, 441.0),
SkyChart.Star("ε Telescopii", 272.8074, -45.9544, 4.52, 418.1, "G5III", "Telescopium", null, null, 222.8),
SkyChart.Star("ζ Telescopii", 277.2076, -49.0706, 4.1, 126.2, "G8/K0III", "Telescopium", null, null, 29.9),
SkyChart.Star("ι Telescopii", 293.8041, -48.0992, 4.88, 370.6, "G9III", "Telescopium", null, null, 125.7),
SkyChart.Star("λ Telescopii", 284.6157, -52.9386, 4.85, 611.9, "A0V", "Telescopium", null, null, 351.9),
SkyChart.Star("ξ Telescopii", 301.8465, -52.8808, 4.93, 1080.0, "M1II", "Telescopium", null, null, 1019.0),
SkyChart.Star("6 Trianguli", 33.0929, 30.3031, 4.94, 290.7, "F5V comp SB", "Triangulum", null, null, 73.1),
SkyChart.Star("Mothallah", 28.2704, 29.5788, 3.42, 63.3, "F6IV", "Triangulum", null, null, 14.1),
SkyChart.Star("β Trianguli", 32.3859, 34.9873, 3.0, 126.9, "A5III", "Triangulum", null, null, 83.1),
SkyChart.Star("γ Trianguli", 34.3286, 33.8472, 4.03, 112.3, "A1Vnn", "Triangulum", null, null, 25.2),
SkyChart.Star("δ Trianguli", 34.2629, 34.2242, 4.84, 35.2, "G0V", "Triangulum", null, null, 1.17),
SkyChart.Star("Atria", 252.1662, -69.0277, 1.91, 390.6, "K2IIb-IIIa", "Triangulum Australe", null, null, 2152.0),
SkyChart.Star("β Trianguli Australis", 238.7862, -63.4307, 2.83, 40.4, "F2III", "Triangulum Australe", null, null, 9.84),
SkyChart.Star("γ Trianguli Australis", 229.7277, -68.6795, 2.87, 183.9, "A1V", "Triangulum Australe", null, null, 196.8),
SkyChart.Star("δ Trianguli Australis", 243.8595, -63.6857, 3.86, 607.4, "G5II", "Triangulum Australe", null, null, 863.0),
SkyChart.Star("ε Trianguli Australis", 234.18, -66.317, 4.11, 201.7, "K0III", "Triangulum Australe", null, null, 75.6),
SkyChart.Star("ζ Trianguli Australis", 247.1163, -70.0844, 4.9, 39.5, "F9V", "Triangulum Australe", null, null, 1.4),
SkyChart.Star("α Tucanae", 334.6256, -60.2596, 2.87, 199.7, "K3III", "Tucana", null, null, 232.3),
SkyChart.Star("β¹ Tucanae", 7.8859, -62.9582, 4.36, 135.1, "B9V", "Tucana", null, null, 26.9),
SkyChart.Star("γ Tucanae", 349.3575, -58.2357, 3.99, 75.2, "F1III", "Tucana", null, null, 11.7),
SkyChart.Star("δ Tucanae", 336.833, -64.9664, 4.51, 250.9, "B8V", "Tucana", null, null, 80.9),
SkyChart.Star("ε Tucanae", 359.9789, -65.5771, 4.49, 373.2, "B9IV", "Tucana", null, null, 182.3),
SkyChart.Star("ζ Tucanae", 5.0121, -64.8748, 4.23, 28.0, "F9V", "Tucana", null, null, 1.3),
SkyChart.Star("η Tucanae", 359.3959, -64.2982, 5.0, 154.7, "A1V", "Tucana", null, null, 19.6),
SkyChart.Star("κ Tucanae", 18.9406, -68.8759, 4.25, 68.3, "F6IV", "Tucana", null, null, 7.63),
SkyChart.Star("ν Tucanae", 338.2502, -61.9821, 4.91, 290.2, "M4III", "Tucana", null, null, 74.9),
SkyChart.Star("15 Ursae Majoris", 137.2179, 51.6046, 4.46, 94.0, "Am", "Ursa Major", null, null, 11.9),
SkyChart.Star("18 Ursae Majoris", 139.0471, 54.0219, 4.8, 116.9, "A5V", "Ursa Major", null, null, 13.5),
SkyChart.Star("23 Ursae Majoris", 142.8818, 63.0619, 3.65, 77.7, "F0IV", "Ursa Major", null, null, 17.1),
SkyChart.Star("24 Ursae Majoris", 143.6205, 69.8303, 4.54, 104.1, "G4III-IV", "Ursa Major", null, null, 13.6),
SkyChart.Star("26 Ursae Majoris", 143.7061, 52.0515, 4.47, 262.2, "A2V", "Ursa Major", null, null, 91.7),
SkyChart.Star("36 Ursae Majoris", 157.6569, 55.9805, 4.82, 41.7, "F8V", "Ursa Major", null, null, 1.68),
SkyChart.Star("55 Ursae Majoris", 169.783, 38.1856, 4.76, 191.9, "A2V", "Ursa Major", null, null, 37.6),
SkyChart.Star("56 Ursae Majoris", 170.7066, 43.4827, 4.99, 532.9, "G8II", "Ursa Major", null, null, 234.6),
SkyChart.Star("78 Ursae Majoris", 195.1819, 56.3663, 4.93, 83.0, "F2V", "Ursa Major", null, null, 6.01),
SkyChart.Star("83 Ursae Majoris", 205.1845, 54.6816, 4.63, 523.5, "M2IIIvar", "Ursa Major", null, null, 315.6),
SkyChart.Star("Alcor", 201.3062, 54.988, 3.99, 81.7, "A5V SB", "Ursa Major", null, null, 13.9),
SkyChart.Star("Alkaphrah", 135.9064, 47.1565, 3.57, 358.4, "A1Vn", "Ursa Major", null, null, 392.6),
SkyChart.Star("Alula Australis", 169.5468, 31.5288, 4.33, 34.0, "G0 Ve", "Ursa Major", null, null, 1.75),
SkyChart.Star("Alula Borealis", 169.6197, 33.0943, 3.49, 399.2, "K3III SB", "Ursa Major", null, null, 524.3),
SkyChart.Star("HR 3403", 130.0536, 64.3279, 4.59, 256.0, "K2III", "Ursa Major", null, null, 78.3),
SkyChart.Star("HR 4072", 156.0327, 65.5664, 4.94, 339.4, "A0sp", "Ursa Major", null, null, 99.6),
SkyChart.Star("HR 4132", 158.308, 40.4256, 4.72, 112.9, "A7IV", "Ursa Major", null, null, 13.5),
SkyChart.Star("Muscida", 127.5665, 60.7182, 3.35, 179.1, "G4II-III", "Ursa Major", null, null, 120.0),
SkyChart.Star("Taiyangshou", 176.5127, 47.7794, 3.69, 183.6, "K0III", "Ursa Major", null, null, 92.3),
SkyChart.Star("Talitha", 134.8024, 48.0418, 3.12, 47.3, "A7IV", "Ursa Major", null, null, 10.4),
SkyChart.Star("Tania Australis", 155.5823, 41.4995, 3.06, 230.3, "M0III SB", "Ursa Major", null, null, 259.4),
SkyChart.Star("Tania Borealis", 154.2743, 42.9144, 3.45, 137.5, "A2IV", "Ursa Major", null, null, 64.5),
SkyChart.Star("θ Ursae Majoris", 143.2157, 51.6773, 3.17, 44.0, "F6IV", "Ursa Major", null, null, 8.53),
SkyChart.Star("ρ Ursae Majoris", 135.6363, 67.6296, 4.74, 314.5, "M3III", "Ursa Major", null, null, 102.9),
SkyChart.Star("σ² Ursae Majoris", 137.5981, 67.134, 4.8, 66.5, "F7IV-V", "Ursa Major", null, null, 4.35),
SkyChart.Star("τ Ursae Majoris", 137.7291, 63.5136, 4.67, 126.3, "Am", "Ursa Major", null, null, 17.7),
SkyChart.Star("υ Ursae Majoris", 147.748, 59.0387, 3.78, 116.2, "F0IV", "Ursa Major", null, null, 34.0),
SkyChart.Star("φ Ursae Majoris", 148.0265, 54.0643, 4.55, 508.8, "A3IV", "Ursa Major", null, null, 320.9),
SkyChart.Star("ψ Ursae Majoris", 167.4159, 44.4985, 3.0, 144.5, "K1III", "Ursa Major", null, null, 107.8),
SkyChart.Star("ω Ursae Majoris", 163.4947, 43.19, 4.66, 246.3, "A1Vs", "Ursa Major", null, null, 68.0),
SkyChart.Star("4 Ursae Minoris", 212.2125, 77.5475, 4.8, 456.8, "K3III", "Ursa Minor", null, null, 205.5),
SkyChart.Star("5 Ursae Minoris", 216.8814, 75.696, 4.25, 358.8, "K4III", "Ursa Minor", null, null, 210.3),
SkyChart.Star("HR 5589", 224.3961, 65.9325, 4.63, 459.4, "M5III", "Ursa Minor", null, null, 243.0),
SkyChart.Star("Yildun", 263.0538, 86.5865, 4.35, 172.1, "A1Vn", "Ursa Minor", null, null, 44.1),
SkyChart.Star("ε Ursae Minoris", 251.4924, 82.0373, 4.21, 304.0, "G5IIIvar", "Ursa Minor", null, null, 156.6),
SkyChart.Star("ζ Ursae Minoris", 236.0145, 77.7945, 4.29, 369.0, "A3Vn", "Ursa Minor", null, null, 214.4),
SkyChart.Star("η Ursae Minoris", 244.3769, 75.7553, 4.95, 97.0, "F5V", "Ursa Minor", null, null, 8.06),
SkyChart.Star("θ Ursae Minoris", 232.8543, 77.3494, 5.0, 856.1, "K5III", "Ursa Minor", null, null, 599.8),
SkyChart.Star("Alsephina", 131.1759, -54.7088, 1.93, 80.6, "A1V", "Vela", null, null, 89.8),
SkyChart.Star("HR 3294", 125.6321, -48.4904, 4.79, 1716.6, "B1V", "Vela", null, null, 2927.0),
SkyChart.Star("HR 3426", 129.411, -42.9891, 4.11, 1822.1, "A6II", "Vela", null, null, 6172.0),
SkyChart.Star("HR 3445", 130.1565, -46.6487, 3.77, null, "F3Ia", "Vela", null, null, null),
SkyChart.Star("HR 3447", 130.0733, -52.9219, 3.6, 493.4, "B3IV", "Vela", null, null, 723.8),
SkyChart.Star("HR 3452", 130.3047, -47.3171, 4.74, 2548.1, "A5II", "Vela", null, null, 6755.0),
SkyChart.Star("HR 3467", 130.6058, -53.114, 4.83, 484.6, "B3IV", "Vela", null, null, 224.9),
SkyChart.Star("HR 3477", 131.0998, -42.6493, 4.05, 228.9, "G5III", "Vela", null, null, 102.9),
SkyChart.Star("HR 3487", 131.5069, -46.0415, 3.87, 1853.2, "A1III", "Vela", null, null, 7958.0),
SkyChart.Star("HR 3520", 132.4485, -45.3079, 4.94, 1109.4, "A2III", "Vela", null, null, 1065.0),
SkyChart.Star("HR 3574", 134.0803, -52.7235, 4.68, 353.4, "B5V", "Vela", null, null, 137.3),
SkyChart.Star("HR 3591", 135.0226, -41.2536, 4.45, 210.4, "Fp", "Vela", null, null, 60.1),
SkyChart.Star("HR 3614", 136.0387, -47.0977, 3.75, 299.5, "K2III", "Vela", null, null, 232.3),
SkyChart.Star("HR 3654", 137.7683, -44.8679, 4.99, null, "B5Ia", "Vela", null, null, null),
SkyChart.Star("HR 3682", 138.903, -38.5699, 4.92, 224.6, "K1III", "Vela", null, null, 44.5),
SkyChart.Star("HR 3684", 138.9378, -37.4131, 4.63, 164.6, "F3/F5V", "Vela", null, null, 31.2),
SkyChart.Star("HR 3803", 142.8056, -57.0344, 3.16, 238.9, "K5III", "Vela", null, null, 254.4),
SkyChart.Star("HR 3836", 144.2066, -49.355, 4.34, 105.4, "A5V", "Vela", null, null, 16.7),
SkyChart.Star("HR 3912", 147.9195, -46.5476, 4.58, 1055.5, "G5Ib", "Vela", null, null, 1343.0),
SkyChart.Star("HR 3990", 152.2344, -51.8113, 4.85, 1331.2, "B3IV", "Vela", null, null, 1666.0),
SkyChart.Star("HR 4023", 153.6841, -42.1219, 3.85, 101.4, "A2V", "Vela", null, null, 24.3),
SkyChart.Star("HR 4063", 154.9032, -55.0293, 4.59, 1853.2, "K3II", "Vela", null, null, 4100.0),
SkyChart.Star("HR 4074", 155.2284, -56.0432, 4.5, 1148.4, "B3III", "Vela", null, null, 1711.0),
SkyChart.Star("HR 4080", 155.5816, -41.65, 4.82, 203.8, "K1IIIvar", "Vela", null, null, 40.1),
SkyChart.Star("HR 4134", 157.8416, -53.7155, 4.89, 71.1, "F6V", "Vela", null, null, 4.58),
SkyChart.Star("HR 4167", 159.3258, -48.2256, 3.84, 87.5, "A3m+", "Vela", null, null, 18.3),
SkyChart.Star("HR 4180", 159.8267, -55.6033, 4.29, 840.6, "G2II", "Vela", null, null, 1113.0),
SkyChart.Star("HR 4293", 165.0386, -42.2259, 4.37, 196.2, "A3IV", "Vela", null, null, 56.3),
SkyChart.Star("Markeb", 140.5284, -55.0107, 2.47, 572.2, "B2IV", "Vela", null, null, 2757.0),
SkyChart.Star("Suhail", 136.999, -43.4326, 2.23, 544.5, "K4Ib-II", "Vela", null, null, 3113.0),
SkyChart.Star("γ² Velorum", 122.3831, -47.3366, 1.75, 1117.0, "WC8 + O9I", "Vela", null, null, 20380.0),
SkyChart.Star("μ Velorum", 161.6923, -49.4203, 2.69, 117.2, "G5III SB", "Vela", null, null, 94.4),
SkyChart.Star("φ Velorum", 149.2156, -54.5678, 3.52, 1591.0, "B5Ib", "Vela", null, null, 8098.0),
SkyChart.Star("ψ Velorum", 142.6751, -40.4668, 3.6, 61.4, "F2IV", "Vela", null, null, 11.2),
SkyChart.Star("109 Virginis", 221.5622, 1.8929, 3.73, 134.5, "A0V", "Virgo", null, null, 47.7),
SkyChart.Star("110 Virginis", 225.7252, 2.0913, 4.39, 195.4, "K0III", "Virgo", null, null, 54.9),
SkyChart.Star("16 Virginis", 185.0874, 3.3126, 4.97, 308.0, "K1III", "Virgo", null, null, 79.9),
SkyChart.Star("61 Virginis", 199.6014, -18.3112, 4.74, 27.9, "G5V", "Virgo", null, null, 0.81),
SkyChart.Star("69 Virginis", 201.8632, -15.9736, 4.76, 280.2, "K1IIICN", "Virgo", null, null, 80.2),
SkyChart.Star("70 Virginis", 202.1076, 13.7788, 4.97, 58.7, "G5V", "Virgo", null, null, 2.9),
SkyChart.Star("74 Virginis", 202.9912, -6.2558, 4.68, 399.7, "M3III", "Virgo", null, null, 175.7),
SkyChart.Star("78 Virginis", 203.5331, 3.659, 4.92, 184.8, "A1p SrCrEu", "Virgo", null, null, 30.1),
SkyChart.Star("89 Virginis", 207.4679, -18.1342, 4.96, 244.3, "K0III", "Virgo", null, null, 50.7),
SkyChart.Star("Elgafar", 217.0506, -2.228, 4.81, 118.3, "G2III", "Virgo", null, null, 13.6),
SkyChart.Star("HR 5301", 212.7104, -16.302, 4.93, 460.7, "M1III", "Virgo", null, null, 185.4),
SkyChart.Star("HR 5313", 213.0659, 2.4094, 4.99, 258.2, "B9p Si", "Virgo", null, null, 55.1),
SkyChart.Star("Heze", 203.6733, -0.5958, 3.38, 74.1, "A3V", "Virgo", null, null, 20.0),
SkyChart.Star("Kang", 213.2239, -10.2737, 4.18, 254.8, "K3III", "Virgo", null, null, 113.1),
SkyChart.Star("Khambalia", 214.7775, -13.3711, 4.52, 186.5, "A1V", "Virgo", null, null, 44.3),
SkyChart.Star("Syrma", 214.0036, -6.0005, 4.07, 72.5, "F7V", "Virgo", null, null, 10.1),
SkyChart.Star("θ Virginis", 197.4875, -5.539, 4.38, 315.7, "A1V", "Virgo", null, null, 144.4),
SkyChart.Star("μ Virginis", 220.7651, -5.6582, 3.87, 59.6, "F2III", "Virgo", null, null, 8.23),
SkyChart.Star("ν Virginis", 176.4648, 6.5294, 4.04, 293.8, "M0III", "Virgo", null, null, 171.1),
SkyChart.Star("ξ Virginis", 176.321, 8.2581, 4.84, 122.0, "A4V", "Virgo", null, null, 14.1),
SkyChart.Star("ο Virginis", 181.3023, 8.733, 4.12, 163.2, "G8III", "Virgo", null, null, 49.1),
SkyChart.Star("π Virginis", 180.2183, 6.6143, 4.65, 384.2, "A5V", "Virgo", null, null, 166.7),
SkyChart.Star("ρ Virginis", 190.4711, 10.2356, 4.88, 118.3, "A0V", "Virgo", null, null, 12.8),
SkyChart.Star("σ Virginis", 199.4012, 5.4699, 4.78, 675.3, "M2III", "Virgo", null, null, 457.1),
SkyChart.Star("τ Virginis", 210.4116, 1.5445, 4.23, 224.9, "A3V", "Virgo", null, null, 84.2),
SkyChart.Star("χ Virginis", 189.8115, -7.9956, 4.66, 293.6, "K2III", "Virgo", null, null, 96.5),
SkyChart.Star("ψ Virginis", 193.5882, -9.539, 4.77, 544.5, "M3IIIvar", "Virgo", null, null, 300.1),
SkyChart.Star("α Volantis", 135.6117, -66.3961, 4.0, 124.9, "Am", "Volans", null, null, 32.1),
SkyChart.Star("β Volantis", 126.4343, -66.1369, 3.77, 107.5, "K2IIIvar", "Volans", null, null, 29.4),
SkyChart.Star("γ² Volantis", 107.1868, -70.4989, 3.78, 139.8, "G8IIIvar", "Volans", null, null, 49.2),
SkyChart.Star("δ Volantis", 109.2076, -67.9572, 3.97, 737.9, "F6II", "Volans", null, null, 1151.0),
SkyChart.Star("ε Volantis", 121.9826, -68.6171, 4.35, 562.3, "B6IV", "Volans", null, null, 471.2),
SkyChart.Star("ζ Volantis", 115.4551, -72.6061, 3.93, 141.0, "K0III", "Volans", null, null, 43.6),
SkyChart.Star("1 Vulpeculae", 289.0543, 21.3904, 4.76, 811.3, "B4IV", "Vulpecula", null, null, 672.4),
SkyChart.Star("12 Vulpeculae", 297.7671, 22.61, 4.9, 629.6, "B2.5V", "Vulpecula", null, null, 355.8),
SkyChart.Star("13 Vulpeculae", 298.3654, 24.0796, 4.57, 334.5, "B9.5III", "Vulpecula", null, null, 136.1),
SkyChart.Star("15 Vulpeculae", 300.2752, 27.7536, 4.66, 236.3, "A4III", "Vulpecula", null, null, 62.6),
SkyChart.Star("23 Vulpeculae", 303.9422, 27.8142, 4.5, 338.7, "K3III", "Vulpecula", null, null, 148.9),
SkyChart.Star("29 Vulpeculae", 309.6306, 21.2012, 4.81, 232.8, "A0V", "Vulpecula", null, null, 52.9),
SkyChart.Star("30 Vulpeculae", 311.2188, 25.2706, 4.92, 324.9, "K2III", "Vulpecula", null, null, 93.0),
SkyChart.Star("31 Vulpeculae", 313.032, 27.097, 4.56, 188.5, "G8III", "Vulpecula", null, null, 43.7),
SkyChart.Star("9 Vulpeculae", 293.6454, 19.7734, 5.0, 552.8, "B8IIIn", "Vulpecula", null, null, 250.3),
SkyChart.Star("Anser", 292.1764, 24.6649, 4.44, 297.3, "M0 comp", "Vulpecula", null, null, 121.2),
SkyChart.Star("HR 7739", 303.8162, 25.592, 4.79, 991.4, "B3V", "Vulpecula", null, null, 976.3),
)

private val CHART_EXTRA_STARS: List<SkyChart.Star> =
    chartExtraStarsA() + chartExtraStarsB() + chartExtraStarsC() + chartExtraStarsD()


/**
 * Amalthea (Jupiter V), the fifth major Jovian moon: a small irregular
 * reddish body orbiting closer to Jupiter than the Galilean moons (mean
 * diameter ~167 km, 181 366 km out, 0.498 days). It is not in
 * [PlanetMoons] — there is no string resource for it — so it rides on
 * these literal values (Portuguese, like the rest of the moon notes) in
 * the planet detail and on the chart at strong zoom.
 */
private const val AMALTHEA_NAME = "Amalteia"
private const val AMALTHEA_NOTE = "Uma lua pequena e irregular, avermelhada, que orbita mais perto de Júpiter do que as luas galileanas."
private const val AMALTHEA_DIAMETER_KM = 167.0
private const val AMALTHEA_ORBIT_KM = 181366.0
private const val AMALTHEA_PERIOD_DAYS = 0.498

/**
 * Keep a moon visible next to its planet: at least [minD] normalised
 * units from the planet centre (planet core + halo + moon core + gap,
 * at the capped zoom scales), keeping its direction, and clamped to
 * the chart edge instead of discarded when the FOV is very small.
 * [minD] comes from [PlanetMoons.chartMinRadiusNorm]: log-spaced per
 * moon with a minimum gap, so the moons spread over several rings
 * instead of all piling onto one ring at 0.20.
 */
private fun separateMoonFromPlanet(p: Pair<Float, Float>, pp: Pair<Float, Float>?, minD: Float = 0.30f): Pair<Float, Float> {
    val planet = pp ?: return p.first.coerceIn(-1.0f, 1.0f) to p.second.coerceIn(-1.0f, 1.0f)
    val dx = p.first - planet.first
    val dy = p.second - planet.second
    val d = sqrt(dx * dx + dy * dy)
    val q = if (d < minD && d > 0.0001f) (planet.first + dx / d * minD) to (planet.second + dy / d * minD)
        else if (d <= 0.0001f) (planet.first + minD) to planet.second
        else p
    return q.first.coerceIn(-1.0f, 1.0f) to q.second.coerceIn(-1.0f, 1.0f)
}

/**
 * The sky's contents at one instant, independent of the viewport: every
 * position, altitude/azimuth, rise/set and "best tonight" the chart
 * needs. Computed once per (t, location, satellite fixes) and reused
 * for every viewport rebuild — the expensive parts (planet rise/set,
 * comet best-tonight scans) do not move while the user drags or
 * pinches, so rebuilding them per frame was the drag bottleneck. The
 * viewport-dependent part is [buildChartModel], which only projects
 * these positions.
 */
internal data class PlanetEntry(
    val state: PlanetState,
    val raDeg: Double,
    val decDeg: Double,
    val distanceKm: Double,
)

internal data class SatelliteEntry(
    val tracked: Satellites.Tracked,
    val fix: SatelliteLive.Fix?,
    val raDeg: Double,
    val decDeg: Double,
    val pos: Astro.Position,
)

internal data class ShowerEntry(
    val shower: dev.aetheria.data.Shower,
    val peakDate: LocalDate,
    val pos: Astro.Position,
)

internal data class CelestialData(
    val stars: List<Pair<SkyChart.Star, Astro.Position>>,
    val messier: List<Pair<DeepSky.MessierObject, Astro.Position>>,
    val planets: List<PlanetEntry>,
    val moonState: Astro.MoonState,
    val moonDay: Astro.MoonDay,
    val moonRaDec: Pair<Double, Double>,
    val sunRaDec: Pair<Double, Double>,
    val sunPos: Astro.Position,
    val satellites: List<SatelliteEntry>,
    val comets: List<Pair<Comets.CometState, Comets.BestTonight>>,
    val showers: List<ShowerEntry>,
    val blackHoles: List<Pair<SkyChart.BlackHole, Astro.Position>>,
    val quasars: List<Pair<SkyChart.Quasar, Astro.Position>>,
    val gcPos: Astro.Position,
)

internal fun buildCelestialData(
    t: Long,
    date: LocalDate,
    lat: Double,
    lon: Double,
    zone: ZoneId,
    issFix: IssLive.Fix?,
    satFixes: Map<Satellites.Tracked, SatelliteLive.Fix?>,
): CelestialData {
    val stars = SkyChart.stars.map { s -> s to Astro.skyPosition(s.raDeg, s.decDeg, t, lat, lon) }
    val messier = DeepSky.messier.map { o -> o to Astro.skyPosition(o.raDeg, o.decDeg, t, lat, lon) }
    // Planets.states is cached by (t, date, lat, lon, zone) and
    // raDec/distanceKm reuse its Kepler solve (see Planets), so reading
    // the same geometry three times here stays cheap.
    val planets = Planets.states(t, date, lat, lon, zone).map { ps ->
        val (ra, dec) = Planets.raDec(ps.planet, t)
        PlanetEntry(ps, ra, dec, Planets.distanceKm(ps.planet, t))
    }
    val moonState = Astro.moonState(t, lat, lon)
    val moonDay = Astro.moonDay(date, zone, lat, lon)
    val moonRaDec = Astro.moonRaDec(t)
    val sunRaDec = Astro.sunRaDec(t)
    val sunPos = Astro.sunPosition(t, lat, lon)
    val satellites = Satellites.Tracked.entries.mapNotNull { tracked ->
        val fix: SatelliteLive.Fix? = when (tracked) {
            Satellites.Tracked.ISS -> issFix?.let { SatelliteLive.Fix(it.lat, it.lon, it.altitudeKm) }
            else -> satFixes[tracked]
        }
        val f = fix ?: return@mapNotNull null
        // Topocentric, not the geocentric subpoint direction: LEO
        // parallax is tens of degrees (see satelliteTopocentricRaDec).
        // This feeds the chart, the AR view and the mini chart.
        val (ra, dec) = satelliteTopocentricRaDec(f, t, lat, lon)
        SatelliteEntry(tracked, f, ra, dec, Astro.skyPosition(ra, dec, t, lat, lon))
    }
    val comets = Comets.visibleOnChart(t, date, lat, lon, zone)
    val showers = MeteorShowers.activeOn(date).map { shower ->
        ShowerEntry(
            shower,
            MeteorShowers.peakDate(shower, date),
            Astro.skyPosition(shower.radiantRaDeg, shower.radiantDecDeg, t, lat, lon),
        )
    }
    val blackHoles = SkyChart.blackHoles.map { bh -> bh to Astro.skyPosition(bh.raDeg, bh.decDeg, t, lat, lon) }
    val quasars = SkyChart.quasars.map { q -> q to Astro.skyPosition(q.raDeg, q.decDeg, t, lat, lon) }
    val gcPos = Astro.galacticCenterPosition(t, lat, lon)
    return CelestialData(stars, messier, planets, moonState, moonDay, moonRaDec, sunRaDec, sunPos, satellites, comets, showers, blackHoles, quasars, gcPos)
}

/**
 * Tap radius in px for a marker of [kind], from its drawn radius (the
 * canvas draws the same radii — see SkyChartCanvas): the halo/outermost
 * edge × 1.2, floored at 28 px so small markers stay tappable. [mag]
 * only matters for stars, whose radius depends on brightness.
 */
private fun touchRadiusPxFor(kind: ChartKind, mag: Double, zoomScale: Float, moonScale: Float): Float {
    val drawn = when (kind) {
        ChartKind.STAR -> ((5.5 - mag).coerceIn(0.5, 6.5).toFloat() * 0.9f).coerceAtLeast(1f) * zoomScale * 2.2f
        ChartKind.MESSIER -> 7f * zoomScale
        ChartKind.PLANET -> 9f * zoomScale
        ChartKind.PLANET_MOON -> 1.8f * moonScale
        ChartKind.MOON -> 19f * zoomScale
        ChartKind.SUN -> 15f * zoomScale
        ChartKind.SATELLITE -> 5f * zoomScale
        ChartKind.COMET -> 4f * zoomScale
        ChartKind.SHOWER -> 7f * zoomScale
        ChartKind.BLACK_HOLE -> 11f * zoomScale
        ChartKind.QUASAR -> 7f * zoomScale
        ChartKind.CHICKEN -> 12f * zoomScale
        ChartKind.CONSTELLATION -> 0f
    }
    return maxOf(28f, drawn * 1.2f)
}

/**
 * Projects [celestial] into the viewport: normalised screen positions,
 * labels and tap targets. Only this runs per drag/pinch frame — the
 * celestial data is built once per instant by [buildCelestialData] and
 * passed in. [t]/[lat]/[lon] are only needed for the chicken (one
 * skyPosition) and the constellation anchors (one each).
 */
internal fun buildChartModel(
    celestial: CelestialData,
    centerRa: Double,
    centerDec: Double,
    fovDeg: Double,
    chicken: Pair<Double, Double>? = null,
    t: Long = 0L,
    lat: Double = 0.0,
    lon: Double = 0.0,
    up: Vec3? = null,
): ChartModel {
    val camera = Camera(centerRa, centerDec, fovDeg, up)
    val limit = labelMagLimit(fovDeg)
    val zoomScale = (90.0 / fovDeg).toFloat().coerceIn(0.5f, 12f)
    val moonScale = (90.0 / fovDeg).toFloat().coerceIn(1f, 14f)
    val items = mutableListOf<ChartItem>()
    val objects = mutableListOf<ChartObject>()
    // [pos] is the position the caller already computed: add() used to
    // recompute Astro.skyPosition itself, doubling the trig work per
    // object per rebuild.
    fun add(raDeg: Double, decDeg: Double, label: String?, kind: ChartKind, mag: Double, picked: Picked, pos: Astro.Position) {
        val p = camera.project(vecFromRaDec(raDeg, decDeg)) ?: return
        if (p.first < -1.15f || p.first > 1.15f || p.second < -1.15f || p.second > 1.15f) return
        items.add(ChartItem(p.first, p.second, label, kind, mag, pos.altitude <= 0, picked, touchRadiusPxFor(kind, mag, zoomScale, moonScale)))
        objects.add(ChartObject(raDeg, decDeg, picked))
    }
    for ((s, pos) in celestial.stars) {
        add(s.raDeg, s.decDeg, if (s.mag <= limit) s.name else null, ChartKind.STAR, s.mag, Picked.Star(s, pos.altitude, pos.azimuth), pos)
    }
    // Estrelas suplementares (as da RA, ver [CHART_EXTRA_STARS]): as
    // 1 518 até mag 5,0 que a RA desenha — a carta só tinha as 103 do
    // catálogo. Entram em items (desenhadas + tocáveis) mas NÃO em
    // objects: a RA monta-se a partir de objects e já as soma por
    // conta própria, e o foco da busca não deve parar nelas (o mesmo
    // motivo das luas dos planetas). Sem rótulo, como na RA.
    // O pré-filtro por distância angular ao centro evita o skyPosition
    // das 1 518 a cada reconstrução do modelo (o mesmo padrão da RA):
    // só as que cabem na janela (raio normalizado 1,15) passam. O
    // corte é conservador (1° de margem) para nunca excluir uma
    // estrela que a projeção incluiria. A janela aceite é um QUADRADO
    // (|nx|,|ny| <= 1,15), cujos cantos estão a 1,15·√2 normalizado do
    // centro — um pré-filtro circular de raio 1,15 apagava as
    // suplementares dos cantos, sobretudo com FOV largo.
    val extraCenterRaRad = centerRa * PI / 180.0
    val extraCenterDecRad = centerDec * PI / 180.0
    val extraSinCenterDec = sin(extraCenterDecRad)
    val extraCosCenterDec = cos(extraCenterDecRad)
    val extraCosMaxDist = cos(asin(minOf(1.0, 1.15 * sqrt(2.0) * camera.sinHalfFov)) + PI / 180.0)
    for (s in CHART_EXTRA_STARS) {
        val raRad = s.raDeg * PI / 180.0
        val decRad = s.decDeg * PI / 180.0
        if (sin(decRad) * extraSinCenterDec + cos(decRad) * extraCosCenterDec * cos(raRad - extraCenterRaRad) < extraCosMaxDist) continue
        val pos = Astro.skyPosition(s.raDeg, s.decDeg, t, lat, lon)
        val p = camera.project(vecFromRaDec(s.raDeg, s.decDeg)) ?: continue
        if (p.first < -1.15f || p.first > 1.15f || p.second < -1.15f || p.second > 1.15f) continue
        items.add(ChartItem(p.first, p.second, null, ChartKind.STAR, s.mag, pos.altitude <= 0, Picked.Star(s, pos.altitude, pos.azimuth), touchRadiusPxFor(ChartKind.STAR, s.mag, zoomScale, moonScale), isExtraStar = true))
    }
    // Constellation segments follow the sphere: 8 points along the great circle.
    val segments = mutableListOf<List<Offset>>()
    val constellationFigures = mutableListOf<ConstellationFigureHit>()
    for (fig in SkyChart.figures) {
        val distinctStarCount = SkyChart.figureStarCounts[fig.constellation] ?: 0
        val anchor = SkyChart.star(fig.constellation.anchorStar)
        var constellationPicked: Picked.Constellation? = null
        if (anchor != null) {
            val pos = Astro.skyPosition(anchor.raDeg, anchor.decDeg, t, lat, lon)
            constellationPicked = Picked.Constellation(fig.constellation, distinctStarCount, pos.altitude, pos.azimuth)
            add(
                fig.constellation.raDeg, fig.constellation.decDeg,
                L.s(fig.constellation.nameRes), ChartKind.CONSTELLATION, 0.0,
                constellationPicked, pos,
            )
        }
        val figurePolys = mutableListOf<List<Offset>>()
        for ((a, b) in fig.segments) {
            val sa = SkyChart.star(a) ?: continue
            val sb = SkyChart.star(b) ?: continue
            val va = vecFromRaDec(sa.raDeg, sa.decDeg)
            val vb = vecFromRaDec(sb.raDeg, sb.decDeg)
            val poly = mutableListOf<Offset>()
            for (i in 0..8) {
                val p = camera.project(slerp(va, vb, i / 8.0)) ?: continue
                if (p.first < -1.15f || p.first > 1.15f || p.second < -1.15f || p.second > 1.15f) continue
                poly.add(Offset(p.first, p.second))
            }
            if (poly.size >= 2) {
                segments.add(poly)
                figurePolys.add(poly)
            }
        }
        if (constellationPicked != null && figurePolys.isNotEmpty()) {
            // The hull is computed once here, not on every tap.
            constellationFigures.add(
                ConstellationFigureHit(constellationPicked, figurePolys, convexHull(figurePolys.flatten())),
            )
        }
    }
    for ((o, pos) in celestial.messier) {
        add(o.raDeg, o.decDeg, o.designation, ChartKind.MESSIER, o.magnitude, Picked.Messier(o, MessierCatalog.byDesignation(o.designation), pos.altitude, pos.azimuth), pos)
    }
    for (entry in celestial.planets) {
        val ps = entry.state
        val ra = entry.raDeg
        val dec = entry.decDeg
        val planetPos = Astro.Position(ps.altitude, ps.azimuth)
        add(ra, dec, L.s(ps.planet.nameRes), ChartKind.PLANET, ps.magnitude, Picked.Planet(ps), planetPos)
        // Major moons, only at very strong zoom (fov ≤ 5°): the angular
        // separation is real — orbit radius ÷ Earth–planet distance — at
        // fixed illustrative angles around the planet (the angle is not
        // the real orbital phase; the app does not carry moon ephemerides).
        // Moons join items (drawn + tappable) but NOT objects: the search
        // focus fallback must keep snapping to the planet itself.
        if (fovDeg <= PLANET_MOON_FOV_DEG) {
            val moons = PlanetMoons.forPlanet(ps.planet)
            if (moons.isNotEmpty()) {
                val distKm = entry.distanceKm
                val pos = planetPos
                val cosDec = cos(dec * PI / 180.0)
                // Planet centre in chart coordinates, for the minimum
                // on-screen separation below.
                val pp = camera.project(vecFromRaDec(ra, dec))
                moons.forEachIndexed { i, moon ->
                    val sepDeg = moon.orbitKm / distKm * 180.0 / PI
                    val ang = PlanetMoons.angleDeg(i, moons.size) * PI / 180.0
                    // Small-angle offset from the planet (planets stay near
                    // the ecliptic, |dec| ≲ 30°, so the cos(dec) correction is safe).
                    val mRa = norm360(ra + sepDeg * sin(ang) / cosDec)
                    val mDec = (dec + sepDeg * cos(ang)).coerceIn(-89.0, 89.0)
                    val p = camera.project(vecFromRaDec(mRa, mDec)) ?: return@forEachIndexed
                    // Inner moons would sit under the planet marker (core
                    // + halo, capped zoom scales) and outer moons would be
                    // discarded past the 1.15 cut, so no FOV showed them
                    // all: push a moon out to its own minimum on-screen
                    // distance from the planet centre — log-spaced by
                    // orbit, with a minimum gap between neighbours (see
                    // PlanetMoons.chartMinRadiusNorm) — keeping its
                    // direction, and clamp it to the chart edge instead
                    // of discarding it.
                    val p2 = separateMoonFromPlanet(
                        p, pp,
                        PlanetMoons.chartMinRadiusNorm(moon.orbitKm, moons.map { it.orbitKm }),
                    )
                    items.add(ChartItem(p2.first, p2.second, null, ChartKind.PLANET_MOON, 0.0, pos.altitude <= 0, Picked.PlanetMoon(moon, ps.planet), touchRadiusPxFor(ChartKind.PLANET_MOON, 0.0, zoomScale, moonScale)))
                }
                // Amalthea (Jupiter V): not in PlanetMoons, so it is added
                // here on its own, at its real separation, one slot past
                // the Galilean moons — same marker, same literal detail.
                if (ps.planet == Planet.JUPITER) {
                    val sepDeg = AMALTHEA_ORBIT_KM / distKm * 180.0 / PI
                    val ang = PlanetMoons.angleDeg(moons.size, moons.size + 1) * PI / 180.0
                    val mRa = norm360(ra + sepDeg * sin(ang) / cosDec)
                    val mDec = (dec + sepDeg * cos(ang)).coerceIn(-89.0, 89.0)
                    val p = camera.project(vecFromRaDec(mRa, mDec))
                    if (p != null) {
                        // Amalthea orbits closer than Io, so it takes the
                        // innermost log-spaced ring of the Jupiter system.
                        val p2 = separateMoonFromPlanet(
                            p, pp,
                            PlanetMoons.chartMinRadiusNorm(
                                AMALTHEA_ORBIT_KM, moons.map { it.orbitKm } + AMALTHEA_ORBIT_KM,
                            ),
                        )
                        items.add(
                            ChartItem(
                                p2.first, p2.second, null, ChartKind.PLANET_MOON, 0.0, pos.altitude <= 0,
                                Picked.PlanetMoonLiteral(
                                    AMALTHEA_NAME, AMALTHEA_NOTE, AMALTHEA_DIAMETER_KM,
                                    AMALTHEA_ORBIT_KM, AMALTHEA_PERIOD_DAYS, ps.planet,
                                ),
                                touchRadiusPxFor(ChartKind.PLANET_MOON, 0.0, zoomScale, moonScale),
                            ),
                        )
                    }
                }
            }
        }
    }
    val (moonRa, moonDec) = celestial.moonRaDec
    add(moonRa, moonDec, L.s(R.string.a3ptr_moon), ChartKind.MOON, -12.0, Picked.Moon(celestial.moonState, celestial.moonDay), Astro.Position(celestial.moonState.altitude, celestial.moonState.azimuth))
    val (sunRa, sunDec) = celestial.sunRaDec
    add(sunRa, sunDec, L.s(R.string.a5chart_sun), ChartKind.SUN, -26.7, Picked.Sun(sunRa, sunDec, celestial.sunPos.altitude, celestial.sunPos.azimuth), celestial.sunPos)
    for (entry in celestial.satellites) {
        add(entry.raDeg, entry.decDeg, entry.tracked.displayName, ChartKind.SATELLITE, 0.0, Picked.Satellite(entry.tracked, entry.fix, entry.pos.altitude, entry.pos.azimuth), entry.pos)
    }
    for ((state, best) in celestial.comets) {
        add(state.ra, state.dec, state.comet.name, ChartKind.COMET, state.magnitude, Picked.Comet(state, best), Astro.Position(state.altitude, state.azimuth))
    }
    // The hidden chicken: drawn only when the chart screen triggered it
    // (10 quick taps); never in the search, never in the mini chart.
    chicken?.let { (ra, dec) ->
        add(ra, dec, null, ChartKind.CHICKEN, 0.0, Picked.Chicken(ra, dec), Astro.skyPosition(ra, dec, t, lat, lon))
    }
    for (entry in celestial.showers) {
        add(
            entry.shower.radiantRaDeg, entry.shower.radiantDecDeg, L.s(entry.shower.nameRes), ChartKind.SHOWER, 0.0,
            Picked.Shower(entry.shower, entry.peakDate, entry.pos.altitude, entry.pos.azimuth), entry.pos,
        )
    }
    // Black holes: Sgr A* sits at the Milky Way centre, so it replaces the
    // old separate "Milky Way" label at the same position — one marker.
    for ((bh, pos) in celestial.blackHoles) {
        add(bh.raDeg, bh.decDeg, bh.name, ChartKind.BLACK_HOLE, 0.0, Picked.BlackHole(bh, pos.altitude, pos.azimuth), pos)
    }
    for ((q, pos) in celestial.quasars) {
        add(q.raDeg, q.decDeg, q.name, ChartKind.QUASAR, q.magnitude, Picked.Quasar(q, pos.altitude, pos.azimuth), pos)
    }
    // Milky Way band: the galactic equator (b = 0), sampled every 3° of
    // galactic longitude and projected like everything else, so the band is
    // fixed on the celestial sphere and moves in real time with the stars
    // as the sphere rotates. The core (±45° around the galactic centre) is
    // drawn brighter and denser. No photo — drawn glow only. The RA/Dec
    // points are precomputed once ([MILKY_WAY_BAND_RA_DEC],
    // [MILKY_WAY_CORE_RA_DEC]); only the projection runs per rebuild.
    fun bandPolyline(points: List<Pair<Double, Double>>): List<List<Offset>> {
        val out = mutableListOf<List<Offset>>()
        var current = mutableListOf<Offset>()
        for ((ra, dec) in points) {
            val p = camera.project(vecFromRaDec(ra, dec))
            if (p == null || p.first < -1.15f || p.first > 1.15f || p.second < -1.15f || p.second > 1.15f) {
                if (current.size >= 2) out.add(current)
                current = mutableListOf()
                continue
            }
            current.add(Offset(p.first, p.second))
        }
        if (current.size >= 2) out.add(current)
        return out
    }
    val milkyWayBand = bandPolyline(MILKY_WAY_BAND_RA_DEC)
    val milkyWayCore = bandPolyline(MILKY_WAY_CORE_RA_DEC)
    // Dust speckles along the band: a few tiny faint stars at fixed
    // galactic longitudes/latitudes, so the band reads as starlight and
    // dust instead of a solid blotch. Deterministic per (l, b), so they
    // stay put as the viewport moves — the seeds are precomputed once
    // ([MILKY_WAY_SPECKLE_SEEDS]); only the projection runs per rebuild.
    val milkyWaySpeckles = mutableListOf<Speckle>()
    for (seed in MILKY_WAY_SPECKLE_SEEDS) {
        val p = camera.project(vecFromRaDec(seed.raDeg, seed.decDeg)) ?: continue
        if (p.first < -1.15f || p.first > 1.15f || p.second < -1.15f || p.second > 1.15f) continue
        milkyWaySpeckles.add(Speckle(p.first, p.second, seed.radius, seed.alpha))
    }
    // The core anchors at the galactic centre (Astro's Sgr A* position,
    // RA 266.41683°, Dec −29.00781° — the band's l=0 point converts to
    // 266.4050°/−28.9362°, a negligible 0.07° away).
    val gcPos = celestial.gcPos
    val gcProjected = camera.project(vecFromRaDec(266.41683, -29.00781))
    val milkyWayCoreCenter = gcProjected?.let { Offset(it.first, it.second) }
    // Added last on purpose: when the search focus lands exactly on the
    // galactic centre, the nearest-object tie resolves to Sgr A* (added
    // earlier), keeping the precise marker tappable; the band around it
    // opens the Milky Way.
    objects.add(ChartObject(266.41683, -29.00781, Picked.MilkyWay(gcPos.altitude, gcPos.azimuth)))
    val bandWidthNorm = (2.0 * sin(5.0 * PI / 180.0) / camera.sinHalfFov).toFloat()
    return ChartModel(items, segments, objects, milkyWayBand, milkyWayCore, milkyWayCoreCenter, bandWidthNorm, milkyWaySpeckles, gcPos, fovDeg, constellationFigures, milkyWayBand + milkyWayCore)
}

/**
 * Full build in one call, for the home mini chart and the AR view:
 * celestial data + projection. The chart screen itself splits the two
 * (see [buildCelestialData]) so a drag only re-projects.
 */
internal fun buildChartModel(
    t: Long,
    date: LocalDate,
    lat: Double,
    lon: Double,
    zone: ZoneId,
    centerRa: Double,
    centerDec: Double,
    fovDeg: Double,
    issFix: IssLive.Fix?,
    satFixes: Map<Satellites.Tracked, SatelliteLive.Fix?>,
    /** Hidden chicken (easter egg): null hides it; only the chart screen ever passes one. */
    chicken: Pair<Double, Double>? = null,
): ChartModel =
    buildChartModel(buildCelestialData(t, date, lat, lon, zone, issFix, satFixes), centerRa, centerDec, fovDeg, chicken, t, lat, lon)

// ---------------------------------------------------------------- screen

@Composable
internal fun SkyChartScreen(
    forecast: Forecast,
    onBack: () -> Unit,
    onOpenPointer: (SkyPointer.SkyTarget) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    // Realidade aumentada (13.8.141): abre a câmera com as estrelas
    // desenhadas por cima. O botão fica no cabeçalho, no mesmo grupo do
    // som/música, ao lado do botão de alto-falante.
    onOpenAr: () -> Unit = {},
    focus: ChartFocus? = null,
    onFocusConsumed: () -> Unit = {},
    // Mudo da música ambiente (13.8.14): o estado e o player vivem em
    // WeatherApp, acima das telas, para a música continuar entre carta,
    // detalhes e busca. Aqui só fica o botão, no cabeçalho da carta.
    soundMuted: Boolean,
    onToggleMute: () -> Unit,
    /**
     * Where the back arrow (and system back, with no detail open) goes:
     * straight to Início, never to the search — whatever opened the
     * chart and whether a detail is open. Defaults to [onBack] (one step
     * back) when the caller does not wire it; the app wires it to the
     * home tab.
     */
    onGoHome: () -> Unit = onBack,
    /**
     * Busca → detalhe (13.8.1): fechar um detalhe aberto a partir da
     * busca volta à busca — a consulta fica guardada e o cursor volta
     * ao fim — e não à carta: a carta é retirada da pilha. Só vale
     * para detalhes abertos pela busca; os outros fecham na carta.
     * Não confundir com [onGoHome] (correção 12: a seta da carta vai
     * sempre para o Início).
     */
    onReturnToSearch: () -> Unit = {},
    /**
     * Catálogo Messier → detalhe (13.8.11): igual à busca — fechar um
     * detalhe aberto a partir do catálogo volta ao catálogo, com a
     * posição, a consulta e o filtro preservados (o catálogo fica por
     * baixo da carta na pilha), e não à carta. Só vale para detalhes
     * abertos pelo catálogo; os outros fecham na carta. Não confundir
     * com [onGoHome] (correção 12: a seta da carta vai sempre para o
     * Início).
     */
    onReturnToMessier: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    // Coletado, não lido uma vez: mudar unidades/24h com a tela aberta
    // (ou por baixo dela) tem de se refletir sem recriar a tela.
    val settings by remember(context) { Prefs(context).settings }.collectAsState()
    val zone = forecast.zone
    val fmt = remember(settings, zone) { Fmt(settings, zone) }
    val lat = forecast.latitude
    val lon = if (forecast.longitude.isNaN()) 0.0 else forecast.longitude
    val now0 = forecast.current.time
    var offsetHours by rememberSaveable { mutableIntStateOf(0) }
    // Live ticker: every minute the chart re-anchors to the current time.
    // The ±1 h offset stays anchored to the forecast time; only "now"
    // (offset 0) follows the clock. Initialised from the device clock,
    // not the model time (which can be up to an hour stale): the first
    // minute used to show the sky as of the forecast hour.
    var liveNow by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            liveNow = System.currentTimeMillis() / 1000
        }
    }
    val t = if (offsetHours == 0) liveNow else now0 + offsetHours * 3600L
    val date = remember(t, zone) { Instant.ofEpochSecond(t).atZone(zone).toLocalDate() }
    // Viewport: initial centre is the zenith at the opening time
    // (RA of zenith = GMST + longitude, Dec of zenith = latitude).
    // Zenith at the real opening time (liveNow), not the forecast hour:
    // now0 can be up to an hour stale, which put the initial centre
    // ~15 degrees of RA away from the zenith overhead.
    var centerRa by remember { mutableDoubleStateOf(norm360(gmstDeg(liveNow) + lon)) }
    var centerDec by remember { mutableDoubleStateOf(lat) }
    // Opens at minimum zoom (2026-12-13, the user): the whole sky
    // disc, round; pinch fills the square from there.
    var fovDeg by remember { mutableDoubleStateOf(180.0) }
    // Transported camera orientation while panning (see Camera):
    // null = north up. The gesture rotates it with the centre, so
    // the field never rolls; external centre changes clear it.
    var chartUp by remember { mutableStateOf<Vec3?>(null) }
    var picked by remember { mutableStateOf<Picked?>(null) }
    // Orbit map (13.8.1): entering a planet's orbit replaces the sky
    // chart with that planet's orbit map (see OrbitMapScreen). It is
    // opened two ways: from the planet's detail ("Ver órbita") and,
    // since 13.8.11, automatically by pinching in to the FOV where the
    // moons appear (≤ 5°) with a planet with moons centred on the
    // chart (see onPanZoom). It is closed by its own back button or
    // system back, back to the chart — and, since 13.8.12, by pinching
    // out past the fit scale inside the map (OrbitMapScreen plays the
    // entry animation backwards and calls closeOrbitMap).
    //
    // Orbit stack (13.8.113, nested orbits): a stack, not a single
    // planet — the Sun's orbit map can hold a planet's orbit map on
    // top of it (Solar → Planet → back to Solar → back to the chart).
    // The top of the stack is the map on screen; popping one level
    // returns to the map below, and popping the last one returns to
    // the chart. [orbitReturn] (below) is only restored when the last
    // level pops.
    var orbitStack by remember { mutableStateOf<List<OrbitTarget>>(emptyList()) }
    // Viewport saved when the orbit map opens automatically (13.8.11):
    // centre + FOV from before the crossing, so going back from the
    // map returns to the chart at the previous zoom instead of
    // re-triggering the map at ≤ 5°. Null for the "Ver órbita" entry,
    // which keeps the chart exactly as it was.
    var orbitReturn by remember { mutableStateOf<Triple<Double, Double, Double>?>(null) }
    // Close the orbit map: pop one level of the stack (nested orbit —
    // back to the solar map), or, on the last level, restore the saved
    // viewport when the map opened automatically and close it.
    val closeOrbitMap: () -> Unit = {
        if (orbitStack.size > 1) {
            orbitStack = orbitStack.dropLast(1)
        } else {
            orbitReturn?.let { (ra, dec, fov) ->
                centerRa = ra
                centerDec = dec
                fovDeg = fov
                chartUp = null
            }
            orbitReturn = null
            orbitStack = emptyList()
        }
    }
    // Busca → detalhe (13.8.1) e catálogo Messier → detalhe (13.8.11):
    // o detalhe aberto pelo foco da busca fecha-se de volta para a
    // busca, e o aberto pelo foco do catálogo fecha-se de volta para o
    // catálogo (ver [closeDetail]); um toque na carta ou o mapa de
    // órbita limpam-nos — o detalhe passa a ser da carta e fecha-se nela.
    var detailFromSearch by remember { mutableStateOf(false) }
    var detailFromMessier by remember { mutableStateOf(false) }
    // Fechar o detalhe: vindo da busca, volta à busca; vindo do
    // catálogo Messier, volta ao catálogo; senão, fica na carta.
    val closeDetail: () -> Unit = {
        when {
            detailFromSearch -> { detailFromSearch = false; onReturnToSearch() }
            detailFromMessier -> { detailFromMessier = false; onReturnToMessier() }
            else -> picked = null
        }
    }
    // Detail opened by an external focus (search or Messier catalogue):
    // back from the chart always leaves for Início (see [onGoHome]) —
    // the detail has its own X to close it.
    // Hidden chicken (easter egg): invisible by default. Ten quick taps
    // on the chart canvas (no hint, no feedback, no counter — the taps
    // look like ordinary taps) make it appear at a random spot; tapping
    // it opens the dialog and it disappears again. Leaving the chart
    // drops this state with the screen, so it is gone too.
    var chickenPos by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var chickenTapCount by remember { mutableIntStateOf(0) }
    var chickenLastTapMs by remember { mutableLongStateOf(0L) }
    var showChickenDialog by remember { mutableStateOf(false) }
    // Viewport saved when the chicken appears, so closing its dialog
    // puts the user back where they were instead of the zenith.
    var chickenSavedViewport by remember { mutableStateOf<Triple<Double, Double, Double>?>(null) }
    // Bumps whenever the chicken dialog closes, so the chart model is
    // rebuilt from scratch on dismiss (a key of the remember below).
    var chartRestoreTick by remember { mutableIntStateOf(0) }
    /**
     * Close the chicken dialog and restore the chart behind it. The
     * chicken is already gone; the viewport saved when it appeared is
     * restored (falling back to the current one when there is none),
     * so the user keeps their place instead of losing it to the zenith.
     */
    fun closeChickenDialog() {
        showChickenDialog = false
        chickenPos = null
        chickenTapCount = 0
        chickenSavedViewport?.let { (ra, dec, fov) ->
            centerRa = ra
            centerDec = dec
            fovDeg = fov
            chartUp = null
        }
        chickenSavedViewport = null
        chartRestoreTick++
    }
    // System back: with a detail open it only closes the detail (the
    // detail has its own close); with no detail open it leaves for
    // Início — never for the search, whatever opened the chart.
    BackHandler(enabled = picked != null) { closeDetail() }
    BackHandler(enabled = picked == null) { onGoHome() }
    // Registered last, so it wins while the orbit map is open: system
    // back closes the orbit map and returns to the chart, not to Início.
    BackHandler(enabled = orbitStack.isNotEmpty() && picked == null) { closeOrbitMap() }
    // The chart is only composed while no detail is open and no orbit
    // map is on screen — with either open the model has no consumer
    // (the canvas and the tap handler are both unreachable), so it is
    // not built then, not even on the minute ticker. The empty model
    // keeps the type non-null; flipping back to visible rebuilds it
    // once, from the (still current) celestial data.
    val chartVisible = picked == null && orbitStack.isEmpty()
    // The celestial data is frozen while the chart is hidden, for the
    // same reason: the model guard above only skipped the projection,
    // but the minute ticker still rebuilt the celestial data (Planets
    // .states, comet scans, satellite fixes) every 60 s with a detail
    // or an orbit map open — main-thread work with no consumer. While
    // visible it follows the clock; the first tick after the chart
    // comes back re-anchors it.
    var frozenT by remember { mutableLongStateOf(t) }
    LaunchedEffect(chartVisible, t) {
        if (chartVisible) frozenT = t
    }
    val frozenDate = remember(frozenT, zone) { Instant.ofEpochSecond(frozenT).atZone(zone).toLocalDate() }
    val (issFix, satFixes) = rememberSatelliteFixes(frozenT)
    // Celestial data: positions at this instant, independent of the
    // viewport — rebuilt when t / location / fixes change, reused for
    // every viewport rebuild (see buildCelestialData). The orbit-entry
    // check also reads it instead of recomputing Planets.states.
    val celestialData = remember(frozenT, frozenDate, lat, lon, zone, issFix, satFixes) {
        buildCelestialData(frozenT, frozenDate, lat, lon, zone, issFix, satFixes)
    }
    // The model is built synchronously for the current viewport, as
    // it always was: pan and pinch move the centre/FOV state and the
    // very next frame draws the exact projection of that viewport,
    // 1:1 with the finger — no queue, no follow transform, no spring
    // (restored 2026-12-13 at the user's order, after the async build
    // queue + rigid follow transform made the chart lag, correct with
    // a snap when each model landed, and read as rubber). The
    // celestial data above is viewport-independent, so a drag only
    // re-projects. While a detail or the orbit map is open the canvas
    // has no consumer, so the empty model stands in and returning
    // rebuilds once, from the still-current celestial data.
    val model = remember(celestialData, centerRa, centerDec, fovDeg, chartUp, chickenPos, chartRestoreTick, chartVisible) {
        if (chartVisible) buildChartModel(celestialData, centerRa, centerDec, fovDeg, chickenPos, t, lat, lon, chartUp)
        else ChartModel(
            items = emptyList(), segments = emptyList(), objects = emptyList(),
            milkyWayBand = emptyList(), milkyWayCore = emptyList(), milkyWayCoreCenter = null,
            bandWidthNorm = 0f, milkyWaySpeckles = emptyList(), milkyWayPosition = celestialData.gcPos,
            fovDeg = fovDeg, constellationFigures = emptyList(), milkyWayCombined = emptyList(),
        )
    }
    // Occasional constellation animation, owned by the screen —
    // not by the canvas: the canvas leaves composition while a
    // detail or orbit is open, and recreating the loop on return
    // restarted every channel at once. Here the rhythm is purely
    // temporal and live: rotating/panning never restarts, remaps
    // or revives an event . The pick returns a
    // stable constellation identity (nameRes), never a list index.
    val latestChartModel by rememberUpdatedState(model)
    val skyAnim = rememberSkyAnimations {
        val figures = latestChartModel.constellationFigures
        val visible = figures.filter { fig ->
            var inside = 0; var totalPts = 0
            for (poly in fig.polys) for (pt in poly) {
                totalPts++
                if (pt.x in -0.85f..0.85f && pt.y in -0.85f..0.85f) inside++
            }
            totalPts > 0 && inside * 5 >= totalPts * 3
        }
        if (visible.isEmpty()) -1
        else visible[kotlin.random.Random.nextInt(visible.size)].picked.constellation.nameRes
    }
    // Milky Way window tonight, exactly as the "Via Láctea esta noite" card
    // computes it (Insights.milkyWay / milkyWayNext, which wrap
    // Astro.milkyWay): window + best time, crossed with clouds and moonlight.
    val mwNight = remember(forecast) { Insights.milkyWay(forecast) }
    val mwNext = remember(forecast) { if (mwNight == null) Insights.milkyWayNext(forecast) else null }
    // Focus (from the search screen or the Messier catalogue): centre on
    // the object and open its details, then consume so it does not
    // re-centre. The details come from the focus itself — the exact object
    // the user tapped — never from the nearest object in the model built
    // for the OLD viewport, which often did not contain the object at all
    // and left the tap opening only the chart. Without an exact object,
    // fall back to the nearest object in a model built for the NEW centre.
    // The effect also reads the satellite fixes: a focus that arrives
    // before the TLEs load would build its fallback model without the
    // satellites in it. The parent nulls the focus on consume, so the
    // extra keys cannot re-centre anything — they only restart the
    // effect while it is still waiting.
    LaunchedEffect(focus, issFix, satFixes) {
        val f = focus ?: return@LaunchedEffect
        // The fallback (no exact object) needs the satellite fixes in
        // the model; wait one short grace window for them — the effect
        // restarts early if they land first, and the wait is skipped
        // entirely when the focus already carries its object.
        if (f.picked == null && issFix == null && satFixes.isEmpty()) delay(1500)
        centerRa = f.raDeg
        centerDec = f.decDeg.coerceIn(-89.0, 89.0)
        chartUp = null
        // A focus from a deep zoom (or a very wide one) would centre the
        // object but leave it tiny or cut off: bring the FOV back to a
        // sensible range (60°–90°) when it is outside it.
        if (fovDeg < 60.0 || fovDeg > 90.0) fovDeg = 75.0
        picked = f.picked ?: buildChartModel(celestialData, f.raDeg, f.decDeg, fovDeg, null, t, lat, lon).objects
            .minByOrNull { angularDistDeg(it.raDeg, it.decDeg, f.raDeg, f.decDeg) }
            ?.takeIf { angularDistDeg(it.raDeg, it.decDeg, f.raDeg, f.decDeg) < 5.0 }
            ?.picked
        // Busca → detalhe: o foco da busca marca o detalhe, para o
        // fechar voltar à busca. Catálogo Messier → detalhe (13.8.11):
        // o mesmo, para o catálogo.
        detailFromSearch = f.fromSearch
        detailFromMessier = f.fromMessier
        onFocusConsumed()
    }
    // A carta segue o tema (13.8.113): branca no tema claro, preta no
    // escuro — com as estrelas, rótulos, linhas e Via Láctea em tons
    // escuros sobre o branco (ver SkyChartCanvas). Antes era sempre
    // preta nos dois temas, porque as estrelas e os rótulos brancos
    // sumiam no branco.
    val bg = if (LocalAppColors.current.isDark) Color.Black else Color.White
    /**
     * Pan + pinch, shared by the chart canvas and by the gesture
     * forwarder on the chart area (see below): the canvas is not
     * composed while a detail is open, so without the forwarder no
     * pinch could reach this code with a detail open — the documented
     * flow "tap the planet, then pinch in to enter its orbit" was dead.
     * [wPx]/[hPx] are the chart area size in px, for the pan scale.
     */
    val handlePanZoom: (Offset, Float, Offset, Float, Float) -> Unit = { pan, zoom, centroid, wPx, hPx ->
        // A degenerate gesture (NaN pan, zero/NaN zoom) would poison
        // the viewport — a non-finite centre or FOV projects every
        // object to NaN and the chart draws black with nothing on it
        // — so it is ignored.
        if (pan.x.isFinite() && pan.y.isFinite() && zoom.isFinite() && zoom > 0f && minOf(wPx, hPx) > 0f) {
            val dpp = fovDeg / minOf(wPx, hPx)
            centerRa = norm360(centerRa - pan.x * dpp)
            centerDec = (centerDec + pan.y * dpp).coerceIn(-89.0, 89.0)
            chartUp = null
            // Pinch zoom: 0.25°–150° (360× at the deep end).
            // At ≤ 5° the planets' major moons appear around
            // them, big (buildChartModel).
            val oldFov = fovDeg
            val newFov = (fovDeg / zoom).coerceIn(0.25, 180.0)
            fovDeg = newFov
            // Pinch zooms about the fingers, not about the screen
            // centre: the sky direction under the pinch centroid
            // keeps its screen position. Before, the centroid was
            // ignored and every pinch zoomed about the centre — a
            // 2× pinch at nx=+0.5 moved the star under the fingers
            // ~212 px on a 1000 px canvas. The residual below is the
            // north-up roll: the camera re-derives "up" from the new
            // centre, so an off-centre star can still shift a few px
            // (verified: ≤ ~10 px for a 2× pinch in normal sky;
            // near a celestial pole the roll twist dominates and the
            // fix is a wash — see the DB audit, 2026-12-10).
            if (zoom != 1f) {
                val rPx = minOf(wPx, hPx) / 2f
                if (rPx > 0f) {
                    val nx = ((centroid.x - wPx / 2f) / rPx).toDouble()
                    val ny = ((hPx / 2f - centroid.y) / rPx).toDouble()
                    val rho = sqrt(nx * nx + ny * ny).coerceAtMost(1.0)
                    if (rho > 1e-6) {
                        val vc = Camera(centerRa, centerDec, oldFov).unproject(nx, ny)
                        if (vc != null) {
                            val sinHalfNew = sin(newFov * PI / 360.0)
                            val deltaNew = asin((sinHalfNew * rho).coerceIn(-1.0, 1.0))
                            val f = vecFromRaDec(centerRa, centerDec)
                            val d = f.dot(vc)
                            val px = f.x - d * vc.x
                            val py = f.y - d * vc.y
                            val pz = f.z - d * vc.z
                            val len = sqrt(px * px + py * py + pz * pz)
                            if (len > 1e-9) {
                                val f2 = Vec3(
                                    vc.x * cos(deltaNew) + px / len * sin(deltaNew),
                                    vc.y * cos(deltaNew) + py / len * sin(deltaNew),
                                    vc.z * cos(deltaNew) + pz / len * sin(deltaNew),
                                )
                                val (ra2, dec2) = raDecFromVec(f2)
                                centerRa = ra2
                                centerDec = dec2.coerceIn(-89.0, 89.0)
                            }
                        }
                    }
                }
            }
            // Entering a planet's orbit (13.8.11): pinching in with
            // the FOV at or below where the moons appear (≤ 5°) and
            // a planet with moons centred on the chart replaces the
            // chart with that planet's orbit map (see OrbitMapScreen)
            // — the chart is no longer the same map once inside the
            // orbit. The Sun has an orbit too (13.8.113): the Solar
            // System map, with the planets around it — same trigger,
            // same FOV. The check runs on EVERY pinch-in event at
            // ≤ 5°, not only on the crossing: crossing 5° with the
            // wrong planet centred (or the wrong detail open) and
            // then centring the right one while still pinching used
            // to need a zoom-out and a second crossing.
            // A detail may be open — but only the target's own
            // (13.8.113, confirmed by the user): the natural flow is to
            // tap the planet (its detail opens) and then pinch in to
            // enter its orbit, and the old `picked == null` gate
            // blocked exactly that — the trigger never fired with
            // the detail open, so it "only unlocked after the
            // button". Entering closes the detail. A detail of
            // anything else still blocks the trigger: a pinch over
            // an unrelated detail must not steal the screen.
            // The candidates come from the celestial data (built once
            // per instant), not from a fresh Planets.states() — the
            // crossing used to pay ~1.150 Kepler evaluations for it.
            if (zoom > 1f && newFov <= PLANET_MOON_FOV_DEG && orbitStack.isEmpty()) {
                val planetCandidate = celestialData.planets
                    .filter { PlanetMoons.forPlanet(it.state.planet).isNotEmpty() }
                    .mapNotNull { entry ->
                        val d = angularDistDeg(entry.raDeg, entry.decDeg, centerRa, centerDec)
                        if (d <= newFov * 0.35) entry.state.planet to d else null
                    }
                    .minByOrNull { it.second }
                val (sunRa, sunDec) = celestialData.sunRaDec
                val sunD = angularDistDeg(sunRa, sunDec, centerRa, centerDec)
                val sunCandidate = if (sunD <= newFov * 0.35) sunD else null
                // Nearest candidate wins; the open detail, if
                // any, must belong to that candidate.
                val target: OrbitTarget? = when {
                    planetCandidate != null
                        && (sunCandidate == null || planetCandidate.second <= sunCandidate)
                        && (picked == null || pickedIsOfPlanet(picked, planetCandidate.first)) ->
                        OrbitTarget.PlanetOrbit(planetCandidate.first)
                    sunCandidate != null && (picked == null || picked is Picked.Sun) ->
                        OrbitTarget.SolarOrbit
                    else -> null
                }
                if (target != null) {
                    picked = null
                    detailFromSearch = false
                    detailFromMessier = false
                    // The saved centre already includes this event's
                    // pan (it was applied above); only the FOV is the
                    // pre-crossing one, so going back lands at the
                    // previous zoom instead of re-triggering the map.
                    orbitReturn = Triple(centerRa, centerDec, oldFov)
                    orbitStack = listOf(target)
                }
            }
        }
    }
    // The forwarder below (and the canvas) read the handler through
    // this ref, so a gesture in progress always sees the latest one
    // without restarting — same pattern as the canvas itself.
    val latestHandlePanZoom by rememberUpdatedState(handlePanZoom)
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding()) {
        // Borda de vidro (13.8.2): sem ela o vidro só de preenchimento
        // não se vê no OLED — os botões liam-se como círculos escuros
        // sólidos. Desligado, sem borda, como antes. Definida aqui para
        // servir ao cabeçalho, aos botões de hora e ao X do detalhe.
        val glassButtonBorder = Modifier.then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier)
        val glassPillBorder = Modifier.then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), RoundedCornerShape(50)) else Modifier)
        // Translucent over the chart in every visual mode that asks for it
        // (the user, 2026-12-13): cap the fill alpha so the buttons never
        // read as opaque blocks over the black sky; Opaco keeps its fill.
        val chartButtonColor = glassOr(MaterialTheme.colorScheme.secondaryContainer).let { if (liquidGlassActive()) it.copy(alpha = minOf(it.alpha, 0.20f)) else it }
        // Orbit map instead of the chart header + canvas while a
        // planet's orbit is open (see OrbitMapScreen).
        if (orbitStack.isEmpty()) {
        // Header: back chevron + title/subtitle, "Buscar" on the right,
        // vertically centred between the two lines. No "AO VIVO" pill — the
        // subtitle is the only live indicator.
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Brilho especular do vidro, como nos botões de som e de
            // câmera ao lado: sem ele, sobre o fundo liso do cabeçalho,
            // o botão só tinha o preenchimento translúcido e a borda e
            // lia-se como um círculo escuro sólido.
            Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(CircleShape).then(glassButtonBorder)) {
                if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), CircleShape))
                FilledTonalIconButton(onClick = {
                    // The back arrow always leaves for Início — never for the
                    // search, whatever opened the chart and whether a detail
                    // is open (the detail has its own X to close it).
                    onGoHome()
                }, colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = chartButtonColor), modifier = Modifier.size(TopCircleButtonSize)) {
                    Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back), modifier = Modifier.size(TopCircleIconSize))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.a5chart_title), style = MaterialTheme.typography.headlineSmallEmphasized)
                Text(
                    stringResource(R.string.a5chart_live),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // -1 h / +1 h no topo, onde estavam som/câmara/Buscar
            // (2026-12-13): as três opções desceram para baixo, ao
            // alcance do polegar, e as horas subiram para o lugar delas.
            Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(RoundedCornerShape(50)).then(glassPillBorder)) {
                if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), RoundedCornerShape(50)))
                FilledTonalButton(onClick = { offsetHours -= 1 }, colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = chartButtonColor), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.width(64.dp).height(40.dp)) { Text("−1 h", textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            }
            Spacer(Modifier.width(8.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(RoundedCornerShape(50)).then(glassPillBorder)) {
                if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), RoundedCornerShape(50)))
                FilledTonalButton(onClick = { offsetHours += 1 }, colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = chartButtonColor), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.width(64.dp).height(40.dp)) { Text("+1 h", textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            }
        }
        // The chart fills the available space — but only while no
        // detail card is open. With a card open the chart is squeezed
        // into the strip above it and every label overlaps the next
        // one (visual pollution); the card then sits on the plain
        // background instead, and the chart comes back when the card
        // closes. Entering an orbit from a detail still works from
        // the detail's own "Ver órbita" button.
        // While a detail is open the canvas is not composed, so its
        // gesture detectors are gone too — but the pinch into an orbit
        // must still work from the detail (the documented flow is to
        // tap the planet and then pinch in): this forwarder keeps
        // pinch/pan alive on the (empty) chart area and sends it to the
        // same handler. It is only installed with a detail open, so it
        // can never double-handle a gesture with the canvas.
        // Sub-threshold pan/zoom accumulates here, as in the canvas:
        // a very slow pinch still moves once past 2 px / 1%.
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth()
                .then(
                    if (picked != null) Modifier.pointerInput(Unit) {
                        var pendingPan = Offset.Zero
                        var pendingZoom = 1f
                        var pendingCentroid = Offset.Zero
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            pendingCentroid = centroid
                            pendingPan += pan
                            pendingZoom *= zoom
                            if (pendingPan.getDistance() < 2f && kotlin.math.abs(pendingZoom - 1f) < 0.01f) return@detectTransformGestures
                            latestHandlePanZoom(pendingPan, pendingZoom, pendingCentroid, size.width.toFloat(), size.height.toFloat())
                            pendingPan = Offset.Zero
                            pendingZoom = 1f
                        }
                    } else Modifier,
                ),
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            if (picked == null) {
            SkyChartCanvas(
                model = model,
                onPick = { pick ->
                    // The chicken opens its dialog, not a normal detail —
                    // and it is gone as soon as the dialog opens.
                    if (pick is Picked.Chicken) {
                        chickenPos = null
                        chickenTapCount = 0
                        showChickenDialog = true
                    } else {
                        // Um toque na carta abre um detalhe da carta:
                        // fechar volta a ficar na carta, mesmo que o
                        // detalhe anterior viesse da busca ou do catálogo.
                        detailFromSearch = false
                        detailFromMessier = false
                        picked = pick
                    }
                },
                onCanvasTap = {
                    // Secret trigger: 10 quick taps in a row ON EMPTY
                    // SKY. The canvas only calls this when the tap hit
                    // no object, constellation or band, so taps that open
                    // details do not count and the 10th tap is never
                    // stolen from an object. A pause of more than 2 s
                    // between taps restarts the count, and taps while
                    // the chicken is already out do not count.
                    // No hint, no feedback, no counter anywhere.
                    // Returns true on the 10th tap, consuming it so the
                    // tap does not also close the open details.
                    if (chickenPos != null) return@SkyChartCanvas false
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - chickenLastTapMs > CHICKEN_TAP_GAP_MS) chickenTapCount = 0
                    chickenLastTapMs = nowMs
                    chickenTapCount += 1
                    if (chickenTapCount >= CHICKEN_TAP_COUNT) {
                        chickenTapCount = 0
                        chickenSavedViewport = Triple(centerRa, centerDec, fovDeg)
                        chickenPos = randomChickenPosition(model, centerRa, centerDec, fovDeg)
                        true
                    } else false
                },
                onPanZoom = { pan, zoom, centroid -> latestHandlePanZoom(pan, zoom, centroid, wPx, hPx) },
                onCloseDetails = closeDetail,
                skyAnim = skyAnim,
            )
            }
        }
        } else {
            // Top of the orbit stack is the map on screen (13.8.113):
            // a planet's moon map, the Sun's Solar System map, or
            // Earth's satellite map. Pinch-out / back pops one level
            // (see closeOrbitMap); a tap on a moon/satellite/planet
            // opens its detail over the map, as before.
            // But only while no detail card is open — the same rule
            // as the chart above (13.8.116): with a card open the map
            // is squeezed into the strip above it and every label
            // overlaps the next one (visual pollution — Saturn's 146
            // moons, the solar map's planets). The card then sits on
            // the plain background instead, and the map comes back
            // when the card closes. Applies to all three orbit maps
            // (planet, solar, Earth).
            if (picked == null) {
            when (val orbit = orbitStack.lastOrNull()) {
                is OrbitTarget.PlanetOrbit -> OrbitMapScreen(
                    planet = orbit.planet,
                    onBack = closeOrbitMap,
                    onOpenMoon = { moon, planet ->
                        // Every OrbitMoon carries exactly one of major /
                        // minor, but a moon with neither must not crash
                        // the tap — it simply opens nothing.
                        val newPicked: Picked? = if (moon.major != null) {
                            Picked.PlanetMoon(moon.major, planet)
                        } else {
                            moon.minor?.let { minor ->
                                Picked.PlanetMoonLiteral(
                                    name = minor.name,
                                    note = when {
                                        minor.group == "Inner" -> "Lua interna de ${L.s(planet.nameRes)}"
                                        minor.group.isNotEmpty() -> "Lua do grupo ${minor.group} de ${L.s(planet.nameRes)}"
                                        else -> "Lua de ${L.s(planet.nameRes)}"
                                    },
                                    diameterKm = minor.diameterKm,
                                    orbitKm = minor.orbitKm,
                                    periodDays = minor.periodDays,
                                    planet = planet,
                                    retrograde = minor.retrograde,
                                )
                            }
                        }
                        if (newPicked != null) picked = newPicked
                    },
                    onOpenPlanet = { planet ->
                        picked = Planets.states(t, date, lat, lon, zone)
                            .firstOrNull { it.planet == planet }
                            ?.let { Picked.Planet(it) }
                        if (picked != null) {
                            detailFromSearch = false
                            detailFromMessier = false
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                is OrbitTarget.SolarOrbit -> SolarOrbitMapScreen(
                    onBack = closeOrbitMap,
                    onOpenSun = {
                        picked = Picked.Sun(
                            celestialData.sunRaDec.first, celestialData.sunRaDec.second,
                            celestialData.sunPos.altitude, celestialData.sunPos.azimuth,
                        )
                        detailFromSearch = false
                        detailFromMessier = false
                    },
                    onOpenPlanet = { planet ->
                        picked = if (planet == null) {
                            Picked.Earth
                        } else {
                            Planets.states(t, date, lat, lon, zone)
                                .firstOrNull { it.planet == planet }
                                ?.let { Picked.Planet(it) }
                        }
                        if (picked != null) {
                            detailFromSearch = false
                            detailFromMessier = false
                        }
                    },
                    onEnterOrbit = { planet ->
                        // Nested orbit (13.8.113): pinching in on a
                        // planet inside the solar map enters its orbit
                        // — planets with moons, or Earth (satellites).
                        // Mercury/Venus have no orbit map, so the
                        // pinch stays on the solar map. Same detail
                        // rule as the chart trigger: only the target's
                        // own detail (or none) lets the entry through,
                        // and entering closes it.
                        val allowed = when {
                            planet == null -> picked == null || picked is Picked.Earth
                                || picked is Picked.Moon || picked is Picked.Satellite
                            PlanetMoons.forPlanet(planet).isNotEmpty() ->
                                picked == null || pickedIsOfPlanet(picked, planet)
                            else -> false
                        }
                        if (allowed) {
                            picked = null
                            detailFromSearch = false
                            detailFromMessier = false
                            orbitStack = orbitStack + if (planet == null) {
                                OrbitTarget.EarthOrbit
                            } else {
                                OrbitTarget.PlanetOrbit(planet)
                            }
                        }
                        allowed
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                is OrbitTarget.EarthOrbit -> EarthOrbitMapScreen(
                    onBack = closeOrbitMap,
                    onOpenMoon = {
                        val m = Astro.moonState(t, lat, lon)
                        picked = Picked.Moon(m, Astro.moonDay(date, zone, lat, lon))
                        detailFromSearch = false
                        detailFromMessier = false
                    },
                    onOpenSatellite = { tracked ->
                        val fix: SatelliteLive.Fix? = when (tracked) {
                            Satellites.Tracked.ISS -> issFix?.let { SatelliteLive.Fix(it.lat, it.lon, it.altitudeKm) }
                            else -> satFixes[tracked]
                        }
                        val (alt, az) = if (fix != null) {
                            val (ra, dec) = satelliteTopocentricRaDec(fix, t, lat, lon)
                            Astro.skyPosition(ra, dec, t, lat, lon)
                                .let { it.altitude to it.azimuth }
                        } else {
                            0.0 to 0.0
                        }
                        picked = Picked.Satellite(tracked, fix, alt, az)
                        detailFromSearch = false
                        detailFromMessier = false
                    },
                    onOpenEarth = {
                        picked = Picked.Earth
                        detailFromSearch = false
                        detailFromMessier = false
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                null -> Unit
            }
            } else {
                // Detail open: the map is hidden, but the empty strip
                // above the card must still hold the space — otherwise
                // the card rises to the top of the screen instead of
                // sitting at the bottom like on the chart. The spacer
                // takes the map's place (same weight) with nothing in
                // it, so the card stays low and the background stays
                // clean.
                Spacer(Modifier.weight(1f).fillMaxWidth())
            }
        }
        // The chart hint, time shift and date: hidden while a detail
        // card is open, so they do not show behind it.
        if (orbitStack.isEmpty() && picked == null) {
        Text(
            stringResource(R.string.a5chart_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            textAlign = TextAlign.Center,
        )
        // Data centrada, com o "Agora" ao lado quando a hora está
        // deslocada — sem colidir com os botões grandes de baixo.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                DateTimeFormatter.ofPattern("d MMMM yyyy · HH:mm", Locale.getDefault())
                    .format(Instant.ofEpochSecond(t).atZone(zone)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (offsetHours != 0) {
                Spacer(Modifier.width(12.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(RoundedCornerShape(50)).then(glassPillBorder)) {
                    if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), RoundedCornerShape(50)))
                    FilledTonalButton(onClick = { offsetHours = 0 }, colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = chartButtonColor), modifier = Modifier) { Text(stringResource(R.string.dt_now)) }
                }
            }
        }
        // Som, câmara/RA e busca em baixo: três círculos iguais de
        // 45 dp (30% menores que os 64 dp anteriores) centrados ao alcance do polegar (2026-12-13, o
        // utilizador: contidos, busca só com a lupa, sem pílula).
        // Ícones centrados, mola ao pressionar.
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(CircleShape).then(glassButtonBorder)) {
                if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), CircleShape))
                FilledTonalIconButton(
                    onClick = onToggleMute,
                    colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = chartButtonColor),
                    modifier = Modifier.size(45.dp),
                ) {
                    Icon(
                        if (soundMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        stringResource(if (soundMuted) R.string.a5chart_sound_unmute else R.string.a5chart_sound_mute),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(CircleShape).then(glassButtonBorder)) {
                if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), CircleShape))
                FilledTonalIconButton(
                    onClick = onOpenAr,
                    colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = chartButtonColor),
                    modifier = Modifier.size(45.dp),
                ) {
                    Icon(Icons.Rounded.PhotoCamera, stringResource(R.string.a5ar_title), modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(CircleShape).then(glassButtonBorder)) {
                if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), CircleShape))
                FilledTonalIconButton(
                    onClick = onOpenSearch,
                    colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = chartButtonColor),
                    modifier = Modifier.size(45.dp),
                ) {
                    Icon(Icons.Rounded.Search, stringResource(R.string.a5chart_search), modifier = Modifier.size(20.dp))
                }
            }
        }
        }
        // Detail area: the detail sheet, scrollable, with a close (X)
        // button on top — closing the details keeps the chart open.
        // 13.8.2: the sheet is a real container now — AppCard, so with
        // liquid on it is glass and with liquid off it is the same card
        // as on the home screen (same card-style setting). Before it was
        // loose text on the black background in both modes.
        val detailScrollState = rememberScrollState()
        // 13.8.113 (the user): o card tem que mostrar tudo ao rolar — o
        // estado de rolagem era criado fora do picked?.let, por isso a
        // posição persistia entre fichas e o título/foto ficavam cortados
        // no topo ao abrir outra ficha; volta sempre ao topo. E o teto
        // fixo de 460 dp vira 75% da altura da tela, para o card crescer
        // com o aparelho em vez de esconder conteúdo num teto baixo.
        LaunchedEffect(picked) { detailScrollState.scrollTo(0) }
        val detailMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.75f
        picked?.let { pick ->
            AppCard(
                modifier = Modifier.fillMaxWidth().heightIn(max = detailMaxHeight).padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    // Brilho especular do vidro, como no botão de voltar
                    // e nos botões de som e câmera do cabeçalho.
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.touchPhysics(CircleShape).then(glassButtonBorder)) {
                        if (liquidGlassActive()) Box(Modifier.matchParentSize().background(glassSpecularBrush(), CircleShape))
                        FilledTonalIconButton(onClick = closeDetail, colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = chartButtonColor), modifier = Modifier.size(TopCircleButtonSize)) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.a5chart_close_details), modifier = Modifier.size(TopCircleIconSize))
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(detailScrollState)) {
                        DetailView(
                            pick, t, date, lat, lon, zone, fmt, onOpenPointer, mwNight, mwNext,
                        onOpenMoon = {
                            val m = Astro.moonState(t, lat, lon)
                            picked = Picked.Moon(m, Astro.moonDay(date, zone, lat, lon))
                        },
                        onOpenPlanetMoon = { moon, planet ->
                            picked = Picked.PlanetMoon(moon, planet)
                        },
                        onOpenPlanetMoonLiteral = { literal ->
                            picked = literal
                        },
                        onOpenPlanet = { planet ->
                            picked = if (planet == null) {
                                Picked.Earth
                            } else {
                                Planets.states(t, date, lat, lon, zone)
                                    .firstOrNull { it.planet == planet }
                                    ?.let { Picked.Planet(it) }
                            }
                        },
                        onOpenOrbitMap = { planet ->
                            // Mercury/Venus have no moons, so there is no
                            // orbit map to show — ignore the entry instead
                            // of opening an empty map (only the central
                            // disc, no bodies or rings). The detail button
                            // is already hidden for them (PlanetDetail only
                            // shows it inside moons.isNotEmpty()); this
                            // guards the single choke point so no empty
                            // PlanetOrbit can ever be pushed from a detail.
                            if (PlanetMoons.forPlanet(planet).isNotEmpty()) {
                                picked = null
                                detailFromSearch = false
                                detailFromMessier = false
                                // "Ver órbita" entry: no viewport to restore
                                // on back — the chart stays as it was.
                                orbitReturn = null
                                orbitStack = listOf(OrbitTarget.PlanetOrbit(planet))
                            }
                        },
                        onOpenSolarOrbit = {
                            picked = null
                            detailFromSearch = false
                            detailFromMessier = false
                            orbitReturn = null
                            orbitStack = listOf(OrbitTarget.SolarOrbit)
                        },
                        onOpenEarthOrbit = {
                            picked = null
                            detailFromSearch = false
                            detailFromMessier = false
                            orbitReturn = null
                            orbitStack = listOf(OrbitTarget.EarthOrbit)
                        },
                    )
                    Gap(16.dp)
                }
            }
        }
        }
        // The chicken's dialog: the bird, and the message. Closing it
        // restores the chart behind it (closeChickenDialog) — the chicken
        // is already gone.
        if (showChickenDialog) {
            androidx.compose.material3.AlertDialog(
containerColor = glassOr(MaterialTheme.colorScheme.surfaceContainerHigh),
                onDismissRequest = { closeChickenDialog() },
                icon = { ChickenVisual(size = 96.dp) },
                title = { Text(stringResource(R.string.a5chart_chicken_title)) },
                text = { Text(stringResource(R.string.a5chart_chicken_message)) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = { closeChickenDialog() }, modifier = Modifier.touchPhysics()) {
                        // Plain OK: the message already ends with
                        // "Aproveite o céu", so the button repeating it
                        // said the same thing twice.
                        Text(stringResource(android.R.string.ok))
                    }
                },
            )
        }
    }
}

/** Cache for one radial-gradient brush, keyed by its parameters. */
private class GlowBrushCache {
    private var brush: Brush? = null
    private var color: Color? = null
    private var cx = Float.NaN
    private var cy = Float.NaN
    private var radius = Float.NaN

    fun get(color: Color, cx: Float, cy: Float, radius: Float): Brush {
        val cached = brush
        if (cached == null || this.color != color || this.cx != cx || this.cy != cy || this.radius != radius) {
            this.color = color
            this.cx = cx
            this.cy = cy
            this.radius = radius
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.05f), color.copy(alpha = 0.0f)),
                center = Offset(cx, cy),
                radius = radius,
            )
            return brush!!
        }
        return cached
    }
}

/** Star glow rings (radius factor to alpha), largest first — shared by every star draw. */
private val CHART_STAR_RINGS = floatArrayOf(3.06f, 0.10f, 2.35f, 0.12f, 1.76f, 0.22f, 1.35f, 0.35f)

/** Galaxy glow rings (rx, ry, alpha), largest first. */
private val CHART_GALAXY_RINGS = floatArrayOf(
    25f, 16.75f, 0.14f, 17.5f, 11.7f, 0.14f, 10.85f, 7.27f, 0.27f,
    8.35f, 5.6f, 0.11f, 6.5f, 4.35f, 0.25f,
)

/** Nebula knots (dx, dy) around the centre. */
private val CHART_NEBULA_KNOTS = floatArrayOf(-3f, 2f, 3f, 2f, 0f, -3.5f)

/** Label draw priority (lower first): constellations, then Sun/Moon/planets, then the rest. */
private fun chartLabelPriority(kind: ChartKind): Int = when (kind) {
    ChartKind.CONSTELLATION -> 0
    ChartKind.SUN, ChartKind.MOON, ChartKind.PLANET -> 1
    ChartKind.MESSIER, ChartKind.COMET, ChartKind.SATELLITE -> 2
    else -> 3
}

/**
 * The chart canvas. When [interactive] is false (the home miniature) there
 * are no gestures and no tap handling — the parent wraps it in the tappable
 * card.
 */
@Composable
internal fun SkyChartCanvas(
    model: ChartModel,
    onPick: (Picked) -> Unit = {},
    onPanZoom: (Offset, Float, Offset) -> Unit = { _, _, _ -> },
    onCloseDetails: () -> Unit = {},
    /** Every tap on EMPTY sky (the chart screen counts them for the hidden chicken).
     * Called only after the tap matched no object, constellation or
     * Milky Way band — taps on objects must not count. Returns true
     * when the tap was consumed (the 10th tap that summons the chicken),
     * so no detail closes underneath it. */
    onCanvasTap: (Offset) -> Boolean = { false },
    interactive: Boolean = true,
    /** The home-screen mini chart (13.8.114, the user): in FROSTED mode
     * the mini chart sits inside a frosted AppCard, so its opaque
     * white/black background would cover the frost and read as pure
     * white in the light theme. With this on, the canvas paints no
     * background — the frosted card (blurred sky + milky tint) shows
     * through, and the stars and labels draw on top of it. Only the
     * mini uses it; the full chart keeps its own background. */
    transparentBackground: Boolean = false,
    /** Occasional-animation state owned by the screen (full chart
     * only; the mini passes null). Temporal and gesture-independent. */
    skyAnim: SkyAnimationState? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    // A carta segue o tema (13.8.113): branca no tema claro, preta no
    // escuro — as estrelas, rótulos, linhas e Via Láctea já são em tons
    // escuros sobre o branco (ver abaixo). A carta cheia NÃO era exceção:
    // deixá-la sempre preta deixava um retângulo preto no meio da tela
    // clara. "light" decide as cores do desenho.
    val fullChart = !transparentBackground
    val light = !LocalAppColors.current.isDark
    val lineColor = if (light) Color(0xFF1A1A1A).copy(alpha = 0.45f) else Color.White.copy(alpha = if (fullChart) 0.5f else 0.45f)
    val starColor = if (light) Color(0xFF1A1A1A) else Color.White
    // Ícones de aglomerado do pacote de ícones de astronomia
    // (o zip): M13 é o único globular do catálogo, os
    // demais aglomerados são abertos — cada um leva o seu ícone.
    val clusterContext = LocalContext.current
    val clusterGlobularBitmap = remember(clusterContext) {
        BitmapFactory.decodeResource(clusterContext.resources, R.drawable.aglomerado_globular).asImageBitmap()
    }
    val clusterOpenBitmap = remember(clusterContext) {
        BitmapFactory.decodeResource(clusterContext.resources, R.drawable.aglomerado_aberto).asImageBitmap()
    }
    val planetColor = Color(0xFFFFC46B)
    val moonColor = if (light) Color(0xFF8F8F8F) else Color(0xFFE8E8E8)
    val bandColor = if (light) Color(0xFF222222) else Color.White
    val speckleColor = if (light) Color(0xFF333333) else Color(0xFFFFF2DC)
    val markerBlue = if (light) Color(0xFF2B5CB8) else Color(0xFF7FB8FF)
    val cometGreen = if (light) Color(0xFF2E7D32) else Color(0xFFB8E6B8)
    val quasarBlue = if (light) Color(0xFF2B5CB8) else Color(0xFFB8D8FF)
    // The gestures must follow the finger continuously and smoothly: the
    // pointer-input blocks use a STABLE key (Unit), never the model — the
    // model is rebuilt on every pan/zoom event, and keying on it cancelled
    // the in-progress gesture after the first event, so each swipe only
    // moved one frame. The latest model and callbacks are read through
    // rememberUpdatedState, so the running gesture always sees fresh data
    // without ever restarting.
    val latestModel by rememberUpdatedState(model)
    val latestOnPick by rememberUpdatedState(onPick)
    val latestOnPanZoom by rememberUpdatedState(onPanZoom)
    val latestOnCloseDetails by rememberUpdatedState(onCloseDetails)
    val latestOnCanvasTap by rememberUpdatedState(onCanvasTap)
    val mwLabel = stringResource(R.string.a5chart_milky_way)
    // Label position for the Milky Way band: the galactic centre when it
    // is on screen, else the middle of the longest visible band section.
    val mwLabelPos: Offset? = model.milkyWayCoreCenter
        ?: model.milkyWayBand.maxByOrNull { it.size }?.let { it[it.size / 2] }
    // Label paints, made once per theme (not per frame): the draw block
    // used to build two android.graphics.Paints on every draw. The
    // measure paint shares the same size, for the tap hit-boxes.
    val labelTextSizePx = with(LocalDensity.current) { 11.sp.toPx() }
    val labelPaint = remember(light, labelTextSizePx) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            color = android.graphics.Color.argb(220, if (light) 26 else 255, if (light) 26 else 255, if (light) 26 else 255)
            textSize = labelTextSizePx
        }
    }
    val dimPaint = remember(light, labelTextSizePx) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            color = android.graphics.Color.argb(140, if (light) 26 else 255, if (light) 26 else 255, if (light) 26 else 255)
            textSize = labelTextSizePx
            isFakeBoldText = true
        }
    }
    // Reused paths (reset before each use) and the cached radial
    // gradient for the galactic-core glow: the draw block used to
    // allocate a Path per Milky Way polyline, one per satellite
    // diamond, and a fresh Brush.radialGradient every frame.
    val bandPath = remember { Path() }
    val markerPath = remember { Path() }
    val moonPath = remember { Path() }
    // Label order (priority, then magnitude) is a property of the
    // model, not of the frame: sorted once per model instead of
    // building and sorting a label list inside every draw.
    val labelOrder = remember(model, fullChart) {
        model.items.indices
            .filter { i ->
                val item = model.items[i]
                item.label != null && !(fullChart && item.kind == ChartKind.STAR)
            }
            .sortedWith(compareBy({ i: Int -> chartLabelPriority(model.items[i].kind) }, { i: Int -> model.items[i].mag }))
            .toIntArray()
    }
    val placedLabelRects = remember { mutableListOf<Rect>() }
    // Label widths measured once, not per draw frame.
    val labelWidths = remember { mutableMapOf<String, Float>() }
    val gcGlowCache = remember { GlowBrushCache() }
    Canvas(
        modifier = modifier.fillMaxSize()
            .then(
                if (!interactive) Modifier else Modifier
                    .pointerInput(Unit) {
                        // Sub-threshold pan/zoom accumulates instead of
                        // being dropped per event: a very slow drag
                        // (under 2 px per event) used to look dead until
                        // one event happened to pass the threshold.
                        // Leftovers under the threshold carry into the
                        // next gesture — at most 2 px / 1% of zoom.
                        var pendingPan = Offset.Zero
                        var pendingZoom = 1f
                        var pendingCentroid = Offset.Zero
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            pendingCentroid = centroid
                            pendingPan += pan
                            pendingZoom *= zoom
                            if (pendingPan.getDistance() < 2f && kotlin.math.abs(pendingZoom - 1f) < 0.01f) return@detectTransformGestures
                            latestOnPanZoom(pendingPan, pendingZoom, pendingCentroid)
                            pendingPan = Offset.Zero
                            pendingZoom = 1f
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val m = latestModel
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = minOf(size.width, size.height) / 2f
                            // Nearest object, by how deep inside its own
                            // tap radius the tap lands: markers scale
                            // with the zoom, so the radius is per object
                            // (see ChartItem.touchRadiusPx) — a fixed
                            // 56 px missed the Moon's visible edge at
                            // deep zoom and was too generous when zoomed
                            // out. Only items inside their radius
                            // (score < 1) can win.
                            var bestObject: ChartItem? = null
                            var bestObjectScore = 1f
                            // Nearest object by raw distance, not by
                            // score: the anchor guard below compares
                            // distances, and the score winner is the
                            // deepest hit inside its own radius, not
                            // necessarily the closest marker.
                            var bestObjectD = Float.MAX_VALUE
                            var bestConstellation: ChartItem? = null
                            var bestConstellationD = Float.MAX_VALUE
                            for (it in m.items) {
                                val x = cx + it.nx * r
                                val y = cy - it.ny * r
                                val d = sqrt((offset.x - x) * (offset.x - x) + (offset.y - y) * (offset.y - y))
                                if (it.kind != ChartKind.CONSTELLATION) {
                                    if (d < bestObjectD) bestObjectD = d
                                    val score = d / it.touchRadiusPx
                                    if (score < bestObjectScore) {
                                        bestObjectScore = score
                                        bestObject = it
                                    }
                                }
                                if (it.kind == ChartKind.CONSTELLATION && d < bestConstellationD) {
                                    bestConstellationD = d
                                    bestConstellation = it
                                }
                            }
                            // A tap on a constellation's name opens the
                            // constellation (correction 6 of 13.8.1): the
                            // name is drawn BELOW the anchor — baseline =
                            // anchor + 3.3 * markerRadius + 11, markerRadius
                            // 9.9 * zoom for a constellation (mag 0, full
                            // chart; see the label loop in the draw block)
                            // — so the hit box is the label's own rect
                            // (baseline − 11 .. baseline + 3), measured
                            // from the real text width, not a fixed ±60 px
                            // and not the star under it. The old box sat
                            // ABOVE the anchor, where nothing is drawn: it
                            // opened the constellation from empty sky
                            // above the star, while a tap on the name
                            // itself — up to ~400 px below the anchor at
                            // deep zoom — missed it (only the 56 px anchor
                            // rule saved it near the default zoom).
                            val tapZoomScale = (90.0 / m.fovDeg).toFloat().coerceIn(0.5f, 12f)
                            // Same markerRadius as the draw block, for a
                            // constellation (mag 0.0, full chart).
                            val constellationMarkerR =
                                (((5.5f - 0f).coerceIn(0.5f, 6.5f) * 0.9f).coerceAtLeast(1f)) * tapZoomScale * 2f
                            val constellationLabelY = 3.3f * constellationMarkerR + 11f
                            var labelConstellation: Picked.Constellation? = null
                            var labelAnchor: ChartItem? = null
                            for (it in m.items) {
                                if (it.kind != ChartKind.CONSTELLATION || it.label == null) continue
                                val lx = cx + it.nx * r
                                val ly = cy - it.ny * r + constellationLabelY
                                val halfW = labelPaint.measureText(it.label) / 2f + 6f
                                if (kotlin.math.abs(offset.x - lx) < halfW && offset.y > ly - 11f && offset.y < ly + 3f) {
                                    labelConstellation = it.picked as? Picked.Constellation
                                    labelAnchor = it
                                    break
                                }
                            }
                            // Tap priority: the constellation name first,
                            // then the nearest star or object, then the
                            // constellation itself — on its anchor point,
                            // on a figure line, or in the empty space
                            // inside the figure. A tap on a star opens
                            // the star, never the constellation it
                            // belongs to: the constellation's anchor
                            // sits exactly on its anchor star, so the
                            // old rule let the constellation win
                            // whenever a star was tapped near it.
                            // The anchor keeps its 56 px, but only for
                            // taps at least as close to it as to the
                            // nearest object (13.8.119, same guard as
                            // the RA): a tap nearer to a star than to
                            // the anchor was aimed at the star — or at
                            // empty sky past it — not at the
                            // constellation. A tap on empty sky by the
                            // anchor keeps opening it: its nearest
                            // object is the anchor star itself, at the
                            // same distance as the anchor. (bestObjectD
                            // is MAX_VALUE when there is no object at
                            // all, so the guard passes then.) The
                            // figure-line and empty-space steps below
                            // are untouched: they still open the
                            // constellation when the tap lands on a
                            // line or inside the figure.
                            // The name keeps its priority, but only over
                            // the anchor star itself (13.8.119, guard 1,
                            // same as the RA): the label box sits above
                            // the anchor and bright neighbours sit 47-68
                            // px from it, so the box overlaps real
                            // stars — a tap inside the box that also
                            // lands inside another star's own radius
                            // opens that star. The anchor star is the
                            // marker at the label's own position (same
                            // RA/Dec as the constellation, so the same
                            // pixel — see CHART_SAME_DOT_PX), and a tap
                            // on it still opens the constellation's
                            // name. (bestObject is non-null only when
                            // the tap is inside an object's own radius,
                            // score < 1, so it is the chart's hit
                            // object, the same role as the RA's
                            // hitObject.)
                            // Whether the object hit is the anchor star
                            // of the constellation whose name was
                            // tapped: the marker at the label's own
                            // position, within CHART_SAME_DOT_PX.
                            val tapOnLabelAnchorStar = if (bestObject == null || labelAnchor == null) {
                                false
                            } else {
                                val ox = cx + bestObject.nx * r
                                val oy = cy - bestObject.ny * r
                                val ax = cx + labelAnchor.nx * r
                                val ay = cy - labelAnchor.ny * r
                                (ox - ax) * (ox - ax) + (oy - ay) * (oy - ay) <
                                    CHART_SAME_DOT_PX * CHART_SAME_DOT_PX
                            }
                            var pick: Picked? = when {
                                labelConstellation != null && (bestObject == null || tapOnLabelAnchorStar) -> labelConstellation
                                bestObject != null -> bestObject.picked
                                bestConstellation != null && bestConstellationD < 56f &&
                                    bestConstellationD <= bestObjectD -> bestConstellation.picked
                                else -> null
                            }
                            // Figure/hull checks only run when no object
                            // won outright — or when the winner is a star
                            // the clean chart does not draw (mag >
                            // labelMagLimit + 0.5: faint stars stay in the
                            // model and tappable, but they are invisible,
                            // so a tap on a figure line or inside a figure
                            // that landed inside one's 28 px floor radius
                            // opened the invisible star instead of the
                            // constellation whose line was tapped. A hit
                            // deep inside an object's own radius (score <
                            // 0.5) cannot lose to them, and they used to
                            // run on every tap.
                            val undrawnStarWon = bestObject != null && pick === bestObject.picked &&
                                bestObject.kind == ChartKind.STAR &&
                                bestObject.mag > labelMagLimit(m.fovDeg) + 0.5
                            if ((pick == null || undrawnStarWon) && bestObjectScore >= 0.5f) {
                                // The constellation's stick figure: the
                                // tap's distance to each figure's segments.
                                var figureConstellation: Picked.Constellation? = null
                                var figureD = Float.MAX_VALUE
                                for (figHit in m.constellationFigures) {
                                    for (poly in figHit.polys) {
                                        val d = distanceToPolylinePx(offset, poly, cx, cy, r)
                                        if (d < figureD) {
                                            figureD = d
                                            figureConstellation = figHit.picked
                                        }
                                    }
                                }
                                // Empty space inside a constellation's
                                // stick figure: the tap is inside the
                                // convex hull of the figure's stars, but
                                // not on a star, a line or the name. The
                                // hull is precomputed in the model, not
                                // rebuilt on every tap.
                                var hullConstellation: Picked.Constellation? = null
                                var hullD = Float.MAX_VALUE
                                val tapN = Offset((offset.x - cx) / r, (cy - offset.y) / r)
                                for (figHit in m.constellationFigures) {
                                    val hull = figHit.hull
                                    if (hull.size < 3) continue
                                    if (!pointInPolygon(tapN, hull)) continue
                                    var fd = Float.MAX_VALUE
                                    for (poly in figHit.polys) {
                                        fd = minOf(fd, distanceToPolylinePx(offset, poly, cx, cy, r))
                                    }
                                    if (fd < hullD) {
                                        hullD = fd
                                        hullConstellation = figHit.picked
                                    }
                                }
                                val figurePick = when {
                                    figureConstellation != null && figureD < CONSTELLATION_FIGURE_TAP_PX -> figureConstellation
                                    hullConstellation != null -> hullConstellation
                                    else -> null
                                }
                                // A figure/hull hit replaces the pick only
                                // when it is one — when no object won it is
                                // the pick itself, and when an undrawn star
                                // won and no line or figure was hit, the
                                // star keeps the tap (faint stars stay
                                // tappable in empty sky).
                                if (figurePick != null) pick = figurePick
                            }
                            if (pick != null) {
                                latestOnPick(pick)
                            } else {
                                // Tapping the Milky Way band (or its bright
                                // core) opens the Milky Way details. The
                                // precise Sgr A* marker keeps priority: a tap
                                // inside its own radius already matched above.
                                // The tolerance is the half band width plus
                                // 6 px (was 16): the old ~77 px halo opened
                                // the Milky Way from empty sky next to it.
                                // The combined list lives in the model, so
                                // no list is allocated per tap.
                                val bandWidthPx = m.bandWidthNorm * r
                                val nearBand = m.milkyWayCombined.any { poly ->
                                    distanceToPolylinePx(offset, poly, cx, cy, r) < bandWidthPx / 2f + 6f
                                }
                                if (nearBand) {
                                    latestOnPick(
                                        Picked.MilkyWay(
                                            m.milkyWayPosition.altitude,
                                            m.milkyWayPosition.azimuth,
                                        ),
                                    )
                                } else {
                                    // Empty sky: only these taps count
                                    // toward the hidden chicken (a tap on
                                    // an object must not consume one), and
                                    // the 10th tap summons it instead of
                                    // closing the open details.
                                    if (!latestOnCanvasTap(offset)) latestOnCloseDetails()
                                }
                            }
                        }
                    },
            )
            ,
    ) {
        // O fundo segue o tema (13.8.113): branco no claro, preto no
        // escuro — os elementos já são escuros sobre o branco (ver acima).
        // Mini chart only (13.8.114): with transparentBackground the
        // canvas paints no background, so the frosted card behind it
        // shows through instead of pure white.
        if (!transparentBackground) {
            drawRect(if (light) Color.White else Color.Black)
        }
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) / 2f
        // Real magnification: every marker radius grows as the field of
        // view narrows (90° is the reference), so a pinch-zoom enlarges
        // the stars and shows a smaller sky region in more detail, instead
        // of only spreading the stars apart at the same size.
        val zoomScale = (90.0 / model.fovDeg).toFloat().coerceIn(0.5f, 12f)
        // Planets' moons get their own, deeper scale at strong zoom: the
        // generic cap above keeps stars and glyphs from exploding, but at
        // the 0.25° deep end the moons must read big around the planet
        // instead of staying minimal dots.
        val moonScale = (90.0 / model.fovDeg).toFloat().coerceIn(1f, 14f)
        // Below-horizon dimming, except Sun/Moon: at 0.35 the dark
        // Moon disc vanished against the black (the user, 2026-12-13:
        // "Lua sumiu da carta") and stars showed through the Sun.
        val alphaOf: (ChartItem) -> Float = {
            if (!it.belowHorizon) 1f
            else when (it.kind) {
                ChartKind.MOON -> 0.8f
                ChartKind.SUN -> 0.9f
                else -> 0.35f
            }
        }
        // Occlusion discs (normalised coords): stars inside the Sun
        // or Moon disc are not drawn — at zoom they read as stars in
        // front of the Sun. One distance check per star, no cost.
        val occluders = model.items.mapNotNull {
            when (it.kind) {
                ChartKind.SUN -> Triple(it.nx, it.ny, 11f * zoomScale / r)
                ChartKind.MOON -> Triple(it.nx, it.ny, 14f * zoomScale / r)
                else -> null
            }
        }
        // Milky Way band: a faint, dusty glow along the galactic plane,
        // brighter and denser near the core, with tiny stars speckled
        // through it — it reads as starlight and dust, not a solid white
        // blotch. Drawn first, so the stars show through it.
        val bandWidthPx = model.bandWidthNorm * r
        // The Sun's screen position, once per draw: the comet tail
        // used to scan the whole item list for it per comet.
        val sunXY = model.items.firstOrNull { it.kind == ChartKind.SUN }
            ?.let { Offset(cx + it.nx * r, cy - it.ny * r) }
        fun drawBandPolyline(poly: List<Offset>, width: Float, alpha: Float) {
            if (poly.size < 2) return
            // One reused path (reset per use), not a fresh Path per
            // polyline per frame.
            bandPath.reset()
            bandPath.moveTo(cx + poly[0].x * r, cy - poly[0].y * r)
            for (i in 1 until poly.size) bandPath.lineTo(cx + poly[i].x * r, cy - poly[i].y * r)
            drawPath(bandPath, bandColor.copy(alpha = alpha), style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        // Carta limpa: a faixa não é uma faixa contínua — são nuvens
        // (bolhas separadas, bem fraquinhas, como na referência).
        // Sem os pontinhos nem o brilho do núcleo.
        if (fullChart) {
            fun drawClouds(poly: List<Offset>, sizeMul: Float, alphaMul: Float) {
                // Nuvens largas e espaçadas: a faixa lê-se como nuvens
                // separadas, não como uma lua fina contínua. Metade da
                // opacidade e uma nuvem a cada 5 pontos (antes 3), para
                // a faixa poluir menos: mais translúcida e mais espaçada.
                for (i in poly.indices step 5) {
                    val p = poly[i]
                    val q = poly.getOrNull(i + 1) ?: poly.getOrNull(i - 1) ?: continue
                    val ang = Math.toDegrees(atan2(-(q.y - p.y).toDouble(), (q.x - p.x).toDouble())).toFloat()
                    val wobble = 0.75f + 0.5f * (((i * 2654435761L) % 1000L) / 1000f)
                    val w = bandWidthPx * 0.5f * wobble * sizeMul
                    val h = bandWidthPx * 0.26f * wobble * sizeMul
                    val px = cx + p.x * r
                    val py = cy - p.y * r
                    rotate(ang, Offset(px, py)) {
                        drawOval(color = bandColor.copy(alpha = 0.015f * alphaMul), topLeft = Offset(px - w, py - h), size = Size(w * 2f, h * 2f))
                        drawOval(color = bandColor.copy(alpha = 0.025f * alphaMul), topLeft = Offset(px - w * 0.6f, py - h * 0.6f), size = Size(w * 1.2f, h * 1.2f))
                    }
                }
            }
            for (poly in model.milkyWayBand) drawClouds(poly, 1f, 1f)
            for (poly in model.milkyWayCore) drawClouds(poly, 1f, 1f)
        } else {
            for (poly in model.milkyWayBand) {
                drawBandPolyline(poly, bandWidthPx * 1.7f, 0.012f)
                drawBandPolyline(poly, bandWidthPx, 0.025f)
            }
            for (poly in model.milkyWayCore) {
                drawBandPolyline(poly, bandWidthPx * 1.7f, 0.02f)
                drawBandPolyline(poly, bandWidthPx * 1.25f, 0.04f)
            }
        }
        if (!fullChart) {
            for (sp in model.milkyWaySpeckles) {
                drawCircle(
                    color = speckleColor.copy(alpha = sp.alpha),
                    radius = sp.radius * zoomScale,
                    center = Offset(cx + sp.nx * r, cy - sp.ny * r),
                )
            }
            model.milkyWayCoreCenter?.let { c ->
                val gx = cx + c.x * r
                val gy = cy - c.y * r
                val glowR = bandWidthPx * 1.2f
                drawCircle(
                    brush = gcGlowCache.get(bandColor, gx, gy, glowR),
                    radius = glowR,
                    center = Offset(gx, gy),
                )
            }
        }
        // Permanent constellation lines only when zoomed in
        // : at minimum zoom (round disc) there
        // are no traces — only the occasional bright animation
        // draws a figure and it vanishes. Zooming in fades the
        // permanent traces in.
        val traceAlpha = ((75.0 - model.fovDeg) / 30.0).coerceIn(0.0, 1.0).toFloat() * 0.38f
        if (traceAlpha > 0f) {
            val traceColor = starColor.copy(alpha = traceAlpha)
            for (poly in model.segments) {
                for (i in 0 until poly.size - 1) {
                    drawLine(
                        color = traceColor,
                        start = Offset(cx + poly[i].x * r, cy - poly[i].y * r),
                        end = Offset(cx + poly[i + 1].x * r, cy - poly[i + 1].y * r),
                        strokeWidth = 1.2f,
                    )
                }
            }
        }
        // Animated constellation: one visible figure draws its
        // lines progressively, brighter, then fades away entirely.
        // Normalised coords, so it follows pan
        // and zoom like everything else.
        if (skyAnim != null) for (slot in skyAnim.figures) if (slot.key >= 0) {
            val fig = model.constellationFigures.firstOrNull { it.picked.constellation.nameRes == slot.key }
            if (fig != null) {
                var total = 0f
                for (poly in fig.polys) for (i in 0 until poly.size - 1) {
                    val dx = poly[i + 1].x - poly[i].x; val dy = poly[i + 1].y - poly[i].y
                    total += sqrt(dx * dx + dy * dy)
                }
                var budget = total * slot.drawn
                val animColor = starColor.copy(alpha = slot.alpha)
                val glowColor = starColor.copy(alpha = 0.30f * slot.alpha)
                for (poly in fig.polys) {
                    for (i in 0 until poly.size - 1) {
                        if (budget <= 0f) break
                        val dx = poly[i + 1].x - poly[i].x; val dy = poly[i + 1].y - poly[i].y
                        val len = sqrt(dx * dx + dy * dy)
                        if (len <= 0f) continue
                        val frac = (budget / len).coerceAtMost(1f)
                        val start = Offset(cx + poly[i].x * r, cy - poly[i].y * r)
                        val end = Offset(cx + (poly[i].x + dx * frac) * r, cy - (poly[i].y + dy * frac) * r)
                        drawLine(color = glowColor, start = start, end = end, strokeWidth = 7f)
                        drawLine(color = animColor, start = start, end = end, strokeWidth = 3.5f)
                        budget -= len
                    }
                }
                // The figure's stars light up with it.
                for (poly in fig.polys) {
                    if (poly.isEmpty()) continue
                    drawCircle(
                        color = animColor, radius = 3.5f,
                        center = Offset(cx + poly.first().x * r, cy - poly.first().y * r),
                    )
                    drawCircle(
                        color = animColor, radius = 3.5f,
                        center = Offset(cx + poly.last().x * r, cy - poly.last().y * r),
                    )
                }
            }
        }
        // Rare meteor: a short streak across the disc, discreet.
        if (skyAnim != null && skyAnim.meteorProgress >= 0f) {
            val rnd = kotlin.random.Random(skyAnim.meteorSeed)
            val startX = -0.75f + rnd.nextFloat() * 1.1f
            val startY = 0.35f + rnd.nextFloat() * 0.5f
            val dirX = if (rnd.nextBoolean()) 0.83f else -0.83f
            val dirY = -0.55f
            val headX = startX + dirX * skyAnim.meteorProgress * 0.85f
            val headY = startY + dirY * skyAnim.meteorProgress * 0.85f
            val alpha = skyAnim.meteorAlpha
            drawLine(
                color = starColor.copy(alpha = 0.75f * alpha),
                start = Offset(cx + (headX - dirX * 0.26f) * r, cy - (headY - dirY * 0.26f) * r),
                end = Offset(cx + headX * r, cy - headY * r),
                strokeWidth = 2f,
            )
            drawCircle(
                color = starColor.copy(alpha = 0.9f * alpha),
                radius = 2.5f,
                center = Offset(cx + headX * r, cy - headY * r),
            )
        }
        for (it in model.items) {
            // Estrelas suplementares (as da RA): só na carta cheia
            // interativa — a minicarta (não interativa) mantém o
            // aspeto de antes.
            if (!interactive && it.isExtraStar) continue
            // Carta limpa: só as estrelas mais brilhantes viram
            // pontinhos — as fracas continuam no modelo (tocáveis),
            // mas não poluem o desenho. As suplementares passam
            // sempre: são pontinhos até mag 5,0, como na RA.
            if (fullChart && it.kind == ChartKind.STAR && !it.isExtraStar && it.mag > labelMagLimit(model.fovDeg) + 0.5) continue
            if (it.kind == ChartKind.STAR && occluders.any { (ox, oy, orad) ->
                    val dx = it.nx - ox; val dy = it.ny - oy; dx * dx + dy * dy < orad * orad
                }) continue
            val x = cx + it.nx * r
            val y = cy - it.ny * r
            val a = alphaOf(it)
            if (it.isExtraStar) {
                // Pontinho branco simples, como na RA: cresce com o
                // zoom (zoomScale) mas sem o ×2 da carta cheia. Ao dar
                // zoom ganha a cor real e os detalhes das estrelas
                // brilhantes (mesma transição zoomT, a partir de
                // zoomScale 2): núcleo na cor espectral, brilho claro
                // no canto e 4 anéis concêntricos que somem para fora.
                // De longe continua o pontinho branco de antes (sem o
                // halo das brilhantes, para não mudar o aspeto).
                val rad = (((5.5 - it.mag).coerceIn(0.5, 6.5).toFloat() * 0.9f).coerceAtLeast(1f)) * zoomScale
                val zoomT = if (fullChart) ((zoomScale - 2f) / 1.5f).coerceIn(0f, 1f) else 0f
                drawCircle(color = starColor.copy(alpha = (1f - zoomT) * a), radius = rad, center = Offset(x, y))
                if (zoomT > 0f) {
                    val sc = StarAppearance.colorFor((it.picked as? Picked.Star)?.star?.spectralType)
                    var ring = 0
                    while (ring < CHART_STAR_RINGS.size) { drawCircle(color = sc.copy(alpha = CHART_STAR_RINGS[ring + 1] * zoomT * a), radius = rad * CHART_STAR_RINGS[ring], center = Offset(x, y)); ring += 2 }
                    drawCircle(color = sc.copy(alpha = zoomT * a), radius = rad, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.4f * zoomT * a), radius = rad * 0.4f, center = Offset(x - rad * 0.3f, y - rad * 0.32f))
                }
                continue
            }
            when (it.kind) {
                ChartKind.STAR -> {
                    // Carta limpa: as estrelas são maiores — as de fundo
                    // continuam só pontinhos.
                    val rad = (((5.5 - it.mag).coerceIn(0.5, 6.5).toFloat() * 0.9f).coerceAtLeast(1f)) * zoomScale * (if (fullChart) 2f else 1f)
                    // Estrelas com a cor real ao dar zoom (redesign:
                    // 6 tipos por cor espectral, 8162–8167): núcleo na
                    // cor, brilho claro no canto e 4 anéis concêntricos
                    // que somem para fora (1,35 / 1,76 / 2,35 / 3,06 R).
                    // Os alfas são os da composição aninhada — os anéis
                    // são desenhados do maior para o menor sobre o preto,
                    // por isso cada alfa é a diferença para o anel de
                    // baixo, não o brilho final medido na referência
                    // (0,60 / 0,38 / 0,21 / 0,10). De longe continuam
                    // pontinhos brancos, como na referência da carta limpa.
                    val zoomT = if (fullChart) ((zoomScale - 2f) / 1.5f).coerceIn(0f, 1f) else 0f
                    drawCircle(color = starColor.copy(alpha = 0.45f * (1f - zoomT) * a), radius = rad * 2.2f, center = Offset(x, y))
                    drawCircle(color = starColor.copy(alpha = (1f - zoomT) * a), radius = rad, center = Offset(x, y))
                    if (zoomT > 0f) {
                        val sc = StarAppearance.colorFor((it.picked as? Picked.Star)?.star?.spectralType)
                        var ring = 0
                    while (ring < CHART_STAR_RINGS.size) { drawCircle(color = sc.copy(alpha = CHART_STAR_RINGS[ring + 1] * zoomT * a), radius = rad * CHART_STAR_RINGS[ring], center = Offset(x, y)); ring += 2 }
                        drawCircle(color = sc.copy(alpha = zoomT * a), radius = rad, center = Offset(x, y))
                        drawCircle(color = Color.White.copy(alpha = 0.4f * zoomT * a), radius = rad * 0.4f, center = Offset(x - rad * 0.3f, y - rad * 0.32f))
                    }
                }
                ChartKind.MESSIER -> {
                    // Carta limpa: ponto branco com brilho suave, como
                    // na referência — sem os glifos. Ao dar zoom, a
                    // galáxia mostra o desenho dela (redesign 8170):
                    // núcleo claro e anéis elípticos que somem para fora.
                    if (fullChart) {
                        val zoomT = ((zoomScale - 1.5f) / 1.5f).coerceIn(0f, 1f)
                        val isGalaxy = (it.picked as? Picked.Messier)?.obj?.kind == DeepSky.Kind.GALAXY
                        if (isGalaxy && zoomT > 0f) {
                            // Galáxia (redesign 8170): núcleo claro
                            // redondo e 5 anéis elípticos HORIZONTAIS em
                            // tom creme (sem inclinação, achatamento
                            // 0,67), com os raios e os brilhos medidos na
                            // referência (5,0 / 3,5 / 2,17 / 1,67 / 1,3 R).
                            // Alfas de composição aninhada (ver estrelas).
                            val gc = Color(0xFFFFF5DC)
                            var ring = 0
                            while (ring < CHART_GALAXY_RINGS.size) {
                                val rx = CHART_GALAXY_RINGS[ring]
                                val ry = CHART_GALAXY_RINGS[ring + 1]
                                drawOval(
                                    color = gc.copy(alpha = CHART_GALAXY_RINGS[ring + 2] * zoomT * a),
                                    topLeft = Offset(x - rx * zoomScale, y - ry * zoomScale),
                                    size = Size(rx * 2f * zoomScale, ry * 2f * zoomScale),
                                )
                                ring += 3
                            }
                            drawCircle(color = gc.copy(alpha = zoomT * a), radius = 5f * zoomScale, center = Offset(x, y))
                            // De longe: disco branco com dois anéis de
                            // brilho (redesign 8187: 1,6 R e 2,0 R).
                            drawCircle(color = starColor.copy(alpha = 0.10f * (1f - zoomT) * a), radius = 10f * zoomScale, center = Offset(x, y))
                            drawCircle(color = starColor.copy(alpha = 0.26f * (1f - zoomT) * a), radius = 8f * zoomScale, center = Offset(x, y))
                            drawCircle(color = starColor.copy(alpha = (1f - zoomT) * a), radius = 5f * zoomScale, center = Offset(x, y))
                        } else {
                            drawCircle(color = starColor.copy(alpha = 0.10f * a), radius = 10f * zoomScale, center = Offset(x, y))
                            drawCircle(color = starColor.copy(alpha = 0.26f * a), radius = 8f * zoomScale, center = Offset(x, y))
                            drawCircle(color = starColor.copy(alpha = a), radius = 5f * zoomScale, center = Offset(x, y))
                        }
                    } else {
                    // One glyph per kind (the object's kind rides on the
                    // Picked.Messier). Clusters do not split globular from
                    // open: DeepSky.Kind has a single CLUSTER.
                    when ((it.picked as? Picked.Messier)?.obj?.kind) {
                        DeepSky.Kind.GALAXY -> {
                            // Tilted ellipse with a bright core.
                            rotate(-30f, Offset(x, y)) {
                                drawOval(
                                    color = starColor.copy(alpha = 0.85f * a),
                                    topLeft = Offset(x - 7f * zoomScale, y - 3f * zoomScale),
                                    size = Size(14f * zoomScale, 6f * zoomScale),
                                    style = Stroke(width = 1.2f),
                                )
                            }
                            drawCircle(color = starColor.copy(alpha = a), radius = 1.6f * zoomScale, center = Offset(x, y))
                        }
                        DeepSky.Kind.NEBULA -> {
                            // A faint cloud with three bright knots in a triangle.
                            drawCircle(color = starColor.copy(alpha = 0.22f * a), radius = 7f * zoomScale, center = Offset(x, y))
                            var knot = 0
                            while (knot < CHART_NEBULA_KNOTS.size) {
                                drawCircle(
                                    color = starColor.copy(alpha = 0.9f * a),
                                    radius = 1.5f * zoomScale,
                                    center = Offset(x + CHART_NEBULA_KNOTS[knot] * zoomScale, y + CHART_NEBULA_KNOTS[knot + 1] * zoomScale),
                                )
                                knot += 2
                            }
                        }
                        else -> {
                            // Cluster: o ícone do pacote de ícones de
                            // astronomia (o zip), tingido com a
                            // cor do tema — M13 é o único globular do
                            // catálogo, os demais são abertos.
                            val isGlobular = (it.picked as? Picked.Messier)?.obj?.designation == "M13"
                            val clusterBitmap = if (isGlobular) clusterGlobularBitmap else clusterOpenBitmap
                            val clusterSizePx = (18f * zoomScale).toInt().coerceAtLeast(1)
                            drawImage(
                                image = clusterBitmap,
                                dstOffset = IntOffset((x - clusterSizePx / 2f).toInt(), (y - clusterSizePx / 2f).toInt()),
                                dstSize = IntSize(clusterSizePx, clusterSizePx),
                                colorFilter = ColorFilter.tint(starColor.copy(alpha = a)),
                            )
                        }
                    }
                    }
                }
                ChartKind.PLANET -> {
                    // Cada planeta na sua cor real, com anéis de brilho
                    // e o brilho no canto (redesign) — o mesmo desenho
                    // da órbita. Os anéis de brilho ficam rente ao disco
                    // (1,22 / 1,40 / 1,62 R, medidos nas referências da
                    // órbita), não longe como antes. Saturno leva os
                    // anéis: duas elipses finas quase de perfil
                    // (redesign 8154/8185: achatamento 0,12).
                    val app = (it.picked as? Picked.Planet)?.state?.planet
                        ?.let { PlanetAppearance.forPlanet(it) }
                    val pc = app?.base ?: planetColor
                    drawCircle(color = pc.copy(alpha = 0.07f * a), radius = 8.1f * zoomScale, center = Offset(x, y))
                    drawCircle(color = pc.copy(alpha = 0.13f * a), radius = 7f * zoomScale, center = Offset(x, y))
                    drawCircle(color = pc.copy(alpha = 0.20f * a), radius = 6.1f * zoomScale, center = Offset(x, y))
                    drawCircle(color = pc.copy(alpha = a), radius = 5f * zoomScale, center = Offset(x, y))
                    if (app?.rings != null) {
                        drawOval(
                            color = Color(0xFFD9C9A0).copy(alpha = 0.8f * a),
                            topLeft = Offset(x - 9.1f * zoomScale, y - 1.1f * zoomScale),
                            size = Size(18.2f * zoomScale, 2.2f * zoomScale),
                            style = Stroke(width = 1f),
                        )
                        drawOval(
                            color = Color(0xFFD9C9A0).copy(alpha = 0.5f * a),
                            topLeft = Offset(x - 7.65f * zoomScale, y - 0.92f * zoomScale),
                            size = Size(15.3f * zoomScale, 1.84f * zoomScale),
                            style = Stroke(width = 1f),
                        )
                    }
                    drawCircle(color = Color.White.copy(alpha = 0.4f * a), radius = 2f * zoomScale, center = Offset(x - 1.5f * zoomScale, y - 1.6f * zoomScale))
                }
                ChartKind.PLANET_MOON -> {
                    // A major moon at strong zoom: a big pale dot, same
                    // discrete style as the other markers (glow + core),
                    // no label — tapping it opens the moon's details. The
                    // dedicated moonScale (up to 14×) makes it read large
                    // around the planet at the deep end of the pinch,
                    // instead of the minimal dot the generic scale gave.
                    // Halo em dois anéis rentes (redesign 8153: 1,25 R e
                    // 1,55 R), como as luas da órbita.
                    drawCircle(color = moonColor.copy(alpha = 0.15f * a), radius = 1.4f * moonScale, center = Offset(x, y))
                    drawCircle(color = moonColor.copy(alpha = 0.35f * a), radius = 1.125f * moonScale, center = Offset(x, y))
                    drawCircle(color = moonColor.copy(alpha = a), radius = 0.9f * moonScale, center = Offset(x, y))
                }
                ChartKind.MOON -> {
                    // A Lua mostra a fase real — disco escuro com a
                    // parte iluminada voltada para o Sol — e nunca uma
                    // bola branca como as estrelas: sem anéis, sem brilho.
                    val ms = (it.picked as? Picked.Moon)?.state
                    val illum = (ms?.illumination ?: 0.5).toFloat().coerceIn(0f, 1f)
                    val mr = 14f * zoomScale
                    // Lado iluminado: para o Sol; sem o Sol na tela,
                    // crescente à esquerda no hemisfério sul.
                    val litDir = sunXY?.let { s ->
                        val dx = s.x - x
                        val dy = s.y - y
                        val len = sqrt(dx * dx + dy * dy)
                        if (len > 1f) Offset(dx / len, dy / len) else Offset(-1f, 0f)
                    } ?: Offset(if (ms?.waxing == true) -1f else 1f, 0f)
                    // Disco escuro (a parte não iluminada).
                    drawCircle(color = Color(0xFF4A4A4A).copy(alpha = a), radius = mr, center = Offset(x, y))
                    // Parte iluminada, recortada pelo disco.
                    moonPath.reset()
                    moonPath.addOval(Rect(Offset(x - mr, y - mr), Size(mr * 2f, mr * 2f)))
                    clipPath(moonPath) {
                        drawCircle(
                            color = moonColor.copy(alpha = a),
                            radius = mr,
                            center = Offset(x + litDir.x * 2f * mr * (1f - illum), y + litDir.y * 2f * mr * (1f - illum)),
                        )
                    }
                    // Borda fina para o disco se ler sobre o preto.
                    drawCircle(color = Color.White.copy(alpha = 0.3f * a), radius = mr, center = Offset(x, y), style = Stroke(width = 1f))
                }
                ChartKind.SUN -> {
                    // O Sol no mesmo desenho dos planetas: disco âmbar,
                    // anéis de brilho e brilho no canto. O brilho do Sol
                    // é maior que o dos planetas (redesign 8185: os
                    // anéis chegam a 2,43 R).
                    val sc = Color(0xFFF7C042)
                    drawCircle(color = sc.copy(alpha = 0.07f * a), radius = 26.7f * zoomScale, center = Offset(x, y))
                    drawCircle(color = sc.copy(alpha = 0.13f * a), radius = 22f * zoomScale, center = Offset(x, y))
                    drawCircle(color = sc.copy(alpha = 0.235f * a), radius = 17.3f * zoomScale, center = Offset(x, y))
                    drawCircle(color = sc.copy(alpha = a), radius = 11f * zoomScale, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.4f * a), radius = 4.4f * zoomScale, center = Offset(x - 3.3f * zoomScale, y - 3.5f * zoomScale))
                }
                ChartKind.SATELLITE -> {
                    // A small diamond with a bright centre.
                    val s = 5f * zoomScale
                    markerPath.reset()
                    markerPath.moveTo(x, y - s)
                    markerPath.lineTo(x + s, y)
                    markerPath.lineTo(x, y + s)
                    markerPath.lineTo(x - s, y)
                    markerPath.close()
                    drawPath(markerPath, markerBlue.copy(alpha = a), style = Stroke(width = 1.2f))
                    drawCircle(color = markerBlue.copy(alpha = a), radius = 1.5f * zoomScale, center = Offset(x, y))
                }
                ChartKind.COMET -> {
                    // Redesign (8184): núcleo branco com brilho, cauda
                    // larga e suave bege e uma linha fina azul ao lado —
                    // a cauda aponta para longe do Sol. A cauda é larga
                    // na cabeça e afunila até à ponta (antes alargava
                    // para fora); a cabeça leva 3 anéis cinzentos
                    // (1,67 / 2,4 / 3,5 R).
                    val tailDir = sunXY?.let { s ->
                        val dx = x - s.x
                        val dy = y - s.y
                        val len = sqrt(dx * dx + dy * dy)
                        if (len > 1f) Offset(dx / len, dy / len) else Offset(-0.7f, -0.7f)
                    } ?: Offset(-0.7f, -0.7f)
                    val tailLen = 60f * zoomScale
                    val endX = x + tailDir.x * tailLen
                    val endY = y + tailDir.y * tailLen
                    val px = -tailDir.y
                    val py = tailDir.x
                    val wide = 0.5f * zoomScale
                    markerPath.reset()
                    markerPath.moveTo(x + px * 2f * zoomScale, y + py * 2f * zoomScale)
                    markerPath.lineTo(x - px * 2f * zoomScale, y - py * 2f * zoomScale)
                    markerPath.lineTo(endX + px * wide, endY + py * wide)
                    markerPath.lineTo(endX - px * wide, endY - py * wide)
                    markerPath.close()
                    drawPath(markerPath, Color(0xFFB8A88A).copy(alpha = 0.5f * a))
                    drawLine(
                        color = Color(0xFF7AA8D8).copy(alpha = 0.8f * a),
                        start = Offset(x + px * 3f * zoomScale, y + py * 3f * zoomScale),
                        end = Offset(x + tailDir.x * tailLen * 1.15f + px * 3f * zoomScale, y + tailDir.y * tailLen * 1.15f + py * 3f * zoomScale),
                        strokeWidth = 1.5f,
                    )
                    drawCircle(color = Color.White.copy(alpha = 0.08f * a), radius = 14f * zoomScale, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.054f * a), radius = 9.6f * zoomScale, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.21f * a), radius = 6.7f * zoomScale, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = a), radius = 4f * zoomScale, center = Offset(x, y))
                }
                ChartKind.SHOWER -> {
                    // Radiant: small starburst.
                    for (angle in 0 until 8) {
                        val rad = angle * PI / 4.0
                        val dx = cos(rad).toFloat() * 7f * zoomScale
                        val dy = sin(rad).toFloat() * 7f * zoomScale
                        drawLine(
                            color = starColor.copy(alpha = 0.7f * a),
                            start = Offset(x - dx * 0.4f, y - dy * 0.4f),
                            end = Offset(x + dx, y + dy),
                            strokeWidth = 1f,
                        )
                    }
                }
                ChartKind.BLACK_HOLE -> {
                    // Coroa de eclipse (redesign 8168): disco preto,
                    // anel âmbar fino na borda e anéis que somem para
                    // fora (1,29 / 1,53 / 2,5 R). O anel é âmbar claro,
                    // não laranja vivo.
                    if (fullChart) {
                        val ring = Color(0xFFFABE5E)
                        drawCircle(color = ring.copy(alpha = 0.05f * a), radius = 12.5f * zoomScale, center = Offset(x, y))
                        drawCircle(color = ring.copy(alpha = 0.084f * a), radius = 7.65f * zoomScale, center = Offset(x, y))
                        drawCircle(color = ring.copy(alpha = 0.161f * a), radius = 6.45f * zoomScale, center = Offset(x, y))
                        drawCircle(color = Color.Black.copy(alpha = a), radius = 5f * zoomScale, center = Offset(x, y))
                        drawCircle(color = ring.copy(alpha = a), radius = 5f * zoomScale, center = Offset(x, y), style = Stroke(width = 1.5f))
                    } else {
                        drawCircle(color = Color(0xFFFABE5E).copy(alpha = 0.20f * a), radius = 11f * zoomScale, center = Offset(x, y))
                        drawCircle(color = Color.Black.copy(alpha = a), radius = 5f * zoomScale, center = Offset(x, y))
                    }
                }
                ChartKind.QUASAR -> {
                    // Jato vertical (redesign 8169): núcleo branco,
                    // anéis cinza-azuis (1,43 / 1,86 / 2,43 R) e um jato
                    // fino para cima e para baixo, com ~6,5 R de
                    // comprimento e a base estreita (0,9 px por unidade
                    // de zoom, não 2,2).
                    if (fullChart) {
                        val jet = Color(0xFF8AA8C8)
                        val core = 4f * zoomScale
                        drawCircle(color = jet.copy(alpha = 0.15f * a), radius = core * 2.43f, center = Offset(x, y))
                        drawCircle(color = jet.copy(alpha = 0.21f * a), radius = core * 1.86f, center = Offset(x, y))
                        drawCircle(color = jet.copy(alpha = 0.33f * a), radius = core * 1.43f, center = Offset(x, y))
                        val jetLen = 26f * zoomScale
                        val jetW = 0.9f * zoomScale
                        markerPath.reset()
                        markerPath.moveTo(x - jetW, y - core)
                        markerPath.lineTo(x + jetW, y - core)
                        markerPath.lineTo(x, y - jetLen)
                        markerPath.close()
                        drawPath(markerPath, jet.copy(alpha = 0.55f * a))
                        markerPath.reset()
                        markerPath.moveTo(x - jetW, y + core)
                        markerPath.lineTo(x + jetW, y + core)
                        markerPath.lineTo(x, y + jetLen)
                        markerPath.close()
                        drawPath(markerPath, jet.copy(alpha = 0.55f * a))
                        drawLine(color = jet.copy(alpha = 0.8f * a), start = Offset(x, y - core), end = Offset(x, y - jetLen), strokeWidth = 1f)
                        drawLine(color = jet.copy(alpha = 0.8f * a), start = Offset(x, y + core), end = Offset(x, y + jetLen), strokeWidth = 1f)
                        drawCircle(color = Color.White.copy(alpha = a), radius = core, center = Offset(x, y))
                    } else {
                        drawCircle(color = quasarBlue.copy(alpha = a), radius = 4f * zoomScale, center = Offset(x, y))
                        val s = 7f * zoomScale
                        drawLine(color = quasarBlue.copy(alpha = 0.7f * a), start = Offset(x - s, y), end = Offset(x + s, y), strokeWidth = 1f)
                        drawLine(color = quasarBlue.copy(alpha = 0.7f * a), start = Offset(x, y - s), end = Offset(x, y + s), strokeWidth = 1f)
                    }
                }
                ChartKind.CHICKEN -> {
                    // The hidden chicken, in thin lines like the rest.
                    drawChicken(x, y, zoomScale, starColor, a)
                }
                ChartKind.CONSTELLATION -> {
                    // Only the label is drawn (below); the anchor star is a
                    // normal star marker already.
                }
            }
        }
        // Labels: bright stars, Messier objects, planets, Moon, Sun,
        // satellites, comets, radiants, black holes, quasars, constellations.
        // The paints live in the composable scope (made once per theme),
        // not here per frame. De-collision is general, not only
        // constellation × star: labels are placed greedily by priority
        // (constellation names first — always drawn — then Sun/Moon/
        // planets, Messier/comets/satellites, stars by magnitude, the
        // Milky Way last), each in its measured text box, and a label
        // that would land on an accepted one is skipped — dense regions
        // used to pile names on each other.
        drawIntoCanvas { canvas ->
            // Na referência da carta limpa (8187) os rótulos ficam
            // ABAIXO do objeto, centrados, com uma folga de ~2,3 R
            // entre a borda do disco e o texto — nunca acima. A base
            // do texto fica a 3,3 R + 11 px abaixo do centro (os 11 px
            // são a altura do texto acima da base, como no retângulo
            // de colisão abaixo).
            // Carta limpa: sem os nomes das estrelas — só planetas,
            // Lua, Sol, constelações, Messier, cometas e o resto.
            // Os 12 rótulos da referência são os objetos visíveis
            // naquela vista, não uma lista fixa: noutra região do
            // céu os planetas e as constelações têm nome também.
            fun markerRadius(kind: ChartKind, mag: Double): Float = when (kind) {
                ChartKind.SUN -> 11f * zoomScale
                ChartKind.MOON -> 14f * zoomScale
                ChartKind.SHOWER -> 7f * zoomScale
                ChartKind.COMET, ChartKind.QUASAR -> 4f * zoomScale
                ChartKind.STAR, ChartKind.CONSTELLATION ->
                    (((5.5 - mag).coerceIn(0.5, 6.5).toFloat() * 0.9f).coerceAtLeast(1f)) * zoomScale * (if (fullChart) 2f else 1f)
                else -> 5f * zoomScale
            }
            placedLabelRects.clear()
            for (index in labelOrder) {
                val item = model.items[index]
                val label = item.label ?: continue
                val x = cx + item.nx * r
                val y = cy - item.ny * r + 3.3f * markerRadius(item.kind, item.mag) + 11f
                val paint = if (item.kind == ChartKind.CONSTELLATION) dimPaint else labelPaint
                val halfW = labelWidths.getOrPut(label) { paint.measureText(label) } / 2f + 2f
                val rect = Rect(x - halfW, y - 11f, x + halfW, y + 3f)
                if (placedLabelRects.any { it.overlaps(rect) }) continue
                placedLabelRects.add(rect)
                canvas.nativeCanvas.drawText(label, x, y, paint)
            }
            // The Milky Way band gets its own label, so the glow reads as
            // what it is instead of an unexplained blotch. Not on the
            // clean chart: no label for the band there. Drawn last
            // (lowest priority), as before.
            if (!fullChart) mwLabelPos?.let { p ->
                val x = cx + p.x * r
                val y = cy - p.y * r - bandWidthPx * 0.5f - 8f
                val halfW = labelWidths.getOrPut(mwLabel) { dimPaint.measureText(mwLabel) } / 2f + 2f
                val rect = Rect(x - halfW, y - 11f, x + halfW, y + 3f)
                if (placedLabelRects.none { it.overlaps(rect) }) {
                    placedLabelRects.add(rect)
                    canvas.nativeCanvas.drawText(mwLabel, x, y, dimPaint)
                }
            }
        }
    }
}

/** Shortest distance in px from a point to a polyline (screen coords). */
private fun distanceToPolylinePx(point: Offset, poly: List<Offset>, cx: Float, cy: Float, r: Float): Float {
    var best = Float.MAX_VALUE
    for (i in 0 until poly.size - 1) {
        val ax = cx + poly[i].x * r
        val ay = cy - poly[i].y * r
        val bx = cx + poly[i + 1].x * r
        val by = cy - poly[i + 1].y * r
        best = minOf(best, pointSegmentDistancePx(point.x, point.y, ax, ay, bx, by))
    }
    return best
}

private fun pointSegmentDistancePx(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax
    val dy = by - ay
    val len2 = dx * dx + dy * dy
    val t = if (len2 == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0f, 1f)
    val qx = ax + t * dx
    val qy = ay + t * dy
    return sqrt((px - qx) * (px - qx) + (py - qy) * (py - qy))
}

/** Convex hull (monotone chain) of a set of points, in order. */
private fun convexHull(points: List<Offset>): List<Offset> {
    val sorted = points.distinct().sortedWith(compareBy({ it.x }, { it.y }))
    if (sorted.size < 3) return sorted
    fun cross(o: Offset, a: Offset, b: Offset): Float =
        (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
    val lower = mutableListOf<Offset>()
    for (p in sorted) {
        while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0f) lower.removeAt(lower.size - 1)
        lower.add(p)
    }
    val upper = mutableListOf<Offset>()
    for (p in sorted.asReversed()) {
        while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0f) upper.removeAt(upper.size - 1)
        upper.add(p)
    }
    lower.removeAt(lower.size - 1)
    upper.removeAt(upper.size - 1)
    return lower + upper
}

/** Ray-casting point-in-polygon test. */
private fun pointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    var inside = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        if ((yi > point.y) != (yj > point.y) &&
            point.x < (xj - xi) * (point.y - yi) / (yj - yi) + xi
        ) {
            inside = !inside
        }
        j = i
    }
    return inside
}

// ---------------------------------------------------------------- detail views

/** Loose label + value, no containers. */
@Composable
private fun Field(label: String, value: String) {
    Column {
        Text(label, style = DetailStyle.labelStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = DetailStyle.infoStyle())
    }
}

/** A single self-describing line (the string already contains its label). */
@Composable
private fun FieldLine(text: String) {
    Text(text, style = DetailStyle.infoStyle())
}

/** Two data columns sitting close together (12 dp gap). */
@Composable
private fun TwoColumns(left: @Composable ColumnScope.() -> Unit, right: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { left() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { right() }
    }
}

internal fun formatDistanceLy(distanceLy: Double?): String =
    distanceLy?.let { String.format(Locale.getDefault(), "%,.0f", it) } ?: "–"

internal fun formatSolar(v: Double?): String = when {
    v == null -> "–"
    v < 10.0 -> "%.1f".format(v)
    else -> "%.0f".format(v)
}

// EE (2026-12-10): cardinal points localised — in pt-BR east is "L"
// and west is "O" (d_dir_e/d_dir_w), not the fixed English "E"/"W".
private fun formatLat(lat: Double): String = "%.1f° ${if (lat >= 0) L.s(R.string.d_dir_n) else L.s(R.string.d_dir_s)}".format(kotlin.math.abs(lat))
private fun formatLon(lon: Double): String = "%.1f° ${if (lon >= 0) L.s(R.string.d_dir_e) else L.s(R.string.d_dir_w)}".format(kotlin.math.abs(lon))

@Composable
private fun planetsText(starName: String): String {
    val planets = SkyChart.planetsOf(starName)
    return if (planets.isEmpty()) stringResource(R.string.a5chart_no_planets)
    else "${planets.size} — ${planets.joinToString(", ")}"
}

/**
 * The 8 Solar System planets in order, for the Sun's "Planetas" field.
 * Earth is not in [Planet] (which covers Mercury–Neptune), so it rides as
 * a null planet with its own name resource. This is a special case for the
 * Sun only — it never goes into [SkyChart.confirmedPlanets], which is the
 * NASA Exoplanet Archive's confirmed exoplanets (Pollux and Ain).
 */
private val SOLAR_PLANETS: List<Pair<Int, Planet?>> = listOf(
    Planet.MERCURY.nameRes to Planet.MERCURY,
    Planet.VENUS.nameRes to Planet.VENUS,
    R.string.a5search_earth to null,
    Planet.MARS.nameRes to Planet.MARS,
    Planet.JUPITER.nameRes to Planet.JUPITER,
    Planet.SATURN.nameRes to Planet.SATURN,
    Planet.URANUS.nameRes to Planet.URANUS,
    Planet.NEPTUNE.nameRes to Planet.NEPTUNE,
)

@Composable
private fun massText(massSolar: Double): String = if (massSolar >= 1e9) {
    stringResource(R.string.a5chart_mass_billion, "%.1f".format(massSolar / 1e9))
} else {
    stringResource(R.string.a5chart_mass_million, "%.1f".format(massSolar / 1e6))
}

/** Whether the object is visible now and where (altitude + compass direction). */
@Composable
private fun VisibilityField(altitude: Double, azimuth: Double) {
    val state = if (altitude > 0) stringResource(R.string.a5messier_visible_now) else stringResource(R.string.a5chart_below_horizon)
    Field(
        stringResource(R.string.a5chart_visibility),
        "$state · ${"%.0f°".format(altitude)} ${WeatherInfo.compass(azimuth)}",
    )
}

/** Best time in the next 12 h (10-minute scan for the highest altitude), same idea as SkyPointer's scan. */
@Composable
private fun BestTimeField(raDeg: Double, decDeg: Double, t: Long, lat: Double, lon: Double, fmt: Fmt) {
    // The scan is 73 sky positions; keyed on the minute tick it ran
    // on the main thread every minute the detail stayed open. It now
    // runs on Default, at most once per 10-minute bucket (the scan's
    // own step, so the answer moves by less than one step), and the
    // previous answer stays on screen while it recomputes.
    var best by remember(raDeg, decDeg, lat, lon) { mutableStateOf<Pair<Long, Double>?>(null) }
    LaunchedEffect(raDeg, decDeg, t / 600, lat, lon) {
        best = withContext(Dispatchers.Default) {
            var bestT = t
            var bestAlt = Astro.skyPosition(raDeg, decDeg, t, lat, lon).altitude
            var tt = t + 600
            while (tt <= t + 12 * 3600) {
                val alt = Astro.skyPosition(raDeg, decDeg, tt, lat, lon).altitude
                if (alt > bestAlt) {
                    bestAlt = alt
                    bestT = tt
                }
                tt += 600
            }
            bestT to bestAlt
        }
    }
    best?.let {
        Field(stringResource(R.string.a3ptr_best_time), "${fmt.time(it.first)} · ${"%.0f°".format(it.second)}")
    }
}

/**
 * "Ver no apontador" — standard filled Button (theme-driven colours: white
 * with black text in the theme), wrap-content width, 48 dp high, the
 * same height as the "Buscar" button. Liquid glass (13.8.2): with the
 * toggle on, glass fill + light edge; off, exactly the theme colours.
 */
@Composable
private fun PointerButton(target: SkyPointer.SkyTarget?, onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?) {
    if (target == null) return
    // Sem apontador (a RA abre os detalhes por cima da câmera e não
    // tem apontador), o botão não aparece em vez de não fazer nada.
    if (onOpenPointer == null) return
    Button(
        onClick = { onOpenPointer(target) },
        modifier = Modifier.height(48.dp).touchPhysics(),
        shape = RoundedCornerShape(50),
        border = glassBorderOr(null),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = glassOr(MaterialTheme.colorScheme.primary),
            // 13.8.113: com o Glass ligado o fundo vira vidro — o
            // texto acompanha a superfície nos dois temas.
            contentColor = glassContentColor(MaterialTheme.colorScheme.onPrimary),
        ),
    ) {
        Text(stringResource(R.string.a5chart_see_pointer))
    }
}

/**
 * "Ver órbita" (13.8.114, the user): the orbit-map button in a detail
 * sheet — same size as "Ver no apontador" (wrap-content width, 48 dp
 * high, easy to tap) instead of the old full-width bar. Same glass as
 * the other buttons: translucent fill + light edge in TRANSLUCENT
 * mode; in FROSTED mode the milky frost tint (see glassSurfaceColor —
 * the sheet sits below the chart canvas in the layout, never over it,
 * so there is no chart content directly behind the button to blur;
 * the frost there is the tint, same colour as the other frosted
 * surfaces). Off, exactly the tonal colours as before. Used by every
 * detail that opens an orbit map (planet, Earth, Sun) — not only
 * Neptune. In AR the button shows the same way (no orbit map there,
 * so the callers pass null and it does not appear).
 */
@Composable
private fun OrbitButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(48.dp).touchPhysics(),
        shape = RoundedCornerShape(50),
        border = glassBorderOr(null),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
            contentColor = glassContentColor(MaterialTheme.colorScheme.onSecondaryContainer),
        ),
    ) {
        Text(stringResource(R.string.a5orbit_view))
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
    }
}


@Composable
/**
 * The object details, shared by the sky chart and the AR view (which
 * opens the same details over the camera instead of on the chart).
 */
internal fun DetailView(
    pick: Picked,
    t: Long,
    date: LocalDate,
    lat: Double,
    lon: Double,
    zone: ZoneId,
    fmt: Fmt,
    // Null = sem apontador (a RA): o botão "Ver no apontador" não
    // aparece, em vez de aparecer e não fazer nada.
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)? = null,
    mwNight: Insights.MilkyWayNight?,
    mwNext: Pair<LocalDate, Astro.MilkyWay>?,
    onOpenMoon: () -> Unit = {},
    onOpenPlanetMoon: (MajorMoon, Planet) -> Unit = { _, _ -> },
    /** Open a literal moon's details (Amalthea — no string resource). */
    onOpenPlanetMoonLiteral: (Picked.PlanetMoonLiteral) -> Unit = {},
    /** Open a planet's details from the Sun's planet list; null is Earth. */
    onOpenPlanet: (Planet?) -> Unit = {},
    /** Open the orbit map of a planet from its detail.
     *  Null = sem mapa de órbita (a RA): o botão "Ver órbita" não
     *  aparece, em vez de aparecer e não fazer nada. */
    onOpenOrbitMap: ((Planet) -> Unit)? = null,
    /** Open the Sun's orbit map (Solar System) from its detail
     *  (13.8.113). Null = no button (the AR view has no orbit map). */
    onOpenSolarOrbit: (() -> Unit)? = null,
    /** Open Earth's orbit map (Moon + satellites) from its detail
     *  (13.8.113). Null = no button (the AR view has no orbit map). */
    onOpenEarthOrbit: (() -> Unit)? = null,
) {
    when (pick) {
        is Picked.Star -> StarDetail(pick, t, lat, lon, fmt, onOpenPointer)
        is Picked.Exoplanet -> ExoplanetDetail(pick, t, lat, lon, fmt, onOpenPointer)
        is Picked.Planet -> PlanetDetail(pick, fmt, onOpenPointer, onOpenPlanetMoon, onOpenPlanetMoonLiteral, onOpenOrbitMap)
        is Picked.Messier -> MessierDetail(pick, t, lat, lon, onOpenPointer)
        is Picked.Constellation -> ConstellationDetail(pick, onOpenPointer)
        is Picked.Moon -> MoonDetail(pick, fmt, onOpenPointer)
        is Picked.PlanetMoon -> PlanetMoonDetail(pick, fmt)
        is Picked.PlanetMoonLiteral -> PlanetMoonDetailLiteral(pick, fmt)
        is Picked.Sun -> SunDetail(pick, t, date, lat, lon, zone, fmt, onOpenPlanet, onOpenSolarOrbit)
        is Picked.Satellite -> SatelliteDetail(pick, t, lat, lon, fmt)
        is Picked.Comet -> CometDetail(pick, t, lat, lon, fmt, onOpenPointer)
        is Picked.Shower -> ShowerDetail(pick, fmt, onOpenPointer)
        is Picked.BlackHole -> BlackHoleDetail(pick, onOpenPointer)
        is Picked.Quasar -> QuasarDetail(pick, onOpenPointer)
        is Picked.MilkyWay -> MilkyWayDetail(pick, mwNight, mwNext, fmt, onOpenPointer)
        is Picked.Earth -> EarthDetail(onOpenMoon, onOpenEarthOrbit)
        is Picked.SmallBody -> SmallBodyDetail(pick, t, lat, lon, fmt, onOpenPointer)
        is Picked.Figure -> FigureDetail(pick)
        is Picked.Historic -> HistoricDetail(pick)
        is Picked.Chicken -> Unit // The chicken never opens a detail: it opens its dialog.
        is Picked.Ratomilton -> Unit // Search only: his own detail opens from the search screen, never here.
    }
}

/** A dwarf planet or asteroid as a faceted rock (redesign 8181–8183):
 * an irregular polygon with two flat facets and dark crater bowls,
 * each with a light rim on the top edge. Grey (8181) or tan (8182)
 * for asteroids — picked by the designation, so each body keeps its
 * own rock — and pale blue-grey (8183) for the icy dwarfs. */
@Composable
internal fun SmallBodyVisual(body: dev.aetheria.data.SmallBodies.SmallBody, size: Dp, modifier: Modifier = Modifier) {
    val isDwarf = body.kind == dev.aetheria.data.SmallBodies.Kind.DWARF
    val seed = body.designation.hashCode().toLong()
    // Colours measured on the references (quantised dominant tones).
    val (base, light, dark, rim) = when {
        isDwarf -> listOf(Color(0xFF9090A0), Color(0xFFD0D0E0), Color(0xFF606060), Color(0xFFE0E0F0))
        seed % 2L == 0L -> listOf(Color(0xFF404040), Color(0xFF606070), Color(0xFF202020), Color(0xFF96969B))
        else -> listOf(Color(0xFFA09080), Color(0xFFD0C0A0), Color(0xFF706050), Color(0xFFE8DCC0))
    }
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = minOf(this.size.width, this.size.height) * 0.46f
        val rnd = kotlin.random.Random(seed)
        // Irregular 9-vertex outline, seeded so the rock is stable.
        val n = 9
        val verts = (0 until n).map { i ->
            val ang = (i.toFloat() / n * 2f * PI + rnd.nextFloat() * 0.3f).toFloat()
            val rr = r * (0.82f + rnd.nextFloat() * 0.18f)
            Offset(cx + cos(ang) * rr, cy + sin(ang) * rr)
        }
        val centre = Offset(verts.map { it.x }.average().toFloat(), verts.map { it.y }.average().toFloat())
        fun poly(points: List<Offset>): Path = Path().apply {
            moveTo(points[0].x, points[0].y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
        drawPath(poly(verts), base)
        // Two flat facets: a light one across the top-left face and a
        // dark one down the right side.
        drawPath(poly(listOf(verts[6], verts[7], verts[8], centre)), light)
        drawPath(poly(listOf(verts[1], verts[2], centre)), dark)
        // Crater bowls: dark circles with a light arc on the top edge,
        // placed inside the rock (rejection-sampled by ray casting).
        fun inside(p: Offset): Boolean {
            var ok = false
            var j = n - 1
            for (i in 0 until n) {
                val a = verts[i]
                val b = verts[j]
                if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) ok = !ok
                j = i
            }
            return ok
        }
        repeat(11) {
            val cr = r * (0.05f + rnd.nextFloat() * 0.08f)
            var p = Offset(cx + (rnd.nextFloat() * 2f - 1f) * r * 0.7f, cy + (rnd.nextFloat() * 2f - 1f) * r * 0.7f)
            var tries = 0
            while (!inside(p) && tries < 12) {
                p = Offset(cx + (rnd.nextFloat() * 2f - 1f) * r * 0.7f, cy + (rnd.nextFloat() * 2f - 1f) * r * 0.7f)
                tries++
            }
            if (!inside(p)) return@repeat
            drawCircle(color = dark, radius = cr, center = p)
            drawArc(
                color = rim,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(p.x - cr, p.y - cr),
                size = Size(cr * 2f, cr * 2f),
                style = Stroke(width = 1.5f),
            )
        }
    }
}

/**
 * Earth: search only, never on the chart. The Earth has no geocentric
 * position, so there is no "visible now / rises at" line — instead it
 * says where the reader is. The Moon opens from here. The globe spins
 * with the same drag-to-rotate as the other planets, and shows real
 * continents (procedural landmasses at real lon/lat) instead of random
 * mottle, with clouds and polar caps on top.
 */
@Composable
private fun EarthDetail(onOpenMoon: () -> Unit, onOpenOrbit: (() -> Unit)? = null) {
    var yaw by remember { mutableFloatStateOf(30f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PlanetSphereVisual(
                app = PlanetAppearance.EARTH,
                seed = "Earth".hashCode().toLong(),
                size = DetailStyle.sphereSize,
                rotation = SphereRotation(yaw, pitch),
                onRotate = { dx, dy ->
                    yaw += dx * 0.5f
                    pitch = (pitch + dy * 0.5f).coerceIn(-90f, 90f)
                },
                moons = listOf(PlanetMoons.earthMoon),
                continents = true,
            )
        }
        Text(
            stringResource(R.string.a5chart_drag_to_rotate),
            style = DetailStyle.labelStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(L.s(R.string.a5search_earth), style = DetailStyle.nameStyle())
        Text(
            stringResource(R.string.a5search_you_are_here),
            style = DetailStyle.infoStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TwoColumns(
            left = {
                Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5search_rocky_planet))
                Field(stringResource(R.string.a5chart_diameter), "12 742 km")
                // EE (2026-12-10): massa com o separador decimal do idioma ("5,97 × 10²⁴ kg" em pt-BR).
                Field(stringResource(R.string.a5chart_mass), String.format(Locale.getDefault(), "%.2f × 10²⁴ kg", 5.97))
                Field(stringResource(R.string.a5chart_day), "24 h")
            },
            right = {
                // EE (2026-12-10): o ano em dias, com a unidade e o separador decimal do idioma ("365,25 dias" em pt-BR, não "365.25" sem unidade).
                Field(stringResource(R.string.a5chart_year), stringResource(R.string.a5chart_period_days, String.format(Locale.getDefault(), "%.2f", 365.25)))
                Field(stringResource(R.string.a5chart_temperature), "~15 °C")
                Field(stringResource(R.string.a5chart_distance_sun), "1 AU")
                Field(stringResource(R.string.a5chart_moons), "1 — ${L.s(R.string.a3ptr_moon)}")
            },
        )
        Button(onClick = onOpenMoon, modifier = Modifier.height(48.dp).touchPhysics()) {
            Text(stringResource(R.string.a5chart_see_moon))
        }
        // Orbit map (13.8.113): Earth's orbit — the Moon plus the
        // satellites around it. Only on the chart, not in AR.
        if (onOpenOrbit != null) {
            OrbitButton(onClick = onOpenOrbit)
        }
        // No pointer button: the Earth is where the pointer stands.
        ObjectPhoto(EARTH_ASSET_PHOTO)
    }
}

/** A dwarf planet or asteroid: type, distance, size, period, moons, magnitude, visibility. */
@Composable
private fun SmallBodyDetail(
    pick: Picked.SmallBody,
    t: Long,
    lat: Double,
    lon: Double,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val body = pick.body
    val st = pick.state
    val typeRes = if (body.kind == dev.aetheria.data.SmallBodies.Kind.DWARF) {
        R.string.a5search_dwarf_planet
    } else {
        R.string.a5search_asteroid
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SmallBodyVisual(body, DetailStyle.sphereSize)
        }
        Text(body.displayName(), style = DetailStyle.nameStyle())
        TwoColumns(
            left = {
                Field(stringResource(R.string.a5chart_type), stringResource(typeRes))
                Field(stringResource(R.string.a5chart_distance_sun), "%.2f AU".format(st.r))
                Field(stringResource(R.string.a5chart_diameter), String.format(Locale.getDefault(), "%,.0f km", body.diameterKm))
            },
            right = {
                // EE (2026-12-10): o período é em anos — o número
                // sozinho ("248") não dizia a unidade.
                Field(
                    stringResource(R.string.a5chart_orbital_period),
                    stringResource(
                        R.string.a5chart_period_years,
                        if (body.periodYr >= 100.0) "%.0f".format(body.periodYr) else "%.2f".format(body.periodYr),
                    ),
                )
                Field(
                    stringResource(R.string.a5chart_moons),
                    if (body.moons == 0) stringResource(R.string.a5chart_moons_none)
                    else "${body.moons}" + (body.moonNames?.let { " — $it" } ?: ""),
                )
                Field(stringResource(R.string.a5chart_magnitude), "%.1f".format(st.magnitude))
            },
        )
        Field(
            stringResource(R.string.a5chart_distance_earth),
            String.format(Locale.getDefault(), "%.2f AU", st.delta),
        )
        VisibilityField(st.altitude, st.azimuth)
        BestTimeField(st.ra, st.dec, t, lat, lon, fmt)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.DEEP_SKY,
                name = body.displayName(),
                altitude = st.altitude,
                azimuth = st.azimuth,
                magnitude = st.magnitude,
                detail = L.s(typeRes),
                raDeg = st.ra,
                decDeg = st.dec,
            ),
            onOpenPointer,
        )
        // Real photo at the end of the detail, only where a verified
        // good photo exists (photoAsset null otherwise — nothing shown).
        // The procedural visual at the top is not replaced.
        body.photoAsset?.let { ObjectPhoto(it) }
    }
}

/** A person of astronomy: figure, name, dates, biography, contributions. */
@Composable
private fun FigureDetail(pick: Picked.Figure) {
    val figure = pick.figure
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AstronomerVisual(figure, DetailStyle.sphereSize)
        }
        Text(figure.name, style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_type_astronomer))
        Text(figure.dates, style = DetailStyle.infoStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(figure.descriptionRes), style = DetailStyle.infoStyle())
        Text(stringResource(R.string.a5fig_biography), style = DetailStyle.labelStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(figure.bioRes), style = DetailStyle.infoStyle())
        Text(stringResource(R.string.a5fig_contributions), style = DetailStyle.labelStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(figure.contributionsRes), style = DetailStyle.infoStyle())
        // Real portrait at the end of the detail, only where a verified
        // good photo exists (photoAsset null otherwise -- nothing shown).
        // The procedural figure at the top is not replaced.
        figure.photoAsset?.let { ObjectPhoto(it) }
    }
}

/** A historic space object: illustration, name, years, history, technical data. */
@Composable
private fun HistoricDetail(pick: Picked.Historic) {
    val obj = pick.obj
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            HistoricVisual(obj, DetailStyle.sphereSize)
        }
        Text(obj.displayName(), style = DetailStyle.nameStyle())
        Text(obj.years, style = DetailStyle.infoStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(obj.descriptionRes), style = DetailStyle.infoStyle())
        Text(stringResource(R.string.a5hist_history), style = DetailStyle.labelStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(obj.historyRes), style = DetailStyle.infoStyle())
        TwoColumns(
            left = {
                Field(stringResource(R.string.a5chart_mass), obj.mass)
                Field(stringResource(R.string.a5chart_size), obj.dimensions)
            },
            right = {
                Field(stringResource(R.string.a5hist_duration), obj.displayDuration())
                Field(stringResource(R.string.a5hist_destination), obj.displayDestination())
            },
        )
        // Correção 8: a foto real fica no FIM da ficha, nunca no topo.
        obj.photoAsset?.let { ObjectPhoto(it) }
    }
}

@Composable
private fun StarDetail(
    pick: Picked.Star,
    t: Long,
    lat: Double,
    lon: Double,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val star = pick.star
    var yaw by remember(star) { mutableFloatStateOf(0f) }
    var pitch by remember(star) { mutableFloatStateOf(0f) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StarSphere(
                star = star,
                size = DetailStyle.sphereSize,
                rotation = SphereRotation(yaw, pitch),
                onRotate = { dx, dy ->
                    yaw += dx * 0.5f
                    pitch = (pitch + dy * 0.5f).coerceIn(-90f, 90f)
                },
            )
        }
        Text(
            stringResource(R.string.a5chart_drag_to_rotate),
            style = DetailStyle.labelStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(star.name, style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_type_star))
        TwoColumns(
            left = {
                Field(stringResource(R.string.a5chart_constellation), star.constellation)
                Field(stringResource(R.string.a5chart_magnitude), "%.1f".format(star.mag))
                FieldLine(stringResource(R.string.a5chart_distance, formatDistanceLy(star.distanceLy)))
                Field(stringResource(R.string.a5chart_spectral), star.spectralType ?: "–")
            },
            right = {
                Field(
                    stringResource(R.string.a5chart_temperature),
                    star.tempK?.let { String.format(Locale.getDefault(), "%,d K", it.roundToInt()) } ?: "–",
                )
                FieldLine(stringResource(R.string.a5chart_radius, formatSolar(star.radiusSolar)))
                FieldLine(stringResource(R.string.a5chart_luminosity, formatSolar(star.luminositySolar)))
                Field(stringResource(R.string.a5chart_planets), planetsText(star.name))
            },
        )
        VisibilityField(pick.altitude, pick.azimuth)
        BestTimeField(star.raDeg, star.decDeg, t, lat, lon, fmt)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.STAR,
                name = star.name,
                altitude = pick.altitude,
                azimuth = pick.azimuth,
                magnitude = star.mag,
                raDeg = star.raDeg,
                decDeg = star.decDeg,
            ),
            onOpenPointer,
        )
    }
}

@Composable
private fun ExoplanetDetail(
    pick: Picked.Exoplanet,
    t: Long,
    lat: Double,
    lon: Double,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val host = pick.host
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ExoplanetVisual(DetailStyle.sphereSize)
        }
        Text(pick.planetName, style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5search_exoplanet))
        TwoColumns(
            left = {
                Field(stringResource(R.string.a5search_host_star), host.name)
                Field(stringResource(R.string.a5chart_constellation), host.constellation)
                FieldLine(stringResource(R.string.a5chart_distance, formatDistanceLy(host.distanceLy)))
            },
            right = {
                Field(stringResource(R.string.a5chart_magnitude), "%.1f".format(host.mag))
                Field(stringResource(R.string.a5chart_spectral), host.spectralType ?: "–")
            },
        )
        VisibilityField(pick.altitude, pick.azimuth)
        BestTimeField(host.raDeg, host.decDeg, t, lat, lon, fmt)
        // The pointer aims at the host star's position — the planet
        // orbits it, and the chart has no separate marker for it.
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.STAR,
                name = pick.planetName,
                altitude = pick.altitude,
                azimuth = pick.azimuth,
                magnitude = host.mag,
                raDeg = host.raDeg,
                decDeg = host.decDeg,
            ),
            onOpenPointer,
        )
    }
}

@Composable
private fun PlanetDetail(
    pick: Picked.Planet,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
    onOpenPlanetMoon: (MajorMoon, Planet) -> Unit,
    onOpenPlanetMoonLiteral: (Picked.PlanetMoonLiteral) -> Unit = {},
    onOpenOrbitMap: ((Planet) -> Unit)? = null,
) {
    val st = pick.state
    var yaw by remember(st.planet) { mutableFloatStateOf(0f) }
    var pitch by remember(st.planet) { mutableFloatStateOf(0f) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PlanetSphere(
                planet = st.planet,
                size = DetailStyle.sphereSize,
                rotation = SphereRotation(yaw, pitch),
                onRotate = { dx, dy ->
                    yaw += dx * 0.5f
                    pitch = (pitch + dy * 0.5f).coerceIn(-90f, 90f)
                },
                showMoons = true,
            )
        }
        Text(
            stringResource(R.string.a5chart_drag_to_rotate),
            style = DetailStyle.labelStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(L.s(st.planet.nameRes), style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_type_planet))
        Field(stringResource(R.string.a5chart_magnitude), "%.1f".format(st.magnitude))
        Field(
            stringResource(R.string.a5chart_moons),
            if (st.planet.moons == 0) stringResource(R.string.a5chart_moons_none) else "${st.planet.moons}",
        )
        // Major moons as tappable rows (name + diameter): Mercury and
        // Venus have none, so nothing is added for them. The Earth's Moon
        // never appears here — Earth has its own detail (EarthDetail).
        val moons = PlanetMoons.forPlanet(st.planet)
        if (moons.isNotEmpty()) {
            Text(
                stringResource(R.string.a5chart_main_moons),
                style = DetailStyle.labelStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (moon in moons) {
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenPlanetMoon(moon, st.planet) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(L.s(moon.nameRes), style = DetailStyle.infoStyle(), modifier = Modifier.weight(1f))
                        Text(
                            fmt.km(moon.diameterKm),
                            style = DetailStyle.infoStyle(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // Amalthea: the fifth major Jovian moon — appended after
                // the Galileans, same tappable row, same detail.
                if (st.planet == Planet.JUPITER) {
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            onOpenPlanetMoonLiteral(
                                Picked.PlanetMoonLiteral(
                                    AMALTHEA_NAME, AMALTHEA_NOTE, AMALTHEA_DIAMETER_KM,
                                    AMALTHEA_ORBIT_KM, AMALTHEA_PERIOD_DAYS, st.planet,
                                ),
                            )
                        }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(AMALTHEA_NAME, style = DetailStyle.infoStyle(), modifier = Modifier.weight(1f))
                        Text(
                            fmt.km(AMALTHEA_DIAMETER_KM),
                            style = DetailStyle.infoStyle(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            // Mapa de órbita (13.8.1): a carta do céu mostra as luas
            // coladas no planeta, e o zoom não as afasta — aqui a tela
            // passa a ser o mapa de órbita do planeta, com as luas nas
            // distâncias próximas das reais, em escala logarítmica.
            // Só na carta: na RA não há mapa de órbita (o botão não
            // aparece, em vez de aparecer e não fazer nada).
            if (onOpenOrbitMap != null) {
                OrbitButton(onClick = { onOpenOrbitMap(st.planet) })
            }
        }
        Field(
            stringResource(R.string.a5chart_rise_set),
            // Um dos lados pode faltar (o planeta nasce à noite e só se
            // põe no dia seguinte, ou vice-versa): o lado em falta é
            // "–", não a hora da época 1970 que fmt.time(0) devolvia.
            if (st.rise == 0L && st.set == 0L) stringResource(R.string.dt_planet_no_rise_set)
            else stringResource(
                R.string.dt_planet_rise_set,
                st.rise.takeIf { it != 0L }?.let { fmt.time(it) } ?: "–",
                st.set.takeIf { it != 0L }?.let { fmt.time(it) } ?: "–",
            ),
        )
        VisibilityField(st.altitude, st.azimuth)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.PLANET,
                name = L.s(st.planet.nameRes),
                altitude = st.altitude,
                azimuth = st.azimuth,
                magnitude = st.magnitude,
                rise = st.rise,
                set = st.set,
                planet = st.planet,
            ),
            onOpenPointer,
        )
        ObjectPhoto(planetAssetPath(st.planet))
    }
}

@Composable
private fun MessierDetail(
    pick: Picked.Messier,
    t: Long,
    lat: Double,
    lon: Double,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val obj = pick.obj
    val cat = pick.cat
    var yaw by remember(obj.designation) { mutableFloatStateOf(0f) }
    var pitch by remember(obj.designation) { mutableFloatStateOf(0f) }
    val credits = rememberPhotoCredits()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (obj.kind == DeepSky.Kind.CLUSTER) {
            // No photo for clusters: a procedural 3D ball of stars, dense
            // in the centre and sparse at the edge — the same drag-to-rotate
            // as the star spheres.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ClusterSphere(
                    seed = obj.designation.hashCode().toLong(),
                    size = DetailStyle.sphereSize,
                    rotation = SphereRotation(yaw, pitch),
                    onRotate = { dx, dy ->
                        yaw += dx * 0.5f
                        pitch = (pitch + dy * 0.5f).coerceIn(-90f, 90f)
                    },
                )
            }
            Text(
                stringResource(R.string.a5chart_drag_to_rotate),
                style = DetailStyle.labelStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        // Text block shared by both layouts below.
        val textContent: @Composable () -> Unit = {
            Text(
                obj.nameRes?.let { "${obj.designation} — ${L.s(it)}" } ?: cat?.displayName ?: obj.designation,
                style = DetailStyle.nameStyle(),
            )
            Field(stringResource(R.string.a5chart_type), L.s(DeepSky.kindLabel(obj.kind)))
            if (obj.kind == DeepSky.Kind.GALAXY) {
                Field(
                    stringResource(R.string.a5chart_galaxy_type),
                    L.s(MessierCatalog.galaxyTypeLabel(cat?.galaxyType ?: MessierCatalog.GalaxyType.UNKNOWN)),
                )
            }
            Field(stringResource(R.string.a5chart_constellation), cat?.constellation ?: "–")
            Field(stringResource(R.string.a5chart_magnitude), "%.1f".format(obj.magnitude))
            cat?.let {
                Field(stringResource(R.string.a5chart_size), "${"%.0f".format(it.sizeArcmin)}′")
                Field(
                    stringResource(R.string.a5chart_best_month),
                    // A catalogue month outside 1..12 would crash the
                    // detail (DateTimeException); clamp it instead.
                    Month.of(it.bestMonth.coerceIn(1, 12)).getDisplayName(JavaTextStyle.FULL, Locale.getDefault()),
                )
            }
            VisibilityField(pick.altitude, pick.azimuth)
            PointerButton(messierTarget(obj, cat, t, lat, lon), onOpenPointer)
        }
        // Galaxies and nebulas have no 3D visual on top (only clusters
        // get the ClusterSphere), so the real photo goes BESIDE the text
        // with rounded corners (13.8.2, the user) instead of at the end.
        // With a 3D visual on top the photo stays at the end — see Carpo.
        val showSidePhoto = obj.kind == DeepSky.Kind.NEBULA || obj.kind == DeepSky.Kind.GALAXY
        val photo = if (showSidePhoto) rememberAssetPhoto(messierAssetPath(obj.designation)) else null
        if (showSidePhoto && photo is PhotoState.Ok) {
            // Tocar na foto expande-a para o tamanho do card (13.8.113,
            // the user): ao lado do texto fica pequena (140 dp); expandida,
            // a foto vai para o topo do card e o texto passa para baixo
            // (13.8.113 fix3) — mais alta (2:3), nos dois sentidos com
            // troca direta, sem mola.
            var sideExpanded by remember(obj.designation) { mutableStateOf(false) }
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sideExpanded) {
                    // Foto expandida NO TOPO (13.8.113 fix3, the user): a
                    // foto em cima, o texto em baixo — antes era ao
                    // contrário e a foto ficava em baixo.
                    androidx.compose.foundation.Image(
                        bitmap = photo.bitmap,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                                                        .clickable { sideExpanded = false },
                        contentScale = ContentScale.Crop,
                    )
                    // Crédito ABAIXO da foto, nos limites dela (13.8.113,
                    // the user): inset de 16 dp de cada lado — o raio do canto
                    // da foto — para o texto ocupar só a borda de baixo.
                    // Sem crédito conhecido (manifesto ilegível) a linha
                    // some, em vez de mostrar uma fonte inventada.
                    val messierCredit = messierPhotoCredit(obj.designation, credits)
                    if (messierCredit.isNotEmpty()) {
                        Text(
                            stringResource(R.string.a5chart_photo_credit, messierCredit),
                            style = DetailStyle.photoCreditStyle(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        )
                    }
                    textContent()
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { textContent() }
                        Column(Modifier.width(140.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.foundation.Image(
                                bitmap = photo.bitmap,
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                                                        .clickable { sideExpanded = true },
                                contentScale = ContentScale.Crop,
                            )
                            // Crédito ABAIXO da foto, nos limites dela
                            // (13.8.113, the user): a coluna tem a largura
                            // da foto (140 dp) e o texto leva o inset de
                            // 16 dp de cada lado — o raio do canto da
                            // foto — para ocupar só a borda de baixo.
                            // Fonte menor (9 sp) e centrada.
                            // Sem crédito conhecido a linha some, em vez
                            // de mostrar uma fonte inventada.
                            val messierCredit = messierPhotoCredit(obj.designation, credits)
                            if (messierCredit.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.a5chart_photo_credit, messierCredit),
                                    style = DetailStyle.photoCreditStyle(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            textContent()
            // No photo (yet): the unavailable note at the end, as before.
            if (showSidePhoto && photo is PhotoState.Unavailable) {
                Note(stringResource(R.string.a5chart_photo_unavailable))
            }
        }
        // M87 only: the real EHT photo of the black hole shadow
        // (M87*), after the galaxy photo above — same object, two
        // real photos, both at the end of the detail.
        if (obj.designation == "M87") ObjectPhoto(M87_ASSET_PHOTO)
        // Clusters have the procedural ClusterSphere on top, so the real
        // photo goes at the END of the detail (13.8.112, like Carpo),
        // not beside the text. Nothing shows until the asset exists.
        if (obj.kind == DeepSky.Kind.CLUSTER) ObjectPhoto(messierAssetPath(obj.designation))
    }
}

/** Pointer target for a Messier object, exactly as SkyPointer.snapshot() builds it. */
private fun messierTarget(
    obj: DeepSky.MessierObject,
    cat: MessierCatalog.MessierObject?,
    epochSec: Long,
    lat: Double,
    lon: Double,
): SkyPointer.SkyTarget {
    if (cat != null) return MessierCatalog.targetFor(cat, epochSec, lat, lon)
    val p = Astro.skyPosition(obj.raDeg, obj.decDeg, epochSec, lat, lon)
    return SkyPointer.SkyTarget(
        kind = SkyPointer.Kind.DEEP_SKY,
        name = obj.designation,
        altitude = p.altitude,
        azimuth = p.azimuth,
        magnitude = obj.magnitude,
        detail = L.s(DeepSky.kindLabel(obj.kind)),
        raDeg = obj.raDeg,
        decDeg = obj.decDeg,
        deepSkyKind = obj.kind,
        equipment = obj.equipment,
    )
}

/**
 * The exact [Picked] for a catalogue object: the DeepSky entry when the
 * object is one of the 24 pointer targets (keeps its translated name),
 * else a DeepSky entry built from the catalogue row.
 */
internal fun messierPicked(cat: MessierCatalog.MessierObject, altitude: Double, azimuth: Double): Picked.Messier {
    val deep = DeepSky.messier.firstOrNull { it.designation == cat.designation }
        ?: DeepSky.MessierObject(cat.designation, null, cat.kind, cat.raDeg, cat.decDeg, cat.magnitude, cat.equipment)
    return Picked.Messier(deep, cat, altitude, azimuth)
}

@Composable
private fun ConstellationDetail(
    pick: Picked.Constellation,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val c = pick.constellation
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ConstellationFigureVisual(c, DetailStyle.sphereSize)
        }
        Text(L.s(c.nameRes), style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_constellation))
        Text(stringResource(R.string.a3ds_brightest_star, c.anchorStar), style = DetailStyle.infoStyle())
        Field(stringResource(R.string.a5chart_figure_stars), "${pick.figureStars}")
        VisibilityField(pick.altitude, pick.azimuth)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.CONSTELLATION,
                name = L.s(c.nameRes),
                altitude = pick.altitude,
                azimuth = pick.azimuth,
                detail = c.anchorStar,
                raDeg = c.raDeg,
                decDeg = c.decDeg,
                deepSkyKind = DeepSky.Kind.CONSTELLATION,
                equipment = DeepSky.Equipment.NAKED_EYE,
            ),
            onOpenPointer,
        )
    }
}

@Composable
private fun MoonDetail(
    pick: Picked.Moon,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val moon = pick.state
    var yaw by remember { mutableFloatStateOf(0f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            MoonSphere(
                size = DetailStyle.sphereSize,
                rotation = SphereRotation(yaw, pitch),
                onRotate = { dx, dy ->
                    yaw += dx * 0.5f
                    pitch = (pitch + dy * 0.5f).coerceIn(-90f, 90f)
                },
            )
        }
        Text(
            stringResource(R.string.a5chart_drag_to_rotate),
            style = DetailStyle.labelStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(L.s(R.string.a3ptr_moon), style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_type_moon))
        Field(stringResource(R.string.a5chart_phase), moon.name)
        Field(stringResource(R.string.w_tile_moon_illuminated), pctOf(moon.illumination))
        Field(stringResource(R.string.dt_moonrise), if (pick.day.rise != 0L) fmt.time(pick.day.rise) else if (pick.day.alwaysUp) stringResource(R.string.dt_up_all_day) else "–")
        Field(stringResource(R.string.dt_moonset), if (pick.day.set != 0L) fmt.time(pick.day.set) else if (pick.day.alwaysDown) stringResource(R.string.dt_down_all_day) else "–")
        Field(stringResource(R.string.dt_distance), fmt.km(moon.distanceKm))
        VisibilityField(moon.altitude, moon.azimuth)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.MOON,
                name = L.s(R.string.a3ptr_moon),
                altitude = moon.altitude,
                azimuth = moon.azimuth,
                detail = moon.name,
            ),
            onOpenPointer,
        )
        ObjectPhoto(MOON_ASSET_PHOTO)
    }
}

/**
 * A major moon of a planet: name, parent planet, diameter, distance to
 * the planet, orbital period and a short note. The Earth's Moon never
 * comes here — it opens the existing Moon detail (Picked.Moon). No pointer
 * button and no visibility: the moon's sky position is illustrative, not
 * the real orbital phase, so it cannot be pointed at.
 */
@Composable
private fun PlanetMoonDetail(
    pick: Picked.PlanetMoon,
    fmt: Fmt,
) {
    PlanetMoonDetailContent(
        name = L.s(pick.moon.nameRes),
        planet = pick.planet,
        diameterKm = pick.moon.diameterKm,
        orbitKm = pick.moon.orbitKm,
        periodDays = pick.moon.periodDays,
        retrograde = pick.moon.retrograde,
        note = stringResource(pick.moon.noteRes),
        seed = L.s(pick.moon.nameRes).hashCode().toLong(),
        photoPath = planetMoonAssetPath(pick.moon),
        fmt = fmt,
    )
}

/** The same detail for a literal moon (Amalthea — no string resource; the photo comes from the name lookup, null when the moon has none). */
@Composable
private fun PlanetMoonDetailLiteral(
    pick: Picked.PlanetMoonLiteral,
    fmt: Fmt,
) {
    PlanetMoonDetailContent(
        name = pick.name,
        planet = pick.planet,
        diameterKm = pick.diameterKm,
        orbitKm = pick.orbitKm,
        periodDays = pick.periodDays,
        retrograde = pick.retrograde,
        note = pick.note,
        seed = pick.name.hashCode().toLong(),
        photoPath = planetMoonLiteralAssetPath(pick.name),
        fmt = fmt,
    )
}

@Composable
private fun PlanetMoonDetailContent(
    name: String,
    planet: Planet,
    diameterKm: Double,
    orbitKm: Double,
    periodDays: Double,
    retrograde: Boolean,
    note: String,
    seed: Long,
    photoPath: String?,
    fmt: Fmt,
) {
    var yaw by remember(name) { mutableFloatStateOf(0f) }
    var pitch by remember(name) { mutableFloatStateOf(0f) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PlanetSphereVisual(
                app = PlanetAppearance.Appearance(
                    base = Color(0xFFB8B8B8),
                    mottle = listOf(Color(0xFF8A8A8A), Color(0xFFD0D0D0), Color(0xFF9A9A9A)),
                ),
                seed = seed,
                size = DetailStyle.sphereSize,
                rotation = SphereRotation(yaw, pitch),
                onRotate = { dx, dy ->
                    yaw += dx * 0.5f
                    pitch = (pitch + dy * 0.5f).coerceIn(-90f, 90f)
                },
            )
        }
        Text(
            stringResource(R.string.a5chart_drag_to_rotate),
            style = DetailStyle.labelStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(name, style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_type_moon))
        Field(stringResource(R.string.a5chart_parent_planet), L.s(planet.nameRes))
        // Unknown values (0.0 in the data) read as "–", never "0 km".
        Field(stringResource(R.string.a5chart_diameter), if (diameterKm > 0) fmt.km(diameterKm) else "–")
        Field(stringResource(R.string.a5chart_distance_planet), fmt.km(orbitKm))
        Field(
            stringResource(R.string.a5chart_orbital_period),
            (if (periodDays > 0) stringResource(R.string.a5chart_period_days, formatPeriodDays(periodDays)) else "–") +
                if (retrograde) " · ${stringResource(R.string.a5chart_retrograde)}" else "",
        )
        Text(
            note,
            style = DetailStyle.infoStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        photoPath?.let { ObjectPhoto(it) }
    }
}

/** Orbital period in days: two decimals under 10 days, one above (Nereid: 360.1). */
private fun formatPeriodDays(days: Double): String =
    String.format(Locale.getDefault(), if (days < 10.0) "%.2f" else "%.1f", days)

@Composable
private fun SunDetail(
    pick: Picked.Sun,
    t: Long,
    date: LocalDate,
    lat: Double,
    lon: Double,
    zone: ZoneId? = null,
    fmt: Fmt,
    onOpenPlanet: (Planet?) -> Unit,
    onOpenOrbitMap: (() -> Unit)? = null,
) {
    var yaw by remember { mutableFloatStateOf(0f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    // The SDO frame is live (NASA refreshes it every 15 min): the
    // bucket re-triggers the load on that rhythm — [rememberPhoto] only
    // re-fetches once the cached copy is past its TTL, so a slow
    // network never spams requests.
    val sdo = rememberPhoto(SDO_URL, expiryBucket = t / (SDO_PHOTO_TTL_MS / 1000))
    val sunDay = remember(date, lat, lon, zone) { Astro.sunDay(date, lat, lon, zone) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SunSphere(
                size = DetailStyle.sphereSize,
                rotation = SphereRotation(yaw, pitch),
                onRotate = { dx, dy ->
                    yaw += dx * 0.5f
                    pitch = (pitch + dy * 0.5f).coerceIn(-90f, 90f)
                },
                sdoBitmap = (sdo as? PhotoState.Ok)?.bitmap,
            )
        }
        Text(
            stringResource(R.string.a5chart_drag_to_rotate),
            style = DetailStyle.labelStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(stringResource(R.string.a5chart_sun), style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_type_star))
        // Apparent magnitude −26.7 and temperature 5,772 K are standard values.
        // EE (2026-12-10): magnitude com o separador decimal do idioma ("−26,7" em pt-BR) — as outras fichas já formatam com o idioma local.
        Field(stringResource(R.string.a5chart_magnitude), "−" + String.format(Locale.getDefault(), "%.1f", 26.7))
        Field(stringResource(R.string.dt_distance), "1 AU")
        Field(
            stringResource(R.string.a5chart_temperature),
            String.format(Locale.getDefault(), "%,d K", 5772),
        )
        // Planets: the Sun has all 8 Solar System planets, in the same
        // "N — names" format as the other stars' field — each name
        // tappable to open that planet's details (Earth opens its own
        // detail; the null planet in SOLAR_PLANETS is Earth).
        Column {
            Text(
                stringResource(R.string.a5chart_planets),
                style = DetailStyle.labelStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow {
                Text("${SOLAR_PLANETS.size} — ", style = DetailStyle.infoStyle())
                SOLAR_PLANETS.forEachIndexed { i, (nameRes, planet) ->
                    Text(
                        text = L.s(nameRes),
                        style = DetailStyle.infoStyle(),
                        modifier = Modifier.clickable { onOpenPlanet(planet) },
                    )
                    if (i < SOLAR_PLANETS.lastIndex) Text(", ", style = DetailStyle.infoStyle())
                }
            }
        }
        // Orbit map of the Sun (13.8.113): the Solar System map — the
        // planets on their orbits around the Sun, including Earth. Only
        // on the chart, not in AR (no orbit map there).
        if (onOpenOrbitMap != null) {
            OrbitButton(onClick = onOpenOrbitMap)
        }
        Field(
            stringResource(R.string.a5chart_rise_set),
            // No dia/noite polar o nascer e o pôr são ambos 0: mostrar o
            // motivo em vez de formatar o 0 como uma hora da época 1970.
            when {
                sunDay.polarDay -> stringResource(R.string.dt_midnight_sun)
                sunDay.polarNight -> stringResource(R.string.dt_polar_night)
                else -> stringResource(R.string.dt_planet_rise_set, fmt.time(sunDay.sunrise), fmt.time(sunDay.sunset))
            },
        )
        VisibilityField(pick.altitude, pick.azimuth)
        // No pointer button for the Sun: there is no SUN kind, and a
        // DEEP_SKY target would mislabel it.
        // Real photo at the END of the detail (correction 8): the
        // bundled SDO snapshot — the sphere above already uses the same
        // image live, but only when online; this one works offline.
        ObjectPhoto(SUN_ASSET_PHOTO)
    }
}

@Composable
private fun SatelliteDetail(
    pick: Picked.Satellite,
    t: Long,
    lat: Double,
    lon: Double,
    fmt: Fmt,
) {
    val context = LocalContext.current
    // Passes are reloaded at most every 15 min (the 48 h window barely
    // changes within that, and the load parses TLEs + runs SGP4); the
    // "next pass" shown is still picked from the current time below.
    val passBucket = t / 900
    val passes by produceState<Satellites.Result?>(initialValue = null, lat, lon, passBucket) {
        value = Satellites.loadPasses(context, lat, lon, t)
    }
    // The peak must still be ahead: the passes are loaded at most
    // every 15 min, so the first pass in the list may already be over
    // by the time this detail reads it.
    val nextPass = passes?.passes?.firstOrNull { it.satellite == pick.tracked && it.maxTime >= t }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SatelliteVisual(tracked = pick.tracked, size = DetailStyle.sphereSize)
        }
        Text(pick.tracked.displayName, style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5search_satellite))
        val fix = pick.fix
        Field(stringResource(R.string.a5issmap_latitude), fix?.let { formatLat(it.lat) } ?: "–")
        Field(stringResource(R.string.a5issmap_longitude), fix?.let { formatLon(it.lon) } ?: "–")
        Field(stringResource(R.string.a5issmap_altitude), fix?.let { fmt.km(it.altitudeKm) } ?: "–")
        Field(
            stringResource(R.string.a5chart_next_pass),
            when {
                passes == null -> stringResource(R.string.a3feat_sat_loading)
                nextPass != null -> "${fmt.time(nextPass.maxTime)} · " +
                    stringResource(
                        R.string.a3feat_sat_pass,
                        nextPass.maxElevation.roundToInt(),
                        WeatherInfo.compass(nextPass.maxAzimuth),
                        nextPass.durationMin.roundToInt(),
                    )
                else -> "–"
            },
        )
        // EF (2026-12-10): the passes here come from the same TLE as the
        // ISS map and the satellites section, so they get the same
        // per-satellite warning — a stale TLE's time may be off (only
        // when a time is on screen to distrust), and no TLE at all means
        // there is no pass to show, not just "–".
        if (passes?.isOffline(pick.tracked) == true) {
            Gap()
            Note(stringResource(R.string.a3feat_sat_offline_note))
        } else if (passes?.isStale(pick.tracked) == true && nextPass != null) {
            Gap()
            Note(stringResource(R.string.a3feat_sat_stale))
        }
        // EF (2026-12-10): no fix means no live direction — the search
        // and the Earth orbit map open this detail with alt/az 0.0 when
        // the TLE has not loaded yet, and "Abaixo do horizonte · 0° N"
        // would invent a position. The lat/lon/altitude fields above
        // already show "–" in that case.
        if (fix != null) VisibilityField(pick.altitude, pick.azimuth)
        // No pointer button: a fixed RA/Dec target would go stale within minutes.
        // Real photo at the end of the detail (the procedural satellite
        // visual stays on top): ISS, Tiangong and Hubble all have one.
        ObjectPhoto(satelliteAssetPath(pick.tracked))
    }
}

/** Direction of the Sun as seen from the comet, in the visual's 2D frame (east = 0°, north = 90°). */
internal fun tailAngleRad(cometRa: Double, cometDec: Double, sunRa: Double, sunDec: Double): Float {
    val c = vecFromRaDec(cometRa, cometDec)
    val s = vecFromRaDec(sunRa, sunDec)
    val p = (s - c * s.dot(c)).norm()
    val north = (Vec3(0.0, 0.0, 1.0) - c * c.z).norm()
    val east = north.cross(c).norm()
    return atan2(p.dot(north), p.dot(east)).toFloat()
}

@Composable
private fun CometDetail(
    pick: Picked.Comet,
    t: Long,
    lat: Double,
    lon: Double,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val state = pick.state
    val (sunRa, sunDec) = Astro.sunRaDec(t)
    val tailAngle = remember(state.ra, state.dec, sunRa, sunDec) {
        tailAngleRad(state.ra, state.dec, sunRa, sunDec)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CometVisual(sunAngleRad = tailAngle, size = DetailStyle.sphereSize, detailed = true)
        }
        Text("${state.comet.designation} ${state.comet.name}", style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5search_comet))
        Field(stringResource(R.string.a5chart_magnitude), "%.1f".format(state.magnitude))
        Field(
            stringResource(R.string.a3ptr_best_time),
            "${fmt.time(pick.best.time)} · ${"%.0f°".format(pick.best.altitude)}",
        )
        VisibilityField(state.altitude, state.azimuth)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.DEEP_SKY,
                name = "${state.comet.designation} ${state.comet.name}",
                altitude = state.altitude,
                azimuth = state.azimuth,
                magnitude = state.magnitude,
                detail = L.s(R.string.a5search_comet),
                raDeg = state.ra,
                decDeg = state.dec,
            ),
            onOpenPointer,
        )
        // Real photo under the details, only where a verified good photo
        // exists (photoAsset null otherwise -- nothing shown). The
        // procedural comet visual at the top is not replaced.
        state.comet.photoAsset?.let { ObjectPhoto(it) }
    }
}

@Composable
private fun ShowerDetail(
    pick: Picked.Shower,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val shower = pick.shower
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ShowerVisual(size = DetailStyle.sphereSize)
        }
        Text(L.s(shower.nameRes), style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5search_shower))
        FieldLine(
            shower.zhr?.let { stringResource(R.string.dt_meteor_zhr, it) }
                ?: stringResource(R.string.dt_meteor_zhr_var),
        )
        Field(stringResource(R.string.a5chart_peak), fmt.shortDate(pick.peakDate))
        Field(
            stringResource(R.string.a5chart_radiant),
            "RA ${"%.1f°".format(shower.radiantRaDeg)} · Dec ${"%+.1f°".format(shower.radiantDecDeg)}",
        )
        VisibilityField(pick.altitude, pick.azimuth)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.DEEP_SKY,
                name = L.s(shower.nameRes),
                altitude = pick.altitude,
                azimuth = pick.azimuth,
                detail = L.s(R.string.a5search_shower),
                raDeg = shower.radiantRaDeg,
                decDeg = shower.radiantDecDeg,
            ),
            onOpenPointer,
        )
    }
}

@Composable
private fun BlackHoleDetail(
    pick: Picked.BlackHole,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val bh = pick.bh
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BlackHoleVisual(size = DetailStyle.sphereSize)
        }
        Text(bh.name, style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_black_hole))
        Field(stringResource(R.string.a5chart_constellation), bh.constellation)
        Field(stringResource(R.string.a5chart_galaxy), stringResource(bh.galaxyRes))
        Field(stringResource(R.string.a5chart_mass), massText(bh.massSolar))
        FieldLine(stringResource(R.string.a5chart_distance, formatDistanceLy(bh.distanceLy)))
        Text(
            stringResource(R.string.a5chart_invisible),
            style = DetailStyle.infoStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VisibilityField(pick.altitude, pick.azimuth)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.DEEP_SKY,
                name = bh.name,
                altitude = pick.altitude,
                azimuth = pick.azimuth,
                detail = L.s(R.string.a5chart_black_hole),
                raDeg = bh.raDeg,
                decDeg = bh.decDeg,
            ),
            onOpenPointer,
        )
        // Both black holes have a real EHT photo now (M87* and Sgr A*):
        // the bundled asset per black hole — photoUrl is only a flag
        // (the Wikimedia thumb URL behind it is broken, HTTP 400).
        if (bh.photoUrl != null) {
            val photo = rememberAssetPhoto(if (bh.name == "M87*") M87_ASSET_PHOTO else SGRA_ASSET_PHOTO)
            when (photo) {
                is PhotoState.Ok -> {
                    androidx.compose.foundation.Image(
                        bitmap = photo.bitmap,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Text(
                        stringResource(R.string.a5chart_photo_credit, "Event Horizon Telescope Collaboration"),
                        style = DetailStyle.photoCreditStyle(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        // Crédito nos limites da foto (13.8.113, the user):
                        // inset de 16 dp de cada lado, o raio do canto.
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
                is PhotoState.Unavailable -> Note(stringResource(R.string.a5chart_photo_unavailable))
                is PhotoState.Loading -> Unit
            }
        }
    }
}

@Composable
private fun QuasarDetail(
    pick: Picked.Quasar,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    val q = pick.q
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QuasarVisual(size = DetailStyle.sphereSize)
        }
        Text(q.name, style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_quasar))
        Field(stringResource(R.string.a5chart_constellation), q.constellation)
        Field(stringResource(R.string.a5chart_magnitude), "%.1f".format(q.magnitude))
        // Language-neutral: "2.44 × 10⁹ ly" reads the same in every language.
        FieldLine(stringResource(R.string.a5chart_distance, "%.2f × 10⁹".format(q.distanceGly)))
        Field(stringResource(R.string.a5chart_redshift), "%.3f".format(q.redshift))
        Text(
            stringResource(R.string.a5chart_invisible),
            style = DetailStyle.infoStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VisibilityField(pick.altitude, pick.azimuth)
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.DEEP_SKY,
                name = q.name,
                altitude = pick.altitude,
                azimuth = pick.azimuth,
                detail = L.s(R.string.a5chart_quasar),
                raDeg = q.raDeg,
                decDeg = q.decDeg,
            ),
            onOpenPointer,
        )
    }
}

/**
 * Milky Way details: where the core is now, and the best window to see it
 * tonight — the same window the "Via Láctea esta noite" card computes
 * ([Insights.milkyWay] / [Insights.milkyWayNext], wrapping
 * [Astro.milkyWay]): the galactic centre above the horizon during
 * astronomical night, with the best time, clouds and moonlight. When there
 * is no window tonight, the next one is shown instead.
 */
@Composable
private fun MilkyWayDetail(
    pick: Picked.MilkyWay,
    mwNight: Insights.MilkyWayNight?,
    mwNext: Pair<LocalDate, Astro.MilkyWay>?,
    fmt: Fmt,
    onOpenPointer: ((SkyPointer.SkyTarget) -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(L.s(R.string.a3ptr_milky_way), style = DetailStyle.nameStyle())
        Field(stringResource(R.string.a5chart_type), stringResource(R.string.a5chart_galaxy))
        VisibilityField(pick.altitude, pick.azimuth)
        when {
            mwNight != null -> {
                val w = mwNight.window
                Field(stringResource(R.string.dt_mw_up), "${fmt.time(w.start)}–${fmt.time(w.end)}")
                Field(
                    stringResource(R.string.dt_best_time),
                    "${fmt.time(w.best)} · ${"%.0f°".format(w.bestAltitude)} ${WeatherInfo.compass(w.bestAzimuth)}",
                )
                if (!mwNight.cloud.isNaN()) {
                    Field(stringResource(R.string.dt_clouds), "${mwNight.cloud.roundToInt()}%")
                }
                Field(stringResource(R.string.dt_moonlight), pctOf(mwNight.moonIllumination))
                Text(
                    mwNight.sentence,
                    style = DetailStyle.infoStyle(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            mwNext != null -> {
                val (nextDate, w) = mwNext
                Text(stringResource(R.string.dt_mw_none_tonight), style = DetailStyle.infoStyle())
                Text(stringResource(R.string.dt_mw_next, fmt.shortDate(nextDate)), style = DetailStyle.infoStyle())
                Field(stringResource(R.string.dt_mw_up), "${fmt.time(w.start)}–${fmt.time(w.end)}")
                Field(
                    stringResource(R.string.dt_best_time),
                    "${fmt.time(w.best)} · ${"%.0f°".format(w.bestAltitude)} ${WeatherInfo.compass(w.bestAzimuth)}",
                )
            }
            else -> {
                Text(stringResource(R.string.dt_mw_none_tonight), style = DetailStyle.infoStyle())
                Text(stringResource(R.string.dt_mw_none_90), style = DetailStyle.infoStyle())
            }
        }
        PointerButton(
            SkyPointer.SkyTarget(
                kind = SkyPointer.Kind.MILKY_WAY,
                name = L.s(R.string.a3ptr_milky_way),
                altitude = pick.altitude,
                azimuth = pick.azimuth,
            ),
            onOpenPointer,
        )
        // The real photo goes at the END of the detail, never at the top:
        // the rule for every object with a real photo. The band on the
        // sky chart itself stays procedural.
        val photo = rememberAssetPhoto(MILKY_WAY_ASSET_PHOTO)
        when (photo) {
            is PhotoState.Ok -> {
                androidx.compose.foundation.Image(
                    bitmap = photo.bitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop,
                )
                Text(
                    stringResource(R.string.a5chart_photo_credit, "ESO/Bruno Gilli"),
                    style = DetailStyle.photoCreditStyle(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    // Crédito nos limites da foto (13.8.113, the user):
                    // inset de 16 dp de cada lado, o raio do canto.
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
            is PhotoState.Unavailable -> Note(stringResource(R.string.a5chart_photo_unavailable))
            is PhotoState.Loading -> Unit
        }
    }
}

// ---------------------------------------------------------------- procedural spheres

private fun Color.mix(other: Color, f: Float): Color {
    val inv = 1f - f
    return Color(red * inv + other.red * f, green * inv + other.green * f, blue * inv + other.blue * f, alpha * inv + other.alpha * f)
}

/** A tapered ray from the centre outward (direction dx, dy): diffraction spikes, comet tails. */
private fun DrawScope.drawRay(cx: Float, cy: Float, dx: Float, dy: Float, len: Float, baseHalfWidth: Float, color: Color, alpha: Float) {
    val px = -dy
    val py = dx
    val path = Path().apply {
        moveTo(cx + px * baseHalfWidth, cy + py * baseHalfWidth)
        lineTo(cx + dx * len, cy + dy * len)
        lineTo(cx - px * baseHalfWidth, cy - py * baseHalfWidth)
        close()
    }
    drawPath(path, color.copy(alpha = alpha))
}

/** Two-axis rotation of a procedural sphere: yaw (sides) + pitch (up/down), in degrees. */
internal data class SphereRotation(val yawDeg: Float = 0f, val pitchDeg: Float = 0f)

/** One point on a sphere's surface, projected orthographically (null when on the far side). */
private data class SurfacePt(val x: Float, val y: Float, val scale: Float)

private fun surfacePointAtLonLat(lonDeg: Double, latDeg: Double, rotation: SphereRotation, r: Float, cx: Float, cy: Float): SurfacePt? {
    // Yaw: spin around the polar axis (longitude shift).
    var lon = (lonDeg + rotation.yawDeg) % 360.0
    if (lon > 180.0) lon -= 360.0
    if (lon < -180.0) lon += 360.0
    val lonR = lon * PI / 180.0
    val latR = latDeg * PI / 180.0
    // Point on the unit sphere, then pitch around the horizontal (X) axis:
    // dragging down pulls the front of the sphere down with the finger, so
    // the top tilts toward the viewer and the poles come into view.
    val x = cos(latR) * sin(lonR)
    val y = sin(latR)
    val z = cos(latR) * cos(lonR)
    val pitchR = rotation.pitchDeg * PI / 180.0
    val y2 = y * cos(pitchR) - z * sin(pitchR)
    val z2 = y * sin(pitchR) + z * cos(pitchR)
    if (z2 <= 0.05) return null
    return SurfacePt((cx + r * x).toFloat(), (cy - r * y2).toFloat(), sqrt(z2).toFloat())
}

/**
 * Fixed (lon, lat) surface points from a seed + index offset, stable
 * across recompositions: the Random draws do not depend on the rotation,
 * so the points are computed once per seed (see the `remember`s in the
 * spheres) instead of once per point per frame while the user drags —
 * the old code created a fresh Random per point per frame. The values
 * are identical to the old per-point draws: same seed, same index
 * order, same draw order.
 */
private fun surfacePointsFor(seed: Long, count: Int, indexOffset: Int): List<Pair<Double, Double>> {
    val out = ArrayList<Pair<Double, Double>>(count)
    for (i in 0 until count) {
        val rnd = kotlin.random.Random(seed * 31 + indexOffset + i)
        val lon = rnd.nextDouble() * 360.0 - 180.0
        val lat = asin(rnd.nextDouble() * 2.0 - 1.0) * 180.0 / PI
        out.add(lon to lat)
    }
    return out
}

private fun Modifier.sphereDrag(onRotate: ((Float, Float) -> Unit)?): Modifier =
    if (onRotate == null) this
    else pointerInput(Unit) {
        // Both axes: horizontal drag spins the sphere sideways, vertical
        // drag tilts it up/down. The drag is consumed here, so a vertical
        // drag on the sphere rotates it instead of scrolling the details.
        detectDragGestures { change, dragAmount ->
            onRotate(dragAmount.x * 0.5f, dragAmount.y * 0.5f)
            change.consume()
        }
    }

/**
 * A star, drawn procedurally: real colour by spectral type, warmer and
 * brighter centre, finer granulation in 3 octaves (cell size from the
 * star's class — large cells for giants, fine grain for dwarfs), warmer
 * reddish limb, long elegant diffraction spikes (thin bright core + soft
 * wing), soft layered glow within the approved radius. The surface is
 * SIMULATED, faithful to colour and type — not a photo.
 */
@Composable
internal fun StarSphere(
    star: SkyChart.Star,
    size: Dp,
    rotation: SphereRotation = SphereRotation(),
    onRotate: ((Float, Float) -> Unit)? = null,
    glowScale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    StarSphereVisual(
        color = StarAppearance.colorFor(star.spectralType),
        seed = star.name.hashCode().toLong(),
        granScale = StarAppearance.granulationScale(star.radiusSolar, star.spectralType),
        size = size,
        rotation = rotation,
        onRotate = onRotate,
        glowScale = glowScale,
        modifier = modifier,
    )
}

@Composable
internal fun StarSphereVisual(
    color: Color,
    seed: Long,
    granScale: Float,
    size: Dp,
    rotation: SphereRotation,
    onRotate: ((Float, Float) -> Unit)?,
    glowScale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    // Granulation points, fixed per seed (see surfacePointsFor): only
    // the rotation is applied per frame.
    val granulation = remember(seed) {
        (0..2).map { octave -> surfacePointsFor(seed, 14 * (octave + 1), octave * 1000) }
    }
    Canvas(modifier.sphereDrag(onRotate).size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        val r = half * 0.58f
        // Soft layered glow, within the approved radius (list spheres pass
        // glowScale 0.95 — the halo is 5% smaller there).
        val haloR = r * 1.7f * glowScale
        drawCircle(
            brush = Brush.radialGradient(listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.0f)), center = Offset(cx, cy), radius = haloR),
            radius = haloR,
            center = Offset(cx, cy),
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.0f)), center = Offset(cx, cy), radius = r * 1.25f * glowScale),
            radius = r * 1.25f * glowScale,
            center = Offset(cx, cy),
        )
        // Diffraction spikes: long and elegant — thin bright core + soft wing.
        val spikeLen = r * 1.7f
        for ((dx, dy) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f)) {
            drawRay(cx, cy, dx, dy, spikeLen, r * 0.10f, color, 0.10f)
            drawRay(cx, cy, dx, dy, spikeLen, 3f, Color.White, 0.30f)
            drawRay(cx, cy, dx, dy, spikeLen, 1.5f, Color.White, 0.85f)
        }
        // Sphere: warmer and brighter centre, spectral colour, warmer (reddish) limb.
        val warmCentre = color.mix(Color(0xFFFFF6E0), 0.55f)
        val dark = color.mix(Color.Black, 0.45f)
        val warmLimb = color.mix(Color(0xFFFF6A3C), 0.35f).mix(Color.Black, 0.25f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(0.0f to warmCentre, 0.55f to color, 0.85f to dark, 1.0f to warmLimb),
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
        // Granulation in 3 octaves, clipped to the disc, foreshortened near the limb.
        val clip = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
        clipPath(clip) {
            for (octave in 0..2) {
                val count = 14 * (octave + 1)
                val cellR = granScale * r * 0.5f / (1 + octave)
                val points = granulation[octave]
                for (i in 0 until count) {
                    val (lon, lat) = points[i]
                    val pt = surfacePointAtLonLat(lon, lat, rotation, r, cx, cy) ?: continue
                    drawCircle(
                        color = if (i % 2 == 0) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.12f),
                        radius = cellR * pt.scale,
                        center = Offset(pt.x, pt.y),
                    )
                }
            }
        }
        // Limb darkening: a soft dark ring at the very edge.
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(0.0f to Color.Transparent, 0.8f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.22f)),
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
    }
}

/** One star of a cluster ball: fixed sky position, radius fraction and dot radius. */
private data class ClusterStar(val lon: Double, val lat: Double, val frac: Float, val radius: Float)

/**
 * A cluster's stars, fixed per seed: the 420 members + 10 brighter ones,
 * with the same Random draws (same seeds, same order) the draw loop used
 * to make per point per frame — 430 fresh Randoms on every frame while
 * dragging. Only the rotation is applied per frame now.
 */
private fun clusterPointsFor(seed: Long): Pair<List<ClusterStar>, List<ClusterStar>> {
    val stars = ArrayList<ClusterStar>(420)
    for (i in 0 until 420) {
        val rnd = kotlin.random.Random(seed * 31 + i)
        // Radius fraction biased hard toward the centre (u²): most
        // stars crowd the core, a few straggle to the edge.
        val frac = rnd.nextFloat().let { it * it }
        val lon = rnd.nextDouble() * 360.0 - 180.0
        val lat = asin(rnd.nextDouble() * 2.0 - 1.0) * 180.0 / PI
        val radius = 0.8f + rnd.nextFloat() * 1.6f
        stars.add(ClusterStar(lon, lat, frac, radius))
    }
    val bright = ArrayList<ClusterStar>(10)
    for (i in 0 until 10) {
        val rnd = kotlin.random.Random(seed * 97 + i)
        val frac = rnd.nextFloat() * 0.6f
        val lon = rnd.nextDouble() * 360.0 - 180.0
        val lat = asin(rnd.nextDouble() * 2.0 - 1.0) * 180.0 / PI
        bright.add(ClusterStar(lon, lat, frac, 0f))
    }
    return stars to bright
}

/**
 * A globular/open cluster, drawn procedurally: a dense ball of tiny star
 * points, denser in the centre and sparser at the edge, in the same style
 * as the star spheres (same size, same drag-to-rotate). The points are
 * fixed per seed, so the ball is stable across recompositions; dragging
 * spins it as a rigid sphere. Points on the far side are culled, like the
 * granulation on the star spheres — the visible front half already fills
 * the disc, and line-of-sight stacking makes the centre read denser.
 */
@Composable
internal fun ClusterSphere(
    seed: Long,
    size: Dp,
    rotation: SphereRotation = SphereRotation(),
    onRotate: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val (clusterStars, clusterBright) = remember(seed) { clusterPointsFor(seed) }
    Canvas(modifier.sphereDrag(onRotate).size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        val r = half * 0.58f
        // Soft glow behind the ball.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFF2DC).copy(alpha = 0.14f), Color(0xFFFFF2DC).copy(alpha = 0.0f)),
                center = Offset(cx, cy),
                radius = r * 1.5f,
            ),
            radius = r * 1.5f,
            center = Offset(cx, cy),
        )
        for ((i, star) in clusterStars.withIndex()) {
            val pt = surfacePointAtLonLat(star.lon, star.lat, rotation, r * star.frac, cx, cy) ?: continue
            val warm = i % 5 == 0
            val col = if (warm) Color(0xFFFFE9C4) else Color.White
            drawCircle(
                color = col.copy(alpha = (0.35f + 0.65f * pt.scale).coerceIn(0f, 1f)),
                radius = star.radius * pt.scale,
                center = Offset(pt.x, pt.y),
            )
        }
        // A few brighter members, for sparkle.
        for (star in clusterBright) {
            val pt = surfacePointAtLonLat(star.lon, star.lat, rotation, r * star.frac, cx, cy) ?: continue
            drawCircle(
                color = Color.White.copy(alpha = 0.9f * pt.scale),
                radius = 2.6f * pt.scale,
                center = Offset(pt.x, pt.y),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.18f * pt.scale),
                radius = 5.5f * pt.scale,
                center = Offset(pt.x, pt.y),
            )
        }
    }
}

/**
 * A wavy band (gas giants), clipped to the sphere by the caller. Bands are
 * latitude bands, so they follow the globe's pitch: a latitude circle
 * projects to an ellipse — a horizontal line at zero pitch — and only its
 * near side shows, closed along the limb where the circle dives behind
 * the globe. Yaw spins the globe around its polar axis, which a latitude
 * band does not show. At zero rotation this draws exactly the old flat
 * strip: the two latitude lines, joined by the limb arcs at the sides.
 */
private fun DrawScope.drawWavyBand(cx: Float, cy: Float, r: Float, band: PlanetAppearance.Band, rotation: SphereRotation) {
    val pitch = rotation.pitchDeg * PI / 180.0
    val sinP = sin(pitch)
    val cosP = cos(pitch)
    // Band edges in sin(latitude), kept off the poles (tan λ must stay finite).
    val sTop = (band.y + band.halfHeight).coerceIn(-0.999f, 0.999f)
    val sBot = (band.y - band.halfHeight).coerceIn(-0.999f, 0.999f)
    // One point on a latitude circle: longitude φ, latitude asin(s). Same
    // projection as surfacePointAtLonLat, plus the original wave on the
    // screen x (phase 0 on the top edge, 1.5 on the bottom edge).
    fun edgePoint(s: Float, phi: Double, wavePhase: Float): Offset {
        val cosLat = sqrt(1.0 - s * s)
        val x = cx + (r * cosLat * sin(phi)).toFloat()
        val y2 = s * cosP - cosLat * cos(phi) * sinP
        val y = cy - (r * y2).toFloat() + sin(x * 0.06f + band.y * 3f + wavePhase) * 0.03f * r
        return Offset(x, y)
    }
    // Visible longitudes of a latitude circle: cos φ > −tan λ · tan p.
    // Returns the half-range, PI when the whole circle is on the near side,
    // null when it is fully hidden.
    fun visibleHalfRange(s: Float): Double? {
        val bound = -(s / sqrt(1.0 - s * s)) * sinP / cosP
        if (bound <= -1.0) return PI
        if (bound >= 1.0) return null
        return acos(bound)
    }
    // Points along one edge: φ from −range to +range (the full circle when range is PI).
    fun edgePoints(s: Float, range: Double, wavePhase: Float): List<Offset> {
        val n = if (range >= PI) 48 else 28
        return (0..n).map { i ->
            edgePoint(s, -range + 2.0 * range * i / n, wavePhase)
        }
    }
    // Points along the disc limb from `from` to `to`, in screen coords (Y
    // down, so the top of the disc is angle −PI/2). viaTop picks the arc
    // through the top/bottom extreme; null picks the shorter arc.
    fun limbPoints(from: Offset, to: Offset, viaTop: Boolean?): List<Offset> {
        val a1 = atan2((from.y - cy).toDouble(), (from.x - cx).toDouble())
        val a2 = atan2((to.y - cy).toDouble(), (to.x - cx).toDouble())
        val up = ((a2 - a1) % (2 * PI) + 2 * PI) % (2 * PI) // increasing sweep, 0..2PI
        val down = up - 2 * PI // decreasing sweep
        fun passes(sweep: Double, target: Double): Boolean {
            val d = ((target - a1) % (2 * PI) + 2 * PI) % (2 * PI)
            return if (sweep >= 0) d <= sweep + 1e-9 else d >= 2 * PI + sweep - 1e-9
        }
        val sweep = when (viaTop) {
            null -> if (up <= PI) up else down
            true -> if (passes(up, -PI / 2)) up else down
            false -> if (passes(up, PI / 2)) up else down
        }
        val n = 6
        return (1..n).map { i ->
            val a = a1 + sweep * i / n
            Offset((cx + r * cos(a)).toFloat(), (cy + r * sin(a)).toFloat())
        }
    }
    fun addLoop(path: Path, pts: List<Offset>) {
        if (pts.isEmpty()) return
        path.moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) path.lineTo(pts[i].x, pts[i].y)
        path.close()
    }
    // The disc itself, as a loop (the strip's outer boundary when one edge
    // is fully visible and the other fully hidden).
    fun discPoints(): List<Offset> = (0..48).map { i ->
        val a = 2.0 * PI * i / 48
        Offset((cx + r * cos(a)).toFloat(), (cy + r * sin(a)).toFloat())
    }
    val topRange = visibleHalfRange(sTop)
    val botRange = visibleHalfRange(sBot)
    if (topRange == null && botRange == null) return
    // The limb arc between the two edges runs on the side of the band's
    // mean latitude (the pole-ward side), where the strip meets the limb.
    val overTop = (asin(sTop.toDouble()) + asin(sBot.toDouble())) / 2.0 >= 0.0
    val path = Path().apply { fillType = PathFillType.EvenOdd }
    when {
        topRange != null && botRange != null && topRange < PI && botRange < PI -> {
            // Both edges partial: one loop — top edge, right limb arc,
            // bottom edge back, left limb arc.
            val top = edgePoints(sTop, topRange, 0f)
            val bot = edgePoints(sBot, botRange, 1.5f)
            val pts = top + limbPoints(top.last(), bot.last(), null) +
                bot.reversed() + limbPoints(bot.first(), top.first(), null)
            addLoop(path, pts)
        }
        topRange == PI && botRange == PI -> {
            // Both edges fully visible: an annulus between two ellipses.
            addLoop(path, edgePoints(sBot, PI, 1.5f))
            addLoop(path, edgePoints(sTop, PI, 0f))
        }
        topRange == PI && botRange == null -> {
            // Top edge fully visible, bottom fully hidden: the strip shows
            // between the top ellipse and the limb.
            addLoop(path, discPoints())
            addLoop(path, edgePoints(sTop, PI, 0f))
        }
        botRange == PI && topRange == null -> {
            addLoop(path, discPoints())
            addLoop(path, edgePoints(sBot, PI, 1.5f))
        }
        topRange == PI -> {
            // Top edge fully visible, bottom partial: the visible strip is
            // the loop "bottom arc + limb arc over the pole side", with the
            // top ellipse as a hole (EvenOdd).
            val bot = edgePoints(sBot, botRange!!, 1.5f)
            addLoop(path, bot + limbPoints(bot.last(), bot.first(), overTop))
            addLoop(path, edgePoints(sTop, PI, 0f))
        }
        botRange == PI -> {
            val top = edgePoints(sTop, topRange!!, 0f)
            addLoop(path, top + limbPoints(top.last(), top.first(), overTop))
            addLoop(path, edgePoints(sBot, PI, 1.5f))
        }
        topRange == null -> {
            // Only the bottom edge shows: the strip hugs the limb.
            val bot = edgePoints(sBot, botRange!!, 1.5f)
            addLoop(path, bot + limbPoints(bot.last(), bot.first(), overTop))
        }
        else -> {
            val top = edgePoints(sTop, topRange!!, 0f)
            addLoop(path, top + limbPoints(top.last(), top.first(), overTop))
        }
    }
    drawPath(path, band.color.copy(alpha = 0.85f))
}

/**
 * Saturn's rings in three bands with the Cassini Division (1.95–2.03 R, left as a gap).
 * The rings lie in the planet's equatorial plane, so they turn with the
 * globe: pitching tips the polar axis toward/away from the viewer, opening
 * or closing the rings (the effective tilt is the fixed ring tilt plus the
 * drag pitch). Yaw spins the globe around its own axis, which a circular
 * ring does not show. Once the plane tips past face-on, the front half
 * flips to the top.
 */
private fun DrawScope.drawRings(cx: Float, cy: Float, r: Float, rings: List<PlanetAppearance.RingBand>, tiltDeg: Double, rotation: SphereRotation, back: Boolean) {
    val tilt = tiltDeg + rotation.pitchDeg
    val sinTilt = abs(sin(tilt * PI / 180.0)).toFloat()
    val frontIsBottom = cos(tilt * PI / 180.0) > 0
    // Back half = the half away from the viewer; front half = the half
    // toward the viewer. Normally the back half is the top (180°..360°)
    // and the front half the bottom (0°..180°); past face-on they swap.
    val drawTop = if (back) frontIsBottom else !frontIsBottom
    for (band in rings) {
        val midR = ((band.innerR + band.outerR) / 2.0).toFloat() * r
        val width = ((band.outerR - band.innerR) * r).toFloat()
        val rect = Rect(cx - midR, cy - midR * sinTilt, cx + midR, cy + midR * sinTilt)
        drawArc(
            color = band.color.copy(alpha = if (back) 0.7f else 0.9f),
            startAngle = if (drawTop) 180f else 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = width),
        )
    }
}

/** Angular radius of a polar cap, from the static cap's depth: its lower edge sits at 0.75 R, so cos ρ = 0.75. */
private const val POLAR_CAP_RADIUS_DEG = 41.4

/**
 * One polar cap (Earth, Mars): the cap sits on its pole, so it follows the
 * rotated polar axis — sliding toward the disc centre as its pole tips
 * toward the viewer, rounding out as the pole faces us, and shrinking to
 * a sliver at the limb as the pole tips away (gone once the pole has
 * tipped a cap-radius past the limb). Yaw spins the globe around its polar
 * axis, which a cap on the pole does not show. At zero rotation this draws
 * exactly the old fixed ovals.
 */
private fun DrawScope.drawPolarCap(cx: Float, cy: Float, r: Float, rotation: SphereRotation, north: Boolean) {
    val pitch = rotation.pitchDeg * PI / 180.0
    // How face-on the pole is: +1 pole toward the viewer, −1 away.
    val facing = (if (north) sin(pitch) else -sin(pitch)).toFloat()
    // Visible fraction: full while the pole faces us, shrinking to nothing
    // once it has tipped a cap-radius past the limb.
    val k = (1.0 + facing / sin(POLAR_CAP_RADIUS_DEG * PI / 180.0)).coerceIn(0.0, 1.0).toFloat()
    if (k <= 0.02f) return
    val cosP = cos(pitch).toFloat()
    // Cap centre: the pole's projected position, shifted a touch outward
    // (the static cap's centre sits 0.025 R beyond the pole).
    val dir = if (north) -1f else 1f
    val ccy = cy + dir * (r + 0.025f * r) * cosP
    val rx = 0.45f * r
    val grow = if (facing > 0f) facing else 0f
    val ry = (0.275f + 0.175f * grow) * k * r
    drawOval(
        color = Color.White.copy(alpha = 0.9f),
        topLeft = Offset(cx - rx, ccy - ry),
        size = Size(rx * 2f, ry * 2f),
    )
}

/** A major moon's position on the detail sphere (screen x/y, depth z toward the viewer). */
private data class MoonPt(val x: Float, val y: Float, val z: Float)

/**
 * A moon's position in the planet's equatorial plane, through the same
 * yaw/pitch as the globe (same projection as [surfacePointAtLonLat] at
 * latitude 0), but without its far-side cutoff: moons behind the globe
 * stay visible — dimmed — while they are outside the disc.
 */
private fun moonPointAt(lonDeg: Double, radiusR: Float, rotation: SphereRotation, r: Float, cx: Float, cy: Float): MoonPt {
    val lonR = (lonDeg + rotation.yawDeg) * PI / 180.0
    val pitchR = rotation.pitchDeg * PI / 180.0
    val x = sin(lonR)
    val z = cos(lonR)
    val y2 = -z * sin(pitchR)
    val z2 = z * cos(pitchR)
    return MoonPt((cx + r * radiusR * x).toFloat(), (cy - r * radiusR * y2).toFloat(), z2.toFloat())
}

/**
 * The planet's major moons as small dots around the globe: behind the
 * globe ([front] = false, drawn before the disc so the globe hides the
 * ones passing behind it) or in front of it ([front] = true, drawn last).
 * Depth reads through size and brightness — in front is bigger and
 * brighter, behind is smaller and dimmer. The moons' angles around the
 * planet are illustrative (see [PlanetMoons.angleDeg]); their spacing
 * from the globe follows the real orbital radii, log-compressed to fit
 * the canvas (see [PlanetMoons.displayRadiusR]).
 */
private fun DrawScope.drawPlanetMoons(cx: Float, cy: Float, r: Float, moons: List<MajorMoon>, rotation: SphereRotation, front: Boolean) {
    if (moons.isEmpty()) return
    moons.forEachIndexed { i, moon ->
        val pt = moonPointAt(PlanetMoons.angleDeg(i, moons.size), PlanetMoons.displayRadiusR(moon, moons), rotation, r, cx, cy)
        val isFront = pt.z > 0f
        if (isFront != front) return@forEachIndexed
        val depth = if (isFront) 0.55f + 0.45f * pt.z else 0.35f
        val rad = r * 0.015f * (if (isFront) 0.8f + 0.4f * pt.z else 0.8f)
        drawCircle(color = Color(0xFFE8E8E8).copy(alpha = 0.25f * depth), radius = rad * 2.2f, center = Offset(pt.x, pt.y))
        drawCircle(color = Color(0xFFE8E8E8).copy(alpha = depth), radius = rad, center = Offset(pt.x, pt.y))
    }
}


/**
 * Earth's continents on the globe: real coastline rings
 * ([EARTH_COAST_RINGS], Natural Earth 110m, public domain) drawn as
 * filled paths, projected with [surfacePointAtLonLat] so the land
 * rotates with the globe, foreshortens toward the limb and disappears
 * on the far side. A ring is split where it crosses the antimeridian
 * (a >180 deg longitude jump) and where it passes behind the limb
 * ([surfacePointAtLonLat] returns null there), so no path jumps across
 * the disc. Drawn inside the disc clip, in land green.
 *
 * The projection is cached by rounded rotation (see
 * [projectEarthContinents]): re-projecting every coastal point on
 * every frame while dragging was pure trig per frame. A 1° rounding
 * is invisible at this size, so a drag reuses one projection for many
 * frames. A null entry is a pen-up (antimeridian / far side).
 */
private fun projectEarthContinents(rotation: SphereRotation, r: Float, cx: Float, cy: Float): List<List<Offset?>> {
    return EARTH_COAST_RINGS.map { ring ->
        val pts = mutableListOf<Offset?>()
        var prevLon: Double? = null
        for ((lon, lat) in ring) {
            val prev = prevLon
            if (prev != null && kotlin.math.abs(lon - prev) > 180.0) pts.add(null)
            prevLon = lon
            pts.add(surfacePointAtLonLat(lon, lat, rotation, r, cx, cy)?.let { Offset(it.x, it.y) })
        }
        pts
    }
}

/** Draws pre-projected continent rings ([projectEarthContinents]). */
private fun DrawScope.drawEarthContinentsProjected(rings: List<List<Offset?>>) {
    val land = Color(0xFF3E7A3E).copy(alpha = 0.9f)
    for (ring in rings) {
        val path = Path()
        var penDown = false
        for (pt in ring) {
            if (pt == null) {
                penDown = false
                continue
            }
            if (!penDown) {
                path.moveTo(pt.x, pt.y)
                penDown = true
            } else path.lineTo(pt.x, pt.y)
        }
        path.close()
        drawPath(path, land)
    }
}

/**
 * A planet, drawn procedurally from [PlanetAppearance]: wavy bands with
 * turbulence on the gas giants, Great Red Spot on Jupiter, Saturn's rings
 * in three bands with the Cassini Division, polar caps and more clouds on
 * Earth, mottled texture on rocky planets and the Moon, and a thin thread
 * of atmosphere on the illuminated limb. No diffraction spikes (planets
 * have none).
 */
@Composable
internal fun PlanetSphere(
    planet: Planet,
    size: Dp,
    rotation: SphereRotation = SphereRotation(),
    onRotate: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
    fitRings: Boolean = false,
    /** Draw the planet's major moons around the globe (detail screen only). */
    showMoons: Boolean = false,
) {
    PlanetSphereVisual(
        app = PlanetAppearance.forPlanet(planet),
        seed = planet.name.hashCode().toLong(),
        size = size,
        rotation = rotation,
        onRotate = onRotate,
        modifier = modifier,
        fitRings = fitRings,
        moons = if (showMoons) PlanetMoons.forPlanet(planet) else emptyList(),
    )
}

@Composable
internal fun MoonSphere(
    size: Dp,
    rotation: SphereRotation = SphereRotation(),
    onRotate: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    PlanetSphereVisual(
        app = PlanetAppearance.MOON,
        seed = "Moon".hashCode().toLong(),
        size = size,
        rotation = rotation,
        onRotate = onRotate,
        modifier = modifier,
    )
}

@Composable
internal fun PlanetSphereVisual(
    app: PlanetAppearance.Appearance,
    seed: Long,
    size: Dp,
    rotation: SphereRotation,
    onRotate: ((Float, Float) -> Unit)?,
    modifier: Modifier = Modifier,
    /** In a list row the rings must fit inside the object area instead of
     * drawing past the screen edge: shrink the disc so the outermost ring
     * (2.27 R on Saturn) stays inside the canvas. */
    fitRings: Boolean = false,
    /** Major moons drawn around the globe (detail screen only). */
    moons: List<MajorMoon> = emptyList(),
    /** Earth only: draw real continents instead of random mottle. */
    continents: Boolean = false,
) {
    // Turbulence / mottle / cloud points, fixed per seed (see
    // surfacePointsFor): only the rotation is applied per frame.
    val surfacePts = remember(seed) {
        Triple(
            surfacePointsFor(seed, 24, 5000),
            surfacePointsFor(seed, 40, 9000),
            surfacePointsFor(seed, 12, 13000),
        )
    }
    // Earth's continents, projected once per rounded rotation (see
    // projectEarthContinents). The pixel geometry is the same one the
    // draw block below uses (size → half → disc radius).
    val sizePx = with(LocalDensity.current) { size.toPx() }
    val halfPx = sizePx / 2f
    val maxRingRPx = app.rings?.maxOf { it.outerR }?.toFloat() ?: 0f
    val discRPx = if (fitRings && maxRingRPx > 0f) halfPx * 0.98f / maxRingRPx else halfPx * 0.58f
    val continentRings = remember(continents, sizePx, fitRings, rotation.yawDeg.roundToInt(), rotation.pitchDeg.roundToInt()) {
        if (!continents) null
        else projectEarthContinents(
            SphereRotation(rotation.yawDeg.roundToInt().toFloat(), rotation.pitchDeg.roundToInt().toFloat()),
            discRPx, halfPx, halfPx,
        )
    }
    Canvas(modifier.sphereDrag(onRotate).size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        val maxRingR = app.rings?.maxOf { it.outerR }?.toFloat() ?: 0f
        val r = if (fitRings && maxRingR > 0f) half * 0.98f / maxRingR else half * 0.58f
        val clip = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
        // Saturn's rings: back half behind the sphere.
        app.rings?.let { drawRings(cx, cy, r, it, app.ringTiltDeg, rotation, back = true) }
        // Moons behind the globe (drawn before the disc, so it hides them).
        drawPlanetMoons(cx, cy, r, moons, rotation, front = false)
        drawCircle(color = app.base, radius = r, center = Offset(cx, cy))
        clipPath(clip) {
            for (band in app.bands) drawWavyBand(cx, cy, r, band, rotation)
            // Turbulence blotches along the bands (they rotate with the planet).
            if (app.bands.isNotEmpty()) {
                for (i in 0 until 24) {
                    val (lon, lat) = surfacePts.first[i]
                    val pt = surfacePointAtLonLat(lon, lat, rotation, r, cx, cy) ?: continue
                    val bandColor = app.bands[i % app.bands.size].color
                    drawOval(
                        color = bandColor.copy(alpha = 0.25f),
                        topLeft = Offset(pt.x - 0.10f * r * pt.scale, pt.y - 0.04f * r * pt.scale),
                        size = Size(0.20f * r * pt.scale, 0.08f * r * pt.scale),
                    )
                }
            }
            // Mottled texture (rocky planets, Moon). Earth skips it when
            // continents are on — the random blotches would scatter land
            // across the oceans; the continents below replace them.
            if (app.mottle.isNotEmpty() && !continents) {
                for (i in 0 until 40) {
                    val (lon, lat) = surfacePts.second[i]
                    val pt = surfacePointAtLonLat(lon, lat, rotation, r, cx, cy) ?: continue
                    val c = app.mottle[i % app.mottle.size]
                    drawCircle(
                        color = c.copy(alpha = 0.25f),
                        radius = (0.08f + 0.03f * ((i * 7) % 3)) * r * pt.scale,
                        center = Offset(pt.x, pt.y),
                    )
                }
            }
            // Continents (Earth): fixed landmasses at real lon/lat, drawn
            // as overlapping ellipses that rotate with the globe and are
            // culled on the far side.
            if (continents) {
                continentRings?.let { drawEarthContinentsProjected(it) }
            }
            // Great Red Spot (Jupiter): an ellipse in the southern band.
            if (app.hasSpot) {
                surfacePointAtLonLat(-60.0, -20.0, rotation, r, cx, cy)?.let { pt ->
                    drawOval(
                        color = Color(0xFFC8552E).copy(alpha = 0.9f),
                        topLeft = Offset(pt.x - 0.16f * r * pt.scale, pt.y - 0.07f * r * pt.scale),
                        size = Size(0.32f * r * pt.scale, 0.14f * r * pt.scale),
                    )
                    drawOval(
                        color = Color(0xFFE8B090).copy(alpha = 0.5f),
                        topLeft = Offset(pt.x - 0.12f * r * pt.scale, pt.y - 0.045f * r * pt.scale),
                        size = Size(0.24f * r * pt.scale, 0.09f * r * pt.scale),
                    )
                }
            }
            // Clouds (Earth): more white blotches, rotating with the planet.
            if (app.clouds) {
                for (i in 0 until 12) {
                    val (lon, lat) = surfacePts.third[i]
                    val pt = surfacePointAtLonLat(lon, lat, rotation, r, cx, cy) ?: continue
                    drawOval(
                        color = Color.White.copy(alpha = 0.25f),
                        topLeft = Offset(pt.x - 0.12f * r * pt.scale, pt.y - 0.04f * r * pt.scale),
                        size = Size(0.24f * r * pt.scale, 0.08f * r * pt.scale),
                    )
                }
            }
            // Polar caps (Earth, Mars): each cap follows its rotated pole.
            if (app.polarCaps) {
                drawPolarCap(cx, cy, r, rotation, north = true)
                drawPolarCap(cx, cy, r, rotation, north = false)
            }
        }
        // Saturn's rings: front half in front of the sphere.
        app.rings?.let { drawRings(cx, cy, r, it, app.ringTiltDeg, rotation, back = false) }
        // Limb darkening + a thin thread of atmosphere on the illuminated limb.
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(0.0f to Color.Transparent, 0.75f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.28f)),
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
        app.atmosphere?.let { atmo ->
            drawCircle(color = atmo.copy(alpha = 0.55f), radius = r - 1f, center = Offset(cx, cy), style = Stroke(width = 2f))
        }
        // Moons in front of the globe (drawn last, so they stay bright).
        drawPlanetMoons(cx, cy, r, moons, rotation, front = true)
    }
}

/**
 * The Sun: the real NASA SDO HMI intensitygram (full-disk image, drawn
 * clipped to the sphere circle, rotating with the drag) when it loaded,
 * otherwise the same simulated G2V surface as other stars.
 */
@Composable
internal fun SunSphere(
    size: Dp,
    rotation: SphereRotation = SphereRotation(),
    onRotate: ((Float, Float) -> Unit)? = null,
    sdoBitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    if (sdoBitmap == null) {
        StarSphereVisual(
            color = StarAppearance.colorFor("G2V"),
            seed = "Sun".hashCode().toLong(),
            granScale = 0.12f,
            size = size,
            rotation = rotation,
            onRotate = onRotate,
            modifier = modifier,
        )
        return
    }
    Canvas(modifier.sphereDrag(onRotate).size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        val r = half * 0.58f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = 0.30f), Color(0xFFFFE9A8).copy(alpha = 0.0f)), center = Offset(cx, cy), radius = r * 1.7f),
            radius = r * 1.7f,
            center = Offset(cx, cy),
        )
        val clip = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
        clipPath(clip) {
            // The SDO photo is a flat disk, so it spins in-plane with the
            // horizontal drag (yaw); the simulated surface below does full
            // 3D rotation when the photo is unavailable.
            rotate(rotation.yawDeg, pivot = Offset(cx, cy)) {
                // The SDO disk fills ~92% of the frame; scale so the disk
                // fills the sphere circle.
                val halfImage = r / 0.92f
                drawImage(
                    image = sdoBitmap,
                    dstOffset = IntOffset((cx - halfImage).toInt(), (cy - halfImage).toInt()),
                    dstSize = IntSize((2 * halfImage).toInt(), (2 * halfImage).toInt()),
                )
            }
        }
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(0.0f to Color.Transparent, 0.8f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.25f)),
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
    }
}

/**
 * A comet: nucleus + coma, ion tail (straight, blue-white, pointing away
 * from the Sun) and dust tail (curved, yellowish). [sunAngleRad] is the
 * direction of the Sun in the visual's frame (east = 0°, north = 90°).
 */
@Composable
internal fun CometVisual(
    sunAngleRad: Float,
    size: Dp,
    detailed: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        val tailDir = sunAngleRad + PI.toFloat()
        val tx = cos(tailDir)
        val ty = -sin(tailDir)
        val px = -ty
        val py = tx
        val tailLen = if (detailed) half * 1.6f else half * 1.1f
        // Nucleus sits half a tail-length toward the Sun from the centre,
        // so the composition (nucleus + tails) is centred in the canvas
        // instead of drifting toward the Sun: the nucleus used to sit only
        // a quarter tail toward the Sun, pushing the whole comet off-centre
        // in its list row.
        val nx = cx - tx * tailLen * 0.5f
        val ny = cy - ty * tailLen * 0.5f
        // Ion tail: straight, blue-white, tapered.
        val ionPath = Path().apply {
            moveTo(nx + px * half * 0.05f, ny + py * half * 0.05f)
            lineTo(nx + tx * tailLen, ny + ty * tailLen)
            lineTo(nx - px * half * 0.05f, ny - py * half * 0.05f)
            close()
        }
        drawPath(ionPath, Color(0xFFB8D8FF).copy(alpha = 0.45f))
        // Dust tail: curved, yellowish, bending away from the ion tail.
        val dustAngle = tailDir + 0.35f
        val dtx = cos(dustAngle)
        val dty = -sin(dustAngle)
        val dustPath = Path().apply {
            moveTo(nx, ny)
            quadraticBezierTo(
                nx + tx * tailLen * 0.5f + dtx * tailLen * 0.2f,
                ny + ty * tailLen * 0.5f + dty * tailLen * 0.2f,
                nx + dtx * tailLen * 0.8f,
                ny + dty * tailLen * 0.8f,
            )
            lineTo(nx + dtx * tailLen * 0.7f - px * half * 0.06f, ny + dty * tailLen * 0.7f - py * half * 0.06f)
            quadraticBezierTo(nx + tx * tailLen * 0.4f, ny + ty * tailLen * 0.4f, nx, ny)
            close()
        }
        drawPath(dustPath, Color(0xFFE8C47A).copy(alpha = 0.35f))
        // Coma: soft green-white glow around the nucleus.
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFD8F0D8).copy(alpha = 0.7f), Color(0xFFD8F0D8).copy(alpha = 0.0f)), center = Offset(nx, ny), radius = half * 0.35f),
            radius = half * 0.35f,
            center = Offset(nx, ny),
        )
        drawCircle(color = Color.White, radius = half * 0.06f, center = Offset(nx, ny))
    }
}

/**
 * A satellite drawn with its real shape, procedurally, no photo — with
 * volume: cylindrical shading on the modules and tube, full cell grids on
 * the panels, masts, radiators and antennas, so it reads as a solid
 * spacecraft instead of a flat pictogram. Reference: the approved search
 * mockup (ISS: spine + 4 blue arrays + central modules; Tiangong: core +
 * 2 blue panels + lab module on top; Hubble: tube + 2 gold panels +
 * antenna).
 */
@Composable
internal fun SatelliteVisual(
    tracked: Satellites.Tracked,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val w = this.size.width
        val h = this.size.height
        // A module/tube with cylindrical shading: light on top, dark below,
        // a top highlight and a bottom shadow — reads as a solid body.
        fun module(x: Float, y: Float, mw: Float, mh: Float, radius: Float, base: Color) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(base.mix(Color.White, 0.35f), base, base.mix(Color.Black, 0.35f)),
                    startY = y, endY = y + mh,
                ),
                topLeft = Offset(x, y), size = Size(mw, mh), cornerRadius = CornerRadius(radius, radius),
            )
            drawLine(Color.White.copy(alpha = 0.5f), Offset(x + radius, y + 1f), Offset(x + mw - radius, y + 1f), 1f)
            drawLine(Color.Black.copy(alpha = 0.3f), Offset(x + radius, y + mh - 1f), Offset(x + mw - radius, y + mh - 1f), 1f)
        }
        // A solar panel: shaded face with a full cell grid and a thin frame.
        fun panel(x: Float, y: Float, pw: Float, ph: Float, color: Color) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(color.mix(Color.White, 0.18f), color, color.mix(Color.Black, 0.25f)),
                    startY = y, endY = y + ph,
                ),
                topLeft = Offset(x, y), size = Size(pw, ph), cornerRadius = CornerRadius(3f, 3f),
            )
            val cols = 5
            val rows = 2
            for (i in 1 until cols) {
                val lx = x + pw * i / cols
                drawLine(Color.White.copy(alpha = 0.30f), Offset(lx, y + 2f), Offset(lx, y + ph - 2f), 1f)
            }
            for (j in 1 until rows) {
                val ly = y + ph * j / rows
                drawLine(Color.White.copy(alpha = 0.22f), Offset(x + 2f, ly), Offset(x + pw - 2f, ly), 1f)
            }
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(x, y), size = Size(pw, ph), cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1f),
            )
        }
        // A thin mast/arm connecting a panel to the body.
        fun mast(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(Color(0xFF9A9A9A), Offset(x1, y1), Offset(x2, y2), 2.5f)
        }
        when (tracked) {
            Satellites.Tracked.ISS -> {
                // Truss/spine across the whole station, with joints.
                drawRect(color = Color(0xFFB8B8B8), topLeft = Offset(cx - w * 0.48f, cy - 2.5f), size = Size(w * 0.96f, 5f))
                for (jx in listOf(-0.33f, 0.33f)) {
                    drawRect(color = Color(0xFF8A8A8A), topLeft = Offset(cx + jx * w - 3f, cy - 4f), size = Size(6f, 8f))
                }
                // Four blue arrays, two above and two below the spine, on masts.
                val panelW = w * 0.26f
                val panelH = h * 0.13f
                val topY = cy - panelH - h * 0.045f
                val botY = cy + h * 0.045f
                mast(cx - w * 0.33f, cy - 2.5f, cx - w * 0.33f, topY + panelH)
                mast(cx + w * 0.33f, cy - 2.5f, cx + w * 0.33f, topY + panelH)
                mast(cx - w * 0.33f, cy + 2.5f, cx - w * 0.33f, botY)
                mast(cx + w * 0.33f, cy + 2.5f, cx + w * 0.33f, botY)
                panel(cx - w * 0.46f, topY, panelW, panelH, Color(0xFF2E5AAC))
                panel(cx + w * 0.20f, topY, panelW, panelH, Color(0xFF2E5AAC))
                panel(cx - w * 0.46f, botY, panelW, panelH, Color(0xFF2E5AAC))
                panel(cx + w * 0.20f, botY, panelW, panelH, Color(0xFF2E5AAC))
                // Central modules: main horizontal cylinder + a vertical
                // block on top, radiators flanking it, cupola below.
                module(cx - w * 0.12f, cy - h * 0.055f, w * 0.24f, h * 0.11f, 6f, Color(0xFFE8E8E8))
                drawLine(Color(0xFF9A9A9A), Offset(cx - w * 0.04f, cy - h * 0.055f), Offset(cx - w * 0.04f, cy + h * 0.055f), 1.5f)
                drawLine(Color(0xFF9A9A9A), Offset(cx + w * 0.04f, cy - h * 0.055f), Offset(cx + w * 0.04f, cy + h * 0.055f), 1.5f)
                module(cx - w * 0.035f, cy - h * 0.16f, w * 0.07f, h * 0.11f, 4f, Color(0xFFC8C8C8))
                drawRoundRect(color = Color(0xFFF0F0F0), topLeft = Offset(cx - w * 0.20f, cy - h * 0.02f), size = Size(w * 0.07f, h * 0.04f), cornerRadius = CornerRadius(2f, 2f))
                drawRoundRect(color = Color(0xFFF0F0F0), topLeft = Offset(cx + w * 0.13f, cy - h * 0.02f), size = Size(w * 0.07f, h * 0.04f), cornerRadius = CornerRadius(2f, 2f))
                drawCircle(color = Color(0xFF30343A), radius = h * 0.028f, center = Offset(cx, cy + h * 0.09f))
            }
            Satellites.Tracked.TIANGONG -> {
                val panelW = w * 0.26f
                val panelH = h * 0.14f
                // Core module (Tianhe): shaded cylinder with segment rings.
                module(cx - w * 0.18f, cy - h * 0.05f, w * 0.36f, h * 0.10f, 8f, Color(0xFFE8E8E8))
                drawLine(Color(0xFF9A9A9A), Offset(cx - w * 0.06f, cy - h * 0.05f), Offset(cx - w * 0.06f, cy + h * 0.05f), 1.5f)
                drawLine(Color(0xFF9A9A9A), Offset(cx + w * 0.06f, cy - h * 0.05f), Offset(cx + w * 0.06f, cy + h * 0.05f), 1.5f)
                // Docking node at the front end.
                drawCircle(color = Color(0xFF707070), radius = h * 0.025f, center = Offset(cx + w * 0.18f, cy))
                // Lab module on top, with a small antenna.
                module(cx - w * 0.05f, cy - h * 0.15f, w * 0.10f, h * 0.10f, 5f, Color(0xFFC8C8C8))
                mast(cx, cy - h * 0.15f, cx, cy - h * 0.20f)
                drawCircle(color = Color(0xFFD8D8D8), radius = 2.5f, center = Offset(cx, cy - h * 0.20f))
                // Two blue panels, left and right, flush against the core.
                panel(cx - w * 0.44f, cy - panelH * 0.5f, panelW, panelH, Color(0xFF2E5AAC))
                panel(cx + w * 0.18f, cy - panelH * 0.5f, panelW, panelH, Color(0xFF2E5AAC))
            }
            Satellites.Tracked.HUBBLE -> {
                val panelW = w * 0.24f
                val panelH = h * 0.13f
                // Tube: shaded cylinder, darker aft shroud at the back end.
                module(cx - w * 0.20f, cy - h * 0.06f, w * 0.40f, h * 0.12f, 8f, Color(0xFFE8E8E8))
                drawRoundRect(color = Color(0xFF9A9A9A), topLeft = Offset(cx - w * 0.20f, cy - h * 0.06f), size = Size(w * 0.06f, h * 0.12f), cornerRadius = CornerRadius(8f, 8f))
                // Aperture (dark, with a light rim) at the front end.
                drawCircle(color = Color(0xFFE8E8E8), radius = h * 0.055f, center = Offset(cx + w * 0.20f, cy))
                drawCircle(color = Color(0xFF303030), radius = h * 0.045f, center = Offset(cx + w * 0.20f, cy))
                // Antenna mast with a small dish on top of the tube.
                mast(cx - w * 0.05f, cy - h * 0.06f, cx - w * 0.05f, cy - h * 0.15f)
                drawCircle(color = Color(0xFFD8D8D8), radius = h * 0.02f, center = Offset(cx - w * 0.05f, cy - h * 0.15f))
                // Two gold panels, left and right, flush against the tube.
                panel(cx - w * 0.44f, cy - panelH * 0.5f, panelW, panelH, Color(0xFFD9A441))
                panel(cx + w * 0.20f, cy - panelH * 0.5f, panelW, panelH, Color(0xFFD9A441))
            }
        }
    }
}

/**
 * A black hole: a plain black circle with a soft warm glow around it.
 * No photon ring, no disc, no asymmetry.
 */
@Composable
internal fun BlackHoleVisual(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        val r = half * 0.45f
        // Soft warm glow around the shadow — the same amber as the
        // eclipse crown on the chart (redesign 8168).
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFABE5E).copy(alpha = 0.30f), Color(0xFFFABE5E).copy(alpha = 0.0f)),
                center = Offset(cx, cy),
                radius = half * 0.95f,
            ),
            radius = half * 0.95f,
            center = Offset(cx, cy),
        )
        // The black shadow itself.
        drawCircle(color = Color.Black, radius = r, center = Offset(cx, cy))
    }
}

/** A quasar: bright white-blue core with a thin jet. */
@Composable
internal fun QuasarVisual(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFB8D8FF).copy(alpha = 0.35f), Color(0xFFB8D8FF).copy(alpha = 0.0f)), center = Offset(cx, cy), radius = half * 0.8f),
            radius = half * 0.8f,
            center = Offset(cx, cy),
        )
        drawLine(color = Color(0xFFD8E8FF).copy(alpha = 0.6f), start = Offset(cx, cy), end = Offset(cx + half * 0.7f, cy - half * 0.7f), strokeWidth = 2.5f)
        // Counter-jet, same length as the main jet, so the quasar reads as
        // centred in its row instead of leaning to one side.
        drawLine(color = Color(0xFFD8E8FF).copy(alpha = 0.25f), start = Offset(cx, cy), end = Offset(cx - half * 0.7f, cy + half * 0.7f), strokeWidth = 2f)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, Color(0xFFB8D8FF).copy(alpha = 0.9f), Color(0xFFB8D8FF).copy(alpha = 0.0f)), center = Offset(cx, cy), radius = half * 0.28f),
            radius = half * 0.28f,
            center = Offset(cx, cy),
        )
        drawCircle(color = Color.White, radius = half * 0.10f, center = Offset(cx, cy))
    }
}

/** A meteor shower radiant: a starburst of streaks from the radiant point. */
@Composable
internal fun ShowerVisual(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val half = minOf(this.size.width, this.size.height) / 2f
        val rnd = kotlin.random.Random(42)
        for (i in 0 until 12) {
            val angle = i * (2 * PI / 12) + rnd.nextDouble() * 0.3
            val len = half * (0.55f + rnd.nextFloat() * 0.35f)
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(cx + dx * half * 0.15f, cy + dy * half * 0.15f),
                end = Offset(cx + dx * len, cy + dy * len),
                strokeWidth = 2f,
            )
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.0f)), center = Offset(cx, cy), radius = half * 0.3f),
            radius = half * 0.3f,
            center = Offset(cx, cy),
        )
        drawCircle(color = Color.White, radius = half * 0.08f, center = Offset(cx, cy))
    }
}
