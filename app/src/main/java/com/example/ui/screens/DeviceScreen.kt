package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.DeviceSnapshot
import com.example.data.ThemeMode
import com.example.data.UnitSystem
import com.example.ui.components.InstrumentCard
import com.example.ui.components.MetricReadoutBox
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SensorKitTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceScreen(
    snapshot: DeviceSnapshot,
    preferences: AppPreferences,
    onRefresh: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUnitSystemChange: (UnitSystem) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = SensorKitTheme.accents
    val ramUsed = (snapshot.totalRamBytes - snapshot.availRamBytes).coerceAtLeast(0L)
    val ramRatio = if (snapshot.totalRamBytes > 0) ramUsed.toFloat() / snapshot.totalRamBytes else 0f
    val storageUsed = (snapshot.totalStorageBytes - snapshot.availStorageBytes).coerceAtLeast(0L)
    val storageRatio = if (snapshot.totalStorageBytes > 0) storageUsed.toFloat() / snapshot.totalStorageBytes else 0f

    val batteryTempDisplay = if (preferences.unitSystem == UnitSystem.METRIC) {
        String.format(Locale.US, "%.1f °C", snapshot.battery.tempC)
    } else {
        String.format(Locale.US, "%.1f °F", snapshot.battery.tempC * 9f / 5f + 32f)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Device & Options",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${snapshot.manufacturer} ${snapshot.model}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_device_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh telemetry",
                        tint = accents.cyan,
                    )
                }
            }
        }

        // ARM64 / ARMv8 Architecture Showcase Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accents.cyan.copy(alpha = 0.14f),
                                    Color.Transparent,
                                )
                            )
                        )
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = accents.cyan,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = "Architecture & SoC",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        StatusPill(
                            label = if (snapshot.isArm64) "ARMv8-A 64-bit" else "32-bit",
                            color = if (snapshot.isArm64) accents.emerald else accents.amber,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricReadoutBox(
                            label = "Primary ABI",
                            value = snapshot.primaryAbi,
                            accent = accents.cyan,
                            modifier = Modifier.weight(1f),
                        )
                        MetricReadoutBox(
                            label = "CPU Cores",
                            value = "${snapshot.cpuCores}",
                            unit = "threads",
                            accent = accents.emerald,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SpecLine("SoC / Hardware", snapshot.socInfo)
                    SpecLine("Supported ABIs", snapshot.supportedAbis.joinToString(", "))
                    SpecLine("Board / Device", "${snapshot.board} (${snapshot.device})")
                    SpecLine("Android OS", "${snapshot.androidVersion} (API ${snapshot.apiLevel})")
                    SpecLine("Security Patch", snapshot.securityPatch)
                    SpecLine("Kernel", snapshot.kernelVersion)
                }
            }
        }

        // Battery Telemetry
        item {
            InstrumentCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = accents.amber,
                        )
                        Text(
                            text = "Battery Telemetry",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    StatusPill(
                        label = snapshot.battery.chargeSource,
                        color = if (snapshot.battery.isCharging) accents.emerald else accents.amber,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricReadoutBox(
                        label = "Charge",
                        value = "${snapshot.battery.levelPct}",
                        unit = "%",
                        accent = if (snapshot.battery.levelPct > 20) accents.emerald else accents.coral,
                        modifier = Modifier.weight(1f),
                    )
                    MetricReadoutBox(
                        label = "Temp",
                        value = batteryTempDisplay,
                        accent = accents.amber,
                        modifier = Modifier.weight(1f),
                    )
                    MetricReadoutBox(
                        label = "Voltage",
                        value = "${snapshot.battery.voltageMv}",
                        unit = "mV",
                        accent = accents.cyan,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                SpecLine("Health", snapshot.battery.health)
                SpecLine("Technology", snapshot.battery.technology)
                if (snapshot.battery.currentUa != 0) {
                    SpecLine("Current Draw", "${snapshot.battery.currentUa / 1000} mA")
                }
            }
        }

        // Memory & Storage
        item {
            InstrumentCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = accents.indigo,
                    )
                    Text("Memory & Display", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
                UsageBar(
                    label = "RAM Usage",
                    detail = "${formatBytesGb(ramUsed)} / ${formatBytesGb(snapshot.totalRamBytes)}",
                    ratio = ramRatio,
                    color = accents.cyan,
                )
                Spacer(modifier = Modifier.height(12.dp))
                UsageBar(
                    label = "Internal Storage",
                    detail = "${formatBytesGb(storageUsed)} / ${formatBytesGb(snapshot.totalStorageBytes)}",
                    ratio = storageRatio,
                    color = accents.indigo,
                )
                Spacer(modifier = Modifier.height(12.dp))
                SpecLine("Resolution", "${snapshot.widthPx} × ${snapshot.heightPx} px")
                SpecLine("Density / DPI", "${snapshot.densityDpi} dpi (X:${snapshot.xdpi.toInt()} / Y:${snapshot.ydpi.toInt()})")
                SpecLine("Refresh Rate", String.format(Locale.US, "%.1f Hz", snapshot.refreshRateHz))
            }
        }

        // Hardware Feature Flags
        item {
            InstrumentCard {
                Text("Hardware Capabilities", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CapabilityChip("LED Flash", snapshot.hasFlash)
                    CapabilityChip("Vibrator", snapshot.hasVibrator)
                    CapabilityChip("GPS / GNSS", snapshot.hasGps)
                    CapabilityChip("Bluetooth", snapshot.hasBluetooth)
                    CapabilityChip("BLE", snapshot.hasBluetoothLe)
                    CapabilityChip("NFC", snapshot.hasNfc)
                    CapabilityChip("Biometric", snapshot.hasBiometric)
                }
            }
        }

        // App Preferences
        item {
            InstrumentCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = accents.cyan,
                    )
                    Text("Toolbox Options", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "THEME",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == preferences.themeMode
                        FilterChip(
                            selected = selected,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accents.cyan.copy(alpha = 0.16f),
                                selectedLabelColor = accents.cyan,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = accents.border,
                                selectedBorderColor = accents.cyan.copy(alpha = 0.55f),
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "UNITS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnitSystem.entries.forEach { unit ->
                        val selected = unit == preferences.unitSystem
                        FilterChip(
                            selected = selected,
                            onClick = { onUnitSystemChange(unit) },
                            label = { Text(unit.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accents.emerald.copy(alpha = 0.16f),
                                selectedLabelColor = accents.emerald,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = accents.border,
                                selectedBorderColor = accents.emerald.copy(alpha = 0.55f),
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = accents.border.copy(alpha = 0.5f))
                ToggleOptionRow(
                    title = "Haptic Feedback",
                    subtitle = "Ticks for level lock, compass lock & metronome",
                    checked = preferences.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                )
                HorizontalDivider(color = accents.border.copy(alpha = 0.5f))
                ToggleOptionRow(
                    title = "Keep Screen On",
                    subtitle = "Prevent sleep while reading live instruments",
                    checked = preferences.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun UsageBar(label: String, detail: String, ratio: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                detail,
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = SensorKitTheme.accents.surfaceHigh,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
private fun CapabilityChip(name: String, available: Boolean) {
    val a = SensorKitTheme.accents
    val color = if (available) a.emerald else a.textMuted
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (available) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatBytesGb(bytes: Long): String {
    if (bytes <= 0L) return "0 GB"
    return String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
