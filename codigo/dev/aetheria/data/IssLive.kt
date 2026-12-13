package dev.aetheria.data

import android.content.Context
import androidx.core.content.edit
import dev.aetheria.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Live ISS position from the same CelesTrak TLE cache as [Satellites] (SharedPreferences
 * "satellites", key `tle_25544`, 24 h TTL, same URL) — the TLE is downloaded at most once
 * a day and shared with the passes section, so the 10 s live ticker never touches the
 * network: it only re-runs the maths below on the loaded elements.
 *
 * Propagation — Keplerian two-body from the TLE mean elements, NOT the full SGP4 in
 * [Satellites] (that class is private to Satellites.kt, so it cannot be called from here).
 * The approximation adds the two corrections that matter most for a low orbit:
 * J2 secular rates (node regression, perigee precession, mean-motion correction) and
 * the TLE's own drag term (ndot) on the mean anomaly. What it leaves out is the
 * short-periodic SGP4 terms, higher-order gravity and the time-varying drag.
 *
 * Accuracy, in plain words: while the TLE is less than a day old the position is
 * typically within a few tens of kilometres — under half a degree on the ground —
 * which is far smaller than a marker on a world map. After several days without a
 * refresh the along-track error grows to a degree or more; the screen then says the
 * orbit shown is the last downloaded one. This is good enough to place the ISS on a
 * map and to read off its latitude, longitude and altitude, but NOT for pointing a
 * telescope or for exact rise times — visible passes still come from
 * [Satellites.loadPasses], which uses the full validated SGP4.
 *
 * Latitude/longitude are geodetic (WGS84), converted from ECI with GMST.
 */
object IssLive {

    /** One ISS position: geodetic latitude/longitude (degrees) and altitude above WGS84 (km). */
    data class Fix(val epochSec: Long, val lat: Double, val lon: Double, val altitudeKm: Double)

    /** Parsed ISS TLE elements plus how fresh they are. */
    data class Tle(
        val epochSec: Double,
        val incl: Double,
        val raan: Double,
        val ecc: Double,
        val argp: Double,
        val meanAnomaly: Double,
        /** Mean motion, rad/min. */
        val meanMotion: Double,
        /** First derivative of the mean motion (drag), rad/min². */
        val ndot: Double,
        /** True when the TLE on disk is older than 24 h and the refresh failed. */
        val stale: Boolean,
    )

    private const val TLE_URL = "https://celestrak.org/NORAD/elements/gp.php"
    private const val CATNR_ISS = 25544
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
     * The ISS TLE: the cache while it is younger than 24 h, else a network refresh, else the
     * old cache or the bundled copy (stale), else null.
     * Same cache, keys and URL as [Satellites], so the two never download twice.
     */
    suspend fun loadTle(context: Context): Tle? = withContext(Dispatchers.IO) {
        val sp = prefs(context)
        val cachedAt = sp.safeLong("tle_${CATNR_ISS}_fetched", 0L)
        val cached = sp.safeString("tle_$CATNR_ISS", null)
        val nowMs = System.currentTimeMillis()
        if (nowMs - cachedAt < TLE_TTL_MS && cached != null) {
            parseTle(cached, stale = false)?.let { return@withContext it }
        }
        val fresh = runCatching { get("$TLE_URL?CATNR=$CATNR_ISS&FORMAT=tle") }.getOrNull()
            ?.split("\n")?.filter { it.isNotBlank() }?.takeIf { it.size >= 3 }
            ?.let { it[1] to it[2] } // line 0 is the satellite name
        if (fresh != null) {
            val raw = "${fresh.first}\n${fresh.second}"
            // Only a TLE that parses is stored: a malformed reply must not
            // overwrite the last good cache.
            parseTle(raw, stale = false)?.let { parsed ->
                sp.edit {
                    putString("tle_$CATNR_ISS", raw)
                    putLong("tle_${CATNR_ISS}_fetched", nowMs)
                }
                return@withContext parsed
            }
        }
        // Offline: fall back to the last known TLE, however old, so the map still says something.
        if (cached != null) {
            parseTle(cached, stale = true)?.let { return@withContext it }
        }
        // Fresh install with no cache and no network: the TLE bundled
        // with the app, so the map and passes work at all. It is a
        // snapshot (stale by definition) and is replaced by a fresh
        // one as soon as the network answers.
        bundledTle(context)?.let { return@withContext it }
        null
    }

    /** The TLE bundled with the app (`assets/tle/iss.txt`), a snapshot from the release date. */
    private fun bundledTle(context: Context): Tle? = runCatching {
        context.assets.open("tle/iss.txt").bufferedReader().readText()
    }.getOrNull()?.let { parseTle(it, stale = true) }

    private fun parseTle(raw: String, stale: Boolean): Tle? = runCatching {
        val lines = raw.split("\n")
        if (lines.size < 2) return null
        val line1 = lines[0]
        val line2 = lines[1]
        val year = line1.substring(18, 20).trim().toInt()
        val fullYear = if (year < 57) 2000 + year else 1900 + year
        val day = line1.substring(20, 32).trim().toDouble()
        val yearStartSec = LocalDate.of(fullYear, 1, 1).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
        Tle(
            epochSec = yearStartSec + (day - 1.0) * 86400.0,
            incl = line2.substring(8, 16).trim().toDouble() * PI / 180.0,
            raan = line2.substring(17, 25).trim().toDouble() * PI / 180.0,
            ecc = ("0." + line2.substring(26, 33).trim()).toDouble(),
            argp = line2.substring(34, 42).trim().toDouble() * PI / 180.0,
            meanAnomaly = line2.substring(43, 51).trim().toDouble() * PI / 180.0,
            meanMotion = line2.substring(52, 63).trim().toDouble() * 2 * PI / 1440.0,
            ndot = line1.substring(33, 43).trim().toDouble() * 2 * PI / 1440.0.pow(2),
            stale = stale,
        )
    }.getOrNull()?.takeIf { it.meanMotion > 0.0 && it.ecc < 1.0 }

    // ---------------------------------------------------------------- propagation

    /** Greenwich mean sidereal time (radians, 0..2π); same formula as in [Satellites]. */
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

    /** ISS position at [epochSec] (epoch seconds, may be fractional). */
    fun positionAt(tle: Tle, epochSec: Double): Fix {
        val dtMin = (epochSec - tle.epochSec) / 60.0
        // J2 secular rates (Vallado), in rad/min.
        val nS = tle.meanMotion / 60.0 // rad/s, for the semi-major axis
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
        // Solve Kepler's equation (Newton; the ISS eccentricity is ~0.0005, so this converges at once).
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
        // ECI (km).
        val x = r * (cosO * cosU - sinO * sinU * cosI)
        val y = r * (sinO * cosU + cosO * sinU * cosI)
        val z = r * (sinU * sinI)
        // ECI -> ECEF.
        val jd = epochSec / 86400.0 + 2440587.5
        val th = gmst(jd)
        val xe = x * cos(th) + y * sin(th)
        val ye = -x * sin(th) + y * cos(th)
        val ze = z
        // ECEF -> geodetic latitude / longitude / altitude (WGS84, iterated).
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
        return Fix(epochSec.toLong(), lat * 180.0 / PI, lon, alt)
    }

    /**
     * Ground track centred on [centerSec]: [halfMin] minutes either side, one fix every
     * [stepSec] seconds (91 fixes for the default ±45 min at 60 s).
     */
    fun track(tle: Tle, centerSec: Double, halfMin: Int = 45, stepSec: Long = 60): List<Fix> {
        val start = centerSec - halfMin * 60.0
        val count = (2 * halfMin * 60 / stepSec).toInt() + 1
        return List(count) { i -> positionAt(tle, start + i * stepSec) }
    }

    /**
     * Sub-solar point (latitude, longitude, degrees) at [epochSec]: the Sun's declination
     * from [Astro.sunRaDec] and its longitude from RA minus GMST.
     */
    fun subsolarPoint(epochSec: Long): Pair<Double, Double> {
        val (ra, dec) = Astro.sunRaDec(epochSec)
        val jd = epochSec / 86400.0 + 2440587.5
        val gmstDeg = gmst(jd) * 180.0 / PI
        val lon = ((ra - gmstDeg + 540.0) % 360.0) - 180.0
        return dec to lon
    }
}
