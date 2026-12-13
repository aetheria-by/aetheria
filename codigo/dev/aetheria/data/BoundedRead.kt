package dev.aetheria.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Reads a network body as UTF-8 text, refusing anything over [maxBytes].
 * Every endpoint the app talks to answers with a small JSON/TLE document;
 * an unbounded readText() meant a broken or hostile response could grow
 * until the process ran out of memory instead of failing like any other
 * network error. Callers already treat an IOException as "no data".
 */
internal fun InputStream.readTextBounded(maxBytes: Int): String {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        if (out.size() + read > maxBytes) throw IOException("Response larger than $maxBytes bytes")
        out.write(buffer, 0, read)
    }
    return out.toString(Charsets.UTF_8.name())
}

/** The same bound for a binary body (a map tile): over [maxBytes] throws. */
internal fun InputStream.readBytesBounded(maxBytes: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        if (out.size() + read > maxBytes) throw IOException("Response larger than $maxBytes bytes")
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
