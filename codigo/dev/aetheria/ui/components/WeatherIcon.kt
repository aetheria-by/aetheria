@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.geometry.Rect
import dev.aetheria.data.Sky
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import dev.aetheria.data.WeatherInfo
import androidx.compose.ui.graphics.Color
import dev.aetheria.ui.theme.LocalAppColors
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.material3.toPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate

private val SunYellow = Color(0xFFFFB627)
private val MoonCream = Color(0xFFE8E4D8)
private val RainBlue = Color(0xFF4A9EFF)
private val BoltYellow = Color(0xFFFFD23F)

/** The palette one icon is drawn with, resolved from the theme and the mono-icons setting. */
private class IconPalette(
    val sun: Color,
    val moon: Color,
    val rain: Color,
    val bolt: Color,
    val cloudLight: Color,
    val cloudDark: Color,
    val snow: Color,
)

private fun palette(dark: Boolean, mono: Boolean): IconPalette {
    val ink = if (dark) Color.White else Color.Black
    return IconPalette(
        sun = if (mono) ink else SunYellow,
        moon = if (mono) ink else MoonCream,
        rain = if (mono) ink.copy(alpha = 0.85f) else RainBlue,
        bolt = if (mono) ink else BoltYellow,
        cloudLight = when {
            mono -> if (dark) Color(0xFFBDBDBD) else Color(0xFF5C5C5C)
            dark -> Color(0xFFE6EBF2)
            else -> Color(0xFFB9C3CF)
        },
        cloudDark = when {
            mono -> if (dark) Color(0xFF6E6E6E) else Color(0xFF9E9E9E)
            dark -> Color(0xFFA9B4C2)
            else -> Color(0xFF8C98A6)
        },
        snow = if (mono) ink else if (dark) Color(0xFFDDF1FF) else Color(0xFF7DB8E8),
    )
}

/** Hand-drawn weather glyphs. The sun uses the M3 Expressive "Sunny" shape; clouds are composed of overlapping circles. */
@Composable
fun WeatherIcon(code: Int, isDay: Boolean, modifier: Modifier = Modifier, animated: Boolean = false) {
    val sky = WeatherInfo.sky(code)
    val app = LocalAppColors.current
    val palette = palette(app.isDark, app.monoIcons)
    val sunPath = MaterialShapes.Sunny.toPath() // already remembered inside material3
    // Keep the angle as State and read it in the draw phase: reading it in
    // composition recomposed the whole icon on every animation frame.
    // Animatable, not an infinite transition: while the tab is
    // hidden/covered the spin pauses and resumes from the same
    // angle instead of running (and redrawing) unseen forever.
    val active = LocalContentActive.current
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(animated, active) {
        if (!animated || !active) return@LaunchedEffect
        while (true) {
            val remaining = 360f - rotation.value
            rotation.animateTo(360f, tween((40_000 * remaining / 360f).toInt().coerceAtLeast(1), easing = LinearEasing))
            rotation.snapTo(0f)
        }
    }

    Canvas(modifier) {
        drawSky(sky, code, isDay, size.minDimension, sunPath, if (animated) rotation.value else 0f, palette)
    }
} // WeatherIcon

/** Draws the glyph for [sky] into the canvas, at [size] pixels across. */
private fun DrawScope.drawSky(sky: Sky, code: Int, isDay: Boolean, size: Float, sunPath: Path, rotation: Float, palette: IconPalette) {
    val s = size
    when (sky) {
        Sky.CLEAR -> {
            if (isDay) drawSun(sunPath, Offset(0f, 0f), s, rotation, palette.sun)
            else drawMoon(Offset(s * 0.12f, s * 0.12f), s * 0.76f, palette.moon)
        }
        Sky.PARTLY -> {
            if (isDay) drawSun(sunPath, Offset(s * 0.28f, 0f), s * 0.68f, rotation, palette.sun)
            else drawMoon(Offset(s * 0.38f, s * 0.06f), s * 0.5f, palette.moon)
            drawCloud(Offset(0f, s * 0.32f), s * 0.82f, palette.cloudLight)
        }
        Sky.CLOUDY -> {
            drawCloud(Offset(s * 0.22f, s * 0.12f), s * 0.72f, palette.cloudDark)
            drawCloud(Offset(0f, s * 0.3f), s * 0.86f, palette.cloudLight)
        }
        Sky.FOG -> {
            drawCloud(Offset(s * 0.08f, s * 0.04f), s * 0.84f, palette.cloudLight)
            val stroke = s * 0.07f
            for (i in 0..2) {
                val y = s * (0.72f + i * 0.11f)
                val x0 = s * (0.12f + (i % 2) * 0.08f)
                drawLine(palette.cloudDark, Offset(x0, y), Offset(x0 + s * 0.68f, y), stroke, StrokeCap.Round)
            }
        }
        Sky.DRIZZLE, Sky.RAIN, Sky.FREEZING -> {
            drawCloud(Offset(s * 0.06f, 0f), s * 0.88f, if (sky == Sky.RAIN) palette.cloudDark else palette.cloudLight)
            val heavy = code in listOf(65, 82, 63, 81)
            val drops = if (sky == Sky.DRIZZLE) 3 else if (heavy) 4 else 3
            for (i in 0 until drops) {
                val x = s * (0.26f + i * (0.5f / (drops - 1).coerceAtLeast(1)))
                val y = s * 0.66f + (i % 2) * s * 0.06f
                if (sky == Sky.DRIZZLE) {
                    drawCircle(palette.rain, s * 0.045f, Offset(x, y + s * 0.06f))
                } else {
                    drawLine(palette.rain, Offset(x, y), Offset(x - s * 0.06f, y + s * 0.2f), s * 0.07f, StrokeCap.Round)
                }
            }
            if (sky == Sky.FREEZING) drawFlake(Offset(s * 0.78f, s * 0.86f), s * 0.11f, palette.snow)
        }
        Sky.SNOW -> {
            drawCloud(Offset(s * 0.06f, 0f), s * 0.88f, palette.cloudLight)
            drawFlake(Offset(s * 0.3f, s * 0.78f), s * 0.11f, palette.snow)
            drawFlake(Offset(s * 0.56f, s * 0.86f), s * 0.11f, palette.snow)
            drawFlake(Offset(s * 0.8f, s * 0.74f), s * 0.09f, palette.snow)
        }
        Sky.THUNDER -> {
            drawCloud(Offset(s * 0.06f, 0f), s * 0.88f, palette.cloudDark)
            val bolt = Path().apply {
                moveTo(s * 0.54f, s * 0.5f)
                lineTo(s * 0.36f, s * 0.78f)
                lineTo(s * 0.5f, s * 0.78f)
                lineTo(s * 0.42f, s * 1.0f)
                lineTo(s * 0.68f, s * 0.68f)
                lineTo(s * 0.54f, s * 0.68f)
                lineTo(s * 0.64f, s * 0.5f)
                close()
            }
            drawPath(bolt, palette.bolt)
            drawLine(palette.rain, Offset(s * 0.26f, s * 0.7f), Offset(s * 0.21f, s * 0.86f), s * 0.06f, StrokeCap.Round)
            drawLine(palette.rain, Offset(s * 0.8f, s * 0.68f), Offset(s * 0.75f, s * 0.84f), s * 0.06f, StrokeCap.Round)
        }
    }
} // drawSky

private fun DrawScope.drawSun(path: Path, topLeft: Offset, size: Float, rotation: Float, color: Color) {
    translate(topLeft.x, topLeft.y) {
        rotate(rotation, pivot = Offset(size / 2, size / 2)) {
            scale(size, size, pivot = Offset.Zero) { drawPath(path, color) }
        }
    }
} // drawSun

private fun DrawScope.drawMoon(topLeft: Offset, size: Float, color: Color) {
    val full = Path().apply { addOval(Rect(topLeft, Size(size, size))) }
    val cut = Path().apply {
        addOval(Rect(Offset(topLeft.x + size * 0.38f, topLeft.y - size * 0.18f), Size(size, size)))
    }
    val crescent = Path().apply { op(full, cut, PathOperation.Difference) }
    drawPath(crescent, color)
}

private fun DrawScope.drawCloud(topLeft: Offset, width: Float, color: Color) {
    val height = width * 0.62f
    translate(topLeft.x, topLeft.y) {
        drawCircle(color, height * 0.36f, Offset(width * 0.28f, height * 0.6f))
        drawCircle(color, height * 0.48f, Offset(width * 0.55f, height * 0.48f))
        drawCircle(color, height * 0.32f, Offset(width * 0.8f, height * 0.66f))
        drawRoundRect(
            color,
            topLeft = Offset(width * 0.1f, height * 0.6f),
            size = Size(width * 0.82f, height * 0.38f),
            cornerRadius = CornerRadius(height * 0.19f),
        )
    }
} // drawCloud

private fun DrawScope.drawFlake(centre: Offset, radius: Float, color: Color) {
    for (i in 0 until 3) {
        rotate(i * 60f, pivot = centre) {
            drawLine(color, Offset(centre.x, centre.y - radius), Offset(centre.x, centre.y + radius), radius * 0.32f, StrokeCap.Round)
        }
    }
} // drawFlake

/** Moon phase disc: [phase] 0 is new, 0.5 is full. */
@Composable
fun MoonPhase(phase: Double, southern: Boolean, modifier: Modifier = Modifier) {
    val shade = if (LocalAppColors.current.isDark) Color(0xFF2A2C33) else Color(0xFFCFD3DB)
    Canvas(modifier) {
        val radius = size.minDimension / 2
        val centre = Offset(size.width / 2, size.height / 2)
        drawCircle(shade, radius, centre)
        // Cosine of the phase angle: 1 at new moon, -1 at full moon.
        val k = kotlin.math.cos(2 * Math.PI * phase).toFloat()
        val waxing = phase < 0.5
        val lit = litMoonPath(centre, radius, waxing, k)
        scale(if (southern) -1f else 1f, 1f, pivot = centre) {
            drawPath(lit, MoonCream)
        }
        drawCircle(MoonCream.copy(alpha = 0.35f), radius, centre, style = Stroke(radius * 0.04f))
    }
} // MoonPhase

/** The lit half of the moon disc: an outer semicircle joined to the terminator ellipse. */
private fun litMoonPath(centre: Offset, radius: Float, waxing: Boolean, k: Float): Path {
    val outer = Rect(centre.x - radius, centre.y - radius, centre.x + radius, centre.y + radius)
    val rx = radius * kotlin.math.abs(k)
    val inner = Rect(centre.x - rx, centre.y - radius, centre.x + rx, centre.y + radius)
    return Path().apply {
        if (waxing) {
            moveTo(centre.x, centre.y - radius)
            arcTo(outer, -90f, 180f, false)
            arcTo(inner, 90f, if (k > 0) -180f else 180f, false)
        } else {
            moveTo(centre.x, centre.y + radius)
            arcTo(outer, 90f, 180f, false)
            arcTo(inner, -90f, if (k > 0) -180f else 180f, false)
        }
        close()
    }
}
