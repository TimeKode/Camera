package com.time.kamera.feature.photo.logic

enum class PhotoTimerOption(
    val seconds: Int,
) {
    OFF(0),
    THREE_SECONDS(3),
    TEN_SECONDS(10),
    ;

    fun next(): PhotoTimerOption =
        when (this) {
            OFF -> THREE_SECONDS
            THREE_SECONDS -> TEN_SECONDS
            TEN_SECONDS -> OFF
        }
}

data class PhotoTimerState(
    val option: PhotoTimerOption = PhotoTimerOption.OFF,
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 0,
    val shouldTriggerCapture: Boolean = false,
)

object PhotoTimerStateMachine {
    fun selectOption(
        state: PhotoTimerState,
        option: PhotoTimerOption,
    ): PhotoTimerState =
        state.copy(
            option = option,
            isRunning = false,
            remainingSeconds = 0,
            shouldTriggerCapture = false,
        )

    fun start(state: PhotoTimerState): PhotoTimerState {
        if (state.isRunning) return state
        return if (state.option == PhotoTimerOption.OFF) {
            state.copy(
                isRunning = false,
                remainingSeconds = 0,
                shouldTriggerCapture = true,
            )
        } else {
            state.copy(
                isRunning = true,
                remainingSeconds = state.option.seconds,
                shouldTriggerCapture = false,
            )
        }
    }

    fun tick(state: PhotoTimerState): PhotoTimerState {
        if (!state.isRunning) return state
        val next = state.remainingSeconds - 1
        return if (next <= 0) {
            state.copy(
                isRunning = false,
                remainingSeconds = 0,
                shouldTriggerCapture = true,
            )
        } else {
            state.copy(
                isRunning = true,
                remainingSeconds = next,
                shouldTriggerCapture = false,
            )
        }
    }

    fun cancel(state: PhotoTimerState): PhotoTimerState =
        state.copy(
            isRunning = false,
            remainingSeconds = 0,
            shouldTriggerCapture = false,
        )

    fun consumeTrigger(state: PhotoTimerState): PhotoTimerState =
        state.copy(shouldTriggerCapture = false)
}
