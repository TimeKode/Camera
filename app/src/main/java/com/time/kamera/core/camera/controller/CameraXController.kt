package com.time.kamera.core.camera.controller

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.time.kamera.core.camera.capabilities.CameraCapabilitiesInspector
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.awaitOnMain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CameraXController(
    context: Context,
) : CameraController {
    private val appContext = context.applicationContext
    private val inspector = CameraCapabilitiesInspector(appContext)

    private val _uiState = MutableStateFlow(CameraUiState())
    override val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _deviceCapabilities = MutableStateFlow<DeviceCameraCapabilities?>(null)
    override val deviceCapabilities: StateFlow<DeviceCameraCapabilities?> = _deviceCapabilities.asStateFlow()

    private var cameraProvider: ProcessCameraProvider? = null
    private var boundCamera: Camera? = null
    private var previewUseCase: Preview? = null
    private var imageCaptureUseCase: ImageCapture? = null
    private var videoCaptureUseCase: VideoCapture<Recorder>? = null

    private var currentLifecycleOwner: LifecycleOwner? = null
    private var currentSurfaceProvider: Preview.SurfaceProvider? = null

    private val zoomObserver =
        Observer<ZoomState> { state ->
            _uiState.update { current ->
                current.copy(
                    zoomRatio = state.zoomRatio,
                    minZoomRatio = state.minZoomRatio,
                    maxZoomRatio = state.maxZoomRatio,
                )
            }
        }

    private val torchObserver =
        Observer<Int> { torch ->
            _uiState.update { it.copy(torchEnabled = torch == TorchState.ON) }
        }

    private val cameraStateObserver =
        Observer<CameraState> { state ->
            val mappedError = state.error?.let { mapCameraStateError(it.code) }
            _uiState.update { current ->
                current.copy(
                    isPreviewActive = state.type == CameraState.Type.OPEN,
                    error = mappedError ?: if (state.type == CameraState.Type.OPEN) null else current.error,
                    errorDetail = state.error?.cause?.localizedMessage,
                )
            }
        }

    override suspend fun initialize(initialFacing: LensFacing) {
        if (cameraProvider != null && _deviceCapabilities.value != null) {
            return
        }
        try {
            val provider = ProcessCameraProvider.getInstance(appContext).awaitOnMain(appContext)
            cameraProvider = provider
            val capabilities = inspector.inspect(provider)
            _deviceCapabilities.value = capabilities

            val resolvedFacing =
                when {
                    initialFacing == LensFacing.FRONT && capabilities.defaultFront != null -> LensFacing.FRONT
                    capabilities.defaultBack != null -> LensFacing.BACK
                    capabilities.defaultFront != null -> LensFacing.FRONT
                    else -> initialFacing
                }
            val activeCaps =
                if (resolvedFacing == LensFacing.FRONT) {
                    capabilities.defaultFront
                } else {
                    capabilities.defaultBack
                }

            _uiState.update { current ->
                current.copy(
                    isInitialized = true,
                    facing = resolvedFacing,
                    activeCameraId = activeCaps?.cameraId,
                    activeCapabilities = activeCaps,
                    minZoomRatio = activeCaps?.minZoomRatio ?: 1.0f,
                    maxZoomRatio = activeCaps?.maxZoomRatio ?: 1.0f,
                    zoomRatio = 1.0f.coerceIn(activeCaps?.minZoomRatio ?: 1.0f, activeCaps?.maxZoomRatio ?: 1.0f),
                    exposureRange = activeCaps?.exposureRange ?: (0..0),
                    exposureIndex = 0,
                    canSwitchCamera = capabilities.hasBackAndFront,
                    error = if (activeCaps == null) CameraError.NO_CAMERA_AVAILABLE else null,
                )
            }

            val owner = currentLifecycleOwner
            val surfaceProvider = currentSurfaceProvider
            if (owner != null && surfaceProvider != null && activeCaps != null) {
                bindInternal(owner, surfaceProvider, resolvedFacing)
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isInitialized = true,
                    error = CameraError.UNKNOWN,
                    errorDetail = e.localizedMessage,
                )
            }
        }
    }

    override fun bindToLifecycle(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
    ) {
        currentLifecycleOwner = lifecycleOwner
        currentSurfaceProvider = surfaceProvider
        if (cameraProvider != null) {
            bindInternal(lifecycleOwner, surfaceProvider, _uiState.value.facing)
        }
    }

    override fun unbind() {
        detachObservers()
        runCatching { cameraProvider?.unbindAll() }
        boundCamera = null
        previewUseCase = null
        imageCaptureUseCase = null
        videoCaptureUseCase = null
        _uiState.update { it.copy(isBinding = false, isPreviewActive = false, torchEnabled = false) }
    }

    override fun setFacing(facing: LensFacing) {
        val caps = _deviceCapabilities.value
        val targetCaps =
            when (facing) {
                LensFacing.BACK -> caps?.defaultBack
                LensFacing.FRONT -> caps?.defaultFront
                LensFacing.EXTERNAL -> null
            } ?: return

        _uiState.update {
            it.copy(
                facing = facing,
                activeCameraId = targetCaps.cameraId,
                activeCapabilities = targetCaps,
                exposureRange = targetCaps.exposureRange,
                exposureIndex = 0,
                torchEnabled = false,
                focusState = CameraFocusState.IDLE,
                error = null,
            )
        }

        val owner = currentLifecycleOwner
        val surfaceProvider = currentSurfaceProvider
        if (owner != null && surfaceProvider != null && cameraProvider != null) {
            bindInternal(owner, surfaceProvider, facing)
        }
    }

    override fun switchCamera() {
        if (!_uiState.value.canSwitchCamera) return
        val next = if (_uiState.value.facing == LensFacing.BACK) LensFacing.FRONT else LensFacing.BACK
        setFacing(next)
    }

    override fun setZoomRatio(ratio: Float) {
        val state = _uiState.value
        val clamped = ratio.coerceIn(state.minZoomRatio, state.maxZoomRatio)
        boundCamera?.cameraControl?.setZoomRatio(clamped)
        _uiState.update { it.copy(zoomRatio = clamped) }
    }

    override fun setTorchEnabled(enabled: Boolean) {
        val hasTorch = _uiState.value.activeCapabilities?.hasTorch == true
        if (!hasTorch) return
        boundCamera?.cameraControl?.enableTorch(enabled)
        _uiState.update { it.copy(torchEnabled = enabled) }
    }

    override fun setFlashMode(mode: CameraFlashMode) {
        val hasFlash = _uiState.value.activeCapabilities?.hasFlash == true
        if (!hasFlash && mode != CameraFlashMode.OFF) return
        val cameraXFlash =
            when (mode) {
                CameraFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                CameraFlashMode.ON -> ImageCapture.FLASH_MODE_ON
                CameraFlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
            }
        imageCaptureUseCase?.flashMode = cameraXFlash
        _uiState.update { it.copy(flashMode = mode) }
    }

    override fun setExposureIndex(index: Int) {
        val range = _uiState.value.exposureRange
        if (range.first >= range.last) return
        val clamped = index.coerceIn(range.first, range.last)
        boundCamera?.cameraControl?.setExposureCompensationIndex(clamped)
        _uiState.update { it.copy(exposureIndex = clamped) }
    }

    override fun clearError() {
        _uiState.update { it.copy(error = null, errorDetail = null) }
    }

    private fun bindInternal(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        facing: LensFacing,
    ) {
        val provider = cameraProvider ?: return
        val selector =
            if (facing == LensFacing.FRONT) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

        _uiState.update { it.copy(isBinding = true, error = null, errorDetail = null) }
        detachObservers()

        val preview = Preview.Builder().build().also { it.surfaceProvider = surfaceProvider }
        val imageCapture =
            ImageCapture
                .Builder()
                .setFlashMode(
                    when (_uiState.value.flashMode) {
                        CameraFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                        CameraFlashMode.ON -> ImageCapture.FLASH_MODE_ON
                        CameraFlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
                    },
                )
                .build()
        val recorder = Recorder.Builder().build()
        val videoCapture = VideoCapture.withOutput(recorder)

        try {
            provider.unbindAll()
            val camera =
                try {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture, videoCapture)
                } catch (_: IllegalArgumentException) {
                    // Fallback if device cannot combine Preview + ImageCapture + VideoCapture simultaneously
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                }

            boundCamera = camera
            previewUseCase = preview
            imageCaptureUseCase = imageCapture
            videoCaptureUseCase = videoCapture

            attachObservers(camera)

            val caps =
                if (facing == LensFacing.FRONT) {
                    _deviceCapabilities.value?.defaultFront
                } else {
                    _deviceCapabilities.value?.defaultBack
                }
            val liveZoom = camera.cameraInfo.zoomState.value
            val expState = camera.cameraInfo.exposureState

            _uiState.update { current ->
                current.copy(
                    isBinding = false,
                    facing = facing,
                    activeCameraId = caps?.cameraId ?: current.activeCameraId,
                    activeCapabilities = caps ?: current.activeCapabilities,
                    zoomRatio = liveZoom?.zoomRatio ?: 1.0f,
                    minZoomRatio = liveZoom?.minZoomRatio ?: (caps?.minZoomRatio ?: 1.0f),
                    maxZoomRatio = liveZoom?.maxZoomRatio ?: (caps?.maxZoomRatio ?: 1.0f),
                    exposureRange = expState.exposureCompensationRange.lower..expState.exposureCompensationRange.upper,
                    exposureIndex = expState.exposureCompensationIndex,
                    torchEnabled = camera.cameraInfo.torchState.value == TorchState.ON,
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isBinding = false,
                    isPreviewActive = false,
                    error = CameraError.BIND_FAILED,
                    errorDetail = e.localizedMessage,
                )
            }
        }
    }

    private fun attachObservers(camera: Camera) {
        camera.cameraInfo.zoomState.observeForever(zoomObserver)
        camera.cameraInfo.torchState.observeForever(torchObserver)
        camera.cameraInfo.cameraState.observeForever(cameraStateObserver)
    }

    private fun detachObservers() {
        val camera = boundCamera ?: return
        camera.cameraInfo.zoomState.removeObserver(zoomObserver)
        camera.cameraInfo.torchState.removeObserver(torchObserver)
        camera.cameraInfo.cameraState.removeObserver(cameraStateObserver)
    }

    private fun mapCameraStateError(code: Int): CameraError =
        when (code) {
            CameraState.ERROR_CAMERA_IN_USE -> CameraError.CAMERA_IN_USE
            CameraState.ERROR_MAX_CAMERAS_IN_USE -> CameraError.MAX_CAMERAS_IN_USE
            CameraState.ERROR_CAMERA_DISABLED -> CameraError.CAMERA_DISABLED
            else -> CameraError.UNKNOWN
        }
}
