package dev.aetheria.ui.map
import dev.aetheria.data.readBytesBounded
import dev.aetheria.data.safeLong

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.os.Looper
import android.os.Handler
import androidx.collection.MutableLongObjectMap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import dev.aetheria.BuildConfig
import dev.aetheria.data.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.io.File
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import java.io.IOException
import kotlinx.coroutines.launch
import java.net.URL
import java.net.HttpURLConnection
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicBoolean

internal val MAP_USER_AGENT = "Aetheria/${BuildConfig.VERSION_NAME} (+${Updater.REPO_URL})"

/** One raster XYZ tile set. [dir] is the folder name inside the disk cache;
 * [template] uses {s} (subdomain a-d), {z}, {x}, {y}. */
class TileSource(
    val id: Int, val dir: String,
    val minZoom: Int, val maxZoom: Int,
    val opaque: Boolean, val maxAgeMs: Long,
    private val template: String,
    /** Added to the camera zoom before flooring to pick a tile level; higher means sharper and more tiles. */
    val zoomBias: Double = 0.35,
) {
    fun url(z: Int, x: Int, y: Int): String {
        val host = SUBDOMAINS[(x + y).mod(SUBDOMAINS.size)]
        return template
            .replace("{s}", host)
            .replace("{z}", z.toString())
            .replace("{x}", x.toString())
            .replace("{y}", y.toString())
    }

    companion object {
        private const val DAY_MS = 24L * 3600 * 1000
        private val nextRadarId = AtomicInteger(16)
        private val radarSets = HashMap<String, TileSource>()

        /**
         * One RainViewer radar frame. RainViewer only renders up to zoom 7 (higher
         * levels return a "zoom not supported" placeholder), so [maxZoom] is 7 and
         * the map overscales above that. Colour scheme 2 (Universal Blue),
         * smoothing on, snow colours on.
         */
        @Synchronized
        fun radar(host: String, path: String): TileSource {
            val existing = radarSets[path]
            if (existing != null) return existing
            val created = TileSource(
                id = nextRadarId.getAndIncrement(),
                dir = "radar/" + path.trimEnd('/').substringAfterLast('/'),
                minZoom = 0, maxZoom = 7, opaque = false, maxAgeMs = 6 * 3600 * 1000L,
                template = "$host$path/256/{z}/{x}/{y}/2/1_1.png",
            )
            radarSets[path] = created
            return created
        }

        private val SUBDOMAINS = arrayOf("a", "b", "c", "d")

        val CartoLight = TileSource(
            id = 1, dir = "carto-light", minZoom = 0, maxZoom = 20,
            opaque = true, maxAgeMs = 30 * DAY_MS,
            template = "https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}@2x.png",
        )
        val CartoDark = TileSource(
            id = 2, dir = "carto-dark", minZoom = 0, maxZoom = 20,
            opaque = true, maxAgeMs = 30 * DAY_MS,
            template = "https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}@2x.png",
        )

        /** Standard OpenStreetMap tiles: the keyless fallback while CARTO only serves
         * "API key required" watermarks. Follows the OSM tile usage policy:
         * identifying User-Agent, local caching, no bulk prefetching, visible
         * attribution. 256 px only, so a slightly higher zoom bias keeps it crisp. */
        val Osm = TileSource(
            id = 3, dir = "osm", minZoom = 0, maxZoom = 19,
            opaque = true, maxAgeMs = 7 * DAY_MS,
            template = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
            zoomBias = 0.5,
        )
    }

    fun key(z: Int, x: Int, y: Int): Long =
        y.toLong() or (x.toLong() shl 17) or (z.toLong() shl 34) or (id.toLong() shl 39)
}

/** Decoded tiles in a byte-bounded LRU keyed by [TileSource.key]; lookups never box. */
internal class TileMemoryCache(private val maxBytes: Long) {
    private data class Entry(val image: ImageBitmap, val bytes: Int, var stamp: Long)

    private val entries = MutableLongObjectMap<Entry>()
    private var usedBytes = 0L

    @Synchronized fun contains(key: Long): Boolean = entries.containsKey(key)

    @Synchronized fun get(tileKey: Long): ImageBitmap? {
        val entry = entries[tileKey] ?: return null
        entry.stamp = ++clock
        return entry.image
    }

    @Synchronized fun put(key: Long, image: ImageBitmap, bytes: Int) {
        entries.put(key, Entry(image, bytes, ++clock))?.let { usedBytes -= it.bytes }
        usedBytes += bytes
        evict(maxBytes)
    }

    @Synchronized fun trimTo(fraction: Float) = evict((maxBytes * fraction).toLong())

    /** Evicts least-recently-used tiles. Bitmaps are simply dropped (not
     * recycle()d): a frame still being rendered may hold a reference, and the
     * native allocation is freed by the GC. */
    private fun evict(limit: Long): Int {
        var evicted = 0
        while (usedBytes > limit && entries.isNotEmpty()) {
            entries.remove(oldestKey())?.let { usedBytes -= it.bytes }
            evicted++
        }
        return evicted
    }

    private fun oldestKey(): Long {
        var key = 0L
        var stamp = Long.MAX_VALUE
        entries.forEach { k, e ->
            if (e.stamp < stamp) {
                key = k
                stamp = e.stamp
            }
        }
        return key
    }

    private var clock = 0L
}

/** Loads tiles from memory → disk (cacheDir/map-tiles) → network. Network
 * requests run on at most [MAX_WORKERS] workers, highest priority first.
 * Callers mark the tiles they need during a draw pass ([request]) and finish
 * with [endPass], which cancels whatever wasn't asked for again. */
object TileLoader {
    private const val MAX_WORKERS = 6
    private const val DISK_CAP_BYTES = 50L * 1024 * 1024
    /** A .tmp older than this was left by a dead process, not a live write. */
    private const val TMP_ORPHAN_MS = 60_000L
    private const val FAIL_BACKOFF_MS = 30_000L
    private const val CARTO_RECHECK_MS = 7L * 24 * 3600 * 1000
    private const val TILE_BYTES = 256 * 256 * 4

    /** Bumped on the main thread (coalesced) whenever a tile arrives; read it in draw to repaint. */
    val version = mutableIntStateOf(0)

    private val heapBytes = Runtime.getRuntime().maxMemory()
    private val baseCache = TileMemoryCache(minOf(heapBytes / 10, 40L * 1024 * 1024))
    private val overlayBytes = minOf(heapBytes / 7, 48L * 1024 * 1024)
    private val overlayCache = TileMemoryCache(overlayBytes)

    /** Overlay tiles (256 px ARGB) that fit comfortably in memory; bounds radar preloading. */
    val overlayTileCapacity: Int get() = (overlayBytes * 8 / 10 / TILE_BYTES).toInt()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val diskIo = Dispatchers.IO.limitedParallelism(4)
    private val wakeUp = Channel<Unit>(Channel.CONFLATED)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bumpScheduled = AtomicBoolean(false)

    private class Pending(val key: Long, val source: TileSource, val z: Int, val x: Int, val y: Int) {
        @Volatile var cancelled = false
        @Volatile var priority = 0
        @Volatile var pass = 0
        @Volatile var connection: HttpURLConnection? = null
        var queued = false
        var sequence = 0L
    }

    private val guard = Any()
    private val pending = MutableLongObjectMap<Pending>()
    private val failedAt = MutableLongObjectMap<Long>()
    private var pass = 0
    private var sequence = 0L
    private var diskWrites = 0

    private var cacheDir: File? = null
    private var prefs: android.content.SharedPreferences? = null

    /** True once CARTO answered with its "API key required" watermark (ETag
     * "wm-…"). Remembered for a week, then CARTO is tried again. While true
     * the map falls back to [TileSource.Osm]. */
    val cartoBlocked = mutableStateOf(false)

    /** The basemap to draw: CARTO Positron / Dark Matter, or OpenStreetMap when CARTO is unavailable. */
    fun basemap(dark: Boolean): TileSource {
        if (cartoBlocked.value) return TileSource.Osm
        return if (dark) TileSource.CartoDark else TileSource.CartoLight
    }

    fun init(appContext: Context) {
        if (cacheDir != null) return
        val dir = File(appContext.applicationContext.cacheDir, "map-tiles")
        cacheDir = dir
        val stored = appContext.applicationContext.getSharedPreferences("map", Context.MODE_PRIVATE)
        prefs = stored
        cartoBlocked.value = System.currentTimeMillis() - stored.safeLong("carto_blocked_at", 0L) < CARTO_RECHECK_MS
        repeat(MAX_WORKERS) { scope.launch { runWorker() } }
        scope.launch { pruneDisk(dir) }
    }

    private fun cacheFor(source: TileSource) = if (source.opaque) baseCache else overlayCache

    fun get(source: TileSource, z: Int, x: Int, y: Int): ImageBitmap? = cacheFor(source).get(source.key(z, x, y))

    fun isLoaded(source: TileSource, z: Int, x: Int, y: Int): Boolean = cacheFor(source).contains(source.key(z, x, y))

    /** Asks for a tile; a no-op if cached or already on its way. Lower [priority] loads first. */
    fun request(source: TileSource, z: Int, x: Int, y: Int, priority: Int) {
        val key = source.key(z, x, y)
        if (cacheFor(source).contains(key)) return
        val job = enqueue(key, source, z, x, y, priority) ?: return
        scope.launch(diskIo) { loadFromDisk(job) }
    }

    private fun enqueue(key: Long, source: TileSource, z: Int, x: Int, y: Int, priority: Int): Pending? = synchronized(guard) {
        val existing = pending[key]
        if (existing != null) {
            if (existing.pass != Int.MAX_VALUE) existing.pass = pass
            if (priority < existing.priority) existing.priority = priority
            return@synchronized null
        }
        val failed = failedAt[key]
        if (failed != null && System.currentTimeMillis() - failed < FAIL_BACKOFF_MS) return@synchronized null
        val created = Pending(key, source, z, x, y)
        created.priority = priority
        created.pass = pass
        pending[key] = created
        created
    }

    fun cancelAll() = synchronized(guard) {
        pending.forEachValue { it.cancelled = true; it.connection?.disconnect() }
        pending.clear()
    }

    /** Closes a draw pass: requests not renewed since the previous pass are cancelled. */
    fun endPass() = synchronized(guard) {
        // One pass of grace so a request made outside a draw isn't dropped immediately.
        val staleBefore = pass - 1
        pending.removeIf { _, r -> dropIfStale(r, staleBefore) }
        pass = staleBefore + 2
    }

    private fun dropIfStale(r: Pending, staleBefore: Int): Boolean {
        val drop = r.pass < staleBefore
        if (drop) {
            r.cancelled = true
            r.connection?.disconnect()
        }
        return drop
    }

    /** Frees memory while the map isn't on screen. */
    fun trimMemory() {
        baseCache.trimTo(0.5f)
        overlayCache.trimTo(0.25f)
    }

    private fun fileFor(job: Pending): File? =
        cacheDir?.let { File(it, "${job.source.dir}/${job.z}/${job.x}_${job.y}.png") }

    private fun loadFromDisk(job: Pending) {
        if (job.cancelled) return
        val file = fileFor(job)
        if (file != null && file.isFile) {
            val fresh = System.currentTimeMillis() - file.lastModified() < job.source.maxAgeMs
            val decoded = decodeFile(job, file)
            if (decoded && fresh) {
                complete(job)
                return
            }
            if (decoded) {
                // The stale tile is on screen now, so nobody will ask for it again:
                // refresh it in the background at low priority without tying it to draw passes.
                job.pass = Int.MAX_VALUE
                job.priority = 9
            }
        }
        synchronized(guard) {
            if (job.cancelled) return
            job.queued = true
            job.sequence = ++sequence
        }
        wakeUp.trySend(Unit)
    }

    private fun decodeFile(job: Pending, file: File): Boolean =
        try {
            val bytes = file.readBytes()
            if (decodeAndStore(job, bytes)) true else {
                // Bytes that no longer decode are corrupt, not stale: drop the
                // file so the next request downloads a fresh tile instead of
                // re-decoding garbage on every pass until it expires (30 days).
                // A read error leaves the file alone — it may still be good.
                file.delete()
                false
            }
        } catch (_: Exception) {
            false
        }

    private fun pickNext(): Pending? = synchronized(guard) {
        var best: Pending? = null
        pending.forEachValue { r ->
            if (r.queued && !r.cancelled && isBetter(r, best)) best = r
        }
        best?.queued = false
        if (best != null) wakeUp.trySend(Unit)
        return@synchronized best
    }

    private fun isBetter(r: Pending, best: Pending?): Boolean {
        if (best == null) return true
        if (r.priority != best.priority) return r.priority < best.priority
        return r.sequence < best.sequence
    }

    private suspend fun runWorker() {
        while (true) processOneOrWait()
    }

    private suspend fun processOneOrWait() {
        val job = pickNext()
        if (job == null) {
            wakeUp.receive()
            return
        }
        download(job)
    }

    private fun download(job: Pending) {
        if (job.cancelled) return
        val outcome = tryDownload(job)
        if (!outcome.succeeded) recordFailure(job)
        releaseConnection(job, outcome.conn, outcome.succeeded)
    }

    private data class DownloadOutcome(val conn: HttpURLConnection?, val succeeded: Boolean)

    private fun tryDownload(job: Pending): DownloadOutcome {
        var conn: HttpURLConnection? = null
        val succeeded = try {
            conn = openTileConnection(job)
            if (job.cancelled) return DownloadOutcome(conn, false)
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            checkCartoWatermark(job, conn)
            val bytes = conn.inputStream.use { it.readBytesBounded(4194304) }
            if (!decodeAndStore(job, bytes)) throw IOException("Undecodable tile")
            fileFor(job)?.let { writeTile(it, bytes) }
            complete(job)
            true
        } catch (_: Exception) {
            false
        }
        return DownloadOutcome(conn, succeeded)
    }

    private fun openTileConnection(job: Pending): HttpURLConnection {
        val conn = URL(job.source.url(job.z, job.x, job.y)).openConnection() as HttpURLConnection
        job.connection = conn
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        conn.setRequestProperty("User-Agent", MAP_USER_AGENT)
        return conn
    }

    private fun checkCartoWatermark(job: Pending, conn: HttpURLConnection) {
        if (job.source.id != 1 && job.source.id != 2) return
        val etag = conn.getHeaderField("ETag")?.trim('"', ' ', 'W', '/').orEmpty()
        if (!etag.startsWith("wm-")) return
        prefs?.edit()?.putLong("carto_blocked_at", System.currentTimeMillis())?.apply()
        mainHandler.post { cartoBlocked.value = true }
        // Watermarks may already sit in the disk cache from before; drop CARTO's folders.
        cacheDir?.let { d ->
            scope.launch {
                File(d, TileSource.CartoLight.dir).deleteRecursively()
                File(d, TileSource.CartoDark.dir).deleteRecursively()
            }
        }
        throw IOException("CARTO requires an API key")
    }

    private fun recordFailure(job: Pending) {
        if (job.cancelled) return
        synchronized(guard) { fail(job) }
    }

    private fun fail(job: Pending) {
        failedAt[job.key] = System.currentTimeMillis()
        pending.remove(job.key)
    }

    private fun releaseConnection(job: Pending, conn: HttpURLConnection?, succeeded: Boolean) {
        job.connection = null
        // On success the drained stream hands the socket back to the keep-alive
        // pool; only tear the connection down when something went wrong.
        if (!succeeded) conn?.disconnect()
    }

    private fun decodeAndStore(job: Pending, bytes: ByteArray): Boolean {
        val bitmap = decodeTile(job, bytes) ?: return false
        bitmap.prepareToDraw()
        cacheFor(job.source).put(job.key, bitmap.asImageBitmap(), bitmap.allocationByteCount)
        return true.also { notifyArrived() }
    }

    private fun decodeTile(job: Pending, bytes: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = if (job.source.opaque) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun complete(job: Pending) = synchronized(guard) {
        if (pending[job.key] === job) pending.remove(job.key)
        failedAt.remove(job.key)
    }

    private fun notifyArrived() {
        if (!bumpScheduled.compareAndSet(false, true)) return
        mainHandler.post { bumpScheduled.set(false); version.intValue++ }
    }

    private fun writeTile(file: File, bytes: ByteArray) {
        val written = try {
            writeTileUnchecked(file, bytes)
            true
        } catch (_: IOException) {
            false
        }
        if (written) maybePrune()
    }

    private fun writeTileUnchecked(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeBytes(bytes)
        publishTile(tmp, file)
    }

    private fun publishTile(tmp: File, file: File) {
        if (tmp.renameTo(file)) return
        file.delete()
        tmp.renameTo(file)
    }

    private fun maybePrune() {
        val root = cacheDir
        if (root != null && synchronized(guard) { ++diskWrites % 300 == 0 }) scope.launch { pruneDisk(root) }
    }

    /** Drops expired tiles, then the oldest ones until the cache is under [DISK_CAP_BYTES]. */
    private fun pruneDisk(root: File) {
        if (!root.isDirectory) return
        val now = System.currentTimeMillis()
        val kept = ArrayList<File>()
        root.walkBottomUp().forEach { f -> inspectFile(root, f, now, kept) }
        evictOldest(kept)
    }

    private fun inspectFile(root: File, f: File, now: Long, kept: MutableList<File>) {
        if (!f.isFile) {
            if (f != root && f.list()?.isEmpty() == true) f.delete()
            return
        }
        val radar = f.path.contains("${File.separator}radar${File.separator}")
        val maxAge = if (radar) 6 * 3600 * 1000L else 30L * 24 * 3600 * 1000
        if (f.name.endsWith(".tmp")) {
            // Only a stale .tmp is an orphan. Prune runs concurrently with
            // downloads, so a live write's .tmp may be seen here; a write
            // finishes in milliseconds, anything older than a minute is dead.
            // Deleting a live one made publishTile() drop the good cached tile
            // (renameTo fails -> file.delete()) and lose the new download.
            if (now - f.lastModified() > TMP_ORPHAN_MS) f.delete()
            return
        }
        if (now - f.lastModified() > maxAge) f.delete() else kept += f
    }

    private fun evictOldest(kept: MutableList<File>): Long {
        var total = kept.sumOf { it.length() }
        if (total <= DISK_CAP_BYTES) return total
        kept.sortBy { it.lastModified() }
        val target = DISK_CAP_BYTES * 9 / 10
        var index = 0
        while (index < kept.size && total > target) {
            val f = kept[index++]
            // Read the size BEFORE deleting: File.length() returns 0 once the
            // file is gone, so subtracting after delete() never shrank `total`
            // and the loop wiped the whole cache instead of trimming to 90 %.
            val size = f.length()
            f.delete()
            total -= size
        }
        return total
    }
}
