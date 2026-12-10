package com.time.kamera.core.camera

import android.location.Location
import android.net.Uri
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.HighSpeedVideoProfile
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.VideoQualityLevel
import com.time.kamera.core.camera.controller.CameraController
import com.time.kamera.core.camera.controller.CameraFlashMode
import com.time.kamera.core.camera.controller.CameraFocusState
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.camera.controller.PhotoExtensionMode
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.RecordingStateMachine
import com.time.kamera.feature.video.logic.TimeLapseInterval
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeCameraController(
    private val fakeCapabilities: DeviceCameraCapabilities,
) : CameraController {
    private val _uiState = MutableStateFlow(CameraUiState())
    override val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _deviceCapabilities = MutableStateFlow<DeviceCameraCapabilities?>(null)
    override val deviceCapabilities: StateFlow<DeviceCameraCapabilities?> = _deviceCapabilities.asStateFlow()

    var bindCount: Int = 0
        private set

    var unbindCount: Int = 0
        private set

    override suspend fun initialize(initialFacing: LensFacing) {
        _deviceCapabilities.value = fakeCapabilities
        val active =
            if (initialFacing == LensFacing.FRONT) {
                fakeCapabilities.defaultFront ?: fakeCapabilities.defaultBack
            } else {
                fakeCapabilities.defaultBack ?: fakeCapabilities.defaultFront
            }
        _uiState.value =
            CameraUiState(
                isInitialized = true,
                facing = active?.facing ?: initialFacing,
                activeCameraId = active?.cameraId,
                activeCapabilities = active,
                zoomRatio = 1.0f.coerceIn(active?.minZoomRatio ?: 1.0f, active?.maxZoomRatio ?: 1.0f),
                minZoomRatio = active?.minZoomRatio ?: 1.0f,
                maxZoomRatio = active?.maxZoomRatio ?: 1.0f,
                exposureRange = active?.exposureRange ?: (0..0),
                canSwitchCamera = fakeCapabilities.hasBackAndFront,
            )
    }

    override fun bindToLifecycle(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
    ) {
        bindCount++
        _uiState.update { it.copy(isPreviewActive = true) }
    }

    override fun unbind() {
        unbindCount++
        _uiState.update { it.copy(isPreviewActive = false, torchEnabled = false) }
    }

    override fun setCaptureMode(mode: CameraCaptureMode) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        _uiState.update { it.copy(captureMode = mode) }
    }

    override fun setFacing(facing: LensFacing) {
        val target =
            when (facing) {
                LensFacing.BACK -> fakeCapabilities.defaultBack
                LensFacing.FRONT -> fakeCapabilities.defaultFront
                LensFacing.EXTERNAL -> null
            } ?: return
        _uiState.update {
            it.copy(
                facing = facing,
                activeCameraId = target.cameraId,
                activeCapabilities = target,
                minZoomRatio = target.minZoomRatio,
                maxZoomRatio = target.maxZoomRatio,
                zoomRatio = 1.0f.coerceIn(target.minZoomRatio, target.maxZoomRatio),
                exposureRange = target.exposureRange,
                exposureIndex = 0,
                torchEnabled = false,
            )
        }
    }

    override fun switchCamera() {
        if (!_uiState.value.canSwitchCamera) return
        val next = if (_uiState.value.facing == LensFacing.BACK) LensFacing.FRONT else LensFacing.BACK
        setFacing(next)
    }

    override fun setZoomRatio(ratio: Float) {
        val state = _uiState.value
        _uiState.update { it.copy(zoomRatio = ratio.coerceIn(state.minZoomRatio, state.maxZoomRatio)) }
    }

    override fun setTorchEnabled(enabled: Boolean) {
        if (_uiState.value.activeCapabilities?.hasTorch != true) return
        _uiState.update { it.copy(torchEnabled = enabled) }
    }

    override fun setFlashMode(mode: CameraFlashMode) {
        if (_uiState.value.activeCapabilities?.hasFlash != true && mode != CameraFlashMode.OFF) return
        _uiState.update { it.copy(flashMode = mode) }
    }

    override fun setAspectRatio(aspectRatio: CameraAspectRatio) {
        _uiState.update { it.copy(aspectRatio = aspectRatio) }
    }

    override fun setExtensionMode(mode: PhotoExtensionMode) {
        _uiState.update { it.copy(extensionMode = mode) }
    }

    override fun setUltraHdrEnabled(enabled: Boolean) {
        val supported = _uiState.value.activeCapabilities?.outputFormats?.supportsUltraHdrJpegR == true
        _uiState.update { it.copy(ultraHdrEnabled = enabled && supported) }
    }

    override fun setVideoQuality(quality: VideoQualityLevel) {
        _uiState.update { it.copy(videoQuality = quality) }
    }

    override fun setVideoFps(fps: Int) {
        _uiState.update { it.copy(videoFps = fps) }
    }

    override fun setVideoStabilizationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(videoStabilizationEnabled = enabled) }
    }

    override fun setVideoHdr10BitEnabled(enabled: Boolean) {
        _uiState.update { it.copy(videoHdr10BitEnabled = enabled) }
    }

    override fun setSlowMoProfile(profile: HighSpeedVideoProfile) {
        _uiState.update { it.copy(selectedSlowMoProfile = profile) }
    }

    override fun setTimeLapseInterval(interval: TimeLapseInterval) {
        _uiState.update { it.copy(timeLapseInterval = interval) }
    }

    override fun setExposureIndex(index: Int) {
        val range = _uiState.value.exposureRange
        if (range.first >= range.last) return
        _uiState.update { it.copy(exposureIndex = index.coerceIn(range.first, range.last)) }
    }

    override fun setTargetRotation(surfaceRotation: Int) = Unit

    override fun focusAndMeter(
        meteringPointFactory: MeteringPointFactory,
        x: Float,
        y: Float,
        lockAeAf: Boolean,
        onComplete: (Boolean) -> Unit,
    ) {
        _uiState.update {
            it.copy(focusState = if (lockAeAf) CameraFocusState.LOCKED else CameraFocusState.IDLE)
        }
        onComplete(true)
    }

    override fun cancelFocusAndMetering() {
        _uiState.update { it.copy(focusState = CameraFocusState.IDLE) }
    }

    override fun takePhoto(
        mirrorFrontCamera: Boolean,
        location: Location?,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) = Unit

    override fun startRecording(
        recordAudio: Boolean,
        mirrorFrontCamera: Boolean,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        _uiState.update { it.copy(recordingSession = RecordingStateMachine.onStart(it.recordingSession)) }
    }

    override fun pauseRecording() {
        _uiState.update { it.copy(recordingSession = RecordingStateMachine.onPause(it.recordingSession)) }
    }

    override fun resumeRecording() {
        _uiState.update { it.copy(recordingSession = RecordingStateMachine.onResume(it.recordingSession)) }
    }

    override fun stopRecording() {
        _uiState.update { it.copy(recordingSession = RecordingStateMachine.onFinalized(it.recordingSession)) }
    }

    override fun toggleRecordingMute() {
        _uiState.update { it.copy(recordingSession = RecordingStateMachine.onToggleMute(it.recordingSession)) }
    }

    override fun clearError() {
        _uiState.update { it.copy(error = null, errorDetail = null) }
    }
}
