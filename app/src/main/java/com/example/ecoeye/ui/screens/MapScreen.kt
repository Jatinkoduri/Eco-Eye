package com.example.ecoeye.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ecoeye.BuildConfig
import com.example.ecoeye.R
import com.example.ecoeye.data.*
import com.example.ecoeye.ui.components.decodePhoto
import com.example.ecoeye.ui.components.rememberPhoto
import com.example.ecoeye.ui.components.localizedLabel
import com.example.ecoeye.ui.components.localized
import com.example.ecoeye.ui.DiscoveryLoadState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MapScreen(loadState: DiscoveryLoadState, records: List<Discovery>, photoFile: (String) -> File?, initialPin: String?, onOpen: (String) -> Unit,
                       onRemove: (String) -> Unit, onAlert: (String, Boolean) -> Unit,
                       onManual: (String, Double, Double) -> Unit, onHistory: () -> Unit, onRetry: () -> Unit) {
    val context = LocalContext.current
    val walking by WalkService.active.collectAsState()
    var selected by remember { mutableStateOf<String?>(initialPin) }
    LaunchedEffect(initialPin) { if (initialPin != null) selected = initialPin }
    var placement by remember { mutableStateOf<String?>(null) }
    var permissionError by remember { mutableStateOf(false) }
    fun startWalk() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val notices = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        val locationEnabled = LocationManagerCompat.isLocationEnabled(context.getSystemService(LocationManager::class.java))
        if ((!fine && !coarse) || !notices || !locationEnabled) { permissionError = true; return }
        try { ContextCompat.startForegroundService(context, Intent(context, WalkService::class.java)); permissionError = false }
        catch (_: SecurityException) { permissionError = true }
        catch (_: IllegalStateException) { permissionError = true }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { startWalk() }
    if (loadState !is DiscoveryLoadState.Ready) {
        Column(Modifier.padding(16.dp)) {
            if (loadState is DiscoveryLoadState.Loading) CircularProgressIndicator()
            else { Text(stringResource(R.string.ui_could_not_load_discoveries)); TextButton(onClick = onRetry) { Text(stringResource(R.string.ui_retry)) } }
        }
        return
    }
    val pinned = records.filter { it.latitude != null && it.longitude != null }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(selected, pinned) {
        val index = pinned.indexOfFirst { it.id == selected }
        if (index >= 0) listState.animateScrollToItem(index + 3)
    }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(stringResource(R.string.nav_map), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.map_explanation))
            FlowRow {
                Button(onClick = {
                    if (walking) context.startService(Intent(context, WalkService::class.java).setAction(WalkService.STOP))
                    else permission.launch(buildList {
                        add(Manifest.permission.ACCESS_FINE_LOCATION); add(Manifest.permission.ACCESS_COARSE_LOCATION)
                        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                    }.toTypedArray())
                }) { Text(stringResource(if (walking) R.string.walk_stop else R.string.walk_start)) }
                TextButton(onClick = onHistory) { Text(stringResource(R.string.nav_history)) }
            }
            if (permissionError) Text(stringResource(R.string.walk_permission_error), color = MaterialTheme.colorScheme.error)
        }
        item {
            if (BuildConfig.MAPS_CONFIGURED) {
                if (placement != null) Text(stringResource(R.string.map_long_press))
                DiscoveryMap(pinned, photoFile, { id ->
                    selected = id
                    val index = pinned.indexOfFirst { it.id == id }
                    if (index >= 0) scope.launch { listState.animateScrollToItem(index + 3) }
                }, { lat, lon ->
                    placement?.let { onManual(it, lat, lon) }; placement = null
                })
            } else Text(stringResource(R.string.map_unavailable))
        }
        item { Text(stringResource(R.string.map_pins), style = MaterialTheme.typography.titleLarge) }
        if (pinned.isEmpty()) item { Text(stringResource(R.string.map_empty)) }
        items(pinned, key = { it.id }) { item ->
            Card(onClick = { selected = if (selected == item.id) null else item.id }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val photo = rememberPhoto(item.photo?.let(photoFile)?.let(Uri::fromFile), 128)
                        if (photo != null) Image(photo.asImageBitmap(), contentDescription = stringResource(R.string.map_photo), modifier = Modifier.size(60.dp))
                        Column { Text(item.plant().localized().name, style = MaterialTheme.typography.titleMedium); Text(item.plant().risk.localizedLabel()) }
                    }
                    if (selected == item.id) {
                        TextButton(onClick = { onOpen(item.id) }) { Text(stringResource(R.string.map_open_details)) }
                        TextButton(onClick = { onRemove(item.id); selected = null }) { Text(stringResource(R.string.map_remove_pin)) }
                        val eligible = item.alertPin()?.eligible() == true
                        Row(Modifier.fillMaxWidth().toggleable(value = item.notifyNearby, enabled = eligible, role = Role.Checkbox,
                            onValueChange = { onAlert(item.id, it) }).semantics(mergeDescendants = true) {}) {
                            Checkbox(checked = item.notifyNearby, onCheckedChange = null, enabled = eligible)
                            Text(stringResource(R.string.map_notify))
                        }
                        if (!eligible) Text(stringResource(R.string.map_ineligible))
                    }
                }
            }
        }
        if (BuildConfig.MAPS_CONFIGURED) {
            item { Text(stringResource(R.string.map_place_heading), style = MaterialTheme.typography.titleLarge) }
            items(records.filter { it.latitude == null }, key = { "unplaced-${it.id}" }) { item ->
                TextButton(onClick = { placement = item.id }) { Text(stringResource(R.string.map_place, item.common ?: item.scientific)) }
            }
        }
    }
}

@Composable
private fun DiscoveryMap(records: List<Discovery>, photoFile: (String) -> File?, onSelect: (String) -> Unit, onPlace: (Double, Double) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context).apply { onCreate(null) } }
    var map by remember { mutableStateOf<com.google.android.gms.maps.GoogleMap?>(null) }
    val select by rememberUpdatedState(onSelect)
    val place by rememberUpdatedState(onPlace)
    DisposableEffect(mapView, owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); mapView.onPause(); mapView.onStop(); mapView.onDestroy() }
    }
    AndroidView(factory = { mapView.apply { getMapAsync { map = it } } }, modifier = Modifier.fillMaxWidth().height(300.dp))
    LaunchedEffect(map, records) {
        val googleMap = map ?: return@LaunchedEffect
        googleMap.clear()
        googleMap.setOnMarkerClickListener { marker -> (marker.tag as? String)?.let(select); true }
        googleMap.setOnMapLongClickListener { place(it.latitude, it.longitude) }
        records.forEach { record ->
            val position = LatLng(record.latitude!!, record.longitude!!)
            val image = withContext(Dispatchers.IO) { record.photo?.let(photoFile)?.let { decodePhoto(context, Uri.fromFile(it), 96) } }
            val options = MarkerOptions().position(position).title(record.common ?: record.scientific)
            if (image != null) options.icon(BitmapDescriptorFactory.fromBitmap(android.graphics.Bitmap.createScaledBitmap(image, 96, 96, false)))
            googleMap.addMarker(options)?.tag = record.id
        }
        records.firstOrNull()?.let { googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude!!, it.longitude!!), 14f)) }
    }
}
