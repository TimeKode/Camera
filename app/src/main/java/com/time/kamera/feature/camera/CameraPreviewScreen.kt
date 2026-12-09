package com.time.kamera.feature.camera

import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.time.kamera.R
import com.time.kamera.core.camera.capabilities.CameraCapabilitiesMapper
import com.time.kamera.core.camera.controller.CameraError
import com.time.kamera.core.camera.controller.CameraUiState
import com.time.kamera.core.design.components.IconButtonGlass
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassPreset
import com.time.kamera.core.design.layout.KameraWindowSizeClass
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import kotlin.math.abs

@Composable
fun CameraPreviewScreen(
    uiState: CameraUiState,
    onInitialize: () -> Unit,
    onBindPreview: (androidx.lifecycle.LifecycleOwner, androidx.camera.core.Preview.SurfaceProvider) -> Unit,
    onUnbindPreview: () -> Unit,
    onSwitchCamera: () -> Unit,
    onSelectZoom: (Float) -> Unit,
    onToggleTorch: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    LaunchedEffect(Unit) {
        onInitialize()
    }

    DisposableEffect(lifecycleOwner, previewView, uiState.isInitialized) {
        val view = previewView
        if (view != null && uiState.isInitialized) {
            onBindPreview(lifecycleOwner, view.surfaceProvider)
        }
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        if (view != null && uiState.isInitialized) {
                            onBindPreview(lifecycleOwner, view.surfaceProvider)
                        }
                    }

                    Lifecycle.Event.ON_STOP -> onUnbindPreview()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onUnbindPreview()
        }
    }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black),
    ) {
        val windowSizeClass = KameraWindowSizeClass.calculate(widthDp = maxWidth, heightDp = maxHeight)

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    previewView = this
                }
            },
            update = { view ->
                if (previewView !== view) {
                    previewView = view
                }
            },
        )

        MinimalCameraOverlay(
            uiState = uiState,
            isWideLayout = windowSizeClass.isWideLayout,
            onSwitchCamera = onSwitchCamera,
            onSelectZoom = onSelectZoom,
            onToggleTorch = onToggleTorch,
            onOpenSettings = onOpenSettings,
            onDismissError = onDismissError,
        )
    }
}

@Composable
private fun MinimalCameraOverlay(
    uiState: CameraUiState,
    isWideLayout: Boolean,
    onSwitchCamera: () -> Unit,
    onSelectZoom: (Float) -> Unit,
    onToggleTorch: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val caps = uiState.activeCapabilities

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(MornyeSpacing.lg),
    ) {
        Row(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MornyeGlass(
                radius = 20.dp,
                tintOpacity = MornyeGlassPreset.CHROME.opacity(isDark = true),
                enableBackdropBlur = false,
            ) {
                Text(
                    text =
                        stringResource(
                            R.string.camera_phase2_status,
                            uiState.facing.name,
                            CameraCapabilitiesMapper.formatZoomChipLabel(uiState.zoomRatio),
                        ),
                    style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                    modifier = Modifier.padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.sm),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.sm)) {
                if (caps?.hasTorch == true) {
                    IconButtonGlass(
                        icon = if (uiState.torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = stringResource(R.string.cd_torch),
                        active = uiState.torchEnabled,
                        useCameraAccent = true,
                        enableBackdropBlur = false,
                        onClick = onToggleTorch,
                    )
                }
                IconButtonGlass(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    enableBackdropBlur = false,
                    onClick = onOpenSettings,
                )
            }
        }

        if (uiState.error != null) {
            CameraErrorBanner(
                error = uiState.error,
                detail = uiState.errorDetail,
                onDismiss = onDismissError,
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
            )
        }

        val controlsAlignment = if (isWideLayout) Alignment.CenterEnd else Alignment.BottomCenter
        if (isWideLayout) {
            Column(
                modifier = Modifier.align(controlsAlignment),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
            ) {
                ZoomChipStrip(
                    uiState = uiState,
                    onSelectZoom = onSelectZoom,
                )
                if (uiState.canSwitchCamera) {
                    IconButtonGlass(
                        icon = Icons.Rounded.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_switch_camera),
                        enableBackdropBlur = false,
                        onClick = onSwitchCamera,
                    )
                }
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .align(controlsAlignment)
                        .padding(bottom = MornyeSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
            ) {
                ZoomChipStrip(
                    uiState = uiState,
                    onSelectZoom = onSelectZoom,
                )
                if (uiState.canSwitchCamera) {
                    IconButtonGlass(
                        icon = Icons.Rounded.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_switch_camera),
                        enableBackdropBlur = false,
                        onClick = onSwitchCamera,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomChipStrip(
    uiState: CameraUiState,
    onSelectZoom: (Float) -> Unit,
) {
    val chips = uiState.activeCapabilities?.zoomChips.orEmpty()
    if (chips.size <= 1) return

    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography

    MornyeGlass(
        radius = 26.dp,
        tintOpacity = MornyeGlassPreset.NAVIGATION.opacity(isDark = true),
        enableBackdropBlur = false,
    ) {
        Row(
            modifier = Modifier.padding(MornyeSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            chips.forEach { chip ->
                val isSelected = abs(uiState.zoomRatio - chip.zoomRatio) < 0.15f
                val interactionSource = remember(chip.label) { MutableInteractionSource() }
                Box(
                    modifier =
                        Modifier
                            .defaultMinSize(
                                minWidth = MornyeSpacing.minTouchTarget,
                                minHeight = MornyeSpacing.minTouchTarget,
                            )
                            .mornyePressScale(interactionSource)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    colors.cameraAccent.copy(alpha = 0.22f)
                                } else {
                                    Color.Transparent
                                },
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Button,
                            ) { onSelectZoom(chip.zoomRatio) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = chip.label,
                        style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSelected) colors.cameraAccent else colors.primaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraErrorBanner(
    error: CameraError,
    detail: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val messageRes =
        when (error) {
            CameraError.CAMERA_IN_USE -> R.string.camera_error_in_use
            CameraError.MAX_CAMERAS_IN_USE -> R.string.camera_error_max_in_use
            CameraError.CAMERA_DISABLED -> R.string.camera_error_disabled
            CameraError.NO_CAMERA_AVAILABLE -> R.string.camera_error_no_camera
            CameraError.BIND_FAILED -> R.string.camera_error_bind_failed
            CameraError.UNKNOWN -> R.string.camera_error_unknown
        }

    MornyeGlass(
        radius = MornyeRadii.card,
        strong = true,
        enableBackdropBlur = false,
        modifier = modifier.padding(horizontal = MornyeSpacing.md),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismiss)
                    .padding(MornyeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
        ) {
            Text(
                text = stringResource(messageRes),
                style = typography.body.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = typography.footnote,
                    color = colors.secondaryText,
                )
            }
        }
    }
}
