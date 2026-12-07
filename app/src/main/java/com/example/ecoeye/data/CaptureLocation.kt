package com.example.ecoeye.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

internal suspend fun captureLocation(context: Context): LocationFix? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return null
    val manager = context.getSystemService(LocationManager::class.java)
    val provider = when {
        fine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> return null
    }
    return withTimeoutOrNull(8_000) {
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) { location ->
                    val fix = location?.takeIf {
                        it.hasAccuracy() && it.accuracy.isFinite() && it.accuracy > 0 &&
                            System.currentTimeMillis() - it.time in 0..30_000
                    }?.let { LocationFix(it.latitude, it.longitude, it.accuracy, it.time) }
                    if (continuation.isActive) continuation.resume(fix)
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            } catch (_: IllegalArgumentException) {
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }
}

internal fun photoLocation(file: java.io.File): LocationFix? = try {
    androidx.exifinterface.media.ExifInterface(file).latLong?.let {
        LocationFix(it[0], it[1], 0f, 0L)
    }
} catch (_: Exception) { null }

internal fun writePhotoLocation(file: java.io.File, fix: LocationFix) {
    androidx.exifinterface.media.ExifInterface(file).apply {
        setLatLong(fix.latitude, fix.longitude)
        saveAttributes()
    }
}
