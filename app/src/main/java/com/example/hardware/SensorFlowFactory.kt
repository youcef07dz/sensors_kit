package com.example.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt

data class RawSensorReading(
    val type: Int,
    val values: FloatArray,
    val accuracy: Int,
    val timestampNs: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RawSensorReading) return false
        return type == other.type &&
            accuracy == other.accuracy &&
            timestampNs == other.timestampNs &&
            values.contentEquals(other.values)
    }

    override fun hashCode(): Int {
        var result = type
        result = 31 * result + values.contentHashCode()
        result = 31 * result + accuracy
        result = 31 * result + timestampNs.hashCode()
        return result
    }
}

data class OrientationReading(
    val azimuthDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val accuracy: Int = SensorManager.SENSOR_STATUS_UNRELIABLE,
    val magneticStrengthUt: Float = 0f,
    val source: String = "Unavailable",
)

object SensorFlowFactory {

    fun getDisplayRotation(context: Context): Int {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        return displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    fun observeSensor(
        context: Context,
        sensorType: Int,
        samplingPeriodUs: Int = SensorManager.SENSOR_DELAY_UI,
    ): Flow<RawSensorReading> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager.getDefaultSensor(sensorType)
        if (sensor == null) {
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(
                    RawSensorReading(
                        type = event.sensor.type,
                        values = event.values.copyOf(),
                        accuracy = event.accuracy,
                        timestampNs = event.timestamp,
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                // Accuracy updates propagate on next sensor event.
            }
        }

        sensorManager.registerListener(listener, sensor, samplingPeriodUs)
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    fun observeOrientation(
        context: Context,
        samplingPeriodUs: Int = SensorManager.SENSOR_DELAY_UI,
    ): Flow<OrientationReading> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            close()
            return@callbackFlow
        }

        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val lastAccel = FloatArray(3)
        val lastMag = FloatArray(3)
        var hasAccel = false
        var hasMag = false
        var magStrength = 0f
        var magAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
        var smoothedAzimuth = Float.NaN

        fun emitFromMatrix(sourceLabel: String, accuracy: Int) {
            val rotation = getDisplayRotation(context)
            val (axisX, axisY) = when (rotation) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
            SensorManager.getOrientation(remappedMatrix, orientationAngles)

            val rawAzimuth = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
            val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
            val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

            smoothedAzimuth = if (smoothedAzimuth.isNaN()) {
                rawAzimuth
            } else {
                val delta = ((rawAzimuth - smoothedAzimuth + 540f) % 360f) - 180f
                (smoothedAzimuth + 0.18f * delta + 360f) % 360f
            }

            trySend(
                OrientationReading(
                    azimuthDeg = smoothedAzimuth,
                    pitchDeg = pitch,
                    rollDeg = roll,
                    accuracy = accuracy,
                    magneticStrengthUt = magStrength,
                    source = sourceLabel,
                )
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, lastMag, 0, 3)
                        magStrength = sqrt(
                            event.values[0] * event.values[0] +
                                event.values[1] * event.values[1] +
                                event.values[2] * event.values[2]
                        )
                        magAccuracy = event.accuracy
                        hasMag = true
                        if (rotationSensor == null && hasAccel) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) {
                                emitFromMatrix("Accel + Mag", magAccuracy)
                            }
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, lastAccel, 0, 3)
                        hasAccel = true
                        if (rotationSensor == null && hasMag) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) {
                                emitFromMatrix("Accel + Mag", magAccuracy)
                            }
                        }
                    }
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        emitFromMatrix("Rotation Vector", event.accuracy)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    magAccuracy = accuracy
                }
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, samplingPeriodUs)
            if (magSensor != null) {
                sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }
        } else {
            accelSensor?.let { sensorManager.registerListener(listener, it, samplingPeriodUs) }
            magSensor?.let { sensorManager.registerListener(listener, it, samplingPeriodUs) }
        }

        awaitClose { sensorManager.unregisterListener(listener) }
    }

    fun observeAllSensorsSnapshot(
        context: Context,
        samplingPeriodUs: Int = SensorManager.SENSOR_DELAY_NORMAL,
    ): Flow<Map<Int, RawSensorReading>> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val types = listOf(
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_LIGHT,
            Sensor.TYPE_PRESSURE,
            Sensor.TYPE_PROXIMITY,
            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_LINEAR_ACCELERATION,
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_RELATIVE_HUMIDITY,
            Sensor.TYPE_AMBIENT_TEMPERATURE,
            Sensor.TYPE_STEP_COUNTER,
        )
        val latest = LinkedHashMap<Int, RawSensorReading>()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val reading = RawSensorReading(
                    type = event.sensor.type,
                    values = event.values.copyOf(),
                    accuracy = event.accuracy,
                    timestampNs = event.timestamp,
                )
                latest[event.sensor.type] = reading
                trySend(latest.toMap())
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
        }

        types.forEach { type ->
            sensorManager.getDefaultSensor(type)?.let { sensor ->
                sensorManager.registerListener(listener, sensor, samplingPeriodUs)
            }
        }

        awaitClose { sensorManager.unregisterListener(listener) }
    }

    fun cardinalDirection(azimuthDeg: Float): String {
        val dirs = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val normalized = ((azimuthDeg % 360f) + 360f) % 360f
        val idx = (((normalized + 11.25f) % 360f) / 22.5f).toInt().coerceIn(0, 15)
        return dirs[idx]
    }

    fun sensorTypeFriendlyName(type: Int): String = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_LIGHT -> "Ambient Light"
        Sensor.TYPE_PRESSURE -> "Barometer"
        Sensor.TYPE_PROXIMITY -> "Proximity"
        Sensor.TYPE_GRAVITY -> "Gravity"
        Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Accel"
        Sensor.TYPE_ROTATION_VECTOR -> "Rotation Vector"
        Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game Rotation"
        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Geo Rotation"
        Sensor.TYPE_RELATIVE_HUMIDITY -> "Humidity"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "Temperature"
        Sensor.TYPE_STEP_COUNTER -> "Step Counter"
        Sensor.TYPE_STEP_DETECTOR -> "Step Detector"
        Sensor.TYPE_HEART_RATE -> "Heart Rate"
        Sensor.TYPE_SIGNIFICANT_MOTION -> "Sig. Motion"
        Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "Mag Uncal"
        Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "Gyro Uncal"
        Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "Accel Uncal"
        Sensor.TYPE_STATIONARY_DETECT -> "Stationary"
        Sensor.TYPE_MOTION_DETECT -> "Motion Detect"
        else -> "Sensor #$type"
    }
}
