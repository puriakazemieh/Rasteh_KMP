package com.kazemieh.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RedesignPaletteTest {
    @Test
    fun textContrastAndScrimOpacity() {
        fun verify(text: Color, background: Color) {
            val a = text.luminance()
            val b = background.luminance()
            val ratio = (maxOf(a,b) + 0.05) / (minOf(a,b) + 0.05)
            assertTrue(ratio >= 4.5, "Contrast $ratio for $text on $background")
        }
        for (palette in listOf(LightPalette, DarkPalette)) with(palette) {
            verify(ink, canvas)
            verify(muted, surface)
            verify(brand, surface)
            verify(brand, light)
            verify(onAction, action)
            verify(danger, errorBg)
            verify(green, successBg)
        }
        assertEquals(Color(0x8020152F), LightPalette.scrim)
        assertEquals(Color(0xB806030D), DarkPalette.scrim)
        assertEquals(DarkPalette.brand, DarkAppColorScheme.primary)
    }
}
