package com.time.kamera.feature.photo.hardware

import android.view.OrientationEventListener
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

data class QuantizedOrientation(
    val iconRotationDegrees: Float,
    val surfaceRotation: Int,
)

object OrientationMath {
    fun quantize(degrees: Int): QuantizedOrientation {
        if (degrees == OrientationEventListener.ORIENTATION_UNKNOWN) {
            return QuantizedOrientation(0f, Surface.ROTATION_0)
        }
        val normalized = ((degrees % 360) + 360) % 360
        return when {
            normalized >= 315 || normalized < 45 -> QuantizedOrientation(0f, Surface.ROTATION_0)
            normalized in 45..134 -> QuantizedOrientation(-90f, Surface.ROTATION_270)
            normalized in 135..224 -> QuantizedOrientation(180f, Surface.ROTATION_180)
            else -> QuantizedOrientation(90f, Surface.ROTATION_90)
        }
    }
}

@Composable
fun rememberDeviceOrientationDegrees(
    onSurfaceRotationChanged: (Int) -> Unit,
): State<Int> {
    val context = LocalContext.current
    val quantizedState = remember { mutableIntStateOf(0) }

    DisposableEffect(context) {
        val listener =
            object : OrientationEventListener(context.applicationContext) {
                private var lastSurfaceRotation = Surface.ROTATION_0

                override fun onOrientationChanged(orientation: Int) {
                    if (orientation == ORIENTATION_UNKNOWN) return
                    val q = OrientationMath.quantize(orientation)
                    quantizedState.intValue = q.iconRotationDegrees.toInt()
                    if (q.surfaceRotation != lastSurfaceRotation) {
                        lastSurfaceRotation = q.surfaceRotation
                        onSurfaceRotationChanged(q.surfaceRotation)
                    }
                }
            }
        if (listener.canDetectOrientation()) {
            listener.enable()
        }
        onDispose { listener.disable() }
    }
    return quantizedState
}
