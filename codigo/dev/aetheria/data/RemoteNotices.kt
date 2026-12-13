package dev.aetheria.data

import dev.aetheria.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Remote notices: short messages the app shows on open, as a card — no
 * server, no account, no data sent, just a download like the photos and
 * the music. The app fetches one small JSON file on launch; when it
 * carries an active notice, the card appears. When the notice is removed
 * from the file (or the fix ships and the version range no longer
 * matches), the card stops appearing — no app update needed.
 *
 * The file does not exist yet, so nothing is shown: the mechanism stays
 * dormant until a notices.json is published. When one is needed, publish
 * it as an asset of release 13.8.115 (where the photos and the music
 * live) and the app picks it up on the next open.
 *
 * Format (notices.json):
 * {
 *   "notices": [
 *     {
 *       "id": "pills-open-umbral-13.8.119",
 *       "title": {"pt": "...", "en": "..."},
 *       "body": {"pt": "...", "en": "..."},
 *       "minVersionCode": 12,
 *       "maxVersionCode": 12
 *     }
 *   ]
 * }
 * title/body accept either a plain string (same in every language) or an
 * object keyed by language code ("pt", "en", "de", "es", "fr", "it", "nl",
 * "pl"). The device language wins; "pt" is the fallback, then "en", then
 * any value. min/maxVersionCode are optional: a notice only shows on
 * builds in that range, so a notice about a bug in one version never
 * shows again once the fix ships.
 */
data class RemoteNotice(
    val id: String,
    val title: String,
    val body: String,
    val minVersionCode: Int = 0,
    val maxVersionCode: Int = Int.MAX_VALUE,
)

object RemoteNotices {
    internal const val NOTICES_URL =
        "https://github.com/aetheria-by/aetheria/releases/download/13.8.115/notices.json"

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    /** Fetches the active notices; empty on any failure (no file, no network, malformed JSON). Never throws. */
    suspend fun fetch(): List<RemoteNotice> = withContext(Dispatchers.IO) {
        runCatching { fetchNotices() }.getOrDefault(emptyList())
    }

    private fun fetchNotices(): List<RemoteNotice> {
        val conn = (URL(NOTICES_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "Aetheria/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (conn.responseCode !in 200..299) return emptyList()
            val text = conn.inputStream.use { it.readTextBounded(262144) }
            return parse(text)
        } finally {
            conn.disconnect()
        }
    }

    /** Parses the notices file; a malformed entry is skipped, never aborts the whole list. */
    internal fun parse(text: String): List<RemoteNotice> {
        val arr = runCatching { JSONObject(text).optJSONArray("notices") }.getOrNull() ?: return emptyList()
        val lang = Locale.getDefault().language
        val versionCode = BuildConfig.VERSION_CODE
        return (0 until arr.length()).mapNotNull { i ->
            runCatching { arr.optJSONObject(i)?.let { toNotice(it, lang, versionCode) } }.getOrNull()
        }
    }

    private fun toNotice(json: JSONObject, lang: String, versionCode: Int): RemoteNotice? {
        val id = json.optString("id").trim()
        if (id.isBlank()) return null
        val title = localized(json, "title", lang)?.trim().orEmpty()
        val body = localized(json, "body", lang)?.trim().orEmpty()
        if (title.isBlank() || body.isBlank()) return null
        val min = json.optInt("minVersionCode", 0)
        val max = json.optInt("maxVersionCode", Int.MAX_VALUE)
        if (versionCode < min || versionCode > max) return null
        return RemoteNotice(id, title, body, min, max)
    }

    /** A field that is either a plain string or an object keyed by language code. */
    private fun localized(json: JSONObject, key: String, lang: String): String? {
        val value = json.opt(key) ?: return null
        if (value is String) return value
        if (value is JSONObject) {
            return value.optString(lang).takeIf { it.isNotBlank() }
                ?: value.optString("pt").takeIf { it.isNotBlank() }
                ?: value.optString("en").takeIf { it.isNotBlank() }
                ?: value.keys().asSequence().map { value.optString(it) }.firstOrNull { it.isNotBlank() }
        }
        return null
    }
}
