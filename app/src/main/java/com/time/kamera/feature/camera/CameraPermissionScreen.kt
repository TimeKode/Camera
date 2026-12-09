package com.time.kamera.feature.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun CameraPermissionScreen(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val backdropHaze = rememberHazeState()
    val primaryInteraction = remember { MutableInteractionSource() }
    val settingsInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(backdropHaze)
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color(0xFF000000L),
                                    Color(0xFF141418L),
                                    Color(0xFF000000L),
                                ),
                        ),
                    ),
        )

        MornyeGlass(
            radius = MornyeRadii.settingsGroup,
            strong = true,
            hazeState = backdropHaze,
            modifier =
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(horizontal = MornyeSpacing.xl),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(MornyeSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MornyeSpacing.lg),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(colors.cameraAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = colors.cameraAccent,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MornyeSpacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.permission_camera_title),
                        style = typography.title,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text =
                            stringResource(
                                if (permanentlyDenied) {
                                    R.string.permission_camera_denied_body
                                } else {
                                    R.string.permission_camera_rationale
                                },
                            ),
                        style = typography.subhead,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = MornyeSpacing.minTouchTarget)
                            .mornyePressScale(primaryInteraction)
                            .clip(RoundedCornerShape(MornyeRadii.control))
                            .background(colors.cameraAccent)
                            .clickable(
                                interactionSource = primaryInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = if (permanentlyDenied) onOpenAppSettings else onRequestPermission,
                            )
                            .padding(horizontal = MornyeSpacing.lg, vertical = MornyeSpacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text =
                            stringResource(
                                if (permanentlyDenied) {
                                    R.string.permission_open_settings
                                } else {
                                    R.string.permission_allow_camera
                                },
                            ),
                        style = typography.body.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onCameraAccent,
                    )
                }

                if (!permanentlyDenied) {
                    Box(
                        modifier =
                            Modifier
                                .defaultMinSize(minHeight = MornyeSpacing.minTouchTarget)
                                .mornyePressScale(settingsInteraction)
                                .clip(RoundedCornerShape(MornyeRadii.control))
                                .clickable(
                                    interactionSource = settingsInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onOpenAppSettings,
                                )
                                .padding(horizontal = MornyeSpacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.permission_open_settings),
                                style = typography.footnote,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun CameraPermissionPreview() {
    MornyeTheme(darkTheme = true) {
        CameraPermissionScreen(
            permanentlyDenied = false,
            onRequestPermission = {},
            onOpenAppSettings = {},
        )
    }
}
