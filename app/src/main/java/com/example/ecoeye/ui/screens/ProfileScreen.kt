package com.example.ecoeye.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.example.ecoeye.ui.components.formatCount
import com.example.ecoeye.R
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
import com.example.ecoeye.data.PetType
import com.example.ecoeye.ui.SettingsState
import com.example.ecoeye.ui.theme.*

@Composable
internal fun ProfileScreen(historyCount: Int, savedCount: Int, historyRisks: Int,
    settings: SettingsState, onSetting: (Setting, Boolean) -> Unit, onAppearance: (Appearance) -> Unit, onPet: (PetType, Boolean) -> Unit, onClearPets: () -> Unit, onRetry: () -> Unit, onHelp: () -> Unit) {
    var languageDialog by remember { mutableStateOf(false) }
    if (languageDialog) LanguageDialog(onDismiss = { languageDialog = false })
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.nav_profile), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
        Card(colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(UiMint, CircleShape), contentAlignment = Alignment.Center) { Text(stringResource(R.string.ui_message_f58ad5), fontSize = 28.sp) }
                Spacer(Modifier.width(14.dp))
                Column { Text(stringResource(R.string.ui_nature_explorer), fontWeight = FontWeight.Bold, color = UiInk); Text(stringResource(R.string.ui_keep_discovering), color = UiMuted) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(stringResource(R.string.nav_history), formatCount(historyCount), pluralStringResource(R.plurals.stat_history_description, historyCount, historyCount), Modifier.weight(1f))
            StatCard(stringResource(R.string.nav_saved), formatCount(savedCount), pluralStringResource(R.plurals.stat_saved_description, savedCount, savedCount), Modifier.weight(1f))
            StatCard(stringResource(R.string.ui_history_risks), formatCount(historyRisks), pluralStringResource(R.plurals.stat_risk_description, historyRisks, historyRisks), Modifier.weight(1f))
        }
        Text(stringResource(R.string.ui_counts_show_current_history_and_save), color = UiMuted, style = MaterialTheme.typography.bodySmall)
        Card(colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(vertical = 8.dp)) {
                when (settings) {
                    SettingsState.Loading -> Text(stringResource(R.string.ui_loading_settings), Modifier.padding(16.dp), color = UiMuted)
                    SettingsState.Error -> Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.ui_could_not_load_settings_try_again_to), color = UiMuted)
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.ui_retry_settings)) }
                    }
                    is SettingsState.Ready -> {
                        Text(stringResource(R.string.ui_appearance), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.Bold, color = UiInk)
                        listOf(Appearance.SYSTEM to stringResource(R.string.appearance_system), Appearance.LIGHT to stringResource(R.string.ui_light), Appearance.DARK to stringResource(R.string.ui_dark)).forEach { (value, label) ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = settings.settings.appearance == value, enabled = !settings.writing, role = Role.RadioButton) { onAppearance(value) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = settings.settings.appearance == value, onClick = null, enabled = !settings.writing)
                                Text(label, color = UiInk)
                            }
                        }
                        SettingRow(stringResource(R.string.ui_safety_alerts), stringResource(R.string.ui_show_optional_safety_reminders_in_se), settings.settings.alerts, !settings.writing) { onSetting(Setting.ALERTS, it) }
                        SettingRow(stringResource(R.string.ui_save_to_history), stringResource(R.string.ui_keep_future_confirmed_discoveries_in), settings.settings.history, !settings.writing) { onSetting(Setting.HISTORY, it) }
                        SettingRow(stringResource(R.string.ui_show_pet_warnings), stringResource(R.string.ui_show_the_optional_pet_specific_secti), settings.settings.pets, !settings.writing) { onSetting(Setting.PETS, it) }
                        Text(stringResource(R.string.pet_my_pets), Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
                        Text(stringResource(R.string.pet_explanation), Modifier.padding(horizontal = 16.dp), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                        PetType.entries.forEach { pet ->
                            val checked = pet in settings.settings.selectedPets
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, enabled = !settings.writing, role = Role.Checkbox) { onPet(pet, it) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = checked, onCheckedChange = null, enabled = !settings.writing)
                                Text(pet.label(), color = UiInk)
                            }
                        }
                        TextButton(onClick = onClearPets, enabled = !settings.writing && settings.settings.selectedPets.isNotEmpty(), modifier = Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.pet_clear)) }
                        settings.error?.let { Text(stringResource(it), Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error) }
                    }
                }
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { languageDialog = true }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.language), color = UiInk)
                        Text(stringResource(R.string.language_incomplete), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = UiMuted)
                }
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onHelp).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_help_support), Modifier.weight(1f), color = UiInk); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = UiMuted)
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, spoken: String, modifier: Modifier) {
    Card(modifier.clearAndSetSemantics { contentDescription = spoken }, colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(16.dp)) {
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

@Composable
private fun LanguageDialog(onDismiss: () -> Unit) {
    val choices = listOf("" to stringResource(R.string.language_system), "en" to "English", "es" to "Español", "zh-Hans" to "简体中文", "fil" to "Filipino", "vi" to "Tiếng Việt", "ar" to "العربية", "fr" to "Français", "ko" to "한국어", "pt" to "Português", "hi" to "हिन्दी")
    val selected = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.language)) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            choices.forEach { (tag, label) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = selected == tag, role = Role.RadioButton) {
                    onDismiss()
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected == tag, onClick = null)
                    Text(label, color = UiInk)
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } })
}
