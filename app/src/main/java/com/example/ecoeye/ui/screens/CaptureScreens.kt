package com.example.ecoeye.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
internal fun PhotoReviewScreen(
    photoUri: Uri?, busy: Boolean, onClose: () -> Unit, onRetake: () -> Unit, onContinue: () -> Unit,
    replacementLabel: String = "Retake", imageDescription: String = "Captured photo"
) {
    val photo = rememberPhoto(photoUri)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            Text("Review photo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF111A14)), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(photo.asImageBitmap(), imageDescription, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                Text("Loading photo. If it cannot be displayed, choose another.", color = Color.White, textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Continue", enabled = photo != null && !busy, onClick = onContinue)
            SecondaryButton(replacementLabel) { if (!busy) onRetake() }
        }
    }
}

// ---------- Gallery ----------
@Composable
internal fun GalleryScreen(onClose: () -> Unit, onBrowse: () -> Unit, busy: Boolean) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            Text("Choose a photo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.PhotoLibrary, null, tint = Forest, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(16.dp))
            Text("Choose a photo from your device to review before continuing.",
                color = Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            PrimaryButton(if (busy) "Importing photo..." else "Choose device photo", enabled = !busy, onClick = onBrowse)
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
                "Preparing sample results. No plant recognition is performed.",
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
    var chosen by remember { mutableStateOf(matches[0]) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Possible matches", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sample results - not based on your photo", color = Muted)
            matches.forEach { p ->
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
