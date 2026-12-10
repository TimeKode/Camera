package com.time.kamera.feature.photo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.camera.capabilities.CameraAspectRatio
import com.time.kamera.core.camera.capabilities.LensFacing
import com.time.kamera.core.camera.controller.CameraFlashMode
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.camera.controller.PhotoExtensionMode
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassPreset
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeSpacing
import com.time.kamera.feature.photo.PhotoPreferences
import com.time.kamera.feature.photo.logic.PhotoTimerOption

@Composable
fun PhotoTopBar(
    uiState: CameraUiState,
    timerOption: PhotoTimerOption,
    isDrawerOpen: Boolean,
    iconRotationDegrees: Float,
    onCycleFlash: () -> Unit,
    onToggleNight: () -> Unit,
    onToggleHdr: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onToggleDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val caps = uiState.activeCapabilities
    val reducedMotion = MornyeTheme.reducedMotion
    val animatedRotation by animateFloatAsState(
        targetValue = iconRotationDegrees,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "topBarIconRotation",
    )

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
            if (caps?.hasFlash == true) {
                val flashIcon =
                    when (uiState.flashMode) {
                        CameraFlashMode.AUTO -> Icons.Rounded.FlashAuto
                        CameraFlashMode.ON -> Icons.Rounded.FlashOn
                        CameraFlashMode.OFF -> Icons.Rounded.FlashOff
                    }
                TopBarIconChip(
                    icon = flashIcon,
                    contentDescription = stringResource(R.string.cd_flash),
                    active = uiState.flashMode != CameraFlashMode.OFF,
                    rotationDegrees = animatedRotation,
                    onClick = onCycleFlash,
                )
            }

            if (caps?.extensions?.night == true) {
                val nightLabel =
                    if (uiState.extensionMode == PhotoExtensionMode.NIGHT && uiState.nightLatencyEstimateSec != null) {
                        stringResource(R.string.photo_night_seconds, uiState.nightLatencyEstimateSec)
                    } else {
                        null
                    }
                TopBarIconChip(
                    icon = Icons.Rounded.Bedtime,
                    label = nightLabel,
                    contentDescription = stringResource(R.string.cd_night_mode),
                    active = uiState.extensionMode == PhotoExtensionMode.NIGHT,
                    rotationDegrees = animatedRotation,
                    onClick = onToggleNight,
                )
            }

            if (caps?.extensions?.hdr == true) {
                TopBarIconChip(
                    icon = Icons.Rounded.HdrOn,
                    contentDescription = stringResource(R.string.cd_hdr_mode),
                    active = uiState.extensionMode == PhotoExtensionMode.HDR,
                    rotationDegrees = animatedRotation,
                    onClick = onToggleHdr,
                )
            }
        }

        TopBarIconChip(
            icon = if (isDrawerOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = stringResource(R.string.cd_extra_controls),
            active = isDrawerOpen,
            rotationDegrees = 0f,
            onClick = onToggleDrawer,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopBarIconChip(
                icon = Icons.Rounded.Timer,
                label =
                    if (timerOption != PhotoTimerOption.OFF) {
                        stringResource(R.string.photo_timer_short, timerOption.seconds)
                    } else {
                        null
                    },
                contentDescription = stringResource(R.string.cd_timer),
                active = timerOption != PhotoTimerOption.OFF,
                rotationDegrees = animatedRotation,
                onClick = onCycleTimer,
            )

            TopBarTextChip(
                text = uiState.aspectRatio.label,
                contentDescription = stringResource(R.string.cd_aspect_ratio),
                active = uiState.aspectRatio != CameraAspectRatio.RATIO_4_3,
                rotationDegrees = animatedRotation,
                onClick = onCycleAspectRatio,
            )

            TopBarIconChip(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                active = false,
                rotationDegrees = animatedRotation,
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
fun ExtraPhotoControlsDrawer(
    visible: Boolean,
    uiState: CameraUiState,
    preferences: PhotoPreferences,
    timerOption: PhotoTimerOption,
    canToggleShutterSound: Boolean,
    onCycleFlash: () -> Unit,
    onToggleNight: () -> Unit,
    onToggleHdr: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleLevel: () -> Unit,
    onToggleMirrorFront: () -> Unit,
    onToggleUltraHdr: () -> Unit,
    onToggleShutterSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = MornyeTheme.reducedMotion
    val caps = uiState.activeCapabilities

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxWidth(),
        enter =
            expandVertically(animationSpec = MornyeMotion.snappy.spec(reducedMotion)) +
                fadeIn(animationSpec = MornyeMotion.fast.spec(reducedMotion)),
        exit =
            shrinkVertically(animationSpec = MornyeMotion.snappy.spec(reducedMotion)) +
                fadeOut(animationSpec = MornyeMotion.fast.spec(reducedMotion)),
    ) {
        MornyeGlass(
            radius = 24.dp,
            tintOpacity = MornyeGlassPreset.CHROME.opacity(isDark = true),
            enableBackdropBlur = false,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.xs),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = MornyeSpacing.sm, vertical = MornyeSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (caps?.hasFlash == true) {
                    val flashLabel =
                        when (uiState.flashMode) {
                            CameraFlashMode.AUTO -> stringResource(R.string.gallery_segment_auto)
                            CameraFlashMode.ON -> stringResource(R.string.gallery_segment_on)
                            CameraFlashMode.OFF -> stringResource(R.string.gallery_segment_off)
                        }
                    DrawerControlPill(
                        icon =
                            when (uiState.flashMode) {
                                CameraFlashMode.AUTO -> Icons.Rounded.FlashAuto
                                CameraFlashMode.ON -> Icons.Rounded.FlashOn
                                CameraFlashMode.OFF -> Icons.Rounded.FlashOff
                            },
                        label = flashLabel,
                        contentDescription = stringResource(R.string.cd_flash),
                        active = uiState.flashMode != CameraFlashMode.OFF,
                        onClick = onCycleFlash,
                    )
                }

                if (caps?.extensions?.night == true) {
                    DrawerControlPill(
                        icon = Icons.Rounded.Bedtime,
                        label = stringResource(R.string.photo_control_night),
                        contentDescription = stringResource(R.string.cd_night_mode),
                        active = uiState.extensionMode == PhotoExtensionMode.NIGHT,
                        onClick = onToggleNight,
                    )
                }

                if (caps?.extensions?.hdr == true) {
                    DrawerControlPill(
                        icon = Icons.Rounded.HdrOn,
                        label = stringResource(R.string.photo_control_hdr),
                        contentDescription = stringResource(R.string.cd_hdr_mode),
                        active = uiState.extensionMode == PhotoExtensionMode.HDR,
                        onClick = onToggleHdr,
                    )
                }

                DrawerControlPill(
                    icon = Icons.Rounded.Timer,
                    label =
                        if (timerOption == PhotoTimerOption.OFF) {
                            stringResource(R.string.gallery_segment_off)
                        } else {
                            stringResource(R.string.photo_timer_short, timerOption.seconds)
                        },
                    contentDescription = stringResource(R.string.cd_timer),
                    active = timerOption != PhotoTimerOption.OFF,
                    onClick = onCycleTimer,
                )

                DrawerControlPill(
                    icon = Icons.Rounded.Crop,
                    label = uiState.aspectRatio.label,
                    contentDescription = stringResource(R.string.cd_aspect_ratio),
                    active = uiState.aspectRatio != CameraAspectRatio.RATIO_4_3,
                    onClick = onCycleAspectRatio,
                )

                DrawerControlPill(
                    icon = Icons.Rounded.GridOn,
                    label = stringResource(R.string.cd_grid),
                    contentDescription = stringResource(R.string.cd_grid),
                    active = preferences.gridEnabled,
                    onClick = onToggleGrid,
                )

                DrawerControlPill(
                    icon = Icons.Rounded.Straighten,
                    label = stringResource(R.string.photo_control_level),
                    contentDescription = stringResource(R.string.photo_control_level),
                    active = preferences.levelEnabled,
                    onClick = onToggleLevel,
                )

                if (uiState.facing == LensFacing.FRONT) {
                    DrawerControlPill(
                        icon = Icons.Rounded.Flip,
                        label = stringResource(R.string.photo_control_mirror),
                        contentDescription = stringResource(R.string.photo_control_mirror),
                        active = preferences.mirrorFrontCamera,
                        onClick = onToggleMirrorFront,
                    )
                }

                if (caps?.outputFormats?.supportsUltraHdrJpegR == true) {
                    DrawerControlPill(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.photo_control_ultra_hdr),
                        contentDescription = stringResource(R.string.photo_control_ultra_hdr),
                        active = preferences.ultraHdrEnabled,
                        onClick = onToggleUltraHdr,
                    )
                }

                if (canToggleShutterSound) {
                    val soundIcon =
                        if (preferences.shutterSoundEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        }
                    DrawerControlPill(
                        icon = soundIcon,
                        label = stringResource(R.string.photo_control_sound),
                        contentDescription = stringResource(R.string.photo_control_sound),
                        active = preferences.shutterSoundEnabled,
                        onClick = onToggleShutterSound,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarIconChip(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    rotationDegrees: Float,
    onClick: () -> Unit,
    label: String? = null,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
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
        Row(
            modifier =
                Modifier
                    .graphicsLayer { rotationZ = rotationDegrees }
                    .padding(horizontal = if (label != null) MornyeSpacing.md else MornyeSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            if (label != null) {
                Text(
                    text = label,
                    style = typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = tint,
                )
            }
        }
    }
}

@Composable
private fun TopBarTextChip(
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

@Composable
private fun DrawerControlPill(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val bg = if (active) colors.cameraAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)
    val fg = if (active) colors.cameraAccent else Color.White

    Column(
        modifier =
            Modifier
                .defaultMinSize(minWidth = 58.dp, minHeight = MornyeSpacing.minTouchTarget)
                .mornyePressScale(interactionSource)
                .clip(CircleShape)
                .background(bg)
                .semantics { this.contentDescription = contentDescription }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = typography.caption,
            color = fg,
            maxLines = 1,
        )
    }
}
