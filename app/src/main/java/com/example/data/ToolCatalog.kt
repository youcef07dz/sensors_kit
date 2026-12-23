package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Waves

object ToolCatalog {

    fun buildTools(context: Context): List<ToolDescriptor> {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val pm = context.packageManager

        fun hasSensor(type: Int): Boolean = sm.getDefaultSensor(type) != null
        val hasAnyOrientation = hasSensor(Sensor.TYPE_ROTATION_VECTOR) ||
            (hasSensor(Sensor.TYPE_ACCELEROMETER) && hasSensor(Sensor.TYPE_MAGNETIC_FIELD))
        val hasAccel = hasSensor(Sensor.TYPE_ACCELEROMETER)
        val hasLinearOrAccel = hasSensor(Sensor.TYPE_LINEAR_ACCELERATION) || hasAccel
        val hasGyro = hasSensor(Sensor.TYPE_GYROSCOPE)
        val hasMag = hasSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val hasLight = hasSensor(Sensor.TYPE_LIGHT)
        val hasPressure = hasSensor(Sensor.TYPE_PRESSURE)
        val hasProx = hasSensor(Sensor.TYPE_PROXIMITY)
        val hasStep = hasSensor(Sensor.TYPE_STEP_COUNTER)
        val hasMic = pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        val hasGps = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)
        val hasFlash = detectFlashlight(context)

        return listOf(
            // Orientation
            ToolDescriptor(
                toolId = ToolId.COMPASS,
                title = "Compass",
                subtitle = "True azimuth, bearing lock & tilt",
                category = ToolCategory.ORIENTATION,
                icon = Icons.Rounded.Explore,
                accent = AccentTone.CYAN,
                badge = "MAG + ROT",
                isHardwareAvailable = hasAnyOrientation,
                availabilityNote = if (!hasAnyOrientation) "Requires magnetometer & accelerometer" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_MAGNETIC_FIELD),
            ),
            ToolDescriptor(
                toolId = ToolId.BUBBLE_LEVEL,
                title = "Bubble Level",
                subtitle = "2D bullseye & dual-axis spirit vial",
                category = ToolCategory.ORIENTATION,
                icon = Icons.Rounded.CompassCalibration,
                accent = AccentTone.EMERALD,
                badge = "ACCEL",
                isHardwareAvailable = hasAccel,
                availabilityNote = if (!hasAccel) "Requires accelerometer" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_ACCELEROMETER),
            ),
            ToolDescriptor(
                toolId = ToolId.INCLINOMETER,
                title = "Protractor",
                subtitle = "Slope angle, grade % & hold mode",
                category = ToolCategory.ORIENTATION,
                icon = Icons.Rounded.ScreenRotation,
                accent = AccentTone.AMBER,
                badge = "ANGLE",
                isHardwareAvailable = hasAccel,
                availabilityNote = if (!hasAccel) "Requires accelerometer" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_ACCELEROMETER),
            ),

            // Light & Sound
            ToolDescriptor(
                toolId = ToolId.FLASHLIGHT,
                title = "Torch & Strobe",
                subtitle = "LED torch, SOS beacon & screen light",
                category = ToolCategory.OPTICS_SOUND,
                icon = Icons.Rounded.FlashlightOn,
                accent = AccentTone.AMBER,
                badge = if (hasFlash) "LED + SCR" else "SCREEN",
                isHardwareAvailable = true,
                availabilityNote = if (!hasFlash) "No LED flash; screen light ready" else null,
            ),
            ToolDescriptor(
                toolId = ToolId.SOUND_METER,
                title = "Sound Meter",
                subtitle = "Real-time dB SPL gauge & history",
                category = ToolCategory.OPTICS_SOUND,
                icon = Icons.Rounded.Mic,
                accent = AccentTone.CORAL,
                badge = "AUDIO",
                isHardwareAvailable = hasMic,
                availabilityNote = if (!hasMic) "No microphone hardware detected" else null,
            ),
            ToolDescriptor(
                toolId = ToolId.LIGHT_METER,
                title = "Lux Meter",
                subtitle = "Ambient illuminance & lighting guide",
                category = ToolCategory.OPTICS_SOUND,
                icon = Icons.Rounded.LightMode,
                accent = AccentTone.AMBER,
                badge = "LIGHT",
                isHardwareAvailable = hasLight,
                availabilityNote = if (!hasLight) "No ambient light sensor" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_LIGHT),
            ),
            ToolDescriptor(
                toolId = ToolId.TONE_GENERATOR,
                title = "Tone Gen",
                subtitle = "Sine, square & triangle wave synth",
                category = ToolCategory.OPTICS_SOUND,
                icon = Icons.Rounded.GraphicEq,
                accent = AccentTone.INDIGO,
                badge = "PCM",
                isHardwareAvailable = true,
            ),

            // Motion & Field
            ToolDescriptor(
                toolId = ToolId.MAGNETOMETER,
                title = "Metal Detector",
                subtitle = "3-axis µT field, zero & alert ping",
                category = ToolCategory.MOTION_FIELD,
                icon = Icons.Rounded.Waves,
                accent = AccentTone.CORAL,
                badge = "µT FIELD",
                isHardwareAvailable = hasMag,
                availabilityNote = if (!hasMag) "No magnetometer sensor" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_MAGNETIC_FIELD),
            ),
            ToolDescriptor(
                toolId = ToolId.ACCELEROMETER,
                title = "G-Force Meter",
                subtitle = "3-axis acceleration & peak capture",
                category = ToolCategory.MOTION_FIELD,
                icon = Icons.Rounded.NetworkCheck,
                accent = AccentTone.CYAN,
                badge = "m/s²",
                isHardwareAvailable = hasAccel,
                availabilityNote = if (!hasAccel) "No accelerometer sensor" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_ACCELEROMETER),
            ),
            ToolDescriptor(
                toolId = ToolId.GYROSCOPE,
                title = "Gyroscope",
                subtitle = "Angular velocity & 3D gimbal ring",
                category = ToolCategory.MOTION_FIELD,
                icon = Icons.Rounded.RotateRight,
                accent = AccentTone.INDIGO,
                badge = "RAD/S",
                isHardwareAvailable = hasGyro,
                availabilityNote = if (!hasGyro) "No gyroscope sensor" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_GYROSCOPE),
            ),
            ToolDescriptor(
                toolId = ToolId.SEISMOMETER,
                title = "Seismometer",
                subtitle = "Live tremor chart & shock detector",
                category = ToolCategory.MOTION_FIELD,
                icon = Icons.Rounded.Vibration,
                accent = AccentTone.CORAL,
                badge = "TREMOR",
                isHardwareAvailable = hasLinearOrAccel,
                availabilityNote = if (!hasLinearOrAccel) "Requires accelerometer" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_LINEAR_ACCELERATION, Sensor.TYPE_ACCELEROMETER),
            ),

            // Environment
            ToolDescriptor(
                toolId = ToolId.BAROMETER,
                title = "Barometer",
                subtitle = "hPa pressure & barometric altitude",
                category = ToolCategory.ENVIRONMENT,
                icon = Icons.Rounded.Air,
                accent = AccentTone.CYAN,
                badge = "hPa",
                isHardwareAvailable = hasPressure,
                availabilityNote = if (!hasPressure) "No barometer sensor on device" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_PRESSURE),
            ),
            ToolDescriptor(
                toolId = ToolId.GPS_SPEED,
                title = "GPS Speed",
                subtitle = "Speedometer, altitude & coordinates",
                category = ToolCategory.ENVIRONMENT,
                icon = Icons.Rounded.Speed,
                accent = AccentTone.EMERALD,
                badge = "GNSS",
                isHardwareAvailable = hasGps,
                availabilityNote = if (!hasGps) "No GPS hardware detected" else null,
            ),
            ToolDescriptor(
                toolId = ToolId.PROXIMITY_STEPS,
                title = "Prox & Steps",
                subtitle = "Wave proximity trigger & pedometer",
                category = ToolCategory.ENVIRONMENT,
                icon = Icons.Rounded.DirectionsWalk,
                accent = AccentTone.EMERALD,
                badge = "PROX+STEP",
                isHardwareAvailable = hasProx || hasStep,
                availabilityNote = if (!hasProx && !hasStep) "No proximity or step sensor" else null,
                requiredSensorTypes = listOf(Sensor.TYPE_PROXIMITY, Sensor.TYPE_STEP_COUNTER),
            ),

            // Utilities
            ToolDescriptor(
                toolId = ToolId.RULER_CONVERTER,
                title = "Ruler & Units",
                subtitle = "Calibrated cm/in ruler & converter",
                category = ToolCategory.UTILITIES,
                icon = Icons.Rounded.Straighten,
                accent = AccentTone.CYAN,
                badge = "DPI",
                isHardwareAvailable = true,
            ),
            ToolDescriptor(
                toolId = ToolId.STOPWATCH_METRONOME,
                title = "Timer & BPM",
                subtitle = "Lap stopwatch & haptic metronome",
                category = ToolCategory.UTILITIES,
                icon = Icons.Rounded.Timer,
                accent = AccentTone.AMBER,
                badge = "CLOCK",
                isHardwareAvailable = true,
            ),
            ToolDescriptor(
                toolId = ToolId.DISPLAY_TEST,
                title = "Screen Test",
                subtitle = "Dead-pixel sweeps & hex color lab",
                category = ToolCategory.UTILITIES,
                icon = Icons.Rounded.ColorLens,
                accent = AccentTone.INDIGO,
                badge = "RGB",
                isHardwareAvailable = true,
            ),
            ToolDescriptor(
                toolId = ToolId.HAPTIC_TESTER,
                title = "Haptic Lab",
                subtitle = "Motor waveform & pattern diagnostics",
                category = ToolCategory.UTILITIES,
                icon = Icons.Rounded.AccessibilityNew,
                accent = AccentTone.EMERALD,
                badge = "VIBE",
                isHardwareAvailable = true,
            ),
            ToolDescriptor(
                toolId = ToolId.DEVICE_INSPECTOR,
                title = "ARM64 Specs",
                subtitle = "SoC, ABIs, battery, RAM & sensors",
                category = ToolCategory.UTILITIES,
                icon = Icons.Rounded.Memory,
                accent = AccentTone.CYAN,
                badge = "ARMv8",
                isHardwareAvailable = true,
            ),
        )
    }

    private fun detectFlashlight(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            cm.cameraIdList.any { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            false
        }
    }
}
