package com.time.kamera.core.design.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import kotlin.math.PI

@Immutable
data class MornyeSpringPreset(
    val durationMs: Int,
    val bounce: Float,
) {
    val dampingRatio: Float
        get() = (1f - bounce).coerceIn(0.05f, 1f)

    val stiffness: Float
        get() {
            val durationSeconds = durationMs / 1000.0
            val omega = (2.0 * PI) / durationSeconds
            return (omega * omega).toFloat()
        }

    fun <T> toSpringSpec(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(
            dampingRatio = dampingRatio,
            stiffness = stiffness,
            visibilityThreshold = visibilityThreshold,
        )

    fun <T> spec(
        reducedMotion: Boolean,
        visibilityThreshold: T? = null,
    ): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            if (durationMs <= 300) snap() else tween(durationMillis = 80)
        } else {
            toSpringSpec(visibilityThreshold = visibilityThreshold)
        }
}

object MornyeMotion {
    val fast = MornyeSpringPreset(durationMs = 250, bounce = 0f)
    val standard = MornyeSpringPreset(durationMs = 350, bounce = 0f)
    val slow = MornyeSpringPreset(durationMs = 500, bounce = 0f)
    val snappy = MornyeSpringPreset(durationMs = 350, bounce = 0.15f)
    val carry = MornyeSpringPreset(durationMs = 480, bounce = 0.15f)
    val landing = MornyeSpringPreset(durationMs = 500, bounce = 0.22f)
    val press = MornyeSpringPreset(durationMs = 300, bounce = 0.25f)
    val glassMorph = MornyeSpringPreset(durationMs = 480, bounce = 0.22f)
}
