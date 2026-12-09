package com.time.kamera.feature.photo.logic

import com.time.kamera.core.camera.controller.CameraFocusState
import kotlin.math.roundToInt

data class FocusReticleUiState(
    val visible: Boolean = false,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.5f,
    val focusState: CameraFocusState = CameraFocusState.IDLE,
    val isAeAfLocked: Boolean = false,
    val exposureIndex: Int = 0,
    val exposureRange: IntRange = 0..0,
    val showExposureSlider: Boolean = false,
    val interactionId: Long = 0L,
) {
    val exposureFraction: Float
        get() {
            val span = exposureRange.last - exposureRange.first
            if (span <= 0) return 0.5f
            return ((exposureIndex - exposureRange.first).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
}

object FocusLockStateMachine {
    fun onTapFocus(
        state: FocusReticleUiState,
        normalizedX: Float,
        normalizedY: Float,
        exposureRange: IntRange,
    ): FocusReticleUiState =
        FocusReticleUiState(
            visible = true,
            normalizedX = normalizedX.coerceIn(0.05f, 0.95f),
            normalizedY = normalizedY.coerceIn(0.05f, 0.95f),
            focusState = CameraFocusState.FOCUSING,
            isAeAfLocked = false,
            exposureIndex = 0.coerceIn(exposureRange.first, exposureRange.last),
            exposureRange = exposureRange,
            showExposureSlider = exposureRange.first < exposureRange.last,
            interactionId = state.interactionId + 1L,
        )

    fun onLongPressLock(
        state: FocusReticleUiState,
        normalizedX: Float,
        normalizedY: Float,
        exposureRange: IntRange,
    ): FocusReticleUiState =
        FocusReticleUiState(
            visible = true,
            normalizedX = normalizedX.coerceIn(0.05f, 0.95f),
            normalizedY = normalizedY.coerceIn(0.05f, 0.95f),
            focusState = CameraFocusState.LOCKED,
            isAeAfLocked = true,
            exposureIndex = state.exposureIndex.coerceIn(exposureRange.first, exposureRange.last),
            exposureRange = exposureRange,
            showExposureSlider = exposureRange.first < exposureRange.last,
            interactionId = state.interactionId + 1L,
        )

    fun onFocusResult(
        state: FocusReticleUiState,
        succeeded: Boolean,
    ): FocusReticleUiState =
        state.copy(
            focusState =
                when {
                    state.isAeAfLocked -> CameraFocusState.LOCKED
                    succeeded -> CameraFocusState.IDLE
                    else -> CameraFocusState.FAILED
                },
        )

    fun onExposureDrag(
        state: FocusReticleUiState,
        dragDeltaY: Float,
        sliderHeightPx: Float,
    ): FocusReticleUiState {
        val span = state.exposureRange.last - state.exposureRange.first
        if (span <= 0 || sliderHeightPx <= 0f) return state
        // Dragging UP (negative dragDeltaY) increases exposure
        val deltaFraction = -dragDeltaY / sliderHeightPx
        val newFraction = (state.exposureFraction + deltaFraction).coerceIn(0f, 1f)
        val rawIndex = (state.exposureRange.first + newFraction * span).roundToInt()
        val newIndex = rawIndex.coerceIn(state.exposureRange.first, state.exposureRange.last)
        return state.copy(
            visible = true,
            exposureIndex = newIndex,
            showExposureSlider = true,
        )
    }

    fun onAutoFadeTimeout(state: FocusReticleUiState): FocusReticleUiState =
        if (state.isAeAfLocked) {
            state.copy(showExposureSlider = false)
        } else {
            state.copy(visible = false, showExposureSlider = false)
        }

    fun onReset(exposureRange: IntRange = 0..0): FocusReticleUiState =
        FocusReticleUiState(
            visible = false,
            isAeAfLocked = false,
            exposureIndex = 0.coerceIn(exposureRange.first, exposureRange.last),
            exposureRange = exposureRange,
        )
}
