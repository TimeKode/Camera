package com.time.kamera.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.time.kamera.R
import com.time.kamera.core.camera.capabilities.DeviceCameraCapabilities
import com.time.kamera.core.design.components.IconButtonGlass
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import kotlinx.coroutines.delay

@Composable
fun CapabilityDebugScreen(
    capabilities: DeviceCameraCapabilities?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    var copied by remember { mutableStateOf(false) }

    val reportText =
        remember(capabilities) {
            capabilities?.toDebugReport() ?: ""
        }
    val emptyPlaceholder = stringResource(R.string.debug_capabilities_loading)
    val displayText = reportText.ifEmpty { emptyPlaceholder }
    val clipLabel = stringResource(R.string.debug_capabilities_title)

    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000L)
            copied = false
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.settingsPageBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = MornyeSpacing.lg, vertical = MornyeSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButtonGlass(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    enableBackdropBlur = false,
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.debug_capabilities_title),
                    style = typography.title,
                    color = colors.primaryText,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.sm)) {
                IconButtonGlass(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    enableBackdropBlur = false,
                    onClick = onRefresh,
                )
                IconButtonGlass(
                    icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_report),
                    active = copied,
                    enableBackdropBlur = false,
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(ClipData.newPlainText(clipLabel, displayText))
                        copied = true
                    },
                )
            }
        }

        if (copied) {
            Text(
                text = stringResource(R.string.debug_capabilities_copied),
                style = typography.footnote,
                color = colors.accent,
            )
        }

        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MornyeRadii.card))
                    .background(colors.settingsGroup)
                    .verticalScroll(rememberScrollState())
                    .padding(MornyeSpacing.lg),
        ) {
            SelectionContainer {
                Text(
                    text = displayText,
                    style =
                        typography.footnote.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        ),
                    color = colors.primaryText,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CapabilityDebugPreview() {
    MornyeTheme(darkTheme = true) {
        CapabilityDebugScreen(
            capabilities =
                DeviceCameraCapabilities(
                    deviceSummary = "Preview Phone",
                    androidSdkInt = 35,
                    cameras = emptyList(),
                ),
            onBack = {},
            onRefresh = {},
        )
    }
}
