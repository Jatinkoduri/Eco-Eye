package com.example.ecoeye.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.ecoeye.MainActivity
import com.example.ecoeye.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

internal class WalkService : Service(), LocationListener {
    companion object {
        const val STOP = "com.example.ecoeye.STOP_WALK"
        const val PIN_ID = "com.example.ecoeye.PIN_ID"
        val active = MutableStateFlow(false)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val tracker = ApproachTracker()
    private var records = emptyList<Discovery>()
    private lateinit var manager: LocationManager
    private lateinit var notifications: NotificationManager

    override fun onCreate() {
        super.onCreate()
        manager = getSystemService(LocationManager::class.java)
        notifications = getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel("walk", getString(R.string.walk_channel), NotificationManager.IMPORTANCE_LOW))
        notifications.createNotificationChannel(NotificationChannel("nearby", getString(R.string.nearby_channel), NotificationManager.IMPORTANCE_DEFAULT))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { active.value = false; stopSelf(); return START_NOT_STICKY }
        if (active.value) return START_NOT_STICKY
        val stop = PendingIntent.getService(this, 1, Intent(this, WalkService::class.java).setAction(STOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 2, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, "walk")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle(getString(R.string.walk_running))
            .setContentText(getString(R.string.walk_description)).setContentIntent(open).setOngoing(true)
            .addAction(0, getString(R.string.walk_stop), stop).build()
        try {
            startForeground(3019, notification)
            val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!fine && !coarse) { stopSelf(); return START_NOT_STICKY }
            val provider = when {
                fine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> { stopSelf(); return START_NOT_STICKY }
            }
            manager.requestLocationUpdates(provider, 3000L, 1f, this)
            active.value = true
            scope.launch {
                try {
                    DiscoveryRepository.get(this@WalkService).records.collect { updated ->
                        val enabled = updated.filter { it.alertPin()?.let { pin -> pin.enabled && pin.eligible() } == true }.map { it.id }.toSet()
                        records.filter { it.id !in enabled }.forEach { notifications.cancel(it.id, 3020) }
                        records = updated
                        tracker.update(updated.mapNotNull { it.alertPin() }, LocationFix(0.0, 0.0, 100f, 1), System.currentTimeMillis())
                    }
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { active.value = false; stopSelf() }
            }
        } catch (_: SecurityException) { stopSelf() }
        catch (_: IllegalArgumentException) { stopSelf() }
        return START_NOT_STICKY
    }

    override fun onLocationChanged(location: Location) {
        if (!active.value || !location.hasAccuracy()) return
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val notices = NotificationManagerCompat.from(this).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        if ((!fine && !coarse) || !notices) { active.value = false; stopSelf(); return }
        val current = LocationFix(location.latitude, location.longitude, location.accuracy, location.time)
        tracker.update(records.mapNotNull { it.alertPin() }, current, System.currentTimeMillis()).forEach { id ->
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return@forEach
            val target = Intent(this, MainActivity::class.java).putExtra(PIN_ID, id).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pending = PendingIntent.getActivity(this, id.hashCode(), target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notice = NotificationCompat.Builder(this, "nearby").setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(getString(R.string.nearby_title)).setContentText(getString(R.string.nearby_open))
                .setContentIntent(pending).setAutoCancel(true).build()
            notifications.notify(id, 3020, notice)
        }
    }
    override fun onProviderDisabled(provider: String) { stopSelf() }
    override fun onDestroy() {
        active.value = false
        try { manager.removeUpdates(this) } catch (_: SecurityException) { }
        records.forEach { notifications.cancel(it.id, 3020) }
        tracker.reset()
        scope.cancel()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
