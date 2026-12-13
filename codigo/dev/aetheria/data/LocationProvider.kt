package dev.aetheria.data

import android.Manifest
import android.os.CancellationSignal
import kotlinx.coroutines.CancellableContinuation
import android.annotation.SuppressLint
import android.os.Looper
import android.content.Context
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.suspendCancellableCoroutine
import android.location.Location
import kotlinx.coroutines.withTimeoutOrNull
import android.location.LocationListener
import kotlin.coroutines.resume
import android.location.LocationManager
import kotlin.math.abs
import kotlin.math.cos
import android.os.Build

/**
 * Position from the platform [LocationManager] alone — no Google Play
 * Services involved, so it works on de-Googled ROMs (GrapheneOS, LineageOS,
 * /e/…) as well as on stock Android.
 */
object LocationProvider { // Location via LocationManager only; see the KDoc above.

    private fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun hasPermission(context: Context): Boolean =
        granted(context, Manifest.permission.ACCESS_COARSE_LOCATION) ||
            granted(context, Manifest.permission.ACCESS_FINE_LOCATION)

    /**
     * Background location (for widgets, while the app is closed). The
     * foreground grant implied it before Android 10; since then it is the
     * separate "Allow all the time" grant.
     */
    fun hasBackground(context: Context): Boolean =
        hasPermission(context) && (Build.VERSION.SDK_INT < 29 ||
            granted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION))

    private fun hasFine(context: Context): Boolean =
        granted(context, Manifest.permission.ACCESS_FINE_LOCATION)

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= 28) {
            manager.isLocationEnabled
        } else {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    /**
     * Within ~1 km of [previous], close enough to skip reverse
     * geocoding. Longitude wraps at the antimeridian (+179.999 and
     * -179.999 are metres apart, not 360 degrees) and its degrees
     * shrink by cos(lat), clamped near the poles.
     */
    private fun near(previous: Place, loc: Location): Boolean {
        if (abs(previous.lat - loc.latitude) >= 0.01) return false
        val lonDiff = abs(((previous.lon - loc.longitude + 540.0) % 360.0) - 180.0)
        val lonLimit = 0.01 / cos(previous.lat * Math.PI / 180.0).coerceAtLeast(0.2)
        return lonDiff < lonLimit
    }

    /** Oldest last-known fix still usable as a fallback: 24 h. */
    private const val MAX_FALLBACK_AGE_MS = 24 * 60 * 60_000L

    /** Accuracy worse than this (~100 km) is not a place, it is a guess. */
    private const val MAX_ACCURACY_M = 100_000f

    private fun usable(loc: Location, now: Long): Boolean =
        now - loc.time in 0L..MAX_FALLBACK_AGE_MS &&
            (!loc.hasAccuracy() || loc.accuracy <= MAX_ACCURACY_M)

    /**
     * The [Place] for the device's position, or null without a fix. When the
     * device has not moved more than ~1 km since [previous], that place is
     * reused with no reverse geocoding.
     */
    suspend fun currentPlace(context: Context, previous: Place?): Place? {
        val fix = getLocation(context) ?: return null
        return if (previous != null && near(previous, fix)) previous
        else WeatherApi.reverse(context, fix.latitude, fix.longitude)
    }

    /** Freshest usable fix: a recent last-known location, otherwise one live request per provider. */
    @SuppressLint("MissingPermission")
    suspend fun getLocation(context: Context): Location? {
        val allowed = hasPermission(context)
        if (!allowed) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = enabledProviders(manager, context)
        val lastKnown = freshestLastKnown(manager, providers)
        // A recent fix is good enough for weather. Age must be
        // 0..30 min: a future timestamp (clock change, stale provider
        // cache) has negative age and used to pass the "< 30 min"
        // test forever, pinning the app to that fix.
        if (lastKnown != null &&
            System.currentTimeMillis() - lastKnown.time in 0L..30 * 60_000L
        ) return lastKnown
        // Fallback is capped (see usable): a days-old fix from
        // another city used to be served as the current place
        // whenever no fresh fix arrived.
        return requestFresh(manager, providers) ?: lastKnown
    }

    /** One live request per provider, best first, until one answers usable. */
    private suspend fun requestFresh(manager: LocationManager, providers: List<String>): Location? {
        for (provider in providers) {
            val timeout = if (provider == LocationManager.GPS_PROVIDER) 15_000L else 6_000L
            val fresh = withTimeoutOrNull(timeout) { requestOnce(manager, provider) }
            // A live answer is held to the same usable() bar as the
            // last-known fallback: a future timestamp, a fix older than
            // the cap, or accuracy worse than ~100 km is not a place —
            // try the next provider, then the capped fallback.
            if (fresh != null && usable(fresh, System.currentTimeMillis())) return fresh
        }
        return null
    }

    /** Providers we may ask, best first, limited to the ones actually switched on. */
    private fun enabledProviders(manager: LocationManager, context: Context): List<String> {
        val candidates = listOfNotNull(
            LocationManager.FUSED_PROVIDER.takeIf { Build.VERSION.SDK_INT >= 31 },
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER.takeIf { hasFine(context) },
        )
        return candidates.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
    }

    private fun freshestLastKnown(manager: LocationManager, providers: List<String>): Location? {
        val now = System.currentTimeMillis()
        val candidates = (providers + LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            // Future fixes, fixes older than the fallback cap, and
            // fixes with absurd accuracy are not usable at all.
            .filter { usable(it, now) }
        // Freshest wins, unless a nearly-as-fresh fix (within 5 min)
        // is far more accurate: a coarse network fix from a minute
        // ago should not beat a precise GPS fix from three minutes ago.
        val freshest = candidates.maxByOrNull { it.time } ?: return null
        return candidates
            .filter { freshest.time - it.time <= 5 * 60_000L && it.hasAccuracy() }
            .minByOrNull { it.accuracy }
            ?.takeIf { !freshest.hasAccuracy() || it.accuracy < freshest.accuracy * 0.25f }
            ?: freshest
    }

    /** Resumes [cont] only while it is still waiting for a result. */
    private fun <T> resumeIfActive(cont: CancellableContinuation<T>, value: T) {
        if (cont.isActive) cont.resume(value)
    }

    /** One live fix from [provider], via the API the device's Android version supports. */
    @SuppressLint("MissingPermission")
    private suspend fun requestOnce(manager: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                if (Build.VERSION.SDK_INT >= 30) requestCurrent(manager, provider, cont)
                else requestSingle(manager, provider, cont)
            } catch (_: Exception) {
                resumeIfActive(cont, null)
            }
        }

    /** Android 11+: one-shot current-location request, cancelled with the coroutine. */
    @SuppressLint("MissingPermission")
    private fun requestCurrent(
        manager: LocationManager,
        provider: String,
        cont: CancellableContinuation<Location?>,
    ) {
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        manager.getCurrentLocation(provider, signal, { it.run() }) { loc -> resumeIfActive(cont, loc) }
    }

    /** Older Android: a single-update listener, removed when the coroutine is cancelled. */
    @SuppressLint("MissingPermission")
    private fun requestSingle(
        manager: LocationManager,
        provider: String,
        cont: CancellableContinuation<Location?>,
    ) {
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                resumeIfActive(cont, location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {
                resumeIfActive(cont, null)
            }
        }
        cont.invokeOnCancellation { manager.removeUpdates(listener) }
        @Suppress("DEPRECATION")
        manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
    }
}
