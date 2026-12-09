package com.time.kamera.core.camera.capabilities

import java.util.Locale

enum class LensFacing {
    BACK,
    FRONT,
    EXTERNAL,
}

enum class CameraAspectRatio(
    val label: String,
    val isCropBased: Boolean = false,
) {
    RATIO_4_3("4:3"),
    RATIO_16_9("16:9"),
    RATIO_1_1("1:1", isCropBased = true),
}

enum class VideoQualityLevel(
    val label: String,
) {
    SD("480p"),
    HD("720p"),
    FHD("1080p"),
    UHD("4K"),
}

data class ZoomLensChip(
    val label: String,
    val zoomRatio: Float,
    val isOpticalOrNative: Boolean,
)

data class PhysicalLensCapability(
    val physicalId: String,
    val focalLengthMm: Float,
    val equivalentZoomFactor: Float,
    val sensorWidthMm: Float? = null,
)

data class OutputFormatCapabilities(
    val supportsJpeg: Boolean,
    val supportsUltraHdrJpegR: Boolean,
    val supportsRawDng: Boolean,
)

data class HighSpeedVideoProfile(
    val width: Int,
    val height: Int,
    val minFps: Int,
    val maxFps: Int,
) {
    val summary: String
        get() = "${width}x$height@$minFps-${maxFps}fps"
}

data class VideoCapabilitiesInfo(
    val supportedQualities: List<VideoQualityLevel>,
    val aeFpsRanges: List<IntRange>,
    val highSpeedProfiles: List<HighSpeedVideoProfile>,
    val supportsVideoStabilization: Boolean,
    val videoStabilizationModes: List<String>,
    val supportsHdr10Bit: Boolean,
    val supportedDynamicRanges: List<String>,
)

data class ExtensionCapabilities(
    val hdr: Boolean = false,
    val night: Boolean = false,
    val bokeh: Boolean = false,
    val faceRetouch: Boolean = false,
    val auto: Boolean = false,
) {
    fun enabledNames(): List<String> =
        buildList {
            if (hdr) add("HDR")
            if (night) add("NIGHT")
            if (bokeh) add("BOKEH")
            if (faceRetouch) add("FACE_RETOUCH")
            if (auto) add("AUTO")
        }
}

data class CameraLensCapabilities(
    val cameraId: String,
    val facing: LensFacing,
    val hardwareLevel: String,
    val isLogicalMultiCamera: Boolean,
    val physicalCameraIds: List<String>,
    val physicalLenses: List<PhysicalLensCapability>,
    val minZoomRatio: Float,
    val maxZoomRatio: Float,
    val supportsUltraWideViaZoom: Boolean,
    val zoomChips: List<ZoomLensChip>,
    val hasFlash: Boolean,
    val hasTorch: Boolean,
    val afModes: List<String>,
    val maxAfRegions: Int,
    val maxAeRegions: Int,
    val exposureRange: IntRange,
    val exposureStepEv: Float,
    val outputFormats: OutputFormatCapabilities,
    val video: VideoCapabilitiesInfo,
    val extensions: ExtensionCapabilities,
    val sensorOrientationDegrees: Int,
    val supportedAspectRatios: List<CameraAspectRatio>,
) {
    val supportsExposureCompensation: Boolean
        get() = exposureRange.first < exposureRange.last && exposureStepEv > 0f

    val supportsTapToFocus: Boolean
        get() = maxAfRegions > 0 || maxAeRegions > 0
}

data class DeviceCameraCapabilities(
    val deviceSummary: String,
    val androidSdkInt: Int,
    val cameras: List<CameraLensCapabilities>,
) {
    val defaultBack: CameraLensCapabilities?
        get() = cameras.firstOrNull { it.facing == LensFacing.BACK }

    val defaultFront: CameraLensCapabilities?
        get() = cameras.firstOrNull { it.facing == LensFacing.FRONT }

    val hasBackAndFront: Boolean
        get() = defaultBack != null && defaultFront != null

    fun toDebugReport(): String =
        buildString {
            appendLine("=== KAMERA CAPABILITY REPORT ===")
            appendLine("Device: $deviceSummary")
            appendLine("Android SDK: $androidSdkInt")
            appendLine("Cameras detected: ${cameras.size}")
            appendLine()

            if (cameras.isEmpty()) {
                appendLine("(No cameras reported by CameraX)")
                return@buildString
            }

            cameras.forEachIndexed { index, cam ->
                appendLine("--- Camera #$index [ID=${cam.cameraId}] (${cam.facing}) ---")
                appendLine("Hardware level: ${cam.hardwareLevel}")
                appendLine("Sensor orientation: ${cam.sensorOrientationDegrees} deg")
                appendLine("Logical multi-cam: ${cam.isLogicalMultiCamera}")
                if (cam.physicalCameraIds.isNotEmpty()) {
                    appendLine("Physical IDs: ${cam.physicalCameraIds.joinToString()}")
                }
                if (cam.physicalLenses.isNotEmpty()) {
                    val lensText =
                        cam.physicalLenses.joinToString { lens ->
                            String.format(
                                Locale.US,
                                "id=%s %.2fmm (~%.2fx)",
                                lens.physicalId,
                                lens.focalLengthMm,
                                lens.equivalentZoomFactor,
                            )
                        }
                    appendLine("Physical lenses: $lensText")
                }
                appendLine(
                    String.format(
                        Locale.US,
                        "Zoom range: %.2fx .. %.2fx (ultra-wide<1x=%s)",
                        cam.minZoomRatio,
                        cam.maxZoomRatio,
                        cam.supportsUltraWideViaZoom,
                    ),
                )
                val chipsText = cam.zoomChips.joinToString(" | ") { "${it.label} (${it.zoomRatio}x)" }
                appendLine("Derived zoom chips: ${chipsText.ifEmpty { "none" }}")
                appendLine("Flash/Torch: flash=${cam.hasFlash}, torch=${cam.hasTorch}")
                appendLine("AF modes: ${cam.afModes.joinToString().ifEmpty { "none" }}")
                appendLine("Regions: maxAF=${cam.maxAfRegions}, maxAE=${cam.maxAeRegions}")
                appendLine(
                    String.format(
                        Locale.US,
                        "Exposure comp: [%d..%d] step=%.3f EV",
                        cam.exposureRange.first,
                        cam.exposureRange.last,
                        cam.exposureStepEv,
                    ),
                )
                appendLine(
                    "Formats: JPEG=${cam.outputFormats.supportsJpeg}, " +
                        "UltraHDR(JPEG_R)=${cam.outputFormats.supportsUltraHdrJpegR}, " +
                        "RAW(DNG)=${cam.outputFormats.supportsRawDng}",
                )
                val qualities = cam.video.supportedQualities.joinToString { it.label }.ifEmpty { "none" }
                appendLine("Video qualities: $qualities")
                val fpsText = cam.video.aeFpsRanges.joinToString { "${it.first}-${it.last}" }.ifEmpty { "none" }
                appendLine("AE FPS ranges: $fpsText")
                val highSpeedText = cam.video.highSpeedProfiles.take(8).joinToString { it.summary }.ifEmpty { "none" }
                appendLine("High-speed profiles: $highSpeedText")
                val stabModes = cam.video.videoStabilizationModes.joinToString().ifEmpty { "none" }
                appendLine("Video stabilization: supported=${cam.video.supportsVideoStabilization} [$stabModes]")
                val dynRanges = cam.video.supportedDynamicRanges.joinToString().ifEmpty { "SDR" }
                appendLine("Dynamic ranges: 10bitHDR=${cam.video.supportsHdr10Bit} [$dynRanges]")
                val extNames = cam.extensions.enabledNames().joinToString().ifEmpty { "none" }
                appendLine("CameraX Extensions: $extNames")
                val ratios = cam.supportedAspectRatios.joinToString { it.label }
                appendLine("Aspect ratios: $ratios")
                appendLine()
            }
        }
}
