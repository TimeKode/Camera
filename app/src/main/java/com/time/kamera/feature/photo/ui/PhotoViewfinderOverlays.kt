package com.time.kamera.feature.photo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.time.kamera.R
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import com.time.kamera.feature.photo.hardware.HorizonLevelReading
import com.time.kamera.feature.photo.logic.FocusReticleUiState
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GridOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.28f)
        val strokeWidth = 0.75.dp.toPx()
        val thirdW = size.width / 3f
        val thirdH = size.height / 3f

        drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth)
        drawLine(lineColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth)
        drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth)
        drawLine(lineColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth)
    }
}

@Composable
fun HorizonLevelOverlay(
    reading: HorizonLevelReading,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled || !reading.isSensorAvailable || !reading.isNearHorizontal) return
    val accent = MornyeTheme.colors.cameraAccent
    val lineColor = if (reading.isLevel) accent else Color.White.copy(alpha = 0.78f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val strokePx = if (reading.isLevel) 1.8.dp.toPx() else 1.2.dp.toPx()
        val outerTickHalf = 14.dp.toPx()
        val gap = 22.dp.toPx()
        val barHalf = 36.dp.toPx()

        // Fixed outer horizontal reference ticks (iOS split-line style)
        drawLine(
            color = lineColor.copy(alpha = 0.65f),
            start = Offset(cx - barHalf - gap - outerTickHalf, cy),
            end = Offset(cx - barHalf - gap, cy),
            strokeWidth = strokePx,
        )
        drawLine(
            color = lineColor.copy(alpha = 0.65f),
            start = Offset(cx + barHalf + gap, cy),
            end = Offset(cx + barHalf + gap + outerTickHalf, cy),
            strokeWidth = strokePx,
        )

        // Rotating center bar
        val rad = Math.toRadians(if (reading.isLevel) 0.0 else reading.rollDegrees.toDouble())
        val dx = (barHalf * cos(rad)).toFloat()
        val dy = (barHalf * sin(rad)).toFloat()
        drawLine(
            color = lineColor,
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = strokePx,
        )
    }
}

@Composable
fun FocusReticleOverlay(
    reticle: FocusReticleUiState,
    containerSize: IntSize,
    onExposureDrag: (dragDeltaY: Float, sliderHeightPx: Float) -> Unit,
    onUnlockAeAf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val reducedMotion = MornyeTheme.reducedMotion
    val density = LocalDensity.current

    var targetScale by remember(reticle.interactionId) { mutableFloatStateOf(1.32f) }
    LaunchedEffect(reticle.interactionId) {
        targetScale = 1.0f
    }
    val reticleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "focusReticleScale",
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (reticle.isAeAfLocked) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = MornyeSpacing.md)
                        .clip(RoundedCornerShape(MornyeRadii.badge))
                        .background(colors.cameraAccent)
                        .clickable(onClick = onUnlockAeAf)
                        .padding(horizontal = MornyeSpacing.sm, vertical = MornyeSpacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.photo_ae_af_lock),
                    style = typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.onCameraAccent,
                )
            }
        }

        AnimatedVisibility(
            visible = reticle.visible && containerSize.width > 0 && containerSize.height > 0,
            enter = fadeIn(animationSpec = MornyeMotion.fast.spec(reducedMotion)),
            exit = fadeOut(animationSpec = MornyeMotion.standard.spec(reducedMotion)),
        ) {
            val boxSizeDp = 76.dp
            val boxSizePx = with(density) { boxSizeDp.toPx() }
            val sliderHeightDp = 128.dp
            val sliderHeightPx = with(density) { sliderHeightDp.toPx() }
            val centerX = (containerSize.width * reticle.normalizedX).roundToInt()
            val centerY = (containerSize.height * reticle.normalizedY).roundToInt()

            val placeSliderLeft = reticle.normalizedX > 0.72f
            val sliderOffsetX =
                if (placeSliderLeft) {
                    centerX - (boxSizePx / 2f).roundToInt() - with(density) { 44.dp.roundToPx() }
                } else {
                    centerX + (boxSizePx / 2f).roundToInt() + with(density) { 8.dp.roundToPx() }
                }

            Box(
                modifier =
                    Modifier
                        .offset {
                            IntOffset(
                                x = centerX - (boxSizePx / 2f).roundToInt(),
                                y = centerY - (boxSizePx / 2f).roundToInt(),
                            )
                        }
                        .size(boxSizeDp)
                        .graphicsLayer {
                            scaleX = reticleScale
                            scaleY = reticleScale
                        },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 1.5.dp.toPx()
                    val tick = 6.dp.toPx()
                    drawRect(
                        color = colors.cameraAccent,
                        style = Stroke(width = stroke),
                    )
                    // iOS-style inward center ticks
                    val midX = size.width / 2f
                    val midY = size.height / 2f
                    drawLine(colors.cameraAccent, Offset(midX, 0f), Offset(midX, tick), stroke)
                    drawLine(colors.cameraAccent, Offset(midX, size.height), Offset(midX, size.height - tick), stroke)
                    drawLine(colors.cameraAccent, Offset(0f, midY), Offset(tick, midY), stroke)
                    drawLine(colors.cameraAccent, Offset(size.width, midY), Offset(size.width - tick, midY), stroke)
                }
            }

            if (reticle.showExposureSlider) {
                val dragMod =
                    Modifier.pointerInput(sliderHeightPx) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            onExposureDrag(dragAmount, sliderHeightPx)
                        }
                    }

                Box(
                    modifier =
                        Modifier
                            .offset {
                                IntOffset(
                                    x = sliderOffsetX,
                                    y = centerY - (sliderHeightPx / 2f).roundToInt(),
                                )
                            }
                            .width(36.dp)
                            .height(sliderHeightDp)
                            .then(dragMod),
                    contentAlignment = Alignment.Center,
                ) {
                    val sunTravelPx = sliderHeightPx - with(density) { 28.dp.toPx() }
                    val sunOffsetY = (0.5f - reticle.exposureFraction) * sunTravelPx
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineX = size.width / 2f
                        drawLine(
                            color = colors.cameraAccent.copy(alpha = 0.72f),
                            start = Offset(lineX, 8.dp.toPx()),
                            end = Offset(lineX, size.height - 8.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = stringResource(R.string.cd_exposure_slider),
                        tint = colors.cameraAccent,
                        modifier =
                            Modifier
                                .offset { IntOffset(0, sunOffsetY.roundToInt()) }
                                .size(22.dp)
                                .background(Color.Black.copy(alpha = 0.45f), shape = RoundedCornerShape(11.dp))
                                .padding(2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TimerCountdownOverlay(
    remainingSeconds: Int,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (remainingSeconds <= 0) return
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onCancel),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MornyeSpacing.sm),
        ) {
            Text(
                text = remainingSeconds.toString(),
                style =
                    typography.largeTitle.copy(
                        fontSize = 96.sp,
                        lineHeight = 104.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                color = Color.White,
            )
            Text(
                text = stringResource(R.string.photo_timer_tap_to_cancel),
                style = typography.footnote,
                color = colors.cameraAccent,
            )
        }
    }
}
