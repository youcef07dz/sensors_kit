package com.example.hardware

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class TorchController(context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val torchCameraId: String? = try {
        cameraManager?.cameraIdList?.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (_: Exception) {
        null
    }

    val isAvailable: Boolean
        get() = torchCameraId != null

    val maxStrengthLevel: Int = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && torchCameraId != null) {
            cameraManager?.getCameraCharacteristics(torchCameraId)
                ?.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        } else {
            1
        }
    } catch (_: Exception) {
        1
    }

    fun setTorch(enabled: Boolean, strengthLevel: Int = maxStrengthLevel): Boolean {
        val id = torchCameraId ?: return false
        return try {
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrengthLevel > 1) {
                cameraManager?.turnOnTorchWithStrengthLevel(id, strengthLevel.coerceIn(1, maxStrengthLevel))
            } else {
                cameraManager?.setTorchMode(id, enabled)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}

class HapticController(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val hasVibrator: Boolean
        get() = vibrator?.hasVibrator() == true

    val hasAmplitudeControl: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.hasAmplitudeControl() == true
        } else {
            false
        }

    fun tick(enabled: Boolean = true) {
        if (!enabled || !hasVibrator) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(18L, 120))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(18L)
        }
    }

    fun strongClick(enabled: Boolean = true) {
        if (!enabled || !hasVibrator) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(40L, 255))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(40L)
        }
    }

    fun pulse(durationMs: Long, amplitude: Int) {
        if (!hasVibrator) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(
                    durationMs.coerceIn(10L, 2000L),
                    amplitude.coerceIn(1, 255),
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(durationMs.coerceIn(10L, 2000L))
        }
    }

    fun pattern(timings: LongArray) {
        if (!hasVibrator) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(timings, -1)
        }
    }

    fun cancel() {
        vibrator?.cancel()
    }
}

data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val altitudeM: Double,
    val speedMps: Float,
    val bearingDeg: Float,
    val accuracyM: Float,
    val provider: String,
    val hasSpeed: Boolean,
    val hasAltitude: Boolean,
    val hasBearing: Boolean,
    val timeMs: Long,
)

object GpsLocationFlow {

    @SuppressLint("MissingPermission")
    fun observeLocation(context: Context): Flow<GpsReading?> = callbackFlow {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(
                    GpsReading(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        altitudeM = location.altitude,
                        speedMps = location.speed,
                        bearingDeg = location.bearing,
                        accuracyM = location.accuracy,
                        provider = location.provider ?: "gnss",
                        hasSpeed = location.hasSpeed(),
                        hasAltitude = location.hasAltitude(),
                        hasBearing = location.hasBearing(),
                        timeMs = location.time,
                    )
                )
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            val gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val netEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            if (gpsEnabled) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    500L,
                    0f,
                    listener,
                    Looper.getMainLooper(),
                )
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { listener.onLocationChanged(it) }
            }
            if (netEnabled) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1500L,
                    0f,
                    listener,
                    Looper.getMainLooper(),
                )
            }
            if (!gpsEnabled && !netEnabled) {
                trySend(null)
            }
        } catch (_: SecurityException) {
            trySend(null)
        }

        awaitClose {
            try {
                lm.removeUpdates(listener)
            } catch (_: Exception) {
            }
        }
    }
}
