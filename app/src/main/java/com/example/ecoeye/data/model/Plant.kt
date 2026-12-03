package com.example.ecoeye.data.model

import androidx.compose.ui.graphics.Color
import com.example.ecoeye.ui.theme.*

internal enum class Risk(val label: String, val fg: Color, val bg: Color, val icon: String) {
    UNKNOWN("Safety information unavailable.", Muted, Pale, "?"),
    SAFE("Generally safe", Forest, Mint, "✅"),
    CAUTION("Caution", Amber, AmberBg, "⚠️"),
    HAZARDOUS("Hazardous", Warning, WarningBg, "☠️"),
    TOXIC("Toxic", Warning, WarningBg, "☠️")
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
    val providerId: String? = null
) : java.io.Serializable
