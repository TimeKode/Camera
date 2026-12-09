package com.time.kamera.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeSpacing

@Composable
fun MornyeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    val colors = MornyeTheme.colors
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var widthPx by remember { mutableFloatStateOf(1f) }

    fun updateFromX(x: Float) {
        val normalized = (x / widthPx).coerceIn(0f, 1f)
        onValueChange(valueRange.start + normalized * span)
    }

    val sliderSemantics =
        Modifier.semantics {
            this.contentDescription = contentDescription
            progressBarRangeInfo = ProgressBarRangeInfo(current = value, range = valueRange)
            setProgress { target ->
                onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                true
            }
        }
    val tapModifier =
        Modifier.pointerInput(valueRange) {
            detectTapGestures { offset -> updateFromX(offset.x) }
        }
    val dragModifier =
        Modifier.pointerInput(valueRange) {
            detectHorizontalDragGestures { change, _ ->
                change.consume()
                updateFromX(change.position.x)
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(MornyeSpacing.minTouchTarget)
                .onSizeChanged { size -> widthPx = size.width.toFloat().coerceAtLeast(1f) }
                .then(sliderSemantics)
                .then(tapModifier)
                .then(dragModifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(28.dp),
        ) {
            val thumbRadius = 13.dp.toPx()
            val trackHeight = 6.dp.toPx()
            val trackStart = thumbRadius
            val trackEnd = (size.width - thumbRadius).coerceAtLeast(trackStart)
            val trackWidth = trackEnd - trackStart
            val centerY = size.height / 2f
            val activeWidth = trackWidth * fraction

            drawRoundRect(
                color = colors.controlFill,
                topLeft = Offset(trackStart, centerY - trackHeight / 2f),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )

            drawRoundRect(
                color = colors.accent,
                topLeft = Offset(trackStart, centerY - trackHeight / 2f),
                size = Size(activeWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )

            val thumbCenter = Offset(trackStart + activeWidth, centerY)
            drawCircle(
                color = Color.Black.copy(alpha = 0.16f),
                radius = thumbRadius + 1.dp.toPx(),
                center = thumbCenter + Offset(0f, 1.5.dp.toPx()),
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = thumbCenter,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun MornyeSliderDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(16.dp)) {
            MornyeSlider(
                value = 0.75f,
                onValueChange = {},
                contentDescription = stringResource(R.string.appearance_glass_clarity),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun MornyeSliderLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.background(Color.White).padding(16.dp)) {
            MornyeSlider(
                value = 0.45f,
                onValueChange = {},
                contentDescription = stringResource(R.string.appearance_glass_clarity),
            )
        }
    }
}
