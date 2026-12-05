package com.example.ecoeye.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ---------- Colors ----------
internal val Forest = Color(0xFF236B3A)
internal val Leaf = Color(0xFF75A96B)
internal val Pale = Color(0xFFF2F7EE)
internal val Mint = Color(0xFFE4F0DF)
internal val Ink = Color(0xFF203326)
internal val Muted = Color(0xFF5C6B5E)
internal val Warning = Color(0xFFA43C35)
internal val WarningBg = Color(0xFFFFE9E6)
internal val Amber = Color(0xFF805700)
internal val AmberBg = Color(0xFFFFF1CC)
internal val InfoBg = Color(0xFFDDF1F7)
internal val InfoInk = Color(0xFF1F5F73)


@Composable
internal fun EcoEyeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Forest, onPrimary = Color.White,
            secondary = Leaf, background = Pale,
            surface = Color.White, onSurface = Ink
        ),
        content = content
    )
}
