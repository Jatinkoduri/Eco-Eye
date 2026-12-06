package com.example.ecoeye.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.ecoeye.ui.components.TopBar
import com.example.ecoeye.ui.theme.*

@Composable
internal fun HelpScreen(onBack: () -> Unit, onIntroduction: () -> Unit) {
    val links = LocalUriHandler.current
    Column(Modifier.fillMaxSize()) {
        TopBar("Help & support", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onIntroduction) { Text("View introduction") }
            HelpSection("Photograph or choose a plant", "Open the device camera or choose a photo from your gallery. Review the image and retake or choose another before continuing.")
            HelpSection("Live results and demo", "Live identification sends your photo to the identification service. Demo results are labeled examples and are not based on your photo. Scores are estimates; no candidate is a verified identification.")
            HelpSection("Safety and sources", "Only a few plants have curated safety information. Other results say Safety information unavailable; missing information does not mean safe. Open Plant safety for details and precautions. Do not rely on a photo result for medical or veterinary decisions.")
            HelpSection("Saved and History", "Save a discovery to keep it and its photo. When Save to history is on, future confirmed discoveries appear in History. Turning it off does not erase existing entries. Clear history asks for confirmation; saved discoveries and photos stay in Saved.")
            HelpSection("Search and settings", "Search covers the bundled plant catalog only. Safety alerts control optional reminders; the pet setting controls the optional pet section. Safety details and general precautions remain available.")
            HelpSection("Offline and connection", "Retained discoveries and their local photos can be reopened offline. Live identification needs a working connection to the identification service; if it fails, check your connection and retry or use demo results explicitly.")
            HelpSection("Storage and backup", "Discoveries, photos, and settings are stored on this device. Uninstalling or clearing app data removes them from the device. Android system backup may restore app data depending on device settings; Eco-Eye does not provide separate cloud sync or photo export.")
            Text("Sources and photo credits", fontWeight = FontWeight.Bold, color = UiForest)
            Text("Curated Details and Safety screens link their sources. Reference photos are labeled and include author, source, and license links.", color = UiInk)
            TextButton(onClick = { links.openUri("https://plants.ces.ncsu.edu/") }) { Text("NC State Extension plant resources") }
            TextButton(onClick = { links.openUri("https://www.aspca.org/pet-care/animal-poison-control") }) { Text("ASPCA Animal Poison Control") }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HelpSection(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiForest)
        Text(text, color = UiInk, style = MaterialTheme.typography.bodyMedium)
    }
}
