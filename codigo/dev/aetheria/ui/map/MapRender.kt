package dev.aetheria.ui.map

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import kotlin.math.floor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.cos
import kotlin.math.sin

/** Integer tile level drawn for the camera's fractional zoom (tiles shown at 0.78×–1.56× scale
 * for the default 0.35 bias; 0.71×–1.41× for the OSM 0.5 bias). */
internal fun tileZoomFor(camera: MapCamera, source: TileSource): Int {
    val level = floor(camera.zoom + source.zoomBias).toInt()
    return level.coerceIn(source.minZoom, source.maxZoom)
}

/** Walks every tile of [source] intersecting the viewport, handing [visit] its
 * wrapped x and its on-screen pixel rect. Edges are snapped so neighbouring
 * tiles share them exactly — no seams. */
internal inline fun forEachVisibleTile(
    camera: MapCamera, source: TileSource,
    visit: (z: Int, x: Int, y: Int, l: Int, t: Int, r: Int, b: Int) -> Unit,
) {
    if (!camera.hasSize()) return
    val w = camera.width
    val h = camera.height
    val z = tileZoomFor(camera, source)
    val n = 1 shl z
    val world = camera.worldSize
    val tilePx = world / n
    val originX = camera.x * world - w / 2.0
    val originY = camera.y * world - h / 2.0
    val firstTx = floor(originX / tilePx).toInt()
    val lastTx = floor((originX + w) / tilePx).toInt()
    val firstTy = floor(originY / tilePx).toInt().coerceAtLeast(0)
    val lastTy = floor((originY + h) / tilePx).toInt().coerceAtMost(n - 1)
    (firstTy..lastTy).forEach { ty -> visitRow(ty, firstTx, lastTx, tilePx, originX, originY, z, n, visit) }
}

private fun MapCamera.hasSize(): Boolean = width != 0 && height != 0

private inline fun visitRow(
    ty: Int,
    firstTx: Int,
    lastTx: Int,
    tilePx: Double,
    originX: Double,
    originY: Double,
    z: Int,
    n: Int,
    visit: (z: Int, x: Int, y: Int, l: Int, t: Int, r: Int, b: Int) -> Unit,
): Int {
    val top = floor(ty * tilePx - originY).toInt()
    val bottom = floor((ty + 1) * tilePx - originY).toInt()
    var visited = 0
    for (tx in firstTx..lastTx) {
        visit(
            z, tx.mod(n), ty,
            floor(tx * tilePx - originX).toInt(), top,
            floor((tx + 1) * tilePx - originX).toInt(), bottom,
        )
        visited++
    }
    return visited
}

private fun DrawScope.blit(
    img: androidx.compose.ui.graphics.ImageBitmap,
    src: IntOffset,
    srcSize: IntSize,
    dst: IntOffset,
    dstSize: IntSize,
    alpha: Float,
    colorFilter: ColorFilter?,
) {
    drawImage(img, src, srcSize, dst, dstSize, alpha, colorFilter = colorFilter)
}

/** Draws a tile layer. A missing tile is requested and covered by the nearest
 * cached ancestor (scaled up) or, when zooming out, by cached children. */
internal fun DrawScope.drawTiles(
    camera: MapCamera, source: TileSource,
    alpha: Float, priority: Int,
    colorFilter: ColorFilter? = null,
) {
    forEachVisibleTile(camera, source) { z, x, y, l, t, r, b -> drawOneTile(camera, source, z, x, y, l, t, r, b, alpha, priority, colorFilter) }
}

private fun DrawScope.drawOneTile(
    camera: MapCamera,
    source: TileSource,
    z: Int,
    x: Int,
    y: Int,
    l: Int,
    t: Int,
    r: Int,
    b: Int,
    alpha: Float,
    priority: Int,
    colorFilter: ColorFilter?,
) {
    val exact = TileLoader.get(source, z, x, y)
    if (exact != null) {
        blit(exact, IntOffset.Zero, IntSize(exact.width, exact.height), IntOffset(l, t), IntSize(r - l, b - t), alpha, colorFilter)
        return
    }
    TileLoader.request(source, z, x, y, priority)
    if (drawAncestor(camera, source, z, x, y, l, t, r, b, alpha, colorFilter)) return
    drawChildren(source, z, x, y, l, t, r, b, alpha, colorFilter)
}

/** Scaled-up cached ancestor covering this tile, or false when there is none. */
private fun DrawScope.drawAncestor(
    camera: MapCamera,
    source: TileSource,
    z: Int,
    x: Int,
    y: Int,
    l: Int,
    t: Int,
    r: Int,
    b: Int,
    alpha: Float,
    colorFilter: ColorFilter?,
): Boolean {
    var parentZoom = z - 1
    val floorZoom = maxOf(source.minZoom, z - 8)
    while (parentZoom >= floorZoom) {
        val depth = z - parentZoom
        val px = x shr depth
        val py = y shr depth
        val parent = TileLoader.get(source, parentZoom, px, py)
        if (parent != null) {
            val cells = 1 shl depth
            val cellW = parent.width / cells
            val cellH = parent.height / cells
            if (cellW > 0 && cellH > 0) {
                blit(
                    parent,
                    IntOffset((x - (px shl depth)) * cellW, (y - (py shl depth)) * cellH), IntSize(cellW, cellH),
                    IntOffset(l, t), IntSize(r - l, b - t), alpha, colorFilter,
                )
                return true
            }
        }
        parentZoom--
    }
    return false
}

/** Cached children covering the four quarters of this tile, when zooming out. */
private fun DrawScope.drawChildren(
    source: TileSource,
    z: Int,
    x: Int,
    y: Int,
    l: Int,
    t: Int,
    r: Int,
    b: Int,
    alpha: Float,
    colorFilter: ColorFilter?,
) {
    if (z + 1 > source.maxZoom) return
    val midX = (l + r) / 2
    val midY = (t + b) / 2
    for (cy in 0..1) for (cx in 0..1) drawChild(source, z, x, y, cx, cy, l, t, r, b, midX, midY, alpha, colorFilter)
}

private fun DrawScope.drawChild(
    source: TileSource,
    z: Int,
    x: Int,
    y: Int,
    cx: Int,
    cy: Int,
    l: Int,
    t: Int,
    r: Int,
    b: Int,
    midX: Int,
    midY: Int,
    alpha: Float,
    colorFilter: ColorFilter?,
) {
    val child = TileLoader.get(source, z + 1, x * 2 + cx, y * 2 + cy) ?: return
    val dl = if (cx == 0) l else midX
    val dt = if (cy == 0) t else midY
    val dr = if (cx == 0) midX else r
    val db = if (cy == 0) midY else b
    blit(child, IntOffset.Zero, IntSize(child.width, child.height), IntOffset(dl, dt), IntSize(dr - dl, db - dt), alpha, colorFilter)
}

/** Night version of the light OSM style: CSS-like invert + hue-rotate(180°),
 * dimmed so land goes near-black (OLED friendly) while water stays blue and
 * roads/labels stay legible. */
internal val DarkMapFilter: ColorFilter by lazy {
    // 180° hue rotation (luminance-preserving) over the inverted colour (255 - c).
    val hue = hueRotationMatrix(180f)
    val dim = 0.88f
    val offset = 255f * dim
    val matrix = ColorMatrix(
        floatArrayOf(
            -hue[0] * dim, -hue[1] * dim, -hue[2] * dim, 0f, offset,
            -hue[3] * dim, -hue[4] * dim, -hue[5] * dim, 0f, offset,
            -hue[6] * dim, -hue[7] * dim, -hue[8] * dim, 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    ColorFilter.colorMatrix(matrix)
}

/** Standard hue-rotation matrix (Rec. 709 luminance), as used by CSS
 * `hue-rotate()`. [degrees] is the rotation angle. */
private fun hueRotationMatrix(degrees: Float): FloatArray {
    val angle = Math.toRadians(degrees.toDouble())
    val cosA = cos(angle).toFloat()
    val sinA = sin(angle).toFloat()
    val lumR = 0.213f
    val lumG = 0.715f
    val lumB = 0.072f
    val matrix = floatArrayOf(
        lumR + cosA * (1 - lumR) - sinA * lumR,
        lumG - cosA * lumG - sinA * lumG,
        lumB - cosA * lumB + sinA * (1 - lumB),
        lumR - cosA * lumR + sinA * 0.143f,
        lumG + cosA * (1 - lumG) + sinA * lumG,
        lumB - cosA * lumB - sinA * 0.283f,
        lumR - cosA * lumR - sinA * (1 - lumR),
        lumG - cosA * lumG + sinA * lumG,
        lumB + cosA * (1 - lumB) + sinA * lumB,
    )
    return matrix
}

/** Requests the visible tiles of [source] without drawing them, e.g. upcoming radar frames. */
internal fun prefetchTiles(camera: MapCamera, source: TileSource, priority: Int) {
    forEachVisibleTile(camera, source) { z, x, y, _, _, _, _ -> TileLoader.request(source, z, x, y, priority) }
}

/** Tiles of [source] covering the viewport, counted. */
internal fun visibleTileCount(camera: MapCamera, source: TileSource): Int =
    countTiles(camera, source) { _, _, _ -> true }

/** Visible tiles of [source] that are not yet in memory. */
internal fun missingTiles(camera: MapCamera, source: TileSource): Int =
    countTiles(camera, source) { z, x, y -> !TileLoader.isLoaded(source, z, x, y) }

private inline fun countTiles(camera: MapCamera, source: TileSource, predicate: (z: Int, x: Int, y: Int) -> Boolean): Int {
    var count = 0
    forEachVisibleTile(camera, source) { z, x, y, _, _, _, _ ->
        if (predicate(z, x, y)) count++
    }
    return count
}

/** Places a child so the point ([ax], [ay]) of its bounds (fractions) sits on
 * the world point, shifted by [dy] px. The camera is read only during
 * placement, so panning never recomposes. The parent must fill the map
 * (children start at its top-left corner). */
internal fun Modifier.anchorAt(
    camera: MapCamera, wx: Double, wy: Double,
    ax: Float = 0.5f, ay: Float = 0.5f, dy: Float = 0f,
): Modifier = layout { measurable, constraints ->
    val placed = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(placed.width, placed.height) {
        val sx = camera.screenX(wx) - placed.width * ax
        val sy = camera.screenY(wy) - placed.height * ay + dy
        // Park far-off-screen children just outside the viewport to keep layer sizes sane.
        val cx = sx.coerceIn(-4f * placed.width - 64f, camera.width + 64f)
        val cy = sy.coerceIn(-4f * placed.height - 64f, camera.height + 64f)
        placed.place(cx.roundToInt(), cy.roundToInt())
    }
}
