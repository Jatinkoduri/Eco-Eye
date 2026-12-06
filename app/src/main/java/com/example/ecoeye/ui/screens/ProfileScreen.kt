package com.example.ecoeye.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ecoeye.data.Setting
import com.example.ecoeye.data.Appearance
import com.example.ecoeye.ui.SettingsState
import com.example.ecoeye.ui.theme.*

@Composable
internal fun ProfileScreen(historyCount: Int, savedCount: Int, historyRisks: Int,
    settings: SettingsState, onSetting: (Setting, Boolean) -> Unit, onAppearance: (Appearance) -> Unit, onRetry: () -> Unit, onHelp: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Profile", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
        Card(colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(UiMint, CircleShape), contentAlignment = Alignment.Center) { Text("🧑‍🌾", fontSize = 28.sp) }
                Spacer(Modifier.width(14.dp))
                Column { Text("Nature Explorer", fontWeight = FontWeight.Bold, color = UiInk); Text("Keep discovering!", color = UiMuted) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("History", historyCount.toString(), Modifier.weight(1f))
            StatCard("Saved", savedCount.toString(), Modifier.weight(1f))
            StatCard("History risks", historyRisks.toString(), Modifier.weight(1f))
        }
        Text("Counts show current History and Saved entries; Saved includes catalog plants. History risks counts hazardous or toxic entries.", color = UiMuted, style = MaterialTheme.typography.bodySmall)
        Card(colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(vertical = 8.dp)) {
                when (settings) {
                    SettingsState.Loading -> Text("Loading settings…", Modifier.padding(16.dp), color = UiMuted)
                    SettingsState.Error -> Column(Modifier.padding(16.dp)) {
                        Text("Could not load settings. Try again to change them or confirm a match.", color = UiMuted)
                        TextButton(onClick = onRetry) { Text("Retry settings") }
                    }
                    is SettingsState.Ready -> {
                        Text("Appearance", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.Bold, color = UiInk)
                        listOf(Appearance.SYSTEM to "System default", Appearance.LIGHT to "Light", Appearance.DARK to "Dark").forEach { (value, label) ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = settings.settings.appearance == value, enabled = !settings.writing, role = Role.RadioButton) { onAppearance(value) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = settings.settings.appearance == value, onClick = null, enabled = !settings.writing)
                                Text(label, color = UiInk)
                            }
                        }
                        SettingRow("Safety alerts", "Show optional safety reminders in Search; safety details remain available.", settings.settings.alerts, !settings.writing) { onSetting(Setting.ALERTS, it) }
                        SettingRow("Save to history", "Keep future confirmed discoveries in History. Turning this off does not clear existing History.", settings.settings.history, !settings.writing) { onSetting(Setting.HISTORY, it) }
                        SettingRow("Show pet warnings", "Show the optional pet-specific section on Safety screens.", settings.settings.pets, !settings.writing) { onSetting(Setting.PETS, it) }
                        settings.error?.let { Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error) }
                    }
                }
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onHelp).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Help & support", Modifier.weight(1f), color = UiInk); Icon(Icons.Filled.ChevronRight, null, tint = UiMuted)
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiForest)
            Text(label, color = UiMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SettingRow(label: String, description: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(label, Modifier.clearAndSetSemantics { }, color = UiInk, fontWeight = FontWeight.Medium); Text(description, color = UiMuted, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled, modifier = Modifier.semantics { contentDescription = label }, colors = SwitchDefaults.colors(checkedTrackColor = UiForest))
    }
}
