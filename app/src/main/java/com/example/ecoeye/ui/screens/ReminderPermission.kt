package com.example.ecoeye.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.ecoeye.data.NearbyGeofences

@Composable
internal fun ReminderPermission(id: String?, onClose: () -> Unit, onEnabled: (String) -> Unit) {
    val context = LocalContext.current
    var requesting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    fun granted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    val background = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        requesting = false
        if (NearbyGeofences.hasPermissions(context) && id != null) { onEnabled(id); onClose() } else error = true
    }
    fun requestBackground() {
        if (Build.VERSION.SDK_INT >= 29 && !granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) background.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        else { requesting = false; if (NearbyGeofences.hasPermissions(context) && id != null) { onEnabled(id); onClose() } else error = true }
    }
    val notification = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { requestBackground() }
    fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) notification.launch(Manifest.permission.POST_NOTIFICATIONS)
        else requestBackground()
    }
    val foreground = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (granted(Manifest.permission.ACCESS_FINE_LOCATION)) requestNotifications() else { requesting = false; error = true }
    }
    if (id != null) AlertDialog(
        onDismissRequest = { if (!requesting) onClose() },
        title = { Text("Nearby reminders") },
        text = { Text(if (error) "Reminders need precise location, background location (Allow all the time), and notifications. Your pin is saved; you can enable reminders later." else "Get a notification when you return near this plant. Allow precise location, notifications, and background location (Allow all the time). Your pin works without reminders.") },
        confirmButton = { TextButton(enabled = !requesting, onClick = {
            requesting = true; error = false
            if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) foreground.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) else requestNotifications()
        }) { Text("Enable") } },
        dismissButton = { TextButton(enabled = !requesting, onClick = onClose) { Text("Not now") } }
    )
}
