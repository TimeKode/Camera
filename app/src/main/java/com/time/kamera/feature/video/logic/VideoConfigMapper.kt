package com.time.kamera.feature.video.logic

import com.time.kamera.core.camera.capabilities.CameraLensCapabilities
import com.time.kamera.core.camera.capabilities.HighSpeedVideoProfile
import com.time.kamera.core.camera.capabilities.VideoQualityLevel

enum class CameraCaptureMode {
    PHOTO,
    VIDEO,
    SLO_MO,
    TIME_LAPSE,
}

enum class TimeLapseInterval(
    val intervalMs: Long?,
) {
    AUTO(null),
    HALF_SECOND(500L),
    ONE_SECOND(1_000L),
    TWO_SECONDS(2_000L),
    FIVE_SECONDS(5_000L),
    ;

    fun next(): TimeLapseInterval =
        when (this) {
            AUTO -> HALF_SECOND
            HALF_SECOND -> ONE_SECOND
            ONE_SECOND -> TWO_SECONDS
            TWO_SECONDS -> FIVE_SECONDS
            FIVE_SECONDS -> AUTO
        }
}

data class VideoOptionSummary(
    val availableModes: List<CameraCaptureMode>,
    val supportedQualities: List<VideoQualityLevel>,
    val supportedFpsOptions: List<Int>,
    val slowMotionProfiles: List<HighSpeedVideoProfile>,
    val supportsStabilization: Boolean,
    val supportsHdr10Bit: Boolean,
)

object VideoConfigMapper {
    private const val MIN_SLO_MO_FPS = 120

    fun buildSummary(capabilities: CameraLensCapabilities?): VideoOptionSummary {
        if (capabilities == null) {
            return VideoOptionSummary(
                availableModes = listOf(CameraCaptureMode.PHOTO, CameraCaptureMode.VIDEO),
                supportedQualities = listOf(VideoQualityLevel.FHD),
                supportedFpsOptions = listOf(30),
                slowMotionProfiles = emptyList(),
                supportsStabilization = false,
                supportsHdr10Bit = false,
            )
        }

        val qualities =
            capabilities.video.supportedQualities
                .filter { it != VideoQualityLevel.SD }
                .ifEmpty { capabilities.video.supportedQualities }

        val supportsVideo = qualities.isNotEmpty()
        val slowMoProfiles =
            capabilities.video.highSpeedProfiles
                .filter { it.maxFps >= MIN_SLO_MO_FPS }
                .distinctBy { Triple(it.width, it.height, it.maxFps) }
                .sortedWith(
                    compareByDescending<HighSpeedVideoProfile> { it.width }
                        .thenByDescending { it.maxFps },
                )

        val modes =
            buildList {
                add(CameraCaptureMode.PHOTO)
                if (supportsVideo) {
                    add(CameraCaptureMode.VIDEO)
                    if (slowMoProfiles.isNotEmpty()) {
                        add(CameraCaptureMode.SLO_MO)
                    }
                    add(CameraCaptureMode.TIME_LAPSE)
                }
            }

        val fpsSet = mutableSetOf<Int>()
        val aeRanges = capabilities.video.aeFpsRanges
        if (aeRanges.any { it.first == 24 && it.last == 24 }) fpsSet += 24
        if (aeRanges.any { it.first == 30 && it.last == 30 } || aeRanges.isEmpty()) fpsSet += 30
        if (aeRanges.any { it.first == 60 && it.last == 60 }) fpsSet += 60
        if (fpsSet.isEmpty()) fpsSet += 30

        return VideoOptionSummary(
            availableModes = modes,
            supportedQualities = qualities,
            supportedFpsOptions = fpsSet.sorted(),
            slowMotionProfiles = slowMoProfiles,
            supportsStabilization = capabilities.video.supportsVideoStabilization,
            supportsHdr10Bit = capabilities.video.supportsHdr10Bit,
        )
    }

    fun resolveQuality(
        preferred: VideoQualityLevel,
        supported: List<VideoQualityLevel>,
    ): VideoQualityLevel {
        if (supported.isEmpty()) return VideoQualityLevel.FHD
        if (preferred in supported) return preferred
        return when {
            VideoQualityLevel.FHD in supported -> VideoQualityLevel.FHD
            VideoQualityLevel.HD in supported -> VideoQualityLevel.HD
            else -> supported.first()
        }
    }

    fun resolveFps(
        preferredFps: Int,
        supportedFps: List<Int>,
    ): Int {
        if (supportedFps.isEmpty()) return 30
        if (preferredFps in supportedFps) return preferredFps
        return if (30 in supportedFps) 30 else supportedFps.first()
    }

    fun qualityForHighSpeedProfile(profile: HighSpeedVideoProfile): VideoQualityLevel {
        val shortEdge = minOf(profile.width, profile.height)
        return when {
            shortEdge >= 2160 -> VideoQualityLevel.UHD
            shortEdge >= 1080 -> VideoQualityLevel.FHD
            shortEdge >= 720 -> VideoQualityLevel.HD
            else -> VideoQualityLevel.SD
        }
    }

    fun formatSlowMoProfileLabel(profile: HighSpeedVideoProfile): String {
        val resLabel = qualityForHighSpeedProfile(profile).label
        return "$resLabel · ${profile.maxFps}"
    }
}
