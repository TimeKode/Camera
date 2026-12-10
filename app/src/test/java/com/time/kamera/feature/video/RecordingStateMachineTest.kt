package com.time.kamera.feature.video

import com.time.kamera.feature.video.logic.RecordingPhase
import com.time.kamera.feature.video.logic.RecordingSessionState
import com.time.kamera.feature.video.logic.RecordingStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingStateMachineTest {
    @Test
    fun lifecycleTransitionsEnforceValidStates() {
        var state = RecordingSessionState()
        assertTrue(state.canSwitchMode)
        assertFalse(state.isActive)

        state = RecordingStateMachine.onStart(state)
        assertEquals(RecordingPhase.RECORDING, state.phase)
        assertTrue(state.isActive)
        assertFalse(state.canSwitchMode)

        state = RecordingStateMachine.onProgress(state, elapsedMs = 4_200L, timeLapseFrames = 8)
        assertEquals(4_200L, state.elapsedMs)
        assertEquals(8, state.capturedTimeLapseFrames)

        state = RecordingStateMachine.onPause(state)
        assertEquals(RecordingPhase.PAUSED, state.phase)
        assertTrue(state.isActive)

        state = RecordingStateMachine.onResume(state)
        assertEquals(RecordingPhase.RECORDING, state.phase)

        state = RecordingStateMachine.onStopRequested(state)
        assertEquals(RecordingPhase.FINALIZING, state.phase)
        assertFalse(state.isActive)
        assertFalse(state.canSwitchMode)

        state = RecordingStateMachine.onFinalized(state)
        assertEquals(RecordingPhase.IDLE, state.phase)
        assertEquals(0L, state.elapsedMs)
        assertTrue(state.canSwitchMode)
    }

    @Test
    fun toggleMutePreservesActiveRecordingState() {
        var state = RecordingStateMachine.onStart(RecordingSessionState())
        assertFalse(state.isAudioMuted)
        state = RecordingStateMachine.onToggleMute(state)
        assertTrue(state.isAudioMuted)
        assertEquals(RecordingPhase.RECORDING, state.phase)
    }
}
