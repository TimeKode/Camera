package com.time.kamera.core.design.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing

@Composable
fun MornyeSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val reducedMotion = MornyeTheme.reducedMotion
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val outerShape = RoundedCornerShape(MornyeRadii.control)
    val thumbShape = RoundedCornerShape(MornyeRadii.cover)

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(MornyeSpacing.minTouchTarget)
                .clip(outerShape)
                .background(colors.controlFill)
                .padding(MornyeSpacing.xs),
    ) {
        val segmentWidth = maxWidth / options.size
        val targetOffset = segmentWidth * safeIndex
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = MornyeMotion.snappy.spec(reducedMotion),
            label = "segmentedOffset",
        )
        val thumbColor = if (colors.isDark) colors.highest else Color.White
        val thumbShadow =
            Modifier.shadow(
                elevation = 2.dp,
                shape = thumbShape,
                ambientColor = Color.Black.copy(alpha = 0.12f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )

        Box(
            modifier =
                Modifier
                    .offset { IntOffset(x = animatedOffset.roundToPx(), y = 0) }
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .then(thumbShadow)
                    .clip(thumbShape)
                    .background(thumbColor),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                val interactionSource = remember(index) { MutableInteractionSource() }
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .mornyePressScale(interactionSource)
                            .clip(thumbShape)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.RadioButton,
                            ) { onSelect(index) }
                            .padding(horizontal = MornyeSpacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style =
                            typography.subhead.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                        color = if (isSelected) colors.primaryText else colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun MornyeSegmentedControlDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(16.dp)) {
            MornyeSegmentedControl(
                options =
                    listOf(
                        stringResource(R.string.appearance_mode_system),
                        stringResource(R.string.appearance_mode_light),
                        stringResource(R.string.appearance_mode_dark),
                    ),
                selectedIndex = 2,
                onSelect = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2F2F7)
@Composable
private fun MornyeSegmentedControlLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.background(Color(0xFFF2F2F7L)).padding(16.dp)) {
            MornyeSegmentedControl(
                options =
                    listOf(
                        stringResource(R.string.appearance_mode_system),
                        stringResource(R.string.appearance_mode_light),
                        stringResource(R.string.appearance_mode_dark),
                    ),
                selectedIndex = 1,
                onSelect = {},
            )
        }
    }
}
