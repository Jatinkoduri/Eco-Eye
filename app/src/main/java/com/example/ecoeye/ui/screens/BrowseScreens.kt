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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.ecoeye.R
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
    val localizedNames = plants.associate { it.scientific to curatedName(it.scientific) }
    val results = searchCatalog(plants, query, filter) { localizedNames[it.scientific] }
    val listState = rememberLazyListState()
    LazyColumn(
        Modifier.fillMaxSize(), state = listState,
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_search), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
            Text(stringResource(R.string.ui_search_the_bundled_plant_catalog), color = UiMuted, style = MaterialTheme.typography.bodySmall)
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.ui_search_plants_by_name)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.ui_clear_query)) } },
                singleLine = true, shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = UiSurface, unfocusedContainerColor = UiSurface)
            )
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(stringResource(when (f) { "Caution" -> R.string.filter_caution; "Hazardous" -> R.string.filter_hazardous; else -> R.string.filter_all })) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = UiForest, selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
                }
                TextButton(onClick = { query = ""; filter = "All" }) { Text(stringResource(R.string.ui_reset_search)) }
            }
        }
        if (showSafetyAlerts) item { InfoCard(stringResource(R.string.ui_safety_alert), stringResource(R.string.search_safety_alert_body), "⚠️", bg = UiMint) }
        item { Text(stringResource(R.string.ui_bundled_plants), fontWeight = FontWeight.Bold, color = UiInk, style = MaterialTheme.typography.titleMedium) }
        items(results, key = { it.scientific }) { PlantRow(it) { onPlant(it) } }
        if (plants.isEmpty()) item { Text(stringResource(R.string.ui_the_bundled_plant_catalog_is_empty), color = UiMuted) }
        else if (results.isEmpty()) item { Text(stringResource(R.string.ui_no_catalog_plants_match_your_search), color = UiMuted) }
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
        val explanation = stringResource(R.string.ui_history_entries_will_be_removed_save)
        if (wideDialog) {
            val maxHeight = (LocalConfiguration.current.screenHeightDp - 80).coerceAtLeast(160).dp
            Dialog(onDismissRequest = { showConfirmation = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(Modifier.fillMaxWidth(0.9f).widthIn(max = 600.dp).heightIn(max = maxHeight), shape = RoundedCornerShape(28.dp), tonalElevation = 6.dp) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(stringResource(R.string.ui_clear_history), style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { Text(explanation) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showConfirmation = false }) { Text(stringResource(R.string.ui_cancel)) }
                            TextButton(onClick = { showConfirmation = false; onClearHistory?.invoke() }) { Text(stringResource(R.string.ui_clear_history_496121)) }
                        }
                    }
                }
            }
        } else AlertDialog(
            onDismissRequest = { showConfirmation = false }, title = { Text(stringResource(R.string.ui_clear_history)) },
            text = { Text(explanation, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { showConfirmation = false; onClearHistory?.invoke() }) { Text(stringResource(R.string.ui_clear_history_496121)) } },
            dismissButton = { TextButton(onClick = { showConfirmation = false }) { Text(stringResource(R.string.ui_cancel)) } }
        )
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
            Text(subtitle, color = UiMuted, style = MaterialTheme.typography.bodySmall)
            if (onClearHistory != null && items.isNotEmpty() && loadState is DiscoveryLoadState.Ready) {
                TextButton(onClick = { showConfirmation = true }, enabled = !busy) { Text(stringResource(R.string.ui_clear_history_496121)) }
            }
        }
        when (loadState) {
            DiscoveryLoadState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            DiscoveryLoadState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.ui_could_not_load_discoveries), color = UiMuted)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.ui_retry)) }
                }
            }
            is DiscoveryLoadState.Ready -> if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.BookmarkBorder, null, tint = UiLeaf, modifier = Modifier.size(48.dp))
                        Text(emptyText, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.ui_identify_a_plant_to_get_started), color = UiMuted, textAlign = TextAlign.Center)
                        TextButton(onClick = onEmptyAction) { Text(stringResource(R.string.ui_explore_plants)) }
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
    val plant = discovery.plant().localized()
    val uri = discovery.photo?.let(photoFile)?.let(Uri::fromFile)
    val bitmap = rememberPhoto(uri, maxDimension = 256)
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (bitmap != null) Image(bitmap.asImageBitmap(), stringResource(R.string.ui_submitted_photo), Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            else Box(Modifier.size(60.dp).background(UiPale, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.LocalFlorist, stringResource(R.string.ui_photo_unavailable), tint = UiLeaf)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(plant.name, fontWeight = FontWeight.Bold, color = UiInk)
                Text(plant.scientific, color = UiMuted, style = MaterialTheme.typography.bodySmall)
                Text(formatDateTime(discovery.identifiedAt), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                val origin = stringResource(when (discovery.origin) { "demo" -> R.string.origin_demo; "live" -> R.string.origin_live; else -> R.string.origin_catalog })
                val status = stringResource(if (discovery.saved) R.string.status_saved else R.string.status_not_saved)
                Text(stringResource(R.string.discovery_origin_status, origin, status), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                RiskBadge(plant.risk)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.ui_view_plant), tint = UiMuted)
        }
    }
}
