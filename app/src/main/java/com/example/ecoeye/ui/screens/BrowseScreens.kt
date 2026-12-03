package com.example.ecoeye.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.example.ecoeye.data.*
import com.example.ecoeye.data.model.*
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.*

// ---------- Search ----------
@Composable
internal fun SearchScreen(onPlant: (Plant) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Caution", "Hazardous")
    val results = plants.filter { p ->
        (query.isBlank() || p.name.contains(query, true) || p.scientific.contains(query, true)) &&
                when (filter) {
                    "Caution" -> p.risk == Risk.CAUTION
                    "Hazardous" -> p.risk == Risk.HAZARDOUS || p.risk == Risk.TOXIC
                    else -> true
                }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Search", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink) }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search plants by name") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Clear") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White
                )
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Forest, selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        item {
            InfoCard(
                "Safety alert",
                "Hazardous plants like Poison Ivy are common on trails. Check safety before touching.",
                "⚠️", bg = Mint
            )
        }
        item { Text("Common plants", fontWeight = FontWeight.Bold, color = Ink, style = MaterialTheme.typography.titleMedium) }
        items(results) { PlantRow(it) { onPlant(it) } }
        if (results.isEmpty()) item { Text("No plants match your search.", color = Muted) }
    }
}

// ---------- History / Saved ----------
@Composable
internal fun ListScreen(
    title: String,
    subtitle: String,
    items: List<Discovery>,
    emptyText: String,
    onPlant: (Discovery) -> Unit,
    onEmptyAction: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.BookmarkBorder, null, tint = Leaf, modifier = Modifier.size(48.dp))
                    Text(emptyText, fontWeight = FontWeight.Bold)
                    Text("Identify a plant to get started.", color = Muted, textAlign = TextAlign.Center)
                    TextButton(onClick = onEmptyAction) { Text("Explore plants") }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.id }) { discovery ->
                    Column {
                        PlantRow(discovery.plant()) { onPlant(discovery) }
                        Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(discovery.identifiedAt)), color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
