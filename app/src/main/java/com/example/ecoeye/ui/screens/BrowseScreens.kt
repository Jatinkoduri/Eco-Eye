package com.example.ecoeye.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.ecoeye.data.*
import com.example.ecoeye.data.model.*
import com.example.ecoeye.ui.DiscoveryLoadState
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.*
import java.io.File

@Composable
internal fun SearchScreen(showSafetyAlerts: Boolean, onPlant: (Plant) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    val filters = listOf("All", "Caution", "Hazardous")
    val results = searchCatalog(plants, query, filter)
    val listState = rememberLazyListState()
    LazyColumn(
        Modifier.fillMaxSize(), state = listState,
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Search", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
            Text("Search the bundled plant catalog", color = UiMuted, style = MaterialTheme.typography.bodySmall)
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search plants by name") }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Clear query") } },
                singleLine = true, shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = UiSurface, unfocusedContainerColor = UiSurface)
            )
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = UiForest, selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
                }
                TextButton(onClick = { query = ""; filter = "All" }) { Text("Reset search") }
            }
        }
        if (showSafetyAlerts) item { InfoCard("Safety alert", "Hazardous plants like Poison Ivy are common on trails. Check safety before touching.", "⚠️", bg = UiMint) }
        item { Text("Bundled plants", fontWeight = FontWeight.Bold, color = UiInk, style = MaterialTheme.typography.titleMedium) }
        items(results, key = { it.scientific }) { PlantRow(it) { onPlant(it) } }
        if (plants.isEmpty()) item { Text("The bundled plant catalog is empty.", color = UiMuted) }
        else if (results.isEmpty()) item { Text("No catalog plants match your search and filters.", color = UiMuted) }
    }
}

@Composable
internal fun ListScreen(
    title: String, subtitle: String, loadState: DiscoveryLoadState, items: List<Discovery>,
    emptyText: String, onPlant: (String) -> Unit, onEmptyAction: () -> Unit,
    photoFile: (String) -> File?, onRetry: () -> Unit, onClearHistory: (() -> Unit)? = null,
    busy: Boolean = false
) {
    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    if (showConfirmation) {
        val wideDialog = compactScreen() && landscapeScreen()
        val explanation = "History entries will be removed. Saved discoveries and their photos will remain in Saved. Unsaved discoveries and photos no longer referenced will be deleted."
        if (wideDialog) {
            val maxHeight = (LocalConfiguration.current.screenHeightDp - 80).coerceAtLeast(160).dp
            Dialog(onDismissRequest = { showConfirmation = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(Modifier.fillMaxWidth(0.9f).widthIn(max = 600.dp).heightIn(max = maxHeight), shape = RoundedCornerShape(28.dp), tonalElevation = 6.dp) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text("Clear history?", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { Text(explanation) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showConfirmation = false }) { Text("Cancel") }
                            TextButton(onClick = { showConfirmation = false; onClearHistory?.invoke() }) { Text("Clear history") }
                        }
                    }
                }
            }
        } else AlertDialog(
            onDismissRequest = { showConfirmation = false }, title = { Text("Clear history?") },
            text = { Text(explanation, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { showConfirmation = false; onClearHistory?.invoke() }) { Text("Clear history") } },
            dismissButton = { TextButton(onClick = { showConfirmation = false }) { Text("Cancel") } }
        )
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
            Text(subtitle, color = UiMuted, style = MaterialTheme.typography.bodySmall)
            if (onClearHistory != null && items.isNotEmpty() && loadState is DiscoveryLoadState.Ready) {
                TextButton(onClick = { showConfirmation = true }, enabled = !busy) { Text("Clear history") }
            }
        }
        when (loadState) {
            DiscoveryLoadState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            DiscoveryLoadState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Could not load discoveries.", color = UiMuted)
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
            }
            is DiscoveryLoadState.Ready -> if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.BookmarkBorder, null, tint = UiLeaf, modifier = Modifier.size(48.dp))
                        Text(emptyText, fontWeight = FontWeight.Bold)
                        Text("Identify a plant to get started.", color = UiMuted, textAlign = TextAlign.Center)
                        TextButton(onClick = onEmptyAction) { Text("Explore plants") }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(items, key = { it.id }) { discovery -> DiscoveryRow(discovery, photoFile) { onPlant(discovery.id) } }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryRow(discovery: Discovery, photoFile: (String) -> File?, onClick: () -> Unit) {
    val plant = discovery.plant()
    val uri = discovery.photo?.let(photoFile)?.let(Uri::fromFile)
    val bitmap = rememberPhoto(uri, maxDimension = 256)
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (bitmap != null) Image(bitmap.asImageBitmap(), "Submitted photo", Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            else Box(Modifier.size(60.dp).background(UiPale, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.LocalFlorist, "Photo unavailable", tint = UiLeaf)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(plant.name, fontWeight = FontWeight.Bold, color = UiInk)
                Text(plant.scientific, color = UiMuted, style = MaterialTheme.typography.bodySmall)
                Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(discovery.identifiedAt)), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                Text(when (discovery.origin) { "demo" -> "Demo result"; "live" -> "Live result"; else -> "Catalog plant" } + if (discovery.saved) " · Saved" else " · Not saved", color = UiMuted, style = MaterialTheme.typography.bodySmall)
                RiskBadge(plant.risk)
            }
            Icon(Icons.Filled.ChevronRight, "View plant", tint = UiMuted)
        }
    }
}
