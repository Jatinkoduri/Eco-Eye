package com.example.ecoeye.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ecoeye.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import com.example.ecoeye.data.*
import com.example.ecoeye.data.model.*
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.*

// ---------- Camera ----------
@Composable
internal fun CameraScreen(onClose: () -> Unit, onCaptured: (String, LocationFix?, Long) -> Unit, onGallery: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val executor = remember(context) { androidx.core.content.ContextCompat.getMainExecutor(context) }
    var permitted by remember { mutableStateOf(androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    var busy by remember { mutableStateOf(false) }
    var locationAsked by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var capture by remember { mutableStateOf<androidx.camera.core.ImageCapture?>(null) }
    var provider by remember { mutableStateOf<androidx.camera.lifecycle.ProcessCameraProvider?>(null) }
    var cameraActive by remember { mutableStateOf(true) }
    var front by rememberSaveable { mutableStateOf(false) }
    var flash by rememberSaveable { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var canSwitch by remember { mutableStateOf(false) }
    var locationFix by remember { mutableStateOf<LocationFix?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var locating by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    var locationSettings by remember { mutableStateOf(false) }
    var viewport by remember { mutableStateOf<androidx.camera.core.ViewPort?>(null) }
    val previewView = remember(context) { androidx.camera.view.PreviewView(context) }
    fun refreshLocation() {
        if (locating) return
        locating = true
        locationMessage = context.getString(R.string.camera_finding_location)
        scope.launch {
            locationFix = captureLocation(context)
            locating = false
            locationMessage = if (locationFix == null) context.getString(R.string.camera_location_lookup_failed) else context.getString(R.string.camera_location_ready)
            delay(2500)
            locationMessage = null
        }
    }
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                 androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED)) refreshLocation()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(Unit) { onDispose { cameraActive = false; provider?.unbindAll() } }
    val cameraPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { permitted = it }
    val locationPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) refreshLocation() else locationSettings = true
    }
    LaunchedEffect(Unit) { if (!permitted) cameraPermission.launch(android.Manifest.permission.CAMERA) }
    LaunchedEffect(permitted) {
        if (permitted) {
            val fine = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val coarse = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (fine || coarse) refreshLocation()
        }
    }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    LaunchedEffect(permitted) {
        if (permitted) {
            val future = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(context)
            future.addListener({ try { if (cameraActive) provider = future.get() } catch (_: Exception) { failed = true } }, executor)
        }
    }
    LaunchedEffect(provider, front, viewport) {
        val cameraProvider = provider ?: return@LaunchedEffect
        val cameraViewport = viewport ?: return@LaunchedEffect
        try {
            capture = null
            val selector = if (front) androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA else androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
            val other = if (front) androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA else androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA
            canSwitch = cameraProvider.hasCamera(other)
            val preview = androidx.camera.core.Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val image = androidx.camera.core.ImageCapture.Builder()
                .setCaptureMode(androidx.camera.core.ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setTargetRotation(previewView.display.rotation).build()
            val group = androidx.camera.core.UseCaseGroup.Builder().addUseCase(preview).addUseCase(image).setViewPort(cameraViewport).build()
            cameraProvider.unbindAll()
            val camera = cameraProvider.bindToLifecycle(owner, selector, group)
            hasFlash = camera.cameraInfo.hasFlashUnit()
            if (!hasFlash) flash = false
            image.flashMode = if (hasFlash && flash) androidx.camera.core.ImageCapture.FLASH_MODE_ON else androidx.camera.core.ImageCapture.FLASH_MODE_OFF
            capture = image
            failed = false
        } catch (_: Exception) { failed = true; hasFlash = false }
    }
    val locationPermissionGranted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val locationEnabled = androidx.core.location.LocationManagerCompat.isLocationEnabled(context.getSystemService(android.location.LocationManager::class.java))
    val readyLocation = locationPermissionGranted && locationEnabled && locationFix?.let { now - it.atMillis in 0..30_000 } == true
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (permitted) androidx.compose.ui.viewinterop.AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize().onSizeChanged {
            previewView.post { if (cameraActive) viewport = previewView.viewPort }
        })
        Box(Modifier.fillMaxWidth().height(190.dp).align(Alignment.TopCenter).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))))
        Box(Modifier.fillMaxWidth().height(240.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))))
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CameraIconButton(stringResource(R.string.camera_back), onClose) { Icon(Icons.Filled.ArrowBack, null, tint = Color.White) }
            Text(stringResource(R.string.ui_camera), Modifier.weight(1f).padding(start = 8.dp).semantics { heading() }, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            CameraIconButton(stringResource(if (locating) R.string.camera_finding_location else if (readyLocation) R.string.camera_location_ready else R.string.camera_location_unavailable), {
                if (!locationPermissionGranted) {
                    if (locationAsked) locationSettings = true
                    else { locationAsked = true; locationPermission.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }
                } else if (!locationEnabled) locationSettings = true
                else refreshLocation()
            }) {
                if (locating) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                else LocationStatusIcon(if (readyLocation) LocationStatus.Ready else LocationStatus.Unavailable)
            }
            Spacer(Modifier.width(8.dp))
            CameraIconButton(if (!hasFlash) stringResource(R.string.camera_flash_unavailable) else if (flash) stringResource(R.string.camera_flash_on) else stringResource(R.string.camera_flash_off), {
                flash = !flash
                capture?.flashMode = if (flash) androidx.camera.core.ImageCapture.FLASH_MODE_ON else androidx.camera.core.ImageCapture.FLASH_MODE_OFF
            }, enabled = hasFlash && !busy) { Icon(if (flash) Icons.Filled.FlashOn else Icons.Filled.FlashOff, null, tint = if (hasFlash) Color.White else Color.White.copy(alpha = 0.4f)) }
        }
        locationMessage?.let { message ->
            Text(message, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp).background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp), color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
        if (!permitted || failed) Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (!permitted) stringResource(R.string.camera_permission_needed) else stringResource(R.string.camera_failed), color = Color.White, textAlign = TextAlign.Center)
            if (!permitted) TextButton(onClick = { cameraPermission.launch(android.Manifest.permission.CAMERA) }) { Text(stringResource(R.string.camera_allow), color = Color.White) }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CameraIconButton(stringResource(R.string.camera_gallery), onGallery, enabled = !busy) { Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(28.dp), tint = Color.White) }
                Text(stringResource(R.string.camera_gallery), color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
            Box(Modifier.size(88.dp).background(UiLeaf, CircleShape).padding(6.dp).background(Color.White, CircleShape)
                .clickable(enabled = permitted && capture != null && !busy, role = Role.Button, onClickLabel = stringResource(R.string.camera_take_photo)) {
                    busy = true
                    failed = false
                    val started = SystemClock.elapsedRealtime()
                    val fix = locationFix?.takeIf { locationPermissionGranted && locationEnabled && System.currentTimeMillis() - it.atMillis in 0..30_000 }
                    val imageCapture = capture
                    val mirror = front
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            try {
                                val directory = java.io.File(context.cacheDir, "captures").apply { mkdirs() }
                                java.io.File.createTempFile("capture_", ".jpg", directory)
                            } catch (_: Exception) { null }
                        }
                        if (file == null || imageCapture == null) { busy = false; failed = true; return@launch }
                        val metadata = androidx.camera.core.ImageCapture.Metadata().apply { isReversedHorizontal = mirror }
                        imageCapture.targetRotation = previewView.display.rotation
                        val options = androidx.camera.core.ImageCapture.OutputFileOptions.Builder(file).setMetadata(metadata).build()
                        imageCapture.takePicture(options, executor, object : androidx.camera.core.ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(result: androidx.camera.core.ImageCapture.OutputFileResults) {
                                val completed = SystemClock.elapsedRealtime()
                                if (com.example.ecoeye.BuildConfig.DEBUG) Log.d("EcoEyeCameraTiming", "shutter_to_saved_ms=${completed - started}")
                                scope.launch {
                                    val recorded = withContext(Dispatchers.IO) {
                                        try { if (fix != null) writePhotoLocation(file, fix) } catch (_: Exception) { }
                                        photoLocation(file)
                                    }
                                    busy = false
                                    onCaptured(file.absolutePath, recorded, completed)
                                }
                            }
                            override fun onError(error: androidx.camera.core.ImageCaptureException) {
                                scope.launch { withContext(Dispatchers.IO) { file.delete() }; busy = false; failed = true }
                            }
                        })
                    }
                }.semantics { contentDescription = context.getString(R.string.camera_take_photo) }, contentAlignment = Alignment.Center) {
                if (busy) CircularProgressIndicator(Modifier.size(36.dp), color = UiForest)
            }
            CameraIconButton(stringResource(R.string.camera_switch), { front = !front }, enabled = canSwitch && !busy) { Icon(Icons.Filled.Cameraswitch, null, Modifier.size(28.dp), tint = if (canSwitch) Color.White else Color.White.copy(alpha = 0.4f)) }
        }
    }
    if (locationSettings) AlertDialog(
        onDismissRequest = { locationSettings = false },
        title = { Text(stringResource(R.string.camera_location_settings_title)) },
        text = { Text(stringResource(if (!locationPermissionGranted) R.string.camera_location_permission_settings else R.string.camera_location_device_settings)) },
        confirmButton = { TextButton(onClick = {
            locationSettings = false
            val intent = if (!locationPermissionGranted) android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}")) else android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            context.startActivity(intent)
        }) { Text(stringResource(R.string.camera_open_settings)) } },
        dismissButton = { TextButton(onClick = { locationSettings = false }) { Text(stringResource(R.string.close)) } }
    )
}

@Composable
private fun CameraIconButton(label: String, onClick: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape).semantics { contentDescription = label }) { content() }
}

private enum class LocationStatus { Unavailable, Ready, Recorded }

@Composable
private fun LocationStatusIcon(status: LocationStatus) {
    val color = when (status) { LocationStatus.Unavailable -> Color(0xFFFF4B55); LocationStatus.Ready -> Color.White; LocationStatus.Recorded -> Color(0xFF39A72D) }
    val label = stringResource(when (status) { LocationStatus.Unavailable -> R.string.camera_location_unavailable; LocationStatus.Ready -> R.string.camera_location_ready; LocationStatus.Recorded -> R.string.camera_location_recorded })
    Box(Modifier.size(30.dp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Map, null, Modifier.size(27.dp), tint = color)
        if (status == LocationStatus.Unavailable) Canvas(Modifier.fillMaxSize()) { drawLine(color, Offset(size.width * .12f, size.height * .88f), Offset(size.width * .88f, size.height * .12f), strokeWidth = 3.dp.toPx()) }
        if (status == LocationStatus.Recorded) Icon(Icons.Filled.CheckCircle, null, Modifier.size(15.dp).align(Alignment.BottomEnd).background(Color.White, CircleShape), tint = color)
    }
}

@Composable
internal fun PhotoReviewScreen(
    photoUri: Uri?, busy: Boolean, onClose: () -> Unit, onRetake: () -> Unit, onContinue: () -> Unit, onDemo: () -> Unit,
    replacementLabel: String = stringResource(R.string.ui_retake), imageDescription: String = stringResource(R.string.ui_captured_photo),
    locationRecorded: Boolean? = null, captureCompletedAt: Long? = null
) {
    val photo = rememberPhoto(photoUri)
    LaunchedEffect(photo, captureCompletedAt) {
        if (photo != null && captureCompletedAt != null && com.example.ecoeye.BuildConfig.DEBUG) Log.d("EcoEyeCameraTiming", "saved_to_review_photo_ms=${SystemClock.elapsedRealtime() - captureCompletedAt}")
    }
    val compact = compactScreen()
    Column(Modifier.fillMaxSize().then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
            Text(stringResource(R.string.ui_review_photo), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            locationRecorded?.let { LocationStatusIcon(if (it) LocationStatus.Recorded else LocationStatus.Unavailable) }
        }
        Box((if (compact) Modifier.height(180.dp) else Modifier.weight(1f)).fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF111A14)), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(photo.asImageBitmap(), imageDescription, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                Text(stringResource(R.string.ui_loading_photo_if_it_cannot_be_displa), color = Color.White, textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.ui_identify_with_pl_ntnet), enabled = photo != null && !busy, onClick = onContinue)
            SecondaryButton(stringResource(R.string.ui_try_demo_results), enabled = photo != null && !busy, onClick = onDemo)
            SecondaryButton(replacementLabel, enabled = !busy, onClick = onRetake)
        }
    }
}

// ---------- Gallery ----------
@Composable
internal fun GalleryScreen(onClose: () -> Unit, onBrowse: () -> Unit, busy: Boolean) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
            Text(stringResource(R.string.intro_photo_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.PhotoLibrary, null, tint = UiForest, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.ui_choose_a_photo_from_your_device_to_r),
                color = UiInk, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            PrimaryButton(if (busy) stringResource(R.string.ui_importing_photo) else stringResource(R.string.ui_choose_device_photo), enabled = !busy, onClick = onBrowse)
        }
    }
}

// ---------- Identification ----------
@Composable
internal fun IdentificationScreen(
    state: com.example.ecoeye.ui.IdentificationState,
    settings: com.example.ecoeye.ui.SettingsState, onRetrySettings: () -> Unit,
    onRetry: () -> Unit, onChooseAnother: () -> Unit, onClose: () -> Unit,
    onConfirm: (com.example.ecoeye.ui.Candidate, Boolean) -> Unit
) {
    val results = state as? com.example.ecoeye.ui.IdentificationState.Results
    // Saveable so the chosen candidate survives activity recreation (e.g. a per-app language change).
    var chosen by rememberSaveable(results) { mutableIntStateOf(0) }
    val compact = compactScreen()
    val scrollWhole = compact && !landscapeScreen()
    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar(if (results != null) stringResource(R.string.ui_possible_matches) else stringResource(R.string.ui_plant_identification), onClose)
        Column((if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (state) {
                is com.example.ecoeye.ui.IdentificationState.Loading -> {
                    CircularProgressIndicator(color = UiForest)
                    Text(stringResource(R.string.ui_identifying_your_photo_with_pl_ntnet), color = UiInk)
                }
                is com.example.ecoeye.ui.IdentificationState.Idle -> {
                    Text(stringResource(R.string.ui_the_previous_request_was_interrupted), color = UiInk)
                    PrimaryButton(stringResource(R.string.ui_retry), onClick = onRetry)
                }
                is com.example.ecoeye.ui.IdentificationState.Error -> {
                    Text(stringResource(state.message), color = UiInk)
                    PrimaryButton(stringResource(R.string.ui_retry), onClick = onRetry)
                }
                is com.example.ecoeye.ui.IdentificationState.Results -> {
                    Text(if (state.demo) stringResource(R.string.ui_demo_sample_results_not_based_on_you) else stringResource(R.string.ui_pl_ntnet_estimates_not_proof_of_iden), color = UiMuted)
                    if (state.candidates.isEmpty()) {
                        Text(stringResource(R.string.ui_no_plant_matches_found_try_another_p), color = UiInk)
                        PrimaryButton(stringResource(R.string.ui_retry), onClick = onRetry)
                    }
                    state.candidates.forEachIndexed { index, candidate ->
                        val selected = chosen == index
                        Card(
                            colors = CardDefaults.cardColors(containerColor = if (selected) UiMint else UiSurface),
                            border = if (selected) BorderStroke(2.dp, UiForest) else null,
                            shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = { chosen = index })) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    // Demo candidates are curated catalog plants; live names come from the provider as returned.
                                    Text((if (state.demo) curatedName(candidate.scientific) else null) ?: candidate.common ?: candidate.scientific, fontWeight = FontWeight.Bold, color = UiInk)
                                    Text(candidate.scientific, color = UiMuted, style = MaterialTheme.typography.bodySmall)
                                    candidate.family?.let { Text(it, color = UiMuted, style = MaterialTheme.typography.bodySmall) }
                                }
                                candidate.score?.let { Text(formatPercent(it, 1), color = UiForest) }
                                RadioButton(selected = selected, onClick = null)
                            }
                        }
                    }
                    if (!state.demo) Text(stringResource(R.string.ui_identification_powered_by_pl_ntnet), style = MaterialTheme.typography.bodySmall, color = UiMuted)
                }
            }
            if (state !is com.example.ecoeye.ui.IdentificationState.Loading) {
                SecondaryButton(stringResource(R.string.ui_choose_another_photo), onClick = onChooseAnother)
            }
        }
        if (results != null && results.candidates.isNotEmpty()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 20.dp)) {
                if (settings is com.example.ecoeye.ui.SettingsState.Error) {
                    Text(stringResource(R.string.ui_settings_are_unavailable_retry_befor), color = UiMuted)
                    TextButton(onClick = onRetrySettings) { Text(stringResource(R.string.ui_retry_settings)) }
                } else if (settings !is com.example.ecoeye.ui.SettingsState.Ready || settings.writing) {
                    Text(stringResource(R.string.ui_loading_settings), color = UiMuted)
                }
                PrimaryButton(stringResource(R.string.ui_confirm_match), enabled = settings is com.example.ecoeye.ui.SettingsState.Ready && !settings.writing) { onConfirm(results.candidates[chosen], results.demo) }
            }
        }
    }
}
