package com.time.kamera.feature.photo.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.components.IconButtonGlass
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PhotoShutterRow(
    thumbnail: Bitmap?,
    canSwitchCamera: Boolean,
    isBurstActive: Boolean,
    burstCount: Int,
    isTimerRunning: Boolean,
    iconRotationDegrees: Float,
    onThumbnailClick: () -> Unit,
    onShutterTap: () -> Unit,
    onBurstStart: () -> Unit,
    onBurstStop: () -> Unit,
    onSwitchCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = MornyeTheme.reducedMotion
    val animatedRotation by animateFloatAsState(
        targetValue = iconRotationDegrees,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "bottomIconRotation",
    )

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = MornyeSpacing.xl),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LastPhotoThumbnailButton(
            thumbnail = thumbnail,
            rotationDegrees = animatedRotation,
            onClick = onThumbnailClick,
        )

        PhotoShutterButton(
            isBurstActive = isBurstActive,
            burstCount = burstCount,
            isTimerRunning = isTimerRunning,
            onTap = onShutterTap,
            onBurstStart = onBurstStart,
            onBurstStop = onBurstStop,
        )

        if (canSwitchCamera) {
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
fun LastPhotoThumbnailButton(
    thumbnail: Bitmap?,
    rotationDegrees: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val cd = stringResource(R.string.cd_last_photo)
    val shape = RoundedCornerShape(MornyeRadii.cover)

    Box(
        modifier =
            modifier
                .size(52.dp)
                .mornyePressScale(interactionSource)
                .graphicsLayer { rotationZ = rotationDegrees }
                .clip(shape)
                .background(Color(0xFF2C2C2EL))
                .border(width = 1.dp, color = Color.White.copy(alpha = 0.28f), shape = shape)
                .semantics { contentDescription = cd }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun PhotoShutterButton(
    isBurstActive: Boolean,
    burstCount: Int,
    isTimerRunning: Boolean,
    onTap: () -> Unit,
    onBurstStart: () -> Unit,
    onBurstStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val reducedMotion = MornyeTheme.reducedMotion
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    val innerScale by animateFloatAsState(
        targetValue = if (isPressed || isBurstActive) 0.86f else 1f,
        animationSpec = MornyeMotion.press.spec(reducedMotion),
        label = "shutterInnerScale",
    )
    val cd = stringResource(R.string.cd_shutter)

    val gestureMod =
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                var burstTriggered = false
                val holdJob =
                    scope.launch {
                        delay(340L)
                        burstTriggered = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBurstStart()
                    }
                waitForUpOrCancellation()
                holdJob.cancel()
                isPressed = false
                if (burstTriggered) {
                    onBurstStop()
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTap()
                }
            }
        }

    Box(
        modifier =
            modifier
                .size(78.dp)
                .clip(CircleShape)
                .border(width = 4.dp, color = Color.White, shape = CircleShape)
                .semantics { contentDescription = cd }
                .then(gestureMod)
                .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        val fill =
            when {
                isBurstActive -> colors.cameraAccent
                isTimerRunning -> Color(0xFFFF453AL)
                else -> Color.White
            }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = innerScale
                        scaleY = innerScale
                    }
                    .clip(CircleShape)
                    .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            if (isBurstActive && burstCount > 0) {
                Text(
                    text = burstCount.toString(),
                    style = typography.title.copy(fontWeight = FontWeight.Bold),
                    color = colors.onCameraAccent,
                )
            }
        }
    }
}
