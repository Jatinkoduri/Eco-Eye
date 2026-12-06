package com.example.ecoeye.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import android.app.Activity
import androidx.core.view.WindowCompat
import com.example.ecoeye.data.Appearance
import com.example.ecoeye.data.model.Risk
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


internal val DarkBackground = Color(0xFF101D15)
internal val DarkSurface = Color(0xFF1C2C21)
internal val DarkInk = Color(0xFFE0EFE1)
internal val DarkMuted = Color(0xFFBACCC0)
internal val DarkForest = Color(0xFFA8DBAE)
internal val DarkMint = Color(0xFF2C4432)
internal val DarkWarning = Color(0xFFFFB4AB)
internal val DarkWarningBg = Color(0xFF5B251F)
internal val DarkAmber = Color(0xFFFFD78D)
internal val DarkAmberBg = Color(0xFF523D18)

internal val UiForest: Color @Composable get() = MaterialTheme.colorScheme.primary
internal val UiLeaf: Color @Composable get() = MaterialTheme.colorScheme.secondary
internal val UiPale: Color @Composable get() = MaterialTheme.colorScheme.background
internal val UiMint: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
internal val UiInk: Color @Composable get() = MaterialTheme.colorScheme.onSurface
internal val UiMuted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val UiSurface: Color @Composable get() = MaterialTheme.colorScheme.surface
internal val UiWarning: Color @Composable get() = if (LocalDark.current) DarkWarning else Warning
internal val UiWarningBg: Color @Composable get() = if (LocalDark.current) DarkWarningBg else WarningBg
internal val UiAmber: Color @Composable get() = if (LocalDark.current) DarkAmber else Amber
internal val UiAmberBg: Color @Composable get() = if (LocalDark.current) DarkAmberBg else AmberBg
internal val UiInfoBg: Color @Composable get() = if (LocalDark.current) Color(0xFF193D48) else InfoBg
internal val UiInfoInk: Color @Composable get() = if (LocalDark.current) Color(0xFFA6D7E8) else InfoInk
internal val LocalDark = androidx.compose.runtime.staticCompositionLocalOf { false }
internal val Risk.uiFg: Color @Composable get() = when (this) { Risk.UNKNOWN -> UiMuted; Risk.CAUTION -> UiAmber; else -> UiWarning }
internal val Risk.uiBg: Color @Composable get() = when (this) { Risk.UNKNOWN -> UiPale; Risk.CAUTION -> UiAmberBg; else -> UiWarningBg }

@Composable
internal fun EcoEyeTheme(appearance: Appearance = Appearance.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (appearance) { Appearance.SYSTEM -> isSystemInDarkTheme(); Appearance.LIGHT -> false; Appearance.DARK -> true }
    val scheme = if (dark) darkColorScheme(
        primary = DarkForest, onPrimary = Color(0xFF12391C), secondary = DarkForest,
        background = DarkBackground, onBackground = DarkInk, surface = DarkSurface,
        onSurface = DarkInk, onSurfaceVariant = DarkMuted, primaryContainer = DarkMint,
        onPrimaryContainer = DarkInk, error = DarkWarning
    ) else lightColorScheme(
        primary = Forest, onPrimary = Color.White, secondary = Leaf, background = Pale,
        onBackground = Ink, surface = Color.White, onSurface = Ink, onSurfaceVariant = Muted,
        primaryContainer = Mint, onPrimaryContainer = Ink
    )
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalDark provides dark) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
