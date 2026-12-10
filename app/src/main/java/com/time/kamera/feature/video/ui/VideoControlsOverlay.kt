package com.time.kamera.feature.video.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoStable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.design.components.IconButtonGlass
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassPreset
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeSpacing
import com.time.kamera.feature.photo.ui.LastPhotoThumbnailButton
import com.time.kamera.feature.video.logic.CameraCaptureMode
import com.time.kamera.feature.video.logic.RecordingPhase
import com.time.kamera.feature.video.logic.RecordingTimerFormatter
import com.time.kamera.feature.video.logic.TimeLapseInterval
import com.time.kamera.feature.video.logic.VideoConfigMapper

private val VideoRecordRed = Color(0xFFFF453AL)
private val VideoPausedAmber = Color(0xFFFF9F0AL)

@Composable
fun VideoTopBar(
    uiState: CameraUiState,
    hasAudioPermission: Boolean,
    iconRotationDegrees: Float,
    onToggleTorch: () -> Unit,
    onCycleQuality: () -> Unit,
    onCycleFps: () -> Unit,
    onCycleSlowMoProfile: () -> Unit,
    onCycleTimeLapseInterval: () -> Unit,
    onToggleStabilization: () -> Unit,
    onToggleHdr10: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val caps = uiState.activeCapabilities
    val summary = remember(caps) { VideoConfigMapper.buildSummary(caps) }
    val reducedMotion = MornyeTheme.reducedMotion
    val animatedRotation by animateFloatAsState(
        targetValue = iconRotationDegrees,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "videoTopRotation",
    )
    val isRecording = uiState.recordingSession.isActive

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (caps?.hasTorch == true) {
                VideoTopIconChip(
                    icon = if (uiState.torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = stringResource(R.string.cd_torch),
                    active = uiState.torchEnabled,
                    rotationDegrees = animatedRotation,
                    onClick = onToggleTorch,
                )
            }

            if (uiState.captureMode != CameraCaptureMode.TIME_LAPSE) {
                val muted = uiState.recordingSession.isAudioMuted || !hasAudioPermission
                VideoTopIconChip(
                    icon = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.cd_microphone),
                    active = !muted,
                    rotationDegrees = animatedRotation,
                    onClick = onToggleMute,
                )
            }

            if (!isRecording && summary.supportsStabilization) {
                VideoTopIconChip(
                    icon = Icons.Rounded.VideoStable,
                    contentDescription = stringResource(R.string.cd_video_stabilization),
                    active = uiState.videoStabilizationEnabled,
                    rotationDegrees = animatedRotation,
                    onClick = onToggleStabilization,
                )
            }
        }

        if (isRecording) {
            RecordingTimerPill(uiState = uiState)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (uiState.captureMode) {
                    CameraCaptureMode.VIDEO -> {
                        if (summary.supportedQualities.size > 1) {
                            VideoTopTextChip(
                                text = uiState.videoQuality.label,
                                contentDescription = stringResource(R.string.cd_video_resolution),
                                active = uiState.videoQuality.label == "4K",
                                rotationDegrees = animatedRotation,
                                onClick = onCycleQuality,
                            )
                        }
                        if (summary.supportedFpsOptions.size > 1) {
                            VideoTopTextChip(
                                text = stringResource(R.string.video_fps_short, uiState.videoFps),
                                contentDescription = stringResource(R.string.cd_video_fps),
                                active = uiState.videoFps >= 60,
                                rotationDegrees = animatedRotation,
                                onClick = onCycleFps,
                            )
                        }
                        if (summary.supportsHdr10Bit) {
                            VideoTopIconChip(
                                icon = Icons.Rounded.HdrOn,
                                contentDescription = stringResource(R.string.cd_video_hdr),
                                active = uiState.videoHdr10BitEnabled,
                                rotationDegrees = animatedRotation,
                                onClick = onToggleHdr10,
                            )
                        }
                    }

                    CameraCaptureMode.SLO_MO -> {
                        val profile = uiState.selectedSlowMoProfile
                        if (profile != null) {
                            VideoTopTextChip(
                                text = VideoConfigMapper.formatSlowMoProfileLabel(profile),
                                contentDescription = stringResource(R.string.cd_slomo_profile),
                                active = true,
                                rotationDegrees = animatedRotation,
                                onClick = onCycleSlowMoProfile,
                            )
                        }
                    }

                    CameraCaptureMode.TIME_LAPSE -> {
                        VideoTopTextChip(
                            text = formatTimeLapseIntervalLabel(uiState.timeLapseInterval),
                            contentDescription = stringResource(R.string.cd_timelapse_interval),
                            active = uiState.timeLapseInterval != TimeLapseInterval.AUTO,
                            rotationDegrees = animatedRotation,
                            onClick = onCycleTimeLapseInterval,
                        )
                    }

                    CameraCaptureMode.PHOTO -> Unit
                }

                VideoTopIconChip(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    active = false,
                    rotationDegrees = animatedRotation,
                    onClick = onOpenSettings,
                )
            }
        }
    }
}

@Composable
fun RecordingTimerPill(
    uiState: CameraUiState,
    modifier: Modifier = Modifier,
) {
    val session = uiState.recordingSession
    val isPaused = session.phase == RecordingPhase.PAUSED
    val pillColor = if (isPaused) VideoPausedAmber else VideoRecordRed
    val elapsedText = RecordingTimerFormatter.formatElapsedMillis(session.elapsedMs)
    val label =
        if (uiState.captureMode == CameraCaptureMode.TIME_LAPSE) {
            val outMs = RecordingTimerFormatter.computeTimeLapseOutputMillis(session.capturedTimeLapseFrames)
            val outText = RecordingTimerFormatter.formatElapsedMillis(outMs)
            "$elapsedText → $outText"
        } else {
            elapsedText
        }

    Row(
        modifier =
            modifier
                .clip(CircleShape)
                .background(pillColor)
                .padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color.White),
        )
        Text(
            text = label,
            style = MornyeTheme.typography.footnote.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}

@Composable
fun VideoShutterRow(
    captureMode: CameraCaptureMode,
    recordingPhase: RecordingPhase,
    thumbnail: Bitmap?,
    lastMediaIsVideo: Boolean,
    canSwitchCamera: Boolean,
    canTakeSnapshot: Boolean,
    iconRotationDegrees: Float,
    onThumbnailClick: () -> Unit,
    onRecordTap: () -> Unit,
    onTogglePause: () -> Unit,
    onTakeSnapshot: () -> Unit,
    onSwitchCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = MornyeTheme.reducedMotion
    val animatedRotation by animateFloatAsState(
        targetValue = iconRotationDegrees,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "videoBottomRotation",
    )
    val isRecordingOrPaused = recordingPhase == RecordingPhase.RECORDING || recordingPhase == RecordingPhase.PAUSED

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = MornyeSpacing.xl),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isRecordingOrPaused && captureMode != CameraCaptureMode.TIME_LAPSE) {
            IconButtonGlass(
                icon = if (recordingPhase == RecordingPhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription =
                    stringResource(
                        if (recordingPhase == RecordingPhase.PAUSED) {
                            R.string.cd_resume_recording
                        } else {
                            R.string.cd_pause_recording
                        },
                    ),
                active = recordingPhase == RecordingPhase.PAUSED,
                useCameraAccent = true,
                enableBackdropBlur = false,
                onClick = onTogglePause,
                modifier = Modifier.graphicsLayer { rotationZ = animatedRotation },
            )
        } else if (!isRecordingOrPaused) {
            Box {
                LastPhotoThumbnailButton(
                    thumbnail = thumbnail,
                    rotationDegrees = animatedRotation,
                    onClick = onThumbnailClick,
                )
                if (lastMediaIsVideo && thumbnail != null) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.size(MornyeSpacing.minTouchTarget))
        }

        VideoRecordButton(
            isRecording = isRecordingOrPaused,
            isTimeLapse = captureMode == CameraCaptureMode.TIME_LAPSE,
            onTap = onRecordTap,
        )

        if (isRecordingOrPaused && canTakeSnapshot) {
            val snapInteraction = remember { MutableInteractionSource() }
            val snapCd = stringResource(R.string.cd_video_snapshot)
            Box(
                modifier =
                    Modifier
                        .size(52.dp)
                        .mornyePressScale(snapInteraction)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                        .semantics { contentDescription = snapCd }
                        .clickable(
                            interactionSource = snapInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onTakeSnapshot,
                        ),
            )
        } else if (!isRecordingOrPaused && canSwitchCamera) {
            IconButtonGlass(
                icon = Icons.Rounded.Cameraswitch,
                contentDescription = stringResource(R.string.cd_switch_camera),
                enableBackdropBlur = false,
                onClick = onSwitchCamera,
                modifier = Modifier.graphicsLayer { rotationZ = animatedRotation },
            )
        } else {
            Box(modifier = Modifier.size(MornyeSpacing.minTouchTarget))
        }
    }
}

@Composable
fun VideoRecordButton(
    isRecording: Boolean,
    isTimeLapse: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = MornyeTheme.reducedMotion
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val innerSize by animateDpAsState(
        targetValue = if (isRecording) 30.dp else 62.dp,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "recordInnerSize",
    )
    val innerCorner by animateDpAsState(
        targetValue = if (isRecording) 8.dp else 31.dp,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "recordInnerCorner",
    )
    val cd =
        stringResource(
            if (isRecording) R.string.cd_stop_recording else R.string.cd_start_recording,
        )

    Box(
        modifier =
            modifier
                .size(78.dp)
                .mornyePressScale(interactionSource)
                .clip(CircleShape)
                .semantics { contentDescription = cd }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTap()
                },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.dp.toPx()
            val radius = (size.minDimension - strokePx) / 2f
            val effect =
                if (isTimeLapse) {
                    PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
                } else {
                    null
                }
            drawCircle(
                color = Color.White,
                radius = radius,
                style = Stroke(width = strokePx, pathEffect = effect),
            )
        }

        Box(
            modifier =
                Modifier
                    .size(innerSize)
                    .clip(RoundedCornerShape(innerCorner))
                    .background(VideoRecordRed),
        )
    }
}

@Composable
private fun formatTimeLapseIntervalLabel(interval: TimeLapseInterval): String =
    when (interval) {
        TimeLapseInterval.AUTO -> stringResource(R.string.timelapse_interval_auto)
        TimeLapseInterval.HALF_SECOND -> stringResource(R.string.timelapse_interval_05s)
        TimeLapseInterval.ONE_SECOND -> stringResource(R.string.timelapse_interval_1s)
        TimeLapseInterval.TWO_SECONDS -> stringResource(R.string.timelapse_interval_2s)
        TimeLapseInterval.FIVE_SECONDS -> stringResource(R.string.timelapse_interval_5s)
    }

@Composable
private fun VideoTopIconChip(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    rotationDegrees: Float,
    onClick: () -> Unit,
) {
    val colors = MornyeTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (active) colors.cameraAccent else Color.White

    MornyeGlass(
        radius = 24.dp,
        tintOpacity = MornyeGlassPreset.CHROME.opacity(isDark = true),
        enableBackdropBlur = false,
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .defaultMinSize(minWidth = MornyeSpacing.minTouchTarget, minHeight = MornyeSpacing.minTouchTarget)
                .mornyePressScale(interactionSource)
                .semantics { this.contentDescription = contentDescription }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier =
                Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotationDegrees },
        )
    }
}

@Composable
private fun VideoTopTextChip(
    text: String,
    contentDescription: String,
    active: Boolean,
    rotationDegrees: Float,
    onClick: () -> Unit,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val interactionSource = remember { MutableInteractionSource() }

    MornyeGlass(
        radius = 24.dp,
        tintOpacity = MornyeGlassPreset.CHROME.opacity(isDark = true),
        enableBackdropBlur = false,
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .defaultMinSize(minWidth = MornyeSpacing.minTouchTarget, minHeight = MornyeSpacing.minTouchTarget)
                .mornyePressScale(interactionSource)
                .semantics { this.contentDescription = contentDescription }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Text(
            text = text,
            style = typography.caption.copy(fontWeight = FontWeight.Bold),
            color = if (active) colors.cameraAccent else Color.White,
            modifier =
                Modifier
                    .graphicsLayer { rotationZ = rotationDegrees }
                    .padding(horizontal = MornyeSpacing.md),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun VideoShutterRecordingPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(vertical = 16.dp)) {
            VideoShutterRow(
                captureMode = CameraCaptureMode.VIDEO,
                recordingPhase = RecordingPhase.RECORDING,
                thumbnail = null,
                lastMediaIsVideo = true,
                canSwitchCamera = true,
                canTakeSnapshot = true,
                iconRotationDegrees = 0f,
                onThumbnailClick = {},
                onRecordTap = {},
                onTogglePause = {},
                onTakeSnapshot = {},
                onSwitchCamera = {},
            )
        }
    }
}
