package com.example.ecoeye.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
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
import com.example.ecoeye.ui.components.decodePhoto
import com.example.ecoeye.ui.components.importGalleryPhoto

private val mainTabs = listOf("home", "search", "history", "saved", "profile")
private val fullScreenRoutes = listOf("camera", "gallery", "galleryReview", "photoReview", "identifying", "savedConfirm")

@Composable
internal fun EcoEyeApp() {
    val context = LocalContext.current
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var selectedPlant by rememberSaveable { mutableStateOf(plants[0]) }
    var savedPlants by remember { mutableStateOf(listOf<Plant>()) }
    var demoMode by rememberSaveable { mutableStateOf(false) }
    val identification: IdentificationViewModel = viewModel()
    var history by remember { mutableStateOf(listOf(plants[3], plants[1], plants[0])) }
    var pendingImportUri by rememberSaveable { mutableStateOf<String?>(null) }
    var importPermission by rememberSaveable { mutableStateOf(false) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var reviewedImport by rememberSaveable { mutableStateOf<String?>(null) }
    var acceptedImport by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCapture by rememberSaveable { mutableStateOf<String?>(null) }
    var validatingCapture by rememberSaveable { mutableStateOf<String?>(null) }
    var reviewedCapture by rememberSaveable { mutableStateOf<String?>(null) }
    var acceptedCapture by rememberSaveable { mutableStateOf<String?>(null) }
    var photoForPlant by rememberSaveable { mutableStateOf<String?>(null) } // photo only shows for this plant
    var lastTab by remember { mutableStateOf("home") }
    var alertsOn by remember { mutableStateOf(true) }
    var historyOn by remember { mutableStateOf(true) }
    var petWarnings by remember { mutableStateOf(true) }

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

    fun startIdentify() = nav.navigate("identifying") {
        popUpTo("home") { inclusive = false }
        launchSingleTop = true
    }

    fun identify(demo: Boolean) {
        demoMode = demo
        val uri = acceptedCapture?.let { captureUriFor(context, it) } ?: acceptedImport?.let { Uri.fromFile(File(it)) }
        if (demo) identification.demo(plants) else identification.start(context, uri, context.getString(R.string.backend_base_url))
        startIdentify()
    }

    fun openPlant(p: Plant) {
        selectedPlant = p
        go("details")
    }

    fun toggleSave(p: Plant, openConfirm: Boolean) {
        if (savedPlants.any { it.scientific.equals(p.scientific, ignoreCase = true) }) {
            savedPlants = savedPlants.filterNot { it.scientific.equals(p.scientific, ignoreCase = true) }
            scope.launch { snackbar.showSnackbar("Removed from saved") }
        } else {
            savedPlants = savedPlants + p
            if (openConfirm) go("savedConfirm")
        }
    }

    fun captureUri(path: String): Uri = FileProvider.getUriForFile(
        context, "${context.packageName}.capturefiles", File(path)
    )

    fun discardCapture(path: String?) {
        if (path != null) File(path).delete()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        object : ActivityResultContracts.TakePicture() {
            override fun createIntent(context: Context, input: Uri): Intent =
                super.createIntent(context, input).apply {
                    clipData = ClipData.newRawUri("capture", input)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                }
        }
    ) { success ->
        val path = pendingCapture
        pendingCapture = null
        if (success && path != null) {
            validatingCapture = path
        } else {
            discardCapture(path)
        }
    }

    fun openCamera() {
        if (pendingCapture != null || validatingCapture != null) return
        var path: String? = null
        try {
            val directory = File(context.cacheDir, "captures")
            if (!directory.exists() && !directory.mkdirs()) error("Cannot create capture directory")
            path = File.createTempFile("capture_", ".jpg", directory).absolutePath
            val uri = captureUri(path)
            pendingCapture = path
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            pendingCapture = null
            discardCapture(path)
            scope.launch { snackbar.showSnackbar("Unable to open the device camera. Please try again.") }
        }
    }

    LaunchedEffect(validatingCapture) {
        val path = validatingCapture ?: return@LaunchedEffect
        val valid = withContext(Dispatchers.IO) {
            File(path).length() > 0 && decodePhoto(context, captureUri(path)) != null
        }
        if (valid) {
            discardCapture(reviewedCapture)
            reviewedCapture = path
            if (nav.currentDestination?.route == "camera") go("photoReview")
        } else {
            discardCapture(path)
        }
        validatingCapture = null
        if (!valid) snackbar.showSnackbar("Could not read the captured photo. Please try again.")
    }

    LaunchedEffect(Unit) {
        val keep = setOfNotNull(pendingCapture, validatingCapture, reviewedCapture, acceptedCapture)
        val orphans = File(context.cacheDir, "captures").listFiles()?.filter { it.absolutePath !in keep }.orEmpty()
        withContext(Dispatchers.IO) { orphans.forEach { it.delete() } }
    }

    LaunchedEffect(current) {
        if (current in mainTabs && (acceptedCapture != null || acceptedImport != null)) {
            discardCapture(acceptedCapture)
            discardCapture(acceptedImport)
            acceptedCapture = null
            acceptedImport = null
            photoForPlant = null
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
            scope.launch { snackbar.showSnackbar("Unable to open the photo picker. Please try again.") }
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
            if (nav.currentDestination?.route == "gallery") go("galleryReview")
        } else {
            scope.launch { snackbar.showSnackbar("Could not import this photo. Choose a readable, supported image and try again.") }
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

    Scaffold(
        containerColor = Pale,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showNav) {
                HomeNavigation(
                    selected = if (current in mainTabs) current!! else lastTab,
                    onTab = { goTab(it) }
                )
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") {
                HomeScreen(
                    onCamera = { go("camera") },
                    onGallery = { go("gallery") },
                    onSearch = { goTab("search") },
                    onSettings = { goTab("profile") }
                )
            }
            composable("search") { SearchScreen(onPlant = { openPlant(it) }) }
            composable("history") {
                ListScreen(
                    title = "History",
                    subtitle = "Plants you've identified",
                    items = history,
                    emptyText = "Nothing identified yet",
                    onPlant = { openPlant(it) },
                    onEmptyAction = { goTab("home") }
                )
            }
            composable("saved") {
                ListScreen(
                    title = "Saved",
                    subtitle = "Your saved discoveries",
                    items = savedPlants,
                    emptyText = "No saved plants yet",
                    onPlant = { openPlant(it) },
                    onEmptyAction = { goTab("home") }
                )
            }
            composable("profile") {
                ProfileScreen(
                    identified = history.size,
                    saved = savedPlants.size,
                    alerts = history.count { it.risk == Risk.HAZARDOUS || it.risk == Risk.TOXIC },
                    alertsOn = alertsOn, onAlerts = { alertsOn = it },
                    historyOn = historyOn, onHistory = { historyOn = it },
                    petWarnings = petWarnings, onPetWarnings = { petWarnings = it }
                )
            }
            composable("camera") {
                fun closeCamera() {
                    discardCapture(validatingCapture)
                    validatingCapture = null
                    nav.popBackStack()
                }
                BackHandler { closeCamera() }
                CameraScreen(
                    onClose = { closeCamera() },
                    onShutter = { openCamera() },
                    onGallery = { go("gallery") }
                )
            }
            composable("photoReview") {
                fun closeReview() {
                    discardCapture(validatingCapture)
                    validatingCapture = null
                    discardCapture(reviewedCapture)
                    reviewedCapture = null
                    nav.popBackStack()
                }
                BackHandler { closeReview() }
                PhotoReviewScreen(
                    photoUri = reviewedCapture?.let { captureUri(it) },
                    busy = pendingCapture != null || validatingCapture != null,
                    onClose = { closeReview() },
                    onRetake = { openCamera() },
                    onContinue = {
                        discardCapture(acceptedCapture)
                        acceptedCapture = reviewedCapture
                        reviewedCapture = null
                        discardCapture(acceptedImport)
                        acceptedImport = null
                        photoForPlant = null
                        identify(false)
                    },
                    onDemo = {
                        discardCapture(acceptedCapture)
                        acceptedCapture = reviewedCapture
                        reviewedCapture = null
                        discardCapture(acceptedImport)
                        acceptedImport = null
                        photoForPlant = null
                        identify(true)
                    }
                )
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
                    replacementLabel = "Choose another photo",
                    imageDescription = "Selected photo",
                    onClose = { closeGalleryReview() },
                    onRetake = { openGalleryPicker() },
                    onContinue = {
                        discardCapture(acceptedCapture)
                        acceptedCapture = null
                        discardCapture(acceptedImport)
                        acceptedImport = reviewedImport
                        reviewedImport = null
                        photoForPlant = null
                        identify(false)
                    },
                    onDemo = {
                        discardCapture(acceptedCapture)
                        acceptedCapture = null
                        discardCapture(acceptedImport)
                        acceptedImport = reviewedImport
                        reviewedImport = null
                        photoForPlant = null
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
                        val known = plants.firstOrNull { normalizeScientific(it.scientific) == normalizeScientific(candidate.scientific) }
                        val plant = if (known != null) known.copy(isDemo = demo, providerId = if (demo) null else candidate.id)
                        else Plant(
                            name = candidate.common ?: candidate.scientific,
                            scientific = candidate.scientific,
                            family = candidate.family ?: "Family unavailable",
                            habitat = "Habitat information unavailable",
                            description = "Description unavailable for this species.",
                            safety = "Safety information unavailable.", risk = Risk.UNKNOWN,
                            pets = "Unavailable", people = "Unavailable", precautions = emptyList(),
                            funFact = "No fun fact is available for this species.", emoji = "",
                            isDemo = demo, providerId = candidate.id
                        )
                        selectedPlant = plant
                        if (historyOn) history = listOf(plant) + history.filterNot { it.scientific.equals(plant.scientific, ignoreCase = true) }
                        photoForPlant = if (acceptedCapture != null || acceptedImport != null) plant.name else null
                        nav.navigate("details") {
                            popUpTo("identifying") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("details") {
                val showPhoto = photoForPlant == selectedPlant.name
                DetailsScreen(
                    plant = selectedPlant,
                    photoUri = if (showPhoto) acceptedCapture?.let { captureUri(it) } ?: acceptedImport?.let { Uri.fromFile(File(it)) } else null,
                    isSaved = savedPlants.any { it.scientific.equals(selectedPlant.scientific, ignoreCase = true) },
                    onBack = { nav.popBackStack() },
                    onSafety = { go("safety") },
                    onSave = { toggleSave(selectedPlant, openConfirm = true) }
                )
            }
            composable("safety") {
                SafetyScreen(
                    plant = selectedPlant,
                    petWarnings = petWarnings,
                    onBack = { nav.popBackStack() },
                    onNext = { go("funfact") }
                )
            }
            composable("funfact") {
                FunFactScreen(
                    plant = selectedPlant,
                    isSaved = savedPlants.any { it.scientific.equals(selectedPlant.scientific, ignoreCase = true) },
                    onBack = { nav.popBackStack() },
                    onSave = { toggleSave(selectedPlant, openConfirm = true) },
                    onExplore = { goTab("search") }
                )
            }
            composable("savedConfirm") {
                BackHandler { nav.popBackStack("details", inclusive = false) }
                SavedConfirmScreen(
                    plant = selectedPlant,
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

private fun normalizeScientific(name: String): String = name.trim().replace(Regex("\\s+"), " ").lowercase(java.util.Locale.ROOT)
