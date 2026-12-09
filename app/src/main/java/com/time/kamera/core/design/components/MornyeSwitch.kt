package com.time.kamera.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeSpacing

@Composable
fun MornyeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MornyeTheme.colors
    val reducedMotion = MornyeTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }

    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.controlFill,
        animationSpec = MornyeMotion.fast.spec(reducedMotion),
        label = "switchTrackColor",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = MornyeMotion.snappy.spec(reducedMotion),
        label = "switchThumbOffset",
    )

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 52.dp, minHeight = MornyeSpacing.minTouchTarget)
                .mornyePressScale(interactionSource)
                .semantics { this.contentDescription = contentDescription }
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    interactionSource = interactionSource,
                    indication = null,
                    onValueChange = onCheckedChange,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = 51.dp, height = 31.dp)
                    .clip(CircleShape)
                    .background(if (enabled) trackColor else trackColor.copy(alpha = 0.45f))
                    .padding(2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .offset { IntOffset(x = thumbOffset.roundToPx(), y = 0) }
                        .size(27.dp)
                        .shadow(elevation = 3.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(Color.White),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun MornyeSwitchDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(16.dp)) {
            MornyeSwitch(
                checked = true,
                onCheckedChange = {},
                contentDescription = stringResource(R.string.appearance_glass_outlines),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun MornyeSwitchLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.background(Color.White).padding(16.dp)) {
            MornyeSwitch(
                checked = false,
                onCheckedChange = {},
                contentDescription = stringResource(R.string.appearance_glass_outlines),
            )
        }
    }
}
