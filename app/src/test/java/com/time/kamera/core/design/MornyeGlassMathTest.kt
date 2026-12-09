package com.time.kamera.core.design

import com.time.kamera.core.design.glass.MornyeGlassLevel
import com.time.kamera.core.design.glass.MornyeGlassMath
import com.time.kamera.core.design.glass.MornyeGlassPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MornyeGlassMathTest {
    @Test
    fun liquidBlurRadiusMatchesClarityThresholds() {
        assertEquals(0f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 0.0f), 0.001f)
        assertEquals(0f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 0.2f), 0.001f)
        assertEquals(16f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 0.21f), 0.001f)
        assertEquals(16f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 0.59f), 0.001f)
        assertEquals(6f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 0.6f), 0.001f)
        assertEquals(6f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 0.89f), 0.001f)
        assertEquals(2f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 0.9f), 0.001f)
        assertEquals(2f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.LIQUID, 1.0f), 0.001f)
    }

    @Test
    fun frostedAndFlatBlurRadiiMatchSpec() {
        assertEquals(0f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.FROSTED, 0.5f), 0.001f)
        assertEquals(3f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.FROSTED, 0.51f), 0.001f)
        assertEquals(0f, MornyeGlassMath.computeBlurRadiusDp(MornyeGlassLevel.FLAT, 1.0f), 0.001f)
    }

    @Test
    fun tintStrengthFollowsQuadraticInverseClarity() {
        assertEquals(1.0f, MornyeGlassMath.computeTintStrength(0.0f), 0.0001f)
        assertEquals(0.25f, MornyeGlassMath.computeTintStrength(0.5f), 0.0001f)
        assertEquals(0.0625f, MornyeGlassMath.computeTintStrength(0.75f), 0.0001f)
        assertEquals(0.0f, MornyeGlassMath.computeTintStrength(1.0f), 0.0001f)
    }

    @Test
    fun flatLevelAlwaysProducesOpaqueSurface() {
        val darkFlat = MornyeGlassMath.computeFillRgba(isDark = true, clarity = 1.0f, level = MornyeGlassLevel.FLAT)
        val lightFlat = MornyeGlassMath.computeFillRgba(isDark = false, clarity = 1.0f, level = MornyeGlassLevel.FLAT)
        assertEquals(1.0f, darkFlat.alpha, 0.0001f)
        assertEquals(1.0f, lightFlat.alpha, 0.0001f)
    }

    @Test
    fun lightModeAlphaClampsToHalfMinimumAtFullClarity() {
        val navLight =
            MornyeGlassMath.computeFillRgba(
                isDark = false,
                clarity = 1.0f,
                level = MornyeGlassLevel.LIQUID,
                tintOpacity = MornyeGlassPreset.NAVIGATION.lightOpacity,
            )
        assertEquals(0.5f, navLight.alpha, 0.0001f)
    }

    @Test
    fun darkModeBlendsOverThirtyFivePercentBlackBackdrop() {
        val chromeDark =
            MornyeGlassMath.computeFillRgba(
                isDark = true,
                clarity = 1.0f,
                level = MornyeGlassLevel.LIQUID,
                strong = false,
            )
        assertEquals(0.6698f, chromeDark.alpha, 0.001f)
        assertTrue(chromeDark.red > 0f && chromeDark.red < 0.2f)
    }

    @Test
    fun zeroClarityLerpsCompletelyToOpaqueSurface() {
        val darkZero = MornyeGlassMath.computeFillRgba(isDark = true, clarity = 0.0f, level = MornyeGlassLevel.LIQUID)
        val lightZero = MornyeGlassMath.computeFillRgba(isDark = false, clarity = 0.0f, level = MornyeGlassLevel.LIQUID)
        assertEquals(1.0f, darkZero.alpha, 0.0001f)
        assertEquals(1.0f, lightZero.alpha, 0.0001f)
    }
}
