package com.time.kamera.feature.photo

import com.time.kamera.core.camera.controller.CameraFocusState
import com.time.kamera.feature.photo.logic.FocusLockStateMachine
import com.time.kamera.feature.photo.logic.FocusReticleUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusLockStateMachineTest {
    @Test
    fun tapFocusShowsReticleAndFadesOnTimeout() {
        var state = FocusReticleUiState()
        state = FocusLockStateMachine.onTapFocus(state, 0.4f, 0.6f, -12..12)
        assertTrue(state.visible)
        assertFalse(state.isAeAfLocked)
        assertEquals(CameraFocusState.FOCUSING, state.focusState)
        assertTrue(state.showExposureSlider)

        state = FocusLockStateMachine.onFocusResult(state, succeeded = true)
        assertEquals(CameraFocusState.IDLE, state.focusState)

        state = FocusLockStateMachine.onAutoFadeTimeout(state)
        assertFalse(state.visible)
        assertFalse(state.showExposureSlider)
    }

    @Test
    fun longPressLockPersistsAfterAutoFadeTimeout() {
        var state = FocusReticleUiState()
        state = FocusLockStateMachine.onLongPressLock(state, 0.5f, 0.5f, -12..12)
        assertTrue(state.visible)
        assertTrue(state.isAeAfLocked)
        assertEquals(CameraFocusState.LOCKED, state.focusState)

        state = FocusLockStateMachine.onAutoFadeTimeout(state)
        assertTrue(state.visible)
        assertTrue(state.isAeAfLocked)
        assertFalse(state.showExposureSlider)
    }

    @Test
    fun upwardExposureDragIncreasesExposureIndexAndClampsToRange() {
        var state = FocusLockStateMachine.onTapFocus(FocusReticleUiState(), 0.5f, 0.5f, -12..12)
        assertEquals(0, state.exposureIndex)

        // Drag up by half the slider height -> +12 (max)
        state = FocusLockStateMachine.onExposureDrag(state, dragDeltaY = -100f, sliderHeightPx = 200f)
        assertEquals(12, state.exposureIndex)

        // Drag down past bottom -> clamps to -12 (min)
        state = FocusLockStateMachine.onExposureDrag(state, dragDeltaY = 500f, sliderHeightPx = 200f)
        assertEquals(-12, state.exposureIndex)
    }
}
