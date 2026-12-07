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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ecoeye.R
import androidx.compose.ui.res.stringResource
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
    Column(Modifier.fillMaxSize().background(UiPale)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close), tint = UiInk) }
            Text(stringResource(R.string.ui_camera), Modifier.semantics { heading() }, color = UiInk, fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.CameraAlt, null, tint = UiLeaf, modifier = Modifier.size(80.dp))
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.ui_open_your_device_camera_to_photograp), color = UiInk,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.ui_you_ll_be_able_to_review_your_photo), color = UiInk, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.camera_location_explanation), color = UiInk, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            Button(onClick = onShutter) { Text(stringResource(R.string.ui_open_device_camera)) }
            TextButton(onClick = onGallery) { Text(stringResource(R.string.ui_choose_from_gallery), color = UiInk) }
        }
    }
}

@Composable
internal fun PhotoReviewScreen(
    photoUri: Uri?, busy: Boolean, onClose: () -> Unit, onRetake: () -> Unit, onContinue: () -> Unit, onDemo: () -> Unit,
    replacementLabel: String = stringResource(R.string.ui_retake), imageDescription: String = stringResource(R.string.ui_captured_photo)
) {
    val photo = rememberPhoto(photoUri)
    val compact = compactScreen()
    Column(Modifier.fillMaxSize().then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
            Text(stringResource(R.string.ui_review_photo), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Box((if (compact) Modifier.height(180.dp) else Modifier.weight(1f)).fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF111A14)), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(photo.asImageBitmap(), imageDescription, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                Text(stringResource(R.string.ui_loading_photo_if_it_cannot_be_displa), color = Color.White, textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.ui_identify_with_pl_ntnet), enabled = photo != null && !busy, onClick = onContinue)
            SecondaryButton(stringResource(R.string.ui_try_demo_results), enabled = photo != null && !busy, onClick = onDemo)
            SecondaryButton(replacementLabel, enabled = !busy, onClick = onRetake)
        }
    }
}

// ---------- Gallery ----------
@Composable
internal fun GalleryScreen(onClose: () -> Unit, onBrowse: () -> Unit, busy: Boolean) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
            Text(stringResource(R.string.intro_photo_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.PhotoLibrary, null, tint = UiForest, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.ui_choose_a_photo_from_your_device_to_r),
                color = UiInk, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            PrimaryButton(if (busy) stringResource(R.string.ui_importing_photo) else stringResource(R.string.ui_choose_device_photo), enabled = !busy, onClick = onBrowse)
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
    // Saveable so the chosen candidate survives activity recreation (e.g. a per-app language change).
    var chosen by rememberSaveable(results) { mutableIntStateOf(0) }
    val compact = compactScreen()
    val scrollWhole = compact && !landscapeScreen()
    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar(if (results != null) stringResource(R.string.ui_possible_matches) else stringResource(R.string.ui_plant_identification), onClose)
        Column((if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (state) {
                is com.example.ecoeye.ui.IdentificationState.Loading -> {
                    CircularProgressIndicator(color = UiForest)
                    Text(stringResource(R.string.ui_identifying_your_photo_with_pl_ntnet), color = UiInk)
                }
                is com.example.ecoeye.ui.IdentificationState.Idle -> {
                    Text(stringResource(R.string.ui_the_previous_request_was_interrupted), color = UiInk)
                    PrimaryButton(stringResource(R.string.ui_retry), onClick = onRetry)
                }
                is com.example.ecoeye.ui.IdentificationState.Error -> {
                    Text(stringResource(state.message), color = UiInk)
                    PrimaryButton(stringResource(R.string.ui_retry), onClick = onRetry)
                }
                is com.example.ecoeye.ui.IdentificationState.Results -> {
                    Text(if (state.demo) stringResource(R.string.ui_demo_sample_results_not_based_on_you) else stringResource(R.string.ui_pl_ntnet_estimates_not_proof_of_iden), color = UiMuted)
                    if (state.candidates.isEmpty()) {
                        Text(stringResource(R.string.ui_no_plant_matches_found_try_another_p), color = UiInk)
                        PrimaryButton(stringResource(R.string.ui_retry), onClick = onRetry)
                    }
                    state.candidates.forEachIndexed { index, candidate ->
                        val selected = chosen == index
                        Card(
                            colors = CardDefaults.cardColors(containerColor = if (selected) UiMint else UiSurface),
                            border = if (selected) BorderStroke(2.dp, UiForest) else null,
                            shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = { chosen = index })) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    // Demo candidates are curated catalog plants; live names come from the provider as returned.
                                    Text((if (state.demo) curatedName(candidate.scientific) else null) ?: candidate.common ?: candidate.scientific, fontWeight = FontWeight.Bold, color = UiInk)
                                    Text(candidate.scientific, color = UiMuted, style = MaterialTheme.typography.bodySmall)
                                    candidate.family?.let { Text(it, color = UiMuted, style = MaterialTheme.typography.bodySmall) }
                                }
                                candidate.score?.let { Text(formatPercent(it, 1), color = UiForest) }
                                RadioButton(selected = selected, onClick = null)
                            }
                        }
                    }
                    if (!state.demo) Text(stringResource(R.string.ui_identification_powered_by_pl_ntnet), style = MaterialTheme.typography.bodySmall, color = UiMuted)
                }
            }
            if (state !is com.example.ecoeye.ui.IdentificationState.Loading) {
                SecondaryButton(stringResource(R.string.ui_choose_another_photo), onClick = onChooseAnother)
            }
        }
        if (results != null && results.candidates.isNotEmpty()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 20.dp)) {
                if (settings is com.example.ecoeye.ui.SettingsState.Error) {
                    Text(stringResource(R.string.ui_settings_are_unavailable_retry_befor), color = UiMuted)
                    TextButton(onClick = onRetrySettings) { Text(stringResource(R.string.ui_retry_settings)) }
                } else if (settings !is com.example.ecoeye.ui.SettingsState.Ready || settings.writing) {
                    Text(stringResource(R.string.ui_loading_settings), color = UiMuted)
                }
                PrimaryButton(stringResource(R.string.ui_confirm_match), enabled = settings is com.example.ecoeye.ui.SettingsState.Ready && !settings.writing) { onConfirm(results.candidates[chosen], results.demo) }
            }
        }
    }
}
