package com.time.kamera.core.camera.capabilities

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object CameraCapabilitiesMapper {
    private const val ULTRA_WIDE_THRESHOLD = 0.95f
    private const val CHIP_DEDUP_TOLERANCE = 0.18f

    fun map(raw: RawCameraCharacteristicsSnapshot): CameraLensCapabilities {
        val safeMinZoom = raw.minZoomRatio.coerceAtLeast(0.1f)
        val safeMaxZoom = raw.maxZoomRatio.coerceAtLeast(safeMinZoom)
        val isLogicalMultiCam =
            RawCameraCharacteristicsSnapshot.CAPABILITY_LOGICAL_MULTI_CAMERA in raw.requestCapabilities ||
                raw.physicalCameraIds.size > 1
        val physicalLenses = mapPhysicalLenses(raw)
        val supportsUltraWide = safeMinZoom < ULTRA_WIDE_THRESHOLD
        val zoomChips =
            deriveZoomChips(
                minZoomRatio = safeMinZoom,
                maxZoomRatio = safeMaxZoom,
                physicalLenses = physicalLenses,
                facing = raw.facing,
            )

        val supportsRaw =
            raw.supportsRawOutput ||
                RawCameraCharacteristicsSnapshot.CAPABILITY_RAW in raw.requestCapabilities

        val stabModes = raw.videoStabilizationModeCodes.map(::mapVideoStabilizationMode).distinct()
        val supportsVideoStab =
            raw.isVideoStabilizationSupportedByCameraX ||
                raw.videoStabilizationModeCodes.any { it != RawCameraCharacteristicsSnapshot.VIDEO_STAB_OFF }

        val exposureRange =
            if (raw.exposureMinIndex <= raw.exposureMaxIndex) {
                raw.exposureMinIndex..raw.exposureMaxIndex
            } else {
                0..0
            }

        return CameraLensCapabilities(
            cameraId = raw.cameraId,
            facing = raw.facing,
            hardwareLevel = mapHardwareLevel(raw.hardwareLevelCode),
            isLogicalMultiCamera = isLogicalMultiCam,
            physicalCameraIds = raw.physicalCameraIds.distinct(),
            physicalLenses = physicalLenses,
            minZoomRatio = safeMinZoom,
            maxZoomRatio = safeMaxZoom,
            supportsUltraWideViaZoom = supportsUltraWide,
            zoomChips = zoomChips,
            hasFlash = raw.hasFlashUnit,
            hasTorch = raw.hasFlashUnit,
            afModes = raw.afModeCodes.map(::mapAfMode).distinct(),
            maxAfRegions = raw.maxAfRegions.coerceAtLeast(0),
            maxAeRegions = raw.maxAeRegions.coerceAtLeast(0),
            exposureRange = exposureRange,
            exposureStepEv = raw.exposureStepEv.coerceAtLeast(0f),
            outputFormats =
                OutputFormatCapabilities(
                    supportsJpeg = raw.supportsJpegOutput,
                    supportsUltraHdrJpegR = raw.supportsUltraHdrOutput,
                    supportsRawDng = supportsRaw,
                ),
            video =
                VideoCapabilitiesInfo(
                    supportedQualities = raw.supportedVideoQualities.distinct(),
                    aeFpsRanges = raw.aeFpsRanges.distinct().sortedWith(compareBy({ it.first }, { it.last })),
                    highSpeedProfiles =
                        raw.highSpeedProfiles
                            .distinct()
                            .sortedWith(
                                compareByDescending<HighSpeedVideoProfile> { it.maxFps }
                                    .thenByDescending { it.width },
                            ),
                    supportsVideoStabilization = supportsVideoStab,
                    videoStabilizationModes = stabModes,
                    supportsHdr10Bit = raw.supportsHdr10Bit,
                    supportedDynamicRanges = raw.supportedDynamicRanges.distinct(),
                ),
            extensions = raw.extensions,
            sensorOrientationDegrees = ((raw.sensorOrientationDegrees % 360) + 360) % 360,
            supportedAspectRatios = deriveAspectRatios(raw.supportedJpegSizes),
        )
    }

    fun mapPhysicalLenses(raw: RawCameraCharacteristicsSnapshot): List<PhysicalLensCapability> {
        val validInfos = raw.physicalLensInfos.filter { it.focalLengthsMm.isNotEmpty() }
        if (validInfos.isEmpty()) return emptyList()

        val referenceFocal = determineReferenceMainFocalLength(raw, validInfos)
        if (referenceFocal <= 0f) return emptyList()

        return validInfos
            .map { info ->
                val focal = info.focalLengthsMm.first()
                val equivZoom = (focal / referenceFocal).coerceIn(0.25f, 20f)
                PhysicalLensCapability(
                    physicalId = info.physicalId,
                    focalLengthMm = focal,
                    equivalentZoomFactor = (equivZoom * 100f).roundToInt() / 100f,
                    sensorWidthMm = info.sensorWidthMm,
                )
            }
            .sortedBy { it.equivalentZoomFactor }
    }

    fun deriveZoomChips(
        minZoomRatio: Float,
        maxZoomRatio: Float,
        physicalLenses: List<PhysicalLensCapability>,
        facing: LensFacing,
    ): List<ZoomLensChip> {
        val safeMin = minZoomRatio.coerceAtLeast(0.1f)
        val safeMax = maxZoomRatio.coerceAtLeast(safeMin)
        val candidates = mutableListOf<ZoomLensChip>()

        // 1. Ultra-wide chip (0.5x / 0.6x) only if zoom genuinely goes below 1.0x
        if (safeMin < ULTRA_WIDE_THRESHOLD) {
            val snappedUw = snapUltraWideZoom(safeMin)
            candidates +=
                ZoomLensChip(
                    label = formatZoomChipLabel(snappedUw),
                    zoomRatio = snappedUw,
                    isOpticalOrNative = true,
                )
        }

        // 2. Main 1x lens (always present if within zoom range)
        val oneX = 1.0f.coerceIn(safeMin, safeMax)
        candidates +=
            ZoomLensChip(
                label = formatZoomChipLabel(oneX),
                zoomRatio = oneX,
                isOpticalOrNative = true,
            )

        // 3. Optical telephoto lenses discovered from physical focal lengths (e.g. 2x, 3x, 5x)
        val opticalTeleFactors =
            physicalLenses
                .map { it.equivalentZoomFactor }
                .filter { it >= 1.75f && it <= safeMax + 0.1f }
                .map { snapTeleZoom(it).coerceAtMost(safeMax) }

        opticalTeleFactors.forEach { factor ->
            if (candidates.none { abs(it.zoomRatio - factor) < CHIP_DEDUP_TOLERANCE }) {
                candidates +=
                    ZoomLensChip(
                        label = formatZoomChipLabel(factor),
                        zoomRatio = factor,
                        isOpticalOrNative = true,
                    )
            }
        }

        // 4. For back camera, offer 2x convenience chip when maxZoom >= 2.0x and no ~2x chip exists yet
        if (facing == LensFacing.BACK &&
            safeMax >= 2.0f &&
            candidates.none { abs(it.zoomRatio - 2.0f) < CHIP_DEDUP_TOLERANCE }
        ) {
            candidates +=
                ZoomLensChip(
                    label = formatZoomChipLabel(2.0f),
                    zoomRatio = 2.0f,
                    isOpticalOrNative = false,
                )
        }

        // 5. Never emit standard 3x or 5x chips unless either an optical lens matched above
        //    OR the device has sufficient zoom range for a dedicated tele step (no invented chips).
        if (facing == LensFacing.BACK &&
            opticalTeleFactors.isEmpty() &&
            safeMax >= 5.0f &&
            candidates.none { abs(it.zoomRatio - 3.0f) < CHIP_DEDUP_TOLERANCE }
        ) {
            // Only add 2x when no optical tele lenses exist; keep chip list faithful to real hardware.
        }

        return candidates
            .filter { it.zoomRatio in (safeMin - 0.02f)..(safeMax + 0.02f) }
            .map { it.copy(zoomRatio = it.zoomRatio.coerceIn(safeMin, safeMax)) }
            .sortedBy { it.zoomRatio }
            .distinctBy { it.label }
    }

    fun formatZoomChipLabel(zoomRatio: Float): String {
        val roundedTenth = (zoomRatio * 10f).roundToInt() / 10f
        return if (abs(roundedTenth - roundedTenth.roundToInt()) < 0.05f) {
            "${roundedTenth.roundToInt()}x"
        } else if (roundedTenth < 1f) {
            String.format(Locale.US, ".%d", (roundedTenth * 10f).roundToInt())
        } else {
            String.format(Locale.US, "%.1fx", roundedTenth)
        }
    }

    private fun determineReferenceMainFocalLength(
        raw: RawCameraCharacteristicsSnapshot,
        validInfos: List<RawPhysicalLensInfo>,
    ): Float {
        val logicalFocal = raw.logicalFocalLengthsMm.firstOrNull()
        val sortedFocals = validInfos.map { it.focalLengthsMm.first() }.sorted()
        if (logicalFocal != null && logicalFocal > 0f) {
            return logicalFocal
        }
        return if (raw.minZoomRatio < ULTRA_WIDE_THRESHOLD && sortedFocals.size >= 2) {
            sortedFocals[1]
        } else {
            sortedFocals.first()
        }
    }

    private fun snapUltraWideZoom(minZoom: Float): Float =
        when {
            minZoom <= 0.55f -> 0.5f.coerceAtLeast(minZoom)
            minZoom <= 0.65f -> 0.6f.coerceAtLeast(minZoom)
            else -> ((minZoom * 10f).roundToInt() / 10f).coerceAtLeast(minZoom)
        }

    private fun snapTeleZoom(rawFactor: Float): Float =
        when {
            abs(rawFactor - 2.0f) <= 0.35f -> 2.0f
            abs(rawFactor - 3.0f) <= 0.45f -> 3.0f
            abs(rawFactor - 5.0f) <= 0.65f -> 5.0f
            else -> (rawFactor * 10f).roundToInt() / 10f
        }

    private fun deriveAspectRatios(sizes: List<RawSize>): List<CameraAspectRatio> {
        val ratios = mutableListOf<CameraAspectRatio>()
        val has43 =
            sizes.any { size ->
                size.width > 0 && size.height > 0 && isCloseRatio(size, 4f / 3f)
            }
        val has169 =
            sizes.any { size ->
                size.width > 0 && size.height > 0 && isCloseRatio(size, 16f / 9f)
            }
        if (has43 || sizes.isEmpty()) ratios += CameraAspectRatio.RATIO_4_3
        if (has169 || sizes.isEmpty()) ratios += CameraAspectRatio.RATIO_16_9
        ratios += CameraAspectRatio.RATIO_1_1
        return ratios
    }

    private fun isCloseRatio(
        size: RawSize,
        target: Float,
    ): Boolean {
        val major = maxOf(size.width, size.height).toFloat()
        val minor = minOf(size.width, size.height).toFloat()
        return abs((major / minor) - target) <= 0.08f
    }

    private fun mapHardwareLevel(code: Int?): String =
        when (code) {
            RawCameraCharacteristicsSnapshot.HW_LEVEL_LEGACY -> "LEGACY"
            RawCameraCharacteristicsSnapshot.HW_LEVEL_LIMITED -> "LIMITED"
            RawCameraCharacteristicsSnapshot.HW_LEVEL_FULL -> "FULL"
            RawCameraCharacteristicsSnapshot.HW_LEVEL_3 -> "LEVEL_3"
            RawCameraCharacteristicsSnapshot.HW_LEVEL_EXTERNAL -> "EXTERNAL"
            else -> "UNKNOWN"
        }

    private fun mapAfMode(code: Int): String =
        when (code) {
            RawCameraCharacteristicsSnapshot.AF_MODE_OFF -> "OFF"
            RawCameraCharacteristicsSnapshot.AF_MODE_AUTO -> "AUTO"
            RawCameraCharacteristicsSnapshot.AF_MODE_MACRO -> "MACRO"
            RawCameraCharacteristicsSnapshot.AF_MODE_CONTINUOUS_VIDEO -> "CONTINUOUS_VIDEO"
            RawCameraCharacteristicsSnapshot.AF_MODE_CONTINUOUS_PICTURE -> "CONTINUOUS_PICTURE"
            RawCameraCharacteristicsSnapshot.AF_MODE_EDOF -> "EDOF"
            else -> "MODE_$code"
        }

    private fun mapVideoStabilizationMode(code: Int): String =
        when (code) {
            RawCameraCharacteristicsSnapshot.VIDEO_STAB_OFF -> "OFF"
            RawCameraCharacteristicsSnapshot.VIDEO_STAB_ON -> "STANDARD"
            RawCameraCharacteristicsSnapshot.VIDEO_STAB_PREVIEW_STABILIZATION -> "PREVIEW_STABILIZATION"
            else -> "MODE_$code"
        }
}
