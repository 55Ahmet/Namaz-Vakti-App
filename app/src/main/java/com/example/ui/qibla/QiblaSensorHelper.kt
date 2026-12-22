package com.example.ui.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

data class CompassReading(
    val azimuthDegrees: Float,
    val sensorAvailable: Boolean,
    val accuracy: Int
)

/**
 * Provides smooth, low-pass filtered true-north azimuth from the device's rotation vector sensor
 * (falling back to accelerometer + magnetometer). Properly unregisters when leaving screen to save battery.
 */
@Composable
fun rememberCompassReading(latitude: Double, longitude: Double): State<CompassReading> {
    val context = LocalContext.current
    val azimuth = remember { mutableFloatStateOf(0f) }
    val available = remember { mutableStateOf(true) }
    val accuracy = remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    val readingState = remember {
        mutableStateOf(CompassReading(0f, true, SensorManager.SENSOR_STATUS_ACCURACY_HIGH))
    }

    DisposableEffect(context, latitude, longitude) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            available.value = false
            readingState.value = CompassReading(0f, false, SensorManager.SENSOR_STATUS_UNRELIABLE)
            return@DisposableEffect onDispose { }
        }

        val declination = runCatching {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMag = false
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        fun smoothUpdate(rawDeg: Float) {
            val trueNorth = ((rawDeg + declination) + 360f) % 360f
            var delta = trueNorth - azimuth.floatValue
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            azimuth.floatValue = (azimuth.floatValue + 0.16f * delta + 360f) % 360f
            readingState.value = CompassReading(
                azimuthDegrees = azimuth.floatValue,
                sensorAvailable = true,
                accuracy = accuracy.intValue
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        smoothUpdate(deg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMag = true
                    }
                }
                if (rotationSensor == null && hasGravity && hasMag) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        smoothUpdate(deg)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, acc: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD ||
                    sensor?.type == Sensor.TYPE_ROTATION_VECTOR
                ) {
                    accuracy.intValue = acc
                    readingState.value = readingState.value.copy(accuracy = acc)
                }
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return readingState
}
