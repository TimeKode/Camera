package com.time.kamera.core.camera.capabilities

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.params.StreamConfigurationMap
import android.os.Build
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.ImageCapture
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Quality
import androidx.camera.video.Recorder
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class CameraCapabilitiesInspector(
    private val context: Context,
) {
    private val appContext = context.applicationContext

    @OptIn(ExperimentalCamera2Interop::class)
    suspend fun inspect(cameraProvider: ProcessCameraProvider): DeviceCameraCapabilities {
        val extensionsManager =
            runCatching {
                ExtensionsManager.getInstanceAsync(appContext, cameraProvider).awaitOnMain(appContext)
            }.getOrNull()

        return withContext(Dispatchers.Default) {
            val cameraManager = appContext.getSystemService(CameraManager::class.java)
            val snapshots =
                cameraProvider.availableCameraInfos.mapNotNull { cameraInfo ->
                    runCatching {
                        extractSnapshot(
                            cameraInfo = cameraInfo,
                            cameraManager = cameraManager,
                            extensionsManager = extensionsManager,
                        )
                    }.getOrNull()
                }
            val mapped = snapshots.map(CameraCapabilitiesMapper::map)
            DeviceCameraCapabilities(
                deviceSummary = "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})",
                androidSdkInt = Build.VERSION.SDK_INT,
                cameras = mapped,
            )
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun extractSnapshot(
        cameraInfo: CameraInfo,
        cameraManager: CameraManager?,
        extensionsManager: ExtensionsManager?,
    ): RawCameraCharacteristicsSnapshot {
        val camera2Info = Camera2CameraInfo.from(cameraInfo)
        val cameraId = camera2Info.cameraId
        val chars = runCatching { cameraManager?.getCameraCharacteristics(cameraId) }.getOrNull()

        val facing =
            when (cameraInfo.lensFacing) {
                CameraSelector.LENS_FACING_FRONT -> LensFacing.FRONT
                CameraSelector.LENS_FACING_BACK -> LensFacing.BACK
                else -> LensFacing.EXTERNAL
            }

        val hardwareLevelCode = chars?.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)
        val requestCapabilities =
            chars?.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toSet().orEmpty()

        val physicalIds =
            runCatching { chars?.physicalCameraIds?.toList().orEmpty() }.getOrDefault(emptyList())
        val physicalLensInfos =
            physicalIds.mapNotNull { pid ->
                val pChars = runCatching { cameraManager?.getCameraCharacteristics(pid) }.getOrNull()
                val focals =
                    pChars
                        ?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                        ?.toList()
                        .orEmpty()
                if (focals.isEmpty()) {
                    null
                } else {
                    val sensorWidth = pChars?.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)?.width
                    RawPhysicalLensInfo(
                        physicalId = pid,
                        focalLengthsMm = focals,
                        sensorWidthMm = sensorWidth,
                    )
                }
            }

        val logicalFocals =
            chars?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.toList().orEmpty()

        val zoomState = cameraInfo.zoomState.value
        val charZoomRange = chars?.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
        val minZoom = zoomState?.minZoomRatio ?: charZoomRange?.lower ?: 1.0f
        val maxZoom = zoomState?.maxZoomRatio ?: charZoomRange?.upper ?: 1.0f

        val afModes = chars?.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)?.toList().orEmpty()
        val maxAfRegions = chars?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0
        val maxAeRegions = chars?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0

        val exposureState = cameraInfo.exposureState
        val expRange = exposureState.exposureCompensationRange
        val expStep = exposureState.exposureCompensationStep.toFloat()

        val streamConfigMap = chars?.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val jpegSizes =
            streamConfigMap
                ?.getOutputSizes(ImageFormat.JPEG)
                ?.map { RawSize(it.width, it.height) }
                .orEmpty()

        val imageCaptureCaps = runCatching { ImageCapture.getImageCaptureCapabilities(cameraInfo) }.getOrNull()
        val supportedImageFormats = imageCaptureCaps?.supportedOutputFormats.orEmpty()

        val supportsJpeg =
            ImageCapture.OUTPUT_FORMAT_JPEG in supportedImageFormats || jpegSizes.isNotEmpty()
        val supportsUltraHdr =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                isUltraHdrSupportedApi34(supportedImageFormats, streamConfigMap)
        val supportsRaw =
            ImageCapture.OUTPUT_FORMAT_RAW in supportedImageFormats ||
                (streamConfigMap?.isOutputSupportedFor(ImageFormat.RAW_SENSOR) == true)

        val videoCaps = runCatching { Recorder.getVideoCapabilities(cameraInfo) }.getOrNull()
        val sdrQualities =
            videoCaps
                ?.getSupportedQualities(DynamicRange.SDR)
                .orEmpty()
                .mapNotNull(::mapQuality)
        val dynamicRanges = videoCaps?.supportedDynamicRanges.orEmpty()
        val supportsHdr10 = dynamicRanges.any { it.bitDepth == DynamicRange.BIT_DEPTH_10_BIT }
        val dynamicRangeNames = dynamicRanges.map(::formatDynamicRange)
        val isVideoStabCameraX = videoCaps?.isStabilizationSupported == true

        val aeFpsRanges =
            chars
                ?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                ?.map { it.lower..it.upper }
                .orEmpty()

        val highSpeedProfiles = extractHighSpeedProfiles(streamConfigMap)
        val videoStabCodes =
            chars?.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)?.toList().orEmpty()

        val extensions = inspectExtensions(extensionsManager, facing)

        return RawCameraCharacteristicsSnapshot(
            cameraId = cameraId,
            facing = facing,
            hardwareLevelCode = hardwareLevelCode,
            requestCapabilities = requestCapabilities,
            physicalCameraIds = physicalIds,
            physicalLensInfos = physicalLensInfos,
            logicalFocalLengthsMm = logicalFocals,
            minZoomRatio = minZoom,
            maxZoomRatio = maxZoom,
            hasFlashUnit = cameraInfo.hasFlashUnit(),
            afModeCodes = afModes,
            maxAfRegions = maxAfRegions,
            maxAeRegions = maxAeRegions,
            exposureMinIndex = expRange.lower,
            exposureMaxIndex = expRange.upper,
            exposureStepEv = expStep,
            supportsJpegOutput = supportsJpeg,
            supportsUltraHdrOutput = supportsUltraHdr,
            supportsRawOutput = supportsRaw,
            supportedJpegSizes = jpegSizes,
            supportedVideoQualities = sdrQualities,
            aeFpsRanges = aeFpsRanges,
            highSpeedProfiles = highSpeedProfiles,
            videoStabilizationModeCodes = videoStabCodes,
            isVideoStabilizationSupportedByCameraX = isVideoStabCameraX,
            supportedDynamicRanges = dynamicRangeNames,
            supportsHdr10Bit = supportsHdr10,
            extensions = extensions,
            sensorOrientationDegrees = cameraInfo.sensorRotationDegrees,
        )
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun isUltraHdrSupportedApi34(
        supportedImageFormats: Set<Int>,
        streamConfigMap: StreamConfigurationMap?,
    ): Boolean =
        ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR in supportedImageFormats ||
            (streamConfigMap?.isOutputSupportedFor(ImageFormat.JPEG_R) == true)

    private fun extractHighSpeedProfiles(streamConfigMap: StreamConfigurationMap?): List<HighSpeedVideoProfile> {
        if (streamConfigMap == null) return emptyList()
        val sizes = runCatching { streamConfigMap.highSpeedVideoSizes }.getOrNull().orEmpty()
        val profiles = mutableListOf<HighSpeedVideoProfile>()
        sizes.forEach { size ->
            val ranges = runCatching { streamConfigMap.getHighSpeedVideoFpsRangesFor(size) }.getOrNull().orEmpty()
            ranges.forEach { range ->
                profiles +=
                    HighSpeedVideoProfile(
                        width = size.width,
                        height = size.height,
                        minFps = range.lower,
                        maxFps = range.upper,
                    )
            }
        }
        return profiles
    }

    private fun inspectExtensions(
        extensionsManager: ExtensionsManager?,
        facing: LensFacing,
    ): ExtensionCapabilities {
        if (extensionsManager == null) return ExtensionCapabilities()
        val selector =
            when (facing) {
                LensFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                LensFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                LensFacing.EXTERNAL -> return ExtensionCapabilities()
            }

        fun isAvail(mode: Int): Boolean =
            runCatching { extensionsManager.isExtensionAvailable(selector, mode) }.getOrDefault(false)

        return ExtensionCapabilities(
            hdr = isAvail(ExtensionMode.HDR),
            night = isAvail(ExtensionMode.NIGHT),
            bokeh = isAvail(ExtensionMode.BOKEH),
            faceRetouch = isAvail(ExtensionMode.FACE_RETOUCH),
            auto = isAvail(ExtensionMode.AUTO),
        )
    }

    private fun mapQuality(quality: Quality): VideoQualityLevel? =
        when (quality) {
            Quality.SD -> VideoQualityLevel.SD
            Quality.HD -> VideoQualityLevel.HD
            Quality.FHD -> VideoQualityLevel.FHD
            Quality.UHD -> VideoQualityLevel.UHD
            else -> null
        }

    private fun formatDynamicRange(range: DynamicRange): String {
        val encoding =
            when (range.encoding) {
                DynamicRange.ENCODING_SDR -> "SDR"
                DynamicRange.ENCODING_HLG -> "HLG"
                DynamicRange.ENCODING_HDR10 -> "HDR10"
                DynamicRange.ENCODING_HDR10_PLUS -> "HDR10+"
                DynamicRange.ENCODING_DOLBY_VISION -> "DOLBY_VISION"
                else -> "ENC_${range.encoding}"
            }
        val bits = if (range.bitDepth == DynamicRange.BIT_DEPTH_10_BIT) "10bit" else "8bit"
        return "$encoding-$bits"
    }
}

internal suspend fun <T> ListenableFuture<T>.awaitOnMain(context: Context): T =
    suspendCancellableCoroutine { continuation ->
        addListener(
            {
                try {
                    continuation.resume(get())
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        continuation.invokeOnCancellation { cancel(true) }
    }
