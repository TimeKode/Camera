package com.time.kamera.core.design

import androidx.compose.ui.graphics.Color
import com.time.kamera.core.design.tokens.MornyeAccent
import com.time.kamera.core.design.tokens.MornyeColorMath
import com.time.kamera.core.design.tokens.mornyeColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MornyeColorTokensTest {
    @Test
    fun yellowCameraAccentUsesBlackForeground() {
        assertFalse(MornyeColorMath.onAccentIsWhite(MornyeAccent.YELLOW.darkHex))
        val tokens = mornyeColors(isDark = true, accent = MornyeAccent.BLUE)
        assertEquals(Color.Black, tokens.onCameraAccent)
    }

    @Test
    fun darkLightBlueAndPurpleAccentsUseCorrectForegroundContrast() {
        assertTrue(MornyeColorMath.onAccentIsWhite(MornyeAccent.BLUE.lightHex))
        assertTrue(MornyeColorMath.onAccentIsWhite(MornyeAccent.PURPLE.lightHex))
        assertEquals(Color.White, MornyeColorMath.onAccentColor(0xFF000000L))
        assertEquals(Color.Black, MornyeColorMath.onAccentColor(0xFFFFFFFFL))
    }

    @Test
    fun themeAccentListContainsExactlySevenChoices() {
        assertEquals(7, MornyeAccent.ThemeAccents.size)
        assertFalse(MornyeAccent.YELLOW in MornyeAccent.ThemeAccents)
    }
}
