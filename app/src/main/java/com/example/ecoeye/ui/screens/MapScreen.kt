package com.example.ecoeye.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ecoeye.BuildConfig
import com.example.ecoeye.R
import com.example.ecoeye.data.*
import com.example.ecoeye.ui.DiscoveryLoadState
import com.example.ecoeye.ui.components.rememberPhoto
import com.example.ecoeye.ui.components.localized
import com.example.ecoeye.ui.theme.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

internal fun distanceMeters(fix: LocationFix, record: Discovery): Float {
    val result = FloatArray(1)
    Location.distanceBetween(fix.latitude, fix.longitude, record.latitude!!, record.longitude!!, result)
    return result[0]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapScreen(loadState: DiscoveryLoadState, records: List<Discovery>, photoFile: (String) -> File?, initialPin: String?, onOpen: (String) -> Unit,
    onRemove: (String) -> Unit, onAlert: (String, Boolean) -> Unit,
    onManual: (String, Double, Double) -> Unit, onHistory: () -> Unit, onRetry: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheet = rememberBottomSheetScaffoldState()
    var map by remember { mutableStateOf<GoogleMap?>(null) }
    var reminder by remember { mutableStateOf<String?>(null) }
    var fix by remember { mutableStateOf<LocationFix?>(null) }
    var nearest by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }
    var locationForSort by remember { mutableStateOf(false) }
    fun hasLocationPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    fun locate(forSort: Boolean) { scope.launch {
        locating = true
        val current = captureLocation(context)
        locating = false
        if (current == null) {
            fix = null
            nearest = false
            locationError = if (!hasLocationPermission()) "Location permission is denied. Allow location to sort by distance." else "Current location is unavailable. Turn on location and try again."
        } else {
            fix = current
            locationError = null
            if (forSort) nearest = true
            else map?.let { googleMap ->
                try { googleMap.isMyLocationEnabled = true } catch (_: SecurityException) { }
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(current.latitude, current.longitude), 16f))
            }
        }
    } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasLocationPermission()) locate(locationForSort)
        else { fix = null; nearest = false; locationError = "Location permission is denied. Allow location to sort by distance." }
    }
    fun requestLocation(forSort: Boolean) {
        locationForSort = forSort
        if (hasLocationPermission()) locate(forSort)
        else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    ReminderPermission(reminder, { reminder = null }, { onAlert(it, true) })
    if (loadState !is DiscoveryLoadState.Ready) {
        Column(Modifier.padding(16.dp)) {
            if (loadState is DiscoveryLoadState.Loading) CircularProgressIndicator()
            else { Text("Could not load plants"); TextButton(onClick = onRetry) { Text("Retry") } }
        }
        return
    }
    val pinned = records.filter { it.saved && it.pinned && it.latitude != null && it.longitude != null }
    val distances = if (nearest && fix != null) pinned.associate { it.id to distanceMeters(fix!!, it) } else emptyMap()
    val displayed = if (nearest && fix != null) pinned.sortedBy { distances[it.id] } else pinned
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Map", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, color = UiForest, fontWeight = FontWeight.Bold)
            TextButton(onClick = onHistory) { Text("History") }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val density = LocalDensity.current
            val peek = 88.dp
            val sheetHeight = maxHeight * 0.55f
            val sheetPixels = with(density) { maxHeight.toPx() - runCatching { sheet.bottomSheetState.requireOffset() }.getOrDefault((maxHeight - peek).toPx()) }
            val covered = with(density) { sheetPixels.coerceAtLeast(0f).toDp() }
            LaunchedEffect(map, sheetPixels) { map?.setPadding(0, 0, 0, (sheetPixels + with(density) { 58.dp.toPx() }).toInt()) }
            BottomSheetScaffold(
                scaffoldState = sheet, sheetPeekHeight = peek, sheetDragHandle = null,
                sheetContainerColor = UiSurface, sheetShadowElevation = 8.dp,
                sheetContent = {
                    Column(Modifier.fillMaxWidth().height(sheetHeight)) {
                        Column(Modifier.fillMaxWidth().height(peek).clickable {
                            scope.launch { if (sheet.bottomSheetState.currentValue == SheetValue.Expanded) sheet.bottomSheetState.partialExpand() else sheet.bottomSheetState.expand() }
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                            BottomSheetDefaults.DragHandle()
                            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Pinned plants", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = UiForest)
                                Text(pinned.size.toString(), color = UiMuted)
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !nearest, onClick = { nearest = false; locationError = null }, label = { Text("All pins") })
                            FilterChip(selected = nearest, onClick = { requestLocation(true) }, enabled = !locating, label = { Text("Nearest first") })
                        }
                        if (locating) Text("Finding current location…", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall)
                        locationError?.let { Text(it, Modifier.padding(horizontal = 20.dp), color = UiMuted, style = MaterialTheme.typography.bodySmall) }
                        if (pinned.isEmpty()) Text("No pinned plants yet.", Modifier.padding(20.dp), color = UiMuted)
                        else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                            items(displayed, key = { it.id }) { item ->
                                PinRow(item, photoFile, distances[item.id], { onOpen(item.id) }, { onRemove(item.id) }, {
                                    if (item.notifyNearby) onAlert(item.id, false) else reminder = item.id
                                })
                            }
                        }
                    }
                }
            ) { _ ->
                Box(Modifier.fillMaxSize()) {
                    if (BuildConfig.MAPS_CONFIGURED) PlantMap(pinned, initialPin, { map = it }, onOpen)
                    else Text("Map is unavailable until a Maps API key is configured. Your pins are listed below.", Modifier.padding(16.dp))
                    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = covered + 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(enabled = map != null && pinned.isNotEmpty(), onClick = {
                            val googleMap = map ?: return@FilledTonalButton
                            if (pinned.size == 1) googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(pinned[0].latitude!!, pinned[0].longitude!!), 16f))
                            else {
                                val bounds = LatLngBounds.Builder().apply { pinned.forEach { include(LatLng(it.latitude!!, it.longitude!!)) } }.build()
                                googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 40))
                            }
                        }) { Text("Show all pins") }
                        FilledTonalButton(enabled = map != null && !locating, onClick = { requestLocation(false) }) { Text("My location") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinRow(item: Discovery, photoFile: (String) -> File?, distance: Float?, onOpen: () -> Unit, onRemove: () -> Unit, onReminder: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val uri = item.photo?.let(photoFile)?.let(Uri::fromFile)
    val photo = rememberPhoto(uri, 256)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clickable(onClick = onOpen).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (photo != null) Image(photo.asImageBitmap(), stringResource(R.string.ui_submitted_photo), Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
            else Box(Modifier.size(52.dp).background(UiPale, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.LocalFlorist, null, tint = UiLeaf) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.plant().localized().name, fontWeight = FontWeight.SemiBold, color = UiInk)
                Text(if (item.notifyNearby) "Nearby reminder on" else "Nearby reminder off", color = UiMuted, style = MaterialTheme.typography.bodySmall)
                distance?.let { Text(if (it < 1000) "${it.toInt()} m away" else String.format(Locale.getDefault(), "%.1f km away", it / 1000), color = UiMuted, style = MaterialTheme.typography.bodySmall) }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.ui_view_plant), tint = UiMuted)
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More options for ${item.common ?: item.scientific}") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(if (item.notifyNearby) "Turn reminder off" else "Turn reminder on") }, onClick = { menu = false; onReminder() })
                DropdownMenuItem(text = { Text("Unpin") }, onClick = { menu = false; onRemove() })
            }
        }
    }
}

@Composable
private fun PlantMap(records: List<Discovery>, initialPin: String?, onMap: (GoogleMap) -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context).apply { onCreate(null) } }
    var map by remember { mutableStateOf<GoogleMap?>(null) }
    var positioned by remember { mutableStateOf(false) }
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
    AndroidView(factory = { mapView.apply { getMapAsync { map = it; onMap(it) } } }, modifier = Modifier.fillMaxSize())
    LaunchedEffect(map, records) {
        val googleMap = map ?: return@LaunchedEffect
        googleMap.clear()
        googleMap.uiSettings.isMyLocationButtonEnabled = false
        googleMap.setOnMarkerClickListener { marker -> (marker.tag as? String)?.let(open); true }
        records.forEach { record -> googleMap.addMarker(MarkerOptions().position(LatLng(record.latitude!!, record.longitude!!)).title(record.common ?: record.scientific))?.tag = record.id }
        if (!positioned) (records.firstOrNull { it.id == initialPin } ?: records.firstOrNull())?.let {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude!!, it.longitude!!), 14f))
            positioned = true
        }
    }
}
