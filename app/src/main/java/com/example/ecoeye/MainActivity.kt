package com.example.ecoeye

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------- Colors ----------
private val Forest = Color(0xFF236B3A)
private val Leaf = Color(0xFF75A96B)
private val Pale = Color(0xFFF2F7EE)
private val Mint = Color(0xFFE4F0DF)
private val Ink = Color(0xFF203326)
private val Muted = Color(0xFF68776B)
private val Warning = Color(0xFFB94B42)
private val WarningBg = Color(0xFFFFE9E6)
private val Amber = Color(0xFF9A6B00)
private val AmberBg = Color(0xFFFFF1CC)
private val InfoBg = Color(0xFFDDF1F7)
private val InfoInk = Color(0xFF1F5F73)

// ---------- Data ----------
enum class Risk(val label: String, val fg: Color, val bg: Color, val icon: String) {
    SAFE("Generally safe", Forest, Mint, "✅"),
    CAUTION("Caution", Amber, AmberBg, "⚠️"),
    HAZARDOUS("Hazardous", Warning, WarningBg, "☠️"),
    TOXIC("Toxic", Warning, WarningBg, "☠️")
}

data class Plant(
    val name: String,
    val scientific: String,
    val family: String,
    val habitat: String,
    val description: String,
    val safety: String,
    val risk: Risk,
    val pets: String,
    val people: String,
    val precautions: List<String>,
    val funFact: String,
    val emoji: String
)

private val plants = listOf(
    Plant(
        "Virginia Creeper", "Parthenocissus quinquefolia", "Vitaceae",
        "Woodlands, fences, walls",
        "A climbing native vine recognized by its five leaflets and brilliant red fall color.",
        "Berries and leaves may cause illness if eaten. Keep pets and children from chewing the plant.",
        Risk.CAUTION, "Mild stomach upset", "Berries are toxic if eaten",
        listOf("Do not eat berries or leaves", "Wash hands after handling", "Keep pets and children away"),
        "Its adhesive tendrils help it climb walls and tree trunks without twining around them.", "🌿"
    ),
    Plant(
        "Poison Ivy", "Toxicodendron radicans", "Anacardiaceae",
        "Forest edges, trails, yards",
        "A common native plant with leaflets arranged in groups of three.",
        "Contains urushiol oil, which can cause an itchy allergic skin reaction. Avoid touching or burning it.",
        Risk.HAZARDOUS, "Oil can transfer on fur", "Itchy, blistering rash",
        listOf("Do not touch", "Wash skin with soap and water", "Never burn the plant or its debris"),
        "The familiar reminder is: 'Leaves of three, let it be.'", "🍃"
    ),
    Plant(
        "Box Elder", "Acer negundo", "Sapindaceae",
        "Riverbanks, wet soils",
        "A fast-growing maple tree with compound leaves, often found near waterways.",
        "Not generally considered a major human contact hazard. Avoid letting pets consume large amounts of plant material.",
        Risk.SAFE, "Low concern", "Low concern",
        listOf("Enjoy from a distance", "Avoid letting pets eat large amounts", "Wash hands after handling"),
        "It is one of the few maples with compound leaves.", "🌳"
    ),
    Plant(
        "Lily of the Valley", "Convallaria majalis", "Asparagaceae",
        "Shaded gardens, woodland floors",
        "A small flowering plant known for its white, bell-shaped flowers.",
        "All parts of this plant are poisonous if ingested and can be dangerous to pets. Seek professional help after ingestion.",
        Risk.TOXIC, "Can be dangerous if eaten", "Poisonous if ingested",
        listOf("Do not eat any part", "Keep away from pets and children", "Wash hands after touching"),
        "Despite its delicate appearance, every part of the plant contains cardiac glycosides.", "🌱"
    )
)

// ---------- Activity ----------
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EcoEyeTheme { EcoEyeApp() } }
    }
}

@Composable
private fun EcoEyeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Forest, onPrimary = Color.White,
            secondary = Leaf, background = Pale,
            surface = Color.White, onSurface = Ink
        ),
        content = content
    )
}

private val mainTabs = listOf("home", "search", "history", "saved", "profile")
private val fullScreenRoutes = listOf("camera", "gallery", "identifying")

@Composable
private fun EcoEyeApp() {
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

    // Jump to a tab and clear everything above Home, so you never get stuck.
    fun goTab(route: String) = nav.navigate(route) {
        popUpTo("home") { inclusive = false }
        launchSingleTop = true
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
            if (showNav && current == "home") {
                HomeNavigation(onSearch = { goTab("search") }, onHistory = { goTab("history") },
                    onSaved = { goTab("saved") }, onProfile = { goTab("profile") })
            } else if (showNav) {
                NavigationBar(containerColor = Color.White) {
                    val items = listOf(
                        Triple("home", "Home", Icons.Outlined.Home),
                        Triple("search", "Search", Icons.Outlined.Search),
                        Triple("history", "History", Icons.Outlined.History),
                        Triple("saved", "Saved", Icons.Outlined.BookmarkBorder),
                        Triple("profile", "Profile", Icons.Outlined.Person)
                    )
                    items.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = lastTab == route,
                            onClick = { goTab(route) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Forest,
                                selectedTextColor = Forest,
                                indicatorColor = Mint
                            )
                        )
                    }
                }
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
                BackHandler { goTab("home") }
                SavedConfirmScreen(
                    plant = selectedPlant,
                    onViewSaved = { goTab("saved") },
                    onKeepExploring = { goTab("home") }
                )
            }
        }
    }
}

// ---------- Shared pieces ----------
@Composable
private fun RiskBadge(risk: Risk) {
    Surface(color = risk.bg, shape = RoundedCornerShape(50)) {
        Text(
            risk.label,
            color = risk.fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = Ink) }
        } else Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(26.dp)
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, Forest)
    ) { Text(text, color = Forest, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun PlantRow(plant: Plant, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).background(Pale, CircleShape), contentAlignment = Alignment.Center) {
                Text(plant.emoji, fontSize = 26.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(plant.name, fontWeight = FontWeight.Bold, color = Ink)
                Text(plant.scientific, color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                RiskBadge(plant.risk)
            }
            Icon(Icons.Filled.ChevronRight, "View plant", tint = Muted)
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String, emoji: String, bg: Color = Color.White, titleColor: Color = Forest) {
    Card(colors = CardDefaults.cardColors(containerColor = bg), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, color = titleColor)
                Spacer(Modifier.height(4.dp))
                Text(body, color = Ink, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ---------- Home ----------
@Composable
private fun HomeNavigation(onSearch: () -> Unit, onHistory: () -> Unit, onSaved: () -> Unit, onProfile: () -> Unit) {
    Surface(color = Color(0xFFFCFDF9), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(76.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(
                Triple("Search", Icons.Outlined.Search, onSearch),
                Triple("History", Icons.Outlined.MenuBook, onHistory),
                Triple("Saved", Icons.Outlined.BookmarkBorder, onSaved),
                Triple("Profile", Icons.Outlined.Person, onProfile)
            ).forEachIndexed { index, (label, icon, action) ->
                Column(Modifier.weight(1f).fillMaxHeight().clickable(onClick = action),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    val tint = if (index == 0) Color(0xFF174C29) else Color(0xFF344D3D)
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(onCamera: () -> Unit, onGallery: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFFFCFDF9))) {
        val screenHeight = maxHeight
        HomeLandscape(Modifier.fillMaxWidth().height(screenHeight * 0.43f).align(Alignment.BottomCenter))

        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.background(Pale, CircleShape)) {
                    Icon(Icons.Filled.Menu, "Open menu", tint = Forest)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Search plants") }, onClick = { menuOpen = false; onSearch() })
                    DropdownMenuItem(text = { Text("Choose from gallery") }, onClick = { menuOpen = false; onGallery() })
                }
            }
            IconButton(onClick = onSettings, modifier = Modifier.background(Pale, CircleShape)) {
                Icon(Icons.Outlined.Settings, "Settings", tint = Forest)
            }
        }

        Column(Modifier.align(Alignment.TopCenter).padding(top = screenHeight * 0.12f),
            horizontalAlignment = Alignment.CenterHorizontally) {
            LeafLogo(Modifier.size((screenHeight * 0.21f).coerceIn(100.dp, 150.dp)))
            Text("Eco-Eye", color = Color(0xFF173E2A), fontSize = 42.sp,
                lineHeight = 46.sp, fontWeight = FontWeight.Bold)
            Text("Discover Nature\nAround You", color = Color(0xFF61766B), fontSize = 15.sp,
                lineHeight = 21.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center)
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = screenHeight * 0.14f)
            .size(116.dp).background(Color(0xFFDBF1FF).copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center) {
                Box(Modifier.size(100.dp).clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF60B9F6), Color(0xFF449BE8))))
                    .clickable(onClick = onCamera), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.CameraAlt, "Open camera", tint = Color.White, modifier = Modifier.size(48.dp))
                }
            }
    }
}

@Composable
private fun LeafLogo(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawCircle(Color(0xFFF3F8EE), radius = w * 0.48f)
        val left = Path().apply {
            moveTo(w * .49f, h * .78f); cubicTo(w * .42f, h * .31f, w * .12f, h * .48f, w * .17f, h * .13f)
            cubicTo(w * .42f, h * .18f, w * .51f, h * .34f, w * .49f, h * .78f); close()
        }
        val right = Path().apply {
            moveTo(w * .5f, h * .8f); cubicTo(w * .46f, h * .35f, w * .61f, h * .17f, w * .91f, h * .02f)
            cubicTo(w * .96f, h * .37f, w * .8f, h * .58f, w * .5f, h * .8f); close()
        }
        drawPath(left, Brush.linearGradient(listOf(Color(0xFFA7C94B), Color(0xFF337F32))))
        drawPath(right, Brush.linearGradient(listOf(Color(0xFFB7D34F), Color(0xFF39833C))))
        val stem = Path().apply { moveTo(w * .48f, h * .96f); cubicTo(w * .49f, h * .66f, w * .61f, h * .41f, w * .78f, h * .28f) }
        drawPath(stem, Color(0xFF397A32), style = Stroke(width = w * .025f))
    }
}

@Composable
private fun HomeLandscape(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        fun hill(color: Color, start: Float, c1: Float, c2: Float, end: Float) {
            val path = Path().apply {
                moveTo(0f, h * start); cubicTo(w * .28f, h * c1, w * .55f, h * c2, w, h * end)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(path, color)
        }
        drawCircle(Color(0xFFFFF8DF), radius = w * .075f, center = Offset(w * .8f, h * .43f))
        hill(Color(0xFFE5F1E6), .60f, .32f, .96f, .45f)
        hill(Color(0xFFD3E8D5), .68f, .44f, .92f, .58f)
        hill(Color(0xFFB8D8BD), .78f, .48f, 1.08f, .69f)
        hill(Color(0xFFA3CBA3), .90f, .69f, .84f, .83f)
        for (i in 0..5) {
            val y = h * (.43f + i * .105f)
            for (side in listOf(-1f, 1f)) {
                val x = if (side < 0) 0f else w
                val stem = Path().apply { moveTo(x, h); quadraticTo(x - side * w * .12f, y + h * .12f, x - side * w * .16f, y) }
                drawPath(stem, Color(0xFF6B9B52).copy(alpha = .55f), style = Stroke(width = w * .007f))
                val leaf = Path().apply {
                    moveTo(x - side * w * .06f, y + h * .13f)
                    quadraticTo(x - side * w * .04f, y, x - side * w * .18f, y - h * .025f)
                    quadraticTo(x - side * w * .17f, y + h * .09f, x - side * w * .06f, y + h * .13f); close()
                }
                drawPath(leaf, Color(if (i % 2 == 0) 0xFF88B568 else 0xFFB0CF90).copy(alpha = .7f))
            }
        }
    }
}

// ---------- Search ----------
@Composable
private fun SearchScreen(onPlant: (Plant) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Safe", "Caution", "Hazardous")
    val results = plants.filter { p ->
        (query.isBlank() || p.name.contains(query, true) || p.scientific.contains(query, true)) &&
                when (filter) {
                    "Safe" -> p.risk == Risk.SAFE
                    "Caution" -> p.risk == Risk.CAUTION
                    "Hazardous" -> p.risk == Risk.HAZARDOUS || p.risk == Risk.TOXIC
                    else -> true
                }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Search", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink) }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search plants by name") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Clear") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White
                )
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Forest, selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        item {
            InfoCard(
                "Safety alert",
                "Hazardous plants like Poison Ivy are common on trails. Check safety before touching.",
                "⚠️", bg = Mint
            )
        }
        item { Text("Common plants", fontWeight = FontWeight.Bold, color = Ink, style = MaterialTheme.typography.titleMedium) }
        items(results) { PlantRow(it) { onPlant(it) } }
        if (results.isEmpty()) item { Text("No plants match your search.", color = Muted) }
    }
}

// ---------- History / Saved ----------
@Composable
private fun ListScreen(
    title: String,
    subtitle: String,
    items: List<Plant>,
    emptyText: String,
    onPlant: (Plant) -> Unit,
    onEmptyAction: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.BookmarkBorder, null, tint = Leaf, modifier = Modifier.size(48.dp))
                    Text(emptyText, fontWeight = FontWeight.Bold)
                    Text("Identify a plant to get started.", color = Muted, textAlign = TextAlign.Center)
                    TextButton(onClick = onEmptyAction) { Text("Explore plants") }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items) { PlantRow(it) { onPlant(it) } }
            }
        }
    }
}

// ---------- Profile ----------
@Composable
private fun ProfileScreen(
    identified: Int, saved: Int, alerts: Int,
    alertsOn: Boolean, onAlerts: (Boolean) -> Unit,
    historyOn: Boolean, onHistory: (Boolean) -> Unit,
    petWarnings: Boolean, onPetWarnings: (Boolean) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(Mint, CircleShape), contentAlignment = Alignment.Center) {
                    Text("🧑‍🌾", fontSize = 28.sp)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Nature Explorer", fontWeight = FontWeight.Bold, color = Ink)
                    Text("Keep discovering!", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Identified", identified.toString(), Modifier.weight(1f))
            StatCard("Saved", saved.toString(), Modifier.weight(1f))
            StatCard("Alerts", alerts.toString(), Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(vertical = 8.dp)) {
                SettingRow("Safety alerts", alertsOn, onAlerts)
                SettingRow("Save to history", historyOn, onHistory)
                SettingRow("Show pet warnings", petWarnings, onPetWarnings)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Help & support", Modifier.weight(1f), color = Ink)
                    Icon(Icons.Filled.ChevronRight, null, tint = Muted)
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Forest)
            Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = Ink)
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = Forest))
    }
}

// ---------- Camera ----------
@Composable
private fun CameraScreen(onClose: () -> Unit, onShutter: () -> Unit, onGallery: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xFF111A14))) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close", tint = Color.White) }
            Text("Camera", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(color = Color.Black.copy(alpha = 0.5f), shape = RoundedCornerShape(50)) {
                Text(
                    "Fit the plant inside the frame",
                    color = Color.White, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier.size(280.dp).border(3.dp, Leaf, RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) { Text("🌿", fontSize = 96.sp, color = Color.White.copy(alpha = 0.25f)) }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 48.dp, start = 36.dp, end = 36.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onGallery) {
                Icon(Icons.Outlined.PhotoLibrary, "Gallery", tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Box(
                Modifier.size(78.dp).border(4.dp, Color.White, CircleShape).padding(8.dp)
                    .clip(CircleShape).background(Color.White).clickable(onClick = onShutter)
            )
            Spacer(Modifier.size(48.dp))
        }
    }
}

// ---------- Gallery ----------
@Composable
private fun GalleryScreen(onClose: () -> Unit, onBrowse: () -> Unit, onContinueWithSample: () -> Unit) {
    var selected by remember { mutableStateOf<Int?>(null) }
    val tileColors = listOf(
        Color(0xFFFFE3EC), Color(0xFFE4F0DF), Color(0xFFEADDFB),
        Color(0xFFFFF1CC), Color(0xFFDDF1F7), Color(0xFFE4F0DF)
    )
    val tileEmoji = listOf("🌸", "🌿", "🌺", "🌼", "🍃", "🌱", "🌷", "🌳", "🌻")
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            Text("Choose a photo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(tileEmoji) { i, e ->
                Box(
                    Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                        .background(tileColors[i % tileColors.size])
                        .border(
                            if (selected == i) 3.dp else 0.dp,
                            if (selected == i) Forest else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { selected = i },
                    contentAlignment = Alignment.Center
                ) {
                    Text(e, fontSize = 36.sp)
                    if (selected == i) {
                        Icon(
                            Icons.Filled.CheckCircle, null, tint = Forest,
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                        )
                    }
                }
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Browse device photos", onBrowse)
            PrimaryButton("Identify selected photo", enabled = selected != null, onClick = onContinueWithSample)
        }
    }
}

// ---------- Identifying ----------
@Composable
private fun IdentifyingScreen(onDone: () -> Unit) {
    val latestDone by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        delay(1800)
        latestDone()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Forest, strokeWidth = 4.dp, modifier = Modifier.size(120.dp))
                Text("🌿", fontSize = 48.sp)
            }
            Spacer(Modifier.height(24.dp))
            Text("Identifying…", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "Comparing your photo with thousands of plant species.",
                color = Muted, textAlign = TextAlign.Center
            )
        }
    }
}

// ---------- Possible matches ----------
@Composable
private fun MatchesScreen(onBack: () -> Unit, onConfirm: (Plant) -> Unit) {
    // Demo result: replace this list with real identification results.
    val matches = listOf(plants[0], plants[1], plants[2])
    val confidence = listOf("92%", "5%", "3%")
    var chosen by remember { mutableStateOf(matches[0]) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Possible matches", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Choose the closest match", color = Muted)
            matches.forEachIndexed { i, p ->
                val sel = p == chosen
                Card(
                    onClick = { chosen = p },
                    colors = CardDefaults.cardColors(containerColor = if (sel) Mint else Color.White),
                    border = if (sel) BorderStroke(2.dp, Forest) else null,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(p.emoji, fontSize = 30.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.Bold, color = Ink)
                            Text(p.scientific, color = Muted, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            RiskBadge(p.risk)
                        }
                        Text(confidence[i], color = Forest, fontWeight = FontWeight.Bold)
                        RadioButton(selected = sel, onClick = { chosen = p })
                    }
                }
            }
            Text(
                "Demo prototype: matches are sample results, not real image recognition.",
                style = MaterialTheme.typography.labelSmall, color = Muted
            )
        }
        Column(Modifier.padding(20.dp)) { PrimaryButton("Confirm match") { onConfirm(chosen) } }
    }
}

// ---------- Species details ----------
@Composable
private fun DetailsScreen(
    plant: Plant,
    photo: Bitmap?,
    photoUri: Uri?,
    isSaved: Boolean,
    onBack: () -> Unit,
    onSafety: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current
    val uriBitmap = remember(photoUri) {
        photoUri?.let {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 } // avoid huge images
                context.contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s, null, opts) }
            } catch (e: Exception) {
                null
            }
        }
    }
    val shown = photo ?: uriBitmap

    Column(Modifier.fillMaxSize()) {
        TopBar("", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(24.dp)).background(Mint),
                contentAlignment = Alignment.Center
            ) {
                if (shown != null) {
                    Image(
                        shown.asImageBitmap(), plant.name,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                    )
                } else Text(plant.emoji, fontSize = 88.sp)
            }
            Column {
                Text(plant.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Forest)
                Text(plant.scientific, color = Muted, fontStyle = FontStyle.Italic)
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = plant.risk.bg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(plant.risk.icon, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(plant.risk.label, fontWeight = FontWeight.Bold, color = plant.risk.fg)
                        Text("Tap “Plant safety” for details", color = Ink, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow("Family", plant.family)
                    DetailRow("Habitat", plant.habitat)
                }
            }
            Text(plant.description, color = Ink)
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(if (isSaved) "Saved ✓  (tap to remove)" else "Save discovery", onClick = onSave)
            SecondaryButton("Plant safety", onSafety)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = Muted, modifier = Modifier.width(90.dp))
        Text(value, color = Ink, fontWeight = FontWeight.Medium)
    }
}

// ---------- Safety ----------
@Composable
private fun SafetyScreen(plant: Plant, petWarnings: Boolean, onBack: () -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Plant safety", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = plant.risk.bg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(plant.risk.icon, fontSize = 36.sp)
                    Text(plant.risk.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = plant.risk.fg)
                    Text(plant.name, fontWeight = FontWeight.SemiBold)
                    Text(plant.safety, color = Ink)
                }
            }
            Text("Who is at risk", fontWeight = FontWeight.Bold, color = Ink)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (petWarnings) RiskWho("🐾", "Pets", plant.pets, Modifier.weight(1f))
                RiskWho("🧑", "People", plant.people, Modifier.weight(1f))
            }
            Text("Precautions", fontWeight = FontWeight.Bold, color = Ink)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    plant.precautions.forEach {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, tint = Forest, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(it, color = Ink)
                        }
                    }
                }
            }
            InfoCard(
                "If you think you've been exposed",
                "Contact a poison control center, doctor, or veterinarian right away.",
                "ℹ️", bg = InfoBg, titleColor = InfoInk
            )
            Text(
                "This educational prototype is not a substitute for professional identification or medical/veterinary advice.",
                style = MaterialTheme.typography.bodySmall, color = Muted
            )
        }
        Column(Modifier.padding(20.dp)) { PrimaryButton("Continue", onClick = onNext) }
    }
}

@Composable
private fun RiskWho(emoji: String, who: String, text: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(emoji, fontSize = 22.sp)
            Text(who, fontWeight = FontWeight.Bold, color = Forest)
            Text(text, color = Ink, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------- Fun fact ----------
@Composable
private fun FunFactScreen(
    plant: Plant,
    isSaved: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onExplore: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Fun fact", onBack)
        Column(
            Modifier.weight(1f).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(72.dp).background(InfoBg, CircleShape), contentAlignment = Alignment.Center) {
                Text("💡", fontSize = 34.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("Did you know?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(10.dp))
            Text(plant.funFact, color = Ink, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(if (isSaved) "Saved ✓  (tap to remove)" else "Save discovery", onClick = onSave)
            SecondaryButton("Explore another", onExplore)
        }
    }
}

// ---------- Saved confirmation ----------
@Composable
private fun SavedConfirmScreen(plant: Plant, onViewSaved: () -> Unit, onKeepExploring: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.CheckCircle, null, tint = Forest, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text("Discovery saved!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(plant.emoji, fontSize = 64.sp)
                Text(plant.name, fontWeight = FontWeight.Bold, color = Forest, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                RiskBadge(plant.risk)
            }
        }
        Spacer(Modifier.height(28.dp))
        PrimaryButton("View saved", onClick = onViewSaved)
        Spacer(Modifier.height(10.dp))
        SecondaryButton("Keep exploring", onKeepExploring)
    }
}