package com.example.ecoeye.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.compose.ui.Modifier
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

private val mainTabs = listOf("home", "search", "history", "saved", "profile")
private val fullScreenRoutes = listOf("camera", "gallery", "photoReview", "identifying", "savedConfirm")

@Composable
internal fun EcoEyeApp() {
    val context = LocalContext.current
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var selectedPlantName by rememberSaveable { mutableStateOf(plants[0].name) }
    val selectedPlant = plants.firstOrNull { it.name == selectedPlantName } ?: plants[0]
    var savedPlants by remember { mutableStateOf(setOf<String>()) }
    var history by remember { mutableStateOf(listOf(plants[3], plants[1], plants[0])) }
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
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

    fun openPlant(p: Plant) {
        selectedPlantName = p.name
        go("details")
    }

    fun toggleSave(p: Plant, openConfirm: Boolean) {
        if (p.name in savedPlants) {
            savedPlants = savedPlants - p.name
            scope.launch { snackbar.showSnackbar("Removed from saved") }
        } else {
            savedPlants = savedPlants + p.name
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
        if (current in mainTabs && acceptedCapture != null) {
            discardCapture(acceptedCapture)
            acceptedCapture = null
            photoForPlant = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedPhoto = uri
            discardCapture(acceptedCapture)
            acceptedCapture = null
            photoForPlant = null
            startIdentify()
        }
    }

    val showNav = current != null && current !in fullScreenRoutes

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
                    items = plants.filter { it.name in savedPlants },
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
                        selectedPhoto = null
                        photoForPlant = null
                        startIdentify()
                    }
                )
            }
            composable("gallery") {
                GalleryScreen(
                    onClose = { nav.popBackStack() },
                    onBrowse = { galleryLauncher.launch("image/*") },
                    onContinueWithSample = {
                        discardCapture(acceptedCapture)
                        acceptedCapture = null
                        selectedPhoto = null
                        photoForPlant = null
                        startIdentify()
                    }
                )
            }
            composable("identifying") {
                IdentifyingScreen(onDone = {
                    nav.navigate("matches") {
                        popUpTo("identifying") { inclusive = true }
                        launchSingleTop = true
                    }
                })
            }
            composable("matches") {
                MatchesScreen(
                    onBack = { nav.popBackStack() },
                    onConfirm = { p ->
                        selectedPlantName = p.name
                        if (historyOn) history = listOf(p) + history.filter { it.name != p.name }
                        photoForPlant = if (acceptedCapture != null || selectedPhoto != null) p.name else null
                        nav.navigate("details") {
                            popUpTo("matches") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("details") {
                val showPhoto = photoForPlant == selectedPlant.name
                DetailsScreen(
                    plant = selectedPlant,
                    photoUri = if (showPhoto) acceptedCapture?.let { captureUri(it) } ?: selectedPhoto else null,
                    isSaved = selectedPlant.name in savedPlants,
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
                    isSaved = selectedPlant.name in savedPlants,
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
