package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class CapturedLocation(
    val placeName: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Fast, lightweight native LocationManager + Geocoder helper (zero Play Services bloat).
 * Uses an in-memory 30s cache + immediate last-known fix + parallel network/GPS race
 * so locking or auto-detecting location feels instant.
 */
object LocationHelper {

    @Volatile
    private var cachedFix: CapturedLocation? = null

    @Volatile
    private var cachedAtMs: Long = 0L

    private const val MEMORY_CACHE_MS = 30_000L
    private const val LAST_KNOWN_FRESH_MS = 5 * 60_000L

    fun hasPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Ultra-fast auto-detect for Save/Pay clicks:
     * returns in-memory cache or recent last-known fix immediately, or races network/GPS
     * for at most [timeoutMs]. Never shows raw coordinates as the place name.
     */
    @SuppressLint("MissingPermission")
    suspend fun getFastLocationForSave(context: Context, timeoutMs: Long = 1200L): CapturedLocation? {
        if (!hasPermission(context)) return null
        val now = System.currentTimeMillis()
        cachedFix?.let { if (now - cachedAtMs < MEMORY_CACHE_MS) return it }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val lastKnown = bestLastKnownLocation(lm)
        val location = if (lastKnown != null && now - lastKnown.time < LAST_KNOWN_FRESH_MS) {
            lastKnown
        } else {
            withTimeoutOrNull(timeoutMs) { requestFastFix(lm, context) } ?: lastKnown ?: return null
        }

        val name = reverseGeocodeName(context, location.latitude, location.longitude) ?: "Pinned place"
        return CapturedLocation(name, location.latitude, location.longitude).also {
            cachedFix = it
            cachedAtMs = System.currentTimeMillis()
        }
    }

    /**
     * Active location lock for the in-app Map Picker "Auto-detect" button.
     */
    @SuppressLint("MissingPermission")
    suspend fun lockCurrentLocation(context: Context): CapturedLocation? {
        if (!hasPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val lastKnown = bestLastKnownLocation(lm)
        val fresh = withTimeoutOrNull(3500L) {
            requestFastFix(lm, context)
        }
        val location = fresh ?: lastKnown ?: return null
        val placeName = reverseGeocodeName(context, location.latitude, location.longitude) ?: "Pinned place"

        return CapturedLocation(
            placeName = placeName,
            latitude = location.latitude,
            longitude = location.longitude
        ).also {
            cachedFix = it
            cachedAtMs = System.currentTimeMillis()
        }
    }

    @SuppressLint("MissingPermission")
    fun peekLastKnownCoords(context: Context): Pair<Double, Double>? {
        if (!hasPermission(context)) return null
        cachedFix?.let { return it.latitude to it.longitude }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val loc = bestLastKnownLocation(lm) ?: return null
        return loc.latitude to loc.longitude
    }

    @SuppressLint("MissingPermission")
    private fun bestLastKnownLocation(lm: LocationManager): Location? {
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            val loc = try {
                if (lm.isProviderEnabled(p)) lm.getLastKnownLocation(p) else null
            } catch (_: Exception) {
                null
            } ?: continue
            if (best == null || loc.time > best.time || (loc.time == best.time && loc.accuracy < best.accuracy)) {
                best = loc
            }
        }
        return best
    }

    /**
     * Prefers NETWORK_PROVIDER for sub-second indoors lock, falling back to GPS_PROVIDER.
     */
    @SuppressLint("MissingPermission")
    private suspend fun requestFastFix(lm: LocationManager, context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            val networkEnabled = try { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { false }
            val gpsEnabled = try { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) } catch (_: Exception) { false }
            val provider = when {
                networkEnabled -> LocationManager.NETWORK_PROVIDER
                gpsEnabled -> LocationManager.GPS_PROVIDER
                else -> {
                    cont.resume(null)
                    return@suspendCancellableCoroutine
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                try {
                    lm.getCurrentLocation(
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        try { lm.removeUpdates(this) } catch (_: Exception) {}
                        if (cont.isActive) cont.resume(location)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                }
                cont.invokeOnCancellation {
                    try { lm.removeUpdates(listener) } catch (_: Exception) {}
                }
                try {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

    suspend fun reverseGeocodeName(context: Context, lat: Double, lng: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(2200L) {
                suspendCancellableCoroutine { cont ->
                    try {
                        geocoder.getFromLocation(lat, lng, 1) { list ->
                            val formatted = list.firstOrNull()?.let { formatAddress(it) }
                            if (cont.isActive) cont.resume(formatted)
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            withTimeoutOrNull(2200L) {
                withContext(Dispatchers.IO) {
                    try {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.let { formatAddress(it) }
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
    }

    fun openInExternalMap(context: Context, lat: Double?, lng: Double?, label: String) {
        val safeLabel = Uri.encode(label.ifBlank { "Location" })
        val uri = if (lat != null && lng != null) {
            Uri.parse("geo:$lat,$lng?q=$lat,$lng($safeLabel)")
        } else {
            Uri.parse("geo:0,0?q=$safeLabel")
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Silently ignore if no map app installed
        }
    }

    private fun formatAddress(addr: Address): String? {
        val streetOrArea = listOfNotNull(
            addr.thoroughfare?.takeIf { it.isNotBlank() && !it.all { c -> c.isDigit() } },
            addr.subLocality?.takeIf { it.isNotBlank() },
            addr.featureName?.takeIf { it.isNotBlank() && !it.matches(Regex("^\\d+[-/\\d]*$")) }
        ).firstOrNull()
        val city = addr.locality?.takeIf { it.isNotBlank() }
            ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
        val parts = listOfNotNull(streetOrArea, city).distinct()
        return parts.joinToString(", ").takeIf { it.isNotBlank() }
    }
}
