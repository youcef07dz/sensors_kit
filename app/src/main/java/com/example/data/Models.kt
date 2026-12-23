package com.example.data

import androidx.compose.ui.graphics.vector.ImageVector

enum class AppTab(val label: String) {
    TOOLS("Tools"),
    SENSORS("Sensors"),
    DEVICE("Device"),
}

enum class ThemeMode(val label: String) {
    DARK("OLED Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class UnitSystem(val label: String) {
    METRIC("Metric"),
    IMPERIAL("Imperial"),
}

enum class SensorRate(val label: String, val delayMicros: Int) {
    NORMAL("Normal", android.hardware.SensorManager.SENSOR_DELAY_NORMAL),
    UI("Smooth", android.hardware.SensorManager.SENSOR_DELAY_UI),
    GAME("Fast", android.hardware.SensorManager.SENSOR_DELAY_GAME),
}

enum class ToolCategory(val label: String) {
    ALL("All"),
    ORIENTATION("Orientation"),
    OPTICS_SOUND("Light & Sound"),
    MOTION_FIELD("Motion & Field"),
    ENVIRONMENT("Environment"),
    UTILITIES("Utilities"),
}

enum class AccentTone {
    CYAN, AMBER, EMERALD, CORAL, INDIGO
}

enum class ToolId(val id: String) {
    COMPASS("compass"),
    BUBBLE_LEVEL("bubble_level"),
    INCLINOMETER("inclinometer"),
    FLASHLIGHT("flashlight"),
    SOUND_METER("sound_meter"),
    LIGHT_METER("light_meter"),
    TONE_GENERATOR("tone_generator"),
    MAGNETOMETER("magnetometer"),
    ACCELEROMETER("accelerometer"),
    GYROSCOPE("gyroscope"),
    SEISMOMETER("seismometer"),
    BAROMETER("barometer"),
    GPS_SPEED("gps_speed"),
    PROXIMITY_STEPS("proximity_steps"),
    RULER_CONVERTER("ruler_converter"),
    DISPLAY_TEST("display_test"),
    STOPWATCH_METRONOME("stopwatch_metronome"),
    HAPTIC_TESTER("haptic_tester"),
    DEVICE_INSPECTOR("device_inspector"),
}

data class ToolDescriptor(
    val toolId: ToolId,
    val title: String,
    val subtitle: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val accent: AccentTone,
    val badge: String,
    val isHardwareAvailable: Boolean = true,
    val availabilityNote: String? = null,
    val requiredSensorTypes: List<Int> = emptyList(),
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val hapticsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val sensorRate: SensorRate = SensorRate.UI,
    val favoriteIds: Set<String> = setOf(
        ToolId.COMPASS.id,
        ToolId.BUBBLE_LEVEL.id,
        ToolId.FLASHLIGHT.id,
        ToolId.SOUND_METER.id,
    ),
    val levelOffsetX: Float = 0f,
    val levelOffsetY: Float = 0f,
    val soundCalibrationDb: Float = 0f,
    val seaLevelPressureHpa: Float = 1013.25f,
)

data class SensorInfoItem(
    val name: String,
    val vendor: String,
    val type: Int,
    val typeName: String,
    val version: Int,
    val powerMa: Float,
    val maxRange: Float,
    val resolution: Float,
    val isWakeUp: Boolean,
    val minDelayUs: Int,
)

data class BatterySnapshot(
    val levelPct: Int = 0,
    val isCharging: Boolean = false,
    val chargeSource: String = "Battery",
    val health: String = "Unknown",
    val tempC: Float = 0f,
    val voltageMv: Int = 0,
    val technology: String = "Li-ion",
    val currentUa: Int = 0,
)

data class DeviceSnapshot(
    val manufacturer: String = "",
    val model: String = "",
    val device: String = "",
    val board: String = "",
    val hardware: String = "",
    val socInfo: String = "",
    val primaryAbi: String = "",
    val supportedAbis: List<String> = emptyList(),
    val isArm64: Boolean = false,
    val cpuCores: Int = 0,
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val securityPatch: String = "",
    val kernelVersion: String = "",
    val totalRamBytes: Long = 0L,
    val availRamBytes: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val availStorageBytes: Long = 0L,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val densityDpi: Int = 0,
    val xdpi: Float = 0f,
    val ydpi: Float = 0f,
    val refreshRateHz: Float = 60f,
    val hasFlash: Boolean = false,
    val hasVibrator: Boolean = false,
    val hasGps: Boolean = false,
    val hasNfc: Boolean = false,
    val hasBluetooth: Boolean = false,
    val hasBluetoothLe: Boolean = false,
    val hasBiometric: Boolean = false,
    val battery: BatterySnapshot = BatterySnapshot(),
    val sensors: List<SensorInfoItem> = emptyList(),
)
