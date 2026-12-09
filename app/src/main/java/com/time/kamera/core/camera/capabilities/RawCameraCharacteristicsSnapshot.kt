package com.time.kamera.core.camera.capabilities

data class RawPhysicalLensInfo(
    val physicalId: String,
    val focalLengthsMm: List<Float>,
    val sensorWidthMm: Float? = null,
)

data class RawSize(
    val width: Int,
    val height: Int,
)

data class RawCameraCharacteristicsSnapshot(
    val cameraId: String,
    val facing: LensFacing,
    val hardwareLevelCode: Int?,
    val requestCapabilities: Set<Int>,
    val physicalCameraIds: List<String>,
    val physicalLensInfos: List<RawPhysicalLensInfo>,
    val logicalFocalLengthsMm: List<Float>,
    val minZoomRatio: Float,
    val maxZoomRatio: Float,
    val hasFlashUnit: Boolean,
    val afModeCodes: List<Int>,
    val maxAfRegions: Int,
    val maxAeRegions: Int,
    val exposureMinIndex: Int,
    val exposureMaxIndex: Int,
    val exposureStepEv: Float,
    val supportsJpegOutput: Boolean,
    val supportsUltraHdrOutput: Boolean,
    val supportsRawOutput: Boolean,
    val supportedJpegSizes: List<RawSize>,
    val supportedVideoQualities: List<VideoQualityLevel>,
    val aeFpsRanges: List<IntRange>,
    val highSpeedProfiles: List<HighSpeedVideoProfile>,
    val videoStabilizationModeCodes: List<Int>,
    val isVideoStabilizationSupportedByCameraX: Boolean,
    val supportedDynamicRanges: List<String>,
    val supportsHdr10Bit: Boolean,
    val extensions: ExtensionCapabilities,
    val sensorOrientationDegrees: Int,
) {
    companion object {
        const val CAPABILITY_RAW = 3
        const val CAPABILITY_LOGICAL_MULTI_CAMERA = 11

        const val HW_LEVEL_LIMITED = 0
        const val HW_LEVEL_FULL = 1
        const val HW_LEVEL_LEGACY = 2
        const val HW_LEVEL_3 = 3
        const val HW_LEVEL_EXTERNAL = 4

        const val AF_MODE_OFF = 0
        const val AF_MODE_AUTO = 1
        const val AF_MODE_MACRO = 2
        const val AF_MODE_CONTINUOUS_VIDEO = 3
        const val AF_MODE_CONTINUOUS_PICTURE = 4
        const val AF_MODE_EDOF = 5

        const val VIDEO_STAB_OFF = 0
        const val VIDEO_STAB_ON = 1
        const val VIDEO_STAB_PREVIEW_STABILIZATION = 2
    }
}
