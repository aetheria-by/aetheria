package dev.aetheria.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.util.Log
import android.widget.Toast
import dev.aetheria.BuildConfig
import dev.aetheria.L
import dev.aetheria.R
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import kotlin.coroutines.coroutineContext

/** A GitHub release with its APK download. */
data class Release(val version: String, val notes: String, val apkUrl: String, val size: Long, val pageUrl: String)

/** Self-update from GitHub Releases of the Aetheria repository
 * (aetheria-by/aetheria). A release only counts when it carries a signed
 * APK asset; Android only accepts it if it is signed with the same key as
 * the installed app.
 */
object Updater {
    const val REPO = "aetheria-by/aetheria"
    val currentVersion: String get() = BuildConfig.VERSION_NAME

    const val REPO_URL = "https://github.com/$REPO"

    private const val RELEASES_URL = "https://api.github.com/repos/$REPO/releases?per_page=100"

    /**
     * Release tags that must never be offered as updates, even though the
     * numeric comparison treats them as newer than the current build:
     * 13.8.141 is an obsolete build whose version number is higher than
     * 13.8 and 13.8.1, so [isNewer] alone would always pick it.
     */
    private val IGNORED_RELEASE_TAGS = setOf("13.8.141")

    /** Plain dotted version, optional pre-release suffix; no path characters. */
    private val VERSION_SHAPE = Regex("""\d+(\.\d+)*(-[0-9A-Za-z.-]+)?""")

    private const val CONNECT_TIMEOUT_MS = 15_000
    /** Hard ceiling for a downloaded APK (the app is ~20 MB); see pump. */
    private const val MAX_APK_BYTES = 256L * 1024 * 1024
    private const val READ_TIMEOUT_MS = 30_000

    /**
     * Progress value emitted by [download] when the total size is unknown
     * (no Content-Length and `Release.size` is 0): the dialog shows an
     * indeterminate indicator instead of a 0% that never moves. Any
     * negative value means "unknown"; determinate progress is always 0..1.
     */
    const val PROGRESS_INDETERMINATE = -1f

    /** How many pages of the releases list to scan for a usable release. */
    private const val MAX_RELEASE_PAGES = 10
    /** Attempts per page fetch (1 retry) and the pause between them. */
    private const val FETCH_ATTEMPTS = 2
    private const val RETRY_BACKOFF_MS = 1_000L

    /**
     * An HTTP error from the GitHub API. [rateLimited] (403/429) gets its own
     * message in the UI; [retryable] (403/429/5xx) is worth one retry.
     */
    class GithubHttpException(val status: Int, message: String) : IOException(message) {
        val rateLimited: Boolean get() = status == 403 || status == 429
        val retryable: Boolean get() = rateLimited || status in 500..599
    }

    /**
     * Install outcomes reported by [InstallReceiver] (STATUS_SUCCESS,
     * STATUS_PENDING_USER_ACTION, or any failure status). The ViewModel
     * collects these to clear its "installing" state — the installer
     * reports asynchronously, long after [install] returned.
     */
    private val _installStatus = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val installStatus: SharedFlow<Int> = _installStatus.asSharedFlow()

    /** Called by [InstallReceiver] with the installer's final status. */
    fun reportInstallStatus(status: Int) {
        _installStatus.tryEmit(status)
    }

    /**
     * Hosts an update APK (and the release page) may come from. The
     * download URL arrives inside the releases JSON, so it is data,
     * not a constant: without this check any URL in that field —
     * http, another host, a lookalike — was downloaded and handed to
     * the installer. browser_download_url is on github.com and
     * redirects to the signed asset hosts below; every redirect hop
     * is checked against the same list (see [download]).
     */
    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

    /** True only for an https URL on an allowed GitHub host, with no userinfo and no odd port. */
    private fun isAllowedUpdateUrl(url: String): Boolean {
        val parsed = runCatching { URL(url) }.getOrNull() ?: return false
        return parsed.protocol == "https" &&
            parsed.host.lowercase() in ALLOWED_HOSTS &&
            parsed.userInfo == null &&
            (parsed.port == -1 || parsed.port == 443)
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        setRequestProperty("User-Agent", "Aetheria/${BuildConfig.VERSION_NAME}")
    }

    /**
     * Returns the newest usable release newer than the running build,
     * otherwise null. Reads the releases LIST (newest first) instead of
     * `/latest`, page by page until a usable release is found, and skips
     * every release that must not be offered:
     * drafts, pre-releases, releases marked obsolete in their name or
     * notes ("obsoleta/obsolete"), releases in [IGNORED_RELEASE_TAGS],
     * releases without a signed APK asset (e.g. the music-only release
     * 13.8.14, which carries no APK), and releases that are not newer
     * than the running build.
     */
    suspend fun check(): Release? = withContext(Dispatchers.IO) {
        // The list is ordered by creation date, not by version: the
        // first usable entry is not necessarily the greatest version
        // (a hotfix of an older line published later, a re-release).
        // Scan every page and keep the greatest usable version.
        var best: Release? = null
        for (page in 1..MAX_RELEASE_PAGES) {
            val releases = fetchReleasesPage(page) ?: break
            if (releases.length() == 0) break
            for (candidate in usableReleases(releases)) {
                val current = best
                if (current == null || compareVersions(candidate.version, current.version) > 0) {
                    best = candidate
                }
            }
        }
        best
    }

    /** One page of the releases list; null on 404 (no releases at all). Retries once on 403/429/5xx. */
    private suspend fun fetchReleasesPage(page: Int): JSONArray? {
        var lastError: GithubHttpException? = null
        repeat(FETCH_ATTEMPTS) { attempt ->
            try {
                return githubConnection(pageUrl(page)) { conn -> readReleases(conn) }
            } catch (e: GithubHttpException) {
                lastError = e
                if (!e.retryable || attempt == FETCH_ATTEMPTS - 1) throw e
                delay(RETRY_BACKOFF_MS)
            }
        }
        // Unreachable: the last attempt always returns or throws.
        throw lastError ?: IOException(L.s(R.string.d_update_http_error, 0))
    }

    /** The releases list URL for one page (newest first, 100 per page). */
    private fun pageUrl(page: Int): String = "$RELEASES_URL&page=$page"

    /** A connection to the GitHub API, with the versioned Accept header set. */
    private inline fun <T> githubConnection(url: String, block: (HttpURLConnection) -> T): T =
        withConnection(url) { conn ->
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            block(conn)
        }

    /** Opens [url], runs [block], and always disconnects — even when [block] throws. */
    private inline fun <T> withConnection(url: String, block: (HttpURLConnection) -> T): T {
        val conn = open(url)
        val result = runCatching { block(conn) }
        conn.disconnect()
        return result.getOrThrow()
    }

    /** Every usable release on one page of the list endpoint. A malformed
     *  entry is skipped, never allowed to abort the whole check. */
    private fun usableReleases(releases: JSONArray): List<Release> =
        (0 until releases.length()).mapNotNull { i ->
            releases.optJSONObject(i)?.let { json -> runCatching { toRelease(json) }.getOrNull() }
        }

    /** Reads the releases list; null on 404, throws on other HTTP errors. */
    private fun readReleases(conn: HttpURLConnection): JSONArray? {
        if (conn.responseCode == 404) return null
        if (conn.responseCode !in 200..299) throw GithubHttpException(
            conn.responseCode,
            L.s(R.string.d_update_http_error, conn.responseCode),
        )
        return JSONArray(conn.inputStream.use { it.readTextBounded(8388608) })
    }

    /** One release entry → [Release] when it is a usable update, null when it must be skipped. */
    private fun toRelease(json: org.json.JSONObject): Release? {
        if (json.optBoolean("draft")) return null
        if (json.optBoolean("prerelease")) return null
        val version = json.optString("tag_name").removePrefix("v").removePrefix("V")
        // The version ends up in the downloaded file's name: anything
        // that is not a plain dotted version (path separators, "..")
        // is rejected here, never reaching the filesystem.
        if (!VERSION_SHAPE.matches(version) || version in IGNORED_RELEASE_TAGS) return null
        // "Obsolete" has no GitHub flag: a release that says so in its name
        // or notes is skipped the same way.
        val titleAndNotes = json.optString("name") + "\n" + json.optString("body")
        if (titleAndNotes.contains("obsolet", ignoreCase = true)) return null
        val assets = json.optJSONArray("assets") ?: return null
        val apks = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
            .filter { it.optString("name").endsWith(".apk", ignoreCase = true) }
        // Prefer the signed release APK: a release can also carry the
        // debug APK (same version, debug key), and installing that over
        // the release build fails (signature mismatch). A release with
        // only a debug APK does not count as an update at all — offering
        // it would repeat the failure this preference exists to prevent.
        val apk = apks.firstOrNull { !it.optString("name").contains("debug", ignoreCase = true) }
            ?: return null
        if (!isNewer(version, currentVersion)) return null
        val apkUrl = apk.optString("browser_download_url")
            .takeIf { isAllowedUpdateUrl(it) } ?: return null
        // The declared size is the download's contract (progress,
        // truncation check): a missing/absurd one is not usable.
        val apkSize = apk.optLong("size")
        if (apkSize <= 0 || apkSize > MAX_APK_BYTES) return null
        val release = Release(
            version = version,
            notes = plainText(json.optString("body")),
            apkUrl = apkUrl,
            size = apkSize,
            // The page URL is opened in the browser: same allowlist,
            // falling back to the repository page.
            pageUrl = json.optString("html_url").takeIf { isAllowedUpdateUrl(it) } ?: REPO_URL,
        )
        return release
    }

    /** Markdown → plain text: strip the formatting, keep the bullets. */
    private val MARKDOWN_CLEANUPS = listOf(
        Regex("""^#{1,6}\s*""") to "",
        Regex("""^[-*+]\s+""") to "• ",
        Regex("""\*\*|__|`""") to "",
        Regex("""(?<![\w*])\*(?!\s)([^*]+?)\*(?!\w)""") to "$1",
        Regex("""\[([^\]]+)]\([^)]*\)""") to "$1",
    )

    /** Release notes are Markdown; show them as plain text with bullets. */
    private fun plainText(md: String): String {
        val cleaned = md.lines().map { rawLine ->
            MARKDOWN_CLEANUPS.fold(rawLine.trim()) { line, (pattern, replacement) ->
                line.replace(pattern, replacement)
            }
        }.joinToString("\n")
        return cleaned.replace(Regex("\n{3,}"), "\n\n").trim()
    }

    /**
     * Compares dotted versions numerically (1.10.0 > 1.9.2). A build with
     * a pre-release suffix ("-beta", "-rc1") is never newer than
     * anything: it is a beta, not a stable update, so it is never
     * offered — even when its numbers are higher ("13.8.119-beta" over
     * "13.8.118"). Without this guard the numeric comparison alone
     * would offer it, because the suffix is only compared when the
     * numbers tie. A stable build is still newer than the beta of the
     * same numbers ("13.8.119" over "13.8.119-beta"), so a user on a
     * beta still gets the stable release.
     */
    fun isNewer(candidate: String, current: String): Boolean {
        if (isPrerelease(candidate)) return false
        val cmp = compareVersions(candidate, current)
        if (cmp != 0) return cmp > 0
        return isPrerelease(current) && !isPrerelease(candidate)
    }

    /** Numeric dotted-version comparison: negative/zero/positive as [a] is older/equal/newer than [b]. */
    private fun compareVersions(a: String, b: String): Int {
        val pa = versionParts(a)
        val pb = versionParts(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }

    /** "1.10.0-beta" → [1, 10, 0]; non-numeric segments count as 0. The suffix itself is dropped here — [isNewer] compares it separately. */
    private fun versionParts(v: String): List<Int> =
        v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }

    /** True when the version carries a pre-release suffix ("-beta", "-rc1", …). */
    private fun isPrerelease(v: String): Boolean = '-' in v

    suspend fun download(context: Context, release: Release, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            // A unique name per attempt: a second install (or a retry) must
            // never share — or delete — the file another download is writing.
            // The version is sanitised and the result verified inside
            // [dir]: a crafted version must never traverse out of it.
            val safeVersion = release.version.replace(Regex("[^0-9A-Za-z._-]"), "_")
            val file = File(dir, "aetheria-$safeVersion-${System.nanoTime()}.apk")
            if (file.canonicalFile.parentFile != dir.canonicalFile) {
                throw IOException(L.s(R.string.d_update_download_failed, 0))
            }
            try {
                downloadInto(release, file, onProgress)
            } catch (e: Exception) {
                // No partial APK is left behind on any failure —
                // HTTP error, bad redirect, oversize body, or
                // cancellation mid-stream.
                runCatching { file.delete() }
                throw e
            }
            validateDownload(dir, file, file.length(), release.size)
            file
        }

    /** Follows validated redirects and streams the APK into [file]. */
    private suspend fun downloadInto(release: Release, file: File, onProgress: (Float) -> Unit) {
        // Redirects are followed by hand, validating every hop:
        // instanceFollowRedirects would happily leave the allowed
        // hosts (github.com → signed asset host is the one real
        // hop), and the starting URL is re-checked here too, not
        // only when the release was parsed.
        var url = release.apkUrl
        var copied = -1L
        var hops = 0
        while (copied < 0) {
            if (!isAllowedUpdateUrl(url)) {
                throw IOException(L.s(R.string.d_update_download_failed, 0))
            }
            val redirect = withConnection(url) { conn ->
                conn.instanceFollowRedirects = false
                when {
                    conn.responseCode in 300..399 -> conn.getHeaderField("Location")
                    conn.responseCode in 200..299 -> {
                        // The body must be exactly the declared asset:
                        // a Content-Length disagreeing with
                        // release.size means this is not that asset.
                        val declared = conn.contentLengthLong
                        if (declared > 0 && declared != release.size) {
                            throw IOException(L.s(R.string.d_update_download_failed, 0))
                        }
                        copied = copyBody(conn, file, release.size, onProgress)
                        null
                    }
                    else -> throw IOException(
                        L.s(R.string.d_update_download_failed, conn.responseCode),
                    )
                }
            }
            if (copied >= 0) break
            if (redirect.isNullOrBlank() || ++hops > 5) {
                throw IOException(L.s(R.string.d_update_download_failed, 0))
            }
            // A relative Location resolves against the current URL;
            // the loop then re-validates the absolute result.
            url = runCatching { URL(URL(url), redirect).toString() }.getOrNull()
                ?: throw IOException(L.s(R.string.d_update_download_failed, 0))
        }
        if (copied != release.size) throw IOException(L.s(R.string.m_err_generic))
    }

    /**
     * Rejects an empty or truncated download instead of handing a partial
     * APK to the installer (which would sit on "installing" forever). The
     * bad file is deleted, and APKs from previous attempts are cleaned up
     * once this one is known good.
     */
    private fun validateDownload(dir: File, file: File, copied: Long, expected: Long) {
        if (copied <= 0 || !file.exists() || file.length() != copied ||
            (expected > 0 && copied != expected)
        ) {
            runCatching { file.delete() }
            throw IOException(L.s(R.string.m_err_generic))
        }
        dir.listFiles()
            ?.filter { it != file && it.name.startsWith("aetheria-") && it.name.endsWith(".apk") }
            ?.forEach { runCatching { it.delete() } }
    }

    /** Streams the response body into [file], reporting progress. Returns the bytes copied. */
    private suspend fun copyBody(conn: HttpURLConnection, file: File, total: Long, onProgress: (Float) -> Unit): Long =
        conn.inputStream.use { input ->
            file.outputStream().use { out ->
                pump(input, out, total, onProgress)
            }
        }

    /** Copies [input] to [out] with progress reports; returns the bytes copied. */
    private suspend fun pump(input: java.io.InputStream, out: java.io.OutputStream, total: Long, onProgress: (Float) -> Unit): Long {
        val buffer = ByteArray(64 * 1024)
        var done = 0L
        // No total to measure against (no Content-Length and release.size
        // is 0): report indeterminate once, so the dialog animates instead
        // of sitting at 0% while bytes are actually flowing. Without this
        // the branch below never fires and progress stays at its initial 0.
        if (total <= 0) onProgress(PROGRESS_INDETERMINATE)
        while (true) {
            coroutineContext.ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
            done += read
            // A body that outgrows its declared size (or any sane APK)
            // is not the release: stop instead of filling the disk.
            if ((total > 0 && done > total) || done > MAX_APK_BYTES) {
                throw IOException(L.s(R.string.m_err_generic))
            }
            if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
        }
        return done
    }

    /** Per-app install permission on Android 8+; older versions use the global "Unknown sources" switch. */
    fun canInstall(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 26) return true
        return context.packageManager.canRequestPackageInstalls()
    }

    /** Opens the system's "install unknown apps" page for this app. */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val uri = Uri.parse("package:${context.packageName}")
        val intent = Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Hands the APK to the system installer; it shows its own confirmation screen. */
    suspend fun install(context: Context, apk: File) = withContext(Dispatchers.IO) {
        if (!apk.exists() || apk.length() <= 0) throw IOException(L.s(R.string.m_err_generic))
        val installer = context.packageManager.packageInstaller
        val sessionId = installer.createSession(sessionParams(context))
        try {
            commitSession(installer, sessionId, apk, context)
        } catch (e: Exception) {
            // A failed write/commit must not leave an orphaned session behind.
            runCatching { installer.abandonSession(sessionId) }
            throw e
        }
    }

    /** Writes the APK into the session and commits it. */
    private fun commitSession(installer: PackageInstaller, sessionId: Int, apk: File, context: Context) =
        installer.openSession(sessionId).use { session ->
            writeApk(session, apk)
            session.commit(statusIntent(context, sessionId).intentSender)
        }

    /** Full-install session for this app; Android 12+ needs no user action to start it. */
    private fun sessionParams(context: Context): PackageInstaller.SessionParams =
        PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= 31) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }

    /** Streams the APK into the install session and flushes it to storage. */
    private fun writeApk(session: PackageInstaller.Session, apk: File) =
        apk.inputStream().use { input ->
            session.openWrite("base.apk", 0, apk.length()).use { out ->
                input.copyTo(out)
                session.fsync(out)
            }
        }

    /** The broadcast the installer fires with the install result. */
    private fun statusIntent(context: Context, sessionId: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            sessionId,
            Intent(context, InstallReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
        )
}

/** Listens for installer status and shows the system's confirmation dialog when needed. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = pendingUserAction(intent) ?: return
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Updater.reportInstallStatus(status)
            // Every remaining status is a failure: STATUS_FAILURE and its
            // ABORTED/BLOCKED/CONFLICT/INCOMPATIBLE/INVALID/STORAGE
            // variants (and any unknown/missing status). Handling only
            // STATUS_FAILURE swallowed the rest silently while the dialog
            // kept saying "installing" forever: log it, tell the user,
            // and let the ViewModel clear that state.
            else -> {
                Log.w("Updater", "Install failed ($status): ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                Toast.makeText(
                    context,
                    L.s(R.string.m_update_failed, L.s(R.string.m_unknown_error)),
                    Toast.LENGTH_LONG,
                ).show()
                Updater.reportInstallStatus(status)
            }
        }
    }

    /** The confirmation intent the installer attached, or null. */
    private fun pendingUserAction(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
}
