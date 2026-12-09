package com.time.kamera.core.design

import com.time.kamera.core.design.motion.MornyeMotion
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class MornyeMotionTest {
    @Test
    fun dampingRatioEqualsOneMinusBounce() {
        assertEquals(1.0f, MornyeMotion.fast.dampingRatio, 0.0001f)
        assertEquals(1.0f, MornyeMotion.standard.dampingRatio, 0.0001f)
        assertEquals(1.0f, MornyeMotion.slow.dampingRatio, 0.0001f)
        assertEquals(0.85f, MornyeMotion.snappy.dampingRatio, 0.0001f)
        assertEquals(0.85f, MornyeMotion.carry.dampingRatio, 0.0001f)
        assertEquals(0.78f, MornyeMotion.landing.dampingRatio, 0.0001f)
        assertEquals(0.75f, MornyeMotion.press.dampingRatio, 0.0001f)
        assertEquals(0.78f, MornyeMotion.glassMorph.dampingRatio, 0.0001f)
    }

    @Test
    fun stiffnessMatchesTwoPiOverDurationSquared() {
        val expectedFast = ((2.0 * PI) / 0.25).let { it * it }.toFloat()
        val expectedCarry = ((2.0 * PI) / 0.48).let { it * it }.toFloat()
        val expectedSlow = ((2.0 * PI) / 0.50).let { it * it }.toFloat()

        assertEquals(expectedFast, MornyeMotion.fast.stiffness, 0.01f)
        assertEquals(expectedCarry, MornyeMotion.carry.stiffness, 0.01f)
        assertEquals(expectedSlow, MornyeMotion.slow.stiffness, 0.01f)
    }
}
