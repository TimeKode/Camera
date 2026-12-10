package com.time.kamera.feature.video.logic

enum class RecordingPhase {
    IDLE,
    RECORDING,
    PAUSED,
    FINALIZING,
}

data class RecordingSessionState(
    val phase: RecordingPhase = RecordingPhase.IDLE,
    val elapsedMs: Long = 0L,
    val capturedTimeLapseFrames: Int = 0,
    val isAudioMuted: Boolean = false,
) {
    val isActive: Boolean
        get() = phase == RecordingPhase.RECORDING || phase == RecordingPhase.PAUSED

    val canSwitchMode: Boolean
        get() = phase == RecordingPhase.IDLE
}

object RecordingStateMachine {
    fun onStart(state: RecordingSessionState): RecordingSessionState {
        if (state.phase != RecordingPhase.IDLE) return state
        return state.copy(
            phase = RecordingPhase.RECORDING,
            elapsedMs = 0L,
            capturedTimeLapseFrames = 0,
        )
    }

    fun onPause(state: RecordingSessionState): RecordingSessionState {
        if (state.phase != RecordingPhase.RECORDING) return state
        return state.copy(phase = RecordingPhase.PAUSED)
    }

    fun onResume(state: RecordingSessionState): RecordingSessionState {
        if (state.phase != RecordingPhase.PAUSED) return state
        return state.copy(phase = RecordingPhase.RECORDING)
    }

    fun onProgress(
        state: RecordingSessionState,
        elapsedMs: Long,
        timeLapseFrames: Int = state.capturedTimeLapseFrames,
    ): RecordingSessionState {
        if (!state.isActive) return state
        return state.copy(
            elapsedMs = elapsedMs.coerceAtLeast(0L),
            capturedTimeLapseFrames = timeLapseFrames.coerceAtLeast(0),
        )
    }

    fun onStopRequested(state: RecordingSessionState): RecordingSessionState {
        if (!state.isActive) return state
        return state.copy(phase = RecordingPhase.FINALIZING)
    }

    fun onFinalized(state: RecordingSessionState): RecordingSessionState =
        state.copy(
            phase = RecordingPhase.IDLE,
            elapsedMs = 0L,
            capturedTimeLapseFrames = 0,
        )

    fun onToggleMute(state: RecordingSessionState): RecordingSessionState =
        state.copy(isAudioMuted = !state.isAudioMuted)
}
