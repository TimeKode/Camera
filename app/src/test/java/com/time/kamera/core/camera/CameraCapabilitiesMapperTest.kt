package com.time.kamera.core.camera

import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.CameraCapabilitiesMapper
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.ExtensionCapabilities
import com.time.kamera.core.camera.capabilities.HighSpeedVideoProfile
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.RawCameraCharacteristicsSnapshot
import com.time.kamera.core.camera.capabilities.RawPhysicalLensInfo
import com.time.kamera.core.camera.capabilities.RawSize
import com.time.kamera.core.camera.capabilities.VideoQualityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCapabilitiesMapperTest {
    @Test
    fun flagshipLogicalMultiCameraMapsLensesZoomChipsAndFormats() {
        val snapshot =
            RawCameraCharacteristicsSnapshot(
                cameraId = "0",
                facing = LensFacing.BACK,
                hardwareLevelCode = RawCameraCharacteristicsSnapshot.HW_LEVEL_3,
                requestCapabilities =
                    setOf(
                        RawCameraCharacteristicsSnapshot.CAPABILITY_LOGICAL_MULTI_CAMERA,
                        RawCameraCharacteristicsSnapshot.CAPABILITY_RAW,
                    ),
                physicalCameraIds = listOf("2", "3", "4"),
                physicalLensInfos =
                    listOf(
                        RawPhysicalLensInfo(physicalId = "2", focalLengthsMm = listOf(2.2f), sensorWidthMm = 4.8f),
                        RawPhysicalLensInfo(physicalId = "3", focalLengthsMm = listOf(4.4f), sensorWidthMm = 8.2f),
                        RawPhysicalLensInfo(physicalId = "4", focalLengthsMm = listOf(13.2f), sensorWidthMm = 5.0f),
                    ),
                logicalFocalLengthsMm = listOf(4.4f),
                minZoomRatio = 0.5f,
                maxZoomRatio = 30.0f,
                hasFlashUnit = true,
                afModeCodes =
                    listOf(
                        RawCameraCharacteristicsSnapshot.AF_MODE_AUTO,
                        RawCameraCharacteristicsSnapshot.AF_MODE_CONTINUOUS_PICTURE,
                    ),
                maxAfRegions = 1,
                maxAeRegions = 1,
                exposureMinIndex = -12,
                exposureMaxIndex = 12,
                exposureStepEv = 0.333f,
                supportsJpegOutput = true,
                supportsUltraHdrOutput = true,
                supportsRawOutput = true,
                supportedJpegSizes = listOf(RawSize(4032, 3024), RawSize(3840, 2160)),
                supportedVideoQualities = listOf(VideoQualityLevel.FHD, VideoQualityLevel.UHD),
                aeFpsRanges = listOf(30..30, 60..60),
                highSpeedProfiles = listOf(HighSpeedVideoProfile(1920, 1080, 120, 120)),
                videoStabilizationModeCodes =
                    listOf(
                        RawCameraCharacteristicsSnapshot.VIDEO_STAB_OFF,
                        RawCameraCharacteristicsSnapshot.VIDEO_STAB_ON,
                        RawCameraCharacteristicsSnapshot.VIDEO_STAB_PREVIEW_STABILIZATION,
                    ),
                isVideoStabilizationSupportedByCameraX = true,
                supportedDynamicRanges = listOf("SDR-8bit", "HLG-10bit"),
                supportsHdr10Bit = true,
                extensions = ExtensionCapabilities(hdr = true, night = true, bokeh = true),
                sensorOrientationDegrees = 90,
            )

        val mapped = CameraCapabilitiesMapper.map(snapshot)

        assertTrue(mapped.isLogicalMultiCamera)
        assertTrue(mapped.supportsUltraWideViaZoom)
        assertEquals("LEVEL_3", mapped.hardwareLevel)
        assertEquals(listOf(".5", "1x", "2x", "3x"), mapped.zoomChips.map { it.label })
        assertTrue(mapped.outputFormats.supportsRawDng)
        assertTrue(mapped.outputFormats.supportsUltraHdrJpegR)
        assertTrue(mapped.video.supportsHdr10Bit)
        assertTrue(mapped.video.supportsVideoStabilization)
        assertEquals(3, mapped.physicalLenses.size)
        assertEquals(0.5f, mapped.physicalLenses.first().equivalentZoomFactor, 0.01f)
        assertEquals(3.0f, mapped.physicalLenses.last().equivalentZoomFactor, 0.01f)
        assertEquals(
            listOf(CameraAspectRatio.RATIO_4_3, CameraAspectRatio.RATIO_16_9, CameraAspectRatio.RATIO_1_1),
            mapped.supportedAspectRatios,
        )
    }

    @Test
    fun singleLensFrontCameraNeverInventsUltraWideOrTelephotoChips() {
        val snapshot =
            RawCameraCharacteristicsSnapshot(
                cameraId = "1",
                facing = LensFacing.FRONT,
                hardwareLevelCode = RawCameraCharacteristicsSnapshot.HW_LEVEL_LIMITED,
                requestCapabilities = emptySet(),
                physicalCameraIds = emptyList(),
                physicalLensInfos = emptyList(),
                logicalFocalLengthsMm = listOf(3.1f),
                minZoomRatio = 1.0f,
                maxZoomRatio = 4.0f,
                hasFlashUnit = false,
                afModeCodes = listOf(RawCameraCharacteristicsSnapshot.AF_MODE_OFF),
                maxAfRegions = 0,
                maxAeRegions = 1,
                exposureMinIndex = -6,
                exposureMaxIndex = 6,
                exposureStepEv = 0.5f,
                supportsJpegOutput = true,
                supportsUltraHdrOutput = false,
                supportsRawOutput = false,
                supportedJpegSizes = listOf(RawSize(3264, 2448)),
                supportedVideoQualities = listOf(VideoQualityLevel.HD, VideoQualityLevel.FHD),
                aeFpsRanges = listOf(15..30, 30..30),
                highSpeedProfiles = emptyList(),
                videoStabilizationModeCodes = listOf(RawCameraCharacteristicsSnapshot.VIDEO_STAB_OFF),
                isVideoStabilizationSupportedByCameraX = false,
                supportedDynamicRanges = listOf("SDR-8bit"),
                supportsHdr10Bit = false,
                extensions = ExtensionCapabilities(),
                sensorOrientationDegrees = 270,
            )

        val mapped = CameraCapabilitiesMapper.map(snapshot)

        assertFalse(mapped.isLogicalMultiCamera)
        assertFalse(mapped.supportsUltraWideViaZoom)
        assertFalse(mapped.hasFlash)
        assertFalse(mapped.outputFormats.supportsRawDng)
        assertFalse(mapped.video.supportsVideoStabilization)
        assertEquals(listOf("1x"), mapped.zoomChips.map { it.label })
        assertEquals(listOf(CameraAspectRatio.RATIO_4_3, CameraAspectRatio.RATIO_1_1), mapped.supportedAspectRatios)
    }

    @Test
    fun debugReportContainsDeviceSummaryAndCameraDetails() {
        val back =
            CameraCapabilitiesMapper.map(
                RawCameraCharacteristicsSnapshot(
                    cameraId = "0",
                    facing = LensFacing.BACK,
                    hardwareLevelCode = RawCameraCharacteristicsSnapshot.HW_LEVEL_FULL,
                    requestCapabilities = emptySet(),
                    physicalCameraIds = emptyList(),
                    physicalLensInfos = emptyList(),
                    logicalFocalLengthsMm = listOf(4.2f),
                    minZoomRatio = 0.6f,
                    maxZoomRatio = 8.0f,
                    hasFlashUnit = true,
                    afModeCodes = listOf(RawCameraCharacteristicsSnapshot.AF_MODE_CONTINUOUS_PICTURE),
                    maxAfRegions = 1,
                    maxAeRegions = 1,
                    exposureMinIndex = -10,
                    exposureMaxIndex = 10,
                    exposureStepEv = 0.25f,
                    supportsJpegOutput = true,
                    supportsUltraHdrOutput = false,
                    supportsRawOutput = false,
                    supportedJpegSizes = listOf(RawSize(4000, 3000)),
                    supportedVideoQualities = listOf(VideoQualityLevel.FHD),
                    aeFpsRanges = listOf(30..30),
                    highSpeedProfiles = emptyList(),
                    videoStabilizationModeCodes = emptyList(),
                    isVideoStabilizationSupportedByCameraX = false,
                    supportedDynamicRanges = listOf("SDR-8bit"),
                    supportsHdr10Bit = false,
                    extensions = ExtensionCapabilities(night = true),
                    sensorOrientationDegrees = 90,
                ),
            )
        val report =
            DeviceCameraCapabilities(
                deviceSummary = "TestPhone X",
                androidSdkInt = 35,
                cameras = listOf(back),
            ).toDebugReport()

        assertTrue(report.contains("TestPhone X"))
        assertTrue(report.contains("ID=0"))
        assertTrue(report.contains("NIGHT"))
        assertTrue(report.contains(".6"))
    }
}
