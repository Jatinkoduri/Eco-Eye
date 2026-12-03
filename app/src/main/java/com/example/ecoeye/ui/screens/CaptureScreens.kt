package com.example.ecoeye.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

import com.example.ecoeye.data.*
import com.example.ecoeye.data.model.*
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.*

// ---------- Camera ----------
@Composable
internal fun CameraScreen(onClose: () -> Unit, onShutter: () -> Unit, onGallery: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xFF111A14))) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close", tint = Color.White) }
            Text("Camera", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Outlined.CameraAlt, null, tint = Leaf, modifier = Modifier.size(80.dp))
            Spacer(Modifier.height(20.dp))
            Text("Open your device camera to photograph a plant.", color = Color.White,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("You'll be able to review your photo before continuing.", color = Color.White,
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            Button(onClick = onShutter) { Text("Open device camera") }
            TextButton(onClick = onGallery) { Text("Choose from gallery", color = Color.White) }
        }
    }
}

@Composable
internal fun PhotoReviewScreen(photoUri: Uri?, busy: Boolean, onClose: () -> Unit, onRetake: () -> Unit, onContinue: () -> Unit) {
    val photo = rememberPhoto(photoUri)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            Text("Review photo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF111A14)), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(photo.asImageBitmap(), "Captured photo", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                Text("Loading photo. If it cannot be displayed, please retake it.", color = Color.White, textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Continue", enabled = photo != null && !busy, onClick = onContinue)
            SecondaryButton("Retake") { if (!busy) onRetake() }
        }
    }
}

// ---------- Gallery ----------
@Composable
internal fun GalleryScreen(onClose: () -> Unit, onBrowse: () -> Unit, onContinueWithSample: () -> Unit) {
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
internal fun IdentifyingScreen(onDone: () -> Unit) {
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
internal fun MatchesScreen(onBack: () -> Unit, onConfirm: (Plant) -> Unit) {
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
