package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MotusClimaLocation(private val context: Context) {
    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun hasPermission(): Boolean = listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ).any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    fun isEnabled(): Boolean =
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER)

    suspend fun locate(): Location? {
        if (!hasPermission()) return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        for (provider in providers) {
            val fix = withTimeoutOrNull(8_000) { currentFix(provider) }
            if (fix != null) return fix
        }
        return providers.mapNotNull { provider ->
            @Suppress("MissingPermission")
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.filter { System.currentTimeMillis() - it.time < 6 * 60 * 60 * 1000 }
            .maxByOrNull { it.time }
    }

    @Suppress("MissingPermission")
    private suspend fun currentFix(provider: String): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                lm.getCurrentLocation(provider, signal, Executor { it.run() }) { fix ->
                    if (cont.isActive) cont.resume(fix)
                }
            } catch (_: Exception) { if (cont.isActive) cont.resume(null) }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(fix: Location) {
                    lm.removeUpdates(this)
                    if (cont.isActive) cont.resume(fix)
                }
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
                @Deprecated("Old Android APIs")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
            }
            cont.invokeOnCancellation { lm.removeUpdates(listener) }
            try {
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            } catch (_: Exception) { if (cont.isActive) cont.resume(null) }
        }
    }

    /** A human-friendly place label; failure never blocks fetching weather. */
    @Suppress("DEPRECATION")
    suspend fun placeName(fix: Location): Pair<String, String> = withContext(Dispatchers.IO) {
        runCatching {
            val geo = Geocoder(context, Locale("es", "MX"))
            val item = geo.getFromLocation(fix.latitude, fix.longitude, 1)?.firstOrNull()
            val name = item?.locality ?: item?.subAdminArea ?: item?.adminArea ?: "Mi ubicación"
            val region = listOfNotNull(item?.adminArea, item?.countryName)
                .distinct().filter { it != name }.joinToString(", ")
            name to region
        }.getOrDefault("Mi ubicación" to "")
    }
}
