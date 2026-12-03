package com.example.ecoeye.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.ecoeye.data.*
import com.example.ecoeye.ui.theme.*

// ---------- Home ----------
@Composable
internal fun HomeNavigation(selected: String, onTab: (String) -> Unit) {
    Surface(color = Color(0xFFFCFDF9), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(76.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(
                Triple("home", "Home", Icons.Outlined.Home),
                Triple("search", "Search", Icons.Outlined.Search),
                Triple("history", "History", Icons.Outlined.MenuBook),
                Triple("saved", "Saved", Icons.Outlined.BookmarkBorder),
                Triple("profile", "Profile", Icons.Outlined.Person)
            ).forEach { (route, label, icon) ->
                val isSelected = selected == route
                Column(Modifier.weight(1f).fillMaxHeight().selectable(
                    selected = isSelected, role = Role.Tab, onClick = { onTab(route) }
                ), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    val tint = if (isSelected) Color(0xFF174C29) else Color(0xFF68776B)
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(label, color = tint, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
internal fun HomeScreen(onCamera: () -> Unit, onGallery: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit) {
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
