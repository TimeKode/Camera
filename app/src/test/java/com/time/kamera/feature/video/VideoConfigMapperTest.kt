package com.time.kamera.feature.video

import com.time.kamera.core.camera.capabilities.CameraCapabilitiesMapper
import com.time.kamera.core.camera.capabilities.ExtensionCapabilities
import com.time.kamera.core.camera.capabilities.HighSpeedVideoProfile
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.RawCameraCharacteristicsSnapshot
import com.time.kamera.core.camera.capabilities.VideoQualityLevel
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.VideoConfigMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoConfigMapperTest {
    private fun makeCaps(
        qualities: List<VideoQualityLevel>,
        fpsRanges: List<IntRange>,
        highSpeed: List<HighSpeedVideoProfile>,
        hdr10: Boolean,
        stab: Boolean,
    ) = CameraCapabilitiesMapper.map(
        RawCameraCharacteristicsSnapshot(
            cameraId = "0",
            facing = LensFacing.BACK,
            hardwareLevelCode = RawCameraCharacteristicsSnapshot.HW_LEVEL_FULL,
            requestCapabilities = emptySet(),
            physicalCameraIds = emptyList(),
            physicalLensInfos = emptyList(),
            logicalFocalLengthsMm = listOf(4.2f),
            minZoomRatio = 0.5f,
            maxZoomRatio = 10.0f,
            hasFlashUnit = true,
            afModeCodes = emptyList(),
            maxAfRegions = 1,
            maxAeRegions = 1,
            exposureMinIndex = -12,
            exposureMaxIndex = 12,
            exposureStepEv = 0.33f,
            supportsJpegOutput = true,
            supportsUltraHdrOutput = false,
            supportsRawOutput = false,
            supportedJpegSizes = emptyList(),
            supportedVideoQualities = qualities,
            aeFpsRanges = fpsRanges,
            highSpeedProfiles = highSpeed,
            videoStabilizationModeCodes = emptyList(),
            isVideoStabilizationSupportedByCameraX = stab,
            supportedDynamicRanges = if (hdr10) listOf("SDR-8bit", "HLG-10bit") else listOf("SDR-8bit"),
            supportsHdr10Bit = hdr10,
            extensions = ExtensionCapabilities(),
            sensorOrientationDegrees = 90,
        ),
    )

    @Test
    fun deviceWithHighSpeedProfilesExposesSloMoAndTimeLapse() {
        val caps =
            makeCaps(
                qualities = listOf(VideoQualityLevel.HD, VideoQualityLevel.FHD, VideoQualityLevel.UHD),
                fpsRanges = listOf(24..24, 30..30, 60..60),
                highSpeed =
                    listOf(
                        HighSpeedVideoProfile(1280, 720, 240, 240),
                        HighSpeedVideoProfile(1920, 1080, 120, 120),
                    ),
                hdr10 = true,
                stab = true,
            )

        val summary = VideoConfigMapper.buildSummary(caps)
        assertEquals(
            listOf(
                CameraCaptureMode.PHOTO,
                CameraCaptureMode.VIDEO,
                CameraCaptureMode.SLO_MO,
                CameraCaptureMode.TIME_LAPSE,
            ),
            summary.availableModes,
        )
        assertEquals(listOf(24, 30, 60), summary.supportedFpsOptions)
        assertTrue(summary.supportsHdr10Bit)
        assertTrue(summary.supportsStabilization)
        assertEquals("1080p · 120", VideoConfigMapper.formatSlowMoProfileLabel(summary.slowMotionProfiles.first()))
    }

    @Test
    fun deviceWithoutHighSpeedProfilesHidesSloMoMode() {
        val caps =
            makeCaps(
                qualities = listOf(VideoQualityLevel.HD, VideoQualityLevel.FHD),
                fpsRanges = listOf(15..30, 30..30),
                highSpeed = emptyList(),
                hdr10 = false,
                stab = false,
            )

        val summary = VideoConfigMapper.buildSummary(caps)
        assertFalse(CameraCaptureMode.SLO_MO in summary.availableModes)
        assertTrue(CameraCaptureMode.VIDEO in summary.availableModes)
        assertTrue(CameraCaptureMode.TIME_LAPSE in summary.availableModes)
        assertEquals(listOf(30), summary.supportedFpsOptions)
        assertEquals(
            VideoQualityLevel.FHD,
            VideoConfigMapper.resolveQuality(VideoQualityLevel.UHD, summary.supportedQualities),
        )
    }
}
