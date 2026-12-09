package com.time.kamera.feature.photo

import com.time.kamera.core.camera.capabilities.ZoomLensChip
import com.time.kamera.feature.photo.logic.ZoomRampMath
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomRampMathTest {
    @Test
    fun pinchScaleClampsWithinHardwareZoomBounds() {
        assertEquals(2.0f, ZoomRampMath.applyPinchScale(1.0f, 2.0f, 0.5f, 10.0f), 0.001f)
        assertEquals(10.0f, ZoomRampMath.applyPinchScale(8.0f, 2.0f, 0.5f, 10.0f), 0.001f)
        assertEquals(0.5f, ZoomRampMath.applyPinchScale(0.6f, 0.5f, 0.5f, 10.0f), 0.001f)
    }

    @Test
    fun logarithmicDialProgressRoundTripsAccurately() {
        val minZ = 0.5f
        val maxZ = 10.0f
        listOf(0.5f, 1.0f, 2.3f, 5.0f, 10.0f).forEach { z ->
            val progress = ZoomRampMath.zoomToDialProgress(z, minZ, maxZ)
            val restored = ZoomRampMath.dialProgressToZoom(progress, minZ, maxZ)
            assertEquals(z, restored, 0.01f)
        }
    }

    @Test
    fun activeChipSelectionAndFormattingFollowIosStyle() {
        val chips =
            listOf(
                ZoomLensChip(".5", 0.5f, true),
                ZoomLensChip("1x", 1.0f, true),
                ZoomLensChip("2x", 2.0f, false),
                ZoomLensChip("3x", 3.0f, true),
            )
        assertEquals(0, ZoomRampMath.findActiveChipIndex(0.5f, chips))
        assertEquals(1, ZoomRampMath.findActiveChipIndex(1.4f, chips))
        assertEquals(2, ZoomRampMath.findActiveChipIndex(2.3f, chips))
        assertEquals(3, ZoomRampMath.findActiveChipIndex(5.5f, chips))

        assertEquals("0.5x", ZoomRampMath.formatActiveZoomLabel(0.5f))
        assertEquals("1x", ZoomRampMath.formatActiveZoomLabel(1.0f))
        assertEquals("2.3x", ZoomRampMath.formatActiveZoomLabel(2.32f))
        assertEquals("12x", ZoomRampMath.formatActiveZoomLabel(12.4f))
        assertEquals(".5", ZoomRampMath.formatInactiveChipLabel(chips[0]))
        assertEquals("2", ZoomRampMath.formatInactiveChipLabel(chips[2]))
    }
}
