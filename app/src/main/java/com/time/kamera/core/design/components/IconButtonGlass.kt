package com.time.kamera.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassPreset
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeSpacing
import dev.chrisbanes.haze.HazeState

@Composable
fun IconButtonGlass(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    useCameraAccent: Boolean = false,
    hazeState: HazeState? = null,
    enableBackdropBlur: Boolean = true,
) {
    val colors = MornyeTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val tintColor =
        when {
            active && useCameraAccent -> colors.cameraAccent
            active -> colors.accent
            else -> colors.primaryText
        }

    MornyeGlass(
        radius = 24.dp,
        tintOpacity = MornyeGlassPreset.CHROME.opacity(colors.isDark),
        hazeState = hazeState,
        enableBackdropBlur = enableBackdropBlur,
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(MornyeSpacing.minTouchTarget)
                .mornyePressScale(interactionSource)
                .semantics { this.contentDescription = contentDescription }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun IconButtonGlassDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(16.dp)) {
            IconButtonGlass(
                icon = Icons.Rounded.FlashOn,
                contentDescription = stringResource(R.string.cd_flash),
                onClick = {},
                active = true,
                useCameraAccent = true,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2F2F7)
@Composable
private fun IconButtonGlassLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.background(Color(0xFFF2F2F7L)).padding(16.dp)) {
            IconButtonGlass(
                icon = Icons.Rounded.FlashOn,
                contentDescription = stringResource(R.string.cd_flash),
                onClick = {},
            )
        }
    }
}
