package com.example.ecoeye.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.ecoeye.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.ecoeye.data.*
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.allowsLetterSpacing
import com.example.ecoeye.ui.components.compactScreen

// ---------- Home ----------
@Composable
internal fun HomeNavigation(selected: String, onTab: (String) -> Unit) {
    val configuration = LocalConfiguration.current
    val scrollTabs = configuration.fontScale >= 1.5f && configuration.screenWidthDp < 600
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val routes = listOf("home", "search", "history", "saved", "profile")
    // Scrolling tabs grow to fit translated labels, so scroll by measured widths (start-relative, so RTL works too).
    val tabWidths = remember { mutableStateMapOf<String, Int>() }
    LaunchedEffect(selected, scrollTabs, tabWidths.size) {
        if (scrollTabs) {
            val index = routes.indexOf(selected).coerceAtLeast(0)
            val target = routes.take(index).sumOf { tabWidths[it] ?: with(density) { 110.dp.roundToPx() } }
            scrollState.animateScrollTo(target)
        }
    }
    Surface(color = UiSurface, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().then(if (scrollTabs) Modifier.horizontalScroll(scrollState) else Modifier).heightIn(min = 64.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(
                Triple("home", stringResource(R.string.nav_home), Icons.Outlined.Home),
                Triple("search", stringResource(R.string.nav_search), Icons.Outlined.Search),
                Triple("history", stringResource(R.string.nav_history), Icons.Outlined.MenuBook),
                Triple("saved", stringResource(R.string.nav_saved), Icons.Outlined.BookmarkBorder),
                Triple("profile", stringResource(R.string.nav_profile), Icons.Outlined.Person)
            ).forEach { (route, label, icon) ->
                val isSelected = selected == route
                Column((if (scrollTabs) Modifier.widthIn(min = 110.dp).onSizeChanged { tabWidths[route] = it.width } else Modifier.weight(1f)).heightIn(min = 64.dp).selectable(
                    selected = isSelected, role = Role.Tab, onClick = { onTab(route) }
                ).padding(vertical = 6.dp, horizontal = if (scrollTabs) 8.dp else 0.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    val tint = if (isSelected) UiForest else UiMuted
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(label, color = tint, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
internal fun HomeScreen(onCamera: () -> Unit, onGallery: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val compact = compactScreen()
    BoxWithConstraints(Modifier.fillMaxSize().background(UiSurface)) {
        val screenHeight = maxHeight
        HomeLandscape(Modifier.fillMaxWidth().height(screenHeight * 0.43f).align(Alignment.BottomCenter))

        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.background(UiPale, CircleShape)) {
                    Icon(Icons.Filled.Menu, stringResource(R.string.ui_open_menu), tint = UiForest)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.ui_search_plants)) }, onClick = { menuOpen = false; onSearch() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.ui_choose_from_gallery)) }, onClick = { menuOpen = false; onGallery() })
                }
            }
            IconButton(onClick = onSettings, modifier = Modifier.background(UiPale, CircleShape)) {
                Icon(Icons.Outlined.Settings, stringResource(R.string.ui_settings), tint = UiForest)
            }
        }

        if (compact) {
            Column(Modifier.fillMaxSize().padding(top = 64.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LeafLogo(Modifier.size(90.dp))
                Text(stringResource(R.string.ui_eco_eye), color = UiInk, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.ui_discover_nature_around_you), color = UiMuted, textAlign = TextAlign.Center)
                Button(onClick = onCamera, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.ui_open_camera)) }
                OutlinedButton(onClick = onGallery, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = UiSurface, contentColor = UiForest)) { Text(stringResource(R.string.ui_choose_from_gallery)) }
            }
        } else {
        Column(Modifier.align(Alignment.TopCenter).padding(top = screenHeight * 0.12f),
            horizontalAlignment = Alignment.CenterHorizontally) {
            LeafLogo(Modifier.size((screenHeight * 0.21f).coerceIn(100.dp, 150.dp)))
            Text(stringResource(R.string.ui_eco_eye), color = UiInk, fontSize = 42.sp,
                lineHeight = 46.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.ui_discover_nature_around_you_d1b29d), color = UiMuted, fontSize = 15.sp,
                lineHeight = 21.sp, letterSpacing = if (allowsLetterSpacing()) 2.sp else 0.sp, textAlign = TextAlign.Center)
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = screenHeight * 0.03f), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.clickable(role = Role.Button, onClick = onCamera).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(116.dp).background(Color(0xFFDBF1FF).copy(alpha = 0.8f), CircleShape), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(100.dp).clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF2878B4), Color(0xFF276BA6)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.CameraAlt, null, tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                }
                Text(stringResource(R.string.ui_open_camera), color = UiInk, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onGallery) { Text(stringResource(R.string.ui_choose_from_gallery), color = UiInk) }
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
    val dark = LocalDark.current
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
        if (dark) drawRect(Color(0xFF07170D).copy(alpha = .72f))
    }
}
