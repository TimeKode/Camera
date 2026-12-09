package com.time.kamera.core.camera.controller

import com.time.kamera.core.camera.capabilities.CameraLensCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing

enum class CameraFlashMode {
    AUTO,
    ON,
    OFF,
}

enum class CameraFocusState {
    IDLE,
    FOCUSING,
    LOCKED,
    FAILED,
}

enum class CameraError {
    CAMERA_IN_USE,
    MAX_CAMERAS_IN_USE,
    CAMERA_DISABLED,
    NO_CAMERA_AVAILABLE,
    BIND_FAILED,
    UNKNOWN,
}

data class CameraUiState(
    val isInitialized: Boolean = false,
    val isBinding: Boolean = false,
    val isPreviewActive: Boolean = false,
    val facing: LensFacing = LensFacing.BACK,
    val activeCameraId: String? = null,
    val activeCapabilities: CameraLensCapabilities? = null,
    val zoomRatio: Float = 1.0f,
    val minZoomRatio: Float = 1.0f,
    val maxZoomRatio: Float = 1.0f,
    val torchEnabled: Boolean = false,
    val flashMode: CameraFlashMode = CameraFlashMode.AUTO,
    val exposureIndex: Int = 0,
    val exposureRange: IntRange = 0..0,
    val focusState: CameraFocusState = CameraFocusState.IDLE,
    val canSwitchCamera: Boolean = false,
    val error: CameraError? = null,
    val errorDetail: String? = null,
)
