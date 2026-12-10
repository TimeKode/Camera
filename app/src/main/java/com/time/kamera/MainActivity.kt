package com.time.kamera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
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
import com.time.kamera.feature.camera.CameraViewModel
import com.time.kamera.feature.photo.ui.PhotoModeScreen
import com.time.kamera.feature.settings.AppearanceSettingsScreen
import com.time.kamera.feature.settings.AppearanceViewModel
import com.time.kamera.feature.settings.CapabilityDebugScreen
import com.time.kamera.feature.settings.ThemeMode
import com.time.kamera.feature.video.logic.CameraCaptureMode

private enum class AppRoute {
    CAMERA,
    SETTINGS,
    GALLERY,
    CAPABILITY_DEBUG,
}

class MainActivity : ComponentActivity() {
    private var volumeShutterHandler: ((KeyEvent) -> Boolean)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            KameraRoot(
                activity = this,
                onRegisterVolumeHandler = { handler -> volumeShutterHandler = handler },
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

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent?,
    ): Boolean {
        val handled = event?.let { volumeShutterHandler?.invoke(it) } ?: false
        return if (handled) true else super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent?,
    ): Boolean {
        val handled = event?.let { volumeShutterHandler?.invoke(it) } ?: false
        return if (handled) true else super.onKeyUp(keyCode, event)
    }
}

@Composable
private fun KameraRoot(
    activity: ComponentActivity,
    onRegisterVolumeHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    onUpdateSystemBars: (Boolean) -> Unit,
    appearanceViewModel: AppearanceViewModel = viewModel(),
    cameraViewModel: CameraViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appearanceSettings by appearanceViewModel.settings.collectAsStateWithLifecycle()
    val cameraUiState by cameraViewModel.uiState.collectAsStateWithLifecycle()
    val photoOverlay by cameraViewModel.photoOverlay.collectAsStateWithLifecycle()
    val photoPrefs by cameraViewModel.photoPreferences.collectAsStateWithLifecycle()
    val deviceCapabilities by cameraViewModel.deviceCapabilities.collectAsStateWithLifecycle()

    var route by rememberSaveable { mutableStateOf(AppRoute.CAMERA) }
    var hasCameraPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasAudioPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasRequestedPermissionOnce by rememberSaveable { mutableStateOf(false) }
    var hasRequestedAudioOnce by rememberSaveable { mutableStateOf(false) }
    var pendingRecordAfterAudio by rememberSaveable { mutableStateOf(false) }

    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasRequestedPermissionOnce = true
            hasCameraPermission = granted
        }

    val audioPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasRequestedAudioOnce = true
            hasAudioPermission = granted
            if (pendingRecordAfterAudio) {
                pendingRecordAfterAudio = false
                cameraViewModel.onShutterPressed(recordAudioAllowed = granted)
            }
        }

    fun handleShutterOrRecord() {
        val needsAudio =
            cameraUiState.captureMode == CameraCaptureMode.VIDEO ||
                cameraUiState.captureMode == CameraCaptureMode.SLO_MO
        if (needsAudio &&
            !cameraUiState.recordingSession.isActive &&
            !hasAudioPermission &&
            !hasRequestedAudioOnce
        ) {
            pendingRecordAfterAudio = true
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            cameraViewModel.onShutterPressed(recordAudioAllowed = hasAudioPermission)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasCameraPermission =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    hasAudioPermission =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    cameraViewModel.refreshLatestThumbnail()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep screen awake during active video / slo-mo / time-lapse recording
    DisposableEffect(cameraUiState.recordingSession.isActive) {
        if (cameraUiState.recordingSession.isActive) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(route, hasCameraPermission, cameraUiState.captureMode, hasAudioPermission) {
        if (route == AppRoute.CAMERA && hasCameraPermission) {
            var volumeBurstActive = false
            onRegisterVolumeHandler { event ->
                val isVolumeKey =
                    event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                        event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                if (!isVolumeKey) return@onRegisterVolumeHandler false
                val isPhoto = cameraUiState.captureMode == CameraCaptureMode.PHOTO
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            volumeBurstActive = false
                        } else if (isPhoto && event.repeatCount >= 4 && !volumeBurstActive) {
                            volumeBurstActive = true
                            cameraViewModel.startBurst()
                        }
                        true
                    }

                    KeyEvent.ACTION_UP -> {
                        if (volumeBurstActive) {
                            volumeBurstActive = false
                            cameraViewModel.stopBurst()
                        } else {
                            handleShutterOrRecord()
                        }
                        true
                    }

                    else -> false
                }
            }
        } else {
            onRegisterVolumeHandler(null)
        }
        onDispose { onRegisterVolumeHandler(null) }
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
    val effectiveDark = if (route == AppRoute.CAMERA) true else settingsDark

    LaunchedEffect(effectiveDark) {
        onUpdateSystemBars(effectiveDark)
    }

    BackHandler(enabled = route != AppRoute.CAMERA) {
        route =
            when (route) {
                AppRoute.CAPABILITY_DEBUG -> AppRoute.SETTINGS
                AppRoute.GALLERY -> AppRoute.SETTINGS
                AppRoute.SETTINGS -> AppRoute.CAMERA
                AppRoute.CAMERA -> AppRoute.CAMERA
            }
    }

    MornyeTheme(
        darkTheme = effectiveDark,
        accent = appearanceSettings.accent,
        glassConfig = appearanceSettings.toGlassConfig(),
        useSystemFont = appearanceSettings.useSystemFont,
    ) {
        when (route) {
            AppRoute.CAMERA -> {
                if (hasCameraPermission) {
                    PhotoModeScreen(
                        uiState = cameraUiState,
                        overlayState = photoOverlay,
                        preferences = photoPrefs,
                        hasAudioPermission = hasAudioPermission,
                        onInitialize = cameraViewModel::initializeCamera,
                        onBindPreview = cameraViewModel::bindPreview,
                        onUnbindPreview = cameraViewModel::unbindPreview,
                        onTargetRotationChanged = cameraViewModel::setTargetRotation,
                        onSelectCaptureMode = { mode ->
                            cameraViewModel.setCaptureMode(mode)
                            if ((mode == CameraCaptureMode.VIDEO || mode == CameraCaptureMode.SLO_MO) &&
                                !hasAudioPermission &&
                                !hasRequestedAudioOnce
                            ) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSwitchCamera = cameraViewModel::switchCamera,
                        onZoomChange = cameraViewModel::setZoomRatio,
                        onZoomDialOpenChange = cameraViewModel::setZoomDialOpen,
                        onToggleTorch = cameraViewModel::toggleTorch,
                        onCycleFlash = cameraViewModel::cycleFlashMode,
                        onToggleNight = cameraViewModel::toggleNightMode,
                        onToggleHdr = cameraViewModel::toggleHdrMode,
                        onCycleTimer = cameraViewModel::cycleTimerOption,
                        onCancelTimer = cameraViewModel::cancelTimer,
                        onCycleAspectRatio = cameraViewModel::cycleAspectRatio,
                        onCycleVideoQuality = cameraViewModel::cycleVideoQuality,
                        onCycleVideoFps = cameraViewModel::cycleVideoFps,
                        onCycleSlowMoProfile = cameraViewModel::cycleSlowMoProfile,
                        onCycleTimeLapseInterval = cameraViewModel::cycleTimeLapseInterval,
                        onToggleVideoStabilization = cameraViewModel::toggleVideoStabilization,
                        onToggleVideoHdr10 = cameraViewModel::toggleVideoHdr10Bit,
                        onToggleRecordingMute = {
                            if (!hasAudioPermission) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                cameraViewModel.onToggleRecordingMute()
                            }
                        },
                        onTogglePauseRecording = cameraViewModel::onTogglePauseRecording,
                        onTakeVideoSnapshot = cameraViewModel::onTakeVideoSnapshot,
                        onToggleDrawer = cameraViewModel::toggleExtraControls,
                        onToggleGrid = { cameraViewModel.setGridEnabled(!photoPrefs.gridEnabled) },
                        onToggleLevel = { cameraViewModel.setLevelEnabled(!photoPrefs.levelEnabled) },
                        onToggleMirrorFront = {
                            cameraViewModel.setMirrorFrontCamera(!photoPrefs.mirrorFrontCamera)
                        },
                        onToggleUltraHdr = { cameraViewModel.setUltraHdrEnabled(!photoPrefs.ultraHdrEnabled) },
                        onToggleShutterSound = {
                            cameraViewModel.setShutterSoundEnabled(!photoPrefs.shutterSoundEnabled)
                        },
                        onViewfinderTap = cameraViewModel::onViewfinderTap,
                        onViewfinderLongPress = cameraViewModel::onViewfinderLongPress,
                        onExposureDrag = cameraViewModel::onExposureDrag,
                        onUnlockAeAf = cameraViewModel::unlockAeAf,
                        onShutterTap = ::handleShutterOrRecord,
                        onBurstStart = cameraViewModel::startBurst,
                        onBurstStop = cameraViewModel::stopBurst,
                        onOpenSettings = { route = AppRoute.SETTINGS },
                        onOpenLastPhoto = {
                            photoOverlay.lastPhotoUri?.let { uri ->
                                openMediaInGallery(activity, uri, photoOverlay.lastMediaIsVideo)
                            }
                        },
                        onDismissError = cameraViewModel::clearError,
                    )
                } else {
                    CameraPermissionScreen(
                        permanentlyDenied = permanentlyDenied,
                        onRequestPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        onOpenAppSettings = { openAppSettings(activity) },
                    )
                }
            }

            AppRoute.SETTINGS -> {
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
                        onBack = { route = AppRoute.CAMERA },
                        onOpenGallery = { route = AppRoute.GALLERY },
                        onOpenCapabilityDebug = { route = AppRoute.CAPABILITY_DEBUG },
                    )
                }
            }

            AppRoute.GALLERY -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                ) {
                    DesignGalleryScreen(
                        onBack = { route = AppRoute.SETTINGS },
                    )
                }
            }

            AppRoute.CAPABILITY_DEBUG -> {
                CapabilityDebugScreen(
                    capabilities = deviceCapabilities,
                    onBack = { route = AppRoute.SETTINGS },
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

private fun openMediaInGallery(
    activity: ComponentActivity,
    uri: Uri,
    isVideo: Boolean,
) {
    val mimeType = if (isVideo) "video/*" else "image/*"
    val intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    runCatching { activity.startActivity(intent) }
}
