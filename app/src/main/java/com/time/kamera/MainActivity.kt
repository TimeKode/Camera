package com.time.kamera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.time.kamera.core.design.gallery.DesignGalleryScreen
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.feature.camera.CameraPermissionScreen
import com.time.kamera.feature.camera.CameraPreviewScreen
import com.time.kamera.feature.camera.CameraViewModel
import com.time.kamera.feature.settings.AppearanceSettingsScreen
import com.time.kamera.feature.settings.AppearanceViewModel
import com.time.kamera.feature.settings.CapabilityDebugScreen
import com.time.kamera.feature.settings.ThemeMode

private enum class Phase2Route {
    CAMERA,
    SETTINGS,
    GALLERY,
    CAPABILITY_DEBUG,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            KameraRoot(
                activity = this,
                onUpdateSystemBars = { isDark ->
                    val style =
                        if (isDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }
}

@Composable
private fun KameraRoot(
    activity: ComponentActivity,
    onUpdateSystemBars: (Boolean) -> Unit,
    appearanceViewModel: AppearanceViewModel = viewModel(),
    cameraViewModel: CameraViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appearanceSettings by appearanceViewModel.settings.collectAsStateWithLifecycle()
    val cameraUiState by cameraViewModel.uiState.collectAsStateWithLifecycle()
    val deviceCapabilities by cameraViewModel.deviceCapabilities.collectAsStateWithLifecycle()

    var route by rememberSaveable { mutableStateOf(Phase2Route.CAMERA) }
    var hasCameraPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasRequestedPermissionOnce by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasRequestedPermissionOnce = true
            hasCameraPermission = granted
        }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasCameraPermission =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permanentlyDenied =
        !hasCameraPermission &&
            hasRequestedPermissionOnce &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)

    val systemDark = isSystemInDarkTheme()
    val settingsDark =
        when (appearanceSettings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    // Viewfinder UI always stays dark; settings & gallery respect user Appearance theme
    val effectiveDark = if (route == Phase2Route.CAMERA) true else settingsDark

    LaunchedEffect(effectiveDark) {
        onUpdateSystemBars(effectiveDark)
    }

    BackHandler(enabled = route != Phase2Route.CAMERA) {
        route =
            when (route) {
                Phase2Route.CAPABILITY_DEBUG -> Phase2Route.SETTINGS
                Phase2Route.GALLERY -> Phase2Route.SETTINGS
                Phase2Route.SETTINGS -> Phase2Route.CAMERA
                Phase2Route.CAMERA -> Phase2Route.CAMERA
            }
    }

    MornyeTheme(
        darkTheme = effectiveDark,
        accent = appearanceSettings.accent,
        glassConfig = appearanceSettings.toGlassConfig(),
        useSystemFont = appearanceSettings.useSystemFont,
    ) {
        when (route) {
            Phase2Route.CAMERA -> {
                if (hasCameraPermission) {
                    CameraPreviewScreen(
                        uiState = cameraUiState,
                        onInitialize = cameraViewModel::initializeCamera,
                        onBindPreview = cameraViewModel::bindPreview,
                        onUnbindPreview = cameraViewModel::unbindPreview,
                        onSwitchCamera = cameraViewModel::switchCamera,
                        onSelectZoom = cameraViewModel::setZoomRatio,
                        onToggleTorch = cameraViewModel::toggleTorch,
                        onOpenSettings = { route = Phase2Route.SETTINGS },
                        onDismissError = cameraViewModel::clearError,
                    )
                } else {
                    CameraPermissionScreen(
                        permanentlyDenied = permanentlyDenied,
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onOpenAppSettings = { openAppSettings(activity) },
                    )
                }
            }

            Phase2Route.SETTINGS -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                ) {
                    AppearanceSettingsScreen(
                        settings = appearanceSettings,
                        onThemeModeChange = appearanceViewModel::setThemeMode,
                        onAccentChange = appearanceViewModel::setAccent,
                        onGlassClarityChange = appearanceViewModel::setGlassClarity,
                        onGlassLevelChange = appearanceViewModel::setGlassLevel,
                        onGlassOutlinesChange = appearanceViewModel::setGlassOutlines,
                        onUseSystemFontChange = appearanceViewModel::setUseSystemFont,
                        onBack = { route = Phase2Route.CAMERA },
                        onOpenGallery = { route = Phase2Route.GALLERY },
                        onOpenCapabilityDebug = { route = Phase2Route.CAPABILITY_DEBUG },
                    )
                }
            }

            Phase2Route.GALLERY -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                ) {
                    DesignGalleryScreen(
                        onBack = { route = Phase2Route.SETTINGS },
                    )
                }
            }

            Phase2Route.CAPABILITY_DEBUG -> {
                CapabilityDebugScreen(
                    capabilities = deviceCapabilities,
                    onBack = { route = Phase2Route.SETTINGS },
                    onRefresh = cameraViewModel::initializeCamera,
                )
            }
        }
    }
}

private fun openAppSettings(activity: ComponentActivity) {
    val intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", activity.packageName, null),
        )
    activity.startActivity(intent)
}
