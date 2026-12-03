package com.example.ecoeye.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch

import com.example.ecoeye.data.*
import com.example.ecoeye.data.model.*
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.screens.*

private val mainTabs = listOf("home", "search", "history", "saved", "profile")
private val fullScreenRoutes = listOf("camera", "gallery", "identifying", "savedConfirm")

@Composable
internal fun EcoEyeApp() {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var selectedPlant by remember { mutableStateOf(plants[0]) }
    var savedPlants by remember { mutableStateOf(setOf<String>()) }
    var history by remember { mutableStateOf(listOf(plants[3], plants[1], plants[0])) }
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
    var cameraPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var photoForPlant by remember { mutableStateOf<String?>(null) } // photo only shows for this plant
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
        selectedPlant = p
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

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            cameraPhoto = bitmap
            selectedPhoto = null
            photoForPlant = null
            startIdentify()
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedPhoto = uri
            cameraPhoto = null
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
                CameraScreen(
                    onClose = { nav.popBackStack() },
                    onShutter = { cameraLauncher.launch(null) },
                    onGallery = { go("gallery") }
                )
            }
            composable("gallery") {
                GalleryScreen(
                    onClose = { nav.popBackStack() },
                    onBrowse = { galleryLauncher.launch("image/*") },
                    onContinueWithSample = {
                        cameraPhoto = null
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
                        selectedPlant = p
                        if (historyOn) history = listOf(p) + history.filter { it.name != p.name }
                        photoForPlant = if (cameraPhoto != null || selectedPhoto != null) p.name else null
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
                    photo = if (showPhoto) cameraPhoto else null,
                    photoUri = if (showPhoto) selectedPhoto else null,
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
