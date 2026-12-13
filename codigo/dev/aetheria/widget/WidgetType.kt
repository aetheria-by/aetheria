package dev.aetheria.widget

import android.content.Context
import androidx.compose.ui.graphics.vector.ImageVector
import dev.aetheria.R
import android.graphics.Bitmap
import androidx.compose.ui.graphics.vector.VectorGroup
import android.graphics.Canvas
import androidx.compose.ui.graphics.vector.VectorPath
import android.graphics.Matrix
import androidx.compose.ui.graphics.vector.toPath
import android.graphics.Paint
import androidx.core.content.res.ResourcesCompat
import android.graphics.Path
import androidx.core.graphics.createBitmap
import android.graphics.Rect
import kotlin.math.ceil
import android.graphics.Typeface
import kotlin.math.max
import android.os.Build
import kotlin.math.min
import android.util.LruCache
import kotlin.math.sqrt
import androidx.compose.ui.graphics.asAndroidPath

/** Glance can't use font files, so big numbers are drawn into bitmaps with the same Google Sans Flex cut the app uses (weight, edges and optical size follow Appearance) and shown with Image. Bitmaps are white masks: tint them with a theme colour. A trailing "°" is drawn like the app's hero: smaller and raised. */
object ChunkyText {
    /** Cap on bitmap area in pixels; bigger numbers are drawn smaller and scaled up (~0.7 MB). */
    private const val MAX_AREA = 180_000

    private val faces = HashMap<String, Typeface?>()
    private val rendered = object : LruCache<String, Glyphs>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Glyphs): Int = value.bitmap.byteCount
    }

    /** One rendered number: its bitmap and its size in pixels. */
    class Glyphs(val bitmap: Bitmap, val widthPx: Float, val heightPx: Float)

    /** Axes matching [dev.aetheria.ui.theme.AppType] for a display-size number (hero uses Medium + shift). */
    private fun axesFor(settings: dev.aetheria.data.Settings, opsz: Int, weight: Int? = null): String {
        // Widgets draw bitmaps with Google Sans Flex; Space Grotesk and OpenDyslexic do not apply here.
        val wght = weight ?: 500
        val rond = if (settings.fontEdges == dev.aetheria.data.FontEdges.ROUNDED) 100 else 0
        return "'wght' $wght, 'wdth' 100, 'ROND' $rond, 'opsz' $opsz, 'slnt' 0"
    }

    /** A typeface with the axes baked in via Font.Builder (API 29+); null below that. */
    private fun typefaceFor(context: Context, axes: String): Typeface? = synchronized(faces) {
        faces.getOrPut(axes) { buildTypeface(context, axes) }
    }

    private fun buildTypeface(context: Context, axes: String): Typeface? {
        if (Build.VERSION.SDK_INT < 29) return null
        return runCatching {
            val font = android.graphics.fonts.Font.Builder(
                context.applicationContext.resources, R.font.google_sans_flex,
            ).setFontVariationSettings(axes).build()
            Typeface.CustomFallbackBuilder(android.graphics.fonts.FontFamily.Builder(font).build()).build()
        }.getOrNull()
    }

    private fun textPaint(context: Context, axes: String, sizePx: Float): Paint {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = sizePx
        }
        val baked = typefaceFor(context, axes)
        when {
            baked != null -> paint.typeface = baked
            Build.VERSION.SDK_INT >= 26 -> {
                paint.typeface = runCatching {
                    ResourcesCompat.getFont(context.applicationContext, R.font.google_sans_flex)
                }.getOrNull() ?: Typeface.DEFAULT_BOLD
                paint.fontVariationSettings = axes
            }
            else -> paint.typeface = Typeface.DEFAULT_BOLD
        }
        return paint
    }

    /** Renders [text] at [sizePx], shrinking to [maxWidthPx] when needed; [opsz] picks the optical size (display cut for big numbers, text cut for small ones). */
    fun render(context: Context, text: String, sizePx: Float, maxWidthPx: Float, opsz: Int): Glyphs {
        val settings = dev.aetheria.data.Prefs(context).settings.value
        val axes = axesFor(settings, opsz)
        val key = "$text|${sizePx.toInt()}|${maxWidthPx.toInt()}|$axes"
        rendered.get(key)?.let { return it }

        val hasDegree = text.endsWith("°") && text.length > 1
        val body = if (hasDegree) text.dropLast(1) else text
        val paint = textPaint(context, axes, sizePx)
        // The hero's tight tracking (-6 sp at 136 sp).
        val degreePaint = if (hasDegree) {
            textPaint(context, axesFor(settings, (opsz * 0.53f).toInt().coerceAtLeast(9), 400), sizePx * 0.53f)
        } else {
            null
        }

        fun measureBounds(): Pair<Rect, Float> {
            val bounds = Rect()
            paint.getTextBounds(body, 0, body.length, bounds)
            var extra = 0f
            if (degreePaint != null) {
                val degreeBounds = Rect()
                degreePaint.getTextBounds("°", 0, 1, degreeBounds)
                extra = paint.textSize * 0.03f + degreeBounds.width()
            }
            return bounds to extra
        }
        var (bounds, extra) = measureBounds()
        if (maxWidthPx > 0 && bounds.width() + extra > maxWidthPx) {
            val shrink = maxWidthPx / (bounds.width() + extra)
            paint.textSize *= shrink
            degreePaint?.let { it.textSize *= shrink }
            measureBounds().let { bounds = it.first; extra = it.second }
        }
        // A fixed top (digit height) so values of different lengths line up.
        val digit = Rect()
        paint.getTextBounds("0", 0, 1, digit)
        val pad = ceil(paint.textSize * 0.04f)
        val top = min(bounds.top, digit.top) - pad
        val bottom = max(bounds.bottom, 0) + pad
        val left = bounds.left - pad
        val right = bounds.right + extra + pad
        val width = right - left
        val height = bottom - top
        val scale = min(1f, sqrt(MAX_AREA / (width * height).coerceAtLeast(1f)))
        val bitmap = createBitmap(ceil(width * scale).toInt().coerceAtLeast(1), ceil(height * scale).toInt().coerceAtLeast(1))
        Canvas(bitmap).apply {
            scale(scale, scale)
            drawText(body, -left, -top, paint)
            if (degreePaint != null) {
                val degreeBounds = Rect()
                degreePaint.getTextBounds("°", 0, 1, degreeBounds)
                // Top of the degree sits on the digits' cap line, like the app's raised "°".
                drawText(
                    "°",
                    bounds.right - left + paint.textSize * 0.03f - degreeBounds.left,
                    -top + digit.top - degreeBounds.top,
                    degreePaint,
                )
            }
        }
        return Glyphs(bitmap, width, height).also { rendered.put(key, it) }
    }
} // ChunkyText

/** The rounded Material icons the app uses, as white masks for widgets. */
object WidgetSymbols {
    private val drawn = LruCache<String, Bitmap>(48)

    /** White mask of [icon] at [px] pixels, cached by icon name and size. */
    fun mask(icon: ImageVector, px: Int): Bitmap {
        val size = px.coerceIn(8, 192)
        val key = iconKey(icon, size)
        return drawn.get(key) ?: renderIcon(icon, size).also { drawn.put(key, it) }
    }

    private fun iconKey(icon: ImageVector, size: Int): String = "${icon.name}$size"

    private fun renderIcon(icon: ImageVector, px: Int): Bitmap {
        val bitmap = createBitmap(px, px)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        val matrix = Matrix().apply { setScale(px / icon.viewportWidth, px / icon.viewportHeight) }
        fun walk(group: VectorGroup) {
            for (node in group) when (node) {
                is VectorGroup -> walk(node)
                is VectorPath -> drawVectorPath(node, matrix, paint, canvas)
            }
        } // walk
        walk(icon.root)
        return bitmap
    }

    /** One vector path of an icon, scaled into the bitmap and filled white. */
    private fun drawVectorPath(node: VectorPath, matrix: Matrix, paint: Paint, canvas: Canvas) {
        val path: Path = node.pathData.toPath().asAndroidPath()
        path.fillType = if (node.pathFillType == androidx.compose.ui.graphics.PathFillType.EvenOdd) {
            Path.FillType.EVEN_ODD
        } else {
            Path.FillType.WINDING
        }
        path.transform(matrix)
        paint.alpha = (node.fillAlpha * 255).toInt().coerceIn(0, 255)
        canvas.drawPath(path, paint)
    }
}
