package com.example.ecoeye.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ecoeye.R
import com.example.ecoeye.data.*
import com.example.ecoeye.data.model.Plant
import com.example.ecoeye.ui.SettingsState
import com.example.ecoeye.ui.components.formatIsoDate
import com.example.ecoeye.ui.components.isolate
import com.example.ecoeye.ui.components.currentLocale
import com.example.ecoeye.ui.theme.*

@Composable
internal fun PetType.label(): String = stringResource(when (this) {
    PetType.DOG -> R.string.pet_dog
    PetType.CAT -> R.string.pet_cat
    PetType.RABBIT -> R.string.pet_rabbit
})

@Composable
internal fun PetCautions(plant: Plant, settings: SettingsState, details: Boolean, onConfigure: () -> Unit) {
    Text(stringResource(R.string.pet_cautions), Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
    when (settings) {
        SettingsState.Loading -> Text(stringResource(R.string.ui_loading_settings), color = UiMuted)
        SettingsState.Error -> Text(stringResource(R.string.ui_could_not_load_settings_try_again_to), color = UiMuted)
        is SettingsState.Ready -> {
            if (!settings.settings.pets) {
                Text(stringResource(R.string.pet_warnings_off), color = UiMuted)
                TextButton(onClick = onConfigure) { Text(stringResource(R.string.pet_open_profile)) }
            } else if (settings.settings.selectedPets.isEmpty()) {
                Text(stringResource(R.string.pet_none), color = UiMuted)
                TextButton(onClick = onConfigure) { Text(stringResource(R.string.pet_configure)) }
            } else {
                PetType.entries.filter { it in settings.settings.selectedPets }.forEach { pet ->
                    val evidence = petEvidence(plant.providerId, plant.scientific, pet)
                    val name = pet.label()
                    val message = when (evidence.status) {
                        PetEvidenceStatus.UNKNOWN -> stringResource(R.string.pet_unavailable, name)
                        PetEvidenceStatus.INGESTION_TOXIC -> stringResource(R.string.pet_ingestion, name)
                        PetEvidenceStatus.CONTACT_CAUTION -> stringResource(R.string.pet_contact, name)
                    }
                    if (details) {
                        val uriHandler = LocalUriHandler.current
                        Card(colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(name, fontWeight = FontWeight.Bold, color = UiForest)
                                Text(message, color = UiInk)
                                when (evidence.status) {
                                    PetEvidenceStatus.INGESTION_TOXIC -> Text(stringResource(R.string.pet_ingestion_precaution), color = UiInk)
                                    PetEvidenceStatus.CONTACT_CAUTION -> Text(stringResource(R.string.pet_contact_precaution), color = UiInk)
                                    PetEvidenceStatus.UNKNOWN -> Unit
                                }
                                evidence.source?.let { source ->
                                    if (currentLocale().language != "en") Text(stringResource(R.string.sources_in_english), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { uriHandler.openUri(source.url) }, shape = RoundedCornerShape(4.dp)) {
                                        Text(stringResource(R.string.source_reviewed, isolate(source.title), formatIsoDate(source.reviewedOn)))
                                    }
                                }
                            }
                        }
                    } else Text(message, color = UiInk)
                }
            }
        }
    }
}
