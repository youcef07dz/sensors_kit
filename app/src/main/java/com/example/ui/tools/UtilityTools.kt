package com.example.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DeviceSnapshot
import com.example.hardware.HapticController
import com.example.ui.components.InstrumentCard
import com.example.ui.components.MetricReadoutBox
import com.example.ui.components.StatusPill
import com.example.ui.components.UnavailableSensorBanner
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SensorKitTheme
import kotlinx.coroutines.delay
import java.util.Locale

private enum class ConverterGroup(val label: String) {
    LENGTH("Length"),
    MASS("Weight"),
    TEMP("Temp"),
    SPEED("Speed"),
    PRESSURE("Pressure"),
}

@Composable
fun RulerConverterToolContent() {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents
    val ydpi = remember(context) { context.resources.displayMetrics.ydpi.coerceAtLeast(72f) }
    var activeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                label = { Text("Screen Ruler") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accents.cyan.copy(alpha = 0.18f),
                    selectedLabelColor = accents.cyan,
                ),
            )
            FilterChip(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                label = { Text("Unit Converter") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accents.cyan.copy(alpha = 0.18f),
                    selectedLabelColor = accents.cyan,
                ),
            )
        }

        if (activeTab == 0) {
            StatusPill(label = "CALIBRATED AT ${ydpi.toInt()} YDPI", color = accents.cyan)
            val tickColor = MaterialTheme.colorScheme.onSurface
            val accentCyan = accents.cyan
            val accentAmber = accents.amber
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, accents.border),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                    val pxPerInch = ydpi
                    val pxPerMm = pxPerInch / 25.4f
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.argb(
                            (tickColor.alpha * 255).toInt(),
                            (tickColor.red * 255).toInt(),
                            (tickColor.green * 255).toInt(),
                            (tickColor.blue * 255).toInt(),
                        )
                        textSize = 30f
                        isAntiAlias = true
                    }

                    // Left edge: Centimeters / Millimeters
                    var mm = 0
                    while (mm * pxPerMm <= size.height) {
                        val y = mm * pxPerMm
                        val isCm = mm % 10 == 0
                        val isHalf = mm % 5 == 0
                        val len = when {
                            isCm -> 68f
                            isHalf -> 44f
                            else -> 24f
                        }
                        drawLine(
                            color = if (isCm) accentCyan else tickColor.copy(alpha = 0.6f),
                            start = Offset(0f, y),
                            end = Offset(len, y),
                            strokeWidth = if (isCm) 3.5f else 1.8f,
                        )
                        if (isCm) {
                            drawContext.canvas.nativeCanvas.drawText("${mm / 10} cm", len + 12f, y + 10f, paint)
                        }
                        mm++
                    }

                    // Right edge: Inches (1/8 in ticks)
                    var eighth = 0
                    while (eighth * (pxPerInch / 8f) <= size.height) {
                        val y = eighth * (pxPerInch / 8f)
                        val isInch = eighth % 8 == 0
                        val isHalf = eighth % 4 == 0
                        val len = when {
                            isInch -> 68f
                            isHalf -> 46f
                            else -> 26f
                        }
                        drawLine(
                            color = if (isInch) accentAmber else tickColor.copy(alpha = 0.6f),
                            start = Offset(size.width, y),
                            end = Offset(size.width - len, y),
                            strokeWidth = if (isInch) 3.5f else 1.8f,
                        )
                        if (isInch) {
                            drawContext.canvas.nativeCanvas.drawText("${eighth / 8} in", size.width - len - 74f, y + 10f, paint)
                        }
                        eighth++
                    }
                }
            }
        } else {
            UnitConverterPanel()
        }
    }
}

@Composable
private fun UnitConverterPanel() {
    val accents = SensorKitTheme.accents
    var group by remember { mutableStateOf(ConverterGroup.LENGTH) }
    var inputText by remember { mutableStateOf("10") }
    val input = inputText.toDoubleOrNull() ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ConverterGroup.entries.forEach { g ->
                FilterChip(
                    selected = group == g,
                    onClick = { group = g },
                    label = { Text(g.label, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        OutlinedTextField(
            value = inputText,
            onValueChange = { if (it.length <= 12) inputText = it },
            label = {
                Text(
                    when (group) {
                        ConverterGroup.LENGTH -> "Value in meters (m)"
                        ConverterGroup.MASS -> "Value in kilograms (kg)"
                        ConverterGroup.TEMP -> "Value in Celsius (°C)"
                        ConverterGroup.SPEED -> "Value in km/h"
                        ConverterGroup.PRESSURE -> "Value in hPa"
                    }
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        InstrumentCard {
            val conversions = when (group) {
                ConverterGroup.LENGTH -> listOf(
                    "Centimeters" to String.format(Locale.US, "%.2f cm", input * 100.0),
                    "Kilometers" to String.format(Locale.US, "%.4f km", input / 1000.0),
                    "Inches" to String.format(Locale.US, "%.2f in", input * 39.37008),
                    "Feet" to String.format(Locale.US, "%.3f ft", input * 3.28084),
                    "Miles" to String.format(Locale.US, "%.5f mi", input * 0.000621371),
                )
                ConverterGroup.MASS -> listOf(
                    "Grams" to String.format(Locale.US, "%.1f g", input * 1000.0),
                    "Ounces" to String.format(Locale.US, "%.2f oz", input * 35.27396),
                    "Pounds" to String.format(Locale.US, "%.3f lb", input * 2.20462),
                    "Metric Tons" to String.format(Locale.US, "%.4f t", input / 1000.0),
                )
                ConverterGroup.TEMP -> listOf(
                    "Fahrenheit" to String.format(Locale.US, "%.2f °F", input * 9.0 / 5.0 + 32.0),
                    "Kelvin" to String.format(Locale.US, "%.2f K", input + 273.15),
                )
                ConverterGroup.SPEED -> listOf(
                    "m/s" to String.format(Locale.US, "%.2f m/s", input / 3.6),
                    "mph" to String.format(Locale.US, "%.2f mph", input * 0.621371),
                    "Knots" to String.format(Locale.US, "%.2f kn", input * 0.539957),
                )
                ConverterGroup.PRESSURE -> listOf(
                    "inHg" to String.format(Locale.US, "%.3f inHg", input * 0.02953),
                    "PSI" to String.format(Locale.US, "%.3f psi", input * 0.0145038),
                    "Bar" to String.format(Locale.US, "%.4f bar", input / 1000.0),
                    "atm" to String.format(Locale.US, "%.4f atm", input / 1013.25),
                )
            }
            conversions.forEachIndexed { idx, (label, valStr) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(valStr, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold, color = accents.cyan)
                }
                if (idx != conversions.lastIndex) HorizontalDivider(color = accents.border.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun StopwatchMetronomeToolContent(
    haptics: HapticController,
    hapticsEnabled: Boolean,
) {
    val accents = SensorKitTheme.accents
    var mode by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == 0,
                onClick = { mode = 0 },
                label = { Text("Stopwatch") },
            )
            FilterChip(
                selected = mode == 1,
                onClick = { mode = 1 },
                label = { Text("Metronome BPM") },
            )
        }

        if (mode == 0) {
            var running by remember { mutableStateOf(false) }
            var elapsedMs by remember { mutableLongStateOf(0L) }
            var lastStartMs by remember { mutableLongStateOf(0L) }
            val laps = remember { mutableStateListOf<Long>() }

            LaunchedEffect(running) {
                if (running) {
                    lastStartMs = System.nanoTime() / 1_000_000L - elapsedMs
                    while (running) {
                        elapsedMs = (System.nanoTime() / 1_000_000L) - lastStartMs
                        delay(31L)
                    }
                }
            }

            val mins = (elapsedMs / 60000L)
            val secs = (elapsedMs / 1000L) % 60L
            val hundredths = (elapsedMs % 1000L) / 10L

            Text(
                text = String.format(Locale.US, "%02d:%02d.%02d", mins, secs, hundredths),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 52.sp,
                color = if (running) accents.amber else MaterialTheme.colorScheme.onBackground,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        haptics.tick(hapticsEnabled)
                        running = !running
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (running) accents.coral else accents.emerald),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Text(if (running) "Pause" else "Start", color = Color(0xFF0A0A0A), fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        if (running) {
                            laps.add(0, elapsedMs)
                            haptics.tick(hapticsEnabled)
                        } else {
                            elapsedMs = 0L
                            laps.clear()
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Text(if (running) "Lap" else "Reset")
                }
            }

            if (laps.isNotEmpty()) {
                InstrumentCard {
                    Text("Lap Splits", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    laps.take(12).forEachIndexed { idx, lapMs ->
                        val lm = lapMs / 60000L
                        val ls = (lapMs / 1000L) % 60L
                        val lh = (lapMs % 1000L) / 10L
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("LAP ${laps.size - idx}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format(Locale.US, "%02d:%02d.%02d", lm, ls, lh),
                                fontFamily = JetBrainsMonoFontFamily,
                                color = accents.amber,
                            )
                        }
                    }
                }
            }
        } else {
            var bpm by remember { mutableFloatStateOf(120f) }
            var beatsPerBar by remember { mutableIntStateOf(4) }
            var playing by remember { mutableStateOf(false) }
            var currentBeat by remember { mutableIntStateOf(0) }
            var lastTapMs by remember { mutableLongStateOf(0L) }

            LaunchedEffect(playing, bpm, beatsPerBar) {
                if (playing) {
                    currentBeat = 0
                    while (true) {
                        val isAccent = currentBeat == 0
                        if (isAccent) haptics.strongClick(hapticsEnabled) else haptics.tick(hapticsEnabled)
                        val interval = (60_000f / bpm.coerceIn(40f, 220f)).toLong()
                        delay(interval)
                        currentBeat = (currentBeat + 1) % beatsPerBar
                    }
                }
            }

            Text(
                text = "${bpm.toInt()} BPM",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 52.sp,
                color = accents.amber,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(beatsPerBar) { idx ->
                    val active = playing && idx == currentBeat
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    active && idx == 0 -> accents.coral
                                    active -> accents.amber
                                    else -> accents.surfaceHigh
                                }
                            )
                    )
                }
            }

            InstrumentCard {
                Text("Tempo", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = bpm,
                    onValueChange = { bpm = it },
                    valueRange = 40f..220f,
                    colors = SliderDefaults.colors(thumbColor = accents.amber, activeTrackColor = accents.amber),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 6).forEach { b ->
                        FilterChip(
                            selected = beatsPerBar == b,
                            onClick = { beatsPerBar = b; currentBeat = 0 },
                            label = { Text("$b/4") },
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { playing = !playing },
                    colors = ButtonDefaults.buttonColors(containerColor = if (playing) accents.coral else accents.amber),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Text(if (playing) "Stop" else "Start Beat", color = Color(0xFF0A0A0A), fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val delta = now - lastTapMs
                        if (delta in 250L..2000L) {
                            bpm = (60000f / delta).coerceIn(40f, 220f)
                        }
                        lastTapMs = now
                        haptics.tick(hapticsEnabled)
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Text("Tap Tempo")
                }
            }
        }
    }
}

@Composable
fun DisplayTestToolContent() {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents
    var fullscreenIdx by remember { mutableIntStateOf(-1) }
    var red by remember { mutableFloatStateOf(34f) }
    var green by remember { mutableFloatStateOf(211f) }
    var blue by remember { mutableFloatStateOf(238f) }

    val testScreens = listOf(
        "Red" to Color(0xFFFF0000),
        "Green" to Color(0xFF00FF00),
        "Blue" to Color(0xFF0000FF),
        "White" to Color.White,
        "Black" to Color.Black,
        "Gray 50%" to Color(0xFF808080),
        "Cyan" to Color(0xFF00FFFF),
        "Magenta" to Color(0xFFFF00FF),
    )

    if (fullscreenIdx >= 0) {
        val (label, col) = testScreens[fullscreenIdx % testScreens.size]
        Dialog(
            onDismissRequest = { fullscreenIdx = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(col)
                    .clickable {
                        if (fullscreenIdx >= testScreens.lastIndex) fullscreenIdx = -1
                        else fullscreenIdx++
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.padding(bottom = 28.dp),
                ) {
                    Text(
                        "$label (${fullscreenIdx + 1}/${testScreens.size}) · Tap for next",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    val mixedColor = Color(red.toInt(), green.toInt(), blue.toInt())
    val hexStr = String.format(Locale.US, "#%02X%02X%02X", red.toInt(), green.toInt(), blue.toInt())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        InstrumentCard {
            Text("Dead-Pixel & Uniformity Test", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Cycles full-screen primary colors, white, pure OLED black, and neutral gray to inspect for stuck pixels or burn-in.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { fullscreenIdx = 0 },
                colors = ButtonDefaults.buttonColors(containerColor = accents.indigo),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text("Start Full-Screen Sweep", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(8.dp))) {
                testScreens.forEachIndexed { idx, (_, c) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(c)
                            .clickable { fullscreenIdx = idx }
                    )
                }
            }
        }

        InstrumentCard {
            Text("RGB Color Lab", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(mixedColor),
                contentAlignment = Alignment.Center,
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.5f)) {
                    Text(
                        hexStr,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("RED ${red.toInt()}", style = MaterialTheme.typography.labelSmall, color = accents.coral)
            Slider(value = red, onValueChange = { red = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = accents.coral, activeTrackColor = accents.coral))
            Text("GREEN ${green.toInt()}", style = MaterialTheme.typography.labelSmall, color = accents.emerald)
            Slider(value = green, onValueChange = { green = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = accents.emerald, activeTrackColor = accents.emerald))
            Text("BLUE ${blue.toInt()}", style = MaterialTheme.typography.labelSmall, color = accents.cyan)
            Slider(value = blue, onValueChange = { blue = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = accents.cyan, activeTrackColor = accents.cyan))
            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Hex Color", hexStr))
                    Toast.makeText(context, "$hexStr copied", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy $hexStr")
            }
        }
    }
}

@Composable
fun HapticLabToolContent(haptics: HapticController) {
    val accents = SensorKitTheme.accents
    var durationMs by remember { mutableFloatStateOf(120f) }
    var amplitude by remember { mutableFloatStateOf(200f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!haptics.hasVibrator) {
            UnavailableSensorBanner(
                title = "No Vibration Motor",
                message = "This device does not report a hardware vibrator motor.",
            )
            return@Column
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(label = "MOTOR READY", color = accents.emerald, pulsing = true)
            StatusPill(
                label = if (haptics.hasAmplitudeControl) "AMPLITUDE CTRL" else "BASIC ON/OFF",
                color = if (haptics.hasAmplitudeControl) accents.cyan else accents.amber,
            )
        }

        InstrumentCard {
            Text("Custom Pulse", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Duration", style = MaterialTheme.typography.titleSmall)
                Text("${durationMs.toInt()} ms", style = MaterialTheme.typography.labelLarge, color = accents.emerald)
            }
            Slider(
                value = durationMs,
                onValueChange = { durationMs = it },
                valueRange = 15f..1000f,
                colors = SliderDefaults.colors(thumbColor = accents.emerald, activeTrackColor = accents.emerald),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Intensity", style = MaterialTheme.typography.titleSmall)
                Text("${amplitude.toInt()} / 255", style = MaterialTheme.typography.labelLarge, color = accents.cyan)
            }
            Slider(
                value = amplitude,
                onValueChange = { amplitude = it },
                valueRange = 20f..255f,
                colors = SliderDefaults.colors(thumbColor = accents.cyan, activeTrackColor = accents.cyan),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { haptics.pulse(durationMs.toLong(), amplitude.toInt()) },
                colors = ButtonDefaults.buttonColors(containerColor = accents.emerald),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = Color(0xFF042017))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Fire Pulse", color = Color(0xFF042017), fontWeight = FontWeight.SemiBold)
            }
        }

        InstrumentCard {
            Text("Diagnostic Patterns", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { haptics.pattern(longArrayOf(0, 60, 80, 60)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Double Click") }
                OutlinedButton(
                    onClick = { haptics.pattern(longArrayOf(0, 100, 100, 220, 100, 100, 100, 420)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Heartbeat Pulse") }
                OutlinedButton(
                    onClick = { haptics.pattern(longArrayOf(0, 120, 80, 120, 80, 120, 160, 320, 80, 320, 80, 320)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("SOS Haptic Pattern") }
                OutlinedButton(
                    onClick = { haptics.cancel() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Stop Vibration") }
            }
        }
    }
}

@Composable
fun DeviceInspectorToolContent(snapshot: DeviceSnapshot) {
    val accents = SensorKitTheme.accents
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.45f)),
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(accents.cyan.copy(alpha = 0.14f), Color.Transparent)))
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = accents.cyan)
                        Text("ARMv8-A / System Report", style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill(
                        label = if (snapshot.isArm64) "64-BIT" else "32-BIT",
                        color = if (snapshot.isArm64) accents.emerald else accents.amber,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricReadoutBox("Primary ABI", snapshot.primaryAbi, "", accents.cyan, Modifier.weight(1f))
                    MetricReadoutBox("CPU Cores", "${snapshot.cpuCores}", "cores", accents.emerald, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                InspectorRow("All ABIs", snapshot.supportedAbis.joinToString(", "))
                InspectorRow("SoC / Chipset", snapshot.socInfo)
                InspectorRow("Device", "${snapshot.manufacturer} ${snapshot.model}")
                InspectorRow("Board", snapshot.board)
                InspectorRow("Android", "${snapshot.androidVersion} (API ${snapshot.apiLevel})")
                InspectorRow("Security Patch", snapshot.securityPatch)
                InspectorRow("Kernel", snapshot.kernelVersion)
            }
        }

        InstrumentCard {
            Text("Sensor Inventory (${snapshot.sensors.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            snapshot.sensors.forEachIndexed { idx, s ->
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.typeName, style = MaterialTheme.typography.titleSmall, color = accents.cyan)
                        Text(String.format(Locale.US, "%.2f mA", s.powerMa), style = MaterialTheme.typography.labelSmall, color = accents.amber)
                    }
                    Text(
                        "${s.name} · ${s.vendor}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Range: ${s.maxRange} · Res: ${s.resolution} · WakeUp: ${if (s.isWakeUp) "Yes" else "No"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accents.textMuted,
                    )
                }
                if (idx != snapshot.sensors.lastIndex) HorizontalDivider(color = accents.border.copy(alpha = 0.4f))
            }
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
