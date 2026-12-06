package com.example.ecoeye.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ecoeye.BuildConfig
import com.example.ecoeye.data.*
import com.example.ecoeye.ui.DiscoveryLoadState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.launch
import java.io.File

@Composable
internal fun MapScreen(loadState: DiscoveryLoadState, records: List<Discovery>, photoFile: (String) -> File?, initialPin: String?, onOpen: (String) -> Unit,
    onRemove: (String) -> Unit, onAlert: (String, Boolean) -> Unit,
    onManual: (String, Double, Double) -> Unit, onHistory: () -> Unit, onRetry: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var map by remember { mutableStateOf<GoogleMap?>(null) }
    var reminder by remember { mutableStateOf<String?>(null) }
    var locationError by remember { mutableStateOf(false) }
    fun locate() { scope.launch {
        val fix = captureLocation(context)
        val googleMap = map
        if (fix != null && googleMap != null) {
            try { googleMap.isMyLocationEnabled = true } catch (_: SecurityException) { }
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(fix.latitude, fix.longitude), 16f))
            locationError = false
        } else locationError = true
    } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { locate() }
    ReminderPermission(reminder, { reminder = null }, { onAlert(it, true) })
    if (loadState !is DiscoveryLoadState.Ready) {
        Column(Modifier.padding(16.dp)) {
            if (loadState is DiscoveryLoadState.Loading) CircularProgressIndicator()
            else { Text("Could not load plants"); TextButton(onClick = onRetry) { Text("Retry") } }
        }
        return
    }
    val pinned = records.filter { it.saved && it.pinned && it.latitude != null && it.longitude != null }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Map", style = MaterialTheme.typography.headlineMedium)
            Row {
                TextButton(onClick = onHistory) { Text("History") }
                TextButton(enabled = map != null && pinned.isNotEmpty(), onClick = {
                    val googleMap = map ?: return@TextButton
                    if (pinned.size == 1) googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(pinned[0].latitude!!, pinned[0].longitude!!), 16f))
                    else {
                        val bounds = LatLngBounds.Builder().apply { pinned.forEach { include(LatLng(it.latitude!!, it.longitude!!)) } }.build()
                        googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 80))
                    }
                }) { Text("Show all pins") }
                TextButton(enabled = map != null, onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) locate()
                    else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }) { Text("My location") }
            }
            if (locationError) Text("Current location is unavailable.")
        }
        item {
            if (BuildConfig.MAPS_CONFIGURED) PlantMap(pinned, { map = it }, onOpen)
            else Text("Map is unavailable until a Maps API key is configured. Your pins are listed below.")
        }
        if (pinned.isEmpty()) item { Text("No pinned plants yet.") }
        items(pinned, key = { it.id }) { item ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.common ?: item.scientific, style = MaterialTheme.typography.titleMedium)
                    Row {
                        TextButton(onClick = { onOpen(item.id) }) { Text("Details") }
                        TextButton(onClick = { onRemove(item.id) }) { Text("Unpin") }
                    }
                    Row {
                        Checkbox(checked = item.notifyNearby, onCheckedChange = { if (it) reminder = item.id else onAlert(item.id, false) })
                        Text("Nearby reminders")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlantMap(records: List<Discovery>, onMap: (GoogleMap) -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context).apply { onCreate(null) } }
    var map by remember { mutableStateOf<GoogleMap?>(null) }
    val open by rememberUpdatedState(onOpen)
    DisposableEffect(mapView, owner) {
        val observer = LifecycleEventObserver { _, event -> when (event) {
            Lifecycle.Event.ON_START -> mapView.onStart()
            Lifecycle.Event.ON_RESUME -> mapView.onResume()
            Lifecycle.Event.ON_PAUSE -> mapView.onPause()
            Lifecycle.Event.ON_STOP -> mapView.onStop()
            else -> Unit
        } }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); mapView.onPause(); mapView.onStop(); mapView.onDestroy() }
    }
    AndroidView(factory = { mapView.apply { getMapAsync { map = it; onMap(it) } } }, modifier = Modifier.fillMaxWidth().height(300.dp))
    LaunchedEffect(map, records) {
        val googleMap = map ?: return@LaunchedEffect
        googleMap.clear()
        googleMap.setOnMarkerClickListener { marker -> (marker.tag as? String)?.let(open); true }
        records.forEach { record -> googleMap.addMarker(MarkerOptions().position(LatLng(record.latitude!!, record.longitude!!)).title(record.common ?: record.scientific))?.tag = record.id }
        records.firstOrNull()?.let { googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude!!, it.longitude!!), 14f)) }
    }
}
