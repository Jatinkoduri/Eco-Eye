package com.example.ecoeye.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ecoeye.R
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

import com.example.ecoeye.data.*
import com.example.ecoeye.data.model.*
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.screens.*
import com.example.ecoeye.ui.components.importGalleryPhoto

private val mainTabs = listOf("home", "search", "map", "saved", "profile")
private val fullScreenRoutes = listOf("camera", "gallery", "galleryReview", "photoReview", "identifying", "savedConfirm", "introduction")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EcoEyeApp(requestedPin: String? = null, consumePin: () -> Unit = {}) {
    val context = LocalContext.current
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var selectedPlant by rememberSaveable { mutableStateOf(plants[0]) }
    val discoveries: DiscoveryViewModel = viewModel()
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { NearbyGeofences.restore(context) } }
    val settingsViewModel: SettingsViewModel = viewModel()
    val settingsState by settingsViewModel.controller.state.collectAsState()
    val activeSettings = (settingsState as? SettingsState.Ready)?.settings
    val loadState by discoveries.loadState.collectAsState()
    val records = (loadState as? DiscoveryLoadState.Ready)?.records.orEmpty()
    val savedPlants = records.filter { it.saved }
    val history = records.filter { it.inHistory }
    var selectedDiscovery by rememberSaveable { mutableStateOf<Discovery?>(null) }
    var flowId by rememberSaveable { mutableStateOf<String?>(null) }
    var demoMode by rememberSaveable { mutableStateOf(false) }
    val identification: IdentificationViewModel = viewModel()
    var pendingImportUri by rememberSaveable { mutableStateOf<String?>(null) }
    var importPermission by rememberSaveable { mutableStateOf(false) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var reviewedImport by rememberSaveable { mutableStateOf<String?>(null) }
    var acceptedImport by rememberSaveable { mutableStateOf<String?>(null) }
    var reviewedCapture by rememberSaveable { mutableStateOf<String?>(null) }
    var acceptedCapture by rememberSaveable { mutableStateOf<String?>(null) }
    var captureCompletedAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var reviewedLocation by rememberSaveable { mutableStateOf<LocationFix?>(null) }
    var acceptedLocation by rememberSaveable { mutableStateOf<LocationFix?>(null) }
    var lastTab by remember { mutableStateOf("home") }
    var mapPin by remember { mutableStateOf<String?>(null) }
    var reminderPrompt by remember { mutableStateOf<String?>(null) }
    fun pinPlant(id: String) {
        discoveries.pin(id)
        val prefs = context.getSharedPreferences("plant_map", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("reminder_offered", false)) {
            prefs.edit().putBoolean("reminder_offered", true).apply()
            reminderPrompt = id
        }
    }
    ReminderPermission(reminderPrompt, { reminderPrompt = null }, { discoveries.setNearbyAlert(it, true) })

    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    LaunchedEffect(current) { if (current in mainTabs) lastTab = current!! }

    // ----- navigation helpers -----
    fun go(route: String) = nav.navigate(route) { launchSingleTop = true }

    fun goTab(route: String) {
        if (current == route) return
        if (route == "home") {
            nav.popBackStack("home", inclusive = false)
        } else {
            nav.navigate(route) {
                popUpTo("home") { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(requestedPin, loadState) {
        val pin = requestedPin ?: return@LaunchedEffect
        if (loadState is DiscoveryLoadState.Ready) {
            records.firstOrNull { it.id == pin && it.saved }?.let { item ->
                selectedDiscovery = item
                selectedPlant = item.plant()
                go("details")
            }
            consumePin()
        }
    }

    fun startIdentify() = nav.navigate("identifying") {
        popUpTo("home") { inclusive = false }
        launchSingleTop = true
    }

    fun identify(demo: Boolean) {
        flowId = java.util.UUID.randomUUID().toString()
        demoMode = demo
        val uri = acceptedCapture?.let { captureUriFor(context, it) } ?: acceptedImport?.let { Uri.fromFile(File(it)) }
        if (demo) identification.demo(plants) else identification.start(context, uri, context.getString(R.string.backend_base_url))
        startIdentify()
    }

    fun openPlant(p: Plant) {
        selectedDiscovery = null
        selectedPlant = p
        go("details")
    }

    fun openDiscovery(id: String) {
        val item = records.firstOrNull { it.id == id } ?: return
        selectedDiscovery = item
        selectedPlant = item.plant()
        go("details")
    }

    fun toggleSave(p: Plant) {
        val item = selectedDiscovery ?: Discovery(
            id = java.util.UUID.randomUUID().toString(), identifiedAt = System.currentTimeMillis(),
            origin = "curated", provider = null, providerId = null, scientific = p.scientific,
            common = p.name, family = p.family, score = null, photo = null, inHistory = false, saved = false
        ).also { selectedDiscovery = it }
        val stored = records.firstOrNull { it.id == item.id }
        val source = if (item.id == flowId) acceptedCapture ?: acceptedImport else null
        discoveries.save(stored ?: item, source, !(stored?.saved ?: item.saved))
    }

    LaunchedEffect(discoveries.event) {
        when (val event = discoveries.event) {
            is DiscoveryEvent.Confirmed -> {
                discoveries.consume()
                if (nav.currentDestination?.route == "identifying") {
                    selectedDiscovery = event.discovery
                    selectedPlant = event.discovery.plant()
                    nav.navigate("details") { popUpTo("identifying") { inclusive = true }; launchSingleTop = true }
                }
            }
            is DiscoveryEvent.Saved -> {
                val stillSelected = selectedDiscovery?.id == event.id
                if (stillSelected) selectedDiscovery = event.discovery ?: selectedDiscovery?.copy(saved = false, photo = null)
                discoveries.consume()
                if (event.saved && stillSelected && nav.currentDestination?.route in listOf("details", "funfact")) go("savedConfirm")
                else snackbar.showSnackbar(when {
                    event.cleanupFailed -> context.getString(R.string.ui_removed_but_photo_cleanup_failed_the)
                    event.saved -> context.getString(R.string.ui_discovery_saved_1bca53)
                    else -> context.getString(R.string.ui_removed_from_saved)
                })
            }
            is DiscoveryEvent.Failed -> { discoveries.consume(); snackbar.showSnackbar(context.getString(event.message)) }
            is DiscoveryEvent.HistoryCleared -> {
                discoveries.consume()
                snackbar.showSnackbar(if (event.cleanupFailed) context.getString(R.string.ui_history_cleared_but_some_photos_coul) else context.getString(R.string.ui_history_cleared))
            }
            null -> Unit
        }
    }

    fun captureUri(path: String): Uri = FileProvider.getUriForFile(
        context, "${context.packageName}.capturefiles", File(path)
    )

    fun discardCapture(path: String?) {
        if (path != null) File(path).delete()
    }

    LaunchedEffect(Unit) {
        val keep = setOfNotNull(reviewedCapture, acceptedCapture)
        val orphans = File(context.cacheDir, "captures").listFiles()?.filter { it.absolutePath !in keep }.orEmpty()
        withContext(Dispatchers.IO) { orphans.forEach { it.delete() } }
    }

    LaunchedEffect(current) {
        if (current in mainTabs && (acceptedCapture != null || acceptedImport != null)) {
            discardCapture(acceptedCapture)
            discardCapture(acceptedImport)
            acceptedCapture = null
            acceptedImport = null
            acceptedLocation = null
        }
    }

    fun releaseImportPermission(uri: String?, granted: Boolean) {
        if (uri != null && granted) {
            try {
                context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
        }
    }

    fun cancelImport() {
        val uri = pendingImportUri
        pendingImportUri = null
        releaseImportPermission(uri, importPermission)
        importPermission = false
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickerOpen = false
        if (uri != null) {
            importPermission = try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                true
            } catch (_: SecurityException) { false }
            pendingImportUri = uri.toString()
        }
    }

    fun openGalleryPicker() {
        if (pickerOpen || pendingImportUri != null) return
        try {
            pickerOpen = true
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            pickerOpen = false
            scope.launch { snackbar.showSnackbar(context.getString(R.string.ui_unable_to_open_the_photo_picker_plea)) }
        }
    }

    LaunchedEffect(pendingImportUri) {
        val source = pendingImportUri ?: return@LaunchedEffect
        val imported = importGalleryPhoto(context, Uri.parse(source))
        releaseImportPermission(source, importPermission)
        importPermission = false
        pendingImportUri = null
        if (imported != null) {
            discardCapture(reviewedImport)
            reviewedImport = imported
            if (nav.currentDestination?.route in listOf("gallery", "camera")) go("galleryReview")
        } else {
            scope.launch { snackbar.showSnackbar(context.getString(R.string.ui_could_not_import_this_photo_choose_a)) }
        }
    }

    LaunchedEffect(pendingImportUri) {
        if (pendingImportUri == null) {
            val keep = setOfNotNull(reviewedImport, acceptedImport)
            val orphans = File(context.cacheDir, "imports").listFiles()?.filter { it.absolutePath !in keep }.orEmpty()
            withContext(Dispatchers.IO) { orphans.forEach { it.delete() } }
        }
    }

    val showNav = current != null && (current !in fullScreenRoutes ||
        (current == "identifying" && identification.state is IdentificationState.Results))

    val cameraWindow = (context as? android.app.Activity)?.window
    DisposableEffect(current, cameraWindow) {
        if (current == "camera" && cameraWindow != null) {
            val statusColor = cameraWindow.statusBarColor
            val navColor = cameraWindow.navigationBarColor
            val controller = androidx.core.view.WindowInsetsControllerCompat(cameraWindow, cameraWindow.decorView)
            val lightStatus = controller.isAppearanceLightStatusBars
            val lightNav = controller.isAppearanceLightNavigationBars
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(cameraWindow, false)
            cameraWindow.statusBarColor = android.graphics.Color.TRANSPARENT
            cameraWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
            onDispose {
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(cameraWindow, true)
                cameraWindow.statusBarColor = statusColor
                cameraWindow.navigationBarColor = navColor
                controller.isAppearanceLightStatusBars = lightStatus
                controller.isAppearanceLightNavigationBars = lightNav
            }
        } else onDispose { }
    }
    SideEffect {
        if (current == "camera" && cameraWindow != null) {
            val controller = androidx.core.view.WindowInsetsControllerCompat(cameraWindow, cameraWindow.decorView)
            controller.isAppearanceLightStatusBars = reviewedCapture != null
            controller.isAppearanceLightNavigationBars = reviewedCapture != null
        }
    }
    Scaffold(
        contentWindowInsets = if (current == "camera") WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        containerColor = UiPale,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showNav && !WindowInsets.isImeVisible) {
                HomeNavigation(
                    selected = if (current in mainTabs) current!! else lastTab,
                    onTab = { goTab(it) }
                )
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding).imePadding()) {
            composable("home") {
                HomeScreen(
                    onCamera = { go("camera") },
                    onGallery = { go("gallery") },
                    onSearch = { goTab("search") },
                    onSettings = { goTab("profile") }
                )
            }
            composable("search") { SearchScreen(showSafetyAlerts = activeSettings?.alerts == true, onPlant = { openPlant(it) }) }
            composable("map") {
                MapScreen(loadState, records, discoveries.repository::ownedFile, mapPin, ::openDiscovery,
                    discoveries::removePin, discoveries::setNearbyAlert, discoveries::placeManualPin,
                    onHistory = { go("history") }, onRetry = discoveries::retryLoading)
            }
            composable("history") {
                ListScreen(
                    title = stringResource(R.string.nav_history),
                    subtitle = context.getString(R.string.ui_plants_you_ve_identified),
                    loadState = loadState,
                    items = history,
                    emptyText = context.getString(R.string.ui_nothing_identified_yet),
                    onPlant = { openDiscovery(it) },
                    onEmptyAction = { goTab("home") },
                    photoFile = discoveries.repository::ownedFile,
                    onRetry = discoveries::retryLoading,
                    onClearHistory = discoveries::clearHistory,
                    busy = discoveries.busy
                )
            }
            composable("saved") {
                ListScreen(
                    title = stringResource(R.string.nav_saved),
                    subtitle = context.getString(R.string.ui_your_saved_discoveries),
                    loadState = loadState,
                    items = savedPlants,
                    emptyText = context.getString(R.string.ui_no_saved_plants_yet),
                    onPlant = { openDiscovery(it) },
                    onEmptyAction = { goTab("home") },
                    photoFile = discoveries.repository::ownedFile,
                    onRetry = discoveries::retryLoading
                )
            }
            composable("profile") {
                ProfileScreen(
                    historyCount = history.size,
                    savedCount = savedPlants.size,
                    historyRisks = history.count { it.plant().risk == Risk.HAZARDOUS || it.plant().risk == Risk.TOXIC },
                    settings = settingsState, onSetting = settingsViewModel.controller::set,
                    onAppearance = settingsViewModel.controller::setAppearance,
                    onPet = settingsViewModel.controller::setPet, onClearPets = settingsViewModel.controller::clearPets,
                    onRetry = settingsViewModel.controller::retry, onHelp = { go("help") }
                )
            }
            composable("help") { HelpScreen(onBack = { nav.popBackStack() }, onIntroduction = { go("introduction") }) }
            composable("introduction") { IntroductionScreen(onDone = { nav.popBackStack() }) }
            composable("camera") {
                fun closeReview() {
                    val oldCapture = reviewedCapture
                    scope.launch(Dispatchers.IO) { discardCapture(oldCapture) }
                    reviewedCapture = null
                    reviewedLocation = null
                }
                fun closeCamera() { nav.popBackStack() }
                BackHandler { if (reviewedCapture != null) closeReview() else closeCamera() }
                Box(Modifier.fillMaxSize()) {
                    Box(if (reviewedCapture != null) Modifier.clearAndSetSemantics { } else Modifier) {
                    CameraScreen(
                        onClose = { closeCamera() },
                        onCaptured = { path, recorded, completed ->
                            val oldCapture = reviewedCapture
                            scope.launch(Dispatchers.IO) { discardCapture(oldCapture) }
                            reviewedCapture = path
                            reviewedLocation = recorded
                            captureCompletedAt = completed
                        },
                        onGallery = { openGalleryPicker() }
                    )
                    }
                    if (reviewedCapture != null) Box(Modifier.fillMaxSize().background(UiPale).clickable(interactionSource = null, indication = null) { }.safeDrawingPadding()) {
                        PhotoReviewScreen(
                            photoUri = reviewedCapture?.let { captureUri(it) },
                            locationRecorded = reviewedLocation != null,
                            captureCompletedAt = captureCompletedAt,
                            busy = false,
                            onClose = { closeReview() },
                            onRetake = { closeReview() },
                            onContinue = {
                                discardCapture(acceptedCapture)
                                acceptedCapture = reviewedCapture
                                acceptedLocation = reviewedLocation
                                reviewedCapture = null
                                discardCapture(acceptedImport)
                                acceptedImport = null
                                identify(false)
                            },
                            onDemo = {
                                discardCapture(acceptedCapture)
                                acceptedCapture = reviewedCapture
                                acceptedLocation = reviewedLocation
                                reviewedCapture = null
                                discardCapture(acceptedImport)
                                acceptedImport = null
                                identify(true)
                            }
                        )
                    }
                }
            }
            composable("photoReview") {
                LaunchedEffect(Unit) { nav.popBackStack() }
            }
            composable("gallery") {
                fun closeGallery() {
                    cancelImport()
                    nav.popBackStack()
                }
                BackHandler { closeGallery() }
                GalleryScreen(
                    onClose = { closeGallery() },
                    onBrowse = { openGalleryPicker() },
                    busy = pendingImportUri != null || pickerOpen
                )
            }
            composable("galleryReview") {
                fun closeGalleryReview() {
                    cancelImport()
                    discardCapture(reviewedImport)
                    reviewedImport = null
                    nav.popBackStack()
                }
                BackHandler { closeGalleryReview() }
                PhotoReviewScreen(
                    photoUri = reviewedImport?.let { Uri.fromFile(File(it)) },
                    busy = pendingImportUri != null || pickerOpen,
                    replacementLabel = context.getString(R.string.ui_choose_another_photo),
                    imageDescription = context.getString(R.string.ui_selected_photo),
                    onClose = { closeGalleryReview() },
                    onRetake = { openGalleryPicker() },
                    onContinue = {
                        discardCapture(acceptedCapture)
                        acceptedCapture = null
                        acceptedLocation = reviewedImport?.let { photoLocation(File(it)) }
                        discardCapture(acceptedImport)
                        acceptedImport = reviewedImport
                        reviewedImport = null
                        identify(false)
                    },
                    onDemo = {
                        discardCapture(acceptedCapture)
                        acceptedCapture = null
                        acceptedLocation = reviewedImport?.let { photoLocation(File(it)) }
                        discardCapture(acceptedImport)
                        acceptedImport = reviewedImport
                        reviewedImport = null
                        identify(true)
                    }
                )
            }
            composable("identifying") {
                fun leaveIdentification() {
                    identification.cancel()
                    nav.popBackStack()
                }
                BackHandler { leaveIdentification() }
                IdentificationScreen(
                    state = identification.state,
                    settings = settingsState, onRetrySettings = settingsViewModel.controller::retry,
                    onClose = { leaveIdentification() },
                    onRetry = {
                        val uri = acceptedCapture?.let { captureUri(it) } ?: acceptedImport?.let { Uri.fromFile(File(it)) }
                        if (demoMode) identification.demo(plants)
                        else identification.start(context, uri, context.getString(R.string.backend_base_url))
                    },
                    onChooseAnother = {
                        identification.cancel()
                        nav.navigate("gallery") { popUpTo("home") { inclusive = false }; launchSingleTop = true }
                    },
                    onConfirm = { candidate, demo ->
                        val readySettings = settingsState as? SettingsState.Ready
                        if (readySettings == null || readySettings.writing) return@IdentificationScreen
                        val item = Discovery(
                            id = flowId ?: java.util.UUID.randomUUID().toString().also { flowId = it },
                            identifiedAt = System.currentTimeMillis(), origin = if (demo) "demo" else "live",
                            provider = if (demo) null else "Pl@ntNet", providerId = if (demo) null else candidate.id,
                            scientific = candidate.scientific, common = candidate.common, family = candidate.family,
                            score = candidate.score, photo = null, inHistory = readySettings.settings.history, saved = false,
                            latitude = acceptedLocation?.latitude, longitude = acceptedLocation?.longitude,
                            locationAccuracy = acceptedLocation?.accuracyMeters, locationAt = acceptedLocation?.atMillis,
                            locationSource = if (acceptedLocation == null) null else if (acceptedCapture != null) "CAMERA" else "GALLERY"
                        )
                        discoveries.confirm(item, acceptedCapture ?: acceptedImport)
                    }
                )
            }
            composable("details") {
                val item = selectedDiscovery
                val stored = records.firstOrNull { it.id == item?.id }
                val owned = (stored ?: item)?.photo?.let { discoveries.repository.ownedFile(it) }
                val source = if (item?.id == flowId) acceptedCapture ?: acceptedImport else null
                val photo = owned ?: source?.let(::File)
                DetailsScreen(
                    basePlant = selectedPlant,
                    photoUri = photo?.let { Uri.fromFile(it) },
                    discovery = stored ?: item,
                    isSaved = records.firstOrNull { it.id == selectedDiscovery?.id }?.saved ?: (selectedDiscovery?.saved == true),
                    settings = settingsState, onConfigurePets = { go("profile") },
                    onBack = { nav.popBackStack() },
                    onSafety = { go("safety") },
                    onSave = { toggleSave(selectedPlant) },
                    onPin = { item?.id?.let(::pinPlant) },
                    onUnpin = { item?.id?.let(discoveries::removePin) }
                )
            }
            composable("safety") {
                SafetyScreen(
                    basePlant = selectedPlant,
                    settings = settingsState, onConfigurePets = { go("profile") },
                    onBack = { nav.popBackStack() },
                    onNext = { go("funfact") }
                )
            }
            composable("funfact") {
                FunFactScreen(
                    basePlant = selectedPlant,
                    isSaved = records.firstOrNull { it.id == selectedDiscovery?.id }?.saved ?: (selectedDiscovery?.saved == true),
                    onBack = { nav.popBackStack() },
                    onSave = { toggleSave(selectedPlant) },
                    onExplore = { goTab("search") }
                )
            }
            composable("savedConfirm") {
                BackHandler { nav.popBackStack("details", inclusive = false) }
                SavedConfirmScreen(
                    basePlant = selectedPlant,
                    isCatalog = selectedDiscovery?.origin == "curated",
                    discovery = records.firstOrNull { it.id == selectedDiscovery?.id } ?: selectedDiscovery,
                    onPin = { selectedDiscovery?.id?.let(::pinPlant) },
                    onViewSaved = { goTab("saved") },
                    onKeepExploring = { goTab("home") }
                )
            }
        }
    }
}

private fun captureUriFor(context: Context, path: String): Uri = FileProvider.getUriForFile(
    context, "${context.packageName}.capturefiles", File(path)
)
