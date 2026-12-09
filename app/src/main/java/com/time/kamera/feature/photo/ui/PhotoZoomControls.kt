package com.time.kamera.feature.photo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.camera.capabilities.ZoomLensChip
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassPreset
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeSpacing
import com.time.kamera.feature.photo.logic.ZoomRampMath

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ZoomLensChipsBar(
    chips: List<ZoomLensChip>,
    currentZoom: Float,
    iconRotationDegrees: Float,
    onSelectChipZoom: (Float) -> Unit,
    onLongPressOpenDial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (chips.size <= 1) return
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val activeIdx = ZoomRampMath.findActiveChipIndex(currentZoom, chips)

    MornyeGlass(
        radius = 28.dp,
        tintOpacity = MornyeGlassPreset.NAVIGATION.opacity(isDark = true),
        enableBackdropBlur = false,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = MornyeSpacing.xs, vertical = MornyeSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            chips.forEachIndexed { index, chip ->
                val isActive = index == activeIdx
                val interactionSource = remember(chip.label) { MutableInteractionSource() }
                val text =
                    if (isActive) {
                        ZoomRampMath.formatActiveZoomLabel(currentZoom)
                    } else {
                        ZoomRampMath.formatInactiveChipLabel(chip)
                    }
                val cd = stringResource(R.string.cd_zoom_chip, chip.label)
                val bg = if (isActive) Color.Black.copy(alpha = 0.55f) else Color.Transparent

                Box(
                    modifier =
                        Modifier
                            .size(if (isActive) 44.dp else 40.dp)
                            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                            .mornyePressScale(interactionSource)
                            .clip(CircleShape)
                            .background(bg)
                            .semantics { contentDescription = cd }
                            .combinedClickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Button,
                                onClick = { onSelectChipZoom(chip.zoomRatio) },
                                onLongClick = onLongPressOpenDial,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        style = typography.caption.copy(fontWeight = FontWeight.Bold),
                        color = if (isActive) colors.cameraAccent else Color.White,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
                    )
                }
            }
        }
    }
}

@Composable
fun ZoomDialControl(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    var widthPx by remember { mutableFloatStateOf(1f) }
    val progress = ZoomRampMath.zoomToDialProgress(currentZoom, minZoom, maxZoom)
    val cd = stringResource(R.string.cd_zoom_dial)

    val dragMod =
        Modifier.pointerInput(minZoom, maxZoom) {
            detectHorizontalDragGestures(
                onDragEnd = { onDismiss() },
                onDragCancel = { onDismiss() },
            ) { change, dragAmount ->
                change.consume()
                val currentP = ZoomRampMath.zoomToDialProgress(currentZoom, minZoom, maxZoom)
                val nextP = (currentP - (dragAmount / widthPx) * 0.9f).coerceIn(0f, 1f)
                onZoomChange(ZoomRampMath.dialProgressToZoom(nextP, minZoom, maxZoom))
            }
        }

    MornyeGlass(
        radius = 28.dp,
        strong = true,
        enableBackdropBlur = false,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = MornyeSpacing.xl),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .semantics { contentDescription = cd }
                    .then(dragMod)
                    .padding(horizontal = MornyeSpacing.lg, vertical = MornyeSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
        ) {
            Text(
                text = ZoomRampMath.formatActiveZoomLabel(currentZoom),
                style = typography.subhead.copy(fontWeight = FontWeight.Bold),
                color = colors.cameraAccent,
            )

            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(32.dp),
            ) {
                val centerX = size.width / 2f
                val tickCount = 31
                val spacing = size.width / (tickCount - 1)
                val scrollShift = (progress - 0.5f) * size.width

                for (i in 0 until tickCount) {
                    val x = (i * spacing - scrollShift).mod(size.width)
                    val isMajor = i % 5 == 0
                    val h = if (isMajor) 18.dp.toPx() else 10.dp.toPx()
                    val distRatio = kotlin.math.abs(x - centerX) / (size.width / 2f)
                    val alpha = (1f - distRatio * 0.85f).coerceIn(0.15f, 1f)
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(x, size.height - h),
                        end = Offset(x, size.height),
                        strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                    )
                }

                drawLine(
                    color = colors.cameraAccent,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, size.height),
                    strokeWidth = 2.4.dp.toPx(),
                )
            }
        }
    }
}
