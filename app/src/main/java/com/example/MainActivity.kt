package com.example

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.data.ThemeMode
import com.example.data.ToolId
import com.example.ui.MainViewModel
import com.example.ui.components.ToolTopBar
import com.example.ui.components.accentColor
import com.example.ui.screens.DeviceScreen
import com.example.ui.screens.LiveSensorsScreen
import com.example.ui.screens.ToolsHomeScreen
import com.example.ui.theme.SensorKitTheme
import com.example.ui.tools.AccelerometerToolContent
import com.example.ui.tools.BarometerToolContent
import com.example.ui.tools.BubbleLevelToolContent
import com.example.ui.tools.CompassToolContent
import com.example.ui.tools.DeviceInspectorToolContent
import com.example.ui.tools.DisplayTestToolContent
import com.example.ui.tools.FlashlightToolContent
import com.example.ui.tools.GpsSpeedToolContent
import com.example.ui.tools.GyroscopeToolContent
import com.example.ui.tools.HapticLabToolContent
import com.example.ui.tools.InclinometerToolContent
import com.example.ui.tools.LightMeterToolContent
import com.example.ui.tools.MagnetometerToolContent
import com.example.ui.tools.ProximityStepsToolContent
import com.example.ui.tools.RulerConverterToolContent
import com.example.ui.tools.SeismometerToolContent
import com.example.ui.tools.SoundMeterToolContent
import com.example.ui.tools.StopwatchMetronomeToolContent
import com.example.ui.tools.ToneGeneratorToolContent
import androidx.compose.foundation.layout.BoxWithConstraints

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            SensorKitTheme(darkTheme = darkTheme) {
                SensorKitApp(vm = vm)
            }
        }
    }
}

@Composable
private fun SensorKitApp(vm: MainViewModel) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val activeToolId by vm.activeTool.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val deviceSnapshot by vm.deviceSnapshot.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    // Manage Keep Screen On while inside an active tool
    DisposableEffect(activeToolId, prefs.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (activeToolId != null && prefs.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == AppTab.DEVICE) {
            vm.refreshBattery()
        }
    }

    if (activeToolId != null) {
        BackHandler { vm.closeTool() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isWideScreen && activeToolId == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accents.cyan,
                                    selectedTextColor = accents.cyan,
                                    indicatorColor = accents.cyan.copy(alpha = 0.14f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWideScreen && activeToolId == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = accents.cyan,
                                    selectedTextColor = accents.cyan,
                                    indicatorColor = accents.cyan.copy(alpha = 0.14f),
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
                        AnimatedContent(
                            targetState = activeToolId,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tool_transition",
                        ) { toolId ->
                            if (toolId != null) {
                                val toolDesc = vm.tools.firstOrNull { it.toolId == toolId }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    if (toolDesc != null) {
                                        ToolTopBar(
                                            title = toolDesc.title,
                                            subtitle = toolDesc.subtitle,
                                            accent = accentColor(toolDesc.accent),
                                            isFavorite = toolId.id in prefs.favoriteIds,
                                            onBack = { vm.closeTool() },
                                            onToggleFavorite = { vm.toggleFavorite(toolId.id) },
                                        )
                                        HorizontalDivider(color = accents.border.copy(alpha = 0.55f))
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        when (toolId) {
                                            ToolId.COMPASS -> CompassToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                                haptics = vm.haptics,
                                                hapticsEnabled = prefs.hapticsEnabled,
                                            )
                                            ToolId.BUBBLE_LEVEL -> BubbleLevelToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                                offsetX = prefs.levelOffsetX,
                                                offsetY = prefs.levelOffsetY,
                                                onSaveOffsets = vm::setLevelOffsets,
                                                haptics = vm.haptics,
                                                hapticsEnabled = prefs.hapticsEnabled,
                                            )
                                            ToolId.INCLINOMETER -> InclinometerToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                                haptics = vm.haptics,
                                                hapticsEnabled = prefs.hapticsEnabled,
                                            )
                                            ToolId.FLASHLIGHT -> FlashlightToolContent(
                                                torch = vm.torch,
                                                haptics = vm.haptics,
                                                hapticsEnabled = prefs.hapticsEnabled,
                                            )
                                            ToolId.SOUND_METER -> SoundMeterToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                calibrationDb = prefs.soundCalibrationDb,
                                                onSaveCalibration = vm::setSoundCalibration,
                                            )
                                            ToolId.LIGHT_METER -> LightMeterToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                                unitSystem = prefs.unitSystem,
                                            )
                                            ToolId.TONE_GENERATOR -> ToneGeneratorToolContent()
                                            ToolId.MAGNETOMETER -> MagnetometerToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                                haptics = vm.haptics,
                                                hapticsEnabled = prefs.hapticsEnabled,
                                            )
                                            ToolId.ACCELEROMETER -> AccelerometerToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                            )
                                            ToolId.GYROSCOPE -> GyroscopeToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                            )
                                            ToolId.SEISMOMETER -> SeismometerToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                            )
                                            ToolId.BAROMETER -> BarometerToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                                unitSystem = prefs.unitSystem,
                                                seaLevelHpa = prefs.seaLevelPressureHpa,
                                                onSaveSeaLevel = vm::setSeaLevelPressure,
                                            )
                                            ToolId.GPS_SPEED -> GpsSpeedToolContent(
                                                isAvailable = toolDesc?.isHardwareAvailable == true,
                                                unitSystem = prefs.unitSystem,
                                            )
                                            ToolId.PROXIMITY_STEPS -> ProximityStepsToolContent(
                                                sensorDelayUs = prefs.sensorRate.delayMicros,
                                                haptics = vm.haptics,
                                                hapticsEnabled = prefs.hapticsEnabled,
                                            )
                                            ToolId.RULER_CONVERTER -> RulerConverterToolContent()
                                            ToolId.STOPWATCH_METRONOME -> StopwatchMetronomeToolContent(
                                                haptics = vm.haptics,
                                                hapticsEnabled = prefs.hapticsEnabled,
                                            )
                                            ToolId.DISPLAY_TEST -> DisplayTestToolContent()
                                            ToolId.HAPTIC_TESTER -> HapticLabToolContent(haptics = vm.haptics)
                                            ToolId.DEVICE_INSPECTOR -> DeviceInspectorToolContent(snapshot = deviceSnapshot)
                                        }
                                    }
                                }
                            } else {
                                when (activeTab) {
                                    AppTab.TOOLS -> ToolsHomeScreen(
                                        tools = vm.tools,
                                        favoriteIds = prefs.favoriteIds,
                                        searchQuery = searchQuery,
                                        selectedCategory = selectedCategory,
                                        deviceSnapshot = deviceSnapshot,
                                        onSearchChange = vm::setSearchQuery,
                                        onCategorySelect = vm::selectCategory,
                                        onToolClick = vm::openTool,
                                        onToggleFavorite = vm::toggleFavorite,
                                    )
                                    AppTab.SENSORS -> LiveSensorsScreen(
                                        installedSensors = deviceSnapshot.sensors,
                                        sensorRate = prefs.sensorRate,
                                        onRateChange = vm::setSensorRate,
                                        onOpenTool = vm::openTool,
                                    )
                                    AppTab.DEVICE -> DeviceScreen(
                                        snapshot = deviceSnapshot,
                                        preferences = prefs,
                                        onRefresh = vm::refreshDeviceInfo,
                                        onThemeModeChange = vm::setThemeMode,
                                        onUnitSystemChange = vm::setUnitSystem,
                                        onHapticsChange = vm::setHapticsEnabled,
                                        onKeepScreenOnChange = vm::setKeepScreenOn,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.TOOLS -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
    AppTab.SENSORS -> if (selected) Icons.Rounded.Sensors else Icons.Outlined.Sensors
    AppTab.DEVICE -> if (selected) Icons.Rounded.Memory else Icons.Outlined.Memory
}
