package com.time.kamera.core.camera.controller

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
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.TimeLapseInterval
import kotlinx.coroutines.flow.StateFlow

interface CameraController {
    val uiState: StateFlow<CameraUiState>
    val deviceCapabilities: StateFlow<DeviceCameraCapabilities?>

    suspend fun initialize(initialFacing: LensFacing = LensFacing.BACK)

    fun bindToLifecycle(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
    )

    fun unbind()

    fun setCaptureMode(mode: CameraCaptureMode)

    fun setFacing(facing: LensFacing)

    fun switchCamera()

    fun setZoomRatio(ratio: Float)

    fun setTorchEnabled(enabled: Boolean)

    fun setFlashMode(mode: CameraFlashMode)

    fun setAspectRatio(aspectRatio: CameraAspectRatio)

    fun setExtensionMode(mode: PhotoExtensionMode)

    fun setUltraHdrEnabled(enabled: Boolean)

    fun setVideoQuality(quality: VideoQualityLevel)

    fun setVideoFps(fps: Int)

    fun setVideoStabilizationEnabled(enabled: Boolean)

    fun setVideoHdr10BitEnabled(enabled: Boolean)

    fun setSlowMoProfile(profile: HighSpeedVideoProfile)

    fun setTimeLapseInterval(interval: TimeLapseInterval)

    fun setExposureIndex(index: Int)

    fun setTargetRotation(surfaceRotation: Int)

    fun focusAndMeter(
        meteringPointFactory: MeteringPointFactory,
        x: Float,
        y: Float,
        lockAeAf: Boolean,
        onComplete: (Boolean) -> Unit = {},
    )

    fun cancelFocusAndMetering()

    fun takePhoto(
        mirrorFrontCamera: Boolean,
        location: Location? = null,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    )

    fun startRecording(
        recordAudio: Boolean,
        mirrorFrontCamera: Boolean,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    )

    fun pauseRecording()

    fun resumeRecording()

    fun stopRecording()

    fun toggleRecordingMute()

    fun clearError()
}
