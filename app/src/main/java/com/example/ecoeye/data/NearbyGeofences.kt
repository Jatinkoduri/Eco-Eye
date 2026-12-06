package com.example.ecoeye.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.ecoeye.MainActivity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object NearbyGeofences {
    const val RADIUS_METERS = 150f
    const val COOLDOWN_MILLIS = 60 * 60 * 1000L
    private const val CHANNEL = "plant_reminders"

    private fun intent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, GeofenceReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
    )

    fun hasPermissions(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
        (Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED) &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()

    suspend fun register(context: Context, item: Discovery) {
        val latitude = requireNotNull(item.latitude)
        val longitude = requireNotNull(item.longitude)
        check(hasPermissions(context))
        val geofence = Geofence.Builder().setRequestId(item.id).setCircularRegion(latitude, longitude, RADIUS_METERS)
            .setExpirationDuration(Geofence.NEVER_EXPIRE).setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER).build()
        // No initial ENTER: an already-nearby user must leave and return.
        val request = GeofencingRequest.Builder().setInitialTrigger(0).addGeofence(geofence).build()
        suspendCancellableCoroutine<Unit> { continuation ->
            try {
                LocationServices.getGeofencingClient(context).addGeofences(request, intent(context))
                    .addOnSuccessListener { if (continuation.isActive) continuation.resume(Unit) }
                    .addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
            } catch (e: SecurityException) { if (continuation.isActive) continuation.resumeWithException(e) }
        }
    }

    fun remove(context: Context, id: String) {
        LocationServices.getGeofencingClient(context).removeGeofences(listOf(id))
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id, 3020)
    }

    suspend fun restore(context: Context) {
        DiscoveryRepository.get(context).records.first().filter { it.saved && it.pinned && it.notifyNearby }
            .forEach { try { register(context, it) } catch (_: Exception) { } }
    }

    fun notify(context: Context, item: Discovery) {
        if (!hasPermissions(context) || !item.saved || !item.pinned || !item.notifyNearby) return
        val prefs = context.getSharedPreferences("nearby_cooldowns", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(item.id, 0L) < COOLDOWN_MILLIS) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Nearby plants", NotificationManager.IMPORTANCE_DEFAULT))
        val target = Intent(context, MainActivity::class.java).putExtra(WalkService.PIN_ID, item.id)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        target.data = android.net.Uri.parse("ecoeye://plant/${item.id}")
        val pending = PendingIntent.getActivity(context, 0, target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(item.common ?: item.scientific).setContentText("You are near a plant you pinned.")
            .setContentIntent(pending).setAutoCancel(true).build()
        try { manager.notify(item.id, 3020, notification); prefs.edit().putLong(item.id, now).apply() }
        catch (_: SecurityException) { }
    }
}

internal class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError() || event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return
        val ids = event.triggeringGeofences?.map { it.requestId }?.toSet().orEmpty()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { DiscoveryRepository.get(context).records.first().filter { it.id in ids }.forEach { NearbyGeofences.notify(context, it) } }
            finally { pending.finish() }
        }
    }
}

internal class GeofenceBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { NearbyGeofences.restore(context) } finally { pending.finish() }
        }
    }
}
