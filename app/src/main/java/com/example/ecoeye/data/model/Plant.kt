package com.example.ecoeye.data.model

import androidx.compose.ui.graphics.Color
import com.example.ecoeye.ui.theme.*

// Display labels are string resources (see Risk.localizedLabel); enum names are stable internal values.
internal enum class Risk(val fg: Color, val bg: Color, val icon: String) {
    UNKNOWN(Muted, Pale, "?"),
    CAUTION(Amber, AmberBg, "⚠️"),
    HAZARDOUS(Warning, WarningBg, "☠️"),
    TOXIC(Warning, WarningBg, "☠️")
}

internal data class Plant(
    val name: String,
    val scientific: String,
    val family: String,
    val habitat: String,
    val description: String,
    val safety: String,
    val risk: Risk,
    val pets: String,
    val people: String,
    val precautions: List<String>,
    val funFact: String,
    val emoji: String,
    val isDemo: Boolean = false,
    val providerId: String? = null,
    val identifyingFeatures: String? = null,
    val otherAnimals: String? = null,
    val detailSources: List<ContentSource> = emptyList(),
    val safetySources: List<ContentSource> = emptyList(),
    val referencePhoto: ReferencePhoto? = null
) : java.io.Serializable

internal data class ContentSource(val title: String, val url: String, val reviewedOn: String) : java.io.Serializable

internal data class ReferencePhoto(
    val drawableId: Int,
    val author: String,
    val sourceUrl: String,
    val license: String,
    val licenseUrl: String
) : java.io.Serializable
