package com.time.kamera.feature.photo

import com.time.kamera.feature.photo.logic.PhotoTimerOption
import com.time.kamera.feature.photo.logic.PhotoTimerState
import com.time.kamera.feature.photo.logic.PhotoTimerStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoTimerStateMachineTest {
    @Test
    fun offTimerTriggersImmediateCapture() {
        val initial = PhotoTimerState(option = PhotoTimerOption.OFF)
        val started = PhotoTimerStateMachine.start(initial)

        assertFalse(started.isRunning)
        assertTrue(started.shouldTriggerCapture)

        val consumed = PhotoTimerStateMachine.consumeTrigger(started)
        assertFalse(consumed.shouldTriggerCapture)
    }

    @Test
    fun threeSecondTimerCountsDownAndTriggersAtZero() {
        var state = PhotoTimerStateMachine.selectOption(PhotoTimerState(), PhotoTimerOption.THREE_SECONDS)
        state = PhotoTimerStateMachine.start(state)
        assertTrue(state.isRunning)
        assertEquals(3, state.remainingSeconds)
        assertFalse(state.shouldTriggerCapture)

        state = PhotoTimerStateMachine.tick(state)
        assertEquals(2, state.remainingSeconds)
        assertFalse(state.shouldTriggerCapture)

        state = PhotoTimerStateMachine.tick(state)
        assertEquals(1, state.remainingSeconds)
        assertFalse(state.shouldTriggerCapture)

        state = PhotoTimerStateMachine.tick(state)
        assertFalse(state.isRunning)
        assertEquals(0, state.remainingSeconds)
        assertTrue(state.shouldTriggerCapture)
    }

    @Test
    fun cancellingMidCountdownClearsRunningStateWithoutTriggering() {
        var state = PhotoTimerStateMachine.selectOption(PhotoTimerState(), PhotoTimerOption.TEN_SECONDS)
        state = PhotoTimerStateMachine.start(state)
        state = PhotoTimerStateMachine.tick(state)
        assertEquals(9, state.remainingSeconds)

        state = PhotoTimerStateMachine.cancel(state)
        assertFalse(state.isRunning)
        assertEquals(0, state.remainingSeconds)
        assertFalse(state.shouldTriggerCapture)
    }
}
