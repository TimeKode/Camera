package com.time.kamera.core.camera.controller

import android.content.Context
import android.location.Location
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.Surface
import androidx.annotation.RequiresApi
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.CameraCapabilitiesInspector
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.awaitOnMain
import com.time.kamera.core.camera.media.PhotoMediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class CameraXController(
    context: Context,
) : CameraController {
    private val appContext = context.applicationContext
    private val inspector = CameraCapabilitiesInspector(appContext)
    private val captureExecutor = Executors.newSingleThreadExecutor()

    private val _uiState = MutableStateFlow(CameraUiState())
    override val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _deviceCapabilities = MutableStateFlow<DeviceCameraCapabilities?>(null)
    override val deviceCapabilities: StateFlow<DeviceCameraCapabilities?> = _deviceCapabilities.asStateFlow()

    private var cameraProvider: ProcessCameraProvider? = null
    private var extensionsManager: ExtensionsManager? = null
    private var boundCamera: Camera? = null
    private var previewUseCase: Preview? = null
    private var imageCaptureUseCase: ImageCapture? = null
    private var videoCaptureUseCase: VideoCapture<Recorder>? = null

    private var currentLifecycleOwner: LifecycleOwner? = null
    private var currentSurfaceProvider: Preview.SurfaceProvider? = null
    private var currentTargetRotation: Int = Surface.ROTATION_0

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
            extensionsManager =
                runCatching {
                    ExtensionsManager.getInstanceAsync(appContext, provider).awaitOnMain(appContext)
                }.getOrNull()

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

            val nightSec = estimateNightLatencySeconds(resolvedFacing)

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
                    nightLatencyEstimateSec = nightSec,
                    ultraHdrEnabled =
                        current.ultraHdrEnabled && activeCaps?.outputFormats?.supportsUltraHdrJpegR == true,
                    canSwitchCamera = capabilities.hasBackAndFront,
                    error = if (activeCaps == null) CameraError.NO_CAMERA_AVAILABLE else null,
                )
            }

            rebindIfAttached()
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
        rebindIfAttached()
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

        val nextExt = sanitizeExtensionMode(_uiState.value.extensionMode, targetCaps)
        val nightSec = estimateNightLatencySeconds(facing)

        _uiState.update {
            it.copy(
                facing = facing,
                activeCameraId = targetCaps.cameraId,
                activeCapabilities = targetCaps,
                extensionMode = nextExt,
                nightLatencyEstimateSec = nightSec,
                ultraHdrEnabled = it.ultraHdrEnabled && targetCaps.outputFormats.supportsUltraHdrJpegR,
                exposureRange = targetCaps.exposureRange,
                exposureIndex = 0,
                torchEnabled = false,
                focusState = CameraFocusState.IDLE,
                error = null,
            )
        }
        rebindIfAttached()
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
        imageCaptureUseCase?.flashMode = mapFlashMode(mode)
        _uiState.update { it.copy(flashMode = mode) }
    }

    override fun setAspectRatio(aspectRatio: CameraAspectRatio) {
        if (_uiState.value.aspectRatio == aspectRatio) return
        val supported = _uiState.value.activeCapabilities?.supportedAspectRatios.orEmpty()
        if (supported.isNotEmpty() && aspectRatio !in supported) return
        _uiState.update { it.copy(aspectRatio = aspectRatio) }
        rebindIfAttached()
    }

    override fun setExtensionMode(mode: PhotoExtensionMode) {
        val caps = _uiState.value.activeCapabilities ?: return
        val sanitized = sanitizeExtensionMode(mode, caps)
        if (_uiState.value.extensionMode == sanitized) return
        _uiState.update { it.copy(extensionMode = sanitized) }
        rebindIfAttached()
    }

    override fun setUltraHdrEnabled(enabled: Boolean) {
        val supported = _uiState.value.activeCapabilities?.outputFormats?.supportsUltraHdrJpegR == true
        val effective = enabled && supported
        if (_uiState.value.ultraHdrEnabled == effective) return
        _uiState.update { it.copy(ultraHdrEnabled = effective) }
        rebindIfAttached()
    }

    override fun setExposureIndex(index: Int) {
        val range = _uiState.value.exposureRange
        if (range.first >= range.last) return
        val clamped = index.coerceIn(range.first, range.last)
        boundCamera?.cameraControl?.setExposureCompensationIndex(clamped)
        _uiState.update { it.copy(exposureIndex = clamped) }
    }

    override fun setTargetRotation(surfaceRotation: Int) {
        currentTargetRotation = surfaceRotation
        imageCaptureUseCase?.targetRotation = surfaceRotation
    }

    override fun focusAndMeter(
        meteringPointFactory: MeteringPointFactory,
        x: Float,
        y: Float,
        lockAeAf: Boolean,
        onComplete: (Boolean) -> Unit,
    ) {
        val camera = boundCamera ?: return
        val caps = _uiState.value.activeCapabilities
        if (caps != null && !caps.supportsTapToFocus) {
            onComplete(false)
            return
        }
        val point = meteringPointFactory.createPoint(x, y)
        val flags =
            when {
                caps == null || (caps.maxAfRegions > 0 && caps.maxAeRegions > 0) -> {
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                }

                caps.maxAfRegions > 0 -> FocusMeteringAction.FLAG_AF

                else -> FocusMeteringAction.FLAG_AE
            }
        val builder = FocusMeteringAction.Builder(point, flags)
        if (lockAeAf) {
            builder.disableAutoCancel()
        } else {
            builder.setAutoCancelDuration(4, TimeUnit.SECONDS)
        }
        _uiState.update {
            it.copy(focusState = if (lockAeAf) CameraFocusState.LOCKED else CameraFocusState.FOCUSING)
        }
        val future = camera.cameraControl.startFocusAndMetering(builder.build())
        future.addListener(
            {
                val succeeded = runCatching { future.get().isFocusSuccessful }.getOrDefault(false)
                _uiState.update {
                    it.copy(
                        focusState =
                            when {
                                lockAeAf -> CameraFocusState.LOCKED
                                succeeded -> CameraFocusState.IDLE
                                else -> CameraFocusState.FAILED
                            },
                    )
                }
                onComplete(succeeded)
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    override fun cancelFocusAndMetering() {
        boundCamera?.cameraControl?.cancelFocusAndMetering()
        _uiState.update { it.copy(focusState = CameraFocusState.IDLE) }
    }

    override fun takePhoto(
        mirrorFrontCamera: Boolean,
        location: Location?,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        val imageCapture = imageCaptureUseCase
        if (imageCapture == null) {
            onError("Camera is not ready")
            return
        }
        val state = _uiState.value
        val shouldMirror = state.facing == LensFacing.FRONT && mirrorFrontCamera
        imageCapture.targetRotation = currentTargetRotation
        _uiState.update { it.copy(isCapturing = true) }

        if (state.aspectRatio == CameraAspectRatio.RATIO_1_1) {
            val tempFile = File(appContext.cacheDir, "capture_sq_${System.currentTimeMillis()}.jpg")
            val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
            imageCapture.takePicture(
                outputOptions,
                captureExecutor,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        val cropResult =
                            runCatching {
                                PhotoMediaStore.saveSquareCroppedFromFile(
                                    context = appContext,
                                    sourceFile = tempFile,
                                    mirrorHorizontal = shouldMirror,
                                    location = location,
                                )
                            }
                        cropResult.onSuccess { uri ->
                            ContextCompat.getMainExecutor(appContext).execute {
                                _uiState.update { it.copy(isCapturing = false, lastCapturedUri = uri) }
                                onSaved(uri)
                            }
                        }
                        cropResult.onFailure { err ->
                            tempFile.delete()
                            ContextCompat.getMainExecutor(appContext).execute {
                                _uiState.update {
                                    it.copy(
                                        isCapturing = false,
                                        error = CameraError.CAPTURE_FAILED,
                                        errorDetail = err.localizedMessage,
                                    )
                                }
                                onError(err.localizedMessage ?: "Failed to crop photo")
                            }
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        tempFile.delete()
                        ContextCompat.getMainExecutor(appContext).execute {
                            _uiState.update {
                                it.copy(
                                    isCapturing = false,
                                    error = CameraError.CAPTURE_FAILED,
                                    errorDetail = exception.localizedMessage,
                                )
                            }
                            onError(exception.localizedMessage ?: "Capture failed")
                        }
                    }
                },
            )
            return
        }

        val contentValues = PhotoMediaStore.createPhotoContentValues()
        val metadata =
            ImageCapture.Metadata().apply {
                isReversedHorizontal = shouldMirror
                if (location != null) {
                    this.location = location
                }
            }
        val outputOptions =
            ImageCapture.OutputFileOptions
                .Builder(
                    appContext.contentResolver,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues,
                )
                .setMetadata(metadata)
                .build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(appContext),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val savedUri = outputFileResults.savedUri
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            lastCapturedUri = savedUri ?: it.lastCapturedUri,
                        )
                    }
                    if (savedUri != null) {
                        onSaved(savedUri)
                    } else {
                        onError("Saved URI was null")
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            error = CameraError.CAPTURE_FAILED,
                            errorDetail = exception.localizedMessage,
                        )
                    }
                    onError(exception.localizedMessage ?: "Capture failed")
                }
            },
        )
    }

    override fun clearError() {
        _uiState.update { it.copy(error = null, errorDetail = null) }
    }

    private fun rebindIfAttached() {
        val owner = currentLifecycleOwner ?: return
        val surfaceProvider = currentSurfaceProvider ?: return
        if (cameraProvider != null) {
            bindInternal(owner, surfaceProvider, _uiState.value.facing)
        }
    }

    private fun bindInternal(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        facing: LensFacing,
    ) {
        val provider = cameraProvider ?: return
        val state = _uiState.value
        val baseSelector =
            if (facing == LensFacing.FRONT) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
        val selector = resolveCameraSelector(baseSelector, state.extensionMode)

        _uiState.update { it.copy(isBinding = true, error = null, errorDetail = null) }
        detachObservers()

        val aspectStrategy =
            when (state.aspectRatio) {
                CameraAspectRatio.RATIO_16_9 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY

                CameraAspectRatio.RATIO_4_3, CameraAspectRatio.RATIO_1_1 -> {
                    AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                }
            }
        val resolutionSelector =
            ResolutionSelector
                .Builder()
                .setAspectRatioStrategy(aspectStrategy)
                .build()

        val preview =
            Preview
                .Builder()
                .setResolutionSelector(resolutionSelector)
                .build()
                .also { it.surfaceProvider = surfaceProvider }

        val imageBuilder =
            ImageCapture
                .Builder()
                .setResolutionSelector(resolutionSelector)
                .setFlashMode(mapFlashMode(state.flashMode))
                .setTargetRotation(currentTargetRotation)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)

        val caps =
            if (facing == LensFacing.FRONT) {
                _deviceCapabilities.value?.defaultFront
            } else {
                _deviceCapabilities.value?.defaultBack
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            state.ultraHdrEnabled &&
            state.extensionMode == PhotoExtensionMode.NONE &&
            caps?.outputFormats?.supportsUltraHdrJpegR == true
        ) {
            configureUltraHdrApi34(imageBuilder)
        }

        val imageCapture = imageBuilder.build()
        val recorder = Recorder.Builder().build()
        val videoCapture = VideoCapture.withOutput(recorder)

        try {
            provider.unbindAll()
            val camera =
                if (state.extensionMode != PhotoExtensionMode.NONE) {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                } else {
                    try {
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture, videoCapture)
                    } catch (_: IllegalArgumentException) {
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    }
                }

            boundCamera = camera
            previewUseCase = preview
            imageCaptureUseCase = imageCapture
            videoCaptureUseCase = if (state.extensionMode == PhotoExtensionMode.NONE) videoCapture else null

            attachObservers(camera)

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

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun configureUltraHdrApi34(builder: ImageCapture.Builder) {
        builder.setOutputFormat(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR)
    }

    private fun resolveCameraSelector(
        baseSelector: CameraSelector,
        mode: PhotoExtensionMode,
    ): CameraSelector {
        val manager = extensionsManager ?: return baseSelector
        val extCode =
            when (mode) {
                PhotoExtensionMode.NONE -> return baseSelector
                PhotoExtensionMode.HDR -> ExtensionMode.HDR
                PhotoExtensionMode.NIGHT -> ExtensionMode.NIGHT
            }
        return runCatching {
            if (manager.isExtensionAvailable(baseSelector, extCode)) {
                manager.getExtensionEnabledCameraSelector(baseSelector, extCode)
            } else {
                baseSelector
            }
        }.getOrDefault(baseSelector)
    }

    private fun sanitizeExtensionMode(
        mode: PhotoExtensionMode,
        caps: com.time.kamera.core.camera.capabilities.CameraLensCapabilities,
    ): PhotoExtensionMode =
        when (mode) {
            PhotoExtensionMode.HDR -> if (caps.extensions.hdr) PhotoExtensionMode.HDR else PhotoExtensionMode.NONE
            PhotoExtensionMode.NIGHT -> if (caps.extensions.night) PhotoExtensionMode.NIGHT else PhotoExtensionMode.NONE
            PhotoExtensionMode.NONE -> PhotoExtensionMode.NONE
        }

    private fun estimateNightLatencySeconds(facing: LensFacing): Int? {
        val manager = extensionsManager ?: return null
        val selector =
            when (facing) {
                LensFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                LensFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                LensFacing.EXTERNAL -> return null
            }
        return runCatching {
            if (!manager.isExtensionAvailable(selector, ExtensionMode.NIGHT)) {
                return@runCatching null
            }
            val range =
                manager.getEstimatedCaptureLatencyRange(selector, ExtensionMode.NIGHT)
                    ?: return@runCatching null
            val midMs = (range.lower + range.upper) / 2.0
            (midMs / 1000.0).roundToInt().coerceAtLeast(1)
        }.getOrNull()
    }

    private fun mapFlashMode(mode: CameraFlashMode): Int =
        when (mode) {
            CameraFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            CameraFlashMode.ON -> ImageCapture.FLASH_MODE_ON
            CameraFlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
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
