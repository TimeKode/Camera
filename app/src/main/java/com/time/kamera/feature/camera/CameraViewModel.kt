package com.time.kamera.feature.camera

import android.app.Application
import androidx.camera.core.Preview
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.controller.CameraController
import com.time.kamera.core.camera.controller.CameraFlashMode
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.camera.controller.CameraXController
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class CameraViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val controller: CameraController = CameraXController(application)

    val uiState: StateFlow<CameraUiState> = controller.uiState
    val deviceCapabilities: StateFlow<DeviceCameraCapabilities?> = controller.deviceCapabilities

    fun initializeCamera() {
        val savedFacingName = savedStateHandle.get<String>(KEY_FACING)
        val initialFacing =
            savedFacingName
                ?.let { runCatching { LensFacing.valueOf(it) }.getOrNull() }
                ?: LensFacing.BACK
        viewModelScope.launch {
            controller.initialize(initialFacing = initialFacing)
        }
    }

    fun bindPreview(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
    ) {
        controller.bindToLifecycle(lifecycleOwner, surfaceProvider)
    }

    fun unbindPreview() {
        controller.unbind()
    }

    fun switchCamera() {
        controller.switchCamera()
        savedStateHandle[KEY_FACING] = controller.uiState.value.facing.name
    }

    fun setZoomRatio(ratio: Float) {
        controller.setZoomRatio(ratio)
    }

    fun toggleTorch() {
        controller.setTorchEnabled(!controller.uiState.value.torchEnabled)
    }

    fun setFlashMode(mode: CameraFlashMode) {
        controller.setFlashMode(mode)
    }

    fun clearError() {
        controller.clearError()
    }

    override fun onCleared() {
        controller.unbind()
        super.onCleared()
    }

    private companion object {
        const val KEY_FACING = "camera_facing"
    }
}
