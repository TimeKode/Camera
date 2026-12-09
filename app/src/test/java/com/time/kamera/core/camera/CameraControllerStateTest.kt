package com.time.kamera.core.camera

import com.time.kamera.core.camera.capabilities.CameraCapabilitiesMapper
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.ExtensionCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.RawCameraCharacteristicsSnapshot
import com.time.kamera.core.camera.controller.CameraFlashMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraControllerStateTest {
    private fun createCapabilities(): DeviceCameraCapabilities {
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
                    minZoomRatio = 0.5f,
                    maxZoomRatio = 10.0f,
                    hasFlashUnit = true,
                    afModeCodes = listOf(RawCameraCharacteristicsSnapshot.AF_MODE_CONTINUOUS_PICTURE),
                    maxAfRegions = 1,
                    maxAeRegions = 1,
                    exposureMinIndex = -12,
                    exposureMaxIndex = 12,
                    exposureStepEv = 0.33f,
                    supportsJpegOutput = true,
                    supportsUltraHdrOutput = false,
                    supportsRawOutput = false,
                    supportedJpegSizes = emptyList(),
                    supportedVideoQualities = emptyList(),
                    aeFpsRanges = emptyList(),
                    highSpeedProfiles = emptyList(),
                    videoStabilizationModeCodes = emptyList(),
                    isVideoStabilizationSupportedByCameraX = false,
                    supportedDynamicRanges = emptyList(),
                    supportsHdr10Bit = false,
                    extensions = ExtensionCapabilities(),
                    sensorOrientationDegrees = 90,
                ),
            )
        val front =
            CameraCapabilitiesMapper.map(
                RawCameraCharacteristicsSnapshot(
                    cameraId = "1",
                    facing = LensFacing.FRONT,
                    hardwareLevelCode = RawCameraCharacteristicsSnapshot.HW_LEVEL_LIMITED,
                    requestCapabilities = emptySet(),
                    physicalCameraIds = emptyList(),
                    physicalLensInfos = emptyList(),
                    logicalFocalLengthsMm = listOf(3.0f),
                    minZoomRatio = 1.0f,
                    maxZoomRatio = 2.0f,
                    hasFlashUnit = false,
                    afModeCodes = emptyList(),
                    maxAfRegions = 0,
                    maxAeRegions = 1,
                    exposureMinIndex = -6,
                    exposureMaxIndex = 6,
                    exposureStepEv = 0.5f,
                    supportsJpegOutput = true,
                    supportsUltraHdrOutput = false,
                    supportsRawOutput = false,
                    supportedJpegSizes = emptyList(),
                    supportedVideoQualities = emptyList(),
                    aeFpsRanges = emptyList(),
                    highSpeedProfiles = emptyList(),
                    videoStabilizationModeCodes = emptyList(),
                    isVideoStabilizationSupportedByCameraX = false,
                    supportedDynamicRanges = emptyList(),
                    supportsHdr10Bit = false,
                    extensions = ExtensionCapabilities(),
                    sensorOrientationDegrees = 270,
                ),
            )
        return DeviceCameraCapabilities("TestDevice", 35, listOf(back, front))
    }

    @Test
    fun zoomAndExposureClampToActiveCameraCapabilities() =
        runBlocking {
            val controller = FakeCameraController(createCapabilities())
            controller.initialize(LensFacing.BACK)

            controller.setZoomRatio(50.0f)
            assertEquals(10.0f, controller.uiState.value.zoomRatio, 0.001f)

            controller.setZoomRatio(0.1f)
            assertEquals(0.5f, controller.uiState.value.zoomRatio, 0.001f)

            controller.setExposureIndex(100)
            assertEquals(12, controller.uiState.value.exposureIndex)

            controller.setExposureIndex(-100)
            assertEquals(-12, controller.uiState.value.exposureIndex)
        }

    @Test
    fun switchingToFrontCameraDisablesTorchAndRespectsMissingFlash() =
        runBlocking {
            val controller = FakeCameraController(createCapabilities())
            controller.initialize(LensFacing.BACK)

            assertTrue(controller.uiState.value.canSwitchCamera)
            controller.setTorchEnabled(true)
            assertTrue(controller.uiState.value.torchEnabled)

            controller.switchCamera()
            assertEquals(LensFacing.FRONT, controller.uiState.value.facing)
            assertFalse(controller.uiState.value.torchEnabled)

            // Front camera has no flash/torch — enabling should be ignored
            controller.setTorchEnabled(true)
            assertFalse(controller.uiState.value.torchEnabled)

            controller.setFlashMode(CameraFlashMode.OFF)
            assertEquals(CameraFlashMode.OFF, controller.uiState.value.flashMode)
            controller.setFlashMode(CameraFlashMode.ON)
            assertEquals(CameraFlashMode.OFF, controller.uiState.value.flashMode)
        }
}
