package com.time.kamera.feature.camera

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.controller.CameraController
import com.time.kamera.core.camera.controller.CameraFlashMode
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.camera.controller.CameraXController
import com.time.kamera.core.camera.controller.PhotoExtensionMode
import com.time.kamera.core.camera.media.PhotoMediaStore
import com.time.kamera.feature.photo.PhotoPreferences
import com.time.kamera.feature.photo.PhotoPreferencesRepository
import com.time.kamera.feature.photo.hardware.ShutterSoundPlayer
import com.time.kamera.feature.photo.logic.FocusLockStateMachine
import com.time.kamera.feature.photo.logic.FocusReticleUiState
import com.time.kamera.feature.photo.logic.PhotoTimerOption
import com.time.kamera.feature.photo.logic.PhotoTimerState
import com.time.kamera.feature.photo.logic.PhotoTimerStateMachine
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.RecordingPhase
import com.time.kamera.feature.video.logic.VideoConfigMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PhotoOverlayState(
    val timerState: PhotoTimerState = PhotoTimerState(),
    val focusReticle: FocusReticleUiState = FocusReticleUiState(),
    val isExtraControlsOpen: Boolean = false,
    val isZoomDialOpen: Boolean = false,
    val isBurstActive: Boolean = false,
    val burstCount: Int = 0,
    val shutterFlashNonce: Long = 0L,
    val lastPhotoUri: Uri? = null,
    val lastMediaIsVideo: Boolean = false,
    val lastPhotoThumbnail: Bitmap? = null,
    val canToggleShutterSound: Boolean = true,
)

class CameraViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val controller: CameraController = CameraXController(application)
    private val photoPrefsRepo = PhotoPreferencesRepository(application)
    private val shutterSoundPlayer = ShutterSoundPlayer()

    val uiState: StateFlow<CameraUiState> = controller.uiState
    val deviceCapabilities: StateFlow<DeviceCameraCapabilities?> = controller.deviceCapabilities

    val photoPreferences: StateFlow<PhotoPreferences> =
        photoPrefsRepo.preferencesFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PhotoPreferences(),
        )

    private val _photoOverlay =
        MutableStateFlow(
            PhotoOverlayState(canToggleShutterSound = shutterSoundPlayer.canToggleShutterSound),
        )
    val photoOverlay: StateFlow<PhotoOverlayState> = _photoOverlay.asStateFlow()

    private var timerJob: Job? = null
    private var burstJob: Job? = null
    private var focusFadeJob: Job? = null

    init {
        shutterSoundPlayer.preload()
        refreshLatestThumbnail()
        viewModelScope.launch {
            photoPreferences.collect { prefs ->
                controller.setUltraHdrEnabled(prefs.ultraHdrEnabled)
            }
        }
    }

    fun initializeCamera() {
        val savedFacingName = savedStateHandle.get<String>(KEY_FACING)
        val initialFacing =
            savedFacingName
                ?.let { runCatching { LensFacing.valueOf(it) }.getOrNull() }
                ?: LensFacing.BACK
        viewModelScope.launch {
            controller.initialize(initialFacing = initialFacing)
            controller.setUltraHdrEnabled(photoPreferences.value.ultraHdrEnabled)
        }
    }

    fun bindPreview(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
    ) {
        controller.bindToLifecycle(lifecycleOwner, surfaceProvider)
    }

    fun unbindPreview() {
        cancelTimer()
        stopBurst()
        controller.unbind()
    }

    fun setCaptureMode(mode: CameraCaptureMode) {
        if (!controller.uiState.value.recordingSession.canSwitchMode) return
        cancelTimer()
        stopBurst()
        controller.setCaptureMode(mode)
        _photoOverlay.update {
            it.copy(
                isExtraControlsOpen = false,
                isZoomDialOpen = false,
            )
        }
    }

    fun switchCamera() {
        if (!controller.uiState.value.recordingSession.canSwitchMode) return
        cancelTimer()
        stopBurst()
        controller.switchCamera()
        val state = controller.uiState.value
        savedStateHandle[KEY_FACING] = state.facing.name
        _photoOverlay.update {
            it.copy(
                focusReticle = FocusLockStateMachine.onReset(state.exposureRange),
                isZoomDialOpen = false,
            )
        }
    }

    fun setZoomRatio(ratio: Float) {
        controller.setZoomRatio(ratio)
    }

    fun setZoomDialOpen(open: Boolean) {
        _photoOverlay.update { it.copy(isZoomDialOpen = open) }
    }

    fun toggleExtraControls() {
        _photoOverlay.update { it.copy(isExtraControlsOpen = !it.isExtraControlsOpen) }
    }

    fun toggleTorch() {
        controller.setTorchEnabled(!controller.uiState.value.torchEnabled)
    }

    fun cycleFlashMode() {
        controller.setFlashMode(controller.uiState.value.flashMode.next())
    }

    fun setFlashMode(mode: CameraFlashMode) {
        controller.setFlashMode(mode)
    }

    fun setAspectRatio(ratio: CameraAspectRatio) {
        controller.setAspectRatio(ratio)
    }

    fun cycleAspectRatio() {
        val supported =
            controller.uiState.value.activeCapabilities?.supportedAspectRatios
                ?: listOf(CameraAspectRatio.RATIO_4_3, CameraAspectRatio.RATIO_16_9, CameraAspectRatio.RATIO_1_1)
        if (supported.size <= 1) return
        val currentIdx = supported.indexOf(controller.uiState.value.aspectRatio).coerceAtLeast(0)
        val next = supported[(currentIdx + 1) % supported.size]
        controller.setAspectRatio(next)
    }

    fun cycleVideoQuality() {
        val summary = VideoConfigMapper.buildSummary(controller.uiState.value.activeCapabilities)
        val qualities = summary.supportedQualities
        if (qualities.size <= 1) return
        val idx = qualities.indexOf(controller.uiState.value.videoQuality).coerceAtLeast(0)
        controller.setVideoQuality(qualities[(idx + 1) % qualities.size])
    }

    fun cycleVideoFps() {
        val summary = VideoConfigMapper.buildSummary(controller.uiState.value.activeCapabilities)
        val fpsList = summary.supportedFpsOptions
        if (fpsList.size <= 1) return
        val idx = fpsList.indexOf(controller.uiState.value.videoFps).coerceAtLeast(0)
        controller.setVideoFps(fpsList[(idx + 1) % fpsList.size])
    }

    fun toggleVideoStabilization() {
        controller.setVideoStabilizationEnabled(!controller.uiState.value.videoStabilizationEnabled)
    }

    fun toggleVideoHdr10Bit() {
        controller.setVideoHdr10BitEnabled(!controller.uiState.value.videoHdr10BitEnabled)
    }

    fun cycleSlowMoProfile() {
        val summary = VideoConfigMapper.buildSummary(controller.uiState.value.activeCapabilities)
        val profiles = summary.slowMotionProfiles
        if (profiles.size <= 1) return
        val idx = profiles.indexOf(controller.uiState.value.selectedSlowMoProfile).coerceAtLeast(0)
        controller.setSlowMoProfile(profiles[(idx + 1) % profiles.size])
    }

    fun cycleTimeLapseInterval() {
        controller.setTimeLapseInterval(controller.uiState.value.timeLapseInterval.next())
    }

    fun setExtensionMode(mode: PhotoExtensionMode) {
        controller.setExtensionMode(mode)
    }

    fun toggleNightMode() {
        val current = controller.uiState.value.extensionMode
        val next = if (current == PhotoExtensionMode.NIGHT) PhotoExtensionMode.NONE else PhotoExtensionMode.NIGHT
        controller.setExtensionMode(next)
    }

    fun toggleHdrMode() {
        val current = controller.uiState.value.extensionMode
        val next = if (current == PhotoExtensionMode.HDR) PhotoExtensionMode.NONE else PhotoExtensionMode.HDR
        controller.setExtensionMode(next)
    }

    fun setTimerOption(option: PhotoTimerOption) {
        cancelTimer()
        _photoOverlay.update {
            it.copy(timerState = PhotoTimerStateMachine.selectOption(it.timerState, option))
        }
    }

    fun cycleTimerOption() {
        setTimerOption(_photoOverlay.value.timerState.option.next())
    }

    fun setGridEnabled(enabled: Boolean) {
        viewModelScope.launch { photoPrefsRepo.setGridEnabled(enabled) }
    }

    fun setLevelEnabled(enabled: Boolean) {
        viewModelScope.launch { photoPrefsRepo.setLevelEnabled(enabled) }
    }

    fun setMirrorFrontCamera(enabled: Boolean) {
        viewModelScope.launch { photoPrefsRepo.setMirrorFrontCamera(enabled) }
    }

    fun setShutterSoundEnabled(enabled: Boolean) {
        if (!shutterSoundPlayer.canToggleShutterSound) return
        viewModelScope.launch { photoPrefsRepo.setShutterSoundEnabled(enabled) }
    }

    fun setUltraHdrEnabled(enabled: Boolean) {
        viewModelScope.launch { photoPrefsRepo.setUltraHdrEnabled(enabled) }
    }

    fun setTargetRotation(surfaceRotation: Int) {
        controller.setTargetRotation(surfaceRotation)
    }

    fun onViewfinderTap(
        meteringPointFactory: MeteringPointFactory,
        x: Float,
        y: Float,
        viewWidth: Float,
        viewHeight: Float,
    ) {
        if (viewWidth <= 0f || viewHeight <= 0f) return
        val nx = x / viewWidth
        val ny = y / viewHeight
        val expRange = controller.uiState.value.exposureRange
        controller.setExposureIndex(0)
        _photoOverlay.update {
            it.copy(
                focusReticle = FocusLockStateMachine.onTapFocus(it.focusReticle, nx, ny, expRange),
                isZoomDialOpen = false,
            )
        }
        controller.focusAndMeter(meteringPointFactory, x, y, lockAeAf = false) { ok ->
            _photoOverlay.update {
                it.copy(focusReticle = FocusLockStateMachine.onFocusResult(it.focusReticle, ok))
            }
        }
        scheduleFocusAutoFade()
    }

    fun onViewfinderLongPress(
        meteringPointFactory: MeteringPointFactory,
        x: Float,
        y: Float,
        viewWidth: Float,
        viewHeight: Float,
    ) {
        if (viewWidth <= 0f || viewHeight <= 0f) return
        val nx = x / viewWidth
        val ny = y / viewHeight
        val expRange = controller.uiState.value.exposureRange
        _photoOverlay.update {
            it.copy(
                focusReticle = FocusLockStateMachine.onLongPressLock(it.focusReticle, nx, ny, expRange),
                isZoomDialOpen = false,
            )
        }
        controller.focusAndMeter(meteringPointFactory, x, y, lockAeAf = true) { ok ->
            _photoOverlay.update {
                it.copy(focusReticle = FocusLockStateMachine.onFocusResult(it.focusReticle, ok))
            }
        }
        scheduleFocusAutoFade()
    }

    fun onExposureDrag(
        dragDeltaY: Float,
        sliderHeightPx: Float,
    ) {
        val updated =
            FocusLockStateMachine.onExposureDrag(
                state = _photoOverlay.value.focusReticle,
                dragDeltaY = dragDeltaY,
                sliderHeightPx = sliderHeightPx,
            )
        _photoOverlay.update { it.copy(focusReticle = updated) }
        controller.setExposureIndex(updated.exposureIndex)
        scheduleFocusAutoFade()
    }

    fun unlockAeAf() {
        controller.cancelFocusAndMetering()
        controller.setExposureIndex(0)
        val expRange = controller.uiState.value.exposureRange
        _photoOverlay.update {
            it.copy(focusReticle = FocusLockStateMachine.onReset(expRange))
        }
    }

    fun onShutterPressed(recordAudioAllowed: Boolean = true) {
        val state = controller.uiState.value
        if (state.captureMode != CameraCaptureMode.PHOTO) {
            if (state.recordingSession.isActive) {
                controller.stopRecording()
            } else if (state.recordingSession.phase == RecordingPhase.IDLE) {
                val wantAudio =
                    recordAudioAllowed &&
                        state.captureMode != CameraCaptureMode.TIME_LAPSE &&
                        !state.recordingSession.isAudioMuted
                controller.startRecording(
                    recordAudio = wantAudio,
                    mirrorFrontCamera = photoPreferences.value.mirrorFrontCamera,
                    onSaved = { uri ->
                        viewModelScope.launch {
                            val thumb = PhotoMediaStore.loadThumbnailForUri(appContext, uri)
                            _photoOverlay.update {
                                it.copy(
                                    lastPhotoUri = uri,
                                    lastMediaIsVideo = true,
                                    lastPhotoThumbnail = thumb ?: it.lastPhotoThumbnail,
                                )
                            }
                        }
                    },
                    onError = {},
                )
            }
            return
        }

        val currentTimer = _photoOverlay.value.timerState
        if (currentTimer.isRunning) {
            cancelTimer()
            return
        }
        val started = PhotoTimerStateMachine.start(currentTimer)
        _photoOverlay.update { it.copy(timerState = started) }
        if (started.shouldTriggerCapture) {
            _photoOverlay.update {
                it.copy(timerState = PhotoTimerStateMachine.consumeTrigger(it.timerState))
            }
            captureSinglePhoto()
        } else if (started.isRunning) {
            timerJob?.cancel()
            timerJob =
                viewModelScope.launch {
                    while (isActive && _photoOverlay.value.timerState.isRunning) {
                        delay(1_000L)
                        val ticked = PhotoTimerStateMachine.tick(_photoOverlay.value.timerState)
                        _photoOverlay.update { it.copy(timerState = ticked) }
                        if (ticked.shouldTriggerCapture) {
                            _photoOverlay.update {
                                it.copy(timerState = PhotoTimerStateMachine.consumeTrigger(it.timerState))
                            }
                            captureSinglePhoto()
                            break
                        }
                    }
                }
        }
    }

    fun onTogglePauseRecording() {
        val phase = controller.uiState.value.recordingSession.phase
        if (phase == RecordingPhase.RECORDING) {
            controller.pauseRecording()
        } else if (phase == RecordingPhase.PAUSED) {
            controller.resumeRecording()
        }
    }

    fun onToggleRecordingMute() {
        controller.toggleRecordingMute()
    }

    fun onTakeVideoSnapshot() {
        if (!controller.uiState.value.canTakeVideoSnapshot) return
        captureSinglePhoto()
    }

    fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
        _photoOverlay.update {
            it.copy(timerState = PhotoTimerStateMachine.cancel(it.timerState))
        }
    }

    fun startBurst() {
        if (controller.uiState.value.captureMode != CameraCaptureMode.PHOTO) return
        if (_photoOverlay.value.isBurstActive) return
        cancelTimer()
        _photoOverlay.update { it.copy(isBurstActive = true, burstCount = 0) }
        burstJob?.cancel()
        burstJob =
            viewModelScope.launch {
                while (isActive && _photoOverlay.value.isBurstActive) {
                    if (!controller.uiState.value.isCapturing) {
                        captureSinglePhoto(isBurstShot = true)
                    }
                    delay(220L)
                }
            }
    }

    fun stopBurst() {
        burstJob?.cancel()
        burstJob = null
        _photoOverlay.update { it.copy(isBurstActive = false) }
    }

    fun refreshLatestThumbnail() {
        viewModelScope.launch {
            val latest = PhotoMediaStore.loadLatestKameraMedia(appContext)
            if (latest != null) {
                _photoOverlay.update {
                    it.copy(
                        lastPhotoUri = latest.uri,
                        lastMediaIsVideo = latest.isVideo,
                        lastPhotoThumbnail = latest.thumbnail,
                    )
                }
            }
        }
    }

    fun clearError() {
        controller.clearError()
    }

    private fun captureSinglePhoto(isBurstShot: Boolean = false) {
        shutterSoundPlayer.playIfAllowed(photoPreferences.value.shutterSoundEnabled)
        _photoOverlay.update { it.copy(shutterFlashNonce = it.shutterFlashNonce + 1L) }
        controller.takePhoto(
            mirrorFrontCamera = photoPreferences.value.mirrorFrontCamera,
            location = null,
            onSaved = { uri ->
                if (isBurstShot) {
                    _photoOverlay.update { it.copy(burstCount = it.burstCount + 1) }
                }
                viewModelScope.launch {
                    val thumb = PhotoMediaStore.loadThumbnailForUri(appContext, uri)
                    _photoOverlay.update {
                        it.copy(
                            lastPhotoUri = uri,
                            lastMediaIsVideo = false,
                            lastPhotoThumbnail = thumb ?: it.lastPhotoThumbnail,
                        )
                    }
                }
            },
            onError = {
                if (isBurstShot) {
                    stopBurst()
                }
            },
        )
    }

    private fun scheduleFocusAutoFade() {
        focusFadeJob?.cancel()
        focusFadeJob =
            viewModelScope.launch {
                delay(3_500L)
                _photoOverlay.update {
                    it.copy(focusReticle = FocusLockStateMachine.onAutoFadeTimeout(it.focusReticle))
                }
            }
    }

    override fun onCleared() {
        cancelTimer()
        stopBurst()
        focusFadeJob?.cancel()
        shutterSoundPlayer.release()
        controller.unbind()
        super.onCleared()
    }

    private companion object {
        const val KEY_FACING = "camera_facing"
    }
}
