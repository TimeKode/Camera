package com.time.kamera.feature.video

import com.time.kamera.feature.video.logic.RecordingTimerFormatter
import com.time.kamera.feature.video.logic.TimeLapseInterval
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingTimerFormatterTest {
    @Test
    fun formatsMinutesAndHoursCorrectly() {
        assertEquals("00:00", RecordingTimerFormatter.formatElapsedMillis(0L))
        assertEquals("00:09", RecordingTimerFormatter.formatElapsedMillis(9_500L))
        assertEquals("02:15", RecordingTimerFormatter.formatElapsedMillis(135_000L))
        assertEquals("1:05:03", RecordingTimerFormatter.formatElapsedMillis(3_903_000L))
    }

    @Test
    fun computesTimeLapsePlaybackDurationAt30Fps() {
        assertEquals(0L, RecordingTimerFormatter.computeTimeLapseOutputMillis(0))
        assertEquals(1_000L, RecordingTimerFormatter.computeTimeLapseOutputMillis(30))
        assertEquals(2_500L, RecordingTimerFormatter.computeTimeLapseOutputMillis(75))
    }

    @Test
    fun autoTimeLapseIntervalScalesUpWithRecordingDuration() {
        assertEquals(500L, RecordingTimerFormatter.computeEffectiveTimeLapseIntervalMs(TimeLapseInterval.AUTO, 10_000L))
        assertEquals(
            1_000L,
            RecordingTimerFormatter.computeEffectiveTimeLapseIntervalMs(TimeLapseInterval.AUTO, 600_000L),
        )
        assertEquals(
            2_000L,
            RecordingTimerFormatter.computeEffectiveTimeLapseIntervalMs(TimeLapseInterval.AUTO, 1_500_000L),
        )
        assertEquals(
            5_000L,
            RecordingTimerFormatter.computeEffectiveTimeLapseIntervalMs(TimeLapseInterval.FIVE_SECONDS, 10_000L),
        )
    }
}
