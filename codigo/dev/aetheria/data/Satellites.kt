package dev.aetheria.data

import android.content.Context
import androidx.core.content.edit
import dev.aetheria.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Satellite passes (ISS, Tiangong, Hubble) from public CelesTrak TLEs, no key.
 *
 * - TLEs: https://celestrak.org/NORAD/elements/gp.php?CATNR=…&FORMAT=tle, cached 24 h
 *   (SharedPreferences "satellites", same pattern as [SpaceWeather]); offline, the last
 *   downloaded TLE is used, however old — [Result.stale] flags passes computed from
 *   such a TLE (old cache or the copy bundled with the app).
 * - Propagation: SGP4, compact near-earth implementation of the public-domain algorithm
 *   from Spacetrack Report #3 (Hoots & Roehrich 1980; Vallado, Crawford, Hujsak & Kelso
 *   2006, "Revisiting Spacetrack Report #3"). Deep-space orbits (period ≥ 225 min) are
 *   rejected — all three tracked satellites are ~90 min LEO.
 * - Validated before use (2026-12-06, /tmp/sgp4val, Python transliteration of this code):
 *   Spacetrack Report #3 test object 88888 vs the published verification output
 *   (tcppver.out): 2 mm position error at tsince 0, 120 and 360 min, velocity < 1 mm/s.
 *   Against the reference `sgp4` 2.27 library on the live ISS / Tiangong / Hubble TLEs:
 *   worst position error 0.13 m over 48 h.
 * - A pass is *visible* when the satellite is above 10° elevation, sunlit, and the
 *   observer is in darkness (sun more than 6° below the horizon). Positions are TEME
 *   treated as ECI for the topocentric conversion (arcsecond-level difference).
 */
object Satellites {
    enum class Tracked(val catnr: Int, val displayName: String) {
        ISS(25544, "ISS"),
        TIANGONG(48274, "Tiangong"),
        HUBBLE(20580, "Hubble"),
    }

    data class Pass(
        val satellite: Tracked,
        val start: Long,
        /** Time of maximum elevation. */
        val maxTime: Long,
        val maxElevation: Double,
        val maxAzimuth: Double,
        val end: Long,
    ) {
        val durationMin: Double get() = (end - start) / 60.0
    }

    /**
     * Passes for all tracked satellites, plus whether any TLE was unavailable
     * ([offline]) and whether any pass was computed from a stale TLE — an old
     * cache or the copy bundled with the app ([stale]).
     *
     * Both flags are aggregates over the three satellites: a stale Tiangong
     * TLE sets [stale] even when the ISS passes are fresh. [offlineBy] and
     * [staleBy] carry the same facts per satellite, so a screen that only
     * shows one satellite can warn about that satellite alone.
     */
    data class Result(
        val passes: List<Pass>,
        val offline: Boolean,
        val stale: Boolean = false,
        /** Per satellite: true when its TLE could not be loaded at all, so it contributes no passes. */
        val offlineBy: Map<Tracked, Boolean> = emptyMap(),
        /** Per satellite: true when its passes were computed from a stale TLE (old cache or bundled copy). */
        val staleBy: Map<Tracked, Boolean> = emptyMap(),
    ) {
        /** True when [tracked]'s TLE is missing entirely (it contributes no passes). */
        fun isOffline(tracked: Tracked): Boolean = offlineBy[tracked] == true

        /** True when [tracked]'s passes were computed from a stale TLE. */
        fun isStale(tracked: Tracked): Boolean = staleBy[tracked] == true
    }

    private const val TLE_URL = "https://celestrak.org/NORAD/elements/gp.php"
    private const val TLE_TTL_MS = 24 * 3600_000L
    private const val MIN_ELEVATION_DEG = 10.0
    private const val DARK_SUN_ALT_DEG = -6.0
    private const val EARTH_RADIUS_KM = 6378.135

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

    /** Two TLE lines plus whether they came from a stale source (old cache or bundled copy). */
    private data class FetchedTle(val line1: String, val line2: String, val stale: Boolean)

    /** The two TLE lines for [catnr]: the cache while it is younger than 24 h, else a network refresh, else the old cache or the bundled copy (stale), else null. */
    private fun fetchTle(context: Context, catnr: Int): FetchedTle? {
        val sp = prefs(context)
        val cachedAt = sp.safeLong("tle_${catnr}_fetched", 0L)
        val cached = sp.safeString("tle_$catnr", null)
        if (System.currentTimeMillis() - cachedAt < TLE_TTL_MS && cached != null) {
            val lines = cached.split("\n")
            if (lines.size >= 2 && parseTle(lines[0], lines[1]) != null) {
                return FetchedTle(lines[0], lines[1], stale = false)
            }
            // A cached value that no longer parses is ignored: the network
            // is retried below instead of dropping the satellite for 24 h.
        }
        val fresh = runCatching { get("$TLE_URL?CATNR=$catnr&FORMAT=tle") }.getOrNull()
            ?.split("\n")?.filter { it.isNotBlank() }?.takeIf { it.size >= 3 }
            ?.let { it[1] to it[2] } // line 0 is the satellite name
        if (fresh != null && parseTle(fresh.first, fresh.second) != null) {
            // Only a TLE that parses is stored: a malformed reply must not
            // overwrite the last good cache.
            sp.edit {
                putString("tle_$catnr", "${fresh.first}\n${fresh.second}")
                putLong("tle_${catnr}_fetched", System.currentTimeMillis())
            }
            return FetchedTle(fresh.first, fresh.second, stale = false)
        }
        // Offline: fall back to the last known TLE, however old, so the section still says something.
        if (cached != null) {
            val lines = cached.split("\n")
            if (lines.size >= 2 && parseTle(lines[0], lines[1]) != null) {
                return FetchedTle(lines[0], lines[1], stale = true)
            }
        }
        // Fresh install with no cache and no network: the TLE bundled
        // with the app, so passes still compute.
        return bundledTle(context, catnr)?.let { FetchedTle(it.first, it.second, stale = true) }
    }

    /** The TLE bundled with the app (`assets/tle/<name>.txt`), as its two lines. */
    private fun bundledTle(context: Context, catnr: Int): Pair<String, String>? {
        val asset = when (catnr) {
            25544 -> "tle/iss.txt"
            48274 -> "tle/tiangong.txt"
            20580 -> "tle/hubble.txt"
            else -> return null
        }
        val lines = runCatching {
            context.assets.open(asset).bufferedReader().readText()
        }.getOrNull()?.split("\n")?.filter { it.isNotBlank() } ?: return null
        if (lines.size < 2) return null
        return lines[0] to lines[1]
    }

    /**
     * Visible passes in the next [hoursAhead] hours from [fromEpochSec].
     * The TLE fetch runs on IO, the propagation scan on Default.
     */
    suspend fun loadPasses(
        context: Context,
        lat: Double,
        lon: Double,
        fromEpochSec: Long,
        hoursAhead: Int = 48,
    ): Result {
        if (lat.isNaN() || lon.isNaN()) return Result(emptyList(), offline = false)
        // The three TLEs load in parallel: fetched one after another, a
        // black-holed network costs up to 35 s per satellite (15 s connect
        // + 20 s read) — 105 s for all three, past the ISS widget's 45 s
        // load timeout, so the widget gave up before the stale-cache
        // fallback below could even run. In parallel the worst case is
        // one 35 s fetch, inside the timeout.
        val sats = withContext(Dispatchers.IO) {
            coroutineScope {
                Tracked.entries.map { t ->
                    async {
                        val fetched = fetchTle(context, t.catnr) ?: return@async null
                        val tle = parseTle(fetched.line1, fetched.line2) ?: return@async null
                        runCatching { Triple(t, Sgp4(tle), fetched.stale) }.getOrNull()
                    }
                }.awaitAll().filterNotNull()
            }
        }
        // Per satellite, so a screen that only shows one satellite warns
        // about that satellite alone: a missing Tiangong TLE must not flag
        // fresh ISS passes as offline, and a stale Hubble TLE must not flag
        // fresh ISS passes as stale. A satellite is "offline" when it
        // contributed no TLE at all (no cache, no network, no bundled copy —
        // or a TLE that failed to parse/propagate), so it has no passes.
        // The aggregates keep their old values: offline is set when any
        // satellite is missing, stale when any satellite's TLE is stale.
        val offlineBy = Tracked.entries.associateWith { t -> sats.none { it.first == t } }
        val staleBy = sats.filter { it.third }.associate { it.first to true }
        val endSec = fromEpochSec + hoursAhead * 3600L
        val passes = withContext(Dispatchers.Default) {
            val out = mutableListOf<Pass>()
            // Darkness depends only on the timestamp, not the satellite:
            // compute it once per step and share it across satellites,
            // and only for steps where some satellite is above the
            // horizon. Before, sunPosition ran 3x per step (17k times
            // for 48 h) even with everything below the horizon.
            val stepCount = ((endSec - fromEpochSec) / 30 + 1).toInt()
            val darkKnown = BooleanArray(stepCount)
            val darkAtStep = BooleanArray(stepCount)
            fun dark(step: Int, t: Long): Boolean {
                if (!darkKnown[step]) {
                    darkKnown[step] = true
                    darkAtStep[step] = Astro.sunPosition(t, lat, lon).altitude < DARK_SUN_ALT_DEG
                }
                return darkAtStep[step]
            }
            for ((tracked, sgp4) in sats) {
                var cur: MutablePass? = null
                runCatching {
                    var t = fromEpochSec
                    var step = 0
                    while (t <= endSec) {
                        val jd = t / 86400.0 + 2440587.5
                        val r = sgp4.position((jd - sgp4.epochJd) * 1440.0)
                        val (az, el) = topocentric(r, jd, lat, lon)
                        val visible = el > MIN_ELEVATION_DEG && dark(step, t) && illuminated(r, jd)
                        if (visible && cur == null) {
                            cur = MutablePass(t, t, el, az, t)
                        } else if (visible) {
                            val c = cur!!
                            c.end = t
                            if (el > c.maxElevation) {
                                c.maxElevation = el
                                c.maxTime = t
                                c.maxAzimuth = az
                            }
                        } else if (cur != null) {
                            out.add(cur.toPass(tracked))
                            cur = null
                        }
                        t += 30
                        step++
                    }
                }
                if (cur != null) out.add(cur.toPass(tracked))
            }
            out
        }
        // At most 3 passes per satellite, soonest first.
        val capped = Tracked.entries.flatMap { t -> passes.filter { it.satellite == t }.take(3) }
        return Result(
            capped,
            offline = offlineBy.values.any { it },
            stale = staleBy.isNotEmpty(),
            offlineBy = offlineBy,
            staleBy = staleBy,
        )
    }

    private class MutablePass(
        val start: Long,
        var maxTime: Long,
        var maxElevation: Double,
        var maxAzimuth: Double,
        var end: Long,
    ) {
        fun toPass(tracked: Tracked) = Pass(tracked, start, maxTime, maxElevation, maxAzimuth, end)
    }

    // ---------------------------------------------------------------- geometry

    private fun gmst(jd: Double): Double {
        val tut1 = (jd - 2451545.0) / 36525.0
        val temp = -6.2e-6 * tut1 * tut1 * tut1 + 0.093104 * tut1 * tut1 +
            (876600.0 * 3600 + 8640184.812866) * tut1 + 67310.54841
        val t = (temp * PI / 180.0 / 240.0) % (2 * PI)
        return if (t < 0) t + 2 * PI else t
    }

    /** TEME position (km) → azimuth / elevation (degrees) for the observer. Spherical Earth. */
    private fun topocentric(r: DoubleArray, jd: Double, lat: Double, lon: Double): Pair<Double, Double> {
        val th = gmst(jd) + lon * PI / 180.0
        val latR = lat * PI / 180.0
        val ox = EARTH_RADIUS_KM * cos(latR) * cos(th)
        val oy = EARTH_RADIUS_KM * cos(latR) * sin(th)
        val oz = EARTH_RADIUS_KM * sin(latR)
        val dx = r[0] - ox
        val dy = r[1] - oy
        val dz = r[2] - oz
        val s = -sin(latR) * cos(th) * dx - sin(latR) * sin(th) * dy + cos(latR) * dz
        val e = -sin(th) * dx + cos(th) * dy
        val z = cos(latR) * cos(th) * dx + cos(latR) * sin(th) * dy + sin(latR) * dz
        val range = sqrt(s * s + e * e + z * z)
        val el = asin((z / range).coerceIn(-1.0, 1.0)) * 180.0 / PI
        val az = ((atan2(e, s) * 180.0 / PI) % 360.0 + 360.0) % 360.0
        return az to el
    }

    /** Sun direction as a unit vector in ECI (low-precision solar coordinates, same as [Astro]). */
    private fun sunDirEci(jd: Double): DoubleArray {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = norm360(280.46646 + t * (36000.76983 + t * 0.0003032))
        val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val c = sinD(m) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sinD(2 * m) * (0.019993 - 0.000101 * t) + sinD(3 * m) * 0.000289
        val lambda = (l0 + c) * PI / 180.0
        val omega = (125.04 - 1934.136 * t) * PI / 180.0
        val lam = lambda - (0.00569 + 0.00478 * sin(omega)) * PI / 180.0
        val eps0 = (23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60) / 60) * PI / 180.0
        val eps = eps0 + 0.00256 * cos(omega) * PI / 180.0
        val ra = atan2(cos(eps) * sin(lam), cos(lam))
        val dec = asin((sin(eps) * sin(lam)).coerceIn(-1.0, 1.0))
        return doubleArrayOf(cos(dec) * cos(ra), cos(dec) * sin(ra), sin(dec))
    }

    /** True when the satellite at [r] (TEME km) is outside the Earth's cylindrical shadow. */
    private fun illuminated(r: DoubleArray, jd: Double): Boolean {
        val s = sunDirEci(jd)
        val dot = r[0] * s[0] + r[1] * s[1] + r[2] * s[2]
        if (dot > 0) return true
        val perp2 = (r[0] * r[0] + r[1] * r[1] + r[2] * r[2]) - dot * dot
        return perp2 > EARTH_RADIUS_KM * EARTH_RADIUS_KM
    }

    private fun norm360(d: Double) = ((d % 360.0) + 360.0) % 360.0
    private fun sinD(d: Double) = sin(d * PI / 180.0)

    // ---------------------------------------------------------------- TLE + SGP4

    private data class Tle(
        val epochJd: Double,
        val bstar: Double,
        val inclo: Double,
        val nodeo: Double,
        val ecco: Double,
        val argpo: Double,
        val mo: Double,
        val noKozai: Double,
    )

    private fun expField(s: String): Double {
        val t = s.trim()
        if (t.isEmpty()) return 0.0
        for (i in t.length - 1 downTo 1) {
            if (t[i] == '+' || t[i] == '-') {
                val mant = t.substring(0, i).trim()
                val exp = t.substring(i).toInt()
                val sign = if (mant.startsWith("-")) -1.0 else 1.0
                return sign * ("0." + mant.trimStart('+', '-')).toDouble() * 10.0.pow(exp)
            }
        }
        return t.toDouble()
    }

    private fun parseTle(line1: String, line2: String): Tle? = runCatching {
        val year = line1.substring(18, 20).trim().toInt()
        val fullYear = if (year < 57) 2000 + year else 1900 + year
        val day = line1.substring(20, 32).trim().toDouble()
        val yearStartSec = LocalDate.of(fullYear, 1, 1).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
        val epochSec = yearStartSec + (day - 1.0) * 86400.0
        Tle(
            epochJd = epochSec / 86400.0 + 2440587.5,
            bstar = expField(line1.substring(53, 61)),
            inclo = line2.substring(8, 16).trim().toDouble() * PI / 180.0,
            nodeo = line2.substring(17, 25).trim().toDouble() * PI / 180.0,
            ecco = ("0." + line2.substring(26, 33).trim()).toDouble(),
            argpo = line2.substring(34, 42).trim().toDouble() * PI / 180.0,
            mo = line2.substring(43, 51).trim().toDouble() * PI / 180.0,
            noKozai = line2.substring(52, 63).trim().toDouble() * 2 * PI / 1440.0,
        )
    }.getOrNull()

    /**
     * Near-earth SGP4 (Spacetrack Report #3). Position only — velocity is not needed
     * for passes. Throws [IllegalArgumentException] for deep-space orbits.
     */
    private class Sgp4(tle: Tle) {
        val epochJd: Double = tle.epochJd

        private val bstar = tle.bstar
        private val ecco = tle.ecco
        private val argpo = tle.argpo
        private val inclo = tle.inclo
        private val mo = tle.mo
        private val noKozai = tle.noKozai
        private val nodeo = tle.nodeo

        private var noUnkozai = 0.0
        private var isimp = 0
        private var con41 = 0.0
        private var x1mth2 = 0.0
        private var x7thm1 = 0.0
        private var eta = 0.0
        private var cc1 = 0.0
        private var cc4 = 0.0
        private var cc5 = 0.0
        private var mdot = 0.0
        private var argpdot = 0.0
        private var nodedot = 0.0
        private var omgcof = 0.0
        private var xmcof = 0.0
        private var nodecf = 0.0
        private var t2cof = 0.0
        private var xlcof = 0.0
        private var aycof = 0.0
        private var delmo = 0.0
        private var sinmao = 0.0
        private var d2 = 0.0
        private var d3 = 0.0
        private var d4 = 0.0
        private var t3cof = 0.0
        private var t4cof = 0.0
        private var t5cof = 0.0

        init {
            val x2o3 = 2.0 / 3.0
            // _initl: un-kozai the mean motion.
            val eccsq = ecco * ecco
            val omeosq = 1.0 - eccsq
            val rteosq = sqrt(omeosq)
            val cosio = cos(inclo)
            val cosio2 = cosio * cosio
            val ak = (XKE / noKozai).pow(x2o3)
            val d1 = 0.75 * J2 * (3.0 * cosio2 - 1.0) / (rteosq * omeosq)
            var dele = d1 / (ak * ak)
            val adel = ak * (1.0 - dele * dele - dele * (1.0 / 3.0 + 134.0 * dele * dele / 81.0))
            dele = d1 / (adel * adel)
            val no = noKozai / (1.0 + dele)
            val ao = (XKE / no).pow(x2o3)
            val sinio = sin(inclo)
            val po = ao * omeosq
            val con42 = 1.0 - 5.0 * cosio2
            con41 = -con42 - cosio2 - cosio2
            val posq = po * po
            val rp = ao * (1.0 - ecco)
            noUnkozai = no
            if (omeosq >= 0.0 || noUnkozai >= 0.0) {
                isimp = 0
                if (rp < 220.0 / XKMPER + 1.0) isimp = 1
                var sfour = 78.0 / XKMPER + 1.0
                val q = (120.0 - 78.0) / XKMPER
                var qzms24 = q * q * q * q
                val perige = (rp - 1.0) * XKMPER
                if (perige < 156.0) {
                    sfour = perige - 78.0
                    if (perige < 98.0) sfour = 20.0
                    val qz = (120.0 - sfour) / XKMPER
                    qzms24 = qz * qz * qz * qz
                    sfour = sfour / XKMPER + 1.0
                }
                val pinvsq = 1.0 / posq
                val tsi = 1.0 / (ao - sfour)
                eta = ao * ecco * tsi
                val etasq = eta * eta
                val eeta = ecco * eta
                val psisq = abs(1.0 - etasq)
                val coef = qzms24 * tsi.pow(4.0)
                val coef1 = coef / psisq.pow(3.5)
                val cc2 = coef1 * noUnkozai * (ao * (1.0 + 1.5 * etasq + eeta * (4.0 + etasq)) +
                    0.375 * J2 * tsi / psisq * con41 * (8.0 + 3.0 * etasq * (8.0 + etasq)))
                cc1 = bstar * cc2
                var cc3 = 0.0
                if (ecco > 1.0e-4) cc3 = -2.0 * coef * tsi * J3OJ2 * noUnkozai * sinio / ecco
                x1mth2 = 1.0 - cosio2
                cc4 = 2.0 * noUnkozai * coef1 * ao * omeosq * (
                    eta * (2.0 + 0.5 * etasq) + ecco * (0.5 + 2.0 * etasq) -
                        J2 * tsi / (ao * psisq) * (-3.0 * con41 * (1.0 - 2.0 * eeta + etasq * (1.5 - 0.5 * eeta)) +
                            0.75 * x1mth2 * (2.0 * etasq - eeta * (1.0 + etasq)) * cos(2.0 * argpo)))
                cc5 = 2.0 * coef1 * ao * omeosq * (1.0 + 2.75 * (etasq + eeta) + eeta * etasq)
                val cosio4 = cosio2 * cosio2
                val temp1 = 1.5 * J2 * pinvsq * noUnkozai
                val temp2 = 0.5 * temp1 * J2 * pinvsq
                val temp3 = -0.46875 * J4 * pinvsq * pinvsq * noUnkozai
                mdot = noUnkozai + 0.5 * temp1 * rteosq * con41 +
                    0.0625 * temp2 * rteosq * (13.0 - 78.0 * cosio2 + 137.0 * cosio4)
                argpdot = -0.5 * temp1 * con42 + 0.0625 * temp2 * (7.0 - 114.0 * cosio2 + 395.0 * cosio4) +
                    temp3 * (3.0 - 36.0 * cosio2 + 49.0 * cosio4)
                val xhdot1 = -temp1 * cosio
                nodedot = xhdot1 + (0.5 * temp2 * (4.0 - 19.0 * cosio2) + 2.0 * temp3 * (3.0 - 7.0 * cosio2)) * cosio
                omgcof = bstar * cc3 * cos(argpo)
                xmcof = 0.0
                if (ecco > 1.0e-4) xmcof = -x2o3 * coef * bstar / eeta
                nodecf = 3.5 * omeosq * xhdot1 * cc1
                t2cof = 1.5 * cc1
                xlcof = if (abs(cosio + 1.0) > 1.5e-12) {
                    -0.25 * J3OJ2 * sinio * (3.0 + 5.0 * cosio) / (1.0 + cosio)
                } else {
                    -0.25 * J3OJ2 * sinio * (3.0 + 5.0 * cosio) / 1.5e-12
                }
                aycof = -0.5 * J3OJ2 * sinio
                val delmotemp = 1.0 + eta * cos(mo)
                delmo = delmotemp * delmotemp * delmotemp
                sinmao = sin(mo)
                x7thm1 = 7.0 * cosio2 - 1.0
                if (2 * PI / noUnkozai >= 225.0) {
                    throw IllegalArgumentException("deep space (period >= 225 min) not supported")
                }
                if (isimp != 1) {
                    val cc1sq = cc1 * cc1
                    d2 = 4.0 * ao * tsi * cc1sq
                    val temp = d2 * tsi * cc1 / 3.0
                    d3 = (17.0 * ao + sfour) * temp
                    d4 = 0.5 * temp * ao * tsi * (221.0 * ao + 31.0 * sfour) * cc1
                    t3cof = d2 + 2.0 * cc1sq
                    t4cof = 0.25 * (3.0 * d3 + cc1 * (12.0 * d2 + 10.0 * cc1sq))
                    t5cof = 0.2 * (3.0 * d4 + 12.0 * cc1 * d3 + 6.0 * d2 * d2 +
                        15.0 * cc1sq * (2.0 * d2 + cc1sq))
                }
            }
        }

        /** TEME position (km) at [tsince] minutes after the TLE epoch. */
        fun position(tsince: Double): DoubleArray {
            val x2o3 = 2.0 / 3.0
            val xmdf = mo + mdot * tsince
            val argpdf = argpo + argpdot * tsince
            val nodedf = nodeo + nodedot * tsince
            var argpm = argpdf
            var mm = xmdf
            val t2 = tsince * tsince
            var nodem = nodedf + nodecf * t2
            var tempa = 1.0 - cc1 * tsince
            var tempe = bstar * cc4 * tsince
            var templ = t2cof * t2
            if (isimp != 1) {
                val delomg = omgcof * tsince
                val delmtemp = 1.0 + eta * cos(xmdf)
                val delm = xmcof * (delmtemp * delmtemp * delmtemp - delmo)
                val temp = delomg + delm
                mm = xmdf + temp
                argpm = argpdf - temp
                val t3 = t2 * tsince
                val t4 = t3 * tsince
                tempa = tempa - d2 * t2 - d3 * t3 - d4 * t4
                tempe = tempe + bstar * cc5 * (sin(mm) - sinmao)
                templ = templ + t3cof * t3 + t4 * (t4cof + tsince * t5cof)
            }
            val nm = noUnkozai
            var em = ecco
            val inclm = inclo
            require(nm > 0.0) { "mean motion <= 0" }
            // nm is recomputed from am in the reference code, but only velocity uses it;
            // this port computes position only.
            val am = (XKE / nm).pow(x2o3) * tempa * tempa
            em -= tempe
            require(em < 1.0 && em >= -0.001) { "eccentricity out of range" }
            if (em < 1.0e-6) em = 1.0e-6
            mm += noUnkozai * templ
            var xlm = mm + argpm + nodem
            nodem = mod2pi(nodem)
            argpm = mod2pi(argpm)
            xlm = mod2pi(xlm)
            mm = mod2pi(xlm - argpm - nodem)
            val sinim = sin(inclm)
            val cosim = cos(inclm)
            val ep = em
            val xincp = inclm
            val argpp = argpm
            val nodep = nodem
            val mp = mm
            val sinip = sinim
            val cosip = cosim
            val axnl = ep * cos(argpp)
            val temp = 1.0 / (am * (1.0 - ep * ep))
            val aynl = ep * sin(argpp) + temp * aycof
            val xl = mp + argpp + nodep + temp * xlcof * axnl
            // Solve Kepler's equation.
            val u = mod2pi(xl - nodep)
            var eo1 = u
            var tem5 = 9999.9
            var ktr = 1
            while (abs(tem5) >= 1.0e-12 && ktr <= 10) {
                val sineo1 = sin(eo1)
                val coseo1 = cos(eo1)
                tem5 = 1.0 - coseo1 * axnl - sineo1 * aynl
                tem5 = (u - aynl * coseo1 + axnl * sineo1 - eo1) / tem5
                if (abs(tem5) >= 0.95) tem5 = if (tem5 > 0.0) 0.95 else -0.95
                eo1 += tem5
                ktr++
            }
            val sineo1 = sin(eo1)
            val coseo1 = cos(eo1)
            val ecose = axnl * coseo1 + aynl * sineo1
            val esine = axnl * sineo1 - aynl * coseo1
            val el2 = axnl * axnl + aynl * aynl
            val pl = am * (1.0 - el2)
            require(pl >= 0.0) { "semilatus rectum < 0" }
            val rl = am * (1.0 - ecose)
            val betal = sqrt(1.0 - el2)
            val tempB = esine / (1.0 + betal)
            val sinu = am / rl * (sineo1 - aynl - axnl * tempB)
            val cosu = am / rl * (coseo1 - axnl + aynl * tempB)
            val su0 = atan2(sinu, cosu)
            val sin2u = (cosu + cosu) * sinu
            val cos2u = 1.0 - 2.0 * sinu * sinu
            val tempC = 1.0 / pl
            val temp1 = 0.5 * J2 * tempC
            // NB: temp2 is temp1 * (1/pl), NOT temp1 squared (Vallado sgp4unit.cpp).
            val temp2 = temp1 * tempC
            val mrt = rl * (1.0 - 1.5 * temp2 * betal * con41) + 0.5 * temp1 * x1mth2 * cos2u
            require(mrt >= 1.0) { "satellite has decayed" }
            val su = su0 - 0.25 * temp2 * x7thm1 * sin2u
            val xnode = nodep + 1.5 * temp2 * cosip * sin2u
            val xinc = xincp + 1.5 * temp2 * cosip * sinip * cos2u
            val sinsu = sin(su)
            val cossu = cos(su)
            val snod = sin(xnode)
            val cnod = cos(xnode)
            val sini = sin(xinc)
            val cosi = cos(xinc)
            val xmx = -snod * cosi
            val xmy = cnod * cosi
            val ux = xmx * sinsu + cnod * cossu
            val uy = xmy * sinsu + snod * cossu
            val uz = sini * sinsu
            val mr = mrt * XKMPER
            return doubleArrayOf(mr * ux, mr * uy, mr * uz)
        }

        private fun mod2pi(x: Double): Double {
            val r = x % (2 * PI)
            return if (r < 0) r + 2 * PI else r
        }
    }

    private const val XKE = 0.0743669161
    private const val XKMPER = 6378.135
    private const val J2 = 0.001082616
    private const val J3 = -0.00000253881
    private const val J4 = -0.00000165597
    private const val J3OJ2 = J3 / J2
}
