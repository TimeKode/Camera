package com.time.kamera.feature.photo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.CameraCapabilitiesMapper
import com.time.kamera.core.camera.capabilities.ExtensionCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.RawCameraCharacteristicsSnapshot
import com.time.kamera.core.camera.capabilities.ZoomLensChip
import com.time.kamera.core.camera.controller.CameraFlashMode
import com.time.kamera.core.camera.controller.CameraFocusState
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.camera.controller.PhotoExtensionMode
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.feature.photo.PhotoPreferences
import com.time.kamera.feature.photo.hardware.HorizonLevelReading
import com.time.kamera.feature.photo.logic.FocusReticleUiState
import com.time.kamera.feature.photo.logic.PhotoTimerOption

private fun previewUiState(): CameraUiState {
    val caps =
        CameraCapabilitiesMapper.map(
            RawCameraCharacteristicsSnapshot(
                cameraId = "0",
                facing = LensFacing.BACK,
                hardwareLevelCode = RawCameraCharacteristicsSnapshot.HW_LEVEL_3,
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
                supportsUltraHdrOutput = true,
                supportsRawOutput = false,
                supportedJpegSizes = emptyList(),
                supportedVideoQualities = emptyList(),
                aeFpsRanges = emptyList(),
                highSpeedProfiles = emptyList(),
                videoStabilizationModeCodes = emptyList(),
                isVideoStabilizationSupportedByCameraX = false,
                supportedDynamicRanges = emptyList(),
                supportsHdr10Bit = false,
                extensions = ExtensionCapabilities(hdr = true, night = true),
                sensorOrientationDegrees = 90,
            ),
        )
    return CameraUiState(
        isInitialized = true,
        activeCapabilities = caps,
        flashMode = CameraFlashMode.AUTO,
        aspectRatio = CameraAspectRatio.RATIO_4_3,
        extensionMode = PhotoExtensionMode.NIGHT,
        nightLatencyEstimateSec = 3,
        zoomRatio = 2.3f,
        minZoomRatio = 0.5f,
        maxZoomRatio = 10.0f,
        canSwitchCamera = true,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PhotoTopBarAndDrawerPreview() {
    MornyeTheme(darkTheme = true) {
        Column(modifier = Modifier.background(Color.Black).padding(vertical = 8.dp)) {
            PhotoTopBar(
                uiState = previewUiState(),
                timerOption = PhotoTimerOption.THREE_SECONDS,
                isDrawerOpen = true,
                iconRotationDegrees = 0f,
                onCycleFlash = {},
                onToggleNight = {},
                onToggleHdr = {},
                onCycleTimer = {},
                onCycleAspectRatio = {},
                onToggleDrawer = {},
                onOpenSettings = {},
            )
            ExtraPhotoControlsDrawer(
                visible = true,
                uiState = previewUiState(),
                preferences = PhotoPreferences(),
                timerOption = PhotoTimerOption.THREE_SECONDS,
                canToggleShutterSound = true,
                onCycleFlash = {},
                onToggleNight = {},
                onToggleHdr = {},
                onCycleTimer = {},
                onCycleAspectRatio = {},
                onToggleGrid = {},
                onToggleLevel = {},
                onToggleMirrorFront = {},
                onToggleUltraHdr = {},
                onToggleShutterSound = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ZoomChipsAndDialPreview() {
    MornyeTheme(darkTheme = true) {
        Column(modifier = Modifier.background(Color.Black).padding(16.dp)) {
            ZoomLensChipsBar(
                chips =
                    listOf(
                        ZoomLensChip(".5", 0.5f, true),
                        ZoomLensChip("1x", 1.0f, true),
                        ZoomLensChip("2x", 2.0f, false),
                    ),
                currentZoom = 2.3f,
                iconRotationDegrees = 0f,
                onSelectChipZoom = {},
                onLongPressOpenDial = {},
            )
            Box(modifier = Modifier.height(12.dp))
            ZoomDialControl(
                currentZoom = 2.3f,
                minZoom = 0.5f,
                maxZoom = 10.0f,
                onZoomChange = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1C1C1E)
@Composable
private fun FocusReticleLockedPreview() {
    MornyeTheme(darkTheme = true) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(Color(0xFF1C1C1EL)),
        ) {
            GridOverlay(visible = true)
            HorizonLevelOverlay(
                reading =
                    HorizonLevelReading(
                        isSensorAvailable = true,
                        rollDegrees = 0.4f,
                        isLevel = true,
                        isNearHorizontal = true,
                    ),
                enabled = true,
            )
            FocusReticleOverlay(
                reticle =
                    FocusReticleUiState(
                        visible = true,
                        normalizedX = 0.5f,
                        normalizedY = 0.5f,
                        focusState = CameraFocusState.LOCKED,
                        isAeAfLocked = true,
                        exposureIndex = 4,
                        exposureRange = -12..12,
                        showExposureSlider = true,
                    ),
                containerSize = IntSize(900, 700),
                onExposureDrag = { _, _ -> },
                onUnlockAeAf = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ShutterRowBurstPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(vertical = 16.dp)) {
            PhotoShutterRow(
                thumbnail = null,
                canSwitchCamera = true,
                isBurstActive = true,
                burstCount = 7,
                isTimerRunning = false,
                iconRotationDegrees = 0f,
                onThumbnailClick = {},
                onShutterTap = {},
                onBurstStart = {},
                onBurstStop = {},
                onSwitchCamera = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun TimerCountdownPreview() {
    MornyeTheme(darkTheme = true) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color.DarkGray),
        ) {
            TimerCountdownOverlay(remainingSeconds = 3, onCancel = {})
        }
    }
}
