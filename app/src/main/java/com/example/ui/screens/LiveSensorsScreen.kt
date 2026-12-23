package com.example.ui.screens

import android.hardware.Sensor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SensorInfoItem
import com.example.data.SensorRate
import com.example.data.ToolId
import com.example.hardware.RawSensorReading
import com.example.hardware.SensorFlowFactory
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SensorKitTheme
import kotlinx.coroutines.flow.emptyFlow
import java.util.Locale

@Composable
fun LiveSensorsScreen(
    installedSensors: List<SensorInfoItem>,
    sensorRate: SensorRate,
    onRateChange: (SensorRate) -> Unit,
    onOpenTool: (ToolId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isStreaming by remember { mutableStateOf(true) }
    val accents = SensorKitTheme.accents

    val liveMap by remember(context, isStreaming, sensorRate) {
        if (isStreaming) {
            SensorFlowFactory.observeAllSensorsSnapshot(context, sensorRate.delayMicros)
        } else {
            emptyFlow()
        }
    }.collectAsStateWithLifecycle(initialValue = emptyMap())

    val uniqueSensors = remember(installedSensors) {
        installedSensors.distinctBy { it.type }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Live Sensors",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${installedSensors.size} hardware sensors reporting",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusPill(
                        label = if (isStreaming) "LIVE" else "PAUSED",
                        color = if (isStreaming) accents.emerald else accents.amber,
                        pulsing = isStreaming,
                    )
                    IconButton(
                        onClick = { isStreaming = !isStreaming },
                        modifier = Modifier.testTag("toggle_sensor_stream_button"),
                    ) {
                        Icon(
                            imageVector = if (isStreaming) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isStreaming) "Pause stream" else "Resume stream",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        }

        // Rate Selector
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SensorRate.entries.forEach { rate ->
                    val selected = rate == sensorRate
                    FilterChip(
                        selected = selected,
                        onClick = { onRateChange(rate) },
                        label = {
                            Text(
                                text = rate.label,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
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
        }

        items(uniqueSensors, key = { "${it.type}_${it.name}" }) { sensor ->
            val reading = liveMap[sensor.type]
            val linkedTool = linkedToolForSensor(sensor.type)
            val accent = accentForSensor(sensor.type)
            SensorLiveRowCard(
                sensor = sensor,
                reading = reading,
                accent = accent,
                onClick = linkedTool?.let { tool -> { onOpenTool(tool) } },
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SensorLiveRowCard(
    sensor: SensorInfoItem,
    reading: RawSensorReading?,
    accent: Color,
    onClick: (() -> Unit)?,
) {
    val accents = SensorKitTheme.accents
    val valueText = remember(reading, sensor.type) {
        formatSensorValues(sensor.type, reading)
    }

    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (reading != null) accent else accents.textMuted)
                    )
                    Column {
                        Text(
                            text = sensor.typeName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${sensor.vendor} · ${sensor.name}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = accents.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open tool",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = if (reading != null) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = String.format(Locale.US, "%.2f mA", sensor.powerMa),
                    style = MaterialTheme.typography.labelSmall,
                    color = accents.textMuted,
                )
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accents.border),
            content = content,
        )
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accents.border),
            content = content,
        )
    }
}

private fun formatSensorValues(type: Int, reading: RawSensorReading?): String {
    if (reading == null) return "Event-driven / waiting…"
    val v = reading.values
    return when (type) {
        Sensor.TYPE_LIGHT -> String.format(Locale.US, "%.1f lx", v.getOrElse(0) { 0f })
        Sensor.TYPE_PRESSURE -> String.format(Locale.US, "%.2f hPa", v.getOrElse(0) { 0f })
        Sensor.TYPE_PROXIMITY -> String.format(Locale.US, "%.1f cm", v.getOrElse(0) { 0f })
        Sensor.TYPE_STEP_COUNTER -> String.format(Locale.US, "%.0f steps", v.getOrElse(0) { 0f })
        Sensor.TYPE_RELATIVE_HUMIDITY -> String.format(Locale.US, "%.1f %%", v.getOrElse(0) { 0f })
        Sensor.TYPE_AMBIENT_TEMPERATURE -> String.format(Locale.US, "%.1f °C", v.getOrElse(0) { 0f })
        Sensor.TYPE_MAGNETIC_FIELD -> String.format(
            Locale.US,
            "X:%.1f  Y:%.1f  Z:%.1f µT",
            v.getOrElse(0) { 0f }, v.getOrElse(1) { 0f }, v.getOrElse(2) { 0f },
        )
        Sensor.TYPE_GYROSCOPE -> String.format(
            Locale.US,
            "X:%.2f  Y:%.2f  Z:%.2f rad/s",
            v.getOrElse(0) { 0f }, v.getOrElse(1) { 0f }, v.getOrElse(2) { 0f },
        )
        Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GRAVITY, Sensor.TYPE_LINEAR_ACCELERATION -> String.format(
            Locale.US,
            "X:%.2f  Y:%.2f  Z:%.2f m/s²",
            v.getOrElse(0) { 0f }, v.getOrElse(1) { 0f }, v.getOrElse(2) { 0f },
        )
        else -> v.take(3).joinToString("  ") { String.format(Locale.US, "%.2f", it) }
    }
}

private fun linkedToolForSensor(type: Int): ToolId? = when (type) {
    Sensor.TYPE_ACCELEROMETER -> ToolId.ACCELEROMETER
    Sensor.TYPE_GRAVITY -> ToolId.BUBBLE_LEVEL
    Sensor.TYPE_LINEAR_ACCELERATION -> ToolId.SEISMOMETER
    Sensor.TYPE_GYROSCOPE -> ToolId.GYROSCOPE
    Sensor.TYPE_MAGNETIC_FIELD -> ToolId.MAGNETOMETER
    Sensor.TYPE_ROTATION_VECTOR -> ToolId.COMPASS
    Sensor.TYPE_LIGHT -> ToolId.LIGHT_METER
    Sensor.TYPE_PRESSURE -> ToolId.BAROMETER
    Sensor.TYPE_PROXIMITY, Sensor.TYPE_STEP_COUNTER -> ToolId.PROXIMITY_STEPS
    else -> null
}

@Composable
private fun accentForSensor(type: Int): Color {
    val a = SensorKitTheme.accents
    return when (type) {
        Sensor.TYPE_MAGNETIC_FIELD -> a.coral
        Sensor.TYPE_LIGHT, Sensor.TYPE_AMBIENT_TEMPERATURE -> a.amber
        Sensor.TYPE_PRESSURE, Sensor.TYPE_PROXIMITY, Sensor.TYPE_STEP_COUNTER -> a.emerald
        Sensor.TYPE_GYROSCOPE, Sensor.TYPE_ROTATION_VECTOR -> a.indigo
        else -> a.cyan
    }
}
