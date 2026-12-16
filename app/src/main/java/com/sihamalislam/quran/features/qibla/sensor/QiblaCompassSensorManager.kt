package com.sihamalislam.quran.features.qibla.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs

sealed interface CompassSensorState {
    data object Unavailable : CompassSensorState

    data class Active(
        val headingDegrees: Float,
        val accuracy: Int,
        val isCalibrationNeeded: Boolean
    ) : CompassSensorState
}

class QiblaCompassSensorManager(private val context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    val hasCompassSensor: Boolean
        get() {
            if (sensorManager == null) return false
            val hasRotation = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null
            val hasMag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
            return hasRotation || hasMag
        }

    fun observeCompass(): Flow<CompassSensorState> = callbackFlow {
        val sm = sensorManager
        if (sm == null || !hasCompassSensor) {
            trySend(CompassSensorState.Unavailable)
            close()
            return@callbackFlow
        }

        val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val lastAccelerometer = FloatArray(3)
        val lastMagnetometer = FloatArray(3)
        var lastAccelerometerSet = false
        var lastMagnetometerSet = false

        var smoothedHeading = 0f
        var currentAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var azimuthDegrees: Float? = null

                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientationAngles)
                    val rawAzimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                    azimuthDegrees = (rawAzimuth + 360f) % 360f
                } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    System.arraycopy(event.values, 0, lastAccelerometer, 0, event.values.size)
                    lastAccelerometerSet = true
                } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    System.arraycopy(event.values, 0, lastMagnetometer, 0, event.values.size)
                    lastMagnetometerSet = true
                }

                if (azimuthDegrees == null && lastAccelerometerSet && lastMagnetometerSet) {
                    val success = SensorManager.getRotationMatrix(
                        rotationMatrix,
                        null,
                        lastAccelerometer,
                        lastMagnetometer
                    )
                    if (success) {
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        val rawAzimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                        azimuthDegrees = (rawAzimuth + 360f) % 360f
                    }
                }

                if (azimuthDegrees != null) {
                    // Circular low-pass filter to smooth needle rotation
                    val diff = (azimuthDegrees - smoothedHeading + 540f) % 360f - 180f
                    smoothedHeading = (smoothedHeading + 0.15f * diff + 360f) % 360f

                    val isCalibrationNeeded = currentAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                        currentAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW

                    trySend(
                        CompassSensorState.Active(
                            headingDegrees = smoothedHeading,
                            accuracy = currentAccuracy,
                            isCalibrationNeeded = isCalibrationNeeded
                        )
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    currentAccuracy = accuracy
                }
            }
        }

        if (rotationSensor != null) {
            sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        awaitClose {
            sm.unregisterListener(listener)
        }
    }
}
