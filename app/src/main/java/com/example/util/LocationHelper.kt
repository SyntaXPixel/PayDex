package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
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
) {
    fun formatCoords(): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
}

/**
 * Lightweight native LocationManager + Geocoder helper (zero Play Services bloat).
 * Locks fresh GPS/Network coordinates and resolves a readable place name.
 */
object LocationHelper {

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

    @SuppressLint("MissingPermission")
    suspend fun lockCurrentLocation(context: Context): CapturedLocation? {
        if (!hasPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val fresh = withTimeoutOrNull(8000L) {
            requestFreshFix(lm, context)
        }
        val location = fresh ?: bestLastKnownLocation(lm) ?: return null
        val placeName = reverseGeocode(context, location.latitude, location.longitude)
            ?: String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)

        return CapturedLocation(
            placeName = placeName,
            latitude = location.latitude,
            longitude = location.longitude
        )
    }

    @SuppressLint("MissingPermission")
    private fun bestLastKnownLocation(lm: LocationManager): Location? {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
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

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshFix(lm: LocationManager, context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            val provider = when {
                try { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) } catch (_: Exception) { false } -> LocationManager.GPS_PROVIDER
                try { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { false } -> LocationManager.NETWORK_PROVIDER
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

    private suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(4500L) {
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
