package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sensorKitDataStore: DataStore<Preferences> by preferencesDataStore(name = "sensorkit_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SENSOR_RATE = stringPreferencesKey("sensor_rate")
        val FAVORITES = stringSetPreferencesKey("favorite_tool_ids")
        val LEVEL_OFFSET_X = floatPreferencesKey("level_offset_x")
        val LEVEL_OFFSET_Y = floatPreferencesKey("level_offset_y")
        val SOUND_CAL_DB = floatPreferencesKey("sound_cal_db")
        val SEA_LEVEL_HPA = floatPreferencesKey("sea_level_hpa")
    }

    val preferencesFlow: Flow<AppPreferences> = context.sensorKitDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.DARK,
            unitSystem = prefs[Keys.UNIT_SYSTEM]?.let { name ->
                UnitSystem.entries.firstOrNull { it.name == name }
            } ?: UnitSystem.METRIC,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            sensorRate = prefs[Keys.SENSOR_RATE]?.let { name ->
                SensorRate.entries.firstOrNull { it.name == name }
            } ?: SensorRate.UI,
            favoriteIds = prefs[Keys.FAVORITES] ?: setOf(
                ToolId.COMPASS.id,
                ToolId.BUBBLE_LEVEL.id,
                ToolId.FLASHLIGHT.id,
                ToolId.SOUND_METER.id,
            ),
            levelOffsetX = prefs[Keys.LEVEL_OFFSET_X] ?: 0f,
            levelOffsetY = prefs[Keys.LEVEL_OFFSET_Y] ?: 0f,
            soundCalibrationDb = prefs[Keys.SOUND_CAL_DB] ?: 0f,
            seaLevelPressureHpa = prefs[Keys.SEA_LEVEL_HPA] ?: 1013.25f,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sensorKitDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUnitSystem(units: UnitSystem) {
        context.sensorKitDataStore.edit { it[Keys.UNIT_SYSTEM] = units.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.sensorKitDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.sensorKitDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setSensorRate(rate: SensorRate) {
        context.sensorKitDataStore.edit { it[Keys.SENSOR_RATE] = rate.name }
    }

    suspend fun toggleFavorite(toolId: String) {
        context.sensorKitDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: setOf(
                ToolId.COMPASS.id,
                ToolId.BUBBLE_LEVEL.id,
                ToolId.FLASHLIGHT.id,
                ToolId.SOUND_METER.id,
            )
            prefs[Keys.FAVORITES] = if (toolId in current) current - toolId else current + toolId
        }
    }

    suspend fun setLevelOffsets(offsetX: Float, offsetY: Float) {
        context.sensorKitDataStore.edit { prefs ->
            prefs[Keys.LEVEL_OFFSET_X] = offsetX
            prefs[Keys.LEVEL_OFFSET_Y] = offsetY
        }
    }

    suspend fun setSoundCalibration(offsetDb: Float) {
        context.sensorKitDataStore.edit { it[Keys.SOUND_CAL_DB] = offsetDb }
    }

    suspend fun setSeaLevelPressure(hpa: Float) {
        context.sensorKitDataStore.edit { it[Keys.SEA_LEVEL_HPA] = hpa }
    }
}
