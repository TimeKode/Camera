package com.time.kamera.feature.photo.ui

import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.time.kamera.R
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.controller.CameraError
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.design.components.GlassCapsuleTabBar
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import com.time.kamera.feature.camera.PhotoOverlayState
import com.time.kamera.feature.photo.PhotoPreferences
import com.time.kamera.feature.photo.hardware.rememberDeviceOrientationDegrees
import com.time.kamera.feature.photo.hardware.rememberHorizonLevelReading
import com.time.kamera.feature.photo.logic.ZoomRampMath
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.VideoConfigMapper
import com.time.kamera.feature.video.ui.VideoShutterRow
import com.time.kamera.feature.video.ui.VideoTopBar
import kotlinx.coroutines.delay

@Composable
fun PhotoModeScreen(
    uiState: CameraUiState,
    overlayState: PhotoOverlayState,
    preferences: PhotoPreferences,
    hasAudioPermission: Boolean,
    onInitialize: () -> Unit,
    onBindPreview: (androidx.lifecycle.LifecycleOwner, androidx.camera.core.Preview.SurfaceProvider) -> Unit,
    onUnbindPreview: () -> Unit,
    onTargetRotationChanged: (Int) -> Unit,
    onSelectCaptureMode: (CameraCaptureMode) -> Unit,
    onSwitchCamera: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onZoomDialOpenChange: (Boolean) -> Unit,
    onToggleTorch: () -> Unit,
    onCycleFlash: () -> Unit,
    onToggleNight: () -> Unit,
    onToggleHdr: () -> Unit,
    onCycleTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onCycleVideoQuality: () -> Unit,
    onCycleVideoFps: () -> Unit,
    onCycleSlowMoProfile: () -> Unit,
    onCycleTimeLapseInterval: () -> Unit,
    onToggleVideoStabilization: () -> Unit,
    onToggleVideoHdr10: () -> Unit,
    onToggleRecordingMute: () -> Unit,
    onTogglePauseRecording: () -> Unit,
    onTakeVideoSnapshot: () -> Unit,
    onToggleDrawer: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleLevel: () -> Unit,
    onToggleMirrorFront: () -> Unit,
    onToggleUltraHdr: () -> Unit,
    onToggleShutterSound: () -> Unit,
    onViewfinderTap: (androidx.camera.core.MeteringPointFactory, Float, Float, Float, Float) -> Unit,
    onViewfinderLongPress: (androidx.camera.core.MeteringPointFactory, Float, Float, Float, Float) -> Unit,
    onExposureDrag: (Float, Float) -> Unit,
    onUnlockAeAf: () -> Unit,
    onShutterTap: () -> Unit,
    onBurstStart: () -> Unit,
    onBurstStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLastPhoto: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = MornyeTheme.reducedMotion

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var viewfinderSize by remember { mutableStateOf(IntSize.Zero) }
    var showShutterBlink by remember { mutableStateOf(false) }

    val videoSummary =
        remember(uiState.activeCapabilities) {
            VideoConfigMapper.buildSummary(uiState.activeCapabilities)
        }
    val availableModes = videoSummary.availableModes
    val selectedModeIndex = availableModes.indexOf(uiState.captureMode).coerceAtLeast(0)
    val isPhotoMode = uiState.captureMode == CameraCaptureMode.PHOTO

    // Animated chip zoom spring
    var chipZoomTarget by remember { mutableFloatStateOf(uiState.zoomRatio) }
    var isAnimatingChipZoom by remember { mutableStateOf(false) }
    val animatedChipZoom by animateFloatAsState(
        targetValue = chipZoomTarget,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "chipZoomSpring",
        finishedListener = { isAnimatingChipZoom = false },
    )
    LaunchedEffect(animatedChipZoom, isAnimatingChipZoom) {
        if (isAnimatingChipZoom) {
            onZoomChange(animatedChipZoom)
        }
    }

    val orientationDegrees by rememberDeviceOrientationDegrees(onTargetRotationChanged)
    val horizonReading by rememberHorizonLevelReading(enabled = preferences.levelEnabled)

    LaunchedEffect(Unit) {
        onInitialize()
    }

    LaunchedEffect(overlayState.shutterFlashNonce) {
        if (overlayState.shutterFlashNonce > 0L) {
            showShutterBlink = true
            delay(85L)
            showShutterBlink = false
        }
    }

    LaunchedEffect(overlayState.timerState.remainingSeconds) {
        if (overlayState.timerState.remainingSeconds > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    DisposableEffect(lifecycleOwner, previewView, uiState.isInitialized) {
        val view = previewView
        if (view != null && uiState.isInitialized) {
            onBindPreview(lifecycleOwner, view.surfaceProvider)
        }
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        if (view != null && uiState.isInitialized) {
                            onBindPreview(lifecycleOwner, view.surfaceProvider)
                        }
                    }

                    Lifecycle.Event.ON_STOP -> onUnbindPreview()

                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onUnbindPreview()
        }
    }

    val targetRatio =
        if (!isPhotoMode) {
            9f / 16f
        } else {
            when (uiState.aspectRatio) {
                CameraAspectRatio.RATIO_4_3 -> 3f / 4f
                CameraAspectRatio.RATIO_16_9 -> 9f / 16f
                CameraAspectRatio.RATIO_1_1 -> 1f
            }
        }
    val animatedAspectRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = MornyeMotion.carry.spec(reducedMotion),
        label = "viewfinderAspectRatio",
    )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isPhotoMode) {
                PhotoTopBar(
                    uiState = uiState,
                    timerOption = overlayState.timerState.option,
                    isDrawerOpen = overlayState.isExtraControlsOpen,
                    iconRotationDegrees = orientationDegrees.toFloat(),
                    onCycleFlash = onCycleFlash,
                    onToggleNight = onToggleNight,
                    onToggleHdr = onToggleHdr,
                    onCycleTimer = onCycleTimer,
                    onCycleAspectRatio = onCycleAspectRatio,
                    onToggleDrawer = onToggleDrawer,
                    onOpenSettings = onOpenSettings,
                )

                ExtraPhotoControlsDrawer(
                    visible = overlayState.isExtraControlsOpen,
                    uiState = uiState,
                    preferences = preferences,
                    timerOption = overlayState.timerState.option,
                    canToggleShutterSound = overlayState.canToggleShutterSound,
                    onCycleFlash = onCycleFlash,
                    onToggleNight = onToggleNight,
                    onToggleHdr = onToggleHdr,
                    onCycleTimer = onCycleTimer,
                    onCycleAspectRatio = onCycleAspectRatio,
                    onToggleGrid = onToggleGrid,
                    onToggleLevel = onToggleLevel,
                    onToggleMirrorFront = onToggleMirrorFront,
                    onToggleUltraHdr = onToggleUltraHdr,
                    onToggleShutterSound = onToggleShutterSound,
                )
            } else {
                VideoTopBar(
                    uiState = uiState,
                    hasAudioPermission = hasAudioPermission,
                    iconRotationDegrees = orientationDegrees.toFloat(),
                    onToggleTorch = onToggleTorch,
                    onCycleQuality = onCycleVideoQuality,
                    onCycleFps = onCycleVideoFps,
                    onCycleSlowMoProfile = onCycleSlowMoProfile,
                    onCycleTimeLapseInterval = onCycleTimeLapseInterval,
                    onToggleStabilization = onToggleVideoStabilization,
                    onToggleHdr10 = onToggleVideoHdr10,
                    onToggleMute = onToggleRecordingMute,
                    onOpenSettings = onOpenSettings,
                )
            }

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val pinchMod =
                    Modifier.pointerInput(uiState.minZoomRatio, uiState.maxZoomRatio, uiState.zoomRatio) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) {
                                isAnimatingChipZoom = false
                                val next =
                                    ZoomRampMath.applyPinchScale(
                                        currentZoom = uiState.zoomRatio,
                                        scaleFactor = zoomChange,
                                        minZoom = uiState.minZoomRatio,
                                        maxZoom = uiState.maxZoomRatio,
                                    )
                                onZoomChange(next)
                            }
                        }
                    }

                val tapFocusMod =
                    Modifier.pointerInput(previewView, viewfinderSize) {
                        detectTapGestures(
                            onTap = { offset ->
                                val pv = previewView ?: return@detectTapGestures
                                onViewfinderTap(
                                    pv.meteringPointFactory,
                                    offset.x,
                                    offset.y,
                                    viewfinderSize.width.toFloat(),
                                    viewfinderSize.height.toFloat(),
                                )
                            },
                            onLongPress = { offset ->
                                val pv = previewView ?: return@detectTapGestures
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onViewfinderLongPress(
                                    pv.meteringPointFactory,
                                    offset.x,
                                    offset.y,
                                    viewfinderSize.width.toFloat(),
                                    viewfinderSize.height.toFloat(),
                                )
                            },
                        )
                    }

                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(animatedAspectRatio, matchHeightConstraintsFirst = false)
                            .clip(RoundedCornerShape(MornyeRadii.card))
                            .onSizeChanged { viewfinderSize = it }
                            .then(pinchMod)
                            .then(tapFocusMod),
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                previewView = this
                            }
                        },
                        update = { view ->
                            if (previewView !== view) {
                                previewView = view
                            }
                        },
                    )

                    GridOverlay(visible = preferences.gridEnabled)

                    HorizonLevelOverlay(
                        reading = horizonReading,
                        enabled = preferences.levelEnabled,
                    )

                    FocusReticleOverlay(
                        reticle = overlayState.focusReticle,
                        containerSize = viewfinderSize,
                        onExposureDrag = onExposureDrag,
                        onUnlockAeAf = onUnlockAeAf,
                    )

                    ShutterBlinkOverlay(visible = showShutterBlink)

                    TimerCountdownOverlay(
                        remainingSeconds = overlayState.timerState.remainingSeconds,
                        onCancel = onCancelTimer,
                    )
                }

                if (overlayState.isZoomDialOpen) {
                    ZoomDialControl(
                        currentZoom = uiState.zoomRatio,
                        minZoom = uiState.minZoomRatio,
                        maxZoom = uiState.maxZoomRatio,
                        onZoomChange = {
                            isAnimatingChipZoom = false
                            onZoomChange(it)
                        },
                        onDismiss = { onZoomDialOpenChange(false) },
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = MornyeSpacing.md),
                    )
                } else {
                    ZoomLensChipsBar(
                        chips = uiState.activeCapabilities?.zoomChips.orEmpty(),
                        currentZoom = uiState.zoomRatio,
                        iconRotationDegrees = orientationDegrees.toFloat(),
                        onSelectChipZoom = { target ->
                            chipZoomTarget = target
                            isAnimatingChipZoom = true
                        },
                        onLongPressOpenDial = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onZoomDialOpenChange(true)
                        },
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = MornyeSpacing.md),
                    )
                }

                if (uiState.error != null) {
                    PhotoErrorBanner(
                        error = uiState.error,
                        detail = uiState.errorDetail,
                        onDismiss = onDismissError,
                        modifier =
                            Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(),
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = MornyeSpacing.sm, bottom = MornyeSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
            ) {
                if (uiState.recordingSession.canSwitchMode) {
                    val modeLabels = availableModes.map { modeLabel(it) }
                    GlassCapsuleTabBar(
                        items = modeLabels,
                        selectedIndex = selectedModeIndex,
                        onSelect = { index ->
                            availableModes.getOrNull(index)?.let(onSelectCaptureMode)
                        },
                        useCameraAccent = true,
                        enableBackdropBlur = false,
                    )
                }

                if (isPhotoMode) {
                    PhotoShutterRow(
                        thumbnail = overlayState.lastPhotoThumbnail,
                        canSwitchCamera = uiState.canSwitchCamera,
                        isBurstActive = overlayState.isBurstActive,
                        burstCount = overlayState.burstCount,
                        isTimerRunning = overlayState.timerState.isRunning,
                        iconRotationDegrees = orientationDegrees.toFloat(),
                        onThumbnailClick = onOpenLastPhoto,
                        onShutterTap = onShutterTap,
                        onBurstStart = onBurstStart,
                        onBurstStop = onBurstStop,
                        onSwitchCamera = onSwitchCamera,
                    )
                } else {
                    VideoShutterRow(
                        captureMode = uiState.captureMode,
                        recordingPhase = uiState.recordingSession.phase,
                        thumbnail = overlayState.lastPhotoThumbnail,
                        lastMediaIsVideo = overlayState.lastMediaIsVideo,
                        canSwitchCamera = uiState.canSwitchCamera,
                        canTakeSnapshot = uiState.canTakeVideoSnapshot,
                        iconRotationDegrees = orientationDegrees.toFloat(),
                        onThumbnailClick = onOpenLastPhoto,
                        onRecordTap = onShutterTap,
                        onTogglePause = onTogglePauseRecording,
                        onTakeSnapshot = onTakeVideoSnapshot,
                        onSwitchCamera = onSwitchCamera,
                    )
                }
            }
        }
    }
}

@Composable
private fun modeLabel(mode: CameraCaptureMode): String =
    when (mode) {
        CameraCaptureMode.PHOTO -> stringResource(R.string.gallery_mode_photo)
        CameraCaptureMode.VIDEO -> stringResource(R.string.gallery_mode_video)
        CameraCaptureMode.SLO_MO -> stringResource(R.string.mode_slomo)
        CameraCaptureMode.TIME_LAPSE -> stringResource(R.string.mode_timelapse)
    }

@Composable
private fun ShutterBlinkOverlay(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = MornyeMotion.fast.spec(reducedMotion = true)),
        exit = fadeOut(animationSpec = MornyeMotion.fast.spec(reducedMotion = false)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
        )
    }
}

@Composable
private fun PhotoErrorBanner(
    error: CameraError,
    detail: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val messageRes =
        when (error) {
            CameraError.CAMERA_IN_USE -> R.string.camera_error_in_use
            CameraError.MAX_CAMERAS_IN_USE -> R.string.camera_error_max_in_use
            CameraError.CAMERA_DISABLED -> R.string.camera_error_disabled
            CameraError.NO_CAMERA_AVAILABLE -> R.string.camera_error_no_camera
            CameraError.BIND_FAILED -> R.string.camera_error_bind_failed
            CameraError.CAPTURE_FAILED -> R.string.camera_error_capture_failed
            CameraError.RECORDING_FAILED -> R.string.camera_error_recording_failed
            CameraError.UNKNOWN -> R.string.camera_error_unknown
        }

    MornyeGlass(
        radius = MornyeRadii.card,
        strong = true,
        enableBackdropBlur = false,
        modifier = modifier.padding(horizontal = MornyeSpacing.lg),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismiss)
                    .padding(MornyeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
        ) {
            Text(
                text = stringResource(messageRes),
                style = typography.body.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = typography.footnote,
                    color = colors.secondaryText,
                )
            }
        }
    }
}
