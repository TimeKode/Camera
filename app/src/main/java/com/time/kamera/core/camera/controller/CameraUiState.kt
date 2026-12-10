package com.time.kamera.core.camera.controller

import android.net.Uri
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.CameraLensCapabilities
import com.time.kamera.core.camera.capabilities.HighSpeedVideoProfile
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.VideoQualityLevel
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.RecordingSessionState
import com.time.kamera.feature.video.logic.TimeLapseInterval

enum class CameraFlashMode {
    AUTO,
    ON,
    OFF,
    ;

    fun next(): CameraFlashMode =
        when (this) {
            AUTO -> ON
            ON -> OFF
            OFF -> AUTO
        }
}

enum class PhotoExtensionMode {
    NONE,
    HDR,
    NIGHT,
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
    CAPTURE_FAILED,
    RECORDING_FAILED,
    UNKNOWN,
}

data class CameraUiState(
    val isInitialized: Boolean = false,
    val isBinding: Boolean = false,
    val isPreviewActive: Boolean = false,
    val captureMode: CameraCaptureMode = CameraCaptureMode.PHOTO,
    val facing: LensFacing = LensFacing.BACK,
    val activeCameraId: String? = null,
    val activeCapabilities: CameraLensCapabilities? = null,
    val zoomRatio: Float = 1.0f,
    val minZoomRatio: Float = 1.0f,
    val maxZoomRatio: Float = 1.0f,
    val torchEnabled: Boolean = false,
    val flashMode: CameraFlashMode = CameraFlashMode.AUTO,
    val aspectRatio: CameraAspectRatio = CameraAspectRatio.RATIO_4_3,
    val extensionMode: PhotoExtensionMode = PhotoExtensionMode.NONE,
    val nightLatencyEstimateSec: Int? = null,
    val ultraHdrEnabled: Boolean = false,
    val videoQuality: VideoQualityLevel = VideoQualityLevel.FHD,
    val videoFps: Int = 30,
    val videoStabilizationEnabled: Boolean = true,
    val videoHdr10BitEnabled: Boolean = false,
    val selectedSlowMoProfile: HighSpeedVideoProfile? = null,
    val timeLapseInterval: TimeLapseInterval = TimeLapseInterval.AUTO,
    val recordingSession: RecordingSessionState = RecordingSessionState(),
    val canTakeVideoSnapshot: Boolean = false,
    val exposureIndex: Int = 0,
    val exposureRange: IntRange = 0..0,
    val focusState: CameraFocusState = CameraFocusState.IDLE,
    val isCapturing: Boolean = false,
    val lastCapturedUri: Uri? = null,
    val canSwitchCamera: Boolean = false,
    val error: CameraError? = null,
    val errorDetail: String? = null,
)
