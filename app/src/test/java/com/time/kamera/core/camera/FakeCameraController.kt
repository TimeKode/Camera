package com.time.kamera.core.camera

import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.controller.CameraController
import com.time.kamera.core.camera.controller.CameraFlashMode
import com.time.kamera.core.camera.controller.CameraUiState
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

    override fun setExposureIndex(index: Int) {
        val range = _uiState.value.exposureRange
        if (range.first >= range.last) return
        _uiState.update { it.copy(exposureIndex = index.coerceIn(range.first, range.last)) }
    }

    override fun clearError() {
        _uiState.update { it.copy(error = null, errorDetail = null) }
    }
}
