package com.example.ecoeye.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
    Column(Modifier.fillMaxSize().background(Color(0xFF111A14))) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close", tint = Color.White) }
            Text("Camera", Modifier.semantics { heading() }, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.CameraAlt, null, tint = Leaf, modifier = Modifier.size(80.dp))
            Spacer(Modifier.height(20.dp))
            Text("Open your device camera to photograph a plant.", color = Color.White,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("You'll be able to review your photo before continuing.", color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            Button(onClick = onShutter) { Text("Open device camera") }
            TextButton(onClick = onGallery) { Text("Choose from gallery", color = Color.White) }
        }
    }
}

@Composable
internal fun PhotoReviewScreen(
    photoUri: Uri?, busy: Boolean, onClose: () -> Unit, onRetake: () -> Unit, onContinue: () -> Unit, onDemo: () -> Unit,
    replacementLabel: String = "Retake", imageDescription: String = "Captured photo"
) {
    val photo = rememberPhoto(photoUri)
    val compact = compactScreen()
    Column(Modifier.fillMaxSize().then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            Text("Review photo", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Box((if (compact) Modifier.height(180.dp) else Modifier.weight(1f)).fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF111A14)), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(photo.asImageBitmap(), imageDescription, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                Text("Loading photo. If it cannot be displayed, choose another.", color = Color.White, textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Identify with Pl@ntNet", enabled = photo != null && !busy, onClick = onContinue)
            SecondaryButton("Try demo results", enabled = photo != null && !busy, onClick = onDemo)
            SecondaryButton(replacementLabel, enabled = !busy, onClick = onRetake)
        }
    }
}

// ---------- Gallery ----------
@Composable
internal fun GalleryScreen(onClose: () -> Unit, onBrowse: () -> Unit, busy: Boolean) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            Text("Choose a photo", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(32.dp),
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

// ---------- Identification ----------
@Composable
internal fun IdentificationScreen(
    state: com.example.ecoeye.ui.IdentificationState,
    settings: com.example.ecoeye.ui.SettingsState, onRetrySettings: () -> Unit,
    onRetry: () -> Unit, onChooseAnother: () -> Unit, onClose: () -> Unit,
    onConfirm: (com.example.ecoeye.ui.Candidate, Boolean) -> Unit
) {
    val results = state as? com.example.ecoeye.ui.IdentificationState.Results
    var chosen by remember(results) { mutableIntStateOf(0) }
    val compact = compactScreen()
    val scrollWhole = compact && !landscapeScreen()
    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar(if (results != null) "Possible matches" else "Plant identification", onClose)
        Column((if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (state) {
                is com.example.ecoeye.ui.IdentificationState.Loading -> {
                    CircularProgressIndicator(color = Forest)
                    Text("Identifying your photo with Pl@ntNet...", color = Ink)
                }
                is com.example.ecoeye.ui.IdentificationState.Idle -> {
                    Text("The previous request was interrupted. Retry to continue.", color = Ink)
                    PrimaryButton("Retry", onClick = onRetry)
                }
                is com.example.ecoeye.ui.IdentificationState.Error -> {
                    Text(state.message, color = Ink)
                    PrimaryButton("Retry", onClick = onRetry)
                }
                is com.example.ecoeye.ui.IdentificationState.Results -> {
                    Text(if (state.demo) "DEMO: sample results, not based on your photo" else "Pl@ntNet estimates, not proof of identity or safety.", color = Muted)
                    if (state.candidates.isEmpty()) {
                        Text("No plant matches found. Try another photo.", color = Ink)
                        PrimaryButton("Retry", onClick = onRetry)
                    }
                    state.candidates.forEachIndexed { index, candidate ->
                        val selected = chosen == index
                        Card(
                            colors = CardDefaults.cardColors(containerColor = if (selected) Mint else Color.White),
                            border = if (selected) BorderStroke(2.dp, Forest) else null,
                            shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = { chosen = index })) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(candidate.common ?: candidate.scientific, fontWeight = FontWeight.Bold, color = Ink)
                                    Text(candidate.scientific, color = Muted, style = MaterialTheme.typography.bodySmall)
                                    candidate.family?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodySmall) }
                                }
                                candidate.score?.let { Text("%.1f%%".format(java.util.Locale.US, it * 100), color = Forest) }
                                RadioButton(selected = selected, onClick = null)
                            }
                        }
                    }
                    if (!state.demo) Text("Identification powered by Pl@ntNet", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
            if (state !is com.example.ecoeye.ui.IdentificationState.Loading) {
                SecondaryButton("Choose another photo", onClick = onChooseAnother)
            }
        }
        if (results != null && results.candidates.isNotEmpty()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 20.dp)) {
                if (settings is com.example.ecoeye.ui.SettingsState.Error) {
                    Text("Settings are unavailable. Retry before confirming.", color = Muted)
                    TextButton(onClick = onRetrySettings) { Text("Retry settings") }
                } else if (settings !is com.example.ecoeye.ui.SettingsState.Ready || settings.writing) {
                    Text("Loading settings…", color = Muted)
                }
                PrimaryButton("Confirm match", enabled = settings is com.example.ecoeye.ui.SettingsState.Ready && !settings.writing) { onConfirm(results.candidates[chosen], results.demo) }
            }
        }
    }
}
