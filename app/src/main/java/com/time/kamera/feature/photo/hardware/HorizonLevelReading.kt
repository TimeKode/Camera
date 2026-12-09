package com.time.kamera.feature.photo.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs
import kotlin.math.atan2

@Immutable
data class HorizonLevelReading(
    val isSensorAvailable: Boolean = false,
    val rollDegrees: Float = 0f,
    val isLevel: Boolean = false,
    val isNearHorizontal: Boolean = false,
)

@Composable
fun rememberHorizonLevelReading(enabled: Boolean): State<HorizonLevelReading> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(HorizonLevelReading()) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            state.value = HorizonLevelReading(isSensorAvailable = false)
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor =
            sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)

        if (sensorManager == null || rotationSensor == null) {
            state.value = HorizonLevelReading(isSensorAvailable = false)
            return@DisposableEffect onDispose {}
        }

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        var smoothedRoll = 0f

        val listener =
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawRollDeg: Float
                    val pitchDeg: Float
                    if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                        rawRollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
                    } else {
                        val gx = event.values[0]
                        val gy = event.values[1]
                        val gz = event.values[2]
                        rawRollDeg = Math.toDegrees(atan2(gx.toDouble(), gy.toDouble())).toFloat()
                        pitchDeg = Math.toDegrees(atan2(gz.toDouble(), gy.toDouble())).toFloat()
                    }

                    // Normalize to closest cardinal horizon (-45..45 deg)
                    val nearestRightAngle = (kotlin.math.round(rawRollDeg / 90f) * 90f)
                    val relativeRoll = (rawRollDeg - nearestRightAngle).coerceIn(-45f, 45f)
                    smoothedRoll = smoothedRoll * 0.8f + relativeRoll * 0.2f

                    val nearUpright = abs(pitchDeg) > 20f || event.sensor.type == Sensor.TYPE_GRAVITY
                    state.value =
                        HorizonLevelReading(
                            isSensorAvailable = true,
                            rollDegrees = smoothedRoll,
                            isLevel = abs(smoothedRoll) <= 1.5f,
                            isNearHorizontal = nearUpright && abs(smoothedRoll) <= 22f,
                        )
                }

                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int,
                ) = Unit
            }

        sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    return state
}
