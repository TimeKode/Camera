package com.time.kamera.core.design.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassPreset
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeSpacing
import dev.chrisbanes.haze.HazeState

private data class TabSlotBounds(
    val leftPx: Float,
    val widthPx: Float,
)

@Composable
fun GlassCapsuleTabBar(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    useCameraAccent: Boolean = false,
    hazeState: HazeState? = null,
    enableBackdropBlur: Boolean = true,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val reducedMotion = MornyeTheme.reducedMotion
    val density = LocalDensity.current
    val slots = remember { mutableStateMapOf<Int, TabSlotBounds>() }

    val selectedBounds = slots[selectedIndex]
    val targetOffsetDp = with(density) { (selectedBounds?.leftPx ?: 0f).toDp() }
    val targetWidthDp = with(density) { (selectedBounds?.widthPx ?: 0f).toDp() }

    val animatedOffset by animateDpAsState(
        targetValue = targetOffsetDp,
        animationSpec = MornyeMotion.carry.spec(reducedMotion),
        label = "capsulePillOffset",
    )
    val animatedWidth by animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = MornyeMotion.carry.spec(reducedMotion),
        label = "capsulePillWidth",
    )

    val pillColor =
        if (useCameraAccent) {
            colors.cameraAccent.copy(alpha = 0.22f)
        } else {
            colors.accent.copy(alpha = if (colors.isDark) 0.26f else 0.16f)
        }
    val activeTextColor = if (useCameraAccent) colors.cameraAccent else colors.accent

    MornyeGlass(
        radius = 28.dp,
        modifier = modifier.height(52.dp),
        tintOpacity = MornyeGlassPreset.NAVIGATION.opacity(colors.isDark),
        hazeState = hazeState,
        enableBackdropBlur = enableBackdropBlur,
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier.padding(MornyeSpacing.xs),
        ) {
            if (selectedBounds != null && animatedWidth > 0.dp) {
                Box(
                    modifier =
                        Modifier
                            .offset { IntOffset(x = animatedOffset.roundToPx(), y = 0) }
                            .width(animatedWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(pillColor),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, label ->
                    val isSelected = index == selectedIndex
                    val interactionSource = remember(index) { MutableInteractionSource() }
                    val positionedModifier =
                        Modifier.onGloballyPositioned { coords ->
                            slots[index] =
                                TabSlotBounds(
                                    leftPx = coords.positionInParent().x,
                                    widthPx = coords.size.width.toFloat(),
                                )
                        }
                    val clickModifier =
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(index) }
                    Box(
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = MornyeSpacing.minTouchTarget, minHeight = 44.dp)
                                .fillMaxHeight()
                                .then(positionedModifier)
                                .mornyePressScale(interactionSource)
                                .clip(CircleShape)
                                .semantics { selected = isSelected }
                                .then(clickModifier)
                                .padding(horizontal = MornyeSpacing.lg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style =
                                typography.subhead.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                            color = if (isSelected) activeTextColor else colors.primaryText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun GlassCapsuleTabBarDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(16.dp)) {
            GlassCapsuleTabBar(
                items =
                    listOf(
                        stringResource(R.string.gallery_mode_photo),
                        stringResource(R.string.gallery_mode_video),
                        stringResource(R.string.gallery_mode_portrait),
                    ),
                selectedIndex = 0,
                onSelect = {},
                useCameraAccent = true,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2F2F7)
@Composable
private fun GlassCapsuleTabBarLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.background(Color(0xFFF2F2F7L)).padding(16.dp)) {
            GlassCapsuleTabBar(
                items =
                    listOf(
                        stringResource(R.string.nav_gallery),
                        stringResource(R.string.nav_appearance),
                    ),
                selectedIndex = 1,
                onSelect = {},
            )
        }
    }
}
