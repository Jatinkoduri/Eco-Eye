package com.example.ecoeye.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

import com.example.ecoeye.data.model.*
import com.example.ecoeye.data.Discovery
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.*

// ---------- Species details ----------
@Composable
internal fun DetailsScreen(
    plant: Plant,
    photoUri: Uri?,
    discovery: Discovery?,
    isSaved: Boolean,
    onBack: () -> Unit,
    onSafety: () -> Unit,
    onSave: () -> Unit
) {
    val shown = rememberPhoto(photoUri)
    val compact = compactScreen()
    val landscape = landscapeScreen()
    val scrollWhole = compact && !landscape

    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar("", onBack)
        Column(
            (if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (shown != null) {
                Text("Your submitted photo", fontWeight = FontWeight.Bold, color = UiInk)
                Box(
                    Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(24.dp)).background(UiMint),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        shown.asImageBitmap(), null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                    )
                }
            } else if (photoUri != null) {
                Text("Submitted photo unavailable or loading.", color = UiMuted)
            }
            Column {
                if (plant.isDemo) Text("DEMO RESULT", color = UiMuted, fontWeight = FontWeight.Bold)
                Text(plant.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiForest)
                if (!plant.name.equals(plant.scientific, ignoreCase = true)) {
                    Text(plant.scientific, color = UiMuted, fontStyle = FontStyle.Italic)
                }
                Text(if (discovery == null || discovery.origin == "curated") "Catalog plant; not an identification." else "Identification is not verified.", color = UiMuted, style = MaterialTheme.typography.bodySmall)
                discovery?.let {
                    Text("Recorded ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it.identifiedAt))}", color = UiMuted, style = MaterialTheme.typography.bodySmall)
                    it.score?.let { score -> Text("Provider estimate: ${kotlin.math.round(score * 100).toInt()}%", color = UiMuted, style = MaterialTheme.typography.bodySmall) }
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = plant.risk.uiBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(plant.risk.icon, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(plant.risk.label, fontWeight = FontWeight.Bold, color = plant.risk.uiFg)
                        Text("Tap “Plant safety” for details", color = UiInk, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = UiSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow("Family", plant.family)
                    DetailRow("Habitat", plant.habitat)
                }
            }
            Text(plant.description, color = UiInk)
            plant.identifyingFeatures?.let {
                Text("Identifying features", Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
                Text(it, color = UiInk)
            }
            plant.referencePhoto?.let { photo ->
                Text("Reference photo", fontWeight = FontWeight.Bold, color = UiInk)
                Text("For comparison only; this does not confirm an identification.", color = UiMuted, style = MaterialTheme.typography.bodySmall)
                Image(
                    painterResource(photo.drawableId), "Reference photo of ${plant.scientific}",
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Fit
                )
                Text("Photo: ${photo.author} · ${photo.license} · resized", color = UiMuted, style = MaterialTheme.typography.bodySmall)
                val uriHandler = LocalUriHandler.current
                TextButton(onClick = { uriHandler.openUri(photo.sourceUrl) }) { Text("Photo source and attribution") }
                TextButton(onClick = { uriHandler.openUri(photo.licenseUrl) }) { Text("View photo license") }
            }
            SourceLinks("Information sources", plant.detailSources)
            Spacer(Modifier.height(4.dp))
        }
        if (landscape && compact) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { PrimaryButton(if (isSaved) "Saved ✓  (tap to remove)" else "Save discovery", onClick = onSave) }
                Box(Modifier.weight(1f)) { SecondaryButton("Plant safety", onClick = onSafety) }
            }
        } else Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(if (isSaved) "Saved ✓  (tap to remove)" else "Save discovery", onClick = onSave)
            SecondaryButton("Plant safety", onClick = onSafety)
        }
    }
}

@Composable
private fun SourceLinks(title: String, sources: List<ContentSource>) {
    if (sources.isEmpty()) return
    val uriHandler = LocalUriHandler.current
    Text(title, Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
    sources.forEach { source ->
        TextButton(onClick = { uriHandler.openUri(source.url) }, contentPadding = PaddingValues(0.dp)) {
            Text("${source.title} (reviewed ${source.reviewedOn})")
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    if (compactScreen()) Column(Modifier.fillMaxWidth()) {
        Text(label, color = UiMuted)
        Text(value, color = UiInk, fontWeight = FontWeight.Medium)
    } else Row(Modifier.fillMaxWidth()) {
        Text(label, color = UiMuted, modifier = Modifier.width(90.dp))
        Text(value, color = UiInk, fontWeight = FontWeight.Medium)
    }
}

// ---------- Safety ----------
@Composable
internal fun SafetyScreen(plant: Plant, petWarnings: Boolean, onBack: () -> Unit, onNext: () -> Unit) {
    val compact = compactScreen()
    val scrollWhole = compact && !landscapeScreen()
    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar("Plant safety", onBack)
        Column(
            (if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (plant.isDemo) Text("DEMO RESULT", color = UiMuted, fontWeight = FontWeight.Bold)
            Text("Identification is not verified.", color = UiMuted, style = MaterialTheme.typography.bodySmall)
            Card(
                colors = CardDefaults.cardColors(containerColor = plant.risk.uiBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(plant.risk.icon, fontSize = 36.sp)
                    Text(plant.risk.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = plant.risk.uiFg)
                    Text(plant.name, fontWeight = FontWeight.SemiBold)
                    Text(plant.safety, color = UiInk)
                }
            }
            if (plant.risk != Risk.UNKNOWN) {
                Text("Who is at risk", Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RiskWho("🧑", "People", plant.people, Modifier.fillMaxWidth())
                    if (petWarnings) RiskWho("🐾", "Pets", plant.pets, Modifier.fillMaxWidth())
                    plant.otherAnimals?.let { RiskWho("🐎", "Other animals", it, Modifier.fillMaxWidth()) }
                }
                Text("Precautions", Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
                Card(
                    colors = CardDefaults.cardColors(containerColor = UiSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        plant.precautions.forEach {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, null, tint = UiForest, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(it, color = UiInk)
                            }
                        }
                    }
                }
            }
            SourceLinks("Safety sources", plant.safetySources)
            if (plant.risk == Risk.UNKNOWN) {
                Text("No curated safety source or fun fact is available for this candidate.", color = UiMuted)
            }
            InfoCard(
                "If you think you've been exposed",
                "Contact a poison control center, doctor, or veterinarian right away.",
                "ℹ️", bg = UiInfoBg, titleColor = UiInfoInk
            )
            Text(
                "This educational prototype is not a substitute for professional identification or medical/veterinary advice.",
                style = MaterialTheme.typography.bodySmall, color = UiMuted
            )
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 20.dp)) {
            if (plant.risk == Risk.UNKNOWN) PrimaryButton("Back to details", onClick = onBack)
            else PrimaryButton("Continue", onClick = onNext)
        }
    }
}

@Composable
private fun RiskWho(emoji: String, who: String, text: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(emoji, fontSize = 22.sp)
            Text(who, fontWeight = FontWeight.Bold, color = UiForest)
            Text(text, color = UiInk, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------- Fun fact ----------
@Composable
internal fun FunFactScreen(
    plant: Plant,
    isSaved: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onExplore: () -> Unit
) {
    val compact = compactScreen()
    val landscape = landscapeScreen()
    val scrollWhole = compact && !landscape
    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar("Fun fact", onBack)
        Column(
            (if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (plant.isDemo) Text("DEMO RESULT", color = UiMuted, fontWeight = FontWeight.Bold)
            Box(Modifier.size(72.dp).background(UiInfoBg, CircleShape), contentAlignment = Alignment.Center) {
                Text("💡", fontSize = 34.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("Did you know?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
            Spacer(Modifier.height(10.dp))
            Text(plant.funFact, color = UiInk, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        }
        if (landscape && compact) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { PrimaryButton(if (isSaved) "Saved ✓  (tap to remove)" else "Save discovery", onClick = onSave) }
                Box(Modifier.weight(1f)) { SecondaryButton("Explore another", onClick = onExplore) }
            }
        } else Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(if (isSaved) "Saved ✓  (tap to remove)" else "Save discovery", onClick = onSave)
            SecondaryButton("Explore another", onClick = onExplore)
        }
    }
}

// ---------- Saved confirmation ----------
@Composable
internal fun SavedConfirmScreen(plant: Plant, isCatalog: Boolean, onViewSaved: () -> Unit, onKeepExploring: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.CheckCircle, null, tint = UiForest, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text(if (isCatalog) "Catalog plant saved!" else "Discovery saved!", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(plant.emoji, fontSize = 64.sp)
                Text(plant.name, fontWeight = FontWeight.Bold, color = UiForest, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                RiskBadge(plant.risk)
            }
        }
        Spacer(Modifier.height(28.dp))
        PrimaryButton("View saved", onClick = onViewSaved)
        Spacer(Modifier.height(10.dp))
        SecondaryButton("Keep exploring", onClick = onKeepExploring)
    }
}
