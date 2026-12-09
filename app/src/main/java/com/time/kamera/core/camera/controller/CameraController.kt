package com.time.kamera.core.camera.controller

import android.location.Location
import android.net.Uri
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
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

    fun setFacing(facing: LensFacing)

    fun switchCamera()

    fun setZoomRatio(ratio: Float)

    fun setTorchEnabled(enabled: Boolean)

    fun setFlashMode(mode: CameraFlashMode)

    fun setAspectRatio(aspectRatio: CameraAspectRatio)

    fun setExtensionMode(mode: PhotoExtensionMode)

    fun setUltraHdrEnabled(enabled: Boolean)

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

    fun clearError()
}
