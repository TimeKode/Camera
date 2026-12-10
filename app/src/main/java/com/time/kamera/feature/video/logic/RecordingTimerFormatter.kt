package com.time.kamera.feature.video.logic

import java.util.Locale

object RecordingTimerFormatter {
    const val TIME_LAPSE_PLAYBACK_FPS = 30

    fun formatElapsedMillis(elapsedMs: Long): String {
        val totalSeconds = (elapsedMs.coerceAtLeast(0L) / 1_000L).toInt()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun computeTimeLapseOutputMillis(
        capturedFrames: Int,
        playbackFps: Int = TIME_LAPSE_PLAYBACK_FPS,
    ): Long {
        if (capturedFrames <= 0 || playbackFps <= 0) return 0L
        return (capturedFrames.toLong() * 1_000L) / playbackFps.toLong()
    }

    fun computeEffectiveTimeLapseIntervalMs(
        interval: TimeLapseInterval,
        elapsedMs: Long,
    ): Long {
        interval.intervalMs?.let { return it }
        // Auto mode mimics iOS dynamic interval scaling so longer captures stay watchable
        val elapsedSec = elapsedMs.coerceAtLeast(0L) / 1_000L
        return when {
            elapsedSec < 300L -> 500L
            elapsedSec < 1_200L -> 1_000L
            elapsedSec < 2_400L -> 2_000L
            else -> 4_000L
        }
    }
}
