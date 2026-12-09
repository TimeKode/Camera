package com.time.kamera.core.design.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import dev.chrisbanes.haze.HazeState

@Composable
fun MornyeSheet(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val reducedMotion = MornyeTheme.reducedMotion
    val slideSpec = MornyeMotion.slow.spec<IntOffset>(reducedMotion)
    val fadeSpec = MornyeMotion.fast.spec<Float>(reducedMotion)

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = fadeSpec),
            exit = fadeOut(animationSpec = fadeSpec),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.36f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(animationSpec = slideSpec) { it },
            exit = slideOutVertically(animationSpec = slideSpec) { it },
        ) {
            val topSheetShape =
                RoundedCornerShape(
                    topStart = MornyeRadii.sheet,
                    topEnd = MornyeRadii.sheet,
                )
            MornyeGlass(
                radius = MornyeRadii.sheet,
                strong = true,
                hazeState = hazeState,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(topSheetShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(
                                horizontal = MornyeSpacing.lg,
                                vertical = MornyeSpacing.md,
                            ),
                    verticalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.separator),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            style = typography.title,
                            color = colors.primaryText,
                        )
                        IconButtonGlass(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            onClick = onDismiss,
                            enableBackdropBlur = false,
                        )
                    }
                    content()
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun MornyeSheetDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.height(340.dp).background(Color.Black)) {
            MornyeSheet(
                visible = true,
                title = stringResource(R.string.gallery_sheet_title),
                onDismiss = {},
            ) {
                Text(
                    text = stringResource(R.string.gallery_sheet_body),
                    style = MornyeTheme.typography.subhead,
                    color = MornyeTheme.colors.secondaryText,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2F2F7)
@Composable
private fun MornyeSheetLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.height(340.dp).background(Color(0xFFF2F2F7L))) {
            MornyeSheet(
                visible = true,
                title = stringResource(R.string.gallery_sheet_title),
                onDismiss = {},
            ) {
                Text(
                    text = stringResource(R.string.gallery_sheet_body),
                    style = MornyeTheme.typography.subhead,
                    color = MornyeTheme.colors.secondaryText,
                )
            }
        }
    }
}
