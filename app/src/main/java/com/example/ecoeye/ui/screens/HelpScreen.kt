package com.example.ecoeye.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.ecoeye.R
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
        TopBar(stringResource(R.string.ui_help_support), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onIntroduction) { Text(stringResource(R.string.view_intro)) }
            HelpSection(stringResource(R.string.ui_photograph_or_choose_a_plant), stringResource(R.string.ui_open_the_device_camera_or_choose_a_p))
            HelpSection(stringResource(R.string.ui_live_results_and_demo), stringResource(R.string.ui_live_identification_sends_your_photo))
            HelpSection(stringResource(R.string.ui_safety_and_sources), stringResource(R.string.ui_only_a_few_plants_have_curated_safet))
            HelpSection(stringResource(R.string.pet_my_pets), stringResource(R.string.pet_help))
            HelpSection(stringResource(R.string.ui_saved_and_history), stringResource(R.string.ui_save_a_discovery_to_keep_it_and_its))
            HelpSection(stringResource(R.string.ui_search_and_settings), stringResource(R.string.ui_search_covers_the_bundled_plant_cata))
            HelpSection(stringResource(R.string.ui_offline_and_connection), stringResource(R.string.ui_retained_discoveries_and_their_local))
            HelpSection(stringResource(R.string.ui_storage_and_backup), stringResource(R.string.ui_discoveries_photos_and_settings_are))
            Text(stringResource(R.string.ui_sources_and_photo_credits), fontWeight = FontWeight.Bold, color = UiForest)
            Text(stringResource(R.string.ui_curated_details_and_safety_screens_l), color = UiInk)
            TextButton(onClick = { links.openUri("https://plants.ces.ncsu.edu/") }) { Text(stringResource(R.string.ui_nc_state_extension_plant_resources)) }
            TextButton(onClick = { links.openUri("https://www.aspca.org/pet-care/animal-poison-control") }) { Text(stringResource(R.string.ui_aspca_animal_poison_control)) }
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
