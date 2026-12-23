package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.AppTab
import com.example.data.DeviceSnapshot
import com.example.data.PreferencesRepository
import com.example.data.SensorRate
import com.example.data.ThemeMode
import com.example.data.ToolCatalog
import com.example.data.ToolCategory
import com.example.data.ToolDescriptor
import com.example.data.ToolId
import com.example.data.UnitSystem
import com.example.hardware.DeviceInfoProvider
import com.example.hardware.HapticController
import com.example.hardware.TorchController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = PreferencesRepository(application)
    val haptics = HapticController(application)
    val torch = TorchController(application)

    val preferences: StateFlow<AppPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppPreferences(),
    )

    val tools: List<ToolDescriptor> = ToolCatalog.buildTools(application)

    private val _activeTab = MutableStateFlow(AppTab.TOOLS)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _activeTool = MutableStateFlow<ToolId?>(null)
    val activeTool: StateFlow<ToolId?> = _activeTool.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(ToolCategory.ALL)
    val selectedCategory: StateFlow<ToolCategory> = _selectedCategory.asStateFlow()

    private val _deviceSnapshot = MutableStateFlow(DeviceInfoProvider.collect(application))
    val deviceSnapshot: StateFlow<DeviceSnapshot> = _deviceSnapshot.asStateFlow()

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openTool(toolId: ToolId) {
        haptics.tick(preferences.value.hapticsEnabled)
        _activeTool.value = toolId
    }

    fun closeTool() {
        _activeTool.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ToolCategory) {
        _selectedCategory.value = category
    }

    fun refreshDeviceInfo() {
        _deviceSnapshot.value = DeviceInfoProvider.collect(getApplication())
    }

    fun refreshBattery() {
        val current = _deviceSnapshot.value
        _deviceSnapshot.value = current.copy(battery = DeviceInfoProvider.readBattery(getApplication()))
    }

    fun toggleFavorite(toolId: String) {
        haptics.tick(preferences.value.hapticsEnabled)
        viewModelScope.launch { prefsRepo.toggleFavorite(toolId) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setUnitSystem(units: UnitSystem) {
        viewModelScope.launch { prefsRepo.setUnitSystem(units) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setKeepScreenOn(enabled) }
    }

    fun setSensorRate(rate: SensorRate) {
        viewModelScope.launch { prefsRepo.setSensorRate(rate) }
    }

    fun setLevelOffsets(offsetX: Float, offsetY: Float) {
        viewModelScope.launch { prefsRepo.setLevelOffsets(offsetX, offsetY) }
    }

    fun setSoundCalibration(offsetDb: Float) {
        viewModelScope.launch { prefsRepo.setSoundCalibration(offsetDb) }
    }

    fun setSeaLevelPressure(hpa: Float) {
        viewModelScope.launch { prefsRepo.setSeaLevelPressure(hpa) }
    }
}
