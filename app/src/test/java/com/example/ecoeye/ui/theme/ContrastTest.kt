package com.example.ecoeye.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private fun ratio(a: Color, b: Color): Float {
        val first = a.luminance()
        val second = b.luminance()
        return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
    }
    @Test fun sharedTextColorsMeetNormalTextThresholdOnTheirBackgrounds() {
        listOf(Forest to Color.White, Forest to Mint, Ink to Pale, Muted to Color.White,
            Muted to Pale, Warning to WarningBg, Amber to AmberBg, InfoInk to InfoBg,
            Ink to Color(0xFFA3CBA3)).forEach { (foreground, background) ->
            assertTrue("Contrast below 4.5 for $foreground on $background", ratio(foreground, background) >= 4.5f)
        }
    }
    @Test fun darkPaletteTextMeetsNormalTextContrast() {
        listOf(DarkInk to DarkBackground, DarkInk to DarkSurface, DarkMuted to DarkSurface,
            DarkForest to DarkSurface, DarkWarning to DarkWarningBg, DarkAmber to DarkAmberBg,
            DarkInk to DarkMint).forEach { (foreground, background) ->
            assertTrue("Contrast below 4.5 for $foreground on $background", ratio(foreground, background) >= 4.5f)
        }
    }
    @Test fun cameraGlyphHasNonTextContrast() {
        assertTrue(ratio(Color.White, Color(0xFF2878B4)) >= 3f)
    }
}
