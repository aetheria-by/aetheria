@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.widget

import android.graphics.Bitmap
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import android.graphics.Paint
import kotlin.math.PI
import android.graphics.Path
import kotlin.math.sin
import android.graphics.RectF
import kotlin.math.cos
import android.util.LruCache
import kotlin.math.abs

/**
 * Bitmaps for the astronomy widgets. RemoteViews can't host a Compose Canvas,
 * so the sun arc and the moon phase disc are drawn here with android.graphics.
 *
 * Masks are drawn in white with varying alpha and meant to be tinted with a
 * theme colour through ColorFilter.tint, so they follow light/dark and
 * Material You on the launcher.
 */
object WidgetArt {
    /** Bitmap cache, sized in bytes: a sun-arc bitmap runs to ~1 MB and the travelled arc is cached per progress bucket, so a count-based cap could hold tens of MB. */
    private val bitmaps = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private inline fun cached(key: String, make: () -> Bitmap): Bitmap =
        bitmaps.get(key) ?: make().also { bitmaps.put(key, it) }

    private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
    private fun strokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; style = Paint.Style.STROKE; strokeWidth = width
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    private const val MOON_DISC = 0xFFE8E4D8.toInt()

    /** Lit disc for the current moon phase: [phase] 0 is new, 0.5 is full. Colours are fixed. */
    fun moonPhase(phase: Double, southern: Boolean, px: Int): Bitmap =
        cached(moonKey(phase, southern, px)) {
            val bitmap = createBitmap(px, px)
            val canvas = Canvas(bitmap)
            val radius = px / 2f * 0.96f
            val cx = px / 2f
            val cy = px / 2f
            canvas.drawCircle(cx, cy, radius, fillPaint(0x664A4E57)) // translucent shadow side
            val k = cos(2 * PI * phase).toFloat()
            val waxing = phase < 0.5
            val lit = litMoonPath(cx, cy, radius, waxing, k)
            if (southern) canvas.scale(-1f, 1f, cx, cy)
            canvas.drawPath(lit, fillPaint(MOON_DISC))
            canvas.drawCircle(cx, cy, radius, strokePaint(0x59E8E4D8, radius * 0.05f))
            bitmap
        }

    private fun moonKey(phase: Double, southern: Boolean, px: Int): String =
        "m${(phase * 200).toInt()}$southern$px"

    /** The lit half of the moon disc: an outer semicircle joined to the terminator ellipse. */
    private fun litMoonPath(cx: Float, cy: Float, radius: Float, waxing: Boolean, k: Float): Path {
        val outer = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val ellipseRx = radius * abs(k)
        val ellipse = RectF(cx - ellipseRx, cy - radius, cx + ellipseRx, cy + radius)
        return Path().apply {
            if (waxing) {
                moveTo(cx, cy - radius)
                arcTo(outer, -90f, 180f, false)
                arcTo(ellipse, 90f, if (k > 0) -180f else 180f, false)
            } else {
                moveTo(cx, cy + radius)
                arcTo(outer, 90f, 180f, false)
                arcTo(ellipse, -90f, if (k > 0) -180f else 180f, false)
            }
            close()
        }
    } // litMoonPath

    /**
     * Arc progress on a polar day (midnight sun): the sun never rises or
     * sets, so there is no sunrise→sunset range to map onto the arc.
     * Instead the dot follows the sun's real elevation — lowest at solar
     * midnight (either end of the arc), highest at solar noon (the top) —
     * so the fraction of the solar day since solar midnight maps 0 → 0.5
     * → 1. Polar night keeps progress -1f (track only): the sun really is
     * down all day. floorMod (not %) so a time before today's solar
     * midnight still lands in [0, 86400).
     */
    fun polarDayArcProgress(nowSec: Long, solarNoonSec: Long): Float {
        val sinceMidnight = Math.floorMod(nowSec - solarNoonSec + 43200L, 86400L)
        return (sinceMidnight / 86400f).coerceIn(0f, 1f)
    }

    /**
     * Daylight arc as two masks: the dashed track, and the travelled part +
     * sun dot. [progress] is 0 at sunrise, 1 at sunset; outside that range
     * only the track is drawn.
     */
    fun sunArc(progress: Float, w: Int, h: Int): Pair<Bitmap, Bitmap> {
        val bucket = (progress.coerceIn(-0.01f, 1.01f) * 100).toInt()
        val track = cached("st$w$h") {
            val bitmap = createBitmap(w, h)
            val canvas = Canvas(bitmap)
            val stroke = h * 0.045f
            val oval = arcOval(w, h, stroke)
            val dashed = strokePaint(0xFFFFFFFF.toInt(), stroke).apply {
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(stroke * 0.2f, stroke * 2.2f), 0f)
            }
            canvas.drawArc(oval, 180f, 180f, false, dashed)
            canvas.drawLine(0f, h - stroke / 2, w.toFloat(), h - stroke / 2, strokePaint(0x80FFFFFF.toInt(), stroke * 0.6f))
            bitmap
        }
        val travelled = cached("sf$w$h$bucket") {
            val bitmap = createBitmap(w, h)
            if (progress in 0f..1f) {
                val canvas = Canvas(bitmap)
                val stroke = h * 0.045f
                val oval = arcOval(w, h, stroke)
                canvas.drawArc(oval, 180f, 180f * progress, false, strokePaint(0xFFFFFFFF.toInt(), stroke * 1.4f))
                val angle = PI * (1 - progress)
                val sunX = oval.centerX() + oval.width() / 2 * cos(angle).toFloat()
                val sunY = oval.bottom - oval.height() * sin(angle).toFloat()
                canvas.drawCircle(sunX, sunY, h * 0.1f, fillPaint(0xFFFFFFFF.toInt()))
            }
            bitmap
        }
        return track to travelled
    }

    private fun arcOval(w: Int, h: Int, stroke: Float): RectF {
        val pad = h * 0.12f
        return RectF(pad, pad, w - pad, (h - stroke) * 2 - pad)
    }
}
