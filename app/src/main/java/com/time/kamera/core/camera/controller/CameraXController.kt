package com.time.kamera.core.camera.controller

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Range
import android.view.Surface
import androidx.annotation.RequiresApi
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.MirrorMode
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.CameraCapabilitiesInspector
import com.time.kamera.core.camera.capabilities.CameraLensCapabilities
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.HighSpeedVideoProfile
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.capabilities.VideoQualityLevel
import com.time.kamera.core.camera.capabilities.awaitOnMain
import com.time.kamera.core.camera.media.PhotoMediaStore
import com.time.kamera.feature.video.encoder.TimeLapseVideoEncoder
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.RecordingPhase
import com.time.kamera.feature.video.logic.RecordingStateMachine
import com.time.kamera.feature.video.logic.RecordingTimerFormatter
import com.time.kamera.feature.video.logic.TimeLapseInterval
import com.time.kamera.feature.video.logic.VideoConfigMapper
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
    private val analysisExecutor = Executors.newSingleThreadExecutor()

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
    private var imageAnalysisUseCase: ImageAnalysis? = null

    private var activeRecording: Recording? = null
    private var timeLapseEncoder: TimeLapseVideoEncoder? = null
    private var timeLapseStartMs: Long = 0L
    private var timeLapseLastFrameMs: Long = 0L
    private var timeLapseMirrorFront: Boolean = false
    private var timeLapseOnSaved: ((Uri) -> Unit)? = null
    private var timeLapseOnError: ((String) -> Unit)? = null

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
            val videoSummary = VideoConfigMapper.buildSummary(activeCaps)

            _uiState.update { current ->
                val resolvedMode =
                    if (current.captureMode in videoSummary.availableModes) {
                        current.captureMode
                    } else {
                        CameraCaptureMode.PHOTO
                    }
                current.copy(
                    isInitialized = true,
                    captureMode = resolvedMode,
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
                    videoQuality =
                        VideoConfigMapper.resolveQuality(current.videoQuality, videoSummary.supportedQualities),
                    videoFps = VideoConfigMapper.resolveFps(current.videoFps, videoSummary.supportedFpsOptions),
                    videoStabilizationEnabled =
                        current.videoStabilizationEnabled && videoSummary.supportsStabilization,
                    videoHdr10BitEnabled = current.videoHdr10BitEnabled && videoSummary.supportsHdr10Bit,
                    selectedSlowMoProfile = videoSummary.slowMotionProfiles.firstOrNull(),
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
        stopActiveRecordingInternal(abortTimeLapse = false)
        detachObservers()
        runCatching { cameraProvider?.unbindAll() }
        boundCamera = null
        previewUseCase = null
        imageCaptureUseCase = null
        videoCaptureUseCase = null
        imageAnalysisUseCase = null
        _uiState.update {
            it.copy(
                isBinding = false,
                isPreviewActive = false,
                torchEnabled = false,
                canTakeVideoSnapshot = false,
            )
        }
    }

    override fun setCaptureMode(mode: CameraCaptureMode) {
        val state = _uiState.value
        if (!state.recordingSession.canSwitchMode) return
        val summary = VideoConfigMapper.buildSummary(state.activeCapabilities)
        val resolved = if (mode in summary.availableModes) mode else CameraCaptureMode.PHOTO
        if (state.captureMode == resolved) return
        _uiState.update {
            it.copy(
                captureMode = resolved,
                torchEnabled = false,
                error = null,
            )
        }
        rebindIfAttached()
    }

    override fun setFacing(facing: LensFacing) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        val caps = _deviceCapabilities.value
        val targetCaps =
            when (facing) {
                LensFacing.BACK -> caps?.defaultBack
                LensFacing.FRONT -> caps?.defaultFront
                LensFacing.EXTERNAL -> null
            } ?: return

        val nextExt = sanitizeExtensionMode(_uiState.value.extensionMode, targetCaps)
        val nightSec = estimateNightLatencySeconds(facing)
        val videoSummary = VideoConfigMapper.buildSummary(targetCaps)

        _uiState.update { current ->
            val resolvedMode =
                if (current.captureMode in videoSummary.availableModes) {
                    current.captureMode
                } else {
                    CameraCaptureMode.PHOTO
                }
            current.copy(
                facing = facing,
                captureMode = resolvedMode,
                activeCameraId = targetCaps.cameraId,
                activeCapabilities = targetCaps,
                extensionMode = nextExt,
                nightLatencyEstimateSec = nightSec,
                ultraHdrEnabled = current.ultraHdrEnabled && targetCaps.outputFormats.supportsUltraHdrJpegR,
                videoQuality =
                    VideoConfigMapper.resolveQuality(current.videoQuality, videoSummary.supportedQualities),
                videoFps = VideoConfigMapper.resolveFps(current.videoFps, videoSummary.supportedFpsOptions),
                videoStabilizationEnabled =
                    current.videoStabilizationEnabled && videoSummary.supportsStabilization,
                videoHdr10BitEnabled = current.videoHdr10BitEnabled && videoSummary.supportsHdr10Bit,
                selectedSlowMoProfile = videoSummary.slowMotionProfiles.firstOrNull(),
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
        if (!_uiState.value.canSwitchCamera || !_uiState.value.recordingSession.canSwitchMode) return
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
        if (_uiState.value.captureMode == CameraCaptureMode.PHOTO) {
            rebindIfAttached()
        }
    }

    override fun setVideoQuality(quality: VideoQualityLevel) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        val summary = VideoConfigMapper.buildSummary(_uiState.value.activeCapabilities)
        val resolved = VideoConfigMapper.resolveQuality(quality, summary.supportedQualities)
        if (_uiState.value.videoQuality == resolved) return
        _uiState.update { it.copy(videoQuality = resolved) }
        if (_uiState.value.captureMode == CameraCaptureMode.VIDEO) {
            rebindIfAttached()
        }
    }

    override fun setVideoFps(fps: Int) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        val summary = VideoConfigMapper.buildSummary(_uiState.value.activeCapabilities)
        val resolved = VideoConfigMapper.resolveFps(fps, summary.supportedFpsOptions)
        if (_uiState.value.videoFps == resolved) return
        _uiState.update { it.copy(videoFps = resolved) }
        if (_uiState.value.captureMode == CameraCaptureMode.VIDEO) {
            rebindIfAttached()
        }
    }

    override fun setVideoStabilizationEnabled(enabled: Boolean) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        val supported = _uiState.value.activeCapabilities?.video?.supportsVideoStabilization == true
        val effective = enabled && supported
        if (_uiState.value.videoStabilizationEnabled == effective) return
        _uiState.update { it.copy(videoStabilizationEnabled = effective) }
        if (_uiState.value.captureMode != CameraCaptureMode.PHOTO) {
            rebindIfAttached()
        }
    }

    override fun setVideoHdr10BitEnabled(enabled: Boolean) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        val supported = _uiState.value.activeCapabilities?.video?.supportsHdr10Bit == true
        val effective = enabled && supported
        if (_uiState.value.videoHdr10BitEnabled == effective) return
        _uiState.update { it.copy(videoHdr10BitEnabled = effective) }
        if (_uiState.value.captureMode == CameraCaptureMode.VIDEO) {
            rebindIfAttached()
        }
    }

    override fun setSlowMoProfile(profile: HighSpeedVideoProfile) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        if (_uiState.value.selectedSlowMoProfile == profile) return
        _uiState.update { it.copy(selectedSlowMoProfile = profile) }
        if (_uiState.value.captureMode == CameraCaptureMode.SLO_MO) {
            rebindIfAttached()
        }
    }

    override fun setTimeLapseInterval(interval: TimeLapseInterval) {
        if (!_uiState.value.recordingSession.canSwitchMode) return
        _uiState.update { it.copy(timeLapseInterval = interval) }
    }

    override fun setExposureIndex(index: Int) {
        val range = _uiState.value.exposureRange
        if (range.first >= range.last) return
        val clamped = index.coerceIn(range.first, range.last)
        boundCamera?.cameraControl?.setExposureCompensationIndex(clamped)
        _uiState.update { it.copy(exposureIndex = clamped) }
    }

    override fun setTargetRotation(surfaceRotation: Int) {
        if (_uiState.value.recordingSession.isActive) return
        currentTargetRotation = surfaceRotation
        imageCaptureUseCase?.targetRotation = surfaceRotation
        videoCaptureUseCase?.targetRotation = surfaceRotation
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

        val shouldCropSquare =
            state.captureMode == CameraCaptureMode.PHOTO && state.aspectRatio == CameraAspectRatio.RATIO_1_1
        if (shouldCropSquare) {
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

    override fun startRecording(
        recordAudio: Boolean,
        mirrorFrontCamera: Boolean,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        val state = _uiState.value
        if (state.recordingSession.phase != RecordingPhase.IDLE) return

        if (state.captureMode == CameraCaptureMode.TIME_LAPSE) {
            startTimeLapseRecording(mirrorFrontCamera, onSaved, onError)
            return
        }

        val videoCapture = videoCaptureUseCase
        if (videoCapture == null) {
            onError("Video capture is not ready")
            return
        }

        videoCapture.targetRotation = currentTargetRotation
        val prefix = if (state.captureMode == CameraCaptureMode.SLO_MO) "SLOMO" else "VID"
        val contentValues = PhotoMediaStore.createVideoContentValues(prefix = prefix)
        val outputOptions =
            MediaStoreOutputOptions
                .Builder(appContext.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                .setContentValues(contentValues)
                .build()

        val basePending = videoCapture.output.prepareRecording(appContext, outputOptions)
        val enableAudio: Boolean
        val pendingRecording =
            if (recordAudio &&
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                enableAudio = true
                basePending.withAudioEnabled()
            } else {
                enableAudio = false
                basePending
            }

        _uiState.update {
            it.copy(
                recordingSession = RecordingStateMachine.onStart(it.recordingSession),
                error = null,
                errorDetail = null,
            )
        }

        activeRecording =
            pendingRecording.start(ContextCompat.getMainExecutor(appContext)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> {
                        if (_uiState.value.recordingSession.isAudioMuted && enableAudio) {
                            activeRecording?.mute(true)
                        }
                    }

                    is VideoRecordEvent.Pause -> {
                        _uiState.update {
                            it.copy(recordingSession = RecordingStateMachine.onPause(it.recordingSession))
                        }
                    }

                    is VideoRecordEvent.Resume -> {
                        _uiState.update {
                            it.copy(recordingSession = RecordingStateMachine.onResume(it.recordingSession))
                        }
                    }

                    is VideoRecordEvent.Status -> {
                        val elapsedMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                        _uiState.update {
                            it.copy(
                                recordingSession =
                                    RecordingStateMachine.onProgress(it.recordingSession, elapsedMs),
                            )
                        }
                    }

                    is VideoRecordEvent.Finalize -> {
                        activeRecording = null
                        val savedUri = event.outputResults.outputUri
                        if (!event.hasError() && savedUri != Uri.EMPTY) {
                            _uiState.update {
                                it.copy(
                                    recordingSession = RecordingStateMachine.onFinalized(it.recordingSession),
                                    lastCapturedUri = savedUri,
                                )
                            }
                            onSaved(savedUri)
                        } else {
                            val detail = event.cause?.localizedMessage ?: "Recording error (${event.error})"
                            _uiState.update {
                                it.copy(
                                    recordingSession = RecordingStateMachine.onFinalized(it.recordingSession),
                                    error = CameraError.RECORDING_FAILED,
                                    errorDetail = detail,
                                )
                            }
                            onError(detail)
                        }
                    }
                }
            }
    }

    override fun pauseRecording() {
        if (_uiState.value.captureMode == CameraCaptureMode.TIME_LAPSE) return
        activeRecording?.pause()
    }

    override fun resumeRecording() {
        if (_uiState.value.captureMode == CameraCaptureMode.TIME_LAPSE) return
        activeRecording?.resume()
    }

    override fun stopRecording() {
        if (_uiState.value.captureMode == CameraCaptureMode.TIME_LAPSE) {
            stopTimeLapseRecording(abort = false)
            return
        }
        _uiState.update {
            it.copy(recordingSession = RecordingStateMachine.onStopRequested(it.recordingSession))
        }
        activeRecording?.stop()
    }

    override fun toggleRecordingMute() {
        val updated = RecordingStateMachine.onToggleMute(_uiState.value.recordingSession)
        _uiState.update { it.copy(recordingSession = updated) }
        activeRecording?.mute(updated.isAudioMuted)
    }

    override fun clearError() {
        _uiState.update { it.copy(error = null, errorDetail = null) }
    }

    private fun startTimeLapseRecording(
        mirrorFrontCamera: Boolean,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        val analysis = imageAnalysisUseCase
        if (analysis == null) {
            onError("Time-lapse analyzer is not ready")
            return
        }
        val encoder = TimeLapseVideoEncoder(appContext)
        val started = runCatching { encoder.start() }
        started.onFailure { err ->
            _uiState.update {
                it.copy(
                    error = CameraError.RECORDING_FAILED,
                    errorDetail = err.localizedMessage,
                )
            }
            onError(err.localizedMessage ?: "Failed to start time-lapse encoder")
            return
        }

        timeLapseEncoder = encoder
        timeLapseStartMs = System.currentTimeMillis()
        timeLapseLastFrameMs = 0L
        timeLapseMirrorFront = _uiState.value.facing == LensFacing.FRONT && mirrorFrontCamera
        timeLapseOnSaved = onSaved
        timeLapseOnError = onError

        _uiState.update {
            it.copy(
                recordingSession = RecordingStateMachine.onStart(it.recordingSession),
                error = null,
                errorDetail = null,
            )
        }

        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
            try {
                val now = System.currentTimeMillis()
                val elapsed = now - timeLapseStartMs
                val intervalMs =
                    RecordingTimerFormatter.computeEffectiveTimeLapseIntervalMs(
                        interval = _uiState.value.timeLapseInterval,
                        elapsedMs = elapsed,
                    )
                if (timeLapseLastFrameMs == 0L || now - timeLapseLastFrameMs >= intervalMs) {
                    timeLapseLastFrameMs = now
                    val bitmap = imageProxy.toBitmap()
                    try {
                        val frames =
                            timeLapseEncoder?.appendFrame(
                                sourceBitmap = bitmap,
                                rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                                mirrorHorizontal = timeLapseMirrorFront,
                            ) ?: 0
                        _uiState.update {
                            it.copy(
                                recordingSession =
                                    RecordingStateMachine.onProgress(
                                        state = it.recordingSession,
                                        elapsedMs = elapsed,
                                        timeLapseFrames = frames,
                                    ),
                            )
                        }
                    } finally {
                        bitmap.recycle()
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            recordingSession =
                                RecordingStateMachine.onProgress(it.recordingSession, elapsed),
                        )
                    }
                }
            } finally {
                imageProxy.close()
            }
        }
    }

    private fun stopTimeLapseRecording(abort: Boolean) {
        val encoder = timeLapseEncoder ?: return
        timeLapseEncoder = null
        imageAnalysisUseCase?.clearAnalyzer()
        val savedCb = timeLapseOnSaved
        val errorCb = timeLapseOnError
        timeLapseOnSaved = null
        timeLapseOnError = null

        _uiState.update {
            it.copy(recordingSession = RecordingStateMachine.onStopRequested(it.recordingSession))
        }

        analysisExecutor.execute {
            if (abort) {
                encoder.abort()
                ContextCompat.getMainExecutor(appContext).execute {
                    _uiState.update {
                        it.copy(recordingSession = RecordingStateMachine.onFinalized(it.recordingSession))
                    }
                }
            } else {
                val uri = encoder.stopAndSave()
                ContextCompat.getMainExecutor(appContext).execute {
                    if (uri != null) {
                        _uiState.update {
                            it.copy(
                                recordingSession = RecordingStateMachine.onFinalized(it.recordingSession),
                                lastCapturedUri = uri,
                            )
                        }
                        savedCb?.invoke(uri)
                    } else {
                        _uiState.update {
                            it.copy(
                                recordingSession = RecordingStateMachine.onFinalized(it.recordingSession),
                                error = CameraError.RECORDING_FAILED,
                            )
                        }
                        errorCb?.invoke("Time-lapse failed to save")
                    }
                }
            }
        }
    }

    private fun stopActiveRecordingInternal(abortTimeLapse: Boolean) {
        if (activeRecording != null) {
            runCatching { activeRecording?.stop() }
            activeRecording = null
        }
        if (timeLapseEncoder != null) {
            stopTimeLapseRecording(abort = abortTimeLapse)
        }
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
        val isPhotoMode = state.captureMode == CameraCaptureMode.PHOTO
        val selector =
            if (isPhotoMode) {
                resolveCameraSelector(baseSelector, state.extensionMode)
            } else {
                baseSelector
            }

        _uiState.update { it.copy(isBinding = true, error = null, errorDetail = null) }
        detachObservers()

        val aspectStrategy =
            if (!isPhotoMode || state.aspectRatio == CameraAspectRatio.RATIO_16_9) {
                AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
            } else {
                AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
            }
        val resolutionSelector =
            ResolutionSelector
                .Builder()
                .setAspectRatioStrategy(aspectStrategy)
                .build()

        val caps =
            if (facing == LensFacing.FRONT) {
                _deviceCapabilities.value?.defaultFront
            } else {
                _deviceCapabilities.value?.defaultBack
            }

        val previewBuilder =
            Preview
                .Builder()
                .setResolutionSelector(resolutionSelector)
        if (!isPhotoMode && state.videoStabilizationEnabled && caps?.video?.supportsVideoStabilization == true) {
            previewBuilder.setPreviewStabilizationEnabled(true)
        }
        val preview = previewBuilder.build().also { it.surfaceProvider = surfaceProvider }

        val imageBuilder =
            ImageCapture
                .Builder()
                .setResolutionSelector(resolutionSelector)
                .setFlashMode(mapFlashMode(state.flashMode))
                .setTargetRotation(currentTargetRotation)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)

        if (isPhotoMode &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            state.ultraHdrEnabled &&
            state.extensionMode == PhotoExtensionMode.NONE &&
            caps?.outputFormats?.supportsUltraHdrJpegR == true
        ) {
            configureUltraHdrApi34(imageBuilder)
        }
        val imageCapture = imageBuilder.build()

        try {
            provider.unbindAll()
            var boundImageCapture: ImageCapture? = null
            var boundVideoCapture: VideoCapture<Recorder>? = null
            var boundAnalysis: ImageAnalysis? = null

            val camera =
                when (state.captureMode) {
                    CameraCaptureMode.PHOTO -> {
                        boundImageCapture = imageCapture
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    }

                    CameraCaptureMode.VIDEO, CameraCaptureMode.SLO_MO -> {
                        val videoCapture = buildVideoCapture(state, caps)
                        boundVideoCapture = videoCapture
                        if (state.captureMode == CameraCaptureMode.VIDEO) {
                            try {
                                val cam =
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        selector,
                                        preview,
                                        videoCapture,
                                        imageCapture,
                                    )
                                boundImageCapture = imageCapture
                                cam
                            } catch (_: IllegalArgumentException) {
                                provider.unbindAll()
                                provider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                            }
                        } else {
                            try {
                                provider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                            } catch (_: IllegalArgumentException) {
                                // Fallback to standard quality if high-speed FPS range isn't accepted by CameraX
                                val fallbackState = state.copy(captureMode = CameraCaptureMode.VIDEO)
                                val fallback = buildVideoCapture(fallbackState, caps)
                                boundVideoCapture = fallback
                                provider.unbindAll()
                                provider.bindToLifecycle(lifecycleOwner, selector, preview, fallback)
                            }
                        }
                    }

                    CameraCaptureMode.TIME_LAPSE -> {
                        val analysis =
                            ImageAnalysis
                                .Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                        boundAnalysis = analysis
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                    }
                }

            boundCamera = camera
            previewUseCase = preview
            imageCaptureUseCase = boundImageCapture
            videoCaptureUseCase = boundVideoCapture
            imageAnalysisUseCase = boundAnalysis

            attachObservers(camera)

            val liveZoom = camera.cameraInfo.zoomState.value
            val expState = camera.cameraInfo.exposureState

            _uiState.update { current ->
                current.copy(
                    isBinding = false,
                    facing = facing,
                    activeCameraId = caps?.cameraId ?: current.activeCameraId,
                    activeCapabilities = caps ?: current.activeCapabilities,
                    canTakeVideoSnapshot =
                        current.captureMode == CameraCaptureMode.VIDEO && boundImageCapture != null,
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
                    canTakeVideoSnapshot = false,
                    error = CameraError.BIND_FAILED,
                    errorDetail = e.localizedMessage,
                )
            }
        }
    }

    private fun buildVideoCapture(
        state: CameraUiState,
        caps: CameraLensCapabilities?,
    ): VideoCapture<Recorder> {
        val targetQualityLevel =
            if (state.captureMode == CameraCaptureMode.SLO_MO && state.selectedSlowMoProfile != null) {
                VideoConfigMapper.qualityForHighSpeedProfile(state.selectedSlowMoProfile)
            } else {
                state.videoQuality
            }
        val quality = mapVideoQuality(targetQualityLevel)
        val qualitySelector =
            QualitySelector.from(quality, FallbackStrategy.higherQualityOrLowerThan(quality))
        val recorder = Recorder.Builder().setQualitySelector(qualitySelector).build()

        val builder =
            VideoCapture
                .Builder(recorder)
                .setMirrorMode(MirrorMode.MIRROR_MODE_ON_FRONT_ONLY)
                .setTargetRotation(currentTargetRotation)

        if (state.videoStabilizationEnabled && caps?.video?.supportsVideoStabilization == true) {
            builder.setVideoStabilizationEnabled(true)
        }

        if (state.captureMode == CameraCaptureMode.VIDEO &&
            state.videoHdr10BitEnabled &&
            caps?.video?.supportsHdr10Bit == true
        ) {
            builder.setDynamicRange(DynamicRange.HLG_10_BIT)
        }

        val fpsRange =
            if (state.captureMode == CameraCaptureMode.SLO_MO && state.selectedSlowMoProfile != null) {
                Range(state.selectedSlowMoProfile.minFps, state.selectedSlowMoProfile.maxFps)
            } else {
                Range(state.videoFps, state.videoFps)
            }
        builder.setTargetFrameRate(fpsRange)

        return builder.build()
    }

    private fun mapVideoQuality(level: VideoQualityLevel): Quality =
        when (level) {
            VideoQualityLevel.SD -> Quality.SD
            VideoQualityLevel.HD -> Quality.HD
            VideoQualityLevel.FHD -> Quality.FHD
            VideoQualityLevel.UHD -> Quality.UHD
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
        caps: CameraLensCapabilities,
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
