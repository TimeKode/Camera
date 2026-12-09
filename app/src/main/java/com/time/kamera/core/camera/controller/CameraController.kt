package com.time.kamera.core.camera.controller

import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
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

    fun setExposureIndex(index: Int)

    fun clearError()
}
